package br.galetocraft.mundo;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.registro.ModSons;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;

/**
 * Galo do telhado: a procura dos lugares. O Minecraft sabe achar um bioma longe, mas para o jogo inteiro enquanto procura; aqui a
 * procura é picada ao longo dos ticks e todos os galos dividem o mesmo pedaço de tempo.
 */
public final class GaloDoTelhado {
	public static GaloDoTelhadoBlock BLOCO;
	public static BlockEntityType<GaloDoTelhadoMemoria> MEMORIA;
	static SoundEvent RANGIDO;

	/** Quem está à espera da vez para procurar. */
	private static final Deque<GaloDoTelhadoMemoria> FILA = new ArrayDeque<>();

	private GaloDoTelhado() {}

	public static void registrar() {
		BLOCO = ModBlocos.registrar("galo_do_telhado", GaloDoTelhadoBlock::new, GaloDoTelhadoBlock.doMetal().mapColor(MapColor.METAL).sound(SoundType.LANTERN),
				ModBlocos.comDica("galo_do_telhado"));
		MEMORIA = ModBlocos.memoria("galo_do_telhado", GaloDoTelhadoMemoria::new, BLOCO);
		RANGIDO = ModSons.registrar("galo_do_telhado.rangido");
		ServerTickEvents.END_SERVER_TICK.register(s -> procurarUmPouco(System.nanoTime() + (long) (GaloDoTelhadoRegras.N.milissegundosPorTick() * 1e6)));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> FILA.clear());
	}

	/** Os Mestres acampam no mundo de cima; num mundo de um bioma só, todo lado é igual. */
	public static boolean oVentoAjuda(ServerLevel mundo) {
		return mundo.dimension() == Level.OVERWORLD && biomas(mundo).possibleBiomes().size() > 1;
	}

	/** Os Mestres que este jogador ainda não venceu, na ordem do estandarte. */
	static Set<String> faltam(ServerPlayer dono) {
		return Plumas.MESTRES.stream().filter(m -> !Plumas.venceu(dono, m)).collect(Collectors.toCollection(LinkedHashSet::new));
	}

	private static BiomeSource biomas(ServerLevel mundo) {
		return mundo.getChunkSource().getGenerator().getBiomeSource();
	}

	static BuscaDeLugares<Holder<Biome>> busca(ServerLevel mundo, BlockPos daqui, Set<String> mestres) {
		final Map<String, List<String>> lugares = new HashMap<>();
		for (String m : mestres) {
			final Aprendizado.Mestre mestre = Aprendizado.get().mestre(m);
			if (mestre != null)
				lugares.put(m, mestre.biomas());
		}
		return busca(mundo, daqui, 0, GaloDoTelhadoRegras.N.raio(), 0, 0, lugares);
	}

	/**
	 * Uma procura por biomas neste mundo.
	 *
	 * @param desde     a que distância dali ela começa
	 * @param separados o menor espaço entre dois lugares achados
	 * @param folga     até onde o bioma tem de continuar em volta de um lugar achado
	 * @param lugares   os biomas ("bioma" ou "#grupo") de cada um
	 */
	public static BuscaDeLugares<Holder<Biome>> busca(ServerLevel mundo, BlockPos daqui, int desde, int raio, int separados, int folga, Map<String, List<String>> lugares) {
		final BiomeSource biomas = biomas(mundo);
		final Map<String, Set<Holder<Biome>>> quais = new HashMap<>();
		lugares.forEach((quem, l) -> quais.put(quem, biomas.possibleBiomes().stream().filter(b -> Mestres.combina(b, l)).collect(Collectors.toSet())));
		// no alto do céu a resposta é a da superfície: os biomas de caverna só ganham debaixo da terra
		final int y = QuartPos.fromBlock(mundo.getMaxY());
		final Climate.Sampler clima = mundo.getChunkSource().randomState().sampler();
		return new BuscaDeLugares<>(daqui.getX(), daqui.getZ(), desde, raio, separados, folga, quais,
				(x, z) -> biomas.getNoiseBiome(QuartPos.fromBlock(x), y, QuartPos.fromBlock(z), clima));
	}

	static void entrarNaFila(GaloDoTelhadoMemoria galo) {
		FILA.add(galo);
	}

	/** Anda com a procura até esta hora. Um galo por vez, e a cada tick a vez passa: nenhum espera o outro acabar. */
	private static void procurarUmPouco(long ate) {
		while (!FILA.isEmpty()) {
			final GaloDoTelhadoMemoria galo = FILA.poll();
			if (galo.isRemoved() || !galo.procurar(ate))
				continue;
			FILA.add(galo);
			return;
		}
	}

	/** Quanto custa uma procura inteira dali, sem picar: milissegundos, pontos olhados, o lote mais demorado e o que achou. */
	public record Medida(double ms, int pontos, double piorLote, Map<String, BlockPos> achados) {}

	/** Para o teste automático medir. */
	public static Medida testeMedir(ServerLevel mundo, BlockPos daqui, Set<String> mestres) {
		final BuscaDeLugares<Holder<Biome>> b = busca(mundo, daqui, mestres);
		final long comeco = System.nanoTime();
		long pior = 0;
		int pontos = 0;
		while (!b.acabou()) {
			final long lote = System.nanoTime();
			for (int i = 0; i < GaloDoTelhadoMemoria.LOTE && !b.acabou(); i++, pontos++)
				b.andar();
			pior = Math.max(pior, System.nanoTime() - lote);
		}
		return new Medida((System.nanoTime() - comeco) / 1e6, pontos, pior / 1e6, Map.copyOf(b.achados()));
	}
}
