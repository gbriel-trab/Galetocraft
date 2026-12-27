package br.galetocraft.vila;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import br.galetocraft.mundo.LuaCheia;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Quem mora: de dia está na rua, de prosa no largo, vendo as bancas, sentada ou passeando devagar; às vezes cuida da roça dos
 * fundos. À tardinha senta na calçada; com chuva ou de noite entra. Se tem Rinha na praça, vai para a beira da roda.
 */
class Morador extends Rotina {
	/** Só passeia até aqui de casa. */
	private static final double PERTO = 52;
	/** Quem assiste a uma Rinha fica fora da roda e da arquibancada, mas não longe. */
	private static final double DA_RODA = 9.6, ATE_A_RODA = 20;
	/** Quem ouve um concurso de canto fica a esta distância do caixote, e a mais que isto (em radianos) do lado de quem julga. */
	private static final double DO_PALCO = 5.6, FORA_DA_FRENTE = 1.25;
	private static final int TARDINHA = 11200, MADRUGADA = 22000;

	/** Quantos tamanhos de roda se tentam para o pega-pega, de meio em meio bloco. */
	private static final int RODAS = 8;
	/** O pega-pega começa com a criança já perto do largo: de longe, cansava no caminho e não brincava. */
	private static final double ATE_A_BRINCADEIRA = 20;

	private boolean assistindo;
	/** Está na roça: dali só se sai pela porta dos fundos. voltas: quantas vezes já mexeu nela. */
	boolean nosFundos;
	private int voltas;
	/** Quando a criança pode brincar outra vez. */
	private long brinca;

	Morador(PovoEntity eu, LugarMemoria casa, int vaga) {
		super(eu, casa, vaga);
	}

	/** Esta pessoa está na rua a esta hora? Cada uma tem a sua hora de levantar e de se recolher (na lua cheia, mais tarde), e ninguém passeia na chuva. */
	static boolean saiDeCasa(ServerLevel mundo, LugarMemoria casa, int vaga, int hora) {
		final int sorte = (int) Math.floorMod(casa.semente(vaga) >>> 9, 3000L);
		return (hora > 22900 + sorte / 3 || hora < 12800 + sorte + LuaCheia.serao(mundo)) && !Povo.chove(mundo, casa.getBlockPos());
	}

	static boolean ehTarde(int hora) {
		return hora >= TARDINHA && hora < MADRUGADA;
	}

	/**
	 * Quem já está por perto a vê sair pela porta; quem chega de longe já a encontra na rua. Só que a rua pode ficar bem mais perto de
	 * quem joga do que a casa dela: se ela fosse surgir na frente dele, fica em casa, e sai pela porta. Devolve se a vez foi dela.
	 */
	static boolean chamar(ServerLevel mundo, LugarMemoria casa, int vaga, boolean chegou, int hora) {
		final List<Povo.Porta> portas = Povo.portas(mundo, casa, vaga);
		final boolean roca = vaga > 0 && !ehTarde(hora) && mundo.getRandom().nextInt(4) == 0 && casa.lugares("porta").findAny().isPresent() && rocaVaga(mundo, casa, null) != null;
		final Povo.Porta p = portas.isEmpty() ? null : portas.get(roca ? 1 : 0);
		final boolean temPorta = p != null && Povo.acordado(mundo, p.batente());
		if (p != null && !temPorta && !chegou) // a porta dela está longe de quem joga: não aparece do nada no meio da praça, e não segura as outras
			return false;
		if (temPorta && !chegou && Povo.naPorta(mundo, p))
			return false;
		final PovoEntity quem = !temPorta ? Povo.trazer(mundo, casa, vaga, Vec3.atBottomCenterOf(casa.getBlockPos().above()), 0)
				: Povo.trazer(mundo, casa, vaga, chegou ? Vec3.atBottomCenterOf(p.fora()) : dentro(p), p.dentro().getOpposite().toYRot());
		if (quem == null || !(quem.rotina instanceof Morador m))
			return true;
		m.nosFundos = roca;
		if (chegou || !temPorta) {
			m.aparecer(mundo);
			// ia surgir na frente de quem chega, ou dentro de outra pessoa: sai pela porta daqui a pouco
			if (m.alguemVe(mundo) && !Povo.temGente(mundo, casa.getBlockPos(), VISTA) || Povo.outras(quem).anyMatch(o -> o.position().closerThan(quem.position(), 0.9)))
				quem.discard();
		} else
			m.sair(mundo, p, () -> m.ficar(20));
		return true;
	}

