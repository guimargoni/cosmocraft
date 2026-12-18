package com.cosmocraft.mixin;

import java.util.function.BiConsumer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.cosmocraft.client.screen.CosmoTitleScreen;

import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.neoforge.internal.BrandingControl;

/**
 * The brand lines of the title screen ("Minecraft 1.21.1", "NeoForge ... (n mods)"): on the COSMOCRAFT menu they are
 * drawn by {@link CosmoTitleScreen} in the colours of the menu instead of plain white. Every other title screen keeps
 * them as they are.
 */
@Mixin(TitleScreen.class)
public abstract class TitleScreenBrandingMixin {
    @Redirect(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/internal/BrandingControl;forEachLine(ZZLjava/util/function/BiConsumer;)V"))
    private void cosmocraft$brandLines(boolean includeMC, boolean reverse, BiConsumer<Integer, String> lineConsumer) {
        if (!((Object) this instanceof CosmoTitleScreen)) {
            BrandingControl.forEachLine(includeMC, reverse, lineConsumer);
        }
    }

    @Redirect(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/internal/BrandingControl;forEachAboveCopyrightLine(Ljava/util/function/BiConsumer;)V"))
    private void cosmocraft$aboveCopyright(BiConsumer<Integer, String> lineConsumer) {
        if (!((Object) this instanceof CosmoTitleScreen)) {
            BrandingControl.forEachAboveCopyrightLine(lineConsumer);
        }
    }
}
