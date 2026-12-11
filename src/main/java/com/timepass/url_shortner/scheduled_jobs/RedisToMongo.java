
package com.timepass.url_shortner.scheduled_jobs;

import java.util.HashSet;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.timepass.url_shortner.repository.UrlRepository;
import com.timepass.url_shortner.util.RedisKeys;

import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
public class RedisToMongo {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private UrlRepository urlRepository;

    private static final String CLICK_PREFIX = RedisKeys.CLICK_PREFIX;

    @Scheduled(fixedDelay = 60000)
    public void flushClickCounts() {

        Set<String> keys;

        try {
            keys = scanKeys(CLICK_PREFIX + "*");
        } catch (Exception e) {
            log.error("Redis scan failed", e);
            return;
        }

        for (String key : keys) {

            String value = null;

            try {
                value = stringRedisTemplate.opsForValue().getAndDelete(key);

                if (value == null) {
                    continue;
                }

                int count = Integer.parseInt(value);
                String code = key.substring(CLICK_PREFIX.length());

                int updated = urlRepository.incrementCount(code, count);

                if (updated == 0) {
                    log.warn("URL not found in MongoDB. Restored clicks for {}", key);
                }

            } catch (Exception e) {

                log.error("Failed to flush click count for {}", key, e);

                if (value != null) {
                    try {
                        restoreCount(key, Integer.parseInt(value));
                    } catch (Exception restoreError) {
                        log.error("Could not restore clicks for {}", key, restoreError);
                    }
                }
            }
        }
    }

    private void restoreCount(String key, long count) {
        stringRedisTemplate.opsForValue().increment(key, count);
    }

    public Set<String> scanKeys(String pattern) {

        Set<String> keys = new HashSet<>();

        ScanOptions options = ScanOptions.scanOptions()
                .match(pattern)
                .count(100)
                .build();

        try (Cursor<String> cursor = stringRedisTemplate.scan(options)) {
            while (cursor.hasNext()) {
                keys.add(cursor.next());
            }
        } catch (Exception e) {
            throw new RuntimeException("Could not scan Redis keys", e);
        }

        return keys;
    }
}
