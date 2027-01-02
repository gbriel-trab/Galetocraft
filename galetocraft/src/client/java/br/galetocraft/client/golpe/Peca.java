package br.galetocraft.client.golpe;

import br.galetocraft.dados.Efeitos;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Uma coisa 3D solta no mundo: do que todos os efeitos dos golpes são feitos. Tem lugar, tamanho e giro de verdade, e a luz bate em cada
 * lado dela. Pode apontar numa direção (lança, bico, raio), ficar de pé e rodar (um olho, um sino) ou sair capotando (pedra, caco).
 */
class Peca {
	/** Quem manda no movimento a cada tick, no lugar da velocidade. */
	@FunctionalInterface
	interface Guia {
		void anda(Peca p, int idade);
	}

	private enum Vira { SOLTA, EIXO, OLHA }

	final ClientLevel mundo;
	private final @Nullable Modelo modelo;
	int[] paleta;
	double x, y, z, xo, yo, zo;
	private Vec3 anda = Vec3.ZERO;
	private Vira vira = Vira.SOLTA;
	private Vec3 eixo = new Vec3(0, 1, 0), eixoAntes = eixo, cima = eixo, reserva = new Vec3(1, 0, 0);
	private Quaternionf pose = new Quaternionf();
	private Vector3f tombo = new Vector3f(0, 1, 0);
	private float de = 0.2f, ate = 0.2f, peso, atrito = 1, rolo, roloAntes, giro, opaco = 1;
	private int idade, vive = 10, nasce = 2, some = 3, atraso, laco, quadroFixo = -1, assentaDe, assentaEm;
	private float resto = 1;
	/** Em quantos ticks ela se monta ao nascer e se desmancha no fim, cubinho por cubinho. */
	private int monta, desmancha;
	private final float[] forma = { 1, 1, 1 }, formaAntes = { 1, 1, 1 }, formaAgora = { 1, 1, 1 };
	private boolean fixa;
	private boolean solida, parou, morta;
	boolean acesa = true;
	boolean calma;
	private @Nullable Guia guia;

	Peca(ClientLevel mundo, @Nullable String modelo, String paleta, Vec3 p) {
		this.mundo = mundo;
		this.modelo = modelo == null ? null : Modelo.de(modelo);
		this.paleta = "fumaca".equals(modelo) ? lisa(Efeitos.get().paleta(paleta)) : Efeitos.get().paleta(paleta);
		vai(p);
		xo = x;
		yo = y;
		zo = z;
	}

	/** Fumaça é macia: os tons dela ficam perto uns dos outros. Com o contraste de sempre, parece pedra. */
	private static int[] lisa(int[] tons) {
		final int[] l = new int[tons.length];
		for (int i = 0; i < l.length; i++)
			l[i] = Soltas.mistura(tons[i], tons[3], 0.62f);
		return l;
	}

	// ------------------------------------------------------------------ como ela é

	/** Cinco tons próprios, da sombra ao brilho, no lugar da paleta. */
	Peca cores(int[] tons) {
		paleta = tons;
		return this;
	}

	/** Metade do tamanho, em blocos, ao nascer e ao acabar. */
	Peca tam(double nascendo, double acabando) {
		de = (float) nascendo;
		ate = (float) acabando;
		return this;
	}

	Peca tam(double t) {
		return tam(t, t);
	}

	Peca vive(int ticks) {
		vive = Math.max(1, ticks);
		return this;
	}

	Peca espera(int ticks) {
		atraso = Math.max(0, ticks);
		return this;
	}

	/** Em quantos ticks ela cresce ao nascer e em quantos encolhe até sumir. */
	Peca beiras(int nascendo, int sumindo) {
		nasce = nascendo;
		some = sumindo;
		return this;
	}

	/** Do tick {@code de} em diante ela encolhe, em {@code em} ticks, até esta parte do tamanho: chega grande e depois sai da frente. */
	Peca assenta(double parte, int de, int em) {
		resto = (float) parte;
		assentaDe = de;
		assentaEm = em;
		return this;
	}

	/** Ao nascer, os cubinhos vão chegando; no fim, vão embora aos poucos, em vez de a peça encolher. */
	Peca cubinhos(int montando, int desmanchando) {
		monta = montando;
		desmancha = desmanchando;
		return this;
	}

