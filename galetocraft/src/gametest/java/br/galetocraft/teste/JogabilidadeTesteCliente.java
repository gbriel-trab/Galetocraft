package br.galetocraft.teste;

import java.util.List;

import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.EquipeTreinador;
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
import net.minecraft.world.entity.MobCategory;

/**
 * Teste das fases 1–3 da jogabilidade (só roda com GALETO_JOGABILIDADE=1):
 * Pena entregue na entrada, ficha do indivíduo, galetos nos biomas certos e captura de verdade pelo botão direito.
 * Escreve o relatório no log ("[JOGABILIDADE]") e tira prints.
 */
@SuppressWarnings("UnstableApiUsage")
public class JogabilidadeTesteCliente implements FabricClientGameTest {
	private static final List<String> FALHAS = new java.util.ArrayList<>();

	private static void log(String s) {
		System.out.println("[JOGABILIDADE] " + s);
	}

	/** Anota no log e, se não for verdade, a rodada termina com erro (depois de tirar todas as fotos). */
	private static void conferir(boolean certo, String oQue) {
		log((certo ? "OK  " : "ERRO ") + oQue);
		if (!certo)
			FALHAS.add(oQue);
	}

	private static void conferirIgual(Object esperado, Object veio, String oQue) {
		conferir(java.util.Objects.equals(esperado, veio), oQue + " (esperado " + esperado + ", veio " + veio + ")");
	}

	/** O nome da tela aberta agora. */
	private static String nomeDaTela(ClientGameTestContext c) {
		return c.computeOnClient(mc -> mc.screen == null ? "nenhuma" : mc.screen.getClass().getSimpleName());
	}

	@Override
	public void runTest(ClientGameTestContext contexto) {
		if (System.getenv("GALETO_JOGABILIDADE") == null)
			return;
		TesteLeve.preparar(contexto, 854, 480);
		FALHAS.clear();

		try (TestSingleplayerContext mundo = contexto.worldBuilder().create()) {
			TesteLeve.esperarMundo(contexto, mundo);
			final var servidor = mundo.getServer();
			servidor.runCommand("time set noon");
			servidor.runCommand("weather clear");
			servidor.runCommand("gamerule spawn_mobs false");
			contexto.waitTicks(20);

			// 0) Escolha do inicial: a tela abre sozinha na primeira entrada
			conferirIgual("TelaInicial", nomeDaTela(contexto), "a escolha do inicial abre na primeira entrada");
			contexto.takeScreenshot("jogabilidade_0_escolha_inicial");
			contexto.runOnClient(mc -> {
				if (mc.screen instanceof br.galetocraft.client.tela.TelaInicial t)
					t.escolher("cinerim");
			});
			contexto.waitTicks(3);
			contexto.takeScreenshot("jogabilidade_0b_inicial_escolhido");
			contexto.runOnClient(mc -> {
				if (mc.screen instanceof br.galetocraft.client.tela.TelaInicial t)
					t.confirmar();
			});
			contexto.waitTicks(10);
			// a estreia tem a cena dela (EstreiaCena); aqui, "Já sei jogar"
			contexto.runOnClient(mc -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new br.galetocraft.estreia.Estreia.Resposta(false)));
			// a escolha volta direto ao mundo: quem ensina é o guia, e o Galetário espera a pessoa abrir
			conferirIgual("nenhuma", nomeDaTela(contexto), "depois do inicial, direto para o mundo");
			contexto.setScreen(() -> new br.galetocraft.client.tela.TelaGaletario(1));
			contexto.waitTicks(5);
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
			conferirIgual("true [cinerim]", servidor.computeOnServer(s -> {
				final EquipeTreinador eq = EquipeTreinador.de(s.getPlayerList().getPlayers().get(0));
				return eq.escolheuInicial() + " " + eq.equipe().stream().map(EquipeTreinador.Guardado::especie).toList();
			}), "o inicial escolhido está no Bando");

			// 1) Pena entregue na primeira entrada
			final String pena = servidor.computeOnServer(s -> {
				final ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				for (int i = 0; i < p.getInventory().getContainerSize(); i++)
					if (p.getInventory().getItem(i).is(ModItens.PENA_CAPTURA))
						return "slot " + i + ", nível " + br.galetocraft.jogador.PenaDoJogador.nivel(p);
				return "AUSENTE";
			});
			conferir(!"AUSENTE".equals(pena), "a Pena chega na primeira entrada: " + pena);

			// 2) Quem mora em cada bioma. Eles chegam de visita (br.galetocraft.spawn.Visitas): nenhum galeto na lista de animais
			servidor.runOnServer(s -> {
				final var biomas = s.registryAccess().lookupOrThrow(Registries.BIOME);
				for (String b : List.of("savanna", "badlands", "beach", "stony_shore", "dark_forest", "swamp", "plains", "desert")) {
					final var bioma = biomas.getOrThrow(ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(b)));
					final List<String> moram = br.galetocraft.spawn.HabitatGaletos.quemMora(bioma);
					log("bioma " + b + ": " + (moram.isEmpty() ? "só quem está de passagem" : String.join(" ", moram)));
					if (moram.isEmpty())
						throw new AssertionError("ninguém mora no bioma " + b);
					bioma.value().getMobSettings().getMobs(MobCategory.CREATURE).unwrap().forEach(e -> {
						if (e.value().type().getDescriptionId().contains("galetocraft"))
							throw new AssertionError("galeto na lista de animais do bioma " + b);
					});
				}
			});

