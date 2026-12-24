package br.galetocraft.teste.cena;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.registro.ModItens;
import net.minecraft.client.CameraType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** Retratos da Pena de Captura nos cinco níveis: na mão de quem segura, vista de fora, na outra mão, na mochila, no quadro e no chão. */
public final class RetratosPenaCena implements CenaNoJogo {
	@Override
	public void rodar(Palco palco) {
		palco.limpar();
		palco.comando("clear @p");
		for (int nivel = 1; nivel <= 5; nivel++) {
			final long xp = DadosGaletocraft.get().xpTotalPena(nivel);
			palco.fazerNoServidor(p -> {
				p.setAttached(PenaDoJogador.TIPO, xp);
				p.getInventory().clearContent();
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItens.PENA_CAPTURA));
			});
			palco.comando("tp @p 0.5 -60 0.5 0 8");
			palco.esperar(25);
			palco.foto("mao_" + nivel);
			palco.fazerNoCliente(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			palco.esperar(10);
			palco.foto("frente_" + nivel);
			palco.fazerNoCliente(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			palco.esperar(10);
			palco.foto("costas_" + nivel);
			palco.fazerNoCliente(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		}
		palco.fazerNoServidor(p -> {
			p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItens.PENA_CAPTURA));
			p.getInventory().add(new ItemStack(ModItens.PENA_CAPTURA));
		});
		palco.esperar(25);
		palco.foto("duas_maos");
		palco.fazerNoCliente(mc -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
		palco.esperar(10);
		palco.foto("mochila");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("clear @p");
		palco.comando("fill -2 -60 4 2 -57 4 minecraft:oak_planks");
		for (int x = -1; x <= 1; x++)
			palco.comando("summon minecraft:item_frame " + x + " -58 3 {Facing:2b,Item:{id:\"galetocraft:pena_captura\",count:1}}");
		palco.comando("summon minecraft:item 0.5 -59.5 2.6 {Item:{id:\"galetocraft:pena_captura\",count:1},PickupDelay:32767s}");
		palco.comando("tp @p 0.5 -60 0.6 0 4");
		palco.esperar(25);
		palco.foto("quadro_e_chao");
		palco.comando("fill -2 -60 4 2 -57 4 minecraft:air");
		palco.fazerNoServidor(p -> p.setAttached(PenaDoJogador.TIPO, 0L));
		palco.semNinguem();
		palco.limpar();
		palco.conferirIgual(5, br.galetocraft.dados.Regras.nivelPena(DadosGaletocraft.get(), DadosGaletocraft.get().xpTotalPena(5)), "o último nível da Pena é o 5");
	}
}
