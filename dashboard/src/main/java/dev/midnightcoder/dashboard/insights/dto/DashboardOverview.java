package dev.midnightcoder.dashboard.insights.dto;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-12-03
 */
public record DashboardOverview(
    long totalTags,
    long bookmarks,
    long questionsAsked,
    long metricEvents,
    long pendingReminders
) {}
