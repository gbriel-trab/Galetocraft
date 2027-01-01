package br.galetocraft.casa;

import br.galetocraft.efeito.Miudos;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.trabalho.AteOBloco;
import br.galetocraft.trabalho.Labuta;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.Servico;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import br.galetocraft.trabalho.Toada;
import br.galetocraft.trabalho.base.Mimo;
import br.galetocraft.trabalho.base.Ponto;
import br.galetocraft.trabalho.base.PostoMemoria;
import br.galetocraft.trabalho.base.RecantosDaBase;
import br.galetocraft.trabalho.base.Turma.Viagem;
import br.galetocraft.trabalho.obraprima.ObraPrima;
import br.galetocraft.vila.BancaBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

/**
 * A lida: quem tem trabalho na base vai até o lugar dele, faz o gesto, descansa um pouco e volta; quem carrega anda do posto ao baú com
 * a carga na cabeça; quem cuida visita os outros; de manhã todos comem juntos no cocho. É só o teatro: nada aqui muda o que a base
 * rende (isso é da {@link br.galetocraft.trabalho.base.Turma}). Se há festa ou música, ela dá a vez. A vila usa o mesmo palco com os
 * lugares dela ({@link #pontos}).
 */
public final class Lida implements Folia {
	/** Quanto tem para chegar a pé antes de ir com penas (e mais o que o passo dele leva), quanto trabalha e quanto descansa de cada vez, em ticks. */
	private static final int CAMINHO = 120, TRABALHA = 800, DESCANSA = 300;
	/** O prazo de chegar é a conta do passo de cada um vezes isto: há degraus, cantos e gente no caminho. */
	private static final double FOLGA = 1.6;
	/** No balcão se chega pela frente, como freguês: nunca mais de lado do que isto. */
	private static final int DE_FREGUES = 60;
	/** Quem carrega e não acha o que levar por este tempo volta a passear. E até quando o cocho servido ainda chama. */
	private static final int SEM_NADA = 120, SERVIDO = 1200;
	/** Uma visita em cada tantos descansos, e um espirro em cada tantos golpes na madeira. */
	private static final int VISITA = 3, ESPIRRO = 60;
	/** Quem está à toa vai ao recanto dele uma vez em cada tantas olhadas (duas por segundo). */
	private static final int PASSEIO = 90;
	/** Se o que ele faz anda para mais longe que isto, ele vai atrás. */
	private static final double LONGE = 2.2;
	/** Blocos por segundo de quem tem pressa. */
	private static final double CORRENDO = 2.6;
	/** Em volta de um posto, primeiro os lados: assim o corpo não esconde o bloco. Em volta do resto, primeiro de frente. */
	private static final int[] DE_LADO = { 90, -90, 60, -60, 120, -120, 30, -30, 150, -150, 0, 180 }, DE_FRENTE = { 0, 30, -30, 60, -60, 90, -90, 120, -120, 150, -150, 180 };
	/** O que o morador evita quando passeia, e não pode evitar para chegar a um posto. */
	private static final PathType[] ABRE = { PathType.WATER_BORDER, PathType.DANGER_FIRE, PathType.DOOR_OPEN, PathType.WALKABLE_DOOR };

	/** Uma coisa a fazer num lugar: ele vai para perto, olha para lá e faz até acabar. */
	private abstract static class Afazer {
		/** Perto de onde se faz isto (null = onde ele já está). */
		@Nullable Vec3 perto() {
			return null;
		}

		/** O lugar exato de ficar, se há um. Quem não cabe nele fica em volta. */
		@Nullable Vec3 exato() {
			return null;
		}

		/** Para onde se olha (null = para onde já olhava). */
		@Nullable Vec3 foco() {
			return perto();
		}

		/** Ainda é para fazer? */
		boolean vale(Obreiro o) {
			return true;
		}

		/** Um tick disto, já no lugar, {@code t} ticks depois de chegar. False = acabou. */
		abstract boolean fazer(ServerLevel mundo, Obreiro o, int t);

		/** Acabou, ou veio outra coisa no lugar. */
		void largar(Obreiro o) {}

		/** Vai para lá correndo? */
		boolean pressa() {
			return false;
		}

		/** Não há caminho a pé até lá, ou não há lugar: é melhor largar isto do que ir de um pulo? */
		boolean desiste(Obreiro o) {
			return false;
		}
	}

	private static final class Obreiro {
		final GaloEntity corpo;
		final UUID id;
		@Nullable Afazer afazer;
		/** Onde ele fica para fazer isto, quando saiu para lá ou chegou, e quanto tem para chegar. */
		@Nullable Vec3 lugar;
		boolean chegou;
		long desde, prazo;
		/** Onde estava há um segundo: quem não saiu do lugar está atrás de alguma coisa. */
		Vec3 antes = Vec3.ZERO;
		/** Há quantos ticks trabalha sem descansar, e há quantos não acha o que levar. */
		int suor, aToa;
		/** Em quantas olhadas seguidas havia um bloco em cima dele. */
		int aperto;
		/** A última carga que foi buscar. Ela está na cabeça dele enquanto não for guardada. */
		@Nullable Viagem carga;
		/** O que leva do lugar em que trabalha para outro. */
		Ponto.@Nullable Carreto carreto;
		/** Quem o visita: os dois se olham. */
		@Nullable GaloEntity visita;

		Obreiro(GaloEntity corpo, UUID id) {
			this.corpo = corpo;
			this.id = id;
			this.suor = corpo.getRandom().nextInt(TRABALHA / 2);
		}
	}

	/** De quanto em quanto olha se alguém deve uma obra-prima, e o que o balão de cada um diz (ticks). */
	private static final int OLHA_A_OBRA = 40;

	private final PoleiroMemoria casa;
	private final List<Obreiro> gente = new ArrayList<>();
	private Function<UUID, @Nullable Ponto> pontos;
	/** Quem hoje tem serviço ao anoitecer, mesmo sem gostar da noite. */
	private Predicate<UUID> atarde = id -> false;
	/** O cocho de que comeram hoje, desde quando, e quem já foi até ele. */
	private @Nullable BlockPos cocho;
	private long servido;
	private final List<UUID> comeram = new ArrayList<>();

	Lida(PoleiroMemoria casa) {
		this.casa = casa;
		this.pontos = id -> casa.turma().postoDe(id);
	}

	/**
	 * De onde vem o lugar de trabalho de cada um (null = não tem). Num poleiro de jogador é a turma quem diz; a vila põe aqui os dela.
	 *
	 * @param atarde quem continua de pé ao anoitecer, até acabar o que tem para fazer
	 */
	public void pontos(Function<UUID, @Nullable Ponto> quais, Predicate<UUID> atarde) {
		this.pontos = quais;
		this.atarde = atarde;
	}

	/** Este morador passa a noite, ou o começo dela, trabalhando? */
	boolean ficaDePe(UUID galeto, String especie) {
		return atarde.test(galeto) || casa.turma().varaANoite(galeto, especie) && temTrabalho(galeto);
	}

