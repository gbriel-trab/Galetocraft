package br.galetocraft.client.golpe;

import java.util.IdentityHashMap;
import java.util.Map;

import br.galetocraft.dados.Animacoes;
import br.galetocraft.efeito.Miudos;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mundo.PenaDourada;
import br.galetocraft.rinha.ParticulasRinha;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * As coisas miúdas fora dos golpes ({@link Miudos}), as penas que voam e as estrelas de quem caiu: o jogo pede uma partícula e aqui
 * nasce uma {@link Peca} 3D no lugar dela.
 */
public final class Soltas {
	private static final Vec3 CIMA = new Vec3(0, 1, 0);
	/** Mais devagar que isto (blocos por tick), a pena dourada está caindo, não voando. */
	private static final double VOANDO = 0.12;
	private static final String[] CORES_DA_NOTA = { "ouro", "planta", "agua", "cristal", "rosa" };

	/** A paleta de cada elemento, na ordem de {@code Elemento}. */
	private static final String[] DO_ELEMENTO = { "fogo", "agua", "planta", "terra", "ar", "eletrico", "gelo", "escuridao", "neutro" };

	@FunctionalInterface
	private interface Nasce {
		Peca nasce(ClientLevel mundo, Vec3 onde, Vec3 anda, RandomSource s);
	}

	private static final float[] INTEIRA = { 1, 1, 1 };

	private Soltas() {}

