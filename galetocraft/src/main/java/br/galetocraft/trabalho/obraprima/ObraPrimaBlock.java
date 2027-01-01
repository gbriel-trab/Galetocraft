package br.galetocraft.trabalho.obraprima;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Toada;
import br.galetocraft.trabalho.obraprima.ObraPrima.Assinatura;
import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A peça que um galeto fez, posta no mundo: clicar nela diz quem a fez e quando. */
public final class ObraPrimaBlock extends BlocoDoTerreiro implements EntityBlock {
	private static final VoxelShape FORMA = Block.box(2, 0, 2, 14, 15, 14);

	public final Talento oficio;

	ObraPrimaBlock(Properties p, Talento oficio) {
		super(p);
		this.oficio = oficio;
	}

	@Override
	protected MapCodec<? extends Block> codec() {
		return simpleCodec(p -> new ObraPrimaBlock(p, oficio));
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return FORMA;
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
		return new Memoria(onde, estado);
	}

	/** "Feita por Bolinha, no dia 12": o que a plaquinha diz. */
	public static Component plaquinha(@Nullable Assinatura a) {
		if (a == null)
			return Textos.t("obra_prima.sem_nome");
		final var especie = DadosGaletocraft.get().especie(a.especie());
		final String dela = especie == null ? a.especie() : especie.nome();
		return a.nome().isEmpty() ? Textos.t("obra_prima.de", dela, a.dia()) : Textos.t("obra_prima.de_com_nome", a.nome(), dela, a.dia());
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
		if (!mundo.isClientSide() && mundo.getBlockEntity(onde) instanceof Memoria m) {
			quem.displayClientMessage(plaquinha(m.assinatura).copy().withStyle(ChatFormatting.GOLD), true);
			mundo.playSound(null, onde, Toada.instrumento(oficio).value(), SoundSource.BLOCKS, 0.6f, (float) Math.pow(2, (mundo.getRandom().nextInt(4) * 2 - 2) / 12.0));
		}
		return InteractionResult.SUCCESS;
	}

	/** A brasa solta faísca, a fonte respinga, a bobina estala, o cristal brilha. */
	@Override
	public void animateTick(BlockState estado, Level mundo, BlockPos onde, RandomSource sorte) {
		final ParticleOptions o = switch (oficio) {
			case FOGO -> ParticleTypes.SMALL_FLAME;
			case REGA -> ParticleTypes.SPLASH;
			case ENERGIA -> ParticleTypes.ELECTRIC_SPARK;
			case MINA -> ParticleTypes.END_ROD;
			default -> null;
		};
		if (o == null || sorte.nextInt(oficio == Talento.REGA ? 2 : 5) > 0)
			return;
		final double l = oficio == Talento.REGA ? 0.35 : 0.2;
		mundo.addParticle(o, onde.getX() + 0.5 + (sorte.nextDouble() * 2 - 1) * l, onde.getY() + (oficio == Talento.REGA ? 0.3 : 0.75) + sorte.nextDouble() * 0.2,
				onde.getZ() + 0.5 + (sorte.nextDouble() * 2 - 1) * l, 0, 0.01, 0);
	}

	/** Quem a fez. Vai e volta com o item. */
	public static final class Memoria extends BlockEntity {
		private @Nullable Assinatura assinatura;

		Memoria(BlockPos onde, BlockState estado) {
			super(ObraPrima.memoria, onde, estado);
		}

		public Talento oficio() {
			return ((ObraPrimaBlock) getBlockState().getBlock()).oficio;
		}

		public @Nullable Assinatura assinatura() {
			return assinatura;
		}

		@Override
		protected void applyImplicitComponents(DataComponentGetter c) {
			super.applyImplicitComponents(c);
			assinatura = c.get(ObraPrima.ASSINATURA);
		}

		@Override
		protected void collectImplicitComponents(DataComponentMap.Builder c) {
			super.collectImplicitComponents(c);
			c.set(ObraPrima.ASSINATURA, assinatura);
		}

		@Override
		protected void loadAdditional(ValueInput entrada) {
			super.loadAdditional(entrada);
			assinatura = entrada.read("assinatura", Assinatura.CODEC).orElse(null);
		}

		@Override
		protected void saveAdditional(ValueOutput saida) {
			super.saveAdditional(saida);
			saida.storeNullable("assinatura", Assinatura.CODEC, assinatura);
		}
	}
}
