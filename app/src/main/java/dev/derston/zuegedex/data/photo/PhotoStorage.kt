package dev.derston.zuegedex.data.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class PendingCapture(
    val file: File,
    val uri: Uri
)

class PhotoStorage(context: Context) {
    private val appContext = context.applicationContext
    private val photosDir = File(appContext.filesDir, PHOTOS_DIR_NAME)
    private val cameraCacheDir = File(appContext.cacheDir, CAMERA_CACHE_DIR_NAME)

    fun resolve(fileName: String): File = File(photosDir, fileName)

    fun createCameraCapture(): PendingCapture {
        cameraCacheDir.mkdirs()
        val file = File(cameraCacheDir, "${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            file
        )
        return PendingCapture(file = file, uri = uri)
    }

    suspend fun importPhoto(uri: Uri, tempFileToDelete: File? = null): String = withContext(Dispatchers.IO) {
        try {
            photosDir.mkdirs()
            val source = ImageDecoder.createSource(appContext.contentResolver, uri)
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val width = info.size.width
                val height = info.size.height
                val longest = max(width, height)
                if (longest > MAX_DIMENSION_PX) {
                    val scale = MAX_DIMENSION_PX.toFloat() / longest
                    decoder.setTargetSize(
                        (width * scale).roundToInt().coerceAtLeast(1),
                        (height * scale).roundToInt().coerceAtLeast(1)
                    )
                }
            }
            val fileName = "${UUID.randomUUID()}.webp"
            val outFile = File(photosDir, fileName)
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            try {
                outFile.outputStream().use { stream ->
                    check(bitmap.compress(format, WEBP_QUALITY, stream)) {
                        "Failed to compress photo to WebP"
                    }
                }
            } catch (t: Throwable) {
                outFile.delete()
                throw t
            } finally {
                bitmap.recycle()
            }
            fileName
        } finally {
            tempFileToDelete?.delete()
        }
    }

    suspend fun deleteUnused(usedFileNames: Set<String>) = withContext(Dispatchers.IO) {
        photosDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name !in usedFileNames) {
                file.delete()
            }
        }
        cameraCacheDir.listFiles()?.forEach { file ->
            if (file.isFile) {
                file.delete()
            }
        }
    }

    private companion object {
        const val PHOTOS_DIR_NAME = "photos"
        const val CAMERA_CACHE_DIR_NAME = "camera"
        const val MAX_DIMENSION_PX = 1600
        const val WEBP_QUALITY = 85
    }
}
