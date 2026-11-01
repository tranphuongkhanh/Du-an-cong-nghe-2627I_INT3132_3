package org.example.backend.repository;

import org.example.backend.entity.Account;
import org.example.backend.enums.AccountStatus;
import org.example.backend.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByEmailIgnoreCase(String email);

    Optional<Account> findByPhone(String phone);

    @Query("SELECT a FROM Account a WHERE LOWER(a.email) = LOWER(:identifier) OR a.phone = :identifier")
    Optional<Account> findByIdentifier(@Param("identifier") String identifier);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPhone(String phone);

    // Admin query methods
    List<Account> findAllByOrderByIdDesc();

    List<Account> findByRoleOrderByIdDesc(Role role);

    List<Account> findByStatusOrderByIdDesc(AccountStatus status);

    List<Account> findByRoleAndStatusOrderByIdDesc(Role role, AccountStatus status);

    @Query("SELECT a FROM Account a WHERE " +
            "(LOWER(a.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(a.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "a.phone LIKE CONCAT('%', :keyword, '%')) " +
            "ORDER BY a.id DESC")
    List<Account> searchByKeyword(@Param("keyword") String keyword);

    @Query("SELECT a FROM Account a WHERE a.role = :role AND " +
            "(LOWER(a.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(a.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "a.phone LIKE CONCAT('%', :keyword, '%')) " +
            "ORDER BY a.id DESC")
    List<Account> searchByKeywordAndRole(@Param("keyword") String keyword, @Param("role") Role role);

    @Query("SELECT a FROM Account a WHERE a.status = :status AND " +
            "(LOWER(a.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(a.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "a.phone LIKE CONCAT('%', :keyword, '%')) " +
            "ORDER BY a.id DESC")
    List<Account> searchByKeywordAndStatus(@Param("keyword") String keyword, @Param("status") AccountStatus status);

    @Query("SELECT a FROM Account a WHERE a.role = :role AND a.status = :status AND " +
            "(LOWER(a.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(a.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "a.phone LIKE CONCAT('%', :keyword, '%')) " +
            "ORDER BY a.id DESC")
    List<Account> searchByKeywordAndRoleAndStatus(@Param("keyword") String keyword, @Param("role") Role role, @Param("status") AccountStatus status);
}
