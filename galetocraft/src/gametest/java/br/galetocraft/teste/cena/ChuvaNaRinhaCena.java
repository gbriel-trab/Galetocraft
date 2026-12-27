package br.galetocraft.teste.cena;

import java.util.List;
import java.util.function.Supplier;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.mundo.LuzDaRinha;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Mote;
import br.galetocraft.texto.Textos;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Choveu, molhou a Rinha: chuva de verdade em cima da roda faz a luta começar com Chuva. Debaixo de telhado, na neve, no
 * deserto e na primeira Rinha não vale, e a luta não mexe no tempo do mundo.
 */
public final class ChuvaNaRinhaCena implements CenaNoJogo {
	private static final String BIOMA = "fillbiome -16 -64 -16 16 -40 20 minecraft:";

	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.carregar(-16, -16, 16, 20);

		preparar(true, "clear");
		conferir("céu limpo", false, () -> {
			palco.conferirIgual(0, LuzDaRinha.testeLuzes().size(), "de dia, os lampiões não mudam nada");
			return null;
		});

		preparar(true, "rain");
		conferir("chovendo ao ar livre", true, this::contagem);

		preparar(true, "thunder");
		palco.comando("time set midnight");
		conferir("tempestade, de noite", true, this::lampioes);
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> LuzDaRinha.testeLuzes().isEmpty() && semLuz(mc.level))), "a arena vai embora, e a luz vai junto");
		noEscuro();

		preparar(false, "rain");
		conferir("primeira Rinha da vida", false, null);

		preparar(true, "rain");
		palco.comando("fill -9 -54 -9 9 -54 14 minecraft:oak_planks");
		conferir("debaixo de telhado", false, () -> "telhado");
		palco.comando("fill -9 -54 -9 9 -54 14 minecraft:air");

		preparar(true, "rain");
		// a luz do céu demora um pouco a voltar para onde o telhado estava
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> List.of(3, 1, 0).stream().allMatch(x -> p.level().isRainingAt(new BlockPos(x, -60, 3))))), "sem telhado, chove de novo ali");
		palco.comando("setblock 0 -54 4 minecraft:oak_leaves[persistent=true]");
		palco.esperar(5);
		conferir("com uma folha em cima de um só dos galetos", true, null);
		palco.comando("setblock 0 -54 4 minecraft:air");

		for (String bioma : List.of("desert", "snowy_plains")) {
			preparar(true, "rain");
			palco.comando(BIOMA + bioma);
			palco.esperar(10);
			conferir(bioma, false, () -> bioma);
			palco.comando(BIOMA + "plains");
		}
		comMote(null);
		comMote(Mote.CAIPIRA);
		comMote(Mote.CHUVA);
		palco.comando("weather clear");
		palco.comando("time set noon");
		// a neve que caiu no chão da cena não fica para a próxima
		palco.comando("fill -24 -60 -24 24 -58 28 minecraft:air replace minecraft:snow"); // o bioma muda de quatro em quatro blocos, e a beira dele é torta
	}

	/** O bando de quem já lutou (ou não) e o céu pedido. */
	private void preparar(boolean jaLutou, String tempo) {
		palco.limpar();
		palco.bando("axococo:20", "cocorrego:20");
		if (jaLutou)
			palco.fazerNoServidor(p -> {
				final EquipeTreinador eq = EquipeTreinador.de(p);
				EquipeTreinador.gravar(p, eq.mudar(eq.equipe().get(0).id(), g -> g.comMemoria(g.memoria().comRinha(false))));
			});
		palco.comando("weather " + tempo);
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> p.level().isRaining() != tempo.equals("clear"))), "o tempo virou: " + tempo);
	}

	private JsonObject estado() {
		return palco.noCliente(mc -> mc.screen instanceof TelaRinha t ? t.estado() : new JsonObject());
	}

	/** Quantas rodadas de Chuva a tela mostra (0 = nenhuma). */
	private int chuva() {
		final var campos = estado().getAsJsonArray("campo");
		if (campos != null)
			for (var c : campos)
				if (c.getAsJsonObject().get("id").getAsString().equals("chuva"))
					return c.getAsJsonObject().get("rodadas").getAsInt();
		return 0;
	}

	private boolean narrou() {
		final String frase = palco.noCliente(mc -> Textos.s("rinha.chove"));
		return estado().toString().contains(frase);
	}

	/** Lança contra um indomado e confere se a Rinha começou com Chuva, já na primeira escolha. {@code meio} devolve o nome da foto (ou null). */
	private void conferir(String caso, boolean esperada, Supplier<String> meio) {
		palco.conferir(LutaDeTeste.contraIndomado(palco, "esporoco:20") && LutaDeTeste.suaVez(palco), caso + ": a Rinha abriu");
		palco.conferirIgual(esperada ? 5 : 0, chuva(), caso + ": rodadas de Chuva na primeira escolha");
		palco.conferirIgual(esperada, narrou(), caso + ": a frase de entrada");
		final String foto = meio == null ? null : meio.get();
		if (foto != null)
			palco.foto(foto);
		final boolean chovia = palco.noServidor(p -> p.level().isRaining());
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		palco.esperarAte(200, () -> palco.tela().equals("nenhuma"));
		palco.conferirIgual(chovia, palco.noServidor(p -> p.level().isRaining()), caso + ": o tempo do mundo é o mesmo");
	}

	private static boolean semLuz(Level mundo) {
		return BlockPos.betweenClosedStream(-20, -61, -20, 20, -48, 24).noneMatch(b -> mundo.getBlockState(b).is(Blocks.LIGHT));
	}

	/** De noite, os lampiões dos estandartes clareiam os dois galetos, e só no jogo de quem vê. */
	private String lampioes() {
		palco.esperar(10);
		palco.conferirIgual(4, LuzDaRinha.testeLuzes().size(), "uma luz em cima de cada galeto e uma em cada lampião");
		palco.conferir(palco.noCliente(mc -> mc.level.getEntitiesOfClass(GaloEntity.class, mc.player.getBoundingBox().inflate(30), GaloEntity::emRinha).stream()
				.allMatch(g -> mc.level.getBrightness(LightLayer.BLOCK, g.blockPosition()) >= 10)), "dá para ver os dois");
		palco.conferir(palco.noServidor(p -> semLuz(p.level())), "nenhuma luz de verdade no mundo");
		return "tempestade";
	}

	/** Dentro de uma caverna de teto baixo, ao meio-dia, também. */
	private void noEscuro() {
		preparar(true, "clear");
		palco.comando("time set noon");
		palco.comando("fill -10 -60 -8 10 -55 14 minecraft:stone hollow");
		palco.comando("fill -9 -60 -7 9 -60 13 minecraft:air");
		palco.esperar(20);
		conferir("numa caverna", false, () -> {
			palco.esperar(10);
			palco.conferirIgual(2, LuzDaRinha.testeLuzes().size(), "na caverna não cabe a arena, mas há uma luz em cima de cada galeto");
			return "caverna";
		});
		palco.comando("fill -10 -60 -8 10 -55 14 minecraft:air");
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> semLuz(mc.level))), "e depois ela se apaga");
	}

	/** Cinco rodadas seguidas: o golpe de Água leva o bônus, e a conta desce de 5 a 0. */
	private String contagem() {
		palco.foto("ar_livre");
		palco.conferirIgual(0.25, palco.noServidor(p -> AcessoRinha.bonusDoCampo(p, br.galetocraft.dados.Elemento.AGUA)), "golpe de Água bate 25% mais");
		LutaDeTeste.acelerar(palco, true);
		boolean nota = false;
		for (int falta = 4; falta >= 0; falta--) {
			palco.fazerNoServidor(AcessoRinha::descansarTodos);
			LutaDeTeste.jogar(palco, true);
			palco.esperar(3);
			// a narração some depressa: olha enquanto a rodada passa
			for (int i = 0; i < 900 && palco.noCliente(mc -> mc.screen instanceof TelaRinha t && t.aguardando()); i++) {
				nota |= estado().toString().contains("Chuva +25%") || estado().toString().contains("Rain +25%");
				palco.esperar(1);
			}
			palco.conferirIgual(falta, chuva(), "a conta desce");
		}
		palco.conferir(nota, "a Rinha conta que a Chuva ajudou o golpe de Água");
		palco.conferir(palco.noServidor(p -> p.level().isRaining()), "lá fora continua chovendo");
		return null;
	}

	/** Contra alguém (uma Rinha marcada), sem mote, com um mote qualquer e com o da chuva, que não acaba. */
	private void comMote(Mote mote) {
		preparar(true, "rain");
		palco.comando("tp @p 0.5 -60 -4 0 10");
		palco.esperar(5);
		palco.conferir(palco.noServidor(p -> desafiar(p, mote)), "a Rinha marcada começa, mote " + mote);
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaRinha")) && LutaDeTeste.suaVez(palco), "a tela abre");
		palco.conferirIgual(mote == Mote.CHUVA ? 999 : 5, chuva(), "mote " + mote + ": rodadas de Chuva");
		palco.conferirIgual(mote != Mote.CHUVA, narrou(), "mote " + mote + ": a frase de entrada");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		palco.esperarAte(200, () -> palco.tela().equals("nenhuma"));
	}

	private static boolean desafiar(ServerPlayer p, Mote mote) {
		return GerenciadorRinhas.iniciar(p, new Desafio(Desafio.Tipo.ESCADA, "Teste", "Teste", List.of(Palco.galeto("esporoco:20", p.getRandom())))
				.falando("Teste!").comMote(mote, null).em(new Vec3(0.5, -60, 5)), null);
	}
}
