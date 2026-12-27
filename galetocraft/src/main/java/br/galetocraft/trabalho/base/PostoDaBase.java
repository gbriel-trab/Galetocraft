package br.galetocraft.trabalho.base;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.trabalho.Maos;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Um posto com bloco, dono e tela ({@link PostoMenu}). O que cada um faz está na classe dele. */
public abstract class PostoDaBase extends PostoMemoria implements ExtendedScreenHandlerFactory<PostoMenu.Abertura> {
	/** Quantas fases tem o desenho de quem muda aos poucos ({@link PostoBlock#FASE}). */
	protected static final int FASES = 4;

	/** Uma coisa que o posto serve em volta dele, e quantas há: as fornalhas, a terra molhada, as lâmpadas. */
	public record Servido(Item oque, int quantos) {
		static final Codec<Servido> CODEC = RecordCodecBuilder.create(i -> i.group(
				BuiltInRegistries.ITEM.byNameCodec().fieldOf("oque").forGetter(Servido::oque),
				Codec.INT.fieldOf("quantos").forGetter(Servido::quantos)).apply(i, Servido::new));
	}

	private List<Servido> servidos = List.of();

	protected PostoDaBase(BlockEntityType<?> tipo, BlockPos onde, BlockState estado) {
		super(tipo, onde, estado);
	}

	@Override
	protected double ticksPorServico() {
		return BaseRegras.ticks(PostosDaBase.nome(this));
	}

	/** Em nome de quem o serviço é feito. */
	protected final ServerPlayer porQuem(ServerLevel mundo) {
		return Maos.porQuem(mundo, dono(), nomeDoDono());
	}

	/** O nível do talento de quem sabe mais entre os que estão aqui (0 = ninguém). */
	protected final int nivel() {
		return turma().stream().mapToInt(Escalado::nivel).max().orElse(0);
	}

	/** Depois de uma ausência a conta espera o poleiro e o resto da base chegarem: é lá que estão os baús. */
	@Override
	protected boolean chegouTudo(ServerLevel mundo) {
		final BlockPos b = base();
		return b == null || mundo.isLoaded(b) && mundo.getBlockEntity(b) instanceof PoleiroMemoria p
				&& mundo.hasChunksAt(b.offset(-p.base().raio(), 0, -p.base().raio()), b.offset(p.base().raio(), 0, p.base().raio()));
	}

	@Override
	public void tick(ServerLevel mundo) {
		super.tick(mundo);
		final BlockState s = getBlockState();
		if (s.hasProperty(PostoBlock.ACESO) && s.getValue(PostoBlock.ACESO) != trabalhando())
			mundo.setBlock(worldPosition, s.setValue(PostoBlock.ACESO, trabalhando()), Block.UPDATE_ALL);
	}

	protected final int fase() {
		return getBlockState().getValue(PostoBlock.FASE);
	}

	protected final void fase(ServerLevel mundo, int qual) {
		if (fase() != qual)
			mundo.setBlock(worldPosition, getBlockState().setValue(PostoBlock.FASE, qual), Block.UPDATE_CLIENTS);
	}

	/** Um serviço feito se vê e se ouve, baixinho; o que foi acertado de uma ausência, não. */
	protected final void mostrar(ServerLevel mundo, ParticleOptions pedacinhos, int quantos, Vec3 onde, SoundEvent som, float volume) {
		if (devendo())
			return;
		mundo.sendParticles(pedacinhos, onde.x, onde.y, onde.z, quantos, 0.2, 0.12, 0.2, 0.04);
		mundo.playSound(null, onde.x, onde.y, onde.z, som, SoundSource.BLOCKS, volume, 0.9f + mundo.getRandom().nextFloat() * 0.25f);
	}

	// ---------------------------------------------------------------- a tela

	public final List<Servido> servidos() {
		return servidos;
	}

	/** Conta para a tela o que o posto serve agora, do que há mais para o que há menos. */
	protected final void servidos(Map<Item, Integer> quais) {
		final List<Servido> l = quais.entrySet().stream().map(e -> new Servido(e.getKey(), e.getValue()))
				.sorted(Comparator.comparingInt(Servido::quantos).reversed().thenComparing(v -> BuiltInRegistries.ITEM.getKey(v.oque()))).toList();
		if (l.equals(servidos))
			return;
		servidos = l;
		mudou();
	}

	/** Clicaram neste posto: abre a tela dele. */
	protected void abrir(ServerPlayer jogador) {
		jogador.openMenu(this);
	}

	/** Dá para usar isto como amostra do que se quer aqui? */
	public boolean serveDeAmostra(ItemStack oque) {
		return false;
	}

	@Override
	public Component getDisplayName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory bolsa, Player jogador) {
		return new PostoMenu(id, bolsa, this);
	}

	@Override
	public PostoMenu.Abertura getScreenOpeningData(ServerPlayer jogador) {
		return PostoMenu.Abertura.de(this);
	}

	@Override
	protected void paraVer(ValueOutput saida) {
		super.paraVer(saida);
		if (!servidos.isEmpty())
			saida.store("servidos", Servido.CODEC.listOf(), servidos);
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		servidos = entrada.read("servidos", Servido.CODEC.listOf()).orElse(List.of());
	}
}
