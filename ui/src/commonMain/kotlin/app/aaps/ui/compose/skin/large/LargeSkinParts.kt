package app.aaps.ui.compose.skin.large

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aaps.core.interfaces.navigation.ElementType
import app.aaps.core.ui.CoreUiStrings
import app.aaps.core.ui.compose.icons.IcSettingsOff
import app.aaps.core.ui.compose.navigation.NavigationRequest
import app.aaps.core.ui.compose.stringResource
import app.aaps.ui.UiStrings
import app.aaps.ui.compose.main.VersionOverlay
import app.aaps.ui.compose.skin.SkinContext
import app.aaps.ui.search.M3SearchBar

/**
 * The top of the large skin: the menu, the search field, the number of notifications (only when there are
 * some) and the settings. The version is a small line under it.
 */
@Composable
internal fun LargeHeader(
    context: SkinContext,
    onNotificationsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLargeSkinPalette.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp, top = 6.dp)
        ) {
            IconButton(onClick = context.openDrawer) {
                Icon(Icons.Filled.Menu, contentDescription = stringResource(CoreUiStrings.open_navigation), tint = palette.text)
            }
            M3SearchBar(
                query = context.searchUiState.query,
                isActive = context.searchUiState.isSearchActive,
                onQueryChange = context.onSearchQueryChange,
                onClearClick = context.onSearchClear,
                onActiveChange = context.onSearchActiveChange,
                modifier = Modifier.weight(1f)
            )
            val count = context.notifications.size
            if (count > 0) {
                val spoken = stringResource(UiStrings.a11y_notifications, count)
                Surface(
                    shape = CircleShape,
                    color = palette.notificationButton,
                    modifier = Modifier
                        .size(44.dp)
                        .clickable(onClick = onNotificationsClick)
                        .semantics { contentDescription = spoken }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = count.toString(), color = palette.notificationText, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            IconButton(onClick = { context.onNavigate(NavigationRequest.Element(ElementType.SETTINGS)) }) {
                Icon(
                    imageVector = if (context.uiState.isSimpleMode) IcSettingsOff else Icons.Filled.Settings,
                    contentDescription = stringResource(CoreUiStrings.settings),
                    tint = palette.textSecondary
                )
            }
        }
        VersionOverlay(
            modifier = Modifier
                .align(Alignment.End)
                .padding(end = 16.dp, bottom = 4.dp)
        )
    }
}
