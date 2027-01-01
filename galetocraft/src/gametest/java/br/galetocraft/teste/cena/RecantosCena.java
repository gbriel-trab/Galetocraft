package br.galetocraft.teste.cena;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import br.galetocraft.casa.AcessoPoleiro;
import br.galetocraft.casa.Jornada;
import br.galetocraft.casa.Jornadas;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.client.tela.TelaAtlas;
import br.galetocraft.client.tela.TelaDaCasa;
import br.galetocraft.client.tela.TelaMarco;
import br.galetocraft.client.tela.TelaTurma;
import br.galetocraft.client.tela.TelaViagem;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.regiao.Andancas;
import br.galetocraft.regiao.MarcoBlock;
import br.galetocraft.regiao.MarcoMemoria;
import br.galetocraft.regiao.Regioes;
import br.galetocraft.trabalho.base.RecantosDaBase;
import br.galetocraft.trabalho.base.PostosDaBase;

/** Os recantos no mundo: cinco cantos em volta do poleiro, cada um com a cara de uma região, montados com blocos de verdade. */
public final class RecantosCena implements CenaNoJogo {
	private static final BlockPos CASA = new BlockPos(0, -60, 0);
	/** Um recanto: a região, onde está o marco e o que se monta em volta dele (comandos, com ~ contado do marco). */
	private record Canto(String regiao, BlockPos marco, List<String> blocos) {}

	private static final List<Canto> CANTOS = List.of(
			new Canto("bosque", new BlockPos(14, -60, 0), List.of("fill ~-4 ~-1 ~-4 ~4 ~-1 ~4 grass_block", "fill ~3 ~ ~-3 ~3 ~4 ~-3 cherry_log", "fill ~1 ~4 ~-5 ~5 ~5 ~-1 cherry_leaves[persistent=true]",
					"fill ~2 ~6 ~-4 ~4 ~6 ~-2 cherry_leaves[persistent=true]", "setblock ~3 ~4 ~-3 cherry_log", "fill ~-4 ~ ~3 ~-4 ~1 ~3 birch_log", "setblock ~-4 ~2 ~3 bee_nest", "setblock ~-1 ~ ~-2 pink_petals[flower_amount=4]",
					"setblock ~1 ~ ~2 pink_petals[flower_amount=3]", "setblock ~2 ~ ~1 pink_petals[flower_amount=4]", "setblock ~-2 ~ ~1 pink_petals[flower_amount=2]", "setblock ~-3 ~ ~-1 pink_petals[flower_amount=4]", "setblock ~4 ~ ~2 pink_petals[flower_amount=3]")),
			new Canto("neve", new BlockPos(0, -60, -14), List.of("fill ~-4 ~-1 ~-4 ~4 ~-1 ~4 snow_block", "fill ~-4 ~-1 ~-2 ~-1 ~-1 ~1 ice", "fill ~2 ~ ~-4 ~4 ~ ~-3 snow_block", "fill ~3 ~1 ~-4 ~4 ~1 ~-4 packed_ice", "setblock ~4 ~2 ~-4 blue_ice",
					"setblock ~-4 ~ ~-4 packed_ice", "setblock ~-4 ~1 ~-4 blue_ice", "setblock ~-3 ~ ~-4 snow[layers=3]", "setblock ~2 ~ ~1 snow[layers=2]", "setblock ~4 ~ ~ snow[layers=4]")),
			new Canto("brejo", new BlockPos(-14, -60, 0), List.of("fill ~-4 ~-1 ~-4 ~4 ~-1 ~4 mud", "fill ~-4 ~-1 ~-3 ~-1 ~-1 ~2 water", "setblock ~-3 ~ ~-2 lily_pad", "setblock ~-2 ~ ~1 lily_pad", "setblock ~-4 ~ ~ lily_pad",
					"setblock ~ ~ ~-3 sugar_cane", "setblock ~ ~1 ~-3 sugar_cane", "setblock ~ ~-1 ~-3 grass_block", "setblock ~2 ~-1 ~2 grass_block", "setblock ~2 ~ ~2 firefly_bush", "setblock ~3 ~-1 ~-2 grass_block", "setblock ~3 ~ ~-2 blue_orchid",
					"fill ~4 ~ ~3 ~4 ~2 ~3 mangrove_log", "fill ~3 ~3 ~2 ~5 ~4 ~4 mangrove_leaves[persistent=true]")),
			new Canto("nether", new BlockPos(0, -60, 15), List.of("fill ~-4 ~-1 ~-4 ~4 ~-1 ~4 netherrack", "fill ~-4 ~-1 ~2 ~-1 ~-1 ~4 crimson_nylium", "fill ~3 ~ ~3 ~3 ~3 ~3 crimson_stem", "fill ~2 ~4 ~2 ~4 ~4 ~4 nether_wart_block", "setblock ~3 ~5 ~3 nether_wart_block",
					"setblock ~2 ~3 ~3 shroomlight", "setblock ~4 ~4 ~2 shroomlight", "setblock ~-3 ~-1 ~-3 magma_block", "setblock ~2 ~-1 ~-2 magma_block", "setblock ~-3 ~ ~3 crimson_fungus", "setblock ~-2 ~ ~4 crimson_roots", "setblock ~-3 ~ ~ soul_campfire")),
			new Canto("mar_quente", new BlockPos(13, -60, 13), List.of("fill ~-4 ~-1 ~-4 ~4 ~-1 ~4 sand", "fill ~-4 ~-2 ~-4 ~-1 ~-2 ~3 sand", "fill ~-4 ~-1 ~-4 ~-1 ~-1 ~3 water", "setblock ~-4 ~-1 ~-3 tube_coral_block", "setblock ~-3 ~-1 ~-3 brain_coral_block",
					"setblock ~-4 ~-1 ~1 fire_coral_block", "setblock ~-4 ~ ~-3 horn_coral_block", "setblock ~-2 ~-1 ~2 bubble_coral_block", "setblock ~3 ~ ~2 turtle_egg[eggs=3]", "fill ~4 ~ ~-3 ~4 ~4 ~-3 jungle_log", "fill ~2 ~5 ~-3 ~5 ~5 ~-3 jungle_leaves[persistent=true]",
					"fill ~4 ~5 ~-5 ~4 ~5 ~-1 jungle_leaves[persistent=true]")));
	private static final List<String> QUEM = List.of("taturico:30", "axococo:27", "castoroco:35", "pirococo:33", "vagalo:25", "mariposoco:8", "quetzalcoco:12", "garnaparte:6", "tartugalo:9", "libeloco:10", "taturico:4");
	private static final String SO = System.getenv().getOrDefault("GALETO_RECANTOS", "");
	private Palco palco;

	private static boolean parte(String nome) {
		return SO.isEmpty() || List.of(SO.split(",")).contains(nome);
	}

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		palco.acordar(22);
		montar();
		if (parte("fotos"))
			fotos();
		if (parte("telas"))
			telas();
		if (parte("vida"))
			vida();
		if (parte("pessoal"))
			pessoal();
		if (parte("viagem"))
			viagem();
		if (parte("visita"))
			visita();
		palco.comando("fill -22 -60 -22 22 -50 22 air");
		palco.comando("fill -22 -63 -22 22 -62 22 dirt");
		palco.comando("fill -22 -61 -22 22 -61 22 grass_block");
		palco.fazerNoServidor(p -> {
			p.setAttached(Moradores.TIPO, Map.of());
			p.removeAttached(Plumas.TIPO);
			Andancas.testeGuardar(p, Set.of());
		});
		palco.comando("kill @e[type=item]");
		palco.comando("clear @p");
		palco.limpar();
	}

	// ---------------------------------------------------------------- atalhos

	private static PoleiroMemoria casa(ServerPlayer p) {
		return (PoleiroMemoria) p.level().getBlockEntity(CASA);
	}

	private static MarcoMemoria marco(ServerPlayer p, String regiao) {
		return (MarcoMemoria) p.level().getBlockEntity(CANTOS.stream().filter(c -> c.regiao().equals(regiao)).findFirst().orElseThrow().marco());
	}

	private static List<GaloEntity> corpos(ServerPlayer p) {
		return Moradores.testeCorpos(casa(p));
	}

	private void olhar(Vec3 olho, Vec3 alvo) {
		final Vec3 d = alvo.subtract(olho);
		palco.comando(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f", olho.x, olho.y - 1.62, olho.z, Math.toDegrees(Math.atan2(-d.x, d.z)),
				-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))));
		palco.esperar(4);
	}

	private void em(BlockPos onde, String comando) {
		palco.comando("execute positioned " + onde.getX() + " " + onde.getY() + " " + onde.getZ() + " run " + comando);
	}

	/** A base neste nível, sem esperar as metas. */
	private void nivel(int qual) {
		palco.fazerNoServidor(p -> casa(p).base(casa(p).base().noNivel(qual)));
	}

	private String estrelas() {
		return palco.noServidor(p -> String.join(" ", CANTOS.stream().map(c -> {
			final MarcoMemoria m = marco(p, c.regiao());
			return m == null ? c.regiao() + ":sem" : c.regiao() + ":" + (m.regiao() == null ? "?" : m.regiao().id()) + "/" + m.estrelas() + m.tem() + m.lugar();
		}).toList()));
	}

	// ---------------------------------------------------------------- montar

	private void montar() {
		palco.comando("gamemode creative @p");
		palco.comando("tp @p 0.5 -60 5.5 180 0");
		palco.comando("gamerule advance_time false");
		palco.comando("time set 4000");
		palco.fazerNoServidor(p -> {
			p.setAttached(Plumas.TIPO, Plumas.MESTRES);
			p.setAttached(Moradores.TIPO, Map.of());
		});
		palco.bando(QUEM.toArray(String[]::new));
		palco.conferir(palco.noServidor(p -> PostosCena.por(p, PoleiroBlock.POLEIRO, CASA, 0) && casa(p).ehDe(p)), "o poleiro é do jogador");
		palco.fazerNoServidor(p -> br.galetocraft.captura.EquipeTreinador.de(p).equipe().forEach(g -> Moradores.mudar(p, casa(p), g.id(), true)));
		// o primeiro marco, num lugar ainda sem nada
		final Canto um = CANTOS.getFirst();
		palco.comando("tp @p 11.5 -60 2.5 -90 20");
		palco.esperar(3);
		palco.conferir(palco.noServidor(p -> PostosCena.por(p, MarcoBlock.MARCO, um.marco(), 90)), "o marco vai para o chão");
		palco.esperar(50);
		palco.log("antes de montar: " + estrelas());
		olhar(new Vec3(11, -58, 2.6), Vec3.atBottomCenterOf(um.marco()).add(0, 0.4, 0));
		palco.foto("marco_sozinho");
		palco.conferir(palco.noServidor(p -> marco(p, "bosque").estrelas() <= 1), "na grama pelada, no máximo a estrela do lugar");
		for (Canto c : CANTOS) {
			c.blocos().forEach(b -> em(c.marco(), b));
			if (c != um) {
				palco.comando("tp @p " + (c.marco().getX() + 0.5) + " -60 " + (c.marco().getZ() + 2.5) + " 180 0");
				palco.esperar(2);
				palco.conferir(palco.noServidor(p -> PostosCena.por(p, MarcoBlock.MARCO, c.marco(), 0)), "o marco: " + c.regiao());
			}
		}
		palco.comando("kill @e[type=item]");
		nivel(5);
		palco.comando("tp @p 0.5 -60 5.5 180 0");
		palco.esperar(80);
		palco.log("montados: " + estrelas());
		for (Canto c : CANTOS) {
			palco.conferirIgual(c.regiao(), palco.noServidor(p -> marco(p, c.regiao()).regiao().id()), "o marco reconhece sozinho: " + c.regiao());
			palco.conferirIgual(3, palco.noServidor(p -> marco(p, c.regiao()).estrelas()), "três estrelas: " + c.regiao());
		}
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> casa(p).turma().recantos().valem().size()) == 5), "a base de nível 5 soma os cinco");
		palco.esperarAte(200, () -> palco.noServidor(p -> casa(p).turma().recantos().dons()).size() == 5); // a base relê os marcos de tempos em tempos
		palco.conferirIgual(Set.of("lenha", "cuidado", "rega", "noite", "pesca"), palco.noServidor(p -> casa(p).turma().recantos().dons()), "e ganha os cinco dons");
		nivel(2);
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> casa(p).turma().recantos().valem().size()) == 2), "no nível 2, só dois contam");
		palco.esperar(5);
		palco.conferir(palco.noServidor(p -> CANTOS.stream().filter(c -> marco(p, c.regiao()).lugar() == MarcoMemoria.Lugar.SOBRANDO).count()) == 3, "e os outros três dizem que estão sobrando");
		nivel(5);
		palco.esperarAte(300, () -> palco.noServidor(p -> casa(p).turma().recantos().valem().size()) == 5);
	}

	// ---------------------------------------------------------------- fotos

	private void fotos() {
		palco.comando("effect give @p night_vision infinite 0 true");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		for (Canto c : CANTOS) {
			final Vec3 m = Vec3.atBottomCenterOf(c.marco());
			palco.comando("tp @p " + m.x + " -60 " + (m.z + 5));
			palco.esperar(90); // o ar enche
			olhar(m.add(-5.5, 3.4, 6.5), m.add(0.3, 0.9, 0));
			palco.foto("recanto_" + c.regiao());
			olhar(m.add(-1.4, 1.5, 2), m.add(0, 0.5, 0));
			palco.foto("marco_" + c.regiao());
		}
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.comando("effect clear @p");
		olhar(new Vec3(-20, -44, 26), new Vec3(1, -60, 0));
		palco.esperar(10);
		palco.foto("base_de_cima");
	}

	private void telas() {
		palco.fazerNoServidor(p -> Andancas.testeGuardar(p, new HashSet<>(List.of("minecraft:plains", "minecraft:cherry_grove", "minecraft:swamp", "minecraft:snowy_plains", "minecraft:warm_ocean", "minecraft:savanna",
				"minecraft:lush_caves", "minecraft:crimson_forest"))));
		for (String lado : List.of("bosque", "neve", "nether")) {
			final BlockPos onde = CANTOS.stream().filter(c -> c.regiao().equals(lado)).findFirst().orElseThrow().marco();
			palco.comando("tp @p " + (onde.getX() + 0.5) + " -60 " + (onde.getZ() + 2.5) + " 180 30");
			palco.esperar(5);
			palco.conferir(palco.noServidor(p -> p.gameMode.useItemOn(p, p.level(), net.minecraft.world.item.ItemStack.EMPTY, net.minecraft.world.InteractionHand.MAIN_HAND,
					new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(onde), net.minecraft.core.Direction.SOUTH, onde, false)).consumesAction()), "tocar no marco serve para algo");
			palco.fazerNoCliente(mc -> mc.setScreen(new TelaMarco(onde)));
			Ponteiro.mover(palco, new double[] { 2, 200 });
			palco.esperar(10);
			palco.foto("tela_marco_" + lado);
			palco.fazerNoCliente(mc -> mc.setScreen(null));
		}
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaAtlas()));
		palco.esperar(10);
		palco.foto("tela_atlas");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaAtlas(Regioes.de("bosque"))));
		palco.esperar(10);
		palco.foto("tela_atlas_bosque");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("tp @p 0.5 -60 3.5 180 20");
		palco.esperar(5);
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaTurma(new Moradores.Abrir(CASA, true, "", List.of()))));
		palco.esperar(30);
		palco.foto("tela_base");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	// ---------------------------------------------------------------- a vida em volta

	/** Quem é de uma das regiões anda até o recanto dela; e o trabalho rende mais com o dom. */
	private void vida() {
		palco.comando("tp @p 0.5 -60 5.5 180 0");
		palco.conferir(palco.esperarAte(1200, () -> palco.noServidor(p -> corpos(p).size()) >= 4), "os moradores saem da vara");
		final RecantosDaBase.Vale casaDele = palco.noServidor(p -> corpos(p).stream().map(g -> casa(p).turma().recantos().de(g.especie())).filter(java.util.Objects::nonNull).findFirst().orElse(null));
		palco.log("em casa: " + palco.noServidor(p -> String.join(" ", corpos(p).stream().map(g -> g.especie() + "=" + casa(p).turma().recantos().de(g.especie())).toList())));
		palco.conferir(casaDele != null, "alguém do bando tem casa num destes recantos");
		final boolean foi = palco.esperarAte(3600, () -> palco.noServidor(p -> corpos(p).stream().anyMatch(g -> {
			final RecantosDaBase.Vale v = casa(p).turma().recantos().de(g.especie());
			return v != null && g.position().closerThan(Vec3.atBottomCenterOf(v.onde()), 4);
		})));
		palco.conferir(foi, "quem está em casa passeia até o recanto dele");
		if (foi) {
			final Vec3 dele = palco.noServidor(p -> corpos(p).stream().filter(g -> {
				final RecantosDaBase.Vale v = casa(p).turma().recantos().de(g.especie());
				return v != null && g.position().closerThan(Vec3.atBottomCenterOf(v.onde()), 4);
			}).findFirst().map(GaloEntity::position).orElse(Vec3.atBottomCenterOf(CASA)));
			palco.esperar(40);
			olhar(dele.add(-3.5, 2.6, 4), dele.add(0, 0.6, 0));
			palco.foto("em_casa");
			palco.esperar(60);
			palco.foto("em_casa_2");
		}
		// um toco na base do dom da lenha rende mais do que sem ele
		palco.comando("tp @p 0.5 -60 5.5 180 0");
		palco.conferir(palco.noServidor(p -> PostosCena.por(p, PostosDaBase.TOCO, new BlockPos(6, -60, 5), 90)), "um toco no lugar");
		palco.esperar(60);
	}

	/** Toca num botão da tela aberta pelo nome dele. */
	private void tocar(String nome) {
		final double[] onde = palco.noCliente(mc -> mc.screen instanceof TelaDaCasa t ? t.testeToque(nome) : null);
		palco.conferir(onde != null, "o botão está na tela: " + nome);
		if (onde != null)
			Ponteiro.clicar(palco, onde);
		palco.esperar(4);
	}

	private void apontar(String nome) {
		final double[] onde = palco.noCliente(mc -> mc.screen instanceof TelaDaCasa t ? t.testeToque(nome) : null);
		if (onde != null)
			Ponteiro.mover(palco, onde);
		palco.esperar(4);
	}

	private void abrir(java.util.function.Function<Moradores.Abrir, Screen> tela) {
		palco.comando("tp @p 0.5 -60 3.5 180 20");
		palco.esperar(5);
		palco.fazerNoCliente(mc -> mc.setScreen(tela.apply(new Moradores.Abrir(CASA, true, "", List.of()))));
		Ponteiro.mover(palco, new double[] { 2, 200 });
		palco.esperar(25);
	}

	/** O nome do terreiro, o trabalho que vem primeiro e de onde vem o ânimo. */
	private void pessoal() {
		palco.comando("tp @p 4.5 -60 7.5 180 20");
		palco.esperar(3);
		palco.noServidor(p -> PostosCena.por(p, PostosDaBase.TOCO, new BlockPos(6, -60, 5), 90));
		palco.conferir(palco.noServidor(p -> PostosCena.por(p, PostosDaBase.PEDREIRA, new BlockPos(-6, -60, 6), 90)), "uma boca de mina no lugar");
		palco.comando("tp @p 0.5 -60 5.5 180 0");
		palco.esperar(80);
		abrir(TelaTurma::new);
		palco.foto("pessoal_base");
		tocar("foco0");
		final String primeiro = palco.noServidor(p -> casa(p).base().foco());
		palco.log("foco: " + primeiro);
		palco.conferir(!primeiro.isEmpty(), "a bandeirinha escolhe o trabalho que vem primeiro");
		palco.esperar(25);
		apontar("foco0");
		palco.foto("pessoal_foco");
		tocar("foco0");
		palco.conferirIgual("", palco.noServidor(p -> casa(p).base().foco()), "e de novo a tira");
		apontar("recanto0");
		palco.foto("pessoal_recanto");
		for (int i = 0; i < 2; i++) {
			final int esta = i;
			final double[] chave = palco.noCliente(mc -> mc.screen instanceof TelaDaCasa t ? t.testeToque("ligar" + esta) : null);
			if (chave != null)
				Ponteiro.mover(palco, new double[] { chave[0] - 90, chave[1] });
			palco.esperar(4);
			palco.foto("pessoal_animo_" + i);
		}
		tocar("batizar");
		palco.conferirIgual("TelaBatizar", palco.tela(), "o lápis abre o nome do terreiro");
		palco.foto("pessoal_batizar");
		tocar("sortear");
		tocar("pronto");
		palco.esperar(10);
		final String nome = palco.noServidor(p -> casa(p).base().nome());
		palco.conferir(!nome.isEmpty(), "o terreiro tem nome: " + nome);
		palco.conferirIgual("TelaTurma", palco.tela(), "e volta para a aba em que estava");
		palco.conferirIgual(nome, palco.noCliente(mc -> ((PoleiroMemoria) mc.level.getBlockEntity(CASA)).base().nome()), "o cliente já sabe o nome");
		palco.foto("pessoal_com_nome");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		// longe, e de volta: o nome grande na tela
		palco.comando("tp @p 200.5 -60 0.5");
		palco.esperar(140);
		palco.comando("time add 1");
		palco.fazerNoServidor(p -> br.galetocraft.casa.NomeDoTerreiro.testeEsquecer(p));
		palco.comando("tp @p 0.5 -60 12.5 180 0");
		palco.chegar();
		palco.esperar(30);
		palco.foto("pessoal_chegada");
	}

	private void viagem() {
		palco.fazerNoServidor(p -> Andancas.testeGuardar(p, new HashSet<>(List.of("minecraft:plains", "minecraft:cherry_grove", "minecraft:swamp", "minecraft:jungle", "minecraft:warm_ocean", "minecraft:savanna"))));
		palco.comando("time set " + (40 * 24000 + 4000));
		palco.esperar(10);
		abrir(TelaViagem::new);
		palco.foto("viagem_aberta");
		tocar("seta1");
		palco.foto("viagem_outra");
		for (int i = 0; i < 4; i++)
			tocar("galeto" + i);
		apontar("galeto0");
		palco.foto("viagem_escolhidos");
		final List<UUID> antes = palco.noServidor(p -> Jornadas.livres(p).stream().map(g -> g.id()).toList());
		palco.conferirIgual(6, antes.size(), "só os da Caixa que não moram aqui podem viajar");
		tocar("partir");
		palco.esperar(8);
		final Jornada j = palco.noServidor(p -> casa(p).jornada());
		palco.conferir(j != null && !j.voltou() && j.quem().size() == 3, "partiram três: " + j);
		Ponteiro.mover(palco, new double[] { 2, 200 });
		palco.esperar(20);
		palco.foto("viagem_na_estrada");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		olhar(new Vec3(5, -57, 9), new Vec3(0, -59.5, 0));
		for (int i = 0; i < 4; i++) {
			palco.foto("viagem_partida_" + i);
			palco.esperar(18);
		}
		palco.conferirIgual(3, palco.noServidor(p -> Jornadas.livres(p).size()), "quem está na estrada não pode sair por outro poleiro");
		palco.conferir(!palco.noServidor(p -> Jornadas.partir(p, new Jornadas.Partir(CASA, "campina", antes))), "uma viagem de cada vez");
		palco.conferir(palco.esperarAte(500, () -> palco.noServidor(p -> Palco.galetos(p).stream().noneMatch(g -> g.papel() == Papel.COMPANHIA))), "quem partiu some ao longe");
		final var eles = palco.noServidor(p -> br.galetocraft.captura.EquipeTreinador.de(p).reservas().stream().filter(g -> j.quem().contains(g.id())).mapToLong(g -> g.individuo().xp() + g.individuo().nivel() * 1000000L).sum());
		final int noBalaio = palco.noServidor(p -> AcessoPoleiro.presentes(casa(p)).size());
		// o outro dia
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		olhar(new Vec3(6.5, -57.2, -6), new Vec3(0, -59.5, -5));
		palco.comando("time set " + (41 * 24000 + 1200));
		palco.conferir(palco.esperarAte(160, () -> palco.noServidor(p -> casa(p).jornada().voltou())), "no outro dia eles voltam");
		for (int i = 0; i < 9; i++) {
			palco.foto("viagem_volta_" + i);
			palco.esperar(14);
		}
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.log("no balaio: " + palco.noServidor(p -> String.join(" · ", AcessoPoleiro.presentes(casa(p)))));
		palco.conferir(palco.noServidor(p -> AcessoPoleiro.presentes(casa(p)).size()) >= noBalaio + 3, "com três coisas a mais no balaio");
		palco.conferir(palco.noServidor(p -> br.galetocraft.captura.EquipeTreinador.de(p).reservas().stream().filter(g -> j.quem().contains(g.id())).mapToLong(g -> g.individuo().xp() + g.individuo().nivel() * 1000000L).sum()) > eles,
				"e mais espertos do que foram");
		palco.conferirIgual(6, palco.noServidor(p -> Jornadas.livres(p).size()), "de volta, todos podem viajar outra vez");
		abrir(TelaViagem::new);
		palco.foto("viagem_de_novo");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	/** Com duas estrelas vem alguém do mato conhecer o lugar. */
	private void visita() {
		Relogio.comandos(palco, "gamerule spawn_mobs true", "gamerule galetocraft:visitas_por_jogador 1", "tp @p 0.5 -60 5.5 180 0");
		palco.fazerNoServidor(p -> {
			for (String e : List.of("taturico", "axococo", "garnaparte"))
				br.galetocraft.captura.Descobertas.encontrar(p, br.galetocraft.dados.DadosGaletocraft.get().especie(e));
			CANTOS.forEach(c -> marco(p, c.regiao()).testeNovoDia());
		});
		final int antes = palco.noServidor(p -> Palco.galetos(p).size());
		palco.conferir(palco.esperarAte(1600, () -> palco.noServidor(p -> Palco.galetos(p).stream().anyMatch(g -> g.papel() == Papel.REDUTO))), "alguém do mato vem ao recanto (" + antes + " antes)");
		palco.log("veio: " + palco.noServidor(p -> String.join(" ", Palco.galetos(p).stream().filter(g -> g.papel() == Papel.REDUTO).map(g -> g.especie() + "@" + g.blockPosition().toShortString()).toList())));
		Relogio.comandos(palco, "gamerule spawn_mobs false", "gamerule galetocraft:visitas_por_jogador 0");
	}
}
