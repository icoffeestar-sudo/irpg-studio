package com.myrpg.studio

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.pow
import kotlin.random.Random

class PlayRunState(initialBp: Int, initialBestLv: Int, initialOwned: Set<String>) {
    var selectedZoneId by mutableStateOf("")
    var bp by mutableIntStateOf(initialBp)
    var lv by mutableIntStateOf(1)
    var exp by mutableLongStateOf(0L)
    var gold by mutableLongStateOf(0L)
    var statPoints by mutableIntStateOf(5)
    var bestLv by mutableIntStateOf(initialBestLv)
    var ptHp by mutableIntStateOf(0)
    var ptAtk by mutableIntStateOf(0)
    var ptDef by mutableIntStateOf(0)
    var ptAgi by mutableIntStateOf(0)
    var ptLuk by mutableIntStateOf(0)
    var ownedItemIds by mutableStateOf(initialOwned)
    var equippedWeaponId by mutableStateOf<String?>(null)
    var equippedArmorId by mutableStateOf<String?>(null)
    var equippedAccId by mutableStateOf<String?>(null)
    var currentHp by mutableLongStateOf(100L)
    var enemyName by mutableStateOf("대기 중")
    var enemyCurHp by mutableLongStateOf(1L)
    var enemyMaxHp by mutableLongStateOf(1L)
    var battleSpeed by mutableIntStateOf(1)
    var isFighting by mutableStateOf(false)
    var battleLogs by mutableStateOf(listOf("구역을 선택하고 전투를 시작하세요!"))
    var statStep by mutableIntStateOf(1)
}

