package com.sonora.player.ui

import android.app.Activity
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import android.view.HapticFeedbackConstants
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.WindowCompat
import androidx.media3.common.Player
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.sonora.player.MainViewModel
import com.sonora.player.data.Library
import com.sonora.player.data.Song
import com.sonora.player.playback.PlayerState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

private val DefaultTop = Color(0xFF55555A)
private val DefaultBottom = Color(0xFF1C1C1E)
private val White60 = Color.White.copy(alpha = 0.6f)
private val White55 = Color.White.copy(alpha = 0.55f)

/** Números de ancho fijo para que el tiempo no "baile" al avanzar. */
private val TimeStyle = androidx.compose.ui.text.TextStyle(
    fontFamily = Inter,
    fontSize = 12.sp,
    fontFeatureSettings = "tnum",
)

/**
 * Saca dos colores de la carátula para el fondo degradado (en lugar de un desenfoque
 * en tiempo real, que sería pesado en Android 10/11). Se oscurecen para que el texto
 * blanco siempre se lea bien.
 */
private suspend fun extractColors(context: Context, model: Any?): Pair<Color, Color> {
    if (model == null) return DefaultTop to DefaultBottom
    val request = ImageRequest.Builder(context)
        .data(model)
        .size(96)
        .allowHardware(false)
        .build()
    val result = context.imageLoader.execute(request)
    val drawable = (result as? SuccessResult)?.drawable ?: return DefaultTop to DefaultBottom
    return withContext(Dispatchers.Default) {
        val bitmap = drawable.toBitmap()
        val palette = Palette.from(bitmap).maximumColorCount(12).generate()
        val base = palette.getDominantColor(0xFF444444.toInt())
        val second = palette.getDarkVibrantColor(palette.getDarkMutedColor(base))
        var k = 0.2f
        var top = ColorUtils.blendARGB(base, android.graphics.Color.BLACK, k)
        while (ColorUtils.calculateLuminance(top) > 0.28 && k < 0.9f) {
            k += 0.1f
            top = ColorUtils.blendARGB(base, android.graphics.Color.BLACK, k)
        }
        val bottom = ColorUtils.blendARGB(second, android.graphics.Color.BLACK, 0.62f)
        Color(top) to Color(bottom)
    }
}

/** Fondo: la carátula difuminada y un oscurecido según qué tan clara es. */
private class Backdrop(val image: ImageBitmap, val dim: Float)

/**
 * Crea el fondo difuminado UNA sola vez por canción: reduce la carátula a 32×32 px,
 * le sube un poco la saturación y la difumina. Al mostrarse estirada a pantalla completa
 * queda como el fondo de Apple Music, sin ningún costo mientras suena la música.
 */
private suspend fun buildBackdrop(context: Context, model: Any?): Backdrop? {
    if (model == null) return null
    val request = ImageRequest.Builder(context)
        .data(model)
        .size(64)
        .allowHardware(false)
        .build()
    val drawable = (context.imageLoader.execute(request) as? SuccessResult)?.drawable ?: return null
    return withContext(Dispatchers.Default) {
        val n = 32
        val small = android.graphics.Bitmap.createBitmap(n, n, android.graphics.Bitmap.Config.ARGB_8888)
        val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = android.graphics.ColorMatrixColorFilter(
                android.graphics.ColorMatrix().apply { setSaturation(1.35f) }
            )
        }
        android.graphics.Canvas(small).drawBitmap(
            drawable.toBitmap(),
            null,
            android.graphics.Rect(0, 0, n, n),
            paint,
        )
        val px = IntArray(n * n)
        small.getPixels(px, 0, n, 0, 0, n, n)
        repeat(3) { boxBlur(px, n, n, 3) }
        small.setPixels(px, 0, n, 0, 0, n, n)

        var lum = 0.0
        for (c in px) lum += ColorUtils.calculateLuminance(c)
        lum /= px.size
        Backdrop(small.asImageBitmap(), (0.28f + lum.toFloat() * 0.5f).coerceIn(0.28f, 0.72f))
    }
}

