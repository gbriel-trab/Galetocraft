package br.galetocraft.trabalho.companheiro;

import br.galetocraft.efeito.Miudos;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.dados.Animacoes;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.rinha.ParticulasRinha;
import br.galetocraft.trabalho.AteOBloco;
import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Os passos de quem anda ao lado de uma pessoa: segue atrás dela, para quando ela para, sai da frente da mira e vai até o bloco do
 * serviço ({@link AteOBloco}). Se o caminho até ela não deixa, chega num pulo com penas. Onde não há chão para ele (no ar, na água),
 * some e espera.
 */
public final class AoLado {
	private static final double PERTO = Medidas.um("andar.perto"), LONGE = Medidas.um("andar.longe"), PULA = Medidas.um("andar.pula");
	private static final int SEM_CAMINHO = Medidas.um("andar.sem_caminho"), DEITA = Medidas.um("andar.deita");
	/** Blocos por segundo: com a pessoa andando, correndo e quando ele ficou muito para trás. */
	private static final double ANDANDO = 4.9, CORRENDO = 6.4, ATRASADO = 8;
	/** De quanto em quanto tempo o escondido procura chão para voltar, e o que se encolheu, espaço para crescer. */
	private static final int PROCURA = 10, CRESCE = 40;
	/** A pessoa parou há este tanto de ticks: ele chega mais perto do que faria com ela andando. */
	private static final int PARADA = 15;
	private static final double FOLGA = 1.5;
	/** Cabe em qualquer corredor de 1 por 2: quem é maior se encolhe até isto quando não há outro jeito. */
	private static final float LARGO = 0.85f, ALTO = 1.85f;
	/** Em volta da pessoa, em graus a partir das costas dela: atrás e dos lados. */
	private static final int[] COM_ELA = { 0, 35, -35, 70, -70, 105, -105 };
	/** Mais perto dos olhos dela que isto, ele tapa o que ela olha. */
	private static final double NA_CARA = 2.5;
	/** E, para trabalhar, não escolhe um lugar mais grudado nela que isto. */
	private static final double COLADO = 1.6;
	/** Quanto tempo aponta para um minério escondido, e de quanto em quanto bate o pé. */
	private static final int APONTA = 40, BATE = 12;

	/** Um lugar para ele, e do tamanho de que cabe nele (1 = o seu). */
	private record Lugar(Vec3 onde, float escala) {}

	private boolean andando;
	private int procuraEm, paradoDesde, daLugarAte, apontaAte, semCaminho;
	/** Quem o leva até o bloco do serviço, em que pé está, e de que bloco se trata. */
	private AteOBloco pes = new AteOBloco();
	private AteOBloco.@Nullable Vez vez;
	private @Nullable BlockPos bloco;
	private Vec3 antes = Vec3.ZERO, pessoaAntes = Vec3.ZERO, aponta = Vec3.ZERO;

	/** Mais um tick. Devolve o corpo dele no mundo agora: pode ser outro (o pulo é uma cópia nova no lugar novo) ou nenhum (escondido). */
	public @Nullable GaloEntity viver(ServerPlayer quem, @Nullable GaloEntity corpo, @Nullable Guardado g, int agora) {
		if (g == null)
			return corpo;
		if (quem.position().distanceToSqr(pessoaAntes) > 0.01) {
			pessoaAntes = quem.position();
			paradoDesde = agora;
		}
		final Tarefa t = Companheiro.vaiA(quem);
		if (corpo != null && !corpo.isRemoved() && corpo.level() == quem.level()) {
			if (agora % CRESCE == 0 && t == null)
				crescer(corpo);
			if (agora < apontaAte)
				return apontando(corpo, agora);
			final GaloEntity c = t != null ? irAoServico(quem, corpo, t, agora) : seguir(quem, corpo, g, agora);
			if (c == null) {
				penas(corpo);
				corpo.discard();
				procuraEm = agora + PROCURA;
			}
			return c;
		}
		if (corpo != null)
			corpo.discard();
		vez = null;
		if (agora < procuraEm || t == null && voando(quem))
			return null;
		procuraEm = agora + PROCURA;
		return aparecer(quem, g);
	}

