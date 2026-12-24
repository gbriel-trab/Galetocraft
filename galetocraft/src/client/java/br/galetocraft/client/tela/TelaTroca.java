package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.lacos.CartaoDaTroca;
import br.galetocraft.client.lacos.Pincel;
import br.galetocraft.client.lacos.TrocaNoAr;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Golpe;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.lacos.Numeros;
import br.galetocraft.lacos.Troca;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.FormattedCharSequence;

/**
 * Troca no fio do bigode (ideia 28): à esquerda, os meus galetos; à direita, os dois cartões. Clicar num galeto oferece,
 * clicar de novo tira. A tela só escolhe: quem fecha o negócio são os dois jogadores, agachando juntos fora dela. Esc guarda
 * a tela e deixa os cartões no ar.
 */
public class TelaTroca extends TelaBase {
	private static final int LARGURA = 404, ALTURA = 226, CELULA = 26, COLUNAS = 5, FILAS = 6;
	private int fila;

	private record Area(String nome, int x, int y, int w, int h, Runnable acao) {}

	private final List<Area> areas = new ArrayList<>();

	public TelaTroca() {
		super(Textos.t("troca.titulo"));
	}

	private EquipeTreinador equipe() {
		return minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA
				: minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
	}

	@Override
	public void tick() {
		if (TrocaNoAr.estado() == null)
			onClose();
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		areas.clear();
		final Troca.Estado e = TrocaNoAr.estado();
		if (e == null)
			return;
		final EquipeTreinador eq = equipe();
		final List<FormattedCharSequence> dica = new ArrayList<>();
		final int x = (width - LARGURA) / 2, y = (height - ALTURA) / 2 + 5, gx = x + 10, topo = y + 25;
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_VERMELHO);

		meus(g, eq, e.minha().map(Guardado::id).orElse(null), gx, topo, mx, my, dica);
		final int meuX = x + LARGURA - 10 - 2 * CartaoDaTroca.L - 6, deleX = x + LARGURA - 10 - CartaoDaTroca.L;
		g.drawString(font, Textos.s("troca.voce_da"), meuX, y + 14, Terreiro.DOURADO, true);
		g.drawString(font, LivroAntigo.caber(font, Textos.s("troca.recebe", e.nome()), CartaoDaTroca.L), deleX, y + 14, Terreiro.DOURADO, true);
		final boolean fechado = e.minha().isPresent() && e.dele().isPresent();
		cartao(g, meuX, topo, e.minha().orElse(null), fechado, mx, my, dica);
		cartao(g, deleX, topo, e.dele().orElse(null), fechado, mx, my, dica);

		final int by = y + ALTURA - 26, cy = topo + CartaoDaTroca.A + 3, cw = 2 * CartaoDaTroca.L + 6;
		final int melhor = eq.maiorNivel();
		if (e.dele().isPresent() && e.dele().get().individuo().nivel() >= melhor + Numeros.FORTE_DEMAIS) {
			final List<FormattedCharSequence> aviso = font.split(Textos.t("troca.forte"), cw);
			for (int i = 0; i < Math.min(2, aviso.size()); i++)
				g.drawString(font, aviso.get(i), meuX, cy + i * 9, 0xFFFFB07A, true);
		}
		// o que ele leva não vai na troca
		if (e.minha().isPresent() && eq.achar(e.minha().get().id()) instanceof Guardado meu && meu.leva() instanceof ItemDeRinha i) {
			final int meio = (topo + FILAS * CELULA + y + ALTURA) / 2;
			final List<FormattedCharSequence> volta = font.split(Textos.t("agrado.volta", i.nome(Textos.Lingua.daTela())), meuX - gx - 30);
			Medalha.desenhar(g, i, gx + 11, meio, 1, true);
			for (int n = 0; n < volta.size(); n++)
				g.drawString(font, volta.get(n), gx + 25, meio + 1 - 5 * volta.size() + 10 * n, 0xFFB8F0A0, true);
		}
		botao(g, "desistir", meuX, by, 100, Textos.s("troca.desistir"), true, mx, my, () -> ClientPlayNetworking.send(new Troca.Desistir()));
		botao(g, "fechar", meuX + 106, by, cw - 106, Textos.s(fechado ? "troca.mostrar" : e.minha().isEmpty() ? "troca.escolha" : "troca.espere", e.nome()), fechado,
				mx, my, this::onClose);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	private void botao(GuiGraphics g, String nome, int x, int y, int w, String txt, boolean ativo, int mx, int my, Runnable acao) {
		Terreiro.botao(g, font, x, y, w, 19, LivroAntigo.caber(font, txt, w - 8), ativo && Galinheiro.sobre(mx, my, x, y, w, 19), ativo);
		if (ativo)
			areas.add(new Area(nome, x, y, w, 19, acao));
	}

