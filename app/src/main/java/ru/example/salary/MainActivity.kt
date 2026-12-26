package ru.example.salary

import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.layout.statusBarsPadding
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.app.TimePickerDialog
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.keyframes
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.delay
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.paint
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.example.salary.data.DayEarning
import ru.example.salary.data.Employee
import ru.example.salary.data.Note
import ru.example.salary.data.NotesStore
import ru.example.salary.data.ScheduleDay
import ru.example.salary.data.ScheduleParser
import java.time.LocalDate
import java.time.LocalTime
import java.time.Duration
import java.time.ZoneId
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")
private val INTERVALS = listOf(1, 3, 6, 12, 24)

/**
 * Светлая тема: всё белое, акцент оранжевый. Все контейнеры Material 3 заданы явно,
 * чтобы ни один элемент не брал лавандовый цвет по умолчанию.
 */
private val DesignLight = lightColorScheme(
    primary = Color(0xFFFF7900),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFF0E6),
    onPrimaryContainer = Color(0xFF3A1500),
    secondary = Color(0xFF80838D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFF0E6),
    onSecondaryContainer = Color(0xFF3A1500),
    tertiary = Color(0xFF8A5A3C),
    background = Color(0xFFF3F4F7),
    onBackground = Color(0xFF30343B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF30343B),
    surfaceVariant = Color(0xFFEDEEF2),
    onSurfaceVariant = Color(0xFF80838D),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFFFFFFF),
    outline = Color(0xFFEAEAF0),
    outlineVariant = Color(0xFFEAEAF0),
    error = Color(0xFFB3261E),
)

/** Glass: светлые материалы iOS, системный синий акцент и спокойная графитовая типографика. */
private val DesignGlass = DesignLight.copy(
    primary = Color(0xFF007AFF),
    onPrimary = Color.White,
    primaryContainer = Color(0x14007AFF),
    onPrimaryContainer = Color(0xFF0057B8),
    secondaryContainer = Color(0x0F007AFF),
    onSecondaryContainer = Color(0xFF0057B8),
    tertiary = Color(0xFF007AFF),
    background = Color(0xFFF2F2F7),
    surface = Color(0xBFFFFFFF),
    surfaceVariant = Color(0x14787880),
    surfaceBright = Color(0xE6FFFFFF),
    surfaceDim = Color(0xFFF2F2F7),
    surfaceContainerLowest = Color(0xD9FFFFFF),
    surfaceContainerLow = Color(0xCCFFFFFF),
    surfaceContainer = Color(0xBFFFFFFF),
    surfaceContainerHigh = Color(0xB3FFFFFF),
    surfaceContainerHighest = Color(0xA6FFFFFF),
    onSurface = Color(0xFF1C1C1E),
    onBackground = Color(0xFF1C1C1E),
    outline = Color(0x33FFFFFF),
    outlineVariant = Color(0x29787880),
    secondary = Color(0xFF6E6E73),
    onSurfaceVariant = Color(0xFF6E6E73),
)

/** Midnight Glass: тёмное стекло iOS с глубоким графитовым фоном и голубым акцентом #64D2FF. */
private val DesignMidnight = darkColorScheme(
    primary = Color(0xFF64D2FF),
    onPrimary = Color(0xFF0A1122),
    primaryContainer = Color(0x2964D2FF),
    onPrimaryContainer = Color(0xFF64D2FF),
    secondaryContainer = Color(0x1A64D2FF),
    onSecondaryContainer = Color(0xFF64D2FF),
    tertiary = Color(0xFF64D2FF),
    background = Color(0xFF0A1122),
    onBackground = Color(0xFFF4F6FA),
    surface = Color(0xC2263050),
    onSurface = Color(0xFFF4F6FA),
    surfaceVariant = Color(0xFF1E2A42),
    onSurfaceVariant = Color(0xFF9AA6BC),
    surfaceBright = Color(0xFF263050),
    surfaceDim = Color(0xFF0A1122),
    outline = Color(0x38FFFFFF),
    outlineVariant = Color(0x24FFFFFF),
    error = Color(0xFFFF6B6B),
)

/** Тёмная тема: тот же оранжевый акцент, графитовые поверхности и светлый текст. */
private val DesignDark = darkColorScheme(
    primary = Color(0xFFFF7900),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF3D2410),
    onPrimaryContainer = Color(0xFFFFE0CC),
    secondary = Color(0xFF9A9DA8),
    onSecondary = Color(0xFF121317),
    secondaryContainer = Color(0xFF3D2410),
    onSecondaryContainer = Color(0xFFFFE0CC),
    tertiary = Color(0xFFD9A073),
    background = Color(0xFF121317),
    onBackground = Color(0xFFE8E9ED),
    surface = Color(0xFF1E2025),
    onSurface = Color(0xFFE8E9ED),
    surfaceVariant = Color(0xFF2A2C33),
    onSurfaceVariant = Color(0xFFC4C7D1),
    surfaceBright = Color(0xFF2A2C33),
    surfaceDim = Color(0xFF121317),
    surfaceContainerLowest = Color(0xFF1A1B20),
    surfaceContainerLow = Color(0xFF1E2025),
    surfaceContainer = Color(0xFF23252B),
    surfaceContainerHigh = Color(0xFF2A2C33),
    surfaceContainerHighest = Color(0xFF31333A),
    outline = Color(0xFF3A3C45),
    outlineVariant = Color(0xFF3A3C45),
    error = Color(0xFFF2B8B5),
)

/** Тёмная ли сейчас тема (по яркости фона палитры). */
@Composable
private fun isDarkPalette(): Boolean {
    val c = MaterialTheme.colorScheme.background
    return (c.red * 0.299f + c.green * 0.587f + c.blue * 0.114f) < 0.5f
}

private enum class Screen { MAIN, SETTINGS, PREMIUMS, DAY, MONTH }

private const val SWIPE_THRESHOLD_PX = 120f

/** Свайп влево/вправо по экрану. Порог — 120 пикселей суммарного смещения. */
private fun Modifier.horizontalSwipe(onSwipeLeft: () -> Unit, onSwipeRight: () -> Unit): Modifier =
    this.pointerInput(onSwipeLeft, onSwipeRight) {
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = {
                when {
                    total <= -SWIPE_THRESHOLD_PX -> onSwipeLeft()
                    total >= SWIPE_THRESHOLD_PX -> onSwipeRight()
                }
            },
            onDragCancel = { total = 0f },
            onHorizontalDrag = { _, dragAmount -> total += dragAmount },
        )
    }

/** Цвета в стиле варианта C. Первый цвет каждого списка — по умолчанию (хранится как 0). */
private val ACCENT_CHOICES = listOf(
    0xFFFF7900.toInt(), // оранжевый (по умолчанию, из ассетов)
    0xFFFFB21A.toInt(), // жёлтый
    0xFFF4515D.toInt(), // красный
    0xFFEC3D9A.toInt(), // розовый
    0xFF9560F5.toInt(), // фиолетовый
    0xFF4565F5.toInt(), // синий
    0xFF28B9E8.toInt(), // голубой
)

private val GLASS_ACCENT_CHOICES = listOf(
    0xFF007AFF.toInt(), // системный синий iOS (по умолчанию для Glass)
    0xFF5E5CE6.toInt(), // индиго
    0xFFAF52DE.toInt(), // фиолетовый
    0xFFFF2D55.toInt(), // розовый
    0xFFFF375F.toInt(), // красный
    0xFFFF9F0A.toInt(), // оранжевый
    0xFF30D158.toInt(), // зелёный
)

/** Палитра Material 3 с учётом выбранных акцента, заливки блоков и цвета текста. */
private fun appColorScheme(dark: Boolean, accent: Int, card: Int, text: Int): ColorScheme {
    var scheme = if (dark) DesignDark else DesignLight
    if (accent != 0) {
        val a = Color(accent)
        scheme = scheme.copy(
            primary = a,
            primaryContainer = lerp(scheme.surface, a, 0.18f),
            onPrimaryContainer = lerp(scheme.onSurface, a, 0.3f),
            outline = lerp(scheme.surface, a, 0.25f),
        )
    }
    if (card != 0) {
        scheme = scheme.copy(
            surface = Color(card),
            surfaceVariant = Color(card),
        )
    }
    if (text != 0) {
        val t = Color(text)
        scheme = scheme.copy(
            onSurface = t,
            onBackground = t,
            onSurfaceVariant = t.copy(alpha = 0.7f),
        )
    }
    return scheme
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { SalaryRoot() }
    }
}

/** Шрифт приложения: Work Sans (лицензия OFL, файлы в res/font). */
private val WorkSansFamily = androidx.compose.ui.text.font.FontFamily(
    androidx.compose.ui.text.font.Font(R.font.worksans_regular, androidx.compose.ui.text.font.FontWeight.Normal),
    androidx.compose.ui.text.font.Font(R.font.worksans_bold, androidx.compose.ui.text.font.FontWeight.Bold),
)

private val SalaryTypography: Typography = Typography().let { t ->
    fun TextStyle.f() = copy(fontFamily = WorkSansFamily)
    Typography(
        displayLarge = t.displayLarge.f(), displayMedium = t.displayMedium.f(), displaySmall = t.displaySmall.f(),
        headlineLarge = t.headlineLarge.f(), headlineMedium = t.headlineMedium.f(), headlineSmall = t.headlineSmall.f(),
        titleLarge = t.titleLarge.f(), titleMedium = t.titleMedium.f(), titleSmall = t.titleSmall.f(),
        bodyLarge = t.bodyLarge.f(), bodyMedium = t.bodyMedium.f(), bodySmall = t.bodySmall.f(),
        labelLarge = t.labelLarge.f(), labelMedium = t.labelMedium.f(), labelSmall = t.labelSmall.f(),
    )
}

/** В Glass используем системный шрифт: на Android он ближе к ритму и читаемости iOS. */
private val GlassTypography: Typography = Typography().let { t ->
    fun TextStyle.ios() = copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Default)
    Typography(
        displayLarge = t.displayLarge.ios(),
        displayMedium = t.displayMedium.ios(),
        displaySmall = t.displaySmall.ios().copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineLarge = t.headlineLarge.ios(),
        headlineMedium = t.headlineMedium.ios(),
        headlineSmall = t.headlineSmall.ios(),
        titleLarge = t.titleLarge.ios().copy(fontSize = 22.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, letterSpacing = (-0.3).sp),
        titleMedium = t.titleMedium.ios().copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
        titleSmall = t.titleSmall.ios().copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
        bodyLarge = t.bodyLarge.ios(),
        bodyMedium = t.bodyMedium.ios(),
        bodySmall = t.bodySmall.ios(),
        labelLarge = t.labelLarge.ios().copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
        labelMedium = t.labelMedium.ios(),
        labelSmall = t.labelSmall.ios(),
    )
}

/** Мягкие расфокусированные цветовые поля под стеклянными поверхностями. */
@Composable
private fun GlassBackdrop(dark: Boolean = false) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        fun glow(color: Color, x: Float, y: Float, radius: Float) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color, color.copy(alpha = color.alpha * 0.45f), Color.Transparent),
                    center = Offset(w * x, h * y),
                    radius = w * radius,
                ),
                radius = w * radius,
                center = Offset(w * x, h * y),
            )
        }
        // Мягкие пастельные световые поля преимущественно у краёв экрана: стекло
        // переливается, но под текстом и цифрами не остаётся мутных цветных разводов.
        if (dark) {
            glow(Color(0x520A84FF), 0.05f, 0.06f, 1.0f)
            glow(Color(0x565E5CE6), 1.0f, 0.24f, 0.92f)
            glow(Color(0x3330B0C7), 0.96f, 0.86f, 0.88f)
            glow(Color(0x2E007AFF), 0.02f, 0.62f, 0.80f)
        } else {
            glow(Color(0x4D5AC8FA), 0.02f, 0.06f, 0.95f)
            glow(Color(0x3D5E5CE6), 1.02f, 0.16f, 0.88f)
            glow(Color(0x36AF52DE), 1.04f, 0.56f, 0.80f)
            glow(Color(0x33FF9F0A), 0.02f, 0.94f, 0.80f)
            glow(Color(0x3D5AC8FA), 0.96f, 0.96f, 0.85f)
        }
    }
}

