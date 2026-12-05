package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppIconVariant
import com.example.data.model.AppThemeColor
import com.example.data.model.BackgroundAnimStyle
import com.example.data.model.CustomBgMediaType
import com.example.data.model.GatewayConfig
import com.example.data.model.SimSlot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.gatewayDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "obs_gateway_prefs"
)

class GatewayPreferences(private val context: Context) {

    private object Keys {
        val PROJECT_NAME = stringPreferencesKey("project_name")
        val WEBHOOK_URL = stringPreferencesKey("webhook_url")
        val SECRET_API_KEY_ENC = stringPreferencesKey("secret_api_key_enc")
        val SIM_SLOT = stringPreferencesKey("sim_slot")
        val ENABLE_BKASH = booleanPreferencesKey("enable_bkash")
        val ENABLE_NAGAD = booleanPreferencesKey("enable_nagad")
        val ENABLE_ROCKET = booleanPreferencesKey("enable_rocket")
        val ENABLE_ALL_SMS = booleanPreferencesKey("enable_all_sms")
        val IS_ONLINE = booleanPreferencesKey("is_online")
        val AUTO_FORWARD = booleanPreferencesKey("auto_forward")
        val AUTO_DETECT_SIM_PAYMENTS = booleanPreferencesKey("auto_detect_sim_payments")
        val AUTO_SYNC_USED_STATUS = booleanPreferencesKey("auto_sync_used_status")
        val DUPLICATE_TRX_LOCK = booleanPreferencesKey("duplicate_trx_lock")
        val IS_CONFIGURED = booleanPreferencesKey("is_configured")
        val MANUAL_MODE_BYPASS = booleanPreferencesKey("manual_mode_bypass")
        val THEME_COLOR = stringPreferencesKey("theme_color")
        val ICON_COLOR = stringPreferencesKey("icon_color")
        val USE_CUSTOM_COLORS = booleanPreferencesKey("use_custom_colors")
        val CUSTOM_IS_LIGHT = booleanPreferencesKey("custom_is_light")
        val CUSTOM_COLORS_CSV = stringPreferencesKey("custom_colors_csv")
        val BACKGROUND_ANIM = stringPreferencesKey("background_anim")
        val CUSTOM_LOGO_PATH = stringPreferencesKey("custom_logo_path")
        val CUSTOM_BG_PATH = stringPreferencesKey("custom_bg_path")
        val CUSTOM_BG_TYPE = stringPreferencesKey("custom_bg_type")
        val CUSTOM_BG_DIM = floatPreferencesKey("custom_bg_dim")
        val CUSTOM_BG_VIDEO_SOUND = booleanPreferencesKey("custom_bg_video_sound")
        val CUSTOM_BG_VIDEO_VOLUME = floatPreferencesKey("custom_bg_video_volume")
        val CUSTOM_BG_VIDEO_SPEED = floatPreferencesKey("custom_bg_video_speed")
        val CUSTOM_BG_VIDEO_PAUSED = booleanPreferencesKey("custom_bg_video_paused")
    }

