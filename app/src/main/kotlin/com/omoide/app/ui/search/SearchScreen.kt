package com.omoide.app.ui.search

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.omoide.app.data.model.SearchFilter
import com.omoide.app.data.model.SearchResultItem
import com.omoide.app.data.model.SearchResultType
import com.omoide.app.data.repository.OmoideRepository
import com.omoide.app.ui.theme.OmoideAccentOrange
import com.omoide.app.ui.theme.OmoideBlack
import com.omoide.app.ui.theme.OmoideSurfaceElevated
import com.omoide.app.ui.theme.OmoideTextMuted
import com.omoide.app.ui.theme.OmoideTextPrimary
import com.omoide.app.ui.theme.OmoideTextSecondary
import com.omoide.app.ui.theme.OmoideTileEmpty
import java.time.LocalDate

@Composable
fun SearchScreen(
  repository: OmoideRepository,
  onBack: () -> Unit,
  onSelectDate: (LocalDate) -> Unit,
  onSelectMedia: (date: LocalDate, mediaId: String) -> Unit,
) {
  var query by remember { mutableStateOf("") }
  var filter by remember { mutableStateOf(SearchFilter.ALL) }
  val focusRequester = remember { FocusRequester() }

  val results by remember(query, filter) {
    repository.searchMemories(query, filter)
  }.collectAsStateWithLifecycle(initialValue = emptyList())

  LaunchedEffect(Unit) {
    focusRequester.requestFocus()
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(OmoideBlack)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Top Search Input Bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = OmoideTextPrimary)
      }
      Row(
        modifier = Modifier
          .weight(1f)
          .height(46.dp)
          .clip(RoundedCornerShape(23.dp))
          .background(OmoideTileEmpty)
          .border(1.dp, Color(0x1EFFFFFF), RoundedCornerShape(23.dp))
          .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = OmoideTextSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f)) {
          if (query.isEmpty()) {
            Text("Search captions, Lagos, songs, notes...", color = OmoideTextMuted, fontSize = 14.sp)
          }
          BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = TextStyle(color = OmoideTextPrimary, fontSize = 14.sp),
            cursorBrush = SolidColor(OmoideAccentOrange),
            modifier = Modifier
              .fillMaxWidth()
              .focusRequester(focusRequester),
          )
        }
        if (query.isNotEmpty()) {
          IconButton(onClick = { query = "" }, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Outlined.Close, contentDescription = "Clear", tint = OmoideTextSecondary, modifier = Modifier.size(16.dp))
          }
        }
      }
    }

    // Filter chips
    val chipLabels = listOf(
      SearchFilter.ALL to "All",
      SearchFilter.PHOTOS to "Photos",
      SearchFilter.AUDIO to "Voice",
      SearchFilter.SOUNDTRACKS to "Sound",
      SearchFilter.NOTES to "Stories & Notes",
      SearchFilter.LOCKED to "Locked",
    )
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      chipLabels.forEach { (f, label) ->
        FilterChip(
          selected = filter == f,
          onClick = { filter = f },
          label = { Text(label, fontSize = 12.sp) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = OmoideAccentOrange,
            selectedLabelColor = Color.White,
            containerColor = OmoideTileEmpty,
            labelColor = OmoideTextSecondary,
          ),
        )
      }
    }

    if (results.isEmpty()) {
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
          text = if (query.isBlank()) "No indexed memories yet" else "No matches for \"$query\"",
          color = OmoideTextSecondary,
          fontSize = 14.sp,
        )
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(results, key = { "${it.type}_${it.id}" }) { hit ->
          SearchResultRow(
            item = hit,
            onClick = {
              if (hit.type == SearchResultType.PHOTO && !hit.isLocked) {
                onSelectMedia(hit.date, hit.id)
              } else {
                onSelectDate(hit.date)
              }
            },
          )
        }
      }
    }
  }
}

@Composable
private fun SearchResultRow(
  item: SearchResultItem,
  onClick: () -> Unit,
) {
  val context = LocalContext.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(OmoideTileEmpty)
      .clickable(onClick = onClick)
      .padding(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(48.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(OmoideSurfaceElevated),
      contentAlignment = Alignment.Center,
    ) {
      if (item.thumbnailUri != null && !item.isLocked) {
        AsyncImage(
          model = ImageRequest.Builder(context).data(Uri.parse(item.thumbnailUri)).size(160).build(),
          contentDescription = item.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        val icon = when (item.type) {
          SearchResultType.PHOTO -> Icons.Outlined.Photo
          SearchResultType.DAY_STORY -> Icons.Outlined.WbSunny
          SearchResultType.AUDIO_MEMO -> Icons.Outlined.Mic
          SearchResultType.SOUNDTRACK -> Icons.Outlined.Headphones
          SearchResultType.NOTE -> Icons.Outlined.EditNote
        }
        Icon(icon, contentDescription = null, tint = OmoideAccentOrange, modifier = Modifier.size(22.dp))
      }
    }
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(item.title, color = OmoideTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Text(item.subtitle, color = OmoideTextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    if (item.isLocked) {
      Icon(Icons.Outlined.Lock, contentDescription = "Locked", tint = OmoideAccentOrange, modifier = Modifier.size(16.dp))
    }
  }
}
