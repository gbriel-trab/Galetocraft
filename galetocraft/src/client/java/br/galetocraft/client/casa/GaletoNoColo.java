package br.galetocraft.client.casa;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.casa.Colo;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.ColoFichas;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.constant.dataticket.DataTicket;

/**
 * O galeto vivo debaixo do braço de cada jogador à vista ({@link Colo}): um boneco que só existe neste computador, desenhado
 * junto do corpo do jogador, que respira, pisca, olha em volta e canta. Cuida também do braço que segura e das pernas de quem
 * vai montado num dos grandes.
 */
public final class GaletoNoColo {
	/** Quem vai no braço, pronto para desenhar. */
	record Carga(LivingEntityRenderState galeto, ColoFichas.Braco ficha, float alturaNoMundo, boolean esquerdo) {}

	private static final DataTicket<Carga> CARGA = DataTicket.create("galetocraft_no_colo", Carga.class);
	private static final DataTicket<Float> PERNAS = DataTicket.create("galetocraft_pernas", Float.class);
	private static final CameraRenderState SEM_CAMERA = new CameraRenderState();

	/** Até onde ele vira a cabeça enquanto olha em volta, em graus. */
	private static final float OLHA_LADO = 55, OLHA_CIMA = 18;

	private static final Map<UUID, Boneco> BONECOS = new HashMap<>();

	private GaletoNoColo() {}

	private static final class Boneco {
		final GaloEntity galeto;
		private float lado, cima;
		private int mudaEm;

		Boneco(GaloEntity galeto) {
			this.galeto = galeto;
			galeto.definirPapel(Papel.COMPANHIA);
			galeto.noBraco = true;
		}

		void tick(RandomSource rnd) {
			galeto.tickCount++;
			if (--mudaEm <= 0) {
				mudaEm = 25 + rnd.nextInt(70);
				lado = (rnd.nextFloat() * 2 - 1) * OLHA_LADO;
				cima = (rnd.nextFloat() * 2 - 1) * OLHA_CIMA;
			}
			galeto.yHeadRotO = galeto.yHeadRot;
			galeto.xRotO = galeto.getXRot();
			galeto.yHeadRot += (lado - galeto.yHeadRot) * 0.25f;
			galeto.setXRot(galeto.getXRot() + (cima - galeto.getXRot()) * 0.25f);
		}
	}

	public static void registrar() {
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((tipo, desenho, registro, contexto) -> {
			if (desenho instanceof AvatarRenderer<?> pessoa)
				registro.register(new CamadaDoColo(pessoa));
		});
		ClientTickEvents.END_CLIENT_TICK.register(GaletoNoColo::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((conexao, mc) -> BONECOS.clear());
		ClientPlayNetworking.registerGlobalReceiver(ColoEMontaria.Cantou.TIPO, (pacote, ctx) -> {
			final Entity quem = ctx.player().level().getEntity(pacote.jogador());
			final Boneco b = quem == null ? null : BONECOS.get(quem.getUUID());
			if (b != null)
				b.galeto.getAnimatableInstanceCache().getManagerForId(b.galeto.getId()).tryTriggerAnimation(GaloEntity.CONTROLADOR_VIDA, GaloEntity.CANTAR);
		});
	}

	private static void tick(Minecraft mc) {
		if (mc.level == null || mc.isPaused())
			return;
		BONECOS.keySet().removeIf(id -> mc.level.getPlayerByUUID(id) == null || Colo.de(mc.level.getPlayerByUUID(id)) == null);
		for (AbstractClientPlayer p : mc.level.players()) {
			final Boneco b = boneco(p);
			if (b != null)
				b.tick(p.getRandom());
		}
	}

	/** O boneco de quem este jogador leva no braço (null = ninguém). */
	private static Boneco boneco(Player jogador) {
		final Colo c = Colo.de(jogador);
		if (c == null || ColoFichas.braco(c.especie()) == null)
			return null;
		final Boneco b = BONECOS.get(jogador.getUUID());
		if (b != null && b.galeto.especie().equals(c.especie()) && b.galeto.level() == jogador.level())
			return b;
		if (!(BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(c.especie())).create(jogador.level(), EntitySpawnReason.LOAD) instanceof GaloEntity g))
			return null;
		final Boneco novo = new Boneco(g);
		BONECOS.put(jogador.getUUID(), novo);
		return novo;
	}

	private static Carga carga(Player jogador, float parcial, int luz) {
		final Boneco b = boneco(jogador);
		if (b == null)
			return null;
		final EntityRenderState estado = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(b.galeto).createRenderState(b.galeto, parcial);
		if (!(estado instanceof LivingEntityRenderState vivo))
			return null;
		vivo.lightCoords = luz;
		vivo.addGeckolibData(DataTickets.PACKED_LIGHT, luz);
		vivo.nameTag = null;
		vivo.distanceToCameraSq = 0;
		return new Carga(vivo, ColoFichas.braco(b.galeto.especie()), b.galeto.getType().getHeight(), Colo.bracoEsquerdo(jogador.getMainArm()));
	}

	// ---- de fora: junto do corpo ----

	/** Anota no estado do desenho quem ele leva no braço, ou em quem está montado. */
	public static void anotar(Avatar pessoa, AvatarRenderState estado, float parcial) {
		final boolean aparece = pessoa instanceof Player p && !p.isSpectator() && !p.isInvisible() && !p.hasPose(Pose.SLEEPING) && Colo.de(p) != null;
		estado.addGeckolibData(CARGA, aparece ? carga((Player) pessoa, parcial, estado.lightCoords) : null);
		Float pernas = null;
		if (pessoa.getVehicle() instanceof GaloEntity g && g.papel() == Papel.MONTARIA && ColoFichas.sela(g.especie()) != null) {
			pernas = ColoFichas.sela(g.especie()).pernas() * Mth.DEG_TO_RAD;
			estado.y += g.balanco; // sobe e desce junto com o passo
		}
		estado.addGeckolibData(PERNAS, pernas);
	}

	static Carga carga(AvatarRenderState estado) {
		return estado.getOrDefaultGeckolibData(CARGA, (Carga) null);
	}

	/** O braço dá a volta no galeto; as pernas de quem monta abraçam as costas dele. */
	public static void posar(PlayerModel modelo, AvatarRenderState estado) {
		final Carga c = carga(estado);
		if (c != null) {
			final ModelPart braco = c.esquerdo() ? modelo.leftArm : modelo.rightArm;
			final int lado = c.esquerdo() ? 1 : -1;
			braco.xRot = -0.95f + modelo.body.xRot;
			braco.yRot = 0.30f * lado;
			braco.zRot = -0.42f * lado;
		}
		final Float pernas = estado.getOrDefaultGeckolibData(PERNAS, (Float) null);
		if (pernas != null) {
			modelo.rightLeg.xRot = modelo.leftLeg.xRot = -1.15f;
			modelo.rightLeg.yRot = pernas;
			modelo.leftLeg.yRot = -pernas;
			modelo.rightLeg.zRot = 0.08f;
			modelo.leftLeg.zRot = -0.08f;
		}
	}

	/** Desenha o galeto com os pés na origem da pose (x = direita, y = cima, −z = frente), virado para a frente. */
	static void desenhar(Carga c, PoseStack pose, SubmitNodeCollector fila) {
		final float escala = c.ficha().altura() / c.alturaNoMundo();
		pose.mulPose(Axis.YP.rotationDegrees(180));
		pose.scale(escala, escala, escala);
		Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(c.galeto()).submit(c.galeto(), pose, fila, SEM_CAMERA);
	}

	// ---- de dentro: um pedaço no canto da tela ----

	/** Onde ele fica diante dos olhos (blocos), virado para dentro, e o quanto acompanha o braço que balança. */
	private static final float OLHO_LADO = 0.66f, OLHO_BAIXO = 0.98f, OLHO_FRENTE = 0.92f, OLHO_GIRO = 28;

	/** Primeira pessoa: a cabeça e o dorso dele no canto de baixo, do lado do braço que segura, sem chegar na mira. */
	public static void primeiraPessoa(Player jogador, float parcial, PoseStack pose, SubmitNodeCollector fila, int luz) {
		if (Colo.de(jogador) == null || jogador.isInvisible() || jogador.isScoping())
			return;
		final Carga c = carga(jogador, parcial, luz);
		if (c == null)
			return;
		final int lado = c.esquerdo() ? -1 : 1;
		pose.pushPose();
		pose.translate(lado * OLHO_LADO, -OLHO_BAIXO, -OLHO_FRENTE);
		pose.mulPose(Axis.YP.rotationDegrees(lado * OLHO_GIRO));
		desenhar(c, pose, fila);
		pose.popPose();
	}
}
