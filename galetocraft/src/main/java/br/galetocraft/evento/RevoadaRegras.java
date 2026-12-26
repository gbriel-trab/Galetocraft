package br.galetocraft.evento;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Os números da revoada (galetocraft_dados/revoada.json) e as contas dela que não precisam do mundo: a estrada do dia e o rastro da fila. */
public final class RevoadaRegras {
	record Numeros(int quantos, int porPessoa, double[] passaA, int rumos, double[] pressa, double andando, double ciscaACada, double fila, double[] torta,
			double[] espera, int bebeA, int bebem, int canta) {
		/** Blocos por segundo de quem vai na frente, para uma espécie que corre bem até esta velocidade (0 = não anda: vai pelo ar). */
		double pressa(double pernas) {
			return pernas <= 0 ? pressa[1] : Math.clamp(pernas, pressa[0], pressa[1]);
		}
	}

	static final Numeros N = ler();
	/** O nascer e o pôr do sol, em ticks do dia; e até que hora a viagem ainda pode começar, se ao amanhecer não havia ninguém no mundo de cima. */
	static final int ANOITECE = 12000, ATE = 6000;
	/** De quantos em quantos blocos se olha se a estrada cruza água; e a que distância da pessoa a água atrapalha mais. */
	private static final int OLHA = 24, BEM_PERTO = 80;

	private RevoadaRegras() {}

	private static Numeros ler() {
		try (InputStream in = RevoadaRegras.class.getResourceAsStream("/galetocraft_dados/revoada.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			final JsonArray bebe = o.getAsJsonArray("bebe_a");
			return new Numeros(o.get("quantos").getAsInt(), o.get("por_pessoa").getAsInt(), dois(o, "passa_a"), o.get("rumos").getAsInt(), dois(o, "pressa"),
					o.get("andando").getAsDouble(), o.get("cisca_a_cada").getAsDouble(), o.get("fila").getAsDouble(), dois(o, "torta"), dois(o, "espera"),
					bebe.get(0).getAsInt(), bebe.get(1).getAsInt(), o.get("canta").getAsInt());
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo revoada.json", e);
		}
	}

	private static double[] dois(JsonObject o, String nome) {
		return new double[] { o.getAsJsonArray(nome).get(0).getAsDouble(), o.getAsJsonArray(nome).get(1).getAsDouble() };
	}

	static double noPlano(Vec3 a, Vec3 b) {
		return Math.hypot(a.x - b.x, a.z - b.z);
	}

	// ---------------------------------------------------------------- a estrada

	/** A estrada do dia, em linha reta: onde a revoada está em cada tick do jogo, haja ou não quem a veja. */
	public record Rota(BlockPos de, BlockPos ate, long sai, long chega) {
		static final Codec<Rota> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("de").forGetter(Rota::de), BlockPos.CODEC.fieldOf("ate").forGetter(Rota::ate),
				Codec.LONG.fieldOf("sai").forGetter(Rota::sai), Codec.LONG.fieldOf("chega").forGetter(Rota::chega)).apply(i, Rota::new));

		double comprimento() {
			return noPlano(Vec3.atBottomCenterOf(de), Vec3.atBottomCenterOf(ate));
		}

		/** Que parte da estrada já passou, de 0 a 1. */
		double parte(long agora) {
			return chega <= sai ? 1 : Math.clamp((agora - sai) / (double) (chega - sai), 0, 1);
		}

		public Vec3 aqui(long agora) {
			return Vec3.atBottomCenterOf(de).lerp(Vec3.atBottomCenterOf(ate), parte(agora));
		}

		/** Para onde ela vai: um vetor de tamanho 1, no plano. */
		Vec3 rumo() {
			return Vec3.atBottomCenterOf(ate).subtract(Vec3.atBottomCenterOf(de)).multiply(1, 0, 1).normalize();
		}

		/** Pararam por alguém: o relógio da viagem para junto. */
		Rota espera(long ticks) {
			return new Rota(de, ate, sai + ticks, chega + ticks);
		}

		/** Estão aqui, e não onde a conta dizia: o resto do caminho, dali em diante, na mesma hora de chegar. */
		Rota daqui(BlockPos onde, long agora) {
			return new Rota(onde, ate, agora, Math.max(agora + 1, chega));
		}

