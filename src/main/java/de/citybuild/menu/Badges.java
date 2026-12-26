package de.citybuild.menu;

import com.google.gson.JsonObject;

/** Ungelesenes vom Server: Neuigkeiten, Pakete, Benachrichtigungen – für die kleinen Zahlen am Menü-Knopf. */
public final class Badges {
    private Badges() {
    }

    static int news, post, notes, bills, friends, tickets;

    static void read(JsonObject o) {
        news = o.has("news") ? o.get("news").getAsInt() : 0;
        post = o.has("post") ? o.get("post").getAsInt() : 0;
        notes = o.has("notes") ? o.get("notes").getAsInt() : 0;
        bills = o.has("bills") ? o.get("bills").getAsInt() : 0;
        friends = o.has("friends") ? o.get("friends").getAsInt() : 0;
        tickets = o.has("tickets") ? o.get("tickets").getAsInt() : 0;
    }

    static int total() {
        return news + post + notes + bills + friends + tickets;
    }

    /** Einträge der Glocke: {Sprach-Schlüssel, Zahl, Befehl, Item}. Nur, was eine Zahl hat. */
    static java.util.List<Object[]> entries() {
        java.util.List<Object[]> l = new java.util.ArrayList<>();
        add(l, "citybuildmenu.bell.news", news, "news", "minecraft:bell");
        add(l, "citybuildmenu.bell.post", post, "post", "minecraft:chest");
        add(l, "citybuildmenu.bell.notes", notes, "nachrichten", "minecraft:paper");
        add(l, "citybuildmenu.bell.bills", bills, "finanzen", "minecraft:writable_book");
        add(l, "citybuildmenu.bell.friends", friends, "freunde anfragen", "minecraft:player_head");
        add(l, "citybuildmenu.bell.tickets", tickets, "tickets", "minecraft:name_tag");
        return l;
    }

    private static void add(java.util.List<Object[]> l, String key, int n, String cmd, String item) {
        if (n > 0) {
            l.add(new Object[]{key, n, cmd, item});
        }
    }

    static void clear() {
        news = post = notes = bills = friends = tickets = 0;
    }
}
