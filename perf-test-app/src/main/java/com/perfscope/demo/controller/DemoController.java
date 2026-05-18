package com.perfscope.demo.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@RestController
@RequestMapping("/api")
public class DemoController {

    @GetMapping("/hello")
    public ResponseEntity<Map<String, String>> hello(@RequestParam(name = "name", defaultValue = "world") String name) {
        return ResponseEntity.ok(Map.of("message", "Hello, " + name + "!"));
    }

    @GetMapping("/slow")
    public ResponseEntity<Map<String, String>> slow(@RequestParam(name = "delayMs", defaultValue = "100") int delayMs) {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return ResponseEntity.ok(Map.of("message", "Slow response after " + delayMs + "ms"));
    }

    @PostMapping("/order")
    public ResponseEntity<Map<String, Object>> createOrder(@RequestBody Map<String, Object> request) {
        simulateProcessing();
        return ResponseEntity.ok(Map.of(
            "orderId", "ORD-" + System.currentTimeMillis(),
            "status", "CREATED",
            "data", request
        ));
    }

    @GetMapping("/error")
    public ResponseEntity<Map<String, String>> error() {
        throw new RuntimeException("Simulated error");
    }

    private void simulateProcessing() {
        int delay = ThreadLocalRandom.current().nextInt(10, 100);
        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
