package br.galetocraft.teste.cena;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.IntStream;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.tela.TelaConversa;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.client.vila.PovoRenderer;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.galista.GalistaEntity;
import br.galetocraft.galista.Galistas;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.teste.cena.VilaCena.Lugar;
import br.galetocraft.vila.AcessoAprendiz;
import br.galetocraft.vila.AcessoAprendiz.Historia;
import br.galetocraft.vila.AcessoVilas;
import br.galetocraft.vila.Aprendizes;
import br.galetocraft.vila.PovoEntity;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

/**
 * O aprendiz de uma vila no jogo de verdade: o dia dele no largo, o convite, a conversa, a Rinha ganha, a perdida e a largada, os dois
 * dias de treino, a roupa que muda, o quinto encontro com a fita do povo, a revanche e o encontro na estrada.
 * GALETO_APRENDIZ escolhe as partes (largo,sem_galeto,vitoria,derrota,roupas,quinto,revanche,saidas,estrada), GALETO_ESTILO, o povo.
 */
public final class AprendizCena implements CenaNoJogo {
	private static final List<String> SO = List.of(System.getenv().getOrDefault("GALETO_APRENDIZ", "largo,sem_galeto,vitoria,derrota,roupas,quinto,revanche,saidas,estrada").split(","));
	private static final String ESTILO = System.getenv().getOrDefault("GALETO_ESTILO", "edo"), TAMANHO = System.getenv().getOrDefault("GALETO_TAMANHO", "vila");

