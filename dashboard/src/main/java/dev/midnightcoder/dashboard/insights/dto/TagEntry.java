package dev.midnightcoder.dashboard.insights.dto;

/**
 * A tag entry stored in the bot's database.
 *
 * @param id the tag identifier
 * @param content the tag content
 */
public record TagEntry(String id, String content) {
}
