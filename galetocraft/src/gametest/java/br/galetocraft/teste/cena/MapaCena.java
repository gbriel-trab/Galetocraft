package br.galetocraft.teste.cena;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import javax.imageio.ImageIO;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.mapa.Figuras.Marca;
import br.galetocraft.client.mapa.Filtro;
import br.galetocraft.client.mapa.Icones.Alvo;
import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.mapa.Mapinha;
import br.galetocraft.client.mapa.Marco;
import br.galetocraft.client.tela.TelaMapa;
import br.galetocraft.client.tela.TelaNota;
import br.galetocraft.client.tela.TelaSons;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.lacos.LugaresDoMato;
import br.galetocraft.lacos.LugaresDoMato.Reduto;
import br.galetocraft.lacos.Redutos;
import br.galetocraft.mapa.DadosMapa;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mapa.Notas;
import br.galetocraft.mapa.Notas.Nota;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.teste.Rede;
import br.galetocraft.texto.Textos;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * O mapa: os galetos por perto no lugar certo (conferido também nos pixels da foto), a regra que esconde, o que o Apito acende,
 * os lugares, as marcas, o mapa grande com mouse e teclado, as opções, quando ele some, o Nether, o chão guardado de uma
 * dimensão para a outra e quanto ele custa. Com GALETO_DEDICADO=Mapa, sair do servidor e voltar com o chão guardado.
 */