    val configFlow: Flow<GatewayConfig> = context.gatewayDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs -> prefs.toGatewayConfig() }

    val manualModeBypassFlow: Flow<Boolean> = context.gatewayDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs -> prefs[Keys.MANUAL_MODE_BYPASS] ?: false }

    suspend fun getConfigSnapshot(): GatewayConfig = configFlow.first()

    suspend fun getManualModeBypassSnapshot(): Boolean = manualModeBypassFlow.first()

    suspend fun saveGatewayConnection(
        projectName: String,
        webhookUrl: String,
        secretApiKey: String,
        simSlot: SimSlot,
        enableBkash: Boolean,
        enableNagad: Boolean,
        enableRocket: Boolean,
        enableAllSms: Boolean
    ) {
        val encryptedKey = KeystoreCrypto.encrypt(secretApiKey.trim())
        context.gatewayDataStore.edit { prefs ->
            prefs[Keys.PROJECT_NAME] = projectName.trim()
            prefs[Keys.WEBHOOK_URL] = webhookUrl.trim()
            prefs[Keys.SECRET_API_KEY_ENC] = encryptedKey
            prefs[Keys.SIM_SLOT] = simSlot.code
            prefs[Keys.ENABLE_BKASH] = enableBkash
            prefs[Keys.ENABLE_NAGAD] = enableNagad
            prefs[Keys.ENABLE_ROCKET] = enableRocket
            prefs[Keys.ENABLE_ALL_SMS] = enableAllSms
            prefs[Keys.IS_ONLINE] = true
            prefs[Keys.AUTO_FORWARD] = true
            if (prefs[Keys.DUPLICATE_TRX_LOCK] == null) {
                prefs[Keys.DUPLICATE_TRX_LOCK] = true
            }
            prefs[Keys.IS_CONFIGURED] = true
        }
    }

    suspend fun updateApiCredentials(projectName: String, webhookUrl: String, secretApiKey: String) {
        val encryptedKey = KeystoreCrypto.encrypt(secretApiKey.trim())
        context.gatewayDataStore.edit { prefs ->
            prefs[Keys.PROJECT_NAME] = projectName.trim()
            prefs[Keys.WEBHOOK_URL] = webhookUrl.trim()
            prefs[Keys.SECRET_API_KEY_ENC] = encryptedKey
        }
    }

    suspend fun setOnline(online: Boolean) {
        context.gatewayDataStore.edit { it[Keys.IS_ONLINE] = online }
    }

    suspend fun setAutoForward(enabled: Boolean) {
        context.gatewayDataStore.edit { it[Keys.AUTO_FORWARD] = enabled }
    }

    suspend fun setAutoDetectSimPayments(enabled: Boolean) {
        context.gatewayDataStore.edit { it[Keys.AUTO_DETECT_SIM_PAYMENTS] = enabled }
    }

    suspend fun setAutoSyncUsedStatus(enabled: Boolean) {
        context.gatewayDataStore.edit { it[Keys.AUTO_SYNC_USED_STATUS] = enabled }
    }

    suspend fun setDuplicateTrxLock(enabled: Boolean) {
        context.gatewayDataStore.edit { it[Keys.DUPLICATE_TRX_LOCK] = enabled }
    }

    suspend fun setSimSlot(slot: SimSlot) {
        context.gatewayDataStore.edit { it[Keys.SIM_SLOT] = slot.code }
    }

    suspend fun setProviderEnabled(
        bkash: Boolean? = null,
        nagad: Boolean? = null,
        rocket: Boolean? = null,
        allSms: Boolean? = null
    ) {
        context.gatewayDataStore.edit { prefs ->
            bkash?.let { prefs[Keys.ENABLE_BKASH] = it }
            nagad?.let { prefs[Keys.ENABLE_NAGAD] = it }
            rocket?.let { prefs[Keys.ENABLE_ROCKET] = it }
            allSms?.let { prefs[Keys.ENABLE_ALL_SMS] = it }
        }
    }

    suspend fun setManualModeBypass(bypass: Boolean) {
        context.gatewayDataStore.edit { it[Keys.MANUAL_MODE_BYPASS] = bypass }
    }

    suspend fun setThemeColor(color: AppThemeColor) {
        context.gatewayDataStore.edit { prefs ->
            prefs[Keys.THEME_COLOR] = color.code
            prefs[Keys.USE_CUSTOM_COLORS] = false
        }
    }

    suspend fun setIconColor(icon: AppIconVariant) {
        context.gatewayDataStore.edit { prefs ->
            prefs[Keys.ICON_COLOR] = icon.code
        }
    }

    suspend fun setCustomPalette(
        enabled: Boolean,
        isLight: Boolean,
        colorsHex: List<Long>
    ) {
        val safeColors = colorsHex.ifEmpty { GatewayConfig.DEFAULT_CUSTOM_COLORS }.take(8)
        val csv = safeColors.joinToString(",") { it.toString(16) }
        context.gatewayDataStore.edit { prefs ->
            prefs[Keys.USE_CUSTOM_COLORS] = enabled
            prefs[Keys.CUSTOM_IS_LIGHT] = isLight
            prefs[Keys.CUSTOM_COLORS_CSV] = csv
        }
    }

    suspend fun setBackgroundAnim(style: BackgroundAnimStyle) {
        context.gatewayDataStore.edit { prefs ->
            prefs[Keys.BACKGROUND_ANIM] = style.code
        }
    }

    suspend fun setCustomLogoPath(path: String) {
        context.gatewayDataStore.edit { prefs ->
            if (path.isBlank()) prefs.remove(Keys.CUSTOM_LOGO_PATH)
            else prefs[Keys.CUSTOM_LOGO_PATH] = path
        }
    }

    suspend fun setCustomBackgroundMedia(path: String, type: CustomBgMediaType) {
        context.gatewayDataStore.edit { prefs ->
            if (path.isBlank() || type == CustomBgMediaType.NONE) {
                prefs.remove(Keys.CUSTOM_BG_PATH)
                prefs[Keys.CUSTOM_BG_TYPE] = CustomBgMediaType.NONE.code
            } else {
                prefs[Keys.CUSTOM_BG_PATH] = path
                prefs[Keys.CUSTOM_BG_TYPE] = type.code
            }
        }
    }

    suspend fun setCustomBgDim(dim: Float) {
        context.gatewayDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_BG_DIM] = dim.coerceIn(0.15f, 0.85f)
        }
    }

    suspend fun setCustomBgVideoSoundEnabled(enabled: Boolean) {
        context.gatewayDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_BG_VIDEO_SOUND] = enabled
        }
    }

    suspend fun setCustomBgVideoVolume(volume: Float) {
        context.gatewayDataStore.edit { prefs ->
            val safe = volume.coerceIn(0f, 1f)
            prefs[Keys.CUSTOM_BG_VIDEO_VOLUME] = safe
            if (safe > 0.01f) {
                prefs[Keys.CUSTOM_BG_VIDEO_SOUND] = true
            }
        }
    }

    suspend fun setCustomBgVideoSpeed(speed: Float) {
        context.gatewayDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_BG_VIDEO_SPEED] = speed.coerceIn(0.5f, 1.5f)
        }
    }

    suspend fun setCustomBgVideoPaused(paused: Boolean) {
        context.gatewayDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_BG_VIDEO_PAUSED] = paused
        }
    }

    suspend fun disconnectGateway() {
        context.gatewayDataStore.edit { prefs ->
            prefs.remove(Keys.PROJECT_NAME)
            prefs.remove(Keys.WEBHOOK_URL)
            prefs.remove(Keys.SECRET_API_KEY_ENC)
            prefs[Keys.IS_ONLINE] = false
            prefs[Keys.IS_CONFIGURED] = false
        }
    }

    private fun Preferences.toGatewayConfig(): GatewayConfig {
        val parsedCustom = this[Keys.CUSTOM_COLORS_CSV]
            ?.split(",")
            ?.mapNotNull { token -> token.trim().toLongOrNull(16) }
            ?.filter { it != 0L }
            ?.ifEmpty { null }
            ?: GatewayConfig.DEFAULT_CUSTOM_COLORS

        return GatewayConfig(
            projectName = this[Keys.PROJECT_NAME].orEmpty(),
            webhookUrl = this[Keys.WEBHOOK_URL].orEmpty(),
            secretApiKey = KeystoreCrypto.decrypt(this[Keys.SECRET_API_KEY_ENC].orEmpty()),
            simSlot = SimSlot.fromCode(this[Keys.SIM_SLOT] ?: SimSlot.ANY.code),
            enableBkash = this[Keys.ENABLE_BKASH] ?: true,
            enableNagad = this[Keys.ENABLE_NAGAD] ?: true,
            enableRocket = this[Keys.ENABLE_ROCKET] ?: true,
            enableAllSms = this[Keys.ENABLE_ALL_SMS] ?: true,
            isOnline = this[Keys.IS_ONLINE] ?: true,
            autoForward = this[Keys.AUTO_FORWARD] ?: true,
            autoDetectSimPayments = this[Keys.AUTO_DETECT_SIM_PAYMENTS] ?: true,
            autoSyncUsedStatus = this[Keys.AUTO_SYNC_USED_STATUS] ?: true,
            duplicateTrxLock = this[Keys.DUPLICATE_TRX_LOCK] ?: true,
            isConfigured = this[Keys.IS_CONFIGURED] ?: false,
            themeColor = AppThemeColor.fromCode(this[Keys.THEME_COLOR]),
            iconColor = AppIconVariant.fromCode(this[Keys.ICON_COLOR]),
            useCustomColors = this[Keys.USE_CUSTOM_COLORS] ?: false,
            customIsLight = this[Keys.CUSTOM_IS_LIGHT] ?: false,
            customColorsHex = parsedCustom,
            backgroundAnim = BackgroundAnimStyle.fromCode(this[Keys.BACKGROUND_ANIM]),
            customLogoPath = this[Keys.CUSTOM_LOGO_PATH].orEmpty(),
            customBgPath = this[Keys.CUSTOM_BG_PATH].orEmpty(),
            customBgType = CustomBgMediaType.fromCode(this[Keys.CUSTOM_BG_TYPE]),
            customBgDim = (this[Keys.CUSTOM_BG_DIM] ?: 0.56f).coerceIn(0.15f, 0.85f),
            customBgVideoSoundEnabled = this[Keys.CUSTOM_BG_VIDEO_SOUND] ?: true,
            customBgVideoVolume = (this[Keys.CUSTOM_BG_VIDEO_VOLUME] ?: 0.75f).coerceIn(0f, 1f),
            customBgVideoSpeed = (this[Keys.CUSTOM_BG_VIDEO_SPEED] ?: 1.0f).coerceIn(0.5f, 1.5f),
            customBgVideoPaused = this[Keys.CUSTOM_BG_VIDEO_PAUSED] ?: false
        )
    }
}
