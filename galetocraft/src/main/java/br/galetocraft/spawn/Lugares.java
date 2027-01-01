package br.galetocraft.spawn;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Acha um lugar para um galeto chegar perto de um jogador. Serve às visitas ({@link Visitas}), aos encontros raros
 * ({@link Encontros}) e a qualquer parte que ponha galeto no mundo: {@link #achar}.
 * <p>
 * Vale para todo lugar: pedaço do mundo ativo e dentro da borda, chão de verdade (nem parede, nem copa de árvore, nem
 * telhado), o corpo inteiro cabendo, e nunca a menos de {@value #LONGE_DA_RINHA} blocos de uma Rinha em andamento.
 */
public final class Lugares {
	/** Distância mínima de uma Rinha em andamento, em blocos. */
	public static final double LONGE_DA_RINHA = 16;
	/** Quantos pontos sortear antes de desistir; nos primeiros, só vale onde ninguém está olhando. */
	static final int TENTATIVAS = 24, ESCONDIDAS = 16;

	/** O jogador vê para os lados até uns 51 graus (campo de visão normal, tela larga); com folga para quem abre mais. */
	private static final double COS_VISTA = Math.cos(Math.toRadians(62));
	/** Além disto, o galeto é pequeno demais na tela para dar na vista. */
	private static final double LONGE_DA_VISTA = 64;
	/** Quem anda encontra gente à frente e dos lados, não nas costas: metade do leque, em radianos. */
	private static final double LEQUE = Math.toRadians(120);
	/** Quantos blocos de terra ou pedra tem de haver embaixo dos pés, para não ser telhado nem ponte. */
	private static final int GROSSURA_DO_CHAO = 3;
	/** Luz de bloco até onde a caverna ainda é escura. */
	private static final int ESCURO = 7;

	private Lugares() {}

	/** De que jeito o lugar é. */
	public enum Terreno {
		/** No chão, sem teto (copa de árvore não conta), com claridade de superfície. */
		SUPERFICIE,
		/** Boiando na superfície da água. */
		AGUA,
		/** No escuro da mesma caverna em que o jogador está. */
		CAVERNA,
		/** Qualquer chão mais ou menos no nível do jogador: para onde não há céu (o Nether). */
		NIVEL
	}

	/**
	 * O que o lugar precisa ter.
	 *
	 * @param tipo        quem vai ficar ali: o corpo inteiro tem de caber
	 * @param de          distância mínima do jogador, em blocos
	 * @param ate         distância máxima
	 * @param ceuAberto   precisa ver o céu
	 * @param pertoDeAgua precisa de água a até N blocos (0 = tanto faz)
	 */
	public record Pedido(EntityType<?> tipo, double de, double ate, Terreno terreno, boolean ceuAberto, int pertoDeAgua) {}

	/** Um lugar que atende ao pedido, de preferência onde ninguém está olhando. Null se não achou desta vez. */
	public static BlockPos achar(ServerPlayer p, Pedido q) {
		final ServerLevel mundo = (ServerLevel) p.level();
		for (int i = 0; i < TENTATIVAS; i++) {
			final BlockPos pos = ponto(p, q.terreno(), q.de(), q.ate(), null);
			if (pos != null && (i >= ESCONDIDAS || !visto(mundo, pos)) && cabe(mundo, q.tipo(), pos, q.terreno())
					&& (!q.ceuAberto() || mundo.canSeeSky(pos)) && (q.pertoDeAgua() <= 0 || temAguaPerto(mundo, pos, q.pertoDeAgua())))
				return pos;
		}
		return null;
	}

	/**
	 * Sorteia um ponto em volta do jogador e devolve onde ficariam os pés de alguém ali, ou null se o ponto não serve.
	 * Na superfície, o ponto pode ser de água rasa (um bloco de fundo): quem não é da água tem de recusar
	 * ({@link #naAguaRasa}).
	 *
	 * @param rumo para onde o jogador está andando (null = parado: sorteia em toda a volta)
	 */
	static BlockPos ponto(ServerPlayer p, Terreno terreno, double de, double ate, Vec3 rumo) {
		return ponto(p, terreno, de, ate, rumo, false);
	}

	/** O mesmo; com {@code mar}, na superfície serve também a água funda, para quem nada ({@link #noMar}). */
	static BlockPos ponto(ServerPlayer p, Terreno terreno, double de, double ate, Vec3 rumo, boolean mar) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final RandomSource rnd = p.getRandom();
		final BlockPos pos;
		if (terreno == Terreno.CAVERNA)
			pos = naCaverna(mundo, p, de, ate, rnd);
		else {
			// a mesma chance para cada palmo de chão: sorteando a distância, eles se juntariam em volta da pessoa
			final double longe = Math.sqrt(de * de + rnd.nextDouble() * (ate * ate - de * de));
			final double angulo = rumo == null ? rnd.nextDouble() * Math.PI * 2
					: Math.atan2(rumo.z, rumo.x) + (rnd.nextDouble() * 2 - 1) * LEQUE;
			final int x = Mth.floor(p.getX() + Math.cos(angulo) * longe), z = Mth.floor(p.getZ() + Math.sin(angulo) * longe);
			if (!ativo(mundo, new BlockPos(x, p.getBlockY(), z)))
				return null;
			pos = terreno == Terreno.NIVEL ? noNivel(mundo, p.getBlockY(), x, z) : naSuperficie(mundo, terreno, x, z, mar);
			// nem no alto do penhasco nem no fundo do vale: lá ninguém o acharia
			if (pos != null && Math.abs(pos.getY() - p.getY()) > 6 + longe / 2)
				return null;
		}
		return pos == null || pertoDeRinha(mundo, Vec3.atBottomCenterOf(pos)) ? null : pos;
	}

	/** Pedaço do mundo carregado, com as criaturas se mexendo, dentro da borda. */
	static boolean ativo(ServerLevel mundo, BlockPos pos) {
		return mundo.isPositionEntityTicking(pos) && mundo.getWorldBorder().isWithinBounds(pos);
	}

	private static BlockPos naSuperficie(ServerLevel mundo, Terreno terreno, int x, int z, boolean mar) {
		final BlockPos cima = new BlockPos(x, mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
		final BlockPos baixo = cima.below();
		final boolean agua = mundo.getFluidState(baixo).is(FluidTags.WATER);
		if (terreno == Terreno.AGUA)
			return agua && mundo.getFluidState(cima).isEmpty() ? cima : null;
		if (mundo.getRawBrightness(cima, 0) <= 8)
			return null;
		if (agua)
			return mar || chaoFirme(mundo, baixo.below()) ? baixo : null;
		return chaoFirme(mundo, baixo) && mundo.getFluidState(cima).isEmpty() ? cima : null;
	}

	private static BlockPos noNivel(ServerLevel mundo, int nivel, int x, int z) {
		for (int y = nivel + 12; y >= nivel - 12; y--) {
			final BlockPos pos = new BlockPos(x, y, z);
			// no teto do Nether, que é só rocha-mãe, não anda ninguém
			if (mundo.getBlockState(pos).isAir() && chaoFirme(mundo, pos.below()) && !mundo.getBlockState(pos.below()).is(Blocks.BEDROCK))
				return pos;
		}
		return null;
	}

	/**
	 * Um ponto da mesma caverna: segue em linha reta até a parede, vira e segue outra vez, e desce até o chão. Assim ele
	 * fica sempre num lugar ligado ao do jogador por ar, e não numa bolha fechada atrás da pedra.
	 */
	private static BlockPos naCaverna(ServerLevel mundo, ServerPlayer p, double de, double ate, RandomSource rnd) {
		Vec3 onde = p.getEyePosition();
		for (int trecho = 0; trecho < 3; trecho++) {
			final double giro = rnd.nextDouble() * Math.PI * 2, sobe = (rnd.nextDouble() * 40 - 25) * Mth.DEG_TO_RAD;
			final Vec3 rumo = new Vec3(Math.cos(giro) * Math.cos(sobe), Math.sin(sobe), Math.sin(giro) * Math.cos(sobe));
			final Vec3 alvo = onde.add(rumo.scale(8 + rnd.nextDouble() * 24));
			// as pontas têm de estar em pedaço carregado: a linha reta entre elas também estará
			if (!mundo.isPositionEntityTicking(BlockPos.containing(alvo)))
				return null;
			final HitResult bateu = mundo.clip(new ClipContext(onde, alvo, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, p));
			onde = bateu.getType() == HitResult.Type.MISS ? alvo : bateu.getLocation().subtract(rumo.scale(0.7));
			final double longe = onde.distanceTo(p.position());
			if (longe < de || longe > ate)
				continue;
			final BlockPos chao = descer(mundo, BlockPos.containing(onde));
			if (chao != null && ativo(mundo, chao) && mundo.getBrightness(LightLayer.SKY, chao) == 0
					&& mundo.getBrightness(LightLayer.BLOCK, chao) <= ESCURO)
				return chao;
		}
		return null;
	}

	private static BlockPos descer(ServerLevel mundo, BlockPos de) {
		BlockPos pos = de;
		for (int i = 0; i < 12 && mundo.getBlockState(pos).isAir(); i++, pos = pos.below())
			if (mundo.getBlockState(pos.below()).isFaceSturdy(mundo, pos.below(), Direction.UP))
				return pos;
		return null;
	}

	/** Chão de verdade: firme e grosso, sem ser copa, tronco nem chapéu de cogumelo. */
	private static boolean chaoFirme(ServerLevel mundo, BlockPos chao) {
		final BlockState b = mundo.getBlockState(chao);
		if (!b.isFaceSturdy(mundo, chao, Direction.UP) || b.is(BlockTags.LEAVES) || b.is(BlockTags.LOGS) || b.getBlock() instanceof HugeMushroomBlock)
			return false;
		for (int i = 1; i < GROSSURA_DO_CHAO; i++)
			if (!mundo.isOutsideBuildHeight(chao.below(i)) && mundo.getBlockState(chao.below(i)).isAir())
				return false;
		return true;
	}

	static boolean firme(ServerLevel mundo, BlockPos chao) {
		return mundo.isLoaded(chao) && chaoFirme(mundo, chao);
	}

	/** O corpo inteiro cabe ali, sem parede, fogo, cacto nem trilho no caminho. */
	static boolean cabe(ServerLevel mundo, EntityType<?> tipo, BlockPos pos, Terreno terreno) {
		return (terreno == Terreno.AGUA || naAguaRasa(mundo, pos) || SpawnPlacementTypes.ON_GROUND.isSpawnPositionOk(mundo, pos, tipo))
				&& mundo.noCollision(tipo.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5));
	}

	static boolean naAguaRasa(ServerLevel mundo, BlockPos pos) {
		return mundo.getFluidState(pos).is(FluidTags.WATER);
	}

	/** Água sem pé: aqui só fica quem nada de verdade. */
	static boolean noMar(ServerLevel mundo, BlockPos pos) {
		return naAguaRasa(mundo, pos) && !chaoFirme(mundo, pos.below());
	}

	/** O bloco de cima da água nesta coluna, se ela tem água a céu aberto e mais de um bloco de fundo; senão, null. */
	public static BlockPos superficieDaAgua(Level mundo, double x, double z) {
		final BlockPos coluna = BlockPos.containing(x, 0, z);
		if (!mundo.hasChunkAt(coluna))
			return null;
		final BlockPos topo = coluna.atY(mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, coluna.getX(), coluna.getZ()) - 1);
		return mundo.getFluidState(topo).is(FluidTags.WATER) && mundo.getFluidState(topo.below()).is(FluidTags.WATER) ? topo : null;
	}

	/** Alguém está vendo este ponto agora: dentro do campo de visão e sem parede, morro ou árvore na frente. */
	static boolean visto(ServerLevel mundo, BlockPos pos) {
		final Vec3 alvo = Vec3.atBottomCenterOf(pos).add(0, 0.9, 0);
		for (ServerPlayer p : mundo.players()) {
			if (p.isSpectator())
				continue;
			final Vec3 olho = p.getEyePosition(), ate = alvo.subtract(olho);
			final double longe = ate.length();
			if (longe > LONGE_DA_VISTA || longe > 0.01 && ate.scale(1 / longe).dot(p.getLookAngle()) < COS_VISTA)
				continue;
			if (mundo.clip(new ClipContext(olho, alvo, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS)
				return true;
		}
		return false;
	}

	/** Há uma Rinha acontecendo a menos de {@value #LONGE_DA_RINHA} blocos. */
	public static boolean pertoDeRinha(ServerLevel mundo, Vec3 onde) {
		for (ServerPlayer p : mundo.players())
			if (p.position().closerThan(onde, LONGE_DA_RINHA) && GerenciadorRinhas.emRinha(p))
				return true;
		return !mundo.getEntitiesOfClass(GaloEntity.class, AABB.ofSize(onde, 0, 0, 0).inflate(LONGE_DA_RINHA),
				g -> g.emRinha() && g.position().closerThan(onde, LONGE_DA_RINHA)).isEmpty();
	}

	static boolean temAguaPerto(ServerLevel mundo, BlockPos centro, int raio) {
		for (BlockPos p : BlockPos.betweenClosed(centro.offset(-raio, -2, -raio), centro.offset(raio, 1, raio)))
			if (mundo.getFluidState(p).is(FluidTags.WATER))
				return true;
		return false;
	}

	/**
	 * O jogador está no fundo de uma caverna: quase sem luz do céu, bem abaixo do chão, e o terreno em volta também está por
	 * cima dele. Dentro de casa ou debaixo de um telhado grande não conta.
	 */
	static boolean noSubsolo(ServerPlayer p) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final BlockPos pes = p.blockPosition();
		if (mundo.getBrightness(LightLayer.SKY, pes.above()) > 3 || superficie(mundo, pes) < pes.getY() + FUNDO)
			return false;
		int porCima = 0;
		for (int i = 0; i < 8; i++) {
			final double a = i * Math.PI / 4;
			if (superficie(mundo, pes.offset((int) Math.round(Math.cos(a) * 14), 0, (int) Math.round(Math.sin(a) * 14))) >= pes.getY() + FUNDO)
				porCima++;
		}
		return porCima >= 6;
	}

	/** Quantos blocos de terra por cima fazem um subsolo. */
	private static final int FUNDO = 6;

	/** O teto de uma caverna: terra, pedra, areia, minério... O que o mundo faz sozinho, e não telha nem tábua. */
	private static final TagKey<Block> TETO_DE_TOCA = TagKey.create(Registries.BLOCK, GaletocraftMod.id("teto_de_toca"));
	/** Até que altura procurar o teto. */
	private static final int TETO_ATE = 64;

	/** Em toca: no Nether, ou com menos luz do céu que isto e terra ou pedra do mundo por cima. Telhado de casa não conta. */
	public static boolean naToca(ServerLevel mundo, BlockPos pos, int luz) {
		if (mundo.dimension() == Level.NETHER)
			return true;
		if (mundo.getBrightness(LightLayer.SKY, pos) >= luz)
			return false;
		for (int i = 1; i <= TETO_ATE; i++) {
			final BlockState teto = mundo.getBlockState(pos.above(i));
			if (!teto.getCollisionShape(mundo, pos.above(i)).isEmpty())
				return teto.is(TETO_DE_TOCA);
		}
		return false;
	}

	/** Sem teto por cima; copa de árvore não conta ({@code canSeeSky} diria que não, e a chuva passa pelas folhas). */
	public static boolean aCeuAberto(ServerLevel mundo, BlockPos pos) {
		return mundo.dimensionType().hasSkyLight() && superficie(mundo, pos) <= pos.getY() + 1;
	}

	private static int superficie(ServerLevel mundo, BlockPos pos) {
		return mundo.hasChunkAt(pos) ? mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) : Integer.MIN_VALUE;
	}
}