			// 3) Pirococó parado na frente da câmera; ficha do indivíduo
			servidor.runCommand("tp @p 0 -60 -4 0 10");
			servidor.runCommand("summon galetocraft:pirococo 0 -60 3 {Rotation:[180f,0f],NoAI:1b}");
			contexto.waitTicks(10);
			servidor.runCommand("item replace entity @p weapon.mainhand with galetocraft:pena_captura");
			contexto.waitTicks(20);
			TesteLeve.esperarMundo(contexto, mundo);
			contexto.takeScreenshot("jogabilidade_1_pena");

			// 4) Captura de verdade: botão direito mirando no Pirococó (a 7 blocos)
			usarPena(contexto, servidor, "jogabilidade_2_primeira_tentativa");
			conferir(servidor.computeOnServer(s -> EquipeTreinador.de(s.getPlayerList().getPlayers().get(0)).total() > base), "o Pirococó veio para o Bando");
			contexto.takeScreenshot("jogabilidade_3_depois_da_captura");

			final String estado = servidor.computeOnServer(s -> {
				final ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				final EquipeTreinador eq = EquipeTreinador.de(p);
				final long restantes = p.level().getEntitiesOfClass(GaloEntity.class, p.getBoundingBox().inflate(20)).size();
				return "equipe=" + eq.equipe().size() + " reservas=" + eq.reservas().size() + " galetos no mundo=" + restantes
						+ " xp da pena=" + br.galetocraft.jogador.PenaDoJogador.xp(p);
			});
			log(estado);

			// 5) /galetos
			servidor.runCommand("execute as @p run galetos");
			contexto.waitTicks(10);
			contexto.takeScreenshot("jogabilidade_4_comando_galetos");

			// 6) Cocórrego e Esporocó também capturáveis (mais 2)
			servidor.runCommand("summon galetocraft:cocorrego 0 -60 4 {Rotation:[180f,0f],NoAI:1b}");
			contexto.waitTicks(10);
			usarPena(contexto, servidor, "jogabilidade_4_cocorrego");
			conferirIgual(base + 2, servidor.computeOnServer(s -> EquipeTreinador.de(s.getPlayerList().getPlayers().get(0)).total()), "o Cocórrego também");
			conferirIgual(br.galetocraft.dados.DadosGaletocraft.get().totalEspecies(), ModEntidades.GALOS.size(), "espécies no jogo");

