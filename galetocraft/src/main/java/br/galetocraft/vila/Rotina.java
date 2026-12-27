package br.galetocraft.vila;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.texto.Textos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O dia de uma pessoa da vila: ir devagar de um lugar a outro, sentar, prosear, entrar em casa e cumprimentar quem passa. O que ela
 * resolve fazer é de {@link Vendedor} e {@link Morador}. Só existe no servidor.
 */
abstract class Rotina {
	private enum Passo {
		PARADO, ANDANDO,
		/** Indo sem caminho, de um ponto a outro bem perto: sentando, levantando ou passando por uma porta. */
		PUXANDO, SENTADO,
		/** De pega-pega com o galeto dela, numa roda. */
		CORRENDO
	}

	/** Blocos por segundo: gente passeando, e criança correndo. */
	private static final double DEVAGAR = 2.1, CORRENDO = 3.3;
	/** Desiste de um caminho que não acaba, e de uma casa que não se alcança. */
	private static final int CAMINHO = 1200, CASA = 1800;
	private static final int ACENO = 40, OI = 70;
	/** Até aqui ninguém surge nem some na frente de quem joga. */
	static final double VISTA = 48;
	/** De prosa ou na banca, as duas pessoas ficam a menos disto uma da outra. */
	private static final double JUNTAS = 3.2;
	/** Quanto dura uma fala com a mão. */
	private static final int GESTO = 50;
	/** Quanto dura uma fala escrita: uma só começa quando o balão da outra já sumiu. */
	static final int FALA = 106;

	final PovoEntity eu;
	final LugarMemoria casa;
	final int vaga;
	final RandomSource sorte;

	private Passo passo = Passo.PARADO;
	private long desde, ate;
	/** destino: a célula para onde anda. lugar: o que é dela agora, o ponto em que vai ficar ou o assento, e ninguém mais escolhe. */
	private @Nullable BlockPos destino, lugar;
	private @Nullable Runnable aoChegar;
	/** Caminhos seguidos que não a tiraram do lugar, e de onde saiu o último. noAr: há quantos ticks seguidos ela está sem chão. */
	private int falhas, ajeita, noAr;
	/** A tantos blocos do destino ela já chegou, e o resto faz sem caminho (0 = tem de chegar a ele). */
	private int folga;
	private @Nullable Vec3 saida;
	/** O caminho que ela segue já dá a volta na luta que há no largo. */
	private boolean porFora;
	private boolean voltando;
	private long voltandoDesde;
	private List<Povo.Porta> portas = List.of();

	private Vec3 de = Vec3.ZERO, para = Vec3.ZERO;
	private int dura;
	private Povo.@Nullable Porta porta;

	private @Nullable ServerPlayer conversa;
	private long conversaAte, proximoOi, aceno;
	/** olhado: para quem ela olha agora. distracao: quem ela vê passar quando está à toa, trocado de tempos em tempos. */
	private @Nullable Entity olhado, distracao;
	private long proximaDistracao;

	/** Com quem ela está, de prosa ou na banca. Quem chegou por último é quem puxa a conversa e marca a vez das duas. */
	private @Nullable Rotina par;
	private boolean puxa, minhaVez;
	private long proximaFala;
	/** A prosa que a outra ainda vai responder. */
	private @Nullable String prosa;
	/** Está sendo posta no lugar em vez de andar até ele: quem chega de longe já encontra a rua com gente. */
	private boolean aparecendo;

	/** O galeto que mora com ela (null = ela não tem). */
	final @Nullable Compadre compadre;
	private Vec3 roda = Vec3.ZERO, antes = Vec3.ZERO;
	private double raio;

	Rotina(PovoEntity eu, LugarMemoria casa, int vaga) {
		this.eu = eu;
		this.casa = casa;
		this.vaga = vaga;
		this.sorte = eu.getRandom();
		this.proximoOi = eu.level().getGameTime() + 60 + sorte.nextInt(200);
		pisarComoGente(eu);
		this.compadre = Compadre.de(this);
	}

