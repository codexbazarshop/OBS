package com.example.data.model

enum class AppThemeColor(
    val code: String,
    val label: String,
    val logoTitle: String,
    val swatchHex: Long,
    val ringHex: Long
) {
    BLUE("blue", "Blue", "Shield", 0xFF0A2444, 0xFF22E5F6),
    WHITE("white", "White", "Hex Vault", 0xFFF2F7FB, 0xFF0284C7),
    BLACK("black", "Black", "Titanium", 0xFF08090B, 0xFFE2E8F0),
    RED("red", "Red", "Diamond", 0xFF2E0B14, 0xFFFF3B5C),
    GREEN("green", "Green", "Circuit", 0xFF04261B, 0xFF10E89B);

    companion object {
        fun fromCode(code: String?): AppThemeColor =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: BLUE
    }
}

enum class AppIconVariant(
    val code: String,
    val label: String,
    val logoTitle: String,
    val ringHex: Long,
    val bgHex: Long
) {
    BLUE("blue", "Blue", "Shield", 0xFF22E5F6, 0xFF06182C),
    WHITE("white", "White", "Hex Vault", 0xFF0284C7, 0xFFF2F7FB),
    BLACK("black", "Black", "Titanium", 0xFFE2E8F0, 0xFF08090B),
    RED("red", "Red", "Diamond", 0xFFFF3B5C, 0xFF180107),
    GREEN("green", "Green", "Circuit", 0xFF10E89B, 0xFF031813),
    PURPLE("purple", "Purple", "Prism", 0xFFC084FC, 0xFF09051C),
    GOLD("gold", "Gold", "Royal", 0xFFF5C451, 0xFF0D0A01),
    ORANGE("orange", "Orange", "Solar", 0xFFFF8C24, 0xFF110600),
    MATRIX("matrix", "Matrix", "Hacker", 0xFF00FF66, 0xFF020F05);

    companion object {
        fun fromCode(code: String?): AppIconVariant =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: BLUE
    }
}

enum class BackgroundAnimStyle(val code: String, val label: String) {
    AUTO("auto", "Auto"),
    NETWORK_MESH("network", "Mesh"),
    WAVE_RIBBONS("waves", "Waves"),
    ORBIT_STARS("orbits", "Orbits"),
    RADAR_PULSE("radar", "Radar"),
    MATRIX_HEX("matrix", "Matrix"),
    PRISM_AURORA("prism", "Aurora");

    companion object {
        fun fromCode(code: String?): BackgroundAnimStyle =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: AUTO
    }
}

enum class PaymentProvider(
    val displayName: String,
    val code: String,
    val shortBadge: String,
    val defaultSender: String
) {
    BKASH("bKash", "bkash", "bK", "bKash"),
    NAGAD("Nagad", "nagad", "NG", "NAGAD"),
    ROCKET("Rocket", "rocket", "RK", "16216"),
    OTHER("Other SMS", "other", "SMS", "BANK");

    companion object {
        fun fromCode(code: String): PaymentProvider =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) || it.name.equals(code, ignoreCase = true) }
                ?: OTHER
    }
}

enum class SimSlot(val label: String, val code: String) {
    ANY("Any SIM", "any"),
    SIM_1("SIM 1", "sim1"),
    SIM_2("SIM 2", "sim2");

    companion object {
        fun fromCode(code: String): SimSlot =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ANY
    }
}

enum class SyncStatus(val label: String, val code: String) {
    PENDING("Queued", "pending"),
    SYNCED("Synced", "synced"),
    FAILED("Failed", "failed");

    companion object {
        fun fromCode(code: String): SyncStatus =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PENDING
    }
}

enum class SmsSource(val label: String, val code: String) {
    SIM_SMS("SIM SMS", "sim"),
    MANUAL("Manual", "manual"),
    SAMPLE("Sample", "sample");

    companion object {
        fun fromCode(code: String): SmsSource =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: MANUAL
    }
}

enum class TimeFilter(val label: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    HOURS_12("12h"),
    HOURS_24("24h"),
    DAYS_2("2 Days"),
    DAYS_5("5 Days"),
    DAYS_6("6 Days"),
    ALL_TIME("All Time")
}

enum class CustomBgMediaType(val code: String, val label: String) {
    NONE("none", "Animation"),
    IMAGE("image", "Photo"),
    GIF("gif", "GIF"),
    VIDEO("video", "Video");

    companion object {
        fun fromCode(code: String?): CustomBgMediaType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: NONE
    }
}

enum class HistoryFilter(val label: String) {
    ALL("All"),
    SMS("SMS"),
    BKASH("bKash"),
    NAGAD("Nagad"),
    ROCKET("Rocket"),
    UNUSED("Unclaimed"),
    USED("Used"),
    SIM_SMS("SIM Paid")
}

data class GatewayConfig(
    val projectName: String = "",
    val webhookUrl: String = "",
    val secretApiKey: String = "",
    val simSlot: SimSlot = SimSlot.ANY,
    val enableBkash: Boolean = true,
    val enableNagad: Boolean = true,
    val enableRocket: Boolean = true,
    val enableAllSms: Boolean = true,
    val isOnline: Boolean = true,
    val autoForward: Boolean = true,
    val autoDetectSimPayments: Boolean = true,
    val autoSyncUsedStatus: Boolean = true,
    val duplicateTrxLock: Boolean = true,
    val isConfigured: Boolean = false,
    val themeColor: AppThemeColor = AppThemeColor.BLUE,
    val iconColor: AppIconVariant = AppIconVariant.BLUE,
    val useCustomColors: Boolean = false,
    val customIsLight: Boolean = false,
    val customColorsHex: List<Long> = DEFAULT_CUSTOM_COLORS,
    val backgroundAnim: BackgroundAnimStyle = BackgroundAnimStyle.AUTO,
    val customLogoPath: String = "",
    val customBgPath: String = "",
    val customBgType: CustomBgMediaType = CustomBgMediaType.NONE,
    val customBgDim: Float = 0.56f,
    val customBgVideoSoundEnabled: Boolean = true,
    val customBgVideoVolume: Float = 0.75f,
    val customBgVideoSpeed: Float = 1.0f,
    val customBgVideoPaused: Boolean = false
) {
    fun isProviderEnabled(provider: PaymentProvider): Boolean = when (provider) {
        PaymentProvider.BKASH -> enableBkash || enableAllSms
        PaymentProvider.NAGAD -> enableNagad || enableAllSms
        PaymentProvider.ROCKET -> enableRocket || enableAllSms
        PaymentProvider.OTHER -> enableAllSms
    }

    companion object {
        val DEFAULT_CUSTOM_COLORS = listOf(0xFF00D2FF, 0xFF7C3AED, 0xFFFF3D7F)
    }
}