/** Desenfoque simple (horizontal + vertical) sobre una imagen pequeña. */
private fun boxBlur(px: IntArray, w: Int, h: Int, r: Int) {
    val tmp = IntArray(px.size)
    for (y in 0 until h) for (x in 0 until w) {
        var rr = 0; var gg = 0; var bb = 0; var cnt = 0
        for (k in -r..r) {
            val c = px[y * w + (x + k).coerceIn(0, w - 1)]
            rr += (c shr 16) and 0xFF; gg += (c shr 8) and 0xFF; bb += c and 0xFF; cnt++
        }
        tmp[y * w + x] = (0xFF shl 24) or ((rr / cnt) shl 16) or ((gg / cnt) shl 8) or (bb / cnt)
    }
    for (y in 0 until h) for (x in 0 until w) {
        var rr = 0; var gg = 0; var bb = 0; var cnt = 0
        for (k in -r..r) {
            val c = tmp[(y + k).coerceIn(0, h - 1) * w + x]
            rr += (c shr 16) and 0xFF; gg += (c shr 8) and 0xFF; bb += c and 0xFF; cnt++
        }
        px[y * w + x] = (0xFF shl 24) or ((rr / cnt) shl 16) or ((gg / cnt) shl 8) or (bb / cnt)
    }
}

/** Clave compartida para que la carátula "vuele" del mini reproductor al grande. */
const val NOW_PLAYING_ART_KEY = "now_playing_art"

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun NowPlayingScreen(
    vm: MainViewModel,
    lib: Library,
    song: Song?,
    state: PlayerState,
    sharedScope: SharedTransitionScope,
    visibilityScope: AnimatedVisibilityScope,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val art = song?.art
    var colors by remember { mutableStateOf(DefaultTop to DefaultBottom) }
    var backdrop by remember { mutableStateOf<Backdrop?>(null) }
    LaunchedEffect(art) {
        colors = extractColors(context, art)
        backdrop = buildBackdrop(context, art)
    }
    val top by animateColorAsState(colors.first, tween(700), label = "top")
    val bottom by animateColorAsState(colors.second, tween(700), label = "bottom")

    // Íconos de la barra de estado en blanco mientras se ve el reproductor
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevStatus = controller?.isAppearanceLightStatusBars
        val prevNav = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            if (controller != null && prevStatus != null && prevNav != null) {
                controller.isAppearanceLightStatusBars = prevStatus
                controller.isAppearanceLightNavigationBars = prevNav
            }
        }
    }

    val scope = rememberCoroutineScope()
    val drag = remember { Animatable(0f) }
    val close by rememberUpdatedState(onClose)
    var showQueue by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    val toggleQueue = { showQueue = !showQueue; if (showQueue) showLyrics = false }
    val toggleLyrics = { showLyrics = !showLyrics; if (showLyrics) showQueue = false }

    // Deslizar hacia abajo para cerrar, como en el iPhone
    val dragToClose = Modifier.pointerInput(Unit) {
        detectVerticalDragGestures(
            onDragEnd = {
                scope.launch {
                    if (drag.value > size.height * 0.15f) close() else drag.animateTo(0f, spring())
                }
            },
            onDragCancel = { scope.launch { drag.animateTo(0f, spring()) } },
            onVerticalDrag = { change, amount ->
                change.consume()
                scope.launch { drag.snapTo((drag.value + amount).coerceAtLeast(0f)) }
            },
        )
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { translationY = drag.value }
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .pointerInput(Unit) { detectTapGestures { } } // evita toques a la pantalla de atrás
    ) {
        Crossfade(backdrop, animationSpec = tween(700), label = "backdrop") { b ->
            if (b != null) {
                Box(Modifier.fillMaxSize()) {
                    Image(
                        bitmap = b.image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                // Ligeramente ampliada para que no se noten los bordes
                                scaleX = 1.15f
                                scaleY = 1.15f
                            },
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = b.dim * 0.75f),
                                        Color.Black.copy(alpha = (b.dim + 0.15f).coerceAtMost(0.85f)),
                                    )
                                )
                            )
                    )
                }
            }
        }
        // Vertical: carátula arriba y controles abajo.
        // Horizontal (acostado): carátula a la izquierda y controles a la derecha.
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val landscape = maxWidth > maxHeight
            if (landscape) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .padding(start = 28.dp, end = 20.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                    ) {
                        SheetHandle(dragToClose, close)
                        ArtPanel(
                            vm, lib, state, art, song?.album, showQueue, showLyrics, song, sharedScope, visibilityScope, dragToClose,
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.width(32.dp))
                    Column(
                        Modifier
                            .weight(0.54f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        PlayerInfo(vm, song, state, showQueue, showLyrics, compact = true, onToggleQueue = toggleQueue, onToggleLyrics = toggleLyrics)
                    }
                }
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                ) {
                    SheetHandle(dragToClose, close)
                    ArtPanel(
                        vm, lib, state, art, song?.album, showQueue, showLyrics, song, sharedScope, visibilityScope, dragToClose,
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                    )
                    Spacer(Modifier.height(22.dp))
                    PlayerInfo(vm, song, state, showQueue, showLyrics, compact = false, onToggleQueue = toggleQueue, onToggleLyrics = toggleLyrics)
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

/** Asa superior: tócala o arrastra hacia abajo para cerrar el reproductor. */
@Composable
private fun SheetHandle(dragToClose: Modifier, onClose: () -> Unit) {
    Box(
        dragToClose
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            )
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(width = 40.dp, height = 5.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.45f))
        )
    }
}

