package br.galetocraft.mato;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;

/** Abre às cenas de teste o que a vida no mato guarda para si. */
public final class AcessoMato {
	private AcessoMato() {}

	/** Os ninhos cheios que já nasceram a até tantos blocos, contados por lugar. */
	public static Map<String, Integer> ninhos(ServerPlayer p, int raio) {
		final ServerLevel mundo = p.level();
		final Map<String, Integer> m = new TreeMap<>();
		achar(p, raio).forEach(b -> m.merge(Achados.lugar(mundo, b).id(), 1, Integer::sum));
		return m;
	}

	public static List<BlockPos> achar(ServerPlayer p, int raio) {
		final ServerLevel mundo = p.level();
		return mundo.getPoiManager().getInSquare(t -> t.value() == NinhoDoMatoBlock.ponto(), p.blockPosition(), raio, PoiManager.Occupancy.ANY).map(PoiRecord::getPos)
				.map(BlockPos::immutable).toList();
	}

	public static int emCima() {
		return Bravos.EM_CIMA;
	}

	/** Mexeram no ninho dele. */
	public static void ofender(br.galetocraft.entidade.GaloEntity g) {
		Bravos.ofender(g);
	}

	public static boolean ligado(ServerLevel mundo) {
		return Bravos.ligado(mundo);
	}

	public static List<net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable>> baus() {
		return Leitura.ler("achados.json").getAsJsonObject("baus").keySet().stream().filter(k -> k.contains("chests/"))
				.map(k -> net.minecraft.resources.ResourceKey.create(Registries.LOOT_TABLE, net.minecraft.resources.Identifier.parse(k))).toList();
	}
}
