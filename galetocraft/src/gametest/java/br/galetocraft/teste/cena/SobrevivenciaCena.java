package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.client.NivelNaMira;
import br.galetocraft.client.tela.TelaEspecie;
import br.galetocraft.client.tela.TelaGaletario;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mato.AcessoMato;
import br.galetocraft.mato.Bravos;
import br.galetocraft.mato.Milho;
import br.galetocraft.mato.NinhoDoMatoBlock;
import br.galetocraft.registro.AbaDoMod;
import br.galetocraft.registro.AcessoAba;
import net.fabricmc.fabric.api.client.itemgroup.v1.FabricCreativeInventoryScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * O que a pessoa ganha e enfrenta fora da Rinha: a carne de quem perde, o bravo que bica, os ninhos, a roça de milho, os baús, a
 * aba do criativo e a página da espécie. GALETO_PARTE=bravo,ninho roda só algumas partes.
 */
public final class SobrevivenciaCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.stream(System.getenv().getOrDefault("GALETO_PARTE", "").split(",")).filter(s -> !s.isEmpty()).toList();
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		parte("carne", this::carne);
		parte("bravo", this::bravo);
		parte("calmo", this::calmo);
		parte("ninho", this::ninho);
		parte("roca", this::roca);
		parte("baus", this::baus);
		parte("aba", this::aba);
		parte("telas", this::telas);
		parte("companheiro", this::companheiro);
		palco.limpar();
	}

	private void parte(String nome, Runnable cenas) {
		if (!SO.isEmpty() && !SO.contains(nome))
			return;
		palco.limpar();
		Olhar.deDentro(palco);
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.setHealth(p.getMaxHealth());
			p.getFoodData().setFoodLevel(20);
		});
		cenas.run();
	}

	/** O que está no chão e na mochila, somado. */
	private Map<String, Integer> tudo() {
		return palco.noServidor(p -> {
			final Map<String, Integer> m = new TreeMap<>();
			for (int i = 0; i < p.getInventory().getContainerSize(); i++)
				somar(m, p.getInventory().getItem(i));
			p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40)).forEach(e -> somar(m, e.getItem()));
			return m;
		});
	}

	private static void somar(Map<String, Integer> m, ItemStack s) {
		if (!s.isEmpty())
			m.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath(), s.getCount(), Integer::sum);
	}

	/** Uma foto sem avisos nos cantos nem conversa velha embaixo. */
	private void foto(String nome) {
		palco.fazerNoCliente(mc -> {
			mc.getToastManager().clear();
			mc.gui.getChat().clearMessages(false);
		});
		palco.foto(nome);
	}

	private boolean meta(String id) {
		return palco.noServidor(p -> {
			final var m = p.level().getServer().getAdvancements().get(GaletocraftMod.id("trilha/" + id));
			return m != null && p.getAdvancements().getOrStartProgress(m).getCompletedCriteria().iterator().hasNext();
		});
	}

	private <T> T dele(UUID id, java.util.function.Function<GaloEntity, T> f) {
		return palco.noServidor(p -> f.apply(RinhaNoPalco.achar(p, id)));
	}

	// ---------------------------------------------------------------- a carne

	private void carne() {
		palco.bando("cocorrego:40");
		final int xp = palco.noServidor(p -> p.totalExperience);
		final UUID id = RinhaNoPalco.indomado(palco, "taturico:10", 0.5, 8.5);
		palco.conferir(RinhaNoPalco.vencer(palco, id), "venceu a Rinha no mato");
		palco.conferir(palco.noServidor(p -> {
			final var l = p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40));
			return l.stream().anyMatch(e -> e.getItem().is(Items.CHICKEN)) && l.stream().allMatch(e -> e.distanceTo(p) < 3.5);
		}), "a carne cai na frente de quem venceu, não lá longe");
		palco.comando("execute as @p at @s run tp @s ~ ~ ~ 0 38");
		palco.conferir(palco.esperarAte(80, () -> palco.noServidor(p -> {
			final var l = p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40));
			return !l.isEmpty() && l.stream().allMatch(e -> e.onGround() && e.distanceTo(p) < 4);
		})), "e pousa no chão, à vista (o que rolar até o pé já entra na mochila)");
		foto("1_despojos");
		final Map<String, Integer> t = tudo();
		palco.conferir(t.getOrDefault("chicken", 0) >= 1, "o vencido larga carne crua: " + t);
		palco.conferir(t.getOrDefault("feather", 0) >= 1, "e pena: " + t);
		palco.conferir(t.size() >= 3, "e o material da espécie: " + t);
		palco.conferir(palco.esperarAte(80, () -> palco.noServidor(p -> p.totalExperience) > xp), "a pessoa ganha XP de gente");
		palco.conferir(meta("despojos") && !meta("dez_despojos"), "a trilha marcou a primeira espécie");
		palco.fazerNoServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40), e -> e.getItem().is(Items.CHICKEN)).stream().findFirst()
				.ifPresent(e -> p.teleportTo(e.getX(), e.getY(), e.getZ())));
		palco.conferir(palco.esperarAte(60, () -> meta("carne")), "e, com a carne na mochila, a primeira meta");

		palco.semNinguem();
		palco.fazerNoServidor(p -> p.getInventory().clearContent());
		final UUID fogo = RinhaNoPalco.indomado(palco, "salambrasa:10", 0.5, 8.5);
		palco.conferir(RinhaNoPalco.vencer(palco, fogo), "venceu o de Fogo");
		palco.esperar(10);
		final Map<String, Integer> f = tudo();
		palco.conferir(f.getOrDefault("cooked_chicken", 0) >= 1 && !f.containsKey("chicken"), "o de Fogo larga carne assada: " + f);
	}

	// ---------------------------------------------------------------- o bravo

	private UUID bravo(String quem, double z) {
		final UUID id = RinhaNoPalco.indomado(palco, quem, 0.5, z);
		palco.fazerNoServidor(p -> RinhaNoPalco.achar(p, id).embravecer(true));
		return id;
	}

	private float vida() {
		return palco.noServidor(ServerPlayer::getHealth);
	}

	private void bravo() {
		palco.bando("cocorrego:20");
		palco.comando("difficulty normal");
		palco.comando("time set midnight");
		palco.esperar(130); // a trégua da Rinha da parte anterior
		final UUID id = bravo("taturico:10", 12.5);
		palco.comando("effect give @p night_vision 600 0 true");
		RinhaNoPalco.mirar(palco, id, 0);
		palco.conferir(palco.esperarAte(120, () -> dele(id, g -> g != null && g.distanceTo(g.level().getNearestPlayer(g, 40)) < 3)), "ele vem para cima");
		foto("2_bravo_perto");
		palco.conferir(palco.esperarAte(120, () -> vida() < 20), "e bica");
		foto("2_bravo_bicou");
		palco.esperar(2);
		final float tirou = 20 - vida();
		palco.conferir(tirou >= 1 && tirou <= Bravos.bicada(10) * 1.01, "a bicada do nível 10 tira " + tirou + " (até " + Bravos.bicada(10) + ")");
		RinhaNoPalco.mirar(palco, id, 0);
		final String nome = palco.noCliente(mc -> {
			for (var e : mc.level.entitiesForRendering())
				if (e.getUUID().equals(id) && e instanceof GaloEntity g)
					return NivelNaMira.rotulo(g).getString();
			return "";
		});
		palco.conferir(nome.contains("bravo") || nome.contains("angry"), "a mira avisa: " + nome);

		// na mão, com espada de ferro, até ele cansar
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD)));
		int golpes = 0;
		for (; golpes < 25 && dele(id, g -> g != null && g.bravo()); golpes++) {
			palco.fazerNoServidor(p -> {
				p.setHealth(20);
				final GaloEntity g = RinhaNoPalco.achar(p, id);
				p.teleportTo(g.getX(), g.getY(), g.getZ() - 2);
				p.attack(g);
			});
			palco.esperar(13);
			if (golpes == 1)
				foto("2_bravo_apanhando");
		}
		palco.conferir(golpes >= 3 && golpes <= 8, "cansou em " + golpes + " golpes de espada de ferro");
		final Map<String, Integer> t = tudo();
		palco.conferir(t.getOrDefault("chicken", 0) >= 1 && t.getOrDefault("feather", 0) >= 1, "largou carne e pena: " + t);
		palco.conferir(dele(id, g -> g == null || g.isAlive()), "e foi embora vivo");
		foto("2_bravo_foi");
		palco.conferir(meta("bravo"), "a trilha marcou o bravo");
		palco.semNinguem();

		// Rinha com ele: dá para desafiar, e ninguém bica no meio nem logo depois
		final UUID outro = bravo("taturico:8", 7.5);
		palco.conferir(RinhaNoPalco.vencer(palco, outro), "dá para desafiar o bravo e vencer");
		final UUID terceiro = bravo("axococo:8", 7.5);
		palco.fazerNoServidor(p -> p.setHealth(20));
		palco.esperar(60);
		palco.conferir(vida() == 20, "a trégua depois da Rinha vale para os outros");
		palco.conferir(palco.esperarAte(260, () -> vida() < 20), "e acaba");
		palco.conferir(dele(terceiro, GaloEntity::bravo), "o terceiro continua bravo");

		// três em cima: só dois avançam por vez
		palco.semNinguem();
		palco.fazerNoServidor(p -> p.setHealth(20));
		for (int i = 0; i < 4; i++)
			bravo("taturico:5", 6.5 + i * 1.5);
		final int[] mais = { 0 };
		for (int i = 0; i < 30; i++) {
			palco.esperar(5);
			mais[0] = Math.max(mais[0], palco.noServidor(p -> {
				p.setHealth(20);
				return (int) Palco.galetos(p).stream().filter(g -> g.getTarget() == p || g.distanceTo(p) < 2.6).count();
			}));
		}
		palco.log("em cima ao mesmo tempo: " + mais[0]);
		palco.conferir(mais[0] >= 1 && mais[0] <= AcessoMato.emCima() + 1, "no máximo " + AcessoMato.emCima() + " em cima: " + mais[0]);
		foto("2_bravos");

		// quem não tem galeto, o Pacífico, a regra e o dia
		palco.comando("gamerule galetocraft:bravos false");
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> Palco.galetos(p).stream().noneMatch(GaloEntity::bravo))), "a regra desligada amansa");
		palco.comando("gamerule galetocraft:bravos true");
		palco.semNinguem();
		final UUID deDia = bravo("taturico:5", 14.5);
		palco.comando("time set noon");
		palco.conferir(palco.esperarAte(60, () -> !dele(deDia, GaloEntity::bravo)), "o dia amansa");
		palco.comando("time set midnight");
		palco.comando("difficulty peaceful");
		palco.fazerNoServidor(p -> RinhaNoPalco.achar(p, deDia).embravecer(true));
		palco.conferir(palco.esperarAte(60, () -> !dele(deDia, GaloEntity::bravo)), "o Pacífico também");
		palco.comando("difficulty normal");
		palco.semNinguem();
		palco.bando();
		palco.fazerNoServidor(p -> p.setHealth(20));
		bravo("taturico:5", 6.5);
		palco.esperar(120);
		palco.conferir(vida() == 20, "quem ainda não tem galeto não leva bicada");
		palco.comando("effect clear @p");
	}

	/** O calmo leva o susto, perde uma pena (uma por dia) e não perde vida. */
	private void calmo() {
		palco.bando("cocorrego:20");
		final UUID id = RinhaNoPalco.indomado(palco, "taturico:10", 0.5, 3.5);
		for (int i = 0; i < 3; i++) {
			palco.fazerNoServidor(p -> {
				final GaloEntity g = RinhaNoPalco.achar(p, id);
				g.hurtServer((ServerLevel) p.level(), p.damageSources().playerAttack(p), 5);
			});
			palco.esperar(15);
		}
		final Map<String, Integer> t = tudo();
		palco.conferirIgual(Map.of("feather", 1), t, "três tapas, uma pena só");
		palco.conferir(dele(id, g -> g != null && g.getHealth() == g.getMaxHealth()), "e nenhuma vida a menos");
	}

	// ---------------------------------------------------------------- os ninhos

	private void ninho() {
		palco.bando("cocorrego:20");
		final BlockPos onde = new BlockPos(0, -60, 3), outro = new BlockPos(2, -60, 3);
		palco.fazerNoServidor(p -> {
			p.level().setBlockAndUpdate(onde, NinhoDoMatoBlock.BLOCO.defaultBlockState());
			p.level().setBlockAndUpdate(outro, NinhoDoMatoBlock.BLOCO.defaultBlockState().setValue(NinhoDoMatoBlock.CHEIO, false));
		});
		palco.comando("tp @p 1.5 -60 1.0 0 40");
		palco.esperar(10);
		foto("3_ninhos");
		palco.comando("tp @p 0.5 -60 1.2 0 35");
		palco.esperar(5);
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> !p.level().getBlockState(onde).getValue(NinhoDoMatoBlock.CHEIO))), "o clique esvazia o ninho");
		palco.esperar(3);
		foto("3_ninho_pego");
		final Map<String, Integer> t = tudo();
		palco.conferir(t.size() >= 2 && t.size() <= 4, "saíram as coisas do lugar: " + t);
		palco.conferir(meta("ninho") && meta("ninhos") && !meta("cinco_ninhos"), "a trilha marcou o ninho e o lugar dele");
		final int antes = t.values().stream().mapToInt(i -> i).sum();
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.esperar(10);
		palco.conferirIgual(antes, tudo().values().stream().mapToInt(i -> i).sum(), "vazio não dá mais nada");
		// quebrar o cheio também dá o que ele tem, e a palha
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40)).forEach(net.minecraft.world.entity.Entity::discard);
			p.level().setBlockAndUpdate(onde, NinhoDoMatoBlock.BLOCO.defaultBlockState());
			p.gameMode.destroyBlock(onde);
		});
		palco.esperar(5);
		palco.conferir(tudo().size() >= 2, "quebrado, cai o que tinha: " + tudo());
		// sem chão, some
		palco.fazerNoServidor(p -> p.level().destroyBlock(outro.below(), false));
		palco.esperar(3);
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(outro).isAir()), "sem chão, o ninho cai");
		palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(outro.below(), Blocks.GRASS_BLOCK.defaultBlockState()));
	}

	// ---------------------------------------------------------------- a roça

	private void roca() {
		palco.fazerNoServidor(p -> {
			for (int x = -4; x <= 3; x++) {
				p.level().setBlockAndUpdate(new BlockPos(x, -61, 5), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
				p.level().setBlockAndUpdate(new BlockPos(x, -60, 5), Milho.PE.getStateForAge(x + 4));
				p.level().setBlockAndUpdate(new BlockPos(x, -61, 7), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
				p.level().setBlockAndUpdate(new BlockPos(x, -60, 7), Milho.PE.getStateForAge(7));
			}
			p.level().setBlockAndUpdate(new BlockPos(0, -61, 3), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Milho.ESPIGA, 4));
		});
		palco.comando("tp @p 0.0 -59.5 1.0 0 12");
		palco.esperar(6);
		foto("4_roca");
		palco.comando("tp @p 0.5 -60 1.6 0 41");
		palco.esperar(5);
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		final BlockPos pe = new BlockPos(0, -60, 3);
		palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> p.level().getBlockState(pe).is(Milho.PE))), "planta-se a espiga em terra arada");
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_MEAL, 20)));
		for (int i = 0; i < 12 && palco.noServidor(p -> p.level().getBlockState(pe).getValue(CropBlock.AGE)) < 7; i++) {
			palco.contexto.getInput().pressKey(o -> o.keyUse);
			palco.esperar(6);
		}
		palco.conferirIgual(7, palco.noServidor(p -> p.level().getBlockState(pe).getValue(CropBlock.AGE)), "o farelo de osso faz crescer");
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			for (int x = -4; x <= 3; x++)
				p.gameMode.destroyBlock(new BlockPos(x, -60, 7));
		});
		palco.esperar(5);
		final int colheu = tudo().getOrDefault("milho", 0);
		palco.conferir(colheu >= 14 && colheu <= 32, "oito pés maduros deram " + colheu + " espigas");
		// as mãos de quem trabalha na roça: colhe, deixa replantado, e planta a espiga que carrega
		palco.fazerNoServidor(p -> {
			final BlockPos aqui = new BlockPos(0, -60, 7);
			final ServerLevel mundo = (ServerLevel) p.level();
			palco.conferir(br.galetocraft.trabalho.Roca.plantar(mundo, p, aqui, new ItemStack(Milho.ESPIGA)) && mundo.getBlockState(aqui).is(Milho.PE), "o galeto planta a espiga");
			palco.conferir(br.galetocraft.trabalho.Roca.cresce(mundo.getBlockState(aqui)) && !br.galetocraft.trabalho.Roca.madura(mundo, aqui), "e sabe que ainda vai crescer");
			mundo.setBlockAndUpdate(aqui, Milho.PE.getStateForAge(7));
			final List<ItemStack> deu = br.galetocraft.trabalho.Roca.colher(mundo, p, aqui, ItemStack.EMPTY, null);
			palco.conferir(deu != null && contar(deu, Milho.ESPIGA) >= 1, "colhe o pé maduro: " + deu);
			palco.conferirIgual(0, mundo.getBlockState(aqui).getValue(CropBlock.AGE), "e deixa replantado");
		});
		palco.fazerNoServidor(p -> {
			for (int x = -5; x <= 5; x++)
				for (int z = 2; z <= 8; z++) {
					p.level().setBlockAndUpdate(new BlockPos(x, -60, z), Blocks.AIR.defaultBlockState());
					p.level().setBlockAndUpdate(new BlockPos(x, -61, z), Blocks.GRASS_BLOCK.defaultBlockState());
				}
		});
	}

	// ---------------------------------------------------------------- os baús e o capim

	private static final int VEZES = 400;

	private void baus() {
		palco.fazerNoServidor(p -> {
			final ServerLevel mundo = (ServerLevel) p.level();
			for (var bau : AcessoMato.baus()) {
				int penas = 0;
				final var tabela = mundo.getServer().reloadableRegistries().getLootTable(bau);
				palco.conferir(tabela != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "o Minecraft tem o baú " + bau.identifier());
				for (int i = 0; i < VEZES; i++)
					for (ItemStack s : tabela.getRandomItems(new LootParams.Builder(mundo).withParameter(LootContextParams.ORIGIN, p.position()).create(LootContextParamSets.CHEST)))
						if (BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals(GaletocraftMod.MOD_ID))
							penas++;
				palco.log(bau.identifier() + ": " + penas + " coisas do mod em " + VEZES + " baús");
				palco.conferir(penas > 0, "o baú " + bau.identifier() + " tem coisa do mod");
			}
			int tinta = 0;
			final var vara = mundo.getServer().reloadableRegistries().getLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.FISHING);
			for (int i = 0; i < 1000; i++)
				tinta += contar(vara.getRandomItems(new LootParams.Builder(mundo).withParameter(LootContextParams.ORIGIN, p.position())
						.withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD)).create(LootContextParamSets.FISHING)), br.galetocraft.itens.ItemDeRinha.TINTA_DE_LULA.item());
			palco.conferir(tinta >= 60 && tinta <= 145, "a vara traz Tinta de Lula em 10 de cada 100: " + tinta + " em 1000");
			int milho = 0, comTesoura = 0;
			final BlockPos capim = new BlockPos(0, -60, 4);
			for (int i = 0; i < 2000; i++) {
				milho += contar(net.minecraft.world.level.block.Block.getDrops(Blocks.SHORT_GRASS.defaultBlockState(), mundo, capim, null, p, ItemStack.EMPTY), Milho.ESPIGA);
				comTesoura += contar(net.minecraft.world.level.block.Block.getDrops(Blocks.SHORT_GRASS.defaultBlockState(), mundo, capim, null, p, new ItemStack(Items.SHEARS)), Milho.ESPIGA);
			}
			palco.conferir(milho >= 60 && milho <= 145, "o capim dá milho em 5 de cada 100: " + milho + " em 2000");
			palco.conferirIgual(0, comTesoura, "com tesoura sai só o capim");
		});
	}

	private static int contar(List<ItemStack> l, Item qual) {
		return l.stream().filter(s -> s.is(qual)).mapToInt(ItemStack::getCount).sum();
	}

	// ---------------------------------------------------------------- a aba do criativo

	private void aba() {
		palco.comando("gamemode creative @p");
		palco.esperar(5);
		palco.fazerNoCliente(mc -> mc.setScreen(new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), mc.options.operatorItemsTab().get())));
		palco.esperar(5);
		foto("5_criativo");
		final int[] botao = palco.noCliente(mc -> {
			for (var f : mc.screen.children())
				if (f instanceof net.minecraft.client.gui.components.AbstractWidget w && w.getClass().getSimpleName().equals("BotaoDaAba"))
					return new int[] { w.getX() + w.getWidth() / 2, w.getY() + w.getHeight() / 2 };
			return new int[0];
		});
		palco.conferir(botao.length == 2, "o botão da Pena está na tela do criativo");
		if (botao.length == 2) {
			Ponteiro.mover(palco, botao[0], botao[1]);
			foto("5_botao");
			palco.contexto.getInput().pressMouse(0);
			palco.esperar(4);
		}
		palco.conferir(palco.noCliente(mc -> ((FabricCreativeInventoryScreen) mc.screen).getSelectedItemGroup() == AbaDoMod.aba()), "um clique abre a aba do mod");
		Ponteiro.mover(palco, 2, 2);
		foto("5_aba");
		// uma aba para cada assunto, cada uma com as coisas dela
		int quantos = 0;
		for (AbaDoMod a : AbaDoMod.values()) {
			palco.conferir(palco.noCliente(mc -> {
				final var tela = (FabricCreativeInventoryScreen) mc.screen;
				tela.setSelectedItemGroup(a.dela());
				return tela.getSelectedItemGroup() == a.dela();
			}), "a aba " + a.id + " abre");
			palco.esperar(3);
			foto("5_aba_" + a.id);
			final int nela = palco.noCliente(mc -> ((CreativeModeInventoryScreen) mc.screen).getMenu().items.size());
			palco.conferir(nela >= 8, "a aba " + a.id + " não está vazia: " + nela);
			quantos += nela;
			palco.conferirIgual(List.of(), palco.noCliente(mc -> ((CreativeModeInventoryScreen) mc.screen).getMenu().items.stream().filter(i -> {
				final var modelo = i.get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
				return modelo == null || mc.getModelManager().getItemModel(modelo) instanceof net.minecraft.client.renderer.item.MissingItemModel;
			}).map(i -> BuiltInRegistries.ITEM.getKey(i.getItem()).getPath()).toList()), "ninguém na aba " + a.id + " é um quadrado roxo");
		}
		palco.log("as abas têm " + quantos + " coisas");
		palco.conferir(quantos > 150, "as abas têm tudo: " + quantos);
		palco.conferirIgual(List.of(), AcessoAba.quemSumiu(), "a ordem da aba só fala de quem existe");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("gamemode survival @p");
	}

	// ---------------------------------------------------------------- a página da espécie e a trilha

	private void telas() {
		palco.bando("taturico:20", "salambrasa:20");
		palco.fazerNoServidor(p -> List.of("taturico", "salambrasa", "corveu", "vagalo")
				.forEach(e -> Descobertas.capturar(p, DadosGaletocraft.get().especie(e), Palco.galeto(e + ":10", p.getRandom()).individuo())));
		palco.esperar(5);
		for (String e : List.of("taturico", "salambrasa", "vagalo")) {
			palco.fazerNoCliente(mc -> mc.setScreen(new TelaEspecie(null, DadosGaletocraft.get().especie(e))));
			palco.esperar(4);
			Ponteiro.mover(palco, 2, 2);
			foto("6_" + e);
			for (String onde : List.of("despojos", "mora")) {
				final double[] t = palco.noCliente(mc -> ((TelaEspecie) mc.screen).testeToque(onde));
				palco.conferir(t != null, e + " mostra " + onde);
				if (t != null) {
					Ponteiro.mover(palco, t[0], t[1]);
					foto("6_" + e + "_" + onde);
				}
			}
		}
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario()));
		palco.esperar(4);
		foto("6_galetario");
		palco.fazerNoServidor(p -> {
			for (String m : List.of("ninho", "bravo", "carne", "milho", "nether"))
				p.level().getServer().getCommands().performPrefixedCommand(p.level().getServer().createCommandSourceStack(), "advancement grant @p only galetocraft:trilha/" + m);
		});
		palco.esperar(5);
		palco.fazerNoCliente(mc -> {
			final var tela = new AdvancementsScreen(mc.player.connection.getAdvancements());
			mc.setScreen(tela);
			mc.player.connection.getAdvancements().setSelectedTab(mc.player.connection.getAdvancements().get(GaletocraftMod.id("trilha/raiz")), true);
		});
		palco.esperar(6);
		foto("6_trilha");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	// ---------------------------------------------------------------- o companheiro que acha ninho

	private String aviso() {
		return palco.noCliente(mc -> {
			final var texto = ((br.galetocraft.teste.mixin.GuiAcesso) mc.gui).galetocraft$aviso();
			return texto == null ? "" : texto.getString();
		});
	}

	private void companheiro() {
		AjudaNoPalco.limpo(palco);
		palco.bando("cocorrego:20");
		palco.fazerNoServidor(p -> br.galetocraft.casa.ColoEMontaria.porAoLado(p, br.galetocraft.captura.EquipeTreinador.de(p).equipe().getFirst()));
		palco.esperar(20);
		palco.conferirIgual("cocorrego", AjudaNoPalco.fora(palco), "o companheiro está fora");
		palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(new BlockPos(6, -60, 10), NinhoDoMatoBlock.BLOCO.defaultBlockState()));
		palco.conferir(palco.esperarAte(300, () -> aviso().contains("ninho")), "ele avisa do ninho: " + aviso());
		palco.esperar(12);
		foto("7_ninho_por_perto");
	}
}
