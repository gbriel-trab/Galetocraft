package br.galetocraft.mestre;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.DadosMapa;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mundo.Rumo;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import org.jspecify.annotations.Nullable;

/**
 * As fogueiras que cada jogador conhece: a do Mestre que ele ouviu chegar e a que encontrou andando. Fica no mapa até o
 * Mestre seguir viagem; o nome dele só aparece depois que o jogador o viu de perto ou que alguém contou ({@link #contar}).
 */
public final class MestresNoMapa {
	/**
	 * @param ate o tick do mundo em que ele vai embora
	 * @param viu já sabe de quem é
	 */
	public record Fogueira(GlobalPos onde, String slug, long ate, boolean viu) {
		static final Codec<Fogueira> CODEC = RecordCodecBuilder.create(i -> i.group(GlobalPos.CODEC.fieldOf("onde").forGetter(Fogueira::onde),
				Codec.STRING.fieldOf("mestre").forGetter(Fogueira::slug), Codec.LONG.fieldOf("ate").forGetter(Fogueira::ate),
				Codec.BOOL.optionalFieldOf("viu", false).forGetter(Fogueira::viu)).apply(i, Fogueira::new));

		static Fogueira de(MestreEntity m, boolean viu) {
			return new Fogueira(GlobalPos.of(m.level().dimension(), m.campo() == null ? m.blockPosition() : m.campo().fogueira()), m.slug(),
					m.falta() < 0 ? Long.MAX_VALUE : m.level().getGameTime() + m.falta(), viu);
		}
	}

	/** O Mestre passeia em volta da fogueira: só se sabe que ele se foi com este tanto em volta dela carregado. */
	private static final int PASSEIO = 16;

	private static final AttachmentType<Map<UUID, Fogueira>> CONHECIDAS = AttachmentRegistry.create(GaletocraftMod.id("fogueiras_no_mapa"),
			b -> b.persistent(Codec.unboundedMap(UUIDUtil.STRING_CODEC, Fogueira.CODEC)).copyOnDeath());

	private MestresNoMapa() {}

	static void registrar() {
		Lugares.fonte(MestresNoMapa::juntar);
	}

	/** Ele ouviu o berrante: a fogueira entra no mapa. */
	static void avisar(ServerPlayer p, MestreEntity m) {
		final Map<UUID, Fogueira> sabe = new HashMap<>(p.getAttachedOrElse(CONHECIDAS, Map.of()));
		final Fogueira f = Fogueira.de(m, false);
		sabe.put(m.getUUID(), f);
		p.setAttached(CONHECIDAS, Map.copyOf(sabe));
		Recados.avisar(p, Recados.Assunto.MESTRE, Textos.t("mestres.chegou", Rumo.nome(p.position(), f.onde().pos())), ChatFormatting.GOLD, true, f.onde().pos());
	}

	/**
	 * Alguém conta ao jogador quem está acampado: a fogueira mais perto de que ele ainda não sabe o dono, tenha ouvido o
	 * berrante ou não. No mapa ela ganha o nome dele. Null se não há novidade até esta distância.
	 */
	public static @Nullable Fogueira contar(ServerPlayer p, int longe) {
		final Map<UUID, Fogueira> sabe = new HashMap<>(p.getAttachedOrElse(CONHECIDAS, Map.of())), todas = new HashMap<>(sabe);
		for (MestreEntity m : Mestres.NO_MUNDO)
			if (m.campo() != null && !m.convidado())
				todas.putIfAbsent(m.getUUID(), Fogueira.de(m, false));
		final Map.Entry<UUID, Fogueira> qual = todas.entrySet().stream()
				.filter(e -> !e.getValue().viu() && e.getValue().onde().isCloseEnough(p.level().dimension(), p.blockPosition(), longe) && !foiEmbora(p, e.getKey(), e.getValue()))
				.min(Comparator.comparingDouble(e -> e.getValue().onde().pos().distSqr(p.blockPosition()))).orElse(null);
		if (qual == null)
			return null;
		final Fogueira f = qual.getValue();
		sabe.put(qual.getKey(), new Fogueira(f.onde(), f.slug(), f.ate(), true));
		p.setAttached(CONHECIDAS, Map.copyOf(sabe));
		return f;
	}

	private static void juntar(ServerPlayer p, Consumer<Lugar> saida) {
		final Map<UUID, Fogueira> antes = p.getAttachedOrElse(CONHECIDAS, Map.of()), agora = new HashMap<>(antes);
		agora.entrySet().removeIf(e -> foiEmbora(p, e.getKey(), e.getValue()));
		for (MestreEntity m : Mestres.NO_MUNDO) {
			if (m.convidado() || m.isRemoved() || m.indoEmbora())
				continue;
			final Fogueira f = agora.get(m.getUUID());
			final boolean perto = m.level() == p.level() && m.distanceTo(p) <= DadosMapa.get().mestreVisto();
			if (f != null || perto)
				agora.put(m.getUUID(), Fogueira.de(m, f != null && f.viu() || perto));
		}
		if (!agora.equals(antes))
			p.setAttached(CONHECIDAS, Map.copyOf(agora));
		agora.values().forEach(f -> saida.accept(new Lugar("mestre", f.onde().dimension(), f.onde().pos(),
				f.viu() ? Textos.t("mapa.lugar.mestre", Mestres.nome(f.slug())) : Textos.t("mapa.lugar.mestre.quem"))));
	}

	private static boolean foiEmbora(ServerPlayer p, UUID mestre, Fogueira f) {
		final ServerLevel mundo = p.level().getServer().getLevel(f.onde().dimension());
		if (mundo == null || mundo.getGameTime() >= f.ate())
			return true;
		for (MestreEntity m : Mestres.NO_MUNDO)
			if (m.getUUID().equals(mestre))
				return m.indoEmbora() || m.isRemoved();
		for (int x = -PASSEIO; x <= PASSEIO; x += PASSEIO)
			for (int z = -PASSEIO; z <= PASSEIO; z += PASSEIO)
				if (!mundo.areEntitiesLoaded(ChunkPos.asLong(f.onde().pos().offset(x, 0, z))))
					return false;
		return true;
	}
}
