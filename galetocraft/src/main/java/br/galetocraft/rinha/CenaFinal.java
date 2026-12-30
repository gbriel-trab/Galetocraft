package br.galetocraft.rinha;

import br.galetocraft.efeito.Miudos;
import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.ContaDaPena;
import br.galetocraft.captura.Tentativas;
import br.galetocraft.captura.Tentativas.Momento;
import br.galetocraft.dados.Nomes;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.entidade.Papel;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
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
 * <b>Última pena:</b> se quem venceu tem uma Pena, o indomado fica mais uns segundos tonto no chão ({@link Papel#TONTO}) e ela
 * tem uma última tentativa. Pegou, a cena festeja e acaba; escapou, ou o tempo passou, ele levanta e vai embora
 * ({@link Papel#DESPEDIDA}: não luta nem é capturado). O rival é a exceção: levanta e fica.
 * <p>
 * <b>Pular:</b> a tecla R acaba com a festa e com a espera da Pena ({@link #pular}): o galeto da pessoa volta para ela num pulo, e a
 * arena se desmonta na hora.
 * <p>
 * Só existe depois de vitória e de derrota. O indomado que venceu está livre no mundo desde o começo. Quem guarda as cenas e
 * as faz andar é o {@link GerenciadorRinhas}; {@link #encerrar} acaba com uma a qualquer momento, sem deixar nada para trás.
 */
final class CenaFinal {
	/** Ticks da cena: o vencedor canta, quem caiu levanta (com pelo menos 1,7 s de estrelas) e, dali, sacode as penas. */
	private static final int CANTA = 4, LEVANTA = 40, CAIDO_MINIMO = 60, SACODE = 34;
	/** De quantos em quantos ticks a arquibancada pula durante o canto, e quantos graus por tick o vencedor vira para o jogador. */
	private static final int PULO = 14, VIRA = 14;
	/** Quem levantou sai de cena; tanto tempo depois a arena se desmonta. Se algo emperrar (lugar que parou de andar), acaba no limite. */
	private static final int DESPEDIDA = 28, LIMITE = 240;
	/** Pego pela última Pena: a festa dura mais isto. E de quanto em quanto tempo a dica dela volta à tela. */
	private static final int FESTA = 44, DICA = 50;
	/** A festa pulada: em quantos ticks ele volta, até onde do caminho o corpo vai (o resto são as penas dele) e a altura do pulo. */
	private static final int VOLTA = 7;
	private static final double ATE = 0.55, ALTO = 1.1;
	/** Pular deixaria ir embora quem a Pena pega com certeza: por tanto tempo, a segunda vez vale. E o mínimo entre as duas. */
	private static final int AVISO = 100, DUAS_VEZES = 6;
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
	/** A última Pena o pega com certeza: é Lenda, ou é o da estreia. */
	private final boolean penaCerta;
	private final boolean lenda;

	private int tick;
	/** Até que tick ele fica tonto à espera da última Pena (0 = não espera, ou não espera mais). */
	private int tontoAte;
	/** O fim do canto do vencedor. */
	private int cantaAte;
	/** Tick em que quem caiu começou a levantar e tick em que ele termina (0 = ainda no chão). */
	private int levantouEm, dePe;
	/** Quem caiu já saiu de cena; o do adversário ainda anda até o dono. */
	private boolean saiu, voltando;
	private boolean acabou, desmontada;
	private final int limite;
	/** Quantos ticks do pulo de volta já se foram (0 = ninguém pulou a festa) e de onde ele saiu. */
	private int volta;
	private Vec3 deOnde;
	/** Pediu para pular com a Pena já no galeto: assim que ela decidir, acaba. E o tick do aviso de que ele iria embora. */
	private boolean pressa;
	private int avisou = -2 * AVISO;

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
		// daqui em diante ninguém mais luta com ele (o rival decide o que faz no evento TERMINOU)
		final boolean vaiEmbora = indomado(caido) && caido.papel() != Papel.RIVAL;
		this.lenda = Regras.lendario(r.adv.especie.raridade());
		this.penaCerta = vaiEmbora && (lenda || caido.papel() == Papel.ESTREIA);
		if (vaiEmbora && CapturaPena.temPena(jogador)) {
			tontoAte = lenda ? ContaDaPena.TONTA_LENDA : ContaDaPena.TONTO;
			caido.definirPapel(Papel.TONTO);
			Tentativas.mostrar(Momento.TONTO, jogador, caido, 0, tontoAte);
		} else if (vaiEmbora)
			caido.definirPapel(Papel.DESPEDIDA);
		this.limite = LIMITE + tontoAte;
		if (indomado(vencedor))
			vencedor.definirEmRinha(false);
		else
			vencedor.descansar();
		avisar(tontoAte > 0 ? RedeRinha.Como.COM_PENA : RedeRinha.Como.CORRE);
	}

	private void avisar(RedeRinha.Como como) {
		if (jogador.connection != null && ServerPlayNetworking.canSend(jogador, RedeRinha.Festa.TIPO))
			ServerPlayNetworking.send(jogador, new RedeRinha.Festa(como));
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

	/** É ele que está tonto aqui, à espera da última Pena? */
	boolean espera(GaloEntity g) {
		return g == caido && tontoAte > 0;
	}

	/** O vencido está tonto, e ainda dá para tentar a última Pena? */
	boolean temChance() {
		return tontoAte > 0;
	}

	boolean penaCerta() {
		return penaCerta;
	}

	/** A última Pena o pegou (e ele já saiu do mundo): a arquibancada festeja e a cena acaba. Escapou: ele levanta e vai embora. */
	void fimDaUltimaPena(boolean pegou) {
		naoEsperaMais();
		if (pegou)
			saiu = true;
		if (pressa) {
			pular();
			return;
		}
		if (!pegou)
			return;
		levantouEm = tick;
		dePe = tick + FESTA - DESPEDIDA;
		vencedor.comemorarVitoria();
		Vozes.festejar(vencedor);
		minha.festa(true);
	}

	private void naoEsperaMais() {
		if (tontoAte == 0)
			return;
		tontoAte = 0;
		if (caido.papel() == Papel.TONTO)
			caido.definirPapel(Papel.DESPEDIDA);
		Tentativas.mostrar(Momento.TONTO, jogador, caido, 0, 0);
		if (!desmontada)
			avisar(RedeRinha.Como.CORRE);
	}

	/** Quem a venceu está saindo do mundo com a Lenda tonta à espera da última Pena, que é certa: se ele tem uma, ela vai com ele. */
	void aoSair() {
		if (!lenda || tontoAte == 0 || !jogador.isAlive() || jogador.level() != mundo || !caido.isAlive() || !CapturaPena.temPena(jogador))
			return;
		naoEsperaMais();
		saiu = true;
		CapturaPena.pegarAoSair(jogador, caido);
	}

	/** Fica no caminho da arena que outra Rinha vai montar ali? Quem ainda tem a última Pena para usar não perde a vez por isso. */
	boolean perto(ServerLevel onde, Vec3 lugar) {
		return tontoAte == 0 && onde == mundo && arena.centro().distanceToSqr(lugar) < PERTO * PERTO;
	}

	/** Um tick. Devolve false quando a cena acabou. */
	boolean tick() {
		if (acabou)
			return false;
		// quem sai andando também não quer esperar (com a última Pena na mochila, o vencido espera por ela)
		if (!jogador.isAlive() || jogador.level() != mundo || !saiu && !caido.isAlive() || tick >= limite
				|| tontoAte == 0 && volta == 0 && jogador.position().distanceToSqr(arena.centro()) > PERTO * PERTO) {
			encerrar();
			return false;
		}
		if (volta > 0)
			return voltar();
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
		else if (tick == cantaAte + 8) {
			vencedor.comemorarVitoria();
			Vozes.festejar(vencedor);
		}
		if (indomado(vencedor) && vencedor.isAssustado())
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

	/** Ainda está tonto: a última Pena pode vir, ou já o segura. */
	private boolean tonto() {
		if (tontoAte == 0)
			return false;
		if (caido.preso())
			return true;
		if (tick >= tontoAte) {
			naoEsperaMais();
			return false;
		}
		if (tick % DICA == 2 && tick - avisou > AVISO)
			jogador.displayClientMessage(Textos.t("captura.ultima_pena").withStyle(ChatFormatting.GOLD), true);
		return true;
	}

	private void animarCaido() {
		if (tonto())
			return;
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
		mundo.sendParticles(Miudos.NUVEM, copia.getX(), copia.getY(0.5), copia.getZ(), 14, copia.getBbWidth() / 3, copia.getBbHeight() / 3,
				copia.getBbWidth() / 3, 0.03);
		copia.discard();
	}

	/**
	 * A pessoa não quer esperar (tecla R): a arena se desmonta, quem é do mato vai embora e o galeto dela volta para ela. Se a última Pena
	 * já segura o vencido, ela decide primeiro; e, se ela o pegaria com certeza, a primeira vez só avisa que ele vai embora.
	 */
	void pular() {
		if (acabou || volta > 0)
			return;
		if (tontoAte > 0 && caido.preso()) {
			pressa = true;
			return;
		}
		if (tontoAte > 0 && penaCerta && CapturaPena.temPena(jogador)) {
			final int desde = tick - avisou;
			if (desde < DUAS_VEZES)
				return;
			if (desde > AVISO) {
				avisou = tick;
				jogador.displayClientMessage(Textos.t("captura.pular_certa", Component.keybind("key.galetocraft.lancar")).withStyle(ChatFormatting.GOLD), true);
				return;
			}
		}
		desmontar();
		avisar(RedeRinha.Como.PULOU);
		final GaloEntity meu = meu();
		if (!meu.isAlive()) {
			encerrar();
			return;
		}
		meu.desmaiar(false);
		meu.setNoAi(true);
		deOnde = meu.position();
		volta = 1;
	}

	/** O galeto de quem jogou. */
	private GaloEntity meu() {
		return venceu ? vencedor : caido;
	}

	/** Um tick do pulo de volta. No meio do caminho o corpo se desfaz nas penas dele, que seguem quase até a mão: inteiro, taparia a vista. */
	private boolean voltar() {
		final GaloEntity meu = meu();
		if (!meu.isAlive()) {
			encerrar();
			return false;
		}
		final Vec3 mao = jogador.position().add(0, jogador.getBbHeight() * 0.6, 0);
		final double t = Math.min(1, volta++ / (double) VOLTA);
		final Vec3 agora = noPulo(mao, t * ATE);
		meu.setPos(agora);
		pena(agora.add(0, meu.getBbHeight() * 0.5, 0), volta);
		if (t < 1)
			return true;
		for (int i = 1; i < 9; i++)
			pena(noPulo(mao, ATE + (0.8 - ATE) * i / 8.0).add(0, 0.3, 0), i);
		mundo.playSound(null, jogador.blockPosition(), SoundEvents.EGG_THROW, SoundSource.PLAYERS, 0.8f, 1.25f);
		encerrar();
		return false;
	}

	private Vec3 noPulo(Vec3 mao, double t) {
		return deOnde.lerp(mao, t).add(0, 4 * ALTO * t * (1 - t), 0);
	}

	private void pena(Vec3 onde, int qual) {
		final java.util.List<Integer> cores = meu().clipes().penas();
		mundo.sendParticles(ParticulasRinha.pena(cores.get(qual % cores.size())), onde.x, onde.y, onde.z, 2, 0.15, 0.15, 0.15, 0.02);
	}

	/** Acaba agora, no ponto em que estiver: ninguém fica caído, parado ou invulnerável, e nada da arena sobra. */
	void encerrar() {
		if (acabou)
			return;
		acabou = true;
		desmontar();
		if (!indomado(meu()))
			recolher(meu());
		if (volta == 0)
			avisar(RedeRinha.Como.ACABOU);
	}

	/** A arena e a torcida se vão, e cada um que não é da pessoa vai para o lugar dele. */
	private void desmontar() {
		if (desmontada)
			return;
		desmontada = true;
		naoEsperaMais();
		final GaloEntity outro = venceu ? caido : vencedor;
		if (!indomado(outro))
			recolher(outro);
		else if (outro == caido && !saiu)
			soltar(caido);
		saiu = true;
		arena.remover();
		minha.remover();
		if (dele != null)
			dele.remover();
	}
}
