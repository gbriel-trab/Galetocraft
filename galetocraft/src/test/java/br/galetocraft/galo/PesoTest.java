package br.galetocraft.galo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import br.galetocraft.MinecraftLigado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Quanto pesa cada galeto: a ficha aprovada diz até 25% para mais ou para menos, e que o número é dele para sempre. */
@ExtendWith(MinecraftLigado.class)
class PesoTest {
	private static final int QUANTOS = 4000;

	private static Especie especie(String id) {
		return DadosGaletocraft.get().especie(id);
	}

	@Test
	void vaiDeUmQuartoAMenosAUmQuartoAMais() {
		assertEquals(56, Peso.menor(especie("taturico")), "o Taturico vai de 5,6…");
		assertEquals(94, Peso.maior(especie("taturico")), "…a 9,4 quilos");
		final RandomSource sorte = RandomSource.create(77);
		for (Especie e : DadosGaletocraft.get().especies()) {
			double soma = 0;
			int perto = 0, leves = 0, pesados = 0;
			for (int i = 0; i < QUANTOS; i++) {
				final Individuo ind = Individuo.novo(e, sorte, 1 + i % 50);
				final int peso = Peso.de(e, ind);
				assertTrue(peso >= Peso.menor(e) && peso <= Peso.maior(e), e.id() + " pesa " + peso);
				soma += peso;
				final double lugar = Peso.lugar(ind);
				perto += lugar > 0.25 && lugar < 0.75 ? 1 : 0;
				leves += lugar < 0.1 ? 1 : 0;
				pesados += lugar > 0.9 ? 1 : 0;
			}
			assertEquals(e.pesoKg() * 10, soma / QUANTOS, e.pesoKg() * 10 * 0.01, e.id() + ": na média, o peso da espécie");
			assertEquals(0.75, perto / (double) QUANTOS, 0.04, e.id() + ": três de cada quatro ficam perto do meio");
			assertEquals(0.02, leves / (double) QUANTOS, 0.01, e.id() + ": os muito leves são raros");
			assertEquals(0.02, pesados / (double) QUANTOS, 0.01, e.id() + ": e os muito pesados também");
		}
	}

	/** O livro de recordes guarda números: se a conta mudar, o recorde de alguém vira mentira. Estes têm de dar o mesmo para sempre. */
	@Test
	void aContaNuncaMuda() {
		final int[] sorte = { 3, 11, 42, 2026, 90210 }, peso = new int[sorte.length];
		for (int i = 0; i < sorte.length; i++)
			peso[i] = Peso.de("castoroco", Individuo.novo(especie("castoroco"), RandomSource.create(sorte[i]), 10));
		assertEquals("[115, 106, 111, 100, 111]", Arrays.toString(peso));
	}

	@Test
	void eDeleParaSempre() {
		final Especie e = especie("vagalo");
		for (int s = 0; s < 200; s++) {
			final Individuo ind = Individuo.novo(e, RandomSource.create(s), 5);
			final int peso = Peso.de(e, ind);
			final Individuo gravado = Individuo.CODEC.parse(NbtOps.INSTANCE, Individuo.CODEC.encodeStart(NbtOps.INSTANCE, ind).getOrThrow()).getOrThrow();
			ind.definirNivel(80);
			ind.ganharTempera(Atributo.HP, 20);
			assertEquals(peso, Peso.de(e, ind), "treinar não engorda");
			assertEquals(peso, Peso.de(e, ind.copia()));
			assertEquals(peso, Peso.de(e, gravado), "nem sair e voltar");
		}
	}

	@Test
	void quantosCabemBateComAConta() {
		final RandomSource sorte = RandomSource.create(5);
		for (String id : new String[] { "vagalo", "taturico", "carangoco", "quetzalcoco" }) {
			final Especie e = especie(id);
			for (double[] faixa : new double[][] { { 0, 0.8 }, { 0.9, 1.05 }, { 1.1, 9 }, { 0, 9 }, { 2, 9 } }) {
				int cabem = 0;
				for (int i = 0; i < QUANTOS; i++) {
					final double vezes = 0.75 + Peso.lugar(Individuo.novo(e, sorte, 10)) / 2;
					cabem += vezes >= faixa[0] && vezes <= faixa[1] ? 1 : 0;
				}
				assertEquals(cabem / (double) QUANTOS, Peso.quantos(e, faixa[0] * e.pesoKg(), faixa[1] * e.pesoKg()), 0.03, id + " de " + faixa[0] + " a " + faixa[1]);
			}
		}
	}

	@Test
	void seEscreveComAVirgulaDeCadaLingua() {
		assertEquals("7,5 kg", especie("taturico").peso(Lingua.PT));
		assertEquals("7.5 kg", especie("taturico").peso(Lingua.EN));
		assertEquals("180,0 kg", especie("quetzalcoco").peso(Lingua.PT));
		assertEquals("0,4 kg", Peso.escrito(Lingua.PT, 4));
	}
}
