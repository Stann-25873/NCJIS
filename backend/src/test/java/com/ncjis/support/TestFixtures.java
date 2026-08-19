package com.ncjis.support;

import com.ncjis.entity.Evidence;
import com.ncjis.entity.Investigation;
import com.ncjis.entity.Report;
import com.ncjis.entity.Role;
import com.ncjis.entity.User;
import com.ncjis.entity.enums.EvidenceType;
import com.ncjis.entity.enums.InvestigationStatus;
import com.ncjis.entity.enums.ReportCategory;
import com.ncjis.entity.enums.ReportStatus;
import com.ncjis.entity.enums.RoleCode;
import com.ncjis.repository.EvidenceRepository;
import com.ncjis.repository.InvestigationRepository;
import com.ncjis.repository.ReportRepository;
import com.ncjis.repository.RoleRepository;
import com.ncjis.repository.UserRepository;
import com.ncjis.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Builds the minimum set of rows a test needs.
 *
 * <p>Emails are made unique by a counter so that tests can create several users of
 * the same role without colliding on the {@code uk_users_email} constraint.
 */
@Component
@RequiredArgsConstructor
public class TestFixtures {

    public static final String DEFAULT_PASSWORD = "Passw0rd!2026";

    private static final AtomicInteger COUNTER = new AtomicInteger();

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final ReportRepository reportRepository;
    private final InvestigationRepository investigationRepository;
    private final EvidenceRepository evidenceRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public User user(RoleCode... roles) {
        int index = COUNTER.incrementAndGet();
        Set<Role> resolved = new LinkedHashSet<>();
        for (RoleCode code : roles) {
            resolved.add(roleRepository.findByCode(code).orElseThrow());
        }

        return userRepository.save(User.builder()
                .email("user" + index + "@test.ncjis")
                .passwordHash(passwordEncoder.encode(DEFAULT_PASSWORD))
                .firstName("Test")
                .lastName("User" + index)
                .enabled(true)
                .roles(resolved)
                .build());
    }

    @Transactional
    public Report report(User citizen, ReportStatus status) {
        int index = COUNTER.incrementAndGet();
        return reportRepository.save(Report.builder()
                .reference("RPT-TEST-" + String.format("%06d", index))
                .citizen(citizen)
                .category(ReportCategory.THEFT)
                .title("Test report " + index)
                .description("A description long enough to be meaningful.")
                .location("Test location")
                .dateIncident(Instant.now().minus(2, ChronoUnit.DAYS))
                .status(status)
                .build());
    }

    @Transactional
    public Investigation investigation(Report report, User openedBy, User lead, InvestigationStatus status) {
        int index = COUNTER.incrementAndGet();
        return investigationRepository.save(Investigation.builder()
                .reference("INV-TEST-" + String.format("%06d", index))
                .report(report)
                .openedBy(openedBy)
                .leadInvestigator(lead)
                .title("Test investigation " + index)
                .summary("Summary")
                .status(status)
                .openedAt(Instant.now())
                .build());
    }

    @Transactional
    public Evidence evidence(Investigation investigation, User collectedBy) {
        return evidenceRepository.save(Evidence.builder()
                .investigation(investigation)
                .collectedBy(collectedBy)
                .label("Exhibit " + COUNTER.incrementAndGet())
                .description("Collected during the search")
                .type(EvidenceType.PHYSICAL)
                .collectedAt(Instant.now())
                .build());
    }

    public UserPrincipal principal(User user) {
        return UserPrincipal.from(user);
    }
}
