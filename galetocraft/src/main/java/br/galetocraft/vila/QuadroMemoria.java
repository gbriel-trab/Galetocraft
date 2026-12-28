package br.galetocraft.vila;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import br.galetocraft.casa.Moradores;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.mundo.Dia;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.vila.Anotados.Anotado;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

/**
 * O que um quadro de pedidos lembra: os três do dia e onde está cada coisa no largo. É ele que sorteia, põe e tira as coisas, e que
 * chama para perto delas quem as pediu. O que cada pessoa pegou fica com ela ({@link Anotados}).
 */
public final class QuadroMemoria extends BlockEntity {
	static BlockEntityType<QuadroMemoria> TIPO;
	/** Os quadros carregados que têm alguém por perto. */
	private static final Set<QuadroMemoria> ABERTOS = new HashSet<>();
	/** Até onde se procura a vila que recebe a encomenda. Dentro disto o jogo já fez a conta de onde elas estão. */
	private static final int VIZINHA = 1500;
	/** Sem lugar marcado livre, a coisa fica em qualquer ponto do largo entre estes dois raios. */
	private static final double DE = 10.5, ATE = 14;
	/** Quem pediu fica a menos disto da coisa, e fala com quem chega a menos disto dele; depois, com a mesma pessoa, só passado este tempo. */
	private static final double AO_LADO = 2.6, OUVE = 7;
	/** Ticks: até contar outra vez a mesma coisa à mesma pessoa; quanto fica ao lado; e por quanto tempo a caixa que chegou não é de ontem. */
	private static final int DE_NOVO = 1800, FICA = 600, CHEGOU_AGORA = 1200;

	/**
	 * Uma coisa no largo.
	 *
	 * @param deHoje é um dos três do dia (os outros são de quem os pegou noutro dia e está por perto)
	 * @param feito  quando ficou pronta (0 = está por fazer)
	 */
	record Posto(Bilhete bilhete, BlockPos onde, Direction frente, boolean deHoje, long feito) {
		private static final Codec<Posto> CODEC = RecordCodecBuilder.create(i -> i.group(Bilhete.CODEC.fieldOf("bilhete").forGetter(Posto::bilhete), BlockPos.CODEC.fieldOf("onde").forGetter(Posto::onde),
				Direction.CODEC.fieldOf("frente").forGetter(Posto::frente), Codec.BOOL.fieldOf("de_hoje").forGetter(Posto::deHoje),
				Codec.LONG.optionalFieldOf("feito", 0L).forGetter(Posto::feito)).apply(i, Posto::new));

		Coisa coisa() {
			return bilhete.coisa();
		}

		Posto com(long quando) {
			return new Posto(bilhete, onde, frente, deHoje, quando);
		}

		Posto em(Lugar la) {
			return new Posto(bilhete, la.onde, la.frente, deHoje, feito);
		}

		Vec3 meio() {
			return Vec3.atBottomCenterOf(onde);
		}

		/** O bloco que deve estar lá (null = nenhum: a caixa foi embora com quem a leva). */
		@Nullable BlockState bloco(boolean deFora) {
			return coisa() == Coisa.ENCOMENDA && feito > 0 && !deFora ? null
					: CoisaBlock.COISA.defaultBlockState().setValue(BlocoDoTerreiro.FACING, frente).setValue(CoisaBlock.QUAL, coisa()).setValue(CoisaBlock.FEITO, feito > 0);
		}
	}

	record Lugar(BlockPos onde, Direction frente) {}

	/** O meio do largo; null = alguém pôs este quadro à mão, e ele não pede nada. */
	private @Nullable BlockPos praca;
	private long dia = -1;
	private List<Posto> postos = List.of();
	/** A última vez que trouxeram o filhote que a vila pediu ({@link PedeFilhote#vez}). */
	private long trouxeram = Long.MIN_VALUE;
	/** Quem já ouviu o pedido de cada coisa, e até quando não ouve de novo. */
	private final Map<String, Long> ouviu = new HashMap<>();

	public QuadroMemoria(BlockPos onde, BlockState estado) {
		super(TIPO, onde, estado);
	}

	/** O ladrilho do meio do largo acaba de pôr este quadro. */
	void nasceu(BlockPos praca) {
		this.praca = praca;
		setChanged();
	}

	static Stream<QuadroMemoria> abertos(ServerLevel mundo) {
		return ABERTOS.stream().filter(q -> !q.isRemoved() && q.getLevel() == mundo);
	}

	/** O quadro do largo com este meio, mesmo que ainda não tenha acordado (null = longe, ou um largo sem quadro). */
	static @Nullable QuadroMemoria doLargo(ServerLevel mundo, BlockPos praca) {
		return mundo.isLoaded(praca) && mundo.getBlockEntity(praca.below()) instanceof LugarMemoria m && m.quadro() != null && mundo.isLoaded(m.quadro())
				&& mundo.getBlockEntity(m.quadro()) instanceof QuadroMemoria q ? q : null;
	}

	static void esquecer() {
		ABERTOS.clear();
	}

	@Nullable GlobalPos praca() {
		return praca == null || level == null ? null : GlobalPos.of(level.dimension(), praca);
	}

	long dia() {
		return dia;
	}

	List<Posto> postos() {
		return postos;
	}

	/** Os papéis pregados hoje. */
	List<Bilhete> deHoje() {
		return postos.stream().filter(Posto::deHoje).map(Posto::bilhete).toList();
	}

	@Nullable Posto posto(BlockPos onde) {
		return postos.stream().filter(p -> p.onde.equals(onde)).findFirst().orElse(null);
	}

	@Nullable Posto posto(Coisa coisa) {
		return postos.stream().filter(p -> p.coisa() == coisa).findFirst().orElse(null);
	}

	/** O ladrilho grande, que sabe de que vila é este quadro. */
	@Nullable LugarMemoria largo() {
		return praca != null && level != null && level.isLoaded(praca) && level.getBlockEntity(praca.below()) instanceof LugarMemoria m && m.ehAPraca() ? m : null;
	}

	// ---------------------------------------------------------------- a cada segundo

	void tick(ServerLevel mundo) {
		if (praca == null || Math.floorMod(mundo.getGameTime() + getBlockPos().hashCode(), 20L) != 0)
			return;
		final LugarMemoria largo = Povo.temGente(mundo, getBlockPos(), DadosDaVila.APARECEM) ? largo() : null;
		if (largo == null || largo.vila() == null) {
			ABERTOS.remove(this);
			return;
		}
		ABERTOS.add(this);
		final long hoje = Dia.hoje(mundo);
		if (hoje != dia)
			virarODia(mundo, largo, hoje);
		if (hoje == dia) {
			arrumar(mundo, largo);
			chamar(mundo);
		}
	}

	/** Quem está por perto. */
	private List<ServerPlayer> perto(ServerLevel mundo) {
		return mundo.players().stream().filter(p -> !p.isSpectator() && p.distanceToSqr(Vec3.atCenterOf(getBlockPos())) < DadosDaVila.APARECEM * DadosDaVila.APARECEM).toList();
	}

	/** O que falta fazer para alguém que está por perto: ele pegou, e ainda não fez nem levou. */
	private List<Anotado> anotados(ServerLevel mundo) {
		return perto(mundo).stream().flatMap(p -> Anotados.de(p).lista().stream()).filter(a -> a.praca().equals(praca()) && !a.levando()).toList();
	}

	private void virarODia(ServerLevel mundo, LugarMemoria largo, long hoje) {
		final RandomSource sorte = RandomSource.create(Mth.getSeed(praca) ^ hoje * 341873128712L);
		final Vila vila = largo.vila(), vizinha = Vilas.vizinha(mundo, vila, VIZINHA);
		final List<String> moram = Moradores.poleiros(mundo).filter(p -> p.daVila() && p.vila() != null && p.vila().praca().equals(vila.praca())).flatMap(p -> p.retratos().stream())
				.map(EquipeTreinador.Guardado::especie).distinct().toList();
		pregar(mundo, largo, hoje, vizinha, sorte, fora -> Pedido.sortear(Pedido.cartas(DadosDaVila.galetos(vila.estilo()), moram, fora, vizinha != null), sorte));
	}

