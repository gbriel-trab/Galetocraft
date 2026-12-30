package br.galetocraft.client.movimento;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import br.galetocraft.entidade.GaloEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.animation.state.ControllerState;
import software.bernie.geckolib.cache.model.BakedGeoModel;
import software.bernie.geckolib.cache.model.GeoBone;
import software.bernie.geckolib.cache.model.GeoQuad;
import software.bernie.geckolib.cache.model.GeoVertex;
import software.bernie.geckolib.cache.model.cuboid.CuboidGeoBone;
import software.bernie.geckolib.cache.model.cuboid.GeoCube;
import software.bernie.geckolib.renderer.base.BoneSnapshots;

/**
 * O que o corpo de um galeto lembra de um quadro para o outro. É isto que tira o jeito de robô:
 * <ul>
 *   <li><b>Passagem macia.</b> Quando o movimento troca (do andar para a bicada, da bicada para o tranco), o movimento novo já
 *       começa inteiro e a diferença para a última pose vista vai sumindo, sem perder o embalo que ela tinha. Nada pula, e nada
 *       fica no meio do caminho entre dois clipes, como fica quando se mistura um com o outro.</li>
 *   <li><b>A batida pesa.</b> Quem acerta para um instante no ponto do golpe; quem leva treme.</li>
 *   <li><b>Balanço.</b> Rabo, crista, barbela e panos atrasam quando ele arranca, freia, vira ou cai, porque são puxados de verdade
 *       pelo lugar em que ele está no mundo. O corpo se inclina na curva e amassa um pouco ao pousar.</li>
 * </ul>
 * Uma por galeto que está na tela. De longe, nada disto é feito.
 */
public final class Maciez {
	/** Onde ele está e como, neste quadro (o desenho só acontece depois, quando a entidade já não está à mão). */
	public record Quadro(Maciez dele, double hora, double x, double y, double z, float giro, boolean noChao, boolean lutando, boolean quieto, float tamanho) {}

	private static final float LONGE_BALANCO = 28 * 28, LONGE_TUDO = 48 * 48;
	private static final float RAD = (float) (Math.PI / 180);

	public static Maciez de(GaloEntity g) {
		if (g.noDesenho instanceof Maciez m)
			return m;
		final Maciez nova = new Maciez();
		g.noDesenho = nova;
		return nova;
	}

	// ------------------------------------------------------------------ os ossos deste modelo
	/** Nove números por osso: giro (3), lugar (3) e tamanho (3). */
	private static final int N = 9;
	private @Nullable BakedGeoModel modelo;
	private GeoBone[] ossos = {};
	private float[] vista = {}, antes = {}, crua = {}, cruaAntes = {}, falta = {}, embalo = {};
	private boolean[] macio = {};
	private Mole[] moles = {};

	private double hora = -1, horaAntes = -1;
	private ControllerState[] tocava = {};
	private double[] tocavaEm = {};
	private boolean passando, novo;
	private float meiaVida = 0.08f;
	private double presoAte = -1, tremeAte = -1;
	private float tremeForte;
	private boolean estavaPreso;

	private void conhecer(BakedGeoModel m) {
		if (m == this.modelo)
			return;
		this.modelo = m;
		final List<GeoBone> l = new ArrayList<>();
		for (GeoBone o : m.topLevelBones())
			juntar(o, l);
		this.ossos = l.toArray(new GeoBone[0]);
		final int n = this.ossos.length * N;
		this.vista = new float[n];
		this.antes = new float[n];
		this.crua = new float[n];
		this.cruaAntes = new float[n];
		this.falta = new float[n];
		this.embalo = new float[n];
		this.macio = new boolean[this.ossos.length];
		this.moles = Mole.de(this.ossos);
		this.hora = -1;
	}

	private static void juntar(GeoBone o, List<GeoBone> l) {
		if (o.name().contains("_lod"))
			return;
		l.add(o);
		for (GeoBone f : o.children())
			juntar(f, l);
	}

