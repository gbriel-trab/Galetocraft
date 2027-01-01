package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.rasgado.PapelNoMapa;
import br.galetocraft.client.rasgado.XisNaTela;
import br.galetocraft.client.tela.TelaAchado;
import br.galetocraft.client.tela.TelaBase;
import br.galetocraft.client.tela.TelaMapa;
import br.galetocraft.client.tela.TelaMesa;
import br.galetocraft.client.trabalho.Ajuda;
import br.galetocraft.mundo.Dia;
import br.galetocraft.rasgado.Achados;
import br.galetocraft.rasgado.AcessoRasgado;
import br.galetocraft.rasgado.BauBlock;
import br.galetocraft.rasgado.Mesa;
import br.galetocraft.rasgado.Rascunho;
import br.galetocraft.rasgado.Rasgado;
import br.galetocraft.rasgado.RasgadoRegras;
import br.galetocraft.registro.EnfeiteMemoria;
import br.galetocraft.registro.EnfeitesDoMapa;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.teste.Ouvido;
import br.galetocraft.teste.mixin.GuiAcesso;
import br.galetocraft.texto.Textos;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.client.Options;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * O mapa rasgado, no jogo de verdade: usar os pedaços, arrumar a mesa com o mouse e com o teclado, escorregar o papel por cima do mapa, achar
 * o X no chão, cavar, abrir o baú e mexer nos oito enfeites. GALETO_RASGADO=usa,mesa,teclado,mapa,cova,alheio,galeto,fontes,enfeites roda só
 * algumas partes; com GALETO_MUNDO=normal, um mapa inteiro num chão de verdade (GALETO_BIOMAS=plains,taiga).
 */
