package br.galetocraft.client.tela;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.Opcoes;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.registro.ModSons;
import br.galetocraft.texto.Textos;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;

/**
 * Sons do terreiro (fita "♪" do Galetário): volume das vozes, volume da bandinha e o canto de quem é raro. Só deste jogador.
 * Ao mexer num volume, toca um pedacinho para ele ouvir como ficou.
 */
public class TelaSons extends TelaBase {
	private static final int LARGURA = 270, ALTURA = 134, BOTAO_L = 58, BOTAO_A = 18, LINHA = 40;

	/** Uma linha de botões: os nomes, qual está escolhido e o que fazer ao escolher. */
	private record Linha(String titulo, String[] nomes, IntSupplier escolhido, IntConsumer escolher) {}

	private final Screen anterior;
	private final Linha[] linhas = {
			new Linha("sons.vozes", new String[] { "sons.mudo", "sons.baixo", "sons.medio", "sons.alto" }, Opcoes::vozes, this::vozes),
			new Linha("sons.banda", new String[] { "sons.mudo", "sons.baixo", "sons.medio", "sons.alto" }, Opcoes::musica, this::banda),
			new Linha("sons.canto_raro", new String[] { "sons.desligado", "sons.ligado" }, () -> Opcoes.cantoRaro() ? 1 : 0, i -> Opcoes.cantoRaro(i == 1)) };

	/** O que está tocando de amostra. */
	private SoundInstance amostra;

	public TelaSons(Screen anterior) {
		super(Textos.t("sons.titulo"));
		this.anterior = anterior;
	}

	/** Muda o volume das vozes e canta na voz do primeiro do Bando (ou de um galeto qualquer, para quem ainda não tem). */
	private void vozes(int nivel) {
		Opcoes.vozes(nivel);
		final List<EquipeTreinador.Guardado> bando = minecraft.player == null ? List.of() : EquipeTreinador.de(minecraft.player).equipe();
		ouvir(ModSons.VOZ.location(), bando.isEmpty() ? 1 : Vozes.tom(bando.get(0).especie()));
	}

	/** Muda o volume da bandinha e toca o primeiro som dela, se o jogo já tiver bandinha. */
	private void banda(int nivel) {
		Opcoes.musica(nivel);
		BuiltInRegistries.SOUND_EVENT.keySet().stream().filter(som -> GaletocraftMod.MOD_ID.equals(som.getNamespace()) && som.getPath().startsWith("banda."))
				.sorted().findFirst().ifPresent(som -> ouvir(som, 1));
	}

	/** Toca uma amostra ao pé do ouvido (no volume de {@link Opcoes}) e acerta o volume do que já estava tocando. */
	private void ouvir(Identifier som, float tom) {
		final SoundManager sons = minecraft.getSoundManager();
		sons.refreshCategoryVolume(SoundSource.MASTER);
		if (amostra != null)
			sons.stop(amostra);
		amostra = new SimpleSoundInstance(som, SoundSource.NEUTRAL, 1, tom, SoundInstance.createUnseededRandom(), false, 0,
				SoundInstance.Attenuation.NONE, 0, 0, 0, true);
		sons.play(amostra);
	}

	/** A última amostra tocada, ou null (para os testes, que não têm placa de som). */
	public SoundInstance amostra() {
		return amostra;
	}

	private int x0() {
		return (width - LARGURA) / 2;
	}

	private int y0() {
		return (height - ALTURA) / 2 + 4;
	}

	private int botaoX(int i) {
		return x0() + 12 + i * (BOTAO_L + 4);
	}

	private int botaoY(int linha) {
		return y0() + 25 + linha * LINHA;
	}

	/** O meio de um botão, {x, y} (os testes clicam ali). */
	public double[] centro(int linha, int i) {
		return new double[] { botaoX(i) + BOTAO_L / 2.0, botaoY(linha) + BOTAO_A / 2.0 };
	}

	/** O botão {linha, coluna} embaixo do mouse, ou null. */
	private int[] botao(double mx, double my) {
		for (int l = 0; l < linhas.length; l++)
			for (int i = 0; i < linhas[l].nomes().length; i++)
				if (mx >= botaoX(i) && mx < botaoX(i) + BOTAO_L && my >= botaoY(l) && my < botaoY(l) + BOTAO_A)
					return new int[] { l, i };
		return null;
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		Terreiro.tabua(g, x0(), y0(), LARGURA, ALTURA, false);
		Terreiro.faixaTitulo(g, font, x0() + LARGURA / 2, y0() - 7, title.getString(), Terreiro.PANO_VERDE);
		final int[] sobre = botao(mx, my);
		for (int l = 0; l < linhas.length; l++) {
			g.drawString(font, Textos.t(linhas[l].titulo()), botaoX(0), botaoY(l) - 11, Terreiro.SUAVE, true);
			for (int i = 0; i < linhas[l].nomes().length; i++)
				Terreiro.botao(g, font, botaoX(i), botaoY(l), BOTAO_L, BOTAO_A, Textos.s(linhas[l].nomes()[i]),
						linhas[l].escolhido().getAsInt() == i || sobre != null && sobre[0] == l && sobre[1] == i, true);
			// um ponto dourado embaixo do que está valendo (a cor sozinha não diz)
			final int e = linhas[l].escolhido().getAsInt();
			g.fill(botaoX(e) + BOTAO_L / 2 - 8, botaoY(l) + BOTAO_A, botaoX(e) + BOTAO_L / 2 + 8, botaoY(l) + BOTAO_A + 2, Terreiro.DOURADO);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		final int[] b = botao(evento.x(), evento.y());
		if (b == null)
			return super.mouseClicked(evento, duplo);
		linhas[b[0]].escolher().accept(b[1]);
		return true;
	}

	@Override
	public void onClose() {
		if (minecraft != null)
			minecraft.setScreen(anterior);
	}

	/** A amostra não continua tocando depois que a tela fecha. */
	@Override
	public void removed() {
		if (amostra != null)
			minecraft.getSoundManager().stop(amostra);
		super.removed();
	}
}
