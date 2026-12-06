package com.learnf.attendance.controller;

import com.learnf.attendance.dto.ApiResponse;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
public class HealthController {
    private final JdbcTemplate jdbc;
    public HealthController(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    @GetMapping("/api/health")
    public ResponseEntity<?> health() {
        try {
            jdbc.queryForObject("SELECT 1",Integer.class);
            return ResponseEntity.ok(ApiResponse.ok(Map.of("status","UP","database","UP")));
        } catch(Exception e) {
            return ResponseEntity.status(503).body(ApiResponse.failure("DATABASE_UNAVAILABLE","Database connectivity is unavailable."));
        }
    }
}
