package br.galetocraft.teste.cena;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.desafio.EscadaBlock;
import br.galetocraft.desafio.EspantalhoBlock;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.mestre.CadeiraBlock;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.registro.BlocoAlto;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModEntidades;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.itemgroup.v1.FabricCreativeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Poleiro, cadeiras, escada do galinheiro e espantalho: as fotos para o dono aprovar e as regras de bloco (as duas metades juntas, um
 * item só, água, pistão, explosão, chão, receita).
 */
public final class BlocosCena implements CenaNoJogo {
	private static final int CHAO = -60;
	/** Onde cada bloco posa para a foto, sozinho. */
	private static final BlockPos AQUI = new BlockPos(40, CHAO, 40);

	private static List<BlocoAlto> altos() {
		return List.of(PoleiroBlock.POLEIRO, EscadaBlock.ESCADA, EspantalhoBlock.ESPANTALHO);
	}

	private static List<BlocoDoTerreiro> todos() {
		return Stream.concat(altos().stream(), CadeiraBlock.cadeiras().values().stream()).toList();
	}

	private static String nome(Block bloco) {
		return bloco.builtInRegistryHolder().key().identifier().getPath();
	}

	@Override
	public void rodar(Palco palco) {
		regras(palco);
		fotos(palco);
	}

	// ---------------------------------------------------------------- fotos

	private void fotos(Palco palco) {
		palco.limpar();
		palco.comando("gamerule advance_time false");
		palco.comando("gamemode spectator @p");
		palco.fazerNoCliente(mc -> {
			mc.options.hideGui = true;
			mc.options.fov().set(45); // como uma luneta: o bloco enche a foto sem a câmera entrar nele
		});

		// todos lado a lado
		palco.fazerNoServidor(p -> {
			int x = -10;
			for (BlocoDoTerreiro b : todos()) {
				por(p.level(), new BlockPos(x, CHAO, 0), b, Direction.NORTH);
				x += b instanceof BlocoAlto ? 3 : 2;
			}
		});
		final Vec3 meio = new Vec3(1.5, CHAO + 0.9, 0.5);
		tirar(palco, "todos_frente", meio, 15, 0, 1.6);
		tirar(palco, "todos_costas", meio, 15, 180, 3);
		tirar(palco, "todos_cima", meio, 5, 0, 14);
		palco.fazerNoCliente(mc -> mc.options.fov().set(70));
		tirar(palco, "todos_10_blocos", meio, 10, 0, 0.7);
		palco.fazerNoCliente(mc -> mc.options.fov().set(45));
		palco.comando("time set midnight");
		tirar(palco, "todos_noite", meio, 15, 0, 1.6);
		palco.comando("time set noon");
		palco.comando("fill -12 -60 -2 16 -58 2 air");

		// um de cada vez, sempre no mesmo lugar
		final Vec3 centro = Vec3.atBottomCenterOf(AQUI);
		for (BlocoAlto b : altos()) {
			palco.fazerNoServidor(p -> por(p.level(), AQUI, b, Direction.NORTH));
			final Vec3 meioDele = centro.add(0, 1.05, 0);
			tirar(palco, nome(b) + "_frente", meioDele, 2.9, 0, 0.3);
			tirar(palco, nome(b) + "_quina", meioDele, 2.9, -35, 0.9);
			tirar(palco, nome(b) + "_lado", meioDele, 2.9, 90, 0.3);
			tirar(palco, nome(b) + "_costas", meioDele, 2.9, 150, 0.9);
			tirar(palco, nome(b) + "_cima", meioDele, 1.2, 20, 2.9);
			tirar(palco, nome(b) + "_perto", centro.add(0, 1.5, 0), 1.6, 25, 0.2);
			palco.comando("time set midnight");
			palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(AQUI.offset(2, 0, -2), Blocks.TORCH.defaultBlockState()));
			tirar(palco, nome(b) + "_noite", meioDele, 2.9, -35, 0.9);
			palco.comando("time set noon");
			palco.fazerNoServidor(p -> tirarDoLugar(p.level(), AQUI.offset(2, 0, -2), AQUI));
		}
		for (CadeiraBlock b : CadeiraBlock.cadeiras().values()) {
			palco.fazerNoServidor(p -> por(p.level(), AQUI, b, Direction.NORTH));
			tirar(palco, nome(b) + "_quina", centro.add(0, 0.62, 0), 1.9, -28, 0.7);
			tirar(palco, nome(b) + "_costas", centro.add(0, 0.62, 0), 1.9, 150, 0.8);
		}
		// gente do lado da cadeira, em pé e sentada
		palco.fazerNoServidor(p -> {
			por(p.level(), AQUI, CadeiraBlock.cadeiras().get("braseiro"), Direction.NORTH);
			gente(p.level(), "braseiro", centro.add(1.1, 0, 0), false);
		});
		tirar(palco, "cadeira_gente", centro.add(0.5, 1, 0), 3.6, -20, 0.5);
		palco.comando("kill @e[type=!player]");
		palco.fazerNoServidor(p -> {
			por(p.level(), AQUI, CadeiraBlock.cadeiras().get("mare"), Direction.NORTH);
			gente(p.level(), "mare", CadeiraBlock.assento(AQUI, p.level().getBlockState(AQUI)), true);
		});
		tirar(palco, "cadeira_sentado", centro.add(0, 0.9, 0), 2.8, -30, 0.5);
		tirar(palco, "cadeira_sentado_lado", centro.add(0, 0.9, 0), 2.8, 80, 0.3);
		palco.comando("kill @e[type=!player]");