	/**
	 * Os papéis de ontem saem e entram os de hoje. Sem ninguém em casa ainda, espera: alguém tem de pedir.
	 *
	 * @param quais escolhe os novos, sabendo que coisas não podem entrar
	 */
	private void pregar(ServerLevel mundo, LugarMemoria largo, long hoje, @Nullable Vila vizinha, RandomSource sorte, Function<Set<Coisa>, List<Pedido.Carta>> quais) {
		final List<Quem> gente = quemPede(mundo, largo, sorte);
		if (gente.isEmpty())
			return;
		final List<Anotado> guardados = anotados(mundo);
		final Set<Coisa> fora = postos.stream().map(Posto::coisa).collect(Collectors.toCollection(HashSet::new));
		guardados.forEach(a -> fora.add(a.bilhete().coisa()));
		final List<Posto> novos = new ArrayList<>();
		for (Posto p : postos)
			if (p.feito == 0 && guardados.stream().anyMatch(a -> a.bilhete().coisa() == p.coisa()))
				novos.add(new Posto(p.bilhete, p.onde, p.frente, false, 0));
			else if (chegouAqui(p) && mundo.getGameTime() - p.feito < CHEGOU_AGORA)
				novos.add(p);
			else
				tirar(mundo, p);
		for (Pedido.Carta c : quais.apply(fora)) {
			final Quem quem = quemPede(gente, c.pedido().coisa());
			final Lugar la = lugar(mundo, largo, novos, sorte);
			if (la == null)
				continue;
			novos.add(new Posto(new Bilhete(c.pedido().coisa(), c.nivel(), quem.casa.quem(quem.vaga), quem.casa.getBlockPos(), quem.vaga,
					c.pedido().tipo() != Pedido.Tipo.ENCOMENDA ? Optional.empty() : Optional.of(new Bilhete.Destino(vizinha.praca(), vizinha.nome()))), la.onde, la.frente, true, 0));
		}
		postos = List.copyOf(novos);
		dia = hoje;
		ouviu.clear();
		setChanged();
	}

	/** Para as provas: os papéis de hoje passam a ser estes. */
	void testePregar(ServerLevel mundo, List<Coisa> quais, int nivel, @Nullable Vila vizinha) {
		pregar(mundo, largo(), Dia.hoje(mundo), vizinha, mundo.getRandom(), fora -> quais.stream().map(c -> new Pedido.Carta(Pedido.de(c), nivel)).toList());
	}

	// ---------------------------------------------------------------- quem pede

	private record Quem(LugarMemoria casa, int vaga) {}

	/** Quem mora nesta vila e pode pedir, numa ordem que muda todo dia. */
	private static List<Quem> quemPede(ServerLevel mundo, LugarMemoria largo, RandomSource sorte) {
		final List<Quem> l = new ArrayList<>();
		Povo.casas(mundo).filter(c -> c.oficio() == null && !c.ehAPraca() && c.gente() > 0 && c.vila() != null && c.vila().praca().equals(largo.vila().praca()))
				.sorted(Comparator.comparingLong(c -> c.getBlockPos().asLong())).forEach(c -> {
					for (int vaga = 0; vaga < c.gente(); vaga++)
						l.add(new Quem(c, vaga));
				});
		Collections.shuffle(l, new Random(sorte.nextLong()));
		return l;
	}

	/** O primeiro da lista; a pipa no telhado e o berço, de preferência uma criança e um adulto. Quem pede sai da lista, se sobra gente. */
	private static Quem quemPede(List<Quem> gente, Coisa coisa) {
		final Quem q = gente.stream().filter(x -> coisa != Coisa.PIPA && coisa != Coisa.BERCO || Povos.crianca(x.casa.quem(x.vaga).cara()) == (coisa == Coisa.PIPA)).findFirst()
				.orElse(gente.getFirst());
		if (gente.size() > 1)
			gente.remove(q);
		return q;
	}

