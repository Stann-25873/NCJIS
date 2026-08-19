package com.ncjis.repository;

import com.ncjis.entity.Victim;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface VictimRepository extends JpaRepository<Victim, UUID> {

    List<Victim> findByInvestigationIdOrderByCreatedAtAsc(UUID investigationId);
}
