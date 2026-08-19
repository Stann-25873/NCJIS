package com.ncjis.repository;

import com.ncjis.entity.CourtDecision;
import com.ncjis.entity.enums.SentenceType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CourtDecisionRepository extends JpaRepository<CourtDecision, UUID> {

    List<CourtDecision> findByJudicialCaseIdOrderByDecisionDateAsc(UUID caseId);

    long countBySentenceType(SentenceType sentenceType);
}
