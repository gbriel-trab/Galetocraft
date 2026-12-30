package br.galetocraft.teste.cena;

import static br.galetocraft.teste.cena.AjudaNoPalco.acabar;
import static br.galetocraft.teste.cena.AjudaNoPalco.bloco;
import static br.galetocraft.teste.cena.AjudaNoPalco.blocos;
import static br.galetocraft.teste.cena.AjudaNoPalco.conferirDePerto;
import static br.galetocraft.teste.cena.AjudaNoPalco.corpo;
import static br.galetocraft.teste.cena.AjudaNoPalco.dica;
import static br.galetocraft.teste.cena.AjudaNoPalco.ele;
import static br.galetocraft.teste.cena.AjudaNoPalco.em;
import static br.galetocraft.teste.cena.AjudaNoPalco.faz;
import static br.galetocraft.teste.cena.AjudaNoPalco.fora;
import static br.galetocraft.teste.cena.AjudaNoPalco.limpo;
import static br.galetocraft.teste.cena.AjudaNoPalco.pedir;
import static br.galetocraft.teste.cena.AjudaNoPalco.pedirE;
import static br.galetocraft.teste.cena.AjudaNoPalco.segurar;
import static br.galetocraft.teste.cena.AjudaNoPalco.tem;
import static br.galetocraft.teste.cena.AjudaNoPalco.vigiar;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.Escolhido;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.client.tela.AjudaNaTela;
import br.galetocraft.client.trabalho.AcessoAjuda;
import br.galetocraft.mixin.AnzolAcesso;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.teste.Rede;
import br.galetocraft.client.trabalho.QuedaDaArvore;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.companheiro.Companheiro;
import br.galetocraft.jogador.Preferencias;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.phys.Vec3;

/**
 * O companheiro que ajuda, trabalho por trabalho, sozinho e com a tecla: quem vai, em quanto tempo, o que sai do lugar, o que fica e
 * onde vai parar. GALETO_PARTE=lenha,mina roda só estas partes; no servidor dedicado (GALETO_DEDICADO=Companheiro) só a de sair e voltar.
 */
