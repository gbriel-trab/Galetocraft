package br.galetocraft.desafio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.MinecraftLigado;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Memoria;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.desafio.Chave.Vaga;
import br.galetocraft.desafio.TacaBlock.Fita;
import br.galetocraft.desafio.TacaBlock.Gravado;
import br.galetocraft.rinha.Mote;
import br.galetocraft.texto.Textos.Lingua;
import br.galetocraft.vila.Competidores;
import br.galetocraft.vila.Competidores.Competidor;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.Pessoa;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.Povos;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** A Copa dos Espantalhos: a chave de oito, quem compete, os motes, os prêmios e o que fica gravado na taça. */
@ExtendWith(MinecraftLigado.class)
class CopaTest {
	private static final Path ASSETS = Path.of("src/main/resources/assets/galetocraft");
	private static final UUID ZECA = new UUID(1, 2);

	private static Chave nova(String estilo, long semente) {
		final Random sorte = new Random(semente);
		return Chave.nova(new Vaga("Zeca", "", 0, Optional.of(ZECA), List.of()), Competidores.chamar(estilo, 7, sorte).stream().map(c -> Vaga.daVila(c, sorte)).toList(),
				CopaRegras.N.sortearMotes(sorte), sorte);
	}

	/** Resolve as lutas dos outros, sempre pelo primeiro dos dois ou sempre pelo segundo, e conta quantas foram. */
	private static Chave asDosOutros(Chave c, int lado, int[] quantas) {
		while (c.porConta() != Chave.FALTA) {
			final int[] l = c.lados(c.porConta());
			assertTrue(l[0] > 0 && l[1] > 0, "uma luta de quem joga se resolveu sozinha: " + c.venceu());
			c = c.com(c.porConta(), l[lado]);
			quantas[0]++;
		}
		return c;
	}

	@Test
	void quemVenceAsTresEOCampeao() {
		for (int lado = 0; lado < 2; lado++) {
			Chave c = nova("edo", 3);
			final int[] quantas = { 0 };
			final Set<Integer> contra = new HashSet<>();
			for (int f = 0; f < Chave.FASES; f++) {
				assertEquals(f, c.vencidas());
				assertTrue(c.viva());
				assertEquals(Chave.FALTA, c.porConta(), "as da fase só se resolvem depois da sua");
				assertTrue(contra.add(c.adversario()), "lutou duas vezes com a mesma pessoa");
				c = asDosOutros(c.com(Chave.minha(f), 0), lado, quantas);
			}
			assertEquals(4, quantas[0], "três quartas e uma semifinal são dos outros");
			assertEquals(0, c.campeao());
			assertFalse(c.viva());
			assertFalse(c.caiu());
			assertEquals(Chave.FALTA, c.adversario());
		}
	}

	@Test
	void quemCaiVeACopaChegarAoFim() {
		for (int cai = 0; cai < Chave.FASES; cai++) {
			Chave c = nova("nilo", 5);
			final int[] quantas = { 0 };
			for (int f = 0; f < cai; f++)
				c = asDosOutros(c.com(Chave.minha(f), 0), 1, quantas);
			c = c.com(Chave.minha(cai), c.adversario());
			assertTrue(c.caiu());
			assertFalse(c.viva());
			assertEquals(cai, c.vencidas());
			c = asDosOutros(c, 0, quantas);
			assertTrue(c.campeao() > 0, "a taça ficou sem dono: " + c.venceu());
			assertEquals(Chave.LUTAS - cai - 1, quantas[0]);
			assertFalse(c.venceu().contains(Chave.FALTA));
		}
	}

	@Test
	void aChaveVoltaInteiraDoArquivo() {
		final Chave c = nova("kassena", 8).com(0, 0);
		final Chave volta = Chave.CODEC.parse(JsonOps.INSTANCE, Chave.CODEC.encodeStart(JsonOps.INSTANCE, c).getOrThrow()).getOrThrow();
		assertEquals(c.venceu(), volta.venceu());
		assertEquals(c.motes(), volta.motes());
		assertEquals(c.vagas().stream().map(Vaga::nome).toList(), volta.vagas().stream().map(Vaga::nome).toList());
		assertEquals(c.vagas().stream().map(Vaga::cara).toList(), volta.vagas().stream().map(Vaga::cara).toList());
		assertEquals(c.vagas().stream().map(v -> v.trio().stream().map(Guardado::especie).toList()).toList(), volta.vagas().stream().map(v -> v.trio().stream().map(Guardado::especie).toList()).toList());
		assertTrue(volta.inteira());
	}

