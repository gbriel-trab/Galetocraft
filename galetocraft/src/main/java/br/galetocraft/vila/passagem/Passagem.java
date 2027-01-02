package br.galetocraft.vila.passagem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.comercio.NomesDeGente;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.estreia.Estreia;
import br.galetocraft.galista.Galistas;
import br.galetocraft.mapa.DadosMapa;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mestre.NoiteDosMestres;
import br.galetocraft.mundo.Dia;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Estrada;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.Pessoa;
import br.galetocraft.vila.Povos;
import br.galetocraft.vila.Vilas;
import br.galetocraft.vila.passagem.Viagem.Momento;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Gente de passagem: quem vem, quando e até onde. Um dia em cada três o mascate (por terra) ou o regatão (pela água) chega até o
 * jogador; e, sino por sino, um dia em cada três há feira em volta dele. Os números ficam em galetocraft_dados/passagem.json
 * ({@link DadosDaPassagem}); o que cada um faz depois de chegar, na {@link Viagem} dele.
 */
public final class Passagem {
	/** De até onde se vê alguém surgir ou sumir. */
	static final double VISTA = 96;
	/** De quantos em quantos ticks procura sinos e cuida das feiras e de quem ficou para trás. */
	private static final int SINOS = 100, CUIDA = 20;
	/** Feira nenhuma começa a menos de tantos ticks da hora de ir embora. */
	private static final int ULTIMA_HORA = 1000;
	/** A mais de tantos blocos de todos, quem estava parado espera para voltar. */
	private static final double VOLTA = 80;

	/** Em que leva de três dias este jogador recebeu alguém pela última vez. Salvo nele. */
	private static final AttachmentType<Long> LEVA = AttachmentRegistry.create(GaletocraftMod.id("passagem_leva"), b -> b.persistent(Codec.LONG).copyOnDeath());

	/** Quem veio hoje até um jogador, e as feiras de hoje. */
	private static final List<Parada> PARADAS = new ArrayList<>();
	private static final Map<GlobalPos, Feira> FEIRAS = new HashMap<>();
	/** O que era de quem saiu do mundo: some no fim do tick, e não no meio dele. */
	private static final List<Entity> SOBRAS = new ArrayList<>();

	private Passagem() {}

