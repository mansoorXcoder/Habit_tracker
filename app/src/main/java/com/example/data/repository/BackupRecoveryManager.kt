package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.Base64
import com.example.data.db.HabitDao
import com.example.data.model.AppLogoConfig
import com.example.data.model.AppThemeMode
import com.example.data.model.AppearanceMode
import com.example.data.model.BuiltInBackground
import com.example.data.model.BuiltInLogo
import com.example.data.model.CategoryEntity
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.HabitLogType
import com.example.data.model.HomeBackgroundConfig
import com.example.data.model.UserProfileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Handles persistent data backup, JSON recovery snapshots (with sensitive credentials redacted),
 * Android Keystore AES-256-GCM encrypted local mirrors, PBKDF2 passkey hashing/verification,
 * and deduplicated data restoration with strict input bounds.
 */
class BackupRecoveryManager(
    private val dao: HabitDao,
    private val context: Context? = null
) {
    companion object {
        private const val PREFS_NAME = "habitflow_cloud_backup_prefs"
        private const val KEY_LATEST_SNAPSHOT = "latest_backup_snapshot_enc"
        private const val KEY_ACCOUNT_SNAPSHOT_PREFIX = "account_snapshot_enc_"
        private const val KEY_ACCOUNT_PASSKEY_HASH_PREFIX = "account_passkey_hash_"
        private const val KEY_FALLBACK_AES_SECRET = "local_keystore_fallback_secret"
        private const val KEY_APPEARANCE_MODE = "appearance_mode"
        private const val KEY_THEME_MODE = "app_theme_mode"
        private const val KEY_BG_PRESET = "home_bg_preset"
        private const val KEY_BG_CUSTOM_PATH = "home_bg_custom_path"
        private const val KEY_BG_OPACITY = "home_bg_opacity"
        private const val KEY_BG_GRADIENT = "home_bg_gradient_intensity"
        private const val CUSTOM_BG_DIR_NAME = "backgrounds"
        private const val MAX_CUSTOM_BG_DIMENSION = 1600
        private const val KEY_LOGO_PRESET = "app_logo_preset"
        private const val KEY_LOGO_ICON_ID = "app_logo_icon_id"
        private const val KEY_LOGO_CUSTOM_PATH = "app_logo_custom_path"
        private const val CUSTOM_LOGO_DIR_NAME = "logos"
        private const val MAX_CUSTOM_LOGO_DIMENSION = 512
        const val MAX_IMAGE_UPLOAD_BYTES = 10L * 1024L * 1024L // 10 MB limit
        val SUPPORTED_IMAGE_MIME_TYPES = setOf(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/webp",
            "image/heic",
            "image/heif",
            "image/bmp",
            "image/x-ms-bmp",
            "image/gif"
        )
        private const val KEY_HEARTS_ENABLED = "hearts_enabled"
        private const val KEY_HAS_PROMPTED_HEARTS = "has_prompted_hearts_choice"
        private const val KEY_STREAK_THRESHOLD_PERCENT = "streak_threshold_percent"
        private const val BACKUP_FILE_NAME = "habitflow_recovery_snapshot.json"

        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "habitflow_backup_aes_master_key"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128

        private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
        private const val PBKDF2_ITERATIONS = 12000
        private const val PBKDF2_KEY_BITS = 256
        private const val HASH_PREFIX = "pbkdf2:"

        fun hashPasskey(rawPasskey: String): String {
            val clean = rawPasskey.trim()
            if (clean.isEmpty()) return ""
            if (clean.startsWith(HASH_PREFIX)) return clean
            val salt = ByteArray(16)
            SecureRandom().nextBytes(salt)
            val hashBytes = pbkdf2(clean.toCharArray(), salt)
            return "$HASH_PREFIX${toHex(salt)}:${toHex(hashBytes)}"
        }

        fun verifyPasskey(rawPasskey: String, storedHash: String): Boolean {
            if (storedHash.isBlank()) return true
            if (!storedHash.startsWith(HASH_PREFIX)) {
                return MessageDigest.isEqual(
                    rawPasskey.trim().toByteArray(Charsets.UTF_8),
                    storedHash.trim().toByteArray(Charsets.UTF_8)
                )
            }
            val parts = storedHash.removePrefix(HASH_PREFIX).split(":")
            if (parts.size != 2) return false
            val salt = fromHex(parts[0]) ?: return false
            val expectedHash = fromHex(parts[1]) ?: return false
            val candidateHash = pbkdf2(rawPasskey.trim().toCharArray(), salt)
            return MessageDigest.isEqual(expectedHash, candidateHash)
        }

        private fun pbkdf2(password: CharArray, salt: ByteArray): ByteArray {
            return try {
                val spec = PBEKeySpec(password, salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
                SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
            } catch (_: Exception) {
                val digest = MessageDigest.getInstance("SHA-256")
                digest.update(salt)
                digest.digest(String(password).toByteArray(Charsets.UTF_8))
            }
        }

        private fun toHex(bytes: ByteArray): String =
            bytes.joinToString("") { "%02x".format(it) }

        private fun fromHex(hex: String): ByteArray? {
            if (hex.length % 2 != 0) return null
            return try {
                ByteArray(hex.length / 2) { i ->
                    hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    fun getThemeMode(): AppThemeMode {
        val ctx = context ?: return AppThemeMode.LIGHT
        return try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            AppThemeMode.fromId(prefs.getString(KEY_THEME_MODE, AppThemeMode.LIGHT.id))
        } catch (_: Exception) {
            AppThemeMode.LIGHT
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        val ctx = context ?: return
        try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_THEME_MODE, mode.id).apply()
        } catch (_: Exception) {
        }
    }

    fun getAppearanceMode(): AppearanceMode {
        val ctx = context ?: return AppearanceMode.BLACK_AND_WHITE
        return try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            AppearanceMode.fromId(prefs.getString(KEY_APPEARANCE_MODE, AppearanceMode.BLACK_AND_WHITE.id))
        } catch (_: Exception) {
            AppearanceMode.BLACK_AND_WHITE
        }
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        val ctx = context ?: return
        try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_APPEARANCE_MODE, mode.id).apply()
        } catch (_: Exception) {
        }
    }

    fun getHomeBackgroundConfig(): HomeBackgroundConfig {
        val ctx = context ?: return HomeBackgroundConfig.Default
        return try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val preset = BuiltInBackground.fromId(
                prefs.getString(KEY_BG_PRESET, BuiltInBackground.MISTY_PEAKS.id)
            )
            val rawCustomPath = prefs.getString(KEY_BG_CUSTOM_PATH, null)?.takeIf { it.isNotBlank() }
            val validCustomPath = rawCustomPath?.takeIf { File(it).exists() }
            val opacity = prefs.getFloat(KEY_BG_OPACITY, HomeBackgroundConfig.DEFAULT_IMAGE_OPACITY)
            val gradient = prefs.getFloat(KEY_BG_GRADIENT, HomeBackgroundConfig.DEFAULT_GRADIENT_INTENSITY)
            HomeBackgroundConfig(
                selectedPreset = preset,
                customImagePath = validCustomPath,
                imageOpacity = opacity,
                gradientIntensity = gradient
            ).coerced()
        } catch (_: Exception) {
            HomeBackgroundConfig.Default
        }
    }

    fun saveHomeBackgroundConfig(config: HomeBackgroundConfig): HomeBackgroundConfig {
        val normalized = config.coerced()
        val ctx = context ?: return normalized
        try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_BG_PRESET, normalized.selectedPreset.id)
                .putString(KEY_BG_CUSTOM_PATH, normalized.customImagePath ?: "")
                .putFloat(KEY_BG_OPACITY, normalized.imageOpacity)
                .putFloat(KEY_BG_GRADIENT, normalized.gradientIntensity)
                .apply()
        } catch (_: Exception) {
        }
        return normalized
    }

    /**
     * Opens a content/file URI in a single pass using resilient Android fallback strategies:
     * 1. ContentResolver.openInputStream
     * 2. ContentResolver.openAssetFileDescriptor -> createInputStream
     * 3. ContentResolver.openFileDescriptor -> AutoCloseInputStream
     * 4. Direct file:// path fallback
     */
    private fun openUriStreamResilient(ctx: Context, uri: Uri): InputStream? {
        val resolver = ctx.contentResolver
        runCatching { resolver.openInputStream(uri) }.getOrNull()?.let { return it }
        runCatching { resolver.openAssetFileDescriptor(uri, "r")?.createInputStream() }.getOrNull()?.let { return it }
        runCatching {
            val pfd = resolver.openFileDescriptor(uri, "r")
            if (pfd != null) ParcelFileDescriptor.AutoCloseInputStream(pfd) else null
        }.getOrNull()?.let { return it }
        if (uri.scheme.equals("file", ignoreCase = true)) {
            val path = uri.path
            if (!path.isNullOrBlank()) {
                val f = File(path)
                if (f.exists() && f.canRead()) {
                    return runCatching { FileInputStream(f) }.getOrNull()
                }
            }
        }
        return null
    }

    /**
     * Buffers the selected image URI into a temporary local file in ONE single read pass,
     * eliminating double-open stream failures on Photo Picker / cloud / document providers
     * while enforcing the 10 MB size limit.
     */
    private fun copyUriToTempFile(ctx: Context, uri: Uri): File {
        val resolver = ctx.contentResolver
        val declaredMime = runCatching { resolver.getType(uri)?.lowercase()?.trim() }.getOrNull()
        if (!declaredMime.isNullOrBlank() &&
            declaredMime != "application/octet-stream" &&
            declaredMime != "image/*" &&
            !declaredMime.startsWith("image/")
        ) {
            throw IllegalArgumentException("Unsupported file type ($declaredMime). Please select an image file.")
        }

        // Fast pre-check when provider reports file size
        var declaredSize = -1L
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) {
                        declaredSize = cursor.getLong(idx)
                    }
                }
            }
        }
        if (declaredSize > MAX_IMAGE_UPLOAD_BYTES) {
            throw IllegalArgumentException("Image exceeds the 10 MB size limit. Please choose a smaller image.")
        }

        val tempFile = File.createTempFile("habitflow_img_import_", ".tmp", ctx.cacheDir)
        try {
            val input = openUriStreamResilient(ctx, uri)
                ?: throw IllegalStateException("Could not open the selected image. Try selecting a photo saved on your device.")
            var totalBytes = 0L
            input.use { src ->
                FileOutputStream(tempFile).use { dst ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = src.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_IMAGE_UPLOAD_BYTES) {
                            throw IllegalArgumentException("Image exceeds the 10 MB size limit. Please choose a smaller image.")
                        }
                        dst.write(buffer, 0, read)
                    }
                    dst.flush()
                }
            }
            if (totalBytes <= 0L) {
                throw IllegalArgumentException("Selected image file is empty.")
            }
            return tempFile
        } catch (e: Throwable) {
            runCatching { tempFile.delete() }
            throw e
        }
    }

    /**
     * Decodes and downsamples a buffered local image file safely.
     * Uses ImageDecoder on API 28+ (native EXIF rotation + JPG/PNG/WebP/HEIC/HEIF/GIF/BMP support)
     * with BitmapFactory fallback.
     */
    internal fun decodeAndResizeImageFile(sourceFile: File, maxDimension: Int): Bitmap {
        require(sourceFile.exists() && sourceFile.length() > 0L) {
            "Selected image file could not be read."
        }
        require(sourceFile.length() <= MAX_IMAGE_UPLOAD_BYTES) {
            "Image exceeds the 10 MB size limit. Please choose a smaller image."
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decodedViaImageDecoder = runCatching {
                val source = ImageDecoder.createSource(sourceFile)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val srcW = info.size.width
                    val srcH = info.size.height
                    val maxSide = maxOf(srcW, srcH)
                    if (maxSide > maxDimension && maxSide > 0) {
                        val scale = maxDimension.toFloat() / maxSide.toFloat()
                        val targetW = (srcW * scale).toInt().coerceAtLeast(1)
                        val targetH = (srcH * scale).toInt().coerceAtLeast(1)
                        decoder.setTargetSize(targetW, targetH)
                    }
                }
            }.getOrNull()
            if (decodedViaImageDecoder != null && decodedViaImageDecoder.width > 0 && decodedViaImageDecoder.height > 0) {
                return decodedViaImageDecoder
            }
        }

        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(sourceFile.absolutePath, boundsOptions)
        require(boundsOptions.outWidth > 0 && boundsOptions.outHeight > 0) {
            "Unsupported or corrupted image file. Please choose a JPG, PNG, or WebP photo."
        }

        var sampleSize = 1
        while (
            (boundsOptions.outWidth / sampleSize) > maxDimension ||
            (boundsOptions.outHeight / sampleSize) > maxDimension
        ) {
            sampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOptions)
            ?: error("Failed to decode selected image.")

        val maxSide = maxOf(decoded.width, decoded.height)
        if (maxSide <= maxDimension) return decoded

        val scale = maxDimension.toFloat() / maxSide.toFloat()
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        if (scaled != decoded) {
            decoded.recycle()
        }
        return scaled
    }

    private fun decodeUriToDownsampledBitmap(ctx: Context, uri: Uri, maxDimension: Int): Bitmap {
        // First try single-pass copy to local temp file (works reliably across all ContentProviders & Photo Picker)
        val tempResult = runCatching {
            val tempFile = copyUriToTempFile(ctx, uri)
            try {
                decodeAndResizeImageFile(tempFile, maxDimension)
            } finally {
                runCatching { tempFile.delete() }
            }
        }
        if (tempResult.isSuccess) return tempResult.getOrThrow()

        // Final fallback on API 28+: let ImageDecoder query ContentResolver directly (handles some virtual cloud URIs)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val direct = runCatching {
                val source = ImageDecoder.createSource(ctx.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val maxSide = maxOf(info.size.width, info.size.height)
                    if (maxSide > maxDimension && maxSide > 0) {
                        val scale = maxDimension.toFloat() / maxSide.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * scale).toInt().coerceAtLeast(1),
                            (info.size.height * scale).toInt().coerceAtLeast(1)
                        )
                    }
                }
            }
            if (direct.isSuccess) return direct.getOrThrow()
        }

        throw tempResult.exceptionOrNull()
            ?: IllegalStateException("Could not load selected image. Please try another photo.")
    }

    suspend fun importCustomBackgroundImage(uri: Uri): Result<HomeBackgroundConfig> = withContext(Dispatchers.IO) {
        runCatching {
            val ctx = context ?: error("Application context unavailable.")
            val bitmap = decodeUriToDownsampledBitmap(ctx, uri, MAX_CUSTOM_BG_DIMENSION)

            val bgDir = File(ctx.filesDir, CUSTOM_BG_DIR_NAME).apply { mkdirs() }
            val targetFile = File(bgDir, "custom_home_bg_${System.currentTimeMillis()}.jpg")
            try {
                FileOutputStream(targetFile).use { out ->
                    val ok = bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                    out.flush()
                    if (!ok) error("Failed to save background image.")
                }
            } finally {
                bitmap.recycle()
            }

            // Clean up older custom backgrounds only after the new file is safely written
            bgDir.listFiles()?.forEach { oldFile ->
                if (oldFile.isFile && oldFile.name.startsWith("custom_home_bg_") && oldFile.absolutePath != targetFile.absolutePath) {
                    runCatching { oldFile.delete() }
                }
            }

            val current = getHomeBackgroundConfig()
            val updated = current.copy(customImagePath = targetFile.absolutePath).coerced()
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_BG_PRESET, updated.selectedPreset.id)
                .putString(KEY_BG_CUSTOM_PATH, updated.customImagePath ?: "")
                .putFloat(KEY_BG_OPACITY, updated.imageOpacity)
                .putFloat(KEY_BG_GRADIENT, updated.gradientIntensity)
                .commit()
            updated
        }
    }

    private fun deleteCustomBackgroundFiles() {
        context?.let { ctx ->
            runCatching {
                val bgDir = File(ctx.filesDir, CUSTOM_BG_DIR_NAME)
                if (bgDir.exists()) {
                    bgDir.listFiles()?.forEach { file ->
                        if (file.isFile && file.name.startsWith("custom_home_bg_")) {
                            file.delete()
                        }
                    }
                }
            }
        }
    }

    fun removeHomeBackgroundConfig(): HomeBackgroundConfig {
        deleteCustomBackgroundFiles()
        return saveHomeBackgroundConfig(HomeBackgroundConfig.Removed)
    }

    fun resetHomeBackgroundConfig(): HomeBackgroundConfig {
        deleteCustomBackgroundFiles()
        return saveHomeBackgroundConfig(HomeBackgroundConfig.Default)
    }

    fun getAppLogoConfig(): AppLogoConfig {
        val ctx = context ?: return AppLogoConfig.Default
        return try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val rawPreset = prefs.getString(KEY_LOGO_PRESET, null)
            val preset = BuiltInLogo.fromId(rawPreset)
            val storedIconId = prefs.getString(KEY_LOGO_ICON_ID, null)
            val resolvedIconId = if (!storedIconId.isNullOrBlank()) {
                AppLogoConfig.normalizeIconId(storedIconId)
            } else if (!rawPreset.isNullOrBlank()) {
                AppLogoConfig.normalizeIconId(rawPreset)
            } else {
                AppLogoConfig.DEFAULT_ICON_ID
            }
            val rawCustomPath = prefs.getString(KEY_LOGO_CUSTOM_PATH, null)?.takeIf { it.isNotBlank() }
            val validCustomPath = rawCustomPath?.takeIf { File(it).exists() }
            AppLogoConfig(
                selectedPreset = preset,
                selectedIconId = resolvedIconId,
                customImagePath = validCustomPath
            )
        } catch (_: Exception) {
            AppLogoConfig.Default
        }
    }

    fun saveAppLogoConfig(config: AppLogoConfig): AppLogoConfig {
        val normalizedId = AppLogoConfig.normalizeIconId(config.selectedIconId)
        val normalized = config.copy(
            selectedPreset = BuiltInLogo.fromId(normalizedId),
            selectedIconId = normalizedId
        )
        val ctx = context ?: return normalized
        try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_LOGO_PRESET, normalized.selectedPreset.id)
                .putString(KEY_LOGO_ICON_ID, normalized.selectedIconId)
                .putString(KEY_LOGO_CUSTOM_PATH, normalized.customImagePath ?: "")
                .apply()
        } catch (_: Exception) {
        }
        return normalized
    }

    suspend fun importCustomLogoImage(uri: Uri): Result<AppLogoConfig> = withContext(Dispatchers.IO) {
        runCatching {
            val ctx = context ?: error("Application context unavailable.")
            val bitmap = decodeUriToDownsampledBitmap(ctx, uri, MAX_CUSTOM_LOGO_DIMENSION)

            val logoDir = File(ctx.filesDir, CUSTOM_LOGO_DIR_NAME).apply { mkdirs() }
            // Use lossless PNG so transparent logos retain crisp alpha channels
            val targetFile = File(logoDir, "custom_app_logo_${System.currentTimeMillis()}.png")
            try {
                FileOutputStream(targetFile).use { out ->
                    val ok = bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    out.flush()
                    if (!ok) error("Failed to save logo image.")
                }
            } finally {
                bitmap.recycle()
            }

            logoDir.listFiles()?.forEach { oldFile ->
                if (oldFile.isFile && oldFile.name.startsWith("custom_app_logo_") && oldFile.absolutePath != targetFile.absolutePath) {
                    runCatching { oldFile.delete() }
                }
            }

            val current = getAppLogoConfig()
            val updated = current.copy(customImagePath = targetFile.absolutePath)
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_LOGO_PRESET, updated.selectedPreset.id)
                .putString(KEY_LOGO_ICON_ID, updated.selectedIconId)
                .putString(KEY_LOGO_CUSTOM_PATH, updated.customImagePath ?: "")
                .commit()
            updated
        }
    }

    fun resetAppLogoConfig(): AppLogoConfig {
        context?.let { ctx ->
            runCatching {
                val logoDir = File(ctx.filesDir, CUSTOM_LOGO_DIR_NAME)
                if (logoDir.exists()) {
                    logoDir.listFiles()?.forEach { file ->
                        if (file.isFile && file.name.startsWith("custom_app_logo_")) {
                            file.delete()
                        }
                    }
                }
            }
        }
        return saveAppLogoConfig(AppLogoConfig.Default)
    }

    fun isHeartsEnabled(): Boolean {
        val ctx = context ?: return false
        return try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getBoolean(KEY_HEARTS_ENABLED, false)
        } catch (_: Exception) {
            false
        }
    }

    fun setHeartsEnabled(enabled: Boolean) {
        val ctx = context ?: return
        try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putBoolean(KEY_HEARTS_ENABLED, enabled)
                .putBoolean(KEY_HAS_PROMPTED_HEARTS, true)
                .apply()
        } catch (_: Exception) {
        }
    }

    fun getStreakThresholdPercent(): Int {
        val ctx = context ?: return UserProfileEntity.DEFAULT_STREAK_THRESHOLD_PERCENT
        return try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getInt(KEY_STREAK_THRESHOLD_PERCENT, UserProfileEntity.DEFAULT_STREAK_THRESHOLD_PERCENT)
                .coerceIn(
                    UserProfileEntity.MIN_STREAK_THRESHOLD_PERCENT,
                    UserProfileEntity.MAX_STREAK_THRESHOLD_PERCENT
                )
        } catch (_: Exception) {
            UserProfileEntity.DEFAULT_STREAK_THRESHOLD_PERCENT
        }
    }

    fun setStreakThresholdPercent(percent: Int): Int {
        val safe = percent.coerceIn(
            UserProfileEntity.MIN_STREAK_THRESHOLD_PERCENT,
            UserProfileEntity.MAX_STREAK_THRESHOLD_PERCENT
        )
        val ctx = context ?: return safe
        try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putInt(KEY_STREAK_THRESHOLD_PERCENT, safe).apply()
        } catch (_: Exception) {
        }
        return safe
    }

    fun hasPromptedHeartsChoice(): Boolean {
        val ctx = context ?: return true
        return try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getBoolean(KEY_HAS_PROMPTED_HEARTS, false)
        } catch (_: Exception) {
            true
        }
    }

    fun setHasPromptedHeartsChoice(prompted: Boolean) {
        val ctx = context ?: return
        try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putBoolean(KEY_HAS_PROMPTED_HEARTS, prompted).apply()
        } catch (_: Exception) {
        }
    }

    /**
     * Generates a portable JSON backup snapshot.
     * Security (SEC-01 & SEC-05): `syncKey` is strictly excluded from exported JSON payloads.
     */
    suspend fun createSnapshotJson(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val profile = dao.getUserProfileSync() ?: UserProfileEntity()
            val categories = dao.getAllCategoriesSync()
            val habits = dao.getAllHabitsList()
            val logs = dao.getAllLogsSync()
            val appearanceMode = getAppearanceMode()
            val themeMode = getThemeMode()
            val homeBg = getHomeBackgroundConfig()
            val appLogo = getAppLogoConfig()
            val heartsEnabled = isHeartsEnabled()
            val streakThresholdPercent = getStreakThresholdPercent()

            val root = JSONObject()
            root.put("version", 4)
            root.put("exportedAt", System.currentTimeMillis())

            val profileObj = JSONObject().apply {
                put("userName", profile.userName.take(HabitRepository.MAX_TITLE_LENGTH))
                put("userEmail", profile.userEmail.take(HabitRepository.MAX_TITLE_LENGTH))
                // SEC-01 / SEC-05: Never export syncKey or passkey hashes in JSON snapshots
                put("livesCount", profile.livesCount)
                put("maxLivesCount", profile.maxLivesCount)
                put("rewardedMilestonesCsv", profile.rewardedMilestonesCsv)
                put("consumedLifeDatesCsv", profile.consumedLifeDatesCsv)
                put("morningReminderEnabled", profile.morningReminderEnabled)
                put("morningReminderTime", profile.morningReminderTime)
                put("customMorningMessage", profile.customMorningMessage.take(HabitRepository.MAX_SUBTITLE_LENGTH))
                put("morningBannerDismissedDate", profile.morningBannerDismissedDate)
                put("hasSeededInitialData", profile.hasSeededInitialData)
                put("lastSyncedAt", System.currentTimeMillis())
            }
            root.put("profile", profileObj)

            val settingsObj = JSONObject().apply {
                put("themeMode", themeMode.id)
                put("appearanceMode", appearanceMode.id)
                put("homeBgPreset", homeBg.selectedPreset.id)
                put("homeBgOpacity", homeBg.imageOpacity.toDouble())
                put("homeBgGradientIntensity", homeBg.gradientIntensity.toDouble())
                put("appLogoPreset", appLogo.selectedPreset.id)
                put("appLogoIconId", appLogo.resolvedIconId())
                put("heartsEnabled", heartsEnabled)
                put("streakThresholdPercent", streakThresholdPercent)
                put("morningReminderEnabled", profile.morningReminderEnabled)
                put("morningReminderTime", profile.morningReminderTime)
                put("customMorningMessage", profile.customMorningMessage.take(HabitRepository.MAX_SUBTITLE_LENGTH))
            }
            root.put("settings", settingsObj)

            val statsObj = JSONObject().apply {
                put("totalHabits", habits.count { it.isActiveNow() })
                put("totalHistoricalHabits", habits.size)
                put("totalCompletions", logs.count { it.completed })
                put("livesCount", profile.livesCount)
                put("maxLivesCount", profile.maxLivesCount)
                put("rewardedMilestonesCount", profile.getRewardedMilestones().size)
            }
            root.put("statistics", statsObj)

            val catArray = JSONArray()
            categories.forEach { cat ->
                catArray.put(
                    JSONObject().apply {
                        put("id", cat.id)
                        put("name", cat.name.take(HabitRepository.MAX_CATEGORY_LENGTH))
                        put("isDefault", cat.isDefault)
                        put("createdAt", cat.createdAt)
                    }
                )
            }
            root.put("categories", catArray)

            val habitArray = JSONArray()
            habits.forEach { h ->
                habitArray.put(
                    JSONObject().apply {
                        put("id", h.id)
                        put("title", h.title.take(HabitRepository.MAX_TITLE_LENGTH))
                        put("subtitle", h.subtitle.take(HabitRepository.MAX_SUBTITLE_LENGTH))
                        put("category", h.category.take(HabitRepository.MAX_CATEGORY_LENGTH))
                        put("iconName", h.iconName.take(30))
                        put("goalDuration", h.goalDuration.take(HabitRepository.MAX_DURATION_LENGTH))
                        put("frequency", h.frequency.take(HabitRepository.MAX_FREQUENCY_LENGTH))
                        put("reminderTime", h.reminderTime.take(20))
                        put("reminderEnabled", h.reminderEnabled)
                        put("orderIndex", h.orderIndex)
                        put("createdAt", h.createdAt)
                        put("logType", h.resolvedLogType().id)
                        put("targetValue", h.resolvedTargetValue())
                        put("effectiveStartDate", h.effectiveStartDate.take(10))
                        put("isArchived", h.isArchived)
                        put("archivedAtDate", h.archivedAtDate.take(10))
                        put("isDeleted", h.isDeleted)
                        put("deletedAtDate", h.deletedAtDate.take(10))
                        put("inactiveRanges", h.inactiveRanges.take(2000))
                        put("scheduleHistory", h.scheduleHistory.take(4000))
                    }
                )
            }
            root.put("habits", habitArray)

            val logArray = JSONArray()
            logs.forEach { l ->
                logArray.put(
                    JSONObject().apply {
                        put("habitId", l.habitId)
                        put("dateString", l.dateString)
                        put("completed", l.completed)
                        put("completedAt", l.completedAt)
                        put("logValue", l.logValue)
                        put("logNote", l.logNote.take(HabitLogType.MAX_LOG_NOTE_LENGTH))
                        put("logStatus", l.logStatus.take(20))
                        put("targetSnapshot", l.targetSnapshot)
                        put("logUid", l.logUid.take(64))
                    }
                )
            }
            root.put("logs", logArray)

            val jsonString = root.toString()
            persistMirrorSnapshot(jsonString, profile.userEmail)
            jsonString
        }
    }

    suspend fun restoreFromSnapshotJson(
        jsonString: String,
        forceOverwrite: Boolean = true
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = jsonString.trim()
            require(trimmed.isNotBlank()) { "Backup data is empty." }
            require(trimmed.length <= 2_000_000) { "Backup snapshot exceeds maximum allowed size." }
            val root = try {
                JSONObject(trimmed)
            } catch (e: Exception) {
                throw IllegalArgumentException("Invalid backup file: not a valid JSON object.", e)
            }

            val hasHabitsArray = root.has("habits") && root.optJSONArray("habits") != null
            val hasProfileObject = root.has("profile") && root.optJSONObject("profile") != null
            require(hasHabitsArray || hasProfileObject) {
                "Invalid backup file: missing required HabitFlow backup data ('habits' or 'profile')."
            }
            if (root.has("habits")) {
                require(root.optJSONArray("habits") != null) { "Invalid backup file: 'habits' must be an array." }
            }
            if (root.has("logs")) {
                require(root.optJSONArray("logs") != null) { "Invalid backup file: 'logs' must be an array." }
            }

            val settingsObj = root.optJSONObject("settings")
            val profileObj = root.optJSONObject("profile")
            val importedTheme = settingsObj?.optString("themeMode", "")
            if (!importedTheme.isNullOrBlank()) {
                setThemeMode(AppThemeMode.fromId(importedTheme))
            }
            val importedAppearance = settingsObj?.optString("appearanceMode", "")
                ?.ifBlank { profileObj?.optString("appearanceMode", "") ?: "" }
            if (!importedAppearance.isNullOrBlank()) {
                setAppearanceMode(AppearanceMode.fromId(importedAppearance))
            }
            val importedLogoIconId = settingsObj?.optString("appLogoIconId", "")
            val importedLogoPreset = settingsObj?.optString("appLogoPreset", "")
            if (!importedLogoIconId.isNullOrBlank() || !importedLogoPreset.isNullOrBlank()) {
                val resolvedId = AppLogoConfig.normalizeIconId(
                    importedLogoIconId?.takeIf { it.isNotBlank() } ?: importedLogoPreset
                )
                val currentLogo = getAppLogoConfig()
                saveAppLogoConfig(
                    currentLogo.copy(
                        selectedPreset = BuiltInLogo.fromId(resolvedId),
                        selectedIconId = resolvedId
                    )
                )
            }
            if (settingsObj != null && settingsObj.has("heartsEnabled")) {
                setHeartsEnabled(settingsObj.optBoolean("heartsEnabled", false))
            }
            if (settingsObj != null && settingsObj.has("streakThresholdPercent")) {
                setStreakThresholdPercent(
                    settingsObj.optInt(
                        "streakThresholdPercent",
                        UserProfileEntity.DEFAULT_STREAK_THRESHOLD_PERCENT
                    )
                )
            }
            if (settingsObj != null && (settingsObj.has("homeBgPreset") || settingsObj.has("homeBgOpacity") || settingsObj.has("homeBgGradientIntensity"))) {
                val currentBg = getHomeBackgroundConfig()
                val restoredPreset = if (settingsObj.has("homeBgPreset")) {
                    BuiltInBackground.fromId(settingsObj.optString("homeBgPreset", currentBg.selectedPreset.id))
                } else {
                    currentBg.selectedPreset
                }
                val restoredOpacity = if (settingsObj.has("homeBgOpacity")) {
                    settingsObj.optDouble("homeBgOpacity", currentBg.imageOpacity.toDouble()).toFloat()
                } else {
                    currentBg.imageOpacity
                }
                val restoredGradient = if (settingsObj.has("homeBgGradientIntensity")) {
                    settingsObj.optDouble("homeBgGradientIntensity", currentBg.gradientIntensity.toDouble()).toFloat()
                } else {
                    currentBg.gradientIntensity
                }
                saveHomeBackgroundConfig(
                    currentBg.copy(
                        selectedPreset = restoredPreset,
                        imageOpacity = restoredOpacity,
                        gradientIntensity = restoredGradient
                    )
                )
            }

            val existingProfile = dao.getUserProfileSync() ?: UserProfileEntity()
            val incomingExportedAt = root.optLong("exportedAt", 0L)
            if (!forceOverwrite && incomingExportedAt > 0L && existingProfile.lastSyncedAt > incomingExportedAt) {
                throw IllegalStateException(
                    "Backup snapshot is older than the currently synced data. Confirm overwrite to restore an older snapshot."
                )
            }
            val restoredProfile = if (profileObj != null) {
                existingProfile.copy(
                    userName = profileObj.optString("userName", existingProfile.userName)
                        .trim()
                        .take(HabitRepository.MAX_TITLE_LENGTH)
                        .ifEmpty { existingProfile.userName },
                    userEmail = profileObj.optString("userEmail", existingProfile.userEmail)
                        .trim()
                        .take(HabitRepository.MAX_TITLE_LENGTH),
                    // Never import raw syncKey from external JSON
                    syncKey = existingProfile.syncKey,
                    livesCount = profileObj.optInt("livesCount", UserProfileEntity.INITIAL_LIVES_COUNT)
                        .coerceIn(0, UserProfileEntity.MAX_LIVES_COUNT),
                    maxLivesCount = profileObj.optInt("maxLivesCount", UserProfileEntity.MAX_LIVES_COUNT)
                        .coerceIn(1, 99),
                    rewardedMilestonesCsv = profileObj.optString("rewardedMilestonesCsv", "").take(2000),
                    consumedLifeDatesCsv = profileObj.optString("consumedLifeDatesCsv", "").take(2000),
                    morningReminderEnabled = profileObj.optBoolean(
                        "morningReminderEnabled",
                        settingsObj?.optBoolean("morningReminderEnabled", true) ?: true
                    ),
                    morningReminderTime = profileObj.optString(
                        "morningReminderTime",
                        settingsObj?.optString("morningReminderTime", "8:00 AM") ?: "8:00 AM"
                    ).take(20),
                    customMorningMessage = profileObj.optString(
                        "customMorningMessage",
                        settingsObj?.optString("customMorningMessage", existingProfile.customMorningMessage)
                            ?: existingProfile.customMorningMessage
                    ).take(HabitRepository.MAX_SUBTITLE_LENGTH),
                    hasSeededInitialData = true,
                    lastSyncedAt = maxOf(System.currentTimeMillis(), incomingExportedAt),
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                existingProfile.copy(
                    hasSeededInitialData = true,
                    lastSyncedAt = maxOf(System.currentTimeMillis(), incomingExportedAt)
                )
            }

            // Parse and deduplicate categories by case-insensitive name with strict length bounds
            val catArray = root.optJSONArray("categories") ?: JSONArray()
            val categoriesByName = linkedMapOf<String, CategoryEntity>()
            val maxCategories = minOf(catArray.length(), 50)
            for (i in 0 until maxCategories) {
                val obj = catArray.getJSONObject(i)
                val name = obj.optString("name", "")
                    .trim()
                    .take(HabitRepository.MAX_CATEGORY_LENGTH)
                if (name.isNotEmpty() && name.lowercase() !in categoriesByName) {
                    categoriesByName[name.lowercase()] = CategoryEntity(
                        id = obj.optLong("id", 0L),
                        name = name,
                        isDefault = obj.optBoolean("isDefault", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                }
            }

            // Parse and deduplicate habits: cap active habits at MAX_HABITS_LIMIT (10) while preserving archived/deleted history
            val habitArray = root.optJSONArray("habits") ?: JSONArray()
            val habitsList = mutableListOf<HabitEntity>()
            val seenActiveTitles = mutableSetOf<String>()
            val seenIds = mutableSetOf<Long>()
            val idRemap = mutableMapOf<Long, Long>()
            var activeImportedCount = 0

            val maxTotalHabits = minOf(habitArray.length(), 200)
            for (i in 0 until maxTotalHabits) {
                val obj = habitArray.getJSONObject(i)
                val title = obj.optString("title", "")
                    .trim()
                    .take(HabitRepository.MAX_TITLE_LENGTH)
                if (title.isEmpty()) continue

                val isArchived = obj.optBoolean("isArchived", false)
                val isDeleted = obj.optBoolean("isDeleted", false)
                val isActive = !isArchived && !isDeleted

                if (isActive && activeImportedCount >= UserProfileEntity.MAX_HABITS_LIMIT) continue
                val titleKey = title.lowercase()
                if (isActive && titleKey in seenActiveTitles) continue

                val rawId = obj.optLong("id", (i + 1).toLong())
                var assignedId = if (rawId > 0L) rawId else (i + 1).toLong()
                while (assignedId in seenIds) {
                    assignedId++
                }
                seenIds.add(assignedId)
                if (isActive) {
                    seenActiveTitles.add(titleKey)
                    activeImportedCount++
                }
                idRemap[rawId] = assignedId

                habitsList.add(
                    HabitEntity(
                        id = assignedId,
                        title = title,
                        subtitle = obj.optString("subtitle", "")
                            .trim()
                            .take(HabitRepository.MAX_SUBTITLE_LENGTH),
                        category = obj.optString("category", "Productivity")
                            .trim()
                            .take(HabitRepository.MAX_CATEGORY_LENGTH)
                            .ifEmpty { "Productivity" },
                        iconName = obj.optString("iconName", "code").trim().take(30),
                        goalDuration = obj.optString("goalDuration", "30 min")
                            .trim()
                            .take(HabitRepository.MAX_DURATION_LENGTH),
                        frequency = obj.optString("frequency", "Daily")
                            .trim()
                            .take(HabitRepository.MAX_FREQUENCY_LENGTH),
                        reminderTime = obj.optString("reminderTime", "9:00 AM").trim().take(20),
                        reminderEnabled = obj.optBoolean("reminderEnabled", true),
                        orderIndex = obj.optInt("orderIndex", i),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        logType = HabitLogType.fromId(obj.optString("logType", HabitLogType.CHECK.id)).id,
                        targetValue = obj.optInt("targetValue", 1)
                            .coerceIn(HabitLogType.MIN_TARGET_VALUE, HabitLogType.MAX_TARGET_VALUE),
                        effectiveStartDate = obj.optString("effectiveStartDate", "").trim().take(10),
                        isArchived = isArchived,
                        archivedAtDate = obj.optString("archivedAtDate", "").trim().take(10),
                        isDeleted = isDeleted,
                        deletedAtDate = obj.optString("deletedAtDate", "").trim().take(10),
                        inactiveRanges = obj.optString("inactiveRanges", "").trim().take(2000),
                        scheduleHistory = obj.optString("scheduleHistory", "").trim().take(4000)
                    )
                )
            }

            val validHabitIds = habitsList.map { it.id }.toSet()

            // Parse and deduplicate logs by (habitId, dateString)
            val logArray = root.optJSONArray("logs") ?: JSONArray()
            val logsMap = linkedMapOf<Pair<Long, String>, HabitLogEntity>()
            val maxLogs = minOf(logArray.length(), 10000)
            for (i in 0 until maxLogs) {
                val obj = logArray.getJSONObject(i)
                val rawHabitId = obj.optLong("habitId", 0L)
                val mappedHabitId = idRemap[rawHabitId] ?: rawHabitId
                val dateStr = obj.optString("dateString", "").trim()
                if (mappedHabitId in validHabitIds && dateStr.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                    val pairKey = mappedHabitId to dateStr
                    logsMap[pairKey] = HabitLogEntity(
                        habitId = mappedHabitId,
                        dateString = dateStr,
                        completed = obj.optBoolean("completed", false),
                        completedAt = obj.optLong("completedAt", System.currentTimeMillis()),
                        logValue = obj.optInt("logValue", 0)
                            .coerceIn(HabitLogType.MIN_LOG_VALUE, HabitLogType.MAX_LOG_VALUE),
                        logNote = obj.optString("logNote", "").trim().take(HabitLogType.MAX_LOG_NOTE_LENGTH),
                        logStatus = obj.optString("logStatus", "").trim().take(20),
                        targetSnapshot = obj.optInt("targetSnapshot", 0).coerceAtLeast(0),
                        logUid = obj.optString("logUid", "${mappedHabitId}_${dateStr}").trim().take(64)
                    )
                }
            }

            dao.restoreFullSnapshot(
                profile = restoredProfile,
                categories = categoriesByName.values.toList(),
                habits = habitsList,
                logs = logsMap.values.toList()
            )

            persistMirrorSnapshot(jsonString, restoredProfile.userEmail)
            activeImportedCount
        }
    }

    /**
     * Saves or restores a local device profile backup.
     * Security (SEC-01 & SEC-04):
     * - Passkeys are hashed with salted PBKDF2-HMAC-SHA256 before persistence.
     * - Restoring an existing profile that has a passkey hash requires a matching passkey.
     */
    suspend fun syncAccountData(email: String, syncKey: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanEmail = email.trim().lowercase().take(HabitRepository.MAX_TITLE_LENGTH)
            val cleanKey = syncKey.trim()
            require(cleanEmail.isNotEmpty() || cleanKey.isNotEmpty()) {
                "Please enter a profile email or recovery passkey."
            }

            val accountId = cleanEmail.ifEmpty { "default_local_profile" }
            val currentHabits = dao.getAllHabitsList()
            val currentLogs = dao.getAllLogsSync()
            val storedAccountJson = loadMirrorSnapshot(accountId)
            val storedPasskeyHash = loadAccountPasskeyHash(accountId)

            if (storedAccountJson != null && currentLogs.isEmpty()) {
                if (storedPasskeyHash.isNotBlank() && !verifyPasskey(cleanKey, storedPasskeyHash)) {
                    throw SecurityException("Invalid recovery passkey for profile '$accountId'.")
                }
                restoreFromSnapshotJson(storedAccountJson).getOrThrow()
                val profile = dao.getUserProfileSync() ?: UserProfileEntity()
                val effectiveHash = if (cleanKey.isNotEmpty()) hashPasskey(cleanKey) else storedPasskeyHash
                dao.insertOrUpdateUserProfile(
                    profile.copy(
                        userEmail = cleanEmail,
                        syncKey = effectiveHash,
                        lastSyncedAt = System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis()
                    )
                )
                "Local backup recovered (${dao.getAllHabitsList().size} habits restored)."
            } else {
                if (storedPasskeyHash.isNotBlank() && cleanKey.isNotEmpty() && !verifyPasskey(cleanKey, storedPasskeyHash)) {
                    throw SecurityException("Recovery passkey does not match the existing passkey for '$accountId'.")
                }
                val profile = dao.getUserProfileSync() ?: UserProfileEntity()
                val passkeyHashToStore = when {
                    cleanKey.isNotEmpty() -> hashPasskey(cleanKey)
                    storedPasskeyHash.isNotBlank() -> storedPasskeyHash
                    else -> profile.syncKey
                }
                val updatedProfile = profile.copy(
                    userEmail = cleanEmail,
                    syncKey = passkeyHashToStore,
                    lastSyncedAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
                dao.insertOrUpdateUserProfile(updatedProfile)
                if (passkeyHashToStore.isNotBlank()) {
                    saveAccountPasskeyHash(accountId, passkeyHashToStore)
                }
                val snapshot = createSnapshotJson().getOrThrow()
                persistMirrorSnapshot(snapshot, accountId)
                "Saved ${currentHabits.size} habits and ${currentLogs.count { it.completed }} completions to encrypted local backup."
            }
        }
    }

    suspend fun tryAutoRecoverIfDatabaseCleared(): Boolean = withContext(Dispatchers.IO) {
        try {
            val profile = dao.getUserProfileSync()
            if (profile != null) return@withContext false

            val snapshot = loadMirrorSnapshot(null)
            if (!snapshot.isNullOrBlank()) {
                restoreFromSnapshotJson(snapshot)
                return@withContext true
            }
        } catch (_: Exception) {
        }
        false
    }

    private fun persistMirrorSnapshot(json: String, accountKey: String?) {
        val ctx = context ?: return
        try {
            val encryptedPayload = encryptPayload(ctx, json)
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val editor = prefs.edit().putString(KEY_LATEST_SNAPSHOT, encryptedPayload)
            if (!accountKey.isNullOrBlank()) {
                editor.putString(KEY_ACCOUNT_SNAPSHOT_PREFIX + accountKey.lowercase(), encryptedPayload)
            }
            editor.apply()

            val file = File(ctx.filesDir, BACKUP_FILE_NAME)
            file.writeText(encryptedPayload)
        } catch (_: Exception) {
        }
    }

    private fun loadMirrorSnapshot(accountKey: String?): String? {
        val ctx = context ?: return null
        return try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (!accountKey.isNullOrBlank()) {
                val accountSpecific = prefs.getString(KEY_ACCOUNT_SNAPSHOT_PREFIX + accountKey.lowercase(), null)
                if (!accountSpecific.isNullOrBlank()) {
                    return decryptPayload(ctx, accountSpecific)
                }
            }
            val latestPref = prefs.getString(KEY_LATEST_SNAPSHOT, null)
            if (!latestPref.isNullOrBlank()) {
                return decryptPayload(ctx, latestPref)
            }

            val file = File(ctx.filesDir, BACKUP_FILE_NAME)
            if (file.exists()) decryptPayload(ctx, file.readText()) else null
        } catch (_: Exception) {
            null
        }
    }

    private fun saveAccountPasskeyHash(accountKey: String, passkeyHash: String) {
        val ctx = context ?: return
        try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_ACCOUNT_PASSKEY_HASH_PREFIX + accountKey.lowercase(), passkeyHash)
                .apply()
        } catch (_: Exception) {
        }
    }

    private fun loadAccountPasskeyHash(accountKey: String): String {
        val ctx = context ?: return ""
        return try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getString(KEY_ACCOUNT_PASSKEY_HASH_PREFIX + accountKey.lowercase(), "") ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    private fun getOrCreateSecretKey(ctx: Context): SecretKey {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existingKey = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
            if (existingKey != null) return existingKey

            val keyGenSpec = android.security.keystore.KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or
                    android.security.keystore.KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()

            val keyGenerator = KeyGenerator.getInstance(
                android.security.keystore.KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE
            )
            keyGenerator.init(keyGenSpec)
            keyGenerator.generateKey()
        } catch (_: Exception) {
            // Fallback for local JVM / Robolectric unit tests where AndroidKeyStore hardware provider is absent
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val existingEncoded = prefs.getString(KEY_FALLBACK_AES_SECRET, null)
            if (!existingEncoded.isNullOrBlank()) {
                val raw = Base64.decode(existingEncoded, Base64.NO_WRAP)
                SecretKeySpec(raw, "AES")
            } else {
                val randomBytes = ByteArray(32)
                SecureRandom().nextBytes(randomBytes)
                prefs.edit()
                    .putString(KEY_FALLBACK_AES_SECRET, Base64.encodeToString(randomBytes, Base64.NO_WRAP))
                    .apply()
                SecretKeySpec(randomBytes, "AES")
            }
        }
    }

    private fun encryptPayload(ctx: Context, plaintext: String): String {
        return try {
            val secretKey = getOrCreateSecretKey(ctx)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + cipherBytes.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
            "ENCv1:" + Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Exception) {
            plaintext
        }
    }

    private fun decryptPayload(ctx: Context, stored: String): String? {
        if (!stored.startsWith("ENCv1:")) {
            return if (stored.trim().startsWith("{")) stored else null
        }
        return try {
            val secretKey = getOrCreateSecretKey(ctx)
            val raw = Base64.decode(stored.removePrefix("ENCv1:"), Base64.NO_WRAP)
            if (raw.size <= GCM_IV_LENGTH) return null
            val iv = raw.copyOfRange(0, GCM_IV_LENGTH)
            val cipherBytes = raw.copyOfRange(GCM_IV_LENGTH, raw.size)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    fun clearMirrors() {
        val ctx = context ?: return
        try {
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
            val file = File(ctx.filesDir, BACKUP_FILE_NAME)
            if (file.exists()) file.delete()
        } catch (_: Exception) {
        }
    }
}
