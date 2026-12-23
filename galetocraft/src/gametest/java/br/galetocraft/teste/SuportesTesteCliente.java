package br.galetocraft.teste;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.galo.Individuo;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;

/**
 * Golpes de suporte, climas e santuários numa Rinha de verdade (só roda com GALETO_SUPORTES=1). Bando no nível 50:
 * Cocórrego (Véu de Maré, Revide das Marés, Maré de Retirada), Pirococó (Chamado do Meio-Dia, Coração de Duas Chamas)
 * e Esporocó, contra um Cocórak indomado. Relatório no log ("[SUPORTES]") e prints.
 */
@SuppressWarnings("UnstableApiUsage")
public class SuportesTesteCliente implements FabricClientGameTest {
	/** O que devia ter acontecido e não aconteceu: qualquer uma derruba o teste no fim. */
	private static final List<String> FALHAS = new ArrayList<>();
	/** Golpe pedido → a espécie que o leva nesta Rinha, e os que chegaram a ser usados. */
	private static final Map<String, String> DE_QUEM = new HashMap<>();
	private static final Set<String> USADOS = new LinkedHashSet<>();

	private static void log(String s) {
		System.out.println("[SUPORTES] " + s);
	}

	private static void falhou(String s) {
		log("ERRO " + s);
		FALHAS.add(s);
	}

	@Override
	public void runTest(ClientGameTestContext contexto) {
		if (System.getenv("GALETO_SUPORTES") == null)
			return;
		TesteLeve.preparar(contexto, 854, 480);
		rodar(contexto);
		log("golpes usados: " + USADOS);
		log(FALHAS.isEmpty() ? "tudo certo" : FALHAS.size() + " erros");
		if (!FALHAS.isEmpty())
			throw new AssertionError(String.join("\n", FALHAS));
	}

