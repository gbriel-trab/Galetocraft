package br.galetocraft.client.captura;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.constant.dataticket.DataTicket;

/** Enquanto o feixe segura um galeto, quem usa a Pena aponta o braço para ele; em primeira pessoa, a Pena se adianta e sente cada batida. */
public final class BracoDaPena {
	private record Braco(float cima, float lado, float peso, boolean esquerdo) {}

	private static final DataTicket<Braco> BRACO = DataTicket.create("galetocraft_braco_da_pena", Braco.class);

	private BracoDaPena() {}

	/** De fora: anota no estado do desenho para onde o braço aponta. */
	public static void anotar(Avatar pessoa, AvatarRenderState estado, float parcial) {
		final FeixeDaPena.Mira m = FeixeDaPena.mira(pessoa.getId(), parcial);
		Braco b = null;
		if (m != null) {
			final Vec3 d = m.alvo().subtract(pessoa.getEyePosition(parcial).subtract(0, 0.3, 0));
			final float giro = (float) Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG, cima = (float) -Mth.atan2(d.y, d.horizontalDistance());
			final boolean naOutra = !PedraDaPena.ehPena(pessoa.getMainHandItem()) && PedraDaPena.ehPena(pessoa.getOffhandItem());
			b = new Braco(cima - Mth.HALF_PI - 0.12f * m.pulso(), Mth.wrapDegrees(giro - estado.bodyRot) * Mth.DEG_TO_RAD, m.peso(), pessoa.getMainArm() == HumanoidArm.LEFT != naOutra);
		}
		estado.addGeckolibData(BRACO, b);
	}

	public static void posar(PlayerModel modelo, AvatarRenderState estado) {
		final Braco b = estado.getOrDefaultGeckolibData(BRACO, (Braco) null);
		if (b == null)
			return;
		final ModelPart braco = b.esquerdo() ? modelo.leftArm : modelo.rightArm;
		braco.xRot = Mth.lerp(b.peso(), braco.xRot, b.cima());
		braco.yRot = Mth.lerp(b.peso(), braco.yRot, b.lado());
		braco.zRot = Mth.lerp(b.peso(), braco.zRot, 0);
	}

	/** Primeira pessoa, logo antes de desenhar o que está na mão. */
	public static void naMinhaMao(LivingEntity quem, ItemStack pilha, ItemDisplayContext jeito, PoseStack pose) {
		if (!jeito.firstPerson() || !PedraDaPena.ehPena(pilha))
			return;
		final FeixeDaPena.Mira m = FeixeDaPena.mira(quem.getId(), Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true));
		if (m != null) {
			pose.translate(0, 0.05f * m.peso() + 0.03f * m.pulso(), -0.08f * m.peso());
			final float cresce = 1 + 0.06f * m.pulso();
			pose.scale(cresce, cresce, cresce);
		}
		PedraDaPena.anotarMinha(quem, pilha, pose, jeito);
	}
}
