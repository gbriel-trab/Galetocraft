package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import br.galetocraft.spawn.Lugares;
import br.galetocraft.vila.passagem.TendaEntity;
import br.galetocraft.vila.passagem.ViajanteEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A arena da Rinha (07/12): o combate vira uma rinha de quintal montada no mundo, só com peças de
 * exibição do Minecraft (block_display / text_display), sem mexer em nenhum bloco do mundo, e desmontado no fim.
 * <ul>
 * <li>chão de terra batida em roda, embaixo dos dois galetos (o "palco" de cada um, como nas lutas de turno); no mar, uma jangada;</li>
 * <li>cerca de madeira em meia-lua no fundo, aberta para a câmera;</li>
 * <li>dois mastros com lanterna e estandartes dos cantos (verde do jogador, vermelho do adversário) atrás da luta;</li>
 * <li>arquibancada de fardos de feno em volta, onde senta a torcida (galinhas) e de onde assistem os galetos do Bando que
 * ficaram de fora da luta;</li>
 * <li>números de dano e de cura saindo de cima do galeto que apanhou ou se curou.</li>
 * </ul>
 * Referências estudadas (ESTUDO em estudos/arena_e_interface): o palco sob cada criatura (Pokémon), a plateia que reage
 * (Paper Mario), carimbos de impacto (Persona 5), apresentação "VS" (jogos de luta), números sobre o alvo (RPGs).
 */
final class ArenaTerreiro {
	/** Marca de todas as peças; cada arena tem ainda a sua (para desmontar só a dela). */
	static final String MARCA = "galetocraft_arena";
	/** Arenas montadas agora; peça marcada de arena que não está aqui (servidor fechou no meio) é desmontada ao carregar. */
	private static final Set<String> ATIVAS = ConcurrentHashMap.newKeySet();
	private static int contador;

	private final ServerLevel mundo;
	private final String tag;
	/** Centro da roda, frente (da câmera para a roda), direita de quem olha, e o lado do jogador: a esquerda, a do galeto e do cartão dele. */
	private final Vec3 centro, frente, direita, dele, camera;
	private final double raioChao, raioCerca;
	/** As barracas, a toalha do mascate e quem vende ali: são entidades, e o mapa de alturas não as conta. */
	private final List<Vec3> vendas;
	/** O que a arena deixa livre em volta de cada um. */
	private static final double DA_VENDA = 1.2;
	private final List<Vec3> assentosJogador = new ArrayList<>(), assentosMestre = new ArrayList<>();

	/** Galeto do Bando mais alto do que isto não cabe no feno: assiste de pé no chão, numa vaga aberta entre os fardos. */
	private static final double ALTO = 1.8;
	/**
	 * Onde eles preferem ficar, em graus para o lado do jogador: à vista da câmera e longe da luta (de 80° em diante já é fora
	 * da tela). No feno, os ângulos são os dos fardos. Ninguém fica atrás do estandarte verde.
	 */
	private static final double[] NO_FENO = { 66, 78, 30, 42, 18, 54, 90 }, NO_CHAO = { 74, 95, 32, 11, 50, 113 };
	/** Largura de um fardo e a distância da câmera em que um grandalhão ainda não tapa a luta. */
	private static final double FARDO = 0.92, LONGE_DA_CAMERA = 5;

	/** Alguém do Bando na arquibancada: onde, em que ângulo, quantos graus ele ocupa para cada lado e se está no chão. */
	private record DoBando(Vec3 lugar, double graus, double meia, boolean noChao) {}

	private final List<DoBando> doBando = new ArrayList<>();
	/** O ângulo do estandarte verde (NaN = não coube) e quantos graus ele tapa para cada lado. */
	private double mastro = Double.NaN;
	private static final double MASTRO_TAPA = 6;
	private int numero;
	/** Tarefas para daqui a N ticks (animar e tirar os números de dano). */
	private final List<Object[]> agenda = new ArrayList<>();

	/** O chão e a cerca. Depois vêm {@link #hastear} e, por último, {@link #sentar} (quem senta desvia do estandarte). */
	ArenaTerreiro(ServerLevel mundo, Vec3 camera, Vec3 meu, Vec3 adv) {
		this.mundo = mundo;
		this.tag = "ga_" + (++contador) + "_" + Integer.toHexString((int) (System.nanoTime() & 0xFFFFF));
		ATIVAS.add(tag);
		this.centro = meu.lerp(adv, 0.5);
		this.camera = camera;
		Vec3 f = new Vec3(centro.x - camera.x, 0, centro.z - camera.z);
		this.frente = f.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : f.normalize();
		this.direita = new Vec3(-frente.z, 0, frente.x);
		this.dele = direita.scale(-1);
		this.raioChao = Math.max(3.0, meu.distanceTo(adv) / 2 + 1.7);
		this.raioCerca = raioChao + 1.1;
		this.vendas = mundo.getEntitiesOfClass(Entity.class, AABB.ofSize(centro, 2 * raioCerca + 6, 6, 2 * raioCerca + 6),
				e -> e instanceof TendaEntity || e instanceof ViajanteEntity).stream().map(Entity::position).toList();
		this.noMar = !Double.isNaN(conves(mundo, centro));
		if (noMar)
			montarJangada();
		else
			montarChao();
		montarCerca();
	}

	/** O meio da roda. */
	Vec3 centro() {
		return centro;
	}

	/** Do meio até a cerca. */
	double raio() {
		return raioCerca;
	}

	static boolean ativa(Entity e) {
		for (String t : e.getTags())
			if (ATIVAS.contains(t))
				return true;
		return false;
	}

