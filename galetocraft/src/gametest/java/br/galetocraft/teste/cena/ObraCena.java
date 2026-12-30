package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.obra.Encaixar;
import br.galetocraft.client.obra.ObraNoCliente;
import br.galetocraft.client.tela.TelaPrancheta;
import br.galetocraft.client.trabalho.Ajuda;
import br.galetocraft.trabalho.base.AcessoBase;
import br.galetocraft.trabalho.base.Parado;
import br.galetocraft.trabalho.base.PostosDaBase;
import br.galetocraft.trabalho.obra.AcessoObra;
import br.galetocraft.trabalho.obra.Encaixe;
import br.galetocraft.trabalho.obra.Fase;
import br.galetocraft.trabalho.obra.Livro;
import br.galetocraft.trabalho.obra.Material;
import br.galetocraft.trabalho.obra.Medicao;
import br.galetocraft.trabalho.obra.Planta;
import br.galetocraft.trabalho.obra.Plantas;
import br.galetocraft.trabalho.obra.Prancheta;
import br.galetocraft.trabalho.obra.Vistoria;
import br.galetocraft.vila.Vilas;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A Prancheta de Obra, do jeito que se joga: abrir, escolher uma casa, encaixar no terreno, ver a turma levantar bloco por bloco, faltar
 * material e entregar, ir embora e voltar, um morro, desfazer, o companheiro que constrói sem base e as estátuas. GALETO_OBRA=telas,encaixe… só
 * essas partes; GALETO_ESTATUAS=wukoco,vagalo… levanta outras.
 */
public final class ObraCena implements CenaNoJogo {
	private static final BlockPos CASA = new BlockPos(0, -60, 0), PRANCHETA = new BlockPos(5, -60, 3), BAU = new BlockPos(3, -60, 3);
	/** Uma coisa de cada material. */
	private static final Item[] QUAIS = { Items.OAK_LOG, Items.COBBLESTONE, Items.CLAY_BALL, Items.SAND, Items.WHITE_WOOL, Items.COPPER_INGOT, Items.TORCH };
	private static final String SO = System.getenv().getOrDefault("GALETO_OBRA", "");
	private Palco palco;