	private void meus(GuiGraphics g, EquipeTreinador eq, UUID oferta, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final List<Guardado> todos = Stream.concat(eq.equipe().stream(), eq.reservas().stream()).toList();
		final int filas = (todos.size() + COLUNAS - 1) / COLUNAS;
		fila = Math.clamp(fila, 0, Math.max(0, filas - FILAS));
		g.drawString(font, Textos.s("troca.seus"), x, y - 11, Terreiro.DOURADO, true);
		if (fila > 0)
			g.drawString(font, "▲", x + COLUNAS * CELULA - 14, y - 11, Terreiro.SUAVE, true);
		if (fila + FILAS < filas)
			g.drawString(font, "▼", x + COLUNAS * CELULA - 7, y - 11, Terreiro.SUAVE, true);
		g.fill(x, y, x + COLUNAS * CELULA, y + FILAS * CELULA, 0x66140A04);
		g.renderOutline(x - 1, y - 1, COLUNAS * CELULA + 2, FILAS * CELULA + 2, COR_BORDA_FRACA);
		for (int i = 0; i < COLUNAS * FILAS && fila * COLUNAS + i < todos.size(); i++) {
			final Guardado q = todos.get(fila * COLUNAS + i);
			final int cx = x + i % COLUNAS * CELULA, cy = y + i / COLUNAS * CELULA;
			final Troca.Trava trava = Troca.trava(eq, q);
			final boolean pode = trava == Troca.Trava.NENHUMA, este = q.id().equals(oferta), sobre = Galinheiro.sobre(mx, my, cx, cy, CELULA, CELULA);
			if (este || sobre)
				g.fill(cx + 1, cy + 1, cx + CELULA - 1, cy + CELULA - 1, este ? 0xFF6E4A1C : 0x50FFE0A0);
			figura(g, q.especie(), cx + 2, cy + 2, CELULA - 4, pode ? 0xFFFFFFFF : 0x60FFFFFF);
			if (este)
				g.renderOutline(cx, cy, CELULA, CELULA, COR_BORDA);
			if (!pode)
				Galinheiro.sprite(g, q.memoria().favorito() ? "estrela" : "guardar", cx + CELULA - 11, cy + 1, 10, 10);
			else {
				final String nv = String.valueOf(q.individuo().nivel());
				g.drawString(font, nv, cx + CELULA - 2 - font.width(nv), cy + CELULA - 9, Terreiro.TEXTO, true);
				areas.add(new Area("meu" + (fila * COLUNAS + i), cx, cy, CELULA, CELULA, () -> oferecer(este ? null : q.id())));
			}
			Galinheiro.pena(g, q, cx + 1, cy + 1);
			if (sobre) {
				dica.addAll(Galinheiro.dicaComPena(font, q));
				if (!pode)
					dica.addAll(Galinheiro.frase(font, 0xFF9A7A, Textos.t("troca.trava." + trava.name().toLowerCase(java.util.Locale.ROOT))));
			}
		}
	}

	/** Oferece um galeto (null = tira a oferta). Também usada pelo teste. */
	public void oferecer(UUID id) {
		ClientPlayNetworking.send(new Troca.Oferecer(Optional.ofNullable(id)));
	}

	/** O cartão, com a dica do golpe embaixo do mouse. */
	private void cartao(GuiGraphics g, int x, int y, Guardado q, boolean fechado, int mx, int my, List<FormattedCharSequence> dica) {
		CartaoDaTroca.desenhar(Pincel.naTela(g, font), font, x, y, q, fechado);
		if (q == null || !Galinheiro.sobre(mx, my, x, y, CartaoDaTroca.L, CartaoDaTroca.A))
			return;
		final int linha = (my - y - 84) / 11;
		final var esp = DadosGaletocraft.get().especie(q.especie());
		final List<Golpe> golpes = esp == null ? List.of() : Aprendizado.get().equipados(esp.numero(), q.individuo());
		if (my >= y + 84 && linha < golpes.size() && linha < 5) {
			final Aprendizado.Item i = Aprendizado.get().item(golpes.get(linha).id());
			if (i != null)
				dica.addAll(DicaGolpe.linhas(font, i));
		} else if (my < y + 26) {
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Apelidos.nome(q)));
			if (q.individuo().penaDourada())
				dica.addAll(Galinheiro.dicaDaPena(font));
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		for (Area a : List.copyOf(areas))
			if (Galinheiro.sobre(evento.x(), evento.y(), a.x(), a.y(), a.w(), a.h())) {
				a.acao().run();
				return true;
			}
		return super.mouseClicked(evento, duplo);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		fila -= (int) Math.signum(sy);
		return true;
	}

	/** Para o teste automático: o meio de "meu0", "meu1"…, "desistir" ou "fechar" (null se não está aceso). */
	public double[] testeLugar(String nome) {
		return areas.stream().filter(a -> a.nome().equals(nome)).findFirst().map(a -> new double[] { a.x() + a.w() / 2.0, a.y() + a.h() / 2.0 }).orElse(null);
	}
}
