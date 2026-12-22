package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.galo.Individuo;
import net.minecraft.util.RandomSource;

/** As passivas oficiais de #006 a #018, sem abrir o jogo. */
class PassivasTest {
	private static Combatente galo(String especie) {
		final Especie e = DadosGaletocraft.get().especie(especie);
		return new Combatente(e, Individuo.novo(e, RandomSource.create(7), 50), null);
	}

	private static SuportesTest.Teste cena(Combatente eu, Combatente ele) {
		final SuportesTest.Teste t = new SuportesTest.Teste();
		t.meus.add(eu);
		t.deles.add(ele);
		eu.campo = ele.campo = t.campo;
		return t;
	}

	/** Um golpe qualquer da espécie com esta categoria e este elemento. */
	private static Golpe golpe(Combatente c, String categoria, Elemento e) {
		return DadosGaletocraft.get().golpes(c.especie.numero()).stream()
				.filter(g -> categoria.equals(g.categoria()) && (e == null || g.elemento() == e)).findFirst().orElseThrow();
	}

	private static double fator(Golpe g, Combatente atk, Combatente def, int acerto) {
		return Passivas.fatorDano(g, atk, def, acerto, new ArrayList<>());
	}

	@Test
	void todaPassivaTemTexto() {
		for (int n = 1; n <= 24; n++)
			assertFalse(DadosGaletocraft.get().especie(n).passivaDescricao().isBlank(), "#" + n);
	}

	@Test
	void senhorDaTempestade() {
		final Combatente v = galo("cocorvolt"), ele = galo("cocorrego");
		final SuportesTest.Teste t = cena(v, ele);
		final Golpe raio = golpe(v, "magico", Elemento.ELETRICO);
		Passivas.aposAtacar(raio, v, ele, 1, null, t);
		assertNull(ele.estado); // um acerto só não basta
		assertEquals(1, fator(raio, v, ele, 0));
		Passivas.aposAtacar(raio, v, ele, 2, null, t);
		assertEquals("Paralisia", ele.estado);
		assertEquals(1.3, fator(raio, v, ele, 0), 1e-9);
	}

	@Test
	void carapacaReativa() {
		final Combatente tatu = galo("taturico");
		final SuportesTest.Teste t = cena(tatu, galo("cocorak"));
		assertEquals(Math.round(tatu.atr(Atributo.DEFESA_FISICA) * 1.1), tatu.atrEfetivo(Atributo.DEFESA_FISICA));
		assertEquals(0, Passivas.bloqueio(tatu, false, null, t));
		assertEquals(0.3, Passivas.bloqueio(tatu, true, null, t)); // sorteio 0: sempre pega
		assertEquals(0, Passivas.bloqueio(tatu, true, null, t)); // uma tentativa por rodada
		Passivas.contarRodada(tatu);
		t.sorteio = 0.2;
		assertEquals(0, Passivas.bloqueio(tatu, true, null, t));
	}

	@Test
	void memoriaDasBranquias() {
		final Combatente a = galo("axococo"), ele = galo("cocorak");
		final SuportesTest.Teste t = cena(a, ele);
		a.hp = a.hpMax / 2;
		final int antes = a.hp;
		Passivas.inicioDaAcao(a, t);
		assertEquals(antes, a.hp); // sem dano, sem cura
		Passivas.aposReceber(golpe(ele, "fisico", null), ele, a, 1, 20, t);
		Passivas.inicioDaAcao(a, t);
		assertEquals(antes + 5, a.hp); // 25% de 20
		Passivas.aposReceber(golpe(ele, "fisico", null), ele, a, 1, 1000, t);
		Passivas.inicioDaAcao(a, t);
		assertEquals(antes + 5 + (int) Math.ceil(a.hpMax * 0.08), a.hp); // teto
		assertEquals(0, a.reservaCura);
	}

	@Test
	void codigoLuminescente() {
		final Combatente v = galo("vagalo"), entra = galo("cocorak");
		final SuportesTest.Teste t = cena(v, galo("cocorion"));
		for (int i = 0; i < 3; i++)
			Passivas.fimDaAcao(v.golpes.get(0), v, t);
		assertEquals(2, v.pulsos);
		Passivas.sinalizar(v.pulsos, entra, t);
		assertEquals(20, entra.mods.get(0).pct.get(Atributo.VELOCIDADE));
		assertEquals(20, entra.protecaoPara(true).reducao(true, 0));
		v.sairDeCampo();
		assertEquals(0, v.pulsos);
		final Combatente outro = galo("cocorak");
		Passivas.sinalizar(1, outro, t);
		assertEquals(10, outro.mods.get(0).pct.get(Atributo.VELOCIDADE));
		assertNull(outro.protecaoPara(true));
	}

	@Test
	void sonarPredatorio() {
		final Combatente m = galo("morcegalo"), ele = galo("cocorion");
		final SuportesTest.Teste t = cena(m, ele);
		Passivas.aoEntrar(m, false, t);
		assertTrue(Passivas.marcado(ele));
		assertEquals(1.19, fator(golpe(m, "fisico", null), m, ele, 0), 1e-9);
		for (int i = 0; i < 3; i++) {
			assertTrue(Passivas.marcado(ele));
			Especiais.contarRodada(ele);
		}
		assertFalse(Passivas.marcado(ele));
		Passivas.aoEntrar(m, true, t);
		ele.sairDeCampo();
		assertFalse(Passivas.marcado(ele)); // sair de campo tira a marca
	}

	@Test
	void espinheiroEPeleDeBrasa() {
		final Combatente esp = galo("espinhoco"), ele = galo("cocorak");
		SuportesTest.Teste t = cena(esp, ele);
		final int antes = ele.hp;
		Passivas.aposReceber(golpe(ele, "fisico", null), ele, esp, 2, 50, t);
		assertEquals(antes - 2 * (int) Math.ceil(ele.hpMax * 0.05), ele.hp);
		assertEquals(0.12, t.espinhos, 1e-9);
		final Combatente mago = galo("pirococo");
		Passivas.aposReceber(golpe(mago, "magico", null), mago, esp, 1, 50, t);
		assertEquals(mago.hpMax, mago.hp); // só golpe físico
		esp.hp = 0;
		final int depois = ele.hp;
		Passivas.aposReceber(golpe(ele, "fisico", null), ele, esp, 1, 50, t);
		assertEquals(depois, ele.hp);

		final Combatente sal = galo("salambrasa"), vitima = galo("cocorak");
		t = cena(sal, vitima);
		t.sorteio = 0.5;
		Passivas.aposReceber(golpe(vitima, "fisico", null), vitima, sal, 2, 50, t);
		assertNull(vitima.estado);
		t.sorteio = 0.1;
		Passivas.aposReceber(golpe(vitima, "fisico", null), vitima, sal, 1, 50, t);
		assertEquals("Queimadura", vitima.estado);
	}

	@Test
	void quartzoEPincas() {
		final Combatente q = galo("quartzalo"), ele = galo("cocorak");
		cena(q, ele);
		assertEquals(1.08, fator(golpe(q, "magico", Elemento.TERRA), q, ele, 0), 1e-9);
		assertEquals(1, fator(golpe(q, "magico", Elemento.NEUTRO), q, ele, 0), 1e-9);

		final Combatente c = galo("carangoco");
		final SuportesTest.Teste t = cena(c, ele);
		final int def = ele.atrEfetivo(Atributo.DEFESA_FISICA);
		t.sorteio = 0.4;
		assertFalse(Passivas.pincas(golpe(c, "fisico", null), c, ele, t));
		t.sorteio = 0.39;
		assertTrue(Passivas.pincas(golpe(c, "fisico", null), c, ele, t));
		assertFalse(Passivas.pincas(golpe(c, "fisico", null), c, ele, t)); // não acumula
		assertEquals(def * 0.9, ele.atrEfetivo(Atributo.DEFESA_FISICA), 1);
		for (int i = 0; i < 5; i++)
			ele.contarAcao();
		assertEquals(1, ele.mods.size()); // dura até sair de campo
	}

	@Test
	void inducaoIncandescente() {
		final Combatente f = galo("faiscoco"), ele = galo("cocorak");
		final SuportesTest.Teste t = cena(f, ele);
		Passivas.aoEntrar(f, false, t);
		assertTrue(f.cargaTermo);
		final Golpe raio = golpe(f, "magico", Elemento.ELETRICO);
		assertEquals(1, fator(golpe(f, "magico", Elemento.NEUTRO), f, ele, 0), 1e-9);
		assertTrue(f.cargaTermo); // golpe de outro elemento não gasta
		f.energia = 50;
		assertEquals(1.3, fator(raio, f, ele, 0), 1e-9);
		assertEquals(60, f.energia);
		assertEquals(1, fator(raio, f, ele, 1), 1e-9);
		Passivas.fimDoAtaque(raio, f, false, t);
		assertFalse(f.cargaTermo); // quem gastou nesta ação não recarrega nela
		Passivas.fimDoAtaque(raio, f, true, t);
		assertTrue(f.cargaTermo);
		f.sairDeCampo();
		assertFalse(f.cargaTermo);
		Passivas.aoEntrar(f, true, t);
		assertFalse(f.cargaTermo); // só a primeira entrada dá carga
		Passivas.aposReceber(golpe(ele, "fisico", null), ele, f, 1, 10, t);
		assertTrue(f.cargaTermo);
	}

	@Test
	void libelocoCastorocoEMariposoco() {
		final Combatente l = galo("libeloco"), ele = galo("cocorak");
		SuportesTest.Teste t = cena(l, ele);
		l.energia = 50;
		for (Golpe g : DadosGaletocraft.get().golpes(16)) {
			final int antes = l.energia = 50;
			Passivas.fimDaAcao(g, l, t);
			final boolean vale = !Rinha.ofensivo(g) && !Combatente.concentracao(g) && g.energia() >= 25;
			assertEquals(antes + (vale ? 8 : 0), l.energia, g.nome());
		}

		final Combatente c = galo("castoroco"), mago = galo("pirococo");
		t = cena(c, mago);
		Passivas.aposReceber(golpe(ele, "fisico", null), ele, c, 1, 10, t);
		assertTrue(c.mods.isEmpty());
		Passivas.aposReceber(golpe(mago, "magico", null), mago, c, 1, 10, t);
		assertEquals(17, c.mods.get(0).pct.get(Atributo.DEFESA_MAGICA));
		c.contarAcao();
		Passivas.aposReceber(golpe(mago, "magico", null), mago, c, 1, 10, t); // não renova
		c.contarAcao();
		assertTrue(c.mods.isEmpty());

		final Combatente m = galo("mariposoco");
		t = cena(m, ele);
		final Golpe fogo = golpe(m, "magico", Elemento.FOGO), planta = golpe(m, "magico", Elemento.PLANTA);
		m.energia = 0;
		Passivas.aposAtacar(fogo, m, ele, 1, null, t);
		Passivas.aposAtacar(fogo, m, ele, 1, "Queimadura", t);
		assertEquals(0, m.energia);
		Passivas.aposAtacar(fogo, m, ele, 2, "Envenenamento", t);
		assertEquals(12, m.energia);
		Passivas.aposAtacar(planta, m, ele, 1, "Queimadura", t);
		assertEquals(24, m.energia);
	}
}
