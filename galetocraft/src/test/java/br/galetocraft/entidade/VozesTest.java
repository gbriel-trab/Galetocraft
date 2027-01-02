package br.galetocraft.entidade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.evento.CantoRegras;
import br.galetocraft.texto.Textos;

/** Cada galo, sua voz: todas diferentes, e as que ainda são o cacarejo sem chance de confundir dentro da mesma ala. */
class VozesTest {
	private static final List<Especie> ESPECIES = new ArrayList<>();
	private static final Set<String> SEM_VOZ = Set.of("cisnevao", "corveu", "alectarion", "cinerim", "marulino", "oleana", "dunico", "ventisco", "trovim", "cisneve", "corvino", "vesperon", "abissario",
			"tartugalo", "polvoco", "baiaco", "martelion", "morsgard", "medusiria", "abissolume", "glacibala", "orcarrasco", "nidharok");

	static {
		DadosGaletocraft.get().especies().forEach(ESPECIES::add);
	}

	private static Set<String> alas(Especie e) {
		final Set<String> a = new HashSet<>();
		if (e.alaPrincipal() != null)
			a.add(e.alaPrincipal());
		if (e.alaSecundaria() != null)
			a.add(e.alaSecundaria());
		return a;
	}

	private static double razao(Especie a, Especie b) {
		final double x = Vozes.tom(a.id()), y = Vozes.tom(b.id());
		return Math.max(x, y) / Math.min(x, y);
	}

	@Test
	void todaEspecieTemUmTomQueOJogoToca() {
		for (Especie e : ESPECIES) {
			assertNotEquals(1f, Vozes.tom(e.id()), e.id() + " sem voz própria");
			assertTrue(Vozes.tom(e.id()) >= 0.5f && Vozes.tom(e.id()) * 1.04f <= 2, e.id() + ": " + Vozes.tom(e.id()));
		}
	}

	@Test
	void naMesmaAlaNinguemSoaIgual() {
		final List<String> parecidas = new ArrayList<>();
		for (int i = 0; i < ESPECIES.size(); i++)
			for (int j = i + 1; j < ESPECIES.size(); j++) {
				final Especie a = ESPECIES.get(i), b = ESPECIES.get(j);
				final Set<String> juntas = alas(a);
				juntas.retainAll(alas(b));
				// quem já tem voz própria se conhece por ela; entre dois que ainda cacarejam, só o tom diz quem é, e cada canto varia até 4% para cada lado
				final boolean soOTom = !Vozes.nova(a.id()) && !Vozes.nova(b.id());
				if (razao(a, b) < (soOTom && !juntas.isEmpty() ? 1.04 / 0.96 : 1.02))
					parecidas.add(a.id() + " e " + b.id() + " " + juntas);
			}
		assertEquals(List.of(), parecidas);
	}

	@Test
	void osGigantesCantamGrossoEOsMiudosFino() {
		for (String grande : List.of("quetzalcoco", "frankoco", "cocorak", "cabacoco"))
			for (String pequeno : List.of("vagalo", "libeloco", "morcegalo", "axococo"))
				assertTrue(Vozes.tom(pequeno) > 2 * Vozes.tom(grande), grande + " e " + pequeno);
	}

	/** No concurso de canto, a nota é tão comprida quanto o clipe em toda espécie e em todo fôlego: o tom do som nunca se afasta muito de 1. */
	@Test
	void aNotaDuraQuaseOMesmoEmTodaVoz() {
		for (Especie e : ESPECIES)
			for (int n = 1; n <= CantoRegras.N.folegos(); n++) {
				final double tom = Vozes.tomDoSom(Vozes.tom(e.id()) * CantoRegras.N.sobe(n));
				assertTrue(tom > 0.79 && tom < 1.28, e.id() + ", fôlego " + n + ": tom " + tom);
			}
	}

	// ---------------------------------------------------------------- as vozes novas, uma por espécie

	@AfterEach
	void voltaAoQueEsta() {
		Vozes.testeValem(null);
	}

	/** Enquanto ninguém aprovou a voz nova de uma espécie, tudo nela soa como sempre: o cacarejo, no tom dela. */
	@Test
	void vozSemAprovacaoNaoMudaNada() {
		Vozes.testeValem(Set.of("pirococo"));
		for (Especie e : ESPECIES)
			for (Vozes.Som som : Vozes.Som.values()) {
				final boolean nova = e.id().equals("pirococo");
				assertEquals(nova, Vozes.nova(e.id()), e.id());
				assertEquals(nova ? "voz.pirococo." + som.id() : som == Vozes.Som.DOR ? "voz.dor" : som == Vozes.Som.QUEDA ? "voz.queda" : "voz.canto", Vozes.nome(e.id(), som));
				assertEquals(nova ? 1 : Vozes.tom(e.id()), Vozes.tom(e.id(), som), 1e-9, e.id());
			}
		assertEquals("voz.canto", Vozes.nome("", Vozes.Som.CANTO), "quem ainda não tem galeto ouve a galinha");
	}

	/** Só pode valer a voz de uma espécie que existe. */
	@Test
	void soValeQuemExiste() throws Exception {
		final Set<String> ids = new HashSet<>();
		ESPECIES.forEach(e -> ids.add(e.id()));
		try (Reader r = new InputStreamReader(VozesTest.class.getResourceAsStream("/galetocraft_dados/vozes.json"), StandardCharsets.UTF_8)) {
			JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("valem").forEach(e -> assertTrue(ids.contains(e.getAsString()), e.getAsString()));
		}
	}

