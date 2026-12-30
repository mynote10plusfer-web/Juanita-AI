package ai.juanita.app.memory

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VisualMemoryStoreInstrumentedTest {

    @Test
    fun explicitlySavedVisualReferenceIsEncryptedReadableAndDeletedByFullReset() {
        val context = isolatedContext()
        VisualMemoryStore.resetInstanceForTests()
        val store = VisualMemoryStore.getInstance(context)
        val bitmap = Bitmap.createBitmap(96, 72, Bitmap.Config.ARGB_8888)
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                val shade = (x * 255 / (bitmap.width - 1)).coerceIn(0, 255)
                bitmap.setPixel(x, y, android.graphics.Color.rgb(shade, (shade / 2), 255 - shade))
            }
        }
        val privateLabel = "TEST_VISUAL_CAT_MILO_8472"
        try {
            val saved = store.saveReference(
                bitmap = bitmap,
                name = privateLabel,
                category = "Animale",
                description = "Gatto tigrato",
                context = "Mostrato volontariamente durante una prova",
                relationships = "Vive con Nerina",
                memoryScopeId = "shared:feminine"
            )

            val listed = store.listReferences("shared:feminine").single()
            assertEquals(saved.id, listed.id)
            assertEquals(privateLabel, listed.name)
            assertEquals("Vive con Nerina", listed.relationships)
            val directory = File(context.filesDir, VisualMemoryStore.DIRECTORY_NAME)
            val metadataFile = File(directory, "${saved.id}.vmeta")
            val imageFile = File(directory, "${saved.id}.vimg")
            assertTrue(metadataFile.isFile)
            assertTrue(imageFile.isFile)
            assertFalse("Metadata label must not appear in plaintext on disk",
                String(metadataFile.readBytes(), Charsets.ISO_8859_1).contains(privateLabel))
            assertFalse("Image file must be encrypted at rest",
                String(imageFile.readBytes(), Charsets.ISO_8859_1).contains(privateLabel))

            val restored = store.loadReferenceBitmap(saved.id)
                ?: throw AssertionError("Encrypted visual reference did not decode.")
            assertEquals(96, restored.width)
            assertEquals(72, restored.height)
            val candidates = store.findSimilarReferences(restored, "shared:feminine")
            assertEquals(saved.id, candidates.firstOrNull()?.reference?.id)
            assertTrue(candidates.first().hammingDistance <= 10)
            restored.recycle()

            // The same full-reset path used by the app must remove visual files and key.
            EncryptedMemoryStore(context).clearAll()
            assertTrue(store.listReferences().isEmpty())
            assertFalse(metadataFile.exists())
            assertFalse(imageFile.exists())

            // A later explicit save can create a fresh Keystore key after the reset.
            val recreated = store.saveReference(
                bitmap, "Second reference", "Oggetto", "Test", "Dopo reset", "", "shared:feminine"
            )
            assertEquals("Second reference", store.listReferences().single().name)
            store.deleteReference(recreated.id)
        } finally {
            bitmap.recycle()
            store.clearAll()
            VisualMemoryStore.resetInstanceForTests()
        }
    }

    private fun isolatedContext(): Context {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(target.cacheDir, "visual-memory-instrumented-test").apply {
            deleteRecursively()
            mkdirs()
        }
        return object : ContextWrapper(target) {
            override fun getFilesDir(): File = directory
            override fun getApplicationContext(): Context = this
            override fun getSharedPreferences(name: String, mode: Int) =
                target.getSharedPreferences("test_visual_memory_${name}", mode)
        }
    }
}
