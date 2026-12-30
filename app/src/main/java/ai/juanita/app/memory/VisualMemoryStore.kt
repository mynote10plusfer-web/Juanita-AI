package ai.juanita.app.memory

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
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
    val createdAtMillis: Long,
    val visualHash: Long = 0L
)

data class VisualMemoryMatch(
    val reference: VisualMemoryReference,
    val hammingDistance: Int
)

/**
 * Local-only visual reference store. Image bytes and contextual metadata use separate
 * AES-256-GCM authenticated files under a non-exportable Android Keystore key. No image
 * bytes are placed in transcripts or text memory.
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
        val count = folder.listFiles()?.count { it.isFile && it.extension == "vmeta" } ?: 0
        require(count < MAX_REFERENCES) { "Visual memory is full. Delete an old reference first." }

        val item = VisualMemoryReference(
            id = UUID.randomUUID().toString(),
            name = safeName,
            category = category.trim().ifBlank { "Altro" }.take(80),
            description = description.trim().take(1200),
            context = context.trim().take(1800),
            relationships = relationships.trim().take(1200),
            memoryScopeId = memoryScopeId.trim().ifBlank { "shared" }.take(160),
            createdAtMillis = System.currentTimeMillis(),
            visualHash = VisualFingerprint.differenceHash(bitmap)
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
            put("visualHash", item.visualHash.toString())
        }
        val metadataFile = File(folder, "${item.id}.vmeta")
        val imageFile = File(folder, "${item.id}.vimg")
        // Publish metadata last: readers only enumerate .vmeta files, so they never
        // observe a reference whose image has not finished its encrypted write.
        writeEncrypted(imageFile, jpeg)
        try {
            writeEncrypted(metadataFile, root.toString().toByteArray(Charsets.UTF_8))
        } catch (failure: Exception) {
            imageFile.delete()
            throw failure
        }
        return item
    }

    @Synchronized
    fun listReferences(memoryScopeId: String? = null): List<VisualMemoryReference> =
        directory().listFiles().orEmpty()
            .filter { it.isFile && it.extension == "vmeta" }
            .map(::readRecord)
            .filter { memoryScopeId == null || it.memoryScopeId == memoryScopeId || it.memoryScopeId == "shared" }
            .sortedByDescending { it.createdAtMillis }

    @Synchronized
    fun searchReferences(query: String, memoryScopeId: String? = null, limit: Int = 8): List<VisualMemoryReference> {
        return VisualMemorySearchPolicy.search(query, listReferences(memoryScopeId), limit)
    }

    @Synchronized
    fun findSimilarReferences(
        bitmap: Bitmap,
        memoryScopeId: String? = null,
        maxHammingDistance: Int = 10,
        limit: Int = 3
    ): List<VisualMemoryMatch> {
        require(!bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0) { "Invalid comparison image." }
        val queryHash = VisualFingerprint.differenceHash(bitmap)
        // A zero difference-hash carries almost no useful horizontal structure (e.g. a flat image).
        if (queryHash == 0L) return emptyList()
        val threshold = maxHammingDistance.coerceIn(0, 64)
        val matches = mutableListOf<VisualMemoryMatch>()
        for (reference in listReferences(memoryScopeId)) {
            val fingerprint = if (reference.visualHash != 0L) {
                reference.visualHash
            } else {
                val storedBitmap = runCatching { loadReferenceBitmap(reference.id) }.getOrNull() ?: continue
                try {
                    VisualFingerprint.differenceHash(storedBitmap)
                } finally {
                    storedBitmap.recycle()
                }
            }
            if (fingerprint == 0L) continue
            val distance = VisualFingerprint.distance(queryHash, fingerprint)
            if (distance <= threshold) {
                matches.add(VisualMemoryMatch(reference.copy(visualHash = fingerprint), distance))
            }
        }
        return matches.sortedBy { it.hammingDistance }.take(limit.coerceIn(1, 10))
    }

    @Synchronized
    fun loadReferenceBitmap(id: String): Bitmap? {
        val file = imageFile(id)
        if (!file.isFile) return null
        val bytes = readEncryptedBytes(file)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > PREVIEW_MAX_EDGE || bounds.outHeight / sampleSize > PREVIEW_MAX_EDGE) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            ?: throw IllegalStateException("Visual reference image is unreadable.")
    }

    @Synchronized
    fun deleteReference(id: String) {
        val metadata = metadataFile(id)
        val image = imageFile(id)
        if (metadata.exists()) check(metadata.delete()) { "Unable to delete visual reference metadata." }
        if (image.exists()) check(image.delete()) { "Unable to delete visual reference image." }
    }

    @Synchronized
    fun clearAll() {
        directory().listFiles().orEmpty().forEach { file ->
            check(file.deleteRecursively()) { "Unable to clear visual reference data." }
        }
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (keyStore.containsAlias(KEY_ALIAS)) keyStore.deleteEntry(KEY_ALIAS)
    }

    private fun readRecord(file: File): VisualMemoryReference {
        val root = readEncrypted(file)
        require(root.optInt("version", -1) == RECORD_VERSION) { "Unsupported visual reference format." }
        val id = root.getString("id")
        require(file.name == "$id.vmeta" && id.matches(Regex("[A-Za-z0-9-]{1,80}"))) {
            "Visual reference file identity is invalid."
        }
        require(imageFile(id).isFile) { "Visual reference image is missing." }
        return VisualMemoryReference(
            id = id,
            name = root.getString("name"),
            category = root.optString("category", "Altro"),
            description = root.optString("description"),
            context = root.optString("context"),
            relationships = root.optString("relationships"),
            memoryScopeId = root.optString("memoryScopeId", "shared"),
            createdAtMillis = root.optLong("createdAt"),
            visualHash = root.optString("visualHash", "0").toLongOrNull() ?: 0L
        )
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

    private fun readEncrypted(file: File): JSONObject =
        JSONObject(String(readEncryptedBytes(file), Charsets.UTF_8))

    private fun readEncryptedBytes(file: File): ByteArray {
        val packed = file.readBytes()
        require(packed.size > GCM_IV_LENGTH) { "Encrypted visual reference is truncated." }
        val iv = packed.copyOfRange(0, GCM_IV_LENGTH)
        val ciphertext = packed.copyOfRange(GCM_IV_LENGTH, packed.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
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

    private fun validateId(id: String) {
        require(id.matches(Regex("[A-Za-z0-9-]{1,80}"))) { "Invalid visual reference ID." }
    }

    private fun metadataFile(id: String): File {
        validateId(id)
        return File(directory(), "$id.vmeta")
    }

    private fun imageFile(id: String): File {
        validateId(id)
        return File(directory(), "$id.vimg")
    }

    private fun directory(): File = File(appContext.filesDir, DIRECTORY_NAME).apply {
        if (!exists()) check(mkdirs()) { "Unable to create private visual memory directory." }
    }

    companion object {
        @Volatile private var instance: VisualMemoryStore? = null

        fun getInstance(context: Context): VisualMemoryStore =
            instance ?: synchronized(this) {
                instance ?: VisualMemoryStore(context.applicationContext).also { instance = it }
            }

        internal fun resetInstanceForTests() {
            synchronized(this) { instance = null }
        }

        internal const val DIRECTORY_NAME = "visual_memory"
        private const val KEY_ALIAS = "juanita_visual_memory_aes_gcm_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128
        private const val RECORD_VERSION = 1
        private const val MAX_REFERENCES = 20
        private const val MAX_IMAGE_EDGE = 1024
        private const val PREVIEW_MAX_EDGE = 384
        private const val MAX_IMAGE_BYTES = 768 * 1024
    }
}

/** Small local visual descriptor. It only proposes candidates; it is not an identity classifier. */
internal object VisualFingerprint {
    fun differenceHash(bitmap: Bitmap): Long {
        require(!bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0)
        val scaled = Bitmap.createScaledBitmap(bitmap, 9, 8, true)
        try {
            var hash = 0L
            var bit = 0
            for (y in 0 until 8) {
                for (x in 0 until 8) {
                    val left = luminance(scaled.getPixel(x, y))
                    val right = luminance(scaled.getPixel(x + 1, y))
                    if (left > right) hash = hash or (1L shl bit)
                    bit++
                }
            }
            return hash
        } finally {
            if (scaled !== bitmap) scaled.recycle()
        }
    }

