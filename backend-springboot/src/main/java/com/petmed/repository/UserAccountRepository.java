package com.petmed.repository;

import com.petmed.entity.AccountRole;
import com.petmed.entity.UserAccount;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAccountRepository extends JpaRepository<UserAccount, Integer> {

    Optional<UserAccount> findByUsernameIgnoreCase(String username);

    boolean existsByRole(AccountRole role);
}
