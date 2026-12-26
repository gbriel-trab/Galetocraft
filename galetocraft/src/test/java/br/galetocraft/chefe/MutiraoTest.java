package br.galetocraft.chefe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Regras;
import br.galetocraft.desafio.Roda;
import br.galetocraft.desafio.Rodas;
import br.galetocraft.rinha.Trofeus;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** O Mutirão: quem são os seis teimosos, quanto Vigor cada pessoa põe na barra e como ela se divide. */
class MutiraoTest {
	private static final MutiraoRegras N = MutiraoRegras.N;

	@Test
	void seisTeimososComOsSeisElementos() {
		final Set<Elemento> elementos = new HashSet<>();
		assertEquals(6, N.teimosos().size());
		N.teimosos().forEach((id, t) -> {
			final var e = DadosGaletocraft.get().especie(id);
			assertNotNull(e, id);
			assertTrue(!Regras.lendario(e.raridade()) && !e.raridade().equals("Mítico"), id + ": um galeto que se vê todo dia");
			elementos.addAll(e.elementos());
			assertTrue(Trofeus.TODOS.contains(t.trofeu()), t.trofeu());
			assertTrue(t.vigor() >= 3 && t.vigor() <= 7, id);
		});
		assertEquals(Set.of(Elemento.FOGO, Elemento.AGUA, Elemento.PLANTA, Elemento.TERRA, Elemento.AR, Elemento.ELETRICO), elementos);
	}

	@Test
	void nuncaOMesmoDuasVezesSeguidas() {
		final RandomSource rnd = RandomSource.create(7);
		final Set<String> vieram = new HashSet<>();
		String antes = "";
		for (int i = 0; i < 400; i++) {
			final String agora = N.sortear(rnd, antes);
			assertNotEquals(antes, agora);
			vieram.add(antes = agora);
		}
		assertEquals(N.teimosos().keySet(), vieram, "todos vêm");
	}

	@Test
	void oTimeNovoEnfrentaUmaBarraMenor() {
		N.teimosos().values().forEach(t -> {
			assertTrue(N.vigor(t, 1) < N.vigor(t, 12) && N.vigor(t, 12) < N.vigor(t, N.nivelCheio()), t.especie());
			assertEquals(t.vigor(), N.vigor(t, N.nivelCheio()), 1e-9);
			assertEquals(t.vigor(), N.vigor(t, 100), 1e-9);
		});
	}

	@Test
	void aBarraCresceComQuemChegaEQuemSaiLevaOQueNaoUsou() {
		final MutiraoRegras.Barra b = new MutiraoRegras.Barra();
		b.entra(5);
		b.tirar(2);
		assertEquals(3, b.resta(), 1e-9);
		b.entra(5); // chegou mais uma pessoa: a outra não ficou pior por isso
		assertEquals(8, b.resta(), 1e-9);
		assertEquals(10, b.inteiro(), 1e-9);
		b.tirar(1); // a segunda tirou 1 dos 5 dela e foi embora
		b.sai(5 - 1);
		assertEquals(3, b.resta(), 1e-9, "a primeira volta a ter pela frente o que tinha");
		b.sai(-2);
		assertEquals(3, b.resta(), 1e-9, "quem tirou mais do que pôs não devolve nada");
		b.tirar(99);
		assertEquals(0, b.resta(), 1e-9);
	}

	/** O meio da roda fica à mesma distância de quem luta, para qualquer lado que se olhe, e o Desafio recebe um ponto cinco blocos adiante. */
	@Test
	void aRodaGiraInteira() {
		for (int k = 0; k < 8; k++) {
			final double a = k * Math.PI / 4;
			final Vec3 rumo = new Vec3(Math.cos(a), 0, Math.sin(a)), pe = new Vec3(100, 64, -30);
			final Rodas.Canto c = new Rodas.Canto(pe, rumo);
			assertEquals(Roda.meio(Vec3.ZERO, new Vec3(1, 0, 0)).length(), c.meio().distanceTo(pe), 1e-9);
			assertEquals(5, c.lugar().distanceTo(pe), 1e-9);
			assertTrue(c.lugar().subtract(pe).dot(rumo) > 4.99);
		}
		assertTrue(N.entreRodas() >= 14 && N.daRoda().getFirst() >= 10, "duas rodas não se tocam, nem tocam nele");
	}
}