	/**
	 * Lugares da torcida em cima dos fardos. Contra indomado a do jogador ocupa a volta toda; contra alguém, cada torcida
	 * fica na metade do estandarte do seu lado. A ordem espalha a torcida pela volta toda (a fila da frente primeiro), para
	 * que mesmo meia torcida já cerque a rinha.
	 */
	List<Vec3> assentos(boolean doJogador) {
		return doJogador ? assentosJogador : assentosMestre;
	}

	/** Onde assiste cada galeto do Bando que veio, na ordem pedida (null = não achou lugar: barranco, câmera em cima). */
	List<Vec3> lugaresDoBando() {
		return doBando.stream().map(b -> b == null ? null : b.lugar()).toList();
	}

	/** Um fardo da arquibancada: o topo dele, quantos blocos tem de altura e se é do lado de quem luta, na fila da frente. */
	private record Fardo(Vec3 topo, int altura, boolean doAmigo) {}

	private final List<Fardo> fardos = new ArrayList<>();

	/** Os fardos em que um amigo do jogador pode sentar. */
	List<Vec3> fardosDoJogador() {
		return fardos.stream().filter(Fardo::doAmigo).map(Fardo::topo).toList();
	}

	/** Põe uma caixa de clique em cada fardo (o feno é só desenho: sem ela o clique passa direto). */
	void abrirArquibancada() {
		if (removida)
			return;
		for (Fardo f : fardos)
			cmd(String.format(Locale.ROOT, "summon minecraft:interaction %.3f %.3f %.3f {width:%.2ff,height:%.2ff,response:1b,Tags:[\"%s\",\"%s\"]}",
					f.topo().x, f.topo().y - f.altura(), f.topo().z, FARDO + 0.04, f.altura() + 0.02, MARCA, tag));
	}

	/** Esta entidade é um fardo clicável desta arena? */
	boolean feno(Entity e) {
		return e.getType() == net.minecraft.world.entity.EntityType.INTERACTION && e.getTags().contains(tag);
	}

	/** Passa a ser peça desta arena: some com ela. */
	void marcar(Entity e) {
		e.addTag(MARCA);
		e.addTag(tag);
	}

	/** Balão de fala que salta em cima de alguém, cada um lendo na sua língua, e some sozinho. */
	void balao(Vec3 onde, String chave) {
		if (removida)
			return;
		final String t = tag + "_f" + (++numero);
		final String[] partes = { String.format(Locale.ROOT, "{translate:\"%s\",color:\"#2B1B13\",bold:1b}", chave), "{text:\"▼\",color:\"#F6E7C4\"}" };
		for (int i = 0; i < 2; i++)
			cmd(String.format(Locale.ROOT, "summon minecraft:text_display %.3f %.3f %.3f {text:%s,billboard:\"center\",background:%d,shadow:0b,"
					+ "brightness:{sky:15,block:15},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,%.2ff,0f],"
					+ "scale:[0.3f,0.3f,0.3f]},Tags:[\"%s\",\"%s\",\"%s\"]}", onde.x, onde.y, onde.z, partes[i], i == 0 ? 0xFFF6E7C4 : 0,
					i == 0 ? 0.1 : -0.1, MARCA, tag, t + (i == 0 ? "a" : "b")));
		agendar(1, () -> {
			for (int i = 0; i < 2; i++)
				cmd(String.format(Locale.ROOT, "data merge entity @e[tag=%s,limit=1] {start_interpolation:0,interpolation_duration:4,transformation:{"
						+ "left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,%.2ff,0f],scale:[2f,2f,2f]}}",
						t + (i == 0 ? "a" : "b"), i == 0 ? 0.3 : -0.14));
		});
		agendar(50, () -> cmd("kill @e[tag=" + t + "a]"));
		agendar(50, () -> cmd("kill @e[tag=" + t + "b]"));
	}

	/** Lugares de quem assiste em pé de dentro da cerca, um em cada ponta do fundo, longe do estandarte e da luta. */
	private static final double[][] BEIRA = { { -34, -26, -48 }, { 66, 58, 76, 50 } };

	/** O lugar da beira da roda deste lado (0 o do adversário, 1 o do jogador), ou null se o terreno não deixa. */
	Vec3 beira(int lado) {
		for (double graus : BEIRA[lado]) {
			if (Math.abs(graus - mastro) < 2 * MASTRO_TAPA) // o estandarte do jogador também fica do lado de dentro
				continue;
			final Vec3 p = anel(raioCerca - 0.75, graus);
			final double y = chao(p.x, p.z);
			if (!Double.isNaN(y))
				return new Vec3(p.x, y, p.z);
		}
		return null;
	}

	// ------------------------------------------------------------------ montagem

	/** Ponto no anel de raio r, no ângulo (graus) medido da frente para o lado do jogador. */
	private Vec3 anel(double r, double graus) {
		final double a = Math.toRadians(graus);
		return centro.add(frente.scale(r * Math.cos(a))).add(dele.scale(r * Math.sin(a)));
	}

	/** Altura do chão nesta coluna, ou NaN se for muito diferente da roda (barranco, árvore) ou se alguém de passagem vende ali. */
	private double chao(double x, double z) {
		final int y = mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
		if (Math.abs(y - centro.y) > 2.2 || vendas.stream().anyMatch(v -> Math.hypot(v.x - x, v.z - z) < DA_VENDA))
			return Double.NaN;
		return noMar && Lugares.superficieDaAgua(mundo, x, z) != null ? y + CONVES : y;
	}

	/** O convés da jangada fica um dedo acima da água; uma tora tem esta grossura e quase toda ela fica embaixo. */
	private static final double CONVES = 0.1, TORA = 0.6;

	/** A altura em que se luta neste ponto do mar: a do convés. NaN se aqui há chão, ou água em que dá pé. */
	static double conves(Level mundo, Vec3 onde) {
		final BlockPos agua = Lugares.superficieDaAgua(mundo, onde.x, onde.z);
		return agua == null || Math.abs(agua.getY() + 1 - onde.y) > 2.2 ? Double.NaN : agua.getY() + 1 + CONVES;
	}

