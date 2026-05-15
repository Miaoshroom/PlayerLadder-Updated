package ru.nern.playerladder.mixin.shared;

import net.minecraft.server.commands.RideCommand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import ru.nern.playerladder.PlayerLadder;

@Mixin(RideCommand.class)
public class RideCommandMixin {

    @Redirect(method = "mount",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;is(Ljava/lang/Object;)Z"))
    private static boolean playerladder$rideExtension(Entity entity, Object type) {
        if (PlayerLadder.config().server.rideExtension && type == EntityType.PLAYER) {
            return false;
        }

        return type instanceof EntityType<?> entityType && entity.is(entityType);
    }
}
