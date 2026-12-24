package br.galetocraft.vila.passagem;

import java.util.UUID;

import br.galetocraft.casa.ColoFichas;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.galo.Individuo;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.vila.Estrada;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O mascate: vem montado num galeto grande carregado de panelas, apeia perto do jogador, abre a mala e a toalha no chão e vende
 * até o fim da tarde. Onde não há um canto plano, vende de cima da sela.
 */
final class Mascate extends Viagem {
	private enum Passo { ESTRADA, VAGA, POSTO, SELA }

	private static final int NIVEL_DO_GALETO = 25;
	/** Até onde ele vai atrás de quem mudou de lugar enquanto ele chegava. */
	private static final double MUDOU_DE_LUGAR = 18;
	private static final int MAXIMO_CHEGANDO = 2400, MAXIMO_MANOBRA = 240;
	/** De onde ele grita pela primeira vez, e de quantos em quantos ticks repete enquanto vem. */
	private static final double GRITA = 34;
	private static final int REPETE = 170;
	/** Montado, a quantos graus de alguém o galeto fica quando se vira para ele, a quantos ele começa a se virar enquanto vende, e quanto vira por tick. */
	private static final float DE_LADO = 38, DE_COSTAS = 80, VIRA = 4;
	/**
	 * Onde o galeto espera, do mais bonito ao que sobrar: blocos para trás e para o lado de quem vende, e quanto o lugar perde. As
	 * panelas saem mais de um bloco para cada lado dele: atrás e dois blocos para o lado, ninguém tapa ninguém.
	 */
	private static final double[][] VAGAS = { { 1, 2, 0 }, { 2, 2, 0 }, { 1, 3, 1 }, { 2, 3, 1 }, { 3, 2, 1 }, { 2, 1, 1.5 }, { 3, 1, 1.5 }, { 2, 0, 2 }, { 3, 0, 2 }, { 0, 3, 3 } };

	private final GaloEntity galo;
	private final double passo = DadosDaPassagem.get().mascate().passo();
	private Passo onde = Passo.ESTRADA;
	private int passoDesde, ultimaRota, gritou;
	private @Nullable UUID jogador;
	/** De onde e até onde quem o espera pode andar que ele ainda vai atrás: o lugar dele ou, se ele viaja, o pedaço de estrada até o encontro. */
	private Vec3 daqui = Vec3.ZERO, ateAli = Vec3.ZERO;
	private Vec3 destino = Vec3.ZERO, antes = Vec3.ZERO;
	private double andou;
	private boolean virando;
	private @Nullable TendaEntity tenda;

	private Mascate(ViajanteEntity eu, Parada parada, GaloEntity galo) {
		super(eu, parada);
		this.galo = galo;
	}

	// ---------------------------------------------------------------- pôr no mundo

	private static @Nullable GaloEntity galeto(ServerLevel mundo) {
		final Especie especie = DadosGaletocraft.get().especie(DadosDaPassagem.get().mascate().galeto());
		final GaloEntity g = especie == null || ColoFichas.sela(especie.id()) == null ? null
				: GaloEntity.criarCopia(mundo, especie.id(), Individuo.novo(especie, mundo.getRandom(), NIVEL_DO_GALETO), Papel.CARGUEIRO);
		if (g != null) {
			g.removeAllGoals(o -> !(o instanceof FloatGoal)); // quem manda nele é o mascate
			g.setInvulnerable(true);
			g.setPathfindingMalus(PathType.WATER, -1); // dá a volta no rio: a mercadoria não pode molhar
			g.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(1.1); // sobe um degrau sem pular: a carga é de lata
		}
		return g;
	}

