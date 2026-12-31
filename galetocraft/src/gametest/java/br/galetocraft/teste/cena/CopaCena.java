package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.tela.TelaCopa;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.desafio.Chave;
import br.galetocraft.desafio.Copa;
import br.galetocraft.desafio.CopaBlock;
import br.galetocraft.desafio.CopaMemoria;
import br.galetocraft.desafio.CopaRegras;
import br.galetocraft.desafio.TacaBlock;
import br.galetocraft.desafio.TacaBlock.Gravado;
import br.galetocraft.desafio.TacaMemoria;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mundo.Dia;
import br.galetocraft.rinha.EventosRinha.Fim;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.teste.mixin.GuiAcesso;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.obra.Livro;
import br.galetocraft.trabalho.obra.Plantas;
import br.galetocraft.vila.AcessoCopa;
import br.galetocraft.vila.Pessoa;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Povos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Options;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * A Copa dos Espantalhos, no jogo de verdade: o espantalho no largo da cidade, a chave de oito, as três lutas, cair no caminho, o vice, a taça
 * (com o nome no espantalho, a estátua e o prêmio de escolher), as cópias dos amigos, a semana que vira e a cidade de antes desta versão.
 * GALETO_COPA=largo,chave,luta,foge,vice,campea,amigos,taca,antiga roda só algumas partes; GALETO_ESTILO diz de que povo é a cidade.
 */
