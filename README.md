# Huawei Router Manager

Android companion app for the Huawei HG8147X6. This is an early integration scaffold, not yet a working router controller.

## Current status (0.1.0)
- Native Android UI with dashboard, settings, devices and statistics sections.
- Editable router URL (default: http://192.168.100.1).
- Local credential storage encrypted with an AES/GCM key held in Android Keystore.
- Basic HTTP reachability probe. This does **not** authenticate or change router settings.
- No fabricated device list, throughput readings or controls.

## Important next step
HG8147X6 firmware and ISP customizations can expose different web APIs. The actual login flow, CSRF/session handling, connected-client data, traffic counters and client block/unblock actions must be discovered and tested against the owner's router on the LAN before implementing them. Do not assume TR-064, UPnP or a particular Huawei API is enabled.

## Security
- Never commit router credentials, cookies, session tokens or exported configuration.
- Do not expose the router's admin web interface directly to the public internet.
- For remote access, use a properly configured VPN (for example WireGuard) and connect to the router's private address through the tunnel.
- Prefer HTTPS where the router supports it. The initial local HTTP URL is only a reachability default; credentials must not be sent over an untrusted network.

## Build
GitHub Actions builds a debug APK on pushes and manual dispatch. Download it from the workflow run's **Artifacts** section.
