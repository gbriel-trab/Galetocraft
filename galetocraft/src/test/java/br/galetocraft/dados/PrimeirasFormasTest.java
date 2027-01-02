package br.galetocraft.dados;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.casa.ColoFichas;
import br.galetocraft.desafio.TrioDaEscada;
import br.galetocraft.ninho.NinhoRegras;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** As primeiras formas dos oito iniciais: Raras, com a base de um Raro nas proporções da adulta, e sem ocupar o lugar de nenhuma adulta. */
class PrimeirasFormasTest {
	private static final Map<String, String> FAMILIAS = Map.of("cinerim", "pirococo", "marulino", "cocorrego", "oleana", "esporoco", "dunico", "cocorak",
			"ventisco", "cocorion", "trovim", "cocorvolt", "cisneve", "cisnevao", "corvino", "corveu");
	private static final Map<String, String> TRUQUES = Map.of("cinerim", "primeira_chama", "marulino", "onda", "oleana", "polen", "dunico", "espiral_de_areia",
			"ventisco", "corte_de_vento", "trovim", "arco_eletrico", "cisneve", "cisne_de_gelo", "corvino", "eclipse");
	private static final DadosGaletocraft D = DadosGaletocraft.get();

	@Test
	void saoOitoECadaUmaTemAAdultaDela() {
		assertEquals(FAMILIAS, StreamSupport.stream(D.especies().spliterator(), false).filter(Especie::primeiraForma).collect(Collectors.toMap(Especie::id, Especie::formaAdulta)));
		assertEquals(44, D.adultas().size());
		FAMILIAS.forEach((menor, maior) -> {
			final Especie p = D.especie(menor), a = D.especie(maior);
			assertFalse(a.primeiraForma(), maior);
			assertEquals(a.elementos(), p.elementos(), menor);
			assertEquals("Raro", p.raridade(), menor);
			assertEquals("Mítico", a.raridade(), maior);
			assertEquals("Mítico", D.raridadeDaFamilia(p), menor);
			assertEquals(a.probabilidadeMacho(), p.probabilidadeMacho(), menor + ": macho continua macho quando evoluir");
			assertTrue(p.pesoKg() < a.pesoKg(), menor);
			for (Atributo at : Atributo.values())
				assertTrue(p.base(at) < a.base(at) && p.base(at) % 5 == 0, menor + " " + at + ": " + p.base(at));
		});
	}

	/** Pedido do dono (29/12): "siga a base de um raro para fazer o basestats deles, seguindo as proporções do que eles já possuem na forma final". */
	@Test
	void aSomaEADeUmRaroNasProporcoesDaAdulta() {
		final Set<Integer> raros = D.adultas().stream().filter(e -> "Raro".equals(e.raridade())).map(PrimeirasFormasTest::soma).collect(Collectors.toSet());
		assertEquals(1, raros.size());
		FAMILIAS.forEach((menor, maior) -> {
			final Especie p = D.especie(menor), a = D.especie(maior);
			assertEquals(raros.iterator().next(), soma(p), menor);
			for (Atributo at : Atributo.values())
				assertEquals(a.base(at) * (double) soma(p) / soma(a), p.base(at), 5, menor + " " + at);
		});
	}

	private static int soma(Especie e) {
		return java.util.Arrays.stream(Atributo.values()).mapToInt(e::base).sum();
	}

	/** Ela sabe tudo que a adulta sabe, no mesmo nível, menos os três golpes que são só da adulta: esses, só evoluindo. */
	@Test
	void sabeOsGolpesDaAdultaMenosOsTresSoDela() {
		FAMILIAS.forEach((menor, maior) -> {
			final Aprendizado ap = Aprendizado.get();
			final int p = D.especie(menor).numero(), a = D.especie(maior).numero();
			final List<Aprendizado.Item> dela = ap.porNivel(p), daAdulta = ap.porNivel(a);
			assertEquals(daAdulta.stream().filter(i -> !i.exclusivo()).map(i -> i.nivel() + " " + i.id()).toList(), dela.stream().map(i -> i.nivel() + " " + i.id()).toList(), menor);
			assertEquals(3, daAdulta.stream().filter(Aprendizado.Item::exclusivo).count(), maior);
			assertEquals(ap.porMestre(a).stream().map(Aprendizado.Item::id).toList(), ap.porMestre(p).stream().map(Aprendizado.Item::id).toList(), menor);
		});
	}

	/** "Primeira forma no ninho e no mato, mais rara no mato": os mesmos biomas da adulta, com menos chance. */
	@Test
	void moraOndeAAdultaMoraEEMaisRara() throws Exception {
		final JsonObject casas;
		try (var r = new InputStreamReader(Objects.requireNonNull(PrimeirasFormasTest.class.getResourceAsStream("/galetocraft_dados/habitats.json")), StandardCharsets.UTF_8)) {
			casas = JsonParser.parseReader(r).getAsJsonObject().getAsJsonObject("especies");
		}
		FAMILIAS.forEach((menor, maior) -> {
			final JsonObject p = casas.getAsJsonObject(menor), a = casas.getAsJsonObject(maior);
			for (String igual : List.of("biomas", "horario", "ceu_aberto", "perto_de_agua"))
				assertEquals(a.get(igual), p.get(igual), menor + " " + igual);
			assertTrue(p.get("chance").getAsDouble() > 0 && p.get("chance").getAsDouble() < a.get("chance").getAsDouble() / 3, menor);
		});
	}

	/** Do ovo sai sempre a primeira forma da família da mãe (ou a do pai, quando ela só tem machos). */
	@Test
	void doOvoSaiSempreAPrimeiraForma() {
		final Especie oleana = D.especie("oleana"), esporoco = D.especie("esporoco"), cinerim = D.especie("cinerim"), pirococo = D.especie("pirococo");
		assertTrue(NinhoRegras.fazNinho(oleana) && NinhoRegras.fazNinho(cinerim));
		assertEquals(oleana, NinhoRegras.nasce(esporoco, pirococo));
		assertEquals(cinerim, NinhoRegras.nasce(pirococo, cinerim));
		assertEquals(D.especie("ventisco"), NinhoRegras.nasce(esporoco, D.especie("cocorion")));
		assertEquals(D.especie("taturico"), NinhoRegras.nasce(D.especie("taturico"), pirococo));
		assertEquals(cinerim, NinhoRegras.nasce(cinerim, pirococo));
		assertTrue(NinhoRegras.combinam(cinerim, pirococo));
	}

	/** Mais fraca de propósito, ela não entra em time de quem não é jogador. */
	@Test
	void ninguemPoeUmaPrimeiraFormaNoTime() {
		final RandomSource sorte = RandomSource.create(28);
		final Set<String> vieram = new java.util.HashSet<>();
		for (int degrau = 1; degrau <= 40; degrau++)
			for (int i = 0; i < 40; i++)
				TrioDaEscada.sortear(degrau, 20, sorte).forEach(g -> vieram.add(g.especie()));
		assertTrue(vieram.containsAll(FAMILIAS.values()), "os adultos das oito famílias aparecem: " + vieram);
		FAMILIAS.keySet().forEach(e -> assertFalse(vieram.contains(e), e));
	}

	@Test
	void cabeNoColoECadaUmaTemOClipeEspecialDela() {
		assertEquals(FAMILIAS.keySet(), TRUQUES.keySet());
		TRUQUES.forEach((e, clipe) -> {
			assertNotNull(ColoFichas.braco(e), e);
			assertNull(ColoFichas.sela(e), e);
			assertEquals(72, Animacoes.de(e).ticks(clipe), e);
		});
	}
}
