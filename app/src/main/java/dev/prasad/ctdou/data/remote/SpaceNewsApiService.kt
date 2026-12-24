package dev.prasad.ctdou.data.remote

import dev.prasad.ctdou.data.remote.dto.FeedApiResponseDto
import dev.prasad.ctdou.data.remote.dto.NewPostRequestDto
import dev.prasad.ctdou.data.remote.dto.PostInteractionRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

/**
 * Retrofit API contract combining Spaceflight News API v4 (read) with
 * sd_newsfeed.pdf Step 2 REST endpoints (write/interactions).
 */
interface SpaceNewsApiService {

    @GET("v4/articles/")
    suspend fun getArticles(
        @Query("limit") limit: Int = DEFAULT_PAGE_LIMIT
    ): FeedApiResponseDto

    @GET
    suspend fun getArticlesByUrl(
        @Url nextPageUrl: String
    ): FeedApiResponseDto

    @POST("v1/posts/{postId}/interactions")
    suspend fun submitInteraction(
        @Path("postId") postId: String,
        @Body request: PostInteractionRequestDto
    ): Response<Unit>

    @POST("v1/posts")
    suspend fun createPost(
        @Body request: NewPostRequestDto
    ): Response<Unit>

    companion object {
        const val DEFAULT_PAGE_LIMIT = 15
    }
}
