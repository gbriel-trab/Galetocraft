package br.galetocraft.rinha;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;

/**
 * Mote: a regra da noite numa revanche (ideia 22), igual para os dois lados. Os dois primeiros dizem quem pode entrar e são
 * conferidos ao escolher os galetos ({@link #barra}); os outros mudam a luta e moram no motor ({@link Rinha#mote}).
 */
public enum Mote {
	/** Só luta galeto da raridade Caipira. */
	CAIPIRA,
	/** Só luta galeto de um elemento (o do Mestre). */
	ELEMENTO,
	/** Dois galetos de cada lado. */
	DUPLA,
	/** Ninguém troca: só entra outro quando um cai. */
	SEM_TROCA,
	/** Golpe de suporte não vale. */
	SEM_SUPORTE,
	/** As duas Torcidas começam pela metade. */
	TORCIDA,
	/** Chuva até o fim, e nenhum outro clima pega. */
	CHUVA,
	/** O mesmo golpe não sai duas vezes seguidas. */
	SEM_REPETIR,
	/** Todo galeto entra com metade do fôlego. */
	MEIO_FOLEGO,
	/** Quem tem menos Agilidade age primeiro. */
	DEVAGAR;

	/** Os números do arquivo de dados ({@code galetocraft_dados/cadeira.json}). */
	public record Numeros(int chegaAs, int vaiEmboraAs, int donoAMenosDe, float volumeDoBerrante, int torcidaComecaEm, int folegoAoEntrar) {}

	private static Numeros numeros;

	public static Numeros numeros() {
		if (numeros == null)
			try (InputStream in = Mote.class.getResourceAsStream("/galetocraft_dados/cadeira.json")) {
				final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				numeros = new Numeros(o.get("chega_as").getAsInt(), o.get("vai_embora_as").getAsInt(), o.get("dono_a_menos_de").getAsInt(),
						o.get("volume_do_berrante").getAsFloat(), o.get("torcida_comeca_em").getAsInt(), o.get("folego_ao_entrar").getAsInt());
			} catch (Exception e) {
				throw new IllegalStateException("Erro lendo cadeira.json", e);
			}
		return numeros;
	}

	public String id() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	/** O mote diz quem pode entrar (e não como se luta)? */
	public boolean deEntrada() {
		return this == CAIPIRA || this == ELEMENTO;
	}

	/** Esta espécie fica de fora? O elemento só importa no mote do elemento. */
	public boolean barra(Especie especie, Elemento elemento) {
		return this == CAIPIRA && !"Comum".equals(especie.raridade()) || this == ELEMENTO && !especie.elementos().contains(elemento);
	}

	/** Quantos galetos cada lado leva, no máximo. */
	public static int quantos(Mote mote) {
		return mote == DUPLA ? 2 : GerenciadorRinhas.TAMANHO_EQUIPE_RINHA;
	}

	// ---- os textos

	public String nome(Lingua l, Elemento elemento) {
		return Textos.em(l, "mote." + id() + ".nome", elemento == null ? "" : elemento.nome(l));
	}

	/** Uma das duas linhas do verso (1 ou 2). */
	public String verso(Lingua l, int linha) {
		return Textos.em(l, "mote." + id() + ".verso." + linha);
	}

	/** A linha que explica a regra. */
	public String regra(Lingua l, Elemento elemento) {
		return Textos.em(l, "mote." + id() + ".regra",
				this == TORCIDA ? numeros().torcidaComecaEm() : this == MEIO_FOLEGO ? numeros().folegoAoEntrar() : elemento == null ? "" : elemento.nome(l));
	}

	/** O fôlego com que um galeto entra em campo sob este mote (null = sem mote). */
	static int folego(Mote mote) {
		return mote == MEIO_FOLEGO ? numeros().folegoAoEntrar() : Regras.ENERGIA_MAX;
	}

	/** Com quanto a Torcida de um lado começa. */
	static int torcida(Mote mote, int semMote) {
		return mote == TORCIDA ? numeros().torcidaComecaEm() : semMote;
	}
}
