# Steamland Menu

In-game menu for the **Steamland – Community Edition** city-build server (Minecraft 1.21.1, NeoForge).
Players press **B** (changeable under Controls → Steamland) and get one menu for everything the server offers.

*Deutsch: Spieler-Menü für den Steamland-Server – Berufe, Shop, Grundstücke, Quests und Admin-Werkzeuge in einem Menü.*

## Features

- Sidebar with eleven expandable main points (Start, Travel, Plot, Money & job, Trade, Community, Events, My profile, Donate, Help, Settings); clicking a main point opens an overview with cards and live values from the server (balance, plot, open bills, job, daily tasks, mail)
- Search across the whole menu, number keys 1–9 for the main points, arrow keys to move through the sidebar
- Server windows (shops, warps, commands) with a filter bar, section headers and clearly separated entries
- Admin tabs (player management, jail, warnings & appeals, events, maintenance, in-game config editor) – only visible to the server team
- Eight themes: Sunset (default), Dark, Light, Copper, Midnight, Moss, Parchment, Ruby – plus accent colours
- Animated premium themes (Steamworks, Star Dome, Clockwork, City Council) – unlocked by the server for supporter ranks and the team, purely cosmetic
- German and English, following the game language
- Steamland HUD instead of the vanilla sidebar: brass panel with item icons, progress bars and animations (slide-in, rotating gears, value flashes, floating +/− money)
- HUD settings screen with live preview: side, height, size, opacity, animations, which sections to show
- Server settings window for admins (sections, search, toggles, numbers, text, reset to default) – data comes from Steamland Core
- Mod settings window: every mod's .toml/.properties settings with search, toggles and numbers – admins edit, the team views; Steamland Core makes a backup before each change and offers undo; passwords and tokens are never shown
- Voice chat settings (Simple Voice Chat) in the Steamland style: on/off, mute, talk via key or voice, threshold, volume, mic boost, noise filter, 3D sound, icons – device, player volume and group windows open the original screens. Works without the voice chat mod too
- Icons on every main point, page and button, in six styles: Soft (default), Brass, Minecraft items, and Gold, Neon and Glowing for supporter ranks (purely cosmetic)
- Prices in item tooltips (shop buy/sell price and cheapest auction offer) – sent by the Steamland server, can be turned off in the menu
- Quick keys for shop, sell all, auction house, jobs, plot, mail and notifications (unbound by default, see Controls → Steamland)
- Buttons for mail, watchlist, friends, chat channels, address book, login streak, community projects, treasure maps and support tickets
- "Join Steamland" button on the title screen, styled for the Steamland FancyMenu layout
- Client-side only – the server does not need this mod. Live values, filters and sections need Steamland Core 1.27.0 or newer (mod settings and economy report: 1.28.0)

## Configuration

The menu contents live in `config/citybuild-menu.json` (German) and `config/citybuild-menu-en.json` (English).
Newer bundled versions replace older files automatically (`configVersion`).
Personal settings (design, accent colour) are stored in `config/citybuild-menu-client.json`.

## Icons

Icons are drawn by `tools/gen_icons.py` (64×64, styles `weich`, `messing`, `gold`, `neon`) into `textures/gui/icons/<style>/`.
The same script writes `action_icons.json`, which maps button commands to icons (two words, then the verb, then the first word).

```
python3 tools/gen_icons.py src/main/resources/assets/citybuildmenu
```

## Menu content

The default menu (German and English) is generated from `tools/gen_menu.py`:

```
python3 tools/gen_menu.py src/main/resources/assets/citybuildmenu/default_menu.json src/main/resources/assets/citybuildmenu/default_menu_en.json
```

Each tab can belong to a main point (`section`) and carry a one-line description (`desc`) and a live value key (`live`)
for the overview page. Main points are listed under `sections`.

## Building

```
./gradlew build
```

The jar ends up in `build/libs/steamland-menu-<version>.jar`. Requires Java 21.

## License

MIT – see [LICENSE](LICENSE).

Made by **Next2Phil** for Steamland – Community Edition.
