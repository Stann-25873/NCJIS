package com.ncjis.entity;

import com.ncjis.entity.enums.SentenceType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "court_decisions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourtDecision extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false)
    private JudicialCase judicialCase;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "judge_id")
    private User judge;

    @Column(name = "decision_date", nullable = false)
    @Builder.Default
    private Instant decisionDate = Instant.now();

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "sentence_type", nullable = false, columnDefinition = "sentence_type")
    private SentenceType sentenceType;

    @Column(name = "sentence_length_months")
    private Integer sentenceLengthMonths;

    @Column(name = "fine_amount", precision = 14, scale = 2)
    private BigDecimal fineAmount;

    @Column(name = "notes", columnDefinition = "text")
    private String notes;

    /** True when the decision puts the convicted person behind bars. */
    public boolean isCustodial() {
        return sentenceType == SentenceType.IMPRISONMENT || sentenceType == SentenceType.LIFE_IMPRISONMENT;
    }
}
