package com.ncjis.entity;

import com.ncjis.entity.enums.HearingStatus;
import com.ncjis.entity.enums.HearingType;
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

import java.time.Instant;

/** A court session ("audience") attached to a judicial case. */
@Entity
@Table(name = "court_hearings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourtHearing extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false)
    private JudicialCase judicialCase;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "judge_id")
    private User judge;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "type", nullable = false, columnDefinition = "hearing_type")
    @Builder.Default
    private HearingType type = HearingType.TRIAL;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "hearing_status")
    @Builder.Default
    private HearingStatus status = HearingStatus.SCHEDULED;

    @Column(name = "scheduled_at", nullable = false)
    private Instant scheduledAt;

    @Column(name = "courtroom", length = 80)
    private String courtroom;

    @Column(name = "minutes", columnDefinition = "text")
    private String minutes;
}
