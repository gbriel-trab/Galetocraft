package br.galetocraft.vila;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.entidade.Caminho;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A estrada de quem chega a pé até um jogador e depois segue viagem: o galista, o mascate, os feirantes. Quem está por ali
 * recebe a pessoa de qualquer lado; quem está de viagem a encontra pela frente. Ninguém surge nem some na frente de quem joga.
 */
public final class Estrada {
	/** De onde a pessoa sai, o caminho dela e onde ela encontra o jogador. */
	public record Vinda(Vec3 de, Path caminho, Vec3 encontro) {}

	private record Passo(Vec3 onde, int tick) {}

	/** Onde cada jogador estava nas duas últimas olhadas: a mais velha primeiro. */
	private static final Map<UUID, Passo[]> PASSOS = new HashMap<>();
	private static final int OLHADA = 20;
	/** Blocos por segundo: abaixo do primeiro está por ali; acima do segundo ninguém a pé o encontra (planador, teleporte). */
	private static final double ANDANDO = 1.5, DEPRESSA = 16;
	/** Quem viaja: quantos segundos de estrada a mais, até onde o leque abre para cada lado e em que ponto dela os dois se veem. */
	private static final double SEGUNDOS = 4, LEQUE = Math.toRadians(40), MEIO = 0.6;
	/** Menos luz do céu que isto é caverna ou porão. */
	private static final int LUZ_DO_CEU = 3;
	/** O mais longe do encontro que o fim do caminho pode ficar: de lá ele ainda fala e é ouvido. */
	private static final double FIM_DO_CAMINHO = 20;

	private Estrada() {}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(servidor -> {
			if (servidor.getTickCount() % OLHADA != 0)
				return;
			for (ServerPlayer p : servidor.getPlayerList().getPlayers()) {
				final Passo agora = new Passo(p.position(), servidor.getTickCount());
				PASSOS.compute(p.getUUID(), (id, antes) -> new Passo[] { antes == null ? agora : antes[1], agora });
			}
		});
		ServerPlayerEvents.LEAVE.register(p -> PASSOS.remove(p.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> PASSOS.clear());
	}

	// ---------------------------------------------------------------- quem recebe

	/** É a vez de procurar quem venha até este jogador? Cada um tem o tique dele: o caminho até todos no mesmo tique engasgava o servidor. */
	public static boolean vez(ServerPlayer p, int intervalo) {
		return vez(p.level().getServer().getTickCount(), p.getId(), intervalo);
	}

	static boolean vez(int tique, int quem, int intervalo) {
		return (tique + quem) % intervalo == 0;
	}

	/** Para onde o jogador vai, em blocos por segundo no plano: zero = está por ali; null = depressa demais para um encontro. */
	public static @Nullable Vec3 rumo(ServerPlayer p) {
		final Passo[] passos = PASSOS.get(p.getUUID());
		final int faz = passos == null ? 0 : p.level().getServer().getTickCount() - passos[0].tick();
		if (faz <= 0)
			return Vec3.ZERO;
		final Vec3 andou = p.position().subtract(passos[0].onde()).multiply(1, 0, 1).scale(20.0 / faz);
		return andou.length() > DEPRESSA ? null : andou.length() < ANDANDO ? Vec3.ZERO : andou;
	}

	/** O lugar e o que o jogador está fazendo deixam alguém chegar até ele agora. */
	public static boolean recebe(ServerPlayer p) {
		final ServerLevel mundo = (ServerLevel) p.level();
		return mundo.dimension() == Level.OVERWORLD && mundo.getGameRules().get(GameRules.SPAWN_MOBS)
				&& p.isAlive() && !p.isSpectator() && !p.isSleeping() && !p.isFallFlying() && !p.getAbilities().flying && !GerenciadorRinhas.emRinha(p)
				&& mundo.getBrightness(LightLayer.SKY, p.blockPosition()) >= LUZ_DO_CEU && rumo(p) != null;
	}

