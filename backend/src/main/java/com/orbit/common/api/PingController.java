package com.orbit.common.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/**
 * Lightweight DB-free keep-alive endpoint.
 * Safe for external uptime pings (keeps Render warm without waking Neon PostgreSQL).
 */
@RestController
@RequestMapping("/api/v1/ping")
public class PingController {

    @GetMapping
    public Map<String, Object> ping() {
        return Map.of(
                "status", "ok",
                "timestamp", Instant.now().toString()
        );
    }
}
