package br.galetocraft.teste;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Golpe;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galo.Individuo;
import br.galetocraft.registro.ModEntidades;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;

/**
 * GALETO_VIDA=mundo: os 24 soltos com inteligência ligada (passeio, sono, voo, dor, desmaio e encontros raros).
 * GALETO_VIDA=rinha: uma Rinha para cada espécie com animação própria, usando os golpes que a tocam, e as telas do bando.
 */
public class VidaTesteCliente implements FabricClientGameTest {
	/** O que devia ter acontecido e não aconteceu: qualquer uma derruba o teste no fim. */
	private static final List<String> FALHAS = new ArrayList<>();

	private static void log(String s) {
		System.out.println("[VIDA] " + s);
	}

	private static void falhou(String s) {
		log("ERRO " + s);
		FALHAS.add(s);
	}

	@Override
	public void runTest(ClientGameTestContext contexto) {
		final String modo = System.getenv("GALETO_VIDA");
		if (modo == null)
			return;
		TesteLeve.preparar(contexto, 854, 480);
		try (TestSingleplayerContext mundo = contexto.worldBuilder().create()) {
			TesteLeve.esperarMundo(contexto, mundo);
			final TestServerContext servidor = mundo.getServer();
			servidor.runCommand("gamerule spawn_mobs false");
			servidor.runCommand("gamerule advance_time false");
			servidor.runCommand("time set noon");
			servidor.runCommand("weather clear");
			contexto.waitTicks(20);
			if (modo.startsWith("rinha"))
				rinhas(contexto, servidor, modo);
			else
				mundo(contexto, servidor);
		}
		log(FALHAS.isEmpty() ? "tudo certo" : FALHAS.size() + " erros");
		if (!FALHAS.isEmpty())
			throw new AssertionError(String.join("\n", FALHAS));
	}

	// ------------------------------------------------------------------ vida no mundo

	private static List<GaloEntity> galos(net.minecraft.server.MinecraftServer s) {
		final List<GaloEntity> l = new ArrayList<>();
		s.overworld().getAllEntities().forEach(e -> {
			if (e instanceof GaloEntity g)
				l.add(g);
		});
		return l;
	}

	private void mundo(ClientGameTestContext contexto, TestServerContext servidor) {
		contexto.runOnClient(mc -> {
			mc.options.hideGui = true;
			mc.setScreen(null);
		});
		int i = 0;
		for (var tipo : ModEntidades.GALOS) {
			servidor.runCommand(String.format(Locale.ROOT, "summon galetocraft:%s %d -60 %d", ModEntidades.id(tipo), -14 + (i % 6) * 6, 4 + (i / 6) * 6));
			i++;
		}
		servidor.runCommand("tp @p 0 -56 -8 0 20");
		contexto.waitTicks(60);
		contexto.takeScreenshot("vida_1_passeio");
		// passeio de dia: quanto cada um anda (blocos por segundo enquanto se move)
		final Map<String, double[]> andou = new TreeMap<>();
		final Map<UUID, net.minecraft.world.phys.Vec3> antes = new java.util.HashMap<>();
		final Map<String, String> dormiuDeDia = new TreeMap<>(), voou = new TreeMap<>();
		for (int t = 0; t < 300; t++) {
			servidor.runOnServer(s -> galos(s).forEach(g -> {
				final var p = antes.put(g.getUUID(), g.position());
				if (p != null && g.getDeltaMovement().horizontalDistance() > 0.01) {
					final double[] d = andou.computeIfAbsent(g.especie(), k -> new double[2]);
					d[0] += p.subtract(g.position()).horizontalDistance();
					d[1]++;
				}
				if (g.isDormindo())
					dormiuDeDia.put(g.especie(), "sim");
				if (g.isVoando())
					voou.put(g.especie(), "sim");
			}));
			contexto.waitTick();
		}
		final StringBuilder sb = new StringBuilder();
		andou.forEach((k, d) -> sb.append(String.format(Locale.ROOT, "%s %.2f b/s (%.0f ticks) · ", k, d[0] / d[1] * 20, d[1])));
		log("passeio: " + sb);
		log("dormindo ao meio-dia (os da noite): " + dormiuDeDia.keySet());
		contexto.takeScreenshot("vida_2_dia");
		// voo: vários dos que voam, até um levantar
		for (String id : List.of("sirenoco", "quetzalcoco", "wukoco"))
			for (int k = 0; k < 8; k++)
				servidor.runCommand("summon galetocraft:" + id + " " + (-10 + 3 * k) + " -60 14");
		for (int t = 0; t < 40; t++) {
			final int n = servidor.computeOnServer(s -> {
				int v = 0;
				for (GaloEntity g : galos(s))
					if (g.isVoando()) {
						voou.put(g.especie(), "sim");
						v++;
					}
				return v;
			});
			if (n > 0 && t % 4 == 0)
				contexto.takeScreenshot("vida_3_voo_" + t);
			contexto.waitTicks(10);
		}
		log("voaram: " + voou.keySet());
		log("altura máxima agora: " + servidor.computeOnServer(s -> galos(s).stream().mapToDouble(GaloEntity::getY).max().orElse(0)));
		// noite: quem dorme
		servidor.runCommand("time set midnight");
		contexto.waitTicks(400);
		log("dormindo à noite: " + servidor.computeOnServer(s -> {
			final Map<String, Integer> m = new TreeMap<>();
			galos(s).forEach(g -> m.merge(g.especie(), g.isDormindo() ? 1 : 0, Integer::sum));
			return m.toString();
		}));
		contexto.takeScreenshot("vida_4_noite");
		servidor.runCommand("time set noon");
		contexto.waitTicks(40);
		// dor e desmaio
		servidor.runCommand("execute as @e[type=!player] run damage @s 2 minecraft:generic");
		contexto.waitTicks(8);
		contexto.takeScreenshot("vida_5_dor");
		servidor.runCommand("execute as @e[type=!player] run damage @s 1000 minecraft:generic");
		contexto.waitTicks(30);
		contexto.takeScreenshot("vida_6_desmaio");
		contexto.waitTicks(20);
		log("galetos depois do desmaio (esperado 0): " + servidor.computeOnServer(s -> galos(s).size()));
		// encontros raros pelo comando; o Quetzalcocó vai embora quando a tempestade passa
		servidor.runCommand("weather thunder");
		contexto.waitTicks(20);
		for (String id : List.of("renacoco", "frankoco", "quetzalcoco", "wukoco"))
			servidor.runCommand("execute as @p at @s run galetos encontro " + id);
		contexto.waitTicks(40);
		log("encontros: " + servidor.computeOnServer(s -> galos(s).stream().map(g -> g.especie() + " Nv" + g.individuo().nivel()).toList().toString()));
		contexto.takeScreenshot("vida_7_encontros");
		servidor.runCommand("weather clear");
		contexto.waitTicks(320);
		log("depois da tempestade: " + servidor.computeOnServer(s -> galos(s).stream().map(GaloEntity::especie).toList().toString()));
	}

