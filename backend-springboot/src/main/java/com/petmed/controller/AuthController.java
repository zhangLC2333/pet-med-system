package com.petmed.controller;

import com.petmed.common.ApiResponse;
import com.petmed.service.AuthService;
import com.petmed.service.AuthService.LoginResult;
import com.petmed.service.AuthTokenService.Principal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    public record LoginRequest(
            @NotBlank @Size(min = 3, max = 32) String username,
            @NotBlank @Size(min = 6, max = 64) String password
    ) {
    }

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 32) String username,
            @NotBlank @Size(min = 6, max = 64) String password
    ) {
    }

    @PostMapping("/admin/login")
    public ApiResponse<Map<String, Object>> adminLogin(@Valid @RequestBody LoginRequest request) {
        LoginResult result = authService.loginAdmin(request.username(), request.password());
        return ApiResponse.success(toResponse(result));
    }

    @PostMapping("/staff/login")
    public ApiResponse<Map<String, Object>> staffLogin(@Valid @RequestBody LoginRequest request) {
        LoginResult result = authService.loginStaff(request.username(), request.password());
        return ApiResponse.success(toResponse(result));
    }

    @PostMapping("/staff/register")
    public ApiResponse<Map<String, Object>> staffRegister(@Valid @RequestBody RegisterRequest request) {
        var account = authService.registerStaff(request.username(), request.password());
        LoginResult result = authService.loginStaff(account.getUsername(), request.password());
        return ApiResponse.success(toResponse(result));
    }

    @PostMapping("/logout")
    public ApiResponse<Map<String, Object>> logout(HttpServletRequest request) {
        String token = extractToken(request);
        authService.logout(token);
        return ApiResponse.success(Map.of("ok", true));
    }

    private Map<String, Object> toResponse(LoginResult result) {
        Principal principal = result.principal();
        String avatarPath = result.avatarPath() == null ? "" : result.avatarPath();
        return Map.of(
                "token", result.token(),
                "user", Map.of(
                        "id", principal.userId(),
                        "username", principal.username(),
                        "role", principal.role().name(),
                        "avatar_path", avatarPath
                )
        );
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
