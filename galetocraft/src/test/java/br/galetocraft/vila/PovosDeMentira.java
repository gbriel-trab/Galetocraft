package br.galetocraft.vila;

import java.util.List;
import java.util.stream.IntStream;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.comercio.Pratos;
import br.galetocraft.itens.ItemDoTerreiro;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

/** Povos que só existem nas regras: com eles se prova a conta de quem mora com um povo, com quinze, com quantos se quiser. */
public final class PovosDeMentira {
	private static final String MOLDE = """
			{
				"galetos": ["castoroco", "morcegalo", "faiscoco"],
				"da_terra": ["galetocraft:prato_de_mentira", "minecraft:white_wool"],
				"guarda": "galetocraft:cofrinho",
				"areia": false,
				"gente": [
					{"corpo": "%1$s_0", "mulher": true, "idade": "moca"},
					{"corpo": "%1$s_1", "mulher": false, "idade": "adulto"},
					{"corpo": "%1$s_2", "mulher": true, "idade": "adulta"},
					{"corpo": "%1$s_3", "mulher": false, "idade": "moco"},
					{"corpo": "%1$s_4", "mulher": true, "idade": "velha"},
					{"corpo": "%1$s_5", "mulher": false, "idade": "velho"},
					{"corpo": "%1$s_6", "mulher": true, "idade": "adulta"},
					{"corpo": "%1$s_7", "mulher": false, "idade": "adulto"},
					{"corpo": "%1$s_8", "mulher": true, "idade": "crianca"},
					{"corpo": "%1$s_9", "mulher": false, "idade": "crianca"}
				],
				"tratamento": {"velha": "%%s-san", "velho": "%%s-san"},
				"prato": {"id": "prato_de_mentira", "fome": 6, "sustento": 0.7, "efeito": "minecraft:resistance", "segundos": 60},
				"lanterna": "minecraft:lantern",
				"bancas": {
					"quitutes": ["galetocraft:prato_de_mentira", "galetocraft:cha_de_boldo", "minecraft:bread", "minecraft:milk_bucket", "galetocraft:pena_cafune"],
					"botequim": ["galetocraft:cha_de_boldo", "galetocraft:prato_de_mentira", "galetocraft:caldo_de_cana", "galetocraft:pena_sereno"],
					"racao": ["galetocraft:quirera", "galetocraft:racao_de_treino", "minecraft:hay_block", "galetocraft:broa_de_fuba", "galetocraft:rapadura", {"8 minecraft:bamboo": 10}]
				}
			}
			""";

	private PovosDeMentira() {}

	public static List<PovoDoMundo> povos(int quantos) {
		return IntStream.range(0, quantos).mapToObj(i -> PovoDoMundo.ler("mentira" + (char) ('a' + i), dados("mentira" + (char) ('a' + i)))).toList();
	}

	static JsonObject dados(String id) {
		final JsonObject o = JsonParser.parseString(MOLDE.formatted(id)).getAsJsonObject();
		o.add("mulheres", nomes("Ela " + id));
		o.add("homens", nomes("Ele " + id));
		return o;
	}

	private static JsonArray nomes(String comeco) {
		final JsonArray l = new JsonArray();
		IntStream.range(0, 30).forEach(i -> l.add(comeco + " " + i));
		return l;
	}

	/** O prato deles, feito como os de verdade. Só com as listas do Minecraft abertas. */
	public static void registrarPrato() {
		final ResourceKey<Item> chave = ResourceKey.create(Registries.ITEM, GaletocraftMod.id("prato_de_mentira"));
		Registry.register(BuiltInRegistries.ITEM, chave, new ItemDoTerreiro(Pratos.propriedades(povos(1).getFirst().prato()).setId(chave)));
	}
}
