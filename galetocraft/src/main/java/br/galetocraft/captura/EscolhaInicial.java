package br.galetocraft.captura;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Escolha do galeto inicial (pedido do dono, 21/11/2026): na primeira entrada o jogador escolhe um dos 6 iniciais
 * (#001–#006) e ele começa no nível 1. Só aparecem para escolha os que já estão no jogo (modelo aprovado);
 * os outros ficam como "em breve" na tela.
 */
public final class EscolhaInicial {
	/** Números dos iniciais no Galetário. */
	public static final int PRIMEIRO = 1, ULTIMO = 6, NIVEL_INICIAL = 1;

	private EscolhaInicial() {}

	/** Servidor → cliente: abrir a tela de escolha. */
	public record Abrir() implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("inicial_abrir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.unit(new Abrir());

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: a espécie escolhida ("pirococo"). */
	public record Escolher(String especie) implements CustomPacketPayload {
		public static final Type<Escolher> TIPO = new Type<>(GaletocraftMod.id("inicial_escolher"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Escolher> CODEC = ByteBufCodecs.STRING_UTF8
				.<RegistryFriendlyByteBuf>cast().map(Escolher::new, Escolher::especie);

		@Override
		public Type<Escolher> type() {
			return TIPO;
		}
	}

	/** Os iniciais na ordem do Galetário. */
	public static List<Especie> iniciais() {
		final List<Especie> l = new ArrayList<>();
		for (int n = PRIMEIRO; n <= ULTIMO; n++) {
			final Especie e = DadosGaletocraft.get().especie(n);
			if (e != null)
				l.add(e);
		}
		return l;
	}

	/** O inicial já está no jogo (tem tipo de entidade registrado = modelo aprovado)? */
	public static boolean disponivel(Especie e) {
		return e != null && BuiltInRegistries.ENTITY_TYPE.containsKey(GaletocraftMod.id(e.id()));
	}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playC2S().register(Escolher.TIPO, Escolher.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Escolher.TIPO, (p, ctx) -> escolher(ctx.player(), p.especie()));
	}

	/** Pede ao cliente para abrir a escolha, se o jogador ainda não escolheu e não tem galetos. */
	public static void oferecer(ServerPlayer jogador) {
		final EquipeTreinador eq = EquipeTreinador.de(jogador);
		if (!eq.escolheuInicial() && eq.total() == 0 && ServerPlayNetworking.canSend(jogador, Abrir.TIPO))
			ServerPlayNetworking.send(jogador, new Abrir());
	}

	static void escolher(ServerPlayer jogador, String id) {
		final EquipeTreinador eq = EquipeTreinador.de(jogador);
		if (eq.escolheuInicial())
			return;
		final Especie esp = DadosGaletocraft.get().especie(id);
		if (esp == null || esp.numero() < PRIMEIRO || esp.numero() > ULTIMO || !disponivel(esp))
			return;
		final Individuo ind = Individuo.novo(esp, jogador.getRandom(), NIVEL_INICIAL);
		EquipeTreinador.gravar(jogador, eq.comInicial(new EquipeTreinador.Guardado(UUID.randomUUID(), esp.id(), ind, Memoria.deHoje(jogador))));
		Descobertas.capturar(jogador, esp, ind);
		jogador.level().playSound(null, jogador.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.3f);
		jogador.displayClientMessage(Component.literal(esp.nome() + " " + ind.sexo().simbolo + " entrou no seu bando! ")
				.withStyle(ChatFormatting.GOLD)
				.append(Component.literal("Aperte G para vê-lo e R para lançá-lo numa Rinha.").withStyle(ChatFormatting.YELLOW)), false);
	}
}
