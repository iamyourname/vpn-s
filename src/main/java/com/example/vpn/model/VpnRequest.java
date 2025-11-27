package com.example.vpn.model;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload to establish a VPN connection.
 * The 'config' field should contain the full .ovpn file content for OpenVPN.
 */
public class VpnRequest {
    @NotBlank
    private String name;

    @NotBlank
    private String config;

    // Optional credentials (if OpenVPN config expects auth file)
    private String username;
    private String password;

    // Optional extra args to pass to openvpn (e.g. "--daemon" is not used here)
    private String extraArgs;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getConfig() {
        return config;
    }

    public void setConfig(String config) {
        this.config = config;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getExtraArgs() {
        return extraArgs;
    }

    public void setExtraArgs(String extraArgs) {
        this.extraArgs = extraArgs;
    }
}