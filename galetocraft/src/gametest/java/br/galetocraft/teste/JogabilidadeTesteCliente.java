package br.galetocraft.teste;

import java.util.List;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.PenaCapturaItem;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.client.tela.TelaEquipe;
import br.galetocraft.client.tela.TelaGaleto;
import br.galetocraft.client.tela.TelaRinha;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import br.galetocraft.registro.ModEntidades;
import br.galetocraft.registro.ModItens;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;

/**
 * Teste das fases 1–3 da jogabilidade (só roda com GALETO_JOGABILIDADE=1):
 * Pena entregue na entrada, ficha do indivíduo, galetos nos biomas certos e captura de verdade pelo botão direito.
 * Escreve o relatório no log ("[JOGABILIDADE]") e tira prints.
 */
@SuppressWarnings("UnstableApiUsage")
public class JogabilidadeTesteCliente implements FabricClientGameTest {
	private static void log(String s) {
		System.out.println("[JOGABILIDADE] " + s);
	}

	@Override
	public void runTest(ClientGameTestContext contexto) {
		if (System.getenv("GALETO_JOGABILIDADE") == null)
			return;
		contexto.runOnClient(mc -> mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0));

		try (TestSingleplayerContext mundo = contexto.worldBuilder().create()) {
			mundo.getClientWorld().waitForChunksRender();
			final var servidor = mundo.getServer();
			servidor.runCommand("time set noon");
			servidor.runCommand("weather clear");
			servidor.runCommand("gamerule doMobSpawning false");
			contexto.waitTicks(20);

			// 1) Pena entregue na primeira entrada
			final String pena = servidor.computeOnServer(s -> {
				final ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				for (int i = 0; i < p.getInventory().getContainerSize(); i++)
					if (p.getInventory().getItem(i).is(ModItens.PENA_CAPTURA))
						return "slot " + i + ", nível " + PenaCapturaItem.nivel(p.getInventory().getItem(i));
				return "AUSENTE";
			});
			log("Pena no inventário: " + pena);

			// 2) Galetos nos biomas do habitat
			servidor.runOnServer(s -> {
				final var biomas = s.registryAccess().lookupOrThrow(Registries.BIOME);
				for (String b : List.of("savanna", "badlands", "beach", "stony_shore", "dark_forest", "swamp", "plains", "desert")) {
					final Biome bioma = biomas.getValue(ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(b)));
					final StringBuilder sb = new StringBuilder();
					bioma.getMobSettings().getMobs(MobCategory.CREATURE).unwrap().forEach(e -> {
						final EntityType<?> t = e.value().type();
						if (t.getDescriptionId().contains("galetocraft"))
							sb.append(t.getDescriptionId().replace("entity.galetocraft.", "")).append(" ");
					});
					log("bioma " + b + ": " + (sb.length() == 0 ? "-" : sb.toString().trim()));
				}
			});

			// 3) Pirococó parado na frente da câmera; ficha do indivíduo
			servidor.runCommand("tp @p 0 -60 -4 0 10");
			servidor.runCommand("summon galetocraft:pirococo 0 -60 3 {Rotation:[180f,0f],NoAI:1b}");
			contexto.waitTicks(10);
			servidor.runCommand("item replace entity @p weapon.mainhand with galetocraft:pena_captura");
			contexto.waitTicks(20);
			mundo.getClientWorld().waitForChunksRender();
			contexto.takeScreenshot("jogabilidade_1_pena");

			// 4) Captura de verdade: botão direito mirando no Pirococó (a 7 blocos) até dar certo
			int tentativas = 0;
			boolean capturou = false;
			while (tentativas < 60 && !capturou) {
				contexto.getInput().pressKey(o -> o.keyUse);
				tentativas++;
				contexto.waitTicks(3);
				capturou = servidor.computeOnServer(s -> EquipeTreinador.de(s.getPlayerList().getPlayers().get(0)).total() > 0);
				if (tentativas == 1)
					contexto.takeScreenshot("jogabilidade_2_primeira_tentativa");
			}
			log("captura: " + (capturou ? "SUCESSO" : "FALHOU") + " depois de " + tentativas + " tentativa(s)");
			contexto.takeScreenshot("jogabilidade_3_depois_da_captura");

			final String estado = servidor.computeOnServer(s -> {
				final ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				final EquipeTreinador eq = EquipeTreinador.de(p);
				final long restantes = p.level().getEntitiesOfClass(GaloEntity.class, p.getBoundingBox().inflate(20)).size();
				return "equipe=" + eq.equipe().size() + " reservas=" + eq.reservas().size() + " galetos no mundo=" + restantes
						+ " xp da pena=" + PenaCapturaItem.xp(p.getMainHandItem());
			});
			log(estado);

			// 5) /galetos
			servidor.runCommand("execute as @p run galetos");
			contexto.waitTicks(10);
			contexto.takeScreenshot("jogabilidade_4_comando_galetos");

			// 6) Cocórrego e Esporocó também capturáveis (mais 2)
			servidor.runCommand("summon galetocraft:cocorrego 0 -60 4 {Rotation:[180f,0f],NoAI:1b}");
			contexto.waitTicks(10);
			int t2 = 0;
			while (t2 < 60 && servidor.computeOnServer(s -> EquipeTreinador.de(s.getPlayerList().getPlayers().get(0)).total()) < 2) {
				contexto.getInput().pressKey(o -> o.keyUse);
				t2++;
				contexto.waitTicks(3);
			}
			log("Cocórrego: " + t2 + " tentativa(s); total=" + servidor.computeOnServer(
					s -> EquipeTreinador.de(s.getPlayerList().getPlayers().get(0)).total()));
			log("tipos registrados: pirococo + " + ModEntidades.GALOS.size() + " galos");

