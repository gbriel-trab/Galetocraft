package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.galetocraft.client.tela.TelaGaletario;
import br.galetocraft.client.tela.TelaMestre;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.RedeRinha;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;

/** Nove plumas no estandarte (ideia 19): na arena, no Galetário e no aviso da primeira vitória. */
@SuppressWarnings("UnstableApiUsage")
public final class PlumasCena implements CenaNoJogo {
	/** O que o jogador leu no chat e em cima da barra desde a última vez que se limpou a lista. */
	static final List<String> LEU = new ArrayList<>();
	private static final List<String> VENCEU = new ArrayList<>();
	private static boolean ouvindo;

	static void ouvir() {
		LEU.clear();
		VENCEU.clear();
		if (ouvindo)
			return;
		ouvindo = true;
		ClientReceiveMessageEvents.GAME.register((m, porCima) -> LEU.add(m.getString()));
		EventosRinha.VENCEU_MESTRE.register((jogador, slug, primeira) -> VENCEU.add(slug + (primeira ? " primeira" : " de novo")));
	}

	/** Quantas vezes o jogador leu exatamente este texto desde a última limpeza. */
	static long leu(Palco palco, String chave, Object... args) {
		final String texto = palco.noCliente(mc -> Textos.s(chave, args));
		return LEU.stream().filter(texto::equals).count();
	}

	@Override
	public void rodar(Palco palco) {
		ouvir();
		galetario(palco);
		primeiraVez(palco);
		naArena(palco);
		terrenoTorto(palco);
		noTreino(palco);
		palco.fazerNoServidor(p -> p.removeAttached(Plumas.TIPO));
	}

	private static void pintadas(Palco palco, String... mestres) {
		palco.fazerNoServidor(p -> p.setAttached(Plumas.TIPO, List.of(mestres)));
		palco.esperar(3);
	}

	// ---------------------------------------------------------------- o livro

