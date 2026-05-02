package com.petmed.service;

import com.petmed.common.BusinessException;
import com.petmed.entity.AccountRole;
import com.petmed.entity.UserAccount;
import com.petmed.repository.UserAccountRepository;
import com.petmed.service.AuthTokenService.Principal;
import java.util.Locale;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserAccountRepository userAccountRepository;
    private final AuthTokenService authTokenService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthService(UserAccountRepository userAccountRepository, AuthTokenService authTokenService) {
        this.userAccountRepository = userAccountRepository;
        this.authTokenService = authTokenService;
    }

    @Transactional
    public UserAccount registerStaff(String username, String rawPassword) {
        String normalizedUsername = normalizeUsername(username);
        if (userAccountRepository.findByUsernameIgnoreCase(normalizedUsername).isPresent()) {
            throw new BusinessException("用户名已存在");
        }
        UserAccount account = new UserAccount();
        account.setUsername(normalizedUsername);
        account.setPasswordHash(passwordEncoder.encode(rawPassword));
        account.setRole(AccountRole.STAFF);
        account.setEnabled(true);
        return userAccountRepository.save(account);
    }

    public LoginResult loginAdmin(String username, String rawPassword) {
        return loginWithRole(username, rawPassword, AccountRole.ADMIN);
    }

    public LoginResult loginStaff(String username, String rawPassword) {
        return loginWithRole(username, rawPassword, AccountRole.STAFF);
    }

    public void logout(String token) {
        authTokenService.revoke(token);
    }

    private LoginResult loginWithRole(String username, String rawPassword, AccountRole requiredRole) {
        String normalizedUsername = normalizeUsername(username);
        UserAccount account = userAccountRepository.findByUsernameIgnoreCase(normalizedUsername)
                .orElseThrow(() -> new BusinessException("账号或密码错误", 401));
        if (!account.isEnabled()) {
            throw new BusinessException("账号已被禁用", 403);
        }
        if (account.getRole() != requiredRole) {
            throw new BusinessException("账号类型不匹配", 403);
        }
        if (!passwordEncoder.matches(rawPassword, account.getPasswordHash())) {
            throw new BusinessException("账号或密码错误", 401);
        }
        Principal principal = new Principal(account.getId(), account.getUsername(), account.getRole());
        String token = authTokenService.issueToken(principal);
        return new LoginResult(token, principal, account.getAvatarPath());
    }

    private String normalizeUsername(String username) {
        if (username == null) {
            throw new BusinessException("用户名不能为空");
        }
        String normalized = username.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() < 3 || normalized.length() > 32) {
            throw new BusinessException("用户名长度需为 3-32");
        }
        if (!normalized.matches("^[a-z0-9_]+$")) {
            throw new BusinessException("用户名仅支持字母/数字/下划线");
        }
        return normalized;
    }

    public record LoginResult(String token, Principal principal, String avatarPath) {
    }
}
