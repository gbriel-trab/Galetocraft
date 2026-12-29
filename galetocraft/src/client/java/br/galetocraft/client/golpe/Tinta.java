package br.galetocraft.client.golpe;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Um desenho solto no mundo: o que todos os efeitos dos golpes são feitos. Pode olhar para a câmera, apontar numa direção (lança, raio,
 * bico) ou ficar parado num plano (um círculo no chão), crescer, girar, trocar de quadro e seguir um caminho.
 */
final class Tinta extends SingleQuadParticle {
	/** Quem manda no movimento deste desenho a cada tick, no lugar da velocidade. */
	@FunctionalInterface
	interface Guia {
		void anda(Tinta t, int idade);
	}

	private enum Vira { CAMARA, EIXO, PLANO }

	private final TextureAtlasSprite[] quadros;
	private Vira vira = Vira.CAMARA;
	private Vec3 eixo = new Vec3(0, 1, 0), eixoAntes = eixo;
	private @Nullable Quaternionf plano;
	private float de = 0.2f, ate = 0.2f, giro, opaco = 1, frente;
	/** O quanto este quadro encolhe por ter vindo para a frente. */
	private float perto = 1;
	private int laco, some = 3, nasce = 2, atraso, quadroFixo = -1;
	private boolean acesa = true;
	private @Nullable Guia guia;

	Tinta(ClientLevel mundo, TextureAtlasSprite[] quadros, Vec3 p) {
		super(mundo, p.x, p.y, p.z, quadros[0]);
		this.quadros = quadros;
		this.hasPhysics = false;
		this.friction = 1;
		this.gravity = 0;
		this.lifetime = 10;
		this.xd = this.yd = this.zd = 0;
		setSize(0.05f, 0.05f);
	}

	// ------------------------------------------------------------------ como ela é

	/** Meia largura, em blocos, ao nascer e ao acabar. */
	Tinta tam(double nascendo, double acabando) {
		de = (float) nascendo;
		ate = (float) acabando;
		return this;
	}

	Tinta tam(double t) {
		return tam(t, t);
	}

	Tinta vive(int ticks) {
		lifetime = Math.max(1, ticks);
		return this;
	}

	Tinta espera(int ticks) {
		atraso = Math.max(0, ticks);
		return this;
	}

	/** Em quantos ticks ela aparece crescendo e em quantos some no fim. */
	Tinta beiras(int nascendo, int sumindo) {
		nasce = nascendo;
		some = sumindo;
		return this;
	}

	Tinta opaco(double quanto) {
		opaco = (float) quanto;
		return this;
	}

	/** Desenhada tantos blocos mais perto de quem vê, do mesmo tamanho na tela: a pancada aparece por cima do corpo, e não dentro dele. */
	Tinta frente(double blocos) {
		frente = (float) blocos;
		return this;
	}

	/** Velocidade em blocos por tick. */
	Tinta anda(Vec3 v) {
		xd = v.x;
		yd = v.y;
		zd = v.z;
		return this;
	}

	Tinta peso(double gravidade, double atrito) {
		gravity = (float) gravidade;
		friction = (float) atrito;
		return this;
	}

	/** Cai, bate no chão e fica. */
	Tinta solida() {
		hasPhysics = true;
		return this;
	}

	/** Usa a luz do lugar, em vez de brilhar sozinha. */
	Tinta apagada() {
		acesa = false;
		return this;
	}

	Tinta rolo(double comeca, double porTick) {
		roll = oRoll = (float) comeca;
		giro = (float) porTick;
		return this;
	}

	/** Aponta nesta direção e se vira para a câmera em volta dela. */
	Tinta eixo(Vec3 v) {
		if (v.lengthSqr() > 1e-8) {
			eixo = v.normalize();
			if (vira != Vira.EIXO)
				eixoAntes = eixo;
		}
		vira = Vira.EIXO;
		return this;
	}

	/** Deitada no chão. */
	Tinta deitada(double giroInicial, double porTick) {
		return plano(new Vec3(0, 1, 0)).rolo(giroInicial, porTick);
	}

	/** Parada, de frente para esta direção. */
	Tinta plano(Vec3 frente) {
		vira = Vira.PLANO;
		plano = new Quaternionf().rotationTo(new Vector3f(0, 0, 1), frente.normalize().toVector3f());
		return this;
	}

	/** Troca de quadro a cada tantos ticks, sem parar. Sem isto, os quadros se dividem pela vida dela. */
	Tinta laco(int ticks) {
		laco = ticks;
		return this;
	}

