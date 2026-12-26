package br.galetocraft.vila;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import br.galetocraft.GaletocraftMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * Os pedidos que uma pessoa pegou e ainda não fez, de qualquer vila e de qualquer dia, e a conta de hoje. Só ela vê. Não há prazo nem
 * multa: um pedido fica anotado até ela fazer ou largar.
 *
 * @param dia   o dia de {@code pegos} e de {@code feitos}: passado ele, os dois não valem mais
 * @param pegos quantos ela já pegou nesse dia
 * @param feitos os desse dia que ela já fez: no quadro eles aparecem carimbados
 */
public record Anotados(List<Anotado> lista, long dia, int pegos, List<Feito> feitos) {
	/**
	 * Um pedido anotado. Numa vila, a coisa diz qual é.
	 *
	 * @param praca   o meio do largo da vila que pediu
	 * @param vila    o nome dela
	 * @param quadro  onde ele estava pregado
	 * @param pegou   em que dia ela o pegou
	 * @param levando a caixa já está com ela
	 */
	public record Anotado(GlobalPos praca, Component vila, BlockPos quadro, Bilhete bilhete, long pegou, boolean levando) {
		static final Codec<Anotado> CODEC = RecordCodecBuilder.create(i -> i.group(GlobalPos.CODEC.fieldOf("praca").forGetter(Anotado::praca),
				ComponentSerialization.CODEC.fieldOf("vila").forGetter(Anotado::vila), BlockPos.CODEC.fieldOf("quadro").forGetter(Anotado::quadro),
				Bilhete.CODEC.fieldOf("bilhete").forGetter(Anotado::bilhete), Codec.LONG.optionalFieldOf("pegou", 0L).forGetter(Anotado::pegou),
				Codec.BOOL.optionalFieldOf("levando", false).forGetter(Anotado::levando)).apply(i, Anotado::new));
		static final StreamCodec<RegistryFriendlyByteBuf, Anotado> NA_REDE = StreamCodec.composite(GlobalPos.STREAM_CODEC, Anotado::praca, ComponentSerialization.STREAM_CODEC, Anotado::vila,
				BlockPos.STREAM_CODEC, Anotado::quadro, Bilhete.NA_REDE, Anotado::bilhete, ByteBufCodecs.VAR_LONG, Anotado::pegou, ByteBufCodecs.BOOL, Anotado::levando, Anotado::new);

		boolean ehEste(GlobalPos praca, Coisa coisa) {
			return this.praca.equals(praca) && bilhete.coisa() == coisa;
		}

		Anotado comACaixa(boolean sim) {
			return new Anotado(praca, vila, quadro, bilhete, pegou, sim);
		}
	}

	public record Feito(GlobalPos praca, Coisa coisa) {
		static final Codec<Feito> CODEC = RecordCodecBuilder.create(i -> i.group(GlobalPos.CODEC.fieldOf("praca").forGetter(Feito::praca), Coisa.CODEC.fieldOf("coisa").forGetter(Feito::coisa))
				.apply(i, Feito::new));
		static final StreamCodec<RegistryFriendlyByteBuf, Feito> NA_REDE = StreamCodec.composite(GlobalPos.STREAM_CODEC, Feito::praca, Coisa.NA_REDE, Feito::coisa, Feito::new);
	}

	static final Anotados NADA = new Anotados(List.of(), 0, 0, List.of());
	static final Codec<Anotados> CODEC = RecordCodecBuilder.create(i -> i.group(Anotado.CODEC.listOf().optionalFieldOf("lista", List.of()).forGetter(Anotados::lista),
			Codec.LONG.optionalFieldOf("dia", 0L).forGetter(Anotados::dia), Codec.INT.optionalFieldOf("pegos", 0).forGetter(Anotados::pegos),
			Feito.CODEC.listOf().optionalFieldOf("feitos", List.of()).forGetter(Anotados::feitos)).apply(i, Anotados::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, Anotados> NA_REDE = StreamCodec.composite(Anotado.NA_REDE.apply(ByteBufCodecs.list()), Anotados::lista, ByteBufCodecs.VAR_LONG,
			Anotados::dia, ByteBufCodecs.VAR_INT, Anotados::pegos, Feito.NA_REDE.apply(ByteBufCodecs.list()), Anotados::feitos, Anotados::new);

	/** Salvo na pessoa; continua ao morrer. */
	static final AttachmentType<Anotados> TIPO = AttachmentRegistry.create(GaletocraftMod.id("pedidos"),
			b -> b.persistent(CODEC).copyOnDeath().syncWith(NA_REDE, AttachmentSyncPredicate.targetOnly()));

	static void registrar() {}

	/** Vale nos dois lados: no cliente, só para a própria pessoa. */
	public static Anotados de(Player p) {
		return p.getAttachedOrElse(TIPO, NADA);
	}

	/** A conta deste dia: a de um dia que já passou volta a zero. */
	public Anotados em(long hoje) {
		return dia == hoje ? this : new Anotados(lista, hoje, 0, List.of());
	}

	public @Nullable Anotado achar(GlobalPos praca, Coisa coisa) {
		return lista.stream().filter(a -> a.ehEste(praca, coisa)).findFirst().orElse(null);
	}

	public boolean fez(GlobalPos praca, Coisa coisa) {
		return feitos.contains(new Feito(praca, coisa));
	}

	/** Dá para pegar mais um hoje? Vale para a conta já {@link #em} hoje. */
	public boolean cabe() {
		return pegos < Pedido.PEGA_POR_DIA && lista.size() < Pedido.GUARDA;
	}

	Anotados com(Anotado novo) {
		final List<Anotado> l = new ArrayList<>(lista);
		l.add(novo);
		return new Anotados(List.copyOf(l), dia, pegos + 1, feitos);
	}

	/** Sem este. O que ela larga no mesmo dia em que pegou não conta como pego. */
	Anotados sem(Anotado este, boolean fez) {
		final List<Feito> f = new ArrayList<>(feitos);
		if (fez)
			f.add(new Feito(este.praca, este.bilhete.coisa()));
		return new Anotados(menos(a -> a == este), dia, !fez && este.pegou == dia ? Math.max(0, pegos - 1) : pegos, List.copyOf(f));
	}

	Anotados trocar(Anotado este, Anotado por) {
		return new Anotados(lista.stream().map(a -> a == este ? por : a).toList(), dia, pegos, feitos);
	}

	private List<Anotado> menos(Predicate<Anotado> quais) {
		return lista.stream().filter(quais.negate()).toList();
	}
}
