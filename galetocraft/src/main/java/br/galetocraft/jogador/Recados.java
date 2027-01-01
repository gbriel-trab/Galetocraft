package br.galetocraft.jogador;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * Os recados: um aviso grande (um Mestre acampou, a Pena voltou, o reduto cresceu) passa depressa na tela, e os vinte últimos
 * ficam guardados para reler numa página do Galetário, com o dia e, quando há um, o lugar.
 */
public final class Recados {
	static final int QUANTOS = 20;
	private static final long DIA = 24000;

	/** De que o recado fala: é o desenho dele na página. */
	public enum Assunto {
		AVISO, MESTRE, CADEIRA, NOITE, PLUMA, GALISTA, RIVAL, REDUTO, MATO, PENA, ALA, CARTELA, ESCADA, NOME, VILA, TROFEU, CHEFE, BASE, NINHO, ENCANTADO, ATLAS;

		/** Um assunto que esta versão não conhece vira um aviso qualquer. */
		private static final Codec<Assunto> CODEC = Codec.STRING.xmap(Assunto::de, Assunto::id);

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		private static Assunto de(String id) {
			return Arrays.stream(values()).filter(a -> a.id().equals(id)).findFirst().orElse(AVISO);
		}
	}

	/** @param dia o dia do mundo, a contar do zero */
	public record Recado(Assunto assunto, Component texto, long dia, Optional<GlobalPos> onde, boolean lido) {
		static final Codec<Recado> CODEC = RecordCodecBuilder.create(i -> i.group(
				Assunto.CODEC.optionalFieldOf("assunto", Assunto.AVISO).forGetter(Recado::assunto),
				ComponentSerialization.CODEC.fieldOf("texto").forGetter(Recado::texto),
				Codec.LONG.optionalFieldOf("dia", 0L).forGetter(Recado::dia),
				GlobalPos.CODEC.optionalFieldOf("onde").forGetter(Recado::onde),
				Codec.BOOL.optionalFieldOf("lido", false).forGetter(Recado::lido)).apply(i, Recado::new));
		static final StreamCodec<RegistryFriendlyByteBuf, Recado> REDE = StreamCodec.composite(
				ByteBufCodecs.stringUtf8(16).map(Assunto::de, Assunto::id), Recado::assunto,
				ComponentSerialization.STREAM_CODEC, Recado::texto,
				ByteBufCodecs.VAR_LONG, Recado::dia,
				GlobalPos.STREAM_CODEC.apply(ByteBufCodecs::optional), Recado::onde,
				ByteBufCodecs.BOOL, Recado::lido, Recado::new);

		Recado leu() {
			return new Recado(assunto, texto, dia, onde, true);
		}
	}

	/** Do mais novo para o mais velho. */
	private static final AttachmentType<List<Recado>> TIPO = AttachmentRegistry.create(GaletocraftMod.id("recados"),
			b -> b.persistent(Recado.CODEC.listOf()).copyOnDeath()
					.syncWith(Recado.REDE.apply(ByteBufCodecs.list(QUANTOS)), AttachmentSyncPredicate.targetOnly()));

	/** Cliente → servidor: a página foi aberta, e tudo o que há nela está lido. */
	public record Lidos() implements CustomPacketPayload {
		public static final Type<Lidos> TIPO = new Type<>(GaletocraftMod.id("recados_lidos"));
		static final StreamCodec<RegistryFriendlyByteBuf, Lidos> CODEC = StreamCodec.unit(new Lidos());

		@Override
		public Type<Lidos> type() {
			return TIPO;
		}
	}

	private Recados() {}

	public static void registrar() {
		PayloadTypeRegistry.playC2S().register(Lidos.TIPO, Lidos.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Lidos.TIPO, (pacote, ctx) -> ler(ctx.player()));
	}

	public static List<Recado> de(Player jogador) {
		return jogador.getAttachedOrElse(TIPO, List.of());
	}

	/** Quantos ele ainda não leu. */
	public static int novos(Player jogador) {
		return (int) de(jogador).stream().filter(r -> !r.lido()).count();
	}

	/**
	 * Mostra o aviso (o da conversa espera a cena do fim da Rinha, se houver uma) e guarda para reler.
	 *
	 * @param naFaixa em cima da barra de itens, e não na conversa
	 * @param onde    o lugar de que ele fala, neste mesmo mundo; null = nenhum
	 */
	public static void avisar(ServerPlayer jogador, Assunto assunto, Component texto, ChatFormatting cor, boolean naFaixa, @Nullable BlockPos onde) {
		final Component linha = texto.copy().withStyle(cor);
		if (naFaixa)
			jogador.displayClientMessage(linha, true);
		else
			GerenciadorRinhas.dizer(jogador, linha);
		guardar(jogador, assunto, texto, onde);
	}

	/** Só guarda: quem chama já mostrou. Quem recebe o primeiro da vida fica sabendo onde eles moram. */
	public static void guardar(ServerPlayer jogador, Assunto assunto, Component texto, @Nullable BlockPos onde) {
		guardarEm(jogador, assunto, texto, onde == null ? null : GlobalPos.of(jogador.level().dimension(), onde.immutable()));
	}

	/** O mesmo, com o lugar em qualquer mundo, e não só neste em que ele está. */
	public static void guardarEm(ServerPlayer jogador, Assunto assunto, Component texto, @Nullable GlobalPos onde) {
		final boolean primeiro = !jogador.hasAttached(TIPO);
		jogador.setAttached(TIPO, com(de(jogador), new Recado(assunto, texto, Math.floorDiv(jogador.level().getDayTime(), DIA), Optional.ofNullable(onde), false)));
		if (primeiro)
			GerenciadorRinhas.dizer(jogador, Textos.t("recados.primeiro", Component.keybind("key.galetocraft.galetario")).withStyle(ChatFormatting.GRAY));
	}

	/** Este em cima dos outros; o que passa da conta, o mais velho, vai embora. */
	static List<Recado> com(List<Recado> antes, Recado novo) {
		return Stream.concat(Stream.of(novo), antes.stream()).limit(QUANTOS).toList();
	}

	private static void ler(ServerPlayer jogador) {
		if (novos(jogador) > 0)
			jogador.setAttached(TIPO, de(jogador).stream().map(Recado::leu).toList());
	}

	/** Só para o teste automático: como quem nunca recebeu um. */
	public static void testeEsquecer(ServerPlayer jogador) {
		jogador.removeAttached(TIPO);
	}
}