			// 7) Esporocó e a tela da Equipe (tecla G) com a ficha de cada galeto
			servidor.runCommand("summon galetocraft:esporoco 0 -60 3 {Rotation:[180f,0f],NoAI:1b}");
			contexto.waitTicks(10);
			usarPena(contexto, servidor, "jogabilidade_4_esporoco");
			conferirIgual(base + 3, servidor.computeOnServer(s -> EquipeTreinador.de(s.getPlayerList().getPlayers().get(0)).total()), "e o Esporocó");
			contexto.waitTicks(10);
			contexto.getInput().pressKey(br.galetocraft.client.GaletocraftClient.TECLA_EQUIPE);
			contexto.waitTicks(10);
			conferirIgual("TelaEquipe", nomeDaTela(contexto), "a tecla G abre o Bando");
			contexto.takeScreenshot("jogabilidade_5_tela_equipe");
			final int n = contexto.computeOnClient(mc -> mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).equipe().size());
			conferirIgual(base + 3, n, "o Bando na tela tem todos");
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
			final List<String> guardados = servidor.computeOnServer(s -> EquipeTreinador.de(s.getPlayerList().getPlayers().get(0)).equipe().get(0).individuo().golpesEscolhidos());
			conferir(!tirado.isEmpty() && guardados.contains(tirado), "os golpes escolhidos ficam guardados: " + guardados);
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
			conferirIgual("TelaEspecie", nomeDaTela(contexto), "o clique na prancha abre a espécie");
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
			// 10) Plantel: um galeto guardado, troca com o bando e volta
			plantel(contexto, servidor);
			// 11) Mestre Elemental: conversa e treino
			treinoMestre(contexto, servidor);
			log("equipe final: " + servidor.computeOnServer(s -> {
				final EquipeTreinador eq = EquipeTreinador.de(s.getPlayerList().getPlayers().get(0));
				final StringBuilder sb = new StringBuilder();
				eq.equipe().forEach(g -> sb.append(g.especie()).append(" Nv").append(g.individuo().nivel())
						.append(" xp").append(g.individuo().xp()).append("; "));
				return sb + " reservas=" + eq.reservas().size();
			}));
		}
		if (!FALHAS.isEmpty())
			throw new AssertionError("Jogabilidade: " + String.join("\n", FALHAS));
		log("tudo certo");
	}

	private void plantel(ClientGameTestContext contexto, net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext servidor) {
		// garante alguém no plantel (com o bando cheio, a captura vai para lá)
		servidor.runOnServer(s -> {
			final var p = s.getPlayerList().getPlayers().get(0);
			EquipeTreinador eq = EquipeTreinador.de(p);
			while (eq.equipe().size() < EquipeTreinador.VAGAS_EQUIPE || eq.reservas().isEmpty()) {
				final var esp = br.galetocraft.dados.DadosGaletocraft.get().especie("cocorrego");
				eq = eq.comCapturado(new EquipeTreinador.Guardado(java.util.UUID.randomUUID(), "cocorrego",
						br.galetocraft.galo.Individuo.novo(esp, p.getRandom(), 2)));
			}
			EquipeTreinador.gravar(p, eq);
		});
		contexto.waitTicks(5);
		servidor.runOnServer(s -> { // a tela só mexe em quem está guardado com o bloco por perto
			final var p = s.getPlayerList().getPlayers().get(0);
			final var onde = p.blockPosition().above(2);
			p.level().setBlockAndUpdate(onde, br.galetocraft.registro.CaixaBlock.CAIXA.defaultBlockState());
			p.level().setBlockAndUpdate(onde.above(), br.galetocraft.registro.CaixaBlock.CAIXA.defaultBlockState()
					.setValue(br.galetocraft.registro.CaixaBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
			br.galetocraft.captura.Caixas.abrir(p, onde);
		});
		contexto.waitTicks(5);
		contexto.takeScreenshot("plantel_1");
		final List<java.util.UUID> bando = ids(servidor, false), plantel = ids(servidor, true);
		contexto.runOnClient(mc -> {
			final EquipeTreinador eq = mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
			((br.galetocraft.client.tela.TelaCaixa) mc.screen).pedir("trocar", eq.equipe().get(1).id(), eq.reservas().get(0).id());
		});
		contexto.waitTicks(10);
		contexto.takeScreenshot("plantel_2_trocado");
		conferir(ids(servidor, false).get(1).equals(plantel.get(0)) && ids(servidor, true).contains(bando.get(1)), "plantel: o guardado e o do Bando trocam de lugar: " + resumoBando(servidor));
		contexto.runOnClient(mc -> {
			final EquipeTreinador eq = mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
			((br.galetocraft.client.tela.TelaCaixa) mc.screen).pedir("frente", eq.equipe().get(1).id(), null);
		});
		contexto.waitTicks(10);
		conferir(ids(servidor, false).get(0).equals(plantel.get(0)), "plantel: o segundo passa para a frente: " + resumoBando(servidor));
		// desfaz a ordem para o treino usar o Pirococó como aprendiz
		contexto.runOnClient(mc -> {
			final EquipeTreinador eq = mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
			for (int i = 0; i < eq.equipe().size(); i++)
				if (eq.equipe().get(i).especie().equals("cinerim")) {
					((br.galetocraft.client.tela.TelaCaixa) mc.screen).pedir("frente", eq.equipe().get(i).id(), null);
					break;
				}
		});
		contexto.waitTicks(10);
		contexto.setScreen(() -> null);
	}

	private static List<java.util.UUID> ids(net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext servidor, boolean plantel) {
		return servidor.computeOnServer(s -> {
			final EquipeTreinador eq = EquipeTreinador.de(s.getPlayerList().getPlayers().get(0));
			return (plantel ? eq.reservas() : eq.equipe()).stream().map(EquipeTreinador.Guardado::id).toList();
		});
	}

	private static String resumoBando(net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext servidor) {
		return servidor.computeOnServer(s -> {
			final EquipeTreinador eq = EquipeTreinador.de(s.getPlayerList().getPlayers().get(0));
			final StringBuilder sb = new StringBuilder("[");
			eq.equipe().forEach(g -> sb.append(g.especie()).append(' '));
			sb.append("| plantel ");
			eq.reservas().forEach(g -> sb.append(g.especie()).append(' '));
			return sb.append(']').toString();
		});
	}

	private void treinoMestre(ClientGameTestContext contexto, net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext servidor) {
		contexto.waitTicks(10);
		servidor.runCommand("tp @p 0 -60 -4 0 10");
		contexto.waitTicks(5);
		servidor.runCommand("execute as @p at @p run galetos mestre braseiro");
		contexto.waitTicks(20);
		contexto.takeScreenshot("mestre_0_no_mundo");
		// chega perto (o alcance para interagir é de 3 blocos) e clica com o botão direito no Mestre
		servidor.runCommand("tp @p 0 -60 0 0 10");
		contexto.waitTicks(10);
		contexto.getInput().pressMouse(1);
		contexto.waitTicks(15);
		final boolean abriu = contexto.computeOnClient(mc -> mc.screen instanceof br.galetocraft.client.tela.TelaMestre);
		conferir(abriu, "mestre: o clique abre a conversa");
		if (!abriu)
			return;
		contexto.takeScreenshot("mestre_1_conversa");
		final String golpe = contexto.computeOnClient(mc -> {
			final EquipeTreinador eq = mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
			return ((br.galetocraft.client.tela.TelaMestre) mc.screen).primeiroGolpe(eq.equipe().get(0).id());
		});
		conferir(golpe != null, "mestre: há um golpe para treinar: " + golpe);
		if (golpe == null)
			return;
		contexto.runOnClient(mc -> {
			final EquipeTreinador eq = mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
			((br.galetocraft.client.tela.TelaMestre) mc.screen).treinar(eq.equipe().get(0).id(), golpe);
		});
		contexto.waitTicks(25);
		if (tela(contexto) == null) {
			throw new AssertionError("mestre: a Rinha de treino NÃO abriu");
		}
		contexto.runOnClient(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
		esperarVez(contexto);
		// opção "Rinha acelerada": ligada na segunda rodada, para comparar o tempo das mensagens
		contexto.runOnClient(mc -> ((TelaRinha) mc.screen).acelerarSempre(false));
		contexto.takeScreenshot("mestre_2_treino");
		for (int turno = 1; turno <= 60; turno++) {
			esperarVez(contexto);
			if (tela(contexto) == null)
				break;
			final boolean aguaEmCampo = turno == 2; // Água contra o Fogo do Mestre: ele deve trocar pelo coringa
			contexto.runOnClient(mc -> {
				final TelaRinha tr = (TelaRinha) mc.screen;
				final JsonObject e = tr.estado();
				if (aguaEmCampo) {
					tr.enviar("troca", 1);
					return;
				}
				if (e.get("trocaObrigatoria").getAsBoolean()) {
					final JsonArray eq = e.getAsJsonArray("equipe");
					for (int i = 0; i < eq.size(); i++)
						if (eq.get(i).getAsJsonObject().get("hp").getAsInt() > 0 && !eq.get(i).getAsJsonObject().get("ativo").getAsBoolean()) {
							tr.enviar("troca", i);
							return;
						}
				}
				// golpe mais forte que pode usar
				final JsonArray gs = e.getAsJsonArray("golpes");
				int melhor = 0, poder = -1;
				for (int i = 0; i < gs.size(); i++) {
					final JsonObject g = gs.get(i).getAsJsonObject();
					if (g.get("pode").getAsBoolean() && g.get("poder").getAsInt() > poder) {
						poder = g.get("poder").getAsInt();
						melhor = i;
					}
				}
				tr.enviar("golpe", melhor);
			});
			contexto.waitTicks(30);
			final int ticks = 30 + esperarVez(contexto);
			final TelaRinha depois = tela(contexto);
			if (depois != null) {
				log("mestre turno " + turno + " (" + ticks + " ticks" + (turno > 1 ? ", acelerada" : "") + "): " + depois.estado().getAsJsonArray("log"));
				if (turno == 1)
					contexto.runOnClient(mc -> ((TelaRinha) mc.screen).acelerarSempre(true));
				if (turno <= 4)
					contexto.takeScreenshot("mestre_3_turno" + turno);
				// a demonstração já valeu: enfraquece o Mestre para conferir a vitória e o aprendizado
				if (turno > 4 && depois.estado().has("treino") && depois.estado().getAsJsonObject("treino").get("demonstrado").getAsBoolean())
					servidor.runOnServer(s -> {
						// e não perde por azar: o último de pé volta ao Vigor inteiro
						br.galetocraft.rinha.AcessoRinha.socorrerUltimo(s.getPlayerList().getPlayers().get(0));
						br.galetocraft.rinha.GerenciadorRinhas.testeEnfraquecerAdversario(s.getPlayerList().getPlayers().get(0));
					});
			}
		}
		contexto.waitTicks(20);
		contexto.takeScreenshot("mestre_4_fim");
		log("têmpera do bando: " + servidor.computeOnServer(s -> EquipeTreinador.de(s.getPlayerList().getPlayers().get(0)).equipe().stream()
				.map(g -> g.especie() + " " + java.util.Arrays.stream(br.galetocraft.dados.Atributo.values())
						.map(a -> a.sigla + " " + g.individuo().tempera(a)).toList()).toList()));
		conferir(tela(contexto) == null, "mestre: o treino acaba");
		conferirIgual(List.of(golpe), servidor.computeOnServer(s -> EquipeTreinador.de(s.getPlayerList().getPlayers().get(0))
				.equipe().get(0).individuo().golpesDeMestre()), "mestre: o aprendiz sabe o golpe");
	}

	private static TelaRinha tela(ClientGameTestContext c) {
		return c.computeOnClient(mc -> mc.screen instanceof TelaRinha t ? t : null);
	}

	/** Espera a linha do tempo da Rinha terminar (ou a tela fechar). */
	private static int esperarVez(ClientGameTestContext c) {
		for (int i = 0; i < 400; i++) {
			final Boolean pronto = c.computeOnClient(mc -> !(mc.screen instanceof TelaRinha t) || !t.aguardando());
			if (pronto)
				return i;
			c.waitTick();
		}
		return 400;
	}

	/** Botão direito com a Pena no galeto do mato que está na frente. A sorte é do teste; o resto, do jogo. */
	private static void usarPena(ClientGameTestContext contexto, net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext servidor, String foto) {
		servidor.runOnServer(s -> CapturaPena.sorteDoTeste = chance -> true);
		nivelDoSelvagem(servidor, 5);
		contexto.getInput().pressKey(o -> o.keyUse);
		contexto.waitTicks(16);
		contexto.takeScreenshot(foto);
		contexto.waitTicks(40);
		servidor.runOnServer(s -> CapturaPena.sorteDoTeste = null);
	}

	/** Os galetos do mato por perto ficam deste nível. */
	private static void nivelDoSelvagem(net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext servidor, int nivel) {
		servidor.runOnServer(s -> {
			final ServerPlayer p = s.getPlayerList().getPlayers().get(0);
			p.level().getEntitiesOfClass(GaloEntity.class, p.getBoundingBox().inflate(20), GaloEntity::selvagem)
					.forEach(g -> g.definirIndividuo(br.galetocraft.galo.Individuo.novo(g.dadosEspecie(), p.getRandom(), nivel)));
		});
	}

	/** Uma Rinha no mundo de teste: o galeto selvagem aparece na frente do jogador (só no teste). Para capturar, a Pena pega na terceira. */
	private void rinha(ClientGameTestContext contexto, net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext servidor,
			String especie, boolean capturar, String rotulo) {
		contexto.waitTicks(20);
		servidor.runCommand("tp @p 0 -60 -4 0 10");
		servidor.runCommand("summon galetocraft:" + especie + " 0 -60 4 {Rotation:[180f,0f],NoAI:1b}");
		contexto.waitTicks(20);
		final int antes = servidor.computeOnServer(s -> EquipeTreinador.de(s.getPlayerList().getPlayers().get(0)).total());
		if (capturar) {
			nivelDoSelvagem(servidor, 3);
			final int[] usos = { 0 };
			servidor.runOnServer(s -> CapturaPena.sorteDoTeste = chance -> ++usos[0] == br.galetocraft.captura.ContaDaPena.TENTATIVAS);
		}
		contexto.getInput().pressKey(br.galetocraft.client.GaletocraftClient.TECLA_LANCAR);
		contexto.waitTicks(25);
		if (tela(contexto) == null) {
			throw new AssertionError(rotulo + ": a tela da Rinha NÃO abriu");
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

		for (int turno = 1; turno <= 80; turno++) {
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
			if (turno == 1 && !capturar) {
				// ritmo do golpe (estudo 3): rajada de prints a cada 4 ticks mostra preparação, bote, impacto e a barra
				for (int k = 0; k < 16; k++) {
					contexto.waitTicks(4);
					contexto.takeScreenshot(String.format(java.util.Locale.ROOT, "%s_7_ritmo_%02d_t%03d", rotulo, k, 4 * (k + 1)));
				}
			} else {
				contexto.waitTicks(30);
				if (turno == 1)
					contexto.takeScreenshot(rotulo + "_7_turno1_em_andamento");
			}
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
		conferir(tela(contexto) == null, rotulo + ": a Rinha acaba");
		if (capturar) {
			servidor.runOnServer(s -> CapturaPena.sorteDoTeste = null);
			conferirIgual(antes + 1, servidor.computeOnServer(s -> EquipeTreinador.de(s.getPlayerList().getPlayers().get(0)).total()), rotulo + ": capturado na última das três");
		}
		contexto.takeScreenshot(rotulo + "_9_fim");
	}
}
