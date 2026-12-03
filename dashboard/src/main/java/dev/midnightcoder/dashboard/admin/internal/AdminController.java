package dev.midnightcoder.dashboard.admin.internal;

import dev.midnightcoder.dashboard.identity.IIdentityService;
import dev.midnightcoder.dashboard.insights.IInsightsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Staff-only landing page, offering a general heads up on the platform to moderators and admins.
 *
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-12-03
 */
@Controller
@RequestMapping("/admin")
class AdminController {
    private final IIdentityService identityService;
    private final IInsightsService insightsService;

    AdminController(IIdentityService identityService, IInsightsService insightsService) {
        this.identityService = identityService;
        this.insightsService = insightsService;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
    public String dashboard(Model model) {
        model.addAttribute("overview", insightsService.getDashboardOverview());
        model.addAttribute("totalUsers", identityService.countUsers());
        return "admin/dashboard";
    }
}