	/**
	 * Por onde a gente das vilas não anda: água, fogo, porta e alçapão (a folha encostada na parede não conta: {@link PassoDeGente}). Na beira
	 * da água só passa se a volta for comprida: há casa em cima do rio, e horta com rego.
	 */
	static void pisarComoGente(PovoEntity eu) {
		eu.getNavigation().setRequiredPathLength(56);
		for (PathType t : new PathType[] { PathType.WATER, PathType.DANGER_FIRE, PathType.DAMAGE_FIRE, PathType.LAVA, PathType.DOOR_WOOD_CLOSED, PathType.DOOR_OPEN, PathType.FENCE,
				PathType.TRAPDOOR, PathType.DANGER_TRAPDOOR })
			eu.setPathfindingMalus(t, -1);
		eu.setPathfindingMalus(PathType.WATER_BORDER, 2);
	}

	/** A pessoa está à toa e a pausa acabou: o que ela faz agora? */
	abstract void decidir(ServerLevel mundo, int hora);

	/** Já é hora de voltar para casa? */
	abstract boolean acabouODia(ServerLevel mundo, int hora);

	/** Os cumprimentos desta hora ("dia", "tarde", "noite", "chuva", "rinha"), ou null se ela só acena. */
	abstract @Nullable String oi(ServerLevel mundo, int hora);

	/** Está com outra coisa, que não é o dia dela (uma Rinha)? A rotina espera. Perguntado a cada tick. */
	boolean ocupada(ServerLevel mundo, long agora) {
		return false;
	}

	/** O meio da Rinha que acontece agora no largo dela, ou null. */
	@Nullable Vec3 luta() {
		final LugarMemoria praca = casa.praca();
		return praca == null ? null : praca.rinha;
	}

	/** O concurso de canto que acontece agora no largo dela, ou null. */
	LugarMemoria.@Nullable Show show() {
		final LugarMemoria praca = casa.praca();
		return praca == null ? null : praca.show;
	}

	/** Quem canta agora no concurso a que ela assiste, ou null. */
	@Nullable Entity noPalco() {
		return null;
	}

	/** O ponto ou o assento em que ela está, ou para onde vai. */
	@Nullable BlockPos lugar() {
		return lugar;
	}

	boolean parada() {
		return passo == Passo.PARADO || passo == Passo.SENTADO;
	}

	boolean voltando() {
		return voltando;
	}

	/** Fora de casa, e não no meio de uma porta. */
	boolean naRua() {
		return passo != Passo.PUXANDO;
	}

	boolean crianca() {
		return Povos.crianca(eu.cara());
	}

	/** Parada e sem companhia: dá para ir falar com ela. */
	boolean sozinha() {
		return par == null && parada() && !voltando;
	}

	/** Quem já está ao lado dela, de prosa ou na banca; null = ninguém. */
	@Nullable PovoEntity companhia() {
		return par != null && parada() && par.parada() && par.eu.closerThan(eu, JUNTAS) ? par.eu : null;
	}

	/** Quantos caminhos seguidos não a tiraram do lugar. */
	int falhas() {
		return falhas;
	}

	@Override
	public String toString() {
		return getClass().getSimpleName() + " " + passo + (voltando ? " para casa" : "") + (destino == null ? "" : " " + destino.toShortString()) + (falhas > 0 ? " falhas " + falhas : "");
	}

	// ---------------------------------------------------------------- a cada tick

	final void tick(ServerLevel mundo) {
		final long agora = mundo.getGameTime();
		if (casa.isRemoved() || casa.pessoa(vaga) != eu) { // o bloco que a chamou acabou, ou já chamou outra
			eu.discard();
			return;
		}
		if (ocupada(mundo, agora))
			return;
		if (!voltando && passo != Passo.PUXANDO && (agora + eu.getId()) % 20 == 0 && acabouODia(mundo, Povo.hora(mundo)))
			voltarParaCasa(mundo);
		switch (passo) {
			case PARADO, SENTADO -> {
				if (agora >= ate && agora >= conversaAte)
					seguir(mundo);
			}
			case ANDANDO -> andar(mundo, agora);
			case PUXANDO -> deslizar(mundo, agora);
			case CORRENDO -> correr(agora);
		}
		if (eu.isRemoved())
			return;
		if ((agora + eu.getId()) % 20 == 0)
			eu.deLanterna(deLanterna(mundo));
		olhar(mundo, agora);
		if (compadre != null)
			compadre.tick(mundo);
	}