	/** O filhote que a vila pede por estes dias (null = ninguém em casa ainda, ou vila sem poleiro). */
	@Nullable PedeFilhote filhote(ServerLevel mundo) {
		final Quem quem = quemQuerFilhote(mundo);
		if (quem == null || PedeFilhote.poleiro(mundo, this).isEmpty())
			return null;
		final long hoje = Dia.hoje(mundo), lugar = Mth.getSeed(praca), vez = PedeFilhote.vez(hoje, lugar);
		return PedeFilhote.sortear(DadosDaVila.galetos(largo().vila().estilo()), quem.casa.quem(quem.vaga), PedeFilhote.faltam(hoje, lugar), trouxeram == vez, desta(vez));
	}

	private RandomSource desta(long vez) {
		return RandomSource.create(Mth.getSeed(praca) ^ vez * 0x9E3779B97F4A7C15L);
	}

	private @Nullable Quem quemQuerFilhote(ServerLevel mundo) {
		final LugarMemoria largo = largo();
		final List<Quem> gente = largo == null || largo.vila() == null ? List.of() : quemPede(mundo, largo, desta(~PedeFilhote.vez(Dia.hoje(mundo), Mth.getSeed(praca))));
		return gente.isEmpty() ? null : gente.getFirst();
	}

	/** Quem pediu o filhote, se está na rua. */
	@Nullable PovoEntity quemPedeFilhote(ServerLevel mundo) {
		final Quem q = quemQuerFilhote(mundo);
		return q == null ? null : q.casa.pessoa(q.vaga);
	}

	/** Alguém trouxe o filhote: até a próxima vez, a vila não pede outro. */
	void trouxeram(ServerLevel mundo) {
		trouxeram = PedeFilhote.vez(Dia.hoje(mundo), Mth.getSeed(praca));
		setChanged();
	}

	// ---------------------------------------------------------------- as coisas no largo

	/** Um lugar livre para mais uma coisa: um dos marcados para este tamanho de vila ou, se todos têm algo em cima, outro na beira do largo. */
	private @Nullable Lugar lugar(ServerLevel mundo, LugarMemoria largo, List<Posto> ocupados, RandomSource sorte) {
		final List<Lugar> l = new ArrayList<>(Pedido.cantos(largo.tamanho(), false).stream().map(c -> noMundo(largo, c)).toList());
		Collections.shuffle(l, new Random(sorte.nextLong()));
		for (int i = 0; i < 64; i++) {
			final double giro = sorte.nextDouble() * 2 * Math.PI, raio = DE + sorte.nextDouble() * (ATE - DE);
			final BlockPos p = praca.offset(Mth.floor(Math.cos(giro) * raio + 0.5), 0, Mth.floor(Math.sin(giro) * raio + 0.5));
			l.add(new Lugar(p, Direction.getApproximateNearest(praca.getX() - p.getX(), 0, praca.getZ() - p.getZ())));
		}
		return l.stream().filter(la -> ocupados.stream().noneMatch(o -> o.onde.closerThan(la.onde, 3)) && livre(mundo, la.onde)).findFirst().orElse(null);
	}

	/** Um lugar do largo, contado do meio dele como se o ladrilho olhasse para o norte, já no mundo. */
	static Lugar noMundo(LugarMemoria largo, Pedido.Canto c) {
		final Marca.Lugar l = new Marca("coisa", c.x(), 1, c.z(), c.frente()).noMundo(largo.getBlockPos(), largo.frente());
		return new Lugar(l.onde(), l.lado());
	}

