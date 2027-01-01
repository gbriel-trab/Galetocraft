package br.galetocraft.trabalho.obra;

import br.galetocraft.efeito.Miudos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.casa.PoleiroVida;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mundo.PenaDourada;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Baus;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.Servico;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import br.galetocraft.trabalho.base.Caixa;
import br.galetocraft.trabalho.base.Parado;
import br.galetocraft.trabalho.base.PostoDaBase;
import br.galetocraft.trabalho.base.PostosDaBase;
import br.galetocraft.trabalho.base.Turma;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A Prancheta de Obra: o dono escolhe uma casa, encaixa no terreno, e a turma a levanta bloco por bloco com o material dos baús. A conta
 * da obra mora no {@link Canteiro}; aqui ficam o mundo de verdade, os baús, o lugar de quem constrói e a festa do fim.
 */
public final class Prancheta extends PostoDaBase implements Caixa {
	/** De quantos em quantos ticks ela olha a obra inteira outra vez, quantos um bloco leva para voar até o lugar, e de quão longe se vê isso. */
	private static final int OLHA = 60, VOO = 8, SE_VE = 64;
	/** Quem ajudou há menos tempo que isto ainda é de onde os blocos saem. */
	private static final int AJUDA = 40;

	/** O que quem está por perto sabe da obra. A falta é de cada material, em décimos, na ordem de {@link Material}. */
	public record Vista(Encaixe casa, Fase fase, int prontas, List<Integer> falta) {
		static final Codec<Vista> CODEC = RecordCodecBuilder.create(i -> i.group(
				Encaixe.CODEC.fieldOf("casa").forGetter(Vista::casa),
				Fase.CODEC.fieldOf("fase").forGetter(Vista::fase),
				Codec.INT.fieldOf("prontas").forGetter(Vista::prontas),
				Codec.INT.listOf().fieldOf("falta").forGetter(Vista::falta)).apply(i, Vista::new));

		public int total() {
			return casa.planta().passos().size();
		}

		/** Quanto falta deste material, em décimos, além do que já há nos baús. */
		public int falta(Material m) {
			return m.ordinal() < falta.size() ? falta.get(m.ordinal()) : 0;
		}
	}

	private record Pouso(long quando, Runnable chegou) {}

	private final SimpleContainer caixa = new SimpleContainer(ESPACOS);
	/** O que voltou de uma casa desfeita e não coube em lugar nenhum: enquanto houver isto, o desfazer espera. */
	private final List<ItemStack> sobra = new ArrayList<>();
	private @Nullable Canteiro obra;
	/** No cliente, o que o servidor contou da obra. */
	private @Nullable Vista vista;

	// o que se refaz olhando o mundo
	private final Deque<Pouso> noAr = new ArrayDeque<>();
	private @Nullable List<BlockPos> baus;
	/** Onde os construtores ficam agora, de que lado da casa é, e em que altura estava a obra quando foram para lá. */
	private @Nullable Vec3 perto;
	private int lado, altura = Integer.MIN_VALUE;
	private int contadas = -1;
	/** Da última vez que se olhou, ainda havia obra a fazer: é quando isto deixa de ser verdade que há festa. */
	private boolean emObra;
	private @Nullable GaloEntity ajudante;
	/** De quem sai o bloco que está saindo agora (null = de qualquer um dos que estão aqui). */
	private @Nullable GaloEntity joga;
	private long ajudou;

	public Prancheta(BlockPos onde, BlockState estado) {
		super(PostosDaBase.memoria("prancheta"), onde, estado);
	}

	/** Liga tudo o que a obra usa. */
	public static void registrar() {
		Custos.registrar();
		Livro.registrar();
		Medicao.registrar();
		ObraNaTela.registrar();
		AjudarNaObra.registrar();
	}

	// ---------------------------------------------------------------- a obra

	/** O que se sabe da obra desta prancheta, dos dois lados (null = nenhuma). */
	public @Nullable Vista vista() {
		return obra == null ? vista : new Vista(obra.casa(), obra.fase(), obra.prontas(), Arrays.stream(obra.falta()).boxed().toList());
	}

	/** O dono encaixou uma casa: a obra começa. A de antes fica como está. */
	void comecar(ServerLevel mundo, Encaixe casa, boolean gratis) {
		largar(mundo);
		obra = new Canteiro(casa, gratis);
		recomecar();
		mudarDeLado(mundo);
	}

