package com.sevenmovies.app.data

import kotlinx.serialization.Serializable

@Serializable
data class MediaItem(
    val id: Int,
    val title: String,
    val year: String = "",
    val releaseDate: String = "",
    val rating: Double = 0.0,
    val backdrop: String = "",
    val poster: String = "",
    val titledBackdrop: String = "",
    val logo: String = "",
    val mediaType: String = "movie", // "movie" or "tv"
    val genre: String = "",
    val country: String = "",
    val description: String = "",
    val badge: String = ""
) {
    val key: String get() = "${mediaType}_$id"
    val isTv: Boolean get() = mediaType == "tv"
    val typeLabel: String get() = if (isTv) "Show" else "Movie"
    val cardImage: String get() = poster.ifBlank { backdrop }
    val heroImage: String get() = backdrop.ifBlank { poster }
}

@Serializable
data class GenreRail(
    val title: String,
    val slug: String = "",
    val mediaType: String = "movie",
    val items: List<MediaItem> = emptyList()
)

@Serializable
data class CastMember(
    val id: Int,
    val name: String,
    val character: String = "",
    val profile: String = ""
)

@Serializable
data class SeasonInfo(
    val seasonNumber: Int,
    val name: String,
    val episodeCount: Int = 0,
    val airDate: String = ""
)

@Serializable
data class EpisodeInfo(
    val id: Int,
    val seasonNumber: Int = 1,
    val episodeNumber: Int = 1,
    val name: String,
    val overview: String = "",
    val runtime: Int = 42,
    val airDate: String = "",
    val still: String = ""
)

@Serializable
data class MediaDetail(
    val id: Int,
    val mediaType: String = "movie",
    val title: String,
    val tagline: String = "",
    val overview: String = "",
    val year: String = "",
    val releaseDate: String = "",
    val rating: Double = 0.0,
    val runtime: Int = 0,
    val certification: String = "",
    val genres: List<String> = emptyList(),
    val backdrop: String = "",
    val poster: String = "",
    val cast: List<CastMember> = emptyList(),
    val seasons: List<SeasonInfo> = emptyList(),
    val episodes: List<EpisodeInfo> = emptyList()
)

@Serializable
data class PersonCredit(
    val id: Int,
    val mediaType: String = "movie",
    val title: String,
    val year: String = "",
    val rating: Double = 0.0,
    val poster: String = "",
    val backdrop: String = "",
    val role: String = ""
)

@Serializable
data class PersonDetail(
    val id: Int,
    val name: String,
    val department: String = "Acting",
    val biography: String = "",
    val birthday: String = "",
    val birthplace: String = "",
    val profile: String = "",
    val credits: List<PersonCredit> = emptyList()
)

@Serializable
data class CatalogBundle(
    val heroMovies: List<MediaItem> = emptyList(),
    val heroTv: List<MediaItem> = emptyList(),
    val mostWatched: List<MediaItem> = emptyList(),
    val popularMovies: List<MediaItem> = emptyList(),
    val popularTv: List<MediaItem> = emptyList(),
    val featuredMovies: List<MediaItem> = emptyList(),
    val featuredTv: List<MediaItem> = emptyList(),
    val topRated: List<MediaItem> = emptyList(),
    val discoverMovies: List<MediaItem> = emptyList(),
    val discoverTv: List<MediaItem> = emptyList(),
    val genreRails: List<GenreRail> = emptyList(),
    val details: Map<String, MediaDetail> = emptyMap(),
    val people: Map<String, PersonDetail> = emptyMap()
)

data class ContinueWatchingEntry(
    val item: MediaItem,
    val progress: Float, // 0f..1f
    val season: Int? = null,
    val episode: Int? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

data class CustomList(
    val id: String,
    val name: String,
    val itemKeys: Set<String> = emptySet(),
    val isShared: Boolean = false
)

data class UserSession(
    val name: String,
    val email: String,
    val provider: String = "email" // "email" or "simkl"
)

data class UserSettings(
    val autoNextEpisode: Boolean = true,
    val quality: String = "Auto",
    val heroTrailer: Boolean = true,
    val autoSkipIntro: Boolean = false,
    val showContinueWatching: Boolean = true,
    val watchHistory: Boolean = true,
    val recentSearches: Boolean = true,
    val simklConnected: Boolean = false
)

data class DiscoverFilters(
    val mediaType: String = "movie", // "movie" or "tv"
    val genre: String = "All",
    val year: String = "Any year",
    val rating: String = "Any rating",
    val language: String = "Any language",
    val length: String = "Any length",
    val service: String = "Any service",
    val sort: String = "Most popular"
)

data class DownloadSource(
    val title: String,
    val quality: String,
    val sourceTag: String,
    val size: String,
    val audio: String,
    val recommended: Boolean = false
)
