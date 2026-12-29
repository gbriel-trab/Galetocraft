package br.galetocraft.meta;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoFichas;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.galo.Peso;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha.Fato;
import br.galetocraft.rinha.EventosRinha.Fim;
import br.galetocraft.rinha.EventosRinha.Resultado;
import br.galetocraft.spawn.NiveisDoMato;
import br.galetocraft.texto.Textos;
import net.minecraft.network.chat.Component;

/**
 * As metas que podem sair na {@link Cartela}. O desenho é {@code cartela/<id>} (ferramentas/gerar_cartela.py) e a frase,
 * {@code cartela.meta.<id>}. O id vai salvo no jogador: não se troca.
 * <p>
 * O que conta: Rinha que dá XP (a escada, que não dá, conta só na meta dela). "Vença" é vencer, e capturar não é. As outras
 * coisas feitas na luta contam também para quem perdeu ou capturou. Quem foge ou larga a Rinha no meio não leva nada.
 */
public enum MetaDaCartela {
	// ---- vença um galeto deste elemento
	FOGO(Tipo.PROCURA, q -> true, c -> c.venceuDe(Elemento.FOGO)),
	AGUA(Tipo.PROCURA, q -> true, c -> c.venceuDe(Elemento.AGUA)),
	PLANTA(Tipo.PROCURA, q -> true, c -> c.venceuDe(Elemento.PLANTA)),
	TERRA(Tipo.PROCURA, q -> true, c -> c.venceuDe(Elemento.TERRA)),
	AR(Tipo.PROCURA, q -> true, c -> c.venceuDe(Elemento.AR)),
	ELETRICO(Tipo.PROCURA, q -> true, c -> c.venceuDe(Elemento.ELETRICO)),
	ESCURIDAO(Tipo.PROCURA, q -> true, c -> c.venceuDe(Elemento.ESCURIDAO)),

	// ---- saem sozinhas numa vitória qualquer
	/** Um galeto só, do começo ao fim. */
	SEM_TROCAR(Tipo.DE_PASSAGEM, q -> true, c -> c.venceu() && c.r.lutaram().size() == 1),
	RAPIDA(Tipo.DE_PASSAGEM, q -> true, c -> c.venceu() && c.r.rodadas() <= CartelaRegras.N.rodadas()),
	/** O galeto que terminou a luta está com Vigor de sobra. */
	FOLGADO(Tipo.DE_PASSAGEM, q -> true, c -> c.venceu() && c.r.fez(Fato.FOLGADO)),
	DIA(Tipo.DE_PASSAGEM, q -> true, c -> c.venceu() && c.dia),
	SUPER_EFICAZ(Tipo.DE_PASSAGEM, Quem::temElemento, c -> c.lutou() && c.r.fez(Fato.SUPER_EFICAZ)),

	// ---- basta querer
	/** Pela Pena, no mundo ou na Rinha ({@code EventosRinha.CAPTUROU}). */
	CAPTURA(Tipo.DE_PROPOSITO, q -> true, c -> false),
	/** Respirou fundo (Concentração) no meio da luta. */
	CONCENTRACAO(Tipo.DE_PROPOSITO, q -> true, c -> c.lutou() && c.r.fez(Fato.CONCENTRACAO)),
	SUPORTE(Tipo.DE_PROPOSITO, q -> q.sabeGolpe(MetaDaCartela::deSuporte), c -> c.lutou() && c.r.fez(Fato.SUPORTE)),
	QUATRO_GOLPES(Tipo.DE_PROPOSITO, q -> q.golpes().size() >= 4, c -> c.lutou() && c.r.fez(Fato.QUATRO_GOLPES)),
	DOIS(Tipo.DE_PROPOSITO, q -> q.bando.size() > 1, c -> c.venceu() && c.r.lutaram().size() > 1),
	CAIPIRA(Tipo.DE_PROPOSITO, q -> q.bando.stream().anyMatch(MetaDaCartela::caipira), c -> c.venceu() && c.r.lutaram().stream().anyMatch(MetaDaCartela::caipira)),
	/** Pôs em campo quem tinha menos Rinhas no Bando. */
	MENOS_LUTOU(Tipo.DE_PROPOSITO, q -> q.bando.size() > 1, c -> c.venceu() && c.menosLutou()),
	/** No braço ou de montaria ({@code Caderneta.Meta.COLO}). */
	COLO(Tipo.DE_PROPOSITO, q -> q.bando.stream().anyMatch(g -> ColoFichas.braco(g.especie()) != null || ColoFichas.sela(g.especie()) != null), c -> false),

