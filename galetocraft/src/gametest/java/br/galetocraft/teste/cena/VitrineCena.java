package br.galetocraft.teste.cena;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Vitrine: as fotos que vão para a página e para o README. Cada Mestre no cenário do seu elemento, de frente e de costas, e o povo das vilas numa rua. */
public final class VitrineCena implements CenaNoJogo {
	private static final Map<String, Vitrines.Cenario> CENARIOS = Map.of(
			"braseiro", new Vitrines.Cenario("13200", p -> {
				p.caixa(-13, -1, -3, 13, -1, 18, "blackstone", "blackstone", "smooth_basalt", "basalt", "blackstone", "magma_block", "gravel");
				p.morro(10, 16, 5.5, y -> p.sorte("blackstone", "basalt", "smooth_basalt", "blackstone", "netherrack", y < 2 ? "magma_block" : "blackstone"));
				for (int x : new int[] { -6, -2, 3, 7 }) {
					p.caixa(x, 0, 9, x, 1 + p.r.nextInt(3), 9, "basalt");
					p.por(x + 1, 0, 9, "netherrack");
					p.por(x + 1, 1, 9, "fire");
				}
				p.por(-4, 0, 7, "campfire[lit=true]");
				p.por(4, 0, 7, "campfire[lit=true]");
			}), "mare", new Vitrines.Cenario("1200", p -> {
				p.caixa(-13, -1, -3, 13, -1, 18, "sand");
				p.caixa(-13, -2, 10, 13, -2, 18, "sand", "prismarine", "sand", "tube_coral_block");
				p.caixa(-13, -1, 10, 13, -1, 18, "water");
				p.morro(17, 19, 2, y -> p.sorte("prismarine", "stone", "prismarine_bricks", "stone"));
				for (int[] k : new int[][] { { -6, 10, 6 }, { 7, 12, 7 } }) {
					p.caixa(k[0], -1, k[1], k[0], k[2] - 1, k[1], "jungle_log");
					for (int[] f : new int[][] { { 0, 0 }, { 1, 0 }, { 2, 0 }, { -1, 0 }, { -2, 0 }, { 0, 1 }, { 0, 2 }, { 0, -1 }, { 0, -2 } })
						p.por(k[0] + f[0], k[2] - (Math.abs(f[0] + f[1]) > 1 ? 1 : 0), k[1] + f[1], "jungle_leaves[persistent=true]");
				}
				p.por(-4, 0, 9, "fire_coral_block");
				p.por(4, 0, 9, "sea_lantern");
				p.por(5, 0, 9, "prismarine");
				p.por(-3, 0, 9, "sea_pickle[pickles=3,waterlogged=false]");
			}), "verdejar", new Vitrines.Cenario("4000", p -> {
				p.caixa(-13, -1, -3, 13, -1, 18, "moss_block", "podzol", "rooted_dirt", "podzol", "moss_block");
				p.morro(14, 18, 1.2, y -> p.sorte("moss_block", "rooted_dirt"));
				p.caixa(-1, 0, 11, 0, 9, 12, "oak_wood", "oak_wood", "dark_oak_wood");
				for (int[] g : new int[][] { { -2, 11 }, { 1, 11 }, { -1, 10 }, { 0, 13 } })
					p.caixa(g[0], 0, g[1], g[0], p.r.nextInt(2), g[1], "oak_wood");
				for (int x = -10; x <= 10; x++)
					for (int z = 8; z <= 16; z++)
						for (int y = 5; y <= 9; y++)
							if (p.r.nextInt(6) > 0 && Math.hypot(x, z - 12) < 10.5 - (y - 5))
								p.por(x, y, z, p.sorte("cherry_leaves[persistent=true]", "flowering_azalea_leaves[persistent=true]", "cherry_leaves[persistent=true]"));
				for (int x = -9; x <= 9; x++)
					if (Math.abs(x) > 1 && p.r.nextInt(3) > 0)
						p.por(x, 0, 9, p.sorte("azure_bluet", "poppy", "pink_tulip", "orange_tulip", "oxeye_daisy", "fern"));
			}), "cascalho", new Vitrines.Cenario("9800", p -> {
				p.caixa(-13, -1, -3, 13, -1, 18, "coarse_dirt", "gravel", "packed_mud", "tuff");
				final String[] faixas = { "brown_terracotta", "terracotta", "orange_terracotta", "terracotta", "yellow_terracotta", "white_terracotta", "terracotta", "red_terracotta", "terracotta" };
				p.morro(9, 16, 7, y -> p.r.nextInt(16) == 0 ? p.sorte("raw_copper_block", "emerald_ore", "gold_ore", "amethyst_block") : faixas[Math.min(y, faixas.length - 1)]);
				p.por(-3, 0, 8, "amethyst_cluster[facing=up]");
				p.por(-4, 0, 8, "large_amethyst_bud[facing=up]");
				p.por(3, 0, 8, "lantern");
				p.por(5, 0, 8, "pointed_dripstone[vertical_direction=up,thickness=tip]");
			}), "ventania", new Vitrines.Cenario("2500", p -> {
				p.caixa(-13, -1, -3, 13, -1, 18, "snow_block", "calcite", "snow_block", "white_concrete_powder");
				p.morro(11, 17, 6, y -> p.sorte("snow_block", "packed_ice", "calcite", "snow_block", "blue_ice"));
				for (int x : new int[] { -7, -3, 3, 7 }) {
					p.caixa(x, 0, 9, x, 4, 9, "birch_fence");
					p.por(x, 5, 9, "lightning_rod");
					for (int i = 1; i <= 2; i++)
						p.por(x + i, 4, 9, p.sorte("white_wool", "light_blue_wool", "cyan_wool"));
				}
				for (int[] n : new int[][] { { -9, 7, 13 }, { 0, 9, 15 }, { 8, 8, 13 } })
					p.caixa(n[0] - 2, n[1], n[2], n[0] + 2, n[1], n[2] + 1, "white_stained_glass", "white_wool");
			}), "faisca", new Vitrines.Cenario("18000", p -> {
				p.caixa(-13, -1, -3, 13, -1, 18, "polished_deepslate", "deepslate_tiles", "cut_copper", "polished_deepslate");
				for (int x = -12; x <= 12; x++) {
					final int h = 3 + p.r.nextInt(3);
					p.caixa(x, 0, 11, x, h, 13, "deepslate_bricks", "deepslate_bricks", "copper_block", "exposed_copper", "deepslate_tiles");
					if (x % 4 == 0) {
						p.caixa(x, 0, 10, x, h + 1, 10, "copper_block", "cut_copper");
						p.por(x, 2, 10, "copper_bulb[lit=true]");
						p.por(x, h + 2, 10, "lightning_rod");
					} else if (x % 2 == 0)
						p.por(x, 2, 10, "redstone_lamp[lit=true]");
				}
				p.por(-3, 0, 8, "sea_lantern");
				p.por(3, 0, 8, "sea_lantern");
				p.por(-3, 1, 8, "iron_bars");
				p.por(3, 1, 8, "iron_bars");
				for (int x : new int[] { -5, 5 }) // a luz da frente, fora da foto
					p.por(x, 0, 2, "sea_lantern");
			}), "terreiro", new Vitrines.Cenario("11600", p -> {
				p.caixa(-13, -1, -3, 13, -1, 18, "coarse_dirt", "dirt_path", "dirt_path", "packed_mud");
				p.caixa(-3, 0, 12, 7, 4, 12, "white_terracotta");
				p.caixa(-3, 0, 12, 7, 0, 12, "blue_terracotta");
				for (int i = 0; i < 3; i++)
					p.caixa(-4, 5 + i, 11 + i, 8, 5 + i, 11 + i, "brick_stairs[facing=south]");
				p.por(2, 0, 11, "oak_door[facing=north,half=lower]");
				p.por(2, 1, 11, "oak_door[facing=north,half=upper]");
				for (int x : new int[] { -1, 5 }) {
					p.por(x, 2, 12, "light_blue_stained_glass");
					p.por(x - 1, 2, 11, "warped_trapdoor[facing=north,open=true]");
					p.por(x + 1, 2, 11, "warped_trapdoor[facing=north,open=true]");
				}
				for (int x = -11; x <= -5; x++)
					for (int y = 0; y < 3 - Math.abs(x + 8) / 2; y++)
						p.por(x, y, 11, "hay_block[axis=" + p.sorte("x", "z") + "]");
				p.caixa(9, 0, 11, 13, 0, 11, "oak_fence[east=true,west=true]");
				for (int x : new int[] { 9, 11, 13 }) {
					p.por(x, 0, 12, "sunflower[half=lower]");
					p.por(x, 1, 12, "sunflower[half=upper]");
				}
				p.por(-4, 0, 9, "lantern");
				p.por(4, 0, 9, "barrel[facing=up]");
				p.por(4, 1, 9, "lantern");
			}));

