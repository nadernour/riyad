package com.nad.riyadalsalheen

import android.graphics.Bitmap
import androidx.core.graphics.Insets
import androidx.core.graphics.get
import androidx.core.graphics.luminance
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nad.riyadalsalheen.model.AppTheme
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The status bar's icons and the navigation buttons stand out from what is behind them, measured
 * on the screen itself, in every theme. A gesture bar has no buttons: the system picks its colour.
 */
@RunWith(AndroidJUnit4::class)
class SystemBarsTest : AppTest() {

    @Test fun light() = barsAreReadable(AppTheme.LIGHT)
    @Test fun dark() = barsAreReadable(AppTheme.DARK)
    @Test fun sepia() = barsAreReadable(AppTheme.SEPIA)
    @Test fun gruvbox() = barsAreReadable(AppTheme.GRUVBOX)
    @Test fun black() = barsAreReadable(AppTheme.BLACK)

    private fun barsAreReadable(theme: AppTheme) {
        seed { it[stringPreferencesKey("theme")] = theme.name }
        launchAt(1).use { scenario ->
            val faint = mutableListOf<String>()
            fun check(screen: String) { faint += faintIcons(scenario).map { "$screen: $it" } }
            check("hadith page")
            openAppearancePanel()
            check("appearance panel")
            Espresso.pressBack()
            rule.waitForIdle()
            openMenu()
            check("menu")
            Espresso.pressBack()
            rule.waitForIdle()
            openFromMenu(string(R.string.common_chapters))
            check("chapters")
            assertTrue("$theme: $faint", faint.isEmpty())
        }
    }

    /** The parts of the bars whose icons have less than 3:1 contrast, WCAG's least for icons. */
    private fun faintIcons(scenario: ActivityScenario<MainActivity>): List<String> {
        rule.waitForIdle()
        Thread.sleep(800)   // the system fades its icons from one colour to the other
        lateinit var status: Insets
        lateinit var buttons: Insets
        scenario.onActivity {
            val insets = ViewCompat.getRootWindowInsets(it.window.decorView)!!
            status = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            buttons = insets.getInsets(WindowInsetsCompat.Type.tappableElement())
        }
        val screen = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            .copy(Bitmap.Config.ARGB_8888, false)
        val (w, h) = screen.width to screen.height
        return buildList {
            fun part(name: String, x: IntRange, y: IntRange) {
                val contrast = contrast(screen, x, y)
                if (contrast < 3) add("$name %.1f".format(contrast))
            }
            part("status bar left", 0..w / 4, 0 until status.top)
            part("status bar right", w * 3 / 4 until w, 0 until status.top)
            if (buttons.bottom > 0) for (i in 0..2)   // around the middle of each third, where a button is
                part("button ${i + 1}", w * (4 * i + 1) / 12..w * (4 * i + 3) / 12, h - buttons.bottom until h)
        }
    }

    /** Between the commonest brightness, the background, and the furthest from it that isn't a stray pixel. */
    private fun contrast(screen: Bitmap, x: IntRange, y: IntRange): Double {
        val count = IntArray(101)
        for (i in x) for (j in y) count[(screen[i, j].luminance * 100).toInt()]++
        fun ratio(a: Int, b: Int) = (maxOf(a, b) + 5.0) / (minOf(a, b) + 5.0)
        val background = count.indices.maxBy { count[it] }
        return count.indices.filter { count[it] >= 20 }.maxOf { ratio(it, background) }
    }
}
