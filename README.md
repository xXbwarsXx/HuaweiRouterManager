# Huawei Router Manager

Native Android companion for the Huawei HG8147X6.

## Preview 0.3.0
- Redesigned dark interface with clearer hierarchy, modern cards and action rows.
- System-bar insets are applied to the root view so content does not draw underneath the status bar or navigation bar.
- Router address and credentials are stored locally; the password is encrypted using an Android Keystore-backed AES/GCM key.
- Basic HTTP reachability probe only. It does not authenticate or change router settings.
- No fabricated connected-device list, traffic readings or controls.

## Builds and downloads
Every push to `main` builds an unsigned release APK and publishes/replaces the **Latest APK** prerelease at:
`https://github.com/xXbwarsXx/HuaweiRouterManager/releases/tag/latest`

The same APK is also available as a workflow artifact for 14 days. Push a version tag such as `v0.2.0` to create a permanent versioned GitHub Release.

The APK is signed with Gradle's default debug certificate so it can be installed directly. This is a testing build, not a Play Store signing identity. Because GitHub-hosted runners generate their own debug key, a later build may not install as an in-place update over an earlier one; uninstall the old preview first. A persistent private release key can be configured through GitHub Actions Secrets when the app is ready for regular distribution.

## Router integration status
HG8147X6 firmware and ISP customizations may expose different web APIs. Login flow, CSRF/session handling, connected-client data, traffic counters and client block/unblock actions must be discovered and tested against the owner's router on the LAN before implementing them. Do not assume TR-064, UPnP or a particular Huawei API is enabled.

## Security
- Never commit router credentials, cookies, session tokens or exported configuration.
- Do not expose the router admin interface directly to the public internet.
- For remote access, use a properly configured VPN (for example WireGuard) and connect to the private router address through the tunnel.
- Prefer HTTPS where supported. The default local HTTP URL is only for reachability checks; do not send credentials over an untrusted network.
\n\n## 0.3.0 preview\n\nThe interface now follows a light, Deco-inspired visual direction with a four-section bottom navigation, animated screen transitions, a softly pulsing network indicator, and a simplified network topology illustration. Router telemetry, security events, client discovery, and parental controls remain clearly marked as unavailable until the HG8147X6 firmware API is implemented.\n

## 0.3.4 – HTTPS router diagnostics

Adds an HTTPS diagnostic request to `https://<router-host>:80/`, matching the redirect behavior observed on the HG8147X6. The first connection displays the router certificate SHA-256 fingerprint and requires explicit user approval; after approval, the fingerprint is pinned locally and subsequent connections reject a changed certificate. The diagnostic only performs a GET request and does not submit login credentials or change router settings. This is a discovery step, not yet a login/API implementation.