@Composable
private fun SalaryRoot(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    // Режим 0 теперь Glass, а не системная тема. Светлая и тёмная остаются отдельными.
    val midnight = state.themeMode == 3
    val dark = state.themeMode == 2 || midnight
    val glass = state.themeMode == 0 || midnight
    val lightScheme = appColorScheme(
        dark = false,
        accent = state.accentColor,
        card = state.cardColor,
        text = state.textColor,
    )
    val scheme = if (midnight) DesignMidnight.copy(
        primary = if (state.accentColor != 0) lightScheme.primary else DesignMidnight.primary,
        primaryContainer = if (state.accentColor != 0) lightScheme.primary.copy(alpha = 0.16f) else DesignMidnight.primaryContainer,
    ) else if (glass) DesignGlass.copy(
        primary = if (state.accentColor != 0) lightScheme.primary else DesignGlass.primary,
        primaryContainer = if (state.accentColor != 0) lightScheme.primaryContainer.copy(alpha = 0.14f) else DesignGlass.primaryContainer,
        onPrimaryContainer = if (state.accentColor != 0) lightScheme.primary else DesignGlass.onPrimaryContainer,
        surface = if (state.cardColor != 0) Color(state.cardColor).copy(alpha = 0.76f) else DesignGlass.surface,
        onSurface = if (state.textColor != 0) lightScheme.onSurface else DesignGlass.onSurface,
        onBackground = if (state.textColor != 0) lightScheme.onBackground else DesignGlass.onBackground,
        onSurfaceVariant = if (state.textColor != 0) lightScheme.onSurfaceVariant else DesignGlass.onSurfaceVariant,
    ) else appColorScheme(dark, state.accentColor, state.cardColor, state.textColor)
    // Прозрачные системные панели и правильный цвет иконок часов/навигации под текущую тему.
    val localView = androidx.compose.ui.platform.LocalView.current
    val barsDarkIcons = !dark
    androidx.compose.runtime.SideEffect {
        val activity = localView.context as? android.app.Activity
        if (activity != null) {
            activity.window.statusBarColor = android.graphics.Color.TRANSPARENT
            activity.window.navigationBarColor = android.graphics.Color.TRANSPARENT
            val controller = androidx.core.view.WindowCompat.getInsetsController(activity.window, localView)
            controller.isAppearanceLightStatusBars = barsDarkIcons
            controller.isAppearanceLightNavigationBars = barsDarkIcons
        }
    }
    MaterialTheme(colorScheme = scheme, typography = if (glass) GlassTypography else SalaryTypography) {
        CompositionLocalProvider(
            LocalCardAlpha provides state.cardAlpha / 100f,
            LocalGlassTheme provides glass,
                LocalGlassDark provides midnight,
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent, contentColor = scheme.onSurface) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (midnight) Brush.linearGradient(
                                colors = listOf(Color(0xFF0A1122), Color(0xFF10182E), Color(0xFF0D1B2E)),
                                start = Offset.Zero,
                                end = Offset(600f, 1600f),
                            ) else if (glass) Brush.linearGradient(
                                colors = listOf(Color(0xFFEAF4FF), Color(0xFFF3EEFF), Color(0xFFFFF0F5)),
                                start = Offset.Zero,
                                end = Offset(900f, 1700f),
                            ) else SolidColor(scheme.background),
                        ),
                ) {
                    if (glass) GlassBackdrop(midnight)
                    SalaryScreen(vm = vm)
                }
            }
        }
    }
}

@Composable
fun SalaryScreen(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var screenName by rememberSaveable { mutableStateOf(Screen.MAIN.name) }
    val screen = Screen.valueOf(screenName)

    fun go(target: Screen) {
        screenName = target.name
    }

    // Дата выбранного дня для экрана «День» (строкой, чтобы сохранялась при повороте).
    var dayIso by rememberSaveable { mutableStateOf<String?>(null) }
    // Откуда открыт день: из «По дням» или с главной — от этого зависит «Назад».
    var dayFromMonth by rememberSaveable { mutableStateOf(false) }
    // Выбранная вкладка нижнего меню: 0 — главная, 1 — график, 2 — выплаты.
    var tab by rememberSaveable { mutableStateOf(0) }

    // Без сохранённой ссылки сразу открываем настройки.
    LaunchedEffect(Unit) {
        if (state.link.isBlank()) go(Screen.SETTINGS)
    }

    // Кнопка «Назад» на настройках и премиях возвращает на главную, а не закрывает приложение.
    BackHandler(enabled = screen != Screen.MAIN) { go(Screen.MAIN) }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        bottomBar = {
            BottomNav(
                selected = if (screen == Screen.SETTINGS) 3 else tab,
                onPick = { index ->
                    if (index == 3) {
                        go(Screen.SETTINGS)
                    } else {
                        tab = index
                        go(Screen.MAIN)
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            AnimatedContent(
                targetState = screen,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    val targetDetail = targetState != Screen.MAIN && targetState != Screen.SETTINGS
                    val initDetail = initialState != Screen.MAIN && initialState != Screen.SETTINGS
                    when {
                        targetDetail && !initDetail -> (
                            slideInHorizontally(tween(310, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(240))
                        ) togetherWith (
                            slideOutHorizontally(tween(290, easing = FastOutSlowInEasing)) { -it / 4 } + fadeOut(tween(220))
                        )
                        initDetail && !targetDetail -> (
                            slideInHorizontally(tween(310, easing = FastOutSlowInEasing)) { -it / 3 } + fadeIn(tween(240))
                        ) togetherWith (
                            slideOutHorizontally(tween(290, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(200))
                        )
                        targetDetail && initDetail -> (
                            slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(240))
                        ) togetherWith fadeOut(tween(200))
                        else -> {
                            val dir = if (targetState == Screen.SETTINGS) 1 else -1
                            (fadeIn(tween(220)) + slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 5 * dir }) togetherWith
                                (fadeOut(tween(170)) + slideOutHorizontally(tween(210, easing = FastOutSlowInEasing)) { -it / 5 * dir })
                        }
                    }
                },
                label = "screen-transition",
            ) { targetScreen ->
                Box(modifier = Modifier.fillMaxSize()) {
        when (targetScreen) {
            Screen.MAIN -> MainScreen(
                state = state,
                vm = vm,
                tab = tab,
                onOpenPremiums = { go(Screen.PREMIUMS) },
                onOpenMonth = { go(Screen.MONTH) },
                onOpenSettings = { go(Screen.SETTINGS) },
                onOpenDay = { date ->
                    dayIso = date.toString()
                    dayFromMonth = false
                    go(Screen.DAY)
                },
            )
            Screen.SETTINGS -> SettingsScreen(state = state, vm = vm, onBack = { go(Screen.MAIN) })
            Screen.PREMIUMS -> {
                val selected = state.selected
                if (selected != null) {
                    PremiumScreen(
                        state = state,
                        employee = selected,
                        onBack = { go(Screen.MAIN) },
                        onChangeEmployee = {
                            vm.clearSelection()
                            go(Screen.MAIN)
                        },
                    )
                } else {
                    MainScreen(
                        state = state,
                        vm = vm,
                        tab = tab,
                        onOpenPremiums = {},
                        onOpenMonth = {},
                        onOpenSettings = { go(Screen.SETTINGS) },
                        onOpenDay = {},
                    )
                }
            }
            Screen.DAY -> {
                val date = dayIso?.let { LocalDate.parse(it) }
                if (date != null && state.selected != null) {
                    DayScreen(
                        date = date,
                        amount = state.earnings.find { it.date == date }?.amount,
                        note = state.earnings.find { it.date == date }?.note,
                        premiums = vm.dayPremiums(date),
                        onBack = { go(if (dayFromMonth) Screen.MONTH else Screen.MAIN) },
                    )
                } else {
                    go(Screen.MAIN)
                }
            }
            Screen.MONTH -> {
                val selected = state.selected
                if (selected != null) {
                    MonthScreen(
                        employee = selected,
                        earnings = state.earnings,
                        onBack = { go(Screen.MAIN) },
                        onOpenDay = { date ->
                            dayIso = date.toString()
                            dayFromMonth = true
                            go(Screen.DAY)
                        },
                    )
                } else {
                    go(Screen.MAIN)
                }
            }
        }
            }
        }
        }
    }
}

@Composable
private fun MainScreen(
    state: UiState,
    vm: MainViewModel,
    tab: Int,
    onOpenPremiums: () -> Unit,
    onOpenMonth: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
) {
    // График грузится при выборе сотрудника; при смене ссылки — из saveScheduleLink.
    LaunchedEffect(state.selected?.name) { vm.loadSchedule() }
    // Имя сотрудника, которого сменили кнопкой в шапке: «Назад» вернёт его.
    var previous by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = tab == 0 && state.selected == null && previous != null) {
        val name = previous
        previous = null
        state.employees.firstOrNull { it.name == name }?.let(vm::select)
    }
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .fillMaxSize()
                // Свайп влево — премии выбранного сотрудника, вправо — настройки.
                .horizontalSwipe(
                    onSwipeLeft = { if (state.selected != null) onOpenPremiums() },
                    onSwipeRight = onOpenSettings,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HomeHeader(
                state = state,
                onChangeEmployee = {
                    previous = state.selected?.name
                    vm.clearSelection()
                },
            )
            // Шапка сотрудника остаётся неподвижной; плавно перетекает только тело выбранной вкладки.
            AnimatedContent(
                targetState = tab,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(230)) + slideInHorizontally(tween(290, easing = FastOutSlowInEasing)) { it / 4 * dir }) togetherWith
                        (fadeOut(tween(170)) + slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 4 * dir })
                },
                label = "main-tab-content",
            ) { targetTab ->
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (targetTab != 0) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TabContent(tab = targetTab, state = state, onOpenSettings = onOpenSettings)
                        }
                    } else {
                        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        val selected = state.selected
                        if (selected == null) {
                            EmployeePicker(
                                employees = state.employees,
                                onPick = { employee ->
                                    previous = null
                                    vm.select(employee)
                                },
                            )
                        } else {
                            EmployeeDetails(
                                employee = selected,
                                earnings = state.earnings,
                                dataTime = state.dataTime,
                                offline = state.offline,
                                onOpenPremiums = onOpenPremiums,
                                onOpenMonth = onOpenMonth,
                                schedule = state.schedule,
                                nextSchedule = state.nextSchedule,
                                onBack = vm::clearSelection,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Плавающая панель вкладок: полупрозрачный материал и компактный активный сегмент. */
@Composable
private fun BottomNav(selected: Int, onPick: (Int) -> Unit) {
    val items = listOf(
        "Главная" to IconHome,
        "График" to IconCalendar,
        "Выплаты" to IconCard,
        "Настройки" to Icons.Filled.Settings,
    )
    val glass = LocalGlassTheme.current
    val shape = RoundedCornerShape(32.dp)

    // Положение скользящей «пилюли» индикатора (с плавной пружиной).
    val pillPos by androidx.compose.animation.core.animateFloatAsState(
        targetValue = selected.toFloat(),
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
        ),
        label = "bottom-pill-pos",
    )
    var innerWidth by remember { mutableStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .shadow(
                if (glass) 18.dp else 6.dp,
                shape,
                clip = false,
                ambientColor = if (glass) Color(0x143C465A) else Color.Unspecified,
                spotColor = if (glass) Color(0x1F3C465A) else Color.Unspecified,
            )
            .clip(shape)
            .background(
                if (glass) Brush.verticalGradient(
                    if (LocalGlassDark.current) listOf(Color(0xE61C2438), Color(0xD618202E))
                    else listOf(Color.White.copy(alpha = 0.64f), Color.White.copy(alpha = 0.42f)),
                ) else SolidColor(MaterialTheme.colorScheme.surface),
                shape,
            )
            .then(
                if (glass) Modifier.border(
                    1.dp,
                    Brush.verticalGradient(if (LocalGlassDark.current) listOf(Color(0x38FFFFFF), Color(0x1FFFFFFF)) else listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.3f))),
                    shape,
                ) else Modifier,
            )
            .padding(6.dp)
            .onSizeChanged { size -> innerWidth = size.width },
    ) {
        // Скользящий фон активной вкладки: ровно 1/4 ширины панели, ездит по сетке 25%.
        Box(
            modifier = Modifier
                .fillMaxWidth(0.25f)
                .height(58.dp)
                .graphicsLayer {
                    translationX = pillPos * (innerWidth / 4f)
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = if (glass) 0.16f else 0.14f)),
            )
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { index, (label, icon) ->
                val active = index == selected
                val tint by androidx.compose.animation.animateColorAsState(
                    targetValue = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(250),
                    label = "bottom-tab-tint",
                )
                val iconScale by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (active) 1.08f else 1f,
                    animationSpec = androidx.compose.animation.core.spring(
                        dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                        stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
                    ),
                    label = "bottom-icon-scale",
                )
                val iconLift by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (active) -3f else 0f,
                    animationSpec = tween(250),
                    label = "bottom-icon-lift",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .clickable { onPick(index) },
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        icon,
                        contentDescription = label,
                        tint = tint,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                                translationY = iconLift
                            },
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) androidx.compose.ui.text.font.FontWeight.SemiBold else null,
                        color = tint,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Одно уведомление: напоминание о смене или выходном, либо заработок за вчера. */
private data class Notice(val key: String, val group: String, val title: String, val text: String)

private fun buildNotices(state: UiState): List<Notice> {
    val today = LocalDate.now(ZoneId.systemDefault())
    fun shiftNotice(day: LocalDate, label: String): Notice? {
        val d = state.schedule.find { it.date == day } ?: return null
        val normalizedCode = d.code.uppercase()
            .replace('C', 'С')
            .replace('І', 'I')
        val shiftTitle = when (normalizedCode) {
            "I", "1С" -> "1-я смена"
            "II", "2С" -> "2-я смена"
            "ПС" -> "Полная смена"
            else -> null
        }
        val title = when {
            shiftTitle != null && d.hours > 0 -> "$label · $shiftTitle"
            d.code == "В" -> "$label выходной"
            d.code == "ОТ" -> "$label отпуск"
            d.hours > 0 -> "$label · Смена"
            else -> return null
        }
        val text = when {
            d.hours > 0 -> d.note
            d.code == "В" -> "Отдыхайте"
            d.code == "ОТ" -> "Желаем хорошего отдыха"
            else -> d.note
        }
        return Notice("shift-$day", label.uppercase(), title, text)
    }
    val yesterday = today.minusDays(1)
    val earned = state.earnings.find { it.date == yesterday }?.amount
    return listOfNotNull(
        Notice(
            key = "earn-$yesterday",
            group = "ВЧЕРА",
            title = "Заработок за вчера",
            text = earned?.let { "+" + it.rub() } ?: EARN_NO_DATA,
        ),
        shiftNotice(today, "Сегодня"),
        shiftNotice(today.plusDays(1), "Завтра"),
    )
}

/** Сколько последних уведомлений хранится в истории. */
private const val NOTICE_HISTORY_LIMIT = 31

/** Заглушка заработка, пока данных за вчера нет: не должна затирать уже сохранённую сумму. */
private const val EARN_NO_DATA = "Данных за вчера пока нет"

private fun loadNoticeHistory(prefs: android.content.SharedPreferences): List<Notice> = try {
    val arr = org.json.JSONArray(prefs.getString("history", "[]") ?: "[]")
    (0 until arr.length()).map {
        val o = arr.getJSONObject(it)
        Notice(o.getString("k"), o.getString("g"), o.getString("t"), o.getString("x"))
    }
} catch (e: Exception) {
    emptyList()
}

