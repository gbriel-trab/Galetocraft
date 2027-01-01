package br.galetocraft.trabalho.base;

import br.galetocraft.efeito.Miudos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.LongStream;

import com.mojang.serialization.Codec;

import org.jspecify.annotations.Nullable;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Baus;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.Servico;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Tombo;
import br.galetocraft.trabalho.area.Area;
import br.galetocraft.trabalho.area.AreaNaTela;
import br.galetocraft.trabalho.area.Faina;
import br.galetocraft.trabalho.area.Roteiro;
import br.galetocraft.trabalho.area.Servente;
import br.galetocraft.trabalho.companheiro.Arvore;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A estaca de trabalho: a pessoa a finca no chão, marca uma {@link Area} e diz o que se faz nela. Quem sabe o trabalho vai lá e faz, um
 * bloco de cada vez ({@link Servente}), e o que cai vai para o baú encostado nela ou, sem baú, para a caixa dela. Sem ninguém por perto
 * para ver, a conta é pelo tempo, como nos outros postos.
 */
public final class Estaca extends PostoComCaixa {
	/** De quanto em quanto tempo olha mais um pedaço da área, e de quanto em quanto procura os baús em volta (ticks). */
	private static final int OLHA = 5, BAUS = 20;
	/** Até onde um baú é dela, em blocos para cada lado. */
	private static final int PERTO = 3;
	/** Um bloco que não deu certo espera isto (ticks) e é tentado de novo, até tantas vezes. */
	private static final int ESPERA = 50, VEZES = 3;
	/** Quem não dá sinal há tanto tempo já não está aqui; e por quanto tempo ela se lembra de que não coube (ticks). */
	private static final int SUMIU = 40, CHEIA = 60;

	private static final Codec<LongStream> LUGARES = Codec.LONG_STREAM;

	/** Quem está trabalhando aqui com o próprio corpo: o nível dele, quando deu sinal e o bloco que é dele agora. */
	private static final class Vaga {
		int nivel;
		long sinal;
		@Nullable BlockPos bloco;
	}

	/** Um bloco que não deu certo: quantas vezes, e quando se tenta de novo. */
	private record Tropeco(int vezes, long quando) {}

	private @Nullable Area area;
	/** Acabou tudo o que havia para fazer na área. */
	private boolean pronta;
	private int feitas, total;
	/** Num muro, onde já se pôs um bloco: o que a pessoa tirar depois fica tirado. */
	private final Set<BlockPos> postos = new HashSet<>();

	private @Nullable Roteiro roteiro;
	private final Map<Servente, Vaga> gente = new HashMap<>();
	private final Map<BlockPos, Tropeco> tropecos = new HashMap<>();
	private List<BlockPos> baus = List.of();
	private long bausEm, cheiaAte;
	private @Nullable BlockPos ultimo;

	public Estaca(BlockPos onde, BlockState estado) {
		super(PostosDaBase.memoria("estaca"), onde, estado);
	}

	// ---------------------------------------------------------------- a área

	/** O que está marcado (null = a pessoa ainda não escolheu). */
	public @Nullable Area area() {
		return area;
	}

	public boolean pronta() {
		return pronta;
	}

	/** Quantos blocos já foram feitos, e quantos são ao todo (0 = não se conta: a roça e o mato não acabam). */
	public int feitas() {
		return feitas;
	}

	public int total() {
		return total;
	}

	/** Marca esta área e começa. Null = tira a marca. */
	public void marcar(ServerLevel mundo, @Nullable Area nova) {
		escalar(mundo, List.of());
		area = nova;
		pronta = false;
		feitas = 0;
		postos.clear();
		tropecos.clear();
		gente.clear();
		roteiro = null;
		ultimo = null;
		total = nova == null ? 0 : roteiro(mundo).contar(mundo);
		setChanged();
		mudou();
	}