	/** Alguém está olhando para este ponto agora: cabe na tela dele e nada tapa. */
	public static boolean avistado(ServerLevel mundo, Vec3 ponto, double alcance) {
		for (ServerPlayer p : mundo.players()) {
			final Vec3 olho = p.getEyePosition(), d = ponto.subtract(olho);
			if (p.isSpectator() || d.length() > alcance || d.normalize().dot(p.getViewVector(1)) < 0.35)
				continue;
			if (mundo.clip(new ClipContext(olho, ponto, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS)
				return true;
		}
		return false;
	}

	// ---------------------------------------------------------------- a vinda

	/**
	 * Põe a pessoa num chão firme, longe da vista de todos, de onde ela chega andando até o jogador. Olha poucos caminhos por
	 * vez, para não pesar: se nenhum serve, quem chamou tenta de novo dali a pouco.
	 *
	 * @param perto a menor e a maior distância de onde ela sai
	 * @param vista de até onde daria para vê-la surgir
	 */
	public static @Nullable Vinda achar(PathfinderMob quem, ServerPlayer p, double perto, double longe, double vista) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final RandomSource rnd = p.getRandom();
		final Vec3 rumo = rumo(p);
		if (rumo == null)
			return null;
		final boolean viaja = rumo.lengthSqr() > 0;
		Vinda melhor = null;
		double menor = FIM_DO_CAMINHO;
		for (int i = 0, caminhos = 0; i < 24 && caminhos < 3 && menor > 6; i++) {
			final double lado = viaja ? Math.atan2(rumo.z, rumo.x) + (rnd.nextDouble() - rnd.nextDouble()) * LEQUE : rnd.nextDouble() * Math.PI * 2,
					quanto = perto + rnd.nextDouble() * (longe - perto) + rumo.length() * SEGUNDOS;
			final int x = Mth.floor(p.getX() + Math.cos(lado) * quanto), z = Mth.floor(p.getZ() + Math.sin(lado) * quanto);
			if (!mundo.isPositionEntityTicking(new BlockPos(x, p.getBlockY(), z)))
				continue;
			final BlockPos pos = chao(mundo, x, z);
			final Vec3 pe = Vec3.atBottomCenterOf(pos);
			if (!chaoFirme(mundo, pos) || !mundo.noCollision(quem.getDimensions(quem.getPose()).makeBoundingBox(pe)) || avistado(mundo, pe.add(0, 1.6, 0), vista))
				continue;
			caminhos++;
			final Vec3 adiante = p.position().add(rumo.normalize().scale(quanto * MEIO));
			final Vec3 encontro = viaja ? Vec3.atBottomCenterOf(chao(mundo, Mth.floor(adiante.x), Mth.floor(adiante.z))) : p.position();
			final Path c = daqui(quem, pe, encontro);
			if (c == null || c.getEndNode() == null || c.getNodeCount() < 8)
				continue;
			final double falta = Vec3.atBottomCenterOf(c.getEndNode().asBlockPos()).distanceTo(encontro);
			if (falta < menor) {
				menor = falta;
				melhor = new Vinda(pe, c, encontro);
			}
		}
		if (melhor != null)
			daqui(quem, melhor.de(), melhor.encontro());
		return melhor;
	}

	/** Põe a pessoa neste lugar, virada para o destino, e faz o caminho até perto dele. */
	public static @Nullable Path daqui(PathfinderMob quem, Vec3 de, Vec3 ate) {
		pousar(quem, de, ate);
		return caminhoAte(quem, ate);
	}

	/** Põe a pessoa neste lugar, virada para o destino e pronta para fazer caminho. */
	public static void pousar(PathfinderMob quem, Vec3 de, Vec3 ate) {
		quem.snapTo(de.x, de.y, de.z, giro(de, ate), 0);
		quem.setYBodyRot(quem.getYRot());
		quem.setYHeadRot(quem.getYRot());
		quem.setOnGround(true); // só quem está no chão sabe fazer caminho
	}

	/** Para onde alguém em {@code de} se vira para olhar {@code ate}, em graus. */
	public static float giro(Vec3 de, Vec3 ate) {
		return (float) Math.toDegrees(Math.atan2(ate.z - de.z, ate.x - de.x)) - 90;
	}

	/** Onde se pisa nesta coluna, sem contar as folhas das árvores. */
	public static BlockPos chao(ServerLevel mundo, int x, int z) {
		return new BlockPos(x, mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
	}

	public static boolean chaoFirme(ServerLevel mundo, BlockPos pos) {
		final BlockState chao = mundo.getBlockState(pos.below());
		return chao.isFaceSturdy(mundo, pos.below(), Direction.UP) && !chao.is(BlockTags.LEAVES) && mundo.getFluidState(pos).isEmpty();
	}

	// ---------------------------------------------------------------- o caminho

	/**
	 * Quem anda por esta estrada vem de longe, devagar, e não entra na casa de ninguém.
	 *
	 * @param leva traz alguém nas costas: procura céu aberto
	 */
	public static GroundPathNavigation navegacao(PathfinderMob quem, Level mundo, boolean leva) {
		final GroundPathNavigation n = new Caminho(quem, mundo) {
			@Override
			protected PathFinder createPathFinder(int maximo) {
				if (!leva)
					return super.createPathFinder(maximo);
				this.nodeEvaluator = new CeuAberto();
				return new PathFinder(this.nodeEvaluator, maximo);
			}

			@Override
			protected void doStuckDetection(Vec3 onde) {
				// o Minecraft soma o tempo do caminho inteiro contra o limite de um passo só, e largava no meio quem vem de longe e devagar
				if (!isDone() && !path.getNextNodePos().equals(timeoutCachedNode))
					timeoutTimer = 0;
				super.doStuckDetection(onde);
			}
		};
		n.getNodeEvaluator().setCanPassDoors(false); // porta é da casa do jogador: ele espera do lado de fora
		n.setRequiredPathLength(96);
		return n;
	}

	/** Por baixo de galho baixo só se a volta for grande: o chapéu de quem vai montado não some nas folhas. */
	private static final class CeuAberto extends WalkNodeEvaluator {
		/** Quantos blocos de volta vale cada bloco de galho. */
		private static final float GALHO = 2.5f;

		@Override
		public int getNeighbors(Node[] vizinhos, Node daqui) {
			final int n = super.getNeighbors(vizinhos, daqui);
			for (int i = 0; i < n; i++)
				if (vizinhos[i].costMalus < GALHO && (tapado(vizinhos[i], 2) || tapado(vizinhos[i], 3)))
					vizinhos[i].costMalus = GALHO;
			return n;
		}

		private boolean tapado(Node no, int acima) {
			return currentContext.getPathTypeFromState(no.x, no.y + acima, no.z) != PathType.OPEN;
		}
	}

	/** O caminho até perto de alguém, sem parar em frente a uma porta. null se dali não sai caminho nenhum. */
	public static @Nullable Path caminhoAte(PathfinderMob quem, Vec3 onde) {
		final Path c = quem.getNavigation().createPath(BlockPos.containing(onde), 4);
		if (c == null)
			return null;
		int fim = c.getNodeCount();
		for (int i = 0; i < 4 && fim > 1 && pertoDePorta(quem.level(), c.getNodePos(fim - 1)); i++)
			fim--;
		if (fim < c.getNodeCount())
			c.truncateNodes(fim);
		return c;
	}

	public static boolean pertoDePorta(Level mundo, BlockPos aqui) {
		for (BlockPos b : BlockPos.betweenClosed(aqui.offset(-2, -1, -2), aqui.offset(2, 1, 2)))
			if (mundo.getBlockState(b).is(BlockTags.DOORS) || mundo.getBlockState(b).is(BlockTags.FENCE_GATES))
				return true;
		return false;
	}

	/**
	 * Anda mais um pedaço para longe deste jogador, se o de antes acabou.
	 *
	 * @param perdido há quantos ticks não acha caminho nenhum
	 * @return false = desta vez também não achou
	 */
	public static boolean seguir(PathfinderMob quem, Player perto, int perdido, double passo) {
		if (!quem.getNavigation().isDone())
			return true;
		final Path c = paraLonge(quem, perto, perdido);
		return c != null && quem.getNavigation().moveTo(c, modificador(quem, passo));
	}

	/**
	 * Um pedaço de caminho para longe deste jogador: para o lado oposto a ele, abrindo o leque a cada tentativa que não dá.
	 * Um rumo por vez, para não pesar; null = este não serviu.
	 *
	 * @param faz há quantos ticks ela tenta
	 */
	public static @Nullable Path paraLonge(PathfinderMob quem, Player perto, int faz) {
		final ServerLevel mundo = (ServerLevel) quem.level();
		final RandomSource rnd = quem.getRandom();
		final Vec3 foge = quem.position().subtract(perto.position());
		final double leque = Math.PI * Math.min(1.8, 0.5 + faz / 100.0);
		final double rumo = Math.atan2(foge.z, foge.x) + (rnd.nextDouble() - 0.5) * leque, quanto = 24 + rnd.nextDouble() * 20;
		final int x = Mth.floor(quem.getX() + Math.cos(rumo) * quanto), z = Mth.floor(quem.getZ() + Math.sin(rumo) * quanto);
		if (!mundo.isPositionEntityTicking(new BlockPos(x, quem.getBlockY(), z)))
			return null;
		final Path c = quem.getNavigation().createPath(chao(mundo, x, z), 2);
		return c != null && c.getEndNode() != null && Vec3.atBottomCenterOf(c.getEndNode().asBlockPos()).distanceTo(perto.position()) > quem.distanceTo(perto) + 4 ? c : null;
	}

	/** O modificador que faz alguém andar a esta velocidade (blocos por segundo): ver {@link GaloEntity#K_VELOCIDADE}. */
	public static double modificador(PathfinderMob quem, double velocidade) {
		return Math.sqrt(velocidade / GaloEntity.K_VELOCIDADE) / quem.getAttributeValue(Attributes.MOVEMENT_SPEED);
	}
}
