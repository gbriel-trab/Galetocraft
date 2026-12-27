package br.galetocraft.vila;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import br.galetocraft.casa.PoleiroRegras;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Roca;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.base.Ponto;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Um serviço da vila: o forno do padeiro, a horta, o poço, a pilha de barris... O lugar vem do desenho da vila (marca
 * {@code lida_<talento>}): um chão livre de onde se alcança a coisa. Quem trabalha aqui muda o que está em volta: o forno acende, a
 * horta é colhida e molhada, e o que sai de um lugar vai na cabeça do galeto para outro.
 */
final class PontoDaVila implements Ponto {
	/** Até onde se leva uma coisa a pé. */
	private static final double PERTO = 30;
	/** Os trabalhos que também se fazem de noite. */
	private static final List<Talento> DA_NOITE = List.of(Talento.ENERGIA, Talento.CUIDADO, Talento.PESCA);

	private final LidaDaVila lida;
	private final Talento talento;
	private final BlockPos onde;
	private final Direction lado;
	private @Nullable BlockPos coisa;
	private int golpes;

	/**
	 * @param onde a célula em que ele fica de pé
	 * @param lado para onde está a coisa
	 */
	PontoDaVila(LidaDaVila lida, Talento talento, BlockPos onde, Direction lado) {
		this.lida = lida;
		this.talento = talento;
		this.onde = onde;
		this.lado = lado;
	}

	BlockPos onde() {
		return onde;
	}

	@Override
	public Talento talento() {
		return talento;
	}

	@Override
	public Vec3 lugar() {
		return Vec3.atBottomCenterOf(onde);
	}

	@Override
	public Vec3 perto() {
		return Vec3.atBottomCenterOf(onde.relative(lado));
	}

	@Override
	public Vec3 foco() {
		return coisa == null ? perto() : coisa.getCenter();
	}

	@Override
	public boolean golpe(long agora) {
		return Math.floorMod(agora + onde.hashCode(), talento == Talento.PESCA || talento == Talento.CUIDADO ? 60 : 40) == 0;
	}

	@Override
	public boolean semCaminho(UUID quem) {
		lida.naoChega(quem, this);
		return true;
	}

	@Override
	public String toString() {
		return talento.id() + "@" + onde.toShortString();
	}

	/** Do acordar até a hora em que o poleiro chama todo mundo de volta. */
	static boolean deDia(int hora) {
		return PoleiroRegras.hora(hora) == PoleiroRegras.Hora.DIA;
	}

	/** Há serviço aqui a esta hora? O lugar está no mundo e a coisa continua lá. */
	boolean serve(ServerLevel mundo, int hora) {
		return (deDia(hora) || DA_NOITE.contains(talento)) && mundo.isLoaded(onde) && mundo.isLoaded(onde.relative(lado)) && achar(mundo);
	}

	/** Procura a coisa em que se trabalha: em frente, no alto do poste ou um passo abaixo (a água, a terra). */
	private boolean achar(ServerLevel mundo) {
		final BlockPos frente = onde.relative(lado);
		if (talento == Talento.CUIDADO) {
			coisa = frente;
			return true;
		}
		if (coisa != null && ehIsto(mundo.getBlockState(coisa)))
			return true;
		coisa = null;
		for (int dy : talento == Talento.ENERGIA ? new int[] { 0, 1, 2, 3, 4 } : new int[] { 0, -1 })
			if (coisa == null && ehIsto(mundo.getBlockState(frente.above(dy))))
				coisa = frente.above(dy);
		return coisa != null;
	}

	private boolean ehIsto(BlockState s) {
		return switch (talento) {
			case FOGO, ENERGIA -> s.getLightEmission() > 0 || s.hasProperty(BlockStateProperties.LIT);
			case REGA, PESCA -> s.getFluidState().is(FluidTags.WATER) || s.is(Blocks.WATER_CAULDRON);
			case PLANTIO -> Roca.planta(s) || s.getBlock() instanceof ComposterBlock || s.getBlock() instanceof FarmBlock;
			default -> !s.isAir() && s.getFluidState().isEmpty();
		};
	}

