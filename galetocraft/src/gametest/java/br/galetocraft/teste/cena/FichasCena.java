package br.galetocraft.teste.cena;

import br.galetocraft.itens.FichaDoItem;
import br.galetocraft.registro.AbaDoMod;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.itemgroup.v1.FabricCreativeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;

/** As abas do modo criativo e a ficha de cada item: todo item do mod tem figura, fita com o assunto, moldura da cor dele e uma linha que diz para que serve. */
public final class FichasCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.fazerNoServidor(p -> p.setGameMode(GameType.CREATIVE));
		palco.esperar(5);
		abas("");
		Ponteiro.emIngles(palco, x -> abas("_en"));
		palco.fazerNoServidor(p -> p.setGameMode(GameType.SURVIVAL));
	}

	private void abas(String lingua) {
		palco.fazerNoCliente(mc -> mc.setScreen(new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), mc.options.operatorItemsTab().get())));
		palco.esperar(4);
		final int[] tela = Ponteiro.tela(palco);
		for (AbaDoMod a : AbaDoMod.values()) {
			palco.fazerNoCliente(mc -> ((FabricCreativeInventoryScreen) mc.screen).setSelectedItemGroup(a.dela()));
			palco.esperar(3);
			Ponteiro.mover(palco, 2, 2);
			palco.foto("aba_" + a.id + lingua);
			final List<String> tortos = palco.noCliente(mc -> {
				final List<String> l = new ArrayList<>();
				for (ItemStack i : ((CreativeModeInventoryScreen) mc.screen).getMenu().items) {
					final String nome = BuiltInRegistries.ITEM.getKey(i.getItem()).getPath();
					final List<String> dica = i.getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.NORMAL).stream().map(Component::getString).toList();
					if (!nome.startsWith("minecraft") && AbaDoMod.de(i.getItem()) != null && i.getTooltipImage().isEmpty())
						l.add(nome + ": sem figura");
					if (AbaDoMod.de(i.getItem()) != null && !i.has(DataComponents.TOOLTIP_STYLE))
						l.add(nome + ": sem moldura");
					if (dica.stream().anyMatch(x -> x.contains("galetocraft.")))
						l.add(nome + ": texto que falta " + dica);
					if (a != AbaDoMod.GALETOS && AbaDoMod.de(i.getItem()) != null && dica.stream().filter(x -> !x.isBlank()).count() < 2)
						l.add(nome + ": não diz para que serve");
					if (dica.stream().mapToInt(mc.font::width).max().orElse(0) > 200)
						l.add(nome + ": linha comprida demais");
				}
				return l;
			});
			palco.conferirIgual(List.of(), tortos, "todo item da aba " + a.id + " tem a ficha inteira");
			final int quantos = palco.noCliente(mc -> ((CreativeModeInventoryScreen) mc.screen).getMenu().items.size());
			for (int i : lingua.isEmpty() ? new int[] { 0, 3, 7, 12, 17, 22, 29 } : new int[] { 0 })
				if (i < quantos) {
					Ponteiro.mover(palco, (tela[0] - 195) / 2.0 + 17 + 18 * (i % 9), (tela[1] - 136) / 2.0 + 26 + 18 * (i / 9));
					palco.esperar(2);
					palco.foto("ficha_" + a.id + "_" + i + lingua);
				}
		}
		palco.conferir(palco.noCliente(mc -> new ItemStack(net.minecraft.world.item.Items.APPLE).getTooltipImage().isEmpty()), "a maçã do Minecraft continua como era");
		palco.conferir(palco.noCliente(mc -> FichaDoItem.de(new ItemStack(net.minecraft.world.item.Items.BUNDLE)) == null), "e a trouxa também");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}
}
