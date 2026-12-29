package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Suportes;

/**
 * As promessas da revisão de 22/12/2026: números da régua, texto igual à regra, nenhum golpe repetido e todo golpe
 * funcionando no motor de verdade.
 */
class RevisaoTest {
	/** Cada golpe que alguém aprende, uma vez. */
	private static Map<String, Aprendizado.Item> golpes() {
		final Map<String, Aprendizado.Item> m = new LinkedHashMap<>();
		for (int n = 1; n <= DadosGaletocraft.get().totalEspecies(); n++)
			Stream.concat(Aprendizado.get().porNivel(n).stream(), Aprendizado.get().porMestre(n).stream()).forEach(i -> m.putIfAbsent(i.id(), i));
		return m;
	}

	private static boolean ataque(Aprendizado.Item i) {
		return "fisico".equals(i.categoria()) || "magico".equals(i.categoria());
	}

	@Test
	void numerosDaRegua() {
		final Set<Integer> porcentos = Set.of(5, 10, 25, 50, 100), folegos = Set.of(10, 20, 30, 40, 50);
		final Pattern pct = Pattern.compile("(\\d+)%"), fol = Pattern.compile("(\\d+) de fôlego");
		assertTrue(golpes().size() > 270, "golpes: " + golpes().size());
		golpes().forEach((id, i) -> {
			assertNotNull(i.energia(), id);
			assertEquals(0, i.energia() % 10, i.nome() + ": fôlego de 10 em 10");
			for (Matcher m = pct.matcher(i.descricao()); m.find();)
				assertTrue(porcentos.contains(Integer.parseInt(m.group(1))), i.nome() + ": " + m.group());
			for (Matcher m = fol.matcher(i.descricao()); m.find();)
				assertTrue(folegos.contains(Integer.parseInt(m.group(1))), i.nome() + ": " + m.group());
			// só as Penas de Brasa (3 acertos) fogem do 10 em 10
			if (ataque(i))
				assertTrue(i.poder() % 5 == 0 && i.poder() >= 25 && i.poder() <= 150, i.nome() + ": poder " + i.poder());
		});
	}

	@Test
	void textosCurtosESemTermosDoBanco() {
		golpes().forEach((id, i) -> {
			assertFalse(i.descricao().isBlank(), id);
			assertTrue(i.descricao().length() <= 145, i.nome() + ": " + i.descricao().length() + " letras");
			for (String termo : List.of("HP", "Velocidade", "Queimadura", "Paralisia", "energia", "turno", " AtF", " AtM", " DfF", " DfM"))
				assertFalse(i.descricao().contains(termo), i.nome() + " usa " + termo);
		});
		for (int n = 1; n <= DadosGaletocraft.get().totalEspecies(); n++)
			for (Golpe g : DadosGaletocraft.get().golpes(n))
				if (g.original() && golpes().containsKey(g.id()))
					assertEquals(golpes().get(g.id()).descricao(), g.descricao(), g.nome() + ": original e grade com textos diferentes");
	}

	/** O texto do cartão é o da regra que o motor executa (os dois saem da mesma linha de revisao_golpes.py). */
	@Test
	void textoIgualARegra() {
		golpes().forEach((id, i) -> {
			final JsonObject r = ataque(i) ? Suportes.get().ataque(id) : Suportes.get().efeito(id);
			if (r != null)
				assertEquals(r.get("texto").getAsString(), i.descricao(), i.nome());
			else
				// fora dos dois arquivos: Concentração, golpe simples, golpe que só tem a chance de estado e os ligados pelo id em Especiais
				assertTrue(Set.of("concentracao", "gc019o004", "gc020o004", "gc024o003", "ORIG_ARPEJO", "ORIG_CONTRAPONTO").contains(id) || i.estado() != null || i.descricao().startsWith("Golpe simples"), i.nome() + " sem regra");
		});
	}

	@Test
	void nenhumGolpeRepetido() {
		final Map<String, String> visto = new LinkedHashMap<>();
		final List<String> repetidos = new ArrayList<>();
		golpes().forEach((id, i) -> {
			final String chave = i.elemento() + "|" + i.categoria() + "|" + i.descricao();
			final String outro = visto.putIfAbsent(chave, i.nome());
			if (outro != null)
				repetidos.add(outro + " = " + i.nome());
		});
		assertEquals(List.of(), repetidos);
	}

	/** Quem ensina o mesmo tipo de golpe em outro elemento pode repetir a ideia, mas não a conta: mais fôlego, mais força. */
	@Test
	void regraDeOuroDoPoder() {
		golpes().forEach((id, i) -> {
			if (ataque(i) && i.descricao().startsWith("Golpe simples"))
				assertEquals(i.energia() + 50, i.poder(), i.nome());
		});
		assertEquals(120, golpes().get("G090").poder()); // Investida de Terreiro: 50 de fôlego e recuo
		assertEquals(60, golpes().get("G091").poder()); // Quebra-Postura: 30 de fôlego e abre a guarda
	}

	/** Todo golpe de toda grade roda no motor, contra todas as espécies, com e sem sorte, estado e clima. */
	@Test
	void todoGolpeRodaNoMotor() {
		final List<String> especies = new ArrayList<>();
		for (int n = 1; n <= DadosGaletocraft.get().totalEspecies(); n++)
			especies.add(DadosGaletocraft.get().especie(n).id());
		final List<String> estados = new ArrayList<>(List.of("", "Queimadura", "Envenenamento", "Afogamento", "Tontura", "Paralisia", "Congelamento"));
		final List<String> climas = List.of("", "ensolarado", "chuva", "ventania", "tempestade_areia", "santuario_raizes", "santuario_raios", "nevasca", "santuario_sombras");
		int k = 0, usados = 0;
		for (int n = 1; n <= especies.size(); n++) {
			final Especie e = DadosGaletocraft.get().especie(n);
			for (Aprendizado.Item it : Stream.concat(Aprendizado.get().porNivel(n).stream(), Aprendizado.get().porMestre(n).stream()).toList()) {
				for (int volta = 0; volta < 4; volta++) {
					k++;
					final Cena c = new Cena(e.id() + "+cocorrego+taturico", especies.get(k % especies.size()) + "+pirococo+espinhoco");
					final JsonObject sup = Suportes.get().efeito(it.id());
					if (volta % 2 == 0 && !climas.get(k % climas.size()).isEmpty())
						c.rinha.campo.invocar(climas.get(k % climas.size()));
					if (sup != null && sup.has("exige"))
						for (String chave : List.of("clima", "santuario"))
							if (sup.getAsJsonObject("exige").has(chave))
								c.rinha.campo.invocar(sup.getAsJsonObject("exige").get(chave).getAsString());
					c.dado.valor = volta < 2 ? Cena.NUNCA : 0.3;
					c.ele().estado = estados.get(k % estados.size()).isEmpty() ? null : estados.get(k % estados.size());
					c.uso(it.id());
					usados++;
					assertTrue(c.narracao.size() > 0, it.nome());
					if (!c.rinha.encerrada() && c.eu().vivo() && c.ele().vivo())
						c.usa("G085");
					for (int f = 0; f < 5 && !c.rinha.encerrada() && !c.rinha.trocaObrigatoria(); f++)
						c.fimDaRodada();
					for (String linha : c.narracao)
						assertFalse(linha.contains("Queimadura") || linha.contains("Paralisia") || linha.contains("null"), it.nome() + ": " + linha);
				}
			}
		}
		assertTrue(usados > 2000, "usos: " + usados);
	}
}
