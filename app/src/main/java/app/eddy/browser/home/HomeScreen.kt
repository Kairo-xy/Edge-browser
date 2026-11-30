package app.eddy.browser.home

import app.eddy.browser.R
import app.eddy.browser.util.str
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.eddy.browser.browser.BrowserViewModel
import app.eddy.browser.browser.Screen
import app.eddy.browser.settings.SettingsPage
import app.eddy.browser.ui.components.EddyIconButton
import app.eddy.browser.data.database.SiteVisit
import app.eddy.browser.data.models.HomeDensity
import app.eddy.browser.data.models.Settings
import app.eddy.browser.data.models.Shortcut
import app.eddy.browser.ui.animation.entrance
import app.eddy.browser.ui.components.SiteIcon
import app.eddy.browser.ui.theme.Dimens
import app.eddy.browser.ui.theme.LocalReducedMotion
import app.eddy.browser.util.UrlUtils
import java.util.UUID

/** New-tab page: lots of air, one big search field, shortcuts, and what you visit most. */
@Composable
fun HomeScreen(
    vm: BrowserViewModel,
    settings: Settings,
    incognito: Boolean,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf<Shortcut?>(null) }
    val compact = settings.homeDensity == HomeDensity.COMPACT
    val glassBackdrop = rememberLayerBackdrop()

    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
      Box(Modifier.fillMaxSize()) {
        if (settings.homeShowBackground) Box(Modifier.fillMaxSize().layerBackdrop(glassBackdrop)) { AmbientShapes() }
        HomeWaves(Modifier.align(Alignment.BottomCenter))
        BoxWithConstraints(Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.TopCenter) {
            val columns = settings.homeColumns.takeIf { it > 0 } ?: if (maxWidth >= 600.dp) 6 else 4
            Column(
                Modifier.widthIn(max = Dimens.screenMaxWidth).fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = Dimens.gutterLarge),
                horizontalAlignment = Alignment.Start,
            ) {
                Spacer(Modifier.height(if (compact) 40.dp else 72.dp))
                if (settings.homeShowTitle || incognito) {
                    Wordmark(incognito, Modifier.entrance(0))
                    Spacer(Modifier.height(if (compact) 20.dp else 32.dp))
                }
                if (settings.homeShowSearch) {
                    HomeSearchBar(
                        settings, incognito, glassBackdrop, vm::startEditing,
                        onPickEngine = { id -> vm.launchSettings { it.copy(searchEngineId = id) } },
                        modifier = Modifier.entrance(1),
                    )
                    Spacer(Modifier.height(if (compact) 24.dp else 40.dp))
                }

                if (!incognito) {
                    if (settings.homeShowShortcuts) ShortcutGrid(
                        shortcuts = settings.shortcuts,
                        style = settings.shortcutStyle,
                        columns = columns,
                        tileSize = if (compact) Dimens.shortcutSizeCompact else Dimens.shortcutSize,
                        onOpen = { vm.navigate(it.url) },
                        onEdit = { editing = it },
                        onRemove = { s -> vm.launchSettings { it.copy(shortcuts = it.shortcuts.filterNot { x -> x.id == s.id }) } },
                        onReorder = { list -> vm.launchSettings { it.copy(shortcuts = list) } },
                        onAdd = { editing = Shortcut(UUID.randomUUID().toString(), "", "https://", settings.shortcuts.size, settings.shortcuts.size) },
                        onHide = {
                            vm.launchSettings { it.copy(homeShowShortcuts = false) }
                            vm.snackbar(str(R.string.shortcuts_hidden_show_them_again_in_sett), str(R.string.undo)) {
                                vm.launchSettings { it.copy(homeShowShortcuts = true) }
                            }
                        },
                        modifier = Modifier.entrance(2),
                    )
                    Spacer(Modifier.height(32.dp))
                    VisitedSections(vm, settings.homeShowFrequent, settings.homeShowRecent)
                } else {
                    IncognitoNote(vm.incognitoIsolated, Modifier.entrance(2))
                }
                Spacer(Modifier.height(32.dp))
            }
        }
        if (!incognito) EddyIconButton(
            Icons.Rounded.Tune, str(R.string.customize),
            {
                vm.settingsStack.clear()
                vm.settingsStack.addAll(listOf(SettingsPage.APPEARANCE, SettingsPage.START_PAGE))
                vm.screen = Screen.SETTINGS
            },
            Modifier.align(Alignment.TopEnd).padding(contentPadding).padding(8.dp),
        )
      }
    }

    editing?.let { shortcut ->
        ShortcutEditor(
            initial = shortcut,
            isNew = settings.shortcuts.none { it.id == shortcut.id },
            onDismiss = { editing = null },
            onSave = { saved ->
                vm.launchSettings { s ->
                    val exists = s.shortcuts.any { it.id == saved.id }
                    s.copy(shortcuts = if (exists) s.shortcuts.map { if (it.id == saved.id) saved else it } else s.shortcuts + saved)
                }
                editing = null
            },
        )
    }
}

