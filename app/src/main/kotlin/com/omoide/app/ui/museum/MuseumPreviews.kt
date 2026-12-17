package com.omoide.app.ui.museum

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.omoide.app.core.media.AudioPlaybackState
import com.omoide.app.data.model.AudioMemo
import com.omoide.app.data.model.DayBoardAggregate
import com.omoide.app.data.model.DayEntry
import com.omoide.app.data.model.NoteEntry
import com.omoide.app.data.model.Soundtrack
import com.omoide.app.ui.board.TodaysBoardSection
import com.omoide.app.ui.components.PostageStampFrame
import com.omoide.app.ui.components.defaultWaveform
import com.omoide.app.ui.theme.OmoideBlack
import com.omoide.app.ui.theme.OmoideTheme
import java.time.LocalDate

@Preview(showBackground = true, backgroundColor = 0xFF0A0A0C)
@Composable
fun PostageStampTilePreview() {
  OmoideTheme {
    Box(
      modifier = Modifier
        .background(OmoideBlack)
        .padding(16.dp),
      contentAlignment = Alignment.Center,
    ) {
      PostageStampFrame(
        date = LocalDate.of(2026, 9, 26),
        isToday = true,
        isSelected = true,
        mediaCount = 2,
        caption = "rainy fit",
        modifier = Modifier.size(64.dp),
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF3A3A3A), Color(0xFF141414)))),
        )
      }
    }
  }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0A0C, widthDp = 390, heightDp = 360)
@Composable
fun TodaysBoardPreview() {
  val today = LocalDate.of(2026, 9, 26)
  OmoideTheme {
    Box(modifier = Modifier.background(OmoideBlack)) {
      TodaysBoardSection(
        board = DayBoardAggregate(
          date = today,
          dayEntry = DayEntry(date = today, moodHeadline = "Quiet Morning", locationName = "Kyoto"),
          curatedMedia = emptyList(),
          deviceMedia = emptyList(),
          audioMemos = listOf(
            AudioMemo(
              id = "m1",
              date = today,
              title = "Evening thoughts",
              filePath = "/storage/emulated/0/Music/memo.m4a",
              durationMs = 154_000L,
              amplitudes = defaultWaveform(19),
              isLocked = true,
            ),
          ),
          soundtrack = Soundtrack(
            id = "s1",
            date = today,
            title = "TRACK TITLE",
            artist = "ARTIST",
            sourceUri = "",
            amplitudes = defaultWaveform(42),
            durationMs = 154_000L,
          ),
          notes = listOf(
            NoteEntry(
              id = "n1",
              date = today,
              bodyText = "Note preview text.",
            ),
          ),
        ),
        today = today,
        gridMode = false,
        playback = AudioPlaybackState(),
        unlockedSessionIds = emptySet(),
        onToggleGridMode = {},
        onMediaClick = {},
        onSetHeroStamp = {},
        onCameraClick = {},
        onPickGalleryClick = {},
        onRecordVoiceClick = {},
        onVoiceMemoAction = {},
        onToggleVoiceLock = {},
        onDeleteVoiceMemo = {},
        onSeekAudio = { _, _ -> },
        onPlaySoundtrack = {},
        onEditSoundtrack = {},
        onEditNote = {},
      )
    }
  }
}
