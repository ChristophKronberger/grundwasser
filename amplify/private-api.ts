import { App, BootstraplessSynthesizer, CfnParameter, Stack } from "aws-cdk-lib";
import { Code } from "aws-cdk-lib/aws-lambda";
import { Bucket } from "aws-cdk-lib/aws-s3";
import { addManualMeasurementResources } from "./manual-measurement-resources.js";
import { addWellApi } from "./well-resources.js";

// Existing Amplify environments already own the profile bucket and importer.
const app = new App();
const stack = new Stack(app, "PrivateApi", { synthesizer: new BootstraplessSynthesizer() });
const profile = Bucket.fromBucketName(stack, "Profile", new CfnParameter(stack, "ProfileBucket").valueAsString);
const assets = Bucket.fromBucketName(stack, "Assets", new CfnParameter(stack, "AssetBucket").valueAsString);
const release = new CfnParameter(stack, "Release", { allowedPattern: "[0-9a-f]{40}" }).valueAsString;
const artifact = (name: string) => Code.fromBucket(assets, `pegel-api/${release}/${name}.zip`);
const stationRelease = new CfnParameter(stack, "StationRelease", { allowedPattern: "[0-9a-f]{40}" }).valueAsString;
const publicRelease = new CfnParameter(stack, "PublicRelease", { allowedPattern: "[0-9a-f]{64}" }).valueAsString;
addWellApi(stack, profile, artifact("well-profile"), {
  bucket: addManualMeasurementResources(stack),
  packagePath: artifact("measurements"),
}, {
  publicCode: Code.fromBucket(assets, `pegel-api/${publicRelease}/public-read.zip`),
  tableName: new CfnParameter(stack, "SeriesTableName", { allowedPattern: "[A-Za-z0-9_.-]{3,255}" }).valueAsString,
  code: Code.fromBucket(assets, `pegel-api/${stationRelease}/stations.zip`),
});
console.log(JSON.stringify(app.synth().getStackArtifact(stack.artifactId).template));
