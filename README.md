# OLL CLIENT — Minecraft 26.4

A small Fabric client mod built on the supplied 26.4 template. Its gameplay features are gated by `SinglePlayer.kt`.

## Singleplayer restriction

`SinglePlayer.isAllowed()` returns `true` only when a local integrated server is running and it has **not** been published to LAN. The features turn themselves off and restore their temporary entity glow state as soon as the guard fails. This also rejects dedicated servers and remote multiplayer servers.

## Controls

| Key | Feature |
| --- | --- |
| `F6` | Passive ESP: outlines passive animals and dropped items. |
| `F7` | Scaffold: places a block under the forward path using the first block stack found in the hotbar. |

Change the bindings in **Options → Controls → Key Binds → Miscellaneous**.

## Notes

- ESP is intentionally limited to passive animals and dropped item entities; it does not highlight players or hostile mobs.
- Scaffold needs blocks in the hotbar and a neighboring block face to place against.
- Automated attacking / Trigger Hit is not included.
- The supplied template targets Java 25. Build with the matching JDK and the included Gradle wrapper using `./gradlew build`.
