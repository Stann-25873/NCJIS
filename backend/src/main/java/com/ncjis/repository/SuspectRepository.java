package com.ncjis.repository;

import com.ncjis.entity.Suspect;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SuspectRepository extends JpaRepository<Suspect, UUID> {

    List<Suspect> findByInvestigationIdOrderByCreatedAtAsc(UUID investigationId);

    long countByInCustodyTrue();
}
