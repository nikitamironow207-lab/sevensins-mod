package com.sevensins.sin;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;

public class SinArtifactHelper {

    public static ItemStack createSleepingArtifact(SinType sin) {
        ItemStack stack = new ItemStack(sin.getDisguiseItem());
        stack.set(SinDataComponents.SIN_TYPE, sin.asString());
        stack.set(SinDataComponents.AWAKENED, false);
        stack.set(SinDataComponents.AWAKENING_PROGRESS, 0);

        if (stack.isDamageable()) {
            stack.setDamage((int) (stack.getMaxDamage() * 0.65f));
        }

        stack.set(DataComponentTypes.LORE, new LoreComponent(
                List.of(Text.translatable("tooltip.sevensins.sleeping"))
        ));
        return stack;
    }

    public static ItemStack createAwakenedArtifact(SinType sin, ServerPlayerEntity player) {
        ItemStack stack = new ItemStack(sin.getDisguiseItem());
        stack.set(SinDataComponents.SIN_TYPE, sin.asString());
        awaken(stack, sin, player, true);
        return stack;
    }

    public static SinType getSinType(ItemStack stack) {
        String id = stack.get(SinDataComponents.SIN_TYPE);
        return id != null ? SinType.fromId(id) : null;
    }

    public static boolean isArtifact(ItemStack stack) {
        return getSinType(stack) != null;
    }

    public static boolean isAwakened(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(SinDataComponents.AWAKENED));
    }

    public static void addProgress(ItemStack stack, ServerPlayerEntity player, int amount) {
        SinType sin = getSinType(stack);
        if (sin == null || isAwakened(stack)) return;

        int current = stack.getOrDefault(SinDataComponents.AWAKENING_PROGRESS, 0) + amount;
        stack.set(SinDataComponents.AWAKENING_PROGRESS, current);
        tryAwaken(stack, player);
    }

    public static void tryAwaken(ItemStack stack, ServerPlayerEntity player) {
        SinType sin = getSinType(stack);
        if (sin == null || isAwakened(stack)) return;

        int progress = stack.getOrDefault(SinDataComponents.AWAKENING_PROGRESS, 0);
        boolean isRepaired = !stack.isDamageable() || stack.getDamage() == 0;
        if (isRepaired && progress >= sin.getAwakeningGoal()) {
            awaken(stack, sin, player, false);
        }
    }

    public static void awaken(ItemStack stack, SinType sin, ServerPlayerEntity player, boolean silent) {
        stack.set(SinDataComponents.AWAKENED, true);
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.translatable("sin.sevensins." + sin.asString()));
        stack.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(sin.getAwakenedModelData()));
        stack.set(SinDataComponents.LAST_ACTION_TICK, player.getWorld().getTime());
        stack.remove(DataComponentTypes.LORE);

        if (sin == SinType.SLOTH) {
            stack.set(SinDataComponents.DROWSINESS, 20);
            applySlothAttributes(stack, false);
        } else if (sin == SinType.GLUTTONY) {
            stack.set(SinDataComponents.GLUTTONY_SIZE, 20);
            applyGluttonyAttributes(stack, 20);
        } else if (sin == SinType.PRIDE) {
            stack.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.builder()
                    .add(EntityAttributes.GENERIC_ATTACK_DAMAGE,
                            new EntityAttributeModifier(Identifier.of("sevensins", "pride_dmg"), 11.0, EntityAttributeModifier.Operation.ADD_VALUE),
                            AttributeModifierSlot.MAINHAND)
                    .add(EntityAttributes.GENERIC_ATTACK_SPEED,
                            new EntityAttributeModifier(Identifier.of("sevensins", "pride_spd"), -2.6, EntityAttributeModifier.Operation.ADD_VALUE),
                            AttributeModifierSlot.MAINHAND)
                    .build());
        } else if (sin == SinType.ENVY) {
            stack.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.builder()
                    .add(EntityAttributes.GENERIC_ATTACK_DAMAGE,
                            new EntityAttributeModifier(Identifier.of("sevensins", "envy_dmg"), 10.0, EntityAttributeModifier.Operation.ADD_VALUE),
                            AttributeModifierSlot.MAINHAND)
                    .add(EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE,
                            new EntityAttributeModifier(Identifier.of("sevensins", "envy_reach"), 1.5, EntityAttributeModifier.Operation.ADD_VALUE),
                            AttributeModifierSlot.MAINHAND)
                    .build());
        }

        if (!silent) {
            player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.PLAYERS, 0.7f, 1.4f);
            player.sendMessage(Text.literal("§6[Артефакт] §fПробудился: ").append(Text.translatable("sin.sevensins." + sin.asString())), false);
        }
    }

    public static void putSlothBackToSleep(ItemStack stack, ServerPlayerEntity player) {
        stack.set(SinDataComponents.AWAKENED, false);
        stack.set(SinDataComponents.AWAKENING_PROGRESS, 30);
        stack.remove(DataComponentTypes.CUSTOM_NAME);
        stack.remove(DataComponentTypes.CUSTOM_MODEL_DATA);
        stack.remove(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        stack.set(DataComponentTypes.LORE, new LoreComponent(List.of(Text.translatable("tooltip.sevensins.sleeping"))));
        SinDialogueManager.speak(player, SinType.SLOTH, "relapse", true);
    }

    public static void applySlothAttributes(ItemStack stack, boolean hyperAwake) {
        double dmg = hyperAwake ? 10.0 : 3.5;
        double speed = hyperAwake ? -2.0 : -3.2;
        stack.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.builder()
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE,
                        new EntityAttributeModifier(Identifier.of("sevensins", "sloth_dmg"), dmg, EntityAttributeModifier.Operation.ADD_VALUE),
                        AttributeModifierSlot.MAINHAND)
                .add(EntityAttributes.GENERIC_ATTACK_SPEED,
                        new EntityAttributeModifier(Identifier.of("sevensins", "sloth_spd"), speed, EntityAttributeModifier.Operation.ADD_VALUE),
                        AttributeModifierSlot.MAINHAND)
                .build());
    }

    public static void applyGluttonyAttributes(ItemStack stack, int sizePercent) {
        double dmg;
        if (sizePercent <= 150) {
            dmg = 4.0 + (sizePercent / 150.0) * 12.0;
        } else {
            double over = (sizePercent - 150) / 50.0;
            dmg = Math.max(1.0, 16.0 - over * 15.0);
        }
        stack.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.builder()
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE,
                        new EntityAttributeModifier(Identifier.of("sevensins", "gluttony_dmg"), dmg, EntityAttributeModifier.Operation.ADD_VALUE),
                        AttributeModifierSlot.MAINHAND)
                .build());
    }
}