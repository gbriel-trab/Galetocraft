package br.galetocraft.vila;

import java.util.Comparator;
import java.util.function.Predicate;

import br.galetocraft.comercio.NomesDeGente;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Quem cuida do celeiro de uma vila: uma pessoa adulta que já mora nela. No dia em que levam o saco (o Trio do Papo Furado, no pacote evento), ela
 * fica no largo, chama quem passa e espera a notícia.
 */
public final class Celeiro {
	/** Onde ela mora e qual das pessoas da casa ela é. A gente das vilas não é gravada com o mundo, mas a casa traz sempre as mesmas. */
	public record Guarda(BlockPos casa, int vaga) {
		public static final Codec<Guarda> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("casa").forGetter(Guarda::casa),
				Codec.INT.fieldOf("vaga").forGetter(Guarda::vaga)).apply(i, Guarda::new));
	}

	/** Quanto tempo ela fica num canto do largo antes de trocar de lugar, e de quantos em quantos segundos vai para ele, se não está lá. */
	private static final int FICA = 600, VAI = 4;

	private Celeiro() {}

	/** Quem cuida dele hoje: de quem está na rua, um adulto que não vende nada e não pediu nada no quadro, o mais perto do largo. Null se não há ninguém. */
	public static @Nullable Guarda escolher(ServerLevel mundo, BlockPos praca) {
		return Povo.acordados(mundo).stream().filter(p -> p.rotina instanceof Morador && !(p.rotina instanceof Aprendiz) && praca.equals(p.vila()) && !crianca(p) && !Quadro.pediu(mundo, p))
				.min(Comparator.comparingDouble(p -> p.distanceToSqr(Vec3.atBottomCenterOf(praca)))).map(p -> new Guarda(p.rotina.casa.getBlockPos(), p.rotina.vaga)).orElse(null);
	}

	private static boolean crianca(PovoEntity p) {
		return p.cara().isEmpty() ? NomesDeGente.crianca(p.oficio(), p.corpo()) : Povos.crianca(p.cara());
	}

	/** Ela, se está na rua. */
	public static @Nullable PovoEntity naRua(ServerLevel mundo, Guarda g) {
		return mundo.isLoaded(g.casa()) && mundo.getBlockEntity(g.casa()) instanceof LugarMemoria casa ? casa.pessoa(g.vaga()) : null;
	}

	/** Uma vez por segundo: ela fica no largo, ou vai para lá. Devolve se já está. */
	public static boolean noLargo(ServerLevel mundo, BlockPos praca, Guarda g) {
		final PovoEntity ela = naRua(mundo, g);
		if (ela == null || !(ela.rotina instanceof Morador m) || !m.sozinha() || ela.isPassenger())
			return false;
		final Vec3 meio = Vec3.atBottomCenterOf(praca);
		if (ela.position().closerThan(meio, Povo.LARGO + 1))
			return true;
		final Marca.Lugar l = mundo.getGameTime() / 20 % VAI != 0 ? null : m.maisVazio(mundo, meio, 3, Povo.LARGO - 0.6);
		if (l != null)
			m.ir(l.onde(), () -> m.chegouEm(l, FICA));
		return false;
	}

	/** Uma vez por segundo: do largo, ela chama alguém que ainda não ouviu. Devolve a quem ela falou, ou null. */
	public static @Nullable ServerPlayer chamar(ServerLevel mundo, BlockPos praca, Guarda g, double alcance, Predicate<ServerPlayer> quais, Component fala) {
		final PovoEntity ela = naRua(mundo, g);
		if (ela == null || !noLargo(mundo, praca, g))
			return null;
		for (ServerPlayer p : mundo.players())
			if (!p.isSpectator() && p.closerThan(ela, alcance) && quais.test(p) && ela.hasLineOfSight(p)) {
				Povo.passarNaFrente(p.getUUID(), mundo.getGameTime(), 2 * Rotina.FALA);
				falar(ela, p, fala);
				return p;
			}
		return null;
	}

	/** Ela se vira para esta pessoa, acena e diz isto. */
	public static void falar(PovoEntity ela, ServerPlayer p, Component fala) {
		if (ela.rotina != null) {
			ela.rotina.conversar(p);
			ela.rotina.acenar(60);
		}
		ela.dizer(fala);
	}
}
