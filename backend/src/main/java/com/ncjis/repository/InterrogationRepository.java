package com.ncjis.repository;

import com.ncjis.entity.Interrogation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface InterrogationRepository extends JpaRepository<Interrogation, UUID> {

    List<Interrogation> findByInvestigationIdOrderByConductedAtAsc(UUID investigationId);

    List<Interrogation> findBySuspectIdOrderByConductedAtAsc(UUID suspectId);
}
