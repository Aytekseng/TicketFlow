package com.aytekaksu.ticketflow.mapper;

import com.aytekaksu.ticketflow.dto.request.WorklogRequest;
import com.aytekaksu.ticketflow.dto.response.WorklogResponse;
import com.aytekaksu.ticketflow.entity.Worklog;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface WorklogMapper {
    @Mapping(source = "agent.fullName", target = "agentName")
    @Mapping(source = "agent.id", target = "agentId")
    WorklogResponse toResponse(Worklog worklog);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "agent", ignore = true)
    @Mapping(target = "ticket", ignore = true)
    Worklog toEntity(WorklogRequest request);

    List<WorklogResponse> toResponseList(List<Worklog> worklogs);
}
