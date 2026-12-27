package br.galetocraft.vila;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Stream;

import br.galetocraft.balanca.BalancaBlock;
import br.galetocraft.balanca.BalancaMemoria;
import br.galetocraft.desafio.CopaBlock;
import br.galetocraft.evento.Canto;
import br.galetocraft.evento.PalcoBlock;
import br.galetocraft.evento.PalcoMemoria;
import br.galetocraft.foto.PanoBlock;
import br.galetocraft.registro.BlocoDoTerreiro;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O que uma banca, um capacho ou um ladrilho lembra: o estilo da vila, quantas pessoas ele chama e os lugares que elas conhecem.
 * As pessoas em si nunca são salvas: enquanto há alguém por perto, {@link Povo} as traz, sempre com o mesmo corpo e o mesmo nome.
 */
public final class LugarMemoria extends BlockEntity {
	static BlockEntityType<LugarMemoria> TIPO;

	private String estilo = "", tamanho = "";
	private int gente = -1, porta;
	private List<Marca> marcas = List.of();
	/** Se este é o ladrilho da praça: onde ele pôs o quadro de pedidos (null = ainda não pôs). Quebrado, ele não volta. */
	private @Nullable BlockPos quadro;
	/** E, se é o de uma cidade, onde pôs a chave da Copa dos Espantalhos. */
	private @Nullable BlockPos copa;
	/** Onde pôs o caixote do concurso de canto. */
	private @Nullable BlockPos palco;
	/** E a balança: o lugar do estrado. */
	private @Nullable BlockPos balanca;
	/** E o estúdio do fotógrafo: o meio do pano. */
	private @Nullable BlockPos estudio;

	// ---- só enquanto o mundo está aberto
	/** Quem saiu desta casa e está no mundo, cada um na sua vaga (null = está em casa). */
	PovoEntity @Nullable [] pessoas;
	private @Nullable List<Marca.Lugar> lugares;
	private @Nullable Vila vila;
	private boolean procurouVila;
	/** Onde esta casa começa na fila de quem mora na vila (null = ainda não contou). */
	private @Nullable Integer fila;
	/** Alguém está perto: a casa está funcionando. */
	boolean acordada;
	/** Quando a próxima pessoa pode sair pela porta: um de cada vez. */
	long proxima;
	/** A última hora do dia em que olhou o relógio (para o sino), −1 = ainda não olhou. */
	int relogio = -1;
	/** Se este é o ladrilho da praça: até quando um galeto está acendendo ou apagando os lampiões, um por um ({@link Lampioes}). */
	long aMao;
	/** Se este é o ladrilho da praça e há Rinha nela, ou um concurso de canto: o meio da roda. */
	@Nullable Vec3 rinha;
	/** E, se é um concurso, o que a gente precisa saber para assistir. */
	@Nullable Show show;

	/**
	 * Um concurso de canto no largo.
	 *
	 * @param meio  onde está o caixote
	 * @param juiz  onde fica quem julga: dali até o caixote ninguém para nem passa, para não tapar a vista
	 * @param canta em cima do caixote agora (null = ninguém)
	 */
	public record Show(Vec3 meio, Vec3 juiz, @Nullable Entity canta) {
		private static final double LARGO = 2.6;

		/** O lado de quem julga, visto do caixote, em radianos. */
		double frente() {
			return Math.atan2(juiz.z - meio.z, juiz.x - meio.x);
		}

		/** Quem está aqui está na frente de quem julga, ou colado nele? */
		boolean tapa(double x, double z) {
			final double lx = meio.x - juiz.x, lz = meio.z - juiz.z, quanto = Math.clamp(((x - juiz.x) * lx + (z - juiz.z) * lz) / (lx * lx + lz * lz), 0, 1);
			return Math.hypot(x - juiz.x - lx * quanto, z - juiz.z - lz * quanto) < LARGO;
		}
	}

	public LugarMemoria(BlockPos onde, BlockState estado) {
		super(TIPO, onde, estado);
	}

	void tick(ServerLevel mundo) {
		if (Math.floorMod(mundo.getGameTime() + getBlockPos().hashCode(), 20L) == 0)
			Povo.cuidar(mundo, this);
	}

