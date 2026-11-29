# Pixel Client (Fabric mod, Minecraft 26.x)

Modules: FPS, CPS, coordinates, facing direction, keystrokes, armor durability.
Press Right Shift in game to open the menu (rebindable in Controls). Settings are saved to `config/pixel-client.json`.

## Build
Needs JDK 25.

    ./gradlew build          (Windows: gradlew.bat build)

The jar is `build/libs/pixel-client-26.x.jar`. Put it in the launcher's `mods/` folder.
Source code is in `src/client/java/dev/pixelclient`.
