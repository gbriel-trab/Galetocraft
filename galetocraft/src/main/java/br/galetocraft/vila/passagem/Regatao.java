package br.galetocraft.vila.passagem;

import java.util.List;
import java.util.UUID;

import br.galetocraft.vila.Estrada;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O regatão: chega remando por rio, lago ou mar, encosta a canoa de lado na água mais perto do jogador e vende dali mesmo. A
 * canoa é desenhada com ele e o caminho é só pela superfície ({@link Aguas}).
 */
final class Regatao extends Viagem {
	/** Graus que a canoa vira por tick, andando e parada. */
	private static final float VIRA = 2.6f, VIRA_PARADA = 2.2f;
	/** De onde ele grita pela primeira vez, e de quantos em quantos ticks repete enquanto vem. */
	private static final double GRITA = 36;
	private static final int REPETE = 170;
	private static final int MAXIMO_CHEGANDO = 2400;
	/** A mais que isto de quem o esperava, ele rema outro trecho atrás dele; e quantas vezes, no máximo. */
	private static final double MUDOU_DE_LUGAR = 14;
	private static final int TRECHOS = 2;
	/** Indo embora, por quantos ticks ele só aceita uma curva do rio que ninguém vê. */
	private static final int PROCURA_ESCONDERIJO = 100;

	private final double passo = DadosDaPassagem.get().regatao().passo() / 20;
	private List<Vec3> caminho = List.of();
	private int ponto, gritou, trechos;
	private double velocidade;
	private @Nullable UUID jogador;

	private Regatao(ViajanteEntity eu, Parada parada) {
		super(eu, parada);
	}

	// ---------------------------------------------------------------- pôr no mundo

	/** Põe o regatão na água, longe da vista, a caminho deste jogador. Devolve false se não há água que sirva. */
	static boolean chamar(Parada parada, ServerPlayer p) {
		final DadosDaPassagem d = DadosDaPassagem.get();
		final Vec3 rumo = Estrada.rumo(p);
		if (rumo == null)
			return false;
		final boolean viaja = rumo.lengthSqr() > 0;
		// quem viaja o encontra mais adiante, onde a água dele vai estar
		final Vec3 encontro = viaja ? p.position().add(rumo.normalize().scale(d.perto() * 0.7 + rumo.length() * 2)) : p.position();
		final BlockPos encosto = Aguas.encosto(parada.mundo, encontro, d.regatao().agua());
		if (encosto == null)
			return false;
		final Aguas mapa = new Aguas(parada.mundo, encosto);
		final double perto = d.perto(), longe = d.longe() + rumo.length() * 4;
		List<Vec3> caminho = viaja ? mapa.vindo(encosto, b -> serve(p, b, perto, longe) && b.getCenter().subtract(p.position()).dot(rumo) > 0, b -> escondido(parada, b), p.getRandom()) : null;
		if (caminho == null)
			caminho = mapa.vindo(encosto, b -> serve(p, b, perto, longe), b -> escondido(parada, b), p.getRandom());
		if (caminho == null || caminho.size() < 2)
			return false;
		final Regatao r = naAgua(parada, caminho.getFirst(), Estrada.giro(caminho.getFirst(), caminho.get(1)));
		r.jogador = p.getUUID();
		r.caminho = caminho;
		r.ponto = 1;
		r.eu.remar(true);
		return true;
	}

	private static boolean serve(Player p, BlockPos b, double perto, double longe) {
		final double dx = b.getX() + 0.5 - p.getX(), dz = b.getZ() + 0.5 - p.getZ(), d = dx * dx + dz * dz;
		return d >= perto * perto && d <= longe * longe;
	}

	private static boolean escondido(Parada parada, BlockPos b) {
		return parada.mundo.isPositionEntityTicking(b) && !Estrada.avistado(parada.mundo, Aguas.emCima(b).add(0, 1, 0), Passagem.VISTA);
	}

	private static Regatao naAgua(Parada parada, Vec3 onde, float giro) {
		final ViajanteEntity eu = Passagem.pessoa(parada, onde, giro);
		final Regatao r = new Regatao(eu, parada);
		eu.viagem = r;
		eu.naCanoa(true);
		parada.pessoa = eu;
		parada.mundo.addFreshEntity(eu);
		return r;
	}

	/** Volta a encostar onde estava: não havia ninguém por perto. */
	static void devolver(Parada parada) {
		naAgua(parada, parada.lugar, parada.giro).jaEsta();
	}

	@Override
	void jaEsta() {
		calar(60);
		mudar(Momento.VENDENDO);
	}

	// ---------------------------------------------------------------- remar

	/** Mais uma remada pelo caminho: vira aos poucos e segura o passo na curva e na chegada. Devolve true quando ele acaba. */
	private boolean remar() {
		if (ponto >= caminho.size())
			return true;
		final Vec3 alvo = caminho.get(ponto), falta = alvo.subtract(eu.position());
		final double longe = falta.horizontalDistance();
		final boolean ultimo = ponto == caminho.size() - 1;
		if (longe < (ultimo ? 0.5 : 2.2)) {
			ponto++;
			return ponto >= caminho.size();
		}
		final float desvio = Mth.wrapDegrees(Estrada.giro(eu.position(), alvo) - eu.getYRot());
		final double quer = passo * Math.clamp(1 - Math.abs(desvio) / 70, 0.12, 1) * (ultimo ? Math.clamp(longe / 5, 0.25, 1) : 1);
		velocidade += (quer - velocidade) * 0.06;
		mover(eu.getYRot() + Mth.clamp(desvio, -VIRA, VIRA));
		return false;
	}

