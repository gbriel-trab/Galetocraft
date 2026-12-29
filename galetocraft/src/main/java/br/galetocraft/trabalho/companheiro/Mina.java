package br.galetocraft.trabalho.companheiro;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.trabalho.Bicada;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Segue o veio de um minério. O bico vale por uma picareta; a da mão da pessoa, se serve, empresta os encantamentos e não gasta. */
final class Mina implements Ordem {
	@Override
	public Talento talento() {
		return Talento.MINA;
	}

	@Override
	public boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao) {
		return Natureza.minerio(quem.level().getBlockState(alvo));
	}

	@Override
	public int nivelPedido(Player quem, BlockPos alvo, ItemStack naMao) {
		return nivelPedido(quem.level().getBlockState(alvo), naMao);
	}

	/** O nível do bico que tira este minério; com a picareta certa na mão da pessoa, qualquer um tira. */
	static int nivelPedido(BlockState s, ItemStack naMao) {
		if (serve(naMao, s))
			return 1;
		int n = 1;
		while (n < Talentos.NIVEL_MAXIMO && !tira(Maos.picareta(n), s))
			n++;
		return n;
	}

	private static boolean serve(ItemStack naMao, BlockState s) {
		return naMao.is(ItemTags.PICKAXES) && tira(naMao, s);
	}

	private static boolean tira(ItemStack picareta, BlockState s) {
		return !s.requiresCorrectToolForDrops() || picareta.isCorrectToolForDrops(s);
	}

	/** Com que ele quebra este bloco, ou null se o bico dele não dá conta. */
	static @Nullable ItemStack ferramenta(ServerPlayer quem, int nivel, BlockState s) {
		final ItemStack mao = quem.getMainHandItem();
		return serve(mao, s) ? mao : tira(Maos.picareta(nivel), s) ? Maos.picareta(nivel) : null;
	}

	@Override
	public @Nullable Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
		final Tarefa t = seguir(quem, galeto, alvo, quem.level().getBlockState(alvo));
		if (t == null)
			Companheiro.avisar(quem, "companheiro.lava_perto");
		return t;
	}

	/** O veio que passa por aqui (este bloco pode já ter sido quebrado pela pessoa), ou null se não sobrou nada dele. */
	static @Nullable Tarefa seguir(ServerPlayer quem, Guardado galeto, BlockPos daqui, BlockState minerio) {
		final int nivel = Talentos.nivel(galeto, Talento.MINA);
		final List<BlockPos> veio = Veio.achar(quem.level(), daqui, minerio, Medidas.de("veio", nivel));
		return veio.isEmpty() || ferramenta(quem, nivel, minerio) == null ? null : new Cavar(veio, nivel);
	}

	/** Quebra este bloco e entrega o que deu. Não mexe no que segura alguém nem no que soltaria lava. */
	static boolean quebrar(ServerPlayer quem, ServerLevel mundo, BlockPos p, int nivel) {
		if (Veio.encostaEmLava(mundo, p) || seguraAlguem(mundo, p))
			return false;
		final ItemStack com = ferramenta(quem, nivel, mundo.getBlockState(p));
		final List<ItemStack> deu = com == null ? null : Maos.quebrar(mundo, quem, p, com, Companheiro.corpo(quem));
		if (deu == null)
			return false;
		Companheiro.cair(quem, Vec3.atCenterOf(p), deu);
		return true;
	}

	/** Dá para tirar isto daqui, com o bico dele ou com a picareta da pessoa? */
	private static boolean pode(ServerPlayer quem, ServerLevel mundo, BlockPos p, int nivel) {
		return !Veio.encostaEmLava(mundo, p) && Maos.pode(mundo, quem, p) && ferramenta(quem, nivel, mundo.getBlockState(p)) != null;
	}

	/** A pessoa está em cima dele: vai depois dos outros, e só quando ela sair. */
	private static double emCima(ServerLevel mundo, BlockPos p) {
		return seguraAlguem(mundo, p) ? 1e4 : 0;
	}

	private static boolean seguraAlguem(ServerLevel mundo, BlockPos p) {
		return !mundo.getEntitiesOfClass(Player.class, new AABB(p).move(0, 0.6, 0), q -> !q.isSpectator() && q.getY() >= p.getY() + 0.9).isEmpty();
	}

	private static final class Cavar extends Fila {
		private final int nivel;
		/** A pedra que ele tira só para chegar no minério. */
		private final Set<BlockPos> caminho = new HashSet<>();

		Cavar(List<BlockPos> veio, int nivel) {
			super(veio, Talento.MINA);
			this.nivel = nivel;
		}

		@Override
		boolean serve(ServerPlayer quem, ServerLevel mundo, BlockPos p) {
			return (Natureza.minerio(mundo.getBlockState(p)) || caminho.contains(p) && Natureza.chaoFundo(mundo.getBlockState(p))) && pode(quem, mundo, p, nivel);
		}

		/** Entre ele e o minério, a pedra mais perto dele e mais na linha dos dois. */
		@Override
		@Nullable BlockPos naFrente(ServerPlayer quem, ServerLevel mundo, BlockPos p) {
			final var c = Companheiro.corpo(quem);
			final BlockPos de = c == null ? quem.blockPosition() : c.blockPosition();
			final Vec3 daqui = Vec3.atCenterOf(de), linha = Vec3.atCenterOf(p).subtract(daqui);
			BlockPos melhor = null;
			double menor = Double.MAX_VALUE;
			for (BlockPos q : BlockPos.betweenClosed(Math.min(de.getX(), p.getX()), Math.min(de.getY(), p.getY()), Math.min(de.getZ(), p.getZ()),
					Math.max(de.getX(), p.getX()), Math.max(de.getY() + 1, p.getY()), Math.max(de.getZ(), p.getZ()))) {
				if (fora(q) || !Natureza.chaoFundo(mundo.getBlockState(q)) || !exposto(mundo, q) || !pode(quem, mundo, q, nivel) || seguraAlguem(mundo, q))
					continue;
				final Vec3 ate = Vec3.atCenterOf(q).subtract(daqui);
				final double nela = Math.clamp(ate.dot(linha) / Math.max(1, linha.lengthSqr()), 0, 1), nota = 4 * ate.distanceTo(linha.scale(nela)) + ate.length();
				if (nota < menor) {
					menor = nota;
					melhor = q.immutable();
				}
			}
			if (melhor != null)
				caminho.add(melhor);
			return melhor;
		}

		@Override
		int bicadas(ServerLevel mundo, BlockPos p, double ritmo) {
			return Bicada.quantas(mundo.getBlockState(p).getDestroySpeed(mundo, p), ritmo);
		}

		@Override
		double nota(ServerLevel mundo, BlockPos p, Vec3 daqui) {
			return super.nota(mundo, p, daqui) + emCima(mundo, p);
		}

		@Override
		boolean fazer(ServerPlayer quem, ServerLevel mundo, BlockPos p) {
			return quebrar(quem, mundo, p, nivel);
		}
	}

	/** Um corredor reto na pedra, para onde a pessoa olha, com os minérios das paredes. */
	static final class Tunel implements Ordem {
		@Override
		public Talento talento() {
			return Talento.MINA;
		}

		private static @Nullable Corredor corredor(Player quem, BlockPos alvo, Direction face) {
			return Corredor.daqui(quem.level(), alvo, face, quem.blockPosition().getY());
		}

		@Override
		public boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao) {
			return corredor(quem, alvo, face) != null;
		}

		@Override
		public @Nullable Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
			final Corredor c = corredor(quem, alvo, face);
			return c == null ? null : new Escavar(c, Talentos.nivel(galeto, Talento.MINA));
		}
	}

	private static final class Escavar extends Fila {
		/** Cascalho que cai no lugar vazio é tirado de novo, até tantas vezes. */
		private static final int DE_NOVO = 12;
		private final Corredor corredor;
		private final int nivel, limite;
		/** O passo que está sendo cavado; as paredes dele já foram vistas? */
		private int passo, vezes;
		private boolean paredes = true;

		Escavar(Corredor c, int nivel) {
			super(List.of(), Talento.MINA);
			this.corredor = c;
			this.nivel = nivel;
			this.limite = Medidas.de("corredor", nivel);
			this.passo = -1;
			olhar(Vec3.atCenterOf(c.chao()));
		}

		@Override
		boolean serve(ServerPlayer quem, ServerLevel mundo, BlockPos p) {
			return Natureza.chaoFundo(mundo.getBlockState(p)) && pode(quem, mundo, p, nivel);
		}

		@Override
		int bicadas(ServerLevel mundo, BlockPos p, double ritmo) {
			return Bicada.quantas(mundo.getBlockState(p).getDestroySpeed(mundo, p), ritmo);
		}

		/** O de cima primeiro. */
		@Override
		double nota(ServerLevel mundo, BlockPos p, Vec3 daqui) {
			return super.nota(mundo, p, daqui) - 100 * p.getY() + emCima(mundo, p);
		}

		@Override
		boolean fazer(ServerPlayer quem, ServerLevel mundo, BlockPos p) {
			return quebrar(quem, mundo, p, nivel);
		}

		@Override
		boolean depois(ServerPlayer quem, ServerLevel mundo) {
			if (inalcancaveis())
				return false;
			if (!paredes) {
				// o que sobrou de pé não deixou quebrar (é de alguém, ou caiu cascalho por cima)
				final List<BlockPos> ficou = corredor.passo(mundo, passo);
				if (ficou != null) {
					mais(ficou);
					return vezes++ < DE_NOVO;
				}
				paredes = true;
				vezes = 0;
				final List<BlockPos> minerios = new ArrayList<>();
				for (BlockPos p : corredor.nasParedes(mundo, passo))
					if (ferramenta(quem, nivel, mundo.getBlockState(p)) != null)
						minerios.add(p);
				mais(minerios);
				return true;
			}
			if (++passo >= limite)
				return false;
			final List<BlockPos> tirar = corredor.passo(mundo, passo);
			if (tirar == null)
				return false;
			mais(tirar);
			paredes = false;
			return true;
		}

		@Override
		public int total() {
			return Math.max(super.total(), limite * 2);
		}

		@Override
		public DeNovo deNovo(BlockPos alvo) {
			return DeNovo.PARA;
		}
	}

	/** O minério mais perto daqui, a até {@code raio} blocos (null = nenhum). Pula os pedaços de mundo que não têm minério nenhum. */
	static @Nullable BlockPos farejar(ServerLevel mundo, BlockPos daqui, int raio) {
		final Map<BlockState, Boolean> eh = new IdentityHashMap<>(); // são poucos blocos diferentes em muitos lugares
		BlockPos melhor = null;
		double perto = (raio + 0.5) * (raio + 0.5);
		final BlockPos de = daqui.offset(-raio, -raio, -raio), ate = daqui.offset(raio, raio, raio);
		for (int cx = de.getX() >> 4; cx <= ate.getX() >> 4; cx++)
			for (int cz = de.getZ() >> 4; cz <= ate.getZ() >> 4; cz++) {
				final LevelChunk pedaco = mundo.getChunkSource().getChunkNow(cx, cz);
				for (int cy = de.getY() >> 4; pedaco != null && cy <= ate.getY() >> 4; cy++) {
					final int qual = pedaco.getSectionIndexFromSectionY(cy);
					if (qual < 0 || qual >= pedaco.getSectionsCount() || !pedaco.getSection(qual).maybeHas(Natureza::minerio))
						continue;
					for (BlockPos p : BlockPos.betweenClosed(Math.max(de.getX(), cx << 4), Math.max(de.getY(), cy << 4), Math.max(de.getZ(), cz << 4),
							Math.min(ate.getX(), (cx << 4) + 15), Math.min(ate.getY(), (cy << 4) + 15), Math.min(ate.getZ(), (cz << 4) + 15))) {
						final double longe = p.distSqr(daqui);
						if (longe < perto && eh.computeIfAbsent(pedaco.getSection(qual).getBlockState(p.getX() & 15, p.getY() & 15, p.getZ() & 15), Natureza::minerio)) {
							perto = longe;
							melhor = p.immutable();
						}
					}
				}
			}
		return melhor;
	}
}
