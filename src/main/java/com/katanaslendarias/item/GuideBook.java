package com.katanaslendarias.item;

import com.katanaslendarias.KatanasLendarias;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Every player gets a guide book the first time they join a world. */
@EventBusSubscriber(modid = KatanasLendarias.MODID)
public final class GuideBook {
    private static final String GIVEN = "katanaslendarias_book_v10";

    /** how each katana is forged: tier 1 crafting, tier 2 upgrade of a tier-1 katana, tier 3 upgrade of a tier-2 katana */
    private record Recipe(Theme theme, int tier, Theme base, String[] vanilla, String vanguard) {
    }

    private static final Recipe[] RECIPES = {
        new Recipe(Theme.STORM, 1, null, new String[] {"lightning_rod", "heart_of_the_sea", "copper_block", "breeze_rod"}, null),
        new Recipe(Theme.FROST, 1, null, new String[] {"blue_ice", "diamond_block", "packed_ice", "breeze_rod"}, null),
        new Recipe(Theme.INFERNO, 1, null, new String[] {"magma_block", "diamond_block", "ghast_tear", "blaze_rod"}, null),
        new Recipe(Theme.WIND, 1, null, new String[] {"wind_charge", "diamond_block", "phantom_membrane", "breeze_rod"}, null),
        new Recipe(Theme.TIDE, 1, null, new String[] {"sea_lantern", "heart_of_the_sea", "nautilus_shell", "breeze_rod"}, null),
        new Recipe(Theme.NATURE, 1, null, new String[] {"flowering_azalea", "diamond_block", "golden_apple", "blaze_rod"}, null),
        new Recipe(Theme.CRYSTAL, 1, null, new String[] {"amethyst_cluster", "diamond_block", "amethyst_block", "blaze_rod"}, null),
        new Recipe(Theme.CRIMSON, 2, Theme.INFERNO, new String[] {"netherite_block"}, "vanguard:captured_soul"),
        new Recipe(Theme.TERRA, 2, Theme.STORM, new String[] {"heavy_core"}, "vanguard:celestite_block"),
        new Recipe(Theme.TITAN, 2, Theme.WIND, new String[] {"ominous_trial_key"}, "vanguard:astralite_block"),
        new Recipe(Theme.DOMINION, 2, Theme.TIDE, new String[] {"lodestone"}, "vanguard:golden_tribute"),
        new Recipe(Theme.SILENT, 2, Theme.FROST, new String[] {"recovery_compass"}, "vanguard:astral_key"),
        new Recipe(Theme.SHADOW, 2, Theme.NATURE, new String[] {"sculk_catalyst"}, "vanguard:fallen_mage_cloak"),
        new Recipe(Theme.VENOM, 2, Theme.CRYSTAL, new String[] {"wither_rose"}, "vanguard:astralite_apple"),
        new Recipe(Theme.AURUM, 3, Theme.SILENT, new String[] {"enchanted_golden_apple"}, "vanguard:eye_of_midas"),
        new Recipe(Theme.VOID, 3, Theme.CRIMSON, new String[] {"dragon_head"}, "vanguard:mini_galaxy"),
        new Recipe(Theme.PURPLE, 3, Theme.DOMINION, new String[] {"nether_star"}, "vanguard:star_spoils"),
        new Recipe(Theme.ATOMIC, 3, Theme.TITAN, new String[] {"beacon"}, "vanguard:midas_crown"),
        new Recipe(Theme.GRAVITY, 3, Theme.TERRA, new String[] {"end_crystal"}, "vanguard:corrupted_singularity"),
        new Recipe(Theme.DRAGON, 3, Theme.SHADOW, new String[] {"dragon_egg"}, "vanguard:fallen_mage_staff"),
        new Recipe(Theme.LUNAR, 3, Theme.VENOM, new String[] {"elytra"}, "vanguard:cosmic_staff"),
        new Recipe(Theme.SAKURA, 1, null, new String[] {"cherry_sapling", "diamond_block", "pink_petals", "breeze_rod"}, null),
        new Recipe(Theme.BELL, 2, Theme.SAKURA, new String[] {"bell"}, "vanguard:golden_tribute"),
        new Recipe(Theme.PHOENIX, 3, Theme.BELL, new String[] {"totem_of_undying"}, "vanguard:star_spoils"),
        new Recipe(Theme.CHRONO, 3, Theme.BELL, new String[] {"clock"}, "vanguard:mini_galaxy"),
        new Recipe(Theme.SUMI, 1, null, new String[] {"glow_ink_sac", "diamond_block", "ink_sac", "breeze_rod"}, null),
        new Recipe(Theme.ITO, 2, Theme.SUMI, new String[] {"cobweb"}, "vanguard:captured_soul"),
        new Recipe(Theme.HOSHI, 3, Theme.ITO, new String[] {"spyglass"}, "vanguard:cosmic_staff"),
    };

