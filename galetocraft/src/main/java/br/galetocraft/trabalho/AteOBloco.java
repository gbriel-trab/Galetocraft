package br.galetocraft.trabalho;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import br.galetocraft.casa.PoleiroVida;
import br.galetocraft.chefe.VooCurto;
import br.galetocraft.entidade.GaloEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

/**
 * Leva um galeto até o bloco em que ele vai mexer e o põe de frente: ninguém trabalha de longe. Vai a pé; sem caminho, voa; e onde não há
 * chão perto do bloco, fica no ar ao lado dele, batendo asa. É um por corpo, e serve para quem anda com a pessoa e para quem mora na base.
 */
public final class AteOBloco {
	/** Ele ainda vai; está ao lado e de frente; ou não há lugar de onde alcance. */
	public enum Vez { VAI, ESTA, NAO_ALCANCA }

	/** Do lado do corpo até o meio do bloco: mais longe que isto, ele não encosta o bico. */
	public static final double BRACO = 1.6;
	/** O pulinho que ele dá para bicar em cima, e quanto se abaixa. */
	private static final double PULINHO = 1.3, ABAIXA = 1.3;
	private static final double BOA = 0.95;
	/** Quem alcança mais longe que isto não precisa procurar lugar de meio em meio bloco. */
	private static final double PERTINHO = 2.3;
	/** Cabe em qualquer passagem de 1 por 2: quem é maior se encolhe até isto quando não há outro jeito. */
	private static final float LARGO = 0.85f, ALTO = 1.85f;
	/** De quanto em quanto confere se já alcança, quanto parado no caminho antes de voar, quantos lugares tenta, e a quantos graus já está de frente. */
	private static final int CONFERE = 3, PRESO = 30, TENTA = 12, DE_FRENTE = 25;
	private static final int LONGE = 48;

	/** Onde ele fica: os pés, o tamanho (1 = o dele) e se é no ar. */
	private record Lugar(Vec3 pes, float escala, boolean noAr) {}

	private @Nullable BlockPos alvo;
	private @Nullable Lugar lugar;
	private @Nullable VooCurto voo;
	private boolean chegou, paira, deLado;
	private int tick, parado;
	private Vec3 antes = Vec3.ZERO;

	/**
	 * Mais um tick a caminho deste bloco, ou ao lado dele.
	 *
	 * @param braco até onde ele alcança daqui ({@link #BRACO}; quem joga o bloco ou a linha alcança mais longe)
	 * @param passo quanto multiplica a velocidade dele ao andar
	 * @param livre um corpo pode ficar aqui? (não é o lugar de alguém)
	 * @param bom   e é bom ficar aqui? (não tapa a vista de ninguém): os outros, só se não há destes
	 */
	public Vez ir(ServerLevel mundo, GaloEntity c, BlockPos para, double braco, double passo, Predicate<AABB> livre, Predicate<AABB> bom) {
		tick++;
		if (voo != null) {
			if (voo.voar(mundo))
				return Vez.VAI;
			voo = null;
			pairar(c, lugar != null && lugar.noAr);
			chegou = lugar != null;
			return Vez.VAI;
		}
		if (!para.equals(alvo)) {
			final boolean daqui = !deLado && alcanca(mundo, c, c.position(), para, braco) && livre.test(c.getBoundingBox()) && bom.test(c.getBoundingBox());
			deLado = false;
			alvo = para.immutable();
			chegou = daqui;
			if (daqui)
				lugar = new Lugar(paira ? lugar.pes : c.position(), c.getScale(), paira);
			else if (!partir(mundo, c, braco, passo, livre, bom)) {
				alvo = null;
				return Vez.NAO_ALCANCA;
			}
		}
		if (chegou) {
			if (paira)
				flutuar(c);
			else
				c.getNavigation().stop();
			if (tick % 10 == 0 && !alcanca(mundo, c, c.position(), alvo, braco + 0.3)) { // empurraram, ou puseram um bloco na frente
				alvo = null;
				return Vez.VAI;
			}
			return virar(c, Vec3.atCenterOf(alvo)) ? Vez.ESTA : Vez.VAI;
		}
		if (tick % CONFERE == 0 && c.onGround() && alcanca(mundo, c, c.position(), alvo, Math.min(braco, boa(braco) + 0.35)) && livre.test(c.getBoundingBox()) && bom.test(c.getBoundingBox())) {
			c.getNavigation().stop();
			chegou = true;
			return Vez.VAI;
		}
		if (c.getNavigation().isDone()) {
			final double falta = lugar.pes.subtract(c.position()).horizontalDistance();
			if (falta < 0.35 || falta < 1 && alcanca(mundo, c, c.position(), alvo, braco)) {
				chegou = alcanca(mundo, c, c.position(), alvo, braco);
				if (!chegou)
					voar(mundo, c, List.of(lugar));
				return Vez.VAI;
			}
			if (falta < 1.5)
				c.getMoveControl().setWantedPosition(lugar.pes.x, lugar.pes.y, lugar.pes.z, passo);
		}
		if (tick % 10 == 0) {
			parado = c.position().closerThan(antes, 0.2) ? parado + 10 : 0;
			antes = c.position();
			if (parado >= PRESO)
				voar(mundo, c, List.of(lugar));
		}
		return Vez.VAI;
	}

