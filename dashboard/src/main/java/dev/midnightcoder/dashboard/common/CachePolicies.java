package dev.midnightcoder.dashboard.common;

import org.springframework.http.CacheControl;

import java.util.concurrent.TimeUnit;

public final class CachePolicies {
    public static final CacheControl ONE_HOUR_PUBLIC =
            CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic().noTransform();

    public static final CacheControl ONE_HOUR_PRIVATE = CacheControl.maxAge(1, TimeUnit.HOURS);

    private CachePolicies() {}

}
