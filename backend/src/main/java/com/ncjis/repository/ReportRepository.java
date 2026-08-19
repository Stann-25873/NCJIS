package com.ncjis.repository;

import com.ncjis.entity.Report;
import com.ncjis.entity.enums.ReportCategory;
import com.ncjis.entity.enums.ReportStatus;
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
public interface ReportRepository extends JpaRepository<Report, UUID>, JpaSpecificationExecutor<Report> {

    Page<Report> findByCitizenId(UUID citizenId, Pageable pageable);

    Page<Report> findByStatus(ReportStatus status, Pageable pageable);

    boolean existsByIdAndCitizenId(UUID id, UUID citizenId);

    long countByStatus(ReportStatus status);

    long countByCategory(ReportCategory category);

    @Query("SELECT r.status, COUNT(r) FROM Report r GROUP BY r.status")
    List<Object[]> countGroupedByStatus();

    @Query("SELECT r.category, COUNT(r) FROM Report r GROUP BY r.category")
    List<Object[]> countGroupedByCategory();
}