	// ---------------------------------------------------------------- o que é

	@Nullable Oficio oficio() {
		return getBlockState().getBlock() instanceof BancaBlock ? getBlockState().getValue(BancaBlock.OFICIO) : null;
	}

	/** É o ladrilho grande, do meio da praça? */
	boolean ehAPraca() {
		return getBlockState().getBlock() instanceof LadrilhoBlock && getBlockState().getValue(LadrilhoBlock.GRANDE);
	}

	Direction frente() {
		return getBlockState().getValue(BlocoDoTerreiro.FACING);
	}

	String estilo() {
		return estilo;
	}

	/** "sitio", "vila" ou "cidade"; vazio num bloco posto à mão. */
	String tamanho() {
		return tamanho;
	}

	@Nullable BlockPos quadro() {
		return quadro;
	}

	/** O largo de uma vila tem um quadro de pedidos: na primeira vez que alguém chega perto, o ladrilho do meio o põe. */
	void porOQuadro(ServerLevel mundo) {
		if (quadro != null || tamanho.isEmpty() || !ehAPraca() || vila() == null)
			return;
		quadro = Quadro.nascer(mundo, this);
		if (quadro != null)
			setChanged();
	}

	/** E o largo de uma cidade, a chave da Copa dos Espantalhos. */
	void porACopa(ServerLevel mundo) {
		if (copa != null || !ehAPraca() || vila() == null)
			return;
		for (Pedido.Canto c : Pedido.daCopa(tamanho)) {
			final QuadroMemoria.Lugar la = QuadroMemoria.noMundo(this, c);
			final BlockPos meio = la.onde().above();
			if (!CopaBlock.nove(meio, la.frente()).stream().limit(3).allMatch(p -> QuadroMemoria.livre(mundo, p) && mundo.getBlockState(p.above(2)).isAir()
					&& QuadroMemoria.livre(mundo, p.relative(la.frente()))))
				continue;
			CopaBlock.por(mundo, meio, la.frente());
			copa = meio;
			setChanged();
			return;
		}
	}

	/** O largo de toda vila tem um caixote em que se canta. Já está ali? Então ele fica sabendo se hoje é dia. */
	void porOPalco(ServerLevel mundo) {
		if (!ehAPraca() || vila() == null)
			return;
		if (palco != null) {
			if (mundo.isLoaded(palco) && mundo.getBlockEntity(palco) instanceof PalcoMemoria m)
				m.hoje(Canto.aberto(mundo));
			return;
		}
		for (Pedido.Canto c : Pedido.doPalco(tamanho)) {
			final QuadroMemoria.Lugar la = QuadroMemoria.noMundo(this, c);
			if (!QuadroMemoria.livre(mundo, la.onde()) || !QuadroMemoria.livre(mundo, la.onde().relative(la.frente())))
				continue;
			PalcoBlock.por(mundo, la.onde(), la.frente(), estilo, getBlockPos());
			palco = la.onde();
			setChanged();
			return;
		}
	}

	/** E uma balança, com o estrado virado para o largo e lugar dos dois lados: a coluna de um, e do outro o galeto que chega. */
	void porABalanca(ServerLevel mundo) {
		if (!ehAPraca() || balanca != null || vila() == null)
			return;
		for (Pedido.Canto c : Pedido.daBalanca(tamanho)) {
			final QuadroMemoria.Lugar la = QuadroMemoria.noMundo(this, c);
			final BlockPos coluna = BalancaBlock.coluna(la.onde(), la.frente()), chega = la.onde().relative(la.frente().getClockWise());
			if (!Stream.of(la.onde(), coluna, chega, la.onde().relative(la.frente())).allMatch(p -> QuadroMemoria.livre(mundo, p)))
				continue;
			BalancaBlock.por(mundo, la.onde(), la.frente());
			if (mundo.getBlockEntity(la.onde()) instanceof BalancaMemoria m)
				m.nasceu(getBlockPos());
			balanca = la.onde();
			setChanged();
			return;
		}
	}

