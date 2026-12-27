package br.galetocraft.client;

import br.galetocraft.dados.Animacoes;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.rinha.ParticulasRinha;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Como se movem as estrelas de quem caiu e as penas de quem se sacode ({@link ParticulasRinha}). */
public final class ParticulasDaQueda {
	private ParticulasDaQueda() {}

	public static void registrar() {
		final ParticleFactoryRegistry fabricas = ParticleFactoryRegistry.getInstance();
		fabricas.register(ParticulasRinha.ESTRELA_TONTA, desenhos -> (tipo, mundo, x, y, z, galeto, volta, nada, rnd) ->
				mundo.getEntity((int) galeto) instanceof GaloEntity g ? new Estrela(mundo, g, volta, desenhos.get(rnd)) : null);
		fabricas.register(ParticulasRinha.tipoPena(), desenhos -> (tipo, mundo, x, y, z, vx, vy, vz, rnd) ->
				new Pena(mundo, x, y, z, vx, vy, vz, tipo, desenhos.get(rnd)));
	}

	/**
	 * Uma das estrelas tontas: dá voltas num anel meio inclinado em volta da cabeça caída enquanto o galeto está desmaiado.
	 * Quando ele se mexe, sai voando para fora e encolhe até sumir.
	 */
	private static final class Estrela extends SingleQuadParticle {
		private static final int VOLTA = 34, CRESCE = 6, SOME = 12;
		private final GaloEntity dono;
		private final double fase, raio, inclinacao;
		private final Vec3 centro;
		private final float tamanho;
		/** Ticks desde que ele se levantou (0 = ainda está caído). */
		private int solta;

		Estrela(ClientLevel mundo, GaloEntity dono, double fase, TextureAtlasSprite desenho) {
			super(mundo, dono.getX(), dono.getY(), dono.getZ(), desenho);
			this.dono = dono;
			this.fase = fase;
			final Animacoes.Ficha ficha = dono.clipes();
			final double escala = dono.getScale();
			// esquerda, cima e frente do galeto viram leste, cima e sul do mundo
			final float giro = dono.yBodyRot * Mth.DEG_TO_RAD;
			final Vec3 c = ficha.estrelas().scale(escala);
			this.centro = new Vec3(c.x * Mth.cos(giro) - c.z * Mth.sin(giro), c.y, c.x * Mth.sin(giro) + c.z * Mth.cos(giro));
			this.raio = ficha.raioEstrelas() * escala;
			this.inclinacao = 0.06 * escala;
			// nos altos de cabeça pequena (Cocórvolt, Wukocó) elas crescem com o corpo, senão somem de longe
			this.tamanho = (float) Math.max(0.045 * escala + 0.24 * this.raio, 0.055 * dono.getBbHeight());
			this.hasPhysics = false;
			this.quadSize = 0;
			girar();
			this.xo = this.x;
			this.yo = this.y;
			this.zo = this.z;
		}

		private double angulo() {
			return (this.fase + (double) this.age / VOLTA) * Math.PI * 2;
		}

		private void girar() {
			final double a = angulo();
			setPos(this.dono.getX() + this.centro.x + Math.cos(a) * this.raio, this.dono.getY() + this.centro.y + Math.sin(a) * this.inclinacao,
					this.dono.getZ() + this.centro.z + Math.sin(a) * this.raio);
		}

		@Override
		public void tick() {
			this.xo = this.x;
			this.yo = this.y;
			this.zo = this.z;
			this.oRoll = this.roll;
			this.age++;
			if (this.dono.isRemoved()) {
				remove();
				return;
			}
			if (this.solta == 0 && this.dono.isDesmaiado()) {
				girar();
				this.roll = 0.22f * Mth.sin(this.age * 0.25f + (float) this.fase * 6);
				return;
			}
			if (this.solta++ == 0) {
				final double a = angulo();
				this.xd = Math.cos(a) * 0.05;
				this.yd = 0.09;
				this.zd = Math.sin(a) * 0.05;
			}
			if (this.solta > SOME) {
				remove();
				return;
			}
			setPos(this.x + this.xd, this.y + this.yd, this.z + this.zd);
			this.yd *= 0.88;
			this.roll += 0.25f;
		}

		/** Surge crescendo, pisca de leve enquanto gira e encolhe ao ir embora. */
		@Override
		public float getQuadSize(float parcial) {
			final float t = this.age + parcial;
			final float brilho = 1 + 0.12f * Mth.sin(t * 0.5f + (float) this.fase * 12);
			final float some = this.solta == 0 ? 1 : Mth.clamp(1 - (this.solta - 1 + parcial) / SOME, 0, 1);
			return this.tamanho * brilho * Math.min(1, t / CRESCE) * some;
		}

		/** Brilham sozinhas: aparecem igual de noite e na sombra. */
		@Override
		protected int getLightColor(float parcial) {
			return 0xF000F0;
		}

		@Override
		protected Layer getLayer() {
			return Layer.OPAQUE;
		}
	}

	/** Uma pena que voou do sacolejo: sobe um pouco e desce balançando até sumir no chão. */
	private static final class Pena extends SingleQuadParticle {
		private final float balanco, tamanho;

		Pena(ClientLevel mundo, double x, double y, double z, double vx, double vy, double vz, ColorParticleOption cor, TextureAtlasSprite desenho) {
			super(mundo, x, y, z, desenho);
			this.xd = vx;
			this.yd = vy;
			this.zd = vz;
			this.friction = 0.88f;
			this.gravity = 0.16f;
			this.lifetime = 34 + this.random.nextInt(18);
			this.tamanho = 0.1f + this.random.nextFloat() * 0.05f;
			this.quadSize = this.tamanho;
			this.balanco = this.random.nextFloat() * Mth.TWO_PI;
			this.roll = this.oRoll = this.balanco;
			setSize(0.05f, 0.05f);
			setColor(cor.getRed(), cor.getGreen(), cor.getBlue());
		}

		@Override
		public void tick() {
			super.tick();
			this.oRoll = this.roll;
			if (this.onGround)
				return;
			// vai e volta enquanto desce, como pena no ar
			final float t = this.age * 0.28f + this.balanco;
			this.xd += Mth.cos(t) * 0.004;
			this.zd += Mth.sin(t) * 0.004;
			this.roll += 0.12f * Mth.cos(t);
		}

		@Override
		public float getQuadSize(float parcial) {
			return this.tamanho * Mth.clamp((this.lifetime - this.age - parcial) / 8, 0, 1);
		}

		@Override
		protected Layer getLayer() {
			return Layer.OPAQUE;
		}
	}
}
