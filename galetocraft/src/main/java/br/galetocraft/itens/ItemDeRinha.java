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
 * O que ajuda um galeto na Rinha. São três jeitos, sem misturar: a comida (e o que mais se usa na hora) sai da mochila no meio da luta,
 * gastando a vez ou não ({@link #gastaVez}); a marmita vai com o galeto e é comida quando ele entra na próxima; o adereço fica com ele até ser tirado. Cada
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
	COFRINHO(Uso.ADERECO),
	// Daqui para baixo, cada um só vem de um lugar: a vila de um povo, um baú, uma receita... Item novo entra sempre no fim: o corpo do galeto
	// e o menu da luta conhecem cada um pelo número dele nesta lista.
	CANTIL(Uso.ADERECO),
	TAIKO(Uso.ADERECO),
	ESPELHO_DE_OBSIDIANA(Uso.ADERECO),
	CHIFRE_DE_BANQUETE(Uso.ADERECO),
	ANTOLHOS(Uso.ADERECO),
	PONCHO(Uso.ADERECO),
	AMPULHETA(Uso.ADERECO),
	SOMBRINHA(Uso.ADERECO),
	LUNETA(Uso.ADERECO),
	OCULOS_DE_AVIADOR(Uso.ADERECO),
	DOMINO(Uso.ADERECO),
	BUMERANGUE(Uso.ADERECO),
	MASCARA_DE_BAILE(Uso.ADERECO),
	CAIXINHA_DE_MUSICA(Uso.ADERECO),
	BOMBINHAS(Uso.ADERECO),
	GONGO(Uso.ADERECO),
	CATAVENTO(Uso.ADERECO),
	ANCORA(Uso.ADERECO),
	CUIA(Uso.ADERECO),
	TREVO(Uso.ADERECO),
	PEDRA_DE_AMOLAR(Uso.ADERECO),
	MOEDA_DE_DUAS_CARAS(Uso.ADERECO),
	PIPA(Uso.ADERECO),
	SAIS_DE_CHEIRO(Uso.COMIDA),
	SOPA_DE_PEDRA(Uso.COMIDA),
	DISCO_RISCADO(Uso.COMIDA),
	LIMAO_EM_CONSERVA(Uso.COMIDA),
	QUEBRA_QUEIXO(Uso.COMIDA),
	TINTA_DE_LULA(Uso.COMIDA),
	GENGIBRE(Uso.COMIDA);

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

	/** Muda alguma coisa na luta? A Caneleira e o Cofrinho são de outro ofício. */
	public boolean deLuta() {
		return this != CANELEIRA && this != COFRINHO;
	}

	/** Só se consegue num lugar do mundo? Quem dá presente de Rinha (os Mestres, a Copa) não o sorteia: ele perderia a graça. */
	public boolean exclusivo() {
		return ordinal() >= CANTIL.ordinal();
	}

	/** Este galeto pode levar? O Laço do Ninho é só dos Caipiras. */
	public boolean serve(Guardado g) {
		final Especie e = this == LACO_DO_NINHO ? DadosGaletocraft.get().especie(g.especie()) : null;
		return this != LACO_DO_NINHO || e != null && Regras.caipira(e.raridade());
	}

	/** Usar é a vez dele na rodada? O Caldo de Cana é um gole só: bebe e ainda golpeia. O que só prepara o golpe seguinte também é assim. */
	public boolean gastaVez() {
		return switch (this) {
			case CALDO_DE_CANA, DISCO_RISCADO, TINTA_DE_LULA, GENGIBRE, QUEBRA_QUEIXO -> false;
			default -> true;
		};
	}

	/** Para um companheiro do banco, e não para quem está em campo? */
	public boolean noBanco() {
		return this == SAIS_DE_CHEIRO || this == SOPA_DE_PEDRA;
	}

	/** Mexe com o adversário? */
	public boolean noAdversario() {
		return switch (this) {
			case DISCO_RISCADO, LIMAO_EM_CONSERVA, QUEBRA_QUEIXO, TINTA_DE_LULA -> true;
			default -> false;
		};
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
