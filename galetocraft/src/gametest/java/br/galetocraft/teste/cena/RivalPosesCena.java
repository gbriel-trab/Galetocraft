package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.registro.ModEntidades;
import br.galetocraft.rinha.EventosRinha;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.server.level.ServerPlayer;

/** Fotos da crista baixa em cada espécie, aos pares e de lado para a câmera: o galeto de sempre e o mesmo depois de perder a revanche. */
public final class RivalPosesCena implements CenaNoJogo {
	private static final int POR_FOTO = 3;

	@Override
	public void rodar(Palco palco) {
		final List<String> especies = ModEntidades.GALOS.stream().map(ModEntidades::id).toList();
		for (int i = 0; i < especies.size(); i += POR_FOTO) {
			palco.limpar();
			palco.esperar(25);
			palco.comando("gamemode spectator @p");
			final List<UUID> vencidos = new ArrayList<>();
			for (int k = 0; k < POR_FOTO && i + k < especies.size(); k++) {
				final double x = 5.4 - k * 4.4;
				palco.comando("summon galetocraft:" + especies.get(i + k) + " " + x + " -60 7.5 {Rotation:[60f,0f],NoAI:1b}");
				vencidos.add(RinhaNoPalco.indomado(palco, especies.get(i + k) + ":20", x - 2.1, 7.5));
			}
			palco.fazerNoServidor(p -> vencidos.forEach(id -> vencer(p, RinhaNoPalco.achar(p, id))));
			palco.comando("tp @p 0 -59.4 0.5 0 10");
			palco.esperar(45);
			palco.foto(String.format("%02d_de_lado", i / POR_FOTO));
			palco.conferir(palco.noServidor(p -> vencidos.stream().allMatch(id -> RinhaNoPalco.achar(p, id).papel() == br.galetocraft.entidade.Papel.RIVAL_VENCIDO)),
					"de crista baixa: " + especies.subList(i, Math.min(especies.size(), i + POR_FOTO)));
		}
	}

	private static void vencer(ServerPlayer p, GaloEntity g) {
		final ServerPlayer dono = FakePlayer.get((net.minecraft.server.level.ServerLevel) p.level(), new GameProfile(g.getUUID(), "Zeca"));
		for (EventosRinha.Fim fim : List.of(EventosRinha.Fim.DERROTA, EventosRinha.Fim.VITORIA))
			EventosRinha.TERMINOU.invoker().terminou(new EventosRinha.Resultado(dono, null, fim, List.of(), List.of(g.dadosEspecie()), 20, g, 5));
		g.setYRot(60);
		g.setYBodyRot(60);
		g.setYHeadRot(60);
		g.setCustomNameVisible(false); // um nome taparia o outro na foto
	}
}
