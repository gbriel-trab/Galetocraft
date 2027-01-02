package br.galetocraft.spawn;

import br.galetocraft.efeito.Miudos;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.CafeCoado;
import br.galetocraft.captura.ContaDaPena;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.QuireraGoal;
import br.galetocraft.captura.VassouraBlock;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Nado;
import br.galetocraft.entidade.Papel;
import br.galetocraft.mato.Bravos;
import br.galetocraft.mundo.LuaCheia;
import br.galetocraft.regiao.Regioes;
import br.galetocraft.registro.ModRegras;
import br.galetocraft.spawn.HabitatGaletos.Morador;
import br.galetocraft.spawn.Lugares.Terreno;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Visita no terreiro (ideia 2): sem bicho nenhum do Minecraft, os galetos são a única vida do mundo, e é daqui que eles vêm.
 * Eles não nascem com o mundo nem entram na lista de animais dos biomas: aparecem em volta de cada jogador, <b>um de cada vez</b> e
 * espalhados, nunca a menos de {@value #AFASTADOS} blocos de outro. Só vêm juntos o filhote, atrás da mãe, e as turmas ({@link TurmasDoMato}).
 * <ul>
 * <li><b>Explorando</b>: a 24–64 blocos, onde ninguém está olhando, depressa enquanto o mato está vazio e devagar quando já há
 *     movimento. Cada um vive onde apareceu: ninguém vem andando atrás do jogador.</li>
 * <li><b>Amanhecer e anoitecer</b> (também quando se dorme): até {@value #CANTORES} chegam cantando a 14–28 blocos, um depois do
 *     outro. Se não houver vaga, os mais antigos vão embora: cara nova todo dia. De manhã eles chegam logo e cantam na fila de
 *     quem já está por ali ({@link FilaDeCantos}).</li>
 * <li><b>Quem vem</b>: quem mora no bioma ({@link HabitatGaletos}), pela raridade. O que sobra do sorteio, e a vez de um em cada
 *     quatro Caipiras, é de quem está de passagem, no máximo {@value #DE_PASSAGEM_MAX} por vez: gente da mesma região ou, mais raro,
 *     da vizinha ({@link Regioes}).
 *     Quem quer ver outros galetos tem de ir aonde eles moram.</li>
 * <li><b>No fundo da caverna</b>, no escuro: quem é de caverna e, no que sobra, os andarilhos do fundo da terra.</li>
 * <li><b>No Nether e no Fim</b>: só andarilhos ({@code habitats.json}), a qualquer hora e sem canto, porque lá não há dia.</li>
 * <li><b>Bravos</b>: no escuro, parte de quem chega explorando vem querendo briga ({@link Bravos}).</li>
 * </ul>
 * O teto é a regra do mundo {@link ModRegras#VISITAS_POR_JOGADOR} (0 = ninguém chega). Longe do jogador, eles somem aos poucos,
 * como qualquer criatura do Minecraft.
 */
public final class Visitas {
	/** Quem chegou de visita, salvo com ele: só estes vão embora para dar lugar a outro (o do ovo gerador fica). */
	public static final String MARCA = "galetocraft_visita";
	/** Visita que não mora no bioma: está de passagem. */
	public static final String MARCA_DE_PASSAGEM = "galetocraft_de_passagem";
	/** Quantos chegam cantando em cada virada do dia, e quantos de passagem cabem por vez. */
	public static final int CANTORES = 3, DE_PASSAGEM_MAX = 20;

	/** Cada ponto da regra do mundo vale tantos galetos em volta de cada jogador: com 10, o mato cheio. */
	public static final int POR_PONTO = 2;
	/** Com tantos em volta da pessoa, ninguém mais precisa aparecer diante dos olhos dela. */
	private static final int POVOADO = 6;
	/** De onde a onde aparece quem chega, em blocos: explorando e cantando. */
	private static final double DAQUI = 24, ATE_LA = 64, CANTA_DE = 14, CANTA_ATE = 28;
	/** Ninguém aparece a menos disto de outro galeto; no aperto da caverna, um pouco menos. */
	public static final int AFASTADOS = 16, NA_CAVERNA = 8;
	/** Conta para o jogador quem está até aqui dele. */
	public static final double PERTO = 72;
	/** Amigos até esta distância um do outro dividem o mesmo bando em volta, em vez de dobrar. */
	static final double JUNTOS = 32;
	/**
	 * Quem está até aqui de alguém não vai embora: o jogador pode estar de olho nele. Na virada do dia, quem está mais perto
	 * também pode ir, desde que ninguém o esteja vendo e ele não esteja aos pés de ninguém.
	 */
	private static final double DE_OLHO = 16, AOS_PES = 6;
	/** Horas do relógio em que o céu limpo escurece e clareia de vez (as mesmas em que os galetos dormem e acordam). */
	private static final int ANOITECE = 12523, AMANHECE = 23478;
	/** Um sorteio cheio: a frequência de um Caipira. O que os moradores do lugar não ocupam é de quem está de passagem. */
	static final double SORTEIO_CHEIO = 10;

	/** De quanto em quanto tempo olhar cada jogador, e os intervalos das chegadas (ticks). */
	private static final int OLHADA = 20, ENTRE_CHEGADAS = 100, SEM_LUGAR = 40, NINGUEM_VEIO = 60;
	/** Quanto vale esperar por quem vem cantar (o jogador pode estar numa caverna ou no meio do mar). */
	private static final int PACIENCIA = 1800;

	/** O que cada jogador está esperando. */
	private static final class Espera {
		/** Onde ele estava na última olhada. */
		private Vec3 antes;
		/** Tick em que vale tentar outra chegada. */
		private int proxima;
		/** O sorteio deu ninguém: parado no mesmo lugar, só tenta de novo depois deste tick. */
		private int descanso;
		private Vec3 ondeDescansa = Vec3.ZERO;
		/** Virada do dia: quantos ainda vêm cantando, quando vem o próximo, quando ela aconteceu. */
		private int cantores, proximoCantor, virada;
		/** A sorte da próxima visita, de 0 a 1: um dado só por visita, para tentar de novo não trazer raro mais vezes. */
		private double dado;

		private Espera(ServerPlayer p, int agora) {
			this.antes = p.position();
			this.proxima = agora + SEM_LUGAR;
			this.dado = p.getRandom().nextDouble();
		}
	}

	private static final Map<UUID, Espera> ESPERAS = new HashMap<>();
	/** Mundo → se era noite na última olhada. */
	private static final Map<ResourceKey<Level>, Boolean> ERA_NOITE = new HashMap<>();

	/** O que deu numa tentativa de trazer alguém. */
	private enum Chegada { CHEGOU, SEM_LUGAR, NINGUEM }

	/** Quem o sorteio escolheu. */
	record Escolhido(Morador quem, boolean dePassagem, boolean andarilho) {}

	private Visitas() {}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(Visitas::tick);
		ServerTickEvents.END_SERVER_TICK.register(FilaDeCantos::tick);
		ServerPlayerEvents.LEAVE.register(p -> ESPERAS.remove(p.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(servidor -> {
			ESPERAS.clear();
			ERA_NOITE.clear();
			FilaDeCantos.esquecer();
		});
	}

	private static void tick(MinecraftServer servidor) {
		final int agora = servidor.getTickCount();
		if (agora % OLHADA == 0)
			servidor.getAllLevels().forEach(mundo -> virada(mundo, agora));
		for (ServerPlayer p : List.copyOf(servidor.getPlayerList().getPlayers()))
			if ((agora + p.getId()) % OLHADA == 0)
				olhar(p, agora);
	}

	/** Compara o período, não a hora: quem dorme pula a madrugada e acorda com as visitas chegando. */
	private static void virada(ServerLevel mundo, int agora) {
		if (!temDia(mundo))
			return;
		final boolean noite = noite(mundo.getDayTime());
		final Boolean era = ERA_NOITE.put(mundo.dimension(), noite);
		if (era == null || era == noite)
			return;
		for (ServerPlayer p : mundo.players()) {
			final Espera e = espera(p, agora);
			e.cantores = CANTORES * LuaCheia.vezes(mundo);
			e.virada = agora;
			e.proximoCantor = agora + (noite ? 40 : 0);
		}
		if (!noite)
			FilaDeCantos.amanhecer(mundo, agora);
	}

	/** O amanhecer das visitas ainda não chegou neste mundo? */
	static boolean aindaNoite(ServerLevel mundo) {
		return ERA_NOITE.getOrDefault(mundo.dimension(), noite(mundo.getDayTime()));
	}

	/** É noite pelo relógio do mundo. Não olha a claridade: a trovoada escurece o céu sem anoitecer. */
	public static boolean noite(long hora) {
		final long h = Math.floorMod(hora, 24000L);
		return h >= ANOITECE && h < AMANHECE;
	}

	private static Espera espera(ServerPlayer p, int agora) {
		return ESPERAS.computeIfAbsent(p.getUUID(), id -> new Espera(p, agora));
	}

	/** Onde há céu e dia, chegam moradores e cantores; no Nether e no Fim, só os andarilhos de lá. */
	private static boolean temVisitas(ServerLevel mundo) {
		return temDia(mundo) || HabitatGaletos.terraDeAndarilhos(mundo);
	}

	private static boolean temDia(ServerLevel mundo) {
		return mundo.dimensionType().hasSkyLight() && !mundo.dimensionType().hasFixedTime() && !mundo.dimensionType().hasCeiling();
	}

	/** Quantos galetos do mato cabem perto deste jogador (a regra do mundo, de 0 a 10, vezes {@value #POR_PONTO}). */
	public static int teto(ServerPlayer p) {
		return ((ServerLevel) p.level()).getGameRules().get(ModRegras.VISITAS_POR_JOGADOR) * POR_PONTO;
	}

	/** Alguém pode chegar perto deste jogador agora, em qualquer dimensão: vale para as visitas e para os encontros raros. */
	public static boolean recebe(ServerPlayer p) {
		final ServerLevel mundo = (ServerLevel) p.level();
		return !p.isSpectator() && p.isAlive() && teto(p) > 0 && mundo.getGameRules().get(GameRules.SPAWN_MOBS)
				&& mundo.isPositionEntityTicking(p.blockPosition());
	}

	/** Os galetos do mato que contam para este jogador: os que estão perto e são dele, ou de um amigo que está junto. */
	public static List<GaloEntity> doJogador(ServerPlayer p) {
		final ServerLevel mundo = (ServerLevel) p.level();
		return mundo.getEntitiesOfClass(GaloEntity.class, p.getBoundingBox().inflate(PERTO),
				g -> doMato(g) && g.position().closerThan(p.position(), PERTO) && conta(p, maisProximo(mundo, g)));
	}

	/** Conta como visita: do mato e sem etiqueta de nome (quem tem nome já é da casa e não some). */
	private static boolean doMato(GaloEntity g) {
		return g.isAlive() && g.papel() == Papel.MATO && !g.isPersistenceRequired();
	}

	static ServerPlayer maisProximo(ServerLevel mundo, GaloEntity g) {
		ServerPlayer melhor = null;
		for (ServerPlayer q : mundo.players())
			if (!q.isSpectator() && (melhor == null || q.distanceToSqr(g) < melhor.distanceToSqr(g)))
				melhor = q;
		return melhor;
	}

	private static boolean conta(ServerPlayer p, ServerPlayer maisProximo) {
		return maisProximo == null || maisProximo == p || maisProximo.position().closerThan(p.position(), JUNTOS);
	}

	/** Quantos a exploração traz sozinha: quatro quintos do teto. O resto é de quem chega cantando na virada do dia. */
	static int explorando(int teto) {
		return teto * 4 / 5;
	}

	/** De quanto em quanto tempo chega outro: com o mato quase vazio, uma por segundo; com ele povoado, sem pressa. */
	static int espera(int quantos, int cabem) {
		return quantos * 2 < cabem ? OLHADA : ENTRE_CHEGADAS;
	}

	/** Uma olhada num jogador, a cada segundo: vê se sobra ou falta gente e traz no máximo um. */
	static void olhar(ServerPlayer p, int agora) {
		final Espera e = espera(p, agora);
		final Vec3 onde = p.position(), andou = onde.subtract(e.antes).multiply(1, 0, 1);
		e.antes = onde;
		if (!temVisitas((ServerLevel) p.level()) || p.isSpectator())
			return;
		// na terra de uma espécie o mato é mais cheio
		final int daRegra = teto(p), teto = daRegra > 0 && br.galetocraft.terra.Terras.mandaEm((ServerLevel) p.level(), p.blockPosition()) != null ? daRegra + daRegra / 4 : daRegra;
		final List<GaloEntity> perto = doJogador(p);
		// a regra baixou, ou dois bandos se encontraram: os mais antigos vão embora, um de cada vez
		if (perto.size() > teto)
			despedirAntigo(perto, Integer.MAX_VALUE, false, false);
		if (!recebe(p))
			return;

		// parado ou teleportado: em toda a volta; andando: à frente e dos lados
		final double passo = andou.length();
		final Vec3 rumo = passo > 1.5 && passo < 60 ? andou : null;
		if (e.cantores > 0) {
			if (agora - e.virada > PACIENCIA)
				e.cantores = 0;
			else if (agora >= e.proximoCantor)
				cantor(p, e, perto, teto, agora);
			return;
		}
		final int cabem = explorando(teto);
		if (perto.size() >= cabem || agora < e.proxima || agora < e.descanso && onde.closerThan(e.ondeDescansa, JUNTOS))
			return;
		final Chegada deu = trazer(p, perto, DAQUI, ATE_LA, rumo, false, e.dado);
		e.proxima = agora + (deu == Chegada.SEM_LUGAR ? SEM_LUGAR : espera(perto.size(), cabem));
		if (deu != Chegada.SEM_LUGAR)
			e.dado = p.getRandom().nextDouble();
		if (deu == Chegada.NINGUEM) {
			e.descanso = agora + NINGUEM_VEIO;
			e.ondeDescansa = onde;
		}
	}

	/** Mais um dos que chegam cantando no amanhecer ou no anoitecer. */
	private static void cantor(ServerPlayer p, Espera e, List<GaloEntity> perto, int teto, int agora) {
		// quem chegou nesta mesma virada não dá lugar a outro
		final int desdeAVirada = agora - e.virada;
		if (perto.size() >= teto && !despedirAntigo(perto, desdeAVirada, false, true)) {
			e.proximoCantor = agora + SEM_LUGAR;
			return;
		}
		if (dePassagem(perto) >= DE_PASSAGEM_MAX)
			despedirAntigo(perto, desdeAVirada, true, true);
		// ninguém agora (os de passagem estão todos à vista): espera um deles se afastar
		final Chegada deu = trazer(p, perto, CANTA_DE, CANTA_ATE, null, true, e.dado);
		if (deu != Chegada.CHEGOU) {
			e.proximoCantor = agora + (deu == Chegada.SEM_LUGAR ? 40 : SEM_LUGAR);
			return;
		}
		e.dado = p.getRandom().nextDouble();
		// 3 a 6 segundos até o próximo (de manhã, logo: quem espaça os cantos é a fila); quem está junto ouviu o mesmo canto
		final int proximo = agora + (FilaDeCantos.temFila(p) ? OLHADA : 60 + p.getRandom().nextInt(60));
		for (ServerPlayer q : ((ServerLevel) p.level()).players())
			if (q == p || q.position().closerThan(p.position(), JUNTOS)) {
				final Espera dele = espera(q, agora);
				dele.cantores = Math.max(0, dele.cantores - 1);
				dele.proximoCantor = Math.max(dele.proximoCantor, proximo);
			}
	}

	private static long dePassagem(List<GaloEntity> perto) {
		return perto.stream().filter(g -> g.getTags().contains(MARCA_DE_PASSAGEM)).count();
	}

	/**
	 * Abre uma vaga perto do jogador, mandando a visita mais antiga embora se preciso (os encontros raros usam).
	 *
	 * @return false se está tudo cheio e ninguém pode ir agora
	 */
	static boolean abrirVaga(ServerPlayer p) {
		final List<GaloEntity> perto = doJogador(p);
		return perto.size() < teto(p) || despedirAntigo(perto, 0, false, false);
	}

	/**
	 * A visita mais antiga que está longe de todo mundo vai embora e sai da lista.
	 *
	 * @param chegouHa      só quem chegou há mais tempo que isto, em ticks (MAX_VALUE = qualquer um)
	 * @param soDePassagem  só quem está de passagem
	 * @param valeEscondido se não há ninguém longe, serve quem está mais perto mas ninguém está vendo
	 */
	private static boolean despedirAntigo(List<GaloEntity> perto, int chegouHa, boolean soDePassagem, boolean valeEscondido) {
		final List<GaloEntity> podem = perto.stream()
				.filter(g -> g.getTags().contains(MARCA) && (!soDePassagem || g.getTags().contains(MARCA_DE_PASSAGEM)))
				.filter(g -> chegouHa == Integer.MAX_VALUE || g.tickCount > chegouHa)
				.filter(g -> !g.emRinha() && !g.preso() && !QuireraGoal.comendo(g) && !g.isAssustado() && !g.isPassenger() && !g.isVehicle() && !g.isLeashed())
				.sorted(Comparator.comparingInt((GaloEntity g) -> g.tickCount).reversed()).toList();
		GaloEntity vai = podem.stream().filter(g -> g.level().getNearestPlayer(g, DE_OLHO) == null).findFirst().orElse(null);
		if (vai == null && valeEscondido)
			vai = podem.stream().filter(g -> g.level().getNearestPlayer(g, AOS_PES) == null
					&& !Lugares.visto((ServerLevel) g.level(), g.blockPosition())).findFirst().orElse(null);
		if (vai == null)
			return false;
		vai.irEmbora();
		perto.remove(vai);
		return true;
	}

	/**
	 * Acha um lugar e põe nele quem o dado escolher. O dado vem de fora, um por visita: procurar mais lugares, ou tentar de
	 * novo daqui a pouco, não aumenta a chance do raro.
	 */
	private static Chegada trazer(ServerPlayer p, List<GaloEntity> perto, double de, double ate, Vec3 rumo, boolean cantando, double dado) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final boolean semDia = !temDia(mundo), subsolo = !semDia && Lugares.noSubsolo(p);
		final Terreno terreno = semDia ? Terreno.NIVEL : subsolo ? Terreno.CAVERNA : Terreno.SUPERFICIE;
		// com o mato já povoado, só chega quem tem onde aparecer sem ser visto; os outros esperam a pessoa andar
		final boolean soEscondido = !cantando && !subsolo && perto.size() >= POVOADO;
		Escolhido quem = null;
		for (int i = 0; i < Lugares.TENTATIVAS; i++) {
			// caverna estreita não tem 24 blocos de vão: lá vale mais perto
			final BlockPos pos = Lugares.ponto(p, terreno, subsolo ? Math.min(de, 12) : de, ate, rumo, true);
			final boolean visto = pos != null && Lugares.visto(mundo, pos);
			if (pos == null || visto && (soEscondido || i < Lugares.ESCONDIDAS) || VassouraBlock.espanta(mundo, pos) || !afastado(mundo, pos, subsolo ? NA_CAVERNA : AFASTADOS))
				continue;
			if (quem == null) {
				quem = subsolo || semDia ? null : daTerra(mundo, pos, p.getRandom());
				if (quem == null)
					quem = escolher(mundo, pos, subsolo, dePassagem(perto) < DE_PASSAGEM_MAX, dado, CafeCoado.vezes(p), p.getRandom());
				if (quem == null)
					return Chegada.NINGUEM;
			}
			if (!serve(quem, mundo, pos) || !Lugares.cabe(mundo, quem.quem().tipo(), pos, terreno))
				continue;
			final GaloEntity g = por(mundo, p, quem, pos, cantando, visto);
			if (g == null)
				return Chegada.SEM_LUGAR;
			Bravos.sortear(mundo, g, subsolo, cantando);
			if (!g.bravo() && !turma(mundo, p, g, quem.dePassagem(), terreno))
				filhote(mundo, quem.dePassagem(), g, terreno);
			return Chegada.CHEGOU;
		}
		return Chegada.SEM_LUGAR;
	}

	/** Não há galeto nenhum a menos de tantos blocos daqui: nem do mato, nem de alguém, nem um chefe. */
	static boolean afastado(ServerLevel mundo, BlockPos pos, int blocos) {
		final Vec3 aqui = Vec3.atBottomCenterOf(pos);
		return mundo.getEntitiesOfClass(GaloEntity.class, new AABB(pos).inflate(blocos, 16, blocos),
				g -> g.isAlive() && g.position().subtract(aqui).horizontalDistance() < blocos).isEmpty();
	}

	/**
	 * Quem chega neste ponto: um morador dali ou alguém de passagem, no que faltar para encher o sorteio e, às vezes, no lugar de um
	 * Caipira dali. Null = ninguém.
	 *
	 * @param especiais quantas vezes os Raçudos e os Campeões valem agora ({@link CafeCoado})
	 */
	static Escolhido escolher(ServerLevel mundo, BlockPos pos, boolean subsolo, boolean cabeDePassagem, double dado, int especiais, RandomSource rnd) {
		final boolean agua = Lugares.naAguaRasa(mundo, pos), mar = Lugares.noMar(mundo, pos);
		final List<Morador> casa = new ArrayList<>(), passando = new ArrayList<>();
		for (Morador m : HabitatGaletos.moradores())
			if ((!subsolo || m.habitat().caverna()) && (!agua || m.habitat().agua()) && (!mar || Nado.sabe(m.habitat().id())) && HabitatGaletos.mora(m.habitat(), m.tipo(), mundo, pos))
				casa.add(m);
		final double[] frequencias = new double[casa.size()];
		final boolean[] especial = new boolean[casa.size()];
		for (int m = 0; m < frequencias.length; m++) {
			frequencias[m] = casa.get(m).habitat().frequencia() * LuaCheia.vezes(mundo, casa.get(m).habitat().id());
			especial[m] = especial(casa.get(m).habitat().id());
		}
		final int i = sortear(ContaDaPena.comMaisEspeciais(frequencias, especial, SORTEIO_CHEIO, especiais), dado);
		final Morador dono = i < 0 ? null : casa.get(i);
		final boolean fora = subsolo || HabitatGaletos.terraDeAndarilhos(mundo), passaGente = !fora && (!agua || mar) && cabeDePassagem;
		// de vez em quando, no lugar do Caipira dali, passa um vizinho. Raçudo e Campeão nunca perdem a vez deles
		if (dono != null && !(passaGente && dono.caipira() && rnd.nextDouble() < Regioes.passantes()))
			return new Escolhido(dono, false, false);
		if (fora)
			return andarilho(mundo, pos, subsolo, rnd);
		if (!passaGente)
			return null;
		for (Morador m : HabitatGaletos.moradores())
			if (m != dono && passa(m, mundo, pos))
				passando.add(m);
		final Regioes.Regiao aqui = Regioes.daqui(mundo.getBiome(pos));
		double alvo = rnd.nextDouble() * passando.stream().mapToDouble(m -> m.dePassagem(aqui, mar)).sum();
		for (Morador m : passando)
			if ((alvo -= m.dePassagem(aqui, mar)) < 0)
				return new Escolhido(m, true, false);
		return dono == null ? null : new Escolhido(dono, false, false);
	}

	/** Um dos que andam por onde quase ninguém mora. Null só se o lugar não tem nenhum. */
	private static Escolhido andarilho(ServerLevel mundo, BlockPos pos, boolean subsolo, RandomSource rnd) {
		final List<HabitatGaletos.Andarilho> daqui = HabitatGaletos.andarilhos(mundo, pos, subsolo);
		double alvo = rnd.nextDouble() * daqui.stream().mapToDouble(HabitatGaletos.Andarilho::frequencia).sum();
		for (HabitatGaletos.Andarilho a : daqui)
			if ((alvo -= a.frequencia()) < 0)
				return new Escolhido(a.quem(), false, true);
		return null;
	}

	/**
	 * Alguém comum daqui, posto perto da pessoa fora das contas das visitas: o dono do ninho que ela acabou de mexer.
	 *
	 * @return null se não achou quem nem onde desta vez
	 */
	public static GaloEntity trazerComum(ServerPlayer p, double de, double ate) {
		final ServerLevel mundo = (ServerLevel) p.level();
		if (!recebe(p) || !temVisitas(mundo))
			return null;
		final boolean semDia = !temDia(mundo), subsolo = !semDia && Lugares.noSubsolo(p);
		final Terreno terreno = semDia ? Terreno.NIVEL : subsolo ? Terreno.CAVERNA : Terreno.SUPERFICIE;
		final List<Morador> podem = new ArrayList<>();
		for (HabitatGaletos.Andarilho a : HabitatGaletos.andarilhos(mundo, p.blockPosition(), subsolo))
			if (Bravos.deBriga(DadosGaletocraft.get().especie(a.quem().habitat().id())))
				podem.add(a.quem());
		if (podem.isEmpty())
			for (Morador m : HabitatGaletos.moradores())
				if (m.passeia() && m.dePassagem(Regioes.daqui(mundo.getBiome(p.blockPosition())), false) > 0 && HabitatGaletos.horarioCerto(m.habitat().horario(), mundo))
					podem.add(m);
		if (podem.isEmpty())
			return null;
		final Escolhido quem = new Escolhido(podem.get(p.getRandom().nextInt(podem.size())), true, false);
		for (int i = 0; i < Lugares.TENTATIVAS; i++) {
			final BlockPos pos = Lugares.ponto(p, terreno, de, ate, null);
			if (pos != null && !Lugares.naAguaRasa(mundo, pos) && Lugares.cabe(mundo, quem.quem().tipo(), pos, terreno))
				return por(mundo, p, quem, pos, false, Lugares.visto(mundo, pos));
		}
		return null;
	}

	/** Esta espécie é das que o Café Coado chama: Raçudo ou Campeão. */
	static boolean especial(String especie) {
		final Especie e = DadosGaletocraft.get().especie(especie);
		return e != null && ("Raro".equals(e.raridade()) || "Épico".equals(e.raridade()));
	}

	/** Este galeto pode passar por aqui agora: é da região ou da vizinha. */
	private static boolean passa(Morador m, ServerLevel mundo, BlockPos pos) {
		return m.dePassagem(Regioes.daqui(mundo.getBiome(pos)), Lugares.noMar(mundo, pos)) > 0 && HabitatGaletos.horarioCerto(m.habitat().horario(), mundo)
				&& HabitatGaletos.semOutroIgual(m.habitat(), m.tipo(), mundo, pos);
	}

	/** O já escolhido também serve neste outro ponto. */
	private static boolean serve(Escolhido e, ServerLevel mundo, BlockPos pos) {
		if (Lugares.naAguaRasa(mundo, pos) && !e.quem().habitat().agua() || Lugares.noMar(mundo, pos) && !Nado.sabe(e.quem().habitat().id()))
			return false;
		if (e.andarilho())
			return true;
		return e.dePassagem() ? passa(e.quem(), mundo, pos) : HabitatGaletos.mora(e.quem().habitat(), e.quem().tipo(), mundo, pos);
	}

	/**
	 * O sorteio de uma chegada: cada morador vale a frequência dele (peso × chance). Se todos juntos não enchem o sorteio
	 * ({@link #SORTEIO_CHEIO}), o que sobra é de quem está de passagem: um Encantado continua raro mesmo onde mora sozinho.
	 *
	 * @param dado de 0 a 1
	 * @return o índice do morador, ou −1 para alguém de passagem
	 */
	static int sortear(double[] frequencias, double dado) {
		double total = 0;
		for (double f : frequencias)
			total += f;
		double alvo = dado * Math.max(total, SORTEIO_CHEIO);
		for (int i = 0; i < frequencias.length; i++) {
			alvo -= frequencias[i];
			if (alvo < 0)
				return i;
		}
		return -1;
	}

	/**
	 * Traz para perto do jogador um galeto desta espécie, que mora por ali (os redutos). Vale também no Nether e, para quem é
	 * de caverna, no fundo dela. Ele não é visita: não ocupa o teto nem dá lugar a ninguém.
	 *
	 * @param centro o meio da redondeza em que ele pode aparecer, e {@code raio} o tamanho dela
	 * @return null se não é a hora dele ou se não achou lugar desta vez
	 */
	public static GaloEntity trazerMorador(ServerPlayer p, String especie, BlockPos centro, double raio) {
		return trazer(p, especie, centro, raio, false);
	}

	/**
	 * O recanto deste marco chamou alguém do mato desta espécie: ele chega de perto e vai até lá, a qualquer hora e em qualquer bioma.
	 * Fica o dia, como o de um reduto.
	 */
	public static GaloEntity trazerVizinho(ServerPlayer p, String especie, BlockPos marco) {
		return trazer(p, especie, marco, 28, true);
	}

	private static GaloEntity trazer(ServerPlayer p, String especie, BlockPos centro, double raio, boolean chamado) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final HabitatGaletos.Habitat h = HabitatGaletos.habitats().get(especie);
		if (h == null || !recebe(p) || !chamado && !HabitatGaletos.horarioCerto(h.horario(), mundo)
				|| !(BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(especie)).create(mundo, EntitySpawnReason.EVENT) instanceof GaloEntity g))
			return null;
		final boolean teto = mundo.dimensionType().hasCeiling(), subsolo = !teto && Lugares.noSubsolo(p);
		if (subsolo && !h.caverna() && !chamado)
			return null;
		final Terreno terreno = teto ? Terreno.NIVEL : subsolo ? Terreno.CAVERNA : Terreno.SUPERFICIE;
		for (int i = 0; i < Lugares.TENTATIVAS; i++) {
			final BlockPos pos = Lugares.ponto(p, terreno, subsolo || teto ? 8 : 14, 32, null, h.agua() && Nado.sabe(especie));
			if (pos == null || pos.distToCenterSqr(centro.getX(), pos.getY(), centro.getZ()) > raio * raio || i < Lugares.ESCONDIDAS && Lugares.visto(mundo, pos)
					|| Lugares.naAguaRasa(mundo, pos) && !h.agua() || !Lugares.cabe(mundo, g.getType(), pos, terreno))
				continue;
			final double x = pos.getX() + 0.5, z = pos.getZ() + 0.5;
			g.snapTo(x, pos.getY(), z, (float) (Mth.atan2(p.getZ() - z, p.getX() - x) * Mth.RAD_TO_DEG) - 90, 0);
			g.setYHeadRot(g.getYRot());
			g.setYBodyRot(g.getYRot());
			g.finalizeSpawn(mundo, mundo.getCurrentDifficultyAt(pos), EntitySpawnReason.EVENT, null);
			g.definirPapel(Papel.REDUTO);
			if (!mundo.addFreshEntity(g))
				return null;
			g.chegar(chamado ? Vec3.atBottomCenterOf(centro).offsetRandom(g.getRandom(), 3) : caminho(mundo, p, g), true);
			return g;
		}
		return null;
	}

	private static GaloEntity por(ServerLevel mundo, ServerPlayer p, Escolhido e, BlockPos pos, boolean cantando, boolean visto) {
		final GaloEntity g = e.quem().tipo().create(mundo, EntitySpawnReason.NATURAL);
		if (g == null)
			return null;
		final double x = pos.getX() + 0.5, z = pos.getZ() + 0.5;
		final float giro = (float) (Mth.atan2(p.getZ() - z, p.getX() - x) * Mth.RAD_TO_DEG) - 90;
		g.snapTo(x, pos.getY(), z, giro, 0);
		g.setYHeadRot(giro);
		g.setYBodyRot(giro);
		g.finalizeSpawn(mundo, mundo.getCurrentDifficultyAt(pos), EntitySpawnReason.NATURAL, null);
		g.addTag(MARCA);
		if (e.dePassagem())
			g.addTag(MARCA_DE_PASSAGEM);
		if (!mundo.addFreshEntity(g))
			return null;
		g.chegar(null, cantando);
		if (cantando)
			FilaDeCantos.entrar(g);
		// apareceu na frente de alguém: uma poeirinha, como quem veio correndo
		if (visto)
			mundo.sendParticles(Miudos.NUVEM, x, g.getY(0.5), z, 8, 0.3, 0.3, 0.3, 0.02);
		GaletocraftMod.LOGGER.debug("Visita: {} chegou a {} blocos de {}{}{}", g.especie(), (int) g.distanceTo(p), p.getName().getString(),
				e.dePassagem() ? ", de passagem" : "", cantando ? ", cantando" : "");
		return g;
	}

	/**
	 * Numa terra ({@link br.galetocraft.terra.Terras}), cinco em cada seis chegadas são da espécie que manda nela, a qualquer hora: é a casa
	 * dela. Se este ponto é no mar e ela não nada, ela espera outro em terra firme, em vez de deixar a vaga para quem é da água.
	 */
	private static Escolhido daTerra(ServerLevel mundo, BlockPos pos, RandomSource rnd) {
		final String dono = br.galetocraft.terra.Terras.mandaEm(mundo, pos);
		if (dono == null || rnd.nextInt(6) == 0)
			return null;
		for (Morador m : HabitatGaletos.moradores())
			if (m.habitat().id().equals(dono))
				return new Escolhido(m, false, true);
		return null;
	}

	/** Este mundo recebe galetos do mato (o do criador de mapas pode ter desligado). */
	public static boolean podeChegar(ServerLevel mundo) {
		return mundo.getGameRules().get(GameRules.SPAWN_MOBS) && mundo.getGameRules().get(ModRegras.VISITAS_POR_JOGADOR) > 0;
	}

	/** Põe alguns da mesma espécie em volta deste, cada um no seu lado, na turma dele: a guarda do chefe de uma terra. */
	public static void guarda(ServerLevel mundo, GaloEntity chefe, int quantos) {
		for (Morador m : HabitatGaletos.moradores())
			if (m.tipo() == chefe.getType())
				for (int i = 0; i < quantos; i++)
					acompanhar(mundo, chefe, m.tipo(), Terreno.SUPERFICIE, false, 7, 12);
	}

	/** Em quantas das chegadas de um adulto que tem primeira forma vem um pequeno atrás dele, em cada dez. */
	private static final int COM_PEQUENO = 5;

	/** O mesmo, para quem chega num evento. */
	public static void comPequeno(ServerLevel mundo, GaloEntity mae) {
		filhote(mundo, false, mae, mundo.dimensionType().hasCeiling() ? Terreno.NIVEL : Terreno.SUPERFICIE);
	}

	/** Às vezes, quem acabou de chegar não veio sozinho ({@link TurmasDoMato}). Devolve se veio com alguém. */
	private static boolean turma(ServerLevel mundo, ServerPlayer p, GaloEntity g, boolean dePassagem, Terreno terreno) {
		final EquipeTreinador eq = EquipeTreinador.de(p);
		final int quantos = TurmasDoMato.companheiros(g.dadosEspecie(), eq.equipe().size(), eq.maiorNivel(), mundo.getRandom());
		for (int i = 0; i < quantos; i++)
			acompanhar(mundo, g, g.getType(), terreno, dePassagem, 5, 9); // juntos, mas nunca um em cima do outro
		return g.turma() != null;
	}

	/** Às vezes, a primeira forma de quem acabou de chegar vem correndo atrás dele. */
	private static void filhote(ServerLevel mundo, boolean dePassagem, GaloEntity mae, Terreno terreno) {
		final Especie especie = mae.dadosEspecie();
		final Especie pequeno = especie == null ? null : DadosGaletocraft.get().primeiraFormaDe(especie);
		if (pequeno != null && pequeno != especie && mundo.getRandom().nextInt(10) < COM_PEQUENO)
			acompanhar(mundo, mae, BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(pequeno.id())), terreno, dePassagem, 2, 4);
	}

	/** Põe mais um na turma deste, entre {@code de} e {@code ate} blocos dele. */
	private static void acompanhar(ServerLevel mundo, GaloEntity chefe, net.minecraft.world.entity.EntityType<?> tipo, Terreno terreno, boolean dePassagem, int de, int ate) {
		final RandomSource rnd = mundo.getRandom();
		final BlockPos pos = aoLado(mundo, tipo, chefe.blockPosition(), terreno, rnd, de, ate);
		if (pos == null || !(tipo.create(mundo, EntitySpawnReason.NATURAL) instanceof GaloEntity g))
			return;
		g.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, rnd.nextFloat() * 360, 0);
		g.setYHeadRot(g.getYRot());
		g.setYBodyRot(g.getYRot());
		g.finalizeSpawn(mundo, mundo.getCurrentDifficultyAt(pos), EntitySpawnReason.NATURAL, null);
		// o chefe é o mais forte deles, e os outros não ficam longe
		if (g.getType() == chefe.getType())
			g.individuo().definirNivel(TurmasDoMato.nivel(g.dadosEspecie(), chefe.individuo().nivel(), rnd));
		g.addTag(MARCA);
		if (dePassagem)
			g.addTag(MARCA_DE_PASSAGEM);
		g.entrarNaTurma(chefe.getUUID());
		if (mundo.addFreshEntity(g))
			chefe.entrarNaTurma(chefe.getUUID());
	}

	/** Um lugar a alguns passos deste, no mesmo chão, e longe dos outros da guarda. */
	private static BlockPos aoLado(ServerLevel mundo, net.minecraft.world.entity.EntityType<?> tipo, BlockPos centro, Terreno terreno, RandomSource rnd, int de, int ate) {
		for (int i = 0; i < 24; i++) {
			final double giro = rnd.nextDouble() * Math.PI * 2, longe = de + rnd.nextDouble() * (ate - de);
			final int x = centro.getX() + (int) Math.round(Math.cos(giro) * longe), z = centro.getZ() + (int) Math.round(Math.sin(giro) * longe);
			for (int y = centro.getY() + 2; y >= centro.getY() - 2; y--) {
				final BlockPos pos = new BlockPos(x, y, z);
				if (Lugares.firme(mundo, pos.below()) && !Lugares.naAguaRasa(mundo, pos) && Lugares.cabe(mundo, tipo, pos, terreno) && !VassouraBlock.espanta(mundo, pos)
						&& !Lugares.pertoDeRinha(mundo, Vec3.atBottomCenterOf(pos)) && afastado(mundo, pos, i < 16 ? de : Math.min(de, 3)))
					return pos;
			}
		}
		return null;
	}

	/**
	 * Para onde o galeto do reduto anda ao chegar: um pouco na direção do jogador, sem encostar nele. Null se já está perto ou se o
	 * caminho daria numa Rinha ou perto de uma vassoura.
	 */
	private static Vec3 caminho(ServerLevel mundo, ServerPlayer p, GaloEntity g) {
		final Vec3 falta = p.position().subtract(g.position()).multiply(1, 0, 1);
		final double longe = falta.length(), anda = Math.min(longe - 7, 8);
		if (anda < 2)
			return null;
		final Vec3 ate = g.position().add(falta.scale(anda / longe)).offsetRandom(g.getRandom(), 3);
		return Lugares.pertoDeRinha(mundo, ate) || VassouraBlock.espanta(mundo, BlockPos.containing(ate)) ? null : new Vec3(ate.x, g.getY(), ate.z);
	}
}