	/** Estica ou achata em cada eixo dela: para vestir um corpo alto ou um corpo largo. */
	Peca forma(double x, double y, double z) {
		forma[0] = (float) x;
		forma[1] = (float) y;
		forma[2] = (float) z;
		if (idade == 0)
			System.arraycopy(forma, 0, formaAntes, 0, 3);
		return this;
	}

	/** Menos de 1: dá para ver através dela. */
	Peca opaco(double quanto) {
		opaco = (float) quanto;
		return this;
	}

	/** Velocidade em blocos por tick. */
	Peca anda(Vec3 v) {
		anda = v;
		return this;
	}

	Peca peso(double gravidade, double atrito) {
		peso = (float) gravidade;
		this.atrito = (float) atrito;
		return this;
	}

	/** Cai, bate no chão e fica. */
	Peca solida() {
		solida = true;
		return this;
	}

	/** Usa a luz do lugar, em vez de brilhar sozinha. */
	Peca apagada() {
		acesa = false;
		return this;
	}

	/** Roda em volta do próprio eixo de pé. */
	Peca rolo(double comeca, double porTick) {
		rolo = roloAntes = (float) comeca;
		giro = (float) porTick;
		return this;
	}

	/** Capota em volta deste eixo. */
	Peca tomba(Vec3 emVoltaDe, double comeca, double porTick) {
		tombo = emVoltaDe.normalize().toVector3f();
		return rolo(comeca, porTick);
	}

	/** Aponta nesta direção. */
	Peca eixo(Vec3 v) {
		if (v.lengthSqr() > 1e-8) {
			eixo = v.normalize();
			if (vira != Vira.EIXO)
				eixoAntes = eixo;
		}
		vira = Vira.EIXO;
		return this;
	}

	/** Para que lado fica o alto do que aponta deitado; e o que vale quando ele aponta para cima ou para baixo. */
	Peca costas(Vec3 cima, Vec3 reserva) {
		this.cima = cima;
		this.reserva = reserva;
		return this;
	}

	/** Deitada no chão. */
	Peca deitada(double giroInicial, double porTick) {
		return eixo(new Vec3(0, 1, 0)).rolo(giroInicial, porTick);
	}

	/** De pé, com a cara virada para lá. */
	Peca encara(Vec3 frente) {
		vira = Vira.SOLTA;
		pose = new Quaternionf().rotationTo(new Vector3f(0, 0, 1), frente.normalize().toVector3f());
		if (Math.abs(frente.y) < 0.5) // sem inclinar a cabeça
			pose = new Quaternionf().rotationY((float) Math.atan2(frente.x, frente.z));
		return this;
	}

	/** De pé, de cara para quem vê, com um balanço que mostra os lados. */
	Peca olha() {
		vira = Vira.OLHA;
		return this;
	}

	/** Troca de quadro mais devagar e tem menos contraste, para não piscar. */
	Peca calma(boolean sim) {
		calma = sim;
		return this;
	}

	/** Troca de quadro a cada tantos ticks, sem parar. Sem isto, os quadros se dividem pela vida dela. */
	Peca laco(int ticks) {
		laco = ticks;
		return this;
	}

	Peca quadro(int qual) {
		quadroFixo = modelo == null ? 0 : Math.min(qual, modelo.quantos() - 1);
		return this;
	}

	Peca guia(Guia g) {
		guia = g;
		g.anda(this, 0);
		xo = x;
		yo = y;
		zo = z;
		eixoAntes = eixo;
		return this;
	}

	/** Daqui em diante vai sozinha, com a velocidade que derem a ela. */
	Peca larga() {
		guia = null;
		return this;
	}

	void vai(Vec3 p) {
		x = p.x;
		y = p.y;
		z = p.z;
	}

	// ------------------------------------------------------------------ como ela vive

	/** Some aos poucos, a partir de agora, cubinho por cubinho. */
	void some(int ticks) {
		if (idade <= 0) {
			morta = true;
			return;
		}
		vive = Math.min(vive, idade + ticks);
		desmancha = Math.max(1, ticks);
		some = 0;
		fixa = false;
	}

	/** Fica até alguém mandar sumir: não perde o lugar para as peças novas. */
	Peca fica() {
		fixa = true;
		return vive(100_000).beiras(0, 0).cubinhos(5, 0);
	}

