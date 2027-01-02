package br.galetocraft.casa;

import br.galetocraft.efeito.Miudos;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.PoleiroRegras.Hora;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.ninho.NinhoRegras;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.ParticulasRinha;
import br.galetocraft.spawn.FilaDeCantos;
import br.galetocraft.trabalho.base.PostoBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirtPathBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * A vida em volta de um poleiro: põe no terreiro as cópias de quem mora ali quando chega gente e as recolhe quando não há
 * ninguém olhando. De dia elas passeiam sozinhas, com os objetivos de qualquer galeto. O resto é ensaiado aqui:
 * <ol>
 * <li><b>fim da tarde</b>: os que cabem numa vara vêm para a frente do poleiro, dois ou três se encaram e estufam o peito, um
 * ganha, pula para o topo e canta; os outros se ajeitam embaixo, e quem é grande demais encosta no chão;</li>
 * <li><b>noite</b>: dormem cada um no seu lugar;</li>
 * <li><b>amanhecer</b>: todos descem, e o do topo por último, depois de cantar.</li>
 * </ol>
 * Quando há uma Rinha por perto, quem está no lugar da arena sai dela. Quem tem trabalho passa o dia na {@link Lida}; os que gostam da
 * noite passam a noite nela também, e a disputa e as varas ficam para os outros.
 */
public final class PoleiroVida {
	/** O que o terreiro inteiro está fazendo. */
	private enum Cena { SOLTOS, CHAMANDO, ENCARANDO, SUBINDO, DORMINDO, DESCENDO }

	/** O que um morador está fazendo. SOLTO = por conta própria; EMPRESTADO = de uma {@link Folia}; nos outros, quem manda é o poleiro. */
	private enum Passo { SOLTO, INDO, ESPERANDO, PULANDO, POUSADO, FUGINDO, ASSISTINDO, EMPRESTADO }

	/** Uns pegam no sono antes dos outros, dentro deste tempo. */
	private static final int COCHILO = 160;
	private static final int PULO = 15, CAMINHO = 320, FUGA = 50;
	/** Mais longe do poleiro do que isto, volta-se correndo, a tantos blocos por segundo; e quanto o prazo passa da conta do passo de cada um. */
	private static final double LONGE_DE_CASA = 10, CORRENDO = 2.6, FOLGA = 1.6;
	/** Um caminho a pé acaba no bloco vizinho do lugar: daqui em diante vai-se em linha reta. E a maior volta que se dá para chegar. */
	private static final double CHEGOU = 2.4;
	private static final int VOLTA = 48;
	/** Raio da arena de uma Rinha com a arquibancada, e a distância em que a Rinha interessa a quem mora aqui. */
	private static final double ARENA = 9, RINHA_PERTO = 34;
	/** Do poleiro ao meio da roda da disputa. */
	private static final double AO_PALCO = 2.4;

	/**
	 * Quanto espaço se guarda dos outros (vezes a soma das duas larguras) e das varas de baixo, e o passo da procura.
	 * De pé é de passagem; deitado é a noite inteira, com asa e rabo passando do corpo: com menos, um dorme dentro do outro.
	 */
	private enum Folga {
		DE_PE(0.62, 0.6, 0.6), DEITADO(0.95, 0.8, 0.4);

		final double entreDois, dasVaras, passo;

		Folga(double entreDois, double dasVaras, double passo) {
			this.entreDois = entreDois;
			this.dasVaras = dasVaras;
			this.passo = passo;
		}
	}

	private final PoleiroMemoria casa;
	private final Map<UUID, Morador> moradores = new LinkedHashMap<>();
	/** O meio de cada arena perto daqui, pelo jogador que está nela. */
	private final Map<UUID, Vec3> arenas = new HashMap<>();
	private Cena cena = Cena.SOLTOS;
	private long desde;
	private boolean comGente, disputa;
	/** Quem disputa ou pousa nas varas hoje, do vencedor para baixo, e a vara de cada um. */
	private List<UUID> naVara = List.of();
	private List<Integer> varas = List.of();
	private final Saudade saudade;
	private final Danca danca;
	private final Lida lida;
	private final List<Folia> folias;

	PoleiroVida(PoleiroMemoria casa) {
		this.casa = casa;
		this.saudade = new Saudade(casa);
		this.danca = new Danca(casa);
		this.lida = new Lida(casa);
		this.folias = List.of(saudade, danca, lida); // a lida por último: ela só fica com quem a festa e a dança não quiseram
	}

	private static final class Morador {
		final UUID id;
		@Nullable GaloEntity corpo;
		Passo passo = Passo.SOLTO;
		Vec3 alvo = Vec3.ZERO, saida = Vec3.ZERO;
		float giro;
		long desde, prazo;
		/** Vara em que está ou para onde pula (−1 = chão). */
		int vara = -1;
		/** Quando fecha os olhos (0 = não vai dormir agora). */
		long dorme;
		/** Vai ganhar outro lugar agora: onde ele está não atrapalha quem escolhe antes. */
		boolean deSaida;
		/** Gosta da noite e tem trabalho: não vai para as varas nem para o chão ao anoitecer. */
		boolean varaANoite;

		Morador(UUID id) {
			this.id = id;
		}
	}

	// ---------------------------------------------------------------- para quem está de fora

	/** De quem é esta cópia (null = não mora aqui). */
	public @Nullable Guardado quemE(GaloEntity galeto) {
		for (Morador m : moradores.values())
			if (m.corpo == galeto)
				return retrato(m.id);
		return null;
	}

	@Nullable UUID dono() {
		return casa.dono();
	}

	Saudade saudade() {
		return saudade;
	}

	Danca danca() {
		return danca;
	}

	Lida lida() {
		return lida;
	}

	/** Os terreiros que se encontram com este, e ele mesmo: quem tem muitos moradores põe os poleiros lado a lado. */
	List<PoleiroVida> vizinhos(ServerLevel mundo) {
		return Moradores.terreiros(mundo).filter(v -> v.centro().closerThan(centro(), 2 * PoleiroRegras.N.raio() + 4)).toList();
	}

	public List<GaloEntity> corpos() {
		return moradores.values().stream().map(m -> m.corpo).filter(Objects::nonNull).toList();
	}

	@Override
	public String toString() {
		return cena + " " + moradores.values().stream().filter(m -> m.corpo != null).map(m -> m.corpo.especie() + "=" + m.passo
				+ (m.vara >= 0 ? m.vara : "") + (m.corpo.isDormindo() ? "z" : "")).collect(Collectors.joining(" ")) + (lida.temGente() ? " | lida: " + lida : "");
	}

