package com.example.vpn.controller;

import com.example.vpn.model.VpnConnection;
import com.example.vpn.model.VpnRequest;
import com.example.vpn.service.VpnManager;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/vpn")
public class VpnController {
    private final VpnManager manager;
    private final String apiKey;

    public VpnController(VpnManager manager, @Value("${vpn.api-key:changeme}") String apiKey) {
        this.manager = manager;
        this.apiKey = apiKey;
    }

    private void checkApiKey(String provided) {
        if (apiKey != null && !apiKey.isBlank() && !apiKey.equals(provided)) {
            throw new SecurityException("Invalid API key");
        }
    }

    @PostMapping("/connect")
    public ResponseEntity<?> connect(@RequestHeader(value = "X-API-KEY", required = false) String key,
                                     @Valid @RequestBody VpnRequest request) {
        checkApiKey(key);
        try {
            VpnConnection conn = manager.connect(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(conn);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(java.util.Map.of("error", "Failed to start VPN", "detail", e.getMessage()));
        }
    }

    @PostMapping("/disconnect/{id}")
    public ResponseEntity<?> disconnect(@RequestHeader(value = "X-API-KEY", required = false) String key,
                                        @PathVariable String id) {
        checkApiKey(key);
        boolean ok = manager.disconnect(id);
        if (ok) return ResponseEntity.ok(java.util.Map.of("status", "disconnected", "id", id));
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(java.util.Map.of("error", "not found", "id", id));
    }

    @GetMapping("/status/{id}")
    public ResponseEntity<?> status(@RequestHeader(value = "X-API-KEY", required = false) String key,
                                    @PathVariable String id) {
        checkApiKey(key);
        VpnConnection conn = manager.status(id);
        if (conn == null) return ResponseEntity.status(HttpStatus.NOT_FOUND).body(java.util.Map.of("error", "not found"));
        return ResponseEntity.ok(conn);
    }

    @GetMapping("/list")
    public ResponseEntity<?> list(@RequestHeader(value = "X-API-KEY", required = false) String key) {
        checkApiKey(key);
        return ResponseEntity.ok(manager.list());
    }
}