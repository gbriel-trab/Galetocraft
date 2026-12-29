package br.galetocraft.teste;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.QuadrosDasAlas;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * GALETO_QUADROS=1: um mundo de antes dos quadros, com três alas completas, é fechado e aberto de novo. Os quadros chegam na
 * entrada, uma vez só, com um aviso só; e o que já estava na parede continua o mesmo.
 */
@SuppressWarnings("UnstableApiUsage")
public class QuadrosMundoTesteCliente implements FabricClientGameTest {
	private static final List<String> COMPLETAS = List.of("colossais", "galiformes", "hidromorfos");
	private final List<String> falhas = new ArrayList<>();

	@Override
	public void runTest(ClientGameTestContext contexto) {
		if (System.getenv("GALETO_QUADROS") == null)
			return;
		TesteLeve.preparar(contexto, 854, 480);
		final TestWorldSave salvo;
		try (TestSingleplayerContext mundo = contexto.worldBuilder().create()) {
			TesteLeve.esperarMundo(contexto, mundo);
			contexto.waitTicks(30);
			mundo.getServer().runCommand("fill 2 -60 6 8 -56 6 oak_planks");
			mundo.getServer().runOnServer(s -> {
				final ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				final Map<String, Descobertas.Registro> m = new java.util.HashMap<>();
				// a turma inteira de cada uma das três, do jeito que ela está hoje
				for (QuadrosDasAlas.Ala a : QuadrosDasAlas.alas())
					if (COMPLETAS.contains(a.slug()))
						a.turma().forEach(e -> m.put(e.id(), new Descobertas.Registro(true, List.of(), List.of())));
				p.setAttached(Descobertas.TIPO, new Descobertas(Map.copyOf(m), Map.of()));
				p.removeAttached(QuadrosDasAlas.TIPO);
				p.level().addFreshEntity(new Painting(p.level(), new BlockPos(5, -59, 5), Direction.NORTH,
						QuadrosDasAlas.item(p.registryAccess(), "fitomorfos").orElseThrow().get(DataComponents.PAINTING_VARIANT)));
			});
			contexto.waitTicks(5);
			salvo = mundo.getWorldSave();
		}
		for (int vez = 1; vez <= 2; vez++)
			try (TestSingleplayerContext mundo = salvo.open()) {
				TesteLeve.esperarMundo(contexto, mundo);
				mundo.getServer().runCommand("tp @p 5 -60 0 0 0");
				contexto.waitTicks(40);
				final String q = vez == 1 ? "" : " (abrindo de novo)";
				conferir(List.of("ala_colossais", "ala_galiformes", "ala_hidromorfos"), mundo.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().getFirst()
						.getInventory().getNonEquipmentItems().stream().filter(i -> i.is(Items.PAINTING)).map(QuadrosMundoTesteCliente::qual).sorted().toList()), "os três quadros, um de cada" + q);
				conferir(List.of("ala_fitomorfos"), mundo.getServer().computeOnServer(s -> {
					final ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
					return p.level().getEntitiesOfClass(Painting.class, p.getBoundingBox().inflate(60)).stream().map(o -> o.getVariant().unwrapKey().orElseThrow().identifier().getPath()).toList();
				}), "o da parede continua o mesmo" + q);
				contexto.runOnClient(mc -> mc.setScreen(null));
				contexto.waitTicks(3);
				contexto.takeScreenshot("quadros_mundo_antigo_" + vez);
			}
		System.out.println("[QuadrosMundo] " + (falhas.isEmpty() ? "tudo certo" : falhas.size() + " erros"));
		if (!falhas.isEmpty())
			throw new AssertionError(String.join("\n", falhas));
	}

	private static String qual(ItemStack s) {
		final var v = s.get(DataComponents.PAINTING_VARIANT);
		return (v == null ? "comum" : v.unwrapKey().orElseThrow().identifier().getPath()) + (s.getCount() > 1 ? " x" + s.getCount() : "");
	}

	private void conferir(Object esperado, Object veio, String oQue) {
		final boolean certo = esperado.equals(veio);
		System.out.println("[QuadrosMundo] " + (certo ? "OK  " : "ERRO ") + oQue + " (esperado " + esperado + ", veio " + veio + ")");
		if (!certo)
			falhas.add(oQue);
	}
}
