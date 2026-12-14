package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.BattleHistoryItem
import com.example.model.BrigadierId
import com.example.model.PremiumSkin
import com.example.model.CardMod
import com.example.model.BattleEmote
import com.example.model.CardId
import com.example.model.CardProgress
import com.example.model.ChatMessage
import com.example.model.ChestSlot
import com.example.model.ChestType
import com.example.model.PlayerProgress
import com.example.model.defaultCardProgress
import com.example.model.defaultChestSlots
import com.example.model.defaultSavedDecks
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "fiber_clash_prefs_v2")

class GameRepository(private val context: Context) {

    private fun keyForUid(uid: String) = stringPreferencesKey("player_progress_${uid}_v2")

    fun progressFlow(uid: String): Flow<PlayerProgress> = context.dataStore.data.map { prefs ->
        val raw = prefs[keyForUid(uid)]
        if (raw.isNullOrBlank()) {
            PlayerProgress()
        } else {
            decodeProgress(raw)
        }
    }

    suspend fun saveProgress(uid: String, progress: PlayerProgress) {
        val encoded = encodeProgress(progress)
        context.dataStore.edit { prefs ->
            prefs[keyForUid(uid)] = encoded
        }
    }

    suspend fun resetProgress(uid: String) {
        saveProgress(uid, PlayerProgress())
    }

    private fun encodeProgress(p: PlayerProgress): String {
        val root = JSONObject()
        root.put("playerName", p.playerName)
        root.put("clanName", p.clanName)
        root.put("heroPhotoUri", p.heroPhotoUri)
        root.put("friendCode", p.friendCode)
        root.put("language", p.language.name)
        root.put("onboardingCompleted", p.onboardingCompleted)
        root.put("tutorialCompleted", p.tutorialCompleted)
        root.put("masterLevel", p.masterLevel)
        root.put("xp", p.xp)
        root.put("xpMax", p.xpMax)
        root.put("euroBudget", p.euroBudget)
        root.put("crystals", p.crystals)
        root.put("trophies", p.trophies)
        root.put("passCrowns", p.passCrowns)
        root.put("passTier", p.passTier)
        root.put("warMedals", p.warMedals)
        root.put("selectedBrigadier", p.selectedBrigadier.name)
        root.put("partnerBrigadier", p.partnerBrigadier?.name ?: "")
        root.put("soundEnabled", p.soundEnabled)
        root.put("musicVolume", p.musicVolume.toDouble())
        root.put("sfxVolume", p.sfxVolume.toDouble())
        root.put("cheatSpeedActive", p.cheatSpeedActive)
        root.put("vibrationEnabled", p.vibrationEnabled)
        root.put("lastCardRequestTimeLabel", p.lastCardRequestTimeLabel)

        val heroesArr = JSONArray()
        p.unlockedHeroes.forEach { heroesArr.put(it.name) }
        root.put("unlockedHeroes", heroesArr)

        val powersArr = JSONArray()
        p.unlockedSuperpowers.forEach { powersArr.put(it.name) }
        root.put("unlockedSuperpowers", powersArr)

        val missionsArr = JSONArray()
        p.completedMissions.forEach { missionsArr.put(it) }
        root.put("completedMissions", missionsArr)

        val deckArr = JSONArray()
        p.activeDeck.forEach { deckArr.put(it.name) }
        root.put("activeDeck", deckArr)
        root.put("selectedDeckIndex", p.selectedDeckIndex)

        val savedDecksArr = JSONArray()
        p.savedDecks.forEach { slotList ->
            val sub = JSONArray()
            slotList.forEach { sub.put(it.name) }
            savedDecksArr.put(sub)
        }
        root.put("savedDecks", savedDecksArr)

        val cardsArr = JSONArray()
        p.cards.values.forEach { cp ->
            val obj = JSONObject()
            obj.put("id", cp.cardId.name)
            obj.put("level", cp.level)
            obj.put("shards", cp.shards)
            obj.put("unlocked", cp.unlocked)
            obj.put("ownedSkins", JSONArray(cp.ownedSkins.map { it.name }))
            obj.put("activeSkin", cp.activeSkin?.name ?: "")
            obj.put("ownedMods", JSONArray(cp.ownedMods.map { it.name }))
            obj.put("activeMod", cp.activeMod?.name ?: "")
            cardsArr.put(obj)
        }
        root.put("cards", cardsArr)
        root.put("ownedEmotes", JSONArray(p.ownedEmotes.map { it.name }))

        val chestsArr = JSONArray()
        p.chestSlots.forEach { slot ->
            val obj = JSONObject()
            obj.put("slotIndex", slot.slotIndex)
            obj.put("chestType", slot.chestType?.name ?: "")
            obj.put("unlockEndEpochMs", slot.unlockEndEpochMs)
            obj.put("isUnlocking", slot.isUnlocking)
            chestsArr.put(obj)
        }
        root.put("chestSlots", chestsArr)

        val claimedArr = JSONArray()
        p.claimedMilestones.forEach { claimedArr.put(it) }
        root.put("claimedMilestones", claimedArr)

        val histArr = JSONArray()
        p.battleHistory.take(20).forEach { h ->
            val obj = JSONObject()
            obj.put("id", h.id)
            obj.put("modeName", h.modeName)
            obj.put("opponentName", h.opponentName)
            obj.put("playerCrowns", h.playerCrowns)
            obj.put("botCrowns", h.botCrowns)
            obj.put("trophyDelta", h.trophyDelta)
            obj.put("timeLabel", h.timeLabel)
            histArr.put(obj)
        }
        root.put("battleHistory", histArr)

        val chatArr = JSONArray()
        p.chatMessages.takeLast(30).forEach { c ->
            val obj = JSONObject()
            obj.put("id", c.id)
            obj.put("sender", c.sender)
            obj.put("roleTag", c.roleTag)
            obj.put("text", c.text)
            obj.put("timeLabel", c.timeLabel)
            obj.put("isMine", c.isMine)
            chatArr.put(obj)
        }
        root.put("chatMessages", chatArr)

        return root.toString()
    }

