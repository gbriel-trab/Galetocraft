package br.galetocraft.client.tela;

import java.util.List;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.mestre.MestreRenderer;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mestre.NoiteDosMestres;
import br.galetocraft.mestre.NoiteRegras;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Antes de cada luta da Noite dos Mestres, com o trio que o Mestre sorteado trouxe. Fechou sem lutar, é só clicar no Mestre para ver de novo. */
public final class TelaNoite extends TelaDeTrio {
	private static final int RETRATO_L = 62;
	private static final float RETRATO_ESCALA = 48;

	private final NoiteDosMestres.Escolher convite;
	private final String slug;
	private final List<Especie> trio;

	public TelaNoite(NoiteDosMestres.Escolher convite) {
		super(Textos.t("noite.titulo"));
		this.convite = convite;
		this.trio = convite.trio().stream().map(DadosGaletocraft.get()::especie).toList();
		final Entity m = mestre();
		this.slug = m instanceof br.galetocraft.mestre.MestreEntity x ? x.slug() : "terreiro";
	}

	/** O convite que espera o jogador fechar outra tela (o nome de guerra, o inventário). */
	private static NoiteDosMestres.Escolher esperando;

	public static void chamar(NoiteDosMestres.Escolher convite) {
		esperando = convite;
	}

	/** A cada tick: quando o jogador sossega, mostra a escolha que chegou. */
	public static void mostrar(Minecraft mc) {
		if (esperando == null || mc.level != null && !Sossego.agora())
			return;
		if (mc.level != null && mc.level.getEntity(esperando.mestre()) != null)
			mc.setScreen(new TelaNoite(esperando));
		esperando = null;
	}

	private Entity mestre() {
		final var mc = Minecraft.getInstance();
		return mc.level == null ? null : mc.level.getEntity(convite.mestre());
	}

	@Override
	public void tick() {
		super.tick();
		if (mestre() == null || minecraft.player == null || !minecraft.player.isAlive())
			onClose();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = x0(), y = y0(), nivel = NoiteRegras.get().nivel();
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		final Elemento dele = Aprendizado.get().mestre(slug).elementoBase();
		Terreiro.plumagem(g, x + 14, y + 14, 62, CARTA_A, LivroAntigo.misturar(0xFF2B1B13, 0xFF000000 | (dele == null ? 0x8A5A34 : dele.cor), 0.4));
		retrato(g, x + 14, y + 14, mx, my, tick);
		g.renderOutline(x + 13, y + 13, 64, CARTA_A + 2, COR_BORDA_FRACA);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 8, Textos.s("noite.tela.luta", convite.luta() + 1, NoiteRegras.get().lutas(), Mestres.nome(slug)), Terreiro.PANO_VERMELHO);
		final Guardado olhado = escolha(g, trio, mx, my);
		g.drawCenteredString(font, Textos.s("noite.tela.nivel", nivel), vagaX(1) + VAGA / 2, vagaY() + VAGA + 8, Terreiro.SUAVE);
		botao(g, "lutar", vagaX(0), botaoY(), 3 * VAGA + 4, 20, Textos.s("noite.tela.lutar"), !vao().isEmpty(), mx, my, this::lutar);
		toque.contorno(g);
		if (olhado != null)
			Terreiro.dica(g, font, dica(olhado, trio, nivel), mx, my);
	}

	/** O Mestre sorteado, da cintura para cima, olhando para o mouse. */
	private void retrato(GuiGraphics g, int x, int y, int mx, int my, float tick) {
		final Entity quem = mestre();
		if (quem == null || !(minecraft.getEntityRenderDispatcher().getRenderer(quem).createRenderState(quem, tick) instanceof LivingEntityRenderState e))
			return;
		final float lado = (float) Math.atan((x + RETRATO_L / 2f - mx) / 60f), altura = (float) Math.atan((y + 26 - my) / 60f);
		e.lightCoords = 15728880;
		e.shadowPieces.clear();
		e.outlineColor = 0;
		e.nameTag = null;
		e.walkAnimationSpeed = 0;
		e.bodyRot = 180 + lado * 12 - 14;
		e.yRot = Mth.clamp(lado * 24 + 8, -40, 40);
		e.xRot = -altura * 14;
		// a crista, o chapéu ou a copa fica a uns pixels da moldura
		final float alto = e instanceof MestreRenderer.Estado m ? m.alto : 2;
		TelaBase.vivo(g, e, RETRATO_ESCALA, new Vector3f(0, alto - (CARTA_A / 2f - 4) / RETRATO_ESCALA, 0), new Quaternionf().rotateZ((float) Math.PI), new Quaternionf(),
				x, y, x + RETRATO_L, y + CARTA_A);
	}

	private void lutar() {
		ClientPlayNetworking.send(new NoiteDosMestres.Lutar(vao().stream().map(Guardado::id).toList()));
		onClose();
	}
}
