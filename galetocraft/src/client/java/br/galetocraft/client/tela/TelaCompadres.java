package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.lacos.Compadres;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * Compadres de espiga (ideia 12): os dois galetos frente a frente, a espiga no meio e, embaixo, o que cada um pode ensinar.
 * O jogador escolhe um golpe de cada lado e segura o botão: a espiga se parte e os dois comem. Se um deles já tinha um golpe
 * de compadre, a tela diz qual ele esquece antes de valer.
 */
public class TelaCompadres extends TelaBase {
	private static final int LARGURA = 404, ALTURA = 226, PALCO_A = 88, LINHA = 13, LINHAS = 5, COLUNA = 186, LADO = 22;
	/** Tempos da cena, em ticks: a espiga se parte, os dois comem, os golpes aparecem. */
	private static final int PARTE = 8, COME = 46;

	private final Screen pai;
	private final UUID eu;
	private UUID outro;
	/** O golpe que cada lado ensina: [0] o da esquerda, [1] o da direita. */
	private final String[] ensina = { "", "" };
	private final int[] rolagem = { 0, 0 };
	private final Segurar segurar = new Segurar(24);
	private int agora, mandou = -1, partiu = -1;

	private record Area(int x, int y, int w, int h, Runnable acao) {}

	private final List<Area> areas = new ArrayList<>();

	public TelaCompadres(Screen pai, UUID galeto) {
		super(Textos.t("compadres.titulo"));
		this.pai = pai;
		this.eu = galeto;
	}

	@Override
	public void onClose() {
		if (minecraft != null)
			minecraft.setScreen(pai);
	}

	private EquipeTreinador equipe() {
		return minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA
				: minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
	}

	private static Especie especie(Guardado g) {
		return DadosGaletocraft.get().especie(g.especie());
	}

	/** Quem divide com ele. Também usada pelo teste. */
	public void escolher(UUID quem) {
		if (partiu >= 0 || quem.equals(outro))
			return;
		outro = quem;
		ensina[0] = ensina[1] = "";
		rolagem[0] = rolagem[1] = 0;
		segurar.esvaziar();
	}

	private void ensinar(int lado, String golpe) {
		ensina[lado] = golpe.equals(ensina[lado]) ? "" : golpe;
	}

	// ---------------------------------------------------------------- a cena

	@Override
	public void tick() {
		agora++;
		final Guardado a = equipe().achar(eu), b = outro == null ? null : equipe().achar(outro);
		if (a == null) {
			onClose();
			return;
		}
		final boolean cheio = segurar.tick();
		if (cheio && b != null && pode()) {
			ClientPlayNetworking.send(new Compadres.Dividir(eu, outro, ensina[0], ensina[1]));
			mandou = agora;
		}
		// a espiga só se parte quando o servidor confirma, pela equipe que ele manda de volta
		if (mandou >= 0 && partiu < 0) {
			if (b != null && ensina[1].equals(a.individuo().golpeDeCompadre()) && ensina[0].equals(b.individuo().golpeDeCompadre())) {
				partiu = agora;
				som(SoundEvents.BAMBOO_BREAK, 0.7f, 1);
			} else if (agora - mandou > 60) {
				mandou = -1;
				segurar.esvaziar();
			}
		}
		if (partiu >= 0) {
			final int t = agora - partiu;
			if (t >= PARTE + 4 && t < COME && (t - PARTE) % 9 == 4)
				som(SoundEvents.GENERIC_EAT.value(), 1.1f + 0.1f * ((t / 9) % 3), 0.7f);
			if (t == COME)
				som(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 0.6f);
		}
	}

