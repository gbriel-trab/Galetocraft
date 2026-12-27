package br.galetocraft.mundo;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.chefe.Donos;
import br.galetocraft.chefe.DonosRegras;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.texto.Textos;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** O que um galo do telhado lembra: quem o pôs, para que Mestre (ou, vencidos os sete, para que Dono do Pedaço) aponta e os lugares que já achou. */
public final class GaloDoTelhadoMemoria extends BlockEntity {
	private static final Codec<Map<String, BlockPos>> LUGARES = Codec.unboundedMap(Codec.STRING, BlockPos.CODEC);
	/** De quanto em quanto tempo ele confere se o Mestre para quem aponta já foi vencido. */
	private static final int OLHADA = 40;
	/** Começo do nome de um Dono do Pedaço em {@link #mestre} e {@link #lugares}. */
	private static final String DONO = Donos.TIPO + ":";
	/** Pontos olhados entre uma consulta e outra ao relógio. */
	static final int LOTE = 8;

	private @Nullable UUID dono;
	private String nomeDoDono = "";
	/** O Mestre, ou o Dono, para cujo lugar ele aponta ("" = só gira com o vento). */
	private String mestre = "";
	private boolean venceuTodos;
	private final Map<String, BlockPos> lugares = new HashMap<>();
	/** A procura acabou: quem não está em {@link #lugares} não tem lugar por perto. */
	private boolean procurou;

	// só com o mundo aberto
	private @Nullable BuscaDeLugares<Holder<Biome>> busca;
	/** À espera da procura: "" = o mais perto; um Mestre = o que vem depois dele; null = já decidiu. */
	private @Nullable String depoisDe;
	private @Nullable UUID quemPediu;

	// o que quem olha precisa saber (nunca o lugar: a página das plumas também não entrega)
	private @Nullable Float rumo;
	private boolean procurando;
	private long giraAte;

	private final GiroDoGalo giro = new GiroDoGalo();
	private boolean visto;

	public GaloDoTelhadoMemoria(BlockPos onde, BlockState estado) {
		super(GaloDoTelhado.MEMORIA, onde, estado);
	}

	// ---------------------------------------------------------------- no servidor

	void colocado(ServerLevel mundo, ServerPlayer quem) {
		dono = quem.getUUID();
		nomeDoDono = quem.getGameProfile().name();
		escolher(mundo, quem, "");
	}

	/** Tocaram nele: escolhe outro que falta ao dono. Sem o dono no jogo, só conta para onde aponta. */
	void tocado(ServerLevel mundo, ServerPlayer quem) {
		if (dono == null) { // posto por comando ou numa estrutura: é de quem toca primeiro
			colocado(mundo, quem);
			return;
		}
		if (noJogo(mundo) == null || depoisDe != null) {
			quemPediu = depoisDe != null ? quem.getUUID() : null;
			dizer(mundo, quem);
			return;
		}
		escolher(mundo, quem, mestre);
	}

	private @Nullable ServerPlayer noJogo(ServerLevel mundo) {
		return dono == null ? null : mundo.getServer().getPlayerList().getPlayer(dono);
	}

	/** Gira e escolhe: "" = o lugar mais perto; um Mestre = o próximo depois dele. */
	private void escolher(ServerLevel mundo, @Nullable ServerPlayer quem, String depois) {
		giraAte = mundo.getGameTime() + GaloDoTelhadoRegras.N.ticksGirando();
		depoisDe = depois;
		quemPediu = quem == null ? null : quem.getUUID();
		if (!decidir(mundo)) {
			if (quem != null)
				dizer(mundo, quem);
			mudou(mundo);
		}
	}

