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

			// 0) Escolha do inicial: a tela abre sozinha na primeira entrada
			log("tela na entrada: " + contexto.computeOnClient(mc -> mc.screen == null ? "nenhuma" : mc.screen.getClass().getSimpleName()));
			contexto.takeScreenshot("jogabilidade_0_escolha_inicial");
			contexto.runOnClient(mc -> {
				if (mc.screen instanceof br.galetocraft.client.tela.TelaInicial t)
					t.escolher("pirococo");
			});
			contexto.waitTicks(3);
			contexto.takeScreenshot("jogabilidade_0b_inicial_escolhido");
			contexto.runOnClient(mc -> {
				if (mc.screen instanceof br.galetocraft.client.tela.TelaInicial t)
					t.confirmar();
			});
			contexto.waitTicks(10);
			// introdução do Galetário abre sozinha depois do inicial
			log("tela depois do inicial: " + contexto.computeOnClient(mc -> mc.screen == null ? "nenhuma" : mc.screen.getClass().getSimpleName()));
			contexto.takeScreenshot("jogabilidade_0c_galetario_comeco");
			// mouse sobre o Fogo: só as setas dele acendem
			contexto.getInput().setCursorPos(270, 135);
			contexto.waitTicks(3);
			contexto.takeScreenshot("jogabilidade_0d_galetario_fogo");
			contexto.getInput().setCursorPos(0, 0);
			// Descoberta: encontro simulado com uma Esporocó que usou Esporos Venenosos (sem capturar)
			servidor.runOnServer(sv -> {
				final ServerPlayer p = sv.getPlayerList().getPlayers().get(0);
				final var esp = br.galetocraft.dados.DadosGaletocraft.get().especie("esporoco");
				br.galetocraft.captura.Descobertas.encontrar(p, esp);
				br.galetocraft.captura.Descobertas.verGolpe(p, esp, "esporos_venenosos");
			});
			contexto.waitTicks(5);
			contexto.setScreen(() -> new br.galetocraft.client.tela.TelaEspecie(new br.galetocraft.client.tela.TelaGaletario(1),
					br.galetocraft.dados.DadosGaletocraft.get().especie("esporoco")));
			contexto.waitTicks(5);
			contexto.takeScreenshot("jogabilidade_0e_especie_encontrada");
			contexto.setScreen(() -> new br.galetocraft.client.tela.TelaGaletario(1));
			contexto.waitTicks(5);
			contexto.takeScreenshot("jogabilidade_0f_galetario_inicio");
			contexto.setScreen(() -> null);
			contexto.waitTicks(5);
			final int base = servidor.computeOnServer(s -> EquipeTreinador.de(s.getPlayerList().getPlayers().get(0)).total());
			log("inicial: " + servidor.computeOnServer(s -> {
				final EquipeTreinador eq = EquipeTreinador.de(s.getPlayerList().getPlayers().get(0));
				return eq.escolheuInicial() + " " + (eq.equipe().isEmpty() ? "-" : eq.equipe().get(0).especie() + " Nv" + eq.equipe().get(0).individuo().nivel()
						+ " HP " + eq.equipe().get(0).individuo().atributo(br.galetocraft.dados.DadosGaletocraft.get().especie(eq.equipe().get(0).especie()), br.galetocraft.dados.Atributo.HP));
			}));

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
				capturou = servidor.computeOnServer(s -> EquipeTreinador.de(s.getPlayerList().getPlayers().get(0)).total() > base);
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
			while (t2 < 60 && servidor.computeOnServer(s -> EquipeTreinador.de(s.getPlayerList().getPlayers().get(0)).total()) < base + 2) {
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
			while (t3 < 60 && servidor.computeOnServer(s -> EquipeTreinador.de(s.getPlayerList().getPlayers().get(0)).total()) < base + 3) {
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
			// tela de golpes do primeiro galeto: tirar um golpe, ver a vaga livre, devolver e guardar
			contexto.setScreen(() -> new br.galetocraft.client.tela.TelaGolpes(new TelaEquipe(), net.minecraft.client.Minecraft.getInstance()
					.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).equipe().get(0)));
			contexto.waitTicks(5);
			contexto.takeScreenshot("jogabilidade_6e_golpes");
			final String tirado = contexto.computeOnClient(mc -> mc.screen instanceof br.galetocraft.client.tela.TelaGolpes t
					&& !t.escolha().isEmpty() ? t.escolha().get(0) : "");
			contexto.runOnClient(mc -> {
				if (mc.screen instanceof br.galetocraft.client.tela.TelaGolpes t && !tirado.isEmpty())
					t.alternar(tirado);
			});
			contexto.waitTicks(3);
			contexto.takeScreenshot("jogabilidade_6e_golpes_vaga_livre");
			contexto.runOnClient(mc -> {
				if (mc.screen instanceof br.galetocraft.client.tela.TelaGolpes t) {
					if (!tirado.isEmpty())
						t.alternar(tirado);
					t.guardar();
				}
			});
			contexto.waitTicks(10);
			log("golpes guardados no servidor: " + contexto.computeOnClient(mc -> mc.getSingleplayerServer().getPlayerList().getPlayers().get(0)
					.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).equipe().get(0).individuo().golpesEscolhidos()));
			contexto.setScreen(TelaEquipe::new);
			contexto.waitTicks(5);
			contexto.takeScreenshot("jogabilidade_6f_bando");
			contexto.setScreen(() -> new br.galetocraft.client.tela.TelaGaletario(1));
			contexto.waitTicks(5);
			contexto.takeScreenshot("jogabilidade_6b_galetario_especies");
			// clique na prancha do Pirococó (Nº 001): abre a ficha dele
			contexto.getInput().setCursorPos(125, 110);
			contexto.waitTicks(2);
			contexto.getInput().pressMouse(0);
			contexto.waitTicks(5);
			log("tela depois do clique na prancha: " + contexto.computeOnClient(mc -> mc.screen == null ? "nenhuma" : mc.screen.getClass().getSimpleName()));
			contexto.getInput().setCursorPos(0, 0);
			contexto.waitTicks(2);
			contexto.takeScreenshot("jogabilidade_6c_galetario_especie_nivel");
			// girar o modelo: de lado e de costas
			for (int graus : new int[] { 90, 180 }) {
				contexto.runOnClient(mc -> {
					if (mc.screen instanceof br.galetocraft.client.tela.TelaEspecie t)
						t.girar(graus, graus == 180 ? 15 : 0);
				});
				contexto.waitTicks(3);
				contexto.takeScreenshot("jogabilidade_6c_giro_" + graus);
			}
			// arrastar de verdade com o mouse sobre o modelo (de volta a ~0°)
			contexto.getInput().setCursorPos(240, 230);
			contexto.getInput().holdMouse(0);
			contexto.waitTicks(2);
			contexto.getInput().moveCursor(-90, 0);
			contexto.waitTicks(2);
			contexto.getInput().releaseMouse(0);
			contexto.getInput().setCursorPos(0, 0);
			contexto.waitTicks(3);
			contexto.takeScreenshot("jogabilidade_6c_giro_arrastado");
			contexto.runOnClient(mc -> {
				if (mc.screen instanceof br.galetocraft.client.tela.TelaEspecie t)
					t.abrirLista(1);
			});
			contexto.waitTicks(3);
			contexto.takeScreenshot("jogabilidade_6d_galetario_especie_mestre");
			contexto.runOnClient(mc -> {
				if (mc.screen instanceof br.galetocraft.client.tela.TelaEspecie t)
					t.mouseScrolled(0, 0, 0, -5);
			});
			contexto.waitTicks(3);
			contexto.takeScreenshot("jogabilidade_6d_galetario_especie_mestre_rolado");
			// Galolpeteca: a lista, um golpe já visto e um ainda desconhecido
			contexto.setScreen(() -> new br.galetocraft.client.tela.TelaGaletario(2));
			contexto.waitTicks(3);
			contexto.takeScreenshot("jogabilidade_6g_galolpeteca");
			for (String gid : new String[] { "crina_poderosa", "penas_de_brasa" }) {
				contexto.runOnClient(mc -> {
					if (mc.screen instanceof br.galetocraft.client.tela.TelaGaletario t)
						t.selecionarGolpe(gid);
				});
				contexto.waitTicks(3);
				contexto.takeScreenshot("jogabilidade_6g_galolpeteca_" + gid);
			}
			contexto.runOnClient(mc -> {
				if (mc.screen instanceof br.galetocraft.client.tela.TelaEspecie t)
					t.abrirLista(0);
			});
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

	/** Espera a linha do tempo da Rinha terminar (ou a tela fechar). */
	private static void esperarVez(ClientGameTestContext c) {
		for (int i = 0; i < 400; i++) {
			final Boolean pronto = c.computeOnClient(mc -> !(mc.screen instanceof TelaRinha t) || !t.aguardando());
			if (pronto)
				return;
			c.waitTick();
		}
	}

	/** Uma Rinha no mundo de teste: o galeto selvagem aparece na frente do jogador (só no teste). */
	private void rinha(ClientGameTestContext contexto, net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext servidor,
			String especie, boolean capturar, String rotulo) {
		contexto.waitTicks(20);
		servidor.runCommand("tp @p 0 -60 -4 0 10");
		servidor.runCommand("summon galetocraft:" + especie + " 0 -60 4 {Rotation:[180f,0f],NoAI:1b}");
		contexto.waitTicks(20);
		contexto.getInput().pressKey(br.galetocraft.client.GaletocraftClient.TECLA_LANCAR);
		contexto.waitTicks(25);
		if (tela(contexto) == null) {
			log(rotulo + ": a tela da Rinha NÃO abriu");
			return;
		}
		log(rotulo + ": tela da Rinha aberta pela tecla R");
		contexto.takeScreenshot(rotulo + "_1_apresentacao");
		contexto.runOnClient(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
		esperarVez(contexto);
		contexto.takeScreenshot(rotulo + "_2_sua_vez");
		if (!capturar) {
			contexto.runOnClient(mc -> {
				((TelaRinha) mc.screen).abrirMenu("golpes");
				((TelaRinha) mc.screen).destacarGolpe(((TelaRinha) mc.screen).quantosGolpes() - 1);
			});
			contexto.waitTicks(3);
			contexto.takeScreenshot(rotulo + "_3_golpes_e_descricao");
			contexto.runOnClient(mc -> {
				((TelaRinha) mc.screen).destacarGolpe(-1);
				((TelaRinha) mc.screen).escolherGolpe(((TelaRinha) mc.screen).quantosGolpes() - 1);
			});
			contexto.waitTicks(3);
			contexto.takeScreenshot(rotulo + "_3b_mira");
			contexto.runOnClient(mc -> {
				((TelaRinha) mc.screen).definirGuardaEMira(1, 1);
				((TelaRinha) mc.screen).abrirMenu("guarda");
			});
			contexto.waitTicks(3);
			contexto.takeScreenshot(rotulo + "_3c_guarda");
			contexto.runOnClient(mc -> ((TelaRinha) mc.screen).abrirMenu("galetos"));
			contexto.waitTicks(3);
			contexto.takeScreenshot(rotulo + "_3d_galetos");
			contexto.runOnClient(mc -> {
				((TelaRinha) mc.screen).destacarGolpe(-1);
				((TelaRinha) mc.screen).abrirMenu("principal");
				((TelaRinha) mc.screen).abrirDetalhes("meu");
			});
			contexto.waitTicks(3);
			contexto.takeScreenshot(rotulo + "_4_detalhes_meu");
			contexto.runOnClient(mc -> ((TelaRinha) mc.screen).abrirDetalhes("adv"));
			contexto.waitTicks(3);
			contexto.takeScreenshot(rotulo + "_5_detalhes_adv");
			contexto.runOnClient(mc -> ((TelaRinha) mc.screen).abrirDetalhes("ajuda"));
			contexto.waitTicks(3);
			contexto.takeScreenshot(rotulo + "_6_como_jogar");
			contexto.runOnClient(mc -> ((TelaRinha) mc.screen).abrirDetalhes(null));
		}

		for (int turno = 1; turno <= 40; turno++) {
			esperarVez(contexto);
			if (tela(contexto) == null)
				break;
			contexto.runOnClient(mc -> {
				final TelaRinha tr = (TelaRinha) mc.screen;
				final JsonObject e = tr.estado();
				if (e.get("trocaObrigatoria").getAsBoolean()) {
					final JsonArray eq = e.getAsJsonArray("equipe");
					for (int i = 0; i < eq.size(); i++)
						if (eq.get(i).getAsJsonObject().get("hp").getAsInt() > 0 && !eq.get(i).getAsJsonObject().get("ativo").getAsBoolean()) {
							tr.enviar("troca", i);
							return;
						}
				}
				if (capturar) {
					tr.enviar("captura", 0);
					return;
				}
				final JsonArray gs = e.getAsJsonArray("golpes");
				// golpe mais fraco que causa dano: a luta dura mais e a pressão nas Asas aparece
				int melhor = -1, poder = Integer.MAX_VALUE;
				for (int i = 0; i < gs.size(); i++) {
					final JsonObject g = gs.get(i).getAsJsonObject();
					if (g.get("pode").getAsBoolean() && g.get("poder").getAsInt() > 0 && g.get("poder").getAsInt() < poder) {
						poder = g.get("poder").getAsInt();
						melhor = i;
					}
				}
				tr.definirGuardaEMira(br.galetocraft.rinha.Regiao.TRONCO.ordinal(), br.galetocraft.rinha.Regiao.ASAS.ordinal());
				tr.enviar("golpe", Math.max(0, melhor));
			});
			contexto.waitTicks(30);
			if (turno == 1)
				contexto.takeScreenshot(rotulo + "_7_turno1_em_andamento");
			esperarVez(contexto);
			final TelaRinha depois = tela(contexto);
			if (depois != null) {
				log(rotulo + " turno " + turno + ": " + depois.estado().getAsJsonArray("log"));
				if (turno == 1)
					contexto.takeScreenshot(rotulo + "_8_turno1_fim");
				if (turno == 2 || turno == 3 || turno == 4)
					contexto.takeScreenshot(rotulo + "_8b_turno" + turno + "_fim");
				if (turno == 3) {
					contexto.runOnClient(mc -> ((TelaRinha) mc.screen).abrirDetalhes("adv"));
					contexto.waitTicks(3);
					contexto.takeScreenshot(rotulo + "_8c_adversario_golpes_vistos");
					contexto.runOnClient(mc -> ((TelaRinha) mc.screen).abrirDetalhes(null));
				}
			}
		}
		contexto.waitTicks(10);
		log(rotulo + ": fim; tela aberta=" + (tela(contexto) != null));
		contexto.takeScreenshot(rotulo + "_9_fim");
	}
}
