package br.galetocraft.casa;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.Balaio.Presente;
import br.galetocraft.mundo.Dia;
import br.galetocraft.registro.ModBlocos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * O que o poleiro (a metade de baixo) lembra: de quem ele é, o que há no balaio e o retrato de quem mora ali, para os moradores continuarem no
 * terreiro com o dono fora do jogo. Quem manda na lista é o dono ({@link Moradores}); aqui fica só a cópia.
 */
public final class PoleiroMemoria extends BlockEntity {
	private static BlockEntityType<PoleiroMemoria> tipo;

	private UUID dono;
	private String nomeDoDono = "";
	private List<Guardado> retratos = List.of();
	private Balaio.Conta balaio = Balaio.Conta.VAZIA;
	/** Os galetos no mundo (só no servidor; nada disto é salvo). */
	final PoleiroVida vida = new PoleiroVida(this);

	public PoleiroMemoria(BlockPos onde, BlockState estado) {
		super(tipo, onde, estado);
	}

	static void registrar(PoleiroBlock bloco) {
		tipo = ModBlocos.memoria("poleiro", PoleiroMemoria::new, bloco);
	}

	public UUID dono() {
		return dono;
	}

	public String nomeDoDono() {
		return nomeDoDono;
	}

	/** Quem mora aqui, na ordem do Bando e do Plantel do dono. */
	public List<Guardado> retratos() {
		return retratos;
	}

	public boolean ehDe(Player jogador) {
		return jogador.getUUID().equals(dono);
	}

	void tomarPosse(Player jogador) {
		dono = jogador.getUUID();
		nomeDoDono = jogador.getPlainTextName();
		setChanged();
	}

	GlobalPos lugar() {
		return GlobalPos.of(level.dimension(), worldPosition);
	}

	/** Refaz os retratos com o que o dono tem agora: quem saiu, quem chegou, nível e apelido novos. */
	void atualizar(ServerPlayer jogador) {
		final Map<UUID, GlobalPos> casas = Moradores.de(jogador);
		final GlobalPos aqui = lugar();
		final List<Guardado> novos = EquipeTreinador.de(jogador).todos().stream().filter(g -> aqui.equals(casas.get(g.id())))
				.map(g -> retratos.stream().filter(r -> igual(r, g)).findFirst()
						.orElseGet(() -> new Guardado(g.id(), g.especie(), g.individuo().copia(), g.memoria()))).toList();
		if (novos.equals(retratos) && nomeDoDono.equals(jogador.getPlainTextName()))
			return;
		balaio = balaio.mudou(retratos, novos, Dia.hoje(jogador.level()));
		retratos = novos;
		nomeDoDono = jogador.getPlainTextName();
		setChanged();
	}

	/** O retrato ainda serve? O que se vê de um morador é a espécie, o nível e o apelido. */
	private static boolean igual(Guardado r, Guardado g) {
		return r.id().equals(g.id()) && r.especie().equals(g.especie()) && r.individuo().nivel() == g.individuo().nivel()
				&& r.memoria().apelido().equals(g.memoria().apelido());
	}

	// ---------------------------------------------------------------- o balaio

	/** Quem ainda não deixou o presente de hoje deixa agora, e o desenho do balaio fica de acordo. */
	void deixarPresentes(ServerLevel mundo) {
		if (!mundo.isLoaded(worldPosition))
			return;
		final Balaio.Conta nova = balaio.em(Dia.hoje(mundo), retratos, mundo.getRandom());
		if (nova != balaio) {
			balaio = nova;
			setChanged();
		}
		desenharBalaio(mundo);
	}

	private void desenharBalaio(ServerLevel mundo) {
		final BlockState estado = getBlockState();
		if (estado.getValue(PoleiroBlock.CHEIO) == balaio.presentes().isEmpty())
			mundo.setBlock(worldPosition, estado.setValue(PoleiroBlock.CHEIO, !balaio.presentes().isEmpty()), Block.UPDATE_CLIENTS);
	}

	/** Tira tudo o que está no balaio. */
	List<Presente> esvaziarBalaio() {
		final List<Presente> p = balaio.presentes();
		if (level instanceof ServerLevel mundo && !p.isEmpty()) {
			// antes de levar, quem devia o de hoje acerta a conta: o de ontem já está ali, então não deixa outro
			balaio = balaio.em(Dia.hoje(mundo), retratos, mundo.getRandom());
			final List<Presente> todos = balaio.presentes();
			balaio = balaio.semPresentes();
			setChanged();
			desenharBalaio(mundo);
			return todos;
		}
		return p;
	}

	List<Presente> presentes() {
		return balaio.presentes();
	}

	/** Quebraram o poleiro: o que estava no balaio cai no chão e as vagas voltam para o dono, se ele está no jogo (senão {@link Moradores#conferir} acerta depois). */
	@Override
	public void preRemoveSideEffects(BlockPos onde, BlockState estado) {
		super.preRemoveSideEffects(onde, estado);
		if (level instanceof ServerLevel mundo)
			balaio.presentes().forEach(p -> Containers.dropItemStack(mundo, onde.getX(), onde.getY(), onde.getZ(), p.item().copy()));
		balaio = Balaio.Conta.VAZIA;
		if (level instanceof ServerLevel mundo && dono != null && mundo.getServer().getPlayerList().getPlayer(dono) instanceof ServerPlayer p)
			Moradores.despejar(p, lugar());
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		dono = entrada.read("dono", UUIDUtil.CODEC).orElse(null);
		nomeDoDono = entrada.getStringOr("nome_do_dono", "");
		retratos = entrada.read("moradores", Guardado.CODEC.listOf()).orElse(List.of());
		balaio = entrada.read("balaio", Balaio.Conta.CODEC).orElse(Balaio.Conta.VAZIA);
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		saida.storeNullable("dono", UUIDUtil.CODEC, dono);
		saida.putString("nome_do_dono", nomeDoDono);
		if (!retratos.isEmpty())
			saida.store("moradores", Guardado.CODEC.listOf(), retratos);
		if (!balaio.equals(Balaio.Conta.VAZIA))
			saida.store("balaio", Balaio.Conta.CODEC, balaio);
	}
}
