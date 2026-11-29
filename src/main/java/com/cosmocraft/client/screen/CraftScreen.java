package com.cosmocraft.client.screen;

import java.util.ArrayList;
import java.util.List;

import com.cosmocraft.economy.CosmoRecipes;
import com.cosmocraft.economy.Economy;
import com.cosmocraft.network.Payloads;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Crafting menu of the mod (key N, DESIGN: "Menu de criação próprio"): no workbench, shows what is missing
 * of each material and crafts with one click.
 */
public class CraftScreen extends Screen {
    private static final int W = 320;
    private static final int ROW = 34;
    private int left, top, h;
    private final List<Button> craftButtons = new ArrayList<>();

    public CraftScreen() {
        super(Component.translatable("screen.cosmocraft.crafting"));
    }

    @Override
    protected void init() {
        List<CosmoRecipes.Recipe> recipes = CosmoRecipes.all();
        h = 40 + recipes.size() * ROW + 14;
        left = (width - W) / 2;
        top = (height - h) / 2;
        craftButtons.clear();
        for (int i = 0; i < recipes.size(); i++) {
            CosmoRecipes.Recipe recipe = recipes.get(i);
            Button b = Button.builder(Component.translatable("screen.cosmocraft.craft"), btn -> PacketDistributor.sendToServer(new Payloads.Craft(recipe.id())))
                    .bounds(left + W - 70, top + 34 + i * ROW + 7, 58, 18).build();
            craftButtons.add(addRenderableWidget(b));
        }
        tick();
    }

    @Override
    public void tick() {
        if (minecraft == null || minecraft.player == null) {
            return;
        }
        List<CosmoRecipes.Recipe> recipes = CosmoRecipes.all();
        for (int i = 0; i < craftButtons.size() && i < recipes.size(); i++) {
            craftButtons.get(i).active = Economy.canCraft(minecraft.player.getInventory(), recipes.get(i));
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fill(0, 0, width, height, 0xA0000000);
        GuiDraw.framedPanel(g, left, top, W, h);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        g.drawCenteredString(font, title.copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), left + W / 2, top + 14, 0xFFFFFFFF);
        List<CosmoRecipes.Recipe> recipes = CosmoRecipes.all();
        for (int i = 0; i < recipes.size(); i++) {
            CosmoRecipes.Recipe recipe = recipes.get(i);
            int y = top + 34 + i * ROW;
            g.fill(left + 10, y, left + W - 10, y + ROW - 2, i % 2 == 0 ? 0x30FFFFFF : 0x18FFFFFF);
            ItemStack result = recipe.result().get();
            g.renderItem(result, left + 16, y + 8);
            g.renderItemDecorations(font, result, left + 16, y + 8);
            g.drawString(font, result.getHoverName(), left + 38, y + 5, 0xFFFFE066, false);
            int x = left + 38;
            for (CosmoRecipes.Ingredient ingredient : recipe.ingredients()) {
                ItemStack stack = new ItemStack(ingredient.item().get());
                int have = minecraft.player == null ? 0 : Economy.count(minecraft.player.getInventory(), stack.getItem());
                g.pose().pushPose();
                g.pose().translate(x, y + 15, 0);
                g.pose().scale(0.7f, 0.7f, 1);
                g.renderItem(stack, 0, 0);
                g.pose().popPose();
                String count = have + "/" + ingredient.count();
                g.drawString(font, count, x + 13, y + 19, have >= ingredient.count() ? 0xFF7FE08A : 0xFFFF7070, false);
                x += 18 + font.width(count);
                if (mouseX >= x - 18 - font.width(count) && mouseX < x && mouseY >= y + 15 && mouseY < y + 28) {
                    g.renderTooltip(font, stack.getHoverName(), mouseX, mouseY);
                }
            }
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (com.cosmocraft.client.KeyBindings.CRAFTING.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
