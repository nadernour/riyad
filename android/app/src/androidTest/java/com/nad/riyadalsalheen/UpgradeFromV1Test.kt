package com.nad.riyadalsalheen

import androidx.compose.ui.test.onNodeWithText
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.nad.riyadalsalheen.model.arabic

/**
 * The second half of the upgrade test (`dev.py test`): v1 was installed and used (V1UseTest, in
 * tools/upgrade/), then this build was installed over it, as Play updates the app. What v1 saved
 * must come through: the last hadith read, the bookmarks, the font size and the theme.
 *
 * It runs only when dev.py passes the instrumentation argument upgrade=after; on its own it is
 * skipped, and `dev.py test` leaves it out of the main run.
 *
 * v1 saved its own ids: 152, and 153, which is the book's 154. v2 shows the book's numbers, so
 * what v1 saved as 153 must open hadith 154 and be listed as 154 (book_data/docs/database.md, v1_ids).
 */
@RunWith(AndroidJUnit4::class)
class UpgradeFromV1Test : AppTest() {

    @Test
    fun v1sSettingsComeThrough() {
        assumeTrue("run by dev.py after installing over v1",
            InstrumentationRegistry.getArguments().getString("upgrade") == "after")
        reopenAt(154).use {
            rule.waitForIdle()
            assertTrue("the hadith text in 28 sp", rule.onAllNodes(hadithTextIn(28f)).fetchSemanticsNodes().isNotEmpty())
            openTextPanel()
            assertSliderAt(28f)
            assertThemeIs(if (systemIsDark) R.string.theme_light else R.string.theme_dark)   // v1 was switched away from the system's
            Espresso.pressBack()   // closes the panel
            rule.waitForIdle()
            openMenu()
            val tops = listOf(154, 152).map { rule.onNodeWithText(it.arabic()).fetchSemanticsNode().boundsInRoot.top }
            assertTrue("bookmarks 154 then 152, at $tops", tops[0] < tops[1])
        }
    }
}
