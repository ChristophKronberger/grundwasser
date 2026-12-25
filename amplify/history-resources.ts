import { CfnOutput, Duration, RemovalPolicy, Stack } from "aws-cdk-lib";
import { Architecture, Function, Runtime, type Code } from "aws-cdk-lib/aws-lambda";
import { PolicyStatement } from "aws-cdk-lib/aws-iam";
import { BlockPublicAccess, Bucket, BucketEncryption, EventType } from "aws-cdk-lib/aws-s3";
import { LambdaDestination } from "aws-cdk-lib/aws-s3-notifications";
import { SqsDestination } from "aws-cdk-lib/aws-lambda-destinations";
import { Queue, QueueEncryption } from "aws-cdk-lib/aws-sqs";
import { LogGroup, RetentionDays } from "aws-cdk-lib/aws-logs";

export function addHistory(stack: Stack, code: Code, table: string,
    parameter = "/grundwasser/main/stations", name = "grundwasser-main-history") {
  const bucket = new Bucket(stack, "HistoryBucket", {
    versioned: true, enforceSSL: true, removalPolicy: RemovalPolicy.RETAIN,
    blockPublicAccess: BlockPublicAccess.BLOCK_ALL, encryption: BucketEncryption.S3_MANAGED,
  });
  const errors = new Queue(stack, "HistoryFailures", {
    retentionPeriod: Duration.days(14), encryption: QueueEncryption.SQS_MANAGED, enforceSSL: true,
  });
  const fn = new Function(stack, "HistoryImport", {
    code, functionName: name, runtime: Runtime.PROVIDED_AL2023, handler: "bootstrap",
    architecture: Architecture.X86_64, memorySize: 512, timeout: Duration.minutes(10),
    logGroup: new LogGroup(stack, "HistoryLogs", { retention: RetentionDays.TWO_WEEKS }),
    environment: { QUARKUS_LAMBDA_HANDLER: "historical-import", HISTORY_BUCKET: bucket.bucketName,
      STATION_PARAMETER: parameter, SERIES_TABLE: table },
    retryAttempts: 2, maxEventAge: Duration.hours(6), onFailure: new SqsDestination(errors),
  });
  fn.addToRolePolicy(new PolicyStatement({
    actions: ["ssm:GetParameter"], resources: [stack.formatArn({service:"ssm", resource:"parameter"+parameter})],
  }));
  fn.addToRolePolicy(new PolicyStatement({
    actions: ["s3:GetObjectVersion"], resources: [bucket.arnForObjects("incoming/*.csv")],
  }));
  fn.addToRolePolicy(new PolicyStatement({
    actions: ["s3:ListBucket"], resources: [bucket.bucketArn],
    conditions: { StringLike: { "s3:prefix": "reports/*" } },
  }));
  fn.addToRolePolicy(new PolicyStatement({
    actions: ["s3:PutObject"], resources: [bucket.arnForObjects("archive/*"), bucket.arnForObjects("reports/*")],
  }));
  fn.addToRolePolicy(new PolicyStatement({
    actions: ["dynamodb:PutItem"],
    resources: [stack.formatArn({service:"dynamodb", resource:"table", resourceName:table})],
    conditions: { "ForAllValues:StringLike": { "dynamodb:LeadingKeys": ["??????#MONTH"] } },
  }));
  bucket.addEventNotification(EventType.OBJECT_CREATED, new LambdaDestination(fn),
    { prefix:"incoming/", suffix:".csv" });
  new CfnOutput(stack,"HistoryBucketName",{ value:bucket.bucketName });
  new CfnOutput(stack,"HistoryFailureQueue",{ value:errors.queueUrl });
  return { bucket, fn };
}
