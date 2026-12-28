package br.galetocraft.mato;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Os arquivos de {@code galetocraft_dados} desta parte do jogo e o jeito de escrever uma quantidade neles: "1-3 coal". */
final class Leitura {
	private Leitura() {}

	static JsonObject ler(String arquivo) {
		try (InputStream in = Leitura.class.getResourceAsStream("/galetocraft_dados/" + arquivo)) {
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo " + arquivo, e);
		}
	}

	/** De tantos a tantos de um item. */
	record Monte(Item item, int de, int ate) {
		ItemStack pilha(RandomSource sorte, int aMais) {
			return new ItemStack(item, Math.min(item.getDefaultMaxStackSize(), de + sorte.nextInt(ate - de + 1) + aMais));
		}
	}

	/** "1-3 coal", "1 galetocraft:quirera". Um nome errado aparece ao abrir o jogo, e não no meio da partida. */
	static Monte monte(String texto) {
		final String[] p = texto.trim().split(" "), n = p[0].split("-");
		final Item item = BuiltInRegistries.ITEM.getOptional(Identifier.parse(p[1]))
				.orElseThrow(() -> new IllegalArgumentException("não existe o item \"" + p[1] + "\""));
		final int de = Integer.parseInt(n[0]), ate = Integer.parseInt(n[n.length - 1]);
		if (de < 1 || ate < de || ate > item.getDefaultMaxStackSize())
			throw new IllegalArgumentException("quantidade errada em \"" + texto + "\"");
		return new Monte(item, de, ate);
	}
}
