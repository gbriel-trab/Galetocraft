package br.galetocraft.captura;

import java.util.Locale;

import br.galetocraft.GaletocraftMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * As onze penas especiais. Cada uma é um item à parte (empilha 16), usa o nível de Pena do jogador e só se gasta quando
 * captura. A hora de cada uma e o quanto ela soma estão em {@code galetocraft_dados/penas.json}.
 */
public enum PenaEspecial {
	/** À noite. */
	SERENO,
	/** Em caverna e no Nether. */
	TOCA,
	/** Na água ou na chuva. */
	MOLHADA,
	/** Galeto pesado. */
	CHUMBO,
	/** Galeto veloz. */
	VENTO,
	/** Espécie que o jogador já capturou. */
	FIGURINHA,
	/** Mesmo elemento do primeiro do Bando. */
	PINTADA,
	/** Galeto que já escapou deste jogador. */
	TEIMOSA,
	/** Só na primeira tentativa; errou, ele cisma na hora. */
	PRIMEIRA,
	/** Não ajuda a capturar: quem vem com ela chega com Têmpera. */
	CAFUNE,
	/** Captura certa, menos Lenda. Uma por Mestre vencido. */
	MESTRA;

	/** O nome do item: "pena_sereno", "pena_toca"... */
	public final String id = "pena_" + name().toLowerCase(Locale.ROOT);

	public Item item() {
		return BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(id));
	}

	/** A pena especial deste item, ou null se ele é outra coisa (a Pena de Captura, por exemplo). */
	public static @Nullable PenaEspecial de(ItemStack pilha) {
		return pilha.getItem() instanceof PenaEspecialItem i ? i.pena : null;
	}
}
