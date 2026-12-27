// GameEngineTest.kt
// F3 — unit tests for the game's rules: speed points, streak multipliers, daily seed,
// question building, and the running tally.

package com.mochyy.mochymusic.ui.screens.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    private fun song(id: String) = GameSong(id, "Lagu $id", null)

    @Test
    fun `speed points follow the one two three second ladder`() {
        assertEquals(100, basePoints(1))
        assertEquals(100, basePoints(1_000))
        assertEquals(50, basePoints(1_001))
        assertEquals(50, basePoints(2_000))
        assertEquals(30, basePoints(2_001))
        assertEquals(30, basePoints(3_000))
        assertEquals(10, basePoints(3_001))
    }

    @Test
    fun `streak multiplier is x2 at two and x3 at three and a miss resets it`() {
        assertEquals(1, streakMultiplier(0))
        assertEquals(1, streakMultiplier(1))
        assertEquals(2, streakMultiplier(2))
        assertEquals(3, streakMultiplier(3))
        assertEquals(3, streakMultiplier(9))
        val afterMiss = GameProgress(streak = 5).answer(4_000, isCorrect = false)
        assertEquals(0, afterMiss.streak)
    }

    @Test
    fun `round points multiply speed by the streak`() {
        assertEquals(200, roundPoints(900, 2)) // 100 x2
        assertEquals(90, roundPoints(2_500, 3)) // 30 x3
        assertEquals(100, roundPoints(500, 0)) // 100 x1
    }

    @Test
    fun `progress tallies rounds, correct answers and points`() {
        var p = GameProgress()
        p = p.answer(500, true) // 100 x1
        p = p.answer(600, true) // 100 x2 = 200
        p = p.answer(1_500, false) // miss
        p = p.answer(1_500, true) // 50 x1
        assertEquals(4, p.roundsPlayed)
        assertEquals(3, p.correctCount)
        assertEquals(350, p.totalPoints)
        assertEquals(1, p.streak)
    }

    @Test
    fun `daily seed is the same for the same day and differs across days`() {
        assertEquals(dailySeed(2026, 12, 26), dailySeed(2026, 12, 26))
        assertTrue(dailySeed(2026, 12, 26) != dailySeed(2026, 12, 27))
        assertTrue(dailySeed(2026, 12, 26) != dailySeed(2027, 12, 26))
    }

    @Test
    fun `build questions makes ten rounds of four options with one correct each`() {
        val songs = (1..40).map { song(it.toString()) }
        val questions = buildQuestions(songs, seed = 7)
        assertEquals(10, questions.size)
        questions.forEach { question ->
            assertEquals(4, question.options.size)
            assertEquals(1, question.options.count { it.id == question.correct.id })
            assertEquals(4, question.options.map { it.title }.distinct().size)
        }
        // the same seed builds the same daily game, a different seed builds a different one
        assertEquals(questions, buildQuestions(songs, seed = 7))
        assertTrue(questions != buildQuestions(songs, seed = 8))
    }

    @Test
    fun `too few songs means no game instead of invented ones`() {
        assertEquals(emptyList<GameQuestion>(), buildQuestions((1..3).map { song(it.toString()) }, seed = 1))
    }
}
