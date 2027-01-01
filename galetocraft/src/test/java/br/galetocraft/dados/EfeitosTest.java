package br.galetocraft.dados;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.Test;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** Os efeitos dos golpes: todo golpe tem o seu, nenhum é igual a outro, e tudo o que as receitas pedem existe. */
class EfeitosTest {
	private static final Efeitos E = Efeitos.get();

	private static Set<String> golpes() {
		final Set<String> s = new HashSet<>();
		DadosGaletocraft.get().especies().forEach(e -> DadosGaletocraft.get().golpes(e.numero()).forEach(g -> s.add(g.id())));
		return s;
	}

	private static Stream<Efeitos.Receita> todas() {
		return Stream.concat(E.golpes().keySet().stream().map(E::de), E.sinais().keySet().stream().map(s -> E.de("sinal:" + s)));
	}

	@Test
	void todoGolpeTemOSeuEfeito() {
		assertEquals(golpes(), new HashSet<>(E.golpes().keySet()));
		for (String g : golpes())
			assertTrue(E.de(g).gestos().size() >= 3, g);
	}

	@Test
	void nenhumEfeitoEIgualAOutro() {
		final Map<String, String> visto = new HashMap<>();
		for (String g : E.golpes().keySet()) {
			final Efeitos.Receita r = E.de(g);
			final String outro = visto.put(r.paleta() + r.miudo() + r.gestos(), g);
			assertTrue(outro == null, g + " = " + outro);
		}
	}

	@Test
	void todoSomExisteNoMinecraft() {
		todas().flatMap(r -> r.sons().stream()).forEach(s -> {
			assertTrue(BuiltInRegistries.SOUND_EVENT.containsKey(Identifier.parse(s.qual())), s.qual());
			assertTrue(List.of("inicio", "voa", "bate", "depois").contains(s.quando()), s.quando());
			assertTrue(s.volume() <= 1 && s.tom() >= 0.5f && s.tom() <= 2, s.toString());
		});
	}

	/** Os nomes dos modelos 3D gravados, com quantos cubinhos cada um tem. */
	private static Map<String, Integer> modelos() throws IOException {
		final Map<String, Integer> m = new HashMap<>();
		try (DataInputStream d = new DataInputStream(new GZIPInputStream(Efeitos.class.getResourceAsStream("/galetocraft_dados/efeitos_modelos.bin")))) {
			for (int n = d.readUnsignedShort(); n > 0; n--) {
				final String nome = new String(d.readNBytes(d.readUnsignedByte()), StandardCharsets.UTF_8);
				assertTrue(d.readUnsignedByte() > 0, nome);
				int menor = Integer.MAX_VALUE;
				for (int q = d.readUnsignedByte(); q > 0; q--) {
					final int x = d.readUnsignedByte(), y = d.readUnsignedByte(), z = d.readUnsignedByte();
					int cheios = 0;
					for (byte t : d.readNBytes(x * y * z)) {
						assertTrue(t >= 0 && t <= 7, nome);
						cheios += t == 0 ? 0 : 1;
					}
					menor = Math.min(menor, cheios);
				}
				m.put(nome, menor);
			}
			assertEquals(-1, d.read());
		}
		return m;
	}

	@Test
	void tudoOQueAsReceitasPedemTemModelo3D() throws IOException {
		final Map<String, Integer> m = modelos();
		m.forEach((nome, cubinhos) -> assertTrue(cubinhos > 6, nome + " " + cubinhos));
		final Set<String> lugares = Set.of("bico", "peito", "pes", "cauda", "alto", "corpo", "asas", "estoca", "desce", "varre", "sobe", "pisa", "aperta", "chao", "frente", "eu", "ele", "vento", "cai", "ceu", "anel", "aro", "circulo", "arma", "asa_e", "asa_d", "isca");
		todas().forEach(r -> {
			assertTrue(m.containsKey(r.miudo()), r.miudo());
			assertEquals(10, E.paleta(r.paleta()).length);
			r.gestos().forEach(g -> {
				g.coisas().forEach(c -> assertTrue(m.containsKey(c) || lugares.contains(c), c));
				if (g.opcoes().containsKey("p"))
					assertEquals(10, E.paleta(g.opcoes().get("p")).length);
				if (g.opcoes().containsKey("m"))
					assertTrue(m.containsKey(g.opcoes().get("m")), g.toString());
			});
		});
	}

	@Test
	void cadaEspecieTemOBicoNoLugar() {
		DadosGaletocraft.get().especies().forEach(e -> {
			final double[] b = E.bico(e.id());
			assertTrue(b[0] > 0.3 && b[0] < 0.95 && b[1] > 0.1 && b[1] < 0.8, e.id()); // o do Tartugalo fica lá na frente: ele anda de quatro
		});
	}

	@Test
	void osSinaisQueARinhaUsaExistem() {
		for (String s : List.of("queimadura", "envenenamento", "afogamento", "tontura", "paralisia", "congelamento", "gelo_quebrou", "derreteu", "cura", "buff", "debuff", "protecao", "energia", "armadilha",
				"falha", "tranco", "quebrou", "ilusao", "embalo", "treino", "furia", "cinzas", "selo", "dreno", "eco"))
			assertNotNull(E.de("sinal:" + s), s);
		for (String c : List.of("ensolarado", "chuva", "ventania", "tempestade_areia", "santuario_raizes", "santuario_raios", "nevasca", "santuario_sombras")) {
			assertNotNull(E.de("sinal:campo_" + c), c);
			assertNotNull(E.de("sinal:ambiente_" + c), c);
		}
	}
}
