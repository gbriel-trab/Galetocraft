package br.galetocraft.trabalho.obra;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.trabalho.base.Parado;
import br.galetocraft.trabalho.companheiro.Arvore;
import br.galetocraft.trabalho.companheiro.Natureza;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Uma obra em andamento. O mundo é o estado dela: a cada serviço ela olha o que já está como na planta e faz o que falta. Por isso
 * parar no meio, quebrar um pedaço ou pôr um bloco com a mão não a confundem. O que ela guarda é a conta do material, e quais blocos
 * foram os galetos que puseram: só esses se desfazem.
 */
final class Canteiro {
	/** Uma coisa a pôr de uma vez: um passo da planta ou um bloco do alicerce ({@code chao}). */
	record Peca(int indice, BlockPos[] onde, BlockState[] estado, @Nullable CompoundTag memoria, int[] custo, boolean chao) {
		/** A terra do alicerce é de graça, e fica quando a casa sai. */
		boolean terra() {
			return chao && custo == NADA;
		}
	}

	/** O que dá para fazer com uma peça agora. */
	private enum Vez {
		/** Já está lá, ou há outra coisa no lugar: a obra passa por ela. */
		RESOLVIDA,
		NO_AR,
		/** Ainda não tem onde se apoiar. */
		SOLTA, FALTA_MATERIAL, COM_GENTE, PODE
	}

	private static final int[] NADA = new int[Material.values().length], MUITO = new int[Material.values().length];
	private static final BlockState PEDREGULHO = Blocks.COBBLESTONE.defaultBlockState();

	static {
		Arrays.fill(MUITO, Integer.MAX_VALUE / 2);
	}

	static final Codec<Canteiro> CODEC = RecordCodecBuilder.create(i -> i.group(
			Encaixe.CODEC.fieldOf("casa").forGetter(c -> c.casa),
			Codec.BOOL.optionalFieldOf("gratis", false).forGetter(c -> c.gratis),
			Fase.CODEC.fieldOf("fase").forGetter(c -> c.fase),
			Codec.INT.listOf().optionalFieldOf("saldo", List.of()).forGetter(c -> Arrays.stream(c.saldo).boxed().toList()),
			Codec.unboundedMap(BuiltInRegistries.ITEM.byNameCodec(), Codec.INT).optionalFieldOf("pago", Map.of()).forGetter(c -> c.pago),
			ExtraCodecs.BIT_SET.optionalFieldOf("nossos", new BitSet()).forGetter(c -> c.nossos)).apply(i, Canteiro::new));

	private final Encaixe casa;
	private final Planta planta;
	/** Obra de quem está no modo criativo: não gasta, e ao desfazer não devolve. */
	private final boolean gratis;
	private Fase fase;
	/** Material que já saiu dos baús e ainda não virou bloco, em décimos. */
	private final int[] saldo = new int[Material.values().length];
	/** O que saiu dos baús: ao desfazer, é isto que volta. */
	private final Map<Item, Integer> pago = new TreeMap<>(Comparator.comparing(BuiltInRegistries.ITEM::getKey));
	/** Os lugares em que o bloco é deles: primeiro os da planta, depois os do alicerce, camada por camada para baixo. */
	private final BitSet nossos;

	// o que se refaz olhando o mundo
	private final List<Peca> pecas = new ArrayList<>();
	private @Nullable List<Peca> alicerce, aTirar;
	private final BitSet noAr = new BitSet();
	/** O material dos blocos que estão no ar: já tem dono. */
	private final int[] reserva = new int[Material.values().length];
	/** A primeira peça que falta, a próxima a olhar, e se nesta volta alguma foi posta. */
	private int comeco, olho;
	private boolean andou;
	/** Como estava da última vez que se olhou a obra inteira: havia o que fazer? Por que não? O que tinha acabado nos baús? */
	private boolean pode;
	private @Nullable Parado porque;
	private final boolean[] acabou = new boolean[Material.values().length];
	private int prontas;
	private int[] falta = NADA;
	private @Nullable BlockPos foco;

	Canteiro(Encaixe casa, boolean gratis) {
		this(casa, gratis, Fase.LIMPAR, List.of(), Map.of(), new BitSet());
	}

