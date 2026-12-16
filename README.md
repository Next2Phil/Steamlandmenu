# Steamland Menu

In-game menu for the **Steamland – Community Edition** city-build server (Minecraft 1.21.1, NeoForge).
Players press **B** and get a clean, tabbed menu for everything the server offers.

*Deutsch: Spieler-Menü für den Steamland-Server – Berufe, Shop, Grundstücke, Quests und Admin-Werkzeuge in einem Menü.*

## Features

- Tabs with item icons and folders for jobs, daily job orders, shop, auction house, plots, contracts, notice board, police, leaderboards, quests and settings
- Admin tabs (player management, jail, warnings & appeals, events, maintenance, in-game config editor) – only visible to the server team
- Four designs: Sunset (default), Dark, Light, Copper – plus accent colours
- German and English, following the game language
- Prices in item tooltips (shop buy/sell price and cheapest auction offer) – sent by the Steamland server, can be turned off in the menu
- Quick keys for shop, sell all, auction house, jobs, plot, mail and notifications (unbound by default, see Controls → Steamland)
- Buttons for mail, watchlist, friends, chat channels, address book, login streak, community projects, treasure maps and support tickets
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
