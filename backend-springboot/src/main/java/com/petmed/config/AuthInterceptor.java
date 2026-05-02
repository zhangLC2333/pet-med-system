package com.petmed.config;

import com.petmed.common.BusinessException;
import com.petmed.service.AuthTokenService;
import com.petmed.service.UserActionLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Optional;
import org.springframework.web.servlet.HandlerInterceptor;

public class AuthInterceptor implements HandlerInterceptor {

    public static final String PRINCIPAL_ATTR = "AUTH_PRINCIPAL";

    private final AuthTokenService authTokenService;
    private final UserActionLogService userActionLogService;

    public AuthInterceptor(AuthTokenService authTokenService, UserActionLogService userActionLogService) {
        this.authTokenService = authTokenService;
        this.userActionLogService = userActionLogService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String path = request.getRequestURI();
        if (path == null) {
            return true;
        }
        if (path.startsWith("/api/auth") || path.startsWith("/api/health")) {
            return true;
        }

        String token = extractToken(request);
        AuthTokenService.Principal principal = authTokenService.findPrincipal(token)
                .orElseThrow(() -> new BusinessException("未登录或登录已过期", 401));
        request.setAttribute(PRINCIPAL_ATTR, principal);
        request.setAttribute("REQ_START_MS", System.currentTimeMillis());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        String path = request.getRequestURI();
        if (path == null || path.startsWith("/api/auth") || path.startsWith("/api/health")) {
            return;
        }
        Object principalObj = request.getAttribute(PRINCIPAL_ATTR);
        if (!(principalObj instanceof AuthTokenService.Principal principal)) {
            return;
        }
        String method = Optional.ofNullable(request.getMethod()).orElse("");
        if ("GET".equalsIgnoreCase(method)) {
            return;
        }
        if (path.startsWith("/api/admin")) {
            return;
        }
        String action = "HTTP_" + method.toUpperCase() + " " + path;
        userActionLogService.logHttp(principal, request, action);
    }

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null) {
            return null;
        }
        String value = header.trim();
        if (value.toLowerCase().startsWith("bearer ")) {
            return value.substring(7).trim();
        }
        return value;
    }
}
