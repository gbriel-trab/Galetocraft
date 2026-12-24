package br.galetocraft.vila.passagem;

import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Estrada;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Quem vem vender na feira do sino: chega a pé com a barraca enrolada nas costas, arma no canto dele e fica até o entardecer. O
 * primeiro de cada feira passa antes pelo sino e o toca.
 */
final class Feirante extends Viagem {
	private enum Passo { SINO, POSTO, ENCOSTANDO }

	/** Depois disto sem chegar, ele aparece no canto dele quando ninguém está vendo; e depois do triplo desiste e vai embora. */
	private static final int DEMOROU = 700;
	/** Até onde o braço dele alcança o sino. */
	private static final double ALCANCE = 2.6;
	private static final int TENTA_A_CADA = 30;

	private final Feira feira;
	private final double passo = DadosDaPassagem.get().feira().passo();
	private Passo onde = Passo.POSTO;
	/** A barraca dele já estava de pé: é só ir para trás dela. */
	private boolean armada;
	private int passoDesde, tentouEm, tocouEm;
	private @Nullable TendaEntity tenda;

	private Feirante(ViajanteEntity eu, Parada parada) {
		super(eu, parada);
		this.feira = parada.feira;
	}

	// ---------------------------------------------------------------- pôr no mundo

	/** Vem andando de longe da vista. Devolve false se não achou de onde sair: a feira tenta outra vez dali a pouco. */
	static boolean chamar(Parada parada, boolean tocaOSino) {
		final Vec3 posto = Vec3.atBottomCenterOf(parada.canto.posto());
		final ViajanteEntity eu = Passagem.pessoa(parada, posto, 0);
		final Feirante f = new Feirante(eu, parada);
		final Path c = f.deLonge(posto);
		if (c == null)
			return false;
		f.onde = tocaOSino ? Passo.SINO : Passo.POSTO;
		eu.viagem = f;
		eu.trouxa(true);
		parada.pessoa = eu;
		parada.mundo.addFreshEntity(eu);
		if (!tocaOSino)
			eu.getNavigation().moveTo(c, Estrada.modificador(eu, f.passo));
		return true;
	}

	/** Um chão firme e escondido em volta da feira, de onde se chega ao canto dele. */
	private @Nullable Path deLonge(Vec3 posto) {
		final DadosDaPassagem d = DadosDaPassagem.get();
		for (int i = 0, caminhos = 0; i < 10 && caminhos < 2; i++) {
			final double lado = sorte.nextDouble() * Math.PI * 2, longe = 18 + sorte.nextDouble() * (d.longe() - 18);
			final int x = (int) Math.floor(posto.x + Math.cos(lado) * longe), z = (int) Math.floor(posto.z + Math.sin(lado) * longe);
			if (!mundo.isPositionEntityTicking(new BlockPos(x, (int) posto.y, z)))
				continue;
			final BlockPos p = Estrada.chao(mundo, x, z);
			final Vec3 pe = Vec3.atBottomCenterOf(p);
			if (!Canto.piso(mundo, p) || Estrada.avistado(mundo, pe.add(0, 1.6, 0), Passagem.VISTA) || mundo.getNearestPlayer(pe.x, pe.y, pe.z, 12, e -> !e.isSpectator()) != null)
				continue;
			caminhos++;
			Estrada.pousar(eu, pe, posto);
			final Path c = eu.getNavigation().createPath(parada.canto.posto(), 0);
			if (c != null && c.canReach()) // até o canto mesmo, e não até o lado de fora do muro
				return c;
		}
		return null;
	}

	/** Já está na feira: quem chega de longe a encontra armada. O primeiro ainda está junto do sino, para tocar quando alguém vier. */
	static void devolver(Parada parada, boolean noSino) {
		final Vec3 posto = Vec3.atBottomCenterOf(parada.canto.posto());
		final ViajanteEntity eu = Passagem.pessoa(parada, noSino ? Vec3.atBottomCenterOf(parada.feira.junto()) : posto, parada.giro);
		final Feirante f = new Feirante(eu, parada);
		eu.viagem = f;
		parada.pessoa = eu;
		parada.mundo.addFreshEntity(eu);
		f.tenda = TendaEntity.armar(parada.mundo, eu, parada.canto.chao(parada.mundo), parada.giro, true);
		f.armada = true;
		if (noSino)
			f.onde = Passo.SINO;
		else
			f.jaEsta();
	}

	@Override
	void jaEsta() {
		assumir();
		calar(40 + sorte.nextInt(400));
		mudar(Momento.VENDENDO);
	}

	private void assumir() {
		final Vec3 p = Vec3.atBottomCenterOf(parada.canto.posto());
		eu.setPos(p.x, eu.getY(), p.z);
		virar(parada.giro);
		eu.noPosto(true);
	}

	// ---------------------------------------------------------------- chegar

	private void passar(Passo novo) {
		onde = novo;
		passoDesde = eu.tickCount;
		eu.getNavigation().stop();
	}

	@Override
	boolean fica() {
		return feira.temSino();
	}

	/** Um começa a desmontar, e os outros vão atrás. */
	@Override
	int demora() {
		return 40 * feira.paradas.indexOf(parada);
	}

	/** Cada um tem a sua frase: ninguém fala igual ao vizinho. */
	@Override
	int qual() {
		return 1 + (int) Math.floorMod(parada.dia + feira.paradas.indexOf(parada), (long) FRASES);
	}