	/** Uma espécie que saiu do jogo, ou uma chave de outra versão: começa outra, em vez de derrubar o mundo. */
	@Test
	void aChaveQuebradaNaoServe() {
		final Chave c = nova("estepe", 1);
		assertTrue(c.inteira());
		final Vaga v = c.vagas().get(3);
		final List<Vaga> vagas = new ArrayList<>(c.vagas());
		final Guardado g = v.trio().getFirst();
		vagas.set(3, new Vaga(v.nome(), v.cara(), v.corpo(), v.amigo(), List.of(new Guardado(g.id(), "sumido", g.individuo()))));
		assertFalse(new Chave(vagas, c.motes(), c.venceu()).inteira());
		assertFalse(new Chave(c.vagas().subList(0, 4), c.motes(), c.venceu()).inteira());
		assertFalse(new Chave(c.vagas(), c.motes().subList(0, 1), c.venceu()).inteira());
		assertFalse(new Chave(c.vagas(), c.motes(), List.of(0)).inteira());
	}

	@Test
	void vemGenteDeTodoPovo() {
		final int povos = Povos.todos().size();
		for (String estilo : Stream.concat(Stream.of("fazenda", "praia", "rio", "colonia", "sertao", "serra"), Povos.todos().stream().map(PovoDoMundo::id)).toList())
			for (int semente = 0; semente < 30; semente++) {
				final List<Competidor> l = Competidores.chamar(estilo, 7, new Random(semente));
				assertEquals(7, l.size());
				assertEquals(Povos.de(estilo) == null ? "" : estilo, Pessoa.povo(l.getFirst().pessoa().cara()), "o primeiro é da casa");
				assertEquals(7, l.stream().map(c -> c.pessoa().cara() + c.pessoa().corpo()).distinct().count(), estilo + ": o mesmo rosto duas vezes");
				assertEquals(7, l.stream().map(c -> c.pessoa().nome().getString()).distinct().count(), estilo + ": o mesmo nome duas vezes");
				assertTrue(l.stream().map(c -> Pessoa.povo(c.pessoa().cara())).distinct().count() >= Math.min(6, povos), estilo + ": povos de menos");
				for (Competidor c : l) {
					assertTrue(Files.exists(ASSETS.resolve("textures/gui/rosto/" + rosto(c.pessoa()) + ".png")), "sem rosto na chave: " + rosto(c.pessoa()));
					final PovoDoMundo povo = Povos.de(Pessoa.povo(c.pessoa().cara()));
					assertTrue(povo == null || povo.gente().stream().filter(x -> x.cara().equals(c.pessoa().cara())).noneMatch(PovoDoMundo.Corpo::crianca), "criança na Copa");
					final List<Guardado> time = CopaRegras.time(c.galetos(), new Random(semente));
					assertEquals(3, time.stream().map(Guardado::especie).distinct().count(), estilo + ": três galetos diferentes");
				}
			}
	}

	private static String rosto(Pessoa p) {
		return p.cara().isEmpty() ? "morador_" + p.corpo() : p.cara().substring(p.cara().indexOf('/') + 1);
	}

	@Test
	void todoCorpoTemRosto() {
		final List<String> faltam = new ArrayList<>();
		Povos.todos().forEach(p -> p.gente().forEach(c -> faltam.add(rosto(new Pessoa(Oficio.MORADOR, 0, c.cara(), net.minecraft.network.chat.Component.empty())))));
		IntStream.range(0, Oficio.MORADOR.corpos).forEach(i -> faltam.add("morador_" + i));
		faltam.add("copa_0");
		faltam.removeIf(r -> Files.exists(ASSETS.resolve("textures/gui/rosto/" + r + ".png")));
		assertTrue(faltam.isEmpty(), "rode ferramentas/gerar_copa.py: falta o rosto de " + faltam);
		assertTrue(Files.exists(ASSETS.resolve("gente/povos/copa_0.geo.json")), "o corpo do espantalho");
	}

	/** O amigo que não está ali: o Bando é o dele, no nível de quem joga, e sem nada que aponte para o galeto de verdade. */
	@Test
	void aCopiaLutaNoSeuNivel() {
		final List<Guardado> trio = CopaRegras.time(List.of("taturico", "vagalo", "castoroco"), new Random(1)).stream()
				.map(g -> new Guardado(g.id(), g.especie(), g.individuo(), Memoria.NOVA.comApelido("Trovão"))).toList();
		final Vaga v = Vaga.de(ZECA, "Bia", trio);
		assertTrue(v.copia());
		assertEquals(Chave.ESPANTALHO, v.pessoa().cara());
		assertEquals("Bia", v.pessoa().nome().getString());
		for (int nivel : new int[] { 1, 37, 100 })
			for (Guardado g : CopaRegras.noNivel(v.trio(), nivel)) {
				assertEquals(nivel, g.individuo().nivel());
				assertEquals("Trovão", g.memoria().apelido());
			}
		assertEquals(1, v.trio().getFirst().individuo().nivel(), "a cópia guardada não muda");
	}

