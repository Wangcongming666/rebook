package com.rednote.controller;

import com.rednote.application.analytics.AnalyticsAppService;
import com.rednote.application.analytics.AnalyticsAppService.CreatorDashboardVO;
import com.rednote.application.analytics.AnalyticsAppService.PlatformDashboardVO;
import com.rednote.common.Result;
import com.rednote.common.SecurityContextHolderUtil;
import com.rednote.common.SecurityContextHolderUtil.AuthPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsAppService analyticsAppService;

    @GetMapping("/creator")
    public Result<CreatorDashboardVO> creatorDashboard(@RequestParam(required = false) Long creatorId,
                                                       @RequestParam(defaultValue = "7") int days) {
        AuthPrincipal p = SecurityContextHolderUtil.requireCurrent();
        Long target = creatorId != null ? creatorId : p.userId();
        return Result.ok(analyticsAppService.getCreatorDashboard(target, p.userId(), "SUPER_ADMIN".equals(p.role()), days));
    }

    @GetMapping("/platform")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result<PlatformDashboardVO> platformDashboard(@RequestParam(defaultValue = "7") int days) {
        return Result.ok(analyticsAppService.getPlatformDashboard(days));
    }

    @PostMapping("/recompute")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result<Void> recompute() {
        analyticsAppService.triggerRecompute();
        return Result.ok();
    }
}
