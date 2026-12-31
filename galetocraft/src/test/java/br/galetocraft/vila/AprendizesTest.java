package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import br.galetocraft.MinecraftLigado;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.comercio.NomesDeGente;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** O aprendiz de cada vila: quem é, o que traz para a Rinha, o que muda a cada encontro e o que diz a quem perde. */
@ExtendWith(MinecraftLigado.class)
class AprendizesTest {
	private static final Path DESENHOS = Path.of("src/main/resources/assets/galetocraft");
	private static final List<String> TAMANHOS = List.of("sitio", "vila", "cidade");
	/** Quantos passeiam na praça, e quantos moram nas casas, de cada tamanho. */
	private static final int[] NA_PRACA = { 1, 3, 5 }, NAS_CASAS = { 6, 12, 37 };

	private static Vila vila(int v, String estilo, String tamanho) {
		return new Vila(new BlockPos(v * 1601 - 200_000, 60 + v % 60, v * -977), estilo, tamanho, Component.empty());
	}

	private static Rivalidade nova(int v) {
		return Rivalidade.nova(GlobalPos.of(Level.OVERWORLD, vila(v, "edo", "vila").praca()), Component.literal("Mitsu"), "edo/edo_aprendiz0");
	}

	private static Guardado galeto(String especie, int nivel) {
		return new Guardado(new UUID(7, especie.hashCode()), especie, Individuo.novo(DadosGaletocraft.get().especie(especie), RandomSource.create(especie.hashCode()), nivel));
	}

	private static List<Guardado> bando(int nivel, String... especies) {
		return Stream.of(especies).map(e -> galeto(e, nivel)).toList();
	}

	private static List<String> quais(List<Guardado> l) {
		return l.stream().map(Guardado::especie).toList();
	}

	// ---------------------------------------------------------------- quem é

	/** Uma roupa que falta deixaria a pessoa sem corpo no jogo. */
	@Test
	void todoPovoTemOsDoisAprendizesComAsTresRoupas() {
		for (PovoDoMundo p : Povos.todos()) {
			assertEquals(6, new HashSet<>(Aprendizes.caras(p)).size(), p.id());
			for (String cara : Aprendizes.caras(p)) {
				assertTrue(Files.exists(DESENHOS.resolve("gente/povos/" + cara.substring(cara.indexOf('/') + 1) + ".geo.json"))
						|| Files.exists(DESENHOS.resolve("gente/povos/" + cara + ".geo.json")), "falta o corpo de " + cara);
				assertTrue(Files.exists(DESENHOS.resolve("textures/entity/povos/" + cara.substring(cara.indexOf('/') + 1) + ".png"))
						|| Files.exists(DESENHOS.resolve("textures/entity/povos/" + cara + ".png")), "falta a roupa de " + cara);
				assertTrue(Aprendizes.ehAprendiz(cara));
				assertEquals(p.id(), Pessoa.povo(cara));
			}
			p.gente().forEach(c -> assertFalse(Aprendizes.ehAprendiz(c.cara()), c.cara()));
		}
	}

	/** Em toda vila há um, com nome que ninguém mais tem lá; o resto da vila é o mesmo com ele ou sem ele. */
	@Test
	void todaVilaTemUmEElaEMesmaSempre() {
		final Set<String> povos = new HashSet<>();
		int mocas = 0, vilas = 0;
		for (String estilo : DadosDaVila.estilos())
			for (int v = 0; v < 120; v++) {
				final Vila vila = vila(vilas, estilo, TAMANHOS.get(v % 3));
				final Vizinhos gente = Vizinhos.de(vila);
				final Pessoa quem = gente.aprendiz();
				assertTrue(Aprendizes.ehAprendiz(quem.cara()), estilo + " " + v + ": " + quem);
				assertEquals(quem, Vizinhos.de(vila).morador(-8));
				if (Povos.de(estilo) != null)
					assertEquals(estilo, quem.povo(), "na vila de um povo ele é dali");
				final Set<String> nomes = new HashSet<>();
				for (int i = 0; i < NA_PRACA[v % 3] + NAS_CASAS[v % 3]; i++) {
					final Pessoa p = gente.morador(i < NA_PRACA[v % 3] ? i - 8 : i - NA_PRACA[v % 3]);
					assertEquals(i == 0, Aprendizes.ehAprendiz(p.cara()), "só um por vila");
					assertTrue(nomes.add(NomesDeGente.semTratamento(p.nome())), estilo + " " + v + ": dois " + p.nome().getString());
				}
				povos.add(quem.povo());
				mocas += quem.cara().endsWith("0") ? 1 : 0;
				vilas++;
			}
		assertEquals(Povos.todos().size(), povos.size(), "de todos os povos: " + povos);
		assertEquals(vilas / 2.0, mocas, vilas * .08, "moças e moços");
	}

