// GameEngine.kt
// F3 — the guess-the-song game's rules as pure functions: 10 rounds, speed points
// (1s=+100, 2s=+50, 3s=+30), streak multipliers (x2/x3, reset on a miss), and a
// daily seed so the daily
// challenge stays the same all day on a device (songs come from that user's own library).

package com.mochyy.mochymusic.ui.screens.game

import androidx.datastore.preferences.core.intPreferencesKey
import kotlin.random.Random

const val ROUNDS_PER_GAME = 10

/** the song as the game sees it: a title to guess and a cover to reveal */
data class GameSong(val id: String, val title: String, val thumbnailUrl: String?)

/** one round: the correct song and the four options it hides among */
data class GameQuestion(val correct: GameSong, val options: List<GameSong>)

/** the saved best score, across games */
val GameBestScoreKey = intPreferencesKey("gameBestScore")

/** base points by answer speed: within 1s = 100, 2s = 50, 3s = 30, slower still earns 10 */
fun basePoints(elapsedMs: Long): Int = when {
    elapsedMs <= 1_000L -> 100
    elapsedMs <= 2_000L -> 50
    elapsedMs <= 3_000L -> 30
    else -> 10
}

/** the streak multiplier: two right in a row = x2, three or more = x3, a miss resets it */
fun streakMultiplier(streak: Int): Int = when {
    streak >= 3 -> 3
    streak >= 2 -> 2
    else -> 1
}

/** a round's points: speed times the streak's multiplier */
fun roundPoints(elapsedMs: Long, streak: Int): Int = basePoints(elapsedMs) * streakMultiplier(streak)

/** the daily challenge's seed from the date, so the same day and library build the same game */
fun dailySeed(year: Int, month: Int, dayOfMonth: Int): Int = (year * 100 + month) * 100 + dayOfMonth

/**
 * builds the rounds: [count] questions, each the correct song plus 3 distractors whose
 * titles differ from the answer's. Fewer than 4 songs means no game — the caller shows
 * the retry state instead of inventing songs.
 */
fun buildQuestions(songs: List<GameSong>, count: Int = ROUNDS_PER_GAME, seed: Int): List<GameQuestion> {
    if (songs.size < 4) return emptyList()
    val random = Random(seed)
    // sorted first, so one seed gives one game however the library happens to be ordered
    val shuffled = songs.sortedBy { it.id }.shuffled(random)
    return shuffled.take(count).map { correct ->
        val distractors = shuffled
            .filter { it.id != correct.id && it.title != correct.title }
            .shuffled(random)
            .take(3)
        GameQuestion(correct = correct, options = (distractors + correct).shuffled(random))
    }
}

/** the running tally across rounds */
data class GameProgress(
    val roundsPlayed: Int = 0,
    val correctCount: Int = 0,
    val totalPoints: Int = 0,
    val streak: Int = 0,
) {
    fun answer(elapsedMs: Long, isCorrect: Boolean): GameProgress = if (isCorrect) {
        GameProgress(
            roundsPlayed = roundsPlayed + 1,
            correctCount = correctCount + 1,
            totalPoints = totalPoints + roundPoints(elapsedMs, streak),
            streak = streak + 1,
        )
    } else {
        copy(roundsPlayed = roundsPlayed + 1, streak = 0)
    }
}
