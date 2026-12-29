package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Memoria;
import br.galetocraft.client.tela.TelaAgrado;
import br.galetocraft.client.tela.TelaGaleto;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.Atributo;
import br.galetocraft.desafio.Escada;
import br.galetocraft.desafio.EscadaBlock;
import br.galetocraft.galo.Individuo;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.itens.Itens;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;

/** Comida, marmita e adereço: dar, tirar, treinar com a ração, comer na luta, os limites e onde não vale. */
@SuppressWarnings("UnstableApiUsage")
public final class ItensCena implements CenaNoJogo {
	private static final int F = 70, G = 71, I = 73, DIREITA = 262, ENTER = 257, ESC = 256, E = 69, UM = 49, NUM_1 = 321;
	private static final String[] BANDO = { "cocorrego:20", "faiscoco:20", "taturico:18", "axococo:15", "pirococo:12", "vagalo:9" };

	private Palco palco;
	private List<UUID> ids;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		receitas();
		dar();
		racao();
		ficha();
		oQueNaoVale();
		comidaNoMato();
		agradosContraGalista();
		escadaSemItens();
		emInglesENaTelaGrande();
		palco.fazerNoServidor(p -> p.getInventory().clearContent());
		palco.limpar();
	}

	/** As receitas na bancada: cada uma dá o item dela, e nenhuma do Minecraft passa na frente. */
	private void receitas() {
		final Item trigo = Items.WHEAT, acucar = Items.SUGAR, semente = Items.WHEAT_SEEDS, ouro = Items.GOLD_NUGGET, nada = Items.AIR;
		receita(ModItens.BROA_DE_FUBA, 1, trigo, trigo, acucar);
		receita(ModItens.CALDO_DE_CANA, 1, Items.SUGAR_CANE, Items.SUGAR_CANE, Items.GLASS_BOTTLE);
		receita(ModItens.CHA_DE_BOLDO, 1, Items.OAK_LEAVES, Items.DANDELION, Items.GLASS_BOTTLE);
		receita(ModItens.ANGU_REFORCADO, 1, trigo, trigo, Items.CARROT, Items.BOWL);
		receita(ModItens.RAPADURA, 1, acucar, acucar, nada, acucar, acucar);
		receita(ModItens.QUIRERA, 4, semente, semente, semente, trigo);
		receita(ModItens.CHAPEU_DE_PALHA, 1, trigo, trigo, trigo, trigo, nada, trigo);
		receita(ModItens.GUIZO, 1, nada, ouro, nada, ouro, Items.IRON_NUGGET, ouro, nada, ouro);
	}

	private void receita(Item da, int quantos, Item... bancada) {
		palco.conferirIgual(quantos + " " + da, palco.noServidor(p -> {
			final List<ItemStack> l = new ArrayList<>();
			for (int i = 0; i < 9; i++)
				l.add(i < bancada.length ? new ItemStack(bancada[i]) : ItemStack.EMPTY);
			final CraftingInput postos = CraftingInput.of(3, 3, l);
			return p.level().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, postos, p.level())
					.map(r -> r.value().assemble(postos, p.registryAccess())).map(s -> s.getCount() + " " + s.getItem()).orElse("nada");
		}), "receita");
	}

	// ---------------------------------------------------------------- fora da luta

	private void dar() {
		comecar(BANDO);
		naMao(InteractionHand.MAIN_HAND, ModItens.GUIZO, 1);
		clicarNoAr();
		apontar("galeto1");
		palco.foto("dar");
		Ponteiro.clicar(palco, onde("galeto1"));
		palco.esperar(1);
		palco.foto("dar_voando");
		palco.esperar(8);
		palco.foto("dar_pulo");
		palco.conferir(leva(1) == ItemDeRinha.GUIZO && tem(ModItens.GUIZO) == 0, "um clique e o Guizo é dele");
		palco.conferir(palco.esperarAte(60, () -> "nenhuma".equals(palco.tela())), "com a mão vazia a tela se fecha sozinha");

		naMao(InteractionHand.MAIN_HAND, ModItens.CHAPEU_DE_PALHA, 2);
		clicarNoAr();
		apontar("galeto1");
		palco.foto("dar_troca");
		Ponteiro.clicar(palco, onde("galeto1"));
		sossegar();
		palco.conferir(leva(1) == ItemDeRinha.CHAPEU_DE_PALHA && tem(ModItens.GUIZO) == 1 && tem(ModItens.CHAPEU_DE_PALHA) == 1, "o novo entra e o de antes volta para a mochila");
		palco.conferirIgual("TelaAgrado", palco.tela(), "com mais um na mão a tela continua aberta");
		Ponteiro.clicar(palco, onde("galeto1"));
		palco.foto("dar_ja_leva");
		palco.esperar(10);
		palco.conferirIgual(1, tem(ModItens.CHAPEU_DE_PALHA), "a quem já leva um igual, nada muda");
		tecla(UM);
		sossegar();
		palco.conferir(leva(0) == ItemDeRinha.CHAPEU_DE_PALHA && tem(ModItens.CHAPEU_DE_PALHA) == 0, "a tecla 1 dá ao primeiro");
		palco.esperarAte(60, () -> "nenhuma".equals(palco.tela()));

		palco.fazerNoServidor(p -> p.getInventory().clearContent());
		naMao(InteractionHand.OFF_HAND, ModItens.RAPADURA, 1);
		clicarNoAr();
		apontar("galeto3");
		palco.foto("dar_marmita");
		tecla(ESC);
		palco.conferirIgual("nenhuma", palco.tela(), "Esc desiste");
		clicarNoAr();
		Ponteiro.clicar(palco, onde("galeto3"));
		sossegar();
		palco.conferir(leva(3) == ItemDeRinha.RAPADURA && tem(ModItens.RAPADURA) == 0, "a mão esquerda também dá");
		fechar();
	}

	private void racao() {
		comecar(BANDO);
		naMao(InteractionHand.MAIN_HAND, ModItens.RACAO_DE_TREINO, 2);
		clicarNoAr();
		palco.foto("racao_quem");
		Ponteiro.clicar(palco, onde("galeto0"));
		apontar("atributo1");
		palco.foto("racao_atributo");
		tecla(ESC);
		palco.conferir("TelaAgrado".equals(palco.tela()) && onde("galeto0") != null, "Esc na segunda pergunta volta ao Bando");
		Ponteiro.clicar(palco, onde("galeto0"));
		Ponteiro.clicar(palco, onde("atributo1"));
		palco.esperar(2);
		palco.foto("racao_comeu");
		sossegar();
		palco.conferir(tempera(0) == 10 && tem(ModItens.RACAO_DE_TREINO) == 1, "a Ração põe 10 de Têmpera no atributo escolhido");
		temperar(0, 95);
		Ponteiro.clicar(palco, onde("atributo1"));
		sossegar();
		palco.conferir(tempera(0) == Individuo.TEMPERA_MAXIMA && tem(ModItens.RACAO_DE_TREINO) == 0, "e não passa do teto");
		palco.esperarAte(60, () -> "nenhuma".equals(palco.tela()));
		naMao(InteractionHand.MAIN_HAND, ModItens.RACAO_DE_TREINO, 1);
		clicarNoAr();
		tecla(UM);
		Ponteiro.clicar(palco, onde("atributo1"));
		palco.foto("racao_teto");
		palco.esperar(10);
		palco.conferirIgual(1, tem(ModItens.RACAO_DE_TREINO), "no teto a Ração não se gasta");
		fechar();
	}

	private void ficha() {
		comecar(BANDO);
		leva(1, ItemDeRinha.GUIZO);
		abrirFicha(1);
		Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaGaleto) mc.screen).testeMedalha()));
		palco.foto("ficha");
		final double[] tirar = palco.noCliente(mc -> ((TelaGaleto) mc.screen).testeTirar());
		Ponteiro.mover(palco, tirar);
		palco.foto("ficha_tirar");
		Ponteiro.clicar(palco, tirar);
		palco.esperar(5);
		palco.conferir(leva(1) == null && tem(ModItens.GUIZO) == 1, "Tirar devolve o Guizo à mochila");
		palco.conferir(palco.noCliente(mc -> ((TelaGaleto) mc.screen).testeTirar()) == null, "e não há mais o que tirar");
		Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaGaleto) mc.screen).testeMedalha()));
		palco.foto("ficha_dar");
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaGaleto) mc.screen).testeMedalha()));
		palco.esperar(5);
		palco.conferir(leva(1) == ItemDeRinha.GUIZO && tem(ModItens.GUIZO) == 0, "com o Guizo na mão, um clique na medalha vazia dá");
		leva(1, null);
		palco.esperar(3);
		Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaGaleto) mc.screen).testeMedalha()));
		palco.foto("ficha_nada");
		fechar();
		fichaApertada("ficha_apertada");
	}

	/** Com nome de guerra, história e primeiro dono, a prancha é a menor que existe: tudo ainda cabe sem encostar. */
	private void fichaApertada(String foto) {
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).mudar(ids.get(1), g -> g.comAgrado(ItemDeRinha.BOTINA).comMemoria(
				new Memoria("#duro_na_queda", true, true, false, "minecraft:old_growth_spruce_taiga", 114, 12, 9, "Maria_do_Terreiro1")))));
		palco.esperar(3);
		abrirFicha(1);
		Ponteiro.mover(palco, new double[] { 2, 2 });
		palco.foto(foto);
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaGaleto) mc.screen).testeTirar()));
		palco.esperar(5);
		palco.conferir(leva(1) == null && tem(ModItens.BOTINA) == 1, "na prancha mais baixinha, Tirar também devolve");
		fechar();
	}

	/** O servidor confere tudo de novo: quem é do Bando, o que está na mão e a hora. */
	private void oQueNaoVale() {
		comecar(BANDO);
		naMao(InteractionHand.MAIN_HAND, ModItens.GUIZO, 1);
		palco.conferir(!palco.noServidor(p -> Itens.dar(p, new Itens.Dar(ids.get(5), false, 0))), "quem está no Plantel não recebe");
		palco.conferir(!palco.noServidor(p -> Itens.dar(p, new Itens.Dar(UUID.randomUUID(), false, 0))), "nem o galeto que não é dele");
		palco.conferir(!palco.noServidor(p -> Itens.dar(p, new Itens.Dar(ids.get(0), true, 0))), "nem com a mão vazia");
		palco.conferir(!palco.noServidor(p -> Itens.tirar(p, ids.get(0))), "de quem não leva nada, nada sai");
		naMao(InteractionHand.MAIN_HAND, ModItens.BROA_DE_FUBA, 1);
		palco.conferir(!palco.noServidor(p -> Itens.dar(p, new Itens.Dar(ids.get(0), false, 0))), "comida é para a luta: não se guarda com ele");
		naMao(InteractionHand.MAIN_HAND, ModItens.RACAO_DE_TREINO, 1);
		palco.conferir(!palco.noServidor(p -> Itens.dar(p, new Itens.Dar(ids.get(0), false, 6))) && !palco.noServidor(p -> Itens.dar(p, new Itens.Dar(ids.get(0), false, -1))),
				"atributo que não existe não treina");
		palco.conferir(tem(ModItens.RACAO_DE_TREINO) == 1 && palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().allMatch(g -> g.leva() == null)), "e nada se gastou");
		// sem ninguém no Bando
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, new EquipeTreinador(List.of(), List.of(), true, true)));
		palco.esperar(3);
		clicarNoAr();
		palco.foto("sem_bando");
		fechar();
	}

	// ---------------------------------------------------------------- na luta

	private void comidaNoMato() {
		comecar("faiscoco:20", "taturico:18");
		mochila(ModItens.PENA_CAPTURA, 1, ModItens.BROA_DE_FUBA, 3, ModItens.CALDO_DE_CANA, 2, ModItens.CHA_DE_BOLDO, 1, ModItens.GUIZO, 1);
		leva(0, ItemDeRinha.GUIZO);
		palco.conferir(LutaDeTeste.contraIndomado(palco, "cocorrego:20"), "a Rinha abre");
		LutaDeTeste.suaVez(palco);
		palco.esperar(45); // a faixa "VS"
		palco.foto("rinha_medalha");
		palco.conferir(!palco.noServidor(p -> Itens.tirar(p, ids.get(0))), "no meio da Rinha ninguém tira nem dá");
		tecla(I);
		palco.foto("menu_cheio");
		palco.conferir(!pode("broa_de_fuba") && !pode("caldo_de_cana"), "inteiro, ele não precisa de Broa nem de Caldo");
		servidor(p -> AcessoRinha.deixar(p, 40, 35, "Queimadura"));
		final JsonArray vigor = item("broa_de_fuba").getAsJsonArray("vigor");
		// cada ponta da barra é arredondada sozinha, e o Vigor cheio muda com o Sangue sorteado: até 1 ponto de diferença (a conta exata está em AgradosTest)
		palco.conferir(Math.abs(vigor.get(1).getAsInt() - vigor.get(0).getAsInt() - 50) <= 1, "a Broa devolve metade do Vigor: " + vigor);
		palco.conferirIgual("Vigor " + vigor.get(0) + "% → " + vigor.get(1) + "%", item("broa_de_fuba").get("efeito").getAsString(), "e diz o resultado antes");
		abrir("itens");
		palco.foto("menu");
		for (String nome : List.of("menu_broa", "menu_caldo", "menu_cha")) {
			tecla(DIREITA);
			palco.foto(nome);
		}
		maisPenas();
		abrir("itens");
		for (int i = 0; i < 4; i++)
			tecla(DIREITA);
		palco.foto("menu_pagina_2");

		// o Caldo não gasta a vez; a Broa gasta; e só cabem duas
		final int turno = turno();
		abrir("itens");
		tecla(UM + 2);
		LutaDeTeste.suaVez(palco);
		palco.conferir(turno() == turno && tem(ModItens.CALDO_DE_CANA) == 1, "o Caldo não gasta a vez");
		palco.conferir(!pode("caldo_de_cana") && comidas() == 1, "a mesma comida não repete");
		palco.esperar(4);
		palco.foto("bebeu_o_caldo");
		abrir("itens");
		tecla(UM + 1);
		LutaDeTeste.suaVez(palco);
		palco.conferir(turno() == turno + 1 && tem(ModItens.BROA_DE_FUBA) == 2 && comidas() == 2, "a Broa gasta a vez");
		palco.conferir(!pode("cha_de_boldo") && tem(ModItens.CHA_DE_BOLDO) == 1, "a terceira comida não cabe: " + item("cha_de_boldo").get("porque").getAsString());
		tecla(I);
		palco.conferirIgual("itens", menu(), "o I abre a prateleira");
		while (palco.noCliente(mc -> rinha().testeItem()) < 3)
			tecla(DIREITA);
		tecla(ENTER);
		palco.foto("menu_limite");
		palco.conferir(palco.noCliente(mc -> !rinha().aguardando()) && tem(ModItens.CHA_DE_BOLDO) == 1, "insistir não gasta nada");
		tecla(ESC);
		palco.conferirIgual("principal", menu(), "Esc volta");
		final int vez = turno();
		tecla(NUM_1);
		palco.conferir(palco.noCliente(mc -> rinha().aguardando()), "o 1 do teclado numérico usa o primeiro golpe");
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual(vez + 1, turno(), "e a rodada passa");

		// o Embalo na tecla E
		tecla(E);
		palco.conferir(!palco.noCliente(mc -> rinha().testeEmbalo()), "sem a Torcida cheia, o E não faz nada");
		servidor(p -> AcessoRinha.torcida(p, 100));
		tecla(E);
		palco.conferir(palco.noCliente(mc -> rinha().testeEmbalo()), "com a Torcida cheia, o E embala");
		palco.foto("embalo");
		tecla(E);
		palco.conferir(!palco.noCliente(mc -> rinha().testeEmbalo()), "e o E de novo desliga");

		// Fugir em dois toques
		if (!"principal".equals(menu()))
			tecla(ESC);
		tecla(F);
		palco.foto("fugir_1");
		palco.conferirIgual("TelaRinha", palco.tela(), "um toque só não foge");
		palco.esperar(70);
		palco.contexto.getInput().holdKey(F);
		palco.esperar(12);
		palco.fazerNoCliente(mc -> mc.screen.keyPressed(new KeyEvent(F, 0, 0))); // o computador repete a tecla que está embaixo
		palco.esperar(4);
		palco.contexto.getInput().releaseKey(F);
		palco.conferir(palco.noServidor(GerenciadorRinhas::emRinha) && palco.noCliente(mc -> !rinha().aguardando()), "segurar a tecla não vale por dois toques");
		palco.esperar(70);
		tecla(F);
		palco.esperar(4);
		palco.conferir(palco.noServidor(GerenciadorRinhas::emRinha) && palco.noCliente(mc -> !rinha().aguardando()), "o aviso vence em 3 segundos");
		palco.esperar(8);
		tecla(F);
		palco.conferir(palco.esperarComFolga(() -> !palco.noServidor(GerenciadorRinhas::emRinha)), "o segundo toque foge");
		palco.esperarComFolga(() -> !"TelaRinha".equals(palco.tela()));
		palco.conferirIgual(ItemDeRinha.GUIZO, leva(0), "o Guizo continua com ele depois da Rinha");
	}

	/** A prateleira com mais de uma página, sem depender do que as penas especiais fazem no servidor. */
	private void maisPenas() {
		palco.fazerNoCliente(mc -> {
			final JsonObject e = rinha().estado().deepCopy();
			final JsonArray l = e.getAsJsonArray("itens");
			for (int i = l.size() - 1; i > 0; i--)
				if ("captura".equals(l.get(i).getAsJsonObject().get("acao").getAsString()))
					l.remove(i);
			for (String id : List.of("pena_molhada", "pena_vento", "pena_mestra")) {
				final JsonObject j = l.get(0).getAsJsonObject().deepCopy();
				j.addProperty("indice", l.size());
				j.addProperty("id", id);
				j.addProperty("quantos", l.size());
				l.add(j);
			}
			rinha().atualizar(e);
		});
	}

	/** A marmita some ao ser comida, o Guizo toca, e a coluna do Bando conta o que cada um leva. */
	private void agradosContraGalista() {
		comecar("taturico:20", "faiscoco:20", "axococo:20");
		leva(0, ItemDeRinha.PIMENTA_MALAGUETA);
		leva(1, ItemDeRinha.GUIZO);
		leva(2, ItemDeRinha.MATRACA);
		galista("cocorrego:20");
		palco.conferir(palco.esperarAte(400, () -> log("Pimenta-Malagueta")), "ele come a Pimenta no começo");
		palco.esperar(6);
		palco.foto("pimenta_comeu");
		LutaDeTeste.suaVez(palco);
		palco.conferir(leva(0) == null && leva(1) == ItemDeRinha.GUIZO && leva(2) == ItemDeRinha.MATRACA, "comida, a marmita some da ficha; a dos outros espera");
		palco.esperar(45);
		tecla(G);
		final int[] t = Ponteiro.tela(palco);
		Ponteiro.mover(palco, t[0] * 0.55, t[1] - 60);
		palco.foto("galetos_leva");
		palco.fazerNoServidor(AcessoRinha::adversarioAguenta);
		palco.fazerNoCliente(mc -> rinha().enviar("troca", 2));
		palco.conferir(palco.esperarAte(400, () -> log("Matraca")), "a Matraca toca quando ele entra");
		palco.esperar(6);
		palco.foto("matraca");
		LutaDeTeste.suaVez(palco);
		palco.fazerNoServidor(AcessoRinha::descansarTodos);
		palco.fazerNoCliente(mc -> rinha().enviar("troca", 1));
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual("guizo", palco.noCliente(mc -> rinha().estado().getAsJsonObject("meu").get("agrado").getAsString()), "a medalha é a de quem está na arena");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.DERROTA));
		palco.esperarComFolga(() -> !palco.noServidor(GerenciadorRinhas::emRinha));
		palco.conferir(leva(1) == ItemDeRinha.GUIZO && leva(2) == ItemDeRinha.MATRACA, "quem perde não perde o adereço");
	}

	private void escadaSemItens() {
		comecar("taturico:12", "axococo:11", "espinhoco:10", "vagalo:9");
		final BlockPos escada = new BlockPos(0, -60, 3);
		palco.comando("fill -20 -60 -20 20 -50 20 minecraft:air");
		palco.fazerNoServidor(p -> Escada.testePor(p, 0, 0));
		palco.conferir(palco.noServidor(p -> EscadaCena.porNaMao(p, EscadaBlock.ESCADA, escada)), "a escada entra no chão");
		mochila(ModItens.BROA_DE_FUBA, 2);
		leva(0, ItemDeRinha.ANGU_REFORCADO);
		palco.comando("tp @p 0.5 -60 0.5 0 12");
		palco.esperar(5);
		palco.conferir(palco.noServidor(p -> Escada.subir(p, escada)), "a Rinha da escada abre");
		palco.esperarAte(100, () -> "TelaRinha".equals(palco.tela()));
		palco.fazerNoCliente(mc -> rinha().fecharBoasVindas());
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.suaVez(palco);
		palco.esperar(45);
		palco.conferir(palco.noCliente(mc -> rinha().estado().getAsJsonArray("itens").isEmpty() && !rinha().estado().getAsJsonObject("meu").has("agrado")),
				"na escada não há item nem marmita");
		Ponteiro.mover(palco, palco.noCliente(mc -> rinha().botaoItens()));
		palco.foto("escada_sem_itens");
		tecla(I);
		palco.conferirIgual("principal", menu(), "o menu ITENS nem abre");
		palco.fazerNoCliente(mc -> rinha().enviar("item", 0));
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual(2, tem(ModItens.BROA_DE_FUBA), "nem o pacote torto dá de comer");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.DERROTA));
		palco.esperarComFolga(() -> !palco.noServidor(GerenciadorRinhas::emRinha));
		palco.conferirIgual(ItemDeRinha.ANGU_REFORCADO, leva(0), "e a marmita fica guardada para a próxima");
		palco.fazerNoServidor(p -> Escada.testePor(p, 0, 0));
		palco.comando("fill -20 -60 -20 20 -50 20 minecraft:air");
	}

	// ---------------------------------------------------------------- inglês e janela grande

	private void emInglesENaTelaGrande() {
		Ponteiro.emIngles(palco, x -> {
			telas("en_");
			comecar("faiscoco:20", "taturico:18");
			leva(1, ItemDeRinha.LENCO_NO_PESCOCO);
			leva(0, ItemDeRinha.CHAPEU_DE_PALHA);
			mochila(ModItens.PENA_CAPTURA, 1, ModItens.BROA_DE_FUBA, 3, ModItens.CALDO_DE_CANA, 2, ModItens.CHA_DE_BOLDO, 1);
			LutaDeTeste.contraIndomado(palco, "cocorrego:20");
			LutaDeTeste.suaVez(palco);
			palco.esperar(45);
			servidor(p -> AcessoRinha.deixar(p, 40, 35, "Envenenamento"));
			abrir("itens");
			for (String nome : List.of("en_menu", "en_menu_broa", "en_menu_caldo", "en_menu_cha")) {
				palco.foto(nome);
				tecla(DIREITA);
			}
			Ponteiro.telaGrande(palco, () -> palco.foto("en_menu_grande"));
			tecla(ESC);
			tecla(F);
			palco.foto("en_fugir");
			palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
			palco.esperarComFolga(() -> !palco.noServidor(GerenciadorRinhas::emRinha));
		});
		Ponteiro.telaGrande(palco, () -> telas("grande_"));
	}

	/** As telas de fora da luta, para as fotos em inglês e na janela grande. */
	private void telas(String prefixo) {
		comecar(BANDO);
		leva(0, ItemDeRinha.BOTINA);
		leva(2, ItemDeRinha.ANGU_REFORCADO);
		naMao(InteractionHand.MAIN_HAND, ModItens.LENCO_NO_PESCOCO, 1);
		clicarNoAr();
		apontar("galeto0");
		palco.foto(prefixo + "dar");
		fechar();
		naMao(InteractionHand.MAIN_HAND, ModItens.PIMENTA_MALAGUETA, 3);
		clicarNoAr();
		apontar("galeto2");
		palco.foto(prefixo + "dar_marmita");
		fechar();
		temperar(1, 40);
		naMao(InteractionHand.MAIN_HAND, ModItens.RACAO_DE_TREINO, 3);
		clicarNoAr();
		tecla(UM + 1);
		apontar("atributo1");
		palco.foto(prefixo + "racao");
		fechar();
		abrirFicha(2);
		Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaGaleto) mc.screen).testeTirar()));
		palco.foto(prefixo + "ficha");
		fechar();
		fichaApertada(prefixo + "ficha_apertada");
	}

	// ---------------------------------------------------------------- ajudas

	private void comecar(String... bando) {
		palco.limpar();
		ids = palco.bando(bando);
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.getInventory().setSelectedSlot(0);
		});
		palco.esperar(3);
	}

	private void naMao(InteractionHand mao, Item item, int quantos) {
		palco.fazerNoServidor(p -> p.setItemInHand(mao, new ItemStack(item, quantos)));
		palco.esperar(3);
	}

	/** O botão direito olhando para o nada, como faz quem joga. */
	private void clicarNoAr() {
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.esperar(3);
		palco.conferirIgual("TelaAgrado", palco.tela(), "com o item na mão, um clique no ar pergunta quem recebe");
	}

	private double[] onde(String area) {
		return palco.noCliente(mc -> ((TelaAgrado) mc.screen).testeToque(area));
	}

	private void apontar(String area) {
		Ponteiro.mover(palco, onde(area));
		palco.esperar(2);
	}

	/** Espera o servidor responder e o item chegar. */
	private void sossegar() {
		palco.esperar(2);
		palco.esperarAte(100, () -> palco.noCliente(mc -> !(mc.screen instanceof TelaAgrado t) || !t.testeOcupada()));
	}

	private void fechar() {
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(2);
	}

	private void abrirFicha(int qual) {
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaleto(null, mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).achar(ids.get(qual)))));
		palco.esperar(3);
	}

	private void mochila(Object... itens) {
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < itens.length; i += 2)
				p.getInventory().add(new ItemStack((Item) itens[i], (Integer) itens[i + 1]));
		});
		palco.esperar(3);
	}

	private int tem(Item item) {
		return palco.noServidor(p -> p.getInventory().countItem(item));
	}

	private Guardado galeto(ServerPlayer p, int qual) {
		return EquipeTreinador.de(p).achar(ids.get(qual));
	}

	private ItemDeRinha leva(int qual) {
		return palco.noServidor(p -> galeto(p, qual).leva());
	}

	private void leva(int qual, ItemDeRinha item) {
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).mudar(ids.get(qual), g -> g.comAgrado(item))));
		palco.esperar(3);
	}

	private int tempera(int qual) {
		return palco.noServidor(p -> galeto(p, qual).individuo().tempera(Atributo.ATAQUE_FISICO));
	}

	private void temperar(int qual, int quanto) {
		palco.fazerNoServidor(p -> {
			final Individuo i = galeto(p, qual).individuo().copia();
			i.ganharTempera(Atributo.ATAQUE_FISICO, quanto - i.tempera(Atributo.ATAQUE_FISICO));
			EquipeTreinador.gravar(p, EquipeTreinador.de(p).mudar(ids.get(qual), g -> g.comIndividuo(i)));
		});
		palco.esperar(3);
	}

	private void galista(String especieENivel) {
		palco.fazerNoServidor(p -> GerenciadorRinhas.iniciar(p, new Desafio(Desafio.Tipo.GALISTA, "Tonho da Feira", "Tonho",
				List.of(Palco.galeto(especieENivel, p.getRandom()))).em(p.position().add(0, 0, 8)), null));
		palco.esperarAte(100, () -> "TelaRinha".equals(palco.tela()));
		palco.fazerNoCliente(mc -> rinha().fecharBoasVindas());
	}

	private void servidor(Consumer<ServerPlayer> oQue) {
		palco.fazerNoServidor(oQue);
		palco.esperar(4);
		LutaDeTeste.suaVez(palco);
	}

	private static TelaRinha rinha() {
		return (TelaRinha) net.minecraft.client.Minecraft.getInstance().screen;
	}

	private String menu() {
		return palco.noCliente(mc -> rinha().testeMenu());
	}

	private int turno() {
		return palco.noCliente(mc -> rinha().estado().get("turno").getAsInt());
	}

	private int comidas() {
		return palco.noCliente(mc -> rinha().estado().get("comidas").getAsInt());
	}

	/** A narração já disse uma frase com este pedaço? */
	private boolean log(String pedaco) {
		return palco.noCliente(mc -> mc.screen instanceof TelaRinha t && t.estado().getAsJsonArray("log").asList().stream().anyMatch(l -> l.getAsString().contains(pedaco)));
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

	private boolean pode(String id) {
		return item(id).get("pode").getAsBoolean();
	}
}
