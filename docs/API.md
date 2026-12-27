# API reference (Phase 1)

Base URL: backend deployment root. All `/api/v1/*` routes require `Authorization: Bearer <Supabase access token>`.

## `GET /health`
Returns `{ "status": "ok", "service": "nexora-inventory-api" }`.

## `GET /api/v1/products?organization_id=<uuid>`
Returns `{ "items": [...] }`. Requires active membership. Results are organization scoped and limited to 500 records.

## `POST /api/v1/products`
JSON body: `organization_id`, `name`, `sku`, `purchase_price_paise`, `selling_price_paise`; optional `barcode`, `current_stock`, `minimum_stock`. Requires product-write role under RLS. Amounts are integer paise.

## `POST /api/v1/stock/movements`
JSON body: `organization_id`, `product_id`, `warehouse_id`, non-zero integer `delta`, `reason`, UUID `idempotency_key`. Requires an inventory-capable member. SQL RPC applies the movement atomically and returns same receipt on a retried idempotency key.

Errors use JSON `{ "error": "..." }`; validation failures return 422, unauthenticated 401, forbidden 403, duplicate product 409.

## Important

Membership creation/invitation is intentionally not exposed as an unrestricted route. Add an owner/admin-only invitation workflow and test it before onboarding real users. Configure production CORS to exact trusted origins. Use TLS.
