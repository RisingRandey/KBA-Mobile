package ru.kba.mobile.data

import com.google.gson.annotations.SerializedName

data class AuthResponse(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("user_id") val userId: Int,
    @SerializedName("user_group") val userGroup: String,
    @SerializedName("full_name") val fullName: String? = null,
    @SerializedName("login") val login: String? = null,
    @SerializedName("is_blocked") val isBlocked: Boolean? = null,
    @SerializedName("permissions") val permissions: String? = null,
    @SerializedName("session_id") val sessionId: String? = null
)

data class StorePage(
    @SerializedName("count") val count: Int = 0,
    @SerializedName("next") val next: String? = null,
    @SerializedName("previous") val previous: String? = null,
    @SerializedName("results") val results: List<StoreDto> = emptyList()
)

data class StoreDto(
    @SerializedName("id") val id: Int,
    @SerializedName("store") val store: String? = null,
    @SerializedName("store_id") val storeId: Int? = null,
    @SerializedName("city") val city: String? = null,
    @SerializedName("region") val region: String? = null,
    @SerializedName("territory") val territory: String? = null,
    @SerializedName("timezone") val timezone: Double? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("count_cameras") val cameraCount: Int? = null,
    @SerializedName("datetime_last_check") val lastCheck: String? = null,
    @SerializedName("count_checked") val checkedCount: Int? = null,
    @SerializedName("date_opened") val dateOpened: String? = null,
    @SerializedName("supervisor") val supervisor: String? = null,
    @SerializedName("deputy_regional_manager") val deputyRegionalManager: String? = null,
    @SerializedName("regional_manager") val regionalManager: String? = null
) {
    val displayNumber: String get() = store ?: id.toString()
    val displayAddress: String get() = address?.takeIf { it.isNotBlank() } ?: "Адрес не указан"
}

data class ScreenshotDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("store") val store: String? = null,
    @SerializedName("store_id") val storeId: Int? = null,
    @SerializedName("screenshot_id") val screenshotId: Long? = null,
    @SerializedName("url") val url: String,
    @SerializedName("width") val width: Int? = null,
    @SerializedName("height") val height: Int? = null,
    @SerializedName("datetime") val datetime: String? = null
) {
    fun cameraLabel(): String {
        val match = Regex("_(\\d+)_\\d+_\\d+\\.(?:jpg|jpeg|png)$", RegexOption.IGNORE_CASE).find(url)
        return match?.groupValues?.getOrNull(1)?.let { "Камера $it" } ?: "Камера"
    }
}

data class ApiError(val message: String)
