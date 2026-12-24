package br.galetocraft.client.tela;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.mapa.Filtro;
import br.galetocraft.client.mapa.Mapinha;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.registro.ModSons;
import br.galetocraft.texto.Textos;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * Opções do terreiro (fita "♪" do Galetário e o botão do mapa grande), só deste jogador, em duas partes: os sons, que tocam um
 * pedacinho quando o volume muda, e o mapinha, que aparece ao lado do jeito que vai ficar.
 */
public class TelaSons extends TelaBase {
	private static final int LARGURA = 316, TOPO = 32, LINHA = 24, BOTAO_A = 18, NOME = 106, ESCOLHAS = 190;
	/** O mapinha maior, com a folga dele até a beira da tela: a tábua dá licença. */
	private static final int MAPINHA = 106;

	/** Uma escolha: o texto (ou, sem desenho, só ele), se está valendo e o que fazer ao tocar nela. */
	private record Opcao(String texto, @Nullable Desenho desenho, BooleanSupplier vale, Runnable acao) {}

	private record Linha(String titulo, List<Opcao> opcoes) {}

	/** Desenha no meio de um botão, em vez do texto; o texto vira a dica. */
	private interface Desenho {
		void desenhar(GuiGraphics g, int cx, int cy, boolean vale);
	}

	private final Screen anterior;
	private final List<Linha> sons = List.of(escolha("sons.vozes", Opcoes::vozes, this::vozes, "sons.mudo", "sons.baixo", "sons.medio", "sons.alto"),
			escolha("sons.banda", Opcoes::musica, this::banda, "sons.mudo", "sons.baixo", "sons.medio", "sons.alto"),
			ligado("sons.canto_raro", Opcoes::cantoRaro, Opcoes::cantoRaro));
	private final List<Linha> mapa = List.of(ligado("mapa.op.mapinha", Opcoes::mapinha, Opcoes::mapinha),
			new Linha("mapa.op.canto", Stream.of(Opcoes.Canto.values()).map(TelaSons::canto).toList()),
			escolha("mapa.op.tamanho", Opcoes::mapinhaTamanho, Opcoes::mapinhaTamanho, "mapa.op.pequeno", "mapa.op.medio", "mapa.op.grande"),
			escolha("mapa.op.girar", () -> Opcoes.mapinhaGira() ? 1 : 0, i -> Opcoes.mapinhaGira(i == 1), "mapa.op.norte", "mapa.op.comigo"),
			ligado("mapa.op.coordenadas", Opcoes::mapinhaCoordenadas, Opcoes::mapinhaCoordenadas),
			new Linha("mapa.op.mostra", Stream.of(Filtro.values()).map(TelaSons::filtro).toList()));
	private boolean noMapa;

	/** O que está tocando de amostra. */
	private SoundInstance amostra;

	public TelaSons(Screen anterior) {
		this(anterior, false);
	}

	/** @param noMapa abre na parte do mapa em vez da de sons */
	public TelaSons(Screen anterior, boolean noMapa) {
		super(Textos.t("opcoes.titulo"));
		this.anterior = anterior;
		this.noMapa = noMapa;
	}

	private interface Liga {
		void liga(boolean sim);
	}

	private static Linha escolha(String titulo, IntSupplier escolhido, IntConsumer escolher, String... nomes) {
		return new Linha(titulo, IntStream.range(0, nomes.length).mapToObj(i -> new Opcao(nomes[i], null, () -> escolhido.getAsInt() == i, () -> escolher.accept(i))).toList());
	}

	private static Linha ligado(String titulo, BooleanSupplier vale, Liga liga) {
		return escolha(titulo, () -> vale.getAsBoolean() ? 1 : 0, i -> liga.liga(i == 1), "sons.desligado", "sons.ligado");
	}

	/** Uma telinha com o mapinha dourado no canto dele. */
	private static Opcao canto(Opcoes.Canto c) {
		final boolean direita = c != Opcoes.Canto.CIMA_ESQUERDA, baixo = c == Opcoes.Canto.BAIXO_DIREITA;
		return new Opcao("mapa.op.canto." + c.name().toLowerCase(java.util.Locale.ROOT), (g, cx, cy, vale) -> {
			g.fill(cx - 10, cy - 6, cx + 10, cy + 6, 0xFF1A0E07);
			g.fill(cx - 9, cy - 5, cx + 9, cy + 5, 0xFF7FA08A);
			final int x = direita ? cx + 4 : cx - 8, y = baixo ? cy : cy - 4;
			g.fill(x, y, x + 4, y + 4, vale ? Terreiro.DOURADO : 0xFFFFF0D8);
			g.renderOutline(x - 1, y - 1, 6, 6, 0xFF54351C);
		}, () -> Opcoes.mapinhaCanto() == c, () -> Opcoes.mapinhaCanto(c));
	}

