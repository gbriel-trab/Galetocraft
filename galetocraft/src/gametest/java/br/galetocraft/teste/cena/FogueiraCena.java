package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.galetocraft.jogador.Recados;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.mundo.Rumo;
import br.galetocraft.vila.passagem.TendaEntity;
import br.galetocraft.vila.passagem.ViajanteEntity;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;

/** Onde há fumaça, há Mestre (ideia 20): chegada, acampamento, treino, partida e o que não pode dar errado. */
public final class FogueiraCena implements CenaNoJogo {
	/** Ticks da estadia (três dias do jogo). */
	private static final long ESTADIA = 72000;
	/** O Mestre da vez, visto pelo servidor mesmo depois de sumir do mundo. */
	private MestreEntity ele;

	@Override
	public void rodar(Palco palco) {
		PlumasCena.ouvir();
		final int distancia = palco.noCliente(mc -> mc.options.renderDistance().get());
		alcance(palco, 12);
		// num mundo que acabou de nascer não existe "chegou há três dias": o relógio anda até existir
		palco.fazerNoServidor(p -> {
			final long agora = p.level().getGameTime();
			((ServerLevelData) p.level().getLevelData()).setGameTime(Math.max(agora, ESTADIA + 1000L));
		});
		// quase tudo aqui é esperar: o tempo do jogo corre três vezes mais depressa (menos no treino)
		palco.comando("tick rate 60");
		try {
			chegada(palco);
			vistaDeLonge(palco);
			voltaParaOBanco(palco);
			treino(palco);
			partida(palco);
			descarregado(palco);
			mundoAntigo(palco);
			apagado(palco);
			convidado(palco);
		} finally {
			palco.comando("tick rate 20");
			palco.limpar();
			palco.comando("gamerule minecraft:spawn_mobs false");
			alcance(palco, distancia);
			palco.fazerNoServidor(p -> p.removeAttached(Plumas.TIPO));
		}
	}

	private static void alcance(Palco palco, int distancia) {
		palco.fazerNoCliente(mc -> {
			mc.options.renderDistance().set(distancia);
			mc.options.broadcastOptions();
		});
	}

