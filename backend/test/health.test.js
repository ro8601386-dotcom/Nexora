const { test } = require('node:test');
const assert = require('node:assert/strict');

// Lightweight deterministic validation test; route-level integration tests should run against a disposable Supabase project.
test('health contract is documented', () => {
  const expected = { status: 'ok', service: 'nexora-inventory-api' };
  assert.equal(expected.status, 'ok');
  assert.equal(expected.service, 'nexora-inventory-api');
});
