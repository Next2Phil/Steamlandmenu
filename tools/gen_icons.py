"""Zeichnet die Menü-Icons (64×64) in mehreren Stilen und schreibt die Knopf-Zuordnung.

Aufruf: python3 tools/gen_icons.py src/main/resources/assets/citybuildmenu
  → textures/gui/icons/<stil>/<id>.png  (Stile: weich, messing, gold, neon)
  → action_icons.json                    (welcher Knopf welches Symbol bekommt)
  → ../preview.png bzw. preview-<stil>.png im Ordner darüber (nicht im Git)
"Leuchtend" nutzt die weichen Icons und lässt sie im Spiel pulsieren; "Minecraft-Items" braucht keine Bilder.
Braucht Pillow und DejaVu-Schriften."""
import json
import os
import sys
from PIL import Image, ImageDraw, ImageFont, ImageFilter
F = '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
FR = '/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf'
SPEC = [
 # id, name, color, glyph
 ("start","Start","#2FA39A","★"),("start_steps","Erste Schritte","#2FA39A","⚑"),("start_quests","Questbuch","#2FA39A","BUCH"),("start_news","Neuigkeiten","#2FA39A","✶"),("start_now","Jetzt","#2FA39A","➤"),
 ("travel","Reisen","#3B7DD8","✈"),("travel_places","Orte & Welten","#3B7DD8","♁"),("travel_homes","Zuhause","#3B7DD8","⌂"),("travel_tp","Teleport & Besuch","#3B7DD8","⇄"),
 ("plot","Grundstück","#4E9F3D","▦"),("plot_mine","Mein Grundstück","#4E9F3D","⚐"),("plot_costs","Kosten & Kasse","#4E9F3D","⚖"),("plot_build","Bauen & Nachbarn","#4E9F3D","◨"),("plot_market","Markt & Baupläne","#4E9F3D","✎"),("plot_team","Team & Vermieten","#4E9F3D","☗"),
 ("money","Geld & Beruf","#C08A22","⛃"),("money_account","Konto","#C08A22","◈"),("money_job","Beruf","#C08A22","⚒"),("money_city","Stadtkasse","#C08A22","♜"),
 ("trade","Handel","#D46F28","❖"),("trade_shop","Einkaufen","#D46F28","♦"),("trade_market","Markt & Aktionen","#D46F28","☂"),("trade_auction","Auktionshaus","#D46F28","☛"),("trade_myshop","Mein Laden","#D46F28","☖"),("trade_lot","Ladengebäude","#D46F28","▣"),("trade_jobs","Aufträge & Brett","#D46F28","✔"),("trade_company","Firma","#D46F28","♚"),
 ("community","Gemeinschaft","#D24D67","♥"),("community_friends","Freunde","#D24D67","☺"),("community_mail","Post & Chat","#D24D67","✉"),("community_online","Spieler online","#D24D67","☻"),("community_clubs","Vereine & Kultur","#D24D67","⚑"),("community_police","Polizei & Recht","#D24D67","⚠"),
 ("events","Events","#9356C9","✸"),("events_tasks","Aufgaben & Kalender","#9356C9","☑"),("events_fests","Events & Feste","#9356C9","✿"),("events_luck","Glück & Belohnungen","#9356C9","♣"),("events_arena","Arena","#9356C9","⚔"),("events_adventure","Abenteuer","#9356C9","☠"),("events_vote","Wahl & Wettbewerb","#9356C9","♔"),
 ("profile","Mein Profil","#5466DB","♟"),("profile_me","Profil & Erfolge","#5466DB","✮"),("profile_rank","Aufstieg & Ranglisten","#5466DB","⬆"),
 ("donate","Spenden","#D9A520","❤"),("donate_support","Unterstützen","#D9A520","♡"),("donate_cosmetics","Kosmetik & Extras","#D9A520","❀"),
 ("help","Hilfe","#3E98BF","?"),("help_faq","Fragen & Support","#3E98BF","☎"),("help_commands","Befehle","#3E98BF","⌘"),("help_rules","Regeln","#3E98BF","☰"),
 ("settings","Einstellungen","#6F7C84","⚙"),("settings_look","Aussehen","#6F7C84","◐"),("settings_display","Anzeige & Hinweise","#6F7C84","▤"),("settings_voice","Sprachchat","#6F7C84","♪"),("settings_access","Barrierefreiheit","#6F7C84","♿"),
 ("team","Team","#2B8A5A","✜"),("team_players","Spieler","#2B8A5A","☻"),("team_tools","Werkzeuge","#2B8A5A","⚒"),
 ("admin","Admin","#B83A2E","♛"),("admin_city","Stadt","#B83A2E","⬢"),("admin_server","Server","#B83A2E","☷"),
]