	private Canteiro(Encaixe casa, boolean gratis, Fase fase, List<Integer> saldo, Map<Item, Integer> pago, BitSet nossos) {
		this.casa = casa;
		this.planta = casa.planta();
		this.gratis = gratis;
		this.fase = fase;
		for (int m = 0; m < Math.min(saldo.size(), this.saldo.length); m++)
			this.saldo[m] = saldo.get(m);
		this.pago.putAll(pago);
		this.nossos = (BitSet) nossos.clone();
		for (Planta.Passo p : planta.passos()) {
			final int n = p.lugares().length;
			final BlockPos[] onde = new BlockPos[n];
			final BlockState[] estado = new BlockState[n];
			for (int i = 0; i < n; i++) {
				onde[i] = casa.onde(p.lugares()[i]);
				estado[i] = casa.estado(p.lugares()[i]);
			}
			pecas.add(new Peca(p.lugar(), onde, estado, planta.memoria(p.lugar()), p.custo(), false));
		}
		recomecar();
	}

	private void recomecar() {
		olho = fase == Fase.LIMPAR ? planta.lugares() - 1 : 0;
		comeco = 0;
		andou = false;
		alicerce = null;
		aTirar = null;
		porque = null;
	}

	private void passar(Fase nova) {
		fase = nova;
		recomecar();
	}

	// ---------------------------------------------------------------- o que perguntam dela

	Encaixe casa() {
		return casa;
	}

	Fase fase() {
		return fase;
	}

	boolean gratis() {
		return gratis;
	}

	/** O bloco em que se mexeu por último. */
	@Nullable BlockPos foco() {
		return foco;
	}

	/** Quantas peças já estão prontas (ao desfazer, quantas ainda estão de pé), e quantas são. */
	int prontas() {
		return Math.min(total(), switch (fase) {
			case PRONTA -> total();
			case DESFAZER -> nossos.cardinality();
			default -> prontas;
		});
	}

	int total() {
		return pecas.size();
	}

	/** Quanto falta de cada material, em décimos, além do que há nos baús ({@link #conferir}). */
	int[] falta() {
		return falta;
	}

	/** O que impede o serviço agora; null = há o que fazer. */
	@Nullable Parado impede(Terreno t) {
		return switch (fase) {
			case LIMPAR -> null;
			case LEVANTAR -> porque;
			case PRONTA -> Parado.SEM_PEDIDO;
			case DESFAZER -> t.cheio() ? Parado.CHEIO : null;
		};
	}

	/** Olha a obra inteira outra vez: o que falta, o que alguém quebrou, e se já há material para o que ficou para trás. */
	void conferir(Terreno t) {
		if (fase == Fase.LIMPAR) { // antes da primeira parede falta a casa inteira, menos o que já há nos baús
			final int[] ha = gratis ? MUITO : t.estoque();
			falta = new int[NADA.length];
			for (Material m : Material.values())
				falta[m.ordinal()] = Math.max(0, planta.custo(m) - ha[m.ordinal()]);
		}
		if (fase != Fase.LEVANTAR)
			return;
		alicerce = faltaDeChao(t.mundo());
		final int[] precisa = new int[NADA.length], estoque = gratis ? NADA : t.estoque();
		int primeira = pecas.size();
		boolean material = false, gente = false;
		pode = false;
		prontas = 0;
		for (int i = 0; i < alicerce.size() + pecas.size(); i++) {
			final boolean doAlicerce = i < alicerce.size();
			final Peca p = doAlicerce ? alicerce.get(i) : pecas.get(i - alicerce.size());
			final Vez v = vez(t, p, estoque, pode);
			if (v == Vez.RESOLVIDA) {
				prontas += doAlicerce ? 0 : 1;
				continue;
			}
			if (!doAlicerce)
				primeira = Math.min(primeira, i - alicerce.size());
			for (int m = 0; m < precisa.length; m++)
				precisa[m] += p.custo[m];
			pode |= v == Vez.PODE || v == Vez.NO_AR;
			material |= v == Vez.FALTA_MATERIAL;
			gente |= v == Vez.COM_GENTE;
		}
		for (int m = 0; m < precisa.length; m++)
			precisa[m] = gratis ? 0 : Math.max(0, precisa[m] - saldo[m] - estoque[m]);
		falta = precisa;
		porque = pode ? null : material ? Parado.SEM_MATERIAL : gente ? Parado.ESPERANDO : null;
		Arrays.fill(acabou, false);
		comeco = olho = primeira;
		andou = false;
	}

