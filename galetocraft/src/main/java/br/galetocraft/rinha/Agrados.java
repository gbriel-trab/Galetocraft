package br.galetocraft.rinha;

import java.util.List;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Regras;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.itens.Numeros;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import org.jspecify.annotations.Nullable;

/**
 * O que a marmita e o adereço de cada galeto fazem na luta ({@link ItemDeRinha}). Como as {@link Passivas}, não depende do
 * Minecraft: a Rinha chama cada gancho na hora certa. Só o lado do jogador leva alguma coisa.
 */
final class Agrados {
	private Agrados() {}

	/** No mato vale sempre; numa Rinha marcada, depende de qual ({@link Desafio.Tipo#comAgrados}) e de quem a marcou. */
	static boolean valem(@Nullable Desafio d) {
		return d == null || d.agrados;
	}

	/** Quantas vezes o que ele leva ainda age nesta Rinha: 0 = já fez a sua parte. O que não está aqui vale até o fim. */
	static int restam(Combatente c) {
		return switch (c.agrado) {
			case GUIZO -> Numeros.GUIZO_ATAQUES - c.agradoUsos;
			case PIMENTA_MALAGUETA, CHAPEU_DE_PALHA, LENCO_NO_PESCOCO, MATRACA, CANTIL, MASCARA_DE_BAILE, CAIXINHA_DE_MUSICA, BOMBINHAS, CATAVENTO -> 1 - c.agradoUsos;
			case null, default -> 1;
		};
	}

	/** O próximo ataque dele já sai com o que o item dá: a figura dele fica pulsando na tela. */
	static boolean armado(Combatente c) {
		return switch (c.agrado) {
			case TAIKO -> terceiro(c);
			case BUMERANGUE -> c.arremesso;
			case PIPA -> c.energia >= Regras.ENERGIA_MAX;
			case null, default -> false;
		};
	}

	/** O que os itens deixaram nele, para a lista de efeitos ativos. */
	static void efeitosAtivos(Lingua lingua, Combatente c, List<String> l) {
		if (c.musica)
			l.add(Textos.em(lingua, "agrado.ativo.musica"));
		if (c.gengibre)
			l.add(Textos.em(lingua, "agrado.ativo.gengibre"));
		if (c.disco)
			l.add(Textos.em(lingua, "agrado.ativo.disco"));
	}

	/** O que ainda se vê nele: a marmita some quando é comida, e o adereço cai quando já fez a sua parte. */
	static @Nullable ItemDeRinha aVista(Combatente c) {
		return c.agrado == null || c.comeu || restam(c) <= 0 ? null : c.agrado;
	}

	private static boolean pronto(Combatente c, ItemDeRinha i) {
		return c.agrado == i && restam(c) > 0;
	}

	private static boolean leva(Combatente c, ItemDeRinha i) {
		return c != null && c.agrado == i;
	}

	/** Uma linha na narração, com o item espalhando migalhas em quem o leva. */
	private static void narrar(Combatente c, MotorSuporte.Contexto ctx, String chave, Object... args) {
		ctx.nota(new MotorSuporte.Nota(ctx.t(chave, args), c, MotorSuporte.Visual.AGRADO, c.agrado.id));
	}

	// ------------------------------------------------------------------ marmita

	/** Na primeira vez em que entra em campo, ele come a marmita que leva. Devolve true se comeu agora. */
	static boolean comer(Combatente c, MotorSuporte.Contexto ctx) {
		if (c.agrado == null || c.agrado.uso != ItemDeRinha.Uso.MARMITA || c.comeu)
			return false;
		c.comeu = true;
		final int numero = switch (c.agrado) {
			case ANGU_REFORCADO -> Numeros.ANGU_VIGOR;
			case PIMENTA_MALAGUETA -> Numeros.PIMENTA_DANO;
			default -> Numeros.RAPADURA_FOLEGO;
		};
		if (c.agrado == ItemDeRinha.ANGU_REFORCADO) {
			final int mais = Math.round(c.hpMax * numero / 100f);
			c.hpMax += mais;
			c.hp += mais;
		}
		narrar(c, ctx, "agrado.comeu." + c.agrado.id, ctx.nome(c), numero);
		return true;
	}