	@Override
	List<Povo.Porta> portas(ServerLevel mundo) {
		final List<Povo.Porta> l = super.portas(mundo);
		return nosFundos && l.size() > 1 ? l.subList(1, l.size()) : l;
	}

	void chegouEm(Marca.Lugar l, int ticks) {
		parou(l.onde());
		ficar(ticks);
		eu.trabalhar(l.tipo().equals("quintal"));
	}

	@Override
	void decidir(ServerLevel mundo, int hora) {
		eu.trabalhar(false);
		if (nosFundos) {
			cuidarDaRoca(mundo);
			return;
		}
		final LugarMemoria praca = casa.praca();
		final Vec3 rinha = praca == null ? null : praca.rinha;
		if (rinha != null && rinha.closerThan(eu.position(), PERTO)) {
			assistir(mundo, praca, rinha);
			return;
		}
		assistindo = false;
		final boolean tarde = ehTarde(hora);
		if (praca != null && faltaGenteNoLargo(praca.vila(), tarde) && irAoLargo(mundo, praca.vila().praca()))
			return;
		if (!tarde && praca != null && sorte.nextInt(3) > 0 && brincar(mundo, praca.vila().praca()))
			return;
		final float dado = sorte.nextFloat();
		if (tarde ? dado < 0.7f && irSentar(mundo, 24, 700)
				: dado < 0.25f ? irSentar(mundo, PERTO, 400) : dado < 0.5f ? irProsear(mundo, o -> o.closerThan(eu, 30)) : dado < 0.7f && verUmaBanca(mundo))
			return;
		final Marca.Lugar ponto = escolher(pontos(praca).filter(l -> livre(mundo, l.onde())), PERTO);
		if (ponto != null)
			ir(ponto.onde(), () -> chegouEm(ponto, 100 + sorte.nextInt(300)));
		else if (aparecendo() || !darPassagem(mundo))
			ficar(aparecendo() ? 20 : 200);
	}

	/** Sem lugar vago aonde ir, quem está na soleira dá uns passos pela rua: a porta fica livre para os outros da casa. */
	boolean darPassagem(ServerLevel mundo) {
		final BlockPos soleira = casa.getBlockPos();
		if (eu.blockPosition().distManhattan(soleira) > 1)
			return false;
		for (int degrau : new int[] { 0, -1, 1, -2 }) {
			final Marca.Lugar l = maisVazio(mundo, Vec3.atBottomCenterOf(soleira.relative(casa.frente(), 4).above(degrau)), 0, 2.5);
			if (l != null) {
				ir(l.onde(), () -> chegouEm(l, 200 + sorte.nextInt(300)));
				return true;
			}
		}
		return false;
	}

	/** Uma volta ou duas na roça, e para dentro: daqui a pouco ela sai outra vez, pela frente. */
	private void cuidarDaRoca(ServerLevel mundo) {
		final Marca.Lugar roca = rocaVaga(mundo, casa, eu);
		if (roca == null || voltas++ > 0 && sorte.nextBoolean())
			voltarParaCasa(mundo);
		else
			ir(roca.onde(), () -> chegouEm(roca, 300 + sorte.nextInt(600)));
	}

	/** O canto da roça desta casa em que não há mais ninguém, nem a caminho: ali só cabe uma pessoa. */
	private static Marca.@Nullable Lugar rocaVaga(ServerLevel mundo, LugarMemoria casa, @Nullable PovoEntity eu) {
		return casa.lugares("quintal").filter(l -> Povo.acordados(mundo).stream().noneMatch(p -> p != eu && l.onde().equals(p.rotina.lugar()))).findFirst().orElse(null);
	}

	// ---------------------------------------------------------------- na rua, com os outros

	/** O meio do largo nunca fica vazio de dia: quem está nele só sai quando outros já chegaram. */
	private boolean faltaGenteNoLargo(Vila vila, boolean tarde) {
		final boolean estou = eu.position().closerThan(Vec3.atBottomCenterOf(vila.praca()), Povo.LARGO + 1);
		return vila.praca().closerThan(casa.getBlockPos(), PERTO) && Povo.noLargo(eu, vila.praca(), estou) < DadosDaVila.noLargo(vila.tamanho()) / (tarde ? 2 : 1);
	}