	private @Nullable Guardado retrato(UUID id) {
		for (Guardado g : casa.retratos())
			if (g.id().equals(id))
				return g;
		return null;
	}

	/** De dia, sem Rinha por perto: cada um faz o que quer. */
	private boolean soltos() {
		return cena == Cena.SOLTOS && arenas.isEmpty();
	}

	/** Quem está à toa e pode entrar numa {@link Folia}: ninguém, se é hora de dormir ou se há Rinha por perto. */
	List<GaloEntity> aToa() {
		return soltos() ? livres() : List.of();
	}

	/** Alguém ouviria a música agora? */
	boolean ouve() {
		return soltos() && (lida.temGente() || !livres().isEmpty());
	}

	/** Quem pode ir para a lida: os que estão à toa de dia e, de noite, só os que passam a noite acordados. */
	List<GaloEntity> livres() {
		return !arenas.isEmpty() ? List.of() : moradores.values().stream()
				.filter(m -> m.corpo != null && !m.corpo.isRemoved() && m.passo == Passo.SOLTO && (cena == Cena.SOLTOS || m.varaANoite)).map(m -> m.corpo).toList();
	}

	/** Empresta este morador a uma {@link Folia}: ele para de passear e só faz o que ela mandar. False se ele não está {@link #livres livre}. */
	public boolean emprestar(GaloEntity galeto) {
		if (!livres().contains(galeto))
			return false;
		moradores.values().stream().filter(m -> m.corpo == galeto).forEach(m -> m.passo = Passo.EMPRESTADO);
		galeto.guiar(true);
		galeto.getNavigation().stop();
		return true;
	}

	/** Ele ainda é da folia? Não, se o poleiro o tomou de volta ou se ele saiu do mundo. */
	public boolean emprestado(GaloEntity galeto) {
		return moradores.values().stream().anyMatch(m -> m.corpo == galeto && m.passo == Passo.EMPRESTADO && !galeto.isRemoved());
	}

	/** A folia acabou para este: ele volta a passear por conta própria. */
	public void devolver(GaloEntity galeto) {
		moradores.values().stream().filter(m -> m.corpo == galeto && m.passo == Passo.EMPRESTADO).forEach(PoleiroVida::soltar);
	}

	/** O poleiro precisa de todos agora: acaba qualquer folia. Ao anoitecer, quem vara a noite continua na lida. */
	private void tomarDeVolta(boolean anoiteceu) {
		for (Morador m : moradores.values())
			if (m.passo == Passo.EMPRESTADO && m.corpo != null && !(anoiteceu && m.varaANoite && lida.tem(m.corpo)))
				soltar(m);
		folias.forEach(Folia::interromper);
	}

	/** Ninguém por perto, ou o poleiro acabou: todos saem do mundo. */
	void recolher() {
		tomarDeVolta(false);
		for (Morador m : moradores.values())
			sumir(m, casa.isRemoved() && comGente);
		moradores.clear();
		arenas.clear();
		cena = Cena.SOLTOS;
		comGente = false;
	}

	// ---------------------------------------------------------------- a cada tick

	void tick(ServerLevel mundo) {
		final long agora = mundo.getGameTime();
		if ((agora + casa.getBlockPos().hashCode()) % 10 == 0) {
			saudade.anotar(mundo);
			final double longe = comGente ? PoleiroRegras.N.somem() : PoleiroRegras.N.aparecem();
			final boolean tem = !casa.retratos().isEmpty() || !moradores.isEmpty();
			if (!tem || mundo.players().stream().noneMatch(p -> p.position().closerThan(centro(), longe))) {
				if (comGente)
					recolher();
				return;
			}
			final boolean chegou = !comGente;
			comGente = true;
			olharRinhas(mundo);
			completar(mundo, chegou);
		}
		if (!comGente)
			return;
		dirigir(mundo, agora);
		folias.forEach(f -> f.tick(mundo, this, agora));
		for (Morador m : moradores.values())
			if (m.corpo != null)
				mover(mundo, m, agora);
		if (agora % 10 == 0)
			separar(mundo);
		if (agora % 5 == 0)
			for (Morador m : moradores.values())
				if (m.corpo != null && !m.corpo.isVehicle() && !m.corpo.isPassenger() && entalado(mundo, m.corpo))
					desentalar(mundo, m.corpo);
	}

	/** Puseram um bloco inteiro onde ele está? */
	private static boolean entalado(ServerLevel mundo, GaloEntity c) {
		final double folga = Math.min(0.2, c.getBbWidth() / 4);
		return BlockPos.betweenClosedStream(c.getBoundingBox().deflate(folga, 0.1, folga)).anyMatch(p -> mundo.getBlockState(p).isSuffocating(mundo, p));
	}

	/** Pula para o chão livre mais perto. */
	private static void desentalar(ServerLevel mundo, GaloEntity c) {
		for (double r = 1; r <= 5; r += 0.5)
			for (int i = 0; i < 12; i++) {
				final Vec3 la = chao(mundo, c.position().add(r * Math.cos(i * Math.PI / 6), 0, r * Math.sin(i * Math.PI / 6)), c.getBbWidth(), c.getBbHeight());
				if (la != null) {
					comPenas(mundo, c, la);
					return;
				}
			}
	}

	private BlockState estado() {
		return casa.getBlockState();
	}

	public Vec3 centro() {
		return Vec3.atBottomCenterOf(casa.getBlockPos());
	}

	private Direction frente() {
		return estado().getValue(BlocoDoTerreiro.FACING);
	}

	private float giroDaFrente() {
		return frente().toYRot();
	}

	private static long tempo(ServerLevel mundo) {
		return mundo.getDayTime();
	}

	private void cena(Cena nova, long agora) {
		cena = nova;
		desde = agora;
	}

	// ---------------------------------------------------------------- quem está no terreiro

	/** Quem está com o dono aqui por perto: no braço, de montaria, na Rinha dele ou saindo do ovo. Ninguém aparece em dois lugares. */
	private Set<UUID> comODono(ServerLevel mundo) {
		if (casa.dono() == null || !(mundo.getPlayerByUUID(casa.dono()) instanceof ServerPlayer dono) || !dono.position().closerThan(centro(), PoleiroRegras.N.somem()))
			return Set.of();
		final Set<UUID> ids = GerenciadorRinhas.levados(dono);
		if (ColoEMontaria.quemEstaFora(dono) != null)
			ids.add(ColoEMontaria.quemEstaFora(dono));
		ids.addAll(br.galetocraft.ninho.Choca.naCena(dono));
		return ids;
	}

