# Upstream and PiPal modifications

## Upstream

- Project: PiRC, <https://github.com/pirc-dev/pirc>
- Base release: v0.7.0
- Base commit: `ee431404d052940391079e185e1ae23aca29084d`
- Upstream copyright and licence notices are retained in this repository.

PiPal is not the official PiRC project and is not endorsed by PiRC or Justino Ltd.

## PiPal changes in this branch

- Android and iOS display branding changed to PiPal.
- Launcher and notification icons replaced with PiPal assets.
- Android FCM delivery replaced by an optional ntfy WebSocket foreground service.
- Push endpoint configuration made build-time configurable and disabled by default.
- Added reconnect catch-up, boot restart, and native tests for ntfy gateway delivery.
- Removed the unused Firebase configuration from the source tree.
- Android Gradle plugin updated to 9.1.1.
- Public documentation and release automation adjusted for an independent fork.

The source remains under the original directory-specific licences: MIT by default, GPL-3.0-only for `app/`, and AGPL-3.0-only for the covered relay and web directories.