public final class CopaCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_COPA", "").split(","));
	private static final String ESTILO = System.getenv().getOrDefault("GALETO_ESTILO", "nilo");
	private static final int NIVEL = 60;
	private Palco palco;
	private VilaCena.Lugar cidade;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule minecraft:advance_time false");
		palco.limpar();
		cidade = VilaCena.erguer(palco, "cidade", ESTILO, 1200, 40);
		parte("largo", this::largo);
		parte("chave", this::chave);
		parte("luta", this::luta);
		parte("foge", this::foge);
		parte("vice", this::vice);
		parte("campea", this::campea);
		parte("amigos", this::amigos);
		parte("taca", this::taca);
		parte("antiga", this::antiga);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoServidor(p -> {
			Copa.testeEsquecer(p);
			Trofeus.testePor(p, List.of());
			Livro.testeEsquecer(p);
		});
		palco.comando("clear @p");
		palco.comando("gamerule minecraft:advance_time true");
		palco.limpar();
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("gamemode survival @p");
		palco.comando("time set 3000");
		palco.comando("clear @p");
		palco.bando("cocorak:60", "cocorrego:60", "esporoco:60", "pirococo:60", "cocorion:60");
		palco.fazerNoServidor(p -> {
			Copa.testeEsquecer(p);
			Trofeus.testePor(p, List.of());
			Recados.testeEsquecer(p);
			Livro.testeEsquecer(p);
		});
		palco.comando("tp @p " + cidade.praca().getX() + " " + (cidade.praca().getY() + 1) + " " + cidade.praca().getZ());
		palco.chegar();
		final boolean esta = palco.esperarAte(300, () -> onde() != null);
		palco.conferir(esta, "o espantalho está no largo");
		if (esta)
			acao.run();
	}

	// ---------------------------------------------------------------- o que as partes repetem

	/** O bloco do meio do espantalho. */
	private BlockPos onde() {
		return palco.noServidor(p -> AcessoCopa.onde(p.level(), cidade.praca()));
	}

	private Direction frente() {
		return palco.noServidor(p -> p.level().getBlockState(AcessoCopa.onde(p.level(), cidade.praca())).getValue(CopaBlock.FACING));
	}

	/** Um ponto a tantos blocos da frente dele, a tantos para o lado e a esta altura do chão do largo. */
	private Vec3 daFrente(double longe, double lado, double alto) {
		final Direction f = frente(), l = f.getClockWise();
		return Vec3.atBottomCenterOf(onde().below()).add(f.getStepX() * longe + l.getStepX() * lado, alto, f.getStepZ() * longe + l.getStepZ() * lado);
	}

	private void ficar(double longe, double lado) {
		palco.fazerNoCliente(mc -> {
			mc.gui.getChat().clearMessages(true);
			mc.getToastManager().clear();
		});
		final Vec3 pe = daFrente(longe, lado, 0), alvo = daFrente(0, 0, 1.4);
		palco.fazerNoServidor(p -> {
			p.teleportTo(pe.x, pe.y, pe.z);
			p.lookAt(EntityAnchorArgument.Anchor.EYES, alvo);
			p.connection.teleport(pe.x, pe.y, pe.z, p.getYRot(), p.getXRot());
		});
		palco.esperar(6);
	}

	private boolean abrir() {
		ficar(2.7, 0.4);
		palco.conferir(palco.esperarAte(300, () -> palco.noCliente(mc -> mc.hitResult instanceof BlockHitResult b && mc.level.getBlockState(b.getBlockPos()).getBlock() instanceof CopaBlock)),
				"a mira está no espantalho");
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		final boolean abriu = palco.esperarAte(60, () -> tem("time") || tem("nova") || tem("levar0"));
		palco.conferir(abriu, "um clique abre a Copa");
		return abriu;
	}

	private boolean tem(String botao) {
		return palco.noCliente(mc -> mc.screen instanceof TelaCopa t && t.testeToque(botao) != null);
	}

	private void botao(String nome) {
		palco.esperarAte(20, () -> tem(nome));
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaCopa) mc.screen).testeToque(nome)));
		palco.esperar(3);
	}

	private Copa.Abrir copa() {
		return palco.noCliente(mc -> mc.screen instanceof TelaCopa t ? t.testeCopa() : null);
	}

	private String folha() {
		return palco.noCliente(mc -> mc.screen instanceof TelaCopa t ? t.testeFolha() : "");
	}

	private Chave guardada() {
		return palco.noServidor(Copa::testeChave);
	}

	/** Fecha a chave e, se a Torcida tiver gritado um nome de guerra na final, a tela dele, que espera a vez. */
	private void fechar() {
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		if (palco.esperarAte(40, () -> palco.tela().equals("TelaNome")))
			palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(3);
	}

	private void foto(String nome) {
		Ponteiro.telaGrande(palco, () -> palco.foto(nome));
	}

	private int quantos(String item) {
		return palco.noServidor(p -> p.getInventory().countItem(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(item))));
	}

	private boolean suaVez() {
		palco.esperarAte(400, () -> palco.tela().equals("TelaRinha"));
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaRinha t)
				t.fecharBoasVindas();
		});
		return LutaDeTeste.suaVez(palco);
	}

	/** Com a chave aberta: passa à folha do time e luta. */
	private boolean lutar() {
		botao("time");
		botao("lutar");
		final boolean comecou = suaVez();
		palco.conferir(comecou, "a luta começa");
		return comecou;
	}

	/** Espera a cena do fim e a chave voltar sozinha. */
	private boolean voltar(String qual) {
		palco.conferir(palco.esperarAte(900, () -> palco.noServidor(p -> !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p))), qual + ": a Rinha acabou");
		if (palco.esperarAte(20, () -> palco.tela().equals("TelaNome")))
			palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		final boolean voltou = palco.esperarAte(600, () -> tem("time") || tem("nova") || tem("levar0"));
		palco.conferir(voltou, qual + ": a chave volta sozinha (tela " + palco.tela() + ")");
		palco.conferir(palco.noServidor(p -> Copa.testeRival(p) == null), qual + ": e quem lutou vai embora");
		return voltou;
	}

	/** Uma luta que acaba logo, deste jeito. */
	private boolean rapida(Fim fim, String qual) {
		if (!lutar())
			return false;
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, fim));
		return voltar(qual);
	}

	private void passarUmDia() {
		final long hoje = palco.noServidor(p -> Dia.hoje(p.level()));
		palco.comando("time add 24000");
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> Dia.hoje(p.level())) > hoje), "outro dia");
	}

	// ---------------------------------------------------------------- o lugar dele

	private void largo() {
		final BlockPos c = onde(), praca = cidade.praca();
		final Direction f = frente();
		palco.log("o espantalho está em " + c.toShortString() + ", virado para " + f + ", com a praça em " + praca.toShortString());
		palco.conferir(Math.hypot(c.getX() - praca.getX(), c.getZ() - praca.getZ()) > 9.5, "fora da roda");
		palco.conferirIgual(IntStream.range(0, 9).boxed().toList(), palco.noServidor(p -> CopaBlock.nove(c, f).stream().map(p.level()::getBlockState)
				.map(b -> b.getBlock() instanceof CopaBlock ? b.getValue(CopaBlock.PARTE) : -1).toList()), "os nove blocos, cada um com a sua parte");
		palco.conferir(palco.noServidor(p -> CopaBlock.nove(c, f).stream().limit(3).allMatch(b -> p.level().getBlockState(b.below()).isFaceSturdy(p.level(), b.below(), Direction.UP))), "de pé no chão");
		VilaCena.tudoSeAlcanca(palco, cidade);
		Ponteiro.telaGrande(palco, () -> {
			VilaCena.foto(palco, daFrente(3.6, 0, 1.7), daFrente(0, 0, 1.4), "1_frente");
			VilaCena.foto(palco, daFrente(5.5, -4, 3), daFrente(0, 0, 1.2), "1_no_largo");
			VilaCena.foto(palco, daFrente(-3.4, 2.4, 2), daFrente(0, 0, 1.4), "1_costas");
			VilaCena.foto(palco, daFrente(17, 3, 12), daFrente(2, 0, 0), "1_do_alto");
			palco.comando("time set 18000");
			VilaCena.foto(palco, daFrente(4.5, 1.5, 1.7), daFrente(0, 0, 1.4), "1_noite");
			palco.comando("time set 3000");
		});
		// a gente da cidade anda em volta dele, e ninguém fica preso
		ficar(6, 2);
		for (int i = 0; i < 4; i++) {
			Relogio.acelerar(palco, 300);
			palco.conferirIgual(List.of(), palco.noServidor(p -> CopaBlock.nove(c, f).stream().limit(3).flatMap(b -> p.level().getEntitiesOfClass(PovoEntity.class, new net.minecraft.world.phys.AABB(b).deflate(0.35)).stream())
					.map(e -> e.getName().getString()).distinct().toList()), "ninguém entrou no espantalho (" + (i + 1) + ")");
		}
	}

	// ---------------------------------------------------------------- a chave

	private void chave() {
		if (!abrir())
			return;
		final Copa.Abrir a = copa();
		final Chave c = a.chave();
		palco.conferirIgual("CHAVE", folha(), "abre na chave");
		palco.conferirIgual(8, a.vagas().size(), "oito Bandos");
		palco.conferirIgual(palco.noServidor(p -> p.getGameProfile().name()), a.vagas().getFirst().nome(), "a primeira vaga é de quem joga");
		palco.conferirIgual(7L, a.vagas().stream().skip(1).map(Copa.Vista::nome).distinct().count(), "sete nomes: " + a.vagas().stream().map(v -> v.nome() + " (" + Pessoa.povo(v.cara()) + ")").toList());
		palco.conferir(a.vagas().stream().skip(1).anyMatch(v -> Pessoa.povo(v.cara()).equals(ESTILO)), "alguém é da cidade");
		palco.conferir(a.vagas().stream().skip(1).map(v -> Pessoa.povo(v.cara())).distinct().count() >= 6, "e os outros, de outros povos");
		palco.conferir(a.vagas().stream().skip(1).allMatch(v -> v.trio().size() == 3), "cada um com três galetos");
		palco.conferirIgual(3L, a.motes().stream().distinct().count(), "três motes à vista: " + a.motes());
		palco.conferir(c.viva() && c.vencidas() == 0 && c.adversario() == 1, "ninguém lutou ainda");
		palco.conferirIgual(0, a.levou(), "e nenhum prêmio saiu");
		foto("2_chave");
		Ponteiro.telaGrande(palco, () -> {
			for (String t : List.of("mote1", "taca", "premio0", "premio2", "vaga003")) {
				if (tem(t))
					Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaCopa) mc.screen).testeToque(t)));
				palco.esperar(2);
				if (tem(t))
					palco.foto("2_chave_" + t);
			}
			Ponteiro.mover(palco, 5, 5);
		});
		// a folha do time
		botao("time");
		palco.conferirIgual("TIME", folha(), "escolher time");
		foto("2_time");
		botao("voltar");
		palco.conferirIgual("CHAVE", folha(), "e voltar à chave");
		botao("time");
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(2);
		palco.conferirIgual("CHAVE", folha(), "o Esc também volta do time à chave");
		Ponteiro.emIngles(palco, x -> {
			foto("2_chave_ingles");
			botao("time");
			foto("2_time_ingles");
			botao("voltar");
		});
		// fechada e aberta de novo, é a mesma
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(3);
		if (!abrir())
			return;
		palco.conferirIgual(a.vagas().stream().map(Copa.Vista::nome).toList(), copa().vagas().stream().map(Copa.Vista::nome).toList(), "aberta de novo, a chave é a mesma");
		palco.conferir(!MapaCena.noMapa(palco, "copa"), "sem luta vencida, ela não vai para o mapa");
		final Vec3 longe = daFrente(9, 0, 0);
		palco.fazerNoServidor(p -> p.connection.teleport(longe.x, longe.y, longe.z, 0, 0));
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("nenhuma")), "longe dele, a chave se fecha");
	}

	// ---------------------------------------------------------------- vencer uma e cair na outra

	private void luta() {
		if (!abrir())
			return;
		final Copa.Abrir a = copa();
		final Copa.Vista ele = a.vagas().get(1);
		botao("time");
		// sai o primeiro, entra o quinto do Bando
		botao("vaga0");
		botao("galeto4");
		final List<String> bando = palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().map(Guardado::especie).toList());
		final List<UUID> vao = palco.noCliente(mc -> ((TelaCopa) mc.screen).testeTime());
		palco.conferirIgual(List.of(bando.get(1), bando.get(2), bando.get(4)), palco.noServidor(p -> vao.stream().map(id -> EquipeTreinador.de(p).achar(id).especie()).toList()), "o time que a pessoa montou");
		botao("lutar");
		final boolean comecou = suaVez();
		palco.conferir(comecou, "a luta começa");
		if (!comecou)
			return;
		palco.conferirIgual(ele.trio().stream().map(x -> x.especie()).toList(), palco.noServidor(GerenciadorRinhas::testeAdversarios), "vêm os três que a chave mostrou");
		palco.conferirIgual(bando.get(1), palco.noServidor(p -> GerenciadorRinhas.emCampo(p).meu().especie()), "entra o primeiro do time");
		palco.conferirIgual(NIVEL, palco.noServidor(p -> GerenciadorRinhas.emCampo(p).dele().individuo().nivel()), "eles vêm no nível do time");
		palco.conferirIgual(a.motes().getFirst().id(), palco.noCliente(mc -> ((TelaRinha) mc.screen).estado().getAsJsonObject("desafio").getAsJsonObject("mote").get("id").getAsString()), "com o mote das quartas");
		final BlockPos c = onde();
		final List<Object> dele = palco.noServidor(p -> {
			final PovoEntity r = Copa.testeRival(p);
			final var campo = GerenciadorRinhas.emCampo(p);
			return r == null ? List.of() : List.of(r.isAlive(), r.getName().getString(), r.position().distanceTo(campo.dele().position()), r.position().distanceTo(campo.meu().position()),
					Math.abs(r.getY() - cidade.praca().getY() - 1), p.level().noCollision(r, r.getBoundingBox()), Math.min(campo.meu().distanceToSqr(Vec3.atCenterOf(c)), campo.dele().distanceToSqr(Vec3.atCenterOf(c))));
		});
		palco.log("quem está do outro lado: " + dele);
		palco.conferir(!dele.isEmpty() && (boolean) dele.get(0), "quem manda no Bando está ali");
		if (!dele.isEmpty()) {
			palco.conferir(((String) dele.get(1)).contains(ele.nome()), "com o nome da chave: " + dele.get(1));
			palco.conferir((double) dele.get(2) < 5 && (double) dele.get(2) < (double) dele.get(3), "atrás do galeto dele");
			palco.conferir((double) dele.get(4) < 1.1 && (boolean) dele.get(5), "de pé no chão, fora de parede");
			palco.conferir((double) dele.get(6) > 4, "e a roda não encosta no espantalho");
		}
		foto("3_luta");
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.ateOFim(palco, true);
		if (!voltar("a primeira"))
			return;
		final Copa.Abrir b = copa();
		final Chave d = b.chave();
		palco.conferirIgual(1, d.vencidas(), "passou das quartas");
		palco.conferir(d.venceu().subList(0, 4).stream().noneMatch(v -> v == Chave.FALTA), "as outras quartas se resolveram: " + d.venceu());
		palco.conferir(d.adversario() == 2 || d.adversario() == 3, "e se sabe quem vem na semifinal: " + d.adversario());
		palco.conferirIgual(Copa.SEMIFINAL, b.levou(), "saiu o prêmio da semifinal");
		final String prato = Povos.de(Pessoa.povo(ele.cara())).prato().id();
		palco.conferirIgual(CopaRegras.N.premios().get("semifinal").get("prato"), quantos(prato), "os pratos do povo de quem ela venceu: " + prato);
		palco.conferir(palco.esperarAte(200, () -> MapaCena.noMapa(palco, "copa")), "com a Copa no meio, a cidade fica no mapa");
		foto("3_na_semifinal");
		// e cai na semifinal
		if (!lutar())
			return;
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.ateOFim(palco, false);
		if (!voltar("a segunda"))
			return;
		final Chave e = copa().chave();
		palco.conferir(e.caiu() && e.campeao() > 0, "ela caiu, e a Copa teve um campeão: " + e.venceu());
		palco.conferirIgual(Copa.SEMIFINAL, copa().levou(), "sem outro prêmio");
		palco.conferirIgual(5, palco.noServidor(p -> EquipeTreinador.de(p).equipe().size()), "o Bando está inteiro");
		foto("3_caiu");
		palco.conferir(palco.esperarAte(200, () -> !MapaCena.noMapa(palco, "copa")), "e a marca sai do mapa");
		final List<String> antes = copa().vagas().stream().map(Copa.Vista::nome).toList();
		botao("nova");
		palco.conferir(palco.esperarAte(40, () -> tem("time")), "uma Copa nova");
		palco.conferir(copa().chave().viva() && copa().chave().vencidas() == 0 && !copa().vagas().stream().map(Copa.Vista::nome).toList().equals(antes), "com outra gente");
	}

	// ---------------------------------------------------------------- a luta que não valeu e a que se deixa

	private void foge() {
		if (!abrir())
			return;
		final List<String> antes = copa().vagas().stream().map(Copa.Vista::nome).toList();
		if (!rapida(Fim.INTERROMPIDA, "a atrapalhada"))
			return;
		palco.conferir(copa().chave().viva() && copa().chave().vencidas() == 0, "a luta que o mundo atrapalhou não conta");
		palco.conferirIgual(antes, copa().vagas().stream().map(Copa.Vista::nome).toList(), "e a chave é a mesma");
		if (!rapida(Fim.FUGA, "a deixada"))
			return;
		palco.conferir(copa().chave().caiu(), "quem deixa a roda perde a vaga");
		palco.conferirIgual(0, copa().levou(), "sem prêmio");
	}

	// ---------------------------------------------------------------- o vice

	private void vice() {
		if (!abrir())
			return;
		final Copa.Abrir a = copa();
		if (!rapida(Fim.VITORIA, "as quartas") || !rapida(Fim.VITORIA, "a semifinal"))
			return;
		palco.conferirIgual(2, copa().chave().vencidas(), "está na final");
		foto("4_na_final");
		if (!rapida(Fim.DERROTA, "a final"))
			return;
		palco.conferirIgual("PREMIO", folha(), "o vice tem um prêmio a escolher");
		final Copa.Abrir b = copa();
		palco.conferirIgual(List.of("2 galetocraft:espiga_media", "1 galetocraft:purpurina", "2 galetocraft:pena_cafune"), b.escolha().stream().map(i -> i.getCount() + " " + BuiltInRegistries.ITEM.getKey(i.getItem())).toList(), "Espigas, Purpurina ou Penas");
		palco.conferirIgual(Copa.SEMIFINAL | Copa.VICE, b.levou(), "saíram os dois prêmios");
		final Set<String> pratos = new HashSet<>();
		Povos.todos().forEach(p -> pratos.add(p.prato().id()));
		palco.conferirIgual(3, pratos.stream().mapToInt(this::quantos).sum(), "um prato da semifinal e dois do vice");
		palco.conferirIgual(List.of(2, 1), List.of(quantos("espiga_pequena"), quantos("espiga_media")), "e as Espigas dos dois prêmios");
		foto("4_premio_do_vice");
		// enquanto há um prêmio esperando, não se começa outra
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Copa.Fazer(a.onde(), Copa.Acao.NOVA, 0, List.of())));
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Copa.Fazer(a.onde(), Copa.Acao.LEVAR, 7, List.of())));
		palco.esperar(5);
		palco.conferir(guardada().caiu(), "a chave não muda antes de escolher");
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.conferir(palco.esperarAte(200, () -> MapaCena.noMapa(palco, "copa")), "o prêmio espera, e o mapa lembra");
		if (!abrir())
			return;
		palco.conferirIgual("PREMIO", folha(), "aberta de novo, ele ainda está lá");
		botao("levar1");
		palco.conferir(palco.esperarAte(40, () -> tem("nova")), "escolhido, a chave volta");
		palco.conferirIgual(List.of(1, 1, 0), List.of(quantos("espiga_media"), quantos("purpurina"), quantos("pena_cafune")), "e ela leva só o que escolheu");
		foto("4_vice");
	}

	// ---------------------------------------------------------------- a taça

	/** Ganha uma Copa inteira; a final, luta de verdade. Devolve a espécie de quem deu o último golpe. */
	private String ganhar(boolean deVerdade) {
		if (!rapida(Fim.VITORIA, "as quartas") || !rapida(Fim.VITORIA, "a semifinal") || !lutar())
			return null;
		LutaDeTeste.acelerar(palco, true);
		if (deVerdade)
			palco.conferir(LutaDeTeste.ateDecidir(palco), "o último dele cai");
		final String ultimo = palco.noServidor(p -> GerenciadorRinhas.emCampo(p).meu().especie());
		if (!deVerdade)
			palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, Fim.VITORIA));
		return voltar("a final") ? ultimo : null;
	}

	private void campea() {
		if (!abrir())
			return;
		final String ultimo = ganhar(true), nome = palco.noServidor(p -> p.getGameProfile().name());
		if (ultimo == null)
			return;
		palco.log("o último golpe foi de " + ultimo);
		final Copa.Abrir a = copa();
		palco.conferirIgual("PREMIO", folha(), "o campeão escolhe um prêmio");
		palco.conferirIgual(3, a.escolha().size(), "entre três");
		palco.conferirIgual(0, a.chave().campeao(), "a taça é dela");
		palco.conferirIgual(1, a.titulos(), "uma Copa ganha");
		foto("5_premio");
		final ItemStack taca = daMao();
		palco.conferirIgual(new Gravado(nome, ultimo, ""), taca.get(TacaBlock.GRAVADO), "a taça gravada");
		palco.conferirIgual(DadosGaletocraft.get().especie(ultimo).elementos().getFirst().name(), taca.get(net.minecraft.core.component.DataComponents.BLOCK_STATE).properties().get("fita").toUpperCase(java.util.Locale.ROOT),
				"com a fita do elemento dele");
		palco.conferir(palco.noServidor(p -> Trofeus.tem(p, "copa")), "o desenho do estandarte");
		palco.conferir(palco.noServidor(p -> Livro.tem(p, Plantas.estatua(ultimo))), "e a planta da estátua dele");
		palco.conferirIgual(nome, palco.noCliente(mc -> ((CopaMemoria) mc.level.getBlockEntity(a.onde())).campeao().dono()), "o nome está no espantalho");
		palco.conferir(recados().contains(Plantas.nome(Plantas.estatua(ultimo)).getString()), "o recado conta tudo: " + recados());
		botao("levar0");
		palco.conferir(palco.esperarAte(40, () -> tem("nova")), "escolhido, a chave volta");
		palco.conferirIgual(CopaRegras.N.premios().get("escolha_do_campeao").get("milho_dourado"), quantos("milho_dourado"), "com o que ela escolheu");
		foto("5_campea");
		fechar();
		Ponteiro.telaGrande(palco, () -> VilaCena.foto(palco, daFrente(2.2, 0, 1.6), daFrente(0, 0, 0.9), "5_nome_no_espantalho"));
		palco.comando("gamemode survival @p");
		// outra na mesma semana: vale a honra
		if (!abrir())
			return;
		palco.conferir((copa().levou() & Copa.CAMPEAO) != 0, "a taça desta semana já saiu");
		botao("nova");
		palco.esperarAte(40, () -> tem("time"));
		if (ganhar(false) == null)
			return;
		palco.conferirIgual("CHAVE", folha(), "na mesma semana não há outro prêmio");
		palco.conferirIgual(2, copa().titulos(), "mas a Copa conta");
		palco.conferirIgual(1, quantos("taca_da_copa"), "e a taça é uma só");
		// a semana vira
		for (int faltam = copa().faltam(); faltam > 0; faltam--) {
			fechar();
			passarUmDia();
		}
		palco.comando("time set 3000");
		// com a estátua de todo o time já no livro, vêm Espigas no lugar dela
		palco.fazerNoServidor(p -> EquipeTreinador.de(p).equipe().forEach(g -> Livro.ganharEstatua(p, g.especie())));
		palco.comando("clear @p");
		if (!abrir())
			return;
		palco.conferirIgual(0, copa().levou(), "na outra semana, os prêmios voltam");
		botao("nova");
		palco.esperarAte(40, () -> tem("time"));
		if (ganhar(false) == null)
			return;
		palco.conferirIgual("PREMIO", folha(), "outro prêmio a escolher");
		palco.conferirIgual(1, quantos("taca_da_copa"), "outra taça");
		palco.conferirIgual(CopaRegras.N.premios().get("sem_estatua").get("espiga_grande"), quantos("espiga_grande"), "e Espigas Grandes no lugar da estátua");
	}

	/** A primeira taça da mochila. */
	private ItemStack daMao() {
		return palco.noServidor(p -> IntStream.range(0, p.getInventory().getContainerSize()).mapToObj(p.getInventory()::getItem).filter(i -> i.is(TacaBlock.TACA.asItem())).findFirst().map(ItemStack::copy).orElse(ItemStack.EMPTY));
	}

	private String recados() {
		return palco.noCliente(mc -> String.join(" | ", Recados.de(mc.player).stream().map(r -> r.texto().getString()).toList()));
	}

	// ---------------------------------------------------------------- os amigos

	private void amigos() {
		lembrar(1, "MariaBonitaDaRua", "Trovão", "frankoco:70", "vagalo:5", "renacoco:33");
		lembrar(2, "Zé", "", "taturico:90", "libeloco:90", "castoroco:90");
		if (!abrir())
			return;
		palco.conferirIgual(2L, copa().vagas().stream().skip(1).filter(v -> v.amigo().isPresent()).count(), "os Bandos dos dois amigos entram na chave");
		palco.conferirIgual(3, palco.noServidor(Copa::testeLembrados).size(), "e o mundo passa a lembrar o desta pessoa também: " + palco.noServidor(Copa::testeLembrados));
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.fazerNoServidor(Copa::testeCopiaPrimeiro);
		if (!abrir())
			return;
		final Copa.Vista ele = copa().vagas().get(1);
		palco.conferir(ele.amigo().isPresent(), "a primeira luta é contra " + ele.nome());
		foto("6_amigos");
		botao("time");
		foto("6_time_do_amigo");
		botao("lutar");
		final boolean comecou = suaVez();
		palco.conferir(comecou, "a luta começa");
		if (!comecou)
			return;
		palco.conferirIgual(Chave.ESPANTALHO, palco.noServidor(p -> Copa.testeRival(p).cara()), "no lugar dele, um espantalho");
		palco.conferirIgual(ele.nome(), palco.noServidor(p -> Copa.testeRival(p).getName().getString()), "com o nome dele");
		palco.conferirIgual(ele.trio().stream().map(x -> x.especie()).toList(), palco.noServidor(GerenciadorRinhas::testeAdversarios), "e o Bando dele");
		palco.conferirIgual(NIVEL, palco.noServidor(p -> GerenciadorRinhas.emCampo(p).dele().individuo().nivel()), "no nível desta pessoa");
		foto("6_luta");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, Fim.VITORIA));
		voltar("a do espantalho");
		// com muita gente no mundo, sempre sobra lugar para alguém da cidade
		for (int i = 3; i < 13; i++)
			lembrar(i, "Amigo" + i, "", "taturico:20", "vagalo:20", "axococo:20");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		final Copa.Abrir cheia = palco.noServidor(p -> Copa.testeMostra(p, AcessoCopa.onde(p.level(), cidade.praca()), java.util.Collections.nCopies(Chave.LUTAS, Chave.FALTA), 0, 0, ""));
		palco.conferirIgual(6L, cheia.vagas().stream().skip(1).filter(v -> v.amigo().isPresent()).count(), "seis cópias no máximo");
		palco.conferirIgual(1L, cheia.vagas().stream().filter(v -> Pessoa.povo(v.cara()).equals(ESTILO)).count(), "e alguém dali");
	}

	private void lembrar(int i, String nome, String apelido, String... trio) {
		palco.fazerNoServidor(p -> Copa.testeLembrar(p, new UUID(7, i), nome, Arrays.stream(trio).map(t -> Palco.galeto(t, p.getRandom()))
				.map(g -> new Guardado(g.id(), g.especie(), g.individuo(), g.memoria().comApelido(apelido))).toList()));
	}

	// ---------------------------------------------------------------- a taça na casa da pessoa

	private void taca() {
		if (!abrir() || ganhar(false) == null)
			return;
		botao("levar0");
		palco.esperarAte(40, () -> tem("nova"));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		final ItemStack antes = daMao();
		final Gravado g = antes.get(TacaBlock.GRAVADO);
		palco.comando("clear @p");
		final BlockPos chao = new BlockPos(0, -61, 3), la = chao.above();
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.chegar();
		por(antes, chao);
		final BlockState b = palco.noServidor(p -> p.level().getBlockState(la));
		palco.conferir(b.getBlock() instanceof TacaBlock, "a taça vai para o chão: " + b);
		if (!(b.getBlock() instanceof TacaBlock))
			return;
		palco.conferirIgual(antes.get(net.minecraft.core.component.DataComponents.BLOCK_STATE).properties().get("fita"), b.getValue(TacaBlock.FITA).getSerializedName(), "com a mesma fita");
		palco.conferirIgual(Direction.NORTH, b.getValue(TacaBlock.FACING), "virada para quem a pôs");
		palco.conferirIgual(g, palco.noCliente(mc -> ((TacaMemoria) mc.level.getBlockEntity(la)).gravado()), "e o mesmo nome na chapa");
		Ponteiro.telaGrande(palco, () -> {
			mirar(la, 1.7, 1.1);
			palco.fazerNoCliente(mc -> mc.options.hideGui = true);
			palco.esperar(10);
			palco.foto("7_taca");
			palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		});
		mirar(la, 2.2, 0);
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(4);
		final String aviso = palco.noCliente(mc -> String.valueOf(((GuiAcesso) mc.gui).galetocraft$aviso() == null ? "" : ((GuiAcesso) mc.gui).galetocraft$aviso().getString()));
		palco.conferir(aviso.contains(Textos.s("copa.taca.dono", g.dono())) && aviso.contains(g.galeto()), "um clique diz de quem é: " + aviso);
		// quebrada, volta com tudo escrito
		palco.fazerNoServidor(p -> p.gameMode.destroyBlock(la));
		palco.comando("tp @p 0.5 -60 3.2 0 0");
		palco.conferir(palco.esperarAte(100, () -> !daMao().isEmpty()), "quebrada, ela volta para a mochila");
		palco.conferir(palco.noServidor(p -> ItemStack.isSameItemSameComponents(antes, daqui(p))), "igual à de antes: " + daMao().getComponents());
		// uma em branco não quebra nada
		palco.comando("clear @p");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.fazerNoCliente(mc -> mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.empty(), false));
		por(new ItemStack(TacaBlock.TACA), chao);
		mirar(la, 2.2, 0);
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(4);
		palco.conferir(palco.noServidor(p -> p.level().getBlockEntity(la) instanceof TacaMemoria t && t.gravado().vazio()), "a do criativo vem em branco");
		palco.comando("setblock 0 -60 3 minecraft:air");
	}

	private static ItemStack daqui(net.minecraft.server.level.ServerPlayer p) {
		return IntStream.range(0, p.getInventory().getContainerSize()).mapToObj(p.getInventory()::getItem).filter(i -> i.is(TacaBlock.TACA.asItem())).findFirst().orElse(ItemStack.EMPTY);
	}

	/** Põe este item em cima deste bloco, com a mão. */
	private void por(ItemStack item, BlockPos chao) {
		palco.fazerNoServidor(p -> {
			p.setItemInHand(InteractionHand.MAIN_HAND, item.copy());
			p.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(chao).add(0, 0.5, 0));
			p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
		});
		palco.esperar(6);
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(6);
	}

	/** Fica ao norte da taça, a tantos blocos, com o olho nela. */
	private void mirar(BlockPos la, double longe, double lado) {
		palco.fazerNoServidor(p -> {
			final Vec3 pe = Vec3.atBottomCenterOf(la).add(lado, 0, -longe);
			p.teleportTo(pe.x, pe.y, pe.z);
			p.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(la));
			p.connection.teleport(pe.x, pe.y, pe.z, p.getYRot(), p.getXRot());
		});
		palco.esperar(6);
	}

	// ---------------------------------------------------------------- a cidade de antes desta versão

	private void antiga() {
		final BlockPos antes = onde();
		palco.fazerNoServidor(p -> AcessoCopa.deAntes(p.level(), cidade.praca()));
		Relogio.acelerar(palco, 60);
		palco.conferirIgual(antes, onde(), "uma cidade de antes desta versão ganha o espantalho no mesmo lugar");
		palco.fazerNoServidor(p -> {
			AcessoCopa.deAntes(p.level(), cidade.praca());
			p.level().setBlockAndUpdate(antes, Blocks.GOLD_BLOCK.defaultBlockState());
		});
		Relogio.acelerar(palco, 60);
		final BlockPos outro = onde();
		palco.conferir(outro != null && !outro.equals(antes), "com o lugar ocupado, ele fica em outro: " + outro);
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(antes).is(Blocks.GOLD_BLOCK)), "e não mexe no que a pessoa pôs");
		if (outro != null && abrir())
			foto("8_no_segundo_lugar");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		// quebrado, sai inteiro e não volta
		palco.fazerNoServidor(p -> p.level().destroyBlock(outro, false));
		Relogio.acelerar(palco, 60);
		palco.conferirIgual(0L, palco.noServidor(p -> BlockPos.betweenClosedStream(cidade.praca().offset(-28, 0, -24), cidade.praca().offset(28, 5, 24)).filter(x -> p.level().getBlockState(x).getBlock() instanceof CopaBlock).count()),
				"quebrado, não sobra parte dele");
		palco.fazerNoServidor(p -> {
			p.level().removeBlock(antes, false);
			AcessoCopa.deAntes(p.level(), cidade.praca());
		});
		Relogio.acelerar(palco, 60);
		palco.conferirIgual(antes, onde(), "e o largo volta ao que era");
	}
}
