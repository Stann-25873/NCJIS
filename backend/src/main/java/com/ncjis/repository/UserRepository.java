package com.ncjis.repository;

import com.ncjis.entity.User;
import com.ncjis.entity.enums.RoleCode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query("""
            SELECT DISTINCT u FROM User u
            JOIN u.roles r
            WHERE r.code = :role
            """)
    List<User> findAllByRole(@Param("role") RoleCode role);

    @Query("""
            SELECT DISTINCT u FROM User u
            JOIN u.roles r
            WHERE r.code IN :roles
            """)
    List<User> findAllByRoleIn(@Param("roles") List<RoleCode> roles);

    @Query("""
            SELECT COUNT(DISTINCT u) FROM User u
            JOIN u.roles r
            WHERE r.code = :role
            """)
    long countByRole(@Param("role") RoleCode role);

    @Query("""
            SELECT u FROM User u
            WHERE LOWER(u.email)     LIKE LOWER(CONCAT('%', :term, '%'))
               OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :term, '%'))
               OR LOWER(u.lastName)  LIKE LOWER(CONCAT('%', :term, '%'))
            """)
    Page<User> search(@Param("term") String term, Pageable pageable);
}