	/** A rua da vila: três fachadas coloridas, calçada de pedra e vasos. */
	static void rua(Pincel p) {
		p.caixa(-13, -1, -3, 13, -1, 9, "stone_bricks", "stone_bricks", "cobblestone", "mossy_stone_bricks", "andesite");
		p.caixa(-13, -1, 10, 13, -1, 18, "smooth_stone");
		final String[] cores = { "yellow_terracotta", "light_blue_terracotta", "white_terracotta", "pink_terracotta", "lime_terracotta" };
		final String[] portas = { "warped", "oak", "crimson", "dark_oak", "mangrove" };
		for (int c = 0; c < 5; c++) {
			final int x = -13 + c * 6 - 2;
			p.caixa(x, 0, 11, x + 5, 4 + c % 2, 11, cores[c]);
			p.caixa(x, 0, 11, x + 5, 0, 11, "stone_bricks");
			p.caixa(x, 5 + c % 2, 11, x + 5, 5 + c % 2, 11, "smooth_quartz");
			p.por(x + 1, 0, 11, portas[c] + "_door[facing=north,half=lower]");
			p.por(x + 1, 1, 11, portas[c] + "_door[facing=north,half=upper]");
			p.por(x + 3, 2, 11, "glass");
			p.por(x + 4, 2, 11, "glass");
			p.por(x + 2, 2, 10, portas[c] + "_trapdoor[facing=north,open=true]");
			p.por(x + 5, 2, 10, portas[c] + "_trapdoor[facing=north,open=true]");
			p.por(x + 3, 1, 10, p.sorte("potted_poppy", "potted_cornflower", "potted_orange_tulip"));
			p.por(x + 3, 0, 10, "barrel[facing=up]");
			p.por(x + 1, 3, 10, "wall_torch[facing=north]");
		}
	}

