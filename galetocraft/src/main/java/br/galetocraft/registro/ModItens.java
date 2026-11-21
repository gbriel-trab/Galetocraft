package br.galetocraft.registro;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.PenaCapturaItem;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.Rarity;
import br.galetocraft.entidade.GaloEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

/** Registro dos itens do Galetocraft. */
public final class ModItens {
	/** XP acumulada da Pena de Captura (o nível 1..5 sai dela). */
	public static final DataComponentType<Long> PENA_XP = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GaletocraftMod.id("pena_xp"),
			DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());

	/** A única Pena de Captura do treinador: pena com rubi central, não é arremessada nem consumida. */
	public static final Item PENA_CAPTURA = registrar("pena_captura", PenaCapturaItem::new,
			new Item.Properties().stacksTo(1).rarity(Rarity.RARE).component(PENA_XP, 0L));

	public static final Item OVO_PIROCOCO = registrar("pirococo_spawn_egg",
			SpawnEggItem::new, new Item.Properties().spawnEgg(ModEntidades.PIROCOCO));

	/** Ovos geradores das outras espécies ("&lt;id&gt;_spawn_egg"), na ordem de {@link ModEntidades#GALOS}. */
	public static final List<Item> OVOS_GALOS;

	static {
		final List<Item> ovos = new ArrayList<>();

		for (EntityType<GaloEntity> tipo : ModEntidades.GALOS) {
			ovos.add(registrar(ModEntidades.id(tipo) + "_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(tipo)));
		}

		OVOS_GALOS = Collections.unmodifiableList(ovos);
	}

	private static <T extends Item> T registrar(String nome, Function<Item.Properties, T> fabrica, Item.Properties propriedades) {
		ResourceKey<Item> chave = ResourceKey.create(Registries.ITEM, GaletocraftMod.id(nome));
		T item = fabrica.apply(propriedades.setId(chave));
		Registry.register(BuiltInRegistries.ITEM, chave, item);
		return item;
	}

	public static void registrar() {}

	private ModItens() {}
}
