package br.galetocraft.rinha;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.dados.Suportes;

/**
 * Como o jogo comanda o lado de lá numa Rinha marcada. Os hábitos da espécie valem para todos; daqui sai o quanto o treinador
 * ajuda (ou atrapalha).
 *
 * @param suporte   chance de lembrar de um golpe de suporte que ainda não está valendo
 * @param trocas    quantas vezes, por Rinha, ele tira de campo um galeto em desvantagem de elemento
 * @param esperteza chance de fazer a conta e dar o golpe de mais dano (ou o mais barato que já derruba)
 * @param naoPerdoa se um golpe dele já derruba, é esse que ele dá, sempre
 */
public record Comandante(double suporte, int trocas, double esperteza, boolean naoPerdoa) {
	/** O jeito dos Mestres com quem está começando ({@link #comPlumas}), de quem lança o desafio e do espantalho. */
	public static final Comandante MESTRE = new Comandante(0.3, Rinha.TROCAS_DO_MESTRE, 0);
	/** Na Noite dos Mestres, a prova final, o Mestre não deixa passar. */
	public static final Comandante DA_NOITE = new Comandante(0.3, Rinha.TROCAS_DO_MESTRE, 0, true);

	private static final int A_CADA_PLUMAS;
	private static final double[] ESPERTEZA;

	static {
		try (InputStream in = Comandante.class.getResourceAsStream("/galetocraft_dados/comandantes.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			A_CADA_PLUMAS = o.get("a_cada_plumas").getAsInt();
			ESPERTEZA = o.getAsJsonArray("esperteza").asList().stream().mapToDouble(JsonElement::getAsDouble).toArray();
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo comandantes.json", e);
		}
	}

	/** O jeito dos Mestres e dos galistas contra quem já tem tantas Plumas: quanto mais delas, mais eles pensam antes de escolher o golpe. */
	public static Comandante comPlumas(int plumas) {
		return new Comandante(MESTRE.suporte, MESTRE.trocas, ESPERTEZA[Math.min(ESPERTEZA.length - 1, plumas / A_CADA_PLUMAS)]);
	}

	public Comandante(double suporte, int trocas, double esperteza) {
		this(suporte, trocas, esperteza, false);
	}

	/** Dano esperado do golpe agora, com as regras que mais pesam (condições, clima, acertos, bônus). */
	static double dano(Rinha r, Combatente atk, Combatente def, Golpe cartao) {
		if (!Rinha.ofensivo(cartao))
			return 0;
		final Golpe g = Novatos.comoSai(cartao, atk, def);
		final JsonObject regras = Suportes.get().ataque(g.id());
		final boolean fisico = "fisico".equals(g.categoria());
		final boolean atravessa = regras != null && regras.has("ignora_protecao") || MotorSuporte.valeSe(regras, "ignora_protecao_se", atk, def, r.campo);
		// como na hora do golpe, com o fôlego já pago: há golpe que olha o que sobrou, o do outro ou o que acabou de gastar
		final int gastoAntes = atk.folegoGasto;
		atk.folegoGasto = atk.custo(g);
		atk.energia -= atk.folegoGasto;
		atk.folegoCheio = atk.energia + atk.folegoGasto >= Regras.ENERGIA_MAX;
		final int a = atk.atrEfetivo(Agrados.forca(atk, Rinha.atributoDoGolpe(regras, fisico)));
		final int df = def.atrEfetivo(Atributo.DEFESA_FISICA, atravessa), dm = def.atrEfetivo(Atributo.DEFESA_MAGICA, atravessa);
		double d = regras != null && regras.has("defesa_fraca") ? Math.min(df, dm) : fisico ? df : dm;
		if (regras != null && regras.has("ignora_defesa_se")) {
			final JsonObject i = regras.getAsJsonObject("ignora_defesa_se");
			if (!i.has("se") || MotorSuporte.condicao(i.getAsJsonObject("se"), atk, def, r.campo))
				d *= 1 - i.get("fracao").getAsDouble();
		}
		final DadosGaletocraft dados = DadosGaletocraft.get();
		final double eficacia = Agrados.elemento(Regras.multiplicadorElemental(dados, g.elemento(), def.especie), atk, def);
		double v = Regras.danoElemental(Regras.danoBasico(MotorSuporte.poder(g, atk), a, (int) d,
				Regras.fatorNivel(dados, atk.individuo.nivel())), eficacia);
		v *= 1 + r.campo.bonusDano(g.elemento());
		v *= 1 + (MotorSuporte.danoExtra(g, atk, def, r.campo) + Novatos.extra(g, atk, r.time(atk))) / 100.0;
		if (regras != null && regras.has("vigor_perdido"))
			v *= 1 + regras.get("vigor_perdido").getAsDouble() / 100 * (1 - atk.hp / (double) atk.hpMax);
		v *= (1 + atk.danoCausado(fisico) / 100.0) * (1 + def.danoRecebido(fisico, atravessa) / 100.0);
		if ("Queimadura".equals(atk.estado))
			v *= 1 - Regras.QUEIMADURA_DANO;
		if (def.resguardado)
			v *= 1 - Regras.RESGUARDO;
		if (atk.eclipse > 0)
			v *= 2;
		if (fisico && atk.asa)
			v *= 1 + Novatos.ASA;
		v *= Novatos.chega(g, def) * Especiais.desvio(def, eficacia, r.campo) * Agrados.espera(atk, def);
		double acertos = 1;
		if (regras != null && regras.has("sequencia")) {
			acertos = 0;
			double p = 1;
			for (JsonElement s : regras.getAsJsonArray("sequencia"))
				acertos += p *= Agrados.sorte(atk, s.getAsDouble());
		} else if (regras != null && regras.has("acertos"))
			acertos = 1 + (regras.get("acertos").getAsInt() - 1) * (regras.has("fracao_segundo") ? regras.get("fracao_segundo").getAsDouble() : 1);
		else if (regras != null && regras.has("acertos_se")
				&& MotorSuporte.condicao(regras.getAsJsonObject("acertos_se").getAsJsonObject("se"), atk, def, r.campo))
			acertos = 1 + (regras.getAsJsonObject("acertos_se").has("fracao_segundo") ? regras.getAsJsonObject("acertos_se").get("fracao_segundo").getAsDouble() : 1);
		else if (MotorSuporte.valeSe(regras, "segundo_se", atk, def, r.campo))
			acertos = 1 + Regras.FRACAO_SEGUNDO_GOLPE;
		atk.energia += atk.folegoGasto;
		atk.folegoGasto = gastoAntes;
		return v * acertos;
	}

	/** O golpe de mais dano que dá para pagar; se algum já derruba, o mais barato deles. Sem fôlego, Concentração. */
	static Golpe melhor(Rinha r, Combatente atk, Combatente def) {
		Golpe m = null, conc = null;
		double mv = 0;
		for (Golpe g : atk.golpes) {
			if (Combatente.concentracao(g))
				conc = g;
			if (!Rinha.ofensivo(g) || !atk.podeUsar(g) || r.motivo(g, atk) != null)
				continue;
			final double v = dano(r, atk, def, g);
			final boolean derruba = v >= def.hp, mDerruba = m != null && mv >= def.hp;
			if (m == null || derruba && (!mDerruba || custo(g) < custo(m)) || !derruba && !mDerruba && v > mv) {
				m = g;
				mv = v;
			}
		}
		return m != null ? m : conc;
	}

	private static int custo(Golpe g) {
		return g.energia() == null ? 0 : g.energia();
	}
}
