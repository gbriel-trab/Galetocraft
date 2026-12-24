package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Sacode as penas (ideia 14): o fim da Rinha com o jogador solto, na vitória e na derrota, e todos os jeitos de ele acabar antes. */
public final class CenaFinalCena implements CenaNoJogo {
	private static final GameProfile OUTRO = new GameProfile(UUID.fromString("7f6a1f0e-0000-4000-8000-000000000014"), "Outro");

	@Override
	public void rodar(Palco palco) {
		vitoriaNoMato(palco);
		palco.limpar();
		derrotaNoMato(palco);
		palco.limpar();
		contraGente(palco, true);
		palco.limpar();
		contraGente(palco, false);
		palco.limpar();
		rivalFica(palco);
		palco.limpar();
		capturaEFuga(palco);
		palco.limpar();
		finsLimpos(palco);
		palco.limpar();
		doisJogadores(palco);
	}

	// ---- o que olhar no mundo ----

	/** Peças da arena e galinhas da torcida. */
	private static int pecas(ServerPlayer p) {
		int n = 0;
		for (Entity e : ((ServerLevel) p.level()).getAllEntities())
			if (e.getTags().contains("galetocraft_arena") || e.getTags().contains("galetocraft_torcida"))
				n++;
		return n;
	}

	private static List<GaloEntity> copias(ServerPlayer p) {
		return Palco.galetos(p).stream().filter(g -> !g.selvagem()).toList();
	}

	private static GaloEntity caido(ServerPlayer p) {
		return Palco.galetos(p).stream().filter(g -> g.isDesmaiado() || g.isLevantando()).findFirst().orElse(null);
	}

	/** Um indomado que ficou parado, invulnerável ou caído para sempre. */
	private static boolean preso(GaloEntity g) {
		return g.isNoAi() || g.isInvulnerable() || g.emRinha() || g.isDesmaiado() || g.isLevantando();
	}

	private static void nadaSobrou(Palco palco, String quando) {
		palco.esperar(2);
		palco.conferirIgual("0 peças, 0 cópias, 0 presos, cena não", palco.noServidor(p -> pecas(p) + " peças, " + copias(p).size() + " cópias, "
				+ LutaDeTeste.indomados(p).stream().filter(CenaFinalCena::preso).count() + " presos, cena " + (GerenciadorRinhas.emCena(p) ? "sim" : "não")), quando + ": nada sobrou");
	}

	private static void filmar(Palco palco, String nome, int fotos, int passo) {
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		for (int i = 0; i < fotos; i++) {
			palco.esperar(passo);
			palco.foto(String.format("%s_%02d", nome, i));
		}
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
	}

	// ---- as cenas ----

