package com.y271727uy.ranch_festival.season;

import com.y271727uy.ranch_festival.Config;
import com.y271727uy.ranch_festival.RanchFestivalMod;
import com.y271727uy.ranch_festival.dimension.DimensionAccessController;
import com.y271727uy.ranch_festival.dimension.DimensionDefinition;
import com.y271727uy.ranch_festival.dimension.DimensionRegistry;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import sereneseasons.api.season.ISeasonState;
import sereneseasons.api.season.Season;

/**
 * 季节访问检查器，用于控制玩家在特定季节和日期进入维度。
 */
@Mod.EventBusSubscriber(modid = RanchFestivalMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class SeasonAccessChecker {

    @SuppressWarnings("unused")
    public static boolean isTestDimensionAccessAllowed(Level level) {
        return isDimensionAccessAllowed(level, DimensionRegistry.findByDimension(level.dimension()));
    }

    public static boolean isDimensionAccessAllowed(Level level, @Nullable DimensionDefinition definition) {
        if (!Config.enableTheDimensionSeasonLock) {
            return true;
        }

        if (definition == null) {
            return false;
        }

        SeasonApiHelper.SeasonSnapshot snapshot = SeasonApiHelper.getSeasonSnapshot(level);
        return isDimensionAccessAllowed(snapshot, definition);
    }

    public static boolean isDimensionAccessAllowed(@Nullable SeasonApiHelper.SeasonSnapshot snapshot, @Nullable DimensionDefinition definition) {
        if (!Config.enableTheDimensionSeasonLock) {
            return true;
        }

        if (definition == null || snapshot == null) {
            return false;
        }

        boolean isCorrectSeason = definition.matchesSeason(snapshot.season());
        boolean isCorrectSubSeason = definition.matchesSubSeason(snapshot.subSeason());
        boolean isCorrectDay = definition.matchesDay(snapshot.dayOfSeason());

        if (RanchFestivalMod.LOGGER.isDebugEnabled()) {
            RanchFestivalMod.LOGGER.debug("Season check - Current: {}, Match: {}", snapshot.season(), isCorrectSeason);
            RanchFestivalMod.LOGGER.debug("Sub-season check - Current: {}, Match: {}", snapshot.subSeason(), isCorrectSubSeason);
            RanchFestivalMod.LOGGER.debug("Day check - Current: {}, Required: {}, Match: {}", snapshot.dayOfSeason(), definition.getDay(), isCorrectDay);
        }

        return isCorrectSeason && isCorrectSubSeason && isCorrectDay;
    }

    @Nullable
    public static ISeasonState getSeasonState(Level level) {
        return SeasonApiHelper.getSeasonState(level);
    }

    @Nullable
    public static SeasonApiHelper.SeasonSnapshot getSeasonSnapshot(Level level) {
        return SeasonApiHelper.getSeasonSnapshot(level);
    }

    public static int getDayOfSeason(Level level) {
        return SeasonApiHelper.getDayOfSeason(level);
    }

    public static int getTicksUntilDayEnds(Level level) {
        return SeasonApiHelper.getTicksUntilDayEnds(level);
    }

    /**
     * 检查玩家是否可以进入特定维度。
     */
    @SubscribeEvent
    public static void onPlayerTravelToDimension(EntityTravelToDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        ResourceKey<Level> targetDimension = event.getDimension();
        DimensionDefinition definition = DimensionRegistry.findByDimension(targetDimension);
        if (definition != null && !DimensionAccessController.canEnterDimension(player, targetDimension, definition)) {
            player.displayClientMessage(
                    Component.translatable("ranch_festival.message.dimension_season_locked", definition.getDimensionDisplayName()),
                    true
            );
            event.setCanceled(true);
        }
    }

    /**
     * 获取当前季节信息的本地化文本描述。
     */
    @SuppressWarnings("unused")
    public static String getCurrentSeasonInfo(@Nullable Level level) {
        SeasonApiHelper.SeasonSnapshot snapshot = SeasonApiHelper.getSeasonSnapshot(level);
        if (snapshot == null) {
            return Component.translatable("ranch_festival.message.serene_seasons_unavailable").getString();
        }

        return Component.translatable(
                "ranch_festival.message.current_season_info",
                Component.translatable(seasonKey(snapshot.season())),
                Component.translatable(subSeasonKey(snapshot.subSeason())),
                snapshot.dayOfSeason()
        ).getString();
    }

    public static String seasonKey(@Nullable Season season) {
        if (season == null) {
            return "ranch_festival.season.unknown";
        }
        return switch (season) {
            case SPRING -> "ranch_festival.season.spring";
            case SUMMER -> "ranch_festival.season.summer";
            case AUTUMN -> "ranch_festival.season.autumn";
            case WINTER -> "ranch_festival.season.winter";
        };
    }

    public static String subSeasonKey(@Nullable Season.SubSeason subSeason) {
        if (subSeason == null) {
            return "ranch_festival.subseason.unknown";
        }
        return switch (subSeason) {
            case EARLY_SPRING -> "ranch_festival.subseason.early_spring";
            case MID_SPRING -> "ranch_festival.subseason.mid_spring";
            case LATE_SPRING -> "ranch_festival.subseason.late_spring";
            case EARLY_SUMMER -> "ranch_festival.subseason.early_summer";
            case MID_SUMMER -> "ranch_festival.subseason.mid_summer";
            case LATE_SUMMER -> "ranch_festival.subseason.late_summer";
            case EARLY_AUTUMN -> "ranch_festival.subseason.early_autumn";
            case MID_AUTUMN -> "ranch_festival.subseason.mid_autumn";
            case LATE_AUTUMN -> "ranch_festival.subseason.late_autumn";
            case EARLY_WINTER -> "ranch_festival.subseason.early_winter";
            case MID_WINTER -> "ranch_festival.subseason.mid_winter";
            case LATE_WINTER -> "ranch_festival.subseason.late_winter";
        };
    }
}
