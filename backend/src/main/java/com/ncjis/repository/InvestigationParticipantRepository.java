package com.ncjis.repository;

import com.ncjis.entity.InvestigationParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InvestigationParticipantRepository extends JpaRepository<InvestigationParticipant, UUID> {

    List<InvestigationParticipant> findByInvestigationIdOrderByAssignedAtAsc(UUID investigationId);

    Optional<InvestigationParticipant> findByInvestigationIdAndUserId(UUID investigationId, UUID userId);

    boolean existsByInvestigationIdAndUserId(UUID investigationId, UUID userId);
}
