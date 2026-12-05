package dev.midnightcoder.dashboard.insights.internal;

import dev.midnightcoder.dashboard.insights.IInsightsService;
import dev.midnightcoder.dashboard.insights.dto.TagEntry;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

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
    @PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
    public String database(@RequestParam(defaultValue = "false") boolean saved, Model model) {
        var overview = insightsService.getDatabaseOverview();
        var selectedTable = overview.tables().stream()
                .filter(table -> table.name().equals("tags"))
                .findFirst()
                .orElseGet(() -> overview.tables().stream().findFirst().orElse(null));
        model.addAttribute("overview", overview);
        model.addAttribute("selectedTable", selectedTable);
        model.addAttribute("table", selectedTable == null ? null
                : insightsService.getTableDetail(selectedTable.name()));
        model.addAttribute("saved", saved);
        return "insights/database";
    }

    @GetMapping("/{tableName}")
    @PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
    public String table(@PathVariable String tableName,
            @RequestParam(defaultValue = "false") boolean saved, Model model) {
        var overview = insightsService.getDatabaseOverview();
        model.addAttribute("overview", overview);
        model.addAttribute("selectedTable", overview.tables().stream()
                .filter(table -> table.name().equals(tableName))
                .findFirst()
                .orElse(null));
        model.addAttribute("table", insightsService.getTableDetail(tableName));
        model.addAttribute("saved", saved);
        return "insights/database";
    }

    @GetMapping("/tags/new")
    @PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
    public String newTag(Model model) {
        model.addAttribute("tag", new TagEntry("", ""));
        model.addAttribute("editing", false);
        return "insights/tag-form";
    }

    @PostMapping("/tags/new")
    @PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
    public String createTag(@RequestParam String id, @RequestParam String content, Model model) {
        var tag = new TagEntry(id, content);
        if (id.isBlank()) {
            model.addAttribute("tag", tag);
            model.addAttribute("editing", false);
            model.addAttribute("error", "Tag ID cannot be blank.");
            return "insights/tag-form";
        }
        if (!insightsService.createTag(id, content)) {
            model.addAttribute("tag", tag);
            model.addAttribute("editing", false);
            model.addAttribute("error", "A tag with this ID already exists.");
            return "insights/tag-form";
        }
        return "redirect:/acp/database/tags?saved=true";
    }

    @GetMapping("/tags/edit")
    @PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
    public String editTag(@RequestParam String id, Model model) {
        model.addAttribute("tag", insightsService.getTag(id));
        model.addAttribute("editing", true);
        model.addAttribute("originalId", id);
        return "insights/tag-form";
    }

    @PostMapping("/tags/edit")
    @PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
    public String updateTag(@RequestParam String id, @RequestParam String updatedId,
            @RequestParam String content, Model model) {
        var tag = new TagEntry(updatedId, content);
        if (updatedId.isBlank()) {
            model.addAttribute("tag", tag);
            model.addAttribute("editing", true);
            model.addAttribute("originalId", id);
            model.addAttribute("error", "Tag ID cannot be blank.");
            return "insights/tag-form";
        }
        if (!insightsService.updateTag(id, updatedId, content)) {
            model.addAttribute("tag", tag);
            model.addAttribute("editing", true);
            model.addAttribute("originalId", id);
            model.addAttribute("error", "A tag with this ID already exists.");
            return "insights/tag-form";
        }
        return "redirect:/acp/database/tags?saved=true";
    }
}