			// 7) Esporocó e a tela da Equipe (tecla G) com a ficha de cada galeto
			servidor.runCommand("summon galetocraft:esporoco 0 -60 3 {Rotation:[180f,0f],NoAI:1b}");
			contexto.waitTicks(10);
			int t3 = 0;
			while (t3 < 60 && servidor.computeOnServer(s -> EquipeTreinador.de(s.getPlayerList().getPlayers().get(0)).total()) < 3) {
				contexto.getInput().pressKey(o -> o.keyUse);
				t3++;
				contexto.waitTicks(3);
			}
			log("Esporocó: " + t3 + " tentativa(s)");
			contexto.waitTicks(10);
			contexto.getInput().pressKey(br.galetocraft.client.GaletocraftClient.TECLA_EQUIPE);
			contexto.waitTicks(10);
			log("tela aberta pela tecla G: " + contexto.computeOnClient(mc -> mc.screen == null ? "nenhuma" : mc.screen.getClass().getSimpleName()));
			contexto.takeScreenshot("jogabilidade_5_tela_equipe");
			final int n = contexto.computeOnClient(mc -> mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).equipe().size());
			log("equipe no cliente: " + n);
			for (int i = 0; i < n; i++) {
				final int k = i;
				contexto.setScreen(() -> new TelaGaleto(new TelaEquipe(), net.minecraft.client.Minecraft.getInstance().player
						.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).equipe().get(k)));
				contexto.waitTicks(5);
				contexto.takeScreenshot("jogabilidade_6_ficha_" + i);
			}
			contexto.setScreen(() -> null);
			contexto.waitTicks(5);

			// 8) Rinha: arremessar (R) o primeiro galeto num Pirococó selvagem e lutar até o fim
			rinha(contexto, servidor, "pirococo", false, "rinha_a");
			// 9) Rinha com captura pela Pena (ITENS)
			rinha(contexto, servidor, "esporoco", true, "rinha_b");
			log("equipe final: " + servidor.computeOnServer(s -> {
				final EquipeTreinador eq = EquipeTreinador.de(s.getPlayerList().getPlayers().get(0));
				final StringBuilder sb = new StringBuilder();
				eq.equipe().forEach(g -> sb.append(g.especie()).append(" Nv").append(g.individuo().nivel())
						.append(" xp").append(g.individuo().xp()).append("; "));
				return sb + " reservas=" + eq.reservas().size();
			}));
		}
	}

	private static TelaRinha tela(ClientGameTestContext c) {
		return c.computeOnClient(mc -> mc.screen instanceof TelaRinha t ? t : null);
	}

	/** Uma Rinha no mundo de teste: o galeto selvagem aparece na frente do jogador (só no teste). */
	private void rinha(ClientGameTestContext contexto, net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext servidor,
			String especie, boolean capturar, String rotulo) {
		contexto.waitTicks(20);
		servidor.runCommand("tp @p 0 -60 -4 0 10");
		servidor.runCommand("summon galetocraft:" + especie + " 0 -60 4 {Rotation:[180f,0f]}");
		contexto.waitTicks(20);
		log(rotulo + ": tela antes do R = " + contexto.computeOnClient(mc -> mc.screen == null ? "nenhuma" : mc.screen.getClass().getSimpleName()));
		contexto.getInput().pressKey(br.galetocraft.client.GaletocraftClient.TECLA_LANCAR);
		contexto.waitTicks(15);
		if (tela(contexto) == null) {
			log(rotulo + ": a tela da Rinha NÃO abriu");
			return;
		}
		log(rotulo + ": tela da Rinha aberta pela tecla R");
		contexto.takeScreenshot(rotulo + "_1_inicio");
		contexto.runOnClient(mc -> ((TelaRinha) mc.screen).abrirMenu("golpes"));
		contexto.waitTicks(3);
		contexto.takeScreenshot(rotulo + "_2_golpes");
		contexto.runOnClient(mc -> ((TelaRinha) mc.screen).abrirMenu("principal"));

		for (int turno = 1; turno <= 40; turno++) {
			if (tela(contexto) == null)
				break;
			contexto.runOnClient(mc -> {
				final TelaRinha tr = (TelaRinha) mc.screen;
				final JsonObject e = tr.estado();
				if (e.get("trocaObrigatoria").getAsBoolean()) {
					final JsonArray eq = e.getAsJsonArray("equipe");
					for (int i = 0; i < eq.size(); i++)
						if (eq.get(i).getAsJsonObject().get("hp").getAsInt() > 0) {
							tr.enviar("troca", i);
							return;
						}
				}
				if (capturar) {
					tr.enviar("captura", 0);
					return;
				}
				final JsonArray gs = e.getAsJsonArray("golpes");
				int melhor = -1, poder = -1;
				for (int i = 0; i < gs.size(); i++) {
					final JsonObject g = gs.get(i).getAsJsonObject();
					if (g.get("pode").getAsBoolean() && g.get("poder").getAsInt() > poder) {
						poder = g.get("poder").getAsInt();
						melhor = i;
					}
				}
				tr.enviar("golpe", Math.max(0, melhor));
			});
			contexto.waitTicks(6);
			if (turno == 1)
				contexto.takeScreenshot(rotulo + "_3_turno1");
			final TelaRinha depois = tela(contexto);
			if (depois != null)
				log(rotulo + " turno " + turno + ": " + depois.estado().getAsJsonArray("log"));
		}
		contexto.waitTicks(10);
		log(rotulo + ": fim; tela aberta=" + (tela(contexto) != null));
		contexto.takeScreenshot(rotulo + "_4_fim");
	}
}