	// ------------------------------------------------------------------ a batida
	/** Acertou: ele fica no ponto do golpe por este tempo, em ticks. */
	public void segurar(double agora, float ticks) {
		this.presoAte = Math.max(this.presoAte, agora + ticks);
	}

	/** Levou: treme por este tempo, com esta força (blocos para cada lado). */
	public void tremer(double agora, float ticks, float forca) {
		this.tremeAte = Math.max(this.tremeAte, agora + ticks);
		this.tremeForte = forca;
	}

	// ------------------------------------------------------------------ virar o corpo
	private double giroHora = -1;
	private float giroVisto, giroVel;

	/**
	 * Para onde o corpo dele está virado na tela. No jogo um bicho vira de costas em dois tiques; aqui o corpo vai atrás, sem estalo, e a
	 * cabeça, que já olha para lá, chega primeiro.
	 */
	public float virar(double agora, float giro) {
		final float dt = (float) ((agora - this.giroHora) / 20);
		if (this.giroHora < 0 || dt < 0 || dt > 0.4f) {
			this.giroVisto = giro;
			this.giroVel = 0;
		} else if (dt > 0) {
			// mola que não passa do ponto, com um teto de pressa: meia-volta leva perto de um terço de segundo
			final float falta = volta(this.giroVisto - giro), y = 2 * 0.6931472f / 0.055f, e = (float) Math.exp(-y * dt), j = this.giroVel + falta * y;
			final float anda = Math.clamp(e * (falta + j * dt) - falta, -620 * dt, 620 * dt);
			this.giroVel = Math.clamp(e * (this.giroVel - j * y * dt), -620, 620);
			this.giroVisto = giro + volta(falta + anda);
		}
		this.giroHora = agora;
		return this.giroVisto;
	}

	/** Este ângulo pelo caminho mais curto, de -180 a 180. */
	public static float volta(float graus) {
		final float g = graus % 360;
		return g > 180 ? g - 360 : g < -180 ? g + 360 : g;
	}

	// ------------------------------------------------------------------ a pose deste quadro
	/** Amacia a pose que os clipes deram. Chamar antes de somar qualquer outra coisa nos ossos. */
	public void passar(BakedGeoModel m, Quadro q, double longe, ControllerState[] toca, BoneSnapshots fotos) {
		conhecer(m);
		if (longe > LONGE_TUDO) {
			this.hora = -1;
			return;
		}
		ler(this.crua);
		final double t = q.hora();
		final float dt = (float) ((t - this.hora) / 20);
		if (this.hora < 0 || dt < 0 || dt > 0.4f) {      // acabou de aparecer
			System.arraycopy(this.crua, 0, this.vista, 0, this.vista.length);
			System.arraycopy(this.crua, 0, this.antes, 0, this.antes.length);
			System.arraycopy(this.crua, 0, this.cruaAntes, 0, this.crua.length);
			this.passando = false;
			this.hora = this.horaAntes = t;
			lembrar(toca);
			return;
		}
		if (dt == 0) {                                     // o mesmo quadro outra vez (sombra, reflexo)
			if (this.passando || this.estavaPreso)
				escrever(this.vista, fotos);
			return;
		}
		final boolean preso = t < this.presoAte;
		if (preso) {                                       // o tempo dele parou; o clipe segue contando por baixo
			this.estavaPreso = true;
			System.arraycopy(this.vista, 0, this.antes, 0, this.antes.length);
			System.arraycopy(this.crua, 0, this.cruaAntes, 0, this.crua.length);
			escrever(this.vista, fotos);
			this.horaAntes = this.hora;
			this.hora = t;
			lembrar(toca);
			return;
		}
		final String entrou = this.estavaPreso ? "batida" : mudou(toca, dt);
		if (entrou != null)
			comecar(entrou, dt);
		else if (this.novo)
			acertarOEmbalo(dt);
		else if (this.passando)
			sumir(dt);
		this.estavaPreso = false;
		System.arraycopy(this.vista, 0, this.antes, 0, this.antes.length);
		System.arraycopy(this.crua, 0, this.vista, 0, this.crua.length);
		if (this.passando) {
			somar();
			escrever(this.vista, fotos);
		}
		System.arraycopy(this.crua, 0, this.cruaAntes, 0, this.crua.length);
		this.horaAntes = this.hora;
		this.hora = t;
		lembrar(toca);
	}

