package com.sevenmovies.app.data

import android.content.Context
import kotlinx.serialization.json.Json

class CatalogRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    val bundle: CatalogBundle by lazy {
        val text = context.assets.open("catalog.json").bufferedReader().use { it.readText() }
        json.decodeFromString(CatalogBundle.serializer(), text)
    }

    val allItems: List<MediaItem> by lazy {
        val map = LinkedHashMap<String, MediaItem>()
        val lists = listOf(
            bundle.heroMovies,
            bundle.heroTv,
            bundle.mostWatched,
            bundle.popularMovies,
            bundle.popularTv,
            bundle.featuredMovies,
            bundle.featuredTv,
            bundle.topRated,
            bundle.discoverMovies,
            bundle.discoverTv
        ) + bundle.genreRails.map { it.items }

        for (list in lists) {
            for (item in list) {
                if (item.id > 0 && item.title.isNotBlank()) {
                    map.putIfAbsent(item.key, item)
                }
            }
        }
        map.values.toList()
    }

    fun findItem(mediaType: String, id: Int): MediaItem? {
        return allItems.firstOrNull { it.mediaType == mediaType && it.id == id }
            ?: allItems.firstOrNull { it.id == id }
    }

    fun getDetail(mediaType: String, id: Int): MediaDetail {
        val exact = bundle.details["${mediaType}_$id"]
        if (exact != null) return exact

        val item = findItem(mediaType, id)
        val fallbackCast = bundle.details.values.firstOrNull { it.cast.isNotEmpty() }?.cast.orEmpty()
        val isTv = mediaType == "tv"
        val fallbackSeasons = if (isTv) {
            listOf(
                SeasonInfo(1, "Season 1", 8, item?.releaseDate ?: "2024-01-01"),
                SeasonInfo(2, "Season 2", 8, "2025-01-01")
            )
        } else emptyList()

        val fallbackEpisodes = if (isTv) {
            val baseBackdrop = item?.backdrop.orEmpty()
            (1..8).map { ep ->
                EpisodeInfo(
                    id = id * 100 + ep,
                    seasonNumber = 1,
                    episodeNumber = ep,
                    name = when (ep) {
                        1 -> "Pilot"
                        2 -> "The Turning Point"
                        3 -> "Shadows & Signals"
                        4 -> "Crossroads"
                        5 -> "Unraveling"
                        6 -> "The Reckoning"
                        7 -> "Before the Storm"
                        else -> "Season Finale"
                    },
                    overview = item?.description?.ifBlank {
                        "A pivotal chapter unfolds as tensions escalate and hidden motives come to light."
                    } ?: "A pivotal chapter unfolds as tensions escalate and hidden motives come to light.",
                    runtime = 46 + (ep % 3) * 4,
                    airDate = item?.releaseDate ?: "2025-03-0$ep",
                    still = baseBackdrop
                )
            }
        } else emptyList()

        val genreNames = item?.genre?.split(",", "&")
            ?.map { it.trim().removeSuffix(" movies").removeSuffix(" TV") }
            ?.filter { it.isNotBlank() && it != "Movie" && it != "TV series" }
            ?.takeIf { it.isNotEmpty() }
            ?: if (isTv) listOf("Drama", "Mystery") else listOf("Action", "Adventure")

        return MediaDetail(
            id = id,
            mediaType = mediaType,
            title = item?.title ?: "Untitled",
            tagline = if (isTv) "Every episode pulls you deeper." else "A quiet place for loud stories.",
            overview = item?.description?.ifBlank {
                "Stream in high definition on Grim with instant resume, custom lists, and multi-server playback."
            } ?: "Stream in high definition on Grim.",
            year = item?.year ?: "2026",
            releaseDate = item?.releaseDate ?: "",
            rating = item?.rating ?: 7.8,
            runtime = if (isTv) 48 else 124,
            certification = if (isTv) "TV-14" else "PG-13",
            genres = genreNames,
            backdrop = item?.backdrop ?: "",
            poster = item?.poster ?: "",
            cast = fallbackCast.take(8),
            seasons = fallbackSeasons,
            episodes = fallbackEpisodes
        )
    }

    fun getRecommendations(mediaType: String, excludeId: Int): List<MediaItem> {
        val pool = if (mediaType == "tv") {
            bundle.popularTv + bundle.featuredTv + bundle.discoverTv
        } else {
            bundle.popularMovies + bundle.featuredMovies + bundle.discoverMovies
        }
        return pool.distinctBy { it.key }.filter { it.id != excludeId }.take(12)
    }

    fun getPerson(id: Int): PersonDetail {
        val exact = bundle.people[id.toString()]
        if (exact != null) return exact

        // Look up cast member across details to synthesize a real profile
        val castMatch = bundle.details.values.flatMap { it.cast }.firstOrNull { it.id == id }
        val known = allItems.take(10).map {
            PersonCredit(
                id = it.id,
                mediaType = it.mediaType,
                title = it.title,
                year = it.year,
                rating = it.rating,
                poster = it.poster,
                backdrop = it.backdrop,
                role = castMatch?.character?.ifBlank { "Starring" } ?: "Starring"
            )
        }
        return PersonDetail(
            id = id,
            name = castMatch?.name ?: "Featured Cast",
            department = "Acting",
            biography = "${castMatch?.name ?: "This artist"} is featured across trending films and series on Grim.",
            birthday = "1990-05-14",
            birthplace = "London, England, UK",
            profile = castMatch?.profile ?: "",
            credits = known
        )
    }

    fun getItemsForGenre(mediaType: String, genreName: String): List<MediaItem> {
        val lower = genreName.lowercase()
        val matchingRail = bundle.genreRails.firstOrNull {
            it.mediaType == mediaType && (it.title.lowercase().contains(lower) || it.slug.lowercase().contains(lower))
        }
        val base = matchingRail?.items.orEmpty()
        val extras = allItems.filter {
            it.mediaType == mediaType && (it.genre.lowercase().contains(lower) || base.isEmpty())
        }
        return (base + extras).distinctBy { it.key }.take(30)
    }

    fun search(query: String): Pair<List<MediaItem>, List<PersonDetail>> {
        val q = query.trim().lowercase()
        if (q.length < 2) return emptyList<MediaItem>() to emptyList()

        val matchedItems = allItems.filter {
            it.title.lowercase().contains(q) ||
                it.genre.lowercase().contains(q) ||
                it.year.contains(q) ||
                it.description.lowercase().contains(q)
        }.take(24)

        val matchedPeople = buildList {
            for (p in bundle.people.values) {
                if (p.name.lowercase().contains(q)) add(p)
            }
            for (d in bundle.details.values) {
                for (c in d.cast) {
                    if (c.name.lowercase().contains(q) && none { it.id == c.id }) {
                        add(
                            PersonDetail(
                                id = c.id,
                                name = c.name,
                                department = "Acting",
                                profile = c.profile,
                                credits = listOf(
                                    PersonCredit(
                                        id = d.id,
                                        mediaType = d.mediaType,
                                        title = d.title,
                                        year = d.year,
                                        rating = d.rating,
                                        poster = d.poster,
                                        backdrop = d.backdrop,
                                        role = c.character
                                    )
                                )
                            )
                        )
                    }
                }
            }
        }.take(6)

        return matchedItems to matchedPeople
    }

    fun filterDiscover(filters: DiscoverFilters): List<MediaItem> {
        val pool = allItems.filter { it.mediaType == filters.mediaType }
        val filtered = pool.filter { item ->
            val genreOk = filters.genre == "All" ||
                item.genre.lowercase().contains(filters.genre.lowercase().substringBefore(" "))
            val ratingMin = when (filters.rating) {
                "5+" -> 5.0
                "6+" -> 6.0
                "7+" -> 7.0
                "8+" -> 8.0
                else -> 0.0
            }
            val ratingOk = item.rating >= ratingMin
            val yearInt = item.year.toIntOrNull() ?: 2025
            val yearOk = when (filters.year) {
                "Any year" -> true
                "2020s" -> yearInt in 2020..2029
                "2010s" -> yearInt in 2010..2019
                "2000s" -> yearInt in 2000..2009
                "1990s" -> yearInt in 1990..1999
                "1980s" -> yearInt in 1980..1989
                "Before 1980" -> yearInt < 1980
                else -> item.year == filters.year
            }
            genreOk && ratingOk && yearOk
        }

        val effective = filtered.ifEmpty { pool }
        return when (filters.sort) {
            "Highest rated" -> effective.sortedByDescending { it.rating }
            "Newest" -> effective.sortedByDescending { it.year.toIntOrNull() ?: 0 }
            "Oldest" -> effective.sortedBy { it.year.toIntOrNull() ?: 9999 }
            "Hidden gems" -> effective.filter { it.rating >= 7.2 }.ifEmpty { effective }.sortedByDescending { it.rating }
            else -> effective
        }
    }

    fun getDownloadSources(title: String): List<DownloadSource> = listOf(
        DownloadSource("$title.2026.1080p.WEB-DL.DDP5.1.H.264", "1080p", "WEB-DL", "2.4 GB", "English 5.1", recommended = true),
        DownloadSource("$title.2026.2160p.UHD.BluRay.HDR10.HEVC", "4K", "BluRay", "9.8 GB", "English Atmos"),
        DownloadSource("$title.2026.1080p.BluRay.x264", "1080p", "BluRay", "4.1 GB", "English 5.1"),
        DownloadSource("$title.2026.720p.WEB-DL.x264", "720p", "WEB-DL", "1.1 GB", "English Stereo"),
        DownloadSource("$title.2026.480p.WEBRip.x264", "480p", "WEBRip", "580 MB", "English Stereo")
    )
}
