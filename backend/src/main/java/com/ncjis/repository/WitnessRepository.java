package com.ncjis.repository;

import com.ncjis.entity.Witness;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface WitnessRepository extends JpaRepository<Witness, UUID> {

    List<Witness> findByInvestigationIdOrderByCreatedAtAsc(UUID investigationId);
}
