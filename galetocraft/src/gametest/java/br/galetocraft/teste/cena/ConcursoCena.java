package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.tela.TelaCanto;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.evento.Canto;
import br.galetocraft.evento.Canto.Fase;
import br.galetocraft.evento.CantoRegras.Pedido;
import br.galetocraft.evento.Concurso;
import br.galetocraft.evento.PalcoBlock;
import br.galetocraft.evento.PalcoMemoria;
import br.galetocraft.evento.Vespera;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mundo.Calendario;
import br.galetocraft.mundo.Dia;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.teste.Ouvido;
import br.galetocraft.teste.mixin.ChatAcesso;
import br.galetocraft.teste.mixin.GuiAcesso;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.AcessoCanto;
import br.galetocraft.vila.AcessoVilas;
import br.galetocraft.vila.PovoEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Options;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * "Segura a nota!", no jogo de verdade: o caixote num canto do largo, a inscrição, as três rodadas com o povo em volta, segurar, parar, desafinar,
 * ganhar, a tábua com o nome do galeto, pular a vez dos outros, sair no meio, o que atrapalha, a véspera e o largo de antes desta versão.
 * GALETO_CONCURSO=largo,canta,adianta,sai,atrapalha,vespera,antiga,tamanhos roda só algumas partes; GALETO_ESTILO diz de que povo é a vila.
 */
