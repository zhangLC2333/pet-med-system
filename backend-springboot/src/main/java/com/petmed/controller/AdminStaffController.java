package com.petmed.controller;

import com.petmed.common.ApiResponse;
import com.petmed.common.BusinessException;
import com.petmed.config.AuthInterceptor;
import com.petmed.entity.AccountRole;
import com.petmed.entity.UserActionLog;
import com.petmed.service.AdminStaffService;
import com.petmed.service.AuthTokenService.Principal;
import com.petmed.service.UserActionLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/staff")
public class AdminStaffController {

    private final AdminStaffService adminStaffService;
    private final UserActionLogService userActionLogService;

    public AdminStaffController(AdminStaffService adminStaffService, UserActionLogService userActionLogService) {
        this.adminStaffService = adminStaffService;
        this.userActionLogService = userActionLogService;
    }

    public record CreateStaffRequest(
            @NotBlank @Size(min = 3, max = 32) String username,
            @NotBlank @Size(min = 6, max = 64) String password
    ) {
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list(HttpServletRequest request) {
        Principal principal = requireAdmin(request);
        return ApiResponse.success(adminStaffService.listStaff());
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> create(
            HttpServletRequest request,
            @Valid @RequestBody CreateStaffRequest payload
    ) {
        Principal principal = requireAdmin(request);
        Map<String, Object> created = adminStaffService.createStaff(payload.username(), payload.password());
        Integer targetId = (Integer) created.get("id");
        String targetUsername = String.valueOf(created.get("username"));
        userActionLogService.logAdminAction(principal, request, "ADMIN_CREATE_STAFF", targetId, targetUsername, null);
        return ApiResponse.success(created);
    }

    @PostMapping("/{id}/disable")
    public ApiResponse<Map<String, Object>> disable(HttpServletRequest request, @PathVariable("id") Integer id) {
        Principal principal = requireAdmin(request);
        Map<String, Object> updated = adminStaffService.disableStaff(id);
        userActionLogService.logAdminAction(principal, request, "ADMIN_DISABLE_STAFF", id,
                String.valueOf(updated.get("username")), null);
        return ApiResponse.success(updated);
    }

    @PostMapping("/{id}/enable")
    public ApiResponse<Map<String, Object>> enable(HttpServletRequest request, @PathVariable("id") Integer id) {
        Principal principal = requireAdmin(request);
        Map<String, Object> updated = adminStaffService.enableStaff(id);
        userActionLogService.logAdminAction(principal, request, "ADMIN_ENABLE_STAFF", id,
                String.valueOf(updated.get("username")), null);
        return ApiResponse.success(updated);
    }

    @PostMapping("/{id}/delete")
    public ApiResponse<Map<String, Object>> delete(HttpServletRequest request, @PathVariable("id") Integer id) {
        Principal principal = requireAdmin(request);
        Map<String, Object> deleted = adminStaffService.deleteStaff(id);
        userActionLogService.logAdminAction(principal, request, "ADMIN_DELETE_STAFF", id, null, null);
        return ApiResponse.success(deleted);
    }

    @GetMapping("/logs")
    public ApiResponse<Map<String, Object>> listLogs(
            HttpServletRequest request,
            @RequestParam(value = "q", required = false) String keyword,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "50") int size
    ) {
        requireAdmin(request);
        Page<UserActionLog> result = userActionLogService.listStaffLogs(keyword, Math.max(page, 0),
                Math.min(Math.max(size, 1), 200));
        return ApiResponse.success(Map.of(
                "content", result.getContent(),
                "page", result.getNumber(),
                "size", result.getSize(),
                "total", result.getTotalElements()
        ));
    }

    private Principal requireAdmin(HttpServletRequest request) {
        Object principalObj = request.getAttribute(AuthInterceptor.PRINCIPAL_ATTR);
        if (!(principalObj instanceof Principal principal)) {
            throw new BusinessException("未登录或登录已过期", 401);
        }
        if (principal.role() != AccountRole.ADMIN) {
            throw new BusinessException("无权限", 403);
        }
        return principal;
    }
}
