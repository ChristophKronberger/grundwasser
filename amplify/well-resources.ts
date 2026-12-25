import { CfnOutput, Duration, RemovalPolicy, Stack } from "aws-cdk-lib";
import { AccountRootPrincipal, Effect, PolicyStatement, Role } from "aws-cdk-lib/aws-iam";
import { Architecture, Code, Function, Runtime } from "aws-cdk-lib/aws-lambda";
import { LogGroup, RetentionDays } from "aws-cdk-lib/aws-logs";
import { CorsHttpMethod, HttpApi, HttpMethod } from "aws-cdk-lib/aws-apigatewayv2";
import { HttpJwtAuthorizer } from "aws-cdk-lib/aws-apigatewayv2-authorizers";
import { HttpLambdaIntegration } from "aws-cdk-lib/aws-apigatewayv2-integrations";
import { BlockPublicAccess, Bucket, type IBucket, BucketEncryption } from "aws-cdk-lib/aws-s3";

type Measurements = { bucket: Bucket; packagePath: string | Code };

export const WELL_PROFILE_KEY = "well/profile.json";

export function addWellResources(stack: Stack, profilePackage?: string, measurements?: Measurements) {
  const bucket = new Bucket(stack, "WellProfileBucket", {
    blockPublicAccess: BlockPublicAccess.BLOCK_ALL,
    encryption: BucketEncryption.S3_MANAGED,
    enforceSSL: true,
    versioned: true,
    removalPolicy: RemovalPolicy.RETAIN,
  });

  const accessRole = new Role(stack, "WellAccessRole", {
    assumedBy: new AccountRootPrincipal(),
    description: "Least-privilege role to read, list versions, and write the neutral private well profile object without delete rights.",
  });

  accessRole.addToPolicy(new PolicyStatement({
    effect: Effect.ALLOW,
    actions: ["s3:GetObject", "s3:GetObjectVersion", "s3:PutObject"],
    resources: [bucket.arnForObjects(WELL_PROFILE_KEY)],
  }));

  accessRole.addToPolicy(new PolicyStatement({
    effect: Effect.ALLOW,
    actions: ["s3:ListBucketVersions"],
    resources: [bucket.bucketArn],
    conditions: {
      StringEquals: {
        "s3:prefix": WELL_PROFILE_KEY,
      },
    },
  }));

  if (profilePackage) {
    addWellApi(stack, bucket, profilePackage, measurements);
  }

  new CfnOutput(stack, "WellBucketName", { value: bucket.bucketName });
  new CfnOutput(stack, "WellObjectKey", { value: WELL_PROFILE_KEY });
  new CfnOutput(stack, "WellAccessRoleArn", { value: accessRole.roleArn });
}


