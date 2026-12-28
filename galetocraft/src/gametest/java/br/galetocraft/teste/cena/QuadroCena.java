package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.comercio.Papo;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galo.Peso;
import br.galetocraft.teste.cena.VilaCena.Lugar;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Linhagem;
import br.galetocraft.client.tela.TelaBase;
import br.galetocraft.client.tela.TelaFilhote;
import br.galetocraft.dados.Atributo;
import br.galetocraft.galo.Individuo;
import br.galetocraft.vila.PedeFilhote;
import br.galetocraft.vila.AcessoQuadro;
import br.galetocraft.vila.AcessoQuadro.Coisinha;
import br.galetocraft.vila.AcessoVilas;
import br.galetocraft.vila.Coisa;
import br.galetocraft.vila.Pedido;
import br.galetocraft.vila.PovoEntity;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * O quadro de pedidos de uma vila, do papel aos Grãos: os três do dia e as coisas deles no largo, quem pediu ao lado, a tela, pegar e
 * largar, o galeto que faz, o carinho no braço, a caixa que vai para outra vila, o dia seguinte, a vila de antes desta versão e um bloco
 * posto em cima do lugar. GALETO_QUADRO escolhe as partes (papeis,banco,fazer,colo,levar,amanha,antiga,todas) e GALETO_ESTILO, o povo.
 */
public final class QuadroCena implements CenaNoJogo {
	private static final List<String> SO = List.of(System.getenv().getOrDefault("GALETO_QUADRO", "papeis,filhote,banco,fazer,colo,levar,amanha,antiga,todas").split(","));
	private static final String ESTILO = System.getenv().getOrDefault("GALETO_ESTILO", "edo"), TAMANHO = System.getenv().getOrDefault("GALETO_TAMANHO", "vila");
	/** Cinco Caipiras que, juntos, dão conta de tudo o que um quadro pode pedir. */
	private static final String[] BANDO = { "salambrasa:20", "castoroco:20", "axococo:20", "libeloco:20", "vagalo:20" };
	/** Até onde vai o largo: longe do meio disto, a coisa não é dele. */
	private static final Map<String, Integer> LARGO = Map.of("sitio", 14, "vila", 20, "cidade", 29);

