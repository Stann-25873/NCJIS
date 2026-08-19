package com.ncjis.entity;

import com.ncjis.entity.enums.CaseStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Named {@code JudicialCase} rather than {@code Case} because {@code case} is a
 * Java keyword and reads badly in queries.
 */
@Entity
@Table(name = "judicial_cases")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JudicialCase extends BaseEntity {

    @Column(name = "reference", nullable = false, length = 24, unique = true)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "investigation_id", nullable = false, unique = true)
    private Investigation investigation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prosecutor_id")
    private User prosecutor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "judge_id")
    private User judge;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "summary", columnDefinition = "text")
    private String summary;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "case_status")
    @Builder.Default
    private CaseStatus status = CaseStatus.FILED;

    @Column(name = "filed_at", nullable = false)
    @Builder.Default
    private Instant filedAt = Instant.now();

    @Column(name = "closed_at")
    private Instant closedAt;

    @OneToMany(mappedBy = "judicialCase", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<CourtDecision> decisions = new ArrayList<>();

    @OneToMany(mappedBy = "judicialCase", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<CourtHearing> hearings = new ArrayList<>();
}
