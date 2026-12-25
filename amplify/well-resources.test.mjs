import { test } from "node:test";
import assert from "node:assert/strict";
import { App, Stack } from "aws-cdk-lib";
import { Match, Template } from "aws-cdk-lib/assertions";
import { addImportResources } from "./import-resources.ts";
import { addWellResources, WELL_PROFILE_KEY } from "./well-resources.ts";

test("well profile bucket enforces encryption, versioning, public block and retain", () => {
  const stack = new Stack(new App(), "TestWell");
  addWellResources(stack);
  const template = Template.fromStack(stack);

  template.hasResourceProperties("AWS::S3::Bucket", {
    PublicAccessBlockConfiguration: {
      BlockPublicAcls: true,
      BlockPublicPolicy: true,
      IgnorePublicAcls: true,
      RestrictPublicBuckets: true,
    },
    BucketEncryption: Match.anyValue(),
    VersioningConfiguration: { Status: "Enabled" },
  });
  template.hasResource("AWS::S3::Bucket", {
    DeletionPolicy: "Retain",
    UpdateReplacePolicy: "Retain",
  });
});

test("well access role grants neutral-key read/version/write without delete permissions", () => {
  const stack = new Stack(new App(), "TestWellRole");
  addWellResources(stack);
  const template = Template.fromStack(stack);

  const policies = Object.values(template.findResources("AWS::IAM::Policy"));
  assert.equal(policies.length, 1);
  const statements = policies[0].Properties.PolicyDocument.Statement;

  const actions = statements.flatMap((s) => (Array.isArray(s.Action) ? s.Action : [s.Action]));
  assert.deepEqual(
    actions.slice().sort(),
    ["s3:GetObject", "s3:GetObjectVersion", "s3:ListBucketVersions", "s3:PutObject"].sort(),
  );
  assert.equal(actions.some((a) => a.includes("Delete")), false);

  const objStmt = statements.find((s) => Array.isArray(s.Action) && s.Action.includes("s3:PutObject"));
  assert.equal(JSON.stringify(objStmt.Resource).includes(WELL_PROFILE_KEY), true);
});

test("public importer stack has zero permissions on well profile bucket", () => {
  const app = new App();
  const importStack = new Stack(app, "TestImport");
  addImportResources(importStack, "amplify");
  const wellStack = new Stack(app, "TestWell");
  addWellResources(wellStack);

  const importTemplate = Template.fromStack(importStack);
  const importPolicies = Object.values(importTemplate.findResources("AWS::IAM::Policy"));
  const serialized = JSON.stringify(importPolicies);
  assert.equal(serialized.includes(WELL_PROFILE_KEY), false);
  assert.equal(serialized.includes("WellProfileBucket"), false);
  assert.equal(serialized.includes("s3:GetObject"), false);
  assert.equal(serialized.includes("s3:ListBucketVersions"), false);
});

test("profile API protects both routes and limits CORS and storage", () => {
  const stack = new Stack(new App(), "TestProfile");
  addWellResources(stack, "backend/lambda/target/function.zip");
  const template = Template.fromStack(stack);
  for (const method of ["GET", "PUT"]) {
    template.hasResourceProperties("AWS::ApiGatewayV2::Route", {
      RouteKey: method + " /well",
      AuthorizationType: "JWT",
      AuthorizerId: Match.anyValue(),
    });
  }
  template.hasResourceProperties("AWS::ApiGatewayV2::Api", {
    CorsConfiguration: {
      AllowOrigins: ["{{resolve:ssm:/grundwasser/main/well/pegel-origin}}", "{{resolve:ssm:/grundwasser/main/well/proxy-origin}}"],
      ExposeHeaders: ["ETag"],
      AllowMethods: ["GET", "PUT"],
      AllowHeaders: ["authorization", "content-type", "if-match", "if-none-match"],
    },
  });
  template.hasResourceProperties("AWS::ApiGatewayV2::Authorizer", {
    AuthorizerType: "JWT",
    JwtConfiguration: {
      Audience: ["{{resolve:ssm:/grundwasser/main/well/cognito-client}}"],
      Issuer: "{{resolve:ssm:/grundwasser/main/well/cognito-issuer}}",
    },
  });
  template.hasResourceProperties("AWS::Lambda::Function", {
    FunctionName: "grundwasser-main-well-profile",
    Environment: { Variables: { WELL_OWNER_SUB: "{{resolve:ssm:/grundwasser/main/well/owner-sub}}" } },
  });
  const policies = Object.values(template.findResources("AWS::IAM::Policy"));
  const functionPolicy = policies.find(p => JSON.stringify(p).includes("s3:ListBucket\""));
  assert.ok(functionPolicy);
  const statements = functionPolicy.Properties.PolicyDocument.Statement;
  assert.equal(statements.length, 2);
  assert.ok(JSON.stringify(statements).includes(WELL_PROFILE_KEY));
  assert.equal(JSON.stringify(statements).includes("s3:Delete"), false);
});

