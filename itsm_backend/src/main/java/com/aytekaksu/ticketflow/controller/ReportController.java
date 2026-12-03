package com.aytekaksu.ticketflow.controller;

import com.aytekaksu.ticketflow.dto.response.ApiResponse;
import com.aytekaksu.ticketflow.dto.response.ReportSummaryResponse;
import com.aytekaksu.ticketflow.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {
    private final ReportService reportService;

    @PreAuthorize("hasAnyRole('ITSM_MANAGER','ITSM_ADMIN')")
    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<ReportSummaryResponse>> getSummary(){
        return ResponseEntity.ok(ApiResponse.success(reportService.getSummary(), "Rapor özeti hazırlandı."));
    }
}
