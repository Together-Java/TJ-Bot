package dev.midnightcoder.dashboard.insights.internal;

import dev.midnightcoder.dashboard.insights.IInsightsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-12-03
 */
@Controller
@RequestMapping("/acp/database")
class InsightsController {
    private final IInsightsService insightsService;

    InsightsController(IInsightsService insightsService) {
        this.insightsService = insightsService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public String database(Model model) {
        model.addAttribute("overview", insightsService.getDatabaseOverview());
        return "insights/database";
    }

    @GetMapping("/{tableName}")
    @PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
    public String table(@PathVariable String tableName, Model model) {
        model.addAttribute("table", insightsService.getTableDetail(tableName));
        return "insights/table-detail";
    }
}
