package br.galetocraft.vila;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** O povo em volta do caixote num concurso de canto ({@code evento.Canto}): quem veio ver, quem pede por todos e as palmas. */
public final class Ouvintes {
	/** Até aqui do caixote vai a roda de gente. */
	private static final double RODA = 11;

	private Ouvintes() {}

	/** Não há Rinha no largo. O concurso que acabou agora mesmo ainda fica anotado ali por até um segundo, e não conta. */
	public static boolean livre(ServerLevel mundo, BlockPos ladrilho) {
		return mundo.getBlockEntity(ladrilho) instanceof LugarMemoria l && (l.rinha == null || l.show != null);
	}

	/** Quem já chegou e parou para ouvir. */
	private static Stream<PovoEntity> daRoda(ServerLevel mundo, Vec3 meio) {
		return Povo.acordados(mundo).stream().filter(p -> p.rotina instanceof Morador m && m.ouvindo() && p.position().closerThan(meio, RODA));
	}

	/** Alguém da roda, dos que quem julga está vendo, diz isto. Devolve se havia alguém. */
	public static boolean dizer(ServerLevel mundo, Vec3 meio, ServerPlayer juiz, Component fala) {
		final Vec3 frente = meio.subtract(juiz.position()).multiply(1, 0, 1).normalize();
		final List<PovoEntity> l = daRoda(mundo, meio).filter(p -> p.position().subtract(juiz.position()).multiply(1, 0, 1).normalize().dot(frente) > 0.72).toList();
		if (l.isEmpty())
			return false;
		final PovoEntity um = l.get(mundo.getRandom().nextInt(l.size()));
		um.dizer(fala);
		um.rotina.acenar(50);
		return true;
	}

	/** A roda inteira aplaude, cada um no seu tempo. */
	public static void aplaudir(ServerLevel mundo, Vec3 meio, int ticks) {
		daRoda(mundo, meio).forEach(p -> p.rotina.acenar(ticks + mundo.getRandom().nextInt(16)));
	}

	/** Aconteceu uma coisa que vale um comentário: quem está na rua, ali perto, acena, e o mais próximo diz isto. Devolve se havia alguém. */
	public static boolean reparar(ServerLevel mundo, Vec3 onde, Component fala) {
		final List<PovoEntity> l = Povo.acordados(mundo).stream().filter(p -> p.rotina != null && p.position().closerThan(onde, RODA)).sorted(Comparator.comparingDouble(p -> p.position().distanceToSqr(onde))).toList();
		if (l.isEmpty())
			return false;
		l.forEach(p -> p.rotina.acenar(50 + mundo.getRandom().nextInt(16)));
		l.getFirst().dizer(fala);
		return true;
	}

	/** Alguém ganhou: os galetos da vila cantam um depois do outro, e quem está na rua acena. */
	public static void festejar(ServerLevel mundo, Vec3 meio) {
		Coro.festejar(mundo, meio);
	}
}
