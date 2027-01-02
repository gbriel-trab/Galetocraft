package br.galetocraft.dados;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.galo.Individuo;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;

/**
 * Como cada espécie aprende os golpes (grade oficial v1261 do banco, exportada por
 * {@code ferramentas/exportar_aprendizado.py}): por nível (com o nível de cada golpe) ou em treino com um Mestre
 * Elemental. Cada um dos nove Mestres só ensina golpes do próprio elemento ({@link Mestre#ensina}), e a classe dele diz até que força
 * ({@link #complexidade}). Hereditários não entram no treino.
 */
public final class Aprendizado {
	/** Um golpe da grade de uma espécie. {@code nivel} = 0 nos golpes de Mestre. */
	public record Item(String id, String nome, boolean porMestre, int nivel, Elemento elemento, String categoria, Integer poder,
			Integer energia, String descricao, boolean exclusivo, String efeito, String estado, Double chanceEstado,
			JsonObject efeitoNucleo) {
		/** O mesmo golpe fora da grade de uma espécie. */
		private Item semDono(boolean assinatura) {
			return new Item(id, nome, false, 0, elemento, categoria, poder, energia, descricao, assinatura, efeito, estado, chanceEstado, efeitoNucleo);
		}

		/** Nome na língua de quem lê. */
		public String nome(Lingua l) {
			return Textos.dado(l, "golpe." + id, nome);
		}

		/** O que o golpe faz, na língua de quem lê ("" se ele só causa dano). */
		public String descricao(Lingua l) {
			return Textos.dado(l, "golpe." + id + ".efeito", descricao == null ? "" : Nomes.texto(descricao));
		}
	}

	/**
	 * Um Mestre Elemental (acervo oficial v1.1 + elenco provisório): {@code slug} é o id curto ("braseiro"),
	 * {@code parceiros} os números das espécies do elenco e {@code biomas} onde ele surge (provisório).
	 */
	public record Mestre(String id, String slug, String nome, String titulo, String elemento, String fala, String visual,
			String estrutura, List<String> biomas, List<Integer> parceiros) {
		/** "Braseiro", "Maré"... (o nome sem "Mestre"/"Mestra"). */
		public String curto() {
			return semTitulo(nome);
		}

		/** Nome na língua de quem lê ("Mestre Braseiro"). */
		public String nome(Lingua l) {
			return Textos.dado(l, "mestre." + slug + ".nome", nome);
		}

		/** O nome sem "Mestre", na língua de quem lê ("Braseiro"). */
		public String curto(Lingua l) {
			return semTitulo(nome(l));
		}

		/** "Senhor das Brasas"..., na língua de quem lê. */
		public String titulo(Lingua l) {
			return Textos.dado(l, "mestre." + slug + ".titulo", titulo);
		}

		/** O que ele diz, na língua de quem lê. */
		public String fala(Lingua l) {
			return Textos.dado(l, "mestre." + slug + ".fala", fala);
		}

		/** Este golpe é do elemento dele? O Terreiro ensina o que não tem elemento. */
		public boolean ensina(Item i) {
			return elementoBase() == (i.elemento() == Elemento.NEUTRO ? null : i.elemento());
		}

		private static String semTitulo(String nome) {
			final int i = nome.indexOf(' ');
			return i < 0 ? nome : nome.substring(i + 1);
		}

		/** Elemento do Mestre (null para o Terreiro, de golpes neutros). */
		public Elemento elementoBase() {
			for (Elemento e : Elemento.values())
				if (elemento.startsWith(e.nome) && e != Elemento.NEUTRO)
					return e;
			return null;
		}
	}

	/** Nome de cada classe de Mestre, na ordem da força dos golpes que ensina. */
	public static final String[] CLASSES_MESTRE = { "Instrutor", "Veterano", "Mestre" };

	/** O nome da classe ({@link #CLASSES_MESTRE}) na língua de quem lê. */
	public static String classe(Lingua l, int classe) {
		return Textos.em(l, "classe_mestre." + classe);
	}

	/**
	 * Complexidade da técnica, que decide qual classe de Mestre a ensina (acervo v1.1: Instrutor = baixa, Veterano =
	 * intermediária, Mestre = avançada; decisão do dono 22/11: "muda o poder geral dos golpes que o mestre ensina").
	 * Golpe de dano pelo poder (até 60 / até 90 / acima); golpe sem dano direto pelo custo de fôlego (até 35 / até
	 * 50 / acima). Cada classe ensina a sua faixa e as de baixo. Faixas PROVISÓRIAS, ajustáveis.
	 */
	public static int complexidade(Item i) {
		final boolean dano = i.poder() != null && i.poder() > 0
				&& ("fisico".equals(i.categoria()) || "magico".equals(i.categoria()));
		if (dano)
			return i.poder() <= 60 ? 0 : i.poder() <= 90 ? 1 : 2;
		final int custo = i.energia() == null ? 0 : i.energia();
		return custo <= 35 ? 0 : custo <= 50 ? 1 : 2;
	}

