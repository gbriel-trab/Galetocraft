package br.galetocraft.galista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.Descobertas.Registro;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.RandomSource;

/** O segredo que o galista conta quando perde: de quem ele fala e como a frase sai nas duas línguas. */
class PistasTest {
	private static final RandomSource RND = RandomSource.create(4);
	private static final Pistas.Agora DIA = new Pistas.Agora(true, false, false), NOITE = new Pistas.Agora(false, false, false);
	private static final List<Especie> TODAS = IntStream.rangeClosed(1, DadosGaletocraft.get().totalEspecies()).mapToObj(DadosGaletocraft.get()::especie).toList();

	/** O jogador já capturou, só encontrou ou ainda não viu cada espécie; e tem estas pistas guardadas. */
	private static Descobertas sabe(List<String> capturou, List<String> encontrou, String... pistas) {
		final Map<String, Registro> m = new HashMap<>();
		encontrou.forEach(e -> m.put(e, new Registro(false, List.of(), List.of())));
		capturou.forEach(e -> m.put(e, new Registro(true, List.of(), List.of())));
		final Map<String, String> p = new HashMap<>();
		for (String e : pistas)
			p.put(e, "Zefa");
		return new Descobertas(m, p);
	}

	private static List<String> todasMenos(String... fora) {
		return TODAS.stream().map(Especie::id).filter(e -> !Arrays.asList(fora).contains(e)).toList();
	}

	private static String escolhida(Descobertas d, Pistas.Agora agora) {
		final Especie e = Pistas.escolher(TODAS, d, agora, RND);
		return e == null ? null : e.id();
	}

	/** Todas as espécies que saem em muitos sorteios iguais. */
	private static List<String> saem(Descobertas d, Pistas.Agora agora) {
		return IntStream.range(0, 300).mapToObj(i -> escolhida(d, agora)).distinct().sorted().toList();
	}

	@Test
	void quemNuncaViuNadaOuvePrimeiroDosCaipirasQueDaParaAcharAgora() {
		final List<String> caipirasDeDia = TODAS.stream().filter(e -> "Comum".equals(e.raridade()) && !"noite".equals(Pistas.morada(e.id()).horario())).map(Especie::id).sorted().toList();
		assertEquals(caipirasDeDia, saem(Descobertas.VAZIA, DIA));
		assertFalse(caipirasDeDia.contains("vagalo"), "o Vagaló é da noite");
		assertTrue(saem(Descobertas.VAZIA, NOITE).contains("vagalo"));
	}

	@Test
	void primeiroQuemNuncaFoiVistoDepoisQuemSoFoiVisto() {
		// só falta ver um Encantado; o resto dos Caipiras foi visto e não capturado
		assertEquals(List.of("cocorak"), saem(sabe(List.of(), todasMenos("cocorak", "quetzalcoco")), DIA));
		// tudo visto: agora sim, um que não capturou, e de novo o Caipira antes
		assertEquals(List.of("taturico"), saem(sabe(todasMenos("taturico", "cocorak"), List.of("taturico", "cocorak")), DIA));
	}

	@Test
	void naoRepetePistaEnquantoHouverOutraParaContar() {
		final Descobertas d = sabe(todasMenos("taturico", "vagalo", "cocorak"), List.of(), "taturico");
		assertEquals(List.of("vagalo"), saem(d, DIA), "o Caipira da noite vem antes do Encantado, mesmo de dia");
		assertEquals(List.of("cocorak"), saem(sabe(todasMenos("taturico", "vagalo", "cocorak"), List.of(), "taturico", "vagalo"), DIA));
		assertEquals(List.of("taturico"), saem(sabe(todasMenos("taturico"), List.of(), "taturico"), DIA), "sem outra, repete a que tem");
	}

	@Test
	void oQuetzalcocoSoQuandoNaoFaltaMaisNinguem() {
		assertEquals(List.of("cocorak"), saem(sabe(todasMenos("quetzalcoco", "cocorak"), List.of("cocorak"), "cocorak"), DIA), "até um já visto e com pista vem antes");
		assertEquals(List.of("quetzalcoco"), saem(sabe(todasMenos("quetzalcoco"), List.of()), DIA));
	}

	@Test
	void quemTemTodosSoOuveElogio() {
		assertNull(escolhida(sabe(todasMenos(), List.of()), DIA));
	}

	@Test
	void deRinhaEmRinhaAsPistasSaemDaMaisFacilParaAMaisDificil() {
		// o jogador vence sempre e nunca vai atrás de ninguém
		Descobertas d = Descobertas.VAZIA;
		final List<String> ordem = new ArrayList<>();
		for (int i = 0; i < 60; i++) {
			final String e = escolhida(d, DIA);
			ordem.add(e);
			final Map<String, String> p = new HashMap<>(d.pistas());
			p.put(e, "Chico");
			d = new Descobertas(d.especies(), p);
		}
		assertEquals(37, ordem.subList(0, 37).stream().distinct().count(), "nenhuma se repete antes de todas saírem");
		assertEquals("vagalo", ordem.get(14), "o Caipira da noite, depois dos quatorze que dá para achar de dia");
		assertEquals("Raro", DadosGaletocraft.get().especie(ordem.get(15)).raridade(), "os Raçudos, depois dos quinze Caipiras");
		assertEquals("abissolume", ordem.get(21), "o Raçudo da noite, depois dos seis de dia");
		assertEquals("Épico", DadosGaletocraft.get().especie(ordem.get(22)).raridade());
		assertEquals("Mítico", DadosGaletocraft.get().raridadeDaFamilia(DadosGaletocraft.get().especie(ordem.get(36))), "por último, os Encantados e os filhotes deles");
		assertTrue(java.util.Collections.disjoint(ordem, List.of("quetzalcoco", "wukoco", "nidharok")), "as Lendas ficam de fora enquanto faltar outro");
	}

