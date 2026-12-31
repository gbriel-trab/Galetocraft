package br.galetocraft.itens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;
import br.galetocraft.registro.ModItens;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

/** O que se dá a um galeto fora da Rinha: o que cada coisa faz e em quem ela serve. */
class TratoTest {
	private static Guardado de(int nivel) {
		return new Guardado(UUID.randomUUID(), "faiscoco", Individuo.novo(DadosGaletocraft.get().especie("faiscoco"), RandomSource.create(3), nivel));
	}

	@Test
	void oMilhoDouradoSobeUmNivelEmQualquerNivel() {
		for (int n = 1; n < Regras.NIVEL_MAXIMO; n++) {
			final Guardado g = de(n);
			assertTrue(Trato.MILHO_DOURADO.serve(g));
			assertEquals(n + 1, Trato.MILHO_DOURADO.aplicado(g).nivel());
			assertEquals(n, g.individuo().nivel(), "mostrar antes não muda o galeto");
		}
		assertFalse(Trato.MILHO_DOURADO.serve(de(Regras.NIVEL_MAXIMO)));
		assertFalse(Trato.ESPIGA_GRANDE.serve(de(Regras.NIVEL_MAXIMO)));
	}

	@Test
	void aEspigaDaAXpDela() {
		for (Trato t : new Trato[] { Trato.ESPIGA_PEQUENA, Trato.ESPIGA_MEDIA, Trato.ESPIGA_GRANDE }) {
			final Guardado g = de(30);
			assertEquals(g.individuo().xp() + t.xp(), t.aplicado(g).xp(), t.id);
			assertTrue(t.cresce() && !t.escolheAtributo(), t.id);
		}
	}

	@Test
	void oBanhoSoServeOndeHaTempera() {
		final Guardado g = de(20);
		for (Atributo a : Atributo.values())
			assertFalse(Trato.BANHO_DE_FOLHAS.serve(g, a));
		assertFalse(Trato.BANHO_DE_FOLHAS.serve(g));
		g.individuo().ganharTempera(Atributo.VELOCIDADE, 30);
		assertTrue(Trato.BANHO_DE_FOLHAS.serve(g) && Trato.BANHO_DE_FOLHAS.serve(g, Atributo.VELOCIDADE) && !Trato.BANHO_DE_FOLHAS.serve(g, Atributo.ATAQUE_FISICO));
		assertEquals(0, Trato.BANHO_DE_FOLHAS.depois(30));
		assertEquals(40, Trato.RACAO_DE_TREINO.depois(30));
	}

	@Test
	void aPurpurinaLigaEDesliga() {
		final Guardado g = de(5);
		final Individuo brilha = Trato.PURPURINA.aplicado(g);
		assertTrue(brilha.purpurina() && !g.individuo().purpurina());
		brilha.porPurpurina();
		assertFalse(brilha.purpurina());
	}

	@Test
	void cadaItemTemOTratoDele() {
		assertEquals(Trato.MILHO_DOURADO, Trato.de(new ItemStack(ModItens.MILHO_DOURADO)));
		assertEquals(Trato.PURPURINA, Trato.de(new ItemStack(ModItens.PURPURINA)));
		assertEquals(null, Trato.de(new ItemStack(Items.BREAD)));
		assertEquals(null, Trato.de(new ItemStack(ModItens.GUIZO)));
	}
}
