package ru.nern.playerladder.mixin.shared;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Entity.class)
public interface EntityAccessor {
    @Invoker("calculatePassengerTransition")
    TeleportTransition playerladder$calculatePassengerTransition(TeleportTransition transition, Entity passenger);
}
