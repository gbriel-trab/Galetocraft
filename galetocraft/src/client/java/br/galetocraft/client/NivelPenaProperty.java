package br.galetocraft.client;

import br.galetocraft.captura.PenaCapturaItem;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;

/**
 * Propriedade "galetocraft:nivel_pena" das definições de item: o nível (1..5) da Pena de Captura, para o
 * {@code range_dispatch} de {@code items/pena_captura.json} trocar a textura conforme a Pena evolui.
 */
public record NivelPenaProperty() implements RangeSelectItemModelProperty {
	public static final MapCodec<NivelPenaProperty> MAP_CODEC = MapCodec.unit(new NivelPenaProperty());

	@Override
	public float get(ItemStack pena, ClientLevel mundo, ItemOwner dono, int semente) {
		return PenaCapturaItem.nivel(pena);
	}

	@Override
	public MapCodec<NivelPenaProperty> type() {
		return MAP_CODEC;
	}
}
