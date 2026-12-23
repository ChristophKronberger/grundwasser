import { defineBackend } from "@aws-amplify/backend";
import { addImportResources } from "./import-resources.js";
import { addWellResources } from "./well-resources.js";

const backend = defineBackend({});
addImportResources(backend.createStack("GroundwaterImport"), "backend/lambda/target/function.zip");
addWellResources(backend.createStack("WellConfiguration"));
