package br.galetocraft.chefe;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.itens.Premios;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Os números dos chefões ({@code galetocraft_dados/chefoes.json}) e as contas de quem nasce em cada quadrado do mundo. Vale nos dois lados. */
public record ChefoesRegras(int quadrado, int folga, int longeDoComeco, int conheceA, int voltaEm, int divideA, List<Faixa> ate, List<Grau> graus) {
	public static final ChefoesRegras N = ler();

	/** Até tantos blocos do começo do mundo, as chances de cada grau, em cem. */
	record Faixa(int blocos, int[] chances) {}

	/**
	 * @param itens o que salta do chão: "30 graos"
	 * @param bau   o baú dele: de cada lista sai um prêmio, e a pessoa escolhe um deles. "ovo" = da espécie dele; "3 pluma" = a Pluma Viva dela
	 */
	public record Grau(String id, int nivel, double vigor, float tamanho, float naRinha, List<String> raridades, int xp, List<String> itens, List<List<String>> bau) {
		/** O que salta do chão quando ele cai, em pilhas. */
		public List<ItemStack> pilhas() {
			return this.itens.stream().map(Premios::pilha).toList();
		}
	}

	/** Um chefão: quem ele é e qual dos apelidos da espécie é o dele. */
	public record Chefao(int grau, String especie, int apelido) {}

	private static ChefoesRegras ler() {
		try (InputStream in = ChefoesRegras.class.getResourceAsStream("/galetocraft_dados/chefoes.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			final List<Faixa> ate = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("ate"))
				ate.add(new Faixa(e.getAsJsonObject().get("blocos").getAsInt(), e.getAsJsonObject().getAsJsonArray("graus").asList().stream().mapToInt(JsonElement::getAsInt).toArray()));
			final List<Grau> graus = new ArrayList<>();
			o.getAsJsonObject("graus").entrySet().forEach(e -> {
				final JsonObject g = e.getValue().getAsJsonObject();
				graus.add(new Grau(e.getKey(), g.get("nivel").getAsInt(), g.get("vigor").getAsDouble(), g.get("tamanho").getAsFloat(), g.get("na_rinha").getAsFloat(), textos(g, "raridades"),
						g.get("xp").getAsInt(), textos(g, "itens"),
						g.getAsJsonArray("bau").asList().stream().map(l -> l.getAsJsonArray().asList().stream().map(JsonElement::getAsString).toList()).toList()));
			});
			return new ChefoesRegras(o.get("quadrado").getAsInt(), o.get("folga").getAsInt(), o.get("longe_do_comeco").getAsInt(), o.get("conhece_a").getAsInt(), o.get("volta_em").getAsInt(),
					o.get("divide_a").getAsInt(), List.copyOf(ate), List.copyOf(graus));
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo chefoes.json", e);
		}
	}

	private static List<String> textos(JsonObject o, String chave) {
		return o.getAsJsonArray(chave).asList().stream().map(JsonElement::getAsString).toList();
	}

	/** O sorteio deste quadrado: sempre o mesmo para a mesma semente do mundo e a mesma vez. */
	static RandomSource sorte(long semente, int cx, int cz, int vez) {
		return RandomSource.create(semente ^ Mth.getSeed(cx, 77003, cz) + vez * 341873128712L);
	}

	/** Onde ele mora dentro do quadrado, {x, z}: não muda de uma vez para outra. */
	int[] meio(long semente, int cx, int cz) {
		final RandomSource r = sorte(semente, cx, cz, 0);
		return new int[] { cx * quadrado + folga + r.nextInt(quadrado - 2 * folga), cz * quadrado + folga + r.nextInt(quadrado - 2 * folga) };
	}

	/** O grau de quem mora a tantos blocos do começo do mundo. @param dado de 0 a 99 */
	int grau(double longe, int dado) {
		final int[] chances = ate.stream().filter(f -> longe <= f.blocos()).findFirst().orElse(ate.getLast()).chances();
		int i = 0;
		for (int soma = chances[0]; i < chances.length - 1 && dado >= soma; soma += chances[i])
			i++;
		return i;
	}

	/** Quem é o desta vez, entre os que moram ali. Null = ninguém que sirva: Lenda e primeira forma não viram chefão. */
	@Nullable Chefao quem(Collection<String> moram, double longe, RandomSource r) {
		final int grau = grau(longe, r.nextInt(100));
		final List<String> podem = moram.stream().sorted().filter(id -> {
			final Especie e = DadosGaletocraft.get().especie(id);
			return e != null && !e.primeiraForma() && !Regras.lendario(e.raridade());
		}).toList();
		final List<String> certos = podem.stream().filter(id -> graus.get(grau).raridades().contains(DadosGaletocraft.get().especie(id).raridade())).toList();
		final List<String> daqui = certos.isEmpty() ? podem : certos;
		return daqui.isEmpty() ? null : new Chefao(grau, daqui.get(r.nextInt(daqui.size())), r.nextInt(1000));
	}

	/** O texto do corpo ("chefao:2:taturico:417"), e a volta. */
	static String texto(Chefao c) {
		return Chefoes.TIPO + ":" + c.grau() + ":" + c.especie() + ":" + c.apelido();
	}

	public static @Nullable Chefao de(String quem) {
		final String[] p = quem.split(":");
		return p.length != 4 || !p[0].equals(Chefoes.TIPO) ? null : new Chefao(Mth.clamp(Integer.parseInt(p[1]), 0, N.graus.size() - 1), p[2], Integer.parseInt(p[3]));
	}
}
