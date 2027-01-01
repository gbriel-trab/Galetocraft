package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.AcessoPoleiro;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.trabalho.Talentos;
import br.galetocraft.trabalho.area.Area;
import br.galetocraft.trabalho.base.AcessoBase;
import br.galetocraft.trabalho.base.Base;
import br.galetocraft.trabalho.base.Cocho;
import br.galetocraft.trabalho.base.Estaca;
import br.galetocraft.trabalho.base.Parado;
import br.galetocraft.trabalho.base.PostoBlock;
import br.galetocraft.trabalho.base.PostoComCaixa;
import br.galetocraft.trabalho.base.PostoMemoria;
import br.galetocraft.trabalho.base.PostosDaBase;
import br.galetocraft.trabalho.base.Turma;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A base que trabalha, no mundo: os sete postos e o cocho com dez moradores, de dia, de noite, longe e no dia seguinte. */
public final class PostosCena implements CenaNoJogo {
	private static final BlockPos CASA = new BlockPos(0, -60, 0), PEDREIRA = new BlockPos(6, -60, 1), TOCO = new BlockPos(6, -60, 5), FOLE = new BlockPos(-1, -60, -7),
			DINAMO = new BlockPos(-6, -60, -6), PESQUEIRO = new BlockPos(6, -60, -5), ESTACA = new BlockPos(-7, -60, 3), BICA = new BlockPos(-4, -60, -1), COCHO = new BlockPos(1, -60, 5),
			BAU = new BlockPos(3, -60, -3), FORNALHA = FOLE.east(), LAMPADA = new BlockPos(-6, -60, -9);
	private static final List<String> QUEM = List.of("taturico:30", "castoroco:35", "esporoco:30", "libeloco:28", "pirococo:33", "vagalo:25", "axococo:27", "morcegalo:20", "renacoco:40", "carangoco:22");
	/** GALETO_POSTOS=dia,noite... roda só algumas partes. */
	private static final String SO = System.getenv().getOrDefault("GALETO_POSTOS", "");
	private Palco palco;

