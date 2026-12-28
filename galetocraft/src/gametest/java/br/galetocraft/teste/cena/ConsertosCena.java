package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.tela.TelaCompadres;
import br.galetocraft.client.tela.TelaEquipe;
import br.galetocraft.client.tela.TelaInicial;
import br.galetocraft.client.tela.TelaPlantel;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.estreia.Estreia;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.RedeRinha;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoEntity;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.client.Options;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * O que a revisão de dezembro achou, refeito passo a passo no jogo: o que travava, duplicava, machucava ou se perdia.
 * GALETO_CONSERTO=parar roda só quem para e fica parado.
 */
public final class ConsertosCena implements CenaNoJogo {
	private static final String SO = System.getenv().getOrDefault("GALETO_CONSERTO", "");
	/** Como acabaram as Rinhas desta cena. */
	private static final List<EventosRinha.Resultado> FINS = new ArrayList<>();

	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		quemParaFicaParado(false);
		quemParaFicaParado(true);
		if (SO.equals("parar"))
			return;
		EventosRinha.TERMINOU.register(FINS::add);
		golpesInteiros();
		estadoNoCartao();
		janelaApertada();
		quemCaiuNaoEntra();
		noMeioDoPulo();
		barcoEPortal();
		lendaUmaSo();
		inicialDepois();
		conexaoCaiNaVitoria();
	}

	// ---------------------------------------------------------------- andar

	/** Uma porta abre e fecha perto de quem anda, e quem anda resolve parar: um segundo depois, ainda está parado. */
	private void quemParaFicaParado(boolean gente) {
		palco.limpar();
		final int id = palco.noServidor(p -> {
			final ServerLevel mundo = p.level();
			final Vec3 onde = p.position().add(3, 0, 3);
			final PathfinderMob m;
			if (gente) {
				final PovoEntity e = PovoEntity.TIPO.create(mundo, EntitySpawnReason.COMMAND);
				e.definir(Oficio.MORADOR, 0, Component.empty());
				e.snapTo(onde.x, onde.y, onde.z, 0, 0);
				mundo.addFreshEntity(e);
				m = e;
			} else {
				final GaloEntity g = GaloEntity.porCopia(mundo, "taturico", Palco.galeto("taturico:20", mundo.getRandom()).individuo(), Papel.MORADOR, onde, 0);
				g.guiar(true);
				m = g;
			}
			return m.getId();
		});
		palco.esperar(10); // já pisou no chão
		final Vec3 comeco = onde(id);
		palco.fazerNoServidor(p -> corpo(p.level(), id).getNavigation().moveTo(comeco.x + 14, comeco.y, comeco.z, 1));
		palco.esperar(12);
		for (BlockState b : List.of(Blocks.STONE.defaultBlockState(), Blocks.AIR.defaultBlockState())) {
			palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(BlockPos.containing(comeco.x + 7, comeco.y, comeco.z + 2), b));
			palco.esperar(3);
		}
		final String quem = gente ? "uma pessoa" : "um galeto";
		palco.conferir(onde(id).distanceTo(comeco) > 0.2, quem + " estava andando");
		palco.fazerNoServidor(p -> corpo(p.level(), id).getNavigation().stop());
		palco.esperar(6);
		final Vec3 parou = onde(id);
		palco.esperar(60);
		palco.conferir(onde(id).distanceTo(parou) < 0.1, quem + " que para fica parado, mesmo com uma porta abrindo e fechando ali perto: andou " + onde(id).distanceTo(parou));
		palco.fazerNoServidor(p -> corpo(p.level(), id).discard());
	}

	private static PathfinderMob corpo(ServerLevel mundo, int id) {
		return (PathfinderMob) mundo.getEntity(id);
	}

	private Vec3 onde(int id) {
		return palco.noServidor(p -> corpo(p.level(), id).position());
	}

	// ---------------------------------------------------------------- a tela da Rinha

	/** Nome de golpe inteiro e os ícones dos dois bandos à vista, na janela padrão e na grande. */
	private void golpesInteiros() {
		palco.limpar();
		palco.bando("frankoco:100", "quetzalcoco:100", "wukoco:60");
		palco.fazerNoServidor(p -> {
			final EquipeTreinador eq = EquipeTreinador.de(p);
			eq.equipe().get(0).individuo().escolherGolpes(List.of("gc020o005", "gc020a012", "gc020o003", "gc020a005"));
			EquipeTreinador.gravar(p, eq.copia());
		});
		palco.conferir(palco.noServidor(p -> GerenciadorRinhas.iniciar(p, new Desafio(Desafio.Tipo.GALISTA, "Galista Zeca Trovoada", "Zeca",
				List.of(Palco.galeto("mariposoco:100", p.getRandom()), Palco.galeto("salambrasa:9", p.getRandom()), Palco.galeto("taturico:9", p.getRandom())))
				.em(p.position().add(0, 0, 5)), null)), "Rinha de três contra três");
		palco.esperarAte(60, () -> palco.tela().equals("TelaRinha"));
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
		LutaDeTeste.suaVez(palco);
		final List<String> golpes = palco.noCliente(mc -> ((TelaRinha) mc.screen).estado().getAsJsonArray("golpes").asList().stream()
				.map(g -> g.getAsJsonObject().get("nome").getAsString()).toList());
		palco.conferirIgual(5, golpes.size(), "a Concentração e os quatro de nome comprido estão no menu: " + golpes);
		final int[] antes = palco.noCliente(mc -> new int[] { mc.getWindow().getScreenWidth(), mc.getWindow().getScreenHeight() });
		for (int[] t : new int[][] { { 854, 480 }, { 1920, 1080 } }) {
			palco.contexto.getInput().resizeWindow(t[0], t[1]);
			for (String menu : new String[] { "principal", "golpes", "galetos" }) {
				palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).abrirMenu(menu));
				palco.esperar(6);
				palco.foto("1_" + menu + "_" + t[0]);
			}
			palco.fazerNoCliente(mc -> {
				((TelaRinha) mc.screen).abrirMenu("golpes");
				((TelaRinha) mc.screen).destacarGolpe(0);
			});
			palco.esperar(6);
			palco.foto("1_golpe_na_mira_" + t[0]);
			palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).destacarGolpe(-1));
		}
		palco.contexto.getInput().resizeWindow(antes[0], antes[1]);
		LutaDeTeste.jogar(palco, true);
		LutaDeTeste.suaVez(palco);
		palco.foto("1_torcida_dele");
		acabar(EventosRinha.Fim.FUGA);
	}

	/** Cada estado negativo nos dois cartões: a etiqueta para antes do retrato, com um, dois ou três elementos na linha. */
	private void estadoNoCartao() {
		final int[] antes = palco.noCliente(mc -> new int[] { mc.getWindow().getScreenWidth(), mc.getWindow().getScreenHeight() });
		for (String[] par : new String[][] { { "cocorrego:60", "frankoco:60" }, { "quetzalcoco:100", "wukoco:60" } }) {
			palco.limpar();
			palco.bando(par[0]);
			palco.conferir(palco.noServidor(p -> GerenciadorRinhas.iniciar(p, new Desafio(Desafio.Tipo.GALISTA, "Espantalho de MariaBonitaDaRua", "MariaBonitaDaRua",
					List.of(Palco.galeto(par[1], p.getRandom()))).em(p.position().add(0, 0, 5)), null)), "Rinha de " + par[0] + " com " + par[1]);
			palco.esperarAte(60, () -> palco.tela().equals("TelaRinha"));
			palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
			LutaDeTeste.suaVez(palco);
			for (int[] t : new int[][] { { 854, 480 }, { 1920, 1080 } }) {
				palco.contexto.getInput().resizeWindow(t[0], t[1]);
				for (String estado : List.of("Queimadura", "Envenenamento", "Afogamento", "Tontura", "Paralisia", "Congelamento")) {
					palco.fazerNoServidor(p -> AcessoRinha.adoecer(p, estado));
					palco.esperar(6);
					palco.conferirIgual(estado, estado().getAsJsonObject("adv").get("estado").getAsString(), "a tela sabe que ele está com " + estado);
					palco.foto("2_estado_" + par[0].split(":")[0] + "_" + estado + "_" + t[0]);
				}
			}
			palco.fazerNoServidor(p -> AcessoRinha.adoecer(p, null));
			acabar(EventosRinha.Fim.FUGA);
		}
		palco.contexto.getInput().resizeWindow(antes[0], antes[1]);
		palco.esperar(3);
	}

	/** Notebook de 16:10 e monitor quadrado, em tela cheia: as telas largas cabem inteiras e, ao fechar, a interface volta ao tamanho dela. */
	private void janelaApertada() {
		palco.limpar();
		palco.bando("cocorvolt:100", "quetzalcoco:100", "wukoco:60", "salambrasa:40", "vagalo:30");
		palco.esperar(3);
		final int[] antes = palco.noCliente(mc -> new int[] { mc.getWindow().getScreenWidth(), mc.getWindow().getScreenHeight() });
		for (int[] t : new int[][] { { 768, 480 }, { 1024, 768 } }) {
			palco.contexto.getInput().resizeWindow(t[0], t[1]);
			palco.esperar(3);
			final int normal = palco.noCliente(mc -> mc.getWindow().getGuiScale());
			for (String nome : List.of("bando", "plantel", "compadres")) {
				palco.fazerNoCliente(mc -> mc.setScreen(switch (nome) {
					case "bando" -> new TelaEquipe();
					case "plantel" -> new TelaPlantel(null);
					default -> new TelaCompadres(null, mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).equipe().get(0).id());
				}));
				palco.esperar(4);
				final int[] cabe = palco.noCliente(mc -> new int[] { mc.screen.width, mc.screen.height });
				palco.conferir(cabe[0] >= 427 && cabe[1] >= 240, "a tela " + nome + " cabe numa janela de " + t[0] + "x" + t[1] + ": " + cabe[0] + "x" + cabe[1]);
				palco.foto("0_" + nome + "_" + t[0]);
			}
			palco.fazerNoCliente(mc -> mc.setScreen(null));
			palco.conferirIgual(normal, palco.<Integer>noCliente(mc -> mc.getWindow().getGuiScale()), "fechada, a interface volta ao tamanho do jogador");
		}
		palco.contexto.getInput().resizeWindow(antes[0], antes[1]);
		palco.esperar(3);
	}

	private JsonObject estado() {
		return palco.noCliente(mc -> mc.screen instanceof TelaRinha t ? t.estado() : new JsonObject());
	}

	private boolean perguntaQuemEntra() {
		final JsonObject e = estado();
		return e.has("trocaObrigatoria") && e.get("trocaObrigatoria").getAsBoolean();
	}

	private boolean livre() {
		return palco.noCliente(mc -> mc.screen instanceof TelaRinha t && !t.aguardando());
	}

	private void acabar(EventosRinha.Fim fim) {
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, fim));
		palco.esperarAte(200, () -> palco.tela().equals("nenhuma"));
		palco.esperar(10);
	}

	/** Na troca obrigatória, a tecla de quem já caiu não faz nada, e a escolha errada que chega ao servidor volta como pergunta. */
	private void quemCaiuNaoEntra() {
		palco.limpar();
		palco.bando("taturico:5", "axococo:5", "vagalo:5");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "cocorak:30"), "Rinha com três de reserva");
		LutaDeTeste.acelerar(palco, true);
		for (int i = 0; i < 12 && !perguntaQuemEntra() && LutaDeTeste.suaVez(palco); i++) {
			palco.fazerNoServidor(GerenciadorRinhas::testeEnfraquecerSeus);
			LutaDeTeste.jogar(palco, false);
			palco.esperar(2);
			LutaDeTeste.suaVez(palco);
		}
		palco.conferir(perguntaQuemEntra(), "o primeiro caiu e a tela pergunta quem entra");
		palco.foto("2_quem_entra");
		for (int tecla : new int[] { InputConstants.KEY_1, InputConstants.KEY_4 }) {
			palco.contexto.getInput().pressKey(tecla);
			palco.esperar(3);
			palco.conferir(livre() && perguntaQuemEntra(), "a tecla de quem não pode entrar não faz nada");
		}
		for (int errado : new int[] { 0, 7 }) {
			palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("troca", errado));
			palco.conferir(palco.esperarAte(60, this::livre) && perguntaQuemEntra(), "a escolha errada (" + errado + ") volta como pergunta");
		}
		palco.contexto.getInput().pressKey(InputConstants.KEY_2);
		palco.conferir(palco.esperarAte(200, () -> livre() && !perguntaQuemEntra()), "a tecla de quem está de pé vale");
		palco.conferirIgual("axococo", estado().getAsJsonObject("meu").get("especie").getAsString(), "e ele entrou");
		acabar(EventosRinha.Fim.FUGA);
	}

	// ---------------------------------------------------------------- o corpo do treinador

	private double alto() {
		return palco.noServidor(Entity::getY);
	}

	/** Lançar no ar: o treinador termina de cair, sem dano, e fica parado até o fim. Na água, ele não afunda nem treme. */
	private void noMeioDoPulo() {
		palco.limpar();
		palco.bando("taturico:40");
		palco.comando("summon galetocraft:vagalo 0.5 -60 4 {NoAI:1b}");
		palco.esperar(10);
		palco.comando("tp @p 0.5 -51 -3 facing entity @e[type=galetocraft:vagalo,limit=1]");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new RedeRinha.Lancar()));
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("TelaRinha")), "lançou no ar");
		palco.conferir(alto() > -59, "a Rinha abriu com ele ainda no ar (" + alto() + ")");
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
		LutaDeTeste.acelerar(palco, true);
		palco.conferir(palco.esperarAte(60, () -> alto() <= -60 + 1e-6), "e ele terminou de cair (" + alto() + ")");
		palco.esperar(4);
		palco.foto("3_pousou");
		palco.conferir(palco.noCliente(mc -> mc.player.getXRot()) < 30, "e olha para a luta, não para os pés (" + palco.noCliente(mc -> mc.player.getXRot()) + ")");
		parado("no chão");
		LutaDeTeste.ateOFim(palco, true);
		palco.esperarAte(200, () -> palco.tela().equals("nenhuma"));
		palco.esperar(20);
		palco.conferirIgual(20f, palco.noServidor(p -> p.getHealth()), "a queda não machuca, nem na chegada nem no fim");

		palco.limpar();
		palco.comando("fill -3 -62 -6 3 -61 -2 water");
		palco.comando("tp @p 0.5 -61.6 -4 0 0");
		palco.comando("summon galetocraft:vagalo 0.5 -60 4 {NoAI:1b}");
		palco.esperar(10);
		palco.comando("tp @p 0.5 -61.2 -3.5");
		palco.fazerNoServidor(p -> p.lookAt(EntityAnchorArgument.Anchor.EYES, Palco.galetos(p).getFirst().getBoundingBox().getCenter()));
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new RedeRinha.Lancar()));
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("TelaRinha")), "lançou de dentro da água");
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
		palco.esperar(20);
		palco.foto("3_na_agua");
		palco.conferir(palco.noServidor(Entity::isInWater), "e continua na água");
		parado("na água");
		acabar(EventosRinha.Fim.FUGA);
		palco.comando("fill -3 -62 -6 3 -61 -2 dirt");
		palco.comando("fill -3 -61 -6 3 -61 -2 grass_block");
	}

	private void parado(String onde) {
		double menor = 1e9, maior = -1e9;
		for (int i = 0; i < 30; i++) {
			final double y = palco.noCliente(mc -> mc.player.getY());
			menor = Math.min(menor, y);
			maior = Math.max(maior, y);
			palco.esperar(1);
		}
		palco.conferir(maior - menor < 0.02, String.format(Locale.ROOT, "%s ele não treme (variou %.3f)", onde, maior - menor));
	}

	// ---------------------------------------------------------------- um galeto não vira dois

	/** O que desceu do braço não entra em barco, não é gravado dentro de um e não atravessa portal. */
	private void barcoEPortal() {
		palco.limpar();
		palco.comando("clear @p"); // as Rinhas vencidas dão Penas, e com a mão cheia ele não desce do braço
		palco.bando("taturico:12");
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LEVAR);
		palco.esperar(6);
		palco.comando("tp @p 0.5 -60 0.5 0 40");
		palco.esperar(8);
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(6);
		// o do mascate, que às vezes passa por ali, não conta
		palco.conferirIgual(List.of(Papel.COMPANHIA), palco.noServidor(p -> Palco.galetos(p).stream().map(GaloEntity::papel).filter(x -> x != Papel.CARGUEIRO).toList()), "ele desceu do braço");
		palco.comando("execute at @e[type=galetocraft:taturico,limit=1] run summon minecraft:oak_boat ~ ~ ~");
		palco.esperar(40);
		palco.conferir(palco.noServidor(p -> barco(p.level()).getPassengers().isEmpty()), "o barco não o leva");
		palco.foto("4_barco");
		palco.conferir(palco.noServidor(p -> {
			final AbstractBoat b = barco(p.level());
			Palco.galetos(p).getFirst().startRiding(b, true, false); // à força
			final TagValueOutput saida = TagValueOutput.createWithoutContext(ProblemReporter.DISCARDING);
			b.saveWithoutId(saida);
			final CompoundTag t = saida.buildResult();
			return !b.getPassengers().isEmpty() && t.getListOrEmpty("Passengers").isEmpty();
		}), "nem à força ele é gravado dentro do barco");
		palco.conferir(palco.noServidor(p -> {
			final ServerLevel nether = p.level().getServer().getLevel(Level.NETHER);
			final Entity la = barco(p.level()).teleport(new TeleportTransition(nether, new Vec3(0.5, 90, 0.5), Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
			return la != null && la.getPassengers().isEmpty() && nether.getEntitiesOfClass(GaloEntity.class, la.getBoundingBox().inflate(40)).isEmpty();
		}), "o portal leva só o barco");
		palco.esperar(30);
		palco.conferirIgual(1, palco.noServidor(p -> EquipeTreinador.de(p).total()), "e o de verdade continua no Bando");
		palco.fazerNoServidor(p -> p.level().getServer().getLevel(Level.NETHER).getEntitiesOfClass(AbstractBoat.class, new net.minecraft.world.phys.AABB(-40, 0, -40, 40, 128, 40))
				.forEach(Entity::discard));
	}

	private static AbstractBoat barco(ServerLevel mundo) {
		return mundo.getEntitiesOfClass(AbstractBoat.class, new net.minecraft.world.phys.AABB(-60, -70, -60, 60, 0, 60)).getFirst();
	}

	/** Da espécie única fica um só de cada vez no mundo; quem perde para ele não ganha um rival, e ele fica uns minutos depois da tempestade. */
	private void lendaUmaSo() {
		palco.limpar();
		palco.bando("taturico:5");
		palco.comando("weather thunder");
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> p.level().isThundering())), "trovoada");
		for (int x : new int[] { 0, 5 })
			palco.comando("summon galetocraft:quetzalcoco " + (x + 0.5) + " -60 4 {Rotation:[180f,0f],NoAI:1b,Tags:[\"galetocraft_encontro_unico\"]}");
		palco.esperar(110);
		palco.conferirIgual(1, lendas().size(), "de dois Quetzalcocós fica um só");
		palco.comando("give @p galetocraft:pena_captura"); // sem Pena, o primeiro lançamento contra ele só avisa
		palco.comando("tp @p 0.5 -60 -4 facing entity @e[type=galetocraft:quetzalcoco,limit=1]");
		palco.esperar(4);
		palco.conferir(LutaDeTeste.lancar(palco), "Rinha contra ele");
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.ateOFim(palco, false);
		palco.esperarAte(300, () -> palco.tela().equals("nenhuma") && !palco.noServidor(GerenciadorRinhas::emCena));
		palco.conferirIgual(List.of(Papel.MATO), lendas(), "perdeu: ele continua ali, e não vira rival");
		palco.comando("weather clear");
		palco.esperarAte(300, () -> !palco.noServidor(p -> p.level().isThundering()));
		palco.esperar(210);
		palco.conferirIgual(List.of(Papel.MATO), lendas(), "a tempestade passou e ele ainda espera um pouco");
	}

	/** O que cada Quetzalcocó à vista está fazendo. */
	private List<Papel> lendas() {
		return palco.noServidor(p -> Palco.galetos(p).stream().filter(g -> g.especie().equals("quetzalcoco")).map(GaloEntity::papel).toList());
	}

	// ---------------------------------------------------------------- o primeiro galeto

	/** Fechou a escolha e capturou um do mato: a escolha continua valendo, na tela do Bando. */
	private void inicialDepois() {
		palco.limpar();
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, new EquipeTreinador(List.of(), List.of(), true, false).comCapturado(Palco.galeto("vagalo:6", p.getRandom()))));
		palco.esperar(5);
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaEquipe()));
		palco.esperar(8);
		palco.foto("5_bando_sem_inicial");
		final double[] onde = palco.noCliente(mc -> new double[] { mc.screen.width / 2.0 * mc.getWindow().getGuiScale(), ((mc.screen.height - 166) / 2 + 4 - 22) * (double) mc.getWindow().getGuiScale() });
		palco.contexto.getInput().setCursorPos(onde[0], onde[1]);
		palco.esperar(2);
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(6);
		palco.conferirIgual("TelaInicial", palco.tela(), "o botão abre a escolha");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("execute as @p run galetos inicial");
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> mc.screen instanceof TelaInicial)), "e o comando também");
		palco.fazerNoCliente(mc -> {
			mc.setScreen(null);
			ClientPlayNetworking.send(new br.galetocraft.captura.EscolhaInicial.Escolher("pirococo"));
		});
		palco.esperar(8);
		palco.conferirIgual(List.of("pirococo", "vagalo"), palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().map(EquipeTreinador.Guardado::especie).toList()),
				"o inicial entra na frente do Bando");
		palco.conferir(palco.noServidor(Estreia::pendente), "e a estreia vem");
		palco.foto("5_inicial_chegou");
		palco.fazerNoServidor(p -> ServerPlayerEvents.LEAVE.invoker().onLeave(p)); // a estreia não vem agora
	}

	// ---------------------------------------------------------------- a vitória que já aconteceu

	/** O último caiu e a tela ainda conta a luta: se a conexão cai aí, a vitória vale. */
	private void conexaoCaiNaVitoria() {
		palco.limpar();
		final UUID meu = palco.bando("taturico:50").getFirst();
		palco.conferir(LutaDeTeste.contraIndomado(palco, "vagalo:5"), "mais uma Rinha");
		final long antes = xp(meu);
		FINS.clear();
		palco.conferir(LutaDeTeste.ateDecidir(palco), "ele venceu"); // (o primeiro golpe pode ser esquivado)
		palco.conferir(palco.esperarAte(400, () -> xp(meu) > antes), "e a XP entrou");
		palco.conferir(FINS.isEmpty(), "a tela ainda está contando");
		palco.fazerNoServidor(p -> ServerPlayerEvents.LEAVE.invoker().onLeave(p));
		palco.esperar(3);
		palco.conferirIgual(List.of(EventosRinha.Fim.VITORIA), FINS.stream().map(EventosRinha.Resultado::fim).toList(), "a conexão caiu: conta como vitória");
	}

	private long xp(UUID galeto) {
		return palco.noServidor(p -> EquipeTreinador.de(p).achar(galeto).individuo().xp());
	}
}
