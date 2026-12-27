package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.client.foto.Fotos;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.foto.Album;
import br.galetocraft.foto.Album.Moldura;
import br.galetocraft.foto.Cena;
import br.galetocraft.foto.Estudio;
import br.galetocraft.foto.Foto;
import br.galetocraft.foto.Foto.Clima;
import br.galetocraft.foto.Foto.Hora;
import br.galetocraft.foto.Pose;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * O álbum de fotos do Galetário: um retrato por espécie, as doze cenas e, na última folha, as fotos mais novas e as molduras. Não há nota nem
 * estrela. Um toque abre a foto; as do rolo podem ser coladas no lugar da que está no álbum.
 */
public final class TelaAlbum extends TelaDoLivro {
	private static final int RETRATO_L = 48, RETRATO_A = 36, CENA_L = 68, CENA_A = 51, GRANDE_L = 160, GRANDE_A = 120, SETA = 14;
	/** Uma espécie que a pessoa já viu e ainda não fotografou: só o vulto, no papel. */
	private static final int VULTO = 0x59503820;
	/** Para mostrar uma moldura quando ainda não há foto nenhuma. */
	private static final Foto AMOSTRA = new Foto("pirococo", Pose.EXIBINDO, "campo", Hora.DIA, Clima.LIMPO, false, "", "", 0, Optional.empty(), "");

	/** As folhas do álbum: cada uma são as duas páginas. */
	private enum Folha { RETRATOS, CENAS, ROLO }

	private Folha folha = Folha.RETRATOS;
	private @Nullable Foto aberta;
	/** A foto aberta é uma do rolo. */
	private boolean doRolo;

	public TelaAlbum() {
		super(Textos.t("album.titulo"), null);
	}

	/** Esc fecha a foto primeiro. */
	@Override
	public void onClose() {
		if (aberta != null)
			aberta = null;
		else
			super.onClose();
	}

	private Album album() {
		return Album.de(minecraft.player);
	}

	private void abrir(Foto f, boolean rolo) {
		aberta = f;
		doRolo = rolo;
	}