	private static Opcao filtro(Filtro f) {
		return new Opcao("mapa.filtro." + f.nome(), (g, cx, cy, vale) -> TelaMapa.desenhoDoFiltro(g, f, cx, cy, vale), f::ligado, f::mudar);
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

	private List<Linha> linhas() {
		return noMapa ? mapa : sons;
	}

	private int altura() {
		return TOPO + linhas().size() * LINHA + 6;
	}

	/** No meio da tela; na parte do mapa, chega para o lado se o mapinha precisar do lugar. */
	private int x0() {
		final int meio = (width - LARGURA) / 2;
		return !noMapa ? meio : Opcoes.mapinhaCanto() == Opcoes.Canto.CIMA_ESQUERDA ? Math.max(meio, Math.min(MAPINHA, width - LARGURA - 3)) : Math.min(meio, Math.max(3, width - LARGURA - MAPINHA));
	}

	private int y0() {
		return (height - TOPO - mapa.size() * LINHA) / 2;
	}

	private int botaoL(int linha) {
		final int n = linhas().get(linha).opcoes().size();
		return (ESCOLHAS + 4) / n - 4;
	}

	private int botaoX(int linha, int i) {
		return x0() + 12 + NOME + i * (botaoL(linha) + 4);
	}

	private int botaoY(int linha) {
		return y0() + TOPO + linha * LINHA;
	}

	/** O meio de um botão, {x, y} (os testes clicam ali). */
	public double[] centro(int linha, int i) {
		return new double[] { botaoX(linha, i) + botaoL(linha) / 2.0, botaoY(linha) + BOTAO_A / 2.0 };
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		toque.comecar();
		if (noMapa) {
			Mapinha.amostra(g);
			g.nextStratum();
		}
		final int x = x0(), y = y0(), aba = (LARGURA - 24 - 4) / 2;
		Terreiro.tabua(g, x, y, LARGURA, altura(), false);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 9, title.getString(), Terreiro.PANO_VERDE);
		aba(g, "opcoes.sons", x + 12, y + 10, aba, !noMapa, mx, my, () -> noMapa = false);
		aba(g, "opcoes.mapa", x + 16 + aba, y + 10, aba, noMapa, mx, my, () -> noMapa = true);
		for (int l = 0; l < linhas().size(); l++) {
			final Linha linha = linhas().get(l);
			final List<FormattedCharSequence> nome = font.split(Textos.t(linha.titulo()), NOME - 4);
			for (int k = 0; k < nome.size(); k++)
				g.drawString(font, nome.get(k), x + 12, botaoY(l) + (BOTAO_A - nome.size() * 9) / 2 + 1 + k * 9, Terreiro.SUAVE, true);
			for (int i = 0; i < linha.opcoes().size(); i++)
				opcao(g, linha.opcoes().get(i), "opcao." + l + "." + i, botaoX(l, i), botaoY(l), botaoL(l), mx, my);
		}
		toque.contorno(g);
	}

	private void aba(GuiGraphics g, String nome, int x, int y, int w, boolean aberta, int mx, int my, Runnable abrir) {
		final boolean sobre = toque.por(nome, x, y, w, 16, mx, my, abrir);
		Terreiro.botao(g, font, x, y, w, 16, Textos.s(nome), aberta || sobre, true);
		if (aberta)
			g.fill(x + 6, y + 16, x + w - 6, y + 18, Terreiro.DOURADO);
	}

	private void opcao(GuiGraphics g, Opcao o, String nome, int x, int y, int w, int mx, int my) {
		final boolean sobre = toque.por(nome, x, y, w, BOTAO_A, mx, my, o.acao()), vale = o.vale().getAsBoolean();
		if (o.desenho() == null)
			Terreiro.botao(g, font, x, y, w, BOTAO_A, Textos.s(o.texto()), vale || sobre, true);
		else {
			Terreiro.placa(g, x, y, w, BOTAO_A, sobre, vale || sobre);
			o.desenho().desenhar(g, x + w / 2, y + BOTAO_A / 2, vale);
			if (sobre) {
				Terreiro.linha = new int[] { y, y + BOTAO_A }; // os desenhos são botões estreitos, lado a lado: a dica não cobre os vizinhos
				Terreiro.dica(g, font, font.split(Textos.t(o.texto()), 190), toque.ponteiroX(mx), toque.ponteiroY(my));
			}
		}
		// um traço dourado embaixo do que está valendo (a cor sozinha não diz)
		if (vale)
			g.fill(x + w / 2 - 8, y + BOTAO_A, x + w / 2 + 8, y + BOTAO_A + 2, Terreiro.DOURADO);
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
