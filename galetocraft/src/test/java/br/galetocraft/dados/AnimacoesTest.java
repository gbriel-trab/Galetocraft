package br.galetocraft.dados;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Talento;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

/** Os clipes que o ateliê faz para toda espécie: o fim da Rinha (ideia 14), a dança, o voo curto, os gestos do trabalho e o sono. */
class AnimacoesTest {
	/** Tocam sem parar, e por isso a volta fecha sem salto. */
	private static final List<String> LACOS = List.of("idle", "solo", "virar", "walk", "trote", "corrida", "briga", "dormir", "deitado", "voo", "esvoacar", "nado", "dancar", "dancar_par");
	/** Somam por cima do que ele estiver fazendo: começam e acabam sem mexer em nada. */
	private static final List<String> SOMADOS = List.of("cantar", "olhar", "bocejar", "nota", "desafina", "dor_somado", "ataque_somado");

	private static JsonObject ler(String recurso) throws IOException {
		try (InputStream in = AnimacoesTest.class.getResourceAsStream("/assets/galetocraft/geckolib/" + recurso)) {
			assertNotNull(in, recurso);
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}

	/** Todos os clipes da espécie, pelo nome curto ("golpe_bico"). */
	private static Map<String, JsonObject> clipes(String especie) throws IOException {
		final Map<String, JsonObject> r = new TreeMap<>();
		ler("animations/entity/" + especie + ".animation.json").getAsJsonObject("animations").entrySet()
				.forEach(e -> r.put(e.getKey().substring(("animation." + especie + ".").length()), e.getValue().getAsJsonObject()));
		return r;
	}

	/** Todo galeto pisca de verdade: o clipe mexe numa pálpebra que existe. Só o Alectarion não, que tem um véu de penas no lugar dos olhos. */
	@Test
	void todosPiscam() throws IOException {
		final Set<String> parados = new TreeSet<>();
		for (Especie e : DadosGaletocraft.get().especies()) {
			final Set<String> mexe = clipes(e.id()).get("piscar").getAsJsonObject("bones").keySet(), ossos = new TreeSet<>();
			ler("models/entity/" + e.id() + ".geo.json").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones").forEach(o -> ossos.add(o.getAsJsonObject().get("name").getAsString()));
			assertTrue(ossos.containsAll(mexe), e.id() + ": " + mexe);
			if (mexe.isEmpty())
				parados.add(e.id());
		}
		assertEquals(Set.of("alectarion"), parados);
	}

	/** A altura do modelo, na mesma medida das posições dos clipes. */
	private static double altura(String especie) throws IOException {
		double alto = 0;
		for (JsonElement osso : ler("models/entity/" + especie + ".geo.json").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones"))
			if (osso.getAsJsonObject().has("cubes"))
				for (JsonElement c : osso.getAsJsonObject().getAsJsonArray("cubes"))
					alto = Math.max(alto, c.getAsJsonObject().getAsJsonArray("origin").get(1).getAsDouble() + c.getAsJsonObject().getAsJsonArray("size").get(1).getAsDouble());
		return alto;
	}

	/** A pose de uma peça num canal, na primeira ou na última chave do clipe; sem o canal, a peça está parada no lugar. */
	private static double[] pose(JsonObject clipe, String peca, String canal, boolean noFim) {
		final JsonObject ossos = clipe.getAsJsonObject("bones");
		if (!ossos.has(peca) || !ossos.getAsJsonObject(peca).has(canal))
			return canal.equals("scale") ? new double[] { 1, 1, 1 } : new double[3];
		if (ossos.getAsJsonObject(peca).get(canal) instanceof JsonArray parada)
			return new double[] { parada.get(0).getAsDouble(), parada.get(1).getAsDouble(), parada.get(2).getAsDouble() };
		final JsonObject chaves = ossos.getAsJsonObject(peca).getAsJsonObject(canal);
		final Comparator<String> tempo = Comparator.comparingDouble(Double::parseDouble);
		final JsonElement chave = chaves.get((noFim ? chaves.keySet().stream().max(tempo) : chaves.keySet().stream().min(tempo)).orElseThrow());
		final JsonArray v = valor(chave);
		return new double[] { v.get(0).getAsDouble(), v.get(1).getAsDouble(), v.get(2).getAsDouble() };
	}

	/** O giro de montagem de cada peça do modelo: o clipe soma nele. */
	private static Map<String, double[]> montagem(String especie) throws IOException {
		final Map<String, double[]> r = new TreeMap<>();
		for (JsonElement e : ler("models/entity/" + especie + ".geo.json").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones")) {
			final JsonArray v = e.getAsJsonObject().getAsJsonArray("rotation");
			r.put(e.getAsJsonObject().get("name").getAsString(), v == null ? new double[3] : new double[] { v.get(0).getAsDouble(), v.get(1).getAsDouble(), v.get(2).getAsDouble() });
		}
		return r;
	}

	/** Quantos graus separam duas poses de uma peça. Os três ângulos podem ser outros e o giro ser o mesmo; por isso não se compara número com número. */
	private static double graus(double[] montada, double[] a, double[] b) {
		final Quaterniond q = quat(montada, a), p = quat(montada, b);
		return Math.toDegrees(2 * Math.acos(Math.min(1, Math.abs(q.x * p.x + q.y * p.y + q.z * p.z + q.w * p.w))));
	}

	private static Quaterniond quat(double[] montada, double[] v) {
		return new Quaterniond().rotationZYX(Math.toRadians(montada[2] + v[2]), -Math.toRadians(montada[1] + v[1]), -Math.toRadians(montada[0] + v[0]));
	}

	/** As duas poses da peça são a mesma, com uma folga que o olho não vê. */
	private static void iguais(Map<String, double[]> montagem, String peca, String canal, double[] a, double[] b, double folga, String onde) {
		if (canal.equals("rotation"))
			assertEquals(0, graus(montagem.get(peca), a, b), folga, onde + " " + peca);
		else
			assertArrayEquals(a, b, folga * 0.1, onde + " " + peca + " " + canal);
	}

	private static JsonArray valor(JsonElement chave) {
		if (chave.isJsonArray())
			return chave.getAsJsonArray();
		final JsonObject o = chave.getAsJsonObject();
		return o.getAsJsonArray(o.has("post") ? "post" : "vector");
	}

	/** O que a ficha promete está no arquivo, com a mesma duração, e nada sobra num arquivo que ninguém lê. */
	@Test
	void aFichaEOArquivoContamAMesmaHistoria() throws IOException {
		for (Especie e : DadosGaletocraft.get().especies()) {
			final Map<String, JsonObject> clipes = clipes(e.id());
			assertEquals(new TreeSet<>(clipes.keySet()), new TreeSet<>(Animacoes.de(e.id()).clipes().keySet()), e.id());
			for (var c : clipes.entrySet())
				assertEquals(Math.round(c.getValue().get("animation_length").getAsDouble() * 20), Animacoes.de(e.id()).ticks(c.getKey()), e.id() + " " + c.getKey());
			assertNull(AnimacoesTest.class.getResource("/assets/galetocraft/geckolib/animations/entity/" + e.id() + "_vida.animation.json"), e.id() + ": um arquivo só");
		}
	}

	/** Todo laço fecha a volta sem pulo, e todo clipe que soma começa e acaba no zero. */
	@Test
	void nadaDaUmPuloNaEmenda() throws IOException {
		for (Especie e : DadosGaletocraft.get().especies()) {
			final Map<String, double[]> montagem = montagem(e.id());
			for (var c : clipes(e.id()).entrySet()) {
				final JsonObject clipe = c.getValue();
				final boolean laco = LACOS.contains(c.getKey()) && !(c.getKey().equals("voo") && !Animacoes.de(e.id()).voa()), // o voo de alguns é um golpe
						 soma = SOMADOS.contains(c.getKey());
				assertEquals(laco, clipe.has("loop") && clipe.get("loop").getAsBoolean(), e.id() + " " + c.getKey());
				if (!laco && !soma)
					continue;
				for (String peca : clipe.getAsJsonObject("bones").keySet())
					for (String canal : List.of("rotation", "position", "scale")) {
						final double[] a = pose(clipe, peca, canal, false), b = pose(clipe, peca, canal, true);
						final String onde = e.id() + " " + c.getKey();
						iguais(montagem, peca, canal, a, b, 1, onde);
						if (soma)
							iguais(montagem, peca, canal, canal.equals("scale") ? new double[] { 1, 1, 1 } : canal.equals("position") ? new double[3] : montagem.get(peca), a, 1, onde); // o GeckoLib tira a montagem do que soma
					}
			}
		}
	}

	/** Cada golpe que alguém aprende tem um gesto do corpo, no arquivo daquela espécie, e bate no meio dele. */
	@Test
	void todoGolpeTemUmGesto() {
		final Set<String> gestos = new TreeSet<>();
		for (Especie e : DadosGaletocraft.get().especies())
			for (Golpe g : DadosGaletocraft.get().golpes(e.numero())) {
				assertTrue(GestosDoCorpo.todos().containsKey(g.id()), g.nome());
				final String gesto = GestosDoCorpo.todos().get(g.id());
				gestos.add(gesto);
				assertEquals(gesto, GestosDoCorpo.de(e.id(), g.id(), true), e.id() + " não tem o gesto de " + g.nome());
				assertTrue(GestosDoCorpo.bate(gesto) + 8 < Animacoes.de(e.id()).ticks(gesto), gesto + ": dá tempo de voltar");
			}
		assertEquals(26, gestos.size(), "gestos diferentes: " + gestos);
		for (Especie e : DadosGaletocraft.get().especies())
			for (String n : List.of("dor", "dor_forte", "esquiva", "vitoria", "ataque", "apresentacao", "golpe_corpo", "golpe_voz", "apoio_forca", "apoio_foco"))
				assertTrue(Animacoes.de(e.id()).tem(n) && GaloEntity.deCorpoInteiro(Animacoes.de(e.id()), n), e.id() + " " + n);
	}

	@Test
	void quemCaiuLevantaSemSaltoETerminaDePe() throws IOException {
		assertEquals(52, DadosGaletocraft.get().totalEspecies());
		for (Especie e : DadosGaletocraft.get().especies()) {
			final Map<String, JsonObject> clipes = clipes(e.id());
			final JsonObject desmaio = clipes.get("desmaio"), levantar = clipes.get("levantar"), parado = clipes.get("idle");
			assertNotNull(levantar, e.id());
			final Set<String> pecas = new TreeSet<>(desmaio.getAsJsonObject("bones").keySet());
			pecas.addAll(levantar.getAsJsonObject("bones").keySet());
			final Map<String, double[]> montagem = montagem(e.id());
			for (String peca : pecas) {
				for (String canal : List.of("rotation", "position", "scale"))
					iguais(montagem, peca, canal, pose(desmaio, peca, canal, true), pose(levantar, peca, canal, false), 6, e.id() + ": o levantar começa onde o desmaio termina,");
				if (peca.startsWith("pe_"))
					iguais(montagem, peca, "rotation", pose(parado, peca, "rotation", false), pose(levantar, peca, "rotation", true), 12, e.id() + ": e acaba com os pés de quem está de pé,");
			}
		}
	}

	@Test
	void aFichaSabeOFimDaRinhaDeCadaEspecie() throws IOException {
		for (Especie e : DadosGaletocraft.get().especies()) {
			final Animacoes.Ficha f = Animacoes.de(e.id());
			final double segundos = clipes(e.id()).get("levantar").get("animation_length").getAsDouble();
			assertEquals(Math.round(segundos * 20), f.ticks("levantar"), e.id());
			assertTrue(segundos >= 2.5 && segundos <= (e.id().equals("nidharok") ? 4 : 3.5), e.id() + ": uns 3 segundos (o Nidhárok, do tamanho de uma casa, leva 4)");
			assertTrue(f.tem("cantar") && f.tem("exibir") && f.tem("desmaio"), e.id());
			// o anel de estrelas fica acima do chão e do tamanho da cabeça; sem cor não há pena para voar
			assertTrue(f.estrelas().y > 0.1 && f.estrelas().y < 4 && f.raioEstrelas() > 0.2 && f.raioEstrelas() < 2, e.id());
			assertTrue(f.penas().size() >= 2, e.id());
		}
	}

	/** Com que peças dança quem não tem um osso "pe_": o do Vésperon é da mesma peça que a canela; os do mar andam nas asas, nos braços e nas fitas. */
	private static final Map<String, String> PISA = Map.ofEntries(Map.entry("vesperon", "canela_"), Map.entry("tartugalo", "pata_"), Map.entry("morsgard", "pata_"), Map.entry("nidharok", "pata_"),
			Map.entry("polvoco", "ponta_"), Map.entry("baiaco", "aleta_"), Map.entry("medusiria", "fita_"), Map.entry("martelion", "asa_"), Map.entry("abissolume", "asa_"), Map.entry("glacibala", "asa_"),
			Map.entry("orcarrasco", "asa_"), Map.entry("abissario", "pata_"));

	/** A peça que leva o corpo inteiro: no Nidhárok é o tronco. */
	private static String inteiro(JsonObject ossos) {
		return ossos.has("corpo") ? "corpo" : "tronco";
	}

	/** O arrasta-pé: o mesmo compasso nas 24, fecha o laço, roda uma volta inteira cada um na sua vez, e o par é o espelho. */
	@Test
	void asVinteEQuatroDancamNoMesmoCompasso() throws IOException {
		for (Especie e : DadosGaletocraft.get().especies()) {
			final Animacoes.Ficha f = Animacoes.de(e.id());
			final Map<String, double[]> montagem = montagem(e.id());
			for (String nome : List.of("dancar", "dancar_par")) {
				final JsonObject clipe = clipes(e.id()).get(nome);
				assertNotNull(clipe, e.id() + " " + nome);
				assertTrue(clipe.get("loop").getAsBoolean(), e.id());
				assertEquals(GaloEntity.COMPASSO, f.ticks(nome), e.id() + ": o mesmo tempo para todos, senão o par desencontra");
				final int sinal = nome.equals("dancar") ? 1 : -1;
				final JsonObject ossos = clipe.getAsJsonObject("bones");
				for (String peca : ossos.keySet())
					for (String canal : List.of("rotation", "position", "scale")) {
						if (!ossos.getAsJsonObject(peca).has(canal) || ossos.getAsJsonObject(peca).get(canal).isJsonArray())
							continue;
						final double[] a = pose(clipe, peca, canal, false), b = pose(clipe, peca, canal, true);
						final boolean roda = canal.equals("rotation") && peca.equals(inteiro(ossos));
						if (roda)
							assertEquals(-360 * sinal, b[1] - a[1], 1, e.id() + " " + peca + ": uma volta inteira, cada um para o seu lado");
						else
							iguais(montagem, peca, canal, a, b, 1, e.id() + " " + nome + ": o laço fecha sem salto");
					}
				// dois passos para um lado: quem abre vai para a direita dele, o par para a esquerda
				double longe = 0;
				for (JsonElement c : ossos.getAsJsonObject(inteiro(ossos)).getAsJsonObject("position").asMap().values())
					longe = Math.max(longe, -sinal * valor(c).get(0).getAsDouble());
				// o passo é do tamanho da perna: num galeto miúdo (Garnaparte), um sexto da altura dele já conta
				assertTrue(longe > Math.min(5, 0.17 * altura(e.id())), e.id() + " " + nome + ": anda de lado (" + longe + ")");
				// ninguém dança parado: as pernas, se tem, pisam; quem é do mar pisa com o que tem
				if (!e.id().equals("libeloco"))
					assertTrue(ossos.keySet().stream().filter(o -> o.startsWith(PISA.getOrDefault(e.id(), "pe_")) && ossos.getAsJsonObject(o).has("rotation")).count() >= 2, e.id() + ": os dois pés");
			}
			assertTrue(f.danca().frente() > 0.3 && f.danca().roda() >= f.danca().frente() * 0.85 && f.danca().lado() > 0.5, e.id());
		}
	}

	/** Os dez gestos do trabalho, nas 24: curtos, começam e acabam na pose neutra (somam por cima de qualquer pose) e batem na metade. */
	@Test
	void asVinteEQuatroBatemAsaNumVooCurto() throws IOException {
		int novos = 0;
		for (Especie e : DadosGaletocraft.get().especies()) {
			// três passeiam pelo ar por conta própria; o voo do Alvorante, do Cisnevão e do Corvéu é um golpe, e eles também esvoaçam
			final boolean aprovado = Set.of("quetzalcoco", "sirenoco", "wukoco").contains(e.id());
			assertEquals(aprovado, Animacoes.de(e.id()).voa(), e.id());
			assertEquals(!aprovado, Animacoes.de(e.id()).tem("esvoacar"), e.id() + ": voa em laço ou esvoaça, nunca nenhum dos dois");
			if (aprovado)
				continue;
			novos++;
			final JsonObject clipe = clipes(e.id()).get("esvoacar"), ossos = clipe.getAsJsonObject("bones");
			assertTrue(clipe.get("loop").getAsBoolean() && ossos.size() >= 5, e.id());
			// quem nada bate como no mar, mais devagar quanto maior; os outros, depressa
			assertTrue(Animacoes.de(e.id()).ticks("esvoacar") <= (Animacoes.de(e.id()).tem("nado") ? 20 : 14), e.id() + ": bate depressa");
		}
		assertEquals(48, novos);
	}

	@Test
	void asVinteEQuatroTemOsDezGestosDoTrabalho() throws IOException {
		for (Especie e : DadosGaletocraft.get().especies()) {
			final Map<String, JsonObject> clipes = clipes(e.id());
			final Map<String, double[]> montagem = montagem(e.id());
			for (Talento t : Talento.values()) {
				final String nome = "trabalho_" + t.id(), onde = e.id() + " " + nome;
				final JsonObject clipe = clipes.get(nome);
				assertNotNull(clipe, onde);
				assertTrue(!clipe.has("loop") || !clipe.get("loop").getAsBoolean(), onde + ": um golpe só");
				final int ticks = Animacoes.de(e.id()).ticks(nome);
				assertTrue(ticks >= 14 && ticks <= 24 && ticks % 2 == 0, onde + ": " + ticks + " ticks");
				assertEquals(ticks, clipe.get("animation_length").getAsDouble() * 20, 1e-6, onde);
				final JsonObject ossos = clipe.getAsJsonObject("bones");
				assertTrue(ossos.size() >= 6, onde + ": o corpo todo entra no gesto");
				for (String peca : ossos.keySet())
					for (String canal : List.of("rotation", "position", "scale")) {
						final double[] a = pose(clipe, peca, canal, false), b = pose(clipe, peca, canal, true);
						iguais(montagem, peca, canal, a, b, 1.5, onde + ": acaba onde começou, para repetir sem pulo,");
					}
				if (t == Talento.PESCA)
					assertEquals(ticks / 40.0, bicoMaisBaixo(e.id(), clipe), 0.051, onde + ": a bicada cai na metade");
			}
		}
	}

	/** O teimoso do Mutirão: deitado como quem dorme, de olho aberto, e um bocejo por cima de qualquer pose. */
	@Test
	void asVinteEQuatroDeitamDeOlhoAbertoEBocejam() throws IOException {
		for (Especie e : DadosGaletocraft.get().especies()) {
			final Map<String, JsonObject> clipes = clipes(e.id());
			final JsonObject deitado = clipes.get("deitado"), dormir = clipes.get("dormir"), bocejar = clipes.get("bocejar");
			assertNotNull(deitado, e.id());
			assertNotNull(bocejar, e.id());
			assertTrue(deitado.get("loop").getAsBoolean(), e.id());
			final JsonObject ossos = deitado.getAsJsonObject("bones"), dormindo = dormir.getAsJsonObject("bones");
			assertNotNull(dormindo.get(inteiro(dormindo)), e.id());
			if (e.id().equals("baiaco")) // a cara dele é pintada na bola: acordado, quem olha em volta é a bola inteira, e ela encosta no chão de outro jeito
				assertEquals(dormindo.getAsJsonObject("corpo").get("rotation"), ossos.getAsJsonObject("corpo").get("rotation"), e.id());
			else
				assertEquals(dormindo.get(inteiro(dormindo)), ossos.get(inteiro(ossos)), e.id() + ": o corpo fica como o de quem dorme");
			assertFalse(ossos.equals(dormindo), e.id() + ": mas os olhos não");
			assertTrue(!bocejar.has("loop") || !bocejar.get("loop").getAsBoolean(), e.id());
		}
	}

	/** A hora em que a ponta do bico está mais perto do chão. */
	private static double bicoMaisBaixo(String especie, JsonObject clipe) throws IOException {
		final Map<String, JsonObject> ossos = new TreeMap<>();
		for (JsonElement e : ler("models/entity/" + especie + ".geo.json").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones"))
			ossos.put(e.getAsJsonObject().get("name").getAsString(), e.getAsJsonObject());
		final String bico = java.util.stream.Stream.of("cabeca", "rosto", "bico").filter(n -> ossos.containsKey(n) && ossos.get(n).has("cubes")).min(Comparator.comparingDouble(n -> frente(ossos.get(n)))).orElseThrow();
		final Vector3d ponta = new Vector3d(0, 0, 999);
		for (JsonElement c : ossos.get(bico).getAsJsonArray("cubes")) {
			final double[] de = numeros(c.getAsJsonObject(), "origin"), mede = numeros(c.getAsJsonObject(), "size");
			if (de[2] < ponta.z)
				ponta.set(de[0] + mede[0] / 2, de[1] + mede[1] / 2, de[2]);
		}
		double hora = 0, menor = 1e9;
		for (double t = 0; t <= clipe.get("animation_length").getAsDouble(); t += 0.01) {
			final Vector3d p = new Vector3d(ponta);
			for (JsonObject o = ossos.get(bico); o != null; o = o.has("parent") ? ossos.get(o.get("parent").getAsString()) : null) {
				final String nome = o.get("name").getAsString();
				final double[] pino = numeros(o, "pivot"), anda = em(clipe, nome, "position", t);
				quat(numeros(o, "rotation"), em(clipe, nome, "rotation", t)).transform(p.sub(pino[0], pino[1], pino[2]));
				p.add(pino[0] + anda[0], pino[1] + anda[1], pino[2] + anda[2]);
			}
			if (p.y < menor - 1e-3) {
				menor = p.y;
				hora = t;
			}
		}
		return hora;
	}

	/** Até onde esta peça vai para a frente (o menor z). */
	private static double frente(JsonObject osso) {
		double z = 999;
		for (JsonElement c : osso.getAsJsonArray("cubes"))
			z = Math.min(z, numeros(c.getAsJsonObject(), "origin")[2]);
		return z;
	}

	private static double[] numeros(JsonObject o, String nome) {
		return o.has(nome) ? new double[] { o.getAsJsonArray(nome).get(0).getAsDouble(), o.getAsJsonArray(nome).get(1).getAsDouble(), o.getAsJsonArray(nome).get(2).getAsDouble() } : new double[3];
	}

	/** O valor de um canal neste instante, em linha reta entre as chaves. */
	private static double[] em(JsonObject clipe, String peca, String canal, double t) {
		final JsonObject ossos = clipe.getAsJsonObject("bones");
		if (!ossos.has(peca) || !ossos.getAsJsonObject(peca).has(canal) || ossos.getAsJsonObject(peca).get(canal).isJsonArray())
			return pose(clipe, peca, canal, false);
		double[] antes = null;
		double foi = 0;
		for (var c : ossos.getAsJsonObject(peca).getAsJsonObject(canal).asMap().entrySet()) {
			final double hora = Double.parseDouble(c.getKey());
			final JsonArray v = valor(c.getValue());
			final double[] agora = { v.get(0).getAsDouble(), v.get(1).getAsDouble(), v.get(2).getAsDouble() };
			if (hora >= t && antes != null) {
				final double f = (t - foi) / (hora - foi);
				return new double[] { antes[0] + (agora[0] - antes[0]) * f, antes[1] + (agora[1] - antes[1]) * f, antes[2] + (agora[2] - antes[2]) * f };
			}
			if (hora >= t)
				return agora;
			antes = agora;
			foi = hora;
		}
		return antes;
	}
}
