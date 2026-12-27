package br.galetocraft.vila;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.base.Ponto;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Abre às cenas de teste (que ficam em outro pacote) o que as vilas guardam para si. */
public final class AcessoVilas {
	/** Uma banca (oficio), um capacho (porta) ou um ladrilho, como está agora. {@code fora}: quem saiu, por vaga ("" = está em casa). */
	public record Casa(BlockPos onde, Direction frente, @Nullable Oficio oficio, boolean porta, int gente, List<String> fora, List<Marca.Lugar> lugares) {
		public BlockPos posto() {
			return oficio == null ? onde : onde.relative(frente.getOpposite());
		}
	}

	/**
	 * Um galeto que mora na vila, como está agora.
	 *
	 * @param faz    o serviço dele ("" = nenhum; "lampiao" = é a vez dele nas luzes do largo)
	 * @param coisa  onde fica aquilo em que ele trabalha
	 * @param chegou está no lugar, trabalhando
	 * @param leva   o que tem na cabeça ("" = nada)
	 */
	public record DoPoleiro(GaloEntity corpo, boolean doLargo, String faz, @Nullable Vec3 coisa, boolean chegou, String leva) {}

	/** Os galetos dos poleiros que estão nesta caixa. */
	public static List<DoPoleiro> galetos(ServerLevel mundo, BoundingBox caixa) {
		return poleiros(mundo, caixa).flatMap(p -> p.corpos().stream().map(c -> {
			final Guardado g = p.quemE(c);
			final Ponto ponto = g == null ? null : p.lidaDaVila().ponto(g.id());
			return new DoPoleiro(c, p.doLargo(), ponto == null ? "" : ponto instanceof Lampioes.Lampiao ? "lampiao" : ponto.talento().id(), ponto == null ? null : ponto.foco(),
					ponto != null && p.lida().quemEsta(ponto).contains(c), c.levando().isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(c.levando().getItem()).getPath());
		})).toList();
	}

	/** Uma pessoa da vila e o galeto que mora com ela, os dois na rua. */
	public record Par(PovoEntity pessoa, GaloEntity galeto, boolean deBanca, boolean noBalcao, boolean crianca, boolean naPorta, boolean brincando) {}

	public static List<Par> pares(ServerLevel mundo) {
		return acordados(mundo).stream().filter(p -> p.rotina != null && p.rotina.compadre != null && p.rotina.compadre.corpo() != null).map(p -> {
			final Compadre c = p.rotina.compadre;
			return new Par(p, c.corpo(), c.deBanca(), p.rotina instanceof Vendedor v && v.noBalcao(), p.rotina.crianca(), c.naPorta(), c.brincando());
		}).toList();
	}

	/** Quantas pessoas acordadas têm um galeto, com ele à vista ou não. */
	public static long comGaleto(ServerLevel mundo) {
		return acordados(mundo).stream().filter(p -> p.rotina != null && p.rotina.compadre != null).count();
	}

	/** Começa já um pega-pega, se há lugar no largo e ela está à toa: sentada ou andando, ela ainda não decide o que fazer. */
	public static boolean brincar(PovoEntity crianca) {
		return crianca.rotina instanceof Morador m && m.sozinha() && !crianca.sentado() && crianca.vila() != null && m.brincar((ServerLevel) crianca.level(), crianca.vila());
	}

	/** Vai para casa agora, como se o dia dela tivesse acabado. */
	public static void paraCasa(PovoEntity p) {
		p.rotina.voltarParaCasa((ServerLevel) p.level());
	}

	/** Alguém venceu uma Rinha aqui. */
	public static void festejar(ServerLevel mundo, Vec3 onde) {
		Coro.festejar(mundo, onde);
	}

	/** Este galeto da vila acabou de começar um golpe? */
	public static boolean bateu(ServerLevel mundo, GaloEntity quem) {
		return Moradores.poleiros(mundo).filter(PoleiroMemoria::daVila).anyMatch(p -> p.quemE(quem) instanceof Guardado g && p.lidaDaVila().ponto(g.id()) instanceof Ponto onde
				&& LongStream.rangeClosed(mundo.getGameTime() - 3, mundo.getGameTime()).anyMatch(onde::golpe));
	}

	/** Quantos lugares de trabalho os poleiros desta caixa conhecem, por trabalho. */
	public static Map<String, Long> servicos(ServerLevel mundo, BoundingBox caixa) {
		return poleiros(mundo, caixa).flatMap(p -> p.lidaDaVila().pontos().stream()).collect(Collectors.groupingBy(p -> p.talento().id(), TreeMap::new, Collectors.counting()));
	}

