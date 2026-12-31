package br.galetocraft.chefe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import br.galetocraft.evento.encantado.EncantadosRegras;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.registro.ModItens;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;

/** O baú de cada chefão: três prêmios, sempre de galeto, e a pessoa escolhe um. */
class BauDoChefeTest {
	@Test
	void sempreTresPremiosDiferentesEDoMod() {
		for (int grau = 0; grau < 3; grau++)
			for (var e : DadosGaletocraft.get().especies())
				for (int i = 0; i < 12; i++) {
					final List<ItemStack> l = BauDoChefe.sortear(grau, e.id(), RandomSource.create(i));
					assertEquals(3, l.size());
					final Set<Object> itens = new HashSet<>();
					for (ItemStack p : l) {
						assertFalse(p.isEmpty(), e.id());
						assertEquals("galetocraft", BuiltInRegistries.ITEM.getKey(p.getItem()).getNamespace());
						assertTrue(p.getCount() <= p.getMaxStackSize(), p.toString());
						itens.add(p.getItem());
					}
					assertEquals(3, itens.size(), "escolher entre dois iguais não é escolha: " + l);
				}
	}

	@Test
	void oDeOuroTemMilhoDouradoEAlgoDaEspecie() {
		for (var e : EncantadosRegras.N.eventos()) {
			final Set<Object> viu = new HashSet<>();
			for (int i = 0; i < 40; i++)
				BauDoChefe.sortear(2, e.especie(), RandomSource.create(i * 7_919_113L)).forEach(p -> viu.add(p.getItem()));
			assertTrue(viu.contains(ModItens.MILHO_DOURADO) && viu.contains(ModItens.PLUMA_VIVA) && viu.contains(ModItens.CORNETA), e.especie() + ": " + viu);
		}
	}

	@Test
	void osPremiosNaoMudamDepoisDeSorteados() {
		final ItemStack a = BauDoChefe.com(2, "taturico", RandomSource.create(4));
		assertEquals(3, BauDoChefe.dentro(a).size());
		assertEquals(BauDoChefe.dentro(a).toString(), BauDoChefe.dentro(a.copy()).toString());
		assertTrue(BauDoChefe.dentro(new ItemStack(ModItens.BAU_DE_PRATA)).isEmpty(), "o da aba do criativo só sorteia quando se abre");
	}

	@Test
	void oGrauMaiorNaoRepeteOPrimeiroPremioDoMenor() {
		assertNotEquals(ChefoesRegras.N.graus().get(0).bau().getFirst(), ChefoesRegras.N.graus().get(1).bau().getFirst());
		assertNotEquals(ChefoesRegras.N.graus().get(1).bau().getFirst(), ChefoesRegras.N.graus().get(2).bau().getFirst());
	}
}