    private fun decodeProgress(raw: String): PlayerProgress {
        return try {
            val root = JSONObject(raw)
            val defaults = PlayerProgress()
            fun names(obj: JSONObject, key: String): Set<String> {
                val arr = obj.optJSONArray(key) ?: return emptySet()
                return (0 until arr.length()).map { arr.optString(it) }.toSet()
            }

            val deck = mutableListOf<CardId>()
            val deckArr = root.optJSONArray("activeDeck")
            if (deckArr != null) {
                for (i in 0 until deckArr.length()) {
                    runCatching { CardId.valueOf(deckArr.getString(i)) }.getOrNull()?.let { deck.add(it) }
                }
            }
            val finalDeck = if (deck.size == 8) deck else defaults.activeDeck

            val selDeckIdx = root.optInt("selectedDeckIndex", 0).coerceIn(0, 3)
            val parsedSaved = mutableListOf<List<CardId>>()
            val savedDecksArr = root.optJSONArray("savedDecks")
            if (savedDecksArr != null) {
                for (dIdx in 0 until savedDecksArr.length()) {
                    val sub = savedDecksArr.optJSONArray(dIdx) ?: continue
                    val list = mutableListOf<CardId>()
                    for (cIdx in 0 until sub.length()) {
                        runCatching { CardId.valueOf(sub.getString(cIdx)) }.getOrNull()?.let { list.add(it) }
                    }
                    parsedSaved.add(if (list.size == 8) list else finalDeck)
                }
            }
            val finalSavedDecks = if (parsedSaved.size == 4) {
                parsedSaved.toMutableList().apply { this[selDeckIdx] = finalDeck }
            } else {
                defaultSavedDecks().toMutableList().apply { this[selDeckIdx] = finalDeck }
            }

            val cardMap = defaultCardProgress().toMutableMap()
            val cardsArr = root.optJSONArray("cards")
            if (cardsArr != null) {
                for (i in 0 until cardsArr.length()) {
                    val obj = cardsArr.getJSONObject(i)
                    val id = runCatching { CardId.valueOf(obj.getString("id")) }.getOrNull() ?: continue
                    val skins = PremiumSkin.entries.filter { it.name in names(obj, "ownedSkins") }.toSet()
                    val mods = CardMod.entries.filter { it.name in names(obj, "ownedMods") }.toSet()
                    cardMap[id] = CardProgress(
                        cardId = id,
                        level = obj.optInt("level", 1).coerceIn(1, 16),
                        shards = obj.optInt("shards", 0).coerceAtLeast(0),
                        unlocked = obj.optBoolean("unlocked", cardMap[id]?.unlocked ?: false),
                        ownedSkins = skins,
                        activeSkin = skins.firstOrNull { it.name == obj.optString("activeSkin") },
                        ownedMods = mods,
                        activeMod = mods.firstOrNull { it.name == obj.optString("activeMod") }
                    )
                }
            }

            val unlockedHeroes = mutableSetOf(BrigadierId.NIKO)
            val heroesArr = root.optJSONArray("unlockedHeroes")
            if (heroesArr != null) {
                for (i in 0 until heroesArr.length()) {
                    runCatching { BrigadierId.valueOf(heroesArr.getString(i)) }.getOrNull()?.let {
                        unlockedHeroes.add(it)
                    }
                }
            }

            val unlockedSuperpowers = mutableSetOf<BrigadierId>()
            val powersArr = root.optJSONArray("unlockedSuperpowers")
            if (powersArr != null) {
                for (i in 0 until powersArr.length()) {
                    runCatching { BrigadierId.valueOf(powersArr.getString(i)) }.getOrNull()?.let {
                        unlockedSuperpowers.add(it)
                    }
                }
            }

            val completedMissions = mutableSetOf<String>()
            val missionsArr = root.optJSONArray("completedMissions")
            if (missionsArr != null) {
                for (i in 0 until missionsArr.length()) {
                    val mid = missionsArr.optString(i)
                    if (mid.isNotBlank()) completedMissions.add(mid)
                }
            }

            val chestList = mutableListOf<ChestSlot>()
            val chestsArr = root.optJSONArray("chestSlots")
            if (chestsArr != null && chestsArr.length() == 4) {
                for (i in 0 until 4) {
                    val obj = chestsArr.getJSONObject(i)
                    val typeName = obj.optString("chestType", "")
                    val cType = if (typeName.isBlank()) null else runCatching { ChestType.valueOf(typeName) }.getOrNull()
                    chestList.add(
                        ChestSlot(
                            slotIndex = i,
                            chestType = cType,
                            unlockEndEpochMs = obj.optLong("unlockEndEpochMs", 0L),
                            isUnlocking = obj.optBoolean("isUnlocking", false)
                        )
                    )
                }
            }
            val finalChests = if (chestList.size == 4) chestList else defaultChestSlots()

            val claimed = mutableSetOf<Int>()
            val claimedArr = root.optJSONArray("claimedMilestones")
            if (claimedArr != null) {
                for (i in 0 until claimedArr.length()) {
                    claimed.add(claimedArr.getInt(i))
                }
            }

            val history = mutableListOf<BattleHistoryItem>()
            val histArr = root.optJSONArray("battleHistory")
            if (histArr != null) {
                for (i in 0 until histArr.length()) {
                    val obj = histArr.getJSONObject(i)
                    history.add(
                        BattleHistoryItem(
                            id = obj.getString("id"),
                            modeName = obj.getString("modeName"),
                            opponentName = obj.getString("opponentName"),
                            playerCrowns = obj.getInt("playerCrowns"),
                            botCrowns = obj.getInt("botCrowns"),
                            trophyDelta = obj.getInt("trophyDelta"),
                            timeLabel = obj.getString("timeLabel")
                        )
                    )
                }
            }

            val chat = mutableListOf<ChatMessage>()
            val chatArr = root.optJSONArray("chatMessages")
            if (chatArr != null) {
                for (i in 0 until chatArr.length()) {
                    val obj = chatArr.getJSONObject(i)
                    chat.add(
                        ChatMessage(
                            id = obj.getString("id"),
                            sender = obj.getString("sender"),
                            roleTag = obj.getString("roleTag"),
                            text = obj.getString("text"),
                            timeLabel = obj.getString("timeLabel"),
                            isMine = obj.getBoolean("isMine")
                        )
                    )
                }
            }

            val brigadier = runCatching {
                BrigadierId.valueOf(root.optString("selectedBrigadier", BrigadierId.NIKO.name))
            }.getOrDefault(BrigadierId.NIKO).let {
                if (unlockedHeroes.contains(it)) it else BrigadierId.NIKO
            }

            val partnerRaw = root.optString("partnerBrigadier", "")
            val partner = if (partnerRaw.isBlank()) null else {
                runCatching { BrigadierId.valueOf(partnerRaw) }.getOrNull()?.takeIf {
                    it != brigadier && unlockedHeroes.contains(it)
                }
            }

            val lang = runCatching {
                AppLanguage.valueOf(root.optString("language", AppLanguage.RU.name))
            }.getOrDefault(AppLanguage.RU)

            PlayerProgress(
                playerName = root.optString("playerName", ""),
                clanName = root.optString("clanName", ""),
                heroPhotoUri = root.optString("heroPhotoUri", ""),
                friendCode = root.optString("friendCode", ""),
                language = lang,
                onboardingCompleted = root.optBoolean("onboardingCompleted", false),
                tutorialCompleted = root.optBoolean("tutorialCompleted", false),
                masterLevel = root.optInt("masterLevel", 1).coerceIn(1, 50),
                xp = root.optInt("xp", 0).coerceAtLeast(0),
                xpMax = root.optInt("xpMax", 100).coerceAtLeast(100),
                euroBudget = root.optInt("euroBudget", 0).coerceAtLeast(0),
                crystals = root.optInt("crystals", 0).coerceAtLeast(0),
                trophies = root.optInt("trophies", 0).coerceAtLeast(0),
                passCrowns = root.optInt("passCrowns", 0).coerceAtLeast(0),
                passTier = root.optInt("passTier", 1).coerceAtLeast(1),
                warMedals = root.optInt("warMedals", 0).coerceAtLeast(0),
                selectedBrigadier = brigadier,
                partnerBrigadier = partner,
                unlockedHeroes = unlockedHeroes,
                unlockedSuperpowers = unlockedSuperpowers,
                completedMissions = completedMissions,
                activeDeck = finalDeck,
                savedDecks = finalSavedDecks,
                selectedDeckIndex = selDeckIdx,
                cards = cardMap,
                chestSlots = finalChests,
                claimedMilestones = claimed,
                battleHistory = history,
                chatMessages = chat,
                soundEnabled = root.optBoolean("soundEnabled", true),
                musicVolume = root.optDouble("musicVolume", 0.85).toFloat().coerceIn(0f, 1f),
                sfxVolume = root.optDouble("sfxVolume", 1.0).toFloat().coerceIn(0f, 1f),
                cheatSpeedActive = root.optBoolean("cheatSpeedActive", false),
                vibrationEnabled = root.optBoolean("vibrationEnabled", true),
                lastCardRequestTimeLabel = root.optString("lastCardRequestTimeLabel", ""),
                ownedEmotes = BattleEmote.entries.filter { it.price == 0 || it.name in names(root, "ownedEmotes") }.toSet()
            )
        } catch (_: Exception) {
            PlayerProgress()
        }
    }
}
