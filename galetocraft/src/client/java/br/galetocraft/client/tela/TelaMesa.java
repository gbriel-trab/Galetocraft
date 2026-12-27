package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.client.rasgado.Papel;
import br.galetocraft.rasgado.Achados;
import br.galetocraft.rasgado.Mesa;
import br.galetocraft.rasgado.Rascunho;
import br.galetocraft.rasgado.Rasgado;
import br.galetocraft.rasgado.RasgadoRegras;
import br.galetocraft.registro.EnfeitesDoMapa;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * A mesa do mapa rasgado: os pedaços que a pessoa já tem, soltos em volta da moldura. Arrastar põe, clicar gira. Quando os quatro fecham o
 * desenho, o papel vira um só e pode ir para cima do mapa do jogo.
 */
public final class TelaMesa extends TelaBase {
	private static final int LARGURA = 412, ALTURA = 212, QUARTO = Papel.QUARTO, MOLDURA_X = 92, MESA_Y = 18, COLUNA_X = 330, COLUNA = 74, TREM = 18;
	/** A que distância do meio de um lugar o pedaço solto é dele, em pontos. */
	private static final double PERTO = 46;

	private Mesa mesa = Mesa.VAZIA;
	/** Onde cada pedaço se vê agora: ele escorrega até o lugar dele. */
	private final float[] vx = new float[Mesa.PEDACOS], vy = new float[Mesa.PEDACOS], giro = new float[Mesa.PEDACOS];
	/** O pedaço que o mouse segura, e o que o teclado pegou; -1 = nenhum. */
	private int segura = -1, naMao = -1;
	private double pegouX, pegouY, andou;
	/** O pedaço que acaba de chegar, e o clarão de quando o desenho fecha, em quadros de tempo. */
	private int novo;
	private float clarao, brilho = 1;
	private boolean largar;
	private long antes;

