package br.galetocraft.casa;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.Balaio.Presente;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.mundo.Dia;
import br.galetocraft.mundo.PenaDourada;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.trabalho.Talentos;
import br.galetocraft.trabalho.base.Base;
import br.galetocraft.trabalho.base.Turma;
import br.galetocraft.vila.DadosDaVila;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * O que o poleiro (a metade de baixo) lembra: de quem ele é, o que há no balaio e o retrato de quem mora ali, para os moradores
 * continuarem no terreiro com o dono fora do jogo. Quem manda na lista é o dono ({@link Moradores}); aqui fica só a cópia.
 */
public final class PoleiroMemoria extends BlockEntity {
	private static BlockEntityType<PoleiroMemoria> tipo;

	private UUID dono;
	private String nomeDoDono = "";
	private List<Guardado> retratos = List.of();
	private Balaio.Conta balaio = Balaio.Conta.VAZIA;
	/** Quantos galetos da terra moram aqui, se o poleiro é de uma vila (0 = é de um jogador). E de que estilo é a vila. */
	private int daVila;
	private String estilo = "";
	/** O que a base em volta já conquistou, e quem trabalha em quê ({@link Turma}). */
	private Base base = Base.NOVA;
	private final Turma turma = new Turma(this);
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

	/** Este poleiro nasceu com uma vila: ninguém toma posse dele, e quem mora ali não vai embora com ninguém. */
	public boolean daVila() {
		return daVila > 0;
	}

	/** Os galetos da vila são sempre os mesmos: saem do lugar do poleiro. */
	private void povoar() {
		final RandomSource sorte = RandomSource.create(Mth.getSeed(worldPosition));
		final List<String> especies = new ArrayList<>(DadosDaVila.galetos(estilo));
		Util.shuffle(especies, sorte);
		final List<Guardado> l = new ArrayList<>();
		for (int i = 0; i < daVila; i++) {
			final Especie e = DadosGaletocraft.get().especie(especies.get(i % especies.size()));
			l.add(new Guardado(new UUID(sorte.nextLong(), sorte.nextLong()), e.id(), Individuo.novo(e, sorte, sorte.nextIntBetweenInclusive(5, 16))));
		}
		retratos = List.copyOf(l);
		setChanged();
	}

	public Base base() {
		return base;
	}

	public void base(Base nova) {
		if (nova.equals(base))
			return;
		final boolean subiu = nova.nivel() != base.nivel();
		base = nova;
		setChanged();
		if (subiu)
			contar();
	}

	/** De quem é e até onde a base alcança: é tudo o que o cliente sabe de um poleiro. */
	private void contar() {
		if (level instanceof ServerLevel mundo)
			mundo.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registros) {
		final TagValueOutput saida = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registros);
		saida.storeNullable("dono", UUIDUtil.CODEC, dono);
		saida.store("base", Base.CODEC, Base.NOVA.noNivel(base.nivel()));
		return saida.buildResult();
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	public Turma turma() {
		return turma;
	}

	/** A base subiu de nível: todos cantam debaixo de uma chuva de penas douradas. */
	public void festejar(ServerLevel mundo) {
		for (int i = 0; i < 6; i++)
			PenaDourada.soltar(mundo, Vec3.atBottomCenterOf(worldPosition).add(Math.cos(i) * 1.6, 2.4 + i * 0.2, Math.sin(i) * 1.6), 6);
		mundo.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.7f, 0.9f);
		vida.corpos().stream().filter(c -> !c.isDormindo()).forEach(c -> {
			c.cantar();
			PenaDourada.soltar(mundo, c.position().add(0, c.getBbHeight(), 0), 3);
		});
	}

	/** O cocho foi servido: quem está à vista come junto antes de voltar ao trabalho. */
	public void servir(BlockPos cocho, long agora) {
		vida.lida().servir(cocho, agora);
	}

	/** O teatro do trabalho, para quem quiser dar o que fazer aos moradores (a vila). */
	public Lida lida() {
		return vida.lida();
	}

	void tomarPosse(Player jogador) {
		tomarPosse(jogador.getUUID(), jogador.getPlainTextName());
	}

	/** Quem pôs o poleiro é o dono dele, mesmo se quem o pôs foi a obra dessa pessoa. */
	public void tomarPosse(UUID quem, String nome) {
		if (daVila()) { // levaram o poleiro da vila para casa
			daVila = 0;
			retratos = List.of();
		}
		dono = quem;
		nomeDoDono = nome;
		setChanged();
		contar();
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

	/** O retrato ainda serve? O que se vê de um morador é a espécie, o nível, o apelido e o que ele sabe fazer. */
	private static boolean igual(Guardado r, Guardado g) {
		return r.id().equals(g.id()) && r.especie().equals(g.especie()) && r.individuo().nivel() == g.individuo().nivel()
				&& r.memoria().apelido().equals(g.memoria().apelido()) && Talentos.de(r).equals(Talentos.de(g));
	}

	// ---------------------------------------------------------------- o balaio

	/** Quem ainda não deixou o presente de hoje deixa agora, e o desenho do balaio fica de acordo. */
	void deixarPresentes(ServerLevel mundo) {
		if (!mundo.isLoaded(worldPosition))
			return;
		if (daVila()) {
			if (retratos.isEmpty())
				povoar();
			return; // o que eles acham é da vila
		}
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

	/** Tira tudo o que está no balaio, com o de hoje de quem ainda não tinha deixado. */
	List<Presente> esvaziarBalaio(ServerLevel mundo) {
		deixarPresentes(mundo);
		final List<Presente> p = balaio.presentes();
		balaio = balaio.semPresentes();
		setChanged();
		desenharBalaio(mundo);
		return p;
	}

	List<Presente> presentes() {
		return balaio.presentes();
	}

	/**
	 * Quebraram o poleiro: o que estava no balaio cai no chão e as vagas voltam para o dono, se ele está no jogo (senão
	 * {@link Moradores#conferir} acerta depois).
	 */
	@Override
	public void preRemoveSideEffects(BlockPos onde, BlockState estado) {
		super.preRemoveSideEffects(onde, estado);
		if (level instanceof ServerLevel mundo) {
			turma.guardar(mundo);
			balaio.presentes().forEach(p -> Containers.dropItemStack(mundo, onde.getX(), onde.getY(), onde.getZ(), p.item().copy()));
		}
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
		daVila = Mth.clamp(entrada.getIntOr("da_vila", 0), 0, 6);
		estilo = entrada.getStringOr("estilo", "");
		base = entrada.read("base", Base.CODEC).orElse(Base.NOVA);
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
		if (!base.equals(Base.NOVA))
			saida.store("base", Base.CODEC, base);
		if (daVila()) {
			saida.putInt("da_vila", daVila);
			saida.putString("estilo", estilo);
		}
	}
}
