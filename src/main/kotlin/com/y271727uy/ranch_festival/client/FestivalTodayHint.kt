package com.y271727uy.ranch_festival.client

import com.y271727uy.ranch_festival.dimension.DimensionRegistry
import com.y271727uy.ranch_festival.season.SeasonApiHelper
import net.minecraft.network.chat.Component
import net.minecraft.world.level.Level

/**
 * 已解析的“今日节日”提示。
 */
data class FestivalTodayHintState(
    val key: String,
    val message: Component
)

object FestivalTodayHint {
    private const val KEY_TODAY_IS_FESTIVAL = "ranch_festival.message.today_is_festival"

    @JvmStatic
    fun resolveTodayFestivalHint(level: Level?): FestivalTodayHintState? {
        return resolveTodayFestivalHint(SeasonApiHelper.getSeasonSnapshot(level))
    }

    @JvmStatic
    fun resolveTodayFestivalHint(snapshot: SeasonApiHelper.SeasonSnapshot?): FestivalTodayHintState? {
        if (snapshot == null || snapshot.dayOfSeason() <= 0) {
            return null
        }

        val season = snapshot.season()
        val subSeason = snapshot.subSeason()
        val dayOfSeason = snapshot.dayOfSeason()

        val festival = DimensionRegistry.all().firstOrNull { definition ->
            val festivalNameKey = definition.festivalNameKey
            !festivalNameKey.isNullOrBlank() &&
                definition.matchesSeason(season) &&
                definition.matchesSubSeason(subSeason) &&
                definition.matchesDay(dayOfSeason)
        } ?: return null

        val festivalNameKey = festival.festivalNameKey ?: return null
        val stableKey = buildString(48) {
            append(festivalNameKey)
            append('|')
            append(season)
            append('|')
            append(subSeason)
            append('|')
            append(dayOfSeason)
        }

        return FestivalTodayHintState(
            key = stableKey,
            message = Component.translatable(KEY_TODAY_IS_FESTIVAL, Component.translatable(festivalNameKey))
        )
    }

    @JvmStatic
    fun getTodayFestivalMessage(level: Level?): Component? = resolveTodayFestivalHint(level)?.message
}
