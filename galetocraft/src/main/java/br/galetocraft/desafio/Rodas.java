package br.galetocraft.desafio;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import br.galetocraft.vila.Estrada;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** As rodas em volta de um galeto que várias pessoas enfrentam ao mesmo tempo: uma para cada uma, sem que as arenas se atropelem. */
public final class Rodas {
	/** Quantas direções se olham em volta dele, e para quantos lados a pessoa pode ficar virada em cada roda. */
	private static final int VOLTA = 16, RUMOS = 8;
	/** Mais tropeços que isto e a roda não serve. */
	public static final int TROPECOS = 14;

	private Rodas() {}

	/** Onde uma pessoa luta: o pé dela e para onde ela olha (no plano e de tamanho 1). */
	public record Canto(Vec3 pe, Vec3 rumo) {
		/** O meio da roda. */
		public Vec3 meio() {
			return Roda.meio(pe, rumo);
		}

		/** O ponto que se passa a {@link br.galetocraft.rinha.Desafio#em}. */
		public Vec3 lugar() {
			return pe.add(rumo.scale(5));
		}

		/** O chão ainda serve? Alguém pode ter construído ali. */
		public boolean serve(ServerLevel mundo) {
			final int t = Roda.tropecos(mundo, pe, rumo, false);
			return t >= 0 && t <= TROPECOS && Estrada.chaoFirme(mundo, BlockPos.containing(pe));
		}
	}

	private record Nota(Canto canto, double nota) {}

	/**
	 * As melhores rodas em volta deste ponto, no máximo {@code quantas}. Quem luta fica, se der, virado para ele.
	 *
	 * @param longes a que distâncias dele procurar, da melhor para a pior
	 * @param entre  a menor distância entre o meio de duas delas
	 */
	public static List<Canto> emVolta(ServerLevel mundo, Vec3 ele, List<Integer> longes, int entre, int quantas) {
		final List<Nota> servem = new ArrayList<>();
		for (int i = 0; i < longes.size(); i++)
			for (int volta = 0; volta < VOLTA; volta++) {
				final double giro = volta * Mth.TWO_PI / VOLTA;
				final Nota n = melhor(mundo, ele.add(Math.cos(giro) * longes.get(i), 0, Math.sin(giro) * longes.get(i)), giro + Math.PI, i * 3);
				if (n != null)
					servem.add(n);
			}
		servem.sort(Comparator.comparingDouble(Nota::nota));
		List<Canto> melhores = List.of();
		double nota = Double.MAX_VALUE;
		for (Nota primeira : servem) {
			final List<Canto> l = new ArrayList<>(List.of(primeira.canto()));
			double soma = primeira.nota();
			for (Nota n : servem)
				if (l.size() < quantas && l.stream().allMatch(c -> c.meio().subtract(n.canto().meio()).horizontalDistance() >= entre)) {
					l.add(n.canto());
					soma += n.nota();
				}
			if (l.size() > melhores.size() || l.size() == melhores.size() && soma < nota) {
				melhores = l;
				nota = soma;
			}
		}
		return melhores;
	}

	/** A roda com o meio aqui em que a pessoa fica, se der, virada para este rumo; null se não cabe nenhuma com até estes tropeços ({@link #TROPECOS} = chão bom). */
	public static @Nullable Canto noMeio(ServerLevel mundo, Vec3 meio, Vec3 rumo, int tropecos) {
		final Nota n = melhor(mundo, meio, Math.atan2(rumo.z, rumo.x), 0, tropecos);
		return n == null ? null : n.canto();
	}

	/** O melhor lado para ficar numa roda com o meio aqui; null se nenhum serve. */
	private static Nota melhor(ServerLevel mundo, Vec3 meio, double paraEle, double longe) {
		return melhor(mundo, meio, paraEle, longe, TROPECOS);
	}

	private static Nota melhor(ServerLevel mundo, Vec3 meio, double paraEle, double longe, int aguenta) {
		Nota melhor = null;
		for (int i = 0; i < RUMOS; i++) {
			final double giro = paraEle + (i % 2 == 0 ? -1 : 1) * ((i + 1) / 2) * Mth.TWO_PI / RUMOS;
			final Vec3 rumo = new Vec3(Math.cos(giro), 0, Math.sin(giro)), pe = meio.subtract(Roda.meio(Vec3.ZERO, rumo));
			final BlockPos chao = Estrada.chao(mundo, Mth.floor(pe.x), Mth.floor(pe.z));
			if (!mundo.hasChunkAt(chao) || !Estrada.chaoFirme(mundo, chao))
				continue;
			final Canto c = new Canto(new Vec3(pe.x, chao.getY(), pe.z), rumo);
			final int tropecos = Roda.tropecos(mundo, c.pe(), rumo, false);
			if (tropecos < 0 || tropecos > aguenta)
				continue;
			final double nota = tropecos + longe + ((i + 1) / 2) * 0.5;
			if (melhor == null || nota < melhor.nota())
				melhor = new Nota(c, nota);
			if (tropecos == 0)
				break; // chão perfeito: outro lado não melhora
		}
		return melhor;
	}
}
