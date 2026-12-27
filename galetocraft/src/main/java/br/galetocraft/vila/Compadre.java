package br.galetocraft.vila;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.stream.IntStream;
import java.util.stream.StreamSupport;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.Memoria;
import br.galetocraft.casa.ColoFichas;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.galo.Individuo;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.companheiro.AoLado;
import it.unimi.dsi.fastutil.HashCommon;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O galeto que mora com uma pessoa da vila. De rua, ele anda atrás dela, cisca enquanto ela conversa, deita ao lado do banco quando ela
 * senta e entra em casa com ela; de banca, fica ao lado do balcão e faz a parte dele no serviço. Nasce e some com a pessoa, não é
 * salvo, e é sempre o mesmo, porque sai da semente da casa.
 */
public final class Compadre {
	/** Em blocos: até onde ele chega perto dela, a que distância vai atrás, e a partir de quanto só com um pulo. */
	private static final double PERTO = 1.5, LONGE = 3, PULA = 18;
	/** Blocos por segundo: atrás de quem passeia; atrasado ou brincando. */
	private static final double ANDANDO = 2.5, CORRENDO = 4.4;
	/** Quantos ticks leva para passar por uma porta, e quantos espera antes de procurar lugar outra vez. */
	static final int NA_PORTA = 12;
	private static final int PROCURA = 40, SEM_CAMINHO = 60, DEITA = 120;
	private static final String[] MANIAS = { "ciscar", "olhar", "sacudir", "ciscar" };

	private static final Map<GaloEntity, Compadre> TODOS = new WeakHashMap<>();

	private final Rotina dela;
	private final String especie, apelido;
	private final Individuo individuo;
	private final DadosDaVila.@Nullable Parceria parceria;
	private final RandomSource sorte;

	private @Nullable GaloEntity corpo;
	private boolean andando;
	private Vec3 antes = Vec3.ZERO;
	private int parado;
	private long procura, mania, desde;
	/** O lugar dele ao lado do balcão. */
	private @Nullable BlockPos posto;
	/** Para onde corre, brincando (null = segue a pessoa). */
	private @Nullable Vec3 corre;
	/** A porta por onde está passando, para fora ou para dentro. */
	private Povo.@Nullable Porta porta;
	private boolean saindo;
	private Vec3 de = Vec3.ZERO;

	private Compadre(Rotina dela, Especie e, Individuo individuo, String apelido, DadosDaVila.@Nullable Parceria parceria) {
		this.dela = dela;
		this.especie = e.id();
		this.individuo = individuo;
		this.apelido = apelido;
		this.parceria = parceria;
		this.sorte = dela.eu.getRandom();
	}

	static void registrar() {
		UseEntityCallback.EVENT.register((quem, mundo, mao, alvo, onde) -> {
			if (!(alvo instanceof GaloEntity g) || g.papel() != Papel.COMPANHIA || quem.isSpectator() || !(quem instanceof ServerPlayer p))
				return InteractionResult.PASS;
			final Compadre c = TODOS.get(g);
			if (c == null)
				return InteractionResult.PASS;
			if (mao == InteractionHand.MAIN_HAND)
				c.clicar(p, g);
			return InteractionResult.SUCCESS_SERVER;
		});
	}

	/** O galeto desta pessoa, ou null se ela não tem: um em cada tantos moradores (as crianças, metade), o aprendiz e quem vende o que pede ajuda. */
	static @Nullable Compadre de(Rotina dela) {
		final LugarMemoria casa = dela.casa;
		if (casa.vila() == null)
			return null;
		final RandomSource sorte = RandomSource.create(HashCommon.murmurHash3(casa.semente(dela.vaga) ^ 0xC04BAD5EL));
		final DadosDaVila.Parceria banca = casa.oficio() == null ? null : DadosDaVila.parceria(casa.oficio());
		if (casa.oficio() != null ? banca == null : sorte.nextInt(dela.crianca() ? 2 : DadosDaVila.COMPADRES) > 0 && !(dela instanceof Aprendiz))
			return null;
		final List<String> quais = banca != null ? banca.galetos() : deRua(DadosDaVila.galetos(casa.vila().estilo()));
		final Especie e = DadosGaletocraft.get().especie(quais.get(sorte.nextInt(quais.size())));
		return new Compadre(dela, e, Individuo.novo(e, sorte, sorte.nextIntBetweenInclusive(5, 16)), "#" + DadosDaVila.APELIDOS.get(sorte.nextInt(DadosDaVila.APELIDOS.size())), banca);
	}

