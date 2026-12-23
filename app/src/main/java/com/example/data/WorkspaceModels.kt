package com.example.data

import androidx.compose.ui.graphics.Color
import com.squareup.moshi.JsonClass

// =============================================================================
// LinkLeaf Complete Studio Workspace Models
// ZERO demo data — every list defaults empty until authored by the user.
// ZERO gradients — every theme uses solid flat palette tokens.
// =============================================================================

enum class DashboardTab(val label: String) {
    LINKS("Links"),
    PROFILE("Profile"),
    APPEARANCE("Appearance"),
    EARN("Earn"),
    MESSAGES("Messages"),
    TOOLS("Tools"),
    APPS("Apps"),
    CONNECTORS("Connectors"),
    ANALYTICS("Analytics"),
    SETTINGS("Settings"),
    ACCOUNT("Account"),
}

enum class PreviewMode(val label: String) {
    PHONE("Phone"),
    CARD("Card"),
    BROWSER("Browser"),
    COMPACT("Compact"),
}

enum class LinkLeafColorTheme(
    val id: String,
    val displayName: String,
    val canvasHex: Long,
    val cardHex: Long,
    val accentHex: Long,
    val inkHex: Long,
    val mutedHex: Long,
    val borderHex: Long,
    val isDark: Boolean = false,
) {
    WARM_SAND(
        id = "minimal-sand",
        displayName = "Warm Sand",
        canvasHex = 0xFFF5EFE6,
        cardHex = 0xFFFFFFFF,
        accentHex = 0xFF8C5E3C,
        inkHex = 0xFF231D17,
        mutedHex = 0xFF6B5E52,
        borderHex = 0xFFDED3C5,
    ),
    OBSIDIAN(
        id = "obsidian-night",
        displayName = "Obsidian",
        canvasHex = 0xFF111315,
        cardHex = 0xFF1B1F23,
        accentHex = 0xFF8BD3A8,
        inkHex = 0xFFF1F4F2,
        mutedHex = 0xFFA2ACA6,
        borderHex = 0xFF2E353B,
        isDark = true,
    ),
    MATCHA(
        id = "matcha-meadow",
        displayName = "Matcha",
        canvasHex = 0xFFEDF3EC,
        cardHex = 0xFFFFFFFF,
        accentHex = 0xFF2E6144,
        inkHex = 0xFF16241B,
        mutedHex = 0xFF4F6256,
        borderHex = 0xFFCBD8C9,
    ),
    SUNSET_CLAY(
        id = "sunset-clay",
        displayName = "Sunset Clay",
        canvasHex = 0xFFF9ECE5,
        cardHex = 0xFFFFFFFF,
        accentHex = 0xFFAE4B32,
        inkHex = 0xFF2A1813,
        mutedHex = 0xFF705046,
        borderHex = 0xFFE6CCC0,
    ),
    COASTAL(
        id = "ocean-glass",
        displayName = "Coastal",
        canvasHex = 0xFFEAF2F5,
        cardHex = 0xFFFFFFFF,
        accentHex = 0xFF1E5F74,
        inkHex = 0xFF112229,
        mutedHex = 0xFF4B646E,
        borderHex = 0xFFC5D8DF,
    ),
    IRISH_MIST(
        id = "lavender-mist",
        displayName = "Irish Mist",
        canvasHex = 0xFFF1EEF7,
        cardHex = 0xFFFFFFFF,
        accentHex = 0xFF5A4E8C,
        inkHex = 0xFF1E1A2E,
        mutedHex = 0xFF5E5773,
        borderHex = 0xFFD5CEE4,
    );

    val canvas: Color get() = Color(canvasHex)
    val card: Color get() = Color(cardHex)
    val accent: Color get() = Color(accentHex)
    val ink: Color get() = Color(inkHex)
    val muted: Color get() = Color(mutedHex)
    val border: Color get() = Color(borderHex)

    companion object {
        fun fromId(id: String): LinkLeafColorTheme =
            entries.firstOrNull { it.id == id } ?: MATCHA
    }
}

