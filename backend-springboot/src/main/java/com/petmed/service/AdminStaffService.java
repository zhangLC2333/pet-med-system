package com.petmed.service;

import com.petmed.common.BusinessException;
import com.petmed.entity.AccountRole;
import com.petmed.entity.UserAccount;
import com.petmed.repository.UserActionLogRepository;
import com.petmed.repository.UserAccountRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminStaffService {

    private final UserAccountRepository userAccountRepository;
    private final UserActionLogRepository userActionLogRepository;
    private final AuthTokenService authTokenService;
    private final ProfileService profileService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AdminStaffService(
            UserAccountRepository userAccountRepository,
            UserActionLogRepository userActionLogRepository,
            AuthTokenService authTokenService,
            ProfileService profileService
    ) {
        this.userAccountRepository = userAccountRepository;
        this.userActionLogRepository = userActionLogRepository;
        this.authTokenService = authTokenService;
        this.profileService = profileService;
    }

    public List<Map<String, Object>> listStaff() {
        return userAccountRepository.findAll().stream()
                .filter(account -> account.getRole() == AccountRole.STAFF)
                .sorted((a, b) -> Integer.compare(b.getId(), a.getId()))
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public Map<String, Object> createStaff(String username, String rawPassword) {
        String normalizedUsername = normalizeUsername(username);
        if (userAccountRepository.findByUsernameIgnoreCase(normalizedUsername).isPresent()) {
            throw new BusinessException("用户名已存在");
        }
        UserAccount account = new UserAccount();
        account.setUsername(normalizedUsername);
        account.setPasswordHash(passwordEncoder.encode(rawPassword));
        account.setRole(AccountRole.STAFF);
        account.setEnabled(true);
        userAccountRepository.save(account);
        return toDto(account);
    }

    @Transactional
    public Map<String, Object> disableStaff(Integer staffId) {
        UserAccount account = userAccountRepository.findById(staffId)
                .orElseThrow(() -> new BusinessException("员工不存在", 404));
        if (account.getRole() != AccountRole.STAFF) {
            throw new BusinessException("只能操作员工账号", 400);
        }
        account.setEnabled(false);
        userAccountRepository.save(account);
        return toDto(account);
    }

    @Transactional
    public Map<String, Object> enableStaff(Integer staffId) {
        UserAccount account = userAccountRepository.findById(staffId)
                .orElseThrow(() -> new BusinessException("员工不存在", 404));
        if (account.getRole() != AccountRole.STAFF) {
            throw new BusinessException("只能操作员工账号", 400);
        }
        account.setEnabled(true);
        userAccountRepository.save(account);
        return toDto(account);
    }

    @Transactional
    public Map<String, Object> deleteStaff(Integer staffId) {
        UserAccount account = userAccountRepository.findById(staffId)
                .orElseThrow(() -> new BusinessException("员工不存在", 404));
        if (account.getRole() != AccountRole.STAFF) {
            throw new BusinessException("只能删除员工账号", 400);
        }

        authTokenService.revokeAllForUserId(account.getId());
        userActionLogRepository.deleteByActorId(account.getId());
        userActionLogRepository.deleteByTargetUserId(account.getId());
        profileService.deleteAvatarForUser(account.getId());
        userAccountRepository.delete(account);

        return Map.of(
                "id", staffId,
                "deleted", true
        );
    }

    private Map<String, Object> toDto(UserAccount account) {
        return Map.of(
                "id", account.getId(),
                "username", account.getUsername(),
                "role", account.getRole().name(),
                "enabled", account.isEnabled(),
                "created_at", account.getCreatedAt(),
                "updated_at", account.getUpdatedAt()
        );
    }

    private String normalizeUsername(String username) {
        if (username == null) {
            throw new BusinessException("用户名不能为空");
        }
        String normalized = username.trim().toLowerCase();
        if (normalized.length() < 3 || normalized.length() > 32) {
            throw new BusinessException("用户名长度需为 3-32");
        }
        if (!normalized.matches("^[a-z0-9_]+$")) {
            throw new BusinessException("用户名仅支持字母/数字/下划线");
        }
        return normalized;
    }
}
