package com.arvex.gaming.core.data.game

import android.content.pm.ApplicationInfo
import com.arvex.gaming.core.model.GameCategory

/**
 * Maps Android's declared application category to the pure [GameCategory].
 *
 * The Android constants stay in this data-layer file, so the domain never imports the framework.
 * A value added to Android after this build is treated as [GameCategory.UNDEFINED]: unknown is not a
 * game signal.
 */
internal object AndroidCategoryMapping {

    fun toGameCategory(category: Int): GameCategory = when (category) {
        ApplicationInfo.CATEGORY_GAME -> GameCategory.GAME
        ApplicationInfo.CATEGORY_AUDIO -> GameCategory.AUDIO
        ApplicationInfo.CATEGORY_VIDEO -> GameCategory.VIDEO
        ApplicationInfo.CATEGORY_IMAGE -> GameCategory.IMAGE
        ApplicationInfo.CATEGORY_SOCIAL -> GameCategory.SOCIAL
        ApplicationInfo.CATEGORY_NEWS -> GameCategory.NEWS
        ApplicationInfo.CATEGORY_MAPS -> GameCategory.MAPS
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> GameCategory.PRODUCTIVITY
        ApplicationInfo.CATEGORY_ACCESSIBILITY -> GameCategory.ACCESSIBILITY
        ApplicationInfo.CATEGORY_UNDEFINED -> GameCategory.UNDEFINED
        else -> GameCategory.UNDEFINED
    }
}
