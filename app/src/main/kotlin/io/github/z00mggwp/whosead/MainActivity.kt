package io.github.z00mggwp.whosead

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.text.format.DateFormat
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Date
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var page: LinearLayout
    private val heavy = Typeface.create("sans-serif-black", Typeface.NORMAL)
    private val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)

    /** One line of the list, read in the background together with its icon. */
    private class Row(val visit: Visit, val name: String, val over: String?, val icon: Drawable)
    private class Found(val suspect: Suspect, val name: String, val icon: Drawable, val installed: Boolean)

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { addView(page); isFillViewport = true; clipToPadding = false }
        // Since Android 15 the page also reaches under the bars of the system.
        scroll.setOnApplyWindowInsetsListener { view, insets ->
            @Suppress("DEPRECATION")
            view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop, insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            insets
        }
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        val phone = Phone(applicationContext)
        if (!phone.allowed()) return ask()
        thread {
            val now = System.currentTimeMillis()
            val visits = Judge.visits(phone.shown(now - DAY, now), packageName, phone::about)
            val names = HashMap<String, String>()
            val icons = HashMap<String, Drawable>()
            fun name(app: String) = names.getOrPut(app) { phone.name(app) }
            fun icon(app: String) = icons.getOrPut(app) { phone.icon(app) }
            val found = Judge.suspects(visits).map { Found(it, name(it.app), icon(it.app), phone.installed(it.app)) }
            val rows = visits.asReversed().take(MOST_ROWS).map { v -> Row(v, name(v.app), v.over?.let(::name), icon(v.app)) }
            runOnUiThread { if (!isDestroyed) show(found, rows) }
        }
    }

    private fun ask() {
        page.removeAllViews()
        val box = panel()
        box.add(text(getString(R.string.ask_title), 34f, Color.WHITE, heavy))
        box.add(text(getString(R.string.ask_text), 17f, Color.WHITE), 14)
        page.add(box)
        val rest = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(24), dp(24), dp(24)) }
        rest.add(text(getString(R.string.ask_steps), 17f, getColor(R.color.ink)))
        rest.add(button(getString(R.string.ask_button), getColor(R.color.accent), Color.WHITE) {
            open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }, 20)
        page.add(rest)
    }

    private fun show(found: List<Found>, rows: List<Row>) {
        page.removeAllViews()
        val proven = found.filter { it.suspect.sign == Sign.AD }
        val shown = proven.ifEmpty { found }
        val box = panel()
        val title = when {
            shown.isEmpty() -> R.string.none_title
            proven.isEmpty() -> R.string.look_title
            proven.size == 1 -> R.string.found_one
            else -> R.string.found_many
        }
        box.add(text(getString(title), 34f, Color.WHITE, heavy))
        if (shown.isEmpty()) box.add(text(getString(R.string.none_text), 17f, Color.WHITE), 12)
        for (f in shown) box.add(suspect(f), 24)
        page.add(box)

        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(24), dp(24), dp(24)) }
        list.add(text(getString(R.string.timeline), 17f, getColor(R.color.ink), medium))
        if (rows.isEmpty()) list.add(text(getString(R.string.empty), 16f, getColor(R.color.soft)), 8)
        rows.forEachIndexed { i, row ->
            if (i > 0) list.addView(View(this).apply { setBackgroundColor(getColor(R.color.line)) }, LinearLayout.LayoutParams(MATCH_PARENT, dp(1)))
            list.add(line(row), if (i == 0) 8 else 0)
        }
        page.add(list)
    }

    private fun suspect(f: Found): View {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val head = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        head.addView(ImageView(this).apply { setImageDrawable(f.icon) }, LinearLayout.LayoutParams(dp(52), dp(52)))
        val words = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), 0, 0, 0) }
        words.add(text(f.name, 22f, Color.WHITE, medium))
        if (f.suspect.times > 1) words.add(text(getString(R.string.times, f.suspect.times), 15f, Color.WHITE))
        head.addView(words, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        box.add(head)
        val why = if (f.suspect.sign == Sign.AD) R.string.why_ad else R.string.why_hidden
        box.add(text(getString(why, time(f.suspect.last)), 17f, Color.WHITE), 12)
        if (!f.installed) return box
        val uri = Uri.fromParts("package", f.suspect.app, null)
        val buttons = LinearLayout(this)
        buttons.addView(button(getString(R.string.uninstall), Color.WHITE, getColor(R.color.accent)) { open(Intent(Intent.ACTION_DELETE, uri)) },
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        buttons.addView(button(getString(R.string.info), Color.TRANSPARENT, Color.WHITE) { open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)) },
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(12) })
        box.add(buttons, 16)
        return box
    }

    private fun line(row: Row): View {
        val line = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; minimumHeight = dp(60); setPadding(0, dp(10), 0, dp(10)) }
        line.addView(ImageView(this).apply { setImageDrawable(row.icon) }, LinearLayout.LayoutParams(dp(32), dp(32)))
        val words = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), 0, dp(12), 0) }
        words.add(text(row.name, 17f, getColor(R.color.ink)).apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END })
        val sign = row.visit.sign
        val note = when {
            sign == Sign.AD -> getString(R.string.tag_ad)
            sign == Sign.HIDDEN -> getString(R.string.tag_hidden)
            row.over != null -> getString(R.string.tag_over, row.over)
            else -> null
        }
        val strong = sign == Sign.AD || sign == Sign.HIDDEN
        if (note != null) words.add(text(note, 14f, getColor(if (strong) R.color.ink else R.color.soft), if (strong) heavy else Typeface.DEFAULT))
        line.addView(words, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        line.addView(text(time(row.visit.time), 15f, getColor(R.color.soft)).apply { fontFeatureSettings = "tnum" })
        return line
    }

    private fun panel() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(getColor(R.color.accent))
        setPadding(dp(24), dp(36), dp(24), dp(28))
    }

    private fun text(words: String, size: Float, color: Int, face: Typeface = Typeface.DEFAULT) = TextView(this).apply {
        text = words
        textSize = size
        setTextColor(color)
        typeface = face
        setLineSpacing(0f, if (size > 30) 1f else 1.15f)
    }

    private fun button(words: String, fill: Int, ink: Int, action: () -> Unit) = Button(this).apply {
        text = words
        isAllCaps = false
        textSize = 16f
        typeface = medium
        setTextColor(ink)
        stateListAnimator = null
        minHeight = dp(52)
        val shape = GradientDrawable().apply { setColor(fill); cornerRadius = dp(10).toFloat(); if (fill == Color.TRANSPARENT) setStroke(dp(2), ink) }
        val mask = GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = dp(10).toFloat() }
        background = RippleDrawable(ColorStateList.valueOf(ink and 0x33FFFFFF), shape, mask)
        setOnClickListener { action() }
    }

    private fun LinearLayout.add(view: View, above: Int = 0) =
        addView(view, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(above) })

    private fun open(intent: Intent) = try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Some phones have no page of this kind; the general settings always exist.
        startActivity(Intent(Settings.ACTION_SETTINGS))
    }

    private fun time(at: Long): String = DateFormat.getTimeFormat(this).format(Date(at))

    private fun dp(n: Int) = (n * resources.displayMetrics.density + 0.5f).toInt()

    private companion object {
        const val DAY = 24 * 60 * 60 * 1000L
        const val MOST_ROWS = 100
    }
}
