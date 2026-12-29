package br.galetocraft.trabalho.area;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.AteOBloco;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.Roca;
import br.galetocraft.trabalho.base.Estaca;
import br.galetocraft.trabalho.companheiro.Arvore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** O que há para fazer numa área, na ordem certa, e o que acontece com cada bloco. Quem anda e bica é o {@link Servente}. */
public abstract class Roteiro {
	/** Um bloco sem nenhum lado livre só vai depois de todos os que têm. */
	private static final double TAPADO = 1e6;

	protected final Estaca estaca;
	protected final Area area;
	/** O que já se sabe que falta fazer agora. */
	protected final Set<BlockPos> afazer = new LinkedHashSet<>();

	Roteiro(Estaca estaca, Area area) {
		this.estaca = estaca;
		this.area = area;
	}

	public static Roteiro de(Estaca estaca, Area area) {
		return switch (area.faina()) {
			case CAVAR -> new Cava(estaca, area);
			case LENHA -> new Mato(estaca, area);
			case ROCA -> new Campo(estaca, area);
			case CONSTRUIR -> new Muro(estaca, area);
		};
	}

	/** Olha mais um pedaço da área. Chamado de tempos em tempos. */
	public abstract void olhar(ServerLevel mundo);

	/** Olha a área inteira agora: ninguém esteve aqui por muito tempo. */
	public void olharTudo(ServerLevel mundo) {
		olhar(mundo);
	}

	/** Isto ainda é para fazer, por quem tem este nível no trabalho? */
	public abstract boolean serve(ServerLevel mundo, BlockPos p, int nivel);

	/** Quantas bicadas leva. */
	public int bicadas(ServerLevel mundo, BlockPos p, double ritmo) {
		return 1;
	}

	/** Até onde ele alcança. */
	public double braco() {
		return AteOBloco.BRACO;
	}

	/** A árvore que está de pé aqui e que é para tombar inteira (null = não é árvore). */
	public @Nullable Arvore arvore(ServerLevel mundo, BlockPos p) {
		return null;
	}

	/** Faz o que há para fazer aqui e devolve o que caiu. Null = não deu. */
	public abstract @Nullable List<ItemStack> fazer(ServerLevel mundo, ServerPlayer quem, @Nullable GaloEntity c, BlockPos p, int nivel);

	/** Quanto menor, antes vai. */
	double nota(ServerLevel mundo, BlockPos p, Vec3 daqui) {
		return Vec3.atBottomCenterOf(p).distanceToSqr(daqui) + (exposto(mundo, p) ? 0 : TAPADO);
	}

	/** O melhor lugar para quem está aqui, entre os que estão livres (null = nenhum agora). */
	public final @Nullable BlockPos escolher(ServerLevel mundo, Vec3 daqui, int nivel, Predicate<BlockPos> livre) {
		record Um(BlockPos p, double nota) {}
		final List<Um> l = new ArrayList<>();
		for (BlockPos p : afazer)
			if (livre.test(p))
				l.add(new Um(p, nota(mundo, p, daqui)));
		l.sort(Comparator.comparingDouble(Um::nota));
		for (Um u : l) {
			if (serve(mundo, u.p, nivel))
				return u.p;
			afazer.remove(u.p);
		}
		return null;
	}

	/** Isto foi feito, ou não dá para fazer. */
	public void riscar(BlockPos p) {
		afazer.remove(p);
	}

	/** Sobrou alguma coisa para fazer agora? */
	public boolean tem() {
		return !afazer.isEmpty();
	}

	/** Tudo o que havia para fazer nesta área está feito, de vez? */
	public boolean acabou() {
		return false;
	}

	/** Quantas coisas há para fazer ao todo (0 = não se conta). */
	public int contar(ServerLevel mundo) {
		return 0;
	}

	/** Ninguém esteve por perto durante estes ticks. */
	public void voltou(ServerLevel mundo, long ticks) {}

	/** Que material da caixa se usa aqui, e quanto dele fica sempre guardado nela (0 = nenhum). */
	public int guarda(ItemStack oque) {
		return 0;
	}

	/** A próxima safra que a roça deu enquanto não havia ninguém (null = não há). */
	public @Nullable List<ItemStack> atrasada(ServerLevel mundo) {
		return null;
	}

	/** A caixa da estaca recebe isto da mão da pessoa, para esta faina? */
	public static boolean entra(Faina f, ItemStack oque) {
		return switch (f) {
			case CAVAR -> false;
			case LENHA -> oque.is(ItemTags.SAPLINGS);
			case ROCA -> Roca.ehSemente(oque);
			case CONSTRUIR -> Muro.serveDeMaterial(oque);
		};
	}

	/** Este bloco do baú serve para o muro? A terra e a areia, só se a pessoa as puser na própria estaca. */
	public static boolean material(ItemStack oque) {
		return Muro.serveDeMaterial(oque) && !oque.is(ItemTags.DIRT);
	}

	/** Põe este bloco aqui, já ligado aos vizinhos. */
	public static boolean por(ServerLevel mundo, ServerPlayer quem, BlockPos p, ItemStack oque) {
		return Muro.encaixar(mundo, quem, p, oque);
	}

	/** Dá para encostar nele por algum lado? */
	static boolean exposto(ServerLevel mundo, BlockPos p) {
		for (Direction d : Direction.values())
			if (!mundo.getBlockState(p.relative(d)).isCollisionShapeFullBlock(mundo, p.relative(d)))
				return true;
		return false;
	}

	/** O bico deste nível tira este bloco? */
	static boolean tira(BlockState s, int nivel) {
		return !s.requiresCorrectToolForDrops() || Maos.picareta(nivel).isCorrectToolForDrops(s);
	}
}