	public TelaMesa(int novo) {
		super(Textos.t("rasgado.titulo"));
		this.novo = novo;
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Rasgado.Abrir.TIPO, (a, ctx) -> {
			if (ctx.client().screen == null || ctx.client().screen instanceof TelaMesa)
				ctx.client().setScreen(new TelaMesa(a.novo()));
		});
	}

	private @Nullable Rascunho rascunho() {
		return minecraft.player == null ? null : Rasgado.rascunho(minecraft.player);
	}

	private int x0() {
		return (width - LARGURA) / 2;
	}

	private int y0() {
		return (height - ALTURA) / 2 + 4;
	}

	/** O meio de cada lugar: 0 a 3 = em volta (esquerda, direita, esquerda embaixo, direita embaixo); 4 a 7 = os quartos da moldura. */
	private float meioX(int lugar) {
		final int leste = lugar & 1;
		return x0() + (lugar >= Mesa.MOLDURA ? MOLDURA_X + QUARTO / 2f + leste * QUARTO : leste == 0 ? 10 + QUARTO / 2f : MOLDURA_X + 2 * QUARTO + 10 + QUARTO / 2f);
	}

	private float meioY(int lugar) {
		final int sul = lugar >> 1 & 1;
		return y0() + MESA_Y + QUARTO / 2f + sul * QUARTO + (lugar >= Mesa.MOLDURA ? 0 : sul * 8 - 4);
	}

	@Override
	protected void init() {
		super.init();
		final Rascunho r = rascunho();
		if (r == null)
			return;
		Papel.aprontar(r);
		if (mesa.quantos() == 0)
			adotar(Rasgado.mesa(minecraft.player));
		for (int p = 0; p < Mesa.PEDACOS; p++)
			if (mesa.tem(p) && p != novo)
				assentar(p);
		if (novo >= 0 && mesa.tem(novo)) { // o que chega cai de cima da mesa
			vx[novo] = meioX(mesa.lugar(novo));
			vy[novo] = -QUARTO;
			giro[novo] = 90 * mesa.giro(novo) - 60;
		}
	}

	private void assentar(int p) {
		vx[p] = meioX(mesa.lugar(p));
		vy[p] = meioY(mesa.lugar(p));
		giro[p] = 90 * mesa.giro(p);
	}

	private void adotar(Mesa m) {
		if (m.fechada() && !mesa.fechada() && mesa.quantos() == Mesa.PEDACOS)
			clarao = 1;
		mesa = m;
	}

	@Override
	public void tick() {
		super.tick();
		if (rascunho() == null) {
			onClose();
			return;
		}
		final Mesa m = Rasgado.mesa(minecraft.player);
		if (m.pedacos() != mesa.pedacos() || m.fechada() != mesa.fechada() || !m.encaixe().equals(mesa.encaixe()))
			adotar(m);
	}

	private void mudar(Mesa nova) {
		if (nova.equals(mesa) || mesa.fechada())
			return;
		mesa = nova;
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.1f + 0.2f * minecraft.level.random.nextFloat(), 0.6f));
		ClientPlayNetworking.send(new Rasgado.Arrumar(nova.arrumacao()));
	}

	private void levar(int p, int lugar) {
		naMao = -1;
		mudar(mesa.levar(p, lugar));
	}

	// ---------------------------------------------------------------- desenho

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		final Rascunho r = rascunho();
		if (r == null)
			return;
		Papel.aprontar(r);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = x0(), y = y0();
		final long agora = System.currentTimeMillis();
		final float dt = antes == 0 ? 0 : Math.min(3, (agora - antes) / 50f);
		antes = agora;
		clarao = Math.max(0, clarao - dt * 0.05f);
		brilho = Math.max(0, brilho - dt * 0.02f);
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		moldura(g, x + MOLDURA_X, y + MESA_Y);
		final List<FormattedCharSequence> dica = new ArrayList<>();
		if (mesa.fechada())
			Papel.folha(g, x + MOLDURA_X, y + MESA_Y, 1, -1);
		else
			pedacos(g, mx, my, mouseX, mouseY, dt);
		if (clarao > 0)
			g.fill(x + MOLDURA_X, y + MESA_Y, x + MOLDURA_X + 2 * QUARTO, y + MESA_Y + 2 * QUARTO, Mth.floor(clarao * 210) << 24 | 0xFFF6D8);
		coluna(g, x + COLUNA_X, y + MESA_Y - 2, mx, my, dica);
		embaixo(g, x, y + ALTURA - 34, mx, my, dica);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 8, title.getString(), Terreiro.PANO_VERMELHO);
		toque.contorno(g);
		if (!dica.isEmpty() && segura < 0)
			Terreiro.dica(g, font, dica, mx, my);
	}

	/** Um tampo de feltro com quatro lugares riscados a giz. */
	private void moldura(GuiGraphics g, int x, int y) {
		final int l = 2 * QUARTO;
		g.fill(x - 5, y - 5, x + l + 5, y + l + 5, 0xFF1D0F08);
		g.fill(x - 4, y - 4, x + l + 4, y + l + 4, 0xFF6A4526);
		g.fill(x - 2, y - 2, x + l + 2, y + l + 2, 0xFF1D0F08);
		g.fillGradient(x - 1, y - 1, x + l + 1, y + l + 1, 0xFF2F4A38, 0xFF263C2E);
		for (int i = 0; i < 4; i++) {
			if (mesa.em(Mesa.MOLDURA + i) >= 0 && segura != mesa.em(Mesa.MOLDURA + i))
				continue;
			final int qx = x + (i & 1) * QUARTO + 4, qy = y + (i >> 1) * QUARTO + 4, q = QUARTO - 8;
			for (int d = 0; d < q; d += 6) {
				final int f = Math.min(d + 3, q);
				g.fill(qx + d, qy, qx + f, qy + 1, 0x70F4E8C8);
				g.fill(qx + d, qy + q - 1, qx + f, qy + q, 0x70F4E8C8);
				g.fill(qx, qy + d, qx + 1, qy + f, 0x70F4E8C8);
				g.fill(qx + q - 1, qy + d, qx + q, qy + f, 0x70F4E8C8);
			}
		}
	}

	private void pedacos(GuiGraphics g, int mx, int my, int mouseX, int mouseY, float dt) {
		if (naMao >= 0) // o teclado levou um: agora escolhe o lugar
			for (int l = Mesa.LUGARES - 1; l >= 0; l--) {
				final int lugar = l, cx = (int) meioX(l), cy = (int) meioY(l);
				if (toque.por("lugar" + l, cx - QUARTO / 2 + 2, cy - QUARTO / 2 + 2, QUARTO - 4, QUARTO - 4, mx, my, () -> levar(naMao, lugar)))
					g.renderOutline(cx - QUARTO / 2 + 2, cy - QUARTO / 2 + 2, QUARTO - 4, QUARTO - 4, Terreiro.DOURADO);
			}
		int emCima = -1;
		for (int p = 0; p < Mesa.PEDACOS; p++) {
			if (!mesa.tem(p))
				continue;
			final float ax = meioX(mesa.lugar(p)), ay = meioY(mesa.lugar(p)), k = 1 - (float) Math.pow(0.55, dt);
			if (p == segura) {
				vx[p] = (float) (mouseX - pegouX);
				vy[p] = (float) (mouseY - pegouY);
			} else {
				vx[p] += (ax - vx[p]) * k;
				vy[p] += (ay - vy[p]) * k;
			}
			giro[p] += Mth.wrapDegrees(90 * mesa.giro(p) - giro[p]) * k;
			if (naMao < 0) {
				final int qual = p;
				if (toque.por("pedaco" + p, (int) ax - QUARTO / 2 + 2, (int) ay - QUARTO / 2 + 2, QUARTO - 4, QUARTO - 4, mx, my, () -> mudar(mesa.girar(qual, 1)), () -> naMao = qual))
					emCima = p;
			}
		}
		for (int volta = 0; volta < 2; volta++)
			for (int p = 0; p < Mesa.PEDACOS; p++)
				if (mesa.tem(p) && (p == segura || p == naMao) == (volta == 1))
					Papel.pedaco(g, p, vx[p], vy[p], giro[p], p == segura || p == naMao ? 1 : p == emCima ? 0.4f : 0);
		if (novo >= 0 && mesa.tem(novo) && brilho > 0) {
			final int cx = (int) vx[novo], cy = (int) vy[novo], q = QUARTO / 2 + 3;
			g.renderOutline(cx - q, cy - q, 2 * q, 2 * q, Mth.floor(255 * brilho) << 24 | 0xFFC23D);
		}
	}

	/** À direita: o que já saiu dos baús e a regra, que não se esconde de ninguém. */
	private void coluna(GuiGraphics g, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final Achados a = Rasgado.achados(minecraft.player);
		final var todos = RasgadoRegras.N.tesouros();
		g.drawString(font, Textos.s("rasgado.tela.baus"), x, y, Terreiro.DOURADO, true);
		final String conta = Integer.bitCount(a.quais()) + "/" + todos.size();
		g.drawString(font, conta, x + COLUNA - font.width(conta), y, Terreiro.TEXTO, true);
		for (int i = 0; i < todos.size(); i++) {
			final int cx = x + i % 4 * (TREM + 1), cy = y + 11 + i / 4 * (TREM + 1);
			final boolean tem = a.tem(i), sobre = toque.ler("achado" + i, cx, cy, TREM, TREM, mx, my);
			g.fill(cx, cy, cx + TREM, cy + TREM, sobre ? COR_CARTAO_SOBRE : 0x88140A04);
			g.renderOutline(cx, cy, TREM, TREM, tem ? COR_BORDA : COR_BORDA_FRACA);
			if (tem)
				g.renderItem(new ItemStack(EnfeitesDoMapa.de(todos.get(i).id())), cx + 1, cy + 1);
			else
				g.drawString(font, "?", cx + 7, cy + 5, Terreiro.APAGADO, false);
			if (sobre)
				dica.addAll(font.split(tem ? new ItemStack(EnfeitesDoMapa.de(todos.get(i).id())).getHoverName().copy().withStyle(ChatFormatting.GOLD) : Textos.t("rasgado.tela.falta_este"), 190));
		}
		int ly = y + 11 + 2 * (TREM + 1) + 6;
		for (Component t : List.of(Textos.t("rasgado.tela.regra", RasgadoRegras.N.de(), RasgadoRegras.N.ate()), Textos.t("rasgado.tela.antes"))) {
			ly = miudo(g, t, x, ly, COLUNA, 14, Terreiro.SUAVE) + 5;
		}
	}

	/** Letra miúda, para o que se lê uma vez só. Devolve onde acabou. */
	private int miudo(GuiGraphics g, Component texto, int x, int y, int largo, int linhas, int cor) {
		final float k = 0.75f;
		for (FormattedCharSequence l : font.split(texto, (int) (largo / k)).stream().limit(linhas).toList()) {
			g.pose().pushMatrix();
			g.pose().translate(x, y).scale(k, k);
			g.drawString(font, l, 0, 0, cor, true);
			g.pose().popMatrix();
			y += 8;
		}
		return y;
	}

	/** Embaixo: o que fazer agora, e os botões. */
	private void embaixo(GuiGraphics g, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final int faltam = Mesa.PEDACOS - mesa.quantos();
		final boolean pronta = mesa.fechada(), encaixou = mesa.encaixe().isPresent();
		final Component fala = encaixou ? Textos.t("rasgado.tela.encaixou") : pronta ? Textos.t("rasgado.tela.pronta") : faltam > 0 ? Textos.conta("rasgado.tela.faltam", faltam) : Textos.t("rasgado.tela.junte");
		final int largo = LARGURA - 24 - 2 * 92 - 8;
		int ly = y + 3;
		for (FormattedCharSequence l : font.split(fala, largo).stream().limit(3).toList()) {
			g.drawString(font, l, x + 12, ly, pronta ? Terreiro.DOURADO : Terreiro.TEXTO, true);
			ly += 10;
		}
		final int bx = x + LARGURA - 12 - 92;
		if (botao(g, "no_mapa", bx - 96, y + 6, 92, 20, Textos.s(encaixou ? "rasgado.tela.ver" : "rasgado.tela.no_mapa"), pronta, mx, my, this::noMapa) && !encaixou)
			dica.addAll(font.split(Textos.t("rasgado.tela.no_mapa.dica"), 190));
		if (botao(g, "largar", bx, y + 6, 92, 20, Textos.s(largar ? "rasgado.tela.largar_mesmo" : "rasgado.tela.largar"), true, mx, my, () -> {
			if (largar) {
				ClientPlayNetworking.send(new Rasgado.Largar());
				onClose();
			}
			largar = true;
		}))
			dica.addAll(font.split(Textos.t("rasgado.tela.largar.dica"), 190));
	}

	private void noMapa() {
		final Rascunho r = rascunho();
		if (r != null)
			minecraft.setScreen(mesa.encaixe().isPresent() ? new TelaMapa(BlockPos.containing(r.xisNoMundo().getX(), 0, r.xisNoMundo().getZ())) : TelaMapa.comPapel());
	}

	// ---------------------------------------------------------------- mouse e teclado

	private int embaixoDoMouse(double mx, double my) {
		if (!mesa.fechada())
			for (int p = Mesa.PEDACOS - 1; p >= 0; p--)
				if (mesa.tem(p) && Math.abs(mx - vx[p]) < QUARTO / 2.0 && Math.abs(my - vy[p]) < QUARTO / 2.0)
					return p;
		return -1;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
		naMao = -1;
		final int p = embaixoDoMouse(e.x(), e.y());
		if (p < 0)
			return super.mouseClicked(e, duplo);
		toque.mouse();
		if (e.button() == 1)
			mudar(mesa.girar(p, -1));
		else if (e.button() == 0) {
			segura = p;
			pegouX = e.x() - vx[p];
			pegouY = e.y() - vy[p];
			andou = 0;
		}
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (segura < 0)
			return super.mouseDragged(e, dx, dy);
		andou += Math.abs(dx) + Math.abs(dy);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		if (segura < 0)
			return super.mouseReleased(e);
		final int p = segura;
		segura = -1;
		if (andou <= 3) {
			mudar(mesa.girar(p, 1));
			return true;
		}
		final double x = e.x() - pegouX, y = e.y() - pegouY;
		int melhor = -1;
		double perto = PERTO;
		for (int l = 0; l < Mesa.LUGARES; l++) {
			final double d = Math.hypot(x - meioX(l), y - meioY(l));
			if (d < perto) {
				melhor = l;
				perto = d;
			}
		}
		if (melhor >= 0)
			mudar(mesa.levar(p, melhor));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (e.isEscape() && naMao >= 0) {
			naMao = -1;
			return true;
		}
		return super.keyPressed(e);
	}

	// ---------------------------------------------------------------- para o teste automático

	public Mesa testeMesa() {
		return mesa;
	}

	/** O meio de um lugar da mesa, em pontos da tela. */
	public double[] testeLugar(int lugar) {
		return new double[] { meioX(lugar), meioY(lugar) };
	}
}