test("measurement API uses JWT and cannot modify the profile", async () => {
  const { addManualMeasurementResources } = await import("./manual-measurement-resources.ts");
  const app = new App();
  const bucket = addManualMeasurementResources(new Stack(app,"Series"));
  const stack = new Stack(app,"PrivateApi");
  addWellResources(stack, "amplify", {bucket, packagePath:"amplify"});
  const template = Template.fromStack(stack);
  for (const method of ["GET","PUT"]) {
    template.hasResourceProperties("AWS::ApiGatewayV2::Route", {
      RouteKey: method+" /measurements", AuthorizationType:"JWT", AuthorizerId:Match.anyValue()
    });
  }
  const policy = Object.values(template.findResources("AWS::IAM::Policy"))
    .find(p => JSON.stringify(p).includes("measurements/daily.json"));
  assert.ok(policy);
  const statements = policy.Properties.PolicyDocument.Statement;
  const writes = statements.filter(s => JSON.stringify(s.Action).includes("s3:PutObject"));
  assert.equal(writes.length,1);
  assert.match(JSON.stringify(writes), /measurements\/daily.json/);
  assert.ok(!JSON.stringify(writes).includes(WELL_PROFILE_KEY));
  assert.ok(JSON.stringify(statements).includes(WELL_PROFILE_KEY));
  assert.ok(!JSON.stringify(statements).includes("Delete"));
});

