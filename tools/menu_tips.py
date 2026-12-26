"""Kurze Erklärungen für Knöpfe (Befehl | deutsch | englisch).

Gilt für Knöpfe ohne eigenen Hinweis; mit „!“ davor ersetzt sie auch einen vorhandenen."""

TIPS = {}
for _line in """
trigger cb_land | Bringt dich zu einem freien Platz in der Stadtwelt | Takes you to a free spot in the city world
gs | Bringt dich direkt auf dein Land | Takes you straight to your land
job | 16 Berufe ansehen und einen wählen | See all 16 jobs and pick one
finanzen | Grundgebühr, Miete und Grundstückskasse | Land fee, rent and plot account
bank | Kontostand, einzahlen, abheben | Balance, deposit, withdraw
aufgaben | Drei kleine Aufträge am Tag und drei pro Woche | Three small tasks a day and three per week
spawn | Zurück in die Stadtmitte | Back to the city centre
stadt | Hier baust du auf deinem eigenen Grundstück | Build here on your own plot
farmwelt | Rohstoffe abbauen, wird regelmäßig erneuert | Gather resources, renewed regularly
farmnether | Nether-Rohstoffe, gefährlicher als die Farmwelt | Nether resources, more dangerous than the farm world
home | Zu deinem gespeicherten Zuhause | To your saved home
sethome | Speichert den Platz, an dem du stehst | Saves the place where you are standing
listhomes | Alle deine gespeicherten Orte | All your saved places
tpa %player% | Fragt an, ob du hinkommen darfst | Asks if you may come over
tpahere %player% | Bittet den Spieler, zu dir zu kommen | Asks the player to come to you
besuchen %player% | Reist zum Grundstück des Spielers | Travels to the player's plot
adressbuch | Alle Adressen der Stadt, ein Klick bringt dich hin | All addresses in the city, one click takes you there
gs liste | Alle deine Grundstücke mit Ort | All your plots with their location
besucher | Umschalten: alle willkommen oder nur Freunde | Switch: everyone welcome or friends only
adresse | Zeigt die Adresse deines Grundstücks | Shows the address of your plot
kosten | Was kostet was in Steamland? | What costs what in Steamland?
finanzen bezahlen | Zahlt alle offenen Beträge auf einmal | Pays everything you owe at once
finanzen urlaub ende | Du bist zurück, ab jetzt gelten normale Gebühren | You are back, normal fees apply from now on
finanzen auto alle an | Gebühren werden von selbst abgebucht | Fees are paid automatically
gsverkaufen abbrechen | Nimmt dein Land wieder vom Markt | Takes your land off the market
ftbteams info | Mitglieder und Einstellungen deines Teams | Members and settings of your team
mietvertrag | Laufende Mieten mit Preis und Laufzeit | Current rentals with price and duration
einzahlen | Alle Münzen aus dem Inventar | All coins from your inventory
baltop | Wer hat am meisten auf dem Konto? | Who has the most in their account?
job verlassen | Kündigt deinen Beruf, die Stufe bleibt erhalten | Quits your job, your level is kept
stadtkasse | Wie viel Geld hat die Stadt? | How much money does the city have?
wochenware | Der Stadtladen zahlt dafür diese Woche doppelt | The city shop pays double for it this week
ah | Waren anderer Spieler kaufen oder eigene anbieten | Buy goods from others or offer your own
merkliste | Meldet, wenn ein Item zum Wunschpreis auftaucht | Tells you when an item shows up at your price
laden offen | Zeigt allen, dass dein Laden geöffnet ist | Shows everyone that your shop is open
laden zu | Dein Laden erscheint als geschlossen | Your shop is shown as closed
laden hilfe | Vom Verkaufsstand bis zum Eintrag im Verzeichnis | From the vendor block to the directory entry
haus kaufen | Stell dich in das Gebäude, das du haben willst | Stand inside the building you want
haus home | Bringt dich zu deinem Ladengebäude | Takes you to your shop building
haus verkaufen | Gibt das Gebäude an die Stadt zurück | Returns the building to the city
auftrag | Ware liefern und bezahlt werden | Deliver goods and get paid
vertraege | Deine Abmachungen mit anderen Spielern | Your agreements with other players
brett | Aushänge: Biete, Suche und Aufträge | Notices: offers, requests and jobs
brett biete {preis} {text} | Etwas verkaufen oder anbieten | Sell or offer something
brett suche {preis} {text} | Sag, was du brauchst und zahlst | Say what you need and what you pay
brett auftrag {preis} {text} | Jemanden für eine Arbeit bezahlen | Pay someone to do a job
firma | Eigene Firma gründen oder verwalten | Found or manage your own company
freunde | Wer ist online, und wo? | Who is online, and where?
freunde anfragen | Offene Anfragen annehmen oder ablehnen | Accept or decline open requests
l {text} | Nur Spieler in deiner Nähe lesen es | Only players near you can read it
profil %player% | Beruf, Rang, Titel und Erfolge | Job, rank, title and achievements
msg %player% {text} | Schreibt privat an diesen Spieler | Writes privately to this player
freund %player% | Schickt eine Freundschaftsanfrage | Sends a friend request
post senden %player% {betrag} {nachricht} | Item in der Hand, Geld und Text verschicken | Send the item in your hand, money and text
ignorieren %player% | Seine Nachrichten siehst du nicht mehr | You no longer see this player's messages
ftbteams party invite %player% | Teilt Land und Rechte mit dem Spieler | Shares land and permissions with the player
fahndung | Wer wird gerade gesucht? | Who is currently wanted?
kopfgeld | Aufträge für Kopfgeldjäger | Contracts for bounty hunters
kopfgeld info | Ziel, Belohnung und restliche Zeit | Target, reward and time left
kopfgeld abgeben | Gefangenen an der Wache abliefern | Deliver your prisoner to the station
kopfgeld abgeben {spieler} | Festgenommenen Spieler abliefern | Deliver an arrested player
kopfgeld handschellen | Damit nimmst du Gesuchte lebend fest | Use these to arrest wanted players alive
kopfgeld erhoehen {spieler} {spurs} | Legt eigenes Geld auf ein Kopfgeld drauf | Adds your own money to a bounty
kopfgeld aufgeben | Du gibst das Ziel wieder frei | You release the target again
verwarnungen | Deine Verwarnungen und wann sie verfallen | Your warnings and when they expire
einspruch | Das Team prüft deine Strafe noch einmal | The team checks your penalty again
stellen | Beendet die Jagd, du gehst direkt ins Gefängnis | Ends the hunt, you go straight to prison
strafe | Wie lange musst du noch sitzen? | How long do you still have to serve?
kaution | Kauft dich früher frei | Buys your early release
kalender | Mit jeder Aufgabe eine Stufe weiter | Every task takes you a step further
serie | Jeden Tag einloggen, jede Woche ein Bonus | Log in every day, a bonus every week
saison | Was die Jahreszeit gerade mitbringt | What the current season brings
pvp anstellen 1v1 | Duell mit eigener Ausrüstung | Duel with your own gear
pvp anstellen 2v2 | Zwei Teams mit je zwei Spielern | Two teams of two players
pvp anstellen 3v3 | Zwei Teams mit je drei Spielern | Two teams of three players
pvp zuschauen | Von der Tribüne zusehen | Watch from the stands
pvp verlassen | Warteschlange oder Tribüne verlassen | Leave the queue or the stands
arena | Gemeinsam gegen Monsterwellen und einen Endboss | Together against waves of monsters and a final boss
arena beitreten | Reist in die Arena, dort startet ihr den Kampf | Travels to the arena, start the fight there
arena verlassen | Zurück zum Spawn | Back to spawn
wahl | Kandidaten ansehen und abstimmen | See the candidates and vote
wettbewerb | Thema, Teilnehmer und Abstimmung | Theme, participants and voting
erfolge | Was du schon geschafft hast | What you have already achieved
titel | Steht hinter deinem Namen | Appears behind your name
advancements | Der Fortschrittsbaum von Minecraft | Minecraft's advancement tree
aufstieg | Dein Rang und was der nächste bringt | Your rank and what the next one brings
rangliste | Die Besten in allen Bereichen | The best in every category
spielzeit | Wie lange du schon in Steamland spielst | How long you have been playing in Steamland
spender | Danke an alle Unterstützer | Thanks to all supporters
absetzen | Lässt den getragenen Spieler herunter | Puts down the player you are carrying
faq | Kurze Antworten auf das, was alle fragen | Short answers to what everyone asks
https://discord.gg/ct5fDkJ5hU | Öffnet die Einladung im Browser | Opens the invitation in your browser
hilfe | Komplette Liste als Text | Complete list as text
regeln | Sieben kurze Regeln für alle | Seven short rules for everyone
tipps | Kleine Hinweise ab und zu im Chat | Small hints in chat now and then
reset | Zurück zum Aussehen, das der Server vorgibt | Back to the look set by the server
invsee %player% | Inhalt des Inventars dieses Spielers | Contents of this player's inventory
verwarnungen %player% | Bisherige Verwarnungen dieses Spielers | Previous warnings of this player
notizen %player% | Sieht nur das Team | Only the team can see them
tp %player% | Sofort hin, ohne Anfrage | Go there at once, without asking
tp %player% @s | Holt den Spieler sofort her | Brings the player here at once
heal %player% | Volles Leben und voller Hunger | Full health and food
fly %player% | Schaltet das Fliegen für ihn um | Toggles flying for this player
fly | Schaltet dein Fliegen um | Toggles your flying
notiz %player% {text} | Merkzettel fürs Team | A note for the team
tickets | Fragen und Probleme von Spielern | Questions and problems from players
einspruch liste | Einsprüche prüfen und entscheiden | Review and decide appeals
gefaengnis liste | Gefangene mit restlicher Zeit | Prisoners with time left
gefaengnis besuchen | Reist zum Gefängnis | Travels to the prison
einstellungen | Alle Werte des Servers, mit Erklärung | All server values, with explanations
function citybuild:admin/set_spawn | Neuer Ankunftsort für alle Spieler, genau hier | New arrival point for everyone, right here
setworldspawn | Wer in die Stadtwelt reist, landet hier | Players travelling to the city world arrive here
steamland stadt claim {radius} | Die Stadt beansprucht die Chunks um dich herum | The city claims the chunks around you
warps setzen {name} {kategorie} | Neuer Warp genau an deinem Platz | New warp exactly where you stand
warps loeschen {name} | Entfernt einen Warp aus dem Warp-Menü | Removes a warp from the warp menu
bereich p1 | Setzt die erste Ecke an deinem Platz | Sets the first corner where you stand
bereich p2 | Setzt die zweite Ecke an deinem Platz | Sets the second corner where you stand
haus admin erstellen {name} {preis} | Macht den Chunk, in dem du stehst, zum Ladengebäude | Turns the chunk you stand in into a shop building
haus admin erweitern {name} | Fügt den Chunk hinzu, in dem du stehst | Adds the chunk you are standing in
haus admin liste | Alle Gebäude mit Preis und Besitzer | All buildings with price and owner
haus admin zuruecknehmen {name} | Das Gebäude gehört wieder der Stadt | The building belongs to the city again
auftrag stadt {menge} {belohnung} | Item in die Hand: so viel davon sucht die Stadt | Hold the item: the city wants this many of it
stadtkasse auszahlen {spieler} {betrag} | Geld der Stadt an einen Spieler geben | Give city money to a player
function citybuild:community/reset | Der Fortschritt beginnt wieder bei null | Progress starts from zero again
vertrag admin liste | Strittige Verträge ansehen und entscheiden | View and decide disputed contracts
mietvertrag liste | Alle laufenden Mieten auf dem Server | All current rentals on the server
mietvertrag admin beenden {id} | Beendet eine Miete mit ihrer Nummer | Ends a rental by its number
function citybuild:admin/double_on | Doppelte Belohnung fürs aktive Spielen | Double rewards for active play
function citybuild:admin/double_off | Wieder normale Belohnungen | Back to normal rewards
function citybuild:daily/new_day | Gibt allen den Tagesbonus schon jetzt | Gives everyone the daily bonus right now
wahl start | Spieler können kandidieren und abstimmen | Players can run for office and vote
wahl ende | Zählt sofort aus und ernennt den Sieger | Counts right away and appoints the winner
bandenkrieg start | Eine große Bande überfällt die Farmwelt | A big gang raids the farm world
bandenkrieg stopp | Die Angreifer verschwinden | The attackers disappear
wettbewerb start {thema} | Thema eingeben, danach können alle bauen | Enter a theme, then everyone can build
wettbewerb ende | Beendet den Wettbewerb sofort | Ends the contest right away
notfall start strom | Spieler reparieren gemeinsam die Leitung | Players repair the power line together
notfall start rohr | Spieler dichten gemeinsam das Rohr ab | Players seal the pipe together
notfall start bank | Räuber überfallen die Bank | Robbers raid the bank
zugladung start | Startet die gemeinsame Lieferung sofort | Starts the joint delivery right away
dungeon stopp | Holt alle Gruppen aus dem Dungeon | Takes all groups out of the dungeon
monatsboss start | Sucht einen Platz in der Farmwelt und lädt alle ein, Beginn nach zwei Minuten | Finds a place in the farm world and invites everyone, starts after two minutes
monatsboss stopp | Der Rostkoloss verschwindet sofort | The Rust Colossus disappears at once
karawane stopp | Beendet alle Karawanen, die gerade unterwegs sind | Ends all caravans currently on the road
nachtzug stopp | Beendet alle laufenden Krimis | Ends all running mysteries
projekt vorlage | Fertige Projekte aus den Einstellungen | Ready-made projects from the settings
projekt neu {stunden} {bonus} {bonusstunden} {name} | Dauer, Lohn-Bonus und Name festlegen | Set duration, wage bonus and name
projekt ziel {menge} | Item in die Hand und die Menge eingeben | Hold the item and enter the amount
projekt start | Ab jetzt können alle spenden | From now on everyone can donate
projekt | Fortschritt und Spender | Progress and donors
projekt abbrechen | Beendet das Projekt ohne Bonus | Ends the project without a bonus
rangliste tafel setzen | Zeigt nacheinander alle Ranglisten | Shows all leaderboards one after another
rangliste tafel setzen {kategorie} | Zeigt immer dieselbe Rangliste | Always shows the same leaderboard
rangliste tafel entfernen | Löscht die Tafel, die dir am nächsten ist | Deletes the board closest to you
rangliste tafel neu | Hilft, wenn Tafeln fehlen oder doppelt sind | Helps when boards are missing or duplicated
ftbranks add {spieler} {rang} | Gibt dem Spieler einen Rang mit seinen Rechten | Gives the player a rank with its permissions
ftbranks remove {spieler} {rang} | Nimmt dem Spieler den Rang wieder ab | Takes the rank away from the player
ftbranks reload | Liest die Rang-Datei neu ein | Reads the rank file again
steamland spieler {name} | Konto, Land, Strafen und Beruf eines Spielers | Account, land, penalties and job of a player
geld geben {spieler} {betrag} | Schreibt Spurs direkt aufs Konto gut | Puts spurs straight into the account
titel geben {spieler} {titel} | Schaltet dem Spieler einen Titel frei | Unlocks a title for the player
neustart status | Wann startet der Server das nächste Mal neu? | When does the server restart next?
neustart 5 | Alle Spieler werden vorher gewarnt | All players are warned beforehand
neustart {minuten} | Du bestimmst, wie lange noch gespielt wird | You decide how long play continues
neustart abbrechen | Der Server läuft normal weiter | The server keeps running
lag | Was bremst den Server gerade? | What is slowing the server down right now?
wartung an {sekunden} {grund} | Danach kommt nur noch das Team auf den Server | Afterwards only the team can join
wartung aus | Alle dürfen wieder beitreten | Everyone can join again
wartung status | Läuft gerade eine Wartung, und für wen? | Is maintenance running, and for whom?
wartung ausnahme {name} | Dieser Spieler darf trotz Wartung beitreten | This player may join despite maintenance
steamland farm reset | Farmwelt neu erzeugen, mit Countdown für alle | Regenerate the farm world, with a countdown for everyone
steamland farm status | Letzter und nächster Reset | Last and next reset
steamland farm abbrechen | Stoppt einen laufenden Countdown | Stops a running countdown
arena aufbauen | Baut die Wellen-Arena neu auf | Rebuilds the wave arena
steamland arena_reset | Stellt die Arena wieder her | Restores the arena
arena stopp | Beendet den laufenden Kampf | Ends the current fight
steamland wochenware_neu | Zieht sofort eine andere Wochenware | Draws a different weekly item right away
steamland markt_reset | Alle Ankaufpreise zurück auf den Grundwert | All buying prices back to their base value
steamland info | Stadtkasse, Ladengebäude und Farmwelt | Treasury, shop buildings and farm world
steamland reload | Liest die Steamland-Einstellungen neu ein | Reads the Steamland settings again
steamland rezepte | Findet Items, die mehrere Mods gleich herstellen | Finds items that several mods craft the same way
pvp aufbauen | Setzt die PvP-Arena komplett neu | Rebuilds the PvP arena completely
pvp stopp | Beendet den laufenden PvP-Kampf | Ends the current PvP fight
pvp zone_aufbauen | Setzt die freie Kampfzone neu | Rebuilds the free combat zone
parkour loeschen | Entfernt alle Parkour-Punkte | Removes all parkour points
vote test {name} | Prüft, ob Vote-Belohnungen ankommen | Checks that vote rewards arrive
event start | Startet das nächste Server-Event sofort | Starts the next server event right away
event ziehen | Beendet das Event und lost die Gewinner aus | Ends the event and draws the winners
event abbrechen | Beendet das Event ohne Gewinner | Ends the event without winners
kreativschutz umgehen | Für dich aus, wird im Protokoll vermerkt | Off for you, noted in the log
kreativschutz | Ist der Schutz an, und gilt er für dich? | Is the guard on, and does it apply to you?
verwarnen %player% {grund} | Ab drei Verwarnungen wird der Spieler gesucht | From three warnings on the player is wanted
mute %player% | Der Spieler kann nicht mehr schreiben | The player can no longer write
unmute %player% | Der Spieler darf wieder schreiben | The player may write again
gefaengnis %player% {minuten} {grund} | Sperrt den Spieler für diese Zeit ein | Jails the player for this long
gefaengnis frei %player% | Entlässt den Spieler sofort | Releases the player right away
fahndung ausschreiben %player% {kopfgeld} {grund} | Kopfgeldjäger dürfen ihn dann jagen | Bounty hunters may then hunt them
kick %player% {grund} | Trennt die Verbindung, er darf wiederkommen | Disconnects them, they may come back
ban %player% {grund} | Sperrt den Spieler dauerhaft aus | Locks the player out permanently
fahndung aufheben {spieler} | Der Spieler wird nicht mehr gesucht | The player is no longer wanted
co inspect | Klicke Blöcke an und sieh, wer sie verändert hat | Click blocks to see who changed them
co lookup r:5 t:1d | Alles, was hier am letzten Tag passiert ist | Everything that happened here in the last day
co lookup u:{u} t:{t} r:{r} | Spieler, Zeitraum und Umkreis eingeben | Enter player, time span and radius
co rollback u:{u} t:{t} r:{r} | Macht Änderungen eines Spielers rückgängig | Undoes a player's changes
co restore u:{u} t:{t} r:{r} | Nimmt das Zurücksetzen wieder zurück | Reverts a rollback
//wand | Linksklick = Ecke 1, Rechtsklick = Ecke 2 | Left click = corner 1, right click = corner 2
//set {block} | Füllt die ganze Auswahl mit einem Block | Fills the whole selection with one block
//replace {von} {zu} | Tauscht einen Block gegen einen anderen | Swaps one block for another
//undo | Letzte Änderung zurücknehmen | Take back the last change
//redo | Zurückgenommene Änderung wiederherstellen | Restore the change you took back
//copy | Merkt sich die Auswahl | Remembers the selection
//paste | Setzt die Kopie an deinem Platz ein | Places the copy where you stand
//schem load {name} | Lädt ein gespeichertes Bauwerk | Loads a saved building
//schem list | Alle gespeicherten Bauwerke | All saved buildings
//sel | Hebt die Markierung auf | Clears the selection
!vermieten {spieler} {miete} {tage} | Spieler, Miete und Dauer festlegen | Choose player, rent and duration
!abheben {betrag} | Holt Geld als Münzen ins Inventar | Takes money out as coins
!pay {spieler} {betrag} | Überweist sofort, auch kleine Beträge | Transfers instantly, small amounts too
!pay %player% {betrag} | Überweist sofort, auch kleine Beträge | Transfers instantly, small amounts too
!stadtkasse spenden {betrag} | Unterstütze Aufträge und Projekte der Stadt | Support the city's orders and projects
!auftrag erstellen {menge} {belohnung} {stunden} | Item in die Hand, dann Menge und Lohn eingeben | Hold the item, then enter amount and reward
!vertrag anbieten {spieler} {betrag} {stunden} {strafe} {aufgabe} | Jemanden sicher für eine Arbeit bezahlen | Pay someone for a job safely
!vertrag anbieten %player% {betrag} {stunden} {strafe} {aufgabe} | Diesen Spieler sicher für eine Arbeit bezahlen | Pay this player for a job safely
!firma gruenden {name} {kuerzel} | Name aussuchen, das Kürzel steht vor eurem Namen | Pick a name, the tag appears in front of yours
!post senden {spieler} {betrag} {nachricht} | Item in der Hand, Geld und Text, auch offline | Item in your hand, money and text, also offline
!merkliste {preis} | Item in die Hand und Höchstpreis eingeben | Hold the item and enter your highest price
!geworben {spieler} | Ihr bekommt beide einen Bonus | You both get a bonus
!wahl kandidieren {slogan} | Mit einem kurzen Wahlspruch antreten | Run for office with a short slogan
!home {name} | Reist zu einem Home mit Namen | Travels to a named home
!sethome {name} | Speichert den Platz unter eigenem Namen | Saves this place under its own name
!ftbteams party create {name} | Danach teilt ihr Land und Rechte | Afterwards you share land and permissions
!ftbteams party invite {spieler} | Der Spieler teilt dann Land und Rechte mit dir | The player then shares land and permissions with you
!post | Pakete von anderen Spielern abholen | Collect parcels from other players
!shop | Kaufen und verkaufen zu Tagespreisen | Buy and sell at daily prices
!befehle | Nach Themen sortiert, ein Klick führt aus | Sorted by topic, one click runs them
!bgpick | Dein Bild hinter dem Menü, ab Ordensschwester | Your picture behind the menu, from Ordensschwester
!einrichtung | Was ist fertig, was fehlt noch? | What is done, what is still missing?
!modeinstellungen | Alle Mods einstellen, mit Sicherung | Configure all mods, with backup
!modzentrale | Tickets, Einsprüche und Verwarnungen | Tickets, appeals and warnings
!gutschein verwalten | Codes für Geld, Schlüssel oder Titel | Codes for money, keys or titles
!termine | Alle Events im Kalender, mit Erinnerung | All events in a calendar, with reminders
!wettbewerb teilnehmen | Stell dich an dein Bauwerk | Stand next to your build
!finanzen einzahlen {betrag} | Gebühren kommen zuerst aus der Kasse | Fees are taken from the fund first
!verkaufen | Mit Vorschau, Werkzeuge bleiben | With preview, tools stay
!kontoauszug | Einnahmen und Ausgaben, 7 Tage | Income and spending, 7 days
!kisten | Schlüssel: Voten, Spielzeit, Erfolge, Parkour | Keys: voting, playtime, achievements, parkour
!news verwalten | Neuigkeiten und Umfragen schreiben | Write news and polls
""".strip().split("\n"):
    _k, _de, _en = [x.strip() for x in _line.split(" | ")]
    TIPS[_k] = {"de": _de, "en": _en}


def fill(node, lang):
    """Leere Hinweise ergänzen (auch in Untergruppen)."""
    if isinstance(node, dict):
        if "label" in node:
            key = node.get("value") or node.get("type", "")
            tip = TIPS.get("!" + key) or (None if node.get("tooltip") else TIPS.get(key))
            if tip:
                node["tooltip"] = tip[lang]
        for v in node.values():
            fill(v, lang)
    elif isinstance(node, list):
        for v in node:
            fill(v, lang)
