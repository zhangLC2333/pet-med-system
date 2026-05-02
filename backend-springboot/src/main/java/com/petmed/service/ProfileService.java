package com.petmed.service;

import com.petmed.common.BusinessException;
import com.petmed.config.AppProperties;
import com.petmed.entity.UserAccount;
import com.petmed.repository.UserAccountRepository;
import com.petmed.util.PathUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProfileService {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/png", "image/jpeg", "image/webp");
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final UserAccountRepository userAccountRepository;
    private final AppProperties appProperties;

    public ProfileService(UserAccountRepository userAccountRepository, AppProperties appProperties) {
        this.userAccountRepository = userAccountRepository;
        this.appProperties = appProperties;
    }

    public Map<String, Object> getMe(AuthTokenService.Principal principal) {
        if (principal.role() != com.petmed.entity.AccountRole.STAFF) {
            throw new BusinessException("管理员无需头像", 403);
        }
        UserAccount account = userAccountRepository.findById(principal.userId())
                .orElseThrow(() -> new BusinessException("账号不存在", 404));
        return toProfile(account);
    }

    @Transactional
    public Map<String, Object> uploadAvatar(AuthTokenService.Principal principal, MultipartFile file) {
        if (principal.role() != com.petmed.entity.AccountRole.STAFF) {
            throw new BusinessException("管理员无需头像", 403);
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请上传头像文件");
        }
        if (file.getSize() > 2L * 1024 * 1024) {
            throw new BusinessException("头像文件不能超过 2MB");
        }
        String contentType = Optional.ofNullable(file.getContentType()).orElse("").toLowerCase(Locale.ROOT);
        if (!ALLOWED_TYPES.contains(contentType)) {
            throw new BusinessException("仅支持 PNG/JPEG/WEBP 图片");
        }

        UserAccount account = userAccountRepository.findById(principal.userId())
                .orElseThrow(() -> new BusinessException("账号不存在", 404));

        String suffix = contentType.equals(MediaType.IMAGE_PNG_VALUE) ? ".png"
                : contentType.equals("image/webp") ? ".webp" : ".jpg";

        Path avatarDir = storageDir().resolve("avatars").resolve(LocalDate.now().format(DAY_FORMAT));
        try {
            Files.createDirectories(avatarDir);
            String filename = "u" + account.getId() + "_" + System.currentTimeMillis() + "_"
                    + UUID.randomUUID().toString().replace("-", "").substring(0, 8) + suffix;
            Path target = avatarDir.resolve(filename);
            file.transferTo(target);

            String old = account.getAvatarPath();
            account.setAvatarPath("avatars/" + LocalDate.now().format(DAY_FORMAT) + "/" + filename);
            userAccountRepository.save(account);

            deleteAvatarPathIfExists(old);
            return toProfile(account);
        } catch (IOException ex) {
            throw new BusinessException("保存头像失败：" + ex.getMessage(), 500);
        }
    }

    public byte[] loadMyAvatarBytes(AuthTokenService.Principal principal) {
        if (principal.role() != com.petmed.entity.AccountRole.STAFF) {
            throw new BusinessException("未设置头像", 404);
        }
        UserAccount account = userAccountRepository.findById(principal.userId())
                .orElseThrow(() -> new BusinessException("账号不存在", 404));
        String avatarPath = account.getAvatarPath();
        if (avatarPath == null || avatarPath.isBlank()) {
            throw new BusinessException("未设置头像", 404);
        }
        Path file = resolveAvatarPath(avatarPath);
        if (!Files.exists(file)) {
            throw new BusinessException("头像文件不存在", 404);
        }
        try {
            return Files.readAllBytes(file);
        } catch (IOException ex) {
            throw new BusinessException("读取头像失败：" + ex.getMessage(), 500);
        }
    }

    public String resolveAvatarContentType(AuthTokenService.Principal principal) {
        UserAccount account = userAccountRepository.findById(principal.userId())
                .orElseThrow(() -> new BusinessException("账号不存在", 404));
        String avatarPath = account.getAvatarPath();
        if (avatarPath == null || avatarPath.isBlank()) {
            return MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
        String lower = avatarPath.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) {
            return MediaType.IMAGE_PNG_VALUE;
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return MediaType.IMAGE_JPEG_VALUE;
        }
        return MediaType.APPLICATION_OCTET_STREAM_VALUE;
    }

    @Transactional
    public void deleteAvatarForUser(Integer userId) {
        if (userId == null) {
            return;
        }
        userAccountRepository.findById(userId).ifPresent(account -> {
            String old = account.getAvatarPath();
            account.setAvatarPath(null);
            userAccountRepository.save(account);
            deleteAvatarPathIfExists(old);
        });
    }

    private Map<String, Object> toProfile(UserAccount account) {
        return Map.of(
                "id", account.getId(),
                "username", account.getUsername(),
                "role", account.getRole().name(),
                "enabled", account.isEnabled(),
                "avatar_path", account.getAvatarPath()
        );
    }

    private void deleteAvatarPathIfExists(String avatarPath) {
        if (avatarPath == null || avatarPath.isBlank()) {
            return;
        }
        try {
            Path file = resolveAvatarPath(avatarPath);
            Files.deleteIfExists(file);
        } catch (Exception ignored) {
        }
    }

    private Path resolveAvatarPath(String avatarPath) {
        String clean = avatarPath.replace("\\", "/").trim();
        if (clean.startsWith("/")) {
            clean = clean.substring(1);
        }
        if (!clean.startsWith("avatars/")) {
            throw new BusinessException("非法头像路径", 400);
        }
        Path resolved = storageDir().resolve(clean).normalize();
        Path base = storageDir().resolve("avatars").normalize();
        if (!resolved.startsWith(base)) {
            throw new BusinessException("非法头像路径", 400);
        }
        return resolved;
    }

    private Path storageDir() {
        Path path = PathUtils.resolvePath(appProperties.getStorageDir());
        if (path == null) {
            path = PathUtils.projectDir().resolve("storage").normalize();
        }
        try {
            Files.createDirectories(path);
        } catch (IOException ex) {
            throw new BusinessException("failed to create storage dir: " + ex.getMessage(), 500);
        }
        return path;
    }
}
