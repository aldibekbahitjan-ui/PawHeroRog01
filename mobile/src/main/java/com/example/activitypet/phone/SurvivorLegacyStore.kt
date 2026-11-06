package com.example.activitypet.phone

import android.content.Context
import org.json.JSONObject
import com.example.activitypet.engine.FallenHeroSnapshot
import com.example.activitypet.engine.EchoRules
import com.example.activitypet.engine.RunRewardGate

class SurvivorLegacyStore(context: Context) {
    private val prefs = context.getSharedPreferences("pawhero_survivor_legacy_v1", Context.MODE_PRIVATE)

    fun load(): FallenHeroSnapshot? = runCatching {
        val raw = prefs.getString("fallen", null) ?: return null
        val value = JSONObject(raw)
        val id = value.getString("id")
        if (prefs.getString("defeated", "") == id) return null
        EchoRules.normalize(FallenHeroSnapshot(
            id, value.getString("name"), value.getInt("level"),
            value.getDouble("hp").toFloat(), value.getDouble("damage").toFloat(),
            value.getDouble("speed").toFloat(), value.getInt("blade"),
            value.getInt("fireball"), value.getInt("rift"), value.getInt("seconds"),
        ))
    }.getOrNull()

    fun save(snapshot: FallenHeroSnapshot) {
        val hero = EchoRules.normalize(snapshot)
        val value = JSONObject()
            .put("id", hero.id).put("name", hero.name).put("level", hero.level)
            .put("hp", hero.maxHp).put("damage", hero.damage).put("speed", hero.moveSpeed)
            .put("blade", hero.bladeLevel).put("fireball", hero.fireballLevel)
            .put("rift", hero.riftLevel).put("seconds", hero.survivedSeconds)
        prefs.edit().putString("fallen", value.toString()).apply()
    }

    fun markDefeated(id: String) {
        prefs.edit().putString("defeated", id).apply()
    }

    /** A bounded receipt also protects the shared economy from duplicate result callbacks. */
    @Synchronized
    fun deliverRunOnce(id: String, deliver: () -> Unit) {
        val receipts = prefs.getStringSet("rewarded_runs", emptySet()).orEmpty()
        val gate = RunRewardGate(receipts)
        if (gate.deliverOnce(id, deliver)) {
            prefs.edit().putStringSet("rewarded_runs", gate.snapshot()).apply()
        }
    }
}
