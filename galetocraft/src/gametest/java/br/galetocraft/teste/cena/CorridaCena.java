package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.IntConsumer;

import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.ColoFichas;
import br.galetocraft.client.corrida.CorridaNaTela;
import br.galetocraft.client.corrida.CorridaNaTela.Fase;
import br.galetocraft.client.corrida.Sombra;
import br.galetocraft.client.tela.TelaPista;
import br.galetocraft.corrida.AcessoCorrida;
import br.galetocraft.corrida.Corrida;
import br.galetocraft.corrida.Pista;
import br.galetocraft.corrida.Porteira;
import br.galetocraft.corrida.PorteiraBlock;
import br.galetocraft.corrida.PorteiraMemoria;
import br.galetocraft.corrida.Volta;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.teste.mixin.GuiAcesso;
import br.galetocraft.texto.Textos;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.client.Options;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * A corrida da porteira, no jogo de verdade: montar a pista à mão, correr com as teclas, a sombra do lado, a chegada, a sombra de outra
 * pessoa, as voltas que param no meio, quem pode correr, o chão torto e a pista de outra pessoa.
 * GALETO_CORRIDA=monta,corre,outra,vizinho,para,quem,torta,grandes roda só algumas partes; com GALETO_MUNDO=normal, corre no terreno de verdade
 * (GALETO_BIOMAS=plains, que é o padrão; na savana deste mundo o terreno não deixa a volta fechar).
 */
