package dev.prasad.ctdou.data.remote

import dev.prasad.ctdou.data.remote.dto.toDomain
import dev.prasad.ctdou.model.FeedPageResult
import dev.prasad.ctdou.model.SpacePost
import dev.prasad.ctdou.model.UserInteraction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Remote data source abstraction (sd_newsfeed.pdf Figure 3.4).
 * Swappable between Retrofit implementation and fakes in tests.
 */
interface SpaceNewsRemoteDataSource {
    suspend fun fetchArticles(
        pageUrl: String? = null,
        limit: Int = SpaceNewsApiService.DEFAULT_PAGE_LIMIT
    ): Result<FeedPageResult>

    suspend fun syncInteraction(interaction: UserInteraction): Result<Unit>

    fun getFallbackSpacePosts(): List<SpacePost>
}

@Singleton
class RetrofitSpaceNewsRemoteDataSource @Inject constructor(
    private val apiService: SpaceNewsApiService
) : SpaceNewsRemoteDataSource {

    override suspend fun fetchArticles(
        pageUrl: String?,
        limit: Int
    ): Result<FeedPageResult> = withContext(Dispatchers.IO) {
        try {
            val dto = if (pageUrl.isNullOrBlank()) {
                apiService.getArticles(limit = limit)
            } else {
                apiService.getArticlesByUrl(pageUrl)
            }
            Result.success(dto.toDomain())
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Spaceflight News API v4 is public read-only, so interaction writes stay simulated
     * while the Retrofit POST contracts live in SpaceNewsApiService for a write-enabled backend.
     */
    override suspend fun syncInteraction(interaction: UserInteraction): Result<Unit> =
        withContext(Dispatchers.IO) {
            delay(250L)
            Result.success(Unit)
        }

    override fun getFallbackSpacePosts(): List<SpacePost> {
        val now = System.currentTimeMillis()
        return listOf(
            SpacePost(
                id = "seed-101",
                title = "James Webb Telescope Discovers Atmospheric Water Vapor on Exoplanet",
                summary = "JWST spectra reveal clear signatures of water vapor and cloud decks in the atmosphere of a gas giant planet orbiting a distant star.",
                contentHtml = "<h1>James Webb Telescope Water Vapor Discovery</h1><p><b>Source:</b> NASA Webb | <i>Published: 2026-02-15</i></p><p>Astronomers using the <b>James Webb Space Telescope</b> have captured precise transmission spectroscopy of an exoplanet atmosphere, showing cloud structures and atmospheric water vapor.</p><ul><li>Instrument: NIRSpec &amp; MIRI</li><li>Target: Distant hot gas giant</li></ul>",
                imageUrl = "https://images-assets.nasa.gov/image/PIA25649/PIA25649~orig.jpg",
                newsSite = "NASA Spaceflight",
                publishedAt = "2026-02-15",
                likeCount = 142,
                shareCount = 38,
                cachedAt = now,
                sortOrder = now
            ),
            SpacePost(
                id = "seed-102",
                title = "Artemis III Crew Completes Lunar Habitat Simulator Tests",
                summary = "Astronauts test life-support, communications, and lunar rover deployment systems inside the high-fidelity lunar base simulator.",
                contentHtml = "<h1>Artemis III Simulator Progress</h1><p><b>Source:</b> NASA Artemis | <i>Published: 2026-02-14</i></p><p>The Artemis III crew has successfully completed an intensive 48-hour simulation of surface operations at the Moon's South Pole.</p>",
                imageUrl = "https://images-assets.nasa.gov/image/NHQ202303030001/NHQ202303030001~orig.jpg",
                newsSite = "SpaceX & NASA",
                publishedAt = "2026-02-14",
                likeCount = 289,
                shareCount = 64,
                cachedAt = now,
                sortOrder = now - 1
            )
        )
    }
}