	/** Nada em cima nem no lugar, e chão inteiro embaixo. */
	static boolean livre(ServerLevel mundo, BlockPos p) {
		if (!mundo.isLoaded(p))
			return false;
		final BlockState s = mundo.getBlockState(p), chao = mundo.getBlockState(p.below());
		return s.canBeReplaced() && s.getFluidState().isEmpty() && mundo.getBlockState(p.above()).isAir()
				&& (chao.isFaceSturdy(mundo, p.below(), Direction.UP) || chao.is(Blocks.DIRT_PATH)) && !chao.is(LadrilhoBlock.LADRILHO);
	}

	private void tirar(ServerLevel mundo, Posto p) {
		if (mundo.isLoaded(p.onde) && mundo.getBlockState(p.onde).is(CoisaBlock.COISA))
			mundo.removeBlock(p.onde, false);
	}

	/** Cada coisa no seu lugar e no estado certo; as de outro dia, só enquanto quem as pegou está por perto. */
	private void arrumar(ServerLevel mundo, LugarMemoria largo) {
		final List<Anotado> guardados = anotados(mundo);
		final List<Posto> l = new ArrayList<>();
		for (Posto p : postos) {
			final boolean alguemTem = guardados.stream().anyMatch(a -> a.bilhete().coisa() == p.coisa());
			if (!p.deHoje && !alguemTem && p.feito == 0)
				tirar(mundo, p);
			else
				l.add(alguemTem && p.feito > 0 && mundo.getGameTime() - p.feito >= Pedido.VOLTA && p.bilhete.destino().map(d -> !d.praca().equals(praca)).orElse(true) ? p.com(0) : p);
		}
		for (Anotado a : guardados)
			if (l.stream().noneMatch(p -> p.coisa() == a.bilhete().coisa())) {
				final Lugar la = lugar(mundo, largo, l, mundo.getRandom());
				if (la != null)
					l.add(new Posto(a.bilhete(), la.onde, la.frente, false, 0));
			}
		for (int i = 0; i < l.size(); i++)
			l.set(i, porNoLugar(mundo, largo, l, l.get(i)));
		if (!l.equals(postos)) {
			postos = List.copyOf(l);
			setChanged();
		}
	}

	private Posto porNoLugar(ServerLevel mundo, LugarMemoria largo, List<Posto> todos, Posto p) {
		final BlockState quer = p.bloco(chegouAqui(p)), tem = mundo.getBlockState(p.onde);
		if (!mundo.isLoaded(p.onde) || tem.equals(quer))
			return p;
		if (tem.is(CoisaBlock.COISA)) {
			mundo.setBlock(p.onde, quer == null ? Blocks.AIR.defaultBlockState() : quer, Block.UPDATE_ALL);
			return p;
		}
		if (quer == null)
			return p;
		if (!livre(mundo, p.onde)) { // alguém construiu ali
			final Lugar la = lugar(mundo, largo, todos.stream().filter(o -> o != p).toList(), mundo.getRandom());
			return la == null ? p : p.em(la);
		}
		if (mundo.isUnobstructed(quer, p.onde, CollisionContext.empty())) // sem ninguém no lugar
			mundo.setBlock(p.onde, quer, Block.UPDATE_ALL);
		return p;
	}

	/** Esta caixa veio de outra vila para esta? */
	private boolean chegouAqui(Posto p) {
		return p.bilhete.destino().map(d -> d.praca().equals(praca)).orElse(false);
	}

	/** Ficou pronta: agora mesmo todo mundo vê. */
	void pronto(ServerLevel mundo, Posto p) {
		final Posto feito = p.com(mundo.getGameTime());
		postos = postos.stream().map(o -> o == p ? feito : o).toList();
		final BlockState s = feito.bloco(false);
		if (mundo.getBlockState(p.onde).is(CoisaBlock.COISA))
			mundo.setBlock(p.onde, s == null ? Blocks.AIR.defaultBlockState() : s, Block.UPDATE_ALL);
		setChanged();
	}

