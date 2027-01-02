package br.galetocraft.teste.cena;

import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.client.tela.AcessoTelas;
import br.galetocraft.client.tela.TelaCaderneta;
import br.galetocraft.client.tela.TelaEspecie;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * O que a mochila diz dos blocos do terreiro, e o que as páginas do Galetário dizem dos golpes de Mestre, do lugar de um Mestre
 * e dos compadres, em português e em inglês.
 */
public final class DicasCena implements CenaNoJogo {
	private static final List<String> BLOCOS = List.of("poleiro", "escada_galinheiro", "espantalho", "galo_do_telhado", "cadeira_mare");

	@Override
	public void rodar(Palco palco) {
		final Especie especie = DadosGaletocraft.get().especie("quetzalcoco");
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			for (int i = 0; i < BLOCOS.size(); i++)
				p.getInventory().setItem(9 + i, new ItemStack(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(BLOCOS.get(i)))));
			Descobertas.capturar(p, especie, Palco.galeto("quetzalcoco:50", RandomSource.create(7)).individuo());
			for (Aprendizado.Item i : Aprendizado.get().porMestre(especie.numero()))
				Descobertas.aprenderComMestre(p, especie, i.id());
		});
		palco.esperar(5);
		fotos(palco, "", especie);
		Ponteiro.emIngles(palco, x -> fotos(x, "_en", especie));
	}

	private static void fotos(Palco palco, String lingua, Especie especie) {
		palco.fazerNoCliente(mc -> mc.setScreen(new InventoryScreen(mc.player)));
		palco.esperar(2);
		final int[] tela = Ponteiro.tela(palco);
		for (int i = 0; i < BLOCOS.size(); i++) {
			final int qual = 9 + i;
			final List<String> dica = palco.noCliente(mc -> mc.player.getInventory().getItem(qual).getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.NORMAL)
					.stream().map(Component::getString).toList());
			final int larga = palco.noCliente(mc -> dica.stream().mapToInt(mc.font::width).max().orElse(0));
			palco.conferir(dica.size() >= 3 && dica.stream().noneMatch(l -> l.contains("galetocraft.")) && larga <= 411, "a dica diz para que serve e cabe na tela menor: " + dica);
			Ponteiro.mover(palco, (tela[0] - 176) / 2 + 16 + 18 * i, (tela[1] - 166) / 2 + 92);
			palco.foto(BLOCOS.get(i) + lingua);
		}
		palco.fazerNoCliente(mc -> {
			final TelaEspecie t = new TelaEspecie(null, especie);
			mc.setScreen(t);
			t.abrirLista(1);
		});
		for (int i = 0; i < 3; i++) {
			Ponteiro.mover(palco, tela[0] / 2.0 + 60, 62 + 24 * i);
			palco.foto("golpe_de_mestre_" + i + lingua);
		}
		palco.fazerNoCliente(mc -> mc.setScreen(AcessoTelas.pluma(2)));
		palco.esperar(3);
		palco.foto("lugar_do_mestre" + lingua);
		palco.fazerNoServidor(p -> br.galetocraft.meta.Caderneta.marcar(p, br.galetocraft.meta.Caderneta.Meta.COMPADRES)); // já cumprida: está à vista
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaCaderneta()));
		palco.esperar(3);
		Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaCaderneta) mc.screen).testeToque("compadres")));
		palco.foto("compadres" + lingua);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}
}
