package br.galetocraft.client;

import br.galetocraft.jogador.PenaDoJogador;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Propriedade "galetocraft:nivel_pena" das definições de item: o nível (1..5) da Pena de quem a segura, para o
 * {@code range_dispatch} de {@code items/pena_captura.json} trocar a textura conforme ela evolui.
 */
public record NivelPenaProperty() implements RangeSelectItemModelProperty {
	public static final MapCodec<NivelPenaProperty> MAP_CODEC = MapCodec.unit(new NivelPenaProperty());

	@Override
	public float get(ItemStack pena, ClientLevel mundo, ItemOwner dono, int semente) {
		return PenaDoJogador.nivel(dono != null && dono.asLivingEntity() instanceof Player p ? p : Minecraft.getInstance().player);
	}

	@Override
	public MapCodec<NivelPenaProperty> type() {
		return MAP_CODEC;
	}
}