	// ---- dependem de achar, da hora ou do tempo
	NOITE(Tipo.PROCURA, q -> true, c -> c.venceu() && c.noite),
	/** Do céu ou de golpe. */
	CHUVA(Tipo.PROCURA, q -> true, c -> c.lutou() && c.r.fez(Fato.CHUVA)),
	EMBALO(Tipo.PROCURA, q -> true, c -> c.lutou() && c.r.fez(Fato.EMBALO)),
	/** Deixou o outro com um estado ruim (Chamusca, Tontura...). */
	ESTADO(Tipo.PROCURA, q -> q.sabeGolpe(g -> g.estado() != null), c -> c.lutou() && c.r.fez(Fato.ESTADO)),
	ULTIMO_DE_PE(Tipo.PROCURA, q -> q.bando.size() > 1, c -> c.venceu() && c.r.fez(Fato.ULTIMO_DE_PE)),
	/** Só enquanto há no Bando alguém abaixo do teto do mato. */
	MAIS_FORTE(Tipo.PROCURA, q -> q.bando.stream().anyMatch(g -> g.individuo().nivel() < NiveisDoMato.TETO), c -> c.venceu() && c.r.fez(Fato.MAIS_FORTE)),
	/** O mais pesado do lado de lá pesa mais do que todos os seus que lutaram. */
	PESADO(Tipo.PROCURA, Quem::temMaisPesado, c -> c.venceu() && c.pesado()),
	RARO(Tipo.PROCURA, q -> true, c -> c.venceu() && c.r.adversarios().stream().anyMatch(e -> !caipira(e))),
	/** De uma espécie que ainda não é sua. */
	FALTA_NO_LIVRO(Tipo.PROCURA, Quem::faltaEspecie, c -> c.venceu() && c.r.adversarios().stream().anyMatch(e -> !c.temEspecie.test(e.id()))),
	GALISTA(Tipo.PROCURA, q -> true, c -> c.venceu() && c.r.de(Desafio.Tipo.GALISTA)),
	/** Só para quem já subiu na escada do galinheiro. */
	ESCADA(Tipo.PROCURA, q -> q.temEscada, c -> c.r.venceu() && c.r.de(Desafio.Tipo.ESCADA));

	enum Tipo {
		/** Fácil, e uma vitória comum cumpre sem pensar. */
		DE_PASSAGEM,
		/** Fácil, e dá para cumprir na próxima luta: basta querer. */
		DE_PROPOSITO,
		/** Depende de achar o galeto certo, da hora ou do tempo. */
		PROCURA;

		boolean facil() {
			return this != PROCURA;
		}
	}

	private static final List<MetaDaCartela> ELEMENTOS = List.of(FOGO, AGUA, PLANTA, TERRA, AR, ELETRICO, ESCURIDAO);

	final Tipo tipo;
	private final Predicate<Quem> cabe;
	private final Predicate<Caso> cumpriu;

