package br.galetocraft.regiao;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.serialization.Codec;
import org.jspecify.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.efeito.Miudos;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mundo.Dia;
import br.galetocraft.guia.Guia;
import br.galetocraft.guia.Passo;
import br.galetocraft.jogador.Recados;
import br.galetocraft.regiao.Regioes.Regiao;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.spawn.Visitas;
import br.galetocraft.texto.Textos;

/**
 * O que o marco de um recanto sabe: com que região o lugar se parece, quanto há de cada pedido e quantas estrelas já tem. Quem diz se ele
 * vale é a base ({@code trabalho.base.Turma}): o marco longe do poleiro é só um enfeite.
 */
public final class MarcoMemoria extends BlockEntity {
	/** Em que pé ele está com a base. */
	public enum Lugar {
		/** Nenhum poleiro do dono alcança aqui. */
		LONGE,
		/** A base já tem todos os recantos que o nível dela deixa. */
		SOBRANDO,
		/** Já há outro desta região, com mais estrelas ou mais perto do poleiro. */
		REPETIDO,
		VALE
	}

	/** De quanto em quanto tempo ele conta os blocos, e quanto uma resposta da base vale, em ticks. */
	private static final int CONTA = 40, LEMBRA = 220;
	/** O dono só vê a festa de perto, e o vizinho do mato só aparece com ele ali. */
	private static final double FESTA = 24, VISITA = 40;
	/** Em quantas olhadas do dia se tenta trazer alguém do mato: nem sempre há um bom lugar. */
	private static final double CHANCE_DA_VISITA = 0.2;

	private static BlockEntityType<MarcoMemoria> tipo;
	/** O ar do recanto (as folhas que caem, a neve, os vaga-lumes): quem o desenha é o cliente, que se apresenta aqui. */
	public static Consumer<MarcoMemoria> ar = m -> {};

	private @Nullable UUID dono;
	/** A região que a pessoa quer montar aqui ("" = a que o marco achar parecida). */
	private String escolhida = "";
	private @Nullable Regiao regiao;
	private List<Integer> tem = List.of(0, 0, 0);
	private int estrelas;
	private Lugar lugar = Lugar.LONGE;
	private long respondeu, visita = -1;

	public MarcoMemoria(BlockPos onde, BlockState estado) {
		super(tipo, onde, estado);
	}

	static void registrar(MarcoBlock bloco) {
		tipo = ModBlocos.memoria("marco", MarcoMemoria::new, bloco);
	}

	public @Nullable UUID dono() {
		return dono;
	}

	public boolean ehDe(Player p) {
		return p.getUUID().equals(dono);
	}

	void tomarPosse(Player p) {
		dono = p.getUUID();
		setChanged();
	}

	/** Com que região o recanto se parece (null = ainda não contou). */
	public @Nullable Regiao regiao() {
		return regiao;
	}

	public String escolhida() {
		return escolhida;
	}

	public List<Integer> tem() {
		return tem;
	}

	public int estrelas() {
		return estrelas;
	}

	public Lugar lugar() {
		return lugar;
	}

	/** A pessoa diz o que quer montar aqui ("" = deixa o marco adivinhar). */
	void escolher(String qual) {
		escolhida = Regioes.de(qual) == null ? "" : qual;
		if (level instanceof ServerLevel mundo)
			contar(mundo);
	}

	/** A base respondeu: este recanto vale, ou por que não. */
	public void daBase(Lugar qual, long agora) {
		respondeu = agora;
		if (lugar == qual)
			return;
		lugar = qual;
		avisarClientes();
	}

	// ---------------------------------------------------------------- a cada tick

	void tick(ServerLevel mundo) {
		final long agora = mundo.getGameTime();
		if ((agora + worldPosition.hashCode()) % CONTA != 0)
			return;
		contar(mundo);
		if (lugar != Lugar.LONGE && agora - respondeu > LEMBRA)
			daBase(Lugar.LONGE, respondeu);
		receber(mundo);
	}

	/** Conta os blocos em volta. Mudou o número de estrelas: o marco se acende, e quem montou vê. */
	public void contar(ServerLevel mundo) {
		final int[] contagem = Recanto.contar(mundo, worldPosition);
		final Regiao antes = regiao, quer = Regioes.de(escolhida);
		regiao = quer != null ? quer : Recanto.parecida(contagem, regiao, Regioes.daqui(mundo.getBiome(worldPosition)));
		final Recanto.Leitura l = regiao == null ? new Recanto.Leitura(List.of(0, 0, 0), 0) : Recanto.ler(contagem, regiao);
		if (regiao == antes && l.tem().equals(tem))
			return;
		final boolean mais = l.estrelas() > (regiao == antes ? estrelas : 0);
		tem = l.tem();
		estrelas = l.estrelas();
		if (getBlockState().getValue(MarcoBlock.ESTRELAS) != estrelas)
			mundo.setBlock(worldPosition, getBlockState().setValue(MarcoBlock.ESTRELAS, estrelas), Block.UPDATE_CLIENTS);
		setChanged();
		avisarClientes();
		if (mais)
			festejar(mundo);
	}

