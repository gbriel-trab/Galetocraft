package br.galetocraft.teste.cena;

import java.nio.file.Files;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import br.galetocraft.registro.CaixaBlock;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.chefe.Chefoes;
import br.galetocraft.client.tela.TelaNome;
import br.galetocraft.client.tela.TelaTroca;
import br.galetocraft.cura.CuradorBlock;
import br.galetocraft.cura.Saude;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.lacos.Troca;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Duas pessoas de verdade, em dois Minecraft, no mesmo servidor: se veem, lutam lado a lado, trocam galetos, usam a mesma Caixa e o mesmo
 * Curador, dividem um chefão, e uma cai no meio de uma Rinha. Esta é a primeira (Ana); a outra ({@link SegundaPessoa}, Bia) faz o que ela
 * manda. Roda com GALETO_DEDICADO=Dois e GALETO_DOIS=pasta.
 */
@SuppressWarnings("UnstableApiUsage")
public final class DoisCena implements CenaNoJogo {
	private Palco palco;
	private int ordem;
	private List<UUID> meus, dela;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		SegundaPessoa.escrever("porta", "" + palco.noServidor(p -> p.level().getServer().getPort()));
		palco.conferir(palco.esperarAte(6000, () -> palco.noServidor(p -> p.level().getServer().getPlayerList().getPlayerCount()) == 2), "a segunda pessoa entrou no servidor");
		palco.esperar(60);
		palco.comando("gamemode survival @a");
		palco.log("aqui estão " + palco.noServidor(p -> p.getName().getString() + " e " + bia(p).getName().getString()));
		try {
			for (Runnable parte : "chefao".equals(System.getenv("GALETO_PARTE")) ? List.<Runnable>of(this::chefao) : List.<Runnable>of(this::seVeem, this::ladoALado, this::oMesmoGaleto, this::trocar, this::casa, this::chefao, this::caiu))
				try { // uma parte que pare no meio não esconde as outras
					parte.run();
				} catch (RuntimeException | AssertionError e) {
					e.printStackTrace(System.out);
					palco.conferir(false, "uma parte parou no meio: " + e);
				}
		} finally {
			pedir("fim");
			palco.esperarAte(200, () -> palco.noServidor(p -> p.level().getServer().getPlayerList().getPlayerCount()) == 1);
		}
	}

	// ---------------------------------------------------------------- falar com a outra

	private static ServerPlayer bia(ServerPlayer p) {
		return p.level().getServer().getPlayerList().getPlayers().stream().filter(o -> o != p).findFirst().orElseThrow();
	}

	/** Manda e não espera. */
	private int mandar(String... o) {
		SegundaPessoa.escrever("ordem_" + ++ordem, String.join("|", o));
		return ordem;
	}

	private boolean respondeu(int n) {
		return Files.exists(SegundaPessoa.pasta().resolve("resposta_" + n));
	}

	private String resposta(int n) {
		return palco.esperarAte(2400, () -> respondeu(n)) ? SegundaPessoa.ler("resposta_" + n) : "SEM RESPOSTA";
	}

	/** Manda e espera ela fazer. */
	private String pedir(String... o) {
		return resposta(mandar(o));
	}

	// ---------------------------------------------------------------- ajudas

	private List<UUID> bando(boolean meu, String... galetos) {
		return palco.noServidor(p -> {
			EquipeTreinador eq = new EquipeTreinador(List.of(), List.of(), true, true);
			for (String g : galetos)
				eq = eq.comCapturado(Palco.galeto(g, p.getRandom()));
			EquipeTreinador.gravar(meu ? p : bia(p), eq);
			return eq.equipe().stream().map(Guardado::id).toList();
		});
	}

	private void bandos() {
		meus = bando(true, "taturico:24", "axococo:19", "vagalo:30");
		dela = bando(false, "pirococo:26", "cocorrego:17", "morcegalo:22");
		palco.esperar(5);
	}

	/** Depois de uma Rinha pode abrir a tábua do nome de guerra: cada uma fecha a sua. */
	private void semTelas() {
		palco.esperar(40);
		pedir("fechar");
		palco.fazerNoCliente(mc -> {
			TelaNome.ouvir(null);
			mc.setScreen(null);
		});
		palco.esperar(4);
	}

	private void inteiros(String quando) {
		final Set<UUID> todos = Stream.concat(meus.stream(), dela.stream()).collect(Collectors.toSet());
		final List<UUID> agora = palco.noServidor(p -> Stream.of(p, bia(p)).map(EquipeTreinador::de).flatMap(e -> Stream.concat(e.equipe().stream(), e.reservas().stream())).map(Guardado::id).toList());
		palco.conferir(agora.size() == todos.size() && new HashSet<>(agora).equals(todos), quando + ": ninguém sumiu nem dobrou");
	}

	private void por(boolean meu, double x, double z, double olhaX, double olhaY, double olhaZ) {
		palco.fazerNoServidor(p -> {
			final ServerPlayer q = meu ? p : bia(p);
			q.teleportTo(x, -60, z);
			q.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(olhaX, olhaY, olhaZ));
			q.connection.teleport(x, -60, z, q.getYRot(), q.getXRot());
		});
		palco.esperar(6);
	}

	private void frenteAFrente() {
		por(true, 0.5, 0.5, 0.5, -58.6, 3.2);
		por(false, 0.5, 3.2, 0.5, -58.6, 0.5);
	}

	/** Esta pessoa fica cinco blocos ao norte do galeto e olha para ele. */
	private void mirar(boolean meu, UUID id) {
		palco.fazerNoServidor(p -> {
			final ServerPlayer q = meu ? p : bia(p);
			final GaloEntity g = (GaloEntity) p.level().getEntity(id);
			q.teleportTo(g.getX(), g.getY(), g.getZ() - 5);
			q.lookAt(EntityAnchorArgument.Anchor.EYES, g.getBoundingBox().getCenter());
			q.connection.teleport(q.getX(), q.getY(), q.getZ(), q.getYRot(), q.getXRot());
		});
		palco.esperar(8);
	}

	private boolean lutando(boolean meu) {
		return palco.noServidor(p -> GerenciadorRinhas.emRinha(meu ? p : bia(p)));
	}

	private void clicar(boolean meu, BlockPos onde, Direction lado) {
		palco.fazerNoServidor(p -> {
			final ServerPlayer q = meu ? p : bia(p);
			q.gameMode.useItemOn(q, q.level(), q.getMainHandItem(), InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(onde).add(lado.getStepX() * 0.5, lado.getStepY() * 0.5, lado.getStepZ() * 0.5), lado, onde, false));
		});
		palco.esperar(6);
	}

	private Map<String, Integer> bolso(boolean meu) {
		return palco.noServidor(p -> {
			final var inv = (meu ? p : bia(p)).getInventory();
			final Map<String, Integer> m = new TreeMap<>();
			for (int i = 0; i < inv.getContainerSize(); i++)
				if (!inv.getItem(i).isEmpty())
					m.merge(BuiltInRegistries.ITEM.getKey(inv.getItem(i).getItem()).getPath(), inv.getItem(i).getCount(), Integer::sum);
			return m;
		});
	}

	// ---------------------------------------------------------------- as partes

	private void seVeem() {
		bandos();
		frenteAFrente();
		palco.foto("1_ana_ve_bia");
		pedir("foto", "1_bia_ve_ana");
		palco.contexto.getInput().pressKey(br.galetocraft.client.GaletocraftClient.TECLA_LANCAR);
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> ColoEMontaria.corpo(p) != null)), "Ana solta o galeto dela");
		pedir("lancar");
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> ColoEMontaria.corpo(bia(p)) != null)), "Bia solta o dela, ao mesmo tempo");
		palco.esperar(30);
		final String ve = pedir("ve");
		palco.conferir(ve.contains("taturico") && ve.contains("pirococo"), "Bia vê os dois: " + ve);
		palco.conferirIgual(2, palco.noCliente(mc -> (int) java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false).filter(GaloEntity.class::isInstance).count()), "e Ana também");
		palco.foto("1_os_galetos");
		pedir("foto", "1_os_galetos_por_bia");
		// clicar no galeto da outra não o leva embora
		palco.fazerNoServidor(p -> ColoEMontaria.clicouNoGaleto(bia(p), ColoEMontaria.corpo(p)));
		palco.esperar(10);
		palco.conferir(palco.noServidor(p -> ColoEMontaria.corpo(p) != null && !ColoEMontaria.levando(bia(p)) && EquipeTreinador.de(bia(p)).equipe().size() == 3), "o galeto de uma não obedece à outra");
		palco.contexto.getInput().pressKey(br.galetocraft.client.GaletocraftClient.TECLA_LANCAR);
		pedir("lancar");
		palco.conferir(palco.esperarAte(100, () -> palco.noServidor(p -> ColoEMontaria.corpo(p) == null && ColoEMontaria.corpo(bia(p)) == null)), "R de novo, e cada um volta para a sua dona");
		inteiros("passeando");
	}

	/** Duas Rinhas ao mesmo tempo, perto uma da outra: nenhuma mexe na outra. */
	private void ladoALado() {
		semTelas();
		palco.semNinguem();
		bandos();
		final UUID meu = RinhaNoPalco.indomado(palco, "cocorion:12", 0.5, 12.5), dele = RinhaNoPalco.indomado(palco, "quetzalcoco:12", 14.5, 12.5);
		mirar(true, meu);
		mirar(false, dele);
		palco.contexto.getInput().pressKey(br.galetocraft.client.GaletocraftClient.TECLA_LANCAR);
		pedir("lancar");
		palco.conferir(palco.esperarAte(60, () -> lutando(true) && lutando(false)), "as duas entram em Rinha ao mesmo tempo, a catorze blocos uma da outra");
		palco.conferirIgual("TelaRinha", pedir("ate_tela", "TelaRinha"), "com a tela aberta nos dois Minecraft");
		pedir("rapida");
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof br.galetocraft.client.tela.TelaRinha t) {
				t.fecharBoasVindas();
				t.acelerarSempre(true);
			}
		});
		palco.log("Ana contra " + palco.noServidor(GerenciadorRinhas::testeAdversarios) + ", Bia contra " + palco.noServidor(p -> GerenciadorRinhas.testeAdversarios(bia(p))));
		palco.conferir(palco.noServidor(p -> !GerenciadorRinhas.testeAdversarios(p).equals(GerenciadorRinhas.testeAdversarios(bia(p)))), "cada uma contra o seu");
		RinhaNoPalco.vez(palco);
		palco.foto("2_lado_a_lado_ana");
		pedir("foto", "2_lado_a_lado_bia");
		final Map<UUID, Integer> xp = xp();
		final int n = mandar("lutar");
		final int rodadas = RinhaNoPalco.ateOFim(palco, 40);
		palco.conferir(rodadas >= 0, "Ana luta até o fim, em " + rodadas + " rodadas");
		palco.conferir(!resposta(n).startsWith("-") && palco.esperarAte(300, () -> !lutando(true) && !lutando(false)), "e Bia também, sem uma esperar a outra: " + resposta(n));
		palco.esperar(20);
		inteiros("depois das duas Rinhas");
		final Map<UUID, Integer> depois = xp();
		palco.conferir(depois.get(meus.getFirst()) > xp.get(meus.getFirst()) && depois.get(dela.getFirst()) > xp.get(dela.getFirst()), "o galeto de cada uma ganha a sua XP");
	}

	private Map<UUID, Integer> xp() {
		return palco.noServidor(p -> Stream.of(p, bia(p)).flatMap(q -> EquipeTreinador.de(q).equipe().stream()).collect(Collectors.toMap(Guardado::id, g -> g.individuo().nivel() * 1_000_000 + (int) g.individuo().xp())));
	}

	/** As duas querem o mesmo galeto do mato: ele é de quem chegou primeiro, e a outra assiste. */
	private void oMesmoGaleto() {
		semTelas();
		palco.semNinguem();
		bandos();
		final UUID ele = RinhaNoPalco.indomado(palco, "axococo:14", 0.5, 12.5);
		mirar(true, ele);
		palco.contexto.getInput().pressKey(br.galetocraft.client.GaletocraftClient.TECLA_LANCAR);
		palco.conferir(palco.esperarAte(60, () -> lutando(true)), "Ana chega primeiro");
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof br.galetocraft.client.tela.TelaRinha t)
				t.fecharBoasVindas();
		});
		RinhaNoPalco.vez(palco);
		final double[] centro = palco.noServidor(p -> {
			final GaloEntity[] g = AcessoRinha.emCampo(p);
			return new double[] { (g[0].getX() + g[1].getX()) / 2, (g[0].getZ() + g[1].getZ()) / 2, g[1].getX(), g[1].getZ() };
		});
		por(false, centro[2], centro[3] - 5, centro[2], -59.3, centro[3]);
		pedir("lancar");
		palco.esperar(20);
		palco.conferir(!lutando(false) && lutando(true), "Bia lança no mesmo galeto, e a Rinha de Ana continua só dela: " + pedir("aviso"));
		palco.fazerNoServidor(p -> ColoEMontaria.recolher(bia(p)));
		por(false, centro[0] + 9, centro[1] - 5, centro[0], -59, centro[1]);
		RinhaNoPalco.agir(palco);
		palco.esperar(16);
		pedir("foto", "3_bia_assiste");
		palco.foto("3_ana_luta");
		palco.esperar(20);
		pedir("foto", "3_bia_assiste_de_novo");
		RinhaNoPalco.ateOFim(palco, 40);
		palco.conferir(palco.esperarAte(300, () -> !lutando(true)), "a Rinha de Ana acaba");
		inteiros("o mesmo galeto");
	}

	/** Troca com as teclas e os cliques das duas. */
	private void trocar() {
		semTelas();
		palco.semNinguem();
		bandos();
		palco.comando("clear @a");
		frenteAFrente();
		palco.esperar(10);
		palco.contexto.getInput().holdKey(k -> k.keyShift);
		pedir("agachar");
		palco.esperar(8);
		palco.contexto.getInput().pressKey(k -> k.keyUse);
		palco.esperar(10);
		palco.conferir(!palco.noServidor(Troca::trocando), "Ana chama: ainda não há troca");
		pedir("foto", "4_bia_chamada");
		palco.log("Bia lê: " + pedir("aviso"));
		pedir("usar");
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> Troca.trocando(p) && Troca.trocando(bia(p)))), "Bia responde, e a troca começa");
		palco.contexto.getInput().releaseKey(k -> k.keyShift);
		pedir("levantar");
		palco.conferirIgual("TelaTroca", pedir("ate_tela", "TelaTroca"), "a tela abre no Minecraft de Bia");
		palco.conferirIgual("TelaTroca", palco.tela(), "e no de Ana");
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaTroca) mc.screen).testeLugar("meu1")));
		pedir("lugar", "meu0");
		palco.esperar(10);
		palco.foto("4_troca_ana");
		pedir("foto", "4_troca_bia");
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaTroca) mc.screen).testeLugar("fechar")));
		pedir("lugar", "fechar");
		palco.esperar(45);
		pedir("foto", "4_no_ar_bia");
		frenteAFrente();
		palco.contexto.getInput().holdKey(k -> k.keyShift);
		pedir("agachar");
		palco.esperar(12);
		palco.contexto.getInput().releaseKey(k -> k.keyShift);
		pedir("levantar");
		palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> EquipeTreinador.de(p).achar(dela.getFirst()) != null && EquipeTreinador.de(bia(p)).achar(meus.get(1)) != null)), "as duas se agacham juntas, e os galetos trocam de dona");
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).achar(meus.get(1)) == null && EquipeTreinador.de(bia(p)).achar(dela.getFirst()) == null), "ninguém fica com os dois");
		inteiros("a troca");
		palco.esperar(100);
	}

	/** Uma Caixa e um Curador na mesma casa: cada uma abre a sua Caixa, e cura o seu time. */
	private void casa() {
		palco.semNinguem();
		bandos();
		final BlockPos caixa = new BlockPos(3, -60, 3), curador = new BlockPos(5, -60, 3);
		palco.fazerNoServidor(p -> {
			final EquipeTreinador eq = EquipeTreinador.de(p), dele = EquipeTreinador.de(bia(p));
			EquipeTreinador.gravar(p, new EquipeTreinador(eq.equipe(), List.of(Palco.galeto("cinerim:7", p.getRandom())), true, true));
			EquipeTreinador.gravar(bia(p), new EquipeTreinador(dele.equipe(), List.of(Palco.galeto("marulino:8", p.getRandom()), Palco.galeto("oleana:9", p.getRandom())), true, true));
			p.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(CaixaBlock.CAIXA));
		});
		por(true, 3.5, 0.5, 3.5, -59.5, 3.5);
		por(false, 5.5, 0.5, 5.5, -59.5, 3.5);
		clicar(true, caixa.below(), Direction.UP);
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(CuradorBlock.CURADOR)));
		clicar(true, curador.below(), Direction.UP);
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY));
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(caixa).is(CaixaBlock.CAIXA) && p.level().getBlockState(curador).is(CuradorBlock.CURADOR)), "Ana põe a Caixa e o Curador");
		clicar(true, caixa, Direction.NORTH);
		clicar(false, caixa, Direction.NORTH);
		palco.conferirIgual("TelaCaixa", palco.tela(), "Ana abre a Caixa");
		palco.conferirIgual("TelaCaixa", pedir("ate_tela", "TelaCaixa"), "e Bia abre a mesma, ao mesmo tempo");
		palco.esperar(5);
		palco.foto("5_caixa_ana");
		pedir("foto", "5_caixa_bia");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		pedir("fechar");
		palco.fazerNoServidor(p -> Stream.of(p, bia(p)).forEach(q -> EquipeTreinador.de(q).equipe().forEach(g -> Saude.testeFerir(q, g.id(), 20))));
		clicar(false, curador, Direction.NORTH);
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(bia(p)).equipe().stream().allMatch(g -> Saude.agora(bia(p), g.id()) == 100)), "Bia cura o time dela no Curador de Ana");
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().allMatch(g -> Saude.agora(p, g.id()) == 20)), "e o de Ana continua como estava");
		palco.foto("5_curador_ana");
		palco.esperar(130);
		clicar(true, curador, Direction.NORTH);
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().allMatch(g -> Saude.agora(p, g.id()) == 100)), "depois Ana cura o dela");
		palco.comando("fill 0 -60 2 8 -57 5 minecraft:air");
	}

	/** O chefão é de quem chegou primeiro; a recompensa, de quem está por perto. */
	private void chefao() {
		palco.semNinguem();
		palco.comando("clear @a");
		bandos();
		final int longe = 1200;
		palco.comando("tp Ana " + longe + ".5 -60 0.5");
		palco.comando("tp Bia " + (longe + 3) + ".5 -60 0.5");
		palco.comando("gamerule spawn_mobs true");
		palco.comando("gamerule galetocraft:visitas_por_jogador 1");
		palco.esperar(60);
		final String chave = palco.noServidor(p -> Chefoes.testeMorar((ServerLevel) p.level(), p.blockPosition().south(14)));
		// anda-se de sorteio em sorteio até sair um chefão de bronze, que os bandos das duas aguentam
		for (int i = 0; i < 60 && palco.noServidor(p -> {
			final String quem = Chefoes.testeQuem((ServerLevel) p.level(), chave);
			return quem == null || br.galetocraft.chefe.ChefoesRegras.de(quem).grau() != 0;
		}); i++)
			palco.fazerNoServidor(p -> Chefoes.testeCair((ServerLevel) p.level(), chave));
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> Chefoes.testeCorpo(chave) != null)), "um chefão mora aqui");
		if (palco.noServidor(p -> Chefoes.testeCorpo(chave) == null))
			return;
		palco.esperar(50);
		final UUID ele = palco.noServidor(p -> Chefoes.testeCorpo(chave).getUUID());
		final double[] la = palco.noServidor(p -> new double[] { Chefoes.testeCorpo(chave).getX(), Chefoes.testeCorpo(chave).getZ() });
		mirar(true, ele);
		por(false, la[0] + 8, la[1] - 8, la[0], -58, la[1]);
		palco.foto("6_chefao_ana");
		pedir("foto", "6_chefao_bia");
		mirar(true, ele);
		palco.contexto.getInput().pressKey(br.galetocraft.client.GaletocraftClient.TECLA_LANCAR);
		palco.conferir(palco.esperarAte(60, () -> lutando(true)), "Ana luta contra ele");
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof br.galetocraft.client.tela.TelaRinha t) {
				t.fecharBoasVindas();
				t.acelerarSempre(true);
			}
		});
		RinhaNoPalco.vez(palco);
		pedir("foto", "6_bia_assiste_o_chefao");
		pedir("lancar");
		palco.esperar(20);
		palco.conferir(!lutando(false), "ninguém mais entra naquela luta");
		palco.fazerNoServidor(p -> ColoEMontaria.recolher(bia(p)));
		palco.fazerNoServidor(p -> AcessoRinha.vigorDele(p, 1));
		RinhaNoPalco.ateOFim(palco, 12);
		palco.conferir(palco.esperarAte(300, () -> !lutando(true)), "ele cai");
		palco.esperar(80);
		palco.foto("6_tesouro_no_chao");
		recolhe("Ana");
		final Map<String, Integer> soAna = bolso(true);
		recolhe("Bia");
		final Map<String, Integer> minha = bolso(true), dele = bolso(false);
		palco.conferirIgual(soAna, minha, "Ana não leva o que é de Bia");
		palco.conferirIgual(0, tesouro().size(), "cada uma recolheu o seu, e não sobrou nada");
		palco.conferir(minha.keySet().stream().anyMatch(k -> k.startsWith("bau_de_")) && dele.keySet().stream().anyMatch(k -> k.startsWith("bau_de_")), "cada uma tem o seu baú para abrir");
		palco.log("Ana ganhou " + minha + "; Bia ganhou " + dele + "; no chão " + palco.noServidor(p -> p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(40)).stream()
				.map(i -> i.getItem().getCount() + " " + i.getItem().getHoverName().getString()).toList()));
		palco.foto("6_tesouro_ana");
		pedir("foto", "6_tesouro_bia");
		palco.conferir(!minha.isEmpty() && !dele.isEmpty(), "e quem estava junto também ganha: as duas têm o que guardar");
		palco.comando("gamerule spawn_mobs false");
		palco.semNinguem();
	}

	/** Onde está o que caiu no chão. */
	private List<double[]> tesouro() {
		return palco.noServidor(p -> p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(40)).stream().map(i -> new double[] { i.getX(), i.getY(), i.getZ() }).toList());
	}

	/** Passa por cima de tudo o que está no chão. */
	private void recolhe(String quem) {
		for (double[] o : tesouro()) {
			palco.comando(String.format(java.util.Locale.ROOT, "tp %s %.2f %.2f %.2f", quem, o[0], o[1], o[2]));
			palco.esperar(6);
		}
	}

	/** Bia cai no meio de uma Rinha e volta: o bando dela está inteiro, e o mundo de Ana não ficou com nada dela. */
	private void caiu() {
		semTelas();
		palco.semNinguem();
		palco.comando("tp Ana 0.5 -60 0.5");
		palco.comando("tp Bia 5.5 -60 0.5");
		palco.esperar(60);
		bandos();
		final UUID ele = RinhaNoPalco.indomado(palco, "cocorion:12", 5.5, 12.5);
		mirar(false, ele);
		pedir("lancar");
		palco.conferir(palco.esperarAte(60, () -> lutando(false)), "Bia entra numa Rinha");
		palco.esperar(40);
		pedir("cair");
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> p.level().getServer().getPlayerList().getPlayerCount()) == 1), "e a internet dela cai");
		palco.esperar(40);
		palco.conferir(palco.noServidor(p -> Palco.galetos(p).stream().noneMatch(g -> g.papel() != br.galetocraft.entidade.Papel.MATO)), "nenhum galeto dela fica esquecido no mundo de Ana");
		palco.foto("7_sem_bia");
		pedir("voltar");
		palco.conferir(palco.esperarAte(600, () -> palco.noServidor(p -> p.level().getServer().getPlayerList().getPlayerCount()) == 2), "ela volta");
		palco.esperar(40);
		palco.conferir(!lutando(false), "fora da Rinha");
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(bia(p)).equipe().stream().map(Guardado::id).toList()).equals(dela), "com o Bando dela inteiro, na mesma ordem");
		inteiros("a queda");
		palco.conferirIgual("nenhuma", pedir("tela"), "e sem tela presa");
		pedir("foto", "7_bia_voltou");
	}
}
