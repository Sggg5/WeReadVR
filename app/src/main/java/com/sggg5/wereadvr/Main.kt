package com.sggg5.wereadvr

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer
import com.pico.spatial.ui.foundation.dsl.Immersion
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.dsl.Stage

private val Ink = Color(0xFF17212B)
private val Paper = Color(0xFFF3EBDD)
private val Gold = Color(0xFFC69A58)
private val Muted = Color(0xFF8A8175)

fun mainApp(scope: SpatialAppScope) = with(scope) {
    DefaultWindowContainer {
        PicoTheme {
            LibraryHome()
        }
    }
    Stage(
        id = "reading-room",
        immersion = Immersion(default = 65, min = 0, max = 100)
    ) {
        PicoTheme {
            ReadingRoom()
        }
    }
}

@Composable
private fun LibraryHome() {
    var selected by remember { mutableStateOf("三体") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .padding(horizontal = 48.dp, vertical = 36.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("WeRead VR", color = Ink, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Text("把阅读带进空间", color = Muted, fontSize = 16.sp)
            }
            Text("空间书房  /  V0.1.0", color = Muted, fontSize = 14.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text("我的书架", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            BookTile("三体", "刘慈欣", "科幻 · 经典", selected == "三体") { selected = "三体" }
            BookTile("人类简史", "尤瓦尔·赫拉利", "历史 · 思想", selected == "人类简史") { selected = "人类简史" }
            BookTile("乡土中国", "费孝通", "社会学 · 中国", selected == "乡土中国") { selected = "乡土中国" }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.72f))
                .padding(20.dp)
        ) {
            Text("当前选中：$selected", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text("第一版为交互原型，书籍为内置演示数据。微信读书账号授权与正式内容接入将在后续版本实现。", color = Muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun BookTile(title: String, author: String, category: String, active: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(220.dp)
            .height(220.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) Color(0xFFE5D1AD) else Color.White)
            .clickable(onClick = onClick)
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(category, color = Muted, fontSize = 12.sp)
        Column {
            Text(title, color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text(author, color = Muted, fontSize = 14.sp)
        }
        Text(if (active) "已选中  ·  点击切换" else "选择这本书", color = Gold, fontSize = 13.sp)
    }
}

@Composable
private fun ReadingRoom() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF18232D))
            .padding(40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("WE READ · SPATIAL LIBRARY", color = Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))
        Text("欢迎来到你的空间书房", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text("这里将成为可拿起、翻阅和沉浸阅读的 3D 图书空间。", color = Color(0xFFD2D9DE), fontSize = 16.sp)
        Spacer(Modifier.height(28.dp))
        Text("V0.1 · Stage 场景已接入", color = Gold, fontSize = 14.sp)
    }
}
