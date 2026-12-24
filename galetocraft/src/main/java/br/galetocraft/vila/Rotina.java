package br.galetocraft.vila;

import java.util.List;
import java.util.stream.Stream;

import br.galetocraft.entidade.GaloEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O dia de uma pessoa da vila: ir devagar de um lugar a outro, sentar, entrar em casa e cumprimentar quem passa. O que ela
 * resolve fazer é de {@link Vendedor} e {@link Morador}. Só existe no servidor.
 */
abstract class Rotina {
	private enum Passo {
		PARADO, ANDANDO,
		/** Indo sem caminho, de um ponto a outro bem perto: sentando, levantando ou passando por uma porta. */
		PUXANDO, SENTADO
	}

	/** Blocos por segundo: gente passeando. */
	private static final double DEVAGAR = 2.1;
	/** Desiste de um caminho que não acaba, e de uma casa que não se alcança. */
	private static final int CAMINHO = 900, CASA = 1200;
	private static final int ACENO = 40, OI = 70;

	final PovoEntity eu;
	final LugarMemoria casa;
	final int vaga;
	final RandomSource sorte;

	private Passo passo = Passo.PARADO;
	private long desde, ate;
	/** destino: a célula para onde anda. lugar: o que é dela agora, o ponto em que vai ficar ou o assento, e ninguém mais escolhe. */
	private @Nullable BlockPos destino, lugar;
	private @Nullable Runnable aoChegar;
	/** Caminhos seguidos que não a tiraram do lugar, e de onde saiu o último. */
	private int falhas;
	private @Nullable Vec3 saida;
	private boolean voltando;
	private long voltandoDesde;
	private List<Povo.Porta> portas = List.of();

	private Vec3 de = Vec3.ZERO, para = Vec3.ZERO;
	private int dura;
	private Povo.@Nullable Porta porta;

	private @Nullable ServerPlayer conversa;
	private long conversaAte, proximoOi, aceno;

	Rotina(PovoEntity eu, LugarMemoria casa, int vaga) {
		this.eu = eu;
		this.casa = casa;
		this.vaga = vaga;
		this.sorte = eu.getRandom();
		this.proximoOi = eu.level().getGameTime() + 60 + sorte.nextInt(200);
		eu.getNavigation().setRequiredPathLength(56);
		for (PathType t : new PathType[] { PathType.WATER, PathType.WATER_BORDER, PathType.DANGER_FIRE, PathType.DAMAGE_FIRE, PathType.LAVA, PathType.DOOR_WOOD_CLOSED,
				PathType.DOOR_OPEN, PathType.FENCE, PathType.TRAPDOOR, PathType.DANGER_TRAPDOOR })
			eu.setPathfindingMalus(t, -1);
	}

	/** A pessoa está à toa e a pausa acabou: o que ela faz agora? */
	abstract void decidir(ServerLevel mundo, int hora);

	/** Já é hora de voltar para casa? */
	abstract boolean acabouODia(ServerLevel mundo, int hora);

	/** Os cumprimentos desta hora ("dia", "tarde", "noite", "chuva", "rinha"), ou null se ela só acena. */
	abstract @Nullable String oi(ServerLevel mundo, int hora);

	/** O ponto ou o assento em que ela está, ou para onde vai. */
	@Nullable BlockPos lugar() {
		return lugar;
	}

	boolean parada() {
		return passo == Passo.PARADO || passo == Passo.SENTADO;
	}

	boolean voltando() {
		return voltando;
	}

	@Override
	public String toString() {
		return getClass().getSimpleName() + " " + passo + (voltando ? " para casa" : "") + (destino == null ? "" : " " + destino.toShortString()) + (falhas > 0 ? " falhas " + falhas : "");
	}

	// ---------------------------------------------------------------- a cada tick

	final void tick(ServerLevel mundo) {
		final long agora = mundo.getGameTime();
		if (casa.isRemoved() || casa.pessoa(vaga) != eu) { // o bloco que a chamou acabou, ou já chamou outra
			eu.discard();
			return;
		}
		if (!voltando && passo != Passo.PUXANDO && (agora + eu.getId()) % 20 == 0 && acabouODia(mundo, Povo.hora(mundo)))
			voltarParaCasa(mundo);
		switch (passo) {
			case PARADO, SENTADO -> {
				if (agora >= ate && agora >= conversaAte)
					seguir(mundo);
			}
			case ANDANDO -> andar(mundo, agora);
			case PUXANDO -> deslizar(mundo, agora);
		}
		if (!eu.isRemoved())
			olhar(mundo, agora);
	}