	private static Stream<PoleiroMemoria> poleiros(ServerLevel mundo, BoundingBox caixa) {
		return Moradores.poleiros(mundo).filter(p -> p.daVila() && caixa.isInside(p.getBlockPos()));
	}

	/** Quantos lampiões do largo estão acesos, de quantos. */
	public static int[] lampioes(ServerLevel mundo, BlockPos praca) {
		final int[] n = new int[2];
		Povo.casas(mundo).filter(c -> c.ehAPraca() && c.getBlockPos().closerThan(praca, 3)).flatMap(c -> c.lugares("luz")).forEach(l -> {
			n[1]++;
			if (mundo.getBlockState(l.onde()).getValue(BlockStateProperties.LIT))
				n[0]++;
		});
		return n;
	}

	/** Uma rua no mundo: o primeiro bloco livre em cima dela em cada passo, contado da praça. */
	public record Rua(String nome, BlockPos canto, Rotation giro, int[] passos) {
		/** O lugar dos pés no passo t, na coluna x (a pista vai de 2 a 6). */
		public BlockPos lugar(int x, int t) {
			return Nivel.lugar(canto, giro, passos.length, x, t).atY(passos[t]);
		}

		public int degraus() {
			int n = 0;
			for (int t = 1; t < passos.length; t++)
				n += Math.abs(passos[t] - passos[t - 1]);
			return n;
		}
	}

	/** As peças de uma vila, com as ruas na altura em que elas passam de verdade. */
	public record Terreno(List<Rua> ruas, List<PoolElementStructurePiece> casas) {
		/** De que peça é este lugar, ou nulo. */
		public @Nullable String peca(BlockPos b) {
			for (PoolElementStructurePiece p : casas)
				if (p.getBoundingBox().isInside(b))
					return p.getElement().toString();
			for (Rua r : ruas) {
				final int t = Nivel.passo(r.canto, r.giro, r.passos.length, b.getX(), b.getZ());
				if (t >= 0 && t < r.passos.length && Math.abs(b.getY() - r.passos[t]) <= 2 && Math.abs(b.getX() - r.lugar(4, t).getX()) <= 4 && Math.abs(b.getZ() - r.lugar(4, t).getZ()) <= 4)
					return r.nome;
			}
			return null;
		}
	}

	public static Terreno terreno(ServerLevel m, StructureStart vila) {
		final List<Rua> ruas = new ArrayList<>();
		final List<PoolElementStructurePiece> casas = new ArrayList<>();
		for (StructurePiece p : vila.getPieces()) {
			final PoolElementStructurePiece q = (PoolElementStructurePiece) p;
			if (Nivel.ehRua(q))
				ruas.add(new Rua(q.getElement().toString(), q.getPosition(), q.getRotation(), Nivel.daRua(q.getPosition(), q.getRotation(), q.getElement().getSize(m.getStructureManager(), Rotation.NONE).getZ(),
						m.getChunkSource().getGenerator(), m, m.getChunkSource().randomState())));
			else
				casas.add(q);
		}
		return new Terreno(ruas, casas);
	}

	private AcessoVilas() {}

	/** As casas que já acordaram neste mundo, sempre na mesma ordem. */
	public static List<Casa> casas(ServerLevel mundo) {
		return casas(Povo.casas(mundo));
	}

	/** Todas as desta caixa, mesmo as que ainda dormem: basta o terreno estar carregado. */
	public static List<Casa> casas(ServerLevel mundo, BoundingBox caixa) {
		return casas(ChunkPos.rangeClosed(new ChunkPos(caixa.minX() >> 4, caixa.minZ() >> 4), new ChunkPos(caixa.maxX() >> 4, caixa.maxZ() >> 4))
				.flatMap(p -> mundo.getChunk(p.x, p.z).getBlockEntities().values().stream()).filter(b -> b instanceof LugarMemoria && caixa.isInside(b.getBlockPos())).map(b -> (LugarMemoria) b));
	}

	private static List<Casa> casas(Stream<LugarMemoria> quais) {
		return quais.sorted(Comparator.comparingLong(c -> c.getBlockPos().asLong())).map(c -> new Casa(c.getBlockPos(), c.frente(), c.oficio(),
				c.getBlockState().getBlock() instanceof CapachoBlock, c.gente(),
				IntStream.range(0, c.gente()).mapToObj(i -> c.pessoa(i) == null ? "" : retrato(c.quem(i))).toList(), c.lugares())).toList();
	}

	/** Uma pessoa numa linha: "Dona Cida/morador_3" ou "Sarnai/estepe/estepe_1". */
	public static String retrato(Pessoa p) {
		return retrato(p.nome().getString(), p.oficio(), p.corpo(), p.cara());
	}