	/**
	 * No mar não há terreiro: uma jangada de toras, de ponta a ponta, segura a luta, a cerca e a arquibancada. Do lado de quem olha ela
	 * é mais curta, para não passar por baixo do barco dele. Umas barricas amarradas em volta ajudam a boiar.
	 */
	private void montarJangada() {
		final double fundo = raioCerca + 2.7, perto = raioChao + 0.8, yaw = Math.atan2(-direita.z, direita.x), y = conves(mundo, centro);
		int i = 0;
		for (double f = 0.5 - Math.floor(perto); f < fundo; f++, i++) {
			final double r = f < -1 ? perto : fundo, meia = Math.sqrt(Math.max(0.5, r * r - f * f)) + (i * 37 % 7 - 3) * 0.12;
			final Vec3 m = centro.add(frente.scale(f));
			bloco(i % 4 == 2 ? "stripped_oak_log" : "stripped_spruce_log", ",Properties:{axis:\"x\"}", m.x, y - TORA - (i % 3) * 0.012, m.z, 2 * meia, TORA, 0.97, yaw, 0, true);
		}
		for (int lado : new int[] { -1, 1 }) { // as duas vigas que prendem as toras
			final Vec3 v = centro.add(direita.scale(lado * (raioCerca + 0.5))).add(frente.scale(0.6));
			bloco("dark_oak_log", ",Properties:{axis:\"z\"}", v.x, y - 0.05, v.z, 0.3, 0.16, 1.25 * raioCerca, yaw, 0, true);
		}
		for (double graus : new double[] { -84, -28, 22, 63, 97 }) {
			final Vec3 b = anel(fundo + 0.55, graus);
			bloco("barrel", ",Properties:{facing:\"up\"}", b.x, y - 0.75, b.z, 0.9, 0.95, 0.9, Math.toRadians(graus), 0.12, true);
		}
	}

	/** Quem lança de dentro da água ganha uma barrica para sentar e ver a luta. Ela some com a arena, e ele volta para a água. */
	void barrica(ServerPlayer p) {
		final BlockPos agua = Lugares.superficieDaAgua(mundo, p.getX(), p.getZ());
		final Entity cadeira = agua == null || Math.abs(agua.getY() - p.getY()) > 2.5 ? null : EntityType.ITEM_DISPLAY.create(mundo, EntitySpawnReason.TRIGGERED);
		if (cadeira == null)
			return;
		final double y = agua.getY() + 0.3;
		cadeira.snapTo(p.getX(), y + 0.97, p.getZ(), 0, 0);
		marcar(cadeira);
		mundo.addFreshEntity(cadeira);
		if (p.startRiding(cadeira, true, true))
			bloco("barrel", ",Properties:{facing:\"up\"}", p.getX(), y, p.getZ(), 0.9, 0.95, 0.9, 0, 0, true);
	}

	private void montarChao() {
		final int cx = (int) Math.floor(centro.x), cz = (int) Math.floor(centro.z), r = (int) Math.ceil(raioChao);
		for (int dx = -r; dx <= r; dx++)
			for (int dz = -r; dz <= r; dz++) {
				final double x = cx + dx + 0.5, z = cz + dz + 0.5;
				final double d = Math.hypot(x - centro.x, z - centro.z);
				if (d > raioChao)
					continue;
				final double y = chao(x, z);
				if (Double.isNaN(y))
					continue;
				// terra batida no meio, barro na borda; no Fim, a pedra de lá
				final boolean borda = d > raioChao - 0.9, outro = (dx * 7 + dz * 3) % 5 == 0;
				final String bloco = noFim() ? borda ? "purpur_block" : outro ? "end_stone" : "end_stone_bricks" : borda ? "packed_mud" : outro ? "rooted_dirt" : "coarse_dirt";
				bloco(bloco, "", cx + dx, y + 0.002, cz + dz, 1, 0.04, 1, 0, 0, false);
			}
	}

	/** A luta é em cima da água: no lugar da terra batida, uma jangada. */
	private final boolean noMar;

	private boolean noFim() {
		return mundo.dimension() == Level.END;
	}

	private void montarCerca() {
		final String mourao = noFim() ? "purpur_pillar" : "oak_log", travessa = noFim() ? "stripped_birch_log" : "stripped_oak_log";
		final List<Vec3> postes = new ArrayList<>();
		for (double g = -110; g <= 110.1; g += 15)
			postes.add(anel(raioCerca, g));
		Vec3 antes = null;
		for (Vec3 p : postes) {
			final double y = chao(p.x, p.z);
			if (Double.isNaN(y)) {
				antes = null;
				continue;
			}
			final Vec3 base = new Vec3(p.x, y, p.z);
			bloco(mourao, "", base.x, base.y, base.z, 0.2, 1.15, 0.2, 0, 0, true);
			if (antes != null) {
				// duas travessas entre este mourão e o anterior
				final Vec3 meio = antes.lerp(base, 0.5);
				final double len = Math.hypot(base.x - antes.x, base.z - antes.z);
				final double yaw = Math.atan2(-(base.z - antes.z), base.x - antes.x);
				for (double h : new double[] { 0.45, 0.9 })
					bloco(travessa, "", meio.x, meio.y + h, meio.z, len, 0.1, 0.08, yaw, 0, true);
			}
			antes = base;
		}
	}