private fun saveNoticeHistory(prefs: android.content.SharedPreferences, list: List<Notice>) {
    try {
        val arr = org.json.JSONArray()
        list.forEach {
            arr.put(
                org.json.JSONObject()
                    .put("k", it.key).put("g", it.group).put("t", it.title).put("x", it.text),
            )
        }
        prefs.edit().putString("history", arr.toString()).apply()
    } catch (e: Exception) {
        // Без сохранения история просто пересоберётся из текущих данных.
    }
}

/** Добавляет новые уведомления в историю, обновляет совпавшие по ключу и оставляет последние 31. */
private fun mergeNoticeHistory(stored: List<Notice>, fresh: List<Notice>): List<Notice> {
    val result = stored.toMutableList()
    fresh.forEach { n ->
        val i = result.indexOfFirst { it.key == n.key }
        when {
            i < 0 -> result.add(n)
            n.text == EARN_NO_DATA -> Unit
            else -> result[i] = n
        }
    }
    return result.takeLast(NOTICE_HISTORY_LIMIT)
}

private fun relDayLabel(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "Сегодня"
    today.plusDays(1) -> "Завтра"
    today.minusDays(1) -> "Вчера"
    else -> date.format(DateTimeFormatter.ofPattern("dd.MM"))
}

/** Пересчитывает подписи старых уведомлений относительно сегодняшнего дня. */
private fun relabelNotice(n: Notice, today: LocalDate): Notice {
    val date = runCatching { LocalDate.parse(n.key.substringAfter('-')) }.getOrNull() ?: return n
    val label = relDayLabel(date, today)
    return when {
        n.key.startsWith("shift-") ->
            n.copy(group = label.uppercase(), title = label + " " + n.title.substringAfter(' ', n.title))
        n.key.startsWith("earn-") ->
            n.copy(
                group = label.uppercase(),
                title = if (date == today.minusDays(1)) "Заработок за вчера"
                else "Заработок за " + date.format(DateTimeFormatter.ofPattern("dd.MM")),
            )
        else -> n
    }
}

/** Объём шапок: верхний блик и затенённая нижняя кромка поверх градиента. */
private fun headerSheen(): androidx.compose.ui.graphics.Brush =
    androidx.compose.ui.graphics.Brush.verticalGradient(
        colorStops = arrayOf(
            0f to Color.White.copy(alpha = 0.30f),
            0.45f to Color.Transparent,
            1f to Color.Black.copy(alpha = 0.14f),
        ),
    )

/** Общая геометрия шапок: высота 88dp, скругление 24dp, тень, градиент и блик. */
@Composable
private fun Modifier.headerCapsule(height: Dp = 88.dp): Modifier {
    val glass = LocalGlassTheme.current
    val base = lerp(MaterialTheme.colorScheme.primary, Color.White, 0.15f)
    val end = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(28.dp)
    return this
        .fillMaxWidth()
        .padding(top = 4.dp)
        .height(height)
        .shadow(
            elevation = if (glass) 16.dp else 14.dp,
            shape = shape,
            ambientColor = if (glass) Color(0x123C465A) else Color(0x66FF7900),
            spotColor = if (glass) Color(0x1F3C465A) else Color(0x80FF7900),
        )
        .clip(shape)
        .background(
            if (glass) Brush.verticalGradient(
                colors = (if (LocalGlassDark.current) listOf(Color(0xC2263050), Color(0xAD162130)) else listOf(Color(0xA8FFFFFF), Color(0x7AFFFFFF))),
            ) else Brush.horizontalGradient(listOf(base, end)),
            shape,
        )
        .then(
            if (glass) Modifier.border(
                1.dp,
                Brush.verticalGradient(if (LocalGlassDark.current) listOf(Color(0x26FFFFFF), Color(0x12FFFFFF)) else listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.32f))),
                shape,
            ) else Modifier
        )
        .background(
            if (glass) Brush.verticalGradient(listOf(Color(0x24FFFFFF), Color.Transparent))
            else headerSheen(),
            shape,
        )
}

/** Лёгкая тень текста шапок, чтобы надписи выглядели объёмнее. */
private val HeaderTextShadow = androidx.compose.ui.graphics.Shadow(
    color = Color(0x59000000),
    offset = Offset(0f, 2f),
    blurRadius = 6f,
)

/** Содержимое окна уведомлений: капсула с закрытием, пилюля счётчика, лента и кнопка «Прочитать все». */
@Composable
private fun NotificationsContent(
    notices: List<Notice>,
    readKeys: List<String>,
    onReadAll: () -> Unit,
    onClose: () -> Unit,
) {
    val unread = notices.count { it.key !in readKeys }
    val base = lerp(MaterialTheme.colorScheme.primary, Color.White, 0.15f)
    val end = MaterialTheme.colorScheme.primary
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .headerCapsule(height = 56.dp)
                .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Уведомления",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge.copy(shadow = if (LocalGlassTheme.current) null else HeaderTextShadow),
                color = if (LocalGlassTheme.current) MaterialTheme.colorScheme.onSurface else Color.White,
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .shadow(elevation = 6.dp, shape = CircleShape, ambientColor = Color(0x33000000), spotColor = Color(0x4D000000))
                    .background((if (LocalGlassDark.current) Color(0xE6263050) else Color.White), CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "Закрыть",
                    tint = if (LocalGlassTheme.current) MaterialTheme.colorScheme.onSurface else Color(0xFF30343B),
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Text(
            "Непрочитано: $unread",
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            if (notices.isEmpty()) {
                Text(
                    "Пока нет уведомлений.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            notices.asReversed().forEachIndexed { index, notice ->
                val isUnread = notice.key !in readKeys
                Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                    Column(
                        modifier = Modifier
                            .width(16.dp)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Кольцо: оранжевое — новое, серое — прочитанное.
                        Canvas(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .size(16.dp),
                        ) {
                            val stroke = 2.5.dp.toPx()
                            drawCircle(
                                color = if (isUnread) Color(0xFFFF7900) else Color(0xFFC7CBD1),
                                radius = size.minDimension / 2 - stroke / 2,
                                style = Stroke(width = stroke),
                            )
                        }
                        if (index < notices.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .width(2.dp)
                                    .weight(1f)
                                    .background(MaterialTheme.colorScheme.outline),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            notice.group,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                            color = Color(0xFF9CA3AF),
                        )
                        Text(
                            notice.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        )
                        Text(
                            notice.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Button(
            onClick = onReadAll,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Прочитать все")
        }
    }
}

/**
 * Окно уведомлений: растёт из точки кнопки колокольчика и так же сворачивается обратно.
 * Занимает почти весь экран с отступами. Фон затемняется; нажатие на фон закрывает окно.
 */
@Composable
private fun NotificationsOverlay(
    notices: List<Notice>,
    readKeys: List<String>,
    onReadAll: () -> Unit,
    onDismiss: () -> Unit,
    origin: Offset,
) {
    val scope = rememberCoroutineScope()
    var visible by remember { mutableStateOf(false) }
    // Границы самой поверхности окна (с отступами), именно её масштабируем.
    var surfaceBounds by remember { mutableStateOf(Rect.Zero) }
    LaunchedEffect(Unit) { visible = true }
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "notifications",
    )
    fun close() {
        scope.launch {
            visible = false
            delay(300)
            onDismiss()
        }
    }
    val pivot = if (surfaceBounds.width > 0f && surfaceBounds.height > 0f) {
        TransformOrigin(
            (origin.x - surfaceBounds.left) / surfaceBounds.width,
            (origin.y - surfaceBounds.top) / surfaceBounds.height,
        )
    } else {
        TransformOrigin.Center
    }
    Dialog(
        onDismissRequest = { close() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.32f * progress))
                .clickable { close() },
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(all = 16.dp)
                    .onGloballyPositioned { surfaceBounds = it.boundsInWindow() }
                    .graphicsLayer {
                        alpha = progress
                        val scale = 0.3f + 0.7f * progress
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = pivot
                    },
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
            ) {
                NotificationsContent(
                    notices = notices,
                    readKeys = readKeys,
                    onReadAll = onReadAll,
                    onClose = { close() },
                )
            }
        }
    }
}

/** Шапка главной: оранжевый логотип-пилюля, пометка офлайн и кнопка настроек. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeHeader(state: UiState, onChangeEmployee: () -> Unit) {
    var showNotifications by rememberSaveable { mutableStateOf(false) }
    var bellOrigin by remember { mutableStateOf(Offset.Zero) }
    val context = LocalContext.current
    val notifPrefs = remember { context.getSharedPreferences("notifications", android.content.Context.MODE_PRIVATE) }
    // Прочитанные уведомления сохраняются на устройстве и переживают перезапуск.
    var readKeys by remember {
        mutableStateOf(
            try {
                notifPrefs.getStringSet("read", emptySet()).orEmpty().toList()
            } catch (e: Exception) {
                emptyList()
            },
        )
    }
    val freshNotices = remember(state.schedule, state.earnings) { buildNotices(state) }
    // История: последние 31 уведомление хранятся на устройстве и переживают перезапуск.
    val notices = remember(freshNotices) {
        val merged = mergeNoticeHistory(loadNoticeHistory(notifPrefs), freshNotices)
        saveNoticeHistory(notifPrefs, merged)
        val today = LocalDate.now(ZoneId.systemDefault())
        merged.map { relabelNotice(it, today) }
    }
    val unreadCount = notices.count { it.key !in readKeys }
    // Колокольчик покачивается каждые 1.5 с, пока есть непрочитанные уведомления.
    val bellSwing = remember { Animatable(0f) }
    val hasUnread = unreadCount > 0
    LaunchedEffect(hasUnread) {
        if (!hasUnread) {
            bellSwing.snapTo(0f)
            return@LaunchedEffect
        }
        while (true) {
            bellSwing.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 600
                    0f at 0
                    -18f at 80
                    15f at 180
                    -12f at 280
                    8f at 380
                    -4f at 480
                    0f at 600
                },
            )
            delay(900)
        }
    }
    if (showNotifications) {
        NotificationsOverlay(
            notices = notices,
            readKeys = readKeys,
            onReadAll = {
                readKeys = notices.map { it.key }
                // Помечаем прочитанными все уведомления из истории (до 31).
                try {
                    notifPrefs.edit().putStringSet("read", readKeys.toSet()).apply()
                } catch (e: Exception) {
                    // Без сохранения уведомления просто снова станут непрочитанными.
                }
            },
            onDismiss = { showNotifications = false },
            origin = bellOrigin,
        )
    }
    // Блик ходит по капсуле, пока идёт обновление данных; когда данные загружены, остаётся статичный градиент.
    val sweep = remember { Animatable(1f) }
    LaunchedEffect(state.loading) {
        // Смена состояния перезапускает эффект и обрывает текущий проход: при окончании загрузки блик сразу гаснет.
        if (!state.loading) {
            sweep.snapTo(1f)
            return@LaunchedEffect
        }
        while (state.loading) {
            sweep.snapTo(0f)
            sweep.animateTo(1f, tween(1400, easing = LinearEasing))
        }
    }
    val glass = LocalGlassTheme.current
    val glassDark = LocalGlassDark.current
    val base = lerp(MaterialTheme.colorScheme.primary, Color.White, 0.15f)
    val end = MaterialTheme.colorScheme.primary
    val headerShape = RoundedCornerShape(28.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .height(if (glass) 80.dp else 88.dp)
            .shadow(
                elevation = if (glass) 16.dp else 14.dp,
                shape = headerShape,
                ambientColor = if (glass) Color(0x123C465A) else Color(0x66FF7900),
                spotColor = if (glass) Color(0x1F3C465A) else Color(0x80FF7900),
            )
            .clip(headerShape)
            .drawBehind {
                val radius = CornerRadius(28.dp.toPx())
                if (glass) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = (if (glassDark) listOf(Color(0xC2263050), Color(0xAD162130)) else listOf(Color(0xA8FFFFFF), Color(0x7AFFFFFF))),
                        ),
                        cornerRadius = radius,
                    )
                    drawLine(
                        color = if (glassDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.92f),
                        start = Offset(24.dp.toPx(), 0.8.dp.toPx()),
                        end = Offset(size.width - 24.dp.toPx(), 0.8.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                    )
                } else {
                    drawRoundRect(brush = Brush.horizontalGradient(listOf(base, end)), cornerRadius = radius)
                    drawRoundRect(brush = headerSheen(), cornerRadius = radius)
                }
                val p = sweep.value
                if (p < 1f) {
                    val centerX = size.width * (-0.4f + 1.8f * p)
                    val half = size.width * 0.35f
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = if (glass) 0.78f else 0.5f), Color.Transparent),
                            startX = centerX - half,
                            endX = centerX + half,
                        ),
                        cornerRadius = radius,
                    )
                }
            }
            .then(if (glass) Modifier.border(
                1.dp,
                Brush.verticalGradient(if (LocalGlassDark.current) listOf(Color(0x26FFFFFF), Color(0x12FFFFFF)) else listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.32f))),
                headerShape,
            ) else Modifier)
            .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val selected = state.selected
        if (selected != null) {
            // Выбранный сотрудник в шапке: имя, отчество, магазин и роль.
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    // Три строки: фамилия с именем, отчество, затем магазин и роль.
                    val nameParts = selected.name.trim().split(" ").filter { it.isNotBlank() }
                    val firstLine = nameParts.take(2).joinToString(" ")
                    val patronymic = nameParts.drop(2).joinToString(" ")
                    Text(
                        firstLine,
                        style = MaterialTheme.typography.titleSmall.copy(shadow = if (glass) null else HeaderTextShadow),
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = if (glass) MaterialTheme.colorScheme.onSurface else Color.White,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    if (patronymic.isNotEmpty()) {
                        Text(
                            patronymic,
                            style = MaterialTheme.typography.titleSmall.copy(shadow = if (glass) null else HeaderTextShadow),
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            color = if (glass) MaterialTheme.colorScheme.onSurface else Color.White,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        "${selected.store} · ${selected.role}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (glass) MaterialTheme.colorScheme.onSurfaceVariant else Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "DNS",
                    style = MaterialTheme.typography.titleLarge.copy(shadow = if (glass) null else HeaderTextShadow),
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Black,
                    color = if (glass) MaterialTheme.colorScheme.onSurface else Color.White,
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .size(1.dp, 16.dp)
                        .background(if (glass) MaterialTheme.colorScheme.outlineVariant else Color.White.copy(alpha = 0.6f)),
                )
                Text("Зарплата", style = MaterialTheme.typography.titleLarge.copy(shadow = if (glass) null else HeaderTextShadow), color = if (glass) MaterialTheme.colorScheme.onSurface else Color.White)
            }
            Box(modifier = Modifier.weight(1f))
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .shadow(
                    elevation = if (glass) 4.dp else 6.dp,
                    shape = CircleShape,
                    ambientColor = if (glass) Color(0x143C465A) else Color(0x44FF7900),
                    spotColor = if (glass) Color(0x183C465A) else Color(0x33FF7900),
                )
                .background(if (glass) (if (LocalGlassDark.current) Color(0xE6263050) else Color.White.copy(alpha = 0.62f)) else Color.White, CircleShape)
                .then(if (glass) Modifier.border(1.dp, (if (LocalGlassDark.current) Color(0x38FFFFFF) else Color.White), CircleShape) else Modifier)
                .onGloballyPositioned { bellOrigin = it.boundsInWindow().center }
                .clickable { showNotifications = true },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                IconBell,
                contentDescription = "Уведомления",
                tint = if (LocalGlassDark.current) MaterialTheme.colorScheme.onSurface else Color(0xFF30343B),
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer {
                        rotationZ = bellSwing.value
                        transformOrigin = TransformOrigin(0.5f, 0.1f)
                    },
            )
            if (unreadCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 10.dp)
                        .size(8.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                )
            }
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .shadow(
                    elevation = if (glass) 4.dp else 6.dp,
                    shape = CircleShape,
                    ambientColor = if (glass) Color(0x143C465A) else Color(0x33000000),
                    spotColor = if (glass) Color(0x183C465A) else Color(0x4D000000),
                )
                .background(if (glass) (if (LocalGlassDark.current) Color(0xE6263050) else Color.White.copy(alpha = 0.62f)) else Color.White, CircleShape)
                .then(if (glass) Modifier.border(1.dp, (if (LocalGlassDark.current) Color(0x38FFFFFF) else Color.White.copy(alpha = 0.85f)), CircleShape) else Modifier)
                .clickable { onChangeEmployee() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                IconPersonAdd,
                contentDescription = "Сменить сотрудника",
                tint = if (LocalGlassDark.current) MaterialTheme.colorScheme.onSurface else Color(0xFF30343B),
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
/** Капсула-шапка страницы в стиле «С начала месяца»: белая кнопка «Назад» слева, заголовок справа. */
@Composable
private fun PageHeader(title: String, onBack: () -> Unit, subtitle: String? = null) {
    // Капсула как у шапки «С начала месяца»: белая кнопка «Назад» слева, заголовок справа.
    Row(
        modifier = Modifier
            .headerCapsule()
            .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .shadow(elevation = 6.dp, shape = CircleShape, ambientColor = Color(0x33000000), spotColor = Color(0x4D000000))
                .background(
                    if (LocalGlassDark.current) Color(0xC2263050) else if (LocalGlassTheme.current) Color(0xF7FFFFFF) else Color.White,
                    CircleShape,
                )
                .then(if (LocalGlassTheme.current) Modifier.border(1.dp, (if (LocalGlassDark.current) Color(0x38FFFFFF) else Color.White), CircleShape) else Modifier)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_set_back),
                contentDescription = "Назад",
                tint = if (LocalGlassDark.current) MaterialTheme.colorScheme.onSurface else Color(0xFF30343B),
                modifier = Modifier.size(22.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = if (title.length > 22) 19.sp else MaterialTheme.typography.titleLarge.fontSize,
                    shadow = if (LocalGlassTheme.current) null else HeaderTextShadow,
                ),
                color = if (LocalGlassTheme.current) MaterialTheme.colorScheme.onSurface else Color.White,
                maxLines = 1,
                softWrap = false,
                overflow = androidx.compose.ui.text.style.TextOverflow.Clip,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        shadow = if (LocalGlassTheme.current) null else HeaderTextShadow,
                    ),
                    color = if (LocalGlassTheme.current) MaterialTheme.colorScheme.onSurfaceVariant else Color.White.copy(alpha = 0.92f),
                    maxLines = 3,
                )
            }
        }
    }
}

