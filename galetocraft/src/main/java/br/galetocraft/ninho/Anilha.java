package br.galetocraft.ninho;

import java.util.Locale;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.itens.ItemDoTerreiro;
import br.galetocraft.registro.ModItens;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * O anel de criador: posto na mãe ou no pai antes do ovo, o filhote herda dele mais um atributo certo, e depois fica no pé do
 * filhote. As três fazem o mesmo; muda só a cor. O desenho sai de ferramentas/gerar_ninho.py.
 */
public enum Anilha {
	COBRE(0xFFDD5A30), FERRO(0xFFD8DCE0), OURO(0xFFF5C842);

	/** Como se guarda, e o fim do nome do item: "cobre". */
	public final String id = name().toLowerCase(Locale.ROOT);
	public final int cor;
	public final Item item;

	Anilha(int cor) {
		this.cor = cor;
		this.item = ModItens.novo("anilha_de_" + id, ItemDoTerreiro::new, new Item.Properties().stacksTo(16));
	}

	/** Carregar a classe já registra os três itens. */
	static void registrar() {
		GaletocraftMod.LOGGER.debug("Anilhas: {}", values().length);
	}

	/** A deste nome (null = nenhuma). */
	public static @Nullable Anilha de(String id) {
		for (Anilha a : values())
			if (a.id.equals(id))
				return a;
		return null;
	}

	/** A que este item é (null = não é uma). */
	public static @Nullable Anilha de(ItemStack pilha) {
		for (Anilha a : values())
			if (pilha.is(a.item))
				return a;
		return null;
	}

	/** A anilha posta num dos dois antes do ovo. */
	public record Posta(String qual, boolean naMae) {
		public static final Posta NENHUMA = new Posta("", false);

		public boolean tem() {
			return !qual.isEmpty();
		}
	}
}
