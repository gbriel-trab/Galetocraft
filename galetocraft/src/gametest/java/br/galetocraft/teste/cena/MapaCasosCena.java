package br.galetocraft.teste.cena;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import br.galetocraft.client.Opcoes;
import br.galetocraft.client.mapa.AcessoMapa;
import br.galetocraft.client.mapa.Figuras.Marca;
import br.galetocraft.client.mapa.Filtro;
import br.galetocraft.client.mapa.Icones.Alvo;
import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.mapa.Mapinha;
import br.galetocraft.client.mapa.Marco;
import br.galetocraft.client.mapa.Rumo;
import br.galetocraft.client.tela.AcessoTelas;
import br.galetocraft.client.tela.GuiaNaTela;
import br.galetocraft.client.tela.TelaMapa;
import br.galetocraft.client.tela.TelaNota;
import br.galetocraft.client.tela.TimeNaTela;
import br.galetocraft.comercio.Comercio;
import br.galetocraft.comercio.Noticias;
import br.galetocraft.galista.Aparencia;
import br.galetocraft.galista.DadosGalista;
import br.galetocraft.galista.GalistaEntity;
import br.galetocraft.galista.Galistas;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.MapaRede;
import br.galetocraft.mapa.Notas;
import br.galetocraft.mapa.Notas.Nota;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.teste.mixin.GuiAcesso;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.AcessoVilas;
import br.galetocraft.vila.Vila;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.gui.components.debug.DebugScreenProfile;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O mapa quando duas coisas se encontram: o jogador cai e renasce com galetos em volta, o rival é de outro, o galista vem andando, a
 * vila de que ele só ouviu falar, o placar e as legendas no canto do mapinha, só o teclado, as quatro escalas da tela com o mapinha
 * girando, recarregar os recursos, fechar o jogo com muito chão por gravar e trocar de servidor sem a conexão cair.
 */