	private static final String[] ESPECIAIS = { "sereno", "toca", "molhada", "chumbo", "vento", "figurinha", "pintada", "teimosa", "primeira", "cafune", "mestra" };

	/** As penas em volume, de perto: os cinco níveis da Pena de Captura (modelos só do teste, um por nível) e as onze especiais. */
	private static void penas(Palco palco) {
		final Vitrines.Cenario parede = new Vitrines.Cenario("6000", p -> {
			p.caixa(-13, -1, -3, 13, -1, 18, "spruce_planks");
			p.caixa(-13, 0, 8, 13, 9, 8, "stripped_dark_oak_log[axis=y]");
			for (int x = -9; x <= 9; x += 3)
				p.caixa(x, 0, 7, x, 9, 7, "dark_oak_log");
			p.caixa(-13, 0, 7, 13, 0, 7, "dark_oak_log[axis=x]");
			for (int x = -6; x <= 6; x += 2)
				for (int y = 1; y <= 5; y += 2)
					p.por(x, y, 4, "light[level=13]");
		});
		Vitrines.montar(palco, parede);
		for (int n = 1; n <= 5; n++)
			palco.comando(Vitrines.mostra("minecraft:feather", "\"minecraft:item_model\":\"galetocraft_teste:pena_" + n + "\"", (3 - n) * 1.25, 1.6, 6, 1.35, (n - 3) * 9));
		Vitrines.olhar(palco, new Vec3(0, Vitrines.CHAO + 1.6, 6), 5.2, 0, 0.2);
		palco.esperar(30);
		palco.foto("penas_captura");
		Vitrines.montar(palco, parede);
		for (int i = 0; i < ESPECIAIS.length; i++) {
			final boolean cima = i < 6;
			palco.comando(Vitrines.mostra("galetocraft:pena_" + ESPECIAIS[i], "", (cima ? 2.5 - i : 2 - (i - 6)) * 1.15, cima ? 2.45 : 1.15, 6, 1.15, (cima ? i - 2.5 : i - 8) * 6));
		}
		Vitrines.olhar(palco, new Vec3(0, Vitrines.CHAO + 1.8, 6), 5.4, 0, 0.1);
		palco.esperar(30);
		palco.foto("penas_especiais");
	}

