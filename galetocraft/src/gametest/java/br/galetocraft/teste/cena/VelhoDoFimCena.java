package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.chefe.VelhoDoFim;
import br.galetocraft.chefe.VelhoDoFim.Livro;
import br.galetocraft.chefe.VelhoEntity;
import br.galetocraft.chefe.VelhoRegras;
import br.galetocraft.client.chefe.CeuDoVelho;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.client.tela.TelaVelho;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mestre.AssentoEntity;
import br.galetocraft.mestre.NoiteDosMestres;
import br.galetocraft.mundo.Dia;
import br.galetocraft.registro.EnfeitesDoVelho;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.obra.Plantas;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.Povos;
import br.galetocraft.vila.Vilas;
import net.minecraft.client.Options;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * O velho do Fim, no jogo de verdade: a ida pelo portal, o lugar dele e as costas para quem chega, a conversa, a Rinha de cinco contra cinco no
 * Fim, os nove pedidos (um por dia), o prato que acende o retalho, o céu e o presente de escolher.
 * GALETO_VELHO=lugar,rinha,pedidos,prato,ceu,presente roda só algumas partes.
 */
public final class VelhoDoFimCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_VELHO", "").split(","));
	private static final VelhoRegras N = VelhoRegras.N;
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule minecraft:advance_time false");
		palco.limpar();
		VilaCena.Lugar vila = null;
		if (faz("prato")) {
			vila = VilaCena.erguer(palco, "sitio", "estepe", 1200, 40);
			palco.comando("tp @p " + vila.praca().getX() + " " + (vila.praca().getY() + 1) + " " + vila.praca().getZ());
			palco.chegar();
			final BlockPos praca = vila.praca();
			palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> Vilas.conhecidas(p, p.level()).stream().anyMatch(v -> v.praca().equals(praca)))), "conheci uma vila da Estepe");
			palco.limpar();
		}
		arrumar("cocorak:100", "cocorrego:100", "esporoco:100", "pirococo:100", "cocorion:100");
		irPeloPortal();
		parte("lugar", this::lugar);
		parte("rinha", this::rinha);
		parte("pedidos", this::pedidos);
		final BlockPos praca = vila == null ? null : vila.praca();
		parte("prato", () -> prato(praca));
		parte("ceu", this::ceu);
		parte("presente", this::presente);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoServidor(p -> {
			VelhoDoFim.testeEsquecer(p);
			NoiteDosMestres.testeLevados(p, 0, List.of());
			Trofeus.testePor(p, List.of());
			p.stopRiding();
		});
		palco.comando("execute in minecraft:overworld run tp @p 8.5 -60 8.5 0 0"); // longe do portal que a cena pôs em 0 -60 0: em cima dele, voltaria ao Fim
		palco.esperarAte(200, () -> palco.noServidor(p -> p.level().dimension() == Level.OVERWORLD));
		palco.chegar(); // antes disso o lugar ainda não carregou, e o bloco não sai
		palco.comando("setblock 0 -60 0 minecraft:air");
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(new BlockPos(0, -60, 0)).isAir()), "de volta, sem o portal da prova no chão");
		palco.comando("gamerule minecraft:advance_time true");
		palco.limpar();
	}

	private static boolean faz(String nome) {
		return SO.get(0).isEmpty() || SO.contains(nome);
	}

	private void parte(String nome, Runnable acao) {
		if (!faz(nome))
			return;
		palco.log("---- " + nome);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		arrumar("cocorak:100", "cocorrego:100", "esporoco:100", "pirococo:100", "cocorion:100");
		acao.run();
	}

	private void arrumar(String... bando) {
		palco.bando(bando);
		palco.comando("gamemode survival @p");
		palco.comando("effect give @p minecraft:slow_falling infinite 0 true");
		palco.fazerNoServidor(p -> {
			p.stopRiding();
			NoiteDosMestres.testeLevados(p, 1, List.of());
			VelhoDoFim.testeLivro(p, Livro.NOVO);
			Trofeus.testePor(p, List.of());
			Recados.testeEsquecer(p);
		});
	}

	/** Como a pessoa iria: pelo portal do Fim, que a deixa na plataforma de obsidiana. */
	private void irPeloPortal() {
		palco.comando("setblock 0 -60 0 minecraft:end_portal");
		palco.conferir(palco.esperarAte(400, () -> palco.noServidor(p -> p.level().dimension() == Level.END)), "o portal leva ao Fim");
		palco.chegar();
		final Vec3 aqui = palco.noServidor(p -> p.position());
		palco.conferir(Math.abs(aqui.x - 100) < 3 && Math.abs(aqui.z) < 3, "na plataforma: " + aqui);
		palco.foto("0_plataforma");
		// o caminho até ele passa pelo meio da ilha
		palco.comando("execute in minecraft:the_end run tp @p 0.5 90 8.5");
		palco.chegar();
		palco.conferir(palco.esperarAte(600, () -> corpo() != null), "ele está na ilha do meio");
	}

	private VelhoEntity corpo() {
		return palco.noServidor(p -> VelhoDoFim.testeCorpo());
	}

	private Livro livro() {
		return palco.noServidor(VelhoDoFim::livro);
	}

	private boolean sentado() {
		return palco.noServidor(p -> VelhoDoFim.testeCorpo() != null && VelhoDoFim.testeCorpo().sentado());
	}

	/** Fica a tantos blocos da pedra dele (número negativo = atrás), a tantos para a esquerda, com o olho nele. */
	private void ficar(double frente, double esquerda, double sobe) {
		palco.fazerNoCliente(mc -> {
			mc.gui.getChat().clearMessages(true);
			mc.getToastManager().clear();
		});
		palco.fazerNoServidor(p -> {
			final VelhoEntity v = VelhoDoFim.testeCorpo();
			final Vec3 onde = v.aPartirDaPedra(frente, esquerda).add(0, sobe, 0);
			p.teleportTo(onde.x, onde.y, onde.z);
			p.lookAt(EntityAnchorArgument.Anchor.EYES, v.position().add(0, 1, 0));
			p.connection.teleport(onde.x, onde.y, onde.z, p.getYRot(), p.getXRot());
		});
		palco.esperar(8);
	}

	/** Chega por trás e clica nele. */
	private void clicar() {
		palco.esperarAte(400, this::sentado);
		ficar(-2.2, -0.6, 0);
		palco.conferir(palco.esperarAte(40, () -> palco.noCliente(mc -> mc.hitResult instanceof EntityHitResult h && h.getEntity() instanceof VelhoEntity)), "a mira está nele");
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(4);
	}

	private boolean abrir() {
		clicar();
		final boolean abriu = palco.esperarAte(60, () -> palco.tela().equals("TelaVelho") && tem("rinha"));
		palco.conferir(abriu, "a conversa se abre");
		return abriu;
	}

	private boolean tem(String botao) {
		return palco.noCliente(mc -> mc.screen instanceof TelaVelho t && t.testeToque(botao) != null);
	}

	private void botao(String nome) {
		palco.esperarAte(20, () -> tem(nome));
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaVelho) mc.screen).testeToque(nome)));
		palco.esperar(3);
	}

	private VelhoDoFim.Abrir conversa() {
		return palco.noCliente(mc -> mc.screen instanceof TelaVelho t ? t.testeConversa() : null);
	}

	private int quantos(String item) {
		final Item i = BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(item));
		return palco.noServidor(p -> p.getInventory().countItem(i));
	}

	/** Chega a vez da pessoa, com a tela limpa: sem o cartão de boas-vindas da primeira Rinha. */
	private boolean suaVez() {
		palco.esperarAte(400, () -> palco.tela().equals("TelaRinha"));
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaRinha t)
				t.fecharBoasVindas();
		});
		return LutaDeTeste.suaVez(palco);
	}

	/** A cena do fim passa, ele volta para a pedra, e a roda some. Uma façanha pode trazer a escolha de um nome de guerra: ela fica para depois. */
	private void depoisDaLuta(String qual) {
		palco.conferir(palco.esperarAte(900, () -> palco.noServidor(p -> !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p))), qual + ": a Rinha acabou");
		if (palco.esperarAte(30, () -> palco.tela().equals("TelaNome")))
			palco.contexto.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE);
		palco.conferir(palco.esperarAte(400, this::sentado), qual + ": ele voltou à pedra e se sentou");
		final double longe = palco.noServidor(p -> VelhoDoFim.testeCorpo().position().distanceTo(VelhoDoFim.testeCorpo().casa()));
		palco.conferir(longe < 0.1, qual + ": bem no lugar dele (" + longe + ")");
	}

	private void passarUmDia() {
		final long hoje = palco.noServidor(p -> Dia.hoje(p.level()));
		palco.comando("time add 24000");
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> Dia.hoje(p.level())) > hoje), "outro dia, mesmo no Fim");
	}

	// ---------------------------------------------------------------- o lugar dele

	private void lugar() {
		final BlockPos onde = palco.noServidor(p -> VelhoDoFim.testeLugar(p.level()));
		final double longe = Math.hypot(onde.getX() + 0.5, onde.getZ() + 0.5);
		palco.log("ele mora em " + onde.toShortString() + ", a " + Math.round(longe) + " blocos do meio");
		palco.conferir(longe > 24 && longe < 70, "na beira da ilha: " + longe);
		// de costas para o meio, e o céu dele sem torre na frente
		final double paraFora = palco.noServidor(p -> {
			final VelhoEntity v = VelhoDoFim.testeCorpo();
			return Vec3.directionFromRotation(0, v.frente()).dot(new Vec3(v.getX(), 0, v.getZ()).normalize());
		});
		palco.conferir(paraFora > 0.99, "de costas para quem vem do meio (" + paraFora + ")");
		final int tapadas = palco.noServidor(p -> {
			final VelhoEntity v = VelhoDoFim.testeCorpo();
			int n = 0;
			for (int lado = -100; lado <= 100; lado += 10)
				for (int sobe = 12; sobe <= 84; sobe += 9) {
					final Vec3 olho = v.outraPedra().add(0, 1, 0), longeDele = olho.add(Vec3.directionFromRotation(-sobe, v.frente() + lado).scale(60));
					final BlockHitResult h = p.level().clip(new ClipContext(olho, longeDele, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
					if (h.getType() != HitResult.Type.MISS)
						n++;
				}
			return n;
		});
		palco.conferirIgual(0, tapadas, "nenhuma torre nem morro tapa o céu dele");
		Ponteiro.telaGrande(palco, () -> {
			ficar(-9, 2.5, 1.6);
			palco.foto("1_costas_de_longe");
			ficar(-3.4, -1.4, 0.6);
			palco.foto("1_costas");
			ficar(3.4, 1.8, 0.4);
			palco.foto("1_frente");
			ficar(1.2, 6, 2.5);
			palco.foto("1_lado_e_roda");
		});
		// quem não venceu a Noite é só olhado
		palco.fazerNoServidor(p -> NoiteDosMestres.testeLevados(p, 0, List.of()));
		clicar();
		final int quem = corpo().getId();
		palco.conferirIgual("nenhuma", palco.tela(), "sem a Noite dos Mestres, a conversa não se abre");
		palco.conferirIgual(Textos.s("velho.ainda_nao"), palco.noCliente(mc -> mc.level.getEntity(quem) instanceof VelhoEntity v ? v.fala().getString() : ""), "ele só diz isto");
		palco.foto("1_ainda_nao");
		palco.conferir(!livro().conhece() && !MapaCena.noMapa(palco, "velho"), "e ele não vai para o mapa");
		palco.fazerNoServidor(p -> NoiteDosMestres.testeLevados(p, 1, List.of()));
		// o cochicho: uma vez cada um, e só para quem ainda não o achou
		palco.conferirIgual(List.of(true, true, false, false), palco.noServidor(p -> List.of(VelhoDoFim.cochicho(p, VelhoDoFim.GALISTA) != null, VelhoDoFim.cochicho(p, VelhoDoFim.QUADRO) != null,
				VelhoDoFim.cochicho(p, VelhoDoFim.GALISTA) != null, VelhoDoFim.cochicho(p, VelhoDoFim.QUADRO) != null)), "um galista e um quadro cochicham, uma vez cada um");
		if (!abrir())
			return;
		final VelhoDoFim.Abrir a = conversa();
		palco.conferirIgual("", a.riscado(), "a primeira Rinha grande é sem mote");
		palco.conferirIgual(5, a.bando().size(), "cinco galetos dele");
		palco.conferirIgual("cocorak", a.bando().getFirst(), "o primeiro é da espécie de um dos seis do começo que a pessoa tem");
		palco.conferirIgual(palco.noServidor(p -> VelhoDoFim.testePedido(p).id()), a.pedido(), "o pedido de hoje");
		Ponteiro.telaGrande(palco, () -> palco.foto("1_conversa"));
		palco.conferir(livro().conhece(), "agora eles se conhecem");
		palco.conferir(palco.esperarAte(200, () -> MapaCena.noMapa(palco, "velho")), "e ele fica marcado no mapa");
		// quem se afasta larga a conversa
		palco.fazerNoServidor(p -> {
			final Vec3 la = VelhoDoFim.testeCorpo().aPartirDaPedra(-14, 0);
			p.connection.teleport(la.x, la.y + 1, la.z, 0, 0);
		});
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("nenhuma")), "longe dele, a conversa se fecha");
	}

	// ---------------------------------------------------------------- a Rinha grande

	private void rinha() {
		if (!abrir())
			return;
		botao("rinha");
		palco.conferir(palco.esperarAte(400, () -> palco.tela().equals("TelaRinha")), "a Rinha começa no Fim");
		suaVez();
		palco.conferirIgual(5, palco.noServidor(GerenciadorRinhas::testeAdversarios).size(), "ele traz cinco");
		palco.conferirIgual(5, palco.noCliente(mc -> ((TelaRinha) mc.screen).estado().getAsJsonArray("equipe").size()), "e a pessoa também");
		Ponteiro.telaGrande(palco, () -> palco.foto("2_rinha_no_fim"));
		palco.conferir(!sentado(), "ele está de pé, atrás do galeto dele");
		final double dasPedras = palco.noServidor(p -> {
			final GerenciadorRinhas.EmCampo c = GerenciadorRinhas.emCampo(p);
			return java.util.stream.Stream.of(c.meu(), c.dele()).mapToDouble(g -> g.position().distanceTo(VelhoDoFim.testeCorpo().aPartirDaPedra(1.4, 0.7))).min().orElse(0);
		});
		palco.conferir(dasPedras > 4.5, "a luta não é em cima das pedras (" + dasPedras + ")");
		final double daRoda = palco.noServidor(p -> VelhoDoFim.testeCorpo().position().distanceTo(p.position()));
		palco.conferir(daRoda < 24, "e perto da roda (" + daRoda + ")");
		LutaDeTeste.acelerar(palco, true);
		final long antes = System.nanoTime();
		LutaDeTeste.ateOFim(palco, true);
		palco.log("a Rinha de cinco contra cinco levou " + (System.nanoTime() - antes) / 1_000_000_000 + " s acelerada, com o adversário quase sem Vigor");
		depoisDaLuta("a grande");
		palco.conferirIgual(1, livro().vitorias(), "a vitória ficou no livro");
		palco.conferir(palco.noServidor(p -> Trofeus.tem(p, "fim")), "e o desenho do estandarte é da pessoa");
		palco.conferirIgual("nenhuma", palco.tela(), "sem presente a escolher, a conversa não volta sozinha");
		// a segunda tem um mote, e no mesmo dia não rende XP
		if (!abrir())
			return;
		palco.conferirIgual(N.motes().getFirst().id(), conversa().riscado(), "na revanche há um mote riscado no chão");
		palco.conferir(conversa().rendeu(), "hoje já rendeu XP");
		Ponteiro.telaGrande(palco, () -> palco.foto("2_conversa_da_revanche"));
		final List<Long> xp = xp();
		botao("rinha");
		palco.conferir(suaVez(), "a revanche começa");
		palco.conferirIgual(N.motes().getFirst().id(), palco.noCliente(mc -> ((TelaRinha) mc.screen).estado().getAsJsonObject("desafio").getAsJsonObject("mote").get("id").getAsString()), "com o mote na plaquinha");
		palco.foto("2_com_mote");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		depoisDaLuta("quem deixa a Rinha");
		palco.conferirIgual(1, livro().vitorias(), "fugir não conta");
		palco.conferirIgual(xp, xp(), "nem dá XP");
		// depois de dez vitórias, o Bando dele é o da pessoa
		palco.fazerNoServidor(p -> VelhoDoFim.testeLivro(p, new Livro(9, List.of(), false, 3, -1, -1, 0, true)));
		if (!abrir())
			return;
		botao("rinha");
		suaVez();
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.VITORIA));
		depoisDaLuta("a décima");
		palco.conferirIgual(1, quantos("roda_riscada"), "dez vitórias: a roda riscada");
		palco.bando("wukoco:80", "vagalo:70", "sirenoco:90");
		if (!abrir())
			return;
		palco.conferirIgual(List.of("wukoco", "vagalo", "sirenoco"), conversa().bando(), "agora o Bando dele é o da pessoa, igualzinho");
		botao("rinha");
		suaVez();
		palco.conferirIgual(List.of("wukoco", "vagalo", "sirenoco"), palco.noServidor(GerenciadorRinhas::testeAdversarios), "e é ele que luta");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.DERROTA));
		depoisDaLuta("a derrota");
		palco.conferirIgual(10, livro().vitorias(), "perder não tira nada");
	}

	private List<Long> xp() {
		return palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().map(g -> g.individuo().xp()).toList());
	}

	// ---------------------------------------------------------------- os pedidos

	private void pedidos() {
		final Set<String> feitos = new HashSet<>();
		for (int dia = 0; dia < 2 * N.pedidos().size() && feitos.size() < N.pedidos().size(); dia++) {
			final VelhoRegras.Pedido q = palco.noServidor(VelhoDoFim::testePedido);
			if (feitos.add(q.id()))
				pedido(q);
			passarUmDia();
		}
		palco.conferirIgual(N.pedidos().keySet(), feitos, "em poucos dias ele pede de tudo");
	}

	private void pedido(VelhoRegras.Pedido q) {
		palco.log("-- " + q.id());
		// quatro com Terra em comum, três deles Caipiras
		palco.bando("frankoco:60", "taturico:60", "castoroco:60", "quartzalo:60", "vagalo:60");
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			VelhoDoFim.testeLivro(p, new Livro(1, List.of(), false, 0, -1, -1, 0, true));
		});
		if (!abrir())
			return;
		final VelhoDoFim.Abrir a = conversa();
		palco.conferirIgual(q.id(), a.pedido(), q.id() + ": é o pedido da conversa");
		botao("aceitar");
		palco.esperarAte(20, () -> tem("voltar"));
		palco.contexto.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(2);
		palco.conferirIgual("CONVERSA", palco.noCliente(mc -> mc.screen instanceof TelaVelho t ? t.testeFolha() : ""), q.id() + ": o Esc volta do pedido à conversa");
		botao("aceitar");
		palco.esperarAte(20, () -> tem("voltar"));
		final List<UUID> vao = palco.noCliente(mc -> ((TelaVelho) mc.screen).testeVao());
		palco.conferirIgual(q.empresta() || q.sorteia() ? 0 : q.seus(), vao.size(), q.id() + ": o time já vem pronto quando é a pessoa que escolhe");
		final List<String> especies = palco.noServidor(p -> vao.stream().map(id -> EquipeTreinador.de(p).achar(id).especie()).toList());
		palco.log(q.id() + ": vão " + especies + ", contra " + a.dele() + (q.empresta() ? ", com " + a.empresta() : ""));
		palco.foto("3_quem_" + q.id());
		final List<Long> xp = xp();
		botao("lutar");
		palco.conferir(suaVez(), q.id() + ": a Rinha começa");
		palco.conferirIgual(a.dele(), palco.noServidor(GerenciadorRinhas::testeAdversarios), q.id() + ": quem ele manda é quem estava à vista");
		final com.google.gson.JsonObject estado = palco.noCliente(mc -> ((TelaRinha) mc.screen).estado());
		final List<String> lutam = new ArrayList<>();
		estado.getAsJsonArray("equipe").forEach(e -> lutam.add(e.getAsJsonObject().get("especie").getAsString()));
		if (q.empresta())
			palco.conferirIgual(a.empresta(), lutam, q.id() + ": lutam os emprestados");
		else
			palco.conferirIgual(q.seus(), lutam.size(), q.id() + ": luta quem cabe " + lutam);
		palco.conferirIgual(q.mote() == null ? q.id() : q.mote().id(), estado.getAsJsonObject("desafio").getAsJsonObject("mote").get("id").getAsString(), q.id() + ": o pedido está na plaquinha");
		palco.foto("3_luta_" + q.id());
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.VITORIA));
		depoisDaLuta(q.id());
		q.premio().forEach((id, n) -> {
			final int veio = id.equals("prato") ? Povos.todos().stream().mapToInt(x -> quantos(x.prato().id())).sum() : quantos(id);
			palco.conferirIgual(n, veio, q.id() + ": o prêmio, " + id);
		});
		palco.conferirIgual(palco.noServidor(p -> Dia.hoje(p.level())), livro().diaPedido(), q.id() + ": cumprido hoje");
		if (q.empresta())
			palco.conferirIgual(xp, xp(), q.id() + ": os da pessoa ficaram olhando, e não ganham XP");
		if (!q.id().equals("caipiras"))
			return;
		// de novo no mesmo dia: pode, mas não rende
		if (!abrir())
			return;
		palco.conferir(conversa().cumprido(), "o pedido já foi cumprido hoje");
		botao("aceitar");
		botao("lutar");
		suaVez();
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.VITORIA));
		depoisDaLuta("de novo");
		q.premio().forEach((id, n) -> palco.conferirIgual(n, quantos(id), "o prêmio é um por dia"));
	}

	// ---------------------------------------------------------------- o prato

	private void prato(BlockPos praca) {
		palco.fazerNoServidor(p -> p.getInventory().clearContent());
		if (!abrir())
			return;
		palco.conferirIgual("estepe", conversa().quer(), "ele quer o prato do povo que a pessoa conhece");
		palco.conferir(palco.noCliente(mc -> ((TelaVelho) mc.screen).testeToques().containsKey("entregar")), "o botão está lá");
		botao("entregar");
		palco.conferirIgual(List.of(), livro().pratos(), "sem o prato, nada acontece");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("give @p galetocraft:buuz 2");
		ficar(-3.2, 0, 0.4);
		palco.foto("4_manto_apagado");
		if (!abrir())
			return;
		botao("entregar");
		palco.conferir(palco.esperarAte(40, () -> livro().pratos().equals(List.of("estepe"))), "o retalho da Estepe acendeu");
		palco.conferirIgual(1, quantos("buuz"), "ele comeu um");
		palco.conferirIgual("TelaVelho", palco.tela(), "a conversa continua aberta");
		palco.conferirIgual("", conversa().quer(), "e ele não conhece outro povo por ela");
		palco.foto("4_conversa_com_retalho");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		ficar(-3.2, 0, 0.4);
		palco.foto("4_retalho_aceso");
		// falta só um: o manto inteiro
		final List<String> outros = Povos.todos().stream().map(PovoDoMundo::id).filter(x -> !x.equals("estepe")).toList();
		palco.fazerNoServidor(p -> VelhoDoFim.testeLivro(p, new Livro(1, outros, false, 0, -1, -1, 0, true)));
		if (!abrir())
			return;
		botao("entregar");
		palco.conferir(palco.esperarAte(40, () -> livro().manto()), "o manto está inteiro");
		palco.conferirIgual(List.of(1, 1), List.of(quantos("manto_pendurado"), quantos("pena_mestra")), "e vêm o manto e a Pena Mestra");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		Ponteiro.telaGrande(palco, () -> {
			ficar(-3.2, 0, 0.4);
			palco.foto("4_manto_inteiro");
		});
		enfeites();
	}

	/** O manto na parede e a roda no chão. */
	private void enfeites() {
		final BlockPos aqui = palco.noServidor(p -> {
			final BlockPos b = BlockPos.containing(VelhoDoFim.testeCorpo().aPartirDaPedra(-14, 0));
			for (int x = -3; x <= 3; x++)
				for (int z = -5; z <= 3; z++)
					for (int y = 0; y <= 4; y++)
						p.level().setBlockAndUpdate(b.offset(x, y + 20, z), y == 0 || z == 3 && y > 0 ? net.minecraft.world.level.block.Blocks.SMOOTH_SANDSTONE.defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
			p.level().setBlockAndUpdate(b.offset(0, 21, 0), EnfeitesDoVelho.RODA.defaultBlockState());
			p.level().setBlockAndUpdate(b.offset(0, 22, 2), EnfeitesDoVelho.MANTO.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.NORTH));
			return b.above(21);
		});
		palco.fazerNoServidor(p -> {
			final Vec3 onde = Vec3.atBottomCenterOf(aqui.offset(1, 0, -4));
			p.teleportTo(onde.x, onde.y, onde.z);
			p.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(aqui.offset(0, 0, 1)));
			p.connection.teleport(onde.x, onde.y, onde.z, p.getYRot(), p.getXRot());
		});
		palco.esperar(20);
		palco.fazerNoCliente(mc -> mc.gui.getChat().clearMessages(true));
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(aqui).is(EnfeitesDoVelho.RODA) && p.level().getBlockState(aqui.offset(0, 1, 2)).is(EnfeitesDoVelho.MANTO)), "os dois enfeites ficam no lugar");
		Ponteiro.telaGrande(palco, () -> palco.foto("4_enfeites"));
		palco.fazerNoServidor(p -> p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(EnfeitesDoVelho.MANTO)));
		palco.esperar(20);
		Ponteiro.telaGrande(palco, () -> palco.foto("4_manto_na_mao"));
		palco.fazerNoServidor(p -> p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY));
		palco.fazerNoServidor(p -> {
			for (BlockPos b : BlockPos.betweenClosed(aqui.offset(-3, -1, -5), aqui.offset(3, 3, 3)))
				p.level().setBlockAndUpdate(b, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
		});
	}

	// ---------------------------------------------------------------- o céu

	private void ceu() {
		final List<String> teve = List.of("cocorak", "pirococo", "wukoco", "quetzalcoco", "castoroco", "sirenoco", "libeloco", "taturico", "vagalo", "mariposoco", "frankoco", "cabacoco", "axococo", "carangoco");
		palco.fazerNoServidor(p -> {
			p.removeAttached(Descobertas.TIPO);
			for (String e : teve)
				Descobertas.capturar(p, DadosGaletocraft.get().especie(e), Palco.galeto(e + ":50", p.getRandom()).individuo());
		});
		if (!abrir())
			return;
		palco.conferirIgual(0, palco.noCliente(mc -> CeuDoVelho.testeNoCeu()), "em pé não há constelação nenhuma");
		botao("sentar");
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> p.getVehicle() instanceof AssentoEntity)), "a pessoa se senta na outra pedra");
		palco.conferir(palco.esperarAte(40, () -> palco.noCliente(mc -> CeuDoVelho.testeNoCeu()) == DadosGaletocraft.get().adultas().size()), "e todas aparecem no céu");
		final double lado = palco.noServidor(p -> p.position().distanceTo(VelhoDoFim.testeCorpo().position()));
		palco.conferir(lado > 1 && lado < 2, "ao lado dele (" + lado + ")");
		palco.esperar(100);
		Ponteiro.telaGrande(palco, () -> {
			olhar(0, -28);
			palco.esperar(20);
			palco.foto("5_ceu");
			for (String e : List.of("cocorak", "wukoco", "quetzalcoco")) {
				olhar(e);
				palco.conferir(palco.esperarAte(60, () -> e.equals(palco.noCliente(mc -> CeuDoVelho.testeEscolhida()))), "olhando para a de " + e + ", ela conta a história");
				palco.esperar(15);
				palco.foto("5_ceu_" + e);
			}
			olhar("morcegalo");
			palco.conferir(palco.esperarAte(60, () -> "morcegalo".equals(palco.noCliente(mc -> CeuDoVelho.testeEscolhida()))), "a que falta também responde");
			palco.esperar(15);
			palco.foto("5_ceu_apagada");
		});
		int achou = 0;
		for (br.galetocraft.dados.Especie e : DadosGaletocraft.get().adultas()) {
			olhar(e.id());
			if (palco.esperarAte(20, () -> e.id().equals(palco.noCliente(mc -> CeuDoVelho.testeEscolhida()))))
				achou++;
			else
				palco.log("não deu para olhar a de " + e.id() + ": veio " + palco.noCliente(mc -> CeuDoVelho.testeEscolhida()));
		}
		palco.conferirIgual(DadosGaletocraft.get().adultas().size(), achou, "sentado, dá para olhar todas");
		palco.contexto.getInput().holdKeyFor((Options o) -> o.keyShift, 6);
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> p.getVehicle() == null)), "Shift levanta");
		palco.conferir(palco.esperarAte(60, () -> palco.noCliente(mc -> CeuDoVelho.testeNoCeu()) == 0), "e o céu volta a ser só escuro");
	}

	private void olhar(String especie) {
		final float[] onde = palco.noCliente(mc -> CeuDoVelho.testeOnde(especie));
		virar(onde[0], onde[1]);
	}

	/** A tantos graus do lado para onde o velho olha. */
	private void olhar(float lado, float inclina) {
		virar(palco.noServidor(p -> VelhoDoFim.testeCorpo().frente()) + lado, inclina);
	}

	private void virar(float giro, float inclina) {
		palco.fazerNoCliente(mc -> {
			mc.player.setYRot(giro);
			mc.player.setXRot(inclina);
			mc.player.yRotO = giro;
			mc.player.xRotO = inclina;
		});
		palco.esperar(3);
	}

	// ---------------------------------------------------------------- o presente de escolher

	private void presente() {
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			br.galetocraft.trabalho.obra.Livro.testeEsquecer(p);
			VelhoDoFim.testeLivro(p, new Livro(N.escolha() - 1, List.of(), false, 0, -1, -1, 0, true));
		});
		if (!abrir())
			return;
		botao("rinha");
		suaVez();
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.VITORIA));
		palco.conferir(palco.esperarAte(1200, () -> palco.tela().equals("TelaVelho")), "na vitória que rende presente, a conversa volta sozinha");
		if (!palco.tela().equals("TelaVelho"))
			return;
		palco.conferirIgual("PRESENTE", palco.noCliente(mc -> ((TelaVelho) mc.screen).testeFolha()), "já na folha dos presentes");
		final List<String> bando = palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().map(Guardado::especie).toList());
		palco.conferirIgual(2, conversa().presentes().size(), "duas coisas para escolher: " + conversa().presentes());
		palco.conferirIgual(bando.getFirst(), conversa().estatua(), "e a estátua do primeiro do Bando");
		palco.esperar(40); // a figura da estátua se monta fora da linha do jogo
		Ponteiro.telaGrande(palco, () -> palco.foto("6_presentes"));
		botao("levar2");
		palco.conferir(palco.esperarAte(40, () -> livro().escolhidos() == 1), "escolhida a estátua");
		palco.conferir(palco.noServidor(p -> br.galetocraft.trabalho.obra.Livro.tem(p, Plantas.estatua(bando.getFirst()))), "a planta dela está no Livro de Plantas");
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> mc.screen instanceof TelaVelho t && t.testeFolha().equals("CONVERSA"))), "e a tela volta para a conversa");

		palco.fazerNoServidor(p -> VelhoDoFim.testeLivro(p, new Livro(2 * N.escolha(), List.of(), false, 1, -1, -1, 0, true)));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		clicar();
		palco.conferir(palco.esperarAte(60, () -> tem("levar2")), "com outro presente esperando, a conversa abre na escolha");
		palco.conferirIgual(bando.get(1), conversa().estatua(), "agora com a estátua do segundo do Bando");
		palco.esperar(40);
		Ponteiro.telaGrande(palco, () -> palco.foto("6_outra_estatua"));

		palco.fazerNoServidor(p -> bando.forEach(e -> br.galetocraft.trabalho.obra.Livro.ganharEstatua(p, e)));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		clicar();
		palco.conferir(palco.esperarAte(60, () -> tem("levar1") && conversa().estatua().isEmpty()), "a escolha se abre de novo, sem estátua");
		final List<ItemStack> l = conversa().presentes();
		palco.conferirIgual(3, l.size(), "quem já tem a estátua do Bando inteiro escolhe entre três coisas: " + l);
		botao("levar1");
		palco.conferir(palco.esperarAte(40, () -> livro().escolhidos() == 2), "escolhido");
		palco.conferirIgual(l.get(1).getCount(), palco.noServidor(p -> p.getInventory().countItem(l.get(1).getItem())), "o presente está na mochila");
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> mc.screen instanceof TelaVelho t && t.testeFolha().equals("CONVERSA"))), "e a tela volta para a conversa");
		palco.conferirIgual(0, palco.noServidor(p -> p.getInventory().countItem(l.get(0).getItem()) + p.getInventory().countItem(l.get(2).getItem())), "só um dos três");
	}
}
