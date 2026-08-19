package com.ncjis.service;

import com.ncjis.dto.PageResponse;
import com.ncjis.dto.common.CommonDtos.AuditLogDTO;
import com.ncjis.entity.AuditLog;
import com.ncjis.entity.User;
import com.ncjis.mapper.CommonMapper;
import com.ncjis.repository.AuditLogRepository;
import com.ncjis.repository.UserRepository;
import com.ncjis.repository.spec.AuditLogSpecifications;
import com.ncjis.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.util.UUID;

/**
 * Writes the append-only audit trail and serves it back to administrators.
 *
 * <p>Recording runs in {@link Propagation#REQUIRES_NEW} so that the trail survives a
 * rollback of the business transaction: knowing that an action was attempted and
 * failed is exactly the kind of thing an audit trail exists for. For the same
 * reason a failure to write the trail is logged but never propagated — audit
 * bookkeeping must not be able to fail a legitimate request.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final CommonMapper commonMapper;

    /**
     * Annotated in its own right: delegating to the overload below is a self-call,
     * which never passes through the transactional proxy.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String action, String entityType, UUID entityId, String description) {
        record(action, entityType, entityId, description, null, null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String action,
                       String entityType,
                       UUID entityId,
                       String description,
                       String oldValue,
                       String newValue) {
        try {
            User actor = CurrentUser.findId()
                    .flatMap(userRepository::findById)
                    .orElse(null);

            auditLogRepository.save(AuditLog.builder()
                    .user(actor)
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .description(truncate(description, 500))
                    .oldValue(oldValue)
                    .newValue(newValue)
                    .ipAddress(currentIpAddress())
                    .build());
        } catch (RuntimeException ex) {
            log.error("Could not write audit entry {} on {} {}", action, entityType, entityId, ex);
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogDTO> search(UUID userId,
                                            String action,
                                            String entityType,
                                            Instant from,
                                            Instant to,
                                            Pageable pageable) {
        return PageResponse.of(
                auditLogRepository.findAll(
                        AuditLogSpecifications.search(userId, action, entityType, from, to), pageable),
                commonMapper::toDto);
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogDTO> findForEntity(String entityType, UUID entityId, Pageable pageable) {
        return PageResponse.of(
                auditLogRepository.findByEntityTypeAndEntityId(entityType, entityId, pageable),
                commonMapper::toDto);
    }

    private String currentIpAddress() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            // Behind a reverse proxy the real client address is in X-Forwarded-For.
            String forwarded = attributes.getRequest().getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return truncate(forwarded.split(",")[0].trim(), 60);
            }
            return truncate(attributes.getRequest().getRemoteAddr(), 60);
        }
        return null;
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
