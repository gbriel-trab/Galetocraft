package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.client.mundo.PenaDouradaParticle;
import br.galetocraft.client.tela.TelaEquipe;
import br.galetocraft.client.tela.TelaGaleto;
import br.galetocraft.client.tela.TelaPlantel;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.client.tela.TelaTroca;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.lacos.Troca;
import br.galetocraft.registro.ModEntidades;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.teste.Rede;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * O galeto de pena dourada: o rastro ao lado de um comum (de dia, de noite e no mato alto), o sorteio de quem nasce, a captura,
 * as telas, o braço, a montaria, o poleiro, a entrada na Rinha, a troca e sair e voltar. GALETO_PENA=telas,troca... roda só
 * algumas partes; com GALETO_DEDICADO=PenaDourada, só sair do servidor e entrar de novo.
 */
public final class PenaDouradaCena implements CenaNoJogo {
	private static final String SO = System.getenv().getOrDefault("GALETO_PENA", "");
	private static final BlockPos POLEIRO = new BlockPos(0, -60, 8);
	private Palco palco;
	/** Penas que o cliente já desenhou e já foram contadas. */
	private final Set<Object> vistas = Collections.newSetFromMap(new IdentityHashMap<>());

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		if (Rede.dedicado()) {
			reabrir();
			return;
		}
		palco.limpar();
		if (parte("rastro"))
			rastro();
		if (parte("sorteio"))
			sorteio();
		if (parte("longe"))
			longe();
		if (parte("captura"))
			captura();
		if (parte("telas"))
			telas();
		if (parte("braco"))
			braco();
		if (parte("montado"))
			montado();
		if (parte("poleiro"))
			poleiro();
		if (parte("rinha"))
			rinha();
		if (parte("troca"))
			troca();
		palco.limpar();
	}

	private static boolean parte(String nome) {
		return SO.isEmpty() || List.of(SO.split(",")).contains(nome);
	}

	// ---------------------------------------------------------------- contar as penas que o jogador vê

	@SuppressWarnings("unchecked")
	private static Collection<Object> todas(Minecraft mc) {
		try {
			final var campo = ParticleEngine.class.getDeclaredField("particles");
			campo.setAccessible(true);
			final List<Object> l = new ArrayList<>();
			for (ParticleGroup<?> g : ((Map<Object, ParticleGroup<?>>) campo.get(mc.particleEngine)).values())
				g.getAll().stream().filter(PenaDouradaParticle.class::isInstance).forEach(l::add);
			return l;
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	/** Onde estão as penas que apareceram desde a última pergunta. */
	private List<Vec3> novas() {
		return palco.noCliente(mc -> todas(mc).stream().filter(vistas::add).map(p -> ((PenaDouradaParticle) p).getBoundingBox().getCenter()).toList());
	}

	/** Deixa passar estes ticks e devolve as penas que nasceram, cada uma vista logo que nasceu. */
	private List<Vec3> durante(int ticks) {
		novas();
		final List<Vec3> l = new ArrayList<>();
		for (int i = 0; i < ticks; i++) {
			palco.esperar(1);
			l.addAll(novas());
		}
		return l;
	}

	/** Espera cair a próxima pena e, uns ticks depois, tira a foto dela no ar. */
	private void fotoComPena(String nome, int depois) {
		novas();
		palco.esperarAte(100, () -> !novas().isEmpty());
		palco.esperar(depois);
		palco.foto(nome);
	}

	// ---------------------------------------------------------------- o rastro

	/** Põe um indomado ali, com ou sem a marca, que só anda por ordem da cena. */
	private UUID indomado(String especie, double x, double z, boolean marca) {
		palco.comando(String.format(java.util.Locale.ROOT, "summon galetocraft:%s %s -60 %s", especie, x, z));
		palco.esperar(1);
		return palco.noServidor(p -> {
			final GaloEntity g = LutaDeTeste.indomados(p).stream().filter(e -> Math.hypot(e.getX() - x, e.getZ() - z) < 0.5).findFirst().orElseThrow();
			g.individuo().definirPenaDourada(marca);
			g.guiar(true);
			g.getNavigation().stop();
			return g.getUUID();
		});
	}

	private static GaloEntity achar(ServerPlayer p, UUID id) {
		return ((ServerLevel) p.level()).getEntity(id) instanceof GaloEntity g ? g : null;
	}

	/** Manda andar até ali e o mantém andando até chegar ou o tempo acabar. Devolve as penas que nasceram. */
	private List<Vec3> andar(int ticks, double z, UUID... quem) {
		novas();
		final List<Vec3> l = new ArrayList<>();
		for (int i = 0; i < ticks; i++) {
			if (i % 10 == 0)
				palco.fazerNoServidor(p -> {
					for (UUID id : quem) {
						final GaloEntity g = achar(p, id);
						g.guiar(true);
						g.setDormindo(false);
						if (g.getNavigation().isDone())
							g.getNavigation().moveTo(g.getX(), -60, z, g.modPasseio());
					}
				});
			palco.esperar(1);
			l.addAll(novas());
		}
		return l;
	}

	/** A câmera olha para o rastro dele: tantos blocos para o lado, para trás e para cima. */
	private void olhar(UUID id, double lado, double atras, double alto) {
		palco.fazerNoServidor(p -> {
			final Vec3 g = achar(p, id).position(), olho = g.add(lado, alto, -atras), d = g.add(0, 0.3, -1).subtract(olho);
			p.connection.teleport(olho.x, olho.y - p.getEyeHeight(), olho.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
		});
		palco.esperar(3);
	}

	private void rastro() {
		palco.comando("gamemode spectator @p");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.comando("tp @p 6 -58 -4 60 15");
		final UUID comum = indomado("espinhoco", -1.5, -6, false), dourado = indomado("espinhoco", 1.5, -6, true);
		final double de = palco.noServidor(p -> achar(p, dourado).getZ());
		final List<Vec3> penas = andar(200, 12, comum, dourado);
		olhar(dourado, 4.2, 2.6, 2.2);
		palco.foto("1_dia");
		final double andou = palco.noServidor(p -> achar(p, dourado).getZ()) - de, comumAndou = palco.noServidor(p -> achar(p, comum).getZ()) - de;
		palco.log("andou " + andou + " e o comum " + comumAndou + "; penas " + penas.size());
		palco.conferir(comumAndou > 3, "o comum andou ao lado");
		palco.conferir(andou > 3 && penas.size() >= (int) (andou / 1.6) && penas.size() <= andou / 1.2 + 1, "uma pena a cada passo largo: " + penas.size() + " em " + andou);
		palco.conferir(penas.stream().allMatch(v -> Math.abs(v.x - 1.5) < 1.2), "todas no rastro dele, nenhuma no do comum: " + penas);
		palco.conferir(penas.stream().allMatch(v -> v.y > -60 && v.y < -58.5), "na altura dele");
		palco.fazerNoServidor(p -> achar(p, dourado).getNavigation().stop());
		palco.esperar(20);
		palco.conferirIgual(0, durante(80).size(), "parado, nenhuma");
		palco.conferirIgual(0, palco.noCliente(mc -> todas(mc).size()), "e as que caíram já sumiram");

		palco.comando("time set midnight");
		andar(90, 12, comum, dourado);
		olhar(dourado, 4.2, 2.6, 2.2);
		palco.foto("2_noite");
		palco.comando("time set noon");
		palco.comando("fill -6 -60 -10 6 -60 10 short_grass replace air");
		palco.comando("fill -6 -60 -10 -3 -60 10 tall_grass[half=lower] replace short_grass");
		palco.comando("fill -6 -59 -10 -3 -59 10 tall_grass[half=upper] replace air");
		palco.fazerNoServidor(p -> List.of(comum, dourado).forEach(id -> achar(p, id).snapTo(id == comum ? -1.5 : 1.5, -60, -8, 0, 0)));
		andar(90, 8, comum, dourado);
		olhar(dourado, 3, 3.4, 2.6);
		palco.foto("3_mato");
		palco.comando("fill -6 -60 -10 6 -59 10 air");

		// de perto, por trás: a pena no ar e no chão
		palco.fazerNoServidor(p -> achar(p, comum).discard());
		palco.fazerNoServidor(p -> achar(p, dourado).snapTo(0.5, -60, -4, 0, 0));
		andar(80, 9, dourado);
		olhar(dourado, 1.6, 3.6, 1.1);
		palco.foto("4_perto");
		palco.semNinguem();
		// uma espécie que anda ligeiro deixa mais de uma no chão
		final UUID ligeiro = indomado("cocorrego", 0.5, -8, true);
		andar(100, 12, ligeiro);
		olhar(ligeiro, 4.4, 3.2, 1.9);
		palco.foto("4_ligeiro");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.limpar();
	}

	// ---------------------------------------------------------------- quem nasce com ela

	private void sorteio() {
		final int[] n = palco.noServidor(p -> {
			final ServerLevel mundo = (ServerLevel) p.level();
			int marcados = 0, feitos = 0;
			for (int i = 0; i < 6000; i++) {
				final GaloEntity g = ModEntidades.GALOS.get(i % ModEntidades.GALOS.size()).create(mundo, EntitySpawnReason.EVENT);
				g.finalizeSpawn(mundo, mundo.getCurrentDifficultyAt(p.blockPosition()), EntitySpawnReason.EVENT, null);
				feitos++;
				marcados += g.individuo().penaDourada() ? 1 : 0;
			}
			return new int[] { feitos, marcados };
		});
		palco.conferir(n[1] > 20 && n[1] < 120, "de " + n[0] + " que nascem no mato, " + n[1] + " com a pena (perto de 60)");
	}

	/** O jogador vai para longe, o pedaço do mundo é guardado no arquivo, e ele volta. */
	private void longe() {
		final UUID id = indomado("espinhoco", 0.5, 6, true), outro = indomado("espinhoco", 3.5, 6, false);
		palco.fazerNoServidor(p -> List.of(id, outro).forEach(u -> achar(p, u).setPersistenceRequired()));
		palco.comando("tp @p 1000.5 -60 0.5 0 0");
		palco.conferir(palco.esperarAte(1200, () -> palco.noServidor(p -> achar(p, id) == null)), "longe, ele foi guardado no arquivo");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.chegar();
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> achar(p, id) != null && achar(p, outro) != null)), "e voltou");
		palco.conferir(palco.noServidor(p -> achar(p, id).individuo().penaDourada()), "ainda com a pena dourada");
		palco.conferir(palco.noServidor(p -> !achar(p, outro).individuo().penaDourada()), "e o comum, ainda sem");
		palco.semNinguem();
	}

	// ---------------------------------------------------------------- capturar

	private boolean ultimoTemPena() {
		return palco.noServidor(p -> EquipeTreinador.de(p).equipe().getLast().individuo().penaDourada())
				&& palco.noCliente(mc -> EquipeTreinador.de(mc.player).equipe().getLast().individuo().penaDourada());
	}

	private void captura() {
		palco.bando("taturico:20");
		palco.fazerNoServidor(p -> p.getInventory().setItem(0, new ItemStack(ModItens.PENA_CAPTURA)));
		final UUID id = indomado("espinhoco", 0.5, 5, true);
		palco.conferir(palco.noServidor(p -> {
			final GaloEntity alvo = achar(p, id);
			for (int i = 0; i < 400 && alvo.isAlive(); i++)
				CapturaPena.tentar(p, p.getInventory().getItem(0), alvo);
			return !alvo.isAlive();
		}), "a Pena o pega no mundo");
		palco.esperar(3);
		palco.conferir(ultimoTemPena(), "no Bando ele continua com a pena dourada, também para quem olha a tela");
		palco.semNinguem();

		palco.bando("taturico:30");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "espinhoco:12"), "a Rinha abre");
		palco.fazerNoServidor(p -> LutaDeTeste.indomados(p).getFirst().individuo().definirPenaDourada(true));
		for (int i = 0; i < 60 && LutaDeTeste.suaVez(palco); i++) {
			LutaDeTeste.acelerar(palco, true);
			palco.fazerNoServidor(GerenciadorRinhas::testeEnfraquecerAdversario);
			palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("captura", 0));
			palco.esperar(2);
		}
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).equipe().size()) == 2 && ultimoTemPena(), "capturado na Rinha, também");
		palco.limpar();
	}

	// ---------------------------------------------------------------- as telas

	/** O bando do teste, com a pena dourada nestes lugares (Bando e Plantel numa fila só). */
	private List<UUID> bandoCom(List<Integer> marcados, String... galetos) {
		final List<UUID> ids = palco.bando(galetos);
		palco.fazerNoServidor(p -> {
			for (int i : marcados)
				EquipeTreinador.de(p).achar(ids.get(i)).individuo().definirPenaDourada(true);
			EquipeTreinador.gravar(p, EquipeTreinador.de(p).copia());
		});
		palco.esperar(4);
		return ids;
	}

	private void telas() {
		final List<UUID> ids = bandoCom(List.of(0, 1, 2, 4, 6, 9), "espinhoco:12", "carangoco:22", "quetzalcoco:40", "vagalo:9", "taturico:14", "pirococo:26", "axococo:7",
				"cocorak:31", "faiscoco:8", "quartzalo:18", "libeloco:19");
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).mudar(ids.get(4), g -> g.comMemoria(g.memoria().comApelido("#teimoso")))
				.mudar(ids.get(6), g -> g.comMemoria(g.memoria().comFavorito(true)))));
		palco.esperar(4);
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		fotosDasTelas(ids, "");
		palco.contexto.getInput().resizeWindow(1920, 1080);
		palco.esperar(3);
		fotosDasTelas(ids, "_grande");
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.esperar(3);
	}

	private void fotosDasTelas(List<UUID> ids, String fim) {
		for (int i : new int[] { 0, 2, 3 }) {
			palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaleto(null, EquipeTreinador.de(mc.player).achar(ids.get(i)))));
			palco.esperar(3);
			if (i == 0)
				Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaGaleto) mc.screen).testePena()));
			else
				Ponteiro.mover(palco, 2, 2);
			palco.esperar(4);
			palco.foto("5_ficha" + i + fim);
		}
		palco.conferir(palco.noCliente(mc -> ((TelaGaleto) mc.screen).testePena() == null), "na ficha do comum não há peninha");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaEquipe()));
		Ponteiro.mover(palco, 2, 2);
		palco.esperar(8);
		palco.foto("6_bando" + fim);
		final double[] cartao = palco.noCliente(mc -> ((TelaEquipe) mc.screen).testeLevar(1));
		Ponteiro.mover(palco, cartao[0] - 20, cartao[1] + 65);
		palco.esperar(3);
		palco.foto("6_bando_dica" + fim);
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaPlantel(null)));
		Ponteiro.mover(palco, 2, 2);
		palco.esperar(8);
		palco.foto("7_plantel" + fim);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	// ---------------------------------------------------------------- no braço, montado e no poleiro

	private void braco() {
		bandoCom(List.of(0), "taturico:12", "axococo:9");
		palco.fazerNoServidor(p -> ColoEMontaria.pedir(p, null));
		palco.esperar(10);
		Olhar.deFora(palco, 60, 8, 3.4);
		palco.conferirIgual(0, durante(60).size(), "no braço de quem está parado, nenhuma");
		palco.contexto.getInput().holdKey((Options o) -> o.keyUp);
		final List<Vec3> penas = durante(90);
		fotoComPena("8_braco", 5);
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUp);
		palco.conferir(penas.size() >= 2 && penas.size() <= 7, "andando com ele no braço, uma de vez em quando: " + penas.size());
		palco.fazerNoServidor(ColoEMontaria::recolher);
		// o segundo é comum
		palco.fazerNoServidor(p -> ColoEMontaria.pedir(p, EquipeTreinador.de(p).equipe().get(1).id()));
		palco.contexto.getInput().holdKey((Options o) -> o.keyUp);
		palco.conferirIgual(0, durante(60).size(), "com o comum no braço, nenhuma");
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUp);
		palco.fazerNoServidor(ColoEMontaria::recolher);
		Olhar.deDentro(palco);
		palco.limpar();
	}

	private void montado() {
		bandoCom(List.of(0), "cocorak:20");
		palco.fazerNoServidor(p -> ColoEMontaria.pedir(p, null));
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> p.isPassenger())), "montou");
		Olhar.deFora(palco, 50, 10, 6);
		palco.conferirIgual(0, durante(40).size(), "montado e parado, nenhuma");
		palco.contexto.getInput().holdKey((Options o) -> o.keyUp);
		final double de = palco.noServidor(p -> p.getZ());
		final List<Vec3> penas = durante(60);
		final double andou = palco.noServidor(p -> p.getZ()) - de;
		fotoComPena("9_montado", 3);
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUp);
		palco.conferir(penas.size() >= 1 && penas.size() <= andou / 3.5 + 1, "montado e andando, uma de vez em quando: " + penas.size() + " em " + andou + " blocos");
		palco.fazerNoServidor(ColoEMontaria::recolher);
		Olhar.deDentro(palco);
		palco.limpar();
	}

	private static List<GaloEntity> moradores(ServerPlayer p) {
		return p.level().getBlockEntity(POLEIRO) instanceof PoleiroMemoria m ? Moradores.testeCorpos(m) : List.of();
	}

	private void poleiro() {
		palco.comando("time set 6000");
		final List<UUID> ids = bandoCom(List.of(0), "taturico:12", "axococo:9", "vagalo:8");
		palco.comando("tp @p 0.5 -60 3.5 0 10");
		palco.esperar(3);
		palco.conferir(palco.noServidor(p -> PoleiroCena.por(p, POLEIRO)), "o poleiro entra");
		palco.fazerNoServidor(p -> ids.forEach(id -> Moradores.atender(p, new Moradores.Morar(POLEIRO, id, true))));
		palco.esperar(30);
		palco.conferirIgual(3, palco.noServidor(p -> moradores(p).size()), "três moram nele");
		palco.conferirIgual(1L, palco.noServidor(p -> moradores(p).stream().filter(g -> g.individuo().penaDourada()).count()), "e um tem a pena dourada");
		novas();
		boolean pulando = false;
		int passeio = 0, noPulo = 0;
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.comando("time set 11350");
		for (int i = 0; i < 700; i++) {
			palco.esperar(1);
			final int n = novas().size();
			// bem acima do chão: os saltinhos de quem se encara na disputa não contam
			final boolean noAr = palco.noServidor(p -> moradores(p).stream().anyMatch(g -> g.individuo().penaDourada() && g.getY() > -59.4));
			if (noAr) {
				noPulo += n;
				if (n > 0 && !pulando) {
					pulando = true;
					palco.esperar(3);
					palco.foto("10_poleiro_pulo");
				}
			} else
				passeio += n;
		}
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.log("no poleiro: " + passeio + " penas no chão e " + noPulo + " no pulo");
		palco.conferir(passeio > 0, "andando no terreiro, caem penas");
		palco.conferir(noPulo > 0, "e ao pular para a vara também");
		palco.comando("setblock 0 -60 8 air");
		palco.fazerNoServidor(p -> p.setAttached(Moradores.TIPO, Map.of()));
		palco.limpar();
	}

	// ---------------------------------------------------------------- a Rinha

	private void rinha() {
		bandoCom(List.of(0), "pirococo:14", "taturico:12");
		palco.comando("tp @p 0.5 -60 -4 0 10");
		palco.comando("summon galetocraft:espinhoco 0.5 -60 4 {Rotation:[180f,0f],NoAI:1b}");
		palco.esperar(10);
		palco.fazerNoServidor(p -> LutaDeTeste.indomados(p).getFirst().individuo().definirPenaDourada(true));
		palco.conferir(LutaDeTeste.lancar(palco), "a Rinha abre");
		final List<Vec3> penas = durante(34);
		palco.conferirIgual(0, penas.size(), "atrás da faixa VS, nenhuma: ninguém as veria");
		penas.addAll(durante(5));
		palco.foto("11_rinha_a");
		penas.addAll(durante(12));
		palco.foto("11_rinha_b");
		final Vec3[] onde = palco.noServidor(p -> Palco.galetos(p).stream().filter(g -> g.emRinha()).sorted(java.util.Comparator.comparing(g -> g.papel() != Papel.EM_CAMPO))
				.map(GaloEntity::position).toArray(Vec3[]::new));
		for (int i = 0; i < 2; i++) {
			final Vec3 dele = onde[i], outro = onde[1 - i];
			final long suas = penas.stream().filter(v -> v.distanceTo(dele) < v.distanceTo(outro)).count();
			palco.conferir(suas >= 8 && suas <= 16, (i == 0 ? "o seu" : "o outro") + " entra com uma dúzia de penas: " + suas);
		}
		palco.conferirIgual(24, penas.size(), "duas dúzias ao todo");
		palco.conferir(LutaDeTeste.suaVez(palco), "é a vez do jogador");
		palco.conferirIgual(0, durante(20).size(), "e durante a luta, nenhuma");
		novas();
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("troca", 1));
		palco.conferirIgual(0, durante(40).size(), "o comum que entra no lugar dele não solta nenhuma");
		LutaDeTeste.suaVez(palco);
		novas();
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("troca", 0));
		palco.conferirIgual(12, durante(60).size(), "e ele, voltando a campo, solta a dúzia dele");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		palco.esperar(20);
		palco.limpar();

		// do braço para a arena: as penas caem onde ele pousa
		bandoCom(List.of(0), "taturico:12");
		palco.fazerNoServidor(p -> ColoEMontaria.pedir(p, null));
		palco.esperar(6);
		palco.conferir(LutaDeTeste.contraIndomado(palco, "espinhoco:9"), "a Rinha abre com ele no braço");
		penas.clear();
		penas.addAll(durante(60));
		final Vec3 pouso = palco.noServidor(p -> Palco.galetos(p).stream().filter(g -> g.papel() == Papel.EM_CAMPO).findFirst().orElseThrow().position());
		palco.conferir(penas.stream().filter(v -> v.distanceTo(pouso) < 2.2).count() == 12, "pulou do braço e soltou a dúzia no lugar dele: " + penas.size());
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		palco.esperar(20);
		palco.fazerNoServidor(ColoEMontaria::recolher);
		palco.limpar();
	}

	// ---------------------------------------------------------------- a troca

	private void troca() {
		final List<UUID> meus = bandoCom(List.of(0), "espinhoco:24", "axococo:19");
		final UUID dele = palco.noServidor(p -> {
			final ServerPlayer z = Compadre.entrar(p, "Zeca", 0.5, 3.2, "carangoco:26", "cocorrego:17");
			z.snapTo(0.5, -60, 3.2, 180, 0);
			z.setYHeadRot(180);
			final Guardado g = EquipeTreinador.de(z).equipe().getFirst();
			g.individuo().definirPenaDourada(true);
			EquipeTreinador.gravar(z, EquipeTreinador.de(z).mudar(g.id(), q -> q.comMemoria(q.memoria().comApelido("#teimoso"))));
			return g.id();
		});
		palco.esperar(20);
		palco.fazerNoServidor(p -> {
			final ServerPlayer z = Compadre.achar(p, "Zeca");
			Troca.clicar(z, p);
			Troca.clicar(p, z);
			Troca.oferecer(p, meus.get(0));
			Troca.oferecer(z, dele);
		});
		palco.esperar(8);
		palco.conferirIgual("TelaTroca", palco.tela(), "a troca abre");
		Ponteiro.mover(palco, 2, 2);
		palco.foto("12_troca");
		Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaTroca) mc.screen).testeLugar("fechar")));
		final int[] t = Ponteiro.tela(palco);
		Ponteiro.mover(palco, t[0] / 2.0 + 120, t[1] / 2.0 - 75);
		palco.esperar(3);
		palco.foto("12_troca_dica");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(40);
		palco.foto("12_troca_no_ar");
		palco.contexto.getInput().holdKey(o -> o.keyShift);
		palco.fazerNoServidor(p -> Compadre.teclas(Compadre.achar(p, "Zeca"), false, true));
		palco.esperar(10);
		palco.contexto.getInput().releaseKey(o -> o.keyShift);
		palco.fazerNoServidor(p -> Compadre.teclas(Compadre.achar(p, "Zeca"), false, false));
		palco.esperar(6);
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(Compadre.achar(p, "Zeca")).achar(meus.get(0)) instanceof Guardado g && g.individuo().penaDourada()),
				"o que foi para o Zeca continua com a pena");
		palco.conferir(palco.noCliente(mc -> EquipeTreinador.de(mc.player).achar(dele) instanceof Guardado g && g.individuo().penaDourada()), "e o que veio dele também");
		palco.fazerNoServidor(p -> Compadre.sair(p, "Zeca"));
		palco.limpar();
	}

	// ---------------------------------------------------------------- sair e entrar de novo

	private void reabrir() {
		final List<UUID> ids = bandoCom(List.of(0, 5), "taturico:12", "pirococo:20", "axococo:9", "vagalo:10", "faiscoco:8", "quartzalo:7");
		palco.fazerNoServidor(p -> ColoEMontaria.pedir(p, ids.get(0)));
		palco.esperar(10);
		palco.conferir(palco.noCliente(mc -> marcados(EquipeTreinador.de(mc.player))).equals(Set.of(ids.get(0), ids.get(5))), "pela rede, a tela sabe quem tem a pena");
		Rede.sair();
		palco.esperar(12);
		Rede.entrar();
		palco.esperar(25);
		palco.conferir(palco.noServidor(p -> marcados(EquipeTreinador.de(p))).equals(Set.of(ids.get(0), ids.get(5))), "saiu e entrou: no servidor, os mesmos dois");
		palco.conferir(palco.noCliente(mc -> marcados(EquipeTreinador.de(mc.player))).equals(Set.of(ids.get(0), ids.get(5))), "e na tela também");
		palco.contexto.getInput().holdKey((Options o) -> o.keyUp);
		final int penas = durante(80).size();
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUp);
		palco.conferir(penas >= 2, "e o do braço continua soltando: " + penas);
		palco.fazerNoServidor(ColoEMontaria::recolher);
	}

	private static Set<UUID> marcados(EquipeTreinador eq) {
		return eq.todos().stream().filter(g -> g.individuo().penaDourada()).map(Guardado::id).collect(java.util.stream.Collectors.toSet());
	}
}
