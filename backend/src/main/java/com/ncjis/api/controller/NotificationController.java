package com.ncjis.api.controller;

import com.ncjis.dto.PageResponse;
import com.ncjis.dto.auth.AuthDtos.MessageResponse;
import com.ncjis.dto.common.CommonDtos.NotificationDTO;
import com.ncjis.security.UserPrincipal;
import com.ncjis.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

/**
 * A user's own inbox. There is no cross-user access here by design: even an
 * administrator reads only their own notifications.
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "List the caller's notifications")
    public ResponseEntity<PageResponse<NotificationDTO>> list(
            @RequestParam(required = false) Boolean unreadOnly,
            @AuthenticationPrincipal UserPrincipal caller,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(notificationService.findForUser(caller.getId(), unreadOnly, pageable));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Number of unread notifications, for the header badge")
    public ResponseEntity<Map<String, Long>> unreadCount(@AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(Map.of("unread", notificationService.countUnread(caller.getId())));
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "Mark one notification as read")
    public ResponseEntity<NotificationDTO> markRead(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(notificationService.markRead(id, caller));
    }

    @PutMapping("/read-all")
    @Operation(summary = "Mark every notification as read")
    public ResponseEntity<MessageResponse> markAllRead(@AuthenticationPrincipal UserPrincipal caller) {
        int updated = notificationService.markAllRead(caller.getId());
        return ResponseEntity.ok(new MessageResponse(updated + " notification(s) marked as read"));
    }
}