	/** @param basta já se sabe que há o que fazer: chega de saber se esta falta fazer, sem saber se dá */
	private Vez vez(Terreno t, Peca p, int[] estoque, boolean basta) {
		if (noAr.get(p.indice))
			return Vez.NO_AR;
		final LevelReader mundo = t.mundo();
		boolean feita = true;
		for (int i = 0; i < p.onde.length; i++) {
			final BlockState ali = mundo.getBlockState(p.onde[i]);
			if (Planta.igual(ali, p.estado[i]))
				continue;
			if (!cede(ali))
				return Vez.RESOLVIDA;
			feita = false;
		}
		if (feita || p.estado[0].getBlock() instanceof LiquidBlock && t.aguaSeca())
			return Vez.RESOLVIDA;
		if (basta)
			return Vez.PODE;
		if (!t.pode(p.onde[0]))
			return Vez.RESOLVIDA;
		if (!Planta.fica(mundo, p.onde[0], p.estado[0]))
			return Vez.SOLTA;
		if (!gratis)
			for (int m = 0; m < p.custo.length; m++)
				if (p.custo[m] > 0 && saldo[m] - reserva[m] + estoque[m] < p.custo[m])
					return Vez.FALTA_MATERIAL;
		for (int i = 0; i < p.onde.length; i++)
			if (!t.vago(p.onde[i], p.estado[i]))
				return Vez.COM_GENTE;
		return Vez.PODE;
	}

	/** Durante a obra, o bloco que ela pode tirar do caminho: mato que nasceu, areia que caiu, água. O resto alguém pôs, e fica. */
	private static boolean cede(BlockState ali) {
		return ali.isAir() || !ali.hasBlockEntity() && (ali.canBeReplaced() || ali.getBlock() instanceof VegetationBlock || ali.is(BlockTags.SNOW)
				|| Natureza.natural(ali) && (ali.getBlock() instanceof FallingBlock || ali.getBlock() instanceof LeavesBlock));
	}

	// ---------------------------------------------------------------- os serviços

	/** Faz até {@code quantos} serviços e diz quantos fez. */
	int servir(Terreno t, int quantos) {
		int fez = 0;
		while (fez < quantos && servico(t))
			fez++;
		return fez;
	}

	private boolean servico(Terreno t) {
		if (fase == Fase.LIMPAR && !limpar(t))
			passar(Fase.LEVANTAR);
		return switch (fase) {
			case LIMPAR -> true;
			case LEVANTAR -> levantar(t);
			case PRONTA -> false;
			case DESFAZER -> desfazer(t);
		};
	}

	/** De cima para baixo, o que o mundo pôs onde a casa vai ficar. False = não há mais nada. */
	private boolean limpar(Terreno t) {
		int tirou = 0;
		while (tirou < Custos.LIMPAR) {
			if (olho < 0) {
				if (!andou)
					break;
				olho = planta.lugares() - 1; // a areia de cima pode ter caído
				andou = false;
			}
			tirou += derrubar(t, olho--);
		}
		andou |= tirou > 0;
		return tirou > 0;
	}

	private int derrubar(Terreno t, int lugar) {
		final BlockState pede = casa.estado(lugar);
		if (pede == null)
			return 0;
		final BlockPos p = casa.onde(lugar);
		final BlockState ali = t.mundo().getBlockState(p);
		if (ali.isAir() || ali.getBlock() instanceof LiquidBlock || ali.hasBlockEntity() || !Natureza.natural(ali) || Planta.igual(ali, pede))
			return 0;
		if (lugar < planta.largura() * planta.fundo() && planta.chao(lugar) != Planta.Chao.BLOCO && firme(t.mundo(), p))
			return 0;
		if (!Natureza.tora(ali))
			return tirar(t, p);
		final Arvore a = Arvore.achar(t.mundo(), p);
		int n = 0;
		if (a != null)
			for (BlockPos tora : a.toras())
				n += tirar(t, tora);
		return n;
	}

	private int tirar(Terreno t, BlockPos p) {
		if (!t.pode(p) || !t.limpar(p))
			return 0;
		foco = p;
		return 1;
	}

	/** Este chão segura uma casa? Tronco e folha, não. */
	static boolean firme(LevelReader mundo, BlockPos p) {
		final BlockState s = mundo.getBlockState(p);
		return !Natureza.tora(s) && !(s.getBlock() instanceof LeavesBlock) && s.isFaceSturdy(mundo, p, Direction.UP);
	}

	/** O que falta de chão embaixo da casa, do mais fundo para o mais alto. */
	private List<Peca> faltaDeChao(LevelReader mundo) {
		final List<Peca> l = new ArrayList<>();
		final int area = planta.largura() * planta.fundo();
		for (int c = 0; c < area; c++) {
			if (planta.chao(c) == Planta.Chao.NADA)
				continue;
			final int topo = planta.chao(c) == Planta.Chao.BLOCO ? 1 : 0;
			int d = topo;
			while (d <= Custos.FUNDO && !firme(mundo, casa.onde(c).below(d)))
				d++;
			for (int e = d - 1; e >= topo; e--)
				l.add(base(c, e));
		}
		l.sort(Comparator.comparingInt(p -> p.onde[0].getY()));
		return l;
	}