	public static void registrar() {
		miudo(Miudos.NUVEM, (m, p, v, s) -> {
			final double t = 0.06 + s.nextDouble() * 0.04;
			return new Peca(m, "fumaca", "neutro", p).tam(t, t * 2.1).vive(11 + s.nextInt(9)).anda(v.add(0, 0.012, 0)).peso(-0.03, 0.9).beiras(1, 7).tomba(eixo(s), s.nextDouble() * 6, 0.07)
					.quadro(s.nextInt(3)).apagada();
		});
		miudo(Miudos.FUMACA, (m, p, v, s) -> {
			final double t = 0.08 + s.nextDouble() * 0.06;
			return new Peca(m, "fumaca", "cinza", p).tam(t, t * 2.4).vive(26 + s.nextInt(16)).anda(v.add(0, 0.03, 0)).peso(-0.02, 0.96).beiras(2, 12).tomba(eixo(s), s.nextDouble() * 6, 0.05)
					.quadro(s.nextInt(3)).apagada();
		});
		miudo(Miudos.CORACAO, (m, p, v, s) -> new Peca(m, "coracao", "rosa", p).tam(0.13 + s.nextDouble() * 0.04).vive(20 + s.nextInt(8)).anda(v.add(0, 0.045, 0)).peso(0, 0.94).beiras(4, 6)
				.olha().rolo(s.nextDouble() * 6, 0));
		miudo(Miudos.BRILHO, (m, p, v, s) -> new Peca(m, "estrelinha", "planta", p).tam(0.09 + s.nextDouble() * 0.05, 0.05).vive(16 + s.nextInt(12)).anda(v.add(0, 0.02, 0)).peso(0, 0.95).beiras(3, 6)
				.tomba(eixo(s), s.nextDouble() * 6, 0.12));
		miudo(Miudos.ESTRELINHA, (m, p, v, s) -> new Peca(m, "estrelinha", s.nextInt(4) == 0 ? "neutro" : "ouro", p).tam(0.1 + s.nextDouble() * 0.05, 0.05).vive(20 + s.nextInt(14)).anda(v)
				.peso(0.16, 0.92).beiras(2, 8).tomba(eixo(s), s.nextDouble() * 6, 0.18));
		miudo(Miudos.NOTA, (m, p, v, s) -> new Peca(m, "nota", CORES_DA_NOTA[(int) (Mth.frac(Math.abs(v.x)) * CORES_DA_NOTA.length)], p).tam(0.17).vive(18 + s.nextInt(8))
				.anda(new Vec3((s.nextDouble() - 0.5) * 0.02, 0.06, (s.nextDouble() - 0.5) * 0.02)).peso(0, 0.95).beiras(3, 6).olha().rolo(s.nextDouble() * 6, 0));
		miudo(Miudos.CHAMA, (m, p, v, s) -> new Peca(m, "labareda", "fogo", p).tam(0.12 + s.nextDouble() * 0.05, 0.03).vive(12 + s.nextInt(10)).anda(v.add(0, 0.012, 0)).peso(-0.04, 0.93).beiras(2, 5)
				.eixo(CIMA).rolo(s.nextDouble() * 6, 0.1).laco(2));
		miudo(Miudos.FAISCA, (m, p, v, s) -> new Peca(m, "faisca", "eletrico", p).tam(0.1 + s.nextDouble() * 0.05, 0.04).vive(7 + s.nextInt(6)).anda(v).peso(0.1, 0.9).beiras(1, 3)
				.tomba(eixo(s), s.nextDouble() * 6, 0.3).laco(2));
		miudo(Miudos.GOTA, (m, p, v, s) -> {
			final Vec3 pula = new Vec3(v.x * 0.5 + (s.nextDouble() - 0.5) * 0.08, 0.12 + s.nextDouble() * 0.12, v.z * 0.5 + (s.nextDouble() - 0.5) * 0.08);
			return new Peca(m, "gota", "agua", p).tam(0.07 + s.nextDouble() * 0.04, 0.04).vive(14 + s.nextInt(8)).anda(pula).peso(0.8, 0.97).beiras(1, 4).eixo(CIMA).rolo(s.nextDouble() * 6, 0).solida();
		});
		miudo(Miudos.PINGO, (m, p, v, s) -> new Peca(m, "gota", "agua", p).tam(0.07 + s.nextDouble() * 0.03, 0.05).vive(12 + s.nextInt(6)).anda(v).peso(0.5, 0.96).beiras(1, 3).eixo(CIMA)
				.rolo(s.nextDouble() * 6, 0).solida());
		miudo(Miudos.BRASA, (m, p, v, s) -> new Peca(m, "brasa", "magma", p).tam(0.05 + s.nextDouble() * 0.05, 0.03).vive(22 + s.nextInt(14))
				.anda(new Vec3((s.nextDouble() - 0.5) * 0.16, 0.16 + s.nextDouble() * 0.2, (s.nextDouble() - 0.5) * 0.16)).peso(0.7, 0.98).beiras(1, 8).tomba(eixo(s), s.nextDouble() * 6, 0.25).solida());
		miudo(Miudos.RAIVA, (m, p, v, s) -> new Peca(m, "fumaca", "fogo", p).tam(0.09, 0.17).vive(14 + s.nextInt(6)).anda(v.add((s.nextDouble() - 0.5) * 0.03, 0.05, (s.nextDouble() - 0.5) * 0.03)).peso(0, 0.92)
				.beiras(2, 6).tomba(eixo(s), s.nextDouble() * 6, 0.1).quadro(s.nextInt(3)));
		miudo(Miudos.PURPURINA, (m, p, v, s) -> {
			final String cor = s.nextInt(5) == 0 ? "ouro" : DO_ELEMENTO[Mth.clamp((int) v.x, 0, DO_ELEMENTO.length - 1)];
			return new Peca(m, s.nextInt(3) == 0 ? "estrelinha" : "areia", cor, p).tam(0.06 + s.nextDouble() * 0.05, 0.02).vive(34 + s.nextInt(26))
					.anda(new Vec3((s.nextDouble() - 0.5) * 0.02, 0.02 + s.nextDouble() * 0.02, (s.nextDouble() - 0.5) * 0.02)).peso(0.025, 0.95).beiras(3, 12).tomba(eixo(s), s.nextDouble() * 6, 0.16).solida();
		});
		final ParticleFactoryRegistry fabricas = ParticleFactoryRegistry.getInstance();
		fabricas.register(ParticulasRinha.tipoPena(), (tipo, mundo, x, y, z, vx, vy, vz, s) -> {
			final int rgb = ARGB.colorFromFloat(1, tipo.getRed(), tipo.getGreen(), tipo.getBlue()) & 0xFFFFFF;
			EfeitosDosGolpes.solta(new Peca(mundo, "pena", "neutro", new Vec3(x, y, z)).cores(tons(rgb)).apagada().tam(0.13 + s.nextDouble() * 0.06).vive(36 + s.nextInt(18)).beiras(1, 8)
					.guia(new Caindo(new Vec3(vx, vy, vz), 0.0064, 0.88, s)));
			return null;
		});
		fabricas.register(PenaDourada.TIPO, (tipo, mundo, x, y, z, vx, vy, vz, s) -> {
			final Vec3 v = new Vec3(vx, vy, vz);
			final Peca p = new Dourada(mundo, new Vec3(x, y, z)).tam(0.16 + s.nextDouble() * 0.05);
			EfeitosDosGolpes.solta(v.length() > VOANDO ? p.vive(32 + s.nextInt(8)).beiras(4, 9).guia(new Voando(v, s)) : p.vive(50 + s.nextInt(20)).beiras(4, 9).guia(new Caindo(v, 0.0048, 0.9, s)));
			return null;
		});
		fabricas.register(ParticulasRinha.ESTRELA_TONTA, (tipo, mundo, x, y, z, galeto, volta, nada, s) -> {
			if (mundo.getEntity((int) galeto) instanceof GaloEntity g)
				EfeitosDosGolpes.solta(new Peca(mundo, "estrelinha", "ouro", g.position()).vive(20 * 600).beiras(0, 0).tomba(new Vec3(0.2, 1, 0.1), volta * 6, 0.16).guia(new Tonta(g, volta)));
			return null;
		});
	}

