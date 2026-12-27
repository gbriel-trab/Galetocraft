package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoFichas;
import br.galetocraft.client.corrida.CorridaNaTela;
import br.galetocraft.corrida.Corrida;
import br.galetocraft.corrida.Corrida.Acabou;
import br.galetocraft.corrida.Corrida.Marca;
import br.galetocraft.corrida.Pista;
import br.galetocraft.corrida.Porteira;
import br.galetocraft.corrida.Volta;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.mundo.Rumo;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O quadro da pista, que se abre ao clicar numa porteira e na chegada: à esquerda o desenho dela no pergaminho, à direita quem corre e as
 * cinco melhores voltas daquela espécie. Tocar numa volta escolhe a sombra que vai correr do lado.
 */
public final class TelaPista extends TelaBase {
	private static final int LARGURA = 372, ALTURA = 202, MARGEM = 12, MAPA_L = 156, MAPA_A = 142, VAGA = 34, LINHA = 14, BOTAO_A = 20, FITA_A = 38;
	private static final int COLUNA = LARGURA - 3 * MARGEM - MAPA_L, PLACA = 11;
	/** A cor da sombra, no mapa das voltas e no mundo. */
	private static final int SOMBRA = 0xC0A8D0FF;
	private static final Identifier SETA = GaletocraftMod.id("textures/entity/corrida/seta_clara.png");

	private final Corrida.Abrir a;
	private @Nullable Guardado quem;
	/** De quem é a sombra que vai correr do lado; null = sem sombra. */
	private @Nullable UUID sombra;

