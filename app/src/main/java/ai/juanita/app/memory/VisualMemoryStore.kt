package ai.juanita.app.memory

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.KeyStore
import java.util.Locale
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Explicitly approved visual references; raw Live camera frames are never saved here automatically. */
data class VisualMemoryReference(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val context: String,
    val relationships: String,
    val memoryScopeId: String,
    val createdAtMillis: Long
)

/**
 * Local-only visual reference store. Each image and its contextual metadata are stored
 * together in an AES-256-GCM authenticated record, encrypted with a non-exportable
 * Android Keystore key. No image bytes are placed in transcripts or text memory.
 */
class VisualMemoryStore(context: Context) {
    private val appContext = context.applicationContext

    @Synchronized
    fun saveReference(
        bitmap: Bitmap,
        name: String,
        category: String,
        description: String,
        context: String,
        relationships: String,
        memoryScopeId: String = "shared"
    ): VisualMemoryReference {
        val safeName = name.trim().take(100)
        require(safeName.isNotBlank()) { "A name or identifying label is required." }
        require(!bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0) { "Invalid image." }
        val folder = directory()
        val count = folder.listFiles()?.count { it.isFile && it.extension == "vref" } ?: 0
        require(count < MAX_REFERENCES) { "Visual memory is full. Delete an old reference first." }

        val item = VisualMemoryReference(
            id = UUID.randomUUID().toString(),
            name = safeName,
            category = category.trim().ifBlank { "Altro" }.take(80),
            description = description.trim().take(1200),
            context = context.trim().take(1800),
            relationships = relationships.trim().take(1200),
            memoryScopeId = memoryScopeId.trim().ifBlank { "shared" }.take(160),
            createdAtMillis = System.currentTimeMillis()
        )
        val jpeg = encodeBoundedJpeg(bitmap)
        val root = JSONObject().apply {
            put("version", RECORD_VERSION)
            put("id", item.id)
            put("name", item.name)
            put("category", item.category)
            put("description", item.description)
            put("context", item.context)
            put("relationships", item.relationships)
            put("memoryScopeId", item.memoryScopeId)
            put("createdAt", item.createdAtMillis)
            put("imageJpeg", Base64.encodeToString(jpeg, Base64.NO_WRAP))
        }
        writeEncrypted(File(folder, "${item.id}.vref"), root.toString().toByteArray(Charsets.UTF_8))
        return item
    }

    @Synchronized
    fun listReferences(memoryScopeId: String? = null): List<VisualMemoryReference> =
        directory().listFiles().orEmpty()
            .filter { it.isFile && it.extension == "vref" }
            .map { readRecord(it).first }
            .filter { memoryScopeId == null || it.memoryScopeId == memoryScopeId || it.memoryScopeId == "shared" }
            .sortedByDescending { it.createdAtMillis }

    @Synchronized
    fun searchReferences(query: String, memoryScopeId: String? = null, limit: Int = 8): List<VisualMemoryReference> {
        return VisualMemorySearchPolicy.search(query, listReferences(memoryScopeId), limit)
    }

    @Synchronized
    fun loadReferenceBitmap(id: String): Bitmap? {
        val file = referenceFile(id)
        if (!file.isFile) return null
        val root = readEncrypted(file)
        require(root.optString("id") == id) { "Visual reference ID mismatch." }
        val encoded = root.optString("imageJpeg")
        require(encoded.isNotBlank()) { "Visual reference image is missing." }
        val bytes = Base64.decode(encoded, Base64.NO_WRAP)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw IllegalStateException("Visual reference image is unreadable.")
    }

    @Synchronized
    fun deleteReference(id: String) {
        val file = referenceFile(id)
        if (file.exists()) check(file.delete()) { "Unable to delete visual reference." }
    }

    @Synchronized
    fun clearAll() {
        directory().listFiles().orEmpty().forEach { file ->
            check(file.deleteRecursively()) { "Unable to clear visual reference data." }
        }
    }