	private void rodar(ClientGameTestContext contexto) {
		try (TestSingleplayerContext mundo = contexto.worldBuilder().create()) {
			TesteLeve.esperarMundo(contexto, mundo);
			final TestServerContext servidor = mundo.getServer();
			servidor.runCommand("time set noon");
			servidor.runCommand("weather clear");
			servidor.runCommand("gamerule spawn_mobs false");
			contexto.waitTicks(20);
			servidor.runOnServer(s -> {
				final ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				EquipeTreinador.gravar(p, new EquipeTreinador(List.of(
						galeto(p, "cocorrego", List.of("G104", "revide_das_mares", "G027", "prisao_abissal"), List.of("G027")),
						galeto(p, "pirococo", List.of("G011", "G119", "penas_de_brasa", "G014"), List.of("G119")),
						galeto(p, "esporoco", List.of("G039", "G109", "G041", "jardim_da_discordia"), List.of())),
						List.of(), true, true));
			});
			contexto.setScreen(() -> null);
			contexto.waitTicks(10);

			// só a Torcida do Terreiro (GALETO_TORCIDA=1)
			if (System.getenv("GALETO_TORCIDA") != null) {
				torcida(contexto, servidor);
				return;
			}

			servidor.runCommand("tp @p 0 -60 -4 0 10");
			servidor.runCommand("summon galetocraft:cocorak 0 -60 4 {Rotation:[180f,0f],NoAI:1b}");
			contexto.waitTicks(20);
			contexto.getInput().pressKey(br.galetocraft.client.GaletocraftClient.TECLA_LANCAR);
			contexto.waitTicks(25);
			if (tela(contexto) == null) {
				falhou("a tela da Rinha NÃO abriu");
				return;
			}
			contexto.runOnClient(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
			esperarVez(contexto);
			contexto.takeScreenshot("suportes_0_inicio");

			// 1) Véu de Maré: bônus de DfM (efeitos ativos na janela Detalhes)
			usar(contexto, "Véu de Maré", "suportes_1_veu");
			contexto.runOnClient(mc -> ((TelaRinha) mc.screen).abrirDetalhes("meu"));
			contexto.waitTicks(3);
			contexto.takeScreenshot("suportes_1b_detalhes_efeitos");
			contexto.runOnClient(mc -> ((TelaRinha) mc.screen).abrirDetalhes(null));

			// a página "Como jogar" (regras e números da revisão de 22/12)
			contexto.runOnClient(mc -> ((TelaRinha) mc.screen).abrirDetalhes("ajuda"));
			contexto.waitTicks(3);
			contexto.takeScreenshot("suportes_1c_como_jogar");
			contexto.runOnClient(mc -> ((TelaRinha) mc.screen).abrirDetalhes(null));

			// 2) Revide das Marés: o Cocórak indomado bate e leva o dano de volta
			usar(contexto, "Revide das Marés", "suportes_2_revide");

			// 3) Maré de Retirada: escolher quem entra (Pirococó)
			final int mare = indice(contexto, "Maré de Retirada");
			contexto.runOnClient(mc -> ((TelaRinha) mc.screen).prepararGolpeTroca(mare));
			contexto.waitTicks(3);
			contexto.takeScreenshot("suportes_3a_escolher_quem_entra");
			contexto.runOnClient(mc -> ((TelaRinha) mc.screen).enviarGolpeTroca(mare, 1));
			if (mare >= 0)
				USADOS.add("Maré de Retirada");
			depoisDoTurno(contexto, "suportes_3b_mare_de_retirada");

			// 4) o cartão do Coração de Duas Chamas
			final int coracao = indice(contexto, "Coração de Duas Chamas");
			contexto.runOnClient(mc -> {
				((TelaRinha) mc.screen).abrirMenu("golpes");
				((TelaRinha) mc.screen).destacarGolpe(coracao);
			});
			contexto.waitTicks(3);
			contexto.takeScreenshot("suportes_4_cartao_coracao");
			log("Coração: " + golpe(contexto, "Coração de Duas Chamas"));
			contexto.runOnClient(mc -> {
				((TelaRinha) mc.screen).destacarGolpe(-1);
				((TelaRinha) mc.screen).abrirMenu("principal");
			});

			// 5) Chamado do Meio-Dia: Ensolarado com o ícone e as rodadas embaixo do selo
			usar(contexto, "Chamado do Meio-Dia", "suportes_5_ensolarado");
			log("campo: " + estado(contexto).get("campo"));

			// 6) Coração e depois Penas de Brasa com o sol (+25%) e o preço do Coração
			log("Coração com sol: " + golpe(contexto, "Coração de Duas Chamas"));
			usar(contexto, "Coração de Duas Chamas", "suportes_6_coracao");
			usar(contexto, "Penas de Brasa", "suportes_7_penas_com_sol");
			for (int t = 0; t < 6 && tela(contexto) != null; t++)
				usar(contexto, "Penas de Brasa", "suportes_8_fim_" + t);
			contexto.waitTicks(20);
			contexto.takeScreenshot("suportes_9_fim");

			// Rinha 2: ataques do Cocórak contra um Pirococó indomado; Rinha 3: Pirococó e Cocórrego contra um Cocórak
			if (System.getenv("GALETO_ATAQUES") != null) {
				ataques(contexto, servidor);
				ataquesClima(contexto, servidor);
			}
		}
	}

	private void ataques(ClientGameTestContext contexto, TestServerContext servidor) {
		contexto.waitTicks(40);
		servidor.runOnServer(s -> {
			final ServerPlayer p = s.getPlayerList().getPlayers().get(0);
			EquipeTreinador.gravar(p, new EquipeTreinador(List.of(
					galeto(p, "cocorak", List.of("prisao_das_areias", "sepultamento_do_deserto", "G045", "G044"), List.of()),
					galeto(p, "cocorion", List.of("julgamento_dos_ceus", "laminas_de_vento", "G061", "G057"), List.of())),
					List.of(), true, true));
		});
		servidor.runCommand("kill @e[type=!player]");
		servidor.runCommand("tp @p 0 -60 -4 0 10");
		servidor.runCommand("summon galetocraft:pirococo 0 -60 4 {Rotation:[180f,0f],NoAI:1b}");
		contexto.waitTicks(20);
		contexto.getInput().pressKey(br.galetocraft.client.GaletocraftClient.TECLA_LANCAR);
		contexto.waitTicks(25);
		if (tela(contexto) == null) {
			falhou("ataques: a tela da Rinha NÃO abriu");
			return;
		}
		contexto.runOnClient(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
		esperarVez(contexto);
		usar(contexto, "Prisão das Areias", "ataques_1_prisao");
		contexto.runOnClient(mc -> {
			if (mc.screen instanceof TelaRinha t)
				t.abrirDetalhes("adv");
		});
		contexto.waitTicks(3);
		contexto.takeScreenshot("ataques_1b_adversario_preso");
		contexto.runOnClient(mc -> {
			if (mc.screen instanceof TelaRinha t)
				t.abrirDetalhes(null);
		});
		usar(contexto, "Sepultamento do Deserto", "ataques_2_sepultamento");
		for (int t = 0; t < 6 && tela(contexto) != null; t++)
			usar(contexto, "Cabeçada de Basalto", "ataques_3_fim_" + t);
		contexto.waitTicks(20);
		contexto.takeScreenshot("ataques_9_fim");
	}

	/** Golpes que dependem do clima: sol no Estouro de Magma, Manto de Cinza Viva, Chuva na Cauda de Ressaca. */
	private void ataquesClima(ClientGameTestContext contexto, TestServerContext servidor) {
		contexto.waitTicks(40);
		servidor.runOnServer(s -> {
			final ServerPlayer p = s.getPlayerList().getPlayers().get(0);
			EquipeTreinador.gravar(p, new EquipeTreinador(List.of(
					galeto(p, "pirococo", List.of("G011", "G010", "gc015o004", "G007"), List.of("gc015o004")),
					galeto(p, "cocorrego", List.of("prisao_abissal", "G016", "G020", "G017"), List.of())),
					List.of(), true, true));
		});
		servidor.runCommand("kill @e[type=!player]");
		servidor.runCommand("tp @p 0 -60 -4 0 10");
		servidor.runCommand("summon galetocraft:cocorak 0 -60 4 {Rotation:[180f,0f],NoAI:1b}");
		contexto.waitTicks(20);
		contexto.getInput().pressKey(br.galetocraft.client.GaletocraftClient.TECLA_LANCAR);
		contexto.waitTicks(25);
		if (tela(contexto) == null) {
			falhou("clima: a tela da Rinha NÃO abriu");
			return;
		}
		contexto.runOnClient(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
		esperarVez(contexto);
		usar(contexto, "Chamado do Meio-Dia", "clima_1_sol");
		usar(contexto, "Estouro de Magma", "clima_2_estouro_com_sol");
		usar(contexto, "Manto de Cinza Viva", "clima_3_manto");
		// troca para o Cocórrego (GALETOS)
		esperarVez(contexto);
		if (tela(contexto) != null) {
			contexto.runOnClient(mc -> {
				final TelaRinha tr = (TelaRinha) mc.screen;
				final JsonArray eq = tr.estado().getAsJsonArray("equipe");
				for (int k = 0; k < eq.size(); k++)
					if (eq.get(k).getAsJsonObject().get("hp").getAsInt() > 0 && !eq.get(k).getAsJsonObject().get("ativo").getAsBoolean()) {
						tr.enviar("troca", k);
						return;
					}
			});
			depoisDoTurno(contexto, "clima_4_troca");
		}
		usar(contexto, "Prisão Abissal", "clima_5_chuva");
		usar(contexto, "Cauda de Ressaca", "clima_6_cauda_na_chuva");
		usar(contexto, "Gota Disparada", "clima_7_gota");
		contexto.waitTicks(20);
		contexto.takeScreenshot("clima_9_fim");
	}

	/**
	 * Torcida do Terreiro (03/12): o jogador entra com a torcida em 85; o 1º golpe inédito (+20) enche e acende o
	 * EMBALO; liga o botão e usa a Cabeçada de Basalto (embalada: +50%, age primeiro).
	 */
	private void torcida(ClientGameTestContext contexto, TestServerContext servidor) {
		servidor.runOnServer(s -> {
			final ServerPlayer p = s.getPlayerList().getPlayers().get(0);
			EquipeTreinador.gravar(p, new EquipeTreinador(List.of(
					galeto(p, "cocorak", List.of("G043", "G045", "punho_das_dunas", "G087"), List.of()),
					galeto(p, "cocorion", List.of("G059", "G057", "laminas_de_vento", "G058"), List.of())),
					List.of(), true, true));
			// GALETO_TORCIDA_INICIO: torcida de entrada (padrão 85, para o Embalo; 0 mostra as galinhas chegando)
			final String ini = System.getenv("GALETO_TORCIDA_INICIO");
			p.setAttached(br.galetocraft.rinha.Torcida.TIPO, ini == null ? 85 : Integer.parseInt(ini.trim()));
		});
		servidor.runCommand("tp @p 0 -60 -4 0 10");
		servidor.runCommand("summon galetocraft:pirococo 0 -60 4 {Rotation:[180f,0f],NoAI:1b}");
		contexto.waitTicks(20);
		contexto.getInput().pressKey(br.galetocraft.client.GaletocraftClient.TECLA_LANCAR);
		contexto.waitTicks(14);
		if (tela(contexto) == null) {
			falhou("torcida: a tela da Rinha NÃO abriu");
			return;
		}
		contexto.takeScreenshot("torcida_0a_vs");
		contexto.waitTicks(36);
		contexto.takeScreenshot("torcida_0_boas_vindas");
		contexto.runOnClient(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
		esperarVez(contexto);
		log("torcida no início: " + estado(contexto).get("torcida") + " | mira " + estado(contexto).get("mira"));
		contexto.takeScreenshot("torcida_1_inicio");
		// golpe inédito: +20, a torcida enche (prints no meio do turno: pontos subindo e a plateia comemorando)
		usarComFotos(contexto, "Chute de Cascalho", "torcida_2_chute", 20, 66, 78, 90, 104);
		depoisDoTurno(contexto, "torcida_2_cheia");
		log("torcida depois do inédito: " + estado(contexto).get("torcida"));
		// liga o EMBALO e usa a Cabeçada de Basalto
		esperarVez(contexto);
		if (tela(contexto) == null)
			return;
		contexto.runOnClient(mc -> ((TelaRinha) mc.screen).ligarEmbalo());
		contexto.waitTicks(3);
		contexto.takeScreenshot("torcida_3_embalo_ligado");
		usarComFotos(contexto, "Cabeçada de Basalto", "torcida_4_embalo", 12, 30, 48, 62);
		depoisDoTurno(contexto, "torcida_4_cabecada_embalada");
		log("torcida depois do Embalo: " + estado(contexto).get("torcida"));
		contexto.runOnClient(mc -> {
			if (mc.screen instanceof TelaRinha t)
				t.abrirDetalhes("meu");
		});
		contexto.waitTicks(3);
		contexto.takeScreenshot("torcida_5_detalhes");
		contexto.runOnClient(mc -> {
			if (mc.screen instanceof TelaRinha t)
				t.abrirDetalhes(null);
		});
		for (int t = 0; t < 5 && tela(contexto) != null; t++)
			usar(contexto, t % 2 == 0 ? "Punho das Dunas" : "Choque de Ombros", "torcida_6_fim_" + t);
		contexto.waitTicks(20);
		contexto.takeScreenshot("torcida_9_fim");
	}

	/** Manda o golpe e tira prints nestes ticks do turno (sem esperar o turno acabar). */
	private static void usarComFotos(ClientGameTestContext c, String nome, String prefixo, int... ticks) {
		esperarVez(c);
		final int i = indice(c, nome);
		if (i < 0 || tela(c) == null)
			return;
		c.runOnClient(mc -> ((TelaRinha) mc.screen).enviar("golpe", i));
		USADOS.add(nome);
		int feito = 0;
		for (int t : ticks) {
			c.waitTicks(t - feito);
			feito = t;
			c.takeScreenshot(prefixo + "_t" + t);
		}
	}

	private static EquipeTreinador.Guardado galeto(ServerPlayer p, String especie, List<String> golpes, List<String> mestre) {
		final Individuo ind = Individuo.novo(DadosGaletocraft.get().especie(especie), p.getRandom(), 50);
		mestre.forEach(ind::aprenderComMestre);
		ind.escolherGolpes(golpes);
		golpes.forEach(id -> DE_QUEM.put(TesteLeve.nomeDoGolpe(id), especie));
		return new EquipeTreinador.Guardado(UUID.randomUUID(), especie, ind);
	}

	private static TelaRinha tela(ClientGameTestContext c) {
		return c.computeOnClient(mc -> mc.screen instanceof TelaRinha t ? t : null);
	}

	private static JsonObject estado(ClientGameTestContext c) {
		return c.computeOnClient(mc -> mc.screen instanceof TelaRinha t ? t.estado().deepCopy() : new JsonObject());
	}

	private static int indice(ClientGameTestContext c, String nome) {
		final JsonArray gs = estado(c).getAsJsonArray("golpes");
		for (int i = 0; gs != null && i < gs.size(); i++)
			if (TesteLeve.ehGolpe(gs.get(i).getAsJsonObject(), nome))
				return i;
		// quem levava o golpe pode ter caído antes da vez dele; com ele em campo (ou sem dono nenhum), é erro
		if (ativo(c).equals(DE_QUEM.getOrDefault(nome, ativo(c))))
			falhou("golpe não equipado: " + nome);
		else
			log(nome + ": " + DE_QUEM.get(nome) + " já saiu");
		return -1;
	}

	/** A espécie do galeto do jogador que está em campo. */
	private static String ativo(ClientGameTestContext c) {
		final JsonArray eq = estado(c).getAsJsonArray("equipe");
		for (int i = 0; eq != null && i < eq.size(); i++)
			if (eq.get(i).getAsJsonObject().get("ativo").getAsBoolean())
				return eq.get(i).getAsJsonObject().get("especie").getAsString();
		return "";
	}

	/** O ataque mais forte que dá para usar agora; sem fôlego para nenhum, a Concentração. */
	private static int oQueDer(ClientGameTestContext c) {
		final JsonArray gs = estado(c).getAsJsonArray("golpes");
		int melhor = 0;
		for (int i = 0; i < gs.size(); i++) {
			final JsonObject g = gs.get(i).getAsJsonObject();
			if (g.get("pode").getAsBoolean() && g.get("poder").getAsInt() > gs.get(melhor).getAsJsonObject().get("poder").getAsInt())
				melhor = i;
		}
		return melhor;
	}

	private static String golpe(ClientGameTestContext c, String nome) {
		final int i = indice(c, nome);
		return i < 0 ? "-" : estado(c).getAsJsonArray("golpes").get(i).toString();
	}

	private static void esperarVez(ClientGameTestContext c) {
		for (int i = 0; i < 600; i++) {
			final Boolean pronto = c.computeOnClient(mc -> !(mc.screen instanceof TelaRinha t) || !t.aguardando());
			if (pronto)
				return;
			c.waitTick();
		}
	}

	/** Usa o golpe pelo nome (mirando o Tronco), espera o turno e tira print. */
	private static void usar(ClientGameTestContext c, String nome, String print) {
		esperarVez(c);
		if (tela(c) == null)
			return;
		int i = indice(c, nome);
		if (i < 0)
			i = oQueDer(c);
		// sem fôlego (ou sem a condição): usa a Concentração neste turno
		else if (!estado(c).getAsJsonArray("golpes").get(i).getAsJsonObject().get("pode").getAsBoolean()) {
			log(nome + " indisponível agora; usa Concentração");
			i = indice(c, "Concentração");
		} else
			USADOS.add(nome);
		final int escolhido = i;
		c.runOnClient(mc -> {
			final TelaRinha tr = (TelaRinha) mc.screen;
			final JsonObject e = tr.estado();
			if (e.get("trocaObrigatoria").getAsBoolean()) {
				final JsonArray eq = e.getAsJsonArray("equipe");
				for (int k = 0; k < eq.size(); k++)
					if (eq.get(k).getAsJsonObject().get("hp").getAsInt() > 0 && !eq.get(k).getAsJsonObject().get("ativo").getAsBoolean()) {
						tr.enviar("troca", k);
						return;
					}
			}
			tr.definirGuardaEMira(-1, br.galetocraft.rinha.Regiao.TRONCO.ordinal());
			tr.enviar("golpe", escolhido);
		});
		depoisDoTurno(c, print);
	}

	private static void depoisDoTurno(ClientGameTestContext c, String print) {
		c.waitTicks(30);
		esperarVez(c);
		if (tela(c) == null) {
			log(print + ": a Rinha acabou");
			return;
		}
		final JsonObject e = estado(c);
		log(print + ": " + e.getAsJsonArray("log") + " | campo " + e.get("campo") + " | meus efeitos "
				+ e.getAsJsonObject("meu").get("efeitos") + " | Vigor " + e.getAsJsonObject("meu").get("hp") + " x adv "
				+ e.getAsJsonObject("adv").get("hp"));
		c.takeScreenshot(print);
	}
}