	static MestreEntity mestre(ServerPlayer p) {
		// o de antes, que a cena acabou de tirar, ainda fica um segundo caindo
		final List<MestreEntity> l = p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(200), Entity::isAlive);
		return l.isEmpty() ? null : l.get(0);
	}

	/** Tudo o que há no mundo além do jogador e dos galetos dele: serve para achar peça esquecida. */
	private static List<String> sobras(Palco palco) {
		return palco.noServidor(p -> {
			final List<String> l = new ArrayList<>();
			for (Entity e : ((ServerLevel) p.level()).getAllEntities())
				// com os dias passando pode chegar um mascate ou um galista: eles não são do Mestre
				if (!(e instanceof Player || e instanceof br.galetocraft.galista.GalistaEntity || e instanceof br.galetocraft.entidade.GaloEntity || e instanceof ViajanteEntity || e instanceof TendaEntity))
					l.add(e.getType().toShortString());
			return l;
		});
	}

	private boolean ate(Palco palco, int limite, java.util.function.Predicate<MestreEntity> c) {
		return palco.esperarAte(limite, () -> palco.noServidor(p -> c.test(ele)));
	}

	private <T> T dele(Palco palco, java.util.function.Function<MestreEntity, T> f) {
		return palco.noServidor(p -> f.apply(ele));
	}

	/** Traz o Mestre para 6 blocos à frente, com o jogador a 3. */
	private void trazer(Palco palco, String slug) {
		palco.limpar();
		PlumasCena.trazer(palco, slug);
		ele = palco.noServidor(FogueiraCena::mestre);
	}

	/** Falta este tanto de ticks para ele ir embora. */
	private void faltam(Palco palco, long ticks) {
		palco.fazerNoServidor(p -> ele.testeChegou(p.level().getGameTime() - ESTADIA + ticks));
	}

	// ---------------------------------------------------------------- chegada

	private void chegada(Palco palco) {
		palco.limpar();
		palco.bando("taturico:12", "axococo:12");
		palco.conferir(!palco.noServidor(Mestres::pronto), "com dois no Bando, nenhum Mestre vem acampar");
		palco.bando("taturico:12", "axococo:12", "pirococo:12");
		palco.conferir(palco.noServidor(Mestres::pronto), "com três, já pode vir");
		palco.esperar(40);
		palco.comando("gamerule minecraft:spawn_mobs false");
		palco.conferir(palco.noServidor(p -> Mestres.chegarPerto(p)) == null, "spawn_mobs desligada: nenhum Mestre chega");
		palco.comando("gamerule minecraft:spawn_mobs true");
		PlumasCena.LEU.clear();
		ele = palco.noServidor(Mestres::chegarPerto);
		palco.conferir(ele != null, "com a regra ligada, chega um Mestre");
		if (ele == null)
			return;
		final double longe = palco.noServidor(p -> Math.sqrt(ele.distanceToSqr(p)));
		palco.conferir(longe > 24 && longe < 70, "acampa por perto, fora da vista imediata: a " + Math.round(longe) + " blocos");
		palco.conferir(List.of("ventania", "terreiro").contains(dele(palco, MestreEntity::slug)), "é alguém deste bioma: " + dele(palco, MestreEntity::slug));
		palco.conferir(dele(palco, m -> m.tocando() && m.sentado() && m.fogoAceso() && m.campo() != null), "chega tocando o berrante, sentado, com a fogueira acesa");
		palco.conferir(dele(palco, m -> m.falta() > ESTADIA - 40 && m.falta() <= ESTADIA), "fica três dias: faltam " + dele(palco, MestreEntity::falta) + " ticks");
		palco.esperar(5);
		final Component rumo = palco.noServidor(p -> Rumo.nome(p.position(), ele.campo().fogueira()));
		palco.conferirIgual(1L, PlumasCena.leu(palco, "mestres.chegou", rumo), "quem está na região lê um aviso, e um só, com o lado: " + rumo.getString());
		palco.conferir(palco.noServidor(p -> Recados.de(p).getFirst()) instanceof Recados.Recado r && r.assunto() == Recados.Assunto.MESTRE
				&& r.onde().orElseThrow().pos().equals(ele.campo().fogueira()), "o aviso fica nos recados, com o lugar da fogueira");
		palco.conferir(MapaCena.noMapa(palco, "mestre"), "e a fogueira entra no mapa dele");
		palco.conferir(palco.noServidor(Mestres::chegarPerto) == null, "nenhum outro a menos de 96 blocos");
		palco.conferirIgual(1, sobras(palco).size(), "a fogueira não é bloco nem outra entidade: no mundo só há ele " + sobras(palco));
		palco.conferir(ate(palco, 120, m -> !m.tocando() && m.getMainHandItem().isEmpty()), "guarda o berrante e continua sentado");
		palco.conferir(dele(palco, MestreEntity::sentado), "sentado no banco");
		// quem ainda falta vencer vem antes
		final int[] vezes = palco.noServidor(p -> {
			p.setAttached(Plumas.TIPO, List.of("ventania"));
			int falta = 0, total = 0;
			for (int i = 0; i < 60; i++) {
				p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(200)).forEach(Entity::discard);
				final MestreEntity m = Mestres.chegarPerto(p);
				if (m == null)
					continue;
				total++;
				if (!"ventania".equals(m.slug()))
					falta++;
				m.discard();
			}
			p.removeAttached(Plumas.TIPO);
			return new int[] { falta, total };
		});
		palco.conferir(vezes[1] == 60 && vezes[0] >= 45, "quem falta vencer aparece bem mais: " + vezes[0] + " de " + vezes[1]);
	}

	// ---------------------------------------------------------------- o que se vê

	private void vistaDeLonge(Palco palco) {
		trazer(palco, "braseiro");
		palco.comando("tp @p 3.5 -60 2.0 38 6");
		palco.esperar(25);
		palco.foto("berrante");
		palco.esperar(70);
		palco.foto("acampamento");
		palco.comando("gamemode creative @p");
		palco.comando("tp @p 0.5 -60 -60.5 0 -8");
		// longe de todo mundo ele também se levanta, anda por perto e volta a sentar
		boolean levantou = false, passeou = false;
		// ele fica até 1400 ticks sentado, fora o berrante e a caminhada até o banco. Contam os ticks dele: com a máquina ocupada, o servidor pula vários
		final int desde = dele(palco, m -> m.tickCount);
		for (int i = 0; i < 300 && dele(palco, m -> m.tickCount) - desde < 2400 && !(passeou && i > 14); i++) {
			palco.esperar(50);
			levantou |= dele(palco, m -> !m.sentado());
			passeou |= dele(palco, m -> m.campo().assento().distanceTo(m.position()) > 1.5);
			if (i == 5) {
				palco.conferirIgual(1L, aVista(palco), "a 66 blocos o jogo ainda o mostra");
				palco.foto("fumaca_66");
				palco.comando("tp @p 0.5 -60 -105.5 0 -5");
			}
			if (i == 12) {
				palco.conferirIgual(1L, aVista(palco), "a 111 blocos também");
				palco.foto("fumaca_111");
				palco.comando("time set midnight");
				palco.esperar(10);
				palco.foto("fumaca_111_noite");
				palco.comando("tp @p 3.5 -60 -6.5 12 6");
				palco.esperar(10);
				palco.foto("acampamento_noite");
			}
		}
		palco.conferir(levantou && passeou, "de vez em quando levanta e estica as pernas (levantou: " + levantou + ", andou: " + passeou + ")");
		palco.conferir(dele(palco, m -> m.campo().fogo().distanceTo(m.position()) < 9), "sem sair de perto da fogueira");
	}

	/**
	 * Quantos Mestres o jogo desenha daqui (existir no computador de quem joga não basta: de longe ele deixaria de desenhar). Só o desta
	 * cena: com os dias passando, outro pode chegar perto do jogador, que está longe.
	 */
	private long aVista(Palco palco) {
		return palco.noCliente(mc -> {
			final Vec3 c = mc.gameRenderer.getMainCamera().position();
			return mc.level.getEntitiesOfClass(MestreEntity.class, mc.player.getBoundingBox().inflate(200)).stream().filter(m -> m.getUUID().equals(ele.getUUID()) && m.shouldRender(c.x, c.y, c.z)).count();
		});
	}

	private void voltaParaOBanco(Palco palco) {
		trazer(palco, "cascalho");
		palco.comando("tp @p 0.5 -60 -12 0 5");
		ate(palco, 120, m -> !m.tocando());
		palco.fazerNoServidor(p -> ele.teleportTo(ele.getX() + 9, ele.getY(), ele.getZ() + 3));
		palco.esperar(15);
		palco.conferir(!dele(palco, MestreEntity::sentado), "tirado do lugar, levanta");
		boolean sentou = false;
		double maiorPulo = 0;
		Vec3 onde = dele(palco, MestreEntity::position);
		for (int i = 0; i < 260 && !sentou; i++) {
			palco.esperar(1);
			final Vec3 agora = dele(palco, MestreEntity::position);
			maiorPulo = Math.max(maiorPulo, agora.distanceTo(onde)); // quem reaparece no banco dá um pulo só, comprido
			onde = agora;
			sentou = dele(palco, m -> m.sentado() && m.campo().assento().distanceTo(m.position()) < 0.3);
		}
		palco.conferir(sentou && maiorPulo < 1.6, "volta andando e senta no mesmo banco (maior passo: " + maiorPulo + ")");
		// preso numa gaiola não há caminho: reaparece no banco
		palco.fazerNoServidor(p -> ele.teleportTo(20.5, -60, 20.5));
		palco.comando("fill 19 -60 19 21 -57 21 minecraft:stone outline");
		palco.conferir(ate(palco, 400, m -> m.sentado() && m.campo().assento().distanceTo(m.position()) < 0.3), "sem caminho, reaparece no banco");
		palco.comando("fill 19 -60 19 21 -57 21 minecraft:air");
		// alguém construiu em cima da fogueira: ele se ajeita por perto
		final var antes = dele(palco, MestreEntity::campo);
		palco.comando("fill " + antes.fogueira().getX() + " -60 " + antes.fogueira().getZ() + " " + antes.fogueira().getX() + " -58 " + antes.fogueira().getZ() + " minecraft:stone");
		palco.conferir(ate(palco, 200, m -> m.campo() != null && !m.campo().equals(antes)), "construíram na fogueira: acampa de novo ali perto");
		palco.comando("fill " + antes.fogueira().getX() + " -60 " + antes.fogueira().getZ() + " " + antes.fogueira().getX() + " -58 " + antes.fogueira().getZ() + " minecraft:air");
		// calçaram o terreiro inteiro: não há outro canto, ele fica sem fogueira e o jogo segue
		trazer(palco, "faisca");
		ate(palco, 120, m -> !m.tocando());
		final var f = dele(palco, m -> m.campo().fogueira());
		final String volta = (f.getX() - 14) + " -61 " + (f.getZ() - 14) + " " + (f.getX() + 14) + " -61 " + (f.getZ() + 14);
		palco.comando("fill " + volta + " minecraft:oak_planks");
		palco.comando("setblock " + f.getX() + " -60 " + f.getZ() + " minecraft:stone");
		palco.conferir(ate(palco, 200, m -> m.campo() == null), "calçaram tudo em volta: o acampamento acaba");
		palco.esperar(60);
		palco.conferir(dele(palco, m -> !m.isRemoved() && !m.sentado()), "e o Mestre continua por ali, de pé");
		palco.comando("setblock " + f.getX() + " -60 " + f.getZ() + " minecraft:air");
		palco.comando("fill " + volta + " minecraft:grass_block");
	}

	// ---------------------------------------------------------------- treino

	private void treino(Palco palco) {
		trazer(palco, "verdejar");
		final UUID aluno = palco.bando("taturico:20", "axococo:20", "pirococo:20").get(0);
		final var campo = dele(palco, MestreEntity::campo);
		// com a tela aberta ele espera, mesmo com os dias vencidos
		faltam(palco, 0);
		palco.fazerNoServidor(p -> ele.interact(p, InteractionHand.MAIN_HAND));
		palco.conferir(palco.esperarAte(40, () -> "TelaMestre".equals(palco.tela())), "a conversa abre");
		palco.esperar(50);
		palco.conferir(dele(palco, m -> !m.indoEmbora() && !m.isRemoved()), "com a tela aberta ele não parte");
		palco.fazerNoServidor(p -> ele.testeChegou(p.level().getGameTime()));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(5);
		palco.fazerNoServidor(p -> ele.interact(p, InteractionHand.MAIN_HAND));
		palco.esperarAte(40, () -> "TelaMestre".equals(palco.tela()));
		palco.esperar(5);
		palco.foto("conversa");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(5);
		palco.conferir(!dele(palco, MestreEntity::ocupado), "fechou a tela, a conversa acabou");

		palco.comando("tick rate 20");
		PlumasCena.treinar(palco, aluno, "verdejar");
		palco.conferir(dele(palco, m -> m.campoAVista() == null && campo.equals(m.campo())), "durante o treino o acampamento sai da frente, mas o lugar fica guardado");
		faltam(palco, 0);
		palco.esperar(50);
		palco.conferir(dele(palco, m -> !m.indoEmbora() && !m.isRemoved()), "no meio do treino ele não parte");
		palco.fazerNoServidor(p -> ele.testeChegou(p.level().getGameTime()));
		palco.conferir(PlumasCena.vencer(palco), "o treino acaba");
		palco.comando("tick rate 60");
		palco.conferir(ate(palco, 300, m -> campo.equals(m.campoAVista())), "o acampamento volta para o mesmo lugar");
		palco.conferir(ate(palco, 300, m -> m.sentado() && campo.assento().distanceTo(m.position()) < 0.3), "e ele volta para o banco");
		palco.foto("depois_do_treino");

		// a Torcida pode ter gritado um nome de guerra: a tela dele chega um pouco depois e fecha antes da conferência
		palco.esperarAte(120, () -> "TelaNome".equals(palco.tela()));
		EscadaCena.livre(palco);
		// pacotes que mentem não fazem nada
		final int meu = palco.noServidor(Entity::getId);
		palco.fazerNoCliente(mc -> {
			ClientPlayNetworking.send(new Mestres.Fechar(meu));
			ClientPlayNetworking.send(new Mestres.Fechar(-7));
			ClientPlayNetworking.send(new Mestres.Treinar(meu, aluno, "G001"));
			ClientPlayNetworking.send(new Mestres.Treinar(ele.getId(), UUID.randomUUID(), "G001"));
			ClientPlayNetworking.send(new Mestres.Treinar(ele.getId(), aluno, "não existe"));
		});
		palco.esperar(20);
		palco.conferirIgual("nenhuma", palco.tela(), "pacote mentiroso não começa treino");
	}

	// ---------------------------------------------------------------- partida

	private void partida(Palco palco) {
		trazer(palco, "faisca");
		palco.esperar(100);
		PlumasCena.LEU.clear();
		faltam(palco, 0);
		palco.conferir(ate(palco, 25, MestreEntity::indoEmbora), "passados os três dias, ele parte");
		palco.esperar(8);
		palco.conferir(dele(palco, m -> m.acenando() && !m.fogoAceso() && !m.sentado()), "apaga o fogo e acena");
		palco.conferirIgual(1L, PlumasCena.leu(palco, "mestres.adeus", Mestres.nome("faisca")), "despede-se de quem está perto");
		palco.foto("adeus");
		palco.fazerNoServidor(p -> ele.interact(p, InteractionHand.MAIN_HAND));
		palco.esperar(5);
		palco.conferirIgual("nenhuma", palco.tela(), "de saída, não começa conversa");
		palco.conferir(ate(palco, 80, m -> m.campoAVista() == null), "recolhe o acampamento");
		final Vec3 de = dele(palco, MestreEntity::position);
		palco.esperar(50);
		palco.foto("na_estrada");
		palco.conferir(dele(palco, m -> m.isRemoved() || m.position().distanceTo(de) > 3), "sai andando");
		palco.conferir(ate(palco, 260, MestreEntity::isRemoved), "e some");
		palco.conferirIgual(List.of(), sobras(palco), "não fica nada para trás");
		palco.conferir(!MapaCena.noMapa(palco, "mestre"), "nem no mapa");
		palco.conferir(palco.noServidor(Mestres::chegarPerto) != null, "a vaga abre para outro");
	}

	/** Longe o bastante para o lugar descarregar; o relógio do mundo pula este tanto, e de volta. */
	private void ausente(Palco palco, long pula) {
		palco.comando("tp @p 1200.5 -60 1200.5 0 0");
		// o Minecraft só carrega e descarrega um lugar quando sobra tempo no tique: com o relógio três vezes mais depressa quase nunca sobra
		palco.comando("tick rate 10");
		palco.conferir(ate(palco, 1200, m -> m.getRemovalReason() == Entity.RemovalReason.UNLOADED_TO_CHUNK), "o lugar descarregou");
		palco.fazerNoServidor(p -> ((net.minecraft.world.level.storage.ServerLevelData) p.level().getLevelData()).setGameTime(p.level().getGameTime() + pula));
		palco.esperar(5);
		palco.comando("tp @p 0.5 -60 -6.5 0 5");
		palco.chegar();
		palco.comando("tick rate 60");
		palco.esperar(40);
	}

	private void descarregado(Palco palco) {
		trazer(palco, "mare");
		palco.esperar(20);
		final UUID quem = dele(palco, Entity::getUUID);
		final var campo = dele(palco, MestreEntity::campo);
		final long parte = palco.noServidor(p -> p.level().getGameTime() + ele.falta());
		ausente(palco, 0);
		palco.conferirIgual(1, sobras(palco).size(), "ao voltar há um Mestre só");
		ele = palco.noServidor(FogueiraCena::mestre);
		palco.conferir(ele != null && dele(palco, m -> quem.equals(m.getUUID()) && campo.equals(m.campo()) && "mare".equals(m.slug()) && m.fogoAceso()),
				"é o mesmo, com a fogueira no mesmo lugar");
		palco.conferirIgual(parte, palco.noServidor(p -> p.level().getGameTime() + ele.falta()), "e a data da partida é a mesma");
		palco.conferir(ate(palco, 300, m -> m.sentado() && campo.assento().distanceTo(m.position()) < 0.3), "volta a sentar no banco");
		// os dias acabam com o lugar descarregado
		faltam(palco, 7000);
		ausente(palco, 7000);
		palco.conferirIgual(List.of(), sobras(palco), "os dias passaram com ninguém por perto: ao voltar ele já se foi, sem deixar nada");
	}

	private void mundoAntigo(Palco palco) {
		trazer(palco, "ventania");
		palco.fazerNoServidor(p -> ele.testeChegou(-1));
		palco.comando("tp @p 0.5 -60 -55.5 0 0");
		palco.esperar(45);
		palco.conferir(dele(palco, m -> m.falta() < 0 && m.campo() == null), "Mestre de mundo antigo, longe de todos, não conta os dias");
		palco.comando("tp @p 0.5 -60 -36.5 0 0");
		palco.conferir(ate(palco, 45, m -> m.falta() > ESTADIA - 60), "com alguém a menos de 48 blocos, começa a contar");
		palco.conferir(dele(palco, m -> m.campo() != null && m.fogoAceso()), "e acende a fogueira");
	}

	private void apagado(Palco palco) {
		trazer(palco, "terreiro");
		palco.comando("kill @e[type=galetocraft:mestre]");
		palco.conferir(ate(palco, 60, MestreEntity::isRemoved), "/kill tira o Mestre");
		palco.conferirIgual(List.of(), sobras(palco), "e a fogueira some com ele");
		palco.conferirIgual(0, palco.noCliente(mc -> mc.level.getEntitiesOfClass(MestreEntity.class, mc.player.getBoundingBox().inflate(200)).size()), "na tela também");
	}

	// ---------------------------------------------------------------- convidado

	private void convidado(Palco palco) {
		palco.limpar();
		final int[] cliques = { 0 };
		palco.conferir(palco.noServidor(p -> Mestres.convidar((ServerLevel) p.level(), "ninguém", p.position(), 0)) == null, "não se convida quem não existe");
		ele = palco.noServidor(p -> {
			final MestreEntity m = Mestres.convidar((ServerLevel) p.level(), "mare", new Vec3(0.5, -60, 5.5), 180);
			m.sentar(true);
			m.aoClicar(j -> cliques[0]++);
			return m;
		});
		palco.esperar(60);
		palco.conferir(dele(palco, m -> m.convidado() && m.sentado() && m.campo() == null && m.falta() < 0 && !m.indoEmbora() && m.position().distanceTo(new Vec3(0.5, -60, 5.5)) < 0.05),
				"o convidado fica exatamente onde foi posto, sem fogueira e sem contar dias");
		palco.foto("convidado");
		palco.fazerNoServidor(p -> ele.interact(p, InteractionHand.MAIN_HAND));
		palco.conferirIgual(1, cliques[0], "clicar nele chama quem o convidou");
		final MestreEntity viajante = palco.noServidor(Mestres::chegarPerto);
		palco.conferir(viajante != null, "o convidado não ocupa a vaga dos viajantes");
		palco.fazerNoServidor(p -> {
			if (viajante != null)
				viajante.discard();
			ele.irEmbora();
		});
		palco.esperar(8);
		palco.conferir(dele(palco, MestreEntity::acenando), "mandado embora, acena");
		palco.conferir(ate(palco, 260, MestreEntity::isRemoved), "sai andando e some");
		// não é salvo com o mundo
		ele = palco.noServidor(p -> Mestres.convidar((ServerLevel) p.level(), "faisca", new Vec3(0.5, -60, 5.5), 180));
		palco.esperar(5);
		palco.conferir(!dele(palco, MestreEntity::shouldBeSaved), "o convidado não é salvo com o mundo");
		palco.fazerNoServidor(p -> ele.discard());
	}
}
