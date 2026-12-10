package com.storesaas.notification.delivery.infrastructure;

import com.storesaas.notification.delivery.domain.NotificationChannel;
import com.storesaas.notification.inbox.api.NotificationDtos.NotificationDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoggingEmailNotificationChannel implements NotificationChannel {

    private static final Logger log = LoggerFactory.getLogger(LoggingEmailNotificationChannel.class);

    @Override
    public String channelName() {
        return "EMAIL";
    }

    @Override
    public void dispatch(String businessId, NotificationDto notification) {
        log.info(
                "Simulated email dispatch [businessId={}, role={}, severity={}, eventType={}] title='{}'",
                businessId,
                notification.recipientRole(),
                notification.severity(),
                notification.eventType(),
                notification.title());
    }
}
