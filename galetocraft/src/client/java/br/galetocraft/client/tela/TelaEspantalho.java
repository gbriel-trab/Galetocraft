package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.desafio.Bilhete;
import br.galetocraft.desafio.Espantalhos;
import br.galetocraft.desafio.EspantalhoBlock;
import br.galetocraft.desafio.Ficha;
import br.galetocraft.registro.BlocoAlto;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.texto.Textos;
import com.mojang.math.Transformation;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.BlockDisplayEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Espantalho desafiante. Quem passa vê de quem ele é, os três galetos e se a vitória ainda vale XP hoje, e aceita ou não. O dono vê
 * duas páginas: quem luta por ele (três do Bando ou do Plantel) e os bilhetes que ficaram no chapéu.
 */
public class TelaEspantalho extends TelaBase {
	private static final int ALTURA = 206, MARGEM = 10, RETRATO_L = 92, BOTAO_A = 20;
	private static final int COLUNA_DONO = 226, COLUNA_VISITA = 150;
	/** Quem pode lutar: figura e nível, de seis em seis, com a barra do lado. */
	private static final int CELULA_L = 36, CELULA_A = 37, COLUNAS = 6, FILAS = 2, VAGA_L = 72, VAGA_A = 36;
	private static final double LONGE = 8;

	private Espantalhos.Abrir dele;
	private boolean lendo;
	/** Os escolhidos, na ordem de entrar (null = os que já estão lá, sem mexer). */
	private List<UUID> escolha;
	private int fila, rolagem;
	private long salvoAte;
	private int mouseX = -1, mouseY = -1;
	private boolean andou;

	public TelaEspantalho(Espantalhos.Abrir dele) {
		super(Component.empty());
		this.dele = dele;
		this.lendo = dele.novos();
	}

	public BlockPos onde() {
		return dele.onde();
	}

	/** O servidor guardou a cópia nova. */
	public void atualizar(Espantalhos.Abrir novo) {
		dele = novo;
		escolha = null;
		salvoAte = Util.getMillis() + 1800;
	}

	private int coluna() {
		return dele.meu() ? COLUNA_DONO : COLUNA_VISITA;
	}

	private int largura() {
		return 3 * MARGEM + RETRATO_L + coluna();
	}

	private int x0() {
		return (width - largura()) / 2;
	}

	private int y0() {
		return (height - ALTURA) / 2 + 4;
	}

	private int colunaX() {
		return x0() + 2 * MARGEM + RETRATO_L;
	}

	/** Botões de baixo: 0 = aceitar ou guardar, 1 = agora não ou treinar. Na visita eles ficam um em cima do outro. */
	private int[] botaoEm(int i) {
		final int meia = (coluna() - 4) / 2, baixo = y0() + ALTURA - MARGEM - 2 - BOTAO_A;
		return dele.meu() ? new int[] { colunaX() + i * (meia + 4), baixo, meia, BOTAO_A }
				: new int[] { colunaX(), baixo - (1 - i) * (BOTAO_A + 3), coluna(), BOTAO_A };
	}

	private int[] abaEm(int i) {
		final int meia = (coluna() - 4) / 2;
		return new int[] { colunaX() + i * (meia + 4), y0() + 13, meia, 18 };
	}

	private int[] vagaEm(int i) {
		return new int[] { colunaX() + i * (VAGA_L + 5), y0() + 46, VAGA_L, VAGA_A };
	}

	private int celulasY() {
		return y0() + 92;
	}

	private static boolean sobre(int[] c, double mx, double my) {
		return Galinheiro.sobre(mx, my, c[0], c[1], c[2], c[3]);
	}

	/** O meio de um lugar da tela, para o teste automático clicar: "botao", "aba", "vaga" ou "galeto". */
	public double[] testeLugar(String qual, int i) {
		final int[] c = switch (qual) {
			case "botao" -> botaoEm(i);
			case "aba" -> abaEm(i);
			case "vaga" -> vagaEm(i);
			default -> celulaEm(i);
		};
		return new double[] { c[0] + c[2] / 2.0, c[1] + c[3] / 2.0 };
	}

	// ---------------------------------------------------------------- o que o dono escolhe

	private List<Guardado> meus() {
		return minecraft.player == null ? List.of() : EquipeTreinador.de(minecraft.player).todos().stream()
				.filter(g -> DadosGaletocraft.get().especie(g.especie()) != null).toList();
	}

	private Guardado meu(UUID id) {
		return minecraft.player == null ? null : EquipeTreinador.de(minecraft.player).achar(id);
	}

