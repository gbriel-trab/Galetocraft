package br.galetocraft.mapa;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * Os lugares que cada jogador conhece e que o mapa mostra: fogueira de Mestre, vila, comerciante, reduto, poleiro... Cada
 * parte do jogo registra a sua {@link Fonte}; o mapa só junta e manda ({@link MapaRede}). O mapa nunca mostra o que o jogador
 * não conhece: é a fonte que decide isso.
 */
public final class Lugares {
	/**
	 * @param tipo o desenho do lugar no mapa: "mestre", "cadeira", "galista", "rival", "reduto", "poleiro", "ninho", "vila",
	 *             "comerciante", "mascate", "pedido" (o que alguém de uma vila espera do jogador), "queda" (onde o jogador caiu)
	 * @param nome o que aparece com o mouse em cima
	 */
	public record Lugar(String tipo, ResourceKey<Level> mundo, BlockPos onde, Component nome) {
		static final StreamCodec<RegistryFriendlyByteBuf, Lugar> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Lugar::tipo,
				ResourceKey.streamCodec(Registries.DIMENSION), Lugar::mundo, BlockPos.STREAM_CODEC, Lugar::onde, ComponentSerialization.STREAM_CODEC, Lugar::nome,
				Lugar::new);
	}

	@FunctionalInterface
	public interface Fonte {
		/** Entrega os lugares deste tipo que o jogador conhece. Roda no servidor, de tempos em tempos: tem de ser rápido. */
		void juntar(ServerPlayer jogador, Consumer<Lugar> saida);
	}

	private static final List<Fonte> FONTES = new ArrayList<>();
	/** A queda a que ele já voltou. Não passa de uma vida para a outra: a queda seguinte pode ser no mesmo lugar. */
	private static final AttachmentType<GlobalPos> QUEDA_VISTA = AttachmentRegistry.create(GaletocraftMod.id("queda_vista"), b -> b.persistent(GlobalPos.CODEC));

	private Lugares() {}

	public static void fonte(Fonte f) {
		FONTES.add(f);
	}

	/** Tudo o que este jogador conhece agora. */
	public static List<Lugar> de(ServerPlayer jogador) {
		final List<Lugar> l = new ArrayList<>();
		FONTES.forEach(f -> f.juntar(jogador, l::add));
		return l;
	}

	public static void registrar() {
		MapaRede.registrar();
		Notas.registrar();
		fonte(Lugares::queda);
	}

	/** Onde ele caiu da última vez, até ele voltar lá. Ao fundo do vazio ninguém volta: ali basta passar por cima. */
	private static void queda(ServerPlayer p, Consumer<Lugar> saida) {
		final GlobalPos onde = p.getLastDeathLocation().orElse(null);
		if (onde == null || onde.equals(p.getAttached(QUEDA_VISTA)))
			return;
		final BlockPos la = onde.pos().getY() < p.level().getMinY() ? onde.pos().atY(p.getBlockY()) : onde.pos();
		if (p.isAlive() && p.level().dimension() == onde.dimension() && la.closerThan(p.blockPosition(), DadosMapa.get().chegou()))
			p.setAttached(QUEDA_VISTA, onde);
		else
			saida.accept(new Lugar("queda", onde.dimension(), onde.pos(), Textos.t("mapa.lugar.queda")));
	}
}
