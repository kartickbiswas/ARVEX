package com.arvex.gaming.core.data.game

import android.content.pm.ApplicationInfo
import com.arvex.gaming.core.model.GameCategory
import org.junit.Assert.assertEquals
import org.junit.Test

/** Every Android category constant maps to its domain value; unknown values are undefined. */
class AndroidCategoryMappingTest {

    @Test
    fun `every known android category maps to the matching domain category`() {
        val expected = mapOf(
            ApplicationInfo.CATEGORY_GAME to GameCategory.GAME,
            ApplicationInfo.CATEGORY_AUDIO to GameCategory.AUDIO,
            ApplicationInfo.CATEGORY_VIDEO to GameCategory.VIDEO,
            ApplicationInfo.CATEGORY_IMAGE to GameCategory.IMAGE,
            ApplicationInfo.CATEGORY_SOCIAL to GameCategory.SOCIAL,
            ApplicationInfo.CATEGORY_NEWS to GameCategory.NEWS,
            ApplicationInfo.CATEGORY_MAPS to GameCategory.MAPS,
            ApplicationInfo.CATEGORY_PRODUCTIVITY to GameCategory.PRODUCTIVITY,
            ApplicationInfo.CATEGORY_ACCESSIBILITY to GameCategory.ACCESSIBILITY,
            ApplicationInfo.CATEGORY_UNDEFINED to GameCategory.UNDEFINED,
        )

        expected.forEach { (androidCategory, domainCategory) ->
            assertEquals(
                "category $androidCategory must map to $domainCategory",
                domainCategory,
                AndroidCategoryMapping.toGameCategory(androidCategory),
            )
        }
    }

    @Test
    fun `an unknown or future category maps to undefined`() {
        listOf(Int.MIN_VALUE, -2, 9, 99, Int.MAX_VALUE).forEach { value ->
            assertEquals(
                "category $value must be undefined",
                GameCategory.UNDEFINED,
                AndroidCategoryMapping.toGameCategory(value),
            )
        }
    }
}
