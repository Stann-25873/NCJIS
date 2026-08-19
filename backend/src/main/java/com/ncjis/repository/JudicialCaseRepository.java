package com.ncjis.repository;

import com.ncjis.entity.JudicialCase;
import com.ncjis.entity.enums.CaseStatus;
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
public interface JudicialCaseRepository extends JpaRepository<JudicialCase, UUID> {

    Optional<JudicialCase> findByInvestigationId(UUID investigationId);

    boolean existsByInvestigationId(UUID investigationId);

    Page<JudicialCase> findByStatus(CaseStatus status, Pageable pageable);

    long countByStatus(CaseStatus status);

    /**
     * Cases a given magistrate is attached to, as judge or as prosecutor. This is
     * the query that keeps a judge from browsing the whole docket.
     */
    @Query("""
            SELECT c FROM JudicialCase c
            WHERE c.judge.id = :userId OR c.prosecutor.id = :userId
            """)
    Page<JudicialCase> findAllAssignedTo(@Param("userId") UUID userId, Pageable pageable);

    @Query("""
            SELECT COUNT(c) FROM JudicialCase c
            WHERE c.judge.id = :userId OR c.prosecutor.id = :userId
            """)
    long countAssignedTo(@Param("userId") UUID userId);

    @Query("SELECT c.status, COUNT(c) FROM JudicialCase c GROUP BY c.status")
    List<Object[]> countGroupedByStatus();

    /**
     * Investigation id paired with the id of the case it became, for a whole page of
     * investigations at once, so that listing them costs one query rather than one
     * per row.
     */
    @Query("SELECT c.investigation.id, c.id FROM JudicialCase c WHERE c.investigation.id IN :investigationIds")
    List<Object[]> findCaseIdsByInvestigationIds(
            @Param("investigationIds") java.util.Collection<UUID> investigationIds);
}
