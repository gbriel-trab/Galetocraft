package br.galetocraft.mundo;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import br.galetocraft.mestre.Plumas;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** As contas do galo do telhado: em que ele se apoia, que lugar ele escolhe e para que lado fica. */
public final class GaloDoTelhadoRegras {
	/** Os números de galetocraft_dados/galo_do_telhado.json. */
	record Numeros(int raio, double milissegundosPorTick, int ticksGirando, double ventoBom, double ventoChuva, double ventoTempestade) {}

	static final Numeros N = ler();

	private GaloDoTelhadoRegras() {}

	private static Numeros ler() {
		try (InputStream in = GaloDoTelhadoRegras.class.getResourceAsStream("/galetocraft_dados/galo_do_telhado.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject(), v = o.getAsJsonObject("vento");
			return new Numeros(o.get("raio").getAsInt(), o.get("milissegundos_por_tick").getAsDouble(), o.get("ticks_girando").getAsInt(),
					v.get("bom").getAsDouble(), v.get("chuva").getAsDouble(), v.get("tempestade").getAsDouble());
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo galo_do_telhado.json", e);
		}
	}

	// ---------------------------------------------------------------- o apoio

	/** Em que o pé do galo se apoia; muda o desenho da parte de baixo. */
	public enum Apoio implements StringRepresentable {
		/** Em cima de um bloco que chega ao topo: telhado, laje de cima, cerca, muro. */
		CHEIO("cheio"),
		/** Na laje de meio bloco: tudo desce 8 pixels. */
		BAIXO("baixo"),
		/** Na quina de uma escada: metade no degrau de cima, a haste até o de baixo. */
		DEGRAU("degrau");

		private final String nome;

		Apoio(String nome) {
			this.nome = nome;
		}

		@Override
		public String getSerializedName() {
			return nome;
		}
	}

	/** Como o galo fica em cima de um bloco com esta forma, ou null se não há onde prender a haste, bem no meio dele. */
	static @Nullable Apoio apoio(VoxelShape embaixo) {
		double maior = Double.NEGATIVE_INFINITY, menor = Double.POSITIVE_INFINITY;
		for (double x : new double[] { 7.2 / 16, 8.8 / 16 })
			for (double z : new double[] { 7.2 / 16, 8.8 / 16 }) {
				final double topo = embaixo.max(Direction.Axis.Y, z, x);
				maior = Math.max(maior, topo);
				menor = Math.min(menor, topo);
			}
		if (alto(menor))
			return Apoio.CHEIO;
		return !meio(menor) ? null : alto(maior) ? Apoio.DEGRAU : meio(maior) ? Apoio.BAIXO : null;
	}

	private static boolean alto(double y) {
		return y >= 14.5 / 16;
	}

	private static boolean meio(double y) {
		return y >= 7.5 / 16 && y <= 8.5 / 16;
	}

	// ---------------------------------------------------------------- a escolha

	/**
	 * O próximo que falta depois do atual, na ordem do estandarte, pulando os que não têm lugar por perto. Se só ele falta, volta a ele.
	 *
	 * @param achados  os lugares já achados
	 * @param procurou a procura acabou: o que não está em {@code achados} não existe por perto
	 * @return vazio = ainda não dá para saber (a procura não chegou lá); "" = nenhum
	 */
	static Optional<String> proximo(Set<String> faltam, String atual, Map<String, BlockPos> achados, boolean procurou) {
		final List<String> ordem = Plumas.MESTRES;
		final int de = ordem.indexOf(atual);
		for (int i = 1; i <= ordem.size(); i++) {
			final String m = ordem.get((de + i) % ordem.size());
			if (!faltam.contains(m))
				continue;
			if (achados.containsKey(m))
				return Optional.of(m);
			if (!procurou)
				return Optional.empty();
		}
		return Optional.of("");
	}

	/**
	 * O que falta com o lugar mais perto. O lugar em que o próprio galo está fica por último: ali não há para onde apontar.
	 * A procura anda do perto para o longe, então o primeiro achado fora daqui já é o mais perto.
	 */
	static Optional<String> maisPerto(Set<String> faltam, BlockPos aqui, Map<String, BlockPos> achados, boolean procurou) {
		String melhor = "", daqui = "";
		double menor = Double.MAX_VALUE;
		for (String m : Plumas.MESTRES) {
			final BlockPos lugar = faltam.contains(m) ? achados.get(m) : null;
			if (lugar == null)
				continue;
			final double d = longe(aqui, lugar);
			if (d == 0)
				daqui = daqui.isEmpty() ? m : daqui;
			else if (d < menor) {
				menor = d;
				melhor = m;
			}
		}
		if (!melhor.isEmpty())
			return Optional.of(melhor);
		return procurou ? Optional.of(daqui) : Optional.empty();
	}

	private static double longe(BlockPos a, BlockPos b) {
		final double dx = b.getX() - a.getX(), dz = b.getZ() - a.getZ();
		return dx * dx + dz * dz;
	}

	/** O rumo deste lugar, em graus: 0 = norte (−z), 90 = leste (+x), 180 = sul, 270 = oeste. Null se é aqui mesmo. */
	static @Nullable Float rumo(BlockPos aqui, BlockPos lugar) {
		if (longe(aqui, lugar) == 0)
			return null;
		return (float) ((Math.toDegrees(Math.atan2(lugar.getX() - aqui.getX(), aqui.getZ() - lugar.getZ())) + 360) % 360);
	}
}