	/** Nas vilas de sempre, um povo novo no jogo só muda o aprendiz das vilas que ficarem com ele. */
	@Test
	void povoNovoNaoTrocaOsAprendizesDosOutros() {
		final List<PovoDoMundo> antes = PovosDeMentira.povos(4), depois = PovosDeMentira.povos(5);
		final String novo = depois.getLast().id();
		final Map<String, Integer> quantas = new HashMap<>();
		for (int v = 0; v < 2000; v++) {
			final long s = v * 7_919_317L;
			final String de = Aprendizes.povo(antes, s).id(), para = Aprendizes.povo(depois, s).id();
			assertTrue(para.equals(de) || para.equals(novo), de + " virou " + para);
			quantas.merge(para, 1, Integer::sum);
		}
		quantas.forEach((p, n) -> assertEquals(400, n, 90, p + ": " + quantas));
		assertEquals(5, quantas.size());
		assertNull(Aprendizes.povo(List.of(), 3));
	}

	// ---------------------------------------------------------------- a história

	@Test
	void doisDiasDeTreinoEDepoisUmaRevanchePorDia() {
		Rivalidade r = nova(1);
		assertEquals(0, r.faltam(40), "o primeiro encontro é na hora");
		for (int i = 1; i <= Aprendizes.ENCONTROS; i++) {
			assertFalse(r.ehGalista(), "encontro " + i);
			r = r.mais(i % 2 == 0, 100 + i * 10);
			assertEquals(i, r.encontros());
			assertEquals(i / 2, r.vitorias());
			final int dias = r.ehGalista() ? 1 : Aprendizes.DIAS;
			assertEquals(dias, r.faltam(100 + i * 10));
			assertEquals(1, r.faltam(100 + i * 10 + dias - 1));
			assertEquals(0, r.faltam(100 + i * 10 + dias));
		}
		assertTrue(r.ehGalista());
	}

	/** O tesouro da vila sai uma vez só, na primeira vitória; quem já tinha vencido antes da 0.22 ganha na próxima. */
	@Test
	void oTesouroDaVilaSaiUmaVezSo() {
		Rivalidade r = nova(1).mais(false, 3);
		assertFalse(r.deu(), "perdeu: ainda não");
		r = r.mais(true, 6);
		assertTrue(r.deu() && r.mais(false, 9).deu() && r.vestida().deu());
		final var json = Rivalidade.CODEC.encodeStart(JsonOps.INSTANCE, r).getOrThrow().getAsJsonObject();
		json.remove("deu");
		assertFalse(Rivalidade.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow().deu(), "história de antes: ainda tem o que receber");
	}

	/** A roupa da próxima vez: a de sempre, duas vezes; a do lenço, mais duas; e a de festa no quinto encontro. */
	@Test
	void aRoupaMudaDuasVezes() {
		Rivalidade r = nova(2);
		final List<Integer> roupas = new ArrayList<>();
		for (int i = 0; i < 7; i++) {
			roupas.add(r.vestida().roupa());
			r = r.vestida().mais(true, i * 5);
		}
		assertEquals(List.of(0, 0, 1, 1, 2, 2, 2), roupas);
	}

	@Test
	void aHistoriaDeCadaVilaESoDela() {
		List<Rivalidade> l = List.of();
		for (int v = 0; v < Aprendizes.GUARDA + 20; v++)
			l = Aprendizes.com(l, nova(v));
		assertEquals(Aprendizes.GUARDA, l.size());
		assertEquals(nova(20).vila(), l.getFirst().vila(), "esquece a que não vê há mais tempo");
		l = Aprendizes.com(l, nova(50).mais(true, 9));
		assertEquals(Aprendizes.GUARDA, l.size());
		assertEquals(1, l.getLast().vitorias());
		assertEquals(nova(50).vila(), l.getLast().vila());
	}

