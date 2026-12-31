package br.galetocraft.evento.encantado;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mundo.CantoRaro;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import org.jspecify.annotations.Nullable;

/** Só para as provas: o que se passa no evento de um Encantado, visto do servidor. */
public final class AcessoEncantados {
	private AcessoEncantados() {}

	/** Como está o cenário; null = não há nenhum montado. */
	public static @Nullable Quadro quadro() {
		return Encantados.testeCenario() == null ? null : Encantados.testeCenario().quadro();
	}

	/** Os corpos do evento que ainda estão no mundo. */
	public static List<GaloEntity> corpos(MinecraftServer s) {
		return Encantados.testeCorpos(s);
	}

	/** Os galetos de mentira da tarefa. */
	public static List<GaloEntity> copias() {
		return Encantados.testeCenario() == null ? List.of() : Encantados.testeCenario().testeCopias();
	}

	/** O Corvéu de verdade; null = ainda não estão em roda. */
	public static @Nullable GaloEntity certo() {
		return Provas.testeCerto(Encantados.testeCenario().prova);
	}

	/** De quem é o evento aberto e onde: "especie x y z", ou vazio. */
	public static String aberto(MinecraftServer s) {
		return Encantados.testeAgenda(s).aberto().map(a -> a.especie() + " " + a.onde().toShortString().replace(",", "")).orElse("");
	}

	/** Daqui a quantos ticks vem o próximo. */
	public static long falta(MinecraftServer s) {
		return Encantados.testeAgenda(s).proximo() - s.overworld().getGameTime();
	}

	/** Faz de conta que a hora do próximo chegou, ou que a do aberto acabou. */
	public static void passouAHora(MinecraftServer s) {
		Encantados.testePassou(s);
	}

	/** Quem o jogo escolheria para esta pessoa agora, e onde: "especie x y z"; vazio = ninguém por perto. */
	public static String achar(ServerPlayer p, List<String> ultimos, long sorte) {
		final Encantados.Achado a = Encantados.achar(p, ultimos, RandomSource.create(sorte));
		return a == null ? "" : a.evento().especie() + " " + a.onde().toShortString().replace(",", "");
	}

	public static void abrir(ServerPlayer p, String especie, BlockPos onde) {
		Encantados.testeAbrir(p.level(), especie, onde);
	}

	/** Um Encantado chega cantando a 20 blocos desta pessoa, como no fim do evento dele. */
	public static GaloEntity chegaCantando(ServerPlayer p, String especie) {
		final GaloEntity g = (GaloEntity) BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(especie)).create(p.level(), EntitySpawnReason.EVENT);
		g.snapTo(p.getX(), p.getY(), p.getZ() + 20, 180, 0);
		g.setPersistenceRequired();
		p.level().addFreshEntity(g);
		CantoRaro.avisar(g);
		return g;
	}
}
