package br.galetocraft.captura;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Atributo;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import org.jspecify.annotations.Nullable;

/**
 * De quem este galeto é filho: os pais, os avós, o padrinho, a quem ele puxou, de onde veio o ovo dele e de que família ele é.
 * Quem veio do mato não tem nada disso ({@link #DO_MATO}), a não ser que ganhe a família de um filho.
 *
 * @param arvore   {@link Assinatura}s: a mãe, o pai, os pais da mãe (ela e ele) e os pais do pai; "" = veio do mato
 * @param pais     a identidade da mãe e a do pai, enquanto se souber quem são
 * @param padrinho quem ensinou o primeiro golpe sem ser pai nem mãe, ou ""
 * @param puxou    o que a pessoa escolheu antes de o ovo abrir: um atributo e, se houve anilha, mais um
 * @param gemeo    quem saiu do mesmo ovo
 * @param origem   de onde veio o ovo: {@code "achado|bioma"} (um ninho do mato), {@code "mestre|nome da casa"}, ou "" (do ninho dela)
 * @param presente quem deu o ovo de presente, ou ""
 */
public record Linhagem(List<String> arvore, List<UUID> pais, String padrinho, List<Puxou> puxou, Optional<Gemeo> gemeo, String origem, String presente, Familia familia) {
	/** Um atributo que veio certo ({@link Atributo#ordinal}), e se foi da mãe ou do pai. */
	public record Puxou(int atributo, boolean daMae) {
		public static final Codec<Puxou> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.intRange(0, Atributo.values().length - 1).fieldOf("atributo").forGetter(Puxou::atributo),
				Codec.BOOL.optionalFieldOf("da_mae", false).forGetter(Puxou::daMae))
				.apply(i, Puxou::new));

		public Atributo qual() {
			return Atributo.values()[atributo];
		}
	}

	/** Quem saiu do mesmo ovo, e como se chamava ao nascer ({@link Assinatura}). */
	public record Gemeo(UUID id, String quem) {
		static final Codec<Gemeo> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.CODEC.fieldOf("id").forGetter(Gemeo::id),
				Codec.STRING.fieldOf("quem").forGetter(Gemeo::quem))
				.apply(i, Gemeo::new));
	}

	public static final Linhagem DO_MATO = new Linhagem(List.of(), List.of(), "", List.of(), Optional.empty(), "", "", Familia.NENHUMA);
	public static final String ACHADO = "achado", DO_MESTRE = "mestre";
	private static final int PARENTES = 6;

	public static final Codec<Linhagem> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.listOf().optionalFieldOf("arvore", List.of()).forGetter(Linhagem::arvore),
			UUIDUtil.CODEC.listOf().optionalFieldOf("pais", List.of()).forGetter(Linhagem::pais),
			Codec.STRING.optionalFieldOf("padrinho", "").forGetter(Linhagem::padrinho),
			Puxou.CODEC.listOf().optionalFieldOf("puxou_a", List.of()).forGetter(Linhagem::puxou),
			// como se guardava até a 0.8: um só, solto. Lê-se para sempre, e não se escreve mais
			Codec.INT.optionalFieldOf("puxou", -1).forGetter(l -> -1),
			Codec.BOOL.optionalFieldOf("da_mae", false).forGetter(l -> false),
			Gemeo.CODEC.optionalFieldOf("gemeo").forGetter(Linhagem::gemeo),
			Codec.STRING.optionalFieldOf("origem", "").forGetter(Linhagem::origem),
			Codec.STRING.optionalFieldOf("presente", "").forGetter(Linhagem::presente),
			Familia.CODEC.optionalFieldOf("familia", Familia.NENHUMA).forGetter(Linhagem::familia))
			.apply(i, (arvore, pais, padrinho, puxou, um, daMae, gemeo, origem, presente, familia) -> new Linhagem(arvore, pais, padrinho,
					puxou.isEmpty() && um >= 0 && um < Atributo.values().length ? List.of(new Puxou(um, daMae)) : puxou, gemeo, origem, presente, familia)));

	/** A árvore de quem nasce destes dois. */
	public static List<String> arvore(Guardado mae, Guardado pai) {
		return List.of(Assinatura.de(mae), Assinatura.de(pai), mae.linhagem().mae(), mae.linhagem().pai(), pai.linhagem().mae(), pai.linhagem().pai());
	}

	/** Saiu de um ovo, e não do mato. */
	public boolean doNinho() {
		return !mae().isEmpty() || !origem.isEmpty();
	}

	/** Conhece pelo menos um dos avós: já é a terceira geração. */
	public boolean temAvos() {
		return !mae().isEmpty() && arvore.stream().skip(2).anyMatch(a -> !a.isEmpty());
	}

	/** Quantas gerações se conhecem: 1 = só ele, 2 = os pais também, 3 = algum dos avós. */
	public int geracoes() {
		return temAvos() ? 3 : mae().isEmpty() ? 1 : 2;
	}

	/** Um lugar da árvore, na ordem de {@link #arvore}; "" se ninguém está anotado ali. */
	public String parente(int i) {
		return i < Math.min(PARENTES, arvore.size()) ? arvore.get(i) : "";
	}

	public String mae() {
		return parente(0);
	}

	public String pai() {
		return parente(1);
	}

	/** De que lugar ou de quem veio o ovo, se a origem dele é deste tipo ({@link #ACHADO} ou {@link #DO_MESTRE}); null se não é. */
	public static @Nullable String veioDe(String origem, String tipo) {
		return origem.startsWith(tipo + "|") ? origem.substring(tipo.length() + 1) : null;
	}

	public Linhagem comFamilia(Familia nova) {
		return new Linhagem(arvore, pais, padrinho, puxou, gemeo, origem, presente, nova);
	}

	public Linhagem comGemeo(UUID id, String quem) {
		return new Linhagem(arvore, pais, padrinho, puxou, Optional.of(new Gemeo(id, quem)), origem, presente, familia);
	}
}
