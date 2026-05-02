package com.petmed.repository;

import com.petmed.entity.AccountRole;
import com.petmed.entity.UserActionLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserActionLogRepository extends JpaRepository<UserActionLog, Long> {

    Page<UserActionLog> findByActorRole(AccountRole actorRole, Pageable pageable);

    Page<UserActionLog> findByActorRoleAndActorUsernameContainingIgnoreCase(
            AccountRole actorRole,
            String actorUsername,
            Pageable pageable
    );

    long deleteByActorId(Integer actorId);

    long deleteByTargetUserId(Integer targetUserId);
}
