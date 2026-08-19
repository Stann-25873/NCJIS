package com.ncjis.repository;

import com.ncjis.entity.Investigation;
import com.ncjis.entity.enums.InvestigationStatus;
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
public interface InvestigationRepository extends JpaRepository<Investigation, UUID> {

    Optional<Investigation> findByReportId(UUID reportId);

    boolean existsByReportId(UUID reportId);

    Page<Investigation> findByStatus(InvestigationStatus status, Pageable pageable);

    Page<Investigation> findByLeadInvestigatorId(UUID leadInvestigatorId, Pageable pageable);

    long countByStatus(InvestigationStatus status);

    /** Every investigation the given officer leads or merely participates in. */
    @Query("""
            SELECT DISTINCT i FROM Investigation i
            LEFT JOIN i.participants p
            WHERE i.leadInvestigator.id = :userId OR p.user.id = :userId
            """)
    Page<Investigation> findAllInvolving(@Param("userId") UUID userId, Pageable pageable);

    @Query("""
            SELECT COUNT(DISTINCT i) FROM Investigation i
            LEFT JOIN i.participants p
            WHERE i.leadInvestigator.id = :userId OR p.user.id = :userId
            """)
    long countInvolving(@Param("userId") UUID userId);

    @Query("SELECT i.status, COUNT(i) FROM Investigation i GROUP BY i.status")
    List<Object[]> countGroupedByStatus();

    /**
     * Report id paired with the id of the investigation opened on it, for a whole
     * page of reports at once. Without this, rendering a page of reports would fire
     * one lookup per row.
     */
    @Query("SELECT i.report.id, i.id FROM Investigation i WHERE i.report.id IN :reportIds")
    List<Object[]> findInvestigationIdsByReportIds(@Param("reportIds") java.util.Collection<UUID> reportIds);
}