	private void lembrar(ControllerState[] toca) {
		this.tocava = toca;
		if (this.tocavaEm.length != toca.length)
			this.tocavaEm = new double[toca.length];
		for (int i = 0; i < toca.length; i++)
			this.tocavaEm[i] = toca[i].animationPoint().animTime();
	}

	/** O nome do clipe que entrou (ou recomeçou, ou deu um pulo no tempo) neste quadro; null = tudo segue igual. */
	private @Nullable String mudou(ControllerState[] toca, float dt) {
		String quem = null;
		boolean igual = true;
		int j = 0;
		for (int i = 0; i < toca.length; i++) {
			final var p = toca[i].animationPoint();
			if (pisca(p.animation().name()))
				continue;
			while (j < this.tocava.length && pisca(this.tocava[j].animationPoint().animation().name()))
				j++;
			if (j >= this.tocava.length || this.tocava[j].animationPoint().animation() != p.animation()) {
				igual = false;
				quem = p.animation().name();
			} else {
				final double foi = this.tocavaEm[j], anda = p.animTime() - foi, volta = p.animation().length();
				final boolean fechou = anda < 0 && anda + volta >= 0 && anda + volta < dt * 3 + 0.25;
				// logo depois de entrar, qualquer acerto do relógio (a dança) conta como pulo: a passagem recomeça dali
				if (!fechou && (anda < -0.05 || anda > dt * 3 + (this.novo ? 0.04 : 0.25))) {
					igual = false;
					quem = p.animation().name();
				}
			}
			j++;
		}
		while (j < this.tocava.length && pisca(this.tocava[j].animationPoint().animation().name()))
			j++;
		if (igual && j >= this.tocava.length)
			return null;
		return quem == null ? "" : quem;
	}

	private static boolean pisca(String nome) {
		return nome.endsWith(".piscar");
	}

	/** Em quanto tempo metade da diferença some, em segundos: tranco e esquiva são secos; deitar e levantar, devagar. */
	private static float meiaVidaDe(String clipe) {
		final String c = clipe.substring(clipe.lastIndexOf('.') + 1);
		return switch (c) {
			case "dor", "dor_forte", "dor_somado", "batida" -> 0.025f;
			case "esquiva", "desmaio", "ataque" -> 0.04f;
			case "dormir", "deitado", "bocejar" -> 0.16f;
			case "idle", "solo", "dancar", "dancar_par", "voo", "esvoacar" -> 0.1f;
			default -> c.startsWith("golpe_") || c.startsWith("apoio_") ? 0.06f : 0.08f;
		};
	}