	/** Põe o mascate na estrada até este jogador. Devolve false se de lugar nenhum dá para chegar. */
	static boolean chamar(Parada parada, ServerPlayer p) {
		final GaloEntity g = galeto(parada.mundo);
		final DadosDaPassagem d = DadosDaPassagem.get();
		final Estrada.Vinda vinda = g == null ? null : Estrada.achar(g, p, d.perto(), d.longe(), Passagem.VISTA);
		if (vinda == null)
			return false;
		final Mascate m = montado(parada, g);
		m.jogador = p.getUUID();
		m.daqui = p.position();
		m.ateAli = m.destino = vinda.encontro();
		g.getNavigation().moveTo(vinda.caminho(), Estrada.modificador(g, m.passo));
		return true;
	}

	/** Os dois no mundo, onde o galeto está, um em cima do outro. */
	private static Mascate montado(Parada parada, GaloEntity g) {
		final ViajanteEntity eu = Passagem.pessoa(parada, g.position(), g.getYRot());
		final Mascate m = new Mascate(eu, parada, g);
		eu.viagem = m;
		parada.pessoa = eu;
		parada.mundo.addFreshEntity(g);
		parada.mundo.addFreshEntity(eu);
		eu.startRiding(g, true, false);
		return m;
	}

	/** Volta a armar onde ele estava: não havia ninguém por perto. */
	static void devolver(Parada parada) {
		final GaloEntity g = galeto(parada.mundo);
		if (g == null)
			return;
		final Vec3 lugar = parada.vaga != null ? parada.vaga : parada.lugar;
		g.snapTo(lugar.x, lugar.y, lugar.z, parada.giro, 0);
		g.setYBodyRot(parada.giro);
		g.setYHeadRot(parada.giro);
		montado(parada, g).jaEsta();
	}

	@Override
	void jaEsta() {
		if (parada.canto != null) {
			eu.stopRiding();
			final Vec3 posto = posto();
			eu.snapTo(posto.x, posto.y, posto.z, parada.giro, 0);
			virar(parada.giro);
			eu.noPosto(true);
			tenda = TendaEntity.armar(mundo, eu, parada.canto.chao(mundo), parada.giro, true);
		}
		calar(60);
		mudar(Momento.VENDENDO);
	}

	/** Onde ele fica: encostado na toalha, um passo atrás dela. */
	private Vec3 posto() {
		return parada.canto.chao(mundo).add(Vec3.atLowerCornerOf(parada.canto.frente().getUnitVec3i()).scale(-1.25));
	}

	// ---------------------------------------------------------------- chegar

	private @Nullable ServerPlayer alvo() {
		return jogador != null && mundo.getPlayerByUUID(jogador) instanceof ServerPlayer p && p.isAlive() && !p.isSpectator() ? p : null;
	}

	private void passar(Passo novo) {
		onde = novo;
		passoDesde = eu.tickCount;
	}

	@Override
	void chegar() {
		andando();
		if (galo.isRemoved() && (onde == Passo.ESTRADA || onde == Passo.VAGA)) { // alguém tirou o galeto do mundo: ele termina a pé
			escolher();
			return;
		}
		switch (onde) {
			case ESTRADA -> estrada();
			case VAGA -> vaga();
			case POSTO -> {
				if (encostar(eu, posto(), passo) || eu.tickCount - passoDesde > MAXIMO_MANOBRA) {
					final Vec3 p = posto();
					eu.setPos(p.x, eu.getY(), p.z);
					mudar(Momento.ARMANDO);
				}
			}
			case SELA -> mudar(Momento.ARMANDO);
		}
	}

