package com.y271727uy.ranch_festival.season;

import com.y271727uy.ranch_festival.RanchFestivalMod;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import sereneseasons.api.season.ISeasonState;
import sereneseasons.api.season.Season;
import sereneseasons.api.season.SeasonHelper;

/**
 * 按需加载的 Serene Seasons 集成工具类。
 * 仅在首次实际查询时检测模组是否已加载，并通过延迟加载的内部桥接类直接调用 API，避免反射开销。
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public final class SeasonApiHelper {
    private static final String SERENE_SEASONS_MOD_ID = "sereneseasons";
    private static volatile Boolean sereneSeasonsLoaded;

    private SeasonApiHelper() {
    }

    /**
     * 检查 Serene Seasons 是否已加载（首次查询后缓存结果）。
     */
    public static boolean hasSereneSeasons() {
        Boolean cached = sereneSeasonsLoaded;
        if (cached != null) {
            return cached;
        }

        boolean loaded = ModList.get().isLoaded(SERENE_SEASONS_MOD_ID);
        sereneSeasonsLoaded = loaded;
        RanchFestivalMod.LOGGER.debug("Serene Seasons integration status: {}", loaded ? "loaded" : "not loaded");
        return loaded;
    }

    @Nullable
    public static ISeasonState getSeasonState(@Nullable Level level) {
        if (level == null || !hasSereneSeasons()) {
            return null;
        }
        return SereneSeasonsBridge.getSeasonState(level);
    }

    @Nullable
    public static SeasonSnapshot getSeasonSnapshot(@Nullable Level level) {
        if (level == null || !hasSereneSeasons()) {
            return null;
        }
        return SereneSeasonsBridge.getSnapshot(level);
    }

    public static int getDayOfSeason(@Nullable Level level) {
        if (level == null || !hasSereneSeasons()) {
            return -1;
        }
        return SereneSeasonsBridge.getDayOfSeason(level);
    }

    public static int getTicksUntilDayEnds(@Nullable Level level) {
        if (level == null || !hasSereneSeasons()) {
            return -1;
        }
        return SereneSeasonsBridge.getTicksUntilDayEnds(level);
    }

    public static Level resolveSeasonLevel(Level level) {
        if (level instanceof ServerLevel serverLevel) {
            ServerLevel overworld = serverLevel.getServer().getLevel(Level.OVERWORLD);
            if (overworld != null) {
                return overworld;
            }
        }
        return level;
    }

    public record SeasonSnapshot(
            Season season,
            Season.SubSeason subSeason,
            int dayOfSeason,
            int ticksUntilDayEnds
    ) {
    }

    /**
     * 仅在 Serene Seasons 已加载且发生实际查询时才会由 JVM 按需加载的直接调用桥接类。
     */
    private static final class SereneSeasonsBridge {
        private SereneSeasonsBridge() {
        }

        private static ISeasonState getSeasonState(Level level) {
            return SeasonHelper.getSeasonState(resolveSeasonLevel(level));
        }

        private static SeasonSnapshot getSnapshot(Level level) {
            ISeasonState state = getSeasonState(level);
            return new SeasonSnapshot(
                    state.getSeason(),
                    state.getSubSeason(),
                    computeDayOfSeason(state),
                    computeTicksUntilDayEnds(state)
            );
        }

        private static int getDayOfSeason(Level level) {
            return computeDayOfSeason(getSeasonState(level));
        }

        private static int getTicksUntilDayEnds(Level level) {
            return computeTicksUntilDayEnds(getSeasonState(level));
        }

        private static int computeDayOfSeason(ISeasonState seasonInfo) {
            int dayDuration = seasonInfo.getDayDuration();
            int subSeasonDuration = seasonInfo.getSubSeasonDuration();
            if (dayDuration <= 0 || subSeasonDuration <= 0) {
                return -1;
            }

            int daysPerSubSeason = subSeasonDuration / dayDuration;
            if (daysPerSubSeason <= 0) {
                return -1;
            }

            int dayInSubSeason = (seasonInfo.getSeasonCycleTicks() / dayDuration) % daysPerSubSeason + 1;
            int subSeasonIndex = switch (seasonInfo.getSubSeason()) {
                case EARLY_SPRING, EARLY_SUMMER, EARLY_AUTUMN, EARLY_WINTER -> 0;
                case MID_SPRING, MID_SUMMER, MID_AUTUMN, MID_WINTER -> 1;
                case LATE_SPRING, LATE_SUMMER, LATE_AUTUMN, LATE_WINTER -> 2;
            };

            return subSeasonIndex * daysPerSubSeason + dayInSubSeason;
        }

        private static int computeTicksUntilDayEnds(ISeasonState seasonInfo) {
            int dayDuration = seasonInfo.getDayDuration();
            int seasonCycleTicks = seasonInfo.getSeasonCycleTicks();
            if (dayDuration <= 0 || seasonCycleTicks < 0) {
                return -1;
            }

            int ticksIntoCurrentDay = seasonCycleTicks % dayDuration;
            int ticksRemaining = dayDuration - ticksIntoCurrentDay;
            return ticksRemaining > 0 ? ticksRemaining : dayDuration;
        }
    }
}
