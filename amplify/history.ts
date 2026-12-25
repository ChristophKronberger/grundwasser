import { App, BootstraplessSynthesizer, CfnParameter, Stack } from "aws-cdk-lib";
import { Code } from "aws-cdk-lib/aws-lambda";
import { Bucket } from "aws-cdk-lib/aws-s3";
import { addHistory } from "./history-resources.js";

const app = new App();
const stack = new Stack(app,"History",{ synthesizer:new BootstraplessSynthesizer() });
const assets = Bucket.fromBucketName(stack,"Assets",new CfnParameter(stack,"AssetBucket").valueAsString);
const release = new CfnParameter(stack,"HistoryRelease",{ allowedPattern:"[0-9a-f]{40}" }).valueAsString;
const table = new CfnParameter(stack,"SeriesTableName",{ allowedPattern:"[A-Za-z0-9_.-]{3,255}" }).valueAsString;
addHistory(stack,Code.fromBucket(assets,`history/${release}/historical-import.zip`),table);
console.log(JSON.stringify(app.synth().getStackArtifact(stack.artifactId).template));
