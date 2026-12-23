import { CfnOutput, RemovalPolicy, Stack } from "aws-cdk-lib";
import { AccountRootPrincipal, Effect, PolicyStatement, Role } from "aws-cdk-lib/aws-iam";
import { BlockPublicAccess, Bucket, BucketEncryption } from "aws-cdk-lib/aws-s3";

export const MANUAL_SERIES_KEY = "measurements/daily.json";

export function addManualMeasurementResources(stack: Stack) {
  const bucket = new Bucket(stack, "ManualMeasurementsBucket", {
    blockPublicAccess: BlockPublicAccess.BLOCK_ALL,
    encryption: BucketEncryption.S3_MANAGED,
    enforceSSL: true,
    versioned: true,
    removalPolicy: RemovalPolicy.RETAIN,
  });
  const role = new Role(stack, "ManualMeasurementsRole", {
    assumedBy: new AccountRootPrincipal(),
    description: "Private access to the neutral daily measurement object without delete rights.",
  });
  role.addToPolicy(new PolicyStatement({
    effect: Effect.ALLOW,
    actions: ["s3:GetObject", "s3:PutObject"],
    resources: [bucket.arnForObjects(MANUAL_SERIES_KEY)],
  }));
  role.addToPolicy(new PolicyStatement({
    effect: Effect.ALLOW,
    actions: ["s3:ListBucket"],
    resources: [bucket.bucketArn],
    conditions: { StringEquals: { "s3:prefix": MANUAL_SERIES_KEY } },
  }));
  new CfnOutput(stack, "ManualMeasurementsBucketName", { value: bucket.bucketName });
  new CfnOutput(stack, "ManualMeasurementsObjectKey", { value: MANUAL_SERIES_KEY });
  new CfnOutput(stack, "ManualMeasurementsRoleArn", { value: role.roleArn });
  return bucket;
}
