import { CfnOutput, Duration, RemovalPolicy, Stack } from "aws-cdk-lib";
import { AttributeType, BillingMode, Table } from "aws-cdk-lib/aws-dynamodb";
import { Architecture, Code, Function, Runtime } from "aws-cdk-lib/aws-lambda";
import { LogGroup, RetentionDays } from "aws-cdk-lib/aws-logs";
import { BlockPublicAccess, Bucket, BucketEncryption } from "aws-cdk-lib/aws-s3";
import { Schedule, ScheduleExpression } from "aws-cdk-lib/aws-scheduler";
import { LambdaInvoke } from "aws-cdk-lib/aws-scheduler-targets";
import { StringParameter } from "aws-cdk-lib/aws-ssm";

export function addImportResources(stack: Stack, packagePath: string) {
  const archive = new Bucket(stack, "Archive", {
    blockPublicAccess: BlockPublicAccess.BLOCK_ALL,
    encryption: BucketEncryption.S3_MANAGED,
    enforceSSL: true,
    removalPolicy: RemovalPolicy.RETAIN,
  });
  const series = new Table(stack, "Series", {
    partitionKey: { name: "series", type: AttributeType.STRING },
    sortKey: { name: "time", type: AttributeType.STRING },
    billingMode: BillingMode.PAY_PER_REQUEST,
    removalPolicy: RemovalPolicy.RETAIN,
  });
  const stations = StringParameter.fromSecureStringParameterAttributes(stack, "Selection", {
    parameterName: "/grundwasser/main/stations",
  });
  const importer = new Function(stack, "Importer", {
    functionName: "grundwasser-main-importer",
    runtime: Runtime.PROVIDED_AL2023,
    architecture: Architecture.X86_64,
    handler: "bootstrap",
    code: Code.fromAsset(packagePath),
    memorySize: 512,
    timeout: Duration.minutes(2),
    reservedConcurrentExecutions: 1,
    logGroup: new LogGroup(stack, "Logs", { retention: RetentionDays.TWO_WEEKS }),
    environment: {
      ARCHIVE_BUCKET: archive.bucketName,
      SERIES_TABLE: series.tableName,
      STATION_PARAMETER: stations.parameterName,
    },
  });
  archive.grantPut(importer, "raw/*");
  series.grant(importer, "dynamodb:PutItem", "dynamodb:Query", "dynamodb:DeleteItem");
  stations.grantRead(importer);
  new Schedule(stack, "Hourly", {
    schedule: ScheduleExpression.rate(Duration.hours(1)),
    target: new LambdaInvoke(importer, { retryAttempts: 2 }),
  });
  new CfnOutput(stack, "ArchiveBucketName", { value: archive.bucketName });
  new CfnOutput(stack, "SeriesTableName", { value: series.tableName });
}
