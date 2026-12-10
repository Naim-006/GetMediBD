-- =============================================================================
-- Migration 0005: Communication, Support, Reviews, Realtime & Initial Seed
-- =============================================================================

create table if not exists public.notifications (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    portal text not null default 'Customer',
    title text not null,
    body text not null,
    deep_link text,
    is_read boolean not null default false,
    created_at timestamptz not null default now()
);

create index if not exists idx_notifications_user_unread on public.notifications (user_id, is_read, created_at desc);

create table if not exists public.notification_preferences (
    user_id uuid primary key references auth.users(id) on delete cascade,
    order_updates boolean not null default true,
    prescription_quotes boolean not null default true,
    promotional_offers boolean not null default false,
    updated_at timestamptz not null default now()
);

create table if not exists public.device_tokens (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    fcm_token text not null unique,
    platform text not null default 'android',
    updated_at timestamptz not null default now()
);

create table if not exists public.support_tickets (
    id text primary key,
    user_id uuid references auth.users(id) on delete set null,
    order_id text not null default '',
    customer_name text not null,
    subject text not null,
    status text not null default 'Open' check (status in ('Open', 'In Progress', 'Refunded', 'Escalated', 'Resolved')),
    priority text not null default 'Normal' check (priority in ('Low', 'Normal', 'High', 'Urgent')),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.reviews (
    id text primary key,
    user_id uuid references auth.users(id) on delete set null,
    target_id text not null,
    author_name text not null,
    rating numeric not null default 5 check (rating >= 1 and rating <= 5),
    comment text not null,
    created_at_label text not null default 'Just now',
    pharmacy_reply text not null default '',
    created_at timestamptz not null default now()
);

-- RLS Policies
alter table public.notifications enable row level security;
alter table public.notification_preferences enable row level security;
alter table public.device_tokens enable row level security;
alter table public.support_tickets enable row level security;
alter table public.reviews enable row level security;

drop policy if exists "notifications_own" on public.notifications;
create policy "notifications_own" on public.notifications for all to authenticated
    using (auth.uid() = user_id or public.is_admin_or_super())
    with check (auth.uid() = user_id or public.is_admin_or_super());

drop policy if exists "notif_prefs_own" on public.notification_preferences;
create policy "notif_prefs_own" on public.notification_preferences for all to authenticated
    using (auth.uid() = user_id) with check (auth.uid() = user_id);

drop policy if exists "device_tokens_own" on public.device_tokens;
create policy "device_tokens_own" on public.device_tokens for all to authenticated
    using (auth.uid() = user_id) with check (auth.uid() = user_id);

drop policy if exists "tickets_scoped" on public.support_tickets;
create policy "tickets_scoped" on public.support_tickets for all to authenticated
    using (auth.uid() = user_id or public.is_admin_or_super())
    with check (auth.uid() = user_id or public.is_admin_or_super());

drop policy if exists "reviews_public_read" on public.reviews;
create policy "reviews_public_read" on public.reviews for select to anon, authenticated using (true);
drop policy if exists "reviews_auth_insert" on public.reviews;
create policy "reviews_auth_insert" on public.reviews for insert to authenticated
    with check (auth.uid() = user_id);
drop policy if exists "reviews_partner_reply" on public.reviews;
create policy "reviews_partner_reply" on public.reviews for update to authenticated
    using (public.my_pharmacy_id() is not null or public.is_admin_or_super());

-- Enable Realtime on live operational tables (safe idempotent DO block)
do $$
begin
    if not exists (select 1 from pg_publication_tables where pubname = 'supabase_realtime' and tablename = 'orders') then
        alter publication supabase_realtime add table public.orders;
    end if;
    if not exists (select 1 from pg_publication_tables where pubname = 'supabase_realtime' and tablename = 'deliveries') then
        alter publication supabase_realtime add table public.deliveries;
    end if;
    if not exists (select 1 from pg_publication_tables where pubname = 'supabase_realtime' and tablename = 'notifications') then
        alter publication supabase_realtime add table public.notifications;
    end if;
exception when others then
    null;
end $$;

-- Initial Reference Seed Data (Idempotent)
insert into public.platform_settings (id, commission_pct, express_delivery_fee, cold_chain_surcharge, cold_chain_routing, ai_ocr_simulation_enabled, cod_enabled, maintenance_mode)
values (1, 12, 40, 25, true, false, true, false)
on conflict (id) do nothing;

insert into public.medicine_categories (id, name, sort_order) values
('c1', 'Daily Relief', 1),
('c2', 'Daily Nutrition', 2),
('c3', 'Gastro Care', 3),
('c4', 'Vitamins', 4),
('c5', 'Skin & Care', 5),
('c6', 'Devices', 6)
on conflict (id) do nothing;

insert into public.pharmacies (id, name, branch, address, dgda_license, pharmacist_reg, rating, review_count, eta, eta_minutes, distance, delivery_fee, verified, is_open, status, cold_chain_capable)
values
('p1', 'Lazz Pharma', 'Mirpur 10', 'Begum Rokeya Sarani, Mirpur 10, Dhaka', 'DGDA-DHK-48291', 'PCB-A-14920', 4.9, 1640, '25 min', 25, '0.8 km', 40, true, true, 'Verified', true),
('p2', 'Tamanna Pharmacy', 'Dhanmondi 27', 'Satmasjid Road, Dhanmondi 27, Dhaka', 'DGDA-DHK-39102', 'PCB-A-11803', 4.8, 1210, '32 min', 32, '2.3 km', 40, true, true, 'Verified', true),
('p3', 'Wellbeing Care', 'Gulshan 2', 'Road 71, Circle 2, Gulshan, Dhaka', 'DGDA-DHK-51904', 'PCB-A-18211', 4.9, 940, '28 min', 28, '3.4 km', 40, true, true, 'Verified', true),
('p4', 'Model Pharmacy', 'Uttara Sector 7', 'Sonargaon Janapath, Sector 7, Uttara', 'DGDA-DHK-44120', 'PCB-A-13245', 4.7, 720, '40 min', 40, '4.9 km', 40, true, true, 'Verified', false)
on conflict (id) do nothing;
