package com.wanderwildwood.tana.work

import android.content.Context
import com.wanderwildwood.tana.store.Loc
import com.wanderwildwood.tana.store.SafRoot
import com.wanderwildwood.tana.store.Server
import com.wanderwildwood.tana.ui.DarkMode
import org.json.JSONArray
import org.json.JSONObject

/** A folder kept on the start page, under the name the reader will know it by. */
data class Pin(val loc: Loc, val label: String)

/** What the app remembers between runs. All of it is small, so all of it is one file. */
class Prefs(context: Context) {
    private val app = context.applicationContext
    private val prefs = context.getSharedPreferences("tana", Context.MODE_PRIVATE)

    var sort: Sort
        get() = Sort(
            by = runCatching { SortBy.valueOf(prefs.getString("sort_by", null) ?: "") }.getOrDefault(SortBy.NAME),
            reversed = prefs.getBoolean("sort_reversed", false),
        )
        set(value) = prefs.edit().putString("sort_by", value.by.name).putBoolean("sort_reversed", value.reversed).apply()

    /** The text reader's size, as a place in [TEXT_SIZES]. */
    var textSize: Int
        // KompaktOS sets the text size for the whole phone.
        get() = if (DarkMode.phoneDecides(app)) DEFAULT_TEXT_SIZE else prefs.getInt("text_size", DEFAULT_TEXT_SIZE).coerceIn(0, TEXT_SIZES.lastIndex)
        set(value) = prefs.edit().putInt("text_size", value.coerceIn(0, TEXT_SIZES.lastIndex)).apply()

    /** Folders as a grid of small pictures. */
    var grid: Boolean
        get() = prefs.getBoolean("grid", false)
        set(value) = prefs.edit().putBoolean("grid", value).apply()

    var showHidden: Boolean
        get() = prefs.getBoolean("show_hidden", false)
        set(value) = prefs.edit().putBoolean("show_hidden", value).apply()

    /**
     * Passwords are sealed on the way in and opened on the way out (see [Secrets]); nothing
     * else in the app ever sees the sealed form. One saved in the clear by 0.1 is sealed the
     * first time the list is read.
     */
    var servers: List<Server>
        get() {
            val stored = Server.listFromJson(prefs.getString("servers", null))
            val opened = stored.map { it.copy(password = Secrets.open(it.password)) }
            if (stored.any { it.password.isNotEmpty() && !Secrets.isSealed(it.password) }) servers = opened
            return opened
        }
        set(value) {
            // A sealed password the keystore could not open just now reads as empty; saving the
            // list must not turn it into an empty one for good. It is written back as it was.
            val before = Server.listFromJson(prefs.getString("servers", null)).associate { it.id to it.password }
            val sealed = value.map { s ->
                val old = before[s.id]
                if (s.password.isEmpty() && old != null && Secrets.isSealed(old) && Secrets.open(old).isEmpty()) {
                    s.copy(password = old)
                } else {
                    s.copy(password = Secrets.seal(s.password))
                }
            }
            prefs.edit()
                .putString("servers", Server.listToJson(sealed))
                .apply()
            // Android's picker lists them too, and has to be told.
            ServersProvider.rootsChanged(app)
        }

    /**
     * The choice to use Home's Nextcloud account ([HomeNextcloud]): who it is (server and user,
     * [HomeAccount.Held.who]), empty when it is not used. No password: that is Home's, and the
     * copy in [servers] only mirrors it.
     */
    var homeWho: String
        get() = prefs.getString("home_who", null).orEmpty()
        set(value) = prefs.edit().putString("home_who", value).apply()

    /** The stamp of Home's account as last taken; empty while Home is signed out. */
    var homeStamp: String
        get() = prefs.getString("home_stamp", null).orEmpty()
        set(value) = prefs.edit().putString("home_stamp", value).apply()

    /** What the Nearby page calls this phone to other devices; null until the reader names it. */
    var nearbyName: String?
        get() = prefs.getString("nearby_name", null)
        set(value) = prefs.edit().putString("nearby_name", value).apply()

    /** Three random letters, made once, that tell this phone's default name from another's. */
    var nearbyTag: String?
        get() = prefs.getString("nearby_tag", null)
        set(value) = prefs.edit().putString("nearby_tag", value).apply()

    var others: List<SafRoot>
        get() {
            val array = runCatching { JSONArray(prefs.getString("others", "[]")) }.getOrNull() ?: return emptyList()
            return (0 until array.length()).mapNotNull { i ->
                runCatching {
                    val o = array.getJSONObject(i)
                    SafRoot(o.getString("id"), o.getString("label"), o.optString("note"), o.getString("uri"))
                }.getOrNull()
            }
        }
        set(value) {
            val array = JSONArray()
            value.forEach { array.put(JSONObject().put("id", it.id).put("label", it.label).put("note", it.note).put("uri", it.uri)) }
            prefs.edit().putString("others", array.toString()).apply()
        }

    var pins: List<Pin>
        get() {
            val array = runCatching { JSONArray(prefs.getString("pins", "[]")) }.getOrNull() ?: return emptyList()
            return (0 until array.length()).mapNotNull { i ->
                runCatching {
                    val o = array.getJSONObject(i)
                    Pin(Loc(o.getString("store"), o.getString("path")), o.getString("label"))
                }.getOrNull()
            }
        }
        set(value) {
            val array = JSONArray()
            value.forEach { array.put(JSONObject().put("store", it.loc.store).put("path", it.loc.path).put("label", it.label)) }
            prefs.edit().putString("pins", array.toString()).apply()
        }

    companion object {
        /** Sizes of the text reader, in sp. None is under the house floor of 16. */
        val TEXT_SIZES = listOf(16, 18, 20, 24, 28)
        const val DEFAULT_TEXT_SIZE = 1
    }
}
