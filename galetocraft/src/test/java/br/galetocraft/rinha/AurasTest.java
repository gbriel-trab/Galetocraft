package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Efeitos;

/** O que fica à vista em volta do galeto é o que a Rinha sabe dele: nem mais, nem menos. */
class AurasTest {
	private static Map<String, Integer> auras(Cena c, Combatente de) {
		final Map<String, Integer> m = new HashMap<>();
		final String s = Auras.de(de, de == c.eu() ? c.ele() : c.eu(), c.rinha.campo);
		if (!s.isEmpty())
			for (String p : s.split(";"))
				m.put(p.substring(0, p.indexOf('=')), Integer.parseInt(p.substring(p.indexOf('=') + 1)));
		return m;
	}

	private static List<String> especies() {
		final List<String> l = new ArrayList<>();
		for (int n = 1; n <= DadosGaletocraft.get().totalEspecies(); n++)
			l.add(DadosGaletocraft.get().especie(n).id());
		return l;
	}

	@Test
	void osEstadosAparecemEmQualquerUmESomemComEles() {
		final Cena c = new Cena("axococo", "frankoco");
		assertTrue(auras(c, c.eu()).isEmpty(), "um galeto comum, inteiro, não tem nada em volta");
		for (String estado : List.of("Queimadura", "Envenenamento", "Paralisia", "Congelamento", "Tontura", "Afogamento")) {
			c.eu().estado = estado;
			assertEquals(Map.of(estado.toLowerCase(java.util.Locale.ROOT), 1), auras(c, c.eu()));
		}
		c.eu().estado = null;
		c.eu().escudo = 10;
		c.eu().preso = 2;
		assertEquals(Map.of("escudo", 1, "preso", 1), auras(c, c.eu()));
		c.eu().hp = 0;
		assertTrue(auras(c, c.eu()).isEmpty(), "quem caiu não leva nada em volta");
	}

	@Test
	void oQueSeContaApareceNaConta() {
		final Cena r = new Cena("renacoco", "taturico");
		for (int n = 3; n >= 0; n--) {
			r.eu().chamas = n;
			assertEquals(n, auras(r, r.eu()).getOrDefault("chamas", 0));
		}
		final Cena v = new Cena("cocorvolt", "taturico");
		v.eu().nuvens = 1;
		assertEquals(1, auras(v, v.eu()).get("nuvens"));
		final Cena m = new Cena("cocorrego", "taturico");
		assertFalse(auras(m, m.eu()).containsKey("mare"));
		for (int gotas = 1; gotas <= 3; gotas++) {
			m.eu().mare = m.eu().hpMax * gotas / 10 - 1;
			assertEquals(gotas, auras(m, m.eu()).get("mare"), "uma gota para cada décimo do Vigor dele");
		}
		final Cena o = new Cena("castoroco", "taturico");
		assertEquals(1, auras(o, o.eu()).get("osso"));
		o.eu().ossoUsado = true;
		assertFalse(auras(o, o.eu()).containsKey("osso"), "o coração de sobra se quebrou");
		final Cena k = new Cena("kintsugema", "taturico");
		k.eu().emendas = 5;
		assertEquals(5, auras(k, k.eu()).get("emendas"));
		final Cena e = new Cena("esporacus", "ventisco");
		assertFalse(auras(e, e.eu()).containsKey("sangue_quente"));
		assertFalse(auras(e, e.eu()).containsKey("presa"));
		e.eu().hp /= 3;
		assertEquals(Map.of("sangue_quente", 1, "presa", 1), auras(e, e.eu()), "ferido: ele ferve, e o Oportunista do outro lado mira nele");
		final Cena maior = new Cena("garnaparte", "cocorrego"), menor = new Cena("garnaparte", "ventisco");
		assertEquals(Map.of("valente", 1), auras(maior, maior.eu()));
		assertTrue(auras(menor, menor.eu()).isEmpty(), "ninguém é mais leve que o Ventisco");
		final Cena asa = new Cena("vesperon", "taturico");
		assertFalse(auras(asa, asa.eu()).containsKey("asa"), "a asa dormindo não solta fumaça");
		asa.eu().asa = true;
		assertEquals(1, auras(asa, asa.eu()).get("asa"));
		final Cena s = new Cena("sirenoco", "taturico");
		s.eu().partitura = "DRM";
		assertEquals((1 * 4 + 2) * 4 + 3, auras(s, s.eu()).get("notas"), "as três notas, na ordem");
		final Cena a = new Cena("alvorante", "taturico");
		a.eu().sol = a.eu().lua = false;
		a.eu().eclipse = 0;
		assertFalse(auras(a, a.eu()).containsKey("ceu"));
		a.eu().lua = true;
		assertEquals(1, auras(a, a.eu()).get("ceu"));
		a.eu().eclipse = 2;
		assertEquals(3, auras(a, a.eu()).get("ceu"));
	}

	@Test
	void todaPassivaTemOEstouroDela() {
		for (String id : especies())
			if (!"Passiva a escolher".equals(DadosGaletocraft.get().especie(id).passiva())) // ficha provisória: quem escolhe é o dono
				assertTrue(Efeitos.get().sinais().containsKey("passiva_" + DadosGaletocraft.get().especie(id).passivaId()), "falta o estouro da passiva de " + id);
	}

	/** O servidor só manda nome que o cliente sabe desenhar. */
	@Test
	void oClienteDesenhaTudoQueOServidorManda() throws IOException {
		final String servidor = Files.readString(Path.of("src/main/java/br/galetocraft/rinha/Auras.java"));
		final String cliente = Files.readString(Path.of("src/client/java/br/galetocraft/client/golpe/Permanentes.java"));
		final var nomes = java.util.regex.Pattern.compile("por\\(s, \"([a-z_]+)\"").matcher(servidor);
		int vistos = 0;
		for (; nomes.find(); vistos++)
			assertTrue(cliente.contains("case \"" + nomes.group(1) + "\"") || cliente.contains("\"" + nomes.group(1) + "\""), "o cliente não desenha " + nomes.group(1));
		assertTrue(vistos > 22, "só " + vistos + " nomes");
	}
}
