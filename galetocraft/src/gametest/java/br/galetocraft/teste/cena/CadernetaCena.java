package br.galetocraft.teste.cena;

import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.meta.Caderneta.Meta;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Torcida;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.FormattedCharSequence;

/** A caderneta do galista na tela Progressos: as 20 metas existem, são marcadas uma vez e cabem na janela com os versos. */
public final class CadernetaCena implements CenaNoJogo {
	private static Identifier id(String meta) {
		return GaletocraftMod.id("caderneta/" + meta);
	}

	private static boolean feita(ServerPlayer p, String meta) {
		final AdvancementHolder a = p.level().getServer().getAdvancements().get(id(meta));
		return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
	}

	@Override
	public void rodar(Palco palco) {
		palco.conferirIgual("", palco.noServidor(p -> {
			final StringBuilder faltam = new StringBuilder();
			for (Meta m : Meta.values())
				if (p.level().getServer().getAdvancements().get(id(m.id())) == null)
					faltam.append(m.id()).append(' ');
			return faltam.toString();
		}), "as 20 metas existem no jogo");
		palco.conferir(palco.noServidor(p -> feita(p, "raiz")), "a caderneta aparece para quem entra no mundo");
		palco.conferir(palco.noServidor(p -> !feita(p, Meta.NOITE.id())), "ninguém começa com meta pronta");

		abrir(palco);
		palco.foto("comeco");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		for (Meta m : List.of(Meta.INICIAL, Meta.PENA, Meta.RINHA, Meta.VANTAGEM, Meta.INEDITO, Meta.GALISTA, Meta.PLUMA, Meta.CADEIRA, Meta.SETE_PLUMAS))
			palco.fazerNoServidor(p -> Caderneta.marcar(p, m));
		palco.esperar(30);
		palco.foto("aviso");
		palco.conferir(palco.noServidor(p -> {
			Caderneta.marcar(p, Meta.INEDITO);
			return feita(p, Meta.INEDITO.id()) && !feita(p, Meta.EMBALO.id());
		}), "marca a meta certa, e a segunda vez não faz nada");

		palco.esperar(200);
		for (Meta m : List.of(Meta.INEDITO, Meta.PENA, Meta.NOITE)) {
			abrir(palco);
			apontar(palco, m.id());
			palco.esperar(12);
			palco.foto("verso_" + m.id());
		}
		palco.fazerNoCliente(mc -> mc.setScreen(null)); // a tela de Progressos pausa o jogo
		for (Meta m : Meta.values())
			palco.fazerNoServidor(p -> Caderneta.marcar(p, m));
		palco.esperar(20);
		palco.conferirIgual("", palco.noCliente(mc -> {
			final StringBuilder quebrados = new StringBuilder();
			for (Meta m : Meta.values())
				if (!versoInteiro(mc, m.id()))
					quebrados.append(m.id()).append(' ');
			return quebrados.toString();
		}), "nenhum verso quebra no meio da linha");
		abrir(palco);
		palco.contexto.getInput().setCursorPos(2, 2);
		palco.esperar(12);
		palco.foto("todas");
		palco.conferir(palco.noServidor(p -> {
			for (Meta m : Meta.values())
				if (!feita(p, m.id()))
					return false;
			return true;
		}), "todas as metas podem ser cumpridas");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		lutando(palco);
	}

