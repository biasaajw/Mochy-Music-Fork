// GameScreen.kt
// F3 — the guess-the-song game, opened from the Mochy page beside the module store.
// Plays a song through the app's own player, four options per round, green/red feedback
// with the cover and title revealed, a result screen with the "Rekor baru!" badge and a
// shareable poster, and a retry state when the challenge fails to load.

package com.mochyy.mochymusic.ui.screens.game

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.LocalDatabase
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.db.entities.Song
import com.mochyy.mochymusic.extensions.toMediaItem
import com.mochyy.mochymusic.models.toMediaMetadata
import androidx.media3.common.MediaItem
import com.mochyy.mochymusic.utils.dataStore
import androidx.datastore.preferences.core.edit
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private enum class GamePhase { LOADING, ERROR, PLAYING, RESULT }

/** what was playing before the game took over the player */
private data class SavedQueue(
    val items: List<MediaItem>,
    val index: Int,
    val positionMs: Long,
    val playWhenReady: Boolean,
)

private val CorrectGreen = Color(0xFF2E7D32)
private val WrongRed = Color(0xFFC62828)

@Composable
fun GameScreen(navController: NavController) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current
    val scope = rememberCoroutineScope()

    var phase by remember { mutableStateOf(GamePhase.LOADING) }
    var questions by remember { mutableStateOf(emptyList<GameQuestion>()) }
    var dbSongs by remember { mutableStateOf(emptyList<Song>()) }
    var index by remember { mutableIntStateOf(0) }
    var progress by remember { mutableStateOf(GameProgress()) }
    // null while the round runs, then whether the answer was right, for the feedback reveal
    var revealed by remember { mutableStateOf<Boolean?>(null) }
    var questionStartMs by remember { mutableLongStateOf(0L) }
    var newRecord by remember { mutableStateOf(false) }
    // the clock starts when the round's audio is heard, not when the song is asked for
    var started by remember { mutableStateOf(false) }
    var seconds by remember { mutableIntStateOf(0) }
    var tooFewSongs by remember { mutableStateOf(false) }
    // the id of the option the player tapped, so a wrong pick can turn red
    var picked by remember { mutableStateOf<String?>(null) }
    var savedQueue by remember { mutableStateOf<SavedQueue?>(null) }

    val prefs by context.dataStore.data.collectAsState(initial = null)
    val best = prefs?.get(GameBestScoreKey) ?: 0

    fun playRound(question: GameQuestion) {
        val song = dbSongs.firstOrNull { it.song.id == question.correct.id } ?: return
        val player = playerConnection?.player ?: return
        if (savedQueue == null) {
            savedQueue = SavedQueue(
                items = List(player.mediaItemCount) { player.getMediaItemAt(it) },
                index = player.currentMediaItemIndex,
                positionMs = player.currentPosition,
                playWhenReady = player.playWhenReady,
            )
        }
        // same audio, but the mini player and the notification must not give the answer away
        val masked = song.toMediaMetadata().copy(
            title = "???",
            artists = emptyList(),
            thumbnailUrl = null,
            album = null,
        )
        player.setMediaItem(masked.toMediaItem())
        player.prepare()
        player.playWhenReady = true
    }

    // hands the player back exactly as the game found it
    fun restoreQueue() {
        val saved = savedQueue ?: return
        val player = playerConnection?.player ?: return
        if (saved.items.isEmpty()) {
            player.clearMediaItems()
        } else {
            player.setMediaItems(saved.items, saved.index, saved.positionMs)
            player.prepare()
            player.playWhenReady = saved.playWhenReady
        }
        savedQueue = null
    }

    DisposableEffect(Unit) {
        onDispose { restoreQueue() }
    }

    fun startGame(seed: Int) {
        phase = GamePhase.LOADING
        scope.launch {
            try {
                val songs = database.allSongs().first()
                dbSongs = songs
                val gameSongs = songs.map { GameSong(it.song.id, it.song.title, it.song.thumbnailUrl) }
                val built = buildQuestions(gameSongs, seed = seed)
                tooFewSongs = built.isEmpty()
                if (built.isEmpty()) {
                    phase = GamePhase.ERROR
                } else {
                    questions = built
                    index = 0
                    progress = GameProgress()
                    newRecord = false
                    revealed = null
                    picked = null
                    phase = GamePhase.PLAYING
                    questionStartMs = System.currentTimeMillis()
                    playRound(built[0])
                }
            } catch (e: Exception) {
                phase = GamePhase.ERROR
            }
        }
    }

    fun answer(option: GameSong) {
        if (revealed != null || phase != GamePhase.PLAYING || !started) return
        val elapsed = System.currentTimeMillis() - questionStartMs
        val correct = option.id == questions[index].correct.id
        picked = option.id
        revealed = correct
        progress = progress.answer(elapsed, correct)
    }

    LaunchedEffect(phase, index, questions) {
        if (phase != GamePhase.PLAYING) return@LaunchedEffect
        started = false
        seconds = 0
        val wanted = questions.getOrNull(index)?.correct?.id
        var waited = 0L
        // a slow or broken stream must not lock the round, after 8s it opens anyway
        while (waited < 8_000L) {
            val player = playerConnection?.player
            if (player != null && player.isPlaying && player.currentMediaItem?.mediaId == wanted) break
            delay(50)
            waited += 50
        }
        questionStartMs = System.currentTimeMillis()
        started = true
        while (revealed == null) {
            seconds = ((System.currentTimeMillis() - questionStartMs) / 1000).toInt()
            delay(200)
        }
    }

    // the reveal holds a moment, then moves on — or ends the game after the last round
    LaunchedEffect(revealed) {
        if (revealed == null) return@LaunchedEffect
        delay(1800)
        if (index + 1 >= questions.size) {
            newRecord = progress.totalPoints > best && progress.totalPoints > 0
            if (newRecord) {
                scope.launch {
                    context.dataStore.edit { it[GameBestScoreKey] = progress.totalPoints }
                }
            }
            phase = GamePhase.RESULT
            restoreQueue()
        } else {
            index += 1
            questionStartMs = System.currentTimeMillis()
            playRound(questions[index])
        }
        revealed = null
        picked = null
    }

    // the daily challenge loads first; "Main lagi" shuffles a fresh game
    LaunchedEffect(Unit) {
        val today = LocalDate.now()
        startGame(dailySeed(today.year, today.monthValue, today.dayOfMonth))
    }

    BackHandler { navController.navigateUp() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        when (phase) {
            GamePhase.LOADING -> CircularProgressIndicator()

            GamePhase.ERROR -> {
                Text(
                    text = stringResource(if (tooFewSongs) R.string.game_need_songs else R.string.game_error),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = {
                    val today = LocalDate.now()
                    startGame(dailySeed(today.year, today.monthValue, today.dayOfMonth))
                }) { Text(stringResource(R.string.game_retry)) }
            }

            GamePhase.PLAYING -> {
                if (questions.isEmpty()) return@Column
                val question = questions[index]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.game_round, index + 1, questions.size),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        text = stringResource(R.string.game_score, progress.totalPoints),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                if (progress.streak >= 2) {
                    Text(
                        text = stringResource(R.string.game_streak, streakMultiplier(progress.streak), progress.streak),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    text = stringResource(R.string.game_guess),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (started) {
                        stringResource(R.string.game_timer, seconds)
                    } else {
                        stringResource(R.string.game_loading_audio)
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
                Spacer(Modifier.height(20.dp))

                if (revealed != null) {
                    // the reveal: the answer's cover and title, right or wrong
                    AsyncImage(
                        model = question.correct.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(140.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp)),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = question.correct.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(if (revealed == true) R.string.game_correct else R.string.game_wrong),
                        color = if (revealed == true) CorrectGreen else WrongRed,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(Modifier.height(20.dp))
                }

                question.options.forEach { option ->
                    val container = when {
                        revealed != null && option.id == question.correct.id -> CorrectGreen
                        revealed != null && option.id == picked -> WrongRed
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val content = if (container == CorrectGreen || container == WrongRed) {
                        Color.White
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Button(
                        onClick = { answer(option) },
                        enabled = revealed == null && started,
                        // the buttons are disabled during the reveal, so those colours need setting too
                        colors = ButtonDefaults.buttonColors(
                            containerColor = container,
                            contentColor = content,
                            disabledContainerColor = container,
                            disabledContentColor = content,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                    ) {
                        Text(option.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            GamePhase.RESULT -> {
                if (newRecord) {
                    Text(
                        text = stringResource(R.string.game_new_record),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    text = stringResource(R.string.game_result_points, progress.totalPoints),
                    style = MaterialTheme.typography.displaySmall,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.game_result_correct, progress.correctCount, questions.size),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.game_best, best),
                    style = MaterialTheme.typography.labelMedium,
                )
                Spacer(Modifier.height(24.dp))
                Button(onClick = {
                    val poster = GameResultPoster.generate(progress, questions.size, newRecord, best)
                    if (!GameResultPoster.saveAndShare(context, poster)) {
                        Toast.makeText(context, context.getString(R.string.game_share_failed), Toast.LENGTH_SHORT).show()
                    }
                }) { Text(stringResource(R.string.game_share)) }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = {
                    startGame((0..Int.MAX_VALUE).random())
                }) { Text(stringResource(R.string.game_again)) }
            }
        }
    }
}