	/** Decide com o que a procura já achou. Devolve false se ainda falta procurar. */
	private boolean decidir(ServerLevel mundo) {
		final ServerPlayer d = noJogo(mundo);
		final Set<String> faltam = d == null ? Set.of() : GaloDoTelhado.faltam(d);
		if (d != null)
			venceuTodos = faltam.isEmpty();
		Optional<String> escolha = Optional.of(d == null ? mestre : "");
		final Donos.Proximo chefe = faltam.isEmpty() ? chefe(mundo, d) : null;
		if (chefe != null) {
			escolha = Optional.of(DONO + chefe.dono().especie());
			lugares.put(escolha.get(), chefe.onde());
		}
		if (d != null && !faltam.isEmpty() && GaloDoTelhado.oVentoAjuda(mundo)) {
			escolha = depoisDe.isEmpty() ? GaloDoTelhadoRegras.maisPerto(faltam, getBlockPos(), lugares, procurou)
					: GaloDoTelhadoRegras.proximo(faltam, depoisDe, lugares, procurou);
			if (escolha.isEmpty()) {
				if (busca == null) {
					busca = GaloDoTelhado.busca(mundo, getBlockPos(), faltam);
					GaloDoTelhado.entrarNaFila(this);
				}
				return false;
			}
		}
		mestre = escolha.get();
		depoisDe = null;
		apontar();
		mudou(mundo);
		final ServerPlayer pediu = quemPediu == null ? null : mundo.getServer().getPlayerList().getPlayer(quemPediu);
		quemPediu = null;
		if (pediu != null && pediu.level() == mundo)
			dizer(mundo, pediu);
		return true;
	}

	/** O próximo Dono do Pedaço de quem já venceu os sete Mestres e tem um galeto à altura, ou null. */
	private static Donos.@Nullable Proximo chefe(ServerLevel mundo, @Nullable ServerPlayer d) {
		return d != null && mundo == mundo.getServer().overworld() && Donos.pareo(d) ? Donos.proximo(d).orElse(null) : null;
	}

	private void apontar() {
		final BlockPos lugar = lugares.get(mestre);
		rumo = lugar == null ? null : GaloDoTelhadoRegras.rumo(getBlockPos(), lugar);
	}

	/** Um pedaço da procura, até esta hora. Devolve se ainda falta. */
	boolean procurar(long ate) {
		if (busca == null || !(level instanceof ServerLevel mundo))
			return false;
		boolean achou = false;
		do
			for (int i = 0; i < LOTE; i++)
				achou |= busca.andar();
		while (!busca.acabou() && System.nanoTime() < ate);
		final boolean falta = !busca.acabou();
		if (achou || !falta) {
			lugares.putAll(busca.achados());
			procurou |= !falta;
			setChanged();
			if (depoisDe != null)
				decidir(mundo);
		}
		if (!falta)
			busca = null;
		return falta;
	}

	void tick(ServerLevel mundo) {
		if (Math.floorMod(mundo.getGameTime() + getBlockPos().hashCode(), OLHADA) != 0)
			return;
		final ServerPlayer d = noJogo(mundo);
		if (d == null)
			return;
		nomeDoDono = d.getGameProfile().name();
		if (depoisDe == null && (mestre.isEmpty() ? podeEscolher(mundo, d) : mestre.startsWith(DONO) ? Donos.venceu(d, mestre.substring(DONO.length())) : Plumas.venceu(d, mestre)))
			escolher(mundo, null, "");
	}

	/** Está à toa, mas há o que escolher: o mundo fechou, ou o dono saiu, no meio da procura; ou o Bando dele já é páreo para um Dono. */
	private boolean podeEscolher(ServerLevel mundo, ServerPlayer d) {
		final Set<String> faltam = GaloDoTelhado.faltam(d);
		if (faltam.isEmpty())
			return chefe(mundo, d) != null;
		return GaloDoTelhado.oVentoAjuda(mundo) && (!procurou || faltam.stream().anyMatch(lugares::containsKey));
	}