    fun distance(first: Long, second: Long): Int = java.lang.Long.bitCount(first xor second)

    private fun luminance(color: Int): Int {
        val red = (color shr 16) and 0xFF
        val green = (color shr 8) and 0xFF
        val blue = color and 0xFF
        return (red * 299 + green * 587 + blue * 114) / 1000
    }
}

/** Pure lexical ranking for user-approved visual references. */
internal object VisualMemorySearchPolicy {
    fun search(query: String, references: List<VisualMemoryReference>, limit: Int = 8): List<VisualMemoryReference> {
        val normalizedQuery = normalize(query)
        val terms: Set<String> = normalizedQuery.split(Regex("\\s+"))
            .filter { term: String -> term.length >= 2 && term !in STOP_WORDS }
            .flatMap { term: String -> expand(term) }
            .toSet()
        if (terms.isEmpty()) return emptyList()
        val ranked = mutableListOf<Pair<VisualMemoryReference, Int>>()
        for (item in references) {
            val searchable = normalize(
                listOf(item.name, item.category, item.description, item.context, item.relationships).joinToString(" ")
            )
            val expandedSearchable: Set<String> = searchable.split(Regex("\\s+"))
                .flatMap { word: String -> expand(word) }
                .toSet()
            var score = 0
            for (term in terms) {
                if (term in expandedSearchable) score += 2
            }
            if (searchable.contains(normalizedQuery)) score += 4
            if (score > 0) ranked.add(item to score)
        }
        return ranked
            .sortedWith(compareByDescending<Pair<VisualMemoryReference, Int>> { it.second }.thenByDescending { it.first.createdAtMillis })
            .take(limit.coerceIn(1, 20))
            .map { pair -> pair.first }
    }