	/** Os marcados agora: a escolha nova ou os da cópia guardada que ainda são deste jogador. */
	private List<UUID> marcados() {
		return escolha != null ? escolha : dele.trio().stream().map(Ficha::id).filter(id -> meu(id) != null).toList();
	}

	private void marcar(UUID id) {
		final List<UUID> l = new ArrayList<>(marcados());
		if (!l.remove(id)) {
			if (l.size() >= 3)
				l.remove(2);
			l.add(id);
		}
		escolha = l;
	}

	/** Tira quem está nesta vaga. Quem já saiu do Plantel continua na cópia guardada, e também pode ser tirado. */
	private void tirar(int vaga) {
		final List<UUID> vistos = escolha != null ? escolha : dele.trio().stream().map(Ficha::id).toList();
		if (vaga >= vistos.size())
			return;
		final List<UUID> l = new ArrayList<>(marcados());
		l.remove(vistos.get(vaga));
		escolha = l;
	}

	/** A escolha é a mesma da cópia guardada? Aí o botão só atualiza o retrato. */
	private boolean mesmos() {
		return marcados().equals(dele.trio().stream().map(Ficha::id).toList());
	}

	private int ultimaFila() {
		return Math.max(0, (meus().size() + COLUNAS - 1) / COLUNAS - FILAS);
	}

	private int[] celulaEm(int i) {
		final int k = i - fila * COLUNAS;
		return new int[] { colunaX() + (k % COLUNAS) * CELULA_L, celulasY() + Math.floorDiv(k, COLUNAS) * CELULA_A, CELULA_L - 1, CELULA_A - 1 };
	}

	private Guardado galetoEm(double mx, double my) {
		final List<Guardado> l = meus();
		for (int i = fila * COLUNAS; i < Math.min(l.size(), (fila + FILAS) * COLUNAS); i++)
			if (sobre(celulaEm(i), mx, my))
				return l.get(i);
		return null;
	}

	// ---------------------------------------------------------------- cliques

	@Override
	public void tick() {
		if (minecraft.player == null || minecraft.player.position().distanceToSqr(dele.onde().getCenter()) > LONGE * LONGE)
			onClose();
	}

	private void lutar() {
		ClientPlayNetworking.send(new Espantalhos.Lutar(dele.onde()));
		onClose();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		final double mx = evento.x(), my = evento.y();
		if (!dele.meu()) {
			if (sobre(botaoEm(0), mx, my))
				lutar();
			else if (sobre(botaoEm(1), mx, my))
				onClose();
			else
				return super.mouseClicked(evento, duplo);
			return true;
		}
		for (int i = 0; i < 2; i++)
			if (sobre(abaEm(i), mx, my)) {
				lendo = i == 1;
				return true;
			}
		if (lendo)
			return super.mouseClicked(evento, duplo);
		if (sobre(botaoEm(0), mx, my) && !marcados().isEmpty())
			ClientPlayNetworking.send(new Espantalhos.Escolher(dele.onde(), List.copyOf(marcados())));
		else if (sobre(botaoEm(1), mx, my) && !dele.trio().isEmpty())
			lutar();
		else if (galetoEm(mx, my) != null)
			marcar(galetoEm(mx, my).id());
		else {
			for (int i = 0; i < 3; i++)
				if (sobre(vagaEm(i), mx, my)) {
					tirar(i);
					return true;
				}
			return super.mouseClicked(evento, duplo);
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		if (lendo)
			rolagem = Math.max(0, rolagem - (int) (Math.signum(dy) * 16));
		else
			fila = Math.clamp(fila - (int) Math.signum(dy), 0, ultimaFila());
		return true;
	}

	// ---------------------------------------------------------------- desenho

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		andou |= mouseX >= 0 && (mx != mouseX || my != mouseY);
		mouseX = mx;
		mouseY = my;
		final int x = x0(), y = y0(), rx = x + MARGEM, ry = y + 13, ra = ALTURA - 25;
		Terreiro.tabua(g, x, y, largura(), ALTURA, false);
		Terreiro.plumagem(g, rx, ry, RETRATO_L, ra, 0xFF33563B);
		espantalho(g, rx, ry, rx + RETRATO_L, ry + ra, mx, !dele.bilhetes().isEmpty() && dele.novos());
		g.renderOutline(rx - 1, ry - 1, RETRATO_L + 2, ra + 2, COR_BORDA_FRACA);
		Terreiro.faixaTitulo(g, font, x + largura() / 2, y - 7, dele.meu() ? Textos.s("espantalho.titulo.meu") : Textos.s("espantalho.titulo", dele.dono()), Terreiro.PANO_VERMELHO);
		if (!dele.meu()) {
			visita(g, mx, my);
			return;
		}
		aba(g, 0, Textos.s("espantalho.tela.trio"), mx, my);
		aba(g, 1, Textos.s("espantalho.tela.bilhetes") + (dele.bilhetes().isEmpty() ? "" : " (" + dele.bilhetes().size() + ")"), mx, my);
		if (lendo)
			bilhetes(g);
		else
			escolher(g, mx, my);
	}

