package br.galetocraft.teste.cena;

import java.util.List;
import java.util.Locale;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.mundo.GaloDoTelhado;
import br.galetocraft.mundo.GaloDoTelhadoBlock;
import br.galetocraft.mundo.GaloDoTelhadoMemoria;
import br.galetocraft.registro.BlocoAlto;
import br.galetocraft.teste.mixin.GuiAcesso;
import net.fabricmc.fabric.api.client.itemgroup.v1.FabricCreativeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * O galo do telhado como bloco, no mundo plano: em cima do que ele fica, quebrar, perder o apoio, receita, e as fotos para o dono.
 * Num mundo de um bioma só o vento não ajuda; para onde ele aponta de verdade está em {@link GaloNoMundoCena}.
 */
public final class GaloDoTelhadoCena implements CenaNoJogo {
	private static final BlockPos AQUI = new BlockPos(20, -58, 20);

	@Override
	public void rodar(Palco palco) {
		palco.limpar();
		// quem já tem as sete plumas não procura mais ninguém: a cena de antes pode ter deixado
		palco.fazerNoServidor(p -> p.setAttached(br.galetocraft.mestre.Plumas.TIPO, List.of()));
		regras(palco);
		fotos(palco);
	}

	// ---------------------------------------------------------------- atalhos (a outra cena também usa)

