package com.sggg5.wereadvr

import android.content.Intent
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.dsl.*
import com.pico.spatial.ui.platform.containers.openStage
import kotlinx.coroutines.launch

private val ink = Color(0xFF34271F)
private val paper = Color(0xFFF5EBD7)
private val wood = Color(0xFF684632)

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
    DefaultWindowContainer { PicoTheme { Reader() } }
    Stage(id = "reading-room", immersion = Immersion(default = 65, min = 0, max = 100)) {
        PicoTheme { Row(Modifier.fillMaxSize()) { LibraryScene(Modifier.weight(1f).fillMaxHeight()); Box(Modifier.weight(1f)) { Reader() } } }
    }
}

@Composable
private fun Reader() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("reader", 0) }
    val scope = rememberCoroutineScope()
    var page by remember { mutableIntStateOf(prefs.getInt("page", 0).coerceIn(0, pages.size - 2)) }
    var font by remember { mutableIntStateOf(prefs.getInt("font", 21).coerceIn(17, 29)) }
    var opened by remember { mutableStateOf(false) }
    fun move(value: Int) { page = value.coerceIn(0, pages.size - 2); prefs.edit().putInt("page", page).apply() }
    Column(Modifier.fillMaxSize().background(paper).padding(32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("灯下书房", color = ink, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text(if (opened) "林间来信 · ${page + 1} / ${pages.size}" else "本地书架", color = wood, fontSize = 17.sp)
        }
        if (!opened) {
            Action("进入空间书房") { scope.launch { context.openStage("reading-room") } }
            Action("微信读书官方网页 · 三体全集") { context.startActivity(Intent(context, ReadingActivity::class.java).putExtra("mode", "web").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            Action("打开本地 TXT / EPUB") { context.startActivity(Intent(context, ReadingActivity::class.java).putExtra("mode", "local").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            Text("一本为这个空间写的短篇故事", color = wood, fontSize = 18.sp)
            Action("林间来信  ·  原创短篇\n继续阅读  ${page + 1} / ${pages.size}") { opened = true }
            Text("使用射线或手势选择书籍。阅读位置保存在本机。", color = wood, fontSize = 16.sp)
        } else {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFFAEE)).padding(24.dp)) {
                    Text("林间来信", color = wood, fontSize = 15.sp)
                    Spacer(Modifier.height(16.dp))
                    Text(pages[page], color = ink, fontSize = font.sp)
                }
                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFFAEE)).padding(24.dp)) {
                    Text("${page + 1} / ${pages.size}", color = wood, fontSize = 15.sp)
                    Spacer(Modifier.height(16.dp))
                    Text(if (page < pages.lastIndex) pages[page + 1] else "感谢阅读。", color = ink, fontSize = font.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Action("书架") { opened = false }
                Action("上一页") { move(page - 2) }
                Action("下一页") { move(page + 2) }
                Action("A−") { font = (font - 1).coerceAtLeast(17); prefs.edit().putInt("font", font).apply() }
                Action("A+") { font = (font + 1).coerceAtMost(29); prefs.edit().putInt("font", font).apply() }
            }
        }
    }
}

@Composable
private fun Action(label: String, onClick: () -> Unit) {
    Text(label, modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(wood).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp), color = Color.White, fontSize = 16.sp)
}





