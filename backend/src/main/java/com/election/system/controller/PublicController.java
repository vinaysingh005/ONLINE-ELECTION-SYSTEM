package com.election.system.controller;

import com.election.system.dto.AdminDtos.PublicOverviewDto;
import com.election.system.dto.ElectionDtos.ElectionDto;
import com.election.system.service.AdminDashboardService;
import com.election.system.service.ElectionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/public")
public class PublicController {

    private final AdminDashboardService dashboardService;
    private final ElectionService electionService;

    public PublicController(AdminDashboardService dashboardService, ElectionService electionService) {
        this.dashboardService = dashboardService;
        this.electionService = electionService;
    }

    @GetMapping("/overview")
    public ResponseEntity<PublicOverviewDto> getOverview() {
        return ResponseEntity.ok(dashboardService.getPublicOverview());
    }

    @GetMapping("/elections")
    public ResponseEntity<List<ElectionDto>> getPublicElections() {
        return ResponseEntity.ok(electionService.listElections(false));
    }
}