	/** Este morador tem trabalho agora? */
	boolean temTrabalho(UUID galeto) {
		return pontos.apply(galeto) != null || casa.turma().carrega(galeto) || casa.turma().cuida(galeto);
	}

	/** Este corpo está com ela? */
	boolean tem(@Nullable GaloEntity corpo) {
		return gente.stream().anyMatch(o -> o.corpo == corpo);
	}

	/** O corpo deste morador, se está trabalhando à vista (null = não está). */
	public @Nullable GaloEntity corpoDe(UUID galeto) {
		return gente.stream().filter(o -> o.id.equals(galeto) && !o.corpo.isRemoved()).map(o -> o.corpo).findFirst().orElse(null);
	}

	/** Este é o galeto do dia: ele se exibe, e quem está por perto aplaude. */
	public void festejar(ServerLevel mundo, UUID galeto) {
		gente.forEach(o -> o.corpo.estrela(o.id.equals(galeto)));
		final GaloEntity c = corpoDe(galeto);
		if (c == null || c.isDormindo())
			return;
		c.tocar(GaloEntity.EXIBIR);
		br.galetocraft.efeito.EfeitoNoLugar.soltar(mundo, "obra_prima", c, c.position().add(0, c.getBbHeight() * 0.5, 0));
		gente.stream().map(o -> o.corpo).filter(o -> o != c && !o.isDormindo() && o.closerThan(c, 16)).forEach(o -> o.tocar("aplaudir"));
	}

	boolean temGente() {
		return !gente.isEmpty();
	}

	/** Os corpos que já estão trabalhando neste lugar. */
	public List<GaloEntity> quemEsta(Ponto onde) {
		return gente.stream().filter(o -> o.chegou && (o.afazer instanceof NoPonto p && p.ponto == onde || o.afazer instanceof BlocoABloco b && b.posto == onde)).map(o -> o.corpo).toList();
	}

	/** Quem está aproveitando este mimo agora. */
	List<GaloEntity> noMimo(Mimo qual) {
		return gente.stream().filter(o -> o.chegou && o.afazer instanceof NoMimo n && n.qual == qual).map(o -> o.corpo).toList();
	}

	/** Alguém ainda vai a caminho desta carga? O que está no chão espera por ele. */
	public boolean aCaminho(Viagem v) {
		return gente.stream().anyMatch(o -> o.afazer instanceof Buscar b && b.v == v);
	}

	/** O cocho foi servido: cada um passa por ele antes de voltar ao trabalho. */
	void servir(BlockPos qual, long agora) {
		cocho = qual;
		servido = agora;
		comeram.clear();
	}

	@Override
	public String toString() {
		return gente.stream().map(o -> o.corpo.especie() + "=" + (o.afazer == null ? "nada" : o.afazer.getClass().getSimpleName()) + (o.chegou ? "" : "..."))
				.collect(Collectors.joining(" "));
	}

	// ---------------------------------------------------------------- a cada tick

	@Override
	public void tick(ServerLevel mundo, PoleiroVida terreiro, long agora) {
		esquecer(terreiro);
		if ((agora + casa.getBlockPos().hashCode()) % 10 == 0)
			chamar(mundo, terreiro, agora);
		for (Obreiro o : List.copyOf(gente))
			viver(mundo, terreiro, o, agora);
	}

	@Override
	public void interromper() {
		esquecer(casa.vida);
	}

	/** Quem o poleiro tomou de volta, ou saiu do mundo, já não é dela. */
	private void esquecer(PoleiroVida terreiro) {
		gente.removeIf(o -> {
			if (terreiro.emprestado(o.corpo))
				return false;
			limpar(o);
			return true;
		});
	}

	private static void limpar(Obreiro o) {
		if (o.afazer != null)
			o.afazer.largar(o);
		o.corpo.abrir(null);
		o.corpo.levar(ItemStack.EMPTY);
		o.corpo.correr(false);
		passagens(o.corpo, false);
	}

	/** Quem vai a um lugar certo passa por porta aberta, beira de água e perto do fogo; quem passeia fica longe deles. */
	static void passagens(GaloEntity c, boolean abertas) {
		for (PathType t : ABRE)
			c.setPathfindingMalus(t, abertas ? 0 : -1);
	}

	private void devolver(PoleiroVida terreiro, Obreiro o) {
		gente.remove(o);
		limpar(o);
		terreiro.devolver(o.corpo);
	}

	/** Chama quem está à toa e tem o que fazer. Com festa à espera ou música tocando, solta todos: o trabalho anda sem eles. */
	private void chamar(ServerLevel mundo, PoleiroVida terreiro, long agora) {
		if (terreiro.saudade().espera() || terreiro.danca().toca()) {
			List.copyOf(gente).forEach(o -> devolver(terreiro, o));
			return;
		}
		for (GaloEntity c : terreiro.livres()) {
			final Guardado g = terreiro.quemE(c);
			if (g == null || !c.onGround() || c.isPassenger() || c.mae() != null) // o filhote de hoje anda atrás da mãe: trabalho, só amanhã
				continue;
			final Obreiro o = new Obreiro(c, g.id());
			final Afazer a = proximo(mundo, o, agora);
			if (a == null || !terreiro.emprestar(c))
				continue;
			c.labuta().conhecer(g, casa.turma().doDia(g.id()));
			passagens(c, true);
			gente.add(o);
			passar(mundo, o, a, agora);
		}
	}

	private void viver(ServerLevel mundo, PoleiroVida terreiro, Obreiro o, long agora) {
		if (o.afazer == null || agora % 10 == 0 && !o.afazer.vale(o)) {
			final Afazer a = proximo(mundo, o, agora);
			passar(mundo, o, a, agora);
			if (a == null) {
				devolver(terreiro, o);
				return;
			}
			if (o.afazer == null) // não se chega lá: daqui a pouco há outra coisa a fazer
				return;
		}
		if (agora % 10 == 0) {
			desapertar(mundo, o, agora);
			if (o.afazer == null) // saiu do aperto e não se chega mais lá: no próximo tick ele acha outra coisa
				return;
		}
		if (agora % OLHA_A_OBRA == 0)
			obraPrima(mundo, o, agora);
		if (o.afazer == null)
			return;
		if (!o.chegou) {
			andar(mundo, o, agora);
			if (o.afazer instanceof NoPonto n && n.ponto instanceof PostoMemoria p)
				p.emPessoa(mundo, o.id, 0); // enquanto ele não chega, nada sai de lá
			return;
		}
		final GaloEntity c = o.corpo;
		final Vec3 olha = o.visita != null && !o.visita.isRemoved() ? o.visita.getEyePosition() : o.afazer.foco();
		if (olha != null && !c.isDormindo()) {
			PoleiroVida.virar(c, PoleiroVida.giroPara(c.position(), olha));
			c.getLookControl().setLookAt(olha);
		}
		if (o.lugar != null && agora % 10 == 0 && c.position().subtract(o.lugar).horizontalDistance() > 1) {
			o.chegou = false; // água, pistão, vara de pescar: ele volta para o lugar
			o.desde = agora;
		} else if (!o.afazer.fazer(mundo, o, (int) (agora - o.desde))) {
			o.afazer.largar(o);
			o.afazer = null;
		}
	}

