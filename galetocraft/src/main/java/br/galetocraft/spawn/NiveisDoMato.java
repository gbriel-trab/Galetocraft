package br.galetocraft.spawn;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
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

	/** O nível de um galeto desta espécie que acaba de aparecer no mundo. */
	public static int sortear(Especie especie, RandomSource rnd) {
		if (lenda(especie))
			return LENDA;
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
		return lenda(especie) ? noMundo(especie, nivel) : Math.max(nivel, Math.min(TETO, nivel + 1));
	}

	/** O nível de um galeto do mato lido do mundo salvo: a Lenda de uma versão antiga sobe para o nível de agora. */
	public static int noMundo(Especie especie, int nivel) {
		return lenda(especie) ? Math.max(nivel, LENDA) : nivel;
	}

	private static boolean lenda(Especie especie) {
		return especie != null && Regras.lendario(especie.raridade());
	}
}