	/** Onde está agora não serve: que procure outro lado do mesmo bloco. */
	public void outroLado() {
		alvo = null;
		deLado = true;
	}

	/** Está no ar: voando ou parado batendo asa. */
	public boolean noAr() {
		return voo != null || paira;
	}

	/** Mais um tick a caminho do chão. False = já está nele. */
	public boolean pousar(ServerLevel mundo, GaloEntity c) {
		if (voo != null) {
			if (voo.voar(mundo))
				return true;
			voo = null;
			pairar(c, lugar != null && lugar.noAr);
		}
		alvo = null;
		if (!paira)
			return false;
		pairar(c, false);
		for (int d = 0; d < 24; d++) {
			final Vec3 chao = chao(mundo, c.getX(), c.getY() - d, c.getZ());
			if (chao == null || !cabe(mundo, c, c.getDimensions(c.getPose()).makeBoundingBox(chao)))
				continue;
			lugar = new Lugar(chao, c.getScale(), false);
			voo = VooCurto.levantar(mundo, c, chao, 0.1);
			break;
		}
		return voo != null;
	}

	/** Chamaram-no para outra coisa: para de voar onde está, e desce sozinho. */
	public void soltar(ServerLevel mundo, GaloEntity c) {
		voo = null;
		alvo = null;
		chegou = false;
		c.getNavigation().stop();
		if (paira || c.isVoando())
			pairar(c, false);
		c.resetFallDistance();
		crescer(mundo, c);
	}

	// ---------------------------------------------------------------- escolher o lugar

	/** Escolhe de onde trabalhar e sai para lá. False = não há de onde. */
	private boolean partir(ServerLevel mundo, GaloEntity c, double braco, double passo, Predicate<AABB> livre, Predicate<AABB> bom) {
		parado = 0;
		antes = c.position();
		final List<Lugar> chao = lugares(mundo, c, alvo, braco, livre, bom, false);
		if (!chao.isEmpty()) {
			if (chao.getFirst().escala < c.getScale())
				encolher(c, chao.getFirst().escala); // o caminho até lá também pode ser apertado
			if (!paira && c.onGround()) {
				final Map<BlockPos, Lugar> pes = new LinkedHashMap<>();
				chao.forEach(l -> pes.putIfAbsent(BlockPos.containing(l.pes.x, l.pes.y + 0.1, l.pes.z), l));
				c.getNavigation().setRequiredPathLength(LONGE);
				final Path caminho = c.getNavigation().createPath(pes.keySet(), 0);
				if (caminho != null && caminho.canReach() && pes.containsKey(caminho.getTarget())) {
					lugar = pes.get(caminho.getTarget());
					if (lugar.escala > c.getScale())
						crescer(mundo, c);
					c.getNavigation().moveTo(caminho, passo);
					return true;
				}
			}
			voar(mundo, c, chao);
			return true;
		}
		final List<Lugar> ar = lugares(mundo, c, alvo, braco, livre, bom, true);
		if (ar.isEmpty())
			return false;
		voar(mundo, c, ar);
		return true;
	}