	public static String retrato(PovoEntity p) {
		return retrato(p.getName().getString(), p.oficio(), p.corpo(), p.cara());
	}

	private static String retrato(String nome, Oficio oficio, int corpo, String cara) {
		return nome + "/" + (cara.isEmpty() ? oficio.id() + "_" + corpo : cara);
	}

	/** Todos os que moram ou vendem nesta caixa, estejam em casa ou na rua. */
	public static List<Pessoa> todos(ServerLevel mundo, BoundingBox caixa) {
		return ChunkPos.rangeClosed(new ChunkPos(caixa.minX() >> 4, caixa.minZ() >> 4), new ChunkPos(caixa.maxX() >> 4, caixa.maxZ() >> 4))
				.flatMap(p -> mundo.getChunk(p.x, p.z).getBlockEntities().values().stream()).filter(b -> b instanceof LugarMemoria && caixa.isInside(b.getBlockPos()))
				.flatMap(b -> IntStream.range(0, ((LugarMemoria) b).gente()).mapToObj(((LugarMemoria) b)::quem)).toList();
	}

	/** A gente de um povo do mundo, um de cada corpo, nesta ocupação. Criança só mora. */
	public static List<Pessoa> gente(PovoDoMundo povo, Oficio oficio) {
		final Set<String> nomes = new HashSet<>();
		return povo.gente().stream().filter(c -> oficio == Oficio.MORADOR || !c.crianca()).map(c -> povo.pessoa(oficio, c, 0, nomes)).toList();
	}

	/** Como se o jogador tivesse pisado numa vila com a praça aqui (null = nunca viu nenhuma). */
	public static void achou(ServerPlayer p, @Nullable BlockPos praca) {
		if (praca == null)
			p.removeAttached(Vilas.VISTAS);
		else
			p.setAttached(Vilas.VISTAS, List.of(GlobalPos.of(p.level().dimension(), praca)));
	}

	public static List<PovoEntity> acordados(ServerLevel mundo) {
		return Povo.acordados(mundo);
	}

	public static List<Component> nomes(ServerLevel mundo) {
		return acordados(mundo).stream().map(PovoEntity::getCustomName).filter(Objects::nonNull).toList();
	}

	/** Quem vende e, tantos ticks depois de sair de casa, ainda não chegou à banca. */
	public static boolean atrasada(PovoEntity p, int ticks) {
		return p.rotina instanceof Vendedor v && !v.noBalcao() && !v.voltando() && p.tickCount > ticks;
	}

	/** Uma pessoa só para experimentar caminhos: ela evita o mesmo que a gente das vilas evita. */
	public static PovoEntity deProva(ServerLevel mundo) {
		final PovoEntity e = PovoEntity.TIPO.create(mundo, EntitySpawnReason.COMMAND);
		Rotina.pisarComoGente(e);
		mundo.addFreshEntity(e);
		return e;
	}

	/** Quem vende, ainda não chegou à banca e desistiu do caminho por ora. */
	public static boolean desistiu(PovoEntity p) {
		return atrasada(p, 40) && p.onGround() && p.rotina.parada();
	}

	/** Onde ela está, o que tem em volta e até onde vai o caminho dela, para achar o que a prende. */
	public static String porQueNaoAnda(PovoEntity p) {
		final ServerLevel m = (ServerLevel) p.level();
		final LugarMemoria casa = p.rotina.casa;
		final BlockPos la = p.rotina instanceof Vendedor v && !v.noBalcao() ? BancaBlock.posto(casa.getBlockPos(), casa.getBlockState()) : p.rotina.lugar(), aqui = p.blockPosition();
		final var c = la == null ? null : p.getNavigation().createPath(la, 0);
		p.getNavigation().setMaxVisitedNodesMultiplier(6);
		final var folgado = la == null ? null : p.getNavigation().createPath(la, 0);
		p.getNavigation().resetMaxVisitedNodesMultiplier();
		return p.getName().getString() + " há " + p.tickCount + " ticks em " + p.position() + (p.onGround() ? " no chão" : " no ar") + ": " + p.rotina + "; pisa em " + m.getBlockState(aqui.below())
				+ ", está em " + m.getBlockState(aqui) + ", cabeça em " + m.getBlockState(aqui.above()) + "; caminho até " + la + ": " + (c == null ? "nenhum" : c.canReach() + " " + c.getNodeCount() + " passos, acaba em "
				+ c.getEndNode() + ", faltam " + c.getDistToTarget()) + (folgado == null ? "" : "; procurando seis vezes mais: " + folgado.canReach() + " " + folgado.getNodeCount() + " passos, faltam " + folgado.getDistToTarget())
				+ "; perto: " + m.getEntities(p, p.getBoundingBox().inflate(1.2)).stream().map(e -> e.getName().getString() + " " + e.position()).toList();
	}

