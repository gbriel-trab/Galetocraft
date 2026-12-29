package br.galetocraft.captura;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.texto.Textos;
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
 * Escolha do galeto inicial (pedido do dono, 21/11/2026): na primeira entrada o jogador escolhe um dos 8 iniciais,
 * um de cada elemento, na primeira forma (pedido de 29/12/2026: ele evolui no nível 20), e ele começa no nível 1. Até evoluir, aprende em dobro. Só aparecem para escolha os que já estão no jogo (modelo aprovado);
 * os outros ficam como "em breve" na tela.
 */
public final class EscolhaInicial {
	public static final int NIVEL_INICIAL = 1;
	/** Os números deles no Galetário, na ordem da tela: as oito primeiras formas, do Cinerim ao Corvino. */
	private static final List<Integer> NUMEROS = List.of(33, 34, 35, 36, 37, 38, 39, 40);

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
		return NUMEROS.stream().map(DadosGaletocraft.get()::especie).filter(Objects::nonNull).toList();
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

	/** Na entrada: abre a escolha para quem ainda não tem galeto nenhum. Quem já capturou um escolhe quando quiser, na tela do bando. */
	static void oferecerNaEntrada(ServerPlayer jogador) {
		if (EquipeTreinador.de(jogador).total() == 0)
			oferecer(jogador);
	}

	/** Pede ao cliente para abrir a escolha, se o jogador ainda não escolheu (a vez dele não se perde). */
	public static void oferecer(ServerPlayer jogador) {
		if (!EquipeTreinador.de(jogador).escolheuInicial() && ServerPlayNetworking.canSend(jogador, Abrir.TIPO))
			ServerPlayNetworking.send(jogador, new Abrir());
	}

	static void escolher(ServerPlayer jogador, String id) {
		final EquipeTreinador eq = EquipeTreinador.de(jogador);
		if (eq.escolheuInicial())
			return;
		final Especie esp = DadosGaletocraft.get().especie(id);
		if (esp == null || !NUMEROS.contains(esp.numero()) || !disponivel(esp))
			return;
		final Individuo ind = Individuo.novo(esp, jogador.getRandom(), NIVEL_INICIAL);
		ind.trazerDoNinho("", br.galetocraft.evolucao.Evolucao.NIVEL);
		final EquipeTreinador depois = eq.comInicial(new EquipeTreinador.Guardado(UUID.randomUUID(), esp.id(), ind, Memoria.deHoje(jogador)));
		EquipeTreinador.gravar(jogador, depois);
		Descobertas.capturar(jogador, esp, ind);
		final boolean noBando = depois.equipe().size() > eq.equipe().size();
		if (noBando)
			br.galetocraft.estreia.Estreia.comecar(jogador);
		jogador.level().playSound(null, jogador.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.3f);
		jogador.displayClientMessage(Textos.t(noBando ? "inicial.chegou" : "inicial.no_plantel", esp.nome(), ind.sexo().simbolo).withStyle(ChatFormatting.GOLD)
				.append(" ").append(Textos.t("inicial.teclas", Component.keybind("key.galetocraft.equipe"), Component.keybind("key.galetocraft.lancar"))
						.withStyle(ChatFormatting.YELLOW)), false);
	}
}
