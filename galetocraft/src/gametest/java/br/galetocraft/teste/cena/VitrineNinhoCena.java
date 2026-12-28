package br.galetocraft.teste.cena;

import br.galetocraft.vila.Oficio;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** As ideias da reprodução, montadas como cenário com as peças que o mod já tem. São fotografias: nada disto está programado. */
public final class VitrineNinhoCena implements CenaNoJogo {
	private record Foto(String nome, Vitrines.Cenario cenario, Consumer<ServerLevel> quem, List<String> comandos, Vec3 alvo, double longe, double angulo, double acima) {}

	private static Vec3 em(double x, double y, double z) {
		return new Vec3(x, Vitrines.CHAO + y, z);
	}

	private static String f(String modelo, Object... v) {
		return String.format(Locale.ROOT, modelo, v);
	}

	private static String mostra(String item, double x, double y, double z, double tam, double giro) {
		return Vitrines.mostra(item, "", x, y, z, tam, giro);
	}

	/** Um tijolinho de qualquer bloco, do tamanho que se quiser, com o canto em x, y, z. */
	private static String peca(String bloco, double x, double y, double z, double l, double a, double p) {
		return f("summon minecraft:block_display %.3f %.3f %.3f {block_state:{Name:\"minecraft:%s\"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[%.3ff,%.3ff,%.3ff]}}",
				x, Vitrines.CHAO + y, z, bloco, l, a, p);
	}

	private static String letreiro(String texto, String cor, double x, double y, double z, double tam) {
		return f("summon minecraft:text_display %.2f %.2f %.2f {text:{text:\"%s\",color:\"%s\"},billboard:\"fixed\",background:0,shadow:1b,line_width:400,transformation:{left_rotation:[0f,1f,0f,0f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[%.2ff,%.2ff,%.2ff]}}",
				x, Vitrines.CHAO + y, z, texto, cor, tam, tam, tam);
	}

	private static String ninho(int x, int y, int z, String especie, boolean pronto) {
		return f("setblock %d %d %d galetocraft:ninho_de_choco{dono:[I;1,2,3,4],nome_do_dono:\"Zeca\",ovo:\"%s\",pronto:%s}", x, Vitrines.CHAO + y, z, especie, pronto ? "1L" : "999999999L");
	}

	/** Uma argola de pé, virada para a câmera. */
	private static void argola(List<String> l, String bloco, double x, double y, double z, double raio, double grossa) {
		for (int i = 0; i < 20; i++) {
			final double a = i * Math.PI / 10;
			l.add(f("summon minecraft:block_display %.3f %.3f %.3f {block_state:{Name:\"minecraft:%s\"},transformation:{left_rotation:[0f,0f,%.4ff,%.4ff],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[%.3ff,%.3ff,%.3ff]}}",
					x + Math.cos(a) * raio, Vitrines.CHAO + y + Math.sin(a) * raio, z, bloco, Math.sin(a / 2), Math.cos(a / 2), grossa, raio * 0.36, grossa * 1.6));
		}
	}

	/** Um forro nos quatro lados do ninho: é só a cor do cesto, para a foto. */
	private static void forro(List<String> l, String bloco, String barra, int x, int y, int z) {
		final double b = 0.09, e = 0.04, a = 0.45, t = 1 - 2 * b;
		l.add(peca(bloco, x + b, y, z + b - e / 2, t, a, e));
		l.add(peca(bloco, x + b, y, z + 1 - b - e / 2, t, a, e));
		l.add(peca(bloco, x + b - e / 2, y, z + b, e, a, t));
		l.add(peca(bloco, x + 1 - b - e / 2, y, z + b, e, a, t));
		if (barra != null) {
			l.add(peca(barra, x + 0.05, y + 0.16, z + 0.045, 0.9, 0.12, 0.05));
			l.add(peca(barra, x + 0.045, y + 0.16, z + 0.07, 0.05, 0.12, 0.86));
			l.add(peca(barra, x + 0.905, y + 0.16, z + 0.07, 0.05, 0.12, 0.86));
		}
	}