	private void estrada() {
		final ServerPlayer p = alvo();
		final ServerPlayer perto = p != null ? p : maisPerto(64);
		final double longe = perto == null ? 99 : eu.distanceTo(perto);
		if (longe < GRITA && (gritou == 0 || eu.tickCount - gritou > REPETE)) {
			if (gritou == 0) // o galeto canta na estrada: dá tempo de olhar para trás
				Vozes.cantar(mundo, galo, galo.especie(), 1.6f);
			gritou = eu.tickCount;
			apregoar();
		}
		if (perto != null && longe < GRITA)
			eu.getLookControl().setLookAt(perto, 20, 30);
		final double para = DadosDaPassagem.get().mascate().para() + (p != null && GerenciadorRinhas.emRinha(p) ? 6 : 0);
		if (longe <= para && eu.hasLineOfSight(perto) && !Estrada.pertoDePorta(mundo, galo.blockPosition()) || faz() > MAXIMO_CHEGANDO) {
			escolher();
			return;
		}
		final boolean parado = galo.getNavigation().isDone();
		final boolean mudou = p != null && p.position().distanceToSqr(destino) > 9 && foraDaEstrada(p.position()) < MUDOU_DE_LUGAR;
		if (mudou && eu.tickCount - ultimaRota > (parado ? 10 : 40)) {
			ultimaRota = eu.tickCount;
			destino = p.position();
			galo.getNavigation().moveTo(Estrada.caminhoAte(galo, destino), Estrada.modificador(galo, passo));
		} else if (parado)
			escolher();
	}

	/** A quantos blocos isto fica do pedaço de estrada em que ele conta encontrar quem o espera. */
	private double foraDaEstrada(Vec3 onde) {
		final Vec3 toda = ateAli.subtract(daqui);
		final double quanto = toda.lengthSqr() < 1 ? 0 : Math.clamp(onde.subtract(daqui).dot(toda) / toda.lengthSqr(), 0, 1);
		return onde.distanceTo(daqui.add(toda.scale(quanto)));
	}

	/** Chegou: procura onde abrir a toalha e onde deixar o galeto. Sem lugar para os dois, atende da sela. */
	private void escolher() {
		galo.getNavigation().stop();
		final ServerPlayer p = maisPerto(24);
		final boolean montado = eu.isPassenger();
		final Vec3 aqui = montado ? galo.position() : eu.position(), olha = p != null ? p.position() : aqui.add(eu.getLookAngle().scale(8));
		parada.canto = new Canto.Redondeza(mundo, BlockPos.containing(aqui), 6).achar(olha,
				c -> Vec3.atBottomCenterOf(c.posto()).distanceTo(aqui) * 0.7 + Math.abs(Vec3.atBottomCenterOf(c.balcao()).distanceTo(olha) - 3.5) * 0.6, c -> Passagem.livre(mundo, c) && !Estrada.pertoDePorta(mundo, c.balcao()) && (!montado || vagaDoGalo(c) != null));
		if (parada.canto == null) {
			if (montado)
				ficarNaSela();
			else
				mudar(Momento.PARTINDO);
			return;
		}
		parada.giro = parada.canto.frente().toYRot();
		parada.lugar = parada.canto.chao(mundo);
		if (!montado) {
			passar(Passo.POSTO);
			return;
		}
		parada.vaga = vagaDoGalo(parada.canto);
		final Path c = galo.getNavigation().createPath(BlockPos.containing(parada.vaga), 0);
		galo.getNavigation().moveTo(c, Estrada.modificador(galo, passo));
		passar(Passo.VAGA);
	}

	private void ficarNaSela() {
		parada.canto = null;
		parada.vaga = null;
		parada.lugar = galo.position();
		parada.giro = galo.getYRot();
		passar(Passo.SELA);
	}

	/** Um lugar livre atrás ou ao lado de onde ele vai ficar: nem o galeto nem as panelas tapam a toalha, quem vende ou o freguês. */
	private @Nullable Vec3 vagaDoGalo(Canto canto) {
		final Direction atras = canto.frente().getOpposite(), lado = canto.frente().getClockWise();
		Vec3 melhor = null;
		double menor = Double.POSITIVE_INFINITY;
		for (double[] v : VAGAS)
			for (int s = -1; s <= 1; s += 2) {
				final BlockPos p = canto.posto().relative(atras, (int) v[0]).relative(lado, (int) v[1] * s);
				final Vec3 pe = Vec3.atBottomCenterOf(p);
				if (!Canto.piso(mundo, p) || !mundo.noCollision(galo, galo.getDimensions(galo.getPose()).makeBoundingBox(pe).inflate(0.1, 0, 0.1)))
					continue;
				final boolean raspa = !mundo.noCollision(galo, AABB.ofSize(pe.add(0, 1.9, 0), 2.4, 1.4, 2.4));
				final double custo = pe.distanceTo(galo.position()) * 0.5 + v[2] + (raspa ? 2 : 0);
				if (custo < menor) {
					menor = custo;
					melhor = pe;
				}
			}
		return melhor;
	}

