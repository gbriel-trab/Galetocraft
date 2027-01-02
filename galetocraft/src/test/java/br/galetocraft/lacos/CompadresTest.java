package br.galetocraft.lacos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.lacos.Compadres.Dividir;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.util.RandomSource;

/** Compadres de espiga: quem pode ensinar o quê, e o golpe novo no lugar do antigo. */
class CompadresTest {
	private static final RandomSource RND = RandomSource.create(12);

	private static Guardado galeto(String especie, int nivel) {
		return new Guardado(UUID.randomUUID(), especie, Individuo.novo(DadosGaletocraft.get().especie(especie), RND, nivel));
	}

	private static List<Especie> todas() {
		return java.util.stream.StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false).toList();
	}

	private static EquipeTreinador bando(Guardado... quem) {
		EquipeTreinador eq = new EquipeTreinador(List.of(), List.of(), true, true);
		for (Guardado g : quem)
			eq = eq.comCapturado(g);
		return eq;
	}

	private static List<String> sabe(Guardado g) {
		return Aprendizado.get().sabe(DadosGaletocraft.get().especie(g.especie()).numero(), g.individuo()).stream().map(Aprendizado.Item::id).toList();
	}

	@Test
	void ninguemEnsinaAssinaturaGolpeForteNemOQueOOutroJaSabe() {
		final List<Especie> todas = todas();
		for (Especie a : todas)
			for (Especie b : todas) {
				final Guardado professor = galeto(a.id(), 100), aluno = galeto(b.id(), 30);
				final List<String> ja = sabe(aluno);
				for (Aprendizado.Item i : Compadres.ensina(professor, aluno)) {
					assertFalse(i.exclusivo(), i.id());
					assertFalse(ja.contains(i.id()), i.id());
					assertTrue(sabe(professor).contains(i.id()), i.id());
					assertTrue(i.poder() == null || i.poder() <= Numeros.COMPADRE_PODER, i.id());
				}
			}
	}

	@Test
	void todaEspecieTemOQueEnsinarAAlguemDesdeCedo() {
		final List<Especie> todas = todas();
		int semNada = 0;
		for (Especie a : todas)
			for (Especie b : todas)
				if (!a.id().equals(b.id()) && Compadres.ensina(galeto(a.id(), 15), galeto(b.id(), 15)).isEmpty()) {
					semNada++;
					System.out.println("sem nada: " + a.id() + " > " + b.id());
				}
		System.out.println("pares sem golpe no nível 15: " + semNada);
		assertTrue(semNada < todas.size(), "pares sem golpe: " + semNada);
	}

	@Test
	void cadaUmAprendeOGolpeDoOutroELembraQuemEnsinou() {
		final Guardado a = galeto("taturico", 20), b = galeto("vagalo", 20);
		final EquipeTreinador eq = bando(a, b);
		final String deA = Compadres.ensina(a, b).get(0).id(), deB = Compadres.ensina(b, a).get(0).id();
		final EquipeTreinador depois = Compadres.aplicar(eq, new Dividir(a.id(), b.id(), deA, deB));
		assertNotNull(depois);
		assertEquals(deB, depois.achar(a.id()).individuo().golpeDeCompadre());
		assertEquals(deA, depois.achar(b.id()).individuo().golpeDeCompadre());
		assertTrue(sabe(depois.achar(a.id())).contains(deB));
		assertEquals("Vagaló", Compadres.quemEnsinou(Lingua.PT, depois.achar(a.id()).individuo()));
		// a equipe de antes não mudou
		assertEquals("", eq.achar(a.id()).individuo().golpeDeCompadre());
	}

	@Test
	void oGolpeDeCompadreNaoPassaAdianteEONovoTomaOLugarDoAntigo() {
		final Guardado a = galeto("taturico", 20), b = galeto("vagalo", 20), c = galeto("cocorrego", 20);
		EquipeTreinador eq = bando(a, b, c);
		final String deA = Compadres.ensina(a, b).get(0).id(), deB = Compadres.ensina(b, a).get(0).id();
		eq = Compadres.aplicar(eq, new Dividir(a.id(), b.id(), deA, deB));
		assertTrue(Compadres.ensina(eq.achar(a.id()), eq.achar(c.id())).stream().noneMatch(i -> i.id().equals(deB)));
		// o Taturico leva quatro golpes, com o do compadre no meio
		final Individuo ta = eq.achar(a.id()).individuo().copia();
		final List<String> leva = List.of(sabe(a).get(1), deB, sabe(a).get(2), sabe(a).get(3));
		ta.escolherGolpes(leva);
		eq = eq.mudar(a.id(), g -> new Guardado(g.id(), g.especie(), ta, g.memoria()));
		final String deC = Compadres.ensina(eq.achar(c.id()), eq.achar(a.id())).get(0).id();
		final String deA2 = Compadres.ensina(eq.achar(a.id()), eq.achar(c.id())).get(0).id();
		eq = Compadres.aplicar(eq, new Dividir(c.id(), a.id(), deC, deA2));
		assertNotNull(eq);
		final Individuo novo = eq.achar(a.id()).individuo();
		assertEquals(deC, novo.golpeDeCompadre());
		assertFalse(sabe(eq.achar(a.id())).contains(deB));
		assertEquals(List.of(leva.get(0), deC, leva.get(2), leva.get(3)), novo.golpesEscolhidos());
	}

	@Test
	void oGolpeDoCompadreVaiParaARinhaETambemParaANoiteDosMestres() {
		final Guardado a = galeto("taturico", 20), b = galeto("vagalo", 20);
		final String deA = Compadres.ensina(a, b).get(0).id(), deB = Compadres.ensina(b, a).get(0).id();
		final Individuo ta = Compadres.aplicar(bando(a, b), new Dividir(a.id(), b.id(), deA, deB)).achar(a.id()).individuo();
		ta.escolherGolpes(List.of(deB));
		assertEquals(List.of("concentracao", deB), leva("taturico", ta));
		// na Noite luta uma cópia dele no nível de todos
		final Individuo naNoite = ta.copia();
		naNoite.definirNivel(br.galetocraft.mestre.NoiteRegras.get().nivel());
		assertEquals(List.of("concentracao", deB), leva("taturico", naNoite));
	}

	private static List<String> leva(String especie, Individuo ind) {
		return Aprendizado.get().equipados(DadosGaletocraft.get().especie(especie).numero(), ind).stream().map(br.galetocraft.dados.Golpe::id).toList();
	}

	/** O laço é de quem é, e não do que estava escrito no dia: mudar de nome ou evoluir não o desfaz. */
	@Test
	void continuamCompadresDepoisDeMudarDeNomeEDeEvoluir() {
		final Guardado a = galeto("taturico", 20), b = galeto("vagalo", 20), outro = galeto("vagalo", 20);
		final String deA = Compadres.ensina(a, b).get(0).id(), deB = Compadres.ensina(b, a).get(0).id();
		final EquipeTreinador eq = Compadres.aplicar(bando(a, b, outro), new Dividir(a.id(), b.id(), deA, deB));
		final Guardado ta = eq.achar(a.id()), vaga = eq.achar(b.id());
		assertTrue(Compadres.saoCompadres(ta, vaga));
		assertFalse(Compadres.saoCompadres(ta, outro), "outro Vagaló, igual em tudo, não é o compadre dele");
		final Guardado evoluiu = new Guardado(vaga.id(), "cocorvolt", vaga.individuo(), vaga.memoria());
		assertTrue(Compadres.saoCompadres(ta, evoluiu));
		// as anotações de antes desta versão não têm o id, e continuam valendo
		final Individuo antigo = ta.individuo().copia();
		antigo.aprenderComCompadre(deB, br.galetocraft.captura.Assinatura.de(vaga));
		assertTrue(br.galetocraft.captura.Assinatura.eh(vaga, antigo.quemEnsinou()));
		assertEquals("Vagaló", br.galetocraft.captura.Assinatura.nome(Lingua.PT, ta.individuo().quemEnsinou()), "e o id nunca aparece escrito");
	}

	@Test
	void pedidoErradoNaoMudaNada() {
		final Guardado a = galeto("taturico", 20), b = galeto("vagalo", 20), fora = galeto("cocorrego", 20);
		final EquipeTreinador eq = bando(a, b);
		final String deA = Compadres.ensina(a, b).get(0).id(), deB = Compadres.ensina(b, a).get(0).id();
		assertNull(Compadres.aplicar(eq, new Dividir(a.id(), a.id(), deA, deA)));
		assertNull(Compadres.aplicar(eq, new Dividir(a.id(), fora.id(), deA, deB)));
		assertNull(Compadres.aplicar(eq, new Dividir(a.id(), b.id(), deB, deA)));
		assertNull(Compadres.aplicar(eq, new Dividir(a.id(), b.id(), "concentracao", deB)));
		assertNull(Compadres.aplicar(eq, new Dividir(a.id(), b.id(), "nao_existe", deB)));
	}
}