	@Test
	void aFraseDeCadaEspecieSaiInteiraNasDuasLinguas() {
		assertEquals(51, TODAS.size());
		for (Especie e : TODAS)
			for (Lingua l : Lingua.values()) {
				final String t = ler(Pistas.texto(e), l);
				assertTrue(t.contains(e.nome()), t);
				assertFalse(t.contains("galetocraft.") || t.contains("minecraft") || t.contains("%") || t.contains("null"), t);
				assertTrue(t.endsWith(".") && !t.contains("..") && !t.contains("  "), t);
				assertTrue(t.length() < 170, "cabe no balão: " + t);
				if (l == Lingua.PT)
					assertTrue(t.startsWith(List.of("esporoco", "sirenoco", "oleana", "medusiria").contains(e.id()) ? "A " : "O "), t);
			}
	}

	@Test
	void asFrasesDoCartao() {
		assertEquals("O Axococó mora no brejo, no manguezal e na beira do rio. Qualquer hora serve.", pt("axococo"));
		assertEquals("Axococó lives in the swamp, in the mangrove swamp and by the river. Any time will do.", en("axococo"));
		assertEquals("A Sirenocó mora no mar e na praia. Só vem num evento: o mapa avisa.", pt("sirenoco"));
		assertEquals("O Cocórak mora no deserto. Só vem num evento: o mapa avisa.", pt("cocorak"));
		assertTrue(pt("renacoco").contains(", lá no Nether."), pt("renacoco"));
		assertTrue(en("renacoco").contains(", down in the Nether."), en("renacoco"));
		assertTrue(pt("quetzalcoco").endsWith("Só aparece na tempestade. E só para quem tem galetos de 6 elementos."), pt("quetzalcoco"));
		assertTrue(pt("wukoco").endsWith("Só aparece de dia, quando uma tempestade termina. E só para quem tem um galeto de nível 50."), pt("wukoco"));
		assertTrue(pt("vagalo").endsWith("Só aparece de noite."), pt("vagalo"));
		assertEquals("O Tartugalo mora na praia e no mar quente. Qualquer hora serve.", pt("tartugalo"));
		assertTrue(pt("nidharok").contains(", lá no Nether.") && pt("nidharok").endsWith("E só para quem tem um galeto de nível 50."), pt("nidharok"));
	}

	@Test
	void todoBiomaDosHabitatsTemNomeNosso() {
		for (Especie e : TODAS)
			for (String b : Pistas.morada(e.id()).biomas())
				for (Lingua l : Lingua.values())
					assertTrue(l.textos().containsKey("galetocraft.pista.lugar." + Pistas.nome(b)), b);
	}

	@Test
	void asFrasesNumeradasExistemNasDuasLinguas() {
		final Map<String, Integer> quantas = Map.of("desafio", Galistas.DESAFIOS, "recusa", Galistas.RECUSAS, "cansou", Galistas.CANSOU,
				"abertura", Galistas.ABERTURAS, "perdeu", Galistas.PERDEU, "ganhou", Galistas.GANHOU);
		for (Lingua l : Lingua.values())
			quantas.forEach((tipo, n) -> {
				for (int i = 1; i <= n; i++)
					assertTrue(l.textos().containsKey("galetocraft.galista." + tipo + "." + i), tipo + " " + i);
				assertFalse(l.textos().containsKey("galetocraft.galista." + tipo + "." + (n + 1)), "frase que nunca sai: " + tipo + " " + (n + 1));
			});
		// uma das oito diz o nome de um dos galetos dele
		assertEquals(1, IntStream.rangeClosed(1, Galistas.DESAFIOS).filter(i -> Lingua.PT.textos().get("galetocraft.galista.desafio." + i).contains("%s")).count());
	}

	@Test
	void descobertasAntigasAbremSemPistasEAsPistasVaoEVoltam() {
		final JsonObject antigo = JsonParser.parseString("{\"especies\":{\"taturico\":{\"capturada\":true}}}").getAsJsonObject();
		final Descobertas d = Descobertas.CODEC.parse(JsonOps.INSTANCE, antigo).getOrThrow();
		assertEquals(Map.of(), d.pistas());
		assertTrue(d.especies().get("taturico").capturada());
		final Descobertas com = new Descobertas(d.especies(), Map.of("axococo", "Dona Nenê"));
		assertEquals(com, Descobertas.CODEC.parse(JsonOps.INSTANCE, Descobertas.CODEC.encodeStart(JsonOps.INSTANCE, com).getOrThrow()).getOrThrow());
	}

	private static String pt(String especie) {
		return ler(Pistas.texto(DadosGaletocraft.get().especie(especie)), Lingua.PT);
	}

	private static String en(String especie) {
		return ler(Pistas.texto(DadosGaletocraft.get().especie(especie)), Lingua.EN);
	}

	/** A frase como o jogador lê nesta língua (fora do jogo não há idioma carregado). */
	private static String ler(Component c, Lingua l) {
		final StringBuilder s = new StringBuilder();
		if (c.getContents() instanceof TranslatableContents t)
			s.append(String.format(l.textos().getOrDefault(t.getKey(), t.getKey()), Arrays.stream(t.getArgs()).map(a -> a instanceof Component x ? ler(x, l) : a).toArray()));
		else if (c.getContents() instanceof PlainTextContents t)
			s.append(t.text());
		c.getSiblings().forEach(x -> s.append(ler(x, l)));
		return s.toString();
	}
}