public final class MapaRasgadoCena implements CenaNoJogo, Reabre {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_RASGADO", "").split(","));
	private static final int CHAO = -60;
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule minecraft:advance_time false");
		palco.limpar();
		if (palco.noServidor(p -> p.level().getChunkSource().getGenerator().getBiomeSource().possibleBiomes().size() > 1)) {
			for (String b : System.getenv().getOrDefault("GALETO_BIOMAS", "taiga").split(","))
				noMundo(b);
		} else {
			VilaCena.desenharLonge(palco, 8);
			parte("usa", this::usa);
			parte("mesa", this::mesa);
			parte("teclado", this::teclado);
			parte("mapa", this::mapa);
			parte("cova", this::cova);
			parte("alheio", this::alheio);
			parte("galeto", this::galeto);
			parte("fontes", this::fontes);
			parte("enfeites", this::enfeites);
		}
		arrumar();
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
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoServidor(p -> {
			Rasgado.testeEsquecer(p);
			p.level().getEntitiesOfClass(ItemEntity.class, new AABB(p.blockPosition()).inflate(80)).forEach(ItemEntity::discard);
		});
		palco.comando("clear @p");
		palco.esperar(4);
	}

	// ---------------------------------------------------------------- o que as partes repetem

	private void janela(int largura, int altura) {
		palco.contexto.getInput().resizeWindow(largura, altura);
		palco.esperar(3);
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

	private void usar() {
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(4);
	}

	private String aviso() {
		return palco.noCliente(mc -> ((GuiAcesso) mc.gui).galetocraft$aviso() == null ? "" : ((GuiAcesso) mc.gui).galetocraft$aviso().getString());
	}

	private String texto(String chave, Object... args) {
		return palco.noCliente(mc -> Textos.s(chave, args));
	}

	private void avisou(String chave, Object... args) {
		palco.conferirIgual(texto(chave, args), aviso(), "o aviso em cima da barra");
		palco.fazerNoCliente(mc -> mc.gui.setOverlayMessage(Component.empty(), false));
	}

	private int tenho(String item) {
		return palco.noServidor(p -> p.getInventory().getNonEquipmentItems().stream().filter(i -> i.getItemHolder().is(Identifier.parse(item))).mapToInt(ItemStack::getCount).sum());
	}

	private int pedacos() {
		return tenho("galetocraft:pedaco_de_mapa");
	}

	private Mesa noServidor() {
		return palco.noServidor(Rasgado::mesa);
	}

	private <T> T naMesa(Function<TelaMesa, T> f, T sem) {
		return palco.noCliente(mc -> mc.screen instanceof TelaMesa t ? f.apply(t) : sem);
	}

	private Mesa mesaNaTela() {
		return naMesa(TelaMesa::testeMesa, Mesa.VAZIA);
	}

	private double[] lugar(int qual) {
		return naMesa(t -> t.testeLugar(qual), new double[] { 1, 1 });
	}

	private boolean tem(String toque) {
		return palco.noCliente(mc -> mc.screen instanceof TelaBase t && t.testeToque(toque) != null);
	}

	private void botao(String nome) {
		palco.conferir(palco.esperarAte(30, () -> tem(nome)), "o botão " + nome + " está na tela (" + palco.tela() + ")");
		Ponteiro.clicar(palco, palco.noCliente(mc -> mc.screen instanceof TelaBase t && t.testeToque(nome) != null ? t.testeToque(nome) : new double[] { 1, 1 }));
	}

	private void arrastar(double[] de, double[] ate) {
		Ponteiro.mover(palco, de);
		palco.contexto.getInput().holdMouse(0);
		palco.esperar(1);
		for (int i = 1; i <= 4; i++)
			Ponteiro.mover(palco, de[0] + (ate[0] - de[0]) * i / 4, de[1] + (ate[1] - de[1]) * i / 4);
		palco.contexto.getInput().releaseMouse(0);
		palco.esperar(3);
	}

	private void foto(String nome) {
		Ponteiro.telaGrande(palco, () -> {
			palco.contexto.getInput().setCursorPos(2, 2);
			palco.esperar(8);
			palco.foto(nome);
		});
	}

	private void inglesTambem(String nome) {
		foto(nome);
		Ponteiro.emIngles(palco, x -> foto(nome + "_en"));
	}

	private void limparTela() {
		palco.fazerNoCliente(mc -> {
			mc.gui.getChat().clearMessages(true);
			mc.getToastManager().clear();
		});
	}

	/** A câmera solta, sem a interface. */
	private void retrato(Vec3 olho, Vec3 alvo, String nome) {
		palco.comando("gamemode creative @p");
		janela(1600, 900);
		VilaCena.olhar(palco, olho, alvo);
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.esperar(8);
		palco.foto(nome);
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		janela(854, 480);
		palco.comando("gamemode survival @p");
	}

	private Rascunho deVerdade(long sorte) {
		return palco.noServidor(p -> AcessoRasgado.deVerdade(p.level(), 2026, new BlockPos(500, 70, -900), List.of(), sorte));
	}

	/** Um papel de desenho bonito, com o canto e a origem em lugares conhecidos deste mundo plano. */
	private Rascunho papel(BlockPos canto, int tesouro) {
		return AcessoRasgado.em(deVerdade(9), canto, canto.offset(64 + 330, 0, 64 - 40), tesouro);
	}

	// ---------------------------------------------------------------- as partes

	/** Usar o item: o primeiro escolhe o lugar, os outros vêm para a mesa, o quinto espera; no Nether o papel não diz nada. */
	private void usa() {
		palco.comando("give @p galetocraft:pedaco_de_mapa 6");
		ficar(new Vec3(0.5, CHAO, 20.5), new Vec3(0.5, CHAO + 4, 40));
		final BlockPos daqui = palco.noServidor(p -> p.blockPosition());
		usar();
		palco.conferir(palco.esperarAte(900, () -> palco.tela().equals("TelaMesa")), "o primeiro pedaço abre a mesa: " + palco.tela());
		palco.conferirIgual(5, pedacos(), "gastou um");
		palco.conferirIgual(1, noServidor().quantos(), "há um na mesa");
		final BlockPos xis = palco.noServidor(AcessoRasgado::xis);
		final double longe = Math.hypot(xis.getX() - daqui.getX(), xis.getZ() - daqui.getZ());
		palco.conferir(longe >= 200 && longe <= 600, "o X está a " + (int) longe + " blocos");
		palco.conferir(palco.noServidor(p -> Rasgado.rascunho(p).liso()), "num mundo plano não há o que reconhecer");
		palco.esperar(30);
		foto("rasgado_1_primeiro");
		for (int i = 2; i <= 4; i++) {
			fechar();
			usar();
			palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("TelaMesa")), "o pedaço " + i + " abre a mesa");
			final int n = i;
			palco.conferir(palco.esperarAte(20, () -> mesaNaTela().quantos() == n) && noServidor().quantos() == n, "são " + i);
		}
		palco.conferirIgual(2, pedacos(), "sobram dois");
		fechar();
		usar();
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("TelaMesa")), "o quinto só abre a mesa");
		palco.conferirIgual(2, pedacos(), "sem gastar nada");
		fechar();
		avisou("rasgado.ja_inteiro");
		// jogar fora pede dois cliques
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaMesa(-1)));
		botao("largar");
		palco.conferir(palco.tela().equals("TelaMesa") && noServidor().quantos() == 4, "um clique só não joga o mapa fora");
		botao("largar");
		palco.conferir(palco.esperarAte(20, () -> noServidor().quantos() == 0) && !palco.tela().equals("TelaMesa"), "dois jogam, e a mesa fecha");
		palco.comando("execute in minecraft:the_nether run fill -2 99 -2 2 99 2 glass");
		palco.comando("execute in minecraft:the_nether run fill -2 100 -2 2 103 2 air");
		palco.comando("execute in minecraft:the_nether run tp @p 0.5 100 0.5 0 -20");
		palco.chegar();
		palco.esperar(10);
		usar();
		avisou("rasgado.so_la_em_cima");
		palco.conferirIgual(2, pedacos(), "e o papel volta para a mochila");
		palco.comando("execute in minecraft:overworld run tp @p 0.5 " + CHAO + " 20.5 0 0");
		palco.chegar();
	}

	private void fechar() {
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(3);
	}

	/** Os quatro com o mouse: arrastar, trocar de lugar, girar para os dois lados, largar fora. */
	private void mesa() {
		final Rascunho r = papel(new BlockPos(16, 0, 32), 3);
		palco.fazerNoServidor(p -> Rasgado.testePor(p, r, AcessoRasgado.soltos(r, 4)));
		palco.esperar(4);
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaMesa(-1)));
		palco.esperar(4);
		inglesTambem("rasgado_2_soltos");
		final Mesa antes = noServidor();
		arrastar(lugar(antes.lugar(0)), new double[] { 3, 3 });
		palco.conferirIgual(antes, noServidor(), "largado fora da mesa, volta para onde estava");
		arrastar(lugar(antes.lugar(0)), lugar(antes.lugar(1)));
		palco.conferir(noServidor().lugar(0) == antes.lugar(1) && noServidor().lugar(1) == antes.lugar(0), "em cima de outro, os dois trocam de lugar");
		final int giro = noServidor().giro(2);
		Ponteiro.clicar(palco, lugar(noServidor().lugar(2)));
		palco.conferirIgual((giro + 1) % 4, noServidor().giro(2), "um clique gira para a direita");
		Ponteiro.mover(palco, lugar(noServidor().lugar(2)));
		palco.contexto.getInput().pressMouse(1);
		palco.esperar(3);
		palco.conferirIgual(giro, noServidor().giro(2), "o outro botão gira para a esquerda");
		for (int p = 0; p < 4; p++) {
			arrastar(lugar(noServidor().lugar(p)), lugar(Mesa.MOLDURA + p));
			for (int i = 0; i < 4 && !noServidor().certo(p); i++)
				Ponteiro.clicar(palco, lugar(Mesa.MOLDURA + p));
			palco.conferir(noServidor().certo(p), "o pedaço " + p + " está no lugar");
			if (p == 1) {
				palco.esperar(12);
				foto("rasgado_3_metade");
			}
		}
		palco.conferir(noServidor().fechada() && palco.esperarAte(10, () -> mesaNaTela().fechada()), "o desenho fechou");
		palco.esperar(30);
		inglesTambem("rasgado_4_fechado");
		palco.conferir(noServidor().encaixe().isEmpty() && !MapaCena.noMapa(palco, "xis"), "ainda ninguém sabe onde é");

		// num chão em que nada se reconhece, fechar já basta
		final Rascunho liso = new Rascunho(r.semente(), r.origem(), r.canto(), r.xis(), r.casa(), r.desenho(), r.ordem(), 3, true);
		fechar();
		palco.fazerNoServidor(p -> {
			Rasgado.testePor(p, liso, AcessoRasgado.soltos(liso, 4));
		});
		palco.esperar(4);
		palco.fazerNoCliente(mc -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new Rasgado.Arrumar(AcessoRasgado.certos())));
		palco.conferir(palco.esperarAte(20, () -> noServidor().encaixe().isPresent()) && MapaCena.noMapa(palco, "xis"), "o papel liso se encaixa sozinho e o X vai para o mapa");
	}

	/** Só com o teclado: girar, pegar, levar e largar. */
	private void teclado() {
		final Rascunho r = papel(new BlockPos(16, 0, 32), 3);
		palco.fazerNoServidor(p -> Rasgado.testePor(p, r, AcessoRasgado.soltos(r, 2)));
		palco.esperar(4);
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaMesa(-1)));
		palco.esperar(4);
		palco.contexto.getInput().setCursorPos(2, 2);
		final int p = r.ordem() & 3;
		palco.conferir(ir("pedaco" + p), "o Tab chega ao pedaço");
		final int giro = noServidor().giro(p);
		tecla(InputConstants.KEY_RETURN);
		palco.conferirIgual((giro + 1) % 4, noServidor().giro(p), "Enter gira");
		comShift();
		palco.conferir(palco.esperarAte(10, () -> tem("lugar7")), "Shift+Enter pega: aparecem os oito lugares");
		foto("rasgado_5_teclado");
		tecla(InputConstants.KEY_ESCAPE);
		palco.conferir(palco.tela().equals("TelaMesa") && !tem("lugar7"), "Esc só larga o pedaço");
		palco.conferir(ir("pedaco" + p), "de volta ao pedaço");
		comShift();
		palco.conferir(ir("lugar" + (Mesa.MOLDURA + p)), "o Tab chega ao lugar dele");
		tecla(InputConstants.KEY_RETURN);
		palco.conferirIgual(Mesa.MOLDURA + p, noServidor().lugar(p), "Enter o põe lá");
	}

	private void comShift() {
		final KeyEvent e = new KeyEvent(InputConstants.KEY_RETURN, 0, InputConstants.MOD_SHIFT);
		palco.fazerNoCliente(mc -> mc.screen.keyPressed(e));
		palco.fazerNoCliente(mc -> mc.screen.keyReleased(e));
		palco.esperar(3);
	}

	private void tecla(int qual) {
		palco.contexto.getInput().pressKey(qual);
		palco.esperar(3);
	}

	/** Anda com o Tab até este toque. */
	private boolean ir(String toque) {
		for (int i = 0; i < 40; i++) {
			if (palco.noCliente(mc -> mc.screen instanceof TelaBase t && toque.equals(t.testeTeclado())))
				return true;
			tecla(InputConstants.KEY_TAB);
		}
		return false;
	}

	private PapelNoMapa noPapel() {
		return palco.noCliente(mc -> mc.screen instanceof TelaMapa t ? t.testePapel() : null);
	}

	private String fala(boolean teclado) {
		return palco.noCliente(mc -> mc.screen instanceof TelaMapa t && t.testePapel() != null ? t.testePapel().fala(teclado).getString() : "");
	}

	/** Arrasta o papel solto até o canto dele ficar neste bloco. */
	private void levarPapel(double x, double z) {
		final double[] v = palco.noCliente(mc -> {
			final TelaMapa t = (TelaMapa) mc.screen;
			final double[] c = t.testePapel().testeCanto(), de = t.naTela(c[0] + 64, c[1] + 64);
			final double k = t.zoom().vezes() / mc.getWindow().getGuiScale();
			return new double[] { de[0], de[1], de[0] + (x - c[0]) * k, de[1] + (z - c[1]) * k };
		});
		arrastar(new double[] { v[0], v[1] }, new double[] { v[2], v[3] });
	}

	/** O papel por cima do mapa: largado no lugar errado, no certo, e o X que aparece. */
	private void mapa() {
		final BlockPos canto = new BlockPos(16, 0, 32);
		final Rascunho r = papel(canto, 3);
		palco.fazerNoServidor(p -> Rasgado.testePor(p, r, AcessoRasgado.fechada()));
		palco.esperar(4);
		palco.esperarAte(200, () -> palco.noCliente(mc -> Mapa.chaoEmDia()));
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaMesa(-1)));
		botao("no_mapa");
		palco.conferir(palco.esperarAte(20, () -> palco.tela().equals("TelaMapa")) && noPapel() != null, "o botão abre o mapa com o papel por cima");
		palco.conferirIgual(texto("rasgado.mapa.escorregue"), fala(false), "o que fazer está escrito");
		palco.esperar(6);
		inglesTambem("rasgado_6_no_mapa");
		levarPapel(canto.getX() + 60, canto.getZ() - 40);
		palco.conferir(palco.esperarAte(30, () -> fala(false).equals(texto("rasgado.mapa.nao_casou"))), "no lugar errado, ele diz: " + fala(false));
		palco.conferir(noServidor().encaixe().isEmpty(), "e não gruda");
		foto("rasgado_7_errado");
		levarPapel(canto.getX() - 560, canto.getZ());
		palco.conferir(palco.esperarAte(30, () -> fala(false).equals(texto("rasgado.mapa.em_branco"))), "onde o mapa está em branco, também: " + fala(false));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.contexto.getInput().pressKey(Mapa.TECLA_MAPA);
		palco.conferir(palco.esperarAte(20, () -> palco.tela().equals("TelaMapa")) && noPapel() == null, "o mapa aberto pela tecla vem sem o papel");
		botao("rasgado");
		palco.conferir(noPapel() != null, "o botão do canto o traz");
		levarPapel(canto.getX() + 2, canto.getZ() - 2);
		palco.conferir(palco.esperarAte(30, () -> noServidor().encaixe().isPresent()), "no lugar certo ele gruda, mesmo um pouco torto");
		palco.conferir(palco.esperarAte(40, () -> MapaCena.noMapa(palco, "xis") && palco.noCliente(mc -> mc.screen instanceof TelaMapa t && t.testePapel() != null && t.testePapel().encaixou())), "e o X vai para o mapa");
		palco.conferirIgual(new BlockPos(canto.getX() + r.xis().getX(), 0, canto.getZ() + r.xis().getZ()), palco.noCliente(mc -> Rasgado.xis(mc.player)), "no lugar em que ele é");
		palco.esperar(30);
		limparTela();
		inglesTambem("rasgado_8_encaixou");
		botao("rasgado");
		palco.conferir(noPapel() == null, "o mesmo botão o guarda");
		foto("rasgado_9_so_o_x");

		// com as setas é o mapa que escorrega embaixo do papel
		palco.fazerNoServidor(p -> Rasgado.testePor(p, r, AcessoRasgado.fechada()));
		palco.esperar(4);
		fechar();
		palco.contexto.getInput().pressKey(Mapa.TECLA_MAPA);
		palco.esperar(4);
		botao("rasgado");
		palco.contexto.getInput().setCursorPos(2, 2);
		int passos = 0;
		for (; passos < 80 && !noServidor().encaixe().isPresent(); passos++) {
			final double[] c = palco.noCliente(mc -> ((TelaMapa) mc.screen).testePapel().testeCanto());
			final double dx = canto.getX() - c[0], dz = canto.getZ() - c[1];
			if (passos > 0 && Math.abs(dx) <= 8 && Math.abs(dz) <= 8) {
				palco.conferirIgual(texto("rasgado.mapa.teclado"), fala(true), "a frase fala das setas");
				tecla(InputConstants.KEY_RETURN);
				palco.esperar(6);
				break;
			}
			tecla(Math.abs(dx) > Math.abs(dz) || passos == 0 ? dx > 0 ? InputConstants.KEY_RIGHT : InputConstants.KEY_LEFT : dz > 0 ? InputConstants.KEY_DOWN : InputConstants.KEY_UP);
		}
		palco.conferir(noServidor().encaixe().isPresent(), "com o teclado também encaixa, em " + passos + " toques");
	}

	/** Chegar ao X, ver os riscos, cavar, abrir o baú. */
	private void cova() {
		final BlockPos canto = new BlockPos(16, 0, 32);
		final Rascunho r = papel(canto, 3); // a marionete
		final BlockPos xis = new BlockPos(canto.getX() + r.xis().getX(), CHAO - 1, canto.getZ() + r.xis().getZ());
		palco.fazerNoServidor(p -> Rasgado.testePor(p, r, AcessoRasgado.soltos(r, 1)));
		palco.fazerNoServidor(p -> Trofeus.testePor(p, List.of()));
		ficar(new Vec3(xis.getX() + 60, CHAO, xis.getZ()), Vec3.atCenterOf(xis));
		palco.carregar(xis.getX() - 20, xis.getZ() - 20, xis.getX() + 80, xis.getZ() + 20);
		palco.esperar(30);
		palco.conferir(palco.noServidor(Rasgado::cova) == null, "a sessenta blocos não se vê nada");
		ficar(new Vec3(xis.getX() + 5.5, CHAO, xis.getZ() + 0.5), Vec3.atCenterOf(xis));
		palco.conferir(palco.esperarAte(60, () -> xis.equals(palco.noServidor(Rasgado::cova)) && xis.equals(palco.noCliente(mc -> XisNaTela.testeOnde()))), "de perto, com um pedaço só, os riscos estão lá: "
				+ palco.noServidor(Rasgado::cova) + " (esperado " + xis + ")");
		retrato(new Vec3(xis.getX() + 5.5, CHAO + 1.6, xis.getZ() + 1.5), Vec3.atCenterOf(xis).add(0, 0.8, 0), "rasgado_10_xis");
		retrato(new Vec3(xis.getX() + 2.6, CHAO + 1.6, xis.getZ() + 3), Vec3.atCenterOf(xis).add(0, 0.8, 0), "rasgado_10_xis_perto");
		palco.comando("give @p iron_shovel");
		ficar(new Vec3(xis.getX() + 0.5, CHAO, xis.getZ() + 2.6), Vec3.atCenterOf(xis).add(0, 0.5, 0));
		palco.contexto.getInput().holdMouseFor(0, 14);
		palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> p.level().getBlockState(xis).is(BauBlock.BAU))), "cavou no X e lá está o baú");
		avisou("rasgado.achou");
		palco.conferir(palco.noServidor(p -> Rasgado.rascunho(p) == null && Rasgado.mesa(p).quantos() == 0), "o papel cumpriu o que prometia");
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> XisNaTela.testeOnde()) == null), "os riscos somem");
		retrato(new Vec3(xis.getX() + 1.9, CHAO + 1.5, xis.getZ() + 2.4), Vec3.atCenterOf(xis).add(0, 0.1, 0), "rasgado_11_bau");
		ficar(new Vec3(xis.getX() + 0.5, CHAO, xis.getZ() + 2.6), Vec3.atCenterOf(xis).add(0, 0.3, 0));
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> mc.hitResult instanceof BlockHitResult b && b.getBlockPos().equals(xis))), "a mira está no baú");
		usar();
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("TelaAchado")), "a tampa sobe e a tela do achado abre");
		palco.esperar(14);
		palco.conferirIgual(1, tenho("galetocraft:marionete"), "a marionete está na mochila");
		palco.conferir(palco.noServidor(p -> Trofeus.tem(p, "mapa_farol")), "e o desenho do farol, no estandarte");
		palco.conferir(palco.noServidor(p -> Rasgado.achados(p).tem(3) && Rasgado.achados(p).quantos() == 1), "ela lembra o que achou");
		inglesTambem("rasgado_12_achado");
		botao("guardar");
		palco.conferirIgual("nenhuma", palco.tela(), "e fecha");
		palco.conferir(palco.noServidor(p -> AcessoRasgado.aberto(p.level(), xis)), "o baú ainda está ali, aberto");
		retrato(new Vec3(xis.getX() + 1.9, CHAO + 1.5, xis.getZ() + 2.4), Vec3.atCenterOf(xis).add(0, 0.1, 0), "rasgado_13_aberto");
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> p.level().getBlockState(xis).isAir())), "depois ele some, e fica o buraco");
		palco.comando("setblock " + xis.getX() + " " + xis.getY() + " " + xis.getZ() + " grass_block");
		// o mesmo tesouro outra vez: vem o enfeite, sem estandarte
		palco.fazerNoServidor(p -> {
			Rasgado.testePor(p, r, AcessoRasgado.encaixada(canto));
			Rasgado.desenterrar(p, xis);
		});
		ficar(new Vec3(xis.getX() + 0.5, CHAO, xis.getZ() + 2.6), Vec3.atCenterOf(xis).add(0, 0.3, 0));
		usar();
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("TelaAchado")) && !tem("estandarte") && tenho("galetocraft:marionete") == 2, "repetido: só o enfeite e o bilhete");
		foto("rasgado_14_repetido");
		fechar();
		palco.esperarAte(200, () -> palco.noServidor(p -> p.level().getBlockState(xis).isAir()));
		palco.comando("setblock " + xis.getX() + " " + xis.getY() + " " + xis.getZ() + " grass_block");
	}

	/** O baú de outra pessoa não se abre; e se ela sai do jogo enquanto a tampa sobe, ele se fecha e espera. */
	private void alheio() {
		final BlockPos onde = new BlockPos(0, CHAO - 1, 23);
		final UUID ela = UUID.nameUUIDFromBytes("Wanjiru".getBytes());
		final Rascunho r = papel(new BlockPos(16, 0, 32), 1);
		palco.fazerNoServidor(p -> {
			final FakePlayer a = FakePlayer.get(p.level(), new GameProfile(ela, "Wanjiru"));
			a.setPos(Vec3.atBottomCenterOf(onde.above()));
			Rasgado.testePor(a, r, AcessoRasgado.encaixada(r.canto()));
			Rasgado.desenterrar(a, onde);
		});
		ficar(new Vec3(0.5, CHAO, 20.9), Vec3.atCenterOf(onde).add(0, 0.3, 0));
		usar();
		avisou("rasgado.bau_de", "Wanjiru");
		palco.conferir(palco.noServidor(p -> estado(p, onde).is(BauBlock.BAU) && !AcessoRasgado.aberto(p.level(), onde)), "o baú dela continua fechado");
		palco.contexto.getInput().holdMouseFor(0, 40);
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(onde).is(BauBlock.BAU)), "e não se quebra");
		palco.fazerNoServidor(p -> {
			final FakePlayer a = FakePlayer.get(p.level(), new GameProfile(ela, "Wanjiru"));
			p.level().getBlockState(onde).useWithoutItem(p.level(), a, new BlockHitResult(Vec3.atCenterOf(onde), Direction.UP, onde, false));
		});
		palco.esperar(5);
		palco.conferir(palco.noServidor(p -> AcessoRasgado.aberto(p.level(), onde)), "ela o abre");
		palco.esperar(BauBlock.SOBE + 10);
		palco.conferir(palco.noServidor(p -> estado(p, onde).is(BauBlock.BAU) && !AcessoRasgado.aberto(p.level(), onde)), "não está mais no jogo quando a tampa acaba de subir: ele se fecha e guarda tudo");
		palco.comando("setblock 0 " + (CHAO - 1) + " 23 grass_block");
	}

	/** Com a tecla da ajuda, quem cava é o galeto. */
	private void galeto() {
		final BlockPos canto = new BlockPos(-64, 0, -32);
		final Rascunho r = papel(canto, 6);
		final BlockPos xis = new BlockPos(canto.getX() + r.xis().getX(), CHAO - 1, canto.getZ() + r.xis().getZ());
		palco.bando("taturico:30");
		palco.fazerNoServidor(p -> Rasgado.testePor(p, r, AcessoRasgado.encaixada(canto)));
		palco.carregar(xis.getX() - 20, xis.getZ() - 20, xis.getX() + 20, xis.getZ() + 20);
		ficar(new Vec3(xis.getX() + 0.5, CHAO, xis.getZ() + 2.9), Vec3.atCenterOf(xis).add(0, 0.5, 0));
		palco.conferir(palco.esperarAte(60, () -> xis.equals(palco.noCliente(mc -> Rasgado.cova(mc.player)))), "o X está ali");
		palco.contexto.getInput().pressKey(Ajuda.TECLA);
		palco.esperar(24);
		palco.foto("rasgado_15_galeto_cava");
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> p.level().getBlockState(xis).is(BauBlock.BAU))), "o galeto cava e o baú aparece");
		palco.esperarAte(100, () -> tenho("minecraft:dirt") == 1); // ela cai no chão, ele a cata e a joga para a pessoa
		palco.conferirIgual(1, tenho("minecraft:dirt"), "e a terra vem para a mochila");
		palco.comando("setblock " + xis.getX() + " " + xis.getY() + " " + xis.getZ() + " grass_block");
	}

	/** De onde vêm os pedaços: cada fonte com a sua medida. */
	private void fontes() {
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < 80; i++)
				Rasgado.noBalaio(p);
		});
		palco.conferirIgual(1, pedacos(), "oitenta balaios no mesmo dia: um pedaço");
		final long hoje = palco.noServidor(p -> Dia.hoje(p.level()));
		palco.conferirIgual(hoje, palco.noServidor(p -> Rasgado.achados(p).balaio()), "ela lembra o dia");
		palco.fazerNoServidor(p -> {
			Rasgado.daMala(p);
			Rasgado.daMala(p);
		});
		palco.conferirIgual(2, pedacos(), "duas trocas com o mascate no mesmo dia: mais um");
		palco.comando("clear @p");
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < 60; i++)
				Rasgado.doGalista(p, "Sarangerel");
		});
		final int galistas = pedacos();
		palco.conferir(galistas >= 15 && galistas <= 45, "sessenta galistas vencidos: " + galistas + " pedaços (um em cada dois)");
		palco.comando("clear @p");
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < 2; i++)
				Rasgado.daRevoada(p.level(), List.of(p.position().add(4, 0, 0), p.position().add(60, 0, 0)));
		});
		final List<ItemEntity> caiu = palco.noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(20), i -> i.getItem().is(ModItens.PEDACO_DE_MAPA)));
		palco.conferirIgual(1, caiu.size(), "a Revoada larga um só, ao lado do galeto mais perto");
		palco.esperar(24);
		palco.comando("tp @p 4.5 " + CHAO + " 20.5 0 0");
		palco.conferir(palco.esperarAte(60, () -> pedacos() == 1), "e é passar por cima para pegar");
		palco.fazerNoServidor(p -> Rasgado.daRevoada(p.level(), List.of(p.position().add(50, 0, 0))));
		palco.esperar(10);
		palco.conferirIgual(1, pedacos(), "quem está longe não ganha");
	}

	/** Os oito, numa mesa comprida: pôr com a mão, mexer em cada um, tirar. */
	private void enfeites() {
		final List<Block> todos = palco.noServidor(p -> EnfeitesDoMapa.todos());
		palco.comando("fill -9 " + CHAO + " 26 9 " + CHAO + " 26 smooth_sandstone");
		for (int i = 0; i < todos.size(); i++) {
			final BlockPos onde = new BlockPos(-7 + 2 * i, CHAO + 1, 26);
			final Block b = todos.get(i);
			palco.fazerNoServidor(p -> p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(b)));
			ficar(new Vec3(onde.getX() + 0.5, CHAO, 24.4), Vec3.atBottomCenterOf(onde));
			usar();
			palco.conferir(estado(onde).is(b), "posto com a mão: " + new ItemStack(b).getHoverName().getString());
		}
		palco.comando("clear @p");
		palco.esperar(10);
		retrato(new Vec3(-4, CHAO + 2.7, 22.4), new Vec3(-3.6, CHAO + 1.3, 26.5), "rasgado_16_enfeites_a");
		retrato(new Vec3(4.4, CHAO + 2.7, 22.4), new Vec3(4.4, CHAO + 1.3, 26.5), "rasgado_17_enfeites_b");
		final BlockPos cata = de(todos, 0), matriosca = de(todos, 1), marionete = de(todos, 3), vaso = de(todos, 4), flauta = de(todos, 5), jardim = de(todos, 7);
		// o cata-vento gira sozinho, e dispara com um sopro
		final float devagar = giro(cata);
		clicar(cata);
		palco.esperar(10);
		final float depressa = giro(cata);
		palco.conferir(devagar > 5 && depressa > 5 * devagar, "o cata-vento: " + devagar + " graus em dez ticks; depois do sopro, " + depressa);
		// a matriosca sai de dentro da outra
		for (int n = 2; n <= 5; n++) {
			clicar(matriosca);
			palco.conferirIgual((n - 1) % 4 + 1, numero(matriosca, "quantas"), "matriosca");
			if (n == 4)
				retrato(new Vec3(-4.4, CHAO + 2.2, 24), new Vec3(-4.4, CHAO + 1.4, 26.5), "rasgado_18_matriosca");
		}
		clicar(marionete);
		palco.esperar(12);
		palco.conferir(palco.noCliente(mc -> mc.level.getBlockEntity(marionete) instanceof EnfeiteMemoria m && m.faz(mc.level.getGameTime()) < 40), "a marionete dança");
		retrato(new Vec3(-0.4, CHAO + 2.2, 24), new Vec3(-0.4, CHAO + 1.6, 26.5), "rasgado_19_marionete");
		palco.comando("give @p wheat 2");
		clicar(vaso);
		palco.conferir(numero(vaso, "cheio") == 1 && tenho("minecraft:wheat") == 1, "o trigo vai para o vaso");
		retrato(new Vec3(1.6, CHAO + 2.2, 24), new Vec3(1.6, CHAO + 1.5, 26.5), "rasgado_20_vaso");
		palco.comando("clear @p");
		clicar(vaso);
		palco.conferir(numero(vaso, "cheio") == 0 && tenho("minecraft:wheat") == 1, "e volta para a mão");
		palco.comando("clear @p");
		Ouvido.SONS.clear();
		clicar(flauta);
		palco.esperar(50);
		final long notas = Ouvido.SONS.stream().filter(s -> s.nome().contains("note_block.flute")).count();
		palco.conferir(notas >= 7 && notas <= 8 && numero(flauta, "nota") == 0, "a flauta toca uma frase: " + notas + " notas");
		palco.conferirIgual(0, numero(jardim, "aceso"), "de dia o jardim está apagado");
		palco.comando("time set 15000");
		palco.conferir(palco.esperarAte(80, () -> numero(jardim, "aceso") == 1), "e acende quando anoitece");
		retrato(new Vec3(6.6, CHAO + 2.4, 23.6), new Vec3(6.2, CHAO + 1.4, 26.5), "rasgado_21_jardim");
		palco.comando("time set 2000");

		// na água
		palco.comando("fill -4 " + (CHAO - 1) + " 30 4 " + (CHAO - 1) + " 34 water");
		for (int i = 0; i < 2; i++) {
			final Block b = todos.get(i == 0 ? 2 : 6);
			palco.fazerNoServidor(p -> p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(b)));
			ficar(new Vec3(-1.5 + 3 * i, CHAO, 29.4), new Vec3(-1.5 + 3 * i, CHAO - 0.1, 31.5));
			usar();
			palco.conferir(estado(new BlockPos(-2 + 3 * i, CHAO, 31)).is(b), "boia na água: " + new ItemStack(b).getHoverName().getString());
		}
		retrato(new Vec3(0, CHAO + 2, 28), new Vec3(0, CHAO + 0.2, 31.5), "rasgado_22_na_agua");
		// tirar: cada um volta a ser item
		palco.comando("clear @p");
		for (int i = 0; i < todos.size(); i++) {
			final BlockPos onde = de(todos, i);
			palco.fazerNoServidor(p -> p.level().destroyBlock(onde, true));
		}
		palco.esperar(4);
		for (Block b : todos)
			palco.conferirIgual(1, palco.noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, new AABB(new BlockPos(0, CHAO, 26)).inflate(14), i -> i.getItem().is(b.asItem())).size()),
					"tirado, volta a ser item: " + new ItemStack(b).getHoverName().getString());
		palco.comando("fill -9 " + CHAO + " 26 9 " + (CHAO + 2) + " 26 air");
		palco.comando("fill -4 " + CHAO + " 30 4 " + CHAO + " 34 air");
		palco.comando("fill -4 " + (CHAO - 1) + " 30 4 " + (CHAO - 1) + " 34 grass_block");
	}

	private static BlockPos de(List<Block> todos, int i) {
		return new BlockPos(-7 + 2 * i, CHAO + 1, 26);
	}

	private BlockState estado(BlockPos onde) {
		return palco.noServidor(p -> estado(p, onde));
	}

	private static BlockState estado(net.minecraft.server.level.ServerPlayer p, BlockPos onde) {
		return p.level().getBlockState(onde);
	}

	/** O valor desta propriedade do bloco; sim = 1, não = 0. */
	private int numero(BlockPos onde, String propriedade) {
		return palco.noServidor(p -> {
			final BlockState e = p.level().getBlockState(onde);
			final var q = e.getBlock().getStateDefinition().getProperty(propriedade);
			final Object v = q == null ? -1 : e.getValue(q);
			return v instanceof Boolean b ? b ? 1 : 0 : (Integer) v;
		});
	}

	private void clicar(BlockPos onde) {
		ficar(new Vec3(onde.getX() + 0.5, CHAO, onde.getZ() - 1.6), Vec3.atBottomCenterOf(onde).add(0, 0.35, 0));
		usar();
	}

	/** Quantos graus a roda anda em dez ticks. */
	private float giro(BlockPos onde) {
		final float antes = volta(onde);
		palco.esperar(10);
		return volta(onde) - antes;
	}

	private float volta(BlockPos onde) {
		return palco.noCliente(mc -> mc.level.getBlockEntity(onde) instanceof EnfeiteMemoria m ? m.volta(1) : 0f);
	}

	// ---------------------------------------------------------------- num chão de verdade

	/** Um mapa inteiro como a pessoa faria: abrir, juntar, passear por lá, encaixar, ir ao X e cavar. */
	private void noMundo(String bioma) {
		palco.log("---- no mundo: " + bioma);
		arrumar();
		final BlockPos la = palco.noServidor(p -> {
			final var achou = ((ServerLevel) p.level()).findClosestBiome3d(b -> b.is(Identifier.withDefaultNamespace(bioma)), new BlockPos(0, 80, 0), 6400, 32, 64);
			return achou == null ? null : achou.getFirst();
		});
		if (la == null) {
			palco.log("não há " + bioma + " por perto");
			return;
		}
		palco.comando("gamemode creative @p");
		palco.comando("tp @p " + la.getX() + " 180 " + la.getZ() + " 0 0");
		palco.acordar(48);
		palco.comando("give @p galetocraft:pedaco_de_mapa 1");
		palco.esperar(6);
		final long t = System.currentTimeMillis();
		usar();
		palco.conferir(palco.esperarAte(1500, () -> palco.tela().equals("TelaMesa")), "o lugar foi escolhido em " + (System.currentTimeMillis() - t) + " ms, com a espera da prova");
		if (!palco.tela().equals("TelaMesa"))
			return;
		final Rascunho r = palco.noServidor(Rasgado::rascunho);
		final BlockPos canto = r.canto(), xis = palco.noServidor(AcessoRasgado::xis), meio = canto.offset(64, 0, 64);
		palco.log("canto " + canto.toShortString() + ", X em " + xis.toShortString() + ", " + (int) Math.hypot(xis.getX() - la.getX(), xis.getZ() - la.getZ()) + " blocos, liso " + r.liso());
		palco.esperar(30);
		foto("rasgado_mundo_" + bioma + "_1_primeiro");
		fechar();
		palco.fazerNoServidor(p -> Rasgado.testePor(p, r, AcessoRasgado.fechada()));
		// passear por lá: o mapa do jogo se desenha
		VilaCena.desenharLonge(palco, 9);
		palco.comando("tp @p " + meio.getX() + " 170 " + meio.getZ() + " 0 60");
		palco.acordar(48);
		palco.carregar(canto.getX() - 32, canto.getZ() - 32, canto.getX() + 160, canto.getZ() + 160);
		palco.conferir(palco.esperarAte(2400, () -> palco.noCliente(mc -> Mapa.chaoEmDia() && mc.level.hasChunk(canto.getX() >> 4, canto.getZ() >> 4) && mc.level.hasChunk(canto.getX() + 127 >> 4, canto.getZ() + 127 >> 4)
				&& mc.level.hasChunk(canto.getX() + 127 >> 4, canto.getZ() >> 4) && mc.level.hasChunk(canto.getX() >> 4, canto.getZ() + 127 >> 4))), "o chão de lá está no mapa");
		palco.esperar(40);
		palco.contexto.getInput().pressKey(Mapa.TECLA_MAPA);
		palco.esperar(6);
		limparTela();
		foto("rasgado_mundo_" + bioma + "_2_mapa");
		botao("rasgado");
		levarPapel(canto.getX() + 40, canto.getZ() + 24);
		foto("rasgado_mundo_" + bioma + "_3_solto");
		levarPapel(canto.getX() + 1, canto.getZ() - 2);
		palco.conferir(palco.esperarAte(30, () -> noServidor().encaixe().isPresent()), "encaixou no lugar dele");
		palco.esperar(30);
		foto("rasgado_mundo_" + bioma + "_4_encaixou");
		palco.conferir(palco.noCliente(mc -> Mapa.visto(canto.getX(), canto.getZ(), 128)) > 0.9, "o mapa dali estava inteiro");
		fechar();
		// ir ao X
		palco.comando("tp @p " + xis.getX() + " 200 " + xis.getZ() + " 0 90");
		palco.acordar(32);
		palco.conferir(palco.esperarAte(600, () -> palco.noServidor(Rasgado::cova) != null), "os riscos aparecem no chão");
		final BlockPos cova = palco.noServidor(Rasgado::cova);
		if (cova == null)
			return;
		palco.log("riscos em " + cova.toShortString() + ", " + estado(cova) + ", a " + (int) Math.hypot(cova.getX() - xis.getX(), cova.getZ() - xis.getZ()) + " blocos do ponto do papel; embaixo de " + estado(cova.above()));
		retrato(Vec3.atCenterOf(cova).add(4, 3.2, 4), Vec3.atCenterOf(cova).add(0, 0.9, 0), "rasgado_mundo_" + bioma + "_5_xis");
		palco.fazerNoServidor(p -> p.level().destroyBlock(cova.above(), false));
		ficar(Vec3.atBottomCenterOf(cova.above()), Vec3.atCenterOf(cova));
		palco.comando("give @p diamond_shovel");
		palco.comando("give @p diamond_pickaxe");
		palco.fazerNoServidor(p -> p.gameMode.destroyBlock(cova));
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(cova).is(BauBlock.BAU)), "e embaixo deles está o baú");
		retrato(Vec3.atCenterOf(cova).add(2.2, 2.4, 2.2), Vec3.atCenterOf(cova).add(0, 0.2, 0), "rasgado_mundo_" + bioma + "_6_bau");
		palco.fazerNoServidor(p -> p.level().getBlockState(cova).useWithoutItem(p.level(), p, new BlockHitResult(Vec3.atCenterOf(cova), Direction.UP, cova, false)));
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaAchado")), "que se abre");
		final Achados a = palco.noServidor(Rasgado::achados);
		palco.log("saiu " + RasgadoRegras.N.tesouros().get(Integer.numberOfTrailingZeros(a.quais())).id());
		fechar();
	}

	// ---------------------------------------------------------------- o mundo fecha no meio

	private static final BlockPos O_BAU = new BlockPos(3, CHAO - 1, 24);
	private static Mesa aMesa;
	private static byte[] oDesenho;

	@Override
	public void antesDeFechar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule minecraft:advance_time false");
		palco.limpar();
		arrumar();
		palco.comando("tp @p 0.5 " + CHAO + " 20.5 0 0");
		palco.chegar();
		final Rascunho r = papel(new BlockPos(16, 0, 32), 5), outro = papel(new BlockPos(-160, 0, 32), 2);
		palco.fazerNoServidor(p -> {
			Rasgado.testePor(p, outro, AcessoRasgado.encaixada(outro.canto()));
			Rasgado.desenterrar(p, O_BAU);
			Rasgado.testeAchou(p, 0b10010);
			Rasgado.testePor(p, r, AcessoRasgado.soltos(r, 2));
		});
		palco.esperar(4);
		aMesa = noServidor();
		oDesenho = r.desenho();
		palco.conferirIgual(2, aMesa.quantos(), "o mundo fecha com dois pedaços na mesa e um baú por abrir");
	}

	@Override
	public void depoisDeAbrir(Palco palco) {
		this.palco = palco;
		palco.chegar();
		palco.esperar(20);
		palco.conferirIgual(aMesa, noServidor(), "a mesa está como ficou");
		palco.conferir(palco.noServidor(p -> Arrays.equals(oDesenho, Rasgado.rascunho(p).desenho()) && AcessoRasgado.canto(p).equals(new BlockPos(16, 0, 32))), "o papel é o mesmo, no mesmo lugar");
		palco.conferir(palco.noCliente(mc -> Rasgado.rascunho(mc.player) != null && Arrays.equals(oDesenho, Rasgado.rascunho(mc.player).desenho())), "e a tela também o tem");
		palco.conferirIgual(0b10010, palco.noServidor(p -> Rasgado.achados(p).quais()), "o que já achou continua achado");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaMesa(-1)));
		palco.esperar(10);
		foto("rasgado_reabre_mesa");
		fechar();
		ficar(new Vec3(3.5, CHAO, 21.6), Vec3.atCenterOf(O_BAU).add(0, 0.3, 0));
		usar();
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaAchado")) && tenho("galetocraft:barco_de_papiro") == 1, "e o baú ainda é dela, com o que tinha");
		fechar();
		arrumar();
	}
}