	/** O que esta pessoa está fazendo ("" se ninguém manda nela). */
	public static String faz(PovoEntity p) {
		return p.rotina == null ? "" : p.rotina.toString();
	}

	/** Está num ponto ou num assento, e não andando nem passando por uma porta? */
	public static boolean parada(PovoEntity p) {
		return p.rotina != null && p.rotina.parada();
	}

	/** Anda e não sai do lugar? */
	public static boolean emperrada(PovoEntity p) {
		return p.rotina != null && p.rotina.falhas() >= 3;
	}

	public static boolean sentada(PovoEntity p) {
		return p.rotina != null && p.rotina.parada() && p.sentado();
	}

	/** Senta esta pessoa já, por este tempo, no banco vago mais perto dela. Devolve se havia um. */
	public static boolean sentar(PovoEntity p, int ticks) {
		final Marca.Lugar banco = p.rotina.bancos((ServerLevel) p.level()).stream().filter(b -> !Povo.ocupado(p, b.onde()))
				.min(Comparator.comparingDouble(b -> b.onde().distSqr(p.blockPosition()))).orElse(null);
		if (banco == null)
			return false;
		p.rotina.separar();
		p.setPos(Rotina.assento(banco));
		p.rotina.sentar(banco, ticks);
		return true;
	}

	public static boolean naPorta(PovoEntity p) {
		return faz(p).contains("PUXANDO");
	}

	/** Com quem ela está de prosa agora (a outra já está ao lado), ou null. */
	public static @Nullable PovoEntity companhia(PovoEntity p) {
		return p.rotina == null ? null : p.rotina.companhia();
	}

	/** Quem devia estar na rua a esta hora e não está, com o que a casa diz: para o registro contar por que falta alguém. */
	public static List<String> faltam(ServerLevel mundo) {
		return Povo.casas(mundo).filter(c -> c.oficio() == null).flatMap(c -> IntStream.range(0, c.gente()).filter(i -> c.pessoa(i) == null && Morador.saiDeCasa(mundo, c, i, Povo.hora(mundo)))
				.mapToObj(i -> c.quem(i).nome().getString() + " (vaga " + i + " de " + c.getBlockPos().toShortString() + ", acordada " + c.acordada + ", pode sair em " + (c.proxima - mundo.getGameTime()) + ", mais perto a "
						+ Math.round(mundo.players().stream().mapToDouble(p -> Math.sqrt(p.distanceToSqr(c.getBlockPos().getCenter()))).min().orElse(-1)) + ", " + sumiu(c.pessoas == null ? null : c.pessoas[i])
						+ ", na porta " + naPorta(mundo, c, i) + ")")).toList();
	}

	/** Quem está no capacho por onde esta pessoa sairia. */
	private static List<String> naPorta(ServerLevel mundo, LugarMemoria casa, int vaga) {
		return Povo.portas(mundo, casa, vaga).stream().limit(1).flatMap(p -> acordados(mundo).stream().filter(o -> o.position().closerThan(Vec3.atBottomCenterOf(p.fora()), 0.9)))
				.map(o -> o.getName().getString() + " " + faz(o) + (o.rotina.sozinha() ? "" : " de prosa")).toList();
	}

	private static String sumiu(@Nullable PovoEntity p) {
		return p == null ? "não foi chamada" : "sumiu em " + p.position() + " por " + p.getRemovalReason() + ", " + faz(p);
	}

	/** Manda duas pessoas da mesma casa cuidar da roça agora mesmo, como quando calha de as duas saírem pelos fundos. Devolve o canto da roça, ou null se não há casa assim. */
	public static @Nullable BlockPos doisNaRoca(ServerLevel mundo) {
		for (LugarMemoria c : Povo.casas(mundo).filter(c -> c.oficio() == null && c.lugares("porta").findAny().isPresent() && c.lugares("quintal").count() == 1).toList()) {
			final List<Morador> m = IntStream.range(0, c.gente()).mapToObj(c::pessoa).filter(Objects::nonNull).filter(p -> p.rotina.getClass() == Morador.class && !p.rotina.voltando()).map(p -> (Morador) p.rotina).toList();
			if (m.size() < 2)
				continue;
			m.stream().limit(2).forEach(x -> {
				x.nosFundos = true;
				x.largar();
			});
			return c.lugares("quintal").findFirst().orElseThrow().onde();
		}
		return null;
	}

