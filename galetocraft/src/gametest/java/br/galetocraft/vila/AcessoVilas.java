package br.galetocraft.vila;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jspecify.annotations.Nullable;

/** Abre às cenas de teste (que ficam em outro pacote) o que as vilas guardam para si. */
public final class AcessoVilas {
	/** Uma banca (oficio), um capacho (porta) ou um ladrilho, como está agora. {@code fora}: quem saiu, por vaga ("" = está em casa). */
	public record Casa(BlockPos onde, Direction frente, @Nullable Oficio oficio, boolean porta, int gente, List<String> fora, List<Marca.Lugar> lugares) {
		public BlockPos posto() {
			return oficio == null ? onde : onde.relative(frente.getOpposite());
		}
	}

	private AcessoVilas() {}

	/** As casas carregadas deste mundo, sempre na mesma ordem. */
	public static List<Casa> casas(ServerLevel mundo) {
		return Povo.casas(mundo).sorted(Comparator.comparingLong(c -> c.getBlockPos().asLong())).map(c -> new Casa(c.getBlockPos(), c.frente(), c.oficio(),
				c.getBlockState().getBlock() instanceof CapachoBlock, c.gente(),
				IntStream.range(0, c.gente()).mapToObj(i -> c.pessoa(i) == null ? "" : c.nome(i).getString() + "/" + c.corpo(i)).toList(), c.lugares())).toList();
	}

	/** Como se o jogador tivesse pisado numa vila com a praça aqui (null = nunca viu nenhuma). */
	public static void achou(ServerPlayer p, @Nullable BlockPos praca) {
		if (praca == null)
			p.removeAttached(Vilas.VISTAS);
		else
			p.setAttached(Vilas.VISTAS, List.of(GlobalPos.of(p.level().dimension(), praca)));
	}

	public static List<PovoEntity> acordados(ServerLevel mundo) {
		return Povo.acordados(mundo);
	}

	public static List<Component> nomes(ServerLevel mundo) {
		return acordados(mundo).stream().map(PovoEntity::getCustomName).filter(Objects::nonNull).toList();
	}

	/** O que esta pessoa está fazendo ("" se ninguém manda nela). */
	public static String faz(PovoEntity p) {
		return p.rotina == null ? "" : p.rotina.toString();
	}

	/** Está num ponto ou num assento, e não andando nem passando por uma porta? */
	public static boolean parada(PovoEntity p) {
		return p.rotina != null && p.rotina.parada();
	}

	public static boolean sentada(PovoEntity p) {
		return p.rotina != null && p.rotina.parada() && p.sentado();
	}

	public static boolean naPorta(PovoEntity p) {
		return faz(p).contains("PUXANDO");
	}

	/** De onde é esta pessoa. */
	public static BlockPos casa(PovoEntity p) {
		return p.rotina.casa.getBlockPos();
	}

	public static boolean temLugar(ServerLevel mundo, BlockPos onde) {
		return Rotina.livre(mundo, onde);
	}

	/** Quantas das luzes das casas desta vila estão acesas, de quantas (as da praça ficam de fora: elas não apagam). */
	public static int[] luzes(ServerLevel mundo, BoundingBox caixa) {
		final int[] n = new int[2];
		Povo.casas(mundo).filter(c -> caixa.isInside(c.getBlockPos()) && !c.ehAPraca()).flatMap(c -> c.lugares("luz")).filter(l -> mundo.isLoaded(l.onde())).forEach(l -> {
			n[1]++;
			if (mundo.getBlockState(l.onde()).getValue(BlockStateProperties.LIT))
				n[0]++;
		});
		return n;
	}

	public static long[] medir(ServerLevel mundo, BlockPos daqui, int raio, int vezes) {
		final long[] t = new long[vezes];
		for (int i = 0; i < vezes; i++) {
			final long antes = System.nanoTime();
			Vilas.maisPerto(mundo, daqui, raio);
			t[i] = System.nanoTime() - antes;
		}
		Arrays.sort(t);
		return t;
	}
}
