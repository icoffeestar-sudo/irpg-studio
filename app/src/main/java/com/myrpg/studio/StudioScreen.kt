package com.myrpg.studio

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StudioScreen(modPack: ModPack, onUpdate: (ModPack) -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var editMonster by remember { mutableStateOf<MonsterData?>(null) }
    var editItem by remember { mutableStateOf<ItemData?>(null) }
    var editZone by remember { mutableStateOf<ZoneData?>(null) }
    var showJson by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("🛠️ 모딩 스튜디오", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("몬스터 (${modPack.monsters.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("아이템 (${modPack.items.size})") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("구역/규칙") })
        }

        when (tab) {
            0 -> {
                Button(
                    onClick = {
                        editMonster = MonsterData("m_${System.currentTimeMillis()}", "새 몬스터", modPack.zones.firstOrNull()?.id ?: "", 500, 40, 15, 20, 10, 300, 150, "", 20, false)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("+ 새 몬스터 추가") }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(modPack.monsters, key = { it.id }) { m ->
                        val zName = modPack.zones.find { it.id == m.zoneId }?.name ?: "미지정"
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("${if (m.isBoss) "👑 " else ""}${m.name}", fontWeight = FontWeight.Bold)
                                    Text("[$zName] HP ${formatNum(m.hp)} / ATK ${formatNum(m.atk)} / EXP ${formatNum(m.exp)}", fontSize = 12.sp, color = Color.LightGray)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = { editMonster = m }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("수정", fontSize = 12.sp) }
                                    OutlinedButton(onClick = { onUpdate(modPack.copy(monsters = modPack.monsters.filterNot { it.id == m.id })) }, contentPadding = PaddingValues(horizontal = 10.dp)) {
                                        Text("삭제", fontSize = 12.sp, color = Color(0xFFEF4444))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                Button(
                    onClick = { editItem = ItemData("i_${System.currentTimeMillis()}", "새 장비", EquipSlot.WEAPON, 50, 10, 100, 1.5, 1.2, 1.2) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("+ 새 아이템 추가") }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(modPack.items, key = { it.id }) { item ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("[${item.slot.label}] ${item.name}", fontWeight = FontWeight.Bold)
                                    Text("ATK+${item.flatAtk} 공x${item.atkMult} 경x${item.expMult} 골x${item.goldMult}", fontSize = 12.sp, color = Color.LightGray)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = { editItem = item }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("수정", fontSize = 12.sp) }
                                    OutlinedButton(onClick = { onUpdate(modPack.copy(items = modPack.items.filterNot { it.id == item.id })) }, contentPadding = PaddingValues(horizontal = 10.dp)) {
                                        Text("삭제", fontSize = 12.sp, color = Color(0xFFEF4444))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    var bpStr by remember(modPack.startBp) { mutableStateOf(modPack.startBp.toString()) }
                    var pplStr by remember(modPack.pointsPerLevel) { mutableStateOf(modPack.pointsPerLevel.toString()) }
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("게임 기본 규칙", fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = bpStr, onValueChange = { bpStr = it }, label = { Text("시작 BP") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = pplStr, onValueChange = { pplStr = it }, label = { Text("레벨당 포인트") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            }
                            Button(onClick = {
                                onUpdate(modPack.copy(startBp = bpStr.toIntOrNull()?.coerceAtLeast(1) ?: modPack.startBp, pointsPerLevel = pplStr.toIntOrNull()?.coerceAtLeast(1) ?: modPack.pointsPerLevel))
                            }) { Text("규칙 저장") }
                        }
                    }
                    Button(onClick = { editZone = ZoneData("z_${System.currentTimeMillis()}", "새 구역", 100, 500) }, modifier = Modifier.fillMaxWidth()) { Text("+ 새 구역 추가") }
                    modPack.zones.forEach { z ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(z.name, fontWeight = FontWeight.Bold)
                                    Text("권장 Lv.${z.minLv} ~ ${z.maxLv}", fontSize = 12.sp, color = Color.LightGray)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = { editZone = z }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("수정", fontSize = 12.sp) }
                                    if (modPack.zones.size > 1) {
                                        OutlinedButton(onClick = { onUpdate(modPack.copy(zones = modPack.zones.filterNot { it.id == z.id })) }, contentPadding = PaddingValues(horizontal = 10.dp)) {
                                            Text("삭제", fontSize = 12.sp, color = Color(0xFFEF4444))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { showJson = true }, modifier = Modifier.weight(1f)) { Text("📋 JSON 백업/불러오기") }
                        OutlinedButton(onClick = { onUpdate(defaultModPack()) }, modifier = Modifier.weight(1f)) { Text("기본값 초기화", color = Color(0xFFEF4444)) }
                    }
                }
            }
        }
    }

    editMonster?.let { target ->
        MonsterEditDialog(target, modPack, onDismiss = { editMonster = null }) { saved ->
            val list = if (modPack.monsters.any { it.id == saved.id }) modPack.monsters.map { if (it.id == saved.id) saved else it } else modPack.monsters + saved
            onUpdate(modPack.copy(monsters = list)); editMonster = null
        }
    }
    editItem?.let { target ->
        ItemEditDialog(target, onDismiss = { editItem = null }) { saved ->
            val list = if (modPack.items.any { it.id == saved.id }) modPack.items.map { if (it.id == saved.id) saved else it } else modPack.items + saved
            onUpdate(modPack.copy(items = list)); editItem = null
        }
    }
    editZone?.let { target ->
        ZoneEditDialog(target, onDismiss = { editZone = null }) { saved ->
            val list = if (modPack.zones.any { it.id == saved.id }) modPack.zones.map { if (it.id == saved.id) saved else it } else modPack.zones + saved
            onUpdate(modPack.copy(zones = list)); editZone = null
        }
    }
    if (showJson) JsonDialog(modPack, onDismiss = { showJson = false }) { onUpdate(it); showJson = false }
}

@Composable
fun MonsterEditDialog(target: MonsterData, modPack: ModPack, onDismiss: () -> Unit, onSave: (MonsterData) -> Unit) {
    var name by remember { mutableStateOf(target.name) }
    var zoneId by remember { mutableStateOf(target.zoneId) }
    var hp by remember { mutableStateOf(target.hp.toString()) }
    var atk by remember { mutableStateOf(target.atk.toString()) }
    var def by remember { mutableStateOf(target.def.toString()) }
    var agi by remember { mutableStateOf(target.agi.toString()) }
    var luk by remember { mutableStateOf(target.luk.toString()) }
    var exp by remember { mutableStateOf(target.exp.toString()) }
    var gold by remember { mutableStateOf(target.gold.toString()) }
    var dropId by remember { mutableStateOf(target.dropItemId) }
    var dropRate by remember { mutableStateOf(target.dropRatePercent.toString()) }
    var isBoss by remember { mutableStateOf(target.isBoss) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("몬스터 편집") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("이름") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = isBoss, onCheckedChange = { isBoss = it }); Text("보스 몬스터") }
                Text("출현 구역:", fontSize = 12.sp, color = Color.LightGray)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    modPack.zones.forEach { z ->
                        Button(onClick = { zoneId = z.id }, colors = ButtonDefaults.buttonColors(containerColor = if (zoneId == z.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, contentColor = if (zoneId == z.id) Color.Black else Color.White), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) { Text(z.name, fontSize = 11.sp) }
                    }
                }
                NumField("HP", hp) { hp = it }; NumField("ATK", atk) { atk = it }; NumField("DEF", def) { def = it }
                NumField("AGI", agi) { agi = it }; NumField("LUK", luk) { luk = it }
                NumField("획득 EXP", exp) { exp = it }; NumField("획득 Gold", gold) { gold = it }
                Text("드랍 아이템:", fontSize = 12.sp, color = Color.LightGray)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { dropId = "" }, colors = ButtonDefaults.buttonColors(containerColor = if (dropId.isEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, contentColor = if (dropId.isEmpty()) Color.Black else Color.White), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) { Text("없음", fontSize = 11.sp) }
                    modPack.items.forEach { itItem ->
                        Button(onClick = { dropId = itItem.id }, colors = ButtonDefaults.buttonColors(containerColor = if (dropId == itItem.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, contentColor = if (dropId == itItem.id) Color.Black else Color.White), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) { Text(itItem.name, fontSize = 11.sp) }
                    }
                }
                NumField("드랍 확률 (%)", dropRate) { dropRate = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(MonsterData(target.id, name.ifBlank { "몬스터" }, zoneId, hp.toLongOrNull() ?: 100L, atk.toLongOrNull() ?: 10L, def.toLongOrNull() ?: 5L, agi.toLongOrNull() ?: 10L, luk.toLongOrNull() ?: 5L, exp.toLongOrNull() ?: 50L, gold.toLongOrNull() ?: 20L, dropId, (dropRate.toIntOrNull() ?: 0).coerceIn(0, 100), isBoss))
            }) { Text("저장") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    )
}

@Composable
fun ItemEditDialog(target: ItemData, onDismiss: () -> Unit, onSave: (ItemData) -> Unit) {
    var name by remember { mutableStateOf(target.name) }
    var slot by remember { mutableStateOf(target.slot) }
    var flatAtk by remember { mutableStateOf(target.flatAtk.toString()) }
    var flatDef by remember { mutableStateOf(target.flatDef.toString()) }
    var flatHp by remember { mutableStateOf(target.flatHp.toString()) }
    var atkMult by remember { mutableStateOf(target.atkMult.toString()) }
    var expMult by remember { mutableStateOf(target.expMult.toString()) }
    var goldMult by remember { mutableStateOf(target.goldMult.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("아이템 편집") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("이름") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EquipSlot.entries.forEach { s ->
                        Button(onClick = { slot = s }, colors = ButtonDefaults.buttonColors(containerColor = if (slot == s) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, contentColor = if (slot == s) Color.Black else Color.White), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) { Text(s.label, fontSize = 11.sp) }
                    }
                }
                NumField("고정 ATK", flatAtk) { flatAtk = it }; NumField("고정 DEF", flatDef) { flatDef = it }; NumField("고정 HP", flatHp) { flatHp = it }
                NumField("공격력 배율 (예: 1.5)", atkMult, true) { atkMult = it }
                NumField("경험치 배율 (예: 2.0)", expMult, true) { expMult = it }
                NumField("골드 배율 (예: 1.5)", goldMult, true) { goldMult = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(ItemData(target.id, name.ifBlank { "장비" }, slot, flatAtk.toLongOrNull() ?: 0L, flatDef.toLongOrNull() ?: 0L, flatHp.toLongOrNull() ?: 0L, atkMult.toDoubleOrNull() ?: 1.0, expMult.toDoubleOrNull() ?: 1.0, goldMult.toDoubleOrNull() ?: 1.0))
            }) { Text("저장") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    )
}

@Composable
fun ZoneEditDialog(target: ZoneData, onDismiss: () -> Unit, onSave: (ZoneData) -> Unit) {
    var name by remember { mutableStateOf(target.name) }
    var minLv by remember { mutableStateOf(target.minLv.toString()) }
    var maxLv by remember { mutableStateOf(target.maxLv.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("구역 편집") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("구역 이름") }, singleLine = true)
                NumField("최소 권장 레벨", minLv) { minLv = it }
                NumField("최대 권장 레벨", maxLv) { maxLv = it }
            }
        },
        confirmButton = { Button(onClick = { onSave(ZoneData(target.id, name.ifBlank { "구역" }, minLv.toIntOrNull() ?: 1, maxLv.toIntOrNull() ?: 100)) }) { Text("저장") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    )
}

@Composable
fun JsonDialog(modPack: ModPack, onDismiss: () -> Unit, onImport: (ModPack) -> Unit) {
    val clipboard = LocalClipboardManager.current
    var text by remember(modPack) { mutableStateOf(ModStorage.toJson(modPack)) }
    var err by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("모드 팩 JSON 백업/불러오기") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = text, onValueChange = { text = it; err = "" }, modifier = Modifier.fillMaxWidth().height(200.dp))
                if (err.isNotEmpty()) Text(err, color = Color(0xFFEF4444), fontSize = 12.sp)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { clipboard.setText(AnnotatedString(text)) }) { Text("복사") }
                Button(onClick = { runCatching { ModStorage.fromJson(text) }.onSuccess(onImport).onFailure { err = "JSON 형식이 올바르지 않습니다." } }) { Text("불러오기") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("닫기") } }
    )
}

@Composable
fun NumField(label: String, value: String, isDecimal: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (isDecimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )
}