	/** Clica em cima do bloco {@code embaixo} com o galo na mão. Devolve o galo, ou null se ele não entrou. */
	static GaloDoTelhadoMemoria por(ServerPlayer p, BlockPos embaixo) {
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GaloDoTelhado.BLOCO));
		p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atBottomCenterOf(embaixo.above()), Direction.UP, embaixo, false));
		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		return galo(p, embaixo.above());
	}

	static GaloDoTelhadoMemoria galo(ServerPlayer p, BlockPos onde) {
		return p.level().getBlockEntity(onde) instanceof GaloDoTelhadoMemoria m ? m : null;
	}

	/** O jogador toca no galo, no andar de cima. */
	static void tocar(ServerPlayer p, BlockPos onde) {
		p.gameMode.useItemOn(p, p.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(onde.above()), Direction.NORTH, onde.above(), false));
	}

	/** O que está escrito em cima da barra. */
	static String aviso(Palco palco) {
		return palco.noCliente(mc -> {
			final Component c = ((GuiAcesso) mc.gui).galetocraft$aviso();
			return c == null ? "" : c.getString();
		});
	}

	/** Para que lado o bico está virado agora em quem olha, em graus a partir do norte (-1 = não há galo). */
	static float bico(Palco palco, BlockPos onde) {
		return palco.noCliente(mc -> mc.level.getBlockEntity(onde) instanceof GaloDoTelhadoMemoria m ? Mth.positiveModulo(m.giro().angulo(1), 360) : -1f);
	}

	/** Câmera a {@code longe} blocos do alvo: ângulo 0 = ao norte dele, 90 = a leste. */
	static void tirar(Palco palco, String nome, Vec3 alvo, double longe, double angulo, double acima) {
		final double a = Math.toRadians(angulo);
		final Vec3 olho = alvo.add(Math.sin(a) * longe, acima, -Math.cos(a) * longe), d = alvo.subtract(olho);
		palco.comando(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f", olho.x, olho.y - 1.62, olho.z,
				Math.toDegrees(Math.atan2(-d.x, d.z)), -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))));
		palco.esperar(12);
		palco.foto(nome);
	}

	// ---------------------------------------------------------------- regras do bloco

	private static final String PE = "minecraft:oak_stairs[facing=north]";

	/** O que há embaixo → como ele fica ("não" = recusa). */
	private static final String[][] APOIOS = { { "minecraft:oak_planks", "cheio" }, { "minecraft:oak_slab[type=bottom]", "baixo" }, { "minecraft:oak_slab[type=top]", "cheio" },
			{ PE, "degrau" }, { "minecraft:oak_stairs[facing=east,shape=outer_left]", "degrau" }, { "minecraft:oak_stairs[facing=east,shape=inner_right]", "degrau" },
			{ "minecraft:oak_stairs[half=top]", "cheio" }, { "minecraft:oak_fence", "cheio" }, { "minecraft:cobblestone_wall", "cheio" },
			{ "minecraft:torch", "não" }, { "minecraft:oak_trapdoor", "não" }, { "minecraft:cauldron", "não" } };

	private void regras(Palco palco) {
		final BlockPos pe = AQUI.below();
		palco.comando("tp @p 17.5 -60 20.5 -90 0");
		palco.comando("setblock 20 -60 20 stone");
		palco.esperar(5);
		for (String[] a : APOIOS) {
			palco.comando("setblock 20 -59 20 " + a[0]);
			palco.conferirIgual(a[1], palco.noServidor(p -> por(p, pe) == null ? "não" : p.level().getBlockState(AQUI).getValue(GaloDoTelhadoBlock.APOIO).getSerializedName()),
					"em cima de " + a[0]);
			palco.fazerNoServidor(p -> tirarDoLugar(p));
		}
		palco.comando("setblock 20 -59 20 minecraft:oak_fence");
		for (boolean cima : new boolean[] { false, true })
			palco.conferirIgual("some, 1", palco.noServidor(p -> {
				por(p, pe);
				p.gameMode.destroyBlock(cima ? AQUI.above() : AQUI);
				return sobrou(p);
			}), "quebrar " + (cima ? "em cima" : "embaixo") + ": um galo só no chão");
		palco.conferirIgual("some, 1", palco.noServidor(p -> {
			por(p, pe);
			p.level().removeBlock(pe, false);
			return sobrou(p);
		}), "tiraram a cerca: ele cai");
		palco.comando("setblock 20 -59 20 " + PE);
		palco.conferirIgual("cheio, cheio", palco.noServidor(p -> {
			por(p, pe);
			p.level().setBlockAndUpdate(pe, Blocks.STONE.defaultBlockState());
			return p.level().getBlockState(AQUI).getValue(GaloDoTelhadoBlock.APOIO).getSerializedName() + ", "
					+ p.level().getBlockState(AQUI.above()).getValue(GaloDoTelhadoBlock.APOIO).getSerializedName();
		}), "trocaram a escada por pedra: ele fica, e o pé se ajeita");
		palco.fazerNoServidor(p -> tirarDoLugar(p));
		palco.conferir(palco.noServidor(p -> {
			p.level().setBlockAndUpdate(AQUI.above(), Blocks.STONE.defaultBlockState());
			final boolean entrou = por(p, pe) != null;
			p.level().removeBlock(AQUI.above(), false);
			return !entrou;
		}), "sem o espaço de cima ele não entra");
		palco.conferir(palco.noServidor(p -> {
			p.level().setBlockAndUpdate(AQUI, Blocks.WATER.defaultBlockState());
			por(p, pe);
			final BlockState e = p.level().getBlockState(AQUI);
			return e.is(GaloDoTelhado.BLOCO) && e.getValue(BlocoAlto.WATERLOGGED) && e.getLightEmission() == 0;
		}), "guarda a água do lugar e não dá luz");
		palco.fazerNoServidor(p -> tirarDoLugar(p));

		// receita: ferro ou cobre
		palco.conferirIgual("1 1 0", palco.noServidor(p -> {
			final StringBuilder r = new StringBuilder();
			for (var metal : List.of(Items.IRON_INGOT, Items.COPPER_INGOT, Items.GOLD_INGOT)) {
				final NonNullList<ItemStack> m = NonNullList.withSize(9, ItemStack.EMPTY);
				for (int i : new int[] { 0, 3, 4, 5 })
					m.set(i, new ItemStack(metal));
				m.set(7, new ItemStack(Items.STICK));
				r.append(p.level().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(3, 3, m), p.level())
						.map(x -> x.value().assemble(CraftingInput.of(3, 3, m), p.level().registryAccess())).filter(i -> i.is(GaloDoTelhado.BLOCO.asItem())).map(ItemStack::getCount).orElse(0)).append(' ');
			}
			return r.toString().trim();
		}), "a receita vale com ferro e com cobre");
		palco.fazerNoServidor(p -> p.getInventory().add(new ItemStack(Items.COPPER_INGOT)));
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> p.getRecipeBook().contains(ResourceKey.create(Registries.RECIPE, GaletocraftMod.id("galo_do_telhado"))))),
				"pegar cobre mostra a receita no livro");
		palco.conferir(palco.noServidor(p -> new ItemStack(Items.IRON_PICKAXE).getDestroySpeed(GaloDoTelhado.BLOCO.defaultBlockState()) > 1
				&& !GaloDoTelhado.BLOCO.defaultBlockState().requiresCorrectToolForDrops()), "a picareta tira mais depressa, e a mão também serve");

		// mundo de um bioma só: o vento não ajuda
		palco.fazerNoServidor(p -> por(p, pe));
		palco.esperar(3);
		palco.conferirIgual(palco.noCliente(mc -> br.galetocraft.texto.Textos.s("galo_do_telhado.nao_ajuda")), aviso(palco), "mundo plano: o aviso");
		palco.conferir(palco.noServidor(p -> galo(p, AQUI).rumo() == null && !galo(p, AQUI).procurando()), "e ele não aponta nem procura");
		palco.esperar(160);
		final float antes = bico(palco, AQUI);
		palco.esperar(60);
		final float andou = Mth.positiveModulo(bico(palco, AQUI) - antes, 360);
		palco.conferir(andou > 5 && andou < 120, "gira devagar com o vento: " + andou + " graus em 3 segundos");
		palco.comando("weather thunder");
		palco.esperar(160);
		final double[] forte = { 0 };
		for (int i = 0; i < 10; i++) {
			palco.esperar(10);
			forte[0] += palco.noCliente(mc -> ((GaloDoTelhadoMemoria) mc.level.getBlockEntity(AQUI)).giro().velocidade()) / 10;
		}
		palco.conferir(forte[0] > 3, "na tempestade, muito mais depressa: " + forte[0] + " graus por tick");
		palco.comando("weather clear");
		palco.fazerNoServidor(p -> tirarDoLugar(p));
		palco.comando("fill 20 -60 20 20 -57 20 air");
	}

	private static void tirarDoLugar(ServerPlayer p) {
		p.level().setBlock(AQUI, Blocks.AIR.defaultBlockState(), 2 | 16);
		p.level().setBlock(AQUI.above(), Blocks.AIR.defaultBlockState(), 2 | 16);
	}

	private static String sobrou(ServerPlayer p) {
		int n = 0;
		for (ItemEntity i : p.level().getEntitiesOfClass(ItemEntity.class, new AABB(AQUI).inflate(5), i -> i.getItem().is(GaloDoTelhado.BLOCO.asItem()))) {
			n += i.getItem().getCount();
			i.discard();
		}
		return (p.level().getBlockState(AQUI).isAir() && p.level().getBlockState(AQUI.above()).isAir() ? "some" : "ficou") + ", " + n;
	}

	// ---------------------------------------------------------------- fotos

	/** Uma casinha de taipa com telhado de duas águas; a cumeeira fica em y = -53. */
	static final String[] CASA = { "fill -3 -60 -3 3 -57 3 minecraft:packed_mud hollow", "fill -3 -60 -3 3 -60 3 minecraft:packed_mud", "fill 0 -59 -3 0 -58 -3 minecraft:air",
			"setblock 2 -58 -3 minecraft:oak_trapdoor[open=true]", "setblock -2 -58 -3 minecraft:oak_trapdoor[open=true]",
			"fill -4 -57 -4 4 -57 -4 minecraft:brick_stairs[facing=south]", "fill -4 -57 4 4 -57 4 minecraft:brick_stairs[facing=north]",
			"fill -4 -56 -3 4 -56 -3 minecraft:brick_stairs[facing=south]", "fill -4 -56 3 4 -56 3 minecraft:brick_stairs[facing=north]",
			"fill -4 -55 -2 4 -55 -2 minecraft:brick_stairs[facing=south]", "fill -4 -55 2 4 -55 2 minecraft:brick_stairs[facing=north]",
			"fill -4 -54 -1 4 -54 -1 minecraft:brick_stairs[facing=south]", "fill -4 -54 1 4 -54 1 minecraft:brick_stairs[facing=north]",
			"fill -3 -56 -2 3 -56 2 minecraft:packed_mud", "fill -3 -55 -1 3 -55 1 minecraft:packed_mud", "fill -3 -54 0 3 -54 0 minecraft:packed_mud",
			"fill -4 -53 0 4 -53 0 minecraft:brick_slab" };

	/** Aponta sem procurar: o que a memória guardaria se o lugar fosse para ali. */
	private static void virar(Palco palco, BlockPos onde, int dx, int dz) {
		palco.comando(String.format("data merge block %d %d %d {mestre:\"mare\",lugares:{mare:[I;%d,0,%d]},procurou:1b}", onde.getX(), onde.getY(), onde.getZ(), onde.getX() + dx, onde.getZ() + dz));
		palco.esperar(150);
	}

	private void fotos(Palco palco) {
		palco.comando("tp @p 0.5 -52 -8.5 0 20");
		palco.comando("gamemode creative @p");
		for (String c : CASA)
			palco.comando(c);
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		// três em fila no chão, um em cada apoio, para o estúdio
		palco.comando("setblock 30 -60 30 minecraft:brick_stairs[facing=south]");
		palco.comando("setblock 33 -60 30 minecraft:brick_slab");
		palco.comando("setblock 36 -60 30 minecraft:oak_fence");
		final BlockPos casa = new BlockPos(0, -52, 0), escada = new BlockPos(30, -59, 30);
		palco.fazerNoServidor(p -> {
			por(p, casa.below());
			for (int x : new int[] { 30, 33, 36 })
				por(p, new BlockPos(x, -60, 30));
		});
		palco.comando("gamemode spectator @p");
		palco.comando("tp @p 33 -58 26");
		palco.esperar(10);
		for (int x : new int[] { 30, 33 })
			virar(palco, new BlockPos(x, -59, 30), 100, 0);
		virar(palco, new BlockPos(36, -59, 30), 0, -100);
		palco.conferir(Math.abs(Mth.wrapDegrees(bico(palco, escada) - 90)) < 5, "o bico vira para o leste: " + bico(palco, escada));
		palco.fazerNoCliente(mc -> mc.options.fov().set(45));
		final Vec3 meio = Vec3.atBottomCenterOf(escada).add(0, 0.95, 0);
		tirar(palco, "lado", meio, 3.2, 0, 0.1);
		tirar(palco, "outro_lado", meio, 3.2, 180, 0.2);
		tirar(palco, "quina", meio, 3.2, 40, 0.9);
		tirar(palco, "de_cima", meio, 1.2, 10, 3);
		tirar(palco, "de_baixo", meio, 2.4, 30, -1.4);
		tirar(palco, "tres_apoios", meio.add(3, -0.4, 0), 7.5, 10, 1);
		tirar(palco, "laje", meio.add(3, -0.5, 0), 3, 30, 0.3);
		// na casa
		palco.fazerNoCliente(mc -> mc.options.fov().set(70));
		palco.comando("tp @p 0 -50 -10");
		palco.esperar(10);
		virar(palco, casa, 100, 20);
		final Vec3 galo = Vec3.atBottomCenterOf(casa).add(0, 0.6, 0);
		tirar(palco, "casa", galo.add(0, -2, 0), 13, 25, -2);
		tirar(palco, "casa_perto", galo.add(0, 0.2, 0), 4.5, -20, -1.4);
		tirar(palco, "longe_30", galo, 30, 10, -6);
		tirar(palco, "telhado", galo.add(0, -0.2, 0), 6, 25, 0.8);
		palco.comando("time set 12700");
		virar(palco, casa, 20, -100);
		tirar(palco, "tardinha", galo.add(0, 0.3, 0), 7, 80, -0.7);
		virar(palco, casa, 100, 20);
		palco.comando("time set midnight");
		tirar(palco, "noite", galo.add(0, 0.5, 0), 6, 25, -2.6);
		palco.comando("time set noon");
		palco.comando("weather rain");
		palco.esperar(60);
		tirar(palco, "chuva", galo.add(0, 0.5, 0), 6, 25, -2.6);
		palco.comando("weather clear");
		// a chuva acaba aos poucos. Zerada à força no servidor, ele não conta a ninguém, e ela ficava caindo na tela até a cena seguinte
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> mc.level.getRainLevel(1)) == 0), "a chuva para também para quem olha");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);

		// na mão, no inventário e no chão
		palco.comando("gamemode survival @p");
		palco.comando("tp @p 0.5 -60 -14.5 0 -12");
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GaloDoTelhado.BLOCO));
			p.getInventory().setItem(9, new ItemStack(GaloDoTelhado.BLOCO, 3));
			p.level().addFreshEntity(new ItemEntity(p.level(), 0.5, -60, -11.5, new ItemStack(GaloDoTelhado.BLOCO), 0, 0, 0));
		});
		palco.esperar(30);
		palco.foto("na_mao");
		palco.fazerNoCliente(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
		palco.esperar(5);
		palco.foto("na_mao_de_fora");
		palco.fazerNoCliente(mc -> {
			mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
			mc.setScreen(new InventoryScreen(mc.player));
		});
		palco.esperar(5);
		palco.foto("inventario");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("gamemode creative @p");
		palco.esperar(5);
		palco.fazerNoCliente(mc -> {
			final CreativeModeInventoryScreen tela = new CreativeModeInventoryScreen(mc.player, mc.level.enabledFeatures(), false);
			mc.setScreen(tela);
			((FabricCreativeInventoryScreen) tela).setSelectedItemGroup(BuiltInRegistries.CREATIVE_MODE_TAB.getValue(GaletocraftMod.id("galetocraft")));
		});
		palco.esperar(5);
		palco.foto("aba_do_criativo");
		palco.fazerNoCliente(mc -> mc.setScreen(null));

		// mundo salvo: longe dali o pedaço descarrega; na volta ele está no mesmo lado, sem girar
		palco.fazerNoServidor(p -> p.getInventory().clearContent());
		palco.comando("tp @p 0.5 -60 1200.5");
		palco.conferir(palco.esperarAte(1200, () -> palco.noServidor(p -> p.level().getChunkSource().getChunkNow(0, 0) == null)), "o pedaço da casa descarregou");
		palco.comando("tp @p 0.5 -60 -8.5 0 -30");
		palco.conferir(palco.esperarAte(1200, () -> bico(palco, casa) >= 0), "e voltou");
		final float volta = bico(palco, casa);
		palco.conferir(Math.abs(Mth.wrapDegrees(volta - 101.3f)) < 6, "voltou já apontado: " + volta);
		palco.limpar();
		// a casa fica onde a cena seguinte põe o jogador: de dentro dela ele não veria ninguém em volta
		palco.comando("fill -4 -60 -4 4 -50 4 air");
		palco.comando("fill 30 -60 30 36 -57 30 air");
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(new BlockPos(3, -59, 3)).isAir() && p.level().getBlockState(casa).isAir()), "a casa das fotos foi desmontada");
	}
}
