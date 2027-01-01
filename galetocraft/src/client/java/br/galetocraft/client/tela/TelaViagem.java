package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.Jornada;
import br.galetocraft.casa.Jornadas;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.regiao.Andancas;
import br.galetocraft.regiao.Regioes;
import br.galetocraft.regiao.Regioes.Regiao;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.base.BaseRegras;

/**
 * A aba Viagem do poleiro. À esquerda, para onde ir (só regiões que a pessoa já conheceu), o que se traz de lá e quem vai; à direita, os
 * galetos parados na Caixa, com os que são daquela terra na frente. Com a turma na estrada, eles passam andando pela paisagem.
 */
public final class TelaViagem extends TelaBase {
	private static final int LARGURA = 376, CELULA = 34, ESQUERDA = 138, VAGA = 44;
	private static final double LONGE = 7.5;
	private static final int FUNDO = 0xFF1A0E08, CHEIO = 0xFFFFFFFF;

	private final Moradores.Abrir aberto;
	private int x0, y0, altura;
	private @Nullable Regiao regiao;
	private final List<UUID> vao = new ArrayList<>();
	private boolean lembrou;
	private final List<FormattedCharSequence> dica = new ArrayList<>();

	public TelaViagem(Moradores.Abrir aberto) {
		super(Textos.t("poleiro.titulo"));
		this.aberto = aberto;
	}

	@Override
	protected void init() {
		altura = TelaPoleiro.altura(height);
		x0 = (width - LARGURA) / 2;
		y0 = (height - altura) / 2 + 4;
		if (!lembrou)
			lembrar();
	}

	/** Abre já com a última viagem pronta: repetir é um toque só. */
	private void lembrar() {
		lembrou = true;
		final Jornada j = jornada();
		regiao = j == null ? null : Regioes.de(j.regiao());
		if (regiao == null)
			regiao = Regioes.todas().stream().filter(r -> Andancas.conhece(minecraft.player, r)).findFirst().orElse(null);
		if (j != null)
			Jornadas.livres(minecraft.player).stream().map(Guardado::id).filter(j.quem()::contains).forEach(vao::add);
	}

	private @Nullable Jornada jornada() {
		return minecraft.level != null && minecraft.level.getBlockEntity(aberto.onde()) instanceof PoleiroMemoria p ? p.jornada() : null;
	}

	@Override
	public void tick() {
		if (!minecraft.player.position().closerThan(Vec3.atCenterOf(aberto.onde()), LONGE) || !minecraft.level.getBlockState(aberto.onde()).is(PoleiroBlock.POLEIRO))
			onClose();
	}

	private void ler(Component frase, int cor) {
		dica.addAll(Galinheiro.frase(font, cor, frase));
	}

	private static void sprite(GuiGraphics g, String nome, int x, int y, int lado) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("trabalho/" + nome), x, y, lado, lado, CHEIO);
	}

	private static void caixa(GuiGraphics g, int x, int y, int w, int h, boolean acesa) {
		g.fill(x, y, x + w, y + h, acesa ? 0x90402818 : 0x66140A04);
		g.renderOutline(x, y, w, h, FUNDO);
	}

	private void frase(GuiGraphics g, String chave, int x, int y, int w, int cor) {
		for (FormattedCharSequence f : font.split(Textos.t(chave), w)) {
			g.drawString(font, f, x, y, cor, true);
			y += 10;
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		dica.clear();
		if (minecraft.player == null)
			return;
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		Terreiro.tabua(g, x0, y0, LARGURA, altura, false);
		Terreiro.faixaTitulo(g, font, x0 + LARGURA / 2, y0 - 7, AbasDoPoleiro.titulo(aberto.onde()), Terreiro.PANO_VERMELHO);
		if (AbasDoPoleiro.desenhar(g, toque, font, x0 + LARGURA / 2, y0, x0 + LARGURA, AbasDoPoleiro.VIAGEM, aberto, mx, my))
			ler(Textos.t("terreiro.batizar"), 0xFFF4E0);
		final Jornada j = jornada();
		final Regiao fora = j == null || j.voltou() ? null : Regioes.de(j.regiao());
		final int x = x0 + 12, y = y0 + 33;
		if (fora != null) {
			naEstrada(g, j, fora, y);
		} else if (regiao == null) {
			frase(g, "viagem.sem_regiao", x, y + 4, LARGURA - 24, Terreiro.SUAVE);
		} else {
			paraOnde(g, regiao, x, y, mx, my);
			quemVai(g, regiao, x, y + 90, mx, my);
			botao(g, "partir", x, y0 + altura - 32, ESQUERDA, 20, Textos.s("viagem.partir"), !vao.isEmpty(), mx, my, this::partir);
			quemPode(g, regiao, x + ESQUERDA + 14, y, mx, my);
		}
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	// ---------------------------------------------------------------- na estrada

	/** A paisagem grande, com eles passando a pé. */
	private void naEstrada(GuiGraphics g, Jornada j, Regiao r, int y) {
		final int vezes = altura >= 220 ? 5 : 4, w = Paisagem.L * vezes, h = Paisagem.A * vezes, x = x0 + (LARGURA - w) / 2;
		g.fill(x - 2, y - 2, x + w + 2, y + h + 2, FUNDO);
		Paisagem.desenhar(g, r, x, y, vezes, true);
		final List<Guardado> foram = EquipeTreinador.de(minecraft.player).todos().stream().filter(q -> j.quem().contains(q.id())).toList();
		g.enableScissor(x, y, x + w, y + h);
		final double anda = Util.getMillis() / 40.0;
		for (int i = 0; i < foram.size(); i++) {
			final double onde = (anda + i * 52) % (w + 60) - 50;
			figura(g, foram.get(i).especie(), x + (int) onde, y + h - 44 - (int) Math.abs(Math.sin((anda + i * 17) * 0.35) * 3), 40, CHEIO);
		}
		g.disableScissor();
		g.drawCenteredString(font, Textos.t("viagem.em", r.nome()), x0 + LARGURA / 2, y + h + 10, Terreiro.DOURADO);
		g.drawCenteredString(font, Textos.t("viagem.voltam"), x0 + LARGURA / 2, y + h + 23, Terreiro.TEXTO);
	}

	// ---------------------------------------------------------------- para onde, e o que há lá

	private void paraOnde(GuiGraphics g, Regiao r, int x, int y, int mx, int my) {
		final int w = Paisagem.L * 2, h = Paisagem.A * 2, px = x + (ESQUERDA - w) / 2;
		g.fill(px - 1, y - 1, px + w + 1, y + h + 1, FUNDO);
		Paisagem.desenhar(g, r, px, y, 2, true);
		g.fill(px, y + h - 12, px + w, y + h, 0xB01A0E08);
		g.drawCenteredString(font, r.nome(), px + w / 2, y + h - 10, 0xFF000000 | r.cor());
		for (int lado = -1; lado <= 1; lado += 2) {
			final int passo = lado, sx = lado < 0 ? x : x + ESQUERDA - 13;
			Terreiro.botao(g, font, sx, y + h / 2 - 10, 13, 20, lado < 0 ? "<" : ">", toque.por("seta" + lado, sx, y + h / 2 - 10, 13, 20, mx, my, () -> regiao = outra(r, passo)), true);
		}
		final int l = 42, cy = y + h + 5;
		for (int i = 0; i < r.traz().size(); i++) {
			final int cx = x + i * (l + 6);
			final ItemStack item = r.traz().get(i).pilha(1);
			final boolean acesa = toque.ler("traz" + i, cx, cy, l, 26, mx, my);
			caixa(g, cx, cy, l, 26, acesa);
			g.renderItem(item, cx + 4, cy + 5);
			g.drawString(font, "×" + item.getCount(), cx + 23, cy + 10, Terreiro.TEXTO, true);
			if (acesa) {
				ler(item.getHoverName(), 0xFFF4E0);
				ler(Textos.t("viagem.traz"), Galinheiro.DICA_SUAVE);
			}
		}
	}

	private Regiao outra(Regiao r, int passo) {
		final List<Regiao> todas = Regioes.todas();
		final int i = todas.indexOf(r);
		return IntStream.range(1, todas.size()).mapToObj(n -> todas.get(Math.floorMod(i + n * passo, todas.size()))).filter(q -> Andancas.conhece(minecraft.player, q)).findFirst().orElse(r);
	}

	// ---------------------------------------------------------------- quem vai

	/** As três vagas da viagem. Tocar em quem está numa o devolve. */
	private void quemVai(GuiGraphics g, Regiao r, int x, int y, int mx, int my) {
		final List<Guardado> livres = Jornadas.livres(minecraft.player);
		vao.removeIf(id -> livres.stream().noneMatch(q -> q.id().equals(id)));
		final int vagas = BaseRegras.jornada().galetos();
		for (int i = 0; i < vagas; i++) {
			final int cx = x + i * (VAGA + 3);
			final Guardado este = i < vao.size() ? achar(livres, vao.get(i)) : null;
			final boolean acesa = este == null ? toque.ler("vai" + i, cx, y, VAGA, VAGA, mx, my) : toque.por("vai" + i, cx, y, VAGA, VAGA, mx, my, () -> vao.remove(este.id()));
			caixa(g, cx, y, VAGA, VAGA, acesa);
			if (este == null) {
				g.blitSprite(RenderPipelines.GUI_TEXTURED, Terreiro.sprite("corpo_contorno"), cx + 11, y + 11, 22, 22, 0x80FFF4E0);
				if (acesa)
					ler(Textos.t("viagem.quem"), 0xFFF4E0);
				continue;
			}
			figura(g, este.especie(), cx + 2, y + 2, VAGA - 4, CHEIO);
			if (Jornadas.deLa(este, r))
				sprite(g, "casa", cx + 1, y + 1, 16);
			if (acesa)
				contar(este, r);
		}
	}

	private static @Nullable Guardado achar(List<Guardado> l, UUID id) {
		return l.stream().filter(q -> q.id().equals(id)).findFirst().orElse(null);
	}

	private void contar(Guardado q, Regiao r) {
		dica.addAll(Galinheiro.dica(font, q));
		if (Jornadas.deLa(q, r))
			ler(Textos.t("viagem.de_la"), 0x8FD08A);
		ler(Textos.t("plantel.ficha"), Galinheiro.DICA_SUAVE);
	}

	/** Os que estão parados na Caixa: primeiro os daquela terra, depois os mais novos no jogo, que têm mais a aprender. */
	private void quemPode(GuiGraphics g, Regiao r, int x, int y, int mx, int my) {
		final List<Guardado> l = Jornadas.livres(minecraft.player).stream()
				.sorted(Comparator.comparing((Guardado q) -> !Jornadas.deLa(q, r)).thenComparingInt(q -> q.individuo().nivel())).toList();
		final int colunas = 5, linhas = Math.max(1, (y0 + altura - 12 - (y + 13)) / CELULA);
		g.drawString(font, Textos.s("viagem.quem") + "  " + vao.size() + "/" + BaseRegras.jornada().galetos(), x, y + 1, Terreiro.TEXTO, true);
		if (l.isEmpty()) {
			frase(g, "viagem.sem_caixa", x, y + 18, x0 + LARGURA - 14 - x, Terreiro.SUAVE);
			return;
		}
		final int fila = rolagem.medir((l.size() + colunas - 1) / colunas, linhas);
		toque.lista(rolagem);
		for (int i = 0; i < colunas * linhas; i++) {
			final int k = fila * colunas + i, cx = x + i % colunas * CELULA, cy = y + 13 + i / colunas * CELULA;
			Galinheiro.sprite(g, "ninho_" + (1 + (k * 7 + k / 5) % 3), cx, cy, CELULA, CELULA);
			if (k >= l.size())
				continue;
			final Guardado q = l.get(k);
			final boolean vai = vao.contains(q.id()), acesa = toque.por("galeto" + k, cx, cy, CELULA, CELULA, mx, my, () -> escolher(q.id()), () -> minecraft.setScreen(new TelaGaleto(this, q)));
			figura(g, q.especie(), cx + 1, cy + (acesa ? 0 : 1), 32, vai ? 0x70FFFFFF : CHEIO);
			if (vai || acesa)
				g.renderOutline(cx, cy, CELULA, CELULA, Terreiro.DOURADO);
			if (Jornadas.deLa(q, r))
				sprite(g, "casa", cx + 1, cy + 1, 12);
			final String nv = String.valueOf(q.individuo().nivel());
			final int nx = cx + CELULA - 1 - font.width(nv), ny = cy + CELULA - 9;
			g.fill(nx - 2, ny - 1, cx + CELULA - 1, ny + 8, 0xC0241309);
			g.drawString(font, nv, nx, ny, Terreiro.TEXTO, false);
			if (acesa)
				contar(q, r);
		}
		toque.lista(null);
		rolagem.espiga(g, toque, x + colunas * CELULA + 4, y + 13, linhas * CELULA);
	}

	private void escolher(UUID quem) {
		if (!vao.remove(quem) && vao.size() < BaseRegras.jornada().galetos())
			vao.add(quem);
	}

	private void partir() {
		if (regiao == null || vao.isEmpty())
			return;
		ClientPlayNetworking.send(new Jornadas.Partir(aberto.onde(), regiao.id(), List.copyOf(vao)));
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PARROT_FLY, 1, 0.5f));
	}
}
