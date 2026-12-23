package br.galetocraft.rinha;

import br.galetocraft.dados.Nomes;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Sacode as penas (ideia 14): o fim de uma Rinha que teve vencedor, à vista de todos e com o jogador já solto (tela fechada,
 * pode andar e abrir menus). A arena continua de pé por uns 7 segundos: quem caiu vê estrelas, levanta, sacode as penas e
 * vai para onde é dele (o indomado corre para o mato, o do jogador volta para o Bando, o do adversário volta para o dono);
 * quem venceu canta e se exibe, e a arquibancada festeja. Depois tudo se desmonta.
 * <p>
 * Só existe depois de vitória e de derrota. Do primeiro tick em diante o indomado vencido já está indo embora
 * ({@link Papel#DESPEDIDA}): não luta nem é capturado. O rival é a exceção: levanta e fica. O indomado que venceu está livre
 * no mundo desde o começo. Quem guarda as cenas e as faz andar é o {@link GerenciadorRinhas}; {@link #encerrar} acaba com
 * uma a qualquer momento, sem deixar nada para trás.
 */
final class CenaFinal {
	/** Ticks da cena: o vencedor canta, quem caiu levanta (com pelo menos 1,7 s de estrelas) e, dali, sacode as penas. */
	private static final int CANTA = 4, LEVANTA = 40, CAIDO_MINIMO = 60, SACODE = 34;
	/** De quantos em quantos ticks a arquibancada pula durante o canto, e quantos graus por tick o vencedor vira para o jogador. */
	private static final int PULO = 14, VIRA = 14;
	/** Quem levantou sai de cena; tanto tempo depois a arena se desmonta. Se algo emperrar (lugar que parou de andar), acaba no limite. */
	private static final int DESPEDIDA = 28, LIMITE = 240;
	/** A que distância do dono o galeto do adversário já chegou, e a que distância outra arena não cabe com esta. */
	private static final double PERTO_DO_DONO = 1.4, PERTO = 24;

	private final ServerPlayer jogador;
	private final ServerLevel mundo;
	private final Desafio desafio;
	private final boolean venceu;
	private final GaloEntity caido, vencedor;
	private final ArenaTerreiro arena;
	private final Plateia minha, dele;
	/** Vitória que merece fogos: contra gente, contra o rival ou contra um Encantado ou uma Lenda. */
	private final boolean grande;

	private int tick;
	/** O fim do canto do vencedor. */
	private int cantaAte;
	/** Tick em que quem caiu começou a levantar e tick em que ele termina (0 = ainda no chão). */
	private int levantouEm, dePe;
	/** Quem caiu já saiu de cena; o do adversário ainda anda até o dono. */
	private boolean saiu, voltando;
	private boolean acabou;

	/** @param r a Rinha que acabou agora, com os dois galetos ainda em campo */
	CenaFinal(Rinha r, boolean venceu, ArenaTerreiro arena, Plateia minha, Plateia dele) {
		this.jogador = r.jogador;
		this.mundo = r.mundo;
		this.desafio = r.desafio;
		this.venceu = venceu;
		this.caido = venceu ? r.entAdv : r.entMeu;
		this.vencedor = venceu ? r.entMeu : r.entAdv;
		this.arena = arena;
		this.minha = minha;
		this.dele = dele;
		this.grande = venceu && (desafio != null || caido.papel() == Papel.RIVAL || encantado(r.adv.especie.raridade()));
		if (!caido.isDesmaiado())
			caido.desmaiar(true);
		caido.descansar();
		// daqui em diante ninguém mais luta com ele nem o captura (o rival decide o que faz no evento TERMINOU)
		if (indomado(caido) && caido.papel() != Papel.RIVAL)
			caido.definirPapel(Papel.DESPEDIDA);
		if (indomado(vencedor))
			vencedor.definirEmRinha(false);
		else
			vencedor.descansar();
	}

	private static boolean encantado(String raridade) {
		final String r = Nomes.raridade(raridade);
		return r.equals("Encantado") || r.startsWith("Lenda");
	}

	/** Do mato (o outro caso são as cópias dos galetos de alguém, que somem com a cena). */
	private static boolean indomado(GaloEntity g) {
		return g.selvagem();
	}

	boolean de(ServerPlayer quem) {
		return quem.getUUID().equals(jogador.getUUID());
	}

	/** A Rinha foi contra esta pessoa? */
	boolean com(net.minecraft.world.entity.Entity pessoa) {
		return desafio != null && desafio.npc == pessoa;
	}

	/** Fica no caminho da arena que outra Rinha vai montar ali? */
	boolean perto(ServerLevel onde, Vec3 lugar) {
		return onde == mundo && arena.centro().distanceToSqr(lugar) < PERTO * PERTO;
	}

	/** Um tick. Devolve false quando a cena acabou. */
	boolean tick() {
		if (acabou)
			return false;
		if (!jogador.isAlive() || jogador.level() != mundo || !saiu && !caido.isAlive() || tick >= LIMITE) {
			encerrar();
			return false;
		}
		arena.tick();
		minha.tick();
		if (dele != null)
			dele.tick();
		tick++;
		animarVencedor();
		animarCaido();
		if (dePe > 0 && tick >= dePe + DESPEDIDA) {
			encerrar();
			return false;
		}
		return true;
	}

	private void animarVencedor() {
		if (!vencedor.isAlive())
			return;
		if (tick == CANTA) {
			cantaAte = tick + vencedor.cantar();
			festejar();
			if (venceu)
				minha.cantar();
		} else if (tick < cantaAte && (tick - CANTA) % PULO == 0)
			torcidaDoVencedor().comemorar(Torcida.BRAVURA);
		else if (tick == cantaAte + 8)
			vencedor.tocar(GaloEntity.EXIBIR);
		if (indomado(vencedor) && vencedor.getTarget() != null)
			return;
		// canta para o jogador ver; o indomado que venceu está solto, mas canta parado (se ninguém mexer com ele)
		if (tick <= cantaAte) {
			vencedor.getNavigation().stop();
			virarParaJogador();
		}
	}

	private void virarParaJogador() {
		final double dx = jogador.getX() - vencedor.getX(), dz = jogador.getZ() - vencedor.getZ();
		final float giro = Mth.approachDegrees(vencedor.getYHeadRot(), (float) Math.toDegrees(Math.atan2(dz, dx)) - 90, VIRA);
		vencedor.setYRot(giro);
		vencedor.setYHeadRot(giro);
		vencedor.setYBodyRot(giro);
	}

	/** O indomado não tem torcida: quando ele vence, a do jogador bate asa pelo espetáculo. */
	private Plateia torcidaDoVencedor() {
		return venceu || dele == null ? minha : dele;
	}

	/** A arquibancada de quem venceu faz festa (a derrota para o indomado só ganha umas batidas de asa). */
	private void festejar() {
		final Plateia p = torcidaDoVencedor();
		if (!venceu && dele == null) {
			p.comemorar(Torcida.BRAVURA);
			return;
		}
		if (grande)
			p.fogos();
		p.festa(true);
	}

	private void animarCaido() {
		if (levantouEm == 0) {
			if (tick >= LEVANTA && caido.ticksNaSituacao() >= CAIDO_MINIMO) {
				levantouEm = tick;
				dePe = tick + Math.max(1, caido.levantar());
			}
			return;
		}
		if (!saiu && tick == levantouEm + SACODE) {
			mundo.playSound(null, caido.blockPosition(), SoundEvents.WOLF_SHAKE, SoundSource.NEUTRAL, 0.7f, 1.35f);
			// quem levanta de cabeça erguida também ganha a torcida
			(venceu && dele != null ? dele : minha).comemorar(Torcida.INEDITO);
		}
		if (!saiu && tick >= dePe)
			sair();
		else if (voltando && (tick >= dePe + DESPEDIDA - 4 || !caido.isAlive() || caido.distanceTo(desafio.npc) < PERTO_DO_DONO + caido.getBbWidth() / 2)) {
			voltando = false;
			recolher(caido);
		}
	}

	/** Quem caiu já está de pé: cada um vai para o seu lugar. */
	private void sair() {
		saiu = true;
		if (indomado(caido))
			soltar(caido);
		else if (venceu && desafio.npc != null && desafio.npc.isAlive() && desafio.npc.level() == mundo) {
			voltando = true;
			caido.setNoAi(false);
			caido.getNavigation().moveTo(desafio.npc, 1);
		} else
			recolher(caido);
	}

	/** O indomado volta a mandar em si: corre para o mato, ou fica por ali se é o rival. */
	private static void soltar(GaloEntity g) {
		g.definirEmRinha(false);
		if (g.papel() == Papel.DESPEDIDA)
			g.irEmbora();
	}

	/** A cópia some numa nuvenzinha: o galeto de verdade está no Bando (ou com o dono dele). */
	private void recolher(GaloEntity copia) {
		if (!copia.isAlive())
			return;
		mundo.sendParticles(ParticleTypes.POOF, copia.getX(), copia.getY(0.5), copia.getZ(), 14, copia.getBbWidth() / 3, copia.getBbHeight() / 3,
				copia.getBbWidth() / 3, 0.03);
		copia.discard();
	}

	/** Acaba agora, no ponto em que estiver: ninguém fica caído, parado ou invulnerável, e nada da arena sobra. */
	void encerrar() {
		if (acabou)
			return;
		acabou = true;
		if (indomado(caido)) {
			if (!saiu)
				soltar(caido);
		} else
			recolher(caido);
		if (!indomado(vencedor))
			recolher(vencedor);
		arena.remover();
		minha.remover();
		if (dele != null)
			dele.remover();
	}
}