	/** Entrou outro movimento: guarda quanto a pose nova difere da que ele teria se seguisse no embalo. */
	private void comecar(String clipe, float dt) {
		this.meiaVida = meiaVidaDe(clipe);
		this.passando = this.novo = true;
		final float passo = Math.max(0.001f, (float) ((this.hora - this.horaAntes) / 20));
		for (int i = 0; i < this.ossos.length; i++) {
			final int k = i * N;
			girou(this.antes, this.vista, k, V);
			final float freia = Math.min(1, 14 / Math.max(14, V.length() / passo));  // embalo de no máximo 14 rad/s
			for (int c = 0; c < 3; c++)
				this.embalo[k + c] = V.get(c) / passo * freia;
			for (int c = 3; c < N; c++)
				this.embalo[k + c] = (this.vista[k + c] - this.antes[k + c]) / passo;
			// onde ele estaria agora, se nada tivesse mudado, menos onde o clipe novo o põe
			quat(this.vista, k, A).premul(giro(this.embalo[k] * dt, this.embalo[k + 1] * dt, this.embalo[k + 2] * dt, B));
			A.mul(quat(this.crua, k, B).conjugate(), C);
			rotacao(C, V);
			boolean tem = V.lengthSquared() > 1e-5f;
			for (int c = 0; c < 3; c++)
				this.falta[k + c] = V.get(c);
			for (int c = 3; c < N; c++) {
				this.falta[k + c] = this.vista[k + c] + this.embalo[k + c] * dt - this.crua[k + c];
				tem |= Math.abs(this.falta[k + c]) > (c < 6 ? 0.02f : 0.004f);
			}
			this.macio[i] = tem || V.lengthSquared() > 1e-7f;
		}
	}

	/** Já dá para saber em que embalo o movimento novo vem: o que some é só a diferença entre os dois. */
	private void acertarOEmbalo(float dt) {
		this.novo = false;
		for (int i = 0; i < this.ossos.length; i++) {
			if (!this.macio[i])
				continue;
			final int k = i * N;
			girou(this.cruaAntes, this.crua, k, V);
			for (int c = 0; c < 3; c++)
				this.embalo[k + c] -= V.get(c) / dt;
			for (int c = 3; c < N; c++)
				this.embalo[k + c] -= (this.crua[k + c] - this.cruaAntes[k + c]) / dt;
		}
		sumir(dt);
	}

	/** A diferença volta a zero como uma mola que não passa do ponto. */
	private void sumir(float dt) {
		final float y = 2 * 0.6931472f / this.meiaVida, e = (float) Math.exp(-y * dt);
		boolean algum = false;
		for (int i = 0; i < this.ossos.length; i++) {
			if (!this.macio[i])
				continue;
			final int k = i * N;
			float resto = 0;
			for (int c = 0; c < N; c++) {
				final float j = this.embalo[k + c] + this.falta[k + c] * y;
				this.falta[k + c] = e * (this.falta[k + c] + j * dt);
				this.embalo[k + c] = e * (this.embalo[k + c] - j * y * dt);
				resto = Math.max(resto, (Math.abs(this.falta[k + c]) + Math.abs(this.embalo[k + c]) * 0.03f) * (c < 3 ? 1 : c < 6 ? 0.1f : 0.5f));
			}
			this.macio[i] = resto > 0.002f;
			algum |= this.macio[i];
		}
		this.passando = algum;
	}

	private void somar() {
		for (int i = 0; i < this.ossos.length; i++) {
			if (!this.macio[i])
				continue;
			final int k = i * N;
			giro(this.falta[k], this.falta[k + 1], this.falta[k + 2], A).mul(quat(this.crua, k, B));
			guardar(A, this.vista, k);
			for (int c = 3; c < 6; c++)
				this.vista[k + c] = this.crua[k + c] + this.falta[k + c];
			for (int c = 6; c < N; c++)
				this.vista[k + c] = Math.max(0, this.crua[k + c] + this.falta[k + c]);
		}
	}

	private void ler(float[] em) {
		for (int i = 0; i < this.ossos.length; i++) {
			final GeoBone o = this.ossos[i];
			final BoneSnapshot f = o.frameSnapshot;
			final int k = i * N;
			em[k] = o.baseRotX() + (f == null ? 0 : f.getRotX());
			em[k + 1] = o.baseRotY() + (f == null ? 0 : f.getRotY());
			em[k + 2] = o.baseRotZ() + (f == null ? 0 : f.getRotZ());
			em[k + 3] = f == null ? 0 : f.getTranslateX();
			em[k + 4] = f == null ? 0 : f.getTranslateY();
			em[k + 5] = f == null ? 0 : f.getTranslateZ();
			em[k + 6] = f == null ? 1 : f.getScaleX();
			em[k + 7] = f == null ? 1 : f.getScaleY();
			em[k + 8] = f == null ? 1 : f.getScaleZ();
		}
	}

