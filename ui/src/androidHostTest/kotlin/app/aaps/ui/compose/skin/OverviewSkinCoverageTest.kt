package app.aaps.ui.compose.skin

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.jupiter.api.Test
import java.io.File
import java.lang.reflect.Modifier

/**
 * Every skin must offer every function of the main screen. A skin gets all of them in [SkinContext],
 * so each skin's code must use each part of it: a part that one skin leaves out is a function its
 * users cannot reach.
 *
 * The check reads the sources: each skin lives in its own folder under `skin/`, named by its package.
 */
class OverviewSkinCoverageTest {

    /**
     * Parts a skin may leave out, because they only help the look and are no function of their own.
     * - isDrawerOpen: the standard skin uses it to keep its hiding top bar in place while the menu is open.
     * - manageViewModel: the overview takes it, but no block of the overview uses it.
     * - loopDecisionAt: the loop decision from the graph is our addition; the standard skin stays the
     *   app's own screen, which has no such sheet.
     * - profileSwitch, withProfileProtection: the profile switch in a sheet is our addition too; the standard skin
     *   opens the profile screen, which it reaches through onNavigate.
     */
    private val lookOnly = setOf("isDrawerOpen", "manageViewModel", "loopDecisionAt", "profileSwitch", "withProfileProtection")

    /** What the main view model and the chips view model do for the overview, outside the context's own lambdas. */
    private val viewModelActions = listOf(
        "showTbrInfo",
        "showIobInfo",
        "requestSceneDeactivation",
        "dismissExpiredScene",
        "stopEatReminder",
        "extendEatReminder"
    )

    private val skinRoot = File("src/commonMain/kotlin/app/aaps/ui/compose/skin")

    @Test
    fun everySkinUsesTheWholeContext() {
        val parts = SkinContext::class.java.declaredFields
            .filter { !Modifier.isStatic(it.modifiers) }
            .map { it.name }
            .filter { it !in lookOnly }
        assertThat(parts).isNotEmpty()

        OverviewSkins.all.forEach { skin ->
            val source = sourceOf(skin)
            val missing = parts.filter { !Regex("""context\.$it\b""").containsMatchIn(source) } +
                viewModelActions.filter { !source.contains(it) }
            assertWithMessage("parts of SkinContext the skin '${skin.id}' does not use").that(missing).isEmpty()
        }
    }

    @Test
    fun skinIdsAreUnique() {
        val ids = OverviewSkins.all.map { it.id }
        assertThat(ids).containsNoDuplicates()
        assertThat(OverviewSkins.byId("no such skin")).isEqualTo(OverviewSkins.all.first())
    }

    private fun sourceOf(skin: OverviewSkin): String {
        val folder = File(skinRoot, skin::class.java.packageName.substringAfterLast('.'))
        assertWithMessage("source folder of the skin '${skin.id}': $folder").that(folder.isDirectory).isTrue()
        return folder.walkTopDown().filter { it.extension == "kt" }.joinToString("\n") { it.readText() }
    }
}
