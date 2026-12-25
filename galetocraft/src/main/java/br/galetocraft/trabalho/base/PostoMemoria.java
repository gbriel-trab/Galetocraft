package br.galetocraft.trabalho.base;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Um posto da base: o bloco em que um galeto trabalha. Ele não sabe de galeto nenhum: a base escala quem vem ({@link #escalar}) e o
 * posto faz a conta do tempo. A conta não depende do corpo de ninguém: galeto sem caminho, dono longe ou pedaço de mundo fechado
 * não param o serviço, e o que passou de tempo é acertado quando alguém volta.
 */
public abstract class PostoMemoria extends BlockEntity {
	/** De quanto em quanto tempo o posto acerta a conta, e quantos serviços faz de cada vez depois de uma ausência comprida. */
	private static final int ACERTO = 10, DE_UMA_VEZ = 64;
	/** Mais que isto sem ninguém por perto é ausência; quem dorme de noite descontou o sono dela. */
	private static final int AUSENCIA = 1200;
	private static final double DE_DIA = 0.6;

	/**
	 * Quem trabalha aqui.
	 *
	 * @param ritmo quantas vezes mais rápido que um galeto de talento 1 e nível 0, já com o que a base dá de pressa
	 * @param noite trabalha também de noite
	 */
	public record Escalado(UUID galeto, String especie, double ritmo, boolean noite) {
		static final Codec<Escalado> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.CODEC.fieldOf("galeto").forGetter(Escalado::galeto),
				Codec.STRING.fieldOf("especie").forGetter(Escalado::especie),
				Codec.DOUBLE.fieldOf("ritmo").forGetter(Escalado::ritmo),
				Codec.BOOL.optionalFieldOf("noite", false).forGetter(Escalado::noite)).apply(i, Escalado::new));
	}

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

	protected PostoMemoria(BlockEntityType<?> tipo, BlockPos onde, BlockState estado) {
		super(tipo, onde, estado);
	}

	// ---------------------------------------------------------------- o que cada posto diz de si

	/** Que trabalho se faz aqui. */
	public abstract Talento talento();

	/** Quantos ticks um galeto de ritmo 1 leva em cada serviço. */
	protected abstract double ticksPorServico();

	/** O que impede o serviço agora, pela parte do bloco (cheio, sem água, sem material); null = há o que fazer. */
	protected abstract @Nullable Parado impede(ServerLevel mundo);

	/** Faz até {@code quantos} serviços e diz quantos fez; menos que o pedido quer dizer que acabou o que fazer. */
	protected abstract int servir(ServerLevel mundo, int quantos);

	/** Quantos trabalham aqui ao mesmo tempo. */
	public int lugares() {
		return 1;
	}

	/** Para onde quem trabalha aqui olha e perto de onde fica: o próprio bloco, ou o pedaço da obra em que se está mexendo. */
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
		return p != null ? p : turma.isEmpty() ? Parado.SEM_GENTE : null;
	}

	public final boolean ligado() {
		return ligado;
	}

	/** Desligado, ninguém vem e a conta não corre. */
	public final void ligar(ServerLevel mundo, boolean sim) {
		if (sim == ligado)
			return;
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

	/** A base mudou a turma: a conta de quem estava é acertada antes. */
	public final void escalar(ServerLevel mundo, List<Escalado> quem) {
		if (quem.equals(turma))
			return;
		acertar(mundo);
		turma = List.copyOf(quem);
		setChanged();
		mudou();
	}

	/** A turma ou o que há aqui mudou: quem tem desenho ou tela para atualizar faz aqui. */
	protected void mudou() {}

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
		if ((mundo.getGameTime() + worldPosition.hashCode()) % ACERTO == 0 || andamento >= 1)
			acertar(mundo);
	}

	/** Conta como se estes ticks a mais já tivessem passado: é a pressa que um galeto de Energia dá. */
	public final void adiantar(int ticks) {
		if (conta > 0)
			conta -= ticks;
	}

	private void acertar(ServerLevel mundo) {
		final long agora = mundo.getGameTime(), passou = conta == 0 ? 0 : Math.max(0, agora - conta);
		conta = agora;
		if (turma.isEmpty()) {
			andamento = Math.min(andamento, 0.999);
			return;
		}
		final double[] ritmos = turma.stream().mapToDouble(e -> e.ritmo * (passou > AUSENCIA && !e.noite ? DE_DIA : 1)).toArray();
		double soma = 0;
		for (double r : ritmos)
			soma += r;
		andamento += passou * soma / ticksPorServico();
		final int quer = (int) Math.min(DE_UMA_VEZ, Math.floor(andamento));
		if (quer < 1 || soma <= 0)
			return;
		final int fez = servir(mundo, quer);
		andamento = fez < quer ? 0 : andamento - fez;
		for (int i = 0; i < ritmos.length; i++)
			feitos.merge(turma.get(i).galeto, fez * ritmos[i] / soma, Double::sum);
		setChanged();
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

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		dono = entrada.read("dono", UUIDUtil.CODEC).orElse(null);
		nomeDoDono = entrada.getStringOr("nome_do_dono", "");
		turma = entrada.read("turma", Escalado.CODEC.listOf()).orElse(List.of());
		ligado = entrada.getBooleanOr("ligado", true);
		andamento = entrada.getDoubleOr("andamento", 0);
		conta = entrada.getLongOr("conta", 0);
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		saida.storeNullable("dono", UUIDUtil.CODEC, dono);
		saida.putString("nome_do_dono", nomeDoDono);
		if (!turma.isEmpty())
			saida.store("turma", Escalado.CODEC.listOf(), turma);
		saida.putBoolean("ligado", ligado);
		saida.putDouble("andamento", andamento);
		saida.putLong("conta", conta);
	}
}