	private void escrever(float[] de, BoneSnapshots fotos) {
		final boolean todos = this.estavaPreso;
		for (int i = 0; i < this.ossos.length; i++) {
			if (!todos && !this.macio[i])
				continue;
			final GeoBone o = this.ossos[i];
			final int k = i * N;
			fotos.get(o.name()).ifPresent(f -> f
					.setRotation(de[k] - o.baseRotX(), de[k + 1] - o.baseRotY(), de[k + 2] - o.baseRotZ())
					.setTranslation(de[k + 3], de[k + 4], de[k + 5])
					.setScale(de[k + 6], de[k + 7], de[k + 8]));
		}
	}

	// ------------------------------------------------------------------ balanço, curva e pouso
	private double hb = -1, ultimoX, ultimoY, ultimoZ;
	private float ultimoGiro, velFrente, velCima, curva, pende, pendeVel, tomba, tombaVel, amassa, amassaVel, velGiro;
	private boolean estavaNoChao = true;
	private float quedaMaior;

	/** Soma nos ossos o que o caminho dele no mundo faz: chamar depois de {@link #passar} e do olhar. */
	public void balancar(BakedGeoModel m, Quadro q, double longe, BoneSnapshots fotos) {
		conhecer(m);
		if (this.ossos.length == 0)
			return;
		final GeoBone raiz = this.ossos[0];
		if (q.hora() < this.tremeAte) {
			final float some = (float) Math.min(1, (this.tremeAte - q.hora()) / 3), lado = this.tremeForte * some * 16 / Math.max(0.01f, q.tamanho());
			fotos.ifPresent(raiz.name(), f -> f.setTranslateX(f.getTranslateX() + lado * (float) Math.sin(q.hora() * 4.4)));
		}
		if (longe > LONGE_BALANCO || q.quieto()) {
			this.hb = -1;
			return;
		}
		final float dt = (float) ((q.hora() - this.hb) / 20);
		final boolean comeca = this.hb < 0 || dt < 0 || dt > 0.3f || distancia(q) > 4;
		if (comeca || dt > 0)
			simular(q, dt, comeca);
		for (Mole p : this.moles)
			p.somar(fotos);
		if (Math.abs(this.pende) + Math.abs(this.tomba) > 0.002f || Math.abs(this.amassa) > 0.002f)
			fotos.ifPresent(raiz.name(), f -> {
				f.setRotZ(f.getRotZ() + this.pende);
				f.setRotX(f.getRotX() + this.tomba);
				final float a = this.amassa;
				f.setScale(f.getScaleX() * (1 + a * 0.5f), f.getScaleY() * (1 - a), f.getScaleZ() * (1 + a * 0.5f));
			});
	}

	private double distancia(Quadro q) {
		final double dx = q.x() - this.ultimoX, dy = q.y() - this.ultimoY, dz = q.z() - this.ultimoZ;
		return dx * dx + dy * dy + dz * dz;
	}

