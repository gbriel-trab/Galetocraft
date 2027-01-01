package br.galetocraft.client.mestre;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import br.galetocraft.client.Balao;
import br.galetocraft.client.tela.TelaNoite;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.mestre.CadeiraBlock;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.NoiteLugar;
import br.galetocraft.mestre.NoiteRoda;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Desenha o cenário da Noite dos Mestres: fogo, cadeiras, lampiões, palanque e o balão de quem fala. Nada disso é bloco. */
public final class NoiteRodaRenderer extends EntityRenderer<NoiteRoda, NoiteRodaRenderer.Estado> {
	private static final BlockState FOGO = Blocks.CAMPFIRE.defaultBlockState(), CINZA = FOGO.setValue(CampfireBlock.LIT, false),
			PEDRA = Blocks.COBBLESTONE.defaultBlockState(), SEIXO = Blocks.STONE.defaultBlockState(), LENHA = Blocks.OAK_LOG.defaultBlockState(),
			POSTE = Blocks.DARK_OAK_LOG.defaultBlockState(), LAMPIAO = Blocks.LANTERN.defaultBlockState(), TABUA = Blocks.SPRUCE_PLANKS.defaultBlockState(),
			PISO = Blocks.STRIPPED_OAK_LOG.defaultBlockState(), FENO = Blocks.HAY_BLOCK.defaultBlockState();
	/** Largura do balão, em pontos da letra. */
	private static final int BALAO = 140;
	/** Para que lado o balão de cada um sai: na luta, para não tapar os galetos nem fugir da tela; na roda, para longe da fumaça. */
	private static final int[] DESVIO_NA_LUTA = { 15, -35, -56, -62, 62, 62, 50, 20, -15 }, DESVIO_NA_RODA = { 0, 0, 0, 0, -45, 0, 0, 0, 0 };
	private static final int QUANTOS = NoiteLugar.ORDEM.size();

	public static final class Estado extends EntityRenderState {
		NoiteLugar lugar;
		boolean aceso, naArena;
		final boolean[] cadeira = new boolean[QUANTOS];
		final int[] luz = new int[QUANTOS];
		int luzDoFogo;
		Vec3 canto = Vec3.ZERO;
		/** O balão: onde está a cabeça de quem fala, o nome e a frase (nula = ninguém fala). */
		Vec3 boca = Vec3.ZERO;
		Component nome;
		List<FormattedCharSequence> fala;
		float tamanho;
		/** Com os cartões da Rinha no alto da tela, o balão desce para a frente da Torcida. */
		boolean embaixo;
		/** Quanto a caixa do balão sai para o lado. */
		float desvio;
	}

	public NoiteRodaRenderer(EntityRendererProvider.Context contexto) {
		super(contexto);
	}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	@Override
	public void extractRenderState(NoiteRoda r, Estado e, float tick) {
		super.extractRenderState(r, e, tick);
		e.lugar = r.lugar();
		e.canto = new Vec3(e.x, e.y, e.z);
		e.aceso = r.aceso();
		e.naArena = r.naArena();
		e.luzDoFogo = LightTexture.pack(e.aceso ? 14 : 0, 15);
		for (int i = 0; i < QUANTOS; i++) {
			e.cadeira[i] = r.cadeira(i);
			final Vec3 p = e.naArena ? e.lugar.palanque(i).add(0, NoiteLugar.ALTO, 0) : e.lugar.cadeira(i);
			e.luz[i] = LevelRenderer.getLightColor(r.level(), BlockPos.containing(p.x, p.y + 0.5, p.z));
		}
		final Component fala = Minecraft.getInstance().screen instanceof TelaNoite ? null : r.fala();
		final Entity quem = fala == null ? null : r.quemFala();
		e.fala = quem == null ? null : getFont().split(fala, BALAO);
		if (quem == null)
			return;
		final Vec3 olho = Minecraft.getInstance().gameRenderer.getMainCamera().position();
		e.embaixo = e.naArena && Minecraft.getInstance().screen instanceof TelaRinha;
		e.boca = quem.getPosition(tick).add(0, e.embaixo ? 1.1 : (quem instanceof br.galetocraft.entidade.GaloEntity g ? g.alturaDoDesenho() : quem.getBbHeight()) + 0.75, 0);
		e.desvio = quem instanceof MestreEntity m ? (e.embaixo ? DESVIO_NA_LUTA : DESVIO_NA_RODA)[NoiteLugar.ORDEM.indexOf(m.slug())] : 0;
		if (e.embaixo)
			e.boca = olho.lerp(e.boca, 0.42); // na frente da Torcida e dos estandartes
		e.nome = quem.getCustomName();
		e.tamanho = 0.025f * (float) Mth.clamp(olho.distanceTo(e.boca) / 7, 0.8, 2);
	}

