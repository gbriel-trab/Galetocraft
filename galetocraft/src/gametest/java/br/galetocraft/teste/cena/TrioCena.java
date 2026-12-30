package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.IntStream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.evento.TrioNaTela;
import br.galetocraft.client.tela.TelaBase;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.evento.CenaDoTrio;
import br.galetocraft.evento.Trio;
import br.galetocraft.evento.Trio.Caso;
import br.galetocraft.evento.Trio.Vez;
import br.galetocraft.evento.TrioRegras;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mundo.Calendario;
import br.galetocraft.mundo.Dia;
import br.galetocraft.rinha.EventosRinha.Fim;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Plano;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.teste.mixin.ChatAcesso;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.AcessoVilas;
import br.galetocraft.vila.Celeiro;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * "Sumiu o milho!", no jogo de verdade: quem cuida do celeiro chama, a conversa, o grão no chão, os três no esconderijo contando o plano, a
 * luta, a fuga aos tropeços, a volta à vila com o prêmio, os oito planos, a derrota (sozinha e com mais alguém tentando) e o dia que acaba.
 * Com GALETO_MUNDO=inteiro, se a trilha dá certo nas vilas que nascem com o terreno. GALETO_REABRE=Trio fecha o mundo no meio dela.
 * GALETO_TRIO=chamado,rastro,luta,planos,perde,dois,fim roda só algumas partes; GALETO_ESTILO diz de que povo é a vila.
 */