	private void mudou(ServerLevel mundo) {
		procurando = depoisDe != null;
		setChanged();
		mundo.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	/**
	 * O lugar, nunca o nome do Mestre, que a página das plumas também esconde. O dono lê em cima da barra; a visita, na conversa:
	 * com o nome do dono na frente, a frase não cabe numa linha só.
	 */
	private void dizer(ServerLevel mundo, ServerPlayer quem) {
		final boolean dele = quem.getUUID().equals(dono);
		final MutableComponent fala = fala(mundo);
		quem.displayClientMessage(dele ? fala : Textos.t("galo_do_telhado.de", nomeDoDono, fala), dele);
	}

	MutableComponent fala(ServerLevel mundo) {
		if (venceuTodos && mestre.isEmpty())
			return depoisDosSete(mundo);
		if (!GaloDoTelhado.oVentoAjuda(mundo))
			return Textos.t("galo_do_telhado.nao_ajuda");
		if (depoisDe != null)
			return Textos.t("galo_do_telhado.procurando");
		if (mestre.isEmpty())
			return Textos.t("galo_do_telhado.nada");
		return Textos.t(rumo == null ? "galo_do_telhado.aqui" : "galo_do_telhado.aponta",
				mestre.startsWith(DONO) ? Textos.t("galo_do_telhado.lugar.dono", DonosRegras.N.dono(mestre).nivel()) : Textos.t("galo_do_telhado.lugar." + mestre));
	}

	/** Os sete já têm cor, e ele não aponta para ninguém: faltam Donos, e o Bando ainda é fraco; ou não falta mais nada. */
	private MutableComponent depoisDosSete(ServerLevel mundo) {
		final ServerPlayer d = noJogo(mundo);
		if (d != null && Donos.proximo(d).isPresent() && !Donos.pareo(d))
			return Textos.t("galo_do_telhado.donos", DonosRegras.N.aPartirDoNivel());
		return Textos.t(d != null && DonosRegras.N.donos().keySet().stream().allMatch(id -> Donos.venceu(d, id)) ? "galo_do_telhado.tudo" : "galo_do_telhado.completo");
	}

	/** O Mestre, ou o Dono ("dono:vagalo"), para cujo lugar ele aponta, ou "". */
	public String mestre() {
		return mestre;
	}

	/** Graus a partir do norte, no sentido do relógio; null = só o vento manda. */
	public @Nullable Float rumo() {
		return rumo;
	}

	public boolean procurando() {
		return procurando;
	}

	/** Os lugares já achados (para o teste automático). */
	public Map<String, BlockPos> testeLugares() {
		return Map.copyOf(lugares);
	}

	/** A procura já acabou e está guardada (para o teste automático). */
	public boolean testeProcurou() {
		return procurou;
	}

	// ---------------------------------------------------------------- em quem olha

	void tickDeQuemOlha(Level mundo) {
		final long agora = mundo.getGameTime();
		final boolean girando = procurando || agora < giraAte;
		if (!visto && !girando && rumo != null)
			giro.parar(rumo);
		visto = true;
		giro.tick(girando, rumo, vento(mundo), agora);
		if (giro.deuUmaVolta() && (girando || rumo != null))
			mundo.playLocalSound(getBlockPos(), GaloDoTelhado.RANGIDO, SoundSource.BLOCKS, 0.3f, (float) (0.8 + giro.velocidade() * 0.02), false);
	}

	private static double vento(Level mundo) {
		final GaloDoTelhadoRegras.Numeros n = GaloDoTelhadoRegras.N;
		return mundo.isThundering() ? n.ventoTempestade() : mundo.isRaining() ? n.ventoChuva() : n.ventoBom();
	}

	/** Para o desenho: o lado para onde o bico olha agora. */
	public GiroDoGalo giro() {
		return giro;
	}

	// ---------------------------------------------------------------- guardar e mandar

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		saida.storeNullable("dono", UUIDUtil.CODEC, dono);
		saida.putString("nome_do_dono", nomeDoDono);
		saida.putString("mestre", mestre);
		saida.putBoolean("venceu_todos", venceuTodos);
		saida.store("lugares", LUGARES, lugares);
		saida.putBoolean("procurou", procurou);
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		dono = entrada.read("dono", UUIDUtil.CODEC).orElse(null);
		nomeDoDono = entrada.getStringOr("nome_do_dono", "");
		mestre = entrada.getStringOr("mestre", "");
		venceuTodos = entrada.getBooleanOr("venceu_todos", false);
		lugares.clear();
		lugares.putAll(entrada.read("lugares", LUGARES).orElse(Map.of()));
		procurou = entrada.getBooleanOr("procurou", false);
		apontar();
		// daqui para baixo, só no pacote para quem olha
		entrada.read("rumo", Codec.FLOAT).ifPresent(r -> rumo = r);
		procurando = entrada.getBooleanOr("procurando", false);
		giraAte = entrada.getLongOr("gira_ate", 0);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registros) {
		final CompoundTag t = new CompoundTag();
		if (rumo != null)
			t.putFloat("rumo", rumo);
		t.putBoolean("procurando", procurando);
		t.putLong("gira_ate", giraAte);
		return t;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
