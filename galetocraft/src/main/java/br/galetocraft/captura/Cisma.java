package br.galetocraft.captura;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mundo.Dia;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/**
 * O que um galeto do mato guarda da Pena de cada jogador: quantas vezes já escapou hoje e se cismou. Mora no galeto e é salvo
 * com ele, então sair do mundo e voltar não zera nada. No outro dia ({@link Dia}), ou depois da Quirera, ele esquece; só não
 * esquece que já escapou uma vez (a Pena Teimosa vive disso).
 */
public final class Cisma {
	/**
	 * @param erros  quantas vezes ele escapou deste jogador hoje, no mato e na Rinha: cada uma soma na conta
	 * @param gastas quantas tentativas no mato já se foram; todas, e ele cisma
	 * @param dia    o dia da última
	 */
	record Birra(int erros, int gastas, long dia) {
		static final Codec<Birra> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.optionalFieldOf("erros", 0).forGetter(Birra::erros),
				Codec.INT.optionalFieldOf("gastas", 0).forGetter(Birra::gastas),
				Codec.LONG.optionalFieldOf("dia", 0L).forGetter(Birra::dia)).apply(i, Birra::new));

		boolean limpa() {
			return erros == 0 && gastas == 0;
		}
	}

	/** Todos veem, mas a plaquinha da mira só conta a birra de quem está olhando. */
	private static final AttachmentType<Map<UUID, Birra>> TIPO = AttachmentRegistry.create(GaletocraftMod.id("cisma"), b -> {
		final Codec<Map<UUID, Birra>> codec = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Birra.CODEC);
		b.persistent(codec).syncWith(ByteBufCodecs.fromCodec(codec), AttachmentSyncPredicate.all());
	});
	private static final Birra NENHUMA = new Birra(0, 0, 0);

	private Cisma() {}

	static void registrar() {
		GaletocraftMod.LOGGER.debug("Cisma dos galetos do mato: {}", TIPO);
	}

	private static Birra de(GaloEntity g, Player j) {
		return g.getAttachedOrElse(TIPO, Map.of()).getOrDefault(j.getUUID(), NENHUMA);
	}

	/** Quantas vezes ele já escapou deste jogador hoje. */
	public static int erros(GaloEntity g, Player j) {
		return de(g, j).erros();
	}

	/** Quantas tentativas no mato este jogador já gastou com ele hoje. */
	public static int gastas(GaloEntity g, Player j) {
		return de(g, j).gastas();
	}

	/** Não aceita mais Pena deste jogador por hoje (no cliente também). */
	public static boolean cismado(GaloEntity g, Player j) {
		return gastas(g, j) >= ContaDaPena.TENTATIVAS;
	}

	/** Já escapou deste jogador algum dia. */
	public static boolean escapou(GaloEntity g, Player j) {
		return g.getAttachedOrElse(TIPO, Map.of()).containsKey(j.getUUID());
	}

	/** Escapou agora. Quantas tentativas do mato isso gastou: 0 na Rinha, 1 no mato, todas com a Pena de Primeira. */
	static void escapar(GaloEntity g, Player j, int gastou) {
		mudar(g, m -> {
			final Birra b = m.getOrDefault(j.getUUID(), NENHUMA);
			m.put(j.getUUID(), new Birra(b.erros() + 1, Math.min(ContaDaPena.TENTATIVAS, b.gastas() + gastou), Dia.hoje((ServerLevel) g.level())));
			return m;
		});
	}

	/** Comeu Quirera: não está mais de birra com ninguém. */
	static void esquecer(GaloEntity g) {
		mudar(g, m -> {
			m.replaceAll((quem, b) -> new Birra(0, 0, b.dia()));
			return m;
		});
	}

	/** Tem alguém com quem ele está cismado? */
	static boolean comAlguem(GaloEntity g) {
		return g.getAttachedOrElse(TIPO, Map.of()).values().stream().anyMatch(b -> b.gastas() >= ContaDaPena.TENTATIVAS);
	}

	/** Servidor, de tempos em tempos e antes de cada tentativa: virou o dia, passou a birra. */
	public static void arejar(GaloEntity g) {
		final Map<UUID, Birra> m = g.getAttached(TIPO);
		if (m == null || m.values().stream().allMatch(Birra::limpa))
			return;
		final long hoje = Dia.hoje((ServerLevel) g.level());
		if (m.values().stream().anyMatch(b -> !b.limpa() && b.dia() != hoje))
			mudar(g, n -> {
				n.replaceAll((quem, b) -> b.dia() == hoje ? b : new Birra(0, 0, b.dia()));
				return n;
			});
	}

	private static void mudar(GaloEntity g, UnaryOperator<Map<UUID, Birra>> como) {
		final Map<UUID, Birra> antes = g.getAttached(TIPO);
		final Map<UUID, Birra> depois = como.apply(antes == null ? new HashMap<>() : new HashMap<>(antes));
		if (!depois.isEmpty())
			g.setAttached(TIPO, Map.copyOf(depois));
	}
}
