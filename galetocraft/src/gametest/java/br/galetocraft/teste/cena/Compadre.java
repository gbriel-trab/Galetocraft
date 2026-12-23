package br.galetocraft.teste.cena;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import br.galetocraft.captura.EquipeTreinador;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.impl.event.interaction.FakePlayerNetworkHandler;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;

/** Um segundo jogador de verdade no servidor, sem computador do outro lado: anda, monta, senta e aparece para o primeiro. */
@SuppressWarnings("UnstableApiUsage")
final class Compadre {
	/** Quem está no servidor: ele não entra na lista de jogadores do Minecraft, então quem chega precisa ser apresentado a ele. */
	private static final Map<UUID, ServerPlayer> AQUI = new LinkedHashMap<>();
	static {
		ServerPlayConnectionEvents.JOIN.register((conexao, envio, servidor) -> AQUI.values().stream().filter(p -> p.level().getServer() == servidor)
				.forEach(p -> envio.sendPacket(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(p)))));
	}

	private Compadre() {}

	/** Entra no mundo ali, com este bando. */
	static ServerPlayer entrar(ServerPlayer visto, String nome, double x, double z, String... bando) {
		final ServerLevel mundo = (ServerLevel) visto.level();
		final ServerPlayer p = new ServerPlayer(mundo.getServer(), mundo, new GameProfile(UUID.nameUUIDFromBytes(nome.getBytes()), nome), ClientInformation.createDefault());
		p.connection = new FakePlayerNetworkHandler(p);
		p.snapTo(x, -60, z, 0, 0);
		EquipeTreinador eq = new EquipeTreinador(List.of(), List.of(), true, true);
		for (String g : bando)
			eq = eq.comCapturado(Palco.galeto(g, visto.getRandom()));
		EquipeTreinador.gravar(p, eq);
		visto.connection.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(p)));
		AQUI.put(p.getUUID(), p);
		mundo.addNewPlayer(p);
		return p;
	}

	static ServerPlayer achar(ServerPlayer visto, String nome) {
		return visto.level().getPlayerByUUID(UUID.nameUUIDFromBytes(nome.getBytes())) instanceof ServerPlayer p ? p : null;
	}

	/** As teclas que ele está segurando. */
	static void teclas(ServerPlayer p, boolean pula, boolean agacha) {
		p.setLastClientInput(new Input(false, false, false, false, pula, agacha, false));
		p.setShiftKeyDown(agacha);
	}

	/** Sai do servidor. */
	static void sair(ServerPlayer visto, String nome) {
		final ServerPlayer p = achar(visto, nome);
		AQUI.remove(p.getUUID());
		// os dois avisos que o jogo dá quando alguém sai: o da conexão e o do servidor
		ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(p.connection, visto.level().getServer());
		ServerPlayerEvents.LEAVE.invoker().onLeave(p);
		((ServerLevel) p.level()).removePlayerImmediately(p, Entity.RemovalReason.UNLOADED_WITH_PLAYER);
		visto.connection.send(new ClientboundPlayerInfoRemovePacket(List.of(p.getUUID())));
	}
}