	private static boolean parte(String nome) {
		return SO.isEmpty() || List.of(SO.split(",")).contains(nome);
	}

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		palco.acordar(16);
		montar();
		if (parte("dia"))
			dia();
		if (parte("rende"))
			rende();
		if (parte("noite"))
			noite();
		if (parte("cocho"))
			cocho();
		if (parte("longe"))
			longe();
		if (parte("casos"))
			casos();
		if (parte("custo"))
			custo();
		palco.comando("fill -16 -60 -16 16 -50 16 air");
		palco.comando("fill -16 -63 -16 16 -62 16 dirt");
		palco.comando("fill -16 -61 -16 16 -61 16 grass_block");
		palco.fazerNoServidor(p -> {
			p.setAttached(Moradores.TIPO, Map.of());
			p.removeAttached(Plumas.TIPO);
		});
		palco.comando("clear @p");
		palco.limpar();
	}

	// ---------------------------------------------------------------- atalhos

	private static PoleiroMemoria casa(ServerPlayer p) {
		return (PoleiroMemoria) p.level().getBlockEntity(CASA);
	}

	private static PostoMemoria posto(ServerPlayer p, BlockPos onde) {
		return (PostoMemoria) p.level().getBlockEntity(onde);
	}

	private static List<GaloEntity> corpos(ServerPlayer p) {
		return Moradores.testeCorpos(casa(p));
	}

	/** O bloco do posto pelo nome dele no jogo. */
	static Block bloco(String nome) {
		return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("galetocraft", nome));
	}

	static boolean por(ServerPlayer p, Block bloco, BlockPos onde, float giro) {
		p.setYRot(giro);
		final ItemStack item = new ItemStack(bloco);
		p.setItemInHand(InteractionHand.MAIN_HAND, item);
		p.gameMode.useItemOn(p, p.level(), item, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(onde.below()).add(0, 0.5, 0), Direction.UP, onde.below(), false));
		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		return p.level().getBlockState(onde).is(bloco);
	}

	private static int quantos(Container c, Item oque) {
		int n = 0;
		for (int i = 0; i < c.getContainerSize(); i++)
			if (c.getItem(i).is(oque))
				n += c.getItem(i).getCount();
		return n;
	}

	private static Map<String, Integer> dentro(Container c) {
		final Map<String, Integer> m = new LinkedHashMap<>();
		for (int i = 0; i < c.getContainerSize(); i++)
			if (!c.getItem(i).isEmpty())
				m.merge(BuiltInRegistries.ITEM.getKey(c.getItem(i).getItem()).getPath(), c.getItem(i).getCount(), Integer::sum);
		return m;
	}

	private static Container bau(ServerPlayer p) {
		return (Container) p.level().getBlockEntity(BAU);
	}

	private void olhar(Vec3 olho, Vec3 alvo) {
		final Vec3 d = alvo.subtract(olho);
		palco.comando(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f", olho.x, olho.y - 1.62, olho.z, Math.toDegrees(Math.atan2(-d.x, d.z)),
				-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))));
		palco.esperar(4);
	}

	/** Uma foto do posto, de perto, do lado em que quem trabalha está. */
	private void perto(String nome, BlockPos posto) {
		final Vec3 meio = posto.getCenter();
		final Vec3 dele = palco.noServidor(p -> corpos(p).stream().min(java.util.Comparator.comparingDouble(g -> g.position().distanceTo(posto(p, posto).foco()))).map(GaloEntity::position).orElse(meio));
		final Vec3 lado = dele.subtract(meio).multiply(1, 0, 1).normalize();
		olhar(meio.add(-lado.z * 3.6 + lado.x * 1.2, 1.6, lado.x * 3.6 + lado.z * 1.2), meio.add(dele).scale(0.5));
		palco.foto(nome);
	}

	private String cena() {
		return palco.noServidor(p -> Moradores.testeCena(casa(p)));
	}

	// ---------------------------------------------------------------- montar

	private void montar() {
		palco.comando("gamemode creative @p");
		palco.comando("tp @p 0.5 -60 9.5 180 0");
		palco.comando("gamerule advance_time false");
		palco.fazerNoServidor(p -> {
			p.setAttached(Plumas.TIPO, Plumas.MESTRES);
			p.setAttached(Moradores.TIPO, Map.of());
		});
		palco.bando(QUEM.toArray(String[]::new));
		// a água do pesqueiro e da bica, a roça, a oficina e a varanda de lâmpadas
		palco.comando("fill 4 -62 -11 10 -61 -7 water");
		palco.comando("setblock -5 -61 -1 water");
		palco.comando("fill -11 -61 0 -4 -61 7 farmland[moisture=0]");
		palco.comando("fill -11 -60 0 -4 -60 4 wheat[age=7]");
		palco.comando("fill -11 -60 5 -8 -60 5 carrots[age=3]");
		palco.comando("setblock 0 -60 -7 furnace[facing=south]");
		palco.comando("setblock -2 -60 -7 smoker[facing=south]");
		palco.comando("setblock -6 -60 -9 copper_bulb");
		palco.comando("setblock -3 -60 -9 redstone_lamp");
		palco.comando("setblock -9 -60 -4 waxed_copper_bulb");
		palco.comando("setblock 3 -60 -3 chest[facing=south]");
		palco.conferir(palco.noServidor(p -> por(p, PoleiroBlock.POLEIRO, CASA, 0) && casa(p).ehDe(p)), "o poleiro é do jogador");
		palco.conferir(palco.noServidor(p -> por(p, PostosDaBase.PEDREIRA, PEDREIRA, 90) && por(p, PostosDaBase.TOCO, TOCO, 90) && por(p, PostosDaBase.FOLE, FOLE, 180)
				&& por(p, PostosDaBase.DINAMO, DINAMO, 180) && por(p, PostosDaBase.PESQUEIRO, PESQUEIRO, 180) && por(p, PostosDaBase.BICA, BICA, 90)
				&& por(p, PostosDaBase.COCHO, COCHO, 0)), "sete blocos no lugar");
		palco.comando("setblock -7 -60 3 air");
		palco.comando("setblock -7 -61 3 dirt");
		palco.conferir(palco.noServidor(p -> por(p, PostosDaBase.ESTACA, ESTACA, 180) && posto(p, ESTACA).ehDe(p)), "e a estaca no meio da roça");
		palco.conferir(palco.esperarAte(20, () -> palco.tela().equals("TelaArea")), "fincada a estaca, a pergunta do que fazer ali aparece");
		palco.fazerNoCliente(mc -> mc.setScreen(null)); // aqui quem marca a roça é a cena: a tela sai da frente das fotos
		palco.fazerNoServidor(p -> ((Estaca) posto(p, ESTACA)).marcar(p.level(), Area.antiga(ESTACA, 4)));
		palco.fazerNoServidor(p -> {
			p.setPos(0.5, -60, 7.5); // o poleiro só atende quem está perto dele
			AcessoBase.amostra(posto(p, PEDREIRA), Items.ANDESITE);
			AcessoBase.amostra(posto(p, TOCO), Items.SPRUCE_SAPLING);
			((AbstractFurnaceBlockEntity) p.level().getBlockEntity(FORNALHA)).setItem(0, new ItemStack(Items.RAW_IRON, 16));
			for (EquipeTreinador.Guardado g : EquipeTreinador.de(p).todos())
				Moradores.atender(p, new Moradores.Morar(CASA, g.id(), true));
		});
		palco.conferirIgual(10, palco.noServidor(p -> Moradores.de(p).size()), "dez moradores");
	}

	// ---------------------------------------------------------------- o dia

	private void dia() {
		olhar(new Vec3(0.5, -51, 12.5), new Vec3(0.5, -60, 0));
		palco.conferir(palco.esperarAte(160, () -> palco.noServidor(p -> casa(p).turma().postos().stream().allMatch(PostoMemoria::trabalhando))), "em 8 segundos os sete postos têm gente");
		final Map<String, String> escala = palco.noServidor(p -> {
			final Map<String, String> m = new LinkedHashMap<>();
			casa(p).turma().postos().forEach(x -> m.put(nome(x), x.turma().isEmpty() ? "ninguém" : x.turma().getFirst().especie()));
			return m;
		});
		palco.log("escala: " + escala);
		palco.conferirIgual(Map.of("pedreira", "taturico", "toco", "castoroco", "estaca", "esporoco", "bica", "libeloco", "dinamo", "vagalo"),
				Map.of("pedreira", escala.get("pedreira"), "toco", escala.get("toco"), "estaca", escala.get("estaca"), "bica", escala.get("bica"), "dinamo", escala.get("dinamo")),
				"cada um no que sabe melhor");
		palco.conferir(Set.of("pirococo", "renacoco").contains(escala.get("fole")) && Set.of("axococo", "carangoco").contains(escala.get("pesqueiro")), "o fogo e a pesca também");
		final boolean todos = palco.esperarAte(300, () -> palco.noServidor(p -> longeDoPosto(p).isEmpty()));
		palco.conferir(todos, "em 15 segundos cada corpo está ao lado do seu posto " + palco.noServidor(PostosCena::longeDoPosto));
		palco.log(cena());
		olhar(new Vec3(0.5, -50, 13.5), new Vec3(0.5, -60, 0));
		palco.foto("dia_de_cima");
		olhar(new Vec3(0.5, -58, 11), new Vec3(0.5, -59.5, 0));
		palco.foto("dia_de_frente");
		perto("pedreira", PEDREIRA);
		perto("toco", TOCO);
		perto("fole", FOLE);
		perto("dinamo", DINAMO);
		perto("pesqueiro", PESQUEIRO);
		perto("estaca", ESTACA);
		perto("bica", BICA);
		olhar(new Vec3(-7.5, -53, 11), new Vec3(-7.5, -60, 2));
		palco.foto("roca");
	}

	private static String nome(PostoMemoria x) {
		return BuiltInRegistries.BLOCK.getKey(x.getBlockState().getBlock()).getPath();
	}

	/** Quem está escalado e tem o corpo longe do que faz, ou de costas para isso. */
	private static List<String> longeDoPosto(ServerPlayer p) {
		final List<String> l = new ArrayList<>();
		for (PostoMemoria x : casa(p).turma().postos())
			for (PostoMemoria.Escalado e : x.turma()) {
				final GaloEntity c = corpos(p).stream().filter(g -> g.especie().equals(e.especie())).findFirst().orElse(null);
				if (c == null) {
					l.add(nome(x) + ": sem corpo");
					continue;
				}
				final double d = c.position().subtract(x.perto()).horizontalDistance();
				if (d > 2.6 + c.getBbWidth() / 2)
					l.add(String.format(Locale.ROOT, "%s: %s a %.1f", nome(x), e.especie(), d));
			}
		return l;
	}

	// ---------------------------------------------------------------- o que rende

	private void rende() {
		final int trigo = palco.noServidor(p -> maduras(p));
		palco.conferir(palco.esperarAte(400, () -> palco.noServidor(p -> quantos(bau(p), Items.ANDESITE) > 0)), "o andesito chega ao baú na cabeça de alguém");
		boolean abriu = false, naCabeca = false;
		for (int i = 0; i < 400 && !(abriu && naCabeca); i++) {
			abriu |= palco.noServidor(p -> p.level().getBlockEntity(BAU) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c
					&& net.minecraft.world.level.block.entity.ChestBlockEntity.getOpenCount(p.level(), BAU) > 0);
			if (!naCabeca && palco.noServidor(p -> corpos(p).stream().anyMatch(g -> !g.levando().isEmpty()))) {
				naCabeca = true;
				final Vec3 dele = palco.noServidor(p -> corpos(p).stream().filter(g -> !g.levando().isEmpty()).findFirst().map(GaloEntity::position).orElse(Vec3.ZERO));
				olhar(dele.add(2.2, 1.8, 2.2), dele.add(0, 0.6, 0));
				palco.foto("carregador");
			}
			palco.esperar(1);
		}
		palco.conferir(naCabeca, "quem carrega leva a carga em cima da cabeça");
		palco.conferir(abriu, "e o baú abre a tampa para ele");
		Relogio.acelerar(palco, 1200);
		palco.fazerNoServidor(p -> {
			palco.log("no baú: " + dentro(bau(p)));
			for (PostoMemoria x : casa(p).turma().postos())
				palco.log(nome(x) + ": " + (x instanceof PostoComCaixa c ? dentro(c.caixa()) : "") + " " + x.porQueParou());
			palco.log("base: " + casa(p).base());
		});
		palco.conferir(palco.noServidor(p -> quantos((Container) p.level().getBlockEntity(FORNALHA), Items.IRON_INGOT) > 0), "a fornalha assou ferro sem carvão nenhum");
		palco.conferirIgual(0, palco.noServidor(p -> quantos((Container) p.level().getBlockEntity(FORNALHA), Items.COAL)), "e não há carvão nela");
		palco.conferir(palco.noServidor(p -> maduras(p)) < trigo, "a estaca colheu trigo maduro (" + trigo + " antes)");
		palco.conferir(palco.noServidor(p -> quantos(bau(p), Items.WHEAT) + quantos((Container) posto(p, ESTACA), Items.WHEAT)) > 10, "o trigo está no baú ou na estaca");
		palco.conferir(palco.noServidor(p -> novas(p)) > 10, "e a terra foi semeada de novo");
		palco.conferir(palco.noServidor(p -> dentro(bau(p)).keySet().stream().anyMatch(i -> i.equals("spruce_log"))), "o toco deu tora de pinheiro");
		palco.conferir(palco.noServidor(p -> casa(p).base().nivel() >= 2), "com baú, dois postos e dois moradores a base já está no nível 2");
		olhar(new Vec3(0.5, -58, 11), new Vec3(0.5, -59.5, 0));
		palco.foto("rende");
	}

	private static int maduras(ServerPlayer p) {
		return plantas(p, true);
	}

	private static int novas(ServerPlayer p) {
		return plantas(p, false);
	}

	private static int plantas(ServerPlayer p, boolean maduras) {
		int n = 0;
		for (BlockPos b : BlockPos.betweenClosed(-13, -60, -3, -1, -60, 9)) {
			final BlockState s = p.level().getBlockState(b);
			if (s.is(Blocks.WHEAT) && ((CropBlock) s.getBlock()).isMaxAge(s) == maduras)
				n++;
		}
		return n;
	}

	// ---------------------------------------------------------------- a noite

	private void noite() {
		palco.comando("time set 12600");
		Relogio.acelerar(palco, 1500);
		palco.comando("time set 15000");
		Relogio.acelerar(palco, 400);
		palco.log(cena());
		final List<String> acordados = palco.noServidor(p -> corpos(p).stream().filter(g -> !g.isDormindo()).map(GaloEntity::especie).sorted().toList());
		final List<String> deviam = palco.noServidor(p -> corpos(p).stream().map(GaloEntity::especie).filter(Talentos::varaANoite)
				.filter(e -> casa(p).turma().postos().stream().anyMatch(x -> x.turma().stream().anyMatch(y -> y.especie().equals(e))) || Talentos.nivel(e, br.galetocraft.trabalho.Talento.CARGA) > 0).sorted().toList());
		palco.conferirIgual(deviam, acordados, "à noite só ficam de pé os que gostam dela e têm trabalho");
		palco.conferirIgual(Parado.DORMINDO, palco.noServidor(p -> posto(p, TOCO).porQueParou()), "o toco espera quem dorme");
		palco.conferir(palco.noServidor(p -> posto(p, PEDREIRA).turma().stream().allMatch(e -> e.especie().equals("morcegalo")) && posto(p, PEDREIRA).trabalhando()), "e o morcegalo assume a pedreira enquanto o taturico dorme");
		palco.conferir(palco.noServidor(p -> posto(p, DINAMO).trabalhando()), "o dínamo roda a noite inteira");
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(LAMPADA).getValue(CopperBulbBlock.LIT)), "e a lâmpada de cobre está acesa");
		final Map<String, Integer> antes = palco.noServidor(p -> dentro((Container) posto(p, TOCO)));
		final int toras = palco.noServidor(p -> quantos(bau(p), Items.SPRUCE_LOG));
		Relogio.acelerar(palco, 600);
		palco.conferir(palco.noServidor(p -> dentro((Container) posto(p, TOCO)).values().stream().mapToInt(i -> i).sum()) <= antes.values().stream().mapToInt(i -> i).sum()
				&& palco.noServidor(p -> quantos(bau(p), Items.SPRUCE_LOG)) <= toras + antes.getOrDefault("spruce_log", 0), "quem dorme não produz");
		olhar(new Vec3(0.5, -56.5, 12), new Vec3(0.5, -59.5, -1));
		palco.esperar(20);
		palco.foto("noite_de_frente");
		olhar(new Vec3(0.5, -50, 12.5), new Vec3(0.5, -60, -1));
		palco.foto("noite_de_cima");
		perto("noite_dinamo", DINAMO);
	}

	// ---------------------------------------------------------------- o cocho de manhã

	private void cocho() {
		palco.fazerNoServidor(p -> {
			((Container) p.level().getBlockEntity(COCHO)).setItem(0, new ItemStack(Items.WHEAT_SEEDS, 64));
			((Container) p.level().getBlockEntity(COCHO)).setItem(1, new ItemStack(Items.APPLE, 8));
		});
		palco.conferirIgual(3, palco.noServidor(p -> p.level().getBlockState(COCHO).getValue(PostoBlock.FASE)), "o cocho cheio parece cheio");
		final double antes = palco.noServidor(p -> ritmoDe(p, "vagalo"));
		palco.comando("time add 9000");
		palco.comando("time set 0");
		olhar(new Vec3(1.5, -56.5, 11), new Vec3(1.5, -60, 4));
		palco.conferir(palco.esperarAte(400, () -> palco.noServidor(p -> ((Cocho) p.level().getBlockEntity(COCHO)).comeram())), "amanheceu: comeram no cocho");
		palco.conferirIgual(62, palco.noServidor(p -> ((Cocho) p.level().getBlockEntity(COCHO)).porcoes()), "dez bocas, dez porções");
		palco.conferir(palco.esperarAte(400, () -> palco.noServidor(p -> corpos(p).stream().filter(g -> g.position().distanceTo(COCHO.getCenter()) < 3.2).count() >= 5)), "e vão juntos até ele");
		palco.log(cena());
		palco.foto("cocho");
		Relogio.acelerar(palco, 200);
		palco.conferir(palco.noServidor(p -> ritmoDe(p, "vagalo")) > antes, "quem comeu trabalha mais depressa (" + antes + " antes)");
	}

	private static double ritmoDe(ServerPlayer p, String especie) {
		return casa(p).turma().postos().stream().flatMap(x -> x.turma().stream()).filter(e -> e.especie().equals(especie)).mapToDouble(PostoMemoria.Escalado::ritmo).findFirst().orElse(0);
	}

	// ---------------------------------------------------------------- longe

	private void longe() {
		palco.comando("time set 1000");
		Relogio.acelerar(palco, 400);
		final Map<String, Integer> antes = palco.noServidor(p -> tudo(p));
		final int servicos = palco.noServidor(p -> casa(p).base().servicos());
		palco.comando("tp @p 1000.5 -60 1000.5");
		palco.conferir(palco.esperarAte(1200, () -> palco.noServidor(p -> p.level().getChunkSource().getChunkNow(0, 0) == null)), "a base dormiu com o dono longe");
		// vinte minutos de mundo, metade deles de noite
		palco.fazerNoServidor(p -> AcessoBase.passar((ServerLevel) p.level(), 24000));
		palco.comando("tp @p 0.5 -60 9.5 180 10");
		palco.acordar(16);
		palco.esperar(100);
		final Map<String, Integer> depois = palco.noServidor(p -> tudo(p));
		palco.log("antes: " + antes);
		palco.log("depois: " + depois);
		palco.conferir(depois.getOrDefault("andesite", 0) - antes.getOrDefault("andesite", 0) >= 40, "voltou e a pedreira rendeu");
		palco.conferir(depois.getOrDefault("spruce_log", 0) > antes.getOrDefault("spruce_log", 0), "o toco também");
		Relogio.acelerar(palco, 1300);
		palco.conferir(palco.noServidor(p -> casa(p).base().servicos()) > servicos + 100, "e os serviços entram na conta da base");
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).todos().stream().anyMatch(g -> !g.memoria().servicos().isEmpty())), "e na memória de quem trabalhou");
		palco.log("base: " + palco.noServidor(p -> casa(p).base()));
	}

	/** Tudo o que há no baú e nos postos. */
	private static Map<String, Integer> tudo(ServerPlayer p) {
		final Map<String, Integer> m = new LinkedHashMap<>(dentro(bau(p)));
		casa(p).turma().postos().forEach(x -> {
			if (x instanceof PostoComCaixa c)
				dentro(c.caixa()).forEach((i, n) -> m.merge(i, n, Integer::sum));
		});
		return m;
	}

	// ---------------------------------------------------------------- casos ruins

	private void casos() {
		palco.comando("time set 1000");
		Relogio.acelerar(palco, 300);
		// salvar e abrir o mundo
		palco.conferir(palco.noServidor(p -> {
			final PostoMemoria a = posto(p, PEDREIRA), b = AcessoBase.salvarELer(a);
			return a.turma().equals(b.turma()) && Math.abs(a.andamento() - b.andamento()) < 1e-9 && b.ehDe(p) && !a.turma().isEmpty();
		}), "o posto salvo volta com a mesma turma, a mesma conta e o mesmo dono");
		palco.conferir(palco.noServidor(p -> {
			final Base b = casa(p).base();
			return b.nivel() >= 2 && AcessoPoleiro.salvarELer(casa(p)).base().equals(b);
		}), "e o poleiro com a mesma base");
		// fixar
		final UUID carangoco = palco.noServidor(p -> EquipeTreinador.de(p).todos().get(9).id());
		palco.conferir(palco.noServidor(p -> casa(p).turma().prender(carangoco, posto(p, PESQUEIRO))), "fixar quem sabe pescar no pesqueiro");
		palco.esperar(10);
		palco.conferirIgual(List.of("carangoco"), palco.noServidor(p -> posto(p, PESQUEIRO).turma().stream().map(PostoMemoria.Escalado::especie).toList()), "e ele tira o lugar do outro");
		palco.conferir(!palco.noServidor(p -> casa(p).turma().prender(carangoco, posto(p, FOLE))), "no fole, que ele não sabe, não dá");
		// desligar
		palco.fazerNoServidor(p -> posto(p, FOLE).ligar((ServerLevel) p.level(), false));
		palco.esperar(15);
		palco.conferir(palco.noServidor(p -> posto(p, FOLE).turma().isEmpty() && posto(p, FOLE).porQueParou() == Parado.DESLIGADO), "desligado, ninguém vem");
		palco.fazerNoServidor(p -> {
			((AbstractFurnaceBlockEntity) p.level().getBlockEntity(FORNALHA)).setItem(0, new ItemStack(Items.RAW_IRON, 16)); // sem o que assar ninguém volta
			posto(p, FOLE).ligar((ServerLevel) p.level(), true);
		});
		palco.conferir(palco.esperarAte(120, () -> palco.noServidor(p -> posto(p, FOLE).trabalhando())), "ligado de novo, volta alguém");
		// quebrar com coisa dentro, e com lugar num baú novo: o primeiro já encheu
		palco.comando("setblock 5 -60 -3 chest[facing=south]");
		palco.fazerNoServidor(p -> ((Container) posto(p, PEDREIRA)).setItem(8, new ItemStack(Items.ANDESITE, 40)));
		final int havia = palco.noServidor(p -> quantos((Container) posto(p, PEDREIRA), Items.ANDESITE));
		palco.fazerNoServidor(p -> {
			p.setGameMode(GameType.SURVIVAL);
			p.setPos(6.5, -60, 3);
			p.gameMode.destroyBlock(PEDREIRA);
			p.setGameMode(GameType.CREATIVE);
			p.setPos(0.5, -60, 9.5);
		});
		palco.esperar(1);
		final Map<String, Integer> caiu = palco.noServidor(p -> {
			final Map<String, Integer> m = new LinkedHashMap<>();
			p.level().getEntitiesOfClass(ItemEntity.class, new AABB(PEDREIRA).inflate(6)).forEach(i -> m.merge(BuiltInRegistries.ITEM.getKey(i.getItem().getItem()).getPath(), i.getItem().getCount(), Integer::sum));
			return m;
		});
		palco.log("caiu: " + caiu + ", havia " + havia);
		palco.conferirIgual(1, caiu.get("pedreira"), "quebrar devolve o bloco");
		palco.conferirIgual(havia + 1, caiu.get("andesite"), "e tudo o que havia, com a amostra");
		palco.conferir(palco.esperarAte(900, () -> palco.noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, new AABB(PEDREIRA).inflate(8)).stream().mapToInt(i -> i.getItem().getCount()).sum())
				<= havia - Math.min(64, havia / 2)), "e quem carrega vai juntando o que ficou no chão");
	}

	// ---------------------------------------------------------------- o peso

	/** Dez moradores e sete postos: quanto do servidor a turma gasta por segundo. */
	private void custo() {
		final double[] ms = palco.noServidor(p -> {
			final ServerLevel mundo = (ServerLevel) p.level();
			final Turma turma = casa(p).turma();
			final List<PostoMemoria> postos = turma.postos();
			final double[] r = new double[2];
			for (int volta = 0; volta < 3; volta++) { // as primeiras aquecem a máquina
				final long a = System.nanoTime();
				for (int i = 0; i < 2000; i++)
					turma.tick(mundo);
				final long b = System.nanoTime();
				for (int i = 0; i < 2000; i++)
					postos.forEach(x -> x.tick(mundo));
				r[0] = (b - a) / 1e6 / 100;
				r[1] = (System.nanoTime() - b) / 1e6 / 100;
			}
			return r;
		});
		palco.log(String.format(Locale.ROOT, "por segundo: turma %.3f ms, postos %.3f ms", ms[0], ms[1]));
		palco.conferir(ms[0] + ms[1] < 1, "a base inteira gasta menos de 1 ms do servidor por segundo");
	}
}
