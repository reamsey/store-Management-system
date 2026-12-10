package com.storesaas.notification.inbox.application;

import com.storesaas.notification.common.application.PaginationSupport;
import com.storesaas.notification.common.domain.NotificationErrorCode;
import com.storesaas.notification.delivery.domain.NotificationChannel;
import com.storesaas.notification.delivery.infrastructure.NotificationSseHub;
import com.storesaas.notification.inbox.api.NotificationDtos.NotificationDto;
import com.storesaas.notification.inbox.api.NotificationDtos.UnreadCountDto;
import com.storesaas.notification.inbox.domain.Notification;
import com.storesaas.notification.inbox.domain.NotificationRepository;
import com.storesaas.notification.inbox.domain.NotificationSeverity;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {

    private final NotificationRepository repository;
    private final NotificationMapper mapper;
    private final List<NotificationChannel> channels;
    private final NotificationSseHub sseHub;

    public NotificationService(
            NotificationRepository repository,
            NotificationMapper mapper,
            List<NotificationChannel> channels,
            NotificationSseHub sseHub) {
        this.repository = repository;
        this.mapper = mapper;
        this.channels = channels;
        this.sseHub = sseHub;
    }

    @Transactional
    public NotificationDto recordAndDispatch(
            String eventType,
            String recipientRole,
            String targetUserId,
            String title,
            String message,
            NotificationSeverity severity,
            String referenceType,
            UUID referenceId) {
        String businessId = TenantContext.requireBusinessId();
        Notification notification = new Notification();
        notification.setBusinessId(businessId);
        notification.setEventType(eventType);
        notification.setRecipientRole(recipientRole);
        notification.setTargetUserId(targetUserId);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setSeverity(severity != null ? severity : NotificationSeverity.INFO);
        notification.setReferenceType(referenceType);
        notification.setReferenceId(referenceId);

        NotificationDto dto = mapper.toDto(repository.save(notification));
        for (NotificationChannel channel : channels) {
            channel.dispatch(businessId, dto);
        }
        return dto;
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationDto> list(boolean unreadOnly, PageRequestParams params) {
        var page = repository.findFiltered(unreadOnly, PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, mapper::toDto);
    }

    @Transactional(readOnly = true)
    public UnreadCountDto getUnreadCount() {
        return new UnreadCountDto(repository.countUnread());
    }

    @Transactional
    public NotificationDto markRead(UUID id) {
        String businessId = TenantContext.requireBusinessId();
        Notification notification = repository.findScopedById(id)
                .filter(n -> businessId.equals(n.getBusinessId()))
                .orElseThrow(() -> new BusinessException(
                        NotificationErrorCode.NOTIFICATION_NOT_FOUND,
                        "Notification not found: " + id));
        notification.markRead();
        return mapper.toDto(repository.save(notification));
    }

    @Transactional
    public int markAllRead() {
        return repository.markAllRead(TenantContext.requireBusinessId(), Instant.now());
    }

    public SseEmitter subscribeStream() {
        return sseHub.subscribe(TenantContext.requireBusinessId());
    }
}
