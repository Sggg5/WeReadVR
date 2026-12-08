package com.sggg5.wereadvr

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import com.sggg5.wereadvr.platform.importedBook
import com.sggg5.wereadvr.platform.ReadingActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import com.pico.spatial.core.ecs.AttachmentPanelComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter
import com.pico.spatial.ui.platform.containers.WindowContainerScope
import kotlinx.coroutines.launch

private val ink = Color(0xFFF3E9D5)
private val paper = Color(0xFF192D27)
private val wood = Color(0xFF304B40)

// Original short story written for this prototype; no third-party book content is bundled.
private val pages = listOf(
    "雨停的时候，林间的小站亮起了第一盏灯。守站人把窗推开，闻到潮湿的木头和远处泥土的气息。今天没有列车，却有一封没有署名的信，安静地躺在门边。",
    "信封里只有一张地图。地图上没有道路，只有一串细小的星号，从车站通向山后的湖。纸的背面写着：请替我看看，湖边的灯是否还亮着。",
    "守站人拿起外套出发。林间的路被雨洗得发亮，脚下的落叶柔软而安静。他走过石桥，听见水从桥洞里流过去，像有人在低声念一本很长的书。",
    "天色渐暗时，湖出现在树木之间。岸边果然有一座小屋，屋檐下悬着一盏旧灯。灯已经熄灭，玻璃上却没有灰，仿佛每天都有人仔细擦拭。",
    "他敲了敲门。开门的是一位白发老人，她认出那张地图，笑着说，这是许多年前她寄给朋友的一次邀请。朋友离开了山谷，但两人约定，只要灯亮着，便总能找到回来的路。",
    "守站人修好了灯的开关。暖光落在湖面上，像一条缓慢铺开的金色小径。老人把一杯热茶递给他，说有时一盏灯等待的并不是某个人，而是一个愿意停下来的人。",
    "回程时，夜空已经晴朗。守站人在地图上添了一条真正的路，又在小站的窗边留下一盏灯。后来，路过的人总能看见它，也总有人愿意讲起湖边的小屋。",
    "多年以后，车站依然安静。地图被装进木框，挂在售票窗旁。每当雨后有人问起那串星号，守站人就会说：沿着它走，你会找到一盏为旅人留着的灯。\n\n—— 完 ——"
)

// Subset of the fields documented by the official Agent Gateway, without credentials or network calls.
data class GatewayBook(val bookId: String, val title: String, val author: String, val cover: String? = null, val readerLink: String? = null)
data class GatewayChapter(val chapterUid: Long, val title: String)
data class GatewayProgressBook(val chapterUid: Long?, val chapterOffset: Long?, val progress: Int, val updateTime: Long?)
data class GatewayProgress(val bookId: String, val book: GatewayProgressBook, val timestamp: Long?)


fun mainApp(scope: SpatialAppScope) = with(scope) {
    DefaultWindowContainer { PicoTheme { DesktopLibrary() } }
}

