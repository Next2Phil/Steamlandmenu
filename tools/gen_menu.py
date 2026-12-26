#!/usr/bin/env python3
"""Erzeugt den Menü-Inhalt auf Deutsch und Englisch aus einer gemeinsamen Quelle.

Aufruf (im Projektordner):
    python3 tools/gen_menu.py src/main/resources/assets/citybuildmenu/default_menu.json \
        src/main/resources/assets/citybuildmenu/default_menu_en.json

Aufbau: build() beschreibt alle Knöpfe, restructure() ordnet sie in die aufklappbaren Hauptpunkte
der Seitenleiste ein. Längere Texte (Regeln, Welten, Arena …) stehen in menu_texts.json."""
import json
import sys

import menu_tips

TEXTS = json.load(open(__file__.replace('gen_menu.py', 'menu_texts.json'), encoding='utf-8'))
LANG = 'de'


def plain(s):
    """Name ohne Farbcodes und Symbole, als feste Kennung."""
    import re as _re
    return _re.sub(r"&[0-9a-fk-or]", "", s).strip()


def L(de, en):
    return de if LANG == 'de' else en


def B(de, en, value, icon="", tip_de="", tip_en="", type="command", confirm=False):
    b = {"label": L(de, en), "type": type, "value": value, "icon": icon, "tooltip": L(tip_de, tip_en)}
    if confirm:
        b["confirm"] = True
    return b


def C(de, en, value, icon="", tip_de="", tip_en=""):
    """Knopf mit Eingabe: öffnet ein Eingabe-Fenster, sonst wird der Befehl in den Chat geschrieben."""
    if value in forms():
        tpl, fields = forms()[value]
        b = B(de.rstrip('.').rstrip('…').rstrip(), en.rstrip('.').rstrip('…').rstrip(), tpl, icon, tip_de, tip_en, type="form")
        b["label"] = b["label"] + "…"
        b["fields"] = fields
        return b
    return B(de, en, value, icon, tip_de, tip_en, type="chat")


# ---------------------------------------------------------------- Eingabe-Fenster statt Chat
def f(k, de, en, t="text", opt=False, d="", h_de="", h_en="", o=None, q=False):
    x = {"k": k, "l": L(de, en), "t": t, "d": d, "h": L(h_de, h_en)}
    if opt:
        x["opt"] = True
    if q:
        x["q"] = True
    if o:
        x["o"] = o
    return x


def SP(k="spieler"):
    return f(k, "Spieler", "Player", "player", h_de="Name (▼ = Spieler online)", h_en="Name (▼ = online players)")


def NUM(k, de, en, d="", opt=False, h_de="", h_en=""):
    return f(k, de, en, "number", opt=opt, d=d, h_de=h_de, h_en=h_en)


def TXT(k, de, en, opt=False, h_de="", h_en=""):
    return f(k, de, en, "text", opt=opt, h_de=h_de, h_en=h_en)


RANKS = ["mod", "architekt", "unterstuetzer", "ordensschwester", "discord", "admin", "inhaber"]


def forms():
    """Befehl (mit {feld}) und Eingabefelder für jeden Knopf mit Eingabe."""
    co = lambda: [f("u", "Spieler", "Player", "player", opt=True, h_de="leer = alle", h_en="empty = everyone"),
                  f("t", "Zeitraum", "Time", "word", d="1d", h_de="z. B. 30m, 6h, 2d", h_en="e.g. 30m, 6h, 2d"),
                  NUM("r", "Radius (Blöcke)", "Radius (blocks)", d="10")]
    return {
        "/support ": ("support {text}", [TXT("text", "Worum geht es?", "What is it about?", h_de="Dein Standort wird mitgeschickt", h_en="Your location is sent along")]),
        "/sethome ": ("sethome {name}", [f("name", "Name des Zuhauses", "Home name", "word")]),
        "/home ": ("home {name}", [f("name", "Name des Zuhauses", "Home name", "word")]),
        "/tpa ": ("tpa {spieler}", [SP()]),
        "/tpahere ": ("tpahere {spieler}", [SP()]),
        "/besuchen ": ("besuchen {spieler}", [SP()]),
        "/ftbteams party create ": ("ftbteams party create {name}", [f("name", "Team-Name", "Team name", "word")]),
        "/ftbteams party invite ": ("ftbteams party invite {spieler}", [SP()]),
        "/vermieten ": ("vermieten {spieler} {miete} {tage}", [SP(), NUM("miete", "Miete pro Tag (Spurs)", "Rent per day (spurs)"), NUM("tage", "Tage", "Days", d="7")]),
        "/abheben ": ("abheben {betrag}", [NUM("betrag", "Betrag (Spurs)", "Amount (spurs)")]),
        "/pay ": ("pay {spieler} {betrag}", [SP(), NUM("betrag", "Betrag (Spurs)", "Amount (spurs)")]),
        "/pay %player% ": ("pay %player% {betrag}", [NUM("betrag", "Betrag (Spurs)", "Amount (spurs)")]),
        "/stadtkasse spenden ": ("stadtkasse spenden {betrag}", [NUM("betrag", "Betrag (Spurs)", "Amount (spurs)")]),
        "/handel ": ("handel {text}", [TXT("text", "Nachricht im Handelschat", "Message in the trade chat", h_de="z. B. Verkaufe 64 Eisen für 300", h_en="e.g. Selling 64 iron for 300")]),
        "/ah verkaufen ": ("ah verkaufen {preis}", [NUM("preis", "Preis (Spurs)", "Price (spurs)", h_de="Das Item in deiner Hand wird angeboten", h_en="The item in your hand is listed")]),
        "/merkliste ": ("merkliste {preis}", [NUM("preis", "Höchstpreis (Spurs)", "Max price (spurs)", h_de="Item in der Hand wird beobachtet", h_en="Item in your hand is watched")]),
        "/post senden ": ("post senden {spieler} {betrag} {nachricht}", [SP(), NUM("betrag", "Geld dazu (Spurs)", "Money (spurs)", d="0"), TXT("nachricht", "Nachricht", "Message", opt=True)]),
        "/post senden %player% ": ("post senden %player% {betrag} {nachricht}", [NUM("betrag", "Geld dazu (Spurs)", "Money (spurs)", d="0"), TXT("nachricht", "Nachricht", "Message", opt=True)]),
        "/laden setzen ": ("laden setzen {name} {beschreibung}", [f("name", "Name des Ladens", "Shop name", q=True), TXT("beschreibung", "Was gibt es dort?", "What do you sell?")]),
        "/auftrag erstellen ": ("auftrag erstellen {menge} {belohnung} {stunden}", [NUM("menge", "Menge", "Amount", h_de="Item in der Hand = gesuchte Ware", h_en="Item in your hand = wanted goods"), NUM("belohnung", "Belohnung (Spurs)", "Reward (spurs)"), NUM("stunden", "Laufzeit (Stunden)", "Duration (hours)", opt=True)]),
        "/vertrag anbieten ": ("vertrag anbieten {spieler} {betrag} {stunden} {strafe} {aufgabe}", [SP(), NUM("betrag", "Lohn (Spurs)", "Pay (spurs)"), NUM("stunden", "Frist (Stunden)", "Deadline (hours)", d="24"), NUM("strafe", "Vertragsstrafe (0 = keine)", "Penalty (0 = none)", d="0"), TXT("aufgabe", "Aufgabe", "Task")]),
        "/vertrag anbieten %player% ": ("vertrag anbieten %player% {betrag} {stunden} {strafe} {aufgabe}", [NUM("betrag", "Lohn (Spurs)", "Pay (spurs)"), NUM("stunden", "Frist (Stunden)", "Deadline (hours)", d="24"), NUM("strafe", "Vertragsstrafe (0 = keine)", "Penalty (0 = none)", d="0"), TXT("aufgabe", "Aufgabe", "Task")]),
        "/brett biete ": ("brett biete {preis} {text}", [NUM("preis", "Preis (Spurs)", "Price (spurs)", h_de="0 = Verhandlungssache", h_en="0 = negotiable"), TXT("text", "Was bietest du?", "What do you offer?")]),
        "/brett suche ": ("brett suche {preis} {text}", [NUM("preis", "Preis (Spurs)", "Price (spurs)", h_de="0 = Verhandlungssache", h_en="0 = negotiable"), TXT("text", "Was suchst du?", "What are you looking for?")]),
        "/brett auftrag ": ("brett auftrag {preis} {text}", [NUM("preis", "Lohn (Spurs)", "Pay (spurs)"), TXT("text", "Was soll gemacht werden?", "What needs doing?")]),
        "/firma gruenden ": ("firma gruenden {name} {kuerzel}", [f("name", "Firmenname", "Company name", q=True), f("kuerzel", "Kürzel (2–4 Zeichen)", "Tag (2–4 chars)", "word")]),
        "/wahl kandidieren ": ("wahl kandidieren {slogan}", [TXT("slogan", "Dein Wahlspruch", "Your slogan")]),
        "/freund ": ("freund {spieler}", [SP()]),
        "/geworben ": ("geworben {spieler}", [SP()]),
        "/l ": ("l {text}", [TXT("text", "Nachricht (nur in der Nähe)", "Message (nearby only)")]),
        "/kopfgeld abgeben ": ("kopfgeld abgeben {spieler}", [SP()]),
        "/kopfgeld erhoehen ": ("kopfgeld erhoehen {spieler} {spurs}", [SP(), NUM("spurs", "Um wie viel (Spurs)", "By how much (spurs)")]),
        "/msg %player% ": ("msg %player% {text}", [TXT("text", "Nachricht", "Message")]),
        # Team & Admin
        "verwarnen": ("verwarnen {spieler} {grund}", [SP(), TXT("grund", "Grund", "Reason")]),
        "verwarnen%": ("verwarnen %player% {grund}", [TXT("grund", "Grund", "Reason")]),
        "notiz%": ("notiz %player% {text}", [TXT("text", "Notiz (nur fürs Team)", "Note (team only)")]),
        "gefaengnis%": ("gefaengnis %player% {minuten} {grund}", [NUM("minuten", "Minuten", "Minutes", d="30"), TXT("grund", "Grund", "Reason", opt=True)]),
        "fahndung%": ("fahndung ausschreiben %player% {kopfgeld} {grund}", [NUM("kopfgeld", "Kopfgeld (Spurs)", "Bounty (spurs)", d="0"), TXT("grund", "Grund", "Reason", opt=True)]),
        "fahndung aufheben": ("fahndung aufheben {spieler}", [SP()]),
        "kick%": ("kick %player% {grund}", [TXT("grund", "Grund", "Reason", opt=True)]),
        "ban%": ("ban %player% {grund}", [TXT("grund", "Grund", "Reason")]),
        "coplayer%": ("co lookup u:%player% t:{t}", [f("t", "Zeitraum", "Time", "word", d="1d", h_de="z. B. 30m, 6h, 2d", h_en="e.g. 30m, 6h, 2d")]),
        "co lookup": ("co lookup u:{u} t:{t} r:{r}", co()),
        "co rollback": ("co rollback u:{u} t:{t} r:{r}", co()),
        "co restore": ("co restore u:{u} t:{t} r:{r}", co()),
        "//set": ("//set {block}", [f("block", "Block", "Block", "word", h_de="z. B. stone oder create:brass_block", h_en="e.g. stone or create:brass_block")]),
        "//replace": ("//replace {von} {zu}", [f("von", "Ersetzen", "Replace", "word"), f("zu", "durch", "with", "word")]),
        "//schem load": ("//schem load {name}", [f("name", "Schematic-Name", "Schematic name", "word")]),
        "geld geben": ("geld geben {spieler} {betrag}", [SP(), NUM("betrag", "Betrag (Spurs)", "Amount (spurs)")]),
        "titel geben": ("titel geben {spieler} {titel}", [SP(), TXT("titel", "Titel", "Title")]),
        "rang geben": ("ftbranks add {spieler} {rang}", [SP(), f("rang", "Rang", "Rank", "choice", o=RANKS)]),
        "rang nehmen": ("ftbranks remove {spieler} {rang}", [SP(), f("rang", "Rang", "Rank", "choice", o=RANKS)]),
        "akte": ("steamland spieler {name}", [SP("name")]),
        "neustart": ("neustart {minuten}", [NUM("minuten", "In wie vielen Minuten?", "In how many minutes?", d="10")]),
        "finanzen einzahlen": ("finanzen einzahlen {betrag}", [NUM("betrag", "Betrag (Spurs)", "Amount (spurs)", h_de="kommt in die Grundstückskasse", h_en="goes into the plot fund")]),
        "finanzen urlaub": ("finanzen urlaub {tage}", [NUM("tage", "Wie viele Tage?", "How many days?", d="7")]),
        "finanzen dauerauftrag": ("finanzen dauerauftrag {tage}", [NUM("tage", "Kasse reicht für … Tage (0 = aus)", "Fund lasts … days (0 = off)", d="3")]),
        "gutschein": ("gutschein {code}", [f("code", "Code", "Code", "word", h_de="z. B. STL-ABCD-1234", h_en="e.g. STL-ABCD-1234")]),
        "wartung": ("wartung an {sekunden} {grund}", [NUM("sekunden", "Vorwarnung (Sekunden)", "Warning (seconds)", d="60"), TXT("grund", "Grund", "Reason", opt=True)]),
        "wartung ausnahme": ("wartung ausnahme {name}", [SP("name")]),
        "warp setzen": ("warps setzen {name} {kategorie}", [f("name", "Warp-Name", "Warp name", q=True), TXT("kategorie", "Kategorie", "Category", h_de="z. B. Läden, Farmen, Sehenswert", h_en="e.g. Shops, Farms, Sights")]),
        "warp loeschen": ("warps loeschen {name}", [TXT("name", "Warp-Name", "Warp name")]),
        "stadt claim": ("steamland stadt claim {radius}", [NUM("radius", "Radius (Chunks)", "Radius (chunks)", d="3")]),
        "haus erstellen": ("haus admin erstellen {name} {preis}", [f("name", "Name (ohne Leerzeichen)", "Name (no spaces)", "word"), NUM("preis", "Preis (Spurs)", "Price (spurs)")]),
        "haus erweitern": ("haus admin erweitern {name}", [f("name", "Name", "Name", "word")]),
        "haus zuruecknehmen": ("haus admin zuruecknehmen {name}", [f("name", "Name", "Name", "word")]),
        "stadtauftrag": ("auftrag stadt {menge} {belohnung}", [NUM("menge", "Menge", "Amount", h_de="Item in der Hand = gesuchte Ware", h_en="Item in your hand = wanted goods"), NUM("belohnung", "Belohnung (Spurs)", "Reward (spurs)")]),
        "stadtkasse auszahlen": ("stadtkasse auszahlen {spieler} {betrag}", [SP(), NUM("betrag", "Betrag (Spurs)", "Amount (spurs)")]),
        "wettbewerb": ("wettbewerb start {thema}", [TXT("thema", "Thema", "Theme")]),
        "tafel": ("rangliste tafel setzen {kategorie}", [f("kategorie", "Liste", "List", "choice", o=["auto", "reich", "spielzeit", "beruf", "auftraege", "firma", "verdient", "arena"])]),
        "mietvertrag beenden": ("mietvertrag admin beenden {id}", [NUM("id", "Vertrags-Nr.", "Contract no.")]),
        "projekt neu": ("projekt neu {stunden} {bonus} {bonusstunden} {name}", [TXT("name", "Name des Projekts", "Project name"), NUM("stunden", "Laufzeit (Stunden)", "Duration (hours)", d="168"), NUM("bonus", "Lohn-Bonus danach (%)", "Wage bonus after (%)", d="10"), NUM("bonusstunden", "Bonus-Dauer (Stunden)", "Bonus duration (hours)", d="48")]),
        "tragen": ("tragen {spieler}", [SP()]),
        "ignorieren": ("ignorieren {spieler}", [SP()]),
        "spender danke": ("spender danke {name}", [SP("name")]),
        "vote test": ("vote test {name}", [SP("name")]),
        "projekt ziel": ("projekt ziel {menge}", [NUM("menge", "Menge", "Amount", h_de="Item in der Hand = benötigte Ware", h_en="Item in your hand = required goods")]),
    }


def FORM(de, en, key, icon="", tip_de="", tip_en="", confirm=False):
    tpl, fields = forms()[key]
    b = B(de, en, tpl, icon, tip_de, tip_en, type="form", confirm=confirm)
    b["fields"] = fields
    return b


def G(de, en, icon, tip_de, tip_en, buttons, text_de=None, text_en=None):
    return {"label": L(de, en), "type": "group", "value": "", "icon": icon, "tooltip": L(tip_de, tip_en),
            "buttons": buttons, "text": L(text_de or [], text_en or []), "_id": plain(de)}


def T(de, en, icon, title_de, title_en, text_de, text_en, buttons, admin=False, type="info"):
    t = {"name": L(de, en), "icon": icon, "type": type, "title": L(title_de, title_en), "text": L(text_de, text_en), "buttons": buttons,
         "_id": plain(de)}
    if admin:
        t["adminOnly"] = True
    return t


def text_of(name):
    return TEXTS[name][LANG]


def starthilfe():
    """Text der Starthilfe; der Abschnitt zum Sterben beschreibt Leiche und /zurueck."""
    out = []
    skip = False
    for line in text_of('&aStarthilfe'):
        if line.startswith('&6&l4.'):
            skip = True
            out.append(line)
            out.append(L("&fIn der &aStadtwelt &fund den &aFarmwelten &fbleibt beim Tod eine &eLeiche &fmit deinen Items liegen – "
                         "mit &e/zurueck &fkommst du gegen eine kleine Gebühr hin. Am Spawn, in der Shopwelt und in der Arena behältst du alles.",
                         "&fIn the &aCity World &fand the &aFarm Worlds &fa &ecorpse &fwith your items stays where you died – "
                         "&e/back &ftakes you there for a small fee. At spawn, in the Shop World and in the Arena you keep everything."))
            continue
        if skip:
            if line.startswith('&6&l5.'):
                skip = False
                out.append('')
            else:
                continue
        out.append(line)
    out.append('')
    out.append(L("&7Fragen? &e/faq &7oder &e/support <Text>&7.", "&7Questions? &e/faq &7or &e/support <text>&7."))
    return out


