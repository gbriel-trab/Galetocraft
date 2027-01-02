package br.galetocraft.mestre;

import java.util.List;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.PoleiroVida;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.galo.Individuo;
import br.galetocraft.mundo.PenaDourada;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Estrada;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O fim da história, na Noite dos Mestres. O primeiro galeto do Bando canta, todos se calam para escutar e, lá do alto, a Lenda responde: passa
 * voando por cima da roda e deixa cair penas douradas. É só uma cena: ninguém a vê de perto, e ela não vale como encontro.
 */
final class Resposta {
	/** Em ticks: quando o galeto canta, quanto dura o silêncio depois do canto dele e quanto a Lenda leva para atravessar o céu. */
	private static final int CANTA = 16, SILENCIO = 36, TRAVESSIA = 170;
	/** Em blocos: a que altura ela passa em cima do fogo, quanto mais alto está nas pontas, e de que distância do fogo vem e some. */
	private static final double ALTO = 13, MAIS_ALTO = 7, LONGE = 58;
	/** Quantos graus o rumo dela sai da linha entre a pessoa e o fogo: a pessoa a vê chegar pela frente, sem que ela passe bem em cima. */
	private static final double DE_LADO = 24;
	private static final float DAQUI = 1, DO_ALTO = 4, INDO = 2.5f;
	private static final String LENDA = "quetzalcoco";

	private final ServerPlayer quem;
	private final ServerLevel mundo;
	private final NoiteLugar lugar;
	private final List<MestreEntity> mestres;
	private final Vec3 rumo;
	private final @Nullable GaloEntity cantor;
	private @Nullable GaloEntity lenda;
	private int t, responde = CANTA + 40 + SILENCIO;

	Resposta(ServerPlayer quem, NoiteLugar lugar, List<MestreEntity> mestres) {
		this.quem = quem;
		this.mundo = quem.level();
		this.lugar = lugar;
		this.mestres = mestres;
		this.rumo = lugar.frente().yRot((float) Math.toRadians(DE_LADO)).scale(-1); // de longe, para cá
		this.cantor = chamar();
	}

	/** O primeiro do Bando, ao lado da pessoa e virado para o fogo; null se não há lugar para ele. */
	private @Nullable GaloEntity chamar() {
		final Guardado g = EquipeTreinador.de(quem).todos().stream().findFirst().orElse(null);
		final GaloEntity corpo = g == null ? null : GaloEntity.criarCopia(mundo, g.especie(), g.individuo(), Papel.PLATEIA);
		if (corpo == null)
			return null;
		final double largo = corpo.getBbWidth(), alto = corpo.getBbHeight();
		final Vec3 frente = lugar.frente();
		for (double passo : new double[] { 1.5, 2.2, 3 })
			for (int graus : new int[] { 60, -60, 30, -30, 90, -90, 180 }) {
				final Vec3 p = PoleiroVida.chao(mundo, quem.position().add(frente.yRot((float) Math.toRadians(graus)).scale(passo + largo / 2)), largo, alto);
				if (p == null)
					continue;
				if (g.id().equals(ColoEMontaria.quemEstaFora(quem)))
					ColoEMontaria.recolher(quem);
				final float giro = Estrada.giro(Vec3.ZERO, frente);
				corpo.snapTo(p.x, p.y, p.z, giro, 0);
				corpo.setYHeadRot(giro);
				corpo.setYBodyRot(giro);
				deCena(corpo);
				if (!mundo.addFreshEntity(corpo))
					return null;
				PoleiroVida.sopro(mundo, corpo);
				return corpo;
			}
		return null;
	}

	private static void deCena(GaloEntity g) {
		g.setNoAi(true);
		g.prender(true); // só canta quando a cena pede
		g.setNoGravity(true);
		g.setInvulnerable(true);
	}