	private void simular(Quadro q, float dt, boolean comeca) {
		final float giro = q.giro() * RAD, c = (float) Math.cos(giro), s = (float) Math.sin(giro);
		if (comeca) {
			this.velFrente = this.velCima = this.curva = this.velGiro = this.pende = this.pendeVel = this.tomba = this.tombaVel = this.amassa = this.amassaVel = this.quedaMaior = 0;
		} else {
			final float vx = (float) (q.x() - this.ultimoX) / dt, vy = (float) (q.y() - this.ultimoY) / dt, vz = (float) (q.z() - this.ultimoZ) / dt;
			final float frente = -vx * (float) Math.sin(giro) + vz * (float) Math.cos(giro), antesFrente = this.velFrente;
			final float junto = 1 - (float) Math.exp(-dt / 0.07f);           // o jogo anda aos pulinhos de 1/20 s: a velocidade é a média deles
			this.velFrente += (frente - this.velFrente) * junto;
			this.velCima += (vy - this.velCima) * junto;
			this.velGiro += (volta(q.giro() - this.ultimoGiro) * RAD / dt - this.velGiro) * junto;
			final float acelera = Math.clamp((this.velFrente - antesFrente) / dt, -30, 30);
			// na curva, o corpo deita para dentro; na arrancada, para a frente; na freada, para trás. Na Rinha quem manda é o gesto
			final float solto = q.lutando() ? 0 : 1;
			final float querPende = solto * Math.clamp(-this.velGiro * Math.abs(this.velFrente) * 0.035f, -13 * RAD, 13 * RAD);
			final float querTomba = solto * Math.clamp(-acelera * 0.011f, -8 * RAD, 7 * RAD);
			this.pendeVel += (150 * (querPende - this.pende) - 19 * this.pendeVel) * dt;
			this.pende = Math.clamp(this.pende + this.pendeVel * dt, -14 * RAD, 14 * RAD);
			this.tombaVel += (150 * (querTomba - this.tomba) - 19 * this.tombaVel) * dt;
			this.tomba = Math.clamp(this.tomba + this.tombaVel * dt, -9 * RAD, 9 * RAD);
			if (!q.noChao())
				this.quedaMaior = Math.max(this.quedaMaior, -this.velCima);
			else if (!this.estavaNoChao && this.quedaMaior > 3 && !q.lutando())
				this.amassaVel = Math.min(5.5f, this.quedaMaior * 0.42f);
			if (q.noChao())
				this.quedaMaior = 0;
			this.amassaVel += (-420 * this.amassa - 17 * this.amassaVel) * dt;
			this.amassa = Math.clamp(this.amassa + this.amassaVel * dt, -0.12f, 0.2f);
		}
		this.estavaNoChao = q.noChao();
		// para o lado do modelo: o desenho gira 180° − giro em volta do eixo de pé
		final Quaternionf mundo = new Quaternionf().rotationY((float) Math.PI - giro);
		for (Mole p : this.moles)
			p.simular(q, mundo, comeca ? 0 : dt, comeca);
		this.ultimoX = q.x();
		this.ultimoY = q.y();
		this.ultimoZ = q.z();
		this.ultimoGiro = q.giro();
		this.hb = q.hora();
	}

	/** Uma peça que balança: uma bolinha presa por mola na ponta dela, solta no mundo. */
	private static final class Mole {
		private record Tipo(Pattern nome, float vezes, float freio, float limite, float peso) {}

		/** Quantas vezes por segundo balança, o freio, até quantos graus e quanto do puxão ela sente. */
		private static final List<Tipo> TIPOS = List.of(
				new Tipo(Pattern.compile("cauda(_0?1)?"), 2.6f, 0.34f, 26, 1),
				new Tipo(Pattern.compile("crista|topete|penacho"), 3.6f, 0.26f, 18, 0.8f),
				new Tipo(Pattern.compile("barbelas?"), 2.8f, 0.2f, 38, 1.2f),
				new Tipo(Pattern.compile("manto_(d|e|costas)|seda_[de]|aba_[de]|saiote_[de]|tabardo|faixa|lenco|laco|veu|fita_[de]"), 2.4f, 0.26f, 26, 1),
				new Tipo(Pattern.compile("borla_[de]|talisma_[de]|cordao_[de]|pendente_[de]|lampiao[de]?(_brilho)?"), 2f, 0.16f, 40, 1.2f));

		/** O vento de quem corre: quanto ele empurra as peças para trás. */
		private static final float AR = 3;

		private final GeoBone osso;
		private final GeoBone[] acima;
		private final Tipo tipo;
		/** Do pino até o meio da peça e do chão até lá, de pé e parado, em blocos do modelo. */
		private final Vector3f aponta, onde;
		private final float braco;
		private double bx, by, bz, px, py, pz;
		private float vx, vy, vz;
		private final Vector3f vira = new Vector3f();