	/** Bate asa até o primeiro destes a que se chega pelo ar; se não há por onde passar, vai num sopro de penas. */
	private void voar(ServerLevel mundo, GaloEntity c, List<Lugar> quais) {
		c.getNavigation().stop();
		pairar(c, false);
		parado = 0;
		for (Lugar l : quais) {
			if (l.escala != c.getScale())
				continue;
			voo = VooCurto.levantar(mundo, c, l.pes, 0.3, 0.8, 1.4, 2.5, 4, 6);
			if (voo != null) {
				lugar = l;
				return;
			}
		}
		lugar = quais.getFirst();
		encolher(c, lugar.escala);
		PoleiroVida.comPenas(mundo, c, lugar.pes);
		pairar(c, lugar.noAr);
		chegou = true;
	}

	/** Os lugares de onde este corpo alcança o bloco, do melhor para o pior: do tamanho dele, se dá; encolhido, se não há outro jeito. */
	private static List<Lugar> lugares(ServerLevel mundo, GaloEntity c, BlockPos alvo, double braco, Predicate<AABB> livre, Predicate<AABB> bom, boolean noAr) {
		final EntityDimensions inteiro = c.getType().getDimensions();
		final float aperto = Math.min(1, Math.min(LARGO / inteiro.width(), ALTO / inteiro.height()));
		for (float escala : aperto < 1 ? new float[] { 1, aperto } : new float[] { 1 }) {
			final EntityDimensions d = inteiro.scale(escala);
			final double meia = d.width() / 2, passo = d.width() > 1 && braco <= PERTINHO ? 0.5 : 1, raio = braco + meia;
			final int n = (int) Math.floor(raio / passo);
			final Map<Lugar, Double> notas = new LinkedHashMap<>();
			for (int i = -n; i <= n; i++)
				for (int k = -n; k <= n; k++) {
					final double x = alvo.getX() + 0.5 + i * passo, z = alvo.getZ() + 0.5 + k * passo, longe = Math.hypot(i * passo, k * passo) - meia;
					if (longe > braco || longe < -meia + 0.4)
						continue;
					for (int dy = noAr ? -1 : -(int) Math.floor(d.height() + PULINHO); dy <= 1; dy++) {
						final Vec3 pes = noAr ? new Vec3(x, alvo.getY() + dy + 0.2, z) : chao(mundo, x, alvo.getY() + dy, z);
						if (pes == null)
							continue;
						final AABB corpo = d.makeBoundingBox(pes);
						if (!cabe(mundo, c, corpo) || !livre.test(corpo) || !alcanca(mundo, pes, d.width(), d.height(), alvo, braco))
							continue;
						final double sobe = alvo.getY() - pes.y;
						notas.put(new Lugar(pes, escala, noAr), Math.abs(longe - boa(braco)) + (bom.test(corpo) ? 0 : 6) + (sobe > d.height() ? 1.5 * (sobe - d.height()) : sobe < 0 ? 0.3 : 0) + pes.distanceTo(c.position()) * 0.35);
					}
				}
			if (!notas.isEmpty())
				return notas.entrySet().stream().sorted(Comparator.comparingDouble(Map.Entry::getValue)).limit(TENTA).map(Map.Entry::getKey).toList();
		}
		return List.of();
	}

	/** A melhor distância: perto, sem esconder o bloco atrás do corpo; quem alcança mais longe fica mais longe. */
	private static double boa(double braco) {
		return Math.max(BOA, braco * 0.6);
	}

	/** O melhor lugar para um corpo aparecer já ao lado deste bloco (null = não há chão perto dele). */
	public static @Nullable Vec3 perto(ServerLevel mundo, GaloEntity c, BlockPos alvo, double braco, Predicate<AABB> livre) {
		final List<Lugar> l = lugares(mundo, c, alvo, braco, livre, b -> true, false);
		return l.isEmpty() || l.getFirst().escala < 1 ? null : l.getFirst().pes;
	}

	/** O chão desta coluna, a esta altura, se dá para pisar nele: seco e sem queimar. A roça serve: quem trabalha não a pisoteia. */
	private static @Nullable Vec3 chao(ServerLevel mundo, double x, double y, double z) {
		final BlockPos b = BlockPos.containing(x, y + 0.01, z);
		if (!mundo.isLoaded(b) || !mundo.getFluidState(b).isEmpty())
			return null;
		final double alto = mundo.getBlockFloorHeight(b);
		return alto < -0.51 || alto > 0.99 ? null : new Vec3(x, b.getY() + alto, z);
	}

