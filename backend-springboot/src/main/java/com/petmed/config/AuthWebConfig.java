package com.petmed.config;

import com.petmed.service.AuthTokenService;
import com.petmed.service.UserActionLogService;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AuthWebConfig implements WebMvcConfigurer {

    private final AuthTokenService authTokenService;
    private final UserActionLogService userActionLogService;

    public AuthWebConfig(AuthTokenService authTokenService, UserActionLogService userActionLogService) {
        this.authTokenService = authTokenService;
        this.userActionLogService = userActionLogService;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AuthInterceptor(authTokenService, userActionLogService))
                .addPathPatterns("/api/**");
    }
}