	/** O mastro do jogador fica do lado de dentro da cerca, que atrás dela tapava o pano, o desenho e o nome. */
	private static final double DENTRO = 0.35;
	/** O lado do desenho, e de quanto abaixo da travessa ele e a tábua do nome começam. */
	private static final double DESENHO = 0.66, DESENHO_CAI = 0.2, PLACA_CAI = DESENHO_CAI + DESENHO + 0.08;
	/** O desenho se afasta um dedo do pano embaixo: virado um pouco para cima, pega a luz do céu e a cor sai clara, como no leque. */
	private static final double DEITA = 14;
	/** A tábua do nome fica à frente do pano, acompanhando a cerca atrás dela. */
	private static final double PLACA_FRENTE = 0.5, FOLGA_DA_CERCA = 0.3, LETRA = 0.025, MOLDURA = 0.035;
	/** O pano escolhido e a tábua pegam a luz da lanterna: de noite ainda se vê de que cor são. */
	private static final String LUZ = "brightness:{sky:15,block:9},";

	/**
	 * Os dois cantos da rinha (07/12): um mastro com lanterna de cada lado, atrás da luta, com um estandarte de pano
	 * pendurado numa travessa e ponta em losango. O do adversário (à direita de quem olha) é vermelho, com um emblema
	 * dourado. O do jogador (à esquerda) tem o pano, o desenho e o nome que ele escolheu no Galetário ({@link Estandarte}) e é
	 * coroado pelas sete plumas dos Mestres (ideia 19): fica no pedaço da cerca em que ninguém o tapa e na altura em que os
	 * cartões da tela não o cobrem. Em terreno torto nenhum dos dois aparece.
	 *
	 * @param pessoa o adversário de carne e osso, que assiste de dentro da roda (null contra indomado)
	 */
	void hastear(ServerPlayer jogador, Entity meu, Entity adv, Entity pessoa) {
		final Vec3 olho = jogador.getEyePosition();
		final Estandarte seu = Estandarte.de(jogador);
		final String nome = Estandarte.naArena(jogador);
		final List<double[]> naFrente = new ArrayList<>(List.of(vulto(olho, meu, adv), vulto(olho, adv, meu)));
		if (pessoa != null)
			naFrente.add(vulto(olho, pessoa, pessoa));
		final double raio = raioCerca - DENTRO;
		double melhor = -1, graus = 40;
		for (int g = -10; g <= 85; g += 5) {
			final Vec3 p = anel(raio, g);
			if (Double.isNaN(chao(p.x, p.z)))
				continue;
			final double alto = altoDoLeque(jogador, p), topo = alto - 0.1;
			// primeiro as plumas; entre dois lugares bons para elas, o que mostra o pano e o nome; e então o mais perto do canto
			final double v = Math.round(20 * aparece(olho, jogador.getYRot(), pontosDoLeque(p.add(0, alto, 0), tamanhoDoLeque(olho, p)), naFrente))
					+ 0.5 * aparece(olho, jogador.getYRot(), pontosDaFaixa(p.add(0, topo - DESENHO_CAI - DESENHO, 0), direita, DESENHO), naFrente)
					+ (nome.isEmpty() ? 0 : 0.4 * aparece(olho, jogador.getYRot(), pontosDaFaixa(p.add(0, topo - PLACA_CAI - 0.45, 0), ladoDaPlaca(p, larguraDaPlaca(nome, letra(olho, p))), larguraDaPlaca(nome, letra(olho, p))), naFrente))
					- Math.abs(g - 40) * 0.002;
			if (v > melhor) {
				melhor = v;
				graus = g;
			}
		}
		final Vec3 a = anel(raioCerca + 0.3, -52), b = anel(raio, graus);
		final double ya = chao(a.x, a.z), yb = chao(b.x, b.z);
		if (Double.isNaN(ya) || Double.isNaN(yb))
			return;
		this.mastro = graus;
		estandarte(null, new Vec3(a.x, ya, a.z), 3.8);
		final Vec3 pe = new Vec3(b.x, yb, b.z);
		final double alto = altoDoLeque(jogador, b);
		estandarte(seu, pe, alto);
		final int recorde = br.galetocraft.desafio.Escada.de(jogador).recorde();
		if (recorde > 0)
			amarrar(br.galetocraft.desafio.Fita.de(recorde).bloco, pe, alto);
		br.galetocraft.mestre.LequeDePlumas.montar(mundo, pe.add(0, alto - 0.02, 0).subtract(frente.scale(0.2)), frente, tamanhoDoLeque(olho, b),
				jogador, MARCA, tag);
		if (!nome.isEmpty())
			placa(nome, pe.add(0, alto - 0.1 - PLACA_CAI, 0), letra(olho, b));
	}

	/** Um mastro com o pano na frente, virado para a câmera; o do jogador leva o leque em cima e a lanterna pendurada na ponta. {@code seu} é null no do adversário. */
	private void estandarte(Estandarte seu, Vec3 m, double alto) {
		final boolean doJogador = seu != null;
		final String pano = doJogador ? seu.pano() : "red_wool";
		final double larg = 0.8, comp = Math.min(1.45, alto - 0.45), lado = larg / Math.sqrt(2), emblema = 0.22, yaw = Math.atan2(-direita.z, direita.x);
		final Vec3 f = m.subtract(frente.scale(0.17)), e = m.subtract(frente.scale(0.2));
		final double topo = m.y + alto - (doJogador ? 0.1 : 0.3);
		bloco("oak_log", "", m.x, m.y, m.z, 0.24, alto, 0.24, 0, 0, true);
		if (doJogador) {
			final Vec3 l = f.add(dele.scale(larg / 2 + 0.36));
			bloco("lantern", ",Properties:{hanging:\"true\"}", l.x, topo - 0.6, l.z, 0.6, 0.6, 0.6, 0, 0, true);
		} else
			bloco("lantern", "", m.x, m.y + alto, m.z, 0.7, 0.7, 0.7, 0, 0, true);
		bloco("dark_oak_planks", "", f.x, topo, f.z, larg + (doJogador ? 0.9 : 0.2), 0.08, 0.08, yaw, 0, true);
		luz = doJogador ? LUZ : "";
		bloco(pano, "", f.x, topo - comp, f.z, larg, comp, 0.04, yaw, 0, true);
		bloco(pano, "", f.x, topo - comp - lado / 2, f.z, lado, lado, 0.04, yaw, Math.PI / 4, true);
		luz = "";
		bloco("gold_block", "", e.x, topo - 0.16, e.z, larg, 0.06, 0.02, yaw, 0, true);
		if (doJogador)
			figura(seu.figura(), e.add(0, topo - DESENHO_CAI - DESENHO / 2 - e.y, 0));
		else
			bloco("gold_block", "", e.x, topo - comp * 0.5 - emblema / 2, e.z, emblema, emblema, 0.02, yaw, Math.PI / 4, true);
	}

