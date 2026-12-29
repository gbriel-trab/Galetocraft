package br.galetocraft.client.tela;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.evolucao.Evolucao;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * A evolução: primeiro a pergunta (o pequeno, a sombra do grande e dois botões); depois do "sim", a cena. As penas giram em volta do
 * pequeno até virarem um casulo, o casulo brilha, estoura, e o grande está lá, com o nome dele e os golpes que aprendeu.
 * <p>
 * Abre sozinha quando o galeto chega ao nível ({@link Sossego}) ou pelo botão "Evoluir" da página dele.
 */
public class TelaEvolucao extends TelaBase {
	private static final Identifier PENA = GaletocraftMod.id("evolucao/pena"), FACHO = GaletocraftMod.id("evolucao/facho"), PONTA = GaletocraftMod.id("evolucao/ponta");
	/** Quando o casulo fecha, quando estoura e quando o nome aparece, em milésimos. */
	private static final int FECHA = 2600, ESTOURA = 3300, NOME = 3900, PRONTA = 4600;
	private static final int PENAS = 64;

	private static final Deque<UUID> FILA = new ArrayDeque<>();

	private final @Nullable Screen pai;
	private final Guardado antes;
	private final Especie de, para;
	private final int cor;
	/** Os golpes que ele aprendeu (null = ainda é a pergunta). */
	private @Nullable List<String> golpes;
	private long comecou;
	private boolean pediu, tocouEstouro, tocouFecha;

	public TelaEvolucao(@Nullable Screen pai, Guardado galeto) {
		super(Textos.t("evolucao.titulo"));
		this.pai = pai;
		this.antes = galeto;
		this.de = DadosGaletocraft.get().especie(galeto.especie());
		this.para = Evolucao.adulta(galeto);
		final Elemento e = para.elementos().isEmpty() ? null : para.elementos().getFirst();
		this.cor = 0xFF000000 | (e == null ? 0xFFC23D : e.cor);
	}

	// ---------------------------------------------------------------- a hora de abrir

	/** O servidor diz que este está pronto (null = saiu do mundo). */
	public static void ouvir(@Nullable UUID galeto) {
		if (galeto == null)
			FILA.clear();
		else if (!FILA.contains(galeto))
			FILA.add(galeto);
	}

