package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import br.galetocraft.mapa.Lugares;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.Vilas;
import br.galetocraft.vila.passagem.Passagem;
import br.galetocraft.vila.passagem.TendaEntity;
import br.galetocraft.vila.passagem.ViajanteEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BellBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A parte da {@link PassagemCena} que cuida da feira do sino: as barracas, o dia inteiro dela, o sino posto e tirado e uma vila do Minecraft. */
final class FeiraNoPalco {
	static final BlockPos SINO = new BlockPos(0, -60, 11);

	private final Palco palco;

	FeiraNoPalco(Palco palco) {
		this.palco = palco;
	}

	// ---------------------------------------------------------------- as barracas uma a uma

	/** As doze barracas, de frente e de trás, e a trouxa nas costas de quem chega. */
	void barracas() {
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.fazerNoCliente(mc -> mc.options.fov().set(50));
		final List<Oficio> todos = Stream.of(Oficio.values()).filter(o -> o != Oficio.MORADOR && o != Oficio.MASCATE && o != Oficio.REGATAO).toList();
		palco.conferirIgual(12, todos.size(), "ofícios com barraca");
		for (int f = 0; f < 3; f++) {
			final List<Oficio> fila = todos.subList(f * 4, f * 4 + 4);
			vitrine(fila, true);
			palco.comando("tp @p 0.5 -60 -0.5 0 0");
			palco.esperar(10);
			palco.foto("barracas_" + (f + 1));
			palco.comando("tp @p -5.5 -58.6 3 -38 12");
			palco.fazerNoServidor(p -> p.setNoGravity(true));
			palco.esperar(6);
			palco.foto("barracas_" + (f + 1) + "_lado");
			palco.fazerNoServidor(p -> p.setNoGravity(false));
			if (f == 0) {
				palco.comando("tp @p 1.5 -60 14.5 168 4");
				palco.esperar(6);
				palco.foto("barracas_tras");
				PassagemCena.hora(palco, 16000); // o lampião de cada uma aceso
				palco.comando("tp @p 0.5 -60 0.5 0 0");
				palco.esperar(10);
				palco.foto("barracas_noite");
				PassagemCena.hora(palco, 2000);
			}
			palco.semNinguem();
		}
		vitrine(todos.subList(0, 4), false);
		palco.comando("tp @p 0.5 -60 2.5 0 4");
		palco.esperar(6);
		palco.foto("trouxas_frente");
		palco.comando("tp @p 1.5 -60 12.5 170 4");
		palco.esperar(6);
		palco.foto("trouxas_costas");
		palco.semNinguem();
	}

