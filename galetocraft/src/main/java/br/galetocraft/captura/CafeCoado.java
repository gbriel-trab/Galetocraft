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
 * Café Coado: por 10 minutos, os Encantados chegam em dobro para quem tomou. O tempo é um efeito do Minecraft: aparece na tela,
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

	/** Quantas vezes mais Encantados chegam para este jogador agora. */
	public static int vezes(Player jogador) {
		return jogador.hasEffect(EFEITO) ? VEZES : 1;
	}

	/**
	 * As frequências de um sorteio com os Encantados valendo {@code vezes} mais. O dobro é o dobro em qualquer lugar: onde os
	 * moradores já enchem o sorteio, os outros é que cedem o lugar.
	 *
	 * @param cheio quanto vale um sorteio cheio
	 */
	public static double[] emDobro(double[] frequencias, boolean[] encantado, double cheio, int vezes) {
		double total = 0, deles = 0;
		for (int i = 0; i < frequencias.length; i++) {
			total += frequencias[i];
			deles += encantado[i] ? frequencias[i] : 0;
		}
		if (vezes == 1 || deles == 0)
			return frequencias;
		final double inteiro = Math.max(total, cheio), outros = total - deles, sobra = Math.max(0, inteiro - vezes * deles);
		final double[] novas = new double[frequencias.length];
		for (int i = 0; i < novas.length; i++)
			novas[i] = frequencias[i] * (encantado[i] ? vezes : Math.min(1, sobra / outros));
		return novas;
	}
}
