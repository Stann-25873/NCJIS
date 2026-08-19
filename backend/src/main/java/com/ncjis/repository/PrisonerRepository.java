package com.ncjis.repository;

import com.ncjis.entity.Prisoner;
import com.ncjis.entity.enums.PrisonerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PrisonerRepository extends JpaRepository<Prisoner, UUID>, JpaSpecificationExecutor<Prisoner> {

    Page<Prisoner> findByStatus(PrisonerStatus status, Pageable pageable);

    Page<Prisoner> findByFacilityIgnoreCase(String facility, Pageable pageable);

    long countByStatus(PrisonerStatus status);

    boolean existsByJudicialCaseId(UUID caseId);

    @Query("SELECT p.facility, COUNT(p) FROM Prisoner p WHERE p.status = :status GROUP BY p.facility")
    List<Object[]> countByFacilityForStatus(@Param("status") PrisonerStatus status);

    @Query("SELECT p.status, COUNT(p) FROM Prisoner p GROUP BY p.status")
    List<Object[]> countGroupedByStatus();
}