public final class CompanheiroCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.stream(System.getenv().getOrDefault("GALETO_PARTE", "").split(",")).filter(s -> !s.isEmpty()).toList();
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule natural_health_regeneration false");
		final Map<String, Runnable> partes = new LinkedHashMap<>();
		if (Rede.dedicado())
			partes.put("rede", this::rede);
		else {
			partes.put("lenha", this::lenha);
			partes.put("mina", this::mina);
			partes.put("roca", this::roca);
			partes.put("agua", this::agua);
			partes.put("fogo", this::fogo);
			partes.put("carga", this::carga);
			partes.put("cuidado", this::cuidado);
			partes.put("ninguem", this::ninguem);
			partes.put("lado", this::lado);
			partes.put("rinha", this::rinha);
			partes.put("quieto", this::quieto);
		}
		partes.forEach((nome, parte) -> {
			if (!SO.isEmpty() && !SO.contains(nome))
				return;
			palco.log("---- " + nome);
			limpo(palco);
			palco.bando("taturico:10", "cocorion:10", "cocorrego:10", "pirococo:12", "cocorvolt:10");
			palco.fazerNoServidor(p -> p.setAttached(Preferencias.TIPO, Map.of(Companheiro.SOZINHO, true)));
			parte.run();
		});
		palco.fazerNoServidor(p -> p.setAttached(Preferencias.TIPO, Map.of()));
		limpo(palco);
		palco.comando("gamerule natural_health_regeneration true");
	}

	private void usar() {
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(4);
	}

	/** Bate no que está na mira, segurando o botão, até ele quebrar. */
	private void quebrar(int x, int y, int z) {
		palco.contexto.getInput().holdKey((Options o) -> o.keyAttack);
		palco.esperarAte(200, () -> bloco(palco, x, y, z).isAir());
		palco.contexto.getInput().releaseKey((Options o) -> o.keyAttack);
	}

	/** De fora, em volta da pessoa, com ele à vista. */
	private void deFora(String nome, float volta, float altura, double longe) {
		Olhar.deFora(palco, volta, altura, longe);
		palco.foto(nome);
		Olhar.deDentro(palco);
	}

	private int servicos(String especie, Talento t) {
		return palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().filter(g -> g.especie().equals(especie)).findFirst().orElseThrow().memoria().servicos(t));
	}

	/** De fábrica, ele não mexe em nada que ninguém pediu. */
	private void quieto() {
		palco.fazerNoServidor(p -> p.setAttached(Preferencias.TIPO, Map.of()));
		palco.comando("place feature minecraft:birch 0 -60 3");
		palco.comando("item replace entity @p weapon.mainhand with iron_axe");
		palco.esperar(4);
		final int havia = toras();
		em(palco, 0.5, 0.5, new Vec3(0.5, -58.6, 3.5));
		palco.fazerNoServidor(p -> ColoEMontaria.porAoLado(p, EquipeTreinador.de(p).equipe().get(1)));
		palco.esperar(20);
		quebrar(0, -59, 3);
		palco.conferir(!palco.esperarAte(200, () -> toras() < havia - 1) && palco.noServidor(ColoEMontaria::guardadoFora) != null, "quebrei um tronco e ele só ficou olhando (" + toras() + " de " + havia + ")");
		em(palco, 0.5, 0.5, new Vec3(0.5, -57.5, 3.5)); // a de baixo já não está lá; a mira bate na copa, e vale como a árvore
		palco.esperar(4);
		pedirE(palco, "cocorion", "lenha");
		palco.conferir(palco.esperarAte(500, () -> toras() == 0), "pedi, e ele derrubou o resto, com o toco (" + toras() + ")");
		acabar(palco, 1200);
	}

	// ---------------------------------------------------------------- lenha

	private int toras() {
		return blocos(palco, -10, -60, -4, 10, -34, 18, s -> s.is(BlockTags.LOGS));
	}

	private void lenha() {
		palco.comando("place feature minecraft:fancy_oak 0 -60 7");
		palco.esperar(4);
		final int havia = toras();
		palco.conferir(havia > 3, "nasceu uma árvore com " + havia + " toras");
		em(palco, 0.5, 0.5, new Vec3(0.5, -58.6, 7.5));
		palco.esperar(6);
		palco.conferirIgual("lenha cocorion", dica(palco), "a dica da mira diz o trabalho e quem iria");
		palco.foto("lenha_1_dica");
		pedirE(palco, "cocorion", "lenha");
		palco.esperar(40);
		palco.foto("lenha_2_bica");
		palco.conferir(palco.esperarAte(300, () -> palco.noCliente(mc -> QuedaDaArvore.quantas()) == 1), "ela começa a tombar");
		for (int i = 1; i <= 5; i++) {
			palco.esperar(7);
			palco.foto("lenha_2_tomba_" + i);
		}
		palco.esperar(12);
		palco.foto("lenha_2_toras_no_chao");
		acabar(palco, 1200);
		palco.conferirIgual(0, toras(), "a árvore inteira caiu");
		palco.conferirIgual(0, blocos(palco, -10, -60, -4, 10, -34, 18, s -> s.is(BlockTags.LEAVES)), "e nenhuma folha ficou no ar");
		palco.conferirIgual(havia, tem(palco, Items.OAK_LOG), "todas as toras estão na mochila");
		palco.conferir(tem(palco, Items.OAK_SAPLING) == 0 || bloco(palco, 0, -60, 7).is(Blocks.OAK_SAPLING), "se caiu muda, uma está plantada no lugar (" + bloco(palco, 0, -60, 7) + ")");
		palco.conferirIgual(0, palco.noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(20), i -> i.getItem().is(net.minecraft.tags.ItemTags.LOGS)).size()), "e nenhuma ficou no chão");
		palco.conferirIgual(havia, servicos("cocorion", Talento.LENHA), "as toras contam para ele aprender");
		palco.foto("lenha_3_fim");

		// sozinho: a pessoa derruba um tronco com o machado dela, e ele cuida do resto
		palco.comando("fill -10 -60 -4 10 -30 18 air");
		palco.comando("clear @p");
		palco.comando("place feature minecraft:birch 0 -60 3");
		palco.comando("item replace entity @p weapon.mainhand with iron_axe");
		palco.esperar(4);
		final int outra = toras();
		em(palco, 0.5, 0.5, new Vec3(0.5, -58.6, 3.5));
		quebrar(0, -59, 3);
		palco.conferir(palco.esperarAte(500, () -> toras() == 0), "quebrei um tronco e ele derrubou o resto sozinho (" + toras() + " de " + outra + ")");
		acabar(palco, 1200);
		palco.conferirIgual(1, palco.noServidor(p -> p.getMainHandItem().getDamageValue()), "o machado só gastou com o meu tronco");
		palco.conferir(tem(palco, Items.BIRCH_LOG) >= outra - 1, "e as toras dele vieram para a mochila");
	}

	// ---------------------------------------------------------------- mina

	private void mina() {
		palco.comando("fill -9 -60 4 9 -53 24 stone");
		for (String v : new String[] { "0 -59 4", "0 -59 5", "1 -59 5", "1 -58 6", "0 -58 5" })
			palco.comando("setblock " + v + " iron_ore");
		palco.fazerNoServidor(p -> ColoEMontaria.porAoLado(p, EquipeTreinador.de(p).equipe().get(1)));
		em(palco, 0.5, 0.5, new Vec3(0.5, -58.5, 4));
		palco.esperar(6);
		palco.conferirIgual("mina taturico", dica(palco), "o escolhido na barra vai primeiro, se ele sabe, mesmo com outro já fora");
		palco.conferir(palco.noServidor(p -> Escolhido.escolher(p, EquipeTreinador.de(p).equipe().get(3).id())), "a pessoa escolhe o Pirococó, que não minera");
		palco.esperar(6);
		palco.conferirIgual("mina cocorion", dica(palco), "se o escolhido não sabe, quem já está fora e dá conta continua, mesmo havendo um mineiro melhor");
		vigiar(palco);
		pedirE(palco, "cocorion", "mina");
		palco.esperar(30);
		palco.foto("mina_1_veio");
		deFora("mina_1_veio_de_fora", 60, 25, 5);
		acabar(palco, 1200);
		conferirDePerto(palco, 5);
		palco.conferirIgual(5, tem(palco, Items.RAW_IRON), "o veio inteiro, também em diagonal");
		palco.conferirIgual(0, blocos(palco, -9, -60, 4, 9, -53, 24, s -> s.is(Blocks.IRON_ORE)), "não sobrou nenhum");

		palco.comando("fill 3 -59 4 3 -59 5 diamond_ore");
		em(palco, 1.5, 0.5, new Vec3(3.5, -58.5, 4));
		palco.esperar(6);
		palco.conferirIgual("mina taturico", dica(palco), "o diamante pede quem tem nível: a dica já mostra o outro");
		palco.foto("mina_2_dica_diamante");
		pedir(palco);
		palco.conferir(palco.esperarAte(10, () -> fora(palco).equals("taturico") && corpo(palco)), "a troca leva menos de meio segundo");
		palco.foto("mina_3_troca");
		acabar(palco, 600);
		palco.conferirIgual(2, tem(palco, Items.DIAMOND), "e os diamantes são meus");

		palco.comando("setblock 6 -59 4 gold_ore");
		palco.comando("setblock 6 -59 5 lava");
		em(palco, 4.5, 0.5, new Vec3(6.5, -58.5, 4));
		pedir(palco);
		palco.esperar(8);
		palco.foto("mina_4_lava");
		palco.conferir(bloco(palco, 6, -59, 4).is(Blocks.GOLD_ORE), "minério encostado em lava fica");
		palco.conferirIgual("", faz(palco), "e ele nem começa");

		// sozinho: o primeiro carvão é da pessoa
		for (String v : new String[] { "-3 -59 4", "-3 -59 5", "-4 -59 5", "-3 -58 6" })
			palco.comando("setblock " + v + " coal_ore");
		palco.comando("item replace entity @p weapon.mainhand with iron_pickaxe");
		em(palco, -2.5, 1.5, new Vec3(-2.5, -58.5, 4));
		quebrar(-3, -59, 4);
		palco.conferir(palco.esperarAte(600, () -> blocos(palco, -9, -60, 4, 9, -53, 24, s -> s.is(Blocks.COAL_ORE)) == 0), "quebrei um carvão e ele seguiu o veio");
		acabar(palco, 600);

		// o corredor, que para antes da lava
		palco.comando("clear @p");
		palco.comando("setblock -7 -59 15 lava");
		palco.comando("setblock -6 -59 8 coal_ore");
		em(palco, -6.5, 1.5, new Vec3(-6.5, -58.5, 4));
		palco.esperar(6);
		palco.conferirIgual("mina taturico", dica(palco), "numa pedra lisa a dica também aparece");
		vigiar(palco);
		pedirE(palco, "taturico", "mina");
		palco.esperar(60);
		palco.foto("mina_5_corredor");
		acabar(palco, 2400);
		conferirDePerto(palco, 21);
		int longe = 0;
		while (bloco(palco, -7, -60, 4 + longe).isAir() && bloco(palco, -7, -59, 4 + longe).isAir())
			longe++;
		palco.conferirIgual(10, longe, "um corredor de 1 por 2 que para antes de encostar na lava");
		palco.conferir(bloco(palco, -7, -59, 15).is(Blocks.LAVA) && bloco(palco, -7, -59, 14).is(Blocks.STONE), "a lava continua fechada");
		palco.conferirIgual(1, tem(palco, Items.COAL), "e o carvão da parede veio junto");
		palco.conferirIgual(20, tem(palco, Items.COBBLESTONE), "com as pedras");
		em(palco, -6.5, 1.5, new Vec3(-6.5, -59, 8));
		palco.foto("mina_6_corredor_pronto");
	}

	// ---------------------------------------------------------------- roça

	private void campo(int umidade, String planta) {
		palco.comando("fill -4 -61 4 4 -61 12 farmland[moisture=" + umidade + "]");
		palco.comando("fill -4 -60 4 4 -60 12 " + planta);
		palco.comando("setblock 0 -60 8 air");
		palco.comando("setblock 0 -61 8 water");
	}

	private int trigo(int idade) {
		return trigo(idade, idade);
	}

	/** Os pés de trigo entre estas idades: o que acabou de ser plantado pode já ter crescido um pouco. */
	private int trigo(int de, int ate) {
		return blocos(palco, -4, -60, 4, 4, -60, 12, s -> s.is(Blocks.WHEAT) && s.getValue(CropBlock.AGE) >= de && s.getValue(CropBlock.AGE) <= ate);
	}

	private void roca() {
		campo(7, "wheat[age=7]");
		em(palco, 0.5, 1.5, new Vec3(0.5, -59.7, 5.5));
		palco.esperar(6);
		palco.conferirIgual("plantio taturico", dica(palco), "roça madura chama quem planta");
		palco.foto("roca_1_dica");
		vigiar(palco);
		pedirE(palco, "taturico", "plantio");
		palco.esperar(40);
		palco.foto("roca_2_colhe");
		acabar(palco, 1500);
		conferirDePerto(palco, 15);
		palco.conferirIgual(15, tem(palco, Items.WHEAT), "colheu tudo num raio de 2"); // na mira está a primeira fileira: três para dentro, cinco de largura
		palco.conferirIgual(80, trigo(0, 7), "e tudo ficou replantado");
		palco.conferirIgual(65, trigo(7), "o resto da roça ele não tocou");

		// sozinho: a pessoa colhe uns pés com a mão, e ele colhe em volta e replanta os dela
		campo(7, "wheat[age=7]");
		em(palco, 1.5, 2.5, new Vec3(1.5, -59.6, 4.5));
		quebrar(1, -60, 4);
		em(palco, 2.5, 2.5, new Vec3(2.5, -59.6, 4.5));
		quebrar(2, -60, 4);
		acabar(palco, 1500);
		palco.esperarAte(300, () -> faz(palco).isEmpty() && trigo(0, 7) == 80);
		palco.conferirIgual(80, trigo(0, 7), "colhi uns pés e ele replantou todos, sem deixar cova vazia");
		palco.conferir(trigo(0, 6) >= 15, "e colheu os outros em volta: " + trigo(0, 6));

		// terra vazia: a semente sai da mochila
		campo(7, "air");
		palco.comando("clear @p");
		palco.comando("give @p beetroot_seeds 10");
		em(palco, 0.5, 2.5, new Vec3(0.5, -61, 5.5));
		palco.esperar(6);
		palco.conferirIgual("plantio taturico", dica(palco), "terra arada vazia com semente na mochila também é serviço");
		pedirE(palco, "taturico", "plantio");
		acabar(palco, 900);
		palco.conferirIgual(10, blocos(palco, -4, -60, 4, 4, -60, 12, s -> s.is(Blocks.BEETROOTS)), "plantou as dez");
		palco.conferirIgual(0, tem(palco, Items.BEETROOT_SEEDS), "e gastou as dez");

		campo(0, "wheat[age=2]");
		palco.comando("clear @p");
		em(palco, 0.5, 1.5, new Vec3(0.5, -59.8, 7.5));
		palco.esperar(6);
		palco.conferirIgual("rega cocorrego", dica(palco), "roça verde chama quem rega");
		pedirE(palco, "cocorrego", "rega");
		palco.esperar(34);
		palco.foto("roca_3_rega");
		acabar(palco, 1800);
		palco.conferirIgual(0, blocos(palco, -4, -61, 4, 4, -61, 10, s -> s.getBlock() instanceof FarmBlock && s.getValue(FarmBlock.MOISTURE) < 7), "a terra ficou úmida");
		palco.conferirIgual(0, trigo(2) - blocos(palco, -4, -60, 11, 4, -60, 12, s -> s.is(Blocks.WHEAT) && s.getValue(CropBlock.AGE) == 2), "e toda planta ao alcance deu um pulo");
		// o fogo que se espalha ele apaga sem ninguém pedir
		palco.comando("fill 3 -60 -2 5 -60 0 oak_planks");
		palco.comando("fill 3 -59 -2 5 -59 0 fire");
		palco.conferir(palco.esperarAte(120, () -> blocos(palco, 1, -60, -4, 8, -56, 3, s -> s.is(Blocks.FIRE)) == 0), "e apagou o fogo solto");
	}

	// ---------------------------------------------------------------- água e lava

	private void agua() {
		palco.comando("fill -4 -63 4 4 -61 12 water");
		em(palco, 0.5, 1.5, new Vec3(0.5, -61.1, 7.5));
		palco.esperar(6);
		palco.conferirIgual("pesca cocorrego", dica(palco), "a água chama quem pesca");
		pedirE(palco, "cocorrego", "pesca");
		palco.esperar(60);
		palco.foto("agua_1_pesca");
		deFora("agua_1_pesca_de_fora", 60, 20, 5);
		Relogio.acelerar(palco, 340);
		palco.conferir(palco.noServidor(p -> p.getInventory().getNonEquipmentItems().stream().mapToInt(ItemStack::getCount).sum()) >= 2, "em 20 segundos vieram dois");
		palco.conferirIgual("pesca", faz(palco), "e ele continua até ser chamado");
		pedir(palco);
		palco.conferir(palco.esperarAte(10, () -> faz(palco).isEmpty()), "a tecla de novo na água: ele para");
		palco.conferirIgual("cocorrego", fora(palco), "mas continua ao lado");

		// com a vara da pessoa perto dele, o peixe nota o anzol mais cedo
		palco.comando("item replace entity @p weapon.mainhand with fishing_rod");
		em(palco, 0.5, 2.5, new Vec3(0.5, -60.4, 8.5));
		usar();
		palco.conferir(palco.esperarAte(80, () -> palco.noServidor(p -> p.fishing != null && ((AnzolAcesso) p.fishing).galetocraft$espera() > 60)), "o anzol está na água");
		final int antes = palco.noServidor(p -> ((AnzolAcesso) p.fishing).galetocraft$espera());
		palco.esperar(20);
		final int andou = antes - palco.noServidor(p -> ((AnzolAcesso) p.fishing).galetocraft$espera());
		palco.conferir(andou >= 35, "a espera anda o dobro: " + andou + " em 20 ticks");
		usar();
		palco.comando("clear @p");

		palco.comando("fill -4 -63 4 4 -61 12 dirt");
		palco.comando("fill -1 -61 5 1 -61 7 lava");
		em(palco, 0.5, 1.5, new Vec3(0.5, -60.2, 6.5));
		palco.esperar(6);
		palco.conferirIgual("rega cocorrego", dica(palco), "e a lava, quem rega");
		pedirE(palco, "cocorrego", "rega");
		palco.esperar(40);
		palco.foto("agua_2_lava");
		acabar(palco, 900);
		palco.conferirIgual(9, blocos(palco, -1, -61, 5, 1, -61, 7, s -> s.is(Blocks.OBSIDIAN)), "a lava parada virou obsidiana");
	}

	// ---------------------------------------------------------------- fogo e energia

	private Container fornalha() {
		return palco.noServidor(p -> (Container) p.level().getBlockEntity(new BlockPos(0, -60, 4)));
	}

	private void fogo() {
		palco.comando("setblock 0 -60 4 furnace[facing=north]");
		palco.comando("item replace block 0 -60 4 container.0 with raw_iron 16");
		em(palco, 0.5, 1.5, new Vec3(0.5, -59.5, 4));
		palco.esperar(6);
		palco.conferirIgual("fogo pirococo", dica(palco), "fornalha apagada chama quem acende");
		pedirE(palco, "pirococo", "fogo");
		palco.conferir(palco.esperarAte(80, () -> bloco(palco, 0, -60, 4).getValue(AbstractFurnaceBlock.LIT)), "a fornalha acendeu sem carvão");
		palco.foto("fogo_1_fornalha");
		Relogio.acelerar(palco, 420);
		palco.conferir(fornalha().getItem(2).getCount() >= 2 && fornalha().getItem(1).isEmpty(), "e assa enquanto ele fica por perto: " + fornalha().getItem(2));
		pedir(palco);
		palco.conferir(palco.esperarAte(10, () -> faz(palco).isEmpty()), "a tecla de novo na mesma fornalha: ele para");
		palco.conferir(palco.esperarAte(80, () -> !bloco(palco, 0, -60, 4).getValue(AbstractFurnaceBlock.LIT)), "e ela se apaga");

		palco.comando("setblock 2 -60 4 campfire[lit=false]");
		palco.comando("setblock -2 -60 4 red_candle[candles=4,lit=false]");
		em(palco, 1.5, 1.5, new Vec3(2.5, -59.8, 4.5));
		pedirE(palco, "pirococo", "fogo");
		palco.conferir(palco.esperarAte(100, () -> bloco(palco, 2, -60, 4).getValue(net.minecraft.world.level.block.CampfireBlock.LIT)), "a fogueira acendeu");
		em(palco, -0.5, 1.5, new Vec3(-1.5, -59.8, 4.5));
		pedir(palco);
		palco.conferir(palco.esperarAte(120, () -> bloco(palco, -2, -60, 4).getValue(CandleBlock.LIT)), "e as velas também");

		// no escuro ele clareia em volta
		palco.comando("setblock 2 -60 4 air");
		palco.comando("setblock -2 -60 4 air");
		palco.comando("time set midnight");
		em(palco, 0.5, -3.5, new Vec3(0.5, -59, 4));
		palco.conferir(palco.esperarAte(40, () -> !palco.noCliente(mc -> AcessoAjuda.luzes()).isEmpty()), "de noite há luz em volta dele");
		palco.esperar(10);
		palco.foto("fogo_2_noite");
		deFora("fogo_3_noite_de_fora", 150, 12, 5);
		palco.comando("time set noon");
		palco.conferir(palco.esperarAte(40, () -> palco.noCliente(mc -> AcessoAjuda.luzes()).isEmpty()), "e de dia ela se apaga");

		palco.fazerNoServidor(ColoEMontaria::recolher);
		palco.comando("setblock 0 -60 4 air");
		palco.comando("setblock 0 -60 4 furnace[facing=north]");
		palco.comando("item replace block 0 -60 4 container.0 with raw_iron 16");
		palco.comando("item replace block 0 -60 4 container.1 with coal 4");
		em(palco, 0.5, 1.5, new Vec3(0.5, -59.5, 4));
		palco.esperarAte(40, () -> "energia cocorvolt".equals(dica(palco))); // a fornalha acende na vez dela
		palco.conferirIgual("energia cocorvolt", dica(palco), "fornalha acesa chama quem apressa");
		pedirE(palco, "cocorvolt", "energia");
		palco.esperar(50);
		palco.foto("fogo_4_energia");
		final int antes = fornalha().getItem(2).getCount();
		Relogio.acelerar(palco, 400);
		palco.conferir(fornalha().getItem(2).getCount() - antes >= 3, "em 20 segundos, o que levaria 40: " + (fornalha().getItem(2).getCount() - antes));
		palco.conferir(palco.noCliente(mc -> mc.player.hasEffect(MobEffects.HASTE)), "e a pessoa ao lado dele tem Pressa");
		palco.conferir(palco.noCliente(mc -> mc.player.getEffect(MobEffects.HASTE) != null && mc.player.getEffect(MobEffects.HASTE).getAmplifier() == 1), "a segunda, porque ele é nível 3");
	}

	// ---------------------------------------------------------------- carga

	private void carga() {
		palco.comando("setblock 0 -60 4 chest[facing=north]");
		palco.comando("item replace block 0 -60 4 container.0 with cobblestone 1");
		palco.comando("item replace block 0 -60 4 container.1 with oak_log 1");
		palco.comando("item replace entity @p hotbar.0 with cobblestone 10");
		palco.comando("item replace entity @p inventory.0 with cobblestone 40");
		palco.comando("item replace entity @p inventory.1 with dirt 5");
		palco.comando("item replace entity @p inventory.2 with oak_log 20");
		em(palco, 0.5, 1.5, new Vec3(0.5, -59.5, 4.2));
		palco.esperar(6);
		palco.conferir(dica(palco).startsWith("carga "), "o baú chama quem carrega (" + dica(palco) + ")");
		palco.foto("carga_1_dica");
		pedir(palco);
		palco.conferir(palco.esperarAte(200, () -> tem(palco, Items.OAK_LOG) == 0), "guardou o que o baú já tinha");
		final Container bau = palco.noServidor(p -> (Container) p.level().getBlockEntity(new BlockPos(0, -60, 4)));
		palco.conferirIgual("41 21", palco.noServidor(p -> bau.countItem(Items.COBBLESTONE) + " " + bau.countItem(Items.OAK_LOG)), "sem perder nem criar nada");
		palco.conferirIgual("10 5", tem(palco, Items.COBBLESTONE) + " " + tem(palco, Items.DIRT), "a barra de baixo fica, e o que o baú não tem também");
		pedir(palco);
		palco.esperar(6);
		palco.foto("carga_2_nada_igual");

		// o que cai por perto vem; o que a pessoa joga fora de propósito, não
		palco.comando("clear @p");
		em(palco, 0.5, 0.5, new Vec3(0.5, -59.5, 4.2));
		palco.comando("summon item 3.5 -59.5 2.5 {Item:{id:\"minecraft:emerald\",count:5}}");
		palco.conferir(palco.esperarAte(200, () -> tem(palco, Items.EMERALD) == 5), "o que caiu a três blocos veio para a mochila");
		palco.fazerNoServidor(p -> p.drop(new ItemStack(Items.DIRT, 3), false, true).setPos(p.getX() + 3, p.getY(), p.getZ()));
		palco.esperar(70);
		palco.conferirIgual(0, tem(palco, Items.DIRT), "o que eu joguei fora ficou no chão");

		// mochila cheia: vai para o alforje
		palco.semNinguem();
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < 36; i++)
				p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
			p.getInventory().setItem(p.getInventory().getSelectedSlot(), ItemStack.EMPTY);
			p.getInventory().setItem(20, new ItemStack(Items.BREAD, 12));
		});
		palco.comando("item replace entity @p weapon.mainhand with stone_sword");
		palco.esperar(4);
		for (String i : new String[] { "diamond", "raw_gold", "wheat", "apple" })
			palco.comando("summon item 2.5 -59.5 2.5 {Item:{id:\"minecraft:" + i + "\",count:7}}");
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(10)).isEmpty() && !Companheiro.leva(p))), "com a mochila cheia, ele também pega");
		palco.comando("item replace entity @p weapon.mainhand with air");
		palco.fazerNoServidor(p -> {
			final var g = ele(p);
			p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, g.getBoundingBox().getCenter());
			p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
		});
		palco.esperar(4);
		palco.contexto.getInput().holdKey((Options o) -> o.keyShift);
		palco.esperar(3);
		usar();
		palco.contexto.getInput().releaseKey((Options o) -> o.keyShift);
		palco.conferirIgual("TelaAlforje", palco.tela(), "agachado, o clique nele abre o alforje");
		palco.esperar(4);
		palco.foto("carga_3_alforje");
		palco.conferirIgual("diamond raw_gold wheat apple", palco.noCliente(mc -> String.join(" ", mc.player.containerMenu.slots.subList(0, 4).stream().map(s -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem().getItem()).getPath()).toList())),
				"e lá está o que não coube");
		final int espacos = palco.noCliente(mc -> mc.player.containerMenu.slots.size() - 36);
		palco.conferirIgual(18, espacos, "18 espaços no nível 2");
		// leva o ouro para o último espaço, que quem carrega menos não alcança
		palco.fazerNoCliente(mc -> {
			mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, 1, 0, ClickType.PICKUP, mc.player);
			mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, espacos - 1, 0, ClickType.PICKUP, mc.player);
		});
		palco.esperar(4);
		palco.fazerNoCliente(mc -> mc.player.closeContainer());
		palco.esperar(3);
		palco.fazerNoServidor(p -> ColoEMontaria.porAoLado(p, EquipeTreinador.de(p).equipe().get(1)));
		palco.esperar(4);
		palco.conferir(palco.noServidor(br.galetocraft.trabalho.companheiro.Alforje::abrir), "o cocorion também carrega um");
		palco.esperar(6);
		palco.conferirIgual("9 0", palco.noCliente(mc -> mc.player.containerMenu.slots.size() - 36 + " " + mc.player.containerMenu.slots.stream().filter(s -> s.getItem().is(Items.RAW_GOLD)).count()), "menor: o ouro do fundo não aparece");
		palco.foto("carga_4_alforje_menor");
		palco.fazerNoCliente(mc -> mc.player.closeContainer());
		palco.esperar(3);
		palco.fazerNoServidor(p -> ColoEMontaria.porAoLado(p, EquipeTreinador.de(p).equipe().get(2)));
		palco.esperar(4);
		palco.noServidor(br.galetocraft.trabalho.companheiro.Alforje::abrir);
		palco.esperar(6);
		palco.conferirIgual(1L, palco.noCliente(mc -> mc.player.containerMenu.slots.stream().filter(s -> s.getItem().is(Items.RAW_GOLD)).count()), "e volta a aparecer com quem carrega mais");
		palco.fazerNoCliente(mc -> mc.player.closeContainer());
		palco.esperar(3);
	}

	// ---------------------------------------------------------------- cuidado

	private float vida() {
		return palco.noServidor(ServerPlayer::getHealth);
	}

	private void cuidado() {
		palco.fazerNoServidor(p -> ColoEMontaria.porAoLado(p, EquipeTreinador.de(p).equipe().get(3)));
		palco.comando("damage @p 8 minecraft:generic");
		palco.esperar(4);
		final float antes = vida();
		Relogio.acelerar(palco, 80);
		palco.conferirIgual(antes, vida(), "logo depois do golpe ainda não");
		Relogio.acelerar(palco, 260);
		palco.conferir(vida() >= antes + 2 && vida() <= antes + 4, "fora de perigo, meio coração a cada 4 segundos: " + antes + " e agora " + vida());
		palco.foto("cuidado_1_vida");

		palco.fazerNoServidor(p -> {
			p.setHealth(p.getMaxHealth());
			final ServerPlayer z = Compadre.entrar(p, "Ze", 0.5, 5.5, "cocorrego:9");
			z.setHealth(12);
		});
		em(palco, 0.5, 0.5, new Vec3(0.5, -59, 5.5));
		palco.esperar(10);
		palco.conferirIgual("cuidado pirococo", dica(palco), "uma pessoa ferida é serviço de quem cura");
		palco.foto("cuidado_2_dica");
		pedirE(palco, "pirococo", "cuidado");
		Relogio.acelerar(palco, 260);
		palco.conferir(palco.noServidor(p -> Compadre.achar(p, "Ze").getHealth()) >= 14, "e ela se recupera: " + palco.noServidor(p -> Compadre.achar(p, "Ze").getHealth()));
		palco.foto("cuidado_3_ze");
		palco.fazerNoServidor(p -> Compadre.sair(p, "Ze"));
		palco.conferir(palco.esperarAte(20, () -> faz(palco).isEmpty()), "a pessoa foi embora: ele larga o serviço");
	}

	// ---------------------------------------------------------------- ninguém sabe

	private void ninguem() {
		palco.bando("taturico:10", "vagalo:8");
		palco.comando("place feature minecraft:birch 0 -60 6");
		em(palco, 0.5, 1.5, new Vec3(0.5, -58.6, 6.5));
		palco.esperar(6);
		palco.conferirIgual("", dica(palco), "ninguém do Bando sabe lenhar: não há dica");
		pedir(palco);
		palco.conferir(palco.esperarAte(10, () -> palco.noCliente(mc -> AjudaNaTela.mostrando() != null)), "mas a tecla explica");
		palco.esperar(4);
		palco.foto("ninguem_1_lenha");
		palco.conferirIgual("", fora(palco), "e ninguém sai da pena");
		palco.bando("taturico:10", "cocorion:8");
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).guardarNoPlantel(EquipeTreinador.de(p).equipe().get(1).id())));
		palco.esperar(4);
		pedir(palco);
		palco.esperar(6);
		palco.foto("ninguem_2_plantel");
		palco.conferir(palco.noCliente(mc -> AjudaNaTela.mostrando() != null && AjudaNaTela.mostrando().guardado() && AjudaNaTela.mostrando().retrato().equals("cocorion")), "quem sabe está no Plantel, e o aviso diz");
		palco.comando("setblock 0 -60 3 ancient_debris");
		em(palco, 0.5, 0.5, new Vec3(0.5, -59.5, 3));
		pedir(palco);
		palco.esperar(6);
		palco.foto("ninguem_3_nivel");
		palco.conferir(palco.noCliente(mc -> AjudaNaTela.mostrando() != null && AjudaNaTela.mostrando().nivel() == 3), "o taturicó minera, mas não isto: o aviso diz de que nível precisa");
	}

	// ---------------------------------------------------------------- ao lado

	private double distancia() {
		return palco.noServidor(p -> ColoEMontaria.corpo(p) == null ? 99.0 : Math.hypot(ele(p).getX() - p.getX(), ele(p).getZ() - p.getZ()));
	}

	private void lado() {
		em(palco, 0.5, -10.5, new Vec3(0.5, -40, 20));
		pedir(palco);
		palco.conferir(palco.esperarAte(10, () -> fora(palco).equals("taturico") && corpo(palco)), "mirando em nada, sai o primeiro do Bando que trabalha");
		palco.conferirIgual("taturico", palco.noServidor(p -> EquipeTreinador.de(p).equipe().getFirst().especie()), "e a ordem do Bando não muda");
		palco.esperar(20);
		deFora("lado_1_parado", 150, 14, 4);
		em(palco, 0.5, -10.5, new Vec3(0.5, -58.4, 20));
		palco.contexto.getInput().holdKey((Options o) -> o.keyUp);
		palco.contexto.getInput().holdKey((Options o) -> o.keySprint);
		double pior = 0;
		for (int i = 0; i < 80; i++) {
			palco.esperar(1);
			pior = Math.max(pior, distancia());
			if (i == 50) {
				Olhar.deFora(palco, 140, 14, 5);
				palco.foto("lado_2_corre");
				Olhar.deDentro(palco);
			}
		}
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUp);
		palco.contexto.getInput().releaseKey((Options o) -> o.keySprint);
		palco.conferir(pior < 12, "correndo, ele não fica para trás (o mais longe: " + pior + ")");
		palco.conferir(palco.esperarAte(60, () -> distancia() < 4), "e para perto quando eu paro: " + distancia());
		// longe demais: chega num pulo
		em(palco, 0.5, -10.5, new Vec3(0.5, -58.4, 20));
		em(palco, 20.5, 12.5, new Vec3(0.5, -58.4, 12));
		palco.conferir(palco.esperarAte(20, () -> distancia() < 6), "fui para longe e ele chegou num pulo: " + distancia());
		// no ar ele espera escondido, e volta quando há chão
		palco.comando("fill 18 -30 10 22 -30 14 glass");
		palco.comando("gamemode creative @p");
		palco.fazerNoServidor(p -> {
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
		});
		em(palco, new Vec3(0.5, -35, 0.5), new Vec3(0.5, -40, 20));
		palco.conferir(palco.esperarAte(20, () -> !corpo(palco)), "no ar não há chão para ele: some");
		palco.conferirIgual("taturico", fora(palco), "mas continua fora comigo");
		palco.foto("lado_3_no_ar");
		em(palco, new Vec3(20.5, -29, 12.5), new Vec3(0.5, -28, 12));
		palco.conferir(palco.esperarAte(40, () -> corpo(palco)), "pisei num lugar firme: ele volta");
		palco.comando("gamemode survival @p");
		em(palco, 0.5, 0.5, new Vec3(0.5, -40, 20));
		palco.comando("fill 18 -30 10 22 -30 14 air");
		palco.conferir(palco.esperarAte(20, () -> corpo(palco)), "de volta ao chão");
		pedir(palco);
		palco.conferir(palco.esperarAte(10, () -> fora(palco).isEmpty()), "à toa, a tecla em nada o devolve ao Bando");
		pedir(palco);
		palco.esperar(8);
		segurar(palco);
		palco.conferirIgual("", fora(palco), "e segurar a tecla também");
		// nunca na frente da mira
		palco.comando("fill -2 -60 4 2 -58 4 stone");
		pedir(palco);
		palco.esperar(10);
		palco.comando("item replace entity @p weapon.mainhand with stone_pickaxe");
		em(palco, 0.5, 0.5, new Vec3(0.5, -59.5, 4)); // a pedra de baixo: a de cima se vê por cima dele
		palco.fazerNoServidor(p -> ele(p).snapTo(0.5, -60, 2.2, 180, 0));
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> Math.abs(ele(p).getX() - 0.5) > 0.8)), "entre mim e a pedra ele sai de lado");
		// trabalhando, a tecla em nada o chama de volta
		palco.comando("clear @p");
		palco.comando("fill -8 -60 6 8 -55 28 stone");
		em(palco, 4.5, 2.5, new Vec3(4.5, -58.5, 6));
		pedirE(palco, "taturico", "mina");
		palco.esperar(6);
		em(palco, 4.5, 2.5, new Vec3(4.5, -30, 6));
		pedir(palco);
		palco.conferir(palco.esperarAte(10, () -> faz(palco).isEmpty()) && fora(palco).equals("taturico"), "\"volta aqui\": ele larga o serviço e fica ao lado");
	}

	// ---------------------------------------------------------------- a Rinha no meio

	private void rinha() {
		palco.fazerNoServidor(p -> ColoEMontaria.porAoLado(p, EquipeTreinador.de(p).equipe().get(1)));
		palco.esperar(10);
		palco.conferir(LutaDeTeste.contraIndomado(palco, "espinhoco:9"), "a Rinha abriu com ele ao lado");
		palco.conferir(!corpo(palco), "ele some do lado enquanto a Rinha dura");
		pedir(palco);
		palco.esperar(4);
		palco.conferirIgual("TelaRinha", palco.tela(), "na Rinha a tecla não faz nada");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		palco.conferir(palco.esperarAte(60, () -> fora(palco).equals("cocorion") && corpo(palco)), "acabou: ele volta para o lado");
		palco.foto("rinha_1_voltou");
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).guardarNoPlantel(EquipeTreinador.de(p).equipe().get(1).id())));
		palco.conferir(palco.esperarAte(40, () -> fora(palco).isEmpty() && !corpo(palco)), "foi para o Plantel: não anda mais comigo");
	}

	// ---------------------------------------------------------------- sair e voltar, pela rede de verdade

	private void rede() {
		palco.comando("place feature minecraft:birch 0 -60 6");
		em(palco, 0.5, 1.5, new Vec3(0.5, -58.6, 6.5));
		palco.esperar(8);
		palco.conferirIgual("lenha cocorion", dica(palco), "a dica aparece também num servidor");
		pedirE(palco, "cocorion", "lenha");
		palco.conferir(palco.esperarAte(300, () -> toras() == 0), "e a árvore cai");
		acabar(palco, 200);
		final int havia = tem(palco, Items.BIRCH_LOG), fez = servicos("cocorion", Talento.LENHA);
		palco.fazerNoServidor(p -> {
			final Container c = new net.minecraft.world.SimpleContainer(1);
			c.setItem(0, new ItemStack(Items.EMERALD, 9));
			for (int i = 0; i < 36; i++)
				if (p.getInventory().getItem(i).isEmpty())
					p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
			p.level().addFreshEntity(new ItemEntity(p.level(), p.getX() + 2, p.getY(), p.getZ(), c.getItem(0)));
		});
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(10)).isEmpty())), "as esmeraldas estão no alforje");
		Rede.sair();
		palco.esperar(12);
		palco.conferirIgual(0, palco.servidor.computeOnServer(s -> {
			int n = 0;
			for (var e : s.overworld().getAllEntities())
				if (e instanceof br.galetocraft.entidade.GaloEntity)
					n++;
			return n;
		}), "saí: ele não fica no mundo sozinho");
		Rede.entrar();
		palco.conferir(palco.esperarAte(60, () -> fora(palco).equals("cocorion") && corpo(palco)), "voltei: ele volta comigo");
		palco.conferirIgual(havia + " " + fez, tem(palco, Items.BIRCH_LOG) + " " + servicos("cocorion", Talento.LENHA), "com a lenha e o que ele aprendeu");
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> br.galetocraft.client.trabalho.Ajuda.fora(mc.player) != null)), "e o quadradinho aparece de novo");
		palco.conferir(palco.noServidor(br.galetocraft.trabalho.companheiro.Alforje::abrir), "o alforje abre");
		palco.esperar(8);
		palco.conferirIgual(9, palco.noCliente(mc -> mc.player.containerMenu.slots.getFirst().getItem().getCount()), "com as nove esmeraldas");
		palco.foto("rede_1_alforje");
		palco.fazerNoCliente(mc -> mc.player.closeContainer());
		palco.esperar(3);
		palco.comando("gamerule immediate_respawn true");
		palco.comando("kill @p");
		palco.esperar(30);
		palco.conferirIgual("", fora(palco), "morri: ele voltou para o Bando");
		palco.comando("gamerule immediate_respawn false");
	}
}
