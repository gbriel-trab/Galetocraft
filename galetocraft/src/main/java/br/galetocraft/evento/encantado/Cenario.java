package br.galetocraft.evento.encantado;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.evento.encantado.EncantadosRegras.Evento;
import br.galetocraft.evento.encantado.Quadro.Fase;
import br.galetocraft.evento.encantado.Quadro.Que;
import br.galetocraft.rinha.GerenciadorRinhas;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O cenário montado de um evento, só enquanto há alguém por perto: as coisas dele, a tarefa ({@link Provas}) e quem está vendo. Nada
 * disto é bloco: o mundo de ninguém muda. Tudo se faz com o corpo (andar, pular, agachar), sem tecla nova, e errar nunca machuca.
 */
final class Cenario {
	/** Uma coisa do cenário, do lado de cá. */
	static final class Coisa {
		final int id;
		final Que que;
		Vec3 onde;
		int estado;
		float giro;
		/** A pessoa que a carrega. */
		int quem = -1;
		/** Some neste tick do cenário (0 = fica). */
		int ate;

		private Coisa(int id, Que que, Vec3 onde) {
			this.id = id;
			this.que = que;
			this.onde = onde;
		}
	}

	/** Quantos ticks ele leva para chegar, depois da tarefa. */
	static final int VEM = 56;
	/** O cenário cabe em tantos blocos em volta do meio. */
	static final double RAIO = 11;

	final ServerLevel mundo;
	final Evento evento;
	final Vec3 meio;
	private final Map<Integer, Coisa> coisas = new LinkedHashMap<>();
	final Provas.Prova prova;
	private Fase fase = Fase.ESPERA;
	private int feitos, proximo, t, desde;
	private boolean mudou = true;

	Cenario(ServerLevel mundo, Evento evento, BlockPos onde, boolean jaVeio) {
		this.mundo = mundo;
		this.evento = evento;
		this.meio = Vec3.atBottomCenterOf(onde);
		this.prova = Provas.de(evento.prova());
		prova.c = this;
		if (jaVeio)
			fase = Fase.VEIO;
		else
			prova.montar();
	}

	Fase fase() {
		return fase;
	}

	int feitos() {
		return feitos;
	}

	int agora() {
		return t;
	}

	// ---------------------------------------------------------------- as coisas

	Coisa por(Que que, Vec3 onde) {
		final Coisa c = new Coisa(proximo++, que, onde);
		coisas.put(c.id, c);
		mudou = true;
		return c;
	}

	void tirar(Coisa c) {
		mudou |= coisas.remove(c.id) != null;
	}

	List<Coisa> todas(Que que) {
		return coisas.values().stream().filter(c -> c.que == que).toList();
	}

	void mudou() {
		mudou = true;
	}

	/** Mais um passo certo: um sino, cada vez mais agudo. */
	void fez(Vec3 onde) {
		feitos = Math.min(evento.passos(), feitos + 1);
		mudou = true;
		som(onde, SoundEvents.NOTE_BLOCK_BELL, 1.2f, (float) Math.pow(2, Math.min(12, feitos * 12.0 / evento.passos()) / 12));
	}

	/** Volta a este ponto da tarefa. */
	void refaz(int ate) {
		feitos = ate;
		mudou = true;
	}

	void som(Vec3 onde, SoundEvent qual, float volume, float tom) {
		mundo.playSound(null, onde.x, onde.y, onde.z, qual, SoundSource.NEUTRAL, volume, tom);
	}

	void som(Vec3 onde, Holder<SoundEvent> qual, float volume, float tom) {
		som(onde, qual.value(), volume, tom);
	}

	// ---------------------------------------------------------------- o chão

	/** O chão neste ponto, perto da altura do meio; null = buraco, barranco ou água funda. */
	@Nullable Vec3 noChao(double x, double z) {
		final int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		if (!mundo.isPositionEntityTicking(BlockPos.containing(x, meio.y, z)))
			return null;
		if (!mundo.dimensionType().hasCeiling()) {
			final int y = mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
			if (Math.abs(y - meio.y) > 4 || mundo.getFluidState(new BlockPos(bx, y - 2, bz)).is(FluidTags.WATER))
				return null;
			return new Vec3(x, y, z);
		}
		final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (int y = (int) meio.y + 3; y >= meio.y - 3; y--)
			if (mundo.getBlockState(p.set(bx, y, bz)).getCollisionShape(mundo, p).isEmpty() && mundo.getFluidState(p).isEmpty()
					&& mundo.getBlockState(p.set(bx, y + 1, bz)).getCollisionShape(mundo, p).isEmpty() && mundo.getBlockState(p.set(bx, y - 1, bz)).blocksMotion())
				return new Vec3(x, y, z);
		return null;
	}

