package id.go.kemenag.spn.controller.master;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/v1/master")
@Tag(name = "Master", description = "Master Wilayah & KUA API")
public class MasterController {

    private final JdbcTemplate jdbcTemplate;

    @Autowired
    public MasterController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/wilayah")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "search wilayah", description = "list provinces or children by parent_code, or search by keyword")
    public List<Map<String, Object>> listWilayah(
        @RequestParam(required = false) String parentCode,
        @RequestParam(required = false) String level,
        @RequestParam(required = false) String q
    ) {
        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase() + "%";
            return jdbcTemplate.queryForList(
                "SELECT code, name, description FROM master WHERE group_name = 'WILAYAH' AND deleted = FALSE AND (LOWER(name) LIKE ? OR LOWER(code) LIKE ?) ORDER BY code LIMIT 50",
                like, like
            );
        }
        if (parentCode != null && !parentCode.isBlank()) {
            return jdbcTemplate.queryForList(
                "SELECT m.code, m.name, m.description FROM master m JOIN master p ON m.parent_id = p.id WHERE m.group_name = 'WILAYAH' AND p.group_name = 'WILAYAH' AND p.code = ? AND m.deleted = FALSE ORDER BY m.name",
                parentCode.trim()
            );
        }
        String desc = (level != null && !level.isBlank()) ? level.trim() : "Provinsi";
        return jdbcTemplate.queryForList(
            "SELECT code, name, description FROM master WHERE group_name = 'WILAYAH' AND description = ? AND deleted = FALSE ORDER BY name LIMIT 100",
            desc
        );
    }

    @GetMapping("/kua")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "search KUA", description = "search KUA offices by city code or keyword")
    public List<Map<String, Object>> listKua(
        @RequestParam(required = false) String cityCode,
        @RequestParam(required = false) String q
    ) {
        if (cityCode != null && !cityCode.isBlank()) {
            return jdbcTemplate.queryForList(
                "SELECT m.code, m.name, m.description FROM master m JOIN master p ON m.parent_id = p.id WHERE m.group_name = 'KUA' AND p.code = ? AND m.deleted = FALSE ORDER BY m.name",
                cityCode.trim()
            );
        }
        String like = q != null && !q.isBlank() ? "%" + q.trim().toLowerCase() + "%" : "%";
        return jdbcTemplate.queryForList(
            "SELECT code, name, description FROM master WHERE group_name = 'KUA' AND deleted = FALSE AND (LOWER(name) LIKE ? OR LOWER(code) LIKE ?) ORDER BY name LIMIT 50",
            like, like
        );
    }
}
