package br.galetocraft.teste.cena;

import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoEntity;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** As vinte ideias da página, montadas como cenário com as peças que o mod já tem. São fotografias: nada disto está programado. */
public final class VitrineIdeiasCena implements CenaNoJogo {
	private record Foto(String nome, Vitrines.Cenario cenario, Consumer<ServerLevel> quem, List<String> comandos, Vec3 alvo, double longe, double angulo, double acima) {}

	private static Vec3 em(double x, double y, double z) {
		return new Vec3(x, Vitrines.CHAO + y, z);
	}

	private static String mostra(String item, double x, double y, double z, double tam, double giro) {
		return Vitrines.mostra(item, "", x, y, z, tam, giro);
	}

	/** Alguém no lombo do galeto: sentado (o assento da pose fica 0,45 bloco acima dos pés) onde o jogador sentaria. */
	private static void montado(ServerLevel m, String especie, Oficio quem, int corpo, Vec3 onde, float giro) {
		Vitrines.galeto(m, especie, onde, giro, 1).tocar("walk");
		Vitrines.gente(m, quem, corpo, onde.add(br.galetocraft.casa.Montaria.assento(especie, giro)).add(0, -0.45, 0), giro).sentar(true);
	}

	private static void chao(Pincel p, String... blocos) {
		p.caixa(-15, -1, -3, 15, -1, 20, blocos);
	}

	/** Uma árvore simples, para o fundo não ser só céu. */
	private static void arvore(Pincel p, int x, int z, int alto, String tronco, String folha) {
		for (int dx = -2; dx <= 2; dx++)
			for (int dz = -2; dz <= 2; dz++)
				for (int y = alto - 2; y <= alto + 1; y++)
					if (Math.abs(dx) + Math.abs(dz) + Math.max(0, y - alto) * 2 <= 3)
						p.por(x + dx, y, z + dz, folha + "[persistent=true]");
		p.caixa(x, 0, z, x, alto - 1, z, tronco);
	}

	/** Luz que não aparece na foto: nível e, depois, x, y, z de cada ponto. */
	private static void luz(Pincel p, int nivel, int... pontos) {
		for (int i = 0; i < pontos.length; i += 3)
			p.por(pontos[i], pontos[i + 1], pontos[i + 2], "light[level=" + nivel + "]");
	}

	private static final String CAMPO = "grass_block";

