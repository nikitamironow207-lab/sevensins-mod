package com.sevensins.mixin.client;

import com.sevensins.sin.SinArtifactHelper;
import com.sevensins.sin.SinType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    private static final Identifier ZOMBIE_TEXTURE = Identifier.ofVanilla("textures/entity/zombie/zombie.png");

    @Inject(method = "getTexture", at = @At("HEAD"), cancellable = true)
    private void onGetTexture(LivingEntity entity, CallbackInfoReturnable<Identifier> cir) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || entity == client.player) return;

        ItemStack mainHand = client.player.getMainHandStack();
        boolean hasWrath = SinArtifactHelper.getSinType(mainHand) == SinType.WRATH && SinArtifactHelper.isAwakened(mainHand);
        boolean inRage = client.player.hasStatusEffect(StatusEffects.NAUSEA);

        if (hasWrath && inRage) {
            cir.setReturnValue(ZOMBIE_TEXTURE);
        }
    }
}