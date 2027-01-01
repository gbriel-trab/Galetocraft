package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.QuadrosDasAlas;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.client.tela.TelaCartela;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.PartilhaXp;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galo.Individuo;
import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.meta.Cartela;
import br.galetocraft.meta.Cartelas;
import br.galetocraft.meta.MetaDaCartela;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.XpBando;
import br.galetocraft.teste.Rede;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.world.item.ItemStack;

/**
 * Cartela do terreiro: carimbos ganhos em Rinhas de verdade, a linha que se fecha, a XP depois da cena do fim, a página nas duas
 * línguas e tamanhos. Com GALETO_DEDICADO=Cartela, sair e voltar com a cartela cheia.
 */
public final class CartelaCena implements CenaNoJogo {
	private static final List<String> CHAT = new CopyOnWriteArrayList<>();
	private static boolean ouvindo;
	/** Uma cartela em que cada linha pede coisas que o teste controla. */
	private static final List<String> METAS = List.of("terra", "sem_trocar", "concentracao", "fogo", "captura", "noite", "galista", "chuva", "colo");

	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		if (!ouvindo)
			ClientReceiveMessageEvents.GAME.register((mensagem, naBarra) -> CHAT.add(mensagem.getString()));
		ouvindo = true;
		palco.conferir(palco.noServidor(p -> Cartela.de(p).vale()), "quem entra no mundo já tem cartela");
		palco.conferir(palco.esperarAte(40, () -> palco.noCliente(mc -> Cartela.de(mc.player).vale())), "e ela chega à tela dele");
		palco.conferirIgual(palco.noServidor(Cartela::de), palco.noCliente(mc -> Cartela.de(mc.player)), "a mesma dos dois lados");
		Cartelas.testeParar(false);
		try {
			if (Rede.dedicado()) {
				sairComELaCheia();
				return;
			}
			palco.limpar();
			palco.comando("clear @p"); // com uma Pena na mochila, o vencido esperaria tonto pela última Pena: isso é da cena Captura
			umaLinhaInteira();
			palco.limpar();
			emendarOutraRinha();
			palco.limpar();
			capturas();
			palco.limpar();
			ninguemPodeSubir();
			colo();
			jaNoBraco();
			comOQuadroDaAla();
			morrer();
			paginas();
		} finally {
			Cartelas.testeParar(true);
			palco.fazerNoCliente(mc -> mc.setScreen(null));
		}
	}

	// ---------------------------------------------------------------- atalhos

	private void por(List<String> metas, int feitas, int fechadas) {
		palco.fazerNoServidor(p -> Cartelas.testePor(p, metas, feitas, fechadas));
		palco.esperar(2);
	}

	private Cartela cartela() {
		return palco.noServidor(Cartela::de);
	}

	private String feitas() {
		return Integer.toBinaryString(cartela().feitas());
	}

	private Map<UUID, Long> xps() {
		return palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().collect(Collectors.toMap(EquipeTreinador.Guardado::id, g -> g.individuo().xp(), (a, b) -> a, HashMap::new)));
	}

	private List<Long> ganhos(Map<UUID, Long> antes, List<UUID> quem) {
		final Map<UUID, Long> agora = xps();
		return quem.stream().map(id -> agora.get(id) - antes.get(id)).toList();
	}

	private int maiorNivel() {
		return palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().mapToInt(g -> g.individuo().nivel()).max().orElse(1));
	}

	private boolean leu(String chave, Object... args) {
		final String texto = palco.noServidor(p -> Textos.em(p, chave, args));
		return CHAT.contains(texto);
	}

	private void cenaAcabar() {
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p))), "a cena do fim acaba");
		palco.esperar(3);
	}

	private void respirar() {
		LutaDeTeste.suaVez(palco);
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.jogar(palco, false); // sem atacar: a Concentração
		palco.esperar(2);
		LutaDeTeste.suaVez(palco);
	}

	// ---------------------------------------------------------------- numa Rinha

	private void umaLinhaInteira() {
		final List<UUID> ids = palco.bando("pirococo:14", "axococo:8", "vagalo:10");
		por(METAS, 0, 4);

		// fugir não conta, nem o que se fez antes de fugir
		palco.conferir(LutaDeTeste.contraIndomado(palco, "taturico:9"), "Rinha para fugir");
		respirar();
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("fugir", 0));
		palco.conferir(palco.esperarAte(200, () -> !palco.tela().equals("TelaRinha")), "fugi");
		palco.esperar(5);
		palco.conferirIgual("0", feitas(), "fugir não carimba nada");

		// perder conta o que se fez na luta, e não o que é de vencer
		palco.limpar();
		palco.conferir(LutaDeTeste.contraIndomado(palco, "taturico:9"), "Rinha para perder");
		respirar();
		LutaDeTeste.ateOFim(palco, false);
		palco.esperar(5);
		palco.conferirIgual("100", feitas(), "perder carimba só a Concentração");
		palco.conferirIgual(cartela(), palco.noCliente(mc -> Cartela.de(mc.player)), "a tela já sabe");
		palco.esperar(12);
		palco.foto("aviso_um");
		cenaAcabar();
		palco.conferirIgual(4, cartela().fechadas(), "nada se fechou");

		// vencer fecha a linha de cima; o prêmio espera a cena
		palco.limpar();
		palco.esperar(100);
		CHAT.clear();
		final Map<UUID, Long> antes = xps();
		palco.conferir(LutaDeTeste.contraIndomado(palco, "taturico:9"), "Rinha para vencer");
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.ateOFim(palco, true);
		palco.esperar(10);
		palco.conferir(palco.noServidor(GerenciadorRinhas::emCena), "a cena do fim toca");
		palco.conferirIgual("111", feitas(), "vencer carimba Terra e sem trocar");
		palco.conferir(cartela().fechou(), "a linha está cheia");
		final long luta = XpBando.vitoria(DadosGaletocraft.get().especie("taturico"), 9, 14);
		palco.conferirIgual(List.of(luta, PartilhaXp.parte(luta, 0.5), PartilhaXp.parte(luta, 0.5)), ganhos(antes, ids), "por enquanto só a XP da luta");
		palco.esperar(12);
		palco.foto("aviso_dois");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaCartela()));
		palco.esperar(3);
		palco.foto("pagina_linha_cheia");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		final Map<UUID, Long> naCena = xps();
		final long premio = XpBando.daCartela(maiorNivel());
		cenaAcabar();
		palco.conferirIgual(List.of(premio, premio, premio), ganhos(naCena, ids), "depois da cena, cada um do Bando ganha a XP de uma vitória");
		palco.conferir(leu("cartela.xp", premio), "o chat conta: " + CHAT);
		palco.conferirIgual(5, cartela().fechadas(), "mais uma cartela fechada");
		palco.conferir(leu("cartela.tinta_nova.chat", 5, palco.noServidor(p -> Textos.em(p, "cartela.tinta.azul"))), "a quinta muda a tinta do carimbo: " + CHAT);
		palco.conferirIgual("0", feitas(), "a nova vem limpa");
		palco.conferir(cartela().vale() && !cartela().metas().equals(METAS), "com outras metas: " + cartela().metas());
		palco.esperar(14);
		palco.foto("tres_em_linha");
		palco.esperar(25);
		palco.foto("tres_em_linha_penas");
		palco.esperar(60);
		palco.conferirIgual(List.of(premio, premio, premio), ganhos(naCena, ids), "e uma vez só");
	}

	/** Quem emenda outra Rinha sem esperar a festa recebe no fim dela. */
	private void emendarOutraRinha() {
		final List<UUID> ids = palco.bando("pirococo:14", "axococo:8");
		por(METAS, 0b110, 0);
		palco.conferir(LutaDeTeste.contraIndomado(palco, "taturico:9"), "Rinha que fecha a linha");
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.ateOFim(palco, true);
		palco.esperar(5);
		palco.conferir(cartela().fechou(), "fechou");
		final Map<UUID, Long> antes = xps();
		final long premio = XpBando.daCartela(maiorNivel());
		palco.conferir(palco.noServidor(GerenciadorRinhas::emCena) && cartela().fechadas() == 0, "a festa toca, e o prêmio espera por ela");
		// quem tem pressa pula a festa: o prêmio não espera mais
		palco.conferir(LutaDeTeste.pularFesta(palco), "a tecla R pula a festa");
		palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> Cartela.de(p).fechadas() == 1)), "e o prêmio sai na hora");
		palco.conferirIgual(List.of(premio, premio), ganhos(antes, ids), "inteiro");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "axococo:9"), "e já dá para emendar outra Rinha");
		LutaDeTeste.suaVez(palco);
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("fugir", 0));
		palco.esperarAte(200, () -> palco.tela().equals("nenhuma"));
	}

	// ---------------------------------------------------------------- captura

	private void capturas() {
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.getInventory().add(new ItemStack(ModItens.PENA_CAPTURA));
		});
		// no mundo: a linha do meio, em pé, só espera a captura
		palco.bando("pirococo:14", "axococo:8");
		por(METAS, 0b010_000_010, 0);
		palco.comando("tp @p 0.5 -60 0.5 0 15");
		palco.comando("summon galetocraft:vagalo 0.5 -60 5 {Rotation:[180f,0f],NoAI:1b}");
		palco.esperar(5);
		final UUID alvo = palco.noServidor(p -> {
			final java.util.List<GaloEntity> la = LutaDeTeste.indomados(p);
			if (la.isEmpty())
				throw new IllegalStateException("o Vagaló não está no mundo: " + p.level().dimension() + " " + p.position() + ", hora " + p.level().getDayTime() + ", todos " + Palco.galetos(p)
						+ ", no pedaço " + p.level().getEntities(p, new net.minecraft.world.phys.AABB(-4, -64, -4, 8, -50, 12)) + ", carregado " + p.level().isPositionEntityTicking(new net.minecraft.core.BlockPos(0, -60, 5)));
			final GaloEntity a = la.getFirst();
			a.definirIndividuo(Individuo.novo(DadosGaletocraft.get().especie("vagalo"), p.getRandom(), 5));
			return a.getUUID();
		});
		palco.conferir(PenaNoPalco.usar(palco, alvo, true), "a Pena no Vagaló");
		palco.conferirIgual(1, cartela().fechadas(), "a captura no mundo fecha a linha e o prêmio sai na hora");
		palco.conferirIgual(3, palco.noServidor(p -> EquipeTreinador.de(p).equipe().size()), "com o novo já no Bando");

		// na Rinha: o prêmio espera ela acabar, e o que se fez nela não carimba a cartela seguinte
		palco.limpar();
		palco.bando("pirococo:14", "axococo:8");
		por(METAS, 0b010_000_010, 0);
		palco.conferir(LutaDeTeste.contraIndomado(palco, "carangoco:9"), "Rinha para capturar");
		respirar();
		palco.conferir(PenaNoPalco.pegarNaRinha(palco), "a Pena pega no meio da Rinha");
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> Cartela.de(p).fechadas() == 1)), "capturar na Rinha também fecha");
		palco.conferirIgual("0", feitas(), "a luta que fechou uma cartela não conta para a outra");
	}

	// ---------------------------------------------------------------- casos à parte

	private void ninguemPodeSubir() {
		final List<UUID> ids = palco.bando("pirococo:100", "taturico:100");
		final Map<UUID, Long> antes = xps();
		por(METAS, 0b011_000_000, 8);
		CHAT.clear();
		palco.fazerNoServidor(p -> Caderneta.marcar(p, Caderneta.Meta.COLO));
		palco.esperar(5);
		palco.conferirIgual(9, cartela().fechadas(), "Bando todo no nível 100: a cartela fecha do mesmo jeito");
		palco.conferirIgual(List.of(0L, 0L), ganhos(antes, ids), "e ninguém ganha XP");
		palco.conferirIgual(List.of(), List.copyOf(CHAT), "nem aviso de XP");
	}

	/** A meta do braço vale também para quem já tem a da Caderneta. */
	private void colo() {
		palco.bando("pirococo:14");
		por(METAS, 0, 0);
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		palco.fazerNoServidor(p -> Caderneta.marcar(p, Caderneta.Meta.COLO));
		palco.conferirIgual("100000000", feitas(), "levar no braço de novo carimba");
		palco.esperar(20);
		palco.foto("aviso_frase_comprida");
		palco.fazerNoServidor(p -> Caderneta.marcar(p, Caderneta.Meta.PENA));
		palco.conferirIgual("100000000", feitas(), "outra meta da Caderneta não");
	}

	/** Quem já está com um no braço quando a cartela nova chega não precisa guardar e pegar de novo. */
	private void jaNoBraco() {
		final UUID id = palco.bando("taturico:14").get(0);
		for (boolean leva : new boolean[] { false, true }) {
			if (leva)
				palco.fazerNoServidor(p -> ColoEMontaria.pedir(p, id));
			por(METAS, 0b011_000_000, 0);
			palco.fazerNoServidor(p -> Caderneta.marcar(p, Caderneta.Meta.COLO));
			palco.conferir(palco.esperarAte(10, () -> cartela().fechadas() == 1), "três em linha: vem outra cartela");
			por(METAS, 0, 1); // a nova é sorteada; esta tem a casa do braço
			palco.conferirIgual("0", feitas(), "durante a festa, nada");
			palco.conferir(palco.esperarAte(80, () -> palco.noServidor(p -> !Cartelas.emFesta(p))), "a festa acaba");
			palco.conferirIgual(leva ? "100000000" : "0", feitas(), leva ? "quem já está com ele no braço ganha o carimbo" : "sem ninguém no braço, não");
		}
		palco.fazerNoServidor(ColoEMontaria::recolher);
	}

	/** A mesma captura fecha a linha e completa uma ala: um letreiro grande de cada vez. */
	private void comOQuadroDaAla() {
		palco.esperar(60);
		palco.bando("pirococo:14");
		por(METAS, 0b011_000_000, 0);
		palco.fazerNoServidor(p -> {
			p.removeAttached(Descobertas.TIPO); // outra cena pode ter dado estes: só a primeira captura chama o quadro
			p.setAttached(QuadrosDasAlas.TIPO, List.of());
			for (var e : QuadrosDasAlas.alas().stream().filter(a -> a.slug().equals("hidromorfos")).findFirst().orElseThrow().turma())
				Descobertas.capturar(p, e, Palco.galeto(e.id() + ":9", p.getRandom()).individuo());
			Caderneta.marcar(p, Caderneta.Meta.COLO);
		});
		palco.esperar(25);
		palco.conferirIgual(1, cartela().fechadas(), "a cartela é paga primeiro");
		palco.conferirIgual(List.of(), palco.noServidor(QuadrosDasAlas::recebidos), "e o quadro espera a festa dela");
		palco.conferir(palco.esperarAte(80, () -> palco.noServidor(p -> QuadrosDasAlas.recebidos(p).contains("hidromorfos"))), "depois vem o quadro da ala");
		palco.esperar(15);
		palco.foto("depois_o_quadro_da_ala");
	}

	private void morrer() {
		por(METAS, 0b101, 3);
		palco.comando("kill @p");
		palco.esperar(10);
		palco.fazerNoCliente(mc -> mc.player.respawn());
		palco.esperarAte(100, () -> palco.noServidor(p -> p.isAlive()));
		palco.esperar(10);
		palco.conferirIgual(new Cartela(METAS, 0b101, 3), cartela(), "quem morre fica com a cartela");
		palco.conferirIgual(cartela(), palco.noCliente(mc -> Cartela.de(mc.player)), "e a tela também");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	/** Só no servidor dedicado: ele sai no meio da cena do fim, com a linha cheia, e recebe quando volta. */
	private void sairComELaCheia() {
		final List<UUID> ids = palco.bando("pirococo:14", "axococo:8");
		por(METAS, 0b110, 2);
		palco.conferir(LutaDeTeste.contraIndomado(palco, "taturico:9"), "Rinha que fecha a linha");
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.ateOFim(palco, true);
		palco.esperar(5);
		palco.conferir(cartela().fechou() && palco.noServidor(GerenciadorRinhas::emCena), "a linha fechou e a cena toca");
		final Map<UUID, Long> antes = xps();
		final long premio = XpBando.daCartela(maiorNivel());
		Rede.sair();
		palco.esperar(12);
		Rede.entrar();
		palco.esperar(25);
		palco.conferirIgual(3, cartela().fechadas(), "de volta: a cartela cheia foi paga");
		palco.conferirIgual(List.of(premio, premio), ganhos(antes, ids), "com a XP inteira, uma vez");
		palco.conferirIgual(cartela(), palco.noCliente(mc -> Cartela.de(mc.player)), "e a tela tem a cartela nova");
		por(METAS, 0b1001, 3);
		Rede.sair();
		palco.esperar(12);
		Rede.entrar();
		palco.esperar(25);
		palco.conferirIgual(new Cartela(METAS, 0b1001, 3), cartela(), "sair e voltar não muda os carimbos");
	}

	// ---------------------------------------------------------------- a página

	private void paginas() {
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.bando("pirococo:14", "axococo:8", "vagalo:10");
		final List<String> todas = Arrays.stream(MetaDaCartela.values()).map(MetaDaCartela::id).toList();
		final List<List<String>> folhas = new ArrayList<>();
		for (int i = 0; i < todas.size(); i += Cartela.CASAS)
			folhas.add(todas.subList(Math.min(i, todas.size() - Cartela.CASAS), Math.min(i + Cartela.CASAS, todas.size()) < i + Cartela.CASAS ? todas.size() : i + Cartela.CASAS));
		for (int i = 0; i < folhas.size(); i++) {
			por(folhas.get(i), 0, 0);
			abrir();
			palco.foto("desenhos_" + i);
		}
		fotos("pt");
		Ponteiro.telaGrande(palco, () -> fotos("pt_grande"));
		Ponteiro.emIngles(palco, p -> {
			fotos("en");
			Ponteiro.telaGrande(palco, () -> fotos("en_grande"));
		});
	}

	private void abrir() {
		palco.fazerNoCliente(mc -> {
			mc.getToastManager().clear(); // o que as cenas de antes ganharam cobria a página
			mc.setScreen(new TelaCartela());
		});
		palco.esperar(3);
	}

	private void fotos(String nome) {
		final List<String> metas = List.of("agua", "chuva", "sem_trocar", "menos_lutou", "colo", "falta_no_livro", "estado", "quatro_golpes", "rapida");
		for (int feitas : new int[] { 0, 0b010_100_011, 0b111_111_111 }) {
			por(metas, feitas, Integer.bitCount(feitas) * 3);
			Ponteiro.mover(palco, 1, 1);
			abrir();
			palco.foto(String.format(Locale.ROOT, "%s_%d", nome, Integer.bitCount(feitas)));
		}
		for (int fechadas : new int[] { 5, 50 }) {
			por(metas, 0b010_100_011, fechadas);
			abrir();
			palco.foto(nome + "_tinta_" + fechadas);
		}
		por(metas, 0b010_100_011, 12);
		// o do meio, com a dica
		final int[] t = Ponteiro.tela(palco);
		final int h = Math.min(t[1] - 12, 240), y = (t[1] - h) / 2 + 24 + (h - 31 - 185) / 2;
		Ponteiro.mover(palco, (t[0] - 380) / 2.0 + 7 + 4 + 6 + 54 + 26, y + 19 + 54 + 26);
		palco.foto(nome + "_dica");
		Ponteiro.mover(palco, (t[0] - 380) / 2.0 + 380 - 7 - 10 - 5, (t[1] - h) / 2.0 + 24 + 10 + 36 + 3);
		palco.foto(nome + "_conta");
	}
}