	private static void galetario(Palco palco) {
		palco.limpar();
		palco.bando("taturico:12");
		pintadas(palco);
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario(3)));
		palco.esperar(5);
		palco.conferirIgual(-1, TelaGaletario.testePlumaTocada(), "a página abre sem pluma escolhida");
		palco.foto("livro_0_de_9");
		for (int i = 0; i < Plumas.MESTRES.size(); i++) {
			tocar(palco, i);
			palco.conferirIgual(i, TelaGaletario.testePlumaTocada(), "o clique acerta a pluma " + Plumas.MESTRES.get(i));
			palco.foto("livro_falta_" + Plumas.MESTRES.get(i));
		}
		tocar(palco, 8);
		palco.conferirIgual(-1, TelaGaletario.testePlumaTocada(), "tocar de novo fecha a página do lugar");
		palco.conferir(palco.noCliente(mc -> Plumas.MESTRES.stream().noneMatch(m -> {
			final String nome = br.galetocraft.dados.Aprendizado.get().mestre(m).curto(Textos.Lingua.daTela());
			return TelaGaletario.testeDizeresDaPluma(m, false).contains(nome) || !TelaGaletario.testeDizeresDaPluma(m, true).contains(nome);
		})), "pluma sem cor não diz de quem é; a pintada diz");
		pintadas(palco, "ventania", "braseiro", "cascalho", "terreiro");
		tocar(palco, 0);
		mouse(palco, 320, 130);
		palco.foto("livro_4_de_9_braseiro");
		tocar(palco, 8);
		palco.foto("livro_4_de_9_terreiro");
		tocar(palco, 8);
		pintadas(palco, Plumas.MESTRES.toArray(String[]::new));
		palco.foto("livro_9_de_9");
		palco.contexto.getInput().resizeWindow(1920, 1080);
		palco.esperar(5);
		tocar(palco, 2);
		palco.foto("livro_1080");
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.esperar(5);
		tocar(palco, 2);
		// a fita leva à página: o clique passa pelas outras abas e volta
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario(0)));
		palco.esperar(3);
		palco.foto("livro_comeco");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private static void mouse(Palco palco, double x, double y) {
		final double e = palco.noCliente(mc -> (double) mc.getWindow().getGuiScale());
		palco.contexto.getInput().setCursorPos(x * e, y * e);
		palco.esperar(2);
	}

	private static void tocar(Palco palco, int pluma) {
		palco.esperar(1);
		final int[] p = palco.noCliente(mc -> ((TelaGaletario) mc.screen).testePontoDaPluma(pluma));
		mouse(palco, p[0], p[1]);
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(2);
	}

	// ---------------------------------------------------------------- a recompensa

	private static void primeiraVez(Palco palco) {
		pintadas(palco);
		ouvir();
		palco.fazerNoServidor(p -> Plumas.vencer(p, "braseiro"));
		palco.esperar(5);
		palco.conferirIgual(List.of("braseiro"), palco.noServidor(p -> Plumas.de(p)), "vencer pinta a pluma");
		palco.conferirIgual(List.of("braseiro"), palco.noCliente(mc -> Plumas.de(mc.player)), "o jogador fica sabendo no próprio jogo");
		palco.conferirIgual(List.of("braseiro primeira"), List.copyOf(VENCEU), "o resto do jogo fica sabendo que é a primeira");
		palco.conferirIgual(1L, leu(palco, "plumas.pintou", Textos.t("mestres.do.braseiro"), 1, 9), "um aviso curto: " + LEU);
		palco.foto("aviso");
		LEU.clear();
		palco.fazerNoServidor(p -> Plumas.vencer(p, "braseiro"));
		palco.esperar(5);
		palco.conferir(palco.noServidor(Plumas::quantas) == 1 && LEU.isEmpty(), "vencer o mesmo de novo não avisa nem conta outra vez");
		palco.conferir(palco.noServidor(p -> meta(p, "pluma")) && !palco.noServidor(p -> meta(p, "nove_plumas")), "a caderneta marca a primeira pluma, e só ela");
		palco.fazerNoServidor(p -> Plumas.MESTRES.forEach(m -> Plumas.vencer(p, m)));
		palco.esperar(5);
		palco.conferir(palco.noServidor(Plumas::todas) && palco.noServidor(p -> meta(p, "nove_plumas")), "as nove completam o estandarte e a caderneta");
		// para sempre: a morte não apaga
		palco.comando("kill @p");
		palco.esperar(25);
		palco.fazerNoCliente(mc -> mc.player.respawn());
		palco.esperar(25);
		palco.conferirIgual(9, palco.noServidor(Plumas::quantas), "a morte não apaga as plumas");
		mundoAntigo(palco);
	}

	/** Mundo da 0.26: quem já tinha vencido Granizo e Penumbra entra na 0.27 com as plumas deles. */
	private static void mundoAntigo(Palco palco) {
		pintadas(palco, Plumas.MESTRES.stream().filter(m -> !m.equals("granizo") && !m.equals("penumbra")).toArray(String[]::new));
		palco.fazerNoServidor(p -> Plumas.testeDeFora(p, List.of("penumbra", "granizo")));
		palco.esperar(3);
		palco.conferir(palco.noServidor(Plumas::todas) && palco.noCliente(mc -> Plumas.todas(mc.player)), "quem venceu os dois antes da 0.27 entra com as nove plumas: " + palco.noServidor(p -> Plumas.de(p)));
		palco.fazerNoServidor(p -> Plumas.testeDeFora(p, List.of("granizo")));
		palco.conferirIgual(9, palco.noServidor(Plumas::quantas), "e nenhuma repetida");
	}

	static boolean meta(ServerPlayer p, String id) {
		final var a = p.level().getServer().getAdvancements().get(br.galetocraft.GaletocraftMod.id("caderneta/" + id));
		return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
	}

	// ---------------------------------------------------------------- a arena

	/** As marcas do leque que está de pé (verdadeiro = pintada), ou nulo se não há nenhum. */
	static List<Boolean> leque(Palco palco) {
		return palco.noServidor(p -> {
			final var l = p.level().getEntitiesOfClass(Display.ItemDisplay.class, p.getBoundingBox().inflate(40), e -> e.getTags().contains("galetocraft_plumas"));
			return l.size() != 1 ? null : l.get(0).getSlot(0).get().get(DataComponents.CUSTOM_MODEL_DATA).flags();
		});
	}

	private static void indomado(Palco palco, String galeto, double longe) {
		palco.limpar();
		palco.bando(galeto);
		palco.comando("summon galetocraft:esporoco 0.5 -60 " + (longe + 0.5) + " {Rotation:[180f,0f],NoAI:1b}");
		palco.esperar(10);
		lancar(palco);
	}

	private static void lancar(Palco palco) {
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new RedeRinha.Lancar()));
		palco.conferir(palco.esperarAte(200, () -> "TelaRinha".equals(palco.tela())), "a Rinha abriu");
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaRinha t)
				t.fecharBoasVindas();
		});
		palco.esperar(50);
	}

	private static void naArena(Palco palco) {
		pintadas(palco);
		indomado(palco, "taturico:20", 4);
		palco.conferirIgual(java.util.Collections.nCopies(9, false), leque(palco), "sem Mestre vencido, nove plumas de palha");
		palco.foto("arena_perto_vazia");
		fugir(palco);
		palco.conferirIgual(null, leque(palco), "o leque vai embora com a arena");
		pintadas(palco, "cascalho", "braseiro", "faisca");
		indomado(palco, "axococo:20", 7);
		palco.conferirIgual(List.of(true, false, false, true, false, true, false, false, false), leque(palco), "cada pluma no seu lugar, seja qual for a ordem das vitórias");
		palco.foto("arena_3_de_7");
		palco.fazerNoServidor(p -> Plumas.vencer(p, "mare"));
		palco.esperar(3);
		palco.conferirIgual(List.of(true, true, false, true, false, true, false, false, false), leque(palco), "com a arena de pé, a pluma pinta na hora");
		palco.foto("arena_pintando");
		palco.esperar(25);
		palco.comando("time set midnight");
		palco.esperar(15);
		palco.foto("arena_noite");
		fugir(palco);
		pintadas(palco, Plumas.MESTRES.toArray(String[]::new));
		palco.comando("time set 6000");
		indomado(palco, "axococo:20", 7);
		palco.foto("arena_7_de_7");
		fugir(palco);
		indomado(palco, "cocorak:20", 5);
		palco.foto("arena_7_de_7_cocorak");
		palco.contexto.getInput().resizeWindow(1920, 1080);
		palco.esperar(10);
		palco.foto("arena_1080");
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.esperar(5);
		fugir(palco);
	}

	static void fugir(Palco palco) {
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaRinha t)
				t.enviar("fugir", 0);
		});
		palco.conferir(palco.esperarAte(300, () -> "nenhuma".equals(palco.tela())), "a Rinha fechou");
		palco.esperar(10);
	}

	/** Em cima de um barranco a cerca cai para fora do chão: nem estandarte nem leque, e a Rinha acontece do mesmo jeito. */
	private static void terrenoTorto(Palco palco) {
		palco.limpar();
		palco.bando("taturico:20");
		palco.comando("fill -1 -60 -1 3 -57 6 minecraft:stone");
		palco.comando("tp @p 0.5 -56 0.5 0 0");
		palco.comando("summon galetocraft:esporoco 0.5 -56 4.5 {Rotation:[180f,0f],NoAI:1b}");
		palco.esperar(10);
		lancar(palco);
		palco.conferirIgual(null, leque(palco), "no barranco não há estandarte nem leque");
		palco.foto("arena_barranco");
		fugir(palco);
		palco.comando("fill -1 -60 -1 3 -57 6 minecraft:air");
	}

	// ---------------------------------------------------------------- o treino de verdade

	private static void noTreino(Palco palco) {
		for (String galeto : new String[] { "taturico:20", "cocorak:20" }) {
			palco.limpar();
			palco.comando("clear @p"); // quem já tem a cadeira do Mestre na mochila não ganha outra
			pintadas(palco, "braseiro", "faisca");
			final UUID aluno = palco.bando(galeto, "axococo:20", "pirococo:20").get(0);
			trazer(palco, "mare");
			treinar(palco, aluno, "mare");
			palco.foto("treino_" + galeto.split(":")[0]);
			palco.conferirIgual(List.of(true, false, false, false, false, true, false, false, false), leque(palco), "no treino o leque também está lá");
			ouvir();
			palco.conferir(vencer(palco), "venci o treino");
			palco.conferir(palco.noServidor(p -> Plumas.venceu(p, "mare")), "a vitória no treino pinta a pluma");
			palco.conferirIgual(List.of("mare primeira"), List.copyOf(VENCEU), "e avisa uma vez");
			// a pluma, a Pena e a cadeira chegam na hora, e as linhas que falam delas esperam o galeto acabar de comemorar
			final Object[] pintou = { Textos.t("mestres.do.mare"), 3, 9 };
			palco.conferir(palco.noServidor(GerenciadorRinhas::emCena) && leu(palco, "plumas.pintou", pintou) == 0, "na cena do fim, a conversa não enche: " + LEU);
			palco.foto("treino_" + galeto.split(":")[0] + "_venceu");
			palco.conferir(palco.esperarAte(400, () -> !palco.noServidor(GerenciadorRinhas::emCena)), "a cena do fim acaba");
			palco.esperar(5);
			palco.conferirIgual(List.of(1L, 1L), List.of(leu(palco, "plumas.pintou", pintou), leu(palco, "cadeira.ganhou.como")), "e aí os avisos chegam, uma vez cada: " + LEU);
			palco.foto("treino_" + galeto.split(":")[0] + "_avisos");
			palco.esperar(200); // a arena pode ficar de pé mais um pouco
			palco.conferirIgual(null, leque(palco), "depois do treino não sobra leque");
		}
	}

	/** Traz o Mestre para 6 blocos à frente e deixa o jogador a 3 dele. */
	static MestreEntity trazer(Palco palco, String slug) {
		palco.comando("execute as @p at @p run galetos mestre " + slug);
		palco.comando("tp @p 0.5 -60 3.5 0 5");
		palco.esperar(10);
		return palco.noServidor(FogueiraCena::mestre);
	}

	/** Abre a conversa com um clique de verdade no Mestre e começa o treino do primeiro golpe que ele ensina ao aluno. */
	static void treinar(Palco palco, UUID aluno, String slug) {
		palco.fazerNoServidor(p -> FogueiraCena.mestre(p).definir(slug, 2));
		palco.esperar(3);
		palco.fazerNoServidor(p -> FogueiraCena.mestre(p).interact(p, net.minecraft.world.InteractionHand.MAIN_HAND));
		palco.conferir(palco.esperarAte(40, () -> "TelaMestre".equals(palco.tela())), "o Mestre conversa");
		final String golpe = palco.noCliente(mc -> mc.screen instanceof TelaMestre t ? t.primeiroGolpe(aluno) : null);
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaMestre t)
				t.treinar(aluno, golpe);
		});
		palco.conferir(palco.esperarAte(200, () -> "TelaRinha".equals(palco.tela())), "o treino de " + golpe + " começou");
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaRinha t) {
				t.fecharBoasVindas();
				t.acelerarSempre(true);
			}
		});
		palco.esperar(60);
	}

	/** Joga o treino até o fim, com o time do Mestre a um sopro de cair. Devolve se acabou. */
	static boolean vencer(Palco palco) {
		for (int turno = 0; turno < 30 && "TelaRinha".equals(palco.tela()); turno++) {
			palco.fazerNoServidor(GerenciadorRinhas::testeEnfraquecerAdversario);
			palco.fazerNoCliente(mc -> {
				if (!(mc.screen instanceof TelaRinha t))
					return;
				final var e = t.estado();
				if (e.get("trocaObrigatoria").getAsBoolean()) {
					final var eq = e.getAsJsonArray("equipe");
					for (int i = 0; i < eq.size(); i++)
						if (eq.get(i).getAsJsonObject().get("hp").getAsInt() > 0 && !eq.get(i).getAsJsonObject().get("ativo").getAsBoolean()) {
							t.enviar("troca", i);
							return;
						}
				}
				final var gs = e.getAsJsonArray("golpes");
				int melhor = 0, poder = -1;
				for (int i = 0; i < gs.size(); i++) {
					final var g = gs.get(i).getAsJsonObject();
					if (g.get("pode").getAsBoolean() && g.get("poder").getAsInt() > poder) {
						poder = g.get("poder").getAsInt();
						melhor = i;
					}
				}
				t.enviar("golpe", melhor);
			});
			palco.esperar(40);
		}
		return palco.esperarAte(200, () -> "nenhuma".equals(palco.tela()));
	}
}