def build():
    tabs = []

    # ------------------------------------------------------------------ Start
    tabs.append(T("&eStart", "&eStart", "minecraft:compass", "Willkommen auf Steamland!", "Welcome to Steamland!", [
        "Schön, dass du da bist! Die wichtigsten Schritte:",
        "",
        "&e1. &fSuch dir in der &aStadtwelt &fein Stück Land &7(Freies Land finden).",
        "&e2. &fÖffne mit &eM &fdie Karte und claime es – &adie ersten 4 Chunks sind gratis!",
        "&e3. &fWähle einen &aJob &f– dann verdienst du bei jeder Arbeit Geld.",
        "&e4. &fRohstoffe holst du dir in der &aFarmwelt&f.",
        "&e5. &fErledige &eTagesaufgaben &fund logge dich täglich ein &7(Anmelde-Serie)&f.",
        "",
        "&7Ausführlich: &eStarthilfe&7. Fragen: &eHäufige Fragen &7oder &e/support&7.",
        "&7Dieses Menü öffnest du mit der Taste &e%key% &7oder dem Knopf im Inventar.",
    ], [
        "Great to have you here! The most important steps:",
        "",
        "&e1. &fFind a piece of land in the &aCity World &7(Find free land).",
        "&e2. &fOpen the map with &eM &fand claim it – &athe first 4 chunks are free!",
        "&e3. &fChoose a &ajob &f– you earn money with every bit of work.",
        "&e4. &fGather resources in the &aFarm World&f.",
        "&e5. &fComplete &edaily tasks &fand log in every day &7(login streak)&f.",
        "",
        "&7In detail: &eGetting started&7. Questions: &eFAQ &7or &e/support&7.",
        "&7Open this menu with the &e%key% &7key or the button in your inventory.",
        "&7Commands on this server are in German – the menu buttons run them for you.",
    ], [
        B("&aFreies Land finden", "&aFind free land", "trigger cb_land", "minecraft:filled_map"),
        B("&aMein Grundstück", "&aMy plot", "gs", "minecraft:grass_block"),
        B("&aJob wählen", "&aChoose a job", "job", "minecraft:iron_pickaxe"),
        B("&eTagesaufgaben", "&eDaily tasks", "aufgaben", "minecraft:writable_book"),
        B("&6Anmelde-Serie", "&6Login streak", "serie", "minecraft:blaze_powder"),
        G("&6Starthilfe", "&6Getting started", "minecraft:writable_book", "Schritt für Schritt erklärt", "Explained step by step", [
            B("&aFreies Land finden", "&aFind free land", "trigger cb_land", "minecraft:filled_map"),
            B("&6⌂ Finanzen", "&6⌂ Finances", "finanzen", "minecraft:gold_block"),
            B("&aJob wählen", "&aChoose a job", "job", "minecraft:iron_pickaxe"),
            B("&6Bank", "&6Bank", "bank", "numismatics:cog"),
            B("&eTagesaufgaben", "&eDaily tasks", "aufgaben", "minecraft:writable_book"),
        ]),
        B("&6✎ Leitfaden", "&6✎ Guide", "leitfaden", "minecraft:compass", "Erste Schritte mit Belohnung", "First steps with rewards"),
        B("&b✉ Neuigkeiten", "&b✉ News", "news", "minecraft:bell", "Serverupdates & Changelog", "Server updates & changelog"),
        B("&bHäufige Fragen", "&bFAQ", "faq", "minecraft:book"),
        C("&dSupport-Ticket...", "&dSupport ticket...", "/support ", "minecraft:name_tag",
          "Problem beschreiben – das Team sieht deinen Standort", "Describe the problem – the team sees your location"),
        B("Zum Spawn", "To spawn", "spawn", "minecraft:beacon"),
        B("&6Questbuch", "&6Quest book", "quests", "ftbquests:book", "Hauptgeschichte mit Ada, Bruno und Lotte", "Main story with Ada, Bruno and Lotte"),
    ]))
    # Starthilfe-Text in die Gruppe
    tabs[-1]["buttons"][5]["text"] = starthilfe()

    # ------------------------------------------------------------------ Reisen
    tabs.append(T("Reisen", "Travel", "minecraft:ender_pearl", "Welten, Zuhause & Teleport", "Worlds, homes & teleport",
                  text_of('Welten') + ["", L("&eHomes: &f/sethome <Name>, mehrere möglich. &eTPA: &fTeleport-Anfrage an einen Spieler.",
                                         "&eHomes: &f/sethome <name>, several allowed. &eTPA: &fteleport request to a player.")],
                  None, [
        B("&eSpawn", "&eSpawn", "spawn", "minecraft:beacon"),
        B("&aStadtwelt", "&aCity World", "stadt", "minecraft:bricks"),
        B("&aFarmwelt", "&aFarm World", "farmwelt", "minecraft:diamond_pickaxe"),
        B("&cFarm-Nether", "&cFarm Nether", "farmnether", "minecraft:netherrack"),
        B("&bShopwelt", "&bShop World", "trigger cb_shop", "minecraft:emerald", "Ladengebäude & Spielerläden", "Storefronts & player shops"),
        B("Nach Hause", "Go home", "home", "minecraft:red_bed"),
        B("Warps", "Warps", "warps", "minecraft:lodestone", "Warp-Menü mit Kategorien", "Warp menu with categories"),
        B("Zufalls-TP", "Random TP", "rtp", "minecraft:ender_eye", "Zufälliger Ort in der Stadtwelt", "Random spot in the city world"),
        G("&cZuhause", "&cHomes", "minecraft:red_bed", "Homes setzen und nutzen", "Set and use homes", [
            B("Nach Hause", "Go home", "home", "minecraft:red_bed"),
            B("Home setzen", "Set home", "sethome", "minecraft:white_bed"),
            B("Meine Homes", "My homes", "listhomes", "minecraft:map"),
            C("Home mit Name...", "Named home...", "/sethome ", "minecraft:white_bed", "Namen eingeben + Enter", "Type a name + Enter"),
            C("Zu Home...", "To home...", "/home ", "minecraft:red_bed", "Namen eingeben + Enter", "Type a name + Enter"),
        ]),
        G("&dTeleport & Besuch", "&dTeleport & visits", "minecraft:ender_eye", "TPA, zurück, Todesort, Grundstücke besuchen",
          "TPA, back, death point, visit plots", [
            C("&dTPA senden...", "&dSend TPA...", "/tpa ", "minecraft:ender_eye", "Spielernamen eingeben + Enter", "Type a player name + Enter"),
            C("TPA hierher...", "TPA here...", "/tpahere ", "minecraft:lead", "Spieler zu dir holen", "Bring a player to you"),
            B("Zurück", "Back", "back", "minecraft:recovery_compass", "Ort vor dem letzten Teleport", "Place before the last teleport"),
            B("&eZum Todesort", "&eTo death point", "zurueck", "minecraft:skeleton_skull",
              "Nach dem Tod in Farmwelt/Nether/End – kostet etwas", "After dying in Farm World/Nether/End – costs a little"),
            C("&6Grundstück besuchen...", "&6Visit a plot...", "/besuchen ", "minecraft:oak_door", "Spielername + Enter", "Player name + Enter"),
            B("&6Adressbuch", "&6Address book", "adressbuch", "minecraft:book"),
        ]),
    ]))
    tabs[-1]["text"] = text_of('Welten') + ["", L("&eHomes: &f/sethome <Name>, mehrere möglich. &eTPA: &fTeleport-Anfrage an einen Spieler.",
                                              "&eHomes: &f/sethome <name>, several allowed. &eTPA: &fteleport request to a player.")]

    # ------------------------------------------------------------------ Grundstück
    tabs.append(T("Grundstück", "Plot", "minecraft:golden_shovel", "Grundstück & Claims", "Plot & Claims", text_of('Grundstück'), text_of('Grundstück'), [
        B("&aZu meinem Grundstück", "&aTo my plot", "gs", "minecraft:grass_block"),
        B("&aFreies Land finden", "&aFind free land", "trigger cb_land", "minecraft:filled_map"),
        B("&6⌂ Finanzen", "&6⌂ Finances", "finanzen", "minecraft:gold_block", "Kasse, Gebühren, Rechnungen, Auto-Zahlung, Urlaub, Kontoauszug",
          "Fund, fees, bills, auto-pay, vacation, statement"),
        B("&aAlles Offene bezahlen", "&aPay everything open", "finanzen bezahlen", "minecraft:gold_ingot"),
        G("&a⌂ Grundstücksmarkt", "&a⌂ Land market", "minecraft:grass_block", "Grundstücke von Spielern kaufen und verkaufen",
          "Buy and sell plots from players", [
            B("&aGrundstücksmarkt", "&aLand market", "gsmarkt", "minecraft:grass_block", "Angebote ansehen, besichtigen, kaufen", "View, visit, buy offers"),
            B("&eMein Grundstück verkaufen…", "&eSell my plot…", "gs verkaufen", "minecraft:oak_sign",
              "Auf dem Grundstück stehen – die ganze Fläche kommt ins Angebot", "Stand on your plot – the whole area is offered"),
            B("&cMeine Angebote zurückziehen", "&cWithdraw my offers", "gsverkaufen abbrechen", "minecraft:barrier", confirm=True),
        ], [L("&a⌂ Grundstücksmarkt: &fverkaufe dein Grundstück mit allem, was darauf steht, an andere Spieler – auf Wunsch nur an einen bestimmten. "
              "Die Stadt bekommt eine kleine Gebühr. Käufer zahlen danach die Grundgebühr. &cGratis-Chunks sind nicht verkäuflich.", "")],
           ["&a⌂ Land market: &fsell your plot with everything on it to other players – or only to one specific player. "
            "The city gets a small fee. Buyers pay the land fee afterwards. &cFree chunks cannot be sold."]),
        B("&b✎ Meine Baupläne", "&b✎ My blueprints", "bauplaene", "minecraft:paper",
          "Früheres Grundstück als Create-Bauplan zurückholen", "Get a former plot back as a Create schematic"),
        B("&aGrenzen anzeigen", "&aShow borders", "gs grenzen", "minecraft:lantern",
          "Partikel zeigen dein Land (grün), fremdes (rot) und freie Chunks", "Particles show your land (green), others' (red) and free chunks"),
        B("&eRechte", "&ePermissions", "gs rechte", "minecraft:tripwire_hook",
          "Bauen, Benutzen, Tiere, Karte – nur Team, Verbündete oder alle", "Build, use, animals, map – team only, allies or everyone"),
        G("&6Verwaltung", "&6Management", "minecraft:oak_sign", "Ankunftspunkt, Liste, Rückkauf, Besucher, Adresse",
          "Arrival point, list, buy back, visitors, address", [
            B("Ankunftspunkt setzen", "Set arrival point", "gs setzen", "minecraft:red_bed", "Auf deinem Land stehen", "Stand on your land"),
            B("Alle Grundstücke", "All plots", "gs liste", "minecraft:map"),
            B("&6Land zurückkaufen", "&6Buy back land", "gs zurueckkaufen", "minecraft:golden_shovel",
              "Innerhalb von 7 Tagen nach Verlust", "Within 7 days after losing it", confirm=True),
            B("Besucher erlauben/sperren", "Allow/block visitors", "besucher", "minecraft:oak_fence_gate"),
            B("Meine Adresse", "My address", "adresse", "minecraft:oak_hanging_sign"),
            B("&eAlle Preise & Gebühren", "&eAll prices & fees", "kosten", "minecraft:paper"),
        ]),
        G("&6Kasse & Urlaub", "&6Fund & vacation", "minecraft:gold_block", "Vorauszahlen, Dauerauftrag, Auto-Zahlung, Urlaubsmodus",
          "Prepay, standing order, auto-pay, vacation mode", [
            FORM("In die Kasse einzahlen…", "Pay into the fund…", "finanzen einzahlen", "minecraft:gold_nugget",
                 "Jeder im Team kann einzahlen – Gebühren kommen zuerst aus der Kasse", "Anyone in the team can pay in – fees come from the fund first"),
            FORM("&bUrlaub eintragen…", "&bStart vacation…", "finanzen urlaub", "minecraft:light_blue_bed",
                 "Gebühr reduziert, kein Einzug in der Zeit", "Reduced fee, no seizure during that time"),
            B("Urlaub beenden", "End vacation", "finanzen urlaub ende", "minecraft:white_bed"),
            FORM("Dauerauftrag…", "Standing order…", "finanzen dauerauftrag", "minecraft:repeater",
                 "Kasse automatisch auffüllen (Tage im Voraus)", "Top up the fund automatically (days ahead)"),
            B("Auto-Zahlung: alles an", "Auto-pay: all on", "finanzen auto alle an", "minecraft:lime_dye"),
            B("Auto-Zahlung: alles aus", "Auto-pay: all off", "finanzen auto alle aus", "minecraft:gray_dye",
              "Dann kommen Rechnungen mit Zahlungsfrist", "Then you get bills with a payment deadline"),
        ], [L("&6Grundstückskasse: &fGuthaben fürs Grundstück. Gebühren (Grundgebühr, Ladengebäude-Steuer, Miete) kommen zuerst aus der Kasse, dann vom Konto. "
              "&eAuto-Zahlung aus &f= du bekommst Rechnungen und bezahlst selbst. &bUrlaub: &fGebühr reduziert, kein Einzug.", "")],
           ["&6Plot fund: &fprepaid money for your plot. Fees (land fee, storefront tax, rent) come from the fund first, then from the account. "
            "&eAuto-pay off &f= you get bills and pay yourself. &bVacation: &freduced fee, no seizure."]),
        G("&bTeam", "&bTeam", "minecraft:white_banner", "Mit Freunden alle Grundstücke teilen", "Share all plots with friends", [
            C("Team gründen...", "Create team...", "/ftbteams party create ", "minecraft:white_banner", "Name eingeben + Enter", "Type a name + Enter"),
            C("Spieler einladen...", "Invite player...", "/ftbteams party invite ", "minecraft:name_tag", "Spielername + Enter", "Player name + Enter"),
            B("Mein Team", "My team", "ftbteams info", "minecraft:shield"),
        ]),
        G("&aVermieten", "&aRenting", "minecraft:oak_door", "Teil deines Grundstücks vermieten", "Rent out part of your plot", [
            B("&aMeine Mietverträge", "&aMy leases", "mietvertrag", "minecraft:oak_door"),
            C("Grundstück vermieten...", "Rent out plot...", "/vermieten ", "minecraft:writable_book", "Spieler Miete Tage", "player rent days"),
        ], [L("&aUntervermietung: &fTeil deines Grundstücks an andere vermieten – automatische Miete, danach gehört es wieder dir.", "")],
           ["&aSubletting: &frent part of your plot to others – automatic rent, afterwards it is yours again."]),
    ]))

    # ------------------------------------------------------------------ Geld & Jobs
    tabs.append(T("Geld & Jobs", "Money & Jobs", "numismatics:cog", "Geld, Bank, Jobs & Verkaufen", "Money, bank, jobs & selling",
                  text_of('Wirtschaft'), text_of('Wirtschaft'), [
        B("&6Bank", "&6Bank", "bank", "numismatics:cog"),
        B("&aJob", "&aJob", "job", "minecraft:iron_pickaxe"),
        B("&eJob-Aufträge", "&eJob quests", "job auftraege", "minecraft:writable_book", "3 neue jeden Tag", "3 new ones every day"),
        B("&a&lAlles verkaufen", "&a&lSell all", "verkaufen", "minecraft:hopper",
          "Alles Verkaufbare mit Vorschau – Werkzeuge & Rüstung bleiben", "Everything sellable with preview – tools & armour stay"),
        G("&6Bank & Geld", "&6Bank & money", "numismatics:cog", "Einzahlen, abheben, senden", "Deposit, withdraw, send", [
            B("&aAlle Münzen einzahlen", "&aDeposit all coins", "einzahlen", "minecraft:chest"),
            C("Abheben...", "Withdraw...", "/abheben ", "minecraft:gold_nugget", "Betrag in Spurs", "Amount in spurs"),
            C("Geld senden...", "Send money...", "/pay ", "minecraft:gold_ingot", "Spieler Betrag", "player amount"),
            B("&eMeine Kosten", "&eMy costs", "kosten", "minecraft:paper"),
            B("Reichste Spieler", "Richest players", "baltop", "minecraft:gold_block"),
        ]),
        G("&aBeruf: mehr", "&aJob: more", "minecraft:iron_pickaxe", "Schatzkarte, Beruf verlassen", "Treasure map, leave job", [
            B("Schatzkarte kaufen", "Buy treasure map", "schatzkarte", "minecraft:filled_map", "Nur Schatzsucher", "Treasure hunters only", confirm=True),
            B("&cJob verlassen", "&cLeave job", "job verlassen", "minecraft:barrier", confirm=True),
        ]),
        G("Stadtkasse", "City treasury", "minecraft:gold_block", "Stadtkasse ansehen und spenden", "View and donate to the treasury", [
            B("Stadtkasse", "City treasury", "stadtkasse", "minecraft:gold_block"),
            C("Spenden...", "Donate...", "/stadtkasse spenden ", "minecraft:gold_nugget", "Betrag in Spurs", "Amount in spurs"),
        ]),
    ]))

    # ------------------------------------------------------------------ Einkaufen
    tabs.append(T("Einkaufen", "Shopping", "minecraft:emerald", "Stadtladen, Spielerläden & Auktionshaus", "City store, player shops & auction house", [
        "&6Stadtladen: &fder Laden der Stadt – kauft und verkauft zu Tagespreisen.",
        "&b▤ Schaufenster: &falle Waren aus den Verkaufsautomaten der Spielerläden – suchen, Preise vergleichen, mit einem Klick hin.",
        "&bSpielerläden: &falle eingetragenen Läden mit Kategorien, Likes und Öffnungszeiten.",
        "&bAuktionshaus: &fItems zum Festpreis von anderen Spielern – auch wenn sie offline sind.",
        "&dWochenware: &fdiese Woche zahlt der Stadtladen für ein Item mehr.",
    ], [
        "&6City store: &fthe city's own shop (city shop) – buys and sells at fixed prices.",
        "&b▤ Shop window: &fall goods from the vending machines in player shops – search, compare prices, get there with one click.",
        "&bPlayer shops: &fall listed shops with categories, likes and opening hours.",
        "&bAuction house: &fitems at fixed prices from other players – even while they are offline.",
        "&dWeekly goods: &fthis week the city store pays more for one item.",
    ], [
        B("&6Stadtladen", "&6City store", "shop", "minecraft:emerald", "Tagespreise der Stadt", "City shop: fixed prices"),
        B("&b▤ Schaufenster", "&b▤ Shop window", "schaufenster", "minecraft:spyglass", "Alle Waren der Spielerläden – suchen & vergleichen",
          "All goods in player shops – search & compare"),
        B("&bLäden finden", "&bFind shops", "laeden", "minecraft:barrel", "Bei anderen einkaufen: Verzeichnis mit Suche und Likes", "Shop at other players: directory with search and likes"),
        B("&bAuktionshaus", "&bAuction house", "ah", "minecraft:bell"),
        B("&dWochenware", "&dWeekly goods", "wochenware", "minecraft:clock"),
        B("&7Restposten", "&7Junk sale", "restposten", "minecraft:composter", "Kleinkram für wenig Geld loswerden", "Get rid of small stuff for a little money"),
        B("&bWo bekomme ich das?", "&bWhere do I get this?", "woher", "minecraft:compass", "Item in die Hand nehmen – zeigt auch Spielerläden",
          "Hold an item – also shows player shops"),
        B("Kopf-Shop", "Head shop", "koepfe", "minecraft:player_head", "Deko-Köpfe kaufen", "Buy decorative heads"),
        B("&bShopwelt", "&bShop World", "trigger cb_shop", "minecraft:emerald_block", "Hin zu den Ladengebäuden", "Go to the storefronts"),
        G("&bAbholfach & Merkliste", "&bPickup & watchlist", "minecraft:barrel", "Auktionshaus: abholen, beobachten", "Auction house: collect, watch", [
            B("Abholfach", "Pickup box", "ah abholen", "minecraft:barrel", "Abgelaufene und zurückgezogene Items", "Expired and withdrawn items"),
            B("&eMerkliste & Preisalarm", "&eWatchlist & price alerts", "merkliste", "minecraft:spyglass"),
            C("Item merken...", "Watch item...", "/merkliste ", "minecraft:spyglass", "Item in die Hand, Höchstpreis", "Hold the item, max price"),
        ]),
    ]))

    # ------------------------------------------------------------------ Mein Geschäft
    tabs.append(T("Mein Geschäft", "My Business", "minecraft:oak_door", "Laden, Ladengebäude, Verkaufen & Firma", "Shop, storefront, selling & company", [
        "&6Ladengebäude &f= der Raum: ein fertiger Laden der Stadt in der Shopwelt, mit täglicher Steuer.",
        "&6Laden &f= dein Angebot: der Eintrag im Verzeichnis. Steht er in deinem Ladengebäude (oder auf deinem Grundstück), "
        "erscheinen deine Verkaufsautomaten automatisch im &b▤ Schaufenster&f.",
        "&eSo geht's: &f1. Ladengebäude kaufen oder eigenes Gebäude nutzen  2. Numismatics-Verkaufsautomaten aufstellen  3. &eLaden anmelden &f(am Eingang stehen).",
    ] + [l for l in text_of('Handel') if not l.startswith('&aUnter') and not l.startswith('&bLäden') and not l.startswith('&bAuktionshaus')], [
        "&6Storefront &f= the room: a ready-made shop of the city in the shop world, with a daily tax.",
        "&6Shop &f= your offer: the entry in the directory. If it is in your storefront (or on your plot), "
        "your vending machines show up automatically in the &b▤ shop window&f.",
        "&eHow to: &f1. Buy a storefront or use your own building  2. Place Numismatics vending machines  3. &eList your shop &f(stand at the entrance).",
    ] + [l for l in TEXTS['Handel']['en'] if not l.startswith('&aSub') and not l.startswith('&bShops') and not l.startswith('&bAuction')], [
        B("&6Meine Läden", "&6My shops", "laden meine", "minecraft:writable_book", "Bearbeiten, Statistik, öffnen/schließen", "Edit, statistics, open/close"),
        B("&aEigenen Laden anmelden…", "&aRegister your own shop…", "laden neu", "minecraft:oak_sign", "Kostet nichts. Am Eingang stehen, Icon-Item in der Hand", "Free. Stand at the entrance, icon item in hand"),
        B("&aLäden öffnen", "&aOpen my shops", "laden offen", "minecraft:lime_dye"),
        B("&cLäden schließen", "&cClose my shops", "laden zu", "minecraft:red_dye"),
        G("&6Ladengebäude", "&6Storefront", "minecraft:oak_door", "Ladengebäude kaufen, besuchen, zurückgeben", "Buy, visit, return a storefront", [
            B("&bFreie Ladengebäude ansehen", "&bView free storefronts", "ladenlokal", "minecraft:oak_door", "Fertige Läden in der Shopwelt – mit Laden-Eintrag",
              "Ready-made shops in the shop world – listed automatically"),
            B("Ladengebäude hier kaufen", "Buy storefront here", "haus kaufen", "minecraft:emerald", confirm=True),
            B("Zu meinem Ladengebäude", "To my storefront", "haus home", "minecraft:red_bed"),
            B("&cLadengebäude zurückgeben", "&cReturn storefront", "haus verkaufen", "minecraft:barrier", confirm=True),
        ]),
        C("Im Auktionshaus verkaufen...", "Sell in the auction house...", "/ah verkaufen ", "minecraft:gold_ingot", "Item in die Hand, Preis eingeben",
          "Hold the item, type a price"),
        B("&6Schwarzes Brett", "&6Notice board", "brett", "minecraft:oak_sign"),
        C("Handelschat...", "Trade chat...", "/handel ", "minecraft:paper", "Kaufe/Verkaufe – für alle", "Buying/selling – for everyone"),
        G("&6Aushang machen", "&6Post a notice", "minecraft:oak_sign", "Angebote, Gesuche, Aufträge", "Offers, requests, jobs", [
            C("Ich biete...", "I offer...", "/brett biete ", "minecraft:emerald"),
            C("Ich suche...", "I'm looking for...", "/brett suche ", "minecraft:spyglass"),
            C("Auftrag vergeben...", "Give a job...", "/brett auftrag ", "minecraft:feather"),
        ]),
        G("&dAufträge & Verträge", "&dJobs & contracts", "minecraft:feather", "Auftragsbrett und Verträge", "Job board and contracts", [
            B("&dAuftragsbrett", "&dJob board", "auftrag", "minecraft:writable_book"),
            C("Auftrag erstellen...", "Create job...", "/auftrag erstellen ", "minecraft:feather", "Menge Belohnung [Stunden]", "amount reward [hours]"),
            B("&dMeine Verträge", "&dMy contracts", "vertraege", "minecraft:paper"),
            C("Vertrag anbieten...", "Offer contract...", "/vertrag anbieten ", "minecraft:feather",
              "Spieler Betrag Stunden Strafe Aufgabe", "player amount hours penalty task"),
        ]),
        G("&6Firma", "&6Company", "minecraft:gold_block", "Firma mit gemeinsamer Kasse", "Company with a shared account", [
            B("&6Firma", "&6Company", "firma", "minecraft:gold_block"),
            C("Firma gründen...", "Found company...", "/firma gruenden ", "minecraft:white_banner", "Name Kürzel", "name tag"),
        ]),
        B("So funktionieren Läden", "How shops work", "laden hilfe", "minecraft:book"),
    ]))

    # ------------------------------------------------------------------ Freunde & Post
    tabs.append(T("Freunde & Post", "Friends & Mail", "minecraft:poppy", "Freunde, Post, Chat & Neuigkeiten", "Friends, mail, chat & news", [
        "&aFreunde: &fdu bekommst Bescheid, wenn sie online kommen, und kannst sie direkt besuchen.",
        "&ePost: &fPakete mit Items und Geld an andere schicken – auch wenn sie offline sind. Verpasste Nachrichten unter &bBenachrichtigungen&f.",
        "&eChat-Kanäle: &f/g global, /l nur in der Nähe, /handel für Handel, /fc für deine Firma. Mit &e/kanal &fstellst du den Standard um.",
        "&dWerben: &fNeue Spieler geben in der ersten Zeit &e/geworben <Name> &fein – nach ein paar Stunden Spielzeit bekommen beide einen Bonus.",
    ], [
        "&aFriends: &fyou're notified when they come online and can visit them directly.",
        "&eMail: &fsend parcels with items and money – even when the other player is offline. Missed messages are under &bNotifications&f.",
        "&eChat channels: &f/g global, /l nearby only, /handel for trading, /fc for your company. &e/channel &fsets your default.",
        "&dReferrals: &fnew players enter &e/referral <name> &fearly on – after a few hours of playtime both get a bonus.",
    ], [
        B("&aFreunde", "&aFriends", "freunde", "minecraft:poppy"),
        C("Freund hinzufügen...", "Add friend...", "/freund ", "minecraft:name_tag", "Der andere muss annehmen", "They have to accept"),
        B("&bFreundschaftsanfragen", "&bFriend requests", "freunde anfragen", "minecraft:bell"),
        B("&eBriefkasten", "&eMailbox", "post", "minecraft:chest", "Pakete abholen", "Collect parcels"),
        C("Paket senden...", "Send parcel...", "/post senden ", "minecraft:chest_minecart", "Spieler [Betrag] [Nachricht]", "player [amount] [message]"),
        B("&bBenachrichtigungen", "&bNotifications", "nachrichten", "minecraft:bell", "Verpasste Nachrichten", "Missed messages"),
        B("&b✉ Neuigkeiten", "&b✉ News", "news", "minecraft:writable_book", "Serverupdates, Umfragen & Changelog", "Server updates, polls & changelog"),
        G("&eChat & Kontakte", "&eChat & contacts", "minecraft:oak_sign", "Kanal, Ignorieren, Discord, Werben", "Channel, ignore, Discord, referrals", [
            B("Chat-Kanal wählen", "Choose chat channel", "kanal", "minecraft:oak_sign", "Global, Umgebung, Handel, Firma", "Global, local, trade, company"),
            C("In der Nähe sprechen...", "Talk nearby...", "/l ", "minecraft:bell"),
            B("Ignorieren", "Ignore list", "ignorieren", "minecraft:barrier", "Keine Nachrichten, Anfragen, Teleports", "No messages, requests, teleports"),
            B("&9Discord verknüpfen", "&9Link Discord", "discord verknuepfen", "minecraft:ender_eye", "Einmalige Belohnung", "One-time reward"),
            B("Discord trennen", "Unlink Discord", "discord trennen", "minecraft:barrier",
              "Rollen aus dem Spiel werden im Discord entfernt", "Roles from the game are removed in Discord", confirm=True),
            C("Wer hat mich geworben?...", "Who referred me?...", "/geworben ", "minecraft:cake", "Name – ihr bekommt beide einen Bonus",
              "Name – you both get a bonus"),
        ]),
    ]))

    # ------------------------------------------------------------------ Events & Belohnungen
    tabs.append(T("Events & Gewinne", "Events & Rewards", "minecraft:firework_rocket", "Aufgaben, Events, Kisten & Lotto", "Tasks, events, crates & lottery", [
        "&eTagesaufgaben: &f3 neue jeden Tag, passend zu deinem Fortschritt. Alle 3 = Bonus und Serie.",
        "&dMonatskalender: &fjeden Monat neue Stufen mit Geld und seltenen Items.",
        "&aServer-Event: &falle 2 Wochen eine Aufgabe für alle – die Besten gewinnen Kosmetik.",
        "&6Gemeinschaftsprojekt: &fgemeinsam Items spenden – danach gibt es einen Lohn-Bonus für alle.",
        "&6Wahl: &fdie Stadt wählt einen Bürgermeister. &bBauwettbewerb: &fbaue zum Thema, die Spieler stimmen ab.",
    ], [
        "&eDaily tasks: &f3 new ones every day, matched to your progress. All 3 = bonus and streak.",
        "&dMonthly calendar: &fnew tiers with money and rare items every month.",
        "&aServer event: &fevery 2 weeks a task for everyone – the best win cosmetics.",
        "&6Community project: &fdonate items together – afterwards everyone gets a wage bonus.",
        "&6Election: &fthe city elects a mayor. &bBuild contest: &fbuild to the theme, players vote.",
    ], [
        B("&aTagesaufgaben", "&aDaily tasks", "aufgaben", "minecraft:writable_book"),
        B("&dMonatskalender", "&dMonthly calendar", "kalender", "minecraft:clock"),
        B("&6Anmelde-Serie", "&6Login streak", "serie", "minecraft:blaze_powder"),
        B("&a🎉 Server-Event", "&a🎉 Server event", "event", "minecraft:firework_rocket", "Alle 2 Wochen: Aufgabe erledigen, Kosmetik gewinnen",
          "Every 2 weeks: complete the task, win a cosmetic"),
        B("&eGemeinschaftsprojekt", "&eCommunity project", "projekt", "minecraft:bell", "Gemeinsam Items spenden – Lohn-Bonus für alle",
          "Donate items together – pay bonus for everyone"),
        B("&eSaison & Feste", "&eSeason & festivals", "saison", "minecraft:sunflower"),
        G("&dGlück & Belohnungen", "&dLuck & rewards", "minecraft:chest", "Kisten, Lotto, Voten, Parkour", "Crates, lottery, voting, parkour", [
            B("&6🗝 Belohnungskiste", "&6🗝 Reward crate", "kisten", "minecraft:chest", "Schlüssel gibt es fürs Voten, Spielzeit, Erfolge und Parkour",
              "Keys come from voting, playtime, achievements and parkour"),
            B("&e🎰 Wochen-Lotto", "&e🎰 Weekly lottery", "lotto", "minecraft:gold_block", "Sonntags wird gezogen", "Drawn on Sundays"),
            B("&b🗳 Voten", "&b🗳 Vote", "vote", "minecraft:paper", "Für den Server voten – Geld und Schlüssel", "Vote for the server – money and keys"),
            B("&a🏁 Spawn-Parkour", "&a🏁 Spawn parkour", "parkour", "minecraft:rabbit_foot", "Bestzeiten und tägliche Belohnung", "Best times and daily reward"),
        ]),
        G("&6Wahl & Wettbewerb", "&6Election & contest", "minecraft:golden_helmet", "Bürgermeisterwahl und Bauwettbewerb", "Mayor election and build contest", [
            B("&6Bürgermeisterwahl", "&6Mayor election", "wahl", "minecraft:golden_helmet"),
            C("Kandidieren...", "Run for mayor...", "/wahl kandidieren ", "minecraft:oak_sign", "Dein Wahl-Slogan", "Your slogan"),
            B("&bBauwettbewerb", "&bBuild contest", "wettbewerb", "minecraft:bricks"),
            B("Teilnehmen (hier)", "Enter (here)", "wettbewerb teilnehmen", "minecraft:scaffolding", "Am eigenen Bauwerk stehen. Der grüne Rahmen zeigt, was in die Galerie kommt",
              "Stand at your build. The green frame shows what goes into the gallery", confirm=True),
            B("Teilnehmen: kleines Bauwerk", "Enter: small build", "wettbewerb teilnehmen klein", "minecraft:oak_stairs", "Rahmen 16 Blöcke breit",
              "Frame 16 blocks wide", confirm=True),
            B("Teilnehmen: großes Bauwerk", "Enter: large build", "wettbewerb teilnehmen gross", "minecraft:stone_bricks", "Rahmen 64 Blöcke breit",
              "Frame 64 blocks wide", confirm=True),
            B("&6Sieger-Galerie", "&6Winners' gallery", "galerie", "minecraft:item_frame", "Alle Siegerbauten als kleine Modelle",
              "All winning builds as small models"),
        ]),
    ]))

    # ------------------------------------------------------------------ Ich & Fortschritt
    tabs.append(T("Ich & Fortschritt", "Me & Progress", "minecraft:experience_bottle", "Profil, Erfolge, Titel & Ranglisten", "Profile, achievements, titles & leaderboards", [
        "&bProfil: &fdein Steckbrief – Rang, Beruf, Firma, Läden, Erfolge, PvP. Andere ansehen: &e/profil <Name>&f.",
        "&eTitel: &fwerden hinter deinem Namen angezeigt – freigeschaltet durch Erfolge und Events.",
        "&aAufstieg: &fmit Spielzeit und Geld steigst du im Rang auf.",
        "&6Ranglisten: &fdie Reichsten, Fleißigsten, besten Kopfgeldjäger und größten Firmen.",
    ], [
        "&bProfile: &fyour profile – rank, job, company, shops, achievements, PvP. View others: &e/profile <name>&f.",
        "&eTitles: &fshown after your name – unlocked through achievements and events.",
        "&aRank up: &fplaytime and money let you climb the ranks.",
        "&6Leaderboards: &fthe richest, most hard-working, best bounty hunters and biggest companies.",
    ], [
        B("&bMein Profil", "&bMy profile", "profil", "minecraft:player_head", "Alles über dich auf einen Blick", "Everything about you at a glance"),
        B("&d🏅 Erfolge", "&d🏅 Achievements", "erfolge", "minecraft:nether_star"),
        B("&6Titel wählen", "&6Choose title", "titel", "minecraft:name_tag"),
        B("&aAufstieg", "&aRank up", "aufstieg", "minecraft:experience_bottle"),
        B("&6Ranglisten", "&6Leaderboards", "rangliste", "minecraft:gold_block"),
        B("Spielzeit", "Playtime", "spielzeit", "minecraft:clock"),
        B("Fortschritte (Minecraft)", "Advancements (Minecraft)", "", "minecraft:knowledge_book", type="advancements"),
        B("Hinsetzen", "Sit down", "sit", "minecraft:oak_stairs", "Auf Treppen, Stufen oder dem Boden", "On stairs, slabs or the ground"),
        B("Tipps an/aus", "Tips on/off", "tipps", "minecraft:lantern"),
    ]))

    # ------------------------------------------------------------------ Arena & Polizei
    arena_txt = text_of('&4Arena')
    pol_txt = text_of('&9Polizei')
    tabs.append(T("&cArena", "&cArena", "minecraft:iron_sword", "PvP & Wellen-Arena", "PvP & wave arena",
                  ["&4&lWellen-Arena"] + arena_txt, ["&4&lWave arena"] + TEXTS['&4Arena']['en'], [
        G("&6⚔ PvP-Arena", "&6⚔ PvP arena", "minecraft:diamond_sword", "1v1, 2v2, 3v3 – Wetten, Saisons, Rangliste", "1v1, 2v2, 3v3 – bets, seasons, ranking", [
            B("&6PvP-Menü", "&6PvP menu", "pvp", "minecraft:diamond_sword", "Anstellen, wetten, Rangliste", "Queue, bet, ranking"),
            B("&a1 gegen 1", "&a1 vs 1", "pvp anstellen 1v1", "minecraft:iron_sword"),
            B("&a2 gegen 2", "&a2 vs 2", "pvp anstellen 2v2", "minecraft:diamond_sword"),
            B("&a3 gegen 3", "&a3 vs 3", "pvp anstellen 3v3", "minecraft:netherite_sword"),
            B("&c⚔ Freie Kampfzone", "&c⚔ Free combat zone", "pvp frei", "minecraft:netherite_axe",
              "Immer PvP – wer stirbt, verliert seine Items!", "Always PvP – whoever dies loses their items!"),
            B("&bZuschauen", "&bSpectate", "pvp zuschauen", "minecraft:spyglass"),
            B("&cVerlassen", "&cLeave", "pvp verlassen", "minecraft:oak_door"),
        ], [L("&6PvP: &fKeine Kits – du kämpfst mit deiner Ausrüstung. &cWer fällt, lässt seine Items fallen&f – die Sieger dürfen sie einsammeln. "
              "Zuschauer können wetten, jeden Monat gibt es eine neue Saison. &cFreie Kampfzone: &fimmer PvP, jeder gegen jeden.", "")],
          ["&6PvP: &fno kits – you fight with your own gear. &cWhoever falls drops their items&f – the winners may collect them. "
           "Spectators can bet, every month there is a new season. &cFree combat zone: &falways PvP, everyone against everyone."]),
        B("&4Wellen-Arena", "&4Wave arena", "arena", "minecraft:iron_sword"),
        B("&aArena beitreten", "&aJoin arena", "arena beitreten", "minecraft:lime_dye"),
        B("&cArena verlassen", "&cLeave arena", "arena verlassen", "minecraft:red_dye"),
        B("&4Bandenkrieg", "&4Gang war", "bandenkrieg", "minecraft:tnt", "Große Bande in der Farmwelt – alle helfen mit", "Big gang in the farm world – everyone joins in"),
    ]))

    # ------------------------------------------------------------------ Polizei & Recht
    tabs.append(T("&9Polizei & Recht", "&9Police & Law", "minecraft:iron_bars", "Kopfgeld, Verwarnungen & Gefängnis", "Bounties, warnings & jail",
                  pol_txt, TEXTS['&9Polizei']['en'], [
        B("&9Polizeibrett", "&9Police board", "kopfgeld", "minecraft:iron_bars", "Aufträge für Kopfgeldjäger", "Contracts for bounty hunters"),
        B("&cFahndungsliste", "&cWanted list", "fahndung", "minecraft:skeleton_skull"),
        B("Meine Verwarnungen", "My warnings", "verwarnungen", "minecraft:paper"),
        G("&6Kopfgeldjäger", "&6Bounty hunter", "minecraft:crossbow", "Polizeibrett, Aufträge, Handschellen", "Police board, contracts, handcuffs", [
            B("&9Polizeibrett", "&9Police board", "kopfgeld", "minecraft:iron_bars"),
            B("Mein Auftrag", "My contract", "kopfgeld info", "minecraft:paper"),
            B("&aGefangenen abgeben", "&aHand over prisoner", "kopfgeld abgeben", "minecraft:chain"),
            C("Spieler abgeben...", "Hand over player...", "/kopfgeld abgeben ", "minecraft:chain"),
            B("Handschellen kaufen", "Buy handcuffs", "kopfgeld handschellen", "minecraft:chain", confirm=True),
            C("Kopfgeld erhöhen...", "Raise bounty...", "/kopfgeld erhoehen ", "minecraft:gold_ingot"),
            B("&cAuftrag aufgeben", "&cGive up contract", "kopfgeld aufgeben", "minecraft:barrier", confirm=True),
        ]),
        G("&9Verwarnungen & Gefängnis", "&9Warnings & jail", "minecraft:iron_bars", "Verwarnungen, Einspruch, stellen, Kaution",
          "Warnings, appeal, surrender, bail", [
            B("Meine Verwarnungen", "My warnings", "verwarnungen", "minecraft:paper"),
            B("&eEinspruch einlegen", "&eAppeal", "einspruch", "minecraft:writable_book"),
            B("&eMich stellen", "&eSurrender", "stellen", "minecraft:white_banner", confirm=True),
            B("Restzeit", "Time left", "strafe", "minecraft:clock"),
            B("Kaution zahlen", "Pay bail", "kaution", "minecraft:gold_ingot", confirm=True),
        ]),
    ]))

    # ------------------------------------------------------------------ Spieler (Spielerliste)
    tabs.append(T("Spieler", "Players", "minecraft:player_head", "Spieler online", "Players online",
                  ["&7Klicke einen Spieler an und wähle dann eine Aktion."], ["&7Click a player, then choose an action."], [
        B("&bProfil", "&bProfile", "profil %player%", "minecraft:player_head"),
        B("&dTPA senden", "&dSend TPA", "tpa %player%", "minecraft:ender_eye"),
        B("Zu mir holen", "Bring to me", "tpahere %player%", "minecraft:lead"),
        C("Nachricht", "Message", "/msg %player% ", "minecraft:paper"),
        C("Geld senden", "Send money", "/pay %player% ", "numismatics:cog", "Betrag in Spurs", "Amount in spurs"),
        B("&aAls Freund", "&aAdd friend", "freund %player%", "minecraft:poppy"),
        B("Grundstück besuchen", "Visit plot", "besuchen %player%", "minecraft:oak_door"),
        C("Paket schicken", "Send parcel", "/post senden %player% ", "minecraft:chest"),
        C("Vertrag anbieten", "Offer contract", "/vertrag anbieten %player% ", "minecraft:feather",
          "Betrag Stunden Vertragsstrafe Aufgabe", "amount hours penalty task"),
        B("&dTragen anfragen", "&dOffer a piggyback", "tragen %player%", "minecraft:lead", "Nur für Unterstützer", "Supporters only"),
        B("Ignorieren an/aus", "Toggle ignore", "ignorieren %player%", "minecraft:barrier"),
        B("&cSpieler melden", "&cReport player", "melden %player%", "minecraft:red_banner", "Grund, Orte und letzte Chat-Zeilen gehen ans Team", "Reason, places and recent chat lines go to the team"),
        B("Ins Team einladen", "Invite to team", "ftbteams party invite %player%", "minecraft:name_tag"),
    ], type="players"))

    # ------------------------------------------------------------------ Hilfe
    info = text_of('&bInfo')
    extra_de = ["", "&e&lHilfe", "&e/befehle &f– alle Befehle mit Kurzform  &e/faq &f– häufige Fragen  &e/support <Text> &f– Ticket ans Team",
                "&7Kurzbefehle: &e/fin &7Finanzen, &e/sf &7Schaufenster, &e/bp &7Baupläne, &e/gsm &7Grundstücksmarkt, &e/ld &7Läden, &e/vk &7Alles verkaufen"]
    extra_en = ["", "&e&lHelp", "&e/befehle &f– all commands with short form  &e/faq &f– frequent questions  &e/support <text> &f– ticket to the team",
                "&7Shortcuts: &e/fin &7finances, &e/sf &7shop window, &e/bp &7blueprints, &e/gsm &7land market, &e/ld &7shops, &e/vk &7sell all"]
    rules = text_of('Regeln')
    tabs.append(T("&6Unterstützen", "&6Support us", "minecraft:golden_apple", "Steamland unterstützen", "Support Steamland",
                  [L("&6Spenden halten den Server am Laufen. &fAls Dank gibt es den Rang &9Unterstützer &fmit rein optischen Extras – "
                     "kein Vorteil im Spiel (so wollen es auch die Regeln von Mojang).", ""),
                   L("&7Animierte Menü-Designs, eigener Menü-Hintergrund, Hüte, Umhänge & Begleiter (CosmeticsLite), Pferd in der Stadt, Freunde tragen – "
                     "und jede Spende startet einen Lohn-Boost für ALLE.", "")],
                  ["&6Donations keep the server running. &fAs a thank-you you get the &9Supporter &frank with purely cosmetic extras – "
                   "no gameplay advantage (as Mojang's rules require).",
                   "&7Animated menu themes, custom menu background, hats, capes & pets (CosmeticsLite), horse in the city, carry friends – "
                   "and every donation starts a wage boost for EVERYONE."], [
        B("&6💛 Spenden", "&6💛 Donate", "spenden", "minecraft:golden_apple", "Link zur Spendenseite", "Link to the donation page"),
        B("&d✦ Hüte, Umhänge & Begleiter", "&d✦ Hats, capes & pets", "cosmetics", "minecraft:leather_helmet", "Kosmetik-Menü für Unterstützer", "Cosmetics menu for supporters"),
        B("&d✦ Sonderangebote", "&d✦ Special offers", "sonderangebote", "minecraft:nether_star", "Kosmetik zu besonderen Anlässen – für alle", "Cosmetics on special occasions – for everyone"),
        B("&d✦ Unterstützer-Extras", "&d✦ Supporter extras", "kosmetik", "minecraft:amethyst_shard", "Pferd, Tragen, Kosmetik an einem Ort",
          "Horse, carrying, cosmetics in one place"),
        B("&6Pferd rufen", "&6Call horse", "reittier", "minecraft:saddle", "Stadt, Spawn, Shopwelt", "City, spawn, shop world"),
        C("Jemanden tragen...", "Carry someone...", "tragen", "minecraft:lead", "Der andere muss zustimmen", "They have to agree"),
        B("Absetzen", "Put down", "absetzen", "minecraft:feather"),
        B("&e💛 Spender-Wand", "&e💛 Donor wall", "spender", "minecraft:player_head"),
    ]))

    tabs.append(T("&bHilfe", "&bHelp", "minecraft:book", "Hilfe, Befehle & Regeln", "Help, commands & rules",
                  ["&6&lRegeln"] + rules + [""] + info + extra_de, ["&6&lRules"] + TEXTS['Regeln']['en'] + [""] + TEXTS['&bInfo']['en'] + extra_en, [
        B("&bHäufige Fragen", "&bFAQ", "faq", "minecraft:book"),
        B("&e⌨ Befehle & Kurzbefehle", "&e⌨ Commands & shortcuts", "befehle", "minecraft:knowledge_book",
          "Alle Befehle nach Themen, mit Kurzform – Klick führt aus. Teambefehle fürs Team.",
          "All commands by topic, with short form – click to run. Team commands for the team."),
        B("Alle Befehle im Chat", "All commands in chat", "hilfe", "minecraft:book"),
        B("&eRegeln ansehen", "&eView rules", "regeln", "minecraft:writable_book"),
        C("&dSupport-Ticket...", "&dSupport ticket...", "/support ", "minecraft:name_tag"),
        B("&9Discord beitreten", "&9Join Discord", "https://discord.gg/ct5fDkJ5hU", "minecraft:light_blue_dye", type="url"),
    ]))

    # ------------------------------------------------------------------ Einstellungen
    designs = [
        B("&5■ &dAbendrot &7(Standard)", "&5■ &dSunset &7(default)", "abend", "minecraft:purple_concrete", type="theme"),
        B("&8■ &fDunkel", "&8■ &fDark", "dunkel", "minecraft:black_concrete", type="theme"),
        B("&f■ Hell", "&f■ Light", "hell", "minecraft:white_concrete", type="theme"),
        B("&6■ Kupfer", "&6■ Copper", "kupfer", "minecraft:copper_block", type="theme"),
        B("&9■ Mitternacht", "&9■ Midnight", "mitternacht", "minecraft:blue_concrete", type="theme"),
        B("&2■ Moos", "&2■ Moss", "moos", "minecraft:moss_block", type="theme"),
        B("&e■ Pergament", "&e■ Parchment", "pergament", "minecraft:sandstone", type="theme"),
        B("&4■ Rubin", "&4■ Ruby", "rubin", "minecraft:red_concrete", type="theme"),
    ]
    animated = [
        B("&b❄ Winternacht", "&b❄ Winter Night", "winternacht", "minecraft:snow_block",
          "Animiert: Schneefall in drei Ebenen, Frost", "Animated: snowfall in three layers, frost", type="theme"),
        B("&3≈ Tiefsee", "&3≈ Deep Sea", "tiefsee", "minecraft:prismarine",
          "Animiert: Lichtstrahlen, Luftblasen, Wellen", "Animated: light rays, bubbles, waves", type="theme"),
        B("&6✹ Glut", "&6✹ Embers", "glut", "minecraft:magma_block",
          "Animiert: aufsteigende Funken, Hitze", "Animated: rising sparks, heat", type="theme"),
    ]
    premium = [
        B("&6✦ Dampfwerk", "&6✦ Steamworks", "dampfwerk", "minecraft:campfire",
          "Animiert: aufsteigender Dampf, glühender Kessel", "Animated: rising steam, glowing boiler", type="theme"),
        B("&b✦ Sternenkuppel", "&b✦ Star Dome", "sternenkuppel", "minecraft:amethyst_shard",
          "Animiert: Polarlicht, funkelnde Sterne, Sternschnuppen", "Animated: aurora, twinkling stars, shooting stars", type="theme"),
        B("&e✦ Zahnwerk", "&e✦ Clockwork", "zahnwerk", "create:cogwheel",
          "Animiert: große drehende Zahnräder", "Animated: big turning gears", type="theme"),
        B("&6✦ Stadtrat &7(Team)", "&6✦ City Council &7(team)", "stadtrat", "minecraft:gold_block",
          "Animiert: Goldglanz, pulsierender Rahmen, Funken", "Animated: golden sheen, pulsing frame, sparks", type="theme"),
        B("&d✦ Neonstadt", "&d✦ Neon City", "neonstadt", "minecraft:magenta_stained_glass",
          "Animiert: Synthwave-Gitter, Sonne, Neonrahmen", "Animated: synthwave grid, sun, neon frame", type="theme"),
        B("&d✦ Kirschblüte", "&d✦ Cherry Blossom", "kirschbluete", "minecraft:cherry_leaves",
          "Animiert: fallende Blütenblätter", "Animated: falling petals", type="theme"),
        B("&c✦ Schaltkreis", "&c✦ Circuit", "schaltkreis", "minecraft:redstone",
          "Animiert: Redstone-Impulse auf Leiterbahnen", "Animated: redstone pulses on traces", type="theme"),
    ]
    accents = [
        B("&6● Messing", "&6● Brass", "#E8A33D", "minecraft:gold_ingot", type="theme"),
        B("&b● Blau", "&b● Blue", "#4FC3F7", "minecraft:light_blue_dye", type="theme"),
        B("&a● Grün", "&a● Green", "#81C784", "minecraft:lime_dye", type="theme"),
        B("&c● Rot", "&c● Red", "#E57373", "minecraft:red_dye", type="theme"),
        B("&d● Lila", "&d● Purple", "#BA68C8", "minecraft:purple_dye", type="theme"),
        B("&7Server-Standard", "&7Server default", "reset", "minecraft:barrier", type="theme"),
    ]
    tabs.append(T("&dEinstellungen", "&dSettings", "minecraft:comparator", "Einstellungen & Designs", "Settings & themes", [
        "&fAlles hier gilt nur für dich und bleibt bei Updates erhalten.",
        "",
        "&6HUD: &fdie Info-Anzeige rechts am Bildschirm – Seite, Höhe, Größe, Deckkraft, Animationen und welche Bereiche du sehen willst.",
        "&dDesigns: &f8 Farbwelten für dieses Menü und das HUD – für alle.",
        "&6✦ Animierte Designs & eigener Hintergrund: &fab dem Rang &dOrdensschwester &f(auch &9Unterstützer &fund Team). Rein optisch.",
        "&7Eigene Bilder legst du in den Ordner &fconfig/steamland/hintergruende &7(PNG oder JPG).",
        "&7Menütaste ändern: Optionen → Steuerung → Tastenbelegung → &fSteamland&7.",
    ], [
        "&fEverything here only applies to you and is kept across updates.",
        "",
        "&6HUD: &fthe info display on the right – side, height, size, opacity, animations and which sections you see.",
        "&dThemes: &f8 colour schemes for this menu and the HUD – for everyone.",
        "&6✦ Animated themes & custom background: &ffrom the &dOrdensschwester &frank up (also &9supporters &fand team). Purely cosmetic.",
        "&7Put your own images into the folder &fconfig/steamland/hintergruende &7(PNG or JPG).",
        "&7Change the menu key: Options → Controls → Key Binds → &fSteamland&7.",
    ], [
        B("&6⚙ HUD-Einstellungen", "&6⚙ HUD settings", "hudsettings", "minecraft:spyglass", "Alles rund um die Info-Anzeige", "Everything about the info display",
          type="hudsettings"),
        G("&dDesigns", "&dThemes", "minecraft:painting", "8 Farbwelten", "8 colour schemes", designs),
        G("&6✦ Animierte Designs", "&6✦ Animated themes", "minecraft:nether_star",
          "10 Designs, ab dem Rang Ordensschwester", "10 animated themes – for Ordensschwestern, supporters & team", animated + premium,
          ["&6&lAnimierte Designs", "&fAls Dankeschön ab dem Rang &dOrdensschwester &f(und für &9Unterstützer &fund das Team).",
           "&7Rein optisch – kein Vorteil im Spiel. Gesperrte Designs zeigen ein Schloss."],
          ["&6&lAnimated themes", "&fA thank-you from the &dOrdensschwester &frank up (and for &9supporters &fand the team).",
           "&7Purely cosmetic – no gameplay advantage. Locked themes show a lock."]),
        B("&dEigener Hintergrund…", "&dCustom background…", "bgpick", "minecraft:painting",
          "Eigenes Bild (PNG/JPG) als Menü-Hintergrund – ab Ordensschwester", "Your own image (PNG/JPG) as menu background – Ordensschwester+", type="theme"),
        G("&eAkzentfarbe", "&eAccent colour", "minecraft:orange_dye", "Linien, Markierungen, Hover", "Lines, highlights, hover", accents),
        G("&bIcon-Stil", "&bIcon style", "minecraft:item_frame", "Wie die Symbole im Menü aussehen", "How the icons in the menu look", [
            B("Weich &7(Standard)", "Soft &7(default)", "icons:weich", "minecraft:white_wool", "Runde, sanfte Kacheln", "Round, gentle tiles", type="theme"),
            B("Messing", "Brass", "icons:messing", "minecraft:copper_block", "Kacheln mit Messingrand", "Tiles with a brass rim", type="theme"),
            B("Minecraft-Items", "Minecraft items", "icons:items", "minecraft:grass_block", "Klassische Gegenstände statt Symbole", "Classic items instead of symbols", type="theme"),
            B("&6✦ Gold", "&6✦ Gold", "icons:gold", "minecraft:gold_block", "Goldene Kacheln – ab Ordensschwester", "Golden tiles – Ordensschwester+", type="theme"),
            B("&6✦ Neon", "&6✦ Neon", "icons:neon", "minecraft:glow_ink_sac", "Leuchtende Umrisse – ab Ordensschwester", "Glowing outlines – Ordensschwester+", type="theme"),
            B("&6✦ Leuchtend", "&6✦ Glowing", "icons:leuchtend", "minecraft:glowstone", "Weiche Kacheln mit sanftem Pulsieren – ab Ordensschwester", "Soft tiles with a gentle pulse – Ordensschwester+", type="theme"),
        ], ["&fWeich, Messing und Minecraft-Items gibt es für alle.", "&6✦ Gold, Neon und Leuchtend: &fab dem Rang &dOrdensschwester &f(auch &9Unterstützer &fund Team). Rein optisch."],
           ["&fSoft, brass and Minecraft items are for everyone.", "&6✦ Gold, neon and glowing: &ffrom the &dOrdensschwester &frank up (also &9supporters &fand team). Purely cosmetic."]),
        B("&ePreise im Tooltip an/aus", "&ePrices in tooltip on/off", "pricetip", "minecraft:gold_nugget",
          "Shop- & Auktionspreise beim Drüberfahren", "Shop & auction prices on hover", type="theme"),
        B("Klassische Anzeige an/aus", "Classic sidebar on/off", "sidebar", "minecraft:item_frame", "Die einfache Anzeige rechts – nur ohne HUD sichtbar", "The simple display on the right – only visible without the HUD"),
        B("&eMenü-Animationen an/aus", "&eMenu animations on/off", "uianim", "minecraft:feather",
          "Übergänge, Hover-Effekte, Design-Animationen", "Transitions, hover effects, theme animations", type="theme"),
        B("&b✉ Neuigkeiten-Fenster an/aus", "&b✉ News on join on/off", "news umschalten", "minecraft:bell",
          "Fenster mit Serverupdates & Changelog", "Window with server updates & changelog"),
    ]))

    # ------------------------------------------------------------------ Admin: Spieler (aus alter Version, ergänzt)
    return restructure(tabs, team_tabs())


