package br.galetocraft.itens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import br.galetocraft.dados.DadosGaletocraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;

/** Os prêmios que acompanham o jogo inteiro (galetocraft_dados/premios.json). */
class PremiosTest {
	@Test
	void todoPremioEUmItemDoModQueExiste() {
		for (String texto : Premios.testeTudo()) {
			assertTrue(texto.matches("[1-9] [a-z_]+"), texto);
			final ItemStack p = Premios.pilha(texto);
			assertFalse(p.isEmpty(), texto);
			assertEquals("galetocraft", BuiltInRegistries.ITEM.getKey(p.getItem()).getNamespace(), "prêmio de verdade é do mundo dos galetos: " + texto);
			assertTrue(p.getCount() <= p.getMaxStackSize(), texto + " não cabe numa pilha");
		}
	}

	@Test
	void aColecaoSempreTemUmProximoPremio() {
		final int todas = DadosGaletocraft.get().totalEspecies(), cada = Premios.cada();
		for (int tem = 0; tem <= todas + 20; tem++) {
			final Premios.Proximo p = Premios.proximo(tem);
			assertFalse(p.pilha().isEmpty());
			assertTrue(p.faltam() >= 1 && p.faltam() <= cada, "com " + tem + " faltam " + p.faltam());
		}
		assertEquals("bussola", BuiltInRegistries.ITEM.getKey(Premios.proximo(0).pilha().getItem()).getPath());
		assertEquals(1, Premios.proximo(cada - 1).faltam());
		assertEquals("rede_de_descanso", BuiltInRegistries.ITEM.getKey(Premios.proximo(cada).pilha().getItem()).getPath());
		assertTrue(Premios.testeLista().size() >= todas / cada - 1, "a lista chega perto da coleção inteira sem repetir o último muitas vezes");
	}

	@Test
	void osGraosDaVitoriaCrescemComONivel() {
		assertEquals(Numeros.VITORIA_GRAOS, Premios.graos(1));
		assertTrue(Premios.graos(50) > Premios.graos(20) && Premios.graos(100) <= 20, "é um agrado: quem paga bem são os pedidos e os chefões");
	}

	@Test
	void asEspigasTemTamanhosDiferentes() {
		assertEquals(List.of(500, 2500, 10000), List.of(Trato.ESPIGA_PEQUENA.xp(), Trato.ESPIGA_MEDIA.xp(), Trato.ESPIGA_GRANDE.xp()));
	}
}