	/** Para junto de quem está sozinho no largo, ou para o canto mais vazio dele. */
	private boolean irAoLargo(ServerLevel mundo, BlockPos praca) {
		final Vec3 meio = Vec3.atBottomCenterOf(praca);
		if (irProsear(mundo, o -> o.position().closerThan(meio, Povo.LARGO)))
			return true;
		final Marca.Lugar l = maisVazio(mundo, meio, 3, Povo.LARGO - 0.6);
		if (l == null)
			return false;
		ir(l.onde(), () -> chegouEm(l, 200 + sorte.nextInt(400)));
		return true;
	}

	/** De alguns lugares sorteados num anel em volta deste ponto, o que tem mais espaço em volta. */
	Marca.@Nullable Lugar maisVazio(ServerLevel mundo, Vec3 meio, double de, double ate) {
		BlockPos melhor = null;
		double folga = 1.9;
		for (int i = 0; i < 12; i++) {
			final double giro = sorte.nextDouble() * 2 * Math.PI, longe = Mth.lerp(sorte.nextDouble(), de, ate);
			final BlockPos p = BlockPos.containing(meio.add(Math.cos(giro) * longe, 0, Math.sin(giro) * longe));
			final double f = Povo.folga(eu, p);
			if (f > folga && livre(mundo, p) && !soleira(mundo, p)) {
				folga = f;
				melhor = p;
			}
		}
		return melhor == null ? null : new Marca.Lugar("ponto", melhor, null);
	}

	/** Pega-pega no largo: o galeto da criança corre na frente dela, numa roda onde não há ninguém parado. */
	boolean brincar(ServerLevel mundo, BlockPos praca) {
		final long agora = mundo.getGameTime();
		if (!crianca() || compadre == null || compadre.corpo() == null || agora < brinca || !praca.closerThan(eu.blockPosition(), ATE_A_BRINCADEIRA) || !praca.closerThan(casa.getBlockPos(), PERTO))
			return false;
		final Vec3 meio = Vec3.atBottomCenterOf(praca);
		final int comeco = sorte.nextInt(RODAS);
		final double raio = IntStream.range(0, RODAS).mapToDouble(i -> 3.5 + (comeco + i) % RODAS * 0.5).filter(r -> rodaLivre(mundo, meio, r)).findFirst().orElse(0);
		if (raio == 0)
			return false;
		brinca = agora + 1200 + sorte.nextInt(1200);
		final Vec3 daqui = eu.position().subtract(meio);
		final double onde = Math.atan2(daqui.z, daqui.x) / (2 * Math.PI);
		ir(naRoda(meio, raio, onde), () -> correrNaRoda(praca, raio, 260 + sorte.nextInt(200)));
		return true;
	}

	/** Ninguém parado nesta roda, e nada no caminho. */
	private boolean rodaLivre(ServerLevel mundo, Vec3 meio, double raio) {
		return Povo.outras(eu).noneMatch(o -> Math.abs(o.position().distanceTo(meio) - raio) < 1) && IntStream.range(0, 16).allMatch(i -> livre(mundo, naRoda(meio, raio, i / 16.0)));
	}

	private static BlockPos naRoda(Vec3 meio, double raio, double volta) {
		return BlockPos.containing(meio.add(Math.cos(volta * 2 * Math.PI) * raio, 0.1, Math.sin(volta * 2 * Math.PI) * raio));
	}

	/** Vai até alguém que está parado e sozinho, se há lugar do lado. */
	private boolean irProsear(ServerLevel mundo, Predicate<PovoEntity> quais) {
		for (PovoEntity o : Povo.outras(eu).filter(o -> o.rotina instanceof Morador m && m.sozinha() && !m.nosFundos && !m.assistindo && !soleira(mundo, o.blockPosition()) && o.blockPosition().closerThan(casa.getBlockPos(), PERTO) && quais.test(o))
				.sorted(Comparator.comparingDouble(eu::distanceToSqr)).limit(4).toList()) {
			final BlockPos lado = doLado(mundo, o);
			if (lado != null) {
				irFalar(o.rotina, lado, 300 + sorte.nextInt(500));
				return true;
			}
		}
		return false;
	}

