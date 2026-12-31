package com.myrpg.studio

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

enum class EquipSlot(val label: String) {
    WEAPON("무기"),
    ARMOR("갑옷"),
    ACCESSORY("장신구")
}

data class ZoneData(
    val id: String,
    val name: String,
    val minLv: Int,
    val maxLv: Int
)

data class ItemData(
    val id: String,
    val name: String,
    val slot: EquipSlot,
    val flatAtk: Long,
    val flatDef: Long,
    val flatHp: Long,
    val atkMult: Double,
    val expMult: Double,
    val goldMult: Double
)

data class MonsterData(
    val id: String,
    val name: String,
    val zoneId: String,
    val hp: Long,
    val atk: Long,
    val def: Long,
    val agi: Long,
    val luk: Long,
    val exp: Long,
    val gold: Long,
    val dropItemId: String,
    val dropRatePercent: Int,
    val isBoss: Boolean
)

data class ModPack(
    val startBp: Int,
    val pointsPerLevel: Int,
    val zones: List<ZoneData>,
    val monsters: List<MonsterData>,
    val items: List<ItemData>
)

fun defaultModPack(): ModPack = ModPack(
    startBp = 30,
    pointsPerLevel = 5,
    zones = listOf(
        ZoneData("z1", "초보자 초원", 1, 30),
        ZoneData("z2", "고블린 동굴", 30, 150),
        ZoneData("z3", "마왕성 외곽", 150, 1000)
    ),
    items = listOf(
        ItemData("i1", "나무 검", EquipSlot.WEAPON, 15, 0, 0, 1.2, 1.0, 1.0),
        ItemData("i2", "가죽 갑옷", EquipSlot.ARMOR, 0, 12, 80, 1.0, 1.0, 1.0),
        ItemData("i3", "초심자의 반지", EquipSlot.ACCESSORY, 10, 10, 50, 1.1, 1.5, 1.2),
        ItemData("i4", "혈풍의 대검", EquipSlot.WEAPON, 250, 0, 0, 2.0, 1.2, 1.0),
        ItemData("i5", "황금 왕관", EquipSlot.ACCESSORY, 50, 50, 500, 1.5, 2.5, 3.0)
    ),
    monsters = listOf(
        MonsterData("m1", "슬라임", "z1", 40, 8, 2, 5, 3, 25, 15, "i1", 30, false),
        MonsterData("m2", "뿔토끼", "z1", 90, 16, 4, 12, 8, 70, 40, "i2", 25, false),
        MonsterData("m3", "[보스] 킹 슬라임", "z1", 350, 35, 12, 18, 10, 400, 250, "i3", 60, true),
        MonsterData("m4", "동굴 고블린", "z2", 900, 95, 30, 40, 20, 1500, 600, "i4", 15, false),
        MonsterData("m5", "[보스] 고블린 로드", "z2", 4500, 260, 80, 75, 40, 9000, 3500, "i4", 50, true),
        MonsterData("m6", "다크 나이트", "z3", 35000, 1200, 450, 200, 120, 120000, 40000, "i5", 20, false),
        MonsterData("m7", "[보스] 마왕의 그림자", "z3", 180000, 4200, 1500, 400, 250, 850000, 250000, "i5", 80, true)
    )
)

object ModStorage {
    private const val PREF_NAME = "irpg_studio_prefs"
    private const val KEY_MOD = "mod_pack_json"
    private const val KEY_BEST_LV = "best_lv"
    private const val KEY_OWNED = "owned_items"

    fun toJson(pack: ModPack): String {
        val root = JSONObject()
        root.put("startBp", pack.startBp)
        root.put("pointsPerLevel", pack.pointsPerLevel)

        val zArr = JSONArray()
        pack.zones.forEach { z ->
            zArr.put(JSONObject().apply {
                put("id", z.id)
                put("name", z.name)
                put("minLv", z.minLv)
                put("maxLv", z.maxLv)
            })
        }
        root.put("zones", zArr)

        val iArr = JSONArray()
        pack.items.forEach { i ->
            iArr.put(JSONObject().apply {
                put("id", i.id)
                put("name", i.name)
                put("slot", i.slot.name)
                put("flatAtk", i.flatAtk)
                put("flatDef", i.flatDef)
                put("flatHp", i.flatHp)
                put("atkMult", i.atkMult)
                put("expMult", i.expMult)
                put("goldMult", i.goldMult)
            })
        }
        root.put("items", iArr)

        val mArr = JSONArray()
        pack.monsters.forEach { m ->
            mArr.put(JSONObject().apply {
                put("id", m.id)
                put("name", m.name)
                put("zoneId", m.zoneId)
                put("hp", m.hp)
                put("atk", m.atk)
                put("def", m.def)
                put("agi", m.agi)
                put("luk", m.luk)
                put("exp", m.exp)
                put("gold", m.gold)
                put("dropItemId", m.dropItemId)
                put("dropRatePercent", m.dropRatePercent)
                put("isBoss", m.isBoss)
            })
        }
        root.put("monsters", mArr)
        return root.toString(2)
    }