	/** Quem anda para a um palmo do lugar marcado: ele se ajeita até lá, para não dormir encostado no vizinho. Diz se já está no lugar. */
	private static boolean acomodar(GaloEntity c, Vec3 alvo) {
		final Vec3 falta = new Vec3(alvo.x - c.getX(), 0, alvo.z - c.getZ());
		final double quanto = falta.horizontalDistance();
		if (quanto <= 0.02 || quanto >= 0.6)
			return true;
		final Vec3 passo = falta.scale(Math.min(1, 0.04 / quanto));
		c.setPos(c.getX() + passo.x, c.getY(), c.getZ() + passo.z);
		return false;
	}

	/** Tira quem não mora mais aqui ou saiu com o dono, traz quem falta e acerta nível e apelido de quem mudou. */
	private void completar(ServerLevel mundo, boolean chegouGente) {
		final Set<UUID> fora = comODono(mundo);
		moradores.values().removeIf(m -> {
			if (retrato(m.id) != null && !fora.contains(m.id))
				return false;
			sumir(m, true);
			return true;
		});
		// quem chega já de noite encontra todo mundo dormindo no lugar
		final boolean jaDormem = chegouGente && PoleiroRegras.hora(mundo) != Hora.DIA && !PoleiroRegras.daTempoDeDisputar(tempo(mundo));
		for (Guardado g : casa.retratos()) {
			if (fora.contains(g.id()))
				continue;
			final Morador m = moradores.computeIfAbsent(g.id(), Morador::new);
			if (m.corpo != null && m.corpo.isRemoved())
				m.corpo = null;
			if (m.corpo != null && !m.corpo.especie().equals(g.especie()))
				sumir(m, true); // evoluiu: volta crescido
			if (m.corpo != null) {
				if (m.corpo.individuo().nivel() != g.individuo().nivel())
					m.corpo.definirIndividuo(g.individuo().copia());
				if (!Apelidos.nome(g).equals(m.corpo.getCustomName()))
					m.corpo.setCustomName(Apelidos.nome(g));
			} else if (arenas.isEmpty()) {
				chegar(mundo, m, g, !chegouGente);
			}
		}
		filhotes(mundo);
		olharANoite(mundo, jaDormem);
		if (jaDormem && arenas.isEmpty()) {
			escolherVaras(mundo);
			final List<Morador> chao = noChao();
			naVara().forEach(m -> acomodar(mundo, m));
			chao.forEach(m -> acomodar(mundo, m));
			cena(Cena.DORMINDO, mundo.getGameTime());
		}
	}

	/** Quem nasceu há pouco e tem a mãe morando aqui anda atrás dela. Se ela saiu com o dono, ele espera em casa. */
	private void filhotes(ServerLevel mundo) {
		for (Morador m : moradores.values()) {
			final Guardado g = m.corpo == null ? null : retrato(m.id);
			if (g == null)
				continue;
			final Morador mae = NinhoRegras.filhotinho(g, mundo.getDayCount()) ? moradores.get(g.linhagem().pais().getFirst()) : null;
			m.corpo.seguir(mae == null ? null : mae.corpo);
		}
	}

	/** Quem gosta da noite pode ganhar ou perder o trabalho no meio dela: aí se levanta, ou vai dormir como os outros. */
	private void olharANoite(ServerLevel mundo, boolean chegando) {
		for (Morador m : moradores.values()) {
			if (m.corpo == null)
				continue;
			m.varaANoite = lida.ficaDePe(m.id, m.corpo.especie());
			if (chegando || cena == Cena.SOLTOS || cena == Cena.DESCENDO || !arenas.isEmpty())
				continue;
			if (m.varaANoite && (m.passo == Passo.INDO || m.passo == Passo.ESPERANDO)) {
				soltar(m);
			} else if (m.varaANoite && m.passo == Passo.POUSADO) {
				acordar(m);
				descerDaVara(mundo, m, mundo.getGameTime());
			} else if (!m.varaANoite && m.passo == Passo.SOLTO) {
				encostar(mundo, m);
			}
		}
	}

	/** Um morador aparece no terreiro; à vista de alguém, com um sopro de penas e um canto. */
	private void chegar(ServerLevel mundo, Morador m, Guardado g, boolean aVista) {
		final var tipo = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(br.galetocraft.GaletocraftMod.id(g.especie()));
		final boolean dormem = cena != Cena.SOLTOS && cena != Cena.DESCENDO || PoleiroRegras.hora(mundo) != Hora.DIA;
		final Vec3 noPosto = aVista || dormem && !casa.turma().varaANoite(g.id(), g.especie()) ? null : lida.nasce(mundo, m.id, tipo.getWidth(), tipo.getHeight());
		final Vec3 onde = noPosto != null ? noPosto
				: lugarNoChao(mundo, centro(), 1.2 + tipo.getWidth() / 2, aVista ? 4 : 8, tipo.getWidth(), tipo.getHeight(), mundo.getRandom().nextInt(360), m);
		if (onde == null)
			return; // sem lugar agora: tenta de novo daqui a pouco
		final GaloEntity c = GaloEntity.porCopia(mundo, g, Papel.MORADOR, onde, giroDaFrente());
		if (c == null)
			return;
		c.setInvulnerable(true);
		c.setCustomName(Apelidos.nome(g));
		c.setHomeTo(casa.getBlockPos(), PoleiroRegras.N.raio());
		// nem água, nem fogo, nem porta aberta: o terreiro deles é do lado de fora
		for (PathType t : new PathType[] { PathType.WATER, PathType.WATER_BORDER, PathType.DOOR_OPEN, PathType.WALKABLE_DOOR, PathType.DANGER_FIRE, PathType.DAMAGE_FIRE,
				PathType.DANGER_OTHER, PathType.TRAPDOOR, PathType.DANGER_TRAPDOOR, PathType.RAIL })
			c.setPathfindingMalus(t, -1);
		m.corpo = c;
		m.vara = -1;
		m.dorme = 0;
		soltar(m);
		if (aVista) {
			sopro(mundo, c);
			c.cantar();
		}
		// chegou com os outros já deitados (ou disputando): procura um canto para passar a noite
		m.varaANoite = lida.ficaDePe(g.id(), g.especie());
		if (cena != Cena.SOLTOS && cena != Cena.DESCENDO && !m.varaANoite)
			encostar(mundo, m);
	}