	/** O Mestre pelo id curto ("braseiro"), ou null. */
	public Mestre mestre(String slug) {
		for (Mestre m : mestres)
			if (m.slug().equals(slug))
				return m;
		return null;
	}

	/** O único Mestre que ensina este golpe: o do elemento dele. */
	public Mestre quemEnsina(Item i) {
		for (Mestre m : mestres)
			if (m.ensina(i))
				return m;
		throw new IllegalStateException("Nenhum Mestre ensina " + i.id());
	}

	private static Aprendizado instancia;

	private final Map<Integer, List<Item>> porEspecie = new HashMap<>();
	private final List<Mestre> mestres = new ArrayList<>();

	public static synchronized Aprendizado get() {
		if (instancia == null)
			instancia = new Aprendizado();
		return instancia;
	}

	private Aprendizado() {
		try (InputStream in = Aprendizado.class.getResourceAsStream("/galetocraft_dados/aprendizado.json")) {
			if (in == null)
				return;
			final JsonObject raiz = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (JsonElement e : raiz.getAsJsonArray("mestres")) {
				final JsonObject m = e.getAsJsonObject();
				final List<String> biomas = new ArrayList<>();
				m.getAsJsonArray("biomas").forEach(b -> biomas.add(b.getAsString()));
				final List<Integer> parceiros = new ArrayList<>();
				m.getAsJsonArray("parceiros").forEach(b -> parceiros.add(b.getAsInt()));
				mestres.add(new Mestre(m.get("id").getAsString(), m.get("slug").getAsString(), m.get("nome").getAsString(),
						m.get("titulo").getAsString(), m.get("elemento").getAsString(), m.get("fala").getAsString(),
						m.get("visual").getAsString(), m.get("estrutura").getAsString(), List.copyOf(biomas), List.copyOf(parceiros)));
			}
			for (Map.Entry<String, JsonElement> esp : raiz.getAsJsonObject("especies").entrySet()) {
				final List<Item> lista = new ArrayList<>();
				for (JsonElement e : esp.getValue().getAsJsonArray()) {
					final JsonObject o = e.getAsJsonObject();
					final boolean mestre = "mestre".equals(o.get("metodo").getAsString());
					lista.add(new Item(o.get("id").getAsString(), o.get("nome").getAsString(), mestre,
							mestre || !o.has("nivel") ? 0 : o.get("nivel").getAsInt(), Elemento.deNome(texto(o, "elemento")),
							texto(o, "categoria"), inteiro(o, "poder"), inteiro(o, "energia"), texto(o, "descricao"),
							o.has("exclusivo") && o.get("exclusivo").getAsBoolean(), texto(o, "efeito"), texto(o, "estado"),
							o.has("chance_estado") && !o.get("chance_estado").isJsonNull() ? o.get("chance_estado").getAsDouble() : null,
							o.has("efeito_nucleo") && o.get("efeito_nucleo").isJsonObject() ? o.getAsJsonObject("efeito_nucleo") : new JsonObject()));
				}
				porEspecie.put(Integer.parseInt(esp.getKey()), lista);
			}
		} catch (Exception e) {
			throw new IllegalStateException("Falha ao ler aprendizado.json", e);
		}
	}

	private static String texto(JsonObject o, String chave) {
		return o.has(chave) && !o.get(chave).isJsonNull() ? o.get(chave).getAsString() : null;
	}

	private static Integer inteiro(JsonObject o, String chave) {
		return o.has(chave) && !o.get(chave).isJsonNull() ? o.get(chave).getAsInt() : null;
	}

	/** A espécie tem grade de aprendizado no banco? (hoje: todas as 24; #019–#022 e #024 são provisórias) */
	public boolean temGrade(int especie) {
		return porEspecie.containsKey(especie);
	}

	/** Golpes aprendidos subindo de nível, em ordem de nível. */
	public List<Item> porNivel(int especie) {
		return porEspecie.getOrDefault(especie, List.of()).stream().filter(i -> !i.porMestre())
				.sorted(Comparator.comparingInt(Item::nivel).thenComparing(i -> i.nome())).toList();
	}

	/** Golpes ensinados em treino com Mestre Elemental, em ordem alfabética. */
	public List<Item> porMestre(int especie) {
		return porEspecie.getOrDefault(especie, List.of()).stream().filter(Item::porMestre).sorted(Comparator.comparing(i -> i.nome())).toList();
	}

	/** O que este Mestre ensina a esta espécie, em ordem alfabética. */
	public List<Item> porMestre(int especie, Mestre mestre) {
		return porMestre(especie).stream().filter(mestre::ensina).toList();
	}