enum class ButtonShapeStyle(val id: String, val label: String) {
    ROUNDED("rounded", "Rounded"),
    PILL("pill", "Pill"),
    SHARP("sharp", "Sharp"),
    OFFSET("shadow", "Offset");

    companion object {
        fun fromId(id: String): ButtonShapeStyle =
            entries.firstOrNull { it.id == id } ?: ROUNDED
    }
}

enum class ProfileAnimationStyle(val id: String, val label: String) {
    RTL_SLIDE("rtl-slide", "Right to Left"),
    FADE_UP("fade-up", "Fade Up"),
    POP_IN("pop-in", "Pop In"),
    NONE("none", "None");

    companion object {
        fun fromId(id: String): ProfileAnimationStyle =
            entries.firstOrNull { it.id == id } ?: FADE_UP
    }
}

enum class BackgroundBlendMode(val id: String, val label: String) {
    CLEAN("clean", "Clean Flat"),
    SOFT_TINT("soft-tint", "Soft Tint"),
    PAPER_BORDER("paper-border", "Framed Paper"),
    CONTRAST_INK("contrast-ink", "Contrast Ink");

    companion object {
        fun fromId(id: String): BackgroundBlendMode =
            entries.firstOrNull { it.id == id } ?: CLEAN
    }
}

enum class PlanTier(val id: String, val label: String, val summary: String) {
    STARTER("starter", "Starter", "Core profile, links, themes & analytics"),
    PRO("pro", "Pro", "Custom SEO, digital shop, broadcasts & tools"),
    MAX("max", "Max", "Full connectors, webhooks & brand deal suite");

    companion object {
        fun fromId(id: String): PlanTier =
            entries.firstOrNull { it.id == id } ?: STARTER
    }
}