	/** As três metas que só saem lutando: o golpe com a torcida cheia, o golpe em vantagem e quatro golpes diferentes numa Rinha. */
	private static void lutando(Palco palco) {
		palco.comando("advancement revoke @p everything");
		palco.fazerNoServidor(p -> p.setAttached(Torcida.TIPO, Torcida.PONTA));
		palco.bando("pirococo:60");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "esporoco:90"), "uma Rinha de Fogo contra Planta");
		LutaDeTeste.acelerar(palco, true);
		final java.util.Set<Integer> usados = new java.util.HashSet<>();
		for (int rodada = 0; rodada < 6 && LutaDeTeste.suaVez(palco); rodada++) {
			palco.fazerNoServidor(AcessoRinha::descansarTodos);
			final boolean primeira = rodada == 0;
			palco.fazerNoCliente(mc -> {
				final TelaRinha t = (TelaRinha) mc.screen;
				final var golpes = t.estado().getAsJsonArray("golpes");
				int qual = 0, menor = Integer.MAX_VALUE; // do mais fraco ao mais forte: o indomado precisa chegar de pé ao quarto golpe
				for (int i = 0; i < golpes.size(); i++) {
					final var g = golpes.get(i).getAsJsonObject();
					final int poder = g.get("poder").getAsInt();
					if (g.get("energia").getAsInt() > 0 && !usados.contains(i) && (!primeira || poder > 0) && poder < menor) {
						qual = i;
						menor = poder;
					}
				}
				usados.add(qual);
				if (primeira)
					t.ligarEmbalo();
				t.enviar("golpe", qual);
			});
			palco.esperar(3);
		}
		LutaDeTeste.suaVez(palco);
		for (Meta m : List.of(Meta.EMBALO, Meta.VANTAGEM, Meta.INEDITO))
			palco.conferir(palco.noServidor(p -> feita(p, m.id())), "lutando se cumpre a meta " + m.id());
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		palco.limpar();
	}

	/** As duas linhas do verso aparecem inteiras, e a caixinha cabe na janela de Progressos. */
	private static boolean versoInteiro(net.minecraft.client.Minecraft mc, String meta) {
		final AdvancementNode no = mc.player.connection.getAdvancements().getTree().get(id(meta));
		if (no == null)
			return false;
		final DisplayInfo d = no.advancement().display().orElseThrow();
		final AdvancementWidget caixa = new AdvancementWidget(null, mc, no, d);
		try {
			final var campo = AdvancementWidget.class.getDeclaredField("description");
			campo.setAccessible(true);
			final List<?> linhas = (List<?>) campo.get(caixa);
			final var largura = AdvancementWidget.class.getDeclaredField("width");
			largura.setAccessible(true);
			final String[] verso = d.getDescription().getSiblings().getFirst().getString().split("\n");
			for (int i = 0; i < verso.length; i++) {
				final StringBuilder sb = new StringBuilder();
				((FormattedCharSequence) linhas.get(i)).accept((onde, estilo, letra) -> {
					sb.appendCodePoint(letra);
					return true;
				});
				if (!sb.toString().equals(verso[i]))
					return false;
			}
			return verso.length == 2 && largura.getInt(caixa) <= 234;
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void abrir(Palco palco) {
		palco.fazerNoCliente(mc -> {
			final ClientAdvancements a = mc.player.connection.getAdvancements();
			a.setSelectedTab(a.get(id("raiz")), true);
			mc.setScreen(new AdvancementsScreen(a));
		});
		palco.esperar(5);
	}

	/** Põe o mouse em cima da meta, contando como a tela do Minecraft conta: 28 × 27 por casa, com o desenho no meio da janela. */
	private static void apontar(Palco palco, String meta) {
		final double[] onde = palco.noCliente(mc -> {
			final ClientAdvancements a = mc.player.connection.getAdvancements();
			double minX = 1e9, minY = 1e9, maxX = -1e9, maxY = -1e9, x = 0, y = 0;
			for (String m : java.util.stream.Stream.concat(java.util.stream.Stream.of("raiz"), java.util.Arrays.stream(Meta.values()).map(Meta::id)).toList()) {
				final AdvancementHolder h = a.get(id(m));
				if (h == null)
					continue;
				final DisplayInfo d = h.value().display().orElseThrow();
				final double px = Math.floor(d.getX() * 28), py = Math.floor(d.getY() * 27);
				minX = Math.min(minX, px);
				maxX = Math.max(maxX, px + 28);
				minY = Math.min(minY, py);
				maxY = Math.max(maxY, py + 27);
				if (m.equals(meta)) {
					x = px;
					y = py;
				}
			}
			final double esc = mc.getWindow().getGuiScale();
			final double gx = (mc.screen.width - 252) / 2 + 9 + 117 - (maxX + minX) / 2 + x + 16, gy = (mc.screen.height - 140) / 2 + 18 + 56 - (maxY + minY) / 2 + y + 13;
			return new double[] { gx * esc, gy * esc };
		});
		palco.contexto.getInput().setCursorPos(onde[0], onde[1]);
	}
}
