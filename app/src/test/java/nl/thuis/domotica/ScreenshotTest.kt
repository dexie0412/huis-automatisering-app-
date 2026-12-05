package nl.thuis.domotica

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import nl.thuis.domotica.ui.ThuisApp
import nl.thuis.domotica.ui.ThuisTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private fun app(): HomeViewModel {
        val vm = HomeViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { ThuisTheme { ThuisApp(vm) } }
        vm.refresh()
        rule.waitForIdle()
        return vm
    }

    @Test fun home() {
        app()
        rule.onNodeWithText("Plafondlamp", useUnmergedTree = true).let { } 
        rule.onRoot().captureRoboImage("../screenshots/1-thuis.png")
    }

    @Test fun sheet() {
        app()
        rule.onAllNodes(androidx.compose.ui.test.hasText("Plafondlamp"))[0].performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("../screenshots/2-bediening.png")
    }

    @Test fun add() {
        app()
        rule.onNodeWithContentDescription("Apparaat toevoegen").performClick()
        rule.waitForIdle()
        captureScreen("../screenshots/3-toevoegen.png")
    }

    @Test fun scenes() {
        app()
        rule.onNodeWithText("Scènes").performClick()
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("../screenshots/4-scenes.png")
    }

    @Test fun settings() {
        app()
        rule.onNodeWithText("Instellingen").performClick()
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("../screenshots/5-instellingen.png")
    }

    @Test fun lampAan() {
        app()
        rule.onAllNodes(androidx.compose.ui.test.hasText("Plafondlamp"))[0].performClick()
        rule.waitForIdle()
        Thread.sleep(500); rule.waitForIdle()
        rule.onRoot().captureRoboImage("../screenshots/6-lampen-aan.png")
    }

    @Test fun hue() {
        app()
        rule.onNodeWithContentDescription("Apparaat toevoegen").performClick()
        rule.onNodeWithText("Philips Hue").performClick()
        rule.waitUntil(15_000) { rule.onAllNodes(androidx.compose.ui.test.hasText("Volgende")).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        captureScreen("../screenshots/7-hue-zoeken.png")
    }

    private fun captureScreen(path: String) =
        com.github.takahirom.roborazzi.captureScreenRoboImage(path)

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onNodeWithContentDescription(d: String) =
        onNode(androidx.compose.ui.test.hasContentDescription(d))
}
