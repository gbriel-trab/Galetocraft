package br.galetocraft.evento;

import br.galetocraft.efeito.Miudos;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.PoleiroVida;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Estrada;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.Pessoa;
import br.galetocraft.vila.PovoEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Os três no esconderijo, com um galeto cada um: esperam em volta do saco, reparam em quem chega, contam o plano infalível do dia, uma frase de
 * cada um, e assistem à Rinha. Depois juram que o próximo não falha e fogem tropeçando. Não são gravados com o mundo e só existem com alguém que
 * foi atrás deles por perto.
 */
public final class CenaDoTrio {
	/** Shirin, Otto e Ndidi: os desenhos são trio_0, trio_1 e trio_2. */
	static final int SHIRIN = 0, OTTO = 1, NDIDI = 2, TODOS = 3;
	private static final String[] NOMES = { "Shirin", "Otto", "Ndidi" };
	/** {@link Pessoa#cara} de cada um. */
	public static final List<String> CARAS = List.of("trio/trio_0", "trio/trio_1", "trio/trio_2");
	/** De quem é cada um dos {@link TrioRegras#galetos}, na ordem em que entram. */
	private static final int[] DONO = { OTTO, SHIRIN, NDIDI };

	/** A quantos blocos do esconderijo está quem foi atrás deles quando eles aparecem, e quando somem. */
	static final double APARECEM = 80, SOMEM = 112;
	/** Até onde se conta o plano a alguém, e de onde quem já ouviu volta a ouvir só ao clicar. */
	private static final double CONTA_A = 12;
	/** Quanto dura cada frase, em ticks, e quem fala em cada hora. */
	private static final int FALA = 80;
	private static final int[] PLANO = { NDIDI, OTTO, SHIRIN }, VENCIDOS = { NDIDI, OTTO, SHIRIN }, VENCEDORES = { OTTO, NDIDI, SHIRIN };

	/** A fuga, em blocos por segundo: Shirin anda depressa, que é mais elegante. E em que tick dela cada um tropeça. */
	private static final double[] CORRE = { 3.4, 4.6, 5 };
	private static final int[][] TROPECA = { {}, { 26, 96 }, { 58 } };
	/** Quanto tempo ficam de cara no chão, quando já podem sumir fora da vista, e quando somem de qualquer jeito. */
	private static final int CAIDO = 26, FORA_DA_VISTA = 130, SOMEM_EM = 300;
	private static final double GALETO_CORRE = 4.4;

	enum Fase { ESPERAM, CONTAM, PRONTOS, LUTAM, DESPEDIDA, FOGEM }

	private final BlockPos praca, meio;
	private final Vec3 rumo;
	private final PovoEntity[] gente = new PovoEntity[TODOS];
	private final GaloEntity[] galetos = new GaloEntity[TODOS];
	private final Set<UUID> ouviram = new HashSet<>();
	private Fase fase = Fase.ESPERAM;
	/** Quando a fase começou, em ticks do mundo. */
	private long desde;
	private int falou;
	/** Com quem eles falam, lutam ou de quem fogem. */
	private @Nullable ServerPlayer com;
	private boolean perderam;

	CenaDoTrio(Trio.Caso c) {
		praca = c.praca();
		meio = c.esconderijo();
		final BlockPos vem = c.trilha().get(Math.max(0, c.trilha().size() - 4));
		final Vec3 d = new Vec3(vem.getX() - meio.getX(), 0, vem.getZ() - meio.getZ());
		rumo = d.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : d.normalize();
	}

	// ---------------------------------------------------------------- quem está ali

	/** Quem luta: ela é que teve a ideia. */
	PovoEntity chefe() {
		return gente[NDIDI];
	}

	boolean eDeles(PovoEntity quem) {
		for (PovoEntity p : gente)
			if (p == quem)
				return true;
		return false;
	}

	boolean prontos() {
		return fase == Fase.PRONTOS && chefe() != null && chefe().isAlive();
	}

	/** Com alguém: na luta, na despedida ou na fuga. A virada do dia espera isso acabar. */
	boolean ocupados() {
		return fase.ordinal() >= Fase.LUTAM.ordinal();
	}

