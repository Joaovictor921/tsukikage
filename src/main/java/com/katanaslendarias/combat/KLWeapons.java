package com.katanaslendarias.combat;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.item.Theme;
import com.katanaslendarias.registry.KLParticles;
import yesman.epicfight.api.ex_cap.provider.ProviderConditional;
import yesman.epicfight.registry.deferred.ProviderConditionalRegister;
import yesman.epicfight.registry.deferred.holders.DeferredConditional;
import yesman.epicfight.gameasset.ColliderPreset;
import yesman.epicfight.registry.deferred.ItemPresetRegister;
import yesman.epicfight.registry.deferred.holders.DeferredMoveset;
import yesman.epicfight.registry.deferred.holders.DeferredWeapon;
import yesman.epicfight.registry.entries.EpicFightProviderConditionals;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.WeaponCapability;

/**
 * Weapon capability presets. Items are bound to them by data/katanaslendarias/capabilities/weapons/*.json
 * ("type": "katanaslendarias:&lt;preset&gt;").
 */
public final class KLWeapons {
    public static final ItemPresetRegister PRESETS = ItemPresetRegister.create(KatanasLendarias.MODID);

    public static final ProviderConditionalRegister CONDITIONALS = ProviderConditionalRegister.create(KatanasLendarias.MODID);
    /** the blade is in its scabbard: samurai stance and iai draw */
    public static final DeferredConditional SHEATHED = CONDITIONALS.registerConditional("katana_sheathed",
        () -> ProviderConditional.createCustom(CapabilityItem.Styles.SHEATH, patch -> Samurai.sheathed(patch.getOriginal()), false));

    /** crouching: the quick string */
    public static final DeferredConditional LOW = CONDITIONALS.registerConditional("katana_low",
        () -> ProviderConditional.createCustom(CapabilityItem.Styles.OCHS, patch -> Stance.low(patch.getOriginal()), false));
    /** stepping back: the heavy string */
    public static final DeferredConditional BACK = CONDITIONALS.registerConditional("katana_back",
        () -> ProviderConditional.createCustom(CapabilityItem.Styles.RANGED, patch -> Stance.back(patch.getOriginal()), false));

    public static final DeferredWeapon AURUM = PRESETS.registerWeapon("aurum_katana", () -> katana(KLMovesets.AURUM, KLMovesets.SHEATHED.get(Theme.AURUM), 1.0F));
    public static final DeferredWeapon CRIMSON = PRESETS.registerWeapon("crimson_katana", () -> katana(KLMovesets.CRIMSON, KLMovesets.SHEATHED.get(Theme.CRIMSON), 0.8F));
    public static final DeferredWeapon STORM = PRESETS.registerWeapon("storm_katana", () -> katana(KLMovesets.STORM, KLMovesets.SHEATHED.get(Theme.STORM), 0.6F));
    public static final DeferredWeapon VOID = PRESETS.registerWeapon("void_katana", () -> katana(KLMovesets.VOID, KLMovesets.SHEATHED.get(Theme.VOID), 1.0F));
    public static final DeferredWeapon PURPLE = PRESETS.registerWeapon("purple_katana", () -> katana(KLMovesets.PURPLE, KLMovesets.SHEATHED.get(Theme.PURPLE), 1.0F));
    public static final DeferredWeapon FROST = PRESETS.registerWeapon("frost_katana", () -> katana(KLMovesets.FROST, KLMovesets.SHEATHED.get(Theme.FROST), 1.0F));
    public static final DeferredWeapon INFERNO = PRESETS.registerWeapon("inferno_katana", () -> katana(KLMovesets.INFERNO, KLMovesets.SHEATHED.get(Theme.INFERNO), 1.2F));
    public static final DeferredWeapon SILENT = PRESETS.registerWeapon("silent_katana", () -> katana(KLMovesets.SILENT, KLMovesets.SHEATHED.get(Theme.SILENT), 1.0F));
    public static final DeferredWeapon GRAVITY = PRESETS.registerWeapon("gravity_katana", () -> katana(KLMovesets.GRAVITY, KLMovesets.SHEATHED.get(Theme.GRAVITY), 1.0F));
    public static final DeferredWeapon TERRA = PRESETS.registerWeapon("terra_katana", () -> katana(KLMovesets.TERRA, KLMovesets.SHEATHED.get(Theme.TERRA), 1.4F));
    public static final DeferredWeapon DOMINION = PRESETS.registerWeapon("dominion_katana", () -> katana(KLMovesets.DOMINION, KLMovesets.SHEATHED.get(Theme.DOMINION), 1.0F));
    public static final DeferredWeapon WIND = PRESETS.registerWeapon("wind_katana", () -> katana(KLMovesets.WIND, KLMovesets.SHEATHED.get(Theme.WIND), 0.8F));
    public static final DeferredWeapon TIDE = PRESETS.registerWeapon("tide_katana", () -> katana(KLMovesets.TIDE, KLMovesets.SHEATHED.get(Theme.TIDE), 1.0F));
    public static final DeferredWeapon TITAN = PRESETS.registerWeapon("titan_katana", () -> katana(KLMovesets.TITAN, KLMovesets.SHEATHED.get(Theme.TITAN), 1.5F));
    public static final DeferredWeapon SHADOW = PRESETS.registerWeapon("shadow_katana", () -> katana(KLMovesets.SHADOW, KLMovesets.SHEATHED.get(Theme.SHADOW), 0.8F));
    public static final DeferredWeapon NATURE = PRESETS.registerWeapon("nature_katana", () -> katana(KLMovesets.NATURE, KLMovesets.SHEATHED.get(Theme.NATURE), 1.0F));
    public static final DeferredWeapon DRAGON = PRESETS.registerWeapon("dragon_katana", () -> katana(KLMovesets.DRAGON, KLMovesets.SHEATHED.get(Theme.DRAGON), 1.3F));
    public static final DeferredWeapon CRYSTAL = PRESETS.registerWeapon("crystal_katana", () -> katana(KLMovesets.CRYSTAL, KLMovesets.SHEATHED.get(Theme.CRYSTAL), 1.0F));
    public static final DeferredWeapon VENOM = PRESETS.registerWeapon("venom_katana", () -> katana(KLMovesets.VENOM, KLMovesets.SHEATHED.get(Theme.VENOM), 0.8F));
    public static final DeferredWeapon LUNAR = PRESETS.registerWeapon("lunar_katana", () -> katana(KLMovesets.LUNAR, KLMovesets.SHEATHED.get(Theme.LUNAR), 1.2F));
    public static final DeferredWeapon ATOMIC = PRESETS.registerWeapon("atomic_katana", () -> katana(KLMovesets.ATOMIC, KLMovesets.SHEATHED.get(Theme.ATOMIC), 1.2F));