	/** Ele vai fazer outra coisa: o forno apaga com ele, e o lampião em que mexia de dia também. */
	void acabou(ServerLevel mundo) {
		if (coisa == null || !mundo.isLoaded(coisa))
			return;
		final BlockState s = mundo.getBlockState(coisa);
		if ((talento == Talento.FOGO || talento == Talento.ENERGIA && deDia(Povo.hora(mundo))) && !(s.getBlock() instanceof CampfireBlock))
			acender(mundo, false);
	}

	private boolean acender(ServerLevel mundo, boolean sim) {
		final BlockState s = mundo.getBlockState(coisa);
		return s.hasProperty(BlockStateProperties.LIT) && s.getValue(BlockStateProperties.LIT) != sim && mundo.setBlock(coisa, s.setValue(BlockStateProperties.LIT, sim), Block.UPDATE_ALL);
	}

	// ---------------------------------------------------------------- o golpe

	@Override
	public @Nullable Carreto feito(ServerLevel mundo, GaloEntity quem) {
		if (coisa == null || !mundo.isLoaded(coisa))
			return null;
		golpes++;
		return switch (talento) {
			case FOGO -> fogo(mundo);
			case ENERGIA -> energia(mundo);
			case REGA -> rega(mundo);
			case PLANTIO -> plantio(mundo);
			case CARGA -> carga(mundo);
			case LENHA -> lenha(mundo);
			case MINA -> mina(mundo);
			case OBRA -> lascas(mundo, SoundEvents.WOOD_HIT, 0.35f);
			case PESCA -> pesca(mundo);
			case CUIDADO -> cuidado(mundo, quem);
		};
	}

	/** Do lado de quem trabalha, na cara da coisa. */
	private Vec3 cara() {
		return coisa.getCenter().add(Vec3.atLowerCornerOf(lado.getOpposite().getUnitVec3i()).scale(0.55));
	}

	private static void mostrar(ServerLevel mundo, ParticleOptions que, int quantas, Vec3 onde, double espalha) {
		mundo.sendParticles(que, onde.x, onde.y, onde.z, quantas, espalha, espalha * 0.6, espalha, 0.02);
	}

	/** Um golpe sim, outro não: numa vila cheia, todos juntos fariam barulho demais. */
	private void som(ServerLevel mundo, SoundEvent qual, float volume) {
		if (golpes % 2 == 1)
			mundo.playSound(null, coisa, qual, SoundSource.NEUTRAL, volume, 0.9f + mundo.getRandom().nextFloat() * 0.3f);
	}

	private @Nullable Carreto lascas(ServerLevel mundo, SoundEvent qual, float volume) {
		mostrar(mundo, new BlockParticleOption(ParticleTypes.BLOCK, mundo.getBlockState(coisa)), 7, cara(), 0.2);
		som(mundo, qual, volume);
		return null;
	}

	private @Nullable Carreto fogo(ServerLevel mundo) {
		acender(mundo, true);
		mostrar(mundo, ParticleTypes.FLAME, 5, cara(), 0.18);
		som(mundo, SoundEvents.FURNACE_FIRE_CRACKLE, 0.6f);
		// o pão sai quente e vai para o balcão
		return golpes % 8 == 0 ? paraABanca(mundo, new ItemStack(Items.BREAD), Oficio.QUITUTES, Oficio.BOTEQUIM) : null;
	}

	private @Nullable Carreto energia(ServerLevel mundo) {
		if (deDia(Povo.hora(mundo)))
			acender(mundo, golpes % 2 == 1);
		mostrar(mundo, ParticleTypes.ELECTRIC_SPARK, 5, coisa.getCenter(), 0.3);
		som(mundo, SoundEvents.COPPER_BULB_TURN_ON, 0.25f);
		return null;
	}

	private @Nullable Carreto rega(ServerLevel mundo) {
		mostrar(mundo, ParticleTypes.SPLASH, 8, coisa.getCenter().add(0, 0.5, 0), 0.25);
		som(mundo, SoundEvents.GENERIC_SPLASH, 0.1f);
		final PontoDaVila horta = golpes % 3 == 0 ? lida.maisPerto(mundo, Talento.PLANTIO, onde, PERTO) : null;
		return horta == null ? null : new Carreto(new ItemStack(Items.WATER_BUCKET), horta.perto(), (m, g) -> horta.molhar(m));
	}

