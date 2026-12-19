package com.sevensins;

import com.sevensins.command.SinCommand;
import com.sevensins.sin.*;
import com.sevensins.state.SinWorldState;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SevenSinsMod implements ModInitializer {
    public static final String MOD_ID = "sevensins";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        SinDataComponents.init();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> SinCommand.register(dispatcher));

        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killedEntity) -> {
            if (entity instanceof ServerPlayerEntity player) {
                ItemStack weapon = player.getMainHandStack();
                SinType sin = SinArtifactHelper.getSinType(weapon);
                if (sin == SinType.PRIDE || sin == SinType.WRATH) {
                    SinArtifactHelper.addProgress(weapon, player, 1);
                }
            }
        });

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!world.isClient && player instanceof ServerPlayerEntity serverPlayer) {
                ItemStack stack = player.getStackInHand(hand);
                if (SinArtifactHelper.getSinType(stack) == SinType.SLOTH) {
                    var state = world.getBlockState(hitResult.getBlockPos());
                    if (state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK)) {
                        if (!SinArtifactHelper.isAwakened(stack)) {
                            SinArtifactHelper.addProgress(stack, serverPlayer, 1);
                        } else {
                            stack.set(SinDataComponents.LAST_ACTION_TICK, world.getTime());
                            int energy = Math.min(100, stack.getOrDefault(SinDataComponents.DROWSINESS, 20) + 10);
                            stack.set(SinDataComponents.DROWSINESS, energy);
                            SinArtifactHelper.applySlothAttributes(stack, energy >= 90);
                        }
                    }
                }
            }
            return ActionResult.PASS;
        });

        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!(player instanceof ServerPlayerEntity serverPlayer)) return;
            ItemStack tool = serverPlayer.getMainHandStack();
            SinType sin = SinArtifactHelper.getSinType(tool);

            if (sin == SinType.GREED || sin == SinType.ENVY || sin == SinType.SLOTH) {
                tool.set(SinDataComponents.LAST_ACTION_TICK, world.getTime());
                if (!SinArtifactHelper.isAwakened(tool)) {
                    SinArtifactHelper.addProgress(tool, serverPlayer, 1);
                    return;
                }
            }

            if (sin == SinType.GREED && SinArtifactHelper.isAwakened(tool)) {
                boolean isOre = state.isIn(BlockTags.COAL_ORES) || state.isIn(BlockTags.IRON_ORES)
                        || state.isIn(BlockTags.GOLD_ORES) || state.isIn(BlockTags.DIAMOND_ORES)
                        || state.isIn(BlockTags.EMERALD_ORES) || state.isIn(BlockTags.COPPER_ORES);
                if (isOre && serverPlayer.getRandom().nextFloat() < 0.35f) {
                    SinDialogueManager.speak(serverPlayer, SinType.GREED, "tax", false);
                }
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 != 0) return;

            SinWorldState worldState = SinWorldState.getServerState(server);
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                long now = player.getWorld().getTime();
                ItemStack mainHand = player.getMainHandStack();

                SinType category = SinType.categorizeStack(mainHand);
                if (category != null) {
                    worldState.recordUsage(player.getUuid(), category, 1);
                }

                boolean hasAwakenedEnvy = false;
                for (int i = 0; i < player.getInventory().size(); i++) {
                    ItemStack s = player.getInventory().getStack(i);
                    if (SinArtifactHelper.getSinType(s) == SinType.ENVY && SinArtifactHelper.isAwakened(s)) {
                        hasAwakenedEnvy = true;
                        break;
                    }
                }

                for (int i = 0; i < player.getInventory().size(); i++) {
                    ItemStack stack = player.getInventory().getStack(i);
                    SinType sin = SinArtifactHelper.getSinType(stack);
                    if (sin == null) continue;

                    if (!SinArtifactHelper.isAwakened(stack)) {
                        SinArtifactHelper.tryAwaken(stack, player);
                        continue;
                    }

                    long lastAction = stack.getOrDefault(SinDataComponents.LAST_ACTION_TICK, now);

                    if (sin == SinType.ENVY && hasAwakenedEnvy && category != null && SinArtifactHelper.getSinType(mainHand) != SinType.ENVY) {
                        for (int j = 0; j < player.getInventory().size(); j++) {
                            ItemStack other = player.getInventory().getStack(j);
                            if (!other.isEmpty() && !SinArtifactHelper.isArtifact(other) && other.isDamageable()) {
                                other.setDamage(Math.min(other.getMaxDamage() - 1, other.getDamage() + 8));
                                SinDialogueManager.speak(player, SinType.ENVY, "jealous", false);
                                break;
                            }
                        }
                    }

                    if (sin == SinType.GREED && now - lastAction > 6000) {
                        for (int j = 0; j < player.getInventory().size(); j++) {
                            ItemStack val = player.getInventory().getStack(j);
                            if (val.isOf(Items.DIAMOND) || val.isOf(Items.EMERALD) || val.isOf(Items.GOLD_INGOT)) {
                                val.decrement(1);
                                stack.set(SinDataComponents.LAST_ACTION_TICK, now);
                                SinDialogueManager.speak(player, SinType.GREED, "steal", true);
                                break;
                            }
                        }
                    }

                    if (sin == SinType.SLOTH) {
                        int energy = stack.getOrDefault(SinDataComponents.DROWSINESS, 20);
                        int drain = energy >= 90 ? 1 : 3;
                        energy = Math.max(0, energy - drain);
                        stack.set(SinDataComponents.DROWSINESS, energy);
                        SinArtifactHelper.applySlothAttributes(stack, energy >= 90);

                        if (player.getMainHandStack() == stack) {
                            player.sendMessage(Text.literal("§9[Уныние] Бодрость: " + energy + "%"), true);
                        }

                        if (energy == 0 && now - lastAction > 2400) {
                            SinArtifactHelper.putSlothBackToSleep(stack, player);
                        }
                    }

                    if (sin == SinType.GLUTTONY && player.getMainHandStack() == stack) {
                        int size = stack.getOrDefault(SinDataComponents.GLUTTONY_SIZE, 20);
                        for (int j = 0; j < player.getInventory().size(); j++) {
                            ItemStack food = player.getInventory().getStack(j);
                            if (food.contains(net.minecraft.component.DataComponentTypes.FOOD) && size < 200) {
                                food.decrement(1);
                                size = Math.min(200, size + 10);
                                stack.set(SinDataComponents.GLUTTONY_SIZE, size);
                                SinArtifactHelper.applyGluttonyAttributes(stack, size);
                                player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.ENTITY_GENERIC_EAT, SoundCategory.PLAYERS, 0.8f, 0.9f);
                                SinDialogueManager.speak(player, SinType.GLUTTONY, "eat", false);
                                break;
                            }
                        }
                    }
                }
            }
        });
    }
}