package br.galetocraft.vila.passagem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.LongStream;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.casa.ColoFichas;
import br.galetocraft.comercio.NomesDeGente;
import br.galetocraft.vila.Oficio;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/** Que dia é dia de quem, quem vem à feira e se tudo o que a gente de passagem usa existe. */
class PassagemTest {
	private static final int DIAS = 3;

	@Test
	void umDiaEmCadaTresNemMaisNemMenos() {
		for (long semente = -20; semente < 20; semente++) {
			final BlockPos sino = new BlockPos((int) semente * 97, 70, 40);
			for (long leva = 0; leva < 50; leva++) {
				final long l = leva, s = semente;
				assertEquals(1, LongStream.range(l * DIAS, (l + 1) * DIAS).filter(d -> Passagem.diaDeFeira(s, sino, d, DIAS)).count(), "uma feira por leva");
				final long visitas = LongStream.range(l * DIAS, (l + 1) * DIAS).filter(d -> Passagem.diaDeVisita(s, d, DIAS)).count();
				assertEquals(DIAS - Passagem.sorteado(s, l, DIAS), visitas, "do dia sorteado até o fim da leva");
			}
		}
	}

	@Test
	void oDiaNaoEhSempreOMesmoECadaSinoTemOSeu() {
		final Set<Integer> dias = new HashSet<>();
		for (long leva = 0; leva < 30; leva++)
			dias.add(Passagem.sorteado(42, leva, DIAS));
		assertEquals(Set.of(0, 1, 2), dias, "não dá para adivinhar pelo calendário");
		final BlockPos a = new BlockPos(100, 64, 100), b = new BlockPos(900, 64, -300);
		final long juntos = LongStream.range(0, 300).filter(d -> Passagem.diaDeFeira(42, a, d, DIAS) && Passagem.diaDeFeira(42, b, d, DIAS)).count();
		assertTrue(juntos > 10 && juntos < 60, "dois sinos só às vezes têm feira no mesmo dia: " + juntos + " em 100");
	}

	@Test
	void osDoisViajantesSeRevezam() {
		final long mascate = LongStream.range(0, 1000).filter(l -> Passagem.aVez(7, l) == Oficio.MASCATE).count();
		assertTrue(mascate > 430 && mascate < 570, "metade é do mascate: " + mascate);
	}

	@Test
	void aFeiraTemTresOuQuatroOficiosDiferentes() {
		final Set<Oficio> todos = new HashSet<>();
		final Set<Integer> quantos = new HashSet<>();
		for (long s = 0; s < 400; s++) {
			final List<Oficio> vem = Feira.quemVem(s, DadosDaPassagem.get().feira().feirantes());
			assertEquals(vem, Feira.quemVem(s, DadosDaPassagem.get().feira().feirantes()), "quem sai e volta encontra a mesma feira");
			assertEquals(vem.size(), new HashSet<>(vem).size(), "ninguém repetido");
			quantos.add(vem.size());
			todos.addAll(vem);
		}
		assertEquals(Set.of(3, 4), quantos);
		assertEquals(new HashSet<>(Feira.OFICIOS), todos, "todos vêm um dia");
		assertEquals(12, Feira.OFICIOS.size());
		assertFalse(Feira.OFICIOS.contains(Oficio.MASCATE) || Feira.OFICIOS.contains(Oficio.REGATAO) || Feira.OFICIOS.contains(Oficio.MORADOR));
	}

	@Test
	void naMesmaFeiraNinguemTemONomeDoOutro() {
		int repetiriam = 0;
		for (long s = 0; s < 400; s++) {
			final Set<String> usados = new HashSet<>(), nomes = new HashSet<>(), soltos = new HashSet<>();
			final List<Oficio> vem = Feira.quemVem(s, DadosDaPassagem.get().feira().feirantes());
			for (int i = 0; i < vem.size(); i++) {
				final Oficio o = vem.get(i);
				final int corpo = (int) (s + i) % o.corpos;
				nomes.add(semTratamento(Feira.nome(o, corpo, s + i, usados).getString()));
				soltos.add(semTratamento(NomesDeGente.de(o, corpo, s + i).getString()));
			}
			assertEquals(vem.size(), nomes.size(), "feira " + s + ": " + nomes);
			if (soltos.size() < vem.size())
				repetiriam++;
		}
		assertTrue(repetiriam > 0, "sem o cuidado, algum nome se repetiria: é disto que a regra trata");
	}

	private static String semTratamento(String nome) {
		return nome.substring(nome.indexOf(' ') + 1);
	}

	@Test
	void osNumerosFazemSentido() {
		final DadosDaPassagem d = DadosDaPassagem.get();
		assertEquals(DIAS, d.dias());
		assertTrue(d.horaMin() < d.horaMax() && d.horaMax() < d.horaDeIr() && d.horaDeIr() < 12000, "vai embora antes de escurecer");
		assertTrue(d.perto() >= 32 && d.longe() <= 48, "o mundo só vive até ali");
		assertTrue(d.feira().doSino().de() > 3 && d.feira().entre() > 4, "as barracas têm quase três blocos e não se encostam");
		assertNotNull(DadosGaletocraft.get().especie(d.mascate().galeto()));
		assertNotNull(ColoFichas.sela(d.mascate().galeto()), "o galeto do mascate é um dos grandes");
	}

	@Test
	void cadaUmTemAFalaEABarracaDele() {
		final JsonObject pt = json("/assets/galetocraft/lang/pt_br.json"), en = json("/assets/galetocraft/lang/en_us.json");
		for (JsonObject l : List.of(pt, en)) {
			for (Oficio o : Oficio.values())
				if (o != Oficio.MORADOR)
					for (int i = 1; i <= Viagem.PREGOES; i++)
						tem(l, "passagem.pregao." + o.id() + "." + i);
			for (String quem : List.of("mascate", "regatao", "feira"))
				for (String o : List.of("cheguei", "vou", "adeus"))
					for (int i = 1; i <= Viagem.FRASES; i++)
						tem(l, "passagem." + o + "." + quem + "." + i);
			for (String o : List.of("calma", "sem_sino"))
				for (int i = 1; i <= Viagem.FRASES; i++)
					tem(l, "passagem." + o + "." + i);
			for (String o : List.of("passagem.conselho.mascate", "passagem.conselho.regatao", "passagem.ja_guardei", "passagem.feira.aviso", "passagem.comando.sem_caminho", "passagem.comando.sem_sino", "mapa.lugar.mascate", "mapa.lugar.regatao", "mapa.lugar.feira"))
				tem(l, o);
		}
		assertEquals("Tem feira no sino!", pt.get("galetocraft.passagem.feira.aviso").getAsString());
		for (Oficio o : Feira.OFICIOS)
			assertNotNull(PassagemTest.class.getResource("/assets/galetocraft/textures/entity/passagem/barraca_" + o.id() + ".png"), "a barraca de " + o.id());
		for (String peca : List.of("carga", "panelas", "canoa", "barraca"))
			assertNotNull(PassagemTest.class.getResource("/assets/galetocraft/gente/passagem/" + peca + ".geo.json"), peca);
	}

	private static void tem(JsonObject lingua, String chave) {
		assertTrue(lingua.has("galetocraft." + chave) && !lingua.get("galetocraft." + chave).getAsString().isBlank(), "falta a frase " + chave);
	}

	private static JsonObject json(String onde) {
		return JsonParser.parseReader(new InputStreamReader(PassagemTest.class.getResourceAsStream(onde), StandardCharsets.UTF_8)).getAsJsonObject();
	}
}
