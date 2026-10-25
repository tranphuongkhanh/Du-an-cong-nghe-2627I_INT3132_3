package org.example.backend.repository;

import org.example.backend.entity.VerificationToken;
import org.example.backend.enums.VerificationTokenType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface VerificationTokenRepository extends JpaRepository<VerificationToken, Long> {

    Optional<VerificationToken> findByTokenHashAndType(String tokenHash, VerificationTokenType type);

    @Modifying
    @Query("DELETE FROM VerificationToken v WHERE v.account.id = :accountId AND v.type = :type")
    int deleteByAccountIdAndType(@Param("accountId") Long accountId, @Param("type") VerificationTokenType type);

    @Modifying
    @Query("DELETE FROM VerificationToken v WHERE v.expiresAt < :now")
    int deleteExpiredTokens(@Param("now") Instant now);
}
