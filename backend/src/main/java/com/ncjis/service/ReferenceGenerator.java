package com.ncjis.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Year;

/**
 * Builds the public reference numbers ({@code RPT-2026-001000}, {@code CAS-2026-001004}, ...)
 * from the sequences created in migration V008.
 */
@Service
@RequiredArgsConstructor
public class ReferenceGenerator {

    @PersistenceContext
    private EntityManager entityManager;

    public String nextReportReference() {
        return build("RPT", "report_reference_seq");
    }

    public String nextInvestigationReference() {
        return build("INV", "investigation_reference_seq");
    }

    public String nextCaseReference() {
        return build("CAS", "case_reference_seq");
    }

    public String nextPrisonerReference() {
        return build("PRS", "prisoner_reference_seq");
    }

    private String build(String prefix, String sequenceName) {
        Number value = (Number) entityManager
                .createNativeQuery("SELECT nextval('" + sequenceName + "')")
                .getSingleResult();
        return "%s-%d-%06d".formatted(prefix, Year.now().getValue(), value.longValue());
    }
}
