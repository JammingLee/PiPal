# PiPal

[English](README.md) · [简体中文](README.zh-CN.md)

PiPal is an independent, modified distribution of [PiRC](https://github.com/pirc-dev/pirc), based on the **v0.7.0** release. It lets an Android phone view and control [pi](https://pi.dev) coding-agent sessions through a self-hosted relay over Tailscale.

PiPal is not affiliated with or endorsed by PiRC or Justino Ltd. PiRC names and icons remain their owners' trademarks; see [TRADEMARKS.md](TRADEMARKS.md).

## What PiPal changes

- Rebrands the mobile app as **PiPal** and replaces the launcher icons.
- Replaces FCM push with a configurable [ntfy](https://ntfy.sh/) WebSocket connection running in an Android foreground service.
- Supports offline wake catch-up on reconnect and automatic restart after reboot.
- Keeps the upstream classic chat interface and self-hosted relay protocol.
- Removes the FCM dependency and the unused `google-services.json`.

The unreleased upstream synchronization work is **not** part of this branch.

## Components and licences

This repository is a monorepo. Licences differ by directory:

| Part | Licence |
| --- | --- |
| Default repository licence, including the push gateway and extension | MIT ([LICENSE](LICENSE)) |
| Mobile app (`app/`) | GPL-3.0-only ([app/LICENSE](app/LICENSE)) |
| Relay server and web app | AGPL-3.0-only (each covered directory has its own `LICENSE` and `COPYRIGHT`) |
| Bundled third-party code | See [NOTICE](NOTICE) and `third_party/` |

Keep the original copyright, licence, and notice files when redistributing. If you distribute a PiPal APK, provide the complete corresponding source for that exact build. If you provide a modified AGPL relay or web service for remote network interaction, prominently offer its corresponding source to those users.

## Self-hosting overview

```text
Android PiPal -- Tailscale --> self-hosted relay <-- pi + pirc-extension
       |
       +-- optional ntfy WebSocket --> NAS ntfy server
```

The relay listens inside your private network. The Android app connects to it using a join link. ntfy is optional and is used only for wake-up notifications; conversation data still travels through the relay.

See the upstream [self-hosting guide](https://github.com/pirc-dev/pirc/blob/v0.7.0/docs/self-hosting.md) for relay and extension deployment. PiPal-specific Android configuration is below.

## Building the Android app

Requirements: Flutter, JDK 17, Android SDK, and your own signing key. Never commit signing credentials.

```sh
cd app
flutter pub get
flutter build apk --release \
  --dart-define=PIRC_STORE=false
```

An unsigned/debug build can be used for development. For a release build, configure the existing Gradle signing environment variables (`PIRC_UPLOAD_KEYSTORE`, `PIRC_UPLOAD_KEYSTORE_PASSWORD`, and optionally `PIRC_UPLOAD_KEY_ALIAS`). The application ID remains `dev.pirc.app` for compatibility with upstream installations and join flows.

### Optional ntfy push

Push is **disabled by default**. To enable it, set the public base URL of an ntfy server at build time:

```sh
flutter build apk --release \
  --dart-define=PIRC_STORE=false \
  --dart-define=PIRC_GATEWAY=https://push.example.com \
  --dart-define=PIRC_NTFY_BASE_URL=https://ntfy.example.com
```

- `PIRC_GATEWAY` is the PiPal-compatible push gateway used to register the phone's endpoint.
- `PIRC_NTFY_BASE_URL` must be an `http://` or `https://` URL without a trailing slash. Prefer HTTPS/WSS outside a trusted private network.
- `http://` automatically enables Android cleartext traffic for this build; an empty or HTTPS value leaves it disabled.
- The app creates a random topic and keeps a foreground-service notification while connected.
- The gateway must support the `ntfy` platform in this repository and forward wake requests to the same ntfy server.

On Android, allow PiPal and Tailscale to run in the background, disable battery optimisation for PiPal, and keep Tailscale's always-on VPN enabled. Vendor battery policies vary; push delivery cannot be guaranteed when the OS kills the app or VPN.

## Development checks

```sh
pnpm install
bash sh/generate.sh
node_modules/.bin/buf generate --template buf.gen.dart.yaml
cd app
TZ=UTC flutter test
```

Gateway tests:

```sh
cd relay
go test ./internal/gateway ./internal/server
```

## Upstream and modifications

Upstream: <https://github.com/pirc-dev/pirc>

Base release: `v0.7.0` (`ee431404d052940391079e185e1ae23aca29084d`).

PiPal modifications were made in 2026 by the PiPal project contributors. See [UPSTREAM.md](UPSTREAM.md) and the Git history for details. Original upstream notices are retained throughout the tree.

## Security

Do not include private keys, API tokens, keystores, service-account JSON, personal network addresses, or backups in issues or pull requests. See [SECURITY.md](SECURITY.md).
