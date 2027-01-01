package br.galetocraft.mestre;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.texto.Textos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.network.Filterable;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

/**
 * O cordel de quem venceu a Noite dos Mestres: um livro escrito do próprio Minecraft, com capa nossa, que conta aquela noite em
 * sextilhas. Os versos moram nos idiomas ({@code ferramentas/idiomas/noite.json}) e o livro guarda só quais são: cada um lê na
 * sua língua.
 */
public final class NoiteCordel {
	/** Há duas aberturas, dois começos de roda e dois finais, para o segundo cordel não ser igual ao primeiro. */
	static final int VERSOES = 2;
	/** Uma página do livro: quantas linhas mostra e quantas letras cabem numa, por baixo. */
	private static final int LINHAS = 14, LETRAS = 17;
	private static final int VERMELHO = 0x9E2A22, OURO = 0xB07A1E, SEPIA = 0x6B4A2A;

	/** Uma luta vencida: contra quem, com que galetos e quem estava em campo no fim (nulo = não se sabe). */
	public record Luta(String mestre, List<EquipeTreinador.Guardado> galetos, UUID decisivo) {
		/** O galeto da estrofe. */
		EquipeTreinador.Guardado heroi() {
			return galetos.stream().filter(g -> g.id().equals(decisivo)).findFirst().orElse(galetos.isEmpty() ? null : galetos.get(galetos.size() - 1));
		}
	}

	private NoiteCordel() {}

	public static ItemStack fazer(Textos.Lingua lingua, String jogador, long dia, List<Luta> lutas, RandomSource rnd) {
		final ItemStack livro = new ItemStack(Items.WRITTEN_BOOK);
		livro.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(titulo(lingua, jogador)), Textos.em(lingua, "noite.cordel.autor"), 0,
				paginas(jogador, dia, lutas, rnd).stream().map(Filterable::passThrough).toList(), true));
		livro.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false); // o brilho roxo do livro escrito apagaria a capa
		livro.set(DataComponents.ITEM_MODEL, GaletocraftMod.id("cordel"));
		return livro;
	}

	/** O título de um livro tem no máximo 32 letras. */
	static String titulo(Textos.Lingua lingua, String jogador) {
		final String t = Textos.em(lingua, "noite.cordel.titulo", jogador);
		return t.substring(0, Math.min(t.length(), WrittenBookContent.TITLE_MAX_LENGTH));
	}

	/**
	 * Oito páginas: a capa, a abertura, a roda, as três lutas, o rol de quem lutou (nove com nome de guerra tomam duas) e o final. A luta
	 * cuja estrofe o dono ainda não leu fica só na capa e no rol.
	 */
	static List<Component> paginas(String jogador, long dia, List<Luta> lutas, RandomSource rnd) {
		final List<Component> l = new ArrayList<>();
		l.add(capa(jogador, dia, lutas));
		l.add(estrofe(Textos.t("noite.cordel.dia", dia), Textos.t("noite.cordel." + versao("abertura", rnd))));
		l.add(estrofe(Textos.t("noite.cordel.os_mestres"), Textos.t("noite.cordel." + versao("meio", rnd))));
		final Map<UUID, EquipeTreinador.Guardado> todos = new LinkedHashMap<>();
		for (Luta x : lutas) {
			if (NoiteRegras.get().vale("luta." + x.mestre()))
				l.add(estrofe(Mestres.nome(x.mestre()), Textos.t("noite.cordel.luta." + x.mestre(), verso(jogador, x.heroi()))));
			x.galetos().forEach(g -> todos.putIfAbsent(g.id(), g));
		}
		MutableComponent rol = null;
		int linhas = LINHAS;
		for (EquipeTreinador.Guardado g : todos.values()) {
			// com nome de guerra, quase todos tomam duas linhas: o que não cabe na página passa para outra
			final int ocupa = Math.max(Apelidos.nome(Textos.Lingua.PT, g).length(), Apelidos.nome(Textos.Lingua.EN, g).length()) + 2 > LETRAS ? 2 : 1;
			if (linhas + ocupa > LINHAS) {
				l.add(rol = Component.empty().append(Textos.t("noite.cordel.rol").withColor(VERMELHO)).append("\n"));
				linhas = 3;
			}
			rol.append(Component.literal("\n★ ").withColor(OURO)).append(Apelidos.nome(g));
			linhas += ocupa;
		}
		l.add(estrofe(Textos.t("noite.cordel.fim"), Textos.t("noite.cordel." + versao("fim", rnd), jogador)));
		return l;
	}

	/** Como o galeto é chamado no verso: só pelo nome de guerra, se tiver, que o nome completo está no rol. */
	private static Component verso(String jogador, EquipeTreinador.Guardado g) {
		return g == null ? Component.literal(jogador) : g.memoria().guerra().isEmpty() ? Apelidos.nome(g) : Apelidos.apelido(g.individuo(), g.memoria().apelido());
	}

	private static String versao(String parte, RandomSource rnd) {
		final List<String> l = IntStream.rangeClosed(1, VERSOES).mapToObj(i -> parte + "." + i).filter(NoiteRegras.get()::vale).toList();
		return l.get(rnd.nextInt(l.size()));
	}

	private static Component estrofe(MutableComponent titulo, Component versos) {
		return Component.empty().append(titulo.withColor(VERMELHO).withStyle(s -> s.withBold(true))).append("\n\n").append(versos)
				.append(Component.literal("\n\n★ ★ ★").withColor(OURO));
	}

	private static Component capa(String jogador, long dia, List<Luta> lutas) {
		final MutableComponent p = Component.empty().append(Component.literal("★ ".repeat(Plumas.MESTRES.size()).strip() + "\n\n").withColor(OURO))
				.append(Textos.t("noite.cordel.capa").withColor(VERMELHO).withStyle(s -> s.withBold(true)))
				.append("\n\n").append(Textos.t("noite.cordel.de", jogador));
		for (Luta x : lutas)
			p.append("\n").append(Textos.t("noite.cordel.venceu", Mestres.nome(x.mestre())).withColor(SEPIA));
		return p.append("\n\n").append(Textos.t("noite.cordel.dia", dia).withColor(SEPIA));
	}
}
