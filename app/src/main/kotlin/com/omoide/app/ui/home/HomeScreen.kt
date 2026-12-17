package com.omoide.app.ui.home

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.omoide.app.data.model.HomeDashboardUi
import com.omoide.app.data.model.MediaItem
import com.omoide.app.ui.components.MonochromeStreakPill
import com.omoide.app.ui.components.OmoideLogo
import com.omoide.app.ui.theme.JetBrainsMonoFamily
import com.omoide.app.ui.theme.OmoideBlack
import com.omoide.app.ui.theme.OmoideDivider
import com.omoide.app.ui.theme.OmoideSurfaceDark
import com.omoide.app.ui.theme.OmoideSurfaceElevated
import com.omoide.app.ui.theme.OmoideTextMuted
import com.omoide.app.ui.theme.OmoideTextPrimary
import com.omoide.app.ui.theme.OmoideTextSecondary
import com.omoide.app.ui.theme.OmoideTileEmpty
import com.omoide.app.ui.theme.OmoideWhite
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class TriageBucket {
  ON_THIS_DAY,
  EVERYTHING,
  TODAY,
  YESTERDAY,
  LAST_7_DAYS,
  SCREENSHOTS,
  VIDEOS,
}

@Composable
fun HomeScreen(
  dashboard: HomeDashboardUi,
  hasGalleryPermission: Boolean,
  isPartialGalleryAccess: Boolean,
  onRequestGalleryAccess: () -> Unit,
  onOpenSearch: () -> Unit,
  onOpenQuickAdd: () -> Unit,
  onOpenCamera: () -> Unit,
  onOpenFullGallery: () -> Unit,
  onOpenTriage: (TriageBucket) -> Unit,
  onOpenDayInCalendar: (LocalDate) -> Unit,
) {
  val today = LocalDate.now()
  val yesterday = today.minusDays(1)

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(OmoideBlack)
      .statusBarsPadding(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 106.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    // 1. Header ("Home" + Streak + Search + Quick Add)
    item(key = "home_header", contentType = "header") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          OmoideLogo(size = 32.dp, showDarkBadge = true)
          Spacer(Modifier.width(10.dp))
          Text(
            text = "Home",
            color = OmoideWhite,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          MonochromeStreakPill(streakDays = dashboard.streakDays)
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(OmoideTileEmpty)
              .border(1.dp, OmoideDivider, CircleShape)
              .clickable(onClick = onOpenSearch),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Outlined.Search, contentDescription = "Search", tint = OmoideWhite, modifier = Modifier.size(18.dp))
          }
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(OmoideWhite)
              .clickable(onClick = onOpenQuickAdd),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add memory", tint = OmoideBlack, modifier = Modifier.size(20.dp))
          }
        }
      }
    }

    // Optional Camera Roll Permission Card
    if (!hasGalleryPermission || isPartialGalleryAccess) {
      item(key = "permission_banner", contentType = "banner") {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(OmoideTileEmpty)
            .border(1.dp, OmoideDivider, RoundedCornerShape(16.dp))
            .clickable(onClick = onRequestGalleryAccess)
            .padding(horizontal = 14.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f).padding(end = 10.dp),
          ) {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = OmoideWhite, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(
              text = if (isPartialGalleryAccess) {
                "Partial gallery access — grant full access to organize everything"
              } else {
                "Connect Camera Roll to view & sort your photos"
              },
              color = OmoideTextSecondary,
              fontSize = 12.sp,
            )
          }
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(OmoideWhite)
              .padding(horizontal = 12.dp, vertical = 6.dp),
          ) {
            Text("Allow", color = OmoideBlack, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }

    // 2. Hero Editorial Cards ("On this day" + "Everything")
    item(key = "hero_cards", contentType = "hero") {
      val onThisDayHero = dashboard.onThisDayMedia.firstOrNull()
      val yearsAgoText = onThisDayHero?.let {
        val yrs = ChronoUnit.YEARS.between(it.date, today).coerceAtLeast(1)
        if (yrs == 1L) "1 year ago" else "$yrs years ago"
      } ?: "Memories"
      val onThisDayDate = onThisDayHero?.date?.format(
        DateTimeFormatter.ofPattern("d MMM ''yy", Locale.getDefault()),
      ) ?: today.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))

      val nextUnreviewed = dashboard.unreviewedMedia.firstOrNull()
      val continueDate = nextUnreviewed?.date?.format(
        DateTimeFormatter.ofPattern("d MMM ''yy", Locale.getDefault()),
      ) ?: "Up to date"

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(236.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        HeroMemoryCard(
          titleLine1 = "On",
          titleLine2 = "this",
          titleLine3 = "day",
          italicAccent = true,
          badgeText = "${dashboard.onThisDaySortedPercent}%",
          coverItem = onThisDayHero,
          metaOverline = yearsAgoText,
          metaDate = onThisDayDate,
          metaCount = dashboard.onThisDayMedia.size.toString(),
          onClick = { onOpenTriage(TriageBucket.ON_THIS_DAY) },
          modifier = Modifier.weight(1f),
        )

        HeroMemoryCard(
          titleLine1 = "Every",
          titleLine2 = "thing",
          titleLine3 = null,
          italicAccent = false,
          badgeText = null,
          coverItem = nextUnreviewed,
          metaOverline = if (nextUnreviewed != null) "Continue" else "Complete",
          metaDate = continueDate,
          metaCount = dashboard.unreviewedMedia.size.toString(),
          onClick = { onOpenTriage(TriageBucket.EVERYTHING) },
          modifier = Modifier.weight(1f),
        )
      }
    }

    // 3. Recents ("Today", "Yesterday", "Last 7 days")
    item(key = "recents_section", contentType = "recents") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Recents", color = OmoideWhite, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          RecentBucketCard(
            title = "Today",
            count = dashboard.todayMedia.size,
            dayNumber = today.dayOfMonth.toString(),
            monthShort = today.format(DateTimeFormatter.ofPattern("MMM", Locale.getDefault())).uppercase(Locale.getDefault()),
            showGridGlyph = false,
            coverItem = dashboard.todayMedia.firstOrNull(),
            onClick = {
              if (dashboard.todayMedia.isNotEmpty()) onOpenTriage(TriageBucket.TODAY)
              else onOpenDayInCalendar(today)
            },
            modifier = Modifier.weight(1f),
          )
          RecentBucketCard(
            title = "Yesterday",
            count = dashboard.yesterdayMedia.size,
            dayNumber = yesterday.dayOfMonth.toString(),
            monthShort = yesterday.format(DateTimeFormatter.ofPattern("MMM", Locale.getDefault())).uppercase(Locale.getDefault()),
            showGridGlyph = false,
            coverItem = dashboard.yesterdayMedia.firstOrNull(),
            onClick = {
              if (dashboard.yesterdayMedia.isNotEmpty()) onOpenTriage(TriageBucket.YESTERDAY)
              else onOpenDayInCalendar(yesterday)
            },
            modifier = Modifier.weight(1f),
          )
          RecentBucketCard(
            title = "Last 7 days",
            count = dashboard.last7DaysMedia.size,
            dayNumber = null,
            monthShort = null,
            showGridGlyph = true,
            coverItem = dashboard.last7DaysMedia.firstOrNull(),
            onClick = { onOpenTriage(TriageBucket.LAST_7_DAYS) },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // 4. Utilities Row
    item(key = "utilities_section", contentType = "utilities") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Utilities", color = OmoideWhite, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          UtilityTile(
            title = "Screenshots",
            subtitle = "${dashboard.screenshotsMedia.size} items",
            icon = Icons.Outlined.Screenshot,
            coverUri = dashboard.screenshotsMedia.firstOrNull()?.uri,
            onClick = { onOpenTriage(TriageBucket.SCREENSHOTS) },
          )
          UtilityTile(
            title = "Videos",
            subtitle = "${dashboard.videosMedia.size} clips",
            icon = Icons.Outlined.Videocam,
            coverUri = dashboard.videosMedia.firstOrNull()?.uri,
            onClick = { onOpenTriage(TriageBucket.VIDEOS) },
          )
          UtilityTile(
            title = "All Albums",
            subtitle = "Full grid",
            icon = Icons.Outlined.PhotoLibrary,
            coverUri = dashboard.last7DaysMedia.firstOrNull()?.uri,
            onClick = onOpenFullGallery,
          )
          UtilityTile(
            title = "Stamp Camera",
            subtitle = "Quick shot",
            icon = Icons.Outlined.PhotoCamera,
            coverUri = null,
            onClick = onOpenCamera,
          )
        }
      }
    }
  }
}

