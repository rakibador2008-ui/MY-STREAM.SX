package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object SearchRoute

@Serializable
object LibraryRoute

@Serializable
object DownloadsRoute

@Serializable
object RepositoriesRoute

@Serializable
data class ExtensionsRoute(val repositoryUrl: String)

@Serializable
object SettingsRoute

@Serializable
data class DetailsRoute(
  val providerId: String,
  val mediaId: String,
)

@Serializable
data class PlayerRoute(
  val providerId: String,
  val mediaId: String,
  val episodeId: String? = null,
  val sourceIndex: Int = 0,
  val localFilePath: String? = null,
  val localTitle: String? = null,
)
