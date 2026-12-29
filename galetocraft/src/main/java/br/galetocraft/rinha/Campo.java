package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Campos;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import org.jspecify.annotations.Nullable;

/**
 * O clima e o santuário ativos numa Rinha (no máximo um de cada, dos dois lados, e continuam depois das trocas).
 * Duram 5 rodadas contando a da invocação; uma nova invocação do mesmo tipo substitui a anterior, e a do mesmo campo
 * reinicia as rodadas.
 */
final class Campo {
	String clima, santuario;
	int climaRodadas, santuarioRodadas;

	/** O que um galeto precisa saber da arena para as contas dele: quem está do outro lado e o que há no chão. */
	interface Arena {
		/** Quem está em campo do outro lado (null = ele está na reserva). */
		@Nullable Combatente adversario(Combatente c);

		/** Há uma armadilha armada contra ele no lado dele? */
		boolean armadilhaContra(Combatente c);
	}

	/** Null fora de uma Rinha. */
	@Nullable Arena arena;

	/** Rodadas de um clima que não acaba sozinho (Soberania dos Ventos Eternos): só sai se outro entrar no lugar. */
	static final int SEM_FIM = 999;

	/** O clima não sai mais (mote da chuva): nenhum outro pega, e nada o desfaz. */
	boolean climaFixo;

	/** Este clima fica até o fim da Rinha. */
	void fixar(String id) {
		invocar(id, SEM_FIM);
		climaFixo = true;
	}

	/** Este campo é um clima que não tem como entrar agora, porque o de hoje é fixo? */
	boolean barrado(String id) {
		return climaFixo && Campos.get().def(id).clima();
	}

	/** Invoca o campo. Devolve o id do campo do mesmo tipo que estava ativo antes (ou null). */
	String invocar(String id) {
		return invocar(id, 0);
	}

	/** Invoca o campo por estas rodadas (0 = as do banco, iguais para todo golpe). */
	String invocar(String id, int rodadas) {
		final Campos.Def d = Campos.get().def(id);
		if (d == null)
			throw new IllegalArgumentException("campo desconhecido: " + id);
		if (barrado(id))
			return clima;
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
		if (climaFixo)
			l.remove(clima);
		else
			acabarClima();
		santuario = null;
		santuarioRodadas = 0;
		return l;
	}

	/** O clima acaba agora (Cone de Vácuo). */
	void acabarClima() {
		if (climaFixo)
			return;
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
		if (santuario != null && santuarioRodadas < SEM_FIM && --santuarioRodadas <= 0) {
			fim.add(santuario);
			santuario = null;
		}
		return fim;
	}

	static String nome(Lingua lingua, String id) {
		final Campos.Def d = Campos.get().def(id);
		return d == null ? id : d.nome(lingua);
	}

	/** A frase de quando o campo começa. */
	static String anuncio(Lingua lingua, String id) {
		return Textos.em(lingua, "motor.campo.comeca." + id);
	}

	/** A frase de quando o mesmo campo é chamado de novo. */
	static String renovacao(Lingua lingua, String id) {
		return Textos.em(lingua, "motor.campo.renova." + id);
	}

	/** A frase de quando o campo acaba. */
	static String fim(Lingua lingua, String id) {
		return Textos.em(lingua, "motor.campo.acaba." + id);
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
			case "nevasca" -> Elemento.GELO;
			case "santuario_sombras" -> Elemento.ESCURIDAO;
			default -> Elemento.NEUTRO;
		};
	}

	/** O que o campo faz, para a dica da tela. */
	static String descricao(Lingua lingua, String id) {
		final Campos.Def d = Campos.get().def(id);
		if (d == null)
			return "";
		final List<String> l = new ArrayList<>();
		for (Map.Entry<Elemento, Double> e : d.dano().entrySet())
			l.add(Textos.em(lingua, "motor.campo.faz.golpes", e.getKey().nome(lingua), (e.getValue() > 0 ? "+" : "") + Math.round(e.getValue() * 100)));
		for (Map.Entry<Elemento, Map<Atributo, Double>> e : d.defesa().entrySet())
			for (Map.Entry<Atributo, Double> a : e.getValue().entrySet())
				l.add(Textos.em(lingua, "motor.campo.faz.defesa", e.getKey().nome(lingua), a.getKey().sigla(lingua), Math.round(a.getValue() * 100)));
		for (Map.Entry<Elemento, Double> e : d.cura().entrySet())
			l.add(Textos.em(lingua, "motor.campo.faz.cura", e.getKey().nome(lingua), Math.round(e.getValue() * 100)));
		for (Map.Entry<Elemento, Integer> e : d.energia().entrySet())
			l.add(Textos.em(lingua, "motor.campo.faz.folego", e.getKey().nome(lingua), e.getValue()));
		return String.join(" · ", l);
	}
}
