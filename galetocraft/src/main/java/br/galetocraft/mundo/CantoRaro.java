package br.galetocraft.mundo;

import java.util.List;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.registro.ModSons;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Cantou fora de hora (ideia 6): Renacocó, Frankocó, Sirenocó e Wukocó chegam cantando, cada um a sua melodia, e quem está
 * por perto ouve de que lado vem e vê penas douradas voando para lá ({@link PenaDourada}). Uma vez por encontro: quem avisa é
 * {@code spawn.Encontros}, na hora em que põe o galeto no mundo, e nada fica guardado para repetir.
 * <p>
 * As melodias são destes sons do Minecraft (sounds.json, "canto_raro.&lt;espécie&gt;.&lt;som&gt;"). Quem toca é o computador
 * de cada jogador, que também sabe se ele desligou o canto.
 */
public final class CantoRaro {
	/** Até onde se ouve, em blocos. */
	public static final double ALCANCE = 80;
	/** Começo do nome de todo som daqui: é por ele que o jogador baixa ou desliga (client/Opcoes). */
	public static final String PREFIXO = "canto_raro.";

	/**
	 * Uma nota da melodia.
	 *
	 * @param quando   ticks desde a chegada
	 * @param som      final do nome do som ("sino" em "canto_raro.renacoco.sino")
	 * @param semitons altura: 0 é o som como ele é; 12, uma oitava acima
	 * @param forca    de 0 a 1
	 */
	public record Nota(int quando, String som, int semitons, float forca) {
		/** O tom como o Minecraft pede (0,5 a 2). */
		public float tom() {
			return (float) Math.pow(2, semitons / 12.0);
		}
	}

	private static final Map<String, List<Nota>> MELODIAS = Map.of(
			// chama de cura: o fogo pega e três labaredas sobem, cada uma mais alta, até um brilho que fica no ar
			"renacoco", List.of(new Nota(0, "chama", -5, 0.35f), new Nota(8, "sino", -5, 0.8f), new Nota(11, "sino", 0, 0.9f),
					new Nota(20, "sino", 0, 0.8f), new Nota(23, "sino", 4, 0.9f), new Nota(32, "sino", 4, 0.8f), new Nota(35, "sino", 7, 1),
					new Nota(46, "brilho", 0, 1)),
			// trovão remendado: ronco manco, uma placa batendo, duas faíscas e o ronco de novo, embaixo da trovoada
			"frankoco", List.of(new Nota(0, "trovao", 0, 0.35f), new Nota(14, "ronco", 0, 1), new Nota(19, "ronco", 0, 0.85f),
					new Nota(30, "placa", -5, 0.5f), new Nota(34, "ronco", 6, 1), new Nota(44, "faisca", 9, 1), new Nota(46, "faisca", 3, 1),
					new Nota(56, "ronco", -4, 1)),
			// sereia: a flauta salta e desce devagar, com o eco por cima da água
			"sirenoco", List.of(new Nota(0, "flauta", -5, 0.55f), new Nota(14, "flauta", 3, 0.75f), new Nota(20, "eco", 3, 0.8f),
					new Nota(28, "flauta", 2, 0.6f), new Nota(36, "flauta", 0, 0.6f), new Nota(46, "flauta", -2, 0.6f),
					new Nota(58, "flauta", -5, 0.7f), new Nota(66, "eco", -5, 0.9f)),
			// rei da nuvem: um gongo e a viola pulando de galho em galho, na escala de cinco notas
			"wukoco", List.of(new Nota(0, "gongo", -7, 1), new Nota(8, "viola", 7, 0.7f), new Nota(11, "viola", 9, 0.7f),
					new Nota(14, "viola", 12, 0.8f), new Nota(20, "viola", 9, 0.7f), new Nota(23, "viola", 7, 0.7f), new Nota(26, "viola", 4, 0.75f),
					new Nota(33, "viola", 12, 0.9f)));

	/** Servidor → cliente: um raro acabou de chegar cantando neste lugar. */
	public record Chegou(String especie, double x, double y, double z) implements CustomPacketPayload {
		public static final Type<Chegou> TIPO = new Type<>(GaletocraftMod.id("canto_raro"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Chegou> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8,
				Chegou::especie, ByteBufCodecs.DOUBLE, Chegou::x, ByteBufCodecs.DOUBLE, Chegou::y, ByteBufCodecs.DOUBLE, Chegou::z, Chegou::new);

		public Vec3 onde() {
			return new Vec3(x, y, z);
		}

		@Override
		public Type<Chegou> type() {
			return TIPO;
		}
	}

	private CantoRaro() {}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(Chegou.TIPO, Chegou.CODEC);
		MELODIAS.forEach((especie, notas) -> notas.stream().map(Nota::som).distinct().forEach(som -> ModSons.registrar(PREFIXO + especie + "." + som)));
	}

	/** As espécies que chegam cantando. */
	public static java.util.Set<String> especies() {
		return MELODIAS.keySet();
	}

	/** Esta espécie tem melodia própria? */
	public static boolean tem(String especie) {
		return MELODIAS.containsKey(especie);
	}

	/** A melodia desta espécie, na ordem em que as notas tocam (vazia se ela não tem). */
	public static List<Nota> melodia(String especie) {
		return MELODIAS.getOrDefault(especie, List.of());
	}

	/** O som de uma nota. */
	public static Identifier som(String especie, Nota nota) {
		return GaletocraftMod.id(PREFIXO + especie + "." + nota.som());
	}

	/** Conta a quem está a até {@value #ALCANCE} blocos que este galeto chegou cantando. Devolve false se ele não é de cantar. */
	public static boolean avisar(GaloEntity g) {
		if (!tem(g.especie()) || !(g.level() instanceof ServerLevel mundo))
			return false;
		final Chegou aviso = new Chegou(g.especie(), g.getX(), g.getY(0.8), g.getZ());
		for (ServerPlayer p : mundo.players())
			if (p.position().closerThan(g.position(), ALCANCE) && ServerPlayNetworking.canSend(p, Chegou.TIPO))
				ServerPlayNetworking.send(p, aviso);
		return true;
	}
}
