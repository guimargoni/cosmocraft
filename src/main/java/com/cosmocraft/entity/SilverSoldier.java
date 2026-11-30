package com.cosmocraft.entity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Silver Soldier (elite of the Silver Ruins): iron armor and a big shield. Attacks from the front lose most of
 * their damage; hitting from the side or behind, or with area techniques, is the way.
 */
public class SilverSoldier extends RenegadeSoldier {
    public SilverSoldier(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        setDropChance(EquipmentSlot.OFFHAND, 0);
        MobGear.wear(this, EquipmentSlot.HEAD, Items.IRON_HELMET, -1);
        MobGear.wear(this, EquipmentSlot.CHEST, Items.IRON_CHESTPLATE, -1);
        MobGear.wear(this, EquipmentSlot.LEGS, Items.LEATHER_LEGGINGS, 0xB8C0CC);
        xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 45)
                .add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Vec3 from = source.getSourcePosition();
        if (from != null && !level().isClientSide) {
            Vec3 look = getLookAngle().multiply(1, 0, 1).normalize();
            Vec3 to = from.subtract(position()).multiply(1, 0, 1).normalize();
            if (look.dot(to) > 0.45) {
                // blocked by the shield
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1f, 1f);
                if (source.getEntity() instanceof ServerPlayer p && random.nextInt(3) == 0) {
                    p.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.cosmocraft.shield_block"), true);
                }
                amount *= 0.25f;
            }
        }
        return super.hurt(source, amount);
    }
}