		private Mole(GeoBone osso, Tipo tipo, Vector3f aponta) {
			this.osso = osso;
			this.tipo = tipo;
			this.braco = Math.max(0.12f, aponta.length());
			final List<GeoBone> l = new ArrayList<>();
			for (GeoBone o = osso.parent(); o != null; o = o.parent())
				l.add(o);
			this.acima = l.reversed().toArray(new GeoBone[0]);
			final Quaternionf montado = new Quaternionf();
			for (GeoBone o : this.acima)
				montado.mul(new Quaternionf().rotationZYX(o.baseRotZ(), o.baseRotY(), o.baseRotX()));
			this.aponta = aponta.rotate(montado);
			this.onde = new Vector3f(osso.pivotX() / 16, osso.pivotY() / 16, osso.pivotZ() / 16).add(this.aponta);
		}

		static Mole[] de(GeoBone[] ossos) {
			final List<Mole> l = new ArrayList<>();
			for (GeoBone o : ossos)
				for (Tipo t : TIPOS)
					if (t.nome().matcher(o.name()).matches()) {
						final float[] s = new float[4];
						meio(o, s);
						if (s[3] > 0)
							l.add(new Mole(o, t, new Vector3f(s[0] / s[3] - o.pivotX() / 16, s[1] / s[3] - o.pivotY() / 16, s[2] / s[3] - o.pivotZ() / 16)));
						break;
					}
			return l.toArray(new Mole[0]);
		}

		private static void meio(GeoBone o, float[] s) {
			if (o instanceof CuboidGeoBone cubos)
				for (GeoCube c : cubos.cubes)
					if (c.quads() != null)
						for (GeoQuad f : c.quads())
							if (f != null)
								for (GeoVertex v : f.vertices()) {
									s[0] += v.posX();
									s[1] += v.posY();
									s[2] += v.posZ();
									s[3]++;
								}
			for (GeoBone f : o.children())
				meio(f, s);
		}

		private static Quaternionf doOsso(GeoBone o, Quaternionf q) {
			final BoneSnapshot f = o.frameSnapshot;
			return q.rotationZYX(o.baseRotZ() + (f == null ? 0 : f.getRotZ()), o.baseRotY() + (f == null ? 0 : f.getRotY()), o.baseRotX() + (f == null ? 0 : f.getRotX()));
		}

		void simular(Quadro q, Quaternionf mundo, float dt, boolean comeca) {
			// só o caminho dele no mundo puxa a bolinha: o balanço dos gestos já vem no clipe
			final Vector3f ponta = new Vector3f(this.onde).mul(q.tamanho()).rotate(mundo);
			final double x = q.x() + ponta.x, y = q.y() + ponta.y, z = q.z() + ponta.z;
			if (comeca) {
				this.bx = this.px = x;
				this.by = this.py = y;
				this.bz = this.pz = z;
				this.vx = this.vy = this.vz = 0;
				this.vira.zero();
				return;
			}
			final float w = (float) (2 * Math.PI * this.tipo.vezes()), k = w * w, freio = 2 * this.tipo.freio() * w;
			final int passos = Math.max(1, (int) Math.ceil(dt / 0.008f));
			final float h = dt / passos;
			// o ponto anda reto de onde estava até onde está; a bolinha vai atrás
			final float ux = (float) (x - this.px) / dt, uy = (float) (y - this.py) / dt, uz = (float) (z - this.pz) / dt;
			for (int i = 1; i <= passos; i++) {
				final float g = i / (float) passos;
				this.vx += (k * (float) (this.px + (x - this.px) * g - this.bx) + freio * (ux - this.vx) - AR * this.vx) * h;
				this.vy += (k * (float) (this.py + (y - this.py) * g - this.by) + freio * (uy - this.vy) - AR * this.vy) * h;
				this.vz += (k * (float) (this.pz + (z - this.pz) * g - this.bz) + freio * (uz - this.vz) - AR * this.vz) * h;
				this.bx += this.vx * h;
				this.by += this.vy * h;
				this.bz += this.vz * h;
			}
			this.px = x;
			this.py = y;
			this.pz = z;
			// a peça aponta para a bolinha: gira o quanto ela saiu do lugar, medido no comprimento da peça
			final Vector3f saiu = new Vector3f((float) (this.bx - x), (float) (this.by - y), (float) (this.bz - z)).rotate(mundo.conjugate(new Quaternionf())).div(q.tamanho());
			this.aponta.cross(saiu, this.vira).div(this.braco * this.braco);
			final float ang = this.vira.length(), lim = this.tipo.limite() * RAD;
			if (ang > 1e-4f) {
				final Quaternionf pai = new Quaternionf(), um = new Quaternionf();
				for (GeoBone o : this.acima)
					pai.mul(doOsso(o, um));
				this.vira.mul(lim * (float) Math.tanh(ang * this.tipo.peso() / lim) / ang).rotate(pai.conjugate());
			}
		}