	Tinta quadro(int qual) {
		quadroFixo = Math.min(qual, quadros.length - 1);
		return this;
	}

	Tinta guia(Guia g) {
		guia = g;
		g.anda(this, 0);
		this.xo = this.x;
		this.yo = this.y;
		this.zo = this.z;
		this.eixoAntes = this.eixo;
		return this;
	}

	void vai(Vec3 p) {
		setPos(p.x, p.y, p.z);
	}

	// ------------------------------------------------------------------ como ela vive

	@Override
	public void tick() {
		if (atraso > 0) {
			atraso--;
			return;
		}
		this.xo = this.x;
		this.yo = this.y;
		this.zo = this.z;
		this.oRoll = this.roll;
		this.eixoAntes = this.eixo;
		if (this.age++ >= this.lifetime) {
			remove();
			return;
		}
		if (guia != null)
			guia.anda(this, this.age);
		else {
			this.yd -= 0.04 * this.gravity;
			move(this.xd, this.yd, this.zd);
			this.xd *= this.friction;
			this.yd *= this.friction;
			this.zd *= this.friction;
			if (this.onGround) {
				this.xd *= 0.6;
				this.zd *= 0.6;
				this.giro = 0;
			}
		}
		this.roll += this.giro;
	}

	@Override
	public float getQuadSize(float parcial) {
		final float t = this.age + parcial, f = Mth.clamp(t / this.lifetime, 0, 1);
		return perto * Mth.lerp(1 - (1 - f) * (1 - f), de, ate) * (nasce <= 0 ? 1 : Math.min(1, 0.35f + 0.65f * t / nasce));
	}

	@Override
	public void extract(QuadParticleRenderState estado, Camera camara, float parcial) {
		if (atraso > 0)
			return;
		final Vec3 c = camara.position();
		perto = 1;
		float px = (float) (Mth.lerp(parcial, this.xo, this.x) - c.x), py = (float) (Mth.lerp(parcial, this.yo, this.y) - c.y), pz = (float) (Mth.lerp(parcial, this.zo, this.z) - c.z);
		final float tamanho = getQuadSize(parcial), longe = Mth.sqrt(px * px + py * py + pz * pz);
		if (longe * longe < 0.5f + tamanho * tamanho * 0.5f)
			return; // colada nos olhos de quem vê, taparia tudo
		perto = frente <= 0 ? 1 : 1 - Math.min(frente / longe, 0.6f);
		px *= perto;
		py *= perto;
		pz *= perto;
		final int q = quadroFixo >= 0 ? quadroFixo : laco > 0 ? this.age / laco % quadros.length : Math.min(quadros.length - 1, (int) ((this.age + parcial) / this.lifetime * quadros.length));
		setSprite(quadros[q]);
		setAlpha(opaco * (some <= 0 ? 1 : Mth.clamp((this.lifetime - this.age - parcial + 1) / some, 0, 1)));
		final float rolo = Mth.lerp(parcial, this.oRoll, this.roll);
		switch (vira) {
			case CAMARA -> extractRotatedQuad(estado, new Quaternionf(camara.rotation()).rotateZ(rolo), px, py, pz, parcial);
			case EIXO -> extractRotatedQuad(estado, noEixo(eixoAntes.lerp(eixo, parcial).toVector3f(), px, py, pz), px, py, pz, parcial);
			case PLANO -> {
				final Quaternionf frente = new Quaternionf(plano).rotateZ(rolo);
				extractRotatedQuad(estado, frente, px, py, pz, parcial);
				extractRotatedQuad(estado, new Quaternionf(frente).rotateY(Mth.PI), px, py, pz, parcial);
			}
		}
	}

	/** O giro em que o alto do desenho segue o eixo e a face dele olha para a câmera o quanto der. */
	private static Quaternionf noEixo(Vector3f y, float px, float py, float pz) {
		y.normalize();
		final Vector3f x = new Vector3f(y).cross(-px, -py, -pz);
		if (x.lengthSquared() < 1e-6f)
			x.set(1, 0, 0).cross(y);
		x.normalize();
		return new Quaternionf().setFromNormalized(new Matrix3f(x, y, new Vector3f(x).cross(y)));
	}

	@Override
	protected int getLightColor(float parcial) {
		return acesa ? 0xF000F0 : super.getLightColor(parcial);
	}

	@Override
	protected Layer getLayer() {
		return Layer.TRANSLUCENT;
	}
}