	@Override
	public void submit(Estado e, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		super.submit(e, pose, fila, camera);
		if (!e.naArena)
			fogueira(e, pose, fila);
		for (int i = 0; i < QUANTOS; i++) {
			if (!e.cadeira[i])
				continue;
			final Vec3 p = (e.naArena ? e.lugar.palanque(i) : e.lugar.cadeira(i)).subtract(e.canto);
			pose.pushPose();
			pose.translate(p.x, p.y, p.z);
			pose.mulPose(Axis.YP.rotationDegrees(180 - (e.naArena ? e.lugar.olhaDoPalanque(i) : e.lugar.olhaDaCadeira(i))));
			if (e.naArena) {
				palanque(pose, fila, i, e.luz[i]);
				pose.translate(0, NoiteLugar.ALTO, 0);
			}
			pose.translate(-0.5f, 0, -0.5f);
			fila.submitBlock(pose, CadeiraBlock.cadeiras().get(NoiteLugar.ORDEM.get(i)).defaultBlockState().setValue(CadeiraBlock.FACING, Direction.NORTH),
					e.luz[i], OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
		if (e.aceso)
			for (boolean lado : new boolean[] { false, true })
				lampiao(e.lugar.lampiao(lado, e.naArena).subtract(e.canto), e.naArena ? (float) NoiteLugar.ALTO + 1.3f : 1.7f, pose, fila);
		if (e.fala == null)
			return;
		final Vec3 b = e.boca.subtract(e.canto);
		pose.pushPose();
		pose.translate(b.x, b.y, b.z);
		Balao.naPonta(getFont(), e.nome, e.fala, e.tamanho, e.embaixo, e.desvio, pose, fila, camera);
		pose.popPose();
	}

	/** O fogo no meio da roda: lenha armada, brasa e uma volta de pedras. */
	private static void fogueira(Estado e, PoseStack pose, SubmitNodeCollector fila) {
		pose.pushPose();
		final Vec3 p = e.lugar.meio().subtract(e.canto);
		pose.translate(p.x, p.y, p.z);
		final int luz = e.luzDoFogo;
		AcampamentoDesenho.peca(pose, fila, e.aceso ? FOGO : CINZA, 0, 0, 0, 1.45f, 1.15f, 1.45f, 0, 0, luz);
		for (int i = 0; i < 6; i++) {
			// cada tora encosta a ponta no meio, por cima da brasa
			pose.pushPose();
			pose.mulPose(Axis.YP.rotationDegrees(i * 60 + 12));
			AcampamentoDesenho.peca(pose, fila, LENHA, 0.62f, 0, 0, 0.17f, 0.8f + (i % 3) * 0.1f, 0.17f, 0, 42, luz);
			pose.popPose();
		}
		for (int i = 0; i < 13; i++) {
			final double a = i * Math.PI * 2 / 13;
			final float t = 0.26f + (i * 7 % 5) * 0.03f;
			AcampamentoDesenho.peca(pose, fila, i % 3 == 1 ? SEIXO : PEDRA, (float) Math.cos(a) * 1.08f, -0.03f, (float) Math.sin(a) * 1.08f, t * 1.2f, t * 0.8f, t, i * 47, 0, luz);
		}
		pose.popPose();
	}

	/** Um pedaço do palanque: feno embaixo, continuando a arquibancada, e um tablado de madeira em cima. */
	private static void palanque(PoseStack pose, SubmitNodeCollector fila, int i, int luz) {
		// os pedaços vizinhos se cruzam na frente: uma diferença mínima de altura evita que os tablados pisquem
		final float topo = (float) NoiteLugar.ALTO - (i % 2) * 0.012f;
		for (int c = -1; c <= 1; c++) {
			AcampamentoDesenho.peca(pose, fila, FENO, c * 0.68f, 0, 0, 0.67f, 1.16f, 1.3f, 0, 0, luz);
			AcampamentoDesenho.peca(pose, fila, FENO, c * 0.68f, 1.16f, 0, 0.67f, 1.16f, 1.3f, 0, 0, luz);
			AcampamentoDesenho.peca(pose, fila, TABUA, c * 0.74f, topo - 0.2f, 0, 0.74f, 0.2f, 1.6f, 0, 0, luz);
		}
		for (int s = -1; s <= 1; s += 2)
			AcampamentoDesenho.peca(pose, fila, POSTE, s * 1.06f, 0, -0.72f, 0.16f, topo + 0.02f, 0.16f, 0, 0, luz);
	}

	private static void lampiao(Vec3 p, float alto, PoseStack pose, SubmitNodeCollector fila) {
		final int luz = LightTexture.pack(15, 15);
		pose.pushPose();
		pose.translate(p.x, p.y, p.z);
		AcampamentoDesenho.peca(pose, fila, POSTE, 0, 0, 0, 0.18f, alto, 0.18f, 0, 0, luz);
		AcampamentoDesenho.peca(pose, fila, PISO, 0, alto, 0, 0.42f, 0.07f, 0.42f, 45, 0, luz);
		AcampamentoDesenho.peca(pose, fila, LAMPIAO, 0, alto + 0.07f, 0, 1, 1, 1, 0, 0, luz);
		pose.popPose();
	}

	@Override
	protected AABB getBoundingBoxForCulling(NoiteRoda r) {
		return r.caixa();
	}
}
