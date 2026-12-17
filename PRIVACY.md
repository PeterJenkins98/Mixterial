# Mixterial Privacy Notice

_Last updated: December 17, 2026_

Mixterial is an open-source file manager based on Material Files. It can work with files stored on the device and with locations that the user explicitly configures or opens. This notice describes the Mixterial application; it is not a privacy policy for Android, your device manufacturer, a remote server, or another app you choose to use.

## Accounts, analytics, and diagnostics

Mixterial does not operate a user-account service or a Mixterial-hosted backend. Source/build inspection found no Firebase or Google Play Services integration hooks, and Android CI checks the debug runtime dependency graph and merged manifest for those entries. Those checks do not cover every build variant or runtime behavior; a complete runtime-network audit is still pending. No Mixterial-hosted crash-reporting or analytics service is configured in the reviewed source.

## Files and settings

File operations on local storage and locations you select are performed through Android's storage APIs and the app's file providers. The app stores operational preferences and browsing data (such as configured locations, bookmarks, and settings) on the device. Saved remote-storage profiles can contain credentials. In current unreleased branch source (`ce099595`), app backup is disabled and app data is excluded in both legacy and Android 12+ backup rules to prevent those values from being copied by Android backup or device transfer. This change has not shipped in the published stable 0.1.0 APK: that release still has app backup enabled, so its saved settings/profile data may be included in Android backup or device transfer. On the updated source branch, preferences and saved locations will not automatically migrate through Android backup; configure them again on a new device. Files are not sent to Mixterial maintainers. Use Android's storage permissions and document-picker grants carefully, and protect your device if it contains sensitive files.

## Network connections

The application may make network connections when you use inherited remote-storage, LAN-discovery, or file-server features, or when you explicitly open a network location. Those connections go to the host or service you configure or select, not to a Mixterial account backend. The remote host may receive connection metadata such as your network address and any credentials or file data required by the protocol. Some protocols/configurations do not encrypt credentials or file contents in transit; use an encrypted option such as SFTP, FTPS/FTPES, or DAVS where supported, and verify endpoint certificates/host identity. Review that host's privacy and security practices, and use trusted endpoints. Opening external links or sharing content with another app is governed by the destination website, Android, and the selected app.

The current build initializes its SMB library during application startup; this may invoke operating-system hostname/address resolution. A packet-level runtime audit has not yet established whether startup causes any external traffic. Do not interpret the dependency/manifest checks as proof that no network traffic occurs.

## Third-party components

Mixterial 0.1.0 includes open-source Android and native components and displays selected notices under About > Licenses. The complete direct, transitive, and native license inventory for the stable release is still being verified; do not treat the current notice list as a completed compliance audit. The Android CI checks the debug runtime dependency graph and merged manifest for Firebase and Google Play Services entries, but those checks do not cover every third-party component or runtime network behavior. This notice does not describe data handling by Android, device vendors, remote hosts, websites, or third-party apps.

## Changes and contact

This notice may be updated as the application changes. Questions or corrections can be raised through the [Mixterial repository](https://github.com/PeterJenkins98/Mixterial).