	/** O desenho escolhido, estampado no pano com o meio neste ponto. É um item só de exibição, com o modelo escolhido pela marca (items/estandarte.json). */
	private void figura(String nome, Vec3 noPano) {
		final Vec3 meio = noPano.subtract(frente.scale(DESENHO / 2 * Math.sin(Math.toRadians(DEITA))));
		cmd(String.format(Locale.ROOT, "summon minecraft:item_display %.3f %.3f %.3f {item_display:\"none\",Rotation:[%.2ff,%.1ff],Tags:[\"%s\",\"%s\",\"%s\"],"
				+ "item:{id:\"minecraft:feather\",count:1,components:{\"minecraft:item_model\":\"galetocraft:estandarte\",\"minecraft:custom_model_data\":{strings:[\"%s\"]}}},"
				+ "brightness:{sky:15,block:15},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[%.3ff,%.3ff,0.4f]}}",
				meio.x, meio.y, meio.z, Math.toDegrees(Math.atan2(-frente.x, frente.z)), DEITA, MARCA, tag, MARCA_FIGURA, nome, DESENHO, DESENHO));
	}

	/** O nome do terreiro numa tábua pregada à frente do mastro, com o alto nesta altura, acompanhando a cerca. */
	private void placa(String nome, Vec3 noMastro, double letra) {
		final double larg = larguraDaPlaca(nome, letra), alta = 11 * LETRA * letra;
		final Vec3 ladoDela = ladoDaPlaca(noMastro, larg), costas = new Vec3(ladoDela.z, 0, -ladoDela.x);
		final double yaw = Math.atan2(-ladoDela.z, ladoDela.x), meiaVolta = Math.atan2(-costas.x, -costas.z) / 2;
		final Vec3 p = noMastro.subtract(paraFora(noMastro).scale(PLACA_FRENTE)).add(0, -alta, 0), t = p.subtract(costas.scale(0.045));
		luz = LUZ;
		bloco("gold_block", "", p.x, p.y - MOLDURA, p.z, larg + 2 * MOLDURA, alta + 2 * MOLDURA, 0.03, yaw, 0, true);
		bloco("dark_oak_planks", "", p.x, p.y, p.z, larg, alta, 0.05, yaw, 0, true);
		luz = "";
		final String texto = Estandarte.pronto(nome) ? "{translate:\"galetocraft.estandarte.nome." + nome.substring(1) + "\",color:\"#FFF1CF\"}"
				: "{text:" + net.minecraft.nbt.StringTag.quoteAndEscape(nome) + ",color:\"#FFF1CF\"}";
		// o giro vai na transformação: o da entidade é arredondado na rede, e a ponta do texto entraria na tábua
		cmd(String.format(Locale.ROOT, "summon minecraft:text_display %.3f %.3f %.3f {text:%s,line_width:1000,background:0,shadow:1b,brightness:{sky:15,block:15},"
				+ "transformation:{left_rotation:[0f,%.5ff,0f,%.5ff],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[%.3ff,%.3ff,%.3ff]},Tags:[\"%s\",\"%s\",\"%s\"]}",
				t.x, p.y + 0.5 * LETRA * letra, t.z, texto, Math.sin(meiaVolta), Math.cos(meiaVolta), letra, letra, letra, MARCA, tag, MARCA_NOME));
	}

	/** Marcas do desenho e do nome, para achar a peça (as cenas de teste olham por elas). */
	static final String MARCA_FIGURA = "galetocraft_estandarte_desenho", MARCA_NOME = "galetocraft_estandarte_nome";

	private Vec3 paraFora(Vec3 p) {
		return p.subtract(centro).multiply(1, 0, 1).normalize();
	}

	/** Para que lado a tábua do nome se estende: acompanha a cerca, virada para a câmera o quanto dá sem a ponta entrar nela. */
	private Vec3 ladoDaPlaca(Vec3 noMastro, double larg) {
		final Vec3 fora = paraFora(noMastro), aoLongo = new Vec3(-fora.z, 0, fora.x);
		final double r = noMastro.subtract(centro).horizontalDistance() - PLACA_FRENTE, meia = larg / 2 + MOLDURA, livre = raioCerca - FOLGA_DA_CERCA;
		final double cabe = Math.asin(Math.max(0, Math.min(1, (livre * livre - r * r - meia * meia) / (2 * r * meia))));
		final double falta = Math.atan2(aoLongo.z * direita.x - aoLongo.x * direita.z, aoLongo.dot(direita)); // o giro até ficar de frente para a câmera
		return aoLongo.yRot((float) Math.max(-cabe, Math.min(cabe, falta)));
	}

	/** O tamanho da letra do nome: quanto mais longe da câmera, maior, para se ler do mesmo jeito. */
	private static double letra(Vec3 olho, Vec3 p) {
		return Math.max(1, Math.min(1.6, 0.15 * Math.hypot(p.x - olho.x, p.z - olho.z)));
	}

