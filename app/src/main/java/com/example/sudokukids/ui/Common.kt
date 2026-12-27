package com.example.sudokukids.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.sudokukids.Record
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sudokukids.Feedback
import com.example.sudokukids.Prefs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

val Ink = Color(0xFF37474F)
val Blue = Color(0xFF2F8CF5)

class AppEnv(context: Context) {
    val prefs = Prefs(context)
    val fb = Feedback(context)
    var sound by mutableStateOf(prefs.sound)
    var vibrate by mutableStateOf(prefs.vibrate)

    init {
        fb.sound = sound
        fb.vibrate = vibrate
    }

    fun toggleSound() { sound = !sound; prefs.sound = sound; fb.sound = sound; fb.click() }
    fun toggleVibrate() { vibrate = !vibrate; prefs.vibrate = vibrate; fb.vibrate = vibrate; fb.click() }
}

class Summary(val score: Int, val rec: Int, val best: Int)

fun fmtTime(sec: Int): String = "%02d:%02d".format(sec / 60, sec % 60)

@Composable
private fun Chip(label: String, onClick: () -> Unit) {
    Text(
        label, fontSize = 18.sp,
        modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.65f))
            .clickable { onClick() }.padding(8.dp)
    )
}

@Composable
fun ToggleChips(env: AppEnv) {
    Chip(if (env.sound) "🔊" else "🔇") { env.toggleSound() }
    Spacer(Modifier.width(6.dp))
    Chip(if (env.vibrate) "📳" else "📴") { env.toggleVibrate() }
}

@Composable
fun TopBar(title: String, backText: String, onBack: () -> Unit, env: AppEnv) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "‹ $backText", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp,
            modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.7f))
                .clickable { onBack() }.padding(horizontal = 12.dp, vertical = 8.dp)
        )
        Text(
            title, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, color = Ink,
            fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1
        )
        ToggleChips(env)
    }
}

@Composable
fun BigButton(
    text: String, modifier: Modifier = Modifier, color: Color = Blue,
    height: Dp = 54.dp, onClick: () -> Unit
) {
    Box(
        modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(height / 2))
            .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.88f), color)))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

/** 自绘对话框(不使用 Dialog 窗口)，这样礼花可以画在它上面。 */
@Composable
fun Modal(content: @Composable ColumnScope.() -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color(0x99000000)).pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.padding(28.dp).clip(RoundedCornerShape(24.dp)).background(Color.White).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally, content = content
        )
    }
}

@Composable
fun Loading(text: String) {
    Box(Modifier.fillMaxSize().background(Color(0xFFEAF6FD)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Blue)
            Spacer(Modifier.height(12.dp))
            Text(text, color = Ink)
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 12.sp, color = Color(0xFF90A4AE))
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
}