	private static void chao(Pincel p, String... blocos) {
		p.caixa(-15, -1, -3, 15, -1, 20, blocos);
	}

	private static void arvore(Pincel p, int x, int z, int alto, String tronco, String folha) {
		for (int dx = -2; dx <= 2; dx++)
			for (int dz = -2; dz <= 2; dz++)
				for (int y = alto - 2; y <= alto + 1; y++)
					if (Math.abs(dx) + Math.abs(dz) + Math.max(0, y - alto) * 2 <= 3)
						p.por(x + dx, y, z + dz, folha + "[persistent=true]");
		p.caixa(x, 0, z, x, alto - 1, z, tronco);
	}

	private static void luz(Pincel p, int nivel, int... pontos) {
		for (int i = 0; i < pontos.length; i += 3)
			p.por(pontos[i], pontos[i + 1], pontos[i + 2], "light[level=" + nivel + "]");
	}

	/** O quintal: grama, cerca, duas árvores e flores. */
	private static void quintal(Pincel p) {
		chao(p, "grass_block");
		for (int x = -11; x <= 11; x++)
			p.por(x, 0, 11, x % 6 == 0 ? "spruce_log" : "spruce_fence[east=true,west=true]");
		arvore(p, -7, 14, 5, "oak_log", "oak_leaves");
		arvore(p, 6, 15, 6, "birch_log", "birch_leaves");
		arvore(p, 0, 17, 5, "oak_log", "oak_leaves");
		for (int x = -8; x <= 8; x++)
			if (p.r.nextInt(3) == 0)
				p.por(x, 0, 9 + p.r.nextInt(2), p.sorte("dandelion", "short_grass", "azure_bluet", "oxeye_daisy", "short_grass"));
	}

	/** O galinheiro por dentro: tábua, palha e uma janela. */
	private static void galinheiro(Pincel p) {
		p.caixa(-9, -1, -3, 9, -1, 10, "spruce_planks");
		p.caixa(-9, 0, 9, 9, 6, 9, "stripped_spruce_log[axis=x]");
		for (int x = -9; x <= 9; x += 3)
			p.caixa(x, 0, 8, x, 6, 8, "spruce_log");
		p.caixa(-9, 0, 8, -7, 1, 8, "hay_block[axis=x]");
		p.caixa(5, 0, 8, 8, 0, 8, "hay_block[axis=x]");
		luz(p, 13, 0, 3, 3, -3, 2, 3, 3, 2, 3, 0, 5, 6);
	}