/** La carátula (con el gesto para cambiar de canción) o la cola "A continuación". */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ArtPanel(
    vm: MainViewModel,
    lib: Library,
    state: PlayerState,
    art: Any?,
    seed: String?,
    showQueue: Boolean,
    showLyrics: Boolean,
    song: Song?,
    sharedScope: SharedTransitionScope,
    visibilityScope: AnimatedVisibilityScope,
    dragToClose: Modifier,
    modifier: Modifier,
) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    // Sombra con el color de la carátula
    val glow = rememberArtGlow(art)
    Box(
        modifier.then(if (showQueue || showLyrics) Modifier else dragToClose),
        contentAlignment = Alignment.Center,
    ) {
        if (showLyrics) {
            LyricsPanel(vm, song, state)
        } else if (showQueue) {
            QueuePanel(vm, lib, state)
        } else {
            val scale by animateFloatAsState(
                if (state.isPlaying) 1f else 0.8f,
                spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow),
                label = "artScale",
            )
            val sharedArt = with(sharedScope) {
                Modifier.sharedElement(
                    rememberSharedContentState(key = NOW_PLAYING_ART_KEY),
                    visibilityScope,
                )
            }
            // Deslizar la carátula a la izquierda/derecha para cambiar de canción
            val swipe = remember { Animatable(0f) }
            val canNext by rememberUpdatedState(state.hasNext)
            val canPrev by rememberUpdatedState(state.hasPrevious)
            val swipeGesture = Modifier.pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val width = size.width.toFloat()
                        scope.launch {
                            val v = swipe.value
                            val goNext = v < -width * 0.22f && canNext
                            val goPrev = v > width * 0.22f && canPrev
                            if (goNext || goPrev) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                swipe.animateTo(if (goNext) -width * 1.15f else width * 1.15f, tween(150))
                                if (goNext) vm.player.nextTrack() else vm.player.previousTrack()
                                swipe.snapTo(if (goNext) width * 0.5f else -width * 0.5f)
                                swipe.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 420f))
                            } else {
                                swipe.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 500f))
                            }
                        }
                    },
                    onDragCancel = { scope.launch { swipe.animateTo(0f, spring()) } },
                    onHorizontalDrag = { change, amount ->
                        change.consume()
                        // Si no hay canción en esa dirección, el gesto opone resistencia
                        val blocked = (amount < 0 && !canNext && swipe.value <= 0f) ||
                            (amount > 0 && !canPrev && swipe.value >= 0f)
                        val step = if (blocked) amount * 0.25f else amount
                        scope.launch { swipe.snapTo(swipe.value + step) }
                    },
                )
            }
            Artwork(
                art,
                sharedArt
                    // Se ajusta al espacio disponible: nunca se sale ni tapa los controles
                    .aspectRatio(1f, matchHeightConstraintsFirst = true)
                    .then(swipeGesture)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = swipe.value
                        alpha = if (size.width > 0f) {
                            (1f - abs(swipe.value) / size.width * 0.9f).coerceIn(0.15f, 1f)
                        } else {
                            1f
                        }
                    }
                    .shadow(
                        if (state.isPlaying) 30.dp else 14.dp,
                        RoundedCornerShape(12.dp),
                        ambientColor = glow,
                        spotColor = glow,
                    ),
                corner = 12.dp,
                seed = seed,
            )
        }
    }
}