	@Test
	void osMotesSaoTresDiferentesENenhumBarraGaleto() {
		final Set<Mote> saem = new HashSet<>();
		for (int i = 0; i < 200; i++) {
			final List<Mote> l = CopaRegras.N.sortearMotes(new Random(i));
			assertEquals(Chave.FASES, l.stream().distinct().count());
			saem.addAll(l);
		}
		assertEquals(Set.copyOf(CopaRegras.N.motes()), saem);
		saem.forEach(m -> assertFalse(m.deEntrada() || m == Mote.DUPLA, m + " muda quem pode lutar"));
		assertEquals(Chave.FASES, CopaRegras.N.fases().size());
		assertEquals(7, CopaRegras.N.semana(), "uma semana do jogo, como na ficha aprovada");
	}

	@Test
	void osPremiosExistem() {
		final Map<String, Map<String, Integer>> p = CopaRegras.N.premios();
		assertEquals(Set.of("semifinal", "vice", "escolha_do_vice", "escolha_do_campeao", "sem_estatua"), p.keySet());
		assertEquals(2, p.get("escolha_do_vice").size());
		assertEquals(3, p.get("escolha_do_campeao").size());
		p.forEach((premio, coisas) -> coisas.forEach((id, n) -> {
			assertTrue(n >= 1 && n <= 16, premio + " " + id);
			assertTrue(Set.of("prato", "adereco", "marmita").contains(id) || BuiltInRegistries.ITEM.containsKey(GaletocraftMod.id(id)), premio + " dá o que não existe: " + id);
		}));
	}

	@Test
	void aTacaGuardaQuemGanhou() throws Exception {
		final Gravado g = Gravado.de("Zeca", CopaRegras.time(List.of("vagalo", "taturico", "axococo"), new Random(2)).getFirst());
		assertEquals(g, Gravado.CODEC.parse(JsonOps.INSTANCE, Gravado.CODEC.encodeStart(JsonOps.INSTANCE, g).getOrThrow()).getOrThrow());
		assertFalse(g.vazio());
		assertTrue(Gravado.NINGUEM.vazio());
		assertEquals(DadosGaletocraft.get().especie(g.especie()).nome(), g.galeto());
		assertEquals("Trovão", new Gravado("Zeca", "vagalo", "Trovão").galeto());
		for (Especie e : DadosGaletocraft.get().especies())
			assertNotEquals(Fita.NEUTRO, Fita.de(e.id()), e.id());
		assertEquals(Fita.NEUTRO, Fita.de("sumido"));
		final JsonObject estados = JsonParser.parseString(Files.readString(ASSETS.resolve("blockstates/taca_da_copa.json"))).getAsJsonObject().getAsJsonObject("variants"),
				item = JsonParser.parseString(Files.readString(ASSETS.resolve("items/taca_da_copa.json"))).getAsJsonObject();
		for (Fita f : Fita.values()) {
			for (Direction d : Direction.Plane.HORIZONTAL)
				assertNotNull(estados.get("facing=" + d.getSerializedName() + ",fita=" + f.getSerializedName()), f + " " + d);
			assertTrue(f == Fita.NEUTRO || item.toString().contains("\"" + f.getSerializedName() + "\""), "a taça no inventário não tem a fita " + f); // sem fita = o desenho padrão
		}
	}

	/** Cada fase tem os textos dela, nas duas línguas. */
	@Test
	void todaFaseTemTexto() {
		for (Lingua l : Lingua.values()) {
			for (String f : Chave.NOMES)
				for (String c : List.of("fase.", "abertura.", "venceu."))
					assertTrue(l.textos().containsKey("galetocraft.copa." + c + f), l + " " + c + f);
			for (String c : List.of("premio.semifinal", "premio.vice", "premio.campeao", "premio.campeao.sem_estatua", "tela.premio.semifinal", "tela.premio.vice", "tela.premio.campeao"))
				assertTrue(l.textos().containsKey("galetocraft.copa." + c), l + " " + c);
		}
	}
}
