import { test } from "node:test";
import assert from "node:assert/strict";
import { App, Stack } from "aws-cdk-lib";
import { Template } from "aws-cdk-lib/assertions";
import { addImportResources } from "./import-resources.ts";
import { addManualMeasurementResources, MANUAL_SERIES_KEY } from "./manual-measurement-resources.ts";

test("manual measurement bucket is private, encrypted, and retained", () => {
  const stack = new Stack(new App(), "TestManualMeasurements");
  addManualMeasurementResources(stack);
  const template = Template.fromStack(stack);
  template.hasResourceProperties("AWS::S3::Bucket", {
    PublicAccessBlockConfiguration: {
      BlockPublicAcls: true,
      BlockPublicPolicy: true,
      IgnorePublicAcls: true,
      RestrictPublicBuckets: true,
    },
    BucketEncryption: { ServerSideEncryptionConfiguration: [{ ServerSideEncryptionByDefault: { SSEAlgorithm: "AES256" } }] },
    VersioningConfiguration: { Status: "Enabled" },
  });
  template.hasResource("AWS::S3::Bucket", {
    DeletionPolicy: "Retain",
    UpdateReplacePolicy: "Retain",
  });
  const policy = Object.values(template.findResources("AWS::IAM::Policy"));
  assert.equal(policy.length, 1);
  const statements = policy[0].Properties.PolicyDocument.Statement;
  assert.equal(statements.length, 2);
  assert.deepEqual(statements[0].Action.slice().sort(), ["s3:GetObject", "s3:PutObject"]);
  assert.equal(statements[0].Effect, "Allow");
  assert.equal(JSON.stringify(statements[0].Resource).includes(`/${MANUAL_SERIES_KEY}`), true);
  assert.equal(JSON.stringify(statements[0].Resource).includes("*"), false);
  assert.equal(statements[1].Action, "s3:ListBucket");
  assert.deepEqual(statements[1].Condition, { StringEquals: { "s3:prefix": MANUAL_SERIES_KEY } });
});

test("public importer has no access to the private measurement bucket", () => {
  const app = new App();
  const importer = new Stack(app, "TestImport");
  addImportResources(importer, "amplify");
  addManualMeasurementResources(new Stack(app, "TestManualMeasurements"));
  const policies = JSON.stringify(Template.fromStack(importer).findResources("AWS::IAM::Policy"));
  assert.equal(policies.includes(MANUAL_SERIES_KEY), false);
  assert.equal(policies.includes("ManualMeasurementsBucket"), false);
  assert.equal(policies.includes("s3:GetObject"), false);
});