	private void seguir(ServerLevel mundo) {
		if (passo == Passo.SENTADO)
			levantar(() -> decidir(mundo, Povo.hora(mundo)));
		else if (voltando)
			tentarPorta(mundo);
		else
			decidir(mundo, Povo.hora(mundo));
	}

	// ---------------------------------------------------------------- andar

	/** Fica onde está por este tempo. */
	void ficar(int ticks) {
		passo = Passo.PARADO;
		ate = eu.level().getGameTime() + ticks;
	}

	/** Já está neste lugar: é dela enquanto não for para outro. */
	void parou(BlockPos onde) {
		destino = lugar = onde;
	}

	/** Acaba a pausa: ela decide de novo já. */
	void largar() {
		ate = 0;
	}

	void ir(BlockPos onde, Runnable aoChegar) {
		this.destino = this.lugar = onde;
		this.aoChegar = aoChegar;
		this.falhas = 0;
		this.saida = null;
		this.passo = Passo.ANDANDO;
		this.desde = eu.level().getGameTime();
		eu.getNavigation().stop();
	}

	private static Vec3 meio(BlockPos p) {
		return Vec3.atBottomCenterOf(p);
	}

	private void andar(ServerLevel mundo, long agora) {
		if (agora < conversaAte) {
			eu.getNavigation().stop();
			saida = null;
			return;
		}
		final Vec3 falta = meio(destino).subtract(eu.position());
		if (falta.horizontalDistance() < 0.7 && Math.abs(falta.y) < 1.2) {
			eu.getNavigation().stop();
			passo = Passo.PARADO;
			ate = agora;
			aoChegar.run();
			return;
		}
		if (eu.getNavigation().isDone() && Povo.podeProcurarCaminho(mundo)) {
			falhas = saida != null && eu.position().closerThan(saida, 1.5) ? falhas + 1 : 0;
			saida = eu.position();
			final Path caminho = falhas < 4 && agora - desde < CAMINHO ? eu.getNavigation().createPath(destino, 0) : null;
			if (caminho == null || !caminho.canReach() || !eu.getNavigation().moveTo(caminho, modificador()))
				naoDeu(mundo);
		}
	}

	/** Não há caminho: tenta outra coisa. */
	private void naoDeu(ServerLevel mundo) {
		eu.getNavigation().stop();
		if (voltando) {
			portas = portas.isEmpty() ? portas : portas.subList(1, portas.size());
			ficar(10);
		} else {
			destino = lugar = eu.blockPosition();
			ficar(60 + sorte.nextInt(60));
		}
	}

	private double modificador() {
		return Math.sqrt(DEVAGAR / GaloEntity.K_VELOCIDADE) / eu.getAttributeValue(Attributes.MOVEMENT_SPEED);
	}

	// ---------------------------------------------------------------- onde não há caminho: assento e porta

	private void puxar(Vec3 ate, float giro, int ticks, Runnable depois) {
		passo = Passo.PUXANDO;
		de = eu.position();
		para = ate;
		dura = ticks;
		desde = eu.level().getGameTime();
		aoChegar = depois;
		eu.getNavigation().stop();
		eu.setNoGravity(true);
		eu.setDeltaMovement(Vec3.ZERO);
		virar(giro);
	}

	private void deslizar(ServerLevel mundo, long agora) {
		final double t = Math.min(1, (agora - desde) / (double) dura);
		final Vec3 p = de.lerp(para, t);
		eu.setPos(p.x, p.y, p.z);
		eu.setDeltaMovement(Vec3.ZERO);
		if (t < 1)
			return;
		eu.setNoGravity(false);
		passo = Passo.PARADO;
		ate = agora;
		aoChegar.run();
	}

	void virar(float giro) {
		eu.setYRot(giro);
		eu.setYBodyRot(giro);
		eu.setYHeadRot(giro);
	}