	public static void esperar(Minecraft mc) {
		if (FILA.isEmpty() || mc.player == null || !Sossego.agora())
			return;
		final Guardado g = mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).achar(FILA.poll());
		if (g != null && Evolucao.pronto(g))
			mc.setScreen(new TelaEvolucao(null, g));
	}

	/** Evoluiu mesmo: a cena começa. */
	public static void evoluiu(Minecraft mc, Evolucao.Evoluiu e) {
		FILA.remove(e.galeto());
		if (mc.screen instanceof TelaEvolucao t && t.antes.id().equals(e.galeto()))
			t.comecar(e.golpes());
	}

	private void comecar(List<String> novos) {
		golpes = novos;
		comecou = System.currentTimeMillis();
		som(SoundEvents.BEACON_POWER_SELECT, 1.2f);
	}

	private void som(net.minecraft.sounds.SoundEvent qual, float tom) {
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(qual, tom, 0.8f));
	}

	@Override
	public void onClose() {
		if (golpes != null && passou() < PRONTA) {
			comecou = Math.min(comecou, System.currentTimeMillis() - PRONTA); // Esc na cena vai para o fim dela
			return;
		}
		if (minecraft != null)
			minecraft.setScreen(golpes == null || !(pai instanceof TelaGaleto) ? pai : new TelaEquipe());
	}

	private long passou() {
		return System.currentTimeMillis() - comecou;
	}

	private void evoluir() {
		if (!pediu)
			ClientPlayNetworking.send(new Evolucao.Evoluir(antes.id()));
		pediu = true;
	}

	// ---------------------------------------------------------------- o desenho

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		if (golpes == null)
			pergunta(g, mx, my);
		else
			cena(g, mx, my);
		toque.contorno(g);
	}

	private void pergunta(GuiGraphics g, int mx, int my) {
		final int w = 300, h = 184, x = (width - w) / 2, y = (height - h) / 2 + 6, meio = x + w / 2;
		Terreiro.tabua(g, x, y, w, h, false);
		Terreiro.faixaTitulo(g, font, meio, y - 7, Textos.s("evolucao.quer", Apelidos.nome(antes).getString()), Terreiro.PANO_DOURADO);
		final int lado = 116, cy = y + 16, ex = x + 14, dx = x + w - 14 - lado;
		for (int cx : new int[] { ex, dx }) {
			Terreiro.plumagem(g, cx, cy, lado, lado, cx == ex ? 0xFF2B5633 : 0xFF241610);
			g.renderOutline(cx - 1, cy - 1, lado + 2, lado + 2, cx == ex ? COR_BORDA_FRACA : COR_BORDA);
		}
		facho(g, dx + lado / 2f, cy + lado / 2f, lado / 2f - 2, 0.55f);
		modelo(g, de.id(), ex + 2, cy + 4, ex + lado - 2, cy + lado - 4, mx, my, 0.62f);
		// quem ele vai ser é surpresa: só a sombra
		final float pulo = Mth.sin(System.currentTimeMillis() % 6283 / 420f) * 1.5f;
		g.pose().pushMatrix();
		g.pose().translate(0, pulo);
		figura(g, para.id(), dx + 10, cy + 10, lado - 20, 0xFF000000);
		g.pose().popMatrix();
		g.blitSprite(RenderPipelines.GUI_TEXTURED, PONTA, meio - 14 + (int) (System.currentTimeMillis() / 250 % 3), cy + lado / 2 - 12, 27, 24);
		raridade(g, de, ex + lado / 2, cy + lado - 11, 0xFFF0E2C0);
		raridade(g, para, dx + lado / 2, cy + lado - 11, Terreiro.DOURADO);
		final int by = y + h - 40;
		grande(g, "evoluir", x + 14, by, 176, 28, Textos.s("evolucao.sim"), mx, my, this::evoluir);
		botao(g, "depois", x + w - 14 - 90, by + 4, 90, 20, Textos.s("evolucao.depois"), true, mx, my, this::onClose);
	}

	/** A raridade de cada um, no pé do quadro: evoluindo, o Raçudo vira Encantado. */
	private void raridade(GuiGraphics g, Especie e, int meio, int y, int cor) {
		final String txt = Nomes.raridade(Textos.Lingua.daTela(), e.raridade());
		final int w = font.width(txt) + 8;
		g.fill(meio - w / 2, y - 2, meio + w / 2, y + 9, 0xC0140A04);
		g.drawCenteredString(font, txt, meio, y, cor);
	}

	/** O botão que importa: dourado e que respira. */
	private void grande(GuiGraphics g, String nome, int x, int y, int w, int h, String txt, int mx, int my, Runnable acao) {
		final boolean aceso = toque.por(nome, x, y, w, h, mx, my, acao);
		Terreiro.placa(g, x, y, w, h, aceso, true);
		final int brilho = 90 + (int) (60 * Mth.sin(System.currentTimeMillis() % 6283 / 300f));
		g.renderOutline(x, y, w, h, aceso ? 0xFFFFF4C0 : COR_BORDA);
		g.renderOutline(x - 1, y - 1, w + 2, h + 2, brilho << 24 | 0xFFC23D);
		g.drawCenteredString(font, txt, x + w / 2, y + (h - 8) / 2, aceso ? 0xFFFFF4C0 : Terreiro.DOURADO);
	}

	private void facho(GuiGraphics g, float cx, float cy, float raio, float forca) {
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate(System.currentTimeMillis() % 62832 / 10000f * 2);
		final int r = (int) raio;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, FACHO, -r, -r, 2 * r, 2 * r, (int) (255 * forca) << 24 | cor & 0xFFFFFF);
		g.pose().popMatrix();
	}

	private void cena(GuiGraphics g, int mx, int my) {
		final long t = passou();
		final float cx = width / 2f, cy = height / 2f - 14;
		final boolean cresceu = t >= ESTOURA;
		g.fillGradient(0, 0, width, height, 0xF0100804, 0xF0301808);
		final float cheio = Mth.clamp(t / (float) FECHA, 0, 1);
		facho(g, cx, cy, cresceu ? height * 0.75f : height * (0.2f + 0.35f * cheio), cresceu ? 0.75f : 0.2f + 0.5f * cheio);

		// o pequeno treme cada vez mais; o grande chega com um pulinho
		final int alto = Math.min(height - 70, 190), larg = 220;
		if (!cresceu) {
			final float treme = cheio * cheio * 3;
			final int jx = (int) (Mth.sin(t / 23f) * treme), jy = (int) (Mth.cos(t / 17f) * treme);
			modeloGirado(g, de.id(), (int) cx - larg / 2 + jx, (int) cy - alto / 2 + jy, (int) cx + larg / 2 + jx, (int) cy + alto / 2 + jy, cheio * cheio * 720, 0, 0.42f);
		} else {
			final float chega = Mth.clamp((t - ESTOURA) / 450f, 0, 1), salto = 1 + 0.16f * Mth.sin(chega * Mth.PI);
			modeloGirado(g, para.id(), (int) cx - larg / 2, (int) cy - alto / 2, (int) cx + larg / 2, (int) cy + alto / 2, Mth.sin(t / 900f) * 14, 0, 0.8f * salto);
		}
		penas(g, t, cx, cy);
		if (!tocouFecha && t > FECHA) {
			tocouFecha = true;
			som(SoundEvents.BEACON_ACTIVATE, 1.6f);
		}
		if (cresceu && !tocouEstouro) {
			tocouEstouro = true;
			som(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.1f);
			som(Vozes.som(para.id(), Vozes.Som.CANTO), Vozes.tom(para.id(), Vozes.Som.CANTO));
		}
		// o clarão do estouro
		final float claro = t < FECHA ? 0 : t < ESTOURA ? (t - FECHA) / (float) (ESTOURA - FECHA) : 1 - (t - ESTOURA) / 600f;
		if (claro > 0)
			g.fill(0, 0, width, height, (int) (255 * Math.min(1, claro)) << 24 | 0xFFF8E0);
		if (t < NOME)
			return;
		Terreiro.faixaTitulo(g, font, (int) cx, 12, Textos.s("evolucao.virou.tela", Apelidos.nome(antes).getString(), para.nome()), Terreiro.PANO_DOURADO);
		if (!de.raridade().equals(para.raridade()))
			raridade(g, para, (int) cx, 32, Terreiro.DOURADO);
		aprendeu(g, (int) cx, height - 58);
		if (t >= PRONTA)
			grande(g, "fim", (int) cx - 80, height - 34, 160, 24, Textos.s("evolucao.viva"), mx, my, this::onClose);
	}

	/** "Aprendeu: Fulano · Beltrano", com o espaço de uma linha. */
	private void aprendeu(GuiGraphics g, int cx, int y) {
		if (golpes == null || golpes.isEmpty())
			return;
		final List<String> nomes = Aprendizado.get().porNivel(para.numero()).stream().filter(i -> golpes.contains(i.id())).map(Aprendizado.Item::nome).toList();
		final String txt = Textos.s(nomes.size() == 1 ? "evolucao.golpe" : "evolucao.golpes", String.join(" · ", nomes));
		final int w = Math.min(width - 20, font.width(txt) + 16);
		g.fill(cx - w / 2, y - 4, cx + w / 2, y + 12, 0xC0140A04);
		g.renderOutline(cx - w / 2, y - 4, w, 16, COR_BORDA_FRACA);
		g.drawCenteredString(font, LivroAntigo.caber(font, txt, w - 10), cx, y, Terreiro.TEXTO);
	}

	/** As penas: chegam girando, fecham o casulo e, no estouro, voam para fora caindo. */
	private void penas(GuiGraphics g, long t, float cx, float cy) {
		final Random r = new Random(antes.id().getMostSignificantBits());
		final float fecha = Mth.clamp(t / (float) FECHA, 0, 1), solta = Math.max(0, t - ESTOURA) / 1000f;
		if (solta > 2.4f)
			return;
		for (int i = 0; i < PENAS; i++) {
			final float vez = i / (float) PENAS, alto = r.nextFloat() * 2 - 1, largo = 0.8f + 0.4f * r.nextFloat(), roda = 1.6f + r.nextFloat();
			final int claro = LivroAntigo.misturar(cor, 0xFFFFFFFF, 0.35 + 0.5 * r.nextFloat());
			if (fecha < vez * 0.75f)
				continue;
			final float veio = Mth.clamp((fecha - vez * 0.75f) / 0.25f, 0, 1), giro = t / 1000f * (1.5f + 3.5f * fecha) * roda / 2 + i * 2.4f;
			float px, py, angulo;
			if (solta <= 0) {
				final float raio = Mth.lerp(veio, width * 0.6f, 46 * Mth.sqrt(1 - 0.7f * alto * alto) * largo);
				px = cx + Mth.cos(giro) * raio;
				py = cy + alto * 62 + Mth.sin(giro) * raio * 0.3f;
				angulo = giro + Mth.HALF_PI + alto;
			} else {
				final float a = i * 2.4f, v = 130 + 190 * largo * r.nextFloat();
				px = cx + Mth.cos(a) * (40 + v * solta);
				py = cy + Mth.sin(a) * (30 + v * 0.7f * solta) + 60 * solta * solta;
				angulo = a + solta * (3 + 3 * alto);
			}
			final int some = (int) (255 * Mth.clamp(solta <= 0 ? veio : (2.4f - solta) / 1.2f, 0, 1));
			g.pose().pushMatrix();
			g.pose().translate(px, py);
			g.pose().rotate(angulo);
			g.pose().scale(1.5f, 1.5f);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, PENA, -12, -5, 24, 10, some << 24 | claro & 0xFFFFFF);
			g.pose().popMatrix();
		}
	}

	// ---------------------------------------------------------------- para o teste automático

	public String testeFase() {
		return golpes == null ? "pergunta" : passou() < ESTOURA ? "casulo" : passou() < PRONTA ? "estouro" : "pronta";
	}

	/** Põe a cena neste instante, para as fotos. */
	public void testeInstante(int ms) {
		comecou = System.currentTimeMillis() - ms;
	}
}
