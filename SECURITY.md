# Security

PiPal is an independent modified distribution of PiRC. Please report security issues privately to the maintainer of the PiPal fork you are using; do not open a public issue containing exploit details, credentials, or personal network information.

For upstream PiRC vulnerabilities, follow the process in <https://github.com/pirc-dev/pirc/blob/master/SECURITY.md>.

When reporting a PiPal issue, include:

- affected version or commit;
- component (Android app, relay, gateway, ntfy integration, web);
- reproduction steps and expected/actual behaviour;
- whether Tailscale and the relay are exposed beyond a private tailnet.

Never include private keys, keystores, tokens, service-account files, or real personal addresses. Signing keys and release credentials must stay outside this repository.
