# POKE WORLD Launcher

This repository contains a POKE WORLD-branded Android launcher based on Zalith Launcher 2.

## Implementation priorities

1. Preserve the existing Minecraft Java launch pipeline, account handling, and renderer selection.
2. Replace the general-purpose home screen with a focused POKE WORLD home screen.
3. Add a dedicated installer for the published POKE WORLD 1.21.1 Fabric archive.
4. Verify the archive using its published SHA-256 before extraction.
5. Keep the installation isolated from other Minecraft profiles and preserve existing player data.
6. Build and test the Android app before distributing an APK.

## Deferred

- Bedrock Edition support is a separate project phase.
- Renderer changes are explicitly out of scope.
