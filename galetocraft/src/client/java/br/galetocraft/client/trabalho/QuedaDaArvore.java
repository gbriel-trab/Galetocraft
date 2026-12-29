package br.galetocraft.client.trabalho;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.trabalho.Tombo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.Vec3;

/** As árvores que estão tombando agora ({@link Tombo}): giram na beirada do pé, cada vez mais depressa, batem no chão e se desfazem. */
public final class QuedaDaArvore {
	/** Até onde ela deita, e quanto ainda balança depois de bater (graus). */
	private static final float DEITADA = 87, BALANCA = 5;
	private static final RandomSource ACASO = RandomSource.create();
	private static final List<Caindo> CAINDO = new ArrayList<>();

	private static final class Caindo {
		private final Tombo.Queda queda;
		private int idade;

		private Caindo(Tombo.Queda queda) {
			this.queda = queda;
		}

		/** Quanto ela já deitou. Começa devagar, como tudo o que cai. */
		private float graus(float parcial) {
			final float t = idade + parcial;
			if (t < Tombo.CAI)
				return DEITADA * (float) Math.pow(t / Tombo.CAI, 2.6);
			final float d = (t - Tombo.CAI) / Tombo.ASSENTA;
			return DEITADA - BALANCA * (float) (Math.sin(Math.PI * Math.min(1, d)) * (1 - 0.5 * d));
		}

		/** Onde está agora o meio deste bloco. */
		private Vec3 onde(Tombo.Pedaco b, double graus) {
			final Direction r = queda.rumo();
			final double a = Math.toRadians(graus), frente = b.x() * r.getStepX() + b.z() * r.getStepZ() - 0.5, alto = b.y() + 0.5;
			final double vai = alto * Math.sin(a) + frente * Math.cos(a), sobe = alto * Math.cos(a) - frente * Math.sin(a);
			final double lado = r.getAxis() == Direction.Axis.X ? b.z() : b.x();
			final double x = queda.pe().getX() + 0.5 + r.getStepX() * (0.5 + vai) + (r.getAxis() == Direction.Axis.Z ? lado : 0), z = queda.pe().getZ() + 0.5 + r.getStepZ() * (0.5 + vai) + (r.getAxis() == Direction.Axis.X ? lado : 0);
			return new Vec3(x, queda.pe().getY() + sobe, z);
		}
	}