# Hauptpunkt-Farben für die Knopf-Symbole
C = {"start": "#2FA39A", "travel": "#3B7DD8", "plot": "#4E9F3D", "money": "#C08A22", "trade": "#D46F28", "community": "#D24D67", "events": "#9356C9",
     "profile": "#5466DB", "donate": "#D9A520", "help": "#3E98BF", "settings": "#6F7C84", "team": "#2B8A5A", "admin": "#B83A2E"}
# Knopf-Symbole: id, Farbe, Zeichen
ACTIONS = [
 ("a_spawn", "travel", "✪"), ("a_home", "travel", "⌂"), ("a_sethome", "travel", "⚑"), ("a_warp", "travel", "➹"), ("a_rtp", "travel", "⚄"),
 ("a_back", "travel", "↶"), ("a_tp", "travel", "⇄"), ("a_visit", "travel", "⚐"), ("a_farm", "travel", "⚘"), ("a_nether", "travel", "♨"),
 ("a_address", "travel", "☷"), ("a_travel", "travel", "✈"),
 ("a_plot", "plot", "▦"), ("a_border", "plot", "▢"), ("a_rights", "plot", "☍"), ("a_sell", "plot", "⚖"), ("a_blueprint", "plot", "✎"),
 ("a_rent", "plot", "⚷"), ("a_area", "plot", "⬚"), ("a_house", "plot", "⌂"), ("a_costs", "plot", "¤"),
 ("a_bank", "money", "⛃"), ("a_deposit", "money", "⬇"), ("a_withdraw", "money", "⬆"), ("a_pay", "money", "➜"), ("a_top", "money", "♔"),
 ("a_sellall", "money", "♻"), ("a_economy", "money", "↗"), ("a_treasure", "money", "✠"), ("a_job", "money", "⚒"), ("a_cityfund", "money", "♜"),
 ("a_finance", "money", "⚖"),
 ("a_shop", "trade", "♦"), ("a_auction", "trade", "☛"), ("a_myshop", "trade", "☖"), ("a_offers", "trade", "✶"), ("a_weekly", "trade", "☀"),
 ("a_leftover", "trade", "♲"), ("a_watch", "trade", "★"), ("a_heads", "trade", "☺"), ("a_order", "trade", "✍"), ("a_contract", "trade", "✒"),
 ("a_board", "trade", "☰"), ("a_company", "trade", "♚"), ("a_trade", "trade", "⇋"), ("a_showcase", "trade", "▣"),
 ("a_friends", "community", "☺"), ("a_mail", "community", "✉"), ("a_chat", "community", "✆"), ("a_ignore", "community", "⊘"),
 ("a_profile", "community", "♟"), ("a_discord", "community", "☏"), ("a_team", "community", "☗"), ("a_carry", "community", "⇡"),
 ("a_police", "community", "⚠"), ("a_jail", "community", "▥"), ("a_wanted", "community", "◎"), ("a_bounty", "community", "✛"),
 ("a_appeal", "community", "⚖"),
 ("a_tasks", "events", "☑"), ("a_calendar", "events", "☼"), ("a_streak", "events", "ϟ"), ("a_season", "events", "❄"), ("a_crates", "events", "❒"),
 ("a_lotto", "events", "♣"), ("a_vote", "events", "✔"), ("a_election", "events", "♔"), ("a_contest", "events", "✿"), ("a_arena", "events", "⚔"), ("a_dungeon", "events", "⚙"), ("a_emergency", "events", "⚠"), ("a_daily", "events", "➀"), ("a_cargo", "events", "⇶"), ("a_paths", "profile", "⇅"), ("a_review", "profile", "✦"),
 ("a_parkour", "events", "↟"), ("a_monthboss", "events", "♛"), ("a_caravan", "events", "♞"), ("a_nighttrain", "events", "☾"), ("a_exam", "money", "★"), ("a_partner", "money", "⇄"), ("a_event", "events", "✸"), ("a_project", "events", "⚑"), ("a_gangwar", "events", "☠"), ("a_leaderboard", "events", "♕"),
 ("a_achievements", "profile", "✮"), ("a_titles", "profile", "❦"), ("a_rankup", "profile", "⬆"), ("a_playtime", "profile", "◷"), ("a_sit", "profile", "⚲"),
 ("a_mount", "profile", "♞"),
 ("a_donate", "donate", "❤"), ("a_cosmetic", "donate", "❀"),
 ("a_faq", "help", "?"), ("a_support", "help", "☎"), ("a_commands", "help", "⌘"), ("a_rules", "help", "☰"), ("a_guide", "help", "✎"),
 ("a_news", "help", "✶"), ("a_tips", "help", "✧"), ("a_link", "help", "↗"),
 ("a_theme", "settings", "◐"), ("a_color", "settings", "●"), ("a_image", "settings", "▧"), ("a_anim", "settings", "✺"), ("a_hud", "settings", "▤"),
 ("a_price", "settings", "¤"), ("a_sidebar", "settings", "▥"), ("a_voice", "settings", "♪"),
 ("a_inv", "team", "▤"), ("a_notes", "team", "✎"), ("a_heal", "team", "✚"), ("a_mute", "team", "⊘"), ("a_kick", "team", "⏏"), ("a_ban", "team", "⊗"),
 ("a_tickets", "team", "✉"), ("a_voucher", "team", "✂"), ("a_build", "team", "⚒"), ("a_fly", "team", "➶"), ("a_edit", "team", "✂"),
 ("a_undo", "team", "↶"), ("a_redo", "team", "↷"), ("a_copy", "team", "❐"), ("a_history", "team", "◴"), ("a_inspect", "team", "⊙"),
 ("a_settings", "admin", "⚙"), ("a_ranks", "admin", "♛"), ("a_money", "admin", "⛃"), ("a_restart", "admin", "⟳"), ("a_lag", "admin", "⌁"),
 ("a_maintenance", "admin", "⚠"), ("a_reset", "admin", "☢"), ("a_reload", "admin", "⟲"), ("a_updates", "admin", "⬆"), ("a_function", "admin", "ƒ"),
 ("a_rail", "travel", "☍"), ("a_freight", "money", "⇲"), ("a_tmap", "money", "✜"), ("a_loan", "money", "⟲"), ("a_mentor", "community", "☘"),
 ("a_guestbook", "plot", "✍"), ("a_neighbors", "plot", "⌂"), ("a_paper", "help", "▤"), ("a_museum", "events", "♖"), ("a_festival", "events", "✺"),
 ("a_firmorders", "trade", "⚒"), ("a_stats", "trade", "↗"), ("a_report", "community", "⚑"), ("a_checklist", "admin", "☑"),
 ("a_savings", "money", "◷"), ("a_bids", "trade", "⚖"), ("a_supply", "trade", "⇄"), ("a_beautify", "plot", "✦"),
 ("a_earnings", "admin", "∑"), ("a_office", "trade", "⚙"), ("a_firmlog", "trade", "▤"),
 ("a_tour", "travel", "◉"), ("a_setup", "admin", "✔"), ("a_perf", "settings", "⚡"), ("a_simple", "settings", "☰"),
 ("a_corridor", "travel", "⇹"), ("a_fare", "travel", "✂"), ("a_ship", "travel", "✈"), ("a_district", "plot", "♜"), ("a_machines", "plot", "⚙"),
 ("a_gallery", "events", "❖"),
 ("a_backup", "admin", "⛁"), ("a_insight", "team", "◎"),
 ("a_collect", "start", "⇩"), ("a_now", "start", "✧"), ("a_waypoint", "start", "➤"), ("a_questweek", "events", "★"), ("a_chronicle", "profile", "❧"),
 ("a_thanks", "community", "♥"), ("a_quiet", "community", "☾"), ("a_bug", "help", "✱"), ("a_alarm", "team", "☎"), ("a_handover", "team", "⇆"),
 ("a_wheel", "settings", "✾"), ("a_sound", "settings", "♫"), ("a_compact", "settings", "◱"),
 ("a_receipt", "money", "≡"), ("a_market", "trade", "☂"), ("a_plans", "trade", "✎"), ("a_shoplist", "trade", "☑"), ("a_stamp", "trade", "✪"),
 ("a_wish", "trade", "♡"), ("a_fund", "community", "⚒"),
 ("a_line", "events", "♒"), ("a_club", "community", "⚑"), ("a_playerquest", "community", "✎"), ("a_library", "community", "BUCH"), ("a_radio", "community", "♫"), ("a_handbook", "help", "BUCH"), ("a_figures", "team", "♟"),
 ("a_road", "plot", "⇶"), ("a_garden", "plot", "❀"), ("a_diary", "plot", "◨"), ("a_colors", "plot", "◐"), ("a_power", "plot", "⚡"), ("a_factory", "plot", "⚙"), ("a_kit", "travel", "⌂"), ("a_fault", "travel", "⚠"), ("a_airfreight", "money", "✈"), ("a_load", "team", "◷"),
 ("a_stop", "admin", "✕"), ("a_add", "team", "✚"), ("a_info", "help", "ℹ"), ("a_list", "help", "☰"),
]
# Zuordnung: erst zwei Wörter, dann Verb (zweites Wort), dann erstes Wort, dann Knopf-Typ.
TWO = {
 "schatzkarte arten": "a_tmap", "firma auftraege": "a_firmorders", "laden statistik": "a_stats", "lag verlauf": "a_history",
 "leitfaden auswertung": "a_insight",
 "gs grenzen": "a_border", "gs rechte": "a_rights", "gs verkaufen": "a_sell", "gs liste": "a_list", "gs setzen": "a_add",
 "finanzen schuldner": "a_list", "finanzen einzahlen": "a_deposit", "finanzen urlaub": "a_calendar", "finanzen dauerauftrag": "a_pay",
 "job auftraege": "a_tasks", "laden meine": "a_myshop", "laden hilfe": "a_faq", "ah abholen": "a_withdraw", "ah verkaufen": "a_sell",
 "news verwalten": "a_notes", "news umschalten": "a_news", "wirtschaft bericht": "a_economy", "rangliste tafel": "a_leaderboard",
 "kopfgeld handschellen": "a_jail", "kopfgeld info": "a_info", "haus home": "a_home", "haus kaufen": "a_shop", "haus verkaufen": "a_sell",
 "steamland farm": "a_farm", "steamland info": "a_info", "steamland reload": "a_reload", "steamland markt_reset": "a_reset",
 "steamland arena_reset": "a_reset", "steamland rezepte": "a_list", "steamland wochenware_neu": "a_weekly", "neustart status": "a_info",
 "wartung status": "a_info", "co inspect": "a_inspect", "co lookup": "a_history", "co rollback": "a_undo", "co restore": "a_redo",
 "firma buero": "a_office", "galerie platz": "a_gallery", "notfall ort": "a_emergency", "notfall weg": "a_emergency", "notfall start": "a_emergency", "zugladung start": "a_cargo", "dungeon stopp": "a_stop", "rundfahrt einrichten": "a_tour", "discord trennen": "a_stop", "firma auszug": "a_firmlog", "ftbranks reload": "a_reload", "geld geben": "a_money", "titel geben": "a_titles", "sonderangebote verwalten": "a_notes",
 "gefaengnis besuchen": "a_visit", "gefaengnis liste": "a_list", "gefaengnis frei": "a_stop", "einspruch liste": "a_list",
 "stadtkasse spenden": "a_donate", "stadtkasse auszahlen": "a_withdraw", "mietvertrag liste": "a_list", "freunde anfragen": "a_add",
 "discord verknuepfen": "a_discord", "vote test": "a_vote", "spender danke": "a_donate", "pvp anstellen": "a_add",
 "gutschein verwalten": "a_voucher", "vertrag admin": "a_contract", "mietvertrag admin": "a_rent", "schem list": "a_list", "schem load": "a_copy",
}
VERBS = {
 "a_stop": ["abbrechen", "stopp", "stop", "loeschen", "verlassen", "aus", "zu", "nehmen", "remove", "aufgeben", "ende", "entfernen"],
 "a_add": ["neu", "start", "erstellen", "gruenden", "setzen", "anbieten", "add", "an", "offen", "aufbauen", "punkt", "kandidieren",
           "teilnehmen", "beitreten", "ausschreiben", "erhoehen", "ziel", "ziehen", "biete", "suche"],
}
ONE = {
 "kassenbons": "a_receipt", "wochenmarkt": "a_market", "bauplanboerse": "a_plans", "einkaufsliste": "a_shoplist", "stempeljagd": "a_stamp",
 "monatsboss": "a_monthboss", "monatsboss start": "a_monthboss", "monatsboss stopp": "a_monthboss", "karawane": "a_caravan", "karawane stopp": "a_caravan", "nachtzug": "a_nighttrain", "nachtzug stopp": "a_nighttrain", "meisterpruefung": "a_exam", "partnerauftrag": "a_partner",
 "linie": "a_line", "vereine": "a_club", "spielerquest": "a_playerquest", "bibliothek": "a_library", "stadtradio": "a_radio", "handbuch": "a_handbook", "figuren": "a_figures",
 "strassen": "a_road", "garten": "a_garden", "bautagebuch": "a_diary", "farben": "a_colors", "strom": "a_power", "fuehrung": "a_factory", "bahnhof baukasten": "a_kit", "stoerungen": "a_fault", "luftfracht": "a_airfreight", "leistungsbericht": "a_load",
 "wuensche": "a_wish", "sammelkasse": "a_fund",
 "abholen": "a_collect", "lohnt": "a_now", "wegweiser": "a_waypoint", "questwoche": "a_questweek", "chronik": "a_chronicle", "danke": "a_thanks",
 "ruhe": "a_quiet", "fehler": "a_bug", "notfallkarte": "a_alarm", "uebergabe": "a_handover", "quests": "a_guide",
 "dungeon": "a_dungeon", "notfall": "a_emergency", "tageswettbewerb": "a_daily", "zugladung": "a_cargo", "spezialisierung": "a_paths", "rueckblick": "a_review", "bahnhof": "a_rail", "bahntrasse": "a_corridor", "fahrkarte": "a_fare", "luftschiff": "a_ship", "viertel": "a_district", "maschinen": "a_machines", "galerie": "a_gallery", "gueterbahnhof": "a_freight", "kredit": "a_loan", "festgeld": "a_savings", "auktion": "a_bids", "liefervertrag": "a_supply", "verschoenern": "a_beautify", "verdienst": "a_earnings", "pate": "a_mentor", "gaestebuch": "a_guestbook", "nachbarn": "a_neighbors",
 "zeitung": "a_paper", "rundfahrt": "a_tour", "einrichtung": "a_setup", "museum": "a_museum", "stadtfest": "a_festival", "melden": "a_report", "testliste": "a_checklist", "datensicherung": "a_backup",
 "termine": "a_calendar", "kontoauszug": "a_stats", "zurueckgekehrt": "a_news",
 "spawn": "a_spawn", "home": "a_home", "sethome": "a_sethome", "listhomes": "a_list", "warps": "a_warp", "rtp": "a_rtp", "back": "a_back",
 "zurueck": "a_back", "tpa": "a_tp", "tpahere": "a_tp", "tp": "a_tp", "besuchen": "a_visit", "besucher": "a_visit", "farmwelt": "a_farm",
 "farmnether": "a_nether", "adresse": "a_address", "adressbuch": "a_address", "stadt": "a_cityfund", "woher": "a_travel",
 "gs": "a_plot", "gsmarkt": "a_sell", "gsverkaufen": "a_sell", "bauplaene": "a_blueprint", "vermieten": "a_rent", "mietvertrag": "a_rent",
 "bereich": "a_area", "haus": "a_house", "kosten": "a_costs", "finanzen": "a_finance",
 "bank": "a_bank", "einzahlen": "a_deposit", "abheben": "a_withdraw", "pay": "a_pay", "baltop": "a_top", "verkaufen": "a_sellall",
 "wirtschaft": "a_economy", "schatzkarte": "a_treasure", "job": "a_job", "stadtkasse": "a_cityfund",
 "shop": "a_shop", "ah": "a_auction", "laden": "a_myshop", "laeden": "a_shop", "sonderangebote": "a_offers", "wochenware": "a_weekly",
 "restposten": "a_leftover", "merkliste": "a_watch", "koepfe": "a_heads", "auftrag": "a_order", "vertrag": "a_contract",
 "vertraege": "a_contract", "brett": "a_board", "firma": "a_company", "handel": "a_trade", "schaufenster": "a_showcase", "ladenlokal": "a_showcase",
 "trigger": "a_shop",
 "freunde": "a_friends", "freund": "a_friends", "post": "a_mail", "nachrichten": "a_mail", "kanal": "a_chat", "l": "a_chat", "msg": "a_chat",
 "ignorieren": "a_ignore", "profil": "a_profile", "discord": "a_discord", "ftbteams": "a_team", "tragen": "a_carry", "absetzen": "a_carry",
 "geworben": "a_friends", "fahndung": "a_wanted", "kopfgeld": "a_bounty", "gefaengnis": "a_jail", "stellen": "a_police", "strafe": "a_police",
 "kaution": "a_pay", "verwarnungen": "a_maintenance", "verwarnen": "a_maintenance", "einspruch": "a_appeal",
 "aufgaben": "a_tasks", "kalender": "a_calendar", "serie": "a_streak", "saison": "a_season", "kisten": "a_crates", "lotto": "a_lotto",
 "vote": "a_vote", "wahl": "a_election", "wettbewerb": "a_contest", "arena": "a_arena", "pvp": "a_arena", "parkour": "a_parkour",
 "event": "a_event", "projekt": "a_project", "bandenkrieg": "a_gangwar", "rangliste": "a_leaderboard",
 "erfolge": "a_achievements", "titel": "a_titles", "aufstieg": "a_rankup", "spielzeit": "a_playtime", "sit": "a_sit", "reittier": "a_mount",
 "spenden": "a_donate", "spender": "a_donate", "cosmetics": "a_cosmetic", "kosmetik": "a_cosmetic", "gutschein": "a_voucher",
 "faq": "a_faq", "support": "a_support", "befehle": "a_commands", "hilfe": "a_faq", "regeln": "a_rules", "leitfaden": "a_guide",
 "news": "a_news", "tipps": "a_tips", "sidebar": "a_sidebar",
 "invsee": "a_inv", "notizen": "a_notes", "notiz": "a_notes", "heal": "a_heal", "mute": "a_mute", "unmute": "a_mute", "kick": "a_kick",
 "ban": "a_ban", "tickets": "a_tickets", "baumodus": "a_build", "fly": "a_fly", "wand": "a_edit", "set": "a_edit", "replace": "a_edit",
 "undo": "a_undo", "redo": "a_redo", "copy": "a_copy", "paste": "a_copy", "schem": "a_blueprint", "sel": "a_edit", "co": "a_history",
 "kreativschutz": "a_build", "setworldspawn": "a_spawn",
 "einstellungen": "a_settings", "modeinstellungen": "a_settings", "ftbranks": "a_ranks", "geld": "a_money", "neustart": "a_restart",
 "lag": "a_lag", "wartung": "a_maintenance", "modupdates": "a_updates", "steamland": "a_settings", "function": "a_function",
}
TYPES = {"wheel": "a_wheel", "sounds": "a_sound", "theme:compact": "a_compact", "perf": "a_perf", "simplemenu": "a_simple", "theme:#": "a_color", "theme:bgpick": "a_image", "theme:uianim": "a_anim", "theme:pricetip": "a_price", "theme:reset": "a_color",
         "theme": "a_theme", "hudsettings": "a_hud", "voicesettings": "a_voice", "url": "a_link", "advancements": "a_achievements",
         "chat": "a_chat", "close": "a_stop"}

