package com.layeredjigsaw.app.domain.repository

import com.layeredjigsaw.app.domain.model.CharacterDefinition
import com.layeredjigsaw.app.domain.model.DifficultyRank
import com.layeredjigsaw.app.domain.model.LevelProgress
import com.layeredjigsaw.app.domain.model.PendingReward
import com.layeredjigsaw.app.domain.model.SavedPuzzleSession
import kotlinx.coroutines.flow.Flow

interface LevelRepository {
    suspend fun loadCharacters(): List<CharacterDefinition>
}

interface ProgressRepository {
    val progressFlow: Flow<Map<String, LevelProgress>>
    val pendingRewardsFlow: Flow<List<PendingReward>>

    suspend fun recordLevelCompletion(
        levelId: String,
        rank: DifficultyRank,
        newlyUnlockedLevelIds: Set<String> = emptySet()
    )

    suspend fun consumePendingRewards()
}

interface SessionRepository {
    val sessionFlow: Flow<SavedPuzzleSession?>

    suspend fun saveSession(session: SavedPuzzleSession)

    suspend fun clearSession()
}
