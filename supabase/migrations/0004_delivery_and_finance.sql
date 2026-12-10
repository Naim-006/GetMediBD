-- =============================================================================
-- Migration 0004: Delivery Dispatch, Telemetry, Finance & Atomic Rider RPCs
-- =============================================================================

create table if not exists public.platform_settings (
    id int primary key default 1,
    commission_pct int not null default 12 check (commission_pct >= 0 and commission_pct <= 50),
    express_delivery_fee numeric not null default 40 check (express_delivery_fee >= 0),
    cold_chain_surcharge numeric not null default 25 check (cold_chain_surcharge >= 0),
    cold_chain_routing boolean not null default true,
    ai_ocr_simulation_enabled boolean not null default true,
    cod_enabled boolean not null default true,
    maintenance_mode boolean not null default false,
    updated_at timestamptz not null default now()
);

create table if not exists public.deliveries (
    id text primary key,
    order_id text not null unique references public.orders(id) on delete cascade,
    pharmacy_id text not null references public.pharmacies(id),
    pharmacy_name text not null,
    pharmacy_address text not null default '',
    pharmacy_phone text not null default '',
    customer_name text not null,
    customer_phone text not null default '',
    delivery_address text not null,
    rider_id text,
    status text not null default 'AVAILABLE' check (status in ('AVAILABLE', 'ASSIGNED', 'PICKED_UP', 'IN_TRANSIT', 'DELIVERED', 'CANCELLED')),
    delivery_fee numeric not null default 60 check (delivery_fee >= 0),
    cod_amount numeric not null default 0 check (cod_amount >= 0),
    is_cod boolean not null default false,
    distance_km numeric not null default 2.0,
    pickup_otp text not null default '3812',
    delivery_otp text not null default '4829',
    medicines_summary text not null default '',
    assigned_time text,
    picked_up_time text,
    delivered_time text,
    proof_photo_uri text,
    version int not null default 1,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists idx_deliveries_status_rider on public.deliveries (status, rider_id);

create table if not exists public.rider_assignments (
    id uuid primary key default gen_random_uuid(),
    delivery_id text not null references public.deliveries(id) on delete cascade,
    rider_id text not null,
    assigned_at timestamptz not null default now(),
    released_at timestamptz
);

create table if not exists public.rider_locations (
    rider_id text primary key,
    user_id uuid references auth.users(id) on delete cascade,
    delivery_id text references public.deliveries(id) on delete set null,
    latitude double precision not null,
    longitude double precision not null,
    heading real,
    recorded_at timestamptz not null default now()
);

create table if not exists public.delivery_status_history (
    id uuid primary key default gen_random_uuid(),
    delivery_id text not null references public.deliveries(id) on delete cascade,
    status text not null,
    actor_user_id uuid references auth.users(id),
    created_at timestamptz not null default now()
);

create table if not exists public.delivery_proofs (
    id uuid primary key default gen_random_uuid(),
    delivery_id text not null references public.deliveries(id) on delete cascade,
    rider_user_id uuid not null references auth.users(id),
    bucket_id text not null default 'delivery-proofs',
    storage_path text not null,
    otp_verified boolean not null default false,
    cod_collected boolean not null default false,
    created_at timestamptz not null default now()
);

-- Finance & Settlement Tables
create table if not exists public.payments (
    id uuid primary key default gen_random_uuid(),
    checkout_group_id uuid,
    order_id text references public.orders(id) on delete cascade,
    user_id uuid not null references auth.users(id),
    provider text not null check (provider in ('bkash', 'nagad', 'sslcommerz', 'cod')),
    amount numeric not null check (amount >= 0),
    currency text not null default 'BDT',
    idempotency_key text not null unique,
    status text not null default 'initiated' check (status in ('initiated', 'pending', 'verified', 'failed', 'refunded')),
    provider_reference text,
    created_at timestamptz not null default now(),
    verified_at timestamptz
);

create table if not exists public.payment_transactions (
    id uuid primary key default gen_random_uuid(),
    payment_id uuid not null references public.payments(id) on delete cascade,
    event_type text not null,
    payload jsonb not null default '{}'::jsonb,
    created_at timestamptz not null default now()
);

create table if not exists public.refunds (
    id uuid primary key default gen_random_uuid(),
    payment_id uuid not null references public.payments(id) on delete cascade,
    order_id text not null references public.orders(id),
    amount numeric not null check (amount > 0),
    reason text not null,
    status text not null default 'requested' check (status in ('requested', 'approved', 'processed', 'rejected')),
    reviewed_by uuid references auth.users(id),
    created_at timestamptz not null default now()
);

create table if not exists public.commissions (
    id uuid primary key default gen_random_uuid(),
    order_id text not null unique references public.orders(id) on delete cascade,
    pharmacy_id text not null references public.pharmacies(id),
    gross_amount numeric not null,
    commission_pct int not null,
    commission_amount numeric not null,
    net_pharmacy_amount numeric not null,
    created_at timestamptz not null default now()
);

create table if not exists public.payout_ledger (
    id uuid primary key default gen_random_uuid(),
    entity_type text not null check (entity_type in ('pharmacy', 'rider')),
    entity_id text not null,
    reference_order_id text references public.orders(id),
    entry_type text not null check (entry_type in ('credit', 'debit', 'payout')),
    amount numeric not null,
    note text not null default '',
    created_at timestamptz not null default now()
);

create table if not exists public.pharmacy_payouts (
    id uuid primary key default gen_random_uuid(),
    pharmacy_id text not null references public.pharmacies(id),
    amount numeric not null check (amount > 0),
    status text not null default 'pending' check (status in ('pending', 'processing', 'settled', 'failed')),
    settled_at timestamptz,
    created_at timestamptz not null default now()
);

create table if not exists public.rider_earnings (
    id uuid primary key default gen_random_uuid(),
    rider_id text not null,
    delivery_id text not null references public.deliveries(id),
    delivery_fee numeric not null check (delivery_fee >= 0),
    cod_collected numeric not null default 0,
    settled boolean not null default false,
    earned_at timestamptz not null default now(),
    constraint uq_rider_earning_delivery unique (delivery_id)
);

-- RLS Policies
alter table public.platform_settings enable row level security;
alter table public.deliveries enable row level security;
alter table public.rider_assignments enable row level security;
alter table public.rider_locations enable row level security;
alter table public.delivery_status_history enable row level security;
alter table public.delivery_proofs enable row level security;
alter table public.payments enable row level security;
alter table public.payment_transactions enable row level security;
alter table public.refunds enable row level security;
alter table public.commissions enable row level security;
alter table public.payout_ledger enable row level security;
alter table public.pharmacy_payouts enable row level security;
alter table public.rider_earnings enable row level security;

drop policy if exists "platform_settings_read" on public.platform_settings;
create policy "platform_settings_read" on public.platform_settings for select to anon, authenticated using (true);
drop policy if exists "platform_settings_superadmin" on public.platform_settings;
create policy "platform_settings_superadmin" on public.platform_settings for all to authenticated
    using (public.is_super_admin()) with check (public.is_super_admin());

drop policy if exists "deliveries_scoped" on public.deliveries;
create policy "deliveries_scoped" on public.deliveries for all to authenticated
    using (
        rider_id = public.my_rider_id()
        or (status = 'AVAILABLE' and public.my_rider_id() is not null)
        or pharmacy_id = public.my_pharmacy_id()
        or public.is_admin_or_super()
        or exists (select 1 from public.orders o where o.id = order_id and o.customer_user_id = auth.uid())
    )
    with check (
        public.my_rider_id() is not null
        or pharmacy_id = public.my_pharmacy_id()
        or public.is_admin_or_super()
    );

drop policy if exists "rider_assignments_scoped" on public.rider_assignments;
create policy "rider_assignments_scoped" on public.rider_assignments for select to authenticated
    using (rider_id = public.my_rider_id() or public.is_admin_or_super());

drop policy if exists "rider_locations_scoped" on public.rider_locations;
create policy "rider_locations_scoped" on public.rider_locations for all to authenticated
    using (
        rider_id = public.my_rider_id()
        or public.is_admin_or_super()
        or exists (
            select 1 from public.deliveries d join public.orders o on o.id = d.order_id
            where d.id = delivery_id and o.customer_user_id = auth.uid()
        )
    )
    with check (rider_id = public.my_rider_id() or auth.uid() = user_id);

drop policy if exists "delivery_history_scoped" on public.delivery_status_history;
create policy "delivery_history_scoped" on public.delivery_status_history for select to authenticated
    using (exists (select 1 from public.deliveries d where d.id = delivery_id and (
        d.rider_id = public.my_rider_id() or d.pharmacy_id = public.my_pharmacy_id() or public.is_admin_or_super()
    )));

drop policy if exists "delivery_proofs_scoped" on public.delivery_proofs;
create policy "delivery_proofs_scoped" on public.delivery_proofs for all to authenticated
    using (auth.uid() = rider_user_id or public.is_admin_or_super())
    with check (auth.uid() = rider_user_id);

drop policy if exists "payments_scoped" on public.payments;
create policy "payments_scoped" on public.payments for select to authenticated
    using (auth.uid() = user_id or public.is_admin_or_super());
drop policy if exists "payments_insert_own" on public.payments;
create policy "payments_insert_own" on public.payments for insert to authenticated
    with check (auth.uid() = user_id and status = 'initiated');

drop policy if exists "payment_tx_scoped" on public.payment_transactions;
create policy "payment_tx_scoped" on public.payment_transactions for select to authenticated
    using (public.is_admin_or_super() or exists (select 1 from public.payments p where p.id = payment_id and p.user_id = auth.uid()));

drop policy if exists "refunds_scoped" on public.refunds;
create policy "refunds_scoped" on public.refunds for all to authenticated
    using (public.is_admin_or_super() or exists (select 1 from public.orders o where o.id = order_id and o.customer_user_id = auth.uid()))
    with check (public.has_admin_permission('perm.disputes.resolve') or exists (select 1 from public.orders o where o.id = order_id and o.customer_user_id = auth.uid()));

drop policy if exists "commissions_scoped" on public.commissions;
create policy "commissions_scoped" on public.commissions for select to authenticated
    using (pharmacy_id = public.my_pharmacy_id() or public.is_admin_or_super());

drop policy if exists "payout_ledger_scoped" on public.payout_ledger;
create policy "payout_ledger_scoped" on public.payout_ledger for select to authenticated
    using ((entity_type = 'pharmacy' and entity_id = public.my_pharmacy_id())
        or (entity_type = 'rider' and entity_id = public.my_rider_id())
        or public.is_admin_or_super());

drop policy if exists "pharmacy_payouts_scoped" on public.pharmacy_payouts;
create policy "pharmacy_payouts_scoped" on public.pharmacy_payouts for select to authenticated
    using (pharmacy_id = public.my_pharmacy_id() or public.is_admin_or_super());

drop policy if exists "rider_earnings_scoped" on public.rider_earnings;
create policy "rider_earnings_scoped" on public.rider_earnings for select to authenticated
    using (rider_id = public.my_rider_id() or public.is_admin_or_super());

-- Atomic Rider Claim RPC (Concurrency-safe: rejects double claim across riders)
create or replace function public.claim_delivery_atomic(p_delivery_id text)
returns jsonb language plpgsql security definer set search_path = public as $$
declare
    v_rider_id text := public.my_rider_id();
    v_del public.deliveries%rowtype;
begin
    if v_rider_id is null then
        raise exception 'Active KYC-approved rider membership required';
    end if;

    update public.deliveries
       set rider_id = v_rider_id,
           status = 'ASSIGNED',
           assigned_time = to_char(now(), 'HH24:MI'),
           version = version + 1,
           updated_at = now()
     where id = p_delivery_id
       and status = 'AVAILABLE'
       and rider_id is null
    returning * into v_del;

    if v_del.id is null then
        raise exception 'Delivery unavailable or already claimed by another rider';
    end if;

    insert into public.rider_assignments (delivery_id, rider_id) values (v_del.id, v_rider_id);
    insert into public.delivery_status_history (delivery_id, status, actor_user_id) values (v_del.id, 'ASSIGNED', auth.uid());

    update public.orders
       set status = 'Rider Assigned',
           rider_id = v_rider_id,
           rider_name = coalesce((select name from public.riders where id = v_rider_id limit 1), v_rider_id),
           updated_at = now()
     where id = v_del.order_id;

    return to_jsonb(v_del);
end;
$$;

grant execute on function public.claim_delivery_atomic(text) to authenticated;

-- Atomic Delivery Completion RPC (Strictly enforces server OTP; zero client backdoors)
create or replace function public.complete_delivery_atomic(
    p_delivery_id text,
    p_delivery_otp text,
    p_proof_path text
)
returns boolean language plpgsql security definer set search_path = public as $$
declare
    v_rider_id text := public.my_rider_id();
    v_del public.deliveries%rowtype;
begin
    if v_rider_id is null then
        raise exception 'Active rider credentials required';
    end if;

    select * into v_del from public.deliveries where id = p_delivery_id for update;
    if v_del.id is null or v_del.rider_id is distinct from v_rider_id then
        raise exception 'Delivery not assigned to current rider';
    end if;

    if trim(coalesce(p_delivery_otp, '')) <> trim(v_del.delivery_otp) then
        raise exception 'Invalid customer delivery OTP';
    end if;

    update public.deliveries
       set status = 'DELIVERED',
           delivered_time = to_char(now(), 'HH24:MI'),
           proof_photo_uri = p_proof_path,
           version = version + 1,
           updated_at = now()
     where id = v_del.id;

    insert into public.delivery_proofs (delivery_id, rider_user_id, storage_path, otp_verified, cod_collected)
    values (v_del.id, auth.uid(), coalesce(p_proof_path, ''), true, v_del.is_cod);

    insert into public.delivery_status_history (delivery_id, status, actor_user_id)
    values (v_del.id, 'DELIVERED', auth.uid());

    update public.orders
       set status = 'Delivered',
           payment_status = case when upper(payment_method) = 'COD' then 'paid' else payment_status end,
           updated_at = now()
     where id = v_del.order_id;

    insert into public.rider_earnings (rider_id, delivery_id, delivery_fee, cod_collected)
    values (v_rider_id, v_del.id, v_del.delivery_fee, case when v_del.is_cod then v_del.cod_amount else 0 end)
    on conflict (delivery_id) do nothing;

    update public.riders set completed_trips = completed_trips + 1 where id = v_rider_id;

    return true;
end;
$$;

grant execute on function public.complete_delivery_atomic(text, text, text) to authenticated;