@JsonClass(generateAdapter = true)
data class SocialIconEntry(
    val id: String,
    val platform: String,
    val url: String,
    val enabled: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class ProfileExtendedState(
    val displayName: String = "",
    val username: String = "",
    val displayEmail: String = "",
    val accountEmail: String = "",
    val bio: String = "",
    val location: String = "",
    val avatarEmoji: String = "🌿",
    val avatarPhotoUri: String? = null,
    val avatarPhotoMime: String? = null,
    val avatarPhotoSizeBytes: Long? = null,
    val ceoTagEnabled: Boolean = false,
    val roleType: String = "CEO",
    val companyName: String = "",
    val verified: Boolean = false,
    val verificationRequested: Boolean = false,
    val verificationNote: String = "",
    val backgroundColorHex: Long = 0xFFEDF3EC,
    val backgroundBlendMode: String = BackgroundBlendMode.CLEAN.id,
    val socials: List<SocialIconEntry> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class AppearanceState(
    val themeId: String = LinkLeafColorTheme.MATCHA.id,
    val buttonShapeId: String = ButtonShapeStyle.ROUNDED.id,
    val isRtl: Boolean = false,
    val animationStyleId: String = ProfileAnimationStyle.FADE_UP.id,
)

@JsonClass(generateAdapter = true)
data class ProductItem(
    val id: String,
    val name: String,
    val price: Double,
    val currency: String = "USD", // USD or KES
    val category: String = "Digital", // Digital or Physical
    val checkoutLink: String = "",
    val descriptionMode: String = "text", // text or link
    val description: String = "",
    val descriptionLink: String = "",
    val photoUri: String? = null,
    val active: Boolean = true,
    val createdAtEpoch: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
data class OrderItem(
    val id: String,
    val productName: String,
    val buyerEmail: String,
    val amount: Double,
    val currency: String = "USD",
    val status: String = "Pending", // Pending, Paid, Fulfilled, Cancelled
    val note: String = "",
    val createdAtEpoch: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
data class DiscountVoucher(
    val id: String,
    val code: String,
    val type: String = "percent", // percent or flat
    val value: Double,
    val currency: String = "USD",
    val expiryDate: String = "",
    val targetEmails: String = "",
    val active: Boolean = true,
    val createdAtEpoch: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
data class VisitorMessage(
    val id: String,
    val senderName: String,
    val senderEmail: String,
    val body: String,
    val status: String = "Unread", // Unread, Read, Replied
    val createdAtEpoch: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
data class BroadcastPost(
    val id: String,
    val title: String,
    val body: String,
    val category: String = "Stack", // Stack, Product Broadcast, Update
    val linkedUrl: String = "",
    val published: Boolean = true,
    val createdAtEpoch: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
data class SpotlightState(
    val enabled: Boolean = false,
    val title: String = "",
    val subtitle: String = "",
    val ctaLabel: String = "View",
    val ctaUrl: String = "",
)

@JsonClass(generateAdapter = true)
data class AudienceSubscriber(
    val id: String,
    val email: String,
    val name: String = "",
    val subscribed: Boolean = true,
    val addedAtEpoch: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
data class AutoReplyRule(
    val id: String,
    val keyword: String,
    val replyText: String,
    val enabled: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class CreatorToolsState(
    val subscribers: List<AudienceSubscriber> = emptyList(),
    val autoReplies: List<AutoReplyRule> = emptyList(),
    val instantDmTemplate: String = "",
    val replyStatements: List<String> = emptyList(),
    val unsubscribeFooter: String = "Reply or contact to unsubscribe.",
    val unsubscribeEmail: String = "",
    val subscribeButtonLabel: String = "Subscribe",
    val subscribeButtonUrl: String = "",
    val contractTemplate: String = "",
)

@JsonClass(generateAdapter = true)
data class AppStoreListing(
    val id: String,
    val appName: String,
    val tagline: String = "",
    val emoji: String = "📱",
    val playStoreUrl: String = "",
    val appStoreUrl: String = "",
    val visibleOnProfile: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class ConnectorEntry(
    val id: String,
    val name: String,
    val category: String,
    val fieldLabel: String,
    val value: String = "",
    val enabled: Boolean = false,
    val lastPingStatus: String? = null,
)

object LinkLeafUrls {
    const val CHANGE_USERNAME = "https://documentation-and-ac-q5xx.bolt.host/username_change"
    const val CHANGE_PHONE = "https://documentation-and-ac-q5xx.bolt.host/phone_change"
    const val CHANGE_EMAIL = "https://documentation-and-ac-q5xx.bolt.host/email_change"
    const val FORGOT_PASSWORD = "https://documentation-and-ac-q5xx.bolt.host/"
    const val DATA_USE = "https://documentation-and-ac-q5xx.bolt.host/data-use"
    const val AGE_REQUIREMENT = "https://documentation-and-ac-q5xx.bolt.host/age_req"
    const val TERMS_OF_SERVICE = "https://documentation-and-ac-q5xx.bolt.host/terms"
    const val PRIVACY_POLICY = "https://documentation-and-ac-q5xx.bolt.host/privacy"
}

@JsonClass(generateAdapter = true)
data class WorkspaceSettingsState(
    val seoBadgesEnabled: Boolean = true,
    val seoMetaTitle: String = "",
    val seoMetaDescription: String = "",
    val linkPreviewButtonsEnabled: Boolean = true,
    val hideFooterBadge: Boolean = false,
    val viewerDiscretionNotice: Boolean = false,
    val allowSearchEngineIndex: Boolean = true,
    val privacyFriendlyAnalytics: Boolean = true,
    val accountPortalUrl: String = LinkLeafUrls.FORGOT_PASSWORD,
    val changeUsernameUrl: String = LinkLeafUrls.CHANGE_USERNAME,
    val changePhoneUrl: String = LinkLeafUrls.CHANGE_PHONE,
    val changeEmailUrl: String = LinkLeafUrls.CHANGE_EMAIL,
    val forgotPasswordUrl: String = LinkLeafUrls.FORGOT_PASSWORD,
    val dataUseUrl: String = LinkLeafUrls.DATA_USE,
    val ageRequirementUrl: String = LinkLeafUrls.AGE_REQUIREMENT,
    val privacyPolicyUrl: String = LinkLeafUrls.PRIVACY_POLICY,
    val termsUrl: String = LinkLeafUrls.TERMS_OF_SERVICE,
    val updatesBannerDismissed: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class AnalyticsPreferences(
    val chartView: String = "bar", // bar, area, share
    val metricFilter: String = "clicks", // clicks, revenue
    val showGridLabels: Boolean = true,
    val roundedBars: Boolean = true,
    val remixThemeIndex: Int = 0,
    val selectedLinkId: String? = null,
)

@JsonClass(generateAdapter = true)
data class WorkspaceState(
    val profile: ProfileExtendedState = ProfileExtendedState(),
    val appearance: AppearanceState = AppearanceState(),
    val products: List<ProductItem> = emptyList(),
    val orders: List<OrderItem> = emptyList(),
    val discounts: List<DiscountVoucher> = emptyList(),
    val messages: List<VisitorMessage> = emptyList(),
    val broadcasts: List<BroadcastPost> = emptyList(),
    val spotlight: SpotlightState = SpotlightState(),
    val tools: CreatorToolsState = CreatorToolsState(),
    val apps: List<AppStoreListing> = emptyList(),
    val connectors: List<ConnectorEntry> = defaultConnectorDefinitions(),
    val settings: WorkspaceSettingsState = WorkspaceSettingsState(),
    val analyticsPrefs: AnalyticsPreferences = AnalyticsPreferences(),
    val planTierId: String = PlanTier.STARTER.id,
    val localWorkspaceEntered: Boolean = false,
)

fun defaultConnectorDefinitions(): List<ConnectorEntry> = listOf(
    ConnectorEntry("webhook", "Outgoing Webhook", "Automation", "Webhook Endpoint URL"),
    ConnectorEntry("newsletter", "Newsletter", "Audience", "Newsletter Signup URL"),
    ConnectorEntry("calendar", "Booking Calendar", "Scheduling", "Cal.com / Calendly URL"),
    ConnectorEntry("stripe", "Stripe Payments", "Payments", "Stripe Payment Link"),
    ConnectorEntry("ga", "Google Analytics", "Analytics", "Measurement ID (G-...)"),
    ConnectorEntry("youtube", "YouTube Channel", "Social", "YouTube Channel URL"),
    ConnectorEntry("spotify_ads", "Spotify Ads", "Ads", "Spotify Artist / Ad URL"),
    ConnectorEntry("discord", "Discord Alerts", "Automation", "Discord Webhook URL"),
    ConnectorEntry("google_ads", "Google Ads Manager", "Ads", "Google Ads Customer ID"),
    ConnectorEntry("seller_shop", "Seller Shop", "Commerce", "External Shop URL"),
    ConnectorEntry("paypal", "PayPal", "Payments", "PayPal.me Link"),
    ConnectorEntry("meta_ads", "Meta Ads", "Ads", "Meta Pixel / Manager ID"),
)

val SocialPlatformCatalog: List<Pair<String, String>> = listOf(
    "x" to "X (Twitter)",
    "instagram" to "Instagram",
    "github" to "GitHub",
    "linkedin" to "LinkedIn",
    "youtube" to "YouTube",
    "tiktok" to "TikTok",
    "spotify" to "Spotify",
    "threads" to "Threads",
    "website" to "Website",
    "email" to "Email",
)

val ProfileBackgroundSwatches: List<Pair<String, Long>> = listOf(
    "Meadow" to 0xFFEDF3EC,
    "Sand" to 0xFFF5EFE6,
    "Pure" to 0xFFFFFFFF,
    "Clay" to 0xFFF9ECE5,
    "Mist" to 0xFFF1EEF7,
    "Coastal" to 0xFFEAF2F5,
    "Slate" to 0xFF1B1F23,
    "Obsidian" to 0xFF111315,
)

@JsonClass(generateAdapter = true)
data class SupabaseRecoverRequest(
    val email: String,
)