	@Override
	Component tchau() {
		return fica() ? super.tchau() : Textos.t("passagem.sem_sino." + qual());
	}

	@Override
	void chegar() {
		if (faz() % 20 == 0 && (acabou() || !fica())) { // a feira acabou antes de ele chegar
			if (tenda != null || !fica())
				eu.dizer(tchau());
			mudar(tenda == null ? Momento.PARTINDO : Momento.GUARDANDO);
			return;
		}
		switch (onde) {
			case SINO -> sino();
			case POSTO -> {
				if (eu.position().distanceTo(Vec3.atBottomCenterOf(parada.canto.posto())) < 1.6)
					passar(Passo.ENCOSTANDO);
				else
					andarAte(parada.canto.posto(), 0);
			}
			case ENCOSTANDO -> {
				if (encostar(eu, Vec3.atBottomCenterOf(parada.canto.posto()), passo) || eu.tickCount - passoDesde > 80)
					mudar(Momento.ARMANDO);
			}
		}
		if (onde == Passo.SINO || momento() != Momento.CHEGANDO || !demorou(1))
			return;
		final Vec3 p = Vec3.atBottomCenterOf(parada.canto.posto());
		if (!Estrada.avistado(mundo, eu.getEyePosition(), Passagem.VISTA) && !Estrada.avistado(mundo, p.add(0, 1.4, 0), Passagem.VISTA)) {
			eu.snapTo(p.x, p.y, p.z, parada.giro, 0);
			mudar(Momento.ARMANDO);
		} else if (demorou(3))
			mudar(Momento.PARTINDO);
	}

	private boolean demorou(int vezes) {
		return eu.tickCount - passoDesde > DEMOROU * vezes;
	}

	/** Continua andando até ali; se o caminho acabou no meio, procura outro. */
	private void andarAte(BlockPos ate, int folga) {
		if (!eu.getNavigation().isDone() || eu.tickCount < tentouEm)
			return;
		tentouEm = eu.tickCount + TENTA_A_CADA;
		eu.getNavigation().moveTo(eu.getNavigation().createPath(ate, folga), Estrada.modificador(eu, passo));
	}

	/** Vai até o sino, espera alguém chegar perto o bastante para ouvir, toca e vai para a barraca. Se ele está numa torre, puxa a corda do pé dela. */
	private void sino() {
		final Vec3 meio = Vec3.atCenterOf(feira.sino);
		final boolean junto = eu.getEyePosition().distanceTo(meio) < ALCANCE || eu.position().distanceTo(Vec3.atBottomCenterOf(feira.junto())) < 0.8;
		if (tocouEm > 0) {
			if (eu.tickCount - tocouEm > 50)
				passar(Passo.POSTO);
			return;
		}
		if (feira.tocou() || !fica()) {
			passar(Passo.POSTO);
			return;
		}
		if (!junto && !demorou(1)) {
			andarAte(feira.junto(), 0);
			return;
		}
		eu.getNavigation().stop();
		eu.getLookControl().setLookAt(meio.x, meio.y, meio.z, 30, 40);
		if (!feira.ouvida() || eu.tickCount - passoDesde < 12)
			return;
		eu.swing(InteractionHand.MAIN_HAND);
		feira.tocar();
		eu.dizer(uma("passagem.cheguei."));
		calar(300);
		tocouEm = eu.tickCount;
	}

	// ---------------------------------------------------------------- armar e guardar

	@Override
	void armar() {
		final int t = faz();
		if (armada) { // a barraca já o esperava
			assumir();
			mudar(Momento.VENDENDO);
			return;
		}
		if (t < 4) {
			virar(parada.giro);
			return;
		}
		if (tenda == null) {
			assumir();
			eu.trouxa(false);
			eu.trabalhar(true);
			tenda = TendaEntity.armar(mundo, eu, parada.canto.chao(mundo), parada.giro, false);
		} else if (t > TendaEntity.ARMA + 10) {
			eu.trabalhar(false);
			calar(60 + sorte.nextInt(500)); // cada um apregoa na sua vez
			mudar(Momento.VENDENDO);
		}
	}

	@Override
	void enquantoVende(@Nullable ServerPlayer perto) {
		final Vec3 posto = Vec3.atBottomCenterOf(parada.canto.posto());
		if (faz() % 20 == 7 && eu.position().subtract(posto).horizontalDistance() > 0.4)
			encostar(eu, posto, passo);
	}

	@Override
	void guardar() {
		final int t = faz();
		if (t == 30) {
			eu.trabalhar(true);
			tenda.guardar();
		} else if (t > 30 + TendaEntity.GUARDA) {
			tenda.discard();
			tenda = null;
			eu.trabalhar(false);
			eu.noPosto(false);
			eu.trouxa(true);
			mudar(Momento.PARTINDO);
		}
	}

	@Override
	void seguir(Player perto, int faz) {
		if (!eu.getNavigation().isDone())
			return;
		final Path c = Estrada.paraLonge(eu, perto, faz);
		if (c != null)
			eu.getNavigation().moveTo(c, Estrada.modificador(eu, passo));
	}

	@Override
	void recolher() {
		if (tenda != null)
			Passagem.sobra(tenda);
	}
}