	/** De onde se conversa com esta pessoa: na frente do banco, se está sentada; na diagonal, se está de pé. */
	private @Nullable BlockPos doLado(ServerLevel mundo, PovoEntity o) {
		final BlockPos p = o.blockPosition();
		Direction f = o.getDirection();
		if (!o.sentado())
			f = Direction.from2DDataValue(sorte.nextInt(4));
		final BlockPos frente = p.relative(f), atras = p.relative(f, -1);
		final Direction d = f.getClockWise();
		for (BlockPos c : o.sentado() ? List.of(p.relative(f, 2), frente.relative(d), frente.relative(d, -1))
				: List.of(frente.relative(d), atras.relative(d), frente.relative(d, -1), atras.relative(d, -1), p.relative(f, 2)))
			if (livre(mundo, c) && !soleira(mundo, c) && !Povo.ocupado(eu, c))
				return c;
		return null;
	}

	/** O capacho de uma casa: ninguém para ali nem para conversar, porque é por ele que se sai e se entra. */
	private static boolean soleira(ServerLevel mundo, BlockPos onde) {
		return mundo.getBlockState(onde).getBlock() instanceof CapachoBlock;
	}

	/** Um dedo de prosa com quem vende, um passo para o lado: o balcão fica livre para quem joga. */
	private boolean verUmaBanca(ServerLevel mundo) {
		final List<LugarMemoria> abertas = Povo.casas(mundo).filter(b -> b.oficio() != null && b.getBlockPos().closerThan(casa.getBlockPos(), PERTO) && b.pessoa(0) != null
				&& b.pessoa(0).rotina instanceof Vendedor v && v.noBalcao() && v.sozinha()).toList();
		if (abertas.isEmpty())
			return false;
		final LugarMemoria banca = abertas.get(sorte.nextInt(abertas.size()));
		final BlockPos frente = banca.getBlockPos().relative(banca.frente());
		for (Direction d : new Direction[] { banca.frente().getClockWise(), banca.frente().getCounterClockWise() })
			if (livre(mundo, frente.relative(d)) && !Povo.ocupado(eu, frente.relative(d))) {
				irFalar(banca.pessoa(0).rotina, frente.relative(d), 160 + sorte.nextInt(240));
				return true;
			}
		return false;
	}

	private boolean irSentar(ServerLevel mundo, double ate, int ticks) {
		final Marca.Lugar banco = escolher(bancos(mundo).stream().filter(b -> !b.onde().equals(lugar())), ate);
		if (banco == null)
			return false;
		sentarEm(mundo, banco, ticks + sorte.nextInt(600));
		return true;
	}

	private Stream<Marca.Lugar> pontos(@Nullable LugarMemoria praca) {
		return praca == null || praca == casa ? casa.lugares("ponto") : Stream.concat(casa.lugares("ponto"), praca.lugares("ponto"));
	}

	/** Um lugar vago ao acaso, até esta distância de onde ela está e sem se afastar demais de casa. */
	private Marca.@Nullable Lugar escolher(Stream<Marca.Lugar> lugares, double perto) {
		final BlockPos aqui = eu.blockPosition();
		final List<Marca.Lugar> l = lugares.filter(x -> x.onde().closerThan(aqui, perto) && x.onde().closerThan(casa.getBlockPos(), PERTO) && x.onde().distManhattan(aqui) > 1 && !Povo.ocupado(eu, x.onde())).toList();
		return l.isEmpty() ? null : l.get(sorte.nextInt(l.size()));
	}

	// ---------------------------------------------------------------- a Rinha

