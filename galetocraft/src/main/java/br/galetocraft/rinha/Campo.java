package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Campos;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;

/**
 * O clima e o santuário ativos numa Rinha (no máximo um de cada, dos dois lados, e continuam depois das trocas).
 * Duram 5 rodadas contando a da invocação; uma nova invocação do mesmo tipo substitui a anterior, e a do mesmo campo
 * reinicia as rodadas.
 */
final class Campo {
	String clima, santuario;
	int climaRodadas, santuarioRodadas;

	/** Rodadas de um clima que não acaba sozinho (Soberania dos Ventos Eternos): só sai se outro entrar no lugar. */
	static final int SEM_FIM = 999;

	/** Invoca o campo. Devolve o id do campo do mesmo tipo que estava ativo antes (ou null). */
	String invocar(String id) {
		return invocar(id, 0);
	}

	/** Invoca o campo por estas rodadas (0 = as do banco, iguais para todo golpe). */
	String invocar(String id, int rodadas) {
		final Campos.Def d = Campos.get().def(id);
		if (d == null)
			throw new IllegalArgumentException("campo desconhecido: " + id);
		// a mesma Ventania sem fim não encurta quando alguém a chama de novo
		final int r = id.equals(clima) && climaRodadas >= SEM_FIM ? SEM_FIM : rodadas > 0 ? rodadas : d.rodadas();
		final String antes;
		if (d.clima()) {
			antes = clima;
			clima = id;
			climaRodadas = r;
		} else {
			antes = santuario;
			santuario = id;
			santuarioRodadas = r;
		}
		return antes;
	}

	/** Desfaz o clima e o santuário (Terreiro Purificado). Devolve os que estavam ativos. */
	List<String> dissipar() {
		final List<String> l = ativos();
		clima = null;
		santuario = null;
		climaRodadas = 0;
		santuarioRodadas = 0;
		return l;
	}

	/** O clima acaba agora (Cone de Vácuo). */
	void acabarClima() {
		clima = null;
		climaRodadas = 0;
	}

	boolean ativo(String id) {
		return id != null && (id.equals(clima) || id.equals(santuario));
	}

	List<String> ativos() {
		final List<String> l = new ArrayList<>(2);
		if (clima != null)
			l.add(clima);
		if (santuario != null)
			l.add(santuario);
		return l;
	}

	int rodadas(String id) {
		return id == null ? 0 : id.equals(clima) ? climaRodadas : id.equals(santuario) ? santuarioRodadas : 0;
	}

	/** Bônus de dano pelo elemento do golpe, somando clima e santuário (0,25 = +25%). */
	double bonusDano(Elemento golpe) {
		if (golpe == null)
			return 0;
		double b = 0;
		for (String id : ativos())
			b += Campos.get().def(id).dano().getOrDefault(golpe, 0.0);
		return b;
	}

	/** Bônus de atributo pelo elemento da espécie (Ventania: Ar +10% DfM; Tempestade de Areia: Terra +10% DfF). */
	double bonusAtributo(Especie e, Atributo a) {
		double b = 0;
		for (String id : ativos())
			for (Map.Entry<Elemento, Map<Atributo, Double>> d : Campos.get().def(id).defesa().entrySet())
				if (e.elementos().contains(d.getKey()))
					b += d.getValue().getOrDefault(a, 0.0);
		return b;
	}

	/** Fração do Vigor curada no fim da rodada para a espécie em campo (Santuário das Raízes: Planta 4%). */
	double curaFimDaRodada(Especie e) {
		double b = 0;
		for (String id : ativos())
			for (Map.Entry<Elemento, Double> d : Campos.get().def(id).cura().entrySet())
				if (e.elementos().contains(d.getKey()))
					b += d.getValue();
		return b;
	}