	/** O que vai para quem joga cabe no limite do Fabric, e o que fica guardado volta igual. */
	@Test
	void duzentasVilasCabemNoPacote() {
		List<Rivalidade> l = List.of();
		for (int v = 0; v < Aprendizes.GUARDA; v++)
			l = Aprendizes.com(l, nova(v).mais(v % 2 == 0, v).vestida());
		final RegistryFriendlyByteBuf b = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		final StreamCodec<RegistryFriendlyByteBuf, List<Rivalidade>> rede = Rivalidade.NA_REDE.apply(ByteBufCodecs.list(Aprendizes.GUARDA));
		rede.encode(b, l);
		assertTrue(b.readableBytes() <= 16_384, "são " + b.readableBytes() + " bytes");
		final List<Rivalidade> la = rede.decode(b);
		assertEquals(l.stream().map(r -> r.vila() + " " + r.roupa()).toList(), la.stream().map(r -> r.vila() + " " + r.roupa()).toList());
		final var json = Rivalidade.CODEC.listOf().encodeStart(JsonOps.INSTANCE, l).getOrThrow();
		assertEquals(l, Rivalidade.CODEC.listOf().parse(JsonOps.INSTANCE, json).getOrThrow());
	}

	// ---------------------------------------------------------------- o time

	@Test
	void levaSoOTantoDeGaletosQueOJogadorTem() {
		assertEquals(List.of(1, 2, 2, 3, 3, 3), IntStream.range(0, 6).mapToObj(i -> Aprendizes.quantos(3, i)).toList());
		assertEquals(List.of(1, 2, 2, 2, 2, 2), IntStream.range(0, 6).mapToObj(i -> Aprendizes.quantos(2, i)).toList());
		assertEquals(List.of(1, 1, 1, 1, 1, 1), IntStream.range(0, 6).mapToObj(i -> Aprendizes.quantos(1, i)).toList());
	}

	@Test
	void oTimeTemOCompadreEAEspecieQueOJogadorMaisUsa() {
		final List<String> daTerra = DadosDaVila.galetos("edo");
		final Guardado dele = galeto("axococo", 24);
		for (int s = 0; s < 40; s++) {
			final List<Guardado> eu = bando(24, "taturico", "vagalo", "frankoco");
			assertEquals(List.of(dele), Aprendizes.time(eu, "frankoco", dele, daTerra, 0, s), "no primeiro encontro vai só quem anda com ele");
			for (int n = 1; n < 7; n++) {
				final List<Guardado> l = Aprendizes.time(eu, "frankoco", dele, daTerra, n, s);
				assertEquals(quais(l), quais(Aprendizes.time(eu, "frankoco", dele, daTerra, n, s)), "sempre os mesmos");
				assertEquals("frankoco", l.getFirst().especie());
				assertEquals(dele, l.get(1), "o que anda com ele é o mesmo, com o nome dele");
				assertEquals(l.size(), new HashSet<>(quais(l)).size(), "não repete: " + quais(l));
				l.forEach(g -> assertEquals(24, g.individuo().nivel()));
				l.stream().skip(2).forEach(g -> assertTrue(daTerra.contains(g.especie()), g.especie()));
			}
			assertEquals(List.of("axococo"), quais(Aprendizes.time(eu, "axococo", dele, daTerra, 2, s)).subList(0, 1), "se a mais usada é a dele, vai ela na frente");
			assertEquals(dele, Aprendizes.time(eu, "", dele, daTerra, 2, s).getFirst(), "sem Rinha nenhuma, a dele");
		}
	}

	@Test
	void lembraQuemLutouMaisEALendaNaoConta() {
		List<String> l = Aprendizes.maisEstes(List.of(), List.of("vagalo", "axococo", "quetzalcoco"));
		assertEquals(List.of("vagalo", "axococo"), l);
		assertEquals("axococo", Aprendizes.maisUsada(l), "no empate, a última");
		l = Aprendizes.maisEstes(l, List.of("vagalo"));
		assertEquals("vagalo", Aprendizes.maisUsada(l));
		for (int i = 0; i < 9; i++)
			l = Aprendizes.maisEstes(l, List.of("wukoco", "taturico", "corveu"));
		assertEquals(12, l.size());
		assertEquals("corveu", Aprendizes.maisUsada(l));
		assertEquals("", Aprendizes.maisUsada(List.of()));
	}

	// ---------------------------------------------------------------- o que ele diz