	/** Nas vilas e nas cidades, o estúdio do fotógrafo; com ele, mais uma pessoa trabalha no largo ({@link Fotografo}). */
	void porOEstudio(ServerLevel mundo) {
		if (!ehAPraca() || estudio != null || vila() == null)
			return;
		for (Pedido.Canto c : Pedido.doEstudio(tamanho)) {
			final QuadroMemoria.Lugar la = QuadroMemoria.noMundo(this, c);
			if (!PanoBlock.chao(la.onde(), la.frente()).allMatch(p -> QuadroMemoria.livre(mundo, p))
					|| PanoBlock.postos(PanoBlock.maquina(la.onde(), la.frente()), la.frente()).noneMatch(p -> QuadroMemoria.livre(mundo, p))
					|| !PanoBlock.nove(la.onde().relative(la.frente(), -1).above(), la.frente()).stream().allMatch(p -> mundo.getBlockState(p).canBeReplaced()))
				continue;
			estudio = PanoBlock.por(mundo, la.onde(), la.frente(), estilo);
			setChanged();
			return;
		}
	}

	/** O meio do pano do estúdio, ou null. */
	@Nullable BlockPos estudio() {
		return estudio;
	}

	/** Os lugares que a gente daqui conhece, já no mundo. */
	List<Marca.Lugar> lugares() {
		if (lugares == null)
			lugares = marcas.stream().map(m -> m.noMundo(getBlockPos(), frente())).toList();
		return lugares;
	}

	Stream<Marca.Lugar> lugares(String tipo) {
		return lugares().stream().filter(l -> l.tipo().equals(tipo));
	}

	/** A vila em que este bloco está, ou null se alguém o pôs fora de uma. */
	@Nullable Vila vila() {
		if (!procurouVila && level instanceof ServerLevel mundo) {
			vila = Vilas.daqui(mundo, getBlockPos());
			procurouVila = true;
		}
		return vila;
	}

	/** O ladrilho do meio da praça da vila, se já está carregado. */
	@Nullable LugarMemoria praca() {
		return vila() != null && level.isLoaded(vila.praca()) && level.getBlockEntity(vila.praca().below()) instanceof LugarMemoria m ? m : null;
	}

	// ---------------------------------------------------------------- quem é cada um

	/** Quantas pessoas este bloco chama: uma por banca; nos outros, o que o gerador escreveu (um capacho posto à mão chama uma), e mais quem fotografa. */
	int gente() {
		return oficio() != null ? 1 : gente >= 0 ? gente + (estudio == null ? 0 : 1) : getBlockState().getBlock() instanceof CapachoBlock ? 1 : 0;
	}

	/** O que decide o corpo, o nome e os hábitos da pessoa desta vaga: só o lugar da casa dela. */
	long semente(int vaga) {
		return semente(getBlockPos(), vaga);
	}

	private static long semente(BlockPos casa, int vaga) {
		final long s = Mth.getSeed(casa) * 31 + vaga * 7919L;
		return s ^ s >>> 17;
	}

	/** Quem é a pessoa desta vaga: numa vila, sai da fila dela; num bloco posto à mão, do lugar dele. */
	Pessoa quem(int vaga) {
		if (vila() == null) {
			final Oficio oficio = oficio() == null ? Oficio.MORADOR : oficio();
			return Povos.sorteada(oficio, corpo(oficio, getBlockPos(), vaga), semente(vaga), new HashSet<>());
		}
		if (oficio() != null)
			return vendedor(Vizinhos.de(vila), oficio(), getBlockPos());
		if (fila == null)
			fila = Vizinhos.fila((ServerLevel) level, getBlockPos());
		return Vizinhos.de(vila).morador(fila + porta + vaga);
	}

	private static int corpo(Oficio oficio, BlockPos casa, int vaga) {
		return (int) Math.floorMod(semente(casa, vaga) >>> 3, (long) oficio.corpos);
	}

	/** Quem vende numa banca de vila que pode nem estar carregada. */
	static Pessoa vendedor(Vizinhos vila, Oficio oficio, BlockPos banca) {
		return vila.vendedor(oficio, corpo(oficio, banca, 0));
	}

	/** É a vaga de quem fotografa? É a última do largo. */
	boolean fotografa(int vaga) {
		return estudio != null && vaga == gente;
	}

