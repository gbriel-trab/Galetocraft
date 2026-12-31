package br.galetocraft.dados;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Quanto da XP de uma vitória cada um leva (ideia 15, De grão em grão), lido de resources/galetocraft_dados/xp_bando.json,
 * que é escrito à mão para o dono ajustar. 1,0 = a vitória inteira. Quantas vitórias e capturas isso dá por nível está no
 * BALANCEAMENTO.md (ferramentas/conta_xp.py).
 *
 * @param vitoria         quantas vezes a conta da progressão uma vitória paga
 * @param lutou           quem entrou em campo
 * @param assistiu        o resto do Bando
 * @param capturaNova     capturar uma espécie que ainda não estava no Galetário
 * @param capturaRepetida capturar uma espécie que o jogador já tem
 * @param amigo           o amigo que assiste à Rinha na arquibancada
 * @param servico         cada serviço de quem trabalha, na base ou ao lado da pessoa
 */
public record PartilhaXp(double vitoria, double lutou, double assistiu, double capturaNova, double capturaRepetida, double amigo, double servico) {
	private static final PartilhaXp VALORES = ler();

	public static PartilhaXp get() {
		return VALORES;
	}

	/** Uma fração desta XP: 0 só para quem tem fração 0, senão pelo menos 1. */
	public static long parte(long xp, double fracao) {
		return xp <= 0 || fracao <= 0 ? 0 : Math.max(1, (long) Math.floor(xp * fracao + 1e-9));
	}

	/** O que a captura de um galeto vale, dada a base dela (rinha/XpBando.captura diz qual é). */
	public long captura(long base, boolean especieNova) {
		return parte(base, especieNova ? capturaNova : capturaRepetida);
	}

	private static PartilhaXp ler() {
		try (InputStream in = PartilhaXp.class.getResourceAsStream("/galetocraft_dados/xp_bando.json")) {
			if (in == null)
				throw new IllegalStateException("xp_bando.json ausente");
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			return new PartilhaXp(fracao(o, "vitoria"), fracao(o, "lutou"), fracao(o, "assistiu"), fracao(o, "captura_nova"), fracao(o, "captura_repetida"),
					fracao(o, "amigo"), fracao(o, "servico"));
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo xp_bando.json", e);
		}
	}

	private static double fracao(JsonObject o, String chave) {
		if (!o.has(chave) || o.get(chave).getAsDouble() < 0)
			throw new IllegalStateException("xp_bando.json: \"" + chave + "\" precisa ser um número de 0 para cima");
		return o.get(chave).getAsDouble();
	}
}
