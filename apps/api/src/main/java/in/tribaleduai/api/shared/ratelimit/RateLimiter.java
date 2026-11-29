package in.tribaleduai.api.shared.ratelimit;

import in.tribaleduai.api.shared.crypto.KeyedHasher;
import in.tribaleduai.api.shared.web.ApiException;
import java.time.Duration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Fixed-window rate limiter backed by Redis (works across API replicas). Keys are HMAC-hashed so emails and IPs are never
 * stored in clear in Redis. Fails open if Redis is unavailable, so an outage cannot lock every user out; that case is logged.
 */
@Component
public class RateLimiter {

    private final StringRedisTemplate redis;
    private final KeyedHasher hasher;

    public RateLimiter(StringRedisTemplate redis, KeyedHasher hasher) {
        this.redis = redis;
        this.hasher = hasher;
    }

    /** Throws 429 RATE_LIMITED when more than {@code limit} calls happen for (bucket, subject) within {@code window}. */
    public void check(String bucket, String subject, int limit, Duration window) {
        if (!tryAcquire(bucket, subject, limit, window)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", "Too many requests. Please wait and try again.");
        }
    }

    public boolean tryAcquire(String bucket, String subject, int limit, Duration window) {
        String key = "tribaleduai:rl:" + bucket + ":" + hasher.hash("rl", bucket, subject == null ? "" : subject);
        try {
            Long count = redis.opsForValue().increment(key);
            if (count != null && count == 1L) {
                redis.expire(key, window);
            }
            return count == null || count <= limit;
        } catch (RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger(RateLimiter.class).warn("Rate limiter unavailable; allowing request ({})", e.getClass().getSimpleName());
            return true;
        }
    }

    /** Clears a bucket (e.g. after successful verification). */
    public void reset(String bucket, String subject) {
        try {
            redis.delete("tribaleduai:rl:" + bucket + ":" + hasher.hash("rl", bucket, subject == null ? "" : subject));
        } catch (RuntimeException ignored) {
            // best effort
        }
    }
}