	private static boolean voando(ServerPlayer quem) {
		return quem.isFallFlying() || quem.getAbilities().flying && quem.getKnownMovement().horizontalDistanceSqr() > 0.09;
	}

	/** Está à toa, parado ao lado dela? */
	boolean parado(int agora) {
		return !andando && agora >= apontaAte && agora - paradoDesde > 20;
	}

	// ---------------------------------------------------------------- andar

	/** Null = não há lugar para ele perto dela agora. */
	private @Nullable GaloEntity seguir(ServerPlayer quem, GaloEntity c, Guardado g, int agora) {
		vez = null;
		if (pes.noAr()) {
			pes.pousar(quem.level(), c);
			return c;
		}
		final double meia = c.getBbWidth() / 2, longe = plano(c.position(), quem.position()), altura = Math.abs(c.getY() - quem.getY());
		if (longe > PULA || altura > PULA || c.isInWall())
			return pular(quem, c, g, comEla(quem, c));
		if (!andando && (longe > (agora - paradoDesde > PARADA ? PERTO + FOLGA : LONGE) + meia || altura > 3 && longe > PERTO + meia))
			andar(c);
		else if (andando && longe < PERTO + meia + 0.4 && altura <= 3)
			parar(c);
		if (andando) {
			final double v = longe > 2 * LONGE ? ATRASADO : quem.isSprinting() || longe > 1.5 * LONGE ? CORRENDO : ANDANDO;
			c.ajudar(v > ANDANDO);
			if (agora % 5 == 0 || c.getNavigation().isDone())
				ir(c, quem.position(), v);
			return emperrado(c, agora, SEM_CAMINHO) ? pular(quem, c, g, comEla(quem, c)) : c;
		}
		if (agora < daLugarAte)
			return c;
		if (agora % 4 == 0 && (longe < meia + 0.5 || !quem.getMainHandItem().isEmpty() && naMira(quem, c))) {
			darLugar(quem, c);
			daLugarAte = agora + 20;
		} else if (quem.isSleeping() || agora - paradoDesde > DEITA)
			c.setDormindo(true);
		else if (!c.isDormindo() && agora / 50 % 3 != 0)
			c.getLookControl().setLookAt(quem, 20, 30);
		return c;
	}

	/** Vai até o bloco do serviço e fica de frente para ele. Virou para cá e deu com ele tapando a vista? Ele procura outro lado. */
	private GaloEntity irAoServico(ServerPlayer quem, GaloEntity c, Tarefa t, int agora) {
		if (!andando)
			andar(c);
		c.ajudar(true);
		final Vec3 foco = t.foco();
		bloco = t.onde();
		if (vez == AteOBloco.Vez.ESTA && agora % 10 == 0 && agora >= daLugarAte && !pes.noAr() && naFrente(quem, c.getBoundingBox(), foco)) {
			pes.outroLado();
			daLugarAte = agora + CRESCE;
		}
		vez = pes.ir(quem.level(), c, bloco, t.braco(), Math.sqrt(CORRENDO / GaloEntity.K_VELOCIDADE) / c.getAttributeValue(Attributes.MOVEMENT_SPEED), b -> !b.intersects(quem.getBoundingBox()),
				b -> !naFrente(quem, b, foco) && !colado(quem, b));
		return c;
	}

	/** Está ao lado deste bloco, de frente? */
	boolean chegou(BlockPos qual) {
		return vez == AteOBloco.Vez.ESTA && qual.equals(bloco);
	}

	/** Procurou, e não há de onde alcançar este bloco? */
	boolean naoAlcanca(BlockPos qual) {
		return vez == AteOBloco.Vez.NAO_ALCANCA && qual.equals(bloco);
	}

