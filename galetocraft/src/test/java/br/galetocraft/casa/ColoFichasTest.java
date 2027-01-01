package br.galetocraft.casa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.StreamSupport;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import net.minecraft.world.entity.EntityDimensions;
import org.junit.jupiter.api.Test;

/** Quem vai no braço, quem vira montaria, e o quanto cada um corre. */
class ColoFichasTest {
	/** A velocidade de correr a pé e a de um cavalo bom, em blocos por segundo. */
	private static final double A_PE = 5.6, CAVALO_BOM = 12;
	private static final List<String> ESPECIES = StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false).map(Especie::id).toList();

	@Test
	void cadaEspecieVaiNoBracoOuViraMontariaENuncaOsDois() {
		int braco = 0, sela = 0;
		for (String e : ESPECIES) {
			assertNotEquals(ColoFichas.braco(e) == null, ColoFichas.sela(e) == null, e);
			braco += ColoFichas.braco(e) != null ? 1 : 0;
			sela += ColoFichas.sela(e) != null ? 1 : 0;
		}
		assertEquals(27, braco);
		assertEquals(24, sela);
	}

	@Test
	void montadoCorreMaisQueAPeEMenosQueUmCavaloBom() {
		for (String e : ESPECIES) {
			if (ColoFichas.sela(e) != null) {
				final double v = ColoFichas.velocidade(e);
				assertTrue(v > A_PE && v < CAVALO_BOM, e + " " + v);
			}
		}
	}

	@Test
	void quemTemMaisAgilidadeCorreMais() {
		assertTrue(ColoFichas.velocidade("cocorion") > ColoFichas.velocidade("wukoco"));
		assertTrue(ColoFichas.velocidade("wukoco") > ColoFichas.velocidade("cocorak"));
		assertTrue(ColoFichas.velocidade("cocorak") > ColoFichas.velocidade("frankoco"));
		double antes = 0;
		for (int agilidade = 1; agilidade <= 300; agilidade++) {
			assertTrue(ColoFichas.velocidade(agilidade) >= antes);
			antes = ColoFichas.velocidade(agilidade);
		}
	}

	@Test
	void aMontariaTemEspacoParaQuemEstaEmCima() {
		for (String e : ESPECIES) {
			final ColoFichas.Sela s = ColoFichas.sela(e);
			if (s == null)
				continue;
			final var tamanho = Montaria.tamanho(e, EntityDimensions.scalable(2.2f, 1.8f));
			// os olhos de quem senta ficam 1,02 acima do assento
			assertTrue(tamanho.height() > s.alto() + 1.1, e);
			assertTrue(tamanho.width() <= 1.4f, e);
		}
	}

	@Test
	void oAssentoGiraComOGaleto() {
		final var sul = Montaria.assento("cocorak", 0);
		assertTrue(sul.z < 0, "virado para o sul, senta mais ao norte");
		final var norte = Montaria.assento("cocorak", 180);
		assertEquals(-sul.z, norte.z, 1e-4);
		assertEquals(sul.y, norte.y, 1e-6);
	}

	@Test
	void quemSeDeitaParaNadarLevaOAssentoJunto() {
		final var emPe = Montaria.assento("orcarrasco", 0, 0);
		final var deitado = Montaria.assento("orcarrasco", 0, 1);
		assertEquals(Montaria.assento("orcarrasco", 0), emPe);
		assertTrue(deitado.y < emPe.y && deitado.z > emPe.z, "deitado, o assento desce e vem para a frente");
		assertEquals(Montaria.assento("morsgard", 0, 0), Montaria.assento("morsgard", 0, 1), "quem nada de costas para cima não muda de assento");
	}

	@Test
	void aQuedaDoPuloNaoDoi() {
		assertEquals(0, Montaria.queda(2.9));
		assertEquals(3, Montaria.queda(6), 1e-9);
	}

	@Test
	void aAgilidadeVemDaFichaDaEspecie() {
		final Especie e = DadosGaletocraft.get().especie("cocorion");
		assertEquals(ColoFichas.velocidade(e.base(br.galetocraft.dados.Atributo.VELOCIDADE)), ColoFichas.velocidade("cocorion"));
	}
}