# ---------------------------------------------------------------- Aufbau der Seitenleiste
# Eigene Icons (assets/citybuildmenu/textures/gui/icons) und Farben der Hauptpunkte
ICONS = {
    "Start": "start",
    "Erste Schritte": "start_steps",
    "Questbuch": "start_quests",
    "Neuigkeiten": "start_news",
    "Jetzt": "start_now",
    "Barrierefreiheit": "settings_access",
    "Reisen": "travel",
    "Orte & Welten": "travel_places",
    "Zuhause": "travel_homes",
    "Teleport & Besuch": "travel_tp",
    "Grundstück": "plot",
    "Mein Grundstück": "plot_mine",
    "Kosten & Kasse": "plot_costs",
    "Bauen & Nachbarn": "plot_build",
    "Markt & Baupläne": "plot_market",
    "Team & Vermieten": "plot_team",
    "Geld & Beruf": "money",
    "Konto": "money_account",
    "Beruf": "money_job",
    "Stadtkasse": "money_city",
    "Handel": "trade",
    "Einkaufen": "trade_shop",
    "Markt & Aktionen": "trade_market",
    "Auktionshaus": "trade_auction",
    "Mein Laden": "trade_myshop",
    "Ladengebäude kaufen": "trade_lot",
    "Aufträge & Brett": "trade_jobs",
    "Firma": "trade_company",
    "Gemeinschaft": "community",
    "Freunde": "community_friends",
    "Post & Chat": "community_mail",
    "Spieler online": "community_online",
    "Vereine & Kultur": "community_clubs",
    "Polizei & Recht": "community_police",
    "Events": "events",
    "Aufgaben & Kalender": "events_tasks",
    "Events & Feste": "events_fests",
    "Glück & Belohnungen": "events_luck",
    "Abenteuer": "events_adventure",
    "Arena": "events_arena",
    "Wahl & Wettbewerb": "events_vote",
    "Mein Profil": "profile",
    "Profil & Erfolge": "profile_me",
    "Aufstieg & Ranglisten": "profile_rank",
    "Spenden": "donate",
    "Unterstützen": "donate_support",
    "Kosmetik & Extras": "donate_cosmetics",
    "Hilfe": "help",
    "Fragen & Support": "help_faq",
    "Befehle": "help_commands",
    "Regeln": "help_rules",
    "Einstellungen": "settings",
    "Aussehen": "settings_look",
    "Anzeige & Hinweise": "settings_display",
    "Sprachchat": "settings_voice",
    "Team": "team",
    "Admin": "admin",
}
# Team- und Admin-Seiten heißen kurz und könnten sich mit Spieler-Seiten überschneiden
TEAM_ICONS = {"Spieler": "team_players", "Werkzeuge": "team_tools", "Stadt": "admin_city", "Server": "admin_server"}
COLORS = {"Start": "#2FA39A", "Reisen": "#3B7DD8", "Grundstück": "#4E9F3D", "Geld & Beruf": "#C08A22", "Handel": "#D46F28", "Gemeinschaft": "#D24D67", "Events": "#9356C9", "Mein Profil": "#5466DB", "Spenden": "#D9A520", "Hilfe": "#3E98BF", "Einstellungen": "#6F7C84", "Team": "#2B8A5A", "Admin": "#B83A2E"}


