package de.citybuild.menu;

import com.google.gson.JsonObject;

/** Ungelesenes vom Server: Neuigkeiten, Pakete, Benachrichtigungen – für die kleinen Zahlen am Menü-Knopf. */
public final class Badges {
    private Badges() {
    }

    static int news, post, notes;

    static void read(JsonObject o) {
        news = o.has("news") ? o.get("news").getAsInt() : 0;
        post = o.has("post") ? o.get("post").getAsInt() : 0;
        notes = o.has("notes") ? o.get("notes").getAsInt() : 0;
    }

    static int total() {
        return news + post + notes;
    }

    static void clear() {
        news = post = notes = 0;
    }
}