	/** Leva o galeto até o canto dele, vira-o para a freguesia e apeia. Se ele não chega lá, fica tudo na sela. */
	private void vaga() {
		final double falta = galo.position().subtract(parada.vaga).horizontalDistance();
		final boolean demorou = eu.tickCount - passoDesde > MAXIMO_MANOBRA;
		if (demorou && falta > 0.8)
			ficarNaSela();
		else if (falta < 0.2 || demorou) {
			galo.getNavigation().stop();
			final float torto = torto(parada.canto.chao(mundo).add(Vec3.atLowerCornerOf(parada.canto.frente().getUnitVec3i()).scale(3)));
			girar(torto);
			if (Math.abs(torto) <= VIRA) {
				parada.vaga = galo.position();
				apear();
				passar(Passo.POSTO);
			}
		} else if (falta < 1.6 || galo.getNavigation().isDone())
			encostar(galo, parada.vaga, passo);
	}

	/** Desce para o lado da toalha: do outro, ele teria de atravessar o galeto. */
	private void apear() {
		final Vec3 p = galo.position().add(posto().subtract(galo.position()).multiply(1, 0, 1).normalize().scale(1.05));
		final Vec3 chao = DismountHelper.findSafeDismountLocation(eu.getType(), mundo, BlockPos.containing(p), false);
		eu.stopRiding();
		if (chao != null)
			eu.setPos(chao);
		mundo.playSound(null, eu.getX(), eu.getY(), eu.getZ(), SoundEvents.SADDLE_UNEQUIP.value(), eu.getSoundSource(), 0.8f, 0.9f);
	}

	/** Quantos graus o galeto ainda tem de virar para olhar para lá. */
	private float torto(Vec3 para) {
		return Mth.wrapDegrees(Estrada.giro(galo.position(), para) - galo.getYRot());
	}

	private void girar(float graus) {
		galo.setYRot(Mth.wrapDegrees(galo.getYRot() + Math.clamp(graus, -VIRA, VIRA)));
	}

	// ---------------------------------------------------------------- armar, vender, guardar

	@Override
	void armar() {
		if (parada.canto == null) { // da sela
			if (faz() < 20)
				return;
			eu.dizer(uma("passagem.cheguei."));
			calar(260);
			mudar(Momento.VENDENDO);
			return;
		}
		final int t = faz();
		cuidarDoGalo();
		if (t < 4)
			virar(parada.giro);
		else if (tenda == null) {
			eu.noPosto(true);
			eu.setYRot(parada.giro);
			eu.trabalhar(true);
			tenda = TendaEntity.armar(mundo, eu, parada.canto.chao(mundo), parada.giro, false);
		} else if (t > TendaEntity.ARMA + 10) {
			eu.trabalhar(false);
			eu.dizer(uma("passagem.cheguei."));
			calar(260);
			mudar(Momento.VENDENDO);
		}
	}

	@Override
	void enquantoVende(@Nullable ServerPlayer perto) {
		cuidarDoGalo();
		if (!eu.isPassenger())
			voltarAoPosto();
		else if (perto != null)
			virarPara(perto, DE_COSTAS);
	}