	private void aba(GuiGraphics g, int i, String texto, int mx, int my) {
		final int[] c = abaEm(i);
		final boolean aberta = lendo == (i == 1);
		Terreiro.botao(g, font, c[0], c[1], c[2], c[3], texto, aberta || sobre(c, mx, my), true);
		if (aberta)
			g.fill(c[0] + 6, c[1] + c[3], c[0] + c[2] - 6, c[1] + c[3] + 1, Terreiro.DOURADO);
	}

	private void botao(GuiGraphics g, int i, String texto, boolean ativo, int mx, int my) {
		final int[] c = botaoEm(i);
		Terreiro.botao(g, font, c[0], c[1], c[2], c[3], texto, ativo && sobre(c, mx, my), ativo);
	}

	private void dica(GuiGraphics g, int mx, int my, Component linha) {
		dica(g, mx, my, font.split(linha, 190));
	}

	/** A tela abre com o mouse no meio dela: a dica só aparece depois que ele anda. */
	private void dica(GuiGraphics g, int mx, int my, List<FormattedCharSequence> linhas) {
		if (andou)
			g.setTooltipForNextFrame(font, linhas, mx, my, Terreiro.DICA);
	}

	/** Quem chegou: os três galetos com o nível, o que está valendo e a resposta. */
	private void visita(GuiGraphics g, int mx, int my) {
		final int cx = colunaX();
		int cy = y0() + 14;
		for (Ficha f : dele.trio()) {
			g.fill(cx, cy, cx + coluna(), cy + 32, 0x66140A04);
			g.renderOutline(cx, cy, coluna(), 32, COR_BORDA_FRACA);
			figura(g, f.especie(), cx + 2, cy + 2, 28, 0xFFFFFFFF);
			final Especie e = DadosGaletocraft.get().especie(f.especie());
			final String apelido = apelido(f), especie = e == null ? f.especie() : e.nome();
			g.drawString(font, LivroAntigo.caber(font, apelido.isEmpty() ? especie : especie + " \"" + apelido + "\"", coluna() - 38), cx + 35, cy + 7, Terreiro.TEXTO, true);
			final String nivel = Textos.s("desafio.nivel", f.nivel());
			g.drawString(font, nivel, cx + 35, cy + 18, Terreiro.SUAVE, true);
			elementos(g, e, cx + 38 + font.width(nivel), cy + 17);
			cy += 35;
		}
		cy = y0() + 14 + 3 * 35;
		for (FormattedCharSequence linha : font.split(Textos.t(dele.vale() ? "espantalho.tela.vale" : "espantalho.tela.esporte"), coluna() - 4)) {
			g.drawString(font, linha, cx + 2, cy + 1, dele.vale() ? Terreiro.DOURADO : Terreiro.SUAVE, true);
			cy += 10;
		}
		if (Galinheiro.sobre(mx, my, cx, y0() + 14 + 3 * 35, coluna(), 20))
			dica(g, mx, my, Textos.t("espantalho.tela.dica.vale"));
		botao(g, 0, Textos.s("espantalho.tela.aceitar"), true, mx, my);
		botao(g, 1, Textos.s("espantalho.tela.agora_nao"), true, mx, my);
	}

	private String apelido(Ficha f) {
		return f.apelido().startsWith("#") ? Textos.s("apelido." + f.apelido().substring(1) + (f.femea() ? ".f" : ".m")) : f.apelido();
	}