	private static List<Foto> fotos() {
		return List.of(
				new Foto("mutirao", new Vitrines.Cenario("3000", p -> {
					chao(p, CAMPO);
					p.caixa(-3, -1, -3, 3, -1, 20, "dirt_path", "dirt_path", "coarse_dirt");
					for (int x : new int[] { -9, -6, 7, 10 })
						arvore(p, x, 14 + Math.abs(x) % 3, 5, "oak_log", "oak_leaves");
					for (int x : new int[] { -4, 4 }) {
						p.caixa(x, 0, 11, x, 4, 11, "stripped_oak_log");
						p.por(x, 3, 10, "lantern[hanging=false]");
					}
					p.caixa(-4, 5, 11, 4, 5, 11, "stripped_oak_log[axis=x]");
					p.por(0, 4, 11, "bell[attachment=ceiling]");
				}), m -> {
					Vitrines.galeto(m, "castoroco", em(0, 0, 8), 205, 2.1).setDormindo(true);
					Vitrines.gente(m, Oficio.RACAO, 0, em(3, 0, 6.2), 100).trabalhar(true);
					Vitrines.gente(m, Oficio.QUITUTES, 0, em(-2.9, 0, 6.4), 250).acenar(true);
					Vitrines.gente(m, Oficio.MORADOR, 4, em(-1.9, 0, 5.2), 215);
					Vitrines.gente(m, Oficio.MORADOR, 1, em(2.6, 0, 10), 60).acenar(true);
				}, List.of(), em(0, 1.4, 7.5), 7.6, 0, 0.9),
				new Foto("insone", new Vitrines.Cenario("18000", VitrineCena::rua), m -> {
					Vitrines.galeto(m, "frankoco", em(0.4, 0, 6.5), 168, 1.35);
					Vitrines.gente(m, Oficio.MORADOR, 3, em(-3.2, 0, 8.6), 210);
					Vitrines.gente(m, Oficio.MORADOR, 2, em(3.9, 0, 8.4), 140);
				}, List.of(), em(0.2, 1.7, 6.5), 6.2, 0, 0.1),
				new Foto("donos", new Vitrines.Cenario("13300", p -> {
					chao(p, "stone", "gravel", "tuff", "andesite", "mossy_cobblestone");
					p.morro(9, 18, 11, y -> p.sorte("stone", "tuff", "andesite", "stone", "mossy_cobblestone"));
					p.caixa(-3, 0, 9, 3, 4, 18, "air");
					p.caixa(-2, 5, 9, 2, 5, 18, "air");
					p.caixa(-3, 0, 14, 3, 5, 14, "black_concrete");
					p.caixa(-1, 0, 8, 1, 1, 9, "stone", "tuff");
					luz(p, 14, 0, 3, 6, 2, 1, 7, -2, 1, 7, 0, 6, 8);
					p.por(-4, 0, 7, "lantern");
					p.por(4, 0, 7, "lantern");
					for (int x : new int[] { -2, 0, 2 })
						p.por(x, 5, 9, "pointed_dripstone[vertical_direction=down,thickness=tip]");
				}), m -> Vitrines.galeto(m, "morcegalo", em(0, 2, 8.6), 180, 2.3), List.of(), em(0, 2.9, 8.5), 6.6, 0, -0.9),
				new Foto("casa", new Vitrines.Cenario("16500", p -> {
					chao(p, "podzol", "grass_block", "podzol", "coarse_dirt", "moss_block");
					for (int[] a : new int[][] { { -7, 9 }, { -5, 14 }, { 6, 9 }, { 5, 14 }, { -10, 12 }, { 10, 13 }, { 0, 16 }, { -2, 18 }, { 8, 17 } }) {
						p.caixa(a[0], 0, a[1], a[0] + 1, 9, a[1] + 1, "dark_oak_log");
						p.caixa(a[0] - 3, 7, a[1] - 3, a[0] + 4, 9, a[1] + 4, "dark_oak_leaves[persistent=true]");
					}
					for (int z = 0; z < 8; z++)
						p.por((int) Math.round(Math.sin(z * 0.8)), -1, z, "dirt_path");
					for (int x = -6; x <= 6; x += 2)
						p.por(x + 1, 0, 10, p.sorte("fern", "brown_mushroom", "red_mushroom", "fern"));
					luz(p, 13, 0, 4, 6, 3, 1, 6, -3, 1, 6, 0, 0, 4);
				}), m -> {
					Vitrines.galeto(m, "cabacoco", em(0, 0, 9), 178, 2.2).setDormindo(true);
					Vitrines.gente(m, Oficio.MORADOR, 5, em(-2.5, 0, 5.4), -28);
				}, List.of(), em(0.2, 1.7, 8), 7.8, 0, 0.5),
				new Foto("lenda", new Vitrines.Cenario("13800", p -> {
					chao(p, "stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "moss_block");
					for (int i = 0; i < 5; i++)
						p.caixa(-9 + i * 2, i, 11 + i, 9 - i * 2, i, 17, "stone_bricks", "mossy_stone_bricks", "chiseled_stone_bricks");
					for (int x : new int[] { -6, 6 }) {
						p.caixa(x, 0, 8, x, 5, 8, "chiseled_stone_bricks", "mossy_stone_bricks");
						p.por(x, 6, 8, "sea_lantern");
						p.por(x, 7, 8, "end_rod");
					}
					p.caixa(-2, 0, 8, 2, 0, 10, "gold_block", "emerald_block", "gold_block");
					luz(p, 15, 0, 2, 6, -2, 3, 7, 2, 3, 7, 0, 5, 8, -4, 1, 7, 4, 1, 7);
				}), m -> Vitrines.galeto(m, "quetzalcoco", em(0, 1, 9), 180, 1.25), List.of(), em(0, 3.0, 9), 9.2, 0, -1.2),
				new Foto("e_agora", new Vitrines.Cenario("2500", p -> {
					chao(p, CAMPO);
					p.morro(14, 19, 4, y -> "grass_block");
					arvore(p, -6, 11, 5, "birch_log", "birch_leaves");
					arvore(p, 7, 12, 6, "oak_log", "oak_leaves");
					for (int x = -8; x <= 8; x++)
						if (p.r.nextInt(3) == 0)
							p.por(x, 0, 10, p.sorte("dandelion", "short_grass", "azure_bluet"));
				}), m -> Vitrines.galeto(m, "faiscoco", em(-1.2, 0, 5), 214, 1.2),
						List.of(mostra("galetocraft:pena_captura", 0.3, 0.55, 5.6, 0.95, 200), mostra("galetocraft:pena_captura", 1.2, 0.8, 6.9, 0.95, 190), mostra("galetocraft:pena_captura", 1.7, 1.1, 8.5, 0.95, 170),
								mostra("galetocraft:pena_captura", 1.4, 1.5, 10.4, 0.95, 160), mostra("galetocraft:pena_captura", 0.6, 2.2, 12.6, 0.95, 150)),
						em(0.1, 1.1, 5), 4.4, 0, 0.5),
				new Foto("bicos", new Vitrines.Cenario("4000", p -> {
					VitrineCena.rua(p);
					p.caixa(1, 0, 9, 3, 2, 10, "bricks");
					p.por(2, 0, 9, "blast_furnace[facing=north,lit=true]");
					p.por(2, 1, 9, "furnace[facing=north,lit=true]");
					p.caixa(2, 3, 10, 2, 6, 10, "bricks");
					p.por(2, 7, 10, "campfire[lit=true,signal_fire=true]");
					p.caixa(-4, 1, 9, -2, 2, 9, "spruce_planks");
					p.por(-4, 0, 9, "spruce_fence");
					p.por(-2, 0, 9, "spruce_fence");
				}), m -> {
					Vitrines.galeto(m, "salambrasa", em(0.7, 0, 7.3), 235, 1.25);
					Vitrines.gente(m, Oficio.QUITUTES, 1, em(3.9, 0, 7.6), 130).trabalhar(true);
				}, List.of(quadro(-4, 1, "paper"), quadro(-3, 1, "map"), quadro(-2, 1, "paper"), quadro(-4, 2, "map"), quadro(-3, 2, "paper"), quadro(-2, 2, "paper")), em(-0.1, 1.35, 7.5), 6.3, 0, 0.4),
				new Foto("cordel", new Vitrines.Cenario("17500", p -> {
					chao(p, "coarse_dirt", "grass_block", "dirt_path", "coarse_dirt");
					for (int x : new int[] { -8, 8 })
						arvore(p, x, 12, 6, "oak_log", "oak_leaves");
					p.caixa(-4, 0, 9, -4, 3, 9, "oak_fence");
					p.caixa(4, 0, 9, 4, 3, 9, "oak_fence");
					p.caixa(-3, 3, 9, 3, 3, 9, "iron_chain[axis=x]");
					p.por(0, 0, 6, "campfire[lit=true]");
					p.por(-4, 4, 9, "lantern");
					p.por(4, 4, 9, "lantern");
				}), m -> {
					Vitrines.mestre(m, "terreiro", em(-1.9, 0, 6.6), 215).sentar(true);
					Vitrines.galeto(m, "renacoco", em(1.9, 0, 6.9), 140, 1.1);
				}, List.of(mostra("minecraft:paper", -2.4, 2.45, 9.4, 0.9, 180), mostra("minecraft:book", -1.2, 2.45, 9.4, 0.8, 180), mostra("minecraft:paper", 0.1, 2.45, 9.4, 0.9, 180), mostra("minecraft:book", 1.4, 2.45, 9.4, 0.8, 180),
						mostra("minecraft:paper", 2.6, 2.45, 9.4, 0.9, 180)), em(0, 1.35, 7), 5.8, 0, 0.35),
				new Foto("afilhada", new Vitrines.Cenario("9500", p -> {
					VitrineCena.rua(p);
					p.caixa(-6, 0, 9, -3, 0, 9, "hay_block[axis=x]");
					p.caixa(3, 0, 9, 6, 0, 9, "hay_block[axis=x]");
				}), m -> {
					Vitrines.gente(m, Oficio.MORADOR, 4, em(0.8, 0, 6), 172).acenar(true);
					Vitrines.galeto(m, "axococo", em(-0.7, 0, 5.7), 190, 1.0);
					Vitrines.gente(m, Oficio.MORADOR, 0, em(4.3, 0, 8.4), 140);
				}, List.of(), em(0.1, 0.95, 6), 4.2, 0, 0.4),
				new Foto("retratista", new Vitrines.Cenario("3000", p -> {
					VitrineCena.rua(p);
					p.caixa(-4, 0, 9, 0, 3, 9, "white_wool");
					p.caixa(-4, 0, 9, 0, 1, 9, "light_blue_wool");
					p.caixa(-4, -1, 7, 0, -1, 9, "red_wool");
					p.por(3, 0, 5, "dark_oak_fence");
					p.por(3, 1, 5, "dispenser[facing=west]");
				}), m -> {
					Vitrines.galeto(m, "sirenoco", em(-2, 0, 7.3), 200, 1.15).tocar("exibir");
					Vitrines.gente(m, Oficio.CORDEL, 0, em(4.3, 0, 5.4), 90);
				}, List.of("summon minecraft:block_display 3.55 -59.1 4.95 {block_state:{Name:\"minecraft:black_wool\"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.5f,1.15f,1.1f]}}"), em(1.1, 1.3, 6.4), 7.6, 0, 0.45),
				new Foto("arribacao", new Vitrines.Cenario("12350", p -> {
					chao(p, CAMPO);
					for (int x = -14; x <= 10; x++)
						for (int z = -3; z <= 16; z++)
							if (p.r.nextInt(7) == 0)
								p.por(x, 0, z, "short_grass");
					arvore(p, -13, 0, 5, "acacia_log", "acacia_leaves");
					luz(p, 12, 4, 1, 4, 4, 1, 9, 1, 2, 7);
				}), m -> {
					for (int i = 0; i < 12; i++)
						Vitrines.galeto(m, "taturico", em(2.6 - i * 0.62 + (i % 3) * 0.7, 0, 2.2 + i * 0.86), 338 + (i * 37) % 26, 1.0 + (i * 7 % 5) * 0.05);
				}, List.of(), em(0.4, 1.0, 6.2), 7.4, 270, 0.55),
				new Foto("lua", new Vitrines.Cenario("14600", p -> {
					chao(p, CAMPO);
					for (int x = -12; x <= 12; x++)
						for (int z = 0; z <= 16; z++)
							if (p.r.nextInt(4) == 0)
								p.por(x, 0, z, p.sorte("short_grass", "fern", "short_grass", "blue_orchid"));
					arvore(p, 14, 1, 6, "oak_log", "oak_leaves");
					luz(p, 13, 1, 1, 5, 5, 1, 7, 6, 1, 4);
				}), m -> {
					Vitrines.galeto(m, "vagalo", em(3.2, 0, 5.2), 90, 1.15);
					Vitrines.galeto(m, "vagalo", em(6.4, 0, 7.6), 60, 1.0);
					Vitrines.galeto(m, "vagalo", em(8, 0, 3.4), 130, 1.0);
				}, List.of(), em(3.2, 1.75, 5.6), 4.6, 90, -0.75),
				new Foto("milho", new Vitrines.Cenario("6500", p -> {
					chao(p, CAMPO);
					p.caixa(-6, -1, 1, 7, -1, 9, "grass_block", "dirt_path", "grass_block");
					p.caixa(-9, 0, 10, -5, 4, 13, "red_terracotta");
					p.caixa(-9, 5, 9, -5, 5, 13, "spruce_planks");
					p.caixa(-8, 0, 10, -6, 2, 10, "air");
					p.caixa(-8, 0, 11, -6, 1, 11, "hay_block");
					p.por(-4, 0, 8, "barrel[facing=up]");
					for (int x = 2; x <= 7; x++)
						p.caixa(x, 0, 8, x, 0, 8, "azalea_leaves[persistent=true]", "flowering_azalea_leaves[persistent=true]");
					arvore(p, 9, 12, 5, "oak_log", "oak_leaves");
				}), m -> {
					Vitrines.galeto(m, "espinhoco", em(2.6, 0.2, 9.4), 170, 1.25);
					Vitrines.galeto(m, "morcegalo", em(4.4, 0.5, 9.4), 185, 1.25);
					Vitrines.galeto(m, "carangoco", em(6.3, 0.35, 9.4), 195, 1.25);
				}, graos(), em(1.0, 1.2, 7.6), 7.0, 0, 0.9),
				new Foto("canto", new Vitrines.Cenario("13000", p -> {
					VitrineCena.rua(p);
					p.caixa(-1, 0, 7, 1, 0, 8, "barrel[facing=up]");
					for (int x : new int[] { -3, 3 }) {
						p.caixa(x, 0, 8, x, 3, 8, "oak_fence");
						p.por(x, 4, 8, "lantern");
					}
					for (int x = -4; x <= 4; x++)
						if (Math.abs(x) > 1)
							p.por(x, 0, 4, "hay_block[axis=x]");
				}), m -> {
					Vitrines.galeto(m, "wukoco", em(0, 1, 7.5), 180, 1.05).cantar();
					Vitrines.gente(m, Oficio.MORADOR, 1, em(-2.1, 0.55, 4), 20).sentar(true);
					Vitrines.gente(m, Oficio.BOTEQUIM, 0, em(2.3, 0.55, 4), -20).sentar(true);
				}, List.of("particle minecraft:note 0.6 -56.8 7.2 0.8 0.4 0.3 1 14 force"), em(0, 1.6, 7), 7.6, 0, 1.0),
				new Foto("ruina", new Vitrines.Cenario("8500", p -> {
					chao(p, "sand");
					p.caixa(-8, 0, 11, 8, 4, 14, "sandstone", "cut_sandstone", "sandstone");
					p.caixa(-5, 5, 12, 5, 7, 15, "sandstone", "cut_sandstone");
					p.caixa(-2, 8, 13, 2, 9, 15, "cut_sandstone");
					p.caixa(-1, 0, 11, 1, 3, 13, "air");
					p.caixa(-1, 0, 14, 1, 3, 14, "black_concrete");
					p.caixa(-3, 1, 10, -3, 3, 10, "orange_terracotta");
					p.caixa(3, 1, 10, 3, 3, 10, "orange_terracotta");
					p.caixa(-2, 4, 10, 2, 4, 10, "chiseled_sandstone", "blue_terracotta");
					for (int x : new int[] { -7, 7 }) {
						p.caixa(x, 0, 9, x, 7, 10, "sandstone", "cut_sandstone");
						p.por(x, 8, 9, "campfire[lit=true]");
					}
					p.por(-5, 0, 7, "cactus");
					p.por(5, 0, 8, "dead_bush");
				}), m -> {
					Vitrines.galeto(m, "cocorak", em(0, 0, 8.8), 180, 1.5);
					Vitrines.galeto(m, "vagalo", em(-2.6, 0, 8), 200, 0.95);
					Vitrines.galeto(m, "carangoco", em(2.7, 0, 8), 160, 0.95);
				}, List.of(), em(0, 2.1, 8.8), 8.0, 0, -0.6),
				new Foto("fim", new Vitrines.Cenario("18000", p -> {
					chao(p, "end_stone");
					p.caixa(-15, 0, 19, 15, 12, 20, "black_concrete");
					p.morro(12, 16, 1.5, y -> "end_stone");
					for (int[] c : new int[][] { { -7, 12, 5 }, { 6, 13, 6 }, { 9, 11, 3 } }) {
						p.caixa(c[0], 0, c[1], c[0], c[2], c[1], "chorus_plant[down=true,up=true]");
						p.por(c[0], c[2] + 1, c[1], "chorus_flower");
					}
					for (int i = 0; i < 70; i++)
						p.por(-13 + p.r.nextInt(27), 4 + p.r.nextInt(9), 18, "end_rod[facing=north]");
					p.por(-2, 0, 8, "soul_lantern");
					luz(p, 13, 0, 1, 5, 3, 1, 6, 1, 3, 6);
				}), m -> {
					final PovoEntity velho = Vitrines.gente(m, Oficio.BENZEDEIRA, 1, em(0, 0, 8), 12);
					velho.sentar(true);
					Vitrines.galeto(m, "quartzalo", em(2.1, 0, 8.4), 25, 1.1);
				}, List.of(), em(0.5, 1.5, 8), 5.2, 0, 0.2),
				new Foto("mapa", new Vitrines.Cenario("3500", p -> {
					chao(p, "sand");
					p.caixa(-15, -1, 12, 15, -1, 20, "water");
					for (int[] k : new int[][] { { -5, 9, 6 }, { 6, 10, 5 } }) {
						p.caixa(k[0], 0, k[1], k[0], k[2] - 1, k[1], "jungle_log");
						for (int[] f : new int[][] { { 0, 0 }, { 1, 0 }, { 2, 0 }, { -1, 0 }, { -2, 0 }, { 0, 1 }, { 0, 2 }, { 0, -1 }, { 0, -2 } })
							p.por(k[0] + f[0], k[2] - (Math.abs(f[0] + f[1]) > 1 ? 1 : 0), k[1] + f[1], "jungle_leaves[persistent=true]");
					}
					for (int d = -2; d <= 2; d++) {
						p.por(d, -1, 6 + d, "red_concrete");
						p.por(d, -1, 6 - d, "red_concrete");
					}
					p.por(0, 0, 6, "barrel[facing=up]");
				}), m -> {
					Vitrines.galeto(m, "carangoco", em(1.9, 0, 6.6), 150, 1.0);
					Vitrines.gente(m, Oficio.REGATAO, 0, em(-2.4, 0, 7.2), 215);
				}, List.of(mostra("minecraft:map", 0.5, 1.5, 6.3, 0.9, 180)), em(0, 1.15, 6), 5.4, 0, 1.2),
				new Foto("balanca", new Vitrines.Cenario("3000", p -> {
					VitrineCena.rua(p);
					p.caixa(0, 0, 8, 0, 3, 8, "stripped_dark_oak_log");
					p.caixa(-3, 4, 8, 3, 4, 8, "stripped_dark_oak_log[axis=x]");
					p.por(0, 4, 8, "gold_block");
					p.caixa(-3, 1, 8, -3, 3, 8, "iron_chain");
					p.caixa(3, 2, 8, 3, 3, 8, "iron_chain");
					p.caixa(-4, 0, 7, -2, 0, 9, "smooth_stone_slab");
					p.caixa(2, 1, 7, 4, 1, 9, "smooth_stone_slab");
				}), m -> {
					Vitrines.galeto(m, "taturico", em(-3, 0.5, 7.4), 190, 1.35);
					Vitrines.galeto(m, "taturico", em(3, 1.5, 7.4), 170, 0.8);
					Vitrines.gente(m, Oficio.ARMARINHO, 1, em(0.9, 0, 6.4), 175).trabalhar(true);
				}, List.of(), em(0, 1.9, 7.6), 7.0, 0, 0.1),
				new Foto("corrida", new Vitrines.Cenario("2800", p -> {
					chao(p, CAMPO);
					p.caixa(-2, -1, -3, 2, -1, 20, "coarse_dirt", "dirt_path", "coarse_dirt");
					final String[] panos = { "yellow", "red", "light_blue" };
					for (int i = 0; i < 3; i++) {
						final int z = 9 + i * 4;
						for (int x : new int[] { -3, 3 })
							p.caixa(x, 0, z, x, 3, z, "stripped_birch_log");
						p.caixa(-3, 4, z, 3, 4, z, panos[i] + "_wool", "white_wool");
					}
					for (int z = 8; z < 20; z += 2) {
						p.por(-4, 0, z, "hay_block[axis=z]");
						p.por(4, 0, z, "hay_block[axis=z]");
					}
				}), m -> {
					montado(m, "cocorrego", Oficio.MORADOR, 5, em(-0.6, 0, 5.2), 186);
					montado(m, "renacoco", Oficio.MORADOR, 4, em(2.2, 0, 5.9), 200);
				}, List.of(), em(0.7, 1.45, 5.7), 6.0, 38, 0.6),
				new Foto("copa", new Vitrines.Cenario("12500", p -> {
					VitrineCena.rua(p);
					p.caixa(-1, 0, 7, 1, 1, 8, "smooth_quartz");
					p.caixa(-4, 0, 7, -2, 0, 8, "smooth_quartz");
					p.caixa(2, 0, 7, 4, 0, 8, "smooth_quartz");
					p.por(0, 2, 9, "gold_block");
					p.por(0, 3, 9, "bell[attachment=floor]");
					for (int x : new int[] { -6, 6 }) {
						p.caixa(x, 0, 6, x, 3, 6, "oak_fence");
						p.por(x, 4, 6, "lantern");
					}
				}), m -> {
					Vitrines.galeto(m, "wukoco", em(0, 2, 7.6), 180, 1.0);
					Vitrines.galeto(m, "mariposoco", em(-3, 1, 7.6), 190, 1.05);
					Vitrines.galeto(m, "esporoco", em(3, 1, 7.6), 170, 1.05);
				}, List.of("particle minecraft:totem_of_undying 0 -55 7 3 1 0.5 0.1 40 force"), em(0, 2.3, 7.6), 6.8, 0, 0.1));
	}

	private static String quadro(int x, int y, String item) {
		return "summon minecraft:item_frame " + x + " " + (Vitrines.CHAO + y) + " 8 {Facing:2b,Item:{id:\"minecraft:" + item + "\",count:1}}";
	}

	/** A trilha de milho: montinhos amarelos do celeiro até a moita. */
	private static List<String> graos() {
		final java.util.Random r = new java.util.Random(3);
		final List<String> l = new java.util.ArrayList<>();
		for (int i = 0; i < 46; i++) {
			final double t = i / 45.0;
			l.add(String.format(java.util.Locale.ROOT, "summon minecraft:block_display %.2f %.2f %.2f {block_state:{Name:\"minecraft:yellow_concrete\"},transformation:{left_rotation:[0f,0.3f,0f,0.95f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.14f,0.1f,0.14f]}}",
					-3.6 + t * 6.4 + r.nextDouble() * 0.4, (double) Vitrines.CHAO, 7.4 - Math.sin(t * 3.1) * 3.6 + r.nextDouble() * 0.5));
		}
		return l;
	}

	@Override
	public void rodar(Palco palco) {
		palco.limpar();
		palco.comando("gamemode spectator @p");
		final int campo = palco.noCliente(mc -> mc.options.fov().get());
		palco.fazerNoCliente(mc -> {
			mc.options.hideGui = true;
			mc.options.fov().set(45);
		});
		final List<Foto> fotos = fotos();
		palco.conferirIgual(20, fotos.size(), "são vinte ideias");
		final String so = System.getenv().getOrDefault("GALETO_VITRINE", ""); // GALETO_VITRINE=casa,lua tira só essas
		for (Foto f : fotos) {
			if (!so.isEmpty() && !List.of(so.split(",")).contains(f.nome))
				continue;
			Vitrines.montar(palco, f.cenario);
			if (f.nome.equals("lenda"))
				palco.comando("weather thunder");
			Vitrines.olhar(palco, f.alvo, f.longe, f.angulo, f.acima);
			palco.fazerNoServidor(j -> f.quem.accept((ServerLevel) j.level()));
			f.comandos.forEach(palco::comando);
			palco.esperar(30);
			palco.foto(f.nome);
			if (f.nome.equals("lenda"))
				palco.comando("weather clear");
		}
		Vitrines.montar(palco, null);
		palco.fazerNoCliente(mc -> {
			mc.options.hideGui = false;
			mc.options.fov().set(campo);
		});
		palco.semNinguem();
		palco.limpar();
	}
}
