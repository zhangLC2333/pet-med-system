package com.petmed.config;

import com.petmed.entity.AccountRole;
import com.petmed.entity.UserAccount;
import com.petmed.repository.UserAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AuthBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AuthBootstrap.class);

    private final UserAccountRepository userAccountRepository;
    private final Environment environment;
    private final JdbcTemplate jdbcTemplate;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthBootstrap(UserAccountRepository userAccountRepository, Environment environment, JdbcTemplate jdbcTemplate) {
        this.userAccountRepository = userAccountRepository;
        this.environment = environment;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        ensureAvatarColumn();
        boolean enabled = Boolean.parseBoolean(environment.getProperty("APP_BOOTSTRAP_ADMIN", "true"));
        if (!enabled) {
            return;
        }
        if (userAccountRepository.existsByRole(AccountRole.ADMIN)) {
            return;
        }
        String username = environment.getProperty("APP_ADMIN_USERNAME", "admin").trim().toLowerCase();
        String password = environment.getProperty("APP_ADMIN_PASSWORD", "admin123");

        UserAccount admin = new UserAccount();
        admin.setUsername(username);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(AccountRole.ADMIN);
        admin.setEnabled(true);
        userAccountRepository.save(admin);
        log.info("admin account initialized: {}", username);
    }

    private void ensureAvatarColumn() {
        try {
            String schema = jdbcTemplate.queryForObject("SELECT DATABASE()", String.class);
            if (schema == null || schema.isBlank()) {
                return;
            }
            Integer tableExists = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = ? AND table_name = 'user_accounts'",
                    Integer.class,
                    schema
            );
            if (tableExists == null || tableExists == 0) {
                return;
            }
            Integer columnExists = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = ? AND table_name = 'user_accounts' AND column_name = 'avatar_path'",
                    Integer.class,
                    schema
            );
            if (columnExists != null && columnExists > 0) {
                return;
            }
            jdbcTemplate.execute("ALTER TABLE user_accounts ADD COLUMN avatar_path VARCHAR(255) NULL");
            log.info("added column user_accounts.avatar_path");
        } catch (Exception ex) {
            log.warn("ensureAvatarColumn failed: {}", ex.getMessage());
        }
    }
}
