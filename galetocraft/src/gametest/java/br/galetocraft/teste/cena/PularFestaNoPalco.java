package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.banda.Bandinha;
import br.galetocraft.client.tela.PularFesta;
import br.galetocraft.client.tela.TelaNome;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.registro.ModItens;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.RedeRinha.Como;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * A parte da {@link CenaFinalCena} que cuida de quem tem pressa: a tecla R pula as mensagens do fim, a festa e a espera da última Pena, e o
 * galeto volta para a pessoa num instante, na vitória e na derrota, contra o mato e contra gente.
 */
final class PularFestaNoPalco {
	private final Palco palco;

	PularFestaNoPalco(Palco palco) {
		this.palco = palco;
	}

	void tudo() {
		palco.comando("gamemode survival @p");
		festa(true);
		palco.limpar();
		festa(false);
		palco.limpar();
		mensagens();
		palco.limpar();
		contraGente(true);
		palco.limpar();
		contraGente(false);
		palco.limpar();
		comPena();
		palco.limpar();
		penaNoMeio(true);
		palco.limpar();
		penaNoMeio(false);
		palco.limpar();
		lenda();
		palco.limpar();
		saiAndando();
		palco.limpar();
		companheiro();
	}

	private void tecla() {
		palco.fazerNoCliente(mc -> {
			TelaNome.ouvir(null);
			if (mc.screen instanceof TelaNome t)
				t.onClose();
		});
		palco.esperar(2);
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
	}

	private boolean emCena() {
		return palco.noServidor(GerenciadorRinhas::emCena);
	}

	private Como naTela() {
		return palco.noCliente(mc -> PularFesta.teste());
	}