	/** Golpes por nível já aprendidos por um galeto da espécie no nível dado (retrodesbloqueio: todos até o nível). */
	public List<Item> aprendidosAte(int especie, int nivel) {
		return porNivel(especie).stream().filter(i -> i.nivel() <= nivel).toList();
	}

	/** Os golpes equipados automaticamente (sem escolha do jogador). */
	public List<Golpe> equipados(int especie, int nivel) {
		return equipados(especie, sabe(especie, nivel, List.of()), List.of());
	}

	/**
	 * Tudo o que um galeto sabe: os golpes de nível até o nível dele e os que aprendeu com Mestres (só os que a
	 * espécie pode aprender em treino).
	 */
	public List<Item> sabe(int especie, int nivel, List<String> deMestre) {
		final List<Item> l = new ArrayList<>(aprendidosAte(especie, nivel));
		for (Item i : porMestre(especie))
			if (deMestre.contains(i.id()))
				l.add(i);
		return l;
	}

	/** Tudo o que este galeto sabe: os golpes de nível, os dos Mestres e o que um compadre ensinou (no fim). */
	public List<Item> sabe(int especie, Individuo ind) {
		final List<Item> l = sabe(especie, ind.nivel(), ind.golpesDeMestre());
		final Item compadre = item(ind.golpeDeCompadre());
		if (compadre != null && l.stream().noneMatch(i -> i.id().equals(compadre.id())))
			l.add(compadre);
		return l;
	}

	private final Map<String, Item> porId = new HashMap<>();

	/**
	 * Um golpe pelo id, sem dono: o que se sabe dele fora da grade de uma espécie (nível 0, não é de Mestre). É exclusivo se
	 * for a assinatura de alguma espécie. Null se não existe.
	 */
	public synchronized Item item(String id) {
		if (porId.isEmpty())
			for (List<Item> grade : porEspecie.values())
				for (Item i : grade)
					porId.merge(i.id(), i.semDono(i.exclusivo()), (a, b) -> a.exclusivo() ? a : b);
		return id == null ? null : porId.get(id);
	}

	/**
	 * Os golpes que este galeto leva para a Rinha: Concentração fixa + os escolhidos na tela de golpes (só os que ele já
	 * aprendeu, na ordem escolhida). Um escolhido que ele não sabe (a ficha mudou, ou ele luta num nível menor que o dele)
	 * não deixa a vaga vazia: entra um do kit automático. Sem escolha válida, o jogo monta um kit que funciona
	 * ({@link #automaticos}). Sem grade no banco, devolve lista vazia (quem chama usa os originais).
	 */
	public List<Golpe> equipados(int especie, Individuo ind) {
		return equipados(especie, sabe(especie, ind), ind.golpesEscolhidos());
	}

	private List<Golpe> equipados(int especie, List<Item> ate, List<String> escolhidos) {
		if (!temGrade(especie))
			return List.of();
		final List<Golpe> escolha = new ArrayList<>();
		for (String id : escolhidos)
			for (Item i : ate)
				if (i.id().equals(id) && !"concentracao".equals(id))
					escolha.add(golpe(especie, i));
		if (!escolha.isEmpty()) {
			final List<Golpe> l = new ArrayList<>();
			for (Item i : ate)
				if ("concentracao".equals(i.id()))
					l.add(golpe(especie, i));
			l.addAll(escolha.subList(0, Math.min(4, escolha.size())));
			l.addAll(reservas(especie, ate, escolhidos, escolha.size()));
			return l;
		}
		final List<Golpe> l = new ArrayList<>();
		for (Item i : ate)
			if ("concentracao".equals(i.id()))
				l.add(golpe(especie, i));
		for (Item i : automaticos(especie, ate.stream().filter(i -> !"concentracao".equals(i.id())).toList()))
			l.add(golpe(especie, i));
		return l;
	}

	/** Quem entra no lugar dos golpes escolhidos que ele não sabe: os do kit automático, ataque antes de suporte e o mais novo antes. */
	private static List<Golpe> reservas(int especie, List<Item> sabe, List<String> escolhidos, int validos) {
		final long faltam = escolhidos.stream().distinct().filter(id -> !"concentracao".equals(id) && sabe.stream().noneMatch(i -> i.id().equals(id))).count();
		if (faltam == 0)
			return List.of();
		final List<Item> kit = new ArrayList<>(automaticos(especie, sabe.stream().filter(i -> !"concentracao".equals(i.id())).toList()));
		kit.removeIf(i -> escolhidos.contains(i.id()));
		Collections.reverse(kit);
		kit.sort(Comparator.comparing(i -> !ataque(i)));
		return kit.stream().limit(Math.clamp(4 - validos, 0, faltam)).map(i -> golpe(especie, i)).toList();
	}