	private static boolean cabe(ServerLevel mundo, GaloEntity c, AABB corpo) {
		final AABB caixa = corpo.deflate(0.02);
		if (!mundo.noBlockCollision(null, caixa) || mundo.containsAnyLiquid(caixa))
			return false;
		final PathType tipo = WalkNodeEvaluator.getPathTypeStatic(c, BlockPos.containing(corpo.getCenter().x, corpo.minY + 0.05, corpo.getCenter().z));
		return tipo.getMalus() >= 0 || tipo == PathType.OPEN;
	}

	private static boolean alcanca(ServerLevel mundo, GaloEntity c, Vec3 pes, BlockPos alvo, double braco) {
		return alcanca(mundo, pes, c.getBbWidth(), c.getBbHeight(), alvo, braco);
	}

	/** Deste lugar, o bico chega a este bloco? Tem de estar perto, a uma altura boa, fora do corpo dele e sem parede no meio. */
	static boolean alcanca(ServerLevel mundo, Vec3 pes, double largura, double altura, BlockPos alvo, double braco) {
		final double longe = Math.hypot(alvo.getX() + 0.5 - pes.x, alvo.getZ() + 0.5 - pes.z) - largura / 2, sobe = alvo.getY() - pes.y;
		if (longe > braco || sobe < -ABAIXA - (braco - BRACO) || sobe > altura + PULINHO + 2 * (braco - BRACO) || longe < 0.1 && sobe < 0)
			return false;
		if (AABB.ofSize(pes.add(0, altura / 2, 0), largura, altura, largura).deflate(0.05).intersects(new AABB(alvo)))
			return false;
		final Vec3 bico = pes.add(0, Math.max(0.5, altura * 0.8), 0), meio = Vec3.atCenterOf(alvo);
		if (ve(mundo, bico, meio, alvo))
			return true;
		for (Direction d : Direction.values())
			if (ve(mundo, bico, meio.relative(d, 0.49), alvo))
				return true;
		return false;
	}

	private static boolean ve(ServerLevel mundo, Vec3 bico, Vec3 ponto, BlockPos alvo) {
		final BlockHitResult h = mundo.clip(new ClipContext(bico, ponto, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
		return h.getType() == HitResult.Type.MISS || h.getBlockPos().equals(alvo);
	}

	// ---------------------------------------------------------------- o corpo

	/** Vira de frente para isto, sem dar um tranco. True = já está de frente. */
	public static boolean virar(GaloEntity c, Vec3 onde) {
		c.getLookControl().setLookAt(onde.x, onde.y, onde.z, 40, 60);
		final double dx = onde.x - c.getX(), dz = onde.z - c.getZ();
		if (dx * dx + dz * dz < 0.04)
			return true;
		final float quer = (float) Math.toDegrees(Math.atan2(-dx, dz)), giro = Mth.approachDegrees(c.getYRot(), quer, 18);
		c.setYRot(giro);
		c.setYBodyRot(giro);
		return Math.abs(Mth.degreesDifference(giro, quer)) < DE_FRENTE;
	}

	private void pairar(GaloEntity c, boolean sim) {
		paira = sim;
		if (sim || c.isVoando())
			c.voar(sim);
	}

	/** No ar, sobe e desce um pouquinho a cada batida de asa. */
	private void flutuar(GaloEntity c) {
		c.setPos(lugar.pes.x, lugar.pes.y + Math.sin(tick * 0.25) * 0.07, lugar.pes.z);
		c.setDeltaMovement(Vec3.ZERO);
		c.resetFallDistance();
		if (!c.isVoando())
			c.voar(true);
	}

	/** Muda o tamanho dele, para caber onde o corpo inteiro não cabe. */
	public static void encolher(GaloEntity c, float escala) {
		if (c.getScale() == escala)
			return;
		c.getAttribute(Attributes.SCALE).setBaseValue(escala);
		c.refreshDimensions();
	}

	/** Saiu do aperto? Volta ao tamanho dele. */
	public static boolean crescer(ServerLevel mundo, GaloEntity c) {
		if (c.getScale() >= 1 || !mundo.noBlockCollision(null, c.getType().getDimensions().makeBoundingBox(c.position()).deflate(0.01)))
			return false;
		encolher(c, 1);
		return true;
	}
}
