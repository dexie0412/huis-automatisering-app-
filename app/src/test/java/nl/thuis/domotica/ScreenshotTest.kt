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
        vm.register("Sam", "sam@example.com", "welkom123", "welkom123")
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

    @Test fun welkom() {
        val vm = HomeViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { ThuisTheme { ThuisApp(vm) } }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("../screenshots/10-welkom.png")
        rule.onNodeWithText("Account aanmaken").performClick()
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("../screenshots/11-account-aanmaken.png")
    }

    @Test fun inloggen() {
        val vm = HomeViewModel(ApplicationProvider.getApplicationContext())
        vm.register("Sam", "sam@example.com", "welkom123", "welkom123")
        vm.logout()
        rule.setContent { ThuisTheme { ThuisApp(vm) } }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("../screenshots/12-inloggen.png")
    }

    private fun fakeWeather(vm: HomeViewModel) {
        vm.persist(vm.settings.copy(weatherPlace = "Zwolle", weatherLat = 52.51, weatherLon = 6.09))
        val now = java.time.LocalDateTime.now().withMinute(0)
        val codes = listOf(2, 2, 3, 61, 63, 61, 3, 2, 1, 0, 0, 1)
        vm.weather = Weather(
            place = "Zwolle", temp = 7.4, feels = 4.1, humidity = 82, precipitation = 0.0, code = 2,
            windKmh = 18.0, windDir = 225, isDay = true,
            hours = (0 until 24).map { i ->
                HourWeather(now.plusHours(i.toLong()), 7.4 - i * 0.2, codes[i % codes.size], listOf(0, 10, 40, 70, 60, 20)[i % 6], (now.hour + i) % 24 in 8..16)
            },
            days = (0 until 7).map { i ->
                val d = java.time.LocalDate.now().plusDays(i.toLong())
                DayWeather(d, listOf(2, 61, 80, 3, 0, 71, 1)[i], 8.0 + i % 3, 2.0 - i % 4, 1.2, listOf(40, 80, 60, 20, 0, 50, 10)[i],
                    d.atTime(8, 31), d.atTime(16, 29), 1.0)
            },
        )
    }

    @Test fun weer() {
        val vm = app()
        fakeWeather(vm)
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("../screenshots/8-weer-thuis.png")
        rule.onNodeWithText("Half bewolkt").performClick()
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("../screenshots/9-weerbericht.png")
    }

    private fun captureScreen(path: String) =
        com.github.takahirom.roborazzi.captureScreenRoboImage(path)

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onNodeWithContentDescription(d: String) =
        onNode(androidx.compose.ui.test.hasContentDescription(d))
}
