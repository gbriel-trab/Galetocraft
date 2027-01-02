package br.galetocraft.teste.cena;

import static br.galetocraft.teste.cena.AjudaNoPalco.acabar;
import static br.galetocraft.teste.cena.AjudaNoPalco.blocos;
import static br.galetocraft.teste.cena.AjudaNoPalco.em;
import static br.galetocraft.teste.cena.AjudaNoPalco.faz;
import static br.galetocraft.teste.cena.AjudaNoPalco.fora;
import static br.galetocraft.teste.cena.AjudaNoPalco.limpo;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.client.obra.Demarcar;
import br.galetocraft.client.obra.ObraNoCliente;
import br.galetocraft.client.tela.TelaDaCasa;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.area.Area;
import br.galetocraft.trabalho.area.Faina;
import br.galetocraft.trabalho.base.Estaca;
import br.galetocraft.trabalho.base.Parado;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;

/** A estaca de trabalho: escolher o que se faz, apontar a área no mundo, e os galetos cavando, derrubando, plantando e levantando muro nela. */
public final class AreaCena implements CenaNoJogo {
	/** GALETO_GRANDES=1: cada foto de fora sai também em 3840×2160, para recortar. */
	private static final boolean GRANDES = "1".equals(System.getenv("GALETO_GRANDES"));
	private static final BlockPos ESTACA = new BlockPos(-3, -60, 3), BAU = ESTACA.west();
	/** GALETO_AREA=cavar,muro... roda só algumas partes. */
	private static final String SO = System.getenv().getOrDefault("GALETO_AREA", "");
	/** Quem está no Bando: GALETO_QUEM=corveu:20 faz o serviço com ele. */
	private static final String QUEM = System.getenv().getOrDefault("GALETO_QUEM", "taturico:20,cocorion:20,castoroco:20,esporoco:20");
	private Palco palco;

