package br.galetocraft.captura;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Tela de golpes (pedido do dono, 21/11): o jogador escolhe quais golpes cada galeto leva para a Rinha. A
 * Concentração é fixa; os outros 4 saem dos golpes que ele já aprendeu. O servidor confere tudo antes de guardar.
 */
public final class EquiparGolpes {
	private EquiparGolpes() {}

	/** Cliente → servidor: o galeto (identidade permanente) e os golpes escolhidos, na ordem. */
	public record Equipar(UUID galeto, List<String> golpes) implements CustomPacketPayload {
		public static final Type<Equipar> TIPO = new Type<>(GaletocraftMod.id("equipar_golpes"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Equipar> CODEC = StreamCodec.composite(
				UUIDUtil.STREAM_CODEC, Equipar::galeto,
				ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(Individuo.VAGAS_GOLPES)), Equipar::golpes,
				Equipar::new);

		@Override
		public Type<Equipar> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		PayloadTypeRegistry.playC2S().register(Equipar.TIPO, Equipar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Equipar.TIPO, (p, ctx) -> equipar(ctx.player(), p.galeto(), p.golpes()));
	}

	/** Só aceita golpes que o galeto já aprendeu (sem a Concentração, que é fixa). */
	public static List<String> validos(Especie esp, Individuo ind, List<String> pedidos) {
		final List<String> ok = new ArrayList<>();
		if (esp == null)
			return ok;
		final List<Aprendizado.Item> sabe = Aprendizado.get().sabe(esp.numero(), ind);
		for (String id : pedidos)
			if (!"concentracao".equals(id) && !ok.contains(id) && ok.size() < Individuo.VAGAS_GOLPES
					&& sabe.stream().anyMatch(i -> i.id().equals(id)))
				ok.add(id);
		return ok;
	}

	/** Os golpes que este galeto escolheu e ainda sabe: o que saiu da ficha da espécie não segura a vaga de um novo. */
	public static List<String> escolhidos(Especie esp, Individuo ind) {
		return validos(esp, ind, ind.golpesEscolhidos());
	}

	static void equipar(ServerPlayer jogador, UUID id, List<String> pedidos) {
		final EquipeTreinador eq = EquipeTreinador.de(jogador);
		final List<EquipeTreinador.Guardado> todos = new ArrayList<>(eq.equipe());
		todos.addAll(eq.reservas());
		for (EquipeTreinador.Guardado g : todos) {
			if (!g.id().equals(id))
				continue;
			final Especie esp = DadosGaletocraft.get().especie(g.especie());
			g.individuo().escolherGolpes(validos(esp, g.individuo(), pedidos));
			EquipeTreinador.gravar(jogador, eq.copia());
			jogador.level().playSound(null, jogador.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, 1.0f);
			return;
		}
	}
}