	/** Sai com uma lanterna na mão esta noite? */
	boolean deLanterna(ServerLevel mundo) {
		return false;
	}

	/** Põe esta pessoa onde ela estaria a esta hora. */
	void aparecer(ServerLevel mundo) {
		aparecendo = true;
		decidir(mundo, Povo.hora(mundo));
		aparecendo = false;
	}

	/** Está sendo posta no lugar em que já estaria, sem andar até lá? */
	final boolean aparecendo() {
		return aparecendo;
	}

	private void seguir(ServerLevel mundo) {
		if (passo == Passo.SENTADO)
			levantar(() -> decidir(mundo, Povo.hora(mundo)));
		else if (voltando)
			tentarPorta(mundo);
		else
			decidir(mundo, Povo.hora(mundo));
	}

	// ---------------------------------------------------------------- andar

	/** Fica onde está por este tempo. */
	void ficar(int ticks) {
		passo = Passo.PARADO;
		ate = eu.level().getGameTime() + ticks;
	}

	/** Não sai de onde está antes disto. */
	void esperar(int ticks) {
		ate = Math.max(ate, eu.level().getGameTime() + ticks);
	}

	/** Já está neste lugar: é dela enquanto não for para outro. */
	void parou(BlockPos onde) {
		destino = lugar = onde;
	}

	/** Acaba a pausa ou o passeio: ela decide de novo já. */
	void largar() {
		ate = 0;
		if (passo == Passo.ANDANDO && !voltando) {
			eu.getNavigation().stop();
			separar();
			passo = Passo.PARADO;
		}
	}

	/** Vai até este lugar. Quem está sentado levanta antes: de dentro do assento não sai caminho nenhum. */
	void ir(BlockPos onde, Runnable aoChegar) {
		if (passo == Passo.SENTADO) {
			levantar(() -> ir(onde, aoChegar));
			return;
		}
		separar();
		this.destino = this.lugar = onde;
		if (aparecendo) {
			final Vec3 p = meio(onde);
			eu.snapTo(p.x, p.y + tapete(onde), p.z, 0, 0);
			virar(sorte.nextFloat() * 360);
			aoChegar.run();
			return;
		}
		this.aoChegar = aoChegar;
		this.falhas = this.ajeita = this.noAr = this.folga = 0;
		this.saida = null;
		this.passo = Passo.ANDANDO;
		this.desde = eu.level().getGameTime();
		eu.getNavigation().stop();
	}

	/** Vai até o lado deste lugar, ou até ele, se der: atrás de um balcão pode haver a folha de uma janela na altura do rosto, e ali não passa caminho. */
	void irAoLado(BlockPos onde, Runnable aoChegar) {
		ir(onde, aoChegar);
		folga = 1;
	}

	private static Vec3 meio(BlockPos p) {
		return Vec3.atBottomCenterOf(p);
	}

	/** O que há de tapete ou de esteira neste lugar: é em cima disso que ela aparece, e não com os pés dentro. */
	private double tapete(BlockPos onde) {
		final double alto = eu.level().getBlockFloorHeight(onde);
		return alto > 0 && alto < 0.6 ? alto : 0;
	}