    private fun readRecord(file: File): Pair<VisualMemoryReference, ByteArray> {
        val root = readEncrypted(file)
        require(root.optInt("version", -1) == RECORD_VERSION) { "Unsupported visual reference format." }
        val id = root.getString("id")
        require(file.name == "$id.vref" && id.matches(Regex("[A-Za-z0-9-]{1,80}"))) {
            "Visual reference file identity is invalid."
        }
        val item = VisualMemoryReference(
            id = id,
            name = root.getString("name"),
            category = root.optString("category", "Altro"),
            description = root.optString("description"),
            context = root.optString("context"),
            relationships = root.optString("relationships"),
            memoryScopeId = root.optString("memoryScopeId", "shared"),
            createdAtMillis = root.optLong("createdAt")
        )
        return item to Base64.decode(root.getString("imageJpeg"), Base64.NO_WRAP)
    }

    private fun encodeBoundedJpeg(source: Bitmap): ByteArray {
        val scale = minOf(1f, MAX_IMAGE_EDGE.toFloat() / maxOf(source.width, source.height))
        val width = (source.width * scale).toInt().coerceAtLeast(1)
        val height = (source.height * scale).toInt().coerceAtLeast(1)
        val resized = if (width != source.width || height != source.height) {
            Bitmap.createScaledBitmap(source, width, height, true)
        } else source
        try {
            var quality = 82
            var bytes: ByteArray
            do {
                val output = ByteArrayOutputStream()
                check(resized.compress(Bitmap.CompressFormat.JPEG, quality, output)) { "Unable to encode visual reference." }
                bytes = output.toByteArray()
                quality -= 8
            } while (bytes.size > MAX_IMAGE_BYTES && quality >= 50)
            require(bytes.size <= MAX_IMAGE_BYTES) { "Image is too large to save safely." }
            return bytes
        } finally {
            if (resized !== source) resized.recycle()
        }
    }

    private fun writeEncrypted(file: File, plain: ByteArray) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val packed = cipher.iv + cipher.doFinal(plain)
        val temporary = File(file.parentFile, file.name + ".tmp")
        FileOutputStream(temporary).use { output ->
            output.write(packed)
            output.fd.sync()
        }
        try {
            Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (_: Exception) {
            Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    private fun readEncrypted(file: File): JSONObject {
        val packed = file.readBytes()
        require(packed.size > GCM_IV_LENGTH) { "Encrypted visual reference is truncated." }
        val iv = packed.copyOfRange(0, GCM_IV_LENGTH)
        val ciphertext = packed.copyOfRange(GCM_IV_LENGTH, packed.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return JSONObject(String(cipher.doFinal(ciphertext), Charsets.UTF_8))
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun referenceFile(id: String): File {
        require(id.matches(Regex("[A-Za-z0-9-]{1,80}"))) { "Invalid visual reference ID." }
        return File(directory(), "$id.vref")
    }

    private fun directory(): File = File(appContext.filesDir, DIRECTORY_NAME).apply {
        if (!exists()) check(mkdirs()) { "Unable to create private visual memory directory." }
    }

    companion object {
        internal const val DIRECTORY_NAME = "visual_memory"
        private const val KEY_ALIAS = "juanita_visual_memory_aes_gcm_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128
        private const val RECORD_VERSION = 1
        private const val MAX_REFERENCES = 20
        private const val MAX_IMAGE_EDGE = 1024
        private const val MAX_IMAGE_BYTES = 768 * 1024
    }
}

/** Pure lexical ranking for user-approved visual references; intentionally no image-identity claims. */
internal object VisualMemorySearchPolicy {
    fun search(query: String, references: List<VisualMemoryReference>, limit: Int = 8): List<VisualMemoryReference> {
        val normalizedQuery = normalize(query)
        val terms = normalizedQuery.split(Regex("\\s+")).filter { it.length >= 2 }.toSet()
        if (terms.isEmpty()) return emptyList()
        return references.map { item ->
            val searchable = normalize(listOf(item.name, item.category, item.description, item.context, item.relationships).joinToString(" "))
            val score = terms.sumOf { term -> if (searchable.contains(term)) 2 else 0 } +
                if (searchable.contains(normalizedQuery)) 4 else 0
            item to score
        }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<VisualMemoryReference, Int>> { it.second }.thenByDescending { it.first.createdAtMillis })
            .take(limit.coerceIn(1, 20))
            .map { it.first }
    }

    private fun normalize(value: String): String = value.lowercase(Locale.ROOT)
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()
}