/** Título, barra de progreso, controles y botones de letra y cola. */
@Composable
private fun PlayerInfo(
    vm: MainViewModel,
    song: Song?,
    state: PlayerState,
    showQueue: Boolean,
    showLyrics: Boolean,
    compact: Boolean,
    onToggleQueue: () -> Unit,
    onToggleLyrics: () -> Unit,
) {
    Column {
        // Tarjeta de vidrio (Liquid Glass): mismas medidas que la pantalla de bloqueo de Calma
        GlassCard {
            TitleRow(vm, song, state)
            Spacer(Modifier.height(if (compact) 8.dp else 12.dp))
            ProgressSection(vm, state)
            Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
            Controls(vm, state)
        }
        Spacer(Modifier.height(if (compact) 2.dp else 10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onToggleLyrics) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (showLyrics) Color.White.copy(alpha = 0.25f) else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(SonoraIcons.Lyrics, contentDescription = "Letra", tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }
            IconButton(onClick = onToggleQueue) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (showQueue) Color.White.copy(alpha = 0.25f) else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "A continuación",
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

/**
 * Tarjeta de vidrio estilo Liquid Glass. Como el fondo del reproductor ya es la carátula
 * difuminada, basta un relleno translúcido, un brillo arriba y un borde fino para lograr
 * el efecto, sin desenfoque en tiempo real (que Android 11 no soporta).
 */
@Composable
private fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.12f))
            .background(
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.14f),
                    0.5f to Color.Transparent,
                )
            )
            .border(0.8.dp, Color.White.copy(alpha = 0.2f), shape)
            .padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 14.dp),
        content = content,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TitleRow(vm: MainViewModel, song: Song?, state: PlayerState) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Espacio del mismo ancho que el botón ⋯ para que el título quede centrado
        Spacer(Modifier.width(32.dp))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                song?.title ?: state.title,
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.basicMarquee(initialDelayMillis = 2500),
            )
            Text(
                song?.artist ?: state.artist,
                color = White60,
                fontSize = 17.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
        Box(Modifier.width(32.dp), contentAlignment = Alignment.Center) {
        if (song != null) {
            var open by remember { mutableStateOf(false) }
            Box {
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable { open = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.MoreHoriz, "Opciones", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    SongMenuItems(vm, song, { open = false })
                }
            }
        }
        }
    }
}

@Composable
private fun ProgressSection(vm: MainViewModel, state: PlayerState) {
    var position by remember { mutableLongStateOf(vm.player.positionMs) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }

    LaunchedEffect(state.isPlaying, state.currentId) {
        while (true) {
            position = vm.player.positionMs
            if (!state.isPlaying) break
            delay(250)
        }
    }

    val duration = state.durationMs.coerceAtLeast(1L)
    val fraction = dragFraction ?: (position.toFloat() / duration).coerceIn(0f, 1f)
    val shown = (fraction * duration).toLong()

    // Tiempo actual — barra — tiempo restante, en una sola fila
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            formatTime(shown),
            color = White55,
            style = TimeStyle,
            modifier = Modifier.widthIn(min = 34.dp),
        )
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            ThinSlider(
                fraction = fraction,
                playing = state.isPlaying,
                onDrag = { dragFraction = it },
                onRelease = { f ->
                    val target = (f * duration).toLong()
                    vm.player.seekTo(target)
                    position = target
                    dragFraction = null
                },
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            "\u2212" + formatTime(state.durationMs - shown),
            color = White55,
            style = TimeStyle,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 38.dp),
        )
    }
}

/**
 * Barra de progreso delgada, sin "bolita", que se ensancha al arrastrarla.
 * Mientras suena la música, un destello de luz recorre la parte reproducida
 * ("pulso de brillo"); al pausar se desvanece suavemente.
 */
@Composable
private fun ThinSlider(
    fraction: Float,
    playing: Boolean,
    onDrag: (Float) -> Unit,
    onRelease: (Float) -> Unit,
) {
    var active by remember { mutableStateOf(false) }
    var last by remember { mutableFloatStateOf(0f) }
    val height by animateDpAsState(if (active) 10.dp else 6.dp, label = "barHeight")
    val drag by rememberUpdatedState(onDrag)
    val release by rememberUpdatedState(onRelease)
    val view = LocalView.current

    // Posición del destello (0 = inicio, 1 = final de la parte reproducida).
    // Solo se anima mientras hay música: en pausa no consume batería.
    val shine = remember { Animatable(-0.3f) }
    LaunchedEffect(playing) {
        while (playing) {
            shine.snapTo(-0.3f)
            shine.animateTo(1.3f, tween(durationMillis = 2400, easing = LinearEasing))
            delay(1200)
        }
    }
    val shineAlpha by animateFloatAsState(
        if (playing && !active) 1f else 0f,
        tween(600),
        label = "shineAlpha",
    )

    Box(
        Modifier
            .fillMaxWidth()
            .height(30.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { o ->
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        active = true
                        last = (o.x / size.width).coerceIn(0f, 1f)
                        drag(last)
                    },
                    onDragEnd = { active = false; release(last) },
                    onDragCancel = { active = false; release(last) },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val next = (change.position.x / size.width).coerceIn(0f, 1f)
                        // Pequeña vibración al llegar al inicio o al final de la barra
                        if ((next == 0f || next == 1f) && next != last) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                        last = next
                        drag(last)
                    },
                )
            }
            .pointerInput(Unit) {
                detectTapGestures { o -> release((o.x / size.width).coerceIn(0f, 1f)) }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(height)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.2f))
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .background(Color.White.copy(alpha = if (active) 1f else 0.75f))
                    .drawWithContent {
                        drawContent()
                        // Se lee aquí (fase de dibujo) para no recomponer la pantalla en cada cuadro
                        val a = shineAlpha
                        if (a > 0.01f && size.width > 4f) {
                            val glow = 80.dp.toPx()
                            val cx = shine.value * size.width
                            drawRect(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0f),
                                        Color.White.copy(alpha = 0.95f * a),
                                        Color.White.copy(alpha = 0f),
                                    ),
                                    startX = cx - glow / 2f,
                                    endX = cx + glow / 2f,
                                )
                            )
                        }
                    }
            )
        }
    }
}