	private void andar(ServerLevel mundo, long agora) {
		if (agora < conversaAte) {
			eu.getNavigation().stop();
			saida = null;
			return;
		}
		final Vec3 falta = meio(destino).subtract(eu.position());
		if (falta.horizontalDistance() < 0.7 && Math.abs(falta.y) < 1.2) {
			eu.getNavigation().stop();
			if (falta.horizontalDistance() > 0.2 && ajeita++ < 12) { // vai até o meio do lugar: assim dois vizinhos nunca ficam um dentro do outro
				eu.getMoveControl().setWantedPosition(destino.getX() + 0.5, eu.getY(), destino.getZ() + 0.5, modificador());
				return;
			}
			chegou(agora);
			return;
		}
		final boolean luta = luta() != null;
		if (luta && !porFora) { // começou agora: o caminho de antes pode passar pelo meio da roda
			eu.getNavigation().stop();
			saida = null;
		}
		porFora = luta;
		noAr = eu.onGround() || eu.isInWater() ? 0 : noAr + 1; // no ar não há caminho: quem passa pela porta ou pula um degrau espera pousar
		if ((noAr == 0 || noAr > 40) && eu.getNavigation().isDone() && Povo.podeProcurarCaminho(mundo)) {
			if (eu.blockPosition().distManhattan(destino) <= folga) {
				chegou(agora);
				return;
			}
			falhas = saida != null && eu.position().closerThan(saida, 1.5) ? falhas + 1 : 0;
			saida = eu.position();
			final Path caminho = falhas < 4 && agora - desde < CAMINHO ? eu.getNavigation().createPath(destino, 0) : null;
			if (caminho == null || !serve(caminho) || !eu.getNavigation().moveTo(caminho, modificador()))
				naoDeu(mundo);
		}
	}

	private void chegou(long agora) {
		passo = Passo.PARADO;
		ate = agora;
		aoChegar.run();
	}

	/** Chega lá, ou bem mais perto de lá: o Minecraft só procura até 56 passos, e quem está longe de casa volta por partes. */
	private boolean serve(Path caminho) {
		return caminho.canReach() || caminho.getDistToTarget() <= folga || caminho.getDistToTarget() < eu.blockPosition().distManhattan(destino) - 8;
	}

	/** Não há caminho: tenta outra coisa. */
	private void naoDeu(ServerLevel mundo) {
		eu.getNavigation().stop();
		separar();
		if (voltando) {
			portas = portas.isEmpty() ? portas : portas.subList(1, portas.size());
			ficar(10);
		} else {
			final BlockPos aqui = eu.blockPosition();
			// quem fica pelo meio do caminho não para dentro de outra pessoa: dá um passo para o lado
			final BlockPos aoLado = !Povo.ocupado(eu, aqui) || destino.distManhattan(aqui) <= 1 ? null
					: Direction.Plane.HORIZONTAL.stream().map(aqui::relative).filter(p -> livre(mundo, p) && !Povo.ocupado(eu, p)).findFirst().orElse(null);
			if (aoLado != null) {
				ir(aoLado, () -> ficar(60 + sorte.nextInt(60)));
				return;
			}
			destino = lugar = aqui;
			ficar(60 + sorte.nextInt(60));
		}
	}

	private double modificador() {
		return Math.sqrt((passo == Passo.CORRENDO ? CORRENDO : DEVAGAR) / GaloEntity.K_VELOCIDADE) / eu.getAttributeValue(Attributes.MOVEMENT_SPEED);
	}

	/** De pega-pega em volta deste ponto, por este tempo: ela já está na roda, e o galeto dela corre na frente. */
	void correrNaRoda(BlockPos meio, double raio, int ticks) {
		passo = Passo.CORRENDO;
		roda = meio(meio);
		this.raio = raio;
		antes = eu.position().add(9, 0, 0);
		desde = eu.level().getGameTime();
		ate = desde + ticks;
		lugar = null;
	}

	private void correr(long agora) {
		final boolean presa = (agora - desde) % 20 == 0 && eu.position().closerThan(antes, 0.8); // alguém pôs um bloco no meio da roda
		if ((agora - desde) % 20 == 0)
			antes = eu.position();
		if (agora < ate && !presa) {
			final double aqui = Math.atan2(eu.getZ() - roda.z, eu.getX() - roda.x);
			final Vec3 la = naRoda(aqui + 1.3 / raio);
			eu.getMoveControl().setWantedPosition(la.x, la.y, la.z, modificador());
			compadre.correrPara(naRoda(aqui + 3.6 / raio));
			return;
		}
		eu.getMoveControl().setWait();
		compadre.cansou();
		parou(eu.blockPosition());
		ficar(100);
		acenar(60);
	}

