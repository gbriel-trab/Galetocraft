package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.foto.Fotos;
import br.galetocraft.client.foto.Visor;
import br.galetocraft.client.tela.TelaAlbum;
import br.galetocraft.client.tela.TelaCaderneta;
import br.galetocraft.client.tela.TelaRetratista;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.foto.Album;
import br.galetocraft.foto.Album.Moldura;
import br.galetocraft.foto.Cena;
import br.galetocraft.foto.Estudio;
import br.galetocraft.foto.Foto;
import br.galetocraft.foto.MaquinaBlock;
import br.galetocraft.foto.MaquinaEmprestada;
import br.galetocraft.foto.PanoBlock;
import br.galetocraft.foto.PanoMemoria;
import br.galetocraft.foto.Pose;
import br.galetocraft.foto.Sessao;
import br.galetocraft.galo.Individuo;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.teste.mixin.GuiAcesso;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.vila.AcessoEstudio;
import br.galetocraft.vila.AcessoVilas;
import br.galetocraft.vila.Fotografo;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoEntity;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.client.Options;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * O fotógrafo da praça, no jogo de verdade: o estúdio no largo e quem trabalha nele, as dez poses e a foto, a vez de outra pessoa, a máquina
 * emprestada no mato, as doze cenas, o álbum com as molduras e o largo de antes desta versão.
 * GALETO_FOTO=largo,tarde,estudio,grandes,dois,mato,cenas,album,antiga roda só algumas partes; GALETO_ESTILO diz de que povo é a vila.
 */
