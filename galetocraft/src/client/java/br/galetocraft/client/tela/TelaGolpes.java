package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquiparGolpes;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Nomes;
import br.galetocraft.galo.Individuo;
import br.galetocraft.lacos.Compadres;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Golpes que o galeto leva para a Rinha (pedido do dono, 21/11), numa página dupla do livro antigo. À esquerda,
 * as 5 vagas: a Concentração (fixa) e mais 4 escolhidas, com o detalhe do golpe sob o mouse. À direita, os golpes
 * que ele já aprendeu subindo de nível e os próximos como "????". Clique num aprendido para levar; clique numa vaga
 * para tirar. A fita "Guardar" manda a escolha ao servidor, que confere tudo.
 */
public class TelaGolpes extends TelaBase {
	private static final int TINTA = LivroAntigo.TINTA, TINTA_SUAVE = LivroAntigo.TINTA_SUAVE, VERMELHA = LivroAntigo.TINTA_VERMELHA,
			SEPIA = LivroAntigo.SEPIA, PERGAMINHO = LivroAntigo.PERGAMINHO;
	private static final int LINHA = 12;

	private final Screen pai;
	private final UUID galetoId;
	private final EquipeTreinador.Guardado inicial;
	private final Lingua lingua = Lingua.daTela();
	/** Escolha em edição (ids, sem a Concentração). */
	private final List<String> escolha = new ArrayList<>();
	private List<String> salvo = List.of();
	private boolean carregado;
	private int rolagem;
	/** Golpe sob o mouse (para o detalhe na página da esquerda) e aviso de vagas cheias. */
	private Aprendizado.Item sobMouse;
	private boolean nomeCortado;
	private long avisoCheioAte;

	private record Area(int x, int y, int w, int h, Runnable acao) {}

	private final List<Area> areas = new ArrayList<>();

	public TelaGolpes(Screen pai, EquipeTreinador.Guardado galeto) {
		super(Textos.t("tela.golpes"));
		this.pai = pai;
		this.galetoId = galeto.id();
		this.inicial = galeto;
	}

	@Override
	public void onClose() {
		if (minecraft != null)
			minecraft.setScreen(pai);
	}

	/** O galeto como está agora (a equipe sincronizada do servidor), ou o que abriu a tela. */
	private EquipeTreinador.Guardado galeto() {
		if (minecraft != null && minecraft.player != null) {
			final EquipeTreinador eq = minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
			for (EquipeTreinador.Guardado g : eq.equipe())
				if (g.id().equals(galetoId))
					return g;
			for (EquipeTreinador.Guardado g : eq.reservas())
				if (g.id().equals(galetoId))
					return g;
		}
		return inicial;
	}

	/** Os ids que o galeto leva hoje (escolhidos ou, sem escolha, os automáticos), sem a Concentração. */
	private static List<String> levandoHoje(Especie esp, Individuo ind) {
		final List<String> l = new ArrayList<>();
		for (Golpe g : Aprendizado.get().equipados(esp.numero(), ind))
			if (!"concentracao".equals(g.id()))
				l.add(g.id());
		return l;
	}

	private boolean mudou() {
		return !escolha.equals(salvo);
	}

	// ---------------------------------------------------------------- ações (também usadas pelo teste)

	/** Leva o golpe (se houver vaga) ou tira, se já estiver levando. */
	public void alternar(String id) {
		if (escolha.remove(id))
			return;
		if (escolha.size() >= Individuo.VAGAS_GOLPES) {
			avisoCheioAte = System.currentTimeMillis() + 2500;
			return;
		}
		escolha.add(id);
	}

	public void guardar() {
		final EquipeTreinador.Guardado g = galeto();
		final Especie esp = DadosGaletocraft.get().especie(g.especie());
		final List<String> ok = EquiparGolpes.validos(esp, g.individuo(), escolha);
		ClientPlayNetworking.send(new EquiparGolpes.Equipar(galetoId, ok));
		// a cópia local já mostra a escolha enquanto o servidor confirma
		g.individuo().escolherGolpes(ok);
		salvo = List.copyOf(ok);
	}

	public List<String> escolha() {
		return List.copyOf(escolha);
	}

	// ---------------------------------------------------------------- desenho

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		areas.clear();
		sobMouse = null;
		nomeCortado = false;
		final EquipeTreinador.Guardado gal = galeto();
		final Especie esp = DadosGaletocraft.get().especie(gal.especie());
		final Individuo ind = gal.individuo();
		final LivroAntigo.Paginas lv = LivroAntigo.desenhar(g, font, width, height, Textos.s("tela.golpes"));
		if (esp == null) {
			g.drawString(font, Textos.s("vagas.sem_especie"), lv.pe() + 8, lv.py() + 8, TINTA, false);
			return;
		}
		if (!carregado) {
			salvo = levandoHoje(esp, ind);
			escolha.addAll(salvo);
			carregado = true;
		}

