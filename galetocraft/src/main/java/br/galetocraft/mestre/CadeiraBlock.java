package br.galetocraft.mestre;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModBlocos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Cadeira de macarrão de um Mestre: ferro redondo pintado e fios de plástico esticados. São sete, uma por Mestre, e cada uma tem a
 * cor, o trançado e o recorte do encosto dele. Não tem receita: é prêmio.
 *
 * <p>Ao pôr do sol o dono da cor vem sentar nela ({@link Cadeiras}); fora disso, quem quiser senta.
 *
 * <p>Quem senta olha para a frente do bloco. O encosto passa um pouco da altura do bloco (até 1,33, na crista da cadeira do Mestre Terreiro).
 */
public final class CadeiraBlock extends BlocoDoTerreiro implements EntityBlock, AssentoEntity.DeSentar {
	/**
	 * O meio do assento, na altura em que o corpo encosta (virada para o norte). O assento tem 0,75 de largura e 0,65 de fundo.
	 * Na pose de montaria do jogador e dos Mestres a coxa fica 0,59 acima dos pés: quem senta entra com os pés 0,59 abaixo daqui.
	 */
	public static final Vec3 ASSENTO = new Vec3(0.5, 0.45, 0.5);

	static BlockEntityType<CadeiraMemoria> MEMORIA;

	private static final Map<String, CadeiraBlock> CADEIRAS = new LinkedHashMap<>();

	private static final VoxelShape DESENHO = Shapes.or(box(1.5, 6.2, 2.2, 14.5, 7.2, 13.4), // assento
			box(1.5, 7.2, 12, 14.5, 12, 14.4), box(1.5, 12, 13, 14.5, 16, 15.4), box(2.5, 16, 14, 13.5, 19.5, 16), // encosto
			box(0.5, 0, 2.3, 1.7, 11.6, 3.8), box(14.3, 0, 2.3, 15.5, 11.6, 3.8), // pés da frente
			box(0.5, 11, 3.4, 1.7, 12.1, 13), box(14.3, 11, 3.4, 15.5, 12.1, 13), // braços
			box(0.5, 0, 3.8, 1.7, 1, 14.7), box(14.3, 0, 3.8, 15.5, 1, 14.7), // trenó
			box(0.8, 1, 13, 2.5, 6.2, 14.7), box(13.5, 1, 13, 15.2, 6.2, 14.7)); // pés de trás
	private static final Map<Direction, VoxelShape> FORMAS = Shapes.rotateHorizontal(DESENHO);
	private static final Map<Direction, VoxelShape> COLISOES = colisao(DESENHO);

	/** O Mestre dono desta cadeira: um dos {@link Plumas#MESTRES}. */
	public final String mestre;

	private CadeiraBlock(String mestre, Properties propriedades) {
		super(propriedades);
		this.mestre = mestre;
	}

	public static void registrar() {
		for (String mestre : Plumas.MESTRES)
			CADEIRAS.put(mestre, ModBlocos.registrar("cadeira_" + mestre, p -> new CadeiraBlock(mestre, p), propriedades().mapColor(MapColor.METAL).sound(SoundType.LANTERN),
					ModBlocos.comDica("cadeira")));
		MEMORIA = ModBlocos.memoria("cadeira", CadeiraMemoria::new, CADEIRAS.values().toArray(Block[]::new));
	}

	/** As sete cadeiras, pelo Mestre, na ordem das plumas. */
	public static Map<String, CadeiraBlock> cadeiras() {
		return Collections.unmodifiableMap(CADEIRAS);
	}

	/** O lugar no mundo onde o corpo de quem senta encosta no assento. */
	public static Vec3 assento(BlockPos onde, BlockState estado) {
		return Vec3.atLowerCornerOf(onde).add(virar(ASSENTO, estado.getValue(FACING)));
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return FORMAS.get(estado.getValue(FACING));
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return COLISOES.get(estado.getValue(FACING));
	}

	// ---- quem é o dono e quem senta

	@Override
	public BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
		return new CadeiraMemoria(onde, estado);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level mundo, BlockState estado, BlockEntityType<T> tipo) {
		return mundo instanceof ServerLevel && tipo == MEMORIA ? (m, onde, e, memoria) -> ((CadeiraMemoria) memoria).tick((ServerLevel) m) : null;
	}

	@Override
	public void setPlacedBy(Level mundo, BlockPos onde, BlockState estado, LivingEntity quem, ItemStack item) {
		super.setPlacedBy(mundo, onde, estado, quem, item);
		if (quem instanceof ServerPlayer p && mundo.getBlockEntity(onde) instanceof CadeiraMemoria m) {
			m.definirDono(p.getUUID());
			Cadeiras.colocou(p, onde, mestre);
		}
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player jogador, BlockHitResult mira) {
		if (jogador.isSecondaryUseActive())
			return InteractionResult.PASS;
		if (mundo instanceof ServerLevel m && jogador instanceof ServerPlayer p)
			Cadeiras.usar(m, onde, estado, p);
		return InteractionResult.SUCCESS;
	}
}
