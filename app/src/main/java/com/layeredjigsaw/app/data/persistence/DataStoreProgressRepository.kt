package com.layeredjigsaw.app.data.persistence

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.layeredjigsaw.app.domain.model.DifficultyRank
import com.layeredjigsaw.app.domain.model.LevelProgress
import com.layeredjigsaw.app.domain.model.PendingReward
import com.layeredjigsaw.app.domain.repository.ProgressRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class DataStoreProgressRepository(
    private val dataStore: DataStore<Preferences>,
    private val json: Json = defaultJson()
) : ProgressRepository {

    override val progressFlow: Flow<Map<String, LevelProgress>> = dataStore.data.map { prefs ->
        decodeProgressMap(prefs[KEY_PROGRESS_JSON])
    }

    override val pendingRewardsFlow: Flow<List<PendingReward>> = dataStore.data.map { prefs ->
        decodePendingRewards(prefs[KEY_PENDING_REWARDS_JSON])
    }

    override suspend fun recordLevelCompletion(
        levelId: String,
        rank: DifficultyRank,
        newlyUnlockedLevelIds: Set<String>
    ) {
        dataStore.edit { prefs ->
            val currentMap = decodeProgressMap(prefs[KEY_PROGRESS_JSON]).toMutableMap()
            val previous = currentMap[levelId] ?: LevelProgress(levelId = levelId)
            val updatedStars = maxOf(previous.bestStars, rank.stars)
            val updatedRanks = previous.completedRanks + rank

            currentMap[levelId] = previous.copy(
                bestStars = updatedStars,
                completedRanks = updatedRanks
            )
            prefs[KEY_PROGRESS_JSON] = encodeProgressMap(currentMap)

            if (updatedStars > previous.bestStars || newlyUnlockedLevelIds.isNotEmpty()) {
                val currentRewards = decodePendingRewards(prefs[KEY_PENDING_REWARDS_JSON]).toMutableList()
                currentRewards.add(
                    PendingReward(
                        levelId = levelId,
                        previousStars = previous.bestStars,
                        newStars = updatedStars,
                        newlyUnlockedLevelIds = newlyUnlockedLevelIds
                    )
                )
                prefs[KEY_PENDING_REWARDS_JSON] = encodePendingRewards(currentRewards)
            }
        }
    }

    override suspend fun consumePendingRewards() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_PENDING_REWARDS_JSON)
        }
    }

    private fun decodeProgressMap(raw: String?): Map<String, LevelProgress> {
        val payload = raw?.takeIf { it.isNotBlank() }?.let { content ->
            runCatching { json.decodeFromString(ProgressStoreDto.serializer(), content) }.getOrNull()
        } ?: return emptyMap()
        return payload.entries.mapNotNull { dto ->
            val id = dto.levelId.trim().takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val ranks = dto.completedRanks.mapNotNull { rankName ->
                DifficultyRank.entries.firstOrNull { it.name == rankName }
            }.toSet()
            val clampedStars = dto.bestStars.coerceIn(0, MAX_STARS)
            id to LevelProgress(levelId = id, bestStars = clampedStars, completedRanks = ranks)
        }.toMap()
    }

    private fun encodeProgressMap(map: Map<String, LevelProgress>): String {
        val dto = ProgressStoreDto(
            entries = map.values.map { progress ->
                LevelProgressDto(
                    levelId = progress.levelId,
                    bestStars = progress.bestStars,
                    completedRanks = progress.completedRanks.map { it.name }
                )
            }
        )
        return json.encodeToString(ProgressStoreDto.serializer(), dto)
    }

    private fun decodePendingRewards(raw: String?): List<PendingReward> {
        val payload = raw?.takeIf { it.isNotBlank() }?.let { content ->
            runCatching { json.decodeFromString(PendingRewardsStoreDto.serializer(), content) }.getOrNull()
        } ?: return emptyList()
        return payload.rewards.mapNotNull { dto ->
            val id = dto.levelId.trim().takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            PendingReward(
                levelId = id,
                previousStars = dto.previousStars.coerceIn(0, MAX_STARS),
                newStars = dto.newStars.coerceIn(0, MAX_STARS),
                newlyUnlockedLevelIds = dto.newlyUnlockedLevelIds.filter { it.isNotBlank() }.toSet()
            )
        }
    }

    private fun encodePendingRewards(rewards: List<PendingReward>): String {
        val dto = PendingRewardsStoreDto(
            rewards = rewards.map { reward ->
                PendingRewardDto(
                    levelId = reward.levelId,
                    previousStars = reward.previousStars,
                    newStars = reward.newStars,
                    newlyUnlockedLevelIds = reward.newlyUnlockedLevelIds.toList()
                )
            }
        )
        return json.encodeToString(PendingRewardsStoreDto.serializer(), dto)
    }

    @Serializable
    private data class ProgressStoreDto(val entries: List<LevelProgressDto> = emptyList())

    @Serializable
    private data class LevelProgressDto(
        val levelId: String,
        val bestStars: Int = 0,
        val completedRanks: List<String> = emptyList()
    )

    @Serializable
    private data class PendingRewardsStoreDto(val rewards: List<PendingRewardDto> = emptyList())

    @Serializable
    private data class PendingRewardDto(
        val levelId: String,
        val previousStars: Int = 0,
        val newStars: Int = 0,
        val newlyUnlockedLevelIds: List<String> = emptyList()
    )

    companion object {
        private const val MAX_STARS = 3
        private val KEY_PROGRESS_JSON = stringPreferencesKey("progress_json")
        private val KEY_PENDING_REWARDS_JSON = stringPreferencesKey("pending_rewards_json")

        fun defaultJson(): Json = Json { ignoreUnknownKeys = true }
    }
}
