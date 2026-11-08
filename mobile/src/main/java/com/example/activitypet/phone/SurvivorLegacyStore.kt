package com.example.activitypet.phone

import android.content.Context
import com.example.activitypet.engine.EchoRules
import com.example.activitypet.engine.FallenHeroSnapshot
import com.example.activitypet.engine.ProgressWriteResult
import org.json.JSONObject

/** Compatibility adapter; the echo and its retirement now share the atomic progress store. */
class SurvivorLegacyStore(context: Context) {
    private val appContext = context.applicationContext

    fun load(): FallenHeroSnapshot? {
        val state = PhoneRepository.get(appContext).state.value
        return state.fallenHero?.takeUnless { it.id == state.defeatedEchoId }
    }

    fun save(snapshot: FallenHeroSnapshot): Boolean =
        PhoneRepository.get(appContext).saveFallenHero(snapshot) != ProgressWriteResult.FAILED

    fun markDefeated(id: String): Boolean =
        PhoneRepository.get(appContext).retireFallenHero(id) != ProgressWriteResult.FAILED

    companion object {
        /** Called only during the first migration, before a repository singleton exists. */
        fun readLegacy(context: Context): Pair<FallenHeroSnapshot?, String?> = runCatching {
            val prefs = context.applicationContext.getSharedPreferences("pawhero_survivor_legacy_v1", Context.MODE_PRIVATE)
            val raw = prefs.getString("fallen", null)
            require(raw == null || raw.toByteArray(Charsets.UTF_8).size <= 16 * 1024)
            val hero = raw?.let {
                val value = JSONObject(it)
                EchoRules.normalize(FallenHeroSnapshot(
                    value.getString("id"), value.getString("name"), value.getInt("level"),
                    value.getDouble("hp").toFloat(), value.getDouble("damage").toFloat(),
                    value.getDouble("speed").toFloat(), value.getInt("blade"),
                    value.getInt("fireball"), value.getInt("rift"), value.getInt("seconds"),
                )).takeIf { it.id.isNotBlank() && it.name.isNotBlank() }
            }
            hero to prefs.getString("defeated", null)?.takeIf { it.isNotBlank() && it.length <= 128 }
        }.getOrDefault(null to null)
    }
}
