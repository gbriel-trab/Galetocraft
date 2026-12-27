package br.galetocraft.teste;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.mojang.serialization.JsonOps;

import br.galetocraft.captura.BandosProntos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.desafio.Escada;
import br.galetocraft.desafio.EscadaBlock;
import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.teste.cena.EscadaCena;
import br.galetocraft.teste.cena.Palco;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * GALETO_ENTRADA=1: fecha e abre o mesmo mundo para conferir o que é salvo e o que acontece na entrada. Mundo de antes desta
 * versão com a Pena de nível 5 no item, 300 galetos, e o jogador que sai com a Pena nova ainda no chão.
 */
@SuppressWarnings("UnstableApiUsage")
public class EntradaTesteCliente implements FabricClientGameTest {
	private final List<String> falhas = new ArrayList<>();
	private ClientGameTestContext contexto;
	private TestSingleplayerContext mundo;

	@Override
	public void runTest(ClientGameTestContext contexto) {
		if (System.getenv("GALETO_ENTRADA") == null)
			return;
		this.contexto = contexto;
		TesteLeve.preparar(contexto, 854, 480);
		final TestWorldSave salvo;
		mundo = contexto.worldBuilder().create();
		try {
			TesteLeve.esperarMundo(contexto, mundo);
			salvo = mundo.getWorldSave();
			conferir(noServidor(p -> penas(p) == 1 && EquipeTreinador.de(p).recebeuPena()), "quem nunca jogou ganha a Pena na primeira entrada");
			// como o mundo de antes: a XP mora no item, e o jogador não tem nada anotado
			noServidor(p -> {
				p.removeAttached(PenaDoJogador.TIPO);
				p.removeAttached(BandosProntos.TIPO);
				p.getInventory().clearContent();
				final ItemStack pena = new ItemStack(ModItens.PENA_CAPTURA);
				pena.set(ModItens.PENA_XP, DadosGaletocraft.get().xpTotalPena(5));
				p.getInventory().setItem(2, pena);
				EquipeTreinador eq = new EquipeTreinador(List.of(), List.of(), true, true);
				for (int i = 0; i < 300; i++)
					eq = eq.comCapturado(Palco.galeto("taturico:" + (1 + i % 60), p.getRandom()));
				EquipeTreinador.gravar(p, eq);
				return null;
			});
			contexto.waitTicks(10);
		} finally {
			mundo.close();
		}

		mundo = salvo.open();
		try {
			TesteLeve.esperarMundo(contexto, mundo);
			contexto.waitTicks(20);
			conferir(noServidor(p -> PenaDoJogador.nivel(p) == 5 && p.getInventory().getItem(2).getOrDefault(ModItens.PENA_XP, 0L) == 0L), "na entrada o nível sai do item e entra no jogador");
			conferir(contexto.computeOnClient(mc -> PenaDoJogador.nivel(mc.player) == 5), "e a tela já sabe");
			conferir(noServidor(p -> forma(EquipeTreinador.de(p))).equals(contexto.computeOnClient(mc -> forma(mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA))))
					&& noServidor(p -> EquipeTreinador.de(p).total() == 300), "300 galetos voltam do arquivo e chegam inteiros à tela");
			conferir(noServidor(p -> penas(p) == 1), "quem já recebeu não ganha outra na entrada");

			// perdeu a Pena, dormiu e saiu do mundo com ela ainda no chão
			mundo.getServer().runCommand("setblock 3 -60 4 minecraft:white_bed[part=head,facing=south] strict");
			mundo.getServer().runCommand("setblock 3 -60 3 minecraft:white_bed[part=foot,facing=south] strict");
			mundo.getServer().runCommand("clear @p");
			mundo.getServer().runCommand("tp @p 1.5 -60 3.5 0 0");
			mundo.getServer().runCommand("time set 18000");
			contexto.waitTicks(5);
			noServidor(p -> p.startSleepInBed(new BlockPos(3, -60, 4)));
			for (int i = 0; i < 300 && noServidor(p -> chao(p) == 0); i++)
				contexto.waitTick();
			conferir(noServidor(p -> chao(p) == 1 && penas(p) == 0 && Palco.galetos(p).size() == 1), "o galeto deixou a Pena no chão");
		} finally {
			mundo.close();
		}

		mundo = salvo.open();
		try {
			TesteLeve.esperarMundo(contexto, mundo);
			contexto.waitTicks(20);
			conferir(noServidor(p -> penas(p) == 1 && chao(p) == 0), "saiu do mundo antes de pegar: a Pena está na mochila");
			conferir(noServidor(p -> Palco.galetos(p).isEmpty()), "e o galeto da visita não ficou no mundo");

			// no degrau 3 da escada, a Rinha começou e o jogador fecha o mundo sem terminar
			mundo.getServer().runCommand("fill -20 -60 -20 20 -50 20 minecraft:air");
			mundo.getServer().runCommand("tp @p 0.5 -60 0.5 0 12");
			contexto.waitTicks(10);
			conferir(noServidor(p -> {
				Escada.testePor(p, 3, 8);
				return EscadaCena.porNaMao(p, EscadaBlock.ESCADA, new BlockPos(0, -60, 3)) && Escada.subir(p, new BlockPos(0, -60, 3));
			}), "a Rinha da escada começou");
			contexto.waitTicks(20);
		} finally {
			mundo.close();
		}

		mundo = salvo.open();
		try {
			TesteLeve.esperarMundo(contexto, mundo);
			contexto.waitTicks(20);
			conferir(noServidor(p -> Escada.de(p).degrau() == 2 && Escada.de(p).recorde() == 8), "fechar o mundo no meio da Rinha da escada desce um degrau, como largar");
			conferir(noServidor(p -> !GerenciadorRinhas.emRinha(p) && Palco.galetos(p).isEmpty()), "e nada da Rinha ficou no mundo");
		} finally {
			mundo.close();
		}
		System.out.println("[ENTRADA] " + (falhas.isEmpty() ? "tudo certo" : falhas.size() + " erros"));
		if (!falhas.isEmpty())
			throw new AssertionError(String.join("\n", falhas));
	}

	private void conferir(boolean certo, String oQue) {
		System.out.println("[Entrada] " + (certo ? "OK  " : "ERRO ") + oQue);
		if (!certo)
			falhas.add("Entrada: " + oQue);
	}

	private <T> T noServidor(Function<ServerPlayer, T> acao) {
		return mundo.getServer().computeOnServer(s -> acao.apply(s.getPlayerList().getPlayers().get(0)));
	}

	private static String forma(EquipeTreinador eq) {
		return EquipeTreinador.CODEC.encodeStart(JsonOps.INSTANCE, eq).getOrThrow().toString();
	}

	private static int penas(Player p) {
		int n = 0;
		for (ItemStack i : p.getInventory())
			if (i.is(ModItens.PENA_CAPTURA))
				n += i.getCount();
		return n;
	}

	private static int chao(ServerPlayer p) {
		return p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(64), i -> i.getItem().is(ModItens.PENA_CAPTURA)).size();
	}
}
