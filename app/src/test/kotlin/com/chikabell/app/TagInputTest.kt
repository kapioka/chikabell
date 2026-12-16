package com.chikabell.app

import com.chikabell.app.domain.model.TagRules
import org.junit.Assert.assertEquals
import org.junit.Test

class TagInputTest {
    @Test
    fun recognizesBothCommasAndOptionalHashes() {
        assertEquals(listOf("会社", "買い物", "旅行", "読書"),
            TagRules.mergeInput(emptyList(), "会社, #買い物，，＃旅行, 読書, "))
    }

    @Test
    fun keepsExistingCommaNamesAndDeduplicatesNewInput() {
        assertEquals(listOf("旧,タグ", "Cafe", "公園"),
            TagRules.mergeInput(listOf("旧,タグ", "Cafe"), " cafe,,公園，#公園 "))
    }

    @Test
    fun retainsOverflowSoTheFormCanRejectItWithoutDroppingTags() {
        assertEquals(6, TagRules.mergeInput(emptyList(), "一,二,三,四,五,六").size)
    }
}
