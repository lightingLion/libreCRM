package com.qiongge.callassistant.ui.screens

import com.qiongge.callassistant.data.local.entity.ImportDraftRowEntity
import com.qiongge.callassistant.domain.importing.PhoneRecognition

/** Build once per draft revision rather than scanning the full draft for every visible card. */
internal class ImportPreviewIndex(rows: List<ImportDraftRowEntity>) {
    val active = mutableListOf<ImportDraftRowEntity>()
    val skipped = mutableListOf<ImportDraftRowEntity>()
    val phoneCounts = mutableMapOf<String, Int>()
    val byFile = linkedMapOf<String, MutableList<ImportDraftRowEntity>>()
    val byImage = mutableMapOf<Long, MutableList<ImportDraftRowEntity>>()

    init {
        for (row in rows) {
            row.sourceFileName?.let { byFile.getOrPut(it, ::mutableListOf).add(row) }
            row.sourceImageId?.let { byImage.getOrPut(it, ::mutableListOf).add(row) }
            if (row.skipped) {
                skipped.add(row)
                continue
            }
            active.add(row)
            val phone = PhoneRecognition.comparableDigits(row.phone) ?: continue
            phoneCounts[phone] = (phoneCounts[phone] ?: 0) + 1
        }
    }
}