	/** A encomenda de outra vila chegou: a caixa fica no largo, aberta, até o fim do dia. */
	void receber(ServerLevel mundo, Bilhete bilhete) {
		final LugarMemoria largo = largo();
		final Lugar la = largo == null || postos.stream().anyMatch(this::chegouAqui) ? null : lugar(mundo, largo, postos, mundo.getRandom());
		if (la == null)
			return;
		final Posto p = new Posto(bilhete, la.onde, la.frente, false, mundo.getGameTime());
		postos = Stream.concat(postos.stream(), Stream.of(p)).toList();
		mundo.setBlock(la.onde, p.bloco(true), Block.UPDATE_ALL);
		setChanged();
	}

	// ---------------------------------------------------------------- quem pediu fica por perto

	/** Quem pediu isto, se está na rua agora. */
	static @Nullable PovoEntity quemPediu(ServerLevel mundo, Bilhete b) {
		return mundo.isLoaded(b.casa()) && mundo.getBlockEntity(b.casa()) instanceof LugarMemoria casa ? casa.pessoa(b.vaga()) : null;
	}

	/** Quem pediu vai para o lado da coisa de vez em quando, e conta o que houve a quem chega perto. */
	private void chamar(ServerLevel mundo) {
		for (Posto p : postos) {
			final PovoEntity quem = !p.deHoje || p.feito > 0 ? null : quemPediu(mundo, p.bilhete);
			if (quem == null || !(quem.rotina instanceof Morador m) || !m.sozinha() || quem.isPassenger())
				continue;
			if (!quem.position().closerThan(p.meio(), AO_LADO + 0.5)) {
				final BlockPos ali = mundo.getGameTime() / 20 % 5 != 0 ? null : aoLado(mundo, p);
				if (ali != null)
					m.ir(ali, () -> {
						m.virar(Rotina.giro(quem.position(), p.meio()));
						m.ficar(FICA);
					});
				continue;
			}
			final long agora = mundo.getGameTime();
			for (ServerPlayer j : mundo.players()) {
				final String chave = j.getUUID() + " " + p.coisa().id();
				if (!j.isSpectator() && j.closerThan(quem, OUVE) && agora >= ouviu.getOrDefault(chave, 0L) && Anotados.de(j).achar(praca(), p.coisa()) == null
						&& Povo.podeOuvir(j.getUUID(), agora, 2 * Rotina.FALA)) {
					ouviu.put(chave, agora + DE_NOVO);
					m.conversar(j);
					quem.dizer(p.coisa().fala());
					break;
				}
			}
		}
	}

	/** Um canto livre ao lado da coisa, sem ficar na frente dela. */
	private static @Nullable BlockPos aoLado(ServerLevel mundo, Posto p) {
		final Direction lado = p.frente.getClockWise();
		return Stream.of(p.onde.relative(lado), p.onde.relative(lado.getOpposite()), p.onde.relative(lado).relative(p.frente), p.onde.relative(lado.getOpposite()).relative(p.frente),
				p.onde.relative(p.frente, 2)).filter(c -> Rotina.livre(mundo, c)).findFirst().orElse(null);
	}

	// ---------------------------------------------------------------- o bloco sai do mundo; memória

	@Override
	public void setRemoved() {
		super.setRemoved();
		ABERTOS.remove(this);
	}

	@Override
	public void preRemoveSideEffects(BlockPos onde, BlockState estado) {
		super.preRemoveSideEffects(onde, estado);
		if (level instanceof ServerLevel mundo)
			postos.forEach(p -> tirar(mundo, p));
		postos = List.of();
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		praca = entrada.read("praca", BlockPos.CODEC).orElse(null);
		dia = entrada.getLongOr("dia", -1);
		trouxeram = entrada.getLongOr("filhote", Long.MIN_VALUE);
		postos = entrada.read("postos", Posto.CODEC.listOf()).orElse(List.of());
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		if (praca != null)
			saida.store("praca", BlockPos.CODEC, praca);
		saida.putLong("dia", dia);
		if (trouxeram != Long.MIN_VALUE)
			saida.putLong("filhote", trouxeram);
		if (!postos.isEmpty())
			saida.store("postos", Posto.CODEC.listOf(), postos);
	}
}