	/** Os construtores passam a tirar o que puseram. */
	void desfazer(ServerLevel mundo) {
		if (obra == null)
			return;
		pousar(true, 0);
		obra.desfazer();
		recomecar();
	}

	/** A obra fica como está, e o que sobrou do material volta para os baús. */
	void largar(ServerLevel mundo) {
		if (obra == null)
			return;
		pousar(true, 0);
		obra.trocado(new NoMundo(mundo));
		if (obra.fase().emObra())
			acertarVizinhos(mundo, obra.casa().caixa());
		obra = null;
		recomecar();
	}

	private void recomecar() {
		baus = null;
		emObra = false;
		altura = Integer.MIN_VALUE;
		contadas = -1;
		setChanged();
		mudou();
	}

	/** O pedaço de mundo da casa está aberto? Fechado, a obra espera: olhar um bloco de lá abriria o pedaço à força. */
	private boolean aberta(ServerLevel mundo) {
		final BoundingBox c = obra.casa().caixa();
		return mundo.hasChunksAt(c.minX(), c.minZ(), c.maxX(), c.maxZ());
	}

	@Override
	public void tick(ServerLevel mundo) {
		emObra |= obra != null && obra.fase().emObra();
		pousar(false, mundo.getGameTime());
		if (obra != null && obra.fase().emObra() && (baus == null || (mundo.getGameTime() + worldPosition.hashCode()) % OLHA == 0) && aberta(mundo)) {
			baus = acharBaus(mundo);
			obra.conferir(new NoMundo(mundo));
			mudou();
		}
		super.tick(mundo);
		if (obra != null)
			acompanhar(mundo);
		else if (!sobra.isEmpty() && (mundo.getGameTime() + worldPosition.hashCode()) % OLHA == 0) { // a obra parou com os baús cheios: o material sai quando couber
			baus = acharBaus(mundo);
			new NoMundo(mundo).cheio();
			setChanged();
		}
	}

	/** Os blocos que já chegaram ao lugar deles (ou todos). */
	private void pousar(boolean todos, long agora) {
		while (!noAr.isEmpty() && (todos || noAr.peek().quando <= agora))
			noAr.poll().chegou.run();
	}

	/** Anda com o que a obra anda: a conta que se vê, o lado em que se trabalha e o fim. */
	private void acompanhar(ServerLevel mundo) {
		if (obra.prontas() != contadas) {
			contadas = obra.prontas();
			setChanged();
			mudou();
		}
		if (obra.foco() != null && obra.foco().getY() != altura) {
			altura = obra.foco().getY();
			mudarDeLado(mundo);
		}
		if (obra.fase() == Fase.PRONTA && emObra) {
			emObra = false;
			terminar(mundo);
		} else if (obra.fase() == Fase.DESFAZER && obra.desfeita(new NoMundo(mundo)))
			largar(mundo);
	}

	private void terminar(ServerLevel mundo) {
		final BoundingBox c = obra.casa().caixa();
		acertarVizinhos(mundo, c);
		setChanged();
		mudou();
		Turma.obraPronta(mundo, BlockPos.containing(obra.casa().meio()), dono());
		final Vec3 telhado = new Vec3((c.minX() + c.maxX() + 1) / 2.0, c.maxY() + 1.2, (c.minZ() + c.maxZ() + 1) / 2.0);
		if (!devendo()) {
			for (int i = 0; i < 8; i++)
				PenaDourada.soltar(mundo, telhado.add(Math.cos(i * Math.PI / 4) * c.getXSpan() * 0.45, 0, Math.sin(i * Math.PI / 4) * c.getZSpan() * 0.45), 5);
			mundo.sendParticles(Miudos.BRILHO, telhado.x, (c.minY() + c.maxY()) / 2.0, telhado.z, 60, c.getXSpan() * 0.4, c.getYSpan() * 0.35, c.getZSpan() * 0.4, 0);
			mundo.playSound(null, telhado.x, telhado.y, telhado.z, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.7f, 1.1f);
		}
		for (GaloEntity g : construtores(mundo)) {
			g.tocar(GaloEntity.EXIBIR);
			Vozes.tocar(Vozes.Som.ALEGRIA, mundo, g, g.especie(), 0.5f);
			PoleiroVida.penas(mundo, g, 6);
		}
		final ServerPlayer dono = dono() == null ? null : mundo.getServer().getPlayerList().getPlayer(dono());
		if (dono != null)
			Recados.avisar(dono, Recados.Assunto.BASE, Textos.t("obra.pronta", Plantas.nome(obra.casa().planta().id())), ChatFormatting.GOLD, false, BlockPos.containing(obra.casa().meio()));
	}