@Composable
fun PlayScreen(modPack: ModPack, state: PlayRunState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentZone = modPack.zones.find { it.id == state.selectedZoneId } ?: modPack.zones.firstOrNull()
    val zoneMonsters = modPack.monsters.filter { it.zoneId == currentZone?.id }
    val equippedItems = listOfNotNull(
        modPack.items.find { it.id == state.equippedWeaponId },
        modPack.items.find { it.id == state.equippedArmorId },
        modPack.items.find { it.id == state.equippedAccId }
    )
    val maxHp = 100L + state.ptHp * 25L + equippedItems.sumOf { it.flatHp }
    val totalAtk = ((15L + state.ptAtk * 4L + equippedItems.sumOf { it.flatAtk }) *
        equippedItems.fold(1.0) { acc, i -> acc * i.atkMult }).toLong()
    val totalDef = 5L + state.ptDef * 3L + equippedItems.sumOf { it.flatDef }
    val totalAgi = 10L + state.ptAgi * 3L
    val totalLuk = 5L + state.ptLuk * 3L
    val expMult = equippedItems.fold(1.0) { acc, i -> acc * i.expMult }
    val goldMult = equippedItems.fold(1.0) { acc, i -> acc * i.goldMult }
    var showEquipDialog by remember { mutableStateOf(false) }

    fun expNeeded(level: Int): Long = (30.0 * level.toDouble().pow(1.45)).toLong().coerceAtLeast(30L)

    fun resetRun() {
        state.bp = modPack.startBp; state.lv = 1; state.exp = 0L; state.gold = 0L; state.statPoints = 5
        state.ptHp = 0; state.ptAtk = 0; state.ptDef = 0; state.ptAgi = 0; state.ptLuk = 0
        state.currentHp = 100L + equippedItems.sumOf { it.flatHp }
        state.enemyName = "대기 중"; state.enemyCurHp = 1L; state.enemyMaxHp = 1L
        state.battleLogs = listOf("🔄 새로운 여정을 시작했습니다! (보유 장비 유지)")
    }

    fun startBattle(monster: MonsterData) {
        if (state.isFighting || state.bp <= 0 || state.currentHp <= 0) return
        state.isFighting = true; state.bp -= 1
        state.enemyName = monster.name; state.enemyMaxHp = max(1L, monster.hp); state.enemyCurHp = state.enemyMaxHp

        scope.launch {
            val logs = mutableListOf("⚔️ ${monster.name} 조우!")
            state.battleLogs = logs.toList()
            val tickMs = when (state.battleSpeed) { 2 -> 180L; 4 -> 70L; else -> 380L }
            var pTurn = totalAgi >= monster.agi
            var turns = 0
            while (state.currentHp > 0 && state.enemyCurHp > 0 && turns < 60) {
                turns++; delay(tickMs)
                if (pTurn) {
                    val hits = (1 + (totalAgi / max(1L, monster.agi)).toInt()).coerceIn(1, 5)
                    var dmgSum = 0L; var crit = false
                    repeat(hits) {
                        val isCrit = Random.nextDouble(100.0) < (5.0 + totalLuk * 0.25).coerceAtMost(75.0)
                        val base = max(1L, totalAtk - monster.def / 2L)
                        dmgSum += if (isCrit) { crit = true; base * 2L } else base
                    }
                    state.enemyCurHp = max(0L, state.enemyCurHp - dmgSum)
                    logs.add(0, "▶ 나의 ${hits}연타: -${formatNum(dmgSum)}${if (crit) " 💥CRIT!" else ""}")
                } else {
                    val evade = ((totalAgi - monster.agi) * 0.3 + totalLuk * 0.1).coerceIn(2.0, 45.0)
                    if (Random.nextDouble(100.0) < evade) {
                        logs.add(0, "💨 적의 공격을 회피했다!")
                    } else {
                        val eDmg = max(1L, monster.atk - totalDef / 2L)
                        state.currentHp = max(0L, state.currentHp - eDmg)
                        logs.add(0, "◀ ${monster.name}: -${formatNum(eDmg)} HP")
                    }
                }
                state.battleLogs = logs.take(6); pTurn = !pTurn
            }
            if (state.enemyCurHp <= 0) {
                val gExp = (monster.exp * expMult).toLong(); val gGold = (monster.gold * goldMult).toLong()
                state.exp += gExp; state.gold += gGold
                var lvUp = 0
                while (state.exp >= expNeeded(state.lv)) {
                    state.exp -= expNeeded(state.lv); state.lv++; state.statPoints += modPack.pointsPerLevel; lvUp++
                }
                if (state.lv > state.bestLv) state.bestLv = state.lv
                if (lvUp > 0) { state.currentHp = maxHp; logs.add(0, "✨ LEVEL UP +$lvUp! (Lv.${state.lv})") }
                logs.add(0, "🏆 승리! EXP +${formatNum(gExp)}, Gold +${formatNum(gGold)}")
                val dropItem = modPack.items.find { it.id == monster.dropItemId }
                if (dropItem != null && Random.nextInt(100) < (monster.dropRatePercent + (totalLuk / 15L).toInt()).coerceIn(0, 100)) {
                    state.ownedItemIds = state.ownedItemIds + dropItem.id
                    logs.add(0, "🎁 획득: [${dropItem.name}]!")
                }
                ModStorage.saveProgress(context, state.bestLv, state.ownedItemIds)
            } else if (state.currentHp <= 0) logs.add(0, "💀 쓰러졌습니다! [재시작]을 눌러주세요.")
            else logs.add(0, "⏱️ 장기전 무승부!")
            if (state.bp == 0 && state.currentHp > 0) logs.add(0, "⚡ BP 소진! 최종 Lv.${state.lv}")
            state.battleLogs = logs.take(8); state.isFighting = false
        }
    }

    Column(Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Lv.${state.lv} (최고 ${state.bestLv})", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                    Text("⚡ BP ${state.bp}/${modPack.startBp}", fontWeight = FontWeight.Bold, color = if (state.bp > 5) Color(0xFF38BDF8) else Color(0xFFEF4444))
                    Text("💰 ${formatNum(state.gold)}", fontWeight = FontWeight.Bold, color = Color(0xFFFACC15))
                }
                val need = expNeeded(state.lv)
                LinearProgressIndicator(progress = { (state.exp.toFloat() / need.toFloat()).coerceIn(0f, 1f) }, Modifier.fillMaxWidth().height(6.dp))
                Text("EXP ${formatNum(state.exp)} / ${formatNum(need)}  |  HP ${formatNum(state.currentHp)} / ${formatNum(maxHp)}", fontSize = 12.sp, color = Color.LightGray)
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            modPack.zones.forEach { z ->
                val sel = z.id == currentZone?.id
                Button(
                    onClick = { state.selectedZoneId = z.id },
                    colors = ButtonDefaults.buttonColors(containerColor = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, contentColor = if (sel) Color.Black else Color.White),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) { Text("${z.name} (${z.minLv}~${z.maxLv})", fontSize = 12.sp) }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF162032))) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("👾 ${state.enemyName}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    OutlinedButton(onClick = { state.battleSpeed = when (state.battleSpeed) { 1 -> 2; 2 -> 4; else -> 1 } }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                        Text("배속 x${state.battleSpeed}", fontSize = 12.sp)
                    }
                }
                LinearProgressIndicator(progress = { (state.enemyCurHp.toFloat() / max(1L, state.enemyMaxHp).toFloat()).coerceIn(0f, 1f) }, Modifier.fillMaxWidth().height(8.dp), color = Color(0xFFEF4444))
                Text("적 HP: ${formatNum(state.enemyCurHp)} / ${formatNum(state.enemyMaxHp)}", fontSize = 12.sp, color = Color(0xFFFCA5A5))
                HorizontalDivider(color = Color(0xFF334155))
                state.battleLogs.take(4).forEach { Text(it, fontSize = 12.sp, color = Color(0xFFE2E8F0)) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { val pool = zoneMonsters.filter { !it.isBoss }.ifEmpty { zoneMonsters }; if (pool.isNotEmpty()) startBattle(pool.random()) },
                enabled = !state.isFighting && state.bp > 0 && state.currentHp > 0 && zoneMonsters.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) { Text("⚔️ 랜덤 전투") }
            val boss = zoneMonsters.firstOrNull { it.isBoss }
            Button(
                onClick = { if (boss != null) startBattle(boss) },
                enabled = !state.isFighting && state.bp > 0 && state.currentHp > 0 && boss != null,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White),
                modifier = Modifier.weight(1f)
            ) { Text("👑 보스 도전") }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("스탯 (포인트: ${state.statPoints})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(1, 5, 25).forEach { step ->
                            OutlinedButton(
                                onClick = { state.statStep = step },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = if (state.statStep == step) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent)
                            ) { Text("+$step", fontSize = 11.sp) }
                        }
                    }
                }
                StatRow("❤️ HP", formatNum(maxHp), state.statPoints >= 1) { val a = minOf(state.statStep, state.statPoints); state.ptHp += a; state.currentHp += a * 25L; state.statPoints -= a }
                StatRow("⚔️ ATK", formatNum(totalAtk), state.statPoints >= 1) { val a = minOf(state.statStep, state.statPoints); state.ptAtk += a; state.statPoints -= a }
                StatRow("🛡️ DEF", formatNum(totalDef), state.statPoints >= 1) { val a = minOf(state.statStep, state.statPoints); state.ptDef += a; state.statPoints -= a }
                StatRow("💨 AGI", formatNum(totalAgi), state.statPoints >= 1) { val a = minOf(state.statStep, state.statPoints); state.ptAgi += a; state.statPoints -= a }
                StatRow("🍀 LUK", formatNum(totalLuk), state.statPoints >= 1) { val a = minOf(state.statStep, state.statPoints); state.ptLuk += a; state.statPoints -= a }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { showEquipDialog = true }, modifier = Modifier.weight(1f)) { Text("🎒 장비 (${state.ownedItemIds.size})") }
            FilledTonalButton(
                onClick = { val c = 20L * state.lv; if (state.gold >= c && state.currentHp < maxHp) { state.gold -= c; state.currentHp = maxHp } },
                enabled = !state.isFighting && state.currentHp < maxHp && state.gold >= 20L * state.lv,
                modifier = Modifier.weight(1f)
            ) { Text("💊 회복 (${formatNum(20L * state.lv)}G)") }
            OutlinedButton(onClick = { if (!state.isFighting) resetRun() }, modifier = Modifier.weight(1f)) { Text("🔄 재시작") }
        }
    }

    if (showEquipDialog) {
        AlertDialog(
            onDismissRequest = { showEquipDialog = false },
            title = { Text("장비 인벤토리") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val owned = modPack.items.filter { it.id in state.ownedItemIds }
                    if (owned.isEmpty()) Text("아직 획득한 장비가 없습니다. 몬스터를 처치해 보세요!")
                    else owned.forEach { item ->
                        val eq = item.id == state.equippedWeaponId || item.id == state.equippedArmorId || item.id == state.equippedAccId
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("[${item.slot.label}] ${item.name}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("ATK+${item.flatAtk} DEF+${item.flatDef} HP+${item.flatHp} | 공x${item.atkMult} 경x${item.expMult}", fontSize = 11.sp, color = Color.LightGray)
                                }
                                Button(onClick = {
                                    when (item.slot) {
                                        EquipSlot.WEAPON -> state.equippedWeaponId = if (eq) null else item.id
                                        EquipSlot.ARMOR -> state.equippedArmorId = if (eq) null else item.id
                                        EquipSlot.ACCESSORY -> state.equippedAccId = if (eq) null else item.id
                                    }
                                }) { Text(if (eq) "해제" else "장착", fontSize = 12.sp) }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showEquipDialog = false }) { Text("닫기") } }
        )
    }
}

@Composable
fun StatRow(label: String, value: String, canAdd: Boolean, onAdd: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 14.sp, modifier = Modifier.width(80.dp))
        Text(value, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Button(onClick = onAdd, enabled = canAdd, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp), modifier = Modifier.height(32.dp)) { Text("+") }
    }
}
