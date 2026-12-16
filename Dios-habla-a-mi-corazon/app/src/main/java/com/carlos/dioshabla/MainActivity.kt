package com.carlos.dioshabla

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var content: LinearLayout
    private lateinit var tabRow: LinearLayout
    private var tab = 0
    private var mood: String? = null
    private var moodVerse: Verse? = null

    private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    private val tabs = listOf("Hoy", "Guardadas", "Necesito a Dios", "María y san José", "Historial", "Ajustes")
    private val moods = listOf(
        "auxilio" to "Auxilio",
        "miedo" to "Miedo",
        "tristeza" to "Tristeza",
        "incertidumbre" to "Incertidumbre",
        "gratitud" to "Agradecimiento"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Scheduler.scheduleMidnight(this)
        buildShell()
        render()
    }

    override fun onResume() {
        super.onResume()
        if (::content.isInitialized) render()
    }

    // ---------- utilidades de interfaz ----------

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun col(id: Int): Int = getColor(id)

    private fun tv(t: String, sp: Float, color: Int, style: Int = Typeface.NORMAL, serif: Boolean = false): TextView {
        val v = TextView(this)
        v.text = t
        v.textSize = sp
        v.setTextColor(color)
        v.typeface = Typeface.create(if (serif) "serif" else "sans-serif", style)
        return v
    }

    private fun pill(label: String, weight: Boolean, onClick: () -> Unit): TextView {
        val t = tv(label, 12f, col(R.color.text_primary), Typeface.BOLD)
        t.gravity = Gravity.CENTER
        t.setPadding(dp(8), dp(10), dp(8), dp(10))
        t.setBackgroundResource(R.drawable.chip_bg)
        val lp = if (weight) LinearLayout.LayoutParams(0, WRAP, 1f) else LinearLayout.LayoutParams(WRAP, WRAP)
        lp.setMargins(0, 0, dp(8), 0)
        t.layoutParams = lp
        t.setOnClickListener { onClick() }
        return t
    }

    private fun sectionTitle(t: String): TextView {
        val v = tv(t, 22f, col(R.color.text_primary), Typeface.BOLD, true)
        v.setPadding(0, dp(18), 0, dp(2))
        return v
    }

    private fun note(t: String): TextView {
        val v = tv(t, 12f, col(R.color.text_secondary))
        v.setPadding(0, dp(6), 0, dp(6))
        return v
    }

    private fun buildShell() {
        val scroll = ScrollView(this)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(20), dp(24), dp(20), dp(40))

        val head = LinearLayout(this)
        head.orientation = LinearLayout.VERTICAL
        head.addView(tv("✝  DIOS HABLA A MI CORAZÓN", 11f, col(R.color.gold), Typeface.BOLD).also { it.letterSpacing = 0.14f })
        head.addView(tv("Tu ventana diaria hacia Dios", 26f, col(R.color.text_primary), Typeface.BOLD, true).also {
            it.setPadding(0, dp(6), 0, dp(14))
        })
        root.addView(head)

        val hs = HorizontalScrollView(this)
        hs.isHorizontalScrollBarEnabled = false
        tabRow = LinearLayout(this)
        tabRow.orientation = LinearLayout.HORIZONTAL
        hs.addView(tabRow)
        root.addView(hs)

        content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        root.addView(content, LinearLayout.LayoutParams(MATCH, WRAP))

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun renderTabs() {
        tabRow.removeAllViews()
        tabs.forEachIndexed { i, name ->
            val sel = i == tab
            val t = tv(name, 14f, if (sel) col(R.color.on_gold) else col(R.color.text_primary), Typeface.BOLD)
            t.setPadding(dp(16), dp(9), dp(16), dp(9))
            t.setBackgroundResource(if (sel) R.drawable.chip_selected else R.drawable.chip_bg)
            val lp = LinearLayout.LayoutParams(WRAP, WRAP)
            lp.setMargins(0, 0, dp(8), 0)
            t.layoutParams = lp
            t.setOnClickListener {
                tab = i
                render()
            }
            tabRow.addView(t)
        }
    }

    private fun render() {
        renderTabs()
        content.removeAllViews()
        when (tab) {
            0 -> screenToday()
            1 -> screenSaved()
            2 -> screenNeed()
            3 -> screenMaryJoseph()
            4 -> screenHistory()
            else -> screenSettings()
        }
    }

    private fun verseCard(v: Verse, withNext: Boolean, onChange: () -> Unit = { render() }): View {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setBackgroundResource(R.drawable.card_glass)
        card.setPadding(dp(20), dp(18), dp(20), dp(16))
        val lp = LinearLayout.LayoutParams(MATCH, WRAP)
        lp.setMargins(0, dp(12), 0, dp(4))
        card.layoutParams = lp

        card.addView(tv(Cats.name(v.cat).uppercase(), 11f, col(R.color.gold), Typeface.BOLD).also { it.letterSpacing = 0.1f })
        card.addView(tv("«" + v.text + "»", 20f, col(R.color.text_primary), Typeface.ITALIC, true).also {
            it.setLineSpacing(0f, 1.15f)
            it.setPadding(0, dp(10), 0, dp(8))
        })
        card.addView(tv(v.ref, 13f, col(R.color.gold), Typeface.BOLD))
        if (v.indirect) {
            val quien = if (v.cat == "jose") "san José" else "la Virgen María"
            card.addView(tv("Pasaje relacionado indirectamente con $quien.", 11f, col(R.color.text_secondary)).also {
                it.setPadding(0, dp(4), 0, 0)
            })
        }
        card.addView(tv("REFLEXIÓN (de la aplicación, no es texto bíblico)", 9f, col(R.color.text_secondary), Typeface.BOLD).also {
            it.setPadding(0, dp(14), 0, dp(2))
        })
        card.addView(tv(v.refl, 14f, col(R.color.text_primary)))

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.setPadding(0, dp(16), 0, 0)
        if (withNext) {
            row.addView(pill("Otro versículo", true) {
                Store.draw(this)
                VerseWidget.updateAll(this)
                onChange()
            })
        }
        row.addView(pill(if (Store.isFav(this, v.id)) "♥ Guardada" else "♡ Guardar", true) {
            Store.toggleFav(this, v.id)
            VerseWidget.updateAll(this)
            onChange()
        })
        row.addView(pill("Compartir", true) {
            startActivity(Util.chooser(v))
        })
        card.addView(row)
        return card
    }

    // ---------- pantallas ----------

    private fun screenToday() {
        val v = Store.current(this)
        content.addView(sectionTitle("Mi palabra de hoy"))
        content.addView(verseCard(v, true))
        content.addView(note("Texto bíblico: Biblia Torres Amat. El versículo cambia solo cada día a las 00:00."))
    }

    private fun screenSaved() {
        content.addView(sectionTitle("Palabras que guardo en mi corazón"))
        val l = Store.favs(this)
        if (l.isEmpty()) {
            content.addView(note("Aún no has guardado versículos. Toca «Guardar» en cualquier versículo y aparecerá aquí."))
        }
        for (v in l) content.addView(verseCard(v, false))
    }

    private fun screenNeed() {
        content.addView(sectionTitle("Cuando necesito a Dios"))
        content.addView(note("Elige lo que hay hoy en tu corazón:"))
        val hs = HorizontalScrollView(this)
        hs.isHorizontalScrollBarEnabled = false
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        for ((id, label) in moods) {
            val sel = mood == id
            val t = tv(label, 14f, if (sel) col(R.color.on_gold) else col(R.color.text_primary), Typeface.BOLD)
            t.setPadding(dp(16), dp(9), dp(16), dp(9))
            t.setBackgroundResource(if (sel) R.drawable.chip_selected else R.drawable.chip_bg)
            val lp = LinearLayout.LayoutParams(WRAP, WRAP)
            lp.setMargins(0, 0, dp(8), 0)
            t.layoutParams = lp
            t.setOnClickListener {
                mood = id
                moodVerse = Store.randomForMood(this, id, null)
                render()
            }
            row.addView(t)
        }
        hs.addView(row)
        content.addView(hs)

        val m = mood
        if (m != null) {
            if (moodVerse == null) moodVerse = Store.randomForMood(this, m, null)
            val mv = moodVerse
            if (mv != null) {
                content.addView(verseCard(mv, false))
                val again = pill("Otra palabra para este momento", false) {
                    moodVerse = Store.randomForMood(this, m, moodVerse?.id)
                    render()
                }
                (again.layoutParams as LinearLayout.LayoutParams).setMargins(0, dp(8), 0, 0)
                content.addView(again)
            }
        }
    }

    private fun screenMaryJoseph() {
        content.addView(sectionTitle("Bajo el amparo de María y san José"))
        content.addView(note("Pasajes donde aparecen directamente en las Escrituras. Los que se relacionan de forma indirecta están marcados como tales."))
        content.addView(tv("Santísima Virgen María", 16f, col(R.color.gold), Typeface.BOLD, true).also { it.setPadding(0, dp(14), 0, 0) })
        for (v in Bible.all(this).filter { it.cat == "maria" }) content.addView(verseCard(v, false))
        content.addView(tv("San José", 16f, col(R.color.gold), Typeface.BOLD, true).also { it.setPadding(0, dp(22), 0, 0) })
        for (v in Bible.all(this).filter { it.cat == "jose" }) content.addView(verseCard(v, false))
    }

    private fun screenHistory() {
        content.addView(sectionTitle("Palabras anteriores"))
        val h = Store.history(this)
        if (h.isEmpty()) content.addView(note("Todavía no hay historial."))
        val fmt = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-CO"))
        for ((v, d) in h.take(60)) {
            content.addView(tv(LocalDate.ofEpochDay(d).format(fmt), 12f, col(R.color.text_secondary), Typeface.BOLD).also {
                it.setPadding(dp(4), dp(14), 0, 0)
            })
            content.addView(verseCard(v, false))
        }
    }

    private fun screenSettings() {
        content.addView(sectionTitle("Ajustes"))
        content.addView(tv("Categoría que deseo recibir con mayor frecuencia", 15f, col(R.color.text_primary), Typeface.BOLD).also {
            it.setPadding(0, dp(12), 0, dp(4))
        })
        val cur = Store.cat(this)
        val curName = if (cur == "all") "Todas por igual" else Cats.name(cur)
        content.addView(tv(curName, 14f, col(R.color.gold), Typeface.BOLD))
        val change = pill("Cambiar categoría", false) { chooseCategory() }
        (change.layoutParams as LinearLayout.LayoutParams).setMargins(0, dp(10), 0, 0)
        content.addView(change)

        content.addView(tv("Cómo poner el widget", 15f, col(R.color.text_primary), Typeface.BOLD).also {
            it.setPadding(0, dp(28), 0, dp(4))
        })
        content.addView(note("Mantén presionado un espacio vacío de la pantalla de inicio, toca «Widgets», busca «Dios habla a mi corazón» y arrástralo a tu pantalla."))

        content.addView(tv("Sobre los textos", 15f, col(R.color.text_primary), Typeface.BOLD).also {
            it.setPadding(0, dp(24), 0, dp(4))
        })
        content.addView(note("Los versículos están basados en la Biblia Torres Amat, con numeración moderna (entre paréntesis, la numeración de los Salmos según la Vulgata). Las reflexiones son breves textos de la aplicación y no forman parte de la Escritura. Verifica siempre las citas en tu Biblia."))
    }

    private fun chooseCategory() {
        val names = ArrayList<String>()
        names.add("Todas por igual")
        for (c in Cats.list) names.add(c.second)
        val cur = Store.cat(this)
        var checked = 0
        if (cur != "all") {
            val idx = Cats.list.indexOfFirst { it.first == cur }
            if (idx >= 0) checked = idx + 1
        }
        AlertDialog.Builder(this)
            .setTitle("Categoría con mayor frecuencia")
            .setSingleChoiceItems(names.toTypedArray(), checked) { dialog, which ->
                Store.setCat(this, if (which == 0) "all" else Cats.list[which - 1].first)
                dialog.dismiss()
                render()
            }
            .setNegativeButton("Cerrar", null)
            .show()
    }
}
