package com.ashrithlabs.appstore.common.ratelimit;

import com.ashrithlabs.appstore.config.AppProperties;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimitService {

    public enum Policy {
        LOGIN,
        DOWNLOAD,
        WEBHOOK
    }

    public record RateLimitDecision(
            boolean allowed,
            int limit,
            int remaining,
            long retryAfterSeconds
    ) {}

    private static final class WindowCounter {
        long windowStartEpochSecond;
        int count;

        WindowCounter(long windowStartEpochSecond, int count) {
            this.windowStartEpochSecond = windowStartEpochSecond;
            this.count = count;
        }
    }

    private final AppProperties appProperties;
    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    public RateLimitService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public RateLimitDecision tryConsume(Policy policy, String clientKey) {
        if (!appProperties.getRateLimit().isEnabled()) {
            return new RateLimitDecision(true, Integer.MAX_VALUE, Integer.MAX_VALUE, 0);
        }

        int maxRequests = switch (policy) {
            case LOGIN -> appProperties.getRateLimit().getLoginMaxRequests();
            case DOWNLOAD -> appProperties.getRateLimit().getDownloadMaxRequests();
            case WEBHOOK -> appProperties.getRateLimit().getWebhookMaxRequests();
        };
        int windowSeconds = switch (policy) {
            case LOGIN -> appProperties.getRateLimit().getLoginWindowSeconds();
            case DOWNLOAD -> appProperties.getRateLimit().getDownloadWindowSeconds();
            case WEBHOOK -> appProperties.getRateLimit().getWebhookWindowSeconds();
        };

        long nowSec = Instant.now().getEpochSecond();
        String mapKey = policy.name() + ":" + clientKey;

        // Opportunistic cleanup to keep memory bounded
        if (counters.size() > 10_000) {
            counters.entrySet().removeIf(e -> (nowSec - e.getValue().windowStartEpochSecond) > 3600);
        }

        WindowCounter result = counters.compute(mapKey, (k, existing) -> {
            if (existing == null || (nowSec - existing.windowStartEpochSecond) >= windowSeconds) {
                return new WindowCounter(nowSec, 1);
            }
            existing.count += 1;
            return existing;
        });

        boolean allowed = result.count <= maxRequests;
        int remaining = Math.max(0, maxRequests - result.count);
        long retryAfter = allowed ? 0L : Math.max(1L, windowSeconds - (nowSec - result.windowStartEpochSecond));
        return new RateLimitDecision(allowed, maxRequests, remaining, retryAfter);
    }

    public void reset() {
        counters.clear();
    }
}
