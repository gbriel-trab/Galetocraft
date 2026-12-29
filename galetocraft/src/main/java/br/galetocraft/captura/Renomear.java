package br.galetocraft.captura;

import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.registro.ModRegras;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** O nome próprio de um galeto, que a pessoa muda quando quiser. Vazio, ele volta a ter o nome da espécie. */
public final class Renomear {
	/** Quantas letras cabem: é o que aparece inteiro no cartão da Rinha e no time ao lado da tela. */
	public static final int TAMANHO = 14;

	/** Cliente → servidor: este galeto passa a se chamar assim. */
	public record Pedido(UUID galeto, String nome) implements CustomPacketPayload {
		public static final Type<Pedido> TIPO = new Type<>(GaletocraftMod.id("renomear"));
		static final StreamCodec<RegistryFriendlyByteBuf, Pedido> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Pedido::galeto,
				ByteBufCodecs.stringUtf8(TAMANHO * 4), Pedido::nome, Pedido::new);

		@Override
		public Type<Pedido> type() {
			return TIPO;
		}
	}

	private Renomear() {}

	public static void registrar() {
		PayloadTypeRegistry.playC2S().register(Pedido.TIPO, Pedido.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Pedido.TIPO, (p, ctx) -> renomear(ctx.player(), p.galeto(), p.nome()));
	}

	/** O que a pessoa escreveu, pronto para guardar: sem código de cor, sem letra invisível e até {@value #TAMANHO} letras. */
	public static String limpar(String escrito) {
		return Apelidos.limpar(escrito, TAMANHO);
	}

	/** Só vale para um galeto da própria pessoa, e num mundo que deixa escrever nomes. Devolve se mudou. */
	public static boolean renomear(ServerPlayer p, UUID galeto, String escrito) {
		final EquipeTreinador.Guardado g = EquipeTreinador.de(p).achar(galeto);
		if (g == null)
			return false;
		final String nome = limpar(escrito);
		if (!nome.isEmpty() && p.level().getGameRules().get(ModRegras.SO_NOMES_PRONTOS)) {
			p.displayClientMessage(Textos.t("nome.so_prontos").withStyle(ChatFormatting.GRAY), true);
			return false;
		}
		if (nome.equals(g.memoria().nomeProprio()))
			return false;
		EquipeTreinador.gravar(p, EquipeTreinador.de(p).mudar(galeto, x -> x.comMemoria(x.memoria().comNome(nome))));
		ColoEMontaria.mudouDeNome(p, galeto);
		return true;
	}
}
