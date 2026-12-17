package com.omoide.app

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object MainShellRoute : NavKey

@Serializable
data class TriageRoute(val bucketName: String) : NavKey

@Serializable data object SearchRoute : NavKey

@Serializable data object FullGalleryRoute : NavKey

@Serializable data object SettingsRoute : NavKey

@Serializable
data class ViewerRoute(
  val dateIso: String,
  val mediaId: String,
  val libraryMode: Boolean = false,
) : NavKey
