package com.example.sproutly.network

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.*

interface ApiInterface {

    // ---------- AUTH ----------
    @POST("login.php")
    suspend fun login(@Body body: LoginRequest): LoginResponse
    @POST("remove_member.php")
    suspend fun removeMember(@Body body: RemoveMemberBody): BasicResponse

    @Multipart
    @POST("update_garden.php")
    suspend fun updateGarden(
        @Part("gardenId") gardenId: RequestBody,
        @Part("manager_user_id") managerUserId: RequestBody,
        @Part("name") name: RequestBody,
        @Part("location") location: RequestBody,
        @Part("description") description: RequestBody,
        @Part("motivation") motivation: RequestBody,
        @Part photo: MultipartBody.Part?
    ): BasicResponse

    @POST("register.php")
    suspend fun register(@Body body: RegisterRequest): BasicResponse

    // ---------- PROFILE ----------
    @GET("get_profile.php")
    suspend fun getProfile(@Query("user_id") userId: Int): ProfileResponse

    @Multipart
    @POST("update_profile.php")
    suspend fun updateProfile(
        @Part("user_id") userId: RequestBody,
        @Part("bio") bio: RequestBody,
        @Part photo: MultipartBody.Part?
    ): BasicResponse

    // ---------- GARDENS (HOME) ----------
    @GET("get_gardens.php")
    suspend fun getGardens(@Query("viewerUserId") viewerUserId: Int): GardensResponse

    // ---------- GARDEN DETAIL ----------
    @GET("get_garden_detail.php")
    suspend fun getGardenDetail(
        @Query("gardenId") gardenId: Int,
        @Query("viewerUserId") viewerUserId: Int
    ): GardenDetailResponse

    // ---------- JOIN ----------
    @POST("request_join.php")
    suspend fun requestJoin(@Body body: JoinRequestBody): BasicResponse

    @POST("respond_join_request.php")
    suspend fun respondJoinRequest(@Body body: JoinReviewBody): BasicResponse

    // ---------- ADMIN REVIEW GARDEN ----------
    @POST("admin_review_garden.php")
    suspend fun adminReviewGarden(@Body body: GardenReviewBody): BasicResponse

    // ---------- NOTIFICATIONS ----------
    @GET("get_notifications.php")
    suspend fun getNotifications(@Query("user_id") userId: Int): NotificationsResponse

    // ---------- CREATE GARDEN ----------
    @Multipart
    @POST("create_garden.php")
    suspend fun createGarden(
        @Part("name") name: RequestBody,
        @Part("location") location: RequestBody,
        @Part("description") description: RequestBody,
        @Part("motivation") motivation: RequestBody,
        @Part("manager_user_id") managerUserId: RequestBody,
        @Part photo: MultipartBody.Part?
    ): BasicResponse

    // ---------- POSTS ----------
    @Multipart
    @POST("create_post.php")
    suspend fun createPost(
        @Part("userId") userId: RequestBody,
        @Part("gardenId") gardenId: RequestBody,
        @Part("caption") caption: RequestBody,
        @Part photo: MultipartBody.Part?
    ): BasicResponse

    @GET("get_my_posts.php")
    suspend fun getMyPosts(@Query("user_id") userId: Int): MyPostsResponse

    // Feed da horta (com likeCount + likedByMe)
    @GET("get_garden_posts.php")
    suspend fun getGardenPosts(
        @Query("gardenId") gardenId: Int,
        @Query("viewerUserId") viewerUserId: Int
    ): MyPostsResponse

    // ---------- MY MEMBER GARDENS ----------
    @GET("get_my_member_gardens.php")
    suspend fun getMyMemberGardens(@Query("user_id") userId: Int): MyMemberGardensResponse

    // ---------- LIKES ----------
    @POST("toggle_like.php")
    suspend fun toggleLike(@Body body: ToggleLikeBody): ToggleLikeResponse

    // ---------- RANKING ----------
    @GET("get_ranking.php")
    suspend fun getRanking(): RankingResponse
}
