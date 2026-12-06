package com.example.chess

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object HomeKey : NavKey

/** [game] is a GameKind id. */
@Serializable
data class LessonMapKey(val game: String) : NavKey

@Serializable
data class LessonKey(val lessonId: String) : NavKey

/** The puzzle ladder of a game ([game] is a GameKind id: chess or go). Its sets open as a [LessonKey], like lessons. */
@Serializable
data class PuzzleMapKey(val game: String = "chess") : NavKey

@Serializable
data class PracticeSetupKey(val game: String) : NavKey

/**
 * [botId] null means two players sharing the device. [playerFirst] is White in chess, Red in checkers, Black in Go.
 * [positionId] is a chess practice position to start from, or null for the usual opening. [goSize] is the Go board, and
 * [goKind] the Go board and rules two players chose themselves (like "go:5:capture:3"; it wins over [goSize]).
 */
@Serializable
data class MatchKey(
    val game: String,
    val botId: String?,
    val playerFirst: Boolean = true,
    val positionId: String? = null,
    val goSize: Int = 7,
    val goKind: String? = null,
) : NavKey

/** Two players sharing a Go board pick the board and the game first. */
@Serializable
data object GoFriendKey : NavKey

@Serializable
data object SettingsKey : NavKey

/** Finding a friend's tablet. [game] is a GameKind id: the game the host will play. */
@Serializable
data class NearbyKey(val game: String) : NavKey

/** A game against a friend on another tablet. The live connection itself is held by NearbyController. */
@Serializable
data object NearbyMatchKey : NavKey
