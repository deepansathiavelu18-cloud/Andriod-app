-- FreshShelf — Stage 1 Supabase PostgreSQL Schema
-- Run this script once in your Supabase Project → SQL Editor.
-- Also enable Phone Auth (SMS OTP) in Authentication → Providers → Phone.

create extension if not exists "pgcrypto";

-- =============================================================================
-- 1. Tables
-- =============================================================================

-- User profiles linked 1:1 with Supabase auth.users (phone OTP only)
create table if not exists public.users (
    id uuid primary key references auth.users (id) on delete cascade,
    name text not null default '',
    phone_number text not null unique,
    role text not null default 'staff' check (role in ('manager', 'staff')),
    shop text not null default '',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

-- Products catalog scoped per shop
create table if not exists public.products (
    id uuid primary key default gen_random_uuid(),
    barcode text not null,
    name text not null,
    category text not null,
    supplier text not null,
    avg_daily_sales numeric(12, 2) not null default 0 check (avg_daily_sales >= 0),
    shop text not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    unique (shop, barcode)
);

-- Inventory batches linked to a product
create table if not exists public.batches (
    id uuid primary key default gen_random_uuid(),
    product_id uuid not null references public.products (id) on delete restrict,
    batch_number text not null,
    expiry_date date not null,
    quantity numeric(12, 2) not null check (quantity >= 0),
    location text not null default '',
    cost numeric(12, 2) not null default 0 check (cost >= 0),
    shop text not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    unique (shop, product_id, batch_number)
);

-- Stock movements audit log
create table if not exists public.movements (
    id uuid primary key default gen_random_uuid(),
    batch_id uuid not null references public.batches (id) on delete restrict,
    type text not null check (type in ('sold', 'used', 'returned', 'wasted')),
    quantity numeric(12, 2) not null check (quantity > 0),
    recorded_by uuid not null references public.users (id) on delete restrict,
    shop text not null,
    created_at timestamptz not null default now()
);

-- =============================================================================
-- 2. Indexes
-- =============================================================================

create index if not exists idx_users_shop on public.users (shop);
create index if not exists idx_products_shop_barcode on public.products (shop, barcode);
create index if not exists idx_batches_shop_expiry on public.batches (shop, expiry_date asc);
create index if not exists idx_batches_product on public.batches (product_id, expiry_date asc);
create index if not exists idx_movements_batch_created on public.movements (batch_id, created_at desc);
create index if not exists idx_movements_shop_created on public.movements (shop, created_at desc);

-- =============================================================================
-- 3. Updated-at & Security Triggers
-- =============================================================================

create or replace function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
    new.updated_at := now();
    return new;
end;
$$;

drop trigger if exists trg_users_updated_at on public.users;
create trigger trg_users_updated_at
    before update on public.users
    for each row execute function public.set_updated_at();

drop trigger if exists trg_products_updated_at on public.products;
create trigger trg_products_updated_at
    before update on public.products
    for each row execute function public.set_updated_at();

drop trigger if exists trg_batches_updated_at on public.batches;
create trigger trg_batches_updated_at
    before update on public.batches
    for each row execute function public.set_updated_at();

-- Automatically provision a Staff profile when a phone user verifies OTP
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    insert into public.users (id, phone_number, role, name, shop)
    values (
        new.id,
        coalesce(new.phone, ''),
        'staff',
        '',
        ''
    )
    on conflict (id) do nothing;
    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_new_user();

-- Prevent client users from self-escalating role or changing phone_number
create or replace function public.prevent_role_self_escalation()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    if auth.uid() is not null then
        if new.role is distinct from old.role then
            raise exception 'Role changes must be performed by an administrator.';
        end if;
        if new.phone_number is distinct from old.phone_number then
            raise exception 'Phone number cannot be modified directly.';
        end if;
    end if;
    return new;
end;
$$;

drop trigger if exists trg_prevent_role_escalation on public.users;
create trigger trg_prevent_role_escalation
    before update on public.users
    for each row execute function public.prevent_role_self_escalation();

-- =============================================================================
-- 4. Helper Functions for Row-Level Security (avoids recursion)
-- =============================================================================

create or replace function public.current_user_shop()
returns text
language sql
stable
security definer
set search_path = public
as $$
    select shop from public.users where id = auth.uid();
$$;

create or replace function public.current_user_role()
returns text
language sql
stable
security definer
set search_path = public
as $$
    select role from public.users where id = auth.uid();
$$;

-- =============================================================================
-- 5. Row-Level Security (RLS)
-- =============================================================================

alter table public.users enable row level security;
alter table public.products enable row level security;
alter table public.batches enable row level security;
alter table public.movements enable row level security;

-- USERS policies
drop policy if exists "users_select_own_or_shop_manager" on public.users;
create policy "users_select_own_or_shop_manager"
    on public.users for select
    to authenticated
    using (
        id = auth.uid()
        or (
            public.current_user_role() = 'manager'
            and shop <> ''
            and shop = public.current_user_shop()
        )
    );

drop policy if exists "users_insert_own_staff" on public.users;
create policy "users_insert_own_staff"
    on public.users for insert
    to authenticated
    with check (
        id = auth.uid()
        and role = 'staff'
    );

drop policy if exists "users_update_own_profile" on public.users;
create policy "users_update_own_profile"
    on public.users for update
    to authenticated
    using (id = auth.uid())
    with check (
        id = auth.uid()
        and role = public.current_user_role()
    );

-- PRODUCTS policies (shop-scoped)
drop policy if exists "products_select_shop" on public.products;
create policy "products_select_shop"
    on public.products for select
    to authenticated
    using (shop <> '' and shop = public.current_user_shop());

drop policy if exists "products_insert_shop" on public.products;
create policy "products_insert_shop"
    on public.products for insert
    to authenticated
    with check (shop <> '' and shop = public.current_user_shop());

drop policy if exists "products_update_manager" on public.products;
create policy "products_update_manager"
    on public.products for update
    to authenticated
    using (
        public.current_user_role() = 'manager'
        and shop <> ''
        and shop = public.current_user_shop()
    )
    with check (shop = public.current_user_shop());

drop policy if exists "products_delete_manager" on public.products;
create policy "products_delete_manager"
    on public.products for delete
    to authenticated
    using (
        public.current_user_role() = 'manager'
        and shop <> ''
        and shop = public.current_user_shop()
    );

-- BATCHES policies (shop-scoped)
drop policy if exists "batches_select_shop" on public.batches;
create policy "batches_select_shop"
    on public.batches for select
    to authenticated
    using (shop <> '' and shop = public.current_user_shop());

drop policy if exists "batches_insert_shop" on public.batches;
create policy "batches_insert_shop"
    on public.batches for insert
    to authenticated
    with check (shop <> '' and shop = public.current_user_shop());

drop policy if exists "batches_update_shop" on public.batches;
create policy "batches_update_shop"
    on public.batches for update
    to authenticated
    using (shop <> '' and shop = public.current_user_shop())
    with check (shop = public.current_user_shop());

drop policy if exists "batches_delete_manager" on public.batches;
create policy "batches_delete_manager"
    on public.batches for delete
    to authenticated
    using (
        public.current_user_role() = 'manager'
        and shop <> ''
        and shop = public.current_user_shop()
    );

-- MOVEMENTS policies (shop-scoped, append-only audit trail)
drop policy if exists "movements_select_shop" on public.movements;
create policy "movements_select_shop"
    on public.movements for select
    to authenticated
    using (shop <> '' and shop = public.current_user_shop());

drop policy if exists "movements_insert_shop" on public.movements;
create policy "movements_insert_shop"
    on public.movements for insert
    to authenticated
    with check (
        shop <> ''
        and shop = public.current_user_shop()
        and recorded_by = auth.uid()
    );

-- =============================================================================
-- 6. FEFO & Risk Score View (Stage 3 ready)
-- likely_leftover = max(0, quantity - average_daily_sales * days_to_expiry)
-- =============================================================================

create or replace view public.batch_expiry_summary
with (security_invoker = true)
as
select
    b.id as batch_id,
    b.product_id,
    p.barcode,
    p.name as product_name,
    p.category,
    p.supplier,
    p.avg_daily_sales,
    b.batch_number,
    b.expiry_date,
    b.quantity,
    b.location,
    b.cost,
    b.shop,
    (b.expiry_date - current_date) as days_to_expiry,
    case
        when b.expiry_date < current_date then 'expired'
        when b.expiry_date <= current_date + interval '7 days' then 'expiring_7_days'
        when b.expiry_date <= current_date + interval '30 days' then 'expiring_30_days'
        else 'healthy'
    end as expiry_group,
    greatest(
        0,
        b.quantity - (p.avg_daily_sales * greatest(0, (b.expiry_date - current_date)))
    ) as likely_leftover
from public.batches b
join public.products p on p.id = b.product_id
where b.quantity > 0
order by b.expiry_date asc, b.created_at asc;

-- =============================================================================
-- 7. Atomic Movement Recording RPC (Stage 3 ready)
-- =============================================================================

create or replace function public.record_movement(
    p_batch_id uuid,
    p_type text,
    p_quantity numeric
)
returns public.batches
language plpgsql
security definer
set search_path = public
as $$
declare
    v_shop text;
    v_batch public.batches;
    v_delta numeric;
begin
    if p_type not in ('sold', 'used', 'returned', 'wasted') then
        raise exception 'Invalid movement type: %', p_type;
    end if;

    if p_quantity is null or p_quantity <= 0 then
        raise exception 'Movement quantity must be greater than zero.';
    end if;

    v_shop := public.current_user_shop();
    if v_shop is null or v_shop = '' then
        raise exception 'User shop profile is not configured.';
    end if;

    select * into v_batch
    from public.batches
    where id = p_batch_id and shop = v_shop
    for update;

    if not found then
        raise exception 'Batch not found in your shop.';
    end if;

    -- returned adds stock back to batch; sold/used/wasted subtract
    v_delta := case when p_type = 'returned' then p_quantity else -p_quantity end;

    if v_batch.quantity + v_delta < 0 then
        raise exception 'Insufficient batch quantity (% available).', v_batch.quantity;
    end if;

    insert into public.movements (batch_id, type, quantity, recorded_by, shop)
    values (p_batch_id, p_type, p_quantity, auth.uid(), v_shop);

    update public.batches
    set quantity = quantity + v_delta
    where id = p_batch_id
    returning * into v_batch;

    return v_batch;
end;
$$;

revoke all on function public.record_movement(uuid, text, numeric) from public, anon;
grant execute on function public.record_movement(uuid, text, numeric) to authenticated;

-- =============================================================================
-- 8. Promote a User to Manager (run manually in SQL Editor)
-- =============================================================================
-- update public.users
-- set role = 'manager', shop = 'Corner Fresh Mart'
-- where phone_number = '+15550192834';
