package app.aaps.ui.compose.skin.large

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import app.aaps.core.interfaces.navigation.ElementType
import app.aaps.ui.compose.quickLaunch.QuickLaunchAction

/**
 * The icon the large skin shows for a quick launch button. Insulin, carbs and calibration get the
 * picture people know from real life (a syringe, an ear of wheat, a drop of blood). Other buttons
 * keep their own icon.
 */
internal fun largeSkinIconFor(action: QuickLaunchAction, ownIcon: ImageVector): ImageVector =
    when ((action as? QuickLaunchAction.StaticAction)?.elementType) {
        ElementType.INSULIN     -> IcSyringe
        ElementType.CARBS       -> IcWheatEar
        ElementType.CALIBRATION -> IcBloodDrop
        else                    -> ownIcon
    }

private fun outlineIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

private fun ImageVector.Builder.stroke(pathData: PathBuilder.() -> Unit) {
    path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = pathData
    )
}

/** A syringe, lying from the lower left to the upper right. */
internal val IcSyringe: ImageVector by lazy {
    outlineIcon("IcSyringe") {
        // Plunger handle and rod
        stroke { moveTo(17f, 3f); lineTo(21f, 7f) }
        stroke { moveTo(19f, 5f); lineTo(15.5f, 8.5f) }
        // Barrel
        stroke {
            moveTo(17f, 7f); lineTo(8f, 16f); lineTo(5.5f, 16f); lineTo(5.5f, 13.5f); lineTo(14.5f, 4.5f)
        }
        // Scale marks
        stroke { moveTo(10.5f, 8.5f); lineTo(12f, 10f) }
        stroke { moveTo(8.5f, 10.5f); lineTo(10f, 12f) }
        // Needle
        stroke { moveTo(5.5f, 16f); lineTo(3f, 21f) }
    }
}

/** An ear of wheat: a stem with grains on both sides. */
internal val IcWheatEar: ImageVector by lazy {
    outlineIcon("IcWheatEar") {
        stroke { moveTo(12f, 22f); lineTo(12f, 5f) }
        stroke { moveTo(12f, 5f); curveTo(10.5f, 4f, 10.5f, 2.5f, 12f, 1.8f); curveTo(13.5f, 2.5f, 13.5f, 4f, 12f, 5f) }
        for (y in listOf(9f, 13f, 17f)) {
            stroke { moveTo(12f, y); curveTo(9f, y - 0.5f, 7.5f, y - 2.5f, 8f, y - 4f); curveTo(10f, y - 3.5f, 11.5f, y - 2f, 12f, y) }
            stroke { moveTo(12f, y); curveTo(15f, y - 0.5f, 16.5f, y - 2.5f, 16f, y - 4f); curveTo(14f, y - 3.5f, 12.5f, y - 2f, 12f, y) }
        }
    }
}

/** A drop of blood. */
internal val IcBloodDrop: ImageVector by lazy {
    outlineIcon("IcBloodDrop") {
        path(fill = SolidColor(Color.Black)) {
            moveTo(12f, 2.5f)
            curveTo(12f, 2.5f, 5.5f, 9.8f, 5.5f, 14.5f)
            curveTo(5.5f, 18.1f, 8.4f, 21f, 12f, 21f)
            curveTo(15.6f, 21f, 18.5f, 18.1f, 18.5f, 14.5f)
            curveTo(18.5f, 9.8f, 12f, 2.5f, 12f, 2.5f)
            close()
        }
    }
}
