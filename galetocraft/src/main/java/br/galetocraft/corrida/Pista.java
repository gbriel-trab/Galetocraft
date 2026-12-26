package br.galetocraft.corrida;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Uma pista: de quatro a doze porteiras numeradas, e de cada espécie a melhor volta de até cinco pessoas. Sai-se da 1, passa-se por todas na
 * ordem e termina-se na 1. Cada marca é de um desenho da pista: se uma porteira muda de lugar, as antigas saem da lista (voltam se ela
 * voltar), e somem de vez quando alguém completa a primeira volta no desenho novo.
 */
public final class Pista {
	public static final int MINIMO = 4, MAXIMO = 12, MELHORES = 5;
	/** O máximo de uma porteira à seguinte e o mínimo entre duas quaisquer, em blocos. */
	public static final int LONGE = 64, PERTO = 8;
	/** Quantos vizinhos cabem na lista de uma espécie, em quanto do tempo do dono eles fazem a volta, e o melhor que alguém consegue: quase em linha reta. */
	static final int VIZINHOS = 3;
	static final double MAIS_DEPRESSA = 0.97, SEM_ERRO = 1.02;

	/** Como a pista está. Em BURACO falta a porteira {@code a}; em LONGE a {@code a} e a {@code b} estão a {@code blocos} uma da outra. */
	public enum Estado { PRONTA, POUCAS, BURACO, LONGE }

	public record Conferida(Estado estado, int a, int b, int blocos) {
		public boolean pronta() {
			return estado == Estado.PRONTA;
		}
	}

