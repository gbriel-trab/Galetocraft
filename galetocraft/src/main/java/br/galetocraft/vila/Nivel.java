package br.galetocraft.vila;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.WeakHashMap;

import org.jspecify.annotations.Nullable;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.mixin.SinglePoolElementAcesso;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * A altura de uma rua de vila, passo a passo, contada da ponta de onde ela sai. De lado a lado a rua é plana; ao longo dela, sobe ou desce
 * um bloco de cada vez. Ela parte da altura da praça e vai ao encontro do morro: onde ele é íngreme demais, entra nele ou passa por cima.
 *
 * Tudo sai do desenho do terreno, o mesmo que o Minecraft consulta para escolher o lugar da construção, e nunca dos blocos: assim a casa,
 * que é posta antes de haver bloco, e a rua, que é escrita um pedaço de mundo por vez, concordam sempre.
 */
public final class Nivel {
	/** De lado a lado, contando os canteiros. */
	static final int LARGURA = 9;
	/** Quantos passos além do fim a rua olha, para começar a subir antes do barranco. */
	static final int ADIANTE = 12;
	/** Enquanto o corte e o aterro não passam disto, a rua prefere a subida mansa: um degrau a cada dois passos. */
	private static final int CORTE = 3;
	/** A rua só ganha um degrau quando o morro se afasta mais que isto, e só desfaz o que subiu quando ele se afasta de verdade. */
	private static final double TEIMA = .75, VOLTA = 1.6;
	/** De quantos em quantos passos o morro fica sabendo que ali passa uma rua, e se ajeita. */
	private static final int AVISO = 4;
	/** Quantas ruas de cada mundo ficam na lembrança: a maior cidade tem oito. */
	private static final int LEMBRADAS = 256;

	private record Rua(BlockPos canto, Rotation giro, int comprido) {}

	/**
	 * As últimas ruas medidas. Cada pedaço de mundo por onde a rua passa pergunta a altura dela de novo, e a conta consulta o desenho do
	 * terreno em todos os passos: sem a lembrança, a mesma rua seria medida até oito vezes enquanto a cidade nasce.
	 */
	private static final Map<RandomState, Map<Rua, int[]>> MEDIDAS = Collections.synchronizedMap(new WeakHashMap<>());

	private Nivel() {}

	/**
	 * @param partida o primeiro bloco livre em cima da rua, no passo 0
	 * @param chao    o primeiro bloco livre do terreno em cada passo, e nos ADIANTE passos depois do fim
	 * @param mar     a rua que começa acima disto nunca desce disto: é a altura em que ela passa rente à água
	 * @return o primeiro bloco livre em cima da rua em cada passo
	 */
	static int[] passos(int partida, int[] chao, int comprido, int mar) {
		final int[] mansa = seguir(partida, chao, comprido, mar, .5);
		for (int t = 0; t < comprido; t++)
			if (Math.abs(mansa[t] - chao[t]) > CORTE)
				return seguir(partida, chao, comprido, mar, 1);
		return mansa;
	}

	/** O meio do caminho entre a rua que só corta o morro e a que só passa por cima dele, com a mesma rampa. */
	private static int[] seguir(int partida, int[] chao, int comprido, int mar, double rampa) {
		final int[] r = new int[comprido];
		int y = partida, ultimo = 0;
		for (int t = 0; t < comprido; t++) {
			double corta = Double.MAX_VALUE, aterra = -Double.MAX_VALUE;
			for (int u = 0; u < chao.length; u++) {
				final double sobe = rampa * Math.abs(t - u);
				corta = Math.min(corta, chao[u] + sobe);
				aterra = Math.max(aterra, chao[u] - sobe);
			}
			final double alvo = Math.max(Math.clamp((corta + aterra) / 2, partida - rampa * t, partida + rampa * t), Math.min(mar, partida));
			final int para = alvo > y ? 1 : -1;
			if (Math.abs(alvo - y) > (para == -ultimo ? VOLTA : TEIMA)) {
				y += para;
				ultimo = para;
			}
			r[t] = y;
		}
		return r;
	}

	/** O lugar no mundo do passo t da rua, na altura do canto dela. coluna: de 0 a 8, com a pista de 2 a 6. */
	static BlockPos lugar(BlockPos canto, Rotation giro, int comprido, int coluna, int t) {
		return StructureTemplate.transform(new BlockPos(coluna, 0, comprido - 1 - t), Mirror.NONE, giro, BlockPos.ZERO).offset(canto);
	}

	/** Em que passo da rua fica este lugar. */
	static int passo(BlockPos canto, Rotation giro, int comprido, int x, int z) {
		final Rotation volta = switch (giro) {
			case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
			case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
			default -> giro;
		};
		return comprido - 1 - StructureTemplate.transform(new BlockPos(x - canto.getX(), 0, z - canto.getZ()), Mirror.NONE, volta, BlockPos.ZERO).getZ();
	}