test("stations are query-only with JWT, restricted source and no bucket credentials", async () => {
  const { addWellApi } = await import("./well-resources.ts");
  const { Bucket } = await import("aws-cdk-lib/aws-s3");
  const { Code } = await import("aws-cdk-lib/aws-lambda");
  const stack = new Stack(new App(), "StationTest");
  addWellApi(stack, new Bucket(stack, "Profile"), "amplify", undefined,
    { tableName: "TestSeries", code: Code.fromAsset("amplify") });
  const template = Template.fromStack(stack);
  template.hasResourceProperties("AWS::ApiGatewayV2::Route", {
    RouteKey: "GET /stations", AuthorizationType: "JWT"
  });
  const routes = Object.values(template.findResources("AWS::ApiGatewayV2::Route"));
  assert.equal(routes.filter(r => r.Properties.RouteKey.endsWith(" /stations")).length, 1);
  const policy = Object.entries(template.findResources("AWS::IAM::Policy"))
    .find(([name]) => name.startsWith("StationsApi"))[1].Properties.PolicyDocument.Statement;
  assert.deepEqual(policy.map(s => s.Action).sort(), ["dynamodb:Query", "ssm:GetParameter"]);
  assert.match(JSON.stringify(policy), /parameter\/grundwasser\/main\/stations/);
  assert.match(JSON.stringify(policy), /table\/TestSeries/);
  assert.match(JSON.stringify(policy), /#HOUR/);
  assert.match(JSON.stringify(policy), /#MONTH/);
  assert.match(JSON.stringify(policy), /#DAY/);
  for (const route of ["coverage","series"]) template.hasResourceProperties("AWS::ApiGatewayV2::Route", {
    RouteKey:"GET /stations/"+route, AuthorizationType:"JWT"
  });
  template.hasResourceProperties("AWS::ApiGatewayV2::Route", {
    RouteKey:"GET /stations/history", AuthorizationType:"JWT"
  });
});

test("historical import isolates incoming versions, archive, failures and monthly writes", async () => {
  const { addHistory } = await import("./history-resources.ts");
  const { Code } = await import("aws-cdk-lib/aws-lambda");
  const stack = new Stack(new App(), "HistoryTest");
  addHistory(stack,Code.fromAsset("amplify"),"TestSeries");
  const template = Template.fromStack(stack);
  template.hasResource("AWS::S3::Bucket", {
    DeletionPolicy:"Retain", Properties: {
      BucketEncryption:Match.anyValue(), VersioningConfiguration:{ Status:"Enabled" },
      PublicAccessBlockConfiguration:{ BlockPublicAcls:true, IgnorePublicAcls:true,
        BlockPublicPolicy:true, RestrictPublicBuckets:true },
    },
  });
  const policy = Object.entries(template.findResources("AWS::IAM::Policy"))
    .find(([name])=>name.startsWith("HistoryImport"))[1].Properties.PolicyDocument.Statement;
  const actions = policy.flatMap(p=>p.Action);
  assert.deepEqual(actions.sort(),["dynamodb:PutItem","s3:GetObjectVersion","s3:ListBucket",
    "s3:PutObject","sqs:GetQueueAttributes","sqs:GetQueueUrl","sqs:SendMessage","ssm:GetParameter"]);
  assert.deepEqual(policy.find(p=>p.Action==="dynamodb:PutItem").Condition,
    {"ForAllValues:StringLike":{"dynamodb:LeadingKeys":["??????#MONTH"]}});
  const writes = JSON.stringify(policy.find(p=>p.Action==="s3:PutObject"));
  assert.match(writes,/archive/);
  assert.match(writes,/reports/);
  assert.doesNotMatch(writes,/incoming/);
  assert.match(JSON.stringify(policy),/incoming\/\*\.csv/);
  const config = Object.values(template.findResources("Custom::S3BucketNotifications"))[0]
    .Properties.NotificationConfiguration.LambdaFunctionConfigurations;
  assert.equal(config.length,1);
  assert.deepEqual(config[0].Events,["s3:ObjectCreated:*"]);
  assert.deepEqual(config[0].Filter.Key.FilterRules.map(r=>r.Value).sort(),[".csv","incoming/"]);
  template.hasResourceProperties("AWS::Lambda::EventInvokeConfig",{
    MaximumRetryAttempts:2, MaximumEventAgeInSeconds:21600,
    DestinationConfig:{OnFailure:{Destination:Match.anyValue()}},
  });
  template.hasResourceProperties("AWS::SQS::Queue",{SqsManagedSseEnabled:true,MessageRetentionPeriod:1209600});
});

test("PUB-02 only four read routes, no public writes or eHYD access", async()=>{
  const {addWellApi}=await import("./well-resources.ts");
  const {Bucket}=await import("aws-cdk-lib/aws-s3");
  const {Code}=await import("aws-cdk-lib/aws-lambda");
  const stack=new Stack(new App(),"Guest");
  const profile=new Bucket(stack,"Profile");
  const code=()=>Code.fromBucket(profile,"test.zip");
  addWellApi(stack,profile,code(),{bucket:new Bucket(stack,"Daily"),packagePath:code()},
    {code:code(),tableName:"SyntheticSeries",publicCode:code()});
  const template=Template.fromStack(stack);
  const routes=Object.values(template.findResources("AWS::ApiGatewayV2::Route")).map(r=>r.Properties);
  assert.deepEqual(routes.filter(r=>r.AuthorizationType!=="JWT").map(r=>r.RouteKey).sort(),
    ["GET /public/measurements","GET /public/stations","GET /public/stations/coverage","GET /public/stations/series"]);
  const policies=Object.entries(template.findResources("AWS::IAM::Policy")).filter(([k])=>k.startsWith("PublicRead"));
  assert.equal(policies.length,1);
  assert.doesNotMatch(JSON.stringify(policies),/PutObject|DeleteObject|PutItem|#MONTH|owner-sub/);
  assert.match(JSON.stringify(policies),/s3:GetObject/);
});
