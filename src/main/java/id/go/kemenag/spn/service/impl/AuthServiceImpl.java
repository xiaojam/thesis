package id.go.kemenag.spn.service.impl;

import id.go.kemenag.spn.config.custom.CustomUserDetails;
import id.go.kemenag.spn.config.property.ApplicationSettingProperty;
import id.go.kemenag.spn.dto.auth.request.LoginRequest;
import id.go.kemenag.spn.dto.auth.request.RefreshTokenRequest;
import id.go.kemenag.spn.dto.auth.response.LoginResponse;
import id.go.kemenag.spn.exception.BusinessErrorException;
import id.go.kemenag.spn.service.AuthService;
import id.go.kemenag.spn.service.JwtService;
import id.go.kemenag.spn.service.RedisService;
import id.go.kemenag.spn.util.AuthUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private ApplicationSettingProperty applicationSettingProperty;

    @Autowired
    private RedisService redisService;

    @Autowired(required = false)
    private id.go.kemenag.spn.repository.UserRepository userRepository;

    @Autowired(required = false)
    private jakarta.servlet.http.HttpServletRequest httpServletRequest;

    private final java.util.Map<String, long[]> failedAttempts = new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    public LoginResponse login(LoginRequest request) {
        String clientIp = id.go.kemenag.spn.config.filter.RateLimitFilter.extractClientIp(httpServletRequest);
        String lockKey = request.getUsername() + "|" + clientIp;
        long now = System.currentTimeMillis();
        long[] attempts = failedAttempts.get(lockKey);
        if (attempts != null && attempts[0] >= 5 && (now - attempts[1]) < 300_000L) {
            throw new BusinessErrorException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Terlalu banyak percobaan login gagal. Silakan coba lagi dalam 5 menit."
            );
        }

        if (userRepository != null) {
            var userEntityOpt = userRepository.findFirstByUsernameAndDeletedFalse(request.getUsername());
            if (userEntityOpt.isPresent()) {
                String allowedIp = userEntityOpt.get().getAllowedIp();
                if (allowedIp != null && !allowedIp.isBlank()) {
                    boolean matched = java.util.Arrays.stream(allowedIp.split(","))
                        .map(id.go.kemenag.spn.config.filter.RateLimitFilter::normalizeIp)
                        .anyMatch(ip -> ip.equals("*") || ip.equals(clientIp));
                    if (!matched) {
                        throw new BusinessErrorException(
                            HttpStatus.FORBIDDEN,
                            "Login ditolak: IP Anda (" + clientIp + ") tidak sesuai dengan IP yang terdaftar untuk akun ini."
                        );
                    }
                }
            }
        }

        Authentication authentication;
        try {
            authentication = this.authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                    request.getUsername(),
                    request.getPassword()
                )
            );
        } catch (Exception ex) {
            failedAttempts.compute(lockKey, (k, existing) -> {
                if (existing == null || (now - existing[1]) >= 300_000L) {
                    return new long[]{1, now};
                }
                existing[0]++;
                existing[1] = now;
                return existing;
            });
            throw ex;
        }
        failedAttempts.remove(lockKey);

        UserDetails user = (UserDetails) authentication.getPrincipal();

        String accessToken = this.jwtService.generateAccessToken(user);
        String refreshToken = this.jwtService.generateRefreshToken(user);

        this.redisService.save(
            "refresh:" + user.getUsername(),
            refreshToken,
            this.applicationSettingProperty.getSecurity().getRefreshTtl()
        );

        return LoginResponse
            .builder()
            .accessToken(accessToken)
            .tokenType("Bearer")
            .refreshToken(refreshToken)
            .expiresIn(this.applicationSettingProperty.getRefreshTtl())
            .build();
    }

    @Override
    public LoginResponse refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();

        String username = this.jwtService.extractUsername(refreshToken);
        UserDetails user = this.userDetailsService.loadUserByUsername(username);

        if (!this.jwtService.isTokenValid(refreshToken, user)) {
            throw new BusinessErrorException(HttpStatus.UNAUTHORIZED, "Invalid or expired refresh token");
        }

        String savedToken = this.redisService.get("refresh:" + username);
        if (savedToken == null || !savedToken.equals(refreshToken)) {
            throw new BusinessErrorException(HttpStatus.UNAUTHORIZED, "Refresh token not recognized");
        }

        String newAccessToken = this.jwtService.generateAccessToken(user);
        String newRefreshToken = this.jwtService.generateRefreshToken(user);

        this.redisService.save(
            "refresh:" + username,
            newRefreshToken,
            this.applicationSettingProperty.getSecurity().getRefreshTtl()
        );

        return LoginResponse
            .builder()
            .accessToken(newAccessToken)
            .tokenType("Bearer")
            .refreshToken(newRefreshToken)
            .expiresIn(this.applicationSettingProperty.getRefreshTtl())
            .build();
    }

    @Override
    public void logout(String token) {
        String username = jwtService.extractUsername(token);

        redisService.delete("refresh:" + username);

        redisService.save(
            "blacklist:" + token,
            "true",
            applicationSettingProperty.getSecurity().getTtl()
        );
    }

    @Override
    public CustomUserDetails getCurrentUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        log.info("Auth in context = {}", auth);
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
            throw new BusinessErrorException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }

        return (CustomUserDetails) auth.getPrincipal();
    }
}