	/** Mais um tick. Devolve false quando ela já se foi. */
	boolean tick() {
		t++;
		if (t == CANTA)
			responde = CANTA + cantar() + SILENCIO;
		if (t == responde)
			chegar();
		if (lenda != null)
			passar(t - responde);
		olharPara(lenda != null ? lenda : t < CANTA || cantor == null ? quem : cantor);
		if (t < responde + TRAVESSIA)
			return true;
		largar();
		return false;
	}

	private int cantar() {
		if (cantor != null)
			return cantor.cantar();
		// não coube ao lado dela: a voz sai do Bando mesmo assim
		EquipeTreinador.de(quem).todos().stream().findFirst().ifPresent(g -> Vozes.cantar(mundo, quem, g.especie(), DAQUI));
		return 40;
	}

	private void chegar() {
		final Especie e = DadosGaletocraft.get().especie(LENDA);
		final Vec3 de = noCeu(0);
		lenda = GaloEntity.criarCopia(mundo, LENDA, Individuo.novo(e, mundo.getRandom(), 80), Papel.NO_CEU);
		if (lenda == null)
			return;
		final float giro = Estrada.giro(Vec3.ZERO, rumo);
		lenda.snapTo(de.x, de.y, de.z, giro, 0);
		lenda.setYHeadRot(giro);
		lenda.setYBodyRot(giro);
		deCena(lenda);
		lenda.voar(true);
		mundo.addFreshEntity(lenda);
		// a voz chega antes dela
		mundo.playSound(null, quem.getX(), quem.getY() + ALTO, quem.getZ(), Vozes.som(LENDA, Vozes.Som.CANTO), SoundSource.NEUTRAL, DO_ALTO, Vozes.tom(LENDA, Vozes.Som.CANTO));
		quem.displayClientMessage(Textos.t("historia.resposta").withStyle(ChatFormatting.GOLD), true);
	}

	/** Onde ela está a tanto do caminho, de 0 a 1: desce um pouco sobre o fogo e torna a subir. */
	private Vec3 noCeu(double quanto) {
		final double x = 2 * quanto - 1;
		return lugar.meio().add(rumo.scale(x * LONGE)).add(0, ALTO + MAIS_ALTO * x * x, 0);
	}

	private void passar(int passo) {
		final double quanto = Math.min(1, passo / (double) TRAVESSIA);
		lenda.setPos(noCeu(quanto));
		lenda.setDeltaMovement(Vec3.ZERO);
		// as penas caem no caminho dela, mais perto da roda
		if (Math.abs(quanto - 0.5) < 0.3 && passo % 3 == 0)
			PenaDourada.cair(mundo, lenda.position().add(Mth.nextDouble(mundo.getRandom(), -1.2, 1.2), 0, Mth.nextDouble(mundo.getRandom(), -1.2, 1.2)));
		if (quanto > 0.5 && passo % 9 == 0)
			PenaDourada.cair(mundo, quem.position().add(Mth.nextDouble(mundo.getRandom(), -3, 3), 4.5, Mth.nextDouble(mundo.getRandom(), -3, 3)));
		if (passo == TRAVESSIA * 3 / 5)
			Vozes.cantar(mundo, lenda, LENDA, INDO);
	}

	/** Os nove, de pé, com os olhos em quem canta. */
	private void olharPara(Entity alvo) {
		if (t % 2 == 0)
			for (MestreEntity m : mestres)
				m.getLookControl().setLookAt(alvo.getX(), alvo.getEyeY(), alvo.getZ(), 12, 60);
	}

	/** Acabou, ou a noite se desfez no meio: tira os dois do mundo. */
	void largar() {
		if (lenda != null)
			lenda.discard();
		if (cantor != null && !cantor.isRemoved()) {
			PoleiroVida.sopro(mundo, cantor);
			cantor.discard();
		}
	}

	/** Só para o teste automático: os corpos da cena, o que canta e a Lenda (null se não está). */
	@Nullable GaloEntity[] testeCorpos() {
		return new GaloEntity[] { cantor, lenda };
	}
}
