package br.galetocraft.mundo;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * A pena dourada que voa: partícula "galetocraft:pena_dourada" (assets/particles e textures/particle, desenho de
 * ferramentas/gerar_pena_dourada.py). Com velocidade, ela voa naquele rumo; sem, desce balançando como pena de verdade.
 * Qualquer parte do jogo pode soltar a mesma pena: {@link #soltar} e {@link #voar}. No lado do jogador, quem precisa apontar
 * um lugar usa {@code client.mundo.PenasDouradas.apontar}.
 */
public final class PenaDourada {
	/** Aparece mesmo com as partículas do jogo no mínimo: ela é o único aviso de onde veio o canto. */
	public static final SimpleParticleType TIPO = FabricParticleTypes.simple(true);

	/**
	 * Os números do galeto de pena dourada (galetocraft_dados/pena_dourada.json): cada passo é o menor e o maior.
	 *
	 * @param luaCheia de quantos em quantos nasce um na noite de lua cheia; @param revoada e entre os que cruzam o mundo juntos
	 */
	public record Numeros(int umEm, int luaCheia, int revoada, double[] passo, double[] passoDoJogador, int naRinha) {}

	public static final Numeros N = ler();

	/** Ticks do começo da Rinha até a faixa "VS" (1,9 s, na tela da Rinha) acabar de sair da frente. */
	private static final int FAIXA_VS = 36;

	private PenaDourada() {}

	private static Numeros ler() {
		try (InputStream in = PenaDourada.class.getResourceAsStream("/galetocraft_dados/pena_dourada.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			return new Numeros(o.get("um_em").getAsInt(), o.get("um_em_na_lua_cheia").getAsInt(), o.get("um_em_na_revoada").getAsInt(), passo(o, "passo"), passo(o, "passo_do_jogador"), o.get("penas_na_rinha").getAsInt());
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo pena_dourada.json", e);
		}
	}

	private static double[] passo(JsonObject o, String nome) {
		return new double[] { o.getAsJsonArray(nome).get(0).getAsDouble(), o.getAsJsonArray(nome).get(1).getAsDouble() };
	}

	public static void registrar() {
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, GaletocraftMod.id("pena_dourada"), TIPO);
	}

	/** Solta penas em volta de um ponto; elas descem balançando. */
	public static void soltar(ServerLevel mundo, Vec3 onde, int quantas) {
		mundo.sendParticles(TIPO, onde.x, onde.y, onde.z, quantas, 0.35, 0.4, 0.35, 0.02);
	}

	/** Uma pena só, bem ali: ela cai balançando, pousa e some. É o rastro do galeto de pena dourada. */
	public static void cair(ServerLevel mundo, Vec3 onde) {
		mundo.sendParticles(TIPO, onde.x, onde.y, onde.z, 1, 0.06, 0.06, 0.06, 0);
	}

	/** O galeto de pena dourada entrou em campo na Rinha: uma porção de penas em volta dele. Os outros, nada. */
	public static void entrarEmCampo(GaloEntity galo) {
		if (galo == null || !galo.individuo().penaDourada() || !(galo.level() instanceof ServerLevel mundo))
			return;
		final double l = galo.getBbWidth() * 0.5 + 0.15;
		mundo.sendParticles(TIPO, galo.getX(), galo.getY(0.8), galo.getZ(), N.naRinha(), l, galo.getBbHeight() * 0.2, l, 0.02);
	}

	/** A Rinha abriu com estes dois em campo: as penas esperam a faixa "VS" sair da frente deles. */
	public static void naAbertura(GaloEntity meu, GaloEntity adversario) {
		meu.penasEm(FAIXA_VS);
		adversario.penasEm(FAIXA_VS);
	}

	/** Conta o chão que alguém andou e diz quando é a hora de cair outra pena. */
	public static final class Rastro {
		/** Mais do que isto de um tick para o outro é teleporte, não passo. */
		private static final double TELEPORTE = 3;
		private Vec3 antes;
		private double andado, falta = -1;

		/**
		 * A cada tick, com o lugar de agora.
		 *
		 * @param comJogador vai no braço ou leva alguém nas costas: as penas ficam mais espaçadas
		 * @return para onde ele ia (vetor de tamanho 1, no plano), se agora cai uma pena; null se não
		 */
		public Vec3 andou(Vec3 agora, boolean comJogador, RandomSource rnd) {
			final Vec3 passo = this.antes == null ? Vec3.ZERO : agora.subtract(this.antes);
			this.antes = agora;
			if (passo.lengthSqr() > TELEPORTE * TELEPORTE)
				return null;
			if (this.falta < 0)
				this.falta = sortear(comJogador, rnd);
			// o pulo de uma vara para outra também conta; o do jogador, não: pular no lugar não é andar
			this.andado += comJogador ? passo.horizontalDistance() : passo.length();
			if (this.andado < this.falta)
				return null;
			this.andado = 0;
			this.falta = sortear(comJogador, rnd);
			return passo.multiply(1, 0, 1).normalize();
		}

		private static double sortear(boolean comJogador, RandomSource rnd) {
			final double[] p = comJogador ? N.passoDoJogador() : N.passo();
			return p[0] + rnd.nextDouble() * (p[1] - p[0]);
		}
	}

	/** Uma pena que sai deste ponto voando neste rumo (blocos por tick; 0,3 é um voo calmo). */
	public static void voar(ServerLevel mundo, Vec3 de, Vec3 rumo) {
		mundo.sendParticles(TIPO, de.x, de.y, de.z, 0, rumo.x, rumo.y, rumo.z, 1);
	}
}