public final class ConcursoCena implements CenaNoJogo, Reabre {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_CONCURSO", "").split(","));
	private static final String ESTILO = System.getenv().getOrDefault("GALETO_ESTILO", "edo"), TAMANHO = System.getenv().getOrDefault("GALETO_TAMANHO", "vila");
	private static final int PEDACOS = 7;
	private Palco palco;
	private BlockPos praca;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		erguer(TAMANHO, 1200);
		parte("largo", this::largo);
		parte("canta", this::canta);
		parte("adianta", this::adianta);
		parte("sai", this::sai);
		parte("atrapalha", this::atrapalha);
		parte("vespera", this::vespera);
		parte("antiga", this::antiga);
		if (SO.get(0).isEmpty() || SO.contains("tamanhos"))
			for (String outro : Stream.of("sitio", "vila", "cidade").filter(t -> !t.equals(TAMANHO)).toList()) {
				erguer(outro, outro.equals("sitio") ? 1700 : 2300);
				parte("tamanhos", this::inteiro);
			}
		arrumar();
		palco.fazerNoServidor(p -> Trofeus.testePor(p, List.of()));
		palco.comando("clear @p");
		palco.comando("gamerule minecraft:advance_time true");
		palco.limpar();
	}

	private void erguer(String tamanho, int x) {
		palco.comando("gamerule minecraft:advance_time false");
		palco.limpar();
		VilaCena.desenharLonge(palco, PEDACOS);
		praca = VilaCena.erguer(palco, tamanho, ESTILO, x, 40).praca();
		palco.log("==== " + tamanho);
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		if (preparar())
			acao.run();
	}

	private void arrumar() {
		palco.fazerNoCliente(mc -> {
			mc.setScreen(null);
			mc.options.setCameraType(CameraType.FIRST_PERSON);
		});
		palco.fazerNoServidor(p -> {
			Canto.testeEsquecer(p.level());
			Recados.testeEsquecer(p);
		});
	}

	/** De manhã no largo, num dia de concurso. */
	private boolean preparar() {
		arrumar();
		palco.comando("gamemode survival @p");
		palco.comando("clear @p");
		palco.bando("cocorak:40", "taturico:5", "esporoco:40", "pirococo:40", "quetzalcoco:80");
		palco.fazerNoServidor(p -> {
			Trofeus.testePor(p, List.of());
			AcessoVilas.achou(p, praca);
		});
		noLargo();
		ateODia(Calendario.Evento.CANTO);
		final boolean ha = palco.esperarAte(300, () -> caixote() != null);
		palco.conferir(ha, "o caixote está no largo");
		return ha;
	}

	/** Acertar o relógio já conta como outro dia: por isso vem antes. */
	private void ateODia(Calendario.Evento qual) {
		palco.comando("time set 1000");
		palco.esperar(30);
		for (int i = 0; i < 12 && palco.noServidor(p -> Calendario.hoje(p.level())) != qual; i++)
			umDia();
		palco.conferirIgual(qual, palco.noServidor(p -> Calendario.hoje(p.level())), "é o dia dele");
	}

	private void umDia() {
		final long hoje = palco.noServidor(p -> Dia.hoje(p.level()));
		palco.comando("time add 24000");
		palco.esperarAte(60, () -> palco.noServidor(p -> Dia.hoje(p.level())) > hoje);
		palco.esperar(25);
	}

	// ---------------------------------------------------------------- o que as partes repetem

	private void noLargo() {
		palco.comando("tp @p " + praca.getX() + " " + (praca.getY() + 1) + " " + praca.getZ());
		palco.chegar();
	}

	private BlockPos caixote() {
		return palco.noServidor(p -> AcessoCanto.onde(p.level(), praca));
	}

	private Vec3 meio() {
		return Vec3.atBottomCenterOf(praca);
	}

	private void ficar(Vec3 pe, Vec3 olho) {
		palco.fazerNoCliente(mc -> {
			mc.gui.getChat().clearMessages(true);
			mc.getToastManager().clear();
		});
		palco.fazerNoServidor(p -> {
			p.getAbilities().flying = false;
			p.onUpdateAbilities();
			p.teleportTo(pe.x, pe.y, pe.z);
			p.lookAt(EntityAnchorArgument.Anchor.EYES, olho);
			p.connection.teleport(pe.x, pe.y, pe.z, p.getYRot(), p.getXRot());
		});
		palco.esperar(6);
	}

	/** Na frente do caixote, a tantos blocos. */
	private void perto(double longe) {
		final BlockPos c = caixote();
		final Direction f = palco.noServidor(p -> p.level().getBlockState(c).getValue(PalcoBlock.FACING));
		ficar(Vec3.atBottomCenterOf(c).add(f.getStepX() * longe, 0, f.getStepZ() * longe), Vec3.atBottomCenterOf(c).add(0, 0.3, 0));
	}

	private void clicar() {
		perto(2.4);
		palco.conferir(palco.esperarAte(100, () -> palco.noCliente(mc -> mc.hitResult instanceof BlockHitResult b && mc.level.getBlockState(b.getBlockPos()).getBlock() instanceof PalcoBlock)),
				"a mira está no caixote");
		palco.fazerNoCliente(mc -> mc.gui.setOverlayMessage(Component.empty(), false));
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(6);
	}

	private String aviso() {
		final Component a = palco.noCliente(mc -> ((GuiAcesso) mc.gui).galetocraft$aviso());
		return a == null ? "" : a.getString();
	}

	private void recusa(String chave, Object... args) {
		clicar();
		palco.conferirIgual(palco.noCliente(mc -> Textos.s(chave, args)), aviso(), "o caixote responde " + chave);
		palco.conferirIgual("nenhuma", palco.tela(), "e não abre nada");
	}

	private boolean abrir() {
		clicar();
		final boolean abriu = palco.esperarAte(40, () -> tem("cantar"));
		palco.conferir(abriu, "um clique no caixote abre a inscrição: " + palco.tela() + " " + aviso());
		return abriu;
	}

	/** Inscreve o galeto desta vaga do Bando. */
	private boolean entrar(int qual) {
		if (!abrir())
			return false;
		botao("galeto" + qual);
		botao("cantar");
		final boolean ha = palco.esperarAte(40, () -> palco.noServidor(p -> Canto.testeCena(praca.below()) != null));
		palco.conferir(ha, "o concurso começa");
		return ha;
	}

	private boolean tem(String botao) {
		return palco.noCliente(mc -> mc.screen instanceof TelaCanto t && t.testeToque(botao) != null);
	}

	private void botao(String nome) {
		palco.esperarAte(20, () -> tem(nome));
		Ponteiro.clicar(palco, palco.noCliente(mc -> mc.screen instanceof TelaCanto t && t.testeToque(nome) != null ? t.testeToque(nome) : new double[] { 1, 1 }));
		palco.esperar(2);
	}

	private <T> T cena(Function<Concurso, T> f, T sem) {
		return palco.noServidor(p -> Canto.testeCena(praca.below()) == null ? sem : f.apply(Canto.testeCena(praca.below())));
	}

	private Fase fase() {
		return cena(Concurso::testeFase, Fase.FORA);
	}

	/** {quem canta, em que fôlego, em que rodada}. */
	private int[] vez() {
		return cena(Concurso::testeVez, new int[] { -1, 0, 0 });
	}

	private List<Integer> pontos(int qual) {
		return cena(c -> c.testePlacar().get(qual).pontos(), List.of());
	}

	private boolean ate(int limite, Predicate<Concurso> quando) {
		return palco.esperarAte(limite, () -> cena(quando::test, false));
	}

	private static boolean vezDe(Concurso c, int quem, Fase fase) {
		return c.testeVez()[0] == quem && c.testeFase() == fase;
	}

	/** Os outros cantam; devolve quando chega a vez de quem se inscreveu. */
	private boolean ateMinhaVez() {
		final boolean chegou = ate(1500, c -> vezDe(c, 0, Fase.CANTA));
		palco.conferir(chegou, "chega a minha vez: " + fase() + " " + Arrays.toString(vez()));
		return chegou;
	}

	private void foto(String nome) {
		Ponteiro.telaGrande(palco, () -> {
			palco.contexto.getInput().setCursorPos(2, 2);
			palco.esperar(3);
			palco.foto(nome);
		});
	}

	private AABB largo(double raio) {
		return AABB.ofSize(meio().add(0, 1, 0), 2 * raio, 4, 2 * raio);
	}

	private int quantos(Class<? extends Entity> tipo, double raio, Predicate<Entity> qual) {
		return palco.noServidor(p -> p.level().getEntitiesOfClass(tipo, largo(raio), qual::test).size());
	}

	private void largoVazio(String quando) {
		palco.esperar(3);
		palco.conferirIgual(0, quantos(Display.BlockDisplay.class, 3, e -> true), quando + ": o caixote sai do meio do largo");
		palco.conferirIgual(0, quantos(GaloEntity.class, 6, e -> ((GaloEntity) e).papel() == br.galetocraft.entidade.Papel.PLATEIA), quando + ": os galetos do concurso também");
	}

	private boolean naConversa(String chave) {
		final String trecho = palco.noCliente(mc -> Textos.s(chave));
		return palco.noCliente(mc -> ((ChatAcesso) mc.gui.getChat()).galetocraft$linhas().stream().anyMatch(m -> m.content().getString().contains(trecho)));
	}

	private String falas() {
		return palco.noServidor(p -> String.join(" | ", p.level().getEntitiesOfClass(PovoEntity.class, largo(12), e -> !e.fala().getString().isEmpty()).stream().map(e -> e.fala().getString()).toList()));
	}

	// ---------------------------------------------------------------- as partes

	/** O caixote, o aviso de manhã e o que ele mostra no dia. */
	private void largo() {
		final BlockPos c = caixote();
		palco.conferir(palco.esperarAte(60, () -> palco.noCliente(mc -> mc.level.getBlockEntity(c) instanceof PalcoMemoria m && m.hoje())), "no dia do concurso, o cliente sabe que é hoje");
		palco.conferirIgual(ESTILO, palco.noServidor(p -> p.level().getBlockState(c).getValue(PalcoBlock.POVO)), "o pano é o do povo da vila");
		perto(3.2);
		palco.esperar(40);
		palco.contexto.getInput().resizeWindow(1600, 900);
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.esperar(30);
		palco.foto("canto_caixote");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.contexto.getInput().resizeWindow(854, 480);
		umDia();
		palco.conferir(palco.esperarAte(80, () -> palco.noCliente(mc -> mc.level.getBlockEntity(c) instanceof PalcoMemoria m && !m.hoje())), "no dia seguinte, não");
		palco.fazerNoServidor(p -> Canto.testeEsquecer(p.level()));
		for (int i = 0; i < 5; i++) {
			palco.fazerNoCliente(mc -> mc.gui.getChat().clearMessages(true));
			umDia();
			palco.conferirIgual(palco.noServidor(p -> Calendario.hoje(p.level())) == Calendario.Evento.CANTO, naConversa("canto.hoje"), "o aviso só vem de manhã, no dia certo");
		}
	}

	/** Um concurso inteiro, com o mouse: cinco fôlegos, uma desafinada que vale 40 e uma parada na hora certa. */
	private void canta() {
		palco.fazerNoServidor(p -> Canto.testeSorte(false, Pedido.COMPRIDO));
		if (!abrir())
			return;
		foto("canto_inscricao");
		Ponteiro.emIngles(palco, x -> foto("canto_inscricao_en"));
		botao("galeto1");
		botao("cantar");
		palco.conferir(palco.esperarAte(40, () -> cena(c -> true, false)), "o concurso começa");
		quemEsta();
		palco.conferir(ate(120, c -> c.testeFase() == Fase.PEDIDO), "o povo pede");
		palco.esperar(14);
		palco.log("falas: " + falas());
		palco.conferir(!falas().isEmpty(), "alguém diz em voz alta o que o povo quer");
		ninguemNaFrente();
		foto("canto_pedido");
		Ouvido.SONS.clear();
		palco.conferir(ate(200, c -> vezDe(c, 1, Fase.CANTA)), "o primeiro da vila canta");
		palco.esperar(8);
		palco.conferir(Ouvido.SONS.stream().anyMatch(s -> s.nome().startsWith("voz.nota")), "e a nota se ouve: " + Ouvido.SONS.stream().map(Ouvido.Som::nome).distinct().toList());
		noCaixote(1);
		foto("canto_rival");
		if (!ateMinhaVez())
			return;
		palco.conferirIgual(1, vez()[1], "o primeiro fôlego vem sozinho");
		botao("segurar"); // antes de o fôlego acabar: a nota nem pára
		palco.conferir(ate(40, c -> c.testeVez()[1] == 2 || c.testeFase() == Fase.ESPERA) && fase() == Fase.CANTA, "quem responde antes do fim do fôlego não espera: " + fase() + " " + Arrays.toString(vez()));
		palco.conferir(ate(60, c -> c.testeFase() == Fase.ESPERA), "sem resposta, a nota espera");
		palco.conferirIgual(2, vez()[1], "no segundo fôlego");
		botao("segurar");
		palco.conferir(ate(60, c -> c.testeFase() == Fase.ESPERA && c.testeVez()[1] == 3), "terceiro fôlego");
		noCaixote(0);
		palco.log("gente em volta: " + quantos(PovoEntity.class, 11, e -> true));
		foto("canto_minha_vez");
		deFora("canto_de_fora");
		ninguemNaFrente();
		botao("segurar");
		palco.conferir(ate(60, c -> c.testeFase() == Fase.ESPERA && c.testeVez()[1] == 4), "quarto fôlego");
		botao("segurar");
		palco.conferir(ate(60, c -> c.testeFase() == Fase.PALMAS && c.testeVez()[0] == 0), "no quinto ela pára sozinha");
		palco.conferirIgual(List.of(80), pontos(0), "cinco fôlegos no Comprido");

		palco.fazerNoServidor(p -> Canto.testeSorte(true, Pedido.ENGRACADO));
		if (!ateMinhaVez())
			return;
		palco.conferirIgual(1, vez()[2], "segunda rodada");
		Ouvido.SONS.clear();
		botao("segurar");
		palco.conferir(ate(60, c -> c.testeFase() == Fase.DESAFINA), "a voz racha");
		palco.esperar(8);
		palco.conferir(Ouvido.SONS.stream().anyMatch(s -> s.nome().startsWith("voz.desafina")), "e se ouve");
		foto("canto_desafinou");
		palco.log("falas: " + falas());
		palco.conferirIgual(List.of(80, 40), pontos(0), "desafinar no Engraçado vale 40");
		palco.fazerNoServidor(p -> Canto.testeSorte(true, Pedido.FORTE));
		if (!ateMinhaVez())
			return;
		palco.conferir(ate(60, c -> c.testeFase() == Fase.ESPERA), "terceira rodada: a nota espera");
		Ouvido.SONS.clear();
		botao("parar");
		palco.conferirIgual(List.of(80, 40, 30), pontos(0), "parar no primeiro, no Forte");
		palco.esperar(3);
		palco.conferir(Ouvido.SONS.stream().anyMatch(s -> s.nome().equals("palmas")), "palmas");
		palco.conferir(ate(120, c -> c.testeFase() == Fase.FIM), "acabou");
		palco.log("placar: " + cena(c -> c.testePlacar().stream().map(x -> x.galeto() + " (" + x.dono() + ") " + x.pontos()).toList(), List.of()));
		Ouvido.SONS.clear();
		palco.esperar(50);
		foto("canto_ganhou");
		palco.conferir(Ouvido.SONS.stream().anyMatch(Ouvido.Som::canta), "quem ganhou canta");
		botao("voltar");
		palco.conferirIgual("nenhuma", palco.tela(), "Voltar fecha a tela");
		largoVazio("no fim");
		palco.conferir(palco.noServidor(p -> Trofeus.tem(p, Canto.TROFEU)), "a fita é de quem ganhou");
		palco.conferirIgual("Taturico 150", palco.noServidor(p -> AcessoCanto.tabua(p.level(), praca).campeao().galeto() + " " + AcessoCanto.tabua(p.level(), praca).campeao().pontos()),
				"o nome do galeto fica na tábua, e ele é de nível 5");
		perto(2.2);
		palco.esperar(20);
		palco.contexto.getInput().resizeWindow(1600, 900);
		palco.esperar(5);
		palco.foto("canto_tabua");
		palco.contexto.getInput().resizeWindow(854, 480);
		recusa("canto.ja_cantou");
	}

	/** Quem está no largo e onde: os quatro, os três donos, o caixote no meio e quem julga de frente. */
	private void quemEsta() {
		palco.esperar(4);
		palco.conferirIgual(1, quantos(Display.BlockDisplay.class, 2, e -> true), "um caixote no meio do largo");
		final List<GaloEntity> galetos = cena(Concurso::testeGaletos, List.<GaloEntity>of());
		palco.conferir(galetos.size() == 4 && galetos.stream().allMatch(g -> g != null && g.isAlive()), "quatro galetos: " + galetos);
		palco.conferirIgual(4, new HashSet<>(galetos.stream().map(GaloEntity::especie).toList()).size() + (galetos.stream().skip(1).anyMatch(g -> g.especie().equals(galetos.getFirst().especie())) ? 1 : 0),
				"os três da vila são de espécies diferentes");
		final List<PovoEntity> donos = cena(Concurso::testeDonos, List.<PovoEntity>of());
		palco.conferirIgual(3, donos.size(), "e os donos dos três da vila");
		final Vec3 eu = palco.noServidor(Entity::position);
		palco.conferir(Math.abs(eu.distanceTo(meio()) - 5) < 0.4, "quem julga fica a cinco blocos do caixote: " + eu);
		for (Entity e : Stream.concat(galetos.stream(), donos.stream()).toList())
			palco.conferir(palco.noServidor(p -> p.level().noBlockCollision(e, e.getBoundingBox().deflate(0.05)) && Math.abs(e.getY() - praca.getY()) < 0.1), "em lugar livre: " + e.getName().getString() + " " + e.position());
	}

	private void noCaixote(int quem) {
		final Vec3 g = cena(c -> c.testeGaletos().get(quem).position(), Vec3.ZERO);
		palco.conferir(g.distanceTo(meio().add(0, PalcoBlock.ALTO, 0)) < 0.15, "quem canta está em cima do caixote: " + g.subtract(meio()));
	}

	/** Entre quem julga e o caixote não fica ninguém da vila, nem colado em quem julga. Quem já estava ali tem 3 segundos para sair andando. */
	private void ninguemNaFrente() {
		int demorou = 0;
		while (!naFrente().isEmpty() && demorou < 60) {
			palco.esperar(5);
			demorou += 5;
		}
		palco.conferirIgual(List.of(), naFrente(), "ninguém tapa a vista de quem julga, depois de " + demorou + " tiques");
	}

	private List<String> naFrente() {
		return palco.noServidor(p -> {
			final Vec3 eu = p.position(), ate = meio().subtract(eu);
			return p.level().getEntitiesOfClass(PovoEntity.class, largo(7)).stream().filter(e -> {
				final double t = Math.clamp(e.position().subtract(eu).dot(ate) / ate.lengthSqr(), 0, 1);
				return e.position().closerThan(eu.add(ate.scale(t)), 2.2);
			}).map(e -> e.getName().getString()).toList();
		});
	}

	/** O largo visto de trás de quem julga, sem a tela, enquanto a nota espera. */
	private void deFora(String nome) {
		final Canto.Estado agora = palco.noCliente(mc -> ((TelaCanto) mc.screen).testeAgora());
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.contexto.getInput().resizeWindow(1920, 1080);
		Olhar.deFora(palco, 28, 9, 4.5);
		palco.esperar(10);
		palco.foto(nome);
		palco.contexto.getInput().resizeWindow(854, 480);
		Olhar.deDentro(palco);
		palco.fazerNoCliente(mc -> mc.setScreen(TelaCanto.teste(null, agora)));
		palco.esperar(3);
	}

	/** Quem não quer ver os outros pula para a própria vez, e o que eles fariam se resolve na mesma hora. */
	private void adianta() {
		if (!entrar(0))
			return;
		palco.conferir(ate(120, c -> c.testeFase() == Fase.PEDIDO), "o povo pede");
		botao("adiantar");
		for (int i = 1; i <= 3; i++)
			palco.conferirIgual(1, pontos(i).size(), "o da vila número " + i + " já cantou");
		palco.conferirIgual(0, vez()[0], "e é a minha vez");
		palco.conferir(ate(200, c -> vezDe(c, 0, Fase.ESPERA)), "o meu canta");
		botao("parar");
		palco.conferir(ate(400, c -> vezDe(c, 1, Fase.CANTA) && c.testeVez()[2] == 1), "segunda rodada, o primeiro da vila");
		palco.esperarAte(20, () -> tem("adiantar"));
		botao("adiantar");
		palco.conferir(pontos(1).size() == 2 && pontos(2).size() == 2 && pontos(3).size() == 2, "no meio da nota de um deles também: " + pontos(1) + pontos(2) + pontos(3));
		palco.conferir(ate(200, c -> vezDe(c, 0, Fase.ESPERA)), "e vem a minha vez");
		noCaixote(0);
		peloTeclado("parar");
		palco.conferirIgual(2, pontos(0).size(), "o Enter pára a nota");
		palco.conferir(ate(400, c -> c.testeFase() == Fase.PEDIDO), "terceira rodada");
		peloTeclado("adiantar");
		palco.conferir(ate(200, c -> vezDe(c, 0, Fase.ESPERA)), "a última nota");
		palco.esperarAte(20, () -> tem("segurar")); // o relógio do servidor corre na frente da tela
		palco.esperar(2);
		palco.conferirIgual("segurar", palco.noCliente(mc -> ((TelaCanto) mc.screen).testeTeclado()), "quem joga pelo teclado já encontra o botão escolhido");
		palco.conferir(tem("parar"), "e os dois botões valem");
		botao("parar");
		palco.conferir(ate(100, c -> c.testeFase() == Fase.FIM), "acabou");
		final List<Integer> somas = cena(c -> c.testePlacar().stream().map(Canto.Cantor::total).toList(), List.of());
		final int maior = somas.stream().mapToInt(Integer::intValue).max().orElse(0);
		palco.conferirIgual(maior, palco.noServidor(p -> AcessoCanto.tabua(p.level(), praca).campeao().pontos()), "a tábua guarda quem fez mais: " + somas);
		palco.conferir(palco.esperarAte(400, () -> fase() == Fase.FORA), "sem clicar em nada, ele acaba sozinho");
		palco.conferirIgual(somas.getFirst() == maior, palco.noServidor(p -> Trofeus.tem(p, Canto.TROFEU)), "a fita só vem para quem ganha");
		largoVazio("sozinho");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private void peloTeclado(String botao) {
		palco.esperarAte(20, () -> tem(botao));
		palco.fazerNoCliente(mc -> ((TelaCanto) mc.screen).testeIr(botao));
		palco.esperar(2);
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
		palco.esperar(4);
	}

	private void sai() {
		if (!entrar(2))
			return;
		palco.conferir(ate(120, c -> c.testeFase() == Fase.PEDIDO), "o povo pede");
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(3);
		palco.conferir(tem("ficar") && tem("sair"), "o Esc pergunta antes de sair");
		foto("canto_sair");
		botao("ficar");
		palco.conferir(tem("adiantar") && !tem("sair"), "Ficar volta ao concurso");
		palco.conferir(fase() != Fase.FORA, "que não parou");
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(3);
		botao("sair");
		palco.esperar(4);
		palco.conferirIgual(Fase.FORA, fase(), "Sair acaba com ele");
		palco.conferirIgual("nenhuma", palco.tela(), "a tela fecha");
		palco.conferirIgual(false, palco.noCliente(mc -> mc.options.hideGui), "a barra do jogo volta");
		largoVazio("quem sai");
		palco.conferirIgual(false, palco.noServidor(p -> Trofeus.tem(p, Canto.TROFEU)), "sem fita");
		recusa("canto.ja_cantou");
	}

	/** O que o mundo atrapalha não gasta a vez, e o caixote diz por que não dá. */
	private void atrapalha() {
		if (!entrar(0))
			return;
		palco.conferir(ate(120, c -> c.testeFase() == Fase.PEDIDO), "o povo pede");
		palco.comando("tp @p " + (praca.getX() + 20) + " " + praca.getY() + " " + praca.getZ());
		palco.esperar(8);
		palco.conferirIgual(Fase.FORA, fase(), "levado para longe, o concurso acaba");
		palco.conferirIgual("nenhuma", palco.tela(), "a tela fecha");
		noLargo();
		largoVazio("de longe");
		palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(praca, Blocks.STONE.defaultBlockState()));
		recusa("canto.tapado");
		palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(praca, Blocks.AIR.defaultBlockState()));
		if (abrir()) // a vez não foi gasta
			palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(3);
		palco.conferirIgual("nenhuma", palco.tela(), "o Esc na inscrição só fecha");
		final EquipeTreinador antes = palco.noServidor(EquipeTreinador::de);
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.VAZIA));
		recusa("desafio.sem_bando");
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, antes));
		final Vec3 aqui = Vec3.atBottomCenterOf(caixote()).add(0, 0, 3);
		palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(BlockPos.containing(aqui), PalcoBlock.de("nilo", Direction.NORTH)));
		palco.comando("time add 10500");
		palco.esperar(25);
		recusa("canto.fechou", 5);
		umDia();
		palco.comando("time add -10500");
		palco.esperar(5);
		final int faltam = palco.noServidor(p -> Calendario.faltam(Dia.hoje(p.level()), p.level().getSeed(), Calendario.Evento.CANTO));
		recusa("canto.falta", faltam);
		ficar(aqui.add(0, 0, -2.2), aqui.add(0, 0.3, 0));
		palco.fazerNoCliente(mc -> mc.gui.setOverlayMessage(Component.empty(), false));
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(6);
		palco.conferirIgual(palco.noCliente(mc -> Textos.s("canto.enfeite")), palco.noCliente(mc -> String.valueOf(((GuiAcesso) mc.gui).galetocraft$aviso() == null ? "" : ((GuiAcesso) mc.gui).galetocraft$aviso().getString())),
				"o caixote posto à mão é só enfeite");
		palco.fazerNoServidor(p -> p.level().removeBlock(BlockPos.containing(aqui), false));
	}

	/** Quem conversa na barbearia e quem lê o quadro fica sabendo na véspera e no dia. */
	private void vespera() {
		palco.conferir(noticias().contains("canto.hoje") && !noticias().contains("canto.amanha"), "no dia: " + noticias());
		for (int i = 0; i < 4; i++) {
			umDia();
			palco.conferirIgual(i == 3, noticias().contains("canto.amanha"), "a véspera, no dia " + (i + 1) + " depois dele: " + noticias());
		}
	}

	private List<String> noticias() {
		return palco.noServidor(p -> Vespera.agora(p.level()).stream().map(Vespera.Noticia::chave).toList());
	}

	/** O largo de um mundo de antes desta versão ganha o caixote sozinho, uma vez só. */
	private void antiga() {
		palco.fazerNoServidor(p -> AcessoCanto.deAntes(p.level(), praca));
		palco.conferir(palco.esperarAte(200, () -> caixote() != null && palco.noServidor(p -> AcessoCanto.tabua(p.level(), praca)) != null), "o caixote volta");
		palco.fazerNoServidor(p -> p.level().removeBlock(AcessoCanto.onde(p.level(), praca), false));
		palco.esperar(60);
		palco.conferir(palco.noServidor(p -> AcessoCanto.tabua(p.level(), praca)) == null, "mas quem o quebrou não o vê renascer");
		palco.fazerNoServidor(p -> AcessoCanto.deAntes(p.level(), praca));
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> AcessoCanto.tabua(p.level(), praca)) != null), "");
	}

	/** Um concurso começa bem neste tamanho de vila. */
	private void inteiro() {
		if (!entrar(4)) // a Lenda, o maior galeto que há
			return;
		quemEsta();
		palco.conferir(ate(120, c -> c.testeFase() == Fase.PEDIDO), "o povo pede");
		botao("adiantar");
		palco.conferir(ate(200, c -> vezDe(c, 0, Fase.ESPERA)), "e o meu canta");
		noCaixote(0);
		foto("canto_lenda_" + (int) meio().x);
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(3);
		botao("sair");
		largoVazio("neste largo");
	}

	// ---------------------------------------------------------------- fechar o mundo no meio

	private static BlockPos ondeFicou;
	private static PalcoMemoria.Campeao ficou;

	@Override
	public void antesDeFechar(Palco palco) {
		this.palco = palco;
		erguer(TAMANHO, 1200);
		if (!preparar() || !entrar(0))
			return;
		for (int i = 0; i < 3; i++) {
			palco.conferir(ate(500, c -> c.testeFase() == Fase.PEDIDO), "o povo pede");
			botao("adiantar");
			palco.conferir(ate(200, c -> vezDe(c, 0, Fase.ESPERA)), "canta");
			botao("parar");
		}
		palco.conferir(ate(200, c -> c.testeFase() == Fase.FIM), "acabou");
		botao("voltar");
		palco.conferir(palco.esperarAte(40, () -> fase() == Fase.FORA), "e o largo volta a ser da vila");
		ficou = palco.noServidor(p -> AcessoCanto.tabua(p.level(), praca).campeao());
		palco.conferir(!ficou.vazio(), "a tábua tem nome: " + ficou);
		palco.fazerNoServidor(p -> Canto.testeEsquecer(p.level()));
		palco.conferir(entrar(1) && ate(400, c -> vezDe(c, 1, Fase.CANTA)), "e outro concurso fica pela metade");
		ondeFicou = praca;
	}

	@Override
	public void depoisDeAbrir(Palco palco) {
		this.palco = palco;
		praca = ondeFicou;
		if (praca == null)
			return;
		palco.esperar(40);
		palco.conferirIgual(ficou, palco.noServidor(p -> AcessoCanto.tabua(p.level(), praca) == null ? null : AcessoCanto.tabua(p.level(), praca).campeao()), "a tábua é a mesma");
		largoVazio("ao reabrir");
		palco.conferirIgual(0, palco.noServidor(p -> (int) p.level().getEntitiesOfClass(PovoEntity.class, largo(6), AcessoCanto::deFora).size()), "nem os donos");
		palco.conferirIgual("nenhuma", palco.tela(), "nenhuma tela");
		if (abrir()) // fechar o jogo não gasta a vez
			palco.fazerNoCliente(mc -> mc.setScreen(null));
	}
}