	/** O lugar de cada um: Ndidi na frente, os outros dois um passo atrás, um de cada lado; o galeto, atrás do dono, e o dela, tão alto, no vão entre ela e Otto. */
	private Vec3 lugar(int quem, boolean galeto) {
		final Vec3 lado = new Vec3(-rumo.z, 0, rumo.x);
		final double paraLado = quem == NDIDI ? galeto ? 1.05 : 0 : (quem == OTTO ? 1 : -1) * (galeto ? 2.9 : 2), paraTras = quem == NDIDI ? galeto ? 2.3 : -0.7 : galeto ? 1.4 : 0.3;
		return Vec3.atBottomCenterOf(meio).add(lado.scale(paraLado)).subtract(rumo.scale(paraTras));
	}

	private static Vec3 noChao(ServerLevel mundo, Vec3 p) {
		final BlockPos chao = Estrada.chao(mundo, Mth.floor(p.x), Mth.floor(p.z));
		return new Vec3(p.x, Estrada.chaoFirme(mundo, chao) ? chao.getY() : p.y, p.z);
	}

	private void porGente(ServerLevel mundo) {
		for (int i = 0; i < TODOS; i++)
			if (gente[i] == null || gente[i].isRemoved()) {
				final PovoEntity p = PovoEntity.TIPO.create(mundo, EntitySpawnReason.EVENT);
				p.definir(new Pessoa(Oficio.MORADOR, 0, CARAS.get(i), Component.literal(NOMES[i])));
				final Vec3 onde = noChao(mundo, lugar(i, false));
				Estrada.pousar(p, onde, onde.add(rumo));
				mundo.addFreshEntity(p);
				gente[i] = p;
			}
	}

	private void porGaletos(ServerLevel mundo, boolean aoLado) {
		final Trio.Caso c = Trio.caso(mundo, praca);
		final List<Guardado> time = TrioRegras.N.time(null, List.of(), 20, mundo.getRandom());
		for (int i = 0; i < TODOS; i++)
			if (galetos[i] == null || galetos[i].isRemoved()) {
				final PovoEntity dono = gente[DONO[i]];
				final Vec3 onde = noChao(mundo, aoLado ? dono.position().subtract(rumo.scale(1.2)) : lugar(DONO[i], true));
				final GaloEntity g = GaloEntity.porCopia(mundo, time.get(i).especie(), time.get(i).individuo(), Papel.COMPANHIA, onde, Estrada.giro(onde, onde.add(rumo)));
				galetos[i] = g;
				if (g == null)
					continue;
				g.setInvulnerable(true);
				g.clearHome();
				g.guiar(true);
				g.ajudar(false);
				if (c != null && !aoLado)
					g.levar(c.plano().naCabeca(i));
				if (aoLado)
					PoleiroVida.sopro(mundo, g);
			}
	}

	private void tirarGaletos(ServerLevel mundo, boolean aVista) {
		for (int i = 0; i < TODOS; i++) {
			if (galetos[i] != null && !galetos[i].isRemoved()) {
				if (aVista)
					PoleiroVida.sopro(mundo, galetos[i]);
				galetos[i].discard();
			}
			galetos[i] = null;
		}
	}

	/** Some tudo, sem cena. */
	void sumir(ServerLevel mundo) {
		tirarGaletos(mundo, false);
		for (int i = 0; i < TODOS; i++)
			if (gente[i] != null) {
				gente[i].discard();
				gente[i] = null;
			}
	}

	// ---------------------------------------------------------------- o que acontece

	private void passar(ServerLevel mundo, Fase nova) {
		fase = nova;
		desde = mundo.getGameTime();
		falou = 0;
	}

	/** Clicaram num deles. */
	void clicou(ServerPlayer p) {
		final Trio.Caso c = Trio.caso(p.level(), praca);
		if (c == null || fase == Fase.LUTAM || fase == Fase.DESPEDIDA || fase == Fase.FOGEM)
			return;
		if (c.vez(p) != Trio.Vez.FOI) // para quem não sabe de nada, eles também não sabem
			gente[SHIRIN].dizer(Textos.t("trio.disfarca"));
		else if (fase == Fase.PRONTOS)
			mostrar(p, c);
	}

	private void mostrar(ServerPlayer p, Trio.Caso c) {
		ouviram.add(p.getUUID());
		Trio.contarPlano(p, c);
	}

