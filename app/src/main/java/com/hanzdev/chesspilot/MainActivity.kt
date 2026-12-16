package com.hanzdev.chesspilot

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity() {
    private val reqCapture = 100
    private var engine: StockfishEngine? = null

    private lateinit var font: Typeface
    private var density = 1f
    private var dark = false

    private var cBg = 0
    private var cCard = 0
    private var cText = 0
    private var cSecondary = 0
    private var cTertiary = 0
    private var cHairline = 0
    private var cAccent = 0
    private var cOnAccent = 0
    private var cAccentSoft = 0

    private var overlayRow: LinearLayout? = null

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        density = resources.displayMetrics.density
        dark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        font = try { resources.getFont(R.font.ios_semibold) } catch (e: Exception) { Typeface.DEFAULT_BOLD }
        applyPalette()

        window.statusBarColor = cBg
        window.navigationBarColor = cBg
        if (!dark) {
            var flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            if (Build.VERSION.SDK_INT >= 26) flags = flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            window.decorView.systemUiVisibility = flags
        }

        engine = StockfishEngine(this)

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(16), dp(24), dp(16), dp(40))

        col.addView(buildHeader())
        col.addView(buildStart())
        col.addView(buildHowItWorks())
        col.addView(buildProtected())
        col.addView(buildStrength())
        col.addView(buildAnalyzer())
        col.addView(buildDeveloper())
        col.addView(buildAbout())

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(cBg)
        scroll.isVerticalScrollBarEnabled = false
        scroll.addView(col)
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        refreshOverlay()
    }

    private fun applyPalette() {
        if (dark) {
            cBg = 0xFF000000.toInt()
            cCard = 0xFF1C1C1E.toInt()
            cText = 0xFFFFFFFF.toInt()
            cSecondary = 0xFF98989F.toInt()
            cTertiary = 0xFF5A5A5F.toInt()
            cHairline = 0x66545458
            cAccent = 0xFF3EC476.toInt()
            cOnAccent = 0xFF08210F.toInt()
            cAccentSoft = 0x263EC476
        } else {
            cBg = 0xFFF2F2F7.toInt()
            cCard = 0xFFFFFFFF.toInt()
            cText = 0xFF000000.toInt()
            cSecondary = 0xFF6C6C70.toInt()
            cTertiary = 0xFFC4C4C7.toInt()
            cHairline = 0x2E3C3C43
            cAccent = 0xFF15803D.toInt()
            cOnAccent = 0xFFFFFFFF.toInt()
            cAccentSoft = 0x1F15803D
        }
    }

    private fun dp(v: Int): Int = (v * density).toInt()

    private fun lp(w: Int, h: Int, weight: Float = 0f): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(w, h, weight)

    private fun label(text: String, size: Float, color: Int): TextView {
        val t = TextView(this)
        t.text = text
        t.textSize = size
        t.setTextColor(color)
        t.typeface = font
        return t
    }

    private fun rounded(color: Int, radiusDp: Int): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(color)
        g.cornerRadius = radiusDp * density
        return g
    }

    private fun press(v: View, onClick: () -> Unit) {
        val ta = obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackground))
        v.foreground = ta.getDrawable(0)
        ta.recycle()
        v.setOnClickListener { onClick() }
    }

    private fun section(title: String): TextView {
        val t = label(title, 14f, cSecondary)
        t.setPadding(dp(16), dp(24), dp(16), dp(8))
        return t
    }

    private fun footnote(text: String): TextView {
        val t = label(text, 13f, cSecondary)
        t.setPadding(dp(16), dp(8), dp(16), 0)
        return t
    }

    private fun card(): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.background = rounded(cCard, 12)
        c.clipToOutline = true
        return c
    }

    private fun LinearLayout.addItem(view: View) {
        if (childCount > 0) {
            val line = View(this@MainActivity)
            line.setBackgroundColor(cHairline)
            val p = lp(LinearLayout.LayoutParams.MATCH_PARENT, 1)
            p.leftMargin = dp(16)
            addView(line, p)
        }
        addView(view, lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
    }

    private fun row(
        title: String,
        detail: String? = null,
        chevron: Boolean = false,
        accent: Boolean = false,
        dot: Boolean = false
    ): LinearLayout {
        val r = LinearLayout(this)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER_VERTICAL
        r.minimumHeight = dp(52)
        r.setPadding(dp(16), dp(8), dp(16), dp(8))
        r.addView(label(title, 17f, if (accent) cAccent else cText), lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        if (dot) {
            val d = View(this)
            d.tag = "dot"
            d.background = rounded(cTertiary, 4)
            val p = lp(dp(8), dp(8))
            p.rightMargin = dp(8)
            r.addView(d, p)
        }
        if (detail != null) {
            val d = label(detail, 17f, cSecondary)
            d.tag = "detail"
            r.addView(d)
        }
        if (chevron) {
            val c = label("\u203A", 24f, cTertiary)
            val p = lp(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            p.leftMargin = dp(8)
            r.addView(c, p)
        }
        return r
    }

    private fun setDetail(r: View, text: String) {
        r.findViewWithTag<TextView>("detail")?.text = text
    }

    private fun button(text: String, filled: Boolean, onClick: () -> Unit): TextView {
        val b = label(text, 17f, if (filled) cOnAccent else cAccent)
        b.gravity = Gravity.CENTER
        b.minHeight = dp(52)
        b.background = rounded(if (filled) cAccent else cAccentSoft, 12)
        b.clipToOutline = true
        press(b, onClick)
        return b
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            Toast.makeText(this, "No app can open this link", Toast.LENGTH_SHORT).show()
        }
    }

    private fun versionName(): String =
        try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0.0"
        } catch (e: Exception) {
            "1.0.0"
        }

    private fun buildHeader(): View {
        val head = LinearLayout(this)
        head.orientation = LinearLayout.HORIZONTAL
        head.gravity = Gravity.CENTER_VERTICAL
        head.setPadding(dp(16), 0, dp(16), 0)

        val titles = LinearLayout(this)
        titles.orientation = LinearLayout.VERTICAL
        titles.addView(label("ChessPilot", 34f, cText))
        val sub = label("Best move from Stockfish, over any chess app", 15f, cSecondary)
        sub.setPadding(0, dp(4), 0, 0)
        titles.addView(sub)
        head.addView(titles, lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val mark = ImageView(this)
        mark.setImageResource(R.drawable.logo_mark)
        mark.scaleType = ImageView.ScaleType.FIT_CENTER
        val p = lp(dp(72), dp(48))
        p.leftMargin = dp(16)
        head.addView(mark, p)
        return head
    }

    private fun buildStart(): View {
        val wrap = LinearLayout(this)
        wrap.orientation = LinearLayout.VERTICAL
        wrap.addView(section("Get started"))

        val c = card()
        val overlay = row("Overlay permission", "Off", chevron = true, dot = true)
        press(overlay) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        overlayRow = overlay
        c.addItem(overlay)
        wrap.addView(c)

        val buttons = LinearLayout(this)
        buttons.orientation = LinearLayout.HORIZONTAL
        val start = button("Start", true) {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Allow display over other apps first", Toast.LENGTH_LONG).show()
            } else {
                val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                @Suppress("DEPRECATION")
                startActivityForResult(mpm.createScreenCaptureIntent(), reqCapture)
            }
        }
        val stop = button("Stop", false) { stopService(Intent(this, CaptureService::class.java)) }
        val sp = lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        sp.rightMargin = dp(6)
        val tp = lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        tp.leftMargin = dp(6)
        buttons.addView(start, sp)
        buttons.addView(stop, tp)
        val bp = lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        bp.topMargin = dp(12)
        wrap.addView(buttons, bp)
        return wrap
    }

    private fun refreshOverlay() {
        val r = overlayRow ?: return
        val on = Settings.canDrawOverlays(this)
        setDetail(r, if (on) "On" else "Off")
        r.findViewWithTag<View>("dot")?.background = rounded(if (on) cAccent else cTertiary, 4)
    }

    private fun buildHowItWorks(): View {
        val wrap = LinearLayout(this)
        wrap.orientation = LinearLayout.VERTICAL
        wrap.addView(section("How it works"))
        val c = card()
        val t = label(
            "1  Allow the overlay, tap Start and accept the screen capture prompt\n\n" +
                "2  Open your chess game with the whole board visible\n\n" +
                "3  With the pieces in the start position, tap Learn on the floating panel, once per piece set\n\n" +
                "4  Play. The board is found automatically and the best move updates by itself",
            15f, cText
        )
        t.setLineSpacing(0f, 1.1f)
        t.setPadding(dp(16), dp(16), dp(16), dp(16))
        c.addView(t)
        wrap.addView(c)
        wrap.addView(footnote("Flip swaps the side at the bottom, Turn swaps whose move it is, Save writes a picture of what the app sees to Pictures/ChessPilot"))
        return wrap
    }

    private fun buildProtected(): View {
        val wrap = LinearLayout(this)
        wrap.orientation = LinearLayout.VERTICAL
        wrap.addView(section("Protected screens"))
        val c = card()

        val info = label(
            "Screens that block capture (FLAG_SECURE) come back black. ChessPilot reads them through root when the phone is rooted. Without root they stay black, so type the position below instead.",
            15f, cSecondary
        )
        info.setPadding(dp(16), dp(16), dp(16), dp(16))
        c.addItem(info)

        val out = label("", 15f, cText)
        out.setPadding(dp(16), dp(12), dp(16), dp(12))
        out.visibility = View.GONE

        val check = row("Check screen access", accent = true)
        press(check) {
            out.visibility = View.VISIBLE
            out.text = "Checking for root"
            Thread {
                val secure = SecureCapture(this, cacheDir)
                val dm = resources.displayMetrics
                val shot = secure.grab(dm.widthPixels, dm.heightPixels)
                val message = if (shot == null) {
                    "Can't read protected screens: " + secure.lastError + "\n" + secure.describe()
                } else {
                    val size = shot.width.toString() + "x" + shot.height
                    shot.recycle()
                    secure.describe() + ", read the screen at " + size
                }
                runOnUiThread { out.text = message }
            }.start()
        }
        c.addItem(check)
        c.addItem(out)
        wrap.addView(c)
        return wrap
    }

    private fun buildStrength(): View {
        val wrap = LinearLayout(this)
        wrap.orientation = LinearLayout.VERTICAL
        wrap.addView(section("Engine strength"))
        val c = card()

        val fullRow = row("Full strength")
        val fullSwitch = Switch(this)
        fullSwitch.isChecked = EngineSettings.elo(this) == null
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        fullSwitch.trackTintList = ColorStateList(states, intArrayOf(cAccent, cTertiary))
        fullSwitch.thumbTintList = ColorStateList.valueOf(Color.WHITE)
        fullRow.addView(fullSwitch)
        c.addItem(fullRow)

        val block = LinearLayout(this)
        block.orientation = LinearLayout.VERTICAL
        block.setPadding(dp(16), dp(12), dp(16), dp(8))
        val strengthOut = label("", 15f, cSecondary)
        val seek = SeekBar(this)
        seek.max = (EngineSettings.MAX_ELO - EngineSettings.MIN_ELO) / EngineSettings.STEP
        seek.progress =
            ((EngineSettings.elo(this) ?: EngineSettings.MAX_ELO) - EngineSettings.MIN_ELO) / EngineSettings.STEP
        seek.progressTintList = ColorStateList.valueOf(cAccent)
        seek.thumbTintList = ColorStateList.valueOf(cAccent)
        seek.setPadding(dp(8), dp(8), dp(8), dp(8))
        block.addView(strengthOut)
        block.addView(seek)
        c.addItem(block)

        fun refreshStrengthOut() {
            val v = EngineSettings.targetElo(fullSwitch.isChecked, seek.progress)
            strengthOut.text =
                if (v == null) "Full strength, the engine plays its hardest"
                else EngineSettings.label(v) + ", slide right for stronger play"
        }
        refreshStrengthOut()

        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fullSwitch.isChecked) refreshStrengthOut()
            }
            override fun onStartTrackingTouch(bar: SeekBar?) { }
            override fun onStopTrackingTouch(bar: SeekBar?) {
                if (!fullSwitch.isChecked) {
                    engine?.setElo(EngineSettings.targetElo(false, seek.progress))
                }
            }
        })

        fullSwitch.setOnCheckedChangeListener { _, full ->
            refreshStrengthOut()
            engine?.setElo(EngineSettings.targetElo(full, seek.progress))
        }
        press(fullRow) { fullSwitch.toggle() }

        wrap.addView(c)
        wrap.addView(footnote("The Elo button on the floating panel changes the same setting"))
        return wrap
    }

    private fun buildAnalyzer(): View {
        val wrap = LinearLayout(this)
        wrap.orientation = LinearLayout.VERTICAL
        wrap.addView(section("Analyze a position"))
        val c = card()

        val input = EditText(this)
        input.hint = "FEN, or UCI moves like e2e4 e7e5 g1f3"
        input.setHintTextColor(cTertiary)
        input.setTextColor(cText)
        input.typeface = font
        input.textSize = 17f
        input.minLines = 2
        input.gravity = Gravity.TOP
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        input.background = null
        input.setPadding(dp(16), dp(16), dp(16), dp(16))
        c.addItem(input)

        val result = label("", 17f, cText)
        result.setPadding(dp(16), dp(12), dp(16), dp(12))
        result.visibility = View.GONE

        val go = row("Analyze position", accent = true)
        press(go) { analyze(input.text.toString(), result) }
        c.addItem(go)
        c.addItem(result)
        wrap.addView(c)
        return wrap
    }

    private fun buildDeveloper(): View {
        val wrap = LinearLayout(this)
        wrap.orientation = LinearLayout.VERTICAL
        wrap.addView(section("Developer"))
        val c = card()

        val profile = LinearLayout(this)
        profile.orientation = LinearLayout.HORIZONTAL
        profile.gravity = Gravity.CENTER_VERTICAL
        profile.setPadding(dp(16), dp(12), dp(16), dp(12))
        val photo = ImageView(this)
        photo.setImageResource(R.drawable.developer)
        photo.scaleType = ImageView.ScaleType.CENTER_CROP
        photo.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setOval(0, 0, view.width, view.height)
            }
        }
        photo.clipToOutline = true
        profile.addView(photo, lp(dp(56), dp(56)))
        val names = LinearLayout(this)
        names.orientation = LinearLayout.VERTICAL
        names.addView(label("Hanz Dev Official", 17f, cText))
        names.addView(label("Developer", 15f, cSecondary))
        val np = lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        np.leftMargin = dp(16)
        profile.addView(names, np)
        c.addItem(profile)

        val telegram = row("Telegram", "@hanzdevoffc", chevron = true)
        press(telegram) { openUrl("https://t.me/hanzdevoffc") }
        c.addItem(telegram)

        val support = row("Support", "Saweria", chevron = true)
        press(support) { openUrl("https://saweria.co/hanzreally") }
        c.addItem(support)

        wrap.addView(c)
        return wrap
    }

    private fun buildAbout(): View {
        val wrap = LinearLayout(this)
        wrap.orientation = LinearLayout.VERTICAL
        wrap.addView(section("About"))
        val c = card()
        c.addItem(row("Version", versionName()))

        val update = row("Check for updates", "", accent = true)
        press(update) { checkForUpdates(update) }
        c.addItem(update)
        wrap.addView(c)
        return wrap
    }

    private fun checkForUpdates(r: View) {
        setDetail(r, "Checking")
        Updater.check(versionName()) { res ->
            runOnUiThread {
                setDetail(r, "")
                when (res) {
                    is Updater.Result.UpToDate ->
                        Toast.makeText(this, "ChessPilot is up to date", Toast.LENGTH_SHORT).show()
                    is Updater.Result.Failed ->
                        Toast.makeText(this, "Could not check for updates: " + res.reason, Toast.LENGTH_LONG).show()
                    is Updater.Result.Available ->
                        AlertDialog.Builder(this)
                            .setTitle("Update available")
                            .setMessage("ChessPilot " + res.version + " is ready. You have " + versionName() + ".")
                            .setPositiveButton("Download") { _, _ -> openUrl(res.url) }
                            .setNegativeButton("Later", null)
                            .show()
                }
            }
        }
    }

    private fun analyze(input: String, out: TextView) {
        val text = input.trim()
        if (text.isEmpty()) {
            out.text = "Type or paste a position first."
            return
        }
        val cmd: String
        val blackToMove: Boolean
        if (text.contains('/')) {
            val f = text.split(Regex("\\s+")).toMutableList()
            if (f.size < 2) f.add("w")
            if (f.size < 3) f.add("-")
            if (f.size < 4) f.add("-")
            if (f.size < 5) f.add("0")
            if (f.size < 6) f.add("1")
            cmd = "position fen " + f.joinToString(" ")
            blackToMove = f[1] == "b"
        } else {
            val moves = text.split(Regex("[\\s,]+")).filter { it.isNotEmpty() }
            val ok = Regex("[a-h][1-8][a-h][1-8][qrbn]?")
            if (moves.any { !ok.matches(it) }) {
                out.text = "Moves must look like e2e4 (start square + end square), not Nf3. Or paste a FEN."
                return
            }
            cmd = "position startpos moves " + moves.joinToString(" ")
            blackToMove = moves.size % 2 == 1
        }

        out.visibility = View.VISIBLE
        out.text = "Thinking…"
        Thread {
            val e = engine ?: StockfishEngine(this).also { engine = it }
            val available = e.available()
            val r = if (available) e.analyzeRaw(cmd, 1000) else null
            runOnUiThread {
                out.text =
                    if (!available) "Stockfish isn't inside this APK (libstockfish.so missing)."
                    else if (r == null) "The engine couldn't read that position."
                    else format(r, blackToMove)
            }
        }.start()
    }

    private fun format(r: EngineResult, black: Boolean): String {
        val b = r.best
        if (b.length < 4 || b == "(none)") return "No legal moves (game over)."
        val mate = r.mate
        val cp = r.cp
        val ev = if (mate != null) {
            val m = if (black) -mate else mate
            if (m > 0) "White mates in $m" else "Black mates in ${-m}"
        } else if (cp != null) {
            String.format(Locale.US, "%+.2f", (if (black) -cp else cp) / 100.0)
        } else "?"
        return (if (black) "Black" else "White") + " to move\nBest move: $b\nEval (White): $ev"
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == reqCapture && resultCode == RESULT_OK && data != null) {
            val i = Intent(this, CaptureService::class.java)
                .putExtra("code", resultCode)
                .putExtra("data", data)
            startForegroundService(i)
            moveTaskToBack(true)
        }
    }

    override fun onDestroy() {
        engine?.stop()
        super.onDestroy()
    }
}