EMOJI = "⌂✎▤🎉🗝🎰🗳🏁💛✦⚙⬆⌨✉🏅⚔⚒▦⛃◐➜♪⌕☰☑"


def unify(s):
    """„Spielerläden“ und „Läden“ sind dasselbe System – überall nur noch „Läden“."""
    for a, z in (("Spielerläden", "Läden"), ("Spielerladen", "Laden"), ("Player shops", "Shops"), ("player shops", "shops"),
                 ("player shop", "shop"), ("⌂ ", ""), ("▤ ", ""), ("&6✦ ", "&6")):
        s = s.replace(a, z)
    return s


def tidy(b):
    """Einheitliche Beschriftung: keine Symbole vor dem Namen, „…“ nur bei Eingabe-Fenstern."""
    import re as _re
    if b.get("type") != "theme" and b.get("label"):
        lab = b["label"]
        for ch in EMOJI:
            lab = lab.replace(ch + " ", "").replace(ch, "")
        lab = _re.sub(r"(&[0-9a-fk-or])+\s+", lambda m: m.group(0).strip(), lab)
        lab = lab.replace("...", "…").strip()
        if b["type"] != "form" and lab.endswith("…") and b["type"] != "chat":
            lab = lab.rstrip("…").rstrip()
        b["label"] = lab
    for t in ("label", "tooltip"):
        if b.get(t):
            b[t] = unify(b[t])
    if b.get("text"):
        b["text"] = [unify(x) for x in b["text"]]
    for x in b.get("buttons", []):
        tidy(x)
    b.pop("_id", None)
    return b