	/** Enquanto a obra andava, os vizinhos não souberam de nada: a cerca de alguém encostada na casa agora se liga a ela, ou se solta. */
	private static void acertarVizinhos(ServerLevel mundo, BoundingBox c) {
		if (!mundo.hasChunksAt(c.minX() - 1, c.minZ() - 1, c.maxX() + 1, c.maxZ() + 1))
			return;
		for (BlockPos p : BlockPos.betweenClosed(c.minX() - 1, c.minY(), c.minZ() - 1, c.maxX() + 1, c.maxY() + 1, c.maxZ() + 1)) {
			final boolean x = p.getX() < c.minX() || p.getX() > c.maxX(), z = p.getZ() < c.minZ() || p.getZ() > c.maxZ();
			if (!x && !z && p.getY() <= c.maxY())
				continue;
			final BlockState s = mundo.getBlockState(p);
			if (!s.isAir())
				Block.updateOrDestroy(s, Block.updateFromNeighbourShapes(s, mundo, p), mundo, p, Block.UPDATE_ALL);
		}
	}

	// ---------------------------------------------------------------- o posto

	@Override
	public Talento talento() {
		return Talento.OBRA;
	}

	@Override
	protected double ticksPorServico() {
		return 20 * Custos.SEGUNDOS;
	}

	@Override
	public int lugares() {
		return Custos.CONSTRUTORES;
	}

	@Override
	protected @Nullable Parado impede(ServerLevel mundo) {
		return obra == null ? Parado.SEM_PEDIDO : !obra.fase().emObra() || !aberta(mundo) ? Parado.ESPERANDO : obra.impede(new NoMundo(mundo));
	}

	@Override
	protected int servir(ServerLevel mundo, int quantos) {
		final int fez = obra.servir(new NoMundo(mundo), quantos);
		setChanged();
		return fez;
	}

	@Override
	protected boolean chegouTudo(ServerLevel mundo) {
		return super.chegouTudo(mundo) && (obra == null || aberta(mundo));
	}

	/** Um companheiro faz até tantos serviços nela, com ou sem base por perto. Diz quantos fez; zero = por enquanto não há nenhum. */
	int ajudar(ServerLevel mundo, int quantos, @Nullable GaloEntity quem) {
		if (!temServico(mundo))
			return 0;
		estaAqui(mundo, quem);
		joga = quem;
		final int fez = servir(mundo, quantos);
		joga = null;
		return fez;
	}

	/** Este está na obra, com a mão na massa ou a caminho dela. */
	void estaAqui(ServerLevel mundo, @Nullable GaloEntity quem) {
		ajudante = quem;
		ajudou = mundo.getGameTime();
	}

	@Override
	public Servico comCorpo(UUID galeto) {
		return new Construtor(this);
	}

	/** Há um companheiro com a mão na massa? */
	@Override
	protected boolean ajudado(ServerLevel mundo) {
		return ajudante != null && !ajudante.isRemoved() && mundo.getGameTime() - ajudou < AJUDA;
	}

	/** Alguém ainda pode ajudar aqui, agora ou daqui a pouco? */
	boolean temObra() {
		return obra != null && obra.fase().emObra() && ligado();
	}

	@Override
	public Vec3 foco() {
		final BlockPos p = obra == null ? null : obra.foco();
		return p == null ? super.foco() : Vec3.atCenterOf(p);
	}

	@Override
	public Vec3 perto() {
		return perto == null || obra == null ? super.foco() : perto;
	}

	/** O próximo lado da casa em que se pode ficar em pé, do lado de fora, no meio da parede. */
	private void mudarDeLado(ServerLevel mundo) {
		perto = null;
		final BoundingBox c = obra.casa().caixa();
		final double x = (c.minX() + c.maxX() + 1) / 2.0, z = (c.minZ() + c.maxZ() + 1) / 2.0;
		for (int i = 0; i < 4 && perto == null; i++) {
			final Direction d = Direction.from2DDataValue(lado = (lado + 1) % 4);
			for (int dy : new int[] { 1, 4, -2, -5 }) {
				final Vec3 p = PoleiroVida.chao(mundo, new Vec3(x + d.getStepX() * (c.getXSpan() / 2.0 + 1.5), c.minY() + dy, z + d.getStepZ() * (c.getZSpan() / 2.0 + 1.5)), 0.9, 1.4);
				if (p != null) {
					perto = p.add(0, 0.2, 0);
					break;
				}
			}
		}
	}