	private Palco palco;
	private Lugar l;
	/** O aprendiz (só se mexe nele no servidor). */
	private PovoEntity ele;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		VilaCena.desenharLonge(palco, 8);
		Relogio.comandos(palco, "gamemode creative @p", "gamerule advance_time false", "time set 1000", "weather clear");
		l = VilaCena.erguer(palco, TAMANHO, ESTILO, 3000, 0);
		VilaCena.naPraca(palco, l);
		final Map<String, Runnable> partes = new LinkedHashMap<>();
		partes.put("largo", this::largo);
		partes.put("sem_galeto", this::semGaleto);
		partes.put("vitoria", this::vitoria);
		partes.put("derrota", this::derrota);
		partes.put("roupas", this::roupas);
		partes.put("quinto", this::quinto);
		partes.put("revanche", this::revanche);
		partes.put("saidas", this::saidas);
		partes.put("estrada", this::estrada);
		partes.forEach((nome, parte) -> {
			if (!SO.contains(nome))
				return;
			palco.log("---- " + nome);
			comecar(0, 0);
			if (ele != null)
				parte.run();
		});
		comecar(0, 0);
		palco.fazerNoServidor(p -> AcessoAprendiz.usou(p));
		palco.comando("forceload remove all");
		palco.limpar();
	}

	/** De manhã, no largo, com três galetos; os dois já lutaram estas vezes. Espera o aprendiz sair de casa. */
	private void comecar(int encontros, int vitorias) {
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.bando("castoroco:20", "vagalo:20", "frankoco:20");
		palco.fazerNoServidor(p -> {
			AcessoAprendiz.por(p, l.praca(), encontros, vitorias);
			Trofeus.testePor(p, List.of());
			p.getInventory().clearContent();
		});
		Relogio.comandos(palco, "time set 1000", "gamemode creative @p");
		VilaCena.naPraca(palco, l);
		ele = null;
		for (int i = 0; i < 12 && ele == null; i++) {
			Relogio.acelerar(palco, 100);
			ele = palco.noServidor(p -> AcessoAprendiz.quem(p.level(), l.praca()));
		}
		palco.conferir(ele != null, "o aprendiz está na rua");
	}

	// ---------------------------------------------------------------- o dia dele no largo

	private void largo() {
		palco.log("o aprendiz: " + nele(e -> e.getName().getString() + ", " + e.cara()));
		noLargo();
		palco.conferir(nele(e -> AcessoAprendiz.galeto(e) != null && AcessoAprendiz.galeto(e).closerThan(e, 5)), "com o galeto do lado");
		palco.conferirIgual(0, roupa(), "de roupa de todo dia");
		final Vec3 onde = nele(e -> e.position());
		palco.conferir(onde.distanceTo(meio()) > 2.5 && onde.distanceTo(meio()) < 21, "dentro do largo, fora do meio dele: a " + onde.distanceTo(meio()));
		retrato("roupa_0", 3.4);

		// chama quem chega, uma vez só, e não anda atrás de ninguém
		palco.comando("tp @p " + onde.x + " " + (onde.y + 30) + " " + onde.z);
		palco.fazerNoServidor(p -> AcessoAprendiz.saiuDeCasa(ele));
		palco.esperar(120); // o que ele dizia já passou
		palco.conferir(!chave().startsWith("aprendiz.convite"), "de longe ele não chama: " + chave());
		perto(5);
		palco.conferir(palco.esperarAte(300, () -> chave().startsWith("aprendiz.convite")), "chama quem chega perto: " + fala());
		olhar();
		palco.esperar(8);
		palco.foto("convite");
		palco.fazerNoServidor(p -> AcessoAprendiz.demorar(ele, 200)); // só andaria agora se fosse atrás da pessoa
		final Vec3 chamou = nele(e -> e.position());
		perto(8);
		palco.esperar(100);
		palco.conferir(nele(e -> e.position().distanceTo(chamou)) < 1, "não anda atrás de quem se afasta");
		perto(5);
		boolean outra = false;
		for (int i = 0; i < 40; i++) {
			palco.esperar(5);
			outra |= chave().startsWith("aprendiz.convite");
		}
		palco.conferir(!outra, "e não chama de novo na mesma visita");

		// treina com o galeto
		int gestos = 0;
		boolean antes = false;
		for (int i = 0; i < 120; i++) {
			palco.esperar(4);
			final boolean agora = nele(PovoEntity::gesticulando);
			if (agora && !antes && ++gestos == 1) {
				olhar();
				palco.foto("treinando");
			}
			antes = agora;
		}
		palco.conferir(gestos > 0, "mostra um golpe para o galeto (" + gestos + " vezes)");
		noLargo();
		palco.conferirIgual(List.of(), VilaCena.umNoOutro(palco), "ninguém dentro de ninguém");
	}

	private void noLargo() {
		palco.conferir(palco.esperarAte(200, () -> {
			Relogio.acelerar(palco, 60);
			return nele(e -> e.position().distanceTo(meio()) < 21 && AcessoVilas.parada(e) && !e.sentado());
		}), "ele fica no largo: " + nele(e -> e.position() + " " + AcessoVilas.faz(e)));
	}

	// ---------------------------------------------------------------- a conversa

	private void semGaleto() {
		palco.bando();
		noLargo();
		perto(5);
		palco.fazerNoServidor(p -> AcessoAprendiz.saiuDeCasa(ele));
		boolean chamou = false;
		for (int i = 0; i < 30; i++) {
			palco.esperar(5);
			chamou |= chave().startsWith("aprendiz.convite");
		}
		palco.conferir(!chamou, "não chama quem não tem galeto");
		conversar();
		palco.conferirIgual("nenhuma", palco.tela(), "sem galeto a tela não abre");
		palco.conferirIgual("aprendiz.sem_galeto", chave(), "ele pergunta do galeto: " + fala());
	}

	private void vitoria() {
		noLargo();
		perto(2.6);
		conversar();
		palco.conferirIgual("TelaConversa", palco.tela(), "clicar nele abre a conversa");
		palco.foto("tela_1");
		final String tesouro = palco.noCliente(mc -> mc.screen instanceof TelaConversa t ? t.testePremio() : "");
		palco.conferir(!tesouro.isEmpty() && tem(tesouro) == 0, "a conversa mostra o tesouro da vila: " + tesouro);
		palco.contexto.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(3);
		palco.conferirIgual("nenhuma", palco.tela(), "Esc fecha");
		palco.conferir(!chave().equals("aprendiz.recusa"), "fechar sem responder não é um não");
		conversar();
		responder(false);
		palco.conferirIgual("nenhuma", palco.tela(), "Agora não fecha a tela");
		palco.conferirIgual("aprendiz.recusa", chave(), "ouviu o não: " + fala());
		palco.conferirIgual(new Historia(0, 0, 0, 0), historia(), "e nada muda entre os dois");

		// quem está longe não responde por pacote
		perto(20);
		mandar(ele.getId(), true);
		palco.conferirIgual("nenhuma", palco.tela(), "resposta de longe não vale");
		perto(2.6);

		final String dele = nele(e -> AcessoAprendiz.galeto(e).especie());
		aceitar();
		palco.conferirIgual(List.of(dele), adversarios(), "no primeiro encontro luta o galeto que anda com ele");
		palco.conferirIgual(20, palco.noServidor(p -> GerenciadorRinhas.emCampo(p).dele().individuo().nivel()), "no nível do jogador");
		palco.conferir(nele(AcessoAprendiz::lutando), "ele está na Rinha");
		palco.conferir(nele(e -> AcessoAprendiz.galeto(e) == null), "e o galeto dele não aparece em dois lugares");
		esperarVez();
		palco.foto("rinha");
		final Vec3 plantado = nele(e -> e.position());
		Relogio.acelerar(palco, 400);
		palco.conferir(nele(e -> e.position().distanceTo(plantado)) < 0.2, "fica atrás do galeto dele a Rinha inteira");
		palco.foto("rinha_largo");
		lutar(true);
		palco.conferir(palco.esperarAte(400, () -> chave().startsWith("aprendiz.perdeu")), "perdeu e ri: " + fala());
		olhar();
		palco.esperar(6);
		palco.foto("perdeu");
		palco.conferirIgual(new Historia(1, 1, 0, 2), historia(), "um encontro, uma vitória, dois dias de treino");
		palco.conferirIgual(2, tem("pena_cafune"), "a primeira vitória dá duas Penas do Cafuné");
		palco.conferirIgual(1, tem(tesouro), "e o tesouro da vila: " + tesouro);
		palco.conferirIgual(List.of("castoroco"), palco.noServidor(p -> AcessoAprendiz.usados(p).stream().distinct().toList()), "o jogo lembra quem lutou");
		palco.conferir(palco.esperarAte(600, () -> nele(e -> !AcessoAprendiz.lutando(e))), "e volta para o dia dele");
		palco.conferir(palco.esperarAte(600, () -> nele(e -> AcessoAprendiz.galeto(e) != null)), "com o galeto do lado");

		// está treinando
		noLargo();
		perto(2.6);
		palco.conferirIgual(0, roupa(), "com a mesma roupa até a próxima vez");
		conversar();
		palco.conferirIgual("TelaConversa", palco.tela(), "a conversa de quem está treinando");
		palco.foto("tela_treinando");
		palco.conferirIgual("", palco.noCliente(mc -> mc.screen instanceof TelaConversa t ? t.testePremio() : "?"), "o tesouro já é dela: não aparece mais");
		mandar(ele.getId(), true); // o botão de aceitar nem existe: só um programa mexido mandaria isto
		palco.conferir(palco.noServidor(p -> !GerenciadorRinhas.emRinha(p)), "antes do dia não há Rinha");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private void derrota() {
		comecar(1, 1);
		palco.fazerNoServidor(p -> AcessoAprendiz.usou(p, "vagalo", "frankoco", "vagalo"));
		palco.bando("castoroco:20", "vagalo:20", "frankoco:20", "salambrasa:20", "axococo:20", "cocorion:20");
		noLargo();
		perto(2.6);
		conversar();
		palco.foto("tela_2");
		aceitar();
		palco.conferirIgual(2, adversarios().size(), "no segundo encontro são dois");
		palco.conferirIgual("vagalo", adversarios().getFirst(), "na frente, a espécie que o jogador mais usa");
		lutar(false);
		palco.conferir(palco.esperarAte(400, () -> chave().startsWith("aprendiz.ganhou")), "ganhou e comemora: " + fala());
		olhar();
		palco.esperar(6);
		palco.foto("ganhou");
		palco.conferir(palco.esperarAte(200, () -> chave().startsWith("aprendiz.dica")), "e conta o que faltou: " + fala());
		olhar();
		palco.esperar(6);
		palco.foto("dica");
		palco.conferirIgual(new Historia(2, 1, 0, 2), historia(), "conta o encontro, não a vitória");
		palco.conferirIgual(0, palco.noServidor(p -> p.getInventory().getNonEquipmentItems().stream().filter(i -> !i.is(br.galetocraft.registro.ModItens.ESPIGA_PEQUENA)).mapToInt(i -> i.getCount()).sum()), "sem prêmio");
	}

	// ---------------------------------------------------------------- a roupa

	private void roupas() {
		for (int etapa = 1; etapa <= 2; etapa++) {
			comecar(etapa * 2, etapa);
			noLargo();
			perto(4);
			conversar();
			palco.fazerNoCliente(mc -> mc.setScreen(null));
			palco.conferirIgual(etapa, roupa(), "a roupa do encontro " + (etapa * 2 + 1));
			retrato("roupa_" + etapa, 3.4);
			perto(2.6);
			conversar();
			palco.foto("tela_" + (etapa * 2 + 1));
			palco.fazerNoCliente(mc -> mc.setScreen(null));
		}
	}

	// ---------------------------------------------------------------- o quinto encontro e depois

	private void quinto() {
		comecar(4, 4);
		noLargo();
		perto(2.6);
		conversar();
		aceitar();
		palco.conferirIgual(3, adversarios().size(), "no quinto encontro são três");
		esperarVez();
		palco.foto("quinta_rinha");
		lutar(true);
		palco.conferir(palco.esperarAte(400, () -> chave().startsWith("aprendiz.perdeu")), "perdeu a quinta: " + fala());
		palco.conferirIgual(new Historia(5, 5, 2, 1), historia(), "agora é Galista, e a revanche é amanhã");
		final String fita = "povo_" + nele(e -> e.cara().substring(0, e.cara().indexOf('/')));
		palco.conferir(palco.noServidor(p -> Trofeus.tem(p, fita)), "a quinta vitória dá a fita do povo: " + fita);
		palco.esperar(60);
		palco.foto("virou_galista");
	}

	private void revanche() {
		comecar(5, 4);
		noLargo();
		perto(5);
		palco.fazerNoServidor(p -> AcessoAprendiz.saiuDeCasa(ele));
		palco.conferir(palco.esperarAte(300, () -> chave().equals("aprendiz.convite.revanche")), "quem já é Galista chama para a revanche: " + fala());
		perto(2.6);
		conversar();
		palco.foto("tela_revanche");
		aceitar();
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		palco.conferir(palco.esperarAte(400, () -> chave().equals("aprendiz.deixou")), "o jogador deixou a Rinha: " + fala());
		palco.conferirIgual(new Historia(6, 4, 2, 1), historia(), "contou o encontro; revanche de novo amanhã");
	}

	// ---------------------------------------------------------------- saídas no meio

	private void saidas() {
		noLargo();
		perto(2.6);
		conversar();
		aceitar();
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.INTERROMPIDA));
		palco.conferir(palco.esperarAte(300, () -> nele(e -> !AcessoAprendiz.lutando(e))), "Rinha interrompida: ele volta para o dia dele");
		palco.conferirIgual(new Historia(0, 0, 0, 0), historia(), "e o encontro não conta");

		palco.fazerNoCliente(mc -> mc.setScreen(null));
		noLargo();
		perto(2.6);
		conversar();
		aceitar();
		palco.comando("execute in minecraft:the_nether run tp @p 0.5 120 0.5");
		palco.esperar(40);
		palco.conferir(palco.noServidor(p -> !GerenciadorRinhas.emRinha(p)), "mudar de dimensão acaba com a Rinha");
		palco.comando("execute in minecraft:overworld run tp @p " + (l.praca().getX() + 0.5) + " -60 " + (l.praca().getZ() + 0.5));
		palco.esperar(60);
		comecar(0, 0);
		palco.conferirIgual(new Historia(0, 0, 0, 0), historia(), "saiu do mundo no meio: não conta");
		palco.conferirIgual(0L, palco.noServidor(p -> p.level().getEntitiesOfClass(GaloEntity.class, p.getBoundingBox().inflate(60), g -> g.papel() == Papel.EM_CAMPO).stream().count()),
				"nenhum galeto da Rinha ficou para trás");
	}

	// ---------------------------------------------------------------- na estrada

	/** Longe da vila, um aprendiz que já virou Galista aparece como galista de passagem. */
	private void estrada() {
		palco.conferirIgual(null, palco.noServidor(p -> IntStream.range(0, 60).mapToObj(i -> AcessoAprendiz.naEstrada(p)).filter(Objects::nonNull).findFirst().orElse(null)),
				"quem ainda é aprendiz não aparece na estrada");
		palco.fazerNoServidor(p -> AcessoAprendiz.por(p, l.praca(), 5, 3));
		final List<String> vieram = palco.noServidor(p -> IntStream.range(0, 300).mapToObj(i -> AcessoAprendiz.naEstrada(p)).filter(Objects::nonNull).toList());
		palco.conferir(vieram.size() > 60 && vieram.size() < 140, "vem uma vez em cada três: " + vieram.size() + " de 300");
		final String nome = nele(e -> e.getName().getString()), cara = nele(PovoEntity::cara);
		palco.conferirIgual(List.of(nome + " " + cara + "_2"), vieram.stream().distinct().toList(), "com o nome dele e a roupa de festa");

		palco.limpar();
		palco.acordar(48);
		palco.comando("time set 2000");
		palco.bando("castoroco:20", "vagalo:20", "frankoco:20");
		palco.comando("gamemode survival @p");
		palco.esperar(40);
		GalistaEntity g = null;
		for (int i = 0; i < 40 && g == null; i++) {
			palco.fazerNoServidor(Galistas::testeOutroDia);
			palco.comando("gamerule spawn_mobs true");
			g = palco.noServidor(Galistas::testeTentar);
			palco.comando("gamerule spawn_mobs false");
			if (g != null && !Aprendizes.ehAprendiz(g.cara())) {
				final GalistaEntity outro = g;
				palco.fazerNoServidor(p -> outro.discard());
				g = null;
			}
		}
		palco.conferir(g != null, "ele vem pela estrada");
		if (g != null) {
			final GalistaEntity quem = g;
			palco.conferir(palco.esperarAte(1800, () -> palco.noServidor(p -> quem.momento() == GalistaEntity.Momento.ESPERANDO)), "chega e para");
			palco.comando("execute as @p at @s anchored eyes run tp @s ~ ~ ~ facing entity " + quem.getStringUUID() + " eyes");
			palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> quem.fala() != null && quem.fala().getContents() instanceof TranslatableContents t && t.getKey().endsWith("aprendiz.estrada"))),
					"e lembra de quem treinou com ele: " + palco.noServidor(p -> String.valueOf(quem.fala() == null ? null : quem.fala().getString())));
			palco.esperar(10);
			palco.foto("na_estrada");
			palco.fazerNoServidor(p -> quem.discard());
		}
		palco.comando("gamemode creative @p");
		VilaCena.naPraca(palco, l);
	}

	// ---------------------------------------------------------------- ajudas

	private <T> T nele(Function<PovoEntity, T> f) {
		return palco.noServidor(p -> f.apply(ele));
	}

	private Vec3 meio() {
		return Vec3.atBottomCenterOf(l.praca());
	}

	private Historia historia() {
		return palco.noServidor(p -> AcessoAprendiz.historia(p, l.praca()));
	}

	private int tem(String item) {
		return palco.noServidor(p -> p.getInventory().countItem(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(item))));
	}

	private String fala() {
		return palco.noCliente(mc -> no(mc) == null ? "" : no(mc).fala().getString());
	}

	/** O que ele diz agora, sem o prefixo do mod ("" = calado). */
	private String chave() {
		return nele(e -> e.fala().getContents() instanceof TranslatableContents t ? t.getKey().replace("galetocraft.", "") : "");
	}

	private PovoEntity no(Minecraft mc) {
		return mc.level != null && mc.level.getEntity(ele.getId()) instanceof PovoEntity e ? e : null;
	}

	/** A roupa com que o cliente o desenha. */
	private int roupa() {
		palco.esperar(3);
		return palco.noCliente(mc -> {
			final PovoEntity e = no(mc);
			if (e == null || !(mc.getEntityRenderDispatcher().getRenderer(e).createRenderState(e, 0) instanceof PovoRenderer.Estado s))
				return -1;
			return s.quem.charAt(s.quem.length() - 1) - '0';
		});
	}

	/** Os galetos dele nesta Rinha, na ordem. */
	private List<String> adversarios() {
		return palco.noServidor(p -> GerenciadorRinhas.testeAdversarios(p));
	}

	/** O jogador no chão, a esta distância dele, do lado de dentro do largo, olhando para ele. */
	private void perto(double longe) {
		palco.fazerNoServidor(p -> {
			p.getAbilities().flying = false;
			p.onUpdateAbilities();
			Vec3 d = meio().subtract(ele.position()).multiply(1, 0, 1);
			d = (d.length() < 0.5 ? new Vec3(1, 0, 0) : d.normalize()).scale(longe);
			p.teleportTo(ele.getX() + d.x, l.praca().getY(), ele.getZ() + d.z);
		});
		olhar();
	}

	private void olhar() {
		palco.comando("execute as @p at @s anchored eyes run tp @s ~ ~ ~ facing entity " + ele.getStringUUID() + " eyes");
		palco.esperar(3);
	}

	/** Ele de frente e de lado, de perto, sem a interface. */
	private void retrato(String nome, double longe) {
		palco.comando("tick freeze");
		palco.contexto.getInput().resizeWindow(1600, 900);
		for (int giro : new int[] { 20, 110 }) {
			final Vec3[] v = nele(e -> new Vec3[] { e.position().add(Vec3.directionFromRotation(0, e.yBodyRot + giro).scale(longe)).add(0, 1.5, 0), e.position().add(0, 1.15, 0) });
			VilaCena.olhar(palco, v[0], v[1]);
			palco.fazerNoCliente(mc -> mc.options.hideGui = true);
			palco.esperar(10);
			palco.foto(nome + (giro < 90 ? "_frente" : "_lado"));
			palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		}
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.comando("tick unfreeze");
	}

	private void conversar() {
		palco.fazerNoCliente(mc -> mc.gameMode.interact(mc.player, no(mc), InteractionHand.MAIN_HAND));
		palco.esperar(5);
	}

	private void mandar(int entidade, boolean aceita) {
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Aprendizes.Responder(entidade, aceita)));
		palco.esperar(6);
	}

	/** Clica de verdade no botão da conversa. */
	private void responder(boolean aceita) {
		final double[] b = palco.noCliente(mc -> mc.screen instanceof TelaConversa t ? t.testeToque(aceita ? "aceitar" : "agora_nao") : new double[] { 1, 1 });
		Ponteiro.clicar(palco, b);
		palco.esperar(4);
	}

	private void aceitar() {
		if (!palco.tela().equals("TelaConversa"))
			conversar();
		responder(true);
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaRinha")), "aceitar abre a Rinha" + (palco.tela().equals("TelaRinha") ? "" : ": " + palco.tela() + "; " + fala()));
	}

	private void esperarVez() {
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaRinha t)
				t.fecharBoasVindas();
		});
		palco.esperarAte(400, () -> palco.noCliente(mc -> !(mc.screen instanceof TelaRinha t) || !t.aguardando()));
	}

	/** Luta até o fim com o golpe mais forte; quem deve perder entra em campo com 1 de Vigor. */
	private void lutar(boolean paraGanhar) {
		for (int turno = 0; turno < 40; turno++) {
			esperarVez();
			if (!palco.tela().equals("TelaRinha"))
				return;
			palco.fazerNoServidor(paraGanhar ? GerenciadorRinhas::testeEnfraquecerAdversario : GerenciadorRinhas::testeEnfraquecerSeus);
			palco.fazerNoCliente(mc -> {
				if (mc.screen instanceof TelaRinha t)
					jogar(t);
			});
			palco.esperar(20);
		}
		palco.conferir(false, "a Rinha devia ter acabado");
	}

	private static void jogar(TelaRinha t) {
		final JsonObject e = t.estado();
		if (e.has("trocaObrigatoria") && e.get("trocaObrigatoria").getAsBoolean()) {
			final JsonArray eq = e.getAsJsonArray("equipe");
			for (int i = 0; i < eq.size(); i++)
				if (eq.get(i).getAsJsonObject().get("hp").getAsInt() > 0 && !eq.get(i).getAsJsonObject().get("ativo").getAsBoolean()) {
					t.enviar("troca", i);
					return;
				}
		}
		final JsonArray gs = e.getAsJsonArray("golpes");
		int melhor = 0, poder = -1;
		for (int i = 0; i < gs.size(); i++) {
			final JsonObject g = gs.get(i).getAsJsonObject();
			if (g.get("pode").getAsBoolean() && g.get("poder").getAsInt() > poder) {
				poder = g.get("poder").getAsInt();
				melhor = i;
			}
		}
		t.enviar("golpe", melhor);
	}
}