	private static void miudo(SimpleParticleType tipo, Nasce como) {
		ParticleFactoryRegistry.getInstance().register(tipo, (t, mundo, x, y, z, vx, vy, vz, s) -> {
			EfeitosDosGolpes.solta(como.nasce(mundo, new Vec3(x, y, z), new Vec3(vx, vy, vz), s));
			return null;
		});
	}

	private static Vec3 eixo(RandomSource s) {
		return new Vec3(s.nextDouble() - 0.5, s.nextDouble() + 0.2, s.nextDouble() - 0.5);
	}

	/** Os cinco tons de uma cor só: da sombra ao brilho. */
	static int[] tons(int rgb) {
		return new int[] { mistura(rgb, 0, 0.55f), mistura(rgb, 0, 0.3f), rgb, mistura(rgb, 0xFFFFFF, 0.3f), mistura(rgb, 0xFFFFFF, 0.65f) };
	}

	static int mistura(int a, int b, float quanto) {
		return Mth.lerpInt(quanto, a >> 16 & 255, b >> 16 & 255) << 16 | Mth.lerpInt(quanto, a >> 8 & 255, b >> 8 & 255) << 8 | Mth.lerpInt(quanto, a & 255, b & 255);
	}

	// ------------------------------------------------------------------ como se movem

	private static final class Dourada extends Peca {
		Dourada(ClientLevel mundo, Vec3 p) {
			super(mundo, "pena", "ouro", p);
		}
	}

	/** Uma pena solta: sobe um pouco com o impulso, desce balançando deitada no ar e pousa no chão. */
	private static final class Caindo implements Peca.Guia {
		private Vec3 anda;
		private final double cai, atrito, fase;
		private boolean chao;

		Caindo(Vec3 anda, double cai, double atrito, RandomSource s) {
			this.anda = anda;
			this.cai = cai;
			this.atrito = atrito;
			this.fase = s.nextDouble() * Math.PI * 2;
		}

		@Override
		public void anda(Peca p, int idade) {
			if (this.chao)
				return;
			final double t = this.fase + idade * 0.2, sobe = 0.25 + 0.55 * Math.sin(t);
			if (idade == 0)
				p.costas(new Vec3(-Math.sin(this.fase), 0, Math.cos(this.fase)), CIMA);
			else {
				this.anda = this.anda.add(0, -this.cai, 0).scale(this.atrito);
				final Vec3 a = new Vec3(p.x, p.y, p.z), b = a.add(this.anda).add(Math.cos(this.fase) * Math.cos(t) * 0.028, 0, Math.sin(this.fase) * Math.cos(t) * 0.028);
				final BlockHitResult bate = p.mundo.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
				if (bate.getType() != HitResult.Type.MISS) {
					this.chao = true;
					p.vai(bate.getLocation().add(0, 0.03, 0));
					p.eixo(new Vec3(Math.cos(this.fase), 0.06, Math.sin(this.fase)));
					return;
				}
				p.vai(b);
			}
			p.eixo(new Vec3(Math.cos(this.fase) * Math.cos(sobe), Math.sin(sobe), Math.sin(this.fase) * Math.cos(sobe)));
		}
	}

	/** A pena dourada que voa num rumo, com o cabinho na frente, ondulando e girando de leve. */
	private static final class Voando implements Peca.Guia {
		private Vec3 anda;
		private final double fase;
		private double balanco;

