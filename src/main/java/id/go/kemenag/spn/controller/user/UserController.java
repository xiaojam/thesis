package id.go.kemenag.spn.controller.user;

import id.go.kemenag.spn.constant.ApplicationConstant;
import id.go.kemenag.spn.constant.AuthConstant;
import id.go.kemenag.spn.dto.user.request.CreateUserRequest;
import id.go.kemenag.spn.dto.user.response.UserResponse;
import id.go.kemenag.spn.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/v1/user")
@Tag(name = "User", description = "User API")
public class UserController {

    final UserService userService;

    @Autowired(required = false)
    org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @Autowired(required = false)
    org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @Autowired(required = false)
    id.go.kemenag.spn.service.AuthService authService;

    @Autowired
    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(AuthConstant.ROLE_ADMIN)
    @Operation(summary = "create user", description = "create user that have authentication access to the system" )
    UserResponse createUser(@RequestBody @Valid CreateUserRequest request) {
        return this.userService.createUser(request);
    }

    @GetMapping("check-availability")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize(AuthConstant.ROLE_ADMIN)
    @Operation(summary = "check username availability", description = "check if a username is available" )
    Boolean checkUsernameAvailability(@RequestParam String username) {
        return this.userService.checkUsernameAvailability(username);
    }

    @GetMapping("/workplace")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize(AuthConstant.ROLE_MARRIAGE_PROCESSOR)
    @Operation(summary = "list officers in workplace", description = "list 001 and 002 officer accounts for current workplace")
    public java.util.List<java.util.Map<String, Object>> listWorkplaceOfficers(
        @RequestParam(required = false) String workplaceCode
    ) {
        if (jdbcTemplate == null) return java.util.List.of();
        String code = workplaceCode;
        if ((code == null || code.isBlank()) && authService != null && authService.getCurrentUser() != null) {
            code = authService.getCurrentUser().getWorkplaceCode();
        }
        if (code == null || code.isBlank()) return java.util.List.of();
        return jdbcTemplate.queryForList(
            "SELECT username, front_title, first_name, last_name, back_title, employee_id, role, workplace_code, workplace_name, allowed_ip FROM user_detail WHERE workplace_code = ? AND deleted = FALSE ORDER BY username",
            code.trim()
        );
    }

    @PutMapping("/workplace/{username}")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize(AuthConstant.ROLE_MARRIAGE_PROCESSOR)
    @Operation(summary = "update officer profile or reset password", description = "update officer name or password when staff changes")
    public java.util.Map<String, Object> updateWorkplaceOfficer(
        @PathVariable String username,
        @RequestBody java.util.Map<String, String> body
    ) {
        if (jdbcTemplate == null) return java.util.Map.of("updated", false);
        String frontTitle = body.get("front_title");
        String firstName = body.get("first_name");
        String lastName = body.get("last_name");
        String backTitle = body.get("back_title");
        String employeeId = body.get("employee_id");
        String newPassword = body.get("password");
        String allowedIp = body.get("allowed_ip");

        if (firstName != null && !firstName.isBlank()) {
            jdbcTemplate.update(
                "UPDATE user_detail SET front_title = ?, first_name = ?, last_name = ?, back_title = ?, employee_id = ?, updated_at = now() WHERE username = ? AND deleted = FALSE",
                frontTitle != null && !frontTitle.isBlank() ? frontTitle.trim() : null,
                firstName.trim(),
                lastName != null && !lastName.isBlank() ? lastName.trim() : null,
                backTitle != null && !backTitle.isBlank() ? backTitle.trim() : null,
                employeeId != null && !employeeId.isBlank() ? employeeId.trim() : null,
                username
            );
        }
        if (allowedIp != null) {
            jdbcTemplate.update(
                "UPDATE user_detail SET allowed_ip = ?, updated_at = now() WHERE username = ? AND deleted = FALSE",
                allowedIp.isBlank() ? null : allowedIp.trim(), username
            );
        }
        if (newPassword != null && !newPassword.isBlank() && passwordEncoder != null) {
            jdbcTemplate.update(
                "UPDATE user_detail SET password = ?, updated_at = now() WHERE username = ? AND deleted = FALSE",
                passwordEncoder.encode(newPassword), username
            );
        }
        return java.util.Map.of("username", username, "updated", true);
    }
}
