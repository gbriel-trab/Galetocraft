package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;

/** Um galeto dentro da Rinha: HP, energia, estado negativo, bônus e redutores temporários. */
final class Combatente {
	final Especie especie;
	final Individuo individuo;
	/** null para o selvagem. */
	final EquipeTreinador.Guardado guardado;
	/**
	 * Golpes equipados: Concentração fixa + os 4 escolhidos na tela de golpes (ou, sem escolha, os 4 de nível mais
	 * alto que ele já aprendeu pela grade oficial v1261). Espécie sem grade no banco usa os 5 originais.
	 */
	final List<Golpe> golpes;
	final int hpMax;
	int hp;
	int energia = Regras.ENERGIA_MAX;
	boolean entrouEmCampo;

	/** Estado negativo persistente (no máximo 1): "Queimadura", "Envenenamento", "Afogamento"; null = nenhum. */
	String estado;
	/** Quantas vezes o veneno já causou dano (10% → 20% → 30% a cada duas ocorrências). */
	int ocorrenciasVeneno;
	/** Chama Reencarnada (Pirococó): renasce uma vez por Rinha. */
	boolean renasceu;
	/** Bônus de Ataque Mágico da Chama Reencarnada: ações restantes. */
	int bonusAtmAcoes;
	/** Jardim da Discórdia: ações restantes de cada acúmulo (−20% AtF e AtM cada, até 3). */
	final List<Integer> discordia = new ArrayList<>();

	// ---- Mira Anatômica V1.5 ----
	/** Pressão de cada região (0..100), na ordem de {@link Regiao}. */
	final int[] pressao = new int[Regiao.values().length];
	/** Região rompida (−1 = nenhuma), oportunidades restantes e se o golpe final (+25%) ainda está disponível. */
	int rompida = -1, rupturaRestante;
	boolean finalizador;
	/** Leitura Perfeita: +8 de pressão no próximo ataque com dano. */
	boolean bonusLeitura;
	/** Levou acerto nesta rodada (sem acerto, a pressão decai 10). */
	boolean acertadoNaRodada;
	/** Guarda escolhida para a rodada (−1 = neutra). */
	int guarda = -1;

	Combatente(Especie especie, Individuo individuo, EquipeTreinador.Guardado guardado) {
		this(especie, individuo, guardado, null);
	}

	/**
	 * Com {@code demonstracao}: galeto de um Mestre num treino (Competência Didática oficial): ele demonstra o golpe
	 * escolhido pelo jogador só nesta batalha, no lugar do último dos 5 espaços (a Concentração fica).
	 */
	Combatente(Especie especie, Individuo individuo, EquipeTreinador.Guardado guardado, Golpe demonstracao) {
		this.especie = especie;
		this.individuo = individuo;
		this.guardado = guardado;
		final List<Golpe> daGrade = br.galetocraft.dados.Aprendizado.get().equipados(especie.numero(), individuo.nivel(),
				individuo.golpesEscolhidos(), individuo.golpesDeMestre());
		final List<Golpe> base = !daGrade.isEmpty() ? daGrade
				: DadosGaletocraft.get().golpes(especie.numero()).stream().filter(Golpe::original).limit(5).toList();
		if (demonstracao == null || base.stream().anyMatch(g -> g.id().equals(demonstracao.id())))
			this.golpes = base;
		else {
			final List<Golpe> l = new ArrayList<>(base);
			if (l.size() >= 5)
				l.remove(l.size() - 1);
			l.add(demonstracao);
			this.golpes = List.copyOf(l);
		}
		this.hpMax = individuo.atributo(especie, Atributo.HP);
		this.hp = hpMax;
	}

	/** Atributo base pelo nível, sem modificadores. */
	int atr(Atributo a) {
		return individuo.atributo(especie, a);
	}

	/** Atributo com Queimadura (−20% ataques), Chama Reencarnada (+20% AtM) e Jardim da Discórdia (−20% por acúmulo). */
	int atrEfetivo(Atributo a) {
		double v = atr(a);
		final boolean ataque = a == Atributo.ATAQUE_FISICO || a == Atributo.ATAQUE_MAGICO;
		if (ataque && "Queimadura".equals(estado))
			v *= 1 - br.galetocraft.dados.Regras.QUEIMADURA_ATAQUES;
		if (a == Atributo.ATAQUE_MAGICO && bonusAtmAcoes > 0)
			v *= 1.2;
		if (ataque && !discordia.isEmpty())
			v *= Math.max(0.4, 1 - 0.2 * discordia.size());
		final Regiao r = Regiao.de(rompida);
		if (r != null)
			for (Atributo af : r.afetados)
				if (af == a)
					v *= 1 + r.deltaRuptura;
		return (int) Math.max(1, Math.round(v));
	}

	/** Fim de uma ação própria: consome as durações contadas em ações. */
	void contarAcao() {
		if (bonusAtmAcoes > 0)
			bonusAtmAcoes--;
		discordia.replaceAll(n -> n - 1);
		discordia.removeIf(n -> n <= 0);
	}

	/** Ao sair de campo, bônus e redutores temporários somem (modificadores_temporarios). */
	void sairDeCampo() {
		bonusAtmAcoes = 0;
		discordia.clear();
		// troca: mantém metade da pressão e perde a ruptura e o golpe final
		for (int i = 0; i < pressao.length; i++)
			pressao[i] = (int) Math.floor(pressao[i] * Regiao.PRESSAO_MANTIDA_NA_TROCA);
		if (rompida >= 0)
			pressao[rompida] = 0;
		rompida = -1;
		rupturaRestante = 0;
		finalizador = false;
		bonusLeitura = false;
		guarda = -1;
	}

	boolean vivo() {
		return hp > 0;
	}

	boolean podeUsar(Golpe g) {
		return g.energia() == null || g.energia() <= energia;
	}

	void ganharEnergia(int quanto) {
		energia = Math.max(0, Math.min(Regras.ENERGIA_MAX, energia + quanto));
	}

	int curar(int quanto) {
		final int antes = hp;
		hp = Math.min(hpMax, hp + Math.max(0, quanto));
		return hp - antes;
	}

	String nome() {
		return especie.nome();
	}

	String id() {
		return especie.id();
	}

	/** Efeitos ativos para mostrar na tela ("Ataque Mágico +20% · 2 ações"...). */
	List<String> efeitosAtivos() {
		final List<String> l = new ArrayList<>();
		if (bonusAtmAcoes > 0)
			l.add("AtM +20% · " + bonusAtmAcoes + (bonusAtmAcoes == 1 ? " ação" : " ações"));
		if (!discordia.isEmpty())
			l.add("Discórdia ×" + discordia.size());
		if (bonusLeitura)
			l.add("Leitura Perfeita");
		return l;
	}

	static boolean concentracao(Golpe g) {
		return "concentracao".equals(g.id()) || "Concentração".equalsIgnoreCase(g.nome());
	}
}
