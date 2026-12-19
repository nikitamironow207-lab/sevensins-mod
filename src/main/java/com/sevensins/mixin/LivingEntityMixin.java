package com.sevensins.mixin;

import com.sevensins.sin.SinArtifactHelper;
import com.sevensins.sin.SinDataComponents;
import com.sevensins.sin.SinDialogueManager;
import com.sevensins.sin.SinType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Inject(method = "damage", at = @At("HEAD"), cancellable = true)
    private void onDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity target = (LivingEntity) (Object) this;

        if (source.getAttacker() instanceof ServerPlayerEntity attacker) {
            ItemStack weapon = attacker.getMainHandStack();
            SinType sin = SinArtifactHelper.getSinType(weapon);

            if (sin != null && SinArtifactHelper.isAwakened(weapon)) {
                weapon.set(SinDataComponents.LAST_ACTION_TICK, attacker.getWorld().getTime());

                if (sin == SinType.PRIDE) {
                    if (target.getMaxHealth() < 20.0f && !(target instanceof ServerPlayerEntity)) {
                        SinDialogueManager.speak(attacker, SinType.PRIDE, "weak", false);
                        cir.setReturnValue(false);
                        return;
                    } else {
                        SinDialogueManager.speak(attacker, SinType.PRIDE, "worthy", false);
                    }
                }

                if (sin == SinType.WRATH) {
                    attacker.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 160, 0, false, false));
                    attacker.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 160, 1, false, false));
                    attacker.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 160, 1, false, false));
                    attacker.getWorld().playSound(null, attacker.getBlockPos(), SoundEvents.EVENT_RAID_HORN.value(), SoundCategory.PLAYERS, 0.8f, 0.6f);
                    SinDialogueManager.speak(attacker, SinType.WRATH, "rage", false);
                }

                if (sin == SinType.SLOTH) {
                    int energy = Math.min(100, weapon.getOrDefault(SinDataComponents.DROWSINESS, 20) + 15);
                    weapon.set(SinDataComponents.DROWSINESS, energy);
                    SinArtifactHelper.applySlothAttributes(weapon, energy >= 90);
                    if (energy < 90) SinDialogueManager.speak(attacker, SinType.SLOTH, "sleepy", false);
                }
            }
        }

        if (target instanceof ServerPlayerEntity victim) {
            for (int i = 0; i < victim.getInventory().size(); i++) {
                ItemStack s = victim.getInventory().getStack(i);
                if (SinArtifactHelper.getSinType(s) == SinType.LUST && SinArtifactHelper.isAwakened(s)) {
                    SinDialogueManager.speak(victim, SinType.LUST, "hurt", false);
                    break;
                }
            }
        }
    }
}