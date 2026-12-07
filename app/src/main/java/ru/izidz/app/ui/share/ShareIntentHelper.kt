package ru.izidz.app.ui.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/** Writes a share image to app-private cache only. It is never added to MediaStore/Gallery. */
fun createShareFile(context: Context, bitmap: android.graphics.Bitmap): File {
    val folder = File(context.cacheDir, "dz_share")
    check(folder.exists() || folder.mkdirs()) { "Не удалось создать временную папку" }

    val file = File(folder, "schedule_${UUID.randomUUID()}.png")
    try {
        FileOutputStream(file).use { output ->
            check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output)) {
                "Не удалось закодировать PNG"
            }
            output.flush()
            output.fd.sync()
        }
        check(file.length() > PNG_HEADER_LENGTH) { "Создан пустой файл изображения" }
        return file
    } catch (error: Exception) {
        file.delete()
        throw error
    }
}

fun shareImageAndText(context: Context, file: File, text: String) {
    require(file.isFile && file.length() > PNG_HEADER_LENGTH) { "Файл изображения не найден или пуст" }
    val uri: Uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, text)
        clipData = ClipData.newUri(context.contentResolver, "Расписание и ДЗ", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(sendIntent, "Поделиться домашним заданием").apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
}

fun shareText(context: Context, text: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(sendIntent, "Поделиться текстом ДЗ").apply {
        if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
}

private const val PNG_HEADER_LENGTH = 8L
