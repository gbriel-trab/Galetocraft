package br.galetocraft.vila;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import br.galetocraft.evento.Canto;
import br.galetocraft.mundo.LuaCheia;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Quem está acordado nas vilas. Cada banca, capacho e ladrilho olha em volta uma vez por segundo: com alguém por perto, traz a
 * gente dela na hora certa; sem ninguém, recolhe todo mundo. Aqui também acendem as janelas, abrem as bancas e toca o sino.
 */
final class Povo {
	static final int DIA = 24000, SEIS_DA_TARDE = 12000;
	/** O sino da praça: 7h, meio-dia e 18h. */
	private static final int[] SINO = { 1000, 6000, SEIS_DA_TARDE };
	/** O meio do largo, onde a gente se junta para prosear: de qualquer beira se vê quem está nele. */
	static final double LARGO = 8;
	/** Uma Rinha interessa à praça até esta distância do meio dela. */
	private static final double RINHA_NA_PRACA = 16;
	/** Até onde se procura a porta de casa de quem trabalha ou passeia na praça. */
	private static final double PORTA_PERTO = 56;

	private static final Set<PovoEntity> ACORDADOS = new HashSet<>();
	private static final Set<LugarMemoria> CASAS = new HashSet<>();
	/** Até quando cada jogador já tem uma fala para ouvir, e até quando ninguém mais o cumprimenta. */
	private static final Map<UUID, Long> OUVINDO = new HashMap<>(), CUMPRIMENTADO = new HashMap<>();
	/** O último tick em que alguém procurou caminho: um por tick, para uma cidade inteira não pensar ao mesmo tempo. */
	private static long caminho = -1;

	private Povo() {}

