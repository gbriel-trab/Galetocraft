package br.galetocraft.trabalho.obra;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * O Livro de Plantas de cada pessoa: as casas que ela mediu pelas vilas do mundo, cada uma na cor em que a viu primeiro, e as estátuas de
 * galeto que ganhou. As do começo todo mundo conhece. Quem está no modo criativo levanta qualquer uma.
 */
public final class Livro {
	private static final Codec<Map<String, String>> CODEC = Codec.unboundedMap(Codec.STRING, Codec.STRING);
	private static final AttachmentType<Map<String, String>> TIPO = AttachmentRegistry.create(GaletocraftMod.id("plantas"),
			b -> b.persistent(CODEC).copyOnDeath().syncWith(ByteBufCodecs.fromCodec(CODEC), AttachmentSyncPredicate.targetOnly()));

	/** Servidor → a própria pessoa: entrou uma planta no livro dela. */
	public record Aprendeu(String planta, String variante) implements CustomPacketPayload {
		public static final Type<Aprendeu> TIPO = new Type<>(GaletocraftMod.id("planta_nova"));
		static final StreamCodec<RegistryFriendlyByteBuf, Aprendeu> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Aprendeu::planta, ByteBufCodecs.STRING_UTF8, Aprendeu::variante,
				Aprendeu::new);

		@Override
		public Type<Aprendeu> type() {
			return TIPO;
		}
	}

	private Livro() {}

	static void registrar() {
		GaletocraftMod.LOGGER.debug("Livro de Plantas: {}", TIPO);
		PayloadTypeRegistry.playS2C().register(Aprendeu.TIPO, Aprendeu.CODEC);
	}

	private static Map<String, String> de(Player quem) {
		return quem.getAttachedOrElse(TIPO, Map.of());
	}

	/** Esta planta está no livro desta pessoa? */
	public static boolean tem(Player quem, String planta) {
		final Plantas.Folha f = Plantas.folha(planta);
		return f != null && (f.doComeco() || de(quem).containsKey(planta));
	}

	/** Ela pode levantar esta casa? */
	public static boolean pode(Player quem, String planta) {
		return Plantas.folha(planta) != null && (tem(quem, planta) || quem.hasInfiniteMaterials());
	}

	/** Em que cor esta pessoa conhece esta planta: a que ela mediu ou, se nunca mediu, a primeira. */
	public static String variante(Player quem, String planta) {
		final Plantas.Folha f = Plantas.folha(planta);
		final List<String> todas = f == null ? List.of("") : f.variantes();
		final String dela = de(quem).get(planta);
		return dela != null && todas.contains(dela) ? dela : todas.getFirst();
	}

	/** Quantas deste povo ela já tem (null = de todos). As do começo não contam: ninguém as procura. As estátuas se contam à parte. */
	public static int quantas(Player quem, @Nullable String povo) {
		return (int) deste(povo).filter(f -> tem(quem, f.id())).count();
	}

	/** Quantas há para achar deste povo (null = de todos). */
	public static int todas(@Nullable String povo) {
		return (int) deste(povo).count();
	}

	private static Stream<Plantas.Folha> deste(@Nullable String povo) {
		return Plantas.todas().stream().filter(f -> !f.doComeco() && (povo == null ? f.deQuem() == null : f.povo().equals(povo)));
	}

	/** Ela ganhou a estátua desta espécie. False = já tinha. */
	public static boolean ganharEstatua(ServerPlayer quem, String especie) {
		return aprender(quem, new Plantas.Qual(Plantas.estatua(especie), ""));
	}

	/** Põe esta planta no livro. False = já estava, ou ela não existe. */
	public static boolean aprender(ServerPlayer quem, Plantas.Qual qual) {
		final Plantas.Folha f = Plantas.folha(qual.id());
		if (f == null || tem(quem, qual.id()))
			return false;
		final Map<String, String> l = new TreeMap<>(de(quem));
		l.put(qual.id(), f.variantes().contains(qual.variante()) ? qual.variante() : f.variantes().getFirst());
		quem.setAttached(TIPO, Map.copyOf(l));
		ServerPlayNetworking.send(quem, new Aprendeu(qual.id(), l.get(qual.id())));
		return true;
	}

	/** Só para o teste automático: um livro só com as do começo. */
	public static void testeEsquecer(ServerPlayer quem) {
		quem.removeAttached(TIPO);
	}
}
