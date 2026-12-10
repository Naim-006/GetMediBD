-- =============================================================================
-- Migration 0003: Carts, Multi-Vendor Orders & Prescription Workflows
-- =============================================================================

create table if not exists public.carts (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null unique references auth.users(id) on delete cascade,
    coupon_code text not null default '',
    updated_at timestamptz not null default now()
);

create table if not exists public.cart_items (
    id uuid primary key default gen_random_uuid(),
    cart_id uuid not null references public.carts(id) on delete cascade,
    medicine_id text not null references public.medicines(id) on delete cascade,
    pharmacy_id text not null references public.pharmacies(id) on delete cascade,
    pack_label text not null default 'Standard',
    unit_price numeric not null check (unit_price >= 0),
    quantity int not null default 1 check (quantity > 0),
    saved_for_later boolean not null default false,
    created_at timestamptz not null default now(),
    constraint uq_cart_line unique (cart_id, medicine_id, pharmacy_id, pack_label, saved_for_later)
);

create table if not exists public.orders (
    id text primary key,
    customer_user_id uuid references auth.users(id) on delete set null,
    checkout_group_id uuid,
    customer_name text not null,
    customer_area text not null,
    customer_phone text not null default '',
    pharmacy_id text not null references public.pharmacies(id),
    pharmacy_name text not null,
    rider_id text,
    rider_name text not null default 'Unassigned',
    status text not null default 'New Order' check (status in (
        'New Order', 'Pending Rx', 'Pending Payment', 'Accepted', 'Preparing',
        'Ready for Rider', 'Rider Assigned', 'Picked Up', 'Delivered', 'Cancelled', 'Rejected'
    )),
    rx_status text not null default 'Not Required',
    cold_chain boolean not null default false,
    temp_reading text not null default '21.5°C',
    payment_method text not null default 'COD',
    payment_status text not null default 'unpaid' check (payment_status in ('unpaid', 'pending', 'paid', 'failed', 'refunded')),
    delivery_otp text not null default lpad((1000 + floor(random() * 9000))::int::text, 4, '0'),
    created_at_label text not null default 'Just now',
    subtotal numeric not null default 0 check (subtotal >= 0),
    delivery_fee numeric not null default 40 check (delivery_fee >= 0),
    cold_surcharge numeric not null default 0 check (cold_surcharge >= 0),
    discount numeric not null default 0 check (discount >= 0),
    total numeric not null default 0 check (total >= 0),
    items jsonb not null default '[]'::jsonb,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists idx_orders_customer on public.orders (customer_user_id, created_at desc);
create index if not exists idx_orders_pharmacy on public.orders (pharmacy_id, status, created_at desc);

create table if not exists public.order_items (
    id uuid primary key default gen_random_uuid(),
    order_id text not null references public.orders(id) on delete cascade,
    medicine_id text not null,
    medicine_name text not null,
    pack_label text not null default '',
    quantity int not null check (quantity > 0),
    unit_price numeric not null check (unit_price >= 0),
    line_total numeric generated always as (quantity * unit_price) stored
);

create table if not exists public.order_status_history (
    id uuid primary key default gen_random_uuid(),
    order_id text not null references public.orders(id) on delete cascade,
    status text not null,
    actor_role text not null,
    actor_user_id uuid references auth.users(id),
    note text not null default '',
    created_at timestamptz not null default now()
);

create table if not exists public.pharmacy_order_assignments (
    order_id text primary key references public.orders(id) on delete cascade,
    pharmacy_id text not null references public.pharmacies(id),
    accepted_at timestamptz,
    ready_at timestamptz,
    rejected_reason text
);

-- Prescriptions
create table if not exists public.prescriptions (
    id text primary key,
    user_id uuid references auth.users(id) on delete set null,
    order_id text references public.orders(id) on delete set null,
    customer_name text not null,
    area text not null default '',
    pharmacy_id text not null references public.pharmacies(id),
    pharmacy_name text not null,
    doctor_name text not null default '',
    bmdc_reg text not null default '',
    hospital text not null default '',
    urgency text not null default 'Standard',
    ocr_confidence int not null default 0,
    status text not null default 'Pending Review' check (status in ('Pending Review', 'Quoted', 'Verified', 'Rejected')),
    submitted_at text not null default 'Just now',
    clinical_notes text not null default '',
    lines jsonb not null default '[]'::jsonb,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.prescription_items (
    id uuid primary key default gen_random_uuid(),
    prescription_id text not null references public.prescriptions(id) on delete cascade,
    medicine_id text,
    medicine_name text not null,
    dosage_instruction text not null default '',
    quantity int not null default 1 check (quantity > 0),
    is_pharmacist_verified boolean not null default false
);

create table if not exists public.prescription_quotes (
    id uuid primary key default gen_random_uuid(),
    prescription_id text not null references public.prescriptions(id) on delete cascade,
    pharmacy_id text not null references public.pharmacies(id),
    quoted_total numeric not null check (quoted_total >= 0),
    notes text not null default '',
    created_by uuid references auth.users(id),
    created_at timestamptz not null default now()
);

create table if not exists public.prescription_attachments (
    id uuid primary key default gen_random_uuid(),
    prescription_id text not null references public.prescriptions(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    bucket_id text not null default 'customer-prescriptions',
    storage_path text not null,
    mime_type text not null default 'image/jpeg',
    created_at timestamptz not null default now()
);

-- RLS Policies
alter table public.carts enable row level security;
alter table public.cart_items enable row level security;
alter table public.orders enable row level security;
alter table public.order_items enable row level security;
alter table public.order_status_history enable row level security;
alter table public.pharmacy_order_assignments enable row level security;
alter table public.prescriptions enable row level security;
alter table public.prescription_items enable row level security;
alter table public.prescription_quotes enable row level security;
alter table public.prescription_attachments enable row level security;

drop policy if exists "carts_own" on public.carts;
create policy "carts_own" on public.carts for all to authenticated
    using (auth.uid() = user_id) with check (auth.uid() = user_id);

drop policy if exists "cart_items_own" on public.cart_items;
create policy "cart_items_own" on public.cart_items for all to authenticated
    using (exists (select 1 from public.carts c where c.id = cart_id and c.user_id = auth.uid()))
    with check (exists (select 1 from public.carts c where c.id = cart_id and c.user_id = auth.uid()));

drop policy if exists "orders_select_scoped" on public.orders;
create policy "orders_select_scoped" on public.orders for select to authenticated
    using (
        auth.uid() = customer_user_id
        or pharmacy_id = public.my_pharmacy_id()
        or rider_id = public.my_rider_id()
        or public.is_admin_or_super()
    );
drop policy if exists "orders_insert_customer" on public.orders;
create policy "orders_insert_customer" on public.orders for insert to authenticated
    with check (auth.uid() = customer_user_id or public.is_admin_or_super());
drop policy if exists "orders_update_scoped" on public.orders;
create policy "orders_update_scoped" on public.orders for update to authenticated
    using (
        auth.uid() = customer_user_id
        or pharmacy_id = public.my_pharmacy_id()
        or rider_id = public.my_rider_id()
        or public.is_admin_or_super()
    );

drop policy if exists "order_items_scoped" on public.order_items;
create policy "order_items_scoped" on public.order_items for all to authenticated
    using (exists (select 1 from public.orders o where o.id = order_id and (
        o.customer_user_id = auth.uid() or o.pharmacy_id = public.my_pharmacy_id()
        or o.rider_id = public.my_rider_id() or public.is_admin_or_super()
    )))
    with check (exists (select 1 from public.orders o where o.id = order_id and (
        o.customer_user_id = auth.uid() or public.is_admin_or_super()
    )));

drop policy if exists "order_history_scoped" on public.order_status_history;
create policy "order_history_scoped" on public.order_status_history for all to authenticated
    using (exists (select 1 from public.orders o where o.id = order_id and (
        o.customer_user_id = auth.uid() or o.pharmacy_id = public.my_pharmacy_id()
        or o.rider_id = public.my_rider_id() or public.is_admin_or_super()
    )))
    with check (auth.uid() is not null);

drop policy if exists "ph_assignments_scoped" on public.pharmacy_order_assignments;
create policy "ph_assignments_scoped" on public.pharmacy_order_assignments for all to authenticated
    using (pharmacy_id = public.my_pharmacy_id() or public.is_admin_or_super())
    with check (pharmacy_id = public.my_pharmacy_id() or public.is_admin_or_super());

drop policy if exists "prescriptions_scoped" on public.prescriptions;
create policy "prescriptions_scoped" on public.prescriptions for all to authenticated
    using (auth.uid() = user_id or pharmacy_id = public.my_pharmacy_id() or public.is_admin_or_super())
    with check (auth.uid() = user_id or pharmacy_id = public.my_pharmacy_id() or public.is_admin_or_super());

drop policy if exists "rx_items_scoped" on public.prescription_items;
create policy "rx_items_scoped" on public.prescription_items for all to authenticated
    using (exists (select 1 from public.prescriptions p where p.id = prescription_id and (
        p.user_id = auth.uid() or p.pharmacy_id = public.my_pharmacy_id() or public.is_admin_or_super()
    )))
    with check (auth.uid() is not null);

drop policy if exists "rx_quotes_scoped" on public.prescription_quotes;
create policy "rx_quotes_scoped" on public.prescription_quotes for all to authenticated
    using (pharmacy_id = public.my_pharmacy_id() or public.is_admin_or_super()
        or exists (select 1 from public.prescriptions p where p.id = prescription_id and p.user_id = auth.uid()))
    with check (pharmacy_id = public.my_pharmacy_id() or public.is_admin_or_super());

drop policy if exists "rx_attachments_scoped" on public.prescription_attachments;
create policy "rx_attachments_scoped" on public.prescription_attachments for all to authenticated
    using (auth.uid() = user_id or public.is_admin_or_super()
        or exists (select 1 from public.prescriptions p where p.id = prescription_id and p.pharmacy_id = public.my_pharmacy_id()))
    with check (auth.uid() = user_id);

-- Atomic Multi-Vendor Checkout RPC (splits grouped pharmacy orders cleanly in 1 DB transaction)
create or replace function public.checkout_cart_multi_vendor(
    p_customer_name text,
    p_customer_area text,
    p_customer_phone text,
    p_payment_method text,
    p_urgent boolean,
    p_slot_label text,
    p_items jsonb
)
returns jsonb language plpgsql security definer set search_path = public as $$
declare
    v_uid uuid := auth.uid();
    v_group uuid := gen_random_uuid();
    v_ph record;
    v_item jsonb;
    v_order_id text;
    v_sub numeric;
    v_del numeric;
    v_cold numeric;
    v_total numeric;
    v_has_cold boolean;
    v_has_rx boolean;
    v_otp text;
    v_status text;
    v_pay_status text;
    v_created_ids text[] := array[]::text[];
    v_delivery_fee numeric := 40;
    v_cold_fee numeric := 25;
begin
    if v_uid is null then raise exception 'Authentication required for checkout'; end if;
    if p_items is null or jsonb_array_length(p_items) = 0 then
        raise exception 'Cannot place order with empty cart';
    end if;

    select express_delivery_fee, cold_chain_surcharge into v_delivery_fee, v_cold_fee
      from public.platform_settings where id = 1;
    v_delivery_fee := coalesce(v_delivery_fee, 40) + (case when p_urgent then 20 else 0 end);
    v_cold_fee := coalesce(v_cold_fee, 25);

    for v_ph in
        select distinct coalesce(elem ->> 'pharmacy_id', 'p1') as ph_id
        from jsonb_array_elements(p_items) as elem
    loop
        v_sub := 0;
        v_has_cold := false;
        v_has_rx := false;

        for v_item in select * from jsonb_array_elements(p_items)
        loop
            if coalesce(v_item ->> 'pharmacy_id', 'p1') = v_ph.ph_id then
                v_sub := v_sub + ((v_item ->> 'unit_price')::numeric * greatest(1, (v_item ->> 'quantity')::int));
                if coalesce((v_item ->> 'cold_chain')::boolean, false) then v_has_cold := true; end if;
                if coalesce((v_item ->> 'rx_required')::boolean, false) then v_has_rx := true; end if;
            end if;
        end loop;

        v_cold := case when v_has_cold then v_cold_fee else 0 end;
        v_del := v_delivery_fee;
        v_total := v_sub + v_del + v_cold;
        v_order_id := 'GMB-' || (100000 + floor(random() * 899999))::int::text;
        v_otp := lpad((1000 + floor(random() * 9000))::int::text, 4, '0');
        v_pay_status := case when upper(p_payment_method) = 'COD' then 'unpaid' else 'pending' end;
        v_status := case
            when v_has_rx then 'Pending Rx'
            when upper(p_payment_method) <> 'COD' then 'Pending Payment'
            else 'New Order'
        end;

        insert into public.orders (
            id, customer_user_id, checkout_group_id, customer_name, customer_area, customer_phone,
            pharmacy_id, pharmacy_name, status, rx_status, cold_chain, temp_reading,
            payment_method, payment_status, delivery_otp, created_at_label,
            subtotal, delivery_fee, cold_surcharge, discount, total, items
        )
        select v_order_id, v_uid, v_group, p_customer_name, p_customer_area, p_customer_phone,
               v_ph.ph_id, coalesce(p.name || ' · ' || p.branch, 'Verified Pharmacy'),
               v_status, case when v_has_rx then 'Pending Review' else 'Not Required' end,
               v_has_cold, case when v_has_cold then '4.2°C' else '21.5°C' end,
               p_payment_method, v_pay_status, v_otp, 'Just now · ' || p_slot_label,
               v_sub, v_del, v_cold, 0, v_total,
               coalesce((
                   select jsonb_agg(jsonb_build_object(
                       'medicineId', el ->> 'medicine_id',
                       'medicineName', el ->> 'medicine_name',
                       'packLabel', coalesce(el ->> 'pack_label', ''),
                       'quantity', greatest(1, (el ->> 'quantity')::int),
                       'unitPrice', (el ->> 'unit_price')::numeric
                   ))
                   from jsonb_array_elements(p_items) el
                   where coalesce(el ->> 'pharmacy_id', 'p1') = v_ph.ph_id
               ), '[]'::jsonb)
        from public.pharmacies p where p.id = v_ph.ph_id;

        insert into public.order_items (order_id, medicine_id, medicine_name, pack_label, quantity, unit_price)
        select v_order_id, el ->> 'medicine_id', el ->> 'medicine_name', coalesce(el ->> 'pack_label', ''),
               greatest(1, (el ->> 'quantity')::int), (el ->> 'unit_price')::numeric
        from jsonb_array_elements(p_items) el
        where coalesce(el ->> 'pharmacy_id', 'p1') = v_ph.ph_id;

        insert into public.order_status_history (order_id, status, actor_role, actor_user_id, note)
        values (v_order_id, v_status, 'customer', v_uid, 'Placed via multi-vendor checkout');

        insert into public.pharmacy_order_assignments (order_id, pharmacy_id)
        values (v_order_id, v_ph.ph_id);

        v_created_ids := array_append(v_created_ids, v_order_id);
    end loop;

    return jsonb_build_object('checkout_group_id', v_group, 'order_ids', to_jsonb(v_created_ids));
end;
$$;

grant execute on function public.checkout_cart_multi_vendor(text, text, text, text, boolean, text, jsonb) to authenticated;
