package com.omoide.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.omoide.app.core.media.AudioPlaybackState
import com.omoide.app.data.model.AudioMemo
import com.omoide.app.data.model.DayBoardAggregate
import com.omoide.app.data.model.DayEntry
import com.omoide.app.data.model.NoteEntry
import com.omoide.app.data.model.Soundtrack
import com.omoide.app.ui.board.TodaysBoardSection
import com.omoide.app.ui.components.defaultWaveform
import com.omoide.app.ui.theme.OmoideTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class OmoideMuseumUiTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun todaysBoard_displaysSoundtrackMemoNoteAndTriggersActions() {
    val today = LocalDate.of(2026, 9, 26)
    var gridToggled = false
    var soundtrackPlayed = false

    val board = DayBoardAggregate(
      date = today,
      dayEntry = DayEntry(date = today, moodHeadline = "Evening Walk", locationName = "Tokyo"),
      curatedMedia = emptyList(),
      deviceMedia = emptyList(),
      audioMemos = listOf(
        AudioMemo(
          id = "memo_1",
          date = today,
          title = "Evening thoughts",
          filePath = "/test/memo.m4a",
          durationMs = 154_000L,
          amplitudes = defaultWaveform(),
          isLocked = true,
        ),
      ),
      soundtrack = Soundtrack(
        id = "track_1",
        date = today,
        title = "TRACK ONE",
        artist = "ARTIST NAME",
        sourceUri = "content://media/external/audio/1",
        externalLink = null,
        amplitudes = defaultWaveform(42),
        durationMs = 154_000L,
      ),
      notes = listOf(
        NoteEntry(
          id = "note_1",
          date = today,
          bodyText = "Note test entry.",
        ),
      ),
    )

    composeRule.setContent {
      OmoideTheme {
        TodaysBoardSection(
          board = board,
          today = today,
          gridMode = false,
          playback = AudioPlaybackState(),
          unlockedSessionIds = emptySet(),
          onToggleGridMode = { gridToggled = true },
          onMediaClick = {},
          onSetHeroStamp = {},
          onCameraClick = {},
          onPickGalleryClick = {},
          onRecordVoiceClick = {},
          onVoiceMemoAction = {},
          onToggleVoiceLock = {},
          onDeleteVoiceMemo = {},
          onSeekAudio = { _, _ -> },
          onPlaySoundtrack = { soundtrackPlayed = true },
          onEditSoundtrack = {},
          onEditNote = {},
        )
      }
    }

    composeRule.onNodeWithText("Todays Board").assertIsDisplayed()
    composeRule.onNodeWithText("TRACK ONE / ARTIST NAME").assertIsDisplayed()
    composeRule.onNodeWithText("Museum Of Sound").assertIsDisplayed()
    composeRule.onNodeWithText("Note test entry.").assertIsDisplayed()

    composeRule.onNodeWithContentDescription("Switch board layout").performClick()
    composeRule.onNodeWithContentDescription("Play soundtrack").performClick()

    assertTrue(gridToggled)
    assertTrue(soundtrackPlayed)
  }
}