	/** Fôlego extra no começo da rodada para a espécie em campo (Santuário dos Raios: Elétrico +10). */
	int energiaInicioDaRodada(Especie e) {
		int b = 0;
		for (String id : ativos())
			for (Map.Entry<Elemento, Integer> d : Campos.get().def(id).energia().entrySet())
				if (e.elementos().contains(d.getKey()))
					b += d.getValue();
		return b;
	}

	/** Fim da rodada: conta as rodadas e devolve os campos que acabaram. */
	List<String> contarRodada() {
		final List<String> fim = new ArrayList<>(2);
		if (clima != null && climaRodadas < SEM_FIM && --climaRodadas <= 0) {
			fim.add(clima);
			clima = null;
		}
		if (santuario != null && --santuarioRodadas <= 0) {
			fim.add(santuario);
			santuario = null;
		}
		return fim;
	}

	static String nome(String id) {
		final Campos.Def d = Campos.get().def(id);
		return d == null ? id : d.nome();
	}

	/** "do Ensolarado", "da Chuva"... */
	static String comDe(String id) {
		return ("ensolarado".equals(id) || id.startsWith("santuario") ? "do " : "da ") + nome(id);
	}

	/** A frase de quando o campo começa. */
	static String anuncio(String id) {
		return switch (id) {
			case "ensolarado" -> "O sol arde sobre a Rinha!";
			case "chuva" -> "Começou a chover!";
			case "ventania" -> "Uma ventania varre a Rinha!";
			case "tempestade_areia" -> "Uma tempestade de areia se levanta!";
			case "santuario_raizes" -> "Raízes antigas tomam o chão: Santuário das Raízes!";
			case "santuario_raios" -> "O chão crepita de energia: Santuário dos Raios!";
			default -> nome(id) + "!";
		};
	}

	/** A frase de quando o campo acaba. */
	static String fim(String id) {
		return switch (id) {
			case "ensolarado" -> "O sol forte se foi.";
			case "chuva" -> "A chuva parou.";
			case "ventania" -> "O vento acalmou.";
			case "tempestade_areia" -> "A areia assentou.";
			default -> "O " + nome(id) + " se desfez.";
		};
	}

	/** O elemento que representa o campo na tela (ícone). */
	static Elemento elemento(String id) {
		return switch (id) {
			case "ensolarado" -> Elemento.FOGO;
			case "chuva" -> Elemento.AGUA;
			case "ventania" -> Elemento.AR;
			case "tempestade_areia" -> Elemento.TERRA;
			case "santuario_raizes" -> Elemento.PLANTA;
			case "santuario_raios" -> Elemento.ELETRICO;
			default -> Elemento.NEUTRO;
		};
	}

	/** O que o campo faz, para a dica da tela. */
	static String descricao(String id) {
		final Campos.Def d = Campos.get().def(id);
		if (d == null)
			return "";
		final StringBuilder sb = new StringBuilder();
		for (Map.Entry<Elemento, Double> e : d.dano().entrySet())
			sb.append(sb.isEmpty() ? "" : " · ").append("golpes de ").append(e.getKey().nome).append(' ')
					.append(e.getValue() > 0 ? "+" : "").append(Math.round(e.getValue() * 100)).append('%');
		for (Map.Entry<Elemento, Map<Atributo, Double>> e : d.defesa().entrySet())
			for (Map.Entry<Atributo, Double> a : e.getValue().entrySet())
				sb.append(" · galetos de ").append(e.getKey().nome).append(' ').append(a.getKey().sigla).append(" +")
						.append(Math.round(a.getValue() * 100)).append('%');
		for (Map.Entry<Elemento, Double> e : d.cura().entrySet())
			sb.append(" · galeto de ").append(e.getKey().nome).append(" em campo recupera ")
					.append(Math.round(e.getValue() * 100)).append("% por rodada");
		for (Map.Entry<Elemento, Integer> e : d.energia().entrySet())
			sb.append(" · galeto de ").append(e.getKey().nome).append(" em campo ganha +").append(e.getValue())
					.append(" de fôlego por rodada");
		return sb.toString();
	}
}
