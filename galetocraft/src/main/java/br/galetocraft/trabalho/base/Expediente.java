package br.galetocraft.trabalho.base;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.PoleiroRegras;
import br.galetocraft.mundo.Dia;
import br.galetocraft.trabalho.Talento;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * O fim do expediente: ao anoitecer o dono vê, num cartão curto, o que fizeram para ele naquele dia, e quem mais suou vira o galeto do dia. Ele
 * usa uma estrela e trabalha mais depressa até o próximo anoitecer.
 */
public final class Expediente {
	/** O dia de trabalho de quem tem estes galetos. @param fechou o último dia que já teve cartão (−1 = nenhum) */
	public record Conta(Map<UUID, Integer> suor, Map<String, Integer> servicos, Optional<UUID> galeto, long fechou) {
		static final Conta NOVA = new Conta(Map.of(), Map.of(), Optional.empty(), -1);
		static final Codec<Conta> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT).optionalFieldOf("suor", Map.of()).forGetter(Conta::suor),
				Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("servicos", Map.of()).forGetter(Conta::servicos),
				UUIDUtil.CODEC.optionalFieldOf("galeto").forGetter(Conta::galeto),
				Codec.LONG.optionalFieldOf("fechou", -1L).forGetter(Conta::fechou)).apply(i, Conta::new));
	}

	private static final AttachmentType<Conta> CONTA = AttachmentRegistry.create(GaletocraftMod.id("expediente"), b -> b.persistent(Conta.CODEC).copyOnDeath());
	/** Quem é o galeto do dia, para as telas do dono. */
	private static final AttachmentType<UUID> DO_DIA = AttachmentRegistry.create(GaletocraftMod.id("galeto_do_dia"),
			b -> b.persistent(UUIDUtil.CODEC).copyOnDeath().syncWith(UUIDUtil.STREAM_CODEC, AttachmentSyncPredicate.targetOnly()));
	/** Com menos serviços que isto não há o que contar. */
	private static final int POUCO = 5;

	/** Um trabalho no cartão: quantos serviços dele saíram. */
	public record Fez(String talento, int quantos) {
		static final StreamCodec<RegistryFriendlyByteBuf, Fez> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Fez::talento, ByteBufCodecs.VAR_INT, Fez::quantos, Fez::new);
	}

	/** Servidor → o dono: o cartão do fim do dia. */
	public record Cartao(List<Fez> fez, String especie, Component nome, int pressa) implements CustomPacketPayload {
		public static final Type<Cartao> TIPO = new Type<>(GaletocraftMod.id("fim_do_expediente"));
		static final StreamCodec<RegistryFriendlyByteBuf, Cartao> CODEC = StreamCodec.composite(Fez.CODEC.apply(ByteBufCodecs.list()), Cartao::fez, ByteBufCodecs.STRING_UTF8, Cartao::especie,
				ComponentSerialization.STREAM_CODEC, Cartao::nome, ByteBufCodecs.VAR_INT, Cartao::pressa, Cartao::new);

		@Override
		public Type<Cartao> type() {
			return TIPO;
		}
	}

	private Expediente() {}

	static void registrar() {
		GaletocraftMod.LOGGER.debug("Expediente: {} {}", CONTA, DO_DIA);
		PayloadTypeRegistry.playS2C().register(Cartao.TIPO, Cartao.CODEC);
	}

	/** Este é o galeto do dia desta pessoa? */
	public static boolean doDia(@Nullable Player dono, UUID galeto) {
		return dono != null && galeto.equals(dono.getAttached(DO_DIA));
	}

	/** Mais estes serviços, que levam tantos segundos cada um. */
	public static void somar(ServerPlayer dono, UUID galeto, Talento t, int quantos, double segundos) {
		final Conta c = dono.getAttachedOrElse(CONTA, Conta.NOVA);
		final Map<UUID, Integer> suor = new HashMap<>(c.suor());
		final Map<String, Integer> servicos = new HashMap<>(c.servicos());
		suor.merge(galeto, Math.max(1, (int) Math.round(quantos * segundos)), Integer::sum);
		servicos.merge(t.id(), quantos, Integer::sum);
		dono.setAttached(CONTA, new Conta(Map.copyOf(suor), Map.copyOf(servicos), c.galeto(), c.fechou()));
	}

	/** Quem mais suou; o de ontem só se ninguém mais trabalhou. */
	static @Nullable UUID escolher(Map<UUID, Integer> suor, @Nullable UUID ontem) {
		final Comparator<Map.Entry<UUID, Integer>> mais = Map.Entry.<UUID, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey());
		return suor.entrySet().stream().filter(e -> !e.getKey().equals(ontem)).max(mais).or(() -> suor.entrySet().stream().max(mais)).map(Map.Entry::getKey).orElse(null);
	}

	/** Anoiteceu e o dia ainda não teve cartão: manda o cartão e devolve o galeto do dia (null = ainda não, ou ninguém trabalhou). */
	static @Nullable Guardado fechar(ServerPlayer dono, ServerLevel aqui) {
		final ServerLevel mundo = aqui.getServer().overworld();
		final Conta c = dono.getAttachedOrElse(CONTA, Conta.NOVA);
		final long hoje = Dia.hoje(mundo);
		if (c.fechou() == hoje || PoleiroRegras.hora(mundo) == PoleiroRegras.Hora.DIA || c.servicos().values().stream().mapToInt(Integer::intValue).sum() < POUCO)
			return null;
		final EquipeTreinador eq = EquipeTreinador.de(dono);
		final Map<UUID, Integer> suor = new HashMap<>(c.suor());
		suor.keySet().removeIf(id -> eq.achar(id) == null);
		final UUID quem = escolher(suor, c.galeto().orElse(null));
		dono.setAttached(CONTA, new Conta(Map.of(), Map.of(), Optional.ofNullable(quem), hoje));
		dono.setAttached(DO_DIA, quem);
		final Guardado g = quem == null ? null : eq.achar(quem);
		if (g == null)
			return null;
		ServerPlayNetworking.send(dono, new Cartao(c.servicos().entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
				.map(e -> new Fez(e.getKey(), e.getValue())).toList(), g.especie(), Apelidos.nome(g), BaseRegras.oficio().doDia()));
		return g;
	}

	/** Só para as provas: o dia de hoje ainda não teve cartão. */
	public static void testeReabrir(ServerPlayer dono) {
		final Conta c = dono.getAttachedOrElse(CONTA, Conta.NOVA);
		dono.setAttached(CONTA, new Conta(c.suor(), c.servicos(), c.galeto(), -1));
	}
}
