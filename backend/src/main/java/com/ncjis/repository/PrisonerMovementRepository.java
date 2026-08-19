package com.ncjis.repository;

import com.ncjis.entity.PrisonerMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PrisonerMovementRepository extends JpaRepository<PrisonerMovement, UUID> {

    List<PrisonerMovement> findByPrisonerIdOrderByOccurredAtDesc(UUID prisonerId);
}
