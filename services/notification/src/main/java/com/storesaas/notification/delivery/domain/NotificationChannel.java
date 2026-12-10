package com.storesaas.notification.delivery.domain;

import com.storesaas.notification.inbox.api.NotificationDtos.NotificationDto;

public interface NotificationChannel {

    String channelName();

    void dispatch(String businessId, NotificationDto notification);
}
