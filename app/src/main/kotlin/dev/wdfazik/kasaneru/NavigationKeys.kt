package dev.wdfazik.kasaneru

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object Home : NavKey

@Serializable
data class Reader(
  val chapterId: String,
  val jumpToParagraph: Int = -1,
  val initialSearchQuery: String = "",
) : NavKey