	private Palco palco;
	private Lugar l;
	/** Em que o último clique bateu: um galeto ou alguém que passe na frente também o recebe. */
	private String mirava = "";

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		palco.bando(BANDO);
		VilaCena.desenharLonge(palco, 8);
		Relogio.comandos(palco, "gamemode creative @p", "gamerule advance_time false", "time set 1000", "weather clear");
		l = VilaCena.erguer(palco, TAMANHO, ESTILO, 3000, 0);
		VilaCena.naPraca(palco, l);
		Relogio.acelerar(palco, 100);
		final Map<String, Runnable> partes = new LinkedHashMap<>();
		partes.put("papeis", this::papeis);
		partes.put("filhote", this::filhote);
		partes.put("banco", this::banco);
		partes.put("fazer", this::fazer);
		partes.put("colo", this::colo);
		partes.put("levar", this::levar);
		partes.put("amanha", this::amanha);
		partes.put("antiga", this::antiga);
		partes.put("todas", this::todas);
		partes.put("cliques", () -> { // o mesmo serviço várias vezes: ninguém no caminho pode engolir o clique
			for (int i = 0; i < 5; i++)
				umPedido("forno", "salambrasa", 20, 1, true);
		});
		partes.forEach((nome, parte) -> {
			if (!SO.contains(nome))
				return;
			palco.log("---- " + nome);
			recomecar();
			parte.run();
		});
		recomecar();
		palco.comando("forceload remove all");
		palco.limpar();
	}

	// ---------------------------------------------------------------- o que as partes repetem

	private void recomecar() {
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoServidor(p -> {
			ColoEMontaria.recolher(p);
			AcessoQuadro.zerar(p);
			p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
		});
		palco.comando("time set 1000");
		palco.esperar(3);
	}

	private List<Coisinha> coisas() {
		return palco.noServidor(p -> AcessoQuadro.coisas(p.level(), l.praca()));
	}

	private Coisinha coisa(String qual) {
		return coisas().stream().filter(c -> c.id().equals(qual)).findFirst().orElseThrow(() -> new IllegalStateException("não há " + qual + " em " + coisas()));
	}

	private void pedir(int nivel, String... quais) {
		palco.fazerNoServidor(p -> AcessoQuadro.pedir(p.level(), l.praca(), null, nivel, quais));
		Relogio.acelerar(palco, 45); // uma vez por segundo o quadro arruma o largo
	}

	/** Pega (ao lado da coisa) ou larga o papel do jeito que a tela manda. */
	private void mexer(String qual, boolean pega) {
		if (pega)
			diante(coisa(qual), 2.6);
		final var m = palco.noServidor(p -> AcessoQuadro.mexe(p.level(), l.praca(), qual, pega));
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(m));
		palco.esperar(3);
	}

	private String mira() {
		return palco.noCliente(mc -> mc.hitResult instanceof EntityHitResult e ? e.getEntity().getName().getString() + " " + e.getEntity().getType().toShortString()
				: mc.hitResult instanceof BlockHitResult b ? mc.level.getBlockState(b.getBlockPos()).getBlock().getName().getString() + " em " + b.getBlockPos().toShortString() : "nada");
	}

	private void usar() {
		mirava = mira();
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(4);
	}

	/** Clica na coisa, assim que ninguém está na frente dela: o galeto que acabou o serviço ainda está ali, e o clique o pegaria no colo. */
	private void usar(Coisinha c) {
		// gente parada na frente não é defeito: quem joga dá um passo para mais perto, ou para o lado
		boolean achou = palco.esperarAte(120, () -> miraEm(c));
		for (int giro : new int[] { 0, 35, -35 })
			if (!achou) {
				palco.log(c.id() + ": na frente está " + mira());
				final Vec3 alvo = Vec3.atBottomCenterOf(c.onde());
				diante(alvo.add(c.daFrente(1.5, 1.62).subtract(alvo).yRot((float) Math.toRadians(giro))), alvo.add(0, 0.5, 0));
				achou = palco.esperarAte(60, () -> miraEm(c));
			}
		palco.conferir(achou, c.id() + ": dá para clicar nela");
		usar();
	}

	private boolean miraEm(Coisinha c) {
		return palco.noCliente(mc -> mc.hitResult instanceof BlockHitResult b && b.getBlockPos().equals(c.onde()));
	}

	/** No chão, a esta distância da frente da coisa, olhando para ela. */
	private void diante(Coisinha c, double longe) {
		diante(c.daFrente(longe, 1.62), Vec3.atBottomCenterOf(c.onde()).add(0, 0.5, 0));
	}

	private void diante(Vec3 olho, Vec3 alvo) {
		VilaCena.olhar(palco, olho, alvo);
		palco.fazerNoServidor(p -> {
			p.getAbilities().flying = false;
			p.onUpdateAbilities();
		});
		palco.esperar(5);
	}

	private int papo() {
		return palco.noServidor(p -> Papo.de(p));
	}

	private List<String> anotados() {
		return palco.noServidor(p -> AcessoQuadro.anotados(p));
	}

	private boolean fez(String qual) {
		return palco.noServidor(p -> AcessoQuadro.fez(p, l.praca(), qual));
	}

	private void foto(Vec3 olho, Vec3 alvo, String nome) {
		VilaCena.foto(palco, olho, alvo, nome);
	}

	// ---------------------------------------------------------------- quem pediu estava sentado

	private void banco() {
		pedir(1, "forno");
		diante(coisa("forno"), 8);
		palco.conferir(palco.esperarAte(600, () -> coisa("forno").pessoa() != null), "quem pediu está na rua");
		final PovoEntity quem = coisa("forno").pessoa();
		if (quem == null)
			return;
		palco.conferir(palco.noServidor(p -> AcessoVilas.sentar(quem, 12000)), "há um banco para ela");
		palco.conferir(palco.noServidor(p -> AcessoVilas.sentada(quem)), "ela está sentada: " + palco.noServidor(p -> quem.position() + " " + AcessoVilas.faz(quem)));
		boolean foi = false;
		for (int i = 0; i < 20 && !foi; i++) { // ela fica só um tempo ao lado, e depois volta ao dia dela
			Relogio.acelerar(palco, 60);
			foi = coisa("forno").pessoaAoLado();
		}
		palco.conferir(foi, "ela se levanta e vai para o lado do que pediu: " + palco.noServidor(p -> quem.position() + " " + AcessoVilas.faz(quem)));
	}

	// ---------------------------------------------------------------- os três do dia, a tela, pegar e largar

	private void papeis() {
		final BlockPos quadro = palco.noServidor(p -> AcessoQuadro.quadro(p.level(), l.praca()));
		palco.conferir(quadro != null, "o largo tem um quadro de pedidos");
		if (quadro == null)
			return;
		final List<Coisinha> tres = coisas();
		palco.log("pedidos de hoje: " + tres);
		palco.conferirIgual(3, tres.size(), "três pedidos");
		palco.conferirIgual(3L, tres.stream().map(Coisinha::tipo).distinct().count(), "de três tipos diferentes");
		palco.conferirIgual(3L, tres.stream().map(Coisinha::quem).distinct().count(), "de três pessoas diferentes");
		palco.conferir(tres.stream().allMatch(Coisinha::noMundo), "as três coisas estão no largo");
		palco.conferir(tres.stream().allMatch(c -> c.onde().getY() == l.praca().getY() && c.onde().closerThan(l.praca(), LARGO.get(l.tamanho()))), "no chão do largo");
		palco.conferirIgual(List.of(), semCaminho(quadro, tres), "do meio do largo se chega a pé ao quadro e às coisas");
		palco.conferir(palco.noServidor(p -> AcessoQuadro.lembra(p.level(), l.praca())), "salvo e lido, o quadro lembra de tudo");
		aoLado();

		final Direction frente = palco.noServidor(p -> p.level().getBlockState(quadro).getValue(BlockStateProperties.HORIZONTAL_FACING));
		final Vec3 meio = Vec3.atBottomCenterOf(quadro), la = Vec3.atLowerCornerOf(frente.getUnitVec3i()), lado = la.yRot((float) Math.PI / 2);
		foto(meio.add(la.scale(6)).add(lado.scale(2.5)).add(0, 2.4, 0), meio.add(0, 1.1, 0), "quadro_no_largo");
		foto(meio.add(la.scale(3)).add(0, 1.7, 0), meio.add(0, 1.2, 0), "quadro_de_perto");
		for (int i = 0; i < 3; i++)
			foto(tres.get(i).daFrente(3.6, 2.2), Vec3.atBottomCenterOf(tres.get(i).onde()).add(0, 0.7, 0), "quadro_coisa_" + i + "_" + tres.get(i).id());
		VilaCena.doAlto(palco, l, "quadro_do_alto");

		diante(meio.add(la.scale(2.4)).add(0, 1.62, 0), meio.add(0, 1.2, 0));
		usar();
		palco.conferirIgual("TelaQuadro", palco.tela(), "clicar no quadro abre os papéis");
		palco.esperar(45);
		Ponteiro.mover(palco, 2, 2);
		palco.foto("quadro_tela");
		Ponteiro.mover(palco, papel(1)[0], papel(1)[1] - 70);
		palco.esperar(10);
		palco.foto("quadro_tela_dica");
		Ponteiro.telaGrande(palco, () -> {
			Ponteiro.mover(palco, papel(0)[0], papel(0)[1] - 70);
			palco.esperar(10);
			palco.foto("quadro_tela_grande");
		});
		for (int i = 0; i < 3; i++) {
			Ponteiro.clicar(palco, papel(i));
			palco.esperar(3);
		}
		palco.conferirIgual(new HashSet<>(tres.stream().map(Coisinha::id).toList()), new HashSet<>(anotados()), "os três botões anotam os três pedidos");
		palco.conferirIgual(3, palco.noCliente(mc -> AcessoQuadro.anotados(Objects.requireNonNull(mc.player)).size()), "e a tela dela sabe");
		palco.foto("quadro_tela_pegos");
		Ponteiro.clicar(palco, papel(2));
		palco.esperar(3);
		palco.conferirIgual(2, anotados().size(), "clicar de novo larga");
		Ponteiro.clicar(palco, papel(2));
		palco.esperar(3);
		palco.conferirIgual(3, anotados().size(), "e no mesmo dia dá para pegar outra vez");
		Ponteiro.emIngles(palco, p -> {
			Ponteiro.mover(palco, papel(1)[0], papel(1)[1] - 70);
			p.esperar(10);
			p.foto("quadro_tela_en");
		});
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(3);
		palco.conferir(MapaCena.noMapa(palco, "pedido"), "os pedidos dela aparecem no mapa");
	}

	// ---------------------------------------------------------------- o papel que pede um filhote de ninho

	private void abrirQuadro() {
		final BlockPos quadro = palco.noServidor(p -> AcessoQuadro.quadro(p.level(), l.praca()));
		final Direction frente = palco.noServidor(p -> p.level().getBlockState(quadro).getValue(BlockStateProperties.HORIZONTAL_FACING));
		final Vec3 meio = Vec3.atBottomCenterOf(quadro);
		diante(meio.add(Vec3.atLowerCornerOf(frente.getUnitVec3i()).scale(2.4)).add(0, 1.62, 0), meio.add(0, 1.2, 0));
		usar();
		palco.esperar(4);
	}

	private boolean tocar(String botao) {
		final double[] onde = palco.noCliente(mc -> mc.screen instanceof TelaBase t ? t.testeToque(botao) : null);
		if (onde == null)
			return false;
		Ponteiro.clicar(palco, onde);
		palco.esperar(3);
		return true;
	}

	private void filhote() {
		final PedeFilhote pede = palco.noServidor(p -> AcessoQuadro.filhote(p.level(), l.praca()));
		palco.conferir(pede != null, "a vila pede um filhote: " + pede);
		if (pede == null)
			return;
		palco.conferir(!pede.feito() && pede.dias() >= 1 && pede.dias() <= 3, "por alguns dias: " + pede.dias());
		palco.conferirIgual(pede, palco.noServidor(p -> AcessoQuadro.filhote(p.level(), l.praca())), "e não muda de um segundo para outro");
		palco.bando("vagalo:20", "castoroco:20");
		abrirQuadro();
		palco.foto("filhote_no_quadro");
		palco.conferir(tocar("filhote"), "o papel dele se toca");
		palco.conferirIgual("TelaFilhote", palco.tela(), "e abre o pedido");
		palco.foto("filhote_ninguem_serve");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		// três desta espécie: um do mato, um de ninho e um neto de ninho com estrela
		final int[] sangue = new int[Atributo.values().length];
		java.util.Arrays.fill(sangue, 30);
		final java.util.function.Function<Linhagem, Guardado> novo = linhagem -> new Guardado(java.util.UUID.randomUUID(), pede.especie(), Individuo.doOvo(sangue, Individuo.Sexo.FEMEA)).comLinhagem(linhagem);
		final Guardado mato = novo.apply(Linhagem.DO_MATO), pai = novo.apply(Linhagem.DO_MATO);
		final Linhagem simples = new Linhagem(Linhagem.arvore(mato, pai), List.of(mato.id(), pai.id()), "", List.of(), java.util.Optional.empty(), "", "", br.galetocraft.captura.Familia.NENHUMA);
		final Guardado base = novo.apply(simples), filho = base.comMemoria(base.memoria().comApelido("#teimoso"));
		palco.fazerNoServidor(p -> {
			for (Guardado g : List.of(mato, filho))
				EquipeTreinador.gravar(p, EquipeTreinador.de(p).comCapturado(g));
		});
		palco.esperar(5);
		abrirQuadro();
		tocar("filhote");
		palco.conferirIgual(1, palco.noCliente(mc -> ((TelaFilhote) mc.screen).testeServem()), "só o que saiu de um ovo serve");
		palco.foto("filhote_um_serve");
		palco.conferir(tocar("filhote_0"), "escolher qual");
		palco.foto("filhote_despedida");
		final int antes = papo();
		final double[] botao = palco.noCliente(mc -> ((TelaFilhote) mc.screen).testeSegurar());
		Ponteiro.segurar(palco, 15, botao);
		palco.esperar(3);
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).achar(filho.id()) != null), "soltar antes de encher não manda ninguém");
		Ponteiro.segurar(palco, 55, botao);
		palco.conferirIgual("nenhuma", palco.tela(), "segurar até o fim fecha a tela");
		palco.esperar(3);
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).achar(filho.id()) == null), "ele não é mais da pessoa");
		palco.conferirIgual(antes + pede.paga(filho), papo(), "a vila pagou");
		palco.conferir(palco.noServidor(p -> AcessoQuadro.moram(p.level(), l.praca()).stream().anyMatch(g -> g.id().equals(filho.id()) && g.memoria().apelido().equals("#teimoso"))), "ele mora no poleiro da vila, com o nome dele");
		palco.conferir(palco.noServidor(p -> AcessoQuadro.filhote(p.level(), l.praca()).feito()), "e o papel ficou carimbado");
		palco.foto("filhote_entregue");
		palco.conferir(palco.esperarAte(400, () -> palco.noServidor(p -> AcessoQuadro.corpos(p.level(), l.praca()).stream().anyMatch(c -> br.galetocraft.captura.Apelidos.nome(filho).equals(c.getCustomName())))), "e anda pela vila");
		final Vec3 ele = palco.noServidor(p -> AcessoQuadro.corpos(p.level(), l.praca()).stream().filter(c -> br.galetocraft.captura.Apelidos.nome(filho).equals(c.getCustomName())).findFirst().orElseThrow().position());
		foto(ele.add(2.5, 2.2, 2.5), ele.add(0, 0.5, 0), "filhote_na_vila");
		abrirQuadro();
		palco.foto("filhote_carimbado");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		// a mesma entrega outra vez
		final Guardado outro = novo.apply(simples);
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).comCapturado(outro)));
		final BlockPos quadro = palco.noServidor(p -> AcessoQuadro.quadro(p.level(), l.praca()));
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new PedeFilhote.Entregar(quadro, pede.especie(), pede.atributo(), outro.id())));
		palco.esperar(5);
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).achar(outro.id()) != null), "um por pedido: o segundo fica com a pessoa");
		// três dias depois, outro papel
		palco.comando("time add 72000");
		Relogio.acelerar(palco, 60);
		palco.conferir(palco.noServidor(p -> !AcessoQuadro.filhote(p.level(), l.praca()).feito()), "três dias depois, a vila pede outro");
		palco.conferir(palco.noServidor(p -> AcessoQuadro.moram(p.level(), l.praca()).stream().anyMatch(g -> g.id().equals(filho.id()))), "e o que chegou continua lá");
		palco.bando(BANDO);
	}

	/** O botão de cada papel da tela. */
	private double[] papel(int i) {
		final int[] t = Ponteiro.tela(palco);
		return new double[] { (t[0] - 372 - 30) / 2 + 12 + 118 * i + 56, (t[1] - 196) / 2 + 4 + 15 + 108 }; // 30: o papel do filhote, do lado de fora
	}

	private List<String> semCaminho(BlockPos quadro, List<Coisinha> tres) {
		return palco.noServidor(p -> {
			final PovoEntity e = AcessoVilas.deProva(p.level());
			final List<String> ruins = new ArrayList<>();
			final Direction frente = p.level().getBlockState(quadro).getValue(BlockStateProperties.HORIZONTAL_FACING);
			final Map<String, BlockPos> para = new LinkedHashMap<>(Map.of("quadro", quadro.relative(frente)));
			tres.forEach(c -> para.put(c.id(), c.onde().relative(c.frente())));
			para.forEach((nome, onde) -> {
				e.snapTo(Vec3.atBottomCenterOf(l.praca()));
				e.setOnGround(true);
				final var caminho = e.getNavigation().createPath(onde, 0);
				if (caminho == null || !caminho.canReach())
					ruins.add(nome + " em " + onde.toShortString());
			});
			e.discard();
			return ruins;
		});
	}

	/** Quem pediu vai para o lado do que pediu, e conta o que houve a quem chega. */
	private void aoLado() {
		final Set<String> foram = new HashSet<>(), falaram = new HashSet<>();
		final Set<String> pedem = new HashSet<>(coisas().stream().map(Coisinha::id).toList());
		for (int i = 0; i < 40 && foram.size() < pedem.size(); i++) {
			Relogio.acelerar(palco, 60);
			coisas().stream().filter(Coisinha::pessoaAoLado).forEach(c -> foram.add(c.id()));
		}
		palco.log("ao lado do que pediram: " + foram + " de " + pedem);
		palco.conferir(foram.size() >= 2, "quem pediu fica ao lado do que pediu");
		final Coisinha c = coisas().stream().filter(Coisinha::pessoaAoLado).findFirst().orElse(null);
		if (c == null)
			return;
		diante(c, 4);
		for (int i = 0; i < 30 && falaram.isEmpty(); i++) {
			palco.esperar(10);
			palco.fazerNoServidor(p -> p.level().getEntitiesOfClass(PovoEntity.class, p.getBoundingBox().inflate(8), e -> !e.fala().getString().isEmpty()).forEach(e -> falaram.add(e.fala().getString())));
		}
		palco.log("ouvi: " + falaram);
		palco.conferir(!falaram.isEmpty(), "ao lado da coisa, a pessoa conta o que houve");
		palco.foto("quadro_a_pessoa_conta");
	}

	// ---------------------------------------------------------------- o galeto faz

	private void fazer() {
		umPedido("forno", "salambrasa", 20, 1, true);
		umPedido("parede", "castoroco", 50, 2, true);
		umPedido("ponte", "castoroco", 30, 1, false);
		umPedido("pipa", null, 30, 1, false); // vai o primeiro que for leve: o peso é de cada um, então a espécie varia
		umPedido("cisterna", "axococo", 20, 1, true);
		umPedido("sino", null, 20, 1, false);
		// sem ninguém que sirva, a tela diz quem falta
		palco.bando("vagalo:20");
		recomecar();
		pedir(1, "forno");
		mexer("forno", true);
		diante(coisa("forno"), 2.6);
		usar(coisa("forno"));
		palco.conferirIgual("TelaQuadro", palco.tela(), "sem ninguém de Fogo, clicar na coisa mostra o papel");
		palco.esperar(10);
		palco.foto("quadro_falta_alguem");
		palco.conferir(!coisa("forno").feita(), "e nada fica pronto");
		palco.bando(BANDO);
		// quem não pegou o papel só o vê
		recomecar();
		diante(coisa("forno"), 2.6);
		usar(coisa("forno"));
		palco.conferirIgual("TelaQuadro", palco.tela(), "quem não pegou o papel vê o papel");
		palco.conferirIgual(List.of(), anotados(), "e não pega nada sem querer");
	}

	/** Do papel aos Grãos. {@code quem}: a espécie que vai (null = tanto faz). */
	private void umPedido(String qual, String quem, int graos, int nivel, boolean foto) {
		recomecar();
		pedir(nivel, qual);
		if (foto) { // sem o papel, a coisa o mostra, e dali mesmo se pega
			diante(coisa(qual), 2.8);
			usar(coisa(qual));
			palco.esperar(20);
			palco.conferirIgual("TelaQuadro", palco.tela(), qual + ": clicar na coisa mostra o papel dela, mesmo longe do quadro");
			Ponteiro.clicar(palco, papel(0));
			palco.esperar(3);
			palco.fazerNoCliente(mc -> mc.setScreen(null));
		} else
			mexer(qual, true);
		palco.conferirIgual(List.of(qual), anotados(), qual + ": anotado");
		final int antes = papo();
		final Coisinha c = coisa(qual);
		diante(c, 2.8);
		usar(c);
		palco.conferirIgual("nenhuma", palco.tela(), qual + ": clicar na coisa não abre tela nenhuma");
		final boolean saiu = palco.esperarAte(100, () -> palco.noServidor(p -> ColoEMontaria.corpo(p) != null));
		final String foi = palco.noServidor(p -> ColoEMontaria.corpo(p) == null ? "" : ColoEMontaria.corpo(p).especie());
		palco.conferir(saiu && (quem == null || quem.equals(foi)), qual + ": vai quem serve (" + foi + ")");
		final Pedido papel = Pedido.de(Coisa.valueOf(qual.toUpperCase(Locale.ROOT)));
		if (papel.tipo() == Pedido.Tipo.PESO) {
			final int peso = palco.noServidor(p -> ColoEMontaria.corpo(p) == null ? 0 : Peso.de(foi, ColoEMontaria.corpo(p).individuo()));
			palco.conferir(peso >= papel.de() * 10 && peso <= papel.ate() * 10 && peso > 0, qual + ": e quem foi tem o peso pedido (" + peso / 10.0 + " kg)");
		}
		palco.esperar(90);
		if (foto)
			deFora("quadro_faz_" + qual);
		palco.conferir(palco.esperarAte(700, () -> coisa(qual).feita()), qual + ": fica pronto");
		palco.esperar(3);
		palco.conferirIgual(antes + graos, papo(), qual + ": os Grãos entram no Papo");
		palco.conferir(fez(qual) && anotados().isEmpty(), qual + ": sai da lista dela e fica carimbado");
		palco.conferir(coisa(qual).noMundo(), qual + ": a coisa aparece feita");
		final Boolean agradeceu = palco.noServidor(p -> java.util.Optional.ofNullable(AcessoQuadro.agradeceu(p, l.praca(), qual))).orElse(null);
		palco.log(qual + ": " + (agradeceu == null ? "quem pediu não está por perto" : "quem pediu está por perto"));
		palco.conferir(agradeceu == null || agradeceu, qual + ": se está por perto, quem pediu agradece");
		if (foto) {
			palco.esperar(10);
			deFora("quadro_feito_" + qual);
		}
		diante(coisa(qual), 2.8);
		usar(coisa(qual));
		palco.conferirIgual("TelaQuadro", palco.tela(), qual + ": clicar na coisa feita mostra o papel carimbado (mirava " + mirava + ")");
		if (foto) {
			palco.esperar(10);
			palco.foto("quadro_carimbo_" + qual);
		}
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	/** De fora, com a pessoa, o galeto e a coisa à vista. */
	private void deFora(String nome) {
		Olhar.deFora(palco, 62, 18, 4.5);
		palco.foto(nome);
		Olhar.deDentro(palco);
	}

	// ---------------------------------------------------------------- um carinho, no braço

	private void colo() {
		pedir(1, "banco", "berco");
		for (String qual : List.of("banco", "berco")) {
			palco.fazerNoServidor(p -> ColoEMontaria.recolher(p));
			mexer(qual, true);
			final int antes = papo();
			diante(coisa(qual), 2.4);
			usar(coisa(qual));
			palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> ColoEMontaria.noBraco(p))), qual + ": um pequeno vai para o braço");
			palco.esperar(50);
			deFora("quadro_colo_" + qual);
			palco.conferir(palco.esperarAte(200, () -> coisa(qual).feita()), qual + ": bem pertinho, fica pronto");
			palco.esperar(3);
			palco.conferirIgual(antes + 20, papo(), qual + ": os Grãos entram no Papo");
		}
		// quem vai embora no meio não ganha
		recomecar();
		pedir(1, "banco");
		mexer("banco", true);
		diante(coisa("banco"), 2.4);
		usar(coisa("banco"));
		palco.esperar(40);
		diante(Vec3.atBottomCenterOf(l.praca()).add(0, 1.62, 0), Vec3.atBottomCenterOf(l.praca()).add(3, 1.62, 0));
		palco.esperar(160);
		palco.conferir(!coisa("banco").feita(), "longe da coisa, o carinho não conta");
	}

	// ---------------------------------------------------------------- a caixa para outra vila

	private void levar() {
		final Lugar aqui = l, outra = VilaCena.erguer(palco, "sitio", "nilo", 3700, 0);
		VilaCena.naPraca(palco, outra);
		Relogio.acelerar(palco, 60);
		VilaCena.naPraca(palco, aqui);
		final BlockPos la = outra.praca();
		// o largo da outra só responde carregado: o pedido nasce com ela acordada
		palco.comando("forceload add " + la.getX() + " " + la.getZ());
		palco.carregar(la.getX() - 16, la.getZ() - 16, la.getX() + 16, la.getZ() + 16);
		palco.fazerNoServidor(p -> AcessoQuadro.pedir(p.level(), aqui.praca(), la, 1, "encomenda"));
		palco.comando("forceload remove all");
		Relogio.acelerar(palco, 45);
		mexer("encomenda", true);
		final int antes = papo();
		final Coisinha caixa = coisa("encomenda");
		diante(caixa, 2.6);
		usar();
		palco.conferirIgual(List.of("encomenda!"), anotados(), "a caixa vai com ela");
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(caixa.onde()).isAir()), "e sai do largo");
		palco.fazerNoServidor(p -> ColoEMontaria.porAoLado(p, br.galetocraft.captura.EquipeTreinador.de(p).equipe().get(1)));
		palco.conferir(palco.esperarAte(80, () -> palco.noServidor(p -> ColoEMontaria.corpo(p) != null && !ColoEMontaria.corpo(p).levando().isEmpty())), "o galeto que está com ela leva a caixa na cabeça");
		palco.esperar(30);
		deFora("quadro_leva_a_caixa");
		palco.conferirIgual(antes, papo(), "no caminho ainda não ganha");
		VilaCena.naPraca(palco, outra);
		diante(outra.ponto(0, 1.62, 4), outra.ponto(0, 1.62, -4));
		palco.conferir(palco.esperarAte(200, () -> anotados().isEmpty()), "chegando ao largo certo, a caixa é entregue");
		palco.conferirIgual(antes + 50, papo(), "e ela ganha cinquenta Grãos");
		Relogio.acelerar(palco, 45);
		final List<Coisinha> chegou = palco.noServidor(p -> AcessoQuadro.coisas(p.level(), la));
		palco.log("no largo de lá: " + chegou);
		palco.conferir(chegou.stream().anyMatch(c -> c.id().equals("encomenda") && c.feita() && c.noMundo()), "a caixa aberta fica no largo de lá");
		palco.conferir(palco.noServidor(p -> ColoEMontaria.corpo(p) == null || ColoEMontaria.corpo(p).levando().isEmpty()), "e o galeto fica sem ela");
		VilaCena.naPraca(palco, aqui);
	}

	// ---------------------------------------------------------------- o dia seguinte

	private void amanha() {
		pedir(1, "forno", "sino", "pipa");
		final List<String> hoje = coisas().stream().map(Coisinha::id).sorted().toList();
		palco.conferirIgual(List.of("forno", "pipa", "sino"), hoje, "os três de hoje");
		mexer("forno", true);
		palco.comando("time add 24000");
		Relogio.acelerar(palco, 60);
		final List<Coisinha> depois = coisas();
		palco.log("no dia seguinte: " + depois);
		palco.conferirIgual(3L, depois.stream().filter(Coisinha::deHoje).count(), "no dia seguinte, três novos");
		palco.conferir(depois.stream().filter(Coisinha::deHoje).noneMatch(c -> hoje.contains(c.id())), "nenhum repete os da véspera");
		palco.conferir(depois.stream().anyMatch(c -> c.id().equals("forno") && !c.deHoje() && !c.feita() && c.noMundo()), "o que ela guardou continua no largo, por fazer");
		palco.conferirIgual(4, depois.size(), "e o que ninguém pegou sai");
		diante(coisa("forno"), 2.6);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		final BlockPos quadro = palco.noServidor(p -> AcessoQuadro.quadro(p.level(), l.praca()));
		final Direction frente = palco.noServidor(p -> p.level().getBlockState(quadro).getValue(BlockStateProperties.HORIZONTAL_FACING));
		final Vec3 meio = Vec3.atBottomCenterOf(quadro);
		diante(meio.add(Vec3.atLowerCornerOf(frente.getUnitVec3i()).scale(2.4)).add(0, 1.62, 0), meio.add(0, 1.2, 0));
		usar();
		palco.esperar(10);
		palco.foto("quadro_tela_de_ontem");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		final int antes = papo();
		diante(coisa("forno"), 2.8);
		usar(coisa("forno"));
		palco.conferir(palco.esperarAte(800, () -> anotados().isEmpty()), "e dá para fazê-lo no dia seguinte");
		palco.conferirIgual(antes + 20, papo(), "com o mesmo prêmio");
		// longe dela, o que é só dela sai do largo; de volta, volta
		pedir(1, "sino");
		mexer("sino", true);
		palco.comando("time add 24000");
		Relogio.acelerar(palco, 60);
		VilaCena.longe(palco, l);
		VilaCena.naPraca(palco, l);
		palco.conferir(coisas().stream().anyMatch(c -> c.id().equals("sino") && c.noMundo()), "quem volta à vila encontra no largo o que guardou");
	}

	// ---------------------------------------------------------------- a vila de antes, e um bloco no lugar

	private void antiga() {
		final BlockPos quadro = palco.noServidor(p -> AcessoQuadro.quadro(p.level(), l.praca()));
		palco.fazerNoServidor(p -> AcessoQuadro.deAntes(p.level(), l.praca()));
		Relogio.acelerar(palco, 60);
		palco.conferirIgual(quadro, palco.noServidor(p -> AcessoQuadro.quadro(p.level(), l.praca())), "uma vila de antes desta versão ganha o quadro no mesmo lugar");
		palco.conferirIgual(3L, coisas().stream().filter(Coisinha::noMundo).count(), "e os três pedidos");
		// alguém construiu no lugar dele
		palco.fazerNoServidor(p -> {
			AcessoQuadro.deAntes(p.level(), l.praca());
			p.level().setBlockAndUpdate(quadro, Blocks.GOLD_BLOCK.defaultBlockState());
		});
		Relogio.acelerar(palco, 60);
		final BlockPos outro = palco.noServidor(p -> AcessoQuadro.quadro(p.level(), l.praca()));
		palco.conferir(outro != null && !outro.equals(quadro), "com o lugar ocupado, ele fica em outro: " + outro);
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(quadro).is(Blocks.GOLD_BLOCK)), "e não mexe no que a pessoa pôs");
		palco.fazerNoServidor(p -> {
			p.level().removeBlock(quadro, false);
			AcessoQuadro.deAntes(p.level(), l.praca());
		});
		Relogio.acelerar(palco, 60);
		// e no lugar de uma coisa
		final Coisinha c = coisas().getFirst();
		palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(c.onde(), Blocks.GOLD_BLOCK.defaultBlockState()));
		Relogio.acelerar(palco, 60);
		final Coisinha mudou = coisa(c.id());
		palco.conferir(mudou.noMundo() && !mudou.onde().equals(c.onde()), "com um bloco em cima, a coisa vai para outro canto: " + mudou);
		palco.fazerNoServidor(p -> p.level().removeBlock(c.onde(), false));
		// quebrado, ele leva as coisas junto e não volta
		palco.fazerNoServidor(p -> p.level().destroyBlock(AcessoQuadro.quadro(p.level(), l.praca()), false));
		Relogio.acelerar(palco, 60);
		palco.conferirIgual(0, (int) palco.noServidor(p -> (int) BlockPos.betweenClosedStream(l.praca().offset(-20, 0, -20), l.praca().offset(20, 1, 20)).map(b -> p.level().getBlockState(b)).filter(QuadroCena::nosso).count()),
				"quebrado o quadro, não sobra parte dele nem coisa nenhuma");
		palco.fazerNoServidor(p -> AcessoQuadro.deAntes(p.level(), l.praca()));
		Relogio.acelerar(palco, 60);
	}

	private static boolean nosso(BlockState s) {
		final String nome = s.getBlock().getDescriptionId();
		return nome.endsWith("coisa_da_vila") || nome.endsWith("quadro_de_pedidos");
	}

	// ---------------------------------------------------------------- todas as coisas, uma por uma

	/** Cada pedido que existe, feito por um bando de cinco Caipiras. */
	private void todas() {
		final List<String> falham = new ArrayList<>();
		for (Pedido p : palco.noServidor(q -> AcessoQuadro.todos())) {
			final String qual = p.coisa().id();
			if (p.tipo() == Pedido.Tipo.ENCOMENDA)
				continue;
			recomecar();
			pedir(1, qual);
			mexer(qual, true);
			final int antes = papo();
			diante(coisa(qual), 2.6);
			palco.fazerNoServidor(QuadroCena::vazio);
			usar(coisa(qual));
			for (int i = 0; i < 20 && !coisa(qual).feita(); i++)
				Relogio.acelerar(palco, 40);
			final boolean certo = coisa(qual).feita() && papo() == antes + p.paga(1);
			palco.log(qual + ": " + (certo ? "certo" : "NÃO") + ", foi " + palco.noServidor(q -> ColoEMontaria.corpo(q) == null ? ColoEMontaria.noBraco(q) ? "alguém no braço" : "ninguém" : ColoEMontaria.corpo(q).especie()));
			if (!certo) {
				falham.add(qual);
				final Coisinha c = coisa(qual);
				palco.log("  " + c + (c.feita() ? " feita" : " por fazer") + ", Papo " + antes + " -> " + papo() + ", mirava " + mirava + ", anotados " + anotados());
				palco.log("  " + palco.noServidor(q -> AcessoQuadro.andamento(q)));
				palco.foto("quadro_nao_" + qual);
			}
		}
		palco.conferirIgual(List.of(), falham, "os 23 pedidos que se fazem no largo ficam prontos e pagam");
	}

	private static void vazio(ServerPlayer p) {
		final GaloEntity c = ColoEMontaria.corpo(p);
		if (c != null)
			ColoEMontaria.recolher(p);
	}
}