    private GuideBook() {
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Player p = event.getEntity();
        CompoundTag keep = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (keep.getBoolean(GIVEN)) {
            return;
        }
        keep.putBoolean(GIVEN, true);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, keep);
        ItemStack book = create(ModList.get().isLoaded("vanguard"));
        if (!p.getInventory().add(book)) {
            p.drop(book, false);
        }
    }

    private static MutableComponent t(String s) {
        return Component.literal(s);
    }

    private static Component name(Item item) {
        return Component.translatable(item.getDescriptionId());
    }

    private static Component item(String id) {
        ResourceLocation rl = ResourceLocation.parse(id.contains(":") ? id : "minecraft:" + id);
        return BuiltInRegistries.ITEM.containsKey(rl) ? name(BuiltInRegistries.ITEM.get(rl)) : t(id);
    }

    public static ItemStack create(boolean vanguard) {
        List<Filterable<Component>> pages = new ArrayList<>();
        pages.add(Filterable.passThrough(t("§l§6Tsukikage§r\n§oKatanas Lendárias§r\n\n")
            .append(t("Cada katana tem seus próprios combos, habilidade inata, poderes e ultimate.\n\n"))
            .append(t("Quanto mais forte, mais difícil de forjar: §2★§r se cria na bancada, §6★★§r evolui de uma ★, §5★★★§r evolui de uma ★★."))));
        pages.add(Filterable.passThrough(t("§lControles§r\n\n§2X§r  Dash\n§2B§r  Poder 1\n§2N§r  Poder 2\n§2M§r  Poder 3 (Andarilho)\n§2V§r  Ultimate\n§2Segurar clique§r  Habilidade inata\n§2Botão do meio§r  Marcar inimigo\n\nO jogo fica sempre em 3ª pessoa.\n\n")
            .append(t("Na ultimate você sobe no ar e tem 8s para escolher o alvo: §2clique esquerdo§r solta. Sem dano de queda."))));
        pages.add(Filterable.passThrough(t("§l§7Katana do Andarilho§r\n§2★§r  10 de dano\n\n§lBancada§r (diagonal)\n2 Lingotes de Ferro e 1 Graveto\n\nClique com ela num §lAmolador§r: +1 de afiação, até 25 (§l50 de dano§r).")));
        pages.add(Filterable.passThrough(t("§l§7Amoladores§r\n\n§7Pedra§r 1-5 (sílex)\n§fFerro§r 6-10 (ferro)\n§8Tamahagane§r 11-15 (tamahagane)\n§bDiamante§r 16-20 (diamante)\n§cHihiirokane§r 21-25 (hihiirokane)\n\nGasta 1 material por afiação.\nReceita: 3 do material, 2 gravetos e o amolador anterior.")));
        pages.add(Filterable.passThrough(t("§l§6Técnicas§r\n\nA Katana do Andarilho guarda §l4 técnicas§r, de §lPergaminhos§r (junte na bancada):\n§2B§r básica (★-★★)\n§2N§r e §2M§r intermediárias (★★★-★★★★)\n§2V§r ultimate (★★★★★, usa a carga)\n\nUma técnica só troca por outra de tantas estrelas ou mais.")));
        pages.add(Filterable.passThrough(t("§l§6Técnicas por nível§r\n\n§2★§r Iaijutsu, Lâmina de Vento, Corte da Andorinha, Racha-Elmo\n§6★★§r Corte Flamejante, Passo das Sombras, Tempestade de Pétalas, Lâmina de Gelo\n§d★★★§r Fúria do Trovão, Chuva de Espadas, Corrente Relâmpago, Clones de Sombra")));
        pages.add(Filterable.passThrough(t("§l§6Técnicas por nível§r\n\n§c★★★★§r Ciclone de Aço, Lua Crescente, Cem Cortes, Anéis da Lua\n§b★★★★★§r Espectro Gigante, Juízo Celestial, Dez Mil Lâminas, Ira do Dragão")));
        pages.add(Filterable.passThrough(t("§l§4Templos Antigos§r\n\nCada terra tem §lum só§r templo, enorme, no coração dela, com uma escadaria até o portão. Quatro andares: servos nos dois primeiros, os baús bons no §lpenúltimo§r e o §4senhor§r no salão do topo, com os melhores baús.")));
        pages.add(Filterable.passThrough(t("§l§6Templos Menores§r\n\nEspalhados pelas terras, com um §6guardião§r da terra no pátio e um pequeno santuário. Os baús deles são simples.\n\n§l§4Senhores mais fortes§r\nO senhor deixa o §lSelo§r dele ao cair. Quebre no chão e ele volta §lmais forte§r a cada vez.")));
        pages.add(Filterable.passThrough(t("§l§7Minérios§r\n\n§8Satetsu§r (areia de ferro): comum; derrete em §lTamahagane§r.\n\n§cHihiirokane§r: raro, bem fundo, brilha vermelho; derrete em lingote.\n\nOs dois aparecem mais nas terras dos templos.")));
        pages.add(Filterable.passThrough(t("§l§4Terras e Senhores§r\n\nTerras enormes e distantes:\n§dCerejeiras§r Kagemaru\n§bNeve Eterna§r Yukihime\n§5Bambuzal das Sombras§r Hanzo\n§3Floresta do Dragão§r Ryuo\n§6Terras Vulcânicas§r Suzaku\n\nCada senhor deixa a própria espada.")));
        pages.add(Filterable.passThrough(t("§l§5Terra do Rei Demônio§r\n\nUm só templo no mundo. Cinco guardiões, muitos servos e, no topo do pagode, §5Shuten§r, em quatro fases.\n\n→ §5Tenma§r §c★★★★§r\n\nO §5Coração do Rei Demônio§r, usado no chão, traz Shuten de volta.")));
        pages.add(Filterable.passThrough(t("§l§4Kagemaru§r\n§oo Shogun Caído§r\n\nQuebre o §4Selo do Shogun Caído§r no chão e ele volta. São três fases: lâminas que chovem do céu, um espectro gigante e, no fim, a Lua de Sangue.\n\nDerrotado, deixa §52 Núcleos Lendários§r e o selo de volta.")));
        pages.add(Filterable.passThrough(t("§l§4Selo do Shogun Caído§r\n\nBancada:\ncantos: Fragmento de Netherite\nem cima e embaixo: Crânio de Esqueleto Wither\nlados: Bloco de Ouro\ncentro: Olho do Fim")));
        pages.add(Filterable.passThrough(t("§l§5Núcleo Lendário§r\n\nNecessário para as katanas ★★★.\n\nBancada:\ncantos: Lingote de Netherite\nlados: Bloco de Diamante\ncentro: Estrela do Nether")));
        // the katanas, from one star to three
        java.util.List<Recipe> sorted = new java.util.ArrayList<>(java.util.List.of(RECIPES));
        sorted.sort(java.util.Comparator.comparingInt(Recipe::tier));
        for (Recipe r : sorted) {
            String key = r.theme().item().getDescriptionId();
            String stars = r.tier() == 1 ? "§2★" : r.tier() == 2 ? "§6★★" : "§5★★★";
            MutableComponent page = Component.empty().append(Component.translatable(key).withStyle(st -> st.withBold(true)))
                .append(t("\n" + stars + "§r  Ultimate: ")).append(Component.translatable(key + ".ult")).append(t("\n\n"));
            if (r.tier() == 1) {
                page.append(t("§lBancada§r\nponta: ")).append(item(r.vanilla()[0])).append(t("\ncentro: "))
                    .append(vanguard ? item("vanguard:celestite_ingot") : item(r.vanilla()[1])).append(t("\n4x em volta: "))
                    .append(vanguard ? item("vanguard:astralite_ingot") : item(r.vanilla()[2])).append(t("\ncabo: "))
                    .append(vanguard ? item("vanguard:astralite_rod") : item(r.vanilla()[3]));
            } else if (vanguard) {
                page.append(t("§lForja Astral§r\nbase: ")).append(name(r.base().item())).append(t("\n+ "))
                    .append(r.tier() == 3 ? Component.translatable("item.katanaslendarias.legendary_core") : item("vanguard:astralite_rod"))
                    .append(t("\ncatalisador: ")).append(item(r.vanguard()));
            } else {
                page.append(t("§lMesa de Ferraria§r\nmolde: "))
                    .append(r.tier() == 3 ? Component.translatable("item.katanaslendarias.legendary_core") : item("netherite_upgrade_smithing_template"))
                    .append(t("\nbase: ")).append(name(r.base().item())).append(t("\n+ ")).append(item(r.vanilla()[0]));
            }
            pages.add(Filterable.passThrough(page));
        }
        pages.add(Filterable.passThrough(t("§l§4Espadas dos chefes§r\n\nNão se forjam: só caem do senhor do templo.\n\n§5★★★§r Akatsuki (Kagemaru)\n§5★★★§r Yukikaze (Yukihime)\n§c★★★★§r Tenma (Shuten)")));
        pages.add(Filterable.passThrough(t("§l§6Armaduras§r\n\nVista as 4 peças para ter os poderes.\n\n§2Z H J I K§r  Poderes 1 a 5\n\n§2★§r 2 poderes\n§6★★§r 3 poderes\n§5★★★§r 4 poderes\n§c★★★★§r 5 poderes\n\nCada poder tem a própria recarga: quanto mais forte, mais demora.")));
        pages.add(Filterable.passThrough(t("§l§6Forjar armaduras§r\n\n§2★§r Bancada: peça de diamante no meio e os materiais em volta.\n\n§6★★§r Ferraria: molde de netherite + peça ★ + material.\n\n§5★★★§r Ferraria: Núcleo Lendário + peça ★★ + material.")));
        String[][] mats = {{"phantom_membrane", "feather"}, {"ender_pearl", "iron_ingot"}, {"turtle_scute", "leather"}, {"wither_skeleton_skull"}, {"netherite_ingot"}, {"echo_shard"}, {"dragon_breath"}, {"end_crystal"}, {"netherite_block"},
            {"bone_block", "leather"}, {"lightning_rod"}, {"totem_of_undying"}, {"katanaslendarias:tamahagane_ingot", "minecraft:iron_block"}, {"katanaslendarias:tamahagane_block"},
            {"diamond_block"}, {"katanaslendarias:hihiirokane_block"}};
        com.katanaslendarias.armor.ArmorSet[] base = {null, null, null, com.katanaslendarias.armor.ArmorSet.TSUBAME, com.katanaslendarias.armor.ArmorSet.KAME, com.katanaslendarias.armor.ArmorSet.KIRI,
            com.katanaslendarias.armor.ArmorSet.TENGU, com.katanaslendarias.armor.ArmorSet.KITSUNE, com.katanaslendarias.armor.ArmorSet.ONI, null, com.katanaslendarias.armor.ArmorSet.OKAMI, com.katanaslendarias.armor.ArmorSet.RAIJIN, null,
            com.katanaslendarias.armor.ArmorSet.TATE, com.katanaslendarias.armor.ArmorSet.TETSU, com.katanaslendarias.armor.ArmorSet.KONGO};
        for (com.katanaslendarias.armor.ArmorSet a : com.katanaslendarias.armor.ArmorSet.values()) {
            String key = "armor.katanaslendarias." + a.id(), stars = a.tier == 1 ? "§2★" : a.tier == 2 ? "§6★★" : a.tier == 3 ? "§5★★★" : "§c★★★★";
            MutableComponent page = Component.empty().append(Component.translatable(key).withStyle(st -> st.withBold(true))).append(t("\n" + stars + "§r\n"));
            for (int i = 0; i < a.powers(); i++) {
                page.append(Component.keybind("key.katanaslendarias.armor_" + (char) ('a' + i)).withStyle(net.minecraft.ChatFormatting.DARK_GREEN)).append(t(" ")).append(Component.translatable(key + ".power" + i)).append(t(" §8" + String.format(java.util.Locale.ROOT, "%.1f", a.cooldown[i] / 20.0F).replace(".0", "") + "s§r\n"));
            }
            page.append(t("\n"));
            int n = a.ordinal();
            if (base[n] == null) {
                page.append(t("4x ")).append(item(mats[n][0])).append(t("\n4x ")).append(item(mats[n][1]));
            } else {
                page.append(t("base: ")).append(Component.translatable("armor.katanaslendarias." + base[n].id())).append(t("\n+ ")).append(item(mats[n][0]));
            }
            pages.add(Filterable.passThrough(page));
        }
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Tsukikage"), "Ferreiro Lendário", 0, pages, true));
        return book;
    }
}
