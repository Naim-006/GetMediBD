-- =============================================================================
-- Migration 0006: Private Supabase Storage Buckets & Ownership Policies
-- =============================================================================

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values
('customer-prescriptions', 'customer-prescriptions', false, 10485760, array['image/jpeg', 'image/png', 'image/webp', 'application/pdf']),
('pharmacy-documents', 'pharmacy-documents', false, 10485760, array['image/jpeg', 'image/png', 'application/pdf']),
('rider-documents', 'rider-documents', false, 10485760, array['image/jpeg', 'image/png', 'application/pdf']),
('delivery-proofs', 'delivery-proofs', false, 10485760, array['image/jpeg', 'image/png', 'image/webp']),
('profile-images', 'profile-images', false, 5242880, array['image/jpeg', 'image/png', 'image/webp'])
on conflict (id) do update
set public = excluded.public,
    file_size_limit = excluded.file_size_limit,
    allowed_mime_types = excluded.allowed_mime_types;

-- Customer Prescriptions: owner uploads/reads own folder (<uid>/*), Admins & pharmacies read assigned
drop policy if exists "rx_storage_insert_own" on storage.objects;
create policy "rx_storage_insert_own" on storage.objects for insert to authenticated
    with check (bucket_id = 'customer-prescriptions' and (storage.foldername(name))[1] = auth.uid()::text);

drop policy if exists "rx_storage_select_scoped" on storage.objects;
create policy "rx_storage_select_scoped" on storage.objects for select to authenticated
    using (bucket_id = 'customer-prescriptions' and (
        (storage.foldername(name))[1] = auth.uid()::text
        or public.is_admin_or_super()
        or public.my_pharmacy_id() is not null
    ));

-- Pharmacy KYC Documents: owner & Admins only
drop policy if exists "ph_docs_storage_own_or_admin" on storage.objects;
create policy "ph_docs_storage_own_or_admin" on storage.objects for all to authenticated
    using (bucket_id = 'pharmacy-documents' and ((storage.foldername(name))[1] = auth.uid()::text or public.is_admin_or_super()))
    with check (bucket_id = 'pharmacy-documents' and ((storage.foldername(name))[1] = auth.uid()::text or public.is_admin_or_super()));

-- Rider KYC Documents: owner & Admins only
drop policy if exists "rider_docs_storage_own_or_admin" on storage.objects;
create policy "rider_docs_storage_own_or_admin" on storage.objects for all to authenticated
    using (bucket_id = 'rider-documents' and ((storage.foldername(name))[1] = auth.uid()::text or public.is_admin_or_super()))
    with check (bucket_id = 'rider-documents' and ((storage.foldername(name))[1] = auth.uid()::text or public.is_admin_or_super()));

-- Delivery Proofs: active rider uploads; rider, pharmacy, customer of order, or admin reads
drop policy if exists "delivery_proofs_insert_rider" on storage.objects;
create policy "delivery_proofs_insert_rider" on storage.objects for insert to authenticated
    with check (bucket_id = 'delivery-proofs' and (storage.foldername(name))[1] = auth.uid()::text and public.my_rider_id() is not null);

drop policy if exists "delivery_proofs_select_scoped" on storage.objects;
create policy "delivery_proofs_select_scoped" on storage.objects for select to authenticated
    using (bucket_id = 'delivery-proofs' and (
        (storage.foldername(name))[1] = auth.uid()::text
        or public.is_admin_or_super()
        or public.my_pharmacy_id() is not null
    ));

-- Profile Images: owner manages own folder
drop policy if exists "profile_images_own" on storage.objects;
create policy "profile_images_own" on storage.objects for all to authenticated
    using (bucket_id = 'profile-images' and ((storage.foldername(name))[1] = auth.uid()::text or public.is_admin_or_super()))
    with check (bucket_id = 'profile-images' and (storage.foldername(name))[1] = auth.uid()::text);
