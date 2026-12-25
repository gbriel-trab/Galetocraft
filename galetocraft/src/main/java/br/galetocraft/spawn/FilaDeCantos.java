package br.galetocraft.spawn;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.BiPredicate;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.mundo.CantoRaro;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Um galo puxa o outro: o canto da manhã passa de galo em galo. O sol nasce, canta quem está mais longe do jogador, depois outro
 * mais perto, um de cada vez, até o que dormiu no alto do poleiro. Só canta quem está mesmo por ali: os do mato, os moradores
 * do poleiro e as visitas que chegam com o dia ({@link Visitas}), cada um do lugar em que está e na voz dele.
 * <p>
 * Uma fila por manhã para cada roda de amigos: quem está perto um do outro ouve a mesma. O som vai só para quem pode ouvir, então
 * quem está debaixo da terra ou numa Rinha não escuta nada, mesmo com um amigo do lado.
 */
public final class FilaDeCantos {
	/** Os números de galetocraft_dados/canto_da_manha.json. */
	record Numeros(int ateOnde, int cantores, int espera, int dura, int menor, int maior, double pertoVolume, double longeVolume) {}

	static final Numeros N = ler();

	/** Depois de cantar, o do alto ainda fica um pouco na vara antes de descer. */
	private static final int RESPIRA = 50;
	/** Do poleiro acordar (23300) ao amanhecer das visitas (23478), com folga. Passou disto, o relógio está parado e não há fila. */
	private static final int SEM_MANHA = 210;

	private static final List<Roda> RODAS = new ArrayList<>();
	/** Quem está no alto de um poleiro e quando cantou (−1 = ainda não). Some junto com o galeto. */
	private static final Map<GaloEntity, Integer> NO_ALTO = new WeakHashMap<>();

	private FilaDeCantos() {}

	private static Numeros ler() {
		try (InputStream in = FilaDeCantos.class.getResourceAsStream("/galetocraft_dados/canto_da_manha.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			return new Numeros(o.get("ate_onde").getAsInt(), o.get("cantores").getAsInt(), o.get("espera").getAsInt(), o.get("dura").getAsInt(),
					o.get("intervalo_menor").getAsInt(), o.get("intervalo_maior").getAsInt(), o.get("volume_perto").getAsDouble(), o.get("volume_longe").getAsDouble());
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo canto_da_manha.json", e);
		}
	}

	// ---------------------------------------------------------------- as contas

	/**
	 * Quantos ticks até o canto seguinte, se ainda faltam tantos cantores.
	 *
	 * @param correram ticks desde o primeiro canto: quem entra no meio (uma visita que demorou) aperta o passo, não estica a manhã
	 */
	static int passo(int correram, int faltam) {
		return Math.clamp((N.dura() - correram) / Math.max(1, faltam), N.menor(), N.maior());
	}

	/** A que altura se ouve quem canta a esta distância, de 0 a 1: ao longe é mais baixo, mas ainda se ouve. */
	static double altura(double distancia) {
		return N.pertoVolume() + (N.longeVolume() - N.pertoVolume()) * Math.clamp(distancia / N.ateOnde(), 0, 1);
	}

	/**
	 * Os mais espalhados: a cada vez entra quem está mais longe de todos os já escolhidos. Sem ninguém certo, começa pelo primeiro.
	 *
	 * @param lugares do mais longe para o mais perto do jogador
	 * @param certos  estes entram de qualquer jeito
	 * @return os índices de quem entrou (os certos não estão aqui)
	 */
	static List<Integer> espalhados(List<Vec3> lugares, List<Vec3> certos, int quantos) {
		final List<Vec3> ja = new ArrayList<>(certos);
		final List<Integer> entram = new ArrayList<>();
		while (entram.size() < Math.min(quantos, lugares.size())) {
			int melhor = -1;
			double folga = -1;
			for (int i = 0; i < lugares.size(); i++) {
				final Vec3 aqui = lugares.get(i);
				final double dele = ja.stream().mapToDouble(aqui::distanceTo).min().orElse(Double.MAX_VALUE);
				if (!entram.contains(i) && dele > folga) {
					melhor = i;
					folga = dele;
				}
			}
			entram.add(melhor);
			ja.add(lugares.get(melhor));
		}
		return entram;
	}