	/** A tábua cabe o nome na língua de quem quer que olhe. */
	private static double larguraDaPlaca(String nome, double letra) {
		final int l = Estandarte.pronto(nome) ? java.util.Arrays.stream(br.galetocraft.texto.Textos.Lingua.values())
				.mapToInt(x -> Estandarte.largura(br.galetocraft.texto.Textos.em(x, "estandarte.nome." + nome.substring(1)))).max().orElse(0) : Estandarte.largura(nome);
		return (l + 8) * LETRA * letra;
	}

	/** A fita do recorde na escada do galinheiro (ideia 25), numa tabuinha escura pendurada na ponta da travessa que sobra do outro lado da lanterna. */
	private void amarrar(String pano, Vec3 m, double alto) {
		final double yaw = Math.atan2(-direita.z, direita.x), y = m.y + alto - 0.42;
		final Vec3 meio = m.subtract(dele.scale(0.76)), no = meio.subtract(frente.scale(0.25)), tabua = meio.subtract(frente.scale(0.17));
		bloco("dark_oak_planks", "", tabua.x, y - 0.5, tabua.z, 0.62, 0.8, 0.05, yaw, 0, true);
		for (int lado : new int[] { -1, 1 }) {
			final Vec3 alca = no.add(direita.scale(0.16 * lado)), ponta = no.add(direita.scale(0.1 * lado));
			bloco(pano, "", alca.x, y, alca.z, 0.25, 0.18, 0.05, yaw, 0.35 * lado, true);
			bloco(pano, "", ponta.x, y - (lado < 0 ? 0.42 : 0.35), ponta.z, 0.12, lado < 0 ? 0.46 : 0.39, 0.04, yaw, 0.22 * lado, true);
		}
		final Vec3 frenteDoNo = no.subtract(frente.scale(0.03));
		bloco(pano, "", frenteDoNo.x, y + 0.01, frenteDoNo.z, 0.13, 0.15, 0.08, yaw, 0, true);
	}

	/** Os cartões de cima ocupam a tela até este tanto de graus acima do meio (tela 16:9 no campo de visão padrão). */
	private static final double CARTOES_GRAUS = 18, MEIA_TELA_GRAUS = 48;

	/** Do nó à ponta das plumas, em blocos: quanto mais longe da câmera, maior, para os símbolos se lerem do mesmo jeito. */
	private static double tamanhoDoLeque(Vec3 olho, Vec3 p) {
		return Math.max(1.3, Math.min(1.9, 0.16 * Math.hypot(p.x - olho.x, p.z - olho.z)));
	}

	/** Altura da travessa do jogador neste ponto da cerca: a maior em que o leque inteiro ainda fica abaixo dos cartões da tela. */
	private static double altoDoLeque(ServerPlayer jogador, Vec3 p) {
		final Vec3 olho = jogador.getEyePosition();
		final double longe = Math.hypot(p.x - olho.x, p.z - olho.z);
		final double topo = olho.y - p.y + longe * Math.tan(Math.toRadians(CARTOES_GRAUS - jogador.getXRot()));
		return Math.max(1.5, Math.min(3.2, topo - tamanhoDoLeque(olho, p)));
	}

	/**
	 * O pedaço da vista que alguém tapa, medido do olho: {meio, de, até, topo} em graus. Num galeto que olha para o outro, a
	 * cauda tapa bem mais que o bico.
	 */
	private static double[] vulto(Vec3 olho, Entity quem, Entity outro) {
		final boolean galeto = quem != outro;
		final double h = quem.getBbHeight(), lado = galeto ? 0.25 * h : 0.45;
		final Vec3 rumo = galeto ? outro.position().subtract(quem.position()).multiply(1, 0, 1).normalize() : new Vec3(0, 0, 1);
		final Vec3 deLado = new Vec3(-rumo.z, 0, rumo.x);
		final double meio = azimute(olho, quem.position());
		double de = 0, ate = 0;
		for (double k : galeto ? new double[] { -0.95 * h, -0.5 * h, 0, 0.3 * h } : new double[] { -0.45, 0.45 })
			for (double l : new double[] { -lado, lado }) {
				final double a = net.minecraft.util.Mth.wrapDegrees(azimute(olho, quem.position().add(rumo.scale(k)).add(deLado.scale(l))) - meio);
				de = Math.min(de, a);
				ate = Math.max(ate, a);
			}
		return new double[] { meio, de, ate, elevacao(olho, quem.position().add(0, h, 0)) };
	}

	/** Os pontos do leque com o nó em {@code no}: três por pluma. */
	private List<Vec3> pontosDoLeque(Vec3 no, double tam) {
		final List<Vec3> l = new ArrayList<>();
		for (int i = -3; i <= 3; i++)
			for (double r : new double[] { 0.45, 0.75, 0.97 }) {
				final double a = Math.toRadians(i * 24);
				l.add(no.add(direita.scale(Math.sin(a) * tam * r)).add(0, Math.cos(a) * tam * r, 0));
			}
		return l;
	}

	/** Cinco pontos ao longo de uma peça deitada, com o meio em {@code meio}. */
	private static List<Vec3> pontosDaFaixa(Vec3 meio, Vec3 lado, double larg) {
		return java.util.stream.DoubleStream.of(-0.45, -0.22, 0, 0.22, 0.45).mapToObj(k -> meio.add(lado.scale(k * larg))).toList();
	}

	/** Quanto destes pontos aparece na tela (0 a 1): fora dela ou atrás de alguém não conta. */
	private static double aparece(Vec3 olho, double giro, List<Vec3> pontos, List<double[]> naFrente) {
		int vistos = 0;
		for (Vec3 p : pontos) {
			final double az = azimute(olho, p);
			boolean livre = Math.abs(net.minecraft.util.Mth.wrapDegrees(az - giro)) < MEIA_TELA_GRAUS;
			for (double[] v : naFrente) {
				final double d = net.minecraft.util.Mth.wrapDegrees(az - v[0]);
				livre &= d < v[1] || d > v[2] || elevacao(olho, p) > v[3];
			}
			if (livre)
				vistos++;
		}
		return vistos / (double) pontos.size();
	}

