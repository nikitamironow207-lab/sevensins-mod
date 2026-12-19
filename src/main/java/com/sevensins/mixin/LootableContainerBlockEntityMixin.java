package com.sevensins.mixin;

import com.sevensins.sin.SinArtifactHelper;
import com.sevensins.sin.SinType;
import com.sevensins.state.SinWorldState;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

@Mixin(LootableContainerBlockEntity.class)
public abstract class LootableContainerBlockEntityMixin {
    private static final double ARTIFACT_CHANCE = 0.007;
    private static final Random RANDOM = new Random();

    @Inject(
            method = "generateLoot",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/loot/LootTable;supplyInventory(Lnet/minecraft/inventory/Inventory;Lnet/minecraft/loot/context/LootContextParameterSet;J)V",
                    shift = At.Shift.AFTER
            )
    )
    private void onGenerateStructureLoot(PlayerEntity player, CallbackInfo ci) {
        if (!(player instanceof ServerPlayerEntity serverPlayer)) return;
        if (!(serverPlayer.getWorld() instanceof ServerWorld serverWorld)) return;

        if (RANDOM.nextDouble() < ARTIFACT_CHANCE) {
            SinWorldState state = SinWorldState.getServerState(serverWorld.getServer());
            int playerCount = serverWorld.getServer().getCurrentPlayerCount();
            SinType sin = state.allocateSinForPlayer(serverPlayer.getUuid(), playerCount, RANDOM);

            if (sin != null) {
                Inventory inv = (Inventory) this;
                ItemStack artifact = SinArtifactHelper.createSleepingArtifact(sin);
                for (int i = 0; i < inv.size(); i++) {
                    if (inv.getStack(i).isEmpty()) {
                        inv.setStack(i, artifact);
                        break;
                    }
                }
            }
        }
    }
}