package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.AcessoRinha;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Comida, marmita e adereço: dar, tirar, comer na luta, os limites e onde não vale. */
@SuppressWarnings("UnstableApiUsage")
public final class ItensCena implements CenaNoJogo {
	private static final int DIREITA = 262, ESQUERDA = 263, ENTER = 257, ESC = 256, E = 69, NUM_1 = 321;

	private Palco palco;
	private List<UUID> ids;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		comidaNoMato();
	}

	// ---------------------------------------------------------------- na luta

	private void comidaNoMato() {
		comecar("faiscoco:20", "taturico:18");
		mochila(ModItens.PENA_CAPTURA, 1, ModItens.BROA_DE_FUBA, 3, ModItens.CALDO_DE_CANA, 2, ModItens.CHA_DE_BOLDO, 1);
		leva(0, ItemDeRinha.GUIZO);
		palco.conferir(LutaDeTeste.contraIndomado(palco, "cocorrego:20"), "a Rinha abre");
		LutaDeTeste.suaVez(palco);
		palco.esperar(45); // a faixa "VS"
		palco.foto("rinha_medalha");
		tecla(51);
		palco.foto("menu_cheio");
		servidor(p -> AcessoRinha.deixar(p, 40, 35, "Queimadura"));
		palco.conferirIgual("Vigor 40% → 90%", item("broa_de_fuba").get("efeito").getAsString(), "a Broa diz o resultado antes");
		abrir("itens");
		palco.foto("menu");
		tecla(DIREITA);
		palco.foto("menu_broa");
		tecla(DIREITA);
		palco.foto("menu_caldo");
		tecla(DIREITA);
		palco.foto("menu_cha");
		palco.fazerNoCliente(mc -> {
			final JsonObject e = rinha().estado().deepCopy();
			final JsonArray l = e.getAsJsonArray("itens");
			for (String id : List.of("pena_molhada", "pena_vento", "pena_mestra")) {
				final JsonObject j = l.get(0).getAsJsonObject().deepCopy();
				j.addProperty("indice", l.size());
				j.addProperty("id", id);
				j.addProperty("quantos", l.size());
				l.add(j);
			}
			rinha().atualizar(e);
		});
		abrir("itens");
		for (int i = 0; i < 4; i++)
			tecla(DIREITA);
		palco.foto("menu_pagina_2");
		tecla(ESC);
		palco.foto("principal");
		tecla(52);
		palco.foto("fugir_1");
	}

	// ---------------------------------------------------------------- ajudas

	private void comecar(String... bando) {
		palco.limpar();
		ids = palco.bando(bando);
		palco.fazerNoServidor(p -> p.getInventory().clearContent());
		palco.esperar(3);
	}

	private void mochila(Object... itens) {
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < itens.length; i += 2)
				p.getInventory().add(new ItemStack((Item) itens[i], (Integer) itens[i + 1]));
		});
		palco.esperar(3);
	}

	private void leva(int qual, ItemDeRinha item) {
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).mudar(ids.get(qual), g -> g.comAgrado(item))));
		palco.esperar(3);
	}

	private void servidor(Consumer<ServerPlayer> oQue) {
		palco.fazerNoServidor(oQue);
		palco.esperar(4);
		LutaDeTeste.suaVez(palco);
	}

	private static TelaRinha rinha() {
		return (TelaRinha) net.minecraft.client.Minecraft.getInstance().screen;
	}

	private void abrir(String menu) {
		palco.fazerNoCliente(mc -> rinha().abrirMenu(menu));
		palco.esperar(2);
	}

	private void tecla(int k) {
		palco.contexto.getInput().pressKey(k);
		palco.esperar(3);
	}

	private JsonObject item(String id) {
		return palco.noCliente(mc -> {
			for (var j : rinha().estado().getAsJsonArray("itens"))
				if (id.equals(j.getAsJsonObject().get("id").getAsString()))
					return j.getAsJsonObject();
			return null;
		});
	}
}