	MetaDaCartela(Tipo tipo, Predicate<Quem> cabe, Predicate<Caso> cumpriu) {
		this.tipo = tipo;
		this.cabe = cabe;
		this.cumpriu = cumpriu;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** "Vença um galeto de Água", na língua de quem lê. */
	public Component frase() {
		return Textos.t("cartela.meta." + id(), switch (this) {
			case RAPIDA -> CartelaRegras.N.rodadas();
			case FOLGADO -> (int) Math.round(CartelaRegras.N.vigor() * 100);
			default -> 0; // o texto das outras não tem número
		});
	}

	boolean elemento() {
		return ELEMENTOS.contains(this);
	}

	/** Este jogador consegue cumprir, com o que tem agora? */
	boolean cabe(Quem quem) {
		return cabe.test(quem);
	}

	/** A meta deste id, ou null (cartela salva por outra versão). */
	public static MetaDaCartela de(String id) {
		return Arrays.stream(values()).filter(m -> m.id().equals(id)).findFirst().orElse(null);
	}

	/** Tudo o que esta Rinha cumpre. */
	static Set<MetaDaCartela> cumpridas(Caso caso) {
		return Arrays.stream(values()).filter(m -> m.cumpriu.test(caso)).collect(Collectors.toSet());
	}

	private static boolean deSuporte(Golpe g) {
		return "suporte".equals(g.categoria());
	}

	private static boolean caipira(Especie e) {
		return e != null && "Comum".equals(e.raridade());
	}

	private static boolean caipira(Guardado g) {
		return caipira(DadosGaletocraft.get().especie(g.especie()));
	}

	/**
	 * O que o jogador tem na hora de receber a cartela.
	 *
	 * @param temEscada  já subiu algum degrau na escada do galinheiro
	 * @param temEspecie a espécie já foi capturada?
	 */
	record Quem(List<Guardado> bando, boolean temEscada, Predicate<String> temEspecie) {
		/** Galeto de uma espécie que saiu do jogo não luta: não conta. */
		Quem {
			bando = bando.stream().filter(g -> DadosGaletocraft.get().especie(g.especie()) != null).toList();
		}

		/** Os golpes que o Bando leva para a Rinha, sem a Concentração. */
		List<Golpe> golpes() {
			final Set<String> ja = new HashSet<>();
			return bando.stream().flatMap(g -> Aprendizado.get().equipados(DadosGaletocraft.get().especie(g.especie()).numero(), g.individuo()).stream())
					.filter(g -> !"concentracao".equals(g.id()) && ja.add(g.id())).toList();
		}

		boolean sabeGolpe(Predicate<Golpe> qual) {
			return golpes().stream().anyMatch(qual);
		}

		/** Sabe um ataque com elemento: no começo o galeto só dá bicada neutra, que nunca é super eficaz. */
		boolean temElemento() {
			return sabeGolpe(g -> !deSuporte(g) && ELEMENTOS.stream().anyMatch(m -> g.elemento() != null && m.name().equals(g.elemento().name())));
		}

		/** Há no mato um galeto comum ou quase mais pesado que o mais leve do Bando? */
		boolean temMaisPesado() {
			final double leve = bando.stream().mapToDouble(MetaDaCartela::peso).min().orElse(Double.MAX_VALUE);
			return doMato(e -> e.pesoKg() > leve);
		}

		boolean faltaEspecie() {
			return doMato(e -> !temEspecie.test(e.id()));
		}

		/** Um dos que se acham sem caçada: Caipira ou Raçudo. */
		private static boolean doMato(Predicate<Especie> qual) {
			for (Especie e : DadosGaletocraft.get().especies())
				if (!e.primeiraForma() && (caipira(e) || "Raro".equals(e.raridade())) && qual.test(e)) // as primeiras formas são raras de achar no mato
					return true;
			return false;
		}
	}

	/** Em quilos, o dele ou o natural da espécie, o que for menor: nenhum dos dois números que a pessoa vê desmente "mais pesado que o seu". */
	private static double peso(Guardado g) {
		return Math.min(DadosGaletocraft.get().especie(g.especie()).pesoKg(), Peso.de(g.especie(), g.individuo()) / 10.0);
	}

	/**
	 * Uma Rinha que acabou, com o que ela não sabe contar.
	 *
	 * @param bando      o Bando de agora, com esta Rinha já anotada em quem lutou
	 * @param temEspecie a espécie já foi capturada?
	 */
	record Caso(Resultado r, boolean dia, boolean noite, List<Guardado> bando, Predicate<String> temEspecie) {
		/** Lutou até o fim numa Rinha que dá XP, vencendo ou não. */
		boolean lutou() {
			return r.daXp() && r.fim() != Fim.FUGA && r.fim() != Fim.INTERROMPIDA;
		}

		boolean venceu() {
			return r.daXp() && r.venceu();
		}

		boolean venceuDe(Elemento e) {
			return venceu() && r.adversarios().stream().anyMatch(a -> a.elementos().contains(e));
		}

		boolean pesado() {
			return r.adversarios().stream().mapToDouble(Especie::pesoKg).max().orElse(0) > r.lutaram().stream().mapToDouble(MetaDaCartela::peso).max().orElse(Double.MAX_VALUE);
		}

		boolean menosLutou() {
			final Set<UUID> lutaram = r.lutaram().stream().map(Guardado::id).collect(Collectors.toSet());
			final int menos = bando.stream().mapToInt(g -> antes(g, lutaram)).min().orElse(0);
			return r.lutaram().stream().anyMatch(g -> antes(g, lutaram) <= menos);
		}

		/** Quantas Rinhas ele tinha antes desta. */
		private static int antes(Guardado g, Set<UUID> lutaram) {
			return g.memoria().rinhas() - (lutaram.contains(g.id()) ? 1 : 0);
		}
	}
}