	/** Embaixo desta coluna vai terra, que é de graça: quintal, canteiro e fundo de laguinho. Nas outras vai pedra. */
	static boolean ehTerra(Encaixe casa, int coluna) {
		final BlockState em = casa.planta().estado(coluna);
		return casa.planta().chao(coluna) == Planta.Chao.TERRA || em.is(BlockTags.DIRT) || em.is(BlockTags.SAND) || !em.getFluidState().isEmpty() || em.getBlock() instanceof VegetationBlock;
	}

	/** O bloco do alicerce desta coluna, {@code d} abaixo do chão: embaixo da parede vai a pedra da planta, ou pedregulho se ela é de outra coisa. */
	private Peca base(int coluna, int d) {
		final BlockState em = casa.estado(coluna);
		final boolean terra = ehTerra(casa, coluna);
		final BlockState s = d == 0 && (terra ? !em.is(Blocks.DIRT_PATH) : Arrays.equals(Custos.de(em), Custos.de(PEDREGULHO))) ? em : terra ? Blocks.DIRT.defaultBlockState() : PEDREGULHO;
		return new Peca(d == 0 ? coluna : planta.lugares() + (d - 1) * planta.largura() * planta.fundo() + coluna, new BlockPos[] { casa.onde(coluna).below(d) }, new BlockState[] { s }, null,
				terra ? NADA : Custos.de(s), true);
	}

	/** Lança a próxima peça que dá para pôr. False = por enquanto não há nenhuma. */
	private boolean levantar(Terreno t) {
		if (alicerce == null)
			conferir(t);
		int n = 0;
		for (Peca p : alicerce)
			if (n < Custos.ALICERCE && lancar(t, p))
				n++;
		if (n > 0)
			return true;
		while (true) {
			while (olho < pecas.size())
				if (lancar(t, pecas.get(olho++))) {
					andou = true;
					return true;
				}
			if (!andou)
				break;
			olho = comeco;
			andou = false;
		}
		// uma volta inteira sem nada para pôr: ou falta alguma coisa, ou há bloco no ar, ou acabou
		conferir(t);
		if (!pode && porque == null)
			terminar(t);
		return false;
	}

	private void terminar(Terreno t) {
		trocado(t);
		passar(Fase.PRONTA);
	}

	/** Se dá para pôr esta agora, separa o material e a joga. */
	private boolean lancar(Terreno t, Peca p) {
		if (vez(t, p, MUITO, false) != Vez.PODE || !pagar(t, p.custo))
			return false;
		noAr.set(p.indice);
		for (int m = 0; m < reserva.length; m++)
			reserva[m] += p.custo[m];
		foco = p.onde[0];
		t.lancar(p.onde[0], p.estado[0], false, () -> pousar(t, p));
		return true;
	}

	/** Tira dos baús o que falta para pagar isto. O que já saiu fica no saldo, mesmo se não der para tudo. */
	private boolean pagar(Terreno t, int[] custo) {
		if (gratis)
			return true;
		for (Material m : Material.values()) {
			final int i = m.ordinal();
			while (saldo[i] - reserva[i] < custo[i]) {
				final ItemStack s = acabou[i] ? ItemStack.EMPTY : t.gastar(m, custo[i] - saldo[i] + reserva[i]);
				acabou[i] = s.isEmpty();
				if (acabou[i])
					return false;
				saldo[i] += Custos.valor(s).decimos() * s.getCount();
				pago.merge(s.getItem(), s.getCount(), Integer::sum);
			}
		}
		return true;
	}

	/** O bloco pousou. Se nesse meio tempo alguém entrou no lugar dele, o material volta para o saldo e fica para depois. */
	private void pousar(Terreno t, Peca p) {
		noAr.clear(p.indice);
		for (int m = 0; m < reserva.length; m++)
			reserva[m] -= p.custo[m];
		if (fase != Fase.LEVANTAR || vez(t, p, MUITO, false) != Vez.PODE)
			return;
		for (BlockPos onde : p.onde)
			if (!t.mundo().getBlockState(onde).canBeReplaced() && !t.limpar(onde))
				return;
		for (int i = 0; i < p.onde.length; i++)
			t.por(p.onde[i], p.estado[i], i == 0 ? p.memoria : null);
		if (!p.terra())
			nossos.set(p.indice);
		if (!p.chao)
			prontas++;
		if (!gratis)
			for (int m = 0; m < saldo.length; m++)
				saldo[m] -= p.custo[m];
	}