	/** Neste rumo, à distância que ele quer ou ao mais perto dela que tiver chão. Em último caso, na altura do meio. */
	Vec3 naRoda(double angulo, double raio) {
		for (double r = raio; r > 1.5; r -= 0.75) {
			final Vec3 v = noChao(meio.x + Math.cos(angulo) * r, meio.z + Math.sin(angulo) * r);
			if (v != null)
				return v;
		}
		return meio.add(Math.cos(angulo) * 2, 0, Math.sin(angulo) * 2);
	}

	/** Um ponto qualquer a esta distância do meio, longe destes. */
	Vec3 algum(double de, double ate, double longe, List<Vec3> destes) {
		Vec3 melhor = null;
		double folga = -1;
		for (int i = 0; i < 14; i++) {
			final Vec3 v = naRoda(mundo.getRandom().nextDouble() * Math.PI * 2, de + mundo.getRandom().nextDouble() * (ate - de));
			final double perto = destes.stream().mapToDouble(v::distanceTo).min().orElse(99);
			if (perto > folga) {
				folga = perto;
				melhor = v;
			}
			if (perto >= longe)
				break;
		}
		return melhor;
	}

	// ---------------------------------------------------------------- quem está aqui

	/** Quem conta para a tarefa agora. */
	List<ServerPlayer> ali() {
		final List<ServerPlayer> l = new ArrayList<>();
		for (ServerPlayer p : mundo.players())
			if (p.isAlive() && !p.isSpectator() && p.position().closerThan(meio, EncantadosRegras.N.contaA()) && !GerenciadorRinhas.emRinha(p))
				l.add(p);
		return l;
	}

	/** Uma volta do relógio. Devolve true no tick em que é hora de ele aparecer. */
	boolean tick() {
		t++;
		boolean vem = false;
		if (fase == Fase.ESPERA || fase == Fase.TAREFA) {
			final List<ServerPlayer> ali = ali();
			if (fase == Fase.ESPERA && ali.stream().anyMatch(p -> p.position().subtract(meio).horizontalDistance() < EncantadosRegras.N.comecaA())) {
				fase = Fase.TAREFA;
				mudou = true;
				som(meio, SoundEvents.BELL_RESONATE, 1, 1.2f);
				prova.comecar();
			}
			if (fase == Fase.TAREFA) {
				prova.tick(ali);
				for (Coisa c : List.copyOf(coisas.values())) {
					if (c.ate > 0 && t >= c.ate) {
						tirar(c);
						continue;
					}
					final double r = prova.alcance(c);
					for (ServerPlayer p : r <= 0 ? List.<ServerPlayer>of() : ali)
						if (p.position().subtract(c.onde).horizontalDistance() < r && Math.abs(p.getY() - c.onde.y) < 2.6 && coisas.containsKey(c.id))
							prova.tocou(p, c);
				}
				if (feitos >= evento.passos()) {
					fase = Fase.VEM;
					desde = t;
					mudou = true;
					prova.sair();
					coisas.values().removeIf(c -> !prova.fica(c));
					som(meio, SoundEvents.BEACON_ACTIVATE, 1.4f, 1.3f);
				}
			}
		} else if (fase == Fase.VEM && t - desde >= VEM) {
			fase = Fase.VEIO;
			coisas.clear();
			mudou = vem = true;
		}
		return vem;
	}

	/** Como está agora, para quem está vendo. */
	Quadro quadro() {
		return new Quadro(evento.especie(), meio, fase, feitos, evento.passos(), coisas.values().stream().map(c -> new Quadro.Coisa(c.id, c.que, c.onde, c.estado, c.giro, c.quem)).toList());
	}

	/** Mudou desde a última vez que alguém perguntou? */
	boolean mudouAgora() {
		final boolean m = mudou;
		mudou = false;
		return m;
	}

	/** Desmonta: ninguém mais por perto, ou acabou. */
	void sair() {
		prova.sair();
	}

	/** Os galetos de mentira da tarefa (os corvos, o general): só enquanto ela dura. */
	List<GaloEntity> testeCopias() {
		return prova.copias();
	}

	List<Coisa> testeCoisas() {
		return List.copyOf(coisas.values());
	}
}