	/** Separa em rodas: quem está perto de alguém da roda é da roda também. */
	static <T> List<List<T>> juntar(List<T> quem, BiPredicate<T, T> perto) {
		final List<List<T>> rodas = new ArrayList<>();
		for (T t : quem) {
			final List<T> nova = new ArrayList<>(List.of(t));
			rodas.removeIf(r -> r.stream().anyMatch(o -> perto.test(o, t)) && nova.addAll(r));
			rodas.add(nova);
		}
		return rodas;
	}

	// ---------------------------------------------------------------- a fila

	/** Uma fila, para os amigos que estão juntos nesta manhã. */
	private static final class Roda {
		final ServerLevel mundo;
		final List<UUID> amigos;
		/** Quem ainda vai cantar. Antes de começar, só as visitas que já chegaram. */
		final Set<GaloEntity> esperam = new LinkedHashSet<>();
		boolean comecou;
		int proximo, primeiro;

		Roda(ServerLevel mundo, List<ServerPlayer> amigos, int agora) {
			this.mundo = mundo;
			this.amigos = amigos.stream().map(ServerPlayer::getUUID).toList();
			this.proximo = agora + N.espera();
		}

		/** Os que podem ouvir agora. */
		List<ServerPlayer> ouvintes() {
			return mundo.players().stream().filter(p -> amigos.contains(p.getUUID()) && !calado(p)).toList();
		}

		/** @return true se a fila acabou */
		boolean tick(int agora) {
			if (agora < proximo)
				return false;
			final List<ServerPlayer> ouvem = ouvintes();
			if (ouvem.isEmpty())
				return true;
			if (!comecou)
				comecar(ouvem, agora);
			esperam.removeIf(g -> !serve(g));
			// quem ainda dorme (o morador que não abriu os olhos) deixa passar a frente
			final GaloEntity vez = esperam.stream().filter(g -> !g.isDormindo())
					.min(Comparator.comparing((GaloEntity g) -> NO_ALTO.containsKey(g)).thenComparing(g -> -longe(g, ouvem))).orElse(null);
			if (vez == null)
				return true;
			esperam.remove(vez);
			cantar(vez, ouvem);
			NO_ALTO.computeIfPresent(vez, (g, antes) -> agora);
			proximo = agora + passo(agora - primeiro, esperam.size()) + mundo.getRandom().nextInt(7) - 3;
			return esperam.isEmpty();
		}

		private void comecar(List<ServerPlayer> ouvem, int agora) {
			comecou = true;
			primeiro = agora;
			final List<GaloEntity> outros = new ArrayList<>();
			for (GaloEntity g : porAli(mundo, ouvem))
				if (roda(g) == this && serve(g) && !esperam.contains(g))
					(NO_ALTO.containsKey(g) ? esperam : outros).add(g);
			outros.removeIf(g -> g.isDormindo() && g.papel() != Papel.MORADOR);
			outros.sort(Comparator.comparingDouble(g -> -longe(g, ouvem)));
			espalhados(outros.stream().map(GaloEntity::position).toList(), esperam.stream().map(GaloEntity::position).toList(), N.cantores() - esperam.size())
					.forEach(i -> esperam.add(outros.get(i)));
		}
	}

	/** Amanheceu neste mundo: uma fila nova para cada roda de amigos. */
	static void amanhecer(ServerLevel mundo, int agora) {
		RODAS.removeIf(r -> r.mundo == mundo);
		final List<ServerPlayer> todos = mundo.players().stream().filter(p -> !p.isSpectator()).toList();
		for (List<ServerPlayer> amigos : juntar(todos, (a, b) -> a.position().closerThan(b.position(), N.ateOnde())))
			RODAS.add(new Roda(mundo, amigos, agora));
		// daqui até o fim da fila, ninguém canta fora de hora
		porAli(mundo, todos).forEach(FilaDeCantos::calar);
	}

	static void tick(MinecraftServer servidor) {
		final int agora = servidor.getTickCount();
		RODAS.removeIf(r -> r.tick(agora));
	}

	static void esquecer() {
		RODAS.clear();
		NO_ALTO.clear();
	}

	/** Este jogador ainda está ouvindo a fila de hoje (ou esperando por ela)? */
	public static boolean temFila(ServerPlayer p) {
		return RODAS.stream().anyMatch(r -> r.mundo == p.level() && r.amigos.contains(p.getUUID()));
	}

	/** Uma visita chegou com o dia: entra na fila no lugar que lhe cabe. Se a fila já acabou, ela canta sozinha ao chegar. */
	static void entrar(GaloEntity visita) {
		final Roda r = roda(visita);
		if (r != null && r.esperam.add(visita))
			calar(visita);
	}