def restructure(old_tabs, team):
    """Ordnet die Knöpfe aus build() in Hauptpunkte mit Unterseiten.
    Jeder Knopf wird über seinen Befehl gefunden, jede Gruppe über ihren deutschen Namen."""
    import copy
    pool_b, pool_g, pool_t = {}, {}, {}

    def walk(bs):
        for b in bs:
            if b["type"] == "group":
                pool_g.setdefault(b["_id"], b)
                walk(b["buttons"])
            else:
                pool_b.setdefault((b["type"], b.get("value", "")), b)
    for t in old_tabs + team:
        pool_t[t["_id"]] = t
        walk(t["buttons"])
    used = set()

    def btn(value, type=None):
        for (ty, v), b in pool_b.items():
            if v == value and (type is None or ty == type):
                used.add((ty, v))
                return copy.deepcopy(b)
        raise KeyError("Knopf fehlt: " + value)

    def grp(gid, inline=False):
        g = pool_g[gid]
        for x in g["buttons"]:
            used.add((x["type"], x.get("value", "")))
        return copy.deepcopy(g["buttons"] if inline else g)

    def grp_text(gid):
        return list(pool_g[gid].get("text") or [])

    def text(tid):
        return list(pool_t[tid]["text"])

    def sub(sec, de, en, icon, desc_de, desc_en, buttons, txt=None, live="", title_de=None, title_en=None, type="info"):
        own = (TEAM_ICONS if sec in ("Team", "Admin") else ICONS).get(de)
        item = icon
        if own:
            icon = "citybuildmenu:icons/" + own
        flat = []
        for b in buttons:
            flat.extend(b if isinstance(b, list) else [b])
        t = {"name": L(de, en), "icon": icon, "item": item, "type": type, "title": L(title_de or de, title_en or en),
             "text": [unify(x) for x in (txt or [])], "buttons": [tidy(b) for b in flat], "section": sec,
             "desc": L(desc_de, desc_en)}
        if live:
            t["live"] = live
        return t

    sections, tabs = [], []

    def section(de, en, icon, title_de, title_en, text_de, text_en, badge="", team_only=False, admin_only=False):
        item = icon
        if de in ICONS:
            icon = "citybuildmenu:icons/" + ICONS[de]
        s = {"name": L(de, en), "icon": icon, "item": item, "title": L(title_de, title_en), "text": L(text_de, text_en), "color": COLORS.get(de, "")}
        if badge:
            s["badge"] = badge
        if team_only:
            s["teamOnly"] = True
        if admin_only:
            s["adminOnly"] = True
        sections.append(s)
        return s["name"]

    # 1 ------------------------------------------------------------ Start
    S = section("Start", "Start", "minecraft:compass", "Willkommen auf Steamland!", "Welcome to Steamland!",
                ["Hier siehst du auf einen Blick, wie es dir geht. Klicke eine Karte an, um hinzukommen.",
                 "&7Das Menü öffnest du mit der Taste &e%key%&7. Oben kannst du suchen oder einfach eine Frage stellen."],
                ["See at a glance how you're doing. Click a card to open it.",
                 "&7Open this menu with the &e%key% &7key. Use the search at the top, or simply ask a question.",
                 "&7Commands on this server are in German – the menu buttons run them for you."])
    start = pool_t["Start"]
    tabs.append(sub(S, "Jetzt", "Right now", "minecraft:clock", "Belohnungen abholen, Vorschläge, Wegweiser",
                    "Collect rewards, suggestions, waypoint",
                    [B("&aAlles abholen", "&aCollect everything", "abholen", "minecraft:chest",
                       "Pakete, Aufgaben, Serie und Verkäufe auf einmal", "Parcels, tasks, streak and sales at once"),
                     B("&6Was lohnt sich jetzt?", "&6What pays off now?", "lohnt", "minecraft:clock",
                       "Drei Vorschläge, passend zu dir und zur Uhrzeit", "Three suggestions that fit you and the time of day"),
                     B("&bWegweiser", "&bWaypoint", "wegweiser", "minecraft:compass",
                       "Pfeil zu einem Ort oder zur nächsten Quest", "Arrow to a place or to the next quest"),
                     B("&dQuest der Woche", "&dQuest of the week", "questwoche", "minecraft:nether_star",
                       "Eine Aufgabe für alle, jede Woche neu", "One task for everyone, new every week")],
                    [L("&aWartet etwas auf dich? &fHier holst du es mit einem Klick ab.", "&aIs something waiting for you? &fCollect it here with one click."),
                     L("&bWegweiser: &fDer Pfeil in der Info-Leiste dreht sich mit und zeigt die Entfernung.",
                       "&bWaypoint: &fthe arrow in the info panel turns with you and shows the distance.")], live="collect"))
    tabs.append(sub(S, "Erste Schritte", "First steps", "minecraft:compass", "Die ersten fünf Schritte und die Starthilfe",
                    "The first five steps and the beginner's guide",
                    [btn("trigger cb_land"), btn("gs"), btn("job"), btn("leitfaden"),
                     B("&bRundfahrt", "&bCity tour", "rundfahrt", "minecraft:minecart",
                       "Die Kamera zeigt dir Spawn, Güterbahnhof, Shopwelt und Arena", "The camera shows you spawn, freight yard, shop world and arena"),
                     [b for b in copy.deepcopy(start["buttons"]) if b["type"] == "group"], btn("spawn")],
                    start["text"], live="plot", title_de="Willkommen auf Steamland!", title_en="Welcome to Steamland!"))
    tabs.append(sub(S, "Questbuch", "Quest book", "ftbquests:book", "Die Geschichte von Steamland, Schritt für Schritt",
                    "The story of Steamland, step by step",
                    [btn("quests"), btn("leitfaden"),
                     B("&eChronik", "&eChronicle", "chronik", "minecraft:written_book",
                       "Die Geschichte bisher zum Nachlesen", "Read the story so far again")],
                    [L("&6Hauptgeschichte: &fBürgermeisterin &6Ada&f, Ingenieur &bBruno&f und Händlerin &dLotte&f führen dich durch Steamland.",
                       "&6Main story: &fmayor &6Ada&f, engineer &bBruno&f and merchant &dLotte&f guide you through Steamland."),
                     L("&dDein erster Fall: &fDie Turmuhr steht still. Du sammelst Spuren, verhörst Zeugen und triffst eigene Entscheidungen.",
                       "&dYour first case: &fThe tower clock has stopped. Collect clues, question witnesses and make your own decisions."),
                     L("&bAußerdem im Buch: &f16 Berufspfade, 20 Rätsel mit Hinweisen, 17 Tagebuchseiten und Lottes tägliche Tauschbude.",
                       "&bAlso in the book: &f16 job paths, 20 riddles with hints, 17 diary pages and Lotte's daily swap shop."),
                     L("&eLeitfaden: &fdas Nachschlagewerk zu allen Systemen, ganz vorne im Buch.",
                       "&eGuide: &fthe reference for every system, right at the front of the book."),
                     L("&7Gelbe Befehle in den Quests kannst du anklicken. Deine nächste Quest siehst du auch in der Info-Leiste.",
                       "&7Yellow commands in the quests are clickable. Your next quest also shows in the info panel.")], live="quests"))
    tabs.append(sub(S, "Neuigkeiten", "News", "minecraft:bell", "Serverupdates, Umfragen und verpasste Nachrichten",
                    "Server updates, polls and missed messages",
                    [btn("news"),
                     B("&6Steamland-Zeitung", "&6Steamland Gazette", "zeitung", "minecraft:paper",
                       "Jeden Sonntag eine neue Ausgabe", "A new issue every Sunday"), btn("nachrichten")],
                    [L("&bNeuigkeiten: &fUpdates, Umfragen und der Changelog des Servers.",
                       "&bNews: &fupdates, polls and the server changelog."),
                     L("&bBenachrichtigungen: &fNachrichten, die du verpasst hast, während du offline warst.",
                       "&bNotifications: &fmessages you missed while you were offline.")], live="notes"))

    # 2 ------------------------------------------------------------ Reisen
    S = section("Reisen", "Travel", "minecraft:ender_pearl", "Reisen", "Travel",
                ["Welten, Warps, dein Zuhause und Teleports zu anderen Spielern."],
                ["Worlds, warps, your homes and teleports to other players."])
    tabs.append(sub(S, "Orte & Welten", "Places & worlds", "minecraft:beacon", "Spawn, Stadt, Farmwelten, Shopwelt und Warps",
                    "Spawn, city, farm worlds, shop world and warps",
                    [btn("spawn"), btn("stadt"), btn("farmwelt"), btn("farmnether"), btn("trigger cb_shop"), btn("warps"), btn("rtp"),
                     B("&bBahnnetz", "&bRail network", "bahnhof", "minecraft:rail",
                       "Alle Bahnhöfe und Linien, mit Wegweiser", "All stations and lines, with directions"),
                     B("&eFahrkarten", "&eTickets", "fahrkarte", "minecraft:paper",
                       "Fahrkarte kaufen oder automatisch kaufen lassen", "Buy a ticket or have it bought automatically"),
                     B("&6Bahntrassen", "&6Rail corridors", "bahntrasse", "minecraft:powered_rail",
                       "Strecken, die für Züge frei bleiben", "Routes that stay free for trains"),
                     B("&bMeine Luftschiffe", "&bMy airships", "luftschiff", "minecraft:elytra",
                       "Zulassen, einlagern und zurückholen", "Register, store and bring back"),
                     B("&cStörungsmelder", "&cFault reporter", "stoerungen", "minecraft:minecart",
                       "Welche deiner Züge stehen gerade fest?", "Which of your trains are stuck right now?")],
                    text_of('Welten')))
    tabs.append(sub(S, "Zuhause", "Homes", "minecraft:red_bed", "Homes setzen und hinreisen", "Set homes and travel there",
                    [grp("Zuhause", True)],
                    [L("&eHomes: &fdu kannst mehrere Homes mit eigenem Namen setzen.", "&eHomes: &fyou can set several homes with their own names.")]))
    tabs.append(sub(S, "Teleport & Besuch", "Teleport & visits", "minecraft:ender_eye", "TPA, zurück, Todesort, Grundstücke besuchen",
                    "TPA, back, death point, visit plots",
                    [btn("tpa %player%"), btn("tpahere %player%"), btn("besuchen %player%"), grp("Teleport & Besuch", True)[2:4],
                     btn("adressbuch"),
                     B("&6Beliebteste Grundstücke", "&6Most popular plots", "gaestebuch beliebt", "minecraft:poppy",
                       "Nach Likes sortiert, Klick besucht", "Sorted by likes, click to visit"),
                     B("&dStadtviertel", "&dCity districts", "viertel", "minecraft:brick",
                       "Namen, Stil und Rangliste der Viertel", "Names, style and ranking of the districts"),
                     B("&aNachbarschaft", "&aNeighbourhood", "nachbarn", "minecraft:oak_fence",
                       "Wer wohnt nebenan? Nachricht an alle Nachbarn", "Who lives next door? Message all neighbours"),
                     B("&dVerschönern", "&dBeautify", "verschoenern", "minecraft:glow_item_frame",
                       "Straßenname, Leuchtschild, Denkmal, Feuerwerk", "Street name, neon sign, monument, fireworks"),
                     B("&dGästebuch hier", "&dGuest book here", "gaestebuch", "minecraft:writable_book",
                       "Gruß oder Like auf dem Grundstück, auf dem du stehst", "Leave a greeting or like on the plot you are standing on")],
                    [L("&fSpieler anklicken, dann &eTPA&f, &eZu mir holen &foder &eGrundstück besuchen&f. TPA muss der andere annehmen.",
                       "&fClick a player, then &eTPA&f, &eBring to me &for &eVisit plot&f. The other player has to accept a TPA."),
                     L("&eZum Todesort: &fnach dem Tod in Farmwelt, Nether oder End – kostet eine kleine Gebühr.",
                       "&eTo death point: &fafter dying in the farm world, Nether or End – costs a small fee.")], type="players"))
    for v in ("tpa {spieler}", "tpahere {spieler}", "besuchen {spieler}"):
        used.add(("form", v))

    # 3 ------------------------------------------------------------ Grundstück
    S = section("Grundstück", "Plot", "minecraft:golden_shovel", "Dein Grundstück", "Your plot",
                ["Land finden, claimen, verwalten und bezahlen. &aDie ersten 4 Chunks sind gratis."],
                ["Find, claim, manage and pay for land. &aThe first 4 chunks are free."], badge="badge.plot")
    tabs.append(sub(S, "Mein Grundstück", "My plot", "minecraft:grass_block", "Hinreisen, Grenzen, Rechte, Besucher",
                    "Go there, borders, permissions, visitors",
                    [btn("gs"), btn("trigger cb_land"),
                     B("&a▦ Grundstücks-Karte", "&a▦ Plot map", "grundstueckskarte", "minecraft:filled_map",
                       "Eigene, fremde und freie Chunks mit Preis", "Own, foreign and free chunks with price"),
                     btn("gs grenzen"), btn("gs rechte"),
                     B("&eMaschinen-Anzeige", "&eMachine load", "maschinen", "create:cogwheel",
                       "Wie stark belastet dein Land den Server?", "How much does your land strain the server?"),
                     grp("Verwaltung", True),
                     B("&dMein Gästebuch", "&dMy guest book", "gaestebuch meins", "minecraft:writable_book",
                       "Grüße und Likes deiner Besucher", "Greetings and likes from your visitors")],
                    text_of('Grundstück kurz'), live="plot"))
    tabs[-1]["buttons"][0]["label"] = L("&aZu meinem Grundstück", "&aTo my plot")
    tabs.append(sub(S, "Bauen & Nachbarn", "Building & neighbours", "minecraft:bricks", "Bautagebuch, Farbberater, Straßen, Strom, Führungen",
                    "Building diary, colour adviser, roads, power, tours",
                    [B("&bBautagebuch", "&bBuilding diary", "bautagebuch", "minecraft:spyglass",
                       "Bilder deines Grundstücks, vorher und nachher im Vergleich", "Pictures of your plot, before and after side by side"),
                     B("&dFarbberater", "&dColour adviser", "farben", "minecraft:brush",
                       "Findet passende Blöcke zum Block in deiner Hand", "Finds blocks that match the block in your hand"),
                     B("&6Straßen der Stadt", "&6City roads", "strassen", "minecraft:lantern",
                       "Geplante und fertige Straßen mit Verlauf", "Planned and finished roads with their route"),
                     B("&aViertel-Garten", "&aCommunity garden", "garten", "minecraft:wheat",
                       "Gemeinsam pflanzen und ernten, hilft deinem Viertel", "Plant and harvest together, helps your district"),
                     B("&eStrom", "&ePower", "strom", "minecraft:lightning_rod",
                       "Übrige Energie an Nachbarn verkaufen oder bei ihnen einkaufen", "Sell spare energy to neighbours or buy from them"),
                     B("&6Fabrik-Führungen", "&6Factory tours", "fuehrung", "create:cogwheel",
                       "Technik anderer Spieler ansehen oder die eigene zeigen", "See other players' machines or show your own"),
                     B("&bBahnhof-Baukasten", "&bStation kit", "bahnhof baukasten", "create:track_station",
                       "Drei fertige Baupläne, passend für Create-Züge", "Three ready-made blueprints that fit Create trains")],
                    [L("&6Straßen: &fsobald genug Nachbarn nah beieinander wohnen, baut die Stadt von selbst eine Straße. 24 Stunden vorher wird sie angekündigt.",
                       "&6Roads: &fas soon as enough neighbours live close together, the city builds a road on its own. It is announced 24 hours ahead."),
                     L("&bBautagebuch: &fmach das zweite Bild mit „Gleicher Blick“, dann passt der Vergleich genau.",
                       "&bBuilding diary: &ftake the second picture with “Same view” so the comparison lines up exactly.")]))
    tabs.append(sub(S, "Kosten & Kasse", "Costs & fund", "minecraft:gold_block", "Gebühren, Rechnungen, Kasse, Urlaub",
                    "Fees, bills, fund, vacation",
                    [btn("finanzen"), btn("finanzen bezahlen"), grp("Kasse & Urlaub", True)], grp_text("Kasse & Urlaub"), live="bills"))
    tabs.append(sub(S, "Markt & Baupläne", "Market & blueprints", "minecraft:paper", "Grundstücke kaufen, verkaufen, Baupläne zurückholen",
                    "Buy and sell plots, get blueprints back",
                    [grp("⌂ Grundstücksmarkt", True), btn("bauplaene")],
                    grp_text("⌂ Grundstücksmarkt") + [L("&bBaupläne: &fwird ein Grundstück gelöscht, bleibt es 90 Tage als Create-Bauplan erhalten.",
                                                        "&bBlueprints: &fwhen a plot is deleted, it is kept as a Create schematic for 90 days.")],
                    live="blueprints"))
    tabs.append(sub(S, "Team & Vermieten", "Team & renting", "minecraft:white_banner", "Land mit Freunden teilen oder vermieten",
                    "Share land with friends or rent it out",
                    [grp("Team"), grp("Vermieten")],
                    [L("&bTeam: &falle im Team bauen auf allen Grundstücken des Teams.", "&bTeam: &feveryone in the team can build on all team plots.")]
                    + grp_text("Vermieten")))

    # 4 ------------------------------------------------------------ Geld & Beruf
    S = section("Geld & Beruf", "Money & job", "numismatics:cog", "Geld & Beruf", "Money & job",
                ["Dein Konto, dein Beruf und die Stadtkasse."], ["Your account, your job and the city treasury."])
    tabs.append(sub(S, "Konto", "Account", "numismatics:cog", "Bank, einzahlen, abheben, Geld senden, verkaufen",
                    "Bank, deposit, withdraw, send money, sell",
                    [btn("bank"), B("&6▤ Kontoauszug", "&6▤ Account statement", "kontoauszug", "minecraft:book",
                                    "Einnahmen und Ausgaben der letzten 7 Tage als Diagramm", "Income and spending of the last 7 days as a chart"),
                     B("&6Kassenbons", "&6Receipts", "kassenbons", "minecraft:paper",
                       "Jeder Einkauf mit Laden, Ware und Preis", "Every purchase with shop, goods and price"),
                     grp("Bank & Geld", True), btn("verkaufen"),
                     B("&6⛃ Wirtschaftslage", "&6⛃ Economy status", "wirtschaft", "minecraft:gold_ingot",
                       "Wie gut gerade Löhne und Ankauf sind", "How good wages and buying prices are right now"),
                     B("&6Stadtkredit", "&6City loan", "kredit", "minecraft:gold_ingot",
                       "Rückzahlung in Tagesraten", "Paid back in daily instalments"),
                     B("&6Festgeld", "&6Fixed deposit", "festgeld", "minecraft:gold_block",
                       "7 oder 30 Tage, mit Zinsen", "7 or 30 days, with interest")], text_of('Konto'), live="money"))
    tabs.append(sub(S, "Beruf", "Job", "minecraft:iron_pickaxe", "Beruf wählen, Job-Aufträge, Schatzkarte",
                    "Choose a job, job quests, treasure map",
                    [btn("job"),
                     B("&6Spezialisierung", "&6Specialisation", "spezialisierung", "minecraft:compass",
                       "Ab Level 25: einer von zwei Wegen, mehr Lohn", "From level 25: one of two paths, higher wages"),
                     btn("job auftraege"),
                     B("&aPartnerauftrag", "&aPartner order", "partnerauftrag", "minecraft:writable_book",
                       "Zwei passende Berufe erledigen zusammen einen kleinen Auftrag", "Two matching jobs complete a small order together"),
                     B("&6Meisterprüfung", "&6Master exam", "meisterpruefung", "minecraft:gold_ingot",
                       "Ab Level 50: drei Aufgaben, dafür Urkunde, Wandbehang und Titel", "From level 50: three tasks for a certificate, a wall banner and a title"),
                     B("&6Große Zugladung", "&6Big train load", "zugladung", "minecraft:chest_minecart",
                       "Einmal pro Woche liefern alle gemeinsam", "Once a week everyone delivers together"),
                     B("&6Güterbahnhof", "&6Freight yard", "gueterbahnhof", "minecraft:chest_minecart",
                       "Logistiker: Lieferungen hier abgeben", "Logisticians: hand in deliveries here"),
                     B("&bLuftfracht", "&bAir freight", "luftfracht", "minecraft:feather",
                       "Logistiker: Fracht mit dem eigenen Luftschiff fliegen", "Logisticians: fly cargo with your own airship"),
                     B("&eSchatzkarten-Sammlung", "&eTreasure map collection", "schatzkarte arten", "minecraft:brush",
                       "Alle Arten und deine Funde", "All kinds and your finds"),
                     grp("Beruf: mehr", True)],
                    [L("&aBeruf: &fmit einem Beruf verdienst du bei jeder passenden Arbeit Geld und steigst im Level auf.",
                       "&aJob: &fwith a job you earn money for every matching task and level up."),
                     L("&eJob-Aufträge: &fjeden Tag 3 neue Aufträge für deinen Beruf.", "&eJob quests: &f3 new quests for your job every day."),
                     L("&6Holzfäller: &fBäume fallen beim Fällen um – bezahlt wird jeder Stamm.",
                       "&6Lumberjack: &ftrees fall over when you chop them – every log is paid.")], live="job"))
    tabs.append(sub(S, "Stadtkasse", "City treasury", "minecraft:gold_block", "Kasse der Stadt ansehen und spenden",
                    "View and donate to the city treasury", [grp("Stadtkasse", True)],
                    [L("&6Stadtkasse: &fdavon bezahlt die Stadt Aufträge und Projekte. Jeder kann spenden.",
                       "&6City treasury: &fthe city pays orders and projects from it. Anyone can donate.")]))

    # 5 ------------------------------------------------------------ Handel
    S = section("Handel", "Trade", "minecraft:emerald", "Handel", "Trade",
                ["Einkaufen, verkaufen und dein eigener Laden."], ["Buy, sell and run your own shop."])
    ein = pool_t["Einkaufen"]
    tabs.append(sub(S, "Einkaufen", "Shopping", "minecraft:emerald", "Stadtladen, Schaufenster, Läden, Wochenware",
                    "City store, shop window, shops, weekly goods",
                    [btn("shop"), btn("schaufenster"), btn("laeden"), btn("wochenware"), btn("restposten"), btn("woher"), btn("koepfe"),
                     btn("trigger cb_shop")],
                    [l for l in ein["text"] if "uktion" not in l], live="shops"))
    tabs.append(sub(S, "Markt & Aktionen", "Market & specials", "minecraft:red_wool", "Wochenmarkt, Bauplan-Börse, Einkaufsliste, Stempeljagd",
                    "Weekly market, blueprint market, shopping list, stamp hunt",
                    [B("&6Wochenmarkt", "&6Weekly market", "wochenmarkt", "minecraft:red_wool",
                       "Einmal pro Woche kaufen oder kostenlos einen Stand bekommen", "Once a week: shop around or get a free stall"),
                     B("&bBauplan-Börse", "&bBlueprint market", "bauplanboerse", "minecraft:writable_book",
                       "Create-Baupläne anderer Spieler kaufen oder eigene verkaufen", "Buy other players' Create blueprints or sell your own"),
                     B("&aEinkaufsliste", "&aShopping list", "einkaufsliste", "minecraft:paper",
                       "Bauplan in die Hand: zeigt fehlendes Material und die günstigste Quelle", "Hold a blueprint: shows missing materials and the cheapest source"),
                     B("&eStempeljagd", "&eStamp hunt", "stempeljagd", "minecraft:honeycomb",
                       "Versteckte Stempel in den Läden suchen und beim Verlosen gewinnen", "Find hidden stamps in the shops and win the draw"),
                     B("&eWünsche an Läden", "&eRequests to shops", "wuensche", "minecraft:feather",
                       "Sag einem Laden, was du dort kaufen würdest", "Tell a shop what you would buy there"),
                     B("&6Sammelkasse", "&6Crowd fund", "sammelkasse", "minecraft:bricks",
                       "Gemeinsam Geld für ein Bauvorhaben sammeln", "Collect money together for a building project")],
                    [L("&6Wochenmarkt: &fbewirb dich vorher, verlost wird einen Tag vor dem Markt. Den Termin zeigt das Fenster.",
                       "&6Weekly market: &fapply in advance, the draw is one day before the market. The window shows the date."),
                     L("&bBauplan-Börse: &fder Käufer bekommt eine Schablone. Das Material bringt er selbst mit.",
                       "&bBlueprint market: &fthe buyer gets a schematic and brings the materials."),
                     L("&6Sammelkasse: &fklappt es nicht bis zum Ende der Laufzeit, bekommen alle ihr Geld zurück.",
                       "&6Crowd fund: &fif the goal isn't reached in time, everyone gets their money back.")]))
    tabs.append(sub(S, "Auktionshaus", "Auction house", "minecraft:bell", "Kaufen, verkaufen, abholen, Merkliste",
                    "Buy, sell, collect, watchlist",
                    [btn("ah"), btn("ah verkaufen {preis}"),
                     B("&6Auktionen mit Geboten", "&6Auctions with bids", "auktion", "minecraft:bell",
                       "Bieten und versteigern, Laufzeit 6, 24 oder 72 Stunden", "Bid and sell, running 6, 24 or 72 hours"), grp("Abholfach & Merkliste", True)],
                    [l for l in ein["text"] if "uktion" in l]))
    mg = pool_t["Mein Geschäft"]
    tabs.append(sub(S, "Mein Laden", "My shop", "minecraft:oak_sign", "Eigenen Laden anmelden, öffnen, schließen, Statistik",
                    "List your shop, open, close, statistics",
                    [btn("laden meine"), btn("laden neu"), btn("laden offen"), btn("laden zu"),
                     B("&6Verkaufs-Statistik", "&6Sales statistics", "laden statistik", "minecraft:gold_ingot",
                       "Einnahmen pro Tag, beste Ware, Ausverkauftes", "Income per day, best product, sold out goods"), btn("laden hilfe")], mg["text"][:3]))
    tabs.append(sub(S, "Ladengebäude kaufen", "Buy a storefront", "minecraft:oak_door", "Fertige Läden der Stadt in der Shopwelt",
                    "Ready-made city shops in the shop world", [grp("Ladengebäude", True)], [mg["text"][0]]))
    tabs.append(sub(S, "Aufträge & Brett", "Jobs & board", "minecraft:feather", "Auftragsbrett, Verträge, Schwarzes Brett, Handelschat",
                    "Job board, contracts, notice board, trade chat",
                    [grp("Aufträge & Verträge", True),
                     B("&6Lieferverträge", "&6Supply contracts", "liefervertrag", "minecraft:barrel",
                       "Jede Woche dieselbe Ware für denselben Preis", "The same goods for the same price every week"), btn("brett"), grp("Aushang machen"), btn("handel {text}")], mg["text"][3:]))
    tabs.append(sub(S, "Firma", "Company", "minecraft:gold_block", "Firma mit gemeinsamer Kasse", "Company with a shared account",
                    [grp("Firma", True),
                     B("&6Firmen-Aufträge", "&6Company orders", "firma auftraege", "minecraft:chest_minecart",
                       "Jede Woche drei Großaufträge für die ganze Firma", "Three big orders for the whole company every week"),
                     B("&6Firmen-Büro", "&6Company office", "firma buero", "minecraft:lectern",
                       "Rollen, Wochenlohn und Tageslimit", "Roles, weekly wage and daily limit"),
                     B("&6Firmen-Kontoauszug", "&6Company statement", "firma auszug", "minecraft:paper",
                       "Alle Buchungen vom Firmenkonto", "Every booking on the company account")],
                    [L("&6Firma: &fgemeinsame Kasse, eigener Chat (/fc) und ein Kürzel vor dem Namen.",
                       "&6Company: &fshared account, own chat (/fc) and a tag in front of your name.")]))

    # 6 ------------------------------------------------------------ Gemeinschaft
    S = section("Gemeinschaft", "Community", "minecraft:poppy", "Gemeinschaft", "Community",
                ["Freunde, Post, Chat und alle Spieler, die gerade online sind."],
                ["Friends, mail, chat and everyone who is online right now."], badge="badge.community")
    fp = pool_t["Freunde & Post"]
    tabs.append(sub(S, "Freunde", "Friends", "minecraft:poppy", "Freunde hinzufügen, Anfragen, besuchen",
                    "Add friends, requests, visit",
                    [btn("freunde"), btn("freund {spieler}"), btn("freunde anfragen"),
                     B("&dPaten", "&dMentors", "pate", "minecraft:poppy",
                       "Erfahrene Spieler helfen Neulingen", "Experienced players help newcomers"),
                     B("&cDanke sagen", "&cSay thanks", "danke", "minecraft:poppy",
                       "Einmal am Tag, sichtbar auf der Karte des Spielers", "Once a day, shown on the player's card")], fp["text"][:1], live="friends"))
    tabs.append(sub(S, "Post & Chat", "Mail & chat", "minecraft:chest", "Briefkasten, Pakete, Chat-Kanäle, Werben",
                    "Mailbox, parcels, chat channels, referrals",
                    [btn("post"), btn("post senden {spieler} {betrag} {nachricht}"), grp("Chat & Kontakte", True),
                     B("&bRuhe-Modus", "&bQuiet mode", "ruhe", "minecraft:white_wool",
                       "Keine Einladungen, Tipps und Nachrichten, alles kommt später", "No invites, tips or messages, you get them later")], fp["text"][1:], live="mail"))
    tabs.append(sub(S, "Vereine & Kultur", "Clubs & culture", "minecraft:white_banner", "Vereine, Quests von Spielern, Bibliothek, Stadtradio",
                    "Clubs, player quests, library, city radio",
                    [B("&dVereine", "&dClubs", "vereine", "minecraft:white_banner",
                       "Wappen, Kasse, Brett und Termine mit Gleichgesinnten", "Crest, fund, notice board and dates with like-minded players"),
                     B("&6Quests von Spielern", "&6Player quests", "spielerquest", "minecraft:writable_book",
                       "Aufgaben anderer Spieler annehmen oder selbst eine ausschreiben", "Take on tasks from other players or post your own"),
                     B("&eStadtbibliothek", "&eCity library", "bibliothek", "minecraft:bookshelf",
                       "Bücher von Spielern ausleihen und eigene einreichen", "Borrow books by players and submit your own"),
                     B("&bStadtradio", "&bCity radio", "stadtradio", "minecraft:jukebox",
                       "Lieder aus Notenblöcken aufnehmen und wünschen", "Record note block songs and request them")],
                    [L("&dVereine: &fder Vorstand setzt Treffpunkt und Termine. Neue Termine stehen automatisch im Kalender der Mitglieder.",
                       "&dClubs: &fthe board sets the meeting place and dates. New dates show up in the members' calendars on their own."),
                     L("&6Quests von Spielern: &fder Lohn wird beim Ausschreiben hinterlegt. Wer die Aufgabe löst, bekommt ihn sicher.",
                       "&6Player quests: &fthe pay is set aside when the quest is posted. Whoever solves it is sure to get it.")]))
    sp = pool_t["Spieler"]
    tabs.append(sub(S, "Spieler online", "Players online", "minecraft:player_head", "Spieler anklicken: Profil, TPA, Geld, Freund",
                    "Click a player: profile, TPA, money, friend", [copy.deepcopy(sp["buttons"])], sp["text"], live="online",
                    type="players"))
    for b in sp["buttons"]:
        used.add((b["type"], b.get("value", "")))
    pol = pool_t["Polizei & Recht"]
    jaeger = grp("Kopfgeldjäger")
    jaeger["text"] = text_of('Kopfgeldjäger')
    tabs.append(sub(S, "Polizei & Recht", "Police & law", "minecraft:iron_bars", "Kopfgeld, Fahndung, Verwarnungen, Gefängnis",
                    "Bounties, wanted list, warnings, jail",
                    [btn("fahndung"), jaeger, grp("Verwarnungen & Gefängnis")], pol["text"]))

    # 7 ------------------------------------------------------------ Events
    S = section("Events", "Events", "minecraft:firework_rocket", "Events & Belohnungen", "Events & rewards",
                ["Tägliche Aufgaben, Server-Events, Glücksspiel, Arena und Wahlen."],
                ["Daily tasks, server events, luck, arena and elections."])
    ev = pool_t["Events & Gewinne"]
    tabs.append(sub(S, "Aufgaben & Kalender", "Tasks & calendar", "minecraft:writable_book", "Tagesaufgaben, Monatskalender, Anmelde-Serie",
                    "Daily tasks, monthly calendar, login streak",
                    [btn("aufgaben"),
                     B("&6Tageswettbewerb", "&6Daily contest", "tageswettbewerb", "minecraft:fishing_rod",
                       "Jeden Tag eine andere Aufgabe mit Preisen", "A different challenge with prizes every day"),
                     btn("kalender"), btn("serie")], ev["text"][:2], live="tasks"))
    tabs.append(sub(S, "Events & Feste", "Events & festivals", "minecraft:firework_rocket", "Server-Event, Gemeinschaftsprojekt, Saison",
                    "Server event, community project, season",
                    [B("&d▦ Termine", "&d▦ Schedule", "termine", "minecraft:clock",
                       "Monatskalender mit Events, Lotto, Projekten und Neustarts – mit Erinnerung", "Monthly calendar with events, lottery, projects and restarts – with reminders"),
                     B("&dStadtfest", "&dCity festival", "stadtfest", "minecraft:firework_star",
                       "Einmal im Monat: Feuerwerk, mehr Lohn, Spiele", "Once a month: fireworks, higher wages, games"),
                     B("&cNotfall", "&cEmergency", "notfall weg", "minecraft:bell",
                       "Zeigt den Weg, wenn gerade etwas passiert ist", "Shows the way when something has just happened"),
                     btn("event"), btn("projekt"), btn("saison"),
                     B("&6Stadtmuseum", "&6City museum", "museum", "minecraft:brush",
                       "Seltene Funde spenden, Sammlungen füllen", "Donate rare finds, complete collections")], ev["text"][2:4]))
    tabs.append(sub(S, "Glück & Belohnungen", "Luck & rewards", "minecraft:chest", "Kisten, Lotto, Voten, Parkour",
                    "Crates, lottery, voting, parkour", [grp("Glück & Belohnungen", True)],
                    [L("&6Belohnungskiste: &fSchlüssel gibt es fürs Voten, Spielzeit, Erfolge und Parkour. &eLotto: &fsonntags wird gezogen.",
                       "&6Reward crate: &fkeys come from voting, playtime, achievements and parkour. &eLottery: &fdrawn on Sundays.")]))
    ar = pool_t["Arena"]
    tabs.append(sub(S, "Abenteuer", "Adventures", "minecraft:lead", "Dungeon, versunkene Linie, Monatsboss, Karawane, Krimi",
                    "Dungeon, sunken line, monthly boss, caravan, mystery",
                    [B("&6Dungeon", "&6Dungeon", "dungeon", "minecraft:blast_furnace",
                       "Für 2 bis 5 Spieler: jede Woche andere Räume, ein Boss und eigene Beute", "For 2 to 5 players: new rooms every week, a boss and your own loot"),
                     B("&bDie versunkene Linie", "&bThe sunken line", "linie", "minecraft:powered_rail",
                       "Rätsel für 2 bis 4 Spieler: Jeder sieht etwas anderes, redet miteinander", "Riddles for 2 to 4 players: everyone sees something different, so talk"),
                     B("&6Monatsboss", "&6Monthly boss", "monatsboss", "minecraft:iron_block",
                       "Am letzten Samstag im Monat kämpfen alle zusammen in der Farmwelt", "On the last Saturday of the month everyone fights together in the farm world"),
                     B("&eKarawane", "&eCaravan", "karawane", "minecraft:lead",
                       "Zu zweit bis zu sechst: ein Packtier durch die Farmwelt begleiten", "Two to six players: escort a pack animal through the farm world"),
                     B("&dNachtzug-Krimi", "&dNight train mystery", "nachtzug", "minecraft:spyglass",
                       "Ab vier Spielern im fahrenden Zug: Wer von euch ist der Täter?", "Four or more players on a moving train: which of you is the thief?")],
                    [L("&6Zusammen spielen: &fEiner eröffnet eine Gruppe, die anderen klicken auf Mitmachen. Nach einer Minute geht es los.",
                       "&6Play together: &fone player opens a group, the others click Join. It starts after one minute.")]))
    tabs.append(sub(S, "Arena", "Arena", "minecraft:iron_sword", "PvP-Arena, Wellen-Arena, Bandenkrieg",
                    "PvP arena, wave arena, gang war",
                    [grp("⚔ PvP-Arena"), btn("arena"), btn("arena beitreten"), btn("arena verlassen"), btn("bandenkrieg")],
                    text_of('Arena kurz')))
    tabs.append(sub(S, "Wahl & Wettbewerb", "Election & contest", "minecraft:golden_helmet", "Bürgermeisterwahl und Bauwettbewerb",
                    "Mayor election and build contest", [grp("Wahl & Wettbewerb", True)], ev["text"][4:]))

    # 8 ------------------------------------------------------------ Mein Profil
    S = section("Mein Profil", "My profile", "minecraft:experience_bottle", "Mein Profil", "My profile",
                ["Profil, Erfolge, Titel, Aufstieg und Ranglisten."], ["Profile, achievements, titles, rank-up and leaderboards."])
    me = pool_t["Ich & Fortschritt"]
    tabs.append(sub(S, "Profil & Erfolge", "Profile & achievements", "minecraft:player_head", "Steckbrief, Erfolge, Titel",
                    "Profile, achievements, titles",
                    [btn("profil"), btn("erfolge"), btn("titel"),
                     B("&dJahresrückblick", "&dYear in review", "rueckblick", "minecraft:clock",
                       "Dein Jahr auf Steamland in Zahlen", "Your year on Steamland in numbers"),
                     btn("", "advancements"), btn("sit")], me["text"][:2]))
    tabs.append(sub(S, "Aufstieg & Ranglisten", "Rank-up & leaderboards", "minecraft:gold_block", "Rang aufsteigen, Spielzeit, Bestenlisten",
                    "Rank up, playtime, leaderboards",
                    [btn("aufstieg"), btn("rangliste"), btn("spielzeit")], me["text"][2:], live="stage"))

    # 9 ------------------------------------------------------------ Spenden
    S = section("Spenden", "Donate", "minecraft:golden_apple", "Steamland unterstützen", "Support Steamland",
                ["Spenden halten den Server am Laufen. Als Dank gibt es rein optische Extras – kein Vorteil im Spiel."],
                ["Donations keep the server running. As a thank-you there are purely cosmetic extras – no gameplay advantage."])
    un = pool_t["Unterstützen"]
    tabs.append(sub(S, "Unterstützen", "Support us", "minecraft:golden_apple", "Spendenseite und Spender-Wand",
                    "Donation page and donor wall", [btn("spenden"), btn("spender")], un["text"]))
    tabs.append(sub(S, "Kosmetik & Extras", "Cosmetics & extras", "minecraft:leather_helmet", "Hüte, Umhänge, Begleiter, Pferd, Tragen",
                    "Hats, capes, pets, horse, carrying",
                    [btn("cosmetics"), btn("sonderangebote"), btn("kosmetik"), btn("reittier"), btn("tragen {spieler}"), btn("absetzen")],
                    [L("&dKosmetik: &ffür Unterstützer. &dSonderangebote &fgibt es zu besonderen Anlässen für alle.",
                       "&dCosmetics: &ffor supporters. &dSpecial offers &fare available to everyone on special occasions.")]))

    # 10 ----------------------------------------------------------- Hilfe
    S = section("Hilfe", "Help", "minecraft:book", "Hilfe", "Help",
                ["Antworten, Befehle, Regeln und der direkte Draht zum Team."],
                ["Answers, commands, rules and a direct line to the team."])
    tabs.append(sub(S, "Fragen & Support", "Questions & support", "minecraft:name_tag", "Häufige Fragen, Support-Ticket, Discord",
                    "FAQ, support ticket, Discord",
                    [btn("faq"), btn("support {text}"),
                     B("&eHandbuch", "&eHandbook", "handbuch", "minecraft:knowledge_book",
                       "Einstieg, Befehle, Berufe und Regeln zum Nachlesen im Browser", "Getting started, commands, jobs and rules to read in your browser"),
                     B("&cFehler melden", "&cReport a bug", "fehler", "minecraft:redstone_torch",
                       "Mit Bild und Mod-Liste direkt ans Team", "With a picture and mod list, straight to the team"),
                     btn("https://discord.gg/ct5fDkJ5hU")], text_of('Hilfe')))
    tabs.append(sub(S, "Befehle", "Commands", "minecraft:knowledge_book", "Alle Befehle mit Kurzform – Klick führt aus",
                    "All commands with short form – click to run", [btn("befehle"), btn("hilfe")],
                    [L("&e/befehle &f– alle Befehle nach Themen, mit Kurzform. Teambefehle sieht nur das Team.",
                       "&e/befehle &f– all commands by topic, with short form. Team commands are only shown to the team."),
                     L("&7Kurzbefehle: &e/fin &7Finanzen, &e/sf &7Schaufenster, &e/bp &7Baupläne, &e/gsm &7Grundstücksmarkt, &e/ld &7Läden, &e/vk &7Alles verkaufen",
                       "&7Shortcuts: &e/fin &7finances, &e/sf &7shop window, &e/bp &7blueprints, &e/gsm &7land market, &e/ld &7shops, &e/vk &7sell all")]))
    tabs.append(sub(S, "Regeln", "Rules", "minecraft:writable_book", "Die Serverregeln", "The server rules", [btn("regeln")], text_of('Regeln')))

    # 11 ----------------------------------------------------------- Einstellungen
    S = section("Einstellungen", "Settings", "minecraft:comparator", "Einstellungen", "Settings",
                ["Alles hier gilt nur für dich und bleibt bei Updates erhalten."],
                ["Everything here only applies to you and is kept across updates."])
    es = pool_t["Einstellungen"]
    tabs.append(sub(S, "Aussehen", "Appearance", "minecraft:painting", "Designs, Akzentfarbe, eigener Hintergrund, Animationen",
                    "Themes, accent colour, custom background, animations",
                    [grp("Designs"), grp("✦ Animierte Designs"), grp("Icon-Stil"), btn("bgpick"), grp("Akzentfarbe"), btn("uianim"),
                     B("Kompaktansicht an/aus", "Compact view on/off", "compact", "minecraft:item_frame",
                       "Kleineres Menü ohne Erklärtexte", "A smaller menu without explanations", type="theme")],
                    es["text"][3:6]))
    tabs.append(sub(S, "Anzeige & Hinweise", "Display & notices", "minecraft:spyglass", "HUD, Preise im Tooltip, Neuigkeiten, Tipps",
                    "HUD, prices in tooltips, news, tips",
                    [btn("hudsettings", "hudsettings"),
                     B("&bSchnellrad", "&bQuick wheel", "wheel", "minecraft:compass",
                       "Taste halten, zeigen, loslassen: acht Funktionen nach Wahl", "Hold the key, point, let go: eight functions of your choice", type="wheel"),
                     B("&dKlänge", "&dSounds", "sounds", "minecraft:note_block",
                       "Geld, Aufstieg, Quest, Post, Ankunft einzeln einstellen", "Money, level, quest, mail, arrival: set each one", type="sounds"),
                     btn("pricetip"), btn("sidebar"), btn("news umschalten"), btn("tipps"),
                     B("&aLeistung", "&aPerformance", "perf", "minecraft:redstone",
                       "Grafik mit einem Klick passend zu deinem PC", "Graphics to match your PC with one click", type="perf"),
                     B("Einfaches Menü an/aus", "Simple menu on/off", "umschalten", "minecraft:oak_sign",
                       "Wenige Knöpfe für den Einstieg oder alle Funktionen", "A few buttons to get started or all functions", type="simplemenu")],
                    [es["text"][2], es["text"][6]]))
    tabs.append(sub(S, "Barrierefreiheit", "Accessibility", "minecraft:spyglass", "Kontrast, Farbenblind-Modus, Textgröße, Animationen",
                    "Contrast, colour-blind mode, text size, animations",
                    [B("&6◐ Barrierefreiheit & Anzeige", "&6◐ Accessibility & display", "access", "minecraft:ender_eye",
                       "Kontrast, Farben, Textgröße, Animationen, TAB-Liste", "Contrast, colours, text size, animations, TAB list", type="access"),
                     B("&e⌕ Schnellsuche &7(Strg + K)", "&e⌕ Quick search &7(Ctrl + K)", "palette", "minecraft:compass",
                       "Jede Aktion per Tippen finden", "Find any action by typing", type="palette"),
                     B("&b➜ Einführungs-Tour", "&b➜ Introduction tour", "tour", "minecraft:map",
                       "Zeigt dir in einer Minute, wie das Menü funktioniert", "Shows you in one minute how the menu works", type="tour")],
                    [L("&fHier passt du das Menü an deine Augen an: &6starker Kontrast&f, &6Farbenblind-Modus &f(Blau/Orange statt Grün/Rot), &6Textgröße &fund Animationen einzeln.",
                       "&fAdjust the menu to your eyes: &6high contrast&f, &6colour-blind mode &f(blue/orange instead of green/red), &6text size &fand animations one by one."),
                     L("&7Tipp: &fStrg + K &7öffnet im Menü jederzeit die Schnellsuche. &fRechtsklick &7auf einen Knopf pinnt ihn als Favorit auf „Start“.",
                       "&7Tip: &fCtrl + K &7opens the quick search anywhere in the menu. &fRight-click &7a button to pin it as a favourite on “Start”.")]))
    tabs.append(sub(S, "Sprachchat", "Voice chat", "minecraft:note_block", "Mikrofon, Lautstärke, Sprechtaste, Geräte, Gruppen",
                    "Microphone, volume, talk key, devices, groups",
                    [B("&6♪ Sprachchat-Einstellungen", "&6♪ Voice chat settings", "voicesettings", "minecraft:note_block",
                       "Alles zum Sprachchat in einem Fenster", "Everything about voice chat in one window", type="voicesettings")],
                    [L("&fHier stellst du den &6Sprachchat &fein: an/aus, stumm, Lautstärke, Mikrofon-Verstärkung, Sprechen per Taste oder Stimme, Rauschfilter und Symbole.",
                       "&fSet up &6voice chat &fhere: on/off, mute, volume, mic boost, talk via key or voice, noise filter and icons."),
                     L("&7Mikrofon und Lautsprecher wählen, einzelne Spieler leiser stellen und Gruppen öffnen die Fenster von Simple Voice Chat.",
                       "&7Picking microphone and speaker, turning single players down and groups open the Simple Voice Chat windows."),
                     L("&7Die Sprechtaste änderst du unter Optionen → Steuerung → Tastenbelegung → &fVoice Chat&7.",
                       "&7Change the talk key under Options → Controls → Key Binds → &fVoice Chat&7.")]))

    # Team & Admin -------------------------------------------------
    S = section("Team", "Team", "minecraft:spyglass", "Team", "Team",
                ["Werkzeuge für Mods, Architekten und Admins. Knöpfe ohne Recht sind ausgegraut."],
                ["Tools for mods, architects and admins. Buttons you lack rights for are greyed out."], team_only=True)
    for t, de, en, d_de, d_en in ((team[0], "Spieler", "Players", "Spieler auswählen, dann handeln", "Pick a player, then act"),
                                  (team[1], "Werkzeuge", "Tools", "Tickets, Schuldner, Gefängnis, Block-Historie, WorldEdit",
                                   "Tickets, debtors, jail, block history, WorldEdit")):
        n = sub(S, de, en, t["icon"], d_de, d_en, [t["buttons"]], t["text"], type=t["type"])
        n["teamOnly"] = True
        tabs.append(n)
    S = section("Admin", "Admin", "minecraft:command_block", "Admin", "Admin",
                ["Stadt, Events, Server und Spieler-Rechte."], ["City, events, server and player rights."], admin_only=True)
    for t, de, en, d_de, d_en in ((team[2], "Stadt", "City", "Spawn, Bereiche, Ladengebäude, Events", "Spawn, areas, shop lots, events"),
                                  (team[3], "Server", "Server", "Ränge, Neustart, Welten, Shop", "Ranks, restarts, worlds, shop")):
        n = sub(S, de, en, t["icon"], d_de, d_en, [t["buttons"]], t["text"])
        n["adminOnly"] = True
        tabs.append(n)

    # Nichts verloren? Jeder Knopf aus build() muss irgendwo stehen.
    missing = sorted({k for k in pool_b if k not in used} - DROPPED)
    team_vals = set()

    def tv(bs):
        for b in bs:
            team_vals.add((b["type"], b.get("value", "")))
            tv(b.get("buttons", []))
    for t in team:
        tv(t["buttons"])
    missing = [m for m in missing if m not in team_vals]
    if missing:
        print("WARNUNG – nicht einsortiert:", missing, file=sys.stderr)
    return sections, tabs


