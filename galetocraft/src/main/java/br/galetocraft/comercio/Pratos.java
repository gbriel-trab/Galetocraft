package br.galetocraft.comercio;

import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.itens.ItemDoTerreiro;
import br.galetocraft.registro.ModItens;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.PovoDoMundo.Prato;
import br.galetocraft.vila.Povos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

/** O prato de cada povo do mundo: comida de gente que só se acha com ele, com um efeito pequeno. Os números são os do arquivo do povo. */
public final class Pratos {
	private Pratos() {}

	public static void registrar() {
		for (PovoDoMundo povo : Povos.todos()) {
			final Prato p = povo.prato();
			if (BuiltInRegistries.ITEM.containsKey(GaletocraftMod.id(p.id())))
				GaletocraftMod.LOGGER.error("O prato \"{}\" de \"{}\" já existe", p.id(), povo.id());
			else
				ModItens.novo(p.id(), ItemDoTerreiro::new, propriedades(p));
		}
	}

	/** Come-se até de barriga cheia: às vezes o que se quer é o efeito. */
	public static Item.Properties propriedades(Prato p) {
		final Consumable.Builder jeito = Consumables.defaultFood();
		BuiltInRegistries.MOB_EFFECT.get(p.efeito()).ifPresent(e -> jeito.onConsume(new ApplyStatusEffectsConsumeEffect(List.of(new MobEffectInstance(e, p.segundos() * 20, 0, false, false, true)))));
		return new Item.Properties().stacksTo(16).food(new FoodProperties.Builder().nutrition(p.fome()).saturationModifier(p.sustento()).alwaysEdible().build(), jeito.build());
	}
}