	// ---------------------------------------------------------------- desfazer

	/** A partir de agora eles tiram o que puseram, de cima para baixo. */
	void desfazer() {
		if (fase != Fase.DESFAZER)
			passar(Fase.DESFAZER);
	}

	/** O que é deles, na ordem em que sai. */
	private List<Peca> aTirar() {
		if (aTirar == null) {
			final int area = planta.largura() * planta.fundo();
			final List<Peca> l = new ArrayList<>();
			for (int d = Custos.FUNDO; d >= 0; d--)
				for (int c = 0; c < area; c++)
					if (planta.chao(c) != Planta.Chao.NADA && (d > 0 || planta.chao(c) != Planta.Chao.BLOCO))
						l.add(base(c, d));
			l.addAll(pecas);
			l.removeIf(p -> !nossos.get(p.indice));
			aTirar = l.reversed();
		}
		return aTirar;
	}

	/** False = não há mais nada deles aqui: acabou. */
	private boolean desfazer(Terreno t) {
		final List<Peca> l = aTirar();
		int tirou = 0;
		for (; olho < l.size() && tirou < Custos.DESFAZER; olho++) {
			final Peca p = l.get(olho);
			nossos.clear(p.indice);
			boolean igual = true;
			for (int i = 0; i < p.onde.length; i++)
				igual &= t.pode(p.onde[i]) && Planta.igual(t.mundo().getBlockState(p.onde[i]), p.estado[i]) && !t.guardaCoisa(p.onde[i]);
			if (!igual)
				continue;
			foco = p.onde[0];
			t.lancar(p.onde[0], p.estado[0], true, () -> {});
			t.tirar(p.onde, p.indice < planta.largura() * planta.fundo() && planta.chao(p.indice) == Planta.Chao.BLOCO ? chaoDeVolta(t.mundo(), p.onde[0]) : Blocks.AIR.defaultBlockState());
			if (!gratis)
				for (int m = 0; m < saldo.length; m++)
					saldo[m] += p.custo[m];
			tirou++;
		}
		devolver(t);
		return tirou > 0;
	}

	/** O piso saiu: fecha o buraco com o chão que há em volta. */
	private static BlockState chaoDeVolta(LevelReader mundo, BlockPos p) {
		if (!firme(mundo, p.below()))
			return Blocks.AIR.defaultBlockState();
		for (Direction d : Direction.Plane.HORIZONTAL)
			if (mundo.getBlockState(p.relative(d)).is(Blocks.GRASS_BLOCK))
				return Blocks.GRASS_BLOCK.defaultBlockState();
		final BlockState embaixo = mundo.getBlockState(p.below());
		return Natureza.natural(embaixo) && !embaixo.is(BlockTags.DIRT) ? embaixo : Blocks.DIRT.defaultBlockState();
	}

	/** Já não resta nada para desfazer? */
	boolean desfeita(Terreno t) {
		return fase == Fase.DESFAZER && olho >= aTirar().size() && !t.cheio();
	}

	/** Devolve aos baús, do que saiu deles, o que o saldo já paga. */
	private void devolver(Terreno t) {
		pago.entrySet().removeIf(e -> {
			final Custos.Valor v = Custos.valor(new ItemStack(e.getKey()));
			if (v == null)
				return true;
			final int livre = saldo[v.material().ordinal()] - reserva[v.material().ordinal()], n = Math.min(e.getValue(), Math.max(0, livre) / v.decimos());
			if (n > 0) {
				saldo[v.material().ordinal()] -= n * v.decimos();
				guardar(t, e.getKey(), n);
				e.setValue(e.getValue() - n);
			}
			return e.getValue() == 0;
		});
	}

	private static void guardar(Terreno t, Item oque, int quantos) {
		final int cabe = new ItemStack(oque).getMaxStackSize();
		for (int falta = quantos; falta > 0; falta -= cabe)
			t.guardar(new ItemStack(oque, Math.min(falta, cabe)));
	}

	/** A obra acabou, foi desfeita ou largada: o saldo volta para os baús, nem que seja trocado em miúdos. */
	void trocado(Terreno t) {
		devolver(t);
		for (Material m : Material.values())
			for (Custos.Troco c : Custos.troco(m)) {
				final int n = Math.max(0, saldo[m.ordinal()]) / c.decimos();
				saldo[m.ordinal()] -= n * c.decimos();
				if (n > 0)
					guardar(t, c.oque(), n);
			}
	}

	/** Para as regras: o que há no saldo. */
	int[] testeSaldo() {
		return saldo.clone();
	}
}
