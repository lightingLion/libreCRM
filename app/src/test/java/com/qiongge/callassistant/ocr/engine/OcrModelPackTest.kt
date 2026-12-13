package com.qiongge.callassistant.ocr.engine

import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OcrModelPackTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun realArchiveInstallsSurvivesRestartAndRemovesOnlyModels() {
        val root = folder.root
        val draft = File(root, "ocr-import-draft").apply { mkdir() }
        val source = File(draft, "source.jpg").apply { writeText("keep") }
        val archive = File(requireNotNull(System.getProperty("librecrm.ocrPack")))
        val pack = OcrModelPack(root)
        assertFalse(pack.isInstalled())
        archive.inputStream().use(pack::install)
        val restored = OcrModelPack(root)
        restored.cleanInterruptedOperation()
        assertTrue(restored.isInstalled())
        assertTrue(File(root, "ocr/models/rec/inference.yml").readText().contains("PostProcess:"))
        restored.remove()
        restored.remove()
        assertFalse(pack.isInstalled())
        assertFalse(File(root, "ocr").exists())
        assertEquals("keep", source.readText())
        assertTrue(archive.exists())
    }

    @Test fun rejectsUnknownOversizedAndModifiedEntriesWithoutPublishing() {
        val root = folder.root
        val pack = OcrModelPack(root)
        val path = "models/rec/inference.yml"
        for ((name, size) in listOf("../outside" to 1, "unexpected" to 0, path to 150580, path to 150579)) {
            val data = ByteArrayOutputStream()
            ZipOutputStream(data).use {
                it.putNextEntry(ZipEntry(name))
                it.write(ByteArray(size))
            }
            assertThrows(IllegalArgumentException::class.java) { pack.install(data.toByteArray().inputStream()) }
            assertTrue(root.listFiles()!!.isEmpty())
        }
    }

    @Test fun interruptedInstallAndPartialDirectoryAreCleaned() {
        val root = folder.root
        File(root, "ocr-staging").mkdir()
        File(root, "ocr/models").mkdirs()
        val pack = OcrModelPack(root)
        pack.cleanInterruptedOperation()
        assertFalse(pack.isInstalled())
        assertTrue(root.listFiles()!!.isEmpty())
    }
}