	private void festejar(ServerLevel mundo) {
		final Vec3 p = Vec3.atBottomCenterOf(worldPosition);
		mundo.sendParticles(Miudos.ESTRELINHA, p.x, p.y + 1.1, p.z, 6 * estrelas, 0.25, 0.15, 0.25, 0.08);
		mundo.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.5f, 1.1f + estrelas * 0.15f);
		if (dono == null || !(mundo.getPlayerByUUID(dono) instanceof ServerPlayer d) || !d.position().closerThan(p, FESTA))
			return;
		if (estrelas > 1)
			Guia.marcar(d, Passo.RECANTO);
		final Component texto = Textos.t("recanto.estrela." + estrelas, regiao.nome());
		if (estrelas == Recanto.ESTRELAS)
			Recados.avisar(d, Recados.Assunto.BASE, texto, ChatFormatting.GOLD, false, worldPosition);
		else
			d.displayClientMessage(texto.copy().withStyle(ChatFormatting.GOLD), true);
	}

	/** Com duas estrelas, uma vez por dia, alguém do mato daquela região vem conhecer o lugar: só quem o dono já encontrou por aí. */
	private void receber(ServerLevel mundo) {
		final long hoje = Dia.hoje(mundo);
		if (lugar != Lugar.VALE || estrelas < 2 || visita == hoje || dono == null || !(mundo.getPlayerByUUID(dono) instanceof ServerPlayer d)
				|| !d.position().closerThan(Vec3.atCenterOf(worldPosition), VISITA) || mundo.getRandom().nextDouble() > CHANCE_DA_VISITA)
			return;
		final List<String> podem = HabitatGaletos.daRegiao(regiao).stream().filter(id -> vem(d, id)).toList();
		if (podem.isEmpty())
			return;
		final GaloEntity g = Visitas.trazerVizinho(d, podem.get(mundo.getRandom().nextInt(podem.size())), worldPosition);
		if (g == null)
			return;
		visita = hoje;
		setChanged();
		d.displayClientMessage(Textos.t("recanto.visita", g.getName(), regiao.nome()).withStyle(ChatFormatting.GREEN), true);
	}

	private static boolean vem(ServerPlayer d, String id) {
		final Especie e = DadosGaletocraft.get().especie(id);
		return e != null && ("Comum".equals(e.raridade()) || "Raro".equals(e.raridade()) && !e.primeiraForma())
				&& Descobertas.de(d).conhecimento(id) != Descobertas.Conhecimento.DESCONHECIDA;
	}

	/** Para as provas: o vizinho do mato pode vir de novo hoje. */
	public void testeNovoDia() {
		visita = -1;
	}

	// ---------------------------------------------------------------- guardar e contar ao cliente

	/** A cor da região, para as penas do marco. */
	@Override
	public @Nullable Object getRenderData() {
		return regiao == null ? null : regiao.cor();
	}

	private void avisarClientes() {
		if (level instanceof ServerLevel mundo)
			mundo.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registros) {
		final TagValueOutput saida = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registros);
		guardar(saida);
		saida.putString("lugar", lugar.name());
		return saida.buildResult();
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		final Regiao antes = regiao;
		dono = entrada.read("dono", UUIDUtil.CODEC).orElse(null);
		escolhida = entrada.getStringOr("escolhida", "");
		regiao = Regioes.de(entrada.getStringOr("regiao", ""));
		tem = entrada.read("tem", Codec.INT.listOf()).filter(l -> l.size() == Recanto.ESTRELAS).orElse(List.of(0, 0, 0));
		estrelas = entrada.getIntOr("estrelas", 0);
		visita = entrada.getLongOr("visita", -1);
		lugar = entrada.getString("lugar").map(Lugar::valueOf).orElse(Lugar.LONGE);
		if (level != null && level.isClientSide() && antes != regiao) // a cor das pétalas é a da região: o bloco se desenha de novo
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		guardar(saida);
	}

	private void guardar(ValueOutput saida) {
		saida.storeNullable("dono", UUIDUtil.CODEC, dono);
		saida.putString("escolhida", escolhida);
		if (regiao != null)
			saida.putString("regiao", regiao.id());
		saida.store("tem", Codec.INT.listOf(), tem);
		saida.putInt("estrelas", estrelas);
		saida.putLong("visita", visita);
	}
}
