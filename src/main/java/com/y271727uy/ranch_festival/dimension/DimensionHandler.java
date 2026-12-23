package com.y271727uy.ranch_festival.dimension;

import com.y271727uy.ranch_festival.season.SeasonAccessChecker;
import com.y271727uy.ranch_festival.season.SeasonApiHelper;
import javax.annotation.ParametersAreNonnullByDefault;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import sereneseasons.api.season.Season;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public final class DimensionHandler {
    private DimensionHandler() {
    }

    public static InteractionResultHolder<ItemStack> handleUse(Level world, Player player, InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);
        DimensionDefinition maybeDefinition = DimensionRegistry.findByInvitation(itemStack);

        if (maybeDefinition == null) {
            player.displayClientMessage(Component.translatable("ranch_festival.message.invitation_unbound"), false);
            return InteractionResultHolder.fail(itemStack);
        }

        return handleUse(world, player, hand, maybeDefinition);
    }

    public static InteractionResultHolder<ItemStack> handleUse(Level world, Player player, InteractionHand hand, DimensionDefinition definition) {
        ItemStack itemStack = player.getItemInHand(hand);

        if (world.isClientSide) {
            return InteractionResultHolder.success(itemStack);
        }

        SeasonApiHelper.SeasonSnapshot snapshot = SeasonAccessChecker.getSeasonSnapshot(world);
        if (snapshot == null) {
            player.displayClientMessage(Component.translatable("ranch_festival.message.serene_seasons_unavailable"), false);
            return InteractionResultHolder.fail(itemStack);
        }

        boolean accessAllowed = SeasonAccessChecker.isDimensionAccessAllowed(snapshot, definition);
        displaySeasonInfo(player, snapshot.season(), snapshot.subSeason(), snapshot.dayOfSeason(), accessAllowed, definition);

        if (!accessAllowed) {
            player.displayClientMessage(
                    Component.translatable("ranch_festival.message.dimension_season_locked", definition.getDimensionDisplayName()),
                    false
            );
            return InteractionResultHolder.success(itemStack);
        }

        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(itemStack);
        }

        return DimensionTeleporter.teleport(serverPlayer, itemStack, definition);
    }

    private static void displaySeasonInfo(Player player, Season season, Season.SubSeason subSeason, int day, boolean accessAllowed, DimensionDefinition definition) {
        player.displayClientMessage(Component.translatable("ranch_festival.message.season_info.title"), false);
        player.displayClientMessage(Component.translatable("ranch_festival.message.season_info.season", Component.translatable(SeasonAccessChecker.seasonKey(season))), false);
        player.displayClientMessage(Component.translatable("ranch_festival.message.season_info.subseason", Component.translatable(SeasonAccessChecker.subSeasonKey(subSeason))), false);
        player.displayClientMessage(Component.translatable("ranch_festival.message.season_info.day", day), false);
        player.displayClientMessage(
                Component.translatable(
                        accessAllowed
                                ? "ranch_festival.message.season_info.access_allowed"
                                : "ranch_festival.message.season_info.access_denied",
                        definition.getDimensionDisplayName()
                ),
                false
        );
    }
}
