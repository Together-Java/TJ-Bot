package dev.midnightcoder.dashboard.common.error.api;

import dev.midnightcoder.dashboard.common.error.ApiException;
import org.springframework.http.HttpStatus;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2025-12-27
 */
public class NotFoundApiException extends ApiException {
    public NotFoundApiException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
