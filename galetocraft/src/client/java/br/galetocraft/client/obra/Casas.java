package br.galetocraft.client.obra;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.trabalho.obra.Planta;
import br.galetocraft.trabalho.obra.Plantas;
import br.galetocraft.trabalho.obra.Plantas.Qual;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.Util;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import org.jspecify.annotations.Nullable;

/** As casas prontas para desenhar: lidas e montadas fora da linha do jogo, uma de cada vez, e guardadas enquanto são usadas. */
public final class Casas {
	/** Quantas casas ficam guardadas: mais do que uma página do livro mostra. Uma casa grande ocupa perto de um mega. */
	private static final int GUARDA = 16;

	/** Uma casa: a planta, os blocos comuns e os que o Minecraft desenha à parte. */
	static final class Casa {
		final Planta planta;
		final Malha malha;
		private @Nullable List<BlockEntity> aParte;

		private Casa(Planta planta, Malha malha) {
			this.planta = planta;
			this.malha = malha;
		}

		/** Baús, camas, estandartes e vasos, prontos para o desenhista de cada um. */
		List<BlockEntity> aParte(Minecraft mc) {
			if (aParte != null)
				return aParte;
			final BlockEntityRenderDispatcher quem = mc.getBlockEntityRenderDispatcher();
			aParte = new ArrayList<>();
			for (int i = 0; i < planta.lugares(); i++) {
				final BlockState s = planta.estado(i);
				if (s == null || !(s.getBlock() instanceof EntityBlock e))
					continue;
				final BlockEntity b = e.newBlockEntity(planta.onde(i), s);
				if (b == null || quem.getRenderer(b) == null)
					continue;
				b.setLevel(mc.level);
				final CompoundTag memoria = planta.memoria(i);
				if (memoria != null)
					b.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, mc.level.registryAccess(), memoria));
				aParte.add(b);
			}
			return aParte;
		}
	}

	private static final Map<Qual, CompletableFuture<Casa>> CASAS = new LinkedHashMap<>(16, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<Qual, CompletableFuture<Casa>> velha) {
			return size() > GUARDA;
		}
	};
	/** Uma depois da outra: abrir o livro não pode tomar o computador inteiro. */
	private static final Executor FILA = new Executor() {
		private CompletableFuture<Void> ultima = CompletableFuture.completedFuture(null);

		@Override
		public synchronized void execute(Runnable tarefa) {
			ultima = ultima.handleAsync((a, b) -> {
				tarefa.run();
				return null;
			}, Util.backgroundExecutor());
		}
	};

	/** O desenho de um bloco qualquer: se não é mais o mesmo, os pacotes de textura mudaram. */
	private static @Nullable TextureAtlasSprite desenhos;

	private Casas() {}

	/** Esta casa, se já está pronta; se não, começa a prepará-la e devolve null. */
	static @Nullable Casa pronta(String id, String variante) {
		final Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null)
			return null;
		final TextureAtlasSprite agora = mc.getBlockRenderer().getBlockModelShaper().getParticleIcon(Blocks.STONE.defaultBlockState());
		if (agora != desenhos) {
			esquecer();
			desenhos = agora;
		}
		final CompletableFuture<Casa> f = CASAS.computeIfAbsent(new Qual(id, variante), q -> {
			final Biome bioma = mc.level.getBiome(mc.player.blockPosition()).value();
			return CompletableFuture.supplyAsync(() -> fazer(q, bioma), FILA);
		});
		return f.isDone() ? f.join() : null;
	}

	private static @Nullable Casa fazer(Qual q, Biome bioma) {
		try {
			final Planta p = Plantas.ler(q.id(), q.variante());
			return p == null ? null : new Casa(p, Malha.de(p, bioma));
		} catch (RuntimeException e) {
			GaletocraftMod.LOGGER.warn("Casa que não deu para desenhar: {}", q, e);
			return null;
		}
	}

	/** Saiu do mundo, ou os desenhos dos blocos mudaram: tudo de novo. */
	static void esquecer() {
		CASAS.clear();
		Miniatura.esquecer();
	}
}