	/** Virou mestre no ofício e ainda não fez a peça dele? Com o dono por perto ele para tudo e faz; sem ele, espera com um balão em cima. */
	private void obraPrima(ServerLevel mundo, Obreiro o, long agora) {
		final ServerPlayer dono = casa.dono() == null ? null : mundo.getServer().getPlayerList().getPlayer(casa.dono());
		final Guardado g = dono == null ? null : EquipeTreinador.de(dono).achar(o.id);
		if (g == null || o.afazer instanceof FazObraPrima)
			return;
		o.corpo.labuta().conhecer(g, casa.turma().doDia(g.id()));
		final Talento t = Talentos.deveObraPrima(g);
		if (t == null || o.corpo.isDormindo()) {
			o.corpo.pedir(porQueEspera(o));
			return;
		}
		if (o.chegou && ObraPrima.haQuemVeja(dono, o.corpo) && o.corpo.onGround() && gente.stream().noneMatch(v -> v.afazer instanceof FazObraPrima))
			passar(mundo, o, new FazObraPrima(dono, o.corpo, g, t), agora);
		else
			o.corpo.pedir(GaloEntity.PEDE_MOSTRAR);
	}

	/** O que o balão em cima dele diz: por que o posto dele parou (nada, se ele está trabalhando). */
	private int porQueEspera(Obreiro o) {
		if (o.corpo.isDormindo() || !o.chegou || !(pontos.apply(o.id) instanceof PostoMemoria p))
			return GaloEntity.PEDE_NADA;
		final var parado = p.porQueParou();
		return parado == null ? GaloEntity.PEDE_NADA : GaloEntity.PEDE_PARADO + parado.ordinal();
	}

	/** A obra-prima: a cena inteira é com {@link ObraPrima}. */
	private final class FazObraPrima extends Afazer {
		private final ServerPlayer dono;
		private final Guardado g;
		private final Talento t;
		private final ObraPrima.Bancada bancada;

		FazObraPrima(ServerPlayer dono, GaloEntity corpo, Guardado g, Talento t) {
			this.bancada = ObraPrima.Bancada.entre(corpo, dono);
			this.dono = dono;
			this.g = g;
			this.t = t;
		}

		@Override
		boolean fazer(ServerLevel mundo, Obreiro o, int quando) {
			return ObraPrima.cena(mundo, dono, o.corpo, g, t, bancada, quando, gente.stream().map(v -> v.corpo).toList());
		}

		@Override
		void largar(Obreiro o) {
			o.corpo.levar(ItemStack.EMPTY);
		}
	}

	/** Puseram um bloco onde ele estava (uma porta que fecha e abre não conta): sai de cima dele e procura outro lugar para fazer o mesmo. */
	private void desapertar(ServerLevel mundo, Obreiro o, long agora) {
		o.aperto = PoleiroVida.apertado(mundo, o.corpo) ? o.aperto + 1 : 0;
		final Vec3 fora = o.aperto < 2 ? null : PoleiroVida.aoLado(mundo, o.corpo);
		if (fora == null)
			return;
		o.aperto = 0;
		PoleiroVida.comPenas(mundo, o.corpo, fora);
		ir(mundo, o, o.afazer.exato(), o.afazer.perto(), agora);
	}

	/** O que ele faz agora (null = nada: volta a passear). */
	private @Nullable Afazer proximo(ServerLevel mundo, Obreiro o, long agora) {
		final Ponto.Carreto leva = o.carreto;
		o.carreto = null;
		if (leva != null && !o.corpo.levando().isEmpty())
			return new Levar(leva);
		if (o.carga != null && !o.corpo.levando().isEmpty())
			return new Guardar(o.carga);
		if (cocho != null && agora - servido < SERVIDO && !comeram.contains(o.id)) {
			comeram.add(o.id);
			return new Comer(cocho);
		}
		final Ponto p = pontos.apply(o.id);
		if (o.suor > TRABALHA && (p == null || !p.pressa())) {
			o.suor = 0;
			return descanso(o);
		}
		if (p != null)
			return p instanceof PostoMemoria m && m.comCorpo(o.id) instanceof Servico s ? new BlocoABloco(m, s) : new NoPonto(p);
		if (casa.turma().carrega(o.id)) {
			final Viagem v = casa.turma().viagem(o.id);
			if (v != null && v != o.carga) {
				o.aToa = 0;
				return new Buscar(v);
			}
			return gente.contains(o) && o.aToa < SEM_NADA ? new Espera(20) : null;
		}
		return casa.turma().cuida(o.id) ? cuidar(mundo, o) : passeio(mundo, o);
	}

	/** Quem não tem trabalho usa de vez em quando o que fizeram para ele: um mimo ou o recanto com a cara da terra dele. */
	private @Nullable Afazer passeio(ServerLevel mundo, Obreiro o) {
		final boolean agora = testeMimo != null;
		if (gente.contains(o) || o.corpo.getRandom().nextInt(PASSEIO) > 0 && !agora || PoleiroRegras.hora(mundo) != PoleiroRegras.Hora.DIA)
			return null;
		final NoMimo mimo = o.corpo.getRandom().nextBoolean() || agora ? mimo(mundo, o) : null;
		if (mimo != null)
			return mimo;
		final RecantosDaBase.Vale casa = this.casa.turma().recantos().de(o.corpo.especie());
		return casa == null ? mimo(mundo, o) : new NoRecanto(casa, o.corpo.getRandom().nextInt(3) == 0);
	}

	/** Só para as provas: todos querem este, e já. */
	@Nullable Mimo testeMimo;

	/** Um mimo com vaga para este, de preferência o que combina com o elemento dele (null = nenhum). */
	private @Nullable NoMimo mimo(ServerLevel mundo, Obreiro o) {
		final var especie = DadosGaletocraft.get().especie(o.corpo.especie());
		final List<Elemento> dele = especie == null ? List.of() : especie.elementos();
		final List<NoMimo> servem = new ArrayList<>();
		for (Mimo m : casa.turma().mimos().tem()) {
			if (testeMimo != null && testeMimo != m || m == Mimo.FOGUEIRA && dele.contains(Elemento.GELO) || m == Mimo.BANHO && dele.contains(Elemento.FOGO))
				continue;
			final BlockPos onde = casa.turma().mimos().de(m).stream()
					.filter(p -> gente.stream().filter(v -> v != o && v.afazer instanceof NoMimo n && n.onde.equals(p)).count() < m.cabem).findFirst().orElse(null);
			if (onde == null)
				continue;
			servem.add(new NoMimo(m, onde, o.corpo));
			if (m == Mimo.FOGUEIRA && dele.contains(Elemento.FOGO) || m == Mimo.BANHO && dele.contains(Elemento.AGUA))
				return servem.getLast();
		}
		return servem.isEmpty() ? null : servem.get(o.corpo.getRandom().nextInt(servem.size()));
	}

	private void passar(ServerLevel mundo, Obreiro o, @Nullable Afazer a, long agora) {
		if (o.afazer != null)
			o.afazer.largar(o);
		o.afazer = a;
		if (a == null)
			ir(mundo, o, null, null, agora);
		else
			ir(mundo, o, a.exato(), a.perto(), agora);
	}