	/** A Rinha com esta pessoa começou: os galetos deles estão em campo, e os outros dois torcem ao lado de quem manda. */
	void lutar(ServerLevel mundo, ServerPlayer p) {
		com = p;
		calar();
		tirarGaletos(mundo, false);
		final Vec3 para = p.position().subtract(chefe().position()).multiply(1, 0, 1).normalize(), lado = new Vec3(-para.z, 0, para.x);
		for (int i : new int[] { SHIRIN, OTTO }) {
			final Vec3 onde = noChao(mundo, chefe().position().add(lado.scale(i == OTTO ? 1.3 : -1.3)).subtract(para.scale(0.5)));
			gente[i].getNavigation().stop();
			gente[i].teleportTo(onde.x, onde.y, onde.z);
			Estrada.pousar(gente[i], onde, p.position());
		}
		passar(mundo, Fase.LUTAM);
	}

	/** Ninguém venceu, ou outra pessoa ainda vai tentar: eles voltam para o lugar deles e esperam. */
	void esperar(ServerLevel mundo) {
		com = null;
		for (int i = 0; i < TODOS; i++) {
			final Vec3 onde = noChao(mundo, lugar(i, false));
			gente[i].getNavigation().moveTo(onde.x, onde.y, onde.z, Estrada.modificador(gente[i], 3));
		}
		passar(mundo, Fase.PRONTOS);
	}

	/** Acabou para eles: três frases, e pernas para que te quero. */
	void despedir(ServerLevel mundo, ServerPlayer p, boolean venceuEla) {
		com = p;
		perderam = venceuEla;
		gente[OTTO].largarCarga(venceuEla);
		passar(mundo, Fase.DESPEDIDA);
	}

	/** Um tick. Devolve false quando não há mais nada ali. */
	boolean tick(ServerLevel mundo) {
		final Trio.Caso c = Trio.caso(mundo, praca);
		final long faz = mundo.getGameTime() - desde;
		final boolean sozinhos = fase.ordinal() <= Fase.PRONTOS.ordinal() ? c == null || c.foram() || Trio.topou(mundo, c, SOMEM).isEmpty()
				: fase != Fase.LUTAM && mundo.getNearestPlayer(meio.getX(), meio.getY(), meio.getZ(), SOMEM, false) == null;
		if (c == null || sozinhos || fase != Fase.LUTAM && !mundo.isPositionEntityTicking(meio)) { // sem ninguém olhando, não há despedida nem fuga
			sumir(mundo);
			return false;
		}
		switch (fase) {
			case ESPERAM -> {
				porGente(mundo);
				porGaletos(mundo, false);
				gestos(mundo);
				final ServerPlayer quem = mundo.getGameTime() % 5 == 0 ? chegou(mundo, c) : null;
				if (quem != null) {
					com = quem;
					passar(mundo, Fase.CONTAM);
				}
			}
			case CONTAM -> {
				olhar(com);
				if (falar(faz, "trio.plano." + c.plano().id() + ".", PLANO)) {
					passar(mundo, Fase.PRONTOS);
					for (ServerPlayer p : Trio.topou(mundo, c, CONTA_A))
						mostrar(p, c);
				}
			}
			case PRONTOS -> {
				porGente(mundo);
				if (faz == 60)
					porGaletos(mundo, false);
				if (faz > 60)
					gestos(mundo);
				if (mundo.getGameTime() % 10 == 0)
					for (ServerPlayer p : Trio.topou(mundo, c, CONTA_A))
						if (!ouviram.contains(p.getUUID()))
							mostrar(p, c);
				olhar(Trio.topou(mundo, c, CONTA_A * 2).stream().min(Comparator.comparingDouble(p -> p.distanceToSqr(chefe()))).orElse(null));
			}
			case LUTAM -> {
				final GerenciadorRinhas.EmCampo campo = GerenciadorRinhas.emCampo(com);
				for (PovoEntity p : gente)
					if (campo != null)
						p.getLookControl().setLookAt(campo.dele(), 30, 30);
				gente[SHIRIN].acenar(faz % 190 > 150);
				gente[OTTO].acenar(faz % 130 > 85);
				if (GerenciadorRinhas.emRinha(com))
					falou = (int) faz;
				else if (faz - falou > 200) // quem avisa o fim é a Rinha; se o aviso nunca vier, eles não ficam plantados ali
					esperar(mundo);
			}
			case DESPEDIDA -> {
				olhar(com);
				gente[SHIRIN].acenar(false);
				gente[OTTO].acenar(false);
				if (falar(faz - 10, perderam ? "trio.foge." : "trio.levam.", perderam ? VENCIDOS : VENCEDORES) && !GerenciadorRinhas.emCenaCom(chefe())) {
					passar(mundo, Fase.FOGEM);
					porGaletos(mundo, true);
				}
			}
			case FOGEM -> {
				return fugir(mundo, (int) faz);
			}
		}
		return true;
	}