	/** Montado, quem se vira para alguém é o galeto: fica meio de lado, e dali se vê quem fala e a carga toda. */
	private void virarPara(ServerPlayer p, float folga) {
		if (!eu.isPassenger() || galo.isRemoved())
			return;
		final float torto = torto(p.position());
		virando = Math.abs(torto) > (virando ? DE_LADO + 1 : folga);
		if (virando)
			girar(torto - Math.signum(torto) * DE_LADO);
	}

	@Override
	void despedir(ServerPlayer p) {
		virarPara(p, DE_LADO + 8);
	}

	/** Alguém o tirou do lugar: ele volta. */
	private void voltarAoPosto() {
		if (faz() % 20 == 7 && parada.canto != null && eu.position().subtract(posto()).horizontalDistance() > 0.4)
			encostar(eu, posto(), passo);
	}

	/** O galeto fica onde o mascate o deixou, de vez em quando olhando quem está por ali. */
	private void cuidarDoGalo() {
		if (galo.isRemoved() || parada.vaga == null || eu.isPassenger() || eu.tickCount % 10 != 3)
			return;
		if (galo.position().subtract(parada.vaga).horizontalDistance() > 0.8)
			encostar(galo, parada.vaga, passo);
		else if (sorte.nextInt(8) == 0) {
			final Player p = mundo.getNearestPlayer(galo, 12);
			galo.getLookControl().setLookAt(p != null && sorte.nextBoolean() ? p.getEyePosition() : galo.getEyePosition().add(sorte.nextGaussian() * 4, -0.5, sorte.nextGaussian() * 4));
		}
	}

	@Override
	void guardar() {
		final int t = faz();
		if (tenda != null) {
			if (t == 20) {
				eu.trabalhar(true);
				tenda.guardar();
			} else if (t > 20 + TendaEntity.GUARDA) {
				tenda.discard();
				tenda = null;
				eu.trabalhar(false);
				eu.noPosto(false);
			}
			return;
		}
		if (eu.isPassenger() || galo.isRemoved() || t > MAXIMO_MANOBRA) {
			if (!eu.isPassenger() && !galo.isRemoved())
				eu.startRiding(galo, true, false);
			mudar(Momento.PARTINDO);
			return;
		}
		// vai até o galeto e monta
		if (eu.position().subtract(galo.position()).horizontalDistance() < 1.5) {
			eu.getNavigation().stop();
			eu.startRiding(galo, true, false);
			mundo.playSound(null, eu.getX(), eu.getY(), eu.getZ(), SoundEvents.SADDLE_UNEQUIP.value(), eu.getSoundSource(), 0.8f, 1.1f);
			tilintar(1);
			mudar(Momento.PARTINDO);
		} else
			eu.getMoveControl().setWantedPosition(galo.getX(), galo.getY(), galo.getZ(), Estrada.modificador(eu, passo));
	}

	// ---------------------------------------------------------------- a estrada

	/** As panelas batem umas nas outras a cada passo do galeto. */
	@Override
	void andando() {
		if (galo.isRemoved() || !eu.isPassenger())
			return;
		andou += galo.position().subtract(antes).horizontalDistance();
		antes = galo.position();
		if (andou > 0.62) {
			andou = 0;
			tilintar(0.5f + 0.3f * sorte.nextFloat());
		}
	}

	private void tilintar(float volume) {
		mundo.playSound(null, galo.getX(), galo.getY() + 1.6, galo.getZ(), sorte.nextInt(3) == 0 ? SoundEvents.LANTERN_HIT : SoundEvents.CHAIN_STEP, eu.getSoundSource(),
				volume * 1.7f, 1.1f + sorte.nextFloat() * 0.6f);
	}

	@Override
	boolean seguir(Player perto, int perdida) {
		return Estrada.seguir(eu.isPassenger() ? galo : eu, perto, perdida, passo);
	}

	@Override
	void recolher() {
		if (!galo.isRemoved())
			Passagem.sobra(galo);
		if (tenda != null)
			Passagem.sobra(tenda);
	}

	GaloEntity galo() {
		return galo;
	}
}
