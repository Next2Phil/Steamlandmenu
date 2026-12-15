package de.citybuild.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;

/**
 * Trägt den Steamland-Server automatisch in die Multiplayer-Liste ein (ganz oben),
 * ohne die eigene Liste des Spielers zu überschreiben.
 * - Ändert sich die Adresse (z. B. IP → DDNS), wird der vorhandene Eintrag aktualisiert.
 * - Hat der Spieler den Eintrag selbst gelöscht, wird er nicht wieder angelegt.
 */
public final class ServerEntry {
    private ServerEntry() {
    }

    private static boolean done;

    public static void ensure() {
        if (done) {
            return;
        }
        done = true;
        try {
            MenuConfig cfg = CityBuildMenu.config();
            String addr = cfg.serverAddress == null ? "" : cfg.serverAddress.trim();
            if (addr.isEmpty() || !cfg.addToServerList) {
                return;
            }
            String name = cfg.serverName == null || cfg.serverName.isBlank() ? "Steamland" : cfg.serverName;
            String display = cfg.serverListName == null || cfg.serverListName.isBlank() ? name : cfg.serverListName;
            Theme.Settings s = Theme.settings();
            String last = s.serverListAddress == null ? "" : s.serverListAddress;

            ServerList list = new ServerList(Minecraft.getInstance());
            list.load();
            int found = -1;
            for (int i = 0; i < list.size(); i++) {
                ServerData d = list.get(i);
                String plain = d.name == null ? "" : d.name.replaceAll("§.", "");
                if (d.ip.equalsIgnoreCase(addr) || (!last.isEmpty() && d.ip.equalsIgnoreCase(last))
                        || plain.toLowerCase().startsWith(name.toLowerCase())) {
                    found = i;
                    break;
                }
            }
            if (found >= 0) {
                ServerData d = list.get(found);
                if (!d.ip.equalsIgnoreCase(addr)) {
                    d.ip = addr;
                    list.save();
                    CityBuildMenu.LOGGER.info("Steamland-Servereintrag auf {} aktualisiert", addr);
                }
            } else if (last.isEmpty()) {
                list.add(new ServerData(display, addr, ServerData.Type.OTHER), false);
                for (int i = list.size() - 1; i > 0; i--) {
                    list.swap(i, i - 1);
                }
                list.save();
                CityBuildMenu.LOGGER.info("Steamland-Server zur Serverliste hinzugefügt: {}", addr);
            } else {
                // Spieler hat den Eintrag selbst entfernt – respektieren
                return;
            }
            s.serverListAddress = addr;
            Theme.save();
        } catch (Exception e) {
            CityBuildMenu.LOGGER.warn("Serverliste konnte nicht aktualisiert werden", e);
        }
    }
}
