#!/usr/bin/env python3
"""Steamland-Menü v2: erzeugt default_menu.json (DE) und default_menu_en.json (EN) aus EINER Quelle.
Aufruf: python3 gen_menu2.py <ausgabe_de.json> <ausgabe_en.json>
Neu geordnet: 11 Spieler-Tabs statt 14, klare Gruppen, Einstellungen mit HUD-Fenster und Designs."""
import json
import sys

OLD = json.load(open(__file__.replace('gen_menu.py', 'menu_old_texts.json'), encoding='utf-8'))
LANG = 'de'


def L(de, en):
    return de if LANG == 'de' else en


def B(de, en, value, icon="", tip_de="", tip_en="", type="command", confirm=False):
    b = {"label": L(de, en), "type": type, "value": value, "icon": icon, "tooltip": L(tip_de, tip_en)}
    if confirm:
        b["confirm"] = True
    return b


def C(de, en, value, icon="", tip_de="", tip_en=""):
    return B(de, en, value, icon, tip_de, tip_en, type="chat")


def G(de, en, icon, tip_de, tip_en, buttons, text_de=None, text_en=None):
    return {"label": L(de, en), "type": "group", "value": "", "icon": icon, "tooltip": L(tip_de, tip_en),
            "buttons": buttons, "text": L(text_de or [], text_en or [])}


def T(de, en, icon, title_de, title_en, text_de, text_en, buttons, admin=False, type="info"):
    t = {"name": L(de, en), "icon": icon, "type": type, "title": L(title_de, title_en), "text": L(text_de, text_en), "buttons": buttons}
    if admin:
        t["adminOnly"] = True
    return t


def old(name):
    return OLD[name][LANG]


