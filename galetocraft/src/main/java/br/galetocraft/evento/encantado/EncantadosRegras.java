package br.galetocraft.evento.encantado;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import com.google.gson.Gson;
import com.google.gson.JsonParser;
import com.google.gson.annotations.SerializedName;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/** Os números dos eventos dos Encantados (galetocraft_dados/encantados.json) e a conta de quem é o próximo. */
public record EncantadosRegras(int primeiro, int entre, int dura, int fica, int de, int ate, @SerializedName("ve_a") int veA, @SerializedName("monta_a") int montaA,
		@SerializedName("comeca_a") int comecaA, @SerializedName("conta_a") int contaA, @SerializedName("nao_repete") int naoRepete, List<Evento> eventos) {
	/** @param hora "dia", "noite" ou "qualquer" @param passos quantos passos a tarefa tem */
	public record Evento(String especie, String prova, String hora, int passos) {
		boolean serve(boolean noite) {
			return hora.equals("qualquer") || hora.equals(noite ? "noite" : "dia");
		}
	}

	/** Quem a pessoa ainda não tem vem três vezes mais. */
	private static final int FALTA = 3;

	public static final EncantadosRegras N = ler();

	private static EncantadosRegras ler() {
		try (InputStream in = EncantadosRegras.class.getResourceAsStream("/galetocraft_dados/encantados.json")) {
			if (in == null)
				throw new IllegalStateException("encantados.json ausente");
			return new Gson().fromJson(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)), EncantadosRegras.class);
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo encantados.json", e);
		}
	}

	/** O evento desta espécie; null = ela não tem. */
	public @Nullable Evento de(String especie) {
		return eventos.stream().filter(e -> e.especie().equals(especie)).findFirst().orElse(null);
	}

	/** Esta espécie só aparece no evento dela (ou como chefe). */
	public static boolean soNoEvento(String especie) {
		final Especie e = DadosGaletocraft.get().especie(especie);
		return e != null && "Mítico".equals(e.raridade());
	}

	/**
	 * De quem é a vez, entre os que têm lugar por perto.
	 *
	 * @param ultimos os que já foram, do mais novo para o mais velho: os primeiros {@link #naoRepete} só voltam se não houver outro
	 * @param tem     a pessoa já tem esta espécie
	 */
	@Nullable Evento daVez(List<Evento> podem, List<String> ultimos, Predicate<String> tem, RandomSource sorte) {
		final List<String> agoraNao = ultimos.subList(0, Math.min(naoRepete, ultimos.size()));
		final List<Evento> novos = podem.stream().filter(e -> !agoraNao.contains(e.especie())).toList(), entre = novos.isEmpty() ? podem : novos;
		int total = 0;
		for (Evento e : entre)
			total += tem.test(e.especie()) ? 1 : FALTA;
		int alvo = total == 0 ? 0 : sorte.nextInt(total);
		for (Evento e : entre)
			if ((alvo -= tem.test(e.especie()) ? 1 : FALTA) < 0)
				return e;
		return null;
	}
}