	/** Os que andam pela rua com alguém: os pequenos daquela terra, e com poucos deles, também os Caipiras pequenos de outros lugares. */
	static List<String> deRua(List<String> daTerra) {
		final List<String> l = new ArrayList<>(daTerra.stream().filter(Compadre::pequeno).toList());
		if (l.size() < 3)
			StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false).filter(e -> Regras.caipira(e.raridade()) && pequeno(e.id()) && !l.contains(e.id())).map(Especie::id).forEach(l::add);
		return l;
	}

	private static boolean pequeno(String especie) {
		return ColoFichas.braco(especie) != null;
	}

	@Nullable GaloEntity corpo() {
		return corpo == null || corpo.isRemoved() ? null : corpo;
	}

	/** Este mesmo galeto, neste nível, para lutar por quem mora com ele. */
	EquipeTreinador.Guardado paraARinha(int nivel) {
		final Individuo quem = individuo.copia();
		quem.definirNivel(nivel);
		return new EquipeTreinador.Guardado(UUID.randomUUID(), especie, quem, Memoria.NOVA.comApelido(apelido));
	}

	boolean deBanca() {
		return parceria != null;
	}

	/** Está no meio de uma porta? */
	boolean naPorta() {
		return porta != null;
	}

	/** Corre na frente de uma criança? */
	boolean brincando() {
		return corre != null;
	}

	/** "o Teimoso", para se falar dele numa conversa. */
	Component comArtigo() {
		return comArtigo(individuo, apelido);
	}

	static Component comArtigo(Individuo quem, String apelido) {
		return Textos.t("apelido.artigo." + Apelidos.sexo(quem), Apelidos.apelido(quem, apelido));
	}

	Component nome() {
		return Apelidos.nome(especie, individuo, apelido);
	}

	// ---------------------------------------------------------------- a cada tick

	void tick(ServerLevel mundo) {
		final long agora = mundo.getGameTime();
		if (porta != null) {
			passar(mundo, agora);
			return;
		}
		final GaloEntity c = corpo();
		if (c == null) {
			if (agora >= procura && dela.naRua()) {
				procura = agora + PROCURA;
				aparecer(mundo);
			}
			return;
		}
		final Vec3 ela = dela.eu.position();
		if (plano(c.position(), ela) > PULA || Math.abs(c.getY() - ela.y) > 6 || c.isInWall()) { // ficou para trás: chega num pulo
			sumir(true);
			procura = agora + 5;
		} else if (corre != null)
			correr(c);
		else if (parceria != null && dela instanceof Vendedor v && v.noBalcao())
			naBanca(mundo, c, agora);
		else
			seguir(mundo, c, agora);
	}

	/** Atrás dela, a uns passos; parada ela, ele fica por ali. */
	private void seguir(ServerLevel mundo, GaloEntity c, long agora) {
		if (!c.levando().isEmpty()) // fechou a banca
			c.levar(ItemStack.EMPTY);
		final double meia = c.getBbWidth() / 2, longe = plano(c.position(), dela.eu.position());
		if (!andando && longe > LONGE + meia)
			andar(c);
		else if (andando && longe < PERTO + meia)
			parar(c, agora);
		if (andando) {
			ir(mundo, c, dela.eu.position(), longe > 2 * LONGE ? CORRENDO : ANDANDO, agora);
			return;
		}
		if (dela.eu.sentado() && agora - desde > DEITA && !c.isDormindo())
			c.setDormindo(true); // ela sentou: ele deita do lado
		else if (!dela.eu.sentado() && c.isDormindo())
			c.setDormindo(false);
		aToa(c, agora, comQuem());
	}

	/** Para quem ele olha quando ela está parada: o galeto de quem conversa com ela, ou ela. */
	private Entity comQuem() {
		final PovoEntity outra = dela.companhia();
		final GaloEntity o = outra == null || outra.rotina.compadre == null ? null : outra.rotina.compadre.corpo();
		return o != null ? o : dela.eu;
	}

	private void aToa(GaloEntity c, long agora, Entity olha) {
		if (c.isDormindo())
			return;
		if (agora / 70 % 3 != 0)
			c.getLookControl().setLookAt(olha, 20, 30);
		if (agora >= mania) {
			mania = agora + 80 + sorte.nextInt(140);
			c.tocar(olha instanceof GaloEntity && sorte.nextInt(3) == 0 ? GaloEntity.EXIBIR : MANIAS[sorte.nextInt(MANIAS.length)]);
		}
	}

	/** Ao lado do balcão, virado para o freguês: quando ela põe a mão no serviço, ele também põe. */
	private void naBanca(ServerLevel mundo, GaloEntity c, long agora) {
		if (posto == null)
			posto = doLado(mundo);
		final Vec3 la = Vec3.atBottomCenterOf(posto);
		if (plano(c.position(), la) > (andando ? 0.4 : 1.2)) {
			if (!andando)
				andar(c);
			ir(mundo, c, la, ANDANDO, agora);
			return;
		}
		parar(c, agora);
		final float giro = dela.casa.frente().toYRot();
		c.setYRot(Mth.rotLerp(0.3f, c.getYRot(), giro));
		c.setYBodyRot(c.getYRot());
		if (!parceria.leva().isEmpty() && c.levando().isEmpty())
			c.levar(new ItemStack(BuiltInRegistries.ITEM.getValue(parceria.leva().get(sorte.nextInt(parceria.leva().size())))));
		if (dela.eu.trabalhando() && (agora + c.getId()) % 45 == 0)
			c.trabalhar(parceria.trabalho());
		else if (!dela.eu.trabalhando())
			aToa(c, agora, dela.eu);
	}

	/** Um lugar livre dos lados da banca, sem tapar o balcão nem o canto de quem vem conversar. */
	private BlockPos doLado(ServerLevel mundo) {
		final BlockPos banca = dela.casa.getBlockPos();
		final Direction f = dela.casa.frente(), d = f.getClockWise();
		return IntStream.of(2, -2, 3, -3).boxed().flatMap(l -> IntStream.of(1, 0, 2, -1).mapToObj(q -> banca.relative(d, l).relative(f, q))).filter(p -> Rotina.livre(mundo, p)).findFirst()
				.orElse(banca.relative(f, 2).relative(d, 2));
	}

	// ---------------------------------------------------------------- brincar

	/** Corre para cá, sempre um pouco à frente da criança. */
	void correrPara(Vec3 onde) {
		if (corpo() == null)
			return;
		if (corre == null)
			andar(corpo);
		corre = onde;
	}

	/** Acabou a brincadeira: ele se sacode e canta. */
	void cansou() {
		if (corre == null)
			return;
		corre = null;
		if (corpo() instanceof GaloEntity c) {
			c.getMoveControl().setWait();
			c.tocar("sacudir");
			Coro.canta(c, 40);
		}
	}

	/** Numa roda sem nada no caminho: vai reto, mais depressa quanto mais falta. */
	private void correr(GaloEntity c) {
		c.ajudar(true);
		c.getMoveControl().setWantedPosition(corre.x, corre.y, corre.z, passo(c, Mth.clamp(plano(c.position(), corre) * 2.4, 2, CORRENDO)));
	}

	// ---------------------------------------------------------------- andar

	private void andar(GaloEntity c) {
		c.setDormindo(false);
		andando = true;
		parado = 0;
		antes = c.position();
		c.getNavigation().stop();
	}

	private void parar(GaloEntity c, long agora) {
		if (!andando)
			return;
		andando = false;
		desde = agora;
		mania = agora + 30 + sorte.nextInt(60);
		c.ajudar(false);
		c.getNavigation().stop();
	}

	/** Mais um passo para lá. Os caminhos são curtos, mas numa cidade são muitos: um por tick, como os da gente. */
	private void ir(ServerLevel mundo, GaloEntity c, Vec3 onde, double blocosPorSegundo, long agora) {
		c.ajudar(blocosPorSegundo > ANDANDO);
		if (((agora + c.getId()) % 15 == 0 || c.getNavigation().isDone()) && Povo.podeProcurarCaminho(mundo))
			c.getNavigation().moveTo(onde.x, onde.y, onde.z, passo(c, blocosPorSegundo));
		if (agora % 10 != 0)
			return;
		parado = c.position().closerThan(antes, 0.4) ? parado + 10 : 0;
		antes = c.position();
		if (parado >= SEM_CAMINHO) { // uma cerca, um degrau alto
			parado = 0;
			sumir(true);
			procura = agora + 5;
		}
	}

	private static double passo(GaloEntity c, double blocosPorSegundo) {
		return Math.sqrt(blocosPorSegundo / GaloEntity.K_VELOCIDADE) / c.getAttributeValue(Attributes.MOVEMENT_SPEED);
	}

	private static double plano(Vec3 a, Vec3 b) {
		return Math.hypot(a.x - b.x, a.z - b.z);
	}

	// ---------------------------------------------------------------- aparecer e sumir

	private void aparecer(ServerLevel mundo) {
		if (parceria != null && dela instanceof Vendedor v && v.noBalcao())
			posto = doLado(mundo);
		final BlockPos onde = parceria != null && posto != null && dela.eu.blockPosition().closerThan(posto, 6) ? posto : perto(mundo);
		if (onde == null || !por(mundo, Vec3.atBottomCenterOf(onde), dela.eu.getYRot()))
			return;
		if (dela.alguemVe(mundo))
			AoLado.penas(corpo);
	}

	/** Um chão livre a um ou dois passos dela, de preferência atrás. */
	private @Nullable BlockPos perto(ServerLevel mundo) {
		final BlockPos p = dela.eu.blockPosition();
		final Direction f = dela.eu.getDirection(), d = f.getClockWise();
		for (BlockPos c : List.of(p.relative(f, -2), p.relative(f, -1).relative(d), p.relative(f, -1).relative(d, -1), p.relative(d, 2), p.relative(d, -2), p.relative(f).relative(d), p.relative(f).relative(d, -1),
				p.relative(f, 2)))
			for (int dy = 0; dy >= -1; dy--)
				if (Rotina.livre(mundo, c.above(dy)))
					return c.above(dy);
		return null;
	}

	private boolean por(ServerLevel mundo, Vec3 onde, float giro) {
		final GaloEntity c = GaloEntity.porCopia(mundo, especie, individuo, Papel.COMPANHIA, onde, giro);
		if (c == null)
			return false;
		c.setInvulnerable(true);
		c.clearHome();
		c.guiar(true);
		c.setPathfindingMalus(PathType.WATER_BORDER, 0);
		c.ajudar(false);
		c.setCustomName(nome());
		TODOS.put(c, this);
		corpo = c;
		andando = false;
		desde = mundo.getGameTime();
		return true;
	}

	/** Some do mundo. Com penas, se é para alguém entender que ele pulou. */
	void sumir(boolean penas) {
		final GaloEntity c = corpo();
		if (c != null) {
			if (penas)
				AoLado.penas(c);
			c.discard();
		}
		corpo = null;
		porta = null;
		andando = false;
	}

	// ---------------------------------------------------------------- a porta

	/** Sai de casa na frente dela. Falso = ele não vai: ela sai sozinha. */
	boolean sair(ServerLevel mundo, Povo.Porta p) {
		if (!por(mundo, Rotina.dentro(p), p.dentro().getOpposite().toYRot()))
			return false;
		atravessar(p, true, mundo.getGameTime());
		return true;
	}

	/** Entra em casa atrás dela. Falso = já entrou, ou está longe demais para ela esperar. */
	boolean entrando(ServerLevel mundo, Povo.Porta p) {
		final GaloEntity c = corpo();
		if (c == null)
			return false;
		if (porta != null)
			return true;
		if (!c.position().closerThan(Vec3.atBottomCenterOf(p.fora()), 4.5)) {
			sumir(true);
			return false;
		}
		atravessar(p, false, mundo.getGameTime());
		return true;
	}

	private void atravessar(Povo.Porta p, boolean saindo, long agora) {
		porta = p;
		this.saindo = saindo;
		desde = agora;
		de = corpo.position();
		corpo.setDormindo(false);
		corpo.getNavigation().stop();
		corpo.setNoGravity(true);
	}

	/** Pela porta não há caminho para quem é bicho: ele vai em linha reta, de fora para o batente e para dentro. */
	private void passar(ServerLevel mundo, long agora) {
		final GaloEntity c = corpo();
		if (c == null) {
			porta = null;
			return;
		}
		final Vec3 fora = Vec3.atBottomCenterOf(porta.fora()), dentro = Rotina.dentro(porta);
		final double t = Math.min(1, (agora - desde) / (double) NA_PORTA);
		final Vec3 p = saindo ? de.lerp(fora.add(fora.subtract(dentro).multiply(1, 0, 1).normalize().scale(1.2)), t) : t < 0.5 ? de.lerp(fora, t * 2) : fora.lerp(dentro, t * 2 - 1);
		final Vec3 rumo = p.subtract(c.position());
		if (rumo.horizontalDistanceSqr() > 1e-4) {
			final float giro = Rotina.giro(c.position(), p);
			c.setYRot(giro);
			c.setYBodyRot(giro);
			c.setYHeadRot(giro);
		}
		c.setPos(p);
		c.setDeltaMovement(Vec3.ZERO);
		if (t < 1)
			return;
		porta = null;
		if (saindo) {
			c.setNoGravity(false);
			desde = agora;
		} else
			sumir(false);
	}

	// ---------------------------------------------------------------- falar com ele

	private void clicar(ServerPlayer p, GaloEntity c) {
		c.setDormindo(false);
		c.getLookControl().setLookAt(p, 40, 40);
		c.tocar("sacudir");
		Vozes.festejar(c);
		((ServerLevel) c.level()).sendParticles(ParticleTypes.HEART, c.getX(), c.getY(1) + 0.2, c.getZ(), 2, 0.2, 0.1, 0.2, 0);
		p.displayClientMessage(Textos.t(parceria != null ? "vila.parceiro" : "vila.compadre", nome(), dela.eu.getName()), true);
	}
}