	/** O lugar vago mais perto dali que não atrapalha a luta, de preferência do lado em que ela já está. Já está num bom? Então torce. */
	private void assistir(ServerLevel mundo, LugarMemoria praca, Vec3 rinha) {
		if (praca.show != null && !(assistindo && eu.position().closerThan(rinha, DO_PALCO + 3))) {
			irAoShow(mundo, rinha, praca.show.frente());
			return;
		}
		if (assistindo && eu.position().closerThan(rinha, ATE_A_RODA + 2)) {
			if (sorte.nextInt(3) == 0)
				acenar(30);
			ficar(40 + sorte.nextInt(60));
			virar(giro(eu.position(), rinha));
			return;
		}
		final Marca.Lugar l = praca.lugares().stream().filter(x -> x.tipo().equals("ponto") || x.tipo().equals("banco"))
				.filter(x -> !Povo.ocupado(eu, x.onde()) && (x.tipo().equals("banco") || livre(mundo, x.onde()))).filter(x -> {
					final double d = Vec3.atBottomCenterOf(x.onde()).distanceTo(rinha);
					return d > DA_RODA && d < ATE_A_RODA;
				}).min(Comparator.<Marca.Lugar, Boolean>comparing(x -> cruza(eu.position(), Vec3.atBottomCenterOf(x.onde()), rinha)).thenComparingDouble(x -> x.onde().distSqr(eu.blockPosition())))
				.orElseGet(() -> maisVazio(mundo, rinha, DA_RODA + 0.5, ATE_A_RODA - 5));
		if (l == null) {
			ficar(100);
			return;
		}
		assistindo = true;
		if (l.tipo().equals("banco"))
			sentarEm(mundo, l, 200);
		else
			ir(l.onde(), () -> {
				parou(l.onde());
				virar(giro(eu.position(), rinha));
				ficar(40);
			});
	}

	/** Num concurso de canto a roda é apertada: todo mundo em volta do caixote, menos na frente de quem julga. */
	private void irAoShow(ServerLevel mundo, Vec3 meio, double frente) {
		BlockPos melhor = null;
		double menor = Double.MAX_VALUE;
		for (int i = 0; i < 40; i++) {
			final double giro = frente + FORA_DA_FRENTE + sorte.nextDouble() * 2 * (Math.PI - FORA_DA_FRENTE), longe = DO_PALCO + sorte.nextInt(3) * 1.4;
			final BlockPos p = BlockPos.containing(meio.add(Math.cos(giro) * longe, 0.1, Math.sin(giro) * longe));
			final double anda = Vec3.atBottomCenterOf(p).distanceTo(eu.position()) + (longe - DO_PALCO) * 4;
			if (anda < menor && Povo.folga(eu, p) > 1.3 && livre(mundo, p)) {
				menor = anda;
				melhor = p;
			}
		}
		if (melhor == null) {
			ficar(100);
			return;
		}
		assistindo = true;
		final BlockPos la = melhor;
		ir(la, () -> {
			parou(la);
			virar(giro(eu.position(), meio));
			ficar(40);
		});
	}

	/** Já está na roda de um concurso de canto. */
	boolean ouvindo() {
		final LugarMemoria praca = casa.praca();
		return assistindo && praca != null && praca.show != null && parada();
	}

	@Override
	@Nullable Entity noPalco() {
		return ouvindo() ? casa.praca().show.canta() : null;
	}

	/** Quem anda em linha reta daqui até lá passa pelo meio da luta? */
	private static boolean cruza(Vec3 daqui, Vec3 la, Vec3 rinha) {
		final Vec3 andar = la.subtract(daqui).multiply(1, 0, 1), ateEla = rinha.subtract(daqui).multiply(1, 0, 1);
		final double quanto = andar.lengthSqr() < 1.0e-6 ? 0 : Mth.clamp(ateEla.dot(andar) / andar.lengthSqr(), 0, 1);
		return ateEla.distanceTo(andar.scale(quanto)) < DA_RODA - 1;
	}

	@Override
	boolean acabouODia(ServerLevel mundo, int hora) {
		final LugarMemoria praca = casa.praca();
		if (praca != null && praca.rinha != null && !assistindo && !voltando() && !nosFundos && praca.rinha.closerThan(eu.position(), PERTO))
			largar(); // começou uma Rinha: quem está na rua vem ver na hora
		return !saiDeCasa(mundo, casa, vaga, hora);
	}

	/** Na noite de lua cheia, duas de cada três pessoas saem de lanterna. */
	@Override
	boolean deLanterna(ServerLevel mundo) {
		return Math.floorMod(casa.semente(vaga) >>> 17, 3L) > 0 && LuaCheia.agora(mundo);
	}

	@Override
	String oi(ServerLevel mundo, int hora) {
		return ouvindo() ? null : assistindo ? "rinha" : Povo.chove(mundo, eu.blockPosition()) ? "chuva" : hora < 6000 || hora > 22000 ? "dia" : hora < Povo.SEIS_DA_TARDE ? "tarde" : "noite";
	}
}