public final class FotografoCena implements CenaNoJogo, Reabre {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_FOTO", "").split(","));
	private static final String ESTILO = System.getenv().getOrDefault("GALETO_ESTILO", "nilo"), TAMANHO = System.getenv().getOrDefault("GALETO_TAMANHO", "vila");
	private static final int PEDACOS = 7;
	/** Longe da vila, para o que é do mato. */
	private static final Vec3 MATO = new Vec3(900.5, -60, 40.5);
	private Palco palco;
	private BlockPos praca;
	/** O estúdio: o meio do pano, para onde ele olha, o tapete e a máquina. */
	private BlockPos pano, tapete, maquina;
	private Direction frente;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule minecraft:advance_time false");
		palco.limpar();
		VilaCena.desenharLonge(palco, PEDACOS);
		if (SO.get(0).isEmpty() || !java.util.Collections.disjoint(SO, List.of("largo", "tarde", "estudio", "grandes", "dois", "antiga")))
			praca = VilaCena.erguer(palco, TAMANHO, ESTILO, 1200, 40).praca();
		naVila("largo", this::largo);
		naVila("tarde", this::tarde);
		naVila("estudio", this::estudio);
		naVila("grandes", this::grandes);
		naVila("dois", this::dois);
		naVila("antiga", this::antiga);
		noMato("mato", this::mato);
		noMato("cenas", this::cenas);
		noMato("album", this::album);
		arrumar();
		palco.comando("clear @p");
		palco.comando("gamerule minecraft:advance_time true");
		palco.comando("time set 1000");
		palco.limpar();
	}

	private boolean pula(String nome) {
		return !SO.get(0).isEmpty() && !SO.contains(nome);
	}

	private void naVila(String nome, Runnable acao) {
		if (pula(nome))
			return;
		palco.log("---- " + nome);
		if (preparar())
			acao.run();
	}

	private void noMato(String nome, Runnable acao) {
		if (pula(nome))
			return;
		palco.log("---- " + nome);
		arrumar();
		palco.comando("gamemode survival @p");
		palco.comando("time set 6000");
		palco.comando("tp @p 900.5 -60 40.5 0 0");
		palco.chegar();
		palco.comando("fill 880 -61 20 920 -61 70 minecraft:grass_block");
		palco.comando("fill 880 -60 20 920 -54 70 minecraft:air");
		palco.semNinguem();
		acao.run();
	}

	private void arrumar() {
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(3);
		palco.comando("clear @p");
		palco.comando("weather clear");
		palco.fazerNoServidor(Estudio::testeEsquecer);
	}

	private boolean preparar() {
		arrumar();
		palco.comando("gamemode survival @p");
		palco.comando("time set 2000");
		palco.comando("tp @p " + praca.getX() + " " + (praca.getY() + 1) + " " + praca.getZ());
		palco.chegar();
		if (!achar())
			return false;
		final boolean ha = palco.esperarAte(900, () -> fotografo(p -> true, false));
		palco.conferir(ha, "alguém chegou para trabalhar na máquina");
		return ha;
	}

	private boolean achar() {
		final boolean ha = palco.esperarAte(300, () -> palco.noServidor(p -> AcessoEstudio.onde(p.level(), praca)) != null);
		palco.conferir(ha, "o estúdio está no largo");
		if (!ha)
			return false;
		pano = palco.noServidor(p -> AcessoEstudio.onde(p.level(), praca));
		frente = palco.noServidor(p -> p.level().getBlockState(pano).getValue(BlocoDoTerreiro.FACING));
		tapete = PanoBlock.tapete(pano, frente);
		maquina = PanoBlock.maquina(tapete, frente);
		return true;
	}

	// ---------------------------------------------------------------- o que as partes repetem

	/** O que se sabe de quem está no posto agora; {@code sem} se não há ninguém. */
	private <T> T fotografo(Function<PovoEntity, T> f, T sem) {
		return palco.noServidor(p -> {
			final PovoEntity e = Fotografo.noPosto(p.level(), maquina);
			return e == null ? sem : f.apply(e);
		});
	}

	private static Guardado galeto(String especie, int semente) {
		final Especie e = DadosGaletocraft.get().especie(especie);
		return new Guardado(new UUID(especie.hashCode(), semente), especie, Individuo.novo(e, RandomSource.create(semente * 7919L), 20));
	}

	private void bando(String... especies) {
		final List<Guardado> l = Stream.of(especies).map(e -> galeto(e, 3)).toList();
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, new EquipeTreinador(l, List.of(), true, true)));
		palco.esperarAte(40, () -> palco.noCliente(mc -> EquipeTreinador.de(mc.player).equipe().size() == l.size()));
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

	/** Um lugar do estúdio, contado do tapete: tantos blocos para a frente e tantos para a direita de quem olha para o pano. */
	private Vec3 la(double adiante, double direita, double alto) {
		final Direction lado = frente.getCounterClockWise();
		return Vec3.atBottomCenterOf(tapete).add(frente.getStepX() * adiante + lado.getStepX() * direita, alto, frente.getStepZ() * adiante + lado.getStepZ() * direita);
	}

	private void usar() {
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(2);
	}

	private void tecla(int qual) {
		palco.contexto.getInput().pressKey(qual);
		palco.esperar(3);
	}

	private boolean tem(String botao) {
		return palco.noCliente(mc -> mc.screen instanceof TelaRetratista t ? t.testeToque(botao) != null : mc.screen instanceof TelaAlbum a && a.testeToque(botao) != null);
	}

	private double[] meio(String botao) {
		return palco.noCliente(mc -> {
			final double[] m = mc.screen instanceof TelaRetratista t ? t.testeToque(botao) : mc.screen instanceof TelaAlbum a ? a.testeToque(botao) : null;
			return m == null ? new double[] { 1, 1 } : m;
		});
	}

	private void botao(String nome) {
		palco.conferir(palco.esperarAte(60, () -> tem(nome)), "o botão " + nome + " está na tela");
		Ponteiro.clicar(palco, meio(nome));
		palco.esperar(2);
	}

	private boolean mira(Function<net.minecraft.client.Minecraft, Boolean> qual) {
		return palco.esperarAte(60, () -> palco.noCliente(qual));
	}

	private boolean abrir() {
		ficar(la(2, 1.2, 0), Vec3.atCenterOf(pano));
		palco.conferir(mira(mc -> mc.hitResult instanceof BlockHitResult b && mc.level.getBlockState(b.getBlockPos()).is(PanoBlock.PANO)), "a mira está no pano");
		usar();
		return abriu("um clique no pano");
	}

	private boolean abriu(String como) {
		final boolean sim = palco.esperarAte(40, () -> tem("sair"));
		palco.conferir(sim, como + " abre o estúdio: " + palco.tela());
		palco.esperar(20); // o olhar chega na máquina
		return sim;
	}

	private <T> T sessao(Function<Sessao, T> f, T sem) {
		return palco.noServidor(p -> Estudio.testeSessao(p.level(), pano) == null ? sem : f.apply(Estudio.testeSessao(p.level(), pano)));
	}

	private boolean posa() {
		return palco.esperarAte(80, () -> sessao(s -> s.testeFase().equals("POSA"), false));
	}

	private Album doServidor() {
		return palco.noServidor(Album::de);
	}

	/** Com tudo o que se vê já revelado. */
	private void foto(String nome) {
		Ponteiro.telaGrande(palco, () -> {
			palco.contexto.getInput().setCursorPos(2, 2);
			revelar();
			palco.foto(nome);
		});
	}

	private void revelar() {
		palco.esperar(4);
		palco.conferir(palco.esperarComFolga(() -> palco.noCliente(mc -> Fotos.testeFaltam() == 0)), "as fotos da tela se revelam");
		palco.esperar(12);
	}

	private void inglesTambem(String nome) {
		foto(nome);
		Ponteiro.emIngles(palco, x -> foto(nome + "_en"));
	}

	private int plateia() {
		return palco.noServidor(p -> p.level().getEntitiesOfClass(GaloEntity.class, new AABB(tapete).inflate(5), g -> g.papel() == Papel.PLATEIA).size());
	}

	private void vazio(String quando) {
		palco.conferir(palco.esperarAte(40, () -> sessao(s -> false, true)), quando + ": ninguém no tapete");
		palco.conferirIgual(0, plateia(), quando + ": e nenhum corpo esquecido");
		palco.conferir(palco.noServidor(p -> p.level().getBlockEntity(pano) instanceof PanoMemoria m && m.quem() == null), quando + ": o estúdio está livre");
	}

	private String aviso() {
		return palco.noCliente(mc -> ((GuiAcesso) mc.gui).galetocraft$aviso() == null ? "" : ((GuiAcesso) mc.gui).galetocraft$aviso().getString());
	}

	// ---------------------------------------------------------------- o estúdio

	/** O pano com a terra do povo dali, a máquina virada para ele, e quem trabalha nela de manhã até as seis da tarde. */
	private void largo() {
		palco.conferir(palco.noServidor(p -> PanoBlock.nove(pano, frente).stream().allMatch(b -> p.level().getBlockState(b).is(PanoBlock.PANO))), "o pano está inteiro");
		palco.conferirIgual(ESTILO, palco.noServidor(p -> ((PanoMemoria) p.level().getBlockEntity(pano)).fundo()), "com a terra do povo dali");
		palco.conferir(palco.noServidor(p -> {
			final BlockState m = p.level().getBlockState(maquina);
			return m.is(MaquinaBlock.MAQUINA) && m.getValue(BlocoDoTerreiro.FACING) == frente.getOpposite();
		}), "a máquina olha para o pano");
		palco.conferir(palco.noServidor(p -> Stream.of(pano, maquina).allMatch(b -> p.level().getBlockState(b).getDestroyProgress(p, p.level(), b) < 0.01f)), "o estúdio da vila é duro de quebrar");
		final Vec3 pessoa = fotografo(PovoEntity::position, Vec3.ZERO);
		palco.conferir(Math.abs(pessoa.distanceTo(Vec3.atBottomCenterOf(maquina)) - 1) < 0.8, "quem fotografa está ao lado da máquina: " + pessoa);
		palco.contexto.getInput().resizeWindow(1600, 900);
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		VilaCena.olhar(palco, la(7.2, 3.4, 2.7), la(0.8, 0, 1.0));
		palco.esperar(240); // a faixa com o nome da vila e os bons-dias saem da frente
		palco.foto("foto_largo");
		VilaCena.olhar(palco, la(3.6, -4.4, 1.7), la(1.4, 0, 1.1));
		palco.esperar(30);
		palco.foto("foto_largo_de_lado");
		VilaCena.olhar(palco, la(-3.4, 2.6, 2.2), la(1.2, 0, 1.0));
		palco.esperar(30);
		palco.foto("foto_largo_de_tras");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.comando("gamemode survival @p");
	}

	/** Às seis da tarde ela só espera quem ainda está posando; depois vai embora, e o estúdio fica para a manhã. Três dias seguidos. */
	private void tarde() {
		bando("taturico");
		for (int dia = 1; dia <= 3; dia++) {
			palco.log("dia " + dia + ": " + ondeAnda());
			umaTarde();
			palco.esperar(40);
		}
	}

	private void umaTarde() {
		if (!abrir())
			return;
		botao("galeto0");
		palco.conferir(posa(), "ele posa");
		palco.comando("time set 12050");
		palco.esperar(60);
		palco.conferir(fotografo(p -> true, false) && palco.tela().equals("TelaRetratista"), "com alguém posando, ela não vai embora: " + palco.tela());
		botao("sair");
		vazio("na hora de fechar");
		palco.conferir(palco.esperarAte(200, () -> fotografo(p -> false, true)), "às seis da tarde quem fotografa sai do posto");
		ficar(la(2, 1.2, 0), Vec3.atCenterOf(pano));
		usar();
		palco.esperarAte(20, () -> !aviso().isEmpty());
		palco.conferirIgual(palco.noCliente(mc -> Textos.s("foto.fechado")), aviso(), "e quem clica lê que está fechado");
		palco.conferirIgual("nenhuma", palco.tela(), "sem abrir nada");
		palco.comando("time add 13950"); // o dia seguinte, às duas mil
		boolean voltou = false;
		for (int i = 0; i < 12 && !voltou; i++) {
			voltou = palco.esperarAte(60, () -> fotografo(p -> true, false));
			palco.log((i + 1) * 60 + " ticks: " + ondeAnda());
		}
		palco.conferir(voltou, "de manhã ela volta, sem acabar antes o que fazia à tardinha");
	}

	/** O que quem fotografa está fazendo agora, para a prova contar quando algo não sai. */
	private String ondeAnda() {
		return palco.noServidor(p -> AcessoVilas.acordados(p.level()).stream().filter(q -> AcessoVilas.faz(q).startsWith("Fotografo"))
				.map(q -> AcessoVilas.faz(q) + ", está em " + q.blockPosition().toShortString() + ", idade " + q.tickCount).findFirst().orElse("ninguém fotografa")) + "; a máquina fica em " + maquina.toShortString();
	}

	/** Clicar no pano, na máquina ou na pessoa abre a mesma coisa; as dez poses; a foto; a segunda foto, que pode tomar o lugar da primeira. */
	private void estudio() {
		bando("vagalo", "libeloco", "mariposoco");
		ficar(la(4.4, 0, 0), Vec3.atCenterOf(maquina).add(0, 0.4, 0));
		palco.conferir(mira(mc -> mc.hitResult instanceof BlockHitResult b && mc.level.getBlockState(b.getBlockPos()).is(MaquinaBlock.MAQUINA)), "a mira está na máquina");
		usar();
		abriu("um clique na máquina");
		tecla(GLFW.GLFW_KEY_ESCAPE);
		palco.conferirIgual("nenhuma", palco.tela(), "Esc fecha");
		final Vec3 pessoa = fotografo(PovoEntity::position, Vec3.ZERO), de = Vec3.atBottomCenterOf(maquina).add(frente.getStepX() * 1.7, 0, frente.getStepZ() * 1.7);
		ficar(de, pessoa.add(0, 1.3, 0));
		palco.conferir(mira(mc -> mc.hitResult instanceof EntityHitResult e && e.getEntity() instanceof PovoEntity), "a mira está nela");
		usar();
		abriu("um clique em quem fotografa");
		tecla(GLFW.GLFW_KEY_ESCAPE);
		if (!abrir())
			return;
		inglesTambem("foto_convite");
		botao("galeto0");
		palco.conferir(palco.esperarAte(20, () -> sessao(s -> true, false)), "ele aparece ao lado");
		palco.conferir(posa(), "e pula para o tapete");
		palco.conferir(sessao(s -> s.testeCorpo().position().distanceTo(Vec3.atBottomCenterOf(tapete)) < 0.05, false), "bem no meio");
		for (Pose p : Pose.DO_ESTUDIO) {
			botao("pose_" + p.id());
			palco.conferirIgual(p, sessao(Sessao::testePose, null), "ele muda de pose");
			palco.esperar(p == Pose.VOANDO ? 24 : 14);
			palco.conferir(sessao(s -> faz(s.testeCorpo(), p), false), "e faz: " + p.id() + " " + sessao(s -> s.testeCorpo().gesto(), ""));
			if (p == Pose.DANCANDO || p == Pose.VOANDO || p == Pose.DORMINDO || p == Pose.BRIGANDO)
				foto("foto_pose_" + p.id());
		}
		botao("pose_cantando");
		palco.esperar(10);
		foto("foto_pose_cantando");
		palco.conferirIgual(Album.VAZIO, doServidor(), "ainda não há foto nenhuma");
		botao("bater");
		palco.conferir(palco.esperarAte(20, () -> !fotografo(p -> p.fala().getString(), "").isEmpty()), "quem fotografa avisa: " + fotografo(p -> p.fala().getString(), ""));
		palco.conferir(palco.esperarAte(60, () -> tem("outra")), "a foto sai");
		inglesTambem("foto_primeira");
		final Foto primeira = doServidor().retratos().get("vagalo");
		palco.conferir(primeira != null && primeira.pose() == Pose.CANTANDO && primeira.fundo().equals(ESTILO) && primeira.cena().isEmpty() && !primeira.lugar().isEmpty(), "ela se cola sozinha: " + primeira);
		botao("outra");
		botao("pose_exibindo");
		palco.esperar(10);
		botao("bater");
		palco.conferir(palco.esperarAte(60, () -> tem("trocar")), "a segunda pergunta");
		inglesTambem("foto_trocar");
		palco.conferirIgual(primeira, doServidor().retratos().get("vagalo"), "a de antes continua no álbum");
		botao("deixar");
		palco.conferirIgual(primeira, doServidor().retratos().get("vagalo"), "deixar é deixar");
		botao("bater");
		palco.esperarAte(60, () -> tem("trocar"));
		botao("trocar");
		palco.conferir(palco.esperarAte(20, () -> doServidor().retratos().get("vagalo").pose() == Pose.EXIBINDO), "e trocar é trocar");
		palco.conferirIgual(3, doServidor().rolo().size(), "as três estão no rolo");
		// o Libelocó não cisca, e quem é chamado em seguida toma o lugar do primeiro
		botao("galeto1");
		palco.conferir(palco.esperarAte(30, () -> sessao(s -> s.testeCorpo().especie(), "").equals("libeloco")), "chamar outro troca quem está no tapete");
		palco.conferir(posa(), "e ele posa");
		palco.conferirIgual(1, plateia(), "só um por vez");
		palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaRetratista t && t.testeToques().containsKey("pose_ciscando")), "a pose que ele não sabe continua na grade");
		Ponteiro.clicar(palco, meio("pose_ciscando"));
		palco.esperar(4);
		palco.conferir(sessao(Sessao::testePose, null) != Pose.CISCANDO, "mas ele não a faz");
		// a máquina de levar
		botao("maquina");
		palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> p.getInventory().contains(i -> i.is(ModItens.MAQUINA_EMPRESTADA)))), "ela empresta uma máquina");
		palco.esperar(3);
		palco.conferir(!tem("maquina") || palco.noCliente(mc -> mc.screen instanceof TelaRetratista), "e a tela continua aberta");
		final int[] la = palco.noCliente(mc -> new int[] { mc.player.getInventory().countItem(ModItens.MAQUINA_EMPRESTADA) });
		palco.conferirIgual(1, la[0], "uma só");
		foto("foto_com_maquina");
		botao("sair");
		palco.conferirIgual("nenhuma", palco.tela(), "Sair fecha");
		vazio("depois de sair");
		// quem se afasta no meio deixa tudo em ordem
		if (abrir()) {
			botao("galeto2");
			palco.conferir(posa(), "outro posa");
			palco.fazerNoServidor(p -> p.teleportTo(praca.getX() + 0.5 + frente.getStepX() * 14, praca.getY() + 1, praca.getZ() + 0.5 + frente.getStepZ() * 14));
			palco.esperar(12);
			palco.conferirIgual("nenhuma", palco.tela(), "longe demais, a tela fecha");
			vazio("quem se afasta");
		}
	}

	/** O corpo está mesmo assim? */
	private static boolean faz(GaloEntity g, Pose p) {
		return switch (p) {
			case DORMINDO -> g.isDormindo();
			case DEITADO -> g.isDeitado();
			case DANCANDO -> g.danca() != GaloEntity.SEM_DANCA;
			case VOANDO -> g.isVoando() && g.getY() % 1 != 0;
			case BRIGANDO -> g.isAggressive();
			case CANTANDO -> g.gesto().equals(GaloEntity.CANTAR) || g.gesto().equals(GaloEntity.CANTO);
			case EXIBINDO -> g.gesto().equals(GaloEntity.EXIBIR);
			case BOCEJANDO -> g.gesto().equals(GaloEntity.BOCEJAR);
			case CISCANDO -> g.gesto().equals("ciscar");
			case OLHANDO -> g.gesto().equals("olhar");
			default -> false;
		};
	}

	/** Os que quase não cabem: a câmera recua até eles entrarem no quadro. */
	private void grandes() {
		final List<String> eles = List.of("cocorak", "frankoco", "quetzalcoco", "wukoco", "cabacoco");
		bando(eles.toArray(String[]::new));
		if (!abrir())
			return;
		for (int i = 0; i < eles.size(); i++) {
			botao("galeto" + i);
			final String e = eles.get(i);
			palco.conferir(palco.esperarAte(40, () -> sessao(s -> s.testeCorpo().especie(), "").equals(e)) && posa(), e + " posa");
			botao("pose_exibindo");
			palco.esperar(40);
			foto("foto_grande_" + e);
		}
		botao("sair");
		vazio("depois dos grandes");
	}

	/** Enquanto é a vez de outra pessoa, a faixa diz para esperar, e as vagas não respondem. */
	private void dois() {
		bando("castoroco");
		final Guardado dela = galeto("axococo", 5);
		palco.fazerNoServidor(p -> {
			final FakePlayer w = FakePlayer.get(p.level(), new GameProfile(new UUID(5, 5), "Wanjiru"));
			w.setPos(la(2, -1, 0));
			EquipeTreinador.gravar(w, new EquipeTreinador(List.of(dela), List.of(), true, true));
			Estudio.testePosar(w, pano, dela.id(), Pose.DANCANDO);
		});
		palco.conferir(posa(), "o da Wanjiru posa");
		if (!abrir())
			return;
		foto("foto_espere");
		Ponteiro.clicar(palco, meio("galeto0"));
		palco.esperar(6);
		palco.conferirIgual("axococo", sessao(s -> s.testeCorpo().especie(), ""), "o dela continua no tapete");
		palco.fazerNoServidor(p -> FakePlayer.get(p.level(), new GameProfile(new UUID(5, 5), "Wanjiru")).setPos(la(30, 0, 0)));
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> mc.level.getBlockEntity(pano) instanceof PanoMemoria m && m.quem() == null)), "ela vai embora e o tapete fica livre");
		palco.esperar(3);
		botao("galeto0");
		palco.conferir(palco.esperarAte(30, () -> sessao(s -> s.testeCorpo().especie(), "").equals("castoroco")), "e o meu sobe");
		botao("sair");
		vazio("no fim");
	}

	/** Uma vila que já existia ganha o seu; ocupado o melhor lugar, vai para o segundo; e, se alguém o tirou, não volta. */
	private void antiga() {
		final BlockPos era = pano;
		palco.fazerNoServidor(p -> AcessoEstudio.deAntes(p.level(), praca));
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(era).isAir() && p.level().getBlockState(maquina).isAir()), "o largo de antes não tem estúdio");
		palco.conferir(achar() && pano.equals(era), "a vila antiga ganha um, no mesmo lugar");
		palco.conferir(palco.esperarAte(1200, () -> fotografo(p -> true, false)), "e alguém vem trabalhar nele");
		palco.fazerNoServidor(p -> {
			AcessoEstudio.deAntes(p.level(), praca);
			p.level().setBlockAndUpdate(tapete, Blocks.HAY_BLOCK.defaultBlockState());
		});
		palco.conferir(achar() && !pano.equals(era), "com um fardo no caminho, ele fica em outro canto: " + pano.toShortString());
		palco.conferir(palco.esperarAte(1200, () -> fotografo(p -> true, false)), "e alguém vem trabalhar nele também");
		palco.fazerNoServidor(p -> {
			p.level().destroyBlock(pano, true);
			p.level().destroyBlock(maquina, true);
		});
		palco.esperar(60);
		palco.conferir(palco.noServidor(p -> PanoBlock.nove(pano, frente).stream().allMatch(b -> p.level().getBlockState(b).isAir())), "tirado, some inteiro e não volta");
		palco.conferirIgual(0, palco.noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, new AABB(pano).inflate(6)).size()), "e o da vila não vira item");
		palco.fazerNoServidor(p -> {
			AcessoEstudio.deAntes(p.level(), praca);
			p.level().removeBlock(PanoBlock.tapete(era, p.level().getBlockState(era).is(PanoBlock.PANO) ? p.level().getBlockState(era).getValue(BlocoDoTerreiro.FACING) : Direction.NORTH), false);
		});
	}

	// ---------------------------------------------------------------- no mato

	private int por(String especie, Papel papel, Vec3 onde, float giro, boolean dourada) {
		return palco.noServidor(p -> {
			final Individuo ind = galeto(especie, 9).individuo();
			final GaloEntity g = GaloEntity.porCopia(p.level(), especie, ind, papel, onde, giro);
			g.setNoAi(true);
			g.setNoGravity(true);
			g.setInvulnerable(true);
			return g.getId();
		});
	}

	private void com(int id, java.util.function.Consumer<GaloEntity> f) {
		palco.fazerNoServidor(p -> {
			if (p.level().getEntity(id) instanceof GaloEntity g)
				f.accept(g);
		});
	}

	private MaquinaEmprestada.NaLente lente() {
		return palco.noCliente(mc -> Visor.testeLente());
	}

	private void levantar() {
		palco.comando("clear @p");
		palco.comando("give @p galetocraft:maquina_emprestada");
		palco.fazerNoCliente(mc -> mc.player.getInventory().setSelectedSlot(0));
		palco.esperar(4);
		usar();
		palco.conferir(palco.noCliente(mc -> Visor.aberto()), "um clique levanta a máquina");
	}

	/** A máquina no olho: o que está no quadro, de longe e aproximando, atrás de um muro, a foto, e como ela se guarda. */
	private void mato() {
		final int vagalo = por("vagalo", Papel.MATO, MATO.add(0, 0, 9), 200, false);
		ficar(MATO, MATO.add(0, 0.5, 9));
		levantar();
		palco.conferir(palco.esperarAte(20, () -> lente().quem() == vagalo), "ele está no quadro: " + lente());
		palco.conferir(!lente().longe() && lente().falta() && lente().cena().isEmpty(), "de perto o bastante, e ainda sem retrato: " + lente());
		palco.conferir(palco.noServidor(MaquinaEmprestada::testeNoOlho), "o servidor sabe");
		visor("foto_visor");
		// de longe
		com(vagalo, g -> g.setPos(MATO.add(0, 0, 26)));
		palco.conferir(palco.esperarAte(20, () -> lente().quem() == vagalo && lente().longe()), "de longe ele sairia pequeno: " + lente());
		usar();
		palco.esperar(10);
		palco.conferirIgual(Album.VAZIO, doServidor(), "e a foto não sai");
		visor("foto_visor_longe");
		for (int i = 0; i < 5; i++) {
			palco.contexto.getInput().scroll(1);
			palco.esperar(2);
		}
		palco.conferir(palco.noCliente(mc -> Visor.zoom()) > 2.9f, "a roda do mouse aproxima: " + palco.noCliente(mc -> Visor.zoom()));
		palco.conferirIgual(0, palco.noCliente(mc -> mc.player.getInventory().getSelectedSlot()), "sem trocar de item");
		palco.conferir(palco.esperarAte(20, () -> !lente().longe()), "e aí ele cabe: " + lente());
		palco.esperar(10);
		visor("foto_visor_zoom");
		palco.esperar(16);
		usar();
		palco.conferir(palco.esperarAte(20, () -> doServidor().retratos().containsKey("vagalo")), "a foto sai");
		final Foto f = doServidor().retratos().get("vagalo");
		palco.conferir(f != null && NO_MATO.contains(f.pose()) && f.fundo().equals("campo") && f.nome().isEmpty() && f.lugar().equals("biome.minecraft.plains"), "com o que ela viu: " + f);
		palco.esperar(12);
		visor("foto_visor_saiu");
		palco.conferir(palco.esperarAte(20, () -> !lente().falta()), "agora o retrato dele não falta mais");
		palco.conferir(palco.noServidor(p -> !GerenciadorRinhas.emRinha(p) && p.level().getEntity(vagalo) != null), "sem luta, e ele continua lá");
		// atrás de um muro
		palco.comando("fill 895 -60 50 906 -56 50 minecraft:stone_bricks");
		palco.conferir(palco.esperarAte(20, () -> lente().quem() < 0), "atrás de um muro não há foto");
		visor("foto_visor_ninguem");
		palco.comando("fill 895 -60 50 906 -56 50 minecraft:air");
		// guardar
		palco.contexto.getInput().holdKeyFor((Options o) -> o.keyShift, 3);
		palco.esperar(3);
		palco.conferir(!palco.noCliente(mc -> Visor.aberto()) && !palco.noServidor(MaquinaEmprestada::testeNoOlho), "quem se agacha guarda a máquina");
		usar();
		palco.conferir(palco.noCliente(mc -> Visor.aberto()), "e outro clique a levanta de novo");
		palco.fazerNoCliente(mc -> mc.player.getInventory().setSelectedSlot(3));
		palco.esperar(3);
		palco.conferir(!palco.noCliente(mc -> Visor.aberto()), "trocar de item guarda também");
		palco.fazerNoCliente(mc -> mc.player.getInventory().setSelectedSlot(0));
		palco.esperar(3);
		usar();
		tecla(GLFW.GLFW_KEY_E);
		palco.conferir(!palco.noCliente(mc -> Visor.aberto()), "e abrir a mochila também: " + palco.tela());
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(4);
		// um galeto ao alcance da mão: com a máquina na mão, o clique é da foto
		com(vagalo, g -> g.setPos(MATO.add(0, 0, 2.2)));
		ficar(MATO, MATO.add(0, 0.4, 2.2));
		palco.conferir(mira(mc -> mc.hitResult instanceof EntityHitResult), "ele está ao alcance da mão");
		usar();
		palco.conferir(palco.noCliente(mc -> Visor.aberto()) && !palco.noServidor(GerenciadorRinhas::emRinha), "clicar nele levanta a máquina, sem lutar");
		palco.contexto.getInput().holdKeyFor((Options o) -> o.keyShift, 3);
		palco.esperar(3);
	}

	/** O visor como quem joga o vê. */
	private void visor(String nome) {
		Ponteiro.telaGrande(palco, () -> {
			palco.esperar(4);
			palco.foto(nome);
		});
	}

	private static final Vec3 ALI = MATO.add(0, 0, 6);
	/** O que um galeto parado no mato pode estar fazendo: às vezes ele canta ou cisca sozinho. */
	private static final Set<Pose> NO_MATO = Set.of(Pose.OLHANDO, Pose.CANTANDO, Pose.CISCANDO, Pose.BOCEJANDO);

	/** As doze, uma por uma: o momento acontece no mundo, a máquina o reconhece e a foto vai para o lugar dela no álbum. */
	private void cenas() {
		cena(Cena.SONO, 6000, "castoroco", Papel.MORADOR, g -> g.setDormindo(true));
		cena(Cena.PAR, 6000, "pirococo", Papel.PLATEIA, g -> g.dancar(GaloEntity.DANCA_PAR));
		cena(Cena.LUZ, 18000, "vagalo", Papel.MATO, g -> {});
		cena(Cena.TRABALHO, 6000, "cabacoco", Papel.COMPANHIA, g -> g.trabalhar(Talento.OBRA));
		cena(Cena.AURORA, 23300, "taturico", Papel.MATO, GaloEntity::cantar);
		cena(Cena.REVOADA, 6000, "libeloco", Papel.VIAJANTE, g -> {});
		cena(Cena.AMIZADE, 6000, "mariposoco", Papel.MORADOR, g -> {});
		cena(Cena.BANHO, 6000, "axococo", Papel.MATO, g -> {});
		cena(Cena.NO_AR, 6000, "cocorion", Papel.MATO, g -> {
			g.voar(true);
			g.tocar("olhar"); // olha em volta no ar: continua sendo um voo
		});
		cena(Cena.CARA, 6000, "wukoco", Papel.CHEFE, g -> {});
		cena(Cena.SERENATA, 18000, "sirenoco", Papel.MATO, GaloEntity::cantar);
		cena(Cena.NEVE, 6000, "renacoco", Papel.MATO, g -> {});
		palco.conferirIgual(12, doServidor().cenas().size(), "as doze estão no álbum");
		palco.contexto.getInput().holdKeyFor((Options o) -> o.keyShift, 3);
		palco.esperar(3);
		palco.fazerNoCliente(mc -> mc.setScreen(TelaAlbum.teste("cenas", null, false)));
		palco.esperar(3);
		inglesTambem("foto_album_cenas");
		for (Cena c : Cena.values()) { // aberta, ela conta onde foi
			if (c != Cena.AMIZADE && c != Cena.SERENATA)
				continue;
			botao("cena_" + c.id());
			foto("foto_aberta_" + c.id());
			botao("voltar");
		}
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private void cena(Cena c, int hora, String especie, Papel papel, java.util.function.Consumer<GaloEntity> faz) {
		palco.semNinguem();
		palco.fazerNoServidor(p -> p.level().getEntitiesOfClass(PovoEntity.class, new AABB(BlockPos.containing(ALI)).inflate(12)).forEach(Entity::discard));
		palco.comando("time set " + hora);
		palco.comando("fill 895 -61 40 906 -61 52 minecraft:grass_block");
		palco.comando("fill 895 -60 42 906 -58 52 minecraft:air");
		if (c == Cena.BANHO)
			palco.comando("fill 898 -61 45 902 -61 49 minecraft:water");
		if (c == Cena.NEVE)
			palco.comando("fill 896 -60 44 904 -60 50 minecraft:snow");
		final int id = por(especie, papel, ALI.add(0, c == Cena.BANHO ? -0.6 : c == Cena.NO_AR ? 1 : 0, 0), 215, false);
		if (c == Cena.PAR)
			com(por("cocorrego", papel, ALI.add(1.7, 0, 0.3), 145, false), faz);
		if (c == Cena.AMIZADE)
			palco.fazerNoServidor(p -> Vitrines.gente((ServerLevel) p.level(), Oficio.MORADOR, 7, ALI.add(-1.5, 0, 0), 180));
		ficar(MATO, ALI.add(0, 0.6, 0));
		if (!palco.noCliente(mc -> Visor.aberto()))
			levantar();
		palco.esperar(18);
		com(id, faz);
		palco.conferir(palco.esperarAte(24, () -> lente().quem() == id && lente().cena().equals(Optional.of(c))), "a máquina reconhece " + c.id() + ": " + lente());
		if (c == Cena.LUZ || c == Cena.PAR || c == Cena.BANHO)
			visor("foto_cena_" + c.id());
		com(id, g -> {
			if (c == Cena.AURORA || c == Cena.SERENATA || c == Cena.TRABALHO)
				faz.accept(g);
		});
		palco.esperar(3);
		usar();
		palco.conferir(palco.esperarAte(20, () -> doServidor().cenas().containsKey(c)), "e a foto vai para o lugar dela");
		final Foto f = doServidor().cenas().get(c);
		palco.log(c.id() + ": " + f);
		if (c == Cena.PAR)
			palco.conferirIgual("cocorrego", f == null ? "" : f.outro(), "com o par");
		if (c == Cena.AMIZADE)
			palco.conferirIgual("morador_7", f == null ? "" : f.outro(), "com a pessoa");
		if (c == Cena.NEVE)
			palco.conferirIgual("neve", f == null ? "" : f.fundo(), "e a neve do chão aparece na foto");
		palco.esperar(8);
		if (c == Cena.SONO)
			visor("foto_aviso_cena");
		palco.esperar(10);
	}

	// ---------------------------------------------------------------- o álbum

	private Foto deProva(String especie, int i) {
		final List<String> terras = List.of("edo", "nilo", "kassena", "andes", "estepe", "amanha", "selva", "savana", "montanha", "beira_mar", "florada", "mata");
		return new Foto(especie, Pose.DO_ESTUDIO.get(i % Pose.DO_ESTUDIO.size()), terras.get(i % terras.size()), Foto.Hora.values()[(i + 1) % 4], i % 7 == 3 ? Foto.Clima.CHUVA : Foto.Clima.LIMPO, i % 6 == 0,
				i % 5 == 0 ? "Trovão" : "", "biome.minecraft.plains", 3 + i, Optional.empty(), "");
	}

	/** As folhas do álbum vazio, pela metade e cheio; a foto aberta; trocar o retrato por uma do rolo; e a moldura que a página cheia dá. */
	private void album() {
		MapaCena.conhece(palco, "vagalo", "taturico", "castoroco", "frankoco", "axococo");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaCaderneta()));
		palco.esperar(5);
		foto("foto_orelha");
		palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaCaderneta t && t.testeToque("orelha.album") == null), "sem foto nenhuma, o Galetário ainda não tem a orelha do álbum");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaAlbum()));
		palco.esperar(3);
		palco.conferirIgual("retratos", folha(), "o álbum abre nos retratos: " + palco.tela());
		inglesTambem("foto_album_vazio");
		botao("depois");
		palco.conferirIgual("retratos2", folha(), "a seta passa para os retratos que não couberam na primeira folha");
		foto("foto_album_vazio2");
		botao("depois");
		palco.conferirIgual("retratos3", folha(), "e para as Lendas, que ficam sozinhas na última");
		foto("foto_album_vazio3");
		botao("depois");
		palco.conferirIgual("cenas", folha(), "a seta passa para as cenas");
		botao("depois");
		palco.conferirIgual("rolo", folha(), "e para as últimas fotos");
		inglesTambem("foto_album_rolo_vazio");
		palco.conferir(!tem("depois"), "que é a última folha");
		Ponteiro.clicar(palco, meio("moldura_barro"));
		palco.esperar(4);
		palco.conferirIgual(Moldura.PAPEL, doServidor().moldura(), "moldura que não se ganhou não se põe");
		final List<String> todas = palco.noServidor(p -> {
			final java.util.ArrayList<String> l = new java.util.ArrayList<>();
			DadosGaletocraft.get().especies().forEach(e -> l.add(e.id()));
			return l;
		});
		for (int i = 0; i < 7; i++) {
			final int n = i;
			palco.fazerNoServidor(p -> Estudio.testeRevelar(p, deProva(todas.get(n * 3 % 12), n)));
		}
		palco.esperar(5);
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		foto("foto_album_rolo");
		botao("antes");
		botao("antes");
		botao("antes");
		botao("antes");
		foto("foto_album_metade");
		for (int i = 0; i < todas.size(); i++) {
			final int n = i;
			palco.fazerNoServidor(p -> Estudio.testeRevelar(p, deProva(todas.get(n), n)));
		}
		palco.esperar(5);
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		foto("foto_album_cheio");
		palco.conferir(doServidor().ganhou(Moldura.PALHA) && doServidor().ganhou(Moldura.BARRO) && doServidor().ganhou(Moldura.LACA) && doServidor().ganhou(Moldura.CASCA) && doServidor().ganhou(Moldura.NOITE) && !doServidor().ganhou(Moldura.MOSAICO), "as cinco páginas de retratos cheias dão cinco molduras");
		botao("depois");
		foto("foto_album_cheio2");
		botao("depois");
		foto("foto_album_cheio3");
		botao("depois");
		botao("depois");
		botao("moldura_barro");
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> Album.de(mc.player).moldura()) == Moldura.BARRO), "a de barro pintado se põe com um toque");
		inglesTambem("foto_album_molduras");
		// trocar o retrato por uma do rolo
		final Foto nova = new Foto("wukoco", Pose.VOANDO, "montanha", Foto.Hora.TARDE, Foto.Clima.LIMPO, true, "Relâmpago", "biome.minecraft.stony_peaks", 41, Optional.of(Cena.NO_AR), "");
		palco.fazerNoServidor(p -> Estudio.testeRevelar(p, nova));
		palco.esperar(5);
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		botao("rolo_0");
		palco.conferirIgual("foto", folha(), "um toque abre a foto");
		inglesTambem("foto_aberta");
		palco.conferir(!tem("na_cena") && tem("no_retrato"), "a cena já é ela; o retrato ainda é outro");
		botao("no_retrato");
		palco.conferir(palco.esperarAte(20, () -> doServidor().retratos().get("wukoco").equals(nova.semCena())), "agora o retrato é ela");
		palco.esperar(4);
		palco.conferir(!tem("no_retrato"), "e o botão some");
		foto("foto_aberta_colada");
		tecla(GLFW.GLFW_KEY_ESCAPE);
		palco.conferirIgual("rolo", folha(), "Esc fecha a foto");
		tecla(GLFW.GLFW_KEY_ESCAPE);
		palco.conferirIgual("nenhuma", palco.tela(), "e outro Esc, o álbum");
		palco.conferir(palco.noCliente(mc -> Fotos.testeProntas()) <= 72, "sem guardar imagens demais: " + palco.noCliente(mc -> Fotos.testeProntas()));
	}

	private String folha() {
		return palco.noCliente(mc -> mc.screen instanceof TelaAlbum t ? t.testeFolha() : "");
	}

	// ---------------------------------------------------------------- com o mundo fechado no meio

	private static BlockPos aPraca, oPano;
	private static Album oAlbum;

	@Override
	public void antesDeFechar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule minecraft:advance_time false");
		palco.limpar();
		praca = VilaCena.erguer(palco, TAMANHO, ESTILO, 1200, 40).praca();
		if (!preparar())
			return;
		bando("vagalo", "castoroco");
		if (abrir()) {
			botao("galeto0");
			posa();
			botao("bater");
			palco.conferir(palco.esperarAte(60, () -> tem("outra")), "uma foto no álbum");
			botao("outra");
			botao("galeto1");
			palco.conferir(palco.esperarAte(30, () -> sessao(s -> s.testeCorpo().especie(), "").equals("castoroco")) && posa(), "e outro galeto no tapete quando o mundo fecha");
		}
		aPraca = praca;
		oPano = pano;
		oAlbum = doServidor();
		palco.conferirIgual(1, oAlbum.retratos().size(), "um retrato");
	}

	@Override
	public void depoisDeAbrir(Palco palco) {
		this.palco = palco;
		praca = aPraca;
		palco.chegar();
		palco.esperar(40);
		palco.conferirIgual(oAlbum, doServidor(), "o álbum é o mesmo");
		palco.conferir(achar() && pano.equals(oPano), "o estúdio está no mesmo lugar");
		palco.conferirIgual(ESTILO, palco.noServidor(p -> ((PanoMemoria) p.level().getBlockEntity(pano)).fundo()), "com a mesma pintura");
		vazio("ao reabrir");
		palco.conferir(palco.esperarAte(1200, () -> fotografo(p -> true, false)), "e alguém volta a trabalhar nele");
		if (abrir()) {
			botao("galeto1");
			palco.conferir(posa(), "e se posa de novo");
			botao("sair");
		}
		arrumar();
	}
}