	static float giro(Vec3 de, Vec3 ate) {
		return (float) Math.toDegrees(Math.atan2(ate.z - de.z, ate.x - de.x)) - 90;
	}

	/** Encosta neste ponto, já perto dele, e fica virada para o lado dito. */
	void encostar(BlockPos onde, float giro, Runnable depois) {
		final Vec3 p = meio(onde);
		puxar(p, giro, (int) Math.max(2, p.distanceTo(eu.position()) * 9), depois);
	}

	/** Vai até um assento e senta por este tempo, olhando para onde o banco olha. */
	void sentarEm(ServerLevel mundo, Marca.Lugar banco, int ticks) {
		final BlockPos pe = aoLado(mundo, banco);
		if (pe == null) {
			ficar(40);
			return;
		}
		ir(pe, () -> puxar(assento(banco), banco.lado().toYRot(), 8, () -> sentar(banco, ticks)));
		lugar = banco.onde();
	}

	/** Já está no assento. */
	void sentar(Marca.Lugar banco, int ticks) {
		destino = lugar = banco.onde();
		eu.setNoGravity(true);
		virar(banco.lado().toYRot());
		eu.sentar(true);
		passo = Passo.SENTADO;
		ate = eu.level().getGameTime() + ticks;
	}

	/** O corpo fica um pouco à frente do meio do bloco: atrás é o encosto. */
	static Vec3 assento(Marca.Lugar banco) {
		return meio(banco.onde()).relative(banco.lado(), 0.16);
	}

	/** De onde se senta num banco: da frente, se dá; senão, de um dos lados. */
	private @Nullable BlockPos aoLado(ServerLevel mundo, Marca.Lugar banco) {
		for (Direction d : new Direction[] { banco.lado(), banco.lado().getClockWise(), banco.lado().getCounterClockWise(), banco.lado().getOpposite() })
			for (int dy = 0; dy >= -1; dy--) {
				final BlockPos p = banco.onde().relative(d).above(dy);
				if (livre(mundo, p))
					return p;
			}
		return null;
	}

	/** Cabe uma pessoa de pé aqui, com chão embaixo? */
	static boolean livre(ServerLevel mundo, BlockPos p) {
		return mundo.isLoaded(p) && mundo.getBlockState(p).getCollisionShape(mundo, p).max(Direction.Axis.Y) < 0.2 && mundo.getFluidState(p).isEmpty()
				&& mundo.getBlockState(p.above()).getCollisionShape(mundo, p.above()).isEmpty() && mundo.getBlockState(p.below()).getCollisionShape(mundo, p.below()).max(Direction.Axis.Y) >= 0.5;
	}

	private void levantar(Runnable depois) {
		BlockPos p = null;
		if (eu.level() instanceof ServerLevel mundo)
			for (Marca.Lugar l : bancos(mundo))
				if (l.onde().equals(destino))
					p = aoLado(mundo, l);
		eu.sentar(false);
		if (p == null) {
			eu.setNoGravity(false);
			ficar(1);
			depois.run();
		} else
			puxar(meio(p), giro(eu.position(), meio(p)), 8, depois);
	}

	/** Os bancos que ela conhece: os de casa e os da praça. */
	List<Marca.Lugar> bancos(ServerLevel mundo) {
		final LugarMemoria praca = casa.praca();
		return praca == null || praca == casa ? casa.lugares("banco").toList()
				: Stream.concat(casa.lugares("banco"), praca.lugares("banco")).toList();
	}

	// ---------------------------------------------------------------- entrar e sair de casa

	private void voltarParaCasa(ServerLevel mundo) {
		voltando = true;
		voltandoDesde = mundo.getGameTime();
		portas = Povo.portas(mundo, casa, vaga);
		if (passo == Passo.SENTADO)
			levantar(() -> tentarPorta(mundo));
		else
			tentarPorta(mundo);
	}

	private void tentarPorta(ServerLevel mundo) {
		if (portas.isEmpty() || mundo.getGameTime() - voltandoDesde > CASA) {
			sumirSemPorta(mundo);
			return;
		}
		final Povo.Porta p = portas.getFirst();
		ir(p.fora(), () -> entrar(mundo, p));
	}