	/** As cores dela, da sombra ao brilho. */
	int[] tons() {
		return paleta;
	}

	boolean fixa() {
		return fixa;
	}

	/** Some agora. */
	void acabar() {
		morta = true;
	}

	boolean morta() {
		return morta;
	}

	int vive() {
		return vive;
	}

	/** Só aparece depois de {@link #cabe} deixar, no primeiro tick dela. */
	boolean pedeLugar() {
		return false;
	}

	boolean cabe() {
		return true;
	}

	void tick() {
		if (atraso > 0) {
			atraso--;
			return;
		}
		if (idade == 0 && pedeLugar() && !cabe()) {
			morta = true;
			return;
		}
		xo = x;
		yo = y;
		zo = z;
		roloAntes = rolo;
		eixoAntes = eixo;
		System.arraycopy(forma, 0, formaAntes, 0, 3);
		if (idade++ >= vive) {
			morta = true;
			return;
		}
		if (guia != null)
			guia.anda(this, idade);
		else if (!parou) {
			anda = anda.add(0, -0.04 * peso, 0);
			final Vec3 a = new Vec3(x, y, z), b = a.add(anda);
			if (solida && anda.y < 0) {
				final BlockHitResult bate = mundo.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
				if (bate.getType() != HitResult.Type.MISS) {
					vai(bate.getLocation().add(0, 0.6 * ate, 0));
					if (anda.y < -0.16) // um quique
						anda = new Vec3(anda.x * 0.5, -anda.y * 0.3, anda.z * 0.5);
					else {
						parou = true;
						giro = 0;
					}
					rolo += giro;
					return;
				}
			}
			vai(b);
			anda = anda.scale(atrito);
		}
		rolo += giro;
	}

	float tamanho(float parcial) {
		final float t = idade + parcial, f = Mth.clamp(t / vive, 0, 1), fim = some <= 0 ? 1 : Mth.clamp((vive - t + 1) / (some + 1), 0, 1);
		final float cheia = resto == 1 ? 1 : (float) Mth.lerp(Mth.smoothstep(Mth.clamp((t - assentaDe) / assentaEm, 0, 1)), 1, resto);
		return cheia * Mth.lerp(1 - (1 - f) * (1 - f), de, ate) * (nasce <= 0 ? 1 : Math.min(1, 0.25f + 0.75f * t / nasce)) * (some <= 0 ? 1 : fim * (2 - fim));
	}

	/** O maior tamanho que ela vai ter. */
	float tamanhoCheio() {
		return Math.max(de, ate);
	}

	/** De 0 a 1, o quanto da vida dela já passou. */
	float vida(float parcial) {
		return Mth.clamp((idade + parcial) / vive, 0, 1);
	}

	Vec3 onde(float parcial) {
		return new Vec3(Mth.lerp(parcial, xo, x), Mth.lerp(parcial, yo, y), Mth.lerp(parcial, zo, z));
	}

	Vec3 eixo(float parcial) {
		return eixoAntes.lerp(eixo, parcial).normalize();
	}

	float rolo(float parcial) {
		return Mth.lerp(parcial, roloAntes, rolo);
	}

	int brilho() {
		return acesa ? 0xF000F0 : LevelRenderer.getLightColor(mundo, BlockPos.containing(x, y + 0.3, z));
	}

	float opaco() {
		return opaco;
	}

	/** Se, colada nos olhos de quem vê, ela taparia a tela. */
	boolean tapa() {
		return true;
	}

	final void desenha(Pincel3D b) {
		if (atraso > 0 || morta || idade == 0 && pedeLugar())
			return;
		final Vec3 p = onde(b.parcial);
		if (tapa() && p.distanceToSqr(b.olho) < 0.4 + ate * ate * 0.4) // colada nos olhos de quem vê, taparia tudo
			return;
		pinta(b, p);
	}

	/**
	 * O quanto do tamanho fica para quem está assim perto dos olhos: inteiro a três blocos, quase nada colado neles. Sem isto um
	 * pedacinho que passa rente à câmera tapa um pedaço grande da tela e, com muitos deles, a tela pisca.
	 */
	static double rente(Vec3 p, Vec3 olho) {
		return Mth.clamp((p.distanceTo(olho) - 0.6) / 2.4, 0.05, 1);
	}