	@Override
	public void rodar(Palco palco) {
		final List<String> todos = Aprendizado.get().mestres().stream().map(Aprendizado.Mestre::slug).toList();
		palco.conferirIgual(CENARIOS.keySet(), java.util.Set.copyOf(todos), "cada Mestre tem o seu cenário");
		palco.limpar();
		palco.comando("gamemode spectator @p");
		final int campo = palco.noCliente(mc -> mc.options.fov().get());
		palco.fazerNoCliente(mc -> {
			mc.options.hideGui = true;
			mc.options.fov().set(40);
		});
		for (String slug : todos) {
			Vitrines.montar(palco, CENARIOS.get(slug));
			palco.fazerNoServidor(j -> {
				Vitrines.mestre((ServerLevel) j.level(), slug, new Vec3(1.2, Vitrines.CHAO, 6), 166);
				Vitrines.mestre((ServerLevel) j.level(), slug, new Vec3(-1.2, Vitrines.CHAO, 6), 24);
			});
			Vitrines.olhar(palco, new Vec3(0, Vitrines.CHAO + 1.25, 6), 4.4, 0, 0.3);
			palco.esperar(40);
			palco.foto("mestre_" + slug);
		}
		final Vitrines.Cenario rua = new Vitrines.Cenario("1800", VitrineCena::rua);
		Vitrines.montar(palco, rua);
		record Quem(Oficio oficio, int corpo) {}
		final List<List<Quem>> fotos = new ArrayList<>();
		for (List<Oficio> f : List.of(List.of(Oficio.BODEGA, Oficio.QUITUTES, Oficio.BOTEQUIM), List.of(Oficio.RACAO, Oficio.RAIZES, Oficio.BENZEDEIRA),
				List.of(Oficio.FERRARIA, Oficio.OLARIA, Oficio.GARIMPO), List.of(Oficio.ARMARINHO, Oficio.BARBEARIA, Oficio.CORDEL), List.of(Oficio.MASCATE, Oficio.REGATAO)))
			fotos.add(f.stream().flatMap(o -> IntStream.range(0, o.corpos).mapToObj(c -> new Quem(o, c))).toList());
		for (int c = 0; c < Oficio.MORADOR.corpos; c += 6) // quem mora é muita gente: seis por foto
			fotos.add(IntStream.range(c, c + 6).mapToObj(i -> new Quem(Oficio.MORADOR, i)).toList());
		for (int f = 0; f < fotos.size(); f++) {
			palco.semNinguem();
			final List<PovoEntity> gente = new ArrayList<>();
			final List<Quem> quem = fotos.get(f);
			palco.fazerNoServidor(j -> {
				for (int i = 0; i < quem.size(); i++) {
					final double x = (quem.size() - 1) * 0.65 - i * 1.3;
					gente.add(Vitrines.gente((ServerLevel) j.level(), quem.get(i).oficio, quem.get(i).corpo, new Vec3(x, Vitrines.CHAO, 6 + (i % 2) * 0.55), 180 + (float) x * 4));
				}
			});
			palco.conferir(!gente.isEmpty(), "a foto " + f + " tem gente");
			Vitrines.olhar(palco, new Vec3(0, Vitrines.CHAO + 1.25, 6), 1.2 + gente.size() * 1.05, 0, 0.25);
			palco.esperar(30);
			palco.foto("povo_" + f);
		}
		penas(palco);
		Vitrines.montar(palco, null);
		palco.fazerNoCliente(mc -> {
			mc.options.hideGui = false;
			mc.options.fov().set(campo);
		});
		palco.semNinguem();
		palco.limpar();
	}
}