	/** Sem porta que sirva, ela espera ninguém estar olhando. */
	private void sumirSemPorta(ServerLevel mundo) {
		if (!alguemVe(mundo) || mundo.getGameTime() - voltandoDesde > 3 * CASA)
			eu.discard();
		else {
			portas = Povo.portas(mundo, casa, vaga);
			ficar(200);
		}
	}

	boolean alguemVe(ServerLevel mundo) {
		return mundo.players().stream().anyMatch(p -> !p.isSpectator() && p.distanceToSqr(eu) < 48 * 48 && p.hasLineOfSight(eu));
	}

	private void entrar(ServerLevel mundo, Povo.Porta p) {
		porta = p;
		destino = lugar = p.batente();
		folha(mundo, p, true);
		puxar(dentro(p), p.dentro().toYRot(), 16, () -> {
			folha(mundo, p, false);
			eu.discard();
		});
	}

	/** Começa o dia do lado de dentro da porta e sai por ela. */
	void sair(ServerLevel mundo, Povo.Porta p, Runnable depois) {
		porta = p;
		destino = lugar = p.fora();
		folha(mundo, p, true);
		puxar(meio(p.fora()), p.dentro().getOpposite().toYRot(), 16, () -> {
			folha(mundo, p, false);
			depois.run();
		});
	}

	/** O ponto do lado de dentro de uma porta de onde alguém sai. */
	static Vec3 dentro(Povo.Porta p) {
		return meio(p.batente()).lerp(meio(p.batente().relative(p.dentro())), 0.6);
	}

	private static void folha(ServerLevel mundo, Povo.Porta p, boolean aberta) {
		final BlockState b = mundo.getBlockState(p.batente());
		if (b.getBlock() instanceof DoorBlock d)
			d.setOpen(null, mundo, b, p.batente(), aberta);
	}

	/** Ela some no meio de uma porta (todos foram embora): a porta não fica aberta. */
	void fechar() {
		if (porta != null && passo == Passo.PUXANDO && eu.level() instanceof ServerLevel mundo && mundo.isLoaded(porta.batente()))
			folha(mundo, porta, false);
	}

	// ---------------------------------------------------------------- olhar, acenar e falar

	/** Clicaram nela: para, olha e escuta. */
	void conversar(ServerPlayer p) {
		conversa = p;
		conversaAte = eu.level().getGameTime() + 100;
	}

	void acenar(int ticks) {
		aceno = eu.level().getGameTime() + ticks;
		eu.acenar(true);
	}

	private void olhar(ServerLevel mundo, long agora) {
		if (aceno > 0 && agora >= aceno) {
			aceno = 0;
			eu.acenar(false);
		}
		if (passo == Passo.PUXANDO)
			return;
		if (conversa != null && (agora >= conversaAte || conversa.isRemoved() || conversa.level() != mundo || conversa.distanceToSqr(eu) > 144))
			conversa = null;
		if (conversa != null) {
			eu.getLookControl().setLookAt(conversa, 30, 30);
			return;
		}
		if ((agora + eu.getId()) % 5 != 0)
			return;
		final ServerPlayer p = perto(mundo);
		if (p == null)
			return;
		if (passo != Passo.ANDANDO)
			eu.getLookControl().setLookAt(p, 30, 30);
		if (agora >= proximoOi && !voltando && Povo.cumprimentar(p)) {
			proximoOi = agora + DadosDaVila.OI_DE_NOVO + sorte.nextInt(DadosDaVila.OI_DE_NOVO / 2);
			conversa = p;
			conversaAte = agora + OI;
			acenar(ACENO);
			final String quando = oi(mundo, Povo.hora(mundo));
			if (quando != null)
				eu.dizer(DadosDaVila.oi(quando, sorte));
		}
	}

	private @Nullable ServerPlayer perto(ServerLevel mundo) {
		ServerPlayer melhor = null;
		for (ServerPlayer p : mundo.players())
			if (!p.isSpectator() && p.isAlive() && !p.isInvisible() && p.distanceToSqr(eu) < Mth.square(DadosDaVila.OI) && (melhor == null || p.distanceToSqr(eu) < melhor.distanceToSqr(eu))
					&& eu.hasLineOfSight(p))
				melhor = p;
		return melhor;
	}
}
