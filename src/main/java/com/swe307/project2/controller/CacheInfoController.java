package com.swe307.project2.controller;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** Sunum için: Redis'teki swe307:: anahtarlarını ve kalan TTL'lerini gösterir / temizler. */
@RestController
@RequestMapping("/api/cache")
public class CacheInfoController {

    private static final String PATTERN = "swe307::*";
    private final StringRedisTemplate redis;

    public CacheInfoController(StringRedisTemplate redis) { this.redis = redis; }

    @GetMapping("/keys")
    public List<Map<String, Object>> keys() {
        Set<String> keys = redis.keys(PATTERN);
        List<Map<String, Object>> out = new ArrayList<>();
        if (keys == null) return out;
        for (String k : new TreeSet<>(keys)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("key", k);
            m.put("ttlSeconds", redis.getExpire(k));
            out.add(m);
        }
        return out;
    }

    /** Cache'i boşalt: sonraki istek yine MISS olur (demoyu tekrarlamak için). */
    @DeleteMapping
    public Map<String, Object> clear() {
        Set<String> keys = redis.keys(PATTERN);
        long n = (keys == null || keys.isEmpty()) ? 0 : redis.delete(keys);
        return Map.of("deleted", n);
    }
}