	/** Este galeto está esperando a vez de cantar? */
	public static boolean espera(GaloEntity galeto) {
		return RODAS.stream().anyMatch(r -> r.esperam.contains(galeto));
	}

	/**
	 * O que dormiu no alto do poleiro é o último da fila: ele fica lá em cima até cantar. Quem cuida do poleiro pergunta a cada tick.
	 *
	 * @param acordado há quantos ticks o poleiro acordou
	 * @return false quando ele já pode descer: cantou, ou hoje não há fila para ele
	 */
	public static boolean segura(GaloEntity doAlto, long acordado) {
		final ServerLevel mundo = (ServerLevel) doAlto.level();
		final int agora = mundo.getServer().getTickCount(), cantou = NO_ALTO.computeIfAbsent(doAlto, g -> -1);
		if (cantou >= 0) {
			if (agora - cantou < RESPIRA)
				return true;
			NO_ALTO.remove(doAlto);
			return false;
		}
		final Roda r = roda(doAlto);
		if (r != null && (!r.comecou || r.esperam.contains(doAlto)))
			return true;
		if (Visitas.aindaNoite(mundo)) {
			if (acordado < SEM_MANHA)
				return true;
			// o relógio parou antes de o dia nascer: ele canta sozinho
			cantar(doAlto, mundo.players().stream().filter(p -> !calado(p) && p.position().closerThan(doAlto.position(), N.ateOnde())).toList());
			NO_ALTO.put(doAlto, agora);
			return true;
		}
		NO_ALTO.remove(doAlto);
		return false;
	}

	/** A fila de quem está mais perto deste galeto, se ela ainda não acabou. */
	private static Roda roda(GaloEntity g) {
		final ServerPlayer perto = g.level() instanceof ServerLevel mundo ? Visitas.maisProximo(mundo, g) : null;
		return perto == null ? null : RODAS.stream().filter(r -> r.mundo == g.level() && r.amigos.contains(perto.getUUID())).findFirst().orElse(null);
	}

	/** Está mesmo por ali e pode cantar: os do mato e os moradores do poleiro, inteiros e sossegados (quem dança não para para cantar). */
	private static boolean serve(GaloEntity g) {
		final Papel papel = g.papel();
		return g.isAlive() && !g.isRemoved() && (papel == Papel.MATO || papel == Papel.REDUTO || papel == Papel.RIVAL || papel == Papel.MORADOR || br.galetocraft.chefe.ChefesNoMundo.canta(g))
				&& !g.emRinha() && !g.isDesmaiado() && !g.isLevantando() && !g.isAssustado() && g.danca() == GaloEntity.SEM_DANCA
				&& (g.chegou() || !CantoRaro.tem(g.especie())); // o raro que está chegando já toca a melodia dele
	}

	/** Este jogador não ouve a fila: está debaixo da terra, numa Rinha ou fora do jogo. */
	private static boolean calado(ServerPlayer p) {
		return p.isSpectator() || !p.isAlive() || GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p) || Lugares.noSubsolo(p);
	}

	private static Set<GaloEntity> porAli(ServerLevel mundo, List<ServerPlayer> quem) {
		final Set<GaloEntity> r = new LinkedHashSet<>();
		for (ServerPlayer p : quem)
			r.addAll(mundo.getEntitiesOfClass(GaloEntity.class, p.getBoundingBox().inflate(N.ateOnde()), g -> g.position().closerThan(p.position(), N.ateOnde())));
		return r;
	}

	private static double longe(GaloEntity g, List<ServerPlayer> de) {
		return de.stream().mapToDouble(g::distanceTo).min().orElse(0);
	}

	private static void calar(GaloEntity g) {
		g.calar(N.espera() + N.dura() + 80);
	}

	private static void cantar(GaloEntity g, List<ServerPlayer> ouvem) {
		g.abrirOBico(ouvem.stream().min(Comparator.comparingDouble(g::distanceToSqr)).orElse(null));
		final long sorte = g.getRandom().nextLong();
		for (ServerPlayer p : ouvem)
			if (g.distanceTo(p) <= N.ateOnde() * 1.5) // o amigo da outra ponta da roda não ouve quem está longe demais dele
				Vozes.cantarPara(p, g, altura(g.distanceTo(p)), sorte);
	}
}