	private static double azimute(Vec3 olho, Vec3 p) {
		return Math.toDegrees(Math.atan2(olho.x - p.x, p.z - olho.z));
	}

	private static double elevacao(Vec3 olho, Vec3 p) {
		return Math.toDegrees(Math.atan2(p.y - olho.y, Math.hypot(p.x - olho.x, p.z - olho.z)));
	}

	/**
	 * A arquibancada: primeiro os lugares do Bando, depois o feno com a torcida em volta deles.
	 *
	 * @param bando o tamanho de cada galeto do Bando que vai assistir, na ordem dele
	 */
	void sentar(boolean contraAlguem, List<EntityDimensions> bando) {
		acomodar(bando);
		montarArquibancada(contraAlguem);
	}

	/** Reserva os lugares do Bando antes de montar o feno: primeiro os grandes, que precisam de vaga no chão. */
	private void acomodar(List<EntityDimensions> bando) {
		doBando.addAll(java.util.Collections.nCopies(bando.size(), null));
		for (boolean grandes : new boolean[] { true, false })
			for (int i = 0; i < bando.size(); i++)
				if (bando.get(i).height() > ALTO == grandes)
					doBando.set(i, lugarPara(bando.get(i), grandes, grandes ? NO_CHAO : NO_FENO));
	}

	private DoBando lugarPara(EntityDimensions corpo, boolean noChao, double[] preferidos) {
		// o grandalhão encosta o peito na cerca; o pequeno senta no fardo da frente
		final double raio = noChao ? raioCerca + 0.45 + corpo.width() / 2 : raioCerca + 1.0;
		final double meia = Math.toDegrees((noChao ? corpo.width() / 2 + 0.15 : FARDO / 2) / raio);
		for (double graus : preferidos) {
			if (Math.abs(graus - mastro) < meia + MASTRO_TAPA)
				continue;
			final Vec3 p = anel(raio, graus);
			final double y = chao(p.x, p.z);
			if (!Double.isNaN(y) && Math.hypot(p.x - camera.x, p.z - camera.z) >= (noChao ? LONGE_DA_CAMERA : 0)
					&& doBando.stream().noneMatch(b -> b != null && Math.abs(b.graus() - graus) < b.meia() + meia))
				return new DoBando(new Vec3(p.x, noChao ? y : y + 1, p.z), graus, meia, noChao);
		}
		return null;
	}

	/**
	 * A torcida em círculo em volta do combate (pedido do dono em 07/12): atrás e dos lados, de −114° a +114°, sentada
	 * na arquibancada de fardos de feno atrás da cerca (2 fileiras, a de trás com 2 fardos); na frente, onde não há
	 * cerca, no chão, menos perto da câmera. A ordem espalha a torcida pela volta toda (a fila de dentro primeiro), para
	 * que ela vá chegando por todos os lados conforme a barra sobe. Contra alguém, a metade da esquerda, a do estandarte verde, é do jogador.
	 * Onde um grandalhão do Bando está de pé não há feno; onde um pequeno senta, o fardo de trás fica sem galinha.
	 */
	private void montarArquibancada(boolean comMestre) {
		final List<double[]> dentro = new ArrayList<>(), fora = new ArrayList<>(); // {x, y, z, ângulo}
		for (int fila = 0; fila < 2; fila++) {
			final List<double[]> anelFila = fila == 0 ? dentro : fora;
			// atrás e dos lados: arquibancada
			for (double graus = -114; graus <= 114.1; graus += 12) {
				final double g = graus, raio = raioCerca + 1.0 + 0.95 * fila, meioFardo = Math.toDegrees(FARDO / 2 / raio);
				final Vec3 p = anel(raio, g);
				final double y = chao(p.x, p.z);
				if (Double.isNaN(y) || doBando.stream().anyMatch(b -> b != null && b.noChao() && Math.abs(b.graus() - g) < b.meia() + meioFardo))
					continue;
				for (int f = 0; f <= fila; f++)
					bloco("hay_block", "", p.x, y + f, p.z, FARDO, 1, FARDO, 0, 0, true);
				final boolean comDono = doBando.stream().anyMatch(b -> b != null && !b.noChao() && Math.abs(b.graus() - g) < 1);
				fardos.add(new Fardo(new Vec3(p.x, y + fila + 1, p.z), fila + 1, fila == 0 && !comDono && (!comMestre || norm(g) <= 180)));
				if (doBando.stream().noneMatch(b -> b != null && !b.noChao() && Math.abs(b.graus() - g) < 1))
					anelFila.add(new double[] { p.x, y + fila + 1, p.z, g });
			}
			// na frente: no chão, fechando o círculo, mas longe da câmera (perto dela a galinha vira um bloco enorme
			// tapando a luta; conferido no jogo em 07/12)
			for (double graus = 126; graus <= 234.1; graus += 12) {
				final Vec3 p = anel(raioCerca + 0.3 + 0.8 * fila, graus);
				if (Math.hypot(p.x - camera.x, p.z - camera.z) < 5.4)
					continue;
				final double y = chao(p.x, p.z);
				if (!Double.isNaN(y))
					anelFila.add(new double[] { p.x, y, p.z, graus });
			}
		}
		for (List<double[]> anelFila : List.of(dentro, fora)) {
			anelFila.sort((a, b) -> Double.compare(norm(a[3]), norm(b[3])));
			final int n = anelFila.size();
			if (n == 0)
				continue;
			// passo perto de 0,38·n e sem divisor comum com n: visita todos, sempre longe do anterior
			int passo = Math.max(1, (int) Math.round(n * 0.38));
			while (mdc(passo, n) != 1)
				passo++;
			for (int k = 0; k < n; k++) {
				final double[] a = anelFila.get((k * passo) % n);
				final Vec3 v = new Vec3(a[0], a[1], a[2]);
				final boolean doJogador = !comMestre || norm(a[3]) <= 180;
				(doJogador ? assentosJogador : assentosMestre).add(v);
			}
		}
	}

