package br.galetocraft.balanca;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.balanca.Recordes.Linha;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * "O seu Taturico pesa 9,4 quilos? Vai para o quadro!" No largo de toda vila há uma balança ({@link BalancaBlock}), e dá para fazer uma em casa.
 * Quem clica nela escolhe um galeto do Bando; ele pula no estrado, o ponteiro gira e pára, e o livro do mundo ({@link Recordes}) diz se ele é o
 * mais pesado ou o mais levinho da espécie. O peso vem de {@link br.galetocraft.galo.Peso}: não dá força nem muda preço.
 * <p>
 * Aqui estão as portas da balança; o que se passa em cima dela é a {@link Pesagem}.
 */
public final class Balanca {
	/** De que distância do estrado ainda se chama um galeto, em blocos; um pouco mais longe, quem está em cima desce. */
	public static final double ALCANCE = 8, SAIU = 11;

	/** Servidor → cliente: a balança em que se clicou e o livro inteiro, na ordem da Galeria. */
	public record Abrir(BlockPos onde, List<Linha> livro) implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("balanca_abrir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Abrir::onde, Linha.REDE.apply(ByteBufCodecs.list(256)), Abrir::livro,
				Abrir::new);

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: este sobe. */
	public record Pesar(BlockPos onde, UUID galeto) implements CustomPacketPayload {
		public static final Type<Pesar> TIPO = new Type<>(GaletocraftMod.id("balanca_pesar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Pesar> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Pesar::onde, UUIDUtil.STREAM_CODEC, Pesar::galeto, Pesar::new);

		@Override
		public Type<Pesar> type() {
			return TIPO;
		}
	}

	/**
	 * Servidor → cliente, quando o ponteiro pára.
	 *
	 * @param maior ele bateu o recorde do mais pesado (e {@code menor}, o do mais levinho)
	 * @param linha como o livro ficou
	 */
	public record Pesou(UUID galeto, int peso, boolean maior, boolean menor, Linha linha) implements CustomPacketPayload {
		public static final Type<Pesou> TIPO = new Type<>(GaletocraftMod.id("balanca_pesou"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Pesou> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Pesou::galeto, ByteBufCodecs.VAR_INT, Pesou::peso,
				ByteBufCodecs.BOOL, Pesou::maior, ByteBufCodecs.BOOL, Pesou::menor, Linha.REDE, Pesou::linha, Pesou::new);

		@Override
		public Type<Pesou> type() {
			return TIPO;
		}
	}

	/** Só com o mundo aberto: quem está em cima de cada balança. */
	private static final Map<GlobalPos, Pesagem> EM_CIMA = new HashMap<>();

	private Balanca() {}

	public static void registrar() {
		BalancaBlock.registrar();
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playS2C().register(Pesou.TIPO, Pesou.CODEC);
		PayloadTypeRegistry.playC2S().register(Pesar.TIPO, Pesar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Pesar.TIPO, (p, ctx) -> pesar(ctx.player(), p.onde(), p.galeto()));
		ServerPlayerEvents.LEAVE.register(Balanca::recolher);
		ServerTickEvents.END_SERVER_TICK.register(s -> EM_CIMA.values().removeIf(p -> !p.tick()));
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
			EM_CIMA.values().forEach(Pesagem::fechar);
			EM_CIMA.clear();
		});
	}

	/** Clicaram numa balança: qualquer pessoa abre o livro, mesmo com outra pesando. */
	static void clicou(ServerPlayer p, BlockPos onde) {
		if (!p.isSpectator() && !GerenciadorRinhas.emRinha(p) && p.level().getBlockEntity(onde) instanceof BalancaMemoria)
			ServerPlayNetworking.send(p, new Abrir(onde, Recordes.de(p.level()).todas(p.level().getSeed())));
	}

	private static void pesar(ServerPlayer p, BlockPos onde, UUID qual) {
		final ServerLevel mundo = p.level();
		if (!p.isAlive() || p.isSpectator() || GerenciadorRinhas.emRinha(p) || !p.blockPosition().closerThan(onde, ALCANCE) || !(mundo.getBlockEntity(onde) instanceof BalancaMemoria m))
			return;
		final Guardado g = EquipeTreinador.de(p).equipe().stream().filter(x -> x.id().equals(qual)).findFirst().orElse(null);
		final GlobalPos la = GlobalPos.of(mundo.dimension(), onde);
		final Pesagem ja = EM_CIMA.get(la);
		if (g == null || ja != null && (ja.quem != p || ja.acabouDeChegar(qual)))
			return; // a tela já mostra que é a vez de outra pessoa, ou foi um clique a mais no mesmo
		recolher(p);
		final Pesagem nova = Pesagem.chamar(p, m, g);
		if (nova != null)
			EM_CIMA.put(la, nova);
	}

	/** O que esta pessoa pôs em cima de alguma balança desce. */
	private static void recolher(ServerPlayer p) {
		EM_CIMA.values().removeIf(x -> {
			if (x.quem != p)
				return false;
			x.fechar();
			return true;
		});
	}

	/** Tiraram a balança do lugar. */
	static void tirada(ServerLevel mundo, BlockPos onde) {
		final Pesagem p = EM_CIMA.remove(GlobalPos.of(mundo.dimension(), onde));
		if (p != null)
			p.fechar();
	}

	// ---------------------------------------------------------------- para as provas

	public static @Nullable Pesagem testeEmCima(ServerLevel mundo, BlockPos onde) {
		return EM_CIMA.get(GlobalPos.of(mundo.dimension(), onde));
	}

	public static void testePesar(ServerPlayer p, BlockPos onde, UUID qual) {
		pesar(p, onde, qual);
	}
}
