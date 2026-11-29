package com.cosmocraft.armor;

import java.util.List;
import java.util.function.Consumer;

import com.cosmocraft.client.render.CosmoArmorRenderer;
import com.cosmocraft.core.ModRegistries;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A piece of a cloth (armor). The same 4 items serve every armor: the armor id component picks the texture.
 * Pieces only exist while worn; outside the armor slots they disappear (they live in the urn).
 */
public class ClothArmorItem extends ArmorItem implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public ClothArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    public static ItemStack piece(ClothArmorItem item, CosmoArmor armor) {
        ItemStack stack = new ItemStack(item);
        stack.set(ModRegistries.ARMOR_ID.get(), armor.id());
        return stack;
    }

    public static CosmoArmor armorOf(ItemStack stack) {
        return CosmoArmors.get(stack.get(ModRegistries.ARMOR_ID.get()));
    }

    @Override
    public Component getName(ItemStack stack) {
        CosmoArmor armor = armorOf(stack);
        if (armor == null) {
            return super.getName(stack);
        }
        return Component.translatable(getDescriptionId() + ".named", armor.displayName()).withStyle(armor.tier().formatting());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.cosmocraft.cloth.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide && entity instanceof Player player && player.getItemBySlot(getEquipmentSlot()) != stack) {
            stack.setCount(0); // back to the urn
        }
    }

    // ---------------- GeckoLib ----------------

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private CosmoArmorRenderer renderer;

            @Override
            public <T extends LivingEntity> HumanoidModel<?> getGeoArmorRenderer(T entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<T> original) {
                if (renderer == null) {
                    renderer = new CosmoArmorRenderer();
                }
                return renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