	/** Todo som do mod tem legenda nas duas línguas, e todo arquivo que ele chama existe. */
	@Test
	void todoSomTemLegendaEArquivo() throws Exception {
		final java.util.List<String> falta = new java.util.ArrayList<>();
		try (Reader r = new InputStreamReader(VozesTest.class.getResourceAsStream("/assets/galetocraft/sounds.json"), StandardCharsets.UTF_8)) {
			JsonParser.parseReader(r).getAsJsonObject().entrySet().forEach(e -> {
				final JsonObject s = e.getValue().getAsJsonObject();
				for (Textos.Lingua l : Textos.Lingua.values())
					if (!s.has("subtitle") || !l.textos().containsKey(s.get("subtitle").getAsString()))
						falta.add(e.getKey() + " sem legenda em " + l);
				for (var a : s.getAsJsonArray("sounds")) {
					final String nome = a.isJsonObject() ? a.getAsJsonObject().get("name").getAsString() : a.getAsString();
					if (nome.startsWith("galetocraft:") && VozesTest.class.getResource("/assets/galetocraft/sounds/" + nome.substring(12) + ".ogg") == null)
						falta.add(e.getKey() + " sem o arquivo " + nome);
				}
			});
		}
		assertEquals(java.util.List.of(), falta);
	}

	/** Toda espécie que já tem voz tem os cinco sons, com legenda e arquivo; à toa são dois, para não repetir sempre o mesmo. */
	@Test
	void todaEspecieTemAVozInteira() throws Exception {
		final JsonObject sons;
		try (Reader r = new InputStreamReader(VozesTest.class.getResourceAsStream("/assets/galetocraft/sounds.json"), StandardCharsets.UTF_8)) {
			sons = JsonParser.parseReader(r).getAsJsonObject();
		}
		long total = 0;
		int arquivos = 0;
		for (Especie e : ESPECIES) {
			if (SEM_VOZ.contains(e.id())) { // a voz deles ainda vai ser feita e ouvida: até lá, o cacarejo
				assertFalse(Vozes.nova(e.id()), e.id());
				continue;
			}
			for (Vozes.Som som : Vozes.Som.values()) {
				final JsonObject s = sons.getAsJsonObject("voz." + e.id() + "." + som.id());
				assertTrue(Textos.Lingua.PT.textos().containsKey(s.get("subtitle").getAsString()), "legenda de " + som + ", " + e.id());
				assertEquals(som == Vozes.Som.CHAMADO ? 2 : 1, s.getAsJsonArray("sounds").size(), e.id());
				for (var a : s.getAsJsonArray("sounds")) {
					final byte[] ogg;
					try (var in = VozesTest.class.getResourceAsStream("/assets/galetocraft/sounds/" + a.getAsString().substring("galetocraft:".length()) + ".ogg")) {
						ogg = in.readAllBytes();
					}
					total += ogg.length;
					arquivos++;
					// o cabeçalho do Vorbis: 1 canal (senão o jogo não sabe de que lado vem) a 44.100 por segundo
					final ByteBuffer b = ByteBuffer.wrap(ogg).order(ByteOrder.LITTLE_ENDIAN);
					final int v = acha(ogg, "\u0001vorbis", 0);
					assertEquals(1, ogg[v + 11], a + ": mono");
					assertEquals(44100, b.getInt(v + 12), a + ": taxa");
					int fim = 0;
					for (int i = acha(ogg, "OggS", 0); i >= 0; i = acha(ogg, "OggS", i + 4))
						fim = i;
					final double dura = b.getLong(fim + 6) / 44100.0;
					final double[] cabe = switch (som) {
						case CHAMADO -> new double[] { 0.15, 1 };
						case CANTO -> new double[] { 1, 3 };
						case DOR -> new double[] { 0.15, 0.8 };
						case QUEDA -> new double[] { 0.7, 2 };
						case ALEGRIA -> new double[] { 0.4, 1.5 };
					};
					assertTrue(dura >= cabe[0] && dura <= cabe[1], a + ": " + dura + " s");
				}
			}
		}
		assertEquals((ESPECIES.size() - SEM_VOZ.size()) * 6, arquivos);
		assertTrue(total < 2_500_000, "as vozes pesam " + total + " bytes");
	}

	private static int acha(byte[] onde, String que, int desde) {
		final byte[] q = que.getBytes(StandardCharsets.ISO_8859_1);
		fora: for (int i = desde; i <= onde.length - q.length; i++) {
			for (int j = 0; j < q.length; j++)
				if (onde[i + j] != q[j])
					continue fora;
			return i;
		}
		return -1;
	}

	@Test
	void terreiroCheioNaoViraBarulheira() {
		// o jogo espera o intervalo e depois sorteia: em média, mais uns 40 ticks
		for (int galetos = 1; galetos <= 12; galetos++) {
			final double segundosEntreCantos = (Vozes.intervalo(galetos) + 40) / 20.0 / galetos;
			assertTrue(segundosEntreCantos >= 6 && segundosEntreCantos <= 8.5, galetos + " galetos: um canto a cada " + segundosEntreCantos + " s");
		}
	}

	/** O jogo toca min(volume, 1) e o baixa em linha reta até zero em 16 blocos × max(volume, 1): a conta tem de dar a altura pedida. */
	@Test
	void volumeQueChegaNaAlturaPedida() {
		for (double altura : new double[] { 0.3, 0.45, 0.6 })
			for (double longe : new double[] { 0, 3, 8, 15, 30, 64 }) {
				final double v = Vozes.volume(longe, altura), ouve = Math.min(v, 1) * (1 - longe / (Vozes.ALCANCE * Math.max(v, 1)));
				assertEquals(altura, ouve, 1e-4, "a " + longe + " blocos");
			}
	}
}
