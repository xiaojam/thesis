-- =============================================================================
-- Dummy Preview Data untuk SEMUA User Petugas (Mode SINGLE) + Data Login Catin
-- + Lampiran Berkas (KTP SVG, Pas Foto SVG, KK PDF)
-- =============================================================================

-- 1. Pre-Entry PENDING_VISIT untuk machrush (Desa Tenaru) + Data Login Catin (catin-single-1 & catin-single-2, password: catin123)
INSERT INTO marriage_preserve (
    id, bride_name, bride_identity_id, groom_name, groom_identity_id,
    bride_sub_district_code, groom_sub_district_code, first_village_code,
    location_type, telegram_contact, status, process_mode,
    temp_username, temp_password_hash, credentials_expires_at,
    created_by, updated_by
) VALUES
(
    'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa3',
    'Nadia Kusuma', '3525154101990013',
    'Ilham Akbar', '3525151203980013',
    '35.25.15.2010', '35.25.15.2013', '35.25.15.2010',
    'BRIDE_HOME', '@nadia_ilham', 'PENDING_VISIT', NULL,
    NULL, NULL, NULL,
    'system', 'system'
),
(
    'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa11',
    'Putri Maharani', '3525154101990021',
    'Dimas Saputra', '3507091203980021',
    '35.25.15.2013', '35.07.09.2014', '35.25.15.2013',
    'BRIDE_HOME', '@putri_dimas', 'APPROVED', 'SINGLE',
    'catin-single-1', '$2a$10$a822WUQyTTi8gN2uze6.s.W4cnnU8ZAZY9E5RcqUkffHtfYGsXf8G', now() + interval '7 days',
    '3525152013001', '3525152013001'
),
(
    'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa12',
    'Ayu Lestari', '3507094101990022',
    'Reza Mahendra', '3525151203980022',
    '35.07.09.2014', '35.25.15.2010', '35.07.09.2014',
    'BRIDE_HOME', '@ayu_reza', 'APPROVED', 'SINGLE',
    'catin-single-2', '$2a$10$a822WUQyTTi8gN2uze6.s.W4cnnU8ZAZY9E5RcqUkffHtfYGsXf8G', now() + interval '7 days',
    '3507092014001', '3507092014001'
)
ON CONFLICT (id) DO NOTHING;

-- 2. Aplikasi Mode SINGLE (status PROCESSED agar bisa langsung di-approve oleh masing-masing petugas)
INSERT INTO application (id, type, status, process_id, process_mode, telegram_contact, created_by, updated_by) VALUES
('22222222-2222-2222-2222-222222222201', 'MARRIAGE', 'PROCESSED', NULL, 'SINGLE', '@teddy_catin',    'system', 'system'),
('22222222-2222-2222-2222-222222222202', 'MARRIAGE', 'PROCESSED', NULL, 'SINGLE', '@alisha_catin',   'system', 'system'),
('22222222-2222-2222-2222-222222222203', 'MARRIAGE', 'PROCESSED', NULL, 'SINGLE', '@machrush_catin', 'system', 'system'),
('22222222-2222-2222-2222-222222222204', 'MARRIAGE', 'PROCESSED', NULL, 'SINGLE', '@shiro_catin',    'system', 'system'),
('22222222-2222-2222-2222-222222222205', 'MARRIAGE', 'PROCESSED', NULL, 'SINGLE', '@dharma_catin',   'system', 'system'),
('22222222-2222-2222-2222-222222222206', 'MARRIAGE', 'PROCESSED', NULL, 'SINGLE', '@gunadi_catin',   'system', 'system'),
('22222222-2222-2222-2222-222222222207', 'MARRIAGE', 'PROCESSED', NULL, 'SINGLE', '@tanujaya_catin', 'system', 'system'),
('22222222-2222-2222-2222-222222222208', 'MARRIAGE', 'PROCESSED', NULL, 'SINGLE', '@ricky_catin',    'system', 'system'),
('22222222-2222-2222-2222-222222222209', 'MARRIAGE', 'PROCESSED', NULL, 'SINGLE', '@erdiyan_catin',  'system', 'system'),
('22222222-2222-2222-2222-222222222210', 'MARRIAGE', 'PROCESSED', NULL, 'SINGLE', '@nashirul_catin', 'system', 'system')
ON CONFLICT (id) DO NOTHING;