public final class CorridaCena implements CenaNoJogo, Reabre {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_CORRIDA", "").split(","));
	private static final int CHAO = -60;
	/** O meio da pista das provas. */
	private static final int MX = 0, MZ = 48;
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule minecraft:advance_time false");
		palco.limpar();
		if (palco.noServidor(p -> p.level().getChunkSource().getGenerator().getBiomeSource().possibleBiomes().size() > 1)) {
			for (String b : System.getenv().getOrDefault("GALETO_BIOMAS", "plains").split(","))
				noMundo(b);
		} else {
			VilaCena.desenharLonge(palco, 7);
			parte("monta", this::monta);
			parte("corre", this::corre);
			parte("outra", this::outra);
			parte("vizinho", this::vizinho);
			parte("para", this::para);
			parte("quem", this::quem);
			parte("torta", this::torta);
			parte("grandes", this::grandes);
		}
		arrumar();
		palco.comando("clear @p");
		palco.comando("gamerule minecraft:advance_time true");
		janela(854, 480);
		palco.limpar();
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		arrumar();
		palco.comando("gamemode survival @p");
		palco.comando("time set 2000");
		palco.comando("tp @p 0.5 " + CHAO + " 20.5 0 0");
		palco.chegar();
		acao.run();
	}

	private void arrumar() {
		Olhar.deDentro(palco);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUp);
		palco.fazerNoServidor(p -> {
			ColoEMontaria.recolher(p);
			AcessoCorrida.tirarTodas(p.level());
			p.level().getEntitiesOfClass(ItemEntity.class, new AABB(p.blockPosition()).inflate(80)).forEach(ItemEntity::discard);
		});
		palco.comando("clear @p");
		palco.esperar(4);
	}

	// ---------------------------------------------------------------- o que as partes repetem

	/** Muda o tamanho da janela e espera a tela se arrumar nele: antes disso os botões ainda estão no lugar de antes. */
	private void janela(int largura, int altura) {
		palco.contexto.getInput().resizeWindow(largura, altura);
		palco.esperar(3);
	}

	private void limparTela() {
		palco.fazerNoCliente(mc -> {
			mc.gui.getChat().clearMessages(true);
			mc.getToastManager().clear();
		});
	}

	private void ficar(Vec3 pe, Vec3 olho) {
		palco.fazerNoServidor(p -> {
			p.getAbilities().flying = false;
			p.onUpdateAbilities();
			p.teleportTo(pe.x, pe.y, pe.z);
			p.lookAt(EntityAnchorArgument.Anchor.EYES, olho);
			p.connection.teleport(pe.x, pe.y, pe.z, p.getYRot(), p.getXRot());
		});
		palco.esperar(6);
	}

	private String aviso() {
		return palco.noCliente(mc -> ((GuiAcesso) mc.gui).galetocraft$aviso() == null ? "" : ((GuiAcesso) mc.gui).galetocraft$aviso().getString());
	}

	private void avisou(String esperado, String oQue) {
		final String veio = aviso();
		palco.conferir(veio.equals(esperado), oQue + ": \"" + veio + "\"" + (veio.equals(esperado) ? "" : " (esperado \"" + esperado + "\")"));
		palco.fazerNoCliente(mc -> mc.gui.setOverlayMessage(Component.empty(), false));
	}

	private String texto(String chave, Object... args) {
		return palco.noCliente(mc -> Textos.s(chave, args));
	}

	/** Clica no chão com a porteira na mão, de dois blocos e meio, vindo deste lado. Devolve true se ela entrou. */
	private boolean por(BlockPos onde, int dx, int dz) {
		ficar(Vec3.atBottomCenterOf(onde).add(dx * 2.5, 0, dz * 2.5), Vec3.atBottomCenterOf(onde));
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(5);
		return eDela(onde);
	}

	private boolean eDela(BlockPos onde) {
		return palco.noServidor(p -> p.level().getBlockState(onde).is(PorteiraBlock.PORTEIRA));
	}

	/** Quantas o jogador tem na mochila. */
	private int tenho(String item) {
		return palco.noServidor(p -> p.getInventory().getNonEquipmentItems().stream().filter(i -> i.getItemHolder().is(Identifier.parse(item))).mapToInt(ItemStack::getCount).sum());
	}

	private int numero(BlockPos onde) {
		return palco.noCliente(mc -> mc.level.getBlockEntity(onde) instanceof PorteiraMemoria m ? m.numero() : -1);
	}

	private Pista.Conferida pista(BlockPos onde) {
		return palco.noServidor(p -> Corrida.testePista(p.level(), onde) == null ? null : AcessoCorrida.conferir(Corrida.testePista(p.level(), onde)));
	}

	/** A pista de sempre: n porteiras em roda, para correr no sentido do relógio. */
	private List<BlockPos> roda(int n, double raio) {
		palco.carregar(MX - (int) raio - 8, MZ - (int) raio - 8, MX + (int) raio + 8, MZ + (int) raio + 8);
		final List<BlockPos> l = palco.noServidor(p -> AcessoCorrida.roda(p, MX, MZ, n, raio));
		palco.conferirIgual(n, l.size(), "as porteiras da pista estão no lugar");
		palco.esperar(3);
		return l;
	}

	/** A pé, clica na chapa desta porteira, do lado de dentro da roda. */
	private boolean abrir(BlockPos onde) {
		palco.fazerNoServidor(ColoEMontaria::recolher);
		palco.esperar(3);
		final Vec3 meio = Vec3.atBottomCenterOf(onde), dentro = new Vec3(MX + 0.5, onde.getY(), MZ + 0.5).subtract(meio).multiply(1, 0, 1).normalize();
		ficar(meio.add(dentro.scale(2.2)), meio.add(0, 0.05, 0));
		palco.conferir(palco.esperarAte(40, () -> palco.noCliente(mc -> mc.hitResult instanceof BlockHitResult b && b.getBlockPos().equals(onde))), "a mira está na chapa");
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		final boolean abriu = palco.esperarAte(30, () -> tem("correr") || tem("fila") || palco.tela().equals("TelaPista"));
		palco.conferir(abriu, "um clique na chapa abre o quadro da pista: " + palco.tela());
		palco.esperar(3);
		return abriu;
	}

	private boolean tem(String botao) {
		return palco.noCliente(mc -> mc.screen instanceof TelaPista t && t.testeToque(botao) != null);
	}

	private <T> T quadro(Function<TelaPista, T> f, T sem) {
		return palco.noCliente(mc -> mc.screen instanceof TelaPista t ? f.apply(t) : sem);
	}

	private void botao(String nome) {
		palco.conferir(palco.esperarAte(20, () -> tem(nome)), "o botão " + nome + " está na tela");
		Ponteiro.clicar(palco, palco.noCliente(mc -> mc.screen instanceof TelaPista t && t.testeToque(nome) != null ? t.testeToque(nome) : new double[] { 1, 1 }));
	}

	private Fase fase() {
		return palco.noCliente(mc -> CorridaNaTela.fase());
	}

	private String noServidorEsta() {
		return palco.noServidor(Corrida::testeFase);
	}

	private Vec3 galeto() {
		return palco.noCliente(mc -> mc.player.getRootVehicle().position());
	}

	private Entity sombra() {
		return palco.noCliente(mc -> CorridaNaTela.testeSombra());
	}

	/** Quantos graus para o lado da próxima porteira o piloto olha: não é zero enquanto ele contorna um barranco. */
	private float desvio;

	/** Olha para a próxima porteira. */
	private void mirar() {
		palco.fazerNoCliente(mc -> {
			final BlockPos q = CorridaNaTela.proxima();
			if (q == null)
				return;
			final Vec3 la = Vec3.atBottomCenterOf(q).subtract(mc.player.position());
			mc.player.setYRot(mc.player.getYRot() + Mth.wrapDegrees((float) (Mth.atan2(la.z, la.x) * Mth.RAD_TO_DEG) - 90 + desvio - mc.player.getYRot()));
			mc.player.setXRot(6);
		});
	}

	/** Do clique em "Correr" ao "já", com a tecla da frente apertada desde o começo. Devolve true se a corrida começou. */
	private boolean largar(BlockPos largada) {
		botao("correr");
		palco.log("depois do clique: tela " + palco.tela() + ", " + fase() + ", no servidor " + noServidorEsta() + ", aviso \"" + aviso() + "\"");
		palco.contexto.getInput().holdKey((Options o) -> o.keyUp);
		palco.conferir(palco.esperarAte(40, () -> fase() == Fase.CONTA), "a contagem começa: " + fase() + ", " + noServidorEsta());
		palco.conferir(palco.noServidor(ColoEMontaria::montado) && palco.noCliente(mc -> mc.player.isPassenger()), "a pessoa está montada");
		double saiu = 0;
		for (int i = 0; i < 90 && fase() == Fase.CONTA; i++) {
			mirar();
			palco.esperar(1);
			if (fase() == Fase.CONTA)
				saiu = Math.max(saiu, galeto().distanceTo(Vec3.atBottomCenterOf(largada).add(0, 1 / 16.0, 0)));
		}
		palco.conferir(saiu < 0.3, "na contagem ninguém sai do lugar, nem com a tecla apertada: " + saiu);
		palco.conferirIgual(Fase.VALENDO, fase(), "já!");
		return fase() == Fase.VALENDO;
	}

	/** Corre até o fim com as teclas de verdade, olhando sempre para a próxima. Devolve em quantos tiques. */
	private int correr(int limite, IntConsumer olhando) {
		palco.contexto.getInput().holdKey((Options o) -> o.keyUp);
		int t = 0;
		for (; t < limite && fase() == Fase.VALENDO; t++) {
			mirar();
			palco.esperar(1);
			olhando.accept(t);
		}
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUp);
		return t;
	}

	/** Espera o quadro abrir sozinho depois da chegada. */
	private Corrida.Acabou resultado() {
		palco.conferir(palco.esperarAte(90, () -> tem("correr")), "depois da festa o quadro abre sozinho");
		palco.esperar(3);
		final Corrida.Acabou d = quadro(t -> t.testeAbrir().deu().orElse(null), null);
		palco.conferir(d != null, "com o resultado");
		return d;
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

	/** A câmera solta, sem a interface. */
	private void retrato(Vec3 olho, Vec3 alvo, String nome) {
		palco.comando("gamemode creative @p");
		janela(1600, 900);
		VilaCena.olhar(palco, olho, alvo);
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.esperar(12);
		palco.foto(nome);
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		janela(854, 480);
		palco.comando("gamemode survival @p");
	}

	// ---------------------------------------------------------------- as partes

	/** A mão de quem monta a pista: a ordem, o que não pode, a cor, tirar uma do meio, fechar a fila e o chão que some. */
	private void monta() {
		palco.comando("give @p galetocraft:porteira_de_corrida 16");
		palco.comando("give @p blue_dye 3");
		palco.esperar(4);
		final BlockPos a = new BlockPos(0, CHAO, 30), b = new BlockPos(24, CHAO, 30), c = new BlockPos(24, CHAO, 54), d = new BlockPos(0, CHAO, 54);
		palco.conferir(por(a, 0, -1), "a primeira entra");
		avisou(texto("corrida.posta.largada", 64), "a largada");
		palco.conferirIgual(8, palco.noServidor(p -> p.level().getBlockState(a).getValue(PorteiraBlock.GIRO)), "ela olha para quem a pôs");
		palco.conferirIgual(15, tenho("galetocraft:porteira_de_corrida"), "e gasta uma");
		palco.conferir(!por(a.east(5), 0, -1), "a cinco blocos dela não entra outra");
		avisou(texto("corrida.colada", 8), "colada");
		palco.conferirIgual(15, tenho("galetocraft:porteira_de_corrida"), "sem gastar");
		palco.conferir(por(b, 0, -1), "a segunda");
		avisou(texto("corrida.posta.faltam", 2, 2), "faltam duas");
		palco.conferir(por(c, 1, 0), "a terceira");
		avisou(texto("corrida.posta.falta", 3, 1), "falta uma");
		palco.conferir(por(d, 0, 1), "a quarta");
		avisou(texto("corrida.posta.pronta", 4), "pronta");
		palco.conferir(pista(a).pronta(), "a pista está pronta");
		palco.conferirIgual(List.of(1, 2, 3, 4), List.of(numero(a), numero(b), numero(c), numero(d)), "cada uma mostra o seu número");
		final BlockPos longe = new BlockPos(80, CHAO, 54);
		palco.conferir(!por(longe, 0, -1), "a oitenta blocos da quarta não entra");
		avisou(texto("corrida.longe", 4, 80, 64), "longe");
		final BlockPos outra = new BlockPos(0, CHAO, -40);
		palco.conferir(por(outra, 0, 1), "longe de todas, começa outra pista");
		avisou(texto("corrida.posta.largada", 64), "outra largada");
		palco.conferirIgual(2, palco.noServidor(p -> Corrida.testePistas(p.level().getServer()).size()), "são duas pistas");
		palco.conferirIgual(1, numero(outra), "e ela é a 1 da outra");
		palco.fazerNoServidor(p -> p.gameMode.destroyBlock(outra));
		palco.conferirIgual(1, palco.noServidor(p -> Corrida.testePistas(p.level().getServer()).size()), "tirada a única porteira, a pista some");

		// a cor
		palco.contexto.getInput().pressKey((Options o) -> o.keyHotbarSlots[1]);
		ficar(Vec3.atBottomCenterOf(c).add(2.2, 0, 0), Vec3.atBottomCenterOf(c).add(0, 0.05, 0));
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(5);
		palco.conferirIgual(DyeColor.BLUE, palco.noCliente(mc -> ((PorteiraMemoria) mc.level.getBlockEntity(c)).cor()), "o corante muda o pano");
		palco.conferirIgual(2, tenho("minecraft:blue_dye"), "e gasta um");
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.conferir(palco.esperarAte(20, () -> palco.tela().equals("TelaPista")), "da mesma cor, o clique abre o quadro: " + palco.tela());
		palco.conferirIgual(2, tenho("minecraft:blue_dye"), "sem gastar");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.contexto.getInput().pressKey((Options o) -> o.keyHotbarSlots[0]);

		// tirar uma do meio
		palco.comando("gamemode survival @p");
		palco.fazerNoServidor(p -> p.gameMode.destroyBlock(b));
		palco.esperar(4);
		palco.conferirIgual(1, palco.noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, new AABB(b).inflate(3)).stream().mapToInt(x -> x.getItem().getCount()).sum()), "quebrada, ela volta para a mão");
		palco.conferirIgual(new Pista.Conferida(Pista.Estado.BURACO, 2, 0, 0), pista(a), "falta a 2");
		palco.conferirIgual(3, numero(c), "e as outras não mudam de número");
		if (abrir(c)) {
			palco.conferir(tem("fila") && !tem("correr"), "com um buraco, o botão é o de fechar a fila");
			inglesTambem("corrida_quadro_buraco");
			palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			palco.esperar(3);
		}
		palco.conferir(por(b, 0, -1), "a próxima que se põe");
		palco.conferirIgual(2, numero(b), "é a 2");
		palco.fazerNoServidor(p -> p.gameMode.destroyBlock(b));
		palco.esperar(3);
		if (abrir(d)) {
			botao("fila");
			palco.conferir(palco.esperarAte(20, () -> numero(d) == 3), "fechada a fila, a 4 vira a 3");
			palco.conferirIgual(2, numero(c), "e a 3, a 2");
			palco.conferirIgual(Pista.Estado.POUCAS, quadro(t -> t.testeAbrir().estado(), null), "e o quadro já sabe");
			foto("corrida_quadro_falta");
			palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			palco.esperar(3);
		}
		// o chão some debaixo dela
		palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(c.below(), Blocks.AIR.defaultBlockState()));
		palco.esperar(4);
		palco.conferir(!eDela(c), "sem chão ela cai");
		palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(c.below(), Blocks.GRASS_BLOCK.defaultBlockState()));
		palco.conferirIgual(2, palco.noServidor(p -> Corrida.testePista(p.level(), a).porteiras().size()), "e a pista fica sabendo");
		// posta por comando, ela não é de ninguém até alguém clicar
		palco.comando("setblock 24 " + CHAO + " 30 galetocraft:porteira_de_corrida[rotation=4]");
		palco.esperar(4);
		palco.conferirIgual(0, numero(b), "a de um comando não tem número");
		ficar(Vec3.atBottomCenterOf(b).add(0, 0, -2.2), Vec3.atBottomCenterOf(b).add(0, 0.05, 0));
		palco.contexto.getInput().pressKey((Options o) -> o.keyHotbarSlots[4]);
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.conferir(palco.esperarAte(20, () -> numero(b) > 0), "um clique, e ela entra na pista de quem clicou: " + numero(b));
	}

	/** Quatro voltas: a primeira marca, bater a própria, perder para a sombra e, com ela na frente, vê-la correr. */
	private void corre() {
		palco.bando("taturico:20", "pirococo:20", "cocorak:20");
		palco.fazerNoServidor(p -> Trofeus.testePor(p, List.of()));
		final List<BlockPos> q = roda(6, 20);
		retrato(new Vec3(MX + 30, CHAO + 13, MZ - 30), new Vec3(MX, CHAO + 1, MZ), "corrida_pista");
		retrato(Vec3.atBottomCenterOf(q.getFirst()).add(2.5, 2.2, 9), Vec3.atBottomCenterOf(q.getFirst()).add(0, 3.4, 0), "corrida_largada");
		retrato(Vec3.atBottomCenterOf(q.get(1)).add(-5, 2.6, 6), Vec3.atBottomCenterOf(q.get(1)).add(0, 3, 0), "corrida_arco");
		if (!abrir(q.getFirst()))
			return;
		palco.conferirIgual("pirococo", quadro(t -> t.testeQuem() == null ? "" : t.testeQuem().especie(), ""), "o primeiro dos grandes já está escolhido");
		palco.conferir(quadro(TelaPista::testeSombra, null) == null, "e ainda não há sombra");
		inglesTambem("corrida_quadro_primeira");

		// a primeira volta, devagar na largada
		janela(1600, 900);
		if (!largar(q.getFirst()))
			return;
		palco.conferir(sombra() == null, "a primeira volta não tem sombra");
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUp);
		palco.esperar(3);
		limparTela();
		palco.foto("corrida_ja");
		palco.esperar(27);
		final int t1 = correr(900, t -> {
			if (t == 14 || t == 60)
				palco.foto("corrida_olhos_" + t);
		}) + 30;
		palco.conferirIgual(Fase.FIM, fase(), "a volta acaba");
		palco.esperar(6);
		palco.foto("corrida_chegada");
		final Corrida.Acabou d1 = resultado();
		final Vec3 parou = galeto();
		final double v = ColoFichas.velocidade("pirococo"), certo = palco.noServidor(p -> Pista.comprimento(Corrida.testePista(p.level(), q.getFirst()).porteiras())) / v;
		palco.log(String.format(Locale.ROOT, "volta de %d blocos a %.2f por segundo: a conta diz %.1f s, e deu %.2f (com 1,5 parado)", Math.round(certo * v), v, certo, d1.tempo() / 100.0));
		palco.conferir(Math.abs(d1.tempo() / 5 - t1) <= 5, "o tempo é o dos passos: " + d1.tempo() / 5 + " de " + t1 + " tiques");
		palco.conferir(d1.tempo() / 100.0 - 1.5 > certo * 0.93 && d1.tempo() / 100.0 - 1.5 < certo * 1.35, "e combina com a velocidade da espécie");
		palco.conferir(d1.antes() == 0 && d1.sombra() == 0 && d1.lugar() == 1, "é a primeira marca da pista: " + d1);
		palco.conferir(palco.noServidor(p -> p.blockPosition().closerThan(q.getFirst(), Corrida.PERTO_DA_LARGADA)), "ela pára perto da largada: a " + parou.distanceTo(Vec3.atBottomCenterOf(q.getFirst())));
		palco.conferir(palco.noServidor(p -> Trofeus.de(p).isEmpty()), "sem fita ainda");
		inglesTambem("corrida_quadro_marca");

		// a segunda, sem esperar: bate a própria sombra
		palco.conferirIgual(palco.noServidor(p -> p.getUUID()), quadro(TelaPista::testeSombra, null), "a sombra de agora é a dela mesma");
		if (!largar(q.getFirst()))
			return;
		palco.conferir(sombra() != null, "a sombra corre do lado");
		palco.conferirIgual(1, palco.noServidor(p -> Palco.galetos(p).size()), "mas só na tela: no mundo há um galeto só");
		final double[] maior = new double[1];
		final Map<Integer, Integer> difs = new TreeMap<>(); // porteira -> quanto na frente
		correr(900, t -> {
			if (sombra() != null)
				maior[0] = Math.max(maior[0], palco.noCliente(mc -> CorridaNaTela.testeSombra().position().distanceTo(mc.player.getRootVehicle().position())));
			final Integer x = palco.noCliente(mc -> CorridaNaTela.diferenca());
			if (x != null && difs.put(palco.noCliente(mc -> CorridaNaTela.feitas()), x) == null && difs.size() == 2)
				palco.foto("corrida_ganhando");
		});
		palco.log("a diferença em cada porteira: " + difs + "; a sombra ficou a até " + maior[0] + " blocos");
		palco.conferir(difs.size() >= 5 && difs.values().stream().allMatch(x -> x < 0), "em cada porteira o relógio diz quanto ela está na frente");
		palco.conferir(maior[0] > 4 && maior[0] < 40, "e a sombra faz a volta dela");
		final Corrida.Acabou d2 = resultado();
		palco.conferir(d2.antes() == d1.tempo() && d2.sombra() == d1.tempo() && d2.tempo() < d1.tempo() && d2.venceuASombra() && d2.lugar() == 1, "bateu a própria: " + d2);
		palco.conferirIgual(List.of("corrida"), palco.noServidor(p -> List.copyOf(Trofeus.de(p))), "e ganha a fita");
		palco.conferirIgual(1, palco.noServidor(p -> p.getInventory().countItem(br.galetocraft.registro.ModItens.SELA)), "e a Sela de Corrida");
		palco.comando("clear @p galetocraft:sela"); // com ela, a volta atrasada ainda ganharia
		palco.conferir(palco.esperarAte(40, () -> sombra() == null), "a sombra se desfaz");
		inglesTambem("corrida_quadro_melhor");

		// a terceira, com atraso: a sombra vai na frente
		limparTela();
		if (!largar(q.getFirst()))
			return;
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUp);
		palco.esperar(12);
		correr(900, t -> {
			if (t == 10 || t == 34 || t == 70)
				palco.foto("corrida_sombra_" + t);
			if (t == 90) {
				Olhar.deFora(palco, 28, 9, 6);
				mirar();
				palco.foto("corrida_de_fora");
				Olhar.deDentro(palco);
			}
		});
		final Corrida.Acabou d3 = resultado();
		palco.conferir(!d3.venceuASombra() && d3.lugar() == 0 && d3.tempo() > d2.tempo() && d3.antes() == d2.tempo(), "atrasada, perde: " + d3);
		palco.conferirIgual(d2.tempo(), palco.noServidor(p -> AcessoCorrida.marcas(Corrida.testePista(p.level(), q.getFirst()), "pirococo").getFirst().tempo()), "e a marca continua a melhor");
		foto("corrida_quadro_quase");
		// sem sombra, se quiser
		botao("sem_sombra");
		palco.conferir(quadro(TelaPista::testeSombra, null) == null, "dá para correr sem sombra");
		botao("volta0");
		palco.conferir(quadro(TelaPista::testeSombra, null) != null, "e escolher de novo");
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(2);
	}

	/** A sombra de outra pessoa, que nem está jogando: aparece com o nome dela, e vencê-la dá a outra fita. */
	private void outra() {
		palco.bando("pirococo:20");
		palco.fazerNoServidor(p -> Trofeus.testePor(p, List.of()));
		final List<BlockPos> q = roda(4, 14);
		if (!abrir(q.getFirst()) || !largar(q.getFirst()))
			return;
		correr(900, t -> {});
		resultado();
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(3);
		final int[] tempos = palco.noServidor(p -> {
			final Pista x = Corrida.testePista(p.level(), q.getFirst());
			final Volta minha = AcessoCorrida.marcas(x, "pirococo").getFirst();
			AcessoCorrida.emprestar(x, "pirococo", minha, new UUID(8, 1), "Sarangerel", "Faísca", 120);
			AcessoCorrida.emprestar(x, "pirococo", minha, new UUID(8, 2), "Wanjiru", "Brasa", -250);
			AcessoCorrida.emprestar(x, "pirococo", minha, new UUID(8, 3), "Tupaq", "Pirococó", 480);
			return AcessoCorrida.marcas(x, "pirococo").stream().mapToInt(Volta::tempo).toArray();
		});
		palco.conferirIgual(4, tempos.length, "quatro pessoas na lista: " + Arrays.toString(tempos));
		if (!abrir(q.getFirst()))
			return;
		palco.conferirIgual(palco.noServidor(p -> p.getUUID()), quadro(TelaPista::testeSombra, null), "a sombra que vem escolhida é a da própria pessoa");
		Ponteiro.telaGrande(palco, () -> {
			Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaPista) mc.screen).testeToque("volta2")));
			palco.esperar(3);
			palco.foto("corrida_quadro_lista");
		});
		botao("volta2");
		palco.conferirIgual(new UUID(8, 1), quadro(TelaPista::testeSombra, null), "e dá para escolher a de outra");
		janela(1600, 900);
		if (!largar(q.getFirst()))
			return;
		palco.conferir(palco.noCliente(mc -> CorridaNaTela.testeSombra().getDisplayName().getString()).startsWith("Sarangerel"), "o nome dela vai em cima da sombra");
		correr(900, t -> {
			if (t == 20)
				palco.foto("corrida_outra_sombra");
		});
		janela(854, 480);
		final Corrida.Acabou d = resultado();
		palco.conferir(d.venceuASombra(), "venceu: " + d);
		palco.conferir(palco.noServidor(p -> Trofeus.tem(p, "corrida_outro")), "e ganha a fita de vencer outra pessoa");
		foto("corrida_quadro_venceu");
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
	}

	/** Jogando só: na manhã seguinte alguém das vilas correu na pista, e a sombra dele dá a outra fita. */
	private void vizinho() {
		palco.bando("pirococo:20");
		palco.comando("give @p galetocraft:pena_captura");
		palco.fazerNoServidor(p -> Trofeus.testePor(p, List.of()));
		final List<BlockPos> q = roda(4, 14);
		palco.comando("time add 24000");
		palco.esperar(60);
		palco.conferir(palco.noServidor(p -> Corrida.testePista(p.level(), q.getFirst()).porteiras().size() == 4 && AcessoCorrida.marcas(Corrida.testePista(p.level(), q.getFirst()), "pirococo").isEmpty()),
				"numa pista sem marca ninguém corre");
		if (!abrir(q.getFirst()) || !largar(q.getFirst()))
			return;
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUp);
		palco.esperar(25);
		correr(900, t -> {});
		final int minha = resultado().tempo();
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(90);
		palco.conferirIgual(1, palco.noServidor(p -> AcessoCorrida.marcas(Corrida.testePista(p.level(), q.getFirst()), "pirococo").size()), "no mesmo dia ninguém vem");
		palco.comando("time add 24000");
		palco.conferir(palco.esperarAte(80, () -> palco.noServidor(p -> AcessoCorrida.marcas(Corrida.testePista(p.level(), q.getFirst()), "pirococo").size() == 2)), "na manhã seguinte há duas voltas na lista");
		final Volta dele = palco.noServidor(p -> AcessoCorrida.marcas(Corrida.testePista(p.level(), q.getFirst()), "pirococo").getFirst());
		palco.conferir(dele.tempo() < minha && dele.tempo() > minha * 0.96, dele.nome() + " fez " + dele.tempo() + ", contra " + minha);
		final String recado = palco.noCliente(mc -> br.galetocraft.jogador.Recados.de(mc.player).getFirst().texto().getString());
		palco.conferirIgual(texto("corrida.vizinho", dele.nome(), "Pirococó", Volta.texto(dele.tempo())), recado, "e um recado conta");
		palco.esperar(10);
		janela(1600, 900);
		palco.foto("corrida_vizinho_recado");
		janela(854, 480);
		if (!abrir(q.getFirst()))
			return;
		botao("volta0");
		palco.conferirIgual(dele.quem(), quadro(TelaPista::testeSombra, null), "a sombra dele se escolhe na lista");
		foto("corrida_quadro_vizinho");
		if (!largar(q.getFirst()))
			return;
		palco.conferir(sombra() != null, "ela corre do lado");
		correr(900, t -> {});
		final Corrida.Acabou d = resultado();
		palco.conferir(d.venceuASombra() && palco.noServidor(p -> Trofeus.tem(p, "corrida_outro")), "e vencê-la dá a fita: " + d);
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.comando("time add 24000");
		palco.esperarAte(80, () -> palco.noServidor(p -> AcessoCorrida.marcas(Corrida.testePista(p.level(), q.getFirst()), "pirococo").size() > 2));
		palco.log("no outro dia a lista é " + palco.noServidor(p -> AcessoCorrida.marcas(Corrida.testePista(p.level(), q.getFirst()), "pirococo").stream().map(v -> v.nome() + " " + v.tempo()).toList()));
	}

	private void parou(String motivo, String oQue) {
		palco.conferir(palco.esperarAte(10, () -> fase() == Fase.NADA), oQue + ": a volta acaba");
		avisou(texto("corrida.parou." + motivo), oQue);
		palco.conferirIgual("", noServidorEsta(), oQue + ": nada fica no servidor");
		palco.conferir(sombra() == null, oQue + ": e nenhuma sombra na tela");
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUp);
	}

	/** O que faz uma volta parar no meio: descer, mexerem na pista, ir longe demais, sair antes da hora e a contagem que não acaba. */
	private void para() {
		palco.bando("pirococo:20");
		final List<BlockPos> q = roda(4, 14);
		if (!abrir(q.getFirst()) || !largar(q.getFirst()))
			return;
		correr(20, t -> {});
		palco.contexto.getInput().holdKeyFor((Options o) -> o.keyShift, 3);
		parou("desceu", "descer no meio");

		abrir(q.getFirst());
		largar(q.getFirst());
		correr(20, t -> {});
		palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(q.get(2), Blocks.AIR.defaultBlockState()));
		parou("mudou", "tiraram uma porteira no meio");
		palco.conferir(palco.noServidor(ColoEMontaria::montado), "mas a pessoa continua montada");
		palco.noServidor(p -> AcessoCorrida.por(p, q.get(2), 8));

		if (abrir(q.getFirst()) && largar(q.getFirst())) {
			correr(10, t -> {});
			palco.fazerNoServidor(p -> p.getVehicle().teleportTo(MX, CHAO, MZ + 60));
			parou("longe", "um salto que ninguém dá correndo");
		}

		abrir(q.getFirst());
		botao("correr");
		palco.esperarAte(40, () -> fase() == Fase.CONTA);
		palco.esperar(10);
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Corrida.Valendo()));
		parou("queimou", "um programa que larga antes da hora");

		abrir(q.getFirst());
		botao("correr");
		palco.esperarAte(40, () -> fase() == Fase.CONTA);
		Relogio.acelerar(palco, 260);
		parou("demorou", "a contagem que não chega ao fim");

		// o pedido de quem está longe da largada não vale, mesmo que a tela mandasse
		abrir(q.get(2));
		palco.conferir(!tem("correr"), "longe da largada o botão não responde");
		inglesTambem("corrida_quadro_longe");
		palco.fazerNoCliente(mc -> {
			final TelaPista t = (TelaPista) mc.screen;
			ClientPlayNetworking.send(new Corrida.Correr(t.testeAbrir().pista(), t.testeQuem().id(), Optional.empty()));
		});
		palco.esperar(6);
		palco.conferirIgual("", noServidorEsta(), "e o servidor também não aceita");
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
	}

	/** Só os grandes correm, a pista de outra pessoa também vale para mim, e nela eu não mexo na fila. */
	private void quem() {
		palco.bando("taturico:20", "vagalo:20");
		final List<BlockPos> q = roda(4, 14);
		if (abrir(q.getFirst())) {
			palco.conferir(!tem("correr") && quadro(TelaPista::testeQuem, null) == null, "só com pequenos ninguém corre");
			inglesTambem("corrida_quadro_pequenos");
			palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			palco.esperar(3);
		}
		palco.bando("taturico:20", "cocorion:20", "cabacoco:20");
		if (abrir(q.getFirst())) {
			Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaPista) mc.screen).testeToque("galeto0")));
			palco.conferirIgual("cocorion", quadro(t -> t.testeQuem().especie(), ""), "clicar no pequeno não o escolhe");
			botao("galeto2");
			palco.conferirIgual("cabacoco", quadro(t -> t.testeQuem().especie(), ""), "num grande, sim");
			Ponteiro.telaGrande(palco, () -> {
				Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaPista) mc.screen).testeToque("galeto1")));
				palco.esperar(3);
				palco.foto("corrida_quadro_dica");
			});
			palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			palco.esperar(3);
		}
		// a pista da Wanjiru
		palco.fazerNoServidor(p -> AcessoCorrida.tirarTodas(p.level()));
		palco.esperar(3);
		final List<BlockPos> dela = palco.noServidor(p -> {
			final FakePlayer w = FakePlayer.get(p.level(), new GameProfile(new UUID(5, 5), "Wanjiru"));
			w.setPos(p.position());
			return AcessoCorrida.roda(w, MX, MZ, 4, 14);
		});
		palco.conferirIgual(4, dela.size(), "a Wanjiru montou a dela");
		palco.esperar(3);
		if (abrir(dela.getFirst())) {
			palco.conferirIgual(texto("corrida.pista_de", "Wanjiru"), quadro(t -> t.testeAbrir().titulo().getString(), ""), "o quadro diz de quem é");
			palco.conferir(!quadro(t -> t.testeAbrir().minha(), true) && tem("correr"), "e eu posso correr nela");
			foto("corrida_quadro_dela");
			palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			palco.esperar(3);
		}
		palco.comando("give @p galetocraft:porteira_de_corrida 2");
		palco.contexto.getInput().pressKey((Options o) -> o.keyHotbarSlots[0]); // a primeira parte deixa outro lugar da barra na mão
		palco.esperar(3);
		palco.conferir(por(new BlockPos(MX, CHAO, MZ), 0, -1), "a porteira que eu ponho ali perto");
		palco.conferirIgual(1, numero(new BlockPos(MX, CHAO, MZ)), "começa uma pista minha, sem entrar na dela");
		palco.fazerNoServidor(p -> p.gameMode.destroyBlock(dela.get(1)));
		palco.esperar(3);
		if (abrir(dela.get(2))) {
			palco.conferir(!tem("fila") && !tem("correr"), "na pista de outra pessoa eu não fecho a fila");
			palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			palco.esperar(3);
		}
	}

	/** Num barranco os mastros descem até o chão, e a corrida sobe e desce com o terreno. */
	private void torta() {
		palco.comando("fill -20 " + CHAO + " 40 20 " + CHAO + " 47 stone");
		palco.comando("fill -20 " + CHAO + " 44 20 " + (CHAO + 1) + " 47 stone");
		palco.comando("fill -20 " + CHAO + " 48 20 " + (CHAO + 2) + " 76 grass_block");
		palco.bando("cocorak:20");
		final BlockPos beira = new BlockPos(0, CHAO + 3, 48);
		palco.conferir(palco.noServidor(p -> AcessoCorrida.por(p, beira, 4)), "uma porteira na beira do barranco");
		palco.conferir(palco.noServidor(p -> AcessoCorrida.por(p, new BlockPos(18, CHAO + 3, 60), 0)), "a 2 em cima");
		palco.conferir(palco.noServidor(p -> AcessoCorrida.por(p, new BlockPos(0, CHAO + 3, 72), 4)), "a 3 em cima");
		palco.conferir(palco.noServidor(p -> AcessoCorrida.por(p, new BlockPos(-18, CHAO, 34), 0)), "a 4 embaixo");
		palco.esperar(4);
		retrato(new Vec3(8.5, CHAO + 2.5, 38.5), Vec3.atBottomCenterOf(beira).add(0, 1.5, 0), "corrida_barranco");
		palco.comando("time set 18000");
		palco.esperarAte(40, () -> palco.noServidor(p -> p.level().isDarkOutside()));
		janela(1600, 900);
		ficar(Vec3.atBottomCenterOf(beira).add(-2, 0, 0), Vec3.atBottomCenterOf(beira).add(0, 0.05, 0));
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperarAte(20, () -> tem("correr"));
		if (tem("correr") && largar(beira)) {
			correr(600, t -> {
				if (t == 12 || t == 40 || t == 90)
					palco.foto("corrida_noite_" + t);
			});
			palco.conferirIgual(Fase.FIM, fase(), "sobe e desce o barranco e completa a volta");
			final Corrida.Acabou d = resultado();
			palco.log("a volta do barranco: " + d);
			palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		}
		janela(854, 480);
		palco.fazerNoServidor(ColoEMontaria::recolher);
		palco.fazerNoServidor(p -> AcessoCorrida.tirarTodas(p.level()));
		palco.comando("tp @p 0.5 " + CHAO + " 20.5 0 0");
		palco.comando("fill -20 " + CHAO + " 40 20 " + (CHAO + 2) + " 76 air");
		palco.esperar(6);
	}

	/** Os que têm o corpo mais alto ou mais largo passam por baixo do arco sem o pano na cara de quem monta. */
	private void grandes() {
		final List<BlockPos> q = roda(4, 14);
		janela(1600, 900);
		for (String e : new String[] { "cabacoco", "cocorak", "quetzalcoco", "wukoco", "cocorion" }) {
			palco.bando(e + ":20");
			if (!abrir(q.getFirst()) || !largar(q.getFirst()))
				return;
			final boolean[] ja = new boolean[2];
			correr(900, t -> {
				final double falta = palco.noCliente(mc -> CorridaNaTela.proxima() == null ? 99 : Vec3.atBottomCenterOf(CorridaNaTela.proxima()).distanceTo(mc.player.getRootVehicle().position()));
				if (!ja[0] && t > 20 && falta < 3.4) {
					ja[0] = true;
					palco.foto("corrida_embaixo_" + e);
				} else if (ja[0] && !ja[1] && falta < 9 && falta > 5 && t > 40) {
					ja[1] = true;
					Olhar.deFora(palco, 150, 8, 7);
					palco.foto("corrida_de_frente_" + e);
					Olhar.deDentro(palco);
				}
			});
			palco.conferirIgual(Fase.FIM, fase(), e + " completa a volta");
			final Corrida.Acabou d = resultado();
			palco.log(e + ": " + d.tempo() / 100.0 + " s");
			palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			palco.esperar(3);
		}
		janela(854, 480);
	}

	// ---------------------------------------------------------------- no terreno de verdade

	private void noMundo(String bioma) {
		palco.log("---- no mundo: " + bioma);
		arrumar();
		palco.comando("time set 2000");
		palco.comando("weather clear");
		final BlockPos la = palco.noServidor(p -> {
			final var achou = p.level().findClosestBiome3d(b -> b.is(Identifier.withDefaultNamespace(bioma)), new BlockPos(0, 80, 0), 6400, 32, 64);
			return achou == null ? null : achou.getFirst();
		});
		if (la == null) {
			palco.log("não há " + bioma + " por perto");
			return;
		}
		palco.fazerNoCliente(mc -> mc.options.renderDistance().set(8));
		palco.comando("gamemode creative @p");
		palco.comando("tp @p " + la.getX() + " 160 " + la.getZ());
		palco.acordar(48);
		palco.carregar(la.getX() - 96, la.getZ() - 96, la.getX() + 96, la.getZ() + 96);
		palco.bando("pirococo:30");
		final BlockPos onde = palco.noServidor(p -> AcessoCorrida.melhorLugar(p.level(), la, 6, 30, 64));
		palco.comando("tp @p " + onde.getX() + " 160 " + onde.getZ());
		palco.acordar(48);
		final List<BlockPos> q = palco.noServidor(p -> AcessoCorrida.roda(p, onde.getX(), onde.getZ(), 6, 30));
		palco.conferirIgual(6, q.size(), "seis porteiras no terreno: " + q);
		if (q.size() < 6)
			return;
		final Vec3 meio = Vec3.atBottomCenterOf(q.getFirst());
		palco.esperar(60);
		retrato(new Vec3(onde.getX() + 0.5, meio.y + 22, onde.getZ() - 44), new Vec3(onde.getX() + 0.5, meio.y, onde.getZ()), "corrida_mundo_" + bioma);
		for (int i = 0; i < 6; i += 2)
			retrato(Vec3.atBottomCenterOf(q.get(i)).add(5, 2.8, 7), Vec3.atBottomCenterOf(q.get(i)).add(0, 2.4, 0), "corrida_mundo_" + bioma + "_" + (i + 1));
		palco.comando("gamemode survival @p");
		ficar(palco.noServidor(p -> AcessoCorrida.aoLado(p.level(), q.getFirst())), meio.add(0, 0.05, 0));
		palco.log("a mira está em " + palco.noCliente(mc -> mc.hitResult instanceof BlockHitResult b ? mc.level.getBlockState(b.getBlockPos()) + " " + b.getBlockPos() : "nada"));
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.conferir(palco.esperarAte(20, () -> tem("correr")), "o quadro abre: " + palco.tela());
		if (!tem("correr"))
			return;
		foto("corrida_mundo_" + bioma + "_quadro");
		janela(1600, 900);
		if (!largar(q.getFirst()))
			return;
		final int[] preso = new int[3]; // há quanto tempo bate, até quando contorna, quantas vezes já contornou
		palco.contexto.getInput().holdKey((Options o) -> o.keyJump);
		correr(1800, t -> { // vai aos pulos; num tronco ou num paredão, contorna por um lado e, na vez seguinte, pelo outro, cada vez mais longe
			preso[0] = palco.noCliente(mc -> mc.player.getRootVehicle().horizontalCollision) ? preso[0] + 1 : 0;
			if (desvio != 0 && t >= preso[1])
				desvio = 0;
			else if (desvio == 0 && preso[0] > 12) {
				preso[2]++;
				preso[1] = t + 12 + 8 * preso[2];
				desvio = preso[2] % 2 == 0 ? 80 : -80;
			}
			if (t % 50 == 25)
				palco.foto("corrida_mundo_" + bioma + "_volta_" + t);
		});
		desvio = 0;
		palco.contexto.getInput().releaseKey((Options o) -> o.keyJump);
		palco.log("contornou " + preso[2] + " vezes");
		palco.log("acabou em " + fase() + ", " + aviso());
		palco.conferirIgual(Fase.FIM, fase(), bioma + ": dá para completar a volta no terreno de verdade");
		if (fase() == Fase.FIM)
			palco.log(bioma + ": " + resultado());
		janela(854, 480);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	// ---------------------------------------------------------------- com o mundo fechado no meio

	private static List<BlockPos> asPorteiras;
	private static int aMarca;

	@Override
	public void antesDeFechar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule minecraft:advance_time false");
		palco.limpar();
		palco.bando("pirococo:20");
		palco.comando("tp @p 0.5 " + CHAO + " 20.5 0 0");
		palco.chegar();
		asPorteiras = roda(4, 14);
		if (!abrir(asPorteiras.getFirst()) || !largar(asPorteiras.getFirst()))
			return;
		correr(900, t -> {});
		aMarca = resultado().tempo();
		if (largar(asPorteiras.getFirst()))
			correr(30, t -> {});
		palco.conferirIgual(Fase.VALENDO, fase(), "o mundo fecha no meio de uma volta");
	}

	@Override
	public void depoisDeAbrir(Palco palco) {
		this.palco = palco;
		palco.chegar();
		palco.esperar(20);
		palco.conferirIgual(Fase.NADA, fase(), "a volta do outro dia não continua");
		palco.conferir(palco.noServidor(p -> !p.isPassenger() && Palco.galetos(p).isEmpty()) && sombra() == null, "a pessoa está a pé, sem galeto nem sombra perdidos");
		palco.conferirIgual(List.of(1, 2, 3, 4), asPorteiras.stream().map(this::numero).toList(), "as porteiras sabem os seus números");
		palco.conferirIgual(List.of(aMarca), palco.noServidor(p -> AcessoCorrida.marcas(Corrida.testePista(p.level(), asPorteiras.getFirst()), "pirococo").stream().map(Volta::tempo).toList()), "e a marca está no livro");
		if (abrir(asPorteiras.getFirst()) && largar(asPorteiras.getFirst())) {
			palco.conferir(sombra() instanceof Sombra, "com a sombra dela");
			correr(900, t -> {});
			resultado();
		}
		arrumar();
	}
}