/** 计时器与答题卡；onPause 不为空时显示暂停按钮(比赛模式不传，不可暂停) */
@Composable
fun StatsCard(seconds: Int, filled: Int, total: Int, errors: Int, onPause: (() -> Unit)? = null) {
    Row(
        Modifier.padding(horizontal = 12.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(Color.White).padding(12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically
    ) {
        Stat("⏱ 用时", fmtTime(seconds))
        Stat("答题卡", "$filled/$total")
        Stat("错误", "$errors")
        if (onPause != null) {
            Text(
                "⏸ 暂停", color = Color(0xFFEF6C00), fontWeight = FontWeight.Bold, fontSize = 14.sp,
                modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFF3E0))
                    .clickable { onPause() }.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun SmallChip(text: String, fg: Color, bg: Color, onClick: () -> Unit) {
    Text(
        text, color = fg, fontWeight = FontWeight.Bold, fontSize = 14.sp,
        modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(bg)
            .clickable { onClick() }.padding(horizontal = 12.dp, vertical = 8.dp)
    )
}

/** 题目信息 + 成绩按钮 + 重置按钮(重置在右，成绩在它左边) */
@Composable
fun InfoRow(title: String, subtitle: String, onScores: () -> Unit, onReset: () -> Unit) {
    Row(Modifier.padding(horizontal = 14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink, maxLines = 1)
            Text(subtitle, fontSize = 12.sp, color = Color(0xFF78909C), maxLines = 2)
        }
        SmallChip("🏅 成绩", Color(0xFFEF6C00), Color.White, onScores)
        Spacer(Modifier.width(8.dp))
        SmallChip("↻ 重置", Blue, Color.White, onReset)
    }
}

/** 需要二次确认的操作 */
class Pending(val title: String, val body: String, val ok: String, val action: () -> Unit)

fun resetPending(onOk: () -> Unit) =
    Pending("重置棋盘", "确定要重置吗？已填的数字和草稿都会清空（计时不会重置）。", "确定重置", onOk)

fun draftPending(gs: GameState) = Pending(
    "切换草稿模式",
    if (gs.noteMode) "确定要退出草稿模式吗？" else "确定要进入草稿模式吗？进入后点数字会记成小笔记，不会真的填入。",
    "确定"
) { gs.noteMode = !gs.noteMode }

@Composable
fun ConfirmHost(p: Pending?, onDismiss: () -> Unit) {
    if (p == null) return
    Modal {
        Text(p.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(10.dp))
        Text(p.body, fontSize = 16.sp, color = Ink, textAlign = TextAlign.Center)
        Spacer(Modifier.height(18.dp))
        BigButton(p.ok) { p.action(); onDismiss() }
        Spacer(Modifier.height(10.dp))
        BigButton("取消", color = Color(0xFF90A4AE)) { onDismiss() }
    }
}

/** 暂停：整屏不透明遮住棋盘，无法偷看题目 */
@Composable
fun PauseOverlay(exitText: String, onResume: () -> Unit, onExit: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color(0xFFEAF6FD)).pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("⏸", fontSize = 64.sp)
            Text("已暂停", fontSize = 30.sp, fontWeight = FontWeight.Black, color = Ink)
            Spacer(Modifier.height(8.dp))
            Text("题目已隐藏，计时已停止。\n休息一下，准备好了就继续吧！", color = Ink, fontSize = 15.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
            BigButton("▶ 继续答题") { onResume() }
            Spacer(Modifier.height(10.dp))
            BigButton(exitText, color = Color(0xFF90A4AE)) { onExit() }
        }
    }
}

/** 历史成绩：按分数从高到低，显示用时、错误次数和达成的日期时间 */
@Composable
fun ScoreModal(title: String, records: List<Record>, onClose: () -> Unit) {
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    val sorted = remember(records) {
        records.sortedWith(compareByDescending<Record> { it.score }.thenByDescending { it.time }).take(20)
    }
    Modal {
        Text("🏅 $title · 历史成绩", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFFEF6C00))
        Spacer(Modifier.height(10.dp))
        if (sorted.isEmpty()) {
            Text("还没有成绩记录，快去挑战吧！", color = Ink, fontSize = 15.sp)
        } else {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 340.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sorted.forEachIndexed { i, r ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (i == 0) Color(0xFFFFF3E0) else Color(0xFFF5F7FA)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (i == 0) "🏆" else "${i + 1}", modifier = Modifier.width(34.dp), fontWeight = FontWeight.Bold, color = Ink)
                        Column(Modifier.weight(1f)) {
                            Text("${r.score} 分", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Blue)
                            Text("用时 ${fmtTime(r.seconds)} · 错误 ${r.errors} 次", fontSize = 12.sp, color = Color(0xFF78909C))
                        }
                        Text(fmt.format(Date(r.time)), fontSize = 12.sp, color = Color(0xFF78909C))
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("共 ${records.size} 条记录（最多保留最近 50 条）", fontSize = 11.sp, color = Color(0xFF90A4AE))
        }
        Spacer(Modifier.height(14.dp))
        BigButton("关闭", color = Color(0xFF90A4AE)) { onClose() }
    }
}

