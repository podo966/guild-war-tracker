package dev.mobtotem.mixin;

import dev.mobtotem.DropTracker;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 인벤토리에서 아이템을 던질 때 기록 (Q키 던지기, 인벤토리 밖으로 클릭) */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
    @Inject(
            method = "handleInventoryMouseClick(IIILnet/minecraft/world/inventory/ClickType;Lnet/minecraft/world/entity/player/Player;)V",
            at = @At("HEAD"))
    private void mobtotem$onClick(int containerId, int slotId, int button, ClickType clickType, Player player, CallbackInfo ci) {
        try {
            AbstractContainerMenu menu = player.containerMenu;
            if (menu == null) return;
            if (clickType == ClickType.THROW && slotId >= 0 && slotId < menu.slots.size()) {
                DropTracker.onLocalDrop(menu.getSlot(slotId).getItem(), player);
            } else if (slotId == -999 && (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_CRAFT)) {
                DropTracker.onLocalDrop(menu.getCarried(), player);
            }
        } catch (Throwable ignored) {
        }
    }
}
