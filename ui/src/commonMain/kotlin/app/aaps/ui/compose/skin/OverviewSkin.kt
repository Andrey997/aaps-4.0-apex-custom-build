package app.aaps.ui.compose.skin

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.aaps.ui.compose.skin.large.LargeSkin
import app.aaps.ui.compose.skin.standard.StandardSkin

/**
 * One look of the main screen. A skin draws the whole screen from a [SkinContext] and must offer
 * every function in it; only the way it shows them is its own.
 *
 * The user picks a skin in Appearance settings ([app.aaps.core.keys.StringKey.OverviewSkin]).
 * [id] is the value stored there.
 */
interface OverviewSkin {

    val id: String

    @Composable
    fun Content(context: SkinContext, modifier: Modifier)
}

/** All skins of the app. The first one is used when the stored value is not known. */
object OverviewSkins {

    val all: List<OverviewSkin> = listOf(StandardSkin, LargeSkin)

    fun byId(id: String): OverviewSkin = all.firstOrNull { it.id == id } ?: all.first()
}