	/** Cada dica sai das contas da Rinha: o galeto que ele aponta é mesmo forte contra um dos dele, e não lutou. */
	@Test
	void aDicaNuncaMente() {
		final List<String> todas = new ArrayList<>();
		DadosGaletocraft.get().especies().forEach(e -> todas.add(e.id()));
		final RandomSource sorte = RandomSource.create(5);
		int mandou = 0, elemento = 0;
		for (int i = 0; i < 600; i++) {
			Collections.shuffle(todas, new Random(sorte.nextLong()));
			final List<Guardado> eu = bando(20 + sorte.nextInt(10), todas.subList(0, 1 + sorte.nextInt(6)).toArray(String[]::new));
			final List<Guardado> lutaram = eu.subList(0, Math.min(eu.size(), 1 + sorte.nextInt(3)));
			final List<Especie> dele = todas.subList(8, 9 + sorte.nextInt(3)).stream().map(DadosGaletocraft.get()::especie).toList();
			final Component dica = Aprendizes.dica(eu, lutaram, dele);
			if (dica == null) { // contra quem nenhum elemento bate mais forte (Escuridão e Gelo juntos), ele não inventa
				assertTrue(dele.stream().allMatch(e -> br.galetocraft.dados.Vantagem.cuidadoCom(e).isEmpty()), "sempre há o que dizer contra " + dele.stream().map(Especie::id).toList());
				continue;
			}
			final var texto = (TranslatableContents) dica.getContents();
			final String contra = (String) texto.getArgs()[1];
			final Especie alvo = dele.stream().filter(e -> e.nome().equals(contra)).findFirst().orElseThrow();
			if (texto.getKey().endsWith("mande")) {
				final String nome = ((Component) texto.getArgs()[0]).getString();
				final Guardado g = eu.stream().filter(x -> DadosGaletocraft.get().especie(x.especie()).nome().equals(nome)).findFirst().orElseThrow();
				assertFalse(lutaram.contains(g), nome + " lutou");
				assertTrue(DadosGaletocraft.get().especie(g.especie()).elementos().stream().anyMatch(e -> Regras.multiplicadorElemental(DadosGaletocraft.get(), e, alvo) > 1), nome + " contra " + contra);
				mandou++;
			} else {
				final String chave = ((TranslatableContents) ((Component) texto.getArgs()[0]).getContents()).getKey();
				final var e = Elemento.valueOf(chave.substring(chave.lastIndexOf('.') + 1).toUpperCase(Locale.ROOT));
				assertTrue(Regras.multiplicadorElemental(DadosGaletocraft.get(), e, alvo) > 1, e + " contra " + contra);
				elemento++;
			}
		}
		assertTrue(mandou > 60 && elemento > 60, mandou + " e " + elemento);
	}

	@Test
	void temFalaParaCadaEncontro() {
		final List<Guardado> um = bando(9, "vagalo"), tres = bando(9, "taturico", "vagalo", "axococo");
		Rivalidade r = nova(4);
		final Set<String> chaves = new HashSet<>();
		for (int i = 0; i < 12; i++) {
			for (List<Guardado> time : List.of(um, tres))
				for (String mais : List.of("", "vagalo", "taturico"))
					chaves.add(((TranslatableContents) Aprendizes.fala(r, time, mais).getContents()).getKey());
			r = r.mais(true, i);
		}
		for (String nome : List.of("convite", "perdeu", "ganhou"))
			for (int i = 1; i <= (nome.equals("convite") ? Aprendizes.CONVITES : nome.equals("perdeu") ? Aprendizes.PERDEU : Aprendizes.GANHOU); i++)
				chaves.add("galetocraft.aprendiz." + nome + "." + i);
		assertEquals(5 + 2 + 1 + Aprendizes.REVANCHES + Aprendizes.CONVITES + Aprendizes.PERDEU + Aprendizes.GANHOU, chaves.size(), "" + chaves);
		for (Lingua l : Lingua.values())
			chaves.forEach(k -> assertTrue(l.textos().containsKey(k), l + " não tem " + k));
	}

	// ---------------------------------------------------------------- os prêmios

	@Test
	void aFitaDeCadaPovoTemDesenhoETexto() {
		final Set<String> desenhos = new HashSet<>();
		for (PovoDoMundo p : Povos.todos()) {
			final String fita = Aprendizes.fita(p.id());
			assertTrue(Trofeus.TODOS.contains(fita), "falta a fita em ferramentas/estandartes/povos.py: " + p.id());
			for (Lingua l : Lingua.values()) {
				assertTrue(l.textos().containsKey("galetocraft.estandarte.como." + fita), l + " " + fita);
				assertTrue(desenhos.add(l + l.textos().get("galetocraft.estandarte.desenho." + fita)), "dois desenhos com o mesmo nome: " + fita);
			}
		}
		Trofeus.TODOS.stream().filter(t -> t.startsWith("povo_")).forEach(t -> assertNotEquals(null, Povos.de(t.substring(5)), t + " é de um povo que não há"));
	}
}