@Composable
private fun SettingsScreen(state: UiState, vm: MainViewModel, onBack: () -> Unit) {
    var page by rememberSaveable { mutableStateOf("") }
    var draftLink by rememberSaveable { mutableStateOf(state.link) }
    var draftSchedule by rememberSaveable { mutableStateOf(state.scheduleLink) }
    var shift1Start by rememberSaveable { mutableStateOf(state.shift1Start) }
    var shift1End by rememberSaveable { mutableStateOf(state.shift1End) }
    var shift2Start by rememberSaveable { mutableStateOf(state.shift2Start) }
    var shift2End by rememberSaveable { mutableStateOf(state.shift2End) }
    var shiftPsStart by rememberSaveable { mutableStateOf(state.shiftPsStart) }
    var shiftPsEnd by rememberSaveable { mutableStateOf(state.shiftPsEnd) }
    val context = LocalContext.current

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        vm.setNotifyNewData(granted)
    }

    // Из раздела — назад к списку настроек, из списка — на главную.
    val openMenu: () -> Unit = { page = "" }
    BackHandler(enabled = page.isNotEmpty(), onBack = openMenu)
    val currentPage = SETTINGS_PAGES.firstOrNull { it.key == page }
    val back: () -> Unit = if (currentPage == null) onBack else openMenu

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                // Свайп вправо — назад.
                .horizontalSwipe(onSwipeLeft = {}, onSwipeRight = back),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PageHeader(
                title = currentPage?.title ?: "Настройки",
                onBack = back,
                subtitle = if (currentPage == null) "Персонализация, управление данными и инструменты для комфортной работы с приложением." else null,
            )
            when (page) {
                "sources" -> {
                    SourceGroup(
                        title = "Таблица",
                        hint = "Откуда брать зарплату",
                        label = "Ссылка на Google-таблицу",
                        link = draftLink,
                        onLinkChange = { draftLink = it },
                        loading = state.loading,
                        error = state.error,
                        statusText = when {
                            state.loading -> "Обновление данных…"
                            state.dataTime == null -> "Данные ещё не загружены"
                            state.offline -> "Офлайн · последние данные ${state.dataTime.formatTime()}"
                            else -> "Обновлено ${state.dataTime.formatTime()}"
                        },
                        statusIcon = if (state.dataTime != null && !state.offline && !state.loading) R.drawable.ic_check_circle else null,
                        onSave = { vm.saveLinkAndRefresh(draftLink) },
                    )

                    SourceGroup(
                        title = "График",
                        hint = "Откуда брать смены и часы по дням",
                        label = "Ссылка на Google-таблицу графика",
                        link = draftSchedule,
                        onLinkChange = { draftSchedule = it },
                        loading = state.scheduleLoading,
                        error = state.scheduleError,
                        statusText = if (state.schedule.isEmpty()) "График пока не загружен"
                        else "Загружено дней: ${state.schedule.size}" +
                            (state.scheduleTime?.let { " · Обновлено ${it.formatTime()}" } ?: ""),
                        statusIcon = if (state.schedule.isEmpty()) null else R.drawable.ic_calendar_small,
                        onSave = { vm.saveScheduleLink(draftSchedule) },
                    )
                }
                "appearance" -> {
                    SettingsGroup(title = "Оформление", hint = "Glass в стиле iOS, Midnight (тёмное стекло), светлая и тёмная", icon = R.drawable.ic_set_appearance) {
                        Text("Тема", style = MaterialTheme.typography.labelLarge)
                        SegmentedRow(
                            options = listOf("Glass", "Светлая", "Тёмная", "Ночная"),
                            selected = state.themeMode,
                            onPick = vm::setThemeMode,
                        )
                        ColorRow(
                            title = "Акцент",
                            hint = "Кнопки, полоса прогресса, аватар",
                            colors = if (LocalGlassTheme.current) GLASS_ACCENT_CHOICES else ACCENT_CHOICES,
                            selected = state.accentColor,
                            onPick = vm::setAccentColor,
                        )
                        TextButton(onClick = vm::resetAppearance) {
                            Text("Сбросить оформление")
                        }
                    }

                }
                "sync" -> {
                    SettingsGroup(title = "Обновление", hint = "Загрузка данных таблицы", icon = R.drawable.ic_set_sync) {
                        SwitchRow(
                            label = "Показывать сохранённые данные без сети",
                            checked = state.offlineMode,
                            onChange = vm::setOfflineMode,
                        )
                        SwitchRow(
                            label = "Обновлять в фоне",
                            checked = state.autoUpdate,
                            onChange = vm::setAutoUpdate,
                        )
                        if (state.autoUpdate) {
                            Text("Как часто обновлять, часов", style = MaterialTheme.typography.labelLarge)
                            SegmentedRow(
                                options = INTERVALS.map { "$it" },
                                selected = INTERVALS.indexOf(state.intervalHours),
                                onPick = { index -> vm.setInterval(INTERVALS[index]) },
                            )
                            Text(
                                "Система может немного сдвигать обновления, чтобы экономить батарею.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                }
                "notifications" -> {
                    SettingsGroup(title = "Уведомления", icon = R.drawable.ic_set_bell) {
                        SwitchRow(
                            label = "Сообщать о новых данных",
                            checked = state.notifyNewData,
                            onChange = { enabled ->
                                val needsPermission = enabled &&
                                    Build.VERSION.SDK_INT >= 33 &&
                                    ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED
                                if (needsPermission) {
                                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    vm.setNotifyNewData(enabled)
                                }
                            },
                        )
                    }
                }
                "tools" -> {
                    var showShiftHelp by remember { mutableStateOf(false) }
                    val shiftsChanged = shift1Start != state.shift1Start || shift1End != state.shift1End ||
                        shift2Start != state.shift2Start || shift2End != state.shift2End ||
                        shiftPsStart != state.shiftPsStart || shiftPsEnd != state.shiftPsEnd
                    SettingsGroup(title = "Дополнительные инструменты", hint = "Настройка рабочего времени смен",
                        icon = R.drawable.ic_set_tools, cardPadding = 10.dp, cardSpacing = 7.dp) {
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), shape = RoundedCornerShape(11.dp)) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(IconInfo, contentDescription = "Информация", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(21.dp))
                                Text("Время смен используется для расчёта часов в графике и статистике выплат.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        ShiftTimeSettingRow("I", if (isDarkPalette()) Color(0xFF3A2A1C) else Color(0xFFFFF5E9), "1-я смена", shift1Start, shift1End, { shift1Start = it }, { shift1End = it })
                        ShiftTimeSettingRow("II", if (isDarkPalette()) Color(0xFF2D2A3A) else Color(0xFFF7F4FD), "2-я смена", shift2Start, shift2End, { shift2Start = it }, { shift2End = it })
                        ShiftTimeSettingRow("ПС", if (isDarkPalette()) Color(0xFF22303F) else Color(0xFFF2F7FD), "Полная смена", shiftPsStart, shiftPsEnd, { shiftPsStart = it }, { shiftPsEnd = it })
                        Button(onClick = { vm.setShiftTimes(shift1Start, shift1End, shift2Start, shift2End, shiftPsStart, shiftPsEnd) },
                            enabled = true, modifier = Modifier.fillMaxWidth().height(42.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 5.dp), shape = RoundedCornerShape(13.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                Icon(IconCheck, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                Text("Сохранить время смен", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        Surface(color = if (shiftsChanged) (if (isDarkPalette()) Color(0xFF3A2A1C) else Color(0xFFFFF4E5)) else (if (isDarkPalette()) Color(0xFF1E3524) else Color(0xFFE6F4E7)), shape = RoundedCornerShape(11.dp)) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(Modifier.size(30.dp).background(if (shiftsChanged) Color(0xFFFFE6C7) else Color(0xFF16852A), CircleShape), contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (shiftsChanged) IconInfo else IconCheck,
                                        contentDescription = if (shiftsChanged) "Есть несохранённые изменения" else "Сохранено",
                                        tint = if (shiftsChanged) Color(0xFFB96800) else Color.White,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(if (shiftsChanged) "Есть несохранённые изменения" else "Настройки сохранены", style = MaterialTheme.typography.labelMedium, color = if (shiftsChanged) Color(0xFF9A5A13) else Color(0xFF16852A))
                                    Text(if (shiftsChanged) "Сохраните, чтобы применить изменения." else if (state.shiftTimesUpdatedAt > 0L)
                                        "Обновлено " + java.text.SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale("ru")).format(java.util.Date(state.shiftTimesUpdatedAt))
                                        else "Сохранено на этом телефоне", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                shift1Start = "10:00"; shift1End = "19:00"; shift2Start = "12:00"; shift2End = "20:00"; shiftPsStart = "09:00"; shiftPsEnd = "20:00"
                            }, modifier = Modifier.weight(1f).height(36.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 2.dp), shape = RoundedCornerShape(11.dp)) {
                                Icon(IconReset, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text("Вернуть стандартные", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                            OutlinedButton(onClick = { showShiftHelp = true }, modifier = Modifier.weight(1f).height(36.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 2.dp), shape = RoundedCornerShape(11.dp)) {
                                Icon(IconHelp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text("Справка", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                        Text("Пример: 1-я смена · 10:00–19:00 = 9 часов.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (showShiftHelp) AlertDialog(onDismissRequest = { showShiftHelp = false },
                        title = { Text("Настройка времени смен") },
                        text = { Text("Укажите начало и окончание каждой смены. Продолжительность рассчитывается автоматически и используется в разделе «График» и статистике выплат. Изменения применяются после нажатия «Сохранить время смен».") },
                        confirmButton = { TextButton(onClick = { showShiftHelp = false }) { Text("Понятно") } })
                }
                "about" -> SettingsGroup(
                    title = "О приложении",
                    hint = "DNS Зарплата",
                    icon = R.drawable.ic_set_about,
                ) {
                    Text(
                        "Зарплата, график и премии сотрудника из Google-таблиц.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    AppUpdateScreen()
                }
                else -> SettingsMenu(onOpen = { page = it })
            }
            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun ShiftTimeSettingRow(badge: String, tint: Color, title: String, start: String, end: String, onStart: (String) -> Unit, onEnd: (String) -> Unit) {
    val duration = runCatching {
        val from = LocalTime.parse(start); val to = LocalTime.parse(end)
        var minutes = Duration.between(from, to).toMinutes()
        if (minutes <= 0) minutes += 24 * 60
        val hours = minutes / 60; val rest = minutes % 60
        if (rest == 0L) "$hours ч" else "$hours ч $rest мин"
    }.getOrDefault("Проверьте время")
    Surface(color = tint, shape = RoundedCornerShape(13.dp)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.size(27.dp).background(Color.White.copy(alpha = 0.9f), RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
                    Text(badge, style = MaterialTheme.typography.labelSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                Icon(IconClock, contentDescription = "Продолжительность", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(17.dp))
                Text(duration, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ShiftTimePickerField(start, onStart, Modifier.weight(1f))
                Text("–", color = MaterialTheme.colorScheme.onSurfaceVariant)
                ShiftTimePickerField(end, onEnd, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ShiftTimePickerField(value: String, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val initial = runCatching { LocalTime.parse(value) }.getOrDefault(LocalTime.of(9, 0))
    Surface(modifier = modifier.height(36.dp).clickable {
        TimePickerDialog(android.view.ContextThemeWrapper(context, R.style.ThemeOverlay_Salary_TimePicker), { _, hour, minute -> onPick(String.format(Locale.ROOT, "%02d:%02d", hour, minute)) }, initial.hour, initial.minute, true).show()
    }, color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(10.dp), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(IconClock, contentDescription = "Выбрать время", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
            Text(value, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.width(6.dp))
            Icon(IconChevronDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
        }
    }
}

/** Разделы настроек: ключ, заголовок, пояснение и иконка. */
private data class SettingsPageItem(val key: String, val title: String, val hint: String, val icon: Int)

private val SETTINGS_PAGES = listOf(
    SettingsPageItem("sources", "Источники данных", "Таблицы зарплаты и графика", R.drawable.ic_set_database),
    SettingsPageItem("appearance", "Оформление", "Тема и акцентный цвет", R.drawable.ic_set_appearance),
    SettingsPageItem("sync", "Обновление и синхронизация", "Загрузка данных таблицы", R.drawable.ic_set_sync),
    SettingsPageItem("notifications", "Уведомления", "Сообщать о новых данных", R.drawable.ic_set_bell),
    SettingsPageItem("tools", "Дополнительные инструменты", "Настройка часов смен", R.drawable.ic_set_grid),
    SettingsPageItem("about", "О приложении", "Версия и сведения", R.drawable.ic_set_about),
)

/** Список разделов настроек: каждая строка открывает свой экран. */
@Composable
private fun SettingsMenu(onOpen: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SETTINGS_PAGES.forEach { item ->
            val cardShape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(3.dp, cardShape, clip = false)
                    .background(
                        if (LocalGlassTheme.current) Brush.verticalGradient(if (LocalGlassDark.current) listOf(Color(0xC2263050), Color(0xB0162130)) else listOf(Color(0xB8FFFFFF), Color(0x9EFFFFFF)))
                        else SolidColor(MaterialTheme.colorScheme.surface.copy(alpha = LocalCardAlpha.current)),
                        cardShape,
                    )
                    .then(if (LocalGlassTheme.current) Modifier.border(1.dp, (if (LocalGlassDark.current) Color(0x26FFFFFF) else Color.White), cardShape) else Modifier)
                    .clip(cardShape)
                    .clickable { onOpen(item.key) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                    // Плашка с иконкой: крупнее и с мягким скруглением, как в макете.
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                RoundedCornerShape(10.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(item.icon),
                            contentDescription = null,
                            tint = if (LocalGlassDark.current) MaterialTheme.colorScheme.primary else Color.Unspecified,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        item.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_set_chevron),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
            }
        }
    }
}

/** Квадратная плашка с иконкой раздела. */
@Composable
private fun SettingsIconTile(icon: Int) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** Группа настроек: заголовок, пояснение и карточка с содержимым. */
@Composable
private fun SettingsGroup(
    title: String,
    hint: String? = null,
    icon: Int? = null,
    cardPadding: Dp = 16.dp,
    cardSpacing: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            icon?.let {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            RoundedCornerShape(12.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(it),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column {
                Text(
                    title.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                hint?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        DesignCard(verticalSpacing = cardSpacing, padding = cardPadding, content = content)
    }
}

/** Сегментированный переключатель с белой активной «шайбой», как в iOS. */
@Composable
private fun SegmentedRow(options: List<String>, selected: Int, onPick: (Int) -> Unit) {
    val glass = LocalGlassTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (LocalGlassDark.current) Color(0x1FFFFFFF) else if (glass) Color(0x14787880) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .then(if (!glass) Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)) else Modifier)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.forEachIndexed { index, label ->
            val active = index == selected
            val segmentShape = RoundedCornerShape(11.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .then(
                        if (glass && active) Modifier.shadow(
                            2.dp,
                            segmentShape,
                            ambientColor = Color(0x143C465A),
                            spotColor = Color(0x1A3C465A),
                        ) else Modifier
                    )
                    .clip(segmentShape)
                    .background(
                        when {
                            active && LocalGlassDark.current -> Color(0xFF3A4866)
                            active && glass -> Color.White.copy(alpha = 0.94f)
                            active -> MaterialTheme.colorScheme.surface
                            else -> Color.Transparent
                        },
                    )
                    .clickable { onPick(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (active) androidx.compose.ui.text.font.FontWeight.SemiBold else null,
                    color = if (active) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Строка цветов с горизонтальной прокруткой. Первый цвет в [colors] — по умолчанию и хранится как 0.
 */
@Composable
private fun ColorRow(title: String, hint: String, colors: List<Int>, selected: Int, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        Text(
            hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            colors.forEachIndexed { index, argb ->
                val stored = if (index == 0) 0 else argb
                val isSelected = selected == stored || (selected == 0 && index == 0)
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(argb))
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(11.dp),
                        )
                        .clickable { onPick(stored) },
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PremiumScreen(
    state: UiState,
    employee: Employee,
    onBack: () -> Unit,
    onChangeEmployee: () -> Unit,
) {
    val fixed = employee.premiums.firstOrNull { it.name.startsWith("Фикс") }?.amount
    val common = employee.premiums.firstOrNull { it.name == "Премия Общая" }?.amount
    val categories = employee.premiums
        .filter { !it.name.startsWith("Фикс") && it.name != "Премия Общая" }
        .sortedByDescending { it.amount }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                // Свайп вправо — назад на главную.
                .horizontalSwipe(onSwipeLeft = {}, onSwipeRight = onBack),
            // Этап 3/3: единый ритм отступов по всему экрану, как в эталоне.
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            HomeHeader(state = state, onChangeEmployee = onChangeEmployee)
            // Этап 1/3: отдельный выразительный блок идентификации сотрудника
            // под оранжевой шапкой, как в утверждённом эталоне.
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    employee.name,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                    ),
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    "${employee.store} · ${employee.role}",
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Этап 2/3: карточки премий приводим к эталону главной:
            // крупные читаемые подписи, ровная колонка сумм и спокойные интервалы.
            if (common != null || fixed != null) {
                DesignCard(
                    padding = 18.dp,
                    verticalSpacing = 10.dp,
                ) {
                    common?.let { PremiumInfoRow("Общая премия", it.rub()) }
                    fixed?.let { PremiumInfoRow("Фикс за уровень", it.rub()) }
                }
            }

            Text(
                "По категориям",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 21.sp,
                    lineHeight = 26.sp,
                ),
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (categories.isEmpty()) {
                Text("Премий по категориям пока нет.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                DesignCard(
                    padding = 18.dp,
                    verticalSpacing = 11.dp,
                ) {
                    categories.forEach { PremiumInfoRow(it.name, it.amount.rub()) }
                }
            }
        }
    }
}

@Composable
private fun PremiumInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 16.sp,
                lineHeight = 21.sp,
            ),
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 16.sp,
                lineHeight = 21.sp,
            ),
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            maxLines = 1,
        )
    }
}

@Composable
private fun ColumnScope.EmployeePicker(employees: List<Employee>, onPick: (Employee) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }

    if (employees.isEmpty()) {
        Text(
            "Сотрудники появятся после загрузки таблицы. Ссылку можно указать в настройках.",
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }

    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        label = { Text("Поиск сотрудника") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )

    val filtered = employees.filter { it.name.contains(query.trim(), ignoreCase = true) }
    LazyColumn(modifier = Modifier.weight(1f)) {
        items(filtered, key = { it.name }) { employee ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(employee) }
                    .padding(vertical = 10.dp),
            ) {
                Text(employee.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    "${employee.store} · ${employee.role}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            HorizontalDivider()
        }
    }
}

/** Экран «С начала месяца»: список «По дням», вынесен с главной. */
@Composable
private fun MonthScreen(
    employee: Employee,
    earnings: List<DayEarning>,
    onBack: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
) {
    // Сравнение дней: среднее и отклонение каждого дня от него.
    val worked = earnings.filter { it.amount != null }
    val average = worked.mapNotNull { it.amount }.average().takeIf { worked.isNotEmpty() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            // Свайп вправо — назад на главную.
            .horizontalSwipe(onSwipeLeft = {}, onSwipeRight = onBack),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Капсула как у шапки главной: тот же градиент, круглая белая кнопка справа от текста.
        Row(
            modifier = Modifier
                .headerCapsule()
                .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .shadow(elevation = 6.dp, shape = CircleShape, ambientColor = Color(0x33000000), spotColor = Color(0x4D000000))
                    .background((if (LocalGlassDark.current) Color(0xE6263050) else Color.White), CircleShape)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.ArrowBack,
                    contentDescription = "Назад",
                    tint = if (LocalGlassDark.current) MaterialTheme.colorScheme.onSurface else Color(0xFF30343B),
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                "С начала месяца · ${employee.name}",
                style = MaterialTheme.typography.titleLarge.copy(shadow = if (LocalGlassTheme.current) null else HeaderTextShadow),
                color = if (LocalGlassTheme.current) MaterialTheme.colorScheme.onSurface else Color.White,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            IconChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            "По дням",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        )
                    }
                }
            }

            if (earnings.isEmpty()) {
                item {
                    Text(
                        "Заработок по дням появится, когда приложение откроется во второй раз.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            itemsIndexed(earnings, key = { _, d -> d.date.toString() }) { index, day ->
                val amount = day.amount
                val active = index == 0
                val accent = if (LocalGlassDark.current) Color(0xFF64D2FF) else Color(0xFFF47700)
                val cardShape = RoundedCornerShape(24.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .clickable { onOpenDay(day.date) },
                ) {
                    TimelineRail(
                        active = active,
                        first = index == 0,
                        last = index == earnings.lastIndex,
                        modifier = Modifier.width(36.dp).fillMaxHeight(),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .shadow(3.dp, cardShape, clip = false)
                            .clip(cardShape)
                            .background(Color.White),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        IconCalendar,
                                        contentDescription = null,
                                        tint = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp),
                                    )
                                    Text(
                                        day.date.format(DATE_FMT),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(MaterialTheme.colorScheme.primary)
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        amount?.let { if (it > 0) "+" + it.rub() else it.rub() } ?: "—",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
                            }
                            day.note?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Вертикальная линия таймлайна с маркерами (по ассету timeline-rail). */
@Composable
private fun TimelineRail(active: Boolean, first: Boolean, last: Boolean, modifier: Modifier) {
    val line = if (LocalGlassDark.current) Color(0xFF2C3854) else Color(0xFFC7CBD1)
    val accent = if (LocalGlassDark.current) Color(0xFF64D2FF) else Color(0xFFF47700)
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val lineW = 2.5.dp.toPx()
        if (!first) drawLine(line, Offset(cx, 0f), Offset(cx, cy), lineW, StrokeCap.Round)
        if (!last) drawLine(line, Offset(cx, cy), Offset(cx, size.height), lineW, StrokeCap.Round)
        if (active) {
            drawCircle(Color.White, 10.dp.toPx(), Offset(cx, cy))
            drawCircle(accent, 8.dp.toPx(), Offset(cx, cy), style = Stroke(4.dp.toPx()))
        } else {
            drawCircle(Color.White, 9.dp.toPx(), Offset(cx, cy))
            drawCircle(line, 8.dp.toPx(), Offset(cx, cy), style = Stroke(3.dp.toPx()))
        }
    }
}

/** Блок «График»: статистика месяца и неделя «Мой график». Данные — из таблицы графика. */
@Composable
private fun ScheduleBlock(schedule: List<ScheduleDay>, nextSchedule: List<ScheduleDay>) {
    val today = LocalDate.now(ZoneId.systemDefault())
    // 0 — текущий месяц, 1 — следующий (доступен, только если в таблице есть его график).
    var page by rememberSaveable { mutableStateOf(0) }
    val shownPage = if (nextSchedule.isEmpty()) 0 else page
    val monthTitle = ScheduleParser.sheetName(YearMonth.from(today).plusMonths(shownPage.toLong()))
        .replaceFirstChar { it.uppercase() }
    val weekNames = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    val shape = RoundedCornerShape(24.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                if (LocalGlassTheme.current) 14.dp else 10.dp,
                shape,
                clip = false,
                ambientColor = if (LocalGlassTheme.current) Color(0x123C465A) else Color(0x33FF7900),
                spotColor = if (LocalGlassTheme.current) Color(0x1A3C465A) else Color(0x55FF7900),
            )
            .clip(shape)
            .background(
                if (LocalGlassTheme.current) Brush.verticalGradient(if (LocalGlassDark.current) listOf(Color(0xC2263050), Color(0xB0162130), Color(0xC2263050)) else listOf(Color(0xB8FFFFFF), Color(0x99EFF4FB), Color(0xA8FFFFFF)))
                else SolidColor(MaterialTheme.colorScheme.surface.copy(alpha = LocalCardAlpha.current))
            )
            .then(if (LocalGlassTheme.current) Modifier.border(1.dp, Brush.verticalGradient(if (LocalGlassDark.current) listOf(Color(0x40FFFFFF), Color(0x1FFFFFFF)) else listOf(Color.White, Color(0x80AFC0D5))), shape) else Modifier)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                IconCalendar,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("График", style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(enabled = nextSchedule.isNotEmpty()) { page = 1 - shownPage }
                    .background(if (isDarkPalette()) MaterialTheme.colorScheme.surfaceVariant else Color.White)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(monthTitle, style = MaterialTheme.typography.labelLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                Icon(
                    IconChevron,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        if (schedule.isEmpty()) {
            Text(
                "График пока не загружен. Добавьте ссылку на таблицу в настройках.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }

        // Содержимое под заголовком перелистывается свайпом между текущим и следующим месяцем.
        AnimatedContent(
            targetState = shownPage,
            modifier = Modifier.horizontalSwipe(
                onSwipeLeft = { if (nextSchedule.isNotEmpty()) page = 1 },
                onSwipeRight = { page = 0 },
            ),
            transitionSpec = {
                val forward = targetState > initialState
                (slideInHorizontally(tween(300)) { if (forward) it else -it } + fadeIn(tween(300))) togetherWith
                    (slideOutHorizontally(tween(300)) { if (forward) -it else it } + fadeOut(tween(300)))
            },
            label = "schedule-month",
        ) { p ->
            val pageMonth = YearMonth.from(today).plusMonths(p.toLong())
            val pageSchedule = if (p == 0) schedule else nextSchedule
            val shifts = pageSchedule.count { it.hours > 0 }
            val hours = pageSchedule.sumOf { it.hours }
            val offDays = pageSchedule.count { it.code == "В" || it.code == "ОТ" }
            // Неделя: для текущего месяца — текущая, для следующего — первая неделя месяца.
            val anchor = if (p == 0) today else pageMonth.atDay(1)
            val weekStart = anchor.minusDays((anchor.dayOfWeek.value - 1).toLong())
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple("Смен", shifts.toString(), IconCalendar),
                Triple("Часов", "%.0f".format(hours), IconClock),
                Triple("Выходные", offDays.toString(), null),
            ).forEach { (label, value, icon) ->
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                when {
                                    LocalGlassTheme.current -> listOf(
                                        if (LocalGlassDark.current) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.68f),
                                        if (LocalGlassDark.current) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.52f),
                                    )
                                    isDarkPalette() -> listOf(Color(0xFF3A2A1C), Color(0xFF4A3220))
                                    else -> listOf(Color(0xFFFFF4EB), Color(0xFFFFDCBA))
                                },
                            ),
                        )
                        .then(
                            if (LocalGlassTheme.current) Modifier.border(
                                0.7.dp,
                                (if (LocalGlassDark.current) Color(0x1FFFFFFF) else Color.White.copy(alpha = 0.7f)),
                                RoundedCornerShape(16.dp),
                            ) else Modifier,
                        )
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (icon != null) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        Icon(
                            IconSun,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (0..6).forEach { offset ->
                val date = weekStart.plusDays(offset.toLong())
                val day = (schedule + nextSchedule).find { it.date == date }
                val isShift = (day?.hours ?: 0.0) > 0
                val isToday = date == today
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        weekNames[offset],
                        style = MaterialTheme.typography.labelSmall,
                        color = if (offset >= 5) (if (isDarkPalette()) Color(0xFFFF6F66) else Color(0xFFD9342B)) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isToday) (if (LocalGlassDark.current) Color(0xFF0A84FF) else MaterialTheme.colorScheme.primary)
                                else Color.Transparent
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${date.dayOfMonth}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isToday) androidx.compose.ui.text.font.FontWeight.Bold else null,
                            color = if (isToday) Color.White else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            // В Glass без тёмных теней: они давали мутные пятна сквозь прозрачность.
                            .then(
                                if (LocalGlassTheme.current) Modifier
                                else Modifier.shadow(3.dp, RoundedCornerShape(8.dp), ambientColor = Color(0x44000000), spotColor = Color(0x55000000)),
                            ),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (LocalGlassDark.current) Color.White.copy(alpha = 0.08f) else if (LocalGlassTheme.current) Color.White.copy(alpha = 0.62f) else MaterialTheme.colorScheme.surfaceVariant,
                                        RoundedCornerShape(10.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                        Text(
                            // Показываем код из таблицы как есть: ПС, I, II, В, Б и т. д.
                            day?.code ?: "—",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            color = if (isShift) MaterialTheme.colorScheme.primary
                            else if (isDarkPalette()) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF6B6B73),
                        )
                            }
                    }
                }
            }
        }
            }
        }
    }
}

@Composable
private fun ColumnScope.EmployeeDetails(
    employee: Employee,
    earnings: List<DayEarning>,
    dataTime: Long?,
    offline: Boolean,
    onOpenPremiums: () -> Unit,
    onOpenMonth: () -> Unit,
    schedule: List<ScheduleDay>,
    nextSchedule: List<ScheduleDay>,
    onBack: () -> Unit,
 ) {
    val glassDark = LocalGlassDark.current
    val glass = LocalGlassTheme.current
    LazyColumn(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            DesignCard(padding = 0.dp, verticalSpacing = 0.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .then(
                            if (LocalGlassTheme.current) Modifier
                                .background(
                                    Brush.linearGradient(
                                        (if (LocalGlassDark.current) listOf(Color(0xD9263050), Color(0xC2162130), Color(0xD2223050)) else listOf(Color(0xCCFFFFFF), Color(0xB8FFFFFF), Color(0xC2F5F8FF))),
                                        start = Offset.Zero,
                                        end = Offset(900f, 700f),
                                    ),
                                    RoundedCornerShape(24.dp),
                                )
                                .drawBehind {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            listOf(if (glassDark) Color(0x2664D2FF) else Color(0x14007AFF), Color.Transparent),
                                            center = Offset(size.width * 0.88f, size.height * 0.2f),
                                            radius = size.width * 0.58f,
                                        ),
                                        radius = size.width * 0.58f,
                                        center = Offset(size.width * 0.88f, size.height * 0.2f),
                                    )
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(if (glassDark) listOf(Color(0x14FFFFFF), Color.Transparent, Color(0x0A000000)) else listOf(Color(0x55FFFFFF), Color.Transparent, Color(0x12A8BCD4))),
                                        cornerRadius = CornerRadius(24.dp.toPx()),
                                    )
                                }
                                .border(
                                    1.dp,
                                    Brush.verticalGradient(if (LocalGlassDark.current) listOf(Color(0x40FFFFFF), Color(0x1FFFFFFF)) else listOf(Color.White, Color(0xDDFFFFFF), Color(0x779CB0C9))),
                                    RoundedCornerShape(24.dp),
                                )
                            else Modifier.paint(
                                painterResource(R.drawable.bg_block_wave),
                                contentScale = ContentScale.Crop,
                                alpha = if (isDarkPalette()) 0f else 1f,
                            )
                        )
                        .clickable { onOpenMonth() }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            IconWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            "С начала месяца",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        // Пометка офлайн в правом верхнем углу блока.
                        dataTime?.takeIf { offline }?.let {
                            Text(
                                "офлайн · ${it.formatTime()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            employee.currentPay.rub(),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp),
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                        )
                        CoinStackWithGlint(modifier = Modifier.size(96.dp, 60.dp))
                    }
                    val progress = if (employee.forecastPay > 0) {
                        (employee.currentPay / employee.forecastPay).toFloat().coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    ProgressBar(progress)
                    InfoRow("Прогноз на месяц", employee.forecastPay.rub(), emphasized = true)
                }
            }
        }

        item {
            val shape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .shadow(
                        if (LocalGlassTheme.current) 10.dp else 3.dp,
                        shape,
                        clip = false,
                        ambientColor = if (LocalGlassTheme.current) Color(0x103C465A) else Color.Unspecified,
                        spotColor = if (LocalGlassTheme.current) Color(0x143C465A) else Color.Unspecified,
                    )
                    .clip(shape)
                    .background(
                        if (LocalGlassTheme.current) Brush.linearGradient(if (LocalGlassDark.current) listOf(Color(0xC2263050), Color(0xB0162130)) else listOf(Color(0xC4FFFFFF), Color(0xA6FFFFFF)))
                        else SolidColor(MaterialTheme.colorScheme.surface.copy(alpha = LocalCardAlpha.current)),
                        shape,
                    )
                    .then(if (LocalGlassTheme.current) Modifier.border(
                        1.dp,
                        Brush.verticalGradient(if (LocalGlassDark.current) listOf(Color(0x40FFFFFF), Color(0x1FFFFFFF)) else listOf(Color.White, Color(0xCCFFFFFF), Color(0x669CB0C9))),
                        shape,
                    ) else Modifier)
                    .drawBehind {
                        if (glass) {
                            drawLine(
                                Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.25f), Color.Transparent)),
                                Offset(20.dp.toPx(), 1.dp.toPx()),
                                Offset(size.width - 20.dp.toPx(), 1.dp.toPx()),
                                1.dp.toPx(),
                            )
                        }
                    }
                    .clickable { onOpenPremiums() }
                    .padding(horizontal = 16.dp),
            ) {
                // Бледный силуэт подарка справа; requiredSize не влияет на высоту баннера.
                Icon(
                    IconGift,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .requiredSize(80.dp)
                        .offset(x = 28.dp),
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        IconGift,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        "Премии по категориям",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "›",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AssetBlockCard(
                    modifier = Modifier.weight(1f),
                    icon = IconClock,
                    decor = R.drawable.block_hours_calendar,
                    title = "Часы",
                    value = "%.0f / %.0f".format(employee.timesheetHours, schedule.sumOf { it.hours }),
                )
                AssetBlockCard(
                    modifier = Modifier.weight(1f),
                    icon = IconCoins,
                    decor = R.drawable.block_salary_coins,
                    title = "Оклад",
                    value = employee.baseSalary.rub(),
                )
            }
        }

        item {
            ScheduleBlock(schedule = schedule, nextSchedule = nextSchedule)
        }


    }
}

/** Экран дня: премии по категориям за этот день и общий заработок ниже. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayScreen(
    date: LocalDate,
    amount: Double?,
    note: String?,
    premiums: Map<String, Double>?,
    onBack: () -> Unit,
) {
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                // Свайп вправо — назад.
                .horizontalSwipe(onSwipeLeft = {}, onSwipeRight = onBack),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PageHeader(title = date.format(DATE_FMT), onBack = onBack)
            Text("Премии за день", style = MaterialTheme.typography.titleMedium)
            if (premiums == null) {
                Text(
                    "По категориям за этот день данных нет. Они сохраняются с этой версии приложения, начиная со следующего обновления.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                DesignCard {
                    premiums.entries
                        .sortedByDescending { it.value }
                        .forEach { (name, diff) -> InfoRow(name, diff.signedRub()) }
                }
            }

            Text("Заработок за день", style = MaterialTheme.typography.titleMedium)
            DesignCard(padding = 20.dp, verticalSpacing = 8.dp) {
                Text(
                    amount?.rub() ?: "—",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                )
                note?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private fun Double.signedRub(): String = (if (this >= 0) "+" else "−") + abs(this).rub()

/** Непрозрачность заливки блоков (0.2–1.0), задаётся в настройках. */
val LocalCardAlpha = compositionLocalOf { 1f }
private val LocalGlassTheme = compositionLocalOf { false }
private val LocalGlassDark = compositionLocalOf { false }

/** Иконки из архива DNS Зарплата UI Assets (контуры 128×128). */
private fun strokeIcon(name: String, d: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 128f,
        viewportHeight = 128f,
    ).addPath(
        pathData = addPathNodes(d),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 7f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()

private val IconWallet: ImageVector by lazy {
    strokeIcon("wallet", "M22 44A12 12 0 0 1 34 32H94A12 12 0 0 1 106 44V92A12 12 0 0 1 94 104H34A12 12 0 0 1 22 92Z M106 60H84A10 10 0 0 0 84 80H106 M92 70H92.01")
}
private val IconClock: ImageVector by lazy {
    strokeIcon("clock", "M16 64A48 48 0 1 0 112 64A48 48 0 1 0 16 64Z M64 34V64L84 76")
}
private val IconInfo: ImageVector by lazy {
    strokeIcon("info", "M64 12A52 52 0 1 0 64 116A52 52 0 1 0 64 12Z M64 56V88 M64 36H64.1")
}
private val IconCheck: ImageVector by lazy {
    strokeIcon("check", "M22 66L49 93L108 32")
}
private val IconReset: ImageVector by lazy {
    strokeIcon("reset", "M24 48A44 44 0 1 1 28 88 M24 48V18 M24 48H54")
}
private val IconHelp: ImageVector by lazy {
    strokeIcon("help", "M64 12A52 52 0 1 0 64 116A52 52 0 1 0 64 12Z M47 46C48 32 80 29 82 48C83 60 64 62 64 76 M64 94H64.1")
}
private val IconChevronDown: ImageVector by lazy {
    strokeIcon("chevron_down", "M30 48L64 82L98 48")
}
private val IconGift: ImageVector by lazy {
    strokeIcon("gift", "M18 52H110V100A10 10 0 0 1 100 110H28A10 10 0 0 1 18 100Z M12 40H116V52H12Z M64 40V110 M64 40C56 22 36 14 32 26C29 36 46 40 64 40Z M64 40C72 22 92 14 96 26C99 36 82 40 64 40Z")
}
private val IconCalendar: ImageVector by lazy {
    strokeIcon("calendar", "M28 24H100A10 10 0 0 1 110 34V100A10 10 0 0 1 100 110H28A10 10 0 0 1 18 100V34A10 10 0 0 1 28 24Z M18 50H110 M42 12V34 M86 12V34 M42 72H42.01 M64 72H64.01 M86 72H86.01 M42 92H42.01 M64 92H64.01")
}
private val IconCoins: ImageVector by lazy {
    strokeIcon("coins", "M20 40A28 10 0 1 0 76 40A28 10 0 1 0 20 40Z M20 40V66C20 72 33 76 48 76S76 72 76 66V40 M20 58C20 64 33 68 48 68S76 64 76 58 M68 64A28 10 0 1 0 124 64A28 10 0 1 0 68 64Z M68 64V88C68 94 81 98 96 98S124 94 124 88V64 M68 82C68 88 81 92 96 92S124 88 124 82")
}
private val IconSun: ImageVector by lazy {
    strokeIcon("sun", "M28 96A36 36 0 0 1 100 96 M16 96H112 M64 50V38 M31.5 63.5L23 55 M96.5 63.5L105 55")
}
private val IconHome: ImageVector by lazy {
    strokeIcon("home", "M16 54L64 15L112 54V111H78V78H50V111H16Z")
}
private val IconCard: ImageVector by lazy {
    strokeIcon("payments", "M24 27H104A10 10 0 0 1 114 37V91A10 10 0 0 1 104 101H24A10 10 0 0 1 14 91V37A10 10 0 0 1 24 27Z M14 48H114M28 78H55")
}
private val IconPerson: ImageVector by lazy {
    strokeIcon("profile", "M42 39a22 22 0 1 0 44 0a22 22 0 1 0 -44 0 M22 112C25 84 42 72 64 72S103 84 106 112Z")
}
private val IconPersonAdd: ImageVector by lazy {
    // Смена сотрудника: круговая стрелка по референсу, внутри контур человека; толщина и размер как у колокольчика.
    strokeIcon("switch_user", "M112 64A48 48 0 1 1 88 22.4 M92.2 11.5L98.4 28.4L80.7 31.5 M52 56a12 12 0 1 0 24 0a12 12 0 1 0 -24 0 M40 94C41 80 51 74 64 74S87 80 88 94")
}
private val IconChart: ImageVector by lazy {
    strokeIcon("chart", "M18 108V78H38V108ZM53 108V54H73V108ZM88 108V22H108V108Z")
}
private val IconBell: ImageVector by lazy {
    strokeIcon("bell", "M25 89H103L94 77V52C94 34 82 22 64 22S34 34 34 52V77Z M52 101C55 113 73 113 76 101")
}
private val IconChevron: ImageVector by lazy {
    strokeIcon("arrow_right", "M28 64H100M73 36L101 64L73 92")
}

/** Стопка монет; блик периодически проходит по большой монете. */
@Composable
private fun CoinStackWithGlint(modifier: Modifier) {
    val glint = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            glint.snapTo(0f)
            glint.animateTo(1f, tween(1100, easing = LinearEasing))
            delay(2200)
        }
    }
    Box(modifier = modifier) {
        Image(
            painter = painterResource(R.drawable.ic_coins_stack),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Большая монета справа от центра стопки: блик ходит внутри её круга.
            val cx = size.width * 0.62f
            val cy = size.height * 0.42f
            val r = size.height * 0.32f
            // Полоса шире монеты и проходит от левого края круга до правого.
            val x = cx - r * 2.6f + r * 5.2f * glint.value
            val band = androidx.compose.ui.graphics.Brush.linearGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.8f), Color.Transparent),
                start = Offset(x - r * 2f, cy - r * 2f),
                end = Offset(x + r * 2f, cy + r * 2f),
            )
            val circle = Path().apply { addOval(Rect(Offset(cx - r, cy - r), Size(r * 2, r * 2))) }
            clipPath(circle) {
                drawRect(brush = band, topLeft = Offset(cx - r, cy - r), size = Size(r * 2, r * 2))
            }
        }
    }
}

/** Цветная плашка с иконкой. */
@Composable
private fun IconTile(icon: ImageVector, color: Color, size: Dp = 40.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(size * 0.55f))
    }
}

/** Разделы «График», «Выплаты», «Профиль» на данных выбранного сотрудника. */

private fun shiftKind(code: String, isShift: Boolean): Int {
    val norm = code.trim().uppercase().replace('І', 'I').replace('C', 'С')
    return when {
        norm in listOf("I", "1", "1С", "IС") -> 1
        norm in listOf("II", "2", "2С", "IIС") -> 2
        norm.startsWith("ПС") -> 3
        isShift -> 4
        else -> 0
    }
}

@Composable
private fun shiftKindColors(kind: Int): Pair<Color, Color> {
    val darkGlass = LocalGlassDark.current
    return when (kind) {
        1 -> (if (darkGlass) Color(0x2664D2FF) else Color(0x1A007AFF)) to (if (darkGlass) Color(0xFF64D2FF) else Color(0xFF007AFF))
        2 -> (if (darkGlass) Color(0x29BF5AF2) else Color(0x1A7C3AED)) to (if (darkGlass) Color(0xFFD58BFF) else Color(0xFF7C3AED))
        3 -> (if (darkGlass) Color(0x262DD4BF) else Color(0x1A0D9488)) to (if (darkGlass) Color(0xFF5EEAD4) else Color(0xFF0D9488))
        4 -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f) to MaterialTheme.colorScheme.onSurfaceVariant
    }
}