	private Vec3 naRoda(double angulo) {
		return roda.add(Math.cos(angulo) * raio, 0, Math.sin(angulo) * raio);
	}

	// ---------------------------------------------------------------- onde não há caminho: assento e porta

	private void puxar(Vec3 ate, float giro, int ticks, Runnable depois) {
		if (aparecendo) {
			eu.setPos(ate);
			virar(giro);
			depois.run();
			return;
		}
		passo = Passo.PUXANDO;
		de = eu.position();
		para = ate;
		dura = ticks;
		desde = eu.level().getGameTime();
		aoChegar = depois;
		eu.getNavigation().stop();
		eu.setNoGravity(true);
		eu.setDeltaMovement(Vec3.ZERO);
		virar(giro);
	}

	private void deslizar(ServerLevel mundo, long agora) {
		final double t = Math.min(1, (agora - desde) / (double) dura);
		final Vec3 p = de.lerp(para, t);
		eu.setPos(p.x, p.y, p.z);
		eu.setDeltaMovement(Vec3.ZERO);
		if (t < 1)
			return;
		eu.setNoGravity(false);
		passo = Passo.PARADO;
		ate = agora;
		aoChegar.run();
	}

	void virar(float giro) {
		eu.setYRot(giro);
		eu.setYBodyRot(giro);
		eu.setYHeadRot(giro);
	}

	static float giro(Vec3 de, Vec3 ate) {
		return (float) Math.toDegrees(Math.atan2(ate.z - de.z, ate.x - de.x)) - 90;
	}

	/** Encosta neste ponto, já perto dele, e fica virada para o lado dito. */
	void encostar(BlockPos onde, float giro, Runnable depois) {
		final Vec3 p = meio(onde);
		puxar(p, giro, (int) Math.max(2, p.distanceTo(eu.position()) * 9), depois);
	}

	/** Vai até um assento e senta por este tempo, olhando para onde o banco olha. */
	void sentarEm(ServerLevel mundo, Marca.Lugar banco, int ticks) {
		final BlockPos pe = aoLado(mundo, banco);
		if (pe == null) {
			ficar(40);
			return;
		}
		ir(pe, () -> puxar(assento(banco), banco.lado().toYRot(), 8, () -> sentar(banco, ticks)));
		lugar = banco.onde();
	}

	/** Já está no assento. */
	void sentar(Marca.Lugar banco, int ticks) {
		destino = lugar = banco.onde();
		eu.setNoGravity(true);
		virar(banco.lado().toYRot());
		eu.sentar(true);
		passo = Passo.SENTADO;
		ate = eu.level().getGameTime() + ticks;
	}

	/** O corpo fica um pouco à frente do meio do bloco: atrás é o encosto. */
	static Vec3 assento(Marca.Lugar banco) {
		return meio(banco.onde()).relative(banco.lado(), 0.16);
	}

	/** De onde se senta num banco: da frente, se dá; senão, de um dos lados. */
	private @Nullable BlockPos aoLado(ServerLevel mundo, Marca.Lugar banco) {
		for (Direction d : new Direction[] { banco.lado(), banco.lado().getClockWise(), banco.lado().getCounterClockWise(), banco.lado().getOpposite() })
			for (int dy = 0; dy >= -1; dy--) {
				final BlockPos p = banco.onde().relative(d).above(dy);
				if (livre(mundo, p))
					return p;
			}
		return null;
	}

	/** Cabe uma pessoa de pé aqui, com chão embaixo? */
	static boolean livre(ServerLevel mundo, BlockPos p) {
		return Povo.acordado(mundo, p) && mundo.getBlockState(p).getCollisionShape(mundo, p).max(Direction.Axis.Y) < 0.2 && mundo.getFluidState(p).isEmpty()
				&& mundo.getBlockState(p.above()).getCollisionShape(mundo, p.above()).isEmpty() && mundo.getBlockState(p.below()).getCollisionShape(mundo, p.below()).max(Direction.Axis.Y) >= 0.5;
	}