@Composable
private fun HeroMemoryCard(
  titleLine1: String,
  titleLine2: String,
  titleLine3: String?,
  italicAccent: Boolean,
  badgeText: String?,
  coverItem: MediaItem?,
  metaOverline: String,
  metaDate: String,
  metaCount: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  Box(
    modifier = modifier
      .fillMaxSize()
      .clip(RoundedCornerShape(20.dp))
      .background(OmoideTileEmpty)
      .border(1.dp, OmoideDivider, RoundedCornerShape(20.dp))
      .clickable(onClick = onClick),
  ) {
    if (coverItem != null) {
      AsyncImage(
        model = ImageRequest.Builder(context)
          .data(Uri.parse(coverItem.uri))
          .size(420)
          .build(),
        contentDescription = titleLine1,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(
                Color.Black.copy(alpha = 0.58f),
                Color.Black.copy(alpha = 0.16f),
                Color.Black.copy(alpha = 0.84f),
              ),
            ),
          ),
      )
    }

    // Headline
    Column(
      modifier = Modifier
        .align(Alignment.TopStart)
        .padding(start = 14.dp, top = 14.dp, end = 48.dp),
    ) {
      val style = if (italicAccent) FontStyle.Italic else FontStyle.Normal
      Text(titleLine1, color = OmoideWhite, fontSize = 26.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, fontStyle = style)
      Text(titleLine2, color = OmoideWhite, fontSize = 26.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, fontStyle = style)
      if (titleLine3 != null) {
        Text(titleLine3, color = OmoideWhite, fontSize = 26.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, fontStyle = style)
      }
    }

    if (badgeText != null) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(12.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(Color(0x99000000))
          .border(1.dp, OmoideDivider, RoundedCornerShape(10.dp))
          .padding(horizontal = 8.dp, vertical = 3.dp),
      ) {
        Text(badgeText, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = OmoideWhite)
      }
    }

    // Bottom Metadata Row with mini preview inset
    Row(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(width = 32.dp, height = 42.dp)
          .clip(RoundedCornerShape(7.dp))
          .background(OmoideSurfaceElevated)
          .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(7.dp)),
      ) {
        if (coverItem != null) {
          AsyncImage(
            model = ImageRequest.Builder(context).data(Uri.parse(coverItem.uri)).size(120).build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
      Spacer(Modifier.width(9.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(metaOverline, color = Color(0xFFD0D0D0), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(metaDate, color = OmoideWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(metaCount, fontFamily = JetBrainsMonoFamily, color = Color(0xFFB8B8B8), fontSize = 11.sp)
      }
    }
  }
}

@Composable
private fun RecentBucketCard(
  title: String,
  count: Int,
  dayNumber: String?,
  monthShort: String?,
  showGridGlyph: Boolean,
  coverItem: MediaItem?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  Column(
    modifier = modifier.clickable(onClick = onClick),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(142.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(OmoideTileEmpty)
        .border(1.dp, OmoideDivider, RoundedCornerShape(14.dp)),
    ) {
      if (coverItem != null) {
        AsyncImage(
          model = ImageRequest.Builder(context).data(Uri.parse(coverItem.uri)).size(260).build(),
          contentDescription = title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = 0.48f), Color.Transparent, Color.Black.copy(alpha = 0.45f)),
              ),
            ),
        )
      }

      if (showGridGlyph) {
        Icon(
          imageVector = Icons.Rounded.GridView,
          contentDescription = null,
          tint = OmoideWhite,
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(9.dp)
            .size(18.dp),
        )
      } else if (dayNumber != null && monthShort != null) {
        Column(
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(8.dp),
        ) {
          Text(dayNumber, color = OmoideWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 15.sp)
          Text(monthShort, color = Color(0xFFD0D0D0), fontSize = 9.sp, fontWeight = FontWeight.Medium)
        }
      }
    }

    Column {
      Text(title, color = OmoideTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Text(count.toString(), fontFamily = JetBrainsMonoFamily, color = OmoideTextSecondary, fontSize = 11.sp)
    }
  }
}

@Composable
private fun UtilityTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  coverUri: String?,
  onClick: () -> Unit,
) {
  val context = LocalContext.current
  Box(
    modifier = Modifier
      .size(width = 122.dp, height = 98.dp)
      .clip(RoundedCornerShape(16.dp))
      .background(OmoideSurfaceDark)
      .border(1.dp, OmoideDivider, RoundedCornerShape(16.dp))
      .clickable(onClick = onClick),
  ) {
    if (coverUri != null) {
      AsyncImage(
        model = ImageRequest.Builder(context).data(Uri.parse(coverUri)).size(220).build(),
        contentDescription = title,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.62f)),
      )
    }

    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = OmoideWhite,
      modifier = Modifier
        .align(Alignment.TopStart)
        .padding(10.dp)
        .size(20.dp),
    )

    Column(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .padding(10.dp),
    ) {
      Text(title, color = OmoideWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
      Text(subtitle, color = OmoideTextSecondary, fontSize = 10.sp, maxLines = 1)
    }
  }
}