/** Полноценный календарь одного месяца с цветными кодами смен и выделением сегодняшнего дня. */
@Composable
private fun GlassMonthCalendar(title: String, days: List<ScheduleDay>) {
    val today = LocalDate.now(ZoneId.systemDefault())
    val ym = YearMonth.from(days.first().date)
    val byDay = days.associateBy { it.date.dayOfMonth }
    val leading = ym.atDay(1).dayOfWeek.value - 1
    val total = ym.lengthOfMonth()
    val rows = (leading + total + 6) / 7
    val cells = mutableListOf<ScheduleDay?>()
    repeat(leading) { cells.add(null) }
    for (d in 1..total) cells.add(byDay[d])
    while (cells.size < rows * 7) cells.add(null)

    val weekNames = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    val hours = days.sumOf { it.hours }
    val shifts = days.count { it.hours > 0 }

    DesignCard(padding = 13.dp, verticalSpacing = 10.dp) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                "$shifts смен · %.0f ч".format(hours),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                weekNames.forEachIndexed { i, wd ->
                    Text(
                        wd,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = if (i >= 5) Color(0xFFFF6F66) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            repeat(rows) { r ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (c in 0 until 7) {
                        val day = cells[r * 7 + c]
                        if (day == null) {
                            Spacer(modifier = Modifier.weight(1f))
                        } else {
                            val kind = shiftKind(day.code, day.hours > 0)
                            val (bg, fg) = shiftKindColors(kind)
                            val isToday = day.date == today
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(bg)
                                    .then(
                                        if (isToday) Modifier.border(1.6.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(13.dp))
                                        else Modifier,
                                    )
                                    .padding(top = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    "${day.date.dayOfMonth}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    day.code.ifBlank { "·" },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    color = fg,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabContent(tab: Int, state: UiState, onOpenSettings: () -> Unit) {
    val employee = state.selected
    if (employee == null) {
        DesignCard {
            Text(
                "Сначала выберите сотрудника на главном экране.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        return
    }
    when (tab) {
        1 -> {
            val days = state.schedule
            val nextDays = state.nextSchedule
            if (days.isEmpty()) {
                DesignCard(padding = 16.dp) {
                    Text(
                        "График за этот месяц пока не загружен. Проверьте ссылку на таблицу графика в настройках.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                val curYm = YearMonth.from(days.first().date)
                val nextYm = YearMonth.from(curYm.plusMonths(1))
                val curTitle = ScheduleParser.sheetName(curYm).replaceFirstChar { it.uppercase() }
                val nextTitle = ScheduleParser.sheetName(nextYm).replaceFirstChar { it.uppercase() }

                // Два календаря подряд — текущий и следующий месяц видны сразу.
                GlassMonthCalendar(curTitle, days)
                if (nextDays.isNotEmpty()) {
                    GlassMonthCalendar(nextTitle, nextDays)
                } else {
                    DesignCard(padding = 16.dp, verticalSpacing = 6.dp) {
                        Text(nextTitle, style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        Text(
                            "График на следующий месяц ещё не загружен в таблице — календарь появится автоматически после обновления данных.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Легенда с реальным временем смен из настроек пользователя.
                DesignCard(padding = 14.dp, verticalSpacing = 10.dp) {
                    Text(
                        "Обозначения и время смен",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    )
                    val legend = listOf(
                        Triple(1, "I", "1-я смена · ${state.shift1Start}–${state.shift1End}"),
                        Triple(2, "II", "2-я смена · ${state.shift2Start}–${state.shift2End}"),
                        Triple(3, "ПС", "Полная · ${state.shiftPsStart}–${state.shiftPsEnd}"),
                    )
                    legend.forEach { (kind, badge, desc) ->
                        val (bg, fg) = shiftKindColors(kind)
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(bg).padding(horizontal = 9.dp, vertical = 4.dp),
                            ) {
                                Text(badge, style = MaterialTheme.typography.labelMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = fg)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Детализация по дням выбранного месяца — единым компактным списком.
                var detailPage by rememberSaveable { mutableStateOf(0) }
                val canSwitch = nextDays.isNotEmpty()
                val activePage = if (canSwitch) detailPage.coerceIn(0, 1) else 0
                if (canSwitch) {
                    SegmentedRow(
                        options = listOf(curTitle.substringBefore(" "), nextTitle.substringBefore(" ")),
                        selected = activePage,
                        onPick = { detailPage = it },
                    )
                }
                val listDays = if (activePage == 1) nextDays else days
                val offColor = MaterialTheme.colorScheme.onSurfaceVariant
                DesignCard(padding = 6.dp, verticalSpacing = 0.dp) {
                    listDays.forEachIndexed { index, day ->
                        val on = day.hours > 0
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    day.date.format(DATE_FMT),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (day.note.isNotBlank()) {
                                    Text(
                                        day.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = offColor,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (on) {
                                Text("%.0f ч".format(day.hours), style = MaterialTheme.typography.bodyMedium, color = offColor)
                            }
                            val (bg, fg) = shiftKindColors(shiftKind(day.code, on))
                            Box(modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp)) {
                                Text(day.code, style = MaterialTheme.typography.labelLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = fg)
                            }
                        }
                        if (index < listDays.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)
                        }
                    }
                }
            }
        }
        2 -> PaymentsTab(employee = employee, schedule = state.schedule)
        else -> {
            DesignCard(padding = 20.dp, verticalSpacing = 10.dp) {
                IconTile(IconWallet, MaterialTheme.colorScheme.primary)
                Text(employee.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${employee.store} · ${employee.role}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                InfoRow("Магазин", employee.store)
                InfoRow("Должность", employee.role)
            }
            Button(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Text("Открыть настройки", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            }
        }
    }
}

/** Вкладка «Выплаты»: переключатель «Заметки» / «Достижения» и содержимое раздела. */
@Composable
private fun PaymentsTab(employee: Employee, schedule: List<ScheduleDay>) {
    val context = LocalContext.current
    val store = remember { NotesStore(context) }
    // По умолчанию открыта страница «Заметки» (0).
    var section by rememberSaveable { mutableStateOf(0) }
    SegmentedRow(options = listOf("Заметки", "Достижения"), selected = section, onPick = { section = it })
    if (section == 0) NotesSection(store) else AchievementsSection(employee, schedule)
}

@Composable
private fun NotesSection(store: NotesStore) {
    var notes by remember { mutableStateOf(store.load()) }
    var draft by rememberSaveable { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Карточка быстрого создания всегда под рукой: без скрытых режимов редактирования.
        DesignCard(padding = 14.dp, verticalSpacing = 10.dp) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Записать мысль, смену или вопрос по начислению…") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 76.dp),
                minLines = 2,
                shape = RoundedCornerShape(16.dp),
            )
            Button(
                onClick = {
                    val text = draft.trim()
                    if (text.isNotEmpty()) {
                        val now = System.currentTimeMillis()
                        val updated = listOf(Note(now, text, now)) + notes
                        notes = updated
                        store.save(updated)
                        draft = ""
                    }
                },
                enabled = draft.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
            ) {
                Text("Добавить заметку", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            }
        }

        if (notes.isEmpty()) {
            DesignCard(padding = 22.dp, verticalSpacing = 6.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Заметок пока нет", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "Записывайте здесь важные моменты по сменам и премиям — всё хранится на телефоне",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // Заметки отображаются в общем потоке страницы: никакого двойного скролла.
        notes.forEach { note ->
            DesignCard(padding = 14.dp, verticalSpacing = 8.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        java.text.SimpleDateFormat("dd.MM.yyyy · HH:mm", java.util.Locale("ru"))
                            .format(java.util.Date(note.time)),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable {
                                val updated = notes.filter { it.id != note.id }
                                notes = updated
                                store.save(updated)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = IconClose,
                            contentDescription = "Удалить заметку",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Text(
                    note.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

private val IconPlus: ImageVector by lazy {
    strokeIcon("plus", "M64 22V106 M22 64H106")
}

private val IconClose: ImageVector by lazy {
    strokeIcon("close", "M32 32L96 96 M96 32L32 96")
}

private data class Achievement(val title: String, val description: String, val unlocked: Boolean)

/**
 * Список достижений. Отмечены как полученные только те, что можно проверить по данным приложения
 * (текущий месяц графика и текущее начисление). Остальные требуют истории, которой приложение пока не хранит.
 */
private fun achievementsFor(employee: Employee, schedule: List<ScheduleDay>): List<Achievement> {
    val shifts = schedule.count { it.hours > 0 }
    val monthFilled = schedule.size >= 28 && schedule.none { it.code.isBlank() }
    val unlocked = listOf(
        false, // 1. Денежный магнит — нужна история первой выплаты
        employee.currentPay >= 10_000.0, // 2. Копилка одобряет
        false, // 3. Денежный босс — нужна накопленная сумма за всё время
        false, // 4. Миллионер поневоле — нужна сумма за всё время
        false, // 5. Куда всё делось? — нужна статистика расходов
        false, // 6. Я не проспал! — нужна история вовремя пришедших смен
        false, // 7. Железный график — нужна история смен подряд
        false, // 8. Ещё пять минуточек — нужна длительность смены
        shifts >= 20, // 9. Терминатор смен
        false, // 10. Выходные? Не слышал — нужна история дней подряд
        shifts >= 5, // 11. Кофе мой начальник
        false, // 12. Опять на работу?! — нужен журнал открытий
        false, // 13. Где моя премия? — нужен журнал проверок
        false, // 14. Рабочий скелет — нужна сумма часов за всё время
        false, // 15. Легенда дивана — нужна история выходных
        shifts >= 1, // 16. Первая кровь
        monthFilled, // 17. Календарный маньяк
        false, // 18. Машина времени — нужен журнал просмотров
        false, // 19. Без ошибок — нужна история правок
        false, // 20. Рекордсмен — нужна история заработка
        false, // 21. Сверхурочный ниндзя — нужен график сверх нормы
        false, // 22. Мастер планирования — нужен график на 3 месяца
        false, // 23. День зарплаты — нужен журнал входов
        false, // 24. Счётчик пошёл — нужна сумма смен за всё время
        false, // 25. Повелитель календаря — нужен график на 365 дней
        false, // 26. Не сегодня, начальник — нужна история выходных
        false, // 27. Золотые руки — нужна сумма за смену
        false, // 28. Стажёр вселенной — нужна история использования
        false, // 29. Работа не волк — нужна сумма дней отдыха
        false, // 30. Я здесь главный! — зависит от остальных
    )
    return ACHIEVEMENT_LIST.mapIndexed { i, (title, desc) ->
        Achievement(title, desc, unlocked[i])
    }
}

private val ACHIEVEMENT_LIST = listOf(
    "Денежный магнит" to "Получить первую зарплату в приложении.",
    "Копилка одобряет" to "Накопить 10 000 ₽.",
    "Денежный босс" to "Заработать 100 000 ₽ суммарно.",
    "Миллионер поневоле" to "Заработать 1 000 000 ₽ за всё время.",
    "Куда всё делось?" to "Посмотреть статистику расходов после получения зарплаты.",
    "Я не проспал!" to "Прийти на смену вовремя 5 раз подряд.",
    "Железный график" to "Отработать 10 смен подряд.",
    "Ещё пять минуточек" to "Отработать 12-часовую смену.",
    "Терминатор смен" to "Отработать 20 смен за месяц.",
    "Выходные? Не слышал" to "Отработать 7 дней подряд.",
    "Кофе мой начальник" to "Добавить 5 рабочих смен в график.",
    "Опять на работу?!" to "Открыть приложение в день смены.",
    "Где моя премия?" to "Проверить начисления 10 раз за месяц.",
    "Рабочий скелет" to "Набрать 200 рабочих часов.",
    "Легенда дивана" to "Провести все выходные без рабочих смен.",
    "Первая кровь" to "Добавить первую смену.",
    "Календарный маньяк" to "Заполнить график на целый месяц.",
    "Машина времени" to "Просмотреть график на следующий месяц.",
    "Без ошибок" to "30 дней без исправления записей о сменах.",
    "Рекордсмен" to "Установить личный рекорд по заработку за месяц.",
    "Сверхурочный ниндзя" to "Отработать 50 часов сверх обычного графика.",
    "Мастер планирования" to "Заполнить график на 3 месяца вперёд.",
    "День зарплаты" to "Зайти в приложение в день выплаты зарплаты.",
    "Счётчик пошёл" to "Отработать 100 смен за всё время.",
    "Повелитель календаря" to "Заполнить 365 дней графика.",
    "Не сегодня, начальник" to "Получить 10 выходных подряд.",
    "Золотые руки" to "Заработать максимальную сумму за одну смену.",
    "Стажёр вселенной" to "Пользоваться приложением 30 дней.",
    "Работа не волк" to "Накопить 100 дней отдыха суммарно.",
    "Я здесь главный!" to "Открыть все остальные 29 достижений.",
)

private val ACHIEVEMENT_IMAGES = listOf(
    R.drawable.ach_01, R.drawable.ach_02, R.drawable.ach_03, R.drawable.ach_04, R.drawable.ach_05,
    R.drawable.ach_06, R.drawable.ach_07, R.drawable.ach_08, R.drawable.ach_09, R.drawable.ach_10,
    R.drawable.ach_11, R.drawable.ach_12, R.drawable.ach_13, R.drawable.ach_14, R.drawable.ach_15,
    R.drawable.ach_16, R.drawable.ach_17, R.drawable.ach_18, R.drawable.ach_19, R.drawable.ach_20,
    R.drawable.ach_21, R.drawable.ach_22, R.drawable.ach_23, R.drawable.ach_24, R.drawable.ach_25,
    R.drawable.ach_26, R.drawable.ach_27, R.drawable.ach_28, R.drawable.ach_29, R.drawable.ach_30,
)

@Composable
private fun AchievementsSection(employee: Employee, schedule: List<ScheduleDay>) {
    val items = achievementsFor(employee, schedule)
    val got = items.count { it.unlocked }
    DesignCard(padding = 14.dp, verticalSpacing = 10.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Прогресс достижений", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(
                "$got из ${items.size}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        ProgressBar(if (items.isEmpty()) 0f else got.toFloat() / items.size)
    }
    // Не полученные достижения показываем бледными и без цвета.
    val grayFilter = remember {
        androidx.compose.ui.graphics.ColorFilter.colorMatrix(
            androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0f) },
        )
    }
    items.forEachIndexed { index, a ->
        DesignCard(padding = 12.dp, verticalSpacing = 0.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (a.unlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(ACHIEVEMENT_IMAGES[index]),
                        contentDescription = a.title,
                        contentScale = ContentScale.Fit,
                        colorFilter = if (a.unlocked) null else grayFilter,
                        alpha = if (a.unlocked) 1f else 0.5f,
                        modifier = Modifier.size(58.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            a.title,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        )
                    }
                    Text(
                        if (a.unlocked) "Получено" else "Не получено",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (a.unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        a.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Иллюстрация «карта и монеты» из архива; текст поверх рисуем отдельно. */
/** Блок с фоном-волной и иконкой из набора ассетов «Часы» / «Оклад». Текст — настоящий, не картинка. */
@Composable
private fun AssetBlockCard(
    modifier: Modifier,
    icon: ImageVector,
    decor: Int,
    title: String,
    value: String,
) {
    val glass = LocalGlassTheme.current
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .fillMaxHeight()
            .shadow(
                if (LocalGlassTheme.current) 10.dp else 3.dp,
                shape,
                clip = false,
                ambientColor = if (LocalGlassTheme.current) Color(0x103C465A) else Color.Unspecified,
                spotColor = if (LocalGlassTheme.current) Color(0x143C465A) else Color.Unspecified,
            )
            .clip(shape)
            .background(
                if (LocalGlassTheme.current) Brush.linearGradient(
                    if (LocalGlassDark.current) listOf(Color(0xC2263050), Color(0xB0162130)) else listOf(Color(0xC4FFFFFF), Color(0xA6FFFFFF)),
                ) else SolidColor(MaterialTheme.colorScheme.surface.copy(alpha = LocalCardAlpha.current)),
                shape,
            )
            .then(if (LocalGlassTheme.current) Modifier.border(
                1.dp,
                Brush.verticalGradient(if (LocalGlassDark.current) listOf(Color(0x40FFFFFF), Color(0x1FFFFFFF)) else listOf(Color.White, Color(0xCCFFFFFF), Color(0x669CB0C9))),
                shape,
            ) else Modifier)
            .drawBehind {
                if (glass) {
                    drawLine(
                        Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.25f), Color(0x1AFFFFFF), Color.Transparent)),
                        Offset(20.dp.toPx(), 1.dp.toPx()),
                        Offset(size.width - 20.dp.toPx(), 1.dp.toPx()),
                        1.dp.toPx(),
                    )
                }
            }
            .padding(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = false,
                )
            }
            Text(
                value,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }
        Image(
            painter = painterResource(decor),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(40.dp),
        )
    }
}

@Composable
private fun WalletIllustration(modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        Image(
            painter = painterResource(R.drawable.ic_salary_card),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
        )
        Text(
            "DNS",
            modifier = Modifier
                .align(Alignment.Center)
                .offset(x = (-6).dp, y = (-4).dp),
            color = Color.White,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Black,
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

/** Единый полупрозрачный материал в духе iOS: тонкая кромка и мягкая нейтральная тень. */
@Composable
private fun DesignCard(
    modifier: Modifier = Modifier,
    padding: androidx.compose.ui.unit.Dp = 16.dp,
    verticalSpacing: androidx.compose.ui.unit.Dp = 6.dp,
    tint: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glass = LocalGlassTheme.current
    val glassDark = LocalGlassDark.current
    val cardAlpha = LocalCardAlpha.current.coerceIn(0.2f, 1f)
    val shape = RoundedCornerShape(28.dp)
    val glassBrush = if (LocalGlassDark.current) {
        Brush.verticalGradient(listOf(Color(0xC2263050), Color(0xAD162130)))
    } else Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.78f * cardAlpha),
            Color.White.copy(alpha = 0.64f * cardAlpha),
        ),
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (glass) 16.dp else 3.dp,
                shape = shape,
                clip = false,
                ambientColor = if (glass) Color(0x123C465A) else Color.Unspecified,
                spotColor = if (glass) Color(0x1A3C465A) else Color.Unspecified,
            )
            .clip(shape)
            .background(
                when {
                    !glass -> SolidColor(tint ?: MaterialTheme.colorScheme.surface.copy(alpha = cardAlpha))
                    tint != null -> SolidColor(tint.copy(alpha = tint.alpha * cardAlpha))
                    else -> glassBrush
                },
                shape,
            )
            .then(
                if (glass) Modifier
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            if (LocalGlassDark.current) listOf(Color(0x26FFFFFF), Color(0x12FFFFFF)) else listOf(Color.White.copy(alpha = 0.92f * cardAlpha), Color.White.copy(alpha = 0.28f * cardAlpha)),
                        ),
                        shape,
                    )
                    .drawBehind {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = if (glassDark) 0f else 0.65f), Color.Transparent),
                            ),
                            start = Offset(24.dp.toPx(), 1.dp.toPx()),
                            end = Offset(size.width - 24.dp.toPx(), 1.dp.toPx()),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                else Modifier
            )
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content,
    )
}

@Composable
private fun ProgressBar(fraction: Float) {
    val glass = LocalGlassTheme.current
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .background(
                if (glass) SolidColor(if (LocalGlassDark.current) Color(0x1FFFFFFF) else Color(0x1F787880)) else SolidColor(MaterialTheme.colorScheme.surfaceVariant),
                RoundedCornerShape(4.dp),
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(8.dp)
                .background(
                    if (glass) Brush.horizontalGradient(listOf(accent, lerp(accent, Color.White, 0.3f)))
                    else SolidColor(accent),
                    RoundedCornerShape(4.dp),
                ),
        )
    }
}

@Composable
private fun DiffBadge(diff: Double) {
    val positive = diff >= 0
    val text = (if (positive) "+" else "−") + plainNumber(abs(diff))
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = if (positive) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .background(
                if (positive) (if (isDarkPalette()) Color(0xFF1E3524) else Color(0xFFE8F5E9)) else (if (isDarkPalette()) Color(0xFF3B2220) else Color(0xFFFDECEA)),
                RoundedCornerShape(6.dp),
            )
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun InfoRow(label: String, value: String, emphasized: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (emphasized) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (emphasized) androidx.compose.ui.text.font.FontWeight.SemiBold else null,
        )
    }
}

private fun initials(name: String): String =
    name.split(" ").filter { it.isNotBlank() }.take(2)
        .mapNotNull { it.firstOrNull() }
        .joinToString("")
        .uppercase()

private fun plainNumber(value: Double): String =
    String.format(Locale.forLanguageTag("ru-RU"), "%,.0f", value)

/** Блок источника данных: заголовок с иконкой, поле ссылки, кнопка обновления и строка статуса. */
@Composable
private fun SourceGroup(
    title: String,
    hint: String,
    label: String,
    link: String,
    onLinkChange: (String) -> Unit,
    loading: Boolean,
    error: String?,
    statusText: String,
    statusIcon: Int?,
    onSave: () -> Unit,
) {
    DesignCard(verticalSpacing = 12.dp, padding = 16.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(0x1F1E9E5A), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_sheets),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column {
                Text(
                    title.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                )
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = link,
            onValueChange = onLinkChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
            shape = RoundedCornerShape(14.dp),
            leadingIcon = {
                Image(
                    painter = painterResource(R.drawable.ic_link),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = onSave,
            enabled = link.isNotBlank() && !loading,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_refresh),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (loading) "Обновляем…" else "Сохранить и обновить",
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            )
        }
        error?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            statusIcon?.let {
                Image(
                    painter = painterResource(it),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                statusText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
