package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.data.model.CustomBgMediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class SavedMediaResult(
    val success: Boolean,
    val path: String = "",
    val type: CustomBgMediaType = CustomBgMediaType.NONE,
    val message: String = ""
)

/**
 * Zero-permission local media storage manager for user-selected custom logo photos
 * and custom background media (static Photo, animated GIF/WebP, or looping Video).
 * Files are copied from Android Photo Picker content URIs into app-private filesDir.
 */
object CustomMediaManager {

    private const val MEDIA_DIR = "custom_media"
    private const val LOGO_PREFIX = "custom_logo_"
    private const val BG_PREFIX = "custom_bg_"
    private const val MAX_LOGO_SIZE_PX = 512
    private const val MAX_STATIC_BG_PX = 1920
    private const val MAX_GIF_BYTES = 120L * 1024L * 1024L // 120 MB safety limit for in-memory GIF decoding
    private const val MIN_FREE_SPACE_HEADROOM_BYTES = 120L * 1024L * 1024L // Keep 120 MB free on device

    private fun mediaDir(context: Context): File =
        File(context.filesDir, MEDIA_DIR).apply { if (!exists()) mkdirs() }

    fun isMediaSourceAvailable(context: Context, path: String): Boolean {
        if (path.isBlank()) return false
        if (path.startsWith("content://")) {
            return runCatching {
                context.contentResolver.openAssetFileDescriptor(Uri.parse(path), "r")?.use { true } ?: false
            }.getOrDefault(false)
        }
        val f = File(path)
        return f.exists() && f.length() > 0L
    }

    suspend fun saveCustomLogo(context: Context, uri: Uri): SavedMediaResult = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeScaledBitmap(context, uri, MAX_LOGO_SIZE_PX)
                ?: return@withContext SavedMediaResult(false, message = "Could not read selected image")
            val square = centerCropSquare(bitmap, MAX_LOGO_SIZE_PX)
            if (square !== bitmap) bitmap.recycle()

            val dir = mediaDir(context)
            dir.listFiles { f -> f.name.startsWith(LOGO_PREFIX) }?.forEach { it.delete() }

