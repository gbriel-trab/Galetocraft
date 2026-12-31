package br.galetocraft.teste.cena;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.Cisma;
import br.galetocraft.captura.ContaDaPena;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.NomeDeGuerra;
import br.galetocraft.captura.PenaEspecial;
import br.galetocraft.captura.Tentativas.Momento;
import br.galetocraft.client.captura.FeixeDaPena;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.Facanha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.teste.mixin.GuiAcesso;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A captura com a Pena: o momento (feixe, batidas, resultado), as três tentativas e a cisma, cada pena especial na hora certa e
 * na errada, a última Pena depois da Rinha, a Lenda, dois jogadores no mesmo galeto, a tentativa que se desfaz, o muro e a
 * rédea, a Pena no meio da Rinha e o nível dela. GALETO_CAPTURA=momento,cisma... roda só algumas partes.
 */
public final class CapturaCena implements CenaNoJogo {
	private static final String SO = System.getenv().getOrDefault("GALETO_CAPTURA", "");
	/** GALETO_FILME=1: foto em todos os ticks, para montar o momento em movimento. */
	private static final boolean FILME = System.getenv("GALETO_FILME") != null;
	/** A chance da última tentativa que dependeu da sorte. */
	private static volatile int chance;
	private final java.util.Set<PenaEspecial> fotografadas = java.util.EnumSet.noneOf(PenaEspecial.class);
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		parte("momento", this::momento);
		parte("cisma", this::cisma);
		parte("especiais", this::especiais);
		parte("ultima", this::ultima);
		parte("lenda", this::lenda);
		parte("dois", this::dois);
		parte("desfaz", this::desfaz);
		parte("muro", this::muroERedea);
		parte("rinha", this::rinha);
		parte("nivel", this::nivel);
		parte("dicas", this::dicas);
		if (SO.equals("vezes"))
			parte("vezes", this::vezes);
		palco.limpar();
	}

	private void parte(String nome, Runnable cenas) {
		if (!SO.isEmpty() && !List.of(SO.split(",")).contains(nome))
			return;
		palco.limpar();
		Olhar.deDentro(palco);
		cenas.run();
		PenaNoPalco.sorte(palco, null);
	}

	// ---------------------------------------------------------------- ajudas

	private void naMao(ItemStack pilha) {
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.setItemInHand(InteractionHand.MAIN_HAND, pilha.copy());
		});
		palco.esperar(2);
	}

	private void naMao(Item item) {
		naMao(new ItemStack(item));
	}

	private void naMao(PenaEspecial pena, int quantas) {
		naMao(new ItemStack(pena.item(), quantas));
	}

	/** Do zero: só este bando, nada mais no álbum e a Pena no nível 1. */
	private void comeco(String... bando) {
		palco.bando(bando);
		palco.fazerNoServidor(p -> {
			p.removeAttached(PenaDoJogador.TIPO);
			p.removeAttached(Descobertas.TIPO);
			Descobertas.sincronizarBando(p);
		});
	}

	private int quantas() {
		return palco.noServidor(p -> p.getMainHandItem().getCount());
	}

	/** Um galeto do mato na frente do jogador, já na mira. */
	private UUID aparece(String quem) {
		final UUID g = RinhaNoPalco.indomado(palco, quem, 0.5, 5.5);
		RinhaNoPalco.mirar(palco, g, 4);
		return g;
	}

	private GaloEntity achar(ServerPlayer p, UUID g) {
		return RinhaNoPalco.achar(p, g);
	}

	/** O que o cliente está mostrando deste galeto agora. */
	private Momento mostra(UUID id) {
		return palco.noCliente(mc -> mc.level.getEntity(id) instanceof GaloEntity g ? FeixeDaPena.momento(g) : null);
	}

	/** A frase em cima da barra. */
	private void conferirAviso(String chave, Object... args) {
		palco.esperar(2);
		palco.conferirIgual(Textos.t(chave, args).getString(), palco.noCliente(mc -> {
			final Component c = ((GuiAcesso) mc.gui).galetocraft$aviso();
			return c == null ? "" : c.getString();
		}), "a frase na tela");
	}

	/** Usa a Pena da mão neste galeto, escapa ou pega como a cena manda, e guarda a chance que ela tinha. */
	private boolean usar(UUID g, boolean pega) {
		chance = -1;
		palco.fazerNoServidor(p -> CapturaPena.sorteDoTeste = c -> {
			chance = c;
			return pega;
		});
		final boolean comecou = palco.noServidor(p -> PenaNoPalco.tentar(p, achar(p, g)));
		if (comecou) {
			// a primeira vez de cada especial sai na foto: o brilho tem de cair em cima da pedra dela
			final PenaEspecial pena = palco.noServidor(p -> PenaEspecial.de(p.getMainHandItem()));
			if (pena != null && fotografadas.add(pena) && palco.esperarAte(20, () -> mostra(g) == Momento.PRENDEU))
				quadros("pena_" + pena.name().toLowerCase(java.util.Locale.ROOT), 15);
			PenaNoPalco.resultado(palco);
		}
		palco.fazerNoServidor(p -> CapturaPena.sorteDoTeste = null);
		return comecou;
	}

	private int noBando(String especie) {
		return palco.noServidor(p -> (int) todos(p).stream().filter(g -> g.especie().equals(especie)).count());
	}

	private static List<Guardado> todos(ServerPlayer p) {
		final List<Guardado> l = new ArrayList<>(EquipeTreinador.de(p).equipe());
		l.addAll(EquipeTreinador.de(p).reservas());
		return l;
	}

	// ---------------------------------------------------------------- o momento, para olhar

	private void momento() {
		naMao(ModItens.PENA_CAPTURA);
		filme("1_dentro", "cocorak:5", true);
		filme("1_dentro_escapa", "salambrasa:5", false);
		Olhar.deFora(palco, -62, -10, 4);
		filme("2_fora", "cocorion:5", true);
		filme("2_fora_escapa", "carangoco:5", false);
		palco.comando("time set midnight");
		filme("3_noite", "cocorvolt:5", true);
	}

	/** Uma tentativa inteira, com fotos do feixe chegando, de cada batida da pedra e do resultado. */
	private void filme(String nome, String quem, boolean pega) {
		palco.semNinguem();
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		final UUID g = aparece(quem);
		PenaNoPalco.sorte(palco, pega);
		palco.fazerNoCliente(mc -> mc.gui.getChat().clearMessages(true));
		palco.conferir(palco.noServidor(p -> PenaNoPalco.tentar(p, achar(p, g))), nome + ": o feixe prende");
		palco.conferir(palco.esperarAte(20, () -> mostra(g) == Momento.PRENDEU), nome + ": o cliente mostra o feixe");
		if (FILME) {
			seguido(nome + "_prende", 60, () -> mostra(g) == Momento.PRENDEU);
			seguido(nome + (pega ? "_pegou" : "_escapou"), 30, () -> true);
			return;
		}
		final Vec3 onde = palco.noServidor(p -> achar(p, g).position());
		quadros(nome + "_prende", 2, 6, 15, 24);
		palco.conferirIgual(onde, palco.noServidor(p -> achar(p, g).position()), nome + ": preso, ele não sai do lugar");
		palco.conferir(palco.esperarAte(40, () -> mostra(g) != Momento.PRENDEU), nome + ": sai o resultado");
		quadros(nome + (pega ? "_pegou" : "_escapou"), 1, 4, 7, 9, 12, 16);
		palco.conferirIgual(pega, palco.noServidor(p -> achar(p, g) == null), nome + ": " + (pega ? "ele foi com o jogador" : "ele ficou no mato"));
	}

	/** Fotos nestes ticks, contados de agora. Tirar uma foto já gasta um tick, ou mais: quem conta é o relógio do jogador. */
	private void quadros(String nome, int... quando) {
		final int de = tique();
		for (int t : quando) {
			palco.esperar(Math.max(0, de + t - tique()));
			quadro(nome, t);
		}
	}

	/** O filme: uma foto atrás da outra enquanto isto vale. */
	private void seguido(String nome, int ate, BooleanSupplier enquanto) {
		final int de = tique();
		for (int t = 0; t <= ate && enquanto.getAsBoolean(); t = tique() - de)
			quadro(nome, t);
	}

	private void quadro(String nome, int t) {
		palco.foto(nome + "_" + (t < 10 ? "0" : "") + t);
	}

	private int tique() {
		return palco.noCliente(mc -> mc.player.tickCount);
	}

	// ---------------------------------------------------------------- três erros e a cisma

	private void cisma() {
		comeco("cocorak:10");
		naMao(ModItens.PENA_CAPTURA);
		final UUID g = aparece("taturico:5");
		final int[] soma = { 50, 60, 70 };
		for (int i = 1; i <= 3; i++) {
			RinhaNoPalco.mirar(palco, g, 4);
			palco.conferir(usar(g, false), "tentativa " + i + ": a Pena tenta");
			palco.conferirIgual(soma[i - 1], chance, "a chance sobe 10 a cada erro");
			if (i == 1)
				conferirAviso("captura.escapou", 2);
			else
				conferirAviso(i == 2 ? "captura.escapou.uma" : "captura.cismou");
			palco.conferir(palco.noServidor(p -> achar(p, g).isAssustado()), "ele foge assustado");
			palco.conferirIgual(i, palco.noServidor(p -> Cisma.gastas(achar(p, g), p)), "tentativas gastas");
		}
		palco.conferir(palco.noServidor(p -> Cisma.cismado(achar(p, g), p)), "no terceiro erro ele cisma");
		palco.conferir(palco.noCliente(mc -> Cisma.cismado((GaloEntity) mc.level.getEntity(g), mc.player)), "e o cliente sabe");
		palco.conferir(palco.noServidor(p -> Cisma.cismado(salvoELido(p, achar(p, g)), p)), "a cisma é salva com ele: sair e voltar não zera");
		palco.esperarAte(200, () -> palco.noServidor(p -> !achar(p, g).isAssustado() && achar(p, g).onGround()));
		RinhaNoPalco.mirar(palco, g, 4);
		palco.conferir(palco.esperarAte(80, () -> palco.noServidor(p -> deCostas(p, achar(p, g)))), "cismado, ele vira as costas");
		RinhaNoPalco.mirar(palco, g, 4);
		palco.esperar(30);
		palco.foto("4_cismado");
		Ponteiro.emIngles(palco, x -> {
			RinhaNoPalco.mirar(palco, g, 4);
			palco.esperar(6);
			palco.foto("4_cismado_en");
		});
		palco.conferir(!usar(g, true), "a Pena nem tenta");
		conferirAviso("captura.cismado");
		naMao(PenaEspecial.MESTRA, 1);
		palco.conferir(!usar(g, true), "nem a Pena Mestra");
		palco.conferirIgual(1, quantas(), "e ela não se gasta");
		palco.conferir(palco.noServidor(p -> achar(p, g).desafiavel() && achar(p, g).papel() == Papel.MATO), "a Rinha continua valendo, e ele continua do mato");

		palco.comando("time add 24000");
		palco.conferir(palco.esperarAte(130, () -> palco.noServidor(p -> !Cisma.cismado(achar(p, g), p))), "no outro dia passou");
		palco.conferir(palco.noServidor(p -> Cisma.escapou(achar(p, g), p)), "mas ele lembra que já escapou");
		naMao(ModItens.PENA_CAPTURA);
		RinhaNoPalco.mirar(palco, g, 4);
		palco.conferir(usar(g, true), "e a Pena tenta de novo");
		palco.conferirIgual(50, chance, "com a chance do começo");
		palco.conferirIgual(1, noBando("taturico"), "e ele vem");
	}

	/** Este galeto depois de gravado com o mundo e lido de novo. */
	private static GaloEntity salvoELido(ServerPlayer p, GaloEntity g) {
		final TagValueOutput saida = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, p.registryAccess());
		g.saveWithoutId(saida);
		final GaloEntity outro = (GaloEntity) g.getType().create(p.level(), EntitySpawnReason.LOAD);
		outro.load(TagValueInput.create(ProblemReporter.DISCARDING, p.registryAccess(), saida.buildResult()));
		return outro;
	}

	private static boolean deCostas(ServerPlayer p, GaloEntity g) {
		final Vec3 ate = p.position().subtract(g.position()).multiply(1, 0, 1).normalize();
		return Vec3.directionFromRotation(0, g.yBodyRot).dot(ate) < -0.6;
	}

	// ---------------------------------------------------------------- as onze especiais

	private void especiais() {
		comeco("cocorak:10");
		certaEErrada(PenaEspecial.SERENO, "taturico:5", "time set midnight", "taturico:5", "time set noon");
		palco.comando("time set noon");
		certaEErrada(PenaEspecial.MOLHADA, "taturico:5", "weather rain", "taturico:5", "weather clear");
		palco.comando("weather clear");
		palco.comando("fill -1 -61 3 2 -61 8 water");
		umaCerta(PenaEspecial.MOLHADA, "axococo:5", "na água");
		palco.comando("fill -1 -61 3 2 -61 8 grass_block");
		certaEErrada(PenaEspecial.CHUMBO, "carangoco:5", null, "taturico:5", null);
		certaEErrada(PenaEspecial.VENTO, "vagalo:5", null, "carangoco:5", null);
		certaEErrada(PenaEspecial.PINTADA, "taturico:5", null, "vagalo:5", null);
		toca();

		// Figurinha: só espécie que já está no álbum
		palco.semNinguem();
		comeco("cocorak:10");
		naMao(PenaEspecial.FIGURINHA, 2);
		recusada(aparece("carangoco:5"), PenaEspecial.FIGURINHA);
		naMao(ModItens.PENA_CAPTURA);
		palco.semNinguem();
		usar(aparece("carangoco:5"), true);
		palco.semNinguem();
		naMao(PenaEspecial.FIGURINHA, 2);
		palco.conferir(usar(aparece("carangoco:5"), true), "figurinha: tenta em espécie repetida");
		palco.conferirIgual(80, chance, "50 mais 30");

		// Teimosa: só depois de ele escapar uma vez
		palco.semNinguem();
		comeco("cocorak:10");
		naMao(PenaEspecial.TEIMOSA, 2);
		final UUID teimoso = aparece("taturico:5");
		recusada(teimoso, PenaEspecial.TEIMOSA);
		naMao(ModItens.PENA_CAPTURA);
		usar(teimoso, false);
		naMao(PenaEspecial.TEIMOSA, 2);
		RinhaNoPalco.mirar(palco, teimoso, 4);
		palco.conferir(usar(teimoso, false), "teimosa: tenta em quem já escapou");
		palco.conferirIgual(90, chance, "50, mais 10 do erro, mais 30 dela");
		palco.conferirIgual(2, quantas(), "errou: a pena especial não se gasta");
		RinhaNoPalco.mirar(palco, teimoso, 4);
		palco.conferir(usar(teimoso, true), "teimosa: tenta de novo");
		palco.conferirIgual(1, quantas(), "pegou: gasta uma");

		// de Primeira: +50, só na primeira; errou, ele cisma na hora
		naMao(PenaEspecial.PRIMEIRA, 2);
		palco.semNinguem();
		final UUID primeira = aparece("taturico:5");
		palco.conferir(usar(primeira, false), "de primeira: tenta");
		palco.conferirIgual(90, chance, "50 mais 50, no teto de 90");
		conferirAviso("captura.cismou");
		palco.conferir(palco.noServidor(p -> Cisma.cismado(achar(p, primeira), p)), "errou de primeira: ele cisma na hora");
		palco.semNinguem();
		naMao(ModItens.PENA_CAPTURA);
		final UUID segunda = aparece("taturico:5");
		usar(segunda, false);
		naMao(PenaEspecial.PRIMEIRA, 2);
		RinhaNoPalco.mirar(palco, segunda, 4);
		recusada(segunda, PenaEspecial.PRIMEIRA);

		// Cafuné: não ajuda a pegar, mas ele chega com 20 de Têmpera no melhor atributo
		palco.semNinguem();
		naMao(PenaEspecial.CAFUNE, 2);
		final UUID cafune = aparece("espinhoco:5");
		palco.conferir(usar(cafune, true), "cafuné: tenta");
		palco.conferirIgual(50, chance, "sem somar nada");
		final Atributo melhor = DadosGaletocraft.get().especie("espinhoco").maiorAtributo();
		palco.conferirIgual(ContaDaPena.CAFUNE, palco.noServidor(p -> todos(p).stream().filter(g -> g.especie().equals("espinhoco")).findFirst().orElseThrow().individuo().tempera(melhor)),
				"ele chega com Têmpera em " + melhor);
		palco.conferirIgual(1, quantas(), "e a pena se gasta");

		// Mestra: certa
		palco.semNinguem();
		naMao(PenaEspecial.MESTRA, 2);
		final UUID mestra = aparece("frankoco:60");
		palco.conferir(usar(mestra, false), "mestra: tenta até em quem é forte demais");
		palco.conferirIgual(-1, chance, "a sorte nem é perguntada");
		palco.conferirIgual(1, noBando("frankoco"), "ele vem com certeza");
		palco.conferirIgual(1, quantas(), "e ela se gasta");
	}

	private void toca() {
		palco.semNinguem();
		palco.comando("fill -8 -60 -4 8 -54 12 stone");
		palco.comando("fill -6 -60 -2 6 -57 10 air");
		palco.esperar(20);
		umaCerta(PenaEspecial.TOCA, "taturico:5", "debaixo da pedra");
		palco.comando("fill -8 -56 -4 8 -54 12 oak_planks");
		palco.esperar(20);
		palco.semNinguem();
		naMao(PenaEspecial.TOCA, 2);
		recusada(aparece("taturico:5"), PenaEspecial.TOCA);
		palco.comando("fill -8 -60 -4 8 -54 12 air");
		palco.semNinguem();
		recusada(aparece("taturico:5"), PenaEspecial.TOCA);
	}

	private void certaEErrada(PenaEspecial pena, String certo, String prepara, String errado, String estraga) {
		if (estraga != null)
			palco.comando(estraga);
		palco.semNinguem();
		naMao(pena, 2);
		palco.esperar(30);
		recusada(aparece(errado), pena);
		if (prepara != null)
			palco.comando(prepara);
		palco.esperar(30);
		umaCerta(pena, certo, "na hora certa");
	}

	private void umaCerta(PenaEspecial pena, String quem, String quando) {
		palco.semNinguem();
		comeco("cocorak:10");
		naMao(pena, 2);
		final UUID g = aparece(quem);
		palco.conferir(usar(g, true), pena + " " + quando + ": tenta");
		palco.conferirIgual(80, chance, pena + ": 50 mais 30");
		palco.conferirIgual(1, quantas(), pena + ": pegou, gasta uma");
	}

	/** Na hora errada ela diz por que, não tenta, não se gasta e não conta tentativa. */
	private void recusada(UUID g, PenaEspecial pena) {
		final int antes = palco.noServidor(p -> Cisma.gastas(achar(p, g), p));
		palco.conferir(!usar(g, true), pena + " na hora errada: nem tenta");
		conferirAviso("captura.nao_serve." + pena.name().toLowerCase(java.util.Locale.ROOT));
		palco.conferirIgual(2, quantas(), pena + ": não se gasta");
		palco.conferirIgual(antes, palco.noServidor(p -> Cisma.gastas(achar(p, g), p)), pena + ": não conta tentativa");
	}

	// ---------------------------------------------------------------- a última Pena

	/** Quantos pontos da metade de cima da tela têm a cor do letreiro. */
	private static int douradas(BufferedImage foto) {
		int n = 0;
		for (int y = 0; y < foto.getHeight() / 2; y++)
			for (int x = 0; x < foto.getWidth(); x++) {
				final int c = foto.getRGB(x, y);
				if ((c >> 16 & 255) > 240 && Math.abs((c >> 8 & 255) - 170) < 14 && (c & 255) < 20)
					n++;
			}
		return n;
	}

	/** Uma Rinha atrás da outra, com o de antes já fora do mundo: toda vez ela abre, e toda vez ele vence. */
	private void vezes() {
		comeco("cocorion:40");
		naMao(ModItens.PENA_CAPTURA);
		for (int i = 1; i <= 14; i++) {
			palco.semNinguem();
			final UUID g = aparece(i % 2 == 0 ? "renacoco:70" : "taturico:5");
			palco.conferir(RinhaNoPalco.vencer(palco, g), "vez " + i + ": venceu");
			palco.conferir(palco.esperarAte(100, () -> mostra(g) == Momento.TONTO), "vez " + i + ": ele fica tonto");
			palco.esperar(i * 13 % 40);
		}
	}

	private void ultima() {
		comeco("cocorion:40");
		naMao(ModItens.PENA_CAPTURA);
		// cismado, vencido e tonto: a última Pena vale assim mesmo, com 40 a mais
		final UUID g = aparece("taturico:5");
		for (int i = 0; i < 3; i++) {
			RinhaNoPalco.mirar(palco, g, 4);
			usar(g, false);
		}
		palco.esperarAte(200, () -> palco.noServidor(p -> !achar(p, g).isAssustado()));
		palco.conferir(RinhaNoPalco.vencer(palco, g), "venceu a Rinha contra o cismado");
		palco.conferir(palco.esperarAte(100, () -> mostra(g) == Momento.TONTO), "ele fica tonto, e a tela mostra");
		palco.conferirIgual(Papel.TONTO, palco.noServidor(p -> achar(p, g).papel()), "no chão, vendo estrelas");
		RinhaNoPalco.mirar(palco, g, 3);
		conferirAviso("captura.ultima_pena");
		palco.foto("5_ultima_pena");
		// a conversa cheia cobre o rodapé: a frase tem de se ler também em cima dele
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < 6; i++)
				p.sendSystemMessage(Component.literal("Uma linha bem comprida de conversa, dessas que chegam depois de uma vitória, número " + i));
		});
		palco.esperar(5);
		final int letras = douradas(MapaCena.ler(palco.contexto.takeScreenshot("captura_5_ultima_pena_conversa")));
		palco.conferir(letras > 80, "com a conversa cheia, \"Última pena!\" se lê em cima dele (" + letras + " pontos)");
		Olhar.deFora(palco, 70, -10, 5);
		palco.foto("5_ultima_pena_fora");
		Olhar.deDentro(palco);
		palco.conferir(usar(g, true), "a última Pena tenta");
		palco.conferirIgual(90, chance, "50, mais 30 dos erros, mais 40 da última Pena, no teto");
		palco.conferirIgual(1, noBando("taturico"), "e ele vem");

		// errou a última: ele vai embora
		palco.semNinguem();
		final UUID vai = aparece("taturico:5");
		palco.conferir(RinhaNoPalco.vencer(palco, vai), "venceu outra");
		palco.esperarAte(100, () -> mostra(vai) == Momento.TONTO);
		RinhaNoPalco.mirar(palco, vai, 3);
		palco.conferir(usar(vai, false), "a última Pena tenta");
		palco.conferirIgual(90, chance, "50 mais 40");
		conferirAviso("captura.escapou.tonto");
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> achar(p, vai) == null || achar(p, vai).papel() == Papel.DESPEDIDA)), "errou: ele vai embora");

		// ninguém usou: o tempo passa e ele vai embora sozinho
		palco.semNinguem();
		final UUID cansa = aparece("taturico:5");
		palco.conferir(RinhaNoPalco.vencer(palco, cansa), "venceu mais uma");
		palco.esperarAte(100, () -> mostra(cansa) == Momento.TONTO);
		palco.conferir(!palco.esperarAte(ContaDaPena.TONTO - 60, () -> palco.noServidor(p -> achar(p, cansa) == null || achar(p, cansa).papel() != Papel.TONTO)), "ele espera quase 8 segundos");
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> achar(p, cansa) == null || achar(p, cansa).papel() == Papel.DESPEDIDA)), "e depois vai embora");
		palco.conferir(palco.esperarAte(20, () -> mostra(cansa) == null), "a marca sai da tela");

		// trinta níveis acima do Bando: nem tonto ele vem, e não adianta mandar cansar quem já caiu
		palco.semNinguem();
		final UUID forte = aparece("renacoco:100"); // a própria vitória faz o Bando subir vários níveis: a distância tem de sobrar
		palco.conferir(RinhaNoPalco.vencer(palco, forte), "venceu um Encantado bem mais forte");
		palco.esperarAte(100, () -> mostra(forte) == Momento.TONTO);
		RinhaNoPalco.mirar(palco, forte, 3);
		palco.conferir(!usar(forte, true), "forte demais até tonto: a Pena não tenta");
		conferirAviso("captura.forte.cansado");

		// outro jogador começa a Rinha dele ali do lado: a última Pena de quem venceu continua valendo
		palco.semNinguem();
		final UUID meu = aparece("taturico:5");
		palco.conferir(RinhaNoPalco.vencer(palco, meu), "venceu a última");
		palco.esperarAte(100, () -> mostra(meu) == Momento.TONTO);
		final UUID doZeca = RinhaNoPalco.indomado(palco, "taturico:5", 8.5, 9.5);
		palco.fazerNoServidor(p -> {
			final ServerPlayer z = Compadre.entrar(p, "Zeca", 8.5, 4.5, "cocorak:10");
			z.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, achar(p, doZeca).getBoundingBox().getCenter());
			GerenciadorRinhas.testeLancar(z);
		});
		palco.esperar(10);
		palco.conferir(palco.noServidor(p -> GerenciadorRinhas.emRinha(Compadre.achar(p, "Zeca"))), "outro jogador começa a Rinha dele a poucos blocos");
		palco.conferirIgual(Papel.TONTO, palco.noServidor(p -> achar(p, meu).papel()), "e o que eu venci continua tonto, à minha espera");
		RinhaNoPalco.mirar(palco, meu, 3);
		palco.conferir(usar(meu, true), "a última Pena tenta");
		palco.conferirIgual(2, noBando("taturico"), "e ele vem");
		palco.fazerNoServidor(p -> {
			GerenciadorRinhas.testeAcabar(Compadre.achar(p, "Zeca"), EventosRinha.Fim.FUGA);
			Compadre.sair(p, "Zeca");
		});
	}

	// ---------------------------------------------------------------- a Lenda

	private void lenda() {
		comeco("cocorion:100");
		naMao(ModItens.PENA_CAPTURA);
		final UUID g = aparece("quetzalcoco:50");
		palco.conferir(!usar(g, true), "Lenda no mato: a Pena nem tenta");
		conferirAviso("captura.lenda");
		naMao(PenaEspecial.MESTRA, 1);
		palco.conferir(!usar(g, true), "nem a Mestra");
		naMao(ModItens.PENA_CAPTURA);
		palco.conferirIgual(1, palco.noServidor(PenaDoJogador::nivel), "com a Pena no nível 1");
		// nesta Rinha a Torcida gritou um nome de guerra: a tábua dele não pode subir na frente da última Pena
		final UUID meu = palco.noServidor(p -> {
			final UUID id = EquipeTreinador.de(p).equipe().get(0).id();
			NomeDeGuerra.vitoria(p, Map.of(id, Facanha.TEIMOSO));
			return id;
		});
		palco.conferir(RinhaNoPalco.vencer(palco, g), "venceu a Lenda");
		palco.conferir(palco.esperarAte(100, () -> mostra(g) == Momento.TONTO), "ela fica tonta");
		RinhaNoPalco.mirar(palco, g, 4);
		palco.foto("6_lenda_tonta");
		palco.esperar(ContaDaPena.TONTO);
		palco.conferirIgual("nenhuma", palco.tela(), "8 segundos depois, a tábua do nome de guerra ainda não subiu");
		palco.conferirIgual(Papel.TONTO, palco.noServidor(p -> achar(p, g).papel()), "e a Lenda continua ali");
		palco.conferir(usar(g, false), "a Pena tenta");
		palco.conferirIgual(-1, chance, "sem sorte nenhuma no meio");
		palco.conferirIgual(1, noBando("quetzalcoco"), "a Lenda vencida vem com certeza");
		palco.conferir(palco.esperarAte(200, () -> palco.tela().equals("TelaNome")), "a cena acabou: agora a tábua sobe");
		palco.fazerNoCliente(mc -> {
			ClientPlayNetworking.send(new NomeDeGuerra.Resposta(meu, NomeDeGuerra.Escolha.RECUSAR.ordinal(), ""));
			mc.setScreen(null);
		});
		palco.esperar(3);
	}

	// ---------------------------------------------------------------- dois jogadores no mesmo galeto

	private void dois() {
		palco.bando("cocorak:10");
		naMao(ModItens.PENA_CAPTURA);
		final UUID g = aparece("taturico:5");
		palco.fazerNoServidor(p -> {
			final ServerPlayer z = Compadre.entrar(p, "Zeca", p.getX() + 1.5, p.getZ(), "cocorak:10");
			z.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItens.PENA_CAPTURA));
			z.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, achar(p, g).getBoundingBox().getCenter());
		});
		palco.esperar(5);
		PenaNoPalco.sorte(palco, false);
		palco.conferir(palco.noServidor(p -> PenaNoPalco.tentar(p, achar(p, g))), "o primeiro puxa");
		palco.conferir(!palco.noServidor(p -> PenaNoPalco.tentar(Compadre.achar(p, "Zeca"), achar(p, g))), "o segundo espera a vez");
		palco.conferir(!palco.noServidor(p -> PenaNoPalco.tentar(p, achar(p, g))), "e o primeiro não puxa duas vezes");
		PenaNoPalco.resultado(palco);
		palco.conferirIgual(List.of(1, 0), palco.noServidor(p -> List.of(Cisma.gastas(achar(p, g), p), Cisma.gastas(achar(p, g), Compadre.achar(p, "Zeca")))), "o erro é só de quem errou");

		// agora é o Zeca, visto de fora
		palco.esperarAte(200, () -> palco.noServidor(p -> !achar(p, g).isAssustado()));
		palco.fazerNoServidor(p -> {
			final GaloEntity x = achar(p, g);
			x.snapTo(0.5, -60, 6.5, 180, 0);
			final ServerPlayer z = Compadre.achar(p, "Zeca");
			z.snapTo(-2.5, -60, 3.5);
			z.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, x.getBoundingBox().getCenter());
			z.setYBodyRot(z.getYRot());
			p.connection.teleport(2.5, -60, 1.5, 30, 14);
		});
		palco.esperar(4);
		PenaNoPalco.sorte(palco, true);
		palco.conferir(palco.noServidor(p -> PenaNoPalco.tentar(Compadre.achar(p, "Zeca"), achar(p, g))), "o Zeca puxa");
		palco.esperarAte(20, () -> mostra(g) == Momento.PRENDEU);
		quadros("7_o_outro", 6, 15);
		// na Rinha a mão fica vazia: quem está de fora vê a Pena flutuar ao lado dele
		palco.fazerNoCliente(mc -> mc.level.players().stream().filter(z -> z != mc.player).forEach(z -> z.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY)));
		quadros("7_o_outro_de_mao_vazia", 8);
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> achar(p, g) == null)), "e leva");
		palco.foto("7_o_outro_pegou");
		palco.conferirIgual(List.of(1, 2), palco.noServidor(p -> List.of(todos(p).size(), todos(Compadre.achar(p, "Zeca")).size())), "um galeto só, com quem pegou");
		palco.fazerNoServidor(p -> Compadre.sair(p, "Zeca"));
	}

	// ---------------------------------------------------------------- a tentativa que se desfaz

	private void desfaz() {
		naMao(ModItens.PENA_CAPTURA);
		PenaNoPalco.sorte(palco, true);
		for (String como : List.of("foi para longe", "virou espectador")) {
			palco.semNinguem();
			palco.comando("gamemode survival @p");
			palco.comando("tp @p 0.5 -60 0.5 0 0");
			final UUID g = aparece("taturico:5");
			palco.conferir(palco.noServidor(p -> PenaNoPalco.tentar(p, achar(p, g))), como + ": começou");
			palco.esperar(12);
			palco.comando(como.startsWith("foi") ? "tp @p 0.5 -60 -34.5 0 0" : "gamemode spectator @p");
			palco.esperar(10);
			palco.conferir(palco.noServidor(p -> achar(p, g) != null && !achar(p, g).preso()), como + ": o feixe solta o galeto");
			palco.conferirIgual(0, palco.noServidor(p -> Cisma.gastas(achar(p, g), p)), como + ": não conta tentativa");
			palco.conferir(palco.noServidor(p -> !p.getCooldowns().isOnCooldown(p.getMainHandItem())), como + ": a Pena já pode ser usada");
		}
		palco.comando("gamemode survival @p");
	}

	/** Um muro mais alto que ele: não dá. Um que esconde o corpo e deixa a cabeça de fora: dá. E a rédea de quem é pego fica no chão. */
	private void muroERedea() {
		comeco("cocorak:60");
		naMao(ModItens.PENA_CAPTURA);
		final UUID g = aparece("cocorak:5");
		palco.fazerNoServidor(p -> achar(p, g).setNoAi(true));
		for (int altura : new int[] { 5, 2 }) {
			palco.comando("fill -2 -60 3 3 " + (altura - 61) + " 3 stone");
			palco.esperar(3);
			palco.foto("7_muro_" + altura);
			palco.conferirIgual(altura == 2, usar(g, true), "atrás de um muro de " + altura + " blocos");
			palco.comando("fill -2 -60 3 3 -56 3 air");
		}
		palco.conferirIgual(2, noBando("cocorak"), "e ele vem");

		final UUID preso = aparece("taturico:5");
		palco.fazerNoServidor(p -> achar(p, preso).setLeashedTo(p, true));
		palco.esperar(5);
		palco.conferir(usar(preso, true), "a Pena tenta em quem está na rédea");
		palco.conferirIgual(List.of(1, 1), palco.noServidor(p -> List.of((int) todos(p).stream().filter(t -> t.especie().equals("taturico")).count(),
				p.getInventory().countItem(Items.LEAD) + p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(16), i -> i.getItem().is(Items.LEAD)).size())),
				"ele vem, e a rédea fica no chão");
	}

	// ---------------------------------------------------------------- no meio da Rinha

	private void rinha() {
		comeco("cocorak:30", "cocorion:30");
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.getInventory().add(new ItemStack(ModItens.PENA_CAPTURA));
			p.getInventory().add(new ItemStack(PenaEspecial.CHUMBO.item(), 2));
			p.getInventory().add(new ItemStack(PenaEspecial.SERENO.item(), 3));
		});
		final UUID g = RinhaNoPalco.indomado(palco, "castoroco:30", 0.5, 5.5);
		palco.conferir(RinhaNoPalco.lancar(palco, g), "a Rinha abriu");
		RinhaNoPalco.vez(palco);
		palco.esperar(50); // o cartaz do começo sai da frente das fotos
		final int chumbo = 1 + PenaEspecial.CHUMBO.ordinal(), sereno = 1 + PenaEspecial.SERENO.ordinal();
		palco.conferirIgual(List.of("0:1:true:", sereno + ":3:false:captura.nao_serve.sereno", chumbo + ":2:true:"),
				palco.noServidor(p -> AcessoRinha.penas(p).stream().sorted(java.util.Comparator.comparingInt(CapturaPena.Opcao::indice))
						.map(o -> o.indice() + ":" + o.quantos() + ":" + o.pode() + ":" + o.porque()).toList()), "o menu sabe que penas ele tem e quais servem");
		// três erros, cada um custa a vez
		final int[] espera = { 80, 90, 70 };
		for (int i = 0; i < 3; i++) {
			chance = -1;
			palco.fazerNoServidor(p -> CapturaPena.sorteDoTeste = c -> {
				chance = c;
				return false;
			});
			final int turno = palco.noServidor(p -> AcessoRinha.turno(p));
			final int indice = i < 2 ? chumbo : 0;
			palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("captura", indice));
			if (i == 0)
				fotosDoFeixe("8_rinha_escapou", g);
			if (i == 2 && palco.esperarAte(80, () -> mostra(g) == Momento.PRENDEU))
				quadros("8_rinha_com_o_rubi", 15, 24);
			palco.esperarAte(60, () -> chance >= 0);
			palco.conferirIgual(espera[i], chance, "na Rinha, tentativa " + (i + 1) + ": a soma");
			palco.conferir(RinhaNoPalco.vez(palco), "a luta segue");
			palco.conferir(palco.noServidor(p -> AcessoRinha.turno(p)) > turno, "e a vez passou");
		}
		palco.conferirIgual(2, palco.noServidor(p -> p.getInventory().countItem(PenaEspecial.CHUMBO.item())), "a pena de Chumbo não se gasta quando erra");
		palco.conferir(palco.noServidor(p -> AcessoRinha.penas(p).stream().noneMatch(CapturaPena.Opcao::pode)), "depois de três, nenhuma pena serve mais");
		palco.conferirIgual("rinha.captura.acabaram", palco.noServidor(p -> AcessoRinha.penas(p).get(0).porque()), "e o menu diz por quê");
		palco.conferirIgual(0, palco.noServidor(p -> Cisma.gastas(achar(p, g), p)), "as do mato continuam inteiras");
		palco.fazerNoServidor(p -> CapturaPena.sorteDoTeste = null);
		RinhaNoPalco.ateOFim(palco, 60);

		// a especial que ia pegar saiu da mochila no meio do suspense: não há captura de graça
		final UUID f = outraRinha();
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("captura", chumbo));
		palco.conferir(palco.esperarAte(80, () -> mostra(f) == Momento.PRENDEU), "o feixe aparece na arena");
		palco.fazerNoServidor(p -> p.getInventory().clearOrCountMatchingItems(i -> PenaEspecial.de(i) == PenaEspecial.CHUMBO, -1, p.inventoryMenu.getCraftSlots()));
		palco.conferir(palco.esperarAte(400, () -> palco.noServidor(p -> !GerenciadorRinhas.emRinha(p))), "sem a pena, a Rinha acaba");
		palco.conferirIgual(0, noBando("carangoco"), "e ele não vem de graça");
		palco.conferir(palco.noServidor(p -> achar(p, f) != null && achar(p, f).desafiavel()), "continua no mato, solto");
		palco.fazerNoServidor(p -> p.getInventory().add(new ItemStack(PenaEspecial.CHUMBO.item(), 2)));

		// de novo, agora pega: a especial sai do inventário
		final UUID h = outraRinha();
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("captura", chumbo));
		fotosDoFeixe("8_rinha_pegou", h);
		palco.conferir(palco.esperarAte(400, () -> palco.noServidor(p -> !GerenciadorRinhas.emRinha(p))), "a Rinha acaba");
		palco.conferirIgual(1, noBando("carangoco"), "ele vem");
		palco.conferirIgual(1, palco.noServidor(p -> p.getInventory().countItem(PenaEspecial.CHUMBO.item())), "e a pena de Chumbo se gasta");
	}

	/** Contra um pesado do mato quase caindo, na vez do jogador, com a sorte do lado dele. */
	private UUID outraRinha() {
		palco.bando("cocorak:30", "cocorion:30");
		palco.semNinguem();
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		final UUID g = RinhaNoPalco.indomado(palco, "carangoco:30", 0.5, 5.5);
		palco.conferir(RinhaNoPalco.lancar(palco, g), "outra Rinha");
		RinhaNoPalco.vez(palco);
		palco.esperar(50);
		palco.fazerNoServidor(GerenciadorRinhas::testeEnfraquecerAdversario);
		PenaNoPalco.sorte(palco, true);
		return g;
	}

	private void fotosDoFeixe(String nome, UUID g) {
		palco.conferir(palco.esperarAte(80, () -> mostra(g) == Momento.PRENDEU), nome + ": o feixe aparece na arena");
		quadros(nome + "_prende", 6, 15, 24);
		palco.esperarAte(60, () -> mostra(g) != Momento.PRENDEU);
		quadros(nome, 3, 8, 12);
	}

	// ---------------------------------------------------------------- o nível da Pena

	private void nivel() {
		comeco("cocorak:10");
		naMao(ModItens.PENA_CAPTURA);
		int tem = 1;
		for (String nova : List.of("taturico:5", "axococo:5", "carangoco:5", "salambrasa:5")) {
			palco.conferirIgual(List.of(tem++, 1), palco.noServidor(p -> List.of(Descobertas.de(p).capturadas(), PenaDoJogador.nivel(p))), "espécies e nível da Pena");
			palco.semNinguem();
			usar(aparece(nova), true);
		}
		palco.conferirIgual(2, palco.noServidor(PenaDoJogador::nivel), "a quinta espécie sobe a Pena para o nível 2");
		palco.conferirIgual(2, palco.noCliente(mc -> PenaDoJogador.nivel(mc.player)), "e o cliente sabe");
		final List<String> dica = palco.noCliente(mc -> new ItemStack(ModItens.PENA_CAPTURA).getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.NORMAL).stream()
				.map(Component::getString).toList());
		palco.conferir(dica.contains(Textos.t("pena_item.especies", 2, 5, 10).getString()), "a dica da Pena conta as espécies: " + dica);
		palco.semNinguem();
		usar(aparece("taturico:5"), true);
		palco.conferirIgual(60, chance, "a Pena no nível 2 soma 10");
		palco.conferirIgual(5, palco.noServidor(p -> Descobertas.de(p).capturadas()), "espécie repetida não conta");

		// a cada nível a Pena tem outro desenho, com a pedra noutro lugar: o brilho acompanha
		PenaNoPalco.sorte(palco, false);
		for (int i = 2; i <= 5; i++) {
			final int n = i;
			palco.fazerNoServidor(p -> p.setAttached(PenaDoJogador.TIPO, DadosGaletocraft.get().xpTotalPena(n)));
			palco.semNinguem();
			final UUID g = aparece("taturico:5");
			palco.conferir(palco.noServidor(p -> PenaNoPalco.tentar(p, achar(p, g))) && palco.esperarAte(20, () -> mostra(g) == Momento.PRENDEU), "o feixe da Pena de nível " + n);
			quadros("pena_nivel_" + n, 15);
			PenaNoPalco.resultado(palco);
		}
		PenaNoPalco.sorte(palco, null);
	}

	// ---------------------------------------------------------------- as dicas, na mochila

	private void dicas() {
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.getInventory().setItem(0, new ItemStack(ModItens.PENA_CAPTURA));
			for (PenaEspecial e : PenaEspecial.values())
				p.getInventory().setItem(9 + e.ordinal(), new ItemStack(e.item()));
		});
		palco.esperar(3);
		fotosDasDicas("");
		Ponteiro.emIngles(palco, x -> fotosDasDicas("_en"));
	}

	private void fotosDasDicas(String lingua) {
		final int larga = palco.noCliente(mc -> mc.player.getInventory().getNonEquipmentItems().stream().filter(i -> !i.isEmpty())
				.flatMap(i -> i.getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.NORMAL).stream()).mapToInt(mc.font::width).max().orElse(0));
		palco.conferir(larga > 0 && larga <= 411, "a dica mais comprida cabe na tela menor: " + larga);
		palco.fazerNoCliente(mc -> mc.setScreen(new InventoryScreen(mc.player)));
		palco.esperar(2);
		final int[] tela = Ponteiro.tela(palco);
		final int x = (tela[0] - 176) / 2 + 16, y = (tela[1] - 166) / 2 + 92;
		Ponteiro.mover(palco, x, y + 58);
		palco.foto("9_dica_da_pena" + lingua);
		for (PenaEspecial e : List.of(PenaEspecial.PRIMEIRA, PenaEspecial.CAFUNE, PenaEspecial.MESTRA)) {
			Ponteiro.mover(palco, x + e.ordinal() % 9 * 18, y + e.ordinal() / 9 * 18);
			palco.foto("9_dica_" + e.name().toLowerCase(java.util.Locale.ROOT) + lingua);
		}
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(2);
	}
}