	/** Fôlego que ele recupera por rodada (Rapadura). */
	static int folego(Combatente c, int normal) {
		return c.comeu && c.agrado == ItemDeRinha.RAPADURA ? Numeros.RAPADURA_FOLEGO : normal;
	}

	// ------------------------------------------------------------------ um ataque inteiro

	/** % que o item de quem bate soma a este ataque. */
	private static int aMais(Combatente atk, Combatente def) {
		return switch (atk.agrado) {
			case PIMENTA_MALAGUETA -> atk.comeu && restam(atk) > 0 ? Numeros.PIMENTA_DANO : 0;
			case TAIKO -> terceiro(atk) ? Numeros.TAIKO_DANO : 0;
			case ANTOLHOS -> Numeros.ANTOLHOS_DANO;
			case ANCORA -> def.jaAgiu ? Numeros.ANCORA_DANO : 0;
			case PIPA -> atk.folegoCheio ? Numeros.PIPA_DANO : 0;
			case null, default -> 0;
		};
	}

	/** % que o item de quem leva tira deste golpe. */
	private static int aMenos(Combatente def) {
		return pronto(def, ItemDeRinha.CHAPEU_DE_PALHA) ? Numeros.CHAPEU_DANO : leva(def, ItemDeRinha.PONCHO) ? Numeros.PONCHO_DANO : 0;
	}

	/** O que os dois levam mexendo no dano. O que só vale uma vez só se gasta se o ataque acertar ({@link #atacou}). */
	static double fatorDano(Lingua lingua, Combatente atk, Combatente def, List<String> notas) {
		final int mais = aMais(atk, def), menos = aMenos(def);
		double f = 1;
		if (mais != 0) {
			atk.agradoBateu = true;
			f *= Passivas.bonus(atk.agrado.nome(lingua), mais, notas);
		}
		if (menos != 0) {
			def.agradoBateu = true;
			f *= Passivas.bonus(def.agrado.nome(lingua), menos, notas);
		}
		return f;
	}

	/** O mesmo, sem contar nada a ninguém: a conta de quem está escolhendo o golpe. */
	static double espera(Combatente atk, Combatente def) {
		return (1 + aMais(atk, def) / 100.0) * (1 + aMenos(def) / 100.0) * (atk.arremesso ? 1 + Regras.FRACAO_SEGUNDO_GOLPE : 1);
	}

	/** O ataque dele que vem agora é o da batida forte do Taiko? */
	private static boolean terceiro(Combatente c) {
		return c.batidas % Numeros.TAIKO_CADA == Numeros.TAIKO_CADA - 1;
	}

	/**
	 * Quanto o elemento do golpe vale contra este galeto, com o que os dois levam: a Pedra de Amolar faz o golpe fraco bater inteiro, e a Máscara
	 * de Baile faz o primeiro golpe forte bater como um comum.
	 */
	static double elemento(double vezes, @Nullable Combatente atk, @Nullable Combatente def) {
		return vezes < 1 && leva(atk, ItemDeRinha.PEDRA_DE_AMOLAR) || vezes > 1 && def != null && pronto(def, ItemDeRinha.MASCARA_DE_BAILE) ? 1 : vezes;
	}

	/** O atributo de onde sai a força do golpe: com a Moeda de Duas Caras, o maior dos dois ataques. */
	static Atributo forca(Combatente atk, Atributo doGolpe) {
		if (!leva(atk, ItemDeRinha.MOEDA_DE_DUAS_CARAS) || doGolpe != Atributo.ATAQUE_FISICO && doGolpe != Atributo.ATAQUE_MAGICO)
			return doGolpe;
		return atk.atrEfetivo(Atributo.ATAQUE_MAGICO) > atk.atrEfetivo(Atributo.ATAQUE_FISICO) ? Atributo.ATAQUE_MAGICO : Atributo.ATAQUE_FISICO;
	}