            val outFile = File(dir, "${LOGO_PREFIX}${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                square.compress(Bitmap.CompressFormat.PNG, 95, fos)
                fos.flush()
            }
            square.recycle()
            SavedMediaResult(
                success = true,
                path = outFile.absolutePath,
                type = CustomBgMediaType.IMAGE,
                message = "Custom OBS logo applied"
            )
        }.getOrElse { err ->
            SavedMediaResult(false, message = "Logo upload failed: ${err.message ?: "unsupported file"}")
        }
    }

    suspend fun clearCustomLogo(context: Context) = withContext(Dispatchers.IO) {
        runCatching {
            mediaDir(context).listFiles { f -> f.name.startsWith(LOGO_PREFIX) }?.forEach { it.delete() }
        }
    }

    /**
     * Requests the Android launcher to pin a Home Screen app shortcut using the user's
     * uploaded custom logo bitmap (Android OS restricts replacing compiled APK launcher icons
     * at runtime, so a pinned shortcut is the official way to put a user photo on the Home Screen).
     */
    fun pinCustomLogoShortcut(context: Context, logoPath: String, label: String = "OBS"): Boolean {
        if (logoPath.isBlank()) return false
        val file = File(logoPath)
        if (!file.exists()) return false
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false

        return runCatching {
            val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return false
            val adaptiveSize = 256
            val square = centerCropSquare(raw, adaptiveSize)
            if (square !== raw) raw.recycle()
            val rounded = cropCircleBitmap(square)
            square.recycle()

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_MAIN
                addCategory(Intent.CATEGORY_LAUNCHER)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }

            val shortcutId = "obs_custom_logo_${file.lastModified()}"
            val info = ShortcutInfoCompat.Builder(context, shortcutId)
                .setShortLabel(label.ifBlank { "OBS" }.take(14))
                .setLongLabel("${label.ifBlank { "OBS" }} Gateway")
                .setIcon(IconCompat.createWithBitmap(rounded))
                .setIntent(launchIntent)
                .build()

            ShortcutManagerCompat.requestPinShortcut(context, info, null)
        }.getOrDefault(false)
    }

    suspend fun saveCustomBackground(
        context: Context,
        uri: Uri,
        preferVideo: Boolean = false
    ): SavedMediaResult = withContext(Dispatchers.IO) {
        runCatching {
            val cr = context.contentResolver
            val mime = cr.getType(uri)?.lowercase(Locale.ROOT).orEmpty()
            val fileSize = queryFileSize(context, uri)
            val isVideo = preferVideo || mime.startsWith("video/")
            val header = readHeaderBytes(context, uri, 32)
            val isGifHeader = isGifMagic(header)
            val isAnimatedWebp = isAnimatedWebpMagic(header)
            val isGif = !isVideo && (mime == "image/gif" || isGifHeader || (mime == "image/webp" && isAnimatedWebp))

            val dir = mediaDir(context)
            val oldBgFiles = dir.listFiles { f -> f.name.startsWith(BG_PREFIX) }?.toList().orEmpty()

            when {
                isVideo -> {
                    val existingBytes = oldBgFiles.sumOf { it.length() }
                    val usableAfterCleanup = dir.usableSpace + existingBytes
                    val canSafelyCopy = fileSize <= 0L ||
                        (fileSize + MIN_FREE_SPACE_HEADROOM_BYTES) < usableAfterCleanup

                    if (canSafelyCopy) {
                        oldBgFiles.forEach { it.delete() }
                        val ext = when {
                            mime.contains("webm") -> "webm"
                            mime.contains("mkv") || mime.contains("matroska") -> "mkv"
                            mime.contains("3gp") -> "3gp"
                            mime.contains("quicktime") || mime.contains("mov") -> "mov"
                            else -> "mp4"
                        }
                        val outFile = File(dir, "${BG_PREFIX}${System.currentTimeMillis()}.$ext")
                        val copied = runCatching {
                            copyStreamUnlimited(context, uri, outFile)
                        }
                        if (copied.isSuccess && outFile.exists() && outFile.length() > 0L) {
                            return@withContext SavedMediaResult(
                                success = true,
                                path = outFile.absolutePath,
                                type = CustomBgMediaType.VIDEO,
                                message = "Full-length looping video background applied"
                            )
                        }
                        outFile.delete()
                    }

                    // Fallback for massive videos exceeding free internal storage: stream directly via persistable URI
                    val persisted = runCatching {
                        cr.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }.isSuccess
                    if (persisted || isMediaSourceAvailable(context, uri.toString())) {
                        oldBgFiles.forEach { it.delete() }
                        SavedMediaResult(
                            success = true,
                            path = uri.toString(),
                            type = CustomBgMediaType.VIDEO,
                            message = "Full-length video background linked & looping"
                        )
                    } else {
                        SavedMediaResult(
                            success = false,
                            message = "Not enough free storage to save this video"
                        )
                    }
                }

                isGif -> {
                    if (fileSize > MAX_GIF_BYTES) {
                        return@withContext SavedMediaResult(
                            success = false,
                            message = "GIF is too large (max 120 MB — use Video for long clips)"
                        )
                    }
                    oldBgFiles.forEach { it.delete() }
                    val ext = if (mime == "image/webp" || isAnimatedWebp) "webp" else "gif"
                    val outFile = File(dir, "${BG_PREFIX}${System.currentTimeMillis()}.$ext")
                    copyStreamWithLimit(context, uri, outFile, MAX_GIF_BYTES)
                    SavedMediaResult(
                        success = true,
                        path = outFile.absolutePath,
                        type = CustomBgMediaType.GIF,
                        message = "Custom animated GIF background applied"
                    )
                }

                else -> {
                    val bmp = decodeScaledBitmap(context, uri, MAX_STATIC_BG_PX)
                        ?: return@withContext SavedMediaResult(false, message = "Could not decode selected image")
                    oldBgFiles.forEach { it.delete() }
                    val outFile = File(dir, "${BG_PREFIX}${System.currentTimeMillis()}.jpg")
                    FileOutputStream(outFile).use { fos ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos)
                        fos.flush()
                    }
                    bmp.recycle()
                    SavedMediaResult(
                        success = true,
                        path = outFile.absolutePath,
                        type = CustomBgMediaType.IMAGE,
                        message = "Custom photo background applied"
                    )
                }
            }
        }.getOrElse { err ->
            SavedMediaResult(false, message = "Background upload failed: ${err.message ?: "unsupported file"}")
        }
    }

    suspend fun clearCustomBackground(context: Context) = withContext(Dispatchers.IO) {
        runCatching {
            mediaDir(context).listFiles { f -> f.name.startsWith(BG_PREFIX) }?.forEach { it.delete() }
        }
    }

    private fun queryFileSize(context: Context, uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && c.moveToFirst() && !c.isNull(idx)) c.getLong(idx) else -1L
            } ?: -1L
        }.getOrDefault(-1L)
    }

    private fun readHeaderBytes(context: Context, uri: Uri, count: Int): ByteArray {
        val buf = ByteArray(count)
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val read = input.read(buf)
                if (read > 0) buf.copyOf(read) else ByteArray(0)
            } ?: ByteArray(0)
        }.getOrDefault(ByteArray(0))
    }

    private fun isGifMagic(bytes: ByteArray): Boolean {
        if (bytes.size < 6) return false
        val sig = String(bytes, 0, 6, Charsets.US_ASCII)
        return sig == "GIF87a" || sig == "GIF89a"
    }

    private fun isAnimatedWebpMagic(bytes: ByteArray): Boolean {
        if (bytes.size < 21) return false
        val riff = String(bytes, 0, 4, Charsets.US_ASCII)
        val webp = String(bytes, 8, 4, Charsets.US_ASCII)
        if (riff != "RIFF" || webp != "WEBP") return false
        val chunk = String(bytes, 12, 4, Charsets.US_ASCII)
        if (chunk == "VP8X") {
            val flags = bytes[20].toInt() and 0xFF
            return (flags and 0x02) != 0 // Animation bit in VP8X extended WebP header
        }
        return false
    }

    private fun copyStreamUnlimited(context: Context, uri: Uri, dest: File) {
        val input = context.contentResolver.openInputStream(uri)
            ?: error("Unable to open selected video")
        val buffer = ByteArray(256 * 1024)
        input.use { src ->
            FileOutputStream(dest).use { dst ->
                while (true) {
                    val read = src.read(buffer)
                    if (read <= 0) break
                    dst.write(buffer, 0, read)
                }
                dst.flush()
            }
        }
    }

    private fun copyStreamWithLimit(context: Context, uri: Uri, dest: File, maxBytes: Long) {
        val input = context.contentResolver.openInputStream(uri)
            ?: error("Unable to open selected file")
        var total = 0L
        val buffer = ByteArray(64 * 1024)
        input.use { src ->
            FileOutputStream(dest).use { dst ->
                while (true) {
                    val read = src.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        dest.delete()
                        error("File exceeds limit")
                    }
                    dst.write(buffer, 0, read)
                }
                dst.flush()
            }
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val largest = maxOf(w, h)
                    if (largest > maxDim && largest > 0) {
                        val ratio = maxDim.toFloat() / largest.toFloat()
                        decoder.setTargetSize(
                            (w * ratio).toInt().coerceAtLeast(1),
                            (h * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        val origW = bounds.outWidth
        val origH = bounds.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sample = 1
        while ((origW / sample) > maxDim * 2 || (origH / sample) > maxDim * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: return null

        val largest = maxOf(decoded.width, decoded.height)
        if (largest <= maxDim) return decoded
        val scale = maxDim.toFloat() / largest.toFloat()
        val resized = Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).toInt().coerceAtLeast(1),
            (decoded.height * scale).toInt().coerceAtLeast(1),
            true
        )
        if (resized !== decoded) decoded.recycle()
        return resized
    }

    private fun centerCropSquare(src: Bitmap, targetSize: Int): Bitmap {
        val side = minOf(src.width, src.height)
        val x = (src.width - side) / 2
        val y = (src.height - side) / 2
        val cropped = Bitmap.createBitmap(src, x, y, side, side)
        if (side <= targetSize) return cropped
        val scaled = Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
        if (scaled !== cropped) cropped.recycle()
        return scaled
    }

    private fun cropCircleBitmap(src: Bitmap): Bitmap {
        val size = minOf(src.width, src.height)
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = Rect(0, 0, size, size)
        canvas.drawOval(RectF(rect), paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(src, rect, rect, paint)
        return output
    }
}
