package com.ncjis.repository;

import com.ncjis.entity.Role;
import com.ncjis.entity.enums.RoleCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role, Short> {

    Optional<Role> findByCode(RoleCode code);

    List<Role> findAllByCodeIn(List<RoleCode> codes);
}