	static void registrar() {
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			ACORDADOS.clear();
			CASAS.clear();
			OUVINDO.clear();
			CUMPRIMENTADO.clear();
			caminho = -1;
		});
		ServerPlayerEvents.LEAVE.register(p -> {
			OUVINDO.remove(p.getUUID());
			CUMPRIMENTADO.remove(p.getUUID());
		});
	}

	// ---------------------------------------------------------------- quem existe

	/** As bancas, capachos e ladrilhos carregados deste mundo. */
	static Stream<LugarMemoria> casas(ServerLevel mundo) {
		return CASAS.stream().filter(c -> c.getLevel() == mundo && !c.isRemoved());
	}

	static void fechou(LugarMemoria casa) {
		CASAS.remove(casa);
	}

	/** Quem está acordado neste mundo agora. */
	static List<PovoEntity> acordados(ServerLevel mundo) {
		ACORDADOS.removeIf(PovoEntity::isRemoved);
		return ACORDADOS.stream().filter(p -> p.level() == mundo).toList();
	}

	/** Alguém já está neste lugar, ou a caminho dele? */
	static boolean ocupado(PovoEntity quem, BlockPos onde) {
		return outras(quem).anyMatch(p -> onde.equals(p.rotina.lugar()));
	}

	static boolean podeProcurarCaminho(ServerLevel mundo) {
		if (caminho == mundo.getGameTime())
			return false;
		caminho = mundo.getGameTime();
		return true;
	}

	/** Este jogador pode ouvir uma fala deste tamanho agora? Se pode, já conta: uma rua inteira não fala em coro. */
	static boolean podeOuvir(UUID jogador, long agora, int ticks) {
		if (!passou(OUVINDO, jogador, agora))
			return false;
		OUVINDO.put(jogador, agora + ticks);
		return true;
	}

	/** Quem tem um recado de verdade não espera a prosa do largo acabar: fala por cima, e os outros é que esperam. */
	static void passarNaFrente(UUID jogador, long agora, int ticks) {
		OUVINDO.put(jogador, agora + ticks);
	}

	/**
	 * Alguém pode cumprimentar este jogador agora? Se pode, já conta. No largo cheio sempre há mais um para dar bom-dia: entre um e outro
	 * sobra tempo de ouvir quem está de prosa, e quem só acena não cala ninguém.
	 */
	static boolean podeCumprimentar(UUID jogador, long agora, boolean falando) {
		if (!passou(CUMPRIMENTADO, jogador, agora) || falando && !podeOuvir(jogador, agora, Rotina.FALA))
			return false;
		CUMPRIMENTADO.put(jogador, agora + DadosDaVila.OI_POR_JOGADOR);
		return true;
	}

	private static boolean passou(Map<UUID, Long> marca, UUID jogador, long agora) {
		final long ate = marca.getOrDefault(jogador, 0L);
		return agora >= ate || ate - agora >= DIA; // um dia à frente é marca de outro mundo
	}

	/** Quantas pessoas, fora esta, estão no meio do largo ou (se não é só quem já chegou) a caminho dele. */
	static long noLargo(PovoEntity quem, BlockPos meio, boolean soQuemChegou) {
		return outras(quem).filter(p -> p.rotina.lugar() != null && p.rotina.lugar().closerThan(meio, LARGO) && (!soQuemChegou || p.position().closerThan(Vec3.atBottomCenterOf(meio), LARGO + 3))).count();
	}

	/** A que distância daqui fica a pessoa mais perto, ou o lugar para onde ela vai. */
	static double folga(PovoEntity quem, BlockPos daqui) {
		return Math.sqrt(outras(quem).map(p -> p.rotina.lugar()).filter(Objects::nonNull).mapToDouble(l -> l.distSqr(daqui)).min().orElse(10000));
	}

	/** As outras pessoas acordadas neste mundo que têm uma rotina. */
	static Stream<PovoEntity> outras(PovoEntity quem) {
		return ACORDADOS.stream().filter(p -> p != quem && !p.isRemoved() && p.level() == quem.level() && p.rotina != null);
	}

	/** Dá para pôr gente aqui? Num pedaço de mundo que ainda está chegando, ou indo embora, ela sumiria com ele ou ficaria parada no ar. */
	static boolean acordado(ServerLevel mundo, BlockPos onde) {
		return mundo.isPositionEntityTicking(onde);
	}

	/** O pedaço em que este bloco está, e o do lado quando ele fica na beira: a porta e o balcão são a um ou dois passos dele. */
	private static boolean acordadoEmVolta(ServerLevel mundo, BlockPos onde) {
		return acordado(mundo, onde.offset(3, 0, 3)) && acordado(mundo, onde.offset(3, 0, -3)) && acordado(mundo, onde.offset(-3, 0, 3)) && acordado(mundo, onde.offset(-3, 0, -3));
	}

	/** De onde é quem mora aqui: a praça da vila; o que foi posto à mão fora de uma vila conta como um lugar só. */
	private static BlockPos daVila(LugarMemoria casa) {
		return casa.vila() == null ? BlockPos.ZERO : casa.vila().praca();
	}

	/**
	 * Quem dá lugar a mais um quando o mundo já tem gente demais acordada, porque há jogadores em várias vilas: alguém à toa na mais
	 * cheia, para onde ninguém está olhando. Quem vende sempre cabe; quem passeia, só até as vilas se igualarem. Null = ninguém sai.
	 */
	static <P, V> @Nullable P quemSai(Collection<P> aToa, Function<P, V> vila, V aqui, boolean vende, Predicate<P> aVista) {
		final Map<V, Long> quantos = aToa.stream().collect(Collectors.groupingBy(vila, Collectors.counting()));
		final long bastam = vende ? 0 : quantos.getOrDefault(aqui, 0L) + 1;
		return aToa.stream().filter(p -> quantos.get(vila.apply(p)) > bastam).sorted(Comparator.comparingLong(p -> -quantos.get(vila.apply(p))))
				.filter(p -> !aVista.test(p)).findFirst().orElse(null);
	}

	private static boolean darLugar(ServerLevel mundo, LugarMemoria casa) {
		final PovoEntity quem = quemSai(acordados(mundo).stream().filter(p -> p.rotina instanceof Morador && !(p.rotina instanceof Aprendiz || p.rotina instanceof Fotografo)).toList(), p -> daVila(p.rotina.casa), daVila(casa),
				casa.oficio() != null, p -> Estrada.avistado(mundo, p.getEyePosition(), DadosDaVila.SOMEM));
		if (quem == null)
			return false;
		quem.rotina.fechar();
		quem.discard();
		return true;
	}

	/** Põe no mundo a pessoa desta vaga, ainda sem lugar: quem chama diz onde ela fica. */
	static @Nullable PovoEntity trazer(ServerLevel mundo, LugarMemoria casa, int vaga, Vec3 onde, float giro) {
		if (acordados(mundo).size() >= DadosDaVila.NO_MAXIMO && !darLugar(mundo, casa))
			return null;
		final PovoEntity p = PovoEntity.TIPO.create(mundo, EntitySpawnReason.EVENT);
		if (p == null)
			return null;
		final Oficio oficio = casa.oficio();
		p.definir(casa.quem(vaga));
		if (casa.vila() != null)
			p.morar(casa.vila().estilo(), casa.vila().praca());
		p.rotina = oficio != null ? new Vendedor(p, casa, vaga) : Aprendizes.ehAprendiz(p.cara()) ? new Aprendiz(p, casa, vaga)
				: casa.fotografa(vaga) ? new Fotografo(p, casa, vaga) : new Morador(p, casa, vaga);
		p.snapTo(onde.x, onde.y, onde.z, giro, 0);
		p.setYBodyRot(giro);
		p.setYHeadRot(giro);
		if (!mundo.addFreshEntity(p))
			return null;
		ACORDADOS.add(p);
		casa.saiu(vaga, p);
		return p;
	}

	// ---------------------------------------------------------------- uma vez por segundo, cada casa na sua hora

	static int hora(ServerLevel mundo) {
		return mundo.dimensionType().hasFixedTime() ? DIA / 4 : (int) Math.floorMod(mundo.getDayTime(), (long) DIA);
	}

	static boolean chove(ServerLevel mundo, BlockPos onde) {
		return mundo.isRaining() && mundo.getBiome(onde).value().getPrecipitationAt(onde, mundo.getSeaLevel()) != Biome.Precipitation.NONE;
	}

	static boolean temGente(ServerLevel mundo, BlockPos onde, double longe) {
		return mundo.players().stream().anyMatch(p -> !p.isSpectator() && p.distanceToSqr(Vec3.atCenterOf(onde)) < longe * longe);
	}

	static void cuidar(ServerLevel mundo, LugarMemoria casa) {
		CASAS.add(casa);
		if (casa.oficio() == null)
			luzes(mundo, casa, hora(mundo));
		final boolean chegou = !casa.acordada;
		if (!temGente(mundo, casa.getBlockPos(), chegou ? DadosDaVila.APARECEM : DadosDaVila.SOMEM)) {
			if (!chegou && !casa.alguemVe(mundo))
				casa.recolher();
			return;
		}
		if (chegou && !acordadoEmVolta(mundo, casa.getBlockPos()))
			return;
		casa.acordada = true;
		final int hora = hora(mundo);
		if (chegou && casa.oficio() != null && casa.vila() != null)
			LivroDeVilas.de(mundo).anotar(casa.vila(), casa.getBlockPos(), casa.oficio());
		olharRinha(mundo, casa);
		if (casa.oficio() != null)
			cuidarDaBanca(mundo, casa, chegou, hora);
		else
			cuidarDaCasa(mundo, casa, chegou, hora);
		casa.porOQuadro(mundo);
		casa.porACopa(mundo);
		casa.porOPalco(mundo);
		casa.porABalanca(mundo);
		casa.porOEstudio(mundo);
		tocarSino(mundo, casa, hora);
		casa.relogio = hora;
	}

	private static void cuidarDaBanca(ServerLevel mundo, LugarMemoria banca, boolean chegou, int hora) {
		if (banca.pessoa(0) == null && DadosDaVila.horario(banca.oficio()).aberto(hora))
			Vendedor.chamar(mundo, banca, chegou);
		abrir(mundo, banca, banca.pessoa(0) != null && banca.pessoa(0).rotina instanceof Vendedor v && v.noBalcao());
	}

	static void abrir(ServerLevel mundo, LugarMemoria banca, boolean aberta) {
		final BlockState estado = banca.getBlockState();
		if (estado.getValue(BancaBlock.ABERTA) != aberta)
			mundo.setBlock(banca.getBlockPos(), estado.setValue(BancaBlock.ABERTA, aberta), Block.UPDATE_ALL);
	}

	/** Quem chega de longe já encontra todo mundo na rua; quem não coube nela, ou ia surgir na frente dele, sai pela porta: um agora e os outros depois. */
	private static void cuidarDaCasa(ServerLevel mundo, LugarMemoria casa, boolean chegou, int hora) {
		if (chegou)
			faltam(mundo, casa, hora).forEach(vaga -> Morador.chamar(mundo, casa, vaga, true, hora));
		if (mundo.getGameTime() >= casa.proxima && faltam(mundo, casa, hora).anyMatch(vaga -> Morador.chamar(mundo, casa, vaga, false, hora)))
			casa.proxima = mundo.getGameTime() + 100;
	}

	private static IntStream faltam(ServerLevel mundo, LugarMemoria casa, int hora) {
		return IntStream.range(0, casa.gente()).filter(vaga -> casa.pessoa(vaga) == null && Morador.saiDeCasa(mundo, casa, vaga, hora));
	}

	/** As luzes não esperam ninguém chegar perto: de longe já se vê a vila acesa. */
	private static void luzes(ServerLevel mundo, LugarMemoria casa, int hora) {
		final boolean noite = casa.ehAPraca() ? hora >= SEIS_DA_TARDE - 300 && hora < 23300 : janelaAcesa(mundo, casa, hora);
		final boolean aMao = casa.ehAPraca() && mundo.getGameTime() < casa.aMao; // os galetos estão nisso
		for (Marca.Lugar l : casa.lugares())
			if (l.tipo().equals("luz") && !aMao)
				acender(mundo, l.onde(), noite);
			else if (l.tipo().equals("fogo")) // o fogão acende com o dia e apaga depois do jantar
				acender(mundo, l.onde(), hora > 23300 - casa.semente(2) % 600 || hora < 14500);
	}

	/** As janelas acendem às 18h e apagam uma a uma; de manhã cedo, quem levanta acende de novo. A praça fica acesa a noite toda. */
	private static boolean janelaAcesa(ServerLevel mundo, LugarMemoria casa, int hora) {
		final int sorte = Math.floorMod((int) (casa.semente(1) >>> 5), 3000);
		return hora >= SEIS_DA_TARDE - 200 + sorte / 10 && hora < 15000 + sorte + LuaCheia.serao(mundo) || hora > 22400 + sorte / 4;
	}

	private static void acender(ServerLevel mundo, BlockPos onde, boolean sim) {
		if (!mundo.isLoaded(onde))
			return;
		final BlockState estado = mundo.getBlockState(onde);
		if (estado.hasProperty(BlockStateProperties.LIT) && estado.getValue(BlockStateProperties.LIT) != sim)
			mundo.setBlock(onde, estado.setValue(BlockStateProperties.LIT, sim), Block.UPDATE_ALL);
	}

	private static void tocarSino(ServerLevel mundo, LugarMemoria praca, int hora) {
		for (int h : SINO)
			if (praca.relogio >= 0 && praca.relogio < h && hora >= h && hora < h + 100)
				tocarSino(mundo, praca);
	}

	/** Uma badalada. */
	static void tocarSino(ServerLevel mundo, LugarMemoria praca) {
		praca.lugares("sino").forEach(l -> {
			if (mundo.isLoaded(l.onde()) && mundo.getBlockState(l.onde()).getBlock() instanceof BellBlock sino)
				sino.attemptToRing(mundo, l.onde(), null);
		});
	}

	private static void olharRinha(ServerLevel mundo, LugarMemoria praca) {
		if (!praca.ehAPraca())
			return;
		final Vec3 meio = Vec3.atCenterOf(praca.getBlockPos());
		praca.rinha = null;
		final boolean novo = praca.show == null;
		praca.show = Canto.show(mundo, praca.getBlockPos());
		if (praca.show != null) {
			if (novo) // quem estava parado bem ali sai já
				acordados(mundo).stream().filter(p -> p.rotina != null && praca.show.tapa(p.getX(), p.getZ())).forEach(p -> p.rotina.largar());
			praca.rinha = Vec3.atBottomCenterOf(praca.getBlockPos().above());
			return;
		}
		for (ServerPlayer p : mundo.players()) {
			final GerenciadorRinhas.EmCampo r = GerenciadorRinhas.emCampo(p);
			if (r != null && r.meu().position().add(r.dele().position()).scale(0.5).closerThan(meio, RINHA_NA_PRACA))
				praca.rinha = r.meu().position().add(r.dele().position()).scale(0.5);
		}
	}

	// ---------------------------------------------------------------- portas

	/** Uma porta por onde alguém entra e sai: a célula de fora e para onde fica o lado de dentro. */
	record Porta(BlockPos fora, net.minecraft.core.Direction dentro) {
		BlockPos batente() {
			return fora.relative(dentro);
		}
	}

	/** Tem alguém no capacho desta porta? Quem ia sair por ela espera: ali só cabe um corpo. */
	static boolean naPorta(ServerLevel mundo, Porta p) {
		return acordados(mundo).stream().anyMatch(o -> o.position().closerThan(Vec3.atBottomCenterOf(p.fora()), 0.9));
	}

	private static Porta porta(LugarMemoria capacho) {
		return new Porta(capacho.getBlockPos(), capacho.frente().getOpposite());
	}

	/**
	 * As portas de casa desta pessoa, a melhor primeiro. Quem mora tem a da frente e a dos fundos; quem vende e quem passeia na
	 * praça mora numa das três casas mais perto, sempre na mesma.
	 */
	static List<Porta> portas(ServerLevel mundo, LugarMemoria casa, int vaga) {
		final List<Porta> l = new ArrayList<>();
		if (casa.getBlockState().getBlock() instanceof CapachoBlock) {
			l.add(porta(casa));
			casa.lugares("porta").forEach(p -> l.add(new Porta(p.onde(), p.lado().getOpposite())));
			return l;
		}
		final Vec3 aqui = Vec3.atCenterOf(casa.getBlockPos());
		casas(mundo).filter(c -> c.getBlockState().getBlock() instanceof CapachoBlock && Vec3.atCenterOf(c.getBlockPos()).closerThan(aqui, PORTA_PERTO))
				.sorted(Comparator.comparingDouble(c -> c.getBlockPos().distSqr(casa.getBlockPos()))).limit(3).forEach(c -> l.add(porta(c)));
		if (l.size() > 1 && casa.oficio() != Oficio.BENZEDEIRA) // ela mora na casa em que atende
			java.util.Collections.rotate(l, (int) Math.floorMod(casa.semente(vaga) >>> 7, (long) l.size()));
		return l;
	}
}
