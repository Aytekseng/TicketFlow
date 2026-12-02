package com.aytekaksu.ticketflow.mapper;

import com.aytekaksu.ticketflow.dto.request.SyncUserRequest;
import com.aytekaksu.ticketflow.dto.response.UserResponse;
import com.aytekaksu.ticketflow.dto.response.UserSummaryResponse;
import com.aytekaksu.ticketflow.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface UserMapper {
    User toEntity(SyncUserRequest request);
    UserResponse toResponse(User user);
    UserSummaryResponse toSummaryResponse(User user);
}
