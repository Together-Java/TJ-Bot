package dev.midnightcoder.dashboard.insights.dto;

import java.util.List;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-12-03
 */
public record DatabaseOverview(int tableCount, long totalRowCount, long databaseFileSizeBytes,
        String databaseFilePath, List<TableOverview> tables) {
}