def hexrgb(h): return tuple(int(h[i:i+2], 16) for i in (1, 3, 5))
def mix(a, b, t): return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))
N = 64
S = 4
R = N * S

def grad(top, bot):
    g = Image.new('RGBA', (R, R))
    gd = ImageDraw.Draw(g)
    for y in range(R):
        gd.line([(0, y), (R, y)], fill=mix(top, bot, y / R) + (255,))
    return g

def book(size, fill):
    """Aufgeschlagenes Buch mit Lesezeichen (gibt es in keiner Schrift einfarbig)."""
    img = Image.new('RGBA', (R, R), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    w, h, c = size * 0.56, size * 0.40, R / 2
    lift = size * 0.10
    clear = (0, 0, 0, 0)
    for side in (-1, 1):
        page = [(c, c - h + lift), (c + side * w * 0.45, c - h - lift * 0.35), (c + side * w, c - h + lift * 0.4),
                (c + side * w, c + h - lift * 0.6), (c + side * w * 0.45, c + h - lift * 1.3), (c, c + h)]
        d.polygon(page, fill=fill)
        for n in range(3):  # Textzeilen
            y = c - h * 0.42 + n * h * 0.44
            a, b = c + side * w * 0.24, c + side * w * 0.80
            d.line([(a, y - lift * 0.15), (b, y - lift * 0.1)], fill=clear, width=max(1, int(size * 0.055)))
    d.line([(c, c - h + lift * 0.6), (c, c + h)], fill=clear, width=max(1, int(size * 0.07)))
    return img

def glyph_layer(glyph, size, fill, bold=False, max_frac=0.62):
    if glyph == "BUCH":
        return book(size, fill)
    img = Image.new('RGBA', (R, R), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    font = ImageFont.truetype(F if (bold or glyph == "?") else FR, size)
    bb = d.textbbox((0, 0), glyph, font=font)
    gw, gh = bb[2] - bb[0], bb[3] - bb[1]
    lim = R * max_frac
    if max(gw, gh) > lim:
        size = int(size * lim / max(gw, gh))
        font = ImageFont.truetype(F if (bold or glyph == "?") else FR, size)
        bb = d.textbbox((0, 0), glyph, font=font)
        gw, gh = bb[2] - bb[0], bb[3] - bb[1]
    x = (R - gw) / 2 - bb[0]
    y = (R - gh) / 2 - bb[1]
    d.text((x, y), glyph, font=font, fill=fill)
    return img

def shadow(layer, dx, dy, blur, color):
    """Weicher Schatten der Form von layer, verschoben um dx/dy, Farbe (r, g, b, a)."""
    a = layer.split()[3].point(lambda v: v * color[3] // 255)
    sh = Image.new('RGBA', (R, R), (0, 0, 0, 0))
    sh.paste(Image.new('RGBA', (R, R), color[:3] + (255,)), (int(dx), int(dy)), a)
    return sh.filter(ImageFilter.GaussianBlur(blur))

def mask_round(m, radius):
    mk = Image.new('L', (R, R), 0)
    ImageDraw.Draw(mk).rounded_rectangle([m, m, R - m - 1, R - m - 1], radius=radius, fill=255)
    return mk

def style_messing(color, glyph, main):
    c = hexrgb(color)
    img = Image.new('RGBA', (R, R), (0, 0, 0, 0))
    m = 2 * S
    mk = mask_round(m, 14 * S)
    img.paste(grad(mix(c, (255, 255, 255), 0.22), mix(c, (0, 0, 0), 0.28)), (0, 0), mk)
    d = ImageDraw.Draw(img)
    brass = (214, 170, 84) if main else (190, 160, 110)
    d.rounded_rectangle([m, m, R - m - 1, R - m - 1], radius=14 * S, outline=brass + (255,), width=int(3.2 * S))
    d.rounded_rectangle([m + 4 * S, m + 4 * S, R - m - 1 - 4 * S, R - m - 1 - 4 * S], radius=10 * S, outline=(255, 255, 255, 45), width=S)
    gl = glyph_layer(glyph, int((38 if main else 34) * S), (255, 247, 228, 255))
    img = Image.alpha_composite(img, shadow(gl, 2.4 * S, 2.8 * S, 1.2 * S, (30, 20, 10, 150)))
    return Image.alpha_composite(img, gl)

def style_weich(color, glyph, main):
    c = mix(hexrgb(color), (255, 255, 255), 0.12)
    img = Image.new('RGBA', (R, R), (0, 0, 0, 0))
    m = 4 * S
    mk = mask_round(m, 22 * S)
    # weicher Schatten unter der Kachel
    sh = Image.new('RGBA', (R, R), (0, 0, 0, 0))
    ImageDraw.Draw(sh).rounded_rectangle([m, m + 3 * S, R - m - 1, R - m - 1 + 2 * S], radius=22 * S, fill=(0, 0, 0, 90))
    img = Image.alpha_composite(img, sh.filter(ImageFilter.GaussianBlur(3 * S)))
    tile = Image.new('RGBA', (R, R), (0, 0, 0, 0))
    tile.paste(grad(mix(c, (255, 255, 255), 0.30), mix(c, (0, 0, 0), 0.12)), (0, 0), mk)
    # Glanz oben
    gloss = Image.new('RGBA', (R, R), (0, 0, 0, 0))
    ImageDraw.Draw(gloss).ellipse([m - 8 * S, m - 30 * S, R - m + 8 * S, R * 0.48], fill=(255, 255, 255, 46))
    gm = Image.new('L', (R, R), 0)
    gm.paste(mk, (0, 0))
    tile = Image.alpha_composite(tile, Image.composite(gloss, Image.new('RGBA', (R, R), (0, 0, 0, 0)), gm))
    d = ImageDraw.Draw(tile)
    d.rounded_rectangle([m, m, R - m - 1, R - m - 1], radius=22 * S, outline=(255, 255, 255, 70), width=int(1.5 * S))
    img = Image.alpha_composite(img, tile)
    gl = glyph_layer(glyph, int((34 if main else 31) * S), (255, 255, 255, 255), max_frac=0.56)
    img = Image.alpha_composite(img, shadow(gl, 0, 1.6 * S, 2 * S, (0, 0, 0, 80)))
    return Image.alpha_composite(img, gl)

def style_gold(color, glyph, main):
    c = hexrgb(color)
    img = Image.new('RGBA', (R, R), (0, 0, 0, 0))
    m = 3 * S
    mk = mask_round(m, 18 * S)
    img.paste(grad((255, 226, 140), (178, 122, 34)), (0, 0), mk)
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([m, m, R - m - 1, R - m - 1], radius=18 * S, outline=(120, 78, 18, 255), width=int(2.5 * S))
    d.rounded_rectangle([m + 5 * S, m + 5 * S, R - m - 1 - 5 * S, R - m - 1 - 5 * S], radius=13 * S, outline=c + (230,), width=int(2 * S))
    gloss = Image.new('RGBA', (R, R), (0, 0, 0, 0))
    ImageDraw.Draw(gloss).polygon([(0, 0), (R * 0.62, 0), (0, R * 0.62)], fill=(255, 255, 255, 50))
    img = Image.alpha_composite(img, Image.composite(gloss, Image.new('RGBA', (R, R), (0, 0, 0, 0)), mk))
    gl = glyph_layer(glyph, int((33 if main else 30) * S), (92, 52, 8, 255), bold=True, max_frac=0.52)
    img = Image.alpha_composite(img, shadow(gl, 0, 1.5 * S, 0.8 * S, (255, 240, 190, 160)))
    return Image.alpha_composite(img, gl)

def style_neon(color, glyph, main):
    c = mix(hexrgb(color), (255, 255, 255), 0.25)
    img = Image.new('RGBA', (R, R), (0, 0, 0, 0))
    m = 4 * S
    mk = mask_round(m, 16 * S)
    img.paste(grad((26, 24, 38), (12, 12, 20)), (0, 0), mk)
    ring = Image.new('RGBA', (R, R), (0, 0, 0, 0))
    ImageDraw.Draw(ring).rounded_rectangle([m + 2 * S, m + 2 * S, R - m - 3 * S, R - m - 3 * S], radius=14 * S, outline=c + (255,), width=int(2 * S))
    img = Image.alpha_composite(img, ring.filter(ImageFilter.GaussianBlur(3 * S)))
    img = Image.alpha_composite(img, ring)
    gl = glyph_layer(glyph, int((32 if main else 30) * S), c + (255,), max_frac=0.5)
    img = Image.alpha_composite(img, gl.filter(ImageFilter.GaussianBlur(4 * S)))
    img = Image.alpha_composite(img, gl.filter(ImageFilter.GaussianBlur(1.5 * S)))
    core = glyph_layer(glyph, int((32 if main else 30) * S), mix(c, (255, 255, 255), 0.6) + (255,), max_frac=0.5)
    return Image.alpha_composite(img, core)

STYLES = {"weich": style_weich, "messing": style_messing, "gold": style_gold, "neon": style_neon}

def all_icons():
    for id_, name, color, g in SPEC:
        yield id_, name, color, g, '_' not in id_
    for id_, cat, g in ACTIONS:
        yield id_, id_[2:], C[cat], g, False

def preview(path, folder, items):
    cols = 12
    cell = 92
    rows = (len(items) + cols - 1) // cols
    sheet = Image.new('RGB', (cols * cell, rows * cell), (27, 32, 45))
    sd = ImageDraw.Draw(sheet)
    lf = ImageFont.truetype(FR, 10)
    for i, (id_, name) in enumerate(items):
        im = Image.open(f"{folder}/{id_}.png")
        cx = (i % cols) * cell
        cy = (i // cols) * cell
        sheet.paste(im, (cx + 14, cy + 4), im)
        label = name[:16]
        tw = sd.textlength(label, font=lf)
        sd.text((cx + (cell - tw) / 2, cy + 74), label, font=lf, fill=(230, 230, 230))
    sheet.save(path)

if __name__ == '__main__':
    root = sys.argv[1]
    icons = list(all_icons())
    for style, fn in STYLES.items():
        folder = f"{root}/textures/gui/icons/{style}"
        os.makedirs(folder, exist_ok=True)
        for id_, name, color, g, main in icons:
            fn(color, g, main).resize((N, N), Image.LANCZOS).save(f"{folder}/{id_}.png")
        preview(f"{root}/../../../../../preview-{style}.png", folder, [(i[0], i[1]) for i in icons])
    rules = {"two": TWO, "verbs": VERBS, "one": ONE, "types": TYPES}
    with open(f"{root}/action_icons.json", "w", encoding="utf-8") as f:
        json.dump(rules, f, ensure_ascii=False, indent=1)
    print(len(icons), "Icons ×", len(STYLES), "Stile")