		void somar(BoneSnapshots fotos) {
			if (this.vira.lengthSquared() < 1e-6f)
				return;
			fotos.ifPresent(this.osso.name(), f -> {
				final Quaternionf q = giro(this.vira.x, this.vira.y, this.vira.z, new Quaternionf()).mul(doOsso(this.osso, new Quaternionf()));
				final Vector3f e = q.getEulerAnglesZYX(new Vector3f());
				f.setRotation(e.x - this.osso.baseRotX(), e.y - this.osso.baseRotY(), e.z - this.osso.baseRotZ());
			});
		}
	}

	// ------------------------------------------------------------------ contas de giro
	private static final Quaternionf A = new Quaternionf(), B = new Quaternionf(), C = new Quaternionf();
	private static final Vector3f V = new Vector3f();

	private static Quaternionf quat(float[] p, int k, Quaternionf q) {
		return q.rotationZYX(p[k + 2], p[k + 1], p[k]);
	}

	/** O giro em volta deste eixo, do tamanho dele em radianos. */
	static Quaternionf giro(float x, float y, float z, Quaternionf q) {
		final float a = (float) Math.sqrt(x * x + y * y + z * z);
		if (a < 1e-6f)
			return q.identity();
		final float s = (float) Math.sin(a / 2) / a;
		return q.set(x * s, y * s, z * s, (float) Math.cos(a / 2));
	}

	/** O contrário de {@link #giro}: sempre pelo caminho mais curto. */
	static Vector3f rotacao(Quaternionf q, Vector3f v) {
		final float sinal = q.w < 0 ? -1 : 1, s = (float) Math.sqrt(q.x * q.x + q.y * q.y + q.z * q.z);
		if (s < 1e-6f)
			return v.zero();
		final float a = 2 * (float) Math.atan2(s, q.w * sinal) * sinal / s;
		return v.set(q.x * a, q.y * a, q.z * a);
	}

	/** Quanto o osso girou da pose {@code de} para a pose {@code para}. */
	private static void girou(float[] de, float[] para, int k, Vector3f v) {
		quat(para, k, A).mul(quat(de, k, B).conjugate(), C);
		rotacao(C, v);
	}

	private static void guardar(Quaternionf q, float[] p, int k) {
		final Vector3f e = q.getEulerAnglesZYX(new Vector3f());
		p[k] = e.x;
		p[k + 1] = e.y;
		p[k + 2] = e.z;
	}

	/** Só para as provas. */
	public double[] testeCaminho() {
		return new double[] { this.pende, this.tomba, this.amassa, Arrays.stream(this.moles).mapToDouble(p -> p.vira.length()).max().orElse(0), this.passando ? 1 : 0 };
	}
}
