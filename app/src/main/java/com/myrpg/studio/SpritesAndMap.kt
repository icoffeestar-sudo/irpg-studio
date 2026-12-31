package com.myrpg.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

const val MAP_COLS = 9
const val MAP_ROWS = 7

data class MapSpawn(
    val x: Int,
    val y: Int,
    val monster: MonsterData
)

private val HERO_SPRITE = listOf(
    "..BBBB..",
    ".BWWWWB.",
    ".BSSBSB.",
    "..RRRR..",
    ".SRRRRS.",
    ".S.BB.S.",
    "..B..B..",
    ".DD..DD."
)

private val SLIME_SPRITE = listOf(
    "........",
    "...CC...",
    "..CCCC..",
    ".CCCCCC.",
    ".CWCCWC.",
    "CCKCCKCC",
    "CCCCCCCC",
    ".CCCCCC."
)

private val MOB_SPRITE = listOf(
    ".P....P.",
    "..PPPP..",
    ".PPWWPP.",
    ".PKPPKP.",
    ".PPPPPP.",
    "..GGGG..",
    ".G.GG.G.",
    ".D....D."
)

private val BOSS_SPRITE = listOf(
    ".Y.YY.Y.",
    ".YYYYYY.",
    ".RRRRRR.",
    "RRWRRWRR",
    "RRRRRRRR",
    ".DDDDDD.",
    ".D.RR.D.",
    "DD....DD"
)

private val CHEST_SPRITE = listOf(
    "........",
    ".YYYYYY.",
    "YOOOOOOY",
    "YOOYYOOY",
    "YYYYYYYY",
    "YOOOOOOY",
    "YOOOOOOY",
    ".YYYYYY."
)

private val PORTAL_SPRITE = listOf(
    "..CCCC..",
    ".CPPPPC.",
    "CPWWWWPC",
    "CPWCCWPC",
    "CPWCCWPC",
    "CPWWWWPC",
    ".CPPPPC.",
    "..CCCC.."
)

private val TREE_SPRITE = listOf(
    "..GGGG..",
    ".GGGGGG.",
    "GGGGGGGG",
    "GGGGGGGG",
    ".GGGGGG.",
    "...OO...",
    "...OO...",
    "..OOOO.."
)

private fun spriteColor(ch: Char): Color? = when (ch) {
    'B' -> Color(0xFF38BDF8)
    'W' -> Color(0xFFFFFFFF)
    'S' -> Color(0xFFFDE68A)
    'R' -> Color(0xFFEF4444)
    'D' -> Color(0xFF1E293B)
    'C' -> Color(0xFF22D3EE)
    'K' -> Color(0xFF0F172A)
    'P' -> Color(0xFFA855F7)
    'G' -> Color(0xFF22C55E)
    'Y' -> Color(0xFFFACC15)
    'O' -> Color(0xFFB45309)
    else -> null
}

fun buildZoneSpawns(monsters: List<MonsterData>): List<MapSpawn> {
    val result = mutableListOf<MapSpawn>()
    val normals = monsters.filter { !it.isBoss }
    val boss = monsters.firstOrNull { it.isBoss }
    val normalSpots = listOf(3 to 2, 5 to 4, 4 to 5, 2 to 3)
    if (normals.isNotEmpty()) {
        normalSpots.take(3).forEachIndexed { idx, (sx, sy) ->
            result.add(MapSpawn(sx, sy, normals[idx % normals.size]))
        }
    }
    if (boss != null) {
        result.add(MapSpawn(7, 3, boss))
    }
    return result
}

fun isWallTile(x: Int, y: Int, hasPrevPortal: Boolean, hasNextPortal: Boolean): Boolean {
    if (x == 0 && y == 3 && hasPrevPortal) return false
    if (x == MAP_COLS - 1 && y == 3 && hasNextPortal) return false
    if (x == 0 || x == MAP_COLS - 1 || y == 0 || y == MAP_ROWS - 1) return true
    return (x == 2 && y == 1) || (x == 2 && y == 5) || (x == 6 && y == 1) || (x == 6 && y == 5)
}