	private static @Nullable Lugar comEla(ServerPlayer quem, GaloEntity c) {
		return lugar(quem, c, quem.position(), PERTO, quem.getLookAngle().scale(-1), COM_ELA, null);
	}

	/** Um corpo aqui taparia o que a pessoa olha, ou o serviço que ela pediu? De longe, tudo bem. */
	private static boolean naFrente(ServerPlayer quem, AABB corpo, @Nullable Vec3 foco) {
		final Vec3 olhos = quem.getEyePosition();
		final AABB folga = corpo.inflate(0.3);
		return corpo.getCenter().closerThan(olhos, NA_CARA + corpo.getXsize() / 2)
				&& (folga.contains(olhos) || folga.clip(olhos, olhos.add(quem.getLookAngle().scale(5))).isPresent() || foco != null && folga.clip(olhos, foco).isPresent());
	}

	/** Um corpo aqui ficaria grudado na pessoa, do lado para que ela olha, enchendo a tela? */
	private static boolean colado(ServerPlayer quem, AABB corpo) {
		final Vec3 olhos = quem.getEyePosition(), olha = quem.getLookAngle();
		final double x = Mth.clamp(olhos.x, corpo.minX, corpo.maxX) - olhos.x, z = Mth.clamp(olhos.z, corpo.minZ, corpo.maxZ) - olhos.z;
		final Vec3 meio = corpo.getCenter().subtract(olhos);
		return x * x + z * z < COLADO * COLADO && meio.x * olha.x + meio.z * olha.z > 0;
	}

	private void andar(GaloEntity c) {
		c.setDormindo(false);
		andando = true;
		semCaminho = 0;
		antes = c.position();
	}

	private void parar(GaloEntity c) {
		if (!andando)
			return;
		andando = false;
		c.ajudar(false);
		c.getNavigation().stop();
	}

	/** Blocos por segundo no chão, os mesmos para a espécie lerda e para a veloz ({@link GaloEntity#K_VELOCIDADE}). */
	private static void ir(GaloEntity c, Vec3 onde, double blocosPorSegundo) {
		c.getNavigation().moveTo(onde.x, onde.y, onde.z, Math.sqrt(blocosPorSegundo / GaloEntity.K_VELOCIDADE) / c.getAttributeValue(Attributes.MOVEMENT_SPEED));
	}

	/** Quer andar e não sai do lugar há tempo demais? */
	private boolean emperrado(GaloEntity c, int agora, int limite) {
		if (agora % 10 != 0)
			return false;
		semCaminho = c.position().distanceToSqr(antes) < 0.25 ? semCaminho + 10 : 0;
		antes = c.position();
		return semCaminho >= limite;
	}

	/** Está entre os olhos da pessoa e o que ela mira? */
	private static boolean naMira(ServerPlayer quem, GaloEntity c) {
		final Vec3 olhos = quem.getEyePosition();
		return c.getBoundingBox().inflate(0.15).clip(olhos, olhos.add(quem.getLookAngle().scale(5))).isPresent();
	}

	/** Um passo para o lado: para o que já está mais perto de sair da frente, se não há parede ali. */
	private static void darLugar(ServerPlayer quem, GaloEntity c) {
		final Vec3 olhar = Vec3.directionFromRotation(0, quem.getYRot()), dele = c.position().subtract(quem.position());
		final Vec3 lado = new Vec3(-olhar.z, 0, olhar.x).scale(c.getBbWidth() / 2 + 1.6);
		c.setDormindo(false);
		for (double s : dele.dot(lado) >= 0 ? new double[] { 1, -1 } : new double[] { -1, 1 })
			if (c.level().noCollision(c, c.getBoundingBox().move(lado.scale(s)))) {
				ir(c, c.position().add(lado.scale(s)), ANDANDO);
				return;
			}
	}

	private static double plano(Vec3 a, Vec3 b) {
		return Math.hypot(a.x - b.x, a.z - b.z);
	}

