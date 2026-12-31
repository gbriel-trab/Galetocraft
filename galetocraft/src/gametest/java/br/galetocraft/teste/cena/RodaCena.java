package br.galetocraft.teste.cena;

import java.util.List;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Escolhido;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.tela.Escolhendo;
import br.galetocraft.client.tela.TelaBase;
import br.galetocraft.client.tela.TelaEquipe;
import br.galetocraft.client.tela.TelaRoda;
import br.galetocraft.client.trabalho.Ajuda;
import br.galetocraft.guia.Guia;
import br.galetocraft.guia.Passo;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.registro.ModItens;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * Trocar de galeto sem abrir nada (setas e roda do mouse com a tecla de lançar), a roda de ações com a tecla segurada, os botões do Bando
 * novo, dar um item da mochila e o botão Voltar.
 */
public final class RodaCena implements CenaNoJogo {
	private static final String[] BANDO = { "cinerim:12", "taturico:9", "axococo:18", "quetzalcoco:50", "cocorrego:31" };
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		palco.bando(BANDO);
		palco.comando("tp @p 0.5 -60 0.5 0 60");
		palco.fazerNoServidor(p -> Guia.testePassos(p, List.of(Passo.ESCOLHER, Passo.LUTAR, Passo.SOLTAR, Passo.CAPTURAR)));
		palco.esperar(10);
		setas();
		rodinha();
		roda();
		bando();
		item();
		voltar();
		vantagem();
		palco.limpar();
	}

	private String escolhido() {
		return palco.noServidor(p -> Escolhido.de(p).especie());
	}

	private String naTela() {
		return palco.noCliente(mc -> Escolhendo.de(mc.player).especie());
	}

	private String solto() {
		return palco.noServidor(p -> ColoEMontaria.corpo(p) == null ? "" : ColoEMontaria.corpo(p).especie());
	}

	private void grande(String nome) {
		Ponteiro.telaGrande(palco, () -> {
			palco.esperar(5);
			palco.foto(nome + "_grande");
		});
	}

	private void clicar(String toque) {
		final double[] onde = palco.noCliente(mc -> ((TelaBase) mc.screen).testeToque(toque));
		palco.conferir(onde != null, "há o botão " + toque);
		if (onde != null)
			Ponteiro.clicar(palco, onde);
		palco.esperar(3);
	}

	// ---------------------------------------------------------------- na barra

	private void setas() {
		palco.conferirIgual("cinerim", escolhido(), "sem escolher, vale o primeiro");
		palco.foto("1_antes");
		palco.contexto.getInput().pressKey(Escolhendo.DEPOIS);
		palco.conferirIgual("taturico", naTela(), "a seta de baixo passa ao segundo na hora");
		palco.conferir(palco.esperarAte(40, () -> "taturico".equals(escolhido())), "e o servidor fica sabendo");
		palco.esperar(6);
		palco.foto("1_seta");
		grande("1_seta");
		palco.conferir(palco.noServidor(p -> Guia.de(p).fez(Passo.TROCAR)), "o guia conta o passo");
		palco.contexto.getInput().pressKey(Escolhendo.ANTES);
		palco.contexto.getInput().pressKey(Escolhendo.ANTES);
		palco.conferir(palco.esperarAte(40, () -> "cocorrego".equals(escolhido())), "para cima do primeiro, dá a volta: " + escolhido());
		palco.conferirIgual(List.of("cinerim", "taturico", "axococo", "quetzalcoco", "cocorrego"), palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().map(Guardado::especie).toList()), "ninguém muda de lugar no Bando");
		palco.esperar(60);
		palco.foto("1_depois");
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
		palco.conferir(palco.esperarAte(60, () -> "cocorrego".equals(solto())), "um toque na tecla solta o escolhido: " + solto());
		palco.contexto.getInput().pressKey(Escolhendo.DEPOIS);
		palco.esperar(30);
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
		palco.conferir(palco.esperarAte(60, () -> "cinerim".equals(solto())), "com outro escolhido, a tecla troca quem está fora: " + solto());
		palco.esperar(20);
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
		palco.conferir(palco.esperarAte(60, () -> solto().isEmpty()), "e o guarda");
	}

	private void rodinha() {
		final int item = palco.noCliente(mc -> mc.player.getInventory().getSelectedSlot());
		palco.contexto.getInput().holdKey(GaletocraftClient.TECLA_LANCAR);
		palco.contexto.getInput().scroll(-1);
		palco.esperar(1);
		palco.contexto.getInput().scroll(-1);
		palco.esperar(12);
		palco.conferirIgual("nenhuma", palco.tela(), "rolando, a roda de ações não abre");
		palco.contexto.getInput().releaseKey(GaletocraftClient.TECLA_LANCAR);
		palco.esperar(10);
		palco.conferirIgual("axococo", escolhido(), "a tecla segurada e a roda do mouse trocam o escolhido");
		palco.conferirIgual("", solto(), "e soltar a tecla não lança ninguém");
		palco.conferirIgual(item, palco.noCliente(mc -> mc.player.getInventory().getSelectedSlot()), "nem muda o item da mão");
		palco.contexto.getInput().scroll(-1);
		palco.esperar(3);
		palco.conferir(palco.noCliente(mc -> mc.player.getInventory().getSelectedSlot()) != item, "sem a tecla, a roda do mouse é do Minecraft");
	}

	// ---------------------------------------------------------------- a roda

	private void segurar() {
		palco.contexto.getInput().holdKey(GaletocraftClient.TECLA_LANCAR);
		palco.conferir(palco.esperarAte(20, () -> "TelaRoda".equals(palco.tela())), "segurar a tecla abre a roda: " + palco.tela());
		palco.esperar(8);
	}

	private void roda() {
		segurar();
		palco.foto("2_roda");
		grande("2_roda");
		palco.contexto.getInput().releaseKey(GaletocraftClient.TECLA_LANCAR);
		palco.esperar(3);
		palco.conferirIgual("TelaRoda", palco.tela(), "soltar no meio a deixa aberta");
		clicar("cara1");
		palco.conferir(palco.esperarAte(40, () -> "taturico".equals(escolhido())), "um clique na cara o escolhe");
		palco.contexto.getInput().pressKey(InputConstants.KEY_3);
		palco.conferir(palco.esperarAte(40, () -> "axococo".equals(escolhido())), "o número também");
		palco.contexto.getInput().scroll(-1);
		palco.conferir(palco.esperarAte(40, () -> "quetzalcoco".equals(escolhido())), "e a roda do mouse");
		palco.esperar(4);
		palco.foto("2_roda_quetzalcoco");
		palco.contexto.getInput().pressKey(InputConstants.KEY_ESCAPE);
		palco.esperar(4);
		palco.conferirIgual("nenhuma", palco.tela(), "Esc fecha");

		// levar a mão para o lado do botão e soltar a tecla
		segurar();
		final double[] botao = palco.noCliente(mc -> ((TelaRoda) mc.screen).testeToque("golpes"));
		Ponteiro.mover(palco, botao);
		palco.esperar(3);
		palco.foto("2_roda_golpes");
		palco.contexto.getInput().releaseKey(GaletocraftClient.TECLA_LANCAR);
		palco.esperar(4);
		palco.conferirIgual("TelaGolpes", palco.tela(), "soltar a tecla num botão faz o que ele diz");
		clicar(TelaBase.SAIR);
		palco.conferirIgual("TelaRoda", palco.tela(), "Voltar volta à roda");
		clicar(TelaBase.SAIR);
		palco.conferirIgual("nenhuma", palco.tela(), "e, dali, ao jogo");

		segurar();
		Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaRoda) mc.screen).testeToque("soltar")));
		palco.contexto.getInput().releaseKey(GaletocraftClient.TECLA_LANCAR);
		palco.conferir(palco.esperarAte(60, () -> "quetzalcoco".equals(solto())), "o botão de cima solta o escolhido: " + solto());
		palco.esperar(20);
		segurar();
		palco.foto("2_roda_solto");
		palco.conferir(palco.noCliente(mc -> ((TelaRoda) mc.screen).testeToque("guardar")) != null, "e, com ele solto, o guarda");
		Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaRoda) mc.screen).testeToque("guardar")));
		palco.contexto.getInput().releaseKey(GaletocraftClient.TECLA_LANCAR);
		palco.conferir(palco.esperarAte(60, () -> solto().isEmpty()), "guardado");

		// com um serviço na mira, o botão de ajudar diz qual é
		palco.comando("setblock 0 -60 3 minecraft:coal_ore");
		palco.comando("tp @p 0.5 -60 0.5 0 32");
		palco.esperar(10);
		palco.conferir(palco.noCliente(mc -> Ajuda.daqui(mc.player)) != null, "há serviço na mira");
		segurar();
		palco.foto("2_roda_servico");
		palco.contexto.getInput().releaseKey(GaletocraftClient.TECLA_LANCAR);
		palco.esperar(2);
		clicar("ajudar");
		palco.conferirIgual("nenhuma", palco.tela(), "pedir ajuda fecha a roda");
		palco.conferir(palco.esperarAte(100, () -> !solto().isEmpty()), "e alguém vai fazer");
		palco.esperarAte(300, () -> palco.noServidor(p -> p.level().getBlockState(new net.minecraft.core.BlockPos(0, -60, 3)).isAir()));
		palco.fazerNoServidor(ColoEMontaria::recolher);
		palco.comando("setblock 0 -60 3 minecraft:air");
		palco.esperar(5);
	}

	// ---------------------------------------------------------------- o Bando

	private void bando() {
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_EQUIPE);
		palco.esperar(5);
		palco.conferirIgual("TelaEquipe", palco.tela(), "G abre o Bando");
		for (int i = 0; i < BANDO.length; i++) {
			clicar("galeto" + i);
			palco.esperar(4);
			palco.foto("3_bando" + (i + 1));
		}
		palco.conferir(palco.esperarAte(40, () -> "cocorrego".equals(escolhido())), "clicar num deles o escolhe");
		grande("3_bando5");
		for (String dica : List.of("bom", "cuidado", "passiva", "golpe1", "medalha", "vigor", "soltar", "item")) {
			Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaBase) mc.screen).testeToque(dica)));
			palco.esperar(3);
			palco.foto("3_dica_" + dica);
		}
		clicar("golpes");
		palco.conferirIgual("TelaGolpes", palco.tela(), "o botão Golpes abre a escolha");
		clicar(TelaBase.SAIR);
		palco.conferirIgual("TelaEquipe", palco.tela(), "e Voltar volta ao Bando");
		clicar("ficha");
		palco.conferirIgual("TelaGaleto", palco.tela(), "o botão Ficha abre a ficha");
		palco.contexto.getInput().pressKey(InputConstants.KEY_ESCAPE);
		palco.esperar(3);
		palco.conferirIgual("TelaEquipe", palco.tela(), "e o Esc também volta");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	// ---------------------------------------------------------------- dar um item

	private void item() {
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.getInventory().add(new ItemStack(ItemDeRinha.GUIZO.item()));
			p.getInventory().add(new ItemStack(ItemDeRinha.RAPADURA.item(), 3));
			p.getInventory().add(new ItemStack(ItemDeRinha.LACO_DO_NINHO.item()));
			p.getInventory().add(new ItemStack(ItemDeRinha.BROA_DE_FUBA.item(), 2));
			p.getInventory().add(new ItemStack(ModItens.RACAO_DE_TREINO, 2));
		});
		palco.esperar(5);
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaEquipe()));
		palco.esperar(3);
		clicar("galeto3");
		clicar("item");
		palco.conferir(palco.noCliente(mc -> ((TelaEquipe) mc.screen).testeDando()), "Dar item abre a mochila ali mesmo");
		palco.foto("4_item");
		grande("4_item");
		palco.conferir(palco.noCliente(mc -> ((TelaBase) mc.screen).testeToque("item2")) != null && palco.noCliente(mc -> ((TelaBase) mc.screen).testeToque("item3")) == null,
				"só o que serve para ele: guizo, rapadura e ração (o laço é dos Caipiras, a broa se come na luta)");
		clicar("item0");
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> Escolhido.de(p).leva()) == ItemDeRinha.GUIZO), "um clique dá o guizo");
		palco.conferir(palco.noServidor(p -> p.getItemInHand(InteractionHand.MAIN_HAND)).getItem() != ItemDeRinha.GUIZO.item(), "que sai da mochila");
		palco.esperar(3);
		palco.foto("4_item_dado");
		clicar("item0");
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> Escolhido.de(p).leva()) == ItemDeRinha.RAPADURA), "outro clique troca pela rapadura");
		palco.conferir(palco.noServidor(p -> p.getInventory().contains(new ItemStack(ItemDeRinha.GUIZO.item()))), "e o guizo volta para a mochila");
		palco.esperar(3);
		clicar("tirar");
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> Escolhido.de(p).leva()) == null), "Tirar tira");
		palco.esperar(3);
		final int racao = palco.noCliente(mc -> {
			int n = 0;
			while (((TelaBase) mc.screen).testeToque("item" + n) != null)
				n++;
			return n - 1;
		});
		clicar("item" + racao);
		palco.foto("4_racao");
		clicar("treinar5");
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> Escolhido.de(p).individuo().tempera(br.galetocraft.dados.Atributo.values()[5])) > 0), "a ração treina o atributo clicado");
		palco.contexto.getInput().pressKey(InputConstants.KEY_ESCAPE);
		palco.esperar(2);
		palco.conferir(palco.noCliente(mc -> ((TelaEquipe) mc.screen).testeDando()), "o Esc volta da ração para a mochila");
		mochilaCheia();
		palco.contexto.getInput().pressKey(InputConstants.KEY_ESCAPE);
		palco.esperar(2);
		palco.conferirIgual("TelaEquipe", palco.tela(), "o Esc fecha primeiro o que está aberto dentro");
		palco.conferir(!palco.noCliente(mc -> ((TelaEquipe) mc.screen).testeDando()), "a mochila fechou");
		palco.contexto.getInput().pressKey(InputConstants.KEY_ESCAPE);
		palco.esperar(2);
		palco.conferirIgual("nenhuma", palco.tela(), "e depois a tela");
	}

	/** Um de cada item que ele pode levar: o que não cabe na primeira folha está na outra, e nenhum some. */
	private void mochilaCheia() {
		final int levou = palco.noServidor(p -> {
			p.getInventory().clearContent();
			int n = 0;
			for (ItemDeRinha i : ItemDeRinha.values())
				if (i.agrado() && i.serve(Escolhido.de(p)) && p.getInventory().add(new ItemStack(i.item())))
					n++;
			return n;
		});
		palco.conferir(levou > 24, "a mochila tem mais itens do que cabem numa folha: " + levou);
		palco.esperar(6);
		palco.foto("4_mochila_cheia");
		int vistos = contarItens();
		palco.conferirIgual(24, vistos, "a primeira folha mostra 24");
		clicar("itens_depois");
		palco.esperar(3);
		palco.foto("4_mochila_cheia_2");
		vistos += contarItens();
		palco.conferirIgual(levou, vistos, "as duas folhas juntas mostram todos");
		clicar("item" + (levou - 1));
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> Escolhido.de(p).leva()) != null), "e o último da segunda folha também se dá com um clique");
		palco.fazerNoServidor(p -> p.getInventory().clearContent());
		palco.esperar(6);
	}

	private int contarItens() {
		return palco.noCliente(mc -> {
			int n = 0;
			for (int i = 0; i < 100; i++)
				if (((TelaBase) mc.screen).testeToque("item" + i) != null)
					n++;
			return n;
		});
	}

	// ---------------------------------------------------------------- voltar

	/** Mochila, Bando, Galetário, uma espécie: Voltar desfaz o caminho, uma página de cada vez. */
	private void voltar() {
		palco.contexto.getInput().pressKey(mc -> mc.keyInventory);
		palco.esperar(5);
		final double[] vaga = palco.noCliente(mc -> net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(mc.screen).stream().filter(w -> w.getClass().getName().contains("TimeNaMochila") && w.visible)
				.map(w -> new double[] { w.getX() + w.getWidth() / 2.0, w.getY() + w.getHeight() / 2.0 }).skip(1).findFirst().orElse(null));
		Ponteiro.clicar(palco, vaga);
		palco.esperar(3);
		palco.conferirIgual("TelaEquipe", palco.tela(), "da mochila ao Bando");
		clicar("galetario");
		palco.conferirIgual("TelaGaletario", palco.tela(), "do Bando ao Galetário");
		palco.foto("5_voltar");
		grande("5_voltar");
		clicar(TelaBase.SAIR);
		palco.conferirIgual("TelaEquipe", palco.tela(), "Voltar: o Bando");
		clicar("plantel");
		palco.conferirIgual("TelaGaletario", palco.tela(), "do Bando a Como se joga");
		clicar(TelaBase.SAIR);
		palco.conferirIgual("TelaEquipe", palco.tela(), "Voltar: o Bando");
		clicar(TelaBase.SAIR);
		palco.conferirIgual("InventoryScreen", palco.tela(), "Voltar: a mochila");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		// aberta pela tecla, no mundo, a mesma tela só fecha
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_EQUIPE);
		palco.esperar(3);
		clicar(TelaBase.SAIR);
		palco.conferirIgual("nenhuma", palco.tela(), "aberta no mundo, fecha para o mundo");
		// G, H, G, H: ninguém fica preso num círculo
		for (int i = 0; i < 3; i++) {
			palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_EQUIPE);
			palco.esperar(2);
			palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_GALETARIO);
			palco.esperar(2);
		}
		clicar(TelaBase.SAIR);
		clicar(TelaBase.SAIR);
		palco.conferirIgual("nenhuma", palco.tela(), "depois de muito ir e vir, dois cliques bastam");
	}

	// ---------------------------------------------------------------- a vantagem

	private void vantagem() {
		palco.fazerNoServidor(p -> Escolhido.escolher(p, EquipeTreinador.de(p).equipe().get(0).id()));
		palco.comando("tp @p 0.5 -60 0.5 0 5");
		for (String e : List.of("marulino", "oleana")) {
			palco.semNinguem();
			palco.comando("summon galetocraft:" + e + " 0.5 -60 4 {Rotation:[180f,0f],NoAI:1b}");
			palco.esperar(12);
			palco.foto("6_mira_" + e);
			grande("6_mira_" + e);
		}
		segurar();
		palco.conferir(palco.noCliente(mc -> ((TelaRoda) mc.screen).testeToque("rinha")) != null, "com um indomado na mira, o botão de cima é a Rinha");
		palco.foto("6_roda_rinha");
		palco.contexto.getInput().releaseKey(GaletocraftClient.TECLA_LANCAR);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.semNinguem();
	}
}
