package id.go.kemenag.spn.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Slf4j
@Component
public class MasterCsvSeeder implements ApplicationRunner {

    private static final int BATCH_SIZE = 2000;
    // BCrypt hash for default officer password: "@Nikah123"
    private static final String DEFAULT_PASSWORD_HASH =
        "$2a$10$2F7QZ2wxtdX7s8WnSx0Xu.r12ROSBmpbZxD/5nn7zfXDDwvhLAAXO";

    @Autowired(required = false)
    private JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        if (jdbcTemplate == null) {
            return;
        }
        try {
            Integer kuaCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM master WHERE group_name = 'KUA' AND deleted = FALSE",
                Integer.class
            );
            Integer userCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_detail WHERE deleted = FALSE",
                Integer.class
            );
            if (kuaCount != null && kuaCount >= 100 && userCount != null && userCount >= 200) {
                log.info("Master Wilayah, KUA ({}) & mapped users ({}) already seeded. Skipping CSV import.", kuaCount, userCount);
                return;
            }

            long start = System.currentTimeMillis();
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

            // 1. Seed Wilayah (Provinsi, Kabupaten/Kota, Kecamatan, Desa/Kelurahan)
            Resource[] wilayahResources = resolver.getResources("classpath*:datawilayah/*.csv");
            Map<String, String[]> provinces = new LinkedHashMap<>();
            Map<String, String[]> cities = new LinkedHashMap<>();
            Map<String, String[]> districts = new LinkedHashMap<>();
            List<String[]> villages = new ArrayList<>();

            for (Resource res : wilayahResources) {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(res.getInputStream(), StandardCharsets.UTF_8))) {
                    String header = br.readLine();
                    if (header == null) continue;
                    String line;
                    while ((line = br.readLine()) != null) {
                        if (line.isBlank()) continue;
                        List<String> cols = parseCsvLine(line);
                        if (cols.size() < 9) continue;
                        String villageCode = cols.get(0).trim();
                        String villageName = cols.get(1).trim();
                        String districtCode = cols.get(2).trim();
                        String districtName = cols.get(3).trim();
                        String cityCode = cols.get(4).trim();
                        String cityName = cols.get(5).trim();
                        String provCode = cols.get(6).trim();
                        String provName = cols.get(7).trim();
                        String villageType = cols.get(8).trim();

                        if (!provCode.isEmpty()) provinces.putIfAbsent(provCode, new String[]{provCode, provName});
                        if (!cityCode.isEmpty()) cities.putIfAbsent(cityCode, new String[]{cityCode, cityName, provCode});
                        if (!districtCode.isEmpty()) districts.putIfAbsent(districtCode, new String[]{districtCode, districtName, cityCode});
                        if (!villageCode.isEmpty()) {
                            villages.add(new String[]{villageCode, villageName, districtCode, capitalize(villageType)});
                        }
                    }
                }
            }

            batchInsertSimple("WILAYAH", "Provinsi", new ArrayList<>(provinces.values()));
            Map<String, UUID> parentMap = loadCodeIdMap("WILAYAH");
            batchInsertWithParent("WILAYAH", "Kabupaten/Kota", new ArrayList<>(cities.values()), parentMap);
            parentMap.putAll(loadCodeIdMap("WILAYAH"));
            batchInsertWithParent("WILAYAH", "Kecamatan", new ArrayList<>(districts.values()), parentMap);
            parentMap.putAll(loadCodeIdMap("WILAYAH"));
            batchInsertVillages(villages, parentMap);
            seedSampleVillageGeo();

            // 2. Seed KUA
            Resource[] kuaResources = resolver.getResources("classpath*:datakua/*.csv");
            List<String[]> kuaRows = new ArrayList<>();
            for (Resource res : kuaResources) {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(res.getInputStream(), StandardCharsets.UTF_8))) {
                    String header = br.readLine();
                    if (header == null) continue;
                    String line;
                    while ((line = br.readLine()) != null) {
                        if (line.isBlank()) continue;
                        List<String> cols = parseCsvLine(line);
                        if (cols.size() < 6) continue;
                        String kuaCode = cols.get(0).trim();
                        String kuaName = cols.get(1).trim();
                        String cityCodeRaw = cols.get(2).trim();
                        String cityCodeDotted = cityCodeRaw.length() == 4
                            ? cityCodeRaw.substring(0, 2) + "." + cityCodeRaw.substring(2)
                            : cityCodeRaw;
                        String desc = cols.get(3).trim() + ", " + cols.get(4).trim();
                        if (!kuaCode.isEmpty()) {
                            kuaRows.add(new String[]{kuaCode, kuaName, cityCodeDotted, desc});
                        }
                    }
                }
            }
            batchInsertKua(kuaRows, parentMap);

            // 3. Auto-map 2 default officers (001 & 002) per Village and per KUA
            //    Username format: [cleanSubdistrictCode/kuaCode]001 & [cleanSubdistrictCode/kuaCode]002 (tanpa titik)
            List<String[]> mappedUsers = new ArrayList<>(villages.size() * 2 + kuaRows.size() * 2);
            for (String[] v : villages) {
                String code = v[0];
                String cleanCode = code.replace(".", "");
                String label = v[3] + " " + v[1];
                mappedUsers.add(new String[]{"Petugas", label, cleanCode + "001", "REGISTRAR", code, label});
                mappedUsers.add(new String[]{"Kepala", label, cleanCode + "002", "HEADMAN", code, label});
            }
            for (String[] k : kuaRows) {
                String code = k[0];
                String cleanCode = code.replace(".", "");
                String name = k[1];
                mappedUsers.add(new String[]{"Petugas", name, cleanCode + "001", "OFFICER", code, name});
                mappedUsers.add(new String[]{"Kepala", name, cleanCode + "002", "APPROVER", code, name});
            }
            batchInsertMappedUsers(mappedUsers);

            log.info(
                "MasterCsvSeeder completed in {} ms: {} provinces, {} cities, {} districts, {} villages, {} KUAs, {} mapped users.",
                System.currentTimeMillis() - start,
                provinces.size(), cities.size(), districts.size(), villages.size(), kuaRows.size(), mappedUsers.size()
            );
        } catch (Exception ex) {
            log.warn("MasterCsvSeeder skipped or failed: {}", ex.getMessage());
        }
    }

    private void seedSampleVillageGeo() {
        jdbcTemplate.update(
            "UPDATE master SET latitude = -7.359200, longitude = 112.617500, address = 'Balai Desa Cangkir, Kec. Driyorejo, Kab. Gresik' WHERE code = '35.25.15.2013' AND group_name = 'WILAYAH'"
        );
        jdbcTemplate.update(
            "UPDATE master SET latitude = -7.351000, longitude = 112.628000, address = 'Balai Desa Tenaru, Kec. Driyorejo, Kab. Gresik' WHERE code = '35.25.15.2010' AND group_name = 'WILAYAH'"
        );
        jdbcTemplate.update(
            "UPDATE master SET latitude = -8.172500, longitude = 112.695000, address = 'Balai Desa Sananrejo, Kec. Turen, Kab. Malang' WHERE code = '35.07.09.2014' AND group_name = 'WILAYAH'"
        );
    }

    private void batchInsertSimple(String groupName, String desc, List<String[]> rows) {
        String sql = "INSERT INTO master (group_name, code, name, description) VALUES (?, ?, ?, ?) ON CONFLICT (group_name, code) WHERE deleted = FALSE DO NOTHING";
        for (int i = 0; i < rows.size(); i += BATCH_SIZE) {
            List<String[]> sub = rows.subList(i, Math.min(i + BATCH_SIZE, rows.size()));
            jdbcTemplate.batchUpdate(sql, sub, sub.size(), (ps, r) -> {
                ps.setString(1, groupName);
                ps.setString(2, r[0]);
                ps.setString(3, r[1]);
                ps.setString(4, desc);
            });
        }
    }

    private void batchInsertWithParent(String groupName, String desc, List<String[]> rows, Map<String, UUID> parentMap) {
        String sql = "INSERT INTO master (group_name, code, name, parent_id, description) VALUES (?, ?, ?, ?, ?) ON CONFLICT (group_name, code) WHERE deleted = FALSE DO NOTHING";
        for (int i = 0; i < rows.size(); i += BATCH_SIZE) {
            List<String[]> sub = rows.subList(i, Math.min(i + BATCH_SIZE, rows.size()));
            jdbcTemplate.batchUpdate(sql, sub, sub.size(), (ps, r) -> {
                ps.setString(1, groupName);
                ps.setString(2, r[0]);
                ps.setString(3, r[1]);
                UUID pid = parentMap.get(r[2]);
                if (pid != null) ps.setObject(4, pid); else ps.setNull(4, java.sql.Types.OTHER);
                ps.setString(5, desc);
            });
        }
    }

    private void batchInsertVillages(List<String[]> rows, Map<String, UUID> parentMap) {
        String sql = "INSERT INTO master (group_name, code, name, parent_id, description) VALUES ('WILAYAH', ?, ?, ?, ?) ON CONFLICT (group_name, code) WHERE deleted = FALSE DO NOTHING";
        for (int i = 0; i < rows.size(); i += BATCH_SIZE) {
            List<String[]> sub = rows.subList(i, Math.min(i + BATCH_SIZE, rows.size()));
            jdbcTemplate.batchUpdate(sql, sub, sub.size(), (ps, r) -> {
                ps.setString(1, r[0]);
                ps.setString(2, r[1]);
                UUID pid = parentMap.get(r[2]);
                if (pid != null) ps.setObject(3, pid); else ps.setNull(3, java.sql.Types.OTHER);
                ps.setString(4, r[3]);
            });
        }
    }

    private void batchInsertKua(List<String[]> rows, Map<String, UUID> parentMap) {
        String sql = "INSERT INTO master (group_name, code, name, parent_id, description) VALUES ('KUA', ?, ?, ?, ?) ON CONFLICT (group_name, code) WHERE deleted = FALSE DO NOTHING";
        for (int i = 0; i < rows.size(); i += BATCH_SIZE) {
            List<String[]> sub = rows.subList(i, Math.min(i + BATCH_SIZE, rows.size()));
            jdbcTemplate.batchUpdate(sql, sub, sub.size(), (ps, r) -> {
                ps.setString(1, r[0]);
                ps.setString(2, r[1]);
                UUID pid = parentMap.get(r[2]);
                if (pid != null) ps.setObject(3, pid); else ps.setNull(3, java.sql.Types.OTHER);
                ps.setString(4, r[3]);
            });
        }
    }

    private void batchInsertMappedUsers(List<String[]> rows) {
        String sql = "INSERT INTO user_detail (first_name, last_name, username, password, role, workplace_code, workplace_name) VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT (username) DO NOTHING";
        for (int i = 0; i < rows.size(); i += BATCH_SIZE) {
            List<String[]> sub = rows.subList(i, Math.min(i + BATCH_SIZE, rows.size()));
            jdbcTemplate.batchUpdate(sql, sub, sub.size(), (ps, r) -> {
                ps.setString(1, r[0]);
                ps.setString(2, r[1]);
                ps.setString(3, r[2]);
                ps.setString(4, DEFAULT_PASSWORD_HASH);
                ps.setString(5, r[3]);
                ps.setString(6, r[4]);
                ps.setString(7, r[5]);
            });
        }
    }

    private Map<String, UUID> loadCodeIdMap(String groupName) {
        Map<String, UUID> map = new HashMap<>();
        jdbcTemplate.query(
            "SELECT code, id FROM master WHERE group_name = ? AND deleted = FALSE",
            rs -> {
                map.put(rs.getString("code"), UUID.fromString(rs.getString("id")));
            },
            groupName
        );
        return map;
    }

    private String capitalize(String val) {
        if (val == null || val.isBlank()) return "Desa";
        String lower = val.trim().toLowerCase();
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    private List<String> parseCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                result.add(sb.toString());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        result.add(sb.toString());
        return result;
    }
}