# Bewusst weggelassen: doppelt oder woanders besser aufgehoben.
DROPPED = set()


def team_tabs():
    """Team- und Admin-Tabs, neu sortiert: erst Spieler auswählen, dann handeln. Nichts doppelt."""
    P = "%player%"
    spieler = T("&9Team: Spieler", "&9Team: Players", "minecraft:spyglass", "Spieler auswählen, dann handeln", "Pick a player, then act",
                [L("&7Links einen Spieler anklicken – die Knöpfe gelten dann für ihn.", "&7Click a player on the left – the buttons then apply to them.")],
                [L("&7Links einen Spieler anklicken – die Knöpfe gelten dann für ihn.", "&7Click a player on the left – the buttons then apply to them.")], [
        G("&bAnsehen", "&bLook up", "minecraft:spyglass", "Profil, Inventar, Akte, Historie", "Profile, inventory, file, history", [
            B("&bProfil", "&bProfile", "profil " + P, "minecraft:player_head"),
            B("&eInventar ansehen", "&eView inventory", "invsee " + P, "minecraft:chest"),
            B("&6Spieler-Akte", "&6Player file", "steamland spieler " + P, "minecraft:writable_book", "Nur Admins", "Admins only"),
            B("Verwarnungen", "Warnings", "verwarnungen " + P, "minecraft:paper"),
            B("Team-Notizen", "Team notes", "notizen " + P, "minecraft:book"),
            FORM("&7Block-Historie…", "&7Block history…", "coplayer%", "minecraft:clock", "Was hat der Spieler gebaut/abgebaut?", "What did the player build/break?"),
        ]),
        G("&dBewegen & Helfen", "&dMove & help", "minecraft:ender_pearl", "Hinreisen, herholen, heilen", "Go to, bring, heal", [
            B("&dZum Spieler", "&dGo to player", "tp " + P, "minecraft:ender_pearl"),
            B("Zu mir holen", "Bring to me", "tp " + P + " @s", "minecraft:lead"),
            B("&aHeilen & sättigen", "&aHeal & feed", "heal " + P, "minecraft:golden_apple"),
            B("Flugmodus an/aus", "Toggle flight", "fly " + P, "minecraft:feather"),
            FORM("&eNotiz schreiben…", "&eWrite note…", "notiz%", "minecraft:writable_book"),
        ]),
        G("&cStrafen", "&cPunish", "minecraft:iron_bars", "Verwarnen, stummschalten, einsperren, kicken, bannen", "Warn, mute, jail, kick, ban", [
            FORM("&9Verwarnen…", "&9Warn…", "verwarnen%", "minecraft:paper"),
            B("&7Stummschalten", "&7Mute", "mute " + P, "minecraft:cobweb"),
            B("Stummschaltung aufheben", "Unmute", "unmute " + P, "minecraft:string"),
            FORM("&4Einsperren…", "&4Jail…", "gefaengnis%", "minecraft:iron_bars"),
            B("&aFreilassen", "&aRelease", "gefaengnis frei " + P, "minecraft:iron_door"),
            FORM("&cZur Fahndung…", "&cMark as wanted…", "fahndung%", "minecraft:target"),
            FORM("&cKicken…", "&cKick…", "kick%", "minecraft:leather_boots"),
            FORM("&4Bannen…", "&4Ban…", "ban%", "minecraft:barrier", confirm=True),
        ]),
    ], type="players")
    spieler["teamOnly"] = True

    werkzeuge = T("&9Team: Werkzeuge", "&9Team: Tools", "minecraft:iron_pickaxe", "Für das ganze Team", "For the whole team",
                  [L("&7Mod, Architekt und Admin sehen diesen Tab. Knöpfe ohne Recht sind ausgegraut.", "&7Mods, architects and admins see this tab. Buttons you lack rights for are greyed out.")],
                  [L("&7Mod, Architekt und Admin sehen diesen Tab. Knöpfe ohne Recht sind ausgegraut.", "&7Mods, architects and admins see this tab. Buttons you lack rights for are greyed out.")], [
        B("&d☰ Moderations-Zentrale", "&d☰ Moderation center", "modzentrale", "minecraft:lectern",
          "Tickets, Einsprüche, Verwarnungen und Admin-Protokoll in einem Fenster", "Tickets, appeals, warnings and admin log in one window"),
        B("&dSupport-Tickets", "&dSupport tickets", "tickets", "minecraft:name_tag"),
        B("&cNotfallkarte", "&cEmergency card", "notfallkarte", "minecraft:redstone_torch",
          "Handel anhalten, Chat verlangsamen, Neue warten lassen", "Pause trading, slow the chat, hold new players"),
        B("&aÜbergabe-Notizen", "&aHandover notes", "uebergabe", "minecraft:writable_book",
          "Was der Nächste im Team wissen muss", "What the next person on the team needs to know"),
        B("&bAlle Luftschiffe", "&bAll airships", "luftschiff alle", "minecraft:elytra",
          "Besitzer, Ort, einlagern und hinteleportieren", "Owner, location, store and teleport there"),
        B("&eMaschinenlast", "&eMachine load", "maschinen alle", "create:cogwheel",
          "Welche Grundstücke belasten den Server am meisten?", "Which plots strain the server the most?"),
        B("&eLeistungsbericht", "&ePerformance report", "leistungsbericht", "minecraft:clock",
          "Wann hat der Server diese Woche geruckelt und warum?", "When did the server lag this week and why?"),
        B("&6⛃ Wirtschaftsbericht", "&6⛃ Economy report", "wirtschaft bericht", "minecraft:gold_ingot",
          "Geldmenge, Verlauf, Quellen und Abflüsse mit Balken", "Money supply, trend, sources and sinks with bars"),
        B("&7⚙ Mod-Einstellungen ansehen", "&7⚙ View mod settings", "modeinstellungen", "minecraft:command_block",
          "Alle Mod-Einstellungen – ändern dürfen nur Admins", "All mod settings – only admins can change them"),
        B("&6⌂ Schuldnerliste", "&6⌂ Debtor list", "finanzen schuldner", "minecraft:paper",
          "Offene Gebühren: ansehen, Frist verlängern, erlassen", "Open fees: view, extend deadline, forgive"),
        FORM("&d✦ Gutschein einlösen… &7(Test)", "&d✦ Redeem voucher… &7(test)", "gutschein", "minecraft:name_tag",
             "Alpha – nur fürs Team", "Alpha – team only"),
        B("&b✉ Neuigkeiten verwalten", "&b✉ Manage news", "news verwalten", "minecraft:writable_book",
          "Schreiben, planen, Umfragen, Bilder – erscheint beim Joinen", "Write, schedule, polls, images – shown on join"),
        B("&eOffene Einsprüche", "&eOpen appeals", "einspruch liste", "minecraft:writable_book"),
        B("&6⚒ Baumodus an/aus", "&6⚒ Build mode on/off", "baumodus", "minecraft:golden_pickaxe",
          "In gesperrten Bereichen bauen (Architekt & Admin)", "Build in protected areas (architect & admin)"),
        B("Mein Flugmodus", "My flight", "fly", "minecraft:feather"),
        G("&4Gefängnis & Fahndung", "&4Jail & wanted", "minecraft:iron_bars", "Übersichten", "Overviews", [
            B("Wer sitzt gerade?", "Who is in jail?", "gefaengnis liste", "minecraft:iron_bars"),
            B("Gefängnis besuchen", "Visit the jail", "gefaengnis besuchen", "minecraft:iron_door"),
            B("&cFahndungsliste", "&cWanted list", "fahndung", "minecraft:target"),
            FORM("Fahndung aufheben…", "Remove wanted mark…", "fahndung aufheben", "minecraft:milk_bucket"),
        ]),
        G("&7Block-Historie", "&7Block history", "minecraft:clock", "CoreProtect", "CoreProtect", [
            B("&eInspektor an/aus", "&eInspector on/off", "co inspect", "minecraft:spyglass"),
            B("Änderungen hier (5 Blöcke, 1 Tag)", "Changes here (5 blocks, 1 day)", "co lookup r:5 t:1d", "minecraft:compass"),
            FORM("Änderungen suchen…", "Search changes…", "co lookup", "minecraft:book"),
            FORM("&cZurücksetzen…", "&cRoll back…", "co rollback", "minecraft:tnt", confirm=True),
            FORM("Wiederherstellen…", "Restore…", "co restore", "minecraft:totem_of_undying"),
        ]),
        G("&dWorldEdit", "&dWorldEdit", "minecraft:wooden_axe", "Für Architekten & Admins", "For architects & admins", [
            B("&dAuswahl-Werkzeug", "&dSelection wand", "//wand", "minecraft:wooden_axe"),
            FORM("Auswahl füllen…", "Fill selection…", "//set", "minecraft:stone"),
            FORM("Ersetzen…", "Replace…", "//replace", "minecraft:brush"),
            B("Rückgängig", "Undo", "//undo", "minecraft:arrow"),
            B("Wiederholen", "Redo", "//redo", "minecraft:spectral_arrow"),
            B("Kopieren", "Copy", "//copy", "minecraft:paper"),
            B("Einfügen", "Paste", "//paste", "minecraft:map"),
            FORM("Schematic laden…", "Load schematic…", "//schem load", "minecraft:structure_block"),
            B("Schematics anzeigen", "List schematics", "//schem list", "minecraft:bookshelf"),
            B("Auswahl aufheben", "Clear selection", "//sel", "minecraft:barrier"),
        ]),
    ])
    werkzeuge["teamOnly"] = True

    stadt = T("&cAdmin: Stadt", "&cAdmin: City", "minecraft:bell", "Stadt, Events & Wettbewerbe", "City, events & contests",
              [L("&7Alles rund um Spawn, Ladengebäude, Stadtkasse und Events.", "&7Spawn, shop lots, city treasury and events.")],
              [L("&7Alles rund um Spawn, Ladengebäude, Stadtkasse und Events.", "&7Spawn, shop lots, city treasury and events.")], [
        B("&d✦ Gutscheine &c(Alpha)", "&d✦ Vouchers &c(alpha)", "gutschein verwalten", "minecraft:name_tag",
          "Codes für Geld, Schlüssel, Rechte oder Titel – an/aus in den Einstellungen", "Codes for money, keys, permissions or titles – toggle in settings"),
        B("&d✦ Sonderangebote verwalten", "&d✦ Manage special offers", "sonderangebote verwalten", "minecraft:nether_star",
          "Kosmetik auf Zeit im Stadtladen verkaufen", "Sell time-limited cosmetics in the city shop"),
        B("&b⌂ Spieler-Claims außerhalb der Stadt", "&b⌂ Player claims outside the city", "steamland claims_aufraeumen", "minecraft:map",
          "Zeigt sie an – Freigeben mit „bestätigen“", "Lists them – release with “bestaetigen”"),
        G("&eSpawn & Warps", "&eSpawn & warps", "minecraft:lodestone", "Ankunft, Schutz, Warps und Rundfahrt", "Arrival, protection, warps and city tour", [
            B("&bRundfahrt einrichten", "&bSet up city tour", "rundfahrt einrichten", "minecraft:ender_eye",
              "Eigene Halte für die Kamerafahrt", "Your own stops for the camera tour"),
            B("Spawn hier setzen", "Set spawn here", "function citybuild:admin/set_spawn", "minecraft:lodestone", confirm=True),
            B("Stadt-Ankunft hier", "City arrival here", "setworldspawn", "minecraft:compass", confirm=True),
            FORM("Spawn schützen…", "Protect spawn…", "stadt claim", "minecraft:shield"),
            FORM("Warp setzen…", "Set warp…", "warp setzen", "minecraft:ender_eye"),
            FORM("Warp löschen…", "Delete warp…", "warp loeschen", "minecraft:barrier"),
        ]),
        G("&6Bereiche (P1/P2)", "&6Areas (P1/P2)", "minecraft:blaze_rod", "Ladengebäude, PvP-Zonen, Schutzzonen", "Shop lots, PvP zones, safe zones", [
            B("&6Bereiche verwalten", "&6Manage areas", "bereich", "minecraft:blaze_rod", "Auswahl, anlegen, Einstellungen", "Select, create, settings"),
            B("Bereichs-Stab holen", "Get area wand", "bereich stab", "minecraft:blaze_rod", "Linksklick = P1, Rechtsklick = P2", "Left click = P1, right click = P2"),
            B("&dP1 hier", "&dP1 here", "bereich p1", "minecraft:magenta_wool"),
            B("&bP2 hier", "&bP2 here", "bereich p2", "minecraft:light_blue_wool"),
            B("&6Ladengebäude verwalten", "&6Manage shop lots", "bereich ladenlokale", "minecraft:oak_sign", "Name, Preis, Steuer, Eingang, Grenzen", "Name, price, tax, entrance, borders"),
        ]),
        G("&bLadengebäude", "&bShop lots", "minecraft:oak_door", "Gebäude anlegen, erweitern, zurücknehmen", "Create, extend and take back buildings", [
            FORM("Ladengebäude erstellen…", "Create shop lot…", "haus erstellen", "minecraft:oak_door"),
            FORM("Ladengebäude erweitern…", "Extend shop lot…", "haus erweitern", "minecraft:scaffolding"),
            B("Ladengebäude-Liste", "Shop lot list", "haus admin liste", "minecraft:book"),
            FORM("Ladengebäude zurücknehmen…", "Take back shop lot…", "haus zuruecknehmen", "minecraft:barrier", confirm=True),
        ]),
        G("&6Stadtkasse & Aufträge", "&6Treasury & orders", "minecraft:gold_block", "Geld der Stadt, Stadtaufträge, Streitfälle", "City money, city orders, disputes", [
            FORM("Stadtauftrag…", "City order…", "stadtauftrag", "minecraft:writable_book"),
            FORM("Stadtkasse auszahlen…", "Pay out treasury…", "stadtkasse auszahlen", "minecraft:gold_ingot", confirm=True),
            B("Gemeinschaftsziel auf 0", "Reset community goal", "function citybuild:community/reset", "minecraft:barrier", confirm=True),
            B("&eVertrags-Streitfälle", "&eContract disputes", "vertrag admin liste", "minecraft:anvil"),
            B("Alle Mietverträge", "All leases", "mietvertrag liste", "minecraft:book"),
            FORM("Mietvertrag beenden…", "End lease…", "mietvertrag beenden", "minecraft:barrier", confirm=True),
        ]),
        G("&dEvents & Wahlen", "&dEvents & elections", "minecraft:firework_rocket", "Events, Wahlen und Notfälle auslösen", "Trigger events, elections and emergencies", [
            B("&d2x-Event AN", "&d2x event ON", "function citybuild:admin/double_on", "minecraft:experience_bottle"),
            B("&52x-Event AUS", "&52x event OFF", "function citybuild:admin/double_off", "minecraft:glass_bottle"),
            B("Tagesbonus jetzt", "Daily bonus now", "function citybuild:daily/new_day", "minecraft:sunflower"),
            B("Wahl starten", "Start election", "wahl start", "minecraft:bell"),
            B("Wahl beenden", "End election", "wahl ende", "minecraft:barrier"),
            B("&4Bandenkrieg starten", "&4Start gang war", "bandenkrieg start", "minecraft:iron_sword", confirm=True),
            B("Bandenkrieg beenden", "End gang war", "bandenkrieg stopp", "minecraft:shield"),
            FORM("&bBauwettbewerb starten…", "&bStart build contest…", "wettbewerb", "minecraft:bricks"),
            B("Bauwettbewerb beenden", "End build contest", "wettbewerb ende", "minecraft:barrier"),
            B("&6Galerie-Platz hier", "&6Gallery place here", "galerie platz", "minecraft:item_frame",
              "Hier erscheint ein Siegerbau als kleines Modell", "A winning build appears here as a small model"),
            B("&cNotfall-Ort hier", "&cEmergency place here", "notfall ort", "minecraft:compass",
              "Ab 3 Orten passieren Notfälle nur noch dort", "With 3 or more places, emergencies only happen there"),
            B("Stromausfall auslösen", "Trigger power cut", "notfall start strom", "minecraft:redstone_lamp", confirm=True),
            B("Rohrbruch auslösen", "Trigger burst pipe", "notfall start rohr", "minecraft:copper_ingot", confirm=True),
            B("Bankraub auslösen", "Trigger bank robbery", "notfall start bank", "minecraft:crossbow", confirm=True),
            B("Zugladung starten", "Start train load", "zugladung start", "minecraft:chest_minecart", confirm=True),
            B("Dungeon-Gruppen beenden", "End dungeon groups", "dungeon stopp", "minecraft:barrier", confirm=True),
            B("Monatsboss jetzt starten", "Start monthly boss now", "monatsboss start", "minecraft:iron_block", confirm=True),
            B("Monatsboss beenden", "End monthly boss", "monatsboss stopp", "minecraft:barrier", confirm=True),
            B("Karawanen beenden", "End caravans", "karawane stopp", "minecraft:barrier", confirm=True),
            B("Nachtzug-Krimis beenden", "End night train mysteries", "nachtzug stopp", "minecraft:barrier", confirm=True),
        ]),
        G("&eGemeinschaftsprojekt", "&eCommunity project", "minecraft:beacon", "In drei Schritten ein Projekt starten", "Start a project in three steps", [
            B("&aAus Vorlage starten", "&aStart from template", "projekt vorlage", "minecraft:book"),
            FORM("1. Projekt anlegen…", "1. Create project…", "projekt neu", "minecraft:writable_book"),
            FORM("2. Ziel hinzufügen…", "2. Add goal…", "projekt ziel", "minecraft:chest"),
            B("3. &aProjekt starten", "3. &aStart project", "projekt start", "minecraft:lime_dye"),
            B("Projekt ansehen", "View project", "projekt", "minecraft:beacon"),
            B("&cProjekt abbrechen", "&cCancel project", "projekt abbrechen", "minecraft:barrier", confirm=True),
        ]),
        G("&6Ranglisten-Tafeln", "&6Leaderboard signs", "minecraft:oak_sign", "Schwebende Tafeln mit den Besten", "Floating boards showing the best", [
            B("&aTafel hier (wechselnd)", "&aBoard here (rotating)", "rangliste tafel setzen", "minecraft:oak_sign"),
            FORM("Tafel mit fester Liste…", "Board with fixed list…", "tafel", "minecraft:spruce_sign"),
            B("&cNächste Tafel entfernen", "&cRemove nearest board", "rangliste tafel entfernen", "minecraft:barrier"),
            B("Alle Tafeln neu aufstellen", "Respawn all boards", "rangliste tafel neu", "minecraft:redstone"),
        ]),
    ], admin=True)

    server = T("&cAdmin: Server", "&cAdmin: Server", "minecraft:command_block", "Server & Spieler-Rechte", "Server & player rights",
               [L("&7Neustarts, Wartung, Welten und Ränge. &8Datapacks neu laden (/reload) gibt es bewusst nicht – lieber neu starten.",
                  "&7Restarts, maintenance, worlds and ranks. &8There is deliberately no /reload – restart instead.")],
               [L("&7Neustarts, Wartung, Welten und Ränge. &8Datapacks neu laden (/reload) gibt es bewusst nicht – lieber neu starten.",
                  "&7Restarts, maintenance, worlds and ranks. &8There is deliberately no /reload – restart instead.")], [
        B("&a☑ Einrichtung", "&a☑ Setup check", "einrichtung", "minecraft:redstone_lamp",
          "Ampel: Was ist fertig, was fehlt noch? Mit Knöpfen zum Beheben", "Traffic light: what is done, what is missing? With buttons to fix it"),
        B("&dFiguren der Stadt", "&dCity characters", "figuren", "minecraft:armor_stand",
          "Ada, Bruno und Lotte aufstellen oder umsetzen", "Place or move Ada, Bruno and Lotte"),
        B("&6⚙ Einstellungen", "&6⚙ Settings", "einstellungen", "minecraft:comparator"),
        B("&6⚙ Mod-Einstellungen", "&6⚙ Mod settings", "modeinstellungen", "minecraft:command_block",
          "Einstellungen aller Mods – mit Sicherung und Rückgängig", "Settings of all mods – with backup and undo"),
        B("&6Verdienst-Rechner", "&6Earnings calculator", "verdienst", "minecraft:comparator",
          "Was bringen Berufe und Belohnungen pro Stunde?", "What do jobs and rewards earn per hour?"),
        B("&6⛃ Wirtschafts-Zentrale", "&6⛃ Economy center", "wirtschaft", "minecraft:gold_block",
          "Lage, Stellknöpfe, Warnungen und Notbremse", "Status, knobs, warnings and emergency brake"),
        G("&eRänge & Geld", "&eRanks & money", "minecraft:golden_helmet", "Spieler-Rechte verwalten", "Manage player rights", [
            FORM("&aRang geben…", "&aGive rank…", "rang geben", "minecraft:golden_helmet"),
            FORM("&cRang nehmen…", "&cRemove rank…", "rang nehmen", "minecraft:leather_helmet"),
            B("Ränge neu laden", "Reload ranks", "ftbranks reload", "minecraft:redstone"),
            FORM("Spieler-Akte…", "Player file…", "akte", "minecraft:writable_book"),
            FORM("Geld aufs Konto…", "Add money…", "geld geben", "minecraft:gold_ingot", confirm=True),
            FORM("Titel vergeben…", "Give title…", "titel geben", "minecraft:name_tag"),
        ]),
        G("&aNeustart & Wartung", "&aRestart & maintenance", "minecraft:redstone_torch", "Neustarts, Lag-Bericht, Wartung", "Restarts, lag report, maintenance", [
            B("Nächster Neustart", "Next restart", "neustart status", "minecraft:clock"),
            B("&eNeustart in 5 Minuten", "&eRestart in 5 minutes", "neustart 5", "minecraft:redstone", confirm=True),
            FORM("Neustart in … Minuten", "Restart in … minutes", "neustart", "minecraft:repeater"),
            B("&cNeustart abbrechen", "&cCancel restart", "neustart abbrechen", "minecraft:barrier"),
            B("&bLag-Bericht", "&bLag report", "lag", "minecraft:observer"),
            B("&bLag-Verlauf", "&bLag history", "lag verlauf", "minecraft:clock",
              "Warnungen mit Zeit, Ort und vermuteter Ursache", "Warnings with time, place and likely cause"),
            FORM("&cWartung an…", "&cMaintenance on…", "wartung", "minecraft:anvil", confirm=True),
            B("&aWartung AUS", "&aMaintenance OFF", "wartung aus", "minecraft:lime_dye"),
            B("Wartung Status", "Maintenance status", "wartung status", "minecraft:paper"),
            FORM("Ausnahme hinzufügen…", "Add exception…", "wartung ausnahme", "minecraft:name_tag"),
        ], [L("&cWichtig: &fIn AMP 'Bei Absturz/Beenden automatisch neu starten' aktivieren, sonst bleibt der Server nach dem Neustart aus.",
              "&cImportant: &fenable 'restart automatically on crash/exit' in AMP, otherwise the server stays off after a restart.")],
          ["&cImportant: &fenable 'restart automatically on crash/exit' in AMP, otherwise the server stays off after a restart."]),
        G("&2Welten & Arena", "&2Worlds & arena", "minecraft:grass_block", "Farmwelt-Reset und Arena", "Farm world reset and arena", [
            B("&cFarmwelt-Reset", "&cReset farm world", "steamland farm reset", "minecraft:tnt", confirm=True),
            B("Farmwelt-Status", "Farm world status", "steamland farm status", "minecraft:compass"),
            B("Reset abbrechen", "Cancel reset", "steamland farm abbrechen", "minecraft:barrier"),
            B("Arena aufbauen", "Build arena", "arena aufbauen", "minecraft:bricks", confirm=True),
            B("Arena zurücksetzen", "Reset arena", "steamland arena_reset", "minecraft:tnt", confirm=True),
            B("Arena stoppen", "Stop arena", "arena stopp", "minecraft:barrier"),
        ]),
        G("&6Shop & Prüfen", "&6Shop & checks", "minecraft:emerald", "Preise, Wochenware, Einstellungen neu laden", "Prices, weekly goods, reload settings", [
            B("Neue Wochenware", "New weekly goods", "steamland wochenware_neu", "minecraft:emerald"),
            B("Shop-Preise zurücksetzen", "Reset shop prices", "steamland markt_reset", "minecraft:barrier", confirm=True),
            B("Server-Info", "Server info", "steamland info", "minecraft:paper"),
            B("Config neu laden", "Reload config", "steamland reload", "minecraft:redstone"),
            B("Rezeptkonflikte prüfen", "Check recipe conflicts", "steamland rezepte", "minecraft:crafting_table"),
        ]),
        G("&bErweiterungen", "&bExtras", "minecraft:nether_star", "Mod-Updates, Spender, PvP, Parkour, Voten", "Mod updates, donors, PvP, parkour, votes", [
            B("&aDatensicherung", "&aData backups", "datensicherung", "minecraft:ender_chest",
              "Kopien der Stadt-Daten, Konten und Einstellungen", "Copies of city data, accounts and settings"),
            B("&bLeitfaden-Auswertung", "&bGuide statistics", "leitfaden auswertung", "minecraft:spyglass",
              "Bei welchem Schritt hören Neulinge auf?", "At which step do newcomers quit?"),
            B("&aTest-Checkliste", "&aTest checklist", "testliste", "minecraft:lime_dye",
              "Neue Funktionen ausprobieren und abhaken", "Try new features and tick them off"),
            B("&b⬆ Mod-Updates", "&b⬆ Mod updates", "modupdates", "minecraft:compass", "Welche Mods haben Updates?", "Which mods have updates?"),
            FORM("&6💛 Spender danken…", "&6💛 Thank donor…", "spender danke", "minecraft:golden_apple", "Startet den Lohn-Boost für alle", "Starts the wage boost for everyone"),
            B("PvP-Arena (neu) bauen", "(Re)build PvP arena", "pvp aufbauen", "minecraft:bricks", confirm=True),
            B("PvP-Kampf abbrechen", "Stop PvP fight", "pvp stopp", "minecraft:barrier", confirm=True),
            B("Kampfzone (neu) bauen", "(Re)build combat zone", "pvp zone_aufbauen", "minecraft:mossy_stone_bricks", confirm=True),
            B("Parkour-Punkt hier", "Parkour point here", "parkour punkt", "minecraft:light_weighted_pressure_plate",
              "1. Punkt = Start, letzter = Ziel", "1st point = start, last = finish"),
            B("&cParkour löschen", "&cDelete parkour", "parkour loeschen", "minecraft:barrier", confirm=True),
            FORM("Test-Vote…", "Test vote…", "vote test", "minecraft:paper"),
            B("&aServer-Event jetzt starten", "&aStart server event now", "event start", "minecraft:firework_rocket", confirm=True),
            B("Server-Event auslosen", "Draw server event", "event ziehen", "minecraft:clock", confirm=True),
            B("&cServer-Event abbrechen", "&cCancel server event", "event abbrechen", "minecraft:barrier", confirm=True),
        ]),
        G("&dKreativ-Schutz", "&dCreative guard", "minecraft:structure_void", "Schutz für Admins im Kreativmodus", "Protection for admins in creative mode", [
            B("&eKreativ-Schutz umgehen", "&eBypass creative guard", "kreativschutz umgehen", "minecraft:structure_void"),
            B("Kreativ-Schutz Status", "Creative guard status", "kreativschutz", "minecraft:paper"),
        ]),
    ], admin=True)
    return [spieler, werkzeuge, stadt, server]



