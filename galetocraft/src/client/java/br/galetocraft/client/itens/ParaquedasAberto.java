package br.galetocraft.client.itens;

import java.util.HashMap;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.AoSair;
import br.galetocraft.itens.Uteis;
import br.galetocraft.registro.ModItens;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** O Paraquedas de Plumas aberto: segura a queda de quem joga neste computador e aparece em cima de quem está descendo com ele. */
public final class ParaquedasAberto {
	private static final int ABRE = 6, FECHA = 5;
	/** Os cordões acabam nos ombros; daí para cima, em blocos. */
	private static final float TAMANHO = 2.5f, SOBE = 0.86f;

	/** @param ha há quantos ticks abriu (ou fechou) */
	private record Estado(boolean aberto, int ha) {}

	private static final Map<Integer, Estado> DE_QUEM = new HashMap<>();
	private static ItemStack figura = ItemStack.EMPTY;

	private ParaquedasAberto() {}

	static void registrar() {
		ClientTickEvents.END_CLIENT_TICK.register(ParaquedasAberto::tick);
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((tipo, desenho, registro, contexto) -> {
			if (desenho instanceof AvatarRenderer<?> pessoa)
				registro.register(new Camada(pessoa));
		});
		AoSair.registrar(DE_QUEM::clear);
	}

	private static void tick(Minecraft mc) {
		if (mc.level == null || mc.isPaused())
			return;
		DE_QUEM.keySet().removeIf(id -> mc.level.getEntity(id) == null);
		for (AbstractClientPlayer p : mc.level.players()) {
			final Estado antes = DE_QUEM.get(p.getId());
			final boolean estava = antes != null && antes.aberto, agora = Uteis.aberto(p, estava);
			if (agora != estava) {
				DE_QUEM.put(p.getId(), new Estado(agora, 0));
				mc.level.playLocalSound(p, agora ? SoundEvents.PHANTOM_FLAP : SoundEvents.WOOL_PLACE, p.getSoundSource(), 0.7f, agora ? 1.5f : 1.1f);
			} else if (antes != null)
				DE_QUEM.put(p.getId(), new Estado(agora, antes.ha + 1));
			if (antes != null && !agora && !estava && antes.ha > FECHA)
				DE_QUEM.remove(p.getId());
			if (agora && p == mc.player) {
				p.setDeltaMovement(Uteis.descendo(p.getDeltaMovement()));
				p.resetFallDistance();
			}
		}
	}

	/** Está aberto em cima desta pessoa? Para as provas. */
	public static boolean testeAberto(int quem) {
		return DE_QUEM.get(quem) instanceof Estado e && e.aberto;
	}

	private static final class Camada extends RenderLayer<AvatarRenderState, PlayerModel> {
		private Camada(RenderLayerParent<AvatarRenderState, PlayerModel> pessoa) {
			super(pessoa);
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector fila, int luz, AvatarRenderState estado, float giro, float inclinacao) {
			final Estado e = DE_QUEM.get(estado.id);
			if (e == null || estado.isInvisible)
				return;
			final float parte = Mth.frac(estado.ageInTicks), f = Math.min(1, (e.ha + parte) / (e.aberto ? ABRE : FECHA));
			// abre passando um pouquinho do tamanho, como um guarda-chuva; fecha murchando
			final float t = TAMANHO * (e.aberto ? f >= 1 ? 1 : Mth.sin(f * Mth.PI * 0.64f) / Mth.sin(Mth.PI * 0.64f) : 1 - f), alto = e.aberto ? Math.min(1, f * 1.5f) : 1 - 0.4f * f;
			if (t < 0.03f)
				return;
			if (figura.isEmpty()) {
				figura = new ItemStack(ModItens.PARAQUEDAS);
				figura.set(DataComponents.ITEM_MODEL, GaletocraftMod.id("paraquedas_aberto"));
			}
			final Minecraft mc = Minecraft.getInstance();
			final ItemStackRenderState item = new ItemStackRenderState();
			mc.getItemModelResolver().updateForTopItem(item, figura, ItemDisplayContext.NONE, mc.level, null, 0);
			pose.pushPose();
			getParentModel().root().translateAndRotate(pose);
			pose.mulPose(Axis.ZP.rotationDegrees(5 * Mth.sin(estado.ageInTicks * 0.13f)));
			pose.mulPose(Axis.XP.rotationDegrees(4 * Mth.cos(estado.ageInTicks * 0.1f)));
			pose.scale(-1, -1, 1);
			pose.translate(0, SOBE * alto, 0);
			pose.scale(t, t * (0.55f + 0.45f * alto), t);
			item.submit(pose, fila, luz, OverlayTexture.NO_OVERLAY, estado.outlineColor);
			pose.popPose();
		}
	}
}