	/**
	 * O tamanho dela neste quadro, para quem está ali olhando: nenhuma peça passa de um pedaço da visão, por mais perto que passe da
	 * câmera. O que mora no corpo do galeto (corrente, bastão, coroa) fica como é.
	 */
	private float naVista(Pincel3D b, Vec3 p) {
		final float t = tamanho(b.parcial);
		if (vive >= 100_000)
			return t;
		return Math.min(t * (guia == null && ate < 0.5f ? (float) rente(p, b.olho) : 1), (float) (NA_VISTA * p.distanceTo(b.olho)));
	}

	/** Metade do tamanho de uma peça, no máximo, por bloco de distância dos olhos. */
	private static final double NA_VISTA = 0.36;

	void pinta(Pincel3D b, Vec3 p) {
		final int n = modelo.quantos();
		if (b.passada == Pincel3D.Passada.BLOCO || b.passada == Pincel3D.Passada.LUZ)
			return;
		final int vez = laco > 0 ? idade / (b.calmo ? laco * 2 : laco) % n : Math.min(n - 1, (int) (vida(b.parcial) * n));
		final int q = quadroFixo >= 0 ? quadroFixo : b.calmo && laco <= 0 ? vez / 2 * 2 : vez;
		final int gasto = gasto(b.parcial);
		if (gasto >= Modelo.GASTOS)
			return;
		for (int i = 0; i < 3; i++)
			formaAgora[i] = Mth.lerp(b.parcial, formaAntes[i], forma[i]);
		b.modelo(modelo, modelo.quadro(q, gasto, grossa()), paleta, p, giro(b.parcial), naVista(b, p), formaAgora, acesa, brilho(), opaco);
	}

	/** Um filme pequeno usa cubinhos com o dobro do tamanho: assim todos os cubinhos da luta são parecidos, e ele pesa menos. */
	boolean grossa() {
		return EfeitosDosGolpes.leves() || Math.max(de, ate) < 0.72f;
	}

	/** Quanto dela já se foi (ou ainda não chegou): 0 é inteira. */
	private int gasto(float parcial) {
		final float t = idade + parcial;
		float g = 0;
		if (monta > 0 && t < monta)
			g = 1 - t / monta;
		if (desmancha > 0 && t > vive - desmancha)
			g = Math.max(g, (t - vive + desmancha) / desmancha);
		return (int) (g * Modelo.GASTOS);
	}

	private Quaternionf giro(float parcial) {
		final float r = rolo(parcial);
		return switch (vira) {
			case SOLTA -> new Quaternionf(pose).rotateAxis(r, tombo);
			case EIXO -> base(eixo(parcial), cima, reserva).rotateY(r);
			case OLHA -> {
				final Camera c = Minecraft.getInstance().gameRenderer.getMainCamera();
				yield new Quaternionf().rotationY((float) Math.toRadians(180 - c.yRot()) + 0.55f * Mth.sin((idade + parcial) * 0.16f + r));
			}
		};
	}

	/** Os três braços dela neste quadro, cada um com este comprimento: para quem se desenha sozinho. */
	Vec3[] bracos(float parcial, float t) {
		final Quaternionf g = giro(parcial);
		final Vector3f x = new Vector3f(t, 0, 0).rotate(g), y = new Vector3f(0, t, 0).rotate(g), z = new Vector3f(0, 0, t).rotate(g);
		return new Vec3[] { new Vec3(x.x, x.y, x.z), new Vec3(y.x, y.y, y.z), new Vec3(z.x, z.y, z.z) };
	}

	/** O giro em que +y do modelo aponta para lá e −x (o alto dele) fica o mais para cima que der. */
	static Quaternionf base(Vec3 y, Vec3 cima, Vec3 reserva) {
		final Vec3 alto = Math.abs(y.dot(cima)) > 0.95 ? reserva : cima;
		final Vec3 ex = alto.subtract(y.scale(alto.dot(y))).normalize().scale(-1), ez = ex.cross(y);
		return new Quaternionf().setFromNormalized(new Matrix3f(ex.toVector3f(), y.toVector3f(), ez.toVector3f()));
	}
}