// ───────────────────────── 礼花 ─────────────────────────

private class Part(
    val birth: Float, val ox: Float, val oy: Float, val vx: Float, val vy: Float,
    val color: Color, val size: Float, val rot: Float, val spin: Float, val round: Boolean
)

private val ConfettiColors = listOf(
    0xFFFF5252, 0xFFFFC107, 0xFF4CAF50, 0xFF29B6F6, 0xFFAB47BC, 0xFFFF7043, 0xFFEC407A
).map { Color(it) }

private fun makeParts(grand: Boolean, duration: Float): List<Part> {
    val rnd = Random(System.nanoTime())
    val list = ArrayList<Part>()
    val bursts = if (grand) 7 else 3
    val per = if (grand) 55 else 45
    for (b in 0 until bursts) {
        val birth = duration * 0.4f * b / (bursts - 1)
        val ox = 0.15f + 0.7f * rnd.nextFloat()
        val oy = 0.2f + 0.3f * rnd.nextFloat()
        repeat(per) {
            val a = rnd.nextFloat() * 6.2832f
            val sp = 250f + rnd.nextFloat() * 750f
            list.add(
                Part(
                    birth, ox, oy, cos(a) * sp, sin(a) * sp - 200f,
                    ConfettiColors[rnd.nextInt(ConfettiColors.size)], 8f + rnd.nextFloat() * 12f,
                    rnd.nextFloat() * 360f, (rnd.nextFloat() - 0.5f) * 720f, rnd.nextBoolean()
                )
            )
        }
    }
    if (grand) { // 两侧礼炮
        repeat(100) {
            val left = it % 2 == 0
            list.add(
                Part(
                    rnd.nextFloat() * 1200f, if (left) 0f else 1f, 0.9f,
                    (if (left) 1f else -1f) * (300f + rnd.nextFloat() * 600f), -(900f + rnd.nextFloat() * 900f),
                    ConfettiColors[rnd.nextInt(ConfettiColors.size)], 8f + rnd.nextFloat() * 12f,
                    rnd.nextFloat() * 360f, (rnd.nextFloat() - 0.5f) * 720f, rnd.nextBoolean()
                )
            )
        }
    }
    return list
}

/** Canvas 粒子礼花：扩散 → 下落 → 淡出。普通 2 秒；grand=true 为比赛成功版，3 秒、更多粒子。 */
@Composable
fun Confetti(grand: Boolean, runKey: Any) {
    val duration = if (grand) 3000f else 2000f
    val parts = remember(runKey) { makeParts(grand, duration) }
    var t by remember(runKey) { mutableFloatStateOf(0f) }
    LaunchedEffect(runKey) {
        val s = withFrameMillis { it }
        while (t < duration) {
            val now = withFrameMillis { it }
            t = (now - s).toFloat()
        }
    }
    if (t < duration) {
        Canvas(Modifier.fillMaxSize()) {
            val sc = size.width / 1080f
            val g = 900f * sc
            val k = 2.5f
            for (p in parts) {
                val age = (t - p.birth) / 1000f
                if (age < 0f) continue
                val life = (duration - p.birth) / 1000f
                if (age > life) continue
                val alpha = ((life - age) / (life * 0.4f)).coerceIn(0f, 1f)
                val f = (1f - exp(-k * age)) / k
                val x = p.ox * size.width + p.vx * sc * f
                val y = p.oy * size.height + p.vy * sc * f + 0.5f * g * age * age
                val c = p.color.copy(alpha = alpha)
                val s = p.size * sc * 1.6f
                rotate(p.rot + p.spin * age, Offset(x, y)) {
                    if (p.round) drawCircle(c, s / 2f, Offset(x, y))
                    else drawRect(c, Offset(x - s / 2f, y - s / 4f), Size(s, s / 2f))
                }
            }
        }
    }
}
