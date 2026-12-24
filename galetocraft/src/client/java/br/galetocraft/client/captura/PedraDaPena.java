package br.galetocraft.client.captura;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import br.galetocraft.captura.PenaEspecial;
import br.galetocraft.client.AoSair;
import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.registro.ModItens;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Onde está a pedra da Pena que cada um segura, para o feixe sair dela. A cada quadro, quem desenha a mão anota o lugar aqui
 * ({@code ItemInHandRendererMixin} em primeira pessoa, {@code ItemInHandLayerMixin} de fora), já com o braço, o passo e o
 * balanço. O quadro seguinte usa o que o anterior anotou.
 */
public final class PedraDaPena {
	/** O meio da pedra no desenho de cada Pena, em dezesseis avos de bloco: a de Captura em cada nível e, depois, as especiais na ordem delas. */
	private static final float[][] PEDRA = {
			{ 7.75f, 9.25f }, { 6.75f, 8.75f }, { 7.25f, 8.75f }, { 8.25f, 8.75f }, { 7.25f, 7.75f },
			{ 6.25f, 8.75f }, { 6.75f, 8.25f }, { 7.25f, 9 }, { 7.25f, 8 }, { 7.5f, 8.25f }, { 7.75f, 8.5f }, { 7.25f, 8.25f }, { 5.75f, 7.75f }, { 7.25f, 8.25f }, { 6.5f, 7.75f }, { 6.25f, 7.25f } };
	private static final ItemTransforms NA_MAO = jeitoDeSegurar();
	/** Uma anotação mais velha que isto não vale: a mão deixou de ser desenhada. */
	private static final long VELHA = 250_000_000L;
	/** A mão em primeira pessoa é desenhada sempre com esta abertura de lente, em graus. */
	private static final double LENTE_DA_MAO = 70;

	private record Lugar(Vec3 onde, long quando) {
		boolean vale() {
			return System.nanoTime() - this.quando < VELHA;
		}
	}

	/** De fora: o lugar no mundo, por jogador. */
	private static final Map<Integer, Lugar> DE_FORA = new HashMap<>();
	/** Em primeira pessoa: a partir da câmera, nos eixos do mundo, como a mão é desenhada. */
	private static Lugar meu;
	/** Enquanto as criaturas do mundo estão sendo desenhadas (o jogador da tela da mochila não conta). */
	static boolean noMundo;

	private PedraDaPena() {}

	static void registrar() {
		AoSair.registrar(() -> {
			DE_FORA.clear();
			meu = null;
		});
	}

	private static ItemTransforms jeitoDeSegurar() {
		try (var le = new InputStreamReader(PedraDaPena.class.getResourceAsStream("/assets/galetocraft/models/item/pena_na_mao.json"), StandardCharsets.UTF_8)) {
			return BlockModel.fromStream(le).transforms();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	static boolean ehPena(ItemStack pilha) {
		return pilha.is(ModItens.PENA_CAPTURA) || PenaEspecial.de(pilha) != null;
	}

	/** O lugar da pedra a partir do meio desta Pena, em blocos. A de Captura muda com o nível de quem a tem. */
	static Vector3f doMeio(ItemStack pena, @Nullable Entity dono) {
		final PenaEspecial especial = PenaEspecial.de(pena);
		final int qual = especial != null ? 5 + especial.ordinal() : PenaDoJogador.nivel(dono instanceof Player j ? j : Minecraft.getInstance().player) - 1;
		final float[] p = PEDRA[Math.clamp(qual, 0, PEDRA.length - 1)];
		return new Vector3f(p[0] / 16 - 0.5f, p[1] / 16 - 0.5f, 0);
	}

	private static Vec3 pedra(PoseStack pose, ItemDisplayContext jeito, ItemStack pena, @Nullable Entity dono) {
		final PoseStack.Pose p = pose.last().copy();
		NA_MAO.getTransform(jeito).apply(jeito.leftHand(), p);
		return new Vec3(p.pose().transformPosition(doMeio(pena, dono).add(0.5f, 0.5f, 0.5f)));
	}

	/** A minha mão, em primeira pessoa. */
	public static void anotarMinha(Entity eu, ItemStack pilha, PoseStack pose, ItemDisplayContext jeito) {
		if (jeito.firstPerson() && ehPena(pilha))
			meu = new Lugar(pedra(pose, jeito, pilha, eu), System.nanoTime());
	}

	/** A mão de alguém visto de fora. */
	public static void anotar(int jogador, ItemStack pilha, HumanoidArm braco, PoseStack pose) {
		if (noMundo && ehPena(pilha))
			DE_FORA.put(jogador, new Lugar(Minecraft.getInstance().gameRenderer.getMainCamera().position()
					.add(pedra(pose, braco == HumanoidArm.LEFT ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
							pilha, Minecraft.getInstance().level.getEntity(jogador))), System.nanoTime()));
	}

	/** A pedra da minha mão, a partir da câmera. Null = não estou vendo a minha Pena. */
	static Vec3 minha() {
		return meu != null && meu.vale() ? meu.onde() : null;
	}

	/** Este jogador segura uma Pena, e a mão dele está à vista? */
	static boolean naMao(Player jogador) {
		final Lugar l = primeiraPessoa(jogador) ? meu : DE_FORA.get(jogador.getId());
		return l != null && l.vale();
	}

	/** A mão dele não mostra Pena nenhuma (na Rinha a mão some): ela flutua ao lado. */
	static boolean flutua(Player jogador) {
		return primeiraPessoa(jogador) ? Minecraft.getInstance().options.hideGui || !ehPena(jogador.getMainHandItem()) && !ehPena(jogador.getOffhandItem()) : !naMao(jogador);
	}

	static boolean primeiraPessoa(Player jogador) {
		final Minecraft mc = Minecraft.getInstance();
		return jogador == mc.player && mc.options.getCameraType().isFirstPerson();
	}

	/** Onde sai o feixe deste jogador: da pedra na mão dele ou, com a mão vazia, de uma Pena no ar ao lado do ombro. */
	static Vec3 onde(Player jogador, CameraRenderState camera, float parcial) {
		if (primeiraPessoa(jogador)) {
			// a mão e o mundo têm lentes diferentes: o mesmo ponto da tela, na lente do mundo
			final Vector3f v = naMao(jogador) ? camera.orientation.transformInverse(meu.onde().toVector3f()) : new Vector3f(0.6f, 0.02f, -0.86f);
			final Minecraft mc = Minecraft.getInstance();
			final double lente = mc.options.fov().get() * mc.player.getFieldOfViewModifier(true, mc.options.fovEffectScale().get().floatValue());
			final float k = (float) (Math.tan(Math.toRadians(lente) / 2) / Math.tan(Math.toRadians(LENTE_DA_MAO) / 2));
			return camera.pos.add(new Vec3(camera.orientation.transform(new Vector3f(v.x * k, v.y * k, v.z))));
		}
		if (naMao(jogador))
			return DE_FORA.get(jogador.getId()).onde();
		final float giro = Mth.lerp(parcial, jogador.yBodyRotO, jogador.yBodyRot) * Mth.DEG_TO_RAD;
		final int lado = jogador.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
		return jogador.getEyePosition(parcial).add(-Mth.cos(giro) * 0.5 * lado - Mth.sin(giro) * 0.55, -0.35, -Mth.sin(giro) * 0.5 * lado + Mth.cos(giro) * 0.55);
	}
}