	private void sumir(Morador m, boolean aVista) {
		if (m.corpo != null && !m.corpo.isRemoved()) {
			if (aVista && m.corpo.level() instanceof ServerLevel mundo)
				sopro(mundo, m.corpo);
			m.corpo.discard();
		}
		m.corpo = null;
		m.vara = -1;
	}

	/** Um tufo de poeira com umas penas da cor dele. */
	public static void sopro(ServerLevel mundo, GaloEntity c) {
		mundo.sendParticles(Miudos.NUVEM, c.getX(), c.getY(0.4), c.getZ(), 8, c.getBbWidth() * 0.4, 0.25, c.getBbWidth() * 0.4, 0.02);
		penas(mundo, c, 5);
	}

	/** Não há caminho a pé: vai de um pulo só, com penas aqui e lá. */
	public static void comPenas(ServerLevel mundo, GaloEntity c, Vec3 para) {
		sopro(mundo, c);
		c.getNavigation().stop();
		c.snapTo(para.x, para.y, para.z, c.getYRot(), 0);
		c.setDeltaMovement(Vec3.ZERO);
		sopro(mundo, c);
	}

	/** Um punhado do chão em que ele está voa em volta dele: o banho de poeira. */
	static void poeira(ServerLevel mundo, GaloEntity c) {
		final BlockState chao = c.getBlockStateOn();
		if (!chao.isAir())
			mundo.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, chao), c.getX(), c.getY() + 0.15, c.getZ(), 6, c.getBbWidth() * 0.45, 0.1, c.getBbWidth() * 0.45, 0.08);
	}

	public static void penas(ServerLevel mundo, GaloEntity c, int quantas) {
		final var cores = c.clipes().penas();
		for (int i = 0; i < quantas; i++)
			mundo.sendParticles(ParticulasRinha.pena(cores.get(mundo.getRandom().nextInt(cores.size()))), c.getX(), c.getY(0.6), c.getZ(), 1,
					c.getBbWidth() * 0.4, 0.2, c.getBbWidth() * 0.4, 0.06);
	}

	// ---------------------------------------------------------------- a cena

	private void dirigir(ServerLevel mundo, long agora) {
		final Hora hora = PoleiroRegras.hora(mundo);
		final long t = agora - desde;
		switch (cena) {
			case SOLTOS -> {
				if (hora != Hora.DIA && arenas.isEmpty() && moradores.values().stream().anyMatch(m -> m.corpo != null))
					chamar(mundo, agora);
			}
			case CHAMANDO -> {
				if (hora == Hora.DIA)
					cena(Cena.DESCENDO, agora);
				else if (naVara().stream().allMatch(m -> m.passo == Passo.ESPERANDO))
					cena(disputa && naVara().size() > 1 ? Cena.ENCARANDO : Cena.SUBINDO, agora);
			}
			case ENCARANDO -> encarar(mundo, t, agora);
			case SUBINDO -> subir(mundo, hora, t, agora);
			case DORMINDO -> {
				if (hora == Hora.DIA)
					cena(Cena.DESCENDO, agora);
				else if (hora == Hora.NOITE) // alguém mexeu no relógio: a hora de dormir já é agora
					for (Morador m : moradores.values())
						if (m.dorme > agora + COCHILO)
							m.dorme = agora + mundo.getRandom().nextInt(COCHILO);
			}
			case DESCENDO -> descer(mundo, t, agora);
		}
	}

	private List<Morador> naVara() {
		return naVara.stream().map(moradores::get).filter(m -> m != null && m.corpo != null).toList();
	}

	/** Quem fica em que vara hoje. */
	private void escolherVaras(ServerLevel mundo) {
		varas = new ArrayList<>();
		for (int v = PoleiroRegras.VARAS - 1; v >= 0; v--)
			if (varaLivre(mundo, v))
				varas.add(v);
		naVara = PoleiroRegras.naVara(moradores.values().stream()
				.filter(m -> m.corpo != null && !m.varaANoite && PoleiroRegras.cabeNaVara(m.corpo.getBbWidth(), m.corpo.getBbHeight()))
				.map(m -> m.id).toList(), PoleiroRegras.dia(tempo(mundo)), varas.size());
	}

	/** O lugar da vara tem espaço para um galeto (nenhum bloco em volta tomou o lugar dela)? */
	private boolean varaLivre(ServerLevel mundo, int vara) {
		final BlockPos pes = BlockPos.containing(pouso(vara).add(0, 0.1, 0));
		for (BlockPos p : new BlockPos[] { pes, pes.above() })
			if (!mundo.getBlockState(p).is(PoleiroBlock.POLEIRO) && !mundo.getBlockState(p).getCollisionShape(mundo, p).isEmpty())
				return false;
		return true;
	}

	private Vec3 pouso(int vara) {
		return PoleiroBlock.pouso(casa.getBlockPos(), estado(), vara);
	}

	/** A vara de quem vai para uma (−1 = chão). */
	private int varaDe(Morador m) {
		final int i = naVara.indexOf(m.id);
		return i < 0 ? -1 : varas.get(i);
	}

	/** Fim da tarde: cada um vai para o seu lugar. Os das varas, para a roda na frente do poleiro; os outros, para perto dele. */
	private void chamar(ServerLevel mundo, long agora) {
		tomarDeVolta(true);
		escolherVaras(mundo);
		disputa = PoleiroRegras.daTempoDeDisputar(tempo(mundo));
		final List<Morador> roda = naVara();
		final Vec3 frente = Vec3.atLowerCornerOf(frente().getUnitVec3i()), lado = new Vec3(-frente.z, 0, frente.x), meio = centro().add(frente.scale(AO_PALCO));
		final double r = 0.4 + roda.stream().mapToDouble(m -> m.corpo.getBbWidth()).max().orElse(0) * 0.75;
		for (int i = 0; i < roda.size(); i++) {
			final Morador m = roda.get(i);
			// de lado para quem olha o poleiro de frente; o terceiro, entre eles e o poleiro
			final Vec3 quer = roda.size() == 1 ? meio : meio.add(i == 0 ? lado.scale(r) : i == 1 ? lado.scale(-r) : frente.scale(-r * 0.9));
			Vec3 vai = chao(mundo, quer, m.corpo.getBbWidth(), m.corpo.getBbHeight());
			if (vai == null)
				vai = lugarNoChao(mundo, centro(), 1.2, 5, m.corpo.getBbWidth(), m.corpo.getBbHeight(), (int) giroDaFrente(), m);
			if (vai == null)
				vai = m.corpo.position();
			ir(m, vai, roda.size() == 1 ? giroPara(vai, centro()) : giroPara(vai, meio), agora);
		}
		noChao().forEach(m -> encostar(mundo, m));
		cena(Cena.CHAMANDO, agora);
	}

	/** Quem fica no chão hoje, já de saída de onde está. */
	private List<Morador> noChao() {
		return deSaida(m -> m.corpo != null && !m.varaANoite && varaDe(m) < 0);
	}

	/** Estes vão ganhar outro lugar agora, do maior para o menor: os pequenos cabem entre os grandes. */
	private List<Morador> deSaida(Predicate<Morador> quais) {
		final List<Morador> l = moradores.values().stream().filter(quais).sorted(Comparator.comparingDouble((Morador m) -> m.corpo.getBbWidth()).reversed()).toList();
		l.forEach(m -> m.deSaida = true);
		return l;
	}

	/** Um lugar no chão, encostado no poleiro, para passar a noite. É aqui que os ninhos vão entrar um dia. */
	private void encostar(ServerLevel mundo, Morador m) {
		final Vec3 onde = lugarParaDormir(mundo, m);
		final long agora = mundo.getGameTime();
		ir(m, onde, giroDeDormir(mundo, onde), agora);
		m.dorme = agora + 200 + mundo.getRandom().nextInt(200);
	}

	private Vec3 lugarParaDormir(ServerLevel mundo, Morador m) {
		m.deSaida = false;
		// atrás e dos lados, porque a frente é da disputa. Só sem lugar é que serve qualquer um
		final double w = m.corpo.getBbWidth();
		Vec3 onde = null;
		for (int rumos : new int[] { 7, 9, 12 })
			if (onde == null)
				onde = lugarNoChao(mundo, centro(), 1.1 + w * 0.8, 7, w, m.corpo.getBbHeight(), (int) giroDaFrente() + 180, rumos, m, Folga.DEITADO);
		return onde == null ? m.corpo.position() : onde;
	}

	/** Dormem em roda, de cara para o poleiro: o rabo fica para fora, onde há espaço. */
	private float giroDeDormir(ServerLevel mundo, Vec3 onde) {
		return giroPara(onde, centro()) + mundo.getRandom().nextInt(41) - 20;
	}

	/** Dois ou três frente a frente: um de cada vez estufa o peito, depois todos juntos, e o vencedor mais uma vez. */
	private void encarar(ServerLevel mundo, long t, long agora) {
		final List<Morador> roda = naVara();
		final int vez = 28, juntos = 14 + vez * roda.size(), fim = juntos + 40, acaba = fim + 34;
		if (roda.size() < 2 || t >= acaba || PoleiroRegras.hora(mundo) == Hora.DIA) {
			roda.forEach(m -> m.corpo.setAggressive(false));
			cena(Cena.SUBINDO, agora);
			return;
		}
		if (t == 1)
			roda.forEach(m -> m.corpo.setAggressive(true));
		for (int i = 0; i < roda.size(); i++) {
			final GaloEntity c = roda.get(i).corpo;
			if (t == 14 + (long) vez * i || t == juntos) {
				c.tocar(GaloEntity.EXIBIR);
				if (t != juntos || i == 0)
					Vozes.tocar(Vozes.Som.CHAMADO, mundo, c, c.especie(), 0.6f);
			}
			// o encontrão: um pulinho para a frente, e voam penas
			if (t == juntos + 12) {
				c.setDeltaMovement(c.getLookAngle().multiply(1, 0, 1).normalize().scale(0.13).add(0, 0.22, 0));
				c.needsSync = true;
				penas(mundo, c, 4);
			}
			// quem perdeu desiste: baixa a guarda e se sacode; quem ganhou se exibe de novo
			if (t == fim) {
				if (i == 0)
					c.tocar(GaloEntity.EXIBIR);
				else {
					c.setAggressive(false);
					c.tocar("sacudir");
				}
			}
		}
	}

	/** O vencedor pula para o topo e canta; os outros se ajeitam nas varas de baixo. */
	private void subir(ServerLevel mundo, Hora hora, long t, long agora) {
		final List<Morador> roda = naVara();
		for (int i = 0; i < roda.size(); i++) {
			final Morador m = roda.get(i);
			if (t == (i == 0 ? 2 : 30 + 26L * i))
				pular(mundo, m, pouso(varaDe(m)), varaDe(m), agora);
			if (i == 0 && t == PULO + 8)
				m.corpo.cantar();
		}
		if (t < 140)
			return;
		final long sono = agora + Math.max(0, PoleiroRegras.N.dormir() - Math.floorMod(tempo(mundo), 24000L));
		for (Morador m : moradores.values())
			if (m.corpo != null && !m.varaANoite)
				m.dorme = (hora == Hora.TARDE ? sono : agora) + mundo.getRandom().nextInt(COCHILO);
		cena(Cena.DORMINDO, agora);
	}

	/** De manhã: abrem os olhos e um a um voltam para o chão. O do topo fica: é o último da fila de cantos ({@link FilaDeCantos}). */
	private void descer(ServerLevel mundo, long t, long agora) {
		int i = 0;
		boolean alguem = false;
		for (Morador m : moradores.values()) {
			if (m.corpo == null || m.passo == Passo.EMPRESTADO)
				continue;
			final boolean noTopo = m.passo == Passo.POUSADO && !naVara.isEmpty() && m.id.equals(naVara.getFirst());
			final int vez = noTopo ? 0 : 10 + 9 * i++;
			if (t >= vez && (m.dorme > 0 || m.corpo.isDormindo()))
				acordar(m);
			if (m.passo == Passo.POUSADO && (noTopo ? !FilaDeCantos.segura(m.corpo, t) && t >= 90 : t >= vez + 40)) {
				descerDaVara(mundo, m, agora);
			} else if (m.passo == Passo.ESPERANDO && t >= vez + 30 || m.passo == Passo.INDO) {
				acordar(m);
				soltar(m);
			}
			alguem |= m.passo != Passo.SOLTO;
		}
		if (!alguem || t > 900) {
			for (Morador m : moradores.values())
				if (m.corpo != null && m.passo == Passo.POUSADO)
					sumir(m, true); // sem chão para descer: volta de outro lugar
			naVara = List.of();
			cena(Cena.SOLTOS, agora);
		}
	}

	private void descerDaVara(ServerLevel mundo, Morador m, long agora) {
		final Vec3 meio = centro().add(Vec3.atLowerCornerOf(frente().getUnitVec3i()).scale(1.2));
		final Vec3 chao = lugarNoChao(mundo, meio, 0.8, 5, m.corpo.getBbWidth(), m.corpo.getBbHeight(), (int) giroDaFrente(), m);
		pular(mundo, m, chao == null ? meio : chao, -1, agora);
	}

	/** Já dormindo, no lugar de cada um (gente que chega de noite). */
	private void acomodar(ServerLevel mundo, Morador m) {
		m.vara = varaDe(m);
		m.alvo = m.vara >= 0 ? pouso(m.vara) : lugarParaDormir(mundo, m);
		m.giro = m.vara >= 0 ? giroDaFrente() : giroDeDormir(mundo, m.alvo);
		m.passo = m.vara >= 0 ? Passo.POUSADO : Passo.ESPERANDO;
		m.corpo.guiar(true);
		m.corpo.snapTo(m.alvo.x, m.alvo.y, m.alvo.z, m.giro, 0);
		m.corpo.setDormindo(true);
	}

	private static void acordar(Morador m) {
		m.dorme = 0;
		m.corpo.setDormindo(false);
	}

	// ---------------------------------------------------------------- um morador

	private static void soltar(Morador m) {
		m.passo = Passo.SOLTO;
		m.vara = -1;
		acordar(m);
		m.corpo.setNoGravity(false);
		m.corpo.setAggressive(false);
		m.corpo.correr(false);
		m.corpo.guiar(false);
		Lida.passagens(m.corpo, false);
	}

	private static void ir(Morador m, Vec3 alvo, float giro, long agora) {
		m.passo = Passo.INDO;
		m.alvo = alvo;
		m.giro = giro;
		m.desde = agora;
		final double falta = alvo.subtract(m.corpo.position()).horizontalDistance(), andando = Math.min(falta, LONGE_DE_CASA);
		m.prazo = CAMINHO + (long) (FOLGA * (Math.max(0, andando - 6) * m.corpo.ticksPorBloco() + (falta - andando) * 20 / CORRENDO));
		m.corpo.guiar(true);
		m.corpo.getNavigation().stop();
		Lida.passagens(m.corpo, true); // o serviço pode ter acabado na beira do poço ou dentro de uma casa
	}

	private static void pular(ServerLevel mundo, Morador m, Vec3 para, int vara, long agora) {
		m.passo = Passo.PULANDO;
		m.vara = vara;
		m.saida = m.corpo.position();
		m.alvo = para;
		m.desde = agora;
		m.giro = giroPara(m.saida, para);
		m.corpo.guiar(true);
		m.corpo.setNoGravity(true);
		m.corpo.getNavigation().stop();
		mundo.playSound(null, m.saida.x, m.saida.y, m.saida.z, SoundEvents.PARROT_FLY, SoundSource.NEUTRAL, 0.5f, Vozes.tom(m.corpo.especie()));
		penas(mundo, m.corpo, 3);
	}

	private void mover(ServerLevel mundo, Morador m, long agora) {
		final GaloEntity c = m.corpo;
		if (c.isRemoved())
			return; // completar() traz outro
		final long t = agora - m.desde;
		switch (m.passo) {
			case SOLTO -> {
				if (agora % 20 == 0)
					resgatar(mundo, m);
			}
			case INDO -> {
				final double falta = m.alvo.subtract(c.position()).horizontalDistance();
				final boolean corre = falta > LONGE_DE_CASA; // quem trabalha longe volta correndo, para não chegar no meio da noite
				c.correr(corre);
				final double passo = corre ? c.modPara(CORRENDO) : c.modPasseio();
				if (falta < 0.25 || t > m.prazo) {
					c.getNavigation().stop();
					c.correr(false);
					if (falta >= 0.6) // cerca, muro, degrau: não achou caminho
						comPenas(mundo, c, m.alvo);
					Lida.passagens(c, false);
					m.passo = Passo.ESPERANDO;
				} else if (falta < 1.6 || falta < CHEGOU && c.getNavigation().isDone()) {
					c.getNavigation().stop();
					c.getMoveControl().setWantedPosition(m.alvo.x, m.alvo.y, m.alvo.z, passo);
				} else if (c.getNavigation().isDone() && t % 10 == 0) {
					c.getNavigation().setRequiredPathLength(VOLTA);
					c.getNavigation().moveTo(m.alvo.x, m.alvo.y, m.alvo.z, passo);
				} else
					c.getNavigation().setSpeedModifier(passo);
			}
			case ESPERANDO -> {
				virar(c, m.giro);
				if (acomodar(c, m.alvo)) // só deita depois de chegar ao lugar dele
					cochilar(m, agora);
			}
			case PULANDO -> {
				final double f = Math.min(1, t / (double) PULO), alto = Math.max(0.5, 0.9 - (m.alvo.y - m.saida.y) * 0.2);
				final Vec3 p = m.saida.lerp(m.alvo, f);
				c.setPos(p.x, p.y + Math.sin(Math.PI * f) * alto, p.z);
				c.setDeltaMovement(Vec3.ZERO);
				c.resetFallDistance();
				c.needsSync = true;
				virar(c, f < 0.8 ? m.giro : giroDaFrente());
				if (f >= 1) {
					mundo.playSound(null, c.getX(), c.getY(), c.getZ(), SoundEvents.CHICKEN_STEP, SoundSource.NEUTRAL, 0.5f, 0.8f);
					m.giro = giroDaFrente();
					if (m.vara >= 0)
						m.passo = Passo.POUSADO;
					else
						soltar(m);
				}
			}
			case POUSADO -> {
				c.setNoGravity(true);
				c.setPos(m.alvo);
				c.setDeltaMovement(Vec3.ZERO);
				virar(c, m.giro);
				cochilar(m, agora);
			}
			case FUGINDO -> {
				if (!naArena(c.position()) || t > FUGA) {
					if (naArena(c.position()))
						sumir(m, true); // não deu tempo de sair a pé: volta quando a Rinha acabar
					else
						m.passo = Passo.ASSISTINDO;
				} else if (c.getNavigation().isDone())
					c.getNavigation().moveTo(m.alvo.x, m.alvo.y, m.alvo.z, GaloEntity.MOD_PERSEGUIR);
			}
			case ASSISTINDO -> {
				c.getNavigation().stop();
				arenas.values().stream().findFirst().ifPresent(v -> c.getLookControl().setLookAt(v.x, v.y + 1, v.z));
			}
			case EMPRESTADO -> {} // quem o move é a folia
		}
	}

	private static void cochilar(Morador m, long agora) {
		if (m.dorme > 0 && agora >= m.dorme) {
			m.dorme = 0;
			m.corpo.setDormindo(true);
		}
	}

	/** Vira o corpo inteiro aos poucos. */
	public static void virar(GaloEntity c, float giro) {
		final float g = Mth.approachDegrees(c.getYRot(), giro, 14);
		c.setYRot(g);
		c.setYBodyRot(g);
		if (!c.isDormindo() && Math.abs(Mth.degreesDifference(c.getYHeadRot(), g)) > 40 || c.isDormindo() || c.isAggressive())
			c.setYHeadRot(g);
	}

	public static float giroPara(Vec3 de, Vec3 para) {
		return (float) (Math.toDegrees(Math.atan2(para.z - de.z, para.x - de.x)) - 90);
	}

	/** Caiu na água, num buraco ou foi parar longe: volta para perto do poleiro. */
	private void resgatar(ServerLevel mundo, Morador m) {
		final GaloEntity c = m.corpo;
		final Vec3 d = c.position().subtract(centro());
		// quem volta de um posto longe vem andando: a base alcança mais que o passeio
		final double ate = Math.max(PoleiroRegras.N.raio(), casa.alcance());
		final boolean apertado = apertado(mundo, c);
		if (!c.isInWater() && !c.isInLava() && Math.abs(d.y) < 5 && d.horizontalDistance() < ate + 5 && !apertado && !presoNumBuraco(c, d.y))
			return;
		final Vec3 lado = apertado ? aoLado(mundo, c) : null;
		final Vec3 onde = lado != null ? lado : lugarNoChao(mundo, centro(), 1.2 + c.getBbWidth() / 2, 6, c.getBbWidth(), c.getBbHeight(), mundo.getRandom().nextInt(360), m);
		if (onde != null)
			comPenas(mundo, c, onde);
	}

	/** Puseram um bloco onde ele está? */
	static boolean apertado(ServerLevel mundo, GaloEntity c) {
		return !mundo.noBlockCollision(c, c.getBoundingBox().deflate(0.1));
	}

	/** O chão mais perto daqui em que o corpo dele cabe inteiro (null = não há a três blocos). */
	static @Nullable Vec3 aoLado(ServerLevel mundo, GaloEntity c) {
		for (double r = 0.3; r < 3.2; r += 0.35)
			for (int i = 0; i < 12; i++) {
				final double g = Math.toRadians(30 * i);
				final Vec3 p = chao(mundo, c.position().add(Math.cos(g) * r, 0, Math.sin(g) * r), c.getBbWidth(), c.getBbHeight());
				if (p != null)
					return p;
			}
		return null;
	}

	/** Está mais fundo que o poleiro e não acha por onde subir? */
	private boolean presoNumBuraco(GaloEntity c, double fundo) {
		if (fundo > -1.5 || !c.onGround())
			return false;
		final var volta = c.getNavigation().createPath(casa.getBlockPos(), 2);
		return volta == null || !volta.canReach();
	}

	/** Eles não se empurram: quem ficou dentro do outro dá um passinho para o lado (quem está numa {@link Folia} não sai do lugar dela). */
	private void separar(ServerLevel mundo) {
		final List<Morador> l = moradores.values().stream().filter(m -> m.corpo != null && (m.passo == Passo.SOLTO || m.passo == Passo.ASSISTINDO || m.passo == Passo.EMPRESTADO)).toList();
		for (int i = 0; i < l.size(); i++)
			for (int j = i + 1; j < l.size(); j++) {
				final GaloEntity a = l.get(i).corpo, b = l.get(j).corpo;
				final Vec3 d = a.position().subtract(b.position()).multiply(1, 0, 1);
				if (Math.abs(a.getY() - b.getY()) > 1.5 || d.length() > (a.getBbWidth() + b.getBbWidth()) * 0.6)
					continue;
				final Vec3 rumo = d.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : d.normalize();
				if (l.get(i).passo != Passo.EMPRESTADO)
					passinho(mundo, a, rumo);
				if (l.get(j).passo != Passo.EMPRESTADO)
					passinho(mundo, b, rumo.scale(-1));
			}
	}

	/** Um passinho neste rumo, se à frente dele há chão seco: ninguém é empurrado para dentro do poço ou da poça. */
	private static void passinho(ServerLevel mundo, GaloEntity c, Vec3 rumo) {
		if (chao(mundo, c.position().add(rumo.scale(c.getBbWidth() / 2 + 0.3)), 0.1, 0.1) != null)
			c.push(rumo.x * 0.12, 0, rumo.z * 0.12);
	}

	// ---------------------------------------------------------------- a Rinha por perto

	/** Acha as arenas de pé perto daqui e tira os moradores do lugar delas. */
	private void olharRinhas(ServerLevel mundo) {
		final Set<UUID> deAgora = new HashSet<>();
		for (ServerPlayer p : mundo.players())
			if (p.position().closerThan(centro(), RINHA_PERTO) && (GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p))) {
				deAgora.add(p.getUUID());
				arenas.computeIfAbsent(p.getUUID(), id -> meioDaArena(mundo, p));
			}
		final boolean havia = !arenas.isEmpty();
		arenas.keySet().retainAll(deAgora);
		if (arenas.isEmpty()) {
			if (!havia)
				return;
			// quem dormia no chão quando a Rinha interrompeu o amanhecer também levanta: ninguém mais o acordaria hoje
			final List<Morador> livres = deSaida(m -> m.corpo != null
					&& (m.passo == Passo.ASSISTINDO || m.passo == Passo.FUGINDO || cena == Cena.SOLTOS && m.passo != Passo.SOLTO));
			livres.forEach(PoleiroVida::soltar);
			// a noite continua: quem levantou para ver a Rinha volta para um canto e dorme
			if (cena == Cena.DORMINDO)
				livres.forEach(m -> encostar(mundo, m));
			return;
		}
		tomarDeVolta(false);
		// a disputa fica para depois da Rinha
		if (cena != Cena.SOLTOS && cena != Cena.DORMINDO)
			cena(Cena.SOLTOS, mundo.getGameTime());
		for (Morador m : moradores.values()) {
			if (m.corpo == null || m.passo == Passo.FUGINDO)
				continue;
			final boolean dentro = naArena(m.corpo.position()), quieto = m.passo == Passo.POUSADO || m.corpo.isDormindo();
			if (dentro)
				sair(mundo, m, quieto);
			else if (cena == Cena.SOLTOS && m.passo == Passo.POUSADO)
				sumir(m, true);
			else if (!quieto && m.passo != Passo.ASSISTINDO) {
				soltar(m);
				m.corpo.guiar(true);
				m.passo = Passo.ASSISTINDO;
			}
		}
	}

	/** O meio da roda: entre os dois galetos que lutam. */
	private static Vec3 meioDaArena(ServerLevel mundo, ServerPlayer p) {
		final List<GaloEntity> lutam = mundo.getEntitiesOfClass(GaloEntity.class, p.getBoundingBox().inflate(14), GaloEntity::emRinha);
		return lutam.isEmpty() ? p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(4))
				: lutam.stream().map(GaloEntity::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / lutam.size());
	}

	private boolean naArena(Vec3 p) {
		return arenas.values().stream().anyMatch(a -> a.subtract(p).horizontalDistance() < ARENA);
	}

	/** Corre para fora da roda; quem dormia ou não tem para onde ir some até a Rinha acabar. */
	private void sair(ServerLevel mundo, Morador m, boolean quieto) {
		if (!quieto) {
			final Vec3 a = arenas.values().stream().filter(v -> v.subtract(m.corpo.position()).horizontalDistance() < ARENA).findFirst().orElseThrow();
			final Vec3 d = m.corpo.position().subtract(a);
			final double rumo = Math.atan2(d.z, d.x);
			for (int graus : new int[] { 0, 35, -35, 70, -70 }) {
				final double g = rumo + Math.toRadians(graus);
				final Vec3 vai = chao(mundo, a.add(Math.cos(g) * (ARENA + 1.5), m.corpo.getY() - a.y, Math.sin(g) * (ARENA + 1.5)), m.corpo.getBbWidth(), m.corpo.getBbHeight());
				if (vai == null || naArena(vai) || vai.subtract(centro()).horizontalDistance() > PoleiroRegras.N.raio() + 4)
					continue;
				soltar(m);
				ir(m, vai, 0, mundo.getGameTime());
				m.passo = Passo.FUGINDO;
				return;
			}
		}
		sumir(m, true);
	}

	// ---------------------------------------------------------------- o chão

	/**
	 * Um lugar livre no chão em volta de um ponto, do mais perto para o mais longe, com vista livre para o poleiro (do mesmo
	 * lado da cerca e da parede) e longe do lugar dos outros. Null se não há.
	 *
	 * @param grau por onde começar a procurar, em graus de giro
	 * @param rumos quantos rumos tentar, abrindo de 30 em 30 graus para os dois lados (12 = a volta inteira)
	 */
	private @Nullable Vec3 lugarNoChao(ServerLevel mundo, Vec3 emVolta, double de, double ate, double largura, double altura, int grau, int rumos, Morador para,
			Folga folga) {
		final List<PoleiroVida> vizinhos = vizinhos(mundo);
		for (double r = de; r <= ate; r += folga.passo)
			for (int i = 0; i < rumos; i++) {
				// 0, +30, −30, +60, −60...
				final double g = Math.toRadians(grau + 90 + (i % 2 == 0 ? -15 * i : 15 * (i + 1)));
				final Vec3 p = chao(mundo, emVolta.add(Math.cos(g) * r, 0, Math.sin(g) * r), largura, altura);
				if (p != null && !naArena(p) && !emCimaDeCoisa(mundo, p) && vizinhos.stream().noneMatch(v -> v.tomado(p, largura, para, folga)) && aVista(mundo, p))
					return p;
			}
		return null;
	}

	private @Nullable Vec3 lugarNoChao(ServerLevel mundo, Vec3 emVolta, double de, double ate, double largura, double altura, int grau, Morador para) {
		return lugarNoChao(mundo, emVolta, de, ate, largura, altura, grau, 12, para, Folga.DE_PE);
	}

	/** Em cima de um banco, de uma cerca ou de um muro: cabe, mas não é chão. */
	private static boolean emCimaDeCoisa(ServerLevel mundo, Vec3 p) {
		final BlockPos b = BlockPos.containing(p.x, p.y + 0.01, p.z);
		return p.y - b.getY() < 0.01 && !Block.isFaceFull(mundo.getBlockState(b.below()).getCollisionShape(mundo, b.below()), Direction.UP);
	}

	/** Perto demais de outro morador, do lugar para onde ele vai ou das varas. */
	private boolean tomado(Vec3 p, double largura, Morador para, Folga folga) {
		for (Morador m : moradores.values()) {
			if (m == para || m.corpo == null || m.vara >= 0 || m.deSaida)
				continue;
			final Vec3 dele = m.passo == Passo.INDO || m.passo == Passo.ESPERANDO ? m.alvo : m.corpo.position();
			if (dele.subtract(p).horizontalDistance() < (largura + m.corpo.getBbWidth()) * folga.entreDois)
				return true;
		}
		for (int v = 0; v < PoleiroRegras.VARAS - 1; v++)
			if (pouso(v).subtract(p).horizontalDistance() < largura / 2 + folga.dasVaras)
				return true;
		return false;
	}

	/** Do mesmo lado da cerca e da parede que o poleiro. */
	boolean aVista(ServerLevel mundo, Vec3 p) {
		final Vec3 rumo = p.subtract(centro()).multiply(1, 0, 1).normalize();
		return mundo.clip(new ClipContext(centro().add(rumo.scale(0.85)).add(0, 0.9, 0), p.add(0, 0.6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()))
				.getType() == HitResult.Type.MISS;
	}

	/**
	 * O chão neste ponto, até um degrau acima ou abaixo: seco, firme, fora de porta e com espaço para ele. Tapete, laje, folha, terra
	 * arada e caminho de terra são chão; em cima de um posto ninguém fica. Null se não serve.
	 */
	public static @Nullable Vec3 chao(ServerLevel mundo, Vec3 p, double largura, double altura) {
		for (int dy : new int[] { 0, 1, -1 }) {
			final BlockPos b = BlockPos.containing(p.x, p.y + dy + 0.01, p.z);
			final double alto = mundo.getBlockFloorHeight(b);
			final Block bloco = mundo.getBlockState(b).getBlock();
			if (Double.isInfinite(alto) || alto > (bloco instanceof FarmBlock || bloco instanceof DirtPathBlock ? 0.95 : 0.6) || !mundo.getFluidState(b).isEmpty()
					|| !mundo.getFluidState(b.below()).isEmpty() || bloco instanceof DoorBlock || bloco instanceof PostoBlock)
				continue;
			final Vec3 v = new Vec3(p.x, b.getY() + alto, p.z);
			if (mundo.noCollision(AABB.ofSize(v.add(0, altura / 2 + 0.02, 0), largura, altura, largura)))
				return v;
		}
		return null;
	}
}
