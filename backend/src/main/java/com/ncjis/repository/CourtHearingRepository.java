package com.ncjis.repository;

import com.ncjis.entity.CourtHearing;
import com.ncjis.entity.enums.HearingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface CourtHearingRepository extends JpaRepository<CourtHearing, UUID> {

    List<CourtHearing> findByJudicialCaseIdOrderByScheduledAtAsc(UUID caseId);

    long countByStatusAndScheduledAtAfter(HearingStatus status, Instant from);
}
