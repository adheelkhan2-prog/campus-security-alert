package com.safecampus.dut.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

object Evidence {
    fun dir(context: Context): File = File(context.filesDir, "evidence").apply { mkdirs() }
    fun newFile(context: Context): File = File(dir(context), "photo-${UUID.randomUUID()}.jpg")

    /** Copies a picked image into app storage, so the report keeps it even if the original is deleted. */
    suspend fun importUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val out = newFile(context)
            context.contentResolver.openInputStream(uri)?.use { input -> out.outputStream().use { input.copyTo(it) } } ?: return@runCatching null
            out.absolutePath
        }.getOrNull()
    }
}

/** Loads a down-sampled image from disk off the main thread. */
@Composable
fun rememberImage(path: String?, maxSize: Int = 1080): ImageBitmap? {
    val state = produceState<ImageBitmap?>(null, path) {
        value = if (path == null) null else withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                var sample = 1
                while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) sample *= 2
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
            }.getOrNull()
        }
    }
    return state.value
}
