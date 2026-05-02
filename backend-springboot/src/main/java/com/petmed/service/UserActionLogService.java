package com.petmed.service;

import com.petmed.entity.AccountRole;
import com.petmed.entity.UserActionLog;
import com.petmed.repository.UserActionLogRepository;
import com.petmed.service.AuthTokenService.Principal;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class UserActionLogService {

    private final UserActionLogRepository userActionLogRepository;

    public UserActionLogService(UserActionLogRepository userActionLogRepository) {
        this.userActionLogRepository = userActionLogRepository;
    }

    public void logHttp(Principal principal, HttpServletRequest request, String action) {
        UserActionLog log = new UserActionLog();
        log.setActorId(principal.userId());
        log.setActorUsername(principal.username());
        log.setActorRole(principal.role());
        log.setAction(action);
        log.setRequestMethod(Optional.ofNullable(request.getMethod()).orElse(""));
        log.setRequestPath(Optional.ofNullable(request.getRequestURI()).orElse(""));
        log.setRequestIp(extractIp(request));
        log.setUserAgent(Optional.ofNullable(request.getHeader("User-Agent")).orElse(""));
        userActionLogRepository.save(log);
    }

    public void logAdminAction(Principal principal, HttpServletRequest request, String action, Integer targetUserId,
                               String targetUsername, String detailJson) {
        UserActionLog log = new UserActionLog();
        log.setActorId(principal.userId());
        log.setActorUsername(principal.username());
        log.setActorRole(principal.role());
        log.setAction(action);
        log.setTargetUserId(targetUserId);
        log.setTargetUsername(targetUsername);
        log.setRequestMethod(Optional.ofNullable(request.getMethod()).orElse(""));
        log.setRequestPath(Optional.ofNullable(request.getRequestURI()).orElse(""));
        log.setRequestIp(extractIp(request));
        log.setUserAgent(Optional.ofNullable(request.getHeader("User-Agent")).orElse(""));
        log.setDetailJson(detailJson);
        userActionLogRepository.save(log);
    }

    public Page<UserActionLog> listStaffLogs(String keyword, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        if (keyword == null || keyword.isBlank()) {
            return userActionLogRepository.findByActorRole(AccountRole.STAFF, pageable);
        }
        return userActionLogRepository.findByActorRoleAndActorUsernameContainingIgnoreCase(AccountRole.STAFF, keyword,
                pageable);
    }

    private String extractIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return Optional.ofNullable(request.getRemoteAddr()).orElse("");
    }
}