def simple(tabs):
    """Einfaches Menü für neue Spieler: rund 25 Knöpfe, die es alle auch im vollen Menü gibt."""
    import copy
    pool = {}

    def walk(bs):
        for b in bs:
            if b["type"] == "group":
                walk(b["buttons"])
            else:
                pool.setdefault(b["value"], b)
    for t in tabs:
        walk(t["buttons"])

    def page(de, en, icon, tex, text_de, text_en, values):
        return {"name": L(de, en), "icon": "citybuildmenu:icons/" + tex, "item": icon, "type": "info", "title": L(de, en),
                "text": [L(a, b) for a, b in zip(text_de, text_en)],
                "buttons": [copy.deepcopy(v if isinstance(v, dict) else pool[v]) for v in values], "section": "", "desc": ""}
    full = B("&aAlle Funktionen anzeigen", "&aShow all functions", "aus", "minecraft:nether_star",
             "Zurück geht es unter Einstellungen → Anzeige & Hinweise", "Switch back under Settings → Display & notices", type="simplemenu")
    return [
        page("Los geht's", "Get started", "minecraft:compass", ICONS["Start"],
             ["&fSchön, dass du da bist! Das ist das &6einfache Menü &fmit den wichtigsten Knöpfen.",
              "&7Am besten der Reihe nach: Rundfahrt ansehen, Leitfaden öffnen, Beruf wählen, Land aussuchen.",
              "&7Du willst mehr? Unter &aAlles anzeigen &7schaltest du das volle Menü frei. Nach ein paar Spielstunden passiert das von selbst."],
             ["&fGreat to have you here! This is the &6simple menu &fwith the most important buttons.",
              "&7Best in this order: watch the city tour, open the guide, choose a job, pick some land.",
              "&7Want more? &aShow everything &7unlocks the full menu. After a few hours of play this happens by itself."],
             ["rundfahrt", "leitfaden", "quests", "wegweiser", "aufgaben", "spawn"]),
        page("Unterwegs", "Getting around", "minecraft:ender_pearl", ICONS["Reisen"],
             ["&aFarmwelt: &fhier baust du Rohstoffe ab. Sie wird regelmäßig erneuert.", "&bShopwelt: &fhier haben Spieler ihre Läden."],
             ["&aFarm world: &fgather resources here. It is renewed regularly.", "&bShop world: &fplayers have their shops here."],
             ["stadt", "farmwelt", "trigger cb_shop", "warps", "back"]),
        page("Dein Land", "Your land", "minecraft:grass_block", ICONS["Grundstück"],
             ["&fDie ersten 4 Chunks sind gratis. Freies Land suchst du dir auf der Karte aus."],
             ["&fThe first 4 chunks are free. Pick free land on the map."],
             ["trigger cb_land", "gs", "gs grenzen", "sethome", "home"]),
        page("Geld verdienen", "Earn money", "minecraft:gold_ingot", ICONS["Geld & Beruf"],
             ["&fEin Beruf bezahlt dich fürs Spielen. Was du übrig hast, verkaufst du im Stadtladen."],
             ["&fA job pays you for playing. Sell what you don't need in the city shop."],
             ["job", "job auftraege", "shop", "verkaufen", "bank", "abholen"]),
        page("Leute & Hilfe", "People & help", "minecraft:bell", ICONS["Gemeinschaft"],
             ["&fFragen? Schau zuerst in die häufigen Fragen. Das Team hilft dir über ein Support-Ticket."],
             ["&fQuestions? Check the FAQ first. The team helps you through a support ticket."],
             ["freunde", "post", "faq", "support {text}", "regeln"]),
        page("Alles anzeigen", "Show everything", "minecraft:nether_star", ICONS["Einstellungen"],
             ["&fDas volle Menü hat 11 Bereiche: Läden, Firmen, Events, Designs und vieles mehr.",
              "&7Du kannst jederzeit zurück: Einstellungen → Anzeige & Hinweise → Einfaches Menü."],
             ["&fThe full menu has 11 areas: shops, companies, events, themes and much more.",
              "&7You can go back any time: Settings → Display & notices → Simple menu."],
             [full, "perf", "palette"]),
    ]


