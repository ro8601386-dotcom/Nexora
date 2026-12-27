-- NEXORA INVENTORY PRO / Phase 1 core schema
-- Run with Supabase SQL Editor or Supabase CLI. Review in staging before production.
create extension if not exists pgcrypto;

create type public.member_role as enum ('super_admin','business_owner','admin','manager','accountant','warehouse_staff','sales_staff','purchase_staff','viewer');
create type public.member_status as enum ('active','invited','suspended');

create table public.organizations (
  id uuid primary key default gen_random_uuid(),
  name text not null check (char_length(name) between 1 and 200),
  currency_code char(3) not null default 'INR',
  allow_negative_stock boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  deleted_at timestamptz
);
create table public.user_profiles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  display_name text,
  phone text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create table public.organization_members (
  organization_id uuid not null references public.organizations(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  role public.member_role not null default 'viewer',
  status public.member_status not null default 'invited',
  created_at timestamptz not null default now(),
  primary key (organization_id, user_id)
);
create table public.warehouses (
  id uuid primary key default gen_random_uuid(),
  organization_id uuid not null references public.organizations(id) on delete cascade,
  name text not null,
  location text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  deleted_at timestamptz,
  unique (organization_id, name),
  unique (organization_id, id)
);
create table public.categories (
  id uuid primary key default gen_random_uuid(),
  organization_id uuid not null references public.organizations(id) on delete cascade,
  name text not null,
  parent_id uuid references public.categories(id),
  created_at timestamptz not null default now(),
  unique (organization_id, name),
  unique (organization_id, id)
);
create table public.suppliers (
  id uuid primary key default gen_random_uuid(),
  organization_id uuid not null references public.organizations(id) on delete cascade,
  name text not null,
  phone text,
  email text,
  gstin text,
  address text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  deleted_at timestamptz,
  unique (organization_id, id)
);
create table public.customers (
  id uuid primary key default gen_random_uuid(),
  organization_id uuid not null references public.organizations(id) on delete cascade,
  name text not null,
  phone text,
  email text,
  gstin text,
  address text,
  credit_limit_paise bigint not null default 0 check (credit_limit_paise >= 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  deleted_at timestamptz,
  unique (organization_id, id)
);
create table public.products (
  id uuid primary key default gen_random_uuid(),
  organization_id uuid not null references public.organizations(id) on delete cascade,
  name text not null check (char_length(name) between 1 and 200),
  sku text not null,
  barcode text,
  category_id uuid,
  supplier_id uuid,
  purchase_price_paise bigint not null default 0 check (purchase_price_paise >= 0),
  selling_price_paise bigint not null default 0 check (selling_price_paise >= 0),
  current_stock bigint not null default 0 check (current_stock >= 0),
  minimum_stock bigint not null default 0 check (minimum_stock >= 0),
  created_by uuid references auth.users(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  deleted_at timestamptz,
  unique (organization_id, id),
  unique (organization_id, sku),
  constraint products_category_org_fk foreign key (organization_id, category_id) references public.categories(organization_id, id),
  constraint products_supplier_org_fk foreign key (organization_id, supplier_id) references public.suppliers(organization_id, id)
);
create unique index products_org_barcode_unique on public.products(organization_id, barcode) where barcode is not null and deleted_at is null;
create index products_org_name_idx on public.products(organization_id, name) where deleted_at is null;
create index products_org_stock_idx on public.products(organization_id, current_stock) where deleted_at is null;
create table public.warehouse_stock (
  organization_id uuid not null,
  warehouse_id uuid not null,
  product_id uuid not null,
  quantity bigint not null default 0 check (quantity >= 0),
  updated_at timestamptz not null default now(),
  primary key (warehouse_id, product_id),
  foreign key (organization_id, warehouse_id) references public.warehouses(organization_id, id),
  foreign key (organization_id, product_id) references public.products(organization_id, id)
);
create table public.stock_movements (
  id uuid primary key default gen_random_uuid(),
  organization_id uuid not null references public.organizations(id) on delete cascade,
  warehouse_id uuid not null,
  product_id uuid not null,
  delta bigint not null check (delta <> 0),
  quantity_after bigint not null check (quantity_after >= 0),
  reason text not null,
  idempotency_key uuid not null,
  actor_id uuid references auth.users(id),
  created_at timestamptz not null default now(),
  unique (organization_id, idempotency_key),
  foreign key (organization_id, warehouse_id) references public.warehouses(organization_id, id),
  foreign key (organization_id, product_id) references public.products(organization_id, id)
);
create index stock_movements_org_created_idx on public.stock_movements(organization_id, created_at desc);

-- Additional domain tables are defined in later migration phases.
create table public.audit_logs (
  id uuid primary key default gen_random_uuid(),
  organization_id uuid not null references public.organizations(id) on delete cascade,
  actor_id uuid references auth.users(id),
  action text not null,
  entity_type text not null,
  entity_id uuid,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);
create table public.sync_queue_receipts (
  organization_id uuid not null references public.organizations(id) on delete cascade,
  idempotency_key uuid not null,
  result jsonb not null,
  created_at timestamptz not null default now(),
  primary key (organization_id, idempotency_key)
);

create or replace function public.is_org_member(p_org uuid)
returns boolean language sql stable security definer set search_path = public
as $$ select exists (select 1 from public.organization_members m where m.organization_id=p_org and m.user_id=auth.uid() and m.status='active') $$;

create or replace function public.has_org_role(p_org uuid, p_roles public.member_role[])
returns boolean language sql stable security definer set search_path = public
as $$ select exists (select 1 from public.organization_members m where m.organization_id=p_org and m.user_id=auth.uid() and m.status='active' and m.role = any(p_roles)) $$;

alter table public.organizations enable row level security;
alter table public.user_profiles enable row level security;
alter table public.organization_members enable row level security;
alter table public.warehouses enable row level security;
alter table public.categories enable row level security;
alter table public.suppliers enable row level security;
alter table public.customers enable row level security;
alter table public.products enable row level security;
alter table public.warehouse_stock enable row level security;
alter table public.stock_movements enable row level security;
alter table public.audit_logs enable row level security;
alter table public.sync_queue_receipts enable row level security;

create policy org_read_member on public.organizations for select using (public.is_org_member(id));
create policy profile_self_read on public.user_profiles for select using (user_id = auth.uid());
create policy profile_self_insert on public.user_profiles for insert with check (user_id = auth.uid());
create policy profile_self_update on public.user_profiles for update using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy members_read_self_org on public.organization_members for select using (user_id = auth.uid() or public.is_org_member(organization_id));
create policy warehouses_member_all on public.warehouses for all using (public.is_org_member(organization_id)) with check (public.is_org_member(organization_id));
create policy categories_member_all on public.categories for all using (public.is_org_member(organization_id)) with check (public.is_org_member(organization_id));
create policy suppliers_member_all on public.suppliers for all using (public.is_org_member(organization_id)) with check (public.is_org_member(organization_id));
create policy customers_member_all on public.customers for all using (public.is_org_member(organization_id)) with check (public.is_org_member(organization_id));
create policy products_member_read on public.products for select using (public.is_org_member(organization_id));
create policy products_manager_write on public.products for insert with check (public.has_org_role(organization_id, array['super_admin','business_owner','admin','manager','purchase_staff']::public.member_role[]));
create policy products_manager_update on public.products for update using (public.has_org_role(organization_id, array['super_admin','business_owner','admin','manager','purchase_staff']::public.member_role[])) with check (public.has_org_role(organization_id, array['super_admin','business_owner','admin','manager','purchase_staff']::public.member_role[]));
create policy products_admin_delete on public.products for delete using (public.has_org_role(organization_id, array['super_admin','business_owner','admin']::public.member_role[]));
create policy warehouse_stock_member_read on public.warehouse_stock for select using (public.is_org_member(organization_id));
create policy stock_movement_member_read on public.stock_movements for select using (public.is_org_member(organization_id));
create policy audit_member_read on public.audit_logs for select using (public.has_org_role(organization_id, array['super_admin','business_owner','admin','accountant']::public.member_role[]));
create policy sync_receipt_member_read on public.sync_queue_receipts for select using (public.is_org_member(organization_id));

-- Atomic stock transaction. Upserts stock row, validates non-negative quantity under lock,
-- updates product aggregate and writes immutable movement + idempotency receipt in one transaction.
create or replace function public.apply_stock_movement(
  p_organization_id uuid,
  p_product_id uuid,
  p_warehouse_id uuid,
  p_delta bigint,
  p_reason text,
  p_idempotency_key uuid,
  p_actor_id uuid
) returns jsonb language plpgsql security invoker set search_path = public
as $$
declare
  v_existing jsonb;
  v_qty bigint;
  v_allow_negative boolean;
  v_result jsonb;
begin
  if auth.uid() is null or not public.is_org_member(p_organization_id) then raise exception 'not authorized'; end if;
  if p_delta = 0 or length(trim(p_reason)) < 2 then raise exception 'invalid movement'; end if;
  if not public.has_org_role(p_organization_id, array['super_admin','business_owner','admin','manager','warehouse_staff','sales_staff','purchase_staff']::public.member_role[]) then raise exception 'permission denied'; end if;
  select result into v_existing from public.sync_queue_receipts where organization_id=p_organization_id and idempotency_key=p_idempotency_key;
  if v_existing is not null then return v_existing; end if;
  select allow_negative_stock into v_allow_negative from public.organizations where id=p_organization_id and deleted_at is null;
  if v_allow_negative is null then raise exception 'organization not found'; end if;
  insert into public.warehouse_stock(organization_id, warehouse_id, product_id, quantity)
    values (p_organization_id, p_warehouse_id, p_product_id, 0)
    on conflict (warehouse_id, product_id) do nothing;
  select quantity into v_qty from public.warehouse_stock where organization_id=p_organization_id and warehouse_id=p_warehouse_id and product_id=p_product_id for update;
  v_qty := v_qty + p_delta;
  if v_qty < 0 and not v_allow_negative then raise exception 'negative stock not allowed'; end if;
  update public.warehouse_stock set quantity=v_qty, updated_at=now() where organization_id=p_organization_id and warehouse_id=p_warehouse_id and product_id=p_product_id;
  update public.products set current_stock=(select coalesce(sum(quantity),0) from public.warehouse_stock where organization_id=p_organization_id and product_id=p_product_id), updated_at=now()
    where organization_id=p_organization_id and id=p_product_id and deleted_at is null;
  if not found then raise exception 'product not found'; end if;
  insert into public.stock_movements(organization_id, warehouse_id, product_id, delta, quantity_after, reason, idempotency_key, actor_id)
    values (p_organization_id,p_warehouse_id,p_product_id,p_delta,v_qty,trim(p_reason),p_idempotency_key,p_actor_id);
  v_result := jsonb_build_object('organization_id',p_organization_id,'product_id',p_product_id,'warehouse_id',p_warehouse_id,'delta',p_delta,'quantity_after',v_qty,'idempotency_key',p_idempotency_key);
  insert into public.sync_queue_receipts(organization_id,idempotency_key,result) values(p_organization_id,p_idempotency_key,v_result);
  insert into public.audit_logs(organization_id,actor_id,action,entity_type,entity_id,metadata) values(p_organization_id,auth.uid(),'stock.adjust','product',p_product_id,v_result);
  return v_result;
end;
$$;
revoke all on function public.apply_stock_movement(uuid,uuid,uuid,bigint,text,uuid,uuid) from public;
grant execute on function public.apply_stock_movement(uuid,uuid,uuid,bigint,text,uuid,uuid) to authenticated;
