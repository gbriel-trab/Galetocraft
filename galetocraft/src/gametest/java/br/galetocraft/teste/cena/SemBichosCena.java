package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.mojang.brigadier.exceptions.CommandSyntaxException;

import br.galetocraft.mundo.SemBichos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** Nenhum bicho do Minecraft entra no mundo por porta nenhuma; galetos, suporte de armadura e barco continuam. */
public final class SemBichosCena implements CenaNoJogo {
	@Override
	public void rodar(Palco palco) {
		palco.conferir(palco.noServidor(p -> SemBichos.bicho(EntityType.COW) && SemBichos.bicho(EntityType.VILLAGER)
				&& SemBichos.bicho(EntityType.ENDER_DRAGON) && SemBichos.bicho(EntityType.IRON_GOLEM)), "vaca, aldeão, dragão e golem são bichos");
		palco.conferir(palco.noServidor(p -> !SemBichos.bicho(EntityType.PLAYER) && !SemBichos.bicho(EntityType.ARMOR_STAND)
				&& !SemBichos.bicho(EntityType.OAK_BOAT) && !SemBichos.bicho(BuiltInRegistries.ENTITY_TYPE.getValue(
						Identifier.parse("galetocraft:taturico")))), "jogador, suporte, barco e galeto não são");

		// pela criação normal, por fora (new) e pelo comando
		palco.conferir(palco.noServidor(p -> EntityType.PIG.create(p.level(), EntitySpawnReason.COMMAND) == null), "criar um porco devolve nada");
		palco.conferir(palco.noServidor(p -> !p.level().addFreshEntity(new Zombie(p.level()))), "um zumbi criado por fora não entra");
		Relogio.semGaletos(palco); // os da cena anterior não entram na conta
		palco.comando("summon minecraft:chicken 0 -60 5");
		palco.comando("summon minecraft:armor_stand 2 -60 5");
		palco.comando("summon minecraft:oak_boat -2 -60 5 {Passengers:[{id:\"minecraft:villager\"}]}");
		palco.comando("summon galetocraft:taturico 0 -60 6");
		// sem a regra da luz, o gerador do Minecraft puro soltaria o zumbi mesmo de dia
		palco.comando("setblock 4 -60 5 minecraft:spawner{SpawnData:{entity:{id:\"minecraft:zombie\"},custom_spawn_rules:{}},Delay:5}");
		palco.esperar(40);
		// quem tenta e desiste sorteia uma espera nova, de 200 a 800; quem nem tenta fica no zero
		palco.conferir(palco.noServidor(p -> p.level().getBlockEntity(new BlockPos(4, -60, 5)).saveWithoutMetadata(p.registryAccess()).getShortOr("Delay", (short) 0) > 40),
				"o gerador tentou soltar um zumbi");
		palco.conferirIgual(List.of(), bichos(palco), "bichos no mundo depois dos comandos e do gerador");
		palco.conferirIgual(1, palco.noServidor(p -> Palco.galetos(p).size()), "galetos no mundo");
		palco.conferirIgual(1, palco.noServidor(p -> p.level().getEntitiesOfClass(Boat.class, p.getBoundingBox().inflate(20)).size()), "barco no mundo");
		palco.foto("mundo");

		// mundo de antes: o burro some, mas o que ele carregava fica no chão; o zumbi só devolve o que apanhou
		palco.fazerNoServidor(p -> {
			antigo(p, "{id:'minecraft:donkey',Pos:[6.5d,-60d,6.5d],Tame:1b,Owner:[I;1,2,3,4],ChestedHorse:1b,Items:[{Slot:0b,id:'minecraft:diamond',count:7}],"
					+ "equipment:{saddle:{id:'minecraft:saddle',count:1}}}");
			antigo(p, "{id:'minecraft:zombie',Pos:[6.5d,-60d,6.5d],equipment:{mainhand:{id:'minecraft:iron_sword',count:1},head:{id:'minecraft:iron_helmet',count:1}},drop_chances:{mainhand:2.0f}}");
			antigo(p, "{id:'minecraft:allay',Pos:[6.5d,-60d,6.5d],leash:[I;1,-60,1],equipment:{mainhand:{id:'minecraft:emerald',count:1}},Inventory:[{id:'minecraft:emerald',count:12}]}");
		});
		palco.esperar(5);
		palco.conferirIgual(List.of("1 chest", "1 emerald", "1 iron_sword", "1 lead", "1 saddle", "12 emerald", "7 diamond"), palco.noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class,
				new AABB(5, -61, 5, 8, -57, 8)).stream().map(i -> i.getItem().getCount() + " " + BuiltInRegistries.ITEM.getKey(i.getItem().getItem()).getPath())
				.sorted().toList()), "o que os bichos de antes carregavam ficou no chão");
		palco.comando("kill @e[type=item]");

		// golem: a abóbora não gasta os blocos de neve
		palco.fazerNoServidor(p -> {
			final BlockPos b = new BlockPos(-4, -60, 6);
			p.level().setBlockAndUpdate(b, Blocks.SNOW_BLOCK.defaultBlockState());
			p.level().setBlockAndUpdate(b.above(), Blocks.SNOW_BLOCK.defaultBlockState());
			p.level().setBlockAndUpdate(b.above(2), Blocks.CARVED_PUMPKIN.defaultBlockState());
		});
		palco.esperar(5);
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(new BlockPos(-4, -60, 6)).is(Blocks.SNOW_BLOCK)), "o boneco de neve fica de pé, sem virar bicho");

		// biomas: ninguém do Minecraft na lista de quem nasce
		palco.conferirIgual(List.of(), palco.noServidor(p -> {
			final List<String> sobra = new ArrayList<>();
			p.level().registryAccess().lookupOrThrow(Registries.BIOME).entrySet().forEach(e -> {
				for (var c : net.minecraft.world.entity.MobCategory.values())
					e.getValue().getMobSettings().getMobs(c).unwrap().forEach(s -> {
						if (doMinecraft(s.value().type()))
							sobra.add(e.getKey().identifier() + " " + s.value().type());
					});
			});
			return sobra;
		}), "bichos nas listas dos biomas");

		// o Fim: portal de volta aberto, sem dragão e sem barra de chefe
		palco.comando("execute in minecraft:the_end run tp @p 100 50 0");
		palco.esperarAte(600, () -> palco.noServidor(p -> p.level().dimension() == Level.END && p.level().getBlockState(p.blockPosition().below()).isSolid() || p.tickCount < 0));
		final boolean aberto = palco.esperarAte(900, () -> palco.noServidor(p -> {
			for (BlockPos b : BlockPos.betweenClosed(-4, 50, -4, 4, 90, 4))
				if (p.level().getBlockState(b).is(Blocks.END_PORTAL))
					return true;
			return false;
		}));
		palco.conferir(aberto, "o portal de volta do Fim abre sozinho");
		palco.conferirIgual(List.of(), bichos(palco), "bichos no Fim");
		palco.foto("fim");
		palco.comando("execute in minecraft:overworld run tp @p 0.5 -60 0.5");
		palco.esperar(40);

		// Progressos: some o que pedia bicho, fica o que ainda dá para fazer
		palco.conferirIgual(List.of(), palco.noServidor(p -> Stream.of("adventure/kill_a_mob", "adventure/trade", "husbandry/tame_an_animal", "end/root", "nether/brew_potion", "story/enter_the_end")
				.filter(id -> p.level().getServer().getAdvancements().get(Identifier.withDefaultNamespace(id)) != null).toList()), "metas impossíveis que sobraram");
		palco.conferirIgual(List.of(), palco.noServidor(p -> Stream.of("story/mine_stone", "husbandry/plant_seed", "nether/find_fortress", "adventure/sleep_in_bed", "recipes/decorations/crafting_table")
				.filter(id -> p.level().getServer().getAdvancements().get(Identifier.withDefaultNamespace(id)) == null).toList()), "metas possíveis que sumiram");

		// modo criativo sem ovos do Minecraft
		palco.conferir(palco.noCliente(mc -> {
			CreativeModeTabs.tryRebuildTabContents(mc.level.enabledFeatures(), true, mc.level.registryAccess());
			return CreativeModeTabs.searchTab().getDisplayItems().stream()
					.noneMatch(i -> BuiltInRegistries.ITEM.getKey(i.getItem()).toString().matches("minecraft:.*(_spawn_egg|axolotl_bucket|cod_bucket)"));
		}), "nenhum ovo gerador nem balde de bicho do Minecraft no modo criativo");
	}

	/** Um bicho salvo por uma versão antiga, na hora em que o pedaço do mundo carrega. */
	private static void antigo(ServerPlayer p, String salvo) {
		try {
			EntityType.loadEntityRecursive(TagParser.parseCompoundFully(salvo), p.level(), EntitySpawnReason.LOAD, e -> e);
		} catch (CommandSyntaxException e) {
			throw new IllegalArgumentException(salvo, e);
		}
	}

	/** Pelo nome, sem perguntar ao mod o que é bicho: um que ele esquecesse na lista apareceria aqui. */
	private static boolean doMinecraft(EntityType<?> tipo) {
		return BuiltInRegistries.ENTITY_TYPE.getKey(tipo).getNamespace().equals("minecraft");
	}

	/** Bichos do Minecraft em qualquer dimensão. */
	private static List<String> bichos(Palco palco) {
		return palco.noServidor(p -> {
			final List<String> l = new ArrayList<>();
			p.level().getServer().getAllLevels().forEach(m -> m.getAllEntities().forEach(e -> {
				if (e instanceof Mob && doMinecraft(e.getType()))
					l.add(e.getType().toString());
			}));
			return l;
		});
	}
}