OUT_SRC = {'de': 'src/main/resources/assets/citybuildmenu/default_menu.json',
           'en': 'src/main/resources/assets/citybuildmenu/default_menu_en.json'}

if __name__ == '__main__':
    results = {}
    for lang in ('de', 'en'):
        LANG = lang
        src = json.load(open(OUT_SRC[lang], encoding='utf-8'))
        cfg = {k: v for k, v in src.items() if k != 'tabs'}
        cfg = {k: v for k, v in cfg.items() if k not in ('sections', 'simpleTabs')}
        cfg['configVersion'] = 52
        cfg['serverAddress'] = 'city.steamland-n2p.de'
        cfg['firstJoinTab'] = 'Start'
        cfg['sections'], cfg['tabs'] = build()
        cfg['simpleTabs'] = simple(cfg['tabs'])
        menu_tips.fill(cfg, lang)
        results[lang] = cfg
    for lang, path in (('de', sys.argv[1]), ('en', sys.argv[2])):
        json.dump(results[lang], open(path, 'w', encoding='utf-8'), ensure_ascii=False, indent=2)

    def count(bs):
        return sum(1 + count(b.get('buttons', [])) for b in bs)

    def shape(x):
        if isinstance(x, dict):
            return {k: shape(v) for k, v in x.items() if k in ('buttons', 'tabs', 'type', 'value')}
        if isinstance(x, list):
            return [shape(i) for i in x]
        return x
    de, en = results['de'], results['en']
    print(len(de['tabs']), 'Tabs,', sum(count(t['buttons']) for t in de['tabs']), 'Knöpfe; Struktur DE=EN:',
          shape([{'buttons': t['buttons']} for t in de['tabs']]) == shape([{'buttons': t['buttons']} for t in en['tabs']]))