	/** Ângulo em 0..360 (0 = atrás da luta, 90 = lado do jogador, 180 = câmera). */
	private static double norm(double graus) {
		return ((graus % 360) + 360) % 360;
	}

	private static int mdc(int a, int b) {
		return b == 0 ? a : mdc(b, a % b);
	}

	// ------------------------------------------------------------------ números flutuantes

	/** Número de dano (vermelho) ou de cura (verde) que sobe de cima do galeto e some, para quem assiste: quem luta o vê na própria tela. */
	void numero(Entity alvo, String texto, int cor) {
		if (removida || alvo == null || !alvo.isAlive() || mundo.players().stream().noneMatch(p -> !GerenciadorRinhas.emRinha(p) && p.distanceToSqr(alvo) < 48 * 48))
			return;
		final String t = tag + "_n" + (++numero);
		final double y = alvo.getY() + alvo.getBbHeight() + 0.25;
		cmd(String.format(Locale.ROOT,
				"summon minecraft:text_display %.3f %.3f %.3f {text:{text:\"%s\",color:\"#%06X\",bold:1b},billboard:\"center\","
						+ "background:0,shadow:1b,transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],"
						+ "translation:[0f,0f,0f],scale:[1.8f,1.8f,1.8f]},Tags:[\"%s\",\"%s\",\"%s\"]}",
				alvo.getX(), y, alvo.getZ(), texto, cor & 0xFFFFFF, MARCA, tag, t));
		agendar(1, () -> cmd("data merge entity @e[tag=" + t + ",limit=1] {start_interpolation:0,interpolation_duration:22,"
				+ "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0.9f,0f],"
				+ "scale:[1.3f,1.3f,1.3f]}}"));
		agendar(28, () -> cmd("kill @e[tag=" + t + "]"));
	}

	/** A Rinha acabou: nada mais é montado (as peças novas ficariam órfãs no mundo). */
	private boolean removida;

	private void agendar(int ticks, Runnable r) {
		agenda.add(new Object[] { ticks, r });
	}

	void tick() {
		for (int i = agenda.size() - 1; i >= 0; i--) {
			final Object[] a = agenda.get(i);
			final int t = (Integer) a[0] - 1;
			if (t <= 0) {
				agenda.remove(i);
				((Runnable) a[1]).run();
			} else
				a[0] = t;
		}
	}

	/** Fim da Rinha: desmonta tudo desta arena. */
	void remover() {
		removida = true;
		agenda.clear();
		cmd("kill @e[tag=" + tag + "]");
		ATIVAS.remove(tag);
	}

	// ------------------------------------------------------------------ peças

	/**
	 * Uma peça de bloco. Com {@code centrado}, (x, y, z) é o meio da base da peça e ela gira em torno do próprio centro
	 * (yaw em volta do eixo vertical, depois "inclinacao" em volta do eixo z local); sem, (x, y, z) é o canto.
	 */
	private void bloco(String bloco, String props, double x, double y, double z, double sx, double sy, double sz, double yaw,
			double inclinacao, boolean centrado) {
		// rotação: q = Ry(yaw) · Rz(inclinacao)
		final double cy = Math.cos(yaw / 2), syw = Math.sin(yaw / 2), cz = Math.cos(inclinacao / 2), szw = Math.sin(inclinacao / 2);
		final double qx = syw * szw, qy = syw * cz, qz = cy * szw, qw = cy * cz;
		double tx = 0, ty = 0, tz = 0;
		if (centrado) {
			// leva o centro da caixa escalada (sx/2, sy/2, sz/2) para a origem, girado; a base fica em y
			final double[] c = girar(sx / 2, sy / 2, sz / 2, yaw, inclinacao);
			tx = -c[0];
			ty = -c[1] + sy / 2;
			tz = -c[2];
		}
		cmd(String.format(Locale.ROOT,
				"summon minecraft:block_display %.3f %.3f %.3f {block_state:{Name:\"minecraft:%s\"%s},transformation:{"
						+ "left_rotation:[%.5ff,%.5ff,%.5ff,%.5ff],right_rotation:[0f,0f,0f,1f],translation:[%.4ff,%.4ff,%.4ff],"
						+ "scale:[%.4ff,%.4ff,%.4ff]},%sTags:[\"%s\",\"%s\"]}",
				x, y, z, bloco, props, qx, qy, qz, qw, tx, ty, tz, sx, sy, sz, luz, MARCA, tag));
	}

	/** Luz própria das próximas peças de bloco (vazio = a do lugar). */
	private String luz = "";

	/** Gira (a, b, c): primeiro em volta de z (inclinação), depois em volta de y (yaw). */
	private static double[] girar(double a, double b, double c, double yaw, double inclinacao) {
		final double ci = Math.cos(inclinacao), si = Math.sin(inclinacao);
		final double x1 = a * ci - b * si, y1 = a * si + b * ci, z1 = c;
		final double cyw = Math.cos(yaw), syw = Math.sin(yaw);
		return new double[] { x1 * cyw + z1 * syw, y1, -x1 * syw + z1 * cyw };
	}

	private void cmd(String c) {
		final MinecraftServer s = mundo.getServer();
		if (s == null)
			return;
		final CommandSourceStack fonte = s.createCommandSourceStack().withLevel(mundo).withSuppressedOutput();
		s.getCommands().performPrefixedCommand(fonte, c);
	}
}
