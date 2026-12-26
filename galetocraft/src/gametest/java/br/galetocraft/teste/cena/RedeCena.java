package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import br.galetocraft.casa.Cochilo;
import br.galetocraft.casa.Colo;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.RedeBlock;
import br.galetocraft.casa.RedeBlock.Parte;
import br.galetocraft.vila.Oficio;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.jogador.PenaQueVolta;
import br.galetocraft.mestre.AssentoEntity;
import br.galetocraft.teste.mixin.GuiAcesso;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import br.galetocraft.captura.EquipeTreinador;
import net.minecraft.client.CameraType;
import net.minecraft.client.Options;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A rede: pendurar entre dois postes (e só com três lugares livres), cair quando falta um apoio, sentar de dia, dormir de noite sem mudar o
 * lugar de renascer, e o galeto pequeno que se ajeita junto e depois volta para onde estava. GALETO_REDE=por,dia,noite,fotos roda só algumas.
 */
public final class RedeCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_REDE", "").split(","));
	private static final int Y = -60;
	/** Os dois postes ficam em x = 6 e x = 10; o meio da rede, em x = 8. */
	private static final BlockPos OESTE = new BlockPos(6, Y, 0), LESTE = new BlockPos(10, Y, 0), MEIO = new BlockPos(8, Y, 0);
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule minecraft:advance_time false");
		parte("por", this::por);
		parte("dia", this::dia);
		parte("noite", this::noite);
		parte("fotos", this::fotos);
		limparLugar();
		palco.comando("clear @p");
		palco.comando("gamerule minecraft:advance_time true");
		palco.limpar();
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.limpar();
		palco.comando("clear @p");
		limparLugar();
		acao.run();
	}

	private void limparLugar() {
		palco.comando("fill 0 -60 -6 16 -54 8 air");
		palco.comando("kill @e[type=item]");
	}

	// ---------------------------------------------------------------- ajudas

	private void postes(Block bloco, BlockPos... onde) {
		palco.fazerNoServidor(p -> {
			for (BlockPos b : onde)
				for (int i = 0; i < 2; i++)
					p.level().setBlockAndUpdate(b.above(i), bloco.defaultBlockState());
		});
	}

	/** Fica em pé aqui, olha para este ponto e clica com o que tem na mão. Devolve se a mira estava neste bloco. */
	private boolean clicar(Vec3 pes, Vec3 alvo, BlockPos bloco) {
		palco.fazerNoCliente(mc -> mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.empty(), false));
		palco.fazerNoServidor(p -> {
			p.teleportTo(pes.x, pes.y, pes.z);
			p.lookAt(EntityAnchorArgument.Anchor.EYES, alvo);
			p.connection.teleport(pes.x, pes.y, pes.z, p.getYRot(), p.getXRot());
		});
		palco.esperar(4); // até a tela responder ao salto, o servidor não atende clique
		final boolean nele = palco.esperarAte(30, () -> palco.noCliente(mc -> mc.hitResult instanceof BlockHitResult b && b.getBlockPos().equals(bloco)));
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(6);
		return nele;
	}

	private boolean noPoste(BlockPos poste, Direction face) {
		final Vec3 lado = Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.13);
		return clicar(new Vec3(8.5, Y, 2.4), Vec3.atBottomCenterOf(poste).add(lado).add(0, 0.5, 0), poste);
	}

	/** O que há em cada lugar da fila, do oeste para o leste: "pe:east" e assim por diante. */
	private List<String> fila() {
		return palco.noServidor(p -> List.of(7, 8, 9).stream().map(x -> p.level().getBlockState(new BlockPos(x, Y, 0)))
				.map(b -> b.getBlock() instanceof RedeBlock ? b.getValue(RedeBlock.PARTE).getSerializedName() + ":" + b.getValue(RedeBlock.FACING).getSerializedName() : "nada").toList());
	}

	private int redes() {
		return palco.noServidor(p -> p.getInventory().countItem(RedeBlock.REDE.asItem()));
	}

	private int noChao() {
		return palco.noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, new AABB(MEIO).inflate(8), i -> i.getItem().is(RedeBlock.REDE.asItem())).stream().mapToInt(i -> i.getItem().getCount()).sum());
	}

	private String naBarra() {
		return palco.noCliente(mc -> ((GuiAcesso) mc.gui).galetocraft$aviso() == null ? "" : ((GuiAcesso) mc.gui).galetocraft$aviso().getString());
	}

	private void pendurar() {
		postes(Blocks.SPRUCE_FENCE, OESTE, LESTE);
		palco.fazerNoServidor(p -> RedeBlock.estender(p.level(), MEIO, Direction.WEST));
		palco.esperar(3);
	}

	private String onde(GaloEntity g) {
		return g == null ? "nenhum" : g.especie() + " em " + g.position();
	}

	private boolean sentado() {
		return palco.noServidor(p -> p.getVehicle() instanceof AssentoEntity a && a.blockPosition().equals(MEIO));
	}

	// ---------------------------------------------------------------- pendurar e cair

	private void por() {
		palco.comando("give @p galetocraft:rede 3");
		// sem o outro poste, ou longe demais, ela não vai
		postes(Blocks.SPRUCE_FENCE, OESTE);
		noPoste(OESTE, Direction.EAST);
		palco.conferirIgual(List.of("nada", "nada", "nada"), fila(), "com um poste só ela não se pendura");
		palco.conferirIgual(Textos.s("rede.sem_lugar"), naBarra(), "e diz do que precisa");
		postes(Blocks.SPRUCE_FENCE, LESTE.east());
		noPoste(OESTE, Direction.EAST);
		palco.conferirIgual(List.of("nada", "nada", "nada"), fila(), "com quatro lugares livres também não");
		palco.conferirIgual(3, redes(), "e não gasta a rede");
		palco.comando("setblock 11 -60 0 air");
		palco.comando("setblock 11 -59 0 air");

		// com três, pela ponta
		postes(Blocks.SPRUCE_FENCE, LESTE);
		palco.conferir(noPoste(OESTE, Direction.EAST), "a mira está no poste");
		palco.conferir(List.of(List.of("pe:east", "meio:east", "cabeca:east"), List.of("cabeca:west", "meio:west", "pe:west")).contains(fila()), "entre dois postes com três lugares ela se estica: " + fila());
		palco.conferirIgual(2, redes(), "e gasta uma");
		palco.contexto.getInput().resizeWindow(1600, 900);
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		Vitrines.olhar(palco, Vec3.atBottomCenterOf(MEIO).add(0, 0.6, 0), 2.6, 200, 1.3);
		palco.esperar(10);
		palco.foto("pendurada");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.contexto.getInput().resizeWindow(854, 480);
		// tirou um poste: cai inteira, um item só
		palco.comando("gamemode survival @p");
		palco.comando("setblock 10 -60 0 air destroy");
		palco.esperar(5);
		palco.conferirIgual(List.of("nada", "nada", "nada"), fila(), "sem um dos postes ela cai inteira");
		palco.conferirIgual(1, noChao(), "e larga uma rede só");
		palco.comando("kill @e[type=item]");
		// pela frente do poste, que é onde se clica sem pensar: ela acha o vão, para um lado e para o outro
		palco.comando("give @p galetocraft:rede 2");
		postes(Blocks.SPRUCE_FENCE, LESTE);
		for (BlockPos poste : List.of(OESTE, LESTE)) {
			palco.conferir(clicar(new Vec3(8.5, Y, 3.4), Vec3.atBottomCenterOf(poste).add(0, 0.5, 0.12), poste), "a mira está na frente do poste");
			palco.conferir(!fila().contains("nada"), "clicando na frente do poste ela também se estica: " + fila());
			palco.comando("setblock 8 -60 0 air");
		}
		palco.comando("kill @e[type=item]");
		// pelo chão, no meio do vão, e quebrada pela ponta
		postes(Blocks.SPRUCE_FENCE, LESTE);
		clicar(new Vec3(8.5, Y, 2.4), new Vec3(8.5, Y, 0.5), MEIO.below());
		palco.conferir(!fila().contains("nada"), "clicando no chão entre os postes também: " + fila());
		palco.fazerNoServidor(p -> p.gameMode.destroyBlock(MEIO.west()));
		palco.esperar(5);
		palco.conferirIgual(List.of("nada", "nada", "nada"), fila(), "quebrar uma ponta desfaz a rede toda");
		palco.conferirIgual(1, noChao(), "e larga uma só");
		palco.comando("kill @e[type=item]");
		// no criativo, nada cai
		pendurar();
		palco.comando("gamemode creative @p");
		palco.fazerNoServidor(p -> p.gameMode.destroyBlock(MEIO.east()));
		palco.esperar(5);
		palco.conferirIgual(List.of("nada", "nada", "nada"), fila(), "no criativo ela também sai inteira");
		palco.conferirIgual(0, noChao(), "sem largar nada");
		palco.comando("gamemode survival @p");
		// troncos, muros e paredes seguram; folha e vidraça não
		for (Block apoio : List.of(Blocks.OAK_LOG, Blocks.COBBLESTONE_WALL, Blocks.STONE_BRICKS, Blocks.MUD_BRICKS)) {
			palco.comando("fill 6 -60 0 10 -59 0 air");
			postes(apoio, OESTE, LESTE);
			clicar(new Vec3(8.5, Y, 2.4), new Vec3(8.5, Y, 0.5), MEIO.below());
			palco.conferir(!fila().contains("nada"), apoio.getName().getString() + " segura a rede");
			palco.comando("give @p galetocraft:rede 1");
		}
		for (Block fraco : List.of(Blocks.OAK_LEAVES, Blocks.GLASS_PANE)) {
			palco.comando("fill 6 -60 0 10 -59 0 air");
			postes(fraco, OESTE, LESTE);
			clicar(new Vec3(8.5, Y, 2.4), new Vec3(8.5, Y, 0.5), MEIO.below());
			palco.conferirIgual(List.of("nada", "nada", "nada"), fila(), fraco.getName().getString() + " não segura");
		}
		// quem cai nela quica
		palco.comando("fill 6 -60 0 10 -59 0 air");
		palco.comando("clear @p");
		pendurar();
		palco.comando("tp @p 8.5 -56 0.5");
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> p.getDeltaMovement().y > 0.2 || p.getY() < -58 && !p.onGround() && p.getKnownMovement().y > 0.1)), "quem cai nela quica");
	}

	// ---------------------------------------------------------------- de dia

	private void levantar() {
		palco.contexto.getInput().holdKeyFor((Options o) -> o.keyShift, 4);
		palco.esperarAte(20, () -> palco.noServidor(p -> !p.isPassenger()));
		palco.esperar(6);
	}

	/** Quantas cópias deste galeto há por perto (o que não é de ninguém não conta). */
	private int copias() {
		final List<String> perto = palco.noServidor(p -> p.level().getEntitiesOfClass(GaloEntity.class, new AABB(MEIO).inflate(12), g -> true).stream()
				.map(g -> g.papel() + ":" + onde(g) + (g == Cochilo.testeJunto(p) ? " (na rede)" : "") + " há " + g.tickCount + " ticks").toList());
		if (!perto.isEmpty())
			palco.log("por perto: " + perto);
		return (int) perto.stream().filter(g -> !g.startsWith("MATO")).count();
	}

	private void dia() {
		final List<UUID> meus = palco.bando("castoroco:35", "frankoco:30", "vagalo:20");
		pendurar();
		palco.comando("time set noon");
		palco.fazerNoServidor(p -> ColoEMontaria.porNoBraco(p, EquipeTreinador.de(p).achar(meus.get(0))));
		palco.esperar(10);
		palco.conferir(palco.noServidor(ColoEMontaria::noBraco), "o Castorocó vai no braço");
		palco.conferir(clicar(new Vec3(8.5, Y, 2.4), new Vec3(8.5, Y + 0.5, 0.6), MEIO), "a mira está na rede");
		palco.conferir(sentado(), "de dia, quem clica se senta nela");
		palco.conferirIgual(Direction.SOUTH, palco.noServidor(p -> Direction.fromYRot(p.getYRot())), "com as pernas para o lado de onde veio");
		palco.conferirIgual("castoroco", palco.noServidor(p -> Cochilo.testeJunto(p) == null ? "" : Cochilo.testeJunto(p).especie()), "e o que estava no braço se deita ao lado");
		palco.conferir(palco.noServidor(p -> Cochilo.testeJunto(p).isDormindo()), "ele dorme");
		palco.conferir(palco.noServidor(p -> Colo.de(p) == null), "o braço fica livre");
		palco.esperar(30);
		palco.conferirIgual(1, copias(), "um corpo só: " + palco.noServidor(p -> onde(Cochilo.testeJunto(p))));
		palco.contexto.getInput().resizeWindow(1600, 900);
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		Olhar.deFora(palco, 160, 12, 3.2);
		palco.foto("sentado");
		Olhar.deFora(palco, -120, 25, 3.2);
		palco.foto("sentado_de_lado");
		Olhar.deDentro(palco);
		palco.foto("sentado_por_dentro");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.contexto.getInput().resizeWindow(854, 480);
		levantar();
		palco.conferir(palco.esperarAte(30, () -> palco.noServidor(ColoEMontaria::noBraco)), "quando me levanto ele volta para o braço");
		palco.conferirIgual(0, copias(), "e não sobra corpo nenhum");
		palco.conferir(palco.noServidor(p -> p.onGround() && p.position().distanceTo(Vec3.atBottomCenterOf(MEIO)) < 2.5), "fico em pé ao lado da rede");

		// quem anda ao lado volta a andar ao lado
		palco.fazerNoServidor(p -> ColoEMontaria.porAoLado(p, EquipeTreinador.de(p).achar(meus.get(2))));
		palco.esperar(20);
		clicar(new Vec3(8.5, Y, -1.4), new Vec3(8.5, Y + 0.5, 0.4), MEIO);
		palco.conferirIgual(Direction.NORTH, palco.noServidor(p -> Direction.fromYRot(p.getYRot())), "pelo outro lado, as pernas ficam para lá");
		palco.conferirIgual("vagalo", palco.noServidor(p -> Cochilo.testeJunto(p) == null ? "" : Cochilo.testeJunto(p).especie()), "quem andava ao lado também se deita");
		palco.conferirIgual(1, copias(), "um corpo só");
		levantar();
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> ColoEMontaria.aoLado(p) != null && ColoEMontaria.corpo(p) != null)), "e volta a andar ao lado");
		palco.fazerNoServidor(ColoEMontaria::recolher);

		// ninguém fora: o primeiro pequeno do Bando vem só para isso
		clicar(new Vec3(8.5, Y, 2.4), new Vec3(8.5, Y + 0.5, 0.6), MEIO);
		palco.conferirIgual("castoroco", palco.noServidor(p -> Cochilo.testeJunto(p) == null ? "" : Cochilo.testeJunto(p).especie()), "sem ninguém fora, vem o primeiro pequeno do Bando");
		// a noite chega com a pessoa sentada: outro clique e ela se deita
		palco.comando("time set midnight");
		palco.esperarAte(60, () -> palco.noServidor(p -> p.level().isDarkOutside()));
		palco.fazerNoServidor(p -> p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(MEIO), Direction.UP, MEIO, false)));
		palco.conferir(palco.noServidor(p -> p.isSleeping() && !p.isPassenger()), "anoiteceu com a pessoa sentada: outro clique e ela se deita");
		palco.fazerNoServidor(p -> p.stopSleepInBed(true, true));
		palco.comando("time set noon");
		palco.esperar(10);
		palco.conferirIgual(0, copias(), "levantou, o galeto volta para o Bando");
		palco.fazerNoCliente(mc -> mc.setScreen(null));

		// só grandes no Bando: a rede é só da pessoa
		palco.bando("frankoco:30", "cabacoco:30");
		clicar(new Vec3(8.5, Y, 2.4), new Vec3(8.5, Y + 0.5, 0.6), MEIO);
		palco.conferir(sentado() && palco.noServidor(p -> Cochilo.testeJunto(p) == null), "os grandes não deitam nela");
		palco.comando("setblock 6 -60 0 air");
		palco.esperar(5);
		palco.conferir(palco.noServidor(p -> !p.isPassenger()), "a rede caiu: quem estava sentado se levanta");
	}

	// ---------------------------------------------------------------- de noite

	private void noite() {
		palco.bando("vagalo:20", "castoroco:35");
		pendurar();
		palco.fazerNoCliente(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		palco.comando("spawnpoint @p 2 -60 2");
		final Object antes = palco.noServidor(p -> p.getRespawnConfig() == null ? "" : p.getRespawnConfig().respawnData().pos());
		palco.comando("time set midnight");
		palco.esperarAte(60, () -> palco.noServidor(p -> p.level().isDarkOutside()));
		palco.comando("gamerule minecraft:advance_time true");
		// pela ponta do pé, a mais longe da cabeceira
		palco.conferir(clicar(new Vec3(9.6, Y, 2.2), new Vec3(9.3, Y + 0.6, 0.6), LESTE.west()), "a mira está na ponta da rede");
		palco.conferir(palco.noServidor(p -> p.isSleeping() && p.getSleepingPos().orElse(BlockPos.ZERO).equals(MEIO)), "de noite, quem clica se deita");
		palco.conferirIgual("vagalo", palco.noServidor(p -> Cochilo.testeJunto(p) == null ? "" : Cochilo.testeJunto(p).especie()), "com o galeto no colo");
		palco.esperar(10);
		palco.log("a pessoa em " + palco.noServidor(p -> p.position()) + ", na tela em " + palco.noCliente(mc -> mc.player.position()) + ", ele em "
				+ palco.noServidor(p -> onde(Cochilo.testeJunto(p))));
		final Vec3 la = palco.noCliente(mc -> mc.player.position()), ca = palco.noServidor(p -> p.position());
		palco.conferir(la.distanceTo(ca) < 0.05, "no mesmo lugar no servidor e na tela");
		palco.contexto.getInput().resizeWindow(1600, 900);
		palco.foto("dormindo_por_dentro");
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.conferirIgual(antes, palco.noServidor(p -> p.getRespawnConfig() == null ? "" : p.getRespawnConfig().respawnData().pos()), "o lugar de renascer não muda");
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> !p.isSleeping())), "a noite passa");
		palco.esperar(5);
		palco.conferir(palco.noServidor(p -> p.level().isBrightOutside()), "amanheceu");
		palco.conferir(palco.noServidor(p -> p.position().distanceTo(Vec3.atBottomCenterOf(MEIO)) < 2.5 && Math.abs(p.getY() - Y) < 0.1), "acordo em pé ao lado: " + palco.noServidor(p -> p.position()));
		palco.conferirIgual(0, copias(), "e o galeto já se levantou");
		// a pessoa dormiu sem Pena: de manhã o primeiro do Bando traz outra, como na cama
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(PenaQueVolta::temPena) || !palco.noServidor(p -> p.level()
				.getEntitiesOfClass(ItemEntity.class, new AABB(MEIO).inflate(6), i -> i.getItem().is(ModItens.PENA_CAPTURA))).isEmpty()),
				"quem dormiu na rede sem a Pena recebe a visita que traz outra");
		palco.comando("give @p galetocraft:pena_captura");
		palco.conferir(palco.esperarAte(200, () -> copias() == 0), "e a visita vai embora");
		palco.comando("gamerule minecraft:advance_time false");
		// a rede cai com a pessoa dormindo
		palco.comando("time set midnight");
		palco.esperarAte(60, () -> palco.noServidor(p -> p.level().isDarkOutside()));
		clicar(new Vec3(8.5, Y, 2.4), new Vec3(8.5, Y + 0.5, 0.6), MEIO);
		palco.conferir(palco.noServidor(p -> p.isSleeping()), "deito de novo");
		palco.comando("setblock 6 -60 0 air");
		palco.conferir(palco.esperarAte(10, () -> palco.noServidor(p -> !p.isSleeping())), "a rede caiu: acordo");
		palco.esperar(3);
		palco.conferirIgual(0, copias(), "e o galeto volta para o Bando");
		palco.comando("time set noon");
	}

	// ---------------------------------------------------------------- as fotos para aprovar

	private void fotos() {
		palco.comando("gamemode spectator @p");
		palco.comando("weather clear");
		palco.fazerNoServidor(p -> {
			final ServerLevel m = p.level();
			// duas árvores, com a rede no meio, e um poleiro atrás
			for (BlockPos b : List.of(OESTE, LESTE)) {
				for (int i = 0; i < 5; i++)
					m.setBlockAndUpdate(b.above(i), Blocks.JUNGLE_LOG.defaultBlockState());
				for (int x = -2; x <= 2; x++)
					for (int z = -2; z <= 2; z++)
						for (int y = 4; y <= 6; y++)
							if (Math.abs(x) + Math.abs(z) + (y - 4) * 2 <= 4 && m.getBlockState(b.offset(x, y, z)).isAir())
								m.setBlock(b.offset(x, y, z), Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 2);
			}
			RedeBlock.estender(m, MEIO, Direction.WEST);
			m.setBlock(new BlockPos(12, Y, 2), Blocks.LANTERN.defaultBlockState(), 2);
			for (int[] f : new int[][] { { 4, 2 }, { 11, -2 }, { 7, -3 } })
				m.setBlock(new BlockPos(f[0], Y, f[1]), Blocks.FERN.defaultBlockState(), 2);
		});
		palco.esperar(10); // a tela precisa conhecer a rede antes de alguém se deitar nela
		palco.fazerNoServidor(p -> {
			final ServerLevel m = p.level();
			final var gente = Vitrines.gente(m, Oficio.values()[0], 4, Vec3.atBottomCenterOf(MEIO), 0);
			gente.startSleeping(MEIO);
			final GaloEntity c = Vitrines.galeto(m, "castoroco", Vec3.atLowerCornerOf(MEIO).add(0.86, 0.94, 0.5), 90, 1);
			c.setNoGravity(true);
			c.setDormindo(true);
		});
		palco.esperar(40);
		palco.contexto.getInput().resizeWindow(1600, 900);
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		final Vec3 alvo = Vec3.atBottomCenterOf(MEIO).add(0, 0.8, 0);
		Vitrines.olhar(palco, alvo, 3.4, 180, 1.3);
		palco.esperar(10);
		palco.foto("com_gente_frente");
		Vitrines.olhar(palco, alvo, 3.2, 135, 1.9);
		palco.esperar(6);
		palco.foto("com_gente_quina");
		Vitrines.olhar(palco, alvo.add(0, 0.3, 0), 6.5, 200, 1.2);
		palco.esperar(6);
		palco.foto("com_gente_longe");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.semNinguem();
		palco.comando("kill @e[type=!player]");
		// o item na mão e no inventário
		palco.comando("gamemode creative @p");
		palco.comando("item replace entity @p weapon.mainhand with galetocraft:rede");
		palco.comando("tp @p 8.5 -60 4.5 180 10");
		palco.esperar(20);
		palco.foto("na_mao");
		palco.fazerNoCliente(mc -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
		palco.esperar(5);
		palco.foto("no_inventario");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}
}