	private static boolean ataque(Item i) {
		return i.poder() != null && i.poder() > 0;
	}

	/** Quantos dos 4 golpes do kit automático são de ataque (o resto é suporte). */
	private static final int ATAQUES_NO_KIT = 3;

	/**
	 * O kit de quem não escolheu golpes: os que o hábito da espécie pede, os ataques mais novos até ter 3 e o suporte mais
	 * novo. Antes eram só os 4 últimos aprendidos, e um Vagaló de nível 50 saía com 3 suportes e um ataque fraco.
	 */
	private static List<Item> automaticos(int especie, List<Item> sabe) {
		final List<Item> kit = new ArrayList<>();
		final Especie e = DadosGaletocraft.get().especie(especie);
		if (e != null && e.habito() != null)
			for (Habito.Regra r : e.habito().regras())
				r.golpes().stream().flatMap(id -> sabe.stream().filter(i -> i.id().equals(id))).findFirst()
						.filter(i -> !kit.contains(i) && kit.size() < 4).ifPresent(kit::add);
		for (int volta = 0; volta < 3; volta++) // ataques até 3, depois suportes, depois o que houver
			for (int k = sabe.size() - 1; k >= 0 && kit.size() < 4; k--) {
				final Item i = sabe.get(k);
				final long ataques = kit.stream().filter(Aprendizado::ataque).count();
				if (!kit.contains(i) && (volta == 2 || (volta == 0 ? ataque(i) && ataques < ATAQUES_NO_KIT : !ataque(i))))
					kit.add(i);
			}
		return sabe.stream().filter(kit::contains).toList(); // na ordem em que aprendeu
	}

	/** O item da grade como {@link Golpe} para a Rinha. */
	public static Golpe golpe(int especie, Item i) {
		return new Golpe(especie, i.porMestre() ? "mestre" : "nivel", i.nivel(), i.id(), i.nome(), i.elemento(), i.categoria(),
				i.poder(), i.energia(), i.efeito(), Nomes.texto(i.descricao()), i.estado(), i.chanceEstado(), i.efeitoNucleo());
	}

	/** Quem aprende um golpe: a espécie (número) e como (nível ou Mestre). */
	public record Ensino(int especie, Item item) {}

	/** Ordem dos elementos na Galolpeteca (sem elemento vai junto com o Neutro, no fim). */
	private static final List<Elemento> ORDEM = List.of(Elemento.FOGO, Elemento.AGUA, Elemento.PLANTA, Elemento.TERRA, Elemento.AR,
			Elemento.ELETRICO, Elemento.GELO, Elemento.ESCURIDAO, Elemento.NEUTRO);

	private static int ordem(Elemento e) {
		final int i = e == null ? -1 : ORDEM.indexOf(e);
		return i < 0 ? ORDEM.size() : i;
	}

	private final Map<Lingua, List<Item>> todos = new EnumMap<>(Lingua.class);

	/**
	 * Todos os golpes do jogo, um por id, por elemento e pelo nome na língua de quem lê (a ordem da Galolpeteca; o número do
	 * golpe é o lugar dele aqui).
	 */
	public synchronized List<Item> todos(Lingua l) {
		return todos.computeIfAbsent(l, lingua -> {
			final Map<String, Item> unicos = new java.util.LinkedHashMap<>();
			porEspecie.keySet().stream().sorted().forEach(n -> porEspecie.get(n).forEach(i -> unicos.putIfAbsent(i.id(), i)));
			return unicos.values().stream()
					.sorted(Comparator.comparingInt((Item i) -> ordem(i.elemento())).thenComparing(i -> i.nome(lingua))).toList();
		});
	}

	/**
	 * Os golpes na ordem em que a tela mostra: os de nível, do mais baixo ao mais alto, e depois os de Mestre; no empate, pelo
	 * nome na língua de quem lê. Só para mostrar: a Rinha usa a ordem de {@link #sabe}, que é a mesma em qualquer língua.
	 */
	public static List<Item> paraLer(List<Item> itens, Lingua l) {
		return itens.stream().sorted(Comparator.comparing(Item::porMestre).thenComparingInt(Item::nivel).thenComparing(i -> i.nome(l))).toList();
	}

	/** As espécies que aprendem o golpe, em ordem de número. */
	public List<Ensino> quemAprende(String id) {
		final List<Ensino> l = new ArrayList<>();
		porEspecie.keySet().stream().sorted().forEach(n -> {
			for (Item i : porEspecie.get(n))
				if (i.id().equals(id)) {
					l.add(new Ensino(n, i));
					break;
				}
		});
		return l;
	}

	public List<Mestre> mestres() {
		return mestres;
	}
}