	private void levantar(Runnable depois) {
		BlockPos p = null;
		if (eu.level() instanceof ServerLevel mundo)
			for (Marca.Lugar l : bancos(mundo))
				if (l.onde().equals(destino))
					p = aoLado(mundo, l);
		eu.sentar(false);
		if (p == null) {
			eu.setNoGravity(false);
			ficar(1);
			depois.run();
		} else
			puxar(meio(p), giro(eu.position(), meio(p)), 8, depois);
	}

	/** Os bancos que ela conhece: os de casa e os da praça. */
	List<Marca.Lugar> bancos(ServerLevel mundo) {
		final LugarMemoria praca = casa.praca();
		return praca == null || praca == casa ? casa.lugares("banco").toList()
				: Stream.concat(casa.lugares("banco"), praca.lugares("banco")).toList();
	}

	// ---------------------------------------------------------------- entrar e sair de casa

	void voltarParaCasa(ServerLevel mundo) {
		separar();
		voltando = true;
		voltandoDesde = mundo.getGameTime();
		portas = portas(mundo);
		if (passo == Passo.SENTADO)
			levantar(() -> tentarPorta(mundo));
		else
			tentarPorta(mundo);
	}

	/** As portas por onde ela pode entrar, a melhor primeiro. */
	List<Povo.Porta> portas(ServerLevel mundo) {
		return Povo.portas(mundo, casa, vaga);
	}

	private void tentarPorta(ServerLevel mundo) {
		if (portas.isEmpty() || mundo.getGameTime() - voltandoDesde > CASA) {
			sumirSemPorta(mundo);
			return;
		}
		final Povo.Porta p = portas.getFirst();
		ir(p.fora(), () -> entrar(mundo, p));
	}

	/** Sem porta que sirva, ela espera ninguém estar olhando. */
	private void sumirSemPorta(ServerLevel mundo) {
		if (!alguemVe(mundo) || mundo.getGameTime() - voltandoDesde > 3 * CASA)
			eu.discard();
		else {
			portas = portas(mundo);
			ficar(200);
		}
	}

	/** O rosto dela, ou o corpo que sobra de trás de um vaso ou de um vidro. */
	boolean alguemVe(ServerLevel mundo) {
		return mundo.players().stream().anyMatch(p -> !p.isSpectator() && p.distanceToSqr(eu) < VISTA * VISTA
				&& (p.hasLineOfSight(eu) || p.hasLineOfSight(eu, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, eu.getY(0.4))));
	}

	private void entrar(ServerLevel mundo, Povo.Porta p) {
		porta = p;
		destino = lugar = p.batente();
		folha(mundo, p, true);
		puxar(dentro(p), p.dentro().toYRot(), 16, () -> esperarNaPorta(mundo, p));
	}

	/** Com a porta aberta e um passo mais para dentro, até o galeto dela entrar também. */
	private void esperarNaPorta(ServerLevel mundo, Povo.Porta p) {
		if (compadre != null && compadre.entrando(mundo, p)) {
			puxar(fundo(mundo, p), p.dentro().toYRot(), 8, () -> esperarNaPorta(mundo, p));
			return;
		}
		folha(mundo, p, false);
		eu.discard();
	}

	/** Começa o dia do lado de dentro da porta e sai por ela. */
	void sair(ServerLevel mundo, Povo.Porta p, Runnable depois) {
		porta = p;
		destino = lugar = p.fora();
		folha(mundo, p, true);
		final float giro = p.dentro().getOpposite().toYRot();
		final Runnable sair = () -> puxar(meio(p.fora()), giro, 16, () -> {
			folha(mundo, p, false);
			depois.run();
		});
		if (compadre != null && compadre.sair(mundo, p)) { // ele sai na frente
			eu.setPos(fundo(mundo, p));
			puxar(dentro(p), giro, Compadre.NA_PORTA, sair);
		} else
			sair.run();
	}

