package br.galetocraft.client.mestre;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.NoiteLugar;
import br.galetocraft.mestre.NoiteRoda;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.phys.Vec3;

/**
 * A luz e a fumaça da Noite dos sete, só no jogo de quem vê. A claridade do fogo e dos lampiões é de verdade para os olhos (ela
 * ilumina o chão, os galetos e a arena), mas não existe no mundo: são blocos de luz invisíveis que o cliente põe no ar para si
 * mesmo e tira quando a roda some. O servidor nunca fica sabendo.
 */
public final class NoiteNoTerreiro {
	/** Mudar a luz refaz o desenho do pedaço de mundo em volta: com eles andando, basta conferir de vez em quando. */
	private static final int CONFERE = 4;
	private static final int SO_AQUI = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	/** As luzes de cada roda à vista: onde e com que força. */
	private static final Map<NoiteRoda, Map<BlockPos, Integer>> LUZES = new WeakHashMap<>();

	private NoiteNoTerreiro() {}

	public static void registrar() {
		NoiteRoda.noCliente = NoiteNoTerreiro::tick;
		NoiteRoda.sumiu = r -> iluminar(r, Map.of());
	}

	private static void tick(NoiteRoda r) {
		if (r.tickCount % CONFERE == 1)
			iluminar(r, luzes(r));
		if (r.aceso() && !r.naArena())
			fogo(r);
	}

	private static Map<BlockPos, Integer> luzes(NoiteRoda r) {
		final Map<BlockPos, Integer> l = new HashMap<>();
		final NoiteLugar n = r.lugar();
		final Vec3 meio = n.meio();
		if (r.naArena()) {
			por(l, r, meio.add(0, 5, 0), 15);
			por(l, r, n.doJogador().add(0, 4, 0), 12);
			for (boolean lado : new boolean[] { false, true })
				por(l, r, n.lampiao(lado, true).add(0, NoiteLugar.ALTO + 1, 0), 14);
			return l;
		}
		if (r.aceso()) {
			por(l, r, meio.add(0, 1, 0), 15);
			for (boolean lado : new boolean[] { false, true })
				por(l, r, n.lampiao(lado, false).add(0, 2, 0), 13);
		}
		// na estrada, cada um traz o seu lampião; metade deles já clareia o caminho
		int k = 0;
		for (MestreEntity m : r.level().getEntitiesOfClass(MestreEntity.class, r.caixa().inflate(14)))
			if (m.getMainHandItem().is(Items.LANTERN) && k++ % 2 == 0)
				por(l, r, m.position().add(0, 1, 0), 11);
		return l;
	}

	/** A luz fica no primeiro ar livre daqui para cima. */
	private static void por(Map<BlockPos, Integer> luzes, NoiteRoda r, Vec3 onde, int forca) {
		final Map<BlockPos, Integer> minhas = LUZES.getOrDefault(r, Map.of());
		BlockPos p = BlockPos.containing(onde);
		for (int i = 0; i < 4; i++, p = p.above())
			if (r.level().getBlockState(p).isAir() || minhas.containsKey(p) && r.level().getBlockState(p).is(Blocks.LIGHT)) {
				luzes.merge(p, forca, Math::max);
				return;
			}
	}

	private static void iluminar(NoiteRoda r, Map<BlockPos, Integer> quero) {
		if (!(r.level() instanceof ClientLevel mundo))
			return;
		final Map<BlockPos, Integer> tenho = LUZES.computeIfAbsent(r, x -> new HashMap<>());
		for (final Iterator<BlockPos> it = tenho.keySet().iterator(); it.hasNext();) {
			final BlockPos p = it.next();
			if (quero.containsKey(p))
				continue;
			if (mundo.getBlockState(p).is(Blocks.LIGHT))
				mundo.setBlock(p, Blocks.AIR.defaultBlockState(), SO_AQUI);
			it.remove();
		}
		quero.forEach((p, forca) -> {
			if (!forca.equals(tenho.get(p)) || mundo.getBlockState(p).isAir()) {
				mundo.setBlock(p, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, forca), SO_AQUI);
				tenho.put(p.immutable(), forca);
			}
		});
		if (tenho.isEmpty())
			LUZES.remove(r);
	}

	/** Só para o teste automático: onde o cliente pôs luz agora. */
	public static List<BlockPos> testeLuzes() {
		return LUZES.values().stream().flatMap(m -> m.keySet().stream()).toList();
	}

	private static void fogo(NoiteRoda r) {
		final Minecraft mc = Minecraft.getInstance();
		final RandomSource s = r.level().getRandom();
		final Vec3 f = r.lugar().meio();
		// a fumaça sai fina e o vento leva para o lado: ela não tapa quem está sentado atrás do fogo
		if (s.nextFloat() < 0.24f) {
			final Vec3 vento = r.lugar().lampiao(true, false).subtract(f).normalize();
			final Particle p = mc.particleEngine.createParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, f.x + vento.x * 0.9 + s.triangle(0, 0.15), f.y + 1.5 + s.nextDouble() * 0.3,
					f.z + vento.z * 0.9 + s.triangle(0, 0.15), vento.x * 0.06, 0.07, vento.z * 0.06);
			if (p != null)
				p.scale(0.45f + s.nextFloat() * 0.35f);
		}
		if (s.nextInt(3) == 0)
			mc.particleEngine.createParticle(ParticleTypes.SMALL_FLAME, f.x + s.triangle(0, 0.4), f.y + 0.6 + s.nextDouble() * 0.5, f.z + s.triangle(0, 0.4), s.triangle(0, 0.01),
					0.03 + s.nextDouble() * 0.05, s.triangle(0, 0.01));
		if (s.nextInt(22) == 0)
			mc.particleEngine.createParticle(ParticleTypes.LAVA, f.x, f.y + 0.7, f.z, 0, 0, 0);
		if (s.nextInt(26) == 0)
			r.level().playLocalSound(f.x, f.y + 0.5, f.z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.8f + s.nextFloat(), s.nextFloat() * 0.7f + 0.6f, false);
	}
}
