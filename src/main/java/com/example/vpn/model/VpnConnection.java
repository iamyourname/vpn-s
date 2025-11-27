package com.example.vpn.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Minimal representation of an active connection record.
 */
public class VpnConnection {
    private final String id;
    private final String name;
    private final Instant startedAt;
    private Process process;
    private String status;
    private int pid = -1;

    public VpnConnection(String name) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.startedAt = Instant.now();
        this.status = "CREATED";
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Process getProcess() {
        return process;
    }

    public void setProcess(Process process) {
        this.process = process;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getPid() {
        return pid;
    }

    public void setPid(int pid) {
        this.pid = pid;
    }
}