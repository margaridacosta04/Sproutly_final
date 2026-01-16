// app/src/main/java/com/example/sproutly/network/Models.kt
package com.example.sproutly.network

import com.google.gson.annotations.SerializedName

// ---------- BASIC ----------
data class BasicResponse(
    val status: String,
    val message: String? = null
)

// ---------- AUTH ----------
data class LoginRequest(
    val email: String,
    val password: String
)

data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    val role: String = "USER"
)

data class UserRemote(
    val id: Int,
    val name: String,
    val email: String,
    val role: String,
    @SerializedName("profile_image_url") val profileImageUrl: String? = null,
    val bio: String? = null
)

data class LoginResponse(
    val status: String,
    val message: String? = null,
    val user: UserRemote? = null
)

data class ProfileResponse(
    val status: String,
    val message: String? = null,
    val user: UserRemote? = null
)

// ---------- GARDENS (HOME LIST) ----------
data class GardensResponse(
    val status: String,
    val message: String? = null,
    val gardens: List<GardenRemote> = emptyList()
)

data class GardenRemote(
    val id: Int,
    val name: String,
    val location: String? = null,
    val description: String? = null,
    val motivation: String? = null,
    val status: String? = null,
    @SerializedName("photoUrl") val imageUrl: String? = null
)

// ---------- GARDEN DETAIL ----------
data class GardenDetailResponse(
    val status: String,
    val message: String? = null,
    val garden: GardenDetailRemote? = null,
    val members: List<MemberRemote> = emptyList(),
    val isMember: Boolean = false
)

data class GardenDetailRemote(
    val id: Int,
    val name: String,
    val location: String? = null,
    val description: String? = null,
    val motivation: String? = null,
    @SerializedName("photoUrl") val photoUrl: String? = null,
    val status: String? = null,
    @SerializedName("manager_user_id") val managerUserId: Int? = null
)

data class MemberRemote(
    @SerializedName("user_id") val userId: Int,
    val name: String,
    val email: String
)

// ---------- JOIN ----------
data class JoinRequestBody(
    @SerializedName("garden_id") val gardenId: Int,
    @SerializedName("user_id") val userId: Int
)

data class JoinReviewBody(
    val gardenId: Int,
    val action: String,          // "APPROVE" | "REJECT"
    val reviewerUserId: Int,
    val reason: String? = null
)

// ---------- ADMIN REVIEW GARDEN ----------
data class GardenReviewBody(
    val gardenId: Int,
    val action: String,          // "APPROVE" | "REJECT"
    val reviewerUserId: Int,
    val reason: String? = null
)

// ---------- NOTIFICATIONS ----------
data class NotificationsResponse(
    val status: String,
    val message: String? = null,
    val notifications: List<NotificationRemote> = emptyList()
)

data class NotificationRemote(
    val id: Int,
    val type: String,
    val title: String? = null,
    val message: String? = null,
    val gardenId: Int = 0,
    val joinRequestId: Int = 0,
    val createdAt: String? = null
)

// ---------- POSTS (MY POSTS / GARDEN FEED) ----------
data class FeedPostRemote(
    val id: Int,
    @SerializedName("user_id") val userId: Int,
    @SerializedName("user_name") val userName: String,
    @SerializedName("garden_id") val gardenId: Int,
    @SerializedName("garden_name") val gardenName: String,
    val caption: String? = null,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("created_at") val createdAt: String,
    val likeCount: Int = 0,
    val likedByMe: Boolean = false
)

data class MyPostsResponse(
    val status: String,
    val message: String? = null,
    val posts: List<FeedPostRemote> = emptyList()
)

// ---------- MY MEMBER GARDENS (Create Post dropdown) ----------
data class MyMemberGardensResponse(
    val status: String,
    val message: String? = null,
    val gardens: List<MemberGardenRemote> = emptyList()
)

data class MemberGardenRemote(
    val id: Int,
    val name: String,
    val status: String? = null,
    @SerializedName("photoUrl") val photoUrl: String? = null
)

// ---------- LIKES ----------
data class ToggleLikeBody(
    val postId: Int,
    val userId: Int
)

data class ToggleLikeResponse(
    val status: String,
    val message: String? = null,
    val liked: Boolean = false,
    val likeCount: Int = 0
)

// ---------- RANKING ----------
data class RankingRowRemote(
    val userId: Int,
    val name: String,
    val email: String,
    val likeScore: Int
)
data class RemoveMemberBody(
    val gardenId: Int,
    val managerUserId: Int,
    val memberUserId: Int,
    val reason: String? = null
)

data class RankingResponse(
    val status: String,
    val message: String? = null,
    val ranking: List<RankingRowRemote> = emptyList()
)
