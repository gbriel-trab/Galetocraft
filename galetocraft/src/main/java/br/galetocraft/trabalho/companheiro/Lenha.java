package br.galetocraft.trabalho.companheiro;

import java.util.List;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Bicada;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Tombo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Derruba a árvore inteira: ele bica o pé dela até ela tombar ({@link Tombo}), e uma muda volta para o lugar. */
final class Lenha implements Ordem {
	@Override
	public Talento talento() {
		return Talento.LENHA;
	}

	@Override
	public boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao) {
		return arvore(quem, alvo) != null;
	}

	@Override
	public @Nullable Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
		return derrubar(quem, arvore(quem, alvo));
	}

	/** Tanto faz apontar para o tronco ou para a copa. */
	private static @Nullable Arvore arvore(Player quem, BlockPos alvo) {
		final BlockPos t = Arvore.tronco(quem.level(), alvo);
		return t == null ? null : Arvore.achar(quem.level(), t);
	}

	/** A pessoa quebrou um tronco: ele cuida do resto. */
	static @Nullable Tarefa sozinho(ServerPlayer quem, BlockPos falta, BlockState tronco) {
		return derrubar(quem, Arvore.resto(quem.level(), falta, tronco));
	}

	private static @Nullable Tarefa derrubar(ServerPlayer quem, @Nullable Arvore a) {
		return a == null ? null : new Derrubar(a, Tombo.pe(a, quem.position()));
	}

	private static final class Derrubar implements Tarefa {
		private final Arvore arvore;
		private final Bicada bicada = new Bicada();
		private final BlockPos pe;
		/** Uma folha entre ele e o tronco, que sai antes (null = já chega ao tronco). */
		private @Nullable BlockPos ramo;
		private Vec3 daqui = Vec3.ZERO;
		private @Nullable ServerLevel mundo;
		private int treme;
		/** Ela já está caindo (null = ainda de pé). */
		private @Nullable Tombo tombo;

		Derrubar(Arvore a, BlockPos pe) {
			this.arvore = a;
			this.pe = pe;
		}

		/** O machado de quem está ao lado vale para ele também (Toque de seda, Fortuna), sem gastar. */
		private static ItemStack machado(ServerPlayer quem) {
			return quem.getMainHandItem().is(ItemTags.AXES) ? quem.getMainHandItem() : ItemStack.EMPTY;
		}

		@Override
		public boolean andar(ServerPlayer quem, double ritmo, boolean chegou) {
			final ServerLevel mundo = quem.level();
			if (tombo != null)
				return tombo.andar(mundo, quem, (onde, l) -> Companheiro.cair(quem, onde, l));
			if (!Natureza.tora(mundo.getBlockState(pe)) || !Maos.pode(mundo, quem, pe))
				return false;
			final GaloEntity c = Companheiro.corpo(quem);
			if (c != null) {
				this.mundo = mundo;
				daqui = c.position();
			}
			if (!chegou || c == null)
				return true;
			if (ramo != null) {
				if (bicada.bicar(mundo, c, ramo, Bicada.quantas(mundo.getBlockState(ramo).getDestroySpeed(mundo, ramo), ritmo), Talento.LENHA)) {
					final List<ItemStack> folha = Maos.quebrar(mundo, quem, ramo, machado(quem), c);
					if (folha == null)
						return false;
					Companheiro.cair(quem, Vec3.atCenterOf(ramo), folha);
					ramo = null;
				}
				return true;
			}
			final boolean cai = bicada.bicar(mundo, c, pe, Tombo.bicadas(arvore, ritmo), Talento.LENHA);
			if (++treme % Bicada.ENTRE == Bicada.PEGA)
				Tombo.tremer(mundo, arvore);
			if (cai)
				tombo = Tombo.derrubar(mundo, quem, c, c.position(), arvore, machado(quem));
			return true;
		}

		/** Não chega ao tronco: abre caminho nas folhas, uma de cada vez. */
		@Override
		public boolean semLugar() {
			if (ramo != null)
				return false;
			ramo = mundo == null ? null : Tombo.ramo(mundo, pe, daqui);
			return ramo != null || mundo == null;
		}

		@Override
		public boolean bica() {
			return true;
		}

		@Override
		public Vec3 foco() {
			return tombo != null ? tombo.meio() : Vec3.atCenterOf(onde());
		}

		@Override
		public BlockPos onde() {
			return ramo == null ? pe : ramo;
		}

		@Override
		public int feitos() {
			return tombo == null ? 0 : tombo.toras();
		}

		@Override
		public int total() {
			return tombo == null ? arvore.toras().size() : tombo.toras();
		}

		@Override
		public DeNovo deNovo(BlockPos alvo) {
			return arvore.toras().contains(alvo) || arvore.copa().contains(alvo) ? DeNovo.MESMO : DeNovo.OUTRO;
		}

		@Override
		public void encerrar(ServerPlayer quem) {
			bicada.parar(quem.level(), Companheiro.corpo(quem));
			if (tombo != null)
				tombo.acabar(quem.level(), quem, (onde, l) -> Companheiro.cair(quem, onde, l));
		}
	}
}
