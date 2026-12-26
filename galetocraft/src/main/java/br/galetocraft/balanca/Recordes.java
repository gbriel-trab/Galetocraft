package br.galetocraft.balanca;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.StreamSupport;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Peso;
import br.galetocraft.mundo.Dia;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.Povos;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

/**
 * O livro da balança, um só para o mundo inteiro: de cada espécie, o mais pesado e o mais levinho que alguém já trouxe. Gente das vilas
 * também pesa os seus, então cada espécie começa com duas marcas, fáceis de bater no começo; só a Lenda começa em branco. Aqui recorde é
 * conversa de largo: não dá prêmio, nem interrompe quem está longe.
 */
public final class Recordes extends SavedData {
	/** Quanto as marcas do começo se afastam do peso da espécie: de um tanto até outro, para cima ou para baixo. */
	private static final double PERTO = 0.09, LONGE = 0.15;

	/**
	 * @param peso   em cem gramas, como em {@link Peso}
	 * @param galeto o nome dele
	 * @param dono   o nome de quem trouxe
	 * @param quem   a pessoa que trouxe (vazio = alguém de uma vila)
	 * @param qual   o galeto
	 */
	public record Marca(int peso, String galeto, String dono, Optional<UUID> quem, Optional<UUID> qual) {
		static final Codec<Marca> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("peso").forGetter(Marca::peso), Codec.STRING.fieldOf("galeto").forGetter(Marca::galeto),
				Codec.STRING.fieldOf("dono").forGetter(Marca::dono), UUIDUtil.CODEC.optionalFieldOf("quem").forGetter(Marca::quem), UUIDUtil.CODEC.optionalFieldOf("qual").forGetter(Marca::qual))
				.apply(i, Marca::new));
		static final StreamCodec<ByteBuf, Marca> REDE = StreamCodec.composite(ByteBufCodecs.VAR_INT, Marca::peso, ByteBufCodecs.STRING_UTF8, Marca::galeto, ByteBufCodecs.STRING_UTF8, Marca::dono,
				ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), Marca::quem, ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), Marca::qual, Marca::new);

		public boolean de(UUID pessoa) {
			return quem.isPresent() && quem.get().equals(pessoa);
		}
	}

	/** As duas marcas de uma espécie. Vazia = ninguém trouxe nenhum ainda. */
	public record Linha(String especie, Optional<Marca> maior, Optional<Marca> menor) {
		static final Codec<Linha> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("especie").forGetter(Linha::especie),
				Marca.CODEC.optionalFieldOf("maior").forGetter(Linha::maior), Marca.CODEC.optionalFieldOf("menor").forGetter(Linha::menor)).apply(i, Linha::new));
		static final StreamCodec<ByteBuf, Linha> REDE = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Linha::especie, ByteBufCodecs.optional(Marca.REDE), Linha::maior,
				ByteBufCodecs.optional(Marca.REDE), Linha::menor, Linha::new);
	}

	/** O último recorde que uma pessoa bateu neste mundo, para o povo comentar. */
	public record Novidade(String especie, boolean maior, Marca marca, long dia) {
		static final Codec<Novidade> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("especie").forGetter(Novidade::especie), Codec.BOOL.fieldOf("maior").forGetter(Novidade::maior),
				Marca.CODEC.fieldOf("marca").forGetter(Novidade::marca), Codec.LONG.fieldOf("dia").forGetter(Novidade::dia)).apply(i, Novidade::new));
	}

	/** O que um galeto bateu ao subir na balança. */
	record Bateu(boolean maior, boolean menor) {
		boolean algum() {
			return maior || menor;
		}
	}

	private static final Codec<Recordes> CODEC = RecordCodecBuilder.create(i -> i.group(Linha.CODEC.listOf().optionalFieldOf("linhas", List.of()).forGetter(r -> List.copyOf(r.linhas.values())),
			Novidade.CODEC.optionalFieldOf("novidade").forGetter(r -> Optional.ofNullable(r.novidade))).apply(i, Recordes::new));
	private static final SavedDataType<Recordes> TIPO = new SavedDataType<>("galetocraft_balanca", Recordes::new, CODEC, null);

	/** Só as espécies em que uma pessoa já mexeu; o resto é o do começo. */
	private final Map<String, Linha> linhas = new HashMap<>();
	private @Nullable Novidade novidade;

	private Recordes() {}

	private Recordes(List<Linha> lidas, Optional<Novidade> novidade) {
		lidas.forEach(l -> linhas.put(l.especie(), l));
		this.novidade = novidade.orElse(null);
	}

	static Recordes de(ServerLevel mundo) {
		return mundo.getServer().overworld().getDataStorage().computeIfAbsent(TIPO);
	}

	/** O livro inteiro, na ordem da Galeria. */
	List<Linha> todas(long semente) {
		return StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false).map(e -> linha(e, semente)).toList();
	}

	Linha linha(Especie e, long semente) {
		return linhas.containsKey(e.id()) ? linhas.get(e.id()) : comeco(e, semente, Povos.todos());
	}

	/** As marcas de antes de alguém trazer o primeiro: as mesmas em todo o mundo, e de gente de vários povos. */
	static Linha comeco(Especie e, long semente, List<PovoDoMundo> povos) {
		return Regras.lendario(e.raridade()) || povos.isEmpty() ? new Linha(e.id(), Optional.empty(), Optional.empty())
				: new Linha(e.id(), Optional.of(deVila(e, semente, povos, true)), Optional.of(deVila(e, semente, povos, false)));
	}

	private static Marca deVila(Especie e, long semente, List<PovoDoMundo> povos, boolean maior) {
		final RandomSource sorte = RandomSource.create(HashCommon.murmurHash3(semente * 31 + e.numero() * 2L + (maior ? 1 : 0)));
		final PovoDoMundo povo = povos.get(sorte.nextInt(povos.size()));
		final List<String> nomes = sorte.nextBoolean() ? povo.mulheres() : povo.homens();
		final double longe = PERTO + sorte.nextDouble() * (LONGE - PERTO);
		return new Marca((int) Math.round(e.pesoKg() * 10 * (maior ? 1 + longe : 1 - longe)), e.nome(), nomes.get(sorte.nextInt(nomes.size())), Optional.empty(), Optional.empty());
	}

	/** Ele pesou tanto: o que bateu fica no livro. Empate não troca o nome de ninguém; o dono do recorde que volta com outro nome o atualiza. */
	Bateu trouxe(ServerPlayer p, Guardado g) {
		final ServerLevel mundo = p.level();
		final Marca nova = new Marca(Peso.de(g.especie(), g.individuo()), Apelidos.nome(Textos.Lingua.de(p), g), p.getName().getString(), Optional.of(p.getUUID()), Optional.of(g.id()));
		return trouxe(DadosGaletocraft.get().especie(g.especie()), nova, mundo.getSeed(), Dia.hoje(mundo));
	}

	Bateu trouxe(Especie e, Marca nova, long semente, long dia) {
		final Linha antes = linha(e, semente);
		final boolean maior = antes.maior().isEmpty() || nova.peso() > antes.maior().get().peso(), menor = antes.menor().isEmpty() || nova.peso() < antes.menor().get().peso();
		final Linha depois = new Linha(e.id(), maior || oMesmo(antes.maior(), nova) ? Optional.of(nova) : antes.maior(), menor || oMesmo(antes.menor(), nova) ? Optional.of(nova) : antes.menor());
		if (!depois.equals(antes)) {
			linhas.put(e.id(), depois);
			setDirty();
		}
		if (maior || menor)
			novidade = new Novidade(e.id(), maior, nova, dia);
		return new Bateu(maior, menor);
	}

	private static boolean oMesmo(Optional<Marca> m, Marca nova) {
		return m.isPresent() && m.get().qual().equals(nova.qual()) && m.get().quem().equals(nova.quem());
	}

	/** O último recorde de uma pessoa, se foi há no máximo estes dias. */
	public static @Nullable Novidade novidade(ServerLevel mundo, int dias) {
		final Novidade n = de(mundo).novidade;
		return n != null && Dia.hoje(mundo) - n.dia() <= dias ? n : null;
	}

	static List<Marca> dasPessoas(List<Linha> linhas) {
		final List<Marca> l = new ArrayList<>();
		linhas.forEach(x -> {
			x.maior().ifPresent(l::add);
			x.menor().ifPresent(l::add);
		});
		l.removeIf(m -> m.quem().isEmpty());
		return l;
	}

	void esquecer() {
		linhas.clear();
		novidade = null;
		setDirty();
	}
}
