```markdown
# VPN Service (Java / Spring Boot) — with Web UI

This project is a simple web service that can create and manage OpenVPN connections on the host, now complemented with a lightweight web interface served at the root (/) so you can manage connections from your browser.

WARNING: This is a proof-of-concept. Running OpenVPN requires privileges (often root) and the service will need to run on the same machine/network namespace where you want the VPN. Do NOT deploy as-is into production without significant hardening (authentication, sandboxing, least privilege, audit, input sanitization, secret management).

## What's added

- A user-friendly single-page web UI is available at `http://<host>:8080/` (served from src/main/resources/static).
- The UI uses the same REST API endpoints described below and stores the API key in your browser's localStorage (only).
- Files added:
  - src/main/resources/static/index.html — main UI
  - src/main/resources/static/app.js — JavaScript that calls the REST API
  - src/main/resources/static/styles.css — basic styling

## How it works (recap)

- REST endpoints:
  - POST /vpn/connect
  - POST /vpn/disconnect/{id}
  - GET /vpn/status/{id}
  - GET /vpn/list

- The UI will prompt for an API key (X-API-KEY) and store it in localStorage. It sends that key with all requests.

## Running

1. Edit `src/main/resources/application.properties` and change `vpn.api-key`.
2. Build:
   ```
   mvn -U -DskipTests package
   ```
3. Run (example):
   ```
   sudo java -jar target/vpnservice-0.1.0.jar
   ```
   (sudo is often required for networking privileges)

4. Open the web UI at:
   ```
   http://localhost:8080/
   ```
   Enter your API key (the same value as `vpn.api-key` in the application properties), paste your `.ovpn` content into the config field, and click Connect.

## Security notes & TODOs

- Secrets (username/password) are stored temporarily in files; in production use secure secret stores and ephemeral in-memory handling.
- The service uses a static API key. Replace with mutual TLS, OAuth, or other strong auth.
- Consider containerizing with appropriate capabilities (CAP_NET_ADMIN) or use host networking, or run on a privileged host.
- Consider limiting which OpenVPN configs are allowed, validation of config content, and sandboxing the OpenVPN process (e.g., using containers / user namespaces).
- Add HTTPS for the web UI if exposing beyond localhost.
- Add CSRF protections or serve the UI only on an internal network.

## Next steps I can help with

- Add a simple login page that requests the API key once and optionally uses a backend endpoint to verify it.
- Add file-upload for `.ovpn` files instead of copy/paste.
- Add streaming logs for each connection to the UI (tailing the process output).
- Provide a Dockerfile and instructions for running the UI and service inside a container with required capabilities.
```