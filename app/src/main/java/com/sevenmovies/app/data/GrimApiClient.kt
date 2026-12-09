package com.sevenmovies.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class PersistentCookieJar(private val localStore: LocalStore) : CookieJar {
    private val lock = Any()
    private val store = mutableMapOf<String, MutableList<Cookie>>()

    init {
        val raw = localStore.loadCookies()
        for ((host, serializedList) in raw) {
            val url = HttpUrl.Builder().scheme("https").host(host).build()
            val parsed = serializedList.mapNotNull { Cookie.parse(url, it) }.toMutableList()
            if (parsed.isNotEmpty()) store[host] = parsed
        }
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        synchronized(lock) {
            val host = url.host
            val current = store.getOrPut(host) { mutableListOf() }
            for (c in cookies) {
                current.removeAll { it.name == c.name && it.path == c.path }
                if (c.expiresAt > System.currentTimeMillis()) {
                    current.add(c)
                }
            }
            persist()
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val list = store[url.host] ?: return emptyList()
            list.removeAll { it.expiresAt <= now }
            return list.filter { it.matches(url) }
        }
    }

    fun clearAll() {
        synchronized(lock) {
            store.clear()
            localStore.saveCookies(emptyMap())
        }
    }

    private fun persist() {
        val out = store.mapValues { (_, list) -> list.map { it.toString() } }
        localStore.saveCookies(out)
    }
}

class GrimApiClient(private val localStore: LocalStore) {
    private val cookieJar = PersistentCookieJar(localStore)
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val client = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    @Volatile
    var baseUrl: String = localStore.loadSettings().backendBaseUrl.trimEnd('/').ifBlank { "https://7movies.mn" }

    private val browserUa =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun buildRequest(
        pathAndQuery: String,
        method: String = "GET",
        jsonBody: String? = null,
        refererPath: String = "/",
        extraHeaders: Map<String, String> = emptyMap()
    ): Request {
        val origin = baseUrl.trimEnd('/')
        val fullUrl = if (pathAndQuery.startsWith("http")) pathAndQuery else "$origin$pathAndQuery"
        val builder = Request.Builder()
            .url(fullUrl)
            .header("User-Agent", browserUa)
            .header("Accept", "*/*")
            .header("Origin", origin)
            .header("Referer", "$origin$refererPath")
            .header("Sec-Fetch-Site", "same-origin")
            .header("Sec-Fetch-Mode", "cors")
            .header("Sec-Fetch-Dest", "empty")

        extraHeaders.forEach { (k, v) -> builder.header(k, v) }

        val body = jsonBody?.toRequestBody(jsonMediaType)
        when (method.uppercase()) {
            "POST" -> builder.post(body ?: "{}".toRequestBody(jsonMediaType))
            "PATCH" -> builder.patch(body ?: "{}".toRequestBody(jsonMediaType))
            "DELETE" -> if (body != null) builder.delete(body) else builder.delete()
            else -> builder.get()
        }
        return builder.build()
    }

