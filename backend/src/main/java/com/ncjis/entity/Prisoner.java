package com.ncjis.entity;

import com.ncjis.entity.enums.PrisonerStatus;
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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "prisoners")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Prisoner extends BaseEntity {

    @Column(name = "reference", nullable = false, length = 24, unique = true)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id")
    private JudicialCase judicialCase;

    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "sentence_start", nullable = false)
    private LocalDate sentenceStart;

    @Column(name = "sentence_end")
    private LocalDate sentenceEnd;

    @Column(name = "facility", nullable = false, length = 120)
    private String facility;

    @Column(name = "cell", length = 40)
    private String cell;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "prisoner_status")
    @Builder.Default
    private PrisonerStatus status = PrisonerStatus.INCARCERATED;

    @Column(name = "released_at")
    private Instant releasedAt;

    @Column(name = "notes", columnDefinition = "text")
    private String notes;

    @OneToMany(mappedBy = "prisoner", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PrisonerMovement> movements = new ArrayList<>();
}
