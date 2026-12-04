package com.staffforge.analytics;

import com.staffforge.analytics.dto.AnalyticsSummaryDto;
import com.staffforge.analytics.dto.BenchCountDto;
import com.staffforge.analytics.dto.DemandedSkillDto;
import com.staffforge.analytics.dto.UtilizationRateDto;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/utilization")
    public ResponseEntity<UtilizationRateDto> getUtilizationRate() {
        return ResponseEntity.ok(analyticsService.getUtilizationRate());
    }

    @GetMapping("/bench")
    public ResponseEntity<BenchCountDto> getBenchCount() {
        return ResponseEntity.ok(analyticsService.getBenchCount());
    }

    @GetMapping("/top-skills")
    public ResponseEntity<List<DemandedSkillDto>> getTopDemandedSkills() {
        return ResponseEntity.ok(analyticsService.getTopDemandedSkills());
    }

    @GetMapping("/summary")
    public ResponseEntity<AnalyticsSummaryDto> getSummary() {
        return ResponseEntity.ok(analyticsService.getSummary());
    }
}
