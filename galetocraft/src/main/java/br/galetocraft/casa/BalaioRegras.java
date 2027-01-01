package br.galetocraft.casa;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
import br.galetocraft.galo.Individuo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Que presente cada galeto deixa no balaio (galetocraft_dados/balaio.json): o elemento diz o que é e o degrau, de 1 a 5, diz
 * quanto vale. A raridade dá o degrau de partida e o Sangue bom sobe até dois.
 */
public final class BalaioRegras {
	public static final int DEGRAUS = 5;

	/** Um presente possível. O item só vira {@link ItemStack} na hora de usar. */
	record Opcao(Item item, int quantos) {
		ItemStack pilha() {
			return new ItemStack(item, quantos);
		}
	}

	private record Dados(Map<String, Integer> raridades, List<Integer> sangue, Map<Elemento, List<List<Opcao>>> presentes) {}

	private static final Dados D = ler();

	private BalaioRegras() {}

	/** Lê a tabela já na abertura do jogo: um nome de item errado aparece ali, e não no meio da partida. */
	static void carregar() {}

	private static Dados ler() {
		try (InputStream in = BalaioRegras.class.getResourceAsStream("/galetocraft_dados/balaio.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			final Map<String, Integer> raridades = new LinkedHashMap<>();
			o.getAsJsonObject("degrau_da_raridade").entrySet().forEach(e -> raridades.put(e.getKey(), e.getValue().getAsInt()));
			final Map<Elemento, List<List<Opcao>>> presentes = new EnumMap<>(Elemento.class);
			for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("presentes").entrySet()) {
				final List<List<Opcao>> degraus = new ArrayList<>();
				for (JsonElement d : e.getValue().getAsJsonArray())
					degraus.add(d.getAsJsonArray().asList().stream().map(p -> opcao(p.getAsString())).toList());
				if (Elemento.deNome(e.getKey()) == null || degraus.size() != DEGRAUS || degraus.stream().anyMatch(List::isEmpty))
					throw new IllegalArgumentException("\"" + e.getKey() + "\" precisa ser um elemento com " + DEGRAUS + " degraus cheios");
				presentes.put(Elemento.deNome(e.getKey()), List.copyOf(degraus));
			}
			return new Dados(raridades, o.getAsJsonArray("sangue_sobe").asList().stream().map(JsonElement::getAsInt).toList(), presentes);
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo balaio.json", e);
		}
	}

	/** "4 coal" */
	private static Opcao opcao(String texto) {
		final String[] p = texto.trim().split(" ");
		return new Opcao(BuiltInRegistries.ITEM.getOptional(Identifier.parse(p[1]))
				.orElseThrow(() -> new IllegalArgumentException("não existe o item \"" + p[1] + "\"")), Integer.parseInt(p[0]));
	}

	/** O degrau de partida da raridade (como está no banco: "Comum", "Lendário Original"...). */
	public static int daRaridade(String raridade) {
		final String nome = Nomes.raridade(raridade);
		return D.raridades().entrySet().stream().filter(e -> nome.startsWith(e.getKey())).mapToInt(Map.Entry::getValue).findFirst().orElse(1);
	}

	/** Quantos degraus esta soma de Sangue sobe. */
	public static int doSangue(int sangue) {
		return (int) D.sangue().stream().filter(s -> sangue >= s).count();
	}

	/** A menor soma de Sangue que já sobe um degrau. */
	public static int sangueQueSobe() {
		return D.sangue().get(0);
	}

	public static int degrau(String raridade, int sangue) {
		return Math.min(DEGRAUS, daRaridade(raridade) + doSangue(sangue));
	}

	/** @param capricho quantos degraus acima do normal (o dom de um recanto) */
	static int degrau(String raridade, int sangue, int capricho) {
		return Math.min(DEGRAUS, degrau(raridade, sangue) + capricho);
	}

	/** A soma dos seis Sangues, a mesma que o Plantel mostra. */
	public static int sangue(Individuo i) {
		int soma = 0;
		for (Atributo a : Atributo.values())
			soma += i.sangue(a);
		return soma;
	}

	/** O que cada elemento desta espécie pode trazer neste degrau. */
	static List<List<Opcao>> porElemento(Especie e, int degrau) {
		return e.elementos().stream().filter(D.presentes()::containsKey).map(x -> D.presentes().get(x).get(degrau - 1)).toList();
	}

	/** Tudo o que este galeto pode trazer hoje, para mostrar na tela do poleiro. */
	public static List<ItemStack> possiveis(Especie e, Individuo i) {
		return porElemento(e, degrau(e.raridade(), sangue(i))).stream().flatMap(List::stream).map(Opcao::pilha).toList();
	}

	/** Sorteia o presente do dia: primeiro por qual dos elementos, depois qual presente. */
	static ItemStack sortear(Especie e, Individuo i, RandomSource sorte, int capricho) {
		final List<List<Opcao>> l = porElemento(e, degrau(e.raridade(), sangue(i), capricho));
		if (l.isEmpty())
			return ItemStack.EMPTY;
		final List<Opcao> doElemento = l.get(sorte.nextInt(l.size()));
		return doElemento.get(sorte.nextInt(doElemento.size())).pilha();
	}
}