	private void som(net.minecraft.sounds.SoundEvent s, float tom, float volume) {
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(s, tom, volume));
	}

	private boolean pode() {
		return !ensina[0].isEmpty() && !ensina[1].isEmpty() && mandou < 0;
	}

	// ---------------------------------------------------------------- desenho

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		areas.clear();
		final EquipeTreinador eq = equipe();
		final Guardado a = eq.achar(eu);
		if (a == null)
			return;
		final List<Guardado> outros = eq.equipe().stream().filter(q -> !q.id().equals(eu)).toList();
		if (outro != null && outros.stream().noneMatch(q -> q.id().equals(outro)))
			outro = null;
		if (outro == null && outros.size() == 1)
			escolher(outros.get(0).id());
		final Guardado b = outro == null ? null : eq.achar(outro);
		final List<FormattedCharSequence> dica = new ArrayList<>();

		final int x = (width - LARGURA) / 2, y = (height - ALTURA) / 2 + 5, dentro = x + 10, w = LARGURA - 20, topo = y + 12;
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.plumagem(g, dentro, topo, w, PALCO_A, 0xFF2B5633);
		g.fillGradient(dentro, topo + PALCO_A - 26, dentro + w, topo + PALCO_A, 0x00140A04, 0xB0140A04);
		g.renderOutline(dentro - 1, topo - 1, w + 2, PALCO_A + 2, COR_BORDA_FRACA);
		galeto(g, a, dentro + 2, topo + 1, true, tick);
		if (b != null)
			galeto(g, b, dentro + w - 112, topo + 1, false, tick);
		espiga(g, x + LARGURA / 2, topo + 28, b != null, tick);
		nome(g, a, dentro + 5, topo + PALCO_A - 11, false);
		if (b != null)
			nome(g, b, dentro + w - 5, topo + PALCO_A - 11, true);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_DOURADO);
		if (partiu < 0)
			quemDivide(g, outros, x + LARGURA / 2, topo + PALCO_A - LADO - 5, mx, my, dica);

		final int ly = topo + PALCO_A + 6, dx = dentro + w - COLUNA;
		if (partiu >= 0) {
			if (agora - partiu >= COME) {
				aprendeu(g, a, dentro, ly + 14, mx, my, dica);
				if (b != null)
					aprendeu(g, b, dx, ly + 14, mx, my, dica);
			}
		} else if (b != null) {
			lista(g, 0, a, b, dentro, ly, mx, my, dica);
			lista(g, 1, b, a, dx, ly, mx, my, dica);
		} else {
			g.drawCenteredString(font, Textos.s(outros.isEmpty() ? "compadres.sozinho" : "compadres.com_quem"), x + LARGURA / 2, ly + 34, Terreiro.TEXTO);
		}

		final int by = y + ALTURA - 27, bw = 200, bx = x + (LARGURA - bw) / 2;
		if (partiu >= 0 || b == null) {
			if (partiu < 0 || agora - partiu >= COME) {
				Terreiro.botao(g, font, bx + 40, by, bw - 80, 19, Textos.s("tela.voltar"), Galinheiro.sobre(mx, my, bx + 40, by, bw - 80, 19), true);
				areas.add(new Area(bx + 40, by, bw - 80, 19, this::onClose));
			}
		} else {
			segurar.desenhar(g, font, bx, by, bw, 19, Textos.s(pode() || mandou >= 0 ? "compadres.segure" : "compadres.escolha"), mx, my, tick, pode(), 0xFFB87A1C);
		}
		if (!dica.isEmpty())
			g.setTooltipForNextFrame(font, dica, mx, my, Terreiro.DICA);
	}

	/** Um dos dois, virado para o outro. Comendo, ele abaixa a cabeça em cada bicada. */
	private void galeto(GuiGraphics g, Guardado quem, int x, int y, boolean esquerda, float tick) {
		final float t = partiu < 0 ? 0 : agora - partiu + tick;
		final float bica = t < PARTE + 2 || t > COME ? 0 : Math.max(0, Mth.sin((t - PARTE) / 9f * Mth.TWO_PI));
		modeloGirado(g, quem.especie(), x, y + (int) (bica * 3), x + 110, y + PALCO_A - 12, esquerda ? -52 : 52, 6 + bica * 16, 0.86f);
	}

	private void nome(GuiGraphics g, Guardado quem, int x, int y, boolean direita) {
		final String n = LivroAntigo.caber(font, Apelidos.nome(quem).getString(), 130);
		g.drawString(font, n, direita ? x - font.width(n) : x, y, Terreiro.TEXTO, true);
	}

	/** A espiga inteira, tremendo enquanto o botão enche; depois as duas metades vão uma para cada um e somem às bicadas. */
	private void espiga(GuiGraphics g, int cx, int cy, boolean dois, float tick) {
		final int w = 144, h = 52, x = cx - w / 2, y = cy - 20;
		final float forca = segurar.quanto(tick);
		if (partiu < 0) {
			final int treme = forca > 0.05f ? Math.round(Mth.sin((agora + tick) * 2.6f) * 2.4f * forca) : 0;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, MeusRedutos.sprite("espiga"), x + treme, y, w, h, dois ? 0xFFFFFFFF : 0x80FFFFFF);
			return;
		}
		final float t = agora - partiu + tick, abre = Math.min(1, t / PARTE);
		final int anda = Math.round(30 * (1 - (1 - abre) * (1 - abre)));
		// cada bicada leva um pedaço, da quebra para fora
		final int comido = t < PARTE + 4 ? 0 : 1 + (int) ((t - PARTE - 4) / 9);
		final int resta = Math.max(0, 86 - comido * 20), restaDir = Math.max(0, 64 - comido * 15);
		if (t < COME) {
			g.enableScissor(x - 32, y, x - anda + resta, y + h);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, MeusRedutos.sprite("espiga_esquerda"), x - anda, y, w, h);
			g.disableScissor();
			g.enableScissor(x + w + anda - restaDir, y, x + w + 32, y + h);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, MeusRedutos.sprite("espiga_direita"), x + anda, y, w, h);
			g.disableScissor();
		}
		// grãos voando do meio, uma vez só
		for (int i = 0; i < 14 && t < 26; i++) {
			final double r = i * 2.39996, v = 2.2 + (i * 37 % 10) / 5.0;
			final double gx = cx + Math.cos(r) * v * t, gy = cy + 4 + Math.sin(r) * v * t * 0.7 - 1.4 * t + 0.11 * t * t;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, MeusRedutos.sprite("grao"), (int) gx, (int) gy, 4, 4, (int) (255 * Math.min(1, (26 - t) / 8)) << 24 | 0xFFFFFF);
		}
	}

	/** Os outros do Bando, para escolher com quem ele divide. */
	private void quemDivide(GuiGraphics g, List<Guardado> outros, int cx, int y, int mx, int my, List<FormattedCharSequence> dica) {
		int x = cx - outros.size() * (LADO + 2) / 2;
		for (Guardado o : outros) {
			final boolean ele = o.id().equals(outro), sobre = Galinheiro.sobre(mx, my, x, y, LADO, LADO);
			g.fill(x, y, x + LADO, y + LADO, ele ? 0xFF5A3A22 : 0xC0201008);
			figura(g, o.especie(), x + 1, y + 1, LADO - 2, ele || sobre || outro == null ? 0xFFFFFFFF : 0xB0FFFFFF);
			g.renderOutline(x, y, LADO, LADO, ele ? COR_BORDA : sobre ? BRANCO : COR_BORDA_FRACA);
			if (ele)
				g.fill(x + 4, y + LADO + 1, x + LADO - 4, y + LADO + 3, COR_BORDA);
			if (sobre)
				dica.addAll(Galinheiro.dica(font, o));
			areas.add(new Area(x, y, LADO, LADO, () -> escolher(o.id())));
			x += LADO + 2;
		}
	}

	/** O que {@code professor} pode ensinar: ícone do elemento, nome e poder; o resto, na dica. */
	private void lista(GuiGraphics g, int lado, Guardado professor, Guardado aluno, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final Lingua l = Lingua.daTela();
		final List<Aprendizado.Item> itens = Aprendizado.paraLer(Compadres.ensina(professor, aluno), l);
		g.drawString(font, Textos.s("compadres.ensina", especie(professor).nome()), x, y, Terreiro.DOURADO, true);
		if (Galinheiro.sobre(mx, my, x, y - 1, COLUNA - 14, 11))
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("compadres.fora.dica")));
		final int ly = y + 11;
		g.fill(x, ly, x + COLUNA, ly + LINHAS * LINHA + 2, 0x66140A04);
		g.renderOutline(x, ly, COLUNA, LINHAS * LINHA + 2, COR_BORDA_FRACA);
		if (itens.isEmpty())
			g.drawCenteredString(font, Textos.s("compadres.nada"), x + COLUNA / 2, ly + 28, Terreiro.SUAVE);
		rolagem[lado] = Math.clamp(rolagem[lado], 0, Math.max(0, itens.size() - LINHAS));
		for (int i = 0; i < LINHAS && rolagem[lado] + i < itens.size(); i++) {
			final Aprendizado.Item item = itens.get(rolagem[lado] + i);
			final int iy = ly + 1 + i * LINHA;
			final boolean sobre = Galinheiro.sobre(mx, my, x + 1, iy, COLUNA - 2, LINHA), este = item.id().equals(ensina[lado]);
			golpe(g, item, x + 1, iy, COLUNA - 2, este, sobre);
			if (sobre)
				dica.addAll(DicaGolpe.linhas(font, item));
			areas.add(new Area(x + 1, iy, COLUNA - 2, LINHA, () -> ensinar(lado, item.id())));
		}
		if (rolagem[lado] > 0)
			g.drawString(font, "▲", x + COLUNA - 14, y, Terreiro.SUAVE, true);
		if (rolagem[lado] + LINHAS < itens.size())
			g.drawString(font, "▼", x + COLUNA - 7, y, Terreiro.SUAVE, true);
		// o que o aluno perde
		final String antigo = aluno.individuo().golpeDeCompadre();
		final int ay = ly + LINHAS * LINHA + 4;
		if (!antigo.isEmpty() && Aprendizado.get().item(antigo) != null) {
			final String nome = Aprendizado.get().item(antigo).nome(l);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, MeusRedutos.sprite("compadre"), x, ay - 1, 9, 9);
			g.drawString(font, LivroAntigo.caber(font, "! " + Textos.s("compadres.esquece", especie(aluno).nome(), nome), COLUNA - 12), x + 12, ay, 0xFFFF9A7A, true);
			if (Galinheiro.sobre(mx, my, x, ay - 1, COLUNA, 10)) {
				dica.addAll(Galinheiro.frase(font, 0xFF9A7A, Textos.t("compadres.esquece", Apelidos.nome(aluno), nome)));
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("compadres.esquece.dica")));
			}
		}
	}

	private void golpe(GuiGraphics g, Aprendizado.Item item, int x, int y, int w, boolean este, boolean sobre) {
		if (este || sobre)
			g.fill(x, y, x + w, y + LINHA, este ? 0xFF6E4A1C : 0x50FFE0A0);
		final String sp = LivroAntigo.spriteElemento(item.elemento());
		if (sp != null)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), x + 3, y + 1, 11, 11);
		final String poder = poder(item.poder()), marca = este ? "✔ " : "";
		g.drawString(font, poder, x + w - 4 - font.width(poder), y + 3, Terreiro.SUAVE, true);
		g.drawString(font, marca + LivroAntigo.caber(font, item.nome(Lingua.daTela()), w - 26 - font.width(poder) - font.width(marca)), x + 17, y + 3,
				este ? Terreiro.TEXTO_SOBRE : Terreiro.TEXTO, true);
	}

	/** Depois de comer: "Vagaló aprendeu" e o golpe novo dele. */
	private void aprendeu(GuiGraphics g, Guardado quem, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final Aprendizado.Item item = Aprendizado.get().item(quem.individuo().golpeDeCompadre());
		if (item == null)
			return;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, MeusRedutos.sprite("compadre"), x, y, 9, 9);
		g.drawString(font, Textos.s("compadres.aprendeu", especie(quem).nome()), x + 13, y + 1, Terreiro.DOURADO, true);
		g.fill(x, y + 14, x + COLUNA, y + 14 + LINHA + 6, 0x66140A04);
		g.renderOutline(x, y + 14, COLUNA, LINHA + 6, COR_BORDA);
		golpe(g, item, x + 2, y + 17, COLUNA - 4, false, false);
		if (Galinheiro.sobre(mx, my, x, y + 14, COLUNA, LINHA + 6))
			dica.addAll(DicaGolpe.linhas(font, item));
	}

	// ---------------------------------------------------------------- mouse

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		if (segurar.clicar(evento.x(), evento.y()))
			return true;
		for (Area a : List.copyOf(areas))
			if (Galinheiro.sobre(evento.x(), evento.y(), a.x(), a.y(), a.w(), a.h())) {
				a.acao().run();
				return true;
			}
		return super.mouseClicked(evento, duplo);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent evento) {
		segurar.soltar();
		return super.mouseReleased(evento);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		rolagem[mx < width / 2.0 ? 0 : 1] -= (int) Math.signum(sy);
		return true;
	}

	/** Para o teste automático: escolhe um golpe de cada lado. */
	public void testeEnsinar(String um, String deOutro) {
		ensina[0] = um;
		ensina[1] = deOutro;
	}

	/** Para o teste automático: o meio do botão de segurar. */
	public double[] testeSegurar() {
		return new double[] { segurar.meioX(), segurar.meioY() };
	}

	/** Para o teste automático: há quantos ticks a espiga se partiu (−1 = ainda não). */
	public int testePartiu() {
		return partiu < 0 ? -1 : agora - partiu;
	}
}