	@Override
	protected void paginas(GuiGraphics g, LivroAntigo.Paginas lv, int mx, int my, float tick) {
		if (minecraft.player == null)
			return;
		final List<FormattedCharSequence> dica = new ArrayList<>();
		if (aberta != null)
			aberta(g, lv, mx, my);
		else {
			switch (folha) {
				case RETRATOS -> retratos(g, lv, mx, my, dica);
				case CENAS -> cenas(g, lv, mx, my, dica);
				case ROLO -> rolo(g, lv, mx, my, dica);
			}
			if (folha.ordinal() > 0)
				seta(g, "antes", lv.pe() + 8, lv.py() + 4, -1, mx, my);
			if (folha.ordinal() < Folha.values().length - 1)
				seta(g, "depois", lv.pd() - 8 - SETA, lv.py() + 4, 1, mx, my);
		}
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	private void seta(GuiGraphics g, String nome, int x, int y, int para, int mx, int my) {
		final boolean sobre = toque.por(nome, x, y, SETA, SETA, mx, my, () -> folha = Folha.values()[folha.ordinal() + para]);
		toque.folha();
		Terreiro.placa(g, x, y, SETA, SETA, sobre, true);
		for (int i = 0; i < 4; i++) // um triângulo, sem depender da letra
			g.fill(para < 0 ? x + 5 + i : x + 8 - i, y + 7 - i - 1, para < 0 ? x + 6 + i : x + 9 - i, y + 7 + i, Terreiro.TEXTO);
	}

	private void titulo(GuiGraphics g, Component texto, int de, int ate, int y, int cor) {
		g.drawString(font, texto, (de + ate - font.width(texto)) / 2, y, cor, false);
	}

	/** O nome da folha numa página e, na outra, quantas já estão coladas. */
	private void cabeca(GuiGraphics g, LivroAntigo.Paginas lv, String nome, int tem, int cabem) {
		titulo(g, Textos.t(nome), lv.pe(), lv.meio(), lv.py() + 7, LivroAntigo.TINTA_VERMELHA);
		titulo(g, Textos.t("album.quantas", tem, cabem), lv.meio(), lv.pd(), lv.py() + 7, tem == cabem ? LivroAntigo.TINTA_VERDE : LivroAntigo.TINTA_SUAVE);
	}

	// ---------------------------------------------------------------- as páginas

	/** O canto da foto que ocupa este lugar da página: as colunas se espalham por igual. */
	private static int[] lugar(LivroAntigo.Paginas lv, int naPagina, boolean direita, int colunas, int l, int a) {
		final int de = direita ? lv.meio() : lv.pe(), larg = lv.pd() - lv.meio(), passo = l + 2 * Fotos.BEIRINHA + 2, sobra = (larg - colunas * passo + 2) / 2;
		return new int[] { de + sobra + naPagina % colunas * passo + Fotos.BEIRINHA, lv.py() + 23 + naPagina / colunas * (a + 2 * Fotos.BEIRINHA + 1) };
	}

	private void retratos(GuiGraphics g, LivroAntigo.Paginas lv, int mx, int my, List<FormattedCharSequence> dica) {
		final Album album = album();
		cabeca(g, lv, "album.retratos", album.retratos().size(), DadosGaletocraft.get().totalEspecies());
		for (Especie e : DadosGaletocraft.get().especies()) {
			final int i = e.numero() - 1;
			if (i >= 2 * Album.RETRATOS_POR_PAGINA)
				continue;
			final int[] p = lugar(lv, i % Album.RETRATOS_POR_PAGINA, i >= Album.RETRATOS_POR_PAGINA, 3, RETRATO_L, RETRATO_A);
			final Foto f = album.retratos().get(e.id());
			if (f != null) {
				if (colada(g, "retrato_" + e.id(), f, album.moldura(), p[0], p[1], RETRATO_L, RETRATO_A, mx, my))
					dica.addAll(legenda(f));
				continue;
			}
			final boolean viu = Descobertas.de(minecraft.player).conhecimento(e.id()) != Descobertas.Conhecimento.DESCONHECIDA;
			final boolean sobre = vazio(g, "retrato_" + e.id(), p[0], p[1], RETRATO_L, RETRATO_A, !viu, mx, my);
			if (viu)
				figura(g, e.id(), p[0] + (RETRATO_L - 32) / 2, p[1] + 2, 32, VULTO);
			if (sobre) {
				if (viu)
					dica.add(Component.literal(e.nome()).withStyle(ChatFormatting.GOLD).getVisualOrderText());
				dica.addAll(font.split(Textos.t(viu ? "album.falta" : "album.oculta").withStyle(ChatFormatting.GRAY), 190));
			}
		}
	}

	private void cenas(GuiGraphics g, LivroAntigo.Paginas lv, int mx, int my, List<FormattedCharSequence> dica) {
		final Album album = album();
		cabeca(g, lv, "album.cenas", album.cenas().size(), Cena.values().length);
		for (Cena c : Cena.values()) {
			final int[] p = lugar(lv, c.ordinal() % Album.CENAS_POR_PAGINA, c.ordinal() >= Album.CENAS_POR_PAGINA, 2, CENA_L, CENA_A);
			final Foto f = album.cenas().get(c);
			final boolean sobre = f != null ? colada(g, "cena_" + c.id(), f, album.moldura(), p[0], p[1], CENA_L, CENA_A, mx, my) : vazio(g, "cena_" + c.id(), p[0], p[1], CENA_L, CENA_A, true, mx, my);
			if (!sobre)
				continue;
			dica.add(Textos.t("foto.cena." + c.id()).withStyle(ChatFormatting.GOLD).getVisualOrderText());
			if (f == null)
				dica.addAll(font.split(Textos.t("foto.cena." + c.id() + ".dica").withStyle(ChatFormatting.GRAY), 190));
			else
				dica.addAll(legenda(f));
		}
	}

	private void rolo(GuiGraphics g, LivroAntigo.Paginas lv, int mx, int my, List<FormattedCharSequence> dica) {
		final Album album = album();
		titulo(g, Textos.t("album.rolo"), lv.pe(), lv.meio(), lv.py() + 7, LivroAntigo.TINTA_VERMELHA);
		titulo(g, Textos.t("album.molduras"), lv.meio(), lv.pd(), lv.py() + 7, LivroAntigo.TINTA_VERMELHA);
		for (int i = 0; i < album.rolo().size(); i++) {
			final int[] p = lugar(lv, i, false, 3, RETRATO_L, RETRATO_A);
			final Foto f = album.rolo().get(i);
			if (f.inteira() && naFoto(g, "rolo_" + i, f, album.moldura(), p[0], p[1], RETRATO_L, RETRATO_A, true, mx, my))
				dica.addAll(legenda(f));
		}
		if (album.rolo().isEmpty()) {
			int y = lv.py() + 60;
			for (FormattedCharSequence l : font.split(Textos.t("album.rolo.vazio"), 130)) {
				g.drawString(font, l, (lv.pe() + lv.meio() - font.width(l)) / 2, y, LivroAntigo.TINTA_SUAVE, false);
				y += 10;
			}
		}
		final Foto amostra = album.rolo().stream().filter(Foto::inteira).findFirst().orElse(AMOSTRA);
		for (Moldura m : Moldura.values()) {
			final int[] p = lugar(lv, m.ordinal(), true, 2, CENA_L, CENA_A);
			final boolean tem = album.ganhou(m), esta = m == album.moldura();
			final boolean sobre = tem ? toque.por("moldura_" + m.id(), p[0] - 3, p[1] - 3, CENA_L + 6, CENA_A + 6, mx, my, () -> ClientPlayNetworking.send(new Estudio.Emoldurar(m)))
					: toque.ler("moldura_" + m.id(), p[0] - 3, p[1] - 3, CENA_L + 6, CENA_A + 6, mx, my);
			if (esta)
				g.renderOutline(p[0] - 5, p[1] - 5, CENA_L + 10, CENA_A + 10, 0xFF8A1414);
			if (tem)
				Fotos.emoldurada(g, amostra, m, p[0], p[1], CENA_L, CENA_A);
			else {
				Fotos.moldura(g, m, p[0], p[1], CENA_L, CENA_A);
				g.fill(p[0] - 3, p[1] - 3, p[0] + CENA_L + 3, p[1] + CENA_A + 3, 0x99E9D8AC);
				g.drawString(font, "?", p[0] + (CENA_L - font.width("?")) / 2, p[1] + CENA_A / 2 - 4, LivroAntigo.SEPIA, false);
			}
			if (!sobre)
				continue;
			dica.add(Textos.t("album.moldura." + m.id()).withStyle(ChatFormatting.GOLD).getVisualOrderText());
			if (!tem) {
				final int pagina = m.ordinal() - 1;
				final boolean deCenas = pagina >= Album.deRetratos();
				dica.addAll(font.split(Textos.t(deCenas ? "album.moldura.como.cenas" : "album.moldura.como.retratos", (deCenas ? pagina - Album.deRetratos() : pagina) + 1, album.coladas(pagina), Album.cabem(pagina))
						.withStyle(ChatFormatting.GRAY), 190));
			}
		}
	}

	/** Uma foto na página: um toque a abre. Devolve se está acesa. */
	private boolean colada(GuiGraphics g, String nome, Foto f, Moldura m, int x, int y, int l, int a, int mx, int my) {
		return naFoto(g, nome, f, m, x, y, l, a, false, mx, my);
	}

	private boolean naFoto(GuiGraphics g, String nome, Foto f, Moldura m, int x, int y, int l, int a, boolean rolo, int mx, int my) {
		final boolean sobre = toque.por(nome, x - 3, y - 3, l + 6, a + 6, mx, my, () -> abrir(f, rolo));
		toque.folha();
		g.fill(x - 2, y + a + 3, x + l + 4, y + a + 4, 0x40000000);
		g.fill(x + l + 3, y - 2, x + l + 4, y + a + 4, 0x40000000);
		Fotos.emoldurada(g, f, m, x, y, l, a);
		if (sobre)
			g.renderOutline(x - 4, y - 4, l + 8, a + 8, 0xFF8A1414);
		return sobre;
	}

	/** Um lugar sem foto: quatro cantoneiras no papel e, se é segredo, um ponto de interrogação. */
	private boolean vazio(GuiGraphics g, String nome, int x, int y, int l, int a, boolean segredo, int mx, int my) {
		final boolean sobre = toque.ler(nome, x - 3, y - 3, l + 6, a + 6, mx, my);
		g.fill(x, y, x + l, y + a, sobre ? 0x38A0783C : 0x20A0783C);
		final int cor = sobre ? LivroAntigo.TINTA_SUAVE : LivroAntigo.SEPIA_CLARA;
		for (int[] c : new int[][] { { x, y, 1, 1 }, { x + l, y, -1, 1 }, { x, y + a, 1, -1 }, { x + l, y + a, -1, -1 } })
			for (int i = 0; i < 6; i++) {
				final int cx = c[0] + c[2] * i - (c[2] < 0 ? 1 : 0), cy = c[1] - (c[3] < 0 ? 1 : 0);
				g.fill(cx, Math.min(cy, cy + c[3] * (5 - i)), cx + 1, Math.max(cy, cy + c[3] * (5 - i)) + 1, cor);
			}
		if (segredo)
			g.drawString(font, "?", x + (l - font.width("?")) / 2, y + a / 2 - 4, LivroAntigo.SEPIA, false);
		return sobre;
	}

	private List<FormattedCharSequence> legenda(Foto f) {
		final List<FormattedCharSequence> l = new ArrayList<>();
		l.add(Component.literal(f.quem()).withStyle(ChatFormatting.WHITE).getVisualOrderText());
		l.add(Textos.t("foto.pose." + f.pose().id()).withStyle(ChatFormatting.GRAY).getVisualOrderText());
		return l;
	}

	// ---------------------------------------------------------------- uma foto aberta

	private void aberta(GuiGraphics g, LivroAntigo.Paginas lv, int mx, int my) {
		final Album album = album();
		final Foto f = aberta;
		final int fx = (lv.pe() + lv.meio() - GRANDE_L) / 2, fy = lv.py() + (lv.ph() - GRANDE_A) / 2 - 4;
		g.fill(fx - 4, fy - 4, fx + GRANDE_L + 9, fy + GRANDE_A + 9, 0x30000000);
		Fotos.emoldurada(g, f, album.moldura(), fx, fy, GRANDE_L, GRANDE_A);
		final int x = lv.meio() + 14, larg = lv.pd() - x - 12;
		int y = lv.py() + 22;
		y = escrever(g, Component.literal(f.quem()), x, y, larg, LivroAntigo.TINTA_VERMELHA) + 2;
		y = escrever(g, Textos.t("foto.pose." + f.pose().id()), x, y, larg, LivroAntigo.TINTA) + 6;
		if (!f.lugar().isEmpty())
			y = escrever(g, f.onde(), x, y, larg, LivroAntigo.TINTA_SUAVE);
		y = escrever(g, Textos.t("foto.quando." + f.hora().getSerializedName(), f.dia()), x, y, larg, LivroAntigo.TINTA_SUAVE) + 8;
		if (f.cena().isPresent()) {
			LivroAntigo.ornamento(g, x, y, larg);
			escrever(g, Textos.t("foto.cena." + f.cena().get().id()), x, y + 8, larg, LivroAntigo.TINTA_VERMELHA);
		}
		int by = lv.py() + lv.ph() - 28;
		botao(g, "voltar", x + (larg - 110) / 2, by, 110, 18, Textos.s("album.voltar"), true, mx, my, () -> aberta = null);
		if (!doRolo)
			return;
		final int qual = album.rolo().indexOf(f);
		final boolean outroRetrato = !mesma(album.retratos().get(f.especie()), f), outraCena = f.cena().isPresent() && !f.equals(album.cenas().get(f.cena().get()));
		if (qual >= 0 && outraCena)
			botao(g, "na_cena", x + (larg - 110) / 2, by -= 22, 110, 18, Textos.s("album.colar.cena"), true, mx, my, () -> colar(qual, true));
		if (qual >= 0 && outroRetrato)
			botao(g, "no_retrato", x + (larg - 110) / 2, by -= 22, 110, 18, Textos.s("album.colar.retrato"), true, mx, my, () -> colar(qual, false));
		if (!outroRetrato && !outraCena)
			titulo(g, Textos.t("album.colada"), x, x + larg, by - 14, LivroAntigo.TINTA_VERDE);
	}

	/** O retrato colado é esta foto? Colada como retrato, ela não guarda a cena. */
	private static boolean mesma(@Nullable Foto noAlbum, Foto f) {
		return noAlbum != null && noAlbum.equals(f.semCena());
	}

	private void colar(int qual, boolean naCena) {
		ClientPlayNetworking.send(new Estudio.Colar(qual, naCena, aberta));
	}

	/** Escreve e devolve onde fica a linha de baixo. */
	private int escrever(GuiGraphics g, Component texto, int x, int y, int larg, int cor) {
		for (FormattedCharSequence l : font.split(texto, larg)) {
			g.drawString(font, l, x, y, cor, false);
			y += 10;
		}
		return y;
	}

	// ---------------------------------------------------------------- para as provas

	public String testeFolha() {
		return aberta != null ? "foto" : folha.name().toLowerCase(Locale.ROOT);
	}

	/** Só para a prova das telas: já nesta folha, com esta foto do rolo aberta ou nenhuma. */
	public static TelaAlbum teste(int folha, @Nullable Foto aberta, boolean doRolo) {
		final TelaAlbum t = new TelaAlbum();
		t.folha = Folha.values()[folha];
		if (aberta != null)
			t.abrir(aberta, doRolo);
		return t;
	}
}
