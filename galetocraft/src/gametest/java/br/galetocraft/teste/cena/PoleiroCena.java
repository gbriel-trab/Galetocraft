package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import com.mojang.authlib.GameProfile;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.AcessoPoleiro;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.client.tela.TelaPoleiro;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.trabalho.base.AcessoBase;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** O poleiro de casa: escolher quem mora, a vida no terreiro, a disputa do fim da tarde, a noite, a manhã e os casos ruins. */
public final class PoleiroCena implements CenaNoJogo {
	private static final BlockPos AQUI = new BlockPos(0, -60, 8), OUTRO = new BlockPos(6, -60, 8);
	/** GALETO_POLEIRO=tela,tarde... roda só algumas partes. */
	private static final String SO = System.getenv().getOrDefault("GALETO_POLEIRO", "");
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("fill -16 -60 -16 24 -50 24 air");
		palco.fazerNoServidor(p -> {
			p.setAttached(Plumas.TIPO, List.of());
			p.setAttached(Moradores.TIPO, Map.of());
			AcessoBase.semBase(p);
			EquipeTreinador eq = new EquipeTreinador(List.of(), List.of(), true, true);
			for (String g : new String[] { "taturico:14", "faiscoco:22", "cocorak:31", "quartzalo:9", "axococo:17", "vagalo:12", "esporoco:26", "castoroco:8",
					"libeloco:19", "frankoco:40", "pirococo:33", "morcegalo:5", "salambrasa:11" })
				eq = eq.comCapturado(Palco.galeto(g, p.getRandom()));
			final UUID um = eq.equipe().get(0).id();
			EquipeTreinador.gravar(p, eq.mudar(um, g -> g.comMemoria(g.memoria().comApelido("#teimoso"))));
		});
		palco.conferir(palco.noServidor(p -> por(p, AQUI)), "o poleiro entra virado para o jogador");
		if (parte("tela"))
			tela();
		palco.comando("tp @p 0.5 -60 3.5 0 10");
		palco.fazerNoServidor(p -> p.setAttached(Plumas.TIPO, Plumas.MESTRES));
		morar(0, 1, 2, 3, 4, 5, 6, 7, 8, 9);
		palco.conferirIgual(10, palco.noServidor(p -> Moradores.de(p).size()), "com as plumas, cabem dez moradores");
		palco.conferir(MapaCena.noMapa(palco, "poleiro"), "e o poleiro deles aparece no mapa");
		palco.esperar(25);
		if (parte("dia"))
			dia();
		if (parte("tarde"))
			tarde();
		if (parte("noite"))
			noiteEManha();
		if (parte("cliques"))
			cliques();
		if (parte("longe"))
			longe();
		if (parte("rinha"))
			rinhaPerto();
		if (parte("amanhecer"))
			rinhaAoAmanhecer();
		if (parte("anoitecer"))
			rinhaAoAnoitecer();
		if (parte("sair"))
			sair();
		if (parte("vila"))
			vila();
		palco.comando("fill -16 -60 -16 24 -50 24 air");
		palco.comando("time set noon");
	}

	// ---------------------------------------------------------------- atalhos

	private static boolean parte(String nome) {
		return SO.isEmpty() || List.of(SO.split(",")).contains(nome);
	}

	static boolean por(ServerPlayer p, BlockPos onde) {
		p.setYRot(0);
		final ItemStack item = new ItemStack(PoleiroBlock.POLEIRO);
		p.setItemInHand(InteractionHand.MAIN_HAND, item);
		p.gameMode.useItemOn(p, p.level(), item, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(onde.below()).add(0, 0.5, 0), Direction.UP, onde.below(), false));
		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		return memoria(p, onde) != null && memoria(p, onde).ehDe(p);
	}

	private static PoleiroMemoria memoria(ServerPlayer p, BlockPos onde) {
		return p.level().getBlockEntity(onde) instanceof PoleiroMemoria m ? m : null;
	}

	private static List<GaloEntity> corpos(ServerPlayer p) {
		return memoria(p, AQUI) == null ? List.of() : Moradores.testeCorpos(memoria(p, AQUI));
	}

	/** Quem está no chão, de pé ou deitado. */
	private static Stream<GaloEntity> noChao(ServerPlayer p) {
		return corpos(p).stream().filter(g -> g.getY() < -59.9);
	}

	private static float paraOPoleiro(GaloEntity g) {
		return (float) (Math.toDegrees(Math.atan2(8.5 - g.getZ(), 0.5 - g.getX())) - 90);
	}

	/** Os pares do chão que estão mais perto um do outro do que o tamanho deles pede. */
	private static List<String> apertados(ServerPlayer p) {
		final List<GaloEntity> l = noChao(p).toList();
		final List<String> r = new ArrayList<>();
		for (int i = 0; i < l.size(); i++)
			for (int j = i + 1; j < l.size(); j++) {
				final double d = l.get(i).position().subtract(l.get(j).position()).horizontalDistance();
				if (d < (l.get(i).getBbWidth() + l.get(j).getBbWidth()) * 0.95 - 0.1) // cada um se ajeita no lugar marcado
					r.add(String.format(Locale.ROOT, "%s e %s a %.2f", l.get(i).especie(), l.get(j).especie(), d));
			}
		return r;
	}

	private int quantos() {
		return palco.noServidor(p -> corpos(p).size());
	}

	private String cena() {
		return palco.noServidor(p -> Moradores.testeCena(memoria(p, AQUI)));
	}

	private boolean esperarCena(String nome, int limite) {
		return palco.esperarAte(limite, () -> cena().startsWith(nome));
	}

	private void olhar(Vec3 olho, Vec3 alvo) {
		final Vec3 d = alvo.subtract(olho);
		palco.comando(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f", olho.x, olho.y - 1.62, olho.z, Math.toDegrees(Math.atan2(-d.x, d.z)),
				-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))));
		palco.esperar(6);
	}

	private void deFrente(double longe, double lado) {
		olhar(new Vec3(0.5 + lado, -57.6, 8 - longe), new Vec3(0.5, -59.1, 8));
	}

	private void mouse(String parte, int i, int botao) {
		final double[] onde = palco.noCliente(mc -> {
			final int[] o = ((TelaPoleiro) mc.screen).onde(parte, i);
			final double e = mc.getWindow().getGuiScale();
			return new double[] { o[0] * e, o[1] * e };
		});
		palco.contexto.getInput().setCursorPos(onde[0], onde[1]);
		palco.esperar(1);
		if (botao >= 0) {
			palco.contexto.getInput().pressMouse(botao);
			palco.esperar(3);
		}
	}

	/** Clica no poleiro com o botão de verdade, tirando antes quem estiver na frente. Devolve se a tela dele abriu. */
	private boolean abrirTela() {
		olhar(new Vec3(0.5, -58.38, 5.2), new Vec3(0.5, -59.3, 8.5));
		// um morador ainda pode passar na frente bem na hora: aí se clica de novo, como faria quem joga
		for (int vez = 0; vez < 4; vez++) {
			palco.fazerNoServidor(p -> corpos(p).stream().filter(g -> g.distanceTo(p) < 5).forEach(g -> g.snapTo(6, -60, 1, 0, 0)));
			palco.esperar(3);
			palco.contexto.getInput().pressKey(o -> o.keyUse);
			if (palco.esperarAte(20, () -> palco.tela().equals("TelaPoleiro")))
				return true;
			palco.fazerNoCliente(mc -> mc.setScreen(null));
		}
		return false;
	}

	private int moram() {
		return palco.noCliente(mc -> Moradores.de(mc.player).size());
	}

	private void morar(int... quais) {
		palco.fazerNoServidor(p -> {
			for (int i : quais)
				Moradores.atender(p, new Moradores.Morar(AQUI, EquipeTreinador.de(p).todos().get(i).id(), true));
		});
	}

	// ---------------------------------------------------------------- a tela

	private void tela() {
		palco.conferir(abrirTela(), "clicar abre a tela do poleiro");
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		mouse("vaga", 1, -1);
		palco.foto("tela_vazia");
		for (int i = 0; i < 3; i++)
			mouse("ninho", i, 0);
		palco.conferirIgual(3, moram(), "três cliques, três moradores");
		palco.conferir(palco.noServidor(p -> p.getAdvancements().getOrStartProgress(p.level().getServer().getAdvancements()
				.get(GaletocraftMod.id("caderneta/" + Caderneta.Meta.POLEIRO.id()))).isDone()), "meta POLEIRO na caderneta");
		mouse("ninho", 3, 0);
		palco.conferirIgual(3, moram(), "sem vaga, o quarto não entra");
		palco.conferir(palco.noServidor(p -> !Moradores.atender(p, new Moradores.Morar(AQUI, EquipeTreinador.de(p).todos().get(3).id(), true))),
				"nem mandando o pacote direto");
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		palco.esperar(6);
		palco.foto("tela_cheia");
		palco.fazerNoServidor(p -> p.setAttached(Plumas.TIPO, List.of("mare", "faisca")));
		palco.esperar(3);
		mouse("ninho", 3, 0);
		palco.conferirIgual(4, moram(), "dois Mestres vencidos: cinco vagas, o quarto entra");
		mouse("vaga", 0, 0);
		palco.conferirIgual(3, moram(), "clicar em quem está na vara o tira dali");
		palco.esperar(6);
		mouse("vaga", 1, -1);
		palco.foto("tela_cinco_vagas");
		palco.contexto.getInput().resizeWindow(1920, 1080);
		palco.esperar(4);
		mouse("ninho", 6, -1);
		palco.foto("tela_1080");
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.esperar(4);
		mouse("ninho", 2, 1);
		palco.conferirIgual("TelaGaleto", palco.tela(), "botão direito abre a ficha");
		palco.fazerNoCliente(mc -> mc.screen.onClose());
		palco.conferirIgual("TelaPoleiro", palco.tela(), "e a ficha volta para o poleiro");

		// pacotes mentirosos
		palco.conferir(palco.noServidor(p -> !Moradores.atender(p, new Moradores.Morar(AQUI, UUID.randomUUID(), true))
				&& !Moradores.atender(p, new Moradores.Morar(AQUI.above(), EquipeTreinador.de(p).todos().get(5).id(), true))
				&& !Moradores.atender(p, new Moradores.Morar(AQUI.offset(0, 0, 40), EquipeTreinador.de(p).todos().get(5).id(), true))
				&& !Moradores.atender(p, new Moradores.Morar(AQUI, EquipeTreinador.de(p).todos().get(5).id(), false))), "galeto dos outros, lugar errado e sem poleiro: nada acontece");
		palco.conferir(palco.noServidor(p -> {
			final Vec3 era = p.position();
			p.setPos(0.5, -60, -4.5);
			final boolean foi = Moradores.atender(p, new Moradores.Morar(AQUI, EquipeTreinador.de(p).todos().get(5).id(), true));
			p.setPos(era);
			return !foi;
		}), "de longe do poleiro também não");
		palco.fazerNoCliente(mc -> mc.setScreen(null));

		// outro poleiro divide as mesmas vagas
		palco.conferir(palco.noServidor(p -> {
			p.teleportTo(3.5, -60, 5.5);
			final boolean pos = por(p, OUTRO);
			final UUID um = EquipeTreinador.de(p).todos().get(1).id(), novo = EquipeTreinador.de(p).todos().get(6).id(), sobra = EquipeTreinador.de(p).todos().get(7).id();
			return pos && Moradores.atender(p, new Moradores.Morar(OUTRO, novo, true)) && Moradores.atender(p, new Moradores.Morar(OUTRO, um, true))
					&& Moradores.de(p).size() == 4 && Moradores.atender(p, new Moradores.Morar(OUTRO, sobra, true))
					&& !Moradores.atender(p, new Moradores.Morar(OUTRO, EquipeTreinador.de(p).todos().get(8).id(), true));
		}), "dois poleiros dividem as vagas; quem já mora só muda de casa");
		palco.esperar(25);
		palco.fazerNoServidor(p -> Moradores.testeCorpos(memoria(p, OUTRO)).forEach(g -> palco.log("no outro: " + g.especie())));
		abrirTela();
		mouse("vaga", 3, -1);
		palco.foto("tela_dois_poleiros");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("setblock 6 -60 8 air");
		palco.esperar(25);
		palco.conferirIgual(2, moram(), "quebrar o outro poleiro devolve as vagas dele");
	}

	// ---------------------------------------------------------------- de dia

	private void dia() {
		// um poço, uma poça e uma porta aberta no caminho deles
		palco.comando("fill -6 -63 4 -4 -61 6 air");
		palco.comando("fill 5 -61 11 7 -61 13 water");
		palco.comando("fill -8 -60 13 -3 -57 18 oak_planks hollow");
		palco.comando("setblock -5 -60 13 oak_door[half=lower,facing=south,open=true]");
		palco.comando("setblock -5 -59 13 oak_door[half=upper,facing=south,open=true]");
		// quem passeava bem ali não fica preso na casa que acabou de nascer
		palco.fazerNoServidor(p -> corpos(p).stream().filter(g -> g.getX() > -9 && g.getX() < -2 && g.getZ() > 12 && g.getZ() < 19).forEach(g -> g.snapTo(3.5, -60, 5.5, 0, 0)));
		deFrente(8, 3);
		palco.esperarAte(60, () -> quantos() == 10);
		palco.conferirIgual(10, quantos(), "os dez no terreiro");
		palco.foto("dia_chegando");
		double maisLonge = 0;
		int ruins = 0, dentro = 0;
		for (int i = 0; i < 20; i++) {
			Relogio.acelerar(palco, 120);
			final double[] r = palco.noServidor(p -> {
				double l = 0, m = 0, d = 0;
				for (GaloEntity g : corpos(p)) {
					l = Math.max(l, Math.hypot(g.getX() - 0.5, g.getZ() - 8.5));
					if (g.isInWater() || g.getY() < -60.6 || g.getY() > -58.9) {
						m++;
						palco.log(String.format(Locale.ROOT, "fora do chão: %s em %.2f %.2f %.2f", g.especie(), g.getX(), g.getY(), g.getZ()));
					}
					if (g.getX() > -8 && g.getX() < -3 && g.getZ() > 13 && g.getZ() < 18)
						d++;
				}
				return new double[] { l, m, d };
			});
			maisLonge = Math.max(maisLonge, r[0]);
			ruins += (int) r[1];
			dentro += (int) r[2];
		}
		palco.conferir(maisLonge > 3 && maisLonge < 14, "passeiam em volta do poleiro (até " + maisLonge + " blocos)");
		palco.conferirIgual(0, ruins, "ninguém cai no poço nem na água");
		palco.conferirIgual(0, dentro, "ninguém entra pela porta aberta");
		palco.conferir(palco.noServidor(p -> corpos(p).stream().allMatch(g -> g.papel() == Papel.MORADOR && !g.desafiavel() && !g.capturavel() && !g.shouldBeSaved()
				&& !g.isPushable() && !g.hurtServer(p.level(), p.damageSources().playerAttack(p), 5))), "cópias: não se fere, não se empurra, não se captura e não se salva");
		deFrente(8, -3);
		palco.foto("dia_passeando");
		palco.fazerNoServidor(p -> {
			corpos(p).get(0).snapTo(-4.5, -63, 5.5, 0, 0);
			corpos(p).get(4).snapTo(6.5, -61, 12.5, 0, 0);
			corpos(p).get(5).snapTo(30, -60, 30, 0, 0);
		});
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> corpos(p).size() == 10
				&& corpos(p).stream().allMatch(g -> g.getY() > -60.6 && !g.isInWater() && Math.hypot(g.getX() - 0.5, g.getZ() - 8.5) < 14))),
				"quem é jogado no poço, na água ou para longe volta ao terreiro");
	}

	// ---------------------------------------------------------------- a disputa

	private String topo() {
		return palco.noServidor(p -> corpos(p).stream().filter(g -> g.getY() > -58.3 && Math.hypot(g.getX() - 0.5, g.getZ() - 8.5) < 0.3).map(GaloEntity::especie)
				.findFirst().orElse("ninguém"));
	}

	private void tarde() {
		palco.comando("time set 11350");
		palco.esperar(12);
		palco.conferir(cena().startsWith("CHAMANDO"), "no fim da tarde eles são chamados: " + cena());
		olhar(new Vec3(1.6, -57.9, 2.2), new Vec3(0.5, -58.9, 7.4));
		palco.conferir(esperarCena("ENCARANDO", 360), "os que cabem se encaram: " + cena());
		palco.esperar(26);
		palco.foto("disputa_1");
		palco.esperar(88);
		palco.foto("disputa_2");
		palco.conferir(esperarCena("SUBINDO", 200), "um desiste: " + cena());
		palco.esperar(9);
		palco.foto("disputa_3_pulo");
		palco.esperar(28);
		palco.foto("disputa_4_canto");
		palco.conferir(esperarCena("DORMINDO", 200), "todos no lugar: " + cena());
		palco.esperar(10);
		palco.foto("disputa_5_varas");
		final String hoje = topo();
		palco.conferir(!hoje.equals("ninguém") && !hoje.equals("cocorak"), "um ganhou o topo: " + hoje);
		palco.conferirIgual(3L, palco.noServidor(p -> corpos(p).stream().filter(g -> Math.hypot(g.getX() - 0.5, g.getZ() - 8.5) < 0.8).count()), "três varas ocupadas");

		// no dia seguinte, outro
		palco.comando("time add 12000");
		// o do alto só desce depois da fila de cantos, que dura uns dez segundos
		palco.conferir(esperarCena("SOLTOS", 500), "de manhã voltam a passear: " + cena());
		palco.comando("time add 12000");
		palco.esperar(12);
		esperarCena("DORMINDO", 900);
		palco.conferir(!hoje.equals(topo()) && !topo().equals("ninguém"), "o vencedor muda: ontem " + hoje + ", hoje " + topo());
	}

	// ---------------------------------------------------------------- dormir e acordar

	private void noiteEManha() {
		palco.comando("time set 14000");
		olhar(new Vec3(2.4, -57.6, 3), new Vec3(0.5, -58.9, 8.6));
		palco.conferir(palco.esperarAte(700, () -> palco.noServidor(p -> corpos(p).stream().allMatch(GaloEntity::isDormindo))), "de noite todos dormem: " + cena());
		palco.fazerNoCliente(mc -> mc.options.gamma().set(1.0));
		palco.comando("effect give @p night_vision 60 0 true");
		palco.esperar(10);
		palco.foto("noite");
		deFrente(5, -4);
		palco.foto("noite_lado");
		palco.fazerNoServidor(p -> palco.log("sobreposição: " + corpos(p).stream().map(g -> g.especie() + String.format(Locale.ROOT, " %.1f %.1f %.1f", g.getX(), g.getY() + 60, g.getZ())).toList()));
		palco.conferirIgual(List.of(), palco.noServidor(PoleiroCena::apertados), "quem dorme no chão não dorme dentro do outro");
		palco.conferir(palco.noServidor(p -> noChao(p).allMatch(g -> Math.abs(Mth.degreesDifference(g.getYRot(), paraOPoleiro(g))) < 26)), "e dorme de cara para o poleiro");
		palco.comando("effect clear @p");
		// amanhece de verdade: os de baixo descem, e o do alto espera a vez dele na fila de cantos
		Relogio.comandos(palco, "time set 23400", "gamerule advance_time true");
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> corpos(p).stream().filter(g -> g.getY() > -59.7).count()) == 1), "de manhã os de baixo descem: " + cena());
		palco.foto("manha_canto");
		palco.conferir(esperarCena("SOLTOS", 500), "e o do alto, depois de cantar: " + cena());
		palco.comando("gamerule advance_time false");
		palco.conferir(palco.noServidor(p -> corpos(p).stream().allMatch(g -> g.getY() < -58.9 && !g.isNoGravity() && !g.isDormindo())), "todos no chão, acordados: "
				+ palco.noServidor(p -> corpos(p).stream().map(g -> g.especie() + String.format(Locale.ROOT, " y%.1f", g.getY() + 60) + (g.isNoGravity() ? " no ar" : "") + (g.isDormindo() ? " dormindo" : "")).toList()));
		final List<Vec3> antes = palco.noServidor(p -> corpos(p).stream().map(GaloEntity::position).toList());
		Relogio.acelerar(palco, 600);
		palco.conferir(palco.noServidor(p -> java.util.stream.IntStream.range(0, antes.size()).filter(i -> corpos(p).get(i).position().distanceTo(antes.get(i)) > 1).count()) >= 5,
				"e saem para passear");
		palco.comando("time set noon");
	}

	// ---------------------------------------------------------------- cliques

	private void cliques() {
		// um morador parado bem na frente do jogador
		palco.comando("tp @p 0.5 -60 0.5 0 20");
		final java.util.function.Consumer<Boolean> naFrente = b -> palco.fazerNoServidor(p -> corpos(p).stream().filter(g -> g.especie().equals("taturico")).forEach(g -> {
			g.setNoAi(b);
			g.snapTo(0.5, -60, 2.6, 180, 0);
		}));
		naFrente.accept(true);
		palco.esperar(6);
		palco.foto("nome_na_mira");
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.conferir(palco.esperarAte(20, () -> palco.tela().equals("TelaGaleto")), "o dono clica no morador e vê a ficha (" + palco.tela() + ")");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		// o poleiro passa a ser de um amigo que não está no jogo
		final Map<UUID, net.minecraft.core.GlobalPos> casas = palco.noServidor(Moradores::de);
		palco.fazerNoServidor(p -> {
			final ServerPlayer amigo = FakePlayer.get(p.level(), new GameProfile(UUID.randomUUID(), "Severina"));
			EquipeTreinador.gravar(amigo, EquipeTreinador.de(p));
			amigo.setAttached(Moradores.TIPO, Moradores.de(p));
			AcessoPoleiro.dono(memoria(p, AQUI), amigo);
		});
		palco.esperar(30);
		palco.conferirIgual(10, quantos(), "o dono fora do jogo: os moradores continuam");
		naFrente.accept(true);
		palco.esperar(4);
		PlumasCena.ouvir();
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.esperar(6);
		palco.conferirIgual("nenhuma", palco.tela(), "visitante clica no morador: nenhuma tela");
		palco.conferir(PlumasCena.LEU.stream().anyMatch(m -> m.contains("Severina")), "só lê de quem é: " + PlumasCena.LEU);
		palco.foto("visita_morador");
		naFrente.accept(false);
		palco.conferir(abrirTela(), "visitante abre a tela do poleiro");
		mouse("vaga", 0, -1);
		palco.foto("visita_tela");
		palco.conferir(palco.noServidor(p -> !Moradores.atender(p, new Moradores.Morar(AQUI, EquipeTreinador.de(p).todos().get(11).id(), true))), "visitante não muda quem mora ali");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.conferir(palco.noServidor(p -> {
			final PoleiroMemoria a = memoria(p, AQUI), b = AcessoPoleiro.salvarELer(a);
			return b.dono().equals(a.dono()) && b.nomeDoDono().equals("Severina") && b.retratos().size() == 10
					&& b.retratos().get(0).memoria().apelido().equals("#teimoso") && b.retratos().get(0).individuo().nivel() == 14;
		}), "o retrato dos moradores fica salvo no poleiro");
		palco.fazerNoServidor(p -> {
			p.setAttached(Moradores.TIPO, casas);
			AcessoPoleiro.dono(memoria(p, AQUI), p);
		});
	}

	// ---------------------------------------------------------------- longe e de volta

	private void longe() {
		final List<UUID> eram = palco.noServidor(p -> corpos(p).stream().map(GaloEntity::getUUID).toList());
		palco.comando("tp @p 0.5 -60 -50.5 0 0");
		palco.esperar(25);
		palco.conferirIgual(10, quantos(), "a 58 blocos ainda estão lá");
		palco.comando("tp @p 0.5 -60 -62.5 0 0");
		palco.esperar(25);
		palco.conferirIgual(0, quantos(), "a 70 blocos somem");
		palco.conferir(palco.noServidor(p -> eram.stream().allMatch(id -> p.level().getEntity(id) == null)), "e não sobra ninguém no mundo");
		palco.comando("time set 15000");
		palco.comando("tp @p 0.5 -60 -30.5 0 0");
		palco.esperar(30);
		palco.conferir(quantos() == 10 && palco.noServidor(p -> corpos(p).stream().allMatch(GaloEntity::isDormindo)), "quem chega de noite encontra todos dormindo: " + cena());
		palco.conferir(!topo().equals("ninguém"), "um no topo: " + topo());
		palco.comando("time set noon");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		esperarCena("SOLTOS", 400);
	}

	// ---------------------------------------------------------------- Rinha por perto

	private void rinhaPerto() {
		palco.conferir(LutaDeTeste.contraIndomado(palco, "vagalo:3"), "Rinha perto do poleiro começou");
		palco.esperar(75);
		palco.conferirIgual(0L, palco.noServidor(p -> {
			final List<GaloEntity> lutam = Palco.galetos(p).stream().filter(GaloEntity::emRinha).toList();
			final Vec3 meio = lutam.stream().map(GaloEntity::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / lutam.size());
			return corpos(p).stream().filter(g -> g.position().subtract(meio).horizontalDistance() < 8.5).count();
		}), "nenhum morador dentro da arena (" + cena() + ")");
		palco.foto("rinha_perto");
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.ateOFim(palco, true);
		palco.esperarAte(400, () -> palco.noServidor(p -> !br.galetocraft.rinha.GerenciadorRinhas.emCena(p)));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.conferir(palco.esperarAte(80, () -> quantos() == 10 && !cena().contains("ASSISTINDO")), "depois da Rinha voltam todos a passear: " + cena());
	}

	/** Uma Rinha por perto na hora de acordar: ninguém fica dormindo o dia inteiro por causa dela. */
	private void rinhaAoAmanhecer() {
		palco.comando("time set 14000");
		palco.comando("tp @p 0.5 -60 -14.5 180 10");
		palco.conferir(palco.esperarAte(700, () -> quantos() == 10 && palco.noServidor(p -> corpos(p).stream().allMatch(GaloEntity::isDormindo))), "todos dormem: " + cena());
		palco.conferir(LutaDeTeste.lancarNoIndomado(palco, "vagalo:3"), "Rinha de madrugada, longe o bastante para não os acordar");
		palco.esperar(12); // o poleiro olha as Rinhas duas vezes por segundo
		// os cinco do Bando saíram do terreiro para lutar; ficam os cinco do Plantel
		palco.conferir(palco.noServidor(p -> corpos(p).size() == 5 && corpos(p).stream().allMatch(GaloEntity::isDormindo)), "continuam dormindo: " + cena());
		palco.comando("time set 23400");
		palco.esperar(30);
		palco.fazerNoServidor(p -> br.galetocraft.rinha.GerenciadorRinhas.testeAcabar(p, br.galetocraft.rinha.EventosRinha.Fim.VITORIA));
		palco.conferir(palco.esperarAte(500, () -> palco.noServidor(p -> !br.galetocraft.rinha.GerenciadorRinhas.emRinha(p) && !br.galetocraft.rinha.GerenciadorRinhas.emCena(p))), "a Rinha acabou");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.conferir(palco.esperarAte(120, () -> quantos() == 10 && palco.noServidor(p -> corpos(p).stream().noneMatch(GaloEntity::isDormindo)) && !cena().contains("ESPERANDO")),
				"amanheceu durante a Rinha: depois dela todos acordam e passeiam: " + cena());
		palco.comando("time set noon");
		palco.semNinguem();
	}

	/** Uma Rinha por perto no fim da tarde, com gente no chão ainda de olho aberto: levantam para ver, e depois dela dormem. */
	private void rinhaAoAnoitecer() {
		palco.comando("tp @p 0.5 -60 -14.5 180 10");
		// quem fica no chão fecha os olhos de 10 a 20 segundos depois de chamado, e a disputa das varas às vezes demora mais do que
		// isso: tenta duas tardes; no fim, um dos que já pegaram no sono abre os olhos
		for (int i = 0; i < 2 && (i == 0 || palco.noServidor(p -> noChao(p).allMatch(GaloEntity::isDormindo))); i++) {
			palco.comando("time set noon");
			esperarCena("SOLTOS", 500);
			palco.comando("time set 12100");
			esperarCena("DORMINDO", 900);
		}
		// quem ainda está acordado pode pegar no sono enquanto a Rinha abre; quem já dormiu e foi acordado, não
		palco.fazerNoServidor(p -> noChao(p).filter(GaloEntity::isDormindo).findFirst().ifPresent(g -> g.setDormindo(false)));
		palco.conferir(palco.noServidor(p -> noChao(p).anyMatch(g -> !g.isDormindo())), "ao anoitecer ainda há no chão quem esteja de olho aberto: " + cena());
		palco.conferir(LutaDeTeste.lancarNoIndomado(palco, "vagalo:3"), "Rinha ao anoitecer");
		palco.conferir(palco.esperarAte(40, () -> cena().contains("ASSISTINDO")), "quem estava acordado levanta para ver: " + cena());
		palco.fazerNoServidor(p -> br.galetocraft.rinha.GerenciadorRinhas.testeAcabar(p, br.galetocraft.rinha.EventosRinha.Fim.VITORIA));
		palco.conferir(palco.esperarAte(500, () -> palco.noServidor(p -> !br.galetocraft.rinha.GerenciadorRinhas.emRinha(p) && !br.galetocraft.rinha.GerenciadorRinhas.emCena(p))), "a Rinha acabou");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("time set 14000");
		palco.conferir(palco.esperarAte(900, () -> quantos() == 10 && palco.noServidor(p -> corpos(p).stream().allMatch(GaloEntity::isDormindo))), "acabada a Rinha, todos vão dormir: " + cena());
		palco.conferirIgual(List.of(), palco.noServidor(PoleiroCena::apertados), "cada um no seu canto");
		palco.comando("time set noon");
		palco.semNinguem();
	}

	/** Vinte poleiros de vinte donos na mesma vila, três moradores em cada: quanto pesa para o servidor. */
	private void vila() {
		palco.comando("tp @p 0.5 -60 0.5 0 10");
		final double vazio = tick();
		palco.fazerNoServidor(p -> {
			final List<EquipeTreinador.Guardado> todos = EquipeTreinador.de(p).todos();
			for (int i = 0; i < 20; i++) {
				final BlockPos onde = new BlockPos(-20 + i % 5 * 10, -60, -14 + i / 5 * 10);
				p.teleportTo(onde.getX() + 0.5, -60, onde.getZ() - 3);
				por(p, onde);
				final ServerPlayer dono = FakePlayer.get(p.level(), new GameProfile(UUID.nameUUIDFromBytes(("dono" + i).getBytes()), "Dono" + i));
				final java.util.Map<UUID, net.minecraft.core.GlobalPos> casas = new java.util.HashMap<>();
				EquipeTreinador eq = new EquipeTreinador(List.of(), List.of(), true, true);
				for (int k = 0; k < 3; k++) {
					final EquipeTreinador.Guardado g = Palco.galeto(todos.get((i * 3 + k) % todos.size()).especie() + ":10", p.getRandom());
					eq = eq.comCapturado(g);
					casas.put(g.id(), net.minecraft.core.GlobalPos.of(p.level().dimension(), onde));
				}
				EquipeTreinador.gravar(dono, eq);
				dono.setAttached(Moradores.TIPO, casas);
				AcessoPoleiro.dono(memoria(p, onde), dono);
			}
			p.teleportTo(0.5, -60, 0.5);
		});
		palco.conferir(palco.esperarAte(200, () -> moradoresNaVila() == 60), "vinte poleiros, sessenta moradores (" + moradoresNaVila() + ")");
		final double dia = tick();
		palco.comando("time set 11400");
		palco.esperar(40);
		final double tarde = tick();
		palco.log(String.format(Locale.ROOT, "PESO vila: vazio %.2f ms por tick | 20 poleiros e 60 moradores de dia %.2f | todos disputando as varas %.2f", vazio, dia, tarde));
		palco.conferir(Math.max(dia, tarde) - vazio < 25, "a vila cabe na metade de um tick do servidor");
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < 20; i++)
				p.level().removeBlock(new BlockPos(-20 + i % 5 * 10, -60, -14 + i / 5 * 10), false);
		});
		palco.esperar(15);
		palco.conferirIgual(0L, moradoresNaVila(), "tirados os vinte, ninguém fica para trás");
	}

	private long moradoresNaVila() {
		return palco.noServidor(p -> p.level().getEntitiesOfClass(GaloEntity.class, p.getBoundingBox().inflate(80)).stream().filter(g -> g.papel() == Papel.MORADOR).count());
	}

	/** O tick do servidor do meio, em milissegundos. */
	private double tick() {
		return palco.noServidor(p -> {
			final long[] t = new long[120];
			for (int i = 0; i < t.length; i++) {
				final long a = System.nanoTime();
				p.level().getServer().tickServer(() -> true);
				t[i] = System.nanoTime() - a;
			}
			java.util.Arrays.sort(t);
			return t[t.length / 2] / 1e6;
		});
	}

	// ---------------------------------------------------------------- quem sai

	private void sair() {
		palco.fazerNoServidor(p -> {
			final EquipeTreinador eq = EquipeTreinador.de(p);
			EquipeTreinador.gravar(p, eq.sem(eq.reservas().get(0).id()).mudar(eq.equipe().get(1).id(), g -> g.comMemoria(g.memoria().comApelido("Trovão"))));
		});
		palco.conferir(palco.esperarAte(60, () -> quantos() == 9), "quem saiu do Plantel some do poleiro");
		palco.conferirIgual(9, palco.noServidor(p -> Moradores.de(p).size()), "e a vaga dele fica livre");
		palco.conferir(palco.noServidor(p -> corpos(p).stream().anyMatch(g -> g.getCustomName().getString().contains("Trovão"))), "apelido novo aparece no morador");
		palco.comando("tp @p 0.5 -60 4.5 0 10");
		palco.conferir(palco.noServidor(p -> {
			p.setGameMode(GameType.SURVIVAL);
			return p.gameMode.destroyBlock(AQUI.above());
		}), "quebra o poleiro pela metade de cima");
		palco.esperar(30);
		palco.conferirIgual(0, palco.noServidor(p -> (int) Palco.galetos(p).stream().filter(g -> g.papel() == Papel.MORADOR).count()), "sem poleiro, ninguém mora ali");
		palco.conferirIgual(0, palco.noServidor(p -> Moradores.de(p).size()), "e todas as vagas voltam");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Moradores.Morar(AQUI, UUID.randomUUID(), true)));
		palco.esperar(5);
	}
}