		// galetos no poleiro, um em cada vara, e o poleiro virado para os quatro lados
		palco.fazerNoServidor(p -> por(p.level(), AQUI, PoleiroBlock.POLEIRO, Direction.NORTH));
		for (String especie : List.of("taturico", "libeloco")) {
			palco.fazerNoServidor(p -> povoar(p.level(), AQUI, especie));
			tirar(palco, "poleiro_" + especie, centro.add(0, 1.4, 0), 4.2, 0, 0.3);
			tirar(palco, "poleiro_" + especie + "_quina", centro.add(0, 1.4, 0), 4.2, -40, 1.2);
			palco.comando("kill @e[type=!player]");
		}
		palco.fazerNoServidor(p -> {
			tirarDoLugar(p.level(), AQUI);
			int lado = 0;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				final BlockPos onde = AQUI.east(5 * lado++);
				por(p.level(), onde, PoleiroBlock.POLEIRO, d);
				povoar(p.level(), onde, "taturico");
			}
		});
		tirar(palco, "poleiro_quatro_lados", centro.add(7.5, 1.2, 0), 13, 0, 1.8);
		palco.comando("kill @e[type=!player]");
		palco.fazerNoServidor(p -> {
			for (int lado = 0; lado < 4; lado++)
				tirarDoLugar(p.level(), AQUI.east(5 * lado));
		});

		// a ponta da vara no pedaço de mundo vizinho, com o poleiro fora da tela: não pode sumir
		palco.fazerNoServidor(p -> por(p.level(), new BlockPos(47, CHAO, 40), PoleiroBlock.POLEIRO, Direction.NORTH));
		tirar(palco, "borda_da_tela", new Vec3(50.98, CHAO + 0.9, 40.5), 4, 0, 0);
		palco.fazerNoServidor(p -> tirarDoLugar(p.level(), new BlockPos(47, CHAO, 40)));

		// com e sem bilhete no chapéu, de perto e de longe
		palco.fazerNoServidor(p -> {
			for (int k = 0; k < 2; k++) {
				final BlockPos onde = AQUI.east(3 * k);
				por(p.level(), onde, EspantalhoBlock.ESPANTALHO, Direction.NORTH);
				for (int y = 0; y < 2; y++)
					p.level().setBlockAndUpdate(onde.above(y), p.level().getBlockState(onde.above(y)).setValue(EspantalhoBlock.BILHETE, k == 0));
			}
		});
		tirar(palco, "espantalho_bilhete", centro.add(0, 1.45, 0), 2.2, -20, 0.2);
		palco.fazerNoCliente(mc -> mc.options.fov().set(70));
		tirar(palco, "espantalho_bilhete_longe", centro.add(1.5, 1, 0), 8, 0, 0.7);
		palco.fazerNoCliente(mc -> mc.options.fov().set(45));
		palco.fazerNoServidor(p -> tirarDoLugar(p.level(), AQUI, AQUI.east(3)));

		// luz desigual: parede atrás, teto e tocha
		palco.fazerNoServidor(p -> {
			int i = 0;
			for (BlocoDoTerreiro b : List.of(PoleiroBlock.POLEIRO, EscadaBlock.ESCADA, EspantalhoBlock.ESPANTALHO, CadeiraBlock.cadeiras().get("faisca"))) {
				final BlockPos onde = new BlockPos(95 + 4 * i++, CHAO, 95);
				for (int dx = -2; dx <= 1; dx++)
					for (int y = 0; y <= 3; y++) {
						p.level().setBlockAndUpdate(onde.offset(dx, y, 1), Blocks.OAK_PLANKS.defaultBlockState());
						if (y == 3)
							for (int dz = -2; dz <= 0; dz++)
								p.level().setBlockAndUpdate(onde.offset(dx, y, dz), Blocks.OAK_PLANKS.defaultBlockState());
					}
				por(p.level(), onde, b, Direction.NORTH);
				p.level().setBlockAndUpdate(onde.offset(-2, 0, -1), Blocks.TORCH.defaultBlockState());
			}
		});
		palco.comando("time set midnight");
		tirar(palco, "luz_desigual", new Vec3(101.5, CHAO + 1.3, 95), 7, 0, 0.3);
		palco.comando("time set noon");

		// na mão e no inventário
		palco.comando("gamemode survival @p");
		palco.comando("tp @p 0.5 -60 -30.5 180 5");
		palco.fazerNoServidor(p -> {
			int i = 0;
			for (BlocoDoTerreiro b : todos())
				p.getInventory().setItem(i++, new ItemStack(b));
		});
		palco.fazerNoCliente(mc -> {
			mc.options.hideGui = false;
			mc.options.fov().set(70);
		});
		for (int i = 0; i < 4; i++) {
			final int casa = i;
			palco.fazerNoCliente(mc -> mc.player.getInventory().setSelectedSlot(casa));
			palco.esperar(12);
			palco.foto("mao_" + nome(todos().get(i)));
		}
		palco.fazerNoCliente(mc -> mc.setScreen(new InventoryScreen(mc.player)));
		palco.contexto.getInput().setCursorPos(2, 2);
		palco.esperar(5);
		palco.foto("inventario");
		palco.fazerNoCliente(mc -> mc.setScreen(null));

		// quebrando: a rachadura e as lascas
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			por(p.level(), new BlockPos(0, CHAO, -33), PoleiroBlock.POLEIRO, Direction.SOUTH);
			por(p.level(), new BlockPos(3, CHAO, -33), EspantalhoBlock.ESPANTALHO, Direction.SOUTH);
		});
		for (int k = 0; k < 2; k++) {
			palco.comando("tp @p " + (0.5 + 3 * k) + " -60 -30.2 180 32");
			palco.esperar(5);
			palco.contexto.getInput().holdMouseFor(InputConstants.MOUSE_BUTTON_LEFT, 32);
			palco.foto("quebrando_" + k);
		}
		palco.fazerNoServidor(p -> tirarDoLugar(p.level(), new BlockPos(0, CHAO, -33), new BlockPos(3, CHAO, -33)));

		// a aba do criativo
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
	}

	/** Tira os blocos do lugar sem deixar item no chão. */
	private static void tirarDoLugar(ServerLevel mundo, BlockPos... onde) {
		for (BlockPos o : onde) {
			mundo.setBlock(o, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			mundo.setBlock(o.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	/** Câmera a {@code longe} blocos do alvo: ângulo 0 = de frente para um bloco virado para o norte, 90 = do leste, 180 = de costas. */
	private static void tirar(Palco palco, String nome, Vec3 alvo, double longe, double angulo, double acima) {
		final double a = Math.toRadians(angulo);
		final Vec3 olho = alvo.add(Math.sin(a) * longe, acima, -Math.cos(a) * longe);
		final Vec3 d = alvo.subtract(olho);
		palco.comando(String.format(java.util.Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f", olho.x, olho.y - 1.62, olho.z,
				Math.toDegrees(Math.atan2(-d.x, d.z)), -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))));
		palco.esperar(8);
		palco.foto(nome);
	}

	private static void gente(ServerLevel mundo, String slug, Vec3 onde, boolean sentada) {
		final MestreEntity m = ModEntidades.MESTRE.create(mundo, EntitySpawnReason.COMMAND);
		m.definir(slug, 0);
		m.setNoAi(true);
		m.snapTo(onde.x, onde.y, onde.z, 180, 0);
		m.setYHeadRot(180);
		m.setYBodyRot(180);
		mundo.addFreshEntity(m);
		if (sentada) {
			final var banco = net.minecraft.world.entity.EntityType.BLOCK_DISPLAY.create(mundo, EntitySpawnReason.COMMAND);
			banco.snapTo(onde.x, onde.y - 0.59, onde.z, 180, 0); // na pose de montaria, a coxa fica 0,59 acima dos pés
			mundo.addFreshEntity(banco);
			m.startRiding(banco, true, false);
		}
	}

	private static void povoar(ServerLevel mundo, BlockPos poleiro, String especie) {
		final BlockState estado = mundo.getBlockState(poleiro);
		for (int vara = 0; vara < PoleiroBlock.VARAS.size(); vara++) {
			final GaloEntity g = GaloEntity.porCopia(mundo, especie, Palco.galeto(especie + ":12", mundo.getRandom()).individuo(), Papel.MORADOR,
					PoleiroBlock.pouso(poleiro, estado, vara), estado.getValue(BlocoDoTerreiro.FACING).toYRot());
			g.setNoAi(true);
		}
	}

	// ---------------------------------------------------------------- regras

	private void regras(Palco palco) {
		palco.fazerNoServidor(p -> p.setGameMode(GameType.SURVIVAL));
		for (BlocoAlto b : altos()) {
			final String n = nome(b);
			final BlockPos aqui = new BlockPos(20, CHAO, 20), cima = aqui.above();
			palco.conferir(palco.noServidor(p -> {
				p.setYRot(90); // olhando para o oeste
				return porNaMao(p, b, aqui) && inteiro(p.level(), aqui, b) && p.level().getBlockState(aqui).getValue(BlocoAlto.FACING) == Direction.EAST
						&& p.level().getBlockState(cima).getValue(BlocoAlto.FACING) == Direction.EAST;
			}), n + ": entra com as duas metades, virado para quem põe");
			palco.conferirIgual("some, 1 item", palco.noServidor(p -> quebrar(p, b, aqui, aqui)), n + ": quebrar embaixo");
			palco.conferirIgual("some, 1 item", palco.noServidor(p -> porNaMao(p, b, aqui) ? quebrar(p, b, aqui, cima) : "não entrou"), n + ": quebrar em cima");
			palco.fazerNoServidor(p -> p.setGameMode(GameType.CREATIVE));
			palco.conferirIgual("some, 0 item", palco.noServidor(p -> porNaMao(p, b, aqui) ? quebrar(p, b, aqui, aqui) : "não entrou"), n + ": quebrar embaixo no criativo");
			palco.conferirIgual("some, 0 item", palco.noServidor(p -> porNaMao(p, b, aqui) ? quebrar(p, b, aqui, cima) : "não entrou"), n + ": quebrar em cima no criativo");
			palco.fazerNoServidor(p -> p.setGameMode(GameType.SURVIVAL));

			palco.conferir(palco.noServidor(p -> {
				p.level().setBlockAndUpdate(cima, Blocks.STONE.defaultBlockState());
				final boolean entrou = porNaMao(p, b, aqui);
				p.level().removeBlock(cima, false);
				return !entrou && p.level().getBlockState(aqui).isAir();
			}), n + ": não entra sem o espaço de cima");
			palco.conferir(palco.noServidor(p -> {
				final BlockState grama = p.level().getBlockState(aqui.below());
				p.level().setBlockAndUpdate(aqui.below(), Blocks.OAK_SLAB.defaultBlockState());
				final boolean entrou = porNaMao(p, b, aqui);
				p.level().setBlockAndUpdate(aqui.below(), grama);
				return !entrou && p.level().getBlockState(aqui).isAir();
			}), n + ": não entra sem chão firme");
			palco.conferirIgual("some, 1 item", palco.noServidor(p -> {
				final BlockState grama = p.level().getBlockState(aqui.below());
				porNaMao(p, b, aqui);
				p.level().removeBlock(aqui.below(), false);
				final String r = sobrou(p, b, aqui);
				p.level().setBlockAndUpdate(aqui.below(), grama);
				return r;
			}), n + ": cai quando tiram o chão");

			palco.conferir(palco.noServidor(p -> {
				for (BlockPos q : List.of(aqui, cima))
					p.level().setBlock(q, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				final boolean molhado = porNaMao(p, b, aqui) && inteiro(p.level(), aqui, b) && p.level().getBlockState(aqui).getValue(BlocoAlto.WATERLOGGED)
						&& p.level().getBlockState(cima).getValue(BlocoAlto.WATERLOGGED);
				p.gameMode.destroyBlock(cima);
				final boolean voltou = p.level().getFluidState(aqui).is(Fluids.WATER) && p.level().getFluidState(cima).is(Fluids.WATER);
				return molhado && voltou && itens(p, b, aqui) == 1;
			}), n + ": na água, guarda a água e devolve quando quebra");
			palco.comando("fill 14 -60 14 26 -58 26 air");
			palco.fazerNoServidor(p -> {
				porNaMao(p, b, aqui);
				p.level().setBlockAndUpdate(aqui.offset(2, 1, 0), Blocks.WATER.defaultBlockState());
				// pistões empurrando as duas metades
				for (int y = 0; y < 2; y++) {
					p.level().setBlockAndUpdate(aqui.offset(0, y, 1), Blocks.PISTON.defaultBlockState().setValue(net.minecraft.world.level.block.DirectionalBlock.FACING, Direction.NORTH));
					p.level().setBlockAndUpdate(aqui.offset(0, y, 2), Blocks.REDSTONE_BLOCK.defaultBlockState());
				}
			});
			palco.esperar(40);
			palco.conferir(palco.noServidor(p -> inteiro(p.level(), aqui, b)), n + ": água corrente e pistão não tiram do lugar");
			palco.comando("fill 14 -60 14 26 -58 26 air");
			palco.comando("kill @e[type=item]");
			palco.conferir(palco.noServidor(p -> {
				porNaMao(p, b, aqui);
				p.level().explode(null, 21.6, CHAO + 1, 20.5, 2.5f, Level.ExplosionInteraction.TNT);
				return sobrou(p, b, aqui);
			}).matches("some, [01] item"), n + ": explosão leva as duas metades e deixa no máximo um item");
			palco.comando("fill 14 -63 14 26 -61 26 dirt");
			palco.comando("fill 14 -61 14 26 -61 26 grass_block");
			palco.comando("kill @e[type=item]");
		}
		final BlockPos aqui = new BlockPos(20, CHAO, 20);
		for (CadeiraBlock b : CadeiraBlock.cadeiras().values()) {
			palco.conferirIgual("NORTH, some, 1 item", palco.noServidor(p -> {
				p.setYRot(0);
				return porNaMao(p, b, aqui) ? p.level().getBlockState(aqui).getValue(BlocoDoTerreiro.FACING).name() + ", " + quebrar(p, b, aqui, aqui) : "não entrou";
			}), nome(b) + ": vira para quem põe e deixa cair a si mesma");
			palco.conferirIgual("some, 1 item", palco.noServidor(p -> {
				final BlockState grama = p.level().getBlockState(aqui.below());
				porNaMao(p, b, aqui);
				p.level().removeBlock(aqui.below(), false);
				final String r = sobrou(p, b, aqui);
				p.level().setBlockAndUpdate(aqui.below(), grama);
				return r;
			}), nome(b) + ": cai quando tiram o chão");
		}
		palco.conferir(palco.noServidor(p -> altos().stream().allMatch(b -> new ItemStack(Items.IRON_AXE).getDestroySpeed(b.defaultBlockState()) > 1
				&& !b.defaultBlockState().requiresCorrectToolForDrops())), "o machado quebra os altos mais depressa, e a mão também serve");

		// o que está escrito nas classes (varas, assento, travessas, placa, papel) encosta mesmo no desenho
		palco.conferirIgual("", palco.noServidor(p -> {
			final StringBuilder soltos = new StringBuilder();
			for (Vec3 vara : PoleiroBlock.VARAS)
				if (!encosta(vara, "up", "poleiro_lower", "poleiro_upper"))
					soltos.append("vara ").append(vara);
			for (String mestre : CadeiraBlock.cadeiras().keySet())
				if (!encosta(CadeiraBlock.ASSENTO, "up", "cadeira_" + mestre))
					soltos.append("assento ").append(mestre);
			for (int n = 1; n <= EscadaBlock.TRAVESSAS; n++)
				if (!encosta(EscadaBlock.travessa(n), "north", "escada_galinheiro_lower", "escada_galinheiro_upper"))
					soltos.append("travessa ").append(n);
			if (!encosta(EspantalhoBlock.PLACA, "north", "espantalho_lower", "espantalho_upper"))
				soltos.append("placa");
			if (!encosta(EspantalhoBlock.PAPEL, "north", "espantalho_lower", "espantalho_upper_bilhete"))
				soltos.append("papel");
			return soltos.toString();
		}), "as medidas escritas nas classes encostam no desenho");

		palco.conferirIgual("", palco.noServidor(p -> {
			final StringBuilder ruins = new StringBuilder();
			for (BlocoDoTerreiro b : todos())
				for (BlockState e : b.getStateDefinition().getPossibleStates()) {
					final AABB c = e.getCollisionShape(p.level(), aqui).bounds();
					if (c.minX < 0 || c.minY < 0 || c.minZ < 0 || c.maxX > 1 || c.maxY > 1 || c.maxZ > 1 || e.canOcclude()
							|| e.getLightBlock() != (e.getValue(BlocoDoTerreiro.WATERLOGGED) ? 1 : 0)) // debaixo d'água, a luz perde o que perderia na água
						ruins.append(e).append(' ');
				}
			return ruins.toString();
		}), "a colisão não passa do próprio bloco e a luz atravessa");

		// quem anda encostado no poleiro, por baixo das varas, passa
		palco.fazerNoServidor(p -> por(p.level(), aqui, PoleiroBlock.POLEIRO, Direction.NORTH));
		for (int lado : new int[] {-1, 1}) {
			palco.comando("tp @p " + (20.5 + 0.85 * lado) + " -60 18 0 0");
			palco.esperar(5);
			palco.contexto.getInput().holdKeyFor(InputConstants.KEY_W, 25);
			palco.conferir(palco.noServidor(p -> p.getZ() > 21.5), "passa encostado no poleiro, do lado " + (lado < 0 ? "oeste" : "leste"));
		}
		palco.fazerNoServidor(p -> p.level().removeBlock(aqui, false));

		// receitas: as três de madeira e palha; cadeira não tem
		palco.conferirIgual("poleiro escada_galinheiro espantalho ", palco.noServidor(p -> {
			final StringBuilder tem = new StringBuilder();
			for (BlocoDoTerreiro b : todos())
				if (p.level().getServer().getRecipeManager().getRecipes().stream().anyMatch(r -> r.id().identifier().getPath().equals(nome(b))))
					tem.append(nome(b)).append(' ');
			return tem.toString();
		}), "só os três blocos altos têm receita");
		palco.fazerNoServidor(p -> p.getInventory().add(new ItemStack(Items.HAY_BLOCK)));
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> altos().stream().allMatch(b -> p.getRecipeBook().contains(
				net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, GaletocraftMod.id(nome(b))))))),
				"pegar feno mostra as três receitas no livro");
		palco.conferirIgual("", palco.noCliente(mc -> {
			final StringBuilder faltam = new StringBuilder();
			for (BlocoDoTerreiro b : todos())
				if (!net.minecraft.locale.Language.getInstance().has(b.getDescriptionId()))
					faltam.append(b.getDescriptionId()).append(' ');
			return faltam.toString();
		}), "todos têm nome");
		palco.log(palco.noCliente(mc -> todos().stream().map(b -> b.getName().getString()).toList().toString()));
	}

	/** Há, nos modelos (o de baixo e o de cima), uma peça cuja face {@code lado} passa a menos de meio pixel do ponto? */
	private static boolean encosta(Vec3 ponto, String lado, String... modelos) {
		for (int andar = 0; andar < modelos.length; andar++) {
			final JsonObject modelo = JsonParser.parseReader(new InputStreamReader(
					BlocosCena.class.getResourceAsStream("/assets/galetocraft/models/block/" + modelos[andar] + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
			for (JsonElement e : modelo.getAsJsonArray("elements")) {
				final JsonObject peca = e.getAsJsonObject();
				final Vector3f p = new Vector3f((float) ponto.x, (float) ponto.y - andar, (float) ponto.z).mul(16);
				if (peca.has("rotation")) { // o ponto vai para a peça ainda sem o giro
					final JsonObject r = peca.getAsJsonObject("rotation");
					final Vector3f eixo = vetor(r.getAsJsonArray("origin"));
					new Quaternionf().rotationZYX(Mth.DEG_TO_RAD * r.get("z").getAsFloat(), Mth.DEG_TO_RAD * r.get("y").getAsFloat(), Mth.DEG_TO_RAD * r.get("x").getAsFloat())
							.conjugate().transform(p.sub(eixo)).add(eixo);
				}
				final Vector3f de = vetor(peca.getAsJsonArray("from")).sub(0.5f, 0.5f, 0.5f), ate = vetor(peca.getAsJsonArray("to")).add(0.5f, 0.5f, 0.5f);
				final float daFace = lado.equals("up") ? ate.y - 0.5f - p.y : p.z - de.z - 0.5f;
				if (peca.getAsJsonObject("faces").has(lado) && Math.abs(daFace) < 0.5f && p.x > de.x && p.y > de.y && p.z > de.z && p.x < ate.x && p.y < ate.y && p.z < ate.z)
					return true;
			}
		}
		return false;
	}

	private static Vector3f vetor(JsonArray a) {
		return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat());
	}

	/** Põe o bloco pronto, virado para {@code frente}, com a metade de cima. */
	private static void por(ServerLevel mundo, BlockPos onde, BlocoDoTerreiro bloco, Direction frente) {
		final BlockState estado = bloco.defaultBlockState().setValue(BlocoDoTerreiro.FACING, frente);
		mundo.setBlockAndUpdate(onde, estado);
		bloco.setPlacedBy(mundo, onde, estado, null, ItemStack.EMPTY);
	}

	/** O jogador clica no chão com o bloco na mão. Devolve se ele entrou. */
	private static boolean porNaMao(ServerPlayer p, Block bloco, BlockPos onde) {
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(bloco));
		p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atBottomCenterOf(onde), Direction.UP, onde.below(), false));
		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		return p.level().getBlockState(onde).is(bloco);
	}

	private static boolean inteiro(Level mundo, BlockPos baixo, Block bloco) {
		final BlockState a = mundo.getBlockState(baixo), b = mundo.getBlockState(baixo.above());
		return a.is(bloco) && b.is(bloco) && a.getValue(BlocoAlto.HALF) == DoubleBlockHalf.LOWER && b.getValue(BlocoAlto.HALF) == DoubleBlockHalf.UPPER;
	}

	private static String quebrar(ServerPlayer p, Block bloco, BlockPos baixo, BlockPos onde) {
		p.gameMode.destroyBlock(onde);
		return sobrou(p, bloco, baixo);
	}

	/** O que ficou no lugar do bloco, e quantos itens dele caíram (que são recolhidos). */
	private static String sobrou(ServerPlayer p, Block bloco, BlockPos baixo) {
		final boolean nada = !p.level().getBlockState(baixo).is(bloco) && !p.level().getBlockState(baixo.above()).is(bloco);
		return (nada ? "some" : "ficou pedaço") + ", " + itens(p, bloco, baixo) + " item";
	}

	private static int itens(ServerPlayer p, Block bloco, BlockPos perto) {
		int n = 0;
		for (ItemEntity i : p.level().getEntitiesOfClass(ItemEntity.class, new AABB(perto).inflate(5), i -> i.getItem().is(bloco.asItem()))) {
			n += i.getItem().getCount();
			i.discard();
		}
		return n;
	}
}