	/** Quem foi atrás deles, já perto e à vista de um dos três. */
	private @Nullable ServerPlayer chegou(ServerLevel mundo, Trio.Caso c) {
		for (ServerPlayer p : Trio.topou(mundo, c, 20))
			for (PovoEntity g : gente)
				if (g.closerThan(p, TrioRegras.N.reparaA()) && g.hasLineOfSight(p) && !GerenciadorRinhas.emRinha(p))
					return p;
		return null;
	}

	/** Enquanto ninguém chega, os três discutem em volta do mapa. */
	private void gestos(ServerLevel mundo) {
		final long t = mundo.getGameTime() - desde;
		for (int i = 0; i < TODOS; i++)
			gente[i].gesticular((t / 50 + i) % TODOS == 0);
		if (fase == Fase.ESPERAM) {
			gente[NDIDI].getLookControl().setLookAt(gente[(int) (t / 100 % 2)], 20, 20);
			gente[SHIRIN].getLookControl().setLookAt(gente[NDIDI], 20, 20);
			gente[OTTO].getLookControl().setLookAt(gente[NDIDI], 20, 20);
		}
	}

	private void olhar(@Nullable ServerPlayer p) {
		if (p != null)
			for (PovoEntity g : gente)
				if (g.getNavigation().isDone())
					g.getLookControl().setLookAt(p, 30, 30);
	}

	private void calar() {
		for (PovoEntity p : gente) {
			p.dizer(Component.empty());
			p.gesticular(false);
		}
	}

	/** Uma frase de cada um, uma de cada vez: a de antes some quando a próxima começa. Devolve se acabaram. */
	private boolean falar(long faz, String frases, int[] quem) {
		if (faz < 0)
			return false;
		if (faz >= (long) falou * FALA) {
			calar();
			if (falou >= quem.length)
				return true;
			gente[quem[falou]].dizer(Textos.t(frases + (falou + 1)));
			falou++;
		}
		return false;
	}

	/** Cada um para um lado, com os galetos na frente. */
	private boolean fugir(ServerLevel mundo, int faz) {
		boolean vistos = false;
		for (int i = 0; i < TODOS; i++) {
			final PovoEntity p = gente[i];
			for (int quando : TROPECA[i])
				if (faz == quando) {
					p.cair(true);
					mundo.playSound(null, p.blockPosition(), SoundEvents.PLAYER_SMALL_FALL, SoundSource.NEUTRAL, 0.8f, 0.9f);
					mundo.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, i == OTTO && !p.semCarga() ? Blocks.HAY_BLOCK.defaultBlockState() : p.getBlockStateOn()), p.getX(), p.getY() + 0.1,
							p.getZ(), 14, 0.3, 0.1, 0.3, 0.05);
				} else if (faz == quando + CAIDO)
					p.cair(false);
			if (!p.caido() && (faz + i * 2) % 6 == 0)
				Estrada.seguir(p, com, faz, CORRE[i]);
			if (galetos[i] != null && (faz + i * 2) % 6 == 3) {
				galetos[i].correr(true);
				Estrada.seguir(galetos[i], com, faz, GALETO_CORRE);
			}
			vistos |= Estrada.avistado(mundo, p.getEyePosition(), 48);
		}
		if (faz < FORA_DA_VISTA || vistos && faz < SOMEM_EM)
			return true;
		for (PovoEntity p : gente)
			mundo.sendParticles(Miudos.NUVEM, p.getX(), p.getY(0.5), p.getZ(), 16, 0.3, 0.5, 0.3, 0.02);
		tirarGaletos(mundo, true);
		sumir(mundo);
		return false;
	}

	// ---------------------------------------------------------------- para as provas

	public String testeFase() {
		return fase.name();
	}

	public List<PovoEntity> testeGente() {
		return Arrays.stream(gente).filter(Objects::nonNull).toList();
	}

	public List<GaloEntity> testeGaletos() {
		return Arrays.stream(galetos).filter(Objects::nonNull).toList();
	}
}