	public TelaPista(Corrida.Abrir a) {
		super(a.titulo());
		this.a = a;
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Corrida.Abrir.TIPO, (abrir, ctx) -> {
			if (ctx.client().screen == null || ctx.client().screen instanceof TelaPista)
				ctx.client().setScreen(new TelaPista(abrir));
		});
	}

	@Override
	protected void init() {
		super.init();
		if (quem == null)
			escolher(bando().stream().filter(g -> a.deu().isPresent() && g.id().equals(a.deu().get().galeto())).findFirst()
					.orElseGet(() -> bando().stream().filter(TelaPista::grande).findFirst().orElse(null)));
	}

	private List<Guardado> bando() {
		return minecraft.player == null ? List.of() : EquipeTreinador.de(minecraft.player).equipe();
	}

	private static boolean grande(Guardado g) {
		return ColoFichas.sela(g.especie()) != null;
	}

	/** Quem corre. A sombra passa a ser a da própria pessoa com esta espécie ou, se ela não tem marca, a da volta mais rápida. */
	private void escolher(@Nullable Guardado g) {
		quem = g;
		final List<Marca> l = marcas();
		sombra = l.stream().map(Marca::quem).filter(this::eu).findFirst().orElse(l.isEmpty() ? null : l.getFirst().quem());
	}

	private boolean eu(UUID id) {
		return minecraft.player != null && id.equals(minecraft.player.getUUID());
	}

	private List<Marca> marcas() {
		return quem == null ? List.of() : a.placares().stream().filter(p -> p.especie().equals(quem.especie())).findFirst().map(Corrida.Placar::marcas).orElse(List.of());
	}

	private Porteira largada() {
		return a.porteiras().getFirst();
	}

	private boolean naLargada() {
		return minecraft.player != null && minecraft.player.blockPosition().closerThan(largada().onde(), Corrida.PERTO_DA_LARGADA);
	}

	private boolean podeCorrer() {
		return quem != null && grande(quem) && a.estado() == Pista.Estado.PRONTA && naLargada();
	}

	private void correr() {
		ClientPlayNetworking.send(new Corrida.Correr(a.pista(), quem.id(), Optional.ofNullable(sombra)));
		CorridaNaTela.vaiCorrer();
		onClose();
	}

	/** Só para as provas. */
	public Corrida.Abrir testeAbrir() {
		return a;
	}

	public @Nullable Guardado testeQuem() {
		return quem;
	}

	public @Nullable UUID testeSombra() {
		return sombra;
	}

	// ---------------------------------------------------------------- desenho

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = (width - LARGURA) / 2, y = (height - ALTURA) / 2 + 5;
		final List<FormattedCharSequence> dica = new ArrayList<>();
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		final Map<Porteira, int[]> placas = mapa(g, x + MARGEM, y + 14);
		embaixo(g, x + MARGEM, y + 14 + MAPA_A + 5);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 8, title.getString(), Terreiro.PANO_VERMELHO);
		final int cx = x + 2 * MARGEM + MAPA_L;
		vagas(g, cx, y + 14, mx, my, dica);
		placar(g, cx, y + 14 + VAGA + 7, mx, my, dica);
		final int by = y + ALTURA - 9 - BOTAO_A;
		if (a.minha() && a.estado() == Pista.Estado.BURACO) {
			if (botao(g, "fila", cx, by, COLUNA, BOTAO_A, Textos.s("corrida.tela.fila"), true, mx, my, () -> ClientPlayNetworking.send(new Corrida.Fila(a.pista()))))
				dica.addAll(font.split(Textos.t("corrida.tela.fila.dica"), 190));
		} else
			botao(g, "correr", cx, by, COLUNA, BOTAO_A, Textos.s(a.deu().isPresent() ? "corrida.tela.de_novo" : "corrida.tela.correr"), podeCorrer(), mx, my, this::correr);
		// quem anda pelo teclado passa primeiro por quem corre, e só depois pelas porteiras do desenho
		placas.forEach((q, r) -> {
			final Porteira outra = a.porteiras().get((a.porteiras().indexOf(q) + 1) % a.porteiras().size());
			if (toque.solta("porteira" + q.numero(), r[0], r[1], r[2], r[3], mx, my) && outra != q)
				dica.addAll(font.split(Textos.t("corrida.tela.trecho", q.numero(), outra.numero(), Pista.comprimento(q, outra)), 190));
		});
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	/** Os cinco do Bando; só os grandes se acendem. */
	private void vagas(GuiGraphics g, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final List<Guardado> bando = bando();
		for (int i = 0; i < 5; i++) {
			final int vx = x + i * (VAGA + 3);
			if (i >= bando.size()) {
				g.fill(vx, y, vx + VAGA, y + VAGA, 0x44140A04);
				g.renderOutline(vx, y, VAGA, VAGA, 0x886A4A2A);
				continue;
			}
			final Guardado b = bando.get(i);
			final boolean pode = grande(b), ele = quem != null && b.id().equals(quem.id());
			final boolean sobre = pode ? toque.por("galeto" + i, vx, y, VAGA, VAGA, mx, my, () -> escolher(b)) : toque.ler("galeto" + i, vx, y, VAGA, VAGA, mx, my);
			g.fill(vx, y, vx + VAGA, y + VAGA, !pode ? 0x55140A04 : sobre ? COR_CARTAO_SOBRE : ele ? 0xFF4A3220 : 0x88140A04);
			figura(g, b.especie(), vx + 2, y + 2, VAGA - 4, pode ? 0xFFFFFFFF : 0xFF5E5048);
			g.renderOutline(vx, y, VAGA, VAGA, ele ? COR_BORDA : COR_BORDA_FRACA);
			if (!sobre)
				continue;
			dica.addAll(Galinheiro.dica(font, b));
			final int decimos = (int) Math.round(ColoFichas.velocidade(b.especie()) * 10);
			dica.addAll(font.split(pode ? Textos.t("corrida.tela.velocidade", Textos.t("peso.numero", decimos / 10, decimos % 10)).withStyle(ChatFormatting.GOLD)
					: Textos.t("corrida.tela.pequeno").withStyle(ChatFormatting.GRAY), 190));
		}
	}

	// ---------------------------------------------------------------- as voltas

	private void placar(GuiGraphics g, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		if (quem == null) {
			linhas(g, Textos.t(bando().isEmpty() ? "desafio.sem_bando" : "corrida.tela.sem_grande"), x + COLUNA / 2, y + 24, COLUNA - 8, Terreiro.SUAVE);
			return;
		}
		g.drawString(font, Textos.s("corrida.tela.melhores", DadosGaletocraft.get().especie(quem.especie()).nome()), x + 1, y, Terreiro.DOURADO, true);
		final List<Marca> l = marcas();
		if (l.isEmpty()) {
			linhas(g, Textos.t("corrida.tela.ninguem"), x + COLUNA / 2, y + 26, COLUNA - 8, Terreiro.SUAVE);
			return;
		}
		int ly = y + 12;
		for (int i = 0; i < l.size(); i++, ly += LINHA) {
			final Marca m = l.get(i);
			final boolean ela = m.quem().equals(sombra), minha = eu(m.quem()), nova = a.deu().isPresent() && a.deu().get().lugar() == i + 1 && minha;
			final boolean sobre = toque.por("volta" + i, x, ly, COLUNA, LINHA - 1, mx, my, () -> sombra = m.quem());
			g.fill(x, ly, x + COLUNA, ly + LINHA - 1, sobre ? COR_CARTAO_SOBRE : nova ? 0xFF6A4A14 : ela ? 0xFF3A2A34 : 0x88140A04);
			g.renderOutline(x, ly, COLUNA, LINHA - 1, ela ? SOMBRA : COR_BORDA_FRACA);
			final int cor = minha ? Terreiro.DOURADO : Terreiro.TEXTO;
			final String tempo = Volta.texto(m.tempo()).getString();
			g.drawString(font, String.valueOf(i + 1), x + 5, ly + 3, i == 0 ? Terreiro.DOURADO : Terreiro.SUAVE, true);
			g.drawString(font, LivroAntigo.caber(font, m.nome(), COLUNA - 74), x + 15, ly + 3, cor, true);
			g.drawString(font, tempo, x + COLUNA - 18 - font.width(tempo), ly + 3, cor, true);
			if (ela)
				figura(g, quem.especie(), x + COLUNA - 14, ly + 1, 11, SOMBRA);
			if (sobre) {
				dica.addAll(font.split(Textos.t("corrida.tela.com", m.nome(), m.galeto()).withStyle(ChatFormatting.GOLD), 190));
				dica.addAll(font.split(Textos.t(ela ? "corrida.tela.contra" : "corrida.tela.escolher").withStyle(ChatFormatting.GRAY), 190));
			}
		}
		final boolean sem = sombra == null, sobre = toque.por("sem_sombra", x, ly + 2, COLUNA, LINHA - 1, mx, my, () -> sombra = null);
		g.fill(x, ly + 2, x + COLUNA, ly + 1 + LINHA, sobre ? COR_CARTAO_SOBRE : 0x55140A04);
		g.renderOutline(x, ly + 2, COLUNA, LINHA - 1, sem ? SOMBRA : COR_BORDA_FRACA);
		final String txt = Textos.s("corrida.tela.sem_sombra");
		g.drawString(font, txt, x + (COLUNA - font.width(txt)) / 2, ly + 5, sem ? Terreiro.TEXTO : Terreiro.SUAVE, true);
	}

	private void linhas(GuiGraphics g, Component texto, int meio, int y, int largo, int cor) {
		for (FormattedCharSequence l : font.split(texto, largo)) {
			g.drawString(font, l, meio - font.width(l) / 2, y, cor, true);
			y += 10;
		}
	}

	/** Embaixo do desenho: quantas porteiras e que tamanho, e o que falta para correr. */
	private void embaixo(GuiGraphics g, int x, int y) {
		final int meio = x + MAPA_L / 2;
		if (a.estado() == Pista.Estado.PRONTA) {
			linhas(g, Textos.t("corrida.tela.porteiras", a.porteiras().size(), Pista.comprimento(a.porteiras())), meio, y, MAPA_L, Terreiro.DOURADO);
			if (!naLargada() && minecraft.player != null)
				linhas(g, Textos.t("corrida.tela.largada", Rumo.longe(minecraft.player.position(), largada().onde()), Rumo.nome(minecraft.player.position(), largada().onde())), meio, y + 11, MAPA_L,
						Terreiro.SUAVE);
			return;
		}
		linhas(g, switch (a.estado()) {
			case BURACO -> Textos.t("corrida.tela.buraco", a.a());
			case LONGE -> Textos.t("corrida.tela.longe", a.a(), a.b(), a.blocos(), Pista.LONGE);
			default -> Textos.t(a.a() == 1 ? "corrida.tela.falta" : "corrida.tela.faltam", a.a());
		}, meio, y + 3, MAPA_L, Terreiro.TEXTO);
	}

	// ---------------------------------------------------------------- o desenho da pista

	/** Devolve onde ficou a placa de cada porteira: x, y, largura e altura. */
	private Map<Porteira, int[]> mapa(GuiGraphics g, int x, int y) {
		g.fill(x - 2, y - 2, x + MAPA_L + 2, y + MAPA_A + 2, 0xFF1D0F08);
		g.fill(x, y, x + MAPA_L, y + MAPA_A, LivroAntigo.PERGAMINHO);
		LivroAntigo.prancha(g, x + 2, y + 2, MAPA_L - 4, MAPA_A - 4, LivroAntigo.SEPIA);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("mapa/norte"), x + MAPA_L - 20, y + 7, 13, 12);
		final List<Porteira> p = a.porteiras();
		// cabe tudo, com o norte para cima, no que a fita do resultado deixa livre
		int x0 = Integer.MAX_VALUE, z0 = x0, x1 = Integer.MIN_VALUE, z1 = x1;
		for (Porteira q : p) {
			x0 = Math.min(x0, q.onde().getX());
			x1 = Math.max(x1, q.onde().getX());
			z0 = Math.min(z0, q.onde().getZ());
			z1 = Math.max(z1, q.onde().getZ());
		}
		final int livre = MAPA_A - (a.deu().isPresent() ? FITA_A : 0);
		final double k = Math.min((MAPA_L - 34.0) / Math.max(x1 - x0, 20), (livre - 34.0) / Math.max(z1 - z0, 20)), mex = (x0 + x1) / 2.0, mez = (z0 + z1) / 2.0;
		final int cx = x + MAPA_L / 2, cy = y + livre / 2;
		final int n = p.size();
		for (int i = 0; i < n && n > 1; i++) {
			final Porteira q = p.get(i), r = p.get((i + 1) % n);
			final boolean fecha = i == n - 1;
			if (fecha ? a.estado() != Pista.Estado.PRONTA && a.estado() != Pista.Estado.LONGE : r.numero() != q.numero() + 1)
				continue;
			final boolean longe = a.estado() == Pista.Estado.LONGE && q.numero() == a.a();
			trecho(g, cx + k * (q.onde().getX() - mex), cy + k * (q.onde().getZ() - mez), cx + k * (r.onde().getX() - mex), cy + k * (r.onde().getZ() - mez),
					longe ? LivroAntigo.TINTA_VERMELHA : LivroAntigo.TINTA_SUAVE);
		}
		final Map<Porteira, int[]> placas = new LinkedHashMap<>();
		for (int i = n - 1; i >= 0; i--) {
			final Porteira q = p.get(i);
			final String num = String.valueOf(q.numero());
			final int l = Math.max(PLACA, font.width(num) + 5), qx = (int) Math.round(cx + k * (q.onde().getX() - mex)) - l / 2, qy = (int) Math.round(cy + k * (q.onde().getZ() - mez)) - PLACA / 2;
			final int cor = 0xFF000000 | q.cor().getTextureDiffuseColor();
			final boolean clara = Mth.clamp((299 * (cor >> 16 & 255) + 587 * (cor >> 8 & 255) + 114 * (cor & 255)) / 1000, 0, 255) > 150;
			if (q.numero() == 1)
				for (int c = 0; c < l; c++)
					for (int f = 0; f < 2; f++)
						g.fill(qx + c, qy - 3 + f, qx + c + 1, qy - 2 + f, (c / 2 + f) % 2 == 0 ? 0xFF26201E : 0xFFF2ECDC);
			g.fill(qx, qy, qx + l, qy + PLACA, cor);
			g.renderOutline(qx - 1, qy - 1, l + 2, PLACA + 2, q.numero() == a.qual() ? 0xFFFFC23D : LivroAntigo.TINTA);
			g.drawString(font, num, qx + (l - font.width(num) + 1) / 2, qy + 2, clara ? LivroAntigo.TINTA : 0xFFFFF8E6, !clara);
			placas.put(q, new int[] { qx - 1, qy - 1, l + 2, PLACA + 2 });
		}
		if (minecraft.player != null) {
			final Vec3 eu = minecraft.player.position();
			double ex = cx + k * (eu.x - 0.5 - mex), ey = cy + k * (eu.z - 0.5 - mez);
			for (Porteira q : p) { // em cima de uma porteira, encosta do lado dela: o número continua à vista
				final double qx = cx + k * (q.onde().getX() - mex), qy = cy + k * (q.onde().getZ() - mez), dx = ex - qx, dy = ey - qy, d = Math.hypot(dx, dy);
				if (d < PLACA) {
					final double paraOnde = d < 0.5 ? Math.atan2(cy - qy, cx - qx) : Math.atan2(dy, dx);
					ex = qx + PLACA * Math.cos(paraOnde);
					ey = qy + PLACA * Math.sin(paraOnde);
				}
			}
			if (ex > x + 8 && ex < x + MAPA_L - 8 && ey > y + 8 && ey < y + livre - 8) {
				g.pose().pushMatrix();
				g.pose().translate((float) ex, (float) ey);
				g.pose().rotate((minecraft.player.getYRot() + 180) * Mth.DEG_TO_RAD);
				g.blit(RenderPipelines.GUI_TEXTURED, SETA, -5, -5, 0, 0, 10, 10, 10, 10, 0xFFFF6A50);
				g.pose().popMatrix();
			}
		}
		a.deu().ifPresent(d -> deu(g, d, x, y + MAPA_A - FITA_A));
		return placas;
	}

	/** De uma porteira à outra, em riscos, com uma ponta de seta no meio do caminho. */
	private static void trecho(GuiGraphics g, double x1, double y1, double x2, double y2, int cor) {
		final int longe = (int) Math.hypot(x2 - x1, y2 - y1);
		g.pose().pushMatrix();
		g.pose().translate((float) x1, (float) y1);
		g.pose().rotate((float) Math.atan2(y2 - y1, x2 - x1));
		final boolean cabe = longe > 26;
		for (int i = 0; i < longe; i += 6)
			if (!cabe || Math.abs(i + 2 - longe / 2) > 5)
				g.fill(i, -1, Math.min(i + 4, longe), 1, cor);
		if (cabe)
			for (int i = 0; i < 8; i++)
				g.fill(longe / 2 + i - 4, i / 2 - 4, longe / 2 + i - 3, 4 - i / 2, cor);
		g.pose().popMatrix();
	}

	/** Como foi a volta que acabou agora: o tempo grande e o que ela valeu. */
	private void deu(GuiGraphics g, Acabou d, int x, int y) {
		g.fill(x, y, x + MAPA_L, y + FITA_A, 0xF02B1B13);
		g.fill(x, y, x + MAPA_L, y + 1, COR_BORDA);
		final boolean bom = d.lugar() == 1 || d.venceuASombra() || d.antes() == 0 || d.tempo() < d.antes();
		final String tempo = Volta.texto(d.tempo()).getString();
		g.pose().pushMatrix();
		g.pose().translate(x + MAPA_L / 2f, y + 6);
		g.pose().scale(2, 2);
		g.drawString(font, tempo, -font.width(tempo) / 2, 0, bom ? Terreiro.DOURADO : Terreiro.TEXTO, true);
		g.pose().popMatrix();
		final boolean primeira = d.antes() == 0 && marcas().size() == 1;
		linhas(g, d.lugar() == 1 && !primeira ? Textos.t("corrida.tela.recorde") : d.venceuASombra() ? Textos.t("corrida.tela.venceu") : d.antes() == 0 ? Textos.t("corrida.tela.primeira")
				: d.tempo() < d.antes() ? Textos.t("corrida.tela.melhorou") : Textos.t("corrida.tela.quase", Volta.texto(d.antes())), x + MAPA_L / 2, y + 26, MAPA_L, bom ? Terreiro.TEXTO : Terreiro.SUAVE);
	}
}
