package br.galetocraft.trabalho;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Elemento;
import br.galetocraft.efeito.EfeitoNoLugar;
import br.galetocraft.efeito.Miudos;
import br.galetocraft.entidade.GaloEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * O corpo de um galeto enquanto ele trabalha, no servidor: o jeito dele, de que já é mestre, o chapéu do ofício e quanto da toada está cheia.
 * Nada disto é salvo: quem o chama para o trabalho diz quem ele é ({@link #conhecer}).
 */
public final class Labuta {
	/** Sem bater nada por este tempo, guarda o chapéu e a toada se perde; quem está a até {@link #PERTO} blocos conta como companhia (ticks, blocos). */
	private static final int GUARDA = 400, OLHA = 20;
	private static final double PERTO = 8;
	/** Quanto depois de o gesto começar a Pancada de Mestre encosta, e quanto ela dura (ticks). */
	public static final int PANCADA = 18, PANCADA_INTEIRA = 34;
	/** Uma batida com a ferramenta vale companhia até tanto depois. */
	private static final int DE_MAO = 40;

	private final GaloEntity corpo;
	private Jeito jeito;
	private final Set<Talento> mestre = EnumSet.noneOf(Talento.class);
	private int cheia;
	private long ultima = Long.MIN_VALUE / 2, olhou = Long.MIN_VALUE / 2, pessoa = Long.MIN_VALUE / 2;
	private boolean junto, amigo;

	public Labuta(GaloEntity corpo) {
		this.corpo = corpo;
		this.jeito = Jeito.de(corpo.getUUID());
	}

	/** Este corpo é deste galeto: o jeito dele, e em que trabalhos ele já é mestre. */
	public void conhecer(Guardado g, boolean doDia) {
		jeito = Jeito.de(g);
		mestre.clear();
		for (Talento t : Talentos.de(g).keySet())
			if (Talentos.aprendeu(g, t))
				mestre.add(t);
		corpo.estrela(doDia);
	}

	public Jeito jeito() {
		return jeito;
	}

	/** Bateu há pouco? */
	public boolean naLida() {
		return corpo.level().getGameTime() - ultima < GUARDA / 4;
	}

	/** De 0 a 1. */
	public float toada() {
		return Math.min(1, cheia / (float) Toada.cheia());
	}

	/** Descansou: quem é Dorminhoco volta com tudo. */
	public void descansou() {
		if (jeito == Jeito.DORMINHOCO) {
			cheia = Toada.cheia();
			ultima = corpo.level().getGameTime();
		}
	}

	/** Veste o chapéu deste ofício. Quem só carrega de um lugar a outro fica com o que já tem. */
	public void vestir(Talento t) {
		ultima = corpo.level().getGameTime();
		if (t != Talento.CARGA || corpo.oficio() == null)
			corpo.oficio(t, mestre.contains(t));
	}

	/** Começa uma batida. True = a toada encheu, e esta é a Pancada de Mestre: ela encosta aos {@link #PANCADA} ticks. */
	public boolean golpear(Talento t) {
		final long agora = corpo.level().getGameTime();
		if (agora - ultima > GUARDA)
			cheia = 0;
		vestir(t);
		olhar(agora);
		cheia += Toada.enche(jeito, junto, agora - pessoa < DE_MAO, amigo);
		if (cheia >= Toada.cheia() && corpo.tocar("trabalho_mestre")) {
			cheia = 0;
			return true;
		}
		corpo.trabalhar(t);
		return false;
	}

	/** Quem está perto, batendo também. */
	private void olhar(long agora) {
		if (agora - olhou >= OLHA) {
			olhou = agora;
			final List<GaloEntity> l = corpo.level().getEntitiesOfClass(GaloEntity.class, corpo.getBoundingBox().inflate(PERTO), g -> g != corpo && g.labuta().naLida());
			junto = !l.isEmpty();
			amigo = l.stream().anyMatch(g -> g.labuta().jeito == Jeito.AMIGAO);
		}
		if (corpo.level().players().stream().anyMatch(p -> p.swinging && p.closerThan(corpo, PERTO)))
			pessoa = agora;
	}

	/** O bico encostou: com companhia, sai a nota do compasso. */
	public void bateu(ServerLevel mundo, Talento t, Vec3 onde) {
		if (!junto && mundo.getGameTime() - pessoa >= DE_MAO)
			return;
		final float tom = Toada.nota(mundo.getGameTime());
		if (tom == 0)
			return;
		mundo.playSound(null, onde.x, onde.y, onde.z, Toada.instrumento(t), SoundSource.NEUTRAL, 0.22f, tom);
		if (corpo.getRandom().nextInt(3) == 0)
			mundo.sendParticles(Miudos.NOTA, corpo.getX(), corpo.getY() + corpo.getBbHeight() + 0.35, corpo.getZ(), 1, 0.15, 0.05, 0.15, 0);
	}

	/** A Pancada encostou: a força do elemento dele sai dali. */
	public void pancada(ServerLevel mundo, Vec3 onde) {
		final List<Elemento> els = corpo.dadosEspecie() == null ? List.of() : corpo.dadosEspecie().elementos();
		EfeitoNoLugar.soltar(mundo, "pancada_" + (els.isEmpty() ? "neutro" : els.getFirst().name().toLowerCase(java.util.Locale.ROOT)), corpo, onde);
	}

	/** A cada tick do corpo: faz tempo que não bate nada? Guarda o chapéu. */
	public void tick() {
		if (corpo.oficio() != null && (corpo.level().getGameTime() - ultima > GUARDA || corpo.isDormindo() || corpo.emRinha()))
			corpo.oficio(null, false);
	}
}
