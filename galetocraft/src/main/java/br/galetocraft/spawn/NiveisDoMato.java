package br.galetocraft.spawn;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.Papel;
import br.galetocraft.evolucao.Evolucao;
import net.minecraft.util.RandomSource;

/**
 * O nível de quem nasce solto no mundo: sorteado, sem olhar jogador nenhum, e quanto mais alto, mais raro. A Lenda é sempre
 * do mesmo nível, acima de todos. Os números estão em {@code galetocraft_dados/niveis_do_mato.json}.
 */
public final class NiveisDoMato {
	/** Níveis de {@code de} a {@code ate}, todos com a mesma chance; {@code chance} é o peso da faixa. */
	public record Faixa(int de, int ate, double chance) {}

	public static final List<Faixa> FAIXAS;
	/** O nível mais alto do mato, fora a Lenda, e o nível de toda Lenda. */
	public static final int TETO, LENDA;

	static {
		try (InputStream in = NiveisDoMato.class.getResourceAsStream("/galetocraft_dados/niveis_do_mato.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			final List<Faixa> l = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("faixas")) {
				final JsonObject f = e.getAsJsonObject();
				l.add(new Faixa(f.get("de").getAsInt(), f.get("ate").getAsInt(), f.get("chance").getAsDouble()));
			}
			FAIXAS = List.copyOf(l);
			TETO = l.getLast().ate();
			LENDA = o.get("lenda").getAsInt();
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo niveis_do_mato.json", e);
		}
	}

	private NiveisDoMato() {}

	/** Perto de onde o mundo começa, só gente mansa: até tantos blocos dali, o nível mais alto é {@link #MANSO}... */
	private static final int COMECO = 160, MANSO = 8;
	/** ... e daí em diante cabe um nível a mais a cada tantos blocos, até o {@link #TETO}. */
	private static final int POR_NIVEL = 20;

	/** O nível mais alto que se encontra a esta distância do começo do mundo: quem acabou de chegar não dá de cara com um nível 50. */
	public static int tetoA(double distancia) {
		return (int) Math.clamp(MANSO + (distancia - COMECO) / POR_NIVEL, MANSO, TETO);
	}

	/** O nível mais alto daqui: no Nether, no Fim e no fundo da terra não há lugar manso. */
	public static int tetoDe(net.minecraft.world.level.LevelReader mundo, net.minecraft.core.BlockPos onde) {
		if (!(mundo instanceof net.minecraft.server.level.ServerLevel s) || s.dimension() != net.minecraft.world.level.Level.OVERWORLD || fundo(s, onde))
			return TETO;
		final net.minecraft.core.BlockPos comeco = s.getRespawnData().pos();
		return tetoA(Math.hypot(onde.getX() - comeco.getX(), onde.getZ() - comeco.getZ()));
	}

	/** No fundo da terra: bem abaixo do chão dali. */
	private static boolean fundo(net.minecraft.server.level.ServerLevel mundo, net.minecraft.core.BlockPos onde) {
		return mundo.hasChunkAt(onde) && onde.getY() < mundo.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, onde.getX(), onde.getZ()) - 24;
	}

	/** O nível de um galeto desta espécie que acaba de aparecer num lugar em que ninguém passa do nível {@code teto}. */
	public static int sortear(Especie especie, RandomSource rnd, int teto) {
		if (lenda(especie) || teto >= TETO)
			return sortear(especie, rnd);
		// a adulta das que evoluem não existe abaixo do nível de evoluir: perto do começo, ela é o mais forte que há
		if (especie != null && DadosGaletocraft.get().primeiraFormaDe(especie) != especie)
			return doMato(rnd, Evolucao.NIVEL, Math.max(Evolucao.NIVEL, teto));
		return doMato(rnd, 1, especie != null && especie.primeiraForma() ? Math.min(teto, Evolucao.NIVEL - 1) : teto);
	}

	/** O nível de um galeto desta espécie que acaba de aparecer no mundo. */
	public static int sortear(Especie especie, RandomSource rnd) {
		if (lenda(especie))
			return LENDA;
		// a primeira forma que chega ao nível de evoluir já evoluiu, e a adulta dela não anda por aí antes disso
		if (especie != null && DadosGaletocraft.get().primeiraFormaDe(especie) != especie)
			return doMato(rnd, Evolucao.NIVEL, TETO);
		return especie != null && especie.primeiraForma() ? doMato(rnd, 1, Evolucao.NIVEL - 1) : doMato(rnd);
	}

	private static int doMato(RandomSource rnd, int de, int ate) {
		int n = doMato(rnd);
		for (int i = 0; i < 40 && (n < de || n > ate); i++)
			n = doMato(rnd);
		return Math.clamp(n, de, ate);
	}

	private static int doMato(RandomSource rnd) {
		double r = rnd.nextDouble() * FAIXAS.stream().mapToDouble(Faixa::chance).sum();
		for (Faixa f : FAIXAS) {
			r -= f.chance();
			if (r < 0)
				return f.de() + rnd.nextInt(f.ate() - f.de() + 1);
		}
		return FAIXAS.getFirst().de();
	}

	/** O nível do rival depois de vencer: um a mais, até o teto do mato. Quem já está acima dele (mundo antigo) não desce. */
	public static int depoisDeVencer(Especie especie, int nivel) {
		return lenda(especie) ? Math.max(nivel, LENDA) : Math.max(nivel, Math.min(TETO, nivel + 1));
	}

	/**
	 * O nível de um galeto lido do mundo salvo, talvez por uma versão em que o mato acompanhava o Bando: a Lenda sobe para o
	 * nível de agora, e quem anda solto acima do teto desce até ele. O rival já lutou com alguém, e quem está de partida pode
	 * ter sido solto pelo dono: esses ficam como estão.
	 */
	public static int noMundo(Especie especie, int nivel, Papel papel) {
		if (lenda(especie))
			return Math.max(nivel, LENDA);
		return papel == Papel.MATO || papel == Papel.REDUTO ? Math.min(nivel, TETO) : nivel;
	}

	private static boolean lenda(Especie especie) {
		return especie != null && Regras.lendario(especie.raridade());
	}
}
