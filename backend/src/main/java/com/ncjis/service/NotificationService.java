package com.ncjis.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ncjis.config.LocaleConfig;
import com.ncjis.dto.PageResponse;
import com.ncjis.dto.common.CommonDtos.NotificationDTO;
import com.ncjis.entity.Notification;
import com.ncjis.entity.User;
import com.ncjis.entity.enums.NotificationType;
import com.ncjis.exception.ForbiddenException;
import com.ncjis.exception.ResourceNotFoundException;
import com.ncjis.i18n.MessageKeys;
import com.ncjis.i18n.Messages;
import com.ncjis.mapper.CommonMapper;
import com.ncjis.repository.NotificationRepository;
import com.ncjis.repository.UserRepository;
import com.ncjis.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.Objects;
import java.util.UUID;

/**
 * The per-user inbox.
 *
 * <p>A notification is written by one user and read by another, so it is stored as a
 * message key plus its arguments rather than as a finished sentence. The sentence is
 * produced when the recipient reads it, in the language their request asks for —
 * which is the only way a bilingual inbox can be right for both readers.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final CommonMapper commonMapper;
    private final Messages messages;
    private final ObjectMapper objectMapper;

    @Transactional
    public void notifyUser(UUID userId,
                           NotificationType type,
                           String entityType,
                           UUID entityId,
                           String messageKey,
                           Object... args) {
        if (userId == null) {
            return;
        }
        userRepository.findById(userId).ifPresentOrElse(
                user -> persist(user, type, entityType, entityId, messageKey, args),
                () -> log.warn("Skipped a notification for unknown user {}", userId));
    }

    @Transactional
    public void notifyUsers(Collection<UUID> userIds,
                            NotificationType type,
                            String entityType,
                            UUID entityId,
                            String messageKey,
                            Object... args) {
        userIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .forEach(userId -> notifyUser(userId, type, entityType, entityId, messageKey, args));
    }

    private void persist(User user,
                         NotificationType type,
                         String entityType,
                         UUID entityId,
                         String messageKey,
                         Object[] args) {
        // The stored English rendering is a fallback, and is what shows up when
        // someone reads the table directly rather than through the API.
        String english = messages.get(LocaleConfig.ENGLISH, messageKey, args);

        notificationRepository.save(Notification.builder()
                .user(user)
                .type(type)
                .entityType(entityType)
                .entityId(entityId)
                .message(truncate(english))
                .messageKey(messageKey)
                .messageArgs(serialiseArgs(args))
                .read(false)
                .build());
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationDTO> findForUser(UUID userId, Boolean unreadOnly, Pageable pageable) {
        Page<Notification> page = Boolean.TRUE.equals(unreadOnly)
                ? notificationRepository.findByUserIdAndReadOrderByCreatedAtDesc(userId, false, pageable)
                : notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        return PageResponse.of(page, this::toLocalisedDto);
    }

    @Transactional(readOnly = true)
    public long countUnread(UUID userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    /**
     * A notification can only be read by its addressee — not even an administrator
     * gets to clear someone else's inbox.
     */
    @Transactional
    public NotificationDTO markRead(UUID notificationId, UserPrincipal caller) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> ResourceNotFoundException.of("Notification", notificationId));

        if (!notification.getUser().getId().equals(caller.getId())) {
            throw new ForbiddenException(MessageKeys.NOTIFICATION_BELONGS_TO_ANOTHER);
        }

        notification.markRead();
        return toLocalisedDto(notificationRepository.save(notification));
    }

    @Transactional
    public int markAllRead(UUID userId) {
        return notificationRepository.markAllRead(userId, Instant.now());
    }

    /** Renders the stored key in the language of the request that is reading it. */
    private NotificationDTO toLocalisedDto(Notification notification) {
        NotificationDTO dto = commonMapper.toDto(notification);
        String rendered = render(notification);
        return rendered.equals(dto.message())
                ? dto
                : new NotificationDTO(
                        dto.id(), dto.userId(), dto.type(), dto.entityType(), dto.entityId(),
                        rendered, dto.read(), dto.readAt(), dto.createdAt());
    }

    private String render(Notification notification) {
        if (notification.getMessageKey() == null) {
            return notification.getMessage();
        }
        try {
            return messages.get(notification.getMessageKey(), deserialiseArgs(notification.getMessageArgs()));
        } catch (RuntimeException ex) {
            log.warn("Could not render notification {}; falling back to the stored text",
                    notification.getId(), ex);
            return notification.getMessage();
        }
    }

    private String serialiseArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return null;
        }
        String[] asText = Arrays.stream(args)
                .map(arg -> arg == null ? null : arg.toString())
                .toArray(String[]::new);
        try {
            return objectMapper.writeValueAsString(asText);
        } catch (JsonProcessingException ex) {
            log.warn("Could not serialise notification arguments; storing none", ex);
            return null;
        }
    }

    private Object[] deserialiseArgs(String json) {
        if (json == null || json.isBlank()) {
            return new Object[0];
        }
        try {
            return objectMapper.readValue(json, String[].class);
        } catch (JsonProcessingException ex) {
            log.warn("Could not read stored notification arguments: {}", json, ex);
            return new Object[0];
        }
    }

    private String truncate(String value) {
        return value.length() <= 500 ? value : value.substring(0, 500);
    }
}
