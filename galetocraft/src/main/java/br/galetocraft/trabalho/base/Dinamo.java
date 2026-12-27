package br.galetocraft.trabalho.base;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.galetocraft.casa.PoleiroRegras;
import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * O dínamo: enquanto alguém o gira, os postos em volta rendem mais ({@link #pressa}) e ele dá sinal de redstone. O que juntou de dia
 * acende de noite as lâmpadas de cobre e de redstone em volta, mesmo com quem trabalha nele dormindo.
 */
public final class Dinamo extends PostoDaBase {
	/** De quanto em quanto tempo olha as lâmpadas e os postos em volta, em ticks, e quantos blocos acima e abaixo. */
	private static final int CONFERE = 100, ALTURA = 8;

	/** As lâmpadas que ele acendeu: de manhã apaga essas, e só essas. */
	private final Set<BlockPos> acesas = new HashSet<>();
	private int postos, lampadas;

	public Dinamo(BlockPos onde, BlockState estado) {
		super(PostosDaBase.memoria("dinamo"), onde, estado);
	}

	@Override
	public Talento talento() {
		return Talento.ENERGIA;
	}

	@Override
	protected @Nullable Parado impede(ServerLevel mundo) {
		return postos + lampadas == 0 ? Parado.ESPERANDO : null;
	}

	@Override
	protected int servir(ServerLevel mundo, int quantos) {
		mostrar(mundo, ParticleTypes.ELECTRIC_SPARK, 8, worldPosition.getCenter().add(0, 0.4, 0), SoundEvents.COPPER_BULB_TURN_ON, 0.25f);
		return quantos;
	}

	/** Quanto ele soma agora ao ritmo de um posto neste lugar, em porcento (0 = longe demais, ou ninguém o gira). */
	int pressa(BlockPos posto) {
		final BlockPos d = posto.subtract(worldPosition);
		if (!trabalhando() || Math.max(Math.max(Math.abs(d.getX()), Math.abs(d.getY())), Math.abs(d.getZ())) > BaseRegras.N.alcanceDoDinamo())
			return 0;
		return turma().stream().mapToDouble(Escalado::ritmo).sum() >= BaseRegras.N.dinamoForte() ? BaseRegras.N.pressa().dinamoForte() : BaseRegras.N.pressa().dinamo();
	}

	@Override
	public void tick(ServerLevel mundo) {
		if (dono() != null && (mundo.getGameTime() + worldPosition.hashCode()) % CONFERE == 0)
			olhar(mundo);
		super.tick(mundo);
	}

	private void olhar(ServerLevel mundo) {
		final Map<Item, Integer> serve = new HashMap<>();
		Postos.perto(mundo, worldPosition, BaseRegras.N.alcanceDoDinamo(), BaseRegras.N.alcanceDoDinamo(), dono()).stream()
				.filter(p -> !(p instanceof Dinamo)).forEach(p -> serve.merge(p.getBlockState().getBlock().asItem(), 1, Integer::sum));
		postos = serve.values().stream().mapToInt(Integer::intValue).sum();
		final List<BlockPos> l = procurar(mundo);
		lampadas = l.size();
		if (lampadas > 0)
			serve.put(Items.REDSTONE_LAMP, lampadas);
		servidos(serve);
		if (ligado() && !turma().isEmpty() && (mundo.dimensionType().hasFixedTime() || PoleiroRegras.hora(mundo) != PoleiroRegras.Hora.DIA))
			l.forEach(p -> acender(mundo, p));
		else
			apagar(mundo);
	}

	private static boolean ehLampada(BlockState s) {
		return s.getBlock() instanceof CopperBulbBlock || s.getBlock() instanceof RedstoneLampBlock;
	}

	/** As lâmpadas em volta. Pedaço de mundo sem nenhuma, ele nem abre: pergunta antes à lista de blocos do pedaço. */
	private List<BlockPos> procurar(ServerLevel mundo) {
		final List<BlockPos> l = new ArrayList<>();
		final int raio = BaseRegras.N.alcanceDoDinamo(), x0 = worldPosition.getX(), y0 = worldPosition.getY(), z0 = worldPosition.getZ();
		for (int cx = SectionPos.blockToSectionCoord(x0 - raio); cx <= SectionPos.blockToSectionCoord(x0 + raio); cx++)
			for (int cz = SectionPos.blockToSectionCoord(z0 - raio); cz <= SectionPos.blockToSectionCoord(z0 + raio); cz++) {
				final LevelChunk pedaco = mundo.getChunkSource().getChunkNow(cx, cz);
				if (pedaco == null)
					continue;
				for (int cy = SectionPos.blockToSectionCoord(y0 - ALTURA); cy <= SectionPos.blockToSectionCoord(y0 + ALTURA); cy++) {
					final int i = pedaco.getSectionIndexFromSectionY(cy);
					if (i < 0 || i >= pedaco.getSectionsCount())
						continue;
					final LevelChunkSection s = pedaco.getSection(i);
					if (s.hasOnlyAir() || !s.maybeHas(Dinamo::ehLampada))
						continue;
					for (BlockPos p : BlockPos.betweenClosed(Math.max(x0 - raio, cx << 4), Math.max(y0 - ALTURA, cy << 4), Math.max(z0 - raio, cz << 4),
							Math.min(x0 + raio, (cx << 4) + 15), Math.min(y0 + ALTURA, (cy << 4) + 15), Math.min(z0 + raio, (cz << 4) + 15)))
						if (ehLampada(s.getBlockState(p.getX() & 15, p.getY() & 15, p.getZ() & 15)))
							l.add(p.immutable());
				}
			}
		return l;
	}

	private void acender(ServerLevel mundo, BlockPos p) {
		final BlockState s = mundo.getBlockState(p);
		if (s.getValue(BlockStateProperties.LIT))
			return;
		mundo.setBlock(p, s.setValue(BlockStateProperties.LIT, true), Block.UPDATE_CLIENTS);
		if (acesas.add(p))
			setChanged();
	}

	/** Apaga as que ele mesmo acendeu, menos as que têm sinal de redstone de verdade. */
	private void apagar(ServerLevel mundo) {
		if (acesas.isEmpty())
			return;
		for (BlockPos p : acesas)
			if (mundo.isLoaded(p) && ehLampada(mundo.getBlockState(p)) && !mundo.hasNeighborSignal(p))
				mundo.setBlock(p, mundo.getBlockState(p).setValue(BlockStateProperties.LIT, false), Block.UPDATE_CLIENTS);
		acesas.clear();
		setChanged();
	}

	@Override
	public void preRemoveSideEffects(BlockPos onde, BlockState estado) {
		super.preRemoveSideEffects(onde, estado);
		if (level instanceof ServerLevel mundo)
			apagar(mundo);
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		acesas.clear();
		entrada.read("acesas", BlockPos.CODEC.listOf()).ifPresent(acesas::addAll);
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		if (!acesas.isEmpty())
			saida.store("acesas", BlockPos.CODEC.listOf(), List.copyOf(acesas));
	}
}