public final class TrioCena implements CenaNoJogo, Reabre {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_TRIO", "").split(","));
	private static final String ESTILO = System.getenv().getOrDefault("GALETO_ESTILO", "andes"), TAMANHO = System.getenv().getOrDefault("GALETO_TAMANHO", "vila");
	private static final GameProfile AMIGA = new GameProfile(UUID.nameUUIDFromBytes("amiga do trio".getBytes()), "Wanjiru");
	private static final int PEDACOS = 8;
	private Palco palco;
	private BlockPos praca;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule minecraft:advance_time false");
		if (palco.noServidor(p -> p.level().getServer().getWorldData().worldGenOptions().generateStructures() && p.level().getChunkSource().getGenerator().getBiomeSource().possibleBiomes().size() > 1)) {
			mundo();
			return;
		}
		palco.limpar();
		VilaCena.desenharLonge(palco, PEDACOS);
		praca = VilaCena.erguer(palco, TAMANHO, ESTILO, 1200, 40).praca();
		parte("chamado", this::chamado);
		parte("rastro", this::rastro);
		parte("luta", this::luta);
		parte("planos", this::planos);
		parte("perde", this::perde);
		parte("dois", this::dois);
		parte("fim", this::fim);
		arrumar();
		palco.fazerNoServidor(p -> Trofeus.testePor(p, List.of()));
		palco.comando("clear @p");
		palco.comando("gamerule minecraft:advance_time true");
		palco.limpar();
	}

	private void arrumar() {
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoServidor(p -> {
			Trio.testeEsquecer(p.level());
			Recados.testeEsquecer(p);
		});
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		if (preparar())
			acao.run();
	}

	/** De manhã no largo, num dia do Trio, com o celeiro vazio e quem cuida dele na rua. */
	private boolean preparar() {
		arrumar();
		palco.comando("gamemode survival @p");
		palco.comando("clear @p");
		palco.bando("cocorak:40", "cocorrego:40", "esporoco:40", "pirococo:40", "cocorion:40");
		palco.fazerNoServidor(p -> Trofeus.testePor(p, List.of()));
		noLargo();
		ateODia();
		boolean ha = false;
		for (int i = 0; i < 14 && !ha; i++) {
			Relogio.acelerar(palco, 100);
			ha = caso() != null && palco.noServidor(p -> Celeiro.naRua(p.level(), caso(p.level()).guarda())) != null;
		}
		palco.conferir(ha, "o celeiro amanheceu vazio, e há a quem perguntar");
		return ha;
	}

	/** De manhã, num dia do Trio. Acertar o relógio já conta como outro dia: por isso vem antes. */
	private void ateODia() {
		palco.comando("time set 1000");
		palco.esperar(30);
		for (int i = 0; i < 12 && palco.noServidor(p -> Calendario.hoje(p.level())) != Calendario.Evento.TRIO; i++)
			umDia();
		palco.conferirIgual(Calendario.Evento.TRIO, palco.noServidor(p -> Calendario.hoje(p.level())), "é dia do Trio");
	}

	private void umDia() {
		final long hoje = palco.noServidor(p -> Dia.hoje(p.level()));
		palco.comando("time add 24000");
		palco.esperarAte(60, () -> palco.noServidor(p -> Dia.hoje(p.level())) > hoje);
	}

	// ---------------------------------------------------------------- o que as partes repetem

	private void noLargo() {
		palco.comando("tp @p " + praca.getX() + " " + (praca.getY() + 1) + " " + praca.getZ());
		palco.chegar();
	}

	private Caso caso(net.minecraft.server.level.ServerLevel m) {
		return Trio.testeCasos(m).stream().filter(c -> c.praca().equals(praca)).findFirst().orElse(null);
	}

	private Caso caso() {
		return palco.noServidor(p -> caso(p.level()));
	}

	private Vez vez() {
		return palco.noServidor(p -> caso(p.level()) == null ? null : caso(p.level()).vez(p));
	}

	private <T> T nela(Function<PovoEntity, T> f) {
		return palco.noServidor(p -> f.apply(Celeiro.naRua(p.level(), caso(p.level()).guarda())));
	}

	private <T> T neles(Function<CenaDoTrio, T> f, T semCena) {
		return palco.noServidor(p -> Trio.testeCena(praca) == null ? semCena : f.apply(Trio.testeCena(praca)));
	}

	private String fase() {
		return neles(CenaDoTrio::testeFase, "");
	}

	private static String chave(PovoEntity e) {
		return e != null && e.fala().getContents() instanceof TranslatableContents t ? t.getKey().replace("galetocraft.", "") : "";
	}

	private int montes() {
		return palco.noCliente(mc -> TrioNaTela.testeMontes()[0]);
	}

	private boolean naConversa(String trecho) {
		return palco.noCliente(mc -> ((ChatAcesso) mc.gui.getChat()).galetocraft$linhas().stream().anyMatch(m -> m.content().getString().contains(trecho)));
	}

	private void limparConversa() {
		palco.fazerNoCliente(mc -> {
			mc.gui.getChat().clearMessages(true);
			mc.getToastManager().clear();
		});
	}

	private int quantos(String item) {
		return palco.noServidor(p -> p.getInventory().countItem(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(item))));
	}

	private void foto(String nome) {
		Ponteiro.telaGrande(palco, () -> {
			if (!palco.tela().equals("nenhuma")) // o ponteiro parado no meio da tela abre a dica do que está embaixo
				palco.contexto.getInput().setCursorPos(2, 2);
			palco.esperar(3);
			palco.foto(nome);
		});
	}

	/** Aqui em pé, com o olho ali. */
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

	/** A tantos blocos de quem cuida do celeiro, do lado do meio do largo. */
	private void pertoDela(double longe) {
		final Vec3[] v = nela(e -> {
			Vec3 d = Vec3.atBottomCenterOf(praca).subtract(e.position()).multiply(1, 0, 1);
			d = d.length() < 0.5 ? new Vec3(1, 0, 0) : d.normalize();
			return new Vec3[] { e.position().add(d.scale(longe)), e.getEyePosition() };
		});
		ficar(new Vec3(v[0].x, praca.getY() + 1, v[0].z), v[1]);
	}

	private void clicarNela() {
		final int id = nela(Entity::getId);
		palco.fazerNoCliente(mc -> mc.gameMode.interact(mc.player, mc.level.getEntity(id), InteractionHand.MAIN_HAND));
		palco.esperar(5);
	}

	private void botao(String nome) {
		palco.esperarAte(20, () -> palco.noCliente(mc -> mc.screen instanceof TelaBase t && t.testeToque(nome) != null));
		Ponteiro.clicar(palco, palco.noCliente(mc -> mc.screen instanceof TelaBase t && t.testeToque(nome) != null ? t.testeToque(nome) : new double[] { 1, 1 }));
		palco.esperar(4);
	}

	/** Ela está no largo, parada, e a pessoa ao lado. */
	private void achar() {
		palco.conferir(palco.esperarAte(300, () -> {
			Relogio.acelerar(palco, 40);
			return palco.noServidor(p -> Celeiro.noLargo(p.level(), praca, caso(p.level()).guarda())) && nela(e -> e.getNavigation().isDone());
		}), "quem cuida do celeiro espera no largo: " + nela(e -> e.position().toString()));
		pertoDela(2.6);
	}

	private boolean aceitar() {
		achar();
		clicarNela();
		palco.conferirIgual("TelaConversa", palco.tela(), "clicar nela abre a conversa do celeiro");
		botao("vou");
		palco.conferirIgual(Vez.FOI, vez(), "vai atrás deles");
		return vez() == Vez.FOI;
	}

	/** Um ponto da trilha, contado do fim, e outro mais perto deles para onde olhar. */
	private Vec3 naTrilha(double antes) {
		final List<BlockPos> t = caso().trilha();
		return Vec3.atBottomCenterOf(t.get(Math.max(0, t.size() - 1 - (int) Math.round(antes / 3))));
	}

	/** Chega a tantos blocos deles, pela trilha. */
	private boolean chegar(double longe) {
		final Vec3 la = Vec3.atBottomCenterOf(caso().esconderijo());
		ficar(naTrilha(longe), la.add(0, 1.2, 0));
		palco.chegar();
		return palco.esperarAte(200, () -> neles(c -> c.testeGente().size() == 3 && c.testeGaletos().size() == 3, false));
	}

	/** Ouve o plano até a tela abrir. Devolve o que se ouviu, na ordem. */
	private List<String> ouvir() {
		final List<String> ouviu = new ArrayList<>();
		int juntos = 0;
		for (int i = 0; i < 90 && !palco.tela().equals("TelaTrio"); i++) {
			palco.esperar(5);
			final List<String> agora = neles(c -> c.testeGente().stream().map(TrioCena::chave).filter(k -> !k.isEmpty()).toList(), List.of());
			juntos = Math.max(juntos, agora.size());
			agora.stream().filter(k -> !ouviu.contains(k)).forEach(ouviu::add);
		}
		palco.conferir(juntos == 1, "um fala de cada vez (" + juntos + ")");
		palco.conferirIgual("TelaTrio", palco.tela(), "depois das três frases a tela do plano abre sozinha");
		return ouviu;
	}

	/** Da tela do plano para a Rinha. */
	private boolean lutar() {
		botao("lutar");
		palco.esperarAte(200, () -> palco.tela().equals("TelaRinha"));
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaRinha t)
				t.fecharBoasVindas();
		});
		final boolean comecou = LutaDeTeste.suaVez(palco);
		palco.conferir(comecou, "a Rinha começa: " + palco.tela());
		return comecou;
	}

	private void acabarACena() {
		palco.conferir(palco.esperarAte(900, () -> palco.noServidor(p -> !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p))), "a Rinha acabou");
		semNome();
	}

	/** Se a Torcida gritou um nome de guerra, a pessoa responde que não: fechada sem resposta, a tela dele voltaria no meio da cena. */
	private void semNome() {
		if (palco.esperarAte(50, () -> palco.tela().equals("TelaNome")))
			botao("nome.recusar");
	}

	/** A fuga inteira: quantas vezes alguém caiu, e a que distância cada um estava quando sumiu. */
	private void fuga(String foto) {
		palco.conferir(palco.esperarAte(500, () -> fase().equals("FOGEM")), "e fogem (" + fase() + ")");
		final Vec3 la = Vec3.atBottomCenterOf(caso().esconderijo());
		final Set<Integer> caidos = new LinkedHashSet<>();
		final List<Integer> tombos = new ArrayList<>();
		double longe = 0;
		boolean fotografou = false;
		int ticks = 0;
		for (; ticks < 400 && !fase().isEmpty(); ticks += 4) {
			palco.esperar(4);
			final List<Vec3> onde = neles(c -> c.testeGente().stream().map(Entity::position).toList(), List.of());
			final List<Boolean> caiu = neles(c -> c.testeGente().stream().map(PovoEntity::caido).toList(), List.of());
			for (int i = 0; i < caiu.size(); i++)
				if (!caiu.get(i))
					caidos.remove(i);
				else if (caidos.add(i))
					tombos.add(i);
			for (Vec3 v : onde)
				longe = Math.max(longe, v.distanceTo(la));
			if (!fotografou && !caidos.isEmpty()) {
				fotografou = true;
				palco.esperar(8);
				final Vec3[] quem = neles(c -> new Vec3[] { c.testeGente().get(caidos.iterator().next()).position(), c.testeGente().get(caidos.iterator().next()).getForward() }, new Vec3[] { la, la });
				final Vec3 frente = quem[1].multiply(1, 0, 1).normalize(), lado = new Vec3(-frente.z, 0, frente.x);
				palco.comando("tick freeze");
				palco.comando("gamemode creative @p");
				palco.fazerNoCliente(mc -> mc.options.hideGui = true);
				Ponteiro.telaGrande(palco, () -> {
					VilaCena.olhar(palco, quem[0].add(lado.scale(4.2)).add(frente.scale(1.5)).add(0, 1.7, 0), quem[0].add(frente.scale(0.7)).add(0, 0.5, 0));
					palco.esperar(8);
					palco.foto(foto);
				});
				palco.fazerNoCliente(mc -> mc.options.hideGui = false);
				palco.comando("gamemode survival @p");
				palco.comando("tick unfreeze");
			}
		}
		palco.conferirIgual(List.of(1, 2, 1), tombos, "Otto cai duas vezes, Ndidi uma, Shirin nenhuma");
		palco.conferir(longe > 15, String.format(Locale.ROOT, "correm para longe: %.0f blocos", longe));
		palco.conferirIgual("", fase(), "e somem em " + ticks + " ticks");
		palco.conferirIgual(0L, palco.noServidor(p -> p.level().getEntitiesOfClass(PovoEntity.class, p.getBoundingBox().inflate(90), e -> CenaDoTrio.CARAS.contains(e.cara())).stream().count()), "ninguém fica para trás");
	}

	// ---------------------------------------------------------------- o pedido

	private void chamado() {
		final Caso c = caso();
		palco.log(String.format(Locale.ROOT, "%s, %s: %s; plano %s; %d pontos de trilha até %s", ESTILO, nela(e -> e.getName().getString() + " (" + e.cara() + ", " + e.oficio() + ")"),
				Trio.grao(ESTILO).getString(), c.plano().id(), c.trilha().size(), c.esconderijo().toShortString()));
		palco.conferir(naConversa(Textos.s("trio.hoje")), "de manhã, uma linha na conversa");
		palco.conferir(palco.esperarAte(300, () -> {
			Relogio.acelerar(palco, 40);
			return palco.noServidor(p -> Celeiro.noLargo(p.level(), praca, caso(p.level()).guarda()));
		}), "ela vai para o largo");
		limparConversa();
		pertoDela(6);
		palco.conferir(palco.esperarAte(700, () -> nela(TrioCena::chave).startsWith("trio.chama")), "ela chama quem passa: " + nela(e -> e.fala().getString()));
		foto("1_chama");
		achar();
		clicarNela();
		palco.conferirIgual("TelaConversa", palco.tela(), "clicar nela abre a conversa do celeiro");
		foto("1_tela");
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(3);
		palco.conferirIgual(null, vez(), "fechar sem responder não é um não");
		clicarNela();
		botao("hoje_nao");
		palco.conferirIgual("nenhuma", palco.tela(), "a tela fecha");
		palco.conferirIgual(Vez.HOJE_NAO, vez(), "hoje não também é resposta");
		palco.conferirIgual("trio.hoje_nao", nela(TrioCena::chave), "e ela entende: " + nela(e -> e.fala().getString()));
		palco.conferirIgual(0, montes(), "sem rastro no chão");
		pertoDela(5);
		boolean outra = false;
		for (int i = 0; i < 12; i++) {
			Relogio.acelerar(palco, 60);
			outra |= nela(TrioCena::chave).startsWith("trio.chama");
		}
		palco.conferir(!outra, "e não chama mais hoje");
		achar();
		clicarNela();
		palco.conferir(!palco.tela().equals("TelaConversa"), "nem pergunta de novo");
	}

	// ---------------------------------------------------------------- o grão no chão

	private void rastro() {
		if (!aceitar())
			return;
		palco.conferirIgual("trio.onde", nela(TrioCena::chave), "ela diz de que lado: " + nela(e -> e.fala().getString()));
		final Caso c = caso();
		double anda = 0;
		for (int i = 1; i < c.trilha().size(); i++)
			anda += Vec3.atLowerCornerOf(c.trilha().get(i)).distanceTo(Vec3.atLowerCornerOf(c.trilha().get(i - 1)));
		palco.conferir(anda >= 58 && anda <= 122, String.format(Locale.ROOT, "a trilha tem %.0f blocos", anda));
		palco.conferir(palco.esperarAte(20, () -> montes() > anda(c) / TrioRegras.N.grao() * 0.9), montes() + " montinhos");
		palco.conferirIgual(c.praca(), palco.noServidor(p -> Vilas.daqui(p.level(), c.praca())).praca(), "a trilha é desta vila");
		limparConversa();
		final Vec3 porta = Vec3.atBottomCenterOf(c.trilha().getFirst()), adiante = Vec3.atBottomCenterOf(c.trilha().get(5)), dentro = porta.subtract(adiante).normalize();
		ficar(porta.add(dentro.scale(3)), adiante);
		palco.chegar();
		palco.esperar(30);
		foto("2_da_porteira");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		Ponteiro.telaGrande(palco, () -> {
			palco.comando("gamemode creative @p");
			final Vec3 meio = Vec3.atBottomCenterOf(c.trilha().get(c.trilha().size() / 2));
			VilaCena.olhar(palco, meio.add(dentro.scale(30)).add(0, 26, 0), meio);
			palco.esperar(40);
			palco.foto("2_do_alto");
			palco.comando("gamemode survival @p");
		});
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		int falhas = 0;
		for (int i = 0; i < c.trilha().size() - 6; i += 6) {
			ficar(Vec3.atBottomCenterOf(c.trilha().get(i)), Vec3.atBottomCenterOf(c.trilha().get(i + 6)));
			palco.esperar(12);
			falhas += palco.noCliente(mc -> TrioNaTela.testeNoAr(24));
		}
		palco.conferirIgual(0, falhas, "de perto, todo montinho acha o chão");
		palco.fazerNoCliente(mc -> mc.player.setXRot(50));
		palco.esperar(3);
		foto("2_de_perto");
	}

	private static double anda(Caso c) {
		return IntStream.range(1, c.trilha().size()).mapToDouble(i -> Vec3.atLowerCornerOf(c.trilha().get(i)).distanceTo(Vec3.atLowerCornerOf(c.trilha().get(i - 1)))).sum();
	}

	// ---------------------------------------------------------------- do esconderijo à entrega

	private void luta() {
		if (!aceitar())
			return;
		palco.conferirIgual("", fase(), "de longe, ninguém no esconderijo");
		palco.conferir(chegar(60), "eles aparecem quando a pessoa ainda está longe");
		final String plano = caso().plano().id();
		chegar(18);
		palco.esperar(60);
		final Vec3 la = Vec3.atBottomCenterOf(caso().esconderijo());
		palco.conferirIgual("ESPERAM", fase(), "a 18 blocos eles ainda não viram ninguém");
		final List<Vec3> onde = neles(c -> java.util.stream.Stream.concat(c.testeGente().stream(), c.testeGaletos().stream()).map(Entity::position).toList(), List.of());
		palco.conferir(onde.stream().allMatch(v -> v.distanceTo(la) < 4.5 && Math.abs(v.y - la.y) < 0.6), "os seis em volta do esconderijo, no chão: " + onde);
		double junto = 99;
		for (int i = 0; i < onde.size(); i++)
			for (int k = 0; k < i; k++)
				junto = Math.min(junto, onde.get(i).distanceTo(onde.get(k)));
		palco.conferir(junto > 1.1, String.format(Locale.ROOT, "ninguém em cima de ninguém: %.1f", junto));
		palco.conferirIgual(TrioRegras.N.galetos(), neles(c -> c.testeGaletos().stream().map(GaloEntity::especie).toList(), List.of()), "com os três galetos");
		Ponteiro.telaGrande(palco, () -> {
			final Vec3 vem = naTrilha(9).subtract(la).multiply(1, 0, 1).normalize();
			VilaCena.olhar(palco, la.add(vem.scale(11.2)).add(0, 2, 0), la.add(0, 1, 0));
			palco.fazerNoCliente(mc -> mc.options.hideGui = true);
			palco.esperar(12);
			palco.foto("3_os_tres");
			palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		});
		ficar(la.add(naTrilha(8).subtract(la).multiply(1, 0, 1).normalize().scale(6)), la.add(0, 1.4, 0));
		palco.conferir(palco.esperarAte(60, () -> fase().equals("CONTAM")), "de perto eles veem a pessoa (" + fase() + ")");
		limparConversa();
		palco.esperar(30);
		foto("3_contam");
		palco.conferirIgual(List.of("trio.plano." + plano + ".1", "trio.plano." + plano + ".2", "trio.plano." + plano + ".3"), ouvir(), "os três contam o plano");
		foto("3_tela");
		if (!lutar())
			return;
		palco.conferirIgual("LUTAM", fase(), "");
		palco.conferirIgual(0, neles(c -> c.testeGaletos().size(), -1), "os galetos deles não aparecem em dois lugares");
		foto("3_rinha");
		Ponteiro.telaGrande(palco, () -> {
			Olhar.deFora(palco, 25, 16, 11);
			palco.foto("3_rinha_de_fora");
			Olhar.deDentro(palco);
		});
		LutaDeTeste.ateOFim(palco, true);
		palco.conferirIgual(Vez.VENCEU, vez(), "venceu");
		palco.conferirIgual(0, montes(), "o rastro some");
		palco.conferir(palco.esperarAte(900, () -> neles(c -> c.testeGente().stream().map(TrioCena::chave).anyMatch(k -> k.equals("trio.foge.1")), false)), "eles juram que o próximo é infalível");
		palco.conferir(neles(c -> c.testeGente().get(1).semCarga(), false), "Otto largou o saco");
		olharParaEles();
		foto("3_despedida");
		acabarACena();
		fuga("3_tropeca");
		palco.conferir(naConversa(Textos.s("trio.leve", nomeDaVila())), "a conversa diz aonde levar o saco");
		palco.conferirIgual(List.of(), palco.noServidor(p -> Trofeus.de(p)), "o troféu só na entrega");

		// a vila agradece
		noLargo();
		palco.conferir(palco.esperarAte(600, () -> {
			Relogio.acelerar(palco, 20);
			if (vez() != Vez.PAGO)
				pertoDela(3);
			return vez() == Vez.PAGO;
		}), "ela agradece quando a pessoa chega perto");
		palco.conferirIgual("trio.voltou", nela(TrioCena::chave), "\"" + nela(e -> e.fala().getString()) + "\"");
		pertoDela(3);
		foto("3_entrega");
		palco.conferirIgual(TrioRegras.N.pratos()[0], quantos(TrioRegras.N.prato(ESTILO)), "com o prato da terra");
		palco.conferirIgual(List.of("trio"), palco.noServidor(p -> List.copyOf(Trofeus.de(p))), "e o saco furado no estandarte");
		palco.conferir(palco.noServidor(p -> Vilas.conhecida(p.level(), praca)) != null, "");
		clicarNela();
		palco.conferir(!palco.tela().equals("TelaConversa"), "depois disso, a conversa dela é a de todo dia");
	}

	private String nomeDaVila() {
		return palco.noServidor(p -> Vilas.conhecida(p.level(), praca).nome().getString());
	}

	private void olharParaEles() {
		final Vec3 olhos = neles(c -> c.testeGente().get(2).getEyePosition(), Vec3.ZERO);
		palco.fazerNoServidor(p -> {
			p.lookAt(EntityAnchorArgument.Anchor.EYES, olhos);
			p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
		});
		palco.esperar(4);
	}

	// ---------------------------------------------------------------- os oito planos

	private void planos() {
		if (!aceitar())
			return;
		final Vec3 la = Vec3.atBottomCenterOf(caso().esconderijo());
		for (Plano plano : Plano.values()) {
			palco.fazerNoCliente(mc -> mc.setScreen(null));
			palco.fazerNoServidor(p -> Trio.testePlano(p.level(), praca, plano));
			final Vec3 vem = naTrilha(8).subtract(la).multiply(1, 0, 1).normalize();
			ficar(la.add(vem.scale(6)), la.add(0, 1.4, 0));
			limparConversa();
			palco.esperarAte(100, () -> neles(c -> c.testeGaletos().size() == 3, false));
			palco.esperar(20);
			palco.fazerNoCliente(mc -> mc.options.hideGui = true);
			foto("4_" + plano.id() + "_0");
			palco.fazerNoCliente(mc -> mc.options.hideGui = false);
			palco.conferirIgual(3, ouvir().size(), plano.id() + ": três frases");
			foto("4_" + plano.id() + "_1_tela");
			if (!lutar())
				return;
			final List<String> campo = new ArrayList<>(List.of(emCampo()));
			foto("4_" + plano.id() + "_2_rinha");
			for (int i = 0; i < 2 && LutaDeTeste.suaVez(palco); i++) {
				palco.fazerNoServidor(br.galetocraft.rinha.AcessoRinha::descansarTodos);
				LutaDeTeste.jogar(palco, false);
				palco.esperar(4);
				LutaDeTeste.suaVez(palco);
				campo.add(emCampo());
			}
			palco.log(plano.id() + ": em campo " + campo);
			if (plano == Plano.RODIZIO)
				palco.conferirIgual(TrioRegras.N.galetos(), campo, "rodízio: um por rodada");
			if (plano == Plano.FANTASIA)
				palco.conferirIgual("cocorak", campo.getFirst(), "fantasia: a mesma espécie da pessoa");
			foto("4_" + plano.id() + "_3_depois");
			palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, Fim.INTERROMPIDA));
			acabarACena();
			palco.conferirIgual("PRONTOS", fase(), plano.id() + ": o que o mundo atrapalhou não conta");
			palco.conferirIgual(Vez.FOI, vez(), plano.id() + ": e a pessoa pode tentar de novo");
		}
	}

	private String emCampo() {
		return palco.noServidor(p -> GerenciadorRinhas.emCampo(p) == null ? "" : GerenciadorRinhas.emCampo(p).dele().especie());
	}

	// ---------------------------------------------------------------- perder

	private void perde() {
		if (!aceitar() || !chegar(6))
			return;
		ouvir();
		if (!lutar())
			return;
		LutaDeTeste.ateOFim(palco, false);
		palco.conferirIgual(Vez.PERDEU, vez(), "perdeu");
		palco.conferir(palco.esperarAte(900, () -> neles(c -> c.testeGente().stream().map(TrioCena::chave).anyMatch(k -> k.equals("trio.levam.2")), false)), "eles vão levar o saco");
		olharParaEles();
		foto("5_levam");
		acabarACena();
		palco.conferir(!neles(c -> c.testeGente().get(1).semCarga(), true), "o saco, furado, fica nas costas do Otto");
		fuga("5_tropeca");
		noLargo();
		palco.conferir(palco.esperarAte(600, () -> {
			Relogio.acelerar(palco, 20);
			if (vez() != Vez.PAGO)
				pertoDela(3);
			return vez() == Vez.PAGO;
		}), "ela ouve a história");
		palco.conferirIgual("trio.tentou", nela(TrioCena::chave), "\"" + nela(e -> e.fala().getString()) + "\"");
		palco.conferirIgual(TrioRegras.N.pratos()[1], quantos(TrioRegras.N.prato(ESTILO)), "e serve um prato");
		palco.conferirIgual(List.of(), List.copyOf(palco.noServidor(p -> Trofeus.de(p))), "sem troféu");
	}

	/** Outra pessoa também foi atrás deles: quem perde não acaba com a vez dela, e quem vence vence pelas duas. */
	private void dois() {
		if (!aceitar() || !chegar(6))
			return;
		final FakePlayer amiga = palco.noServidor(p -> {
			final FakePlayer a = FakePlayer.get(p.level(), AMIGA);
			a.snapTo(p.getX() + 1.5, p.getY(), p.getZ(), 0, 0);
			EquipeTreinador.gravar(a, new EquipeTreinador(List.of(Palco.galeto("vagalo:20", p.getRandom())), List.of(), true, true));
			p.level().addNewPlayer(a);
			Trio.testeTopa(a, praca);
			return a;
		});
		ouvir();
		if (lutar()) {
			LutaDeTeste.ateOFim(palco, false);
			acabarACena();
			palco.conferirIgual(Vez.PERDEU, vez(), "a primeira perdeu");
			palco.conferirIgual("PRONTOS", fase(), "e eles esperam a outra");
			palco.conferirIgual(Vez.FOI, palco.noServidor(p -> caso(p.level()).vez(amiga)), "que ainda pode lutar");
			// o contrário: a primeira vence, e o saco volta pelas duas
			palco.fazerNoServidor(p -> Trio.testeVez(p, praca, Vez.FOI));
			palco.fazerNoServidor(p -> Trio.testePlano(p.level(), praca, Plano.REDE));
			chegar(6);
			ouvir();
			if (lutar()) {
				LutaDeTeste.ateOFim(palco, true);
				palco.conferirIgual(Vez.VENCEU, vez(), "agora venceu");
				palco.conferirIgual(Vez.VENCEU, palco.noServidor(p -> caso(p.level()).vez(amiga)), "e a que estava junto também");
				acabarACena();
			}
		}
		palco.fazerNoServidor(p -> p.level().removePlayerImmediately(amiga, Entity.RemovalReason.DISCARDED));
	}

	// ---------------------------------------------------------------- o dia acaba

	private void fim() {
		if (!aceitar() || !chegar(40))
			return;
		limparConversa();
		umDia();
		palco.esperar(30);
		palco.conferirIgual(null, caso(), "no outro dia, o caso acabou");
		palco.conferirIgual("", fase(), "eles também");
		palco.conferirIgual(0, montes(), "e o rastro");
		palco.conferir(naConversa(Textos.s("trio.apagou")), "a conversa avisa");
		if (!preparar() || !aceitar() || !chegar(6))
			return;
		ouvir();
		if (!lutar())
			return;
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, Fim.VITORIA));
		acabarACena();
		palco.conferirIgual(0, quantos(TrioRegras.N.prato(ESTILO)), "sem voltar à vila, nada ainda");
		palco.comando("tp @p 0.5 -60 0.5");
		palco.esperar(40);
		umDia();
		palco.conferir(palco.esperarAte(100, () -> quantos(TrioRegras.N.prato(ESTILO)) == TrioRegras.N.pratos()[0]), "de manhã, o agradecimento chega sozinho: " + quantos(TrioRegras.N.prato(ESTILO)));
		palco.conferirIgual(List.of("trio"), palco.noServidor(p -> List.copyOf(Trofeus.de(p))), "com o troféu");
	}

	// ---------------------------------------------------------------- o mundo fecha no meio

	private static Caso ficou;
	private static BlockPos ondeFicou;

	@Override
	public void antesDeFechar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule minecraft:advance_time false");
		palco.limpar();
		VilaCena.desenharLonge(palco, PEDACOS);
		praca = VilaCena.erguer(palco, TAMANHO, ESTILO, 1200, 40).praca();
		if (!preparar() || !aceitar())
			return;
		palco.conferir(chegar(40), "eles estão lá");
		ficou = caso();
		ondeFicou = praca;
	}

	@Override
	public void depoisDeAbrir(Palco palco) {
		this.palco = palco;
		praca = ondeFicou;
		if (ficou == null)
			return;
		palco.conferirIgual(ficou, caso(), "o caso é o mesmo");
		palco.conferir(palco.esperarAte(60, () -> montes() > 40), "o rastro volta: " + montes());
		palco.conferir(palco.esperarAte(300, () -> neles(c -> c.testeGente().size() == 3 && c.testeGaletos().size() == 3, false)), "e eles também");
		palco.esperar(40);
		palco.conferirIgual(3L, palco.noServidor(p -> p.level().getEntitiesOfClass(PovoEntity.class, p.getBoundingBox().inflate(90), e -> CenaDoTrio.CARAS.contains(e.cara())).stream().count()), "três, não seis");
		palco.conferirIgual(3, palco.noServidor(p -> p.level().getEntitiesOfClass(GaloEntity.class, new net.minecraft.world.phys.AABB(caso(p.level()).esconderijo()).inflate(9), g -> true).size()), "com três galetos");
		chegar(6);
		palco.conferirIgual(3, ouvir().size(), "o plano ainda é contado");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	// ---------------------------------------------------------------- as vilas que nascem com o terreno

	private void mundo() {
		Relogio.comandos(palco, "gamemode creative @p", "weather clear", "tp @p 0 200 0");
		VilaCena.desenharLonge(palco, 10);
		palco.bando("cocorak:40", "cocorrego:40", "esporoco:40");
		palco.fazerNoServidor(p -> {
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
			Trio.testeEsquecer(p.level());
		});
		ateODia();
		final int pula = Integer.parseInt(System.getenv().getOrDefault("GALETO_PULA", "0")), querem = pula + Integer.parseInt(System.getenv().getOrDefault("GALETO_AMOSTRA", "4"));
		final Set<Vila> vilas = new LinkedHashSet<>();
		for (int anel = 1; anel <= 8 && vilas.size() < querem; anel++)
			for (int lado = 0; lado < 4 && vilas.size() < querem; lado++) {
				final BlockPos daqui = new BlockPos((lado % 2 == 0 ? 1 : -1) * anel * 900, 64, (lado < 2 ? 1 : -1) * anel * 900);
				final Vila v = palco.noServidor(p -> Vilas.maisPerto(p.level(), daqui, 700));
				if (v != null)
					vilas.add(v);
			}
		int achou = 0, cabe = 0, n = 0;
		final List<Vila> estas = List.copyOf(vilas).subList(pula, vilas.size());
		for (Vila v : estas) {
			praca = v.praca();
			Relogio.comandos(palco, "tp @p " + praca.getX() + " " + (praca.getY() + 12) + " " + praca.getZ());
			palco.chegar();
			palco.esperarAte(900, () -> palco.noServidor(p -> p.level().isPositionEntityTicking(praca) && Vilas.conhecida(p.level(), praca) != null));
			final long desde = System.nanoTime();
			palco.esperarAte(1500, () -> caso() != null); // no passo de verdade: o terreno em volta da vila leva o tempo dele para nascer
			final Caso c = caso();
			if (c == null) {
				palco.log(v.tamanho() + " de " + v.estilo() + " em " + praca.toShortString() + ": sem trilha; " + palco.noServidor(p -> Trio.testeProcura(p.level(), praca)
						+ "; daqui " + Vilas.daqui(p.level(), p.blockPosition()) + "; hora " + p.level().getDayTime() + "; na rua " + AcessoVilas.acordados(p.level()).size()));
				continue;
			}
			achou++;
			final int[] agua = palco.noServidor(p -> {
				int molhados = 0, degrau = 0;
				for (int i = 0; i < c.trilha().size(); i++) {
					if (!p.level().getFluidState(c.trilha().get(i).below()).isEmpty())
						molhados++;
					if (i > 0)
						degrau = Math.max(degrau, Math.abs(c.trilha().get(i).getY() - c.trilha().get(i - 1).getY()));
				}
				return new int[] { molhados, degrau };
			});
			palco.log(String.format(Locale.ROOT, "%s de %s em %s: trilha de %.0f blocos, %d de %d pontos na água, maior degrau %d em 3 blocos, sobe %d; achada em %.1f s", v.tamanho(), v.estilo(), praca.toShortString(), anda(c),
					agua[0], c.trilha().size(), agua[1], c.esconderijo().getY() - c.trilha().getFirst().getY(), (System.nanoTime() - desde) / 1e9));
			palco.fazerNoServidor(p -> Trio.testeTopa(p, praca));
			palco.comando("gamemode survival @p");
			final Vec3 porta = Vec3.atBottomCenterOf(c.trilha().getFirst()), adiante = Vec3.atBottomCenterOf(c.trilha().get(5));
			ficar(porta.add(porta.subtract(adiante).multiply(1, 0, 1).normalize().scale(2)).add(0, 0.2, 0), adiante);
			palco.chegar();
			palco.esperar(40);
			limparConversa();
			if (n < 5)
				foto("mundo_" + n + "_" + v.estilo() + "_a_porteira");
			final Vec3 meio = Vec3.atBottomCenterOf(c.trilha().get(c.trilha().size() / 2));
			ficar(meio, naTrilha(6));
			palco.chegar();
			palco.esperar(40);
			if (n < 5)
				foto("mundo_" + n + "_" + v.estilo() + "_b_meio");
			final boolean vieram = chegar(6);
			palco.conferir(vieram, v.estilo() + ": os três no esconderijo");
			if (!vieram)
				continue;
			palco.esperar(20);
			if (n < 5)
				foto("mundo_" + n + "_" + v.estilo() + "_c_eles");
			final double[] pe = neles(q -> q.testeGente().stream().mapToDouble(e -> e.onGround() ? 0 : 1).toArray(), new double[] { 9 });
			palco.conferir(Arrays.stream(pe).sum() == 0, v.estilo() + ": os três no chão");
			ouvir();
			botao("lutar");
			final boolean abriu = palco.esperarAte(200, () -> palco.tela().equals("TelaRinha"));
			palco.log(v.estilo() + ": a Rinha " + (abriu ? "cabe" : "não cabe: " + neles(q -> q.testeGente().get(2).fala().getString(), "")));
			if (abriu) {
				cabe++;
				LutaDeTeste.suaVez(palco);
				palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, Fim.VITORIA));
				acabarACena();
				palco.conferir(palco.esperarAte(500, () -> fase().equals("FOGEM")), v.estilo() + ": e fogem");
				final Vec3 la = Vec3.atBottomCenterOf(c.esconderijo());
				double longe = 0;
				for (int i = 0; i < 100 && !fase().isEmpty(); i++) {
					palco.esperar(4);
					longe = Math.max(longe, neles(q -> q.testeGente().stream().mapToDouble(e -> e.position().distanceTo(la)).max().orElse(0), 0.0));
				}
				palco.log(String.format(Locale.ROOT, "%s: fugiram %.0f blocos", v.estilo(), longe));
			}
			n++;
			palco.fazerNoServidor(p -> Trio.testeVez(p, praca, null)); // como outra pessoa, na próxima vila
			palco.comando("gamemode creative @p");
			palco.fazerNoServidor(p -> {
				p.getAbilities().flying = true;
				p.onUpdateAbilities();
			});
		}
		palco.conferir(achou * 2 >= estas.size(), "na maior parte das vilas há trilha (no meio de morro pode não haver chão plano para a Rinha): " + achou + " de " + estas.size());
		palco.conferirIgual(achou, cabe, "e a Rinha cabe em todos os esconderijos");
		palco.fazerNoServidor(p -> Trio.testeEsquecer(p.level()));
	}
}
