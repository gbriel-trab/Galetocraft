package br.galetocraft.client.vila;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.Balao;
import br.galetocraft.client.gente.CorpoDeGente;
import br.galetocraft.client.gente.GenteRenderer;
import br.galetocraft.client.gente.ModeloDeGente;
import br.galetocraft.client.tela.MostraOMundo;
import br.galetocraft.desafio.Chave;
import br.galetocraft.evento.CenaDoTrio;
import br.galetocraft.vila.Aprendizes;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Povos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Desenha o povo das vilas. A gente de sempre tem o corpo e a roupa do ofício dela (ferramentas/gente_do_povo.py); a dos povos do mundo, a
 * roupa da terra dela, trabalhe no que trabalhar (ferramentas/povos/).
 */
public class PovoRenderer extends GenteRenderer<PovoEntity, PovoRenderer.Estado, PovoRenderer.Modelo> {
	/** A que altura fica o quadril de quem está sentado num assento de 0,45 bloco. */
	private static final float QUADRIL_SENTADO = 0.56f;
	private static final String PADRAO = "povo/bodega_0";

	public static class Estado extends HumanoidRenderState {
		/** O desenho dela, em gente/ e em textures/entity/: "povo/bodega_0" ou "povos/estepe_3". */
		public String quem = PADRAO;
		public Oficio oficio = Oficio.MORADOR;
		/** Até onde vai o chapéu ou o tabuleiro, de pé, em blocos. */
		public float alto = 2;
		/** O meio do rosto, de pé, em blocos. */
		public float rosto = 1.75f;
		boolean sentado;
		/** Os gestos. A tela da loja escolhe o dela: fala com a mão, sem balão. */
		public boolean acenando, trabalhando, conversando;
		/** O que ela leva aceso na mão livre; null = nada ({@link LanternaNaMao}). */
		public @Nullable BlockState lanterna;
		/** De touca de dormir: o chapéu e o cabelo de cima não aparecem. */
		public boolean touca;
		/** Quanto do tombo já foi: 0 = em pé, 1 = de cara no chão. */
		float tombo;
		public List<FormattedCharSequence> fala;
		/** O que ela leva às costas fica de fora: está sentada, montada ou já arrumou tudo. */
		public boolean semCarga;
		/** Onde o corpo está, a partir do lugar da pessoa no mundo: o balão vai junto. */
		public Vec3 desvio = Vec3.ZERO;
		Component nome;
		double longe;

		/** O jeito de quem não está de pé no chão (montado, remando): vem antes dos gestos, que são por cima dele. */
		protected void ajeitar(Modelo corpo) {}

		/** De pé, parado e calado: o retrato das telas. */
		public void paraRetrato() {
			sentado = acenando = trabalhando = conversando = false;
			tombo = 0;
			lanterna = null;
			fala = null;
		}
	}

	/** O corpo de uma pessoa da vila, com o jeito de sentar, acenar e trabalhar no balcão. */
	public static class Modelo extends CorpoDeGente<Estado> {
		Modelo(EntityRendererProvider.Context contexto, ModeloDeGente corpo) {
			super(contexto, corpo);
		}

		public void virar(String osso, float quanto) {
			final ModelPart p = osso(osso);
			if (p != null)
				p.xRot += quanto;
		}

		@Override
		public void setupAnim(Estado e) {
			super.setupAnim(e);
			levarNasCostas(!e.sentado && !e.semCarga);
			e.ajeitar(this);
			if (e.sentado) {
				rightLeg.xRot = leftLeg.xRot = -0.98f;
				rightLeg.yRot = 0.16f;
				leftLeg.yRot = -0.16f;
				rightLeg.zRot = leftLeg.zRot = 0;
				virar("saia", -0.82f);
				virar("saia_barra", 0.62f);
				virar("avental", -0.70f);
				rightArm.xRot = -0.62f + Mth.sin(e.ageInTicks * 0.05f) * 0.03f;
				leftArm.xRot = -0.62f - Mth.sin(e.ageInTicks * 0.05f) * 0.03f;
			}
			if (e.trabalhando) {
				rightArm.xRot = -0.95f + Mth.sin(e.ageInTicks * 0.22f) * 0.22f;
				rightArm.yRot = -0.22f + Mth.cos(e.ageInTicks * 0.22f) * 0.16f;
				leftArm.xRot = -0.9f - Mth.sin(e.ageInTicks * 0.17f) * 0.12f;
				leftArm.yRot = 0.24f;
			}
			if (e.lanterna != null && livre() != null)
				LanternaNaMao.segurar(getArm(livre().lado()), e);
			hat.visible = !e.touca;
			if (e.fala != null || e.conversando) { // conversa com a mão
				rightArm.xRot = -1.05f + Mth.sin(e.ageInTicks * 0.32f) * 0.28f;
				rightArm.yRot = -0.25f + Mth.sin(e.ageInTicks * 0.21f) * 0.2f;
			}
			if (e.acenando)
				acenar(rightArm, e.ageInTicks, e.yRot);
			if (e.tombo > 0) { // os braços vão na frente, e as pernas ainda correm
				rightArm.xRot = Mth.lerp(e.tombo, rightArm.xRot, -2.7f);
				leftArm.xRot = Mth.lerp(e.tombo, leftArm.xRot, -2.5f);
				rightLeg.xRot = Mth.sin(e.ageInTicks * 0.8f) * 0.35f * e.tombo;
				leftLeg.xRot = -rightLeg.xRot;
				head.xRot = Mth.lerp(e.tombo, head.xRot, -0.5f);
			}
		}
	}

	private static final Map<String, ModeloDeGente> CORPOS = new HashMap<>();
	private final EntityRendererProvider.Context contexto;
	/** Só os de quem já apareceu: com quinze povos são duzentos. */
	private final Map<String, Modelo> corpos = new HashMap<>();

	public static void registrarCorpos() {
		for (Oficio o : Oficio.values())
			for (int i = 0; i < o.corpos; i++)
				registrar(deSempre(o, i));
		for (PovoDoMundo povo : Povos.todos()) {
			povo.gente().forEach(c -> registrar(doMundo(c.cara())));
			Aprendizes.caras(povo).forEach(cara -> registrar(doMundo(cara)));
		}
		registrar(doMundo(Chave.ESPANTALHO));
		for (String cara : CenaDoTrio.CARAS)
			registrar(doMundo(cara));
	}

	protected static void registrar(String quem) {
		if (PovoRenderer.class.getResource("/assets/galetocraft/gente/" + quem + ".geo.json") != null)
			CORPOS.put(quem, ModeloDeGente.registrar(quem.substring(0, quem.indexOf('/')), quem.substring(quem.indexOf('/') + 1)));
		else
			GaletocraftMod.LOGGER.error("Falta o corpo de {}", quem);
	}

	/** O aprendiz de uma vila se veste conforme o tanto que já treinou com quem está olhando. */
	private static String cara(PovoEntity pessoa) {
		return pessoa.pracaDoAprendiz().map(praca -> Aprendizes.vestidoPara(Minecraft.getInstance().player, pessoa.cara(), GlobalPos.of(pessoa.level().dimension(), praca))).orElse(pessoa.cara());
	}

	private static String deSempre(Oficio oficio, int corpo) {
		return "povo/" + oficio.id() + "_" + corpo;
	}

	/**
	 * O desenho de alguém de um povo do mundo, em gente/ e em textures/entity/: "povos/estepe_3".
	 *
	 * @param cara {@link br.galetocraft.vila.Pessoa#cara}
	 */
	public static String doMundo(String cara) {
		return "povos/" + cara.substring(cara.indexOf('/') + 1);
	}

	/** O corpo que tem este desenho; null = não existe. */
	public static @Nullable ModeloDeGente modelo(String quem) {
		return CORPOS.get(quem);
	}

	public PovoRenderer(EntityRendererProvider.Context contexto) {
		super(contexto, new Modelo(contexto, CORPOS.get(PADRAO)), 0.5f);
		this.contexto = contexto;
		addLayer(new LanternaNaMao(this));
	}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	@Override
	public boolean shouldRender(PovoEntity pessoa, Frustum vista, double x, double y, double z) {
		return !MostraOMundo.some(pessoa) && super.shouldRender(pessoa, vista, x, y, z);
	}

	/** Quem leva uma lanterna aparece no escuro. */
	@Override
	protected int getBlockLightLevel(PovoEntity pessoa, BlockPos onde) {
		final int luz = super.getBlockLightLevel(pessoa, onde);
		return pessoa.deLanterna() ? Math.max(LanternaNaMao.LUZ, luz) : luz;
	}

	@Override
	public void extractRenderState(PovoEntity pessoa, Estado estado, float tick) {
		super.extractRenderState(pessoa, estado, tick);
		estado.quem = quem(pessoa);
		estado.oficio = pessoa.oficio();
		estado.alto = Math.max(1.9f, corpo(estado).alto());
		estado.rosto = 1.75f - corpo(estado).head.getInitialPose().y() / 16;
		estado.sentado = pessoa.sentado();
		estado.acenando = pessoa.acenando();
		estado.trabalhando = pessoa.trabalhando();
		estado.conversando = pessoa.gesticulando();
		estado.lanterna = LanternaNaMao.de(pessoa);
		estado.semCarga = pessoa.semCarga();
		estado.tombo = pessoa.tombo(tick);
		final Component fala = Minecraft.getInstance().screen == null ? pessoa.fala() : Component.empty();
		estado.fala = fala.getString().isEmpty() ? null : getFont().split(fala, Balao.LARGURA);
		estado.nome = pessoa.getCustomName();
		estado.longe = Math.sqrt(estado.distanceToCameraSq);
		if (estado.fala != null)
			estado.nameTag = null; // o nome já está no balão
	}

	/** O desenho desta pessoa ({@link Estado#quem}). */
	protected String quem(PovoEntity pessoa) {
		final String dela = deSempre(pessoa.oficio(), pessoa.corpo()), doPovo = doMundo(cara(pessoa));
		return CORPOS.containsKey(doPovo) ? doPovo : CORPOS.containsKey(dela) ? dela : PADRAO;
	}

	@Override
	protected Modelo corpo(Estado estado) {
		return corpos.computeIfAbsent(estado.quem, quem -> new Modelo(contexto, CORPOS.get(quem)));
	}

	@Override
	public void submit(Estado estado, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		super.submit(estado, pose, fila, camera);
		if (estado.fala == null || dentroDoBalao(estado, camera.pos))
			return;
		pose.pushPose();
		pose.translate(estado.desvio);
		Balao.desenhar(getFont(), estado.nome, estado.fala, estado.alto - 0.1f - desce(estado), estado.longe, pose, fila, camera);
		pose.popPose();
	}

	/** Pulando ao lado de quem fala, os olhos entram no balão e a tela viraria uma letra gigante: nesse instante ele não aparece. */
	private static boolean dentroDoBalao(Estado e, Vec3 olhos) {
		return olhos.y > e.y + e.desvio.y + e.alto && Mth.square(olhos.x - e.x - e.desvio.x) + Mth.square(olhos.z - e.z - e.desvio.z) < 2.6;
	}

	@Override
	protected void setupRotations(Estado estado, PoseStack pose, float giro, float escala) {
		super.setupRotations(estado, pose, giro, escala);
		pose.translate(0, -desce(estado), 0);
		if (estado.tombo > 0) { // tomba em volta dos pés, e a barriga fica em cima do chão, não dentro dele
			pose.translate(0, 0.16f * estado.tombo, 0);
			pose.mulPose(Axis.XP.rotationDegrees(-86 * Mth.square(estado.tombo)));
		}
	}

	/** Quanto o corpo de quem está sentado desce para a coxa encostar no assento. A criança tem a perna curta: ela sobe. */
	private float desce(Estado estado) {
		return estado.sentado ? (24 - corpo(estado).rightLeg.getInitialPose().y()) / 16 - QUADRIL_SENTADO : 0;
	}

	@Override
	public Identifier getTextureLocation(Estado estado) {
		return GaletocraftMod.id("textures/entity/" + estado.quem + ".png");
	}
}
