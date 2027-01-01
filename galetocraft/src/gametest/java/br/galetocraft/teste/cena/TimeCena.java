package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.Caixas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Escolhido;
import br.galetocraft.captura.OrganizarBando;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.tela.TelaGaleto;
import br.galetocraft.client.tela.TelaRenomear;
import br.galetocraft.client.tela.TimeNaTela;
import br.galetocraft.cura.CuradorBlock;
import br.galetocraft.cura.Saude;
import br.galetocraft.guia.Guia;
import br.galetocraft.guia.Passo;
import br.galetocraft.registro.CaixaBlock;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * O time à vista e a base: os cinco embaixo do mapinha e ao lado da mochila, o nome que a pessoa dá, o Vigor que fica de uma luta para a
 * outra, o Curador e a Caixa de Galetos, feitos na mesa de trabalho e usados com um clique.
 */
public final class TimeCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		receitas();
		naTela();
		naMochila();
		arrastar();
		nome();
		vigor();
		curador();
		caixa();
		palco.comando("fill -3 -60 -3 3 -58 5 minecraft:air"); // o Curador e a Caixa ficariam no caminho da cena seguinte
		palco.limpar();
	}

	private void grande(String nome) {
		Ponteiro.telaGrande(palco, () -> {
			palco.esperar(5);
			palco.foto(nome + "_grande");
		});
	}

	private Guardado um(int i) {
		return palco.noServidor(p -> EquipeTreinador.de(p).equipe().get(i));
	}

	private int vigorDe(UUID id) {
		return palco.noServidor(p -> Saude.agora(p, id));
	}

	// ---------------------------------------------------------------- receitas

	private void receitas() {
		final var g = br.galetocraft.registro.ModItens.GRAOS;
		final var t = Items.CHERRY_PLANKS;
		palco.conferirIgual("galetocraft:curador", feito(g, g, g, t, Items.IRON_INGOT, t, t, t, t), "o Curador sai da mesa de trabalho");
		palco.conferirIgual("galetocraft:caixa", feito(t, t, t, t, Items.CHEST, t, t, Items.IRON_INGOT, t), "e a Caixa também, com qualquer tábua");
	}

	private String feito(net.minecraft.world.item.Item... nove) {
		return palco.noServidor(p -> {
			final CraftingInput mesa = CraftingInput.of(3, 3, Arrays.stream(nove).map(ItemStack::new).toList());
			return p.level().recipeAccess().getRecipeFor(RecipeType.CRAFTING, mesa, p.level())
					.map(r -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(r.value().assemble(mesa, p.level().registryAccess()).getItem()).toString()).orElse("nada");
		});
	}

	// ---------------------------------------------------------------- na tela do jogo

	private int[] lugar() {
		return palco.noCliente(mc -> TimeNaTela.testeLugar());
	}

	private void cabe(String quando) {
		final int[] c = lugar(), t = palco.noCliente(mc -> new int[] { mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight() });
		palco.conferir(c != null && c[0] >= 0 && c[1] >= 0 && c[0] + c[2] < t[0] / 2 - 91 && c[1] + c[3] <= t[1] - 38, "o time cabe na tela (" + quando + "): " + Arrays.toString(c) + " em " + Arrays.toString(t));
	}

	private void naTela() {
		palco.bando("cinerim:12", "taturico:9", "axococo:18");
		palco.fazerNoServidor(p -> {
			final List<Guardado> t = EquipeTreinador.de(p).equipe();
			t.get(1).individuo().ganharXp(40);
			Saude.testeFerir(p, t.get(1).id(), 45);
			Saude.testeFerir(p, t.get(2).id(), 5);
			EquipeTreinador.gravar(p, EquipeTreinador.de(p).copia());
		});
		palco.esperar(10);
		cabe("três");
		palco.foto("1_tres");
		palco.bando("cinerim:12", "taturico:9", "axococo:18", "quetzalcoco:50", "cocorrego:31");
		palco.fazerNoServidor(p -> {
			final List<Guardado> t = EquipeTreinador.de(p).equipe();
			Saude.testeFerir(p, t.get(1).id(), 45);
			Saude.testeFerir(p, t.get(3).id(), 5);
			p.addEffect(new MobEffectInstance(MobEffects.SPEED, 200));
		});
		palco.esperar(10);
		cabe("cinco");
		palco.foto("1_cinco");
		grande("1_cinco");
		palco.fazerNoServidor(p -> p.removeAllEffects());
		palco.fazerNoCliente(mc -> Opcoes.mapinhaCanto(Opcoes.Canto.CIMA_DIREITA));
		palco.esperar(5);
		cabe("mapinha na direita");
		palco.foto("1_mapinha_na_direita");
		palco.fazerNoCliente(mc -> Opcoes.mapinhaCanto(Opcoes.Canto.CIMA_ESQUERDA));
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new br.galetocraft.rinha.RedeRinha.Lancar()));
		palco.esperar(40);
		palco.foto("1_um_solto");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new br.galetocraft.rinha.RedeRinha.Lancar()));
		palco.fazerNoCliente(mc -> Opcoes.time(false));
		palco.esperar(4);
		palco.conferir(lugar() == null, "a opção esconde o time");
		palco.fazerNoCliente(mc -> Opcoes.time(true));
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.esperar(4);
		palco.conferir(lugar() == null, "com F1 ele some");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.esperar(4);
		palco.conferir(lugar() != null, "e volta");
	}

	// ---------------------------------------------------------------- arrastar no Bando (G)

	private String ordem() {
		return palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().map(Guardado::especie).collect(java.util.stream.Collectors.joining(" ")));
	}

	private double[] noBando(int i) {
		return palco.noCliente(mc -> mc.screen instanceof br.galetocraft.client.tela.TelaEquipe t ? t.testeToque("galeto" + i) : null);
	}

	private void arrastar() {
		palco.bando("cinerim:12", "taturico:9", "axococo:18", "quetzalcoco:50");
		palco.fazerNoCliente(mc -> mc.setScreen(new br.galetocraft.client.tela.TelaEquipe()));
		palco.esperar(4);
		palco.conferirIgual("cinerim taturico axococo quetzalcoco", ordem(), "o time na ordem de antes");
		final double[] de = noBando(0), ate = noBando(2);
		final UUID escolhido = palco.noServidor(p -> EquipeTreinador.de(p).equipe().get(0).id());
		Ponteiro.mover(palco, de);
		palco.contexto.getInput().holdMouse(0);
		palco.esperar(1);
		for (int i = 1; i <= 6; i++)
			Ponteiro.mover(palco, de[0] + 1, de[1] + (ate[1] - de[1]) * i / 6);
		palco.foto("arrastando");
		palco.contexto.getInput().releaseMouse(0);
		palco.esperar(6);
		palco.conferirIgual("axococo taturico cinerim quetzalcoco", ordem(), "arrastar o primeiro até o terceiro troca os dois de lugar");
		palco.conferir(palco.noCliente(mc -> br.galetocraft.client.tela.Escolhendo.de(mc.player).id()).equals(escolhido), "e o escolhido continua sendo o mesmo galeto");
		palco.foto("arrastou");
		// soltar no mesmo lugar, ou depois do último, não estraga nada
		Ponteiro.mover(palco, noBando(1));
		palco.contexto.getInput().holdMouse(0);
		palco.esperar(1);
		Ponteiro.mover(palco, de[0], de[1] + 400);
		Ponteiro.mover(palco, noBando(1));
		palco.contexto.getInput().releaseMouse(0);
		palco.esperar(6);
		palco.conferirIgual("axococo taturico cinerim quetzalcoco", ordem(), "voltar com ele para o lugar dele não muda nada");
		Ponteiro.mover(palco, noBando(1));
		palco.contexto.getInput().holdMouse(0);
		palco.esperar(1);
		Ponteiro.mover(palco, de[0], de[1] + 400);
		palco.contexto.getInput().releaseMouse(0);
		palco.esperar(6);
		palco.conferirIgual("axococo quetzalcoco cinerim taturico", ordem(), "solto lá embaixo, ele vai para o fim do time");
		// o teclado de mentira das provas não avisa a tela de que o Shift está apertado; o de verdade avisa assim
		palco.fazerNoCliente(mc -> mc.screen.keyPressed(new net.minecraft.client.input.KeyEvent(InputConstants.KEY_UP, 0, org.lwjgl.glfw.GLFW.GLFW_MOD_SHIFT)));
		palco.esperar(6);
		palco.conferirIgual("axococo quetzalcoco taturico cinerim", ordem(), "Shift e a seta levam o escolhido uma vaga para cima");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoServidor(p -> Escolhido.escolher(p, EquipeTreinador.de(p).equipe().getFirst().id()));
		palco.esperar(2);
	}

	// ---------------------------------------------------------------- na mochila (E)

	/** O meio da vaga {@code i} do time ao lado da mochila, ou null se ela não está ali. */
	private double[] vaga(int i) {
		return palco.noCliente(mc -> {
			final List<AbstractWidget> v = mc.screen == null ? List.of() : net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(mc.screen).stream()
					.filter(w -> w.getClass().getName().contains("TimeNaMochila") && w.visible).toList();
			return i < v.size() ? new double[] { v.get(i).getX() + v.get(i).getWidth() / 2.0, v.get(i).getY() + v.get(i).getHeight() / 2.0 } : null;
		});
	}

	private int janela() {
		return palco.noCliente(mc -> ((br.galetocraft.client.mixin.JanelaAcesso) mc.screen).galetocraft$esquerda());
	}

	private void naMochila() {
		palco.contexto.getInput().pressKey(mc -> mc.keyInventory);
		palco.esperar(5);
		palco.conferirIgual("InventoryScreen", palco.tela(), "E abre a mochila");
		palco.foto("2_mochila");
		grande("2_mochila");
		palco.conferir(vaga(4) != null && vaga(4)[0] < janela(), "os cinco estão ao lado dela");
		Ponteiro.mover(palco, vaga(1));
		palco.esperar(4);
		palco.foto("2_mochila_dica");
		final UUID segundo = um(1).id();
		palco.contexto.getInput().pressMouse(1);
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> Escolhido.de(p).id()).equals(segundo)), "o botão direito escolhe o segundo");
		palco.conferir(!um(0).id().equals(segundo), "e ninguém muda de lugar");
		palco.conferirIgual("InventoryScreen", palco.tela(), "sem sair da mochila");
		Ponteiro.clicar(palco, vaga(0));
		palco.esperar(3);
		palco.conferirIgual("TelaEquipe", palco.tela(), "clicar abre o Bando");
		palco.conferirIgual(um(0).id(), palco.noServidor(p -> Escolhido.de(p).id()), "já nele");
		palco.foto("2_ficha");
		palco.contexto.getInput().pressKey(InputConstants.KEY_ESCAPE);
		palco.esperar(3);
		palco.conferirIgual("InventoryScreen", palco.tela(), "e o Esc volta à mochila");
		// o livro de receitas empurra a janela: o time encolhe para as caras, sem ficar embaixo dele
		palco.fazerNoCliente(mc -> net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(mc.screen).stream().filter(w -> w instanceof net.minecraft.client.gui.components.ImageButton)
				.findFirst().ifPresent(w -> ((net.minecraft.client.gui.components.ImageButton) w).onPress(new net.minecraft.client.input.MouseButtonEvent(0, 0, new net.minecraft.client.input.MouseButtonInfo(0, 0)))));
		palco.esperar(5);
		palco.foto("2_mochila_com_receitas");
		grande("2_mochila_com_receitas");
		palco.fazerNoCliente(mc -> net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(mc.screen).stream().filter(w -> w instanceof net.minecraft.client.gui.components.ImageButton)
				.findFirst().ifPresent(w -> ((net.minecraft.client.gui.components.ImageButton) w).onPress(new net.minecraft.client.input.MouseButtonEvent(0, 0, new net.minecraft.client.input.MouseButtonInfo(0, 0)))));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("gamemode creative @p");
		palco.esperar(5);
		palco.contexto.getInput().pressKey(mc -> mc.keyInventory);
		palco.esperar(5);
		palco.foto("2_criativo");
		palco.conferir(vaga(4) != null, "no criativo o time também está lá: " + palco.tela());
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("gamemode survival @p");
	}

	// ---------------------------------------------------------------- o nome

	private void nome() {
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaleto(null, EquipeTreinador.de(mc.player).equipe().getFirst())));
		palco.esperar(4);
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaGaleto) mc.screen).testeToque("nome")));
		palco.esperar(3);
		palco.conferirIgual("TelaRenomear", palco.tela(), "clicar no nome abre a tela de dar nome");
		palco.foto("3_renomear");
		grande("3_renomear");
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaRenomear) mc.screen).testeToque("sortear")));
		palco.esperar(2);
		palco.conferir(!palco.noCliente(mc -> ((TelaRenomear) mc.screen).testeCaixa().getValue()).isBlank(), "o dado sorteia um nome: " + palco.noCliente(mc -> ((TelaRenomear) mc.screen).testeCaixa().getValue()));
		palco.fazerNoCliente(mc -> ((TelaRenomear) mc.screen).testeCaixa().setValue(""));
		palco.contexto.getInput().typeChars("Pé de Vento");
		palco.contexto.getInput().pressKey(InputConstants.KEY_RETURN);
		palco.conferir(palco.esperarAte(40, () -> um(0).memoria().nomeProprio().equals("Pé de Vento")), "Enter grava o nome: " + um(0).memoria().apelido());
		palco.esperar(3);
		palco.conferirIgual("TelaGaleto", palco.tela(), "e volta à ficha");
		palco.conferirIgual("Pé de Vento", palco.noCliente(mc -> ((TelaGaleto) mc.screen).testeNome()), "que já mostra o nome novo");
		palco.foto("3_ficha_com_nome");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(4);
		palco.foto("3_time_com_nome");
		palco.conferirIgual("Pé de Vento", palco.noServidor(p -> Apelidos.chamado(EquipeTreinador.de(p).equipe().getFirst())), "é por ele que o jogo o chama");
		// solto no mundo, a plaquinha tem o nome dele, e muda com ele
		palco.comando("tp @p 0.5 -60 0.5 0 20");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new br.galetocraft.rinha.RedeRinha.Lancar()));
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> br.galetocraft.casa.ColoEMontaria.corpo(p) != null)), "o R o solta");
		palco.conferirIgual("Pé de Vento", palco.noServidor(p -> String.valueOf(br.galetocraft.casa.ColoEMontaria.corpo(p).getName().getString())), "solto, ele tem o nome em cima da cabeça");
		palco.conferir(palco.noServidor(p -> br.galetocraft.casa.ColoEMontaria.corpo(p).isCustomNameVisible()), "sempre à vista, e não só na mira");
		palco.esperar(25);
		palco.fazerNoServidor(p -> p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, br.galetocraft.casa.ColoEMontaria.corpo(p).getEyePosition()));
		palco.esperar(4);
		palco.foto("3_solto_com_nome");
		palco.fazerNoServidor(p -> br.galetocraft.captura.Renomear.renomear(p, EquipeTreinador.de(p).equipe().getFirst().id(), "Trovoada"));
		palco.conferirIgual("Trovoada", palco.noServidor(p -> br.galetocraft.casa.ColoEMontaria.corpo(p).getName().getString()), "mudou o nome, mudou a plaquinha");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new br.galetocraft.rinha.RedeRinha.Lancar()));
		palco.esperar(10);
	}

	// ---------------------------------------------------------------- o Vigor entre as lutas

	private void vigor() {
		palco.bando("taturico:20", "cocorrego:20");
		palco.fazerNoServidor(Saude::curar);
		final UUID a = um(0).id(), b = um(1).id();
		palco.conferir(LutaDeTeste.contraIndomado(palco, "cocorrego:8"), "uma luta do mato");
		LutaDeTeste.suaVez(palco);
		LutaDeTeste.acelerar(palco, true);
		palco.fazerNoServidor(p -> AcessoRinha.deixar(p, 40, 100, null));
		LutaDeTeste.ateOFim(palco, true);
		palco.esperarAte(200, () -> "nenhuma".equals(palco.tela()));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(10);
		palco.conferir(vigorDe(a) < 60, "quem lutou sai com o Vigor que sobrou: " + vigorDe(a) + "%");
		palco.conferirIgual(100, vigorDe(b), "quem não lutou está inteiro");
		palco.foto("4_depois_da_luta");

		// ninguém aguenta: a Rinha não abre, e o recado diz o que fazer
		palco.semNinguem();
		palco.fazerNoServidor(p -> List.of(a, b).forEach(id -> Saude.testeFerir(p, id, 3)));
		palco.comando("tp @p 0.5 -60 -4 0 10");
		palco.comando("summon galetocraft:taturico 0.5 -60 4 {Rotation:[180f,0f],NoAI:1b}");
		palco.esperar(10);
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new br.galetocraft.rinha.RedeRinha.Lancar()));
		palco.esperar(10);
		palco.conferir(!palco.noServidor(GerenciadorRinhas::emRinha), "com todos dormindo a Rinha não abre");
		palco.foto("4_todos_dormem");
		palco.semNinguem();

		// o tempo cura sozinho
		palco.fazerNoServidor(p -> Saude.testeFerir(p, a, 50));
		final int antes = vigorDe(a);
		palco.esperar(125);
		palco.conferirIgual(antes + 2, vigorDe(a), "o tempo cura: 2% em seis segundos");
	}

	// ---------------------------------------------------------------- o Curador

	private void curador() {
		palco.limpar();
		final BlockPos onde = palco.noServidor(p -> p.blockPosition().south(2));
		palco.fazerNoServidor(p -> {
			Guia.testePassos(p, List.of(Passo.ESCOLHER, Passo.LUTAR, Passo.SOLTAR, Passo.CAPTURAR, Passo.TROCAR));
			p.getInventory().clearContent();
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CuradorBlock.CURADOR));
			EquipeTreinador.de(p).equipe().forEach(g -> Saude.testeFerir(p, g.id(), 10));
		});
		palco.esperar(5);
		clicar(onde.below(), Direction.UP);
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(onde).is(CuradorBlock.CURADOR)), "o Curador vai para o chão");
		palco.comando("tp @p 0.5 -60 0.5 0 30");
		palco.esperar(5);
		palco.foto("5_curador");
		clicar(onde, Direction.NORTH);
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().allMatch(g -> Saude.agora(p, g.id()) == 100)), "um clique cura o time inteiro");
		palco.esperar(8);
		palco.foto("5_curando");
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> p.level().getBlockState(onde).getValue(CuradorBlock.ACESOS) == 5)), "os cinco ovinhos acendem");
		palco.foto("5_curado");
		grande("5_curado");
		palco.conferir(palco.noServidor(p -> Guia.de(p).fez(Passo.CURAR)), "e o guia conta o passo");
		palco.conferir(palco.esperarAte(120, () -> palco.noServidor(p -> p.level().getBlockState(onde).getValue(CuradorBlock.ACESOS) == 0)), "depois eles apagam");
		cai(onde, "galetocraft:curador");
	}

	private void clicar(BlockPos onde, Direction lado) {
		palco.fazerNoServidor(p -> p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(onde).add(lado.getStepX() * 0.5, lado.getStepY() * 0.5, lado.getStepZ() * 0.5), lado, onde, false)));
		palco.esperar(3);
	}

	/** Quebrado, o bloco devolve o item, uma vez só. */
	private void cai(BlockPos onde, String item) {
		final long quantos = palco.noServidor(p -> {
			final var mundo = p.level();
			return Block.getDrops(mundo.getBlockState(onde), mundo, onde, null).stream()
					.filter(i -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i.getItem()).toString().equals(item)).mapToInt(ItemStack::getCount).sum();
		}).longValue();
		palco.conferirIgual(1L, quantos, "quebrado, cai um " + item);
	}

	// ---------------------------------------------------------------- a Caixa

	private void caixa() {
		palco.limpar();
		palco.comando("fill -3 -60 -3 3 -58 5 minecraft:air");
		final BlockPos onde = palco.noServidor(p -> p.blockPosition().south(2));
		palco.bando("cinerim:12", "taturico:9");
		palco.fazerNoServidor(p -> {
			final EquipeTreinador eq = EquipeTreinador.de(p);
			EquipeTreinador.gravar(p, new EquipeTreinador(eq.equipe(), List.of(Palco.galeto("axococo:7", p.getRandom()), Palco.galeto("vagalo:15", p.getRandom())), true, true));
			Saude.testeFerir(p, eq.equipe().get(1).id(), 30);
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CaixaBlock.CAIXA));
		});
		final UUID meu = um(1).id(), dela = palco.noServidor(p -> EquipeTreinador.de(p).reservas().getFirst().id());
		// longe de qualquer Caixa, nada entra nem sai dela
		for (CustomPacketPayload pedido : new CustomPacketPayload[] { new OrganizarBando.Pedido("levar", dela, dela), new OrganizarBando.Pedido("guardar", meu, meu),
				new OrganizarBando.Pedido("trocar", meu, dela), new Caixas.Pedido(meu, 7) })
			palco.fazerNoCliente(mc -> ClientPlayNetworking.send(pedido));
		palco.esperar(8);
		palco.conferirIgual(List.of(2, 2), palco.noServidor(p -> List.of(EquipeTreinador.de(p).equipe().size(), EquipeTreinador.de(p).reservas().size())), "sem a Caixa por perto, ninguém entra nem sai dela");
		palco.conferirIgual(meu, um(1).id(), "nem troca");
		palco.foto("6_sem_caixa");

		clicar(onde.below(), Direction.UP);
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(onde).is(CaixaBlock.CAIXA) && p.level().getBlockState(onde.above()).is(CaixaBlock.CAIXA)), "a Caixa vai para o chão, com dois andares");
		palco.esperar(3);
		palco.foto("6_caixa");
		grande("6_caixa");
		clicar(onde.above(), Direction.NORTH);
		palco.conferir(palco.esperarAte(20, () -> "TelaCaixa".equals(palco.tela())), "tocar nela, em qualquer andar, abre a tela: " + palco.tela());
		palco.esperar(4);
		palco.foto("6_tela");
		grande("6_tela");
		palco.conferir(palco.noServidor(p -> Guia.de(p).fez(Passo.GUARDAR)), "o guia conta o passo");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Caixas.Pedido(meu, 47)));
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> EquipeTreinador.de(p).equipe().size() == 1 && EquipeTreinador.de(p).achar(meu).memoria().vaga() == 47)), "agora ele entra, no lugar pedido");
		palco.conferirIgual(100, vigorDe(meu), "e quem vai para a Caixa descansa");
		// foi embora sem fechar: já não vale
		palco.comando("tp @p 30.5 -60 0.5");
		palco.esperar(5);
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new OrganizarBando.Pedido("levar", meu, meu)));
		palco.esperar(8);
		palco.conferirIgual(1, palco.noServidor(p -> EquipeTreinador.de(p).equipe().size()), "longe dela, não sai mais ninguém");
		palco.fazerNoCliente(mc -> mc.setScreen((Screen) null));
		palco.comando("tp @p 0.5 -60 0.5 0 20");
		palco.esperar(5);
		cai(onde, "galetocraft:caixa");
	}
}
