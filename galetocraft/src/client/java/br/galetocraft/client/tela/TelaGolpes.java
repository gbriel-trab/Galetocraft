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
	/** Escolha em edição (ids, sem a Concentração). */
	private final List<String> escolha = new ArrayList<>();
	private List<String> salvo = List.of();
	private boolean carregado;
	private int rolagem;
	/** Golpe sob o mouse (para o detalhe na página da esquerda) e aviso de vagas cheias. */
	private Aprendizado.Item sobMouse;
	private long avisoCheioAte;

	private record Area(int x, int y, int w, int h, Runnable acao) {}

	private final List<Area> areas = new ArrayList<>();

	public TelaGolpes(Screen pai, EquipeTreinador.Guardado galeto) {
		super(Component.literal("Golpes"));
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
		for (Golpe g : Aprendizado.get().equipados(esp.numero(), ind.nivel(), ind.golpesEscolhidos(), ind.golpesDeMestre()))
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
		final EquipeTreinador.Guardado gal = galeto();
		final Especie esp = DadosGaletocraft.get().especie(gal.especie());
		final Individuo ind = gal.individuo();
		final LivroAntigo.Paginas lv = LivroAntigo.desenhar(g, font, width, height, "Golpes");
		if (esp == null) {
			g.drawString(font, "Espécie desconhecida.", lv.pe() + 8, lv.py() + 8, TINTA, false);
			return;
		}
		if (!carregado) {
			salvo = levandoHoje(esp, ind);
			escolha.addAll(salvo);
			carregado = true;
		}

		// fitas: Guardar (verde, só acende com mudança) e Voltar
		final String voltar = "‹ Voltar", guardar = "Guardar ✔";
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

		final List<Aprendizado.Item> sabe = Aprendizado.get().sabe(esp.numero(), ind.nivel(), ind.golpesDeMestre());
		paginaDireita(g, esp, ind, sabe, lv.meio() + 8, lv.py() + 7, lv.pd() - lv.meio() - 16, lv.ph() - 22, mx, my);
		paginaEsquerda(g, esp, ind, sabe, lv.pe() + 8, lv.py() + 7, lv.meio() - lv.pe() - 16, lv.ph() - 22, mx, my);
		LivroAntigo.numeroPagina(g, font, (lv.pe() + lv.meio()) / 2, lv.py() + lv.ph() - 11, esp.nome() + " · Nv " + ind.nivel());
		LivroAntigo.numeroPagina(g, font, (lv.meio() + lv.pd()) / 2, lv.py() + lv.ph() - 11, "Aprendidos");
	}

	private Aprendizado.Item item(List<Aprendizado.Item> sabe, String id) {
		for (Aprendizado.Item i : sabe)
			if (i.id().equals(id))
				return i;
		return null;
	}

	private void paginaEsquerda(GuiGraphics g, Especie esp, Individuo ind, List<Aprendizado.Item> sabe, int x, int y, int w, int h,
			int mx, int my) {
		g.drawString(font, "Leva para a Rinha", x, y, VERMELHA, false);
		final String cont = (escolha.size() + 1) + "/" + (Individuo.VAGAS_GOLPES + 1);
		g.drawString(font, cont, x + w - font.width(cont), y, TINTA_SUAVE, false);
		int vy = y + 12;
		final int vh = 22;
		// vaga 0: a Concentração, fixa
		vaga(g, item(sabe, "concentracao"), x, vy, w, vh, mx, my, true, null);
		vy += vh + 2;
		for (int k = 0; k < Individuo.VAGAS_GOLPES; k++) {
			final String id = k < escolha.size() ? escolha.get(k) : null;
			vaga(g, id == null ? null : item(sabe, id), x, vy, w, vh, mx, my, false, id);
			vy += vh + 2;
		}

		// detalhe do golpe sob o mouse, a tinta
		final int dy = vy + 3, dh = y + h - dy;
		if (dh < 20)
			return;
		LivroAntigo.ornamento(g, x, dy, w);
		int ly = dy + 6;
		if (System.currentTimeMillis() < avisoCheioAte) {
			for (FormattedCharSequence l : font.split(Component.literal("As 4 vagas estão cheias. Clique numa vaga para tirar um golpe."), w)) {
				g.drawString(font, l, x, ly, VERMELHA, false);
				ly += 10;
			}
			return;
		}
		if (sobMouse == null) {
			for (FormattedCharSequence l : font.split(Component.literal("Passe o mouse num golpe para ler sobre ele."), w)) {
				g.drawString(font, l, x, ly, SEPIA, false);
				ly += 10;
			}
			return;
		}
		final Aprendizado.Item i = sobMouse;
		final StringBuilder sb = new StringBuilder(categoria(i.categoria()));
		if (i.poder() != null && i.poder() > 0)
			sb.append(" · poder ").append(i.poder());
		sb.append(" · ").append(i.energia() == null || i.energia() == 0 ? "sem custo" : i.energia() + " " + Nomes.SIGLA_FOLEGO);
		g.drawString(font, LivroAntigo.caber(font, sb.toString(), w), x, ly, TINTA_SUAVE, false);
		ly += 11;
		for (FormattedCharSequence l : font.split(Component.literal(Nomes.texto(i.descricao() == null ? "" : i.descricao())), w)) {
			if (ly + 8 > y + h)
				break;
			g.drawString(font, l, x, ly, TINTA, false);
			ly += 10;
		}
	}

	/** Uma vaga: quadro a tinta com o ícone do elemento, nome, categoria e custo. Vazia, mostra "— vaga livre —". */
	private void vaga(GuiGraphics g, Aprendizado.Item i, int x, int y, int w, int h, int mx, int my, boolean fixa, String id) {
		final boolean s = mx >= x && mx < x + w && my >= y && my < y + h;
		if (i == null) {
			g.fill(x, y, x + w, y + h, 0x10A0783C);
			tracejado(g, x, y, w, h, LivroAntigo.misturar(PERGAMINHO, SEPIA, 0.55));
			final String t = "vaga livre";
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
		final String custo = i.energia() == null || i.energia() == 0 ? "—" : i.energia() + " " + Nomes.SIGLA_FOLEGO;
		final int cw = font.width(custo);
		g.drawString(font, LivroAntigo.caber(font, i.nome(), x + w - cw - 8 - nx), nx, y + 3, c, false);
		g.drawString(font, custo, x + w - 4 - cw, y + 3, TINTA_SUAVE, false);
		final String sub = fixa ? "Fixa: recupera fôlego" : s ? "Clique para tirar" : categoria(i.categoria())
				+ (i.poder() != null && i.poder() > 0 ? " · poder " + i.poder() : "");
		g.drawString(font, LivroAntigo.caber(font, sub, w - 12), x + 6, y + 12, fixa ? SEPIA : s ? VERMELHA : SEPIA, false);
		if (!fixa && id != null)
			areas.add(new Area(x, y, w, h, () -> alternar(id)));
	}

	private void paginaDireita(GuiGraphics g, Especie esp, Individuo ind, List<Aprendizado.Item> sabe, int x, int y, int w, int h,
			int mx, int my) {
		g.drawString(font, "Golpes aprendidos", x, y, VERMELHA, false);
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
				g.drawString(font, i.porMestre() ? "Mest" : "Nv " + i.nivel(), x, ly + 1, i.porMestre() ? LivroAntigo.TINTA_AZUL : SEPIA, false);
				int nx = x + 32;
				final String sp = LivroAntigo.spriteElemento(i.elemento());
				if (sp != null)
					g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), nx, ly, 10, 10);
				nx += 12;
				final String marca = leva ? "✔" : s ? "+" : "";
				g.drawString(font, LivroAntigo.caber(font, i.nome(), x + w - 12 - nx), nx, ly + 1, leva ? c : s ? c : TINTA, false);
				if (!marca.isEmpty())
					g.drawString(font, marca, x + w - font.width(marca), ly + 1, leva ? LivroAntigo.TINTA_VERDE : VERMELHA, false);
				areas.add(new Area(x - 2, ly - 1, w + 4, LINHA, () -> alternar(i.id())));
			} else {
				final Aprendizado.Item i = proximos.get(k - lista.size());
				g.drawString(font, "Nv " + i.nivel(), x, ly + 1, LivroAntigo.SEPIA_CLARA, false);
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

	private static String categoria(String c) {
		if (c == null)
			return "Suporte";
		return switch (c) {
			case "fisico" -> "Físico";
			case "magico" -> "Mágico";
			case "cura" -> "Cura";
			case "contra-ataque" -> "Contra-ataque";
			default -> Character.toUpperCase(c.charAt(0)) + c.substring(1);
		};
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