public final class MapaCasosCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		final String lingua = palco.lingua("pt_br");
		final int longe = palco.noCliente(mc -> mc.options.renderDistance().get());
		palco.fazerNoCliente(mc -> MapaCena.normal());
		MapaCena.longe(palco, 8);
		palco.bando("taturico:12");
		MapaCena.conhece(palco, "taturico", "vagalo", "axococo");
		parte("renascer", this::renascer);
		parte("onde caiu", this::ondeCaiu);
		parte("rivais", this::rivais);
		parte("pegar quem seguia", this::pegarQuemSeguia);
		parte("galista", this::galista);
		parte("vila de ouvir falar", this::vilaDeOuvirFalar);
		parte("cantos", this::cantos);
		parte("linhas do F3", this::linhasDoF3);
		parte("teclado", this::teclado);
		parte("marca longe", this::marcaLonge);
		parte("inglês", this::ingles);
		parte("escalas", this::escalas);
		parte("recarregar", this::recarregar);
		parte("fechar o jogo", this::fecharOJogo);
		palco.fazerNoCliente(mc -> MapaCena.normal());
		MapaCena.longe(palco, longe);
		parte("outro servidor", this::outroServidor);
		parte("janela pequena", this::janelaPequena);
		palco.lingua(lingua);
	}

	/** Uma parte que para no meio não leva as outras junto. */
	private void parte(String nome, Runnable oQue) {
		palco.log("--- " + nome);
		try {
			oQue.run();
		} catch (RuntimeException | AssertionError e) {
			e.printStackTrace(System.out);
			palco.conferir(false, nome + ": parou no meio: " + e);
			palco.foto("parou_" + nome.replace(' ', '_'));
		}
		palco.fazerNoCliente(mc -> Rumo.parar());
		palco.limpar();
	}

	// ---------------------------------------------------------------- atalhos

	/** O jogador neste lugar, olhando para o norte, já visto pelos dois lados. */
	private void ir(double x, double z) {
		palco.comando("tp @p " + x + " -60 " + z + " 180 0");
		palco.chegar();
		palco.esperarAte(100, () -> palco.noCliente(mc -> Math.hypot(mc.player.getX() - x, mc.player.getZ() - z) < 0.1));
		palco.esperar(3);
	}

	private @Nullable Alvo alvo(UUID id) {
		return palco.noCliente(mc -> Mapinha.alvos().stream().filter(a -> a.grupo() != null && a.grupo().quem().quem.getUUID().equals(id)).findFirst().orElse(null));
	}

	private static @Nullable Marco marco(String tipo) {
		return Mapa.marcos().stream().filter(m -> m.tipo().equals(tipo)).findFirst().orElse(null);
	}

	private boolean seguindo(String tipo) {
		return palco.noCliente(mc -> marco(tipo) != null && Rumo.ehEste(marco(tipo)));
	}

	private BufferedImage foto(String nome) {
		return MapaCena.ler(palco.contexto.takeScreenshot("mapacasos_" + nome));
	}

	private void tecla(int qual) {
		palco.contexto.getInput().pressKey(qual);
		palco.esperar(2);
	}

	// ---------------------------------------------------------------- os galetos

	/** Quem renasce ali perto recebe de novo os mesmos galetos, com os mesmos números: o desenho não pode ficar com os de antes. */
	private void renascer() {
		ir(0.5, 0.5);
		final UUID a = MapaCena.parado(palco, "taturico:12", 14.5, 0.5), b = MapaCena.parado(palco, "vagalo:9", 0.5, -20.5);
		palco.esperar(15);
		palco.conferir(alvo(a) != null && alvo(b) != null, "os dois galetos estão no mapinha");
		palco.fazerNoCliente(mc -> Rumo.seguir(alvoDe(a)));
		palco.esperar(3);
		palco.conferirIgual(14, palco.noCliente(mc -> AcessoMapa.falta(mc.player)), "seguindo um deles, faltam 14 blocos");
		final int numero = palco.noServidor(p -> RinhaNoPalco.achar(p, a).getId());
		palco.comando("spawnpoint @p 0 -60 0"); // sem isto ele renasce num ponto sorteado, às vezes ao lado do que segue: aí chegou, e não segue mais
		palco.comando("kill @p");
		palco.conferir(palco.esperarAte(100, () -> palco.noCliente(mc -> mc.screen instanceof DeathScreen)), "ele caiu");
		palco.fazerNoCliente(mc -> mc.player.respawn());
		int sem = 0;
		for (int i = 0; i < 200 && !palco.noCliente(mc -> mc.player.isAlive() && mc.screen == null); i++) {
			if (palco.noCliente(mc -> mc.level.getEntity(numero) == null))
				sem++;
			palco.esperar(1);
		}
		while (sem < 200 && palco.noCliente(mc -> mc.level.getEntity(numero) == null)) {
			sem++;
			palco.esperar(1);
		}
		palco.log("o galeto ficou " + sem + " tiques fora do jogo de quem renasceu");
		palco.fazerNoServidor(p -> RinhaNoPalco.achar(p, a).setPos(24.5, -60, 18.5));
		ir(0.5, 0.5);
		palco.esperar(20);
		palco.conferir(palco.noCliente(mc -> Mapa.radar().vistos().size() == 2 && Mapa.radar().vistos().stream().allMatch(AcessoMapa::vivo)), "todo desenho é de um galeto que está ali");
		final double v = palco.noCliente(mc -> Mapinha.zoom().vezes());
		final Alvo agora = alvo(a);
		palco.conferir(agora != null && Math.abs(agora.onde().x() - 24 * v) <= 1.5 && Math.abs(agora.onde().y() - 18 * v) <= 1.5, "ele andou depois disso, e o desenho foi junto: " + (agora == null ? null : agora.onde()));
		palco.conferirIgual(30, palco.noCliente(mc -> AcessoMapa.falta(mc.player)), "e a distância até o que ele segue também");
		foto("1_renasceu");
	}

	private static br.galetocraft.client.mapa.Radar.Visto alvoDe(UUID id) {
		return Mapa.radar().vistos().stream().filter(v -> v.quem.getUUID().equals(id)).findFirst().orElseThrow();
	}

	private static void venceu(ServerPlayer jogador, UUID quem, ServerPlayer p, EventosRinha.Fim fim) {
		final var g = RinhaNoPalco.achar(p, quem);
		EventosRinha.TERMINOU.invoker().terminou(new EventosRinha.Resultado(jogador, null, fim, List.of(), List.of(g.dadosEspecie()), g.individuo().nivel(), g, 5));
	}

	/** O anel vermelho quer dizer "o seu rival": o de outro jogador, que ninguém mais pode desafiar nem capturar, não aparece. */
	private void rivais() {
		ir(0.5, 0.5);
		final UUID meu = MapaCena.parado(palco, "axococo:20", -20.5, -10.5), dele = MapaCena.parado(palco, "taturico:25", 20.5, -10.5);
		palco.fazerNoServidor(p -> {
			venceu(p, meu, p, EventosRinha.Fim.DERROTA);
			venceu(FakePlayer.get((ServerLevel) p.level(), new GameProfile(UUID.nameUUIDFromBytes("zeca".getBytes()), "Zeca")), dele, p, EventosRinha.Fim.DERROTA);
		});
		palco.conferir(palco.noServidor(p -> RinhaNoPalco.achar(p, meu).papel().rival() && RinhaNoPalco.achar(p, dele).papel().rival()), "cada um tem o seu rival");
		palco.esperar(25);
		palco.conferir(alvo(meu) != null && alvo(meu).grupo().quem().marca == Marca.RIVAL, "o do jogador tem o anel vermelho");
		palco.conferir(alvo(dele) == null, "o do Zeca não aparece no mapa dele: " + (alvo(dele) == null ? null : alvo(dele).grupo().quem().marca));
		foto("2_rivais");
		palco.fazerNoServidor(p -> venceu(p, meu, p, EventosRinha.Fim.VITORIA));
		palco.esperar(15);
		palco.conferir(alvo(meu) != null && alvo(meu).grupo().quem().marca == Marca.VENCIDO, "vencida a revanche, o anel dele é de palha");
		foto("2_vencido");
	}

	/** O lugar da queda fica no mapa até ele voltar lá. Do fundo do vazio ninguém volta: passar por cima já vale. */
	private void ondeCaiu() {
		cair(-40.5, -20);
		ir(-40.5, 40.5);
		palco.esperar(90);
		palco.conferir(palco.noCliente(mc -> marco("queda") != null), "quem caiu 40 blocos acima dali ainda não voltou ao lugar: ele continua no mapa");
		cair(40.5, -140);
		palco.conferir(palco.esperarAte(120, () -> palco.noCliente(mc -> marco("queda") != null && marco("queda").onde().getX() == 40)), "quem caiu no vazio também tem o lugar no mapa");
		ir(40.5, 40.5);
		palco.conferir(palco.esperarAte(120, () -> palco.noCliente(mc -> marco("queda") == null)), "e ele sai quando o jogador passa por cima");
	}

	private void cair(double x, double y) {
		palco.comando("tp @p " + x + " " + y + " 40.5");
		palco.comando("kill @p");
		palco.conferir(palco.esperarAte(100, () -> palco.noCliente(mc -> mc.screen instanceof DeathScreen)), "ele caiu em " + x + ", " + y);
		palco.fazerNoCliente(mc -> mc.player.respawn());
		palco.esperarAte(200, () -> palco.noCliente(mc -> mc.player.isAlive() && mc.screen == null));
		palco.esperar(5);
	}

	/** Quem pega o galeto que seguia lê que ele veio, e não que o que ele seguia "não está mais lá". */
	private void pegarQuemSeguia() {
		ir(0.5, 0.5);
		final UUID id = MapaCena.parado(palco, "taturico:5", 0.5, -11);
		palco.esperar(15);
		palco.fazerNoCliente(mc -> Rumo.seguir(alvoDe(id)));
		palco.esperar(3);
		palco.conferirIgual(12, palco.noCliente(mc -> AcessoMapa.falta(mc.player)), "ele segue um galeto e já o alcança com a Pena");
		palco.comando("item replace entity @p weapon.mainhand with galetocraft:pena_captura");
		palco.conferir(PenaNoPalco.usar(palco, id, true) && palco.noServidor(p -> RinhaNoPalco.achar(p, id) == null), "a Pena o pega dali");
		palco.conferir(palco.noCliente(mc -> AcessoMapa.falta(mc.player)) < 0, "não há mais o que seguir");
		final String aviso = palco.noCliente(mc -> {
			final Component a = ((GuiAcesso) mc.gui).galetocraft$aviso();
			return a == null ? "" : a.getString();
		});
		palco.conferir(!aviso.isEmpty() && !aviso.equals(Textos.t("mapa.rumo.sumiu").getString()), "e a tela continua dizendo que ele veio: " + aviso);
		palco.comando("item replace entity @p weapon.mainhand with air");
		palco.bando("taturico:12");
	}

	// ---------------------------------------------------------------- os lugares

	/** O galista vem andando, e o lugar dele muda a cada dois segundos: quem o segue, ou está lendo o cartão dele, não o perde. */
	private void galista() {
		ir(0.5, 0.5);
		final GalistaEntity ele = palco.noServidor(p -> Galistas.testeChegar(p, new DadosGalista.Pessoa("Seu Zuza", Aparencia.VAQUEIRO),
				List.of(Palco.galeto("salambrasa:11", p.getRandom()), Palco.galeto("espinhoco:11", p.getRandom())), new Vec3(0.5, -60, -42.5)));
		palco.conferir(ele != null && palco.esperarAte(200, () -> palco.noCliente(mc -> marco("galista") != null)), "o galista que ele viu está no mapa");
		palco.fazerNoCliente(mc -> Rumo.seguir(marco("galista")));
		palco.contexto.getInput().pressKey(Mapa.TECLA_MAPA);
		palco.esperar(3);
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaMapa) mc.screen).naTela(marco("galista").meio().x, marco("galista").meio().z)));
		palco.conferir(cartao("parar"), "o cartão dele abre");
		final BlockPos antes = palco.noCliente(mc -> marco("galista").onde());
		palco.conferir(palco.esperarAte(120, () -> palco.noCliente(mc -> marco("galista") != null && !marco("galista").onde().equals(antes))), "ele anda, e o lugar no mapa anda com ele");
		palco.esperar(3);
		palco.conferir(seguindo("galista"), "quem o seguia continua seguindo");
		palco.conferir(cartao("parar"), "e o cartão continua aberto");
		foto("3_galista");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.conferir(palco.esperarAte(900, () -> !seguindo("galista")), "até ele chegar");
		palco.log("ele parou a " + palco.noServidor(p -> ele.distanceTo(p)) + " blocos: " + palco.noServidor(p -> ele.momento()));
	}

	/** O cartão aberto no mapa grande tem este botão? */
	private boolean cartao(String botao) {
		return palco.noCliente(mc -> mc.screen instanceof TelaMapa t && t.testeToque("cartao." + botao) != null);
	}

	/** A vila de que ele só ouviu falar fica no mapa até ele chegar lá: some ou vira a vila que ele achou, nunca no meio do caminho. */
	private void vilaDeOuvirFalar() {
		final var antes = Noticias.guia;
		final Vila perto = new Vila(new BlockPos(100, 70, 0), "fazenda", "vila", Component.literal("Curral da Lua"));
		Noticias.guia = (mundo, daqui, raio) -> perto;
		try {
			ir(0.5, 0.5);
			palco.fazerNoServidor(p -> {
				Comercio.testeEsquecer(p);
				Recados.testeEsquecer(p);
				AcessoVilas.achou(p, null);
			});
			palco.bando("taturico:12", "axococo:11", "pirococo:10");
			palco.conferir(palco.esperarAte(300, () -> palco.noCliente(mc -> marco("vila") != null)), "ele ouviu falar de uma vila, e ela está no mapa");
			palco.fazerNoCliente(mc -> Rumo.seguir(marco("vila")));
			for (int falta : new int[] { 55, 40, 25, 14 }) {
				ir(100.5 - falta, 0.5);
				palco.esperar(45);
				palco.conferir(palco.noCliente(mc -> marco("vila") != null) && seguindo("vila"), "a " + falta + " blocos da praça, fora da vila, ela continua no mapa e ele continua indo");
			}
			foto("4_vila");
			ir(94.5, 0.5);
			palco.esperar(45);
			palco.conferir(palco.noCliente(mc -> marco("vila") == null), "chegou, e lá não há vila nenhuma: a notícia sai do mapa");
		} finally {
			Noticias.guia = antes;
			palco.fazerNoServidor(p -> {
				Comercio.testeEsquecer(p);
				Recados.testeEsquecer(p);
				AcessoVilas.achou(p, null);
			});
			palco.bando("taturico:12");
		}
	}

	// ---------------------------------------------------------------- na tela

	/** Nos cantos da direita moram também o placar, os efeitos e as legendas do Minecraft: o mapinha não encosta em nenhum. */
	private void cantos() {
		ir(0.5, 0.5);
		palco.comando("scoreboard objectives add linhas dummy \"Feira do Terreiro\"");
		palco.comando("scoreboard objectives setdisplay sidebar linhas");
		palco.fazerNoCliente(mc -> Opcoes.mapinhaTamanho(2));
		int linhas = 0;
		for (int quer : new int[] { 4, 8, 15 }) {
			while (linhas < quer)
				palco.comando("scoreboard players set Linha" + ++linhas + " linhas " + linhas);
			for (boolean efeitos : new boolean[] { false, true }) {
				palco.comando(efeitos ? "effect give @p speed 60 0" : "effect clear @p");
				palco.esperar(12);
				for (Opcoes.Canto c : Opcoes.Canto.values()) {
					palco.fazerNoCliente(mc -> Opcoes.mapinhaCanto(c));
					palco.esperar(2);
					semEncostar(c + ", placar de " + quer + " linhas" + (efeitos ? " e efeitos" : ""), quer, false);
				}
			}
		}
		palco.fazerNoCliente(mc -> Opcoes.mapinhaCanto(Opcoes.Canto.CIMA_DIREITA));
		palco.esperar(2);
		foto("5_placar");
		palco.comando("effect clear @p");
		palco.comando("scoreboard objectives remove linhas");
		palco.fazerNoCliente(mc -> {
			mc.options.showSubtitles().set(true);
			Opcoes.mapinhaCanto(Opcoes.Canto.BAIXO_DIREITA);
		});
		palco.esperar(5);
		palco.comando("playsound minecraft:entity.chicken.ambient neutral @p");
		palco.comando("playsound minecraft:entity.cow.ambient neutral @p");
		palco.esperar(4);
		foto("5_legendas");
		semEncostar("BAIXO_DIREITA, com legendas", 0, true);
		palco.fazerNoCliente(mc -> mc.options.showSubtitles().set(false));
		palco.esperar(3);
		palco.conferir(palco.noCliente(mc -> Mapinha.meio()[0] > mc.getWindow().getGuiScaledWidth() / 2 && Mapinha.meio()[1] > mc.getWindow().getGuiScaledHeight() / 2), "sem nada ali, ele fica no canto que a pessoa escolheu");
	}

	/** O F3 deixa linhas na tela mesmo fechado (aqui, a da versão e as coordenadas): o mapinha, o time e o cartão do guia não mudam nem um pixel delas. */
	private void linhasDoF3() {
		ir(0.5, 0.5);
		palco.comando("tp @p 0.5 -60 0.5 180 90"); // olhando para o chão: atrás das linhas nada se mexe
		palco.comando("weather clear"); // nem a chuva da cena de antes
		palco.esperar(100);
		palco.fazerNoCliente(mc -> {
			Opcoes.mapinha(false);
			Opcoes.time(false);
			Opcoes.guia(false);
		});
		palco.esperar(10);
		final BufferedImage limpa = foto("5_sem_linhas");
		palco.fazerNoCliente(mc -> List.of(DebugScreenEntries.GAME_VERSION, DebugScreenEntries.PLAYER_POSITION, DebugScreenEntries.SYSTEM_SPECS)
				.forEach(l -> mc.debugEntries.setStatus(l, DebugScreenEntryStatus.ALWAYS_ON)));
		palco.esperar(3);
		final BufferedImage linhas = foto("5_linhas");
		palco.fazerNoCliente(mc -> {
			Opcoes.mapinha(true);
			Opcoes.time(true);
			Opcoes.guia(true);
		});
		palco.esperar(5);
		for (Opcoes.Canto c : List.of(Opcoes.Canto.CIMA_ESQUERDA, Opcoes.Canto.CIMA_DIREITA)) {
			palco.fazerNoCliente(mc -> Opcoes.mapinhaCanto(c));
			palco.esperar(3);
			final BufferedImage com = foto("5_linhas_e_mapinha_" + c.name().toLowerCase(Locale.ROOT));
			final int[] m = palco.noCliente(mc -> new int[] { Mapinha.meio()[0] - Mapinha.lado() / 2, Mapinha.lado(), mc.getWindow().getGuiScale() });
			int noCaminho = 0, tapadas = 0;
			for (int x = 0; x < limpa.getWidth(); x++)
				for (int y = 0; y < limpa.getHeight() / 2; y++)
					if (limpa.getRGB(x, y) != linhas.getRGB(x, y)) {
						if (x >= m[0] * m[2] && x < (m[0] + m[1]) * m[2] && y >= 10 * m[2])
							noCaminho++;
						if (com.getRGB(x, y) != linhas.getRGB(x, y))
							tapadas++;
					}
			palco.conferir(noCaminho > 2000, c + ": há linhas do F3 onde o mapinha costuma ficar, " + noCaminho + " pixels delas");
			palco.conferir(tapadas == 0, c + ": ele começa embaixo delas, sem tapar nenhuma: " + tapadas + " pixels");
			palco.conferir(palco.noCliente(mc -> TimeNaTela.testeLugar() != null && GuiaNaTela.testeLugar() != null), c + ": e o time e o guia continuam na tela");
		}
		palco.fazerNoCliente(mc -> {
			mc.debugEntries.loadProfile(DebugScreenProfile.DEFAULT);
			mc.debugEntries.save();
		});
	}


	/** O retângulo do mapinha com a plaquinha, contra os do Minecraft (as contas são as de Gui e SubtitleOverlay). */
	private void semEncostar(String quando, int linhas, boolean legendas) {
		final int[] m = palco.noCliente(mc -> {
			final int l = Mapinha.lado(), x = Mapinha.meio()[0] - l / 2, y = Mapinha.meio()[1] - l / 2;
			return new int[] { x, y, x + l, y + l + 9, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight() };
		});
		final int w = m[4], h = m[5];
		// só a coluna da direita interessa: o texto mais curto já entra 40 pontos na tela
		final boolean naDireita = m[2] > w - 40;
		final int pe = h / 2 + linhas * 9 / 3, topo = pe - linhas * 9 - 10;
		palco.conferir(linhas == 0 || !naDireita || m[3] <= topo || m[1] >= pe, "o mapinha não encosta no placar (" + quando + "): ele vai de " + m[1] + " a " + m[3] + ", o placar de " + topo + " a " + pe);
		palco.conferir(!legendas || !naDireita || m[3] <= h - 35 - 10 - 5 || m[1] >= h - 30, "nem nas legendas (" + quando + "): ele vai de " + m[1] + " a " + m[3] + " numa tela de " + h);
	}

	/** Só com o teclado: as setas levam o mapa até o lugar, o Enter abre o cartão do que está no meio, e o cartão também se usa por ele. */
	private void teclado() {
		ir(0.5, 0.5);
		palco.fazerNoServidor(p -> Notas.atender(p, new Notas.Mexer(new Nota(Level.OVERWORLD, new BlockPos(70, -60, -45), "Horta", 4), true)));
		palco.conferir(palco.esperarAte(100, () -> palco.noCliente(mc -> marco("nota") != null)), "há uma marca longe dali");
		Ponteiro.mover(palco, 2, 2);
		palco.contexto.getInput().pressKey(Mapa.TECLA_MAPA);
		palco.esperar(3);
		ateOMeio(70.5, -44.5);
		foto("6_teclado_mira");
		// o dedo demora no Enter: a segunda vez é a repetição da tecla
		final KeyEvent enter = new KeyEvent(InputConstants.KEY_RETURN, 0, 0);
		for (int i = 0; i < 2; i++) {
			palco.fazerNoCliente(mc -> mc.screen.keyPressed(enter));
			palco.esperar(2);
		}
		foto("6_teclado");
		palco.conferir(cartao("seguir") && cartao("mudar"), "Enter abre o cartão da marca que está no meio do mapa, e segurar a tecla não aperta o primeiro botão");
		palco.fazerNoCliente(mc -> mc.screen.keyReleased(enter));
		for (int i = 0; i < 6 && !palco.noCliente(mc -> ((TelaMapa) mc.screen).testeTeclado()).equals("cartao.seguir"); i++)
			tecla(InputConstants.KEY_DOWN);
		tecla(InputConstants.KEY_RETURN);
		palco.conferir(seguindo("nota"), "e dá para escolher Seguir sem o mouse");
		tecla(InputConstants.KEY_ESCAPE);
		palco.conferirIgual("TelaMapa", palco.tela(), "Esc fecha só o cartão");
		// de volta ao mapa: um ponto do chão
		for (int i = 0; i < 4; i++)
			tecla(InputConstants.KEY_LEFT);
		tecla(InputConstants.KEY_RETURN);
		palco.conferir(cartao("marcar"), "no chão vazio, Enter oferece marcar aquele lugar");
		foto("6_teclado_chao");
		tecla(InputConstants.KEY_RETURN);
		palco.conferirIgual("TelaNota", palco.tela(), "e Enter de novo abre a marca nova");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		// depois de passar pelos botões, W A S D volta a andar pelo mapa
		palco.contexto.getInput().pressKey(Mapa.TECLA_MAPA);
		palco.esperar(3);
		tecla(InputConstants.KEY_TAB);
		final double[] parado = naTela(0.5, 0.5);
		tecla(InputConstants.KEY_D);
		palco.conferir(naTela(0.5, 0.5)[0] < parado[0] - 10, "depois do Tab, W A S D ainda andam pelo mapa");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		semMarcas();
	}

	/** No chão que não está carregado, a marca nova fica na altura de quem a pôs, e não inventa o bioma dali. */
	private void marcaLonge() {
		ir(0.5, 0.5);
		palco.fazerNoCliente(mc -> mc.setScreen(AcessoTelas.mapa(new BlockPos(3000, -60, 3000))));
		palco.esperar(3);
		Ponteiro.clicar(palco, naTela(3000.5, 3000.5));
		palco.conferir(cartao("marcar"), "o chão longe dali também se marca");
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaMapa) mc.screen).testeToque("cartao.marcar")));
		palco.conferirIgual("TelaNota", palco.tela(), "a marca nova");
		palco.conferirIgual("", palco.noCliente(mc -> ((TelaNota) mc.screen).caixa().getValue()), "o jogo não sabe que bioma há lá: ela nasce sem nome");
		palco.contexto.getInput().pressKey(InputConstants.KEY_RETURN);
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> Notas.de(p).size() == 1)), "Enter guarda");
		final Nota nova = palco.noServidor(p -> Notas.de(p).getLast());
		palco.conferir(Math.abs(nova.onde().getX() - 3000) <= 2 && Math.abs(nova.onde().getZ() - 3000) <= 2 && nova.onde().getY() == -60, "ela fica na altura do jogador, e não no fundo do mundo: " + nova.onde());
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		semMarcas();
	}

	/** Quem encolhe a janela até ela ficar menor do que o cartão continua jogando. */
	private void janelaPequena() {
		ir(0.5, 0.5);
		palco.fazerNoServidor(p -> Notas.atender(p, new Notas.Mexer(new Nota(Level.OVERWORLD, new BlockPos(20, -60, -10), "Horta", 4), true)));
		palco.conferir(palco.esperarAte(100, () -> palco.noCliente(mc -> marco("nota") != null)), "há uma marca perto dali");
		palco.contexto.getInput().pressKey(Mapa.TECLA_MAPA);
		palco.esperar(3);
		Ponteiro.clicar(palco, naTela(20.5, -9.5));
		palco.conferir(cartao("mudar"), "o cartão dela abre");
		final int[] antes = palco.noCliente(mc -> new int[] { mc.getWindow().getScreenWidth(), mc.getWindow().getScreenHeight() });
		for (int[] t : new int[][] { { 500, 150 }, { 180, 400 }, { 90, 60 } }) {
			palco.contexto.getInput().resizeWindow(t[0], t[1]);
			palco.esperar(4);
			palco.conferirIgual("TelaMapa", palco.tela(), "numa janela de " + t[0] + " por " + t[1] + " o mapa continua aberto");
		}
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoCliente(mc -> Opcoes.mapinhaCoordenadas(true));
		palco.esperar(4);
		palco.conferirIgual("nenhuma", palco.tela(), "e o mapinha com as coordenadas também cabe na mais estreita");
		palco.contexto.getInput().resizeWindow(antes[0], antes[1]);
		palco.esperar(4);
		palco.fazerNoCliente(mc -> MapaCena.normal());
		semMarcas();
	}

	/** Em inglês, na tela pequena: fotos do mapinha, do mapa, dos cartões, das opções e da marca, para olhar. */
	private void ingles() {
		ir(0.5, 0.5);
		MapaCena.conhece(palco, "taturico", "quetzalcoco");
		MapaCena.parado(palco, "taturico:12", 20.5, 12.5);
		MapaCena.parado(palco, "quetzalcoco:80", -30.5, 20.5);
		palco.fazerNoServidor(p -> Notas.atender(p, new Notas.Mexer(new Nota(Level.OVERWORLD, new BlockPos(20, -60, -10), "Wooded Badlands Plateau of the Old King", 4), true)));
		palco.conferir(palco.esperarAte(100, () -> palco.noCliente(mc -> marco("nota") != null)), "há uma marca de nome comprido");
		Ponteiro.emIngles(palco, q -> {
			palco.fazerNoCliente(mc -> {
				MapaCena.normal();
				Opcoes.mapinhaCoordenadas(true);
				Rumo.seguir(marco("nota"));
			});
			palco.esperar(12);
			foto("9_ingles_mapinha");
			palco.contexto.getInput().pressKey(Mapa.TECLA_MAPA);
			palco.esperar(12);
			Ponteiro.clicar(palco, naTela(20.5, -9.5));
			Ponteiro.mover(palco, 2, 2);
			palco.conferir(cartao("mudar"), "o cartão da marca");
			foto("9_ingles_marca");
			tecla(InputConstants.KEY_ESCAPE);
			Ponteiro.clicar(palco, naTela(20.5, 12.5));
			Ponteiro.mover(palco, 2, 2);
			palco.conferir(cartao("seguir"), "o cartão do galeto");
			foto("9_ingles_galeto");
			tecla(InputConstants.KEY_ESCAPE);
			Ponteiro.clicar(palco, naTela(60.5, 40.5));
			palco.conferir(cartao("marcar"), "o cartão do chão");
			foto("9_ingles_chao");
			Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaMapa) mc.screen).testeToque("cartao.marcar")));
			palco.conferirIgual("TelaNota", palco.tela(), "a marca nova");
			foto("9_ingles_nova");
			palco.fazerNoCliente(mc -> mc.setScreen(null));
		});
		palco.fazerNoCliente(mc -> MapaCena.normal());
		semMarcas();
	}

	private void semMarcas() {
		palco.fazerNoServidor(p -> List.copyOf(Notas.de(p)).forEach(n -> Notas.atender(p, new Notas.Mexer(n, false))));
	}

	private double[] naTela(double x, double z) {
		return palco.noCliente(mc -> ((TelaMapa) mc.screen).naTela(x, z));
	}

	/** Aperta as setas até este ponto do mundo ficar o mais perto que elas conseguem do meio do papel. */
	private void ateOMeio(double x, double z) {
		final double[] meio = palco.noCliente(mc -> new double[] { (11 + mc.getWindow().getGuiScaledWidth() - 11 - 22 - 4) / 2, (21 + mc.getWindow().getGuiScaledHeight() - 11 - 24 - 3) / 2 });
		for (int i = 0; i < 60; i++) {
			final double[] a = naTela(x, z);
			final double dx = a[0] - meio[0], dy = a[1] - meio[1];
			if (Math.abs(dx) <= 12 && Math.abs(dy) <= 12)
				return;
			tecla(Math.abs(dx) > 12 ? dx > 0 ? InputConstants.KEY_RIGHT : InputConstants.KEY_LEFT : dy > 0 ? InputConstants.KEY_DOWN : InputConstants.KEY_UP);
		}
	}

	/** Em cada escala da tela, com o norte em cima e girando: a figura está pintada onde a conta feita aqui, de fora, diz. */
	private void escalas() {
		ir(0.5, 0.5);
		MapaCena.parado(palco, "taturico:12", 18.5, -9.5);
		palco.esperar(12);
		final int antes = palco.noCliente(mc -> mc.options.guiScale().get());
		Ponteiro.telaGrande(palco, () -> {
			for (int escala = 1; escala <= 4; escala++)
				for (boolean gira : new boolean[] { false, true }) {
					final int e = escala;
					final Opcoes.Canto canto = Opcoes.Canto.values()[(e + (gira ? 1 : 0)) % 3];
					final float olha = gira ? 37 : 180;
					palco.comando("tp @p 0.5 -60 0.5 " + olha + " 0");
					palco.fazerNoCliente(mc -> {
						mc.options.guiScale().set(e);
						mc.resizeDisplay();
						Opcoes.mapinhaGira(gira);
						Opcoes.mapinhaCanto(canto);
						Opcoes.mapinhaTamanho(e % 3);
					});
					palco.esperar(12);
					palco.conferirIgual(e, palco.noCliente(mc -> mc.getWindow().getGuiScale()), "a tela está na escala " + e);
					final BufferedImage com = foto("7_escala_" + e + (gira ? "_girando" : ""));
					palco.fazerNoCliente(mc -> Filtro.GALETOS.mudar());
					palco.esperar(12);
					final BufferedImage sem = foto("7_escala_" + e + "_sem");
					palco.fazerNoCliente(mc -> Filtro.GALETOS.mudar());
					palco.esperar(12);
					final double[] veio = mudou(com, sem);
					// 18 blocos para o leste e 10 para o norte; em cima do mapinha fica o norte ou a frente de quem olha
					final double giro = Math.toRadians(gira ? olha : 180), v = palco.noCliente(mc -> Mapinha.zoom().vezes());
					final double x = (-Math.cos(giro) * 18 - Math.sin(giro) * -10) * v, y = -(-Math.sin(giro) * 18 + Math.cos(giro) * -10) * v;
					palco.conferir(veio != null && Math.hypot(veio[0] - x, veio[1] - y) <= 2 * e, "na escala " + e + ", " + canto + (gira ? ", girando" : "") + ", ele está pintado no lugar certo: "
							+ (veio == null ? "nada mudou" : Math.round(veio[0]) + " " + Math.round(veio[1])) + ", a conta dá " + Math.round(x) + " " + Math.round(y));
				}
		});
		palco.fazerNoCliente(mc -> {
			mc.options.guiScale().set(antes);
			mc.resizeDisplay();
			MapaCena.normal();
		});
		palco.esperar(3);
	}

	/** O meio do que mudou dentro do mapinha de uma foto para a outra, em pixels a partir do meio dele; null se nada mudou. */
	private double @Nullable [] mudou(BufferedImage a, BufferedImage b) {
		final int[] m = palco.noCliente(mc -> new int[] { Mapinha.meio()[0], Mapinha.meio()[1], Mapinha.lado() / 2 - 7, mc.getWindow().getGuiScale() });
		final int cx = m[0] * m[3], cy = m[1] * m[3], raio = m[2] * m[3];
		double x = 0, y = 0;
		int quantos = 0;
		for (int dx = -raio; dx <= raio; dx++)
			for (int dy = -raio; dy <= raio; dy++)
				if (dx * dx + dy * dy <= raio * raio && a.getRGB(cx + dx, cy + dy) != b.getRGB(cx + dx, cy + dy)) {
					x += dx;
					y += dy;
					quantos++;
				}
		return quantos == 0 ? null : new double[] { x / quantos, y / quantos };
	}

	// ---------------------------------------------------------------- o que se perde

	/** F3+T: as texturas nascem de novo, e o mapinha continua igual. */
	private void recarregar() {
		ir(0.5, 0.5);
		MapaCena.parado(palco, "taturico:12", 18.5, -9.5);
		palco.conferir(palco.esperarComFolga(() -> palco.noCliente(mc -> Mapa.chaoEmDia())), "o chão está em dia");
		palco.esperar(30);
		final BufferedImage antes = foto("8_antes");
		final var recarga = palco.noCliente(mc -> mc.reloadResourcePacks());
		palco.contexto.waitFor(mc -> recarga.isDone() && mc.getOverlay() == null, 2400);
		palco.esperar(30);
		final BufferedImage depois = foto("8_depois");
		final int[] m = palco.noCliente(mc -> new int[] { Mapinha.meio()[0], Mapinha.meio()[1], Mapinha.lado() / 2, mc.getWindow().getGuiScale() });
		int iguais = 0, total = 0;
		for (int dx = -m[2] * m[3]; dx < m[2] * m[3]; dx++)
			for (int dy = -m[2] * m[3]; dy < m[2] * m[3]; dy++)
				if (dx * dx + dy * dy < Math.pow((m[2] - 1) * m[3], 2)) {
					total++;
					if (antes.getRGB(m[0] * m[3] + dx, m[1] * m[3] + dy) == depois.getRGB(m[0] * m[3] + dx, m[1] * m[3] + dy))
						iguais++;
				}
		palco.conferir(iguais > total * 98 / 100, "recarregados os recursos, o mapinha é o mesmo: " + 100 * iguais / total + "% dos pixels");
	}

	/** Quem fecha a janela não perde o chão que ainda não foi para o disco. */
	private void fecharOJogo() {
		final int folhas = 20;
		palco.fazerNoCliente(mc -> IntStream.range(0, folhas).forEach(i -> AcessoMapa.pintar(5000 + i, 77)));
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> IntStream.range(0, folhas).allMatch(i -> AcessoMapa.pintar(5000 + i, 77)))), "há chão novo em " + folhas + " folhas");
		final int gravadas = palco.noCliente(mc -> {
			ClientLifecycleEvents.CLIENT_STOPPING.invoker().onClientStopping(mc);
			return gravadas(mc.gameDirectory.toPath().resolve("galetocraft_mapa"));
		});
		palco.conferirIgual(folhas, gravadas, "quando o jogo acaba de fechar, todas já estão no disco");
		palco.conferir(palco.esperarAte(100, () -> palco.noCliente(mc -> Mapa.pronto())), "e o mapa volta a abrir");
	}

	private static int gravadas(Path pasta) {
		try (Stream<Path> tudo = Files.walk(pasta)) {
			return (int) tudo.filter(f -> f.getFileName().toString().matches("50\\d\\d_77\\.png")).count();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/**
	 * Um servidor de vários mundos manda o jogador para outro sem a conexão cair: ela só volta para a sala de espera. O que vem depois
	 * pode nem ter o mod, e o chão dele não pode ir parar no mapa do primeiro.
	 */
	private void outroServidor() {
		palco.conferir(palco.noCliente(mc -> Mapa.pronto()), "neste servidor há mapa");
		final var ouvinte = palco.noCliente(mc -> ClientPlayNetworking.unregisterGlobalReceiver(MapaRede.Mundo.TIPO.id()));
		palco.conferir(ouvinte != null, "o outro não conta que mundo é");
		try {
			passar();
			palco.esperar(40);
			palco.conferir(palco.noCliente(mc -> !Mapa.pronto()), "no servidor sem o mod, nada de pintar no mapa do outro");
			palco.conferir(palco.noCliente(mc -> Mapa.lugares().isEmpty() || !Mapa.pronto()), "nem os lugares de lá");
		} finally {
			palco.fazerNoCliente(mc -> religar(ouvinte));
		}
		passar();
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> Mapa.pronto())), "de volta ao primeiro, o mapa dele abre");
	}

	@SuppressWarnings("unchecked")
	private static void religar(ClientPlayNetworking.PlayPayloadHandler<?> ouvinte) {
		ClientPlayNetworking.registerGlobalReceiver(MapaRede.Mundo.TIPO, (ClientPlayNetworking.PlayPayloadHandler<MapaRede.Mundo>) ouvinte);
	}

	/** O servidor manda o jogador de volta para a sala de espera e, dali, para o mundo de novo. */
	private void passar() {
		palco.fazerNoServidor(p -> p.connection.switchToConfig());
		final boolean esperando = palco.esperarAte(200, () -> palco.servidor.computeOnServer(s -> sala(s) != null));
		palco.conferir(esperando, "o jogador está entre um servidor e outro");
		palco.servidor.runOnServer(s -> sala(s).returnToWorld());
		palco.conferir(palco.esperarAte(400, () -> palco.noCliente(mc -> mc.level != null && mc.player != null && mc.screen == null)
				&& palco.servidor.computeOnServer(s -> !s.getPlayerList().getPlayers().isEmpty())), "ele entrou no outro");
	}

	private static @Nullable ServerConfigurationPacketListenerImpl sala(net.minecraft.server.MinecraftServer s) {
		return s.getConnection().getConnections().stream().map(c -> c.getPacketListener()).filter(ServerConfigurationPacketListenerImpl.class::isInstance)
				.map(ServerConfigurationPacketListenerImpl.class::cast).findFirst().orElse(null);
	}
}
