package com.cosmocraft.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.util.thread.ReentrantBlockableEventLoop;

/**
 * Whether the game is in the middle of one of its queued tasks (a network packet, for example): the travel screen must
 * not draw GeckoLib models then (see TravelLoadingScreen.drawModel).
 */
@Mixin(ReentrantBlockableEventLoop.class)
public interface EventLoopAccessor {
    @Invoker("runningTask")
    boolean cosmocraft$runningTask();
}
