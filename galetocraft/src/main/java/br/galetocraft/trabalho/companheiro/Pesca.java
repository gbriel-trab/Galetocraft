package br.galetocraft.trabalho.companheiro;

import java.util.List;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.mixin.AnzolAcesso;
import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Pesca sozinho até ser chamado: peixe e, de vez em quando, tralha. Tesouro, só na vara da pessoa. */
final class Pesca implements Ordem {
	/** Uma em cada tantas vezes vem tralha. */
	private static final int TRALHA = 10;

	@Override
	public Talento talento() {
		return Talento.PESCA;
	}

	/** Água parada com água dos lados: numa poça de um bloco não há peixe. */
	private static boolean pesqueiro(Level mundo, BlockPos p) {
		if (!agua(mundo, p) || !mundo.getFluidState(p.above()).isEmpty())
			return false;
		int lados = 0;
		for (Direction d : Direction.Plane.HORIZONTAL)
			if (agua(mundo, p.relative(d)))
				lados++;
		return lados >= 3;
	}

	private static boolean agua(Level mundo, BlockPos p) {
		return mundo.getFluidState(p).is(FluidTags.WATER) && mundo.getFluidState(p).isSource();
	}

	@Override
	public boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao) {
		return pesqueiro(quem.level(), alvo);
	}

	@Override
	public Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
		return new Pescar(beira(quem, alvo));
	}

	/** A água para que a pessoa aponta pode estar no meio do lago: ele pesca na que está mais perto da margem dela, na mesma direção. */
	private static BlockPos beira(ServerPlayer quem, BlockPos alvo) {
		final Vec3 de = Vec3.atCenterOf(alvo), ate = new Vec3(quem.getX(), de.y, quem.getZ());
		BlockPos melhor = alvo;
		for (int i = 1, n = (int) Math.ceil(de.distanceTo(ate) * 2); i <= n; i++) {
			final BlockPos p = BlockPos.containing(de.lerp(ate, i / (double) n));
			if (!agua(quem.level(), p))
				break;
			if (pesqueiro(quem.level(), p))
				melhor = p;
		}
		return melhor;
	}

	private static final class Pescar implements Tarefa {
		private final BlockPos onde;
		private final int leva = Medidas.um("ticks.peixe");
		private double conta;
		private int feitos;

		Pescar(BlockPos onde) {
			this.onde = onde;
		}

		@Override
		public boolean andar(ServerPlayer quem, double ritmo, boolean chegou) {
			final ServerLevel mundo = quem.level();
			if (!pesqueiro(mundo, onde))
				return false;
			if (!chegou)
				return true;
			final Vec3 flor = foco();
			if (mundo.getGameTime() % 8 == 0)
				mundo.sendParticles(ParticleTypes.FISHING, flor.x, flor.y, flor.z, 2, 0.4, 0, 0.4, 0);
			conta += ritmo;
			if (conta < leva)
				return true;
			conta -= leva;
			feitos++;
			mundo.sendParticles(ParticleTypes.SPLASH, flor.x, flor.y + 0.1, flor.z, 20, 0.3, 0.1, 0.3, 0.1);
			mundo.playSound(null, onde, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.4f, 1 + (mundo.getRandom().nextFloat() - mundo.getRandom().nextFloat()) * 0.4f);
			Companheiro.pular(quem, flor.add(0, 0.3, 0), fisgar(quem, mundo));
			return true;
		}

		private List<ItemStack> fisgar(ServerPlayer quem, ServerLevel mundo) {
			final var tabela = mundo.getRandom().nextInt(TRALHA) == 0 ? BuiltInLootTables.FISHING_JUNK : BuiltInLootTables.FISHING_FISH;
			return mundo.getServer().reloadableRegistries().getLootTable(tabela).getRandomItems(new LootParams.Builder(mundo).withParameter(LootContextParams.ORIGIN, foco())
					.withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD)).withOptionalParameter(LootContextParams.THIS_ENTITY, Companheiro.corpo(quem)).create(LootContextParamSets.FISHING));
		}

		@Override
		public Vec3 foco() {
			return Vec3.atBottomCenterOf(onde).add(0, 0.9, 0);
		}

		@Override
		public BlockPos onde() {
			return onde;
		}

		@Override
		public double braco() {
			return 3;
		}

		@Override
		public int feitos() {
			return feitos;
		}

		@Override
		public DeNovo deNovo(BlockPos alvo) {
			return DeNovo.PARA;
		}
	}

	/** A pessoa pesca perto dele: o peixe nota o anzol mais cedo. */
	static void perto(ServerPlayer quem, Vec3 onde, double ritmo) {
		final double raio = Medidas.um("alcance.vara");
		if (quem.fishing == null || quem.fishing.distanceToSqr(onde) > raio * raio && quem.distanceToSqr(onde) > raio * raio)
			return;
		final AnzolAcesso anzol = (AnzolAcesso) quem.fishing;
		// a cada tick, meio tick a mais por ponto de ritmo: no ritmo 2 a espera cai pela metade
		final int mais = quem.getRandom().nextDouble() < ritmo / 2 % 1 ? (int) (ritmo / 2) + 1 : (int) (ritmo / 2);
		if (anzol.galetocraft$espera() > mais + 1)
			anzol.galetocraft$espera(anzol.galetocraft$espera() - mais);
	}
}
