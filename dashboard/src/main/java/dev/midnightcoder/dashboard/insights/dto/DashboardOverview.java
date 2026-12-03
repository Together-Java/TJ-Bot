package dev.midnightcoder.dashboard.insights.dto;

/**
 * A quick heads up overview of the bot's data, meant to be shown to normal users on the dashboard's
 * home page.
 *
 * @param totalTags the total amount of tags currently registered in the bot's database
 * @param questionsAsked the total amount of help/question threads ever created
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-12-03
 */
public record DashboardOverview(long totalTags, long questionsAsked) {
}