	private static List<Foto> fotos() {
		final List<String> aneis = new ArrayList<>(), previa = new ArrayList<>(), cestos = new ArrayList<>(), presente = new ArrayList<>(), perdido = new ArrayList<>(), album = new ArrayList<>();
		argola(aneis, "copper_block", -0.75, 1.42, 5.2, 0.2, 0.07);
		argola(aneis, "iron_block", 0.05, 1.42, 5.2, 0.2, 0.07);
		argola(aneis, "gold_block", 0.85, 1.46, 5.2, 0.24, 0.085);
		previa.add(ninho(-2, 0, 5, "axococo", false));
		previa.add(peca("dark_oak_planks", -0.7, 0.55, 5.9, 3.4, 2.15, 0.08));
		previa.add(peca("gold_block", -0.7, 2.66, 5.88, 3.4, 0.06, 0.1));
		final String[][] linhas = { { "Vigor", "24 ou mais" }, { "Ataque Físico", "29 ou mais" }, { "Ataque Mágico", "9 ou mais" }, { "Defesa Física", "38 certo" }, { "Defesa Mágica", "4 ou mais" }, { "Agilidade", "12 ou mais" } };
		for (int i = 0; i < linhas.length; i++) {
			previa.add(letreiro(linhas[i][0], "#F6E6C2", 1.75, 2.28 - i * 0.32, 5.84, 1.05));
			previa.add(letreiro(linhas[i][1], i == 3 ? "#FFD24A" : "#FFFFFF", 0.02, 2.28 - i * 0.32, 5.84, 1.05));
		}
		final String[][] CESTO = { { "bamboo_planks", "bamboo_mosaic" }, { "orange_terracotta", "white_terracotta" }, { "red_wool", "yellow_wool" }, { "blue_glazed_terracotta", null }, { "stripped_mangrove_wood", "black_concrete" } };
		final String[] OVOS = { "libeloco", "cabacoco", "faiscoco", "cocorrego", "karakanto" };
		for (int i = 0; i < 5; i++) {
			final int x = i * 2 - 4, z = 6 + (i % 2);
			cestos.add(ninho(x, 1, z, OVOS[i], false));
			forro(cestos, CESTO[i][0], CESTO[i][1], x, 1, z);
		}
		presente.add(ninho(0, 0, 5, "vagalo", false));
		presente.add(peca("red_wool", 0.42, 0.0, 5.05, 0.16, 0.46, 0.05));
		presente.add(peca("red_wool", 0.18, 0.40, 5.0, 0.24, 0.2, 0.08));
		presente.add(peca("red_wool", 0.58, 0.40, 5.0, 0.24, 0.2, 0.08));
		presente.add(peca("red_concrete", 0.42, 0.42, 4.97, 0.16, 0.16, 0.08));
		perdido.add(ninho(1, 0, 6, "mariposoco", false));
		forro(perdido, "moss_block", "oak_leaves", 1, 0, 6);
		final double[][] QUADROS = { { 0, 3.55 }, { -1.5, 2.3 }, { 1.5, 2.3 }, { -2.55, 0.95 }, { -0.85, 0.95 }, { 0.85, 0.95 }, { 2.55, 0.95 } };
		final String[] FAMILIA = { "espinhoco", "taturico", "castoroco", "salambrasa", "taturico", "castoroco", "carangoco" };
		for (int i = 0; i < 7; i++) {
			final double x = QUADROS[i][0], y = QUADROS[i][1];
			album.add(peca("stripped_birch_log", x - 0.52, y - 0.5, 7.9, 1.04, 1.04, 0.05));
			album.add(peca("lime_terracotta", x - 0.44, y - 0.42, 7.87, 0.88, 0.88, 0.04));
			album.add(mostra("galetocraft:" + FAMILIA[i] + "_spawn_egg", x, y + 0.02, 7.83, 0.78, 180));
		}
		for (double[] l : new double[][] { { -1.5, 2.92, 3.0, 0.05 }, { -1.525, 2.8, 0.05, 0.17 }, { 1.475, 2.8, 0.05, 0.17 }, { -0.025, 2.92, 0.05, 0.14 }, { -2.55, 1.6, 1.7, 0.05 }, { 0.85, 1.6, 1.7, 0.05 }, { -2.575, 1.48, 0.05, 0.14 },
				{ -0.875, 1.48, 0.05, 0.14 }, { 0.825, 1.48, 0.05, 0.14 }, { 2.525, 1.48, 0.05, 0.14 }, { -1.525, 1.6, 0.05, 0.2 }, { 1.475, 1.6, 0.05, 0.2 } })
			album.add(peca("gold_block", l[0], l[1], 7.92, l[2], l[3], 0.03));
		return List.of(
				new Foto("piso", new Vitrines.Cenario("3000", p -> {
					quintal(p);
					p.caixa(1, 0, 6, 1, 0, 7, "hay_block");
					p.caixa(-1, 0, 6, 0, 0, 7, "stripped_oak_log");
					p.caixa(-2, 0, 6, -1, 1, 7, "stripped_oak_log");
					p.caixa(-1, 0, 6, 0, 0, 7, "stripped_oak_log");
					p.caixa(-3, 0, 6, -2, 1, 7, "hay_block");
					p.caixa(-3, 2, 6, -2, 2, 7, "gold_block");
				}), m -> {
					Vitrines.galeto(m, "taturico", em(3.1, 0, 6.8), 165, 1.15);
					Vitrines.galeto(m, "taturico", em(0.5, 1, 6.8), 172, 1.25);
					Vitrines.galeto(m, "taturico", em(-2, 3, 6.9), 188, 1.4).tocar("exibir");
				}, List.of(), em(0.4, 1.9, 6.6), 7.8, 0, 0.7),
				new Foto("anilha", new Vitrines.Cenario("6000", p -> {
					galinheiro(p);
					p.caixa(-1, 0, 5, 1, 0, 5, "barrel[facing=up]");
					p.caixa(-1, 1, 5, 1, 1, 5, "red_carpet");
				}), m -> Vitrines.galeto(m, "quartzalo", em(2.75, 0, 6.2), 150, 1.2), aneis, em(0.55, 1.15, 5.4), 3.9, 0, 0.35),
				new Foto("previa", new Vitrines.Cenario("6000", VitrineNinhoCena::galinheiro), m -> Vitrines.galeto(m, "axococo", em(-2.7, 0, 5.9), 205, 0.9), previa, em(-0.1, 1.35, 5.6), 5.2, 0, 0.15),
				new Foto("casais", new Vitrines.Cenario("4000", VitrineNinhoCena::quintal), m -> {
					Vitrines.galeto(m, "faiscoco", em(0, 0, 5.2), 180, 1.1);
					Vitrines.galeto(m, "cocorvolt", em(2.6, 0, 6.9), 150, 1.1);
					Vitrines.galeto(m, "garnaparte", em(0.2, 0, 8), 180, 1.1);
					Vitrines.galeto(m, "cocorion", em(-2.5, 0, 6.9), 212, 1.1);
				}, List.of(), em(0, 1.05, 6.4), 6.4, 0, 0.9),
				new Foto("luz", new Vitrines.Cenario("17500", p -> {
					quintal(p);
					luz(p, 9, 0, 1, 3, -2, 2, 4);
					p.por(0, 0, 7, "lantern");
					luz(p, 14, 0, 1, 7);
				}), m -> {
					Vitrines.gente(m, Oficio.MORADOR, 4, em(1.75, 0, 5.9), 118);
					Vitrines.galeto(m, "vagalo", em(-1.6, 0, 6), 235, 1.0);
				}, List.of(ninho(0, 0, 5, "alvorante", false), mostra("minecraft:lantern", 1.28, 0.95, 5.35, 0.5, 180), letreiro("♀", "#FF9EC4", 0.5, 1.12, 5.2, 2.6)), em(0.4, 0.95, 5.4), 4.2, 0, 0.5),
				new Foto("pio", new Vitrines.Cenario("6000", VitrineNinhoCena::galinheiro), m -> Vitrines.galeto(m, "castoroco", em(-0.75, 0, 5.75), 262, 1.05).cantar(),
						List.of(ninho(0, 0, 5, "castoroco", true), letreiro("piu!", "#FFE08A", 1.25, 1.15, 5.2, 1.5), letreiro("piu!", "#FFF3CF", 0.2, 1.55, 5.4, 1.1)), em(0.2, 0.75, 5.5), 3.7, 0, 0.55),
				new Foto("cestos", new Vitrines.Cenario("5000", p -> {
					VitrineCena.rua(p);
					for (int i = 0; i < 5; i++)
						p.por(i * 2 - 4, 0, 6 + (i % 2), "spruce_slab[type=double]");
				}), m -> Vitrines.gente(m, Oficio.MORADOR, 2, em(2.6, 0, 8.3), 165), cestos, em(0.5, 1.35, 6.4), 5.6, 0, 1.0),
				new Foto("apressado", new Vitrines.Cenario("2600", p -> {
					quintal(p);
					p.caixa(-3, -1, 3, 3, -1, 8, "coarse_dirt", "dirt_path", "coarse_dirt");
				}), m -> {
					Vitrines.galeto(m, "espinhoco", em(-0.3, 0, 5.5), 262, 0.95).tocar("attack");
					Vitrines.galeto(m, "espinhoco", em(-2.4, 0, 7.1), 215, 1.3);
				}, List.of("setblock 1 -60 5 galetocraft:espantalho", letreiro("XP x2", "#9BE85A", -0.1, 1.75, 5.4, 1.9)), em(0.0, 1.0, 5.6), 5.0, 0, 0.5),
				new Foto("familia", new Vitrines.Cenario("3500", p -> {
					quintal(p);
					p.caixa(-3, 0, 9, 3, 3, 9, "white_terracotta");
					p.caixa(-4, 4, 8, 4, 4, 10, "dark_oak_planks");
					p.caixa(-3, 5, 9, 3, 5, 10, "dark_oak_planks");
					p.por(0, 0, 9, "spruce_door[facing=north,half=lower]");
					p.por(0, 1, 9, "spruce_door[facing=north,half=upper]");
				}), m -> {
					Vitrines.galeto(m, "espinhoco", em(1.75, 0, 6.6), 165, 1.25);
					Vitrines.galeto(m, "taturico", em(-1.8, 0, 6.6), 195, 1.25);
					Vitrines.galeto(m, "espinhoco", em(0.65, 0, 5.2), 172, 0.95);
					Vitrines.galeto(m, "espinhoco", em(-0.6, 0, 5.2), 188, 0.95);
				}, List.of("setblock -2 -58 8 blue_wall_banner[facing=north]{patterns:[{pattern:\"minecraft:triangle_bottom\",color:\"yellow\"},{pattern:\"minecraft:circle\",color:\"yellow\"}]}", "setblock 2 -58 8 blue_wall_banner[facing=north]{patterns:[{pattern:\"minecraft:triangle_bottom\",color:\"yellow\"},{pattern:\"minecraft:circle\",color:\"yellow\"}]}", letreiro("Família Trovoada", "#FFE08A", 0.5, 3.15, 8.7, 1.9)), em(0.2, 1.55, 6.6), 7.4, 0, 0.6),
				new Foto("album", new Vitrines.Cenario("6000", p -> {
					galinheiro(p);
					p.caixa(-9, 0, 8, 9, 6, 8, "spruce_planks");
					p.caixa(-9, 0, 7, -5, 0, 7, "air");
				}), m -> {}, album, em(0, 2.15, 7.6), 5.9, 0, 0.0),
				new Foto("encomenda", new Vitrines.Cenario("5000", VitrineCena::rua), m -> {
					Vitrines.gente(m, Oficio.MORADOR, 4, em(-1.1, 0, 6.2), 245).acenar(true);
					Vitrines.galeto(m, "axococo", em(0.35, 0, 5.8), 120, 1.0);
					Vitrines.gente(m, Oficio.MORADOR, 3, em(-2.6, 0, 7.2), 225);
				}, List.of("setblock 2 -60 8 galetocraft:quadro_de_pedidos"), em(-0.2, 1.05, 6.3), 5.3, 0, 0.5),
				new Foto("presente", new Vitrines.Cenario("4000", VitrineNinhoCena::quintal), m -> {
					Vitrines.gente(m, Oficio.MORADOR, 5, em(2.05, 0, 5.8), 105);
					Vitrines.gente(m, Oficio.MORADOR, 10, em(-1.1, 0, 5.8), 255).acenar(true);
				}, presente, em(0.5, 0.95, 5.5), 4.6, 0, 0.5),
				new Foto("gemas", new Vitrines.Cenario("2800", VitrineNinhoCena::quintal), m -> {
					Vitrines.galeto(m, "libeloco", em(1.75, 0, 5.4), 165, 1.0).tocar("exibir");
					Vitrines.galeto(m, "libeloco", em(-0.75, 0, 5.4), 195, 1.0).tocar("exibir");
				}, List.of("setblock 0 -60 5 galetocraft:ninho_de_choco"), em(0.5, 0.95, 5.4), 4.6, 0, 0.5),
				new Foto("perdido", new Vitrines.Cenario("5200", p -> {
					chao(p, "podzol", "grass_block", "podzol", "coarse_dirt", "moss_block");
					for (int[] a : new int[][] { { -7, 9 }, { -5, 14 }, { 6, 9 }, { 5, 14 }, { -10, 12 }, { 10, 13 }, { 0, 16 }, { -2, 18 }, { 8, 17 } }) {
						p.caixa(a[0], 0, a[1], a[0] + 1, 9, a[1] + 1, "dark_oak_log");
						p.caixa(a[0] - 3, 7, a[1] - 3, a[0] + 4, 9, a[1] + 4, "dark_oak_leaves[persistent=true]");
					}
					for (int x = -6; x <= 7; x++)
						if (x != 1)
							p.por(x, 0, 8 + Math.abs(x) % 3, p.sorte("fern", "brown_mushroom", "red_mushroom", "fern", "short_grass"));
					p.caixa(3, 0, 7, 5, 0, 7, "mossy_cobblestone");
					luz(p, 14, 0, 4, 4, 3, 2, 4, -3, 2, 4, 0, 1, 2);
				}), m -> Vitrines.galeto(m, "castoroco", em(-0.6, 0, 5.4), 282, 1.05), perdido, em(0.7, 0.9, 6), 4.6, 0, 0.6),
				new Foto("mestre", new Vitrines.Cenario("12200", p -> {
					quintal(p);
					p.por(-4, 0, 7, "campfire[lit=true]");
					p.por(4, 0, 8, "lantern");
					luz(p, 12, 0, 2, 3, 3, 1, 4, -3, 1, 4);
				}), m -> {
					Vitrines.mestre(m, "verdejar", em(1.9, 0, 6.6), 150);
					Vitrines.galeto(m, "esporoco", em(-1.6, 0, 7), 205, 1.15);
				}, List.of(ninho(0, 0, 5, "esporoco", false)), em(0.3, 1.25, 6), 5.8, 0, 0.6),
				new Foto("atras", new Vitrines.Cenario("2600", VitrineNinhoCena::quintal), m -> {
					Vitrines.galeto(m, "carangoco", em(-2.1, 0, 5.8), 100, 1.3).tocar("walk");
					for (int i = 0; i < 3; i++)
						Vitrines.galeto(m, "carangoco", em(0.1 + i * 1.05, 0, 5.8 + (i % 2) * 0.3), 96 - i * 4, 0.55).tocar("walk");
				}, List.of(), em(0.1, 0.8, 5.8), 5.0, 0, 0.8));
	}

	@Override
	public void rodar(Palco palco) {
		Ponteiro.telaGrande(palco, () -> tirar(palco));
	}

	private static void tirar(Palco palco) {
		palco.limpar();
		palco.comando("gamemode spectator @p");
		final int campo = palco.noCliente(mc -> mc.options.fov().get());
		palco.fazerNoCliente(mc -> {
			mc.options.hideGui = true;
			mc.options.fov().set(45);
		});
		final String so = System.getenv().getOrDefault("GALETO_VITRINE", "");
		for (Foto f : fotos()) {
			if (!so.isEmpty() && !List.of(so.split(",")).contains(f.nome))
				continue;
			Vitrines.montar(palco, f.cenario);
			Vitrines.olhar(palco, f.alvo, f.longe, f.angulo, f.acima);
			palco.fazerNoServidor(j -> f.quem.accept((ServerLevel) j.level()));
			f.comandos.forEach(palco::comando);
			palco.esperar(30);
			palco.foto(f.nome);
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