	// ---------------------------------------------------------------- andar

	/** Vai para o lugar exato, se há um e ele cabe lá; senão, para um lugar bom perto disto (null = fica onde está). */
	private void ir(ServerLevel mundo, Obreiro o, @Nullable Vec3 exato, @Nullable Vec3 perto, long agora) {
		final GaloEntity c = o.corpo;
		o.desde = agora;
		o.antes = c.position();
		c.getNavigation().stop();
		final List<Vec3> servem = perto == null ? List.of() : lugares(mundo, exato, perto, c.position(), c.getBbWidth(), c.getBbHeight(), c);
		o.chegou = servem.isEmpty();
		o.lugar = servem.isEmpty() ? null : servem.getFirst();
		o.prazo = o.chegou ? CAMINHO : prazo(o, falta(o));
		if (servem.isEmpty() && perto != null && desistiu(o) || o.chegou || falta(o) < 1.4)
			return;
		c.getNavigation().setRequiredPathLength(falta(o) > 16 ? 48 : 0);
		Path caminho = c.getNavigation().createPath(Set.of(pe(o.lugar)), 0);
		if (caminho == null || !caminho.canReach()) { // o melhor lugar está atrás de uma cerca: serve outro em volta
			final Map<BlockPos, Vec3> pes = new LinkedHashMap<>();
			servem.forEach(p -> pes.putIfAbsent(pe(p), p));
			caminho = c.getNavigation().createPath(pes.keySet(), 0);
			if (caminho != null && caminho.canReach())
				o.lugar = pes.get(caminho.getTarget());
			else {
				final Vec3 fim = caminho == null ? null : ondeAcaba(mundo, o, caminho, perto);
				if (fim != null)
					o.lugar = fim;
				else if (desistiu(o))
					return;
			}
		}
		if (caminho != null) // a volta que ele dá pode ser bem maior que a distância
			o.prazo = Math.max(o.prazo, prazo(o, caminho.getNodeCount() * 1.2));
		c.getNavigation().moveTo(caminho, passo(o));
	}

	private static long prazo(Obreiro o, double blocos) {
		return CAMINHO + (long) (blocos * FOLGA * o.corpo.ticksPorBloco());
	}

	/** Não há caminho a pé até lugar nenhum em volta disto, mas onde o caminho acaba já dá para alcançar: serve ali mesmo (null = não dá). */
	private @Nullable Vec3 ondeAcaba(ServerLevel mundo, Obreiro o, Path caminho, @Nullable Vec3 perto) {
		if (perto == null || caminho.getEndNode() == null)
			return null;
		final GaloEntity c = o.corpo;
		final Vec3 fim = PoleiroVida.chao(mundo, Vec3.atBottomCenterOf(caminho.getEndNode().asBlockPos()), c.getBbWidth(), c.getBbHeight());
		return fim != null && Math.abs(fim.y - perto.y) < 1.5 && fim.subtract(perto).horizontalDistance() < LONGE + c.getBbWidth() / 2 && livre(fim, c.getBbWidth(), c)
				&& aVista(mundo, fim, perto) ? fim : null;
	}

	/** Não dá para chegar aonde se faz isto: há coisa que é melhor largar do que ir de um pulo. */
	private static boolean desistiu(Obreiro o) {
		if (o.afazer == null || !o.afazer.desiste(o))
			return false;
		o.afazer.largar(o);
		o.afazer = null;
		return true;
	}

	/** O bloco em que ele pisa com os pés neste ponto. Na terra arada, um pouco mais baixa, é o de cima. */
	private static BlockPos pe(Vec3 p) {
		return BlockPos.containing(p.x, p.y + 0.1, p.z);
	}

	private static double falta(Obreiro o) {
		return o.lugar.subtract(o.corpo.position()).horizontalDistance();
	}

	/** Longe, aperta o passo até onde as pernas dão conta sem patinar; com pressa, corre. */
	private static double passo(Obreiro o) {
		final boolean corre = o.afazer != null && o.afazer.pressa() && falta(o) > 1;
		o.corpo.correr(corre);
		return corre ? o.corpo.modPara(CORRENDO) : o.corpo.modPasseio() * (falta(o) > 5 ? 1.35 : 1);
	}

	private void andar(ServerLevel mundo, Obreiro o, long agora) {
		final GaloEntity c = o.corpo;
		final double falta = falta(o), sobe = Math.abs(o.lugar.y - c.getY());
		final long t = agora - o.desde;
		final boolean preso = t % 20 == 10 && c.position().closerThan(o.antes, 0.15);
		if (t % 20 == 10)
			o.antes = c.position();
		if (falta < 0.3 && sobe < 1 || t > o.prazo) {
			c.getNavigation().stop();
			c.correr(false);
			if (falta >= 0.6 || sobe >= 1) { // cerca, muro, porta fechada: não achou caminho
				if (PoleiroVida.chao(mundo, o.lugar, c.getBbWidth(), c.getBbHeight()) == null) { // e puseram um bloco lá enquanto ele vinha
					ir(mundo, o, o.afazer.exato(), o.afazer.perto(), agora);
					return;
				}
				PoleiroVida.comPenas(mundo, c, o.lugar);
			}
			o.chegou = true;
			o.desde = agora;
		} else if (!c.getNavigation().isDone())
			passo(o); // o caminho dá a volta no que há no meio: vai por ele até o fim
		else if (t % 20 == 10 && (falta >= 1.4 || preso)) // um canto no caminho: procura outro
			c.getNavigation().moveTo(c.getNavigation().createPath(Set.of(pe(o.lugar)), 0), passo(o));
		else if (falta < 1.4)
			c.getMoveControl().setWantedPosition(o.lugar.x, o.lugar.y, o.lugar.z, passo(o));
	}

	/**
	 * Os lugares em volta disto em que este corpo cabe, com a vista livre e longe dos outros, do melhor para o pior. Corpo grande que não
	 * cabe encostado fica um pouco mais longe.
	 *
	 * @param exato o lugar certo, que vem antes de todos (null = não há)
	 * @param vem de onde ele vem
	 * @param quem o corpo que vai (null = ainda não nasceu)
	 */
	private List<Vec3> lugares(ServerLevel mundo, @Nullable Vec3 exato, Vec3 perto, Vec3 vem, double largura, double altura, @Nullable GaloEntity quem) {
		final BlockState bloco = mundo.getBlockState(BlockPos.containing(perto));
		final Direction frente = bloco.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? bloco.getValue(BlockStateProperties.HORIZONTAL_FACING) : null;
		final double rumo = frente != null ? Math.atan2(frente.getStepZ(), frente.getStepX()) : Math.atan2(vem.z - perto.z, vem.x - perto.x);
		final List<Vec3> l = new ArrayList<>();
		final Vec3 certo = exato == null ? null : PoleiroVida.chao(mundo, exato, largura, altura);
		if (certo != null && livre(certo, largura, quem))
			l.add(certo);
		final boolean balcao = bloco.getBlock() instanceof BancaBlock;
		for (double r = 0.65 + largura / 2; r < 3.5 + largura / 2 && l.size() < 6; r += 0.45)
			for (int graus : balcao ? DE_FRENTE : bloco.getBlock() instanceof BlocoDoTerreiro ? DE_LADO : DE_FRENTE) {
				if (balcao && Math.abs(graus) > DE_FREGUES)
					continue;
				final double g = rumo + Math.toRadians(graus);
				final Vec3 p = PoleiroVida.chao(mundo, perto.add(Math.cos(g) * r, 0, Math.sin(g) * r), largura, altura);
				if (p != null && livre(p, largura, quem) && aVista(mundo, p, perto))
					l.add(p);
			}
		// primeiro os do mesmo chão: em cima de um balcão ou de um fardo de feno só se chega de um pulo
		l.sort(Comparator.comparing(p -> p != certo && Math.abs(p.y - Math.floor(perto.y + 0.1)) > 0.6));
		return l;
	}

