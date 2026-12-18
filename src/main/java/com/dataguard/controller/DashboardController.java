package com.dataguard.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.dataguard.dto.common.DashboardResponse;
import com.dataguard.service.DashboardService;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/statistics")
    public ResponseEntity<DashboardResponse> getDashboardStatistics(
            @AuthenticationPrincipal UserDetails userDetails) {

        DashboardResponse response = dashboardService
                .getDashboardStatistics(userDetails.getUsername());

        return ResponseEntity.ok(response);
    }
}