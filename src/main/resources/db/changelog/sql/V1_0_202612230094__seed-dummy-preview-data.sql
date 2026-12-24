-- 1. Dummy Pre-Entry (Preserve) untuk preview di Portal Petugas (teddy & tanujaya)
INSERT INTO marriage_preserve (
    id, preserve_code, bride_name, bride_identity_id, groom_name, groom_identity_id,
    bride_sub_district_code, groom_sub_district_code, first_village_code,
    location_type, telegram_contact, status, process_mode
) VALUES
(
    'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa1',
    'PRV-A10001',
    'Rina Melati', '3525154101990011', 'Fajar Nugroho', '3507091203980011',
    '35.07.09.2014', '35.25.15.2013', '35.25.15.2013',
    'BRIDE_HOME', '123456789', 'PENDING_VISIT', 'WORKFLOW'
),
(
    'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa2',
    'PRV-A10002',
    'Larasati Putri', '3525154101990012', 'Bagas Pratama', '3507091203980012',
    '35.25.15.2013', '35.07.09.2014', '35.07.09.2014',
    'BRIDE_HOME', '987654321', 'PENDING_VISIT', 'WORKFLOW'
)
ON CONFLICT (id) DO NOTHING;

-- 2. Dummy Applications (4 skenario lengkap untuk preview)
INSERT INTO application (
    id, status, process_id, type, process_mode, application_number, application_code, preserve_code, telegram_contact
) VALUES
(
    '11111111-1111-1111-1111-111111111101',
    'DONE', '11111111-1111-1111-1111-111111111101', 'MARRIAGE', 'WORKFLOW', 'SPN-2026-0001', 'B1203S0101100127', 'PRV-W10001', '123456789'
),
(
    '11111111-1111-1111-1111-111111111102',
    'PROCESSED', '11111111-1111-1111-1111-111111111102', 'MARRIAGE', 'WORKFLOW', 'SPN-2026-0002', 'A1203D0101150227', 'PRV-W10002', '123456789'
),
(
    '11111111-1111-1111-1111-111111111103',
    'DONE', '11111111-1111-1111-1111-111111111103', 'MARRIAGE', 'WORKFLOW', 'SPN-2026-0003', 'Y1203M0101200327', 'PRV-W10003', NULL
),
(
    '11111111-1111-1111-1111-111111111104',
    'DONE', NULL, 'MARRIAGE', 'SINGLE', 'SPN-2026-0004', 'R1203N0101250427', 'PRV-S10004', NULL
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO rafak_schedule (
    id, application_id, rafak_datetime, rafak_location, rafak_notes, scheduled_by
) VALUES
(
    'f1111111-1111-1111-1111-111111111101',
    '11111111-1111-1111-1111-111111111101',
    '2027-01-10 09:00:00+07',
    'KUA Kecamatan Driyorejo',
    'Harap membawa KTP asli, KK asli, dan wali nikah.',
    '3525151002'
)
ON CONFLICT (application_id) DO NOTHING;

-- 3. Dummy Orang Tua & Wali
INSERT INTO bride_father (id, first_name, last_name, identity_id, birth_place, birth_date, job, religion, address, sub_district_code, sub_district_name, district_code, district_name, city_code, city_name, province_code, province_name, rt, rw, zip_code) VALUES
('22222222-2222-2222-2222-222222222201', 'Ahmad', 'Hidayat', '3525150101700001', 'Gresik', '1970-01-01', 'Wiraswasta', 'ISLAM', 'Jl. Raya Cangkir No. 10', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '001', '002', '61177'),
('22222222-2222-2222-2222-222222222202', 'Hendra', 'Kusuma', '3525150101700002', 'Gresik', '1971-02-02', 'Petani', 'ISLAM', 'Jl. Raya Cangkir No. 12', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '001', '002', '61177'),
('22222222-2222-2222-2222-222222222203', 'Andreas', 'Suryanto', '3525150101700003', 'Surabaya', '1969-03-03', 'Pegawai Swasta', 'CHRISTIAN', 'Jl. Raya Cangkir No. 15', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '002', '001', '61177'),
('22222222-2222-2222-2222-222222222204', 'Hasan', 'Basri', '3525150101700004', 'Gresik', '1972-04-04', 'Pedagang', 'ISLAM', 'Jl. Raya Cangkir No. 20', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '003', '001', '61177')
ON CONFLICT (id) DO NOTHING;

INSERT INTO bride_mother (id, first_name, last_name, identity_id, birth_place, birth_date, job, religion, address, sub_district_code, sub_district_name, district_code, district_name, city_code, city_name, province_code, province_name, rt, rw, zip_code) VALUES
('33333333-3333-3333-3333-333333333301', 'Fatimah', 'Zahra', '3525154101730001', 'Gresik', '1973-05-05', 'Ibu Rumah Tangga', 'ISLAM', 'Jl. Raya Cangkir No. 10', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '001', '002', '61177'),
('33333333-3333-3333-3333-333333333302', 'Siti', 'Aminah', '3525154101730002', 'Gresik', '1974-06-06', 'Ibu Rumah Tangga', 'ISLAM', 'Jl. Raya Cangkir No. 12', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '001', '002', '61177'),
('33333333-3333-3333-3333-333333333303', 'Martha', 'Lina', '3525154101730003', 'Surabaya', '1972-07-07', 'Guru', 'CHRISTIAN', 'Jl. Raya Cangkir No. 15', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '002', '001', '61177'),
('33333333-3333-3333-3333-333333333304', 'Khadijah', 'Noor', '3525154101730004', 'Gresik', '1975-08-08', 'Ibu Rumah Tangga', 'ISLAM', 'Jl. Raya Cangkir No. 20', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '003', '001', '61177')
ON CONFLICT (id) DO NOTHING;

INSERT INTO groom_father (id, first_name, last_name, identity_id, birth_place, birth_date, job, religion, address, sub_district_code, sub_district_name, district_code, district_name, city_code, city_name, province_code, province_name, rt, rw, zip_code) VALUES
('44444444-4444-4444-4444-444444444401', 'Slamet', 'Raharjo', '3507090101690001', 'Malang', '1969-01-01', 'PNS', 'ISLAM', 'Jl. Merdeka No. 45', '35.07.09.2014', 'Sananrejo', '35.07.09', 'Turen', '35.07', 'Kabupaten Malang', '35', 'Jawa Timur', '001', '001', '65175'),
('44444444-4444-4444-4444-444444444402', 'Joko', 'Susilo', '3525150101690002', 'Gresik', '1969-02-02', 'Karyawan', 'ISLAM', 'Jl. Tenaru No. 5', '35.25.15.2010', 'Tenaru', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '001', '001', '61177'),
('44444444-4444-4444-4444-444444444403', 'Paulus', 'Wibowo', '3507090101690003', 'Malang', '1968-03-03', 'Wiraswasta', 'CHRISTIAN', 'Jl. Merdeka No. 50', '35.07.09.2014', 'Sananrejo', '35.07.09', 'Turen', '35.07', 'Kabupaten Malang', '35', 'Jawa Timur', '002', '001', '65175'),
('44444444-4444-4444-4444-444444444404', 'Bambang', 'Sutrisno', '3525150101690004', 'Gresik', '1970-04-04', 'Pensiunan', 'ISLAM', 'Jl. Tenaru No. 8', '35.25.15.2010', 'Tenaru', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '002', '002', '61177')
ON CONFLICT (id) DO NOTHING;

INSERT INTO groom_mother (id, first_name, last_name, identity_id, birth_place, birth_date, job, religion, address, sub_district_code, sub_district_name, district_code, district_name, city_code, city_name, province_code, province_name, rt, rw, zip_code) VALUES
('55555555-5555-5555-5555-555555555501', 'Sri', 'Wahyuni', '3507094101720001', 'Malang', '1972-01-01', 'Guru', 'ISLAM', 'Jl. Merdeka No. 45', '35.07.09.2014', 'Sananrejo', '35.07.09', 'Turen', '35.07', 'Kabupaten Malang', '35', 'Jawa Timur', '001', '001', '65175'),
('55555555-5555-5555-5555-555555555502', 'Endang', 'Pertiwi', '3525154101720002', 'Gresik', '1972-02-02', 'Ibu Rumah Tangga', 'ISLAM', 'Jl. Tenaru No. 5', '35.25.15.2010', 'Tenaru', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '001', '001', '61177'),
('55555555-5555-5555-5555-555555555503', 'Elisabeth', 'Rina', '3507094101720003', 'Malang', '1971-03-03', 'Perawat', 'CHRISTIAN', 'Jl. Merdeka No. 50', '35.07.09.2014', 'Sananrejo', '35.07.09', 'Turen', '35.07', 'Kabupaten Malang', '35', 'Jawa Timur', '002', '001', '65175'),
('55555555-5555-5555-5555-555555555504', 'Sulastri', 'Ningsih', '3525154101720004', 'Gresik', '1973-04-04', 'Ibu Rumah Tangga', 'ISLAM', 'Jl. Tenaru No. 8', '35.25.15.2010', 'Tenaru', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '002', '002', '61177')
ON CONFLICT (id) DO NOTHING;

INSERT INTO guardian (id, first_name, last_name, identity_id, birth_place, birth_date, job, religion, status, relationship, father_name, address, sub_district_code, sub_district_name, district_code, district_name, city_code, city_name, province_code, province_name, rt, rw, zip_code) VALUES
('66666666-6666-6666-6666-666666666601', 'Ahmad', 'Hidayat', '3525150101700001', 'Gresik', '1970-01-01', 'Wiraswasta', 'ISLAM', 'NASAB', 'FATHER', 'Karsono', 'Jl. Raya Cangkir No. 10', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '001', '002', '61177'),
('66666666-6666-6666-6666-666666666602', 'Hendra', 'Kusuma', '3525150101700002', 'Gresik', '1971-02-02', 'Petani', 'ISLAM', 'NASAB', 'FATHER', 'Suryadi', 'Jl. Raya Cangkir No. 12', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '001', '002', '61177'),
('66666666-6666-6666-6666-666666666603', 'Andreas', 'Suryanto', '3525150101700003', 'Surabaya', '1969-03-03', 'Pegawai Swasta', 'CHRISTIAN', 'NASAB', 'FATHER', 'Lukas', 'Jl. Raya Cangkir No. 15', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '002', '001', '61177'),
('66666666-6666-6666-6666-666666666604', 'Hasan', 'Basri', '3525150101700004', 'Gresik', '1972-04-04', 'Pedagang', 'ISLAM', 'NASAB', 'FATHER', 'Mulyono', 'Jl. Raya Cangkir No. 20', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '003', '001', '61177')
ON CONFLICT (id) DO NOTHING;

-- 4. Dummy Bride & Groom
INSERT INTO bride (
    id, application_id, bride_father_id, bride_mother_id, guardian_id,
    first_name, last_name, identity_id, birth_place, birth_date, job, religion, marital_status, phone_number,
    address, sub_district_code, sub_district_name, district_code, district_name, city_code, city_name, province_code, province_name, rt, rw, zip_code
) VALUES
('77777777-7777-7777-7777-777777777701', '11111111-1111-1111-1111-111111111101', '22222222-2222-2222-2222-222222222201', '33333333-3333-3333-3333-333333333301', '66666666-6666-6666-6666-666666666601',
 'Siti', 'Aisyah', '3525154101990001', 'Gresik', '1999-01-15', 'Karyawan Swasta', 'ISLAM', 'SINGLE', '081234567801',
 'Jl. Raya Cangkir No. 10', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '001', '002', '61177'),
('77777777-7777-7777-7777-777777777702', '11111111-1111-1111-1111-111111111102', '22222222-2222-2222-2222-222222222202', '33333333-3333-3333-3333-333333333302', '66666666-6666-6666-6666-666666666602',
 'Dewi', 'Lestari', '3525154101990002', 'Gresik', '1999-03-20', 'Desainer', 'ISLAM', 'SINGLE', '081234567802',
 'Jl. Raya Cangkir No. 12', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '001', '002', '61177'),
('77777777-7777-7777-7777-777777777703', '11111111-1111-1111-1111-111111111103', '22222222-2222-2222-2222-222222222203', '33333333-3333-3333-3333-333333333303', '66666666-6666-6666-6666-666666666603',
 'Maria', 'Kristina', '3525154101990003', 'Surabaya', '1998-07-10', 'Akuntan', 'CHRISTIAN', 'SINGLE', '081234567803',
 'Jl. Raya Cangkir No. 15', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '002', '001', '61177'),
('77777777-7777-7777-7777-777777777704', '11111111-1111-1111-1111-111111111104', '22222222-2222-2222-2222-222222222204', '33333333-3333-3333-3333-333333333304', '66666666-6666-6666-6666-666666666604',
 'Nurul', 'Hidayah', '3525154101990004', 'Gresik', '2000-02-11', 'Apoteker', 'ISLAM', 'SINGLE', '081234567804',
 'Jl. Raya Cangkir No. 20', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '003', '001', '61177')
ON CONFLICT (id) DO NOTHING;

INSERT INTO groom (
    id, application_id, groom_father_id, groom_mother_id,
    first_name, last_name, identity_id, birth_place, birth_date, job, religion, marital_status, phone_number,
    address, sub_district_code, sub_district_name, district_code, district_name, city_code, city_name, province_code, province_name, rt, rw, zip_code
) VALUES
('88888888-8888-8888-8888-888888888801', '11111111-1111-1111-1111-111111111101', '44444444-4444-4444-4444-444444444401', '55555555-5555-5555-5555-555555555501',
 'Budi', 'Santoso', '3507091203980001', 'Malang', '1998-03-12', 'Software Engineer', 'ISLAM', 'SINGLE', '081298765401',
 'Jl. Merdeka No. 45', '35.07.09.2014', 'Sananrejo', '35.07.09', 'Turen', '35.07', 'Kabupaten Malang', '35', 'Jawa Timur', '001', '001', '65175'),
('88888888-8888-8888-8888-888888888802', '11111111-1111-1111-1111-111111111102', '44444444-4444-4444-4444-444444444402', '55555555-5555-5555-5555-555555555502',
 'Andi', 'Wijaya', '3525151203980002', 'Gresik', '1998-04-18', 'Teknisi', 'ISLAM', 'SINGLE', '081298765402',
 'Jl. Tenaru No. 5', '35.25.15.2010', 'Tenaru', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '001', '001', '61177'),
('88888888-8888-8888-8888-888888888803', '11111111-1111-1111-1111-111111111103', '44444444-4444-4444-4444-444444444403', '55555555-5555-5555-5555-555555555503',
 'Yohanes', 'Pratama', '3507091203980003', 'Malang', '1997-09-25', 'Arsitek', 'CHRISTIAN', 'SINGLE', '081298765403',
 'Jl. Merdeka No. 50', '35.07.09.2014', 'Sananrejo', '35.07.09', 'Turen', '35.07', 'Kabupaten Malang', '35', 'Jawa Timur', '002', '001', '65175'),
('88888888-8888-8888-8888-888888888804', '11111111-1111-1111-1111-111111111104', '44444444-4444-4444-4444-444444444404', '55555555-5555-5555-5555-555555555504',
 'Rizky', 'Ramadhan', '3525151203980004', 'Gresik', '1999-05-05', 'Wirausaha', 'ISLAM', 'SINGLE', '081298765404',
 'Jl. Tenaru No. 8', '35.25.15.2010', 'Tenaru', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '002', '002', '61177')
ON CONFLICT (id) DO NOTHING;

-- 5. Dummy Marriage
INSERT INTO marriage (
    id, application_id, bride_id, groom_id, datetime, dowry, location_type,
    address, sub_district_code, sub_district_name, district_code, district_name, city_code, city_name, province_code, province_name, rt, rw, zip_code
) VALUES
('99999999-9999-9999-9999-999999999901', '11111111-1111-1111-1111-111111111101', '77777777-7777-7777-7777-777777777701', '88888888-8888-8888-8888-888888888801',
 '2027-01-15 09:00:00', 'Seperangkat Alat Sholat dan Emas 10 Gram', 'BRIDE_HOME',
 'Jl. Raya Cangkir No. 10', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '001', '002', '61177'),
('99999999-9999-9999-9999-999999999902', '11111111-1111-1111-1111-111111111102', '77777777-7777-7777-7777-777777777702', '88888888-8888-8888-8888-888888888802',
 '2027-02-14 08:30:00', 'Emas 5 Gram', 'GROOM_HOME',
 'Jl. Tenaru No. 5', '35.25.15.2010', 'Tenaru', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '001', '001', '61177'),
('99999999-9999-9999-9999-999999999903', '11111111-1111-1111-1111-111111111103', '77777777-7777-7777-7777-777777777703', '88888888-8888-8888-8888-888888888803',
 '2027-03-01 10:00:00', 'Cincin Pernikahan', 'BRIDE_HOME',
 'Jl. Raya Cangkir No. 15', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '002', '001', '61177'),
('99999999-9999-9999-9999-999999999904', '11111111-1111-1111-1111-111111111104', '77777777-7777-7777-7777-777777777704', '88888888-8888-8888-8888-888888888804',
 '2027-04-10 09:00:00', 'Uang Tunai Rp 1.000.000', 'BRIDE_HOME',
 'Jl. Raya Cangkir No. 20', '35.25.15.2013', 'Cangkir', '35.25.15', 'Driyorejo', '35.25', 'Kabupaten Gresik', '35', 'Jawa Timur', '003', '001', '61177')
ON CONFLICT (id) DO NOTHING;

-- 6. Dummy Handler Timeline
INSERT INTO application_handler (id, application_id, username, role, workplace_code, created_at) VALUES
-- App 1: Full Muslim Timeline (DONE)
('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbb0101', '11111111-1111-1111-1111-111111111101', '3507092014001', 'REGISTRAR', '35.07.09.2014', now() - interval '8 days'),
('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbb0102', '11111111-1111-1111-1111-111111111101', '3507092014002', 'HEADMAN',   '35.07.09.2014', now() - interval '7 days'),
('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbb0103', '11111111-1111-1111-1111-111111111101', '3507091001',    'OFFICER',   '3507091',       now() - interval '6 days'),
('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbb0104', '11111111-1111-1111-1111-111111111101', '3507091002',    'APPROVER',  '3507091',       now() - interval '5 days'),
('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbb0105', '11111111-1111-1111-1111-111111111101', '3525152013001', 'REGISTRAR', '35.25.15.2013', now() - interval '4 days'),
('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbb0106', '11111111-1111-1111-1111-111111111101', '3525152013002', 'HEADMAN',   '35.25.15.2013', now() - interval '3 days'),
('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbb0107', '11111111-1111-1111-1111-111111111101', '3525151001',    'OFFICER',   '3525151',       now() - interval '2 days'),
('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbb0108', '11111111-1111-1111-1111-111111111101', '3525151002',    'APPROVER',  '3525151',       now() - interval '1 days'),
-- App 2: Sedang ditangani oleh Petugas Desa Cangkir (PROCESSED)
('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbb0201', '11111111-1111-1111-1111-111111111102', '3525152013001', 'REGISTRAR', '35.25.15.2013', now() - interval '1 hours'),
-- App 3: Full Non-Muslim Timeline (DONE, tanpa KUA)
('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbb0301', '11111111-1111-1111-1111-111111111103', '3507092014001', 'REGISTRAR', '35.07.09.2014', now() - interval '4 days'),
('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbb0302', '11111111-1111-1111-1111-111111111103', '3507092014002', 'HEADMAN',   '35.07.09.2014', now() - interval '3 days'),
('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbb0303', '11111111-1111-1111-1111-111111111103', '3525152013001', 'REGISTRAR', '35.25.15.2013', now() - interval '2 days'),
('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbb0304', '11111111-1111-1111-1111-111111111103', '3525152013002', 'HEADMAN',   '35.25.15.2013', now() - interval '1 days')
ON CONFLICT (id) DO NOTHING;
