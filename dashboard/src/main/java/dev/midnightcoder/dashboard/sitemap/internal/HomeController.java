package dev.midnightcoder.dashboard.sitemap.internal;

import dev.midnightcoder.dashboard.identity.IIdentityService;
import dev.midnightcoder.dashboard.insights.IInsightsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * @author Glabay | The Midnight Coder
 * @project Midnight-Roast
 * @social Discord: Glabay
 * @website <a href="https://midnightcoder.dev">Midnight Coder</a>
 * @since 2026-11-19
 */
@Controller
@RequestMapping("/acp")
public class HomeController {
    private final IIdentityService identityService;
    private final IInsightsService insightsService;

    public HomeController(IIdentityService identityService, IInsightsService insightsService) {
        this.identityService = identityService;
        this.insightsService = insightsService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public String home(Authentication authentication, Model model) {
        if (authentication != null) {
            var user = identityService.getByNicknameOrEmail(authentication.getName(),
                    (String) authentication.getPrincipal());
            model.addAttribute("username", user.getFirst().getDiscordId());

        }
        model.addAttribute("overview", insightsService.getDashboardOverview());
        return "home/index";
    }
}