	/** Os corpos de quem constrói agora: a turma da base e o companheiro que ajuda. */
	private List<GaloEntity> construtores(ServerLevel mundo) {
		final List<GaloEntity> l = new ArrayList<>();
		if (base() != null && mundo.isLoaded(base()) && mundo.getBlockEntity(base()) instanceof PoleiroMemoria p)
			l.addAll(p.lida().quemEsta(this));
		if (ajudado(mundo))
			l.add(ajudante);
		return l;
	}

	/** Da mão de quem um bloco sai: a de um dos construtores ou, sem ninguém à vista, a da própria prancheta. */
	private Vec3 deOnde(ServerLevel mundo) {
		final List<GaloEntity> l = joga != null ? List.of(joga) : construtores(mundo);
		if (l.isEmpty())
			return Vec3.atBottomCenterOf(worldPosition).add(0, 1.1, 0);
		final GaloEntity g = l.get(mundo.getRandom().nextInt(l.size()));
		return g.position().add(0, g.getBbHeight() * 0.8, 0);
	}

	/** Os baús que servem a esta obra: os da base ou, sem base, os que há em volta e não são da base de outra pessoa. */
	private List<BlockPos> acharBaus(ServerLevel mundo) {
		final List<BlockPos> l;
		if (base() != null && mundo.isLoaded(base()) && mundo.getBlockEntity(base()) instanceof PoleiroMemoria p)
			l = p.turma().baus(mundo);
		else {
			final List<PoleiroMemoria> dosOutros = Moradores.poleiros(mundo).filter(o -> !o.daVila() && o.dono() != null && !o.dono().equals(dono())).toList();
			l = Baus.perto(mundo, worldPosition, Custos.BAUS_RAIO, Custos.BAUS_ALTURA).stream().filter(b -> dosOutros.stream().noneMatch(o -> o.turma().alcanca(b))).toList();
		}
		// o que volta de uma casa que se desfaz não vai para os baús dela: eles também vão sair
		return obra == null || obra.fase() != Fase.DESFAZER ? l : l.stream().filter(b -> !obra.casa().caixa().isInside(b)).toList();
	}

	// ---------------------------------------------------------------- o material

	/** Quanto há de cada material aqui e nos baús, em décimos. */
	int[] estoque(ServerLevel mundo) {
		final int[] n = new int[Material.values().length];
		final java.util.function.Consumer<ItemStack> soma = s -> {
			final Custos.Valor v = Custos.valor(s);
			if (v != null)
				n[v.material().ordinal()] += v.decimos() * s.getCount();
		};
		caixa.items.forEach(soma);
		Baus.olhar(mundo, baus(mundo), soma);
		return n;
	}

	private List<BlockPos> baus(ServerLevel mundo) {
		return baus == null ? acharBaus(mundo) : baus;
	}

