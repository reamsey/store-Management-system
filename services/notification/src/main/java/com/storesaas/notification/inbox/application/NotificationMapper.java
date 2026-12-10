package com.storesaas.notification.inbox.application;

import com.storesaas.notification.inbox.api.NotificationDtos.NotificationDto;
import com.storesaas.notification.inbox.domain.Notification;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface NotificationMapper {

    NotificationDto toDto(Notification entity);
}
