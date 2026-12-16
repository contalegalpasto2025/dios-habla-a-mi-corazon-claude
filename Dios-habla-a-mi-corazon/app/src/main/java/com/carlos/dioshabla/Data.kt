package com.carlos.dioshabla

import android.content.Context
import org.json.JSONArray
import java.time.LocalDate
import kotlin.random.Random

data class Verse(
    val id: Int,
    val ref: String,
    val cat: String,
    val text: String,
    val refl: String,
    val moods: List<String>,
    val indirect: Boolean
)

object Cats {
    val list = listOf(
        "fe" to "Fe y confianza en Dios",
        "providencia" to "Divina Providencia",
        "amor" to "Amor infinito de Dios",
        "auxilio" to "Auxilio y protección divina",
        "abandono" to "Abandono a la voluntad de Dios",
        "gracias" to "Acción de gracias",
        "fortaleza" to "Fortaleza y perseverancia",
        "maria" to "Santísima Virgen María",
        "jose" to "San José",
        "sabiduria" to "Sabiduría y propósito de vida"
    )

    fun name(id: String): String = list.firstOrNull { it.first == id }?.second ?: id
}

object Bible {
    private var cache: List<Verse>? = null

    fun all(ctx: Context): List<Verse> {
        cache?.let { return it }
        val raw = ctx.assets.open("versiculos.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(raw)
        val out = ArrayList<Verse>()
        for (k in 0 until arr.length()) {
            val o = arr.getJSONObject(k)
            val ml = ArrayList<String>()
            val m = o.optJSONArray("m")
            if (m != null) {
                for (j in 0 until m.length()) ml.add(m.getString(j))
            }
            out.add(
                Verse(
                    o.getInt("i"),
                    o.getString("r"),
                    o.getString("c"),
                    o.getString("t"),
                    o.getString("x"),
                    ml,
                    o.optInt("d", 0) == 1
                )
            )
        }
        cache = out
        return out
    }

    fun byId(ctx: Context, id: Int): Verse? = all(ctx).firstOrNull { it.id == id }
}

object Store {
    private fun p(c: Context) = c.getSharedPreferences("dhc", Context.MODE_PRIVATE)

    private fun today(): Long = LocalDate.now().toEpochDay()

    fun ensureToday(c: Context) {
        val sp = p(c)
        if (!sp.contains("cur") || sp.getLong("day", -1L) != today()) draw(c)
    }

    fun current(c: Context): Verse {
        ensureToday(c)
        return Bible.byId(c, p(c).getInt("cur", 0)) ?: draw(c)
    }

    /** Elige un versículo nuevo sin repetir hasta agotar todo el repertorio. */
    fun draw(c: Context): Verse {
        val sp = p(c)
        val all = Bible.all(c)
        val seen = sp.getString("seen", "")!!
            .split(",").mapNotNull { it.toIntOrNull() }.toMutableSet()
        val curId = sp.getInt("cur", -1)
        var pool = all.filter { it.id !in seen && it.id != curId }
        if (pool.isEmpty()) {
            seen.clear()
            pool = all.filter { it.id != curId }
        }
        var choice: List<Verse> = pool
        val pref = sp.getString("cat", "all")!!
        if (pref != "all" && Random.nextInt(100) < 60) {
            val pc = pool.filter { it.cat == pref }
            if (pc.isNotEmpty()) choice = pc
        }
        val v = choice.random()
        seen.add(v.id)

        val entry = "${v.id}:${today()}"
        val old = sp.getString("hist", "")!!
        val list = old.split(";").filter { it.isNotEmpty() }.toMutableList()
        if (list.firstOrNull() != entry) list.add(0, entry)
        val capped = list.take(300)

        sp.edit()
            .putInt("cur", v.id)
            .putLong("day", today())
            .putString("seen", seen.joinToString(","))
            .putString("hist", capped.joinToString(";"))
            .apply()
        return v
    }

    fun history(c: Context): List<Pair<Verse, Long>> {
        val s = p(c).getString("hist", "")!!
        val out = ArrayList<Pair<Verse, Long>>()
        for (e in s.split(";")) {
            val a = e.split(":")
            if (a.size != 2) continue
            val id = a[0].toIntOrNull() ?: continue
            val d = a[1].toLongOrNull() ?: continue
            val v = Bible.byId(c, id) ?: continue
            out.add(Pair(v, d))
        }
        return out
    }

    private fun favIds(c: Context): MutableList<Int> =
        p(c).getString("favs", "")!!.split(",").mapNotNull { it.toIntOrNull() }.toMutableList()

    fun isFav(c: Context, id: Int): Boolean = favIds(c).contains(id)

    fun toggleFav(c: Context, id: Int) {
        val l = favIds(c)
        if (l.contains(id)) {
            l.remove(id)
        } else {
            l.add(0, id)
        }
        p(c).edit().putString("favs", l.joinToString(",")).apply()
    }

    fun favs(c: Context): List<Verse> = favIds(c).mapNotNull { Bible.byId(c, it) }

    fun cat(c: Context): String = p(c).getString("cat", "all")!!

    fun setCat(c: Context, id: String) {
        p(c).edit().putString("cat", id).apply()
    }

    fun randomForMood(c: Context, mood: String, excludeId: Int?): Verse? {
        val l = Bible.all(c).filter { mood in it.moods && it.id != excludeId }
        return if (l.isEmpty()) null else l.random()
    }
}