	private record DaEspecie(String especie, List<Volta> voltas) {
		static final Codec<DaEspecie> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("especie").forGetter(DaEspecie::especie),
				Volta.CODEC.listOf().fieldOf("voltas").forGetter(DaEspecie::voltas)).apply(i, DaEspecie::new));
	}

	static final Codec<Pista> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.CODEC.fieldOf("id").forGetter(p -> p.id), Level.RESOURCE_KEY_CODEC.fieldOf("mundo").forGetter(p -> p.mundo),
			UUIDUtil.CODEC.optionalFieldOf("dono").forGetter(p -> Optional.ofNullable(p.dono)), Codec.STRING.optionalFieldOf("nome", "").forGetter(p -> p.nome),
			BlockPos.CODEC.optionalFieldOf("praca").forGetter(p -> Optional.ofNullable(p.praca)), Porteira.CODEC.listOf().fieldOf("porteiras").forGetter(Pista::porteiras),
			DaEspecie.CODEC.listOf().optionalFieldOf("marcas", List.of()).forGetter(p -> p.voltas.entrySet().stream().map(e -> new DaEspecie(e.getKey(), List.copyOf(e.getValue()))).toList()))
			.apply(i, Pista::new));

	final UUID id;
	final ResourceKey<Level> mundo;
	/** Quem a montou; null = é de uma vila, a do largo {@link #praca}. */
	final @Nullable UUID dono;
	final @Nullable BlockPos praca;
	/** O nome de quem a montou. */
	private String nome;
	private final TreeMap<Integer, Porteira> porteiras = new TreeMap<>();
	private final Map<String, List<Volta>> voltas = new HashMap<>();

	Pista(UUID id, ResourceKey<Level> mundo, @Nullable UUID dono, String nome, @Nullable BlockPos praca) {
		this.id = id;
		this.mundo = mundo;
		this.dono = dono;
		this.nome = nome;
		this.praca = praca;
	}

	private Pista(UUID id, ResourceKey<Level> mundo, Optional<UUID> dono, String nome, Optional<BlockPos> praca, List<Porteira> porteiras, List<DaEspecie> marcas) {
		this(id, mundo, dono.orElse(null), nome, praca.orElse(null));
		porteiras.forEach(p -> this.porteiras.put(p.numero(), p));
		marcas.forEach(m -> voltas.put(m.especie(), new ArrayList<>(m.voltas())));
	}

	String nome() {
		return nome;
	}

	void nome(String novo) {
		nome = novo;
	}

	boolean de(UUID quem) {
		return quem.equals(dono);
	}

	// ---------------------------------------------------------------- as porteiras

	/** Todas, na ordem. */
	public List<Porteira> porteiras() {
		return List.copyOf(porteiras.values());
	}

	@Nullable Porteira em(BlockPos onde) {
		return porteiras.values().stream().filter(p -> p.onde().equals(onde)).findFirst().orElse(null);
	}

	/** O número da próxima que alguém puser: o primeiro que falta. */
	int proximoNumero() {
		int n = 1;
		while (porteiras.containsKey(n))
			n++;
		return n;
	}

	static int blocos(Porteira a, Porteira b) {
		return blocos(a.onde(), b.onde());
	}

	static int blocos(BlockPos a, BlockPos b) {
		return (int) Math.ceil(Math.sqrt(a.distSqr(b)));
	}

	/** A vizinha que ficaria longe demais de uma porteira nova aqui, a que ficaria colada nela, ou null se ela pode entrar. */
	@Nullable Porteira impede(BlockPos onde) {
		final int n = proximoNumero();
		for (Porteira p : porteiras.values())
			if (blocos(p.onde(), onde) < PERTO || (p.numero() == n - 1 || p.numero() == n + 1) && blocos(p.onde(), onde) > LONGE)
				return p;
		return null;
	}

	boolean cheia() {
		return proximoNumero() > MAXIMO;
	}

	void por(Porteira p) {
		porteiras.put(p.numero(), p);
	}

	/** Tira a que está aqui. Devolve true se não sobrou nenhuma. */
	boolean tirar(BlockPos onde) {
		porteiras.values().removeIf(p -> p.onde().equals(onde));
		return porteiras.isEmpty();
	}

	/** Tapa os buracos: a fila anda, e ninguém troca de lugar. */
	void fecharFila() {
		final List<Porteira> fila = porteiras();
		porteiras.clear();
		for (Porteira p : fila)
			por(p.comNumero(porteiras.size() + 1));
	}

	Conferida conferir() {
		final List<Porteira> fila = porteiras();
		for (int i = 0; i < fila.size(); i++)
			if (fila.get(i).numero() != i + 1)
				return new Conferida(Estado.BURACO, i + 1, 0, 0);
		if (fila.size() < MINIMO)
			return new Conferida(Estado.POUCAS, MINIMO - fila.size(), 0, 0);
		for (int i = 0; i < fila.size(); i++) {
			final Porteira a = fila.get(i), b = fila.get((i + 1) % fila.size());
			if (blocos(a, b) > LONGE)
				return new Conferida(Estado.LONGE, a.numero(), b.numero(), blocos(a, b));
		}
		return new Conferida(Estado.PRONTA, 0, 0, 0);
	}

	/** O caminho mais curto que passa por todas, em blocos. */
	public static int comprimento(List<Porteira> fila) {
		double soma = 0;
		for (int i = 0; i < fila.size(); i++)
			soma += Math.sqrt(fila.get(i).onde().distSqr(fila.get((i + 1) % fila.size()).onde()));
		return (int) Math.round(soma);
	}

	/** De uma à outra, em blocos inteiros. */
	public static int comprimento(Porteira a, Porteira b) {
		return blocos(a, b);
	}

	/** Um número que muda quando uma porteira muda de lugar, de giro ou de vez. A cor não conta. */
	int desenho() {
		int h = 17;
		for (Porteira p : porteiras.values())
			h = 31 * h + Objects.hash(p.numero(), p.onde(), p.giro());
		return h;
	}

	// ---------------------------------------------------------------- as marcas

	/** As que valem no desenho de hoje, da mais rápida à mais lenta. */
	List<Volta> marcas(String especie) {
		final int d = desenho();
		return voltas.getOrDefault(especie, List.of()).stream().filter(v -> v.desenho() == d).sorted(Comparator.comparingInt(Volta::tempo)).toList();
	}

	/** De que espécies há marca no desenho de hoje. */
	List<String> especies() {
		return voltas.keySet().stream().filter(e -> !marcas(e).isEmpty()).sorted().toList();
	}

	@Nullable Volta marca(String especie, UUID quem) {
		return marcas(especie).stream().filter(v -> v.quem().equals(quem)).findFirst().orElse(null);
	}

	/** Quem mora por perto e já correu aqui: a marca dele se reconhece pelo nome. */
	private static UUID deVizinho(String nome) {
		return UUID.nameUUIDFromBytes(("vizinho:" + nome).getBytes(StandardCharsets.UTF_8));
	}

	/**
	 * Alguém das vilas corre nesta pista quando o dono dela está em primeiro com esta espécie: o mesmo caminho, um pouco mais depressa, para
	 * haver a quem vencer mesmo jogando só. O primeiro que vem corre sempre, até mais devagar; os outros, só se ainda dá para baixar o tempo.
	 *
	 * @param velocidade de quantos blocos por segundo a espécie é capaz
	 * @return a volta dele, para {@link #correu}; null = hoje ninguém vem
	 */
	@Nullable Volta vizinho(String especie, double velocidade, String nome, String galeto) {
		final List<Volta> l = marcas(especie);
		if (dono == null || l.isEmpty() || !de(l.getFirst().quem()))
			return null;
		final Volta dela = l.getFirst();
		final long vieram = l.stream().filter(v -> v.quem().equals(deVizinho(v.nome()))).count();
		final int minimo = (int) Math.ceil(comprimento(porteiras()) / velocidade * 20 * SEM_ERRO) * Volta.DO_PASSO;
		final int tempo = Math.max(minimo, (int) (dela.tempo() * MAIS_DEPRESSA) / Volta.DO_PASSO * Volta.DO_PASSO);
		if (vieram >= VIZINHOS || vieram > 0 && tempo >= dela.tempo() || l.stream().anyMatch(v -> v.nome().equals(nome)))
			return null;
		final double k = tempo / (double) dela.tempo();
		return new Volta(deVizinho(nome), nome, galeto, tempo, dela.passagens().stream().map(t -> (int) Math.round(t * k)).toList(), desenho(), new Rastro(dela.rastro()).noRitmo(k));
	}

	/**
	 * Alguém completou a volta. Fica a melhor de cada pessoa, e das pessoas as cinco mais rápidas; quem empata não passa na frente. As marcas
	 * de desenhos antigos, de todas as espécies, saem aqui.
	 *
	 * @return em que lugar ela ficou, de 1 a 5; 0 = não entrou
	 */
	int correu(String especie, Volta nova) {
		final int d = desenho();
		voltas.values().forEach(l -> l.removeIf(v -> v.desenho() != d));
		voltas.values().removeIf(List::isEmpty);
		final List<Volta> l = voltas.computeIfAbsent(especie, e -> new ArrayList<>());
		final Volta antes = l.stream().filter(v -> v.quem().equals(nova.quem())).findFirst().orElse(null);
		if (antes != null && antes.tempo() <= nova.tempo())
			return 0;
		l.remove(antes);
		int lugar = 0;
		while (lugar < l.size() && l.get(lugar).tempo() <= nova.tempo())
			lugar++;
		l.add(lugar, nova);
		while (l.size() > MELHORES)
			l.removeLast();
		return lugar < MELHORES ? lugar + 1 : 0;
	}
}
