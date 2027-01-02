package br.galetocraft.captura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.captura.QuadrosDasAlas.Ala;
import br.galetocraft.dados.Especie;
import br.galetocraft.texto.Textos.Lingua;

/** Os quadros das alas: quem é de cada turma, quando ela se completa e se cada quadro tem a pintura dele. */
class QuadrosDasAlasTest {
	/** O cartão que o dono aprovou, ala por ala, mais os de 27, 28 e 30/12 os dez de 01/01 e o de 02/01. */
	private static final Map<String, Set<String>> TURMAS = Map.of(
			"arcanos", Set.of("pirococo", "quartzalo", "renacoco", "cabacoco", "karakanto", "alvorante", "kintsugema", "corveu", "vesperon", "medusiria"),
			"hidromorfos", Set.of("cocorrego", "axococo", "sirenoco", "polvoco", "baiaco", "tartugalo", "martelion", "medusiria", "morsgard", "abissolume", "abissario"),
			"colossais", Set.of("cocorrego", "cocorak", "frankoco", "alectarion", "orcarrasco", "glacibala"),
			"fitomorfos", Set.of("esporoco", "espinhoco", "castoroco", "cabacoco", "esporacus"),
			"galiformes", Set.of("cocorion", "cocorvolt", "faiscoco", "garnaparte", "alvorante", "esporacus"),
			"couracados", Set.of("taturico", "espinhoco", "salambrasa", "quartzalo", "carangoco", "kintsugema", "cisnevao", "alectarion", "vesperon", "tartugalo"),
			"zoomorfos", Set.of("taturico", "axococo", "vagalo", "morcegalo", "salambrasa", "carangoco", "libeloco", "castoroco", "mariposoco", "karakanto"),
			"aligeros", Set.of("vagalo", "morcegalo", "libeloco", "mariposoco", "sirenoco"));

	private static Descobertas capturados(String... ids) {
		final Map<String, Descobertas.Registro> m = new HashMap<>();
		for (String id : ids)
			m.put(id, new Descobertas.Registro(true, List.of(), List.of()));
		return new Descobertas(m, Map.of());
	}

	private static Set<String> aReceber(Descobertas d, String... recebidos) {
		final Set<String> s = new HashSet<>();
		QuadrosDasAlas.aReceber(d, List.of(recebidos)).forEach(a -> s.add(a.slug()));
		return s;
	}

	/** Uma ala inteira capturada, menos estes. */
	private static String[] turma(String ala, String... menos) {
		return TURMAS.get(ala).stream().filter(e -> !List.of(menos).contains(e)).toArray(String[]::new);
	}

	private static String[] juntas(String[] a, String... b) {
		return java.util.stream.Stream.concat(java.util.Arrays.stream(a), java.util.Arrays.stream(b)).distinct().toArray(String[]::new);
	}

	@Test
	void asOitoTurmasSaoAsDoCartao() {
		final Map<String, Set<String>> veio = new LinkedHashMap<>();
		for (Ala a : QuadrosDasAlas.alas()) {
			final Set<String> ids = new HashSet<>();
			for (Especie e : a.turma())
				assertTrue(ids.add(e.id()), a.slug() + " tem " + e.id() + " duas vezes");
			assertTrue(ids.size() >= 3 && ids.size() <= 12, a.slug() + ": " + ids.size());
			veio.put(a.slug(), ids);
		}
		assertEquals(TURMAS, veio);
	}

	@Test
	void umaDeCadaCompletaPelaPrincipalOuPelaSecundaria() {
		// a Sirenocó é dos Hidromorfos e o Cocórrego também é dos Colossais, só pela ala secundária
		assertEquals(Set.of(), aReceber(capturados(turma("hidromorfos", "sirenoco"))));
		assertEquals(Set.of("hidromorfos"), aReceber(capturados(turma("hidromorfos"))));
		assertEquals(Set.of(), aReceber(capturados(turma("colossais", "cocorrego"))));
		assertEquals(Set.of("colossais"), aReceber(capturados(turma("colossais"))));
	}

	@Test
	void umGaletoPodeCompletarDuasAlas() {
		final String[] antes = juntas(turma("hidromorfos", "cocorrego"), turma("colossais", "cocorrego"));
		assertEquals(Set.of(), aReceber(capturados(antes)));
		assertEquals(Set.of("hidromorfos", "colossais"), aReceber(capturados(juntas(antes, "cocorrego"))));
	}

	@Test
	void umaVezSoPorAla() {
		assertEquals(Set.of(), aReceber(capturados(turma("hidromorfos")), "hidromorfos"));
	}

	@Test
	void soVerNaoConta() {
		final Descobertas so = capturados(turma("hidromorfos", "sirenoco"));
		final Map<String, Descobertas.Registro> m = new HashMap<>(so.especies());
		m.put("sirenoco", Descobertas.Registro.NOVO);
		final Descobertas viu = new Descobertas(m, Map.of());
		assertEquals(Set.of(), aReceber(viu));
		assertEquals(TURMAS.get("hidromorfos").size() - 1, QuadrosDasAlas.alas().stream().filter(a -> a.slug().equals("hidromorfos")).findFirst().orElseThrow().capturados(viu));
	}

	@Test
	void cadaAlaTemPinturaDoTamanhoCertoENome() throws Exception {
		for (Ala a : QuadrosDasAlas.alas()) {
			final JsonObject v;
			try (InputStream in = arquivo("/data/galetocraft/painting_variant/ala_" + a.slug() + ".json")) {
				v = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			}
			assertEquals("galetocraft:ala_" + a.slug(), v.get("asset_id").getAsString());
			try (InputStream in = arquivo("/assets/galetocraft/textures/painting/ala_" + a.slug() + ".png")) {
				final var im = ImageIO.read(in);
				assertEquals(v.get("width").getAsInt() * 64, im.getWidth(), a.slug());
				assertEquals(v.get("height").getAsInt() * 64, im.getHeight(), a.slug());
			}
			for (Lingua l : Lingua.values())
				for (String parte : new String[] { "title", "author" }) {
					final String chave = v.getAsJsonObject(parte).get("translate").getAsString();
					assertTrue(l.textos().containsKey(chave), l + ": " + chave);
				}
		}
	}

	private InputStream arquivo(String caminho) {
		final InputStream in = getClass().getResourceAsStream(caminho);
		assertNotNull(in, caminho);
		return in;
	}
}
