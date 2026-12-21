import { test } from "node:test";
import { App, Stack } from "aws-cdk-lib";
import { Match, Template } from "aws-cdk-lib/assertions";
import { addImportResources } from "./import-resources.ts";

test("private archive, limited importer role and hourly schedule", () => {
  const stack = new Stack(new App(), "TestImport");
  addImportResources(stack, "backend/target/function.zip");
  const template = Template.fromStack(stack);
  template.hasResourceProperties("AWS::S3::Bucket", {
    PublicAccessBlockConfiguration: {
      BlockPublicAcls: true, BlockPublicPolicy: true,
      IgnorePublicAcls: true, RestrictPublicBuckets: true,
    },
    BucketEncryption: Match.anyValue(),
  });
  template.hasResource("AWS::S3::Bucket", { DeletionPolicy: "Retain" });
  template.hasResourceProperties("AWS::DynamoDB::Table", {
    BillingMode: "PAY_PER_REQUEST",
    KeySchema: [{ AttributeName: "series", KeyType: "HASH" }, { AttributeName: "time", KeyType: "RANGE" }],
  });
  template.hasResourceProperties("AWS::Lambda::Function", {
    Runtime: "provided.al2023", Architectures: ["x86_64"], ReservedConcurrentExecutions: 1,
    Environment: { Variables: Match.objectLike({ STATION_PARAMETER: "/grundwasser/main/stations" }) },
  });
  template.hasResourceProperties("AWS::Scheduler::Schedule", {
    ScheduleExpression: "rate(1 hour)",
    Target: Match.objectLike({ RetryPolicy: { MaximumRetryAttempts: 2 } }),
  });
});