	/** Só o corpo vira com a canoa: a cabeça continua em quem ele está olhando. */
	private void mover(float giro) {
		eu.setYRot(Mth.wrapDegrees(giro));
		eu.setYBodyRot(eu.getYRot());
		final Vec3 p = eu.position().add(Vec3.directionFromRotation(0, giro).scale(velocidade));
		eu.setPos(p.x, p.y, p.z);
		eu.setDeltaMovement(Vec3.ZERO);
	}

	@Override
	void andando() {
		if (momento() == Momento.PARTINDO)
			remar();
		eu.remar(velocidade > 0.02);
		if (eu.remando() && eu.tickCount % ViajanteEntity.REMADA == ViajanteEntity.REMADA / 2)
			mundo.playSound(null, eu.getX(), eu.getY(), eu.getZ(), SoundEvents.BOAT_PADDLE_WATER, eu.getSoundSource(), 1.1f, 0.8f + sorte.nextFloat() * 0.3f);
	}

	// ---------------------------------------------------------------- chegar

	@Override
	void chegar() {
		andando();
		final ServerPlayer p = jogador != null && mundo.getPlayerByUUID(jogador) instanceof ServerPlayer s ? s : maisPerto(64);
		final double longe = p == null ? 99 : eu.distanceTo(p);
		if (longe < GRITA) {
			eu.getLookControl().setLookAt(p, 20, 30);
			if (gritou == 0 || eu.tickCount - gritou > REPETE) {
				gritou = eu.tickCount;
				apregoar();
			}
		}
		if (remar() && !maisUmTrecho(p) || faz() > MAXIMO_CHEGANDO) {
			parada.lugar = eu.position();
			parada.giro = deLado(p == null ? eu.position().add(eu.getLookAngle()) : p.position());
			mudar(Momento.ARMANDO);
		}
	}

	/** Quem esperava mudou de lugar enquanto ele vinha? Então segue pela água até lá, se ela deixa. */
	private boolean maisUmTrecho(@Nullable ServerPlayer p) {
		if (p == null || trechos >= TRECHOS || eu.distanceTo(p) < MUDOU_DE_LUGAR)
			return false;
		trechos++;
		final BlockPos aqui = agua(), encosto = Aguas.encosto(mundo, p.position(), DadosDaPassagem.get().regatao().agua());
		if (encosto == null || encosto.getY() != aqui.getY() || encosto.closerThan(aqui, 5))
			return false;
		final List<Vec3> ate = new Aguas(mundo, encosto).vindo(encosto, aqui::equals, b -> true, sorte);
		if (ate == null || ate.size() < 2)
			return false;
		caminho = ate;
		ponto = 1;
		return true;
	}

	/** O bloco de água debaixo da canoa. */
	private BlockPos agua() {
		return BlockPos.containing(eu.getX(), eu.getY() - 0.5, eu.getZ());
	}

	/** De lado para quem compra, pelo giro mais curto. */
	private float deLado(Vec3 quem) {
		final float para = Estrada.giro(eu.position(), quem), a = Mth.wrapDegrees(para + 90), b = Mth.wrapDegrees(para - 90);
		return Math.abs(Mth.wrapDegrees(a - eu.getYRot())) < Math.abs(Mth.wrapDegrees(b - eu.getYRot())) ? a : b;
	}

	/** Encosta de lado e se apresenta. */
	@Override
	void armar() {
		final float falta = Mth.wrapDegrees(parada.giro - eu.getYRot());
		velocidade *= 0.8;
		if (Math.abs(falta) > 0.5) {
			mover(eu.getYRot() + Mth.clamp(falta, -VIRA_PARADA, VIRA_PARADA));
			andando();
			return;
		}
		eu.remar(false);
		velocidade = 0;
		parada.lugar = eu.position();
		eu.dizer(uma("passagem.cheguei."));
		calar(260);
		mudar(Momento.VENDENDO);
	}

	// ---------------------------------------------------------------- ir embora

	@Override
	void guardar() {
		if (faz() > 50)
			mudar(Momento.PARTINDO);
	}

	@Override
	boolean seguir(Player perto, int perdida) {
		if (ponto < caminho.size())
			return true;
		final BlockPos agua = agua();
		final double jaEsta = eu.distanceTo(perto);
		// para o mais longe que a água deixa; a cada vez que não dá, aceita um pouco menos
		final double longe = Math.max(jaEsta + 6, 50 - perdida / 5.0);
		final List<Vec3> ida = new Aguas(mundo, agua).vindo(agua, b -> serve(perto, b, longe, Aguas.RAIO * 2),
				b -> perdida < PROCURA_ESCONDERIJO ? escondido(parada, b) : mundo.isPositionEntityTicking(b), sorte);
		if (ida == null || ida.size() < 2)
			return false;
		caminho = ida.reversed();
		ponto = 1;
		return true;
	}

	@Override
	void recolher() {}
}
