-- Seed User Petugas & Admin (Format Username tanpa titik: [subdistrictCode/kuaCode][001|002], Password Default: @Nikah123)
-- Seluruh desa & KUA lainnya juga otomatis dipetakan (001 & 002) oleh MasterCsvSeeder dari CSV resources.
INSERT INTO user_detail
    (first_name, last_name, username, password, workplace_code, workplace_name, role)
VALUES
    ('Petugas', 'Desa Cangkir',   '3525152013001', '$2a$10$2F7QZ2wxtdX7s8WnSx0Xu.r12ROSBmpbZxD/5nn7zfXDDwvhLAAXO', '35.25.15.2013', 'Desa Cangkir',   'REGISTRAR'),
    ('Kepala',  'Desa Cangkir',   '3525152013002', '$2a$10$2F7QZ2wxtdX7s8WnSx0Xu.r12ROSBmpbZxD/5nn7zfXDDwvhLAAXO', '35.25.15.2013', 'Desa Cangkir',   'HEADMAN'),
    ('Petugas', 'Desa Tenaru',    '3525152010001', '$2a$10$2F7QZ2wxtdX7s8WnSx0Xu.r12ROSBmpbZxD/5nn7zfXDDwvhLAAXO', '35.25.15.2010', 'Desa Tenaru',    'REGISTRAR'),
    ('Kepala',  'Desa Tenaru',    '3525152010002', '$2a$10$2F7QZ2wxtdX7s8WnSx0Xu.r12ROSBmpbZxD/5nn7zfXDDwvhLAAXO', '35.25.15.2010', 'Desa Tenaru',    'HEADMAN'),
    ('Petugas', 'KUA Driyorejo',  '3525151001',    '$2a$10$2F7QZ2wxtdX7s8WnSx0Xu.r12ROSBmpbZxD/5nn7zfXDDwvhLAAXO', '3525151',       'KUA Driyorejo',  'OFFICER'),
    ('Kepala',  'KUA Driyorejo',  '3525151002',    '$2a$10$2F7QZ2wxtdX7s8WnSx0Xu.r12ROSBmpbZxD/5nn7zfXDDwvhLAAXO', '3525151',       'KUA Driyorejo',  'APPROVER'),
    ('Petugas', 'Desa Sananrejo', '3507092014001', '$2a$10$2F7QZ2wxtdX7s8WnSx0Xu.r12ROSBmpbZxD/5nn7zfXDDwvhLAAXO', '35.07.09.2014', 'Desa Sananrejo', 'REGISTRAR'),
    ('Kepala',  'Desa Sananrejo', '3507092014002', '$2a$10$2F7QZ2wxtdX7s8WnSx0Xu.r12ROSBmpbZxD/5nn7zfXDDwvhLAAXO', '35.07.09.2014', 'Desa Sananrejo', 'HEADMAN'),
    ('Petugas', 'KUA Turen',      '3507091001',    '$2a$10$2F7QZ2wxtdX7s8WnSx0Xu.r12ROSBmpbZxD/5nn7zfXDDwvhLAAXO', '3507091',       'KUA Turen',      'OFFICER'),
    ('Kepala',  'KUA Turen',      '3507091002',    '$2a$10$2F7QZ2wxtdX7s8WnSx0Xu.r12ROSBmpbZxD/5nn7zfXDDwvhLAAXO', '3507091',       'KUA Turen',      'APPROVER'),
    ('User',    NULL,             'user1',         '$2a$10$2F7QZ2wxtdX7s8WnSx0Xu.r12ROSBmpbZxD/5nn7zfXDDwvhLAAXO', NULL,            NULL,             'USER'),
    ('Super',   'User',           'superuser1',    '$2a$10$2F7QZ2wxtdX7s8WnSx0Xu.r12ROSBmpbZxD/5nn7zfXDDwvhLAAXO', NULL,            NULL,             'SUPER_USER')
ON CONFLICT (username) DO NOTHING;
