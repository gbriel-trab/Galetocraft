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
import net.minecraft.util.FormattedCharSequence;

/**
 * Troca no fio do bigode (ideia 28): à esquerda, os meus galetos; à direita, os dois cartões. Clicar num galeto oferece,
 * clicar de novo tira. A tela só escolhe: quem fecha o negócio são os dois jogadores, agachando juntos fora dela. Esc guarda
 * a tela e deixa os cartões no ar.
 */
public class TelaTroca extends TelaBase {
	private static final int LARGURA = 404, ALTURA = 226, CELULA = 26, COLUNAS = 5, FILAS = 6;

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
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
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
		cartao(g, "minha", meuX, topo, e.minha().orElse(null), fechado, mx, my, dica);
		cartao(g, "dele", deleX, topo, e.dele().orElse(null), fechado, mx, my, dica);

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
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	private void botao(GuiGraphics g, String nome, int x, int y, int w, String txt, boolean ativo, int mx, int my, Runnable acao) {
		botao(g, nome, x, y, w, 19, LivroAntigo.caber(font, txt, w - 8), ativo, mx, my, acao);
	}

	private void meus(GuiGraphics g, EquipeTreinador eq, UUID oferta, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final List<Guardado> todos = Stream.concat(eq.equipe().stream(), eq.reservas().stream()).toList();
		final int primeiro = COLUNAS * rolagem.medir((todos.size() + COLUNAS - 1) / COLUNAS, FILAS);
		g.drawString(font, Textos.s("troca.seus"), x, y - 11, Terreiro.DOURADO, true);
		rolagem.setasNaMadeira(g, font, toque, x + COLUNAS * CELULA, y - 11, mx, my);
		g.fill(x, y, x + COLUNAS * CELULA, y + FILAS * CELULA, 0x66140A04);
		g.renderOutline(x - 1, y - 1, COLUNAS * CELULA + 2, FILAS * CELULA + 2, COR_BORDA_FRACA);
		toque.lista(rolagem);
		for (int i = 0; i < COLUNAS * FILAS && primeiro + i < todos.size(); i++) {
			final Guardado q = todos.get(primeiro + i);
			final int cx = x + i % COLUNAS * CELULA, cy = y + i / COLUNAS * CELULA;
			final Troca.Trava trava = Troca.trava(eq, q);
			final boolean pode = trava == Troca.Trava.NENHUMA, este = q.id().equals(oferta);
			final boolean sobre = pode ? toque.por("meu" + (primeiro + i), cx, cy, CELULA, CELULA, mx, my, () -> oferecer(este ? null : q.id()))
					: toque.ler("travado" + (primeiro + i), cx, cy, CELULA, CELULA, mx, my);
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
			}
			Galinheiro.pena(g, q, cx + 1, cy + 1);
			if (sobre) {
				dica.addAll(Galinheiro.dicaComPena(font, q));
				if (!pode)
					dica.addAll(Galinheiro.frase(font, 0xFF9A7A, Textos.t("troca.trava." + trava.name().toLowerCase(java.util.Locale.ROOT))));
			}
		}
		toque.lista(null);
	}

	/** Oferece um galeto (null = tira a oferta). Também usada pelo teste. */
	public void oferecer(UUID id) {
		ClientPlayNetworking.send(new Troca.Oferecer(Optional.ofNullable(id)));
	}

	/** O cartão; o nome e cada golpe dele têm dica. */
	private void cartao(GuiGraphics g, String nome, int x, int y, Guardado q, boolean fechado, int mx, int my, List<FormattedCharSequence> dica) {
		CartaoDaTroca.desenhar(Pincel.naTela(g, font), font, x, y, q, fechado);
		if (q == null)
			return;
		if (toque.ler(nome, x, y, CartaoDaTroca.L, 26, mx, my)) {
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Apelidos.nome(q)));
			if (q.individuo().penaDourada())
				dica.addAll(Galinheiro.dicaDaPena(font));
		}
		final var esp = DadosGaletocraft.get().especie(q.especie());
		final List<Golpe> golpes = esp == null ? List.of() : Aprendizado.get().equipados(esp.numero(), q.individuo());
		for (int i = 0; i < Math.min(5, golpes.size()); i++) {
			final Aprendizado.Item item = Aprendizado.get().item(golpes.get(i).id());
			if (item != null && toque.ler(nome + ".golpe" + i, x, y + 84 + i * 11, CartaoDaTroca.L, 11, mx, my))
				dica.addAll(DicaGolpe.linhas(font, item));
		}
	}

	/** Para o teste automático: o meio de "meu0", "meu1"…, "desistir" ou "fechar" (null se não está aceso). */
	public double[] testeLugar(String nome) {
		return toque.meio(nome);
	}
}
