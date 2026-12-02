package com.cosmocraft.core;

import java.util.EnumMap;
import java.util.List;
import java.util.function.Supplier;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.armor.ClothArmorItem;
import com.cosmocraft.armor.CosmoArmors;
import com.cosmocraft.armor.DestinyStoneItem;
import com.cosmocraft.armor.UrnItem;
import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.entity.MasterEntity;
import com.cosmocraft.player.PlayerData;
import com.mojang.serialization.Codec;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.core.component.DataComponentType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Every vanilla-registry object of the mod (items, entities, attachments, components, materials). */
public final class ModRegistries {
    private static final String MODID = Cosmocraft.MODID;

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // ---------------- attachments ----------------

    public static final Supplier<AttachmentType<PlayerData>> PLAYER_DATA = ATTACHMENTS.register("player_data",
            () -> AttachmentType.serializable(PlayerData::new).copyOnDeath().build());

    /** Level of a monster (by region or dungeon), saved with it. */
    public static final Supplier<AttachmentType<Integer>> MOB_LEVEL = ATTACHMENTS.register("mob_level",
            () -> AttachmentType.builder(() -> 1).serialize(Codec.INT).build());

    // ---------------- data components ----------------

    /** Rolled bonuses of a Cosmo item. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.cosmocraft.economy.Gear>> GEAR = COMPONENTS.registerComponentType("gear",
            b -> b.persistent(com.cosmocraft.economy.Gear.CODEC).networkSynchronized(com.cosmocraft.economy.Gear.STREAM_CODEC));

    /** Which armor an urn or a cloth piece belongs to. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> ARMOR_ID = COMPONENTS.registerComponentType("armor_id",
            b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    // ---------------- armor material ----------------

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> CLOTH_MATERIAL = ARMOR_MATERIALS.register("cloth", () -> {
        EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.HELMET, 2);
        defense.put(ArmorItem.Type.CHESTPLATE, 5);
        defense.put(ArmorItem.Type.LEGGINGS, 4);
        defense.put(ArmorItem.Type.BOOTS, 2);
        defense.put(ArmorItem.Type.BODY, 5);
        return new ArmorMaterial(defense, 0, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.EMPTY,
                List.of(new ArmorMaterial.Layer(Cosmocraft.id("cloth"))), 1.0f, 0.0f);
    });

    // ---------------- items ----------------

    public static final DeferredItem<UrnItem> URN = ITEMS.register("urn",
            () -> new UrnItem(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));
    public static final DeferredItem<DestinyStoneItem> DESTINY_STONE = ITEMS.register("destiny_stone",
            () -> new DestinyStoneItem(new Item.Properties().stacksTo(16).fireResistant().rarity(Rarity.EPIC)));

    public static final DeferredItem<Item> STAR_FRAGMENT = ITEMS.register("star_fragment",
            () -> new com.cosmocraft.economy.EconomyItems.StarFragment(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> DEATH_QUEEN_KEY = ITEMS.register("death_queen_key",
            () -> new com.cosmocraft.economy.EconomyItems.DungeonKey(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<Item> TREASURE_KEY = ITEMS.register("treasure_key",
            () -> new com.cosmocraft.economy.EconomyItems.TreasureKey(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<Item> DUNGEON_CORE = ITEMS.register("dungeon_core",
            () -> new com.cosmocraft.economy.EconomyItems.Tooltip("item.cosmocraft.dungeon_core.tooltip", new Item.Properties().rarity(Rarity.EPIC)));
    /** Experience potions, tiers 0..3 (minor, common, greater, supreme). */
    public static final List<DeferredItem<com.cosmocraft.player.XpPotionItem>> XP_POTIONS = List.of(
            xpPotion("xp_potion_minor", 0, Rarity.COMMON), xpPotion("xp_potion_common", 1, Rarity.UNCOMMON),
            xpPotion("xp_potion_greater", 2, Rarity.RARE), xpPotion("xp_potion_supreme", 3, Rarity.EPIC));
    public static final DeferredItem<Item> CELESTIAL_FEATHER = ITEMS.register("celestial_feather",
            () -> new com.cosmocraft.player.CelestialFeatherItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<Item> SILVER_RUINS_KEY = ITEMS.register("silver_ruins_key",
            () -> new com.cosmocraft.economy.EconomyItems.Tooltip("item.cosmocraft.silver_ruins_key.tooltip", new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));
    public static final DeferredItem<Item> SILVER_CORE = ITEMS.register("silver_core",
            () -> new com.cosmocraft.economy.EconomyItems.Tooltip("item.cosmocraft.silver_core.tooltip", new Item.Properties().rarity(Rarity.EPIC)));
    public static final DeferredItem<Item> HOUSES_KEY = ITEMS.register("twelve_houses_key",
            () -> new com.cosmocraft.economy.EconomyItems.Tooltip("item.cosmocraft.twelve_houses_key.tooltip", new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));
    public static final DeferredItem<Item> COSMO_ESSENCE = ITEMS.register("cosmo_essence",
            () -> new com.cosmocraft.economy.EconomyItems.CosmoEssence(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> SHADOW_FRAGMENT = ITEMS.register("shadow_fragment", () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredItem<com.cosmocraft.armor.HealingHerbItem> HEALING_HERB = ITEMS.register("healing_herb",
            () -> new com.cosmocraft.armor.HealingHerbItem(new Item.Properties().stacksTo(16)));

    public static final DeferredItem<com.cosmocraft.economy.CosmoGearItem> COSMO_AMULET = ITEMS.register("cosmo_amulet",
            () -> new com.cosmocraft.economy.CosmoGearItem(com.cosmocraft.economy.Gear.Slot.AMULET, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<com.cosmocraft.economy.CosmoGearItem> COSMO_BRACELET = ITEMS.register("cosmo_bracelet",
            () -> new com.cosmocraft.economy.CosmoGearItem(com.cosmocraft.economy.Gear.Slot.BRACELET, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<com.cosmocraft.economy.CosmoGearItem> COSMO_RELIC = ITEMS.register("cosmo_relic",
            () -> new com.cosmocraft.economy.CosmoGearItem(com.cosmocraft.economy.Gear.Slot.RELIC, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<ClothArmorItem> CLOTH_HELMET = cloth("cloth_helmet", ArmorItem.Type.HELMET);
    public static final DeferredItem<ClothArmorItem> CLOTH_CHESTPLATE = cloth("cloth_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<ClothArmorItem> CLOTH_LEGGINGS = cloth("cloth_leggings", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ClothArmorItem> CLOTH_BOOTS = cloth("cloth_boots", ArmorItem.Type.BOOTS);

    // ---------------- entities ----------------

    public static final DeferredHolder<EntityType<?>, EntityType<CosmoProjectile>> COSMO_PROJECTILE = ENTITIES.register("cosmo_projectile",
            () -> EntityType.Builder.<CosmoProjectile>of(CosmoProjectile::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(8).updateInterval(1).noSave().build("cosmo_projectile"));

    public static final DeferredHolder<EntityType<?>, EntityType<MasterEntity>> MASTER = ENTITIES.register("grand_master",
            () -> EntityType.Builder.of(MasterEntity::new, MobCategory.MISC).sized(0.6f, 1.95f).clientTrackingRange(10).build("grand_master"));

    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.GuideEntity>> GUIDE = ENTITIES.register("sanctuary_guide",
            () -> EntityType.Builder.of(com.cosmocraft.entity.GuideEntity::new, MobCategory.MISC).sized(0.6f, 1.95f).clientTrackingRange(10).build("sanctuary_guide"));

    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.AthenaStatueEntity>> ATHENA_STATUE = ENTITIES.register("athena_statue",
            () -> EntityType.Builder.of(com.cosmocraft.entity.AthenaStatueEntity::new, MobCategory.MISC).sized(0.9f, 2.9f).clientTrackingRange(16).build("athena_statue"));

    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.RenegadeSoldier>> RENEGADE_SOLDIER = ENTITIES.register("renegade_soldier",
            () -> EntityType.Builder.of(com.cosmocraft.entity.RenegadeSoldier::new, MobCategory.MONSTER).sized(0.6f, 1.95f).clientTrackingRange(8).build("renegade_soldier"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.ApprenticeHunter>> APPRENTICE_HUNTER = ENTITIES.register("apprentice_hunter",
            () -> EntityType.Builder.of(com.cosmocraft.entity.ApprenticeHunter::new, MobCategory.MONSTER).sized(0.6f, 1.95f).clientTrackingRange(8).build("apprentice_hunter"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.BlackKnight>> BLACK_KNIGHT = ENTITIES.register("black_knight",
            () -> EntityType.Builder.of(com.cosmocraft.entity.BlackKnight::new, MobCategory.MONSTER).sized(0.6f, 1.95f).clientTrackingRange(10).build("black_knight"));

    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.BlackLeader>> BLACK_LEADER = ENTITIES.register("black_leader",
            () -> EntityType.Builder.of(com.cosmocraft.entity.BlackLeader::new, MobCategory.MONSTER).fireImmune().sized(0.75f, 2.4f).clientTrackingRange(12).build("black_leader"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.VillagerNpc>> VILLAGER = ENTITIES.register("rodorio_villager",
            () -> EntityType.Builder.of(com.cosmocraft.entity.VillagerNpc::new, MobCategory.MISC).sized(0.6f, 1.95f).clientTrackingRange(10).build("rodorio_villager"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.HostEntity>> HOST = ENTITIES.register("tournament_host",
            () -> EntityType.Builder.of(com.cosmocraft.entity.HostEntity::new, MobCategory.MISC).sized(0.6f, 1.95f).clientTrackingRange(10).build("tournament_host"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.ArenaFighter>> ARENA_FIGHTER = ENTITIES.register("arena_fighter",
            () -> EntityType.Builder.of(com.cosmocraft.entity.ArenaFighter::new, MobCategory.MONSTER).sized(0.6f, 1.95f).clientTrackingRange(10).build("arena_fighter"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.RuinsPiece>> RUINS_PIECE = ENTITIES.register("ruins_piece",
            () -> EntityType.Builder.of(com.cosmocraft.entity.RuinsPiece::new, MobCategory.MISC).sized(0.9f, 2.4f).clientTrackingRange(10).build("ruins_piece"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.KrakenBoss>> MARINA_KRAKEN = ENTITIES.register("marina_kraken",
            () -> EntityType.Builder.of(com.cosmocraft.entity.KrakenBoss::new, MobCategory.MONSTER).fireImmune().sized(0.7f, 2.1f).clientTrackingRange(16).build("marina_kraken"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.SilverSaintBoss>> SILVER_SAINT_LIZARD = ENTITIES.register("silver_saint_lizard",
            () -> EntityType.Builder.of(com.cosmocraft.entity.SilverSaintBoss::new, MobCategory.MONSTER).fireImmune().sized(0.7f, 2.1f).clientTrackingRange(12).build("silver_saint_lizard"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.SilverSoldier>> SILVER_SOLDIER = ENTITIES.register("silver_soldier",
            () -> EntityType.Builder.of(com.cosmocraft.entity.SilverSoldier::new, MobCategory.MONSTER).sized(0.6f, 1.95f).clientTrackingRange(10).build("silver_soldier"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.GoldSaints.Mu>> GOLD_ARIES = ENTITIES.register("gold_aries",
            () -> EntityType.Builder.of(com.cosmocraft.entity.GoldSaints.Mu::new, MobCategory.MONSTER).fireImmune().sized(0.7f, 2.2f).clientTrackingRange(12).build("gold_aries"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.GoldSaints.Aldebaran>> GOLD_TAURUS = ENTITIES.register("gold_taurus",
            () -> EntityType.Builder.of(com.cosmocraft.entity.GoldSaints.Aldebaran::new, MobCategory.MONSTER).fireImmune().sized(0.9f, 2.7f).clientTrackingRange(12).build("gold_taurus"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.GoldSaints.Saga>> GOLD_GEMINI = ENTITIES.register("gold_gemini",
            () -> EntityType.Builder.of(com.cosmocraft.entity.GoldSaints.Saga::new, MobCategory.MONSTER).fireImmune().sized(0.7f, 2.2f).clientTrackingRange(12).build("gold_gemini"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.GoldSaints.DeathMask>> GOLD_CANCER = ENTITIES.register("gold_cancer",
            () -> EntityType.Builder.of(com.cosmocraft.entity.GoldSaints.DeathMask::new, MobCategory.MONSTER).fireImmune().sized(0.7f, 2.2f).clientTrackingRange(12).build("gold_cancer"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.GoldSaints.Aiolia>> GOLD_LEO = ENTITIES.register("gold_leo",
            () -> EntityType.Builder.of(com.cosmocraft.entity.GoldSaints.Aiolia::new, MobCategory.MONSTER).fireImmune().sized(0.7f, 2.2f).clientTrackingRange(12).build("gold_leo"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.GoldSaints.Shaka>> GOLD_VIRGO = ENTITIES.register("gold_virgo",
            () -> EntityType.Builder.of(com.cosmocraft.entity.GoldSaints.Shaka::new, MobCategory.MONSTER).fireImmune().sized(0.7f, 2.2f).clientTrackingRange(12).build("gold_virgo"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.GoldSaints.Milo>> GOLD_SCORPIO = ENTITIES.register("gold_scorpio",
            () -> EntityType.Builder.of(com.cosmocraft.entity.GoldSaints.Milo::new, MobCategory.MONSTER).fireImmune().sized(0.7f, 2.2f).clientTrackingRange(12).build("gold_scorpio"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.GoldSaints.AiolosSpirit>> GOLD_SAGITTARIUS = ENTITIES.register("gold_sagittarius",
            () -> EntityType.Builder.of(com.cosmocraft.entity.GoldSaints.AiolosSpirit::new, MobCategory.MISC).fireImmune().sized(0.7f, 2.2f).clientTrackingRange(12).build("gold_sagittarius"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.GoldSaints.Shura>> GOLD_CAPRICORN = ENTITIES.register("gold_capricorn",
            () -> EntityType.Builder.of(com.cosmocraft.entity.GoldSaints.Shura::new, MobCategory.MONSTER).fireImmune().sized(0.7f, 2.2f).clientTrackingRange(12).build("gold_capricorn"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.GoldSaints.Camus>> GOLD_AQUARIUS = ENTITIES.register("gold_aquarius",
            () -> EntityType.Builder.of(com.cosmocraft.entity.GoldSaints.Camus::new, MobCategory.MONSTER).fireImmune().sized(0.7f, 2.2f).clientTrackingRange(12).build("gold_aquarius"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.GoldSaints.Aphrodite>> GOLD_PISCES = ENTITIES.register("gold_pisces",
            () -> EntityType.Builder.of(com.cosmocraft.entity.GoldSaints.Aphrodite::new, MobCategory.MONSTER).fireImmune().sized(0.7f, 2.2f).clientTrackingRange(12).build("gold_pisces"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.GoldSaints.GrandMaster>> GOLD_GRAND_MASTER = ENTITIES.register("gold_grand_master",
            () -> EntityType.Builder.of(com.cosmocraft.entity.GoldSaints.GrandMaster::new, MobCategory.MONSTER).fireImmune().sized(0.7f, 2.2f).clientTrackingRange(12).build("gold_grand_master"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.cosmocraft.entity.DungeonAltarEntity>> DUNGEON_ALTAR = ENTITIES.register("dungeon_altar",
            () -> EntityType.Builder.of(com.cosmocraft.entity.DungeonAltarEntity::new, MobCategory.MISC).sized(1.4f, 1.6f).clientTrackingRange(16).build("dungeon_altar"));

    public static final DeferredItem<DeferredSpawnEggItem> RENEGADE_SOLDIER_SPAWN_EGG = ITEMS.register("renegade_soldier_spawn_egg",
            () -> new DeferredSpawnEggItem(RENEGADE_SOLDIER, 0x6B4A2B, 0x9E1F1F, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> APPRENTICE_HUNTER_SPAWN_EGG = ITEMS.register("apprentice_hunter_spawn_egg",
            () -> new DeferredSpawnEggItem(APPRENTICE_HUNTER, 0x4A6B2B, 0xE8C060, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> BLACK_KNIGHT_SPAWN_EGG = ITEMS.register("black_knight_spawn_egg",
            () -> new DeferredSpawnEggItem(BLACK_KNIGHT, 0x15101F, 0x7A3CFF, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> MASTER_SPAWN_EGG = ITEMS.register("grand_master_spawn_egg",
            () -> new DeferredSpawnEggItem(MASTER, 0x1B2340, 0xFFD54A, new Item.Properties()));

    // ---------------- damage ----------------

    public static final ResourceKey<DamageType> COSMO_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Cosmocraft.id("cosmo"));

    // ---------------- creative tab ----------------

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.cosmocraft"))
            .icon(() -> UrnItem.forArmor(CosmoArmors.PEGASUS))
            .displayItems((params, output) -> {
                CosmoArmors.all().forEach(armor -> output.accept(UrnItem.forArmor(armor)));
                output.accept(new ItemStack(DESTINY_STONE.get()));
                output.accept(new ItemStack(STAR_FRAGMENT.get()));
                output.accept(new ItemStack(SHADOW_FRAGMENT.get()));
                output.accept(new ItemStack(HEALING_HERB.get()));
                output.accept(new ItemStack(COSMO_ESSENCE.get()));
                output.accept(new ItemStack(DEATH_QUEEN_KEY.get()));
                output.accept(new ItemStack(TREASURE_KEY.get()));
                output.accept(new ItemStack(SILVER_RUINS_KEY.get()));
                output.accept(new ItemStack(SILVER_CORE.get()));
                output.accept(new ItemStack(HOUSES_KEY.get()));
                output.accept(new ItemStack(CELESTIAL_FEATHER.get()));
                XP_POTIONS.forEach(p -> output.accept(new ItemStack(p.get())));
                output.accept(new ItemStack(DUNGEON_CORE.get()));
                for (var rarity : com.cosmocraft.economy.Gear.Rarity.values()) {
                    for (var slot : com.cosmocraft.economy.Gear.Slot.values()) {
                        output.accept(com.cosmocraft.economy.GearManager.stackOf(com.cosmocraft.economy.Gear.roll(slot, rarity, net.minecraft.util.RandomSource.create(slot.ordinal() * 7L + rarity.ordinal()))));
                    }
                }
                output.accept(new ItemStack(MASTER_SPAWN_EGG.get()));
                output.accept(new ItemStack(RENEGADE_SOLDIER_SPAWN_EGG.get()));
                output.accept(new ItemStack(APPRENTICE_HUNTER_SPAWN_EGG.get()));
                output.accept(new ItemStack(BLACK_KNIGHT_SPAWN_EGG.get()));
            }).build());

    private ModRegistries() {}

    private static DeferredItem<com.cosmocraft.player.XpPotionItem> xpPotion(String name, int tier, Rarity rarity) {
        return ITEMS.register(name, () -> new com.cosmocraft.player.XpPotionItem(tier, new Item.Properties().stacksTo(64).rarity(rarity)));
    }

    private static DeferredItem<ClothArmorItem> cloth(String name, ArmorItem.Type type) {
        return ITEMS.register(name, () -> new ClothArmorItem(CLOTH_MATERIAL, type, new Item.Properties().stacksTo(1).fireResistant()));
    }

    public static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
        COMPONENTS.register(bus);
        ARMOR_MATERIALS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
    }

    @SuppressWarnings("unused")
    private static Holder<ArmorMaterial> clothHolder() {
        return CLOTH_MATERIAL;
    }
}
