package br.galetocraft.vila;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

/**
 * As vilas que alguém já viu neste mundo e as bancas de cada uma, para o mapa mostrar o que está longe. Gravado com o mundo; se
 * faltar, refaz-se sozinho na próxima visita.
 */
final class LivroDeVilas extends SavedData {
	/** Uma vila: a praça, o estilo, o tamanho e o ofício de cada banca, pelo lugar dela. */
	record Pagina(BlockPos praca, String estilo, String tamanho, Map<BlockPos, Oficio> bancas) {
		private record Banca(BlockPos onde, String oficio) {
			static final Codec<Banca> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("onde").forGetter(Banca::onde),
					Codec.STRING.fieldOf("oficio").forGetter(Banca::oficio)).apply(i, Banca::new));
		}

		static final Codec<Pagina> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("praca").forGetter(Pagina::praca),
				Codec.STRING.fieldOf("estilo").forGetter(Pagina::estilo), Codec.STRING.fieldOf("tamanho").forGetter(Pagina::tamanho),
				Banca.CODEC.listOf().optionalFieldOf("bancas", List.of()).forGetter(p -> p.bancas.entrySet().stream().map(e -> new Banca(e.getKey(), e.getValue().id())).toList()))
				.apply(i, (praca, estilo, tamanho, bancas) -> {
					final Map<BlockPos, Oficio> m = new HashMap<>();
					bancas.forEach(b -> m.put(b.onde(), Oficio.de(b.oficio())));
					return new Pagina(praca, estilo, tamanho, m);
				}));
	}

	private static final SavedDataType<LivroDeVilas> TIPO = new SavedDataType<>("galetocraft_vilas", LivroDeVilas::new,
			Pagina.CODEC.listOf().fieldOf("vilas").codec().xmap(LivroDeVilas::new, l -> List.copyOf(l.paginas.values())), null);

	private final Map<BlockPos, Pagina> paginas = new HashMap<>();

	private LivroDeVilas() {}

	private LivroDeVilas(List<Pagina> lidas) {
		lidas.forEach(p -> paginas.put(p.praca(), p));
	}

	static LivroDeVilas de(ServerLevel mundo) {
		return mundo.getDataStorage().computeIfAbsent(TIPO);
	}

	@Nullable Pagina pagina(BlockPos praca) {
		return paginas.get(praca);
	}

	/** Esta vila passa a ter página. */
	Pagina abrir(Vila v) {
		return paginas.computeIfAbsent(v.praca(), k -> {
			setDirty();
			return new Pagina(v.praca(), v.estilo(), v.tamanho(), new HashMap<>());
		});
	}

	void anotar(Vila v, BlockPos banca, Oficio oficio) {
		if (abrir(v).bancas().put(banca.immutable(), oficio) != oficio)
			setDirty();
	}

	void tirar(BlockPos praca, BlockPos banca) {
		if (paginas.containsKey(praca) && paginas.get(praca).bancas().remove(banca) != null)
			setDirty();
	}
}
