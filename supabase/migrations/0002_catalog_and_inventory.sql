-- =============================================================================
-- Migration 0002: Medicine Catalog, Normalized Inventory & Customer Preferences
-- =============================================================================

create table if not exists public.medicine_categories (
    id text primary key,
    name text not null unique,
    sort_order int not null default 0,
    is_active boolean not null default true
);

create table if not exists public.medicines (
    id text primary key,
    category_id text references public.medicine_categories(id),
    name text not null,
    strength text not null default '',
    generic_name text not null default '',
    brand text not null default '',
    category text not null default 'Daily Relief',
    dosage_form text not null default 'Tablet',
    rx_required boolean not null default false,
    cold_chain boolean not null default false,
    rating numeric not null default 4.8 check (rating >= 0 and rating <= 5),
    review_count int not null default 0,
    model_type text not null default 'vial',
    label_theme text not null default 'emerald',
    badge text not null default '',
    batch_no text not null default '',
    expiry text not null default '2028-01',
    stock int not null default 20 check (stock >= 0),
    featured boolean not null default false,
    base_price numeric not null default 100.0 check (base_price >= 0),
    description text not null default '',
    usage_safety_note text not null default '',
    packs jsonb not null default '[]'::jsonb,
    offers jsonb not null default '[]'::jsonb,
    deleted_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists idx_medicines_category on public.medicines (category) where deleted_at is null;
create index if not exists idx_medicines_name_search on public.medicines using gin (to_tsvector('english', name || ' ' || generic_name || ' ' || brand));

create table if not exists public.medicine_images (
    id uuid primary key default gen_random_uuid(),
    medicine_id text not null references public.medicines(id) on delete cascade,
    image_url text not null,
    angle_label text not null default 'front',
    sort_order int not null default 0
);

create table if not exists public.pharmacy_inventory (
    id uuid primary key default gen_random_uuid(),
    pharmacy_id text not null references public.pharmacies(id) on delete cascade,
    medicine_id text not null references public.medicines(id) on delete cascade,
    unit_price numeric not null check (unit_price >= 0),
    stock_qty int not null default 0 check (stock_qty >= 0),
    low_stock_threshold int not null default 10,
    batch_no text not null default '',
    expiry_date date,
    in_stock boolean generated always as (stock_qty > 0) stored,
    updated_at timestamptz not null default now(),
    constraint uq_pharmacy_medicine unique (pharmacy_id, medicine_id)
);

create index if not exists idx_pharmacy_inventory_ph on public.pharmacy_inventory (pharmacy_id, stock_qty);

create table if not exists public.inventory_transactions (
    id uuid primary key default gen_random_uuid(),
    pharmacy_id text not null references public.pharmacies(id) on delete cascade,
    medicine_id text not null references public.medicines(id) on delete cascade,
    delta_qty int not null,
    reason text not null check (reason in ('manual_adjust', 'restock', 'order_reserved', 'order_cancelled', 'expired_writeoff')),
    reference_id text,
    actor_user_id uuid references auth.users(id),
    created_at timestamptz not null default now()
);

create table if not exists public.customer_addresses (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    label text not null,
    area text not null,
    full_address text not null,
    phone text not null default '',
    is_default boolean not null default false,
    deleted_at timestamptz,
    created_at timestamptz not null default now()
);

create table if not exists public.customer_preferences (
    user_id uuid primary key references auth.users(id) on delete cascade,
    preferred_language text not null default 'English',
    preferred_payment text not null default 'bKash',
    default_zone text not null default 'Mirpur 10, Dhaka',
    dark_mode boolean not null default false,
    updated_at timestamptz not null default now()
);

create table if not exists public.favorites (
    user_id uuid not null references auth.users(id) on delete cascade,
    medicine_id text not null references public.medicines(id) on delete cascade,
    created_at timestamptz not null default now(),
    primary key (user_id, medicine_id)
);

-- RLS Policies
alter table public.medicine_categories enable row level security;
alter table public.medicines enable row level security;
alter table public.medicine_images enable row level security;
alter table public.pharmacy_inventory enable row level security;
alter table public.inventory_transactions enable row level security;
alter table public.customer_addresses enable row level security;
alter table public.customer_preferences enable row level security;
alter table public.favorites enable row level security;

drop policy if exists "categories_public_read" on public.medicine_categories;
create policy "categories_public_read" on public.medicine_categories for select to anon, authenticated using (is_active = true);

drop policy if exists "medicines_public_read" on public.medicines;
create policy "medicines_public_read" on public.medicines for select to anon, authenticated using (deleted_at is null);
drop policy if exists "medicines_partner_admin_write" on public.medicines;
create policy "medicines_partner_admin_write" on public.medicines for all to authenticated
    using (public.is_admin_or_super() or public.my_pharmacy_id() is not null)
    with check (public.is_admin_or_super() or public.my_pharmacy_id() is not null);

drop policy if exists "med_images_read" on public.medicine_images;
create policy "med_images_read" on public.medicine_images for select to anon, authenticated using (true);

drop policy if exists "ph_inventory_read" on public.pharmacy_inventory;
create policy "ph_inventory_read" on public.pharmacy_inventory for select to anon, authenticated using (true);
drop policy if exists "ph_inventory_write" on public.pharmacy_inventory;
create policy "ph_inventory_write" on public.pharmacy_inventory for all to authenticated
    using (pharmacy_id = public.my_pharmacy_id() or public.is_admin_or_super())
    with check (pharmacy_id = public.my_pharmacy_id() or public.is_admin_or_super());

drop policy if exists "inv_tx_scoped" on public.inventory_transactions;
create policy "inv_tx_scoped" on public.inventory_transactions for all to authenticated
    using (pharmacy_id = public.my_pharmacy_id() or public.is_admin_or_super())
    with check (pharmacy_id = public.my_pharmacy_id() or public.is_admin_or_super());

drop policy if exists "addresses_own" on public.customer_addresses;
create policy "addresses_own" on public.customer_addresses for all to authenticated
    using (auth.uid() = user_id or public.is_admin_or_super())
    with check (auth.uid() = user_id or public.is_admin_or_super());

drop policy if exists "prefs_own" on public.customer_preferences;
create policy "prefs_own" on public.customer_preferences for all to authenticated
    using (auth.uid() = user_id) with check (auth.uid() = user_id);

drop policy if exists "favorites_own" on public.favorites;
create policy "favorites_own" on public.favorites for all to authenticated
    using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- Atomic Stock Adjustment RPC
create or replace function public.adjust_pharmacy_stock_atomic(
    p_medicine_id text,
    p_delta int,
    p_reason text default 'manual_adjust'
)
returns int language plpgsql security definer set search_path = public as $$
declare
    v_ph_id text := public.my_pharmacy_id();
    v_next_stock int;
begin
    if v_ph_id is null and not public.is_admin_or_super() then
        raise exception 'Only active pharmacy partners or admins can modify inventory';
    end if;

    update public.medicines
       set stock = greatest(0, stock + p_delta),
           updated_at = now()
     where id = p_medicine_id
    returning stock into v_next_stock;

    if v_next_stock is null then
        raise exception 'Medicine % not found', p_medicine_id;
    end if;

    if v_ph_id is not null then
        insert into public.inventory_transactions (pharmacy_id, medicine_id, delta_qty, reason, actor_user_id)
        values (v_ph_id, p_medicine_id, p_delta, p_reason, auth.uid());
    end if;

    return v_next_stock;
end;
$$;

grant execute on function public.adjust_pharmacy_stock_atomic(text, int, text) to authenticated;