		// fitas: Guardar (verde, só acende com mudança) e Voltar
		final String voltar = Textos.s("tela.voltar"), guardar = Textos.s("vagas.guardar");
		final int fwV = font.width(voltar) + 12, fxV = lv.pd() - 6 - fwV;
		final boolean sV = mx >= fxV && mx < fxV + fwV && my >= lv.y() + 2 && my < lv.y() + 22;
		LivroAntigo.fita(g, font, fxV, lv.y() + 2, fwV, sV ? 17 : 15, LivroAntigo.FITA_VERMELHA, voltar, sV);
		areas.add(new Area(fxV, lv.y() + 2, fwV, 20, this::onClose));
		final int fwG = font.width(guardar) + 12, fxG = fxV - 4 - fwG;
		final boolean pode = mudou();
		final boolean sG = pode && mx >= fxG && mx < fxG + fwG && my >= lv.y() + 2 && my < lv.y() + 22;
		LivroAntigo.fita(g, font, fxG, lv.y() + 2, fwG, sG ? 17 : pode ? 15 : 12, pode ? LivroAntigo.FITA_VERDE : 0xFF6A5A44, guardar, sG);
		if (pode)
			areas.add(new Area(fxG, lv.y() + 2, fwG, 20, this::guardar));

		final List<Aprendizado.Item> sabe = Aprendizado.paraLer(Aprendizado.get().sabe(esp.numero(), ind), lingua);
		paginaDireita(g, esp, ind, sabe, lv.meio() + 8, lv.py() + 7, lv.pd() - lv.meio() - 16, lv.ph() - 22, mx, my);
		paginaEsquerda(g, esp, ind, sabe, lv.pe() + 8, lv.py() + 7, lv.meio() - lv.pe() - 16, lv.ph() - 22, mx, my);
		LivroAntigo.numeroPagina(g, font, (lv.pe() + lv.meio()) / 2, lv.py() + lv.ph() - 11,
				fatos(esp.nome(), Textos.s("tela.nivel", ind.nivel())));
		LivroAntigo.numeroPagina(g, font, (lv.meio() + lv.pd()) / 2, lv.py() + lv.ph() - 11, Textos.s("vagas.pe_aprendidos"));
	}

	private Aprendizado.Item item(List<Aprendizado.Item> sabe, String id) {
		for (Aprendizado.Item i : sabe)
			if (i.id().equals(id))
				return i;
		return null;
	}

	private void paginaEsquerda(GuiGraphics g, Especie esp, Individuo ind, List<Aprendizado.Item> sabe, int x, int y, int w, int h,
			int mx, int my) {
		g.drawString(font, Textos.s("vagas.leva"), x, y, VERMELHA, false);
		final String cont = (escolha.size() + 1) + "/" + (Individuo.VAGAS_GOLPES + 1);
		g.drawString(font, cont, x + w - font.width(cont), y, TINTA_SUAVE, false);
		int vy = y + 12;
		final int vh = 22;
		// vaga 0: a Concentração, fixa
		vaga(g, item(sabe, "concentracao"), x, vy, w, vh, mx, my, true, null, false);
		vy += vh + 2;
		for (int k = 0; k < Individuo.VAGAS_GOLPES; k++) {
			final String id = k < escolha.size() ? escolha.get(k) : null;
			final Aprendizado.Item leva = id == null ? null : item(sabe, id);
			vaga(g, leva, x, vy, w, vh, mx, my, false, id, leva != null && deCompadre(ind, leva));
			vy += vh + 2;
		}

		// detalhe do golpe sob o mouse, a tinta
		final int dy = vy + 3, dh = y + h - dy;
		if (dh < 20)
			return;
		LivroAntigo.ornamento(g, x, dy, w);
		int ly = dy + 6;
		if (System.currentTimeMillis() < avisoCheioAte) {
			for (FormattedCharSequence l : font.split(Textos.t("vagas.cheias"), w)) {
				g.drawString(font, l, x, ly, VERMELHA, false);
				ly += 10;
			}
			return;
		}
		if (sobMouse == null) {
			for (FormattedCharSequence l : font.split(Textos.t("vagas.passe_o_mouse"), w)) {
				g.drawString(font, l, x, ly, SEPIA, false);
				ly += 10;
			}
			return;
		}
		final Aprendizado.Item i = sobMouse;
		final String sub = fatos(Nomes.categoria(lingua, i.categoria()), poder(i.poder()), custo(i.energia(), Textos.s("tela.sem_custo")));
		g.drawString(font, LivroAntigo.caber(font, sub, w), x, ly, TINTA_SUAVE, false);
		ly += 11;
		if (deCompadre(ind, i)) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, MeusRedutos.sprite("compadre"), x, ly - 1, 9, 9);
			final String quem = Compadres.quemEnsinou(lingua, ind), cabe = LivroAntigo.caber(font, quem, w - 12);
			g.drawString(font, cabe, x + 12, ly, LivroAntigo.TINTA_VERDE, false);
			nomeCortado |= !cabe.equals(quem);
			ly += 11;
		}
		final List<FormattedCharSequence> linhas = font.split(Component.literal(i.descricao(lingua)), w);
		final int cabem = (y + h - ly + 2) / 10;
		for (FormattedCharSequence l : linhas.subList(0, Math.min(cabem, linhas.size()))) {
			g.drawString(font, l, x, ly, TINTA, false);
			ly += 10;
		}
		// nome ou texto que não coube inteiro na página: o golpe todo na dica
		if (nomeCortado || linhas.size() > cabem) {
			final List<FormattedCharSequence> dica = new ArrayList<>();
			dica.addAll(font.split(Component.literal(i.nome(lingua)).withColor(i.elemento() == null || i.elemento() == Elemento.NEUTRO
					? 0xFFF4E0 : i.elemento().cor), 200));
			dica.addAll(font.split(Component.literal(i.descricao(lingua)), 200));
			if (deCompadre(ind, i))
				dica.addAll(Galinheiro.frase(font, 0xB8F0A0, Textos.t("compadres.quem_ensinou", Compadres.quemEnsinou(lingua, ind))));
			g.setTooltipForNextFrame(font, dica, mx, my, Terreiro.DICA);
		}
	}

	/** Este golpe veio de um compadre (ideia 12): ganha a espiguinha e o nome de quem ensinou. */
	private static boolean deCompadre(Individuo ind, Aprendizado.Item i) {
		return !ind.golpeDeCompadre().isEmpty() && ind.golpeDeCompadre().equals(i.id());
	}

	/** O nome do golpe até onde cabe; se ele está sob o mouse e foi cortado, a dica mostra o golpe inteiro. */
	private String nome(Aprendizado.Item i, int w, boolean sobre) {
		final String nome = i.nome(lingua), cabe = LivroAntigo.caber(font, nome, w);
		nomeCortado |= sobre && !cabe.equals(nome);
		return cabe;
	}

	/** Uma vaga: quadro a tinta com o ícone do elemento, nome, categoria e custo. Vazia, mostra "— vaga livre —". */
	private void vaga(GuiGraphics g, Aprendizado.Item i, int x, int y, int w, int h, int mx, int my, boolean fixa, String id,
			boolean compadre) {
		final boolean s = mx >= x && mx < x + w && my >= y && my < y + h;
		if (i == null) {
			g.fill(x, y, x + w, y + h, 0x10A0783C);
			tracejado(g, x, y, w, h, LivroAntigo.misturar(PERGAMINHO, SEPIA, 0.55));
			final String t = Textos.s("vagas.livre");
			g.drawString(font, t, x + (w - font.width(t)) / 2, y + (h - 8) / 2, LivroAntigo.SEPIA_CLARA, false);
			return;
		}
		if (s)
			sobMouse = i;
		final int c = LivroAntigo.tinta(i.elemento());
		g.fill(x, y, x + w, y + h, s && !fixa ? 0x38A0783C : 0x1CA0783C);
		g.renderOutline(x, y, w, h, s && !fixa ? c : LivroAntigo.misturar(PERGAMINHO, c, 0.5));
		g.fill(x + 1, y + 1, x + 3, y + h - 1, c);
		int nx = x + 6;
		final String sp = LivroAntigo.spriteElemento(i.elemento());
		if (sp != null) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), nx, y + 2, 10, 10);
			nx += 12;
		}
		final String custo = custo(i.energia(), "—");
		final int cw = font.width(custo);
		g.drawString(font, nome(i, x + w - cw - 8 - nx, s), nx, y + 3, c, false);
		g.drawString(font, custo, x + w - 4 - cw, y + 3, TINTA_SUAVE, false);
		final String sub = fixa ? Textos.s("vagas.fixa") : s ? Textos.s("vagas.tirar") : fatos(Nomes.categoria(lingua, i.categoria()), poder(i.poder()));
		g.drawString(font, LivroAntigo.caber(font, sub, w - 12), x + 6, y + 12, fixa ? SEPIA : s ? VERMELHA : SEPIA, false);
		if (compadre)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, MeusRedutos.sprite("compadre"), x + w - 13, y + 12, 9, 9);
		if (!fixa && id != null)
			areas.add(new Area(x, y, w, h, () -> alternar(id)));
	}

	private void paginaDireita(GuiGraphics g, Especie esp, Individuo ind, List<Aprendizado.Item> sabe, int x, int y, int w, int h,
			int mx, int my) {
		g.drawString(font, Textos.s("vagas.aprendidos"), x, y, VERMELHA, false);
		final List<Aprendizado.Item> lista = sabe.stream().filter(i -> !"concentracao".equals(i.id())).toList();
		final List<Aprendizado.Item> proximos = Aprendizado.get().porNivel(esp.numero()).stream().filter(i -> i.nivel() > ind.nivel())
				.limit(2).toList();
		final int topo = y + 12, cabe = (h - 12) / LINHA;
		final int total = lista.size() + proximos.size();
		rolagem = Math.max(0, Math.min(rolagem, total - cabe));
		int ly = topo;
		for (int k = rolagem; k < total && ly + LINHA <= y + h; k++) {
			if (k < lista.size()) {
				final Aprendizado.Item i = lista.get(k);
				final boolean leva = escolha.contains(i.id());
				final boolean s = mx >= x && mx < x + w && my >= ly && my < ly + LINHA;
				if (s) {
					sobMouse = i;
					g.fill(x - 2, ly - 1, x + w + 2, ly + LINHA - 1, 0x30A0783C);
				}
				final int c = LivroAntigo.tinta(i.elemento());
				if (deCompadre(ind, i))
					g.blitSprite(RenderPipelines.GUI_TEXTURED, MeusRedutos.sprite("compadre"), x + 8, ly, 9, 9);
				else
					g.drawString(font, i.porMestre() ? Textos.s("vagas.de_mestre") : Textos.s("tela.nivel", i.nivel()), x, ly + 1, i.porMestre() ? LivroAntigo.TINTA_AZUL : SEPIA, false);
				int nx = x + 32;
				final String sp = LivroAntigo.spriteElemento(i.elemento());
				if (sp != null)
					g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), nx, ly, 10, 10);
				nx += 12;
				final String marca = leva ? "✔" : s ? "+" : "";
				g.drawString(font, nome(i, x + w - 12 - nx, s), nx, ly + 1, leva ? c : s ? c : TINTA, false);
				if (!marca.isEmpty())
					g.drawString(font, marca, x + w - font.width(marca), ly + 1, leva ? LivroAntigo.TINTA_VERDE : VERMELHA, false);
				areas.add(new Area(x - 2, ly - 1, w + 4, LINHA, () -> alternar(i.id())));
			} else {
				final Aprendizado.Item i = proximos.get(k - lista.size());
				g.drawString(font, Textos.s("tela.nivel", i.nivel()), x, ly + 1, LivroAntigo.SEPIA_CLARA, false);
				g.drawString(font, "????", x + 44, ly + 1, LivroAntigo.SEPIA_CLARA, false);
			}
			ly += LINHA;
		}
		if (rolagem > 0)
			g.drawString(font, "▲", x + w - 6, y, SEPIA, false);
		if (rolagem + cabe < total)
			g.drawString(font, "▼", x + w - 6, y + h - 8, SEPIA, false);
	}

	private void tracejado(GuiGraphics g, int x, int y, int w, int h, int cor) {
		for (int k = 0; k < w; k += 4) {
			g.fill(x + k, y, x + Math.min(w, k + 2), y + 1, cor);
			g.fill(x + k, y + h - 1, x + Math.min(w, k + 2), y + h, cor);
		}
		for (int k = 0; k < h; k += 4) {
			g.fill(x, y + k, x + 1, y + Math.min(h, k + 2), cor);
			g.fill(x + w - 1, y + k, x + w, y + Math.min(h, k + 2), cor);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		for (int i = areas.size() - 1; i >= 0; i--) {
			final Area a = areas.get(i);
			if (evento.x() >= a.x() && evento.x() < a.x() + a.w() && evento.y() >= a.y() && evento.y() < a.y() + a.h()) {
				a.acao().run();
				return true;
			}
		}
		return super.mouseClicked(evento, duplo);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		rolagem -= (int) Math.signum(sy);
		return true;
	}
}
