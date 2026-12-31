package br.galetocraft.itens;

import br.galetocraft.chefe.BauDoChefe;
import br.galetocraft.registro.AbaDoMod;
import br.galetocraft.registro.ModItens;
import java.util.Locale;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** A figura que abre a dica de um item do mod: ele girando em 3D, com uma fita que diz para que tipo de coisa ele serve. */
public record FichaDoItem(ItemStack pilha, Tipo tipo) implements TooltipComponent {
	/** Para que serve, em duas ou três palavras (textos {@code ficha.tipo.*}). */
	public enum Tipo {
		/** O galeto veste, e fica com ele. */
		ADERECO(0xEC6046),
		/** Vai com ele, e ele come quando entra na luta. */
		MARMITA(0xE28A3C),
		/** Sai da mochila no meio da luta. */
		COMIDA_DE_RINHA(0xF2B441),
		TREINO(0xD96C8A),
		CAPTURA(0xFFC23D),
		EXPLORAR(0xE8C878),
		CASA(0xE29658),
		COMIDA(0x92CC5C),
		ENFEITE(0x68BED0),
		/** Ganha-se de chefão e de Encantado, e dele sai outra coisa. */
		PREMIO(0xFFD54A),
		OVO(0xF0E2C0),
		GALETO(0xCE9CEC);

		public final String id = name().toLowerCase(Locale.ROOT);
		public final int cor;

		Tipo(int cor) {
			this.cor = cor;
		}
	}

	/** A ficha deste item, ou null se ele não é do mod. */
	public static @Nullable FichaDoItem de(ItemStack pilha) {
		final AbaDoMod aba = AbaDoMod.de(pilha.getItem());
		if (aba == null)
			return null;
		final ItemDeRinha luta = ItemDeRinha.de(pilha);
		return new FichaDoItem(pilha, luta != null ? switch (luta.uso) {
			case ADERECO -> Tipo.ADERECO;
			case MARMITA -> Tipo.MARMITA;
			case COMIDA -> Tipo.COMIDA_DE_RINHA;
		} : switch (aba) {
			case CAPTURA -> pilha.getItem() instanceof BauDoChefe || pilha.is(ModItens.PLUMA_VIVA) ? Tipo.PREMIO : pilha.is(ModItens.PENA_CAPTURA) || ModItens.PENAS_ESPECIAIS.containsValue(pilha.getItem()) ? Tipo.CAPTURA : Tipo.EXPLORAR;
			case RINHA -> Tipo.TREINO;
			case CASA -> Tipo.CASA;
			case COMIDA -> Tipo.COMIDA;
			case VILA -> Tipo.ENFEITE;
			case GALETOS -> pilha.is(br.galetocraft.ninho.OvoItem.ITEM) ? Tipo.OVO : Tipo.GALETO;
		});
	}
}