public final class MapaCena implements CenaNoJogo {
	/** Lugares de mentira dos tipos que chegam de outras partes do jogo; vazia fora desta cena. */
	private static final List<Lugar> DE_FORA = new java.util.concurrent.CopyOnWriteArrayList<>();
	private static boolean ligada;

	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		final String lingua = palco.lingua("pt_br");
		final int longe = palco.noCliente(mc -> mc.options.renderDistance().get());
		palco.fazerNoCliente(mc -> {
			normal();
			// as duas saem de fábrica sem tecla: quem quer escolhe
			Mapa.TECLA_MAPINHA.setKey(InputConstants.Type.KEYSYM.getOrCreate(InputConstants.KEY_N));
			Mapa.TECLA_MARCAR.setKey(InputConstants.Type.KEYSYM.getOrCreate(InputConstants.KEY_B));
			net.minecraft.client.KeyMapping.resetMapping();
		});
		if (Rede.dedicado())
			sairEVoltar();
		else {
			longe(palco, 8);
			galetos();
			apito();
			some();
			lugares();
			marcas();
			telaGrande();
			opcoes();
			nether();
			MapaCusto.medir(palco);
		}
		palco.fazerNoCliente(mc -> normal());
		longe(palco, longe);
		palco.fazerNoServidor(p -> p.setAttached(Descobertas.TIPO, Descobertas.VAZIA));
		palco.lingua(lingua);
		palco.limpar();
	}

	/** As opções de quem nunca mexeu nelas. */
	static void normal() {
		Opcoes.mapinha(true);
		Opcoes.mapinhaCanto(Opcoes.Canto.CIMA_ESQUERDA);
		Opcoes.mapinhaTamanho(1);
		Opcoes.mapinhaGira(false);
		Opcoes.mapinhaCoordenadas(false);
		Opcoes.mapaMostra(-1);
		while (Opcoes.mapinhaDistancia() != 1)
			Opcoes.mudarDistancia();
	}

	// ---------------------------------------------------------------- atalhos

	/** Até onde o jogo mostra o mundo, em pedaços de 16 blocos; o servidor também fica sabendo. */
	static void longe(Palco palco, int pedacos) {
		palco.fazerNoCliente(mc -> {
			mc.options.renderDistance().set(pedacos);
			mc.options.broadcastOptions();
		});
	}

	/** O jogador neste lugar, olhando para o norte, já visto pelos dois lados. */
	private void ir(double x, double z) {
		palco.comando("tp @p " + x + " -60 " + z + " 180 0");
		palco.chegar();
		palco.esperarAte(100, () -> palco.noCliente(mc -> Math.hypot(mc.player.getX() - x, mc.player.getZ() - z) < 0.1));
		palco.esperar(3);
	}

	/** Só estas espécies já foram encontradas. */
	static void conhece(Palco palco, String... especies) {
		palco.fazerNoServidor(p -> {
			p.setAttached(Descobertas.TIPO, Descobertas.VAZIA);
			for (String e : especies)
				Descobertas.encontrar(p, DadosGaletocraft.get().especie(e));
		});
	}

	/** Um galeto que não sai do lugar. */
	static UUID parado(Palco palco, String especieENivel, double x, double z) {
		final UUID id = RinhaNoPalco.indomado(palco, especieENivel, x, z);
		palco.fazerNoServidor(p -> RinhaNoPalco.achar(p, id).setNoAi(true));
		return id;
	}

	private void noGaleto(UUID id, java.util.function.Consumer<GaloEntity> oQue) {
		palco.fazerNoServidor(p -> oQue.accept(RinhaNoPalco.achar(p, id)));
	}

	/** Ele venceu o jogador, e agora é o rival dele. */
	private void rival(UUID id) {
		noGaleto(id, g -> EventosRinha.TERMINOU.invoker().terminou(new EventosRinha.Resultado((ServerPlayer) g.level().players().getFirst(), null, EventosRinha.Fim.DERROTA,
				List.of(), List.of(g.dadosEspecie()), g.individuo().nivel(), g, 5)));
	}

	/** O desenho deste galeto no mapinha agora, ou null. */
	private @Nullable Alvo noMapinha(UUID id) {
		return palco.noCliente(mc -> Mapinha.alvos().stream().filter(a -> a.grupo() != null && a.grupo().quem().quem.getUUID().equals(id)).findFirst().orElse(null));
	}

	private Set<String> tiposNoMapinha() {
		return palco.noCliente(mc -> Mapinha.alvos().stream().filter(a -> a.marco() != null).map(a -> a.marco().tipo()).collect(Collectors.toSet()));
	}

	/** O servidor conta a este jogador um lugar deste tipo agora? */
	static boolean noMapa(Palco palco, String tipo) {
		return palco.noServidor(p -> Lugares.de(p).stream().anyMatch(l -> l.tipo().equals(tipo)));
	}

	private BufferedImage foto(String nome) {
		return ler(palco.contexto.takeScreenshot("mapa_" + nome));
	}

	static BufferedImage ler(java.nio.file.Path arquivo) {
		try {
			return ImageIO.read(arquivo.toFile());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Quanto por cento dos pixels mudou de uma foto para a outra num quadrado em volta deste ponto do mundo, no mapinha. */
	private int mudou(BufferedImage a, BufferedImage b, double x, double z) {
		final double[] onde = palco.noCliente(mc -> {
			final double v = Mapinha.zoom().vezes(), e = mc.getWindow().getGuiScale();
			return new double[] { Mapinha.meio()[0] * e + (x - mc.player.getX()) * v, Mapinha.meio()[1] * e + (z - mc.player.getZ()) * v, 5 * e };
		});
		int mudou = 0, total = 0;
		for (int px = (int) (onde[0] - onde[2]); px <= onde[0] + onde[2]; px++)
			for (int py = (int) (onde[1] - onde[2]); py <= onde[1] + onde[2]; py++) {
				total++;
				if (a.getRGB(px, py) != b.getRGB(px, py))
					mudou++;
			}
		return 100 * mudou / total;
	}

	private void tecla(net.minecraft.client.KeyMapping qual) {
		palco.contexto.getInput().pressKey(qual);
		palco.esperar(2);
	}

	// ---------------------------------------------------------------- os galetos

	private void galetos() {
		palco.bando("taturico:12");
		conhece(palco, "taturico", "vagalo", "axococo", "cocorrego", "faiscoco", "quetzalcoco");
		ir(0.5, 0.5);
		palco.conferir(palco.esperarComFolga(() -> palco.noCliente(mc -> Mapa.chaoEmDia() && Mapa.visto(0, 0) && Mapa.visto(60, 60) && Mapa.visto(-60, -60))),
				"o chão em volta do jogador já está no mapa");
		palco.esperar(20);
		final BufferedImage vazio = foto("1_ninguem");

		final UUID leste = parado(palco, "taturico:12", 24.5, 0.5), norte = parado(palco, "vagalo:9", 0.5, -27.5),
				novo = parado(palco, "pirococo:30", -26.5, 8.5), lenda = parado(palco, "quetzalcoco:80", 20.5, -22.5),
				rival = parado(palco, "axococo:20", -20.5, -20.5), alto = parado(palco, "cocorrego:15", 22.5, 24.5);
		rival(rival);
		noGaleto(alto, g -> {
			g.setNoGravity(true);
			g.setPos(g.getX(), -48, g.getZ());
		});
		final List<UUID> juntos = List.of(parado(palco, "faiscoco:5", -8.5, 30.5), parado(palco, "faiscoco:6", -9.5, 31.5), parado(palco, "faiscoco:7", -7.5, 31.5));
		// estes não são do mato: o que é de alguém e o de uma cena
		final UUID meu = parado(palco, "taturico:12", 10.5, 12.5), cena = parado(palco, "vagalo:9", -12.5, 4.5);
		noGaleto(meu, g -> g.definirPapel(Papel.COMPANHIA));
		noGaleto(cena, g -> g.definirPapel(Papel.PLATEIA));
		palco.esperar(30);
		final BufferedImage cheio = foto("2_galetos");
		palco.fazerNoCliente(mc -> palco.log("mapinha: " + Mapinha.zoom() + ", " + Mapinha.alcance() + " blocos até a beira"));

		for (UUID id : List.of(leste, norte, novo, lenda, rival, alto)) {
			final double[] onde = palco.noServidor(p -> new double[] { RinhaNoPalco.achar(p, id).getX(), RinhaNoPalco.achar(p, id).getZ() });
			final String quem = palco.noServidor(p -> RinhaNoPalco.achar(p, id).especie());
			final Alvo a = noMapinha(id);
			palco.conferir(a != null, quem + " aparece no mapinha");
			if (a == null)
				continue;
			final double v = palco.noCliente(mc -> Mapinha.zoom().vezes());
			palco.conferir(Math.abs(a.onde().x() - (onde[0] - 0.5) * v) <= 1.5 && Math.abs(a.onde().y() - (onde[1] - 0.5) * v) <= 1.5,
					quem + " está no lugar certo: " + a.onde() + ", a " + (onde[0] - 0.5) + " " + (onde[1] - 0.5) + " blocos");
			palco.conferir(mudou(vazio, cheio, onde[0], onde[1]) > 60, "e a figura dele está pintada ali na foto: " + mudou(vazio, cheio, onde[0], onde[1]) + "% dos pixels mudaram");
		}
		palco.conferir(mudou(vazio, cheio, 0.5, -54.5) == 0, "onde não há galeto, a foto não mudou");
		palco.conferir(noMapinha(leste).grupo().quem().conhecido && noMapinha(leste).grupo().quem().marca == null, "o conhecido mostra a cara, sem anel");
		palco.conferir(!noMapinha(novo).grupo().quem().conhecido, "o que nunca foi encontrado é só um vulto");
		palco.conferirIgual(Marca.ENCANTADO, noMapinha(novo).grupo().quem().marca, "e mesmo o vulto do Encantado tem o anel dourado");
		palco.conferirIgual(Marca.LENDA, noMapinha(lenda).grupo().quem().marca, "a Lenda tem raios");
		palco.conferirIgual(Marca.RIVAL, noMapinha(rival).grupo().quem().marca, "o rival tem o anel vermelho");
		palco.conferirIgual(3, palco.noCliente(mc -> Mapinha.alvos().stream().filter(a -> a.grupo() != null && a.grupo().quem().especie.id().equals("faiscoco")).mapToInt(a -> a.grupo().quantos()).max().orElse(0)),
				"os três juntos viram um só, com o número");
		palco.conferirIgual(1L, palco.noCliente(mc -> Mapinha.alvos().stream().filter(a -> a.grupo() != null && a.grupo().quem().especie.id().equals("faiscoco")).count()), "e só um desenho para os três");
		palco.conferir(noMapinha(meu) == null && noMapinha(cena) == null, "o galeto de um jogador e o de uma cena não aparecem");

		// encontrou: o vulto vira a figura
		palco.fazerNoServidor(p -> Descobertas.encontrar(p, DadosGaletocraft.get().especie("pirococo")));
		palco.esperar(5);
		palco.conferir(noMapinha(novo).grupo().quem().conhecido, "depois de encontrado, o vulto vira a figura");

		// a regra do mundo e o filtro da pessoa
		palco.comando("gamerule galetocraft:mapa_mostra_galetos false");
		palco.conferir(palco.esperarAte(120, () -> palco.noCliente(mc -> Mapinha.alvos().stream().noneMatch(a -> a.grupo() != null))), "com a regra desligada, nenhum galeto no mapinha");
		palco.comando("gamerule galetocraft:mapa_mostra_galetos true");
		palco.conferir(palco.esperarAte(120, () -> noMapinha(leste) != null), "ligada de novo, eles voltam");
		palco.fazerNoCliente(mc -> Filtro.GALETOS.mudar());
		palco.esperar(12);
		palco.conferir(noMapinha(leste) == null, "o filtro da pessoa também esconde");
		palco.fazerNoCliente(mc -> Filtro.GALETOS.mudar());

		// N troca a distância; segurando, esconde
		final int medio = palco.noCliente(mc -> Mapinha.alcance());
		tecla(Mapa.TECLA_MAPINHA);
		final int longe = palco.noCliente(mc -> Mapinha.alcance());
		palco.esperar(12);
		palco.foto("3_longe");
		tecla(Mapa.TECLA_MAPINHA);
		final int perto = palco.noCliente(mc -> Mapinha.alcance());
		palco.esperar(12);
		palco.foto("3_perto");
		palco.conferir(perto < medio && medio < longe, "N troca a distância: " + perto + ", " + medio + " e " + longe + " blocos");
		tecla(Mapa.TECLA_MAPINHA);
		palco.contexto.getInput().holdKeyFor(Mapa.TECLA_MAPINHA, 15);
		palco.esperar(2);
		palco.conferir(palco.noCliente(mc -> !Mapinha.aparece() && Mapinha.alcance() == medio), "segurando N, ele some, e a distância fica como estava");
		palco.foto("3_escondido");
		tecla(Mapa.TECLA_MAPINHA);
		palco.conferir(palco.noCliente(mc -> Mapinha.aparece() && Mapinha.alcance() == medio), "N de novo, ele volta");

		// girando com o jogador, quem está na frente dele fica em cima
		palco.fazerNoCliente(mc -> Opcoes.mapinhaGira(true));
		palco.comando("tp @p 0.5 -60 0.5 -90 0");
		palco.esperar(12);
		final Alvo frente = noMapinha(leste);
		palco.conferir(frente != null && frente.onde().y() < -20 && Math.abs(frente.onde().x()) < 4, "girando, olhar para o leste põe o do leste em cima: " + (frente == null ? null : frente.onde()));
		palco.comando("tp @p 0.5 -60 0.5 -60 0");
		palco.esperar(12);
		palco.foto("4_girando");
		palco.fazerNoCliente(mc -> Opcoes.mapinhaGira(false));
		ir(0.5, 0.5);
		palco.semNinguem();
		// o lugar em que o rival esperava só sai com a lista de lugares, que vem a cada dois segundos
		palco.conferir(palco.esperarAte(80, () -> palco.noCliente(mc -> Mapinha.alvos().isEmpty())), "foram embora: o mapinha ficou limpo");
		palco.conferirIgual(3, juntos.size(), "os três do grupo nasceram");
	}

	/** O contrato com o Apito de Taquara: acende um galeto por um tempo, na beira se estiver longe, mesmo com o filtro desligado. */
	private void apito() {
		final UUID longe = parado(palco, "vagalo:9", 0.5, 90.5);
		palco.fazerNoCliente(mc -> Filtro.GALETOS.mudar());
		palco.conferir(palco.esperarAte(100, () -> palco.noCliente(mc -> {
			for (var e : mc.level.entitiesForRendering())
				if (e.getUUID().equals(longe)) {
					Mapa.destacar(e.getId(), 60);
					return true;
				}
			return false;
		})), "o galeto a 90 blocos existe no cliente");
		palco.esperar(12);
		final Alvo a = noMapinha(longe);
		palco.conferir(a != null && a.grupo().quem().destaque, "o que o Apito achou aparece aceso, mesmo com o filtro desligado");
		palco.conferir(a != null && a.onde().y() > 50 && Math.abs(a.onde().x()) < 4, "na beira do mapinha, do lado do sul: " + (a == null ? null : a.onde()));
		palco.foto("5_apito");
		palco.esperar(70);
		palco.conferir(noMapinha(longe) == null, "passado o tempo, ele apaga");
		palco.fazerNoCliente(mc -> Filtro.GALETOS.mudar());
		palco.semNinguem();
	}

	/** Some com F1, F3, tela aberta e na Rinha. */
	private void some() {
		palco.conferir(palco.noCliente(mc -> Mapinha.aparece()), "jogando, o mapinha aparece");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.conferir(palco.noCliente(mc -> !Mapinha.aparece()), "com F1, some");
		palco.fazerNoCliente(mc -> {
			mc.options.hideGui = false;
			mc.debugEntries.setOverlayVisible(true);
		});
		palco.conferir(palco.noCliente(mc -> !Mapinha.aparece()), "com F3, some");
		palco.fazerNoCliente(mc -> mc.debugEntries.setOverlayVisible(false));
		palco.fazerNoCliente(mc -> mc.setScreen(new net.minecraft.client.gui.screens.ChatScreen("", false)));
		palco.conferir(palco.noCliente(mc -> !Mapinha.aparece()), "com uma tela aberta, some");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		final UUID id = parado(palco, "taturico:5", 0.5, 10.5);
		palco.conferir(RinhaNoPalco.lancar(palco, id), "a Rinha abre");
		palco.esperar(20);
		palco.conferir(palco.noCliente(mc -> !Mapinha.aparece()), "na Rinha, some");
		palco.foto("6_rinha");
		palco.fazerNoServidor(br.galetocraft.rinha.GerenciadorRinhas::testeEnfraquecerAdversario);
		RinhaNoPalco.ateOFim(palco, 20);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> Mapinha.aparece())), "acabou a Rinha, ele volta");
		palco.limpar();
	}

	// ---------------------------------------------------------------- lugares e marcas

	private static void porDeFora(String tipo, int x, int z, String nome) {
		porDeFora(tipo, x, z, Component.literal(nome));
	}

	private static void porDeFora(String tipo, int x, int z, Component nome) {
		DE_FORA.add(new Lugar(tipo, Level.OVERWORLD, new BlockPos(x, -60, z), nome));
	}

	private void lugares() {
		if (!ligada)
			Lugares.fonte((p, saida) -> DE_FORA.forEach(saida));
		ligada = true;
		// caiu ali adiante e voltou para o começo
		ir(30.5, -30.5);
		palco.comando("kill @p");
		palco.esperarAte(100, () -> palco.noCliente(mc -> mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen));
		palco.fazerNoCliente(mc -> mc.player.respawn());
		palco.esperarAte(100, () -> palco.noCliente(mc -> mc.player.isAlive() && mc.screen == null));
		ir(0.5, 0.5);
		palco.fazerNoServidor(p -> {
			PoleiroCena.por(p, new BlockPos(-20, -60, -10));
			Redutos.testeGuardar(p, new LugaresDoMato(List.of(), List.of(new Reduto("taturico", "minecraft:overworld", new BlockPos(-22, -60, 14), "minecraft:plains", 0))));
			porDeFora("vila", 200, 40, "Vila das Penas");
			porDeFora("comerciante", 14, 20, "Bodega da Zefa");
			porDeFora("mascate", 24, 2, "Mascate");
			porDeFora("mestre", -300, -200, Textos.t("mapa.lugar.mestre", Mestres.nome("braseiro")));
			porDeFora("cadeira", -8, 28, "Cadeira");
			porDeFora("galista", 4, -26, "Galista de passagem: Bento");
			porDeFora("rival", 200, 200, "Revanche: Axococó");
		});
		palco.conferir(palco.esperarAte(200, () -> tiposNoMapinha().containsAll(Set.of("poleiro", "reduto", "queda", "vila", "comerciante", "mascate", "mestre", "cadeira", "galista"))),
				"os lugares aparecem no mapinha: " + tiposNoMapinha());
		palco.conferir(!tiposNoMapinha().contains("rival"), "a revanche longe não vai para a beira: só Mestre, vila e marca");
		final double raio = palco.noCliente(mc -> (Mapinha.lado() / 2.0 - 6) * mc.getWindow().getGuiScale());
		palco.conferir(palco.noCliente(mc -> Mapinha.alvos().stream().filter(a -> a.marco() != null && Set.of("vila", "mestre").contains(a.marco().tipo())).allMatch(a -> Math.abs(a.onde().longe() - raio) < 2)),
				"a vila e o Mestre, longe, estão na beira");
		palco.esperar(30);
		palco.foto("7_lugares");
		// muita coisa longe: a beira não vira um colar
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < 12; i++)
				porDeFora("vila", (int) (900 * Math.cos(i)), (int) (900 * Math.sin(i)), "Vila " + i);
			for (int i = 0; i < 20; i++)
				Notas.atender(p, new Notas.Mexer(new Nota(Level.OVERWORLD, new BlockPos((int) (500 * Math.cos(i + 0.5)), -60, (int) (500 * Math.sin(i + 0.5))), "Longe " + i, i % 8), true));
		});
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> Mapa.marcos().stream().filter(m -> m.tipo().equals("vila")).count() == 13)), "o mapa conhece 13 vilas");
		palco.esperar(3);
		final List<Marco> beira = palco.noCliente(mc -> Mapinha.alvos().stream().filter(a -> a.marco() != null && Math.abs(a.onde().longe() - raio) < 2).map(a -> a.marco()).toList());
		palco.conferir(beira.size() == 6 && beira.stream().anyMatch(m -> m.tipo().equals("mestre")), "na beira cabem seis, e o Mestre é um deles: " + beira.stream().map(Marco::tipo).toList());
		palco.conferirIgual(List.of("Vila das Penas"), beira.stream().filter(m -> m.tipo().equals("vila")).map(m -> m.nome().getString()).toList(), "das vilas, só a mais perto");
		palco.foto("7_muitos_na_beira");
		palco.fazerNoServidor(p -> {
			DE_FORA.removeIf(l -> l.nome().getString().startsWith("Vila ") && !l.nome().getString().equals("Vila das Penas"));
			List.copyOf(Notas.de(p)).forEach(n -> Notas.atender(p, new Notas.Mexer(n, false)));
		});
		ir(28.5, -28.5);
		palco.conferir(palco.esperarAte(200, () -> !noMapa(palco, "queda")), "voltou aonde caiu: a marca some");
		ir(0.5, 0.5);

		// F: seguir a vila até chegar
		palco.fazerNoCliente(mc -> br.galetocraft.client.mapa.Rumo.seguir(marco("comerciante")));
		palco.esperar(5);
		palco.foto("7_seguindo");
		ir(14.5, 16.5);
		palco.conferir(palco.esperarAte(60, () -> palco.noCliente(mc -> !br.galetocraft.client.mapa.Rumo.ehEste(marco("comerciante")))), "chegou perto: parou de seguir");
		palco.foto("7_chegou");
		DE_FORA.clear();
		ir(0.5, 0.5);
		palco.comando("setblock -20 -60 -10 air");
		palco.fazerNoServidor(p -> Redutos.testeGuardar(p, LugaresDoMato.NENHUM));
		palco.conferir(palco.esperarAte(200, () -> tiposNoMapinha().isEmpty()), "sem os lugares, o mapinha fica limpo: " + tiposNoMapinha());
	}

	private static Marco marco(String tipo) {
		return Mapa.marcos().stream().filter(m -> m.tipo().equals(tipo)).findFirst().orElseThrow();
	}

	private List<Nota> notas() {
		return palco.noServidor(p -> Notas.de(p));
	}

	private void marcas() {
		ir(12.5, -9.5);
		tecla(Mapa.TECLA_MARCAR);
		palco.conferir(palco.esperarAte(40, () -> notas().size() == 1), "B marca o lugar");
		palco.conferirIgual(new BlockPos(12, -60, -10), notas().getFirst().onde(), "onde a pessoa está");
		palco.conferirIgual("Planície", notas().getFirst().nome(), "com o nome do bioma");
		palco.foto("8_marcou");
		ir(14.5, -9.5);
		tecla(Mapa.TECLA_MARCAR);
		palco.conferirIgual("TelaNota", palco.tela(), "B de novo, ali perto, abre a marca");
		palco.foto("8_abriu_a_marca");
		palco.contexto.getInput().typeChars("A horta da Vovó"); // o nome já abre escolhido: escrever troca
		palco.esperar(2);
		Ponteiro.clicar(palco, toque("desenho.4"));
		palco.foto("8_tela_da_marca");
		Ponteiro.clicar(palco, toque("guardar"));
		palco.conferir(palco.esperarAte(40, () -> notas().getFirst().nome().equals("A horta da Vovó") && notas().getFirst().desenho() == 4 && notas().size() == 1),
				"guardou o nome e o desenho na mesma marca: " + notas());
		palco.conferirIgual("nenhuma", palco.tela(), "e voltou ao jogo");
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> Mapa.marcos().stream().anyMatch(m -> m.nome().getString().equals("A horta da Vovó")))), "o mapa mostra o nome novo");

		// 50 e nem uma a mais, nem pedindo direto ao servidor
		final int cabem = DadosMapa.get().notas();
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < cabem + 5; i++)
				Notas.atender(p, new Notas.Mexer(new Nota(Level.OVERWORLD, new BlockPos(100 + 3 * i, -60, 100), "Marca " + i, i % 8), true));
			Notas.atender(p, new Notas.Mexer(new Nota(Level.OVERWORLD, new BlockPos(0, -60, 0), "desenho que não existe", 8), true));
		});
		palco.conferirIgual(cabem, notas().size(), "cabem " + cabem + " marcas");
		palco.esperar(3);
		ir(-12.5, -9.5);
		tecla(Mapa.TECLA_MARCAR);
		palco.esperar(5);
		palco.conferirIgual(cabem, notas().size(), "com o mapa cheio, B só avisa");
		palco.foto("8_cheio");
		tecla(Mapa.TECLA_MAPA);
		palco.esperar(12);
		Ponteiro.clicar(palco, naTela(-40, -30));
		palco.esperar(2);
		palco.conferir(palco.noCliente(mc -> ((TelaMapa) mc.screen).testeToque("cartao.marcar") == null), "e no mapa grande o cartão do chão não oferece marcar");
		palco.foto("8_cheio_no_mapa");
		palco.contexto.getInput().pressKey(InputConstants.KEY_ESCAPE);
		palco.conferirIgual("TelaMapa", palco.tela(), "Esc fecha primeiro o cartão");
		tecla(Mapa.TECLA_MAPA);
		palco.conferirIgual("nenhuma", palco.tela(), "e M fecha o mapa");
		palco.fazerNoServidor(p -> List.copyOf(Notas.de(p)).stream().skip(1).forEach(n -> Notas.atender(p, new Notas.Mexer(n, false))));
		palco.esperar(3);

		// apagar pela tela
		ir(12.5, -9.5);
		tecla(Mapa.TECLA_MARCAR);
		Ponteiro.clicar(palco, toque("apagar"));
		palco.conferir(palco.esperarAte(40, () -> notas().isEmpty()), "apagou pela tela");
	}

	private double[] toque(String nome) {
		final double[] onde = palco.noCliente(mc -> mc.screen instanceof br.galetocraft.client.tela.TelaBase t ? t.testeToque(nome) : null);
		if (onde == null)
			throw new AssertionError("não achei \"" + nome + "\" na tela " + palco.tela());
		return onde;
	}

	// ---------------------------------------------------------------- o mapa grande

	private double[] naTela(double x, double z) {
		return palco.noCliente(mc -> ((TelaMapa) mc.screen).naTela(x, z));
	}

	private double vezes() {
		return palco.noCliente(mc -> ((TelaMapa) mc.screen).zoom().vezes());
	}

	/** Mais de perto, o Mestre e a vila saem do papel e ficam na beira; clicar num deles leva o mapa até lá. */
	private void naBeiraDoPapel() {
		for (int i = 0; i < 4; i++) {
			palco.contexto.getInput().scroll(1);
			palco.esperar(1);
		}
		Ponteiro.mover(palco, 2, 2);
		palco.esperar(12);
		final double[] vila = naTela(80.5, 30.5);
		final int larga = palco.noCliente(mc -> mc.screen.width);
		palco.conferir(vila[0] > larga && naTela(-79.5, -39.5)[0] < 0, "a vila e o Mestre estão fora do papel");
		final double[] naDireita = lugarNaTela("vila"), naEsquerda = lugarNaTela("mestre");
		palco.conferir(naDireita[0] > larga * 0.7 && naDireita[0] < larga - 40, "a vila aparece na beira da direita: " + naDireita[0]);
		palco.conferir(naEsquerda[0] > 20 && naEsquerda[0] < larga * 0.3, "e o Mestre na da esquerda: " + naEsquerda[0]);
		palco.conferir(Math.hypot(naEsquerda[0] - 36, naEsquerda[1] - 46) > 24, "sem tapar a rosa dos ventos: " + naEsquerda[1]);
		palco.foto("9_na_beira");
		Ponteiro.clicar(palco, naDireita);
		palco.esperar(3);
		palco.conferir(Math.abs(naTela(80.5, 30.5)[0] - larga / 2.0) < 20, "clicar no desenho da beira leva o mapa até a vila");
		palco.conferirIgual(BANCAS.length, bancas(), "de perto, todas as bancas da vila");
		palco.foto("9_foi_ate_a_vila");
		palco.contexto.getInput().pressKey(InputConstants.KEY_ESCAPE);
		palco.contexto.getInput().pressKey(InputConstants.KEY_SPACE);
		palco.esperar(2);
		Ponteiro.mover(palco, naTela(0.5, 0.5)); // a roda aproxima e afasta de onde o mouse está
	}

	/** Onde ficam as bancas em volta da vila: quatro coladas nela e duas mais longe. */
	private static final int[][] BANCAS = { { 14, 0 }, { -14, 0 }, { 0, 14 }, { 0, -14 }, { 34, 10 }, { -36, 8 } };

	/** Onde está, na tela, o único lugar deste tipo que o mapa grande mostra. */
	private double[] lugarNaTela(String tipo) {
		return palco.noCliente(mc -> {
			final TelaMapa m = (TelaMapa) mc.screen;
			final var alvos = m.alvos().stream().filter(a -> a.marco() != null && a.marco().tipo().equals(tipo)).toList();
			return alvos.size() == 1 ? m.naTela(alvos.getFirst().onde()) : new double[] { -alvos.size(), 0 };
		});
	}

	private int bancas() {
		return palco.<Integer>noCliente(mc -> (int) ((TelaMapa) mc.screen).alvos().stream().filter(a -> a.marco() != null && a.marco().tipo().equals("comerciante")).count());
	}

	private void telaGrande() {
		conhece(palco, "taturico", "vagalo", "axococo", "cocorrego", "faiscoco", "quetzalcoco");
		ir(0.5, 0.5);
		final UUID perto = parado(palco, "taturico:12", 14.5, 0.5);
		parado(palco, "vagalo:9", -40.5, -30.5);
		parado(palco, "pirococo:30", 40.5, 34.5);
		parado(palco, "quetzalcoco:80", 60.5, -40.5);
		parado(palco, "faiscoco:5", -60.5, 30.5);
		parado(palco, "faiscoco:5", -61.5, 31.5);
		rival(parado(palco, "axococo:20", -20.5, 40.5));
		palco.fazerNoServidor(p -> {
			porDeFora("vila", 80, 30, "Vila das Penas");
			porDeFora("mestre", -80, -40, Textos.t("mapa.lugar.mestre", Mestres.nome("braseiro")));
			porDeFora("poleiro", 5, -20, "Seu poleiro");
			for (int[] b : BANCAS)
				porDeFora("comerciante", 80 + b[0], 30 + b[1], "Bodega");
			Notas.atender(p, new Notas.Mexer(new Nota(Level.OVERWORLD, new BlockPos(20, -60, -50), "A horta da Vovó", 4), true));
		});
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> Mapa.marcos().size() == 4 + BANCAS.length)), "os lugares chegaram");
		tecla(Mapa.TECLA_MAPA);
		palco.conferirIgual("TelaMapa", palco.tela(), "M abre o mapa");
		Ponteiro.mover(palco, 2, 2);
		palco.esperar(30);
		palco.foto("9_grande");
		palco.conferirIgual(2, bancas(), "de longe, só as bancas que não ficam em cima da vila");

		// o mouse em cima: nome e, de perto, o nível
		final double[] ali = naTela(14.5, 0.5);
		final var alvo = palco.noCliente(mc -> ((TelaMapa) mc.screen).alvos().stream().filter(a -> a.grupo() != null && a.grupo().quem().quem.getUUID().equals(perto)).findFirst().orElse(null));
		palco.conferir(alvo != null && Math.abs(alvo.onde().x() - 14 * vezes()) <= 1.5 && Math.abs(alvo.onde().y()) <= 1.5, "no mapa grande ele também está no lugar certo: " + alvo);
		Ponteiro.mover(palco, ali);
		palco.esperar(2);
		palco.foto("9_mouse_em_cima");

		// a roda aproxima sem tirar do lugar o ponto embaixo do mouse
		final double antes = vezes();
		palco.contexto.getInput().scroll(1);
		palco.esperar(2);
		final double[] depois = naTela(14.5, 0.5);
		palco.conferir(vezes() > antes && Math.hypot(depois[0] - ali[0], depois[1] - ali[1]) < 2.5, "a roda aproxima, e o que está embaixo do mouse fica: " + antes + " para " + vezes());
		palco.contexto.getInput().scroll(1);
		palco.esperar(12);
		palco.foto("9_de_perto");
		naBeiraDoPapel();
		for (int i = 0; i < 12; i++)
			palco.contexto.getInput().scroll(-1);
		palco.esperar(12);
		palco.foto("9_de_longe");
		palco.conferir(vezes() < antes, "e afasta até onde a memória deixa: " + vezes());
		while (vezes() < antes) {
			palco.contexto.getInput().scroll(1);
			palco.esperar(1);
		}
		palco.contexto.getInput().pressKey(InputConstants.KEY_SPACE);
		palco.esperar(1);

		// arrastar leva o mapa junto; o espaço volta para o jogador
		final double[] meio = naTela(0.5, 0.5);
		Ponteiro.mover(palco, meio[0] + 30, meio[1] + 30);
		palco.contexto.getInput().holdMouse(0);
		palco.esperar(1);
		Ponteiro.mover(palco, meio[0] + 90, meio[1] + 50);
		palco.contexto.getInput().releaseMouse(0);
		palco.esperar(1);
		final double[] levou = naTela(0.5, 0.5);
		palco.conferir(Math.abs(levou[0] - meio[0] - 60) < 2 && Math.abs(levou[1] - meio[1] - 20) < 2, "arrastar 60 e 20 pontos leva o mapa 60 e 20: " + (levou[0] - meio[0]) + " " + (levou[1] - meio[1]));
		palco.foto("9_arrastado");
		palco.contexto.getInput().pressKey(InputConstants.KEY_SPACE);
		palco.esperar(2);
		palco.conferir(Math.hypot(naTela(0.5, 0.5)[0] - meio[0], naTela(0.5, 0.5)[1] - meio[1]) < 8, "o espaço volta para o jogador");

		// clicar num lugar: o cartão com o caminho e o seguir
		Ponteiro.clicar(palco, naTela(80.5, 30.5));
		Ponteiro.mover(palco, 2, 2);
		palco.foto("9_cartao_vila");
		Ponteiro.clicar(palco, toque("cartao.seguir"));
		palco.conferir(palco.noCliente(mc -> br.galetocraft.client.mapa.Rumo.ehEste(marco("vila"))), "Seguir");
		Ponteiro.clicar(palco, toque("cartao.parar"));
		palco.conferir(palco.noCliente(mc -> !br.galetocraft.client.mapa.Rumo.ehEste(marco("vila"))), "Parar de seguir");
		palco.contexto.getInput().pressKey(InputConstants.KEY_ESCAPE);
		Ponteiro.clicar(palco, naTela(14.5, 0.5));
		Ponteiro.mover(palco, 2, 2);
		palco.foto("9_cartao_galeto");
		Ponteiro.clicar(palco, toque("cartao.seguir"));
		palco.conferir(palco.noCliente(mc -> Mapa.radar().vistos().stream().anyMatch(v -> v.quem.getUUID().equals(perto) && br.galetocraft.client.mapa.Rumo.ehEste(v))), "dá para seguir um galeto também");
		Ponteiro.clicar(palco, toque("cartao.parar"));
		Ponteiro.clicar(palco, toque("cartao.caminho"));
		palco.conferirIgual("nenhuma", palco.tela(), "Mostrar o caminho fecha o mapa");
		palco.esperar(25);
		palco.foto("9_penas");

		// um ponto vazio vira marca; e a marca muda pelo cartão
		tecla(Mapa.TECLA_MAPA);
		palco.contexto.getInput().pressKey(InputConstants.KEY_SPACE);
		palco.esperar(1);
		Ponteiro.clicar(palco, naTela(30.5, -14.5));
		palco.foto("9_cartao_chao");
		Ponteiro.clicar(palco, toque("cartao.marcar"));
		palco.conferirIgual("TelaNota", palco.tela(), "Marcar este lugar abre a marca nova");
		palco.contexto.getInput().pressKey(InputConstants.KEY_RETURN);
		palco.conferir(palco.esperarAte(40, () -> notas().size() == 2), "Enter guarda");
		palco.conferirIgual("TelaMapa", palco.tela(), "e volta para o mapa");
		final BlockPos marcado = notas().getLast().onde();
		palco.conferir(Math.abs(marcado.getX() - 30) <= 1 && Math.abs(marcado.getZ() + 15) <= 1 && marcado.getY() == -60, "a marca ficou onde a pessoa clicou, em cima do chão: " + marcado);

		// só com o teclado: Tab até a faixa de baixo, Enter leva o mapa até o galeto
		palco.contexto.getInput().pressKey(InputConstants.KEY_LEFT);
		palco.esperar(1);
		palco.conferir(palco.noCliente(mc -> ((TelaMapa) mc.screen).testeToque("perto.taturico") != null), "a faixa de baixo mostra quem está por perto");
		for (int i = 0; i < 30 && !palco.noCliente(mc -> escolhido(mc, "perto.")); i++) {
			palco.contexto.getInput().pressKey(InputConstants.KEY_TAB);
			palco.esperar(1);
		}
		palco.contexto.getInput().pressKey(InputConstants.KEY_RETURN);
		palco.esperar(2);
		palco.conferir(palco.noCliente(mc -> ((TelaMapa) mc.screen).testeToque("cartao.seguir") != null), "só com o teclado: Tab e Enter abrem o cartão de um galeto");
		palco.foto("9_teclado");

		// os filtros
		Ponteiro.clicar(palco, toque("filtro.galetos"));
		palco.esperar(12);
		palco.conferir(palco.noCliente(mc -> ((TelaMapa) mc.screen).alvos().stream().noneMatch(a -> a.grupo() != null)), "o filtro esconde os galetos");
		palco.foto("9_filtro");
		Ponteiro.clicar(palco, toque("filtro.galetos"));
		Ponteiro.telaGrande(palco, () -> {
			Ponteiro.mover(palco, 2, 2);
			palco.esperar(20);
			palco.foto("9_tela_grande");
		});
		Ponteiro.emIngles(palco, p -> {
			p.esperar(10);
			p.foto("9_ingles");
			Ponteiro.clicar(p, naTela(-79.5, -39.5));
			Ponteiro.mover(p, toque("filtro.gente"));
			p.foto("9_ingles_cartao");
			Ponteiro.clicar(p, toque("mapa.centro"));
		});
		tecla(Mapa.TECLA_MAPA);
		palco.conferirIgual("nenhuma", palco.tela(), "M fecha o mapa");
		DE_FORA.clear();
		palco.fazerNoServidor(p -> List.copyOf(Notas.de(p)).forEach(n -> Notas.atender(p, new Notas.Mexer(n, false))));
		palco.semNinguem();
	}

	private static boolean escolhido(net.minecraft.client.Minecraft mc, String comeco) {
		return ((TelaMapa) mc.screen).testeTeclado().startsWith(comeco);
	}

	private void opcoes() {
		palco.comando("effect give @p speed 30 0");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaSons(null, TelaSons.Parte.MAPA)));
		palco.esperar(12);
		Ponteiro.mover(palco, 2, 2);
		palco.foto("10_opcoes");
		palco.fazerNoCliente(mc -> Opcoes.mapinhaCoordenadas(true));
		Ponteiro.clicar(palco, centro(1, 1));
		palco.conferirIgual(Opcoes.Canto.CIMA_DIREITA, palco.noCliente(mc -> Opcoes.mapinhaCanto()), "o canto muda");
		palco.foto("10_opcoes_direita");
		Ponteiro.clicar(palco, centro(2, 2));
		palco.conferirIgual(96, palco.noCliente(mc -> Mapinha.lado()), "o tamanho muda");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(12);
		palco.foto("10_direita_com_efeito");
		palco.fazerNoCliente(mc -> Opcoes.mapinhaCanto(Opcoes.Canto.BAIXO_DIREITA));
		palco.esperar(3);
		palco.foto("10_embaixo");
		palco.fazerNoCliente(mc -> {
			normal();
			mc.setScreen(new TelaSons(null));
		});
		palco.esperar(3);
		palco.foto("10_opcoes_sons");
		Ponteiro.emIngles(palco, p -> {
			p.fazerNoCliente(mc -> mc.setScreen(new TelaSons(null)));
			p.esperar(12);
			p.foto("10_ingles_sons");
			p.fazerNoCliente(mc -> mc.setScreen(new TelaSons(null, TelaSons.Parte.MAPA)));
			p.esperar(12);
			Ponteiro.mover(p, centro(1, 2));
			p.foto("10_ingles_mapa");
		});
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("effect clear @p");
	}

	private double[] centro(int linha, int i) {
		return palco.noCliente(mc -> ((TelaSons) mc.screen).centro(linha, i));
	}

	// ---------------------------------------------------------------- o Nether e o chão guardado

	private void nether() {
		palco.comando("setblock 6 -61 6 gold_block");
		palco.conferir(palco.esperarAte(100, () -> palco.noCliente(mc -> Mapa.visto(6, 6))), "o chão de casa está no mapa");
		palco.esperar(60);
		final BufferedImage antes = foto("11_antes_do_nether");
		// uma sala dentro da pedra: chão de madeira embaixo e teto de pedra em cima
		palco.comando("execute in the_nether run forceload add -24 -24 24 24");
		palco.conferir(palco.esperarComFolga(() -> palco.noServidor(p -> {
			final ServerLevel nether = p.level().getServer().getLevel(Level.NETHER);
			return BlockPos.betweenClosedStream(-24 >> 4, 0, -24 >> 4, 24 >> 4, 0, 24 >> 4).allMatch(c -> nether.isPositionEntityTicking(new BlockPos(c.getX() << 4, 60, c.getZ() << 4)));
		})), "o lugar da sala, no Nether, carregou");
		palco.comando("execute in the_nether run fill -20 59 -20 20 59 20 oak_planks");
		palco.comando("execute in the_nether run fill -20 60 -20 20 66 20 air");
		palco.comando("execute in the_nether run fill -20 67 -20 20 67 20 netherrack");
		palco.comando("execute in the_nether run tp @p 0.5 60 0.5 180 0");
		palco.comando("execute in the_nether run forceload remove all");
		palco.conferir(palco.esperarComFolga(() -> palco.noCliente(mc -> mc.level.dimension() == Level.NETHER && Mapa.chaoEmDia() && Mapa.visto(0, 0))), "o Nether também tem mapa");
		palco.esperar(120);
		palco.foto("11_nether");
		palco.conferir(palco.noCliente(mc -> Mapa.visto(15, 15)), "a sala está no mapa, e não o teto dela");
		palco.fazerNoCliente(mc -> palco.log("cor do chão da sala: " + Integer.toHexString(Mapa.cor(0, 0)) + ", do lado de fora: " + Integer.toHexString(Mapa.cor(40, 40))));
		tecla(Mapa.TECLA_MAPA);
		palco.esperar(20);
		palco.foto("11_nether_grande");
		palco.fazerNoCliente(mc -> mc.setScreen(null));

		// de volta: o que já se viu aparece antes de qualquer pedaço do mundo chegar
		palco.comando("execute in the_nether run fill -20 59 -20 20 67 20 netherrack");
		palco.comando("execute in overworld run tp @p 0.5 -60 0.5 180 0");
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> mc.level.dimension() == Level.OVERWORLD && Mapa.visto(6, 6) && Mapa.visto(-100, -100))), "de volta, o chão guardado aparece");
		palco.chegar();
		palco.esperar(60);
		final BufferedImage depois = foto("11_de_volta");
		int iguais = 0, total = 0;
		for (int x = 40; x < 130; x++)
			for (int y = 50; y < 140; y++) {
				total++;
				if (antes.getRGB(x, y) == depois.getRGB(x, y))
					iguais++;
			}
		palco.conferir(iguais > total * 95 / 100, "e o mapinha é o mesmo de antes: " + 100 * iguais / total + "% dos pixels");
		palco.comando("setblock 6 -61 6 grass_block");
	}

	/** No servidor dedicado: anda, sai, entra de novo e o chão visto continua lá, mesmo longe do que está carregado. */
	private void sairEVoltar() {
		palco.bando("taturico:12"); // quem entra sem galeto cai na escolha do primeiro
		ir(0.5, 0.5);
		palco.conferir(palco.esperarComFolga(() -> palco.noCliente(mc -> Mapa.chaoEmDia() && Mapa.visto(0, 0))), "o chão do começo está no mapa");
		final int cor = palco.noCliente(mc -> Mapa.cor(3, 3));
		ir(600.5, 0.5);
		palco.chegar();
		palco.conferir(palco.esperarComFolga(() -> palco.noCliente(mc -> Mapa.chaoEmDia() && Mapa.visto(600, 0))), "o de longe também");
		palco.fazerNoServidor(p -> Notas.atender(p, new Notas.Mexer(new Nota(Level.OVERWORLD, new BlockPos(610, -60, 0), "Roça", 1), true)));
		Rede.sair();
		palco.esperar(12);
		palco.conferir(palco.noCliente(mc -> !Mapa.pronto() && Mapa.marcos().isEmpty()), "fora do servidor, não há mapa nem marcas");
		Rede.entrar();
		palco.esperar(25);
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> Mapa.pronto() && Mapa.marcos().stream().anyMatch(m -> m.nome().getString().equals("Roça")))), "de volta, a marca está no mapa");
		tecla(Mapa.TECLA_MAPA);
		palco.conferirIgual("TelaMapa", palco.tela(), "o mapa abre");
		for (int i = 0; i < 12; i++)
			palco.contexto.getInput().scroll(-1);
		for (int i = 0; i < 3; i++)
			palco.contexto.getInput().pressKey(InputConstants.KEY_LEFT);
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> Mapa.visto(3, 3))), "o chão do começo, a 600 blocos daqui, veio do disco");
		palco.conferirIgual(cor, palco.noCliente(mc -> Mapa.cor(3, 3)), "com a mesma cor");
		palco.esperar(30);
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		palco.foto("dedicado_voltou");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoServidor(p -> List.copyOf(Notas.de(p)).forEach(n -> Notas.atender(p, new Notas.Mexer(n, false))));
	}
}