	/** Chegou água: a terra em volta fica molhada, e duas plantas crescem um pouco mais depressa. */
	private void molhar(ServerLevel mundo) {
		final BlockPos meio = coisa == null ? onde.relative(lado) : coisa;
		if (!mundo.isLoaded(meio))
			return;
		mostrar(mundo, ParticleTypes.SPLASH, 24, meio.getCenter().add(0, 0.4, 0), 0.8);
		mundo.playSound(null, meio, SoundEvents.BUCKET_EMPTY, SoundSource.NEUTRAL, 0.3f, 1.2f);
		for (BlockPos p : BlockPos.betweenClosed(meio.offset(-2, -1, -2), meio.offset(2, 1, 2)))
			Roca.regar(mundo, p);
		for (int i = 0; i < 2; i++) {
			final BlockPos p = planta(mundo, meio, false);
			if (p != null)
				Roca.ajudarACrescer(mundo, p);
		}
	}

	/** Uma planta da horta em volta daqui, madura ou ainda crescendo (null = não há). */
	private static @Nullable BlockPos planta(ServerLevel mundo, BlockPos meio, boolean madura) {
		final RandomSource sorte = mundo.getRandom();
		BlockPos achada = null;
		int quantas = 0;
		for (BlockPos p : BlockPos.betweenClosed(meio.offset(-2, -1, -2), meio.offset(2, 1, 2)))
			if (madura ? mundo.getBlockState(p).getBlock() instanceof CropBlock && Roca.madura(mundo, p) : Roca.cresce(mundo.getBlockState(p)))
				if (sorte.nextInt(++quantas) == 0)
					achada = p.immutable();
		return achada;
	}

	private @Nullable Carreto plantio(ServerLevel mundo) {
		final BlockPos pronta = golpes % 2 == 0 ? planta(mundo, coisa, true) : null;
		if (pronta != null) {
			final BlockState s = mundo.getBlockState(pronta);
			final Item semente = s.getCloneItemStack(mundo, pronta, false).getItem();
			final List<ItemStack> deu = Block.getDrops(s, mundo, pronta, null);
			mundo.levelEvent(null, LevelEvent.PARTICLES_DESTROY_BLOCK, pronta, Block.getId(s));
			mundo.setBlock(pronta, ((CropBlock) s.getBlock()).getStateForAge(0), Block.UPDATE_ALL);
			final ItemStack colheita = deu.stream().filter(i -> !i.is(semente) || deu.size() == 1).findFirst().orElse(ItemStack.EMPTY);
			return colheita.isEmpty() ? null : paraABanca(mundo, colheita.copyWithCount(1), Oficio.QUITUTES, Oficio.BODEGA, Oficio.RACAO, Oficio.RAIZES);
		}
		final BlockPos p = planta(mundo, coisa, false);
		mostrar(mundo, p == null ? ParticleTypes.COMPOSTER : ParticleTypes.HAPPY_VILLAGER, 4, (p == null ? coisa : p).getCenter(), 0.3);
		som(mundo, p == null ? SoundEvents.COMPOSTER_FILL : SoundEvents.HOE_TILL, 0.3f);
		if (p != null && golpes % 4 == 1)
			Roca.ajudarACrescer(mundo, p);
		return null;
	}

	private @Nullable Carreto carga(ServerLevel mundo) {
		som(mundo, SoundEvents.WOOD_HIT, 0.25f);
		final PontoDaVila la = golpes % 3 == 0 ? lida.outro(mundo, Talento.CARGA, this, PERTO) : null;
		if (la == null)
			return null;
		final Item que = BuiltInRegistries.ITEM.getValue(DadosDaVila.CARGAS.get(mundo.getRandom().nextInt(DadosDaVila.CARGAS.size())));
		return new Carreto(new ItemStack(que), la.perto(), (m, g) -> m.playSound(null, g.blockPosition(), SoundEvents.BARREL_CLOSE, SoundSource.NEUTRAL, 0.3f, 0.9f));
	}

