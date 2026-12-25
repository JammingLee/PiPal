# Public release checklist

This source tree is prepared for an independent public PiPal repository. Before publishing:

- [ ] Confirm the right to redistribute `assets/branding/pipal-icon.png` and add an explicit asset licence in `assets/branding/PROVENANCE.md`.
- [ ] Choose the public repository URL and add it to release/source-offer documentation.
- [ ] Keep the original MIT, GPL, AGPL, copyright, and third-party notices intact.
- [ ] Publish only this directory, never the parent PiPal workspace (it contains private credentials and backups).
- [ ] Scan the full Git history, tags, and release artifacts for secrets and personal addresses.
- [ ] Build from a fresh clone and verify the default APK has push disabled and cleartext traffic disabled.
- [ ] If shipping an APK, publish the exact corresponding source at the same download location and link it clearly.
- [ ] If operating a modified AGPL relay/web service for remote users, provide a prominent source-code offer in the service UI.
- [ ] Do not imply that PiPal is the official PiRC project or is endorsed by Justino Ltd.

The default build has no private server address and does not contact an ntfy server. Configured push requires the builder to supply `PIRC_NTFY_BASE_URL` and a compatible `PIRC_GATEWAY`.
