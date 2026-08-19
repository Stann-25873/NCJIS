package com.ncjis.mapper;

import com.ncjis.dto.common.CommonDtos.AuditLogDTO;
import com.ncjis.dto.common.CommonDtos.NotificationDTO;
import com.ncjis.entity.AuditLog;
import com.ncjis.entity.Notification;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", imports = MapperSupport.class)
public interface CommonMapper {

    @Mapping(target = "userId", source = "user.id")
    NotificationDTO toDto(Notification notification);

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "userEmail", expression = "java(MapperSupport.emailOf(auditLog.getUser()))")
    AuditLogDTO toDto(AuditLog auditLog);
}
