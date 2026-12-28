package br.galetocraft.registro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;

/** A aba do criativo tem tudo o que é do mod: é por ela que o dono testa. */
class AbaDoModTest {
	@Test
	void nadaDoModFicaDeFora() {
		final List<ItemStack> aba = new ArrayList<>();
		AbaDoMod.tudo(VanillaRegistries.createLookup(), aba::add);
		final Set<Identifier> tem = new HashSet<>();
		aba.forEach(i -> tem.add(BuiltInRegistries.ITEM.getKey(i.getItem())));
		final Set<String> faltam = new TreeSet<>();
		for (Identifier id : BuiltInRegistries.ITEM.keySet())
			if (id.getNamespace().equals("galetocraft") && !tem.contains(id) && !id.getPath().endsWith("_de_mentira"))
				faltam.add(id.getPath());
		assertEquals(Set.of(), faltam);
		assertTrue(aba.stream().noneMatch(i -> i.isEmpty() || i.getCount() != 1), "a aba do Minecraft só aceita um de cada");
		assertEquals("pena_captura", BuiltInRegistries.ITEM.getKey(aba.getFirst().getItem()).getPath());
	}

	/** O Minecraft fecha o jogo se a mesma pilha entra duas vezes na aba. */
	@Test
	void nadaSeRepete() {
		final List<ItemStack> aba = new ArrayList<>();
		AbaDoMod.tudo(VanillaRegistries.createLookup(), aba::add);
		for (int a = 0; a < aba.size(); a++)
			for (int b = a + 1; b < aba.size(); b++)
				assertTrue(!ItemStack.isSameItemSameComponents(aba.get(a), aba.get(b)), aba.get(a) + " aparece duas vezes");
	}
}