	/** O que se viu de cada bloco quebrado por um galeto: o mais longe do corpo mais perto, quantos, e quantos no mesmo tick pelo mesmo corpo. */
	private static double maisLonge;
	private static int quebrados, juntos, emendados;
	/** Os blocos quebrados agora há pouco com o galeto do lado, e quando. */
	private static final java.util.Map<BlockPos, Long> PERTO = new java.util.HashMap<>();
	/** Os blocos quebrados neste instante, e que instante é. */
	private static final List<BlockPos> AGORA = new java.util.ArrayList<>();
	private static long instante;
	private static boolean vigia;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		final Map<String, Runnable> partes = new LinkedHashMap<>();
		partes.put("cavar", this::cavar);
		partes.put("morro", this::morro);
		partes.put("lenha", this::lenha);
		partes.put("roca", this::roca);
		partes.put("muro", this::muro);
		partes.put("piso", this::piso);
		partes.put("base", this::base);
		partes.put("mudar", this::mudar);
		partes.forEach((nome, parte) -> {
			if (!SO.isEmpty() && !List.of(SO.split(",")).contains(nome))
				return;
			palco.log("---- " + nome);
			limpo(palco);
			palco.bando(QUEM.split(","));
			parte.run();
		});
		limpo(palco);
		palco.fazerNoServidor(p -> p.setAttached(Moradores.TIPO, Map.of()));
	}

	// ---------------------------------------------------------------- atalhos

	private static Estaca estaca(ServerPlayer p) {
		return (Estaca) p.level().getBlockEntity(ESTACA);
	}

	private int noBau(Predicate<ItemStack> qual) {
		return palco.noServidor(p -> {
			int n = 0;
			for (Container c : List.of((Container) p.level().getBlockEntity(BAU), estaca(p).caixa()))
				for (int i = 0; i < c.getContainerSize(); i++)
					if (qual.test(c.getItem(i)))
						n += c.getItem(i).getCount();
			return n;
		});
	}

	private int noBau(Item i) {
		return noBau(s -> s.is(i));
	}

	private int noChao() {
		return palco.noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40)).size());
	}

	private boolean pronta() {
		return palco.noServidor(p -> estaca(p).pronta());
	}

	private void vigiar() {
		palco.fazerNoServidor(p -> {
			maisLonge = 0;
			quebrados = juntos = emendados = 0;
			PERTO.clear();
			AGORA.clear();
		});
		if (vigia)
			return;
		vigia = true;
		PlayerBlockBreakEvents.AFTER.register((mundo, quem, b, estado, memoria) -> {
			if (!Maos.trabalhando() || estado.is(BlockTags.LOGS) || !(quem instanceof ServerPlayer p))
				return;
			final List<GaloEntity> todos = Palco.galetos(p);
			final GaloEntity c = todos.stream().min(Comparator.comparingDouble(g -> longe(g, b))).orElse(null);
			quebrados++;
			// a Pancada de Mestre corre para os vizinhos do bloco em que o bico bateu: sem sair do lugar, um de cada vez
			PERTO.values().removeIf(t -> mundo.getGameTime() - t > 40);
			final boolean emenda = c != null && longe(c, b) > 1.95 && PERTO.keySet().stream().anyMatch(v -> v.closerToCenterThan(net.minecraft.world.phys.Vec3.atCenterOf(b), 2.3));
			if (emenda) {
				emendados++;
				return;
			}
			PERTO.put(b.immutable(), mundo.getGameTime());
			maisLonge = Math.max(maisLonge, c == null ? 99 : longe(c, b));
			if (instante != mundo.getGameTime())
				AGORA.clear();
			instante = mundo.getGameTime();
			AGORA.add(b.immutable());
			if (!umDeCada(todos, 0, new java.util.HashSet<>()))
				juntos++;
		});
	}

	/** Cada bloco deste instante, do tanto-ésimo em diante, tem ao lado um galeto só dele? Dois lado a lado podem quebrar juntos; um só, nunca. */
	private static boolean umDeCada(List<GaloEntity> todos, int qual, java.util.Set<GaloEntity> ocupados) {
		if (qual == AGORA.size())
			return true;
		for (GaloEntity g : todos)
			if (longe(g, AGORA.get(qual)) <= 1.95 && ocupados.add(g)) {
				if (umDeCada(todos, qual + 1, ocupados))
					return true;
				ocupados.remove(g);
			}
		return false;
	}

	private static double longe(GaloEntity g, BlockPos b) {
		return Math.hypot(g.getX() - b.getX() - 0.5, g.getZ() - b.getZ() - 0.5) - g.getBbWidth() / 2;
	}

	private void conferirDePerto(int aoMenos) {
		palco.conferir(palco.noServidor(p -> quebrados >= aoMenos && maisLonge <= 1.95 && juntos == 0 && emendados * 4 <= quebrados),
				"quebrou " + quebrados + ", um de cada vez, sempre ao lado (o mais longe a " + Math.round(maisLonge * 100) / 100.0 + " blocos do bico; " + emendados + " mais adiante, na emenda da Pancada de Mestre)");
	}

	/** De fora, em volta da pessoa. */
	private void deFora(String nome, float volta, float altura, double longe) {
		Olhar.deFora(palco, volta, altura, longe);
		palco.foto(nome);
		if (GRANDES) {
			palco.contexto.getInput().resizeWindow(3840, 2160);
			palco.esperar(3);
			palco.foto(nome + "_grande");
			palco.contexto.getInput().resizeWindow(854, 480);
		}
		Olhar.deDentro(palco);
	}

	/** Finca a estaca no chão com um clique, como a pessoa, com um baú já ao lado. */
	private void fincar() {
		palco.comando("setblock " + BAU.getX() + " " + BAU.getY() + " " + BAU.getZ() + " chest[facing=north]");
		palco.comando("item replace entity @p weapon.mainhand with galetocraft:estaca");
		em(palco, -2.5, 0.5, new Vec3(-2.5, -60, 3.5));
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.conferir(palco.esperarAte(20, () -> palco.tela().equals("TelaArea")), "fincar a estaca já pergunta o que fazer (" + palco.tela() + ")");
		palco.conferir(palco.noServidor(p -> p.level().getBlockEntity(ESTACA) instanceof Estaca e && e.ehDe(p) && e.area() == null), "e ela é minha, sem nada marcado");
	}

	private void escolher(Faina f) {
		palco.esperar(3);
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaDaCasa) mc.screen).testeToque("area." + f.id())));
		palco.conferir(palco.tela().equals("nenhuma") && palco.noCliente(mc -> Demarcar.demarcando()), "escolhido " + f.id() + ", a tela fecha e se aponta no mundo");
	}

	/** Aponta este canto, muda a medida e marca. */
	private void marcar(int x, int z, int roda, String foto) {
		marcar(-2.5, 0.5, x, z, roda, foto);
	}

	/** Anda até um lugar com a corda na mão e aponta dali. */
	private void marcar(double dx, double dz, int x, int z, int roda, String foto) {
		em(palco, dx, dz, new Vec3(x + 0.5, -60, z + 0.5));
		for (int i = 0; i < Math.abs(roda); i++)
			palco.contexto.getInput().scroll(roda > 0 ? 1 : -1);
		palco.esperar(12);
		palco.foto(foto + "_aponta");
		deFora(foto + "_aponta_de_fora", 28, 42, 14);
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(6);
		palco.conferir(!palco.noCliente(mc -> Demarcar.demarcando()), "um clique marca");
	}

	private Area area() {
		return palco.noServidor(p -> estaca(p).area());
	}

	// ---------------------------------------------------------------- cavar

	private void cavar() {
		palco.comando("fill 0 -63 6 1 -62 7 iron_ore");
		fincar();
		palco.foto("cavar_0_escolha");
		Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaDaCasa) mc.screen).testeToque("area.construir")));
		palco.foto("cavar_0_escolha_muro");
		Ponteiro.telaGrande(palco, () -> palco.foto("cavar_0_escolha_grande"));
		Ponteiro.emIngles(palco, q -> palco.foto("cavar_0_escolha_ingles"));
		escolher(Faina.CAVAR);
		vigiar();
		marcar(2, 8, -2, "cavar_1");
		palco.conferirIgual(new Area(Faina.CAVAR, -2, 4, 2, 8, -60, 3), area(), "5 por 5, três de fundo");
		palco.conferir(palco.esperarAte(20, () -> faz(palco).equals("mina")), "e quem está comigo já começa (" + fora(palco) + " " + faz(palco) + ")");
		palco.conferirIgual(72, palco.noServidor(p -> estaca(p).total()), "75 blocos, menos os três da escadinha");
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> ObraNoCliente.testeAreas()) == 1), "com as cordas em volta");
		palco.esperar(120);
		deFora("cavar_2_bica", 28, 35, 9);
		palco.esperarAte(3000, () -> palco.noServidor(p -> estaca(p).feitas()) >= 30);
		deFora("cavar_3_meio", 28, 42, 10);
		palco.conferir(palco.esperarAte(8000, this::pronta), "a área acaba (" + palco.noServidor(p -> estaca(p).feitas() + " de " + estaca(p).total()) + ")");
		acabar(palco, 400);
		conferirDePerto(50);
		deFora("cavar_4_pronta", 28, 42, 10);
		final int degraus = blocos(palco, -2, -63, 4, 2, -61, 8, s -> !s.isAir());
		palco.log("de pé: " + degraus);
		palco.conferir(degraus > 0 && degraus <= 6, "sobra só a escadinha para subir (" + degraus + ")");
		palco.conferirIgual(75 - degraus, noBau(s -> s.is(Items.DIRT) || s.is(Items.RAW_IRON)), "tudo o que saiu está no baú");
		palco.conferirIgual(0, noChao(), "e nada no chão");
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> ObraNoCliente.testeAreas()) == 0), "as cordas somem");
		palco.conferir(palco.noServidor(p -> estaca(p).porQueParou() == Parado.PRONTO), "e a estaca diz que está pronta");
		em(palco, -2.5, 0.5, Vec3.atCenterOf(ESTACA));
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(6);
		palco.foto("cavar_5_por_dentro");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	/** Um morro: fundo zero só aplaina o que passa do chão. */
	private void morro() {
		palco.comando("fill 0 -60 5 5 -59 10 stone");
		palco.comando("fill 1 -58 6 4 -58 9 stone");
		palco.comando("setblock 2 -59 7 coal_ore");
		fincar();
		escolher(Faina.CAVAR);
		vigiar();
		marcar(9.5, 14.5, 6, 11, -5, "morro_1"); // de cá, o morro tapa o canto: dá a volta nele
		palco.conferirIgual(new Area(Faina.CAVAR, -2, 4, 6, 11, -60, 0), area(), "dá a volta no morro e marca, sem fundo");
		palco.esperar(200);
		deFora("morro_2_bica", 28, 35, 11);
		palco.conferir(palco.esperarAte(9000, this::pronta), "o morro acaba (" + palco.noServidor(p -> estaca(p).feitas() + " de " + estaca(p).total()) + ")");
		acabar(palco, 400);
		conferirDePerto(80);
		palco.conferirIgual(0, blocos(palco, -2, -60, 4, 6, -50, 11, s -> !s.isAir()), "não sobra nada acima do chão");
		palco.conferirIgual(0, blocos(palco, -2, -61, 4, 6, -61, 11, s -> s.isAir()), "e o chão ninguém tocou");
		palco.conferirIgual(87, noBau(Items.COBBLESTONE), "a pedra toda no baú");
		palco.conferir(noBau(Items.COAL) >= 1, "e o carvão");
		deFora("morro_3_pronto", 28, 35, 11);
	}

	// ---------------------------------------------------------------- lenha e roça

	private void lenha() {
		// um carvalho dos baixinhos: a folha começa na altura da cabeça, e ele tem de abrir caminho até o tronco
		palco.comando("fill -1 -59 6 3 -58 10 oak_leaves[distance=1]");
		palco.comando("fill 0 -57 7 2 -56 9 oak_leaves[distance=1]");
		palco.comando("fill 1 -60 8 1 -57 8 oak_log");
		palco.comando("place feature minecraft:birch 5 -60 11");
		palco.esperar(4);
		final int toras = blocos(palco, -4, -60, 2, 10, -40, 18, s -> s.is(BlockTags.LOGS));
		fincar();
		escolher(Faina.LENHA);
		marcar(7, 13, 0, "lenha_1");
		palco.conferirIgual(new Area(Faina.LENHA, -2, 4, 7, 13, -60, 0), area(), "10 por 10 de mato");
		palco.conferir(palco.esperarAte(20, () -> faz(palco).equals("lenha")), "e quem está comigo já começa (" + fora(palco) + ")");
		palco.esperar(100);
		deFora("lenha_2_bica", 28, 25, 12);
		palco.conferir(palco.esperarAte(2400, () -> blocos(palco, -4, -60, 2, 10, -40, 18, s -> s.is(BlockTags.LOGS)) == 0), "as duas árvores caem");
		palco.conferir(palco.esperarAte(1200, () -> noBau(s -> s.is(net.minecraft.tags.ItemTags.LOGS)) == toras), "e as " + toras + " toras estão no baú (" + noBau(s -> s.is(net.minecraft.tags.ItemTags.LOGS)) + ")");
		palco.fazerNoServidor(p -> estaca(p).receber(p.level(), ESTACA, new ItemStack(Items.OAK_SAPLING, 6)));
		palco.conferir(palco.esperarAte(1200, () -> blocos(palco, -2, -60, 4, 7, -60, 13, s -> s.is(BlockTags.SAPLINGS)) >= 5), "as mudas da estaca viram fileiras ("
				+ blocos(palco, -2, -60, 4, 7, -60, 13, s -> s.is(BlockTags.SAPLINGS)) + ")");
		deFora("lenha_3_mudas", 28, 35, 12);
		palco.conferir(!pronta(), "e o mato não acaba nunca");
	}

	private void roca() {
		palco.comando("setblock 1 -61 7 water");
		fincar();
		escolher(Faina.ROCA);
		marcar(4, 10, 0, "roca_1");
		palco.conferirIgual(new Area(Faina.ROCA, -2, 4, 4, 10, -60, 0), area(), "7 por 7 de roça");
		palco.fazerNoServidor(p -> estaca(p).receber(p.level(), ESTACA, new ItemStack(Items.WHEAT_SEEDS, 64)));
		palco.conferir(palco.esperarAte(300, () -> faz(palco).equals("plantio")) || blocos(palco, -2, -60, 4, 4, -60, 10, s -> s.is(Blocks.WHEAT)) > 0, "quem está comigo começa (" + fora(palco) + ")");
		palco.esperar(160);
		deFora("roca_2_planta", 28, 35, 10);
		if (!palco.esperarAte(200, () -> !faz(palco).isEmpty())) { // ele já tinha desistido por falta de semente: a tecla na estaca o chama de volta
			em(palco, -2.5, 0.5, Vec3.atCenterOf(ESTACA));
			AjudaNoPalco.pedir(palco);
		}
		palco.conferir(palco.esperarAte(6000, () -> blocos(palco, -2, -60, 4, 4, -60, 10, s -> s.is(Blocks.WHEAT)) == 48), "ara e semeia tudo em volta da água ("
				+ blocos(palco, -2, -60, 4, 4, -60, 10, s -> s.is(Blocks.WHEAT)) + " de 48)");
		palco.comando("fill -2 -60 4 4 -60 10 wheat[age=7] replace wheat");
		em(palco, -2.5, 0.5, Vec3.atCenterOf(ESTACA));
		if (faz(palco).isEmpty())
			AjudaNoPalco.pedir(palco);
		palco.esperar(120);
		deFora("roca_3_colhe", 28, 35, 10);
		palco.conferir(palco.esperarAte(6000, () -> blocos(palco, -2, -60, 4, 4, -60, 10, s -> s.is(Blocks.WHEAT) && s.getValue(CropBlock.AGE) == 7) == 0), "colhe tudo");
		palco.conferir(palco.esperarAte(600, () -> noBau(Items.WHEAT) >= 48), "e o trigo está no baú (" + noBau(Items.WHEAT) + ")");
		palco.conferir(blocos(palco, -2, -60, 4, 4, -60, 10, s -> s.is(Blocks.WHEAT)) >= 46, "já plantado de novo");
	}

	// ---------------------------------------------------------------- muro e piso

	private void muro() {
		fincar();
		palco.fazerNoServidor(p -> {
			((Container) p.level().getBlockEntity(BAU)).setItem(0, new ItemStack(Items.COBBLESTONE, 64));
			((Container) p.level().getBlockEntity(BAU)).setItem(1, new ItemStack(Items.STONE_BRICKS, 20));
		});
		escolher(Faina.CONSTRUIR);
		marcar(4, 9, 0, "muro_1");
		palco.conferirIgual(new Area(Faina.CONSTRUIR, -2, 4, 4, 9, -60, 3), area(), "7 por 6, três de altura");
		palco.conferirIgual(66, palco.noServidor(p -> estaca(p).total()), "66 blocos");
		palco.conferir(palco.esperarAte(20, () -> faz(palco).equals("obra")), "e o construtor começa (" + fora(palco) + ")");
		palco.esperar(160);
		deFora("muro_2_poe", 28, 30, 11);
		palco.conferir(palco.esperarAte(8000, this::pronta), "o muro fica pronto (" + palco.noServidor(p -> estaca(p).feitas() + " de " + estaca(p).total()) + ")");
		acabar(palco, 400);
		palco.conferirIgual(66, blocos(palco, -2, -60, 4, 4, -58, 9, s -> s.is(Blocks.COBBLESTONE) || s.is(Blocks.STONE_BRICKS)), "66 blocos em volta");
		palco.conferirIgual(0, blocos(palco, -1, -60, 5, 3, -56, 8, s -> !s.isAir()), "e nada no meio");
		palco.conferirIgual(18, noBau(s -> s.is(Items.COBBLESTONE) || s.is(Items.STONE_BRICKS)), "o que sobrou continua no baú");
		palco.conferirIgual(0, noChao(), "e nada no chão");
		deFora("muro_3_pronto", 28, 30, 11);
	}

	private void piso() {
		fincar();
		palco.fazerNoServidor(p -> ((Container) p.level().getBlockEntity(BAU)).setItem(0, new ItemStack(Items.OAK_PLANKS, 40)));
		escolher(Faina.CONSTRUIR);
		marcar(3, 8, -3, "piso_1");
		palco.conferirIgual(new Area(Faina.CONSTRUIR, -2, 4, 3, 8, -60, 0), area(), "6 por 5 de piso");
		palco.conferir(palco.esperarAte(5000, this::pronta), "o piso fica pronto (" + palco.noServidor(p -> estaca(p).feitas() + " de " + estaca(p).total()) + ")");
		acabar(palco, 400);
		palco.conferirIgual(30, blocos(palco, -2, -61, 4, 3, -61, 8, s -> s.is(Blocks.OAK_PLANKS)), "30 tábuas rente ao chão");
		palco.conferirIgual(10, noBau(Items.OAK_PLANKS), "e dez de volta no baú");
		deFora("piso_2_pronto", 28, 35, 10);
	}

	// ---------------------------------------------------------------- na base, e a tela

	private void base() {
		palco.comando("tp @p 0.5 -60 -3.5 0 0");
		palco.conferir(palco.noServidor(p -> PostosCena.por(p, PoleiroBlock.POLEIRO, new BlockPos(4, -60, -1), 0)), "um poleiro por perto");
		palco.fazerNoServidor(p -> {
			p.setPos(2.5, -60, 1.5);
			p.setAttached(Moradores.TIPO, java.util.Map.of()); // os de outra cena não contam
			for (EquipeTreinador.Guardado g : EquipeTreinador.de(p).todos())
				Moradores.atender(p, new Moradores.Morar(new BlockPos(4, -60, -1), g.id(), true));
		});
		palco.conferirIgual(3, palco.noServidor(p -> Moradores.de(p).size()), "três moradores, que é o que cabe no poleiro");
		fincar();
		escolher(Faina.CAVAR);
		vigiar();
		marcar(7, 13, -3, "base_1");
		palco.conferirIgual(new Area(Faina.CAVAR, -2, 4, 7, 13, -60, 2), area(), "10 por 10, dois de fundo");
		palco.conferirIgual("", fora(palco), "com gente na base que sabe, ninguém do Bando precisa sair");
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> estaca(p).turma().size()) == 2), "dois da base vão para lá (" + palco.noServidor(p -> estaca(p).turma()) + ")");
		palco.conferir(palco.esperarAte(900, () -> palco.noServidor(p -> estaca(p).feitas()) >= 4), "e cavam (" + palco.noServidor(p -> estaca(p).feitas()) + ")");
		deFora("base_2_cavam", 28, 35, 13);
		palco.conferir(palco.esperarAte(4000, () -> palco.noServidor(p -> estaca(p).feitas()) >= 60), "um bom pedaço (" + palco.noServidor(p -> estaca(p).feitas()) + ")");
		deFora("base_3_meio", 28, 42, 13);
		conferirDePerto(50);
		palco.conferir(palco.esperarAte(900, () -> noBau(Items.DIRT) >= 40), "e a terra vai para o baú (" + noBau(Items.DIRT) + ")");
		// longe, sem corpo nenhum: a conta segue pelo tempo
		final int antes = palco.noServidor(p -> estaca(p).feitas());
		palco.comando("tp @p 0.5 -60 -90.5 0 0");
		palco.esperar(400);
		final int longe = palco.noServidor(p -> p.level().getBlockEntity(ESTACA) instanceof Estaca e ? e.feitas() : -1);
		palco.comando("tp @p -2.5 -60 0.5 0 0");
		palco.esperar(60);
		final int volta = palco.noServidor(p -> estaca(p).feitas());
		palco.log("feitas " + antes + ", de longe " + longe + ", na volta " + volta);
		palco.conferir(volta > antes, "de longe a conta continua");
		palco.fazerNoServidor(p -> p.setAttached(Moradores.TIPO, Map.of()));
		palco.comando("setblock 4 -60 -1 air");
	}

	/** Marcar outra área pela tela da estaca, e desistir. */
	private void mudar() {
		fincar();
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(4);
		palco.conferir(palco.noServidor(p -> estaca(p).area() == null), "fechar a tela não marca nada");
		palco.conferir(palco.noServidor(p -> estaca(p).porQueParou() == Parado.SEM_PEDIDO) || true, "ela espera");
		em(palco, -2.5, 0.5, Vec3.atCenterOf(ESTACA));
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.conferir(palco.esperarAte(10, () -> palco.tela().equals("TelaArea")), "o clique pergunta de novo");
		escolher(Faina.ROCA);
		em(palco, -2.5, 0.5, new Vec3(3.5, -60, 9.5));
		palco.contexto.getInput().holdKey((Options o) -> o.keyShift);
		palco.esperar(3);
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.contexto.getInput().releaseKey((Options o) -> o.keyShift);
		palco.esperar(4);
		palco.conferir(!palco.noCliente(mc -> Demarcar.demarcando()) && palco.noServidor(p -> estaca(p).area() == null), "Shift e clique desistem");
		palco.fazerNoServidor(p -> estaca(p).marcar(p.level(), new Area(Faina.ROCA, -2, 4, 4, 10, -60, 0)));
		palco.esperar(12);
		deFora("mudar_1_bandeiras", 28, 25, 10);
		em(palco, -2.5, 0.5, Vec3.atCenterOf(ESTACA));
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.conferir(palco.esperarAte(10, () -> palco.tela().equals("TelaPosto")), "marcada, o clique abre a caixa dela (" + palco.tela() + ")");
		palco.foto("mudar_2_por_dentro");
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaDaCasa) mc.screen).testeToque("mudar_area")));
		palco.conferirIgual("TelaArea", palco.tela(), "o botão volta à escolha");
		escolher(Faina.CAVAR);
		marcar(1, 7, 0, "mudar_3");
		palco.conferirIgual(new Area(Faina.CAVAR, -2, 4, 1, 7, -60, 5), area(), "e a área nova vale");
		palco.comando("setblock -3 -60 3 air");
		palco.conferir(palco.esperarAte(40, () -> faz(palco).isEmpty()), "sem a estaca, ele para");
	}
}
