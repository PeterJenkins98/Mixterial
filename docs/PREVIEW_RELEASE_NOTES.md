# Mixterial 0.1.0-preview.1 — limited preview

This is an early, limited preview of Mixterial, a fork of Material Files. It retains the upstream file-management workflows with Mixterial branding and a distinct application ID (`io.github.peterjenkins98.mixterial`).

## Scope and known gaps

This preview is not the planned navigation/media-parity release. It does not yet provide tabbed browsing, adaptive two-pane browsing, or a general in-app audio/video player. Use it for evaluation and feedback, not as a claim that those roadmap goals are complete.

Some inherited features can connect to user-configured remote-storage hosts or provide file-server functionality. Use those only on trusted networks and with trusted endpoints. Do not store credentials for systems you do not control.

## Verification

The source CI checks build, unit tests, lint, the packaged application ID/label and provider authorities, shortcut targets, and Firebase/Google Play Services dependency and manifest checks. A successful signed-release workflow must also run `apksigner verify` before publishing this APK.

A complete runtime packet-capture audit has not yet been completed. Do not interpret the static Firebase/Google Play Services checks as proof that the app never makes a network connection. The privacy notice describes user-configured remote and file-server traffic.

## Source and license

The corresponding source is in the Mixterial repository under GPL-3.0-or-later, retaining upstream notices. Third-party dependency/native license inventory and release notices must be reviewed before representing this preview as a fully audited distribution.
