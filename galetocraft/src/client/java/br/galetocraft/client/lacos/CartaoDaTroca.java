package br.galetocraft.client.lacos;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.tela.TelaBase;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.client.gui.Font;

/**
 * O cartão de um galeto na troca: retrato, nome inteiro, nível, elemento, Sangue, Têmpera, golpes e o primeiro dono. O mesmo
 * papel na tela e no ar. O cartão vazio é de quem ainda está escolhendo.
 */
public final class CartaoDaTroca {
	public static final int L = 122, A = 154;
	private static final int PENA = 12;
	private static final int PAPEL = 0xFFEBD9AE, PAPEL_ESCURO = 0xFFD9C08A, MADEIRA = 0xFF4A2A16, OURO = 0xFFE0A030, TINTA = 0xFF3A2214, SUAVE = 0xFF7A5A3A,
			VERMELHA = 0xFF8A1E1E;

	private CartaoDaTroca() {}

	public static void desenhar(Pincel p, Font f, int x, int y, Guardado g, boolean fechado) {
		p.quadro(x, y, L, A, fechado ? OURO : MADEIRA);
		p.quadro(x + 2, y + 2, L - 4, A - 4, PAPEL);
		if (g == null) {
			p.quadro(x + 5, y + 5, L - 10, A - 10, PAPEL_ESCURO);
			final String t = Textos.s("troca.escolhendo");
			p.texto(t, x + (L - f.width(t)) / 2, y + A / 2 - 4, SUAVE);
			return;
		}
		final Lingua l = Lingua.daTela();
		final Especie esp = DadosGaletocraft.get().especie(g.especie());
		// a peninha de quem solta penas douradas ao andar vai no fim do nome: o outro precisa ver o que recebe
		final boolean pena = g.individuo().penaDourada();
		final int cabe = L - 12 - (pena ? PENA + 2 : 0);
		final List<String> nome = linhas(f, Apelidos.nome(l, g), cabe);
		for (int i = 0; i < Math.min(2, nome.size()); i++) {
			final String linha = i == 1 && nome.size() > 2 ? caber(f, nome.get(1) + " " + nome.get(2), cabe) : nome.get(i);
			final int ny = y + (nome.size() == 1 ? 10 : 6) + i * 9;
			p.texto(linha, x + 6, ny, TINTA);
			if (pena && i == Math.min(2, nome.size()) - 1)
				p.figura(GaletocraftMod.id("textures/gui/sprites/bando/pena_dourada.png"), x + 8 + f.width(linha), ny - 2, PENA, PENA);
		}
		p.quadro(x + 5, y + 26, 40, 40, MADEIRA);
		p.quadro(x + 6, y + 27, 38, 38, 0xFF3F7A45);
		p.figura(TelaBase.figuraId(g.especie()), x + 6, y + 27, 38, 38);
		int sangue = 0, tempera = 0;
		for (Atributo a : Atributo.values()) {
			sangue += g.individuo().sangue(a);
			tempera += g.individuo().tempera(a);
		}
		p.texto(g.individuo().sexo().simbolo + " " + Textos.s("bando.nivel", g.individuo().nivel()), x + 49, y + 29, VERMELHA);
		p.texto(caber(f, Textos.s("troca.sangue", sangue), L - 53), x + 49, y + 42, SUAVE);
		p.texto(caber(f, Textos.s("troca.tempera", tempera), L - 53), x + 49, y + 53, SUAVE);

		int ex = x + 6;
		if (esp != null) {
			// dois nomes compridos não cabem lado a lado: aí ficam só os desenhos
			final boolean nomes = esp.elementos().stream().mapToInt(e -> 13 + f.width(e.nome(l)) + 5).sum() - 5 <= L - 10;
			for (Elemento e : esp.elementos()) {
				ex += icone(p, e, ex, y + 69) ? 13 : 0;
				if (nomes || icone(e) == null) {
					p.texto(e.nome(l), ex, y + 71, TINTA);
					ex += f.width(e.nome(l)) + 5;
				}
			}
		}
		p.quadro(x + 6, y + 82, L - 12, 1, SUAVE);
		int ly = y + 86;
		if (esp != null)
			for (var golpe : Aprendizado.get().equipados(esp.numero(), g.individuo())) {
				if (ly > y + 86 + 4 * 11)
					break;
				final Aprendizado.Item i = Aprendizado.get().item(golpe.id());
				icone(p, golpe.elemento(), x + 6, ly - 2);
				p.texto(caber(f, i == null ? golpe.nome() : i.nome(l), L - 26), x + 20, ly, TINTA);
				ly += 11;
			}
		if (!g.memoria().primeiroDono().isEmpty())
			p.texto(caber(f, Textos.s("troca.primeiro_dono", g.memoria().primeiroDono()), L - 12), x + 6, y + A - 13, SUAVE);
	}

	private static List<String> linhas(Font f, String texto, int largura) {
		final List<String> l = new ArrayList<>();
		for (net.minecraft.network.chat.FormattedText t : f.getSplitter().splitLines(texto, largura, net.minecraft.network.chat.Style.EMPTY))
			l.add(t.getString());
		return l;
	}

	private static String caber(Font f, String s, int largura) {
		if (f.width(s) <= largura)
			return s;
		return f.plainSubstrByWidth(s, largura - f.width("…")).trim() + "…";
	}

	/** O ícone do elemento numa plaquinha escura: o do Ar é quase branco e sumiria no papel. Devolve false se ele não tem ícone. */
	private static boolean icone(Pincel p, Elemento e, int x, int y) {
		final String nome = icone(e);
		if (nome == null)
			return false;
		p.quadro(x, y, 11, 11, MADEIRA);
		p.figura(GaletocraftMod.id("textures/gui/sprites/galetario/" + nome + ".png"), x + 1, y + 1, 9, 9);
		return true;
	}

	private static String icone(Elemento e) {
		return e == null ? null : switch (e) {
			case FOGO -> "fogo";
			case AGUA -> "agua";
			case PLANTA -> "planta";
			case TERRA -> "terra";
			case AR -> "ar";
			case ELETRICO -> "eletrico";
			case GELO -> "gelo";
			case ESCURIDAO -> "escuridao";
			default -> null;
		};
	}
}