-- 3. Bride Father, Bride Mother, Groom Father, Groom Mother, Guardian untuk 10 Aplikasi SINGLE
INSERT INTO bride_father (
    id, first_name, last_name, identity_id, birth_place, birth_date, job, nationality, religion, deceased,
    province_code, province_name, city_code, city_name, district_code, district_name, sub_district_code, sub_district_name,
    address, rw, rt, zip_code
)
SELECT
    ('32222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    'Hendra', 'Wijaya ' || i, '35251501016501' || lpad(i::text, 2, '0'), 'Gresik', '1965-04-12', 'Wiraswasta', 'WNI', 'ISLAM', FALSE,
    '35', 'Jawa Timur', '35.25', 'Kabupaten Gresik', '35.25.15', 'Driyorejo', '35.25.15.2013', 'Desa Cangkir',
    'Jl. Raya Cangkir No. ' || (10 + i), '002', '001', '61177'
FROM generate_series(1, 10) AS s(i)
ON CONFLICT (id) DO NOTHING;

INSERT INTO bride_mother (
    id, first_name, last_name, identity_id, birth_place, birth_date, job, nationality, religion, deceased,
    province_code, province_name, city_code, city_name, district_code, district_name, sub_district_code, sub_district_name,
    address, rw, rt, zip_code
)
SELECT
    ('42222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    'Sri', 'Wahyuni ' || i, '35251541016801' || lpad(i::text, 2, '0'), 'Gresik', '1968-07-19', 'Ibu Rumah Tangga', 'WNI', 'ISLAM', FALSE,
    '35', 'Jawa Timur', '35.25', 'Kabupaten Gresik', '35.25.15', 'Driyorejo', '35.25.15.2013', 'Desa Cangkir',
    'Jl. Raya Cangkir No. ' || (10 + i), '002', '001', '61177'
FROM generate_series(1, 10) AS s(i)
ON CONFLICT (id) DO NOTHING;

INSERT INTO groom_father (
    id, first_name, last_name, identity_id, birth_place, birth_date, job, nationality, religion, deceased,
    province_code, province_name, city_code, city_name, district_code, district_name, sub_district_code, sub_district_name,
    address, rw, rt, zip_code
)
SELECT
    ('52222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    'Slamet', 'Raharjo ' || i, '35070901016401' || lpad(i::text, 2, '0'), 'Malang', '1964-02-25', 'Pensiunan', 'WNI', 'ISLAM', FALSE,
    '35', 'Jawa Timur', '35.07', 'Kabupaten Malang', '35.07.09', 'Turen', '35.07.09.2014', 'Desa Sananrejo',
    'Jl. Raya Sananrejo No. ' || (20 + i), '003', '002', '65175'
FROM generate_series(1, 10) AS s(i)
ON CONFLICT (id) DO NOTHING;

INSERT INTO groom_mother (
    id, first_name, last_name, identity_id, birth_place, birth_date, job, nationality, religion, deceased,
    province_code, province_name, city_code, city_name, district_code, district_name, sub_district_code, sub_district_name,
    address, rw, rt, zip_code
)
SELECT
    ('62222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    'Endah', 'Susilowati ' || i, '35070941016701' || lpad(i::text, 2, '0'), 'Malang', '1967-09-10', 'Wiraswasta', 'WNI', 'ISLAM', FALSE,
    '35', 'Jawa Timur', '35.07', 'Kabupaten Malang', '35.07.09', 'Turen', '35.07.09.2014', 'Desa Sananrejo',
    'Jl. Raya Sananrejo No. ' || (20 + i), '003', '002', '65175'
FROM generate_series(1, 10) AS s(i)
ON CONFLICT (id) DO NOTHING;

INSERT INTO guardian (
    id, first_name, last_name, identity_id, birth_place, birth_date, gender, job, nationality, religion,
    marital_status, status, father_name, relationship,
    province_code, province_name, city_code, city_name, district_code, district_name, sub_district_code, sub_district_name,
    address, rw, rt, zip_code
)
SELECT
    ('72222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    'Hendra', 'Wijaya ' || i, '35251501016501' || lpad(i::text, 2, '0'), 'Gresik', '1965-04-12', 'MALE', 'Wiraswasta', 'WNI', 'ISLAM',
    'MARRIED', 'NASAB', 'Suharto', 'FATHER',
    '35', 'Jawa Timur', '35.25', 'Kabupaten Gresik', '35.25.15', 'Driyorejo', '35.25.15.2013', 'Desa Cangkir',
    'Jl. Raya Cangkir No. ' || (10 + i), '002', '001', '61177'
FROM generate_series(1, 10) AS s(i)
ON CONFLICT (id) DO NOTHING;

-- 4. Bride & Groom untuk 10 Aplikasi SINGLE
INSERT INTO bride (
    id, application_id, bride_father_id, bride_mother_id, guardian_id,
    first_name, last_name, identity_id, birth_place, birth_date, gender, job, nationality, religion, marital_status, phone_number,
    province_code, province_name, city_code, city_name, district_code, district_name, sub_district_code, sub_district_name,
    address, rw, rt, zip_code
)
SELECT
    ('82222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    ('22222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    ('32222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    ('42222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    ('72222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    (ARRAY['Kartika','Nabila','Citra','Fitria','Zahra','Amelia','Salsabila','Rahma','Intan','Mutiara'])[i],
    'Permatasari',
    '35251541019901' || lpad(i::text, 2, '0'),
    'Gresik', '1999-05-14', 'FEMALE', 'Karyawan Swasta', 'WNI', 'ISLAM', 'SINGLE', '0812345601' || lpad(i::text, 2, '0'),
    '35', 'Jawa Timur', '35.25', 'Kabupaten Gresik', '35.25.15', 'Driyorejo', '35.25.15.2013', 'Desa Cangkir',
    'Jl. Melati Indah No. ' || i || ', Dusun Krajan', '002', '001', '61177'
FROM generate_series(1, 10) AS s(i)
ON CONFLICT (id) DO NOTHING;

INSERT INTO groom (
    id, application_id, groom_father_id, groom_mother_id,
    first_name, last_name, identity_id, birth_place, birth_date, gender, job, nationality, religion, marital_status, phone_number,
    province_code, province_name, city_code, city_name, district_code, district_name, sub_district_code, sub_district_name,
    address, rw, rt, zip_code
)
SELECT
    ('92222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    ('22222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    ('52222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    ('62222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    (ARRAY['Aditya','Bayu','Chandra','Dika','Eko','Faisal','Galih','Hafiz','Irwan','Joko'])[i],
    'Pratama',
    '35070912039801' || lpad(i::text, 2, '0'),
    'Malang', '1998-08-22', 'MALE', 'Wiraswasta', 'WNI', 'ISLAM', 'SINGLE', '0813987601' || lpad(i::text, 2, '0'),
    '35', 'Jawa Timur', '35.07', 'Kabupaten Malang', '35.07.09', 'Turen', '35.07.09.2014', 'Desa Sananrejo',
    'Jl. Kenanga Barat No. ' || i || ', Dusun Timur', '003', '002', '65175'
FROM generate_series(1, 10) AS s(i)
ON CONFLICT (id) DO NOTHING;

-- 5. Marriage Plan untuk 10 Aplikasi SINGLE
INSERT INTO marriage (
    id, application_id, bride_id, groom_id, datetime, dowry, location_type,
    province_code, province_name, city_code, city_name, district_code, district_name, sub_district_code, sub_district_name,
    address, rw, rt, zip_code
)
SELECT
    ('a2222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    ('22222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    ('82222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    ('92222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    TIMESTAMP '2027-02-14 09:00:00' + (i || ' days')::interval,
    'Seperangkat Alat Sholat dan Emas ' || (5 + i) || ' Gram',
    'BRIDE_HOME',
    '35', 'Jawa Timur', '35.25', 'Kabupaten Gresik', '35.25.15', 'Driyorejo', '35.25.15.2013', 'Desa Cangkir',
    'Jl. Melati Indah No. ' || i || ', Dusun Krajan', '002', '001', '61177'
FROM generate_series(1, 10) AS s(i)
ON CONFLICT (id) DO NOTHING;

-- 6. Handler assignment untuk SEMUA 10 user petugas (format tanpa titik [subdistrictCode/kuaCode][001|002])
INSERT INTO application_handler (id, application_id, username, role, workplace_code, assigned_at) VALUES
('c2222222-2222-2222-2222-222222222201', '22222222-2222-2222-2222-222222222201', '3525152013001', 'REGISTRAR', '35.25.15.2013', now()),
('c2222222-2222-2222-2222-222222222202', '22222222-2222-2222-2222-222222222202', '3525152013002', 'HEADMAN',   '35.25.15.2013', now()),
('c2222222-2222-2222-2222-222222222203', '22222222-2222-2222-2222-222222222203', '3525152010001', 'REGISTRAR', '35.25.15.2010', now()),
('c2222222-2222-2222-2222-222222222204', '22222222-2222-2222-2222-222222222204', '3525152010002', 'HEADMAN',   '35.25.15.2010', now()),
('c2222222-2222-2222-2222-222222222205', '22222222-2222-2222-2222-222222222205', '3525151001',    'OFFICER',   '3525151',       now()),
('c2222222-2222-2222-2222-222222222206', '22222222-2222-2222-2222-222222222206', '3525151002',    'APPROVER',  '3525151',       now()),
('c2222222-2222-2222-2222-222222222207', '22222222-2222-2222-2222-222222222207', '3507092014001', 'REGISTRAR', '35.07.09.2014', now()),
('c2222222-2222-2222-2222-222222222208', '22222222-2222-2222-2222-222222222208', '3507092014002', 'HEADMAN',   '35.07.09.2014', now()),
('c2222222-2222-2222-2222-222222222209', '22222222-2222-2222-2222-222222222209', '3507091001',    'OFFICER',   '3507091',       now()),
('c2222222-2222-2222-2222-222222222210', '22222222-2222-2222-2222-222222222210', '3507091002',    'APPROVER',  '3507091',       now())
ON CONFLICT (id) DO NOTHING;

-- 7. Dummy Berkas (KTP SVG, Pas Foto SVG, KK PDF) untuk seluruh 10 aplikasi SINGLE agar bisa langsung di-preview
INSERT INTO marriage_attachment (id, application_id, category, file_name, content_type, file_size, file_data, created_by, updated_by)
SELECT
    ('d2222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    ('22222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    'KTP_BRIDE',
    'ktp_wanita_' || i || '.svg',
    'image/svg+xml',
    octet_length(
        '<svg xmlns="http://www.w3.org/2000/svg" width="520" height="310" viewBox="0 0 520 310"><rect width="520" height="310" rx="16" fill="#dbeafe" stroke="#1e40af" stroke-width="3"/><rect width="520" height="46" rx="14" fill="#1e3a8a"/><text x="260" y="29" text-anchor="middle" fill="#ffffff" font-family="sans-serif" font-size="16" font-weight="bold">PROVINSI JAWA TIMUR - KABUPATEN GRESIK</text><text x="24" y="80" fill="#0f172a" font-family="monospace" font-size="17" font-weight="bold">NIK: 35251541019901' || lpad(i::text, 2, '0') || '</text><text x="24" y="114" fill="#1e293b" font-family="sans-serif" font-size="14">Nama: ' || (ARRAY['Kartika','Nabila','Citra','Fitria','Zahra','Amelia','Salsabila','Rahma','Intan','Mutiara'])[i] || ' Permatasari</text><text x="24" y="140" fill="#1e293b" font-family="sans-serif" font-size="13">Tempat/Tgl Lahir: Gresik, 14-05-1999</text><text x="24" y="166" fill="#1e293b" font-family="sans-serif" font-size="13">Alamat: Jl. Melati Indah No. ' || i || ', Desa Cangkir</text><text x="24" y="192" fill="#1e293b" font-family="sans-serif" font-size="13">Agama: ISLAM | Status: BELUM KAWIN</text><rect x="385" y="72" width="108" height="132" rx="8" fill="#bfdbfe" stroke="#2563eb"/><text x="439" y="142" text-anchor="middle" fill="#1e40af" font-family="sans-serif" font-size="12">FOTO KTP</text></svg>'
    ),
    convert_to(
        '<svg xmlns="http://www.w3.org/2000/svg" width="520" height="310" viewBox="0 0 520 310"><rect width="520" height="310" rx="16" fill="#dbeafe" stroke="#1e40af" stroke-width="3"/><rect width="520" height="46" rx="14" fill="#1e3a8a"/><text x="260" y="29" text-anchor="middle" fill="#ffffff" font-family="sans-serif" font-size="16" font-weight="bold">PROVINSI JAWA TIMUR - KABUPATEN GRESIK</text><text x="24" y="80" fill="#0f172a" font-family="monospace" font-size="17" font-weight="bold">NIK: 35251541019901' || lpad(i::text, 2, '0') || '</text><text x="24" y="114" fill="#1e293b" font-family="sans-serif" font-size="14">Nama: ' || (ARRAY['Kartika','Nabila','Citra','Fitria','Zahra','Amelia','Salsabila','Rahma','Intan','Mutiara'])[i] || ' Permatasari</text><text x="24" y="140" fill="#1e293b" font-family="sans-serif" font-size="13">Tempat/Tgl Lahir: Gresik, 14-05-1999</text><text x="24" y="166" fill="#1e293b" font-family="sans-serif" font-size="13">Alamat: Jl. Melati Indah No. ' || i || ', Desa Cangkir</text><text x="24" y="192" fill="#1e293b" font-family="sans-serif" font-size="13">Agama: ISLAM | Status: BELUM KAWIN</text><rect x="385" y="72" width="108" height="132" rx="8" fill="#bfdbfe" stroke="#2563eb"/><text x="439" y="142" text-anchor="middle" fill="#1e40af" font-family="sans-serif" font-size="12">FOTO KTP</text></svg>',
        'UTF8'
    ),
    'system', 'system'
FROM generate_series(1, 10) AS s(i)
ON CONFLICT (id) DO NOTHING;

INSERT INTO marriage_attachment (id, application_id, category, file_name, content_type, file_size, file_data, created_by, updated_by)
SELECT
    ('e2222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    ('22222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    'KTP_GROOM',
    'ktp_pria_' || i || '.svg',
    'image/svg+xml',
    octet_length(
        '<svg xmlns="http://www.w3.org/2000/svg" width="520" height="310" viewBox="0 0 520 310"><rect width="520" height="310" rx="16" fill="#dbeafe" stroke="#1e40af" stroke-width="3"/><rect width="520" height="46" rx="14" fill="#1e3a8a"/><text x="260" y="29" text-anchor="middle" fill="#ffffff" font-family="sans-serif" font-size="16" font-weight="bold">PROVINSI JAWA TIMUR - KABUPATEN MALANG</text><text x="24" y="80" fill="#0f172a" font-family="monospace" font-size="17" font-weight="bold">NIK: 35070912039801' || lpad(i::text, 2, '0') || '</text><text x="24" y="114" fill="#1e293b" font-family="sans-serif" font-size="14">Nama: ' || (ARRAY['Aditya','Bayu','Chandra','Dika','Eko','Faisal','Galih','Hafiz','Irwan','Joko'])[i] || ' Pratama</text><text x="24" y="140" fill="#1e293b" font-family="sans-serif" font-size="13">Tempat/Tgl Lahir: Malang, 22-08-1998</text><text x="24" y="166" fill="#1e293b" font-family="sans-serif" font-size="13">Alamat: Jl. Kenanga Barat No. ' || i || ', Desa Sananrejo</text><text x="24" y="192" fill="#1e293b" font-family="sans-serif" font-size="13">Agama: ISLAM | Status: BELUM KAWIN</text><rect x="385" y="72" width="108" height="132" rx="8" fill="#bfdbfe" stroke="#2563eb"/><text x="439" y="142" text-anchor="middle" fill="#1e40af" font-family="sans-serif" font-size="12">FOTO KTP</text></svg>'
    ),
    convert_to(
        '<svg xmlns="http://www.w3.org/2000/svg" width="520" height="310" viewBox="0 0 520 310"><rect width="520" height="310" rx="16" fill="#dbeafe" stroke="#1e40af" stroke-width="3"/><rect width="520" height="46" rx="14" fill="#1e3a8a"/><text x="260" y="29" text-anchor="middle" fill="#ffffff" font-family="sans-serif" font-size="16" font-weight="bold">PROVINSI JAWA TIMUR - KABUPATEN MALANG</text><text x="24" y="80" fill="#0f172a" font-family="monospace" font-size="17" font-weight="bold">NIK: 35070912039801' || lpad(i::text, 2, '0') || '</text><text x="24" y="114" fill="#1e293b" font-family="sans-serif" font-size="14">Nama: ' || (ARRAY['Aditya','Bayu','Chandra','Dika','Eko','Faisal','Galih','Hafiz','Irwan','Joko'])[i] || ' Pratama</text><text x="24" y="140" fill="#1e293b" font-family="sans-serif" font-size="13">Tempat/Tgl Lahir: Malang, 22-08-1998</text><text x="24" y="166" fill="#1e293b" font-family="sans-serif" font-size="13">Alamat: Jl. Kenanga Barat No. ' || i || ', Desa Sananrejo</text><text x="24" y="192" fill="#1e293b" font-family="sans-serif" font-size="13">Agama: ISLAM | Status: BELUM KAWIN</text><rect x="385" y="72" width="108" height="132" rx="8" fill="#bfdbfe" stroke="#2563eb"/><text x="439" y="142" text-anchor="middle" fill="#1e40af" font-family="sans-serif" font-size="12">FOTO KTP</text></svg>',
        'UTF8'
    ),
    'system', 'system'
FROM generate_series(1, 10) AS s(i)
ON CONFLICT (id) DO NOTHING;

INSERT INTO marriage_attachment (id, application_id, category, file_name, content_type, file_size, file_data, created_by, updated_by)
SELECT
    ('f2222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    ('22222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    'KK_BRIDE',
    'kk_wanita_' || i || '.pdf',
    'application/pdf',
    octet_length(
        '%PDF-1.4
1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj
2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj
3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >> endobj
4 0 obj << /Length 98 >> stream
BT /F1 18 Tf 50 760 Td (KARTU KELUARGA - DUMMY PREVIEW) Tj 0 -30 Td (Kepala Keluarga: Hendra Wijaya ' || i || ') Tj ET
endstream endobj
5 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj
xref
0 6
0000000000 65535 f 
0000000009 00000 n 
0000000058 00000 n 
0000000115 00000 n 
0000000241 00000 n 
0000000390 00000 n 
trailer << /Size 6 /Root 1 0 R >>
startxref
458
%%EOF'
    ),
    convert_to(
        '%PDF-1.4
1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj
2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj
3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >> endobj
4 0 obj << /Length 98 >> stream
BT /F1 18 Tf 50 760 Td (KARTU KELUARGA - DUMMY PREVIEW) Tj 0 -30 Td (Kepala Keluarga: Hendra Wijaya ' || i || ') Tj ET
endstream endobj
5 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj
xref
0 6
0000000000 65535 f 
0000000009 00000 n 
0000000058 00000 n 
0000000115 00000 n 
0000000241 00000 n 
0000000390 00000 n 
trailer << /Size 6 /Root 1 0 R >>
startxref
458
%%EOF',
        'UTF8'
    ),
    'system', 'system'
FROM generate_series(1, 10) AS s(i)
ON CONFLICT (id) DO NOTHING;

INSERT INTO marriage_attachment (id, application_id, category, file_name, content_type, file_size, file_data, created_by, updated_by)
SELECT
    ('a3333333-3333-3333-3333-3333333333' || lpad(i::text, 2, '0'))::uuid,
    ('22222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    'KK_GROOM',
    'kk_pria_' || i || '.pdf',
    'application/pdf',
    octet_length(
        '%PDF-1.4
1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj
2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj
3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >> endobj
4 0 obj << /Length 98 >> stream
BT /F1 18 Tf 50 760 Td (KARTU KELUARGA - DUMMY PREVIEW) Tj 0 -30 Td (Kepala Keluarga: Slamet Raharjo ' || i || ') Tj ET
endstream endobj
5 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj
xref
0 6
0000000000 65535 f 
0000000009 00000 n 
0000000058 00000 n 
0000000115 00000 n 
0000000241 00000 n 
0000000390 00000 n 
trailer << /Size 6 /Root 1 0 R >>
startxref
458
%%EOF'
    ),
    convert_to(
        '%PDF-1.4
1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj
2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj
3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >> endobj
4 0 obj << /Length 98 >> stream
BT /F1 18 Tf 50 760 Td (KARTU KELUARGA - DUMMY PREVIEW) Tj 0 -30 Td (Kepala Keluarga: Slamet Raharjo ' || i || ') Tj ET
endstream endobj
5 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj
xref
0 6
0000000000 65535 f 
0000000009 00000 n 
0000000058 00000 n 
0000000115 00000 n 
0000000241 00000 n 
0000000390 00000 n 
trailer << /Size 6 /Root 1 0 R >>
startxref
458
%%EOF',
        'UTF8'
    ),
    'system', 'system'
FROM generate_series(1, 10) AS s(i)
ON CONFLICT (id) DO NOTHING;

-- 8. Lengkapi preserve_code & application_code untuk data seed SINGLE
UPDATE marriage_preserve
SET preserve_code = 'PRV-' || upper(substr(replace(id::text, '-', ''), 1, 6))
WHERE preserve_code IS NULL;

UPDATE application a
SET
    application_code = upper(substr(COALESCE(g.first_name, 'X'), 1, 1))
        || to_char(g.birth_date, 'DDMM')
        || upper(substr(COALESCE(b.first_name, 'X'), 1, 1))
        || to_char(b.birth_date, 'DDMM')
        || to_char(m.datetime, 'DDMMYY'),
    preserve_code = COALESCE(a.preserve_code, 'PRV-' || upper(substr(replace(a.id::text, '-', ''), 27, 6)))
FROM marriage m
JOIN groom g ON g.id = m.groom_id
JOIN bride b ON b.id = m.bride_id
WHERE m.application_id = a.id
  AND (a.application_code IS NULL OR a.preserve_code IS NULL);

-- 9. Seed Tanda Tangan Digital (terpisah dari update_history) untuk 10 aplikasi SINGLE
INSERT INTO digital_signature (
    id, application_id, signer_name, signer_role, signer_identifier, signature_data, consent_text, signed_at
)
SELECT
    ('e3333333-3333-3333-3333-3333333333' || lpad(i::text, 2, '0'))::uuid,
    ('22222222-2222-2222-2222-2222222222' || lpad(i::text, 2, '0'))::uuid,
    (ARRAY['Kartika','Nabila','Citra','Fitria','Zahra','Amelia','Salsabila','Rahma','Intan','Mutiara'])[i] || ' & ' ||
    (ARRAY['Aditya','Bayu','Chandra','Dika','Eko','Faisal','Galih','Hafiz','Irwan','Joko'])[i],
    'APPLICANT_COUPLE',
    '35251541019901' || lpad(i::text, 2, '0') || '/35070912039801' || lpad(i::text, 2, '0'),
    'data:image/svg+xml;utf8,<svg xmlns="http://www.w3.org/2000/svg" width="260" height="80"><rect width="260" height="80" fill="%23ffffff"/><path d="M20 55 Q 55 15, 90 50 T 170 42 T 235 48" stroke="%230f766e" stroke-width="3" fill="none"/></svg>',
    'Kebenaran Data & Berkas Pendaftaran',
    now() - interval '2 hours'
FROM generate_series(1, 10) AS s(i)
ON CONFLICT (id) DO NOTHING;

-- 10. Seed Persetujuan Orang Tua (<21 Tahun) untuk preview di Desa Cangkir (teddy) & Desa Sananrejo (tanujaya)
INSERT INTO application (id, type, status, process_id, process_mode, application_code, preserve_code, telegram_contact, created_by, updated_by) VALUES
('22222222-2222-2222-2222-222222222291', 'MARRIAGE', 'WAITING_PARENT_APPROVAL', NULL, 'SINGLE', 'F1006L1508100327', 'PRV-U21001', '@catin_u21_1', 'system', 'system'),
('22222222-2222-2222-2222-222222222292', 'MARRIAGE', 'WAITING_PARENT_APPROVAL', NULL, 'SINGLE', 'R0504D2009150327', 'PRV-U21002', '@catin_u21_2', 'system', 'system')
ON CONFLICT (id) DO NOTHING;

INSERT INTO parent_consent (
    id, application_id, party, child_name, child_identity_id, child_age, parent_name, village_code, village_name, status
) VALUES
(
    'f4444444-4444-4444-4444-444444444401',
    '22222222-2222-2222-2222-222222222291',
    'BRIDE',
    'Laila Sari',
    '3525155508070001',
    19,
    'Sutrisno',
    '35.25.15.2013',
    'Cangkir',
    'PENDING_PARENT_VISIT'
),
(
    'f4444444-4444-4444-4444-444444444402',
    '22222222-2222-2222-2222-222222222292',
    'GROOM',
    'Rama Putra',
    '3507090504070002',
    19,
    'Bambang Hermawan',
    '35.07.09.2014',
    'Sananrejo',
    'PENDING_PARENT_VISIT'
)
ON CONFLICT (id) DO NOTHING;