	public static void registrar() {
		ViajanteEntity.registrarTipo();
		TendaEntity.registrarTipo();
		DadosDaPassagem.get();
		ServerTickEvents.END_SERVER_TICK.register(Passagem::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			PARADAS.clear();
			FEIRAS.clear();
			SOBRAS.clear();
		});
		Lugares.fonte(Passagem::noMapa);
		CommandRegistrationCallback.EVENT.register((comandos, registros, ambiente) -> comandos.register(Commands.literal("galetos").then(Commands.literal("passagem")
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(Commands.literal("mascate").executes(c -> comando(c, Oficio.MASCATE)))
				.then(Commands.literal("regatao").executes(c -> comando(c, Oficio.REGATAO)))
				.then(Commands.literal("feira").executes(Passagem::comandoDaFeira)))));
	}

	// ---------------------------------------------------------------- que dia é dia de quem

	/** Embaralha dois números num só, sempre do mesmo jeito. */
	static long mistura(long a, long b) {
		long x = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL;
		x = (x ^ x >>> 31) * 0x94D049BB133111EBL;
		x = (x ^ x >>> 29) * 0xBF58476D1CE4E5B9L;
		return x ^ x >>> 32;
	}

	static long leva(long dia, int dias) {
		return Math.floorDiv(dia, dias);
	}

	/** O dia sorteado desta leva, de 0 a {@code dias - 1}: cada leva tem um só. */
	static int sorteado(long semente, long leva, int dias) {
		return (int) Math.floorMod(mistura(semente, leva), (long) dias);
	}

	/** Neste dia há feira neste sino? */
	static boolean diaDeFeira(long semente, BlockPos sino, long dia, int dias) {
		return Math.floorMod(dia, dias) == sorteado(semente ^ mistura(sino.asLong(), 17), leva(dia, dias), dias);
	}

	/** O dia da leva já chegou? Quem não pôde receber no dia certo ainda recebe nos que sobraram dela. */
	static boolean diaDeVisita(long semente, long dia, int dias) {
		return Math.floorMod(dia, dias) >= sorteado(semente, leva(dia, dias), dias);
	}

	/** De quem é a vez nesta leva. Se o lugar não deixa (sem água, sem chão), vem o outro. */
	static Oficio aVez(long semente, long leva) {
		return (mistura(semente, leva * 7 + 3) & 1) == 0 ? Oficio.MASCATE : Oficio.REGATAO;
	}

	// ---------------------------------------------------------------- a cada tick

	private static void tick(MinecraftServer servidor) {
		SOBRAS.forEach(Entity::discard);
		SOBRAS.clear();
		final int t = servidor.getTickCount();
		if (t % CUIDA == 0)
			cuidar(servidor);
		for (ServerPlayer p : List.copyOf(servidor.getPlayerList().getPlayers())) {
			if (Estrada.vez(p, SINOS))
				procurarSinos(p);
			if (Estrada.vez(p, DadosDaPassagem.get().intervalo()) && podeReceber(p))
				trazer(p);
		}
	}

	/** Esquece o dia que passou, traz de volta quem ficou sem ninguém por perto e cuida das feiras. */
	private static void cuidar(MinecraftServer servidor) {
		final long hoje = Dia.hoje(servidor.overworld());
		PARADAS.removeIf(p -> !p.noMundo() && (p.foi || p.dia != hoje));
		FEIRAS.values().removeIf(f -> f.dia != hoje && f.paradas.stream().noneMatch(Parada::noMundo));
		for (Parada p : List.copyOf(PARADAS)) {
			if (p.noMundo())
				descongelar(p);
			else if (p.lugar != null && Viagem.hora(p.mundo) < DadosDaPassagem.get().horaDeIr() && daParaVoltar(p))
				devolver(p);
		}
		for (Feira f : List.copyOf(FEIRAS.values())) {
			f.tick();
			f.paradas.stream().filter(Parada::noMundo).toList().forEach(Passagem::descongelar);
		}
	}

	/**
	 * Quem ficou fora do pedaço vivo do mundo congela. Vendendo, espera parado; indo embora, já foi; vindo, quem tem lugar marcado
	 * (a feira) aparece nele mais tarde, e quem vinha até um jogador desiste.
	 */
	private static void descongelar(Parada p) {
		final Viagem v = p.pessoa.viagem;
		if (p.mundo.isPositionEntityTicking(p.pessoa.blockPosition()) || v == null || v.momento() == Momento.VENDENDO && !v.acabou())
			return;
		if (p.lugar != null && !v.acabou() && (v.momento() == Momento.CHEGANDO || v.momento() == Momento.ARMANDO))
			p.pessoa.discard();
		else
			v.sumir();
	}

	private static boolean daParaVoltar(Parada p) {
		return p.mundo.isPositionEntityTicking(BlockPos.containing(p.lugar)) && p.mundo.getNearestPlayer(p.lugar.x, p.lugar.y, p.lugar.z, VOLTA, e -> !e.isSpectator()) != null
				&& (p.canto == null || p.canto.mato(p.mundo) >= 0) && !Estrada.avistado(p.mundo, p.lugar.add(0, 1.4, 0), VISTA);
	}

	private static void devolver(Parada p) {
		if (p.oficio == Oficio.REGATAO)
			Regatao.devolver(p);
		else
			Mascate.devolver(p);
	}

	/** Sai do mundo no fim deste tick. */
	static void sobra(Entity e) {
		SOBRAS.add(e);
	}

	/** Uma pessoa nova para esta parada, ainda fora do mundo: quem a põe nele diz à {@link Parada}. */
	static ViajanteEntity pessoa(Parada p, Vec3 onde, float giro) {
		final ViajanteEntity eu = new ViajanteEntity(ViajanteEntity.TIPO, p.mundo);
		eu.definir(p.quem);
		eu.snapTo(onde.x, onde.y, onde.z, giro, 0);
		eu.setYBodyRot(giro);
		eu.setYHeadRot(giro);
		return eu;
	}

	/** Este canto não fica em cima de ninguém, nem de outra barraca, nem de uma Rinha. */
	static boolean livre(ServerLevel mundo, Canto c) {
		final Vec3 aqui = Vec3.atBottomCenterOf(c.balcao());
		return !br.galetocraft.spawn.Lugares.pertoDeRinha(mundo, aqui)
				&& mundo.getEntitiesOfClass(Entity.class, AABB.ofSize(aqui.add(0, 1, 0), 2.6, 3, 2.6), e -> e instanceof ServerPlayer p && !p.isSpectator() || e instanceof TendaEntity).isEmpty();
	}

	// ---------------------------------------------------------------- até o jogador

	/** O dia, a hora, o lugar e o que o jogador está fazendo deixam alguém chegar agora. */
	private static boolean podeReceber(ServerPlayer p) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final DadosDaPassagem d = DadosDaPassagem.get();
		final int hora = Viagem.hora(mundo);
		if (hora < d.horaMin() || hora > d.horaMax() || !Estrada.recebe(p) || Estreia.porPerto(p))
			return false;
		final long dia = Dia.hoje(mundo), semente = mundo.getSeed();
		return diaDeVisita(semente, dia, d.dias()) && p.getAttachedOrElse(LEVA, -1L) != leva(dia, d.dias()) && !alguemChegando(mundo, p.position(), d.semOutro());
	}

	/** Um galista, um Mestre, a roda da Noite ou outro viajante chegando por ali: um de cada vez. */
	private static boolean alguemChegando(ServerLevel mundo, Vec3 onde, double raio) {
		return chegando(mundo, onde, raio) || Galistas.porPerto(mundo, onde, raio) || Mestres.chegando(mundo, onde, raio) || NoiteDosMestres.perto(mundo, onde, (int) raio);
	}

	/** Há gente de passagem chegando ou armando a esta distância? O galista e o Mestre esperam a vez deles. */
	public static boolean chegando(ServerLevel mundo, Vec3 onde, double raio) {
		for (Parada p : todas())
			if (p.mundo == mundo && p.noMundo() && p.pessoa.viagem != null && (p.pessoa.viagem.momento() == Momento.CHEGANDO || p.pessoa.viagem.momento() == Momento.ARMANDO)
					&& p.pessoa.position().closerThan(onde, raio))
				return true;
		return false;
	}

	private static List<Parada> todas() {
		final List<Parada> l = new ArrayList<>(PARADAS);
		FEIRAS.values().forEach(f -> l.addAll(f.paradas));
		return l;
	}

	/** Quem está com alguém de passagem por perto hoje já recebeu a visita desta leva: um só serve aos dois. */
	private static boolean jaTem(ServerPlayer p) {
		final double raio = DadosDaPassagem.get().semOutro();
		return PARADAS.stream().anyMatch(x -> x.mundo == p.level() && !x.foi && x.onde() != null && x.onde().closerThan(p.position(), raio));
	}

	private static void recebeu(ServerPlayer p) {
		p.setAttached(LEVA, leva(Dia.hoje((ServerLevel) p.level()), DadosDaPassagem.get().dias()));
	}

	private static void trazer(ServerPlayer p) {
		if (jaTem(p)) {
			recebeu(p);
			return;
		}
		final ServerLevel mundo = (ServerLevel) p.level();
		final DadosDaPassagem d = DadosDaPassagem.get();
		final Oficio vez = aVez(mundo.getSeed(), leva(Dia.hoje(mundo), d.dias()));
		if (trazer(p, vez) == null && trazer(p, vez == Oficio.MASCATE ? Oficio.REGATAO : Oficio.MASCATE) == null)
			return;
		for (ServerPlayer outro : mundo.players())
			if (outro == p || outro.position().closerThan(p.position(), d.semOutro()))
				recebeu(outro);
	}

	/** Este ofício vem até o jogador agora, se houver caminho. */
	private static @Nullable Parada trazer(ServerPlayer p, Oficio quem) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final long dia = Dia.hoje(mundo), semente = mistura(mundo.getSeed(), leva(dia, DadosDaPassagem.get().dias()));
		final int corpo = Math.floorMod((int) (semente >>> 8), quem.corpos);
		final Parada x = new Parada(mundo, dia, Povos.sorteada(quem, corpo, semente, new HashSet<>()), null);
		if (!(quem == Oficio.REGATAO ? Regatao.chamar(x, p) : Mascate.chamar(x, p)))
			return null;
		PARADAS.add(x);
		GaletocraftMod.LOGGER.debug("{} a caminho de {}", quem.id(), p.getName().getString());
		return x;
	}

	// ---------------------------------------------------------------- a feira

	private static void procurarSinos(ServerPlayer p) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final DadosDaPassagem d = DadosDaPassagem.get();
		final int hora = Viagem.hora(mundo);
		if (mundo.dimension() != Level.OVERWORLD || p.isSpectator() || hora < d.horaMin() || hora > d.horaDeIr() - ULTIMA_HORA || !mundo.getGameRules().get(GameRules.SPAWN_MOBS))
			return;
		final long dia = Dia.hoje(mundo);
		final List<BlockPos> sinos = mundo.getPoiManager().getInRange(t -> t.is(PoiTypes.MEETING), p.blockPosition(), d.feira().chama(), PoiManager.Occupancy.ANY).map(PoiRecord::getPos).toList();
		for (BlockPos sino : sinos)
			if (diaDeFeira(mundo.getSeed(), sino, dia, d.dias()))
				abrirFeira(mundo, sino, dia);
	}

	/** Começa a feira deste sino, se ela ainda não começou e o lugar deixa. */
	private static @Nullable Feira abrirFeira(ServerLevel mundo, BlockPos sino, long dia) {
		final GlobalPos onde = GlobalPos.of(mundo.dimension(), sino);
		final Feira antes = FEIRAS.get(onde);
		if (antes != null && antes.dia == dia && !antes.olharDeNovo())
			return antes;
		if (!mundo.isPositionEntityTicking(sino) || Vilas.daqui(mundo, sino) != null || NoiteDosMestres.perto(mundo, Vec3.atCenterOf(sino), 48)
				|| FEIRAS.values().stream().anyMatch(f -> f.mundo == mundo && f.dia == dia && !f.vazia() && f.sino.closerThan(sino, 64)))
			return null;
		final Feira f = Feira.montar(mundo, sino, dia);
		FEIRAS.put(onde, f);
		if (!f.vazia())
			GaletocraftMod.LOGGER.debug("Feira no sino em {}: {}", sino.toShortString(), f.paradas.stream().map(x -> x.oficio.id()).toList());
		return f;
	}

	// ---------------------------------------------------------------- o mapa

	/** No mapa de quem já o viu, até ele pegar a estrada de novo. A feira é um lugar só: o sino. */
	private static void noMapa(ServerPlayer p, Consumer<Lugar> saida) {
		for (Parada x : PARADAS) {
			if (x.mundo != p.level() || x.acabou() || x.noMundo() && x.pessoa.viagem != null && x.pessoa.viagem.momento() == Momento.PARTINDO)
				continue;
			if (x.viram.contains(p.getUUID()) || x.noMundo() && x.pessoa.distanceTo(p) <= DadosMapa.get().galistaVisto() && p.hasLineOfSight(x.pessoa) && x.viram.add(p.getUUID()))
				saida.accept(new Lugar("mascate", p.level().dimension(), x.bloco(), Textos.t("mapa.lugar." + x.oficio.id(), x.quem.nome())));
		}
		for (Feira f : FEIRAS.values())
			if (f.mundo == p.level() && !f.vazia() && !f.acabou() && f.avisou(p))
				saida.accept(new Lugar("mascate", p.level().dimension(), f.sino, Textos.t("mapa.lugar.feira")));
	}

	/** A espécie que leva o mascate: é a única em que a carga dele foi medida. */
	public static String galetoDoMascate() {
		return DadosDaPassagem.get().mascate().galeto();
	}

	/** Clicar no galeto carregado é falar com o mascate dele. */
	public static boolean clicouNoCargueiro(ServerPlayer p, GaloEntity galo) {
		for (Parada x : PARADAS)
			if (x.noMundo() && x.pessoa.viagem instanceof Mascate m && m.galo() == galo) {
				x.pessoa.clicar(p);
				return true;
			}
		return false;
	}

	// ---------------------------------------------------------------- o comando e os testes

	private static int comando(CommandContext<CommandSourceStack> c, Oficio quem) throws CommandSyntaxException {
		if (trazer(c.getSource().getPlayerOrException(), quem) != null)
			return 1;
		c.getSource().sendFailure(Textos.t("passagem.comando.sem_caminho"));
		return 0;
	}

	private static int comandoDaFeira(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		final ServerPlayer p = c.getSource().getPlayerOrException();
		final ServerLevel mundo = (ServerLevel) p.level();
		final Feira f = mundo.getPoiManager().findClosest(t -> t.is(PoiTypes.MEETING), p.blockPosition(), 48, PoiManager.Occupancy.ANY)
				.map(sino -> abrirFeira(mundo, sino, Dia.hoje(mundo))).orElse(null);
		if (f != null && !f.vazia())
			return 1;
		c.getSource().sendFailure(Textos.t("passagem.comando.sem_sino"));
		return 0;
	}

	/** Só para o teste automático: tenta como o jogo tentaria agora, e diz quem está a caminho (null = ninguém). */
	public static @Nullable ViajanteEntity testeTentar(ServerPlayer p) {
		if (podeReceber(p))
			trazer(p);
		return testeQuem((ServerLevel) p.level());
	}

	/** Só para o teste automático: este vem agora, sem olhar o dia. */
	public static @Nullable ViajanteEntity testeTrazer(ServerPlayer p, Oficio quem) {
		final Parada x = trazer(p, quem);
		return x == null ? null : x.pessoa;
	}

	/** Só para o teste automático: quem veio até um jogador e está no mundo. */
	public static @Nullable ViajanteEntity testeQuem(ServerLevel mundo) {
		return PARADAS.stream().filter(x -> x.mundo == mundo && x.noMundo()).map(x -> x.pessoa).findFirst().orElse(null);
	}

	/** Só para o teste automático: em que momento do dia dela esta pessoa está ("CHEGANDO", "VENDENDO"...). */
	public static String testeMomento(ViajanteEntity v) {
		return v.viagem == null ? "" : v.viagem.momento().name();
	}

	/** Só para o teste automático: hoje há feira neste sino, qualquer que seja o dia. Devolve quantos vêm. */
	public static int testeFeira(ServerLevel mundo, BlockPos sino) {
		final Feira f = abrirFeira(mundo, sino, Dia.hoje(mundo));
		return f == null ? 0 : f.paradas.size();
	}

	/** Só para o teste automático: a feira deste sino tem esta gente no mundo agora. */
	public static List<ViajanteEntity> testeFeirantes(ServerLevel mundo, BlockPos sino) {
		final Feira f = FEIRAS.get(GlobalPos.of(mundo.dimension(), sino));
		return f == null ? List.of() : f.paradas.stream().filter(Parada::noMundo).map(x -> x.pessoa).toList();
	}

	/** Só para as fotos: alguém atrás do que vende, tudo armado; ou, sem armar, com a barraca nas costas. Fica parado até ser tirado do mundo. */
	public static ViajanteEntity testeVitrine(ServerLevel mundo, Oficio quem, int corpo, Vec3 onde, float giro, boolean armada) {
		return testeVitrine(mundo, new Pessoa(quem, corpo, "", NomesDeGente.de(quem, corpo, corpo)), onde, giro, armada);
	}

	public static ViajanteEntity testeVitrine(ServerLevel mundo, Pessoa quem, Vec3 onde, float giro, boolean armada) {
		final Parada x = new Parada(mundo, Dia.hoje(mundo), quem, null);
		final ViajanteEntity v = pessoa(x, armada ? onde.subtract(Vec3.directionFromRotation(0, giro)) : onde, giro);
		v.setNoAi(true);
		v.trouxa(!armada);
		mundo.addFreshEntity(v);
		if (armada)
			TendaEntity.armar(mundo, v, onde, giro, true);
		return v;
	}

	/** Só para o teste automático: esquece as visitas e as feiras de hoje. */
	public static void testeEsquecer(ServerPlayer p) {
		p.removeAttached(LEVA);
		todas().stream().filter(Parada::noMundo).toList().forEach(x -> x.pessoa.discard());
		PARADAS.clear();
		FEIRAS.clear();
	}

	/** Só para o teste automático: hoje é dia de alguém vir até o jogador? E de feira neste sino? */
	public static boolean testeEhDia(ServerLevel mundo, @Nullable BlockPos sino) {
		final int dias = DadosDaPassagem.get().dias();
		final long dia = Dia.hoje(mundo);
		return sino == null ? diaDeVisita(mundo.getSeed(), dia, dias) : diaDeFeira(mundo.getSeed(), sino, dia, dias);
	}
}
