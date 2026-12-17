package com.ecommerce.notification.application;

import com.ecommerce.notification.domain.entity.NotificationLog;
import com.ecommerce.notification.web.dto.NotificationDtos.NotificationLogResponse;
import org.mapstruct.Mapper;

@Mapper
public interface NotificationMapper {

    NotificationLogResponse toResponse(NotificationLog entity);
}