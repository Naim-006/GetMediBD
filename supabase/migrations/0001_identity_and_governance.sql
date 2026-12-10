-- =============================================================================
-- Migration 0001: Identity, RBAC, Partner Entities, Verification & Audit
-- Project: GetMediBD (dvmlzgwkwbrndvtslwtb)
-- =============================================================================

create extension if not exists pgcrypto;

-- 1. Core Identity & Roles
create table if not exists public.profiles (
    id uuid primary key default gen_random_uuid(),
    auth_user_id uuid not null unique references auth.users(id) on delete cascade,
    full_name text not null default '',
    phone_e164 text,
    phone_verified boolean not null default false,
    default_area text not null default 'Mirpur 10, Dhaka',
    avatar_storage_path text,
    deleted_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create unique index if not exists idx_profiles_verified_phone_unique
    on public.profiles (phone_e164)
    where phone_e164 is not null and phone_verified = true;

create table if not exists public.user_roles (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    role text not null check (role in ('customer', 'pharmacy', 'rider', 'admin', 'super_admin')),
    status text not null default 'pending' check (status in ('pending', 'active', 'action_required', 'rejected', 'suspended')),
    scoped_entity_id text,
    status_reason text,
    assigned_by uuid references auth.users(id),
    assigned_at timestamptz not null default now(),
    constraint uq_user_role unique (user_id, role)
);

create index if not exists idx_user_roles_user_status on public.user_roles (user_id, status);

create table if not exists public.account_status (
    user_id uuid primary key references auth.users(id) on delete cascade,
    status text not null default 'unverified' check (status in ('unverified', 'active', 'restricted', 'suspended', 'blocked', 'deactivated')),
    reason_code text,
    updated_at timestamptz not null default now()
);

create table if not exists public.admin_permissions (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    permission_key text not null check (permission_key in (
        'perm.orders.view', 'perm.kyc.manage', 'perm.disputes.resolve',
        'perm.orders.reassign', 'perm.users.view', 'perm.catalog.manage',
        'perm.reports.view', 'perm.super.admins', 'perm.super.economics',
        'perm.super.maintenance', 'perm.super.audit'
    )),
    granted_by uuid references auth.users(id),
    granted_at timestamptz not null default now(),
    constraint uq_admin_permission unique (user_id, permission_key)
);

create table if not exists public.auth_audit_events (
    id uuid primary key default gen_random_uuid(),
    user_id uuid references auth.users(id) on delete set null,
    event_type text not null,
    actor_role text,
    actor_name text,
    detail text,
    metadata jsonb not null default '{}'::jsonb,
    created_at timestamptz not null default now()
);

create index if not exists idx_audit_events_created on public.auth_audit_events (created_at desc);

-- 2. Pharmacies, Branches & Riders
create table if not exists public.pharmacies (
    id text primary key,
    owner_user_id uuid references auth.users(id) on delete set null,
    name text not null,
    branch text not null default '',
    address text not null default '',
    dgda_license text not null default '',
    pharmacist_reg text not null default '',
    rating numeric not null default 4.8 check (rating >= 0 and rating <= 5),
    review_count int not null default 0,
    eta text not null default '25 min',
    eta_minutes int not null default 25,
    distance text not null default '1.2 km',
    delivery_fee numeric not null default 40.0 check (delivery_fee >= 0),
    operating_hours text not null default 'Open 24 Hours',
    verified boolean not null default false,
    is_open boolean not null default false,
    status text not null default 'Pending Review' check (status in ('Pending Review', 'Verified', 'Action Required', 'Rejected', 'Suspended')),
    cold_chain_capable boolean not null default false,
    deleted_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.pharmacy_branches (
    id uuid primary key default gen_random_uuid(),
    pharmacy_id text not null references public.pharmacies(id) on delete cascade,
    branch_name text not null,
    area text not null,
    address text not null,
    latitude double precision,
    longitude double precision,
    phone text not null default '',
    is_primary boolean not null default false,
    created_at timestamptz not null default now()
);

create table if not exists public.riders (
    id text primary key,
    user_id uuid references auth.users(id) on delete set null,
    name text not null,
    phone text not null default '',
    vehicle text not null default 'Motorbike',
    plate_no text not null default '',
    zone text not null default 'Mirpur & Dhanmondi, Dhaka',
    status text not null default 'Pending KYC' check (status in ('Pending KYC', 'Verified', 'Action Required', 'Rejected', 'Suspended')),
    is_online boolean not null default false,
    rating numeric not null default 4.9 check (rating >= 0 and rating <= 5),
    completed_trips int not null default 0,
    deleted_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

-- Keep legacy alias view/table compatibility if queried directly
create table if not exists public.rider_applicants (
    id text primary key,
    user_id uuid references auth.users(id) on delete set null,
    name text not null,
    phone text not null default '',
    vehicle text not null default 'Motorbike',
    plate_no text not null default '',
    zone text not null default 'Dhaka',
    status text not null default 'Pending KYC',
    rating numeric not null default 4.9,
    completed_trips int not null default 0,
    created_at timestamptz not null default now()
);

create table if not exists public.verification_documents (
    id uuid primary key default gen_random_uuid(),
    applicant_user_id uuid not null references auth.users(id) on delete cascade,
    portal_type text not null check (portal_type in ('pharmacy', 'rider')),
    entity_id text not null,
    doc_type text not null,
    bucket_id text not null,
    storage_path text not null,
    mime_type text not null default 'image/jpeg',
    verification_status text not null default 'pending' check (verification_status in ('pending', 'approved', 'rejected')),
    reviewer_note text,
    created_at timestamptz not null default now()
);

create table if not exists public.approval_requests (
    id uuid primary key default gen_random_uuid(),
    applicant_user_id uuid not null references auth.users(id) on delete cascade,
    target_role text not null check (target_role in ('pharmacy', 'rider')),
    entity_id text not null,
    status text not null default 'pending' check (status in ('pending', 'approved', 'action_required', 'rejected')),
    reviewer_id uuid references auth.users(id),
    review_note text,
    created_at timestamptz not null default now(),
    reviewed_at timestamptz
);

-- 3. Non-Recursive Authoritative Role & Permission Predicates
create or replace function public.is_admin_or_super()
returns boolean language sql security definer stable set search_path = public as $$
    select exists (
        select 1 from public.user_roles
        where user_id = auth.uid() and role in ('admin', 'super_admin') and status = 'active'
    );
$$;

create or replace function public.is_super_admin()
returns boolean language sql security definer stable set search_path = public as $$
    select exists (
        select 1 from public.user_roles
        where user_id = auth.uid() and role = 'super_admin' and status = 'active'
    );
$$;

create or replace function public.has_admin_permission(p_key text)
returns boolean language sql security definer stable set search_path = public as $$
    select public.is_super_admin() or exists (
        select 1 from public.user_roles ur
        join public.admin_permissions ap on ap.user_id = ur.user_id
        where ur.user_id = auth.uid() and ur.role = 'admin' and ur.status = 'active'
          and ap.permission_key = p_key
    );
$$;

create or replace function public.my_pharmacy_id()
returns text language sql security definer stable set search_path = public as $$
    select scoped_entity_id from public.user_roles
    where user_id = auth.uid() and role = 'pharmacy' and status = 'active' limit 1;
$$;

create or replace function public.my_rider_id()
returns text language sql security definer stable set search_path = public as $$
    select scoped_entity_id from public.user_roles
    where user_id = auth.uid() and role = 'rider' and status = 'active' limit 1;
$$;

-- 4. RLS for Identity & Partner Governance
alter table public.profiles enable row level security;
alter table public.user_roles enable row level security;
alter table public.account_status enable row level security;
alter table public.admin_permissions enable row level security;
alter table public.auth_audit_events enable row level security;
alter table public.pharmacies enable row level security;
alter table public.pharmacy_branches enable row level security;
alter table public.riders enable row level security;
alter table public.rider_applicants enable row level security;
alter table public.verification_documents enable row level security;
alter table public.approval_requests enable row level security;

drop policy if exists "profiles_select_own" on public.profiles;
create policy "profiles_select_own" on public.profiles for select to authenticated
    using (auth.uid() = auth_user_id or public.is_admin_or_super());
drop policy if exists "profiles_update_own" on public.profiles;
create policy "profiles_update_own" on public.profiles for update to authenticated
    using (auth.uid() = auth_user_id) with check (auth.uid() = auth_user_id);

drop policy if exists "user_roles_select_own" on public.user_roles;
create policy "user_roles_select_own" on public.user_roles for select to authenticated
    using (auth.uid() = user_id or public.is_admin_or_super());
drop policy if exists "user_roles_superadmin_manage" on public.user_roles;
create policy "user_roles_superadmin_manage" on public.user_roles for all to authenticated
    using (public.is_super_admin()) with check (public.is_super_admin());

drop policy if exists "account_status_select_own" on public.account_status;
create policy "account_status_select_own" on public.account_status for select to authenticated
    using (auth.uid() = user_id or public.is_admin_or_super());
drop policy if exists "account_status_admin_update" on public.account_status;
create policy "account_status_admin_update" on public.account_status for update to authenticated
    using (public.is_admin_or_super()) with check (public.is_admin_or_super());

drop policy if exists "admin_perms_select" on public.admin_permissions;
create policy "admin_perms_select" on public.admin_permissions for select to authenticated
    using (auth.uid() = user_id or public.is_super_admin());
drop policy if exists "admin_perms_super_write" on public.admin_permissions;
create policy "admin_perms_super_write" on public.admin_permissions for all to authenticated
    using (public.is_super_admin()) with check (public.is_super_admin());

drop policy if exists "audit_select" on public.auth_audit_events;
create policy "audit_select" on public.auth_audit_events for select to authenticated
    using (auth.uid() = user_id or public.is_admin_or_super());
drop policy if exists "audit_insert_own" on public.auth_audit_events;
create policy "audit_insert_own" on public.auth_audit_events for insert to authenticated
    with check (auth.uid() = user_id or public.is_admin_or_super());

drop policy if exists "pharmacies_read" on public.pharmacies;
create policy "pharmacies_read" on public.pharmacies for select to anon, authenticated
    using (deleted_at is null and (verified = true or auth.uid() = owner_user_id or public.is_admin_or_super()));
drop policy if exists "pharmacies_write" on public.pharmacies;
create policy "pharmacies_write" on public.pharmacies for all to authenticated
    using (public.is_admin_or_super() or id = public.my_pharmacy_id() or auth.uid() = owner_user_id)
    with check (public.is_admin_or_super() or id = public.my_pharmacy_id() or auth.uid() = owner_user_id);

drop policy if exists "branches_read" on public.pharmacy_branches;
create policy "branches_read" on public.pharmacy_branches for select to anon, authenticated using (true);
drop policy if exists "branches_write" on public.pharmacy_branches;
create policy "branches_write" on public.pharmacy_branches for all to authenticated
    using (public.is_admin_or_super() or pharmacy_id = public.my_pharmacy_id())
    with check (public.is_admin_or_super() or pharmacy_id = public.my_pharmacy_id());

drop policy if exists "riders_scoped" on public.riders;
create policy "riders_scoped" on public.riders for all to authenticated
    using (auth.uid() = user_id or id = public.my_rider_id() or public.is_admin_or_super())
    with check (auth.uid() = user_id or id = public.my_rider_id() or public.is_admin_or_super());

drop policy if exists "rider_applicants_scoped" on public.rider_applicants;
create policy "rider_applicants_scoped" on public.rider_applicants for all to authenticated
    using (auth.uid() = user_id or public.my_rider_id() = id or public.is_admin_or_super())
    with check (public.is_admin_or_super() or auth.uid() = user_id);

drop policy if exists "verif_docs_scoped" on public.verification_documents;
create policy "verif_docs_scoped" on public.verification_documents for all to authenticated
    using (auth.uid() = applicant_user_id or public.is_admin_or_super())
    with check (auth.uid() = applicant_user_id or public.is_admin_or_super());

drop policy if exists "approval_req_scoped" on public.approval_requests;
create policy "approval_req_scoped" on public.approval_requests for all to authenticated
    using (auth.uid() = applicant_user_id or public.is_admin_or_super())
    with check (auth.uid() = applicant_user_id or public.is_admin_or_super());

-- 5. Profile Protection & Auth Lifecycle Triggers
create or replace function public.protect_profile_security_columns()
returns trigger language plpgsql security definer set search_path = public as $$
begin
    if current_setting('role', true) = 'authenticated' then
        new.phone_verified := old.phone_verified;
        if new.phone_e164 is distinct from old.phone_e164 then
            new.phone_verified := false;
        end if;
    end if;
    new.updated_at := now();
    return new;
end;
$$;

drop trigger if exists trg_protect_profile_columns on public.profiles;
create trigger trg_protect_profile_columns
    before update on public.profiles for each row execute function public.protect_profile_security_columns();

create or replace function public.handle_new_auth_user()
returns trigger language plpgsql security definer set search_path = public as $$
declare
    requested_role text;
    initial_status text;
    v_full_name text;
    v_phone text;
    v_email_verified boolean;
begin
    v_full_name := coalesce(nullif(trim(new.raw_user_meta_data ->> 'full_name'), ''), split_part(coalesce(new.email, 'User'), '@', 1));
    v_phone := nullif(trim(new.raw_user_meta_data ->> 'contact_phone_e164'), '');
    v_email_verified := (new.email_confirmed_at is not null);

    insert into public.profiles (auth_user_id, full_name, phone_e164, phone_verified)
    values (new.id, v_full_name, v_phone, false) on conflict (auth_user_id) do nothing;

    insert into public.account_status (user_id, status, reason_code)
    values (new.id, case when v_email_verified then 'active' else 'unverified' end, null) on conflict (user_id) do nothing;

    requested_role := lower(coalesce(new.raw_user_meta_data ->> 'signup_portal', 'customer'));
    if requested_role not in ('customer', 'pharmacy', 'rider') then
        requested_role := 'customer';
    end if;

    initial_status := case when requested_role = 'customer' then 'active' else 'pending' end;

    insert into public.user_roles (user_id, role, status, scoped_entity_id)
    values (new.id, requested_role, initial_status, case when requested_role = 'customer' then new.id::text else null end)
    on conflict (user_id, role) do nothing;

    insert into public.auth_audit_events (user_id, event_type, actor_role, actor_name, detail, metadata)
    values (new.id, 'account_created', requested_role, v_full_name, 'Registered via Supabase Auth', jsonb_build_object('email_verified', v_email_verified));

    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created after insert on auth.users for each row execute function public.handle_new_auth_user();

create or replace function public.handle_auth_user_updated()
returns trigger language plpgsql security definer set search_path = public as $$
begin
    if old.email_confirmed_at is null and new.email_confirmed_at is not null then
        update public.account_status set status = case when status = 'unverified' then 'active' else status end, updated_at = now() where user_id = new.id;
        insert into public.auth_audit_events (user_id, event_type, detail, metadata)
        values (new.id, 'email_verified', 'Email verification completed', jsonb_build_object('confirmed_at', new.email_confirmed_at));
    end if;
    if (old.phone_confirmed_at is null and new.phone_confirmed_at is not null and new.phone is not null)
       or (new.phone is distinct from old.phone and new.phone_confirmed_at is not null) then
        update public.profiles set phone_e164 = new.phone, phone_verified = true, updated_at = now() where auth_user_id = new.id;
        insert into public.auth_audit_events (user_id, event_type, detail, metadata)
        values (new.id, 'phone_verified_linked', 'Verified mobile login alias linked', jsonb_build_object('phone_suffix', right(new.phone, 4)));
    end if;
    return new;
end;
$$;

drop trigger if exists on_auth_user_updated on auth.users;
create trigger on_auth_user_updated after update on auth.users for each row execute function public.handle_auth_user_updated();

-- 6. Access Context & KYC Governance RPCs
create or replace function public.get_my_access_context()
returns jsonb language plpgsql security definer set search_path = public as $$
declare
    v_uid uuid := auth.uid();
    v_profile public.profiles%rowtype;
    v_acct public.account_status%rowtype;
    v_roles jsonb;
    v_perms jsonb;
begin
    if v_uid is null then raise exception 'Not authenticated'; end if;
    select * into v_profile from public.profiles where auth_user_id = v_uid;
    select * into v_acct from public.account_status where user_id = v_uid;
    select coalesce(jsonb_agg(jsonb_build_object(
        'role', ur.role, 'status', ur.status,
        'scoped_entity_id', ur.scoped_entity_id, 'status_reason', ur.status_reason
    ) order by ur.assigned_at asc), '[]'::jsonb) into v_roles
    from public.user_roles ur where ur.user_id = v_uid;

    select coalesce(jsonb_agg(ap.permission_key), '[]'::jsonb) into v_perms
    from public.admin_permissions ap where ap.user_id = v_uid;

    return jsonb_build_object(
        'user_id', v_uid,
        'full_name', coalesce(v_profile.full_name, ''),
        'phone_e164', coalesce(v_profile.phone_e164, ''),
        'phone_verified', coalesce(v_profile.phone_verified, false),
        'account_status', coalesce(v_acct.status, 'unverified'),
        'reason_code', v_acct.reason_code,
        'roles', v_roles,
        'permissions', v_perms
    );
end;
$$;

grant execute on function public.get_my_access_context() to authenticated;

create or replace function public.review_partner_kyc(
    p_target_role text,
    p_entity_id text,
    p_approve boolean,
    p_note text default ''
)
returns void language plpgsql security definer set search_path = public as $$
declare
    v_admin uuid := auth.uid();
    v_owner uuid;
begin
    if not public.has_admin_permission('perm.kyc.manage') then
        raise exception 'Permission denied: perm.kyc.manage required';
    end if;

    if p_target_role = 'pharmacy' then
        update public.pharmacies
           set verified = p_approve,
               is_open = p_approve,
               status = case when p_approve then 'Verified' else 'Rejected' end,
               updated_at = now()
         where id = p_entity_id
        returning owner_user_id into v_owner;

        if v_owner is not null then
            update public.user_roles
               set status = case when p_approve then 'active' else 'rejected' end,
                   scoped_entity_id = p_entity_id,
                   status_reason = nullif(trim(p_note), ''),
                   assigned_by = v_admin
             where user_id = v_owner and role = 'pharmacy';
        end if;
    elsif p_target_role = 'rider' then
        update public.riders
           set status = case when p_approve then 'Verified' else 'Rejected' end,
               updated_at = now()
         where id = p_entity_id
        returning user_id into v_owner;

        update public.rider_applicants
           set status = case when p_approve then 'Verified' else 'Rejected' end
         where id = p_entity_id;

        if v_owner is not null then
            update public.user_roles
               set status = case when p_approve then 'active' else 'rejected' end,
                   scoped_entity_id = p_entity_id,
                   status_reason = nullif(trim(p_note), ''),
                   assigned_by = v_admin
             where user_id = v_owner and role = 'rider';
        end if;
    end if;

    update public.approval_requests
       set status = case when p_approve then 'approved' else 'rejected' end,
           reviewer_id = v_admin,
           review_note = p_note,
           reviewed_at = now()
     where entity_id = p_entity_id and target_role = p_target_role;

    insert into public.auth_audit_events (user_id, event_type, actor_role, detail, metadata)
    values (v_admin, 'partner_kyc_reviewed', 'admin',
            case when p_approve then 'Approved ' else 'Rejected ' end || p_target_role || ' ' || p_entity_id,
            jsonb_build_object('entity_id', p_entity_id, 'approved', p_approve));
end;
$$;

grant execute on function public.review_partner_kyc(text, text, boolean, text) to authenticated;
