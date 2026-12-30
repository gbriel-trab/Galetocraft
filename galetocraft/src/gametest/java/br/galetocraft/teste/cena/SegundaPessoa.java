package br.galetocraft.teste.cena;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.StreamSupport;

import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.tela.TelaBase;
import br.galetocraft.client.tela.TelaInicial;
import br.galetocraft.client.tela.TelaNome;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.client.tela.TelaTroca;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.teste.mixin.GuiAcesso;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;

/**
 * A segunda pessoa de uma prova com duas ({@link DoisCena}): outro Minecraft, aberto ao mesmo tempo, que entra pela rede no servidor da
 * primeira e faz o que ela manda. As ordens e as respostas são arquivos numa pasta das duas (GALETO_DOIS).
 */
@SuppressWarnings("UnstableApiUsage")
public final class SegundaPessoa {
	/** Quantos tiques se espera a outra: ela pode estar abrindo o mundo. */
	private static final int PACIENCIA = 8000;

	private SegundaPessoa() {}

	static Path pasta() {
		return Path.of(System.getenv("GALETO_DOIS"));
	}

	static void escrever(String nome, String texto) {
		try {
			final Path pronto = pasta().resolve(nome), rascunho = pasta().resolve(nome + ".tmp");
			Files.writeString(rascunho, texto);
			Files.move(rascunho, pronto, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	static String ler(String nome) {
		try {
			return Files.readString(pasta().resolve(nome));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	public static List<String> rodar(ClientGameTestContext contexto) {
		final Palco palco = new Palco(contexto, null, "Segunda");
		palco.conferir(palco.esperarAte(PACIENCIA, () -> Files.exists(pasta().resolve("porta"))), "a primeira abriu o servidor");
		entrar(palco);
		for (int n = 1;; n++) {
			final String ordem = "ordem_" + n;
			if (!palco.esperarAte(PACIENCIA, () -> Files.exists(pasta().resolve(ordem)))) {
				palco.conferir(false, "ficou sem ordens depois da " + (n - 1));
				break;
			}
			final String[] o = ler(ordem).split("\\|");
			String r;
			try {
				r = fazer(palco, o);
			} catch (Exception | AssertionError e) {
				e.printStackTrace(System.out);
				r = "ERRO " + e;
			}
			palco.log(String.join(" ", o) + " -> " + r);
			escrever("resposta_" + n, r);
			if (o[0].equals("fim"))
				break;
		}
		sair(palco);
		return palco.falhas();
	}

	private static void entrar(Palco palco) {
		final String onde = "localhost:" + ler("porta");
		palco.fazerNoCliente(mc -> ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(onde), new ServerData("dois", onde, ServerData.Type.OTHER), false, null));
		palco.conferir(palco.esperarAte(2400, () -> palco.noCliente(mc -> mc.level != null && mc.player != null && (mc.screen == null || mc.screen instanceof TelaInicial))), "entrou pela rede: " + palco.tela());
		// quem chega sem galeto escolhe o primeiro; aqui o Bando vem pronto, então só se fecha a tela (mas não a de quem volta: essa é assunto da prova)
		palco.esperar(40);
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaInicial)
				mc.setScreen(null);
		});
	}

	private static void sair(Palco palco) {
		palco.fazerNoCliente(mc -> {
			if (mc.level != null)
				mc.level.disconnect(Component.literal("tchau"));
			mc.disconnectWithProgressScreen();
			mc.setScreen(new TitleScreen());
		});
		palco.esperar(10);
	}

	private static String fazer(Palco palco, String[] o) {
		switch (o[0]) {
			case "tela" -> {
				return palco.tela();
			}
			case "fechar" -> palco.fazerNoCliente(mc -> {
				TelaNome.ouvir(null);
				mc.setScreen(null);
			});
			case "foto" -> palco.foto(o[1]);
			case "esperar" -> palco.esperar(Integer.parseInt(o[1]));
			case "ate_tela" -> {
				palco.esperarAte(200, () -> palco.tela().equals(o[1]));
				return palco.tela();
			}
			case "lancar" -> {
				palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
				palco.esperar(3);
			}
			case "agachar" -> palco.contexto.getInput().holdKey(k -> k.keyShift);
			case "levantar" -> palco.contexto.getInput().releaseKey(k -> k.keyShift);
			case "usar" -> palco.contexto.getInput().pressKey(k -> k.keyUse);
			case "lugar" -> Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaTroca) mc.screen).testeLugar(o[1])));
			case "tem" -> {
				return "" + palco.noCliente(mc -> mc.screen instanceof TelaBase t && t.testeToque(o[1]) != null);
			}
			case "aviso" -> {
				return palco.noCliente(mc -> ((GuiAcesso) mc.gui).galetocraft$aviso() == null ? "" : ((GuiAcesso) mc.gui).galetocraft$aviso().getString());
			}
			// quem se vê daqui: espécie, nome em cima da cabeça e em que distância
			case "ve" -> {
				return palco.noCliente(SegundaPessoa::vistos);
			}
			case "rapida" -> palco.fazerNoCliente(mc -> {
				if (mc.screen instanceof TelaRinha t) {
					t.fecharBoasVindas();
					t.acelerarSempre(true);
				}
			});
			case "golpear" -> {
				final boolean continua = RinhaNoPalco.vez(palco);
				if (continua)
					RinhaNoPalco.agir(palco);
				return "" + continua;
			}
			case "lutar" -> {
				return "" + RinhaNoPalco.ateOFim(palco, 40);
			}
			case "cair" -> sair(palco);
			case "voltar" -> entrar(palco);
			case "fim" -> {}
			default -> throw new IllegalArgumentException(o[0]);
		}
		return "feito";
	}

	private static String vistos(Minecraft mc) {
		return String.join(";", StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false).filter(GaloEntity.class::isInstance).map(GaloEntity.class::cast)
				.map(g -> g.especie() + "," + g.getName().getString() + "," + Math.round(g.distanceTo(mc.player))).sorted().toList());
	}
}
