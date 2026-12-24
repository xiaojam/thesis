package id.go.kemenag.spn.config.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class RateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000L;
    private static final int AUTH_MAX_PER_MIN = 15;
    private static final int GENERAL_MAX_PER_MIN = 120;

    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI();
        boolean isAuthEndpoint = path.startsWith("/v1/auth/login")
            || path.startsWith("/v1/application/marriage/preserve/login");

        int limit = isAuthEndpoint ? AUTH_MAX_PER_MIN : GENERAL_MAX_PER_MIN;
        String clientIp = extractClientIp(request);
        String key = (isAuthEndpoint ? "auth:" : "api:") + clientIp;

        if (!allowRequest(key, limit)) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType("application/json");
            response.getWriter().write("{\"message\":\"Terlalu banyak permintaan dari IP Anda. Silakan coba lagi dalam 1 menit.\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean allowRequest(String key, int limit) {
        long now = System.currentTimeMillis();
        WindowCounter counter = counters.compute(key, (k, existing) -> {
            if (existing == null || now - existing.windowStart > WINDOW_MS) {
                return new WindowCounter(now, 1);
            }
            existing.count++;
            return existing;
        });
        return counter.count <= limit;
    }

    public static String extractClientIp(HttpServletRequest request) {
        if (request == null) return "unknown";
        String xff = request.getHeader("X-Forwarded-For");
        String ip = (xff != null && !xff.isBlank()) ? xff.split(",")[0].trim() : request.getRemoteAddr();
        return normalizeIp(ip);
    }

    public static String normalizeIp(String ip) {
        if (ip == null) return "";
        String trimmed = ip.trim();
        if ("0:0:0:0:0:0:0:1".equals(trimmed) || "::1".equals(trimmed)) {
            return "127.0.0.1";
        }
        if (trimmed.startsWith("::ffff:")) {
            return trimmed.substring(7);
        }
        return trimmed;
    }

    private static class WindowCounter {
        final long windowStart;
        int count;

        WindowCounter(long windowStart, int count) {
            this.windowStart = windowStart;
            this.count = count;
        }
    }
}