	/** Um passo para dentro de casa, se o móvel deixa: dali ela espera o galeto dela passar pela porta. */
	private static Vec3 fundo(ServerLevel mundo, Povo.Porta p) {
		final BlockPos perto = p.batente().relative(p.dentro()), longe = perto.relative(p.dentro());
		return livre(mundo, perto) ? meio(livre(mundo, longe) ? longe : perto) : dentro(p);
	}

	/** O ponto do lado de dentro de uma porta de onde alguém sai. */
	static Vec3 dentro(Povo.Porta p) {
		return meio(p.batente()).lerp(meio(p.batente().relative(p.dentro())), 0.6);
	}

	private static void folha(ServerLevel mundo, Povo.Porta p, boolean aberta) {
		final BlockState b = mundo.getBlockState(p.batente());
		if (b.getBlock() instanceof DoorBlock d)
			d.setOpen(null, mundo, b, p.batente(), aberta);
	}

	/** Larga o que fazia, sentada ou no meio de uma porta, e fica de pé onde estiver: outra parte do jogo vai cuidar dela. */
	void soltar() {
		fechar();
		separar();
		eu.sentar(false);
		eu.setNoGravity(false);
		eu.getNavigation().stop();
		parou(eu.blockPosition());
		ficar(0);
	}

	/** Ela some no meio de uma porta (todos foram embora): a porta não fica aberta, e o galeto dela vai junto. */
	void fechar() {
		if (compadre != null)
			compadre.sumir(false);
		if (porta != null && passo == Passo.PUXANDO && eu.level() instanceof ServerLevel mundo && mundo.isLoaded(porta.batente()))
			folha(mundo, porta, false);
	}

	// ---------------------------------------------------------------- de prosa

	/** Vai até o lado desta pessoa, que espera por ela, e fica com ela por este tempo. */
	void irFalar(Rotina com, BlockPos onde, int ticks) {
		ir(onde, () -> {
			parou(onde);
			ficar(ticks);
			if (par == com) { // ela não cansou de esperar
				com.esperar(ticks);
				com.acenar(ACENO);
			}
		});
		com.separar();
		com.par = this;
		par = com;
		puxa = true;
		com.puxa = false;
		com.esperar(aparecendo ? ticks : 100 + (int) (onde.distManhattan(eu.blockPosition()) / DEVAGAR * 20));
	}

	void separar() {
		if (par == null)
			return;
		final Rotina outra = par;
		par = null;
		prosa = outra.prosa = null;
		eu.gesticular(false);
		if (outra.par == this)
			outra.separar();
	}

	/** Uma fala de cada vez, com a mão. Quando alguém passa perto, às vezes dá para ouvir o que é, e a outra responde. */
	private void prosear(ServerLevel mundo, long agora, @Nullable ServerPlayer perto) {
		if (!puxa || agora < proximaFala)
			return;
		minhaVez = !minhaVez;
		if (prosa != null) {
			par.eu.dizer(Textos.t(prosa + ".b"));
			prosa = null;
			proximaFala = agora + FALA;
		} else if (perto != null && par instanceof Morador && sorte.nextInt(3) == 0 && Povo.podeOuvir(perto.getUUID(), agora, 2 * FALA)) {
			minhaVez = true;
			final Component galeto = sorte.nextInt(3) == 0 ? deQuemSeFala(mundo) : null;
			prosa = galeto != null ? DadosDaVila.prosaDeGaleto(sorte) : DadosDaVila.prosa(eu.estilo(), sorte);
			eu.dizer(galeto != null ? Textos.t(prosa + ".a", galeto) : Textos.t(prosa + ".a"));
			proximaFala = agora + FALA;
		} else
			proximaFala = agora + GESTO + sorte.nextInt(GESTO);
		eu.gesticular(minhaVez);
		par.eu.gesticular(!minhaVez);
	}