	private void elementos(GuiGraphics g, Especie e, int x, int y) {
		if (e == null)
			return;
		int i = 0;
		for (Elemento el : e.elementos())
			if (LivroAntigo.spriteElemento(el) != null)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(LivroAntigo.spriteElemento(el)), x + 11 * i++, y, 9, 9);
	}

	private void escolher(GuiGraphics g, int mx, int my) {
		final int cx = colunaX();
		final List<UUID> marcados = marcados();
		final Guardado noMouse = galetoEm(mx, my);
		g.drawString(font, Textos.s("espantalho.tela.escolha"), cx, y0() + 35, Terreiro.SUAVE, true);
		boolean cresceu = false;
		for (int i = 0; i < 3; i++) {
			final int[] v = vagaEm(i);
			// a cópia guardada mostra o nível de quando foi feita; a escolha nova, o de agora
			final Guardado agora = i < marcados.size() ? meu(marcados.get(i)) : null;
			final Ficha copia = mesmos() || escolha == null ? i < dele.trio().size() ? dele.trio().get(i) : null : agora == null ? null : Ficha.de(agora);
			g.fill(v[0], v[1], v[0] + v[2], v[1] + v[3], 0x66140A04);
			g.renderOutline(v[0], v[1], v[2], v[3], copia == null ? COR_BORDA_FRACA : COR_BORDA);
			if (copia == null) {
				g.drawCenteredString(font, Integer.toString(i + 1), v[0] + v[2] / 2, v[1] + 14, Terreiro.APAGADO);
				continue;
			}
			figura(g, copia.especie(), v[0] + 2, v[1] + 3, 30, 0xFFFFFFFF);
			g.drawString(font, Textos.s("espantalho.placa.nivel", copia.nivel()), v[0] + 35, v[1] + 7, Terreiro.TEXTO, true);
			elementos(g, DadosGaletocraft.get().especie(copia.especie()), v[0] + 35, v[1] + 19);
			final Guardado vivo = meu(copia.id());
			if (vivo != null && vivo.individuo().nivel() > copia.nivel()) {
				cresceu = true;
				final String mais = "+" + (vivo.individuo().nivel() - copia.nivel());
				g.drawString(font, mais, v[0] + v[2] - 3 - font.width(mais), v[1] + 20, Terreiro.DOURADO, true);
			}
			if (sobre(v, mx, my)) {
				if (vivo != null && vivo.individuo().nivel() > copia.nivel())
					dica(g, mx, my, Textos.t("espantalho.tela.dica.mudou", Apelidos.nome(vivo), vivo.individuo().nivel()));
				else if (vivo != null)
					dica(g, mx, my, Galinheiro.dica(font, vivo));
			}
		}

		final List<Guardado> l = meus();
		fila = Math.min(fila, ultimaFila());
		for (int i = fila * COLUNAS; i < Math.min(l.size(), (fila + FILAS) * COLUNAS); i++) {
			final int[] c = celulaEm(i);
			final Guardado q = l.get(i);
			final int vez = marcados.indexOf(q.id());
			g.fill(c[0], c[1], c[0] + c[2], c[1] + c[3], vez >= 0 ? 0x88A8741A : q == noMouse ? 0x66FFC23D : 0x44140A04);
			g.renderOutline(c[0], c[1], c[2], c[3], vez >= 0 ? COR_BORDA : COR_BORDA_FRACA);
			figura(g, q.especie(), c[0] + 5, c[1] + 1, 25, 0xFFFFFFFF);
			final String nivel = Integer.toString(q.individuo().nivel());
			g.drawString(font, nivel, c[0] + (c[2] - font.width(nivel)) / 2, c[1] + 27, Terreiro.TEXTO, true);
			if (vez >= 0) {
				g.fill(c[0] + 1, c[1] + 1, c[0] + 9, c[1] + 11, 0xFF9E2A22);
				g.drawString(font, Integer.toString(vez + 1), c[0] + 3, c[1] + 2, Terreiro.TEXTO, true);
			}
		}
		if (noMouse != null)
			dica(g, mx, my, Galinheiro.dica(font, noMouse));
		if (ultimaFila() > 0) {
			final int bx = cx + COLUNAS * CELULA_L + 3, h = FILAS * CELULA_A - 1, a = Math.max(16, h * FILAS / (ultimaFila() + FILAS));
			g.fill(bx + 1, celulasY(), bx + 7, celulasY() + h, 0x66140A04);
			Galinheiro.sprite(g, "milho", bx, celulasY() + (h - a) * fila / ultimaFila(), 8, a);
		}

		final boolean salvo = Util.getMillis() < salvoAte && !cresceu && mesmos();
		botao(g, 0, Textos.s(salvo ? "espantalho.tela.em_dia" : mesmos() ? "espantalho.tela.atualizar" : "espantalho.tela.guardar"), !marcados.isEmpty(), mx, my);
		botao(g, 1, Textos.s("espantalho.tela.treinar"), !dele.trio().isEmpty(), mx, my);
		if (sobre(botaoEm(0), mx, my))
			dica(g, mx, my, Textos.t("espantalho.tela.dica.guardar"));
		else if (sobre(botaoEm(1), mx, my))
			dica(g, mx, my, Textos.t("espantalho.tela.dica.treinar"));
	}

	/** Os papéis do chapéu, do mais novo para o mais velho. */
	private void bilhetes(GuiGraphics g) {
		final int cx = colunaX(), cy = y0() + 36, l = coluna(), a = ALTURA - 36 - MARGEM - 2;
		if (dele.bilhetes().isEmpty()) {
			int ly = cy + a / 2 - 14;
			for (FormattedCharSequence linha : font.split(Textos.t("espantalho.tela.sem_bilhetes"), l - 30)) {
				g.drawCenteredString(font, linha, cx + l / 2, ly, Terreiro.SUAVE);
				ly += 11;
			}
			return;
		}
		final Textos.Lingua lingua = Textos.Lingua.daTela();
		final List<List<FormattedCharSequence>> textos = new ArrayList<>();
		int total = 0;
		for (Bilhete b : dele.bilhetes().reversed()) {
			textos.add(font.split(Component.literal(b.texto(lingua)), l - 34));
			total += alturaDo(textos.getLast()) + 3;
		}
		rolagem = Math.clamp(rolagem, 0, Math.max(0, total - 3 - a));
		g.enableScissor(cx - 2, cy, cx + l + 2, cy + a);
		int py = cy - rolagem;
		for (int i = 0; i < textos.size(); i++) {
			final Bilhete b = dele.bilhetes().get(dele.bilhetes().size() - 1 - i);
			final int h = alturaDo(textos.get(i)), folga = i % 2 * 3;
			if (py + h > cy && py < cy + a) {
				g.fill(cx + folga + 1, py + 2, cx + folga + l - 11, py + h + 1, 0x50000000);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, TelaEscada.sprite("papel"), cx + folga, py, l - 12, h);
				g.drawString(font, b.quando(lingua, dele.hoje()), cx + folga + 14, py + 4, LivroAntigo.TINTA_VERMELHA, false);
				for (int k = 0; k < textos.get(i).size(); k++)
					g.drawString(font, textos.get(i).get(k), cx + folga + 14, py + 14 + 10 * k, LivroAntigo.TINTA, false);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, TelaEscada.sprite("alfinete"), cx + folga + 3, py + 3, 8, 8);
			}
			py += h + 3;
		}
		g.disableScissor();
		if (total - 3 > a) {
			final int h = Math.max(16, a * a / total);
			g.fill(cx + l - 6, cy, cx + l, cy + a, 0x66140A04);
			Galinheiro.sprite(g, "milho", cx + l - 7, cy + (a - h) * rolagem / (total - 3 - a), 8, h);
		}
	}

	private static int alturaDo(List<FormattedCharSequence> linhas) {
		return 17 + 10 * linhas.size();
	}

	/** O próprio bloco, de corpo inteiro, virando um pouco para o mouse. */
	private void espantalho(GuiGraphics g, int x1, int y1, int x2, int y2, int mx, boolean papel) {
		final float escala = 62, giro = 14 + (float) Math.atan(((x1 + x2) / 2f - mx) / 90f) * 18;
		final Quaternionf camera = new Quaternionf().rotateX(6 * Mth.DEG_TO_RAD), pose = new Quaternionf().rotateZ((float) Math.PI).mul(camera);
		for (DoubleBlockHalf metade : DoubleBlockHalf.values()) {
			final BlockState estado = EspantalhoBlock.ESPANTALHO.defaultBlockState().setValue(BlocoAlto.HALF, metade).setValue(BlocoDoTerreiro.FACING, Direction.NORTH)
					.setValue(EspantalhoBlock.BILHETE, papel);
			final Quaternionf vira = new Quaternionf().rotateY(-giro * Mth.DEG_TO_RAD);
			final Vector3f canto = vira.transform(new Vector3f(-0.5f, metade == DoubleBlockHalf.UPPER ? 1 : 0, -0.5f));
			final Transformation onde = new Transformation(canto, vira, null, null);
			final BlockDisplayEntityRenderState e = new BlockDisplayEntityRenderState();
			e.entityType = EntityType.BLOCK_DISPLAY;
			e.blockRenderState = new Display.BlockDisplay.BlockRenderState(estado);
			e.renderState = new Display.RenderState(t -> onde, Display.BillboardConstraints.FIXED, -1, t -> 0, t -> 0, -1);
			e.lightCoords = 15728880;
			g.submitEntityRenderState(e, escala, new Vector3f(0, 1.2f, 0), pose, camera, x1, y1, x2, y2);
		}
	}
}