	/** Uma chance que depende da sorte (0 a 1): o Trevo de Quatro Folhas dobra a de quem o leva. */
	static double sorte(Combatente c, double chance) {
		return leva(c, ItemDeRinha.TREVO) ? Math.min(1, chance * Numeros.TREVO_VEZES) : chance;
	}

	/** Com os Óculos de Aviador, ninguém escapa dos golpes dele. */
	static boolean naoErra(Combatente atk) {
		return leva(atk, ItemDeRinha.OCULOS_DE_AVIADOR);
	}

	/** O clima não ajuda quem bate nele, nem atrapalha os golpes dele: ele está debaixo da Sombrinha. */
	static boolean abrigado(Combatente atk, Combatente def, String clima, double bonus) {
		return !"ensolarado".equals(clima) && br.galetocraft.dados.Campos.get().def(clima).clima()
				&& (bonus > 0 && leva(def, ItemDeRinha.SOMBRINHA) || bonus < 0 && leva(atk, ItemDeRinha.SOMBRINHA));
	}

	/** Por que o que ele leva não deixa usar este golpe, ou null. A Concentração sempre pode. */
	static @Nullable String naoDeixa(Lingua lingua, Combatente c, br.galetocraft.dados.Golpe g) {
		if (leva(c, ItemDeRinha.PONCHO) && !Rinha.ofensivo(g))
			return Textos.em(lingua, "rinha.motivo.so_ataca", c.agrado.nome(lingua));
		if (leva(c, ItemDeRinha.ANTOLHOS) && c.soEste != null && !c.soEste.equals(g.id()))
			return Textos.em(lingua, "agrado.antolhos.so_um", c.golpes.stream().filter(x -> x.id().equals(c.soEste)).findFirst().map(x -> x.nome(lingua)).orElse(c.soEste));
		return null;
	}

	/** Ele usou este golpe: de Antolhos, é o único que ele vê até sair de campo. */
	static void usou(Combatente c, br.galetocraft.dados.Golpe g, MotorSuporte.Contexto ctx) {
		if (!leva(c, ItemDeRinha.ANTOLHOS) || c.soEste != null || Combatente.concentracao(g))
			return;
		c.soEste = g.id();
		narrar(c, ctx, "agrado.antolhos", ctx.nome(c), g.nome(ctx.lingua()));
	}

	/**
	 * O ataque acabou: o Guizo, o Taiko e o Bumerangue contam mesmo se errar; o resto, só se acertou. {@code aMais}: o acerto a mais, o do
	 * Bumerangue, chegou. {@code disfarce}: a Máscara agiu.
	 */
	static void atacou(Combatente atk, Combatente def, boolean acertou, boolean aMais, boolean disfarce, MotorSuporte.Contexto ctx) {
		if (guizo(atk))
			atk.agradoUsos++;
		atk.batidas++;
		// quem só aumenta ou diminui o dano já está escrito na conta do golpe: aqui a figura dele salta, sem mais uma frase
		for (Combatente c : List.of(atk, def)) {
			if (c.agradoBateu && acertou && c.agrado != ItemDeRinha.PIMENTA_MALAGUETA && c.agrado != ItemDeRinha.CHAPEU_DE_PALHA)
				ctx.nota(new MotorSuporte.Nota(null, c, MotorSuporte.Visual.AGRADO, c.agrado.id));
			c.agradoBateu = false;
		}
		if (atk.arremesso) {
			atk.arremesso = false;
			if (aMais)
				narrar(atk, ctx, "agrado.bumerangue", ctx.nome(atk));
		}
		if (acertou && disfarce) {
			def.agradoUsos++;
			narrar(def, ctx, "agrado.mascara", ctx.nome(def));
		}
		if (acertou && atk.comeu && pronto(atk, ItemDeRinha.PIMENTA_MALAGUETA)) {
			atk.agradoUsos++;
			narrar(atk, ctx, "agrado.pimenta", ctx.nome(def));
		}
		if (acertou && pronto(def, ItemDeRinha.CHAPEU_DE_PALHA)) {
			def.agradoUsos++;
			narrar(def, ctx, "agrado.chapeu", ctx.nome(def));
		}
	}

