package br.galetocraft.teste.cena;

import br.galetocraft.GaletocraftMod;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Retratos de todos os itens do mod: em baús cheios, do jeito que o inventário mostra, e os móveis na mão e no chão. */
public final class RetratosItensCena implements CenaNoJogo {
	private static final int POR_BAU = 54;

	@Override
	public void rodar(Palco palco) {
		palco.limpar();
		palco.comando("clear @p");
		List<Item> itens = palco.noServidor(p -> BuiltInRegistries.ITEM.stream().filter(i -> BuiltInRegistries.ITEM.getKey(i).getNamespace().equals(GaletocraftMod.id("x").getNamespace()))
				.sorted(Comparator.comparing((Item i) -> BuiltInRegistries.ITEM.getKey(i).getPath().endsWith("_spawn_egg")).thenComparing(i -> BuiltInRegistries.ITEM.getKey(i).getPath())).toList());
		palco.conferir(itens.size() >= 40, "o mod tem os itens dele (" + itens.size() + ")");
		int antes = palco.noCliente(mc -> mc.options.guiScale().get());
		palco.fazerNoCliente(mc -> {
			mc.options.guiScale().set(2);
			mc.resizeDisplay();
		});
		for (int bau = 0; bau * POR_BAU < itens.size(); bau++) {
			List<Item> parte = itens.subList(bau * POR_BAU, Math.min(itens.size(), (bau + 1) * POR_BAU));
			palco.fazerNoServidor(p -> {
				SimpleContainer c = new SimpleContainer(POR_BAU);
				for (int i = 0; i < parte.size(); i++)
					c.setItem(i, new ItemStack(parte.get(i)));
				p.openMenu(new SimpleMenuProvider((id, inv, quem) -> ChestMenu.sixRows(id, inv, c), Component.literal("Itens")));
			});
			palco.esperar(20);
			palco.foto("bau_" + bau);
			palco.fazerNoServidor(p -> p.closeContainer());
			palco.esperar(5);
		}
		palco.fazerNoCliente(mc -> {
			mc.options.guiScale().set(antes);
			mc.resizeDisplay();
		});
		for (String nome : List.of("poleiro", "escada_galinheiro", "espantalho", "galo_do_telhado", "cadeira_mare", "cordel")) {
			palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(nome)))));
			palco.comando("tp @p 0.5 -60 0.5 0 8");
			palco.esperar(20);
			palco.foto("mao_" + nome);
			palco.fazerNoCliente(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			palco.esperar(8);
			palco.foto("frente_" + nome);
			palco.fazerNoCliente(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		}
		palco.comando("clear @p");
		palco.semNinguem();
		palco.limpar();
	}
}