	private void vitrine(List<Oficio> fila, boolean armada) {
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < fila.size(); i++)
				Passagem.testeVitrine((ServerLevel) p.level(), fila.get(i), i % fila.get(i).corpos, new Vec3(5.5 - i * 3.4, -60, armada ? 7.5 : 6.5), 180, armada);
		});
	}

	// ---------------------------------------------------------------- o dia de uma feira

	void feira() {
		palco.comando("setblock 0 -60 11 minecraft:bell[facing=north,attachment=floor]");
		for (int x : new int[] { -9, 9 }) // o terreiro tem cerca e uma porta: ninguém arma nelas
			palco.comando("fill " + x + " -60 6 " + x + " -60 14 minecraft:oak_fence");
		palco.comando("fill -20 -61 -8 20 -61 30 minecraft:grass_block replace minecraft:dirt"); // o que outra parte deixou pelado voltaria a ter grama no meio da feira
		palco.comando("fill 4 -61 13 8 -58 17 minecraft:spruce_planks"); // uma casa de telhado reto, bem onde caberia uma barraca
		palco.esperar(5);
		final Map<BlockPos, BlockState> antes = blocos();
		final int vem = abrir(palco, SINO);
		palco.conferir(vem == 3 || vem == 4, "a feira tem três ou quatro feirantes (" + vem + ")");
		palco.comando("tp @p 0.5 -60 1.5 0 0");
		palco.conferir(PassagemCena.correrAte(palco, 600, () -> gente(SINO).size() == vem), "todos a caminho (" + gente(SINO).size() + ")");
		palco.conferir(palco.noServidor(p -> feirantes(p, SINO).stream().allMatch(v -> v.comTrouxa() || v.noPosto())), "com a barraca enrolada nas costas");
		final List<String> nomes = palco.noServidor(p -> feirantes(p, SINO).stream().map(v -> v.getName().getString().replaceFirst("^(Seu|Dona) ", "")).distinct().toList());
		palco.conferirIgual(vem, nomes.size(), "cada um com o seu nome " + nomes);
		PassagemCena.correrAte(palco, 900, () -> palco.noServidor(p -> feirantes(p, SINO).stream().anyMatch(v -> v.distanceTo(p) < 17)));
		palco.comando("tp @p 0.5 -60 1.5 0 0");
		palco.fazerNoServidor(p -> feirantes(p, SINO).stream().min(java.util.Comparator.comparingDouble(v -> v.distanceTo(p))).ifPresent(
				v -> p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, v.getEyePosition())));
		palco.esperar(4);
		palco.foto("feira_1_chegando");
		palco.comando("tp @p 0.5 -60 1.5 0 0");
		palco.conferir(PassagemCena.correrAte(palco, 3000, this::tocando), "o primeiro que chega toca o sino");
		palco.esperar(4);
		palco.foto("feira_2_sino");
		palco.conferir(palco.noServidor(p -> Lugares.de(p).stream().anyMatch(l -> l.tipo().equals("mascate") && l.onde().equals(SINO))), "a feira entra no mapa, no lugar do sino");
		PassagemCena.correrAte(palco, 1200, () -> palco.noServidor(p -> feirantes(p, SINO).stream().anyMatch(v -> Passagem.testeMomento(v).equals("ARMANDO"))));
		palco.esperar(30);
		palco.foto("feira_3_armando");
		palco.conferir(PassagemCena.correrAte(palco, 3000, () -> vendendo(vem)), "as " + vem + " barracas armadas " + momentos());
		conferirCantos(palco, SINO, vem);
		palco.conferir(palco.noServidor(p -> p.level().getEntitiesOfClass(TendaEntity.class, p.getBoundingBox().inflate(40)).stream().allMatch(t -> t.getBlockY() == -60)), "ninguém arma no telhado");
		palco.conferirIgual(List.of(), mudou(antes), "nenhum bloco mudou de lugar");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.esperar(10);
		palco.foto("feira_4_de_pe");
		deCima(palco, "feira_5_de_cima", new Vec3(-1, -52.5, -1.5), new Vec3(0.5, -59.5, 11));
		PassagemCena.hora(palco, 10500); // fim de tarde dourado, antes da hora de ir
		deCima(palco, "feira_6_a_tarde", new Vec3(-7, -57, 1), new Vec3(1.5, -59, 11));

		// comprar na barraca: em quem vende e no balcão
		final TendaEntity t = palco.noServidor(p -> p.level().getEntitiesOfClass(TendaEntity.class, p.getBoundingBox().inflate(40)).getFirst());
		final Vec3 f = Vec3.directionFromRotation(0, t.getYRot());
		palco.comando("tp @p " + (t.getX() + f.x * 2) + " -60 " + (t.getZ() + f.z * 2));
		PassagemCena.clicarEm(palco, t);
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaLoja")), "clicar no balcão abre a loja");
		palco.esperar(10);
		palco.foto("feira_7_loja");
		palco.fazerNoCliente(mc -> mc.screen.onClose());
		palco.esperar(5);
		palco.foto("feira_8_barraca");
		palco.conferir(palco.noCliente(mc -> !mc.level.noCollision(mc.player, mc.level.getEntity(t.getId()).getBoundingBox().deflate(0.1))), "o balcão não se atravessa");

		// o entardecer
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		PassagemCena.hora(palco, 11050);
		desmontam(vem, "ao entardecer eles desmontam");
		palco.foto("feira_9_desmontando");
		palco.conferir(PassagemCena.correrAte(palco, 400, () -> !momentos().isEmpty() && momentos().stream().allMatch(m -> m.equals("PARTINDO"))), "e pegam a estrada " + momentos());
		palco.esperar(8);
		palco.foto("feira_10_tchau");
		palco.comando("tp @p 0.5 -60 0.5 180 0");
		palco.conferir(PassagemCena.correrAte(palco, 4000, () -> gente(SINO).isEmpty()), "ninguém fica");
		palco.conferirIgual(List.of(), palco.noServidor(p -> PassagemCena.doMundo(p).stream().map(e -> e.getType().toShortString()).toList()), "nem barraca");
		palco.conferirIgual(List.of(), mudou(antes), "e o terreiro ficou como estava");
		palco.fazerNoServidor(p -> Passagem.testeFeira((ServerLevel) p.level(), SINO));
		Relogio.acelerar(palco, 100);
		palco.conferirIgual(0, gente(SINO).size(), "no mesmo dia ela não volta");
		palco.comando("fill -9 -60 6 9 -58 17 minecraft:air");
		palco.comando("fill 4 -61 13 8 -61 17 minecraft:grass_block");
	}

	/** Uma Rinha no meio das barracas: a cerca e o feno desviam delas, e nenhuma fica na frente da luta. */
	void rinhaEntreBarracas() {
		// três na volta da roda e uma bem na frente de onde o galeto lançado cairia
		final double[][] onde = { { 2, 13.4 }, { 7.4, 8.5 }, { -3.4, 9.5 }, { 2.2, 5.6 } };
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < onde.length; i++)
				Passagem.testeVitrine((ServerLevel) p.level(), Oficio.DE_BANCA.get(i), 0, new Vec3(onde[i][0], -60, onde[i][1]), 180, true);
		});
		palco.esperar(5);
		final UUID bicho = RinhaNoPalco.indomado(palco, "taturico:8", 0.5, 8.5);
		palco.conferir(RinhaNoPalco.lancar(palco, bicho) && RinhaNoPalco.vez(palco), "a Rinha abre entre as barracas");
		final double[] v = palco.noServidor(AcessoRinha::aparece);
		palco.conferir(v[0] >= 0.9 && v[1] >= 0.9, "nenhuma barraca na frente dos dois galetos (aparecem " + v[0] + " e " + v[1] + ")");
		final List<String> perto = new ArrayList<>();
		final int pecas = palco.noCliente(mc -> {
			final List<Vec3> vendas = new ArrayList<>();
			final List<Display.BlockDisplay> arena = new ArrayList<>();
			for (Entity e : mc.level.entitiesForRendering())
				if (e instanceof TendaEntity || e instanceof ViajanteEntity)
					vendas.add(e.position());
				else if (e instanceof Display.BlockDisplay b && b.blockRenderState() != null && (b.blockRenderState().blockState().is(Blocks.HAY_BLOCK) || b.blockRenderState().blockState().is(Blocks.OAK_LOG)))
					arena.add(b);
			for (Display.BlockDisplay b : arena)
				if (vendas.stream().anyMatch(o -> Math.hypot(o.x - b.getX(), o.z - b.getZ()) < 1.15))
					perto.add(b.blockRenderState().blockState().getBlock() + " em " + b.position());
			return arena.size();
		});
		palco.conferir(pecas > 25, "a arena continua inteira no resto da volta (" + pecas + " fardos e mourões)");
		palco.conferirIgual(List.of(), perto, "e nenhum fardo ou mourão dentro de uma barraca");
		palco.foto("rinha_entre_barracas");
		final Vec3 aqui = palco.noServidor(Entity::position);
		deCima(palco, "rinha_entre_barracas_de_cima", new Vec3(2, -51, 0), new Vec3(2, -60, 8.5));
		palco.fazerNoServidor(p -> p.teleportTo(aqui.x, aqui.y, aqui.z));
		palco.fazerNoServidor(br.galetocraft.rinha.GerenciadorRinhas::testeEnfraquecerAdversario);
		palco.conferir(RinhaNoPalco.ateOFim(palco, 30) >= 0, "e a luta segue até o fim");
		barracaNaFrente();
	}

	/** Primeiro sem barraca nenhuma, para saber onde cada um para; depois com uma bem no caminho entre os olhos do jogador e o galeto dele. */
	private void barracaNaFrente() {
		palco.semNinguem();
		palco.fazerNoServidor(Passagem::testeEsquecer);
		palco.conferir(RinhaNoPalco.lancar(palco, RinhaNoPalco.indomado(palco, "taturico:8", 0.5, 8.5)) && RinhaNoPalco.vez(palco), "sem barraca, a Rinha abre");
		final Vec3[] livre = palco.noServidor(p -> new Vec3[] { p.position(), AcessoRinha.emCampo(p)[0].position() });
		palco.fazerNoServidor(br.galetocraft.rinha.GerenciadorRinhas::testeEnfraquecerAdversario);
		RinhaNoPalco.ateOFim(palco, 30);
		palco.semNinguem();
		final Vec3 nomeio = livre[0].lerp(livre[1], 0.55);
		palco.log("sem barraca, o jogador fica em " + livre[0] + " e o galeto dele em " + livre[1] + "; a barraca vai em " + nomeio);
		palco.fazerNoServidor(p -> Passagem.testeVitrine((ServerLevel) p.level(), Oficio.DE_BANCA.getFirst(), 0, new Vec3(nomeio.x, -60, nomeio.z), 180, true));
		palco.esperar(5);
		palco.conferir(RinhaNoPalco.lancar(palco, RinhaNoPalco.indomado(palco, "taturico:8", 0.5, 8.5)) && RinhaNoPalco.vez(palco), "com a barraca no meio, também");
		final double[] v = palco.noServidor(AcessoRinha::aparece);
		final Vec3[] agora = palco.noServidor(p -> new Vec3[] { p.position(), AcessoRinha.emCampo(p)[0].position() });
		palco.log("com ela, o jogador fica em " + agora[0] + " e o galeto dele em " + agora[1]);
		palco.conferir(v[0] >= 0.9 && v[1] >= 0.9, "e a barraca não tapa nenhum dos dois (aparecem " + v[0] + " e " + v[1] + ")");
		// sem usar a medida do próprio jogo: um raio de um ponto ao outro, contra a caixa da barraca
		palco.conferir(palco.noServidor(p -> p.level().getEntitiesOfClass(TendaEntity.class, p.getBoundingBox().inflate(8)).stream().noneMatch(t -> Stream.of(AcessoRinha.emCampo(p))
				.anyMatch(g -> t.getBoundingBox().expandTowards(0, 1.2, 0).clip(p.getEyePosition(), g.getBoundingBox().getCenter()).isPresent()))), "nem fica entre ele e um dos galetos");
		palco.esperar(40); // passa o cartaz da entrada
		palco.foto("rinha_barraca_na_frente");
		palco.fazerNoServidor(br.galetocraft.rinha.GerenciadorRinhas::testeEnfraquecerAdversario);
		RinhaNoPalco.ateOFim(palco, 30);
	}

	/** Um quintal murado, com a porteira fechada, e um sino no alto de uma torre: a feira acontece assim mesmo, e ninguém vê ninguém surgir. */
	void quintalETorre() {
		palco.comando("fill -12 -60 -2 12 -58 24 minecraft:stone_bricks outline");
		palco.comando("fill -11 -60 -1 11 -58 23 minecraft:air");
		palco.comando("setblock 0 -60 24 minecraft:oak_fence_gate[facing=south]");
		palco.comando("setblock 0 -59 24 minecraft:air");
		palco.comando("setblock 0 -60 11 minecraft:bell[facing=north,attachment=floor]");
		palco.comando("tp @p 0.5 -60 -0.5 0 0"); // de olho no quintal inteiro
		palco.esperar(5);
		int vem = abrir(palco, SINO);
		palco.conferir(vem >= 3, "cabe uma feira no quintal (" + vem + ")");
		// um canto pode cair ao lado do jogador, fora da tela dele: ali alguém pode surgir. Onde ele vê, não
		final Set<Integer> vistos = new HashSet<>();
		final List<String> surgiu = new ArrayList<>(), foraDaTela = new ArrayList<>();
		Relogio.acelerar(palco, 1200, s -> {
			final ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			for (ViajanteEntity v : feirantes(p, SINO))
				if (vistos.add(v.getId()))
					(naTela(p, v) ? surgiu : foraDaTela).add(v.getCustomName().getString() + " em " + v.blockPosition().toShortString());
		});
		palco.log("surgiu fora da tela: " + foraDaTela);
		palco.conferirIgual(List.of(), surgiu, "com alguém de olho no quintal, ninguém surge onde ele vê");
		palco.comando("tp @p 0.5 -60 1.5 180 0"); // de costas para o sino
		armamSemSurgirAVista(SINO, vem, "murado e tudo, a feira arma");
		palco.comando("tp @p 0.5 -60 1.5 0 0");
		palco.esperar(6);
		palco.foto("quintal");
		palco.semNinguem();
		palco.fazerNoServidor(Passagem::testeEsquecer);
		palco.comando("fill -12 -60 -2 12 -58 24 minecraft:air");

		final BlockPos alto = SINO.above(9);
		palco.comando("fill -1 -60 10 1 -52 12 minecraft:stone_bricks");
		palco.comando("setblock 0 -51 11 minecraft:bell[facing=north,attachment=floor]");
		palco.comando("tp @p 0.5 -60 0.5 0 -20");
		palco.esperar(5);
		vem = abrir(palco, alto);
		palco.conferir(vem >= 3, "um sino no alto da torre chama a feira para o pé dela (" + vem + ")");
		palco.conferir(PassagemCena.correrAte(palco, 3000, () -> palco.noServidor(p -> Lugares.de(p).stream().anyMatch(l -> l.tipo().equals("mascate") && l.onde().equals(alto)))),
				"alguém puxa a corda do sino, do pé da torre");
		palco.esperar(3);
		palco.foto("torre_corda");
		armamSemSurgirAVista(alto, vem, "todos armam em volta da torre");
		palco.foto("torre");
		palco.semNinguem();
		palco.fazerNoServidor(Passagem::testeEsquecer);
		palco.comando("fill -1 -60 10 1 -51 12 minecraft:air");
	}

	/** Chama a feira deste sino e anota quanto a escolha dos cantos custou ao servidor. */
	static int abrir(Palco palco, BlockPos sino) {
		final double[] ms = { 0 };
		final int vem = palco.noServidor(p -> {
			final long antes = System.nanoTime();
			final int n = Passagem.testeFeira((ServerLevel) p.level(), sino);
			ms[0] = (System.nanoTime() - antes) / 1e6;
			return n;
		});
		palco.log("escolher " + vem + " cantos levou " + Math.round(ms[0] * 10) / 10.0 + " ms do servidor");
		return vem;
	}

	private Map<BlockPos, BlockState> blocos() {
		return palco.noServidor(p -> BlockPos.betweenClosedStream(-20, -62, -8, 20, -55, 30).map(BlockPos::immutable).collect(Collectors.toMap(b -> b, p.level()::getBlockState)));
	}

	/** O que está diferente de antes, bloco por bloco. */
	private List<String> mudou(Map<BlockPos, BlockState> antes) {
		final Map<BlockPos, BlockState> agora = blocos();
		return antes.entrySet().stream().filter(e -> agora.get(e.getKey()) != e.getValue()).map(e -> e.getKey().toShortString() + ": " + e.getValue() + " virou " + agora.get(e.getKey())).toList();
	}

	/** Roda até esta gente toda estar vendendo, e confere que ninguém surgiu à vista do jogador. */
	private void armamSemSurgirAVista(BlockPos sino, int quantos, String oQue) {
		final Set<String> avista = new HashSet<>();
		final boolean todos = PassagemCena.correrAte(palco, 4800, () -> palco.noServidor(p -> {
			final List<ViajanteEntity> l = feirantes(p, sino);
			l.stream().filter(v -> v.tickCount <= 8 && naTela(p, v))
					.forEach(v -> avista.add(v.getCustomName().getString()));
			return l.size() == quantos && l.stream().allMatch(v -> Passagem.testeMomento(v).equals("VENDENDO"));
		}));
		palco.conferir(todos, oQue + " " + palco.noServidor(p -> feirantes(p, sino).stream().map(Passagem::testeMomento).toList()));
		palco.conferirIgual(Set.of(), avista, "sem ninguém surgir à vista");
		conferirCantos(palco, sino, quantos);
	}

	private static boolean naTela(ServerPlayer p, ViajanteEntity v) {
		return p.hasLineOfSight(v) && p.getViewVector(1).dot(v.getEyePosition().subtract(p.getEyePosition()).normalize()) > 0.35;
	}

	private boolean tocando() {
		return palco.noServidor(p -> p.level().getBlockEntity(SINO) instanceof BellBlockEntity b && b.shaking);
	}

	private static List<ViajanteEntity> feirantes(ServerPlayer p, BlockPos sino) {
		return Passagem.testeFeirantes((ServerLevel) p.level(), sino);
	}

	private List<ViajanteEntity> gente(BlockPos sino) {
		return palco.noServidor(p -> feirantes(p, sino));
	}

	private List<String> momentos() {
		return palco.noServidor(p -> feirantes(p, SINO).stream().map(Passagem::testeMomento).toList());
	}

	/** Um começa, os outros vão atrás, e ninguém diz a frase do vizinho. */
	private void desmontam(int quantos, String oQue) {
		final Map<Integer, Integer> quando = new HashMap<>();
		final Set<String> frases = new HashSet<>();
		for (int t = 0; t < 240 && quando.size() < quantos; t++) {
			final int agora = t;
			palco.fazerNoServidor(p -> {
				for (ViajanteEntity v : feirantes(p, SINO))
					if (Passagem.testeMomento(v).equals("GUARDANDO") && quando.putIfAbsent(v.getId(), agora) == null)
						frases.add(v.fala().getString());
			});
			palco.esperar(1);
		}
		palco.conferirIgual(quantos, quando.size(), oQue);
		palco.conferirIgual(quantos, new HashSet<>(quando.values()).size(), "um depois do outro " + quando.values().stream().sorted().toList());
		palco.conferirIgual(quantos, frases.size(), "cada um com a sua frase " + frases);
	}

	private boolean vendendo(int quantos) {
		return momentos().equals(java.util.Collections.nCopies(quantos, "VENDENDO"));
	}

	/** Cada barraca num canto plano, em volta do sino, longe das outras, de frente para ele, e um ofício de cada. */
	static void conferirCantos(Palco palco, BlockPos sino, int quantas) {
		palco.conferirIgual(List.of(), palco.noServidor(p -> {
			final List<String> erros = new ArrayList<>();
			final List<TendaEntity> l = p.level().getEntitiesOfClass(TendaEntity.class, new net.minecraft.world.phys.AABB(sino).inflate(16));
			final Set<Oficio> quem = new HashSet<>();
			if (l.size() != quantas)
				erros.add(l.size() + " barracas");
			for (TendaEntity t : l) {
				final Vec3 ao = Vec3.atBottomCenterOf(sino).subtract(t.position());
				if (!quem.add(t.oficio()))
					erros.add("dois de " + t.oficio().id());
				if (ao.horizontalDistance() < 3.4 || ao.horizontalDistance() > 11)
					erros.add(t.oficio().id() + " a " + ao.horizontalDistance() + " do sino");
				if (Vec3.directionFromRotation(0, t.getYRot()).dot(ao.multiply(1, 0, 1).normalize()) < 0.6)
					erros.add(t.oficio().id() + " de costas para o sino");
				for (int x = -1; x <= 1; x++)
					for (int z = -1; z <= 1; z++) {
						final BlockPos b = t.blockPosition().offset(x, 0, z);
						if (!p.level().getBlockState(b).getCollisionShape(p.level(), b).isEmpty() || p.level().getBlockState(b.below()).isAir())
							erros.add(t.oficio().id() + " em cima de " + p.level().getBlockState(b) + " em " + b.toShortString());
						if (p.level().getBlockState(b.below()).is(net.minecraft.world.level.block.Blocks.FARMLAND))
							erros.add(t.oficio().id() + " na plantação");
					}
				for (TendaEntity o : l)
					if (o != t && o.distanceTo(t) < 4)
						erros.add(t.oficio().id() + " colada em " + o.oficio().id());
				if (p.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, t.getBlockX(), t.getBlockZ()) > t.getY() + 1)
					erros.add(t.oficio().id() + " debaixo de um telhado");
				if (BlockPos.betweenClosedStream(t.blockPosition().offset(-1, 0, -1), t.blockPosition().offset(1, 1, 1)).anyMatch(b -> p.level().getBlockState(b).is(BlockTags.DOORS)))
					erros.add(t.oficio().id() + " na frente de uma porta");
			}
			return erros;
		}), "os cantos das barracas");
	}

	static void deCima(Palco palco, String nome, Vec3 olho, Vec3 alvo) {
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.fazerNoServidor(p -> {
			p.setNoGravity(true);
			p.teleportTo(olho.x, olho.y - p.getEyeHeight(), olho.z);
			p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, alvo);
		});
		palco.esperar(10);
		palco.foto(nome);
		palco.fazerNoServidor(p -> p.setNoGravity(false));
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
	}

	// ---------------------------------------------------------------- o sino que o jogador põe e tira

	/** Sem ajuda do teste: um sino posto no terreiro chama feira num dia de cada três, e tirado manda todos embora. */
	void sinoPostoETirado() {
		palco.comando("gamerule spawn_mobs true");
		palco.comando("time set 1000");
		Relogio.acelerar(palco, 240);
		palco.conferirIgual(0, gente(SINO).size(), "sem sino não há feira");
		palco.comando("setblock 0 -60 11 minecraft:bell[facing=north,attachment=floor]");
		final List<Integer> dias = new ArrayList<>(), eram = new ArrayList<>();
		for (int dia = 0; dia < 9; dia++) {
			if (palco.noServidor(p -> Passagem.testeEhDia((ServerLevel) p.level(), SINO)))
				eram.add(dia);
			PassagemCena.correrAte(palco, 240, () -> !gente(SINO).isEmpty());
			if (!gente(SINO).isEmpty())
				dias.add(dia);
			if (dias.size() == 3)
				break;
			palco.fazerNoServidor(p -> PassagemCena.doMundo(p).forEach(Entity::discard));
			palco.comando("time add 24000");
			Relogio.acelerar(palco, 40);
		}
		palco.conferirIgual(eram, dias, "a feira acontece nos dias dela");
		palco.conferir(dias.size() == 3 && dias.get(2) - dias.get(0) <= 8, "três feiras em até nove dias: " + dias);
		final int vem = palco.noServidor(p -> Passagem.testeFeira((ServerLevel) p.level(), SINO));
		palco.comando("gamerule spawn_mobs false"); // o mascate não entra na foto
		palco.conferir(PassagemCena.correrAte(palco, 3600, () -> vendendo(vem)), "os " + vem + " armam em volta dele " + momentos());
		conferirCantos(palco, SINO, vem);
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.esperar(4);
		palco.comando("setblock 0 -60 11 minecraft:air");
		desmontam(vem, "tirou o sino: eles arrumam tudo");
		palco.foto("sino_tirado");
		palco.comando("tp @p 0.5 -60 0.5 180 0");
		palco.conferir(PassagemCena.correrAte(palco, 4000, () -> gente(SINO).isEmpty()), "e vão embora");
		palco.comando("setblock 0 -60 11 minecraft:bell[facing=north,attachment=floor]");
		palco.comando("gamerule spawn_mobs true");
		Relogio.acelerar(palco, 240);
		palco.conferirIgual(0, gente(SINO).size(), "pôr de novo no mesmo dia não chama outra");
		palco.comando("gamerule spawn_mobs false");
		palco.comando("setblock 0 -60 11 minecraft:air");
	}

	// ---------------------------------------------------------------- vila do Minecraft e vila nossa

	/** Uma vila vazia do Minecraft, como as de um mundo antigo: a feira a enche de gente. Nas nossas, que têm bancas, ela não vem. */
	void vilaAntiga() {
		palco.fazerNoCliente(mc -> mc.options.renderDistance().set(8));
		palco.comando("gamemode creative @p");
		palco.log("vila do Minecraft de pé em " + (int) VilaCena.por(palco, "minecraft:village_plains", 1200, 0) + " ms");
		final BlockPos sino = palco.noServidor(p -> ((ServerLevel) p.level()).getPoiManager().findClosest(t -> t.is(PoiTypes.MEETING), new BlockPos(1200, -60, 0), 96, PoiManager.Occupancy.ANY).orElse(null));
		palco.conferir(sino != null, "a vila tem um sino" + (sino == null ? "" : " em " + sino.toShortString()));
		if (sino == null)
			return;
		palco.fazerNoServidor(p -> p.getAbilities().flying = false);
		palco.comando("gamemode survival @p");
		// quem chega de longe a encontra armada
		palco.comando("tp @p " + (sino.getX() + 44) + " -60 " + sino.getZ() + " -90 0");
		palco.comando("forceload remove all");
		palco.esperar(1);
		// sem o carregamento forçado, o terreno em volta do jogador adormece e acorda de novo: com a máquina cheia isso demora
		palco.log("ao tirar o carregamento forçado, o sino está no terreno vivo: " + palco.noServidor(p -> ((ServerLevel) p.level()).isPositionEntityTicking(sino)));
		palco.acordar(48);
		final int vem = abrir(palco, sino);
		palco.conferir(vem >= 2, "cabem " + vem + " barracas em volta do sino");
		palco.conferir(PassagemCena.correrAte(palco, 200, () -> gente(sino).size() == vem), "de longe e sem ninguém ver, ela já está de pé");
		palco.conferir(palco.noServidor(p -> p.level().getEntitiesOfClass(TendaEntity.class, new net.minecraft.world.phys.AABB(sino).inflate(16)).size()) == vem, "com as barracas armadas");
		conferirCantos(palco, sino, vem);
		palco.conferir(palco.noServidor(p -> feirantes(p, sino).stream().anyMatch(v -> Passagem.testeMomento(v).equals("CHEGANDO"))), "um espera junto do sino, para tocar quando alguém chegar");
		palco.comando("tp @p " + (sino.getX() + 12) + " -58 " + (sino.getZ() + 3) + " 90 10");
		palco.conferir(PassagemCena.correrAte(palco, 900, () -> palco.noServidor(p -> feirantes(p, sino).stream().filter(v -> Passagem.testeMomento(v).equals("VENDENDO")).count()) == vem), "ele toca e vai para a barraca dele");
		PassagemCena.hora(palco, 3000);
		final Vec3 s = Vec3.atCenterOf(sino);
		deCima(palco, "vila_1", s.add(9, 7, 9), s);
		deCima(palco, "vila_2", s.add(-11, 4, 5), s);
		deCima(palco, "vila_3", s.add(2, 12, -13), s);
		palco.semNinguem();

		final VilaCena.Lugar nossa = VilaCena.erguer(palco, "sitio", 2400, 0);
		final BlockPos aqui = nossa.praca().above(0);
		palco.comando("gamemode survival @p");
		palco.comando("tp @p " + (aqui.getX() + 0.5) + " " + aqui.getY() + " " + (aqui.getZ() + 0.5));
		palco.acordar(48);
		palco.conferir(palco.noServidor(p -> Vilas.daqui((ServerLevel) p.level(), aqui) != null), "uma vila nossa");
		palco.conferirIgual(0, palco.noServidor(p -> Passagem.testeFeira((ServerLevel) p.level(), aqui)), "nela o sino não chama feira: ela tem as bancas");
		palco.fazerNoCliente(mc -> mc.options.renderDistance().set(4));
	}
}