	// ------------------------------------------------------------------ Rinhas com animação própria

	/** Espécie → golpes a usar (nome) e o tick da foto depois do envio (o anúncio e o impacto). */
	private static final Map<String, List<String>> GOLPES = new java.util.LinkedHashMap<>();
	static {
		GOLPES.put("renacoco", List.of("Ninho das Cinzas", "Investida das Três Caudas", "Ninho de Passagem", "Alvorada Purificadora"));
		GOLPES.put("frankoco", List.of("Ímã de Retenção", "Costura Tectônica", "Bobina de Reserva", "Coração da Última Tempestade"));
		GOLPES.put("cabacoco", List.of("Sussurro do Assoalho", "Pátio Sem Saída", "Veredito da Porta Fechada"));
		GOLPES.put("sirenoco", List.of("Arpejo da Ressaca", "Contraponto dos Ventos", "Ária da Maré Eterna", "Arpejo da Ressaca"));
		GOLPES.put("quetzalcoco", List.of("Cataclismo Celeste", "Eclosão das Mil Coroas", "Concentração", "Ascensão do Nexo"));
		GOLPES.put("wukoco", List.of("Salto da Nuvem Dourada", "Giro do Bastão Dourado", "Queda da Montanha"));
		GOLPES.put("esporoco", List.of("Névoa Protetora"));
	}