	/** Longe do lugar dos outros da lida. */
	private boolean livre(Vec3 p, double largura, @Nullable GaloEntity quem) {
		for (GaloEntity c : casa.vida.corpos()) {
			if (c == quem)
				continue;
			final Vec3 dele = gente.stream().filter(o -> o.corpo == c && o.lugar != null).map(o -> o.lugar).findFirst().orElse(c.position());
			if (dele.subtract(p).horizontalDistance() < (c.getBbWidth() + largura) * 0.6 && Math.abs(dele.y - p.y) < 2)
				return false;
		}
		return true;
	}

	private static boolean aVista(ServerLevel mundo, Vec3 de, Vec3 ate) {
		final Vec3 alvo = ate.add(0, 0.3, 0);
		final BlockHitResult v = mundo.clip(new ClipContext(de.add(0, 0.7, 0), alvo, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
		return v.getType() == HitResult.Type.MISS || v.getBlockPos().equals(BlockPos.containing(alvo));
	}

	/** Onde nasce quem já está trabalhando: a pessoa que chega encontra cada um no seu posto. Null = perto do poleiro, como sempre. */
	@Nullable Vec3 nasce(ServerLevel mundo, UUID id, double largura, double altura) {
		final Ponto p = pontos.apply(id);
		final List<Vec3> l = p == null ? List.of() : lugares(mundo, p.lugar(), p.perto(), p.perto(), largura, altura, null);
		return l.isEmpty() ? null : l.getFirst();
	}

	// ---------------------------------------------------------------- o que se faz

	private static void som(ServerLevel mundo, GaloEntity c, SoundEvent qual, float volume, float tom) {
		mundo.playSound(null, c.getX(), c.getY(), c.getZ(), qual, SoundSource.NEUTRAL, volume, tom);
	}

	/** Trabalha no posto dele, até cansar. */
	private final class NoPonto extends Afazer {
		/** Quantos ticks depois do gesto começar o golpe pega. */
		private static final int PEGA = 10;
		/** Quanto depois do golpe ele faz a mania dele, uma vez em tantas. */
		private static final int DEPOIS = 8, MANIA = 7;
		private final Ponto ponto;
		private long pega = -1, livre;
		private boolean mestre;

		NoPonto(Ponto ponto) {
			this.ponto = ponto;
		}

		@Override
		Vec3 perto() {
			return ponto.perto();
		}

		@Override
		@Nullable Vec3 exato() {
			return ponto.lugar();
		}

		@Override
		Vec3 foco() {
			return ponto.foco();
		}

		@Override
		boolean pressa() {
			return ponto.pressa();
		}

		@Override
		boolean desiste(Obreiro o) {
			return ponto.semCaminho(o.id);
		}

		@Override
		boolean vale(Obreiro o) {
			return pontos.apply(o.id) == ponto;
		}

		@Override
		boolean fazer(ServerLevel mundo, Obreiro o, int t) {
			final GaloEntity c = o.corpo;
			o.suor++;
			if (t % 10 == 9 && t > 25 && ponto.perto().subtract(c.position()).horizontalDistance() > LONGE + c.getBbWidth() / 2) {
				ir(mundo, o, ponto.lugar(), ponto.perto(), mundo.getGameTime()); // quem cuida da roça anda por ela
				return true;
			}
			final long agora = mundo.getGameTime();
			if (agora == pega) {
				if (mestre) {
					c.labuta().pancada(mundo, batida(c));
					ponto.pancada(1 + Toada.emenda(c.labuta().jeito()));
				} else
					c.labuta().bateu(mundo, ponto.talento(), batida(c));
				o.carreto = ponto.feito(mundo, c);
				if (o.carreto != null) {
					c.levar(o.carreto.oque());
					som(mundo, c, SoundEvents.ITEM_PICKUP, 0.2f, 1.2f);
					return false;
				}
			}
			if (!ponto.trabalhando()) {
				if (t % 90 == 60)
					c.tocar(c.getRandom().nextBoolean() ? "olhar" : "ciscar");
			} else if (agora < livre) {
				return true; // a pancada grande, ou a mania dele, ainda está no ar
			} else if (o.visita == null && t > 4 && ponto.golpe(agora)) {
				mestre = c.labuta().golpear(ponto.talento());
				pega = agora + (mestre ? Labuta.PANCADA : PEGA);
				livre = mestre ? agora + Labuta.PANCADA_INTEIRA : 0;
				if ((ponto.talento() == Talento.LENHA || ponto.talento() == Talento.OBRA) && c.getRandom().nextInt(ESPIRRO) == 0)
					espirrar(mundo, c);
			}
			else if (agora == pega + DEPOIS && !ponto.pressa() && o.visita == null && c.getRandom().nextInt(MANIA) == 0 && c.tocar(c.labuta().jeito().mania))
				livre = agora + c.duracao(c.labuta().jeito().mania);
			return o.suor <= TRABALHA || ponto.pressa(); // no meio do que tem hora, ninguém descansa
		}

		/** O ponto do posto em que ele bate. */
		private Vec3 batida(GaloEntity c) {
			final Vec3 d = ponto.foco().subtract(c.position()).multiply(1, 0, 1);
			return d.lengthSqr() < 0.01 ? ponto.foco() : ponto.foco().subtract(d.normalize().scale(Math.min(0.55, d.length())));
		}
	}

	/** Faz com o próprio corpo, bloco a bloco: anda até cada um e só mexe no que está na frente dele. */
	private final class BlocoABloco extends Afazer {
		/** Sem nada para fazer agora, espera isto (ticks) e olha de novo. */
		private static final int ESPERA = 30;
		private final PostoMemoria posto;
		private final Servico faz;
		private final AteOBloco passos = new AteOBloco();
		/** O bloco ao lado do qual ele já está, de frente (null = ainda vai). */
		private @Nullable BlockPos chegou;
		private int contados, espera;
		private boolean acabando;

		BlocoABloco(PostoMemoria posto, Servico faz) {
			this.posto = posto;
			this.faz = faz;
		}

		@Override
		@Nullable Vec3 foco() {
			return null; // quem o vira são os passos
		}

		@Override
		boolean vale(Obreiro o) {
			return pontos.apply(o.id) == posto;
		}

		@Override
		boolean fazer(ServerLevel mundo, Obreiro o, int t) {
			final GaloEntity c = o.corpo;
			posto.emPessoa(mundo, o.id, faz.feitos() - contados);
			contados = faz.feitos();
			final PostoMemoria.Escalado e = posto.turma().stream().filter(x -> x.galeto().equals(o.id)).findFirst().orElse(null);
			if (acabando || e == null)
				return passos.pousar(mundo, c);
			if (t % 20 == 0)
				AteOBloco.crescer(mundo, c);
			if (espera > 0) {
				if (--espera == ESPERA / 2)
					c.tocar(c.getRandom().nextBoolean() ? "olhar" : "ciscar");
				return true;
			}
			o.suor++;
			final var quem = Maos.porQuem(mundo, posto.dono(), posto.nomeDoDono());
			if (!faz.andar(mundo, quem, c, e.nivel(), e.ritmo(), faz.onde().equals(chegou))) {
				chegou = null;
				espera = ESPERA;
				acabando = o.suor > TRABALHA;
				return true;
			}
			final BlockPos para = faz.onde();
			final AteOBloco.Vez v = passos.ir(mundo, c, para, faz.braco(), c.modPasseio() * 1.2, this::vago, b -> true);
			chegou = v == AteOBloco.Vez.ESTA ? para : null;
			if (v == AteOBloco.Vez.NAO_ALCANCA)
				faz.semLugar();
			acabando = o.suor > 3 * TRABALHA; // uma área grande não acaba de uma vez: ele também descansa
			return true;
		}

		/** Ninguém mais está aqui? */
		private boolean vago(AABB corpo) {
			return gente.stream().noneMatch(o -> o.afazer != this && o.corpo.getBoundingBox().inflate(0.1).intersects(corpo));
		}

		@Override
		void largar(Obreiro o) {
			final ServerLevel mundo = (ServerLevel) o.corpo.level();
			faz.largar(mundo, Maos.porQuem(mundo, posto.dono(), posto.nomeDoDono()), o.corpo);
			posto.emPessoa(mundo, o.id, faz.feitos() - contados);
			contados = faz.feitos();
			passos.soltar(mundo, o.corpo);
		}
	}

	/** Serragem no bico: um espirro que o joga para trás. */
	private static void espirrar(ServerLevel mundo, GaloEntity c) {
		final Vec3 frente = c.getLookAngle().multiply(1, 0, 1).normalize();
		c.tocar("sacudir");
		c.setDeltaMovement(frente.scale(-0.12).add(0, 0.2, 0));
		c.needsSync = true;
		mundo.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.OAK_PLANKS)), c.getX() + frente.x * 0.5, c.getY(0.7), c.getZ() + frente.z * 0.5,
				10, 0.1, 0.1, 0.1, 0.08);
		som(mundo, c, SoundEvents.PANDA_SNEEZE, 0.5f, 1.4f);
	}

	/** De descanso: cada um tem o seu jeito, e um pouco de bagunça não custa nada. */
	private Afazer descanso(Obreiro o) {
		final RandomSource sorte = o.corpo.getRandom();
		final Ponto p = pontos.apply(o.id);
		if (p != null && p.talento() == Talento.FOGO && sorte.nextInt(3) == 0)
			return new Cochilo();
		final NoMimo mimo = sorte.nextInt(2) == 0 || testeMimo != null ? mimo((ServerLevel) o.corpo.level(), o) : null;
		if (mimo != null)
			return mimo;
		final RecantosDaBase.Vale casa = this.casa.turma().recantos().de(o.corpo.especie());
		if (casa != null && sorte.nextInt(2) == 0)
			return new NoRecanto(casa, sorte.nextInt(3) == 0);
		final List<Obreiro> perto = gente.stream().filter(v -> v != o && v.chegou && v.visita == null && v.afazer instanceof NoPonto && !v.corpo.isDormindo()
				&& v.corpo.distanceToSqr(o.corpo) < 100).toList();
		return perto.isEmpty() || sorte.nextInt(VISITA) > 0 ? new Espera(DESCANSA) : new Visita(perto.get(sorte.nextInt(perto.size())), sorte.nextInt(2) == 0);
	}

	/** Fica por ali: cisca, se sacode, olha em volta. */
	private static final class Espera extends Afazer {
		private static final String[] MANIAS = { "ciscar", "sacudir", "olhar" };
		private static final int DELE = 60;
		private final int dura;

		Espera(int dura) {
			this.dura = dura;
		}

		@Override
		boolean fazer(ServerLevel mundo, Obreiro o, int t) {
			o.aToa++;
			if (t % 80 == 25)
				o.corpo.tocar(o.corpo.getRandom().nextInt(100) < DELE ? o.corpo.labuta().jeito().mania : MANIAS[o.corpo.getRandom().nextInt(MANIAS.length)]);
			return t < dura;
		}
	}

	/** O calorzinho do fole dá sono. */
	private static final class Cochilo extends Afazer {
		@Override
		boolean fazer(ServerLevel mundo, Obreiro o, int t) {
			if (t == 10)
				o.corpo.setDormindo(true);
			return t < DESCANSA;
		}

		@Override
		void largar(Obreiro o) {
			if (!o.corpo.isDormindo())
				return;
			o.corpo.setDormindo(false);
			o.corpo.labuta().descansou();
			o.corpo.tocar("sacudir");
		}
	}

	/** Aproveita um mimo: o descanso de quem trabalha e o passatempo de quem está à toa. */
	private static final class NoMimo extends Afazer {
		/** Com que bate no alvo, de quanto em quanto tempo e quantas vezes. */
		private static final String[] TREINO = { "golpe_estocada", "golpe_garra", "golpe_asa" };
		private static final int A_CADA = 50, VEZES = 6, PEGA = 10;
		/** Até que largura cabe em cima de um fardo de feno. */
		private static final double CABE_NO_FARDO = 1.2;
		private final Mimo qual;
		private final BlockPos onde;
		private final boolean emCima;
		private boolean naMosca;

		NoMimo(Mimo qual, BlockPos onde, GaloEntity quem) {
			this.qual = qual;
			this.onde = onde;
			this.emCima = qual == Mimo.FENO && quem.getBbWidth() <= CABE_NO_FARDO;
		}

		@Override
		Vec3 perto() {
			// da água se olha a flor dela, e não o fundo
			return Vec3.atBottomCenterOf(qual == Mimo.BANHO ? onde.above() : onde);
		}

		@Override
		@Nullable Vec3 exato() {
			return emCima ? Vec3.atBottomCenterOf(onde.above()) : null;
		}

		@Override
		@Nullable Vec3 foco() {
			return emCima ? null : perto().add(0, qual == Mimo.ALVO ? 0.5 : 0.1, 0);
		}

		@Override
		boolean desiste(Obreiro o) {
			return true;
		}

		@Override
		boolean vale(Obreiro o) {
			return o.corpo.level() instanceof ServerLevel mundo && qual.serve(mundo, onde);
		}

		@Override
		boolean fazer(ServerLevel mundo, Obreiro o, int t) {
			final GaloEntity c = o.corpo;
			return switch (qual) {
				case FENO -> cochilar(mundo, c, t);
				case FOGUEIRA -> aquecer(mundo, c, t);
				case BANHO -> banhar(mundo, c, t);
				case ALVO -> treinar(mundo, c, t);
				case MUSICA -> false;
			};
		}

		private static void gostou(ServerLevel mundo, GaloEntity c) {
			mundo.sendParticles(Miudos.CORACAO, c.getX(), c.getY(1) + 0.3, c.getZ(), 2, 0.2, 0.1, 0.2, 0);
		}

		private boolean cochilar(ServerLevel mundo, GaloEntity c, int t) {
			if (t == 6 && emCima) { // afofa antes de deitar
				c.tocar("ciscar");
				palha(mundo, 8);
			} else if (t == 50)
				c.bocejar();
			else if (t == 80) {
				c.setDormindo(true);
				gostou(mundo, c);
			}
			return t < 480;
		}

		private void palha(ServerLevel mundo, int quantas) {
			mundo.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HAY_BLOCK.defaultBlockState()), onde.getX() + 0.5, onde.getY() + 1.05, onde.getZ() + 0.5, quantas, 0.3, 0.05, 0.3, 0.05);
			mundo.playSound(null, onde, SoundEvents.GRASS_STEP, SoundSource.NEUTRAL, 0.5f, 1.1f);
		}

		private static boolean aquecer(ServerLevel mundo, GaloEntity c, int t) {
			if (t == 14)
				c.setDeitado(true);
			else if (t == 60)
				gostou(mundo, c);
			else if (t == 150 && c.getRandom().nextBoolean())
				c.bocejar();
			return t < 440;
		}

		private boolean banhar(ServerLevel mundo, GaloEntity c, int t) {
			final int volta = t % 90;
			if (volta == 12)
				c.tocar("ciscar"); // mergulha o bico e joga água nas costas
			if (volta > 18 && volta < 44 && volta % 3 == 0) {
				final Vec3 agua = perto();
				mundo.sendParticles(Miudos.GOTA, c.getX(), c.getY(0.9), c.getZ(), 3, c.getBbWidth() * 0.35, 0.15, c.getBbWidth() * 0.35, 0.06);
				mundo.sendParticles(ParticleTypes.SPLASH, agua.x, agua.y, agua.z, 4, 0.25, 0, 0.25, 0.05);
			}
			if (volta == 20)
				som(mundo, c, SoundEvents.PLAYER_SPLASH, 0.15f, 1.5f);
			else if (volta == 52)
				c.tocar("sacudir");
			else if (volta > 56 && volta < 74 && volta % 2 == 0)
				mundo.sendParticles(Miudos.PINGO, c.getX(), c.getY(0.6), c.getZ(), 5, c.getBbWidth() * 0.5, 0.25, c.getBbWidth() * 0.5, 0.12);
			if (t == 170)
				gostou(mundo, c);
			return t < 180;
		}

		private boolean treinar(ServerLevel mundo, GaloEntity c, int t) {
			final int volta = t % A_CADA;
			if (t < VEZES * A_CADA) {
				if (volta == A_CADA / 2 && !c.tocar(TREINO[c.getRandom().nextInt(TREINO.length)]))
					c.trabalhar(Talento.LENHA);
				else if (volta == A_CADA / 2 + PEGA)
					acertar(mundo, c);
				return true;
			}
			if (t == VEZES * A_CADA) {
				c.tocar(naMosca ? GaloEntity.EXIBIR : "sacudir");
				if (naMosca)
					gostou(mundo, c);
			}
			return t < VEZES * A_CADA + 50;
		}

		/** O alvo responde como a uma flecha: quanto mais perto do meio, mais forte o sinal de redstone. */
		private void acertar(ServerLevel mundo, GaloEntity c) {
			final BlockState alvo = mundo.getBlockState(onde);
			if (!alvo.hasProperty(BlockStateProperties.POWER))
				return;
			final int forca = 6 + c.getRandom().nextInt(10);
			if (alvo.getValue(BlockStateProperties.POWER) == 0) {
				mundo.setBlockAndUpdate(onde, alvo.setValue(BlockStateProperties.POWER, forca));
				mundo.scheduleTick(onde, alvo.getBlock(), 8);
			}
			final Vec3 face = Vec3.atCenterOf(onde).add(c.position().subtract(Vec3.atCenterOf(onde)).multiply(1, 0, 1).normalize().scale(0.55));
			mundo.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, alvo), face.x, face.y, face.z, 10, 0.12, 0.12, 0.12, 0.08);
			mundo.playSound(null, onde, SoundEvents.GRASS_HIT, SoundSource.NEUTRAL, 0.8f, 0.8f);
			if (forca == 15) {
				naMosca = true;
				mundo.sendParticles(Miudos.ESTRELINHA, face.x, face.y, face.z, 6, 0.2, 0.2, 0.2, 0.1);
				mundo.playSound(null, onde, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 0.5f, 1.4f);
			}
		}

		@Override
		void largar(Obreiro o) {
			o.corpo.setDeitado(false);
			if (!o.corpo.isDormindo())
				return;
			o.corpo.setDormindo(false);
			o.corpo.labuta().descansou();
			o.corpo.tocar("sacudir");
			if (emCima)
				palha((ServerLevel) o.corpo.level(), 6);
		}
	}

	/** Está em casa: toma um banho de poeira perto do marco, cisca, e às vezes canta ou tira um cochilo. */
	private static final class NoRecanto extends Afazer {
		private final RecantosDaBase.Vale onde;
		private final boolean cochila;

		NoRecanto(RecantosDaBase.Vale onde, boolean cochila) {
			this.onde = onde;
			this.cochila = cochila;
		}

		@Override
		Vec3 perto() {
			return Vec3.atBottomCenterOf(onde.onde());
		}

		@Override
		boolean desiste(Obreiro o) {
			return true; // não há caminho até lá: fica para outro dia
		}

		@Override
		boolean fazer(ServerLevel mundo, Obreiro o, int t) {
			final GaloEntity c = o.corpo;
			if (t == 20 || t == 90)
				c.tocar(t == 20 ? "ciscar" : "sacudir");
			else if (t > 96 && t < 130 && t % 4 == 0) // a poeira sobe do chão em que ele está
				PoleiroVida.poeira(mundo, c);
			else if (t == 150)
				PoleiroVida.penas(mundo, c, 2);
			else if (t == 160 && !cochila)
				c.tocar(GaloEntity.CANTAR);
			else if (t == 170 && cochila)
				c.setDormindo(true);
			return t < (cochila ? 480 : 220);
		}

		@Override
		void largar(Obreiro o) {
			if (!o.corpo.isDormindo())
				return;
			o.corpo.setDormindo(false);
			o.corpo.labuta().descansou();
			o.corpo.tocar("sacudir");
		}
	}

	/** Vai até um colega. Às vezes só conversa; às vezes dá um golpe no serviço dele, e os dois se encaram. */
	private static final class Visita extends Afazer {
		private final Obreiro outro;
		private final boolean folgado;

		Visita(Obreiro outro, boolean folgado) {
			this.outro = outro;
			this.folgado = folgado;
		}

		@Override
		Vec3 perto() {
			return outro.corpo.position();
		}

		@Override
		boolean vale(Obreiro o) {
			return outro.chegou && outro.afazer instanceof NoPonto && !outro.corpo.isRemoved();
		}

		@Override
		boolean fazer(ServerLevel mundo, Obreiro o, int t) {
			final GaloEntity eu = o.corpo, ele = outro.corpo;
			final boolean golpe = folgado && t >= 30 && t < 50 && outro.afazer instanceof NoPonto;
			outro.visita = golpe ? null : eu;
			if (t == 12)
				eu.tocar(folgado ? "olhar" : GaloEntity.CANTAR);
			else if (golpe && t == 34)
				eu.trabalhar(((NoPonto) outro.afazer).ponto.talento());
			else if (t == 54)
				ele.tocar(folgado ? GaloEntity.EXIBIR : GaloEntity.CANTAR);
			else if (folgado && t == 80) {
				eu.tocar("sacudir");
				PoleiroVida.penas(mundo, eu, 3);
			}
			return t < 110;
		}

		@Override
		void largar(Obreiro o) {
			outro.visita = null;
		}
	}

	/** Leva na cabeça uma coisa de um lugar para outro e a põe no chão. */
	private static final class Levar extends Afazer {
		private final Ponto.Carreto carreto;

		Levar(Ponto.Carreto carreto) {
			this.carreto = carreto;
		}

		@Override
		Vec3 perto() {
			return carreto.ate();
		}

		@Override
		boolean fazer(ServerLevel mundo, Obreiro o, int t) {
			if (t == 1)
				o.corpo.trabalhar(Talento.CARGA);
			if (t == 8) {
				o.corpo.levar(ItemStack.EMPTY);
				carreto.chegou().accept(mundo, o.corpo);
			}
			return t < 18;
		}

		@Override
		boolean desiste(Obreiro o) {
			return true; // não dá para chegar lá: deixa aqui mesmo
		}

		@Override
		void largar(Obreiro o) {
			o.corpo.levar(ItemStack.EMPTY);
		}
	}

	/** Pega a carga no posto, ou no chão, e põe em cima da cabeça. */
	private static final class Buscar extends Afazer {
		private final Viagem v;
		private final Vec3 onde;

		Buscar(Viagem v) {
			this.v = v;
			this.onde = v.deOnde();
		}

		@Override
		Vec3 perto() {
			return onde;
		}

		@Override
		boolean fazer(ServerLevel mundo, Obreiro o, int t) {
			if (t == 1) {
				o.corpo.abrir(v.origem()); // quem arruma abre o baú de onde tira
				o.corpo.trabalhar(Talento.CARGA);
			}
			if (t == 11) {
				o.carga = v;
				o.corpo.levar(v.oque(), GaloEntity.pilha(v.oque().getCount()));
				if (v.solto() != null)
					o.corpo.take(v.solto(), v.oque().getCount());
				som(mundo, o.corpo, SoundEvents.ITEM_PICKUP, 0.2f, 1.2f);
			}
			return t < 18;
		}

		@Override
		void largar(Obreiro o) {
			o.corpo.abrir(null);
		}
	}

	/** Leva a carga até o baú: abre a tampa, guarda e fecha. */
	private static final class Guardar extends Afazer {
		private final Viagem v;

		Guardar(Viagem v) {
			this.v = v;
		}

		@Override
		Vec3 perto() {
			return v.bau().getCenter();
		}

		@Override
		boolean fazer(ServerLevel mundo, Obreiro o, int t) {
			if (t == 1)
				o.corpo.abrir(v.bau());
			if (t == 6)
				o.corpo.trabalhar(Talento.CARGA);
			if (t == 12) // debruçado no baú: é aí que a carga escorrega da cabeça
				o.corpo.levar(ItemStack.EMPTY);
			return t < 24;
		}

		@Override
		void largar(Obreiro o) {
			o.corpo.levar(ItemStack.EMPTY);
			o.corpo.abrir(null);
		}
	}

	/** Quem cuida vai primeiro a quem está ferido na base, e depois a cada colega. */
	private @Nullable Afazer cuidar(ServerLevel mundo, Obreiro o) {
		if (o.afazer == null && o.chegou && o.lugar != null && !(o.aToa > 0)) {
			o.aToa = 1;
			return new Espera(100); // acabou uma visita: respira antes da outra
		}
		o.aToa = 0;
		for (Player p : mundo.players())
			if (p.isAlive() && !p.isSpectator() && p.getHealth() < p.getMaxHealth() && casa.turma().alcanca(p.blockPosition()))
				return new Cuidar(p);
		final List<GaloEntity> outros = casa.vida.corpos().stream().filter(c -> c != o.corpo && !c.isRemoved() && !c.isDormindo()).toList();
		return outros.isEmpty() ? null : new Cuidar(outros.get(o.corpo.getRandom().nextInt(outros.size())));
	}

	private final class Cuidar extends Afazer {
		private final LivingEntity quem;

		Cuidar(LivingEntity quem) {
			this.quem = quem;
		}

		@Override
		Vec3 perto() {
			return quem.position();
		}

		@Override
		Vec3 foco() {
			return quem.getEyePosition();
		}

		@Override
		boolean vale(Obreiro o) {
			return quem.isAlive() && casa.turma().cuida(o.id) && casa.turma().alcanca(quem.blockPosition());
		}

		@Override
		boolean fazer(ServerLevel mundo, Obreiro o, int t) {
			if (t % 10 == 9 && quem.distanceTo(o.corpo) > LONGE + 1) {
				ir(mundo, o, null, perto(), mundo.getGameTime());
				return true;
			}
			if (t % 40 == 5)
				o.corpo.trabalhar(Talento.CUIDADO);
			if (t % 40 == 15) {
				mundo.sendParticles(Miudos.CORACAO, quem.getX(), quem.getY(1), quem.getZ(), 2, 0.25, 0.15, 0.25, 0);
				if (quem instanceof GaloEntity c)
					c.tocar("sacudir");
			}
			return t < 80;
		}
	}

	/** De manhã, todos em volta do cocho. */
	private static final class Comer extends Afazer {
		private final Vec3 onde;

		Comer(BlockPos cocho) {
			this.onde = cocho.getCenter();
		}

		@Override
		Vec3 perto() {
			return onde;
		}

		@Override
		boolean fazer(ServerLevel mundo, Obreiro o, int t) {
			if (t % 30 == 5) {
				o.corpo.tocar("ciscar");
				mundo.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.WHEAT_SEEDS)), onde.x, onde.y + 0.2, onde.z, 4, 0.25, 0.05, 0.25, 0.03);
				som(mundo, o.corpo, SoundEvents.PARROT_EAT, 0.3f, 0.9f + o.corpo.getRandom().nextFloat() * 0.3f);
			}
			return t < 160;
		}
	}
}
