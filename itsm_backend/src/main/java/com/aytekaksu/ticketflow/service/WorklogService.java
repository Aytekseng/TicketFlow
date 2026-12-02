package com.aytekaksu.ticketflow.service;

import com.aytekaksu.ticketflow.dto.request.WorklogRequest;
import com.aytekaksu.ticketflow.dto.response.WorklogResponse;

import java.util.List;

public interface WorklogService {
    List<WorklogResponse> getWorklogsByTicketUuid(String uuid);
    WorklogResponse addWorklogToTicket(String uuid,WorklogRequest request);
}
