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
    val trailerKey: String = "",
    val cast: List<CastMember> = emptyList(),
    val seasons: List<SeasonInfo> = emptyList(),
    val episodes: List<EpisodeInfo> = emptyList(),
    val recommendations: List<MediaItem> = emptyList()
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

@Serializable
data class ContinueWatchingEntry(
    val item: MediaItem,
    val progress: Float, // 0f..1f
    val currentTimeSec: Double = 0.0,
    val durationSec: Double = 0.0,
    val season: Int? = null,
    val episode: Int? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class NewEpisodeItem(
    val tmdbId: Int,
    val title: String,
    val backdrop: String = "",
    val poster: String = "",
    val season: Int = 1,
    val episode: Int = 1,
    val episodeName: String = "",
    val airDateLabel: String = ""
)

@Serializable
data class CustomList(
    val id: String,
    val name: String,
    val itemKeys: Set<String> = emptySet(),
    val isShared: Boolean = false
)

@Serializable
data class UserSession(
    val name: String,
    val email: String,
    val provider: String = "email" // "email" or "simkl"
)

@Serializable
data class UserSettings(
    val autoNextEpisode: Boolean = true,
    val quality: String = "Auto",
    val heroTrailer: Boolean = true,
    val autoSkipIntro: Boolean = false,
    val showContinueWatching: Boolean = true,
    val watchHistory: Boolean = true,
    val recentSearches: Boolean = true,
    val simklConnected: Boolean = false,
    val backendBaseUrl: String = "https://7movies.mn"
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

data class DiscoverPageResult(
    val items: List<MediaItem>,
    val page: Int,
    val totalPages: Int,
    val totalResults: Int
)

data class DownloadSource(
    val title: String,
    val quality: String,
    val sourceTag: String,
    val size: String,
    val audio: String,
    val token: String = "",
    val recommended: Boolean = false
)

data class PlaybackTokenResponse(
    val token: String,
    val expiresAt: Long = 0L
)

data class SimklPinState(
    val code: String = "",
    val verificationUrl: String = "https://simkl.com/pin",
    val loading: Boolean = false,
    val error: String = ""
)

data class GenreDef(val id: Int, val slug: String, val name: String)
data class LanguageDef(val code: String, val name: String)
data class ServiceDef(val key: String, val name: String)

object GrimCatalogDefs {
    val movieGenres = listOf(
        GenreDef(28, "action", "Action"),
        GenreDef(12, "adventure", "Adventure"),
        GenreDef(16, "animation", "Animation"),
        GenreDef(35, "comedy", "Comedy"),
        GenreDef(80, "crime", "Crime"),
        GenreDef(99, "documentary", "Documentary"),
        GenreDef(18, "drama", "Drama"),
        GenreDef(10751, "family", "Family"),
        GenreDef(14, "fantasy", "Fantasy"),
        GenreDef(36, "history", "History"),
        GenreDef(27, "horror", "Horror"),
        GenreDef(10402, "music", "Music"),
        GenreDef(9648, "mystery", "Mystery"),
        GenreDef(10749, "romance", "Romance"),
        GenreDef(878, "science-fiction", "Science Fiction"),
        GenreDef(10770, "tv-movie", "TV Movie"),
        GenreDef(53, "thriller", "Thriller"),
        GenreDef(10752, "war", "War"),
        GenreDef(37, "western", "Western")
    )

    val tvGenres = listOf(
        GenreDef(10759, "action-adventure", "Action & Adventure"),
        GenreDef(16, "animation", "Animation"),
        GenreDef(35, "comedy", "Comedy"),
        GenreDef(80, "crime", "Crime"),
        GenreDef(99, "documentary", "Documentary"),
        GenreDef(18, "drama", "Drama"),
        GenreDef(10751, "family", "Family"),
        GenreDef(10762, "kids", "Kids"),
        GenreDef(9648, "mystery", "Mystery"),
        GenreDef(10763, "news", "News"),
        GenreDef(10764, "reality", "Reality"),
        GenreDef(10765, "sci-fi-fantasy", "Sci-Fi & Fantasy"),
        GenreDef(10766, "soap", "Soap"),
        GenreDef(10767, "talk", "Talk"),
        GenreDef(10768, "war-politics", "War & Politics"),
        GenreDef(37, "western", "Western")
    )

    val languages = listOf(
        LanguageDef("en", "English"),
        LanguageDef("hi", "Hindi"),
        LanguageDef("ko", "Korean"),
        LanguageDef("ja", "Japanese"),
        LanguageDef("es", "Spanish"),
        LanguageDef("fr", "French"),
        LanguageDef("ta", "Tamil"),
        LanguageDef("te", "Telugu"),
        LanguageDef("ml", "Malayalam"),
        LanguageDef("kn", "Kannada"),
        LanguageDef("bn", "Bengali"),
        LanguageDef("mr", "Marathi"),
        LanguageDef("zh", "Mandarin"),
        LanguageDef("cn", "Cantonese"),
        LanguageDef("th", "Thai"),
        LanguageDef("tr", "Turkish"),
        LanguageDef("it", "Italian"),
        LanguageDef("de", "German"),
        LanguageDef("pt", "Portuguese"),
        LanguageDef("ru", "Russian"),
        LanguageDef("ar", "Arabic"),
        LanguageDef("id", "Indonesian"),
        LanguageDef("tl", "Tagalog"),
        LanguageDef("pl", "Polish"),
        LanguageDef("sv", "Swedish"),
        LanguageDef("da", "Danish"),
        LanguageDef("no", "Norwegian"),
        LanguageDef("nl", "Dutch")
    )

    val services = listOf(
        ServiceDef("netflix", "Netflix"),
        ServiceDef("prime", "Prime Video"),
        ServiceDef("disney", "Disney+"),
        ServiceDef("max", "HBO Max"),
        ServiceDef("apple", "Apple TV+"),
        ServiceDef("hulu", "Hulu"),
        ServiceDef("paramount", "Paramount+"),
        ServiceDef("peacock", "Peacock"),
        ServiceDef("crunchyroll", "Crunchyroll")
    )

    fun genreIdFor(mediaType: String, name: String): Int? {
        val list = if (mediaType == "tv") tvGenres else movieGenres
        val lower = name.trim().lowercase()
        return list.firstOrNull {
            it.name.lowercase() == lower ||
                it.slug == lower ||
                it.name.lowercase().contains(lower) ||
                (lower == "sci-fi" && (it.id == 878 || it.id == 10765))
        }?.id
    }

    fun languageCodeFor(name: String): String? =
        languages.firstOrNull { it.name.equals(name, ignoreCase = true) }?.code

    fun serviceKeyFor(name: String): String? =
        services.firstOrNull { it.name.equals(name, ignoreCase = true) }?.key

    fun lengthKeyFor(label: String): String? = when (label) {
        "Under 90 min", "<30 min", "Episodes under 30 min" -> "short"
        "90 min – 2 hrs", "30–60 min", "30–60 min episodes" -> "mid"
        "Over 2 hrs", "Hour-long", "Hour-long episodes" -> "long"
        else -> null
    }

    fun sortKeyFor(label: String): String = when (label) {
        "Highest rated" -> "rated"
        "Newest" -> "newest"
        "Oldest" -> "oldest"
        "Hidden gems" -> "gems"
        else -> "popular"
    }
}
