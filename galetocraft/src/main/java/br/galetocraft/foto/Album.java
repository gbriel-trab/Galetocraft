package br.galetocraft.foto;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

/**
 * O álbum de uma pessoa: um retrato de cada espécie, as doze cenas e as últimas fotos que ela tirou. Não há nota, e nada se perde: a primeira
 * foto de cada lugar se cola sozinha, e quem quiser outra troca por uma das últimas.
 *
 * @param rolo    as últimas {@link #ROLO} fotos, a mais nova primeiro
 * @param moldura a que enfeita todas as fotos (só vale se é dela: {@link #ganhou})
 * @param ganhas  as molduras das páginas que já ficaram cheias. Galeto novo entra no meio do Galetário e empurra os outros de página: por isso
 *                ficam anotadas, e ninguém perde a que já ganhou
 */
public record Album(Map<String, Foto> retratos, Map<Cena, Foto> cenas, List<Foto> rolo, Moldura moldura, Set<Moldura> ganhas) {
	/** Quantas fotos cada página tem, e quantas ficam no rolo. */
	public static final int RETRATOS_POR_PAGINA = 12, CENAS_POR_PAGINA = 6, ROLO = 8;
	/** Quantas espécies havia até a 0.23, quando as molduras ainda não ficavam anotadas. */
	private static final int ERAM = 41;
	public static final Album VAZIO = new Album(Map.of(), Map.of(), List.of(), Moldura.PAPEL, Set.of());

	/**
	 * A moldura do álbum: a primeira é de quem começa; cada página cheia dá uma das outras. As novas entram no fim da lista: cada uma sabe a
	 * página dela.
	 */
	public enum Moldura implements net.minecraft.util.StringRepresentable {
		PAPEL(false, -1), PALHA(false, 0), BARRO(false, 1), MOSAICO(true, 0), LATAO(true, 1), LACA(false, 2), CASCA(false, 3), NOITE(false, 4);

		private final boolean deCenas;
		private final int qual;

		Moldura(boolean deCenas, int qual) {
			this.deCenas = deCenas;
			this.qual = qual;
		}

		/** A página do álbum que dá esta moldura (-1: nenhuma, é de todo mundo). */
		public int pagina() {
			return deCenas ? deRetratos() + qual : qual;
		}

		static final Codec<Moldura> CODEC = net.minecraft.util.StringRepresentable.fromEnum(Moldura::values);
		static final StreamCodec<ByteBuf, Moldura> REDE = ByteBufCodecs
				.idMapper(net.minecraft.util.ByIdMap.continuous(Moldura::ordinal, values(), net.minecraft.util.ByIdMap.OutOfBoundsStrategy.ZERO), Moldura::ordinal);

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}