@Composable
private fun Controls(vm: MainViewModel, state: PlayerState) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SmallToggle(SonoraIcons.Shuffle, state.shuffle, "Aleatorio") { vm.player.toggleShuffle() }
        BigControl(SonoraIcons.Previous, 34.dp, "Anterior") { vm.player.previous() }
        PlayPauseControl(state.isPlaying) { vm.player.toggle() }
        BigControl(SonoraIcons.Next, 34.dp, "Siguiente") { vm.player.next() }
        SmallToggle(
            if (state.repeatMode == Player.REPEAT_MODE_ONE) SonoraIcons.RepeatOne else SonoraIcons.Repeat,
            state.repeatMode != Player.REPEAT_MODE_OFF,
            "Repetir",
        ) { vm.player.cycleRepeat() }
    }
}

/** Al presionar, el botón se encoge y regresa con un pequeño rebote, como en el iPhone. */
@Composable
private fun Modifier.bounceClick(pressedScale: Float = 0.8f, onClick: () -> Unit): Modifier {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = remember { Animatable(1f) }
    LaunchedEffect(pressed) {
        if (pressed) {
            scale.animateTo(pressedScale, spring(stiffness = 1500f))
        } else {
            scale.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = 450f))
        }
    }
    return this
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
        .clickable(interactionSource = interaction, indication = null) {
            // Vibración ligera (respeta el ajuste de "vibrar al tocar" del teléfono)
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            onClick()
        }
}

@Composable
private fun BigControl(icon: ImageVector, size: Dp, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(size + 20.dp)
            .bounceClick(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(size))
    }
}

/** Play/pausa: el ícono se transforma con una animación en lugar de cambiar de golpe. */
@Composable
private fun PlayPauseControl(isPlaying: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(72.dp)
            .bounceClick(pressedScale = 0.78f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = isPlaying,
            transitionSpec = {
                (scaleIn(tween(220), initialScale = 0.5f) + fadeIn(tween(160))) togetherWith
                    (scaleOut(tween(180), targetScale = 0.5f) + fadeOut(tween(120)))
            },
            label = "playPause",
        ) { playing ->
            Icon(
                if (playing) SonoraIcons.Pause else SonoraIcons.Play,
                contentDescription = if (playing) "Pausa" else "Reproducir",
                tint = Color.White,
                modifier = Modifier.size(44.dp),
            )
        }
    }
}

@Composable
private fun SmallToggle(icon: ImageVector, on: Boolean, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .bounceClick(pressedScale = 0.85f, onClick = onClick)
            .clip(RoundedCornerShape(8.dp))
            .background(if (on) Color.White.copy(alpha = 0.25f) else Color.Transparent),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (on) Color.White else White60,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun QueuePanel(vm: MainViewModel, lib: Library, state: PlayerState) {
    Column(Modifier.fillMaxSize()) {
        Text(
            "A continuación",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(vertical = 8.dp),
        )
        if (state.upcoming.isEmpty()) {
            Text("No hay más canciones en la cola.", color = White60, fontSize = 15.sp)
        }
        LazyColumn(Modifier.weight(1f)) {
            items(state.upcoming, key = { it.index }) { entry ->
                val s = lib.byId[entry.songId] ?: return@items
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { vm.player.skipTo(entry.index) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Artwork(s.art, Modifier.size(44.dp), corner = 5.dp, seed = s.album)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.title, color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(s.artist, color = White60, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
