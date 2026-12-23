package com.y271727uy.ranch_festival.client;

import com.y271727uy.ranch_festival.RanchFestivalMod;
import com.y271727uy.ranch_festival.dimension.DimensionAccessController;
import com.y271727uy.ranch_festival.season.SeasonAccessChecker;
import com.y271727uy.ranch_festival.season.SeasonApiHelper;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import sereneseasons.api.season.Season;

@Mod.EventBusSubscriber(modid = RanchFestivalMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class FestivalCountdownClient {
    private static final String KEY_FESTIVAL_COUNTDOWN = "ranch_festival.message.festival_countdown";
    private static final long FESTIVAL_HINT_DURATION_TICKS = 20L * 10L;
    private static final int HINT_CHECK_INTERVAL_TICKS = 20;
    private static final int COUNTDOWN_THRESHOLD_TICKS = 1200;

    private static int remainingSeconds = -1;
    @Nullable
    private static Component countdownMessage;

    private static long festivalHintVisibleUntil = -1L;
    @Nullable
    private static String festivalHintKey;
    @Nullable
    private static String lastFestivalSoundKey;
    @Nullable
    private static Component festivalHintMessage;

    @Nullable
    private static Season lastCheckedSeason;
    @Nullable
    private static Season.SubSeason lastCheckedSubSeason;
    private static int lastCheckedDay = -1;
    private static int hintCheckTicker = 0;

    private FestivalCountdownClient() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Level level = minecraft.level;
        if (minecraft.player == null || level == null) {
            reset();
            return;
        }

        if (!SeasonApiHelper.hasSereneSeasons()) {
            return;
        }

        updateFestivalHint(minecraft, level);
        updateCountdown(level);
    }

    private static void updateFestivalHint(Minecraft minecraft, Level level) {
        // 首次进入世界立即检查，之后每秒检查一次日期是否变化，避免每 tick 重复查询与分配对象
        if (lastCheckedDay != -1 && (++hintCheckTicker < HINT_CHECK_INTERVAL_TICKS)) {
            return;
        }
        hintCheckTicker = 0;

        SeasonApiHelper.SeasonSnapshot snapshot = SeasonApiHelper.getSeasonSnapshot(level);
        if (snapshot == null || snapshot.dayOfSeason() <= 0) {
            return;
        }

        if (snapshot.dayOfSeason() == lastCheckedDay
                && snapshot.season() == lastCheckedSeason
                && snapshot.subSeason() == lastCheckedSubSeason) {
            return;
        }

        lastCheckedSeason = snapshot.season();
        lastCheckedSubSeason = snapshot.subSeason();
        lastCheckedDay = snapshot.dayOfSeason();

        FestivalTodayHintState hint = FestivalTodayHint.resolveTodayFestivalHint(snapshot);
        if (hint == null) {
            clearFestivalHint();
            lastFestivalSoundKey = null;
            return;
        }

        long now = level.getGameTime();
        if (!hint.getKey().equals(festivalHintKey)) {
            festivalHintKey = hint.getKey();
            festivalHintMessage = hint.getMessage();
            festivalHintVisibleUntil = now + FESTIVAL_HINT_DURATION_TICKS;
            if (!hint.getKey().equals(lastFestivalSoundKey) && minecraft.player != null) {
                lastFestivalSoundKey = hint.getKey();
                minecraft.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F, 1.0F);
            }
            return;
        }

        if (festivalHintMessage == null) {
            festivalHintMessage = hint.getMessage();
        }
    }

    private static void updateCountdown(Level level) {
        if (!DimensionAccessController.isManagedDimension(level.dimension())) {
            resetCountdown();
            return;
        }

        int remainingTicks = SeasonAccessChecker.getTicksUntilDayEnds(level);
        if (remainingTicks <= 0 || remainingTicks > COUNTDOWN_THRESHOLD_TICKS) {
            resetCountdown();
            return;
        }

        int seconds = Math.max(1, (remainingTicks + 19) / 20);
        if (seconds != remainingSeconds) {
            remainingSeconds = seconds;
            countdownMessage = Component.translatable(KEY_FESTIVAL_COUNTDOWN, seconds);
        }
    }

    @SuppressWarnings("unused")
    static int getRemainingSeconds() {
        return remainingSeconds;
    }

    @Nullable
    static Component getCountdownMessage() {
        return countdownMessage;
    }

    @SuppressWarnings("unused")
    static String getCountdownKey() {
        return KEY_FESTIVAL_COUNTDOWN;
    }

    static boolean isFestivalHintVisible() {
        Minecraft minecraft = Minecraft.getInstance();
        Level level = minecraft.level;
        return level != null && festivalHintMessage != null && level.getGameTime() < festivalHintVisibleUntil;
    }

    @Nullable
    static Component getFestivalHintMessage() {
        return festivalHintMessage;
    }

    private static void reset() {
        resetCountdown();
        clearFestivalHint();
        lastFestivalSoundKey = null;
        lastCheckedSeason = null;
        lastCheckedSubSeason = null;
        lastCheckedDay = -1;
        hintCheckTicker = 0;
    }

    private static void resetCountdown() {
        remainingSeconds = -1;
        countdownMessage = null;
    }

    private static void clearFestivalHint() {
        festivalHintVisibleUntil = -1L;
        festivalHintKey = null;
        festivalHintMessage = null;
    }
}
