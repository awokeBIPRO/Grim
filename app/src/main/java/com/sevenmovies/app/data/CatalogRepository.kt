package com.sevenmovies.app.data

import android.content.Context
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

class CatalogRepository(
    private val context: Context,
    val localStore: LocalStore,
    val api: GrimApiClient
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    val bundle: CatalogBundle by lazy {
        val text = context.assets.open("catalog.json").bufferedReader().use { it.readText() }
        json.decodeFromString(CatalogBundle.serializer(), text)
    }

    private val dynamicItems = ConcurrentHashMap<String, MediaItem>()
    private val detailCache = ConcurrentHashMap<String, MediaDetail>()
    private val seasonCache = ConcurrentHashMap<String, List<EpisodeInfo>>()
    private val personCache = ConcurrentHashMap<Int, PersonDetail>()

    init {
        localStore.loadSavedItems().forEach { (k, v) -> dynamicItems[k] = v }
    }

    fun rememberItems(items: Collection<MediaItem>) {
        items.forEach { if (it.id > 0 && it.title.isNotBlank()) dynamicItems[it.key] = it }
    }

    fun rememberItem(item: MediaItem) {
        if (item.id > 0 && item.title.isNotBlank()) dynamicItems[item.key] = item
    }

    val allItems: List<MediaItem>
        get() {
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
            for ((k, v) in dynamicItems) {
                map.putIfAbsent(k, v)
            }
            return map.values.toList()
        }

    fun findItem(mediaType: String, id: Int): MediaItem? {
        val key = "${mediaType}_$id"
        dynamicItems[key]?.let { return it }
        return allItems.firstOrNull { it.mediaType == mediaType && it.id == id }
            ?: allItems.firstOrNull { it.id == id }
    }

    fun getDetailSync(mediaType: String, id: Int): MediaDetail {
        val key = "${mediaType}_$id"
        detailCache[key]?.let { return it }
        bundle.details[key]?.let { return it }

        val item = findItem(mediaType, id)
        val isTv = mediaType == "tv"
        val genreNames = item?.genre?.split(",", "&")
            ?.map { it.trim().removeSuffix(" movies").removeSuffix(" TV") }
            ?.filter { it.isNotBlank() && it != "Movie" && it != "TV series" }
            ?.takeIf { it.isNotEmpty() }
            ?: emptyList()

        return MediaDetail(
            id = id,
            mediaType = mediaType,
            title = item?.title ?: "Loading...",
            tagline = "",
            overview = item?.description.orEmpty(),
            year = item?.year.orEmpty(),
            releaseDate = item?.releaseDate.orEmpty(),
            rating = item?.rating ?: 0.0,
            runtime = 0,
            certification = if (isTv) "TV-14" else "PG-13",
            genres = genreNames,
            backdrop = item?.backdrop.orEmpty(),
            poster = item?.poster.orEmpty(),
            cast = emptyList(),
            seasons = if (isTv) listOf(SeasonInfo(1, "Season 1", 0)) else emptyList(),
            episodes = emptyList(),
            recommendations = getLocalRecommendations(mediaType, id)
        )
    }

    suspend fun loadDetailLive(mediaType: String, id: Int): MediaDetail {
        val key = "${mediaType}_$id"
        detailCache[key]?.let { return it }

        val live = api.fetchMediaDetail(mediaType, id)
        if (live != null) {
            val recs = live.recommendations.ifEmpty { getLocalRecommendations(mediaType, id) }
            val enriched = live.copy(recommendations = recs)
            detailCache[key] = enriched
            rememberItems(recs)
            rememberItem(
                MediaItem(
                    id = enriched.id,
                    title = enriched.title,
                    year = enriched.year,
                    releaseDate = enriched.releaseDate,
                    rating = enriched.rating,
                    backdrop = enriched.backdrop,
                    poster = enriched.poster,
                    mediaType = enriched.mediaType,
                    description = enriched.overview
                )
            )
            if (enriched.episodes.isNotEmpty()) {
                val sNum = enriched.episodes.first().seasonNumber
                seasonCache["${id}_$sNum"] = enriched.episodes
            }
            return enriched
        }

        // Fall back to bundled detail if offline
        return getDetailSync(mediaType, id)
    }

    suspend fun loadSeasonEpisodesLive(tvId: Int, seasonNumber: Int): List<EpisodeInfo> {
        val key = "${tvId}_$seasonNumber"
        seasonCache[key]?.let { return it }

        val live = api.fetchSeasonEpisodes(tvId, seasonNumber)
        if (!live.isNullOrEmpty()) {
            seasonCache[key] = live
            return live
        }

        val fallbackDetail = bundle.details["tv_$tvId"]
        return fallbackDetail?.episodes?.filter { it.seasonNumber == seasonNumber }.orEmpty()
    }

    fun getLocalRecommendations(mediaType: String, excludeId: Int): List<MediaItem> {
        val pool = if (mediaType == "tv") {
            bundle.popularTv + bundle.featuredTv + bundle.discoverTv
        } else {
            bundle.popularMovies + bundle.featuredMovies + bundle.discoverMovies
        }
        return pool.distinctBy { it.key }.filter { it.id != excludeId }.take(12)
    }

    fun getPersonSync(id: Int): PersonDetail {
        personCache[id]?.let { return it }
        bundle.people[id.toString()]?.let { return it }
        val castMatch = (detailCache.values + bundle.details.values)
            .flatMap { it.cast }
            .firstOrNull { it.id == id }
        return PersonDetail(
            id = id,
            name = castMatch?.name ?: "Loading...",
            department = "Acting",
            biography = "",
            profile = castMatch?.profile.orEmpty(),
            credits = emptyList()
        )
    }

    suspend fun loadPersonLive(id: Int): PersonDetail {
        personCache[id]?.let { return it }
        val live = api.fetchPersonDetail(id)
        if (live != null) {
            personCache[id] = live
            return live
        }
        return getPersonSync(id)
    }

    suspend fun searchLive(query: String): Pair<List<MediaItem>, List<PersonDetail>> {
        val live = api.fetchSearch(query)
        if (live != null) {
            rememberItems(live.first)
            return live
        }
        return searchLocal(query)
    }

    fun searchLocal(query: String): Pair<List<MediaItem>, List<PersonDetail>> {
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
                        add(PersonDetail(id = c.id, name = c.name, department = "Acting", profile = c.profile))
                    }
                }
            }
        }.take(6)
        return matchedItems to matchedPeople
    }

    suspend fun discoverLive(filters: DiscoverFilters, page: Int = 1): DiscoverPageResult {
        val live = api.fetchDiscover(filters, page)
        if (live != null) {
            rememberItems(live.items)
            return live
        }
        val local = filterDiscoverLocal(filters)
        return DiscoverPageResult(
            items = if (page == 1) local else emptyList(),
            page = page,
            totalPages = 1,
            totalResults = local.size
        )
    }

    fun filterDiscoverLocal(filters: DiscoverFilters): List<MediaItem> {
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
                "1970s" -> yearInt in 1970..1979
                "Before 1970", "Before 1980" -> yearInt < 1970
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

    suspend fun loadGenreItemsLive(mediaType: String, genreName: String, page: Int = 1): DiscoverPageResult {
        val filters = DiscoverFilters(mediaType = mediaType, genre = genreName)
        val live = api.fetchDiscover(filters, page)
        if (live != null && live.items.isNotEmpty()) {
            rememberItems(live.items)
            return live
        }
        val local = getItemsForGenreLocal(mediaType, genreName)
        return DiscoverPageResult(
            items = if (page == 1) local else emptyList(),
            page = page,
            totalPages = 1,
            totalResults = local.size
        )
    }

    fun getItemsForGenreLocal(mediaType: String, genreName: String): List<MediaItem> {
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
}