	/** O que há para fazer (null = nada, ou nada agora). */
	public @Nullable Roteiro roteiro(ServerLevel mundo) {
		if (area == null || pronta || !ligado())
			return null;
		if (roteiro == null)
			roteiro = Roteiro.de(this, area);
		return roteiro;
	}

	@Override
	public Talento talento() {
		return area == null ? Talento.PLANTIO : area.faina().talento();
	}

	@Override
	public int lugares() {
		return area == null ? 1 : area.lugares();
	}

	@Override
	protected double ticksPorServico() {
		return area == null || area.faina() == Faina.ROCA ? super.ticksPorServico() : BaseRegras.ticks("estaca_" + area.faina().id());
	}

	/** Quem trabalha na área anda por ela. */
	@Override
	public Vec3 foco() {
		return ultimo == null ? super.foco() : ultimo.getCenter();
	}

	@Override
	public void tick(ServerLevel mundo) {
		if ((mundo.getGameTime() + worldPosition.hashCode()) % OLHA == 0 && dono() != null) {
			gente.values().removeIf(v -> mundo.getGameTime() - v.sinal > SUMIU);
			final Roteiro r = roteiro(mundo);
			if (r != null && aberta(mundo)) {
				r.olhar(mundo);
				if (r.acabou() && gente.values().stream().allMatch(v -> v.bloco == null))
					acabar(mundo);
			}
		}
		super.tick(mundo);
	}

	private boolean aberta(ServerLevel mundo) {
		return mundo.hasChunksAt(new BlockPos(area.x0(), area.y(), area.z0()), new BlockPos(area.x1(), area.y(), area.z1()));
	}