@Composable
private fun WindowContainerScope.DesktopLibrary() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("reader", 0) }
    val scope = rememberCoroutineScope()
    val converter = LocalPhysicalLengthConverter.current
    val density = LocalDensity.current
    val imported by importedBook.collectAsState()
    var selected by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(imported) { if (imported != null) selected = true }
    val local = imported.takeIf { selected == true }
    val title = local?.title ?: "林间来信"
    val bookPages = local?.pages ?: pages
    val progressKey = local?.let { "spread:" + it.id } ?: "page"
    var page by remember(progressKey) {
        mutableIntStateOf(prefs.getInt(progressKey, 0).coerceIn(0, bookPages.lastIndex) / 2 * 2)
    }
    var font by remember { mutableIntStateOf(prefs.getInt("font", 21).coerceIn(17, 29)) }
    val turn = remember { Animatable(0f) }
    var handFraction by remember { mutableFloatStateOf(0f) }
    var handTurning by remember { mutableStateOf(false) }
    val fraction = if (handTurning) handFraction else turn.value
    var direction by remember { mutableIntStateOf(0) }
    val scene = remember { LibraryGeometry() }
    val book = remember { BookMesh() }

    DisposableEffect(scene, book) {
        onDispose {
            book.close()
            scene.close()
        }
    }

    fun changeFont(delta: Int) {
        font = (font + delta).coerceIn(17, 29)
        prefs.edit().putInt("font", font).apply()
    }

    fun canTurn(delta: Int) = selected != null && page + delta * 2 in bookPages.indices

    fun settleTurn(commit: Boolean, from: Float) {
        val target = page + direction * 2
        scope.launch {
            try {
                turn.snapTo(from)
                handTurning = false
                turn.animateTo(if (commit) 1f else 0f, tween(240))
                if (commit) {
                    page = target
                    prefs.edit().putInt(progressKey, target).apply()
                }
            } finally {
                direction = 0
                handTurning = false
                handFraction = 0f
                turn.snapTo(0f)
            }
        }
    }

    fun move(delta: Int) {
        if (direction != 0 || !canTurn(delta)) return
        direction = delta
        settleTurn(commit = true, from = 0f)
    }

    val openShelfBook = rememberUpdatedState<(Entity, Vector3?) -> Unit> { entity, position ->
        scene.resetBook(entity)
        if (direction == 0) {
            if (position == null) book.placeAt() else book.placeAt(position)
            selected = imported != null && scene.isLocalBook(entity)
        }
    }
    val turnPage = rememberUpdatedState<(Int) -> Unit> { move(it) }
    val dragPage = rememberUpdatedState<(Int, Float) -> Boolean> { delta, dx ->
        if (direction == 0 && canTurn(delta)) {
            handTurning = true
            direction = delta
        }
        if (handTurning && direction == delta) {
            handFraction = (handFraction - delta * dx / 0.245f).coerceIn(0f, 1f)
            true
        } else false
    }
    val releasePage = rememberUpdatedState<(Boolean) -> Unit> { cancelled ->
        if (handTurning) settleTurn(!cancelled && handFraction >= 0.48f, handFraction)
    }
    fun dp(metres: Float) = converter.lengthToDp(metres, LengthUnit.Meters)

    SpatialView(
        modifier = Modifier.windowConstraints(width = dp(1.50f), height = dp(1.02f), depth = dp(0.84f))
            .fillMaxSize()
            .pointerInput(scene, book) {
                detectSpatialTapGesture(context, TargetEntity.any { scene.isBook(it) || book.isPage(it) }) { tap ->
                    val target = tap.targetEntity ?: return@detectSpatialTapGesture
                    if (book.isPage(target)) turnPage.value(book.directionFor(target))
                    else openShelfBook.value(target, null)
                }
            }
            .pointerInput(book, density, converter) {
                detectSpatialDragGesture(context, targetedToEntity = TargetEntity.hit(book.spineHit)) { drag ->
                    fun metres(px: Float) = with(density) { converter.dpToLength(px.toDp(), LengthUnit.Meters) }
                    val delta = drag.dragAmount
                    book.carry(Vector3(metres(delta.x), metres(-delta.y), metres(delta.z)))
                }
            }
            .pointerInput(scene, book, density, converter) {
                var held: Entity? = null
                fun release(cancelled: Boolean) {
                    val target = held
                    held = null
                    when {
                        target == null -> Unit
                        scene.isBook(target) -> {
                            val position = scene.positionOf(target)
                            if (cancelled || position == null) scene.resetBook(target)
                            else openShelfBook.value(target, position)
                        }
                        book.isPage(target) -> releasePage.value(cancelled)
                    }
                }
                detectSpatialDragGesture(
                    context,
                    targetedToEntity = TargetEntity.any {
                        scene.isBook(it) || book.isPage(it)
                    },
                    onDragEnd = { release(false) },
                    onDragCancel = { release(true) },
                ) { drag ->
                    val target = held ?: drag.targetEntity ?: return@detectSpatialDragGesture
                    fun metres(px: Float) = with(density) { converter.dpToLength(px.toDp(), LengthUnit.Meters) }
                    val delta = drag.dragAmount
                    val movement = Vector3(metres(delta.x), metres(-delta.y), metres(delta.z))
                    when {
                        scene.isBook(target) -> {
                            held = target
                            scene.dragBook(target, movement)
                        }

                        book.isPage(target) -> {
                            if (dragPage.value(book.directionFor(target), movement.x)) held = target
                        }
                    }
                }
            },
        initial = { content, _ ->
            content.addEntity(scene.root)
            content.addEntity(book.root)
        },
        update = { content, attachments ->
            val reading = selected != null
            if (reading) book.show(title, bookPages, page, font, direction, fraction)
            book.root.enabled = reading
            attachments.entity("library-controls")?.let { panel ->
                panel.components[TransformComponent::class.java]?.setPosition(Vector3(0.02f, -0.39f, 0.35f))
                if (panel !in content.entities) content.addEntity(panel)
            }
        },
        attachments = {
            AttachmentPanel("library-controls", alignment = AttachmentPanelComponent.Alignment.CENTER) {
                Row(
                    Modifier.clip(RoundedCornerShape(18.dp)).background(paper).padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    if (selected == null) {
                        Action("林间来信") { book.placeAt(); selected = false }
                        imported?.let { Action("本地书") { book.placeAt(); selected = true } }
                        Action("导入 TXT / EPUB") { launchReadingActivity(context, "local") }
                        Action("微信读书网页") { launchReadingActivity(context, "web") }
                    } else {
                        Action("收起书本") { if (direction == 0) selected = null }
                        if (page > 0) Action("‹") { move(-1) }
                        Text("${page + 1}–${minOf(page + 2, bookPages.size)} / ${bookPages.size}", color = Color(0xFFE4BC7B), fontSize = 14.sp)
                        if (page + 2 < bookPages.size) Action("›") { move(1) }
                        Action("A−") { changeFont(-1) }
                        Action("A+") { changeFont(1) }
                    }
                }
            }
        },
    )
}

private fun launchReadingActivity(context: android.content.Context, mode: String) {
    context.startActivity(
        Intent(context, ReadingActivity::class.java).putExtra("mode", mode).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

@Composable
private fun Action(label: String, onClick: () -> Unit) {
    Text(
        label,
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(wood).clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        color = ink,
        fontSize = 14.sp,
    )
}
