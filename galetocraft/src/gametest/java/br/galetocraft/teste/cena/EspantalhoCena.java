package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.tela.TelaEspantalho;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.Atributo;
import br.galetocraft.desafio.EspantalhoBlock;
import br.galetocraft.desafio.EspantalhoMemoria;
import br.galetocraft.desafio.Espantalhos;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * Espantalho desafiante (ideia 26) no jogo de verdade: o dono escolhe a cópia, quem passa luta, a primeira vitória do dia, os
 * bilhetes, o treino do dono e os casos ruins. O visitante é o próprio jogador, com o espantalho passado para o nome de outra pessoa.
 * GALETO_ESPANTALHO=dono,visita... roda só algumas partes.
 */
public final class EspantalhoCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_ESPANTALHO", "").split(","));
	private static final BlockPos ONDE = new BlockPos(0, -60, 3);
	private static final UUID BIA = new UUID(7, 7);

	private Palco palco;
	private List<UUID> meus;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		PlumasCena.ouvir();
		parte("dono", this::donoEscolhe);
		parte("visita", this::visitaEBilhetes);
		parte("ruins", this::casosRuins);
		parte("telas", this::telas);
		parte("placa", this::placa);
		palco.comando("fill -20 -60 -20 20 -50 20 minecraft:air"); // a próxima cena precisa do terreiro vazio
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		palco.limpar();
		palco.comando("fill -20 -60 -20 20 -50 20 minecraft:air");
		meus = palco.bando("taturico:12", "axococo:11", "espinhoco:10", "vagalo:9", "morcegalo:8", "salambrasa:7", "pirococo:14");
		palco.conferir(palco.noServidor(p -> EscadaCena.porNaMao(p, EspantalhoBlock.ESPANTALHO, ONDE)), "o espantalho entra no chão");
		palco.comando("tp @p 0.5 -60 0.5 0 5");
		palco.esperar(5);
		PlumasCena.LEU.clear();
		acao.run();
	}

	private boolean clicar() {
		if (!palco.tela().equals("nenhuma"))
			EscadaCena.livre(palco);
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		return palco.esperarAte(30, () -> palco.tela().equals("TelaEspantalho"));
	}

	private void apontar(String lugar, int i) {
		final double[] onde = palco.noCliente(mc -> {
			final double[] b = ((TelaEspantalho) mc.screen).testeLugar(lugar, i);
			final double k = mc.getWindow().getGuiScale();
			return new double[] { b[0] * k, b[1] * k };
		});
		palco.contexto.getInput().setCursorPos(onde[0], onde[1]);
		palco.esperar(3);
	}

	private void tocar(String lugar, int i) {
		apontar(lugar, i);
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(3);
	}

	private void fechar() {
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private EspantalhoMemoria memoria(ServerPlayer p) {
		return (EspantalhoMemoria) p.level().getBlockEntity(ONDE);
	}

	/** O que está guardado no bloco, como vai para o disco. */
	private CompoundTag guardado() {
		return palco.noServidor(p -> memoria(p).saveWithoutMetadata(p.level().registryAccess()));
	}

	private List<String> trio() {
		final List<String> l = new ArrayList<>();
		for (var t : guardado().getListOrEmpty("trio"))
			l.add(((CompoundTag) t).getStringOr("especie", "") + ":" + ((CompoundTag) t).getCompoundOrEmpty("individuo").getIntOr("nivel", 0));
		return l;
	}

	private boolean papel() {
		return palco.noServidor(p -> p.level().getBlockState(ONDE).getValue(EspantalhoBlock.BILHETE) && p.level().getBlockState(ONDE.above()).getValue(EspantalhoBlock.BILHETE));
	}

	/** Soma de toda a XP e Têmpera do Bando. */
	private long forca() {
		return palco.noServidor(p -> EquipeTreinador.de(p).todos().stream()
				.mapToLong(g -> g.individuo().nivel() * 1_000_000L + g.individuo().xp() + Arrays.stream(Atributo.values()).mapToInt(a -> g.individuo().tempera(a)).sum()).sum());
	}

	private long tempera() {
		return palco.noServidor(p -> EquipeTreinador.de(p).todos().stream().mapToLong(g -> Arrays.stream(Atributo.values()).mapToInt(a -> g.individuo().tempera(a)).sum()).sum());
	}

	private void sairDaCena() {
		palco.esperarAte(400, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p)));
		EscadaCena.livre(palco);
		palco.comando("tp @p 0.5 -60 0.5 0 5");
		palco.esperar(5);
	}

	private void deOutraPessoa(boolean dela) {
		palco.fazerNoServidor(p -> Espantalhos.testeDono(p, ONDE, dela ? BIA : p.getUUID(), dela ? "Bia" : p.getGameProfile().name()));
		palco.esperar(3);
	}

	private void escolherTres() {
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Espantalhos.Escolher(ONDE, meus.subList(0, 3))));
		palco.esperar(5);
	}

	// ---------------------------------------------------------------- o dono

	private void donoEscolhe() {
		palco.conferir(clicar(), "o dono clica e a tela abre");
		palco.esperar(5);
		palco.foto("dono_vazio");
		tocar("galeto", 6); // do Plantel
		tocar("galeto", 0);
		tocar("galeto", 3);
		palco.foto("dono_escolhendo");
		tocar("botao", 0);
		palco.esperar(5);
		palco.conferirIgual(List.of("pirococo:14", "taturico:12", "vagalo:9"), trio(), "a cópia guarda os três, na ordem, do Bando e do Plantel");
		palco.foto("dono_guardou");
		palco.conferirIgual("nome 14", palco.noCliente(mc -> mc.level.getBlockEntity(ONDE) instanceof EspantalhoMemoria e
				? (e.nome().equals(mc.player.getGameProfile().name()) ? "nome " : "outro ") + e.nivel() : "nada"), "a placa sabe o dono e o nível");
		palco.conferirIgual(7, palco.noServidor(p -> EquipeTreinador.de(p).total()), "os galetos continuam com o dono");
		fechar();

		// o retrato é daquele momento
		palco.fazerNoServidor(p -> {
			EquipeTreinador.de(p).achar(meus.get(0)).individuo().definirNivel(20);
			EquipeTreinador.gravar(p, EquipeTreinador.de(p).copia());
		});
		palco.conferirIgual("taturico:12", trio().get(1), "o galeto do dono cresceu; a cópia não");
		clicar();
		palco.esperar(3);
		apontar("vaga", 1);
		palco.foto("dono_cresceu");
		tocar("botao", 0);
		palco.esperar(4);
		palco.conferirIgual("taturico:20", trio().get(1), "Atualizar refaz o retrato");

		// treino de graça
		final long antes = forca();
		tocar("botao", 1);
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaRinha")), "Treinar abre a Rinha");
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.suaVez(palco);
		palco.foto("arena");
		LutaDeTeste.ateOFim(palco, true);
		palco.esperar(3);
		palco.conferirIgual(antes, forca(), "treinar contra o próprio espantalho não dá XP nem Têmpera");
		palco.conferir(!papel(), "nem deixa bilhete");
		sairDaCena();
	}

	// ---------------------------------------------------------------- quem passa

	private boolean aceitar() {
		if (!clicar())
			return false;
		tocar("botao", 0);
		return palco.esperarAte(60, () -> palco.tela().equals("TelaRinha"));
	}

	private void acabar(EventosRinha.Fim fim) {
		palco.esperar(5);
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, fim));
		sairDaCena();
	}

	private void visitaEBilhetes() {
		palco.comando("time set 1000");
		deOutraPessoa(true);
		palco.conferir(!clicar() && PlumasCena.leu(palco, "espantalho.vazio", "Bia") > 0, "sem galetos, o espantalho não luta e o jogo diz");
		deOutraPessoa(false);
		escolherTres();
		deOutraPessoa(true);
		palco.conferir(clicar(), "quem passa clica e vê o desafio, com a dona fora");
		palco.esperar(5);
		palco.foto("visita_vale");
		tocar("botao", 1);
		palco.conferirIgual("nenhuma", palco.tela(), "Agora não fecha a tela");

		final long antes = forca(), temperaAntes = tempera();
		palco.conferir(aceitar(), "aceitar abre a Rinha");
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.ateOFim(palco, false);
		palco.esperar(3);
		palco.conferir(!palco.tela().equals("TelaRinha"), "perde de verdade");
		palco.conferirIgual(antes, forca(), "perder não dá nada");
		sairDaCena();
		palco.conferir(papel(), "o papel aparece no chapéu, nas duas metades");
		palco.conferir(aceitar(), "tenta de novo");
		acabar(EventosRinha.Fim.FUGA);
		palco.conferir(aceitar(), "e de novo");
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.ateOFim(palco, true);
		palco.esperar(3);
		final long depois = forca();
		palco.conferir(tempera() > temperaAntes, "a primeira vitória do dia dá Têmpera: " + (tempera() - temperaAntes));
		palco.conferir(depois - tempera() > antes - temperaAntes, "e XP");
		sairDaCena();
		clicar();
		palco.esperar(5);
		palco.foto("visita_esporte");
		tocar("botao", 0);
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaRinha")), "a segunda também se luta");
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.ateOFim(palco, true);
		palco.esperar(3);
		palco.conferirIgual(depois, forca(), "mas é por esporte: nem XP nem Têmpera");
		sairDaCena();

		// a dona quebra o espantalho e põe outro no mesmo dia: a vitória de hoje já foi paga
		final CompoundTag esteAqui = guardado();
		palco.fazerNoServidor(p -> {
			p.level().destroyBlock(ONDE, false);
			EscadaCena.porNaMao(p, EspantalhoBlock.ESPANTALHO, ONDE);
		});
		palco.esperar(3);
		escolherTres();
		deOutraPessoa(true);
		palco.conferir(!palco.noServidor(p -> memoria(p).vale(p)), "outro espantalho da mesma dona não paga a vitória de hoje de novo");
		palco.fazerNoServidor(p -> Espantalhos.testeDono(p, ONDE, new UUID(8, 8), "Zeca"));
		palco.conferir(palco.noServidor(p -> memoria(p).vale(p)), "o de outro dono, sim");
		palco.fazerNoServidor(p -> memoria(p).loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, p.level().registryAccess(), esteAqui)));

		// no outro dia vale de novo
		palco.comando("time add 24000");
		palco.esperar(2);
		palco.conferir(clicar(), "abre no outro dia");
		tocar("botao", 0);
		palco.esperarAte(60, () -> palco.tela().equals("TelaRinha"));
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.ateOFim(palco, true);
		palco.esperar(3);
		palco.conferir(forca() > depois, "no dia seguinte a vitória vale outra vez");
		sairDaCena();

		// uma Rinha por esporte que termina no dia seguinte não gasta o prêmio dele
		clicar();
		tocar("botao", 0);
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaRinha")), "mais uma, por esporte");
		palco.comando("time add 24000");
		palco.esperar(2);
		acabar(EventosRinha.Fim.VITORIA);
		palco.conferir(palco.noServidor(p -> memoria(p).vale(p)), "o dia virou no meio da Rinha: a primeira vitória de hoje ainda vale");

		palco.conferirIgual(2, guardado().getListOrEmpty("bilhetes").size(), "dois dias, dois papéis");
		palco.log("papéis: " + guardado().getListOrEmpty("bilhetes"));
		palco.comando("tp @p 0.5 -60 0.8 0 -5");
		palco.esperar(3);
		palco.foto("papel_no_chapeu");
		palco.comando("tp @p 0.5 -60 0.5 0 5");
		palco.esperar(5);
		deOutraPessoa(false);
		palco.conferir(clicar(), "a dona volta e abre");
		palco.esperar(5);
		palco.foto("bilhetes");
		palco.conferir(!papel(), "leu, o papel sai do chapéu");
		fechar();
	}

	// ---------------------------------------------------------------- o que não pode

	private void casosRuins() {
		escolherTres();
		deOutraPessoa(true);
		final List<String> antes = trio();
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Espantalhos.Escolher(ONDE, List.of(meus.get(4)))));
		palco.esperar(4);
		palco.conferirIgual(antes, trio(), "quem não é o dono não muda o trio");
		deOutraPessoa(false);
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Espantalhos.Escolher(ONDE, List.of(new UUID(9, 9)))));
		palco.esperar(4);
		palco.conferirIgual(antes, trio(), "galeto que não é seu não entra");
		palco.comando("tp @p 0.5 -60 -15 0 5");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Espantalhos.Lutar(ONDE)));
		palco.esperar(4);
		palco.conferir(!palco.noServidor(GerenciadorRinhas::emRinha), "de longe não luta");
		palco.comando("tp @p 0.5 -60 0.5 0 5");
		palco.esperar(3);

		// dados estranhos: espécie que saiu do jogo, galeto quebrado, papel sem sentido
		final CompoundTag t = guardado();
		final ListTag trio = t.getListOrEmpty("trio");
		((CompoundTag) trio.get(0)).putString("especie", "galeto_de_antes");
		((CompoundTag) trio.get(1)).remove("individuo");
		t.getListOrEmpty("bilhetes").add(new CompoundTag());
		palco.fazerNoServidor(p -> memoria(p).loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, p.level().registryAccess(), t)));
		palco.conferir(clicar(), "a tela abre com dados estranhos");
		palco.esperar(3);
		palco.foto("dados_estranhos");
		tocar("botao", 1);
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaRinha")), "luta só quem ainda existe");
		palco.conferirIgual(1, palco.noServidor(p -> memoria(p).nivel() == 10 ? 1 : memoria(p).nivel()), "a placa mostra o nível de quem sobrou");

		// quebraram no meio da Rinha
		palco.fazerNoServidor(p -> p.level().destroyBlock(ONDE, false));
		acabar(EventosRinha.Fim.VITORIA);
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(ONDE.above()).isAir()), "quebrado no meio da Rinha, ele some inteiro e nada trava");
		palco.conferirIgual("nenhuma", palco.tela(), "e o jogador está solto");

		// guardar e abrir o mundo: o que está no bloco volta igual
		palco.fazerNoServidor(p -> EscadaCena.porNaMao(p, EspantalhoBlock.ESPANTALHO, ONDE));
		palco.esperar(3);
		escolherTres();
		palco.fazerNoServidor(p -> Espantalhos.testeVisitas(p, ONDE));
		final CompoundTag salvo = guardado();
		palco.conferir(!salvo.getListOrEmpty("bilhetes").isEmpty() && !salvo.getListOrEmpty("fregueses").isEmpty(), "com bilhetes e fregueses para guardar");
		palco.fazerNoServidor(p -> {
			p.level().destroyBlock(ONDE, false);
			EscadaCena.porNaMao(p, EspantalhoBlock.ESPANTALHO, ONDE); // um espantalho novo, vazio
		});
		palco.conferir(!salvo.equals(guardado()), "o novo começa vazio");
		palco.fazerNoServidor(p -> memoria(p).loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, p.level().registryAccess(), salvo.copy())));
		palco.conferirIgual(salvo, guardado(), "gravar e ler dá na mesma");
	}

	// ---------------------------------------------------------------- as telas e a placa

	private void telas() {
		escolherTres();
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < 16; i++)
				EquipeTreinador.gravar(p, EquipeTreinador.de(p).comCapturado(Palco.galeto(List.of("frankoco", "cabacoco", "sirenoco", "wukoco", "cocorion").get(i % 5) + ":" + (15 + i), p.getRandom())));
			Espantalhos.testeVisitas(p, ONDE);
		});
		palco.esperar(3);
		final String antes = palco.noCliente(mc -> mc.options.languageCode);
		for (String lingua : List.of("pt_br", "en_us"))
			for (int[] t : new int[][] { { 854, 480 }, { 1920, 1080 } }) {
				palco.lingua(lingua);
				palco.contexto.getInput().resizeWindow(t[0], t[1]);
				palco.esperar(3);
				final String fim = lingua + "_" + t[0];
				palco.conferir(clicar(), "abre em " + fim);
				tocar("aba", 0);
				palco.foto("dono_" + fim);
				apontar("botao", 0);
				palco.foto("dono_dica_" + fim);
				tocar("aba", 1);
				palco.foto("bilhetes_" + fim);
				fechar();
				deOutraPessoa(true);
				clicar();
				palco.esperar(4);
				palco.foto("visita_" + fim);
				fechar();
				deOutraPessoa(false);
			}
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.lingua(antes);
	}

	private void placa() {
		escolherTres();
		for (String nome : List.of("Zé", "Bia", "MariaBonita", "Bia_do_Terreiro9")) {
			palco.fazerNoServidor(p -> Espantalhos.testeDono(p, ONDE, BIA, nome));
			palco.esperar(4);
			palco.foto("placa_" + nome.length());
		}
		palco.comando("tp @p -3 -60 -4 -30 5");
		palco.esperar(4);
		palco.foto("placa_de_longe");
		palco.comando("time set 18000");
		palco.comando("tp @p 0.5 -60 0.5 0 5");
		palco.esperar(4);
		palco.foto("placa_de_noite");
	}
}
