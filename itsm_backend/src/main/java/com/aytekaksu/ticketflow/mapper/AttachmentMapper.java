package com.aytekaksu.ticketflow.mapper;

import com.aytekaksu.ticketflow.dto.response.AttachmentResponse;
import com.aytekaksu.ticketflow.entity.Attachment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface AttachmentMapper {
    @Mapping(target = "ticketUuid", source = "ticket.uuid")
    AttachmentResponse toResponse(Attachment attachment);
}
