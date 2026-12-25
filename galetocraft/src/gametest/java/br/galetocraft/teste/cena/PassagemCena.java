package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

import br.galetocraft.comercio.Comercio;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.galista.Aparencia;
import br.galetocraft.galista.DadosGalista;
import br.galetocraft.galista.GalistaEntity;
import br.galetocraft.galista.Galistas;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.vila.Estrada;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.passagem.Passagem;
import br.galetocraft.vila.passagem.TendaEntity;
import br.galetocraft.vila.passagem.ViajanteEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Gente de passagem no jogo de verdade: o mascate no galeto e o regatão na canoa (chegada, conversa, partida), quando vêm e quando
 * não vêm, quem está de viagem, dois jogadores, sair e voltar no mesmo dia; e a feira do sino ({@link FeiraNoPalco}).
 * GALETO_PASSAGEM=mascate,regatao... roda só algumas partes.
 */
public final class PassagemCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.stream(System.getenv().getOrDefault("GALETO_PASSAGEM", "").split(",")).filter(s -> !s.isEmpty()).toList();

	private Palco palco;
	/** Quem veio nesta parte (só se mexe nela no servidor). */
	private ViajanteEntity ele;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		final FeiraNoPalco feira = new FeiraNoPalco(palco);
		parte("barracas", feira::barracas);
		parte("mascate", this::mascate);
		parte("sela", this::daSela);
		parte("regatao", this::regatao);
		parte("segue", this::vaiAtras);
		parte("viagem", this::deViagem);
		parte("quando", this::quando);
		parte("dias", this::umDiaEmTres);
		parte("cruzado", this::umDeCadaVez);
		parte("dois", this::doisJogadores);
		parte("volta", this::sairEVoltar);
		parte("feira", feira::feira);
		parte("rinha", feira::rinhaEntreBarracas);
		parte("quintal", feira::quintalETorre);
		parte("sino", feira::sinoPostoETirado);
		parte("vila", feira::vilaAntiga);
		palco.fazerNoServidor(Passagem::testeEsquecer);
		palco.limpar();
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		palco.fazerNoServidor(Passagem::testeEsquecer);
		palco.limpar();
		palco.acordar(48); // é de até onde eles vêm
		palco.comando("time set 2000");
		palco.bando("taturico:12", "axococo:11", "espinhoco:10");
		palco.fazerNoServidor(p -> Comercio.testeBoasVindas(p, true));
		ele = null;
		palco.esperar(40); // quem acabou de saltar para outro lugar não recebe visita
		acao.run();
		interfaceLigada(true);
		campoDeVisao(70);
	}

	// ---------------------------------------------------------------- o mascate

	private void mascate() {
		chamar(Oficio.MASCATE);
		if (ele == null)
			return;
		final double longe = distancia();
		palco.conferir(longe >= 31 && longe <= 49, "surge a 32–48 blocos (veio " + longe + ")");
		palco.conferir(!naVista(), "surge fora da vista");
		palco.conferir(nele(v -> v.getVehicle() instanceof GaloEntity g && g.papel() == Papel.CARGUEIRO), "vem montado no galeto carregado");
		palco.esperar(40);
		final Vec3 antes = nele(Entity::position);
		palco.esperar(40);
		final double passo = nele(v -> v.position().distanceTo(antes)) / 2;
		palco.conferir(passo > 0.9 && passo < 2.2, "vem a passo (" + passo + " blocos por segundo)");
		palco.conferir(correrAte(1200, () -> distancia() < 30 && !fala().isEmpty()), "grita de longe: " + fala());
		olhar();
		palco.esperar(3);
		palco.foto("mascate_1_pregao");
		correrAte(900, () -> distancia() < 15);
		olhar();
		palco.esperar(3);
		palco.foto("mascate_2_perto");
		deLado("mascate_3_montado", 6.5, 65, 0.3, 40);
		deLado("mascate_3_montado_frente", 6.5, 14, 0.8, 40);
		deLado("mascate_3_montado_tras", 6.5, 205, 1.2, 40);
		palco.conferir(correrAte(1200, () -> nele(v -> !v.isPassenger())), "perto do jogador, ele apeia");
		final GaloEntity galo = palco.noServidor(p -> cargueiro(p));
		int dentro = 0;
		for (int i = 0; i < 400 && !momento().equals("ARMANDO"); i += 2) {
			dentro += nele(v -> v.getBoundingBox().intersects(galo.getBoundingBox())) ? 1 : 0;
			Relogio.acelerar(palco, 2);
		}
		palco.conferirIgual("ARMANDO", momento(), "e vai para o canto dele");
		palco.conferirIgual(0, dentro, "sem atravessar o galeto");
		palco.esperar(46);
		olhar();
		palco.foto("mascate_4_armando");
		palco.conferir(correrAte(300, () -> momento().equals("VENDENDO")), "abre a mala e vende (" + fala() + ")");
		palco.conferir(distancia() < 9, "para perto (a " + distancia() + ")");
		palco.conferir(nele(v -> v.distanceTo(galo) < 6 && !v.getBoundingBox().intersects(galo.getBoundingBox())), "o galeto espera ao lado, sem ninguém dentro de ninguém");
		palco.conferir(nele(v -> aVista(v, galo)), "de quem chega para comprar, as panelas não o tapam");
		palco.esperar(10);
		emFrente(3.4, 1.4);
		palco.esperar(4);
		palco.foto("mascate_5_vendendo");
		interfaceLigada(false);
		campoDeVisao(50);
		emFrente(5.2, 3.2);
		palco.foto("mascate_6_canto");
		interfaceLigada(true);
		campoDeVisao(70);
		palco.conferir(MapaCena.noMapa(palco, "mascate"), "depois de visto, ele está no mapa");
		palco.conferir(correrAte(500, () -> fala().endsWith("passagem.conselho.mascate")), "de prosa, ele conta como se chama uma feira");
		palco.esperar(3);
		palco.foto("mascate_conselho");

		// a conversa: nele, na toalha e no galeto
		emFrente(2.6, 0);
		clicarEm(ele);
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaLoja")), "clicar nele abre a loja");
		palco.esperar(12);
		palco.foto("mascate_7_loja");
		palco.comando("time set 11050");
		palco.esperar(50);
		palco.conferirIgual("VENDENDO", momento(), "com a loja aberta, ele espera a conversa acabar");
		palco.comando("time set 9000");
		fechar();
		for (Entity e : List.of(palco.noServidor(p -> tenda(p)), galo)) {
			clicarEm(e);
			palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaLoja")), "clicar em " + e.getType().toShortString() + " também");
			fechar();
		}
		palco.comando("item replace entity @p weapon.mainhand with minecraft:lead");
		palco.esperar(4);
		clicarEm(galo);
		palco.conferir(palco.noServidor(p -> !galo.isLeashed()), "a coleira que a bodega vende não amarra o galeto dele");
		palco.conferir(palco.noServidor(p -> !galo.canUsePortal(true)), "e, se há um portal no caminho, ele passa sem sumir lá dentro com a carga");
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaLoja")), "com ela na mão, clicar no galeto ainda é falar com o mascate");
		fechar();
		palco.fazerNoServidor(p -> {
			galo.dropLeash();
			p.getInventory().clearContent();
		});
		palco.fazerNoCliente(mc -> mc.gameMode.attack(mc.player, mc.level.getEntity(ele.getId())));
		palco.esperar(10);
		palco.conferir(nele(v -> v.getHealth() == v.getMaxHealth() && !v.isRemoved()), "não leva dano");

		// o fim da tarde, com a loja esquecida aberta na tela
		emFrente(2.6, 0);
		clicarEm(ele);
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaLoja")), "a loja abre mais uma vez");
		palco.comando("time set 11050");
		palco.conferir(correrAte(1500, () -> momento().equals("GUARDANDO")), "às cinco ele espera o freguês um pouco e arruma a mala: " + fala());
		palco.conferir(palco.esperarAte(20, () -> palco.tela().equals("nenhuma")), "e a loja se fecha: ninguém compra de quem já foi embora");
		emFrente(5.5, 2.5);
		palco.esperar(34);
		palco.foto("mascate_8_guardando");
		palco.conferir(correrAte(500, () -> momento().equals("PARTINDO")) && nele(Entity::isPassenger), "monta de novo");
		palco.esperar(40);
		palco.conferir(nele(ViajanteEntity::acenando), "acena: " + fala());
		palco.conferir(viradoPara() < 45, "com o galeto virado para quem fica (a " + viradoPara() + " graus)");
		olhar();
		interfaceLigada(false);
		palco.foto("mascate_9_acenando");
		clicarEm(ele);
		palco.esperar(6);
		palco.conferirIgual("nenhuma", palco.tela(), "de saída, já guardou tudo");
		palco.conferir(correrAte(500, () -> distancia() > 9), "pega a estrada");
		olhar();
		palco.esperar(3);
		palco.foto("mascate_10_indo");
		sumirNaEstrada();
		ninguemSobrou("depois do mascate");
	}

	/** Num chão todo de pedras não cabe a toalha: ele vende de cima do galeto. */
	private void daSela() {
		palco.fazerNoServidor(p -> {
			for (int x = -21; x <= 21; x += 3)
				for (int z = -21; z <= 21; z += 3)
					if (x * x + z * z > 2)
						p.level().setBlockAndUpdate(new net.minecraft.core.BlockPos(x, -60, z), net.minecraft.world.level.block.Blocks.MOSSY_COBBLESTONE.defaultBlockState());
		});
		palco.esperar(5);
		chamar(Oficio.MASCATE);
		palco.conferir(ele != null && correrAte(2400, () -> momento().equals("VENDENDO")), "sem canto plano, ele vende assim mesmo");
		if (ele != null) {
			palco.conferir(nele(Entity::isPassenger) && palco.noServidor(p -> tenda(p)) == null, "de cima da sela, sem toalha (" + (momento().equals("VENDENDO") ? "a " + distancia() : momento()) + ")");
			aoLado(3.2);
			palco.esperar(8);
			palco.foto("sela");
			clicarEm(ele);
			palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaLoja")), "e a loja abre");
			fechar();
			palco.fazerNoServidor(p -> { // o freguês dá a volta: o galeto vira junto
				for (int g : new int[] { 180, 160, 200, 140, 220 }) {
					final Vec3 v = ele.position().add(Vec3.directionFromRotation(0, ele.getVehicle().getYRot() + g).scale(3.6));
					if (p.level().noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(v.x, -60, v.z))) {
						p.teleportTo(v.x, -60, v.z);
						return;
					}
				}
			});
			palco.esperar(2);
			final long atras = viradoPara();
			palco.esperar(60);
			palco.conferir(atras > 100 && viradoPara() < 45, "o freguês dá a volta e o galeto se vira para ele (de " + atras + " para " + viradoPara() + " graus)");
			palco.comando("time set 11050");
			palco.conferir(correrAte(300, () -> momento().equals("PARTINDO")), "no fim da tarde segue viagem");
			sumirNaEstrada();
			ninguemSobrou("depois da sela");
		}
		palco.comando("fill -21 -60 -21 21 -60 21 minecraft:air");
	}

	// ---------------------------------------------------------------- o regatão

	private void regatao() {
		rio(true);
		palco.comando("tp @p 0.5 -60 1.5 0 10");
		palco.esperar(30);
		chamar(Oficio.REGATAO);
		if (ele == null) {
			rio(false);
			return;
		}
		final double longe = distancia();
		palco.conferir(longe >= 31 && longe <= 50, "surge a 32–48 blocos (veio " + longe + ")");
		palco.conferir(!naVista(), "surge fora da vista");
		palco.conferir(nele(ViajanteEntity::naCanoa), "vem de canoa");
		palco.conferir(correrAte(1200, () -> distancia() < 34 && !fala().isEmpty()), "grita de longe: " + fala());
		olhar();
		palco.esperar(3);
		palco.foto("regatao_1_pregao");
		final boolean[] saiu = { false };
		correrAte(900, () -> {
			saiu[0] |= !nele(PassagemCena::naAgua);
			return distancia() < 16;
		});
		olhar();
		palco.esperar(3);
		palco.foto("regatao_2_remando");
		interfaceLigada(false);
		campoDeVisao(45);
		olhar();
		palco.esperar(12);
		olhar();
		palco.esperar(2);
		palco.foto("regatao_3_de_perto");
		campoDeVisao(70);
		interfaceLigada(true);
		palco.conferir(correrAte(1200, () -> {
			saiu[0] |= !nele(PassagemCena::naAgua);
			return momento().equals("VENDENDO");
		}), "encosta e vende: " + fala());
		palco.conferir(!saiu[0], "a canoa não sai da água");
		palco.conferir(distancia() < 8.5, "encosta perto (a " + distancia() + ")");
		final double lado = palco.noServidor(p -> {
			final Vec3 d = p.position().subtract(ele.position()).multiply(1, 0, 1).normalize();
			return Math.abs(d.dot(Vec3.directionFromRotation(0, ele.getYRot())));
		});
		palco.conferir(lado < 0.3, "de lado para o jogador (" + lado + ")");
		margem();
		palco.esperar(10);
		palco.foto("regatao_4_vendendo");
		interfaceLigada(false);
		campoDeVisao(50);
		palco.fazerNoServidor(p -> p.setNoGravity(true));
		palco.comando("execute as @p at @s run tp @s ~2.5 ~2.4 ~-1.8");
		olhar();
		palco.foto("regatao_5_de_cima");
		palco.fazerNoServidor(p -> p.setNoGravity(false));
		interfaceLigada(true);
		campoDeVisao(70);
		palco.conferir(MapaCena.noMapa(palco, "mascate"), "depois de visto, ele está no mapa");
		margem();
		clicarEm(ele);
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaLoja")), "da margem, clicar na canoa abre a loja");
		palco.esperar(12);
		palco.foto("regatao_6_loja");
		fechar();
		palco.comando("time set 11050");
		palco.conferir(correrAte(300, () -> momento().equals("PARTINDO")), "no fim da tarde ele solta a canoa");
		palco.esperar(16);
		olhar();
		interfaceLigada(false);
		palco.foto("regatao_7_acenando");
		palco.conferir(correrAte(900, () -> distancia() > 12), "rema para longe");
		olhar();
		palco.esperar(3);
		palco.foto("regatao_8_indo");
		sumirNaEstrada();
		ninguemSobrou("depois do regatão");

		// sem água, quem vem é o mascate
		rio(false);
		palco.conferir(palco.noServidor(p -> Passagem.testeTrazer(p, Oficio.REGATAO)) == null, "sem água por perto, o regatão não vem");
	}

	private static boolean naAgua(ViajanteEntity v) {
		return v.level().getFluidState(net.minecraft.core.BlockPos.containing(v.getX(), v.getY() - 0.5, v.getZ())).is(net.minecraft.tags.FluidTags.WATER);
	}

	/** Um rio que faz uma curva na frente do jogador, com uma ilha. */
	private void rio(boolean cheio) {
		palco.carregar(-56, -8, 56, 40);
		palco.fazerNoServidor(p -> {
			final var agua = (cheio ? net.minecraft.world.level.block.Blocks.WATER : net.minecraft.world.level.block.Blocks.GRASS_BLOCK).defaultBlockState();
			for (int x = -56; x <= 56; x++) {
				final int curva = (int) Math.round(Math.sin(x / 14.0) * 4);
				for (int z = 6 + curva; z <= 17 + curva; z++)
					p.level().setBlock(new net.minecraft.core.BlockPos(x, -61, z), agua, 2);
			}
		});
		palco.esperar(5);
	}

	/** Leva o jogador para a beira da água, na frente da canoa. */
	private void margem() {
		palco.fazerNoServidor(p -> {
			double z = ele.getZ();
			while (p.level().getFluidState(net.minecraft.core.BlockPos.containing(ele.getX(), -60.5, z)).is(net.minecraft.tags.FluidTags.WATER))
				z -= 0.5;
			p.teleportTo(ele.getX() + 0.6, -60, z - 0.4);
		});
		olhar();
	}

	// ---------------------------------------------------------------- quem não fica parado

	/** Quem muda de lugar enquanto espera ainda é achado; e a canoa não encosta em cima do barco de ninguém. */
	private void vaiAtras() {
		chamar(Oficio.MASCATE);
		if (ele != null) {
			correrAte(900, () -> distancia() < 26);
			palco.comando("execute as @p at @s run tp @s ~11 ~ ~-9");
			palco.conferir(correrAte(2400, () -> momento().equals("VENDENDO")) && distancia() < 12, "o mascate acha quem mudou de lugar (parou a " + distancia() + ")");
		}
		outro();
		rio(true);
		palco.comando("tp @p 0.5 -60 1.5 0 10");
		palco.esperar(50);
		chamar(Oficio.REGATAO);
		if (ele != null) {
			correrAte(900, () -> distancia() < 22);
			palco.fazerNoServidor(p -> {
				final double x = ele.getX() > 0 ? -26.5 : 26.5; // para o lado de lá
				double z = -6;
				while (!p.level().getFluidState(net.minecraft.core.BlockPos.containing(x, -60.5, z)).is(net.minecraft.tags.FluidTags.WATER))
					z++;
				p.teleportTo(x, -60, z - 3);
			});
			palco.conferir(correrAte(2400, () -> momento().equals("VENDENDO")) && distancia() < 12, "o regatão também (encostou a " + distancia() + ")");
		}
		outro();
		palco.comando("tp @p 0.5 -60 11.5 0 10");
		palco.comando("summon minecraft:oak_boat 0.5 -60 11.5");
		palco.comando("ride @p mount @e[type=minecraft:oak_boat,limit=1]");
		palco.esperar(50);
		palco.conferir(palco.noServidor(Entity::isPassenger), "o jogador está num barco");
		chamar(Oficio.REGATAO);
		if (ele != null) {
			palco.conferir(correrAte(2400, () -> momento().equals("VENDENDO")) && distancia() > 3 && distancia() < 9, "encosta ao lado do barco dele (a " + distancia() + ")");
			olhar();
			palco.esperar(4);
			palco.foto("segue_barco");
			clicarEm(ele);
			palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaLoja")) || distancia() > 5, "de dentro do barco dá para comprar");
			fechar();
		}
		palco.comando("ride @p dismount");
		palco.semNinguem();
		rio(false);
	}

	/** Esquece quem veio e deixa vir outro. */
	private void outro() {
		palco.semNinguem();
		palco.fazerNoServidor(Passagem::testeEsquecer);
		ele = null;
	}

	// ---------------------------------------------------------------- quem está de viagem

	private void deViagem() {
		palco.comando("fill -26 -60 60 26 -53 60 minecraft:stone");
		palco.contexto.getInput().holdKey(o -> o.keyUp);
		palco.esperar(50);
		for (int i = 0; i < 6 && ele == null; i++)
			ele = palco.noServidor(p -> Passagem.testeTrazer(p, Oficio.MASCATE));
		palco.conferir(ele != null, "o mascate vem para quem está de viagem");
		if (ele != null) {
			final Vec3 de = palco.noServidor(p -> ele.position().subtract(p.position()));
			palco.conferir(de.z > 0 && Math.abs(de.x) < de.z, "surge pela frente (a " + Math.round(de.x) + " para o lado e " + Math.round(de.z) + " adiante)");
			palco.conferir(!naVista(), "e fora da vista");
			palco.esperarAte(200, () -> palco.noServidor(p -> p.getZ() > 30));
		}
		palco.contexto.getInput().releaseKey(o -> o.keyUp);
		if (ele != null) {
			palco.conferir(correrAte(1600, () -> momento().equals("VENDENDO")), "os dois se encontram na estrada");
			palco.conferir(distancia() < 12, "ele para perto de quem viaja (a " + distancia() + ")");
			olhar();
			palco.esperar(8);
			palco.foto("viagem");
		}
		palco.semNinguem();
		palco.comando("fill -26 -60 60 26 -53 60 minecraft:air");
	}

	// ---------------------------------------------------------------- quando vem

	private void quando() {
		diaDeVisita();
		conferirQueNaoVem("com spawn_mobs desligado");
		palco.comando("gamerule spawn_mobs true");
		conferirQueVem("de manhã, a céu aberto");
		hora(palco, 10800);
		conferirQueNaoVem("no fim da tarde");
		hora(palco, 17000);
		conferirQueNaoVem("de noite");
		hora(palco, 2000);
		palco.comando("gamemode spectator @p");
		conferirQueNaoVem("para espectador");
		palco.comando("gamemode creative @p");
		palco.fazerNoServidor(p -> p.getAbilities().flying = true);
		conferirQueNaoVem("para quem voa");
		palco.fazerNoServidor(p -> p.getAbilities().flying = false);
		palco.comando("gamemode survival @p");
		palco.comando("tp @p 0.5 -60 60.5 0 0");
		conferirQueNaoVem("para quem acabou de saltar para outro lugar");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.esperar(50);
		conferirQueVem("de volta ao lugar, no mesmo dia");
		palco.comando("gamerule spawn_mobs false");
	}

	/** Leva o calendário até um dia em que alguém viria. */
	private void diaDeVisita() {
		for (int i = 0; i < 4 && !palco.noServidor(p -> Passagem.testeEhDia((ServerLevel) p.level(), null)); i++) {
			palco.comando("time add 24000");
			palco.esperar(2);
		}
	}

	private void conferirQueNaoVem(String oQue) {
		palco.esperar(2);
		palco.conferir(palco.noServidor(p -> Passagem.testeTentar(p) == null), "não vem " + oQue);
	}

	/** O contrário: sem isto, um "não vem" podia ser só falta de caminho. Tira quem veio e esquece a visita. */
	private void conferirQueVem(String oQue) {
		tentar();
		palco.conferir(ele != null, "vem " + oQue);
		palco.semNinguem();
		palco.conferir(palco.noServidor(p -> java.util.stream.IntStream.range(0, 12).allMatch(i -> Passagem.testeTentar(p) == null)), "e só uma vez");
		palco.fazerNoServidor(Passagem::testeEsquecer);
		ele = null;
	}

	/** Como o jogo faz a cada dez segundos, até alguém vir. */
	private void tentar() {
		double pior = 0;
		int i = 0;
		for (; i < 12 && ele == null; i++) {
			final double[] ms = { 0 };
			ele = palco.noServidor(p -> {
				final long t = System.nanoTime();
				final ViajanteEntity v = Passagem.testeTentar(p);
				ms[0] = (System.nanoTime() - t) / 1e6;
				return v;
			});
			pior = Math.max(pior, ms[0]);
		}
		palco.log("tentativa " + i + "; a mais demorada levou " + Math.round(pior * 10) / 10.0 + " ms do servidor");
	}

	/** Trinta dias seguidos: dez visitas, uma em cada três dias. */
	private void umDiaEmTres() {
		palco.comando("gamerule spawn_mobs true");
		final List<Integer> vieram = new ArrayList<>();
		for (int dia = 0; dia < 30; dia++) {
			ele = null;
			for (int i = 0; i < 8 && ele == null; i++)
				ele = palco.noServidor(Passagem::testeTentar);
			if (ele != null)
				vieram.add(dia);
			palco.fazerNoServidor(p -> doMundo(p).forEach(Entity::discard));
			palco.comando("time add 24000");
			palco.esperar(3);
		}
		palco.comando("gamerule spawn_mobs false");
		palco.log("vieram nos dias " + vieram);
		palco.conferir(vieram.size() == 10 || vieram.size() == 11, "em 30 dias vem gente uma vez em cada três (" + vieram.size() + " visitas)");
	}

	// ---------------------------------------------------------------- com os outros

	/** O mascate e o galista não chegam juntos. */
	private void umDeCadaVez() {
		diaDeVisita();
		palco.comando("gamerule spawn_mobs true");
		final GalistaEntity galista = palco.noServidor(p -> Galistas.testeChegar(p, new DadosGalista.Pessoa("Seu Zuza", Aparencia.VAQUEIRO),
				List.of(Palco.galeto("taturico:11", p.getRandom()), Palco.galeto("espinhoco:11", p.getRandom())), new Vec3(0.5, -60, 24.5)));
		palco.esperar(3);
		conferirQueNaoVem("com um galista chegando");
		palco.fazerNoServidor(p -> galista.discard());
		palco.fazerNoServidor(Galistas::testeOutroDia); // senão ele não viria hoje de qualquer jeito
		palco.semNinguem();
		tentar();
		palco.conferir(ele != null, "sem o galista, vem");
		palco.conferir(palco.noServidor(p -> java.util.stream.IntStream.range(0, 12).allMatch(i -> Galistas.testeTentar(p) == null)), "e com ele a caminho o galista espera");
		palco.semNinguem();
		boolean veio = false;
		for (int i = 0; i < 12 && !veio; i++)
			veio = palco.noServidor(p -> Galistas.testeTentar(p) != null);
		palco.conferir(veio, "sem ele, o galista vem");
		palco.semNinguem();
		palco.comando("gamerule spawn_mobs false");
	}

	private void doisJogadores() {
		diaDeVisita();
		palco.fazerNoServidor(p -> Compadre.entrar(p, "Zeca", 4.5, 2.5, "carangoco:12", "cocorrego:11"));
		palco.esperar(50);
		palco.comando("gamerule spawn_mobs true");
		tentar();
		palco.conferir(ele != null, "vem alguém para os dois");
		palco.conferir(palco.noServidor(p -> java.util.stream.IntStream.range(0, 8).allMatch(i -> Passagem.testeTentar(Compadre.achar(p, "Zeca")) == ele)) && quantos() == 1,
				"o mesmo serve aos dois: há um só no mundo");
		palco.comando("gamerule spawn_mobs false");
		palco.conferir(correrAte(2400, () -> momento().equals("VENDENDO")), "ele chega");
		olhar();
		palco.fazerNoServidor(p -> {
			final ServerPlayer z = Compadre.achar(p, "Zeca");
			z.teleportTo(ele.getX() + 3, ele.getY(), ele.getZ() + 3);
			z.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, ele.getEyePosition());
		});
		palco.esperar(8);
		palco.foto("dois");
		palco.conferir(palco.noServidor(p -> List.of(p, Compadre.achar(p, "Zeca")).stream().allMatch(x -> Lugares.de(x).stream().anyMatch(l -> l.tipo().equals("mascate")))), "os dois o têm no mapa");
		emFrente(2.6, 0);
		clicarEm(ele);
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaLoja")), "o primeiro abre a loja");
		palco.fazerNoServidor(p -> Comercio.conversar(Compadre.achar(p, "Zeca"), ele));
		palco.esperar(5);
		palco.conferirIgual("TelaLoja", palco.tela(), "o segundo também conversa, sem fechar a do primeiro");
		fechar();
		palco.fazerNoServidor(p -> Compadre.sair(p, "Zeca"));
		palco.semNinguem();
	}

	/** Ninguém por perto: ele sai do mundo. No mesmo dia, quem volta o encontra no mesmo lugar. */
	private void sairEVoltar() {
		chamar(Oficio.MASCATE);
		palco.conferir(ele != null && correrAte(2400, () -> momento().equals("VENDENDO")), "ele está vendendo");
		if (ele == null)
			return;
		final Vec3 lugar = nele(Entity::position);
		palco.comando("tp @p 800.5 -60 0.5 0 0");
		palco.conferir(palco.esperarComFolga(() -> ele.isRemoved()), "longe de todos, ele sai do mundo");
		palco.esperar(30);
		palco.conferirIgual(0, quantos(), "e não fica ninguém");
		palco.comando("tp @p " + (int) lugar.x + ".5 -60 " + (int) (lugar.z - 30) + ".5 180 0"); // de costas para ele
		palco.acordar(48);
		palco.conferir(correrAte(200, () -> palco.noServidor(p -> Passagem.testeQuem((ServerLevel) p.level())) != null), "no mesmo dia ele está lá de novo");
		ele = palco.noServidor(p -> Passagem.testeQuem((ServerLevel) p.level()));
		if (ele != null) {
			palco.conferir(nele(v -> v.position().distanceTo(lugar)) < 0.6 && momento().equals("VENDENDO"), "no mesmo lugar, vendendo");
			palco.conferir(palco.noServidor(p -> tenda(p) != null && cargueiro(p) != null), "com a toalha e o galeto");
			emFrente(4, 1.5);
			palco.esperar(6);
			palco.foto("volta");
		}
		palco.conferir(palco.noServidor(p -> !ViajanteEntity.TIPO.canSerialize() && !TendaEntity.TIPO.canSerialize()), "nada disso é salvo no mundo");
		saiDoMapa("o mascate");
		outro();

		palco.comando("tp @p 0.5 -60 1.5 0 0");
		palco.acordar(48);
		palco.comando("setblock 0 -60 11 minecraft:bell[facing=north,attachment=floor]");
		palco.esperar(5);
		FeiraNoPalco.abrir(palco, FeiraNoPalco.SINO);
		correrAte(3600, () -> MapaCena.noMapa(palco, "mascate"));
		saiDoMapa("a feira");
		palco.comando("setblock 0 -60 11 minecraft:air");
	}

	/** Quem viu e foi para longe os tem no mapa enquanto eles estão lá. Às cinco eles vão embora, mesmo sem ninguém por perto para ver. */
	private void saiDoMapa(String quem) {
		palco.conferir(MapaCena.noMapa(palco, "mascate"), quem + " está no mapa de quem viu");
		palco.comando("tp @p 800.5 -60 0.5 0 0");
		palco.conferir(palco.esperarComFolga(() -> quantos() == 0), "longe de todos, sai do mundo");
		palco.esperar(30);
		palco.conferir(MapaCena.noMapa(palco, "mascate"), "de dia, continua no mapa");
		hora(palco, 11050);
		palco.esperar(30);
		palco.conferir(!MapaCena.noMapa(palco, "mascate"), "depois das cinco, já não: foi embora");
		hora(palco, 2000);
	}

	// ---------------------------------------------------------------- ajudas

	private void chamar(Oficio quem) {
		int i = 0;
		for (; i < 12 && ele == null; i++)
			ele = palco.noServidor(p -> Passagem.testeTrazer(p, quem));
		palco.conferir(ele != null, quem.id() + " vem (tentativa " + i + ")" + (ele == null ? "" : ": " + nele(v -> v.getCustomName().getString())));
	}

	/** O servidor vive depressa até a condição valer (ou até o limite, em ticks). */
	private boolean correrAte(int limite, BooleanSupplier condicao) {
		return correrAte(palco, limite, condicao);
	}

	/** Leva o relógio a esta hora (em ticks) do mesmo dia. */
	static void hora(Palco palco, int hora) {
		palco.comando("time set " + palco.noServidor(p -> p.level().getDayTime() / 24000 * 24000 + hora));
	}

	static boolean correrAte(Palco palco, int limite, BooleanSupplier condicao) {
		for (int i = 0; i < limite && !condicao.getAsBoolean(); i += 8)
			Relogio.acelerar(palco, 8);
		return condicao.getAsBoolean();
	}

	private <T> T nele(Function<ViajanteEntity, T> f) {
		return palco.noServidor(p -> f.apply(ele));
	}

	private String momento() {
		return nele(Passagem::testeMomento);
	}

	/** De nenhum lugar na frente da toalha o galeto ou a carga dele fica entre quem olha e o mascate. */
	static boolean aVista(ViajanteEntity v, GaloEntity galo) {
		final AABB carga = galo.getBoundingBox().inflate(0.6, 0.6, 0.6);
		for (int g = -45; g <= 45; g += 15)
			if (carga.clip(v.getEyePosition().add(Vec3.directionFromRotation(0, v.getYRot() + g).scale(5)), v.getEyePosition()).isPresent())
				return false;
		return true;
	}

	private String fala() {
		return nele(v -> v.fala().getString().isEmpty() ? "" : v.fala().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t ? t.getKey() : v.fala().getString());
	}

	private double distancia() {
		return palco.noServidor(p -> Math.round(ele.distanceTo(p) * 10) / 10.0);
	}

	private boolean naVista() {
		return palco.noServidor(p -> p.getViewVector(1).dot(ele.getEyePosition().subtract(p.getEyePosition()).normalize()) > 0.35 && p.hasLineOfSight(ele));
	}

	static List<Entity> doMundo(ServerPlayer p) {
		final List<Entity> l = new ArrayList<>();
		for (ServerLevel m : p.level().getServer().getAllLevels())
			m.getAllEntities().forEach(e -> {
				if (e instanceof ViajanteEntity || e instanceof TendaEntity || e instanceof GaloEntity g && g.papel().copia())
					l.add(e);
			});
		return l;
	}

	private int quantos() {
		return palco.noServidor(p -> (int) doMundo(p).stream().filter(ViajanteEntity.class::isInstance).count());
	}

	static GaloEntity cargueiro(ServerPlayer p) {
		return doMundo(p).stream().filter(e -> e instanceof GaloEntity g && g.papel() == Papel.CARGUEIRO).map(GaloEntity.class::cast).findFirst().orElse(null);
	}

	private static TendaEntity tenda(ServerPlayer p) {
		return doMundo(p).stream().filter(TendaEntity.class::isInstance).map(TendaEntity.class::cast).findFirst().orElse(null);
	}

	/** Quantos graus faltam para o galeto dele ficar de frente para o jogador, como o jogador vê. */
	private long viradoPara() {
		final int id = palco.noServidor(p -> ele.getVehicle().getId());
		return palco.noCliente(mc -> {
			final LivingEntity g = (LivingEntity) mc.level.getEntity(id);
			return (long) Math.abs(Mth.wrapDegrees(Estrada.giro(g.position(), mc.player.position()) - g.yBodyRot));
		});
	}

	private void sumirNaEstrada() {
		olhar();
		palco.comando("execute as @p at @s run tp @s ~ ~ ~ ~180 0");
		palco.conferir(correrAte(3000, () -> ele.isRemoved()), "some quando ninguém está olhando");
		palco.conferir(distancia() > 27, "e já longe: a " + distancia());
	}

	private void ninguemSobrou(String quando) {
		palco.esperar(4);
		palco.conferirIgual(List.of(), palco.noServidor(p -> doMundo(p).stream().map(e -> e.getType().toShortString()).toList()), "ninguém sobrou no mundo: " + quando);
	}

	/** Vira a cabeça do jogador para ele. */
	private void olhar() {
		olhar(palco, ele);
	}

	static void olhar(Palco palco, Entity e) {
		palco.comando("execute as @p at @s anchored eyes run tp @s ~ ~ ~ facing entity " + e.getStringUUID() + " eyes");
		palco.esperar(3);
	}

	/**
	 * Uma foto dele de perto, a tantos graus da frente dele, e o jogador volta para onde estava. Quem fotografa é espectador: ele não
	 * chega "perto do freguês" por causa da foto.
	 */
	private void deLado(String nome, double longe, double graus, double alto, int campo) {
		interfaceLigada(false);
		campoDeVisao(campo);
		fotografar(palco, ele, nome, longe, graus, alto);
		interfaceLigada(true);
		campoDeVisao(70);
		palco.esperar(2);
	}

	/** A câmera a esta distância, a tantos graus da frente dele e tanto acima do meio dele. */
	static void fotografar(Palco palco, Entity quem, String nome, double longe, double graus, double alto) {
		final Vec3 antes = palco.noServidor(Entity::position);
		palco.fazerNoServidor(p -> {
			p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
			final Vec3 meio = quem.position().add(0, quem.isPassenger() ? 0.1 : 1, 0), d = Vec3.directionFromRotation(0, quem.getYRot() + (float) graus).scale(longe);
			p.teleportTo(meio.x + d.x, meio.y + alto - p.getEyeHeight(), meio.z + d.z);
			p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, meio);
		});
		palco.esperar(3);
		palco.foto(nome);
		palco.fazerNoServidor(p -> {
			p.teleportTo(antes.x, antes.y, antes.z);
			p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		});
	}

	/** Põe o jogador a esta distância dele, na linha em que já estava, olhando para ele. */
	private void aoLado(double longe) {
		palco.fazerNoServidor(p -> {
			final Vec3 d = p.position().subtract(ele.position()).multiply(1, 0, 1).normalize().scale(longe);
			p.teleportTo(ele.getX() + d.x, -60, ele.getZ() + d.z);
		});
		olhar();
	}

	/** Põe o jogador na frente do balcão dele: a esta distância e tanto para o lado. */
	private void emFrente(double longe, double lado) {
		palco.fazerNoServidor(p -> {
			final Vec3 f = Vec3.directionFromRotation(0, ele.getYRot());
			p.teleportTo(ele.getX() + f.x * longe - f.z * lado, -60, ele.getZ() + f.z * longe + f.x * lado);
		});
		olhar();
	}

	private void clicarEm(Entity e) {
		clicarEm(palco, e);
	}

	static void clicarEm(Palco palco, Entity e) {
		olhar(palco, e);
		palco.fazerNoCliente(mc -> mc.gameMode.interact(mc.player, mc.level.getEntity(e.getId()), InteractionHand.MAIN_HAND));
		palco.esperar(4);
	}

	private void fechar() {
		palco.fazerNoCliente(mc -> {
			if (mc.screen != null)
				mc.screen.onClose();
		});
		palco.esperar(6);
	}

	private void interfaceLigada(boolean liga) {
		palco.fazerNoCliente(mc -> mc.options.hideGui = !liga);
	}

	private void campoDeVisao(int graus) {
		palco.fazerNoCliente(mc -> mc.options.fov().set(graus));
	}
}