@Composable
private fun Wordmark(incognito: Boolean, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.Start) {
        Text(
            if (incognito) str(R.string.incognito_2) else str(R.string.app_name),
            style = MaterialTheme.typography.displayMedium,
            textAlign = TextAlign.Start,
            color = if (incognito) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun HomeSearchBar(
    settings: Settings,
    incognito: Boolean,
    backdrop: com.kyant.backdrop.Backdrop,
    onClick: () -> Unit,
    onPickEngine: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var picking by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 64.dp).drawBackdrop(
            backdrop = backdrop,
            shape = { RoundedCornerShape(32.dp) },
            effects = {
                vibrancy()
                blur(4.dp.toPx())
                lens(14.dp.toPx(), 28.dp.toPx())
            },
            onDrawSurface = { drawRect(Color.White.copy(alpha = 0.10f)) },
        ),
        shape = RoundedCornerShape(32.dp),
        color = Color.Transparent,
        tonalElevation = 0.dp,
    ) {
        Row(Modifier.padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (incognito) Icons.Rounded.VisibilityOff else Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.primary)
            Text(
                str(R.string.search_or_type_a_url),
                Modifier.weight(1f).padding(start = 14.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // With big system fonts the placeholder needs the room more than the engine name does.
            if (LocalDensity.current.fontScale <= 1.3f) Box {
                Text(
                    settings.searchEngine.name,
                    Modifier.clip(CircleShape)
                        .clickable(onClickLabel = str(R.string.default_search_engine), role = Role.Button) { picking = true }
                        .heightIn(min = Dimens.touchTarget).wrapContentHeight().padding(horizontal = 8.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.outline,
                )
                DropdownMenu(expanded = picking, onDismissRequest = { picking = false }) {
                    settings.allEngines.forEach { engine ->
                        DropdownMenuItem(
                            text = { Text(engine.name) },
                            trailingIcon = { if (engine.id == settings.searchEngineId) Icon(Icons.Rounded.Check, null) },
                            onClick = { picking = false; onPickEngine(engine.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VisitedSections(vm: BrowserViewModel, showFrequent: Boolean, showRecent: Boolean) {
    // Nothing is queried for a section the user turned off.
    val frequent by if (showFrequent) remember { vm.history.frequentSites(8) }.collectAsStateWithLifecycle(emptyList())
        else remember { mutableStateOf(emptyList<SiteVisit>()) }
    val recent by if (showRecent) remember { vm.history.recentSites(5) }.collectAsStateWithLifecycle(emptyList())
        else remember { mutableStateOf(emptyList<SiteVisit>()) }
    if (frequent.isNotEmpty()) {
        SectionTitle(str(R.string.frequently_visited), Modifier.entrance(3))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.entrance(3).fillMaxWidth(),
        ) {
            items(frequent, key = { it.host }) { site ->
                Surface(
                    onClick = { vm.navigate(site.url) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.heightIn(min = Dimens.touchTarget),
                ) {
                    Row(Modifier.padding(start = 8.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        SiteIcon(site.host, size = 28.dp, fetch = true)
                        Text(site.host, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    val recentShown = recent.filter { r -> frequent.take(3).none { it.host == r.host } }.take(4)
    if (recentShown.isNotEmpty()) {
        SectionTitle(str(R.string.recently_visited), Modifier.entrance(4))
        Column(Modifier.entrance(4).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)) {
            recentShown.forEach { RecentRow(it) { vm.navigate(it.url) } }
        }
    }
}

@Composable
private fun RecentRow(site: SiteVisit, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SiteIcon(site.host, size = Dimens.faviconLarge, fetch = true)
        Column(Modifier.padding(start = 14.dp)) {
            Text(site.title.ifBlank { site.host }, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(site.host, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.fillMaxWidth().padding(start = 4.dp, bottom = 10.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun IncognitoNote(isolated: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(str(R.string.private_browsing), style = MaterialTheme.typography.titleMedium)
        Text(
            str(R.string.eddy_does_not_save_the_pages_you_open_he) +
                (if (isolated) str(R.string.it_erases_cookies_and_site_data_when_you)
                else str(R.string.this_device_s_webview_shares_cookies_and)) +
                str(R.string.websites_and_your_network_can_still_see),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Soft layered wave accent at the bottom of the new-tab page. */
@Composable
private fun HomeWaves(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f)
    val secondary = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f)
    val surface = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.20f)
    Canvas(modifier.fillMaxWidth().height(190.dp)) {
        val w = size.width
        val h = size.height
        val wave1 = Path().apply {
            moveTo(0f, h * 0.46f)
            cubicTo(w * 0.25f, h * 0.18f, w * 0.52f, h * 0.72f, w, h * 0.30f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        val wave2 = Path().apply {
            moveTo(0f, h * 0.62f)
            cubicTo(w * 0.28f, h * 0.38f, w * 0.65f, h * 0.84f, w, h * 0.50f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        val wave3 = Path().apply {
            moveTo(0f, h * 0.78f)
            cubicTo(w * 0.34f, h * 0.58f, w * 0.70f, h * 0.92f, w, h * 0.70f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(wave1, primary)
        drawPath(wave2, secondary)
        drawPath(wave3, surface)
    }
}

/** Slow drifting silhouettes behind the content. Cheap: two graphicsLayer transforms, no recomposition. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AmbientShapes() {
    val reduced = LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "ambient")
    val spin by transition.animateFloat(
        0f, 360f, infiniteRepeatable(tween(90_000, easing = LinearEasing), RepeatMode.Restart), label = "spin",
    )
    val drift by transition.animateFloat(
        -1f, 1f, infiniteRepeatable(tween(14_000), RepeatMode.Reverse), label = "drift",
    )
    val first = MaterialTheme.colorScheme.primaryContainer
    val second = MaterialTheme.colorScheme.tertiaryContainer
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.align(Alignment.TopEnd).size(280.dp)
                .graphicsLayer {
                    translationX = 90.dp.toPx() + if (reduced) 0f else drift * 16.dp.toPx()
                    translationY = -70.dp.toPx()
                    rotationZ = if (reduced) 0f else spin
                    alpha = 0.55f
                }
                .background(first, MaterialShapes.Cookie9Sided.toShape()),
        )
        Box(
            Modifier.align(Alignment.BottomStart).size(220.dp)
                .graphicsLayer {
                    translationX = -80.dp.toPx()
                    translationY = 60.dp.toPx() + if (reduced) 0f else drift * 12.dp.toPx()
                    rotationZ = if (reduced) 0f else -spin * 0.8f
                    alpha = 0.4f
                }
                .background(second, MaterialShapes.Clover4Leaf.toShape()),
        )
    }
}
