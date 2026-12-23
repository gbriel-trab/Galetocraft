package br.galetocraft.client.mundo;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * Uma pena dourada no ar ({@link br.galetocraft.mundo.PenaDourada}). Lançada com força, voa reto no rumo dela, com o cabinho na
 * frente e ondulando de leve; solta, cai devagar de um lado para o outro. Brilha um pouco, para se ver de noite, some aos
 * poucos e fica transparente ao passar rente à vista.
 */
public final class PenaDouradaParticle extends SingleQuadParticle {
	/** Mais devagar que isto (blocos por tick), a pena está caindo, não voando. */
	private static final double VOANDO = 0.12;
	/** Últimos ticks, em que ela vai sumindo. */
	private static final int SUMINDO = 9;
	/** No desenho, o cabinho aponta para baixo e para a esquerda (225 graus). */
	private static final float CABINHO = 225 * Mth.DEG_TO_RAD;

	private final boolean voa;
	private final double fase;
	private final float inclina;
	/** O balanço do tick anterior, para somar só a diferença. */
	private double balanco;

	private PenaDouradaParticle(ClientLevel mundo, double x, double y, double z, double vx, double vy, double vz, TextureAtlasSprite desenho) {
		super(mundo, x, y, z, desenho);
		this.xd = vx;
		this.yd = vy;
		this.zd = vz;
		this.voa = Math.sqrt(vx * vx + vy * vy + vz * vz) > VOANDO;
		this.fase = this.random.nextDouble() * Math.PI * 2;
		this.inclina = (this.random.nextFloat() - 0.5f) * 1.2f;
		this.lifetime = this.voa ? 32 + this.random.nextInt(8) : 50 + this.random.nextInt(20);
		this.quadSize = 0.12f + this.random.nextFloat() * 0.04f;
		this.hasPhysics = !this.voa;
		this.friction = this.voa ? 1.012f : 0.9f;
		this.gravity = this.voa ? 0 : 0.12f;
		this.roll = this.oRoll = giro();
		this.alpha = 0;
	}

	@Override
	public void tick() {
		super.tick();
		if (this.removed)
			return;
		// ondula para cima e para baixo voando; de um lado para o outro caindo
		final double agora = Math.sin(this.fase + this.age * (this.voa ? 0.32 : 0.16)) * (this.voa ? 0.10 : 0.22);
		if (this.voa)
			move(0, agora - this.balanco, 0);
		else if (!this.onGround)
			move(agora - this.balanco, 0, 0);
		this.balanco = agora;
		this.oRoll = this.roll;
		if (!this.onGround)
			this.roll += Mth.wrapDegrees((giro() - this.roll) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
		final double daVista = camera().position().distanceTo(new Vec3(this.x, this.y, this.z));
		this.alpha = Mth.clamp(Math.min(this.age / 4f, (this.lifetime - this.age) / (float) SUMINDO), 0, 1) * (float) Mth.clamp((daVista - 0.8) / 0.8, 0, 1);
	}

	/** Voando, o cabinho aponta para onde ela vai, do jeito que se vê na tela; caindo, ela balança. */
	private float giro() {
		final float balanca = (float) Math.sin(this.fase + this.age * 0.2);
		if (!this.voa)
			return this.inclina + balanca * 0.7f;
		final Camera c = camera();
		final double direita = -(this.xd * c.leftVector().x() + this.yd * c.leftVector().y() + this.zd * c.leftVector().z());
		final double cima = this.xd * c.upVector().x() + this.yd * c.upVector().y() + this.zd * c.upVector().z();
		return (float) Math.atan2(cima, direita) - CABINHO + balanca * 0.25f;
	}

	private static Camera camera() {
		return Minecraft.getInstance().gameRenderer.getMainCamera();
	}

	@Override
	protected int getLightColor(float parcial) {
		final int luz = super.getLightColor(parcial);
		return Math.max(luz & 0xFFFF, 12 << 4) | luz & 0xFFFF0000;
	}

	/** A que cai pousa em cima do chão, e não com metade enterrada nele. */
	@Override
	protected void extractRotatedQuad(QuadParticleRenderState quadro, Quaternionf giro, float x, float y, float z, float parcial) {
		super.extractRotatedQuad(quadro, giro, x, this.voa ? y : y + this.quadSize * 0.7f, z, parcial);
	}

	@Override
	protected Layer getLayer() {
		return Layer.TRANSLUCENT;
	}

	/** Escolhe um dos desenhos da pena. */
	public record Fabrica(SpriteSet desenhos) implements ParticleProvider<SimpleParticleType> {
		@Override
		public Particle createParticle(SimpleParticleType tipo, ClientLevel mundo, double x, double y, double z, double vx, double vy, double vz,
				RandomSource sorte) {
			return new PenaDouradaParticle(mundo, x, y, z, vx, vy, vz, this.desenhos.get(sorte));
		}
	}
}
