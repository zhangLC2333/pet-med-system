package com.petmed.controller;

import com.petmed.common.ApiResponse;
import com.petmed.common.BusinessException;
import com.petmed.config.AuthInterceptor;
import com.petmed.service.AuthTokenService.Principal;
import com.petmed.service.ProfileService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me(HttpServletRequest request) {
        Principal principal = requirePrincipal(request);
        return ApiResponse.success(profileService.getMe(principal));
    }

    @PostMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, Object>> uploadAvatar(
            HttpServletRequest request,
            @RequestPart("file") MultipartFile file
    ) {
        Principal principal = requirePrincipal(request);
        return ApiResponse.success(profileService.uploadAvatar(principal, file));
    }

    @GetMapping("/avatar")
    public ResponseEntity<byte[]> avatar(HttpServletRequest request) {
        Principal principal = requirePrincipal(request);
        byte[] bytes = profileService.loadMyAvatarBytes(principal);
        String contentType = profileService.resolveAvatarContentType(principal);
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .contentType(MediaType.parseMediaType(contentType))
                .body(bytes);
    }

    private Principal requirePrincipal(HttpServletRequest request) {
        Object principalObj = request.getAttribute(AuthInterceptor.PRINCIPAL_ATTR);
        if (!(principalObj instanceof Principal principal)) {
            throw new BusinessException("未登录或登录已过期", 401);
        }
        return principal;
    }
}