	/** Farejou um minério escondido: vira para aquele lado e bate o pé. */
	void apontar(GaloEntity c, Vec3 onde, int agora) {
		c.setDormindo(false);
		aponta = onde;
		apontaAte = agora + APONTA;
	}

	private GaloEntity apontando(GaloEntity c, int agora) {
		AteOBloco.virar(c, aponta);
		if ((apontaAte - agora) % BATE == 0) {
			c.trabalhar(Talento.MINA);
			final BlockState chao = c.level().getBlockState(c.getOnPos());
			final ServerLevel mundo = (ServerLevel) c.level();
			mundo.playSound(null, c.getX(), c.getY(), c.getZ(), chao.getSoundType().getHitSound(), SoundSource.NEUTRAL, 0.7f, 0.7f);
			if (!chao.isAir())
				mundo.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, chao), c.getX(), c.getY() + 0.1, c.getZ(), 8, c.getBbWidth() * 0.3, 0.02, c.getBbWidth() * 0.3, 0.05);
		}
		return c;
	}

	// ---------------------------------------------------------------- aparecer, pular e sumir

	/** Põe o corpo dele no mundo: perto do serviço, se há um, ou perto da pessoa (null = agora não há chão para ele). */
	public @Nullable GaloEntity aparecer(ServerPlayer quem, Guardado g) {
		final GaloEntity c = GaloEntity.criarCopia(quem.level(), g.especie(), g.individuo(), Papel.COMPANHIA);
		if (c == null)
			return null;
		c.labuta().conhecer(g, br.galetocraft.trabalho.base.Expediente.doDia(quem, g.id()));
		final Tarefa t = Companheiro.vaiA(quem);
		Lugar l = comEla(quem, c);
		if (l == null && t != null) { // a pessoa está no ar ou na água: ele aparece direto no serviço
			final Vec3 la = AteOBloco.perto(quem.level(), c, t.onde(), t.braco(), b -> !b.intersects(quem.getBoundingBox()));
			l = la == null ? null : new Lugar(la, c.getScale());
		}
		ColoEMontaria.comNome(c, g);
		return l == null ? null : porAqui(quem, c, l);
	}

	private @Nullable GaloEntity porAqui(ServerPlayer quem, GaloEntity c, Lugar l) {
		final Vec3 d = quem.position().subtract(l.onde);
		final float giro = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
		AteOBloco.encolher(c, l.escala);
		c.snapTo(l.onde.x, l.onde.y, l.onde.z, giro, 0);
		c.setYHeadRot(giro);
		c.setYBodyRot(giro);
		assumir(c);
		if (!quem.level().addFreshEntity(c))
			return null;
		penas(c);
		return c;
	}

	/** Este corpo passa a andar ao lado de alguém: quem manda nos passos dele somos nós, e não as vontades dele. */
	public void assumir(GaloEntity c) {
		c.setInvulnerable(true);
		c.clearHome();
		c.guiar(true);
		c.setPathfindingMalus(PathType.WATER_BORDER, 0);
		c.ajudar(false);
		andando = false;
		semCaminho = 0;
		antes = c.position();
		pes = new AteOBloco();
		vez = null;
	}

	/** Some daqui e aparece lá, com penas nas duas pontas. Mudar o mesmo corpo de lugar o faria deslizar pelas paredes na tela de quem vê. */
	private @Nullable GaloEntity pular(ServerPlayer quem, GaloEntity c, Guardado g, @Nullable Lugar l) {
		final GaloEntity novo = l == null ? null : GaloEntity.criarCopia(quem.level(), g.especie(), g.individuo(), Papel.COMPANHIA);
		if (novo == null)
			return null;
		penas(c);
		c.discard();
		ColoEMontaria.comNome(novo, g);
		return porAqui(quem, novo, l);
	}

	/** Um punhado de penas, das cores dele, e uma nuvem. */
	public static void penas(GaloEntity c) {
		if (!(c.level() instanceof ServerLevel mundo))
			return;
		final var cores = Animacoes.de(c.especie()).penas();
		final double l = c.getBbWidth() * 0.4, h = c.getBbHeight();
		for (int i = 0; i < 8; i++)
			mundo.sendParticles(ParticulasRinha.pena(cores.get(i % cores.size())), c.getX(), c.getY() + h * 0.5, c.getZ(), 1, l, h * 0.25, l, 0.06);
		mundo.sendParticles(Miudos.NUVEM, c.getX(), c.getY() + h * 0.4, c.getZ(), 6, l, h * 0.2, l, 0.02);
	}

	/** Saiu do aperto: volta ao tamanho dele. */
	private static void crescer(GaloEntity c) {
		if (AteOBloco.crescer((ServerLevel) c.level(), c))
			penas(c);
	}

	/**
	 * Um chão firme perto daqui em que ele caiba e que a pessoa veja: do tamanho dele, se dá; encolhido, se não há outro jeito.
	 *
	 * @param raio  a que distância do meio começa a procurar, sem contar metade do corpo
	 * @param rumo  para que lado do meio fica o grau 0
	 * @param giros em que graus procura, do melhor para o pior
	 * @param foco  o serviço, que ele não pode tapar (null = nenhum)
	 */
	private static @Nullable Lugar lugar(ServerPlayer quem, GaloEntity c, Vec3 meio, double raio, Vec3 rumo, int[] giros, @Nullable Vec3 foco) {
		final EntityDimensions inteiro = c.getType().getDimensions();
		final float aperto = Math.min(1, Math.min(LARGO / inteiro.width(), ALTO / inteiro.height()));
		final double comeco = Math.atan2(rumo.z, rumo.x);
		for (float escala : aperto < 1 ? new float[] { 1, aperto } : new float[] { 1 }) {
			final EntityDimensions d = inteiro.scale(escala);
			for (double longe : new double[] { raio, raio + 1.2, raio - 0.8, raio + 2.6 })
				for (int giro : giros) {
					final double a = comeco + Math.toRadians(giro), r = longe + d.width() / 2;
					for (int dy : new int[] { 0, 1, -1, 2, -2, -3, -4 }) {
						final Vec3 onde = chao(quem.level(), meio.x + Math.cos(a) * r, meio.y + dy, meio.z + Math.sin(a) * r);
						if (onde != null && cabe(quem, c, d, onde) && (foco == null || !naFrente(quem, d.makeBoundingBox(onde), foco)))
							return new Lugar(onde, escala);
					}
				}
		}
		return null;
	}

	/** O chão desta coluna, a esta altura, se dá para pisar nele: nem água, nem roça. */
	private static @Nullable Vec3 chao(ServerLevel mundo, double x, double y, double z) {
		final BlockPos b = BlockPos.containing(x, y, z);
		if (!mundo.isLoaded(b) || !mundo.getFluidState(b).isEmpty())
			return null;
		final double alto = mundo.getBlockFloorHeight(b);
		return alto < -0.51 || alto > 0.99 || mundo.getBlockState(b.below()).getBlock() instanceof FarmBlock ? null : new Vec3(x, b.getY() + alto, z);
	}

	private static boolean cabe(ServerPlayer quem, GaloEntity c, EntityDimensions t, Vec3 onde) {
		final ServerLevel mundo = quem.level();
		final AABB caixa = t.makeBoundingBox(onde).deflate(0.01);
		if (!mundo.noCollision(caixa) || mundo.containsAnyLiquid(caixa) || caixa.intersects(quem.getBoundingBox()))
			return false;
		final PathType tipo = WalkNodeEvaluator.getPathTypeStatic(c, BlockPos.containing(onde));
		return tipo.getMalus() >= 0 && tipo != PathType.DAMAGE_FIRE
				&& mundo.clip(new ClipContext(quem.getEyePosition(), onde.add(0, t.height() * 0.6, 0), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, quem)).getType() == HitResult.Type.MISS;
	}
}