	/** Passa da mochila para cá o que faz falta na obra, até encher. Diz quantas coisas vieram. */
	int entregar(ServerPlayer quem) {
		if (obra == null || obra.fase() != Fase.LEVANTAR && obra.fase() != Fase.LIMPAR || !aberta(quem.level()))
			return 0;
		final NoMundo t = new NoMundo(quem.level());
		obra.conferir(t);
		final int[] falta = obra.falta().clone();
		int vieram = 0;
		for (ItemStack s : quem.getInventory()) {
			final Custos.Valor v = Custos.valor(s);
			if (v == null || falta[v.material().ordinal()] <= 0)
				continue;
			final ItemStack vai = s.copyWithCount(Math.min(s.getCount(), Math.ceilDiv(falta[v.material().ordinal()], v.decimos())));
			final int quer = vai.getCount();
			Baus.guardar(caixa, vai);
			final int foi = quer - vai.getCount();
			s.shrink(foi);
			falta[v.material().ordinal()] -= foi * v.decimos();
			vieram += foi;
		}
		if (vieram > 0) {
			quem.level().playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4f, 0.8f);
			obra.conferir(t);
			setChanged();
			mudou();
		}
		return vieram;
	}

	/** O mundo e os baús de verdade, em nome do dono. */
	private final class NoMundo implements Terreno {
		private final ServerLevel mundo;

		NoMundo(ServerLevel mundo) {
			this.mundo = mundo;
		}

		@Override
		public LevelReader mundo() {
			return mundo;
		}

		@Override
		public boolean pode(BlockPos p) {
			return Maos.pode(mundo, porQuem(mundo), p);
		}

		/** Quem ocupa o lugar que este bloco vai tomar. */
		private List<Entity> noCaminho(BlockPos p, BlockState s) {
			final VoxelShape forma = s.getCollisionShape(mundo, p, CollisionContext.empty());
			if (forma.isEmpty())
				return List.of();
			final VoxelShape ali = forma.move(p);
			return mundo.getEntities(null, ali.bounds()).stream().filter(e -> !e.isRemoved() && e.blocksBuilding && Shapes.joinIsNotEmpty(ali, Shapes.create(e.getBoundingBox()), BooleanOp.AND)).toList();
		}

		/** Galeto da base ou companheiro sai da frente sozinho. */
		private static boolean sai(Entity e) {
			return e instanceof GaloEntity g && (g.papel() == Papel.MORADOR || g.papel() == Papel.COMPANHIA) && !g.isVehicle();
		}

		@Override
		public boolean vago(BlockPos p, BlockState s) {
			return noCaminho(p, s).stream().allMatch(NoMundo::sai);
		}

		@Override
		public void por(BlockPos p, BlockState s, @Nullable CompoundTag memoria) {
			for (Entity e : noCaminho(p, s))
				PoleiroVida.comPenas(mundo, (GaloEntity) e, Prancheta.this.perto());
			mundo.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			final BlockEntity b = mundo.getBlockEntity(p);
			if (b != null && memoria != null)
				b.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, mundo.registryAccess(), memoria));
			if (b instanceof PoleiroMemoria casa)
				casa.tomarPosse(dono(), nomeDoDono());
			mundo.gameEvent(GameEvent.BLOCK_PLACE, p, GameEvent.Context.of(s));
		}

		@Override
		public boolean limpar(BlockPos p) {
			final List<ItemStack> deu = Maos.quebrar(mundo, porQuem(mundo), p, Maos.picareta(Talentos.NIVEL_MAXIMO), null);
			if (deu == null)
				return false;
			if (!obra.gratis())
				deu.forEach(this::doMato);
			return true;
		}

		/** O que o mato deu vai para os baús; o que serve na obra cabe aqui também; o resto fica no chão, ao lado da prancheta. */
		private void doMato(ItemStack s) {
			final ItemStack resto = Baus.guardar(mundo, baus(mundo), s, false);
			if (Custos.valor(resto) != null)
				Baus.guardar(caixa, resto);
			if (!resto.isEmpty())
				Block.popResource(mundo, worldPosition, resto);
		}

		@Override
		public void tirar(BlockPos[] onde, BlockState fica) {
			for (BlockPos p : onde)
				mundo.setBlock(p, fica, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
		}

		@Override
		public boolean guardaCoisa(BlockPos p) {
			final BlockEntity b = mundo.getBlockEntity(p);
			return b instanceof Container c && !c.isEmpty() || b instanceof PoleiroMemoria casa && !casa.retratos().isEmpty() || b instanceof LecternBlockEntity l && l.hasBook()
					|| b instanceof CampfireBlockEntity f && f.getItems().stream().anyMatch(i -> !i.isEmpty());
		}

		@Override
		public void lancar(BlockPos p, BlockState s, boolean volta, Runnable chegou) {
			final Vec3 alvo = Vec3.atCenterOf(p);
			final List<ServerPlayer> veem = devendo() ? List.of() : PlayerLookup.tracking(mundo, p).stream().filter(j -> j.position().closerThan(alvo, SE_VE)).toList();
			if (!veem.isEmpty()) {
				final ObraNaTela.Voo voo = new ObraNaTela.Voo(p, deOnde(mundo), s, volta);
				veem.forEach(j -> ServerPlayNetworking.send(j, voo));
			}
			if (veem.isEmpty() || volta)
				chegou.run();
			else
				noAr.add(new Pouso(mundo.getGameTime() + VOO, chegou));
		}

		@Override
		public ItemStack gastar(Material m, int decimos) {
			final ItemStack[] melhor = { ItemStack.EMPTY };
			final java.util.function.Consumer<ItemStack> escolhe = s -> {
				final Custos.Valor v = Custos.valor(s);
				if (v != null && v.material() == m && (melhor[0].isEmpty() || Custos.vez(s) < Custos.vez(melhor[0])))
					melhor[0] = s;
			};
			caixa.items.forEach(escolhe);
			final boolean aqui = !melhor[0].isEmpty();
			if (!aqui)
				Baus.olhar(mundo, baus(mundo), escolhe);
			if (melhor[0].isEmpty())
				return ItemStack.EMPTY;
			final Item qual = melhor[0].getItem();
			final int quer = Math.ceilDiv(decimos, Custos.valor(melhor[0]).decimos());
			int tirei = 0;
			if (aqui) {
				for (int i = 0; i < caixa.getContainerSize() && tirei < quer; i++)
					if (caixa.getItem(i).is(qual) && Custos.valor(caixa.getItem(i)) != null)
						tirei += caixa.removeItem(i, quer - tirei).getCount();
				setChanged();
			} else
				for (ItemStack s : Baus.tirar(mundo, baus(mundo), s -> s.is(qual) && Custos.valor(s) != null, quer))
					tirei += s.getCount();
			return new ItemStack(qual, tirei);
		}

		@Override
		public void guardar(ItemStack oque) {
			final ItemStack resto = Baus.guardar(mundo, baus(mundo), oque, false);
			Baus.guardar(caixa, resto);
			if (!resto.isEmpty())
				sobra.add(resto);
			setChanged();
		}

		@Override
		public boolean cheio() {
			if (sobra.isEmpty())
				return false;
			sobra.replaceAll(s -> Baus.guardar(mundo, baus(mundo), s, false));
			sobra.forEach(s -> Baus.guardar(caixa, s));
			sobra.removeIf(ItemStack::isEmpty);
			return !sobra.isEmpty();
		}

		@Override
		public int[] estoque() {
			return Prancheta.this.estoque(mundo);
		}

		@Override
		public boolean aguaSeca() {
			return mundo.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, worldPosition);
		}
	}

	// ---------------------------------------------------------------- a caixa

	@Override
	public SimpleContainer caixa() {
		return caixa;
	}

	@Override
	public boolean entra(ItemStack oque) {
		return Custos.valor(oque) != null;
	}

	/** Durante a obra, o que está aqui é dela. */
	@Override
	public int sobram(ItemStack oque) {
		return temObra() ? 0 : caixa.items.stream().filter(i -> ItemStack.isSameItemSameComponents(i, oque)).mapToInt(ItemStack::getCount).sum();
	}

	/** Quebraram a prancheta: a casa fica como está, e o que sobrou do material cai com ela (os nove espaços, o próprio Minecraft já solta). */
	@Override
	public void preRemoveSideEffects(BlockPos onde, BlockState estado) {
		if (level instanceof ServerLevel mundo) {
			largar(mundo);
			sobra.forEach(i -> Containers.dropItemStack(mundo, onde.getX(), onde.getY(), onde.getZ(), i));
			sobra.clear();
		}
		super.preRemoveSideEffects(onde, estado);
	}

	// ---------------------------------------------------------------- a tela

	@Override
	protected void abrir(ServerPlayer jogador) {
		ServerPlayNetworking.send(jogador, ObraNaTela.estado(this, jogador, true));
	}

	/** Esta prancheta está ao alcance de uma base do dono? */
	boolean naBase(ServerLevel mundo) {
		final UUID meu = dono();
		return meu != null && Moradores.poleiros(mundo).anyMatch(p -> meu.equals(p.dono()) && p.turma().alcanca(worldPosition));
	}

	/** Começou ou parou uma obra: a base manda gente (ou chama de volta) já, sem esperar a vez. */
	void chamarGente(ServerLevel mundo) {
		Moradores.poleiros(mundo).filter(p -> dono() != null && dono().equals(p.dono()) && p.turma().alcanca(worldPosition)).forEach(p -> p.turma().refazer());
	}

	@Override
	protected void paraVer(ValueOutput saida) {
		super.paraVer(saida);
		saida.storeNullable("vista", Vista.CODEC, vista());
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		caixa.items.clear();
		ContainerHelper.loadAllItems(entrada, caixa.items);
		sobra.clear();
		entrada.read("sobra", ItemStack.CODEC.listOf()).ifPresent(sobra::addAll);
		obra = entrada.read("obra", Canteiro.CODEC).orElse(null);
		vista = entrada.read("vista", Vista.CODEC).orElse(null);
		noAr.clear();
		baus = null;
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		ContainerHelper.saveAllItems(saida, caixa.items, false);
		if (!sobra.isEmpty())
			saida.store("sobra", ItemStack.CODEC.listOf(), sobra);
		saida.storeNullable("obra", Canteiro.CODEC, obra);
	}
}
