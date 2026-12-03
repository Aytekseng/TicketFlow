package com.aytekaksu.ticketflow.mapper;

import com.aytekaksu.ticketflow.dto.request.CommentRequest;
import com.aytekaksu.ticketflow.dto.response.CommentResponse;
import com.aytekaksu.ticketflow.entity.Comment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface CommentMapper {
    @Mapping(target = "fullName", source = "user.fullName")
    @Mapping(target = "role", source = "user.role")
    @Mapping(target = "userId", source = "user.id")
    CommentResponse toResponse(Comment comment);
}