	/** Está tudo feito: quem marcou fica sabendo. */
	private void acabar(ServerLevel mundo) {
		pronta = true;
		roteiro = null;
		total = feitas;
		tropecos.clear();
		setChanged();
		mudou();
		final Vec3 p = worldPosition.getCenter();
		mundo.sendParticles(Miudos.BRILHO, p.x, p.y + 0.6, p.z, 14, 0.4, 0.4, 0.4, 0);
		mundo.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6f, 1.3f);
		if (mundo.getServer().getPlayerList().getPlayer(dono()) instanceof ServerPlayer quem)
			AreaNaTela.pronta(quem, area);
	}

	// ---------------------------------------------------------------- quem trabalha aqui com o próprio corpo

	@Override
	public @Nullable Servico comCorpo(UUID galeto) {
		return area == null ? null : new Servente(this);
	}

	/** Ele está aqui. */
	public void trabalha(Servente s, int nivel) {
		final Vaga v = gente.computeIfAbsent(s, k -> new Vaga());
		v.nivel = nivel;
		v.sinal = level.getGameTime();
	}

	public void saiu(Servente s) {
		gente.remove(s);
	}

	/** Quem anda com a pessoa também conta: com ele aqui, ela não está parada. */
	@Override
	protected boolean ajudado(ServerLevel mundo) {
		return gente.values().stream().anyMatch(v -> mundo.getGameTime() - v.sinal <= SUMIU);
	}

	/** O melhor bico dos que estão aqui, com o corpo ou só na conta. */
	public int melhorBico() {
		return Math.max(nivel(), gente.values().stream().mapToInt(v -> v.nivel).max().orElse(0));
	}

	/** Escolhe o próximo bloco para ele e o guarda: ninguém mais mexe nele (null = nada agora). */
	public @Nullable BlockPos reservar(Servente s, ServerLevel mundo, Vec3 daqui, int nivel) {
		trabalha(s, nivel);
		final Roteiro r = roteiro(mundo);
		final BlockPos p = r == null ? null : r.escolher(mundo, daqui, nivel, this::livre);
		gente.get(s).bloco = p;
		if (p != null)
			ultimo = p;
		return p;
	}

	private boolean livre(BlockPos p) {
		return gente.values().stream().noneMatch(v -> p.equals(v.bloco));
	}

	public @Nullable BlockPos reserva(Servente s) {
		final Vaga v = gente.get(s);
		return v == null ? null : v.bloco;
	}

	public void soltar(Servente s) {
		final Vaga v = gente.get(s);
		if (v != null)
			v.bloco = null;
	}

	/** Mais um pronto. */
	public void maisUm() {
		feitas++;
		if (total > 0)
			total = Math.max(total, feitas);
		tropecos.clear(); // o que saiu do caminho pode ter aberto passagem
		setChanged();
		mudou();
	}

	/** Este não deu certo agora: fica para daqui a pouco. */
	public void pular(BlockPos p) {
		final Tropeco t = tropecos.get(p);
		tropecos.put(p.immutable(), new Tropeco(t == null ? 1 : t.vezes + 1, level.getGameTime() + ESPERA));
	}

	/** Ninguém chega até este por enquanto. */
	public void naoAlcanca(BlockPos p) {
		pular(p);
		if (roteiro != null)
			roteiro.riscar(p);
	}

	/** Dá para tentar este agora? */
	public boolean tentar(BlockPos p) {
		final Tropeco t = tropecos.get(p);
		return t == null || t.vezes < VEZES && level.getGameTime() >= t.quando;
	}

	/** Este não deu certo, mas daqui a pouco se tenta de novo. */
	public boolean espera(BlockPos p) {
		final Tropeco t = tropecos.get(p);
		return t != null && t.vezes < VEZES;
	}

	// ---------------------------------------------------------------- o muro

	/** Aqui já houve um bloco posto por eles? */
	public boolean jaPos(BlockPos p) {
		return postos.contains(p);
	}

	public void posto(BlockPos p) {
		postos.add(p.immutable());
	}

	/** Onde há blocos para o muro: a caixa dela, ou o primeiro baú que os tem (null = em lugar nenhum). */
	public @Nullable BlockPos material(ServerLevel mundo) {
		if (caixa().hasAnyMatching(i -> Roteiro.entra(Faina.CONSTRUIR, i)))
			return worldPosition;
		for (BlockPos b : baus(mundo))
			if (Baus.contar(mundo, List.of(b), Roteiro::material) > 0)
				return b;
		return null;
	}

	/** Tira daqui até tantos blocos iguais. */
	public ItemStack tirarMaterial(ServerLevel mundo, BlockPos deOnde, int quantos) {
		if (!deOnde.equals(worldPosition)) {
			final ItemStack[] qual = { ItemStack.EMPTY };
			Baus.olhar(mundo, List.of(deOnde), i -> {
				if (qual[0].isEmpty() && Roteiro.material(i))
					qual[0] = i.copy();
			});
			ItemStack veio = ItemStack.EMPTY;
			for (ItemStack s : qual[0].isEmpty() ? List.<ItemStack>of() : Baus.tirar(mundo, List.of(deOnde), i -> ItemStack.isSameItemSameComponents(i, qual[0]), quantos))
				if (veio.isEmpty())
					veio = s;
				else
					veio.grow(s.getCount());
			return veio;
		}
		for (int i = 0; i < caixa().getContainerSize(); i++)
			if (Roteiro.entra(Faina.CONSTRUIR, caixa().getItem(i))) {
				setChanged();
				return caixa().removeItem(i, quantos);
			}
		return ItemStack.EMPTY;
	}

	// ---------------------------------------------------------------- para onde vai o que cai

	/** Os baús encostados nela, ou quase. */
	private List<BlockPos> baus(ServerLevel mundo) {
		if (mundo.getGameTime() >= bausEm) {
			bausEm = mundo.getGameTime() + BAUS;
			baus = Baus.perto(mundo, worldPosition, PERTO, PERTO).stream().filter(b -> Maos.pode(mundo, porQuem(mundo), b)).toList();
		}
		return baus;
	}

	@Override
	protected List<BlockPos> encostados(ServerLevel mundo) {
		return baus(mundo);
	}

	/** Aonde se leva isto: ao baú em que cabe; a semente e a muda que faltam na caixa, e o que não tem baú, à própria estaca. */
	public BlockPos deposito(ServerLevel mundo, ItemStack oque) {
		if (roteiro != null && area.faina() != Faina.CONSTRUIR && tenho(oque) < roteiro.guarda(oque))
			return worldPosition;
		final BlockPos b = Baus.ondeCabe(mundo, baus(mundo), oque);
		return b == null ? worldPosition : b;
	}

	private int tenho(ItemStack oque) {
		return super.sobram(oque);
	}

	/** Ele pôs isto aqui: devolve o que não coube. A terra que saiu do lugar do piso não vai para a caixa, que é do material. */
	public ItemStack receber(ServerLevel mundo, BlockPos onde, ItemStack oque) {
		if (!onde.equals(worldPosition))
			return Baus.guardar(mundo, List.of(onde), oque, false);
		if (area != null && area.faina() == Faina.CONSTRUIR && !Roteiro.material(oque)) {
			Containers.dropItemStack(mundo, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), oque);
			return ItemStack.EMPTY;
		}
		if (isRemoved()) { // ela foi quebrada: o que estava dentro já caiu, e isto cai também
			Containers.dropItemStack(mundo, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), oque);
			return ItemStack.EMPTY;
		}
		final ItemStack resto = oque.copy();
		Baus.guardar(caixa(), resto);
		setChanged();
		return resto;
	}

	/** Ele vai embora: tudo fica aqui, onde couber. */
	public void entregarTudo(ServerLevel mundo, ItemStack oque) {
		final ItemStack resto = receber(mundo, deposito(mundo, oque), oque);
		if (!resto.isEmpty())
			guardar(mundo, List.of(resto));
	}

	/** Alguém chegou com coisas e não havia lugar. */
	public void encheu() {
		cheiaAte = level.getGameTime() + CHEIA;
	}

	// ---------------------------------------------------------------- a conta do tempo, quando ninguém está vendo

	@Override
	protected @Nullable Parado falta(ServerLevel mundo) {
		if (area == null)
			return Parado.SEM_PEDIDO;
		if (pronta)
			return Parado.PRONTO;
		if (mundo.getGameTime() < cheiaAte)
			return Parado.CHEIO;
		if (area.faina() == Faina.CONSTRUIR && material(mundo) == null && gente.values().stream().allMatch(v -> v.bloco == null))
			return Parado.SEM_MATERIAL;
		return roteiro != null && (roteiro.tem() || gente.values().stream().anyMatch(v -> v.bloco != null)) ? null : Parado.ESPERANDO;
	}

	@Override
	protected int servir(ServerLevel mundo, int quantos) {
		int fez = 0;
		for (int tenta = 0; fez < quantos && tenta < 4 * quantos; tenta++) {
			final Roteiro r = roteiro(mundo);
			if (r == null || !aberta(mundo) || impede(mundo) != null && !(sobrou(r)))
				break;
			final List<ItemStack> safra = r.atrasada(mundo);
			if (safra != null) {
				fez++;
				guardarAqui(mundo, safra);
				continue;
			}
			final BlockPos p = r.escolher(mundo, foco(), Math.max(1, nivel()), this::livre);
			if (p == null) {
				r.olhar(mundo);
				if (!r.tem())
					break;
				continue;
			}
			if (umPorConta(mundo, r, p))
				fez++;
			else
				pular(p);
			r.riscar(p);
		}
		return fez;
	}

	/** Entre uma camada e outra não há nada à vista, mas ainda há o que olhar. */
	private boolean sobrou(Roteiro r) {
		return !r.tem() && !r.acabou() && area.faina() == Faina.CAVAR && level.getGameTime() >= cheiaAte;
	}

	private boolean umPorConta(ServerLevel mundo, Roteiro r, BlockPos p) {
		final ServerPlayer quem = porQuem(mundo);
		final Arvore a = r.arvore(mundo, p);
		final List<ItemStack> deu = new ArrayList<>();
		if (a != null)
			Tombo.derrubar(mundo, quem, null, foco(), a, ItemStack.EMPTY).acabar(quem, (o, l) -> deu.addAll(l));
		else {
			final List<ItemStack> l = r.fazer(mundo, quem, null, p, Math.max(1, nivel()));
			if (l == null || area.faina() == Faina.CONSTRUIR && !porBloco(mundo, quem, p))
				return false;
			deu.addAll(l);
		}
		ultimo = p;
		guardarAqui(mundo, deu);
		maisUm();
		return true;
	}

	private boolean porBloco(ServerLevel mundo, ServerPlayer quem, BlockPos p) {
		final BlockPos de = material(mundo);
		final ItemStack um = de == null ? ItemStack.EMPTY : tirarMaterial(mundo, de, 1);
		if (um.isEmpty())
			return false;
		if (!Roteiro.por(mundo, quem, p, um)) {
			receber(mundo, de, um);
			return false;
		}
		posto(p);
		return true;
	}

	private void guardarAqui(ServerLevel mundo, List<ItemStack> deu) {
		for (ItemStack s : deu)
			if (!s.isEmpty())
				entregarTudo(mundo, s);
	}

	@Override
	protected void voltou(ServerLevel mundo, long ticks) {
		super.voltou(mundo, ticks);
		final Roteiro r = roteiro(mundo);
		if (r != null && aberta(mundo)) {
			r.voltou(mundo, ticks);
			r.olharTudo(mundo);
		}
	}

	/** Longe de todos, a conta espera a área inteira chegar. */
	@Override
	protected boolean chegouTudo(ServerLevel mundo) {
		return super.chegouTudo(mundo) && (area == null || aberta(mundo));
	}

	// ---------------------------------------------------------------- a caixa e a tela

	@Override
	public boolean entra(ItemStack oque) {
		return area != null && Roteiro.entra(area.faina(), oque);
	}

	/** Um punhado de cada semente fica para plantar; o material da obra fica inteiro. */
	@Override
	public int sobram(ItemStack oque) {
		return super.sobram(oque) - (roteiro == null ? 0 : roteiro.guarda(oque));
	}

	/** Sem área marcada, o clique pergunta o que se vai fazer aqui. */
	@Override
	protected void abrir(ServerPlayer jogador) {
		if (area == null && ehDe(jogador))
			AreaNaTela.escolher(jogador, worldPosition);
		else
			super.abrir(jogador);
	}

	@Override
	protected void paraVer(ValueOutput saida) {
		super.paraVer(saida);
		guardarArea(saida);
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		guardarArea(saida);
		if (!postos.isEmpty())
			saida.store("postos", LUGARES, postos.stream().mapToLong(BlockPos::asLong));
	}

	private void guardarArea(ValueOutput saida) {
		if (area == null)
			saida.putBoolean("sem_area", true);
		else
			saida.store("area", Area.CODEC, area);
		if (pronta)
			saida.putBoolean("pronta", true);
		saida.putInt("feitas", feitas);
		saida.putInt("total", total);
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		// a estaca de antes de haver áreas cuidava da roça em volta dela: continua cuidando
		area = entrada.read("area", Area.CODEC).orElseGet(() -> entrada.getBooleanOr("sem_area", false) ? null : Area.antiga(worldPosition, BaseRegras.N.alcanceDaRoca()));
		pronta = entrada.getBooleanOr("pronta", false);
		feitas = entrada.getIntOr("feitas", 0);
		total = entrada.getIntOr("total", 0);
		postos.clear();
		entrada.read("postos", LUGARES).ifPresent(l -> l.mapToObj(BlockPos::of).forEach(postos::add));
		roteiro = null;
	}
}
