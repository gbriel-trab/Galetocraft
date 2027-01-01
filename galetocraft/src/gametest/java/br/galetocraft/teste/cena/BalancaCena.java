package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import br.galetocraft.balanca.AcessoRecordes;
import br.galetocraft.balanca.Balanca;
import br.galetocraft.balanca.BalancaBlock;
import br.galetocraft.balanca.BalancaMemoria;
import br.galetocraft.balanca.Pesagem;
import br.galetocraft.balanca.Recordes;
import br.galetocraft.balanca.Recordes.Marca;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.tela.TelaBalanca;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.galo.Individuo;
import br.galetocraft.galo.Peso;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.teste.Ouvido;
import br.galetocraft.vila.AcessoBalanca;
import br.galetocraft.vila.PovoEntity;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.client.Options;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * A balança do largo, no jogo de verdade: subir, o ponteiro, o recorde e quem repara, o livro, trocar de galeto, ir embora no meio, a vez de
 * outra pessoa, os maiores galetos, a que se faz em casa e o largo de antes desta versão.
 * GALETO_BALANCA=largo,pesa,recorde,livro,troca,dois,grandes,casa,antiga roda só algumas partes; GALETO_ESTILO diz de que povo é a vila.
 */
public final class BalancaCena implements CenaNoJogo, Reabre {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_BALANCA", "").split(","));
	private static final String ESTILO = System.getenv().getOrDefault("GALETO_ESTILO", "andes"), TAMANHO = System.getenv().getOrDefault("GALETO_TAMANHO", "vila");
	private static final int PEDACOS = 7;
	private Palco palco;
	private BlockPos praca;
	/** O estrado em que se está mexendo. */
	private BlockPos estrado;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule minecraft:advance_time false");
		palco.limpar();
		VilaCena.desenharLonge(palco, PEDACOS);
		praca = VilaCena.erguer(palco, TAMANHO, ESTILO, 1200, 40).praca();
		parte("largo", this::largo);
		parte("pesa", this::pesa);
		parte("recorde", this::recorde);
		parte("livro", this::livro);
		parte("troca", this::troca);
		parte("dois", this::dois);
		parte("grandes", this::grandes);
		parte("casa", this::casa);
		parte("antiga", this::antiga);
		arrumar();
		palco.comando("clear @p");
		palco.comando("gamerule minecraft:advance_time true");
		palco.limpar();
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		if (preparar())
			acao.run();
	}

	private void arrumar() {
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(3);
		palco.fazerNoServidor(p -> AcessoRecordes.esquecer(p.level()));
	}

	private boolean preparar() {
		arrumar();
		palco.comando("gamemode survival @p");
		palco.comando("time set 2000");
		palco.comando("tp @p " + praca.getX() + " " + (praca.getY() + 1) + " " + praca.getZ());
		palco.chegar();
		final boolean ha = palco.esperarAte(300, () -> palco.noServidor(p -> AcessoBalanca.onde(p.level(), praca)) != null);
		palco.conferir(ha, "a balança está no largo");
		estrado = palco.noServidor(p -> AcessoBalanca.onde(p.level(), praca));
		return ha;
	}

	// ---------------------------------------------------------------- o que as partes repetem

	/** O primeiro desta espécie, sorteando sempre igual, com um peso destes. */
	private static Guardado dePeso(String especie, IntPredicate qual) {
		final Especie e = DadosGaletocraft.get().especie(especie);
		return IntStream.range(0, 100_000).mapToObj(s -> new Guardado(new UUID(especie.hashCode(), s), especie, Individuo.novo(e, RandomSource.create(s * 7919L), 20)))
				.filter(g -> qual.test(Peso.de(e, g.individuo()))).findFirst().orElseThrow();
	}

	private static int peso(Guardado g) {
		return Peso.de(g.especie(), g.individuo());
	}

	private void bando(Guardado... quais) {
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, new EquipeTreinador(List.of(quais), List.of(), true, true)));
		palco.esperarAte(40, () -> palco.noCliente(mc -> EquipeTreinador.de(mc.player).equipe().size() == quais.length));
	}

	private Direction frente() {
		return palco.noServidor(p -> p.level().getBlockState(estrado).getValue(BlocoDoTerreiro.FACING));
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

	/** De frente para ela, a tantos blocos do estrado, olhando para a coluna ou para o estrado. */
	private void perto(double longe, boolean coluna) {
		final Direction f = frente();
		final BlockPos alvo = coluna ? BalancaBlock.coluna(estrado, f) : estrado;
		ficar(Vec3.atBottomCenterOf(alvo).add(f.getStepX() * longe, 0, f.getStepZ() * longe), Vec3.atBottomCenterOf(alvo).add(0, coluna ? 0.6 : 0.2, 0));
	}

	private boolean abrir(boolean pelaColuna) {
		perto(2.2, pelaColuna);
		palco.conferir(palco.esperarAte(60, () -> palco.noCliente(mc -> mc.hitResult instanceof BlockHitResult b && mc.level.getBlockState(b.getBlockPos()).is(BalancaBlock.BALANCA))), "a mira está nela");
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		final boolean abriu = palco.esperarAte(40, () -> tem("livro"));
		palco.conferir(abriu, "um clique " + (pelaColuna ? "na coluna" : "no estrado") + " abre a balança: " + palco.tela());
		palco.esperar(14); // o olhar chega nela
		return abriu;
	}

	private boolean tem(String botao) {
		return palco.noCliente(mc -> mc.screen instanceof TelaBalanca t && t.testeToque(botao) != null);
	}

	private void botao(String nome) {
		palco.conferir(palco.esperarAte(20, () -> tem(nome)), "o botão " + nome + " está na tela");
		Ponteiro.clicar(palco, palco.noCliente(mc -> mc.screen instanceof TelaBalanca t && t.testeToque(nome) != null ? t.testeToque(nome) : new double[] { 1, 1 }));
		palco.esperar(2);
	}

	private <T> T pesagem(Function<Pesagem, T> f, T sem) {
		return palco.noServidor(p -> Balanca.testeEmCima(p.level(), estrado) == null ? sem : f.apply(Balanca.testeEmCima(p.level(), estrado)));
	}

	private String fase() {
		return pesagem(Pesagem::testeFase, "");
	}

	private Balanca.Pesou deu() {
		return palco.noCliente(mc -> mc.screen instanceof TelaBalanca t ? t.testeDeu() : null);
	}

	/** Chama o desta vaga e espera o ponteiro parar. */
	private Balanca.Pesou subir(int vaga) {
		botao("galeto" + vaga);
		palco.conferir(palco.esperarAte(60, () -> fase().equals("PESA")), "ele pula no estrado: " + fase());
		palco.conferir(palco.esperarAte(200, () -> fase().equals("MOSTRA")), "o ponteiro pára: " + fase());
		palco.esperarAte(20, () -> deu() != null);
		final Balanca.Pesou d = deu();
		palco.conferir(d != null, "a tela sabe quanto deu");
		return d;
	}

	private int plateia() {
		return palco.noServidor(p -> p.level().getEntitiesOfClass(GaloEntity.class, new AABB(estrado).inflate(5), g -> g.papel() == Papel.PLATEIA).size());
	}

	private void vazia(String quando) {
		palco.conferir(palco.esperarAte(20, () -> fase().isEmpty()), quando + ": ninguém em cima");
		palco.conferirIgual(0, plateia(), quando + ": e nenhum corpo esquecido");
		palco.conferir(palco.noServidor(p -> p.level().getBlockEntity(estrado) instanceof BalancaMemoria m && m.peso() == 0 && m.quem() == null), quando + ": a balança está livre");
	}

	private void foto(String nome) {
		Ponteiro.telaGrande(palco, () -> {
			palco.contexto.getInput().setCursorPos(2, 2);
			palco.esperar(3);
			palco.foto(nome);
		});
	}

	private void inglesTambem(String nome) {
		foto(nome);
		Ponteiro.emIngles(palco, x -> foto(nome + "_en"));
	}

	private Recordes.Linha linha(String especie) {
		return palco.noServidor(p -> AcessoRecordes.linha(p.level(), especie));
	}

	// ---------------------------------------------------------------- as partes

	/** Ela é da vila: está inteira, virada para o meio, ninguém a leva embora de brincadeira, e dela só cai nada. */
	private void largo() {
		final Direction f = frente();
		for (int i = 0; i < 3; i++) {
			final int parte = i;
			final BlockPos onde = i == 0 ? estrado : BalancaBlock.coluna(estrado, f).above(i - 1);
			palco.conferir(palco.noServidor(p -> {
				final BlockState b = p.level().getBlockState(onde);
				return b.is(BalancaBlock.BALANCA) && b.getValue(BalancaBlock.PARTE) == parte && b.getValue(BlocoDoTerreiro.FACING) == f && BalancaBlock.estrado(onde, b).equals(estrado);
			}), "a parte " + parte + " está no lugar");
		}
		palco.conferir(palco.noServidor(p -> p.level().getBlockEntity(estrado) instanceof BalancaMemoria m && praca.below().equals(m.praca())), "ela sabe de que largo é");
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(estrado).getDestroyProgress(p, p.level(), estrado) < 0.01f), "a da vila é dura de quebrar");
		perto(3.4, true);
		palco.esperar(240); // a faixa com o nome da vila sai da frente
		foto("balanca_largo");
		palco.contexto.getInput().resizeWindow(1600, 900);
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		final Vec3 meio = Vec3.atBottomCenterOf(estrado);
		VilaCena.olhar(palco, meio.add(f.getStepX() * 7 + f.getStepZ() * 3, 3.2, f.getStepZ() * 7 + f.getStepX() * 3), meio.add(0, 0.8, 0));
		palco.esperar(130); // e quem deu bom-dia acaba de falar
		palco.foto("balanca_do_alto");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.contexto.getInput().resizeWindow(854, 480);
	}

	/** Um de peso comum: sobe, o tampo afunda com ele, o ponteiro pára no peso dele e nada entra no livro. */
	private void pesa() {
		final Guardado comum = dePeso("taturico", x -> x == 75), outro = dePeso("castoroco", x -> x == 112);
		bando(comum, outro);
		final Recordes.Linha antes = linha("taturico");
		if (!abrir(false))
			return;
		inglesTambem("balanca_convite");
		botao("galeto0");
		palco.conferir(palco.esperarAte(60, () -> fase().equals("PULA")), "ele pula");
		palco.conferir(palco.esperarAte(60, () -> fase().equals("PESA")), "e chega em cima");
		palco.esperar(8);
		foto("balanca_girando");
		palco.conferir(palco.esperarAte(200, () -> fase().equals("MOSTRA")), "o ponteiro pára");
		palco.conferir(palco.esperarAte(20, () -> deu() != null), "a tela sabe quanto deu");
		final Balanca.Pesou d = deu();
		palco.conferirIgual(75, d.peso(), "o peso é o dele");
		palco.conferir(!d.maior() && !d.menor(), "peso comum não é recorde");
		palco.conferirIgual(antes, linha("taturico"), "e o livro não muda");
		palco.conferirIgual(75, palco.noCliente(mc -> (int) Math.round(((BalancaMemoria) mc.level.getBlockEntity(estrado)).marca(mc.level.getGameTime()))), "o mostrador marca o mesmo");
		final double pe = pesagem(x -> x.testeCorpo().getY(), 0d) - estrado.getY();
		palco.conferir(Math.abs(pe - (BalancaBlock.TAMPO - BalancaBlock.AFUNDA)) < 1e-6, "ele está em cima do tampo, que afundou: " + pe);
		foto("balanca_pesou");
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(5);
		palco.conferirIgual("nenhuma", palco.tela(), "Esc fecha");
		palco.conferir(palco.esperarAte(120, () -> fase().isEmpty()), "e ele desce sozinho pouco depois");
		vazia("depois");
	}

	/** O mais pesado: sino, canto, o quadrinho, gente reparando, e o nome no livro; de novo, não é recorde outra vez. */
	private void recorde() {
		final Guardado pesado = dePeso("taturico", x -> x >= 91), leve = dePeso("taturico", x -> x <= 59);
		bando(pesado, leve);
		if (!abrir(true))
			return;
		Ouvido.SONS.clear();
		botao("galeto0");
		palco.conferir(palco.esperarAte(260, () -> fase().equals("MOSTRA")), "o ponteiro pára");
		palco.esperarAte(20, () -> deu() != null);
		palco.conferir(deu() != null && deu().maior() && !deu().menor() && deu().peso() == peso(pesado), "é o mais pesado do mundo: " + deu());
		palco.esperar(6);
		inglesTambem("balanca_recorde");
		final int estalos = palco.noCliente(mc -> ((BalancaMemoria) mc.level.getBlockEntity(estrado)).testeEstalos());
		palco.conferir(estalos >= 8 && estalos < 30, "o ponteiro estala a cada quilo que passa: " + estalos);
		palco.conferir(Ouvido.SONS.stream().anyMatch(s -> s.nome().contains("bell")), "o sino toca");
		final String nome = palco.noServidor(p -> p.getName().getString());
		final Marca m = linha("taturico").maior().orElseThrow();
		palco.conferirIgual(new Marca(peso(pesado), "Taturico", nome, Optional.of(palco.noServidor(p -> p.getUUID())), Optional.of(pesado.id())), m, "o livro diz quem foi");
		palco.conferir(palco.noServidor(p -> p.level().getBlockEntity(estrado) instanceof BalancaMemoria b && b.quadrinho() != null && b.quadrinho().maior() && b.quadrinho().peso() == peso(pesado)),
				"e o quadrinho dela mostra");
		final int gente = palco.noServidor(p -> p.level().getEntitiesOfClass(PovoEntity.class, new AABB(estrado).inflate(10)).size());
		final String falas = palco.noServidor(p -> String.join(" | ", p.level().getEntitiesOfClass(PovoEntity.class, new AABB(estrado).inflate(12), e -> !e.fala().getString().isEmpty()).stream()
				.map(e -> e.fala().getString()).toList()));
		palco.conferir(gente == 0 || falas.contains("Taturico"), "quem está perto repara (" + gente + "): " + falas);
		palco.esperarAte(120, () -> fase().isEmpty());
		final Balanca.Pesou outra = subir(0);
		palco.conferir(outra != null && !outra.maior() && !outra.menor(), "subir de novo não é recorde outra vez");
		foto("balanca_ainda_dele");
		final Balanca.Pesou menor = subir(1);
		palco.conferir(menor != null && menor.menor() && !menor.maior(), "e o outro é o mais levinho: " + menor);
		palco.esperar(6);
		foto("balanca_recorde_leve");
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.esperarAte(120, () -> fase().isEmpty());
		perto(2.6, true);
		palco.esperar(20);
		foto("balanca_quadrinho");
		vazia("depois dos recordes");
	}

	/** O livro do mundo: todas as espécies, o que é meu em dourado, a sombra das que ainda não vi, e o caminho de volta. */
	private void livro() {
		bando(dePeso("taturico", x -> x >= 91), dePeso("vagalo", x -> x <= 25));
		MapaCena.conhece(palco, "taturico", "vagalo", "castoroco", "frankoco", "quetzalcoco", "libeloco", "axococo", "cocorak");
		if (!abrir(true))
			return;
		subir(0);
		subir(1);
		botao("livro");
		palco.conferir(palco.esperarAte(20, () -> tem("voltar")), "o livro abre");
		// folha por folha, na ordem do Galetário, até a última espécie
		final List<String> todas = new ArrayList<>(), lidas = new ArrayList<>();
		DadosGaletocraft.get().especies().forEach(e -> todas.add(e.id()));
		for (int folha = 1; folha < 9; folha++) {
			final List<String> aqui = todas.stream().filter(e -> tem("quadro_" + e)).toList();
			lidas.addAll(aqui);
			palco.conferir(!aqui.isEmpty() && tem("antes") == folha > 1, "a folha " + folha + " tem " + aqui.size() + " espécies, e só a primeira não volta");
			foto("balanca_livro_" + folha);
			if (folha == 1)
				Ponteiro.emIngles(palco, x -> foto("balanca_livro_en"));
			if (aqui.contains("taturico"))
				Ponteiro.telaGrande(palco, () -> {
					Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaBalanca) mc.screen).testeToque("quadro_taturico")));
					palco.esperar(3);
					palco.foto("balanca_livro_dica");
				});
			if (!tem("depois"))
				break;
			botao("depois");
			palco.esperar(3);
		}
		palco.conferirIgual(todas, lidas, "as setas passam por todas as espécies, uma vez cada uma e na ordem");
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(3);
		palco.conferir(tem("livro"), "Esc no livro volta para a balança");
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(3);
		palco.conferirIgual("nenhuma", palco.tela(), "e outro Esc sai");
		palco.conferirIgual(2L, (long) Stream.of("taturico", "vagalo").filter(e -> Stream.of(linha(e).maior(), linha(e).menor()).anyMatch(m -> m.isPresent() && m.get().quem().isPresent())).count(), "dois recordes de gente");
	}

	/** Chamar outro no meio, andar para longe no meio e tirar o galeto do Bando no meio: nada fica para trás, e o que não chegou a pesar não conta. */
	private void troca() {
		final Guardado pesado = dePeso("taturico", x -> x >= 91), comum = dePeso("castoroco", x -> x == 112);
		bando(pesado, comum);
		final Recordes.Linha antes = linha("taturico");
		if (!abrir(false))
			return;
		botao("galeto0");
		palco.esperarAte(60, () -> fase().equals("PESA"));
		palco.esperar(6);
		final Balanca.Pesou d = subir(1);
		palco.conferir(d != null && d.peso() == 112, "o segundo toma o lugar do primeiro: " + d);
		palco.conferirIgual(1, plateia(), "só um em cima");
		palco.conferirIgual(antes, linha("taturico"), "e o que desceu no meio não foi pesado");
		botao("galeto0");
		palco.esperarAte(60, () -> fase().equals("PESA"));
		palco.fazerNoServidor(p -> p.teleportTo(estrado.getX() + 20, praca.getY() + 1, estrado.getZ()));
		palco.esperar(10);
		vazia("quem se afasta");
		palco.conferirIgual("nenhuma", palco.tela(), "e a tela fecha");
		palco.conferirIgual(antes, linha("taturico"), "sem recorde");
	}

	/** Enquanto é a vez de outra pessoa, a tela diz para esperar; quando ele desce, ela é minha. */
	private void dois() {
		bando(dePeso("castoroco", x -> x == 112));
		final Guardado dela = dePeso("axococo", x -> x == 58);
		palco.fazerNoServidor(p -> {
			final FakePlayer w = FakePlayer.get(p.level(), new GameProfile(new UUID(5, 5), "Wanjiru"));
			w.setPos(Vec3.atBottomCenterOf(estrado.relative(p.level().getBlockState(estrado).getValue(BlocoDoTerreiro.FACING), 2)));
			EquipeTreinador.gravar(w, new EquipeTreinador(List.of(dela), List.of(), true, true));
			Balanca.testePesar(w, estrado, dela.id());
		});
		palco.conferir(!fase().isEmpty(), "a Wanjiru está pesando");
		if (!abrir(true))
			return;
		foto("balanca_espere");
		botao("galeto0");
		palco.esperar(4);
		palco.conferirIgual("axococo", pesagem(x -> x.testeCorpo().especie(), ""), "as vagas não respondem: o dela continua em cima");
		palco.conferir(palco.esperarAte(260, () -> palco.noCliente(mc -> mc.level.getBlockEntity(estrado) instanceof BalancaMemoria m && m.quem() == null)), "e ele desce sozinho");
		palco.esperar(2);
		final Balanca.Pesou d = subir(0);
		palco.conferir(d != null && d.peso() == 112, "e o meu sobe");
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.esperarAte(120, () -> fase().isEmpty());
		vazia("no fim");
	}

	/** Os que não cabem direito: em cima, sem encostar na coluna. */
	private void grandes() {
		final List<String> eles = List.of("cocorak", "quetzalcoco", "glacibala", "orcarrasco", "nidharok");
		bando(eles.stream().map(e -> dePeso(e, x -> Math.abs(x - DadosGaletocraft.get().especie(e).pesoKg() * 10) < 9)).toArray(Guardado[]::new));
		if (!abrir(true))
			return;
		for (int i = 0; i < eles.size(); i++) {
			final Balanca.Pesou d = subir(i);
			final String e = eles.get(i);
			palco.conferir(d != null && d.linha().especie().equals(e), e + " pesou");
			final Direction f = frente();
			final double sobra = palco.noServidor(p -> {
				final AABB corpo = Balanca.testeEmCima(p.level(), estrado).testeCorpo().getBoundingBox();
				final BlockPos c = BalancaBlock.coluna(estrado, f);
				final AABB coluna = p.level().getBlockState(c).getShape(p.level(), c).bounds().move(c);
				return f.getAxis() == Direction.Axis.Z ? Math.max(corpo.minX - coluna.maxX, coluna.minX - corpo.maxX) : Math.max(corpo.minZ - coluna.maxZ, coluna.minZ - corpo.maxZ);
			});
			palco.conferir(sobra > -0.05, e + " não entra na coluna: " + sobra);
			foto("balanca_grande_" + e);
		}
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.esperarAte(120, () -> fase().isEmpty());
	}

	/** A que se faz: pede lugar para a coluna, cai inteira num item só, e pesa igual à da vila. */
	private void casa() {
		palco.comando("tp @p 900.5 -60 40.5 0 0");
		palco.chegar();
		palco.comando("clear @p");
		palco.comando("give @p galetocraft:balanca 2");
		palco.esperar(4);
		final BlockPos onde = new BlockPos(900, -60, 43);
		// olhando para o sul: a frente dela é o norte, e a coluna vai para o oeste
		palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(onde.west(), Blocks.STONE.defaultBlockState()));
		ficar(new Vec3(900.5, -60, 40.5), Vec3.atBottomCenterOf(onde));
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(5);
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(onde).isAir()), "sem lugar para a coluna ela não entra");
		palco.fazerNoServidor(p -> p.level().removeBlock(onde.west(), false));
		palco.esperar(3);
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(5);
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(onde).is(BalancaBlock.BALANCA) && p.level().getBlockState(onde.west()).is(BalancaBlock.BALANCA) && p.level().getBlockState(onde.west().above()).is(
				BalancaBlock.BALANCA)), "com lugar, entra inteira");
		estrado = onde;
		palco.conferir(palco.noServidor(p -> p.level().getBlockEntity(onde) instanceof BalancaMemoria m && m.praca() == null), "e não é de vila nenhuma");
		bando(dePeso("libeloco", x -> x <= 39));
		if (abrir(false)) {
			final Balanca.Pesou d = subir(0);
			palco.conferir(d != null && d.menor(), "vale para o mesmo livro: " + d);
			foto("balanca_em_casa");
			palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		}
		for (BlockPos qual : List.of(onde, onde.west(), onde.west().above())) {
			palco.fazerNoServidor(p -> {
				if (!p.level().getBlockState(onde).is(BalancaBlock.BALANCA))
					BalancaBlock.por(p.level(), onde, Direction.NORTH);
				p.level().getEntitiesOfClass(ItemEntity.class, new AABB(onde).inflate(6)).forEach(ItemEntity::discard);
			});
			palco.esperar(3);
			palco.fazerNoServidor(p -> p.gameMode.destroyBlock(qual));
			palco.esperar(4);
			palco.conferir(palco.noServidor(p -> Stream.of(onde, onde.west(), onde.west().above()).allMatch(b -> p.level().getBlockState(b).isAir())), "quebrada em " + qual.toShortString() + ", some inteira");
			palco.conferirIgual(1, palco.noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, new AABB(onde).inflate(6)).stream().mapToInt(x -> x.getItem().getCount()).sum()), "e larga um item só");
			palco.conferirIgual(0, plateia(), "e ninguém fica no ar");
		}
		palco.fazerNoServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, new AABB(onde).inflate(6)).forEach(ItemEntity::discard));
	}

	/** Uma vila que já existia ganha a sua; e, se alguém tirou a dela, não volta. */
	private void antiga() {
		palco.fazerNoServidor(p -> AcessoBalanca.deAntes(p.level(), praca));
		palco.conferir(palco.esperarAte(120, () -> palco.noServidor(p -> AcessoBalanca.onde(p.level(), praca)) != null), "a vila antiga ganha uma balança");
		final BlockPos onde = palco.noServidor(p -> AcessoBalanca.onde(p.level(), praca));
		palco.conferirIgual(estrado, onde, "no mesmo lugar");
		palco.fazerNoServidor(p -> p.level().destroyBlock(onde, true));
		palco.esperar(60);
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(onde).isAir()), "tirada, não volta");
		palco.conferirIgual(0, palco.noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, new AABB(onde).inflate(4)).size()), "e a da vila não vira item");
		palco.fazerNoServidor(p -> AcessoBalanca.deAntes(p.level(), praca));
		palco.esperarAte(120, () -> palco.noServidor(p -> AcessoBalanca.onde(p.level(), praca)) != null);
	}

	// ---------------------------------------------------------------- com o mundo fechado no meio

	private static BlockPos aPraca, oEstrado;
	private static Recordes.Linha oLivro;

	@Override
	public void antesDeFechar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule minecraft:advance_time false");
		palco.limpar();
		praca = VilaCena.erguer(palco, TAMANHO, ESTILO, 1200, 40).praca();
		if (!preparar())
			return;
		bando(dePeso("taturico", x -> x >= 91), dePeso("taturico", x -> x <= 59));
		if (abrir(false)) {
			subir(0);
			botao("galeto1");
			palco.conferir(palco.esperarAte(60, () -> fase().equals("PESA")), "um deles está em cima quando o mundo fecha");
		}
		aPraca = praca;
		oEstrado = estrado;
		oLivro = linha("taturico");
		palco.conferir(oLivro.maior().orElseThrow().quem().isPresent(), "com um recorde no livro");
	}

	@Override
	public void depoisDeAbrir(Palco palco) {
		this.palco = palco;
		praca = aPraca;
		estrado = oEstrado;
		palco.chegar();
		palco.esperar(40);
		palco.conferirIgual(oLivro, linha("taturico"), "o livro é o mesmo");
		palco.conferir(palco.noServidor(p -> p.level().getBlockEntity(estrado) instanceof BalancaMemoria m && m.quadrinho() != null && praca.below().equals(m.praca())), "e o quadrinho também");
		vazia("ao reabrir");
		if (abrir(true)) {
			final Balanca.Pesou d = subir(1);
			palco.conferir(d != null && d.menor(), "e ela continua pesando: " + d);
		}
		arrumar();
	}
}
