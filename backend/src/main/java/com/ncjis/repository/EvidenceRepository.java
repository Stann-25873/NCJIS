package com.ncjis.repository;

import com.ncjis.entity.Evidence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EvidenceRepository extends JpaRepository<Evidence, UUID> {

    List<Evidence> findByInvestigationIdOrderByCollectedAtAsc(UUID investigationId);

    long countByInvestigationId(UUID investigationId);
}