	/**
	 * rinha:passivas=id1,id2 → três rodadas com cada um (as passivas de #006 a #018), sem as fotos de cada passo; o
	 * terceiro turno é a troca, para ver o que passa para quem entra.
	 * GALETO_RIVAL=id troca o galeto indomado (padrão: cocorrego).
	 */
	private void rinhas(ClientGameTestContext contexto, TestServerContext servidor, String modo) {
		String filtro = modo.contains(":") ? modo.substring(modo.indexOf(':') + 1) : "";
		final boolean passivas = filtro.startsWith("passivas=");
		if (passivas) {
			filtro = filtro.substring(filtro.indexOf('=') + 1);
			GOLPES.clear();
			for (String id : filtro.split(","))
				GOLPES.put(id, List.of());
		}
		for (Map.Entry<String, List<String>> e : GOLPES.entrySet()) {
			final String id = e.getKey();
			if (!filtro.isEmpty() && !List.of(filtro.split(",")).contains(id))
				continue;
			servidor.runCommand("kill @e[type=!player]");
			servidor.runOnServer(s -> {
				final ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				// quem tem grade leva os golpes pedidos; os outros, os 5 originais
				EquipeTreinador.gravar(p, new EquipeTreinador(List.of(galeto(id, e.getValue(), 70), galeto("wukoco", List.of(), 60),
						galeto("sirenoco", List.of(), 60)), List.of(), true, true));
			});
			servidor.runCommand("tp @p 0 -60 -4 0 10");
			servidor.runCommand("summon galetocraft:" + System.getenv().getOrDefault("GALETO_RIVAL", "cocorrego") + " 0 -60 4 {Rotation:[180f,0f],NoAI:1b}");
			contexto.setScreen(() -> null);
			contexto.waitTicks(10);
			if (id.equals("renacoco")) {   // telas do bando com os novos
				contexto.getInput().pressKey(br.galetocraft.client.GaletocraftClient.TECLA_EQUIPE);
				contexto.waitTicks(10);
				contexto.takeScreenshot("telas_bando");
				for (int aba = 0; aba < 2; aba++) {
					final int a = aba;
					contexto.setScreen(() -> new br.galetocraft.client.tela.TelaGaletario(a));
					contexto.waitTicks(5);
					contexto.takeScreenshot("telas_galetario_" + a);
				}
				for (String esp : List.of("quetzalcoco", "wukoco")) {
					servidor.runOnServer(s -> br.galetocraft.captura.Descobertas.capturar(s.getPlayerList().getPlayers().get(0),
							DadosGaletocraft.get().especie(esp), Individuo.novo(DadosGaletocraft.get().especie(esp), s.overworld().getRandom(), 70)));
					contexto.waitTicks(3);
					contexto.setScreen(() -> new br.galetocraft.client.tela.TelaEspecie(new br.galetocraft.client.tela.TelaGaletario(1),
							DadosGaletocraft.get().especie(esp)));
					contexto.waitTicks(5);
					contexto.takeScreenshot("telas_especie_" + esp);
				}
				contexto.setScreen(() -> null);
				contexto.waitTicks(5);
			}
			contexto.waitTicks(10);
			contexto.getInput().pressKey(br.galetocraft.client.GaletocraftClient.TECLA_LANCAR);
			contexto.waitTicks(40);
			if (tela(contexto) == null) {
				falhou(id + ": a tela da Rinha NÃO abriu");
				continue;
			}
			contexto.runOnClient(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
			contexto.waitTicks(4);
			contexto.takeScreenshot("rinha_" + id + "_0_entrada");
			if (passivas) {
				usar(contexto, null, "rinha_" + id + "_1", id);
				usar(contexto, null, "rinha_" + id + "_2", id);
				if (tela(contexto) != null && contexto.computeOnClient(mc -> !((TelaRinha) mc.screen).estado().get("trocaObrigatoria").getAsBoolean())) {
					contexto.runOnClient(mc -> ((TelaRinha) mc.screen).enviar("troca", 1));
					contexto.waitTicks(20);
					esperarVez(contexto);
					log("rinha_" + id + "_3 troca: " + FALAS);
					FALAS.clear();
					contexto.takeScreenshot("rinha_" + id + "_3_troca");
				}
				usar(contexto, null, "rinha_" + id + "_4", id);
				if (tela(contexto) != null) {
					contexto.runOnClient(mc -> ((TelaRinha) mc.screen).enviar("fugir", 0));
					contexto.waitTicks(40);
				}
				continue;
			}
			int k = 1;
			for (String golpe : e.getValue()) {
				// sem Fôlego para ele, a rodada é da Concentração; aí tenta de novo
				for (int vez = 0; vez < 3 && !usar(contexto, golpe, "rinha_" + id + "_" + k, id); vez++) {}
				k++;
			}
			// termina a Rinha com o que der, para ver o desmaio e a vitória
			for (int t = 0; t < 8 && tela(contexto) != null; t++)
				usar(contexto, null, "rinha_" + id + "_fim_" + t, id);
			contexto.waitTicks(20);
			log(id + ": Rinha " + (tela(contexto) == null ? "terminou" : "ainda aberta"));
			if (tela(contexto) != null) {
				contexto.runOnClient(mc -> ((TelaRinha) mc.screen).enviar("fugir", 0));
				contexto.waitTicks(40);
			}
		}
	}

	private static EquipeTreinador.Guardado galeto(String especie, List<String> nomes, int nivel) {
		final var esp = DadosGaletocraft.get().especie(especie);
		final Individuo ind = Individuo.novo(esp, net.minecraft.util.RandomSource.create(3), nivel);
		final List<String> ids = new ArrayList<>();
		for (Golpe g : DadosGaletocraft.get().golpes(esp.numero()))
			if (nomes.contains(g.nome())) {
				ids.add(g.id());
				ind.aprenderComMestre(g.id());
			}
		ind.escolherGolpes(ids);
		return new EquipeTreinador.Guardado(UUID.randomUUID(), especie, ind);
	}

	private static TelaRinha tela(ClientGameTestContext c) {
		return c.computeOnClient(mc -> mc.screen instanceof TelaRinha t ? t : null);
	}

	/** Tudo o que a Rinha narrou no turno (a tela só guarda as últimas linhas). */
	private static final java.util.Set<String> FALAS = new java.util.LinkedHashSet<>();

	private static void esperarVez(ClientGameTestContext c) {
		for (int i = 0; i < 700; i++) {
			final boolean pronto = c.computeOnClient(mc -> {
				if (!(mc.screen instanceof TelaRinha t))
					return true;
				t.estado().getAsJsonArray("log").forEach(l -> FALAS.add(l.getAsString()));
				return !t.aguardando();
			});
			if (pronto)
				return;
			c.waitTick();
		}
	}


	/**
	 * Usa o golpe pelo nome em português (null = o de dano mais forte que puder), com uma foto a cada 12 ticks do turno.
	 *
	 * @return false se ainda não deu para usar o golpe pedido e vale tentar de novo na próxima rodada
	 */
	private static boolean usar(ClientGameTestContext c, String nome, String print, String especie) {
		esperarVez(c);
		if (tela(c) == null)
			return true;
		final String escolha = c.computeOnClient(mc -> {
			final TelaRinha tr = (TelaRinha) mc.screen;
			final JsonObject e = tr.estado();
			if (e.get("trocaObrigatoria").getAsBoolean()) {
				final JsonArray eq = e.getAsJsonArray("equipe");
				for (int k = 0; k < eq.size(); k++)
					if (eq.get(k).getAsJsonObject().get("hp").getAsInt() > 0 && !eq.get(k).getAsJsonObject().get("ativo").getAsBoolean()) {
						tr.enviar("troca", k);
						return "troca para " + eq.get(k).getAsJsonObject().get("nome").getAsString();
					}
			}
			final JsonArray gs = e.getAsJsonArray("golpes");
			int melhor = -1, conc = 0;
			boolean levou = false;
			for (int i = 0; i < gs.size(); i++) {
				final JsonObject g = gs.get(i).getAsJsonObject();
				final boolean pedido = nome != null && TesteLeve.ehGolpe(g, nome);
				levou |= pedido;
				if (TesteLeve.ehGolpe(g, "Concentração"))
					conc = i;
				if (!g.get("pode").getAsBoolean())
					continue;
				if (pedido) {
					melhor = i;
					break;
				}
				if (nome == null && (melhor < 0 || g.get("poder").getAsInt() > gs.get(melhor).getAsJsonObject().get("poder").getAsInt()))
					melhor = i;
			}
			boolean emCampo = false;
			for (var x : e.getAsJsonArray("equipe"))
				emCampo |= x.getAsJsonObject().get("ativo").getAsBoolean() && x.getAsJsonObject().get("especie").getAsString().equals(especie);
			if (nome != null && emCampo && !levou)
				falhou(print + ": golpe não equipado: " + nome);
			final int i = melhor < 0 ? conc : melhor;
			tr.enviar("golpe", i);
			return gs.get(i).getAsJsonObject().get("nome").getAsString() + (nome != null && melhor < 0 ? emCampo && levou ? NO_LUGAR + nome + ")" : " (" + especie + " já saiu)" : "");
		});
		for (int f = 0; f < (nome == null ? 0 : 5); f++) {
			c.waitTicks(12);
			c.takeScreenshot(print + "_t" + (f + 1) * 12);
		}
		c.waitTicks(20);
		esperarVez(c);
		if (tela(c) == null) {
			log(print + " " + escolha + ": a Rinha acabou");
			return true;
		}
		final JsonObject e = c.computeOnClient(mc -> ((TelaRinha) mc.screen).estado().deepCopy());
		log(print + " " + escolha + ": " + FALAS + " | campo " + e.get("campo").getAsJsonArray().asList().stream()
				.map(x -> x.getAsJsonObject().get("nome").getAsString()).toList() + " | meus " + e.getAsJsonObject("meu").get("efeitos") + " EN "
				+ e.getAsJsonObject("meu").get("energia") + " Vigor " + e.getAsJsonObject("meu").get("hp") + "/" + e.getAsJsonObject("meu").get("hpMax")
				+ " | adv " + e.getAsJsonObject("adv").get("efeitos") + " EN " + e.getAsJsonObject("adv").get("energia") + " Vigor "
				+ e.getAsJsonObject("adv").get("hp"));
		FALAS.clear();
		c.takeScreenshot(print);
		return !escolha.contains(NO_LUGAR);
	}

	private static final String NO_LUGAR = " (no lugar de ";
}