		@Override
		public String getSerializedName() {
			return id();
		}
	}

	static final Codec<Album> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.unboundedMap(Codec.STRING, Foto.CODEC).optionalFieldOf("retratos", Map.of()).forGetter(Album::retratos),
			Codec.unboundedMap(Cena.CODEC, Foto.CODEC).optionalFieldOf("cenas", Map.of()).forGetter(Album::cenas), Foto.CODEC.listOf().optionalFieldOf("rolo", List.of()).forGetter(Album::rolo),
			Moldura.CODEC.optionalFieldOf("moldura", Moldura.PAPEL).forGetter(Album::moldura),
			Moldura.CODEC.listOf().optionalFieldOf("ganhas").forGetter(a -> Optional.of(a.ganhas.stream().sorted().toList()))).apply(i, Album::lido));
	static final StreamCodec<ByteBuf, Album> REDE = StreamCodec.composite(ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, Foto.REDE), Album::retratos,
			ByteBufCodecs.map(HashMap::new, Cena.REDE, Foto.REDE), Album::cenas, Foto.REDE.apply(ByteBufCodecs.list()), Album::rolo, Moldura.REDE, Album::moldura,
			ByteBufCodecs.collection(HashSet::new, Moldura.REDE), a -> new HashSet<>(a.ganhas), Album::new);
	static final AttachmentType<Album> TIPO = AttachmentRegistry.create(GaletocraftMod.id("album"), b -> b.persistent(CODEC).copyOnDeath().syncWith(REDE, AttachmentSyncPredicate.targetOnly()));

	public Album {
		retratos = Map.copyOf(retratos);
		cenas = Map.copyOf(cenas);
		rolo = List.copyOf(rolo);
		final Set<Moldura> g = EnumSet.noneOf(Moldura.class);
		g.addAll(ganhas);
		for (Moldura m : Moldura.values())
			if (m.pagina() < 0 || coladas(retratos, cenas, m.pagina()) == cabem(m.pagina()))
				g.add(m);
		ganhas = Collections.unmodifiableSet(g);
	}

	/** Do mundo salvo. Até a 0.23 as molduras não ficavam anotadas: valem as páginas como eram, doze em cada uma, pela ordem de criação. */
	private static Album lido(Map<String, Foto> retratos, Map<Cena, Foto> cenas, List<Foto> rolo, Moldura moldura, Optional<List<Moldura>> ganhas) {
		return new Album(retratos, cenas, rolo, moldura, ganhas.<Set<Moldura>>map(Set::copyOf).orElseGet(() -> Arrays.stream(Moldura.values())
				.filter(m -> !m.deCenas && m.qual >= 0 && m.qual <= (ERAM - 1) / RETRATOS_POR_PAGINA && StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false)
						.filter(e -> e.numero() <= ERAM && (e.numero() - 1) / RETRATOS_POR_PAGINA == m.qual).allMatch(e -> retratos.containsKey(e.id())))
				.collect(Collectors.toSet())));
	}

	static void registrar() {} // só para a classe ser lida antes de qualquer mundo abrir

	public static Album de(Player p) {
		return p.getAttachedOrElse(TIPO, VAZIO);
	}

	/** Este álbum com uma foto nova: ela entra no rolo e se cola sozinha onde ainda não havia nenhuma. */
	Album com(Foto f) {
		final Map<String, Foto> r = new HashMap<>(retratos);
		final Map<Cena, Foto> c = new HashMap<>(cenas);
		r.putIfAbsent(f.especie(), f.semCena());
		f.cena().ifPresent(q -> c.putIfAbsent(q, f));
		final List<Foto> l = new ArrayList<>(rolo);
		l.addFirst(f);
		return new Album(r, c, l.subList(0, Math.min(ROLO, l.size())), moldura, ganhas);
	}

	/** Este álbum com esta foto do rolo colada no lugar do retrato da espécie dela, ou da cena. Nada muda se ela não serve ali. */
	Album colando(int doRolo, boolean naCena) {
		if (doRolo < 0 || doRolo >= rolo.size() || naCena && rolo.get(doRolo).cena().isEmpty())
			return this;
		final Foto f = rolo.get(doRolo);
		final Map<String, Foto> r = new HashMap<>(retratos);
		final Map<Cena, Foto> c = new HashMap<>(cenas);
		if (naCena)
			c.put(f.cena().orElseThrow(), f);
		else
			r.put(f.especie(), f.semCena());
		return new Album(r, c, rolo, moldura, ganhas);
	}

	Album comMoldura(Moldura m) {
		return ganhou(m) ? new Album(retratos, cenas, rolo, m, ganhas) : this;
	}

	/** As páginas do álbum, na ordem: as de retratos e as duas de cenas. */
	public static int paginas() {
		return -Math.floorDiv(-DadosGaletocraft.get().totalEspecies(), RETRATOS_POR_PAGINA) - Math.floorDiv(-Cena.values().length, CENAS_POR_PAGINA);
	}

	/** Quantas páginas são de retratos. */
	public static int deRetratos() {
		return -Math.floorDiv(-DadosGaletocraft.get().totalEspecies(), RETRATOS_POR_PAGINA);
	}

	/** Quantas fotos já estão coladas nesta página, e quantas cabem. */
	public int coladas(int pagina) {
		return coladas(retratos, cenas, pagina);
	}

	private static int coladas(Map<String, Foto> retratos, Map<Cena, Foto> cenas, int pagina) {
		final int cenasDe = pagina - deRetratos();
		int n = 0;
		if (cenasDe >= 0) {
			for (Cena c : Cena.values())
				n += c.ordinal() / CENAS_POR_PAGINA == cenasDe && cenas.containsKey(c) ? 1 : 0;
			return n;
		}
		for (Especie e : DadosGaletocraft.get().especies())
			n += (e.lugar() - 1) / RETRATOS_POR_PAGINA == pagina && retratos.containsKey(e.id()) ? 1 : 0;
		return n;
	}

	/** A última página de retratos tem só as espécies que sobram. */
	public static int cabem(int pagina) {
		return pagina >= deRetratos() ? CENAS_POR_PAGINA : Math.min(RETRATOS_POR_PAGINA, DadosGaletocraft.get().totalEspecies() - pagina * RETRATOS_POR_PAGINA);
	}

	/** A pessoa já tem esta moldura? A de papel é de todo mundo; cada uma das outras é de uma página ({@link Moldura#pagina}). */
	public boolean ganhou(Moldura m) {
		return ganhas.contains(m);
	}
}