    fun fromJson(json: String): ModPack {
        val root = JSONObject(json)
        val startBp = root.optInt("startBp", 30).coerceAtLeast(1)
        val ppl = root.optInt("pointsPerLevel", 5).coerceAtLeast(1)

        val zones = mutableListOf<ZoneData>()
        val zArr = root.getJSONArray("zones")
        for (idx in 0 until zArr.length()) {
            val o = zArr.getJSONObject(idx)
            zones.add(
                ZoneData(
                    o.optString("id", "z_$idx"),
                    o.optString("name", "구역"),
                    o.optInt("minLv", 1),
                    o.optInt("maxLv", 100)
                )
            )
        }

        val items = mutableListOf<ItemData>()
        val iArr = root.getJSONArray("items")
        for (idx in 0 until iArr.length()) {
            val o = iArr.getJSONObject(idx)
            val slot = runCatching { EquipSlot.valueOf(o.optString("slot", "WEAPON")) }
                .getOrDefault(EquipSlot.WEAPON)
            items.add(
                ItemData(
                    o.optString("id", "i_$idx"),
                    o.optString("name", "장비"),
                    slot,
                    o.optLong("flatAtk", 0L),
                    o.optLong("flatDef", 0L),
                    o.optLong("flatHp", 0L),
                    o.optDouble("atkMult", 1.0),
                    o.optDouble("expMult", 1.0),
                    o.optDouble("goldMult", 1.0)
                )
            )
        }

        val monsters = mutableListOf<MonsterData>()
        val mArr = root.getJSONArray("monsters")
        for (idx in 0 until mArr.length()) {
            val o = mArr.getJSONObject(idx)
            monsters.add(
                MonsterData(
                    o.optString("id", "m_$idx"),
                    o.optString("name", "몬스터"),
                    o.optString("zoneId", zones.firstOrNull()?.id ?: "z1"),
                    o.optLong("hp", 50L),
                    o.optLong("atk", 10L),
                    o.optLong("def", 2L),
                    o.optLong("agi", 5L),
                    o.optLong("luk", 5L),
                    o.optLong("exp", 20L),
                    o.optLong("gold", 10L),
                    o.optString("dropItemId", ""),
                    o.optInt("dropRatePercent", 0),
                    o.optBoolean("isBoss", false)
                )
            )
        }
        return ModPack(startBp, ppl, zones, monsters, items)
    }

    fun save(context: Context, pack: ModPack) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MOD, toJson(pack))
            .apply()
    }

    fun load(context: Context): ModPack {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_MOD, null)
        return if (raw != null) runCatching { fromJson(raw) }.getOrElse { defaultModPack() }
        else defaultModPack()
    }

    fun saveProgress(context: Context, bestLv: Int, ownedIds: Set<String>) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_BEST_LV, bestLv)
            .putStringSet(KEY_OWNED, ownedIds.toSet())
            .apply()
    }

    fun loadBestLv(context: Context): Int =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getInt(KEY_BEST_LV, 1)

    fun loadOwnedItems(context: Context): Set<String> =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_OWNED, emptySet())?.toSet() ?: emptySet()
}

fun formatNum(n: Long): String {
    return when {
        n >= 1_000_000_000_000L -> String.format(Locale.US, "%.2fT", n / 1_000_000_000_000.0)
        n >= 1_000_000_000L -> String.format(Locale.US, "%.2fB", n / 1_000_000_000.0)
        n >= 1_000_000L -> String.format(Locale.US, "%.2fM", n / 1_000_000.0)
        n >= 10_000L -> String.format(Locale.US, "%.1fK", n / 1_000.0)
        else -> n.toString()
    }
}