	/** A tecla, e quantos ticks até o jogo estar como antes da Rinha. */
	private void pula(String quando) {
		tecla();
		int foi = 0;
		while (foi < 40 && palco.noServidor(p -> GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p))) {
			palco.esperar(1);
			foi++;
		}
		palco.conferir(foi <= 14, quando + ": um toque, e em menos de um segundo acabou (" + foi + " ticks)");
		CenaFinalCena.nadaSobrou(palco, quando);
		palco.conferirIgual("PULOU, sem bandinha", naTela() + (palco.noCliente(mc -> Bandinha.naRinha()) ? ", com bandinha" : ", sem bandinha"), quando + ": a dica e a bandinha somem");
	}

	private void festa(boolean vence) {
		final String quando = vence ? "vitória" : "derrota";
		palco.comando("clear @p");
		palco.bando(vence ? new String[] { "pirococo:20", "taturico:12" } : new String[] { "cocorion:12" });
		palco.conferir(LutaDeTeste.contraIndomado(palco, vence ? "carangoco:12" : "cocorrego:18"), quando + ": a Rinha abre");
		LutaDeTeste.ateOFim(palco, vence);
		palco.conferir(emCena() && palco.esperarAte(10, () -> naTela() == Como.CORRE), quando + ": a festa corre, e a tela oferece a tecla");
		palco.esperar(12);
		palco.foto(vence ? "7_pular_vitoria" : "7_pular_derrota");
		final double longe = palco.noServidor(p -> CenaFinalCena.copias(p).getFirst().distanceTo(p));
		// o pulo de volta, quadro a quadro
		tecla();
		double perto = longe;
		for (int i = 0; i < 8 && emCena(); i++) {
			palco.foto((vence ? "8_volta_" : "8_volta_derrota_") + i);
			perto = Math.min(perto, palco.noServidor(p -> CenaFinalCena.copias(p).stream().mapToDouble(g -> g.distanceTo(p)).min().orElse(99)));
			palco.esperar(1);
		}
		palco.conferir(perto < longe - 0.8, String.format("%s: ele vem na direção da pessoa (%.1f, depois %.1f)", quando, longe, perto));
		palco.conferir(palco.esperarAte(10, () -> !emCena()), quando + ": e a cena acaba");
		CenaFinalCena.nadaSobrou(palco, quando);
		palco.conferirIgual("PULOU, sem bandinha", naTela() + (palco.noCliente(mc -> Bandinha.naRinha()) ? ", com bandinha" : ", sem bandinha"), quando + ": a dica e a bandinha somem");
		palco.conferir(palco.noServidor(p -> LutaDeTeste.indomados(p).size() == 1 && LutaDeTeste.indomados(p).getFirst().papel() == (vence ? Papel.DESPEDIDA : Papel.RIVAL)),
				quando + (vence ? ": o vencido corre para o mato" : ": quem venceu fica no mundo"));
		palco.esperar(10);
		palco.foto(vence ? "9_depois_vitoria" : "9_depois_derrota");
		// e o seguinte já é o R de sempre: solta o galeto no mundo
		if (vence) {
			palco.comando("tp @p 30.5 -60 30.5 0 10");
			palco.esperar(3);
			tecla();
			palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> !CenaFinalCena.copias(p).isEmpty())), "o toque seguinte solta o galeto, como sempre");
			tecla();
			palco.esperar(10);
		}
	}

	/** Antes da festa: o último caiu, e ainda há frases na tela. */
	private void mensagens() {
		palco.comando("clear @p");
		final List<UUID> ids = palco.bando("pirococo:20", "taturico:12");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "carangoco:12"), "mensagens: a Rinha abre");
		LutaDeTeste.suaVez(palco);
		LutaDeTeste.acelerar(palco, false);
		tecla();
		palco.esperar(5);
		palco.conferirIgual("TelaRinha", palco.tela(), "com a luta em pé, a tecla não acaba com ela");
		final long antes = palco.noServidor(p -> EquipeTreinador.de(p).achar(ids.getFirst()).individuo().xp());
		palco.conferir(LutaDeTeste.ateDecidir(palco), "mensagens: o último caiu");
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> mc.screen instanceof TelaRinha t && t.estado().has("pular"))), "e a tela da Rinha oferece a tecla");
		palco.esperar(3);
		palco.foto("7_pular_mensagens");
		pula("mensagens");
		palco.conferirIgual("nenhuma", palco.tela(), "mensagens: a tela da Rinha se fecha junto");
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).achar(ids.getFirst()).individuo().xp()) > antes, "e a XP da vitória está lá");
	}

	private void contraGente(boolean vence) {
		final String quando = vence ? "vitória contra gente" : "derrota contra gente";
		palco.bando("renacoco:20", "taturico:12");
		palco.comando("tp @p 0.5 -60 -4 0 10");
		palco.fazerNoServidor(p -> p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(60)).forEach(Entity::discard));
		palco.comando("execute as @p at @p run galetos mestre braseiro");
		palco.esperar(10);
		palco.conferir(palco.noServidor(p -> GerenciadorRinhas.iniciar(p, CenaFinalCena.desafio(p, p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(20)).getFirst()), null)),
				quando + ": a Rinha começa");
		palco.esperarAte(60, () -> palco.tela().equals("TelaRinha"));
		LutaDeTeste.ateOFim(palco, vence);
		palco.conferir(emCena(), quando + ": a festa corre");
		palco.esperar(8);
		pula(quando);
		palco.conferirIgual(1, palco.noServidor(p -> p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(20)).size()), quando + ": o adversário continua ali");
	}

	/** Vence um indomado com uma Pena na mão. Devolve quem ficou tonto. */
	private UUID tonto(String especieENivel, String quando) {
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.getInventory().setSelectedSlot(0);
			p.getInventory().setItem(0, new ItemStack(ModItens.PENA_CAPTURA));
		});
		palco.conferir(LutaDeTeste.contraIndomado(palco, especieENivel), quando + ": a Rinha abre");
		LutaDeTeste.ateOFim(palco, true);
		palco.conferir(palco.esperarAte(40, () -> naTela() == Como.COM_PENA), quando + ": ele fica tonto, e a tela oferece capturar ou pular");
		return palco.noServidor(p -> LutaDeTeste.indomados(p).stream().filter(g -> g.papel() == Papel.TONTO).findFirst().map(Entity::getUUID).orElse(null));
	}

	private void comPena() {
		palco.bando("cocorion:40");
		tonto("taturico:9", "com Pena");
		palco.esperar(30);
		palco.foto("7_pular_com_pena");
		pula("com Pena");
		palco.conferir(palco.noServidor(p -> LutaDeTeste.indomados(p).getFirst().papel() == Papel.DESPEDIDA), "com Pena: ele vai embora, sem esperar os oito segundos");
		// nas mensagens, com a Pena na mochila, o primeiro toque leva à escolha
		palco.limpar();
		palco.comando("time set 3000");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "taturico:9"), "com Pena, nas mensagens: a Rinha abre");
		LutaDeTeste.suaVez(palco);
		LutaDeTeste.acelerar(palco, false);
		palco.conferir(LutaDeTeste.ateDecidir(palco) && palco.esperarAte(200, () -> palco.noCliente(mc -> mc.screen instanceof TelaRinha t && t.estado().has("pular"))), "o último caiu");
		tecla();
		palco.conferir(palco.esperarAte(20, () -> palco.tela().equals("nenhuma") && naTela() == Como.COM_PENA) && emCena(), "o toque fecha as mensagens, e a última Pena continua valendo");
		pula("o segundo toque");
	}

	/** A Pena já segura o tonto quando a pessoa aperta: ela decide primeiro, e a festa não vem depois. */
	private void penaNoMeio(boolean pega) {
		final String quando = pega ? "Pena que pega" : "Pena que escapa";
		palco.bando("cocorion:40");
		final UUID g = tonto("taturico:9", quando);
		palco.fazerNoServidor(p -> CapturaPena.sorteDoTeste = c -> pega);
		palco.conferir(palco.noServidor(p -> PenaNoPalco.tentar(p, RinhaNoPalco.achar(p, g))), quando + ": a tentativa começa");
		palco.esperar(6);
		tecla();
		palco.esperar(4);
		palco.conferir(emCena() && palco.noServidor(p -> RinhaNoPalco.achar(p, g) != null), quando + ": a Pena não é cortada no meio");
		PenaNoPalco.resultado(palco);
		palco.fazerNoServidor(p -> CapturaPena.sorteDoTeste = null);
		palco.conferir(palco.esperarAte(20, () -> !emCena()), quando + ": saiu o resultado, acabou");
		CenaFinalCena.nadaSobrou(palco, quando);
		palco.conferirIgual(pega ? 1L : 0L, palco.noServidor(p -> java.util.stream.Stream.concat(EquipeTreinador.de(p).equipe().stream(), EquipeTreinador.de(p).reservas().stream())
				.filter(x -> x.especie().equals("taturico")).count()), quando + (pega ? ": ele veio" : ": ele não veio"));
	}

	/** A Pena pega a Lenda com certeza: o primeiro toque só avisa que ela iria embora. */
	private void lenda() {
		palco.bando("cocorion:100");
		final UUID g = tonto("quetzalcoco:50", "Lenda");
		palco.esperar(10);
		tecla();
		palco.esperar(12);
		palco.conferir(emCena() && palco.noServidor(p -> RinhaNoPalco.achar(p, g).papel()) == Papel.TONTO, "Lenda: o primeiro toque não a manda embora");
		palco.foto("7_pular_lenda");
		pula("Lenda, no segundo toque");
		palco.conferir(palco.noServidor(p -> RinhaNoPalco.achar(p, g).papel()) == Papel.DESPEDIDA, "Lenda: aí ela vai");
	}

	/** Durante a festa a tecla é a de pular, mesmo com outro indomado na mira; e quem sai de perto encerra a festa. */
	private void saiAndando() {
		palco.comando("clear @p");
		palco.bando("pirococo:20", "taturico:12");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "carangoco:12"), "sai andando: a Rinha abre");
		LutaDeTeste.ateOFim(palco, true);
		palco.conferir(emCena(), "sai andando: a festa corre");
		palco.comando("tp @p 0.5 -60 -12 180 10");
		palco.comando("summon galetocraft:axococo 0.5 -60 -18 {NoAI:1b}");
		palco.esperar(100);
		palco.conferir(emCena() && naTela() == Como.CORRE, "a poucos passos, a festa continua");
		palco.foto("7_pular_outro_na_mira");
		palco.comando("kill @e[type=galetocraft:axococo]"); // este está parado de propósito
		palco.comando("tp @p 0.5 -60 -40 180 10");
		palco.conferir(palco.esperarAte(5, () -> !emCena()) && palco.esperarAte(5, () -> naTela() == Como.ACABOU), "longe dela, a festa se encerra sozinha");
		palco.log("logo depois: " + quemEstaAli());
		palco.conferir(palco.noServidor(p -> LutaDeTeste.indomados(p).stream().filter(g -> g.especie().equals("carangoco")).toList() instanceof List<GaloEntity> l
				&& l.size() == 1 && !CenaFinalCena.preso(l.getFirst())), "sai andando: o vencido está solto");
		palco.esperar(45); // os 40 ticks do tombo de quem levou o /kill
		palco.log("depois do tombo: " + quemEstaAli());
		CenaFinalCena.nadaSobrou(palco, "sai andando");
	}

	private String quemEstaAli() {
		return palco.noServidor(p -> LutaDeTeste.indomados(p).stream().map(g -> g.especie() + (g.isAlive() ? "" : " caindo") + (CenaFinalCena.preso(g) ? " parado" : " solto")).toList().toString());
	}

	/** Quem passeava solto com a pessoa volta para o lado dela. */
	private void companheiro() {
		palco.comando("clear @p");
		palco.bando("pirococo:20", "taturico:12");
		palco.comando("tp @p 0.5 -60 -4 180 10");
		palco.esperar(3);
		tecla();
		palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> !CenaFinalCena.copias(p).isEmpty())), "companheiro: solto no mundo");
		palco.esperar(10);
		palco.conferir(LutaDeTeste.contraIndomado(palco, "carangoco:12"), "companheiro: a Rinha abre");
		LutaDeTeste.ateOFim(palco, true);
		palco.esperar(10);
		tecla();
		palco.conferir(palco.esperarAte(20, () -> !emCena()), "companheiro: pulou");
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> {
			final List<GaloEntity> meus = CenaFinalCena.copias(p);
			return meus.size() == 1 && meus.getFirst().distanceTo(p) < 5 && !meus.getFirst().isNoAi();
		})), "companheiro: ele está de novo ao lado da pessoa, solto");
		final Vec3 lugar = palco.noServidor(p -> p.position());
		palco.log("a pessoa em " + lugar);
	}
}