		Voando(Vec3 anda, RandomSource s) {
			this.anda = anda;
			this.fase = s.nextDouble() * Math.PI * 2;
			this.balanco = onda(0);
		}

		private double onda(int idade) {
			return Math.sin(this.fase + idade * 0.32) * 0.1;
		}

		@Override
		public void anda(Peca p, int idade) {
			final double agora = onda(idade);
			if (idade > 0)
				p.vai(new Vec3(p.x, p.y, p.z).add(this.anda).add(0, agora - this.balanco, 0));
			this.balanco = agora;
			this.anda = this.anda.scale(1.012);
			p.eixo(this.anda.add(0, Math.cos(this.fase + idade * 0.32) * 0.05, 0).scale(-1)).costas(new Vec3(Math.sin(this.fase + idade * 0.12), Math.cos(this.fase + idade * 0.12), 0.2).normalize(), new Vec3(1, 0, 0));
		}
	}

	/**
	 * Uma das estrelas tontas: dá voltas num anel meio inclinado em volta da cabeça caída enquanto o galeto está desmaiado.
	 * Quando ele se mexe, sai voando para fora e encolhe até sumir.
	 */
	private static final class Tonta implements Peca.Guia {
		private static final int VOLTA = 34, CRESCE = 6, SOME = 12;
		private final GaloEntity dono;
		private final double fase, raio, inclinacao, tamanho;
		private final Vec3 centro;
		private Vec3 sai = Vec3.ZERO;
		/** Ticks desde que ele se levantou (0 = ainda está caído). */
		private int solta;

		Tonta(GaloEntity dono, double fase) {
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
			this.tamanho = Math.max(0.045 * escala + 0.24 * this.raio, 0.055 * dono.alturaDoDesenho());
		}

		@Override
		public void anda(Peca p, int idade) {
			if (this.dono.isRemoved() || this.solta > SOME) {
				p.acabar();
				return;
			}
			final double a = (this.fase + (double) idade / VOLTA) * Math.PI * 2;
			if (this.solta == 0 && this.dono.isDesmaiado())
				p.vai(new Vec3(this.dono.getX() + this.centro.x + Math.cos(a) * this.raio, this.dono.getY() + this.centro.y + Math.sin(a) * this.inclinacao, this.dono.getZ() + this.centro.z + Math.sin(a) * this.raio));
			else {
				if (this.solta++ == 0)
					this.sai = new Vec3(Math.cos(a) * 0.05, 0.09, Math.sin(a) * 0.05);
				p.vai(new Vec3(p.x, p.y, p.z).add(this.sai));
				this.sai = this.sai.multiply(1, 0.88, 1);
			}
			p.tam(this.tamanho * (1 + 0.12 * Math.sin(idade * 0.5 + this.fase * 12)) * Math.min(1, idade / (double) CRESCE) * (1 - this.solta / (SOME + 1.0)));
		}
	}

	// ------------------------------------------------------------------ para quem desenha por conta própria

	/** A tinta com que se desenham as penas de {@link #pena}. */
	public static RenderType tinta() {
		return RenderTypes.entityCutoutNoCull(EfeitosDosGolpes.BRANCO);
	}

	/** Uma pena 3D neste quadro, com a ponta para lá, nesta cor. */
	public static void pena(PoseStack.Pose pose, VertexConsumer v, Vec3 olho, Vec3 onde, Vec3 ponta, double meia, int rgb) {
		final Vec3 y = ponta.normalize(), lado = Math.abs(y.y) > 0.95 ? new Vec3(1, 0, 0) : y.cross(CIMA);
		final Modelo m = Modelo.de("pena");
		new Pincel3D(pose, v, olho, Pincel3D.Passada.SOLIDO, 0).modelo(m, m.quadro(0, 0, false), tons(rgb & 0xFFFFFF), onde, Peca.base(y, lado, CIMA), (float) meia, INTEIRA, true, LightTexture.FULL_BRIGHT, 1);
	}

	/** Para as provas: as penas douradas no ar e onde está cada uma. */
	public static Map<Object, Vec3> testeDouradas() {
		final Map<Object, Vec3> m = new IdentityHashMap<>();
		for (Peca p : EfeitosDosGolpes.pecas())
			if (p instanceof Dourada)
				m.put(p, new Vec3(p.x, p.y, p.z));
		return m;
	}
}
