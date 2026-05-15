package ru.nern.playerladder.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.nern.playerladder.SharedHandler;
import ru.nern.playerladder.mixin.shared.EntityAccessor;

import java.util.List;

@Mixin(ServerPlayer.class)
public class ServerPlayerMixin {
    /*
     * 先临时保存整棵叠罗汉乘客树，等玩家传完后再恢复
     */
    @Unique
    private List<PassengerNode> playerladder$capturedPassengers;

    @Inject(method = "setGameMode", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V", shift = At.Shift.AFTER))
    private void playerladder$onGameModeChange(GameType gameType, CallbackInfoReturnable<Boolean> cir) {
        SharedHandler.onGameModeChange((Player) (Object) this);
    }

    @Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;", at = @At("HEAD"))
    private void playerladder$captureCrossDimensionPassengers(TeleportTransition transition, CallbackInfoReturnable<ServerPlayer> cir) {
        ServerPlayer player = (ServerPlayer) (Object) this;

        /*
         * 同维度传没问题
         * 因此只在跨维度且自己是司机是获取乘客树
         */
        if (!player.isVehicle() || transition.newLevel().dimension() == player.level().dimension()) {
            playerladder$capturedPassengers = null;
            return;
        }

        playerladder$capturedPassengers = playerladder$capturePassengers(player, transition);

        playerladder$ejectPassengerTree(playerladder$capturedPassengers);
        player.ejectPassengers();
    }

    @Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;", at = @At("RETURN"))
    private void playerladder$restoreCrossDimensionPassengers(TeleportTransition transition, CallbackInfoReturnable<ServerPlayer> cir) {
        List<PassengerNode> capturedPassengers = playerladder$capturedPassengers;
        playerladder$capturedPassengers = null;

        ServerPlayer newVehicle = cir.getReturnValue();
        if (newVehicle == null || capturedPassengers == null || capturedPassengers.isEmpty()) {
            return;
        }

        /*
         * 返回值是已经移动到目标维度的司机
         * 先把第一层乘客骑回司机头上，再递归恢复每个乘客自己的子乘客
         */
        playerladder$restorePassengers(newVehicle, capturedPassengers);
    }

    @Unique
    private List<PassengerNode> playerladder$capturePassengers(Entity vehicle, TeleportTransition vehicleTransition) {
        return vehicle.getPassengers().stream()
                .map(passenger -> {
                    /*
                     * 使用相对位置计算每个乘客的传送位置来保持原来的形状
                     */
                    TeleportTransition passengerTransition = ((EntityAccessor) vehicle).playerladder$calculatePassengerTransition(vehicleTransition, passenger);
                    return new PassengerNode(passenger, passengerTransition, playerladder$capturePassengers(passenger, passengerTransition));
                })
                .toList();
    }

    @Unique
    private void playerladder$ejectPassengerTree(List<PassengerNode> passengers) {
        for (PassengerNode passenger : passengers) {
            playerladder$ejectPassengerTree(passenger.children());
            passenger.entity().ejectPassengers();
        }
    }

    @Unique
    private void playerladder$restorePassengers(Entity vehicle, List<PassengerNode> passengers) {
        for (PassengerNode passenger : passengers) {
            Entity teleportedPassenger = passenger.entity().teleport(passenger.transition());
            if (teleportedPassenger == null || !teleportedPassenger.startRiding(vehicle, true, false)) {
                continue;
            }

            playerladder$restorePassengers(teleportedPassenger, passenger.children());
        }
    }

    /*
     * 用于保存每一层
     * entity 传送前原乘客实体
     * transition 跨维度后的位置和朝向
     * children 需要重新骑到它身上的子乘客
     */
    @Unique
    private record PassengerNode(Entity entity, TeleportTransition transition, List<PassengerNode> children) {}
}