	private @Nullable Carreto lenha(ServerLevel mundo) {
		lascas(mundo, SoundEvents.AXE_STRIP, 0.25f);
		final PontoDaVila forno = golpes % 7 == 0 ? lida.maisPerto(mundo, Talento.FOGO, onde, PERTO) : null;
		return forno == null ? null : new Carreto(new ItemStack(mundo.getBlockState(coisa).getBlock()), forno.perto(), (m, g) -> forno.lenhaNova(m));
	}

	private void lenhaNova(ServerLevel mundo) {
		if (coisa == null || !mundo.isLoaded(coisa))
			return;
		acender(mundo, true);
		mostrar(mundo, ParticleTypes.FLAME, 10, cara(), 0.25);
		mundo.playSound(null, coisa, SoundEvents.FIRECHARGE_USE, SoundSource.NEUTRAL, 0.25f, 1.2f);
	}

	private @Nullable Carreto mina(ServerLevel mundo) {
		lascas(mundo, SoundEvents.STONE_HIT, 0.35f);
		if (golpes % 7 != 0)
			return null;
		final PontoDaVila obra = lida.maisPerto(mundo, Talento.OBRA, onde, PERTO);
		final ItemStack pedra = new ItemStack(Items.CHISELED_STONE_BRICKS);
		return obra != null ? new Carreto(pedra, obra.perto(), (m, g) -> m.playSound(null, g.blockPosition(), SoundEvents.STONE_PLACE, SoundSource.NEUTRAL, 0.5f, 0.9f))
				: paraABanca(mundo, pedra, Oficio.GARIMPO, Oficio.OLARIA, Oficio.FERRARIA);
	}

	private @Nullable Carreto pesca(ServerLevel mundo) {
		final Vec3 flor = Vec3.atCenterOf(coisa).add(0, 0.45, 0);
		mostrar(mundo, ParticleTypes.FISHING, 6, flor, 0.3);
		if (golpes % 4 != 0)
			return null;
		mostrar(mundo, ParticleTypes.SPLASH, 16, flor, 0.3);
		mundo.playSound(null, coisa, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.2f, 1.1f);
		return paraABanca(mundo, new ItemStack(mundo.getRandom().nextInt(3) == 0 ? Items.SALMON : Items.COD), Oficio.QUITUTES, Oficio.BOTEQUIM);
	}

	/** Um carinho em quem está mais perto: gente ou galeto. */
	private @Nullable Carreto cuidado(ServerLevel mundo, GaloEntity quem) {
		final LivingEntity perto = mundo.getEntitiesOfClass(LivingEntity.class, quem.getBoundingBox().inflate(5, 2, 5),
				e -> e != quem && !e.isSpectator() && (e instanceof PovoEntity || e instanceof GaloEntity || e instanceof Player))
				.stream().min(Comparator.comparingDouble(quem::distanceToSqr)).orElse(null);
		if (perto == null)
			return null;
		quem.getLookControl().setLookAt(perto, 40, 40);
		mundo.sendParticles(ParticleTypes.HEART, perto.getX(), perto.getY(1) + 0.2, perto.getZ(), 1, 0.2, 0.1, 0.2, 0);
		if (perto instanceof GaloEntity g && !g.isDormindo() && golpes % 3 == 0)
			g.tocar("sacudir");
		return null;
	}

	/** Leva isto para o balcão mais perto de um destes ofícios. Sem nenhum por perto, fica onde está. */
	private @Nullable Carreto paraABanca(ServerLevel mundo, ItemStack que, Oficio... quais) {
		final Vec3 balcao = lida.banca(mundo, onde, PERTO, quais);
		return balcao == null ? null : new Carreto(que, balcao, (m, g) -> {
			mostrar(m, new ItemParticleOption(ParticleTypes.ITEM, que), 5, g.position().add(0, g.getBbHeight() * 0.6, 0), 0.2);
			m.playSound(null, g.blockPosition(), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.NEUTRAL, 0.4f, 1);
		});
	}
}