	private QuedaDaArvore() {}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Tombo.Queda.TIPO, (q, ctx) -> CAINDO.add(new Caindo(q)));
		ClientTickEvents.END_CLIENT_TICK.register(QuedaDaArvore::tique);
		ClientPlayConnectionEvents.DISCONNECT.register((c, mc) -> mc.execute(CAINDO::clear));
		WorldRenderEvents.BEFORE_ENTITIES.register(QuedaDaArvore::desenhar);
	}

	/** Para as provas: quantas estão caindo. */
	public static int quantas() {
		return CAINDO.size();
	}

	private static void tique(Minecraft mc) {
		if (mc.level == null || mc.isPaused())
			return;
		CAINDO.removeIf(c -> {
			c.idade++;
			if (c.idade < Tombo.CAI && c.idade % 6 == 0)
				folhas(mc.level, c, 5);
			if (c.idade == Tombo.CAI)
				bater(mc.level, c);
			if (c.idade < Tombo.CAI + Tombo.ASSENTA)
				return false;
			desfazer(mc.level, c);
			return true;
		});
	}

	/** O vento da queda arranca umas folhas. */
	private static void folhas(ClientLevel mundo, Caindo c, int quantas) {
		final var todos = c.queda.pedacos();
		for (int i = 0; i < quantas && !todos.isEmpty(); i++) {
			final Tombo.Pedaco b = todos.get(ACASO.nextInt(todos.size()));
			if (!(b.bloco().getBlock() instanceof LeavesBlock))
				continue;
			final Vec3 p = c.onde(b, c.graus(0));
			mundo.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, b.bloco()), p.x, p.y, p.z, 0, 0.05, 0);
		}
	}

	private static void bater(ClientLevel mundo, Caindo c) {
		final var todos = c.queda.pedacos();
		if (todos.isEmpty())
			return;
		final Tombo.Pedaco topo = todos.getFirst(), folha = todos.getLast();
		final Vec3 meio = c.onde(todos.get(todos.size() / 2), DEITADA);
		final SoundType tora = topo.bloco().getSoundType(), copa = folha.bloco().getSoundType();
		mundo.playLocalSound(meio.x, meio.y, meio.z, tora.getFallSound(), SoundSource.BLOCKS, 2.2f, 0.5f, false);
		mundo.playLocalSound(meio.x, meio.y, meio.z, tora.getBreakSound(), SoundSource.BLOCKS, 1.4f, 0.6f, false);
		mundo.playLocalSound(meio.x, meio.y, meio.z, copa.getBreakSound(), SoundSource.BLOCKS, 1.6f, 0.7f, false);
		for (int i = 0; i < Math.min(40, todos.size()); i++) {
			final Vec3 p = c.onde(todos.get(ACASO.nextInt(todos.size())), DEITADA);
			mundo.addParticle(ParticleTypes.POOF, p.x, c.queda.pe().getY() + 0.1, p.z, (ACASO.nextDouble() - 0.5) * 0.16, 0.02, (ACASO.nextDouble() - 0.5) * 0.16);
		}
	}

	private static void desfazer(ClientLevel mundo, Caindo c) {
		int i = 0;
		final int pula = Math.max(1, c.queda.pedacos().size() / 90);
		for (Tombo.Pedaco b : c.queda.pedacos()) {
			if (i++ % pula != 0)
				continue;
			final Vec3 p = c.onde(b, DEITADA);
			for (int n = 0; n < 4; n++)
				mundo.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, b.bloco()), p.x + ACASO.nextDouble() - 0.5, p.y + ACASO.nextDouble() - 0.5, p.z + ACASO.nextDouble() - 0.5, 0, 0.04, 0);
		}
	}

	private static void desenhar(WorldRenderContext ctx) {
		final Minecraft mc = Minecraft.getInstance();
		if (CAINDO.isEmpty() || mc.level == null)
			return;
		final Vec3 olhos = ctx.worldState().cameraRenderState.pos;
		final float parcial = mc.isPaused() ? 0 : mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
		final PoseStack pose = ctx.matrices();
		for (Caindo c : CAINDO) {
			final Direction r = c.queda.rumo();
			final BlockPos pe = c.queda.pe();
			final float graus = c.graus(parcial);
			final double eixoX = pe.getX() + 0.5 + 0.5 * r.getStepX(), eixoZ = pe.getZ() + 0.5 + 0.5 * r.getStepZ();
			pose.pushPose();
			pose.translate(eixoX - olhos.x, pe.getY() - olhos.y, eixoZ - olhos.z);
			pose.mulPose(r.getAxis() == Direction.Axis.X ? Axis.ZP.rotationDegrees(-r.getStepX() * graus) : Axis.XP.rotationDegrees(r.getStepZ() * graus));
			pose.translate(pe.getX() - eixoX, 0, pe.getZ() - eixoZ);
			for (Tombo.Pedaco b : c.queda.pedacos()) {
				if (b.bloco().getRenderShape() != RenderShape.MODEL)
					continue;
				pose.pushPose();
				pose.translate(b.x(), b.y(), b.z());
				final MovingBlockRenderState m = new MovingBlockRenderState();
				final Vec3 aqui = c.onde(b, graus);
				m.randomSeedPos = pe.offset(b.x(), b.y(), b.z());
				m.blockPos = BlockPos.containing(aqui.x, Math.max(aqui.y, pe.getY() + 0.5), aqui.z); // a luz de onde ele está agora, nunca a de dentro do chão
				m.blockState = b.bloco();
				m.biome = mc.level.getBiome(pe);
				m.level = mc.level;
				ctx.commandQueue().submitMovingBlock(pose, m);
				pose.popPose();
			}
			pose.popPose();
		}
	}
}
