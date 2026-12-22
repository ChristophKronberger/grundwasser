import assert from 'node:assert/strict';
import template from './auth.json' with { type: 'json' };

assert.equal(template.Resources.Pool.Properties.AdminCreateUserConfig.AllowAdminCreateUserOnly, true);
assert.equal(template.Resources.WebClient.Properties.GenerateSecret, false);
export function checkConfig(env) {
  assert.match(env.PUBLIC_POOL_ID ?? '', /^eu-north-1_[a-zA-Z0-9]+$/);
  assert.match(env.PUBLIC_CLIENT_ID ?? '', /^[a-z0-9]{1,128}$/);
}
assert.throws(() => checkConfig({}));
assert.throws(() => checkConfig({ PUBLIC_POOL_ID: 'eu-north-1_Example' }));
checkConfig(process.env);
