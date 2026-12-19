package com.sevensins.mixin;

import com.sevensins.sin.SinArtifactHelper;
import com.sevensins.sin.SinDialogueManager;
import com.sevensins.sin.SinType;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PersistentProjectileEntity.class)
public abstract class PersistentProjectileEntityMixin {

    @Shadow private double damage;

    @Inject(method = "onEntityHit", at = @At("HEAD"))
    private void onArrowHit(EntityHitResult entityHitResult, CallbackInfo ci) {
        PersistentProjectileEntity arrow = (PersistentProjectileEntity) (Object) this;
        if (!(arrow.getOwner() instanceof ServerPlayerEntity shooter)) return;

        ItemStack bow = shooter.getMainHandStack();
        if (SinArtifactHelper.getSinType(bow) != SinType.LUST) return;

        if (!SinArtifactHelper.isAwakened(bow)) {
            SinArtifactHelper.addProgress(bow, shooter, 1);
            return;
        }

        double dist = shooter.distanceTo(entityHitResult.getEntity());
        if (dist <= 8.0) {
            this.damage *= 1.25;
            SinDialogueManager.speak(shooter, SinType.LUST, "close", false);
        } else if (dist >= 18.0) {
            this.damage *= 0.75;
            SinDialogueManager.speak(shooter, SinType.LUST, "far", false);
        }
    }
}