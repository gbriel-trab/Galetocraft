package br.galetocraft.client.gente;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;

/**
 * Desenha gente do mod quando cada pessoa tem o corpo dela ({@link ModeloDeGente}). Não é um {@link HumanoidMobRenderer}
 * porque aquele volta para um corpo só na hora de desenhar.
 */
public abstract class GenteRenderer<T extends Mob, E extends HumanoidRenderState, M extends CorpoDeGente<E>> extends MobRenderer<T, E, M> {
	protected GenteRenderer(EntityRendererProvider.Context contexto, M corpo, float sombra) {
		super(contexto, corpo, sombra);
		addLayer(new BrilhoDeGente<>(this, this::getTextureLocation));
		addLayer(new ItemInHandLayer<>(this));
	}

	/** O corpo de quem vai ser desenhado agora. */
	protected abstract M corpo(E estado);

	protected HumanoidModel.ArmPose pose(T pessoa, HumanoidArm braco) {
		return HumanoidModel.ArmPose.EMPTY;
	}

	@Override
	public void extractRenderState(T pessoa, E estado, float tick) {
		super.extractRenderState(pessoa, estado, tick);
		HumanoidMobRenderer.extractHumanoidRenderState(pessoa, estado, tick, itemModelResolver);
		estado.leftArmPose = pose(pessoa, HumanoidArm.LEFT);
		estado.rightArmPose = pose(pessoa, HumanoidArm.RIGHT);
	}

	@Override
	public void submit(E estado, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		this.model = corpo(estado);
		super.submit(estado, pose, fila, camera);
	}
}
