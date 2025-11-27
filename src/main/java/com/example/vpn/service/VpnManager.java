package com.example.vpn.service;

import com.example.vpn.model.VpnConnection;
import com.example.vpn.model.VpnRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions; // For auth file permissions
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**

 * Manager that starts/stops OpenVPN processes.
 *
 * Notes and assumptions:
 * - This implementation assumes openvpn binary is installed and available in PATH.
 * - The service must run with sufficient privileges to create tun devices and modify networking (often root).
 * - This is a simple proof-of-concept. Production must harden all aspects (auth, permissions, sandboxing).
 */
@Service
public class VpnManager implements DisposableBean {
    private static final Logger log = LoggerFactory.getLogger(VpnManager.class);

    private final Path baseDir;

    private final Map<String, VpnConnection> connections = new ConcurrentHashMap<>();

    public VpnManager(@Value("${vpn.base-dir:/tmp/vpnservice}") String baseDir) throws IOException {
        this.baseDir = Paths.get(baseDir);
        Files.createDirectories(this.baseDir);
    }

    public VpnConnection connect(VpnRequest req) throws IOException {
        // Create connection record
        VpnConnection conn = new VpnConnection(sanitizeName(req.getName()));
        Path connDir = baseDir.resolve(conn.getId());
        Files.createDirectories(connDir);

        // Write .ovpn config
        Path cfgFile = connDir.resolve("connection.ovpn");
        Files.writeString(cfgFile, req.getConfig(), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);

        // Write auth file if provided
        Path authFile = null;
        if (req.getUsername() != null && req.getPassword() != null) {
            authFile = connDir.resolve("auth.txt");
            String authContent = req.getUsername() + System.lineSeparator() + req.getPassword() + System.lineSeparator();
            Files.writeString(authFile, authContent, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            // make it readable only by owner
            try {
                Files.setPosixFilePermissions(authFile, PosixFilePermissions.fromString("rw-------"));
            } catch (UnsupportedOperationException e) {
                log.debug("Posix permissions unsupported on this platform: {}", e.getMessage());
            }
        }

        // Build command
        // Example: openvpn --config /path/connection.ovpn --auth-user-pass /path/auth.txt
        ProcessBuilder pb = new ProcessBuilder();
        var cmd = new java.util.ArrayList<String>();
        cmd.add("openvpn");
        cmd.add("--config");
        cmd.add(cfgFile.toString());
        if (authFile != null) {
            cmd.add("--auth-user-pass");
            cmd.add(authFile.toString());
        }
        // Append any extra args if present (split by whitespace)
        if (req.getExtraArgs() != null && !req.getExtraArgs().isBlank()) {
            String[] extra = req.getExtraArgs().trim().split("\\s+");
            for (String s : extra) cmd.add(s);
        }

        pb.command(cmd);
        pb.directory(connDir.toFile());
        pb.redirectErrorStream(true);

        log.info("Starting OpenVPN with command: {}", cmd.stream().collect(Collectors.joining(" ")));
        Process process = pb.start();

        // Consume process output in background to avoid blocking
        Thread outReader = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    log.info("[vpn:{}] {}", conn.getId(), line);
                }
            } catch (IOException e) {
                log.warn("Error reading OpenVPN output for {}: {}", conn.getId(), e.getMessage());
            }
        }, "vpn-out-" + conn.getId());
        outReader.setDaemon(true);
        outReader.start();

        conn.setProcess(process);
        conn.setStatus("RUNNING");
        setPidIfPossible(conn, process);

        connections.put(conn.getId(), conn);

        return conn;
    }

    public boolean disconnect(String id) {
        VpnConnection conn = connections.get(id);
        if (conn == null) return false;
        Process p = conn.getProcess();
        if (p != null && p.isAlive()) {
            p.destroy(); // polite
            try {
                boolean exited = p.waitFor(10, java.util.concurrent.TimeUnit.SECONDS);
                if (!exited) {
                    p.destroyForcibly();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        conn.setStatus("STOPPED");
        // Clean files
        try {
            Path connDir = baseDir.resolve(id);
            if (Files.exists(connDir)) {
                try (var entries = Files.walk(connDir).sorted(java.util.Comparator.reverseOrder())) {
                    entries.forEach(pth -> {
                        try {
                            Files.deleteIfExists(pth);
                        } catch (IOException e) {
                            log.warn("Failed to delete {}: {}", pth, e.getMessage());
                        }
                    });
                }
            }
        } catch (IOException e) {
            log.warn("Error cleaning conn dir: {}", e.getMessage());
        }
        connections.remove(id);
        return true;
    }

    public VpnConnection status(String id) {
        return connections.get(id);
    }

    public java.util.List<VpnConnection> list() {
        return java.util.List.copyOf(connections.values());
    }

    private static String sanitizeName(String name) {
        return name.replaceAll("[^a-zA-Z0-9-_\\.]", "_");
    }

    private void setPidIfPossible(VpnConnection conn, Process process) {
        // On Unix-like systems with OpenJDK 9+, ProcessHandle can provide pid
        try {
            long pid = process.pid();
            conn.setPid((int) pid);
        } catch (UnsupportedOperationException ex) {
            log.debug("Unable to get pid: {}", ex.getMessage());
        }
    }

    @Override
    public void destroy() {
        // Clean up any running processes on shutdown
        for (String id : connections.keySet()) {
            try {
                disconnect(id);
            } catch (Exception e) {
                log.warn("Error disconnecting {}: {}", id, e.getMessage());
            }
        }
    }
}