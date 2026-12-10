package com.storesaas.notification.delivery.infrastructure;

import com.storesaas.notification.delivery.domain.NotificationChannel;
import com.storesaas.notification.inbox.api.NotificationDtos.NotificationDto;
import org.springframework.stereotype.Component;

@Component
public class InAppNotificationChannel implements NotificationChannel {

    private final NotificationSseHub sseHub;

    public InAppNotificationChannel(NotificationSseHub sseHub) {
        this.sseHub = sseHub;
    }

    @Override
    public String channelName() {
        return "IN_APP";
    }

    @Override
    public void dispatch(String businessId, NotificationDto notification) {
        sseHub.publish(businessId, notification);
    }
}