export function addWellApi(stack: Stack, bucket: IBucket, packagePath: string | Code, measurements?: Measurements,
    stations?: { tableName: string; code: Code; publicCode?: Code }) {
  // Values are configured in the deployment account. No operator data in source or CI.
  const owner = "{{resolve:ssm:/grundwasser/main/well/owner-sub}}";
  const issuer = "{{resolve:ssm:/grundwasser/main/well/cognito-issuer}}";
  const client = "{{resolve:ssm:/grundwasser/main/well/cognito-client}}";
  const origin = "{{resolve:ssm:/grundwasser/main/well/pegel-origin}}";
  const proxyOrigin = "{{resolve:ssm:/grundwasser/main/well/proxy-origin}}";
  const profile = new Function(stack, "WellProfile", {
    functionName: "grundwasser-main-well-profile",
    runtime: Runtime.PROVIDED_AL2023,
    architecture: Architecture.X86_64,
    handler: "bootstrap",
    code: typeof packagePath === "string" ? Code.fromAsset(packagePath) : packagePath,
    memorySize: 512,
    timeout: Duration.seconds(15),
    logGroup: new LogGroup(stack, "WellProfileLogs", { retention: RetentionDays.TWO_WEEKS }),
    environment: { QUARKUS_LAMBDA_HANDLER: "well-profile", WELL_BUCKET: bucket.bucketName, WELL_OWNER_SUB: owner },
  });
  profile.addToRolePolicy(new PolicyStatement({
    actions: ["s3:GetObject", "s3:PutObject"],
    resources: [bucket.arnForObjects(WELL_PROFILE_KEY)],
  }));
  // S3 may return 403 for a missing object. A prefix-scoped listing distinguishes it from a read failure.
  profile.addToRolePolicy(new PolicyStatement({
    actions: ["s3:ListBucket"],
    resources: [bucket.bucketArn],
    conditions: { StringEquals: { "s3:prefix": WELL_PROFILE_KEY } },
  }));
  const authorizer = new HttpJwtAuthorizer("WellJwt", issuer, { jwtAudience: [client] });
  const api = new HttpApi(stack, "WellApi", {
    corsPreflight: {
      allowOrigins: [origin, proxyOrigin],
      allowHeaders: ["authorization", "content-type", "if-match", "if-none-match"],
      allowMethods: [CorsHttpMethod.GET, CorsHttpMethod.PUT],
      exposeHeaders: ["ETag"],
    },
  });
  api.addRoutes({
    path: "/well",
    methods: [HttpMethod.GET, HttpMethod.PUT],
    integration: new HttpLambdaIntegration("ProfileIntegration", profile),
    authorizer,
  });
  if (measurements) {
    const wellId = "{{resolve:ssm:/grundwasser/main/well/id}}";
    profile.addEnvironment("MANUAL_WELL_ID", wellId);
    const handler = new Function(stack, "MeasurementApi", {
      functionName: "grundwasser-main-measurements",
      runtime: Runtime.PROVIDED_AL2023,
      architecture: Architecture.X86_64,
      handler: "bootstrap",
      code: typeof measurements.packagePath === "string" ? Code.fromAsset(measurements.packagePath) : measurements.packagePath,
      memorySize: 512,
      timeout: Duration.seconds(15),
      logGroup: new LogGroup(stack, "MeasurementApiLogs", { retention: RetentionDays.TWO_WEEKS }),
      environment: { QUARKUS_LAMBDA_HANDLER: "measurements", WELL_BUCKET: bucket.bucketName, MANUAL_BUCKET: measurements.bucket.bucketName,
        MANUAL_WELL_ID: wellId, WELL_OWNER_SUB: owner },
    });
    function grantObject(target: IBucket, key: string, actions: string[]) {
      handler.addToRolePolicy(new PolicyStatement({ actions, resources: [target.arnForObjects(key)] }));
      handler.addToRolePolicy(new PolicyStatement({
        actions: ["s3:ListBucket"], resources: [target.bucketArn],
        conditions: { StringEquals: { "s3:prefix": key } },
      }));
    }
    grantObject(bucket, WELL_PROFILE_KEY, ["s3:GetObject"]);
    grantObject(measurements.bucket, "measurements/daily.json", ["s3:GetObject","s3:PutObject"]);
    api.addRoutes({
      path: "/measurements", methods: [HttpMethod.GET, HttpMethod.PUT], authorizer,
      integration: new HttpLambdaIntegration("MeasurementIntegration", handler),
    });
  }
  if (stations) {
    const parameter = "/grundwasser/main/stations";
    const reader = new Function(stack, "StationsApi", {
      functionName: "grundwasser-main-stations",
      runtime: Runtime.PROVIDED_AL2023,
      architecture: Architecture.X86_64,
      handler: "bootstrap",
      code: stations.code,
      memorySize: 512,
      timeout: Duration.seconds(25),
      logGroup: new LogGroup(stack, "StationsLogs", { retention: RetentionDays.TWO_WEEKS }),
      environment: { QUARKUS_LAMBDA_HANDLER: "stations", WELL_OWNER_SUB: owner,
        SERIES_TABLE: stations.tableName, STATION_PARAMETER: parameter },
    });
    reader.addToRolePolicy(new PolicyStatement({
      actions: ["ssm:GetParameter"],
      resources: [stack.formatArn({ service: "ssm", resource: "parameter" + parameter })],
    }));
    reader.addToRolePolicy(new PolicyStatement({
      actions: ["dynamodb:Query"],
      resources: [stack.formatArn({ service: "dynamodb", resource: "table", resourceName: stations.tableName })],
      conditions: { "ForAllValues:StringLike": { "dynamodb:LeadingKeys": ["??????#HOUR", "??????#MONTH", "??????#DAY"] } },
    }));
    if (measurements && stations.publicCode) {
      const guest = new Function(stack, "PublicRead", {
        runtime: Runtime.JAVA_21,
        handler: "at.grundwasser.lambda.http.PublicReadHandler",
        code: stations.publicCode,
        memorySize: 1024,
        timeout: Duration.seconds(25),
        logGroup: new LogGroup(stack, "PublicReadLogs", { retention: RetentionDays.ONE_WEEK }),
        environment: {
          WELL_BUCKET: bucket.bucketName, MANUAL_BUCKET: measurements.bucket.bucketName,
          MANUAL_WELL_ID: "{{resolve:ssm:/grundwasser/main/well/id}}",
          SERIES_TABLE: stations.tableName, STATION_PARAMETER: parameter,
        },
      });
      for (const [source,key] of [[bucket,WELL_PROFILE_KEY],[measurements.bucket,"measurements/daily.json"]] as const) {
        guest.addToRolePolicy(new PolicyStatement({ actions:["s3:GetObject"], resources:[source.arnForObjects(key)] }));
        guest.addToRolePolicy(new PolicyStatement({
          actions:["s3:ListBucket"], resources:[source.bucketArn],
          conditions:{ StringEquals:{"s3:prefix":key} },
        }));
      }
      guest.addToRolePolicy(new PolicyStatement({
        actions:["ssm:GetParameter"],resources:[stack.formatArn({service:"ssm", resource:"parameter"+parameter})],
      }));
      guest.addToRolePolicy(new PolicyStatement({
        actions:["dynamodb:Query"],
        resources:[stack.formatArn({service:"dynamodb",resource:"table",resourceName:stations.tableName})],
        conditions:{"ForAllValues:StringLike":{"dynamodb:LeadingKeys":["??????#HOUR","??????#DAY"]}},
      }));
      const integration = new HttpLambdaIntegration("PublicReadIntegration",guest);
      for(const path of ["measurements","stations","stations/coverage","stations/series"])
        api.addRoutes({path:"/public/"+path, methods:[HttpMethod.GET],integration});
    }
    for (const route of ["coverage", "series"]) {
      api.addRoutes({
        path: "/stations/" + route, methods: [HttpMethod.GET], authorizer,
        integration: new HttpLambdaIntegration("Station" + route, reader),
      });
    }
    api.addRoutes({
      path: "/stations/history", methods: [HttpMethod.GET], authorizer,
      integration: new HttpLambdaIntegration("StationHistoryIntegration", reader),
    });
    api.addRoutes({
      path: "/stations", methods: [HttpMethod.GET], authorizer,
      integration: new HttpLambdaIntegration("StationIntegration", reader),
    });
  }
  new CfnOutput(stack, "WellApiUrl", { value: api.apiEndpoint });
}
