package org.foss.materialworlds.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SettingsSuggest
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.foss.materialworlds.data.ConfigRepository
import org.foss.materialworlds.data.LocationHelper
import org.foss.materialworlds.data.MonetSystemColors
import org.foss.materialworlds.data.SolarCalculator
import org.foss.materialworlds.data.WeatherRepository
import org.foss.materialworlds.model.AuroraMode
import org.foss.materialworlds.model.AuroraPalette
import org.foss.materialworlds.model.CitySearchResult
import org.foss.materialworlds.model.ExportAspect
import org.foss.materialworlds.model.FpsLimit
import org.foss.materialworlds.model.PalettePreset
import org.foss.materialworlds.model.PreviewAspect
import org.foss.materialworlds.model.StaticTarget
import org.foss.materialworlds.model.TimeMode
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.model.WeatherMode
import org.foss.materialworlds.model.WeatherSnapshot
import org.foss.materialworlds.model.WorldId
import org.foss.materialworlds.render.SceneRenderer
import org.foss.materialworlds.service.StaticWallpaperController
import org.foss.materialworlds.ui.components.WorldPreviewCanvas
import java.util.Locale
import kotlin.math.roundToInt

private val CustomSeedSwatches = listOf(
    0xFF26A69A.toInt(),
    0xFF00B0FF.toInt(),
    0xFF7C4DFF.toInt(),
    0xFFE040FB.toInt(),
    0xFFFF4081.toInt(),
    0xFFFF6E40.toInt(),
    0xFFFFAB00.toInt(),
    0xFF66BB6A.toInt(),
    0xFF29B6F6.toInt(),
    0xFF8D6E63.toInt()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    repository: ConfigRepository,
    onLaunchLiveWallpaperPicker: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val config by repository.config.collectAsState()
    val weatherSnapshot by repository.weatherSnapshot.collectAsState()
    val monet = remember(config.customSeedArgb) { repository.resolveMonetPalette() }

    val deviceAspectWh = remember(configuration.screenWidthDp, configuration.screenHeightDp) {
        val w = configuration.screenWidthDp.coerceAtLeast(1).toFloat()
        val h = configuration.screenHeightDp.coerceAtLeast(1).toFloat()
        w / h
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var previewScrubHour by remember { mutableStateOf<Float?>(null) }
    var previewAspect by rememberSaveable { mutableStateOf(PreviewAspect.DEVICE) }
    var isBusy by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(config.hasLocation, config.weatherMode, config.realSolarHoursEnabled) {
        if (config.hasLocation && (config.weatherMode == WeatherMode.REAL_AUTO || config.realSolarHoursEnabled)) {
            WeatherRepository.refreshIfStale(context)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Material Worlds",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "FOSS • 12 Mundos • Clima y Sol Real",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = onLaunchLiveWallpaperPicker,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Wallpaper,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Live")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(modifier = Modifier.navigationBarsPadding()) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Outlined.Public, contentDescription = null) },
                    label = { Text("Mundos") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Outlined.Palette, contentDescription = null) },
                    label = { Text("Monet") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
                    label = { Text("Clima") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Outlined.SettingsSuggest, contentDescription = null) },
                    label = { Text("Modos") }
                )
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val availW = maxWidth
            val availH = maxHeight
            val layoutAspect = availW.value / availH.value.coerceAtLeast(1f)
            val useTwoPane = availW >= 580.dp || layoutAspect >= 1.18f
            val adaptivePreviewHeight = when {
                useTwoPane -> (availH * 0.56f).coerceIn(160.dp, 320.dp)
                availH < 460.dp -> 148.dp
                availH < 620.dp -> 184.dp
                else -> (availH * 0.33f).coerceIn(205.dp, 268.dp)
            }
            val gridColumns = when {
                useTwoPane -> if (availW >= 840.dp) 3 else 2
                availW >= 420.dp -> 3
                else -> 2
            }

            val tabContent: @Composable () -> Unit = {
                when (selectedTab) {
                    0 -> WorldsTab(
                        config = config,
                        monet = monet,
                        weatherSnapshot = weatherSnapshot,
                        previewHour = previewScrubHour,
                        columns = gridColumns,
                        thumbAspect = (previewAspect.ratioWh ?: deviceAspectWh).coerceIn(0.62f, 1.15f),
                        onUpdate = { repository.update(it) }
                    )
                    1 -> ColorsAndMonetTab(
                        config = config,
                        monet = monet,
                        onUpdate = { repository.update(it) }
                    )
                    2 -> AuroraAndWeatherTab(
                        config = config,
                        weatherSnapshot = weatherSnapshot,
                        onShowMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        },
                        onUpdate = { repository.update(it) }
                    )
                    3 -> WallpaperModesTab(
                        config = config,
                        isBusy = isBusy,
                        onLaunchLivePicker = onLaunchLiveWallpaperPicker,
                        onApplyStaticNow = {
                            if (isBusy) return@WallpaperModesTab
                            isBusy = true
                            scope.launch {
                                val res = StaticWallpaperController.applyStaticNow(context, previewScrubHour)
                                isBusy = false
                                snackbarHostState.showSnackbar(
                                    if (res.isSuccess) "Fondo estático adaptado a tu pantalla aplicado"
                                    else "Error al aplicar fondo: ${res.exceptionOrNull()?.localizedMessage}"
                                )
                            }
                        },
                        onExportPng = {
                            if (isBusy) return@WallpaperModesTab
                            isBusy = true
                            scope.launch {
                                val res = StaticWallpaperController.exportHighResPng(context, previewScrubHour)
                                isBusy = false
                                snackbarHostState.showSnackbar(
                                    res.fold(
                                        onSuccess = { path -> "PNG guardado en $path" },
                                        onFailure = { e -> "Error al exportar: ${e.localizedMessage}" }
                                    )
                                )
                            }
                        },
                        onUpdate = { transform ->
                            repository.update(transform)
                            StaticWallpaperController.syncSchedule(context, repository.current())
                        }
                    )
                }
            }

            if (useTwoPane) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.45f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        HeroPreviewCard(
                            config = config,
                            monet = monet,
                            weatherSnapshot = weatherSnapshot,
                            canvasHeight = adaptivePreviewHeight,
                            deviceAspectWh = deviceAspectWh,
                            previewAspect = previewAspect,
                            onPreviewAspectChange = { previewAspect = it },
                            scrubHour = previewScrubHour,
                            onScrubHourChange = { previewScrubHour = it }
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.55f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        tabContent()
                        Spacer(Modifier.height(12.dp))
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HeroPreviewCard(
                        config = config,
                        monet = monet,
                        weatherSnapshot = weatherSnapshot,
                        canvasHeight = adaptivePreviewHeight,
                        deviceAspectWh = deviceAspectWh,
                        previewAspect = previewAspect,
                        onPreviewAspectChange = { previewAspect = it },
                        scrubHour = previewScrubHour,
                        onScrubHourChange = { previewScrubHour = it }
                    )
                    tabContent()
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun HeroPreviewCard(
    config: WallpaperConfig,
    monet: MonetSystemColors,
    weatherSnapshot: WeatherSnapshot,
    canvasHeight: Dp,
    deviceAspectWh: Float,
    previewAspect: PreviewAspect,
    onPreviewAspectChange: (PreviewAspect) -> Unit,
    scrubHour: Float?,
    onScrubHourChange: (Float?) -> Unit
) {
    val activeWorld = SceneRenderer.resolveActiveWorld(config)
    val effectiveHour = scrubHour ?: SceneRenderer.resolveCurrentHour(config)
    val simulatedRatio = previewAspect.ratioWh
    val activeWeather = SceneRenderer.resolveActiveWeather(config, weatherSnapshot)
    val solarTimes = SolarCalculator.resolveEffectiveSolarTimes(config, weatherSnapshot)

    Card(
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(canvasHeight)
                    .background(Color(0xFF070B12))
            ) {
                val canvasModifier = if (simulatedRatio != null) {
                    Modifier
                        .fillMaxHeight()
                        .aspectRatio(simulatedRatio, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
                } else {
                    Modifier.fillMaxSize()
                }

                WorldPreviewCanvas(
                    config = config.copy(worldId = activeWorld, rotateWorldsDaily = false),
                    monet = monet,
                    weatherSnapshot = weatherSnapshot,
                    animated = true,
                    overrideHour = scrubHour,
                    modifier = canvasModifier
                )

                // Top-left live weather & solar pills
                if (config.hasLocation || config.weatherMode != WeatherMode.OFF || config.realSolarHoursEnabled) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (config.weatherMode != WeatherMode.OFF) {
                            val tempText = if (config.weatherMode == WeatherMode.REAL_AUTO && weatherSnapshot.temperatureC != null) {
                                " · ${weatherSnapshot.temperatureC.roundToInt()}°C"
                            } else ""
                            val locPrefix = if (config.locationName.isNotBlank() && config.weatherMode == WeatherMode.REAL_AUTO) {
                                "${config.locationName} · "
                            } else ""
                            OverlayInfoPill("$locPrefix${activeWeather.label}$tempText")
                        }
                        if (config.realSolarHoursEnabled && config.hasLocation) {
                            OverlayInfoPill("☀ ${formatHour(solarTimes.sunriseHour)}  ☾ ${formatHour(solarTimes.sunsetHour)}")
                        }
                    }
                }

                // World title + live time pill overlay
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeWorld.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = activeWorld.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.20f)
                        ) {
                            Text(
                                text = formatHour(effectiveHour),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Aspect ratio simulator & 24h scrubber bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AspectRatio,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    PreviewAspect.entries.forEach { aspectOpt ->
                        val labelText = if (aspectOpt == PreviewAspect.DEVICE) {
                            "Pantalla (${formatRatioLabel(deviceAspectWh)})"
                        } else {
                            aspectOpt.label
                        }
                        FilterChip(
                            selected = previewAspect == aspectOpt,
                            onClick = { onPreviewAspectChange(aspectOpt) },
                            label = { Text(labelText, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (scrubHour != null) {
                                "Hora simulada: ${formatHour(effectiveHour)}"
                            } else {
                                "Ciclo: ${config.timeMode.label}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (scrubHour != null) {
                        AssistChip(
                            onClick = { onScrubHourChange(null) },
                            label = { Text("Hora real", style = MaterialTheme.typography.labelSmall) },
                            colors = AssistChipDefaults.assistChipColors()
                        )
                    }
                }

                Slider(
                    value = effectiveHour,
                    onValueChange = { onScrubHourChange(it) },
                    valueRange = 0f..23.99f
                )
            }
        }
    }
}

@Composable
private fun OverlayInfoPill(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.45f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorldsTab(
    config: WallpaperConfig,
    monet: MonetSystemColors,
    weatherSnapshot: WeatherSnapshot,
    previewHour: Float?,
    columns: Int,
    thumbAspect: Float,
    onUpdate: ((WallpaperConfig) -> WallpaperConfig) -> Unit
) {
    SectionCard(title = "12 Islas Flotantes Originales") {
        val worlds = WorldId.entries
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (rowWorlds in worlds.chunked(columns)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (world in rowWorlds) {
                        val isSelected = config.worldId == world && !config.rotateWorldsDaily
                        WorldThumbnailCard(
                            world = world,
                            config = config,
                            monet = monet,
                            weatherSnapshot = weatherSnapshot,
                            previewHour = previewHour,
                            thumbAspect = thumbAspect,
                            selected = isSelected,
                            onClick = {
                                onUpdate { it.copy(worldId = world, rotateWorldsDaily = false) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowWorlds.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        SwitchRow(
            title = "Rotar isla automáticamente cada día",
            subtitle = "Recorre los 12 mundos flotantes automáticamente",
            checked = config.rotateWorldsDaily,
            onCheckedChange = { enabled -> onUpdate { it.copy(rotateWorldsDaily = enabled) } }
        )
    }

    SectionCard(title = "Ciclo Solar y Hora del Día") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TimeMode.entries.forEach { mode ->
                FilterChip(
                    selected = config.timeMode == mode,
                    onClick = { onUpdate { it.copy(timeMode = mode) } },
                    label = { Text(mode.label) }
                )
            }
        }
    }
}

@Composable
private fun WorldThumbnailCard(
    world: WorldId,
    config: WallpaperConfig,
    monet: MonetSystemColors,
    weatherSnapshot: WeatherSnapshot,
    previewHour: Float?,
    thumbAspect: Float,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp)
            )
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(thumbAspect)
        ) {
            WorldPreviewCanvas(
                config = config.copy(worldId = world, rotateWorldsDaily = false),
                monet = monet,
                weatherSnapshot = weatherSnapshot,
                animated = false,
                overrideHour = previewHour,
                modifier = Modifier.fillMaxSize()
            )

            if (selected) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(4.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 7.dp)
            ) {
                Text(
                    text = world.title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorsAndMonetTab(
    config: WallpaperConfig,
    monet: MonetSystemColors,
    onUpdate: ((WallpaperConfig) -> WallpaperConfig) -> Unit
) {
    SectionCard(title = "Efectos Dinámicos con Material You (Monet)") {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Text(
                text = "Acentos Monet activos:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            listOf(monet.primary, monet.secondary, monet.tertiary).forEach { c ->
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(c))
                        .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                )
            }
        }

        SwitchRow(
            title = "Auroras Boreales con Monet",
            subtitle = "Tiñe las cortinas y rayos magnéticos con tus 3 acentos Monet del sistema",
            checked = config.monetAuroraSync,
            onCheckedChange = { v -> onUpdate { it.copy(monetAuroraSync = v) } }
        )

        SwitchRow(
            title = "Brillos, Estrellas Fugaces y Partículas con Monet",
            subtitle = "Armoniza luciérnagas, meteoros, rayos, lluvia, halos y ventanas nocturnas",
            checked = config.monetGlowsAndParticles,
            onCheckedChange = { v -> onUpdate { it.copy(monetGlowsAndParticles = v) } }
        )

        SwitchRow(
            title = "Agua, Lagunas, Cascadas y Nubes con Monet",
            subtitle = "Sincroniza reflejos acuáticos, niebla y bruma atmosférica con tu tema",
            checked = config.monetCloudsAndWater,
            onCheckedChange = { v -> onUpdate { it.copy(monetCloudsAndWater = v) } }
        )

        SwitchRow(
            title = "Vegetación y Acentos de la Isla con Monet",
            subtitle = "Adapta pinos, praderas, flores y roca al esquema Monet conservando relieve",
            checked = config.monetIslandAccents,
            onCheckedChange = { v -> onUpdate { it.copy(monetIslandAccents = v) } }
        )

        Spacer(Modifier.height(6.dp))
        LabeledSlider(
            label = "Intensidad global de Monet",
            valueText = "${(config.monetInfluence * 100).roundToInt()}%",
            value = config.monetInfluence,
            valueRange = 0.15f..1.0f,
            onValueChange = { v -> onUpdate { it.copy(monetInfluence = v) } }
        )
    }

    SectionCard(title = "Paleta Atmosférica del Cielo") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PalettePreset.entries.forEach { preset ->
                FilterChip(
                    selected = config.palettePreset == preset,
                    onClick = { onUpdate { it.copy(palettePreset = preset) } },
                    label = { Text(preset.label) }
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = config.palettePreset.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (config.palettePreset == PalettePreset.CUSTOM_SEED) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CustomSeedSwatches.forEach { argb ->
                    val isChosen = config.customSeedArgb == argb
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(
                                width = if (isChosen) 3.dp else 1.dp,
                                color = if (isChosen) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.4f),
                                shape = CircleShape
                            )
                            .clickable { onUpdate { it.copy(customSeedArgb = argb) } }
                    ) {
                        if (isChosen) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        LabeledSlider(
            label = "Saturación del cielo",
            valueText = "${(config.skySaturation * 100).roundToInt()}%",
            value = config.skySaturation,
            valueRange = 0.55f..1.45f,
            onValueChange = { v -> onUpdate { it.copy(skySaturation = v) } }
        )

        SwitchRow(
            title = "Cielo nocturno AMOLED (#000000)",
            subtitle = "Negro puro en pantallas OLED para ahorrar batería y resaltar auroras",
            checked = config.amoledNight,
            onCheckedChange = { v -> onUpdate { it.copy(amoledNight = v) } }
        )
    }

    SectionCard(title = "Encuadre Adaptativo (1:1, 3:2, 16:9, Slab)") {
        Text(
            text = "El motor ajusta automáticamente la isla a cualquier relación de aspecto. Puedes afinar el zoom o desplazamiento aquí:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        LabeledSlider(
            label = "Escala relativa de la isla",
            valueText = "${(config.islandScale * 100).roundToInt()}%",
            value = config.islandScale,
            valueRange = 0.65f..1.35f,
            onValueChange = { v -> onUpdate { it.copy(islandScale = v) } }
        )

        LabeledSlider(
            label = "Desplazamiento vertical",
            valueText = String.format(Locale.US, "%+d%%", (config.islandVerticalBias * 100).roundToInt()),
            value = config.islandVerticalBias,
            valueRange = -0.20f..0.22f,
            onValueChange = { v -> onUpdate { it.copy(islandVerticalBias = v) } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuroraAndWeatherTab(
    config: WallpaperConfig,
    weatherSnapshot: WeatherSnapshot,
    onShowMessage: (String) -> Unit,
    onUpdate: ((WallpaperConfig) -> WallpaperConfig) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    var showCityDialog by remember { mutableStateOf(false) }

    val resolveAndFetchGps: () -> Unit = {
        if (!isRefreshing) {
            isRefreshing = true
            scope.launch {
                val locRes = LocationHelper.resolveCoarseLocation(context)
                locRes.fold(
                    onSuccess = { loc ->
                        onUpdate {
                            it.copy(
                                locationName = loc.displayName,
                                locationLat = loc.latitude,
                                locationLon = loc.longitude
                            )
                        }
                        val wxRes = WeatherRepository.fetchWeatherAndSolar(context, loc.latitude, loc.longitude)
                        isRefreshing = false
                        wxRes.fold(
                            onSuccess = { snap ->
                                val t = snap.temperatureC?.let { "${it.roundToInt()}°C" } ?: ""
                                onShowMessage("Ubicación: ${loc.displayName} · ${snap.condition.label} $t")
                            },
                            onFailure = {
                                onShowMessage("Ubicación guardada (${loc.displayName}); cálculo solar offline activo")
                            }
                        )
                    },
                    onFailure = { e ->
                        isRefreshing = false
                        onShowMessage(e.localizedMessage ?: "No se pudo obtener la ubicación")
                    }
                )
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            resolveAndFetchGps()
        } else {
            onShowMessage("Permiso denegado. Puedes usar 'Buscar ciudad' sin GPS.")
        }
    }

    val solarTimes = SolarCalculator.resolveEffectiveSolarTimes(config, weatherSnapshot)

    SectionCard(title = "Clima Real y Ciclo Solar") {
        // Location & current weather status card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (config.hasLocation) {
                                config.locationName.ifBlank {
                                    String.format(Locale.US, "%.2f°, %.2f°", config.locationLat, config.locationLon)
                                }
                            } else {
                                "Sin ubicación configurada"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val detailLine = if (config.hasLocation) {
                            val wxText = if (weatherSnapshot.fetchedAtMs > 0L) {
                                val temp = weatherSnapshot.temperatureC?.let { "${it.roundToInt()}°C · " } ?: ""
                                "$temp${weatherSnapshot.condition.label} · "
                            } else ""
                            "${wxText}☀ ${formatHour(solarTimes.sunriseHour)}  ☾ ${formatHour(solarTimes.sunsetHour)}"
                        } else {
                            "Usa GPS aproximado o busca tu ciudad (Open-Meteo sin API key)"
                        }
                        Text(
                            text = detailLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (config.hasLocation) {
                    IconButton(
                        enabled = !isRefreshing,
                        onClick = {
                            isRefreshing = true
                            scope.launch {
                                val res = WeatherRepository.refreshIfStale(context, force = true)
                                isRefreshing = false
                                res.fold(
                                    onSuccess = { snap ->
                                        val msg = snap?.let {
                                            val t = it.temperatureC?.let { c -> "${c.roundToInt()}°C · " } ?: ""
                                            "Actualizado: $t${it.condition.label}"
                                        } ?: "Datos actualizados"
                                        onShowMessage(msg)
                                    },
                                    onFailure = { e ->
                                        onShowMessage("Error de red: ${e.localizedMessage}")
                                    }
                                )
                            }
                        }
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Actualizar clima")
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                enabled = !isRefreshing,
                onClick = {
                    if (LocationHelper.hasCoarsePermission(context)) {
                        resolveAndFetchGps()
                    } else {
                        permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Mi ubicación", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            OutlinedButton(
                enabled = !isRefreshing,
                onClick = { showCityDialog = true },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Buscar ciudad", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Spacer(Modifier.height(10.dp))

        SwitchRow(
            title = "Horas reales de amanecer y atardecer",
            subtitle = "Calcula el orto y ocaso astronómicos exactos (funciona también sin internet)",
            checked = config.realSolarHoursEnabled,
            onCheckedChange = { enabled ->
                onUpdate { it.copy(realSolarHoursEnabled = enabled) }
                if (enabled && !config.hasLocation) {
                    onShowMessage("Elige tu ciudad o usa GPS para activar tu hora solar exacta")
                }
            }
        )

        Spacer(Modifier.height(8.dp))
        Text(
            text = "Modo meteorológico",
            style = MaterialTheme.typography.labelLarge
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WeatherMode.entries.forEach { mode ->
                FilterChip(
                    selected = config.weatherMode == mode,
                    onClick = {
                        onUpdate { it.copy(weatherMode = mode) }
                        if (mode == WeatherMode.REAL_AUTO) {
                            if (config.hasLocation) {
                                scope.launch { WeatherRepository.refreshIfStale(context) }
                            } else {
                                onShowMessage("Selecciona tu ubicación o ciudad para obtener el clima real")
                            }
                        }
                    },
                    label = { Text(mode.label) }
                )
            }
        }

        if (config.weatherMode != WeatherMode.OFF) {
            Spacer(Modifier.height(8.dp))
            LabeledSlider(
                label = "Intensidad del clima",
                valueText = "${(config.weatherIntensity * 100).roundToInt()}%",
                value = config.weatherIntensity,
                valueRange = 0.30f..1.40f,
                onValueChange = { v -> onUpdate { it.copy(weatherIntensity = v) } }
            )
        }
    }

    SectionCard(title = "Aurora Boreal") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AuroraMode.entries.forEach { mode ->
                FilterChip(
                    selected = config.auroraMode == mode,
                    onClick = { onUpdate { it.copy(auroraMode = mode) } },
                    label = { Text(mode.label) }
                )
            }
        }

        if (config.auroraMode != AuroraMode.OFF) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Espectro base de la aurora",
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AuroraPalette.entries.forEach { pal ->
                    FilterChip(
                        selected = config.auroraPalette == pal,
                        onClick = { onUpdate { it.copy(auroraPalette = pal) } },
                        label = { Text(pal.label) }
                    )
                }
            }

            SwitchRow(
                title = "Armonizar aurora con Monet",
                subtitle = "Mezcla el espectro elegido con los acentos dinámicos de tu sistema",
                checked = config.monetAuroraSync,
                onCheckedChange = { v -> onUpdate { it.copy(monetAuroraSync = v) } }
            )

            LabeledSlider(
                label = "Brillo de las cortinas boreales",
                valueText = "${(config.auroraIntensity * 100).roundToInt()}%",
                value = config.auroraIntensity,
                valueRange = 0.20f..1.40f,
                onValueChange = { v -> onUpdate { it.copy(auroraIntensity = v) } }
            )

            LabeledSlider(
                label = "Velocidad de ondulación (Modo Live)",
                valueText = String.format(Locale.US, "%.1fx", config.auroraSpeed),
                value = config.auroraSpeed,
                valueRange = 0.30f..2.0f,
                onValueChange = { v -> onUpdate { it.copy(auroraSpeed = v) } }
            )
        }
    }

    SectionCard(title = "Atmósfera, Nubes y Partículas") {
        LabeledSlider(
            label = "Densidad de nubes Material",
            valueText = "${(config.cloudDensity * 100).roundToInt()}%",
            value = config.cloudDensity,
            valueRange = 0f..1f,
            onValueChange = { v -> onUpdate { it.copy(cloudDensity = v) } }
        )

        LabeledSlider(
            label = "Densidad de estrellas y meteoros",
            valueText = "${(config.starDensity * 100).roundToInt()}%",
            value = config.starDensity,
            valueRange = 0f..1f,
            onValueChange = { v -> onUpdate { it.copy(starDensity = v) } }
        )

        SwitchRow(
            title = "Partículas ambientales de cada mundo",
            subtitle = "Luciérnagas, pavesas, pétalos sakura, nieve, bioluminiscencia y hojas",
            checked = config.particlesEnabled,
            onCheckedChange = { v -> onUpdate { it.copy(particlesEnabled = v) } }
        )

        SwitchRow(
            title = "Efecto Parallax al deslizar escritorio",
            subtitle = "Adaptado automáticamente a pantallas cuadradas (1:1), 3:2 y slabs",
            checked = config.parallaxEnabled,
            onCheckedChange = { v -> onUpdate { it.copy(parallaxEnabled = v) } }
        )
    }

    if (showCityDialog) {
        CitySearchDialog(
            onDismiss = { showCityDialog = false },
            onSelectCity = { city ->
                showCityDialog = false
                onUpdate {
                    it.copy(
                        locationName = city.name,
                        locationLat = city.latitude,
                        locationLon = city.longitude
                    )
                }
                isRefreshing = true
                scope.launch {
                    val res = WeatherRepository.fetchWeatherAndSolar(context, city.latitude, city.longitude)
                    isRefreshing = false
                    res.fold(
                        onSuccess = { snap ->
                            val t = snap.temperatureC?.let { "${it.roundToInt()}°C · " } ?: ""
                            onShowMessage("${city.name}: $t${snap.condition.label}")
                        },
                        onFailure = {
                            onShowMessage("${city.name} guardada (cálculo solar offline activo)")
                        }
                    )
                }
            }
        )
    }
}

@Composable
private fun CitySearchDialog(
    onDismiss: () -> Unit,
    onSelectCity: (CitySearchResult) -> Unit
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<CitySearchResult>>(emptyList()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buscar ciudad") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Ciudad o localidad") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        enabled = !searching && query.trim().length >= 2,
                        onClick = {
                            searching = true
                            errorMsg = null
                            scope.launch {
                                val res = WeatherRepository.searchCities(query)
                                searching = false
                                res.fold(
                                    onSuccess = { list ->
                                        results = list
                                        if (list.isEmpty()) errorMsg = "Sin resultados para \"$query\""
                                    },
                                    onFailure = { e ->
                                        errorMsg = "Error buscando: ${e.localizedMessage}"
                                    }
                                )
                            }
                        }
                    ) {
                        if (searching) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.Search, contentDescription = "Buscar")
                        }
                    }
                }

                errorMsg?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (results.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        results.forEachIndexed { idx, city ->
                            if (idx > 0) HorizontalDivider()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectCity(city) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = city.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val subtitle = listOf(city.region, city.country)
                                    .filter { it.isNotBlank() }
                                    .joinToString(", ")
                                if (subtitle.isNotBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WallpaperModesTab(
    config: WallpaperConfig,
    isBusy: Boolean,
    onLaunchLivePicker: () -> Unit,
    onApplyStaticNow: () -> Unit,
    onExportPng: () -> Unit,
    onUpdate: ((WallpaperConfig) -> WallpaperConfig) -> Unit
) {
    SectionCard(title = "Modo 1 • Live Wallpaper Animado") {
        Text(
            text = "Se adapta dinámicamente en tiempo real a rotaciones, plegables y cualquier formato (1:1, 3:2, 16:9, 20:9). Consumo 0% cuando la pantalla está apagada o usas otra app.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FpsLimit.entries.forEach { limit ->
                FilterChip(
                    selected = config.fpsLimit == limit,
                    onClick = { onUpdate { it.copy(fpsLimit = limit) } },
                    label = { Text(limit.label) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onLaunchLivePicker,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Outlined.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Abrir selector Live Wallpaper")
        }
    }

    SectionCard(title = "Modo 2 • Fondo Estático Automático (0% Batería)") {
        Text(
            text = "Renderiza el bitmap exactamente a la resolución y relación de aspecto nativa de tu pantalla sin deformaciones ni recortes.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(8.dp))
        SwitchRow(
            title = "Actualización automática según el día",
            subtitle = "Regenera el fondo estático silenciosamente en segundo plano",
            checked = config.staticAutoEnabled,
            onCheckedChange = { enabled -> onUpdate { it.copy(staticAutoEnabled = enabled) } }
        )

        Spacer(Modifier.height(8.dp))
        val intervals = listOf(30 to "Cada 30 min", 60 to "Cada 1 h", 180 to "Cada 3 h", 360 to "Cada 6 h")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            intervals.forEach { (mins, label) ->
                FilterChip(
                    selected = config.staticIntervalMinutes == mins,
                    onClick = { onUpdate { it.copy(staticIntervalMinutes = mins) } },
                    label = { Text(label) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "Pantalla de destino",
            style = MaterialTheme.typography.labelLarge
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StaticTarget.entries.forEach { target ->
                FilterChip(
                    selected = config.staticTarget == target,
                    onClick = { onUpdate { it.copy(staticTarget = target) } },
                    label = { Text(target.label) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "Formato de exportación PNG",
            style = MaterialTheme.typography.labelLarge
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ExportAspect.entries.forEach { exp ->
                FilterChip(
                    selected = config.exportAspect == exp,
                    onClick = { onUpdate { it.copy(exportAspect = exp) } },
                    label = { Text(exp.label) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = onApplyStaticNow,
                enabled = !isBusy,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.BatterySaver, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Aplicar ahora")
            }

            OutlinedButton(
                onClick = onExportPng,
                enabled = !isBusy,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Guardar PNG")
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun formatHour(hour: Float): String {
    val totalMinutes = ((hour.coerceIn(0f, 23.99f)) * 60f).roundToInt()
    val h = (totalMinutes / 60) % 24
    val m = totalMinutes % 60
    return String.format(Locale.US, "%02d:%02d", h, m)
}

private fun formatRatioLabel(aspectWh: Float): String {
    return when {
        aspectWh in 0.92f..1.08f -> "1:1"
        aspectWh in 0.63f..0.71f -> "3:2"
        aspectWh in 0.54f..0.59f -> "16:9"
        aspectWh < 0.54f -> "Slab"
        aspectWh > 1.08f -> "Horizontal"
        else -> String.format(Locale.US, "%.2f", aspectWh)
    }
}
