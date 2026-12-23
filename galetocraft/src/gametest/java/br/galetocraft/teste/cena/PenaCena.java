package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.jogador.PenaQueVolta;
import br.galetocraft.registro.ModItens;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;

/** A Pena que renasce: o nível é do jogador, e quem a perdeu ganha outra ao acordar. */
public final class PenaCena implements CenaNoJogo {
	private static final BlockPos CABECEIRA = new BlockPos(3, -60, 4);
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.bando("taturico:12", "axococo:12");
		cama();
		palco.comando("gamerule advance_time true");
		receitaDaCama();
		mundoAntigo();
		noiteDormida();
		quemNaoGanha();
		direto();
		sumiuDali();
		morrer();
		criativo();
		palco.comando("gamerule advance_time false");
		palco.comando("gamerule keep_inventory false");
		palco.comando("gamemode survival @p");
		palco.esperar(10);
	}

	/** Feno ou tábuas põem a cama de palha no livro de receitas; três de cada fazem uma cama. */
	private void receitaDaCama() {
		final var chave = ResourceKey.create(Registries.RECIPE, GaletocraftMod.id("cama_de_palha"));
		for (String item : new String[]{"hay_block", "oak_planks"}) {
			palco.comando("clear @p");
			palco.comando("recipe take @p galetocraft:cama_de_palha");
			palco.comando("advancement revoke @p only galetocraft:recipes/decorations/cama_de_palha");
			palco.esperar(5);
			final boolean antes = palco.noServidor(p -> p.getRecipeBook().contains(chave));
			palco.comando("give @p minecraft:" + item);
			palco.esperar(5);
			palco.conferir(!antes && palco.noServidor(p -> p.getRecipeBook().contains(chave)), "quem tem " + item + " vê a cama de palha no livro de receitas");
		}
		palco.conferir(palco.noServidor(p -> {
			final List<ItemStack> grade = new ArrayList<>();
			for (int i = 0; i < 6; i++)
				grade.add(new ItemStack(i < 3 ? Items.HAY_BLOCK : Items.OAK_PLANKS));
			final CraftingInput mesa = CraftingInput.of(3, 2, grade);
			return p.level().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, mesa, p.level())
					.map(r -> r.value().assemble(mesa, p.level().registryAccess()).is(Items.WHITE_BED)).orElse(false);
		}), "três fenos e três tábuas fazem a cama");
		palco.comando("clear @p");
	}

	/** Penas 1, 3 e 5 de mundo antigo, duas juntas, e a Pena emprestada que não sobe o nível de mais ninguém. */
	private void mundoAntigo() {
		for (int nivel : new int[]{1, 3, 5}) {
			final int depois = palco.noServidor(p -> {
				p.setAttached(PenaDoJogador.TIPO, 0L);
				p.getInventory().clearContent();
				p.getInventory().setItem(8, antiga(nivel));
				PenaDoJogador.recolherTudo(p);
				return PenaDoJogador.nivel(p);
			});
			palco.conferirIgual(nivel, depois, "Pena antiga de nível " + nivel + ": o nível entra no jogador");
		}
		palco.conferir(palco.noServidor(p -> {
			p.setAttached(PenaDoJogador.TIPO, 0L);
			p.getInventory().clearContent();
			p.getEnderChestInventory().clearContent();
			p.getInventory().setItem(3, antiga(2));
			p.getInventory().setItem(40, antiga(4));
			p.getEnderChestInventory().setItem(0, antiga(3));
			PenaDoJogador.recolherTudo(p);
			final boolean zeradas = xp(p.getInventory().getItem(3)) == 0 && xp(p.getInventory().getItem(40)) == 0 && xp(p.getEnderChestInventory().getItem(0)) == 0;
			p.getEnderChestInventory().clearContent();
			return zeradas && PenaDoJogador.nivel(p) == 4;
		}), "várias Penas (mochila, outra mão, baú do Fim): vale a maior e todas zeram");

		final int[] niveis = palco.noServidor(p -> {
			final ItemStack emprestada = antiga(5);
			final ServerPlayer amigo = FakePlayer.get(p.level(), new GameProfile(UUID.randomUUID(), "Amigo"));
			PenaDoJogador.recolher(p, emprestada);
			PenaDoJogador.recolher(amigo, emprestada);
			return new int[]{PenaDoJogador.nivel(p), PenaDoJogador.nivel(amigo)};
		});
		palco.conferir(niveis[0] == 5 && niveis[1] == 1, "Pena 5 emprestada: quem usou primeiro ficou com " + niveis[0] + ", o amigo com " + niveis[1]);
	}

	/** O caminho inteiro: dorme de verdade, a noite passa, o primeiro do bando vem, canta e deixa a Pena. */
	private void noiteDormida() {
		semPena();
		palco.comando("time set 18000");
		palco.esperar(5);
		final long dia = palco.noServidor(p -> p.level().getDayTime() / 24000);
		palco.fazerNoServidor(p -> p.startSleepInBed(CABECEIRA));
		palco.conferir(palco.noServidor(Player::isSleeping), "deitou na cama");
		palco.conferir(palco.esperarAte(200, () -> !palco.noServidor(Player::isSleeping)), "acordou");
		final long[] hora = palco.noServidor(p -> new long[]{p.level().getDayTime() / 24000 - dia, p.level().getDayTime() % 24000});
		palco.conferir(hora[0] == 1 && hora[1] < 100, "a noite passou num mundo sem bichos (hora " + hora[1] + " do dia seguinte)");

		palco.conferir(palco.esperarAte(30, () -> visita() != null), "um galeto aparece");
		palco.conferir(palco.noServidor(p -> {
			final GaloEntity g = visita(p);
			return g.especie().equals(EquipeTreinador.de(p).equipe().get(0).especie()) && !g.shouldBeSaved() && !g.capturavel() && !g.desafiavel();
		}), "é a cópia do primeiro do bando");
		palco.fazerNoServidor(p -> p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, visita(p).position().add(0, 0.4, 0)));
		palco.esperar(20);
		palco.foto("canta");
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> chao(p) != null)), "larga a Pena no chão");
		palco.esperar(12);
		palco.foto("deixa");
		palco.conferir(palco.noServidor(p -> {
			final ItemEntity i = chao(p);
			final ServerPlayer amigo = FakePlayer.get(p.level(), new GameProfile(UUID.randomUUID(), "Curioso"));
			i.setNoPickUpDelay();
			i.playerTouch(amigo);
			return !i.isRemoved() && !amigo.getInventory().contains((ItemStack s) -> s.is(ModItens.PENA_CAPTURA));
		}), "só o dono pega");
		palco.fazerNoServidor(p -> p.teleportTo(chao(p).getX(), chao(p).getY(), chao(p).getZ()));
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(PenaQueVolta::temPena)), "o dono pega");
		palco.conferirIgual(5, palco.noServidor(PenaDoJogador::nivel), "no mesmo nível de antes");
		palco.conferir(palco.esperarAte(160, () -> visita() == null), "o galeto some");
		palco.conferirIgual(1, palco.noServidor(p -> penas(p) + (chao(p) == null ? 0 : 10)), "uma Pena só");
	}

	/** Quem levanta antes, quem tem Pena, quem a guardou no baú do Fim. */
	private void quemNaoGanha() {
		semPena();
		palco.comando("time set 18000");
		palco.esperar(5);
		palco.fazerNoServidor(p -> p.startSleepInBed(CABECEIRA));
		palco.esperar(40);
		palco.fazerNoServidor(p -> p.stopSleepInBed(false, true));
		palco.esperar(40);
		palco.conferir(visita() == null && palco.noServidor(p -> penas(p) == 0), "levantar antes não vale");

		palco.comando("give @p galetocraft:pena_captura");
		amanhecer();
		palco.esperar(40);
		palco.conferir(visita() == null && palco.noServidor(p -> penas(p) == 1), "quem tem Pena não ganha outra");

		semPena();
		palco.fazerNoServidor(p -> p.getEnderChestInventory().setItem(0, new ItemStack(ModItens.PENA_CAPTURA)));
		amanhecer();
		palco.esperar(40);
		palco.conferir(visita() == null && palco.noServidor(p -> penas(p) == 0), "a do baú do Fim conta");
		palco.fazerNoServidor(p -> p.getEnderChestInventory().clearContent());
	}

	/** Bando vazio e cama apertada: a Pena vai direto para a mochila. Pena na lava e Pena num baú comum: vem outra. */
	private void direto() {
		semPena();
		final EquipeTreinador eq = palco.noServidor(EquipeTreinador::de);
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, new EquipeTreinador(List.of(), List.of(), true, true)));
		amanhecer();
		palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> penas(p) == 1)) && visita() == null, "bando vazio: direto para a mochila");
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, eq));

		semPena();
		palco.comando("fill 2 -60 2 4 -58 5 minecraft:stone hollow");
		palco.comando("fill 2 -60 2 2 -58 5 minecraft:stone");
		cama();
		amanhecer();
		palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> penas(p) == 1)) && visita() == null, "cama apertada: direto para a mochila");
		palco.comando("fill 2 -60 2 4 -58 5 minecraft:air");
		palco.comando("kill @e[type=item]");
		cama();

		// Pena num baú comum: de manhã vem outra (as duas agem no nível do jogador)
		semPena();
		palco.comando("setblock 0 -60 6 minecraft:chest{Items:[{Slot:0b,id:\"galetocraft:pena_captura\",count:1}]}");
		palco.comando("setblock -3 -61 0 minecraft:lava");
		palco.fazerNoServidor(p -> {
			final ItemEntity i = new ItemEntity(p.level(), -2.5, -60, 0.5, new ItemStack(ModItens.PENA_CAPTURA), 0, 0, 0);
			p.level().addFreshEntity(i);
		});
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> chao(p) == null)), "a Pena jogada na lava queima");
		amanhecer();
		palco.conferir(palco.esperarAte(20, () -> visita() != null) && palco.esperarAte(80, () -> palco.noServidor(p -> chao(p) != null)), "Pena no baú ou na lava: de manhã vem outra");
		palco.comando("setblock -3 -61 0 minecraft:grass_block");
		palco.comando("setblock 0 -60 6 minecraft:air");
	}

	/** Com a Pena no chão, o dono vai para longe: ela vai atrás dele. */
	private void sumiuDali() {
		palco.comando("tp @p 40.5 -60 0.5");
		palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> penas(p) == 1)), "o dono foi embora: a Pena vai para a mochila");
		palco.conferir(palco.noServidor(p -> chao(p) == null) && visita() == null, "e não sobra nada na cama");

		// some antes de a Pena cair
		semPena();
		amanhecer();
		palco.esperarAte(20, () -> visita() != null);
		palco.comando("tp @p 40.5 -60 0.5");
		palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> penas(p) == 1)) && visita() == null, "foi embora antes de o galeto largar: idem");
	}

	/** O nível atravessa a morte; a Pena que ficou no chão não é problema de ninguém. */
	private void morrer() {
		for (boolean guarda : new boolean[]{true, false}) {
			semPena();
			palco.comando("gamerule keep_inventory " + guarda);
			palco.comando("give @p galetocraft:pena_captura");
			palco.comando("kill @p");
			palco.esperarAte(100, () -> palco.noCliente(mc -> mc.player != null && mc.player.isDeadOrDying()));
			palco.fazerNoCliente(mc -> {
				mc.player.respawn();
				mc.setScreen(null);
			});
			palco.esperarAte(200, () -> palco.noServidor(Player::isAlive) && palco.noCliente(mc -> mc.player != null && mc.player.isAlive()));
			palco.esperar(10);
			palco.conferirIgual(5, palco.noCliente(mc -> PenaDoJogador.nivel(mc.player)), "morreu " + (guarda ? "com" : "sem") + " keep_inventory: o nível fica");
			palco.comando("kill @e[type=item]");
			if (guarda) {
				palco.conferirIgual(1, palco.noServidor(PenaCena::penas), "com keep_inventory a Pena também fica");
				continue;
			}
			palco.conferirIgual(0, palco.noServidor(PenaCena::penas), "sem keep_inventory a Pena ficou para trás");
			amanhecer();
			palco.conferir(palco.esperarAte(120, () -> palco.noServidor(p -> chao(p) != null || penas(p) == 1)), "e de manhã vem outra");
			palco.esperarAte(200, () -> palco.noServidor(p -> penas(p) == 1));
		}
	}

	private void criativo() {
		palco.comando("gamemode creative @p");
		semPena();
		amanhecer();
		palco.conferir(palco.esperarAte(120, () -> palco.noServidor(p -> chao(p) != null)), "no criativo também");
		// mochila cheia: o criativo engoliria o item
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < 36; i++)
				p.getInventory().setItem(i, new ItemStack(Blocks.HAY_BLOCK));
		});
		palco.comando("tp @p 40.5 -60 0.5");
		palco.esperar(3);
		palco.conferir(palco.noServidor(p -> penas(p) == 0 && chao(p) != null && chao(p).distanceTo(p) < 5), "mochila cheia: cai aos pés do dono");
		palco.comando("clear @p");
		palco.comando("kill @e[type=item]");
	}

	// ---- ajudas ----

	private void cama() {
		palco.comando("setblock 3 -60 4 minecraft:white_bed[part=head,facing=south] strict");
		palco.comando("setblock 3 -60 3 minecraft:white_bed[part=foot,facing=south] strict");
	}

	private void semPena() {
		palco.comando("clear @p");
		palco.comando("kill @e[type=item]");
		palco.comando("kill @e[type=!player,type=!item]");
		palco.comando("tp @p 1.5 -60 3.5 0 0");
		// a visita de antes, se ainda havia, acaba sozinha
		palco.esperar(10);
		palco.fazerNoServidor(p -> {
			if (PenaQueVolta.temPena(p))
				p.getInventory().clearContent();
		});
	}

	/** Atalho da noite: deita, o relógio pula para a manhã e o jogo acorda o jogador. */
	private void amanhecer() {
		palco.comando("time set 18000");
		palco.esperar(3);
		final String problema = palco.noServidor(p -> {
			final var deitou = p.startSleepInBed(CABECEIRA);
			final long agora = p.level().getDayTime() + 24000;
			p.level().setDayTime(agora - agora % 24000);
			p.stopSleepInBed(false, false);
			return deitou.left().map(Object::toString).orElse("");
		});
		if (!problema.isEmpty())
			palco.conferir(false, "deitar na cama: " + problema);
	}

	private static ItemStack antiga(int nivel) {
		final ItemStack pena = new ItemStack(ModItens.PENA_CAPTURA);
		pena.set(ModItens.PENA_XP, (long) DadosGaletocraft.get().xpTotalPena(nivel));
		return pena;
	}

	private static long xp(ItemStack pena) {
		return pena.getOrDefault(ModItens.PENA_XP, 0L);
	}

	private static int penas(ServerPlayer p) {
		int n = 0;
		for (ItemStack i : p.getInventory())
			if (i.is(ModItens.PENA_CAPTURA))
				n += i.getCount();
		return n;
	}

	private static ItemEntity chao(ServerPlayer p) {
		return p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(64), i -> i.getItem().is(ModItens.PENA_CAPTURA)).stream().findFirst().orElse(null);
	}

	private static GaloEntity visita(ServerPlayer p) {
		return Palco.galetos(p).stream().filter(g -> g.papel() == Papel.COMPANHIA).findFirst().orElse(null);
	}

	private GaloEntity visita() {
		return palco.noServidor(PenaCena::visita);
	}
}