	/** Põe alguém na soleira da própria casa, sem lugar vago aonde ir. Devolve a soleira, ou null se não há ninguém de casa na rua. */
	public static @Nullable BlockPos naSoleira(ServerLevel mundo) {
		for (LugarMemoria c : Povo.casas(mundo).filter(c -> c.getBlockState().getBlock() instanceof CapachoBlock).toList())
			for (int vaga = 0; vaga < c.gente(); vaga++)
				if (c.pessoa(vaga) != null && c.pessoa(vaga).rotina instanceof Morador m && m.getClass() == Morador.class && !m.voltando() && !m.nosFundos) {
					m.soltar();
					m.eu.snapTo(Vec3.atBottomCenterOf(c.getBlockPos()));
					if (m.darPassagem(mundo))
						return c.getBlockPos();
				}
		return null;
	}

	/** Quem está neste lugar, ou a caminho dele. */
	public static List<String> em(ServerLevel mundo, BlockPos onde) {
		return Povo.acordados(mundo).stream().filter(p -> p.rotina != null && onde.equals(p.rotina.lugar())).map(p -> p.getName().getString()).toList();
	}

	/** De onde é esta pessoa. */
	public static BlockPos casa(PovoEntity p) {
		return p.rotina.casa.getBlockPos();
	}

	public static boolean temLugar(ServerLevel mundo, BlockPos onde) {
		return Rotina.livre(mundo, onde);
	}

	/** Quantas das luzes das casas desta vila estão acesas, de quantas (as da praça ficam de fora: elas não apagam). */
	public static int[] luzes(ServerLevel mundo, BoundingBox caixa) {
		final int[] n = new int[2];
		Povo.casas(mundo).filter(c -> caixa.isInside(c.getBlockPos()) && !c.ehAPraca()).flatMap(c -> c.lugares("luz")).filter(l -> mundo.isLoaded(l.onde())).forEach(l -> {
			n[1]++;
			if (mundo.getBlockState(l.onde()).getValue(BlockStateProperties.LIT))
				n[0]++;
		});
		return n;
	}

	/** O chão embaixo daqui é calçada da vila, que o povo varre? */
	public static boolean calcada(ServerLevel mundo, BlockPos pe) {
		return Varrida.varrida(mundo, pe);
	}

	/** Quantos milissegundos leva a conta da altura de todas as ruas desta vila: a primeira vez, ou as seguintes. */
	public static double custoDasRuas(ServerLevel m, StructureStart vila, boolean primeira) {
		// o tempo que esta linha trabalhou, e não o do relógio: com a máquina cheia, o relógio conta também a espera pela vez
		final ThreadMXBean trabalho = ManagementFactory.getThreadMXBean();
		final long antes = trabalho.getCurrentThreadCpuTime();
		for (StructurePiece p : vila.getPieces())
			if (p instanceof PoolElementStructurePiece q && Nivel.ehRua(q)) {
				final int comprido = q.getElement().getSize(m.getStructureManager(), Rotation.NONE).getZ();
				if (primeira)
					Nivel.contar(q.getPosition(), q.getRotation(), comprido, m.getChunkSource().getGenerator(), m, m.getChunkSource().randomState());
				else
					Nivel.daRua(q.getPosition(), q.getRotation(), comprido, m.getChunkSource().getGenerator(), m, m.getChunkSource().randomState());
			}
		return (trabalho.getCurrentThreadCpuTime() - antes) / 1e6;
	}

	public static int noMaximo() {
		return DadosDaVila.NO_MAXIMO;
	}

	/** Quanto a busca trabalha, da vez mais rápida à mais demorada: não é o tempo do relógio, que com a máquina cheia conta também a espera pela vez. */
	public static long[] medir(ServerLevel mundo, BlockPos daqui, int raio, int vezes) {
		final ThreadMXBean trabalho = ManagementFactory.getThreadMXBean();
		final long[] t = new long[vezes];
		for (int i = 0; i < vezes; i++) {
			final long antes = trabalho.getCurrentThreadCpuTime();
			Vilas.maisPerto(mundo, daqui, raio);
			t[i] = trabalho.getCurrentThreadCpuTime() - antes;
		}
		Arrays.sort(t);
		return t;
	}

	/** O meio da Rinha que acontece agora no largo desta vila (o bloco da memória dele), ou null. */
	public static net.minecraft.world.phys.@org.jspecify.annotations.Nullable Vec3 luta(ServerLevel mundo, net.minecraft.core.BlockPos memoria) {
		return mundo.getBlockEntity(memoria) instanceof LugarMemoria l ? l.rinha : null;
	}
}
