package ai.juanita.app

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AvatarPortraitStorageTest {

    @Test
    fun largePortraitIsDecodedAtBoundedDimensions() {
        val context = androidx.test.platform.app.InstrumentationRegistry
            .getInstrumentation().targetContext
        val source = File(context.cacheDir, "avatar-large-source.jpg")
        try {
            val bitmap = Bitmap.createBitmap(2400, 1800, Bitmap.Config.ARGB_8888)
            source.outputStream().use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, output)
            }
            bitmap.recycle()

            val decoded = decodeSampledPortrait(source)
            assertNotNull(decoded)
            assertTrue(decoded!!.width <= 1600)
            assertTrue(decoded.height <= 1600)
            assertTrue(decoded.width < 2400)
            decoded.recycle()
        } finally {
            source.delete()
        }
    }

    @Test
    fun emptyOrCorruptPortraitDoesNotThrowOrDecode() {
        val context = androidx.test.platform.app.InstrumentationRegistry
            .getInstrumentation().targetContext
        val empty = File(context.cacheDir, "avatar-empty.jpg")
        val corrupt = File(context.cacheDir, "avatar-corrupt.jpg")
        try {
            empty.writeBytes(byteArrayOf())
            corrupt.writeText("not an image")

            assertNull(decodeSampledPortrait(empty))
            assertNull(decodeSampledPortrait(corrupt))
        } finally {
            empty.delete()
            corrupt.delete()
        }
    }
}
