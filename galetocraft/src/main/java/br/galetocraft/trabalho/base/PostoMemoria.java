package br.galetocraft.trabalho.base;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.casa.PoleiroRegras;
import br.galetocraft.trabalho.Servico;
import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Um posto da base: o bloco em que um galeto trabalha. Ele não sabe de galeto nenhum: a base escala quem vem ({@link #escalar}) e o
 * posto faz a conta do tempo. A conta não depende do corpo de ninguém: galeto sem caminho, dono longe ou pedaço de mundo fechado
 * não param o serviço, e o que passou de tempo é acertado quando alguém volta.
 */
public abstract class PostoMemoria extends BlockEntity implements Ponto {
	/** De quanto em quanto tempo o posto acerta a conta, e quantos serviços faz de cada vez depois de uma ausência comprida. */
	private static final int ACERTO = 10, DE_UMA_VEZ = 64;
	/** Mais que isto sem ninguém por perto é ausência: quem dorme de noite trabalhou metade dela. */
	private static final int AUSENCIA = 1200;
	private static final double DE_DIA = 0.5;
	/** Quantos acertos esperar, depois de uma ausência, pelo que há em volta do posto ({@link #chegouTudo}). */
	private static final int ESPERA = 20;
	/** Mais ou menos de quantos em quantos ticks sai um golpe, o mínimo entre dois, e quanto antes do serviço o gesto começa. */
	private static final double GOLPE = 40, GOLPE_RAPIDO = 24, ANTES = 10;

	/**
	 * Quem trabalha aqui.
	 *
	 * @param nivel o nível do talento dele neste trabalho, de 1 a 4
	 * @param ritmo quantas vezes mais rápido que um galeto de talento 1 e nível 0, já com o que a base dá de pressa
	 * @param noite trabalha também de noite; quem não trabalha fica no posto, dormindo, e a conta espera por ele
	 */
	public record Escalado(UUID galeto, String especie, int nivel, double ritmo, boolean noite) {
		static final Codec<Escalado> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.CODEC.fieldOf("galeto").forGetter(Escalado::galeto),
				Codec.STRING.fieldOf("especie").forGetter(Escalado::especie),
				Codec.INT.optionalFieldOf("nivel", 1).forGetter(Escalado::nivel),
				Codec.DOUBLE.fieldOf("ritmo").forGetter(Escalado::ritmo),
				Codec.BOOL.optionalFieldOf("noite", false).forGetter(Escalado::noite)).apply(i, Escalado::new));

		public Escalado(UUID galeto, String especie, double ritmo, boolean noite) {
			this(galeto, especie, 1, ritmo, noite);
		}
	}

	private static final Codec<Map<UUID, Double>> FEITOS = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.DOUBLE);

	private @Nullable UUID dono;
	private String nomeDoDono = "";
	private List<Escalado> turma = List.of();
	private boolean ligado = true;
	/** O pedaço do próximo serviço que já está feito (de 0 a 1), ou os que ainda faltam acertar depois de uma ausência. */
	private double andamento;
	/** Até que tick do jogo a conta está certa (0 = nunca começou). */
	private long conta;
	/** Serviços feitos por cada um desde a última vez que a base perguntou. */
	private final Map<UUID, Double> feitos = new HashMap<>();
	/** O poleiro que escalou a turma, se foi um: sem ele não há mais turma. */
	private @Nullable BlockPos base;
	private int esperou;
	/** Ainda está fazendo os serviços do tempo em que não havia ninguém por perto. */
	private boolean devendo;
	/** O que quem está por perto já sabe daqui: por que parou e quantos serviços saem por tick. No cliente, é o que o servidor contou. */
	private @Nullable Parado visto;
	private double velocidade;
	private boolean contado;
	/** Até quando a conta do tempo espera: alguém está fazendo o serviço com o próprio corpo, bloco a bloco. */
	private long emPessoa;

	protected PostoMemoria(BlockEntityType<?> tipo, BlockPos onde, BlockState estado) {
		super(tipo, onde, estado);
	}

	// ---------------------------------------------------------------- o que cada posto diz de si

	/** Que trabalho se faz aqui. */
	@Override
	public abstract Talento talento();

	/** Quantos ticks um galeto de ritmo 1 leva em cada serviço. */
	protected abstract double ticksPorServico();

	/** O que impede o serviço agora, pela parte do bloco (cheio, sem água, sem material); null = há o que fazer. */
	protected abstract @Nullable Parado impede(ServerLevel mundo);

	/**
	 * Faz até {@code quantos} serviços e diz quantos fez; menos que o pedido quer dizer que acabou o que fazer. Só é chamado quando há
	 * serviço ({@link #temServico}).
	 */
	protected abstract int servir(ServerLevel mundo, int quantos);

	/**
	 * O que este galeto faz aqui com o próprio corpo, bloco a bloco, enquanto há quem veja (null = aqui se trabalha parado, ao lado do
	 * posto, e a conta é só pelo tempo). É um para cada vez que ele vem.
	 */
	public @Nullable Servico comCorpo(UUID galeto) {
		return null;
	}

	/** Alguém está aqui em pessoa: o que se faz é o que ele faz, e a conta do tempo espera. */
	public final void emPessoa(ServerLevel mundo, UUID galeto, int fez) {
		emPessoa = mundo.getGameTime() + 2 * ACERTO;
		if (fez > 0) {
			feitos.merge(galeto, (double) fez, Double::sum);
			setChanged();
		}
	}

	/** Quantos trabalham aqui ao mesmo tempo. */
	public int lugares() {
		return 1;
	}

	/** Para onde quem trabalha aqui olha e perto de onde fica: o próprio bloco, ou o pedaço da obra em que se está mexendo. */
	@Override
	public Vec3 foco() {
		return Vec3.atCenterOf(worldPosition);
	}

	/** Vale a pena mandar alguém para cá agora? */
	public final boolean temServico(ServerLevel mundo) {
		return ligado && impede(mundo) == null;
	}

	/** Por que está parado, ou null se está andando. */
	public final @Nullable Parado parado(ServerLevel mundo) {
		if (!ligado)
			return Parado.DESLIGADO;
		final Parado p = impede(mundo);
		return p != null ? p : ajudado(mundo) ? null : turma.isEmpty() ? Parado.SEM_GENTE : ritmo(mundo) <= 0 ? Parado.DORMINDO : null;
	}

	/** Alguém de fora da turma está fazendo o serviço agora? */
	protected boolean ajudado(ServerLevel mundo) {
		return false;
	}

	/** O ritmo de todos os que estão acordados agora, somado. */
	private double ritmo(ServerLevel mundo) {
		final boolean dia = PoleiroRegras.hora(mundo) == PoleiroRegras.Hora.DIA;
		return turma.stream().filter(e -> e.noite || dia).mapToDouble(Escalado::ritmo).sum();
	}

	public final boolean ligado() {
		return ligado;
	}

	/** Desligado, ninguém vem e a conta não corre. */
	public final void ligar(ServerLevel mundo, boolean sim) {
		if (sim == ligado)
			return;
		esperou = ESPERA;
		escalar(mundo, List.of());
		ligado = sim;
		setChanged();
		mudou();
	}

	// ---------------------------------------------------------------- dono e turma

	public @Nullable UUID dono() {
		return dono;
	}

	public String nomeDoDono() {
		return nomeDoDono;
	}

	public boolean ehDe(Player jogador) {
		return jogador.getUUID().equals(dono);
	}

	/** Quem pôs o bloco é o dono do posto. */
	public void tomarPosse(Player jogador) {
		dono = jogador.getUUID();
		nomeDoDono = jogador.getPlainTextName();
		setChanged();
	}

	/** Quem trabalha aqui agora. */
	public final List<Escalado> turma() {
		return turma;
	}

	/** A base mudou a turma: a conta de quem estava é acertada antes (e, se ainda não dá, a turma nova espera a próxima vez). */
	public final void escalar(ServerLevel mundo, List<Escalado> quem) {
		if (quem.equals(turma) || !acertar(mundo))
			return;
		turma = List.copyOf(quem);
		setChanged();
		mudou();
	}

	/** O poleiro que manda gente para cá. Se ele acabar, a turma vai embora. */
	public final void daBase(@Nullable BlockPos poleiro) {
		if (Objects.equals(poleiro, base))
			return;
		base = poleiro;
		setChanged();
	}

	protected final @Nullable BlockPos base() {
		return base;
	}

	/** A turma ou o que há aqui mudou: quem tem desenho ou tela para atualizar faz aqui. */
	protected void mudou() {
		contado = false;
	}

	/** Leva a conta dos serviços de cada um desde a última vez (só os inteiros; o resto fica). */
	public final Map<UUID, Integer> levarFeitos() {
		final Map<UUID, Integer> m = new HashMap<>();
		feitos.replaceAll((id, n) -> {
			if (n >= 1)
				m.put(id, (int) Math.floor(n));
			return n - Math.floor(n);
		});
		feitos.values().removeIf(n -> n <= 0);
		return m;
	}

	// ---------------------------------------------------------------- a conta do tempo

	/** A cada tick do bloco, no servidor. */
	public void tick(ServerLevel mundo) {
		final boolean hora = (mundo.getGameTime() + worldPosition.hashCode()) % ACERTO == 0;
		if (hora && !turma.isEmpty() && base != null && mundo.isLoaded(base) && !(mundo.getBlockEntity(base) instanceof PoleiroMemoria))
			escalar(mundo, List.of());
		if (hora || andamento >= 1)
			acertar(mundo);
		if (hora)
			contar(mundo);
	}

	/** Depois de uma ausência, já está carregado o que este posto usa em volta? A conta espera um pouco por isso. */
	protected boolean chegouTudo(ServerLevel mundo) {
		return true;
	}

	/** Conta como se estes ticks a mais já tivessem passado: é a pressa que um galeto de Energia dá. */
	public final void adiantar(int ticks) {
		if (conta > 0)
			conta -= ticks;
		contado = false;
	}

	@Override
	public final void pancada(int servicos) {
		if (!turma.isEmpty())
			andamento += servicos; // o próximo tick os faz, se houver com quê
	}

	/** Faz os serviços do tempo que passou. False se ainda espera o mundo em volta chegar. */
	private boolean acertar(ServerLevel mundo) {
		final long agora = mundo.getGameTime(), passou = conta == 0 ? 0 : Math.max(0, agora - conta);
		final boolean ausencia = passou > AUSENCIA;
		if (!ausencia && agora < emPessoa) {
			conta = agora;
			devendo = false;
			return true;
		}
		if (ausencia && esperou++ < ESPERA && !chegouTudo(mundo))
			return false;
		esperou = 0;
		conta = agora;
		if (turma.isEmpty()) {
			andamento = Math.min(andamento, 0.999);
			return true;
		}
		if (ausencia) {
			devendo = true;
			voltou(mundo, passou);
		}
		final boolean dia = PoleiroRegras.hora(mundo) == PoleiroRegras.Hora.DIA;
		final double[] ritmos = turma.stream().mapToDouble(e -> e.ritmo * (e.noite ? 1 : ausencia ? DE_DIA : dia ? 1 : 0)).toArray();
		double soma = 0;
		for (double r : ritmos)
			soma += r;
		andamento += passou * soma / ticksPorServico();
		final int quer = (int) Math.min(DE_UMA_VEZ, Math.floor(andamento));
		if (quer < 1) {
			devendo = false;
			return true;
		}
		final int fez = temServico(mundo) ? servir(mundo, quer) : 0;
		andamento = fez < quer ? 0 : andamento - fez;
		// o que sobrou de uma ausência pode ser feito já de noite: o serviço é de quem está aqui
		for (Escalado e : turma)
			feitos.merge(e.galeto, fez * (soma > 0 ? ritmos[turma.indexOf(e)] / soma : 1.0 / turma.size()), Double::sum);
		setChanged();
		return true;
	}

	/** Passou muito tempo sem ninguém por perto (chamado uma vez, antes de fazer os serviços que faltam). */
	protected void voltou(ServerLevel mundo, long ticks) {}

	/** Os serviços pedidos agora ainda são os da ausência? */
	protected final boolean devendo() {
		return devendo;
	}

	/** Quanto falta para o próximo serviço, de 0 a 1 (para as telas e os desenhos). */
	public final double andamento() {
		return Math.min(1, andamento);
	}

	/** Só para os testes: faz de conta que este tempo passou desde a última conta. */
	public final void testePassar(ServerLevel mundo, long ticks) {
		conta = Math.max(1, mundo.getGameTime() - ticks);
		acertar(mundo);
	}

	// ---------------------------------------------------------------- para quem está olhando

	/** Quem está por perto fica sabendo quando muda quem trabalha aqui, a que velocidade, ou por que parou. */
	private void contar(ServerLevel mundo) {
		final Parado p = parado(mundo);
		final double v = p != null || mundo.getGameTime() < emPessoa ? 0 : ritmo(mundo) / ticksPorServico();
		if (contado && p == visto && v == velocidade)
			return;
		contado = true;
		visto = p;
		velocidade = v;
		mundo.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	/** Por que está parado, como quem olha sabe (null = está andando). No servidor, pode estar meio segundo atrás de {@link #parado}. */
	public final @Nullable Parado porQueParou() {
		return visto;
	}

	/** Há alguém trabalhando aqui agora, como quem olha sabe. */
	@Override
	public final boolean trabalhando() {
		return visto == null && !turma.isEmpty();
	}

	/** Alguns golpes por serviço, e o último cai junto com ele. */
	@Override
	public final boolean golpe(long agora) {
		if (velocidade <= 0)
			return false;
		if (1 / velocidade < GOLPE_RAPIDO)
			return agora % (int) GOLPE_RAPIDO == 0;
		final double porServico = Math.max(1, Math.round(1 / velocidade / GOLPE)), x = (andamento + (agora - conta + ANTES) * velocidade) * porServico;
		return Math.floor(x) > Math.floor(x - velocidade * porServico);
	}

	/** O pedaço do próximo serviço que já está feito neste instante, para o desenho da barrinha: anda sozinho no cliente. */
	public final double barra(float parcial) {
		final double a = andamento + (velocidade <= 0 || level == null ? 0 : Math.max(0, level.getGameTime() + parcial - conta) * velocidade);
		return a - Math.floor(a);
	}

	/** Quantos segundos faltam para o próximo serviço, arredondando para cima (0 = parado). */
	public final int faltam() {
		return velocidade <= 0 ? 0 : (int) Math.ceil((1 - barra(0)) / velocidade / 20);
	}

	/** Este posto na lista da aba Base. */
	final BaseNaTela.Linha linha(List<UUID> presos, Map<String, Integer> animo) {
		return new BaseNaTela.Linha(worldPosition, getBlockState().getBlock().asItem(), talento().id(), turma, Optional.ofNullable(visto), ligado, barra(0), velocidade, presos, animo);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registros) {
		final TagValueOutput saida = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registros);
		paraVer(saida);
		return saida.buildResult();
	}

	/** O que vai para quem está olhando, com os mesmos nomes do que é salvo. */
	protected void paraVer(ValueOutput saida) {
		guardarTurma(saida);
		saida.storeNullable("parado", Parado.CODEC, visto);
		saida.putDouble("velocidade", velocidade);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		dono = entrada.read("dono", UUIDUtil.CODEC).orElse(null);
		nomeDoDono = entrada.getStringOr("nome_do_dono", "");
		turma = entrada.read("turma", Escalado.CODEC.listOf()).orElse(List.of());
		ligado = entrada.getBooleanOr("ligado", true);
		andamento = entrada.getDoubleOr("andamento", 0);
		conta = entrada.getLongOr("conta", 0);
		feitos.clear();
		feitos.putAll(entrada.read("feitos", FEITOS).orElse(Map.of()));
		base = entrada.read("base", BlockPos.CODEC).orElse(null);
		visto = entrada.read("parado", Parado.CODEC).orElse(null);
		velocidade = entrada.getDoubleOr("velocidade", 0);
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		guardarTurma(saida);
		if (!feitos.isEmpty())
			saida.store("feitos", FEITOS, feitos);
		saida.storeNullable("base", BlockPos.CODEC, base);
	}

	private void guardarTurma(ValueOutput saida) {
		saida.storeNullable("dono", UUIDUtil.CODEC, dono);
		saida.putString("nome_do_dono", nomeDoDono);
		if (!turma.isEmpty())
			saida.store("turma", Escalado.CODEC.listOf(), turma);
		saida.putBoolean("ligado", ligado);
		saida.putDouble("andamento", andamento);
		saida.putLong("conta", conta);
	}
}
