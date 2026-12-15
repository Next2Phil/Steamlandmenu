# Steamland Menu

In-game menu for the **Steamland – Community Edition** city-build server (Minecraft 1.21.1, NeoForge).
Players press **B** and get a clean, tabbed menu for everything the server offers.

*Deutsch: Spieler-Menü für den Steamland-Server – Berufe, Shop, Grundstücke, Quests und Admin-Werkzeuge in einem Menü.*

## Features

- Tabs with item icons and folders for jobs, daily job orders, shop, auction house, plots, contracts, notice board, police, leaderboards, quests and settings
- Admin tabs (player management, jail, warnings & appeals, events, maintenance, in-game config editor) – only visible to the server team
- Four designs: Sunset (default), Dark, Light, Copper – plus accent colours
- German and English, following the game language
- "Join Steamland" button on the title screen, styled for the Steamland FancyMenu layout
- Client-side only – the server does not need this mod

## Configuration

The menu contents live in `config/citybuild-menu.json` (German) and `config/citybuild-menu-en.json` (English).
Newer bundled versions replace older files automatically (`configVersion`).
Personal settings (design, accent colour) are stored in `config/citybuild-menu-client.json`.

## Building

```
./gradlew build
```

The jar ends up in `build/libs/`. Requires Java 21.

## License

MIT – see [LICENSE](LICENSE).

Made by **Next2Phil** for Steamland – Community Edition.
