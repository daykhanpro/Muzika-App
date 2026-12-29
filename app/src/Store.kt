package tm.partsez.player

import android.content.Context

class Store(context: Context) {
    private val p = context.getSharedPreferences("blok", Context.MODE_PRIVATE)
    var favorites: Set<String>
        get() = p.getStringSet("fav", emptySet())!!.toSet()
        set(v) = p.edit().putStringSet("fav", v).apply()
    var sort: Int
        get() = p.getInt("sort", 0)
        set(v) = p.edit().putInt("sort", v).apply()
    val recent: List<String>
        get() = p.getString("recent", "")!!.split(",").filter { it.isNotEmpty() }
    var queue: List<String>
        get() = p.getString("queue", "")!!.split("\n").filter { it.isNotEmpty() }
        set(v) = p.edit().putString("queue", v.joinToString("\n")).apply()
    var theme: Int // 0 garaňky, 1 ýagty, 2 telefon bilen birmeňzeş
        get() = p.getInt("theme", if (flag("light")) 1 else 0)
        set(v) = p.edit().putInt("theme", v).apply()
    val lastId: String? get() = p.getString("last", null)
    val lastPos: Long get() = p.getLong("pos", 0)

    fun flag(k: String) = p.getBoolean(k, false)
    fun setFlag(k: String, v: Boolean) = p.edit().putBoolean(k, v).apply()

    var hidden: Set<String>
        get() = p.getStringSet("hidden", emptySet())!!.toSet()
        set(v) = p.edit().putStringSet("hidden", v).apply()
    var playlists: Set<String>
        get() = p.getStringSet("lists", emptySet())!!.toSet()
        set(v) = p.edit().putStringSet("lists", v).apply()
    fun playlist(name: String) = p.getString("pl:$name", "")!!.split(",").filter { it.isNotEmpty() }
    fun setPlaylist(name: String, ids: List<String>) {
        playlists = playlists + name
        p.edit().putString("pl:$name", ids.distinct().joinToString(",")).apply()
    }
    fun removePlaylist(name: String) {
        playlists = playlists - name
        p.edit().remove("pl:$name").apply()
    }

    fun level(k: String) = p.getInt(k, 0)
    fun setLevel(k: String, v: Int) = p.edit().putInt(k, v).apply()

    fun save(id: String, pos: Long) = p.edit().putString("last", id).putLong("pos", pos).apply()
    fun played(id: String) {
        if (recent.firstOrNull() != id) setLevel("n:$id", level("n:$id") + 1)
        p.edit().putString("recent", (listOf(id) + recent).distinct().take(50).joinToString(",")).apply()
    }
}

var Store.hideShort: Boolean
    get() = flag("short")
    set(v) = setFlag("short", v)