		/** O ponto da estrada que passa mais perto dali. */
		public BlockPos maisPerto(Vec3 dali) {
			final Vec3 a = Vec3.atBottomCenterOf(de), rumo = rumo();
			final double quanto = Math.clamp(dali.subtract(a).multiply(1, 0, 1).dot(rumo), 0, comprimento());
			return BlockPos.containing(a.add(rumo.scale(quanto)).with(Direction.Axis.Y, dali.y));
		}
	}

	/** Há água neste ponto da superfície? */
	interface Agua {
		boolean em(int x, int z);
	}

	/**
	 * A estrada de hoje. Ela passa perto desta pessoa, mas não por cima, um pouco antes do meio do caminho: dá tempo de ler o aviso e ir ver.
	 * Entre alguns rumos sorteados, vence o que cruza menos água; e água bem ali, onde a pessoa vai estar, conta mais.
	 */
	static Rota estrada(Vec3 pessoa, double comprimento, long sai, long chega, RandomSource sorte, Agua agua) {
		final double volta = sorte.nextDouble() * Math.PI * 2;
		Rota melhor = null;
		double menos = Double.MAX_VALUE;
		for (int i = 0; i < N.rumos(); i++) {
			final double giro = volta + i * Math.PI * 2 / N.rumos();
			final Vec3 rumo = new Vec3(Math.cos(giro), 0, Math.sin(giro)), lado = new Vec3(-rumo.z, 0, rumo.x);
			final double fora = Mth.lerp(sorte.nextDouble(), N.passaA()[0], N.passaA()[1]) * (sorte.nextBoolean() ? 1 : -1);
			final Vec3 perto = pessoa.add(lado.scale(fora));
			final Rota r = new Rota(BlockPos.containing(perto.subtract(rumo.scale(comprimento * 0.42))), BlockPos.containing(perto.add(rumo.scale(comprimento * 0.58))), sai, chega);
			double molha = 0;
			for (double d = 0; d <= comprimento; d += OLHA) {
				final Vec3 p = Vec3.atBottomCenterOf(r.de()).add(rumo.scale(d));
				if (agua.em(Mth.floor(p.x), Mth.floor(p.z)))
					molha += noPlano(p, perto) < BEM_PERTO ? 4 : 1;
			}
			if (molha < menos) {
				menos = molha;
				melhor = r;
			}
		}
		return melhor;
	}

	// ---------------------------------------------------------------- a fila

	/**
	 * O rastro de quem vai na frente: por onde ele passou, os outros passam. As distâncias são contadas ao longo dele, e um pulo (o rio que
	 * ele cruzou de uma vez) não conta como chão andado: a fila não se estica.
	 */
	static final class Rastro {
		/** @param andado quanto ele já tinha andado ali; @param pulo veio do ponto anterior num pulo só */
		record Passo(Vec3 onde, double andado, boolean pulo) {}

		private static final double CADA = 0.5, PULO = 3;
		private final List<Passo> passos = new ArrayList<>();

		void esquecer() {
			passos.clear();
		}

		boolean vazio() {
			return passos.isEmpty();
		}

		/** Quem vai na frente está aqui agora. */
		void anotar(Vec3 onde) {
			if (passos.isEmpty()) {
				passos.add(new Passo(onde, 0, false));
				return;
			}
			final Passo antes = passos.getLast();
			final double longe = noPlano(onde, antes.onde());
			if (longe > PULO)
				passos.add(new Passo(onde, antes.andado(), true));
			else if (longe >= CADA)
				passos.add(new Passo(onde, antes.andado() + longe, false));
		}

		/** Quanto ele já andou. */
		double andado() {
			return passos.isEmpty() ? 0 : passos.getLast().andado();
		}

		/** O primeiro passo que fica além deste ponto do rastro; depois do último = já está no fim. */
		private int depois(double andado) {
			for (int i = 0; i < passos.size(); i++)
				if (passos.get(i).andado() > andado + 1.0e-6)
					return i;
			return passos.size();
		}

		/** O lugar deste ponto do rastro. */
		Vec3 em(double andado) {
			final int i = depois(andado);
			if (i == 0)
				return passos.getFirst().onde();
			final Passo a = passos.get(i - 1);
			if (i == passos.size())
				return a.onde();
			final Passo b = passos.get(i);
			return a.onde().lerp(b.onde(), Math.clamp((andado - a.andado()) / (b.andado() - a.andado()), 0, 1));
		}

		/** Para que lado o rastro vai neste ponto: um vetor de tamanho 1, no plano (zero se ainda não vai a lugar nenhum). */
		Vec3 rumo(double andado) {
			return em(andado + 1).subtract(em(andado - 1)).multiply(1, 0, 1).normalize();
		}

		/** Onde cai quem precisa pular entre estes dois pontos do rastro; null = é tudo chão. */
		@Nullable Vec3 pulo(double de, double ate) {
			for (Passo p : passos)
				if (p.pulo() && p.andado() >= de - 1.0e-6 && p.andado() <= ate + 1.0e-6)
					return p.onde();
			return null;
		}

		/** Ninguém mais vai passar por aqui: o que ficou antes deste ponto se apaga. */
		void apagar(double ate) {
			while (passos.size() > 2 && passos.get(1).andado() < ate)
				passos.removeFirst();
		}

		/** Quem ia na frente saiu da fila: daqui em diante manda quem está neste ponto. */
		void cortar(double andado) {
			passos.removeIf(p -> p.andado() > andado + 1.0e-6);
		}

		int tamanho() {
			return passos.size();
		}
	}
}
