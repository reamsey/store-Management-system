package com.storesaas.notification.inbox.api;

import com.storesaas.notification.inbox.api.NotificationDtos.MarkAllReadResponse;
import com.storesaas.notification.inbox.api.NotificationDtos.NotificationDto;
import com.storesaas.notification.inbox.api.NotificationDtos.UnreadCountDto;
import com.storesaas.notification.inbox.application.NotificationService;
import com.storesaas.platform.web.ApiResponse;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;

@RestController
@RequestMapping("/v1/notifications")
@Tag(name = "Notifications", description = "Multi-tenant notification inbox, read tracking, and real-time SSE stream")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @Operation(summary = "List tenant notifications")
    public ApiResponse<PageResponse<NotificationDto>> list(
            @RequestParam(name = "unreadOnly", defaultValue = "false") boolean unreadOnly,
            @RequestParam(name = "page", required = false) Integer page,
            @RequestParam(name = "size", required = false) Integer size,
            @RequestParam(name = "sortBy", required = false) String sortBy,
            @RequestParam(name = "direction", required = false) PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(notificationService.list(
                unreadOnly,
                PageRequestParams.of(page, size, sortBy, direction)));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Get unread notification count for current tenant")
    public ApiResponse<UnreadCountDto> unreadCount() {
        return ApiResponse.ok(notificationService.getUnreadCount());
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public ApiResponse<NotificationDto> markRead(@PathVariable UUID id) {
        return ApiResponse.ok(notificationService.markRead(id));
    }

    @PostMapping("/read-all")
    @Operation(summary = "Mark all unread notifications as read")
    public ApiResponse<MarkAllReadResponse> markAllRead() {
        return ApiResponse.ok(new MarkAllReadResponse(notificationService.markAllRead()));
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Subscribe to live tenant notifications via Server-Sent Events")
    public SseEmitter stream() {
        return notificationService.subscribeStream();
    }
}
