# VPN Service - Spring Boot Application

## Overview
This is a Spring Boot web application that provides a REST API for managing OpenVPN connections. The application includes a web UI for easy interaction with the VPN service.

## Project Structure
- **Language**: Java 17+ (Spring Boot 3.1.4)
- **Build Tool**: Maven
- **Frontend**: Static HTML/CSS/JavaScript served from `src/main/resources/static/`
- **Backend**: Spring Boot REST API

## Architecture
- **Main Application**: `VpnServiceApplication.java` - Spring Boot entry point
- **Controller**: `VpnController.java` - REST API endpoints for VPN management
- **Service**: `VpnManager.java` - Core VPN connection management logic
- **Models**: `VpnConnection.java`, `VpnRequest.java` - Data models

## API Endpoints
- `POST /vpn/connect` - Create new VPN connection
- `POST /vpn/disconnect/{id}` - Disconnect VPN by ID
- `GET /vpn/status/{id}` - Get VPN connection status
- `GET /vpn/list` - List all active connections

## Configuration
The application runs on port 5000 (configured for Replit environment):
- **Server Port**: 5000
- **Server Address**: 0.0.0.0 (required for Replit proxy)
- **API Key**: `demo-api-key-change-me` (configured in `application.properties`)

## Security Notes
This is a proof-of-concept application. The README.md contains important security warnings about:
- Running OpenVPN requires elevated privileges
- Static API key authentication (should be replaced in production)
- Temporary credential storage
- Need for HTTPS and additional security hardening

## Recent Changes (2025-11-27)
- Set up Replit environment configuration
- Configured application to run on port 5000 with 0.0.0.0 binding
- Added cache control headers to prevent browser caching issues
- Fixed Java compilation issues (missing imports, file naming)
- Built the application successfully with Maven
- Configured workflow for running the application

## Building and Running
1. Build: `mvn clean package -DskipTests`
2. Run: `java -jar target/vpnservice-0.1.0.jar`
3. Access web UI at the provided Replit URL

## Dependencies
- Spring Boot Starter Web
- Spring Boot Starter Validation
- Spring Boot Starter Actuator
- Jackson for JSON serialization
- SLF4J for logging
