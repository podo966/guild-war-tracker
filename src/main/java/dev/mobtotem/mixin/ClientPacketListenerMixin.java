package dev.mobtotem.mixin;

import dev.mobtotem.DropTracker;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 아이템 엔티티가 생길 때 서버가 보낸 "정확한 생성 위치와 속도"를 기록한다.
 * (클라이언트에서 한 틱이라도 움직이기 전 값이라 던진 아이템 판별이 정확해짐)
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Inject(method = "handleAddEntity(Lnet/minecraft/network/protocol/game/ClientboundAddEntityPacket;)V", at = @At("HEAD"))
    private void mobtotem$onAddEntity(ClientboundAddEntityPacket packet, CallbackInfo ci) {
        try {
            if (packet.getType() != EntityType.ITEM) return;
            var m = packet.getMovement();
            DropTracker.onItemSpawn(packet.getId(), packet.getX(), packet.getY(), packet.getZ(), m.x(), m.y(), m.z());
        } catch (Throwable ignored) {
        }
    }
}
