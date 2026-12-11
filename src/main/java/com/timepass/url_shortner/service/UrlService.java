package com.timepass.url_shortner.service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import com.timepass.url_shortner.dto.ShorterUrlRequestDto;
import com.timepass.url_shortner.dto.ShorterUrlResponseDto;
import com.timepass.url_shortner.exception.AliasAlreadyOccupied;
import com.timepass.url_shortner.exception.UrlExpireException;
import com.timepass.url_shortner.exception.UrlNotFound;
import com.timepass.url_shortner.exception.WrongUrlException;
import com.timepass.url_shortner.model.Url;
import com.timepass.url_shortner.repository.UrlRepository;
import com.timepass.url_shortner.util.RedisKeys;
import com.timepass.url_shortner.util.UrlChecker;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class UrlService {

    private static final String BASE62 = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int CODE_LENGTH = 7;
    private static final int MAX_RETRIES = 5;
    private static final int DEFAULT_EXPIRY_MINUTES = 7;
    private final static int BASE_REDIS_EXPIRY_TIME = 12;
    private final static String URL_PREFIX = RedisKeys.URL_PREFIX;
    private final static String CLICK_PREFIX = RedisKeys.CLICK_PREFIX;
    private static final Set<String> RESERVED = Set.of("api", "actuator", "error", "swagger-ui", "count");

    private final UrlChecker urlChecker;
    private final UrlRepository urlRepository;
    private final SecureRandom random = new SecureRandom();
    private final StringRedisTemplate stringRedisTemplate;

    @Value("${timepass.url}")
    private String baseUrl;

    public UrlService(UrlRepository urlRepository, UrlChecker urlChecker, StringRedisTemplate stringRedisTemplate) {
        this.urlRepository = urlRepository;
        this.urlChecker = urlChecker;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public ShorterUrlResponseDto getShorterUrl(ShorterUrlRequestDto req) {
        urlChecker.validateUrl(req.getUrl());
        int minutes = req.getExpiryMinutes() == null ? DEFAULT_EXPIRY_MINUTES : req.getExpiryMinutes();
        Instant now = Instant.now();
        Instant expire = now.plus(minutes, ChronoUnit.MINUTES);

        String alias = req.getCusAlias();
        Url saved;
        if (alias == null || alias.isBlank()) {
            saved = insertWithRandomCode(req.getUrl(), now, expire);
        } else {
            if (RESERVED.contains(alias.toLowerCase())) {
                throw new WrongUrlException("This alias is reserved");
            }
            saved = insertOrThrow(alias, req.getUrl(), now, expire);
        }
        return toResponse(saved);
    }

    public String getActualUrl(String code) {
        try {
            String t = stringRedisTemplate.opsForValue().get(URL_PREFIX + code);
            if (t != null) {
                stringRedisTemplate.opsForValue().increment(CLICK_PREFIX + code);
                return t;
            }
        } catch (Exception e) {
            log.warn("Redis Unavailable: " , e);
        }

        Url url = findOrThrow(code);
        if (url.getExpire().isBefore(Instant.now())) {
            throw new UrlExpireException("Url is expired");
        }
        urlRepository.incrementCount(code);
        Duration ttl = Duration.between(Instant.now(), url.getExpire());
        long time = Math.min(ttl.getSeconds(), BASE_REDIS_EXPIRY_TIME * 60 * 60);
        try{
            stringRedisTemplate.opsForValue().set(URL_PREFIX + code, url.getUrl(), Duration.ofSeconds(time));
        }catch(Exception e){
            log.warn("Redis Unavailable: " , e);
        }
        return url.getUrl();
    }

    public ShorterUrlResponseDto getCount(String code) {
        return toResponse(findOrThrow(code));
    }

    private Url findOrThrow(String code) {
        return urlRepository.findById(code)
                .orElseThrow(() -> new UrlNotFound("Url not found"));
    }

    private Url insertOrThrow(String code, String longUrl, Instant now, Instant expire) {
        Url u = new Url();
        u.setUrlCode(code);
        u.setUrl(longUrl);
        u.setCreatedAt(now);
        u.setExpire(expire);
        try {
            return urlRepository.insert(u);
        } catch (DuplicateKeyException e) {
            throw new AliasAlreadyOccupied(code + " is already taken");
        }
    }

    private Url insertWithRandomCode(String longUrl, Instant now, Instant expire) {
        for (int i = 0; i < MAX_RETRIES; i++) {
            try {
                return insertOrThrow(randomCode(), longUrl, now, expire);
            } catch (AliasAlreadyOccupied e) {

            }
        }
        throw new IllegalStateException("Could not generate a unique code");
    }

    private String randomCode() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(BASE62.charAt(random.nextInt(BASE62.length())));
        }
        return sb.toString();
    }

    private ShorterUrlResponseDto toResponse(Url url) {
        int num = 0 ;

        try{
            String pending = stringRedisTemplate.opsForValue().get(CLICK_PREFIX + url.getUrlCode());
            num =  pending == null ? 0 : Integer.parseInt(pending);
        }catch(NumberFormatException e){
            log.debug("Redis Have Not Key Of This Code");
        }catch(Exception e){
            log.error("Redis Click Count Getting Error", e);
        }
        ShorterUrlResponseDto dto = new ShorterUrlResponseDto();
        dto.setShortUrl(baseUrl + url.getUrlCode());
        dto.setCount(url.getCount() + num);
        dto.setCreatedAt(url.getCreatedAt());
        dto.setExpiredIn(url.getExpire());
        return dto;
    }
}