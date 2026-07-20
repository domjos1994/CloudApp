package de.domjos.cloudapp2.core.ui.helper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.VectorDrawable
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.toBitmap
import de.domjos.cloudapp2.core.ui.R
import java.io.ByteArrayOutputStream

class ImageHelper {

    companion object {
        fun convertImageByteArrayToBitmap(imageData: ByteArray): Bitmap? {
            return try {
                BitmapFactory.decodeByteArray(imageData, 0, imageData.size)
            } catch (_: Exception) {
                null
            }
        }

        fun convertResourceToByteArray(resourceId: Int, context: Context): ByteArray? {
            val drawable = AppCompatResources.getDrawable(context, resourceId)
            val bmp = (drawable as VectorDrawable).toBitmap()
            val stream = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 100, stream)
            return stream.toByteArray()
        }
    }
}