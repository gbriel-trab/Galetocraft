package br.galetocraft.corrida;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

/** Todas as pistas do mundo, com as marcas. É daqui que cada porteira sabe o número dela: o bloco não guarda nada. */
public final class Pistas extends SavedData {
	static final Codec<Pistas> CODEC = RecordCodecBuilder.create(i -> i.group(Pista.CODEC.listOf().optionalFieldOf("pistas", List.of()).forGetter(p -> new ArrayList<>(p.todas.values())),
			Codec.LONG.optionalFieldOf("dia", 0L).forGetter(p -> p.dia)).apply(i, Pistas::new));
	private static final SavedDataType<Pistas> TIPO = new SavedDataType<>("galetocraft_pistas", Pistas::new, CODEC, null);

	private final Map<UUID, Pista> todas = new LinkedHashMap<>();
	/** O último dia em que os vizinhos já passaram; 0 = nunca. */
	private long dia;

	Pistas() {}

	private Pistas(List<Pista> lidas, long dia) {
		lidas.forEach(p -> todas.put(p.id, p));
		this.dia = dia;
	}

	/** Amanheceu desde a última vez que alguém perguntou? */
	boolean outroDia(long hoje) {
		if (hoje == dia)
			return false;
		final boolean primeira = dia == 0;
		dia = hoje;
		setDirty();
		return !primeira;
	}

	static Pistas de(MinecraftServer s) {
		return s.overworld().getDataStorage().computeIfAbsent(TIPO);
	}

	Collection<Pista> todas() {
		return todas.values();
	}

	@Nullable Pista pista(UUID id) {
		return todas.get(id);
	}

	/** A pista de que esta porteira é. */
	@Nullable Pista daPorteira(ResourceKey<Level> mundo, BlockPos onde) {
		return todas.values().stream().filter(p -> p.mundo.equals(mundo) && p.em(onde) != null).findFirst().orElse(null);
	}

	/**
	 * A pista em que uma porteira nova desta pessoa entra: a dela que tem uma porteira mais perto, até {@link Pista#LONGE} blocos. Null = é o
	 * começo de outra.
	 */
	@Nullable Pista daVez(UUID quem, ResourceKey<Level> mundo, BlockPos onde) {
		return todas.values().stream().filter(p -> p.de(quem) && p.mundo.equals(mundo) && longe(p, onde) <= Pista.LONGE).min(Comparator.comparingInt(p -> longe(p, onde))).orElse(null);
	}

	private static int longe(Pista p, BlockPos onde) {
		return p.porteiras().stream().mapToInt(q -> Pista.blocos(q.onde(), onde)).min().orElse(Integer.MAX_VALUE);
	}

	Pista nova(Pista p) {
		todas.put(p.id, p);
		setDirty();
		return p;
	}

	void tirar(Pista p) {
		todas.remove(p.id);
		setDirty();
	}
}
