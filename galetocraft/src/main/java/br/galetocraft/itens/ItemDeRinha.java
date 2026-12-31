package br.galetocraft.itens;

import java.util.Locale;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * O que ajuda um galeto na Rinha. São três jeitos, sem misturar: a comida sai da mochila no meio da luta e gasta a vez (menos o
 * Caldo de Cana); a marmita vai com o galeto e é comida quando ele entra na próxima; o adereço fica com ele até ser tirado. Cada
 * galeto leva uma coisa só, marmita ou adereço: é o agrado dele. O que cada um faz está em {@code rinha/Agrados}; os números, em
 * {@link Numeros}.
 */
public enum ItemDeRinha {
	BROA_DE_FUBA(Uso.COMIDA),
	CALDO_DE_CANA(Uso.COMIDA),
	CHA_DE_BOLDO(Uso.COMIDA),
	ANGU_REFORCADO(Uso.MARMITA),
	PIMENTA_MALAGUETA(Uso.MARMITA),
	RAPADURA(Uso.MARMITA),
	GUIZO(Uso.ADERECO),
	CHAPEU_DE_PALHA(Uso.ADERECO),
	LENCO_NO_PESCOCO(Uso.ADERECO),
	BOTINA(Uso.ADERECO),
	MATRACA(Uso.ADERECO),
	/** Só um Caipira leva. */
	LACO_DO_NINHO(Uso.ADERECO),
	/** Pesa nas pernas: mais XP, menos Agilidade. */
	CANELEIRA(Uso.ADERECO),
	/** Mais Grãos quando ele vence. */
	COFRINHO(Uso.ADERECO);

	public enum Uso { COMIDA, MARMITA, ADERECO }

	/** O nome do item: "broa_de_fuba", "guizo"... É também o que fica salvo com o galeto. */
	public final String id = name().toLowerCase(Locale.ROOT);
	public final Uso uso;

	ItemDeRinha(Uso uso) {
		this.uso = uso;
	}

	/** Vai com o galeto (marmita ou adereço)? */
	public boolean agrado() {
		return uso != Uso.COMIDA;
	}

	/** Muda alguma coisa na luta? A Caneleira e o Cofrinho são de outro ofício: quem dá presente de Rinha não os sorteia. */
	public boolean deLuta() {
		return this != CANELEIRA && this != COFRINHO;
	}

	/** Este galeto pode levar? O Laço do Ninho é só dos Caipiras. */
	public boolean serve(Guardado g) {
		final Especie e = this == LACO_DO_NINHO ? DadosGaletocraft.get().especie(g.especie()) : null;
		return this != LACO_DO_NINHO || e != null && Regras.caipira(e.raridade());
	}

	/** Dar esta comida é a vez dele na rodada? O Caldo de Cana é um gole só: bebe e ainda golpeia. */
	public boolean gastaVez() {
		return this != CALDO_DE_CANA;
	}

	public Item item() {
		return BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(id));
	}

	public String nome(Lingua lingua) {
		return lingua.textos().getOrDefault("item.galetocraft." + id, id);
	}

	/** O que tem este nome, ou null (nada, ou algo que este jogo não conhece). */
	public static @Nullable ItemDeRinha de(String id) {
		for (ItemDeRinha i : values())
			if (i.id.equals(id))
				return i;
		return null;
	}

	/** O deste item, ou null se ele é outra coisa. */
	public static @Nullable ItemDeRinha de(ItemStack pilha) {
		for (ItemDeRinha i : values())
			if (pilha.is(i.item()))
				return i;
		return null;
	}
}