	// ------------------------------------------------------------------ adereço

	/** Com o Guizo tocando, este ataque passa na frente. */
	static boolean guizo(Combatente c) {
		return pronto(c, ItemDeRinha.GUIZO);
	}

	static void tocou(Combatente c, MotorSuporte.Contexto ctx) {
		narrar(c, ctx, "agrado.guizo");
	}

	/** Bebe do Cantil quando o Vigor está no fim. Se nada cura agora, ele guarda para depois. */
	static void cantil(Combatente c, MotorSuporte.Contexto ctx) {
		if (!pronto(c, ItemDeRinha.CANTIL) || !c.vivo() || c.hp * 100L >= (long) c.hpMax * Numeros.CANTIL_ABAIXO || c.nadaCura())
			return;
		c.agradoUsos++;
		narrar(c, ctx, "agrado.cantil", ctx.nome(c));
		recuperar(c, Numeros.CANTIL_VIGOR, ctx);
	}

	/** O adversário caiu com ele de pé: o Chifre de Banquete devolve Vigor. */
	static void derrubou(Combatente c, MotorSuporte.Contexto ctx) {
		if (!leva(c, ItemDeRinha.CHIFRE_DE_BANQUETE) || !c.vivo() || c.hp >= c.hpMax || c.nadaCura())
			return;
		narrar(c, ctx, "agrado.chifre", ctx.nome(c));
		recuperar(c, Numeros.CHIFRE_VIGOR, ctx);
	}

	/** A Concentração com um gole de mate. */
	static void cuia(Combatente c, MotorSuporte.Contexto ctx) {
		if (!leva(c, ItemDeRinha.CUIA) || c.hp >= c.hpMax || c.nadaCura())
			return;
		narrar(c, ctx, "agrado.cuia", ctx.nome(c));
		recuperar(c, Numeros.CUIA_VIGOR, ctx);
	}

	private static void recuperar(Combatente c, int porcento, MotorSuporte.Contexto ctx) {
		final int antes = c.hp;
		MotorSuporte.curar(c, porcento / 100.0, ctx);
		c.vigorDeComida += c.hp - antes;
	}

	/** O estado ruim que pegou nele pega também em quem o causou? Quem já tem um não pega outro. */
	static boolean espelho(Combatente c, @Nullable Combatente outro, MotorSuporte.Contexto ctx) {
		if (!leva(c, ItemDeRinha.ESPELHO_DE_OBSIDIANA) || c.porContaPropria || outro == null || !outro.vivo() || outro.estado != null)
			return false;
		narrar(c, ctx, "agrado.espelho", ctx.nome(outro));
		return true;
	}

	/** Quantas rodadas dura o clima que ele chama (0 = as de sempre). */
	static int rodadasDoClima(Combatente c, String campo, MotorSuporte.Contexto ctx) {
		if (!leva(c, ItemDeRinha.AMPULHETA) || !br.galetocraft.dados.Campos.get().def(campo).clima())
			return 0;
		narrar(c, ctx, "agrado.ampulheta");
		return Numeros.AMPULHETA_RODADAS;
	}

	/** Ele entrou em campo: o Gongo assusta quem está do outro lado. */
	static void gongo(Combatente c, Combatente adv, MotorSuporte.Contexto ctx) {
		if (!leva(c, ItemDeRinha.GONGO) || !adv.vivo() || adv.energia <= 0)
			return;
		narrar(c, ctx, "agrado.gongo", ctx.nome(adv));
		MotorSuporte.ganhar(adv, Numeros.GONGO_FOLEGO, ctx);
	}

	/** Trocar para ele agora não gasta a vez (Cata-vento, uma vez por Rinha)? */
	static boolean trocaLivre(Combatente c) {
		return pronto(c, ItemDeRinha.CATAVENTO);
	}

