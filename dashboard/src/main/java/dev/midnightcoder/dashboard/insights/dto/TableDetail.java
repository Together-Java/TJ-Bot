package dev.midnightcoder.dashboard.insights.dto;

import java.util.List;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-12-03
 */
public record TableDetail(String name, List<String> columnNames, List<List<String>> rows) {
}