def starthilfe():
    """Alte Starthilfe, Abschnitt 'Sterben' an Corpse/zurueck angepasst."""
    out = []
    skip = False
    for line in old('&aStarthilfe'):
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
        "&e2. &fÖffne mit &eM &fdie Karte und claime es – das kostet einmalig etwas Geld.",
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
        "&e2. &fOpen the map with &eM &fand claim it – this costs a one-time fee.",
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
            B("&eMeine Kosten", "&eMy costs", "kosten", "minecraft:paper"),
            B("&aJob wählen", "&aChoose a job", "job", "minecraft:iron_pickaxe"),
            B("&6Bank", "&6Bank", "bank", "numismatics:cog"),
            B("&eTagesaufgaben", "&eDaily tasks", "aufgaben", "minecraft:writable_book"),
        ], OLD['&aStarthilfe']['de'] if False else None, None),
        B("&bHäufige Fragen", "&bFAQ", "faq", "minecraft:book"),
        C("&dSupport-Ticket...", "&dSupport ticket...", "/support ", "minecraft:name_tag",
          "Problem beschreiben – das Team sieht deinen Standort", "Describe the problem – the team sees your location"),
        B("Zum Spawn", "To spawn", "spawn", "minecraft:beacon"),
    ]))
    # Starthilfe-Text in die Gruppe
    tabs[-1]["buttons"][5]["text"] = starthilfe()

    # ------------------------------------------------------------------ Reisen
    tabs.append(T("Reisen", "Travel", "minecraft:ender_pearl", "Welten, Zuhause & Teleport", "Worlds, homes & teleport",
                  old('Welten') + ["", L("&eHomes: &f/sethome <Name>, mehrere möglich. &eTPA: &fTeleport-Anfrage an einen Spieler.",
                                         "&eHomes: &f/sethome <name>, several allowed. &eTPA: &fteleport request to a player.")],
                  None, [
        B("&eSpawn", "&eSpawn", "spawn", "minecraft:beacon"),
        B("&aStadtwelt", "&aCity World", "stadt", "minecraft:bricks"),
        B("&aFarmwelt", "&aFarm World", "farmwelt", "minecraft:diamond_pickaxe"),
        B("&cFarm-Nether", "&cFarm Nether", "farmnether", "minecraft:netherrack"),
        B("Nach Hause", "Go home", "home", "minecraft:red_bed"),
        B("Warps", "Warps", "warps", "minecraft:lodestone", "Warp-Menü mit Kategorien", "Warp menu with categories"),
        G("&bWeitere Welten", "&bMore worlds", "minecraft:emerald", "Shopwelt, Arena, Zufalls-TP", "Shop World, Arena, random TP", [
            B("&bShopwelt", "&bShop World", "trigger cb_shop", "minecraft:emerald"),
            B("&4Arena", "&4Arena", "arena", "minecraft:iron_sword"),
            B("Zufalls-TP", "Random TP", "rtp", "minecraft:ender_eye"),
        ]),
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
    tabs[-1]["text"] = old('Welten') + ["", L("&eHomes: &f/sethome <Name>, mehrere möglich. &eTPA: &fTeleport-Anfrage an einen Spieler.",
                                              "&eHomes: &f/sethome <name>, several allowed. &eTPA: &fteleport request to a player.")]

    # ------------------------------------------------------------------ Grundstück
    tabs.append(T("Grundstück", "Plot", "minecraft:golden_shovel", "Grundstück & Claims", "Plot & Claims", old('Grundstück'), old('Grundstück'), [
        B("&aZu meinem Grundstück", "&aTo my plot", "gs", "minecraft:grass_block"),
        B("&aFreies Land finden", "&aFind free land", "trigger cb_land", "minecraft:filled_map"),
        B("&eMeine Kosten", "&eMy costs", "kosten", "minecraft:paper", "Übersicht aller Grundkosten", "Overview of all land costs"),
        B("&aSchulden bezahlen", "&aPay debts", "gs bezahlen", "minecraft:gold_ingot"),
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
        ]),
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
                  old('Wirtschaft'), old('Wirtschaft'), [
        B("&6Bank", "&6Bank", "bank", "numismatics:cog"),
        B("&aJob", "&aJob", "job", "minecraft:iron_pickaxe"),
        B("&eJob-Aufträge", "&eJob quests", "job auftraege", "minecraft:writable_book", "3 neue jeden Tag", "3 new ones every day"),
        B("&6Admin-Shop", "&6Admin shop", "shop", "minecraft:emerald"),
        B("&a&lAlles verkaufen", "&a&lSell all", "verkaufen", "minecraft:hopper",
          "Alles Verkaufbare mit Vorschau – Werkzeuge & Rüstung bleiben", "Everything sellable with preview – tools & armour stay"),
        G("&6Bank & Geld", "&6Bank & money", "numismatics:cog", "Einzahlen, abheben, senden", "Deposit, withdraw, send", [
            B("&6Bank", "&6Bank", "bank", "numismatics:cog"),
            B("&aAlle Münzen einzahlen", "&aDeposit all coins", "einzahlen", "minecraft:chest"),
            C("Abheben...", "Withdraw...", "/abheben ", "minecraft:gold_nugget", "Betrag in Spurs", "Amount in spurs"),
            C("Geld senden...", "Send money...", "/pay ", "minecraft:gold_ingot", "Spieler Betrag", "player amount"),
            B("&eMeine Kosten", "&eMy costs", "kosten", "minecraft:paper"),
            B("Reichste Spieler", "Richest players", "baltop", "minecraft:gold_block"),
        ]),
        G("&aBeruf", "&aJob", "minecraft:iron_pickaxe", "Beruf, Aufträge, Schatzkarte", "Job, quests, treasure map", [
            B("&aJobs", "&aJobs", "job", "minecraft:iron_pickaxe"),
            B("&eJob-Aufträge", "&eJob quests", "job auftraege", "minecraft:writable_book"),
            B("Schatzkarte kaufen", "Buy treasure map", "schatzkarte", "minecraft:filled_map", "Nur Schatzsucher", "Treasure hunters only", confirm=True),
            B("&cJob verlassen", "&cLeave job", "job verlassen", "minecraft:barrier", confirm=True),
        ]),
        G("&6Shop & Markt", "&6Shop & market", "minecraft:emerald", "Shop, Restposten, Wochenware, Saison", "Shop, junk, weekly goods, season", [
            B("&6Admin-Shop", "&6Admin shop", "shop", "minecraft:emerald"),
            B("&a&lAlles verkaufen", "&a&lSell all", "verkaufen", "minecraft:hopper"),
            B("&7Restposten", "&7Junk sale", "restposten", "minecraft:composter"),
            B("&dWochenware", "&dWeekly goods", "wochenware", "minecraft:clock"),
            B("&6Saison & Feste", "&6Season & festivals", "saison", "minecraft:sunflower"),
            B("&bWo bekomme ich das?", "&bWhere do I get this?", "woher", "minecraft:compass", "Item in die Hand nehmen", "Hold an item"),
        ]),
        G("Stadtkasse", "City treasury", "minecraft:gold_block", "Stadtkasse ansehen und spenden", "View and donate to the treasury", [
            B("Stadtkasse", "City treasury", "stadtkasse", "minecraft:gold_block"),
            C("Spenden...", "Donate...", "/stadtkasse spenden ", "minecraft:gold_nugget", "Betrag in Spurs", "Amount in spurs"),
        ]),
    ]))

    # ------------------------------------------------------------------ Handel
    tabs.append(T("Handel", "Trade", "minecraft:emerald", "Handel, Läden, Post & Verträge", "Trade, shops, mail & contracts",
                  old('Handel')[:3] + old('Handel')[4:] if len(old('Handel')) > 4 else old('Handel'), None, [
        B("&bAuktionshaus", "&bAuction house", "ah", "minecraft:bell"),
        B("&eBriefkasten", "&eMailbox", "post", "minecraft:chest", "Pakete abholen", "Collect parcels"),
        B("&6Schwarzes Brett", "&6Notice board", "brett", "minecraft:oak_sign"),
        C("Handelschat...", "Trade chat...", "/handel ", "minecraft:paper", "Kaufe/Verkaufe – für alle", "Buying/selling – for everyone"),
        G("&bAuktionshaus", "&bAuction house", "minecraft:bell", "Verkaufen, Abholfach, Merkliste", "Sell, pickup, watchlist", [
            B("&bAuktionshaus", "&bAuction house", "ah", "minecraft:bell"),
            C("Item verkaufen...", "Sell item...", "/ah verkaufen ", "minecraft:gold_ingot", "Item in die Hand, Preis eingeben", "Hold the item, type a price"),
            B("Abholfach", "Pickup box", "ah abholen", "minecraft:barrel"),
            B("&eMerkliste", "&eWatchlist", "merkliste", "minecraft:spyglass"),
            C("Item merken...", "Watch item...", "/merkliste ", "minecraft:spyglass", "Item in die Hand, Höchstpreis", "Hold the item, max price"),
            B("&bWo bekomme ich das?", "&bWhere do I get this?", "woher", "minecraft:compass"),
        ]),
        G("&ePost & Nachrichten", "&eMail & notifications", "minecraft:chest", "Pakete, verpasste Nachrichten", "Parcels, missed messages", [
            B("&eBriefkasten", "&eMailbox", "post", "minecraft:chest"),
            C("Paket senden...", "Send parcel...", "/post senden ", "minecraft:chest_minecart", "Spieler [Betrag] [Nachricht]", "player [amount] [message]"),
            B("&bBenachrichtigungen", "&bNotifications", "nachrichten", "minecraft:bell"),
        ]),
        G("&bLäden & Ladenlokale", "&bShops & storefronts", "minecraft:oak_door", "Spielerläden und Ladenlokale", "Player shops and storefronts", [
            B("&bSpielerläden", "&bPlayer shops", "laeden", "minecraft:barrel"),
            C("Laden eintragen...", "List your shop...", "/laden setzen ", "minecraft:oak_sign", "Name Beschreibung", "name description"),
            B("&bLadenlokale", "&bStorefronts", "ladenlokal", "minecraft:oak_door"),
            B("Ladenlokal hier kaufen", "Buy storefront here", "haus kaufen", "minecraft:emerald", confirm=True),
            B("Zu meinem Ladenlokal", "To my storefront", "haus home", "minecraft:red_bed"),
            B("&cLadenlokal zurückgeben", "&cReturn storefront", "haus verkaufen", "minecraft:barrier", confirm=True),
        ]),
        G("&dAufträge & Verträge", "&dJobs & contracts", "minecraft:feather", "Auftragsbrett und Verträge", "Job board and contracts", [
            B("&dAuftragsbrett", "&dJob board", "auftrag", "minecraft:writable_book"),
            C("Auftrag erstellen...", "Create job...", "/auftrag erstellen ", "minecraft:feather", "Menge Belohnung [Stunden]", "amount reward [hours]"),
            B("&dMeine Verträge", "&dMy contracts", "vertraege", "minecraft:paper"),
            C("Vertrag anbieten...", "Offer contract...", "/vertrag anbieten ", "minecraft:feather",
              "Spieler Betrag Stunden Strafe Aufgabe", "player amount hours penalty task"),
        ]),
        G("&6Aushang machen", "&6Post a notice", "minecraft:oak_sign", "Angebote, Gesuche, Aufträge", "Offers, requests, jobs", [
            C("Ich biete...", "I offer...", "/brett biete ", "minecraft:emerald"),
            C("Ich suche...", "I'm looking for...", "/brett suche ", "minecraft:spyglass"),
            C("Auftrag vergeben...", "Give a job...", "/brett auftrag ", "minecraft:feather"),
        ]),
        G("&6Firma", "&6Company", "minecraft:gold_block", "Firma mit gemeinsamer Kasse", "Company with a shared account", [
            B("&6Firma", "&6Company", "firma", "minecraft:gold_block"),
            C("Firma gründen...", "Found company...", "/firma gruenden ", "minecraft:white_banner", "Name Kürzel", "name tag"),
        ]),
    ]))
    tabs[-1]["text"] = [l for l in old('Handel') if not l.startswith('&aUnter') and not l.startswith('&aSub')]

    # ------------------------------------------------------------------ Stadtleben
    tabs.append(T("Stadtleben", "City Life", "minecraft:nether_star", "Aufgaben, Events & Titel", "Tasks, events & titles", old('Stadtleben') + [
        L("&6Events: &fAnmelde-Serie (täglich mehr Geld), Gemeinschaftsprojekte (gemeinsam spenden, Lohn-Bonus für alle), Feste je Jahreszeit.",
          "&6Events: &flogin streak (more money every day), community projects (donate together, pay bonus for everyone), seasonal festivals.")],
        old('Stadtleben') + ["&6Events: &flogin streak (more money every day), community projects (donate together, pay bonus for everyone), seasonal festivals."], [
        B("&aTagesaufgaben", "&aDaily tasks", "aufgaben", "minecraft:writable_book"),
        B("&dMonatskalender", "&dMonthly calendar", "kalender", "minecraft:clock"),
        B("&6Anmelde-Serie", "&6Login streak", "serie", "minecraft:blaze_powder"),
        B("&eGemeinschaftsprojekt", "&eCommunity project", "projekt", "minecraft:bell", "Gemeinsam Items spenden – Lohn-Bonus für alle",
          "Donate items together – pay bonus for everyone"),
        B("&6Ranglisten", "&6Leaderboards", "rangliste", "minecraft:gold_block"),
        B("&6Titel wählen", "&6Choose title", "titel", "minecraft:name_tag"),
        B("Aufstieg", "Rank up", "aufstieg", "minecraft:experience_bottle"),
        G("&6Wahl & Wettbewerb", "&6Election & contest", "minecraft:golden_helmet", "Bürgermeisterwahl und Bauwettbewerb", "Mayor election and build contest", [
            B("&6Bürgermeisterwahl", "&6Mayor election", "wahl", "minecraft:golden_helmet"),
            C("Kandidieren...", "Run for mayor...", "/wahl kandidieren ", "minecraft:oak_sign", "Dein Wahl-Slogan", "Your slogan"),
            B("&bBauwettbewerb", "&bBuild contest", "wettbewerb", "minecraft:bricks"),
            B("Teilnehmen (hier)", "Enter (here)", "wettbewerb teilnehmen", "minecraft:scaffolding", "Am eigenen Bauwerk stehen",
              "Stand at your build", confirm=True),
        ]),
        G("Mehr", "More", "minecraft:chest", "Saison, Spielzeit, Erfolge, Tipps", "Season, playtime, achievements, tips", [
            B("&eSaison & Feste", "&eSeason & festivals", "saison", "minecraft:sunflower"),
            B("Spielzeit", "Playtime", "spielzeit", "minecraft:clock"),
            B("Erfolge", "Achievements", "", "minecraft:knowledge_book", type="advancements"),
            B("Tipps an/aus", "Tips on/off", "tipps", "minecraft:lantern"),
        ]),
    ]))

    # ------------------------------------------------------------------ Gemeinschaft
    tabs.append(T("Gemeinschaft", "Community", "minecraft:player_head", "Freunde, Chat & Profil", "Friends, chat & profile", [
        "&bProfil: &fdein Steckbrief – Beruf, Adresse, Firma, Erfolge. Andere ansehen: &e/profil <Name>&f.",
        "&aFreunde: &fdu bekommst Bescheid, wenn sie online kommen, und kannst sie direkt besuchen.",
        "&eChat-Kanäle: &f/g global, /l nur in der Nähe, /handel für Handel, /fc für deine Firma. Mit &e/kanal &fstellst du den Standard um.",
        "&dWerben: &fNeue Spieler geben in der ersten Zeit &e/geworben <Name> &fein – nach ein paar Stunden Spielzeit bekommen beide einen Bonus.",
    ], [
        "&bProfile: &fyour profile – job, address, company, achievements. View others: &e/profile <name>&f.",
        "&aFriends: &fyou're notified when they come online and can visit them directly.",
        "&eChat channels: &f/g global, /l nearby only, /handel for trading, /fc for your company. &e/channel &fsets your default.",
        "&dReferrals: &fnew players enter &e/referral <name> &fearly on – after a few hours of playtime both get a bonus.",
    ], [
        B("&bMein Profil", "&bMy profile", "profil", "minecraft:player_head"),
        B("&aFreunde", "&aFriends", "freunde", "minecraft:poppy"),
        C("Freund hinzufügen...", "Add friend...", "/freund ", "minecraft:name_tag", "Spielername + Enter", "Player name + Enter"),
        B("Chat-Kanal wählen", "Choose chat channel", "kanal", "minecraft:oak_sign", "Global, Umgebung, Handel, Firma", "Global, local, trade, company"),
        B("&6Adressbuch", "&6Address book", "adressbuch", "minecraft:book", "Alle Grundstücke – klicken zum Besuchen", "All plots – click to visit"),
        C("Wer hat mich geworben?...", "Who referred me?...", "/geworben ", "minecraft:cake", "Name – ihr bekommt beide einen Bonus",
          "Name – you both get a bonus"),
        C("In der Nähe sprechen...", "Talk nearby...", "/l ", "minecraft:bell"),
        B("&bHäufige Fragen", "&bFAQ", "faq", "minecraft:book"),
        C("&dSupport-Ticket...", "&dSupport ticket...", "/support ", "minecraft:name_tag"),
    ]))

    # ------------------------------------------------------------------ Arena & Polizei
    arena_txt = old('&4Arena')
    pol_txt = old('&9Polizei')
    tabs.append(T("&cArena & Polizei", "&cArena & Police", "minecraft:iron_sword", "Arena, Kopfgeld & Gefängnis", "Arena, bounties & jail",
                  ["&4&lArena"] + arena_txt + ["", "&9&lPolizei"] + pol_txt, ["&4&lArena"] + arena_txt + ["", "&9&lPolice"] + pol_txt, [
        B("&4Arena-Menü", "&4Arena menu", "arena", "minecraft:iron_sword"),
        B("&aArena beitreten", "&aJoin arena", "arena beitreten", "minecraft:lime_dye"),
        B("&cArena verlassen", "&cLeave arena", "arena verlassen", "minecraft:red_dye"),
        G("&6Kopfgeldjäger", "&6Bounty hunter", "minecraft:crossbow", "Polizeibrett, Aufträge, Handschellen", "Police board, contracts, handcuffs", [
            B("&9Polizeibrett", "&9Police board", "kopfgeld", "minecraft:iron_bars"),
            B("Mein Auftrag", "My contract", "kopfgeld info", "minecraft:paper"),
            B("&aGefangenen abgeben", "&aHand over prisoner", "kopfgeld abgeben", "minecraft:chain"),
            C("Spieler abgeben...", "Hand over player...", "/kopfgeld abgeben ", "minecraft:chain"),
            B("Handschellen kaufen", "Buy handcuffs", "kopfgeld handschellen", "minecraft:chain", confirm=True),
            C("Kopfgeld erhöhen...", "Raise bounty...", "/kopfgeld erhoehen ", "minecraft:gold_ingot"),
            B("&cAuftrag aufgeben", "&cGive up contract", "kopfgeld aufgeben", "minecraft:barrier", confirm=True),
        ]),
        B("&4Bandenkrieg", "&4Gang war", "bandenkrieg", "minecraft:tnt"),
        B("&cFahndungsliste", "&cWanted list", "fahndung", "minecraft:skeleton_skull"),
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
        B("Ins Team einladen", "Invite to team", "ftbteams party invite %player%", "minecraft:name_tag"),
    ], type="players"))

    # ------------------------------------------------------------------ Hilfe
    info = old('&bInfo')
    extra_de = ["", "&e&lHilfe", "&e/faq &f– häufige Fragen  &e/support <Text> &f– Ticket ans Team  &e/hilfe &f– alle Befehle im Chat"]
    extra_en = ["", "&e&lHelp", "&e/faq &f– frequent questions  &e/support <text> &f– ticket to the team  &e/hilfe &f– all commands in chat"]
    rules = old('Regeln')
    tabs.append(T("&bHilfe", "&bHelp", "minecraft:book", "Hilfe, Befehle & Regeln", "Help, commands & rules",
                  ["&6&lRegeln"] + rules + [""] + info + extra_de, ["&6&lRules"] + OLD['Regeln']['en'] + [""] + OLD['&bInfo']['en'] + extra_en, [
        B("&bHäufige Fragen", "&bFAQ", "faq", "minecraft:book"),
        B("Alle Befehle im Chat", "All commands in chat", "hilfe", "minecraft:knowledge_book"),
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
    premium = [
        B("&6✦ Dampfwerk", "&6✦ Steamworks", "dampfwerk", "minecraft:campfire",
          "Animiert: aufsteigender Dampf, glühender Kessel", "Animated: rising steam, glowing boiler", type="theme"),
        B("&b✦ Sternenkuppel", "&b✦ Star Dome", "sternenkuppel", "minecraft:amethyst_shard",
          "Animiert: Polarlicht, funkelnde Sterne, Sternschnuppen", "Animated: aurora, twinkling stars, shooting stars", type="theme"),
        B("&e✦ Zahnwerk", "&e✦ Clockwork", "zahnwerk", "create:cogwheel",
          "Animiert: große drehende Zahnräder", "Animated: big turning gears", type="theme"),
        B("&6✦ Stadtrat &7(Team)", "&6✦ City Council &7(team)", "stadtrat", "minecraft:gold_block",
          "Animiert: Goldglanz, pulsierender Rahmen, Funken", "Animated: golden sheen, pulsing frame, sparks", type="theme"),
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
        "&dDesigns: &f8 Farbwelten für dieses Menü und das HUD.",
        "&6✦ Premium-Designs: &fanimiert – für &9Unterstützer&f, &dOrdensschwestern &fund das Team. Rein optisch, kein Vorteil im Spiel.",
        "&7Menütaste ändern: Optionen → Steuerung → Tastenbelegung → &fSteamland&7.",
    ], [
        "&fEverything here only applies to you and is kept across updates.",
        "",
        "&6HUD: &fthe info display on the right – side, height, size, opacity, animations and which sections you see.",
        "&dThemes: &f8 colour schemes for this menu and the HUD.",
        "&6✦ Premium themes: &fanimated – for &9supporters&f, &dOrdensschwestern &fand the team. Purely cosmetic, no gameplay advantage.",
        "&7Change the menu key: Options → Controls → Key Binds → &fSteamland&7.",
    ], [
        B("&6⚙ HUD-Einstellungen", "&6⚙ HUD settings", "hudsettings", "minecraft:spyglass", "Alles rund um die Info-Anzeige", "Everything about the info display",
          type="hudsettings"),
        G("&dDesigns", "&dThemes", "minecraft:painting", "8 Farbwelten", "8 colour schemes", designs),
        G("&6✦ Premium-Designs", "&6✦ Premium themes", "minecraft:nether_star", "Animiert – für Unterstützer, Ordensschwestern & Team",
          "Animated – for supporters, Ordensschwestern & team", premium,
          ["&6&lPremium-Designs", "&fAnimierte Designs als Dankeschön für &9Unterstützer&f, &dOrdensschwestern &fund das Team.",
           "&7Rein optisch – kein Vorteil im Spiel."],
          ["&6&lPremium themes", "&fAnimated themes as a thank-you for &9supporters&f, &dOrdensschwestern &fand the team.",
           "&7Purely cosmetic – no gameplay advantage."]),
        G("&eAkzentfarbe", "&eAccent colour", "minecraft:orange_dye", "Linien, Markierungen, Hover", "Lines, highlights, hover", accents),
        B("&ePreise im Tooltip an/aus", "&ePrices in tooltip on/off", "pricetip", "minecraft:gold_nugget",
          "Shop- & Auktionspreise beim Drüberfahren", "Shop & auction prices on hover", type="theme"),
        B("Alte Seitenleiste an/aus", "Old sidebar on/off", "sidebar", "minecraft:item_frame", "Nur ohne HUD sichtbar", "Only visible without the HUD"),
    ]))

    # ------------------------------------------------------------------ Admin: Spieler (aus alter Version, ergänzt)
    tabs.append(ADMIN[0])
    tabs.append(ADMIN[1])
    tabs.append(ADMIN[2])
    return tabs


def admin_tabs():
    """Admin-Tabs aus der bisherigen Version übernehmen, /reload entfernen, Selbsterhaltung & Projekt-Vorlagen ergänzen."""
    src = json.load(open(OUT_SRC[LANG], encoding='utf-8'))
    tabs = [t for t in src['tabs'] if t.get('adminOnly')]
    for t in tabs:
        for b in t['buttons']:
            if b['type'] == 'group':
                b['buttons'] = [x for x in b['buttons'] if x['value'] != 'reload']
                if b['label'].endswith('Gemeinschaftsprojekt') or b['label'].endswith('Community project'):
                    if not any(x['value'] == 'projekt vorlage' for x in b['buttons']):
                        b['buttons'].insert(0, B("&aAus Vorlage starten", "&aStart from template", "projekt vorlage", "minecraft:book",
                                                 "Liste der Vorlagen – dann /projekt vorlage <Nr>", "List of templates – then /projekt vorlage <no>"))
    server = tabs[2]
    if not any(b['label'].endswith(L('Selbsterhaltung', 'Self-maintenance')) for b in server['buttons']):
        server['buttons'].insert(1, G("&aSelbsterhaltung", "&aSelf-maintenance", "minecraft:redstone_torch",
                                      "Neustarts, Lag-Bericht", "Restarts, lag report", [
            B("Nächster Neustart", "Next restart", "neustart status", "minecraft:clock"),
            B("&eNeustart in 5 Minuten", "&eRestart in 5 minutes", "neustart 5", "minecraft:redstone", confirm=True),
            C("Neustart in ... Minuten", "Restart in ... minutes", "/neustart ", "minecraft:repeater"),
            B("&cNeustart abbrechen", "&cCancel restart", "neustart abbrechen", "minecraft:barrier"),
            B("&bLag-Bericht", "&bLag report", "lag", "minecraft:observer", "TPS, Items am Boden, volle Chunks", "TPS, ground items, crowded chunks"),
        ], [L("&aSelbsterhaltung: &ftäglicher Neustart mit Ansage, Absturz-Meldung, Lag-Wächter (räumt Items auf, meldet volle Chunks), "
              "alte Logs & unberührte Stadtwelt-Gebiete werden gelöscht. Alles unter &e⚙ Einstellungen → Selbsterhaltung&f.", ""),
            L("&cWichtig: &fIn AMP 'Bei Absturz/Beenden automatisch neu starten' aktivieren, sonst bleibt der Server nach dem Neustart aus.", "")],
           ["&aSelf-maintenance: &fdaily restart with announcements, crash notice, lag watchdog (clears items, reports crowded chunks), "
            "old logs & untouched city areas are deleted. Settings under &e⚙ Settings → Selbsterhaltung&f.",
            "&cImportant: &fenable 'restart automatically on crash/exit' in AMP, otherwise the server stays off after a restart."]))
    note = L("&7Datapacks neu laden (/reload) gibt es nicht mehr als Knopf: Bei so vielen Mods dauert es zu lange "
             "und der Server stürzt ab. Lieber neu starten.",
                                                      "&7There is no /reload button anymore: with this many mods it takes too long and crashes the server. Restart instead.")
    if note not in server['text']:
        server['text'] = server['text'] + [note]
    return tabs


OUT_SRC = {'de': 'src/main/resources/assets/citybuildmenu/default_menu.json',
           'en': 'src/main/resources/assets/citybuildmenu/default_menu_en.json'}
ADMIN = []

if __name__ == '__main__':
    results = {}
    for lang in ('de', 'en'):
        LANG = lang
        ADMIN = admin_tabs()
        src = json.load(open(OUT_SRC[lang], encoding='utf-8'))
        cfg = {k: v for k, v in src.items() if k != 'tabs'}
        cfg['configVersion'] = 21
        cfg['firstJoinTab'] = L('&eStart', '&eStart')
        cfg['tabs'] = build()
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
