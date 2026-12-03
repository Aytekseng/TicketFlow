package com.aytekaksu.ticketflow.service;

import com.aytekaksu.ticketflow.dto.response.ReportSummaryResponse;

public interface ReportService {
    /** Ticket, SLA and agent workload figures over all tickets. */
    ReportSummaryResponse getSummary();
}