@Composable
fun WorldMap2D(
    zone: ZoneData,
    zoneIndex: Int,
    totalZones: Int,
    heroX: Int,
    heroY: Int,
    spawns: List<MapSpawn>,
    chestLooted: Boolean,
    isFighting: Boolean,
    onMoveStep: (dx: Int, dy: Int) -> Unit,
    onTapTile: (tx: Int, ty: Int) -> Unit
) {
    val hasPrev = zoneIndex > 0
    val hasNext = zoneIndex < totalZones - 1

    val inf = rememberInfiniteTransition(label = "bob")
    val bobOffset by inf.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse),
        label = "bobY"
    )

    val latestTap by rememberUpdatedState(onTapTile)

    val (grassA, grassB, pathCol, wallBg) = when (zoneIndex % 3) {
        0 -> listOf(Color(0xFF23533A), Color(0xFF1E4832), Color(0xFF6D4C41), Color(0xFF132D20))
        1 -> listOf(Color(0xFF33334D), Color(0xFF2B2B42), Color(0xFF524B69), Color(0xFF191926))
        else -> listOf(Color(0xFF3B1C2E), Color(0xFF301625), Color(0xFF5B2C44), Color(0xFF1C0B15))
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(MAP_COLS.toFloat() / MAP_ROWS.toFloat())
                .clip(RoundedCornerShape(12.dp))
                .background(wallBg)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val cellW = size.width / MAP_COLS.toFloat()
                            val cellH = size.height / MAP_ROWS.toFloat()
                            val tx = (offset.x / cellW).toInt().coerceIn(0, MAP_COLS - 1)
                            val ty = (offset.y / cellH).toInt().coerceIn(0, MAP_ROWS - 1)
                            latestTap(tx, ty)
                        }
                    }
            ) {
                val cw = size.width / MAP_COLS
                val ch = size.height / MAP_ROWS

                fun drawSprite(grid: List<String>, gx: Int, gy: Int, yShift: Float = 0f) {
                    val pad = cw * 0.1f
                    val pw = (cw - pad * 2f) / 8f
                    val ph = (ch - pad * 2f) / 8f
                    val bx = gx * cw + pad
                    val by = gy * ch + pad + yShift
                    for (r in 0 until 8) {
                        val row = grid[r]
                        for (c in 0 until 8) {
                            val col = spriteColor(row[c]) ?: continue
                            drawRect(
                                color = col,
                                topLeft = Offset(bx + c * pw, by + r * ph),
                                size = Size(pw + 0.6f, ph + 0.6f)
                            )
                        }
                    }
                }

                for (y in 0 until MAP_ROWS) {
                    for (x in 0 until MAP_COLS) {
                        val wall = isWallTile(x, y, hasPrev, hasNext)
                        val isPath = y == 3 || (x == 4 && y in 1..5)
                        val tileCol = when {
                            wall -> wallBg
                            isPath -> pathCol
                            (x + y) % 2 == 0 -> grassA
                            else -> grassB
                        }
                        drawRect(
                            color = tileCol,
                            topLeft = Offset(x * cw, y * ch),
                            size = Size(cw + 0.5f, ch + 0.5f)
                        )
                        if (wall && !(x == 0 && y == 3) && !(x == MAP_COLS - 1 && y == 3)) {
                            drawSprite(TREE_SPRITE, x, y)
                        }
                    }
                }

                if (hasPrev) drawSprite(PORTAL_SPRITE, 0, 3, bobOffset)
                if (hasNext) drawSprite(PORTAL_SPRITE, MAP_COLS - 1, 3, bobOffset)
                if (!chestLooted) drawSprite(CHEST_SPRITE, 4, 1, bobOffset * 0.6f)

                spawns.forEach { sp ->
                    val spr = when {
                        sp.monster.isBoss -> BOSS_SPRITE
                        sp.monster.name.contains("슬라임") -> SLIME_SPRITE
                        else -> MOB_SPRITE
                    }
                    drawSprite(spr, sp.x, sp.y, bobOffset)
                }

                // 내 캐릭터 (용사)
                drawSprite(HERO_SPRITE, heroX, heroY, -abs(bobOffset))
            }

            // 구역 이름 배지
            Text(
                text = "🗺️ ${zone.name} (Lv.${zone.minLv}~${zone.maxLv})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }

        // 방향키 (D-Pad) & 조작 안내
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("💡 타일을 터치하거나 방향키로 이동!", fontSize = 12.sp, color = Color(0xFF94A3B8))
                Text("👑 보스 | 🎁 보너스상자 | 🌀 구역이동", fontSize = 11.sp, color = Color(0xFFCBD5E1))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(
                    onClick = { onMoveStep(-1, 0) },
                    enabled = !isFighting,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(42.dp)
                ) { Text("◀") }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilledTonalButton(
                        onClick = { onMoveStep(0, -1) },
                        enabled = !isFighting,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(42.dp)
                    ) { Text("▲") }
                    FilledTonalButton(
                        onClick = { onMoveStep(0, 1) },
                        enabled = !isFighting,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(42.dp)
                    ) { Text("▼") }
                }
                FilledTonalButton(
                    onClick = { onMoveStep(1, 0) },
                    enabled = !isFighting,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(42.dp)
                ) { Text("▶") }
            }
        }
    }
}