	private void parte(String nome, Runnable acao) {
		if (!SO.isEmpty() && !List.of(SO.split(",")).contains(nome))
			return;
		palco.log("---- " + nome);
		arrumar();
		acao.run();
	}

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		parte("telas", this::telas);
		parte("encaixe", this::encaixe);
		parte("levantar", this::levantar);
		parte("falta", this::falta);
		parte("volta", this::volta);
		parte("morro", this::morro);
		parte("ajuda", this::ajuda);
		parte("aprender", this::aprender);
		parte("custo", this::custo);
		parte("estatua", this::estatua);
		parte("galeria", this::galeria);
		arrumar();
		palco.comando("setblock 0 -60 0 air");
		palco.comando("setblock 5 -60 3 air");
		palco.comando("setblock 3 -60 3 air");
		palco.fazerNoServidor(p -> {
			p.setAttached(Moradores.TIPO, Map.of());
			Livro.testeEsquecer(p);
		});
		palco.comando("clear @p");
		palco.limpar();
	}

	// ---------------------------------------------------------------- atalhos

	/** O terreno limpo, o poleiro com um Castorocó e um Cabacocó, o baú vazio e a prancheta. */
	private void arrumar() {
		palco.fazerNoCliente(mc -> {
			mc.setScreen(null);
			Encaixar.cancelar();
		});
		palco.comando("clear @p");
		palco.limpar();
		palco.acordar(40);
		palco.comando("gamemode creative @p");
		palco.comando("gamerule advance_time false");
		palco.comando("tp @p 5.5 -60 6.5 180 20");
		for (int[] q : new int[][] { { -40, -40 }, { 0, -40 }, { -40, 0 }, { 0, 0 } }) {
			palco.comando("fill " + q[0] + " -60 " + q[1] + " " + (q[0] + 40) + " -42 " + (q[1] + 40) + " air");
			palco.comando("fill " + q[0] + " -63 " + q[1] + " " + (q[0] + 40) + " -62 " + (q[1] + 40) + " dirt");
			palco.comando("fill " + q[0] + " -61 " + q[1] + " " + (q[0] + 40) + " -61 " + (q[1] + 40) + " grass_block");
		}
		palco.semNinguem();
		palco.bando("castoroco:35", "cabacoco:30", "taturico:12");
		palco.comando("setblock 3 -60 3 chest[facing=south]");
		palco.conferir(palco.noServidor(p -> por(p, PoleiroBlock.POLEIRO, CASA) && por(p, PostosDaBase.PRANCHETA, PRANCHETA) && prancheta(p).ehDe(p)), "o poleiro e a prancheta estão no lugar e são do jogador");
		palco.fazerNoServidor(p -> {
			Livro.testeEsquecer(p);
			p.setAttached(Moradores.TIPO, Map.of());
			p.setPos(3.5, -60, 1.5);
			EquipeTreinador.de(p).todos().stream().filter(g -> !g.especie().equals("taturico")).forEach(g -> Moradores.atender(p, new Moradores.Morar(CASA, g.id(), true)));
			p.setPos(5.5, -60, 6.5);
		});
		palco.esperar(10);
	}

	private static boolean por(ServerPlayer p, Block bloco, BlockPos onde) {
		final ItemStack item = new ItemStack(bloco);
		p.setItemInHand(InteractionHand.MAIN_HAND, item);
		p.gameMode.useItemOn(p, p.level(), item, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(onde.below()).add(0, 0.5, 0), Direction.UP, onde.below(), false));
		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		return p.level().getBlockState(onde).is(bloco);
	}

	private static Prancheta prancheta(ServerPlayer p) {
		return (Prancheta) p.level().getBlockEntity(PRANCHETA);
	}

	private Prancheta.Vista vista() {
		return palco.noServidor(p -> prancheta(p).vista());
	}

	private void olhar(Vec3 olho, Vec3 alvo) {
		final Vec3 d = alvo.subtract(olho);
		palco.comando(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f", olho.x, olho.y - 1.62, olho.z, Math.toDegrees(Math.atan2(-d.x, d.z)),
				-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))));
		palco.esperar(4);
	}

	/** Uma foto da casa inteira, do canto da frente dela, de cima. */
	private void foto(String nome, Encaixe casa) {
		voar();
		final BoundingBox c = casa.caixa();
		final Vec3 frente = casa.frente().getUnitVec3(), lado = new Vec3(-frente.z, 0, frente.x);
		final double longe = Math.max(c.getXSpan(), c.getZSpan()) * 0.9 + 4;
		olhar(casa.meio().add(frente.scale(longe)).add(lado.scale(longe * 0.6)).add(0, c.getYSpan() * 0.8 + 1, 0), casa.meio().add(0, c.getYSpan() * 0.3, 0));
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		palco.foto(nome);
	}

	private void voar() {
		palco.comando("gamemode creative @p");
		palco.fazerNoServidor(p -> {
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
		});
	}

	private void abrir() {
		palco.comando("tp @p 5.5 -60 5.5 180 30");
		palco.esperar(3);
		palco.fazerNoServidor(p -> p.gameMode.useItemOn(p, p.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(PRANCHETA), Direction.SOUTH, PRANCHETA, false)));
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("TelaPrancheta")), "tocar na prancheta abre a tela dela");
		palco.esperar(3);
	}

	/** Espera a casa em 3D aparecer (ela se monta fora da linha do jogo). */
	private void pronta() {
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> mc.screen instanceof TelaPrancheta t && t.testePronta())), "a casa em 3D aparece na tela");
		palco.esperar(3);
	}

	private void tocar(String nome) {
		final double[] onde = palco.noCliente(mc -> mc.screen instanceof TelaPrancheta t ? t.testeToque(nome) : null);
		palco.conferir(onde != null, "há onde tocar: " + nome);
		if (onde != null)
			Ponteiro.clicar(palco, onde);
	}

	private void encher(ItemStack... pilhas) {
		palco.fazerNoServidor(p -> {
			final Container c = (Container) p.level().getBlockEntity(BAU);
			for (int i = 0; i < c.getContainerSize(); i++)
				c.setItem(i, i < pilhas.length ? pilhas[i].copy() : ItemStack.EMPTY);
		});
		palco.conferir(pilhas.length <= 27, "cabe no baú: " + pilhas.length);
	}

	private Map<BlockPos, BlockState> retrato(BoundingBox c, int folga) {
		return palco.noServidor(p -> {
			final Map<BlockPos, BlockState> m = new LinkedHashMap<>();
			for (BlockPos q : BlockPos.betweenClosed(c.minX() - folga, c.minY() - 4, c.minZ() - folga, c.maxX() + folga, c.maxY() + folga, c.maxZ() + folga))
				m.put(q.immutable(), p.level().getBlockState(q));
			return m;
		});
	}

	/** O que mudou de um retrato para o outro. Grama que ficou debaixo de uma casa vira terra, como em qualquer lugar: não conta. */
	private static List<String> mudou(Map<BlockPos, BlockState> antes, Map<BlockPos, BlockState> depois) {
		return antes.entrySet().stream().filter(e -> !depois.get(e.getKey()).equals(e.getValue()) && !(e.getValue().is(Blocks.GRASS_BLOCK) && depois.get(e.getKey()).is(Blocks.DIRT))).map(e -> e.getKey().toShortString() + " " + e.getValue() + " -> " + depois.get(e.getKey())).toList();
	}

	/** O caminho de quem joga: escolhe a casa na tela, aponta para o chão e clica. Devolve a obra que começou, ou null. */
	private Encaixe comecar(String id, String cor, Vec3 olho, Vec3 alvo) {
		abrir();
		palco.fazerNoCliente(mc -> TelaPrancheta.testeEscolher(id, cor));
		pronta();
		tocar("encaixar");
		palco.conferirIgual("nenhuma", palco.tela(), "a tela fecha para encaixar");
		olhar(olho, alvo);
		palco.conferir(palco.esperarAte(60, () -> palco.noCliente(mc -> Encaixar.casa() != null)), "a casa aparece onde se olha");
		palco.conferirIgual(null, palco.noCliente(mc -> Encaixar.problema()), "nada atrapalha a casa ali");
		palco.contexto.getInput().pressMouse(1);
		palco.conferir(palco.esperarAte(40, () -> palco.noCliente(mc -> !Encaixar.encaixando())), "um clique manda construir");
		final Prancheta.Vista v = vista();
		palco.conferir(v != null && v.casa().planta().id().equals(id), "a obra começou: " + (v == null ? null : v.casa().planta().id()));
		return v == null ? null : v.casa();
	}

	/** Deixa o tempo correr até a obra chegar a esta fase (null = até não haver mais obra). Devolve quantos ticks levou, ou -1. */
	private int ate(Fase fase, int limite) {
		for (int i = 0; i < limite; i += 20) {
			final Prancheta.Vista v = vista();
			if (v == null ? fase == null : v.fase() == fase)
				return i;
			Relogio.acelerar(palco, 20);
		}
		return -1;
	}

	/** De quantas obras se veem as estacas. Quem olha confere de 10 em 10 ticks, e só depois que a notícia chega do servidor. */
	private void estacas(int quantas, String oQue) {
		int demorou = 0;
		for (; demorou < 60 && palco.noCliente(mc -> ObraNoCliente.testeEstacas()) != quantas; demorou++)
			palco.esperar(1);
		palco.conferirIgual(quantas, palco.noCliente(mc -> ObraNoCliente.testeEstacas()), oQue + ", em mais " + demorou + " ticks");
	}

	private String como() {
		return palco.noServidor(p -> {
			final Prancheta q = prancheta(p);
			final Prancheta.Vista v = q.vista();
			return (v == null ? "sem obra" : v.fase() + " " + v.prontas() + "/" + v.total() + " falta " + v.falta()) + ", turma " + q.turma() + ", parado " + q.porQueParou();
		});
	}

	private static Vec3 v(double x, double y, double z) {
		return new Vec3(x, y, z);
	}

	// ---------------------------------------------------------------- as telas

	private void telas() {
		for (String lingua : List.of("pt_br", "en_us")) {
			final String antes = palco.lingua(lingua), l = lingua.substring(0, 2) + "_";
			palco.fazerNoServidor(p -> {
				Livro.testeEsquecer(p);
				for (String casa : List.of("praia/rede", "praia/marco", "estepe/marco", "colonia/casario"))
					Livro.aprender(p, new Plantas.Qual(casa, Plantas.folha(casa).variantes().getLast()));
			});
			palco.comando("gamemode survival @p");
			encher(new ItemStack(Items.OAK_LOG, 40), new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.CLAY_BALL, 9));
			abrir();
			for (String casa : List.of("base/abrigo", "praia/rede", "estepe/marco", "colonia/casario")) {
				palco.fazerNoCliente(mc -> TelaPrancheta.testeEscolher(casa, Plantas.folha(casa).variantes().getFirst()));
				pronta();
				palco.esperar(30); // as miniaturas da página
				Ponteiro.mover(palco, 1, 1);
				palco.foto(l + casa.replace('/', '_'));
			}
			final double[] outra = palco.noCliente(mc -> ((TelaPrancheta) mc.screen).testeToque("planta1"));
			Ponteiro.mover(palco, outra);
			palco.foto(l + "desconhecida");
			Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaPrancheta) mc.screen).testeToque("material0")));
			palco.foto(l + "material");
			palco.fazerNoCliente(mc -> mc.setScreen(null));
			palco.comando("gamemode creative @p");
			palco.lingua(antes);
		}
		Ponteiro.telaGrande(palco, () -> {
			abrir();
			palco.fazerNoCliente(mc -> TelaPrancheta.testeEscolher("praia/marco", ""));
			pronta();
			palco.esperar(30);
			palco.foto("grande");
			palco.fazerNoCliente(mc -> mc.setScreen(null));
		});
	}

	// ---------------------------------------------------------------- encaixar

	private void encaixe() {
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_BLOCK)));
		abrir();
		palco.fazerNoCliente(mc -> TelaPrancheta.testeEscolher("base/abrigo", ""));
		pronta();
		tocar("encaixar");
		olhar(v(5.5, -58, 5.5), v(5.5, -60, -9));
		palco.conferir(palco.esperarAte(60, () -> palco.noCliente(mc -> Encaixar.casa() != null)), "a casa aparece onde se olha");
		final Encaixe casa = palco.noCliente(mc -> Encaixar.casa());
		palco.conferirIgual(Direction.SOUTH, casa.frente(), "a frente da casa olha para quem encaixa");
		palco.conferirIgual(-61, casa.canto().getY(), "a camada do chão entra no lugar da grama");
		palco.conferirIgual(null, palco.noCliente(mc -> Encaixar.problema()), "no gramado dá para construir");
		palco.foto("fantasma");
		voar();
		olhar(v(16, -50, 6), v(5.5, -59, -9));
		palco.esperar(3);
		olhar(v(5.5, -58, 5.5), v(5.5, -60, -9));

		// virar: a tecla de lançar e a roda do mouse com Shift
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
		palco.esperar(3);
		palco.conferirIgual(Direction.WEST, palco.noCliente(mc -> Encaixar.casa().frente()), "a tecla de lançar vira a casa um quarto de volta");
		palco.conferirIgual("", palco.noServidor(p -> Palco.galetos(p).stream().filter(g -> g.papel() == br.galetocraft.entidade.Papel.COMPANHIA).map(Object::toString).findAny().orElse("")), "e nenhum galeto é lançado");
		palco.foto("virada");
		final int vaga = palco.noCliente(mc -> mc.player.getInventory().getSelectedSlot());
		palco.contexto.getInput().holdKey(o -> o.keyShift);
		palco.esperar(2);
		palco.contexto.getInput().scroll(-1);
		palco.esperar(3);
		palco.conferirIgual(Direction.SOUTH, palco.noCliente(mc -> Encaixar.casa().frente()), "a roda do mouse com Shift vira de volta");
		palco.conferirIgual(vaga, palco.noCliente(mc -> mc.player.getInventory().getSelectedSlot()), "e não troca o item da mão");
		palco.contexto.getInput().releaseKey(o -> o.keyShift);
		olhar(v(5.5, -58, 5.5), v(5.5, -60, -9)); // quem voa com Shift desce

		// um bloco de alguém no caminho
		palco.comando("setblock 5 -59 -9 stone_bricks");
		palco.esperar(15);
		palco.conferirIgual(Vistoria.Nao.OCUPADO, palco.noCliente(mc -> Encaixar.problema()), "com um bloco no lugar, não dá");
		palco.foto("fantasma_ocupado");
		palco.contexto.getInput().pressMouse(1);
		palco.esperar(8);
		palco.conferir(palco.noCliente(mc -> Encaixar.encaixando()) && vista() == null, "e o clique não começa a obra");
		palco.comando("setblock 5 -59 -9 air");
		palco.comando("fill 3 -61 -11 6 -61 -8 water");
		palco.esperar(15);
		palco.log("com água no chão: " + palco.noCliente(mc -> Encaixar.problema() + " " + Encaixar.alicerce()));
		palco.comando("fill 3 -61 -11 6 -61 -8 grass_block");
		olhar(v(5.5, -58, 5.5), v(5.5, -60, -46));
		palco.esperar(12);
		palco.conferirIgual(Vistoria.Nao.LONGE, palco.noCliente(mc -> Encaixar.problema()), "longe demais da prancheta, também não");
		palco.foto("fantasma_longe");

		// Shift com clique desiste, e nada é posto nem quebrado
		olhar(v(5.5, -58, 5.5), v(5.5, -60, 2.5));
		final Map<BlockPos, BlockState> antes = retrato(new BoundingBox(0, -61, -4, 10, -58, 8), 1);
		palco.contexto.getInput().holdKey(o -> o.keyShift);
		palco.esperar(2);
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(3);
		palco.contexto.getInput().releaseKey(o -> o.keyShift);
		palco.esperar(3);
		palco.conferir(palco.noCliente(mc -> !Encaixar.encaixando()), "Shift com clique desiste");
		palco.conferirIgual(List.of(), mudou(antes, retrato(new BoundingBox(0, -61, -4, 10, -58, 8), 1)), "e nenhum bloco foi posto nem quebrado");

		// o menu do Esc também desiste
		palco.fazerNoCliente(mc -> Encaixar.comecar(PRANCHETA, "base/torre", ""));
		palco.esperar(5);
		palco.contexto.getInput().pressKey(InputConstants.KEY_ESCAPE);
		palco.esperar(3);
		palco.conferir(palco.noCliente(mc -> !Encaixar.encaixando()), "o menu do Esc desiste");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(3);
	}

	// ---------------------------------------------------------------- levantar e desfazer

	private void levantar() {
		final Planta abrigo = Plantas.ler("base/abrigo", "");
		encher(AcessoObra.pagam(abrigo, 1.3, QUAIS));
		final int[] tinha = palco.noServidor(p -> AcessoObra.estoque(p.level(), prancheta(p)));
		palco.comando("gamemode survival @p");
		final Map<BlockPos, BlockState> antes = retrato(new BoundingBox(-4, -61, -18, 15, -48, -4), 0);
		// um pouco de mato no lugar: sai sozinho
		palco.comando("setblock 4 -60 -9 short_grass");
		palco.comando("setblock 6 -60 -10 poppy");
		final Encaixe casa = comecar("base/abrigo", "", v(5.5, -58.4, 5.5), v(5.5, -60, -9));
		if (casa == null)
			return;
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> prancheta(p).turma().size() == 2)), "o Castorocó e o Cabacocó vão para a obra: " + como());
		estacas(1, "as estacas com corda marcam o terreno");
		palco.conferir(palco.esperarAte(700, () -> vista().prontas() > 25), "os blocos vão entrando: " + como());
		palco.conferir(palco.noCliente(mc -> ObraNoCliente.testeSeguir()) > 0, "o dono vê o que vem a seguir");
		voar();
		final Vec3 meio = casa.meio();
		olhar(meio.add(9, 5, 10), meio.add(0, 1.5, 0));
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> ObraNoCliente.testeNoAr()) >= 1), "há bloco voando");
		palco.esperar(3);
		palco.foto("levantando_1");
		palco.esperarAte(100, () -> palco.noCliente(mc -> ObraNoCliente.testeNoAr()) >= 2);
		palco.esperar(2);
		palco.foto("levantando_2");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true); // a mesma obra, limpa e com a turma na frente, para a página do mod
		for (int i = 0; i < 6; i++) {
			final Vec3 ele = palco.noServidor(p -> Palco.galetos(p).stream().filter(g -> g.position().distanceTo(meio) < 9).min(java.util.Comparator.comparingDouble(g -> g.position().distanceTo(meio))).map(g -> g.position()).orElse(meio));
			olhar(ele.add(i % 2 == 0 ? 4.2 : -4.2, 3.1, 4.6), ele.add(0, 0.7, 0));
			palco.esperarAte(120, () -> palco.noCliente(mc -> ObraNoCliente.testeNoAr()) >= 1);
			palco.esperar(3);
			palco.foto("de_perto_" + i);
			palco.esperar(10);
		}
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.esperarAte(600, () -> vista().prontas() > 110);
		olhar(meio.add(-9, 4, 9), meio.add(0, 1.5, 0));
		palco.esperarAte(100, () -> palco.noCliente(mc -> ObraNoCliente.testeNoAr()) >= 1);
		palco.esperar(4);
		palco.foto("levantando_3");
		abrir();
		palco.esperar(25);
		palco.foto("tela_da_obra");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		final int levou = ate(Fase.PRONTA, 8000);
		palco.conferir(levou >= 0, "a casa fica pronta: " + como());
		palco.esperar(10);
		palco.conferirIgual("", palco.noServidor(p -> AcessoObra.errados(p.level(), casa)), "todo bloco está como a planta pede");
		final int[] sobrou = palco.noServidor(p -> AcessoObra.estoque(p.level(), prancheta(p)));
		palco.log("material antes " + Arrays.toString(tinha) + ", depois " + Arrays.toString(sobrou) + ", a casa pede " + Arrays.stream(Material.values()).map(abrigo::custo).toList());
		palco.conferir(Arrays.stream(Material.values()).allMatch(m -> tinha[m.ordinal()] - sobrou[m.ordinal()] >= abrigo.custo(m) - 9 && tinha[m.ordinal()] - sobrou[m.ordinal()] <= abrigo.custo(m) + 40), "gastou o que a casa pede");
		estacas(0, "as estacas somem");
		foto("pronta", casa);
		abrir();
		palco.esperar(25);
		palco.foto("tela_da_pronta");

		// desfazer pede dois toques
		tocar("desfazer");
		palco.conferirIgual(Fase.PRONTA, vista().fase(), "um toque só não desfaz nada");
		palco.foto("tela_certeza");
		tocar("desfazer");
		palco.esperar(5);
		palco.conferir(vista() != null && vista().fase() == Fase.DESFAZER, "o segundo toque manda tirar: " + como());
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		olhar(meio.add(9, 5, 10), meio.add(0, 1.5, 0));
		palco.esperarAte(300, () -> palco.noCliente(mc -> ObraNoCliente.testeNoAr()) >= 1);
		palco.esperar(3);
		palco.foto("desfazendo");
		palco.conferir(ate(null, 8000) >= 0, "a casa sai inteira: " + como());
		palco.esperar(10);
		final Map<BlockPos, BlockState> depois = retrato(new BoundingBox(-4, -61, -18, 15, -48, -4), 0);
		final List<String> mudou = mudou(antes, depois);
		palco.conferir(mudou.isEmpty(), "o terreno fica como era: " + mudou.size() + " " + mudou.stream().limit(6).toList());
		final int[] voltou = palco.noServidor(p -> AcessoObra.estoque(p.level(), prancheta(p)));
		palco.conferir(Arrays.stream(Material.values()).allMatch(m -> Math.abs(voltou[m.ordinal()] - tinha[m.ordinal()]) <= 10), "o material volta para o baú: " + Arrays.toString(voltou));
		foto("desfeita", casa);
	}

	// ---------------------------------------------------------------- faltar material

	private void falta() {
		palco.comando("gamemode survival @p");
		final Planta p1 = Plantas.ler("base/muro", "");
		encher(AcessoObra.pagam(p1, 0.4, QUAIS));
		final Encaixe casa = comecar("base/muro", "", v(5.5, -58.4, 5.5), v(5.5, -60, -7));
		if (casa == null)
			return;
		for (int i = 0; i < 3000 && palco.noServidor(p -> prancheta(p).porQueParou()) != Parado.SEM_MATERIAL; i += 20)
			Relogio.acelerar(palco, 20);
		palco.conferirIgual(Parado.SEM_MATERIAL, palco.noServidor(p -> prancheta(p).porQueParou()), "sem material, a obra espera: " + como());
		final int parou = vista().prontas();
		palco.conferir(parou > 0 && vista().falta().stream().anyMatch(n -> n > 0), "e diz o que falta: " + como());
		abrir();
		palco.esperar(25);
		palco.foto("tela_falta");
		palco.fazerNoServidor(p -> {
			for (ItemStack s : AcessoObra.pagam(p1, 1, QUAIS))
				p.getInventory().add(s);
			p.getInventory().add(new ItemStack(Items.DIAMOND, 5));
		});
		palco.esperar(5);
		palco.foto("tela_entregar");
		tocar("entregar");
		palco.esperar(10);
		palco.conferirIgual(5, palco.noServidor(p -> p.getInventory().countItem(Items.DIAMOND)), "o que não serve fica na mochila");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		int voltas = 0;
		while (ate(Fase.PRONTA, 400) < 0 && voltas++ < 20) { // os nove espaços enchem: entrega de novo
			abrir();
			if (palco.noCliente(mc -> mc.screen instanceof TelaPrancheta t && t.testeToque("entregar") != null))
				tocar("entregar");
			palco.fazerNoCliente(mc -> mc.setScreen(null));
		}
		palco.conferir(vista().fase() == Fase.PRONTA, "entregue o que faltava, ela termina: " + como());
		palco.conferirIgual("", palco.noServidor(p -> AcessoObra.errados(p.level(), casa)), "todo bloco está como a planta pede");
		foto("muro", casa);
	}

	// ---------------------------------------------------------------- ir embora e voltar

	private void volta() {
		palco.comando("gamemode survival @p");
		encher(AcessoObra.pagam(Plantas.ler("base/oficina", ""), 1.3, QUAIS));
		final Encaixe casa = comecar("base/oficina", "", v(5.5, -58.4, 5.5), v(5.5, -60, -10));
		if (casa == null)
			return;
		palco.esperarAte(600, () -> vista().prontas() > 20);
		final int antes = vista().prontas();
		voar();
		palco.comando("tp @p 600 -50 600");
		palco.chegar();
		palco.conferir(palco.esperarComFolga(() -> palco.noServidor(p -> !p.level().isLoaded(PRANCHETA))), "o lugar da obra fecha com o dono longe");
		palco.fazerNoServidor(p -> AcessoBase.passar(p.level(), 20 * 60 * 4));
		palco.comando("tp @p 5.5 -52 8.5 180 30");
		palco.chegar();
		palco.acordar(32);
		palco.esperar(60);
		palco.conferir(vista() != null && vista().prontas() > antes + 60, "quatro minutos longe adiantam a obra: de " + antes + " para " + como());
		final Prancheta.Vista v = vista();
		foto("voltei", casa);
		palco.conferir(ate(Fase.PRONTA, 8000) >= 0, "e ela termina: " + como());
		palco.conferirIgual("", palco.noServidor(p -> AcessoObra.errados(p.level(), casa)), "todo bloco está como a planta pede");
		palco.log("ao voltar havia " + v.prontas() + " de " + v.total());
		// salvar e ler de novo no meio não perde a obra
		palco.conferirIgual(vista(), palco.noServidor(p -> ((Prancheta) AcessoBase.salvarELer(prancheta(p))).vista()), "a obra sobrevive a salvar e abrir o mundo");
	}

	// ---------------------------------------------------------------- um morro, e uma casa de vila

	private void morro() {
		palco.comando("gamemode survival @p");
		// três degraus para o lado, uma árvore e uma poça
		palco.comando("fill -2 -60 -40 3 -60 -4 grass_block");
		palco.comando("fill -8 -60 -40 -3 -59 -4 grass_block");
		palco.comando("fill 9 -61 -40 14 -61 -4 air");
		palco.comando("fill 9 -62 -40 14 -62 -4 grass_block");
		palco.comando("fill 8 -61 -14 9 -61 -12 water");
		palco.comando("place feature oak 6 -60 -14");
		palco.fazerNoServidor(p -> Livro.aprender(p, new Plantas.Qual("serra/tecela", Plantas.folha("serra/tecela").variantes().getFirst())));
		palco.esperar(5);
		final Planta planta = palco.noServidor(p -> Plantas.ler("serra/tecela", Livro.variante(p, "serra/tecela")));
		encher(AcessoObra.pagam(planta, 1.4, QUAIS));
		final Encaixe casa = comecar("serra/tecela", planta.variante(), v(5.5, -56, 5.5), v(5.5, -60, -14));
		if (casa == null)
			return;
		palco.conferir(palco.esperarAte(1600, () -> vista().fase() == Fase.LEVANTAR && vista().prontas() > 10), "limpa o terreno e começa: " + como());
		foto("morro_no_meio", casa);
		palco.conferir(ate(Fase.PRONTA, 30000) >= 0, "a casa de vila fica pronta no morro: " + como());
		palco.esperar(10);
		palco.conferirIgual("", palco.noServidor(p -> AcessoObra.errados(p.level(), casa)), "todo bloco está como a planta pede");
		foto("morro_pronta", casa);
		voar();
		final Vec3 meio = casa.meio();
		olhar(meio.add(-14, 6, -12), meio.add(0, 2, 0));
		palco.foto("morro_pronta_de_tras");
	}

	// ---------------------------------------------------------------- sem base

	private void ajuda() {
		palco.fazerNoServidor(p -> p.setAttached(Moradores.TIPO, Map.of()));
		palco.comando("setblock 0 -60 0 air");
		palco.comando("gamemode survival @p");
		palco.esperar(10);
		encher(AcessoObra.pagam(Plantas.ler("base/ponte", ""), 1.3, QUAIS));
		final Encaixe casa = comecar("base/ponte", "", v(5.5, -58.4, 5.5), v(5.5, -60, -9));
		if (casa == null)
			return;
		palco.conferir(palco.esperarAte(300, () -> vista().prontas() > 6), "sem base, o construtor do Bando sai e constrói: " + como());
		olhar(v(5.5, -57.9, 5.8), v(5.5, -59.4, 3.5));
		palco.esperar(12);
		palco.conferirIgual(null, palco.noCliente(mc -> ((Prancheta) mc.level.getBlockEntity(PRANCHETA)).porQueParou()), "e a placa da prancheta não se queixa de falta de gente");
		palco.foto("companheiro");
		voar();
		olhar(casa.meio().add(8, 4, 8), casa.meio());
		palco.esperarAte(60, () -> palco.noCliente(mc -> ObraNoCliente.testeNoAr()) >= 1);
		palco.esperar(3);
		palco.foto("companheiro_de_longe");
		palco.conferir(ate(Fase.PRONTA, 6000) >= 0, "e termina sozinho: " + como());
		palco.conferirIgual("", palco.noServidor(p -> AcessoObra.errados(p.level(), casa)), "todo bloco está como a planta pede");
		foto("ponte", casa);
	}

	// ---------------------------------------------------------------- aprender uma planta numa vila

	/** De onde se vê uma casa da vila de perto: o pé de quem olha, o que se olha e que casa é. */
	private record Vista(Vec3 olho, Vec3 alvo, String planta) {}

	private List<Vista> casas(VilaCena.Lugar vila) {
		return palco.noServidor(p -> {
			final List<Vista> l = new java.util.ArrayList<>();
			final java.util.Set<String> ja = new java.util.HashSet<>();
			for (BlockPos q : BlockPos.betweenClosed(vila.caixa().minX(), vila.praca().getY() + 2, vila.caixa().minZ(), vila.caixa().maxX(), vila.praca().getY() + 2, vila.caixa().maxZ())) {
				if (p.level().getBlockState(q).isAir() || !p.level().getBlockState(q).isSolidRender())
					continue;
				final Vilas.Peca peca = Vilas.peca(p.level(), q);
				final Plantas.Qual qual = peca == null ? null : Plantas.daPeca(peca.caminho());
				if (qual == null || Livro.tem(p, qual.id()) || ja.contains(qual.id()))
					continue;
				for (Direction d : Direction.Plane.HORIZONTAL) {
					final BlockPos pe = q.relative(d, 3).below();
					final boolean livre = java.util.stream.IntStream.range(1, 4).allMatch(i -> p.level().getBlockState(q.relative(d, i)).isAir() && p.level().getBlockState(q.relative(d, i).below()).isAir());
					if (livre && p.level().canSeeSky(pe) && p.level().getBlockState(pe.below()).isSolidRender()) {
						ja.add(qual.id());
						l.add(new Vista(Vec3.atBottomCenterOf(pe).add(0, 1.62, 0), Vec3.atCenterOf(q), qual.id()));
						break;
					}
				}
			}
			return l;
		});
	}

	private void aprender() {
		palco.bando("castoroco:35", "taturico:12");
		final VilaCena.Lugar vila = VilaCena.erguer(palco, "sitio", "estepe", 3000, 0);
		VilaCena.naPraca(palco, vila);
		final List<Vista> casas = casas(vila);
		palco.log("casas que se veem de perto: " + casas);
		palco.conferir(casas.size() >= 2, "há duas casas diferentes para aprender");
		if (casas.size() < 2)
			return;
		palco.comando("gamemode survival @p");

		// com um construtor no Bando: a tecla Z manda medir
		final Vista um = casas.get(0);
		olhar(um.olho, um.alvo);
		palco.conferir(palco.esperarAte(60, () -> palco.noCliente(mc -> Medicao.mira(mc.player).planta().equals(um.planta))), "o cliente sabe que casa é: " + palco.noCliente(mc -> Medicao.mira(mc.player)));
		palco.esperar(20);
		palco.foto("medir_dica");
		palco.contexto.getInput().pressKey(Ajuda.TECLA);
		palco.esperar(45);
		palco.foto("medir_giz");
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> Livro.tem(p, um.planta))), "medida a casa, a planta entra no livro: " + um.planta);
		palco.esperar(25);
		palco.conferir(palco.noCliente(mc -> Livro.tem(mc.player, um.planta)), "o cliente também sabe");
		palco.foto("medir_planta_nova");

		// sem construtor, a prancheta na mão copia, agachado
		palco.bando("taturico:12");
		final Vista dois = casas.get(1);
		olhar(dois.olho, dois.alvo);
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PostosDaBase.PRANCHETA)));
		palco.conferir(palco.esperarAte(60, () -> palco.noCliente(mc -> Medicao.mira(mc.player).planta().equals(dois.planta))), "com a prancheta na mão, a casa também aparece na mira");
		palco.esperar(20);
		palco.foto("copiar_dica");
		palco.contexto.getInput().holdKey(o -> o.keyShift);
		palco.esperar(3);
		palco.contexto.getInput().pressMouse(1);
		palco.esperar(5);
		palco.foto("copiar_giz");
		palco.contexto.getInput().releaseKey(o -> o.keyShift);
		palco.conferir(palco.noServidor(p -> Livro.tem(p, dois.planta)), "agachar e clicar com a prancheta copia: " + dois.planta);
		palco.conferirIgual(1, palco.noServidor(p -> p.getInventory().countItem(PostosDaBase.PRANCHETA.asItem())), "e a prancheta continua na mão, sem ser posta na parede da casa");
		palco.esperar(20);
		palco.foto("copiar_planta_nova");
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
		palco.conferirIgual(2, palco.noServidor(p -> Livro.quantas(p, "estepe")), "duas plantas da Estepe no livro");
		palco.fazerNoCliente(mc -> mc.setScreen(TelaPrancheta.livro()));
		palco.esperar(3);
		palco.fazerNoCliente(mc -> TelaPrancheta.testeEscolher(um.planta, Livro.variante(mc.player, um.planta)));
		pronta();
		palco.esperar(30);
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		palco.esperar(1);
		palco.foto("livro_de_plantas");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("tp @p 5.5 -60 6.5 180 20");
		palco.chegar();
	}

	// ---------------------------------------------------------------- o custo

	// ---------------------------------------------------------------- as estátuas

	/** Ganhar a planta de uma estátua, vê-la no livro e mandar a turma levantar: três, das mais diferentes. */
	private void estatua() {
		boolean primeira = true;
		for (String quem : System.getenv().getOrDefault("GALETO_ESTATUAS", "libeloco,castoroco,quetzalcoco").split(",")) {
			if (!primeira)
				arrumar();
			final String id = Plantas.estatua(quem);
			final Planta p1 = Plantas.ler(id, "");
			encher(AcessoObra.pagam(p1, 1.05, QUAIS));
			palco.comando("gamemode survival @p");
			palco.conferir(palco.noServidor(p -> !Livro.pode(p, id) && Livro.ganharEstatua(p, quem) && !Livro.ganharEstatua(p, quem)), "a estátua de " + quem + " se ganha uma vez só");
			palco.esperar(30);
			if (primeira)
				Ponteiro.telaGrande(palco, () -> palco.foto("estatua_ganha"));
			palco.conferirIgual(List.of(1, br.galetocraft.dados.DadosGaletocraft.get().adultas().size()), palco.noCliente(mc -> List.of(Livro.quantas(mc.player, Plantas.ESTATUA), Livro.todas(Plantas.ESTATUA))), "uma de todas");
			final Encaixe casa = comecar(id, "", v(5.5, -58.4, 5.5), v(5.5, -60, -9 - p1.fundo() / 2.0));
			if (casa == null)
				continue;
			final int metade = p1.passos().size() / 2;
			palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> prancheta(p).turma().size() == 2)), "a turma vai para a obra: " + como());
			for (int i = 0; i < 800 && vista().prontas() < metade; i++)
				Relogio.acelerar(palco, 20);
			voar();
			final BoundingBox c = casa.caixa();
			olhar(casa.meio().add(c.getXSpan() * 0.7 + 4, 4, c.getZSpan() * 0.6 + 7), casa.meio().add(0, p1.altura() * 0.3, 0));
			palco.esperarAte(200, () -> palco.noCliente(mc -> ObraNoCliente.testeNoAr()) >= 2);
			palco.esperar(3);
			Ponteiro.telaGrande(palco, () -> palco.foto("estatua_subindo_" + quem));
			palco.comando("gamemode survival @p");
			palco.conferir(ate(Fase.PRONTA, 25 * p1.passos().size()) >= 0, "a estátua fica pronta: " + como()); // a turma põe um bloco por vez
			palco.esperar(10);
			palco.conferirIgual("", palco.noServidor(p -> AcessoObra.errados(p.level(), casa)), "todo bloco está como a planta pede");
			Ponteiro.telaGrande(palco, () -> foto("estatua_" + quem, casa));
			primeira = false;
			limparAlto();
		}
	}

	/** O alto do terreno, que a arrumação de sempre não alcança. */
	private void limparAlto() {
		for (int x = -48; x < 48; x += 32)
			for (int z = -32; z < 64; z += 32)
				for (int y = -60; y < -28; y += 16)
					palco.comando("fill " + x + " " + y + " " + z + " " + (x + 31) + " " + (y + 15) + " " + (z + 31) + " air");
	}

	/** Todas no jogo, de quatro em quatro, para ver cada uma como ela fica. */
	private void galeria() {
		final List<String> todas = Plantas.todas().stream().filter(f -> f.deQuem() != null).map(Plantas.Folha::id).toList();
		voar();
		final int via = palco.noCliente(mc -> mc.options.renderDistance().get());
		palco.fazerNoCliente(mc -> mc.options.renderDistance().set(10));
		palco.esperar(100);
		for (int i = 0; i < todas.size(); i += 4) {
			limparAlto();
			final List<Planta> quatro = todas.subList(i, Math.min(i + 4, todas.size())).stream().map(id -> Plantas.ler(id, "")).toList();
			final int largo = quatro.stream().mapToInt(Planta::largura).sum() + 2 * (quatro.size() - 1), alto = quatro.stream().mapToInt(Planta::altura).max().orElseThrow();
			palco.fazerNoServidor(p -> {
				int x = largo / 2; // de frente para elas, a primeira fica à esquerda
				for (Planta q : quatro) {
					x -= q.largura();
					for (int k = q.largura() * q.fundo(); k < q.lugares(); k++)
						if (q.estado(k) != null && !q.estado(k).isAir())
							p.level().setBlock(new BlockPos(x, -61, 0).offset(q.onde(k)), q.estado(k), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
					x -= 2;
				}
			});
			final double longe = Math.max(largo * 0.42, alto * 0.95);
			voar(); // quem encosta no chão voando deixa de voar
			olhar(v(0, -60 + alto * 0.62, -longe), v(0, -60 + alto * 0.5, 6));
			palco.esperar(40);
			palco.fazerNoCliente(mc -> {
				mc.getToastManager().clear();
				mc.gui.getChat().clearMessages(true);
			});
			final int n = i / 4 + 1;
			palco.fazerNoCliente(mc -> mc.options.hideGui = true);
			Ponteiro.telaGrande(palco, () -> palco.foto("galeria_" + n));
			palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		}
		palco.fazerNoCliente(mc -> mc.options.renderDistance().set(via));
		limparAlto();
	}

	private void custo() {
		final String grande = "colonia/casario", cor = Plantas.folha(grande).variantes().getFirst();
		palco.log("montar a maior casa: " + palco.noCliente(mc -> ObraNoCliente.testeCusto(grande, cor)));
		final Planta p = Plantas.ler(grande, cor);
		palco.log("vistoria dela: " + palco.noServidor(q -> AcessoObra.custoDaVistoria(q.level(), PRANCHETA, new Encaixe(p, new BlockPos(-4, -61, -40), Rotation.NONE))) + " ms");
	}
}