	/** Quem está fora de casa nesta vaga agora (null = ninguém). */
	@Nullable PovoEntity pessoa(int vaga) {
		if (pessoas == null || vaga >= pessoas.length)
			return null;
		final PovoEntity p = pessoas[vaga];
		return p == null || p.isRemoved() ? null : p;
	}

	void saiu(int vaga, PovoEntity quem) {
		if (pessoas == null)
			pessoas = new PovoEntity[gente()];
		else if (pessoas.length < gente()) // o estúdio acabou de ganhar o seu lugar: os outros continuam na rua
			pessoas = Arrays.copyOf(pessoas, gente());
		pessoas[vaga] = quem;
	}

	/** Quem foi passear longe de casa ainda pode estar na frente de quem joga. */
	boolean alguemVe(ServerLevel mundo) {
		if (pessoas != null)
			for (PovoEntity p : pessoas)
				if (p != null && !p.isRemoved() && p.rotina.alguemVe(mundo))
					return true;
		return false;
	}

	/** Todos voltam para dentro de uma vez: ninguém está olhando, ou o bloco acabou. */
	void recolher() {
		if (pessoas != null)
			for (PovoEntity p : pessoas)
				if (p != null) {
					if (!isRemoved() && p.rotina != null)
						p.rotina.fechar();
					p.discard();
				}
		pessoas = null;
		acordada = false;
	}

	void atender(ServerPlayer jogador) {
		final Oficio oficio = oficio();
		final Vila onde = vila();
		final PovoEntity pessoa = pessoa(0);
		if (oficio != null)
			BancaBlock.atendimento.atender(jogador, quem(0), getBlockPos(), onde == null ? "" : onde.estilo(), onde == null ? null : onde.praca(),
					pessoa != null && getBlockState().getValue(BancaBlock.ABERTA) ? pessoa : null);
	}

	// ---------------------------------------------------------------- o bloco sai do mundo

	@Override
	public void setRemoved() {
		super.setRemoved();
		if (level instanceof ServerLevel) {
			recolher();
			Povo.fechou(this);
		}
	}

	@Override
	public void preRemoveSideEffects(BlockPos onde, BlockState estado) {
		super.preRemoveSideEffects(onde, estado);
		if (level instanceof ServerLevel mundo && vila() != null)
			LivroDeVilas.de(mundo).tirar(vila.praca(), onde);
	}

	@Override
	public void setBlockState(BlockState estado) {
		super.setBlockState(estado);
		lugares = null;
	}

	// ---------------------------------------------------------------- memória

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		estilo = entrada.getStringOr("estilo", "");
		tamanho = entrada.getStringOr("tamanho", "");
		gente = Math.min(8, entrada.getIntOr("gente", -1));
		porta = entrada.getIntOr("porta", 0);
		marcas = entrada.read("marcas", Marca.CODEC.listOf()).orElse(List.of());
		quadro = entrada.read("quadro", BlockPos.CODEC).orElse(null);
		copa = entrada.read("copa", BlockPos.CODEC).orElse(null);
		palco = entrada.read("palco", BlockPos.CODEC).orElse(null);
		balanca = entrada.read("balanca", BlockPos.CODEC).orElse(null);
		estudio = entrada.read("estudio", BlockPos.CODEC).orElse(null);
		lugares = null;
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		if (!estilo.isEmpty())
			saida.putString("estilo", estilo);
		if (!tamanho.isEmpty())
			saida.putString("tamanho", tamanho);
		if (gente >= 0)
			saida.putInt("gente", gente);
		if (porta != 0)
			saida.putInt("porta", porta);
		if (!marcas.isEmpty())
			saida.store("marcas", Marca.CODEC.listOf(), marcas);
		if (quadro != null)
			saida.store("quadro", BlockPos.CODEC, quadro);
		if (copa != null)
			saida.store("copa", BlockPos.CODEC, copa);
		if (palco != null)
			saida.store("palco", BlockPos.CODEC, palco);
		if (balanca != null)
			saida.store("balanca", BlockPos.CODEC, balanca);
		if (estudio != null)
			saida.store("estudio", BlockPos.CODEC, estudio);
	}
}