	private void vitoriaNoMato(Palco palco) {
		palco.comando("clear @p"); // com uma Pena na mochila, o vencido esperaria tonto pela última Pena: isso é da cena Captura
		palco.bando("pirococo:20", "taturico:12", "cocorrego:14");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "carangoco:12"), "a Rinha abre pela tecla R");
		LutaDeTeste.suaVez(palco);
		palco.foto("0_rinha");
		LutaDeTeste.ateOFim(palco, true);
		palco.conferirIgual("nenhuma", palco.tela(), "a tela da Rinha fecha");
		palco.conferir(palco.noServidor(p -> !GerenciadorRinhas.emRinha(p) && GerenciadorRinhas.emCena(p)), "jogador solto, cena tocando");
		palco.foto("1_solto");
		palco.conferir(palco.noServidor(p -> caido(p) != null && caido(p).papel() == Papel.DESPEDIDA && !caido(p).desafiavel() && !caido(p).capturavel()
				&& CapturaPena.alvoNaMira(p, 30, g -> g.desafiavel() || g.capturavel()) == null), "o vencido está no chão, sem luta nem captura");
		filmar(palco, "2_vitoria", 5, 8);
		// solto de verdade: anda e abre o Bando com a cena tocando
		final Vec3 antes = palco.noServidor(ServerPlayer::position);
		palco.contexto.getInput().holdKeyFor(o -> o.keyRight, 8);
		palco.conferir(palco.noServidor(p -> p.position().distanceTo(antes)) > 0.8, "anda durante a cena");
		palco.fazerNoServidor(p -> p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, caido(p).getBoundingBox().getCenter()));
		palco.esperar(4);
		palco.conferir(palco.noServidor(p -> CapturaPena.alvoNaMira(p, 20, g -> g == caido(p)) != null), "o vencido está bem na mira, ao alcance");
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
		palco.esperar(3);
		palco.conferir(palco.tela().equals("nenhuma") && palco.noServidor(p -> !GerenciadorRinhas.emRinha(p) && GerenciadorRinhas.emCena(p)), "a tecla R não pega quem está de saída");
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_EQUIPE);
		palco.esperar(3);
		palco.conferirIgual("TelaEquipe", palco.tela(), "abre o Bando durante a cena");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		filmar(palco, "3_vitoria", 7, 8);
		palco.conferir(palco.esperarAte(80, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p))), "a cena acaba");
		nadaSobrou(palco, "vitória no mato");
		palco.conferir(palco.noServidor(p -> {
			final var foi = LutaDeTeste.indomados(p);
			return foi.size() == 1 && foi.getFirst().papel() == Papel.DESPEDIDA && !foi.getFirst().capturavel();
		}), "o vencido corre para o mato");
		palco.conferir(palco.esperarAte(260, () -> palco.noServidor(p -> Palco.galetos(p).isEmpty())), "e some");
	}

	private void derrotaNoMato(Palco palco) {
		palco.bando("cocorion:12");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "cocorrego:18"), "a Rinha abre contra o Cocórrego");
		LutaDeTeste.ateOFim(palco, false);
		palco.conferir(palco.noServidor(p -> !GerenciadorRinhas.emRinha(p) && GerenciadorRinhas.emCena(p) && caido(p) != null && !caido(p).selvagem()), "perdeu: o seu está no chão");
		palco.conferir(palco.noServidor(p -> LutaDeTeste.indomados(p).size() == 1 && LutaDeTeste.indomados(p).stream().noneMatch(CenaFinalCena::preso)
				&& LutaDeTeste.indomados(p).get(0).papel() == Papel.RIVAL && LutaDeTeste.indomados(p).get(0).desafiavel()), "o indomado que venceu está solto, virou rival e pode ser desafiado");
		filmar(palco, "4_derrota", 15, 8);
		palco.conferir(palco.esperarAte(120, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p))), "a cena da derrota acaba");
		nadaSobrou(palco, "derrota no mato");
		palco.conferirIgual(1, palco.noServidor(p -> LutaDeTeste.indomados(p).size()), "o vencedor do mato fica no mundo");
	}

	/** Um galista de teste com dois galetos, cinco blocos à frente do jogador. */
	private static Desafio desafio(ServerPlayer p, Entity npc) {
		final Desafio d = new Desafio(Desafio.Tipo.GALISTA, "Tonho da Feira", "Tonho", List.of(Palco.galeto("frankoco:10", p.getRandom()), Palco.galeto("esporoco:10", p.getRandom())));
		return npc != null ? d.com(npc) : d.em(p.position().add(0, 0, 8));
	}

	private void contraGente(Palco palco, boolean vence) {
		final String nome = vence ? "vitória contra gente" : "derrota contra gente";
		palco.bando("renacoco:20", "taturico:12");
		palco.comando("tp @p 0.5 -60 -4 0 10");
		// o Mestre não morre com /kill: o da cena anterior sai daqui
		palco.fazerNoServidor(p -> p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(60)).forEach(Entity::discard));
		palco.comando("execute as @p at @p run galetos mestre braseiro");
		palco.esperar(10);
		final boolean[] terminou = new boolean[1];
		palco.conferir(palco.noServidor(p -> GerenciadorRinhas.iniciar(p, desafio(p, p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(20)).get(0))
				.aoTerminar(r -> terminou[0] = r.venceu() == vence), null)), nome + ": a Rinha marcada começa");
		palco.esperarAte(60, () -> palco.tela().equals("TelaRinha"));
		LutaDeTeste.ateOFim(palco, vence);
		palco.conferir(terminou[0] && palco.noServidor(p -> GerenciadorRinhas.emCena(p) && caido(p) != null && copias(p).size() == 2), nome + ": aviso de fim e cena com os dois galetos");
		filmar(palco, vence ? "5_gente_vitoria" : "6_gente_derrota", 15, 8);
		palco.conferir(palco.esperarAte(120, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p))), nome + ": a cena acaba");
		nadaSobrou(palco, nome);
		palco.conferirIgual(1, palco.noServidor(p -> p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(20)).size()), nome + ": o adversário continua ali");
	}

	/** Abre a Rinha contra um indomado e acaba com ela na hora, deste jeito. */
	private static void acabarLogo(Palco palco, String especieENivel, EventosRinha.Fim fim) {
		palco.conferir(LutaDeTeste.contraIndomado(palco, especieENivel), "Rinha contra " + especieENivel);
		LutaDeTeste.suaVez(palco);
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, fim));
		palco.esperar(3);
	}

	private void rivalFica(Palco palco) {
		palco.bando("pirococo:20");
		palco.comando("tp @p 0.5 -60 -4 0 10");
		palco.comando("summon galetocraft:taturico 0.5 -60 4 {Rotation:[180f,0f],NoAI:1b}");
		palco.esperar(10);
		palco.fazerNoServidor(p -> LutaDeTeste.indomados(p).get(0).definirPapel(Papel.RIVAL));
		palco.conferir(LutaDeTeste.lancar(palco), "a revanche abre");
		LutaDeTeste.ateOFim(palco, true);
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p))), "a cena do rival acaba");
		nadaSobrou(palco, "rival");
		palco.esperar(40);
		palco.conferir(palco.noServidor(p -> LutaDeTeste.indomados(p).size() == 1 && LutaDeTeste.indomados(p).get(0).papel() == Papel.RIVAL
				&& LutaDeTeste.indomados(p).get(0).distanceTo(p) < 20), "o rival levanta e fica");
	}

	private void capturaEFuga(Palco palco) {
		palco.bando("pirococo:20");
		for (EventosRinha.Fim fim : List.of(EventosRinha.Fim.FUGA, EventosRinha.Fim.INTERROMPIDA)) {
			acabarLogo(palco, "taturico:8", fim);
			palco.conferir(palco.noServidor(p -> LutaDeTeste.indomados(p).get(0).papel() == Papel.MATO), fim + ": o indomado continua indomado");
			nadaSobrou(palco, fim.name());
			palco.comando("kill @e[type=!player]");
			palco.esperar(3);
		}
	}

	private void finsLimpos(Palco palco) {
		palco.bando("pirococo:20", "taturico:12");
		// outra Rinha perto encerra a cena na hora
		acabarLogo(palco, "carangoco:8", EventosRinha.Fim.VITORIA);
		palco.conferir(palco.noServidor(GerenciadorRinhas::emCena), "cena tocando");
		palco.comando("tp @p 0.5 -60 -4 90 10");
		palco.comando("summon galetocraft:axococo -7 -60 -4 {NoAI:1b}");
		palco.esperar(5);
		palco.conferir(LutaDeTeste.lancar(palco), "outra Rinha abre no meio da cena");
		palco.conferirIgual("cena não, 0 no chão", palco.noServidor(p -> "cena " + (GerenciadorRinhas.emCena(p) ? "sim" : "não") + ", "
				+ Palco.galetos(p).stream().filter(g -> g.isDesmaiado() || g.isLevantando()).count() + " no chão"), "a cena antiga acaba na hora");
		palco.conferir(palco.noServidor(p -> LutaDeTeste.indomados(p).stream().anyMatch(g -> g.papel() == Papel.DESPEDIDA && !preso(g))), "e o vencido dela corre para o mato");
		LutaDeTeste.suaVez(palco);
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		nadaSobrou(palco, "duas seguidas");
		palco.limpar();

		// o jogador muda de dimensão
		acabarLogo(palco, "carangoco:8", EventosRinha.Fim.DERROTA);
		palco.comando("execute in minecraft:the_nether run tp @p 0 100 0");
		palco.esperar(10);
		palco.conferir(palco.noServidor(p -> !GerenciadorRinhas.emCena(p)), "mudar de dimensão encerra a cena");
		palco.comando("execute in minecraft:overworld run tp @p 0.5 -60 -4 0 10");
		palco.esperar(40);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		nadaSobrou(palco, "mudou de dimensão");
		palco.limpar();

		// o lugar descarrega no meio da cena: na volta ninguém está parado nem invulnerável
		acabarLogo(palco, "carangoco:8", EventosRinha.Fim.VITORIA);
		palco.comando("tp @p 1500.5 -60 0.5");
		palco.conferir(palco.esperarAte(100, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p))), "ir para muito longe encerra a cena"); // sozinha ela levaria uns 160
		palco.esperar(60);
		palco.comando("tp @p 0.5 -60 -4 0 10");
		palco.esperar(60);
		nadaSobrou(palco, "descarregou");
		palco.limpar();

		// o jogador morre
		acabarLogo(palco, "carangoco:8", EventosRinha.Fim.VITORIA);
		palco.fazerNoServidor(p -> p.kill((ServerLevel) p.level()));
		palco.esperar(3);
		palco.conferir(palco.noServidor(p -> !GerenciadorRinhas.emCena(p)), "morrer encerra a cena");
		palco.fazerNoCliente(mc -> mc.player.respawn());
		palco.esperar(20);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		nadaSobrou(palco, "morreu");
	}

	private void doisJogadores(Palco palco) {
		palco.bando("pirococo:20");
		acabarLogo(palco, "carangoco:8", EventosRinha.Fim.VITORIA);
		palco.conferir(palco.noServidor(p -> {
			final ServerPlayer outro = FakePlayer.get((ServerLevel) p.level(), OUTRO);
			outro.snapTo(40.5, -60, 0.5, 0, 0);
			final EquipeTreinador.Guardado g = Palco.galeto("vagalo:10", p.getRandom());
			EquipeTreinador.gravar(outro, new EquipeTreinador(List.of(g), List.of(), true, true));
			if (!GerenciadorRinhas.iniciar(outro, desafio(outro, null), null))
				return false;
			GerenciadorRinhas.testeAcabar(outro, EventosRinha.Fim.DERROTA);
			return GerenciadorRinhas.emCena(outro) && GerenciadorRinhas.emCena(p);
		}), "duas cenas ao mesmo tempo, cada uma no seu canto");
		palco.esperar(50);
		palco.conferirIgual(2L, palco.noServidor(p -> p.level().getEntitiesOfClass(GaloEntity.class, new AABB(-60, -70, -60, 100, -40, 60)).stream()
				.filter(g -> g.isDesmaiado() || g.isLevantando()).count()), "um caído em cada cena");
		palco.conferir(palco.esperarAte(160, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p) && !GerenciadorRinhas.emCena(FakePlayer.get((ServerLevel) p.level(), OUTRO)))), "as duas acabam");
		nadaSobrou(palco, "dois jogadores");
	}
}
