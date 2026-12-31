package br.galetocraft.captura;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.itens.ItemDoTerreiro;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

/**
 * Café Coado: por 10 minutos, os Raçudos e os Campeões chegam em dobro para quem tomou. O tempo é um efeito do Minecraft: aparece na tela,
 * só corre com a pessoa no mundo e é salvo com ela.
 */
public final class CafeCoado extends ItemDoTerreiro {
	private static final int DURA = 1200 * ContaDaPena.numero("cafe_coado", "minutos"), VEZES = ContaDaPena.numero("cafe_coado", "vezes");

	public static final Holder<MobEffect> EFEITO = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, GaletocraftMod.id("cafe_coado"),
			new MobEffect(MobEffectCategory.BENEFICIAL, 0x7A4A28) {
				@Override
				protected String getOrCreateDescriptionId() {
					return "galetocraft.efeito.cafe_coado";
				}
			});

	public CafeCoado(Properties propriedades) {
		super(propriedades.food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.1f).alwaysEdible().build(), Consumables.defaultDrink()
				.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(EFEITO, DURA, 0, false, false, true))).build()));
	}

	/** Quantas vezes mais Raçudos e Campeões chegam para este jogador agora. */
	public static int vezes(Player jogador) {
		return jogador.hasEffect(EFEITO) ? VEZES : 1;
	}
}