    public static final DeferredWeapon SAKURA = PRESETS.registerWeapon("sakura_katana", () -> katana(KLMovesets.SAKURA, KLMovesets.SHEATHED.get(Theme.SAKURA), 0.8F));
    public static final DeferredWeapon BELL = PRESETS.registerWeapon("bell_katana", () -> katana(KLMovesets.BELL, KLMovesets.SHEATHED.get(Theme.BELL), 1.6F));
    public static final DeferredWeapon PHOENIX = PRESETS.registerWeapon("phoenix_katana", () -> katana(KLMovesets.PHOENIX, KLMovesets.SHEATHED.get(Theme.PHOENIX), 1.2F));
    public static final DeferredWeapon CHRONO = PRESETS.registerWeapon("chrono_katana", () -> katana(KLMovesets.CHRONO, KLMovesets.SHEATHED.get(Theme.CHRONO), 1.0F));
    public static final DeferredWeapon SUMI = PRESETS.registerWeapon("sumi_katana", () -> katana(KLMovesets.SUMI, KLMovesets.SHEATHED.get(Theme.SUMI), 0.9F));
    public static final DeferredWeapon ITO = PRESETS.registerWeapon("ito_katana", () -> katana(KLMovesets.ITO, KLMovesets.SHEATHED.get(Theme.ITO), 0.8F));
    public static final DeferredWeapon HOSHI = PRESETS.registerWeapon("hoshi_katana", () -> katana(KLMovesets.HOSHI, KLMovesets.SHEATHED.get(Theme.HOSHI), 1.2F));
    public static final DeferredWeapon HAGANE = PRESETS.registerWeapon("hagane_katana", () -> katana(KLMovesets.HAGANE, KLMovesets.SHEATHED.get(Theme.HAGANE), 0.6F));
    public static final DeferredWeapon AKATSUKI = PRESETS.registerWeapon("akatsuki_katana", () -> katana(KLMovesets.AKATSUKI, KLMovesets.SHEATHED.get(Theme.AKATSUKI), 1.3F));
    public static final DeferredWeapon YUKI = PRESETS.registerWeapon("yuki_katana", () -> katana(KLMovesets.YUKI, KLMovesets.SHEATHED.get(Theme.YUKI), 1.1F));
    public static final DeferredWeapon TENMA = PRESETS.registerWeapon("tenma_katana", () -> katana(KLMovesets.TENMA, KLMovesets.SHEATHED.get(Theme.TENMA), 1.6F));

    private static WeaponCapability.Builder katana(DeferredMoveset moveset, DeferredMoveset sheathed, float impact) {
        return WeaponCapability.builder()
            .category(CapabilityItem.WeaponCategories.UCHIGATANA)
            .hitSound(com.katanaslendarias.registry.KLSounds.HIT)
            .swingSound(com.katanaslendarias.registry.KLSounds.SWING)
            .collider(ColliderPreset.UCHIGATANA)
            .hitParticle(KLParticles.HIT)
            .canBePlacedOffhand(false)
            .reach(0.4F)
            .setTierValues(12.0, 0.0, impact, 0.0)
            .addMoveset(CapabilityItem.Styles.TWO_HAND, moveset)
            .addMoveset(CapabilityItem.Styles.SHEATH, sheathed)
            .addMoveset(CapabilityItem.Styles.OCHS, KLMovesets.LOW.get(moveset))
            .addMoveset(CapabilityItem.Styles.RANGED, KLMovesets.HEAVY.get(moveset))
            .addConditionals(SHEATHED, LOW, BACK, EpicFightProviderConditionals.DEFAULT_2H_WIELD_STYLE);
    }

    private KLWeapons() {
    }
}
