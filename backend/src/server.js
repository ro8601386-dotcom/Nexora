require('dotenv').config();
const express = require('express');
const helmet = require('helmet');
const cors = require('cors');
const rateLimit = require('express-rate-limit');
const { createClient } = require('@supabase/supabase-js');
const { z } = require('zod');

const required = ['SUPABASE_URL', 'SUPABASE_ANON_KEY'];
for (const key of required) if (!process.env[key]) throw new Error(`Missing environment variable: ${key}`);
const app = express();
app.disable('x-powered-by');
app.use(helmet());
const allowedOrigins = (process.env.CORS_ORIGINS || '').split(',').map(x => x.trim()).filter(Boolean);
app.use(cors({ origin(origin, cb) { if (!origin || allowedOrigins.length === 0 || allowedOrigins.includes(origin)) return cb(null, true); return cb(new Error('Origin not allowed')); } }));
app.use(express.json({ limit: '256kb' }));
app.use(rateLimit({ windowMs: 60_000, limit: 120, standardHeaders: 'draft-7', legacyHeaders: false }));

function requestClient(token) {
  return createClient(process.env.SUPABASE_URL, process.env.SUPABASE_ANON_KEY, {
    auth: { persistSession: false, autoRefreshToken: false },
    global: { headers: { Authorization: `Bearer ${token}` } }
  });
}

async function auth(req, res, next) {
  const match = /^Bearer\s+(.+)$/i.exec(req.get('authorization') || '');
  if (!match) return res.status(401).json({ error: 'Bearer token required' });
  const client = requestClient(match[1]);
  const { data, error } = await client.auth.getUser(match[1]);
  if (error || !data.user) return res.status(401).json({ error: 'Invalid or expired access token' });
  req.user = data.user;
  req.supabase = client;
  next();
}

const uuid = z.string().uuid();
async function requireOrgPermission(req, res, next) {
  const parsed = uuid.safeParse(req.params.organizationId || req.body.organization_id || req.query.organization_id);
  if (!parsed.success) return res.status(400).json({ error: 'Valid organization_id is required' });
  const { data, error } = await req.supabase.from('organization_members')
    .select('role, status').eq('organization_id', parsed.data).eq('user_id', req.user.id).eq('status', 'active').maybeSingle();
  if (error) return res.status(403).json({ error: 'Could not verify organization membership' });
  if (!data) return res.status(403).json({ error: 'No active membership for this organization' });
  req.organizationId = parsed.data;
  req.memberRole = data.role;
  next();
}

const productSchema = z.object({
  organization_id: uuid,
  name: z.string().trim().min(1).max(200),
  sku: z.string().trim().min(1).max(80),
  barcode: z.string().trim().max(100).nullable().optional(),
  purchase_price_paise: z.number().int().nonnegative().safe(),
  selling_price_paise: z.number().int().nonnegative().safe(),
  current_stock: z.number().int().nonnegative().safe().default(0),
  minimum_stock: z.number().int().nonnegative().safe().default(0)
});

app.get('/health', (_req, res) => res.json({ status: 'ok', service: 'nexora-inventory-api' }));
app.get('/api/v1/products', auth, requireOrgPermission, async (req, res) => {
  const { data, error } = await req.supabase.from('products').select('id, organization_id, name, sku, barcode, purchase_price_paise, selling_price_paise, current_stock, minimum_stock, created_at, updated_at')
    .eq('organization_id', req.organizationId).is('deleted_at', null).order('name').limit(500);
  if (error) return res.status(400).json({ error: 'Could not fetch products' });
  res.json({ items: data });
});

app.post('/api/v1/products', auth, requireOrgPermission, async (req, res) => {
  const parsed = productSchema.safeParse(req.body);
  if (!parsed.success) return res.status(422).json({ error: 'Invalid product fields', details: parsed.error.flatten() });
  const body = { ...parsed.data, organization_id: req.organizationId, created_by: req.user.id };
  const { data, error } = await req.supabase.from('products').insert(body).select().single();
  if (error) return res.status(error.code === '23505' ? 409 : 400).json({ error: error.code === '23505' ? 'SKU or barcode already exists' : 'Could not create product' });
  res.status(201).json({ item: data });
});

const stockSchema = z.object({ organization_id: uuid, product_id: uuid, warehouse_id: uuid, delta: z.number().int().safe().refine(v => v !== 0), reason: z.string().trim().min(2).max(500), idempotency_key: uuid });
app.post('/api/v1/stock/movements', auth, requireOrgPermission, async (req, res) => {
  const parsed = stockSchema.safeParse(req.body);
  if (!parsed.success) return res.status(422).json({ error: 'Invalid stock movement', details: parsed.error.flatten() });
  const { data, error } = await req.supabase.rpc('apply_stock_movement', {
    p_organization_id: req.organizationId,
    p_product_id: parsed.data.product_id,
    p_warehouse_id: parsed.data.warehouse_id,
    p_delta: parsed.data.delta,
    p_reason: parsed.data.reason,
    p_idempotency_key: parsed.data.idempotency_key,
    p_actor_id: req.user.id
  });
  if (error) return res.status(error.message?.includes('negative') ? 409 : 400).json({ error: 'Stock update rejected', code: error.code });
  res.status(200).json({ movement: data });
});

app.use((err, _req, res, _next) => {
  console.error('request_error', { message: err.message });
  res.status(500).json({ error: 'Internal server error' });
});
const port = Number(process.env.PORT || 3000);
if (require.main === module) app.listen(port, '0.0.0.0', () => console.log(`NEXORA API listening on ${port}`));
module.exports = { app };