    private fun expand(term: String): Set<String> = when (term) {
        "gatti", "cat", "cats", "gato", "gatos" -> setOf(term, "gatto", "gatti", "cat", "cats", "gato", "gatos")
        "gatto" -> setOf(term, "gatti", "cat", "cats", "gato", "gatos")
        "cani", "dog", "dogs", "perro", "perros" -> setOf(term, "cane", "cani", "dog", "dogs", "perro", "perros")
        "cane" -> setOf(term, "cani", "dog", "dogs", "perro", "perros")
        "animali", "animals", "animales", "animal", "animale", "pet", "mascota" ->
            setOf(term, "animali", "animals", "animales", "animal", "animale", "pet", "mascota")
        "oggetti", "objects", "objetos" -> setOf(term, "oggetto", "object", "objeto")
        "moto", "motocicletta", "scooter", "motorcycle", "bike" -> setOf(term, "veicolo", "vehicle")
        "auto", "automobile", "car", "coche", "macchina" -> setOf(term, "veicolo", "vehicle")
        "luoghi", "places", "sitios" -> setOf(term, "luogo", "place")
        "luogo" -> setOf(term, "luoghi", "place", "places", "sitio")
        "persone", "people", "persons", "personas" -> setOf(term, "persona", "person")
        "persona" -> setOf(term, "persone", "person", "people")
        else -> setOf(term)
    }

    private val STOP_WORDS = setOf(
        "come", "si", "sono", "miei", "mie", "mio", "mia", "il", "lo", "la", "i", "gli", "le",
        "di", "da", "che", "cosa", "quale", "quali", "ricordi", "ricordare", "mostrato", "mostrata",
        "the", "what", "are", "my", "is", "do", "you", "remember", "showed", "me",
        "como", "se", "llaman", "mis", "mi", "que", "recuerdas", "mostre"
    )

    private fun normalize(value: String): String = value.lowercase(Locale.ROOT)
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()
}
