package com.omoide.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.omoide.app.R
import com.omoide.app.ui.theme.OmoideTextPrimary
import com.omoide.app.ui.theme.OmoideTheme

@Composable
fun OmoideLogo(
  modifier: Modifier = Modifier,
  size: Dp = 36.dp,
  showDarkBadge: Boolean = true,
  tint: Color = OmoideTextPrimary,
) {
  if (showDarkBadge) {
    Box(
      modifier = modifier
        .size(size)
        .clip(CircleShape)
        .background(Color.Black)
        .border(1.dp, Color(0x26FFFFFF), CircleShape)
        .padding(size * 0.18f),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(R.drawable.ic_omoide_logo),
        contentDescription = "Omoide logo",
        colorFilter = ColorFilter.tint(tint),
        modifier = Modifier.fillMaxSize(),
      )
    }
  } else {
    Image(
      painter = painterResource(R.drawable.ic_omoide_logo),
      contentDescription = "Omoide logo",
      colorFilter = ColorFilter.tint(tint),
      modifier = modifier.size(size),
    )
  }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0A0C)
@Composable
private fun OmoideLogoPreview() {
  OmoideTheme {
    Box(modifier = Modifier.padding(16.dp)) {
      OmoideLogo(size = 56.dp, showDarkBadge = true)
    }
  }
}