	static void girou(Combatente c, MotorSuporte.Contexto ctx) {
		c.agradoUsos++;
		narrar(c, ctx, "agrado.catavento", ctx.nome(c));
	}

	/** Ele caiu: as Bombinhas estouram em quem o derrubou? E a Caixinha de Música toca para o próximo? Cada uma, uma vez só. */
	static boolean aoCair(Combatente c, ItemDeRinha qual, MotorSuporte.Contexto ctx) {
		if (!pronto(c, qual))
			return false;
		c.agradoUsos++;
		narrar(c, ctx, qual == ItemDeRinha.BOMBINHAS ? "agrado.bombinhas" : "agrado.caixinha", ctx.nome(c));
		return true;
	}

	static boolean vaiEstourar(Combatente c) {
		return pronto(c, ItemDeRinha.BOMBINHAS);
	}

	/** A sobra do dano caiu em quem entrou. */
	static void domino(Combatente c, MotorSuporte.Contexto ctx) {
		if (leva(c, ItemDeRinha.DOMINO))
			narrar(c, ctx, "agrado.domino");
	}

	/** Se ele derruba com sobra, a sobra vai para quem entrar (Dominó de Osso). */
	static boolean empurra(Combatente c) {
		return leva(c, ItemDeRinha.DOMINO);
	}

	/** Ele vê o golpe que o adversário vai usar. */
	static boolean espia(Combatente c) {
		return leva(c, ItemDeRinha.LUNETA);
	}

	/** O Lenço barra o primeiro estado ruim. Quem já tinha outro estado ou outra proteção não gasta. */
	static boolean lenco(Combatente c, String protegeu, MotorSuporte.Contexto ctx) {
		if (!pronto(c, ItemDeRinha.LENCO_NO_PESCOCO))
			return false;
		c.agradoUsos++;
		narrar(c, ctx, protegeu, c.agrado.nome(ctx.lingua()), ctx.nome(c));
		return true;
	}

	/** % a mais (ou a menos) num atributo: Agilidade com a Botina e com a Caneleira, ataque e defesa com o Laço do Ninho. */
	static int bonus(Combatente c, Atributo a) {
		return switch (c.agrado) {
			case BOTINA -> a == Atributo.VELOCIDADE ? Numeros.BOTINA_AGILIDADE : 0;
			case CANELEIRA -> a == Atributo.VELOCIDADE ? Numeros.CANELEIRA_AGILIDADE : 0;
			case LACO_DO_NINHO -> a != Atributo.VELOCIDADE && a != Atributo.HP && Regras.caipira(c.especie.raridade()) ? Numeros.LACO_FORCA : 0;
			case null, default -> 0;
		};
	}

	/** Quem calça Botina passa por cima de armadilha... */
	static boolean pulaArmadilha(Combatente c, String armadilha, MotorSuporte.Contexto ctx) {
		if (c.agrado != ItemDeRinha.BOTINA)
			return false;
		narrar(c, ctx, "agrado.botina", armadilha);
		return true;
	}

	/** ...e nunca fica Preso. */
	static boolean naoPrende(Combatente c, MotorSuporte.Contexto ctx) {
		if (c.agrado != ItemDeRinha.BOTINA)
			return false;
		narrar(c, ctx, "agrado.botina.preso", ctx.nome(c));
		return true;
	}

	/**
	 * A Matraca de quem entrou chama a Torcida, se ela ainda não está cheia. Uma por lado: a primeira que toca gasta as outras.
	 * Devolve quantos pontos ela põe (0 = não tocou).
	 */
	static int matraca(Combatente c, List<Combatente> lado, int torcida, MotorSuporte.Contexto ctx) {
		if (!pronto(c, ItemDeRinha.MATRACA) || torcida >= Torcida.PONTA)
			return 0;
		lado.stream().filter(x -> x.agrado == ItemDeRinha.MATRACA).forEach(x -> x.agradoUsos++);
		narrar(c, ctx, "agrado.matraca");
		return Math.min(Numeros.MATRACA_TORCIDA, Torcida.PONTA - torcida);
	}
}