    private suspend fun executeString(request: Request): Pair<Int, String?> = withContext(Dispatchers.IO) {
        runCatching {
            client.newCall(request).execute().use { resp ->
                resp.code to resp.body?.string()
            }
        }.getOrElse { -1 to null }
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    // =========================================================================
    // 1. Live Discover (/api/discover)
    // =========================================================================
    suspend fun fetchDiscover(filters: DiscoverFilters, page: Int = 1): DiscoverPageResult? {
        val params = mutableListOf<String>()
        if (filters.mediaType == "tv") params.add("type=tv")
        if (filters.genre != "All") {
            GrimCatalogDefs.genreIdFor(filters.mediaType, filters.genre)?.let { params.add("genre=$it") }
        }
        if (filters.year != "Any year") {
            val y = if (filters.year == "Before 1970" || filters.year == "Before 1980") "older" else filters.year
            params.add("year=${enc(y)}")
        }
        if (filters.rating != "Any rating") {
            val r = filters.rating.removeSuffix("+")
            params.add("rating=$r")
        }
        if (filters.language != "Any language") {
            GrimCatalogDefs.languageCodeFor(filters.language)?.let { params.add("lang=$it") }
        }
        if (filters.length != "Any length") {
            GrimCatalogDefs.lengthKeyFor(filters.length)?.let { params.add("length=$it") }
        }
        if (filters.service != "Any service") {
            GrimCatalogDefs.serviceKeyFor(filters.service)?.let { params.add("service=$it") }
        }
        val sortKey = GrimCatalogDefs.sortKeyFor(filters.sort)
        if (sortKey != "popular") params.add("sort=$sortKey")
        params.add("page=$page")

        val (code, body) = executeString(buildRequest("/api/discover?${params.joinToString("&")}", refererPath = "/discover"))
        if (code !in 200..299 || body.isNullOrBlank()) return null

        return runCatching {
            val obj = json.parseToJsonElement(body).jsonObject
            val items = obj["items"]?.jsonArray?.mapNotNull { parseMediaItem(it.jsonObject, filters.mediaType) }.orEmpty()
            DiscoverPageResult(
                items = items,
                page = obj["page"]?.jsonPrimitive?.intOrNull ?: page,
                totalPages = obj["totalPages"]?.jsonPrimitive?.intOrNull ?: 1,
                totalResults = obj["totalResults"]?.jsonPrimitive?.intOrNull ?: items.size
            )
        }.getOrNull()
    }

    // =========================================================================
    // 2. Live Search (/api/search?v=5&q=...)
    // =========================================================================
    suspend fun fetchSearch(query: String): Pair<List<MediaItem>, List<PersonDetail>>? {
        val q = query.trim()
        if (q.length < 2) return emptyList<MediaItem>() to emptyList()
        val (code, body) = executeString(buildRequest("/api/search?v=5&q=${enc(q)}"))
        if (code !in 200..299 || body.isNullOrBlank()) return null

        return runCatching {
            val obj = json.parseToJsonElement(body).jsonObject
            val items = obj["results"]?.jsonArray?.mapNotNull { parseMediaItem(it.jsonObject, "movie") }.orEmpty()
            val people = obj["people"]?.jsonArray?.mapNotNull { el ->
                val p = el.jsonObject
                val id = p["id"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                val name = p["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val knownFor = p["knownFor"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
                PersonDetail(
                    id = id,
                    name = name,
                    department = p["department"]?.jsonPrimitive?.contentOrNull?.ifBlank { "Acting" } ?: "Acting",
                    profile = p["profile"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    biography = if (knownFor.isNotEmpty()) "Known for: ${knownFor.joinToString(", ")}" else ""
                )
            }.orEmpty()
            items to people
        }.getOrNull()
    }

    // =========================================================================
    // 3. Live Catalog-More Infinite Rails (/api/catalog-more)
    // =========================================================================
    suspend fun fetchCatalogMore(offset: Int, skipTitles: List<String>): Pair<List<GenreRail>, Boolean>? {
        val skipParam = if (skipTitles.isNotEmpty()) "&skip=${enc(skipTitles.joinToString(","))}" else ""
        val (code, body) = executeString(buildRequest("/api/catalog-more?offset=$offset&count=4$skipParam"))
        if (code !in 200..299 || body.isNullOrBlank()) return null

        return runCatching {
            val obj = json.parseToJsonElement(body).jsonObject
            val hasMore = obj["hasMore"]?.jsonPrimitive?.booleanOrNull ?: true
            val rows = obj["rows"]?.jsonArray?.mapNotNull { el ->
                val r = el.jsonObject
                val title = r["title"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val items = r["items"]?.jsonArray?.mapNotNull { parseMediaItem(it.jsonObject, "movie") }.orEmpty()
                if (items.isEmpty()) return@mapNotNull null
                GenreRail(
                    title = title,
                    slug = title.lowercase().replace(" movies", "").replace(" tv", "").replace(" ", "-"),
                    mediaType = items.first().mediaType,
                    items = items
                )
            }.orEmpty()
            rows to hasMore
        }.getOrNull()
    }

    // =========================================================================
    // 4. Live Movie & TV Full Detail (/api/tmdb?path=/{type}/{id})
    // =========================================================================
    suspend fun fetchMediaDetail(mediaType: String, id: Int): MediaDetail? {
        val cleanType = if (mediaType == "tv") "tv" else "movie"
        val (code, body) = executeString(
            buildRequest("/api/tmdb?path=/$cleanType/$id", refererPath = "/$cleanType/$id")
        )
        if (code !in 200..299 || body.isNullOrBlank()) return null

        val detail = runCatching {
            val d = json.parseToJsonElement(body).jsonObject
            val title = d["title"]?.jsonPrimitive?.contentOrNull
                ?: d["name"]?.jsonPrimitive?.contentOrNull
                ?: return@runCatching null
            val releaseDate = d["release_date"]?.jsonPrimitive?.contentOrNull
                ?: d["first_air_date"]?.jsonPrimitive?.contentOrNull
                ?: ""
            val year = if (releaseDate.length >= 4) releaseDate.take(4) else ""
            val runtime = d["runtime"]?.jsonPrimitive?.intOrNull
                ?: d["episode_run_time"]?.jsonArray?.firstOrNull()?.jsonPrimitive?.intOrNull
                ?: 0
            val genres = d["genres"]?.jsonArray?.mapNotNull {
                it.jsonObject["name"]?.jsonPrimitive?.contentOrNull
            }.orEmpty()

            val bp = d["backdrop_path"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val pp = d["poster_path"]?.jsonPrimitive?.contentOrNull.orEmpty()

            val cast = d["credits"]?.jsonObject?.get("cast")?.jsonArray?.take(14)?.mapNotNull { c ->
                val co = c.jsonObject
                val cid = co["id"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                val cname = co["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val cprof = co["profile_path"]?.jsonPrimitive?.contentOrNull.orEmpty()
                CastMember(
                    id = cid,
                    name = cname,
                    character = co["character"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    profile = if (cprof.isNotBlank()) "https://image.tmdb.org/t/p/w185$cprof" else ""
                )
            }.orEmpty()

            val seasons = d["seasons"]?.jsonArray?.mapNotNull { s ->
                val so = s.jsonObject
                val num = so["season_number"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                if (num <= 0) return@mapNotNull null
                SeasonInfo(
                    seasonNumber = num,
                    name = so["name"]?.jsonPrimitive?.contentOrNull ?: "Season $num",
                    episodeCount = so["episode_count"]?.jsonPrimitive?.intOrNull ?: 0,
                    airDate = so["air_date"]?.jsonPrimitive?.contentOrNull.orEmpty()
                )
            }.orEmpty()

            val trailerKey = d["videos"]?.jsonObject?.get("results")?.jsonArray
                ?.mapNotNull { it.jsonObject }
                ?.firstOrNull {
                    it["site"]?.jsonPrimitive?.contentOrNull.equals("YouTube", ignoreCase = true) &&
                        (it["type"]?.jsonPrimitive?.contentOrNull.equals("Trailer", ignoreCase = true) ||
                            it["type"]?.jsonPrimitive?.contentOrNull.equals("Teaser", ignoreCase = true))
                }?.get("key")?.jsonPrimitive?.contentOrNull.orEmpty()

            val recommendations = d["recommendations"]?.jsonObject?.get("results")?.jsonArray
                ?.take(18)
                ?.mapNotNull { r ->
                    val ro = r.jsonObject
                    val rid = ro["id"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                    val rtitle = ro["title"]?.jsonPrimitive?.contentOrNull
                        ?: ro["name"]?.jsonPrimitive?.contentOrNull
                        ?: return@mapNotNull null
                    val rdate = ro["release_date"]?.jsonPrimitive?.contentOrNull
                        ?: ro["first_air_date"]?.jsonPrimitive?.contentOrNull
                        ?: ""
                    val rtype = ro["media_type"]?.jsonPrimitive?.contentOrNull ?: cleanType
                    val rposter = ro["poster_path"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val rback = ro["backdrop_path"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    MediaItem(
                        id = rid,
                        title = rtitle,
                        year = if (rdate.length >= 4) rdate.take(4) else "",
                        releaseDate = rdate,
                        rating = ro["vote_average"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                        poster = if (rposter.isNotBlank()) "https://image.tmdb.org/t/p/w500$rposter" else "",
                        backdrop = if (rback.isNotBlank()) "https://image.tmdb.org/t/p/w780$rback" else "",
                        mediaType = rtype,
                        description = ro["overview"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    )
                }.orEmpty()

            val cert = extractCertification(d, cleanType)

            MediaDetail(
                id = id,
                mediaType = cleanType,
                title = title,
                tagline = d["tagline"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                overview = d["overview"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                year = year,
                releaseDate = releaseDate,
                rating = d["vote_average"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                runtime = runtime,
                certification = cert,
                genres = genres,
                backdrop = if (bp.isNotBlank()) "https://image.tmdb.org/t/p/w1280$bp" else "",
                poster = if (pp.isNotBlank()) "https://image.tmdb.org/t/p/w500$pp" else "",
                trailerKey = trailerKey,
                cast = cast,
                seasons = seasons,
                episodes = emptyList(),
                recommendations = recommendations
            )
        }.getOrNull() ?: return null

        // If TV show, immediately fetch Season 1 episodes live
        return if (cleanType == "tv") {
            val firstSeason = detail.seasons.firstOrNull()?.seasonNumber ?: 1
            val eps = fetchSeasonEpisodes(id, firstSeason).orEmpty()
            detail.copy(episodes = eps)
        } else {
            detail
        }
    }

    // =========================================================================
    // 5. Live TV Season Episodes (/api/tv/{id}/season/{season})
    // =========================================================================
    suspend fun fetchSeasonEpisodes(tvId: Int, seasonNumber: Int): List<EpisodeInfo>? {
        val (code, body) = executeString(
            buildRequest("/api/tv/$tvId/season/$seasonNumber", refererPath = "/tv/$tvId")
        )
        if (code !in 200..299 || body.isNullOrBlank()) return null

        return runCatching {
            val obj = json.parseToJsonElement(body).jsonObject
            obj["episodes"]?.jsonArray?.mapNotNull { el ->
                val ep = el.jsonObject
                val num = ep["episode_number"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                val stillPath = ep["still_path"]?.jsonPrimitive?.contentOrNull.orEmpty()
                EpisodeInfo(
                    id = ep["id"]?.jsonPrimitive?.intOrNull ?: (tvId * 1000 + seasonNumber * 100 + num),
                    seasonNumber = ep["season_number"]?.jsonPrimitive?.intOrNull ?: seasonNumber,
                    episodeNumber = num,
                    name = ep["name"]?.jsonPrimitive?.contentOrNull ?: "Episode $num",
                    overview = ep["overview"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    runtime = ep["runtime"]?.jsonPrimitive?.intOrNull ?: 44,
                    airDate = ep["air_date"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    still = if (stillPath.isNotBlank()) "https://image.tmdb.org/t/p/w300$stillPath" else ""
                )
            }
        }.getOrNull()
    }

    // =========================================================================
    // 6. Live Person Detail (GET /person/{id} with RSC: 1)
    // =========================================================================
    suspend fun fetchPersonDetail(personId: Int): PersonDetail? {
        val (code, body) = executeString(
            buildRequest(
                "/person/$personId",
                refererPath = "/person/$personId",
                extraHeaders = mapOf("RSC" to "1")
            )
        )
        if (code !in 200..299 || body.isNullOrBlank()) return null

        return runCatching {
            val marker = "\"person\":{"
            val idx = body.indexOf(marker)
            if (idx < 0) return@runCatching null
            val objStart = body.indexOf('{', idx + 8)
            if (objStart < 0) return@runCatching null
            val rawObj = extractBalancedJsonObject(body, objStart) ?: return@runCatching null
            val p = json.parseToJsonElement(rawObj).jsonObject

            var bio = p["biography"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (bio.startsWith("$")) {
                // Resolve RSC text chunk reference (e.g. "$d" -> line "d:T...,actual text")
                val refId = bio.removePrefix("$")
                val chunkPrefix = "\n$refId:T"
                val cIdx = body.indexOf(chunkPrefix)
                if (cIdx >= 0) {
                    val comma = body.indexOf(',', cIdx)
                    if (comma > cIdx) {
                        val nextChunk = Regex("\n[0-9a-f]+:").find(body, comma + 1)?.range?.first ?: body.length
                        bio = body.substring(comma + 1, nextChunk).trim()
                    }
                }
                if (bio.startsWith("$")) bio = ""
            }

            val credits = p["credits"]?.jsonArray?.mapNotNull { c ->
                val co = c.jsonObject
                val cid = co["id"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                val title = co["title"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                PersonCredit(
                    id = cid,
                    mediaType = co["mediaType"]?.jsonPrimitive?.contentOrNull ?: "movie",
                    title = title,
                    year = co["year"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    rating = co["rating"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                    poster = co["poster"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    backdrop = co["backdrop"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    role = co["role"]?.jsonPrimitive?.contentOrNull.orEmpty()
                )
            }.orEmpty()

            PersonDetail(
                id = p["id"]?.jsonPrimitive?.intOrNull ?: personId,
                name = p["name"]?.jsonPrimitive?.contentOrNull ?: "Unknown",
                department = p["department"]?.jsonPrimitive?.contentOrNull ?: "Acting",
                biography = bio,
                birthday = p["birthday"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                birthplace = p["birthplace"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                profile = p["profile"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                credits = credits
            )
        }.getOrNull()
    }

    // =========================================================================
    // 7. Live Ad-Free Direct Playback Token (POST /api/playback-token)
    // =========================================================================
    suspend fun fetchPlaybackToken(
        mediaType: String,
        tmdbId: Int,
        season: Int? = null,
        episode: Int? = null
    ): PlaybackTokenResponse? {
        val cleanType = if (mediaType == "tv") "tv" else "movie"
        val payload = buildJsonObject {
            put("tmdbId", tmdbId)
            put("type", cleanType)
            if (cleanType == "tv") {
                put("season", season ?: 1)
                put("episode", episode ?: 1)
            }
        }.toString()

        val (code, body) = executeString(
            buildRequest(
                pathAndQuery = "/api/playback-token",
                method = "POST",
                jsonBody = payload,
                refererPath = "/$cleanType/$tmdbId/watch"
            )
        )
        if (code !in 200..299 || body.isNullOrBlank()) return null

        return runCatching {
            val obj = json.parseToJsonElement(body).jsonObject
            val tok = obj["token"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@runCatching null
            PlaybackTokenResponse(
                token = tok,
                expiresAt = obj["expiresAt"]?.jsonPrimitive?.longOrNull ?: 0L
            )
        }.getOrNull()
    }

    // =========================================================================
    // 8. Live Downloads (/api/downloads & /api/downloads/file)
    // =========================================================================
    suspend fun fetchDownloads(
        mediaType: String,
        tmdbId: Int,
        season: Int? = null,
        episode: Int? = null
    ): List<DownloadSource>? {
        val cleanType = if (mediaType == "tv") "tv" else "movie"
        val query = if (cleanType == "tv") {
            "type=tv&id=$tmdbId&season=${season ?: 1}&episode=${episode ?: 1}"
        } else {
            "type=movie&id=$tmdbId"
        }
        val (code, body) = executeString(buildRequest("/api/downloads?$query", refererPath = "/$cleanType/$tmdbId"))
        if (code == 404) return emptyList()
        if (code !in 200..299 || body.isNullOrBlank()) return null

        return runCatching {
            val obj = json.parseToJsonElement(body).jsonObject
            val rawRows = obj["rows"]?.jsonArray?.mapNotNull { it.jsonObject }.orEmpty()
            val recommendedToken = (rawRows.filter { it["quality"]?.jsonPrimitive?.contentOrNull == "1080p" } +
                rawRows.filter { it["quality"]?.jsonPrimitive?.contentOrNull == "720p" } +
                rawRows)
                .firstOrNull { row ->
                    val tags = row["tags"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
                    !tags.any { it.equals("CAM", ignoreCase = true) }
                }?.get("token")?.jsonPrimitive?.contentOrNull

            rawRows.map { row ->
                val rawQ = row["quality"]?.jsonPrimitive?.contentOrNull ?: "HD"
                val quality = when (rawQ) {
                    "2160p" -> "4K"
                    "other" -> "Other"
                    else -> rawQ
                }
                val tags = row["tags"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
                val langs = row["languages"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
                val token = row["token"]?.jsonPrimitive?.contentOrNull.orEmpty()
                DownloadSource(
                    title = row["file"]?.jsonPrimitive?.contentOrNull ?: "$quality release",
                    quality = quality,
                    sourceTag = tags.joinToString(" · ").ifBlank { row["source"]?.jsonPrimitive?.contentOrNull ?: "Direct" },
                    size = row["size"]?.jsonPrimitive?.contentOrNull ?: "",
                    audio = langs.joinToString(", ").ifBlank { "Multi" },
                    token = token,
                    recommended = token.isNotBlank() && token == recommendedToken
                )
            }
        }.getOrNull()
    }

    suspend fun resolveDownloadUrl(token: String): String? {
        if (token.isBlank()) return null
        val (code, body) = executeString(buildRequest("/api/downloads/file?t=${enc(token)}"))
        if (code !in 200..299 || body.isNullOrBlank()) return null
        return runCatching {
            json.parseToJsonElement(body).jsonObject["url"]?.jsonPrimitive?.contentOrNull
        }.getOrNull()
    }

    // =========================================================================
    // 9. Live Auth, Simkl PIN, Watchlist, Custom Lists, Progress & New Episodes
    // =========================================================================
    suspend fun getSession(): UserSession? {
        val (code, body) = executeString(buildRequest("/api/auth/get-session"))
        if (code !in 200..299 || body.isNullOrBlank() || body.trim() == "null") return null
        return runCatching {
            val user = json.parseToJsonElement(body).jsonObject["user"]?.jsonObject ?: return@runCatching null
            val email = user["email"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val name = user["name"]?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { email.substringBefore("@") }
            val provider = if (email.endsWith("@simkl.local")) "simkl" else "email"
            UserSession(name = name, email = email, provider = provider)
        }.getOrNull()
    }

    suspend fun signInEmail(email: String, password: String): Result<UserSession> {
        val payload = buildJsonObject {
            put("email", email.trim())
            put("password", password)
        }.toString()
        val (code, body) = executeString(buildRequest("/api/auth/sign-in/email", "POST", payload))
        if (code !in 200..299) {
            val msg = extractErrorMessage(body) ?: "Sign in failed ($code)"
            return Result.failure(Exception(msg))
        }
        val session = getSession() ?: UserSession(email.substringBefore("@"), email.trim(), "email")
        return Result.success(session)
    }

    suspend fun signUpEmail(name: String, email: String, password: String): Result<UserSession> {
        val payload = buildJsonObject {
            put("name", name.trim())
            put("email", email.trim())
            put("password", password)
        }.toString()
        val (code, body) = executeString(buildRequest("/api/auth/sign-up/email", "POST", payload))
        if (code !in 200..299) {
            val msg = extractErrorMessage(body) ?: "Sign up failed ($code)"
            return Result.failure(Exception(msg))
        }
        val session = getSession() ?: UserSession(name.trim(), email.trim(), "email")
        return Result.success(session)
    }

    suspend fun signOut() {
        executeString(buildRequest("/api/auth/sign-out", "POST", "{}"))
        cookieJar.clearAll()
    }

    suspend fun startSimklPin(): Result<SimklPinState> {
        val (code, body) = executeString(buildRequest("/api/auth/simkl-pin/start", "POST", "{}"))
        if (code !in 200..299 || body.isNullOrBlank()) {
            return Result.failure(Exception(extractErrorMessage(body) ?: "Couldn't get a code from Simkl."))
        }
        return runCatching {
            val obj = json.parseToJsonElement(body).jsonObject
            val pinCode = obj["code"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: throw Exception("Missing PIN code")
            val url = obj["verification_url"]?.jsonPrimitive?.contentOrNull
                ?: obj["url"]?.jsonPrimitive?.contentOrNull
                ?: "https://simkl.com/pin"
            SimklPinState(code = pinCode, verificationUrl = url)
        }
    }

    suspend fun pollSimklPin(): String {
        val (code, body) = executeString(buildRequest("/api/auth/simkl-pin/poll", "POST", "{}"))
        if (code !in 200..299 || body.isNullOrBlank()) return "pending"
        return runCatching {
            json.parseToJsonElement(body).jsonObject["status"]?.jsonPrimitive?.contentOrNull ?: "pending"
        }.getOrDefault("pending")
    }

    suspend fun fetchRemoteWatchlist(): List<MediaItem>? {
        val (code, body) = executeString(buildRequest("/api/watchlist"))
        if (code !in 200..299 || body.isNullOrBlank()) return null
        return runCatching {
            val obj = json.parseToJsonElement(body).jsonObject
            if (obj["authenticated"]?.jsonPrimitive?.booleanOrNull == false) return@runCatching null
            obj["items"]?.jsonArray?.mapNotNull { parseMediaItem(it.jsonObject, "movie") }.orEmpty()
        }.getOrNull()
    }

    suspend fun syncWatchlistItem(item: MediaItem, add: Boolean): Boolean {
        val payload = buildJsonObject {
            put("tmdbId", item.id)
            put("mediaType", item.mediaType)
            put("title", item.title)
            put("year", item.year)
            put("poster", item.poster)
            put("backdrop", item.backdrop)
            put("rating", item.rating)
        }.toString()
        val (code, _) = executeString(
            buildRequest("/api/watchlist", if (add) "POST" else "DELETE", payload)
        )
        return code in 200..299
    }

    suspend fun fetchRemoteLists(): List<CustomList>? {
        val (code, body) = executeString(buildRequest("/api/lists"))
        if (code !in 200..299 || body.isNullOrBlank()) return null
        return runCatching {
            val obj = json.parseToJsonElement(body).jsonObject
            obj["lists"]?.jsonArray?.mapNotNull { el ->
                val l = el.jsonObject
                val id = l["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val name = l["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val items = l["items"]?.jsonArray?.mapNotNull {
                    val io = it.jsonObject
                    val tid = io["tmdbId"]?.jsonPrimitive?.intOrNull ?: io["id"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                    val mt = io["mediaType"]?.jsonPrimitive?.contentOrNull ?: "movie"
                    "${mt}_$tid"
                }?.toSet().orEmpty()
                CustomList(
                    id = id,
                    name = name,
                    itemKeys = items,
                    isShared = l["isPublic"]?.jsonPrimitive?.booleanOrNull ?: l["shared"]?.jsonPrimitive?.booleanOrNull ?: false
                )
            }
        }.getOrNull()
    }

    suspend fun createRemoteList(name: String): CustomList? {
        val payload = buildJsonObject { put("name", name) }.toString()
        val (code, body) = executeString(buildRequest("/api/lists", "POST", payload))
        if (code !in 200..299 || body.isNullOrBlank()) return null
        return runCatching {
            val obj = json.parseToJsonElement(body).jsonObject
            val l = obj["list"]?.jsonObject ?: obj
            val id = l["id"]?.jsonPrimitive?.contentOrNull ?: return@runCatching null
            CustomList(id = id, name = l["name"]?.jsonPrimitive?.contentOrNull ?: name)
        }.getOrNull()
    }

    suspend fun syncRemoteListItem(listId: String, item: MediaItem, add: Boolean): Boolean {
        val payload = buildJsonObject {
            put("listId", listId)
            putJsonObject("item") {
                put("tmdbId", item.id)
                put("mediaType", item.mediaType)
                put("title", item.title)
                put("year", item.year)
                put("poster", item.poster)
                put("backdrop", item.backdrop)
                put("rating", item.rating)
            }
        }.toString()
        val (code, _) = executeString(buildRequest("/api/lists/items", if (add) "POST" else "DELETE", payload))
        return code in 200..299
    }

    suspend fun syncProgress(
        item: MediaItem,
        currentTimeSec: Double,
        durationSec: Double,
        season: Int? = null,
        episode: Int? = null
    ): Boolean {
        val payload = buildJsonObject {
            put("tmdbId", item.id)
            put("mediaType", item.mediaType)
            put("title", item.title)
            put("year", item.year)
            put("poster", item.poster)
            put("backdrop", item.backdrop)
            put("rating", item.rating)
            put("progress", currentTimeSec)
            put("duration", durationSec)
            if (item.isTv && season != null && episode != null) {
                put("season", season)
                put("episode", episode)
            }
        }.toString()
        val (code, _) = executeString(buildRequest("/api/progress", "POST", payload))
        return code in 200..299
    }

    suspend fun fetchNewEpisodes(tvIds: List<Int>): List<NewEpisodeItem> {
        if (tvIds.isEmpty()) return emptyList()
        val (code, body) = executeString(buildRequest("/api/new-episodes?ids=${tvIds.take(20).joinToString(",")}"))
        if (code !in 200..299 || body.isNullOrBlank()) return emptyList()
        return runCatching {
            val obj = json.parseToJsonElement(body).jsonObject
            obj["items"]?.jsonArray?.mapNotNull { el ->
                val e = el.jsonObject
                val id = e["tmdbId"]?.jsonPrimitive?.intOrNull ?: e["id"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                val title = e["title"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                NewEpisodeItem(
                    tmdbId = id,
                    title = title,
                    backdrop = e["backdrop"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    poster = e["poster"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    season = e["season"]?.jsonPrimitive?.intOrNull ?: 1,
                    episode = e["episode"]?.jsonPrimitive?.intOrNull ?: 1,
                    episodeName = e["episodeName"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    airDateLabel = e["airDateLabel"]?.jsonPrimitive?.contentOrNull
                        ?: e["airDate"]?.jsonPrimitive?.contentOrNull.orEmpty()
                )
            }.orEmpty()
        }.getOrDefault(emptyList())
    }

    suspend fun importFromSimkl(): Result<String> {
        val (code, body) = executeString(buildRequest("/api/trackers/import", "POST", "{}"))
        if (code !in 200..299) {
            return Result.failure(Exception(extractErrorMessage(body) ?: "Simkl import failed"))
        }
        return Result.success("Imported watchlist and history from Simkl")
    }

    // =========================================================================
    // Helpers
    // =========================================================================
    private fun parseMediaItem(o: JsonObject, defaultType: String): MediaItem? {
        val id = o["id"]?.jsonPrimitive?.intOrNull ?: o["tmdbId"]?.jsonPrimitive?.intOrNull ?: return null
        val title = o["title"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return null
        val badgeRaw = o["badge"]?.jsonPrimitive?.contentOrNull.orEmpty()
        return MediaItem(
            id = id,
            title = title,
            year = o["year"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            releaseDate = o["releaseDate"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            rating = o["rating"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
            backdrop = o["backdrop"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            poster = o["poster"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            titledBackdrop = o["titledBackdrop"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            logo = o["logo"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            mediaType = o["mediaType"]?.jsonPrimitive?.contentOrNull?.ifBlank { defaultType } ?: defaultType,
            genre = o["genre"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            country = o["country"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            description = o["description"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            badge = if (badgeRaw == "\$undefined") "" else badgeRaw
        )
    }

    private fun extractCertification(d: JsonObject, mediaType: String): String {
        if (mediaType == "tv") {
            val results = d["content_ratings"]?.jsonObject?.get("results")?.jsonArray
            val us = results?.firstOrNull { it.jsonObject["iso_3166_1"]?.jsonPrimitive?.contentOrNull == "US" }
            val rating = us?.jsonObject?.get("rating")?.jsonPrimitive?.contentOrNull
                ?: results?.firstOrNull()?.jsonObject?.get("rating")?.jsonPrimitive?.contentOrNull
            if (!rating.isNullOrBlank()) return rating
            return "TV-14"
        } else {
            val results = d["release_dates"]?.jsonObject?.get("results")?.jsonArray
            val us = results?.firstOrNull { it.jsonObject["iso_3166_1"]?.jsonPrimitive?.contentOrNull == "US" }
            val cert = us?.jsonObject?.get("release_dates")?.jsonArray
                ?.mapNotNull { it.jsonObject["certification"]?.jsonPrimitive?.contentOrNull }
                ?.firstOrNull { it.isNotBlank() }
            if (!cert.isNullOrBlank()) return cert
            return "PG-13"
        }
    }

    private fun extractErrorMessage(body: String?): String? {
        if (body.isNullOrBlank()) return null
        return runCatching {
            val o = json.parseToJsonElement(body).jsonObject
            o["message"]?.jsonPrimitive?.contentOrNull ?: o["error"]?.jsonPrimitive?.contentOrNull
        }.getOrNull()
    }

    private fun extractBalancedJsonObject(text: String, startIndex: Int): String? {
        var depth = 0
        var inString = false
        var escaped = false
        for (i in startIndex until text.length) {
            val ch = text[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
            } else {
                when (ch) {
                    '"' -> inString = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) return text.substring(startIndex, i + 1)
                    }
                }
            }
        }
        return null
    }
}
