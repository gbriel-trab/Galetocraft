package br.galetocraft.mato;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mato.Leitura.Monte;
import br.galetocraft.ninho.Surpresas;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.spawn.Visitas;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import org.jspecify.annotations.Nullable;

/**
 * O que se acha explorando ({@code galetocraft_dados/achados.json}): os ninhos do mato ({@link NinhoDoMatoBlock}) e as penas nos
 * baús das construções do Minecraft. Cada lugar guarda uma coisa diferente, para a viagem ter destino e não ser loteria.
 */
public final class Achados {
	/** Um lugar do mundo e o que os ninhos dele têm. */
	record Lugar(String id, @Nullable Identifier mundo, boolean debaixoDaTerra, int abaixoDe, List<String> biomas, List<Monte> comum, List<Monte> bom,
			List<Monte> otimo) {
		boolean serve(ServerLevel onde, BlockPos pos) {
			if (mundo != null)
				return onde.dimension().identifier().equals(mundo);
			return pos.getY() < abaixoDe && (!debaixoDaTerra || embaixo(onde, pos)) && (biomas.isEmpty() || HabitatGaletos.combina(onde.getBiome(pos), biomas));
		}
	}

	private record NoBau(int chance, Monte oque) {}

	private static final JsonObject O = Leitura.ler("achados.json");
	private static final int BOM = O.get("bom").getAsInt(), OTIMO = O.get("otimo").getAsInt(), DONO = O.get("dono").getAsInt();
	/** De quantos blocos o companheiro percebe um ninho cheio. */
	public static final int FAREJA = O.get("fareja").getAsInt();
	static final List<Lugar> LUGARES = O.getAsJsonObject("lugares").entrySet().stream().map(e -> lugar(e.getKey(), e.getValue().getAsJsonObject())).toList();
	private static final Map<ResourceKey<LootTable>, List<NoBau>> BAUS = new LinkedHashMap<>();

	private Achados() {}

	static void registrar() {
		for (Map.Entry<String, JsonElement> e : O.getAsJsonObject("baus").entrySet())
			BAUS.put(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(e.getKey())), e.getValue().getAsJsonArray().asList().stream()
					.map(JsonElement::getAsJsonArray).map(a -> new NoBau(a.get(0).getAsInt(), Leitura.monte(a.get(1).getAsString()))).toList());
		LootTableEvents.MODIFY.register((qual, tabela, origem, registros) -> {
			if (!origem.isBuiltin()) // quem trocou o baú inteiro num pacote de dados sabe o que quer nele
				return;
			for (NoBau n : BAUS.getOrDefault(qual, List.of()))
				tabela.withPool(LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(n.chance() / 100f)).add(LootItem.lootTableItem(n.oque().item())
						.apply(SetItemCountFunction.setCount(UniformGenerator.between(n.oque().de(), n.oque().ate())))));
		});
	}

	private static Lugar lugar(String id, JsonObject l) {
		return new Lugar(id, l.has("mundo") ? Identifier.parse(l.get("mundo").getAsString()) : null, l.has("debaixo_da_terra"),
				l.has("abaixo_de") ? l.get("abaixo_de").getAsInt() : Integer.MAX_VALUE,
				l.has("biomas") ? l.getAsJsonArray("biomas").asList().stream().map(JsonElement::getAsString).toList() : List.of(),
				montes(l.getAsJsonArray("comum")), montes(l.getAsJsonArray("bom")), montes(l.getAsJsonArray("otimo")));
	}

	private static List<Monte> montes(JsonArray a) {
		return a.asList().stream().map(e -> Leitura.monte(e.getAsString())).toList();
	}

	/** Os lugares de ninho, na ordem do arquivo. */
	public static List<String> lugares() {
		return LUGARES.stream().map(Lugar::id).toList();
	}

	/** Em caverna: sem luz do céu e com o chão do mundo por cima. */
	private static boolean embaixo(ServerLevel mundo, BlockPos pos) {
		return mundo.getBrightness(LightLayer.SKY, pos) == 0 && mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) > pos.getY() + 6;
	}

	static Lugar lugar(ServerLevel mundo, BlockPos pos) {
		return LUGARES.stream().filter(l -> l.serve(mundo, pos)).findFirst().orElse(LUGARES.getLast());
	}

	/** O que este ninho tem: duas coisas comuns do lugar, talvez uma boa e, raramente, uma ótima. */
	static List<ItemStack> noNinho(Lugar l, RandomSource sorte) {
		final List<ItemStack> tem = new ArrayList<>();
		final int um = sorte.nextInt(l.comum().size()), outro = (um + 1 + sorte.nextInt(l.comum().size() - 1)) % l.comum().size();
		tem.add(l.comum().get(um).pilha(sorte, 0));
		tem.add(l.comum().get(outro).pilha(sorte, 0));
		if (sorte.nextInt(100) < BOM)
			tem.add(l.bom().get(sorte.nextInt(l.bom().size())).pilha(sorte, 0));
		if (sorte.nextInt(100) < OTIMO)
			tem.add(l.otimo().get(sorte.nextInt(l.otimo().size())).pilha(sorte, 0));
		return tem;
	}

	/** Alguém esvaziou este ninho: às vezes, o dono está por perto e não gosta nada. */
	static void mexeu(ServerPlayer p, BlockPos pos) {
		final ServerLevel mundo = (ServerLevel) p.level();
		Trilha.ninho(p, lugar(mundo, pos).id());
		Surpresas.noMato(p, pos, mundo.dimension() == ServerLevel.OVERWORLD && embaixo(mundo, pos));
		if (Bravos.ligado(mundo) && !EquipeTreinador.de(p).equipe().isEmpty() && !Bravos.abrigada(p) && p.getRandom().nextInt(100) < DONO) {
			final GaloEntity dono = Visitas.trazerComum(p, 7, 14);
			if (dono != null)
				dono.embravecer(true);
		}
	}

	/** O ninho cheio mais perto daqui, num pedaço de mundo carregado. */
	public static Optional<BlockPos> ninhoPerto(ServerLevel mundo, BlockPos daqui, int raio) {
		return mundo.getPoiManager().findClosest(t -> t.value() == NinhoDoMatoBlock.ponto(), daqui, raio, PoiManager.Occupancy.ANY);
	}
}