	/** A altura da rua que começa neste canto. Quem recebe só lê. */
	static int[] daRua(BlockPos canto, Rotation giro, int comprido, ChunkGenerator terreno, LevelHeightAccessor alturas, RandomState sorte) {
		final Map<Rua, int[]> deste = MEDIDAS.computeIfAbsent(sorte, s -> Collections.synchronizedMap(new LinkedHashMap<>(16, .75F, true) {
			@Override
			protected boolean removeEldestEntry(Map.Entry<Rua, int[]> antiga) {
				return size() > LEMBRADAS;
			}
		}));
		final Rua esta = new Rua(canto.immutable(), giro, comprido);
		int[] passos = deste.get(esta);
		if (passos == null) {
			// a conta fica fora da tranca: dois pedaços de mundo que nascem juntos no máximo a fazem duas vezes, e dá o mesmo
			passos = contar(esta.canto, giro, comprido, terreno, alturas, sorte);
			deste.put(esta, passos);
		}
		return passos;
	}

	/** A conta de verdade, sem a lembrança. */
	static int[] contar(BlockPos canto, Rotation giro, int comprido, ChunkGenerator terreno, LevelHeightAccessor alturas, RandomState sorte) {
		final int[] chao = new int[comprido + ADIANTE];
		for (int t = 0; t < chao.length; t++) {
			final BlockPos p = lugar(canto, giro, comprido, LARGURA / 2, t);
			chao[t] = terreno.getFirstFreeHeight(p.getX(), p.getZ(), Heightmap.Types.WORLD_SURFACE_WG, alturas, sorte);
		}
		return passos(canto.getY() + 1, chao, comprido, terreno.getSeaLevel());
	}

	// ------------------------------------------------------------------ enquanto o Minecraft encaixa as peças
	private static boolean nossa(StructurePoolElement e) {
		return e instanceof SinglePoolElementAcesso s && s.galetocraft$planta().left().filter(i -> i.getNamespace().equals(GaletocraftMod.MOD_ID) && i.getPath().startsWith("vila/")).isPresent();
	}

	static boolean ehRua(PoolElementStructurePiece peca) {
		return peca.getElement().getProjection() == StructureTemplatePool.Projection.TERRAIN_MATCHING && nossa(peca.getElement());
	}

	/** Esta peça é a praça ou um lote de vila nossa, que fica inteiro numa altura só? */
	static boolean ehLote(PoolElementStructurePiece peca) {
		return peca.getElement().getProjection() == StructureTemplatePool.Projection.RIGID && nossa(peca.getElement());
	}

	/** A altura do bloco em que se pisa num lote. */
	static int chao(PoolElementStructurePiece lote) {
		return lote.getBoundingBox().minY() + camadaDoChao(planta(lote));
	}

	/** Em que camada da planta se pisa: na primeira da praça, na quarta dos lotes, que trazem três de alicerce, e na de baixo da banca, que não traz chão nenhum. */
	static int camadaDoChao(String planta) {
		return planta.contains("/banca/") ? -1 : planta.contains("/praca") ? 0 : 3;
	}

	/** O caminho da planta de uma peça nossa: vila/praia/casa/2/barco_0d. */
	static String planta(PoolElementStructurePiece peca) {
		return ((SinglePoolElementAcesso) peca.getElement()).galetocraft$planta().left().orElseThrow().getPath();
	}

	/** A altura da rua que esta peça é (e o morro em volta já se ajeita a ela), ou nulo se ela não é rua nossa. */
	public static int @Nullable [] medir(PoolElementStructurePiece peca, StructureTemplateManager plantas, ChunkGenerator terreno, LevelHeightAccessor alturas, RandomState sorte) {
		if (!ehRua(peca))
			return null;
		final int comprido = peca.getElement().getSize(plantas, Rotation.NONE).getZ();
		final int[] r = daRua(peca.getPosition(), peca.getRotation(), comprido, terreno, alturas, sorte);
		for (int t = AVISO / 2; t < comprido; t += AVISO) {
			final BlockPos p = lugar(peca.getPosition(), peca.getRotation(), comprido, LARGURA / 2, t);
			peca.addJunction(new JigsawJunction(p.getX(), r[t], p.getZ(), 0, StructureTemplatePool.Projection.TERRAIN_MATCHING));
		}
		return r;
	}

	/** O primeiro bloco livre na saída desta peça que fica aqui: a casa nasce na altura em que a rua passa, e a rua, na altura da praça. */
	public static OptionalInt naSaida(PoolElementStructurePiece peca, int @Nullable [] rua, StructureTemplateManager plantas, int x, int z) {
		if (rua != null)
			return OptionalInt.of(rua[Math.clamp(passo(peca.getPosition(), peca.getRotation(), rua.length, x, z), 0, rua.length - 1)]);
		if (nossa(peca.getElement()))
			for (var j : peca.getElement().getShuffledJigsawBlocks(plantas, peca.getPosition(), peca.getRotation(), RandomSource.create(0)))
				if (j.info().pos().getX() == x && j.info().pos().getZ() == z)
					return OptionalInt.of(j.info().pos().getY());
		return OptionalInt.empty();
	}
}
