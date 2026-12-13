package com.qiongge.callassistant.ocr.engine

import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/** Presence of the complete, atomically published directory is the OCR preference. */
internal class OcrModelPack(filesDir: File) {
    private val installed = File(filesDir, "ocr")
    private val staging = File(filesDir, "ocr-staging")

    fun isInstalled(): Boolean = files.all { (path, spec) ->
        File(installed, path).length() == spec.bytes
    }

    fun cleanInterruptedOperation() {
        if (staging.exists()) check(staging.deleteRecursively())
        if (installed.exists() && !isInstalled()) remove()
    }

    fun install(input: InputStream) {
        cleanInterruptedOperation()
        check(!installed.exists() && staging.mkdir())
        try {
            val remaining = files.toMutableMap()
            val allowedDirs = mutableSetOf("models/", "models/det/", "models/rec/", "models/table/")
            ZipInputStream(input.buffered()).use { zip ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.isDirectory) {
                        require(allowedDirs.remove(entry.name) && zip.read() == -1)
                        continue
                    }
                    // Only fixed, versioned paths may reach disk. Bound actual output, not ZIP metadata.
                    val spec = requireNotNull(remaining.remove(entry.name))
                    val target = File(staging, entry.name)
                    target.parentFile!!.mkdirs()
                    val digest = MessageDigest.getInstance("SHA-256")
                    var bytes = 0L
                    target.outputStream().use { out ->
                        while (true) {
                            val count = zip.read(buffer)
                            if (count < 0) break
                            bytes += count
                            require(bytes <= spec.bytes)
                            digest.update(buffer, 0, count)
                            out.write(buffer, 0, count)
                        }
                    }
                    require(bytes == spec.bytes && digest.digest().joinToString("") { "%02x".format(it) } == spec.sha256)
                }
            }
            require(remaining.isEmpty())
            check(staging.renameTo(installed))
        } finally {
            staging.deleteRecursively()
        }
    }

    fun remove() {
        if (staging.exists()) check(staging.deleteRecursively())
        if (installed.exists()) {
            check(installed.renameTo(staging))
            check(staging.deleteRecursively())
        }
    }

    private data class Spec(val bytes: Long, val sha256: String)

    private companion object {
        val files = mapOf(
            "models/det/inference.onnx" to Spec(9880512, "d73e0058b7a8086bbd57f3d10b8bcd4ff95363f67e06e2762b5e814fe9c9410e"),
            "models/rec/inference.onnx" to Spec(21159378, "5435fd747c9e0efe15a96d0b378d5bd157e9492ed8fd80edf08f30d02fa24634"),
            "models/rec/inference.yml" to Spec(150579, "ab078671bb49f06228eadccd34f1bb501e157f7a047095ffb943ba81512c77d1"),
            "models/table/inference.onnx" to Spec(7782138, "7790c0c13ce064782c9d22ebeb16b4da8216f83d3ba576da962c106ef58386da"),
            "LICENSE-PaddleOCR-Apache-2.0.txt" to Spec(11376, "3840c5c0c61c294264d2dd77b8777be6ddd90121ef4e0e64abcd22edea581d6e"),
        )
    }
}