	/** Um galeto que as duas conhecem: "o Teimoso", que mora no poleiro da vila ou com uma delas. */
	private @Nullable Component deQuemSeFala(ServerLevel mundo) {
		final List<Component> l = new ArrayList<>(GaletosDaVila.nomes(mundo, casa.vila()));
		for (Rotina r : List.of(this, par))
			if (r.compadre != null)
				l.add(r.compadre.comArtigo());
		return l.isEmpty() ? null : l.get(sorte.nextInt(l.size()));
	}

	// ---------------------------------------------------------------- olhar, acenar e falar

	/** Fala com esta pessoa: para, olha e escuta. Depois disso não faz sentido dizer oi tão cedo. */
	void conversar(ServerPlayer p) {
		final long agora = eu.level().getGameTime();
		conversa = p;
		conversaAte = agora + 100;
		proximoOi = Math.max(proximoOi, agora + DadosDaVila.OI_DE_NOVO);
	}

	void acenar(int ticks) {
		aceno = eu.level().getGameTime() + ticks;
		eu.acenar(true);
	}

	private void olhar(ServerLevel mundo, long agora) {
		if (aceno > 0 && agora >= aceno) {
			aceno = 0;
			eu.acenar(false);
		}
		if (passo == Passo.PUXANDO)
			return;
		if (conversa != null && (agora >= conversaAte || conversa.isRemoved() || conversa.level() != mundo || conversa.distanceToSqr(eu) > 144))
			conversa = null;
		if (par != null && (par.eu.isRemoved() || par.par != this))
			separar();
		if ((agora + eu.getId()) % 5 == 0)
			reparar(mundo, agora);
		final Entity noPalco = noPalco(), quem = noPalco != null ? noPalco : conversa != null ? conversa : olhado;
		if (quem != null && !quem.isRemoved())
			eu.getLookControl().setLookAt(quem, 30, 30);
	}

	/** Quem está por perto: a companhia dela, ou alguém que passa e ainda não ganhou um bom-dia. */
	void reparar(ServerLevel mundo, long agora) {
		final ServerPlayer p = perto(mundo);
		olhado = !parada() ? null : par != null && par.eu.closerThan(eu, 2 * JUNTAS) ? par.eu : p != null ? p : distracao(agora);
		if (companhia() != null)
			prosear(mundo, agora, p);
		if (p == null || conversa != null || prosa != null || agora < proximoOi || voltando)
			return;
		final String quando = companhia() != null ? null : oi(mundo, Povo.hora(mundo)); // nulo: só acena, como quem vende e quem está de prosa
		if (!Povo.podeCumprimentar(p.getUUID(), agora, quando != null))
			return;
		proximoOi = agora + DadosDaVila.OI_DE_NOVO + sorte.nextInt(DadosDaVila.OI_DE_NOVO / 2);
		conversa = p;
		conversaAte = agora + OI;
		acenar(ACENO);
		if (quando != null)
			eu.dizer(DadosDaVila.oi(eu.povo(), quando, sorte));
	}

	/** Sozinha e parada, ela olha quem passa na frente dela, e às vezes para o nada. */
	private @Nullable Entity distracao(long agora) {
		if (agora >= proximaDistracao) {
			proximaDistracao = agora + 60 + sorte.nextInt(140);
			final List<PovoEntity> l = Povo.outras(eu).filter(o -> o.closerThan(eu, 12) && Math.abs(Mth.wrapDegrees(giro(eu.position(), o.position()) - eu.yBodyRot)) < 75).toList();
			distracao = l.isEmpty() || sorte.nextInt(3) == 0 ? null : l.get(sorte.nextInt(l.size()));
		}
		return distracao;
	}

	private @Nullable ServerPlayer perto(ServerLevel mundo) {
		ServerPlayer melhor = null;
		for (ServerPlayer p : mundo.players())
			if (!p.isSpectator() && p.isAlive() && !p.isInvisible() && p.distanceToSqr(eu) < Mth.square(DadosDaVila.OI) && (melhor == null || p.distanceToSqr(eu) < melhor.distanceToSqr(eu))
					&& eu.hasLineOfSight(p))
				melhor = p;
		return melhor;
	}
}
