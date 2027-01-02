package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import org.jspecify.annotations.Nullable;

/** Um galeto dentro da Rinha: HP, energia, estado negativo, bônus e redutores temporários. */
final class Combatente {
	final Especie especie;
	final Individuo individuo;
	/** null para o selvagem. */
	final EquipeTreinador.Guardado guardado;
	/** Nome de guerra ("#teimoso" ou o que o jogador escreveu); "" sem apelido. O do rival é posto ao começar a Rinha. */
	String apelido;
	/**
	 * Golpes equipados: Concentração fixa + os 4 escolhidos na tela de golpes (ou, sem escolha, os 4 de nível mais
	 * alto que ele já aprendeu pela grade oficial v1261). Espécie sem grade no banco usa os 5 originais.
	 */
	final List<Golpe> golpes;
	/** Só o Angu Reforçado muda (para mais, ao ser comido). */
	int hpMax;
	int hp;
	/** Quantos galetos vale o Vigor dele: 1, ou mais num {@link Chefe}. */
	double vezes = 1;
	/** Quanto do dano dele vale (1 = todo): o atrevido da estreia bate de leve, para a primeira luta ser de aprender. */
	double forca = 1;
	/** O risco da barra em que o Vigor de um chefe para: nenhum golpe passa dele (0 = não há risco). */
	int risco;
	/** Quantas vezes maior ele é desenhado, e o nome que ele tem no lugar do da espécie (null = o dela). */
	float tamanho = 1;
	/** A coroa de um chefão: 1 de bronze, 2 de prata, 3 de ouro (0 = nenhuma). */
	int coroa;
	@Nullable String nomeProprio;
	int energia = Regras.ENERGIA_MAX;
	/** Com quanto fôlego ele entra em campo (o mote Meio fôlego muda). */
	int folegoAoEntrar = Regras.ENERGIA_MAX;
	boolean entrouEmCampo;

	/** Estado negativo (no máximo 1; continua depois das trocas): "Queimadura", "Envenenamento"...; null = nenhum. */
	String estado;
	/** Rodadas em que ele não congela de novo, depois de descongelar (continua depois das trocas). */
	int semCongelar;
	/** Quantas vezes o veneno já causou dano (10% → 20% → 30%, um degrau a cada duas). */
	int ocorrenciasVeneno;
	/** Chama Reencarnada (Pirococó): renasce uma vez por Rinha. */
	boolean renasceu;
	/** A passiva dele acabou de agir: o próximo passo da linha do tempo mostra o nome dela, na fita debaixo do cartão dele. */
	boolean passivaAgiu;

	// ---- marmita e adereço (Agrados) ----
	/** O que ele leva para esta Rinha (null = nada, ou aqui não vale). */
	@Nullable ItemDeRinha agrado;
	/** A marmita já foi comida? Quantas vezes o agrado já agiu nesta Rinha. */
	boolean comeu;
	int agradoUsos;
	/** Vigor que veio de um item: não conta para virada nem para vencer com folga. */
	int vigorDeComida;
	/** Taiko: quantos ataques ele já fez nesta Rinha. Antolhos: o único golpe que ele usa até sair de campo (null = ainda não escolheu). */
	int batidas;
	@Nullable String soEste;
	/** Bumerangue: o próximo ataque vai e volta. Caixinha de Música: alguém caiu tocando, e o próximo ataque dele sai no Embalo. */
	boolean arremesso, musica;
	/** Gengibre: o próximo golpe sai de graça. Disco Riscado: ele vai repetir o último golpe. */
	boolean gengibre, disco;
	/** O que ele leva mexeu neste ataque (a figura salta quando o golpe bate); o Fôlego estava cheio antes de pagar o golpe. */
	boolean agradoBateu, folegoCheio;
	/** O estado ruim de agora é culpa dele mesmo: o Espelho de Obsidiana não tem a quem devolver. */
	boolean porContaPropria;
	/** A queda dele já foi contada (volta atrás se os Sais de Cheiro o acordam). */
	boolean caiu;

	// ---- golpes de suporte e campo ----
	/** O clima e o santuário da Rinha (o mesmo objeto para todos os combatentes; null fora de uma Rinha). */
	Campo campo;
	/** Bônus e redutores deixados pelos golpes. */
	final List<Modificador> mods = new ArrayList<>();
	/** Proteções contra o próximo golpe recebido. */
	final List<Protecao> protecoes = new ArrayList<>();
	/** Preso: rodadas em que não troca por vontade própria nem esquiva (a rodada em que foi preso não conta). */
	int preso;
	boolean presoNovo;
	/** Escudo que absorve dano direto e as rodadas que ele dura (0 rodadas = até quebrar). */
	int escudo, escudoRodadas;
	/** Marcas deixadas pelo adversário → rodadas que faltam. */
	final java.util.Map<String, Integer> marcas = new java.util.LinkedHashMap<>();

	// ---- memória da luta ----
	/** Último golpe usado (id), o elemento dele, a categoria ("fisico", "magico", "suporte") e os usos seguidos antes deste. */
	String ultimoGolpe, ultimoElemento, ultimaCategoria;
	int seguidos;
	/** Fôlego gasto no golpe desta ação (0 fora dela) e ações desde que entrou em campo (Choque de Ombros). */
	int folegoGasto, acoesEmCampo;
	/** Usou um golpe de apoio e ainda não agiu de novo ({@link Regras#RESGUARDO}). */
	boolean resguardado;
	/** Desde a última ação própria: levou um golpe; recuperou Vigor (a cura da última ação de suporte também conta). */
	boolean atingidoDesdeAcao, curadoDesdeAcao;
	private boolean curadoNestaAcao;
	/** Já teve a vez dele nesta rodada (Avalanche); o último ataque do adversário não acertou nele (Carta na Manga). */
	boolean jaAgiu, escapou;
	/** Entrou no lugar de um caído nesta rodada: o fim da rodada ainda não mexe com ele. */
	boolean chegouAgora;

	// ---- passivas (Rinha, Passivas, Especiais e Novatos) ----
	/** Dançarino dos Ventos (Cocórion): esquivou, o próximo ataque causa +50%. */
	boolean bonusDanca;
	/** Cocórrego: o dano guardado na maré. Cocórvolt: as nuvens juntadas. */
	int mare, nuvens;
	/** Sirenocó: as notas diferentes que já tocou (D, R, M) e se o golpe de agora gastou o Eco Submerso. */
	String partitura = "";
	boolean usouEco;
	/** Ouviu a melodia da Sirenocó inteira: perde a próxima vez. */
	boolean encantado;
	/** Quetzalcocó: usos da Ascensão. Wukocó: o tamanho do bastão (0 a 2), e se ele já se exibiu com o bastão no máximo. */
	int ascensao, bastao;
	boolean seGabou;
	/** Renacocó: chamas que ainda não queimou nesta Rinha (cada uma aquece o mais ferido do Bando no fim de uma rodada). */
	int chamas = 3;
	/** Uma vez por Rinha: Juramento da Fênix, o remendo do Frankocó, a Ventania do Quetzalcocó e o Osso Duro. */
	boolean juramentoUsado, remendoUsado, ventaniaInvocada, ossoUsado;
	/** Já entrou em campo nesta Rinha: dali em diante ele é chamado pelo nome curto. */
	boolean jaEntrou;
	/** Categoria do último golpe que levou. */
	String ultimoTipoRecebido;
	/** Alvorante: o que já está no céu, por quantos ataques o Eclipse Total ainda vale (0 = não veio) e se o próximo vale por dois (Sol Parado). */
	boolean sol, lua, eclipseDuplo;
	int eclipse;
	/** Uma ilusão está no lugar dele: o próximo golpe acerta nela. O Corvéu só ganha a da passiva na primeira entrada. */
	boolean ilusao, estreouIlusao;
	/** Vésperon: a asa caída está acordada (até sair de campo), e se ele já aguentou de joelhos nesta Rinha. */
	boolean asa, ajoelhou;
	/** Kintsugema: emendas de ouro (0 a 5) e se a próxima vale por duas (Guarda de Porcelana). */
	int emendas;
	boolean emendaDupla;
	/** Alectarion: quantas vezes já se adaptou a cada elemento (0 a 2), os estados negativos que não pegam mais e se já sofreu o de agora. */
	final java.util.Map<Elemento, Integer> adaptado = new java.util.EnumMap<>(Elemento.class);
	final java.util.Set<String> estadosVencidos = new java.util.LinkedHashSet<>();
	boolean sofreuEstado;
	/** Torcida: este golpe está embalado (+50%, age primeiro, sem esquiva). */
	boolean embalado;
	/** Valor da torcida do lado deste galeto na ação atual (−1 = o lado não tem torcida, como o indomado). */
	int torcida = -1;

	/** Tetos da soma dos golpes: dano causado de −50% a +100%; recebido de −50% a +50%; Agilidade de −50% a +100%; esquiva 75%. */
	static final int TETO_BONUS = 100, PISO_REDUCAO = -50, TETO_DANO = 100, PISO_DANO = -50, TETO_RECEBIDO = 50, PISO_RECEBIDO = -50,
			TETO_ESQUIVA = 75, PISO_PRECISAO = -60;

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
	/** Com quanto Vigor ele chegou à Rinha. */
	int chegou;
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
		this.apelido = guardado == null ? "" : guardado.memoria().apelido();
		final List<Golpe> daGrade = br.galetocraft.dados.Aprendizado.get().equipados(especie.numero(), individuo);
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
		this.hp = chegou = hpMax;
	}

	/** Entra na Rinha com o Vigor que trouxe da última ({@link br.galetocraft.cura.Saude}), em %. */
	Combatente cansado(int vigor) {
		hp = chegou = Math.max(1, (int) Math.ceil(hpMax * vigor / 100.0));
		return this;
	}

	/** O galeto de um adversário também pode ter nome de guerra (o do jogador já vem da memória dele). */
	Combatente comApelido(String nome) {
		this.apelido = nome;
		return this;
	}

	/** O Vigor dele passa a valer tantos galetos, e fica cheio. */
	Combatente comVigorDe(double galetos) {
		final double um = vigorDeUm();
		vezes = galetos;
		hpMax = hp = chegou = (int) Math.round(um * galetos);
		return this;
	}

	/** O Vigor de um galeto só. É dele que saem as contas em porcentagem: com o Vigor inteiro de um chefe, um golpe só resolveria. */
	double vigorDeUm() {
		return hpMax / vezes;
	}

	/** Quanto disto ele perde de verdade: o Vigor não desce de zero, nem o de um chefe passa do risco. */
	int aguenta(int perda) {
		return Math.max(0, Math.min(hp - risco, perda));
	}

	/** O mesmo quando é ele que paga (um golpe caro, um tranco): por conta própria ninguém cai. */
	int podePagar(int preco) {
		return Math.max(0, Math.min(hp - Math.max(1, risco), preco));
	}

	/** O Vigor chegou no risco: a luta vai mudar, e até lá nada mais o fere, nem o cura. */
	boolean noRisco() {
		return risco > 0 && hp <= risco;
	}

	/** Atributo base pelo nível, sem modificadores. */
	int atr(Atributo a) {
		return individuo.atributo(especie, a);
	}

	/** Atributo com os bônus e redutores dos golpes, a defesa do clima, a passiva e o Choque. */
	int atrEfetivo(Atributo a) {
		return atrEfetivo(a, false);
	}

	/** Com {@code semBonus}, os bônus dos golpes não contam (a Lança de Obsidiana atravessa os de defesa). */
	int atrEfetivo(Atributo a, boolean semBonus) {
		double v = atr(a);
		double soma = Agrados.bonus(this, a);
		for (Modificador m : mods) {
			final int p = m.pct.getOrDefault(a, 0);
			soma += semBonus ? Math.min(0, p) : p;
		}
		v *= 1 + Math.max(PISO_REDUCAO, Math.min(TETO_BONUS, soma)) / 100.0;
		// campo: Ventania dá +10% DfM aos galetos de Ar; Tempestade de Areia, +10% DfF aos de Terra
		if (campo != null)
			v *= 1 + campo.bonusAtributo(especie, a);
		v *= Especiais.fatorAtributo(this, a);
		final Regiao r = Regiao.de(rompida);
		if (r != null)
			for (Atributo af : r.afetados)
				if (af == a)
					v *= 1 + r.deltaRuptura;
		if (a == Atributo.VELOCIDADE && "Paralisia".equals(estado))
			v *= 1 - Regras.PARALISIA_VELOCIDADE;
		if (a == Atributo.VELOCIDADE && Novatos.naLaca(this))
			v *= 1 - Novatos.LACA_VELOCIDADE;
		return (int) Math.max(1, Math.round(v));
	}

	/** Entrou em campo: fôlego cheio e memória limpa. */
	void entrar() {
		entrouEmCampo = true;
		energia = folegoAoEntrar;
		estadosVencidos.clear(); // o estado curado no banco não ensina nada
		ultimoGolpe = ultimoElemento = ultimaCategoria = ultimoTipoRecebido = null;
		seguidos = acoesEmCampo = 0;
		resguardado = false;
		atingidoDesdeAcao = curadoDesdeAcao = curadoNestaAcao = jaAgiu = escapou = false;
		soEste = null;
		arremesso = agrado == ItemDeRinha.BUMERANGUE;
	}

	/** Entre duas lutas seguidas: o fôlego volta, e o estado negativo e a pressão passam. O Vigor fica como está. */
	void respirar() {
		energia = Math.max(energia, folegoAoEntrar);
		estado = null;
		ocorrenciasVeneno = semCongelar = preso = 0;
		presoNovo = encantado = false; // quem o prendia ou encantava já caiu
		java.util.Arrays.fill(pressao, 0);
		rompida = -1;
		rupturaRestante = 0;
		finalizador = false;
	}

	/** O estado negativo passa. Quem estava congelado não congela de novo por 3 rodadas (a de agora não conta). */
	void limparEstado() {
		if ("Congelamento".equals(estado))
			semCongelar = Regras.CONGELAMENTO_DE_NOVO + 1;
		Novatos.venceuEstado(this);
		estado = null;
	}

	/** Começo de uma ação própria. */
	void comecarAcao() {
		curadoNestaAcao = false;
	}

	/** O golpe saiu: guarda para "uso seguido", "não repete", combos de elemento e Silêncio do Selo. */
	void lembrarGolpe(Golpe g) {
		seguidos = g.id().equals(ultimoGolpe) ? seguidos + 1 : 0;
		ultimoGolpe = g.id();
		ultimaCategoria = g.categoria();
	}

	/** Fim de uma ação própria. A cura feita por um suporte ainda vale para o próximo golpe (Estalo das Brânquias). */
	void contarAcao(boolean foiAtaque) {
		curadoDesdeAcao = curadoNestaAcao && !foiAtaque;
		atingidoDesdeAcao = false;
		acoesEmCampo++;
	}

	/** Aplica um bônus ou redutor; o do mesmo golpe é renovado. Devolve false se o galeto ignora redutores (Seiva de Ferro). */
	boolean aplicarMod(Modificador novo) {
		if (novo.reducao() && !novo.bonus() && mods.stream().anyMatch(m -> m.imuneReducao))
			return false;
		mods.removeIf(m -> m.fonte.equals(novo.fonte));
		mods.add(novo);
		return true;
	}

	private static boolean vale(String categoria, boolean fisico) {
		return categoria == null || categoria.equals(fisico ? "fisico" : "magico");
	}

	/** Os efeitos que contam "próximos ataques" e valem neste. */
	List<Modificador> contamAtaque(boolean fisico) {
		return mods.stream().filter(m -> m.ataques > 0 && vale(m.danoCategoria, fisico)).toList();
	}

	/** Os efeitos que contam "próximos golpes recebidos" e valem neste. */
	List<Modificador> contamRecebido(boolean fisico) {
		return mods.stream().filter(m -> m.recebidos > 0 && vale(m.recebidoCategoria, fisico)).toList();
	}

	/** Gasta uma contagem destes efeitos; os que chegam a zero somem. */
	void gastar(List<Modificador> usados) {
		for (Modificador m : usados) {
			if (m.ataques > 0)
				m.ataques--;
			else if (m.recebidos > 0)
				m.recebidos--;
			else if (m.suportes > 0)
				m.suportes--;
			if (m.permanente())
				mods.remove(m);
		}
	}

	/** A melhor proteção contra um golpe físico ou mágico, ou null (as que só seguram nocaute ficam em {@link #salvaVidas}). */
	Protecao protecaoPara(boolean fisico) {
		Protecao melhor = null;
		for (Protecao p : protecoes)
			if (!p.soReacao() && !p.soSeDerrubar && p.cobre(fisico)
					&& (melhor == null || p.reducao(fisico) > melhor.reducao(fisico)
							|| p.reducao(fisico) == melhor.reducao(fisico) && p.devolve > melhor.devolve))
				melhor = p;
		return melhor;
	}

	/** Asas da Vigília: a proteção que segura um golpe que derrubaria. */
	Protecao salvaVidas(boolean fisico) {
		return protecoes.stream().filter(p -> p.soSeDerrubar && p.cobre(fisico)).findFirst().orElse(null);
	}

	/** As reações armadas que este golpe dispara, já gastas (Ímã de Retenção). */
	List<Protecao> gastarReacoes(boolean fisico) {
		final List<Protecao> l = protecoes.stream().filter(p -> p.soReacao() && p.cobre(fisico)).toList();
		protecoes.removeAll(l);
		return l;
	}

	/** Preso, não esquiva. */
	boolean semEsquiva() {
		return preso > 0;
	}

	/** Pontos percentuais de esquiva somados aos 5–10% de todo galeto. */
	int esquivaExtra() {
		int s = Passivas.esquiva(this);
		for (Modificador m : mods)
			s += m.esquiva;
		return s;
	}

	/** % no dano dos ataques físicos ou mágicos deste galeto, com teto e piso. */
	int danoCausado(boolean fisico) {
		int s = 0;
		for (Modificador m : mods)
			if (vale(m.danoCategoria, fisico))
				s += m.dano;
		return Math.max(PISO_DANO, Math.min(TETO_DANO, s));
	}

	/** % no dano que este galeto recebe de um golpe físico ou mágico; {@code semDefesa} ignora as reduções. */
	int danoRecebido(boolean fisico, boolean semDefesa) {
		int s = 0;
		for (Modificador m : mods)
			if (vale(m.recebidoCategoria, fisico))
				s += semDefesa ? Math.max(0, m.recebido) : m.recebido;
		return Math.max(PISO_RECEBIDO, Math.min(TETO_RECEBIDO, s));
	}

	/** Fivelas de Reserva: a maior fração do Vigor que um golpe pode tirar (0 = sem limite). */
	double tetoDano() {
		return mods.stream().filter(m -> m.tetoDano > 0).mapToDouble(m -> m.tetoDano).min().orElse(0);
	}

	/** Quanto a chance de acertar muda, em % (Fumaça e Espelhos). */
	int precisaoExtra() {
		int s = 0;
		for (Modificador m : mods)
			s += m.precisao;
		return Math.max(PISO_PRECISAO, s);
	}

	boolean semGuarda() {
		return mods.stream().anyMatch(m -> m.semGuarda);
	}

	boolean focoPrecisao() {
		return mods.stream().anyMatch(m -> m.focoPrecisao);
	}

	int focoPressao() {
		int s = 0;
		for (Modificador m : mods)
			s += m.focoPressao;
		return s;
	}

	/** Imune a este estado agora (Redoma de Orvalho: todos; Manto da Fornalha: Chamusca)? Devolve o efeito, ou null. */
	Modificador imuneA(String estado) {
		for (Modificador m : mods)
			if (m.imuneEstado != null && ("*".equals(m.imuneEstado) || m.imuneEstado.equals(estado)))
				return m;
		return null;
	}

	/** Ao sair de campo, tudo o que é da luta some; ficam o Vigor, o estado negativo e o que vale uma vez por Rinha. */
	void sairDeCampo() {
		mods.clear();
		protecoes.clear();
		marcas.clear();
		escudo = escudoRodadas = preso = 0;
		presoNovo = false;
		Especiais.sairDeCampo(this);
		Passivas.sairDeCampo(this);
		Novatos.sairDeCampo(this);
		passivaAgiu = encantado = false;
		embalado = arremesso = musica = gengibre = disco = false;
		soEste = null;
		atingidoDesdeAcao = curadoDesdeAcao = curadoNestaAcao = false;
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
		return custo(g) <= energia;
	}

	/** Fôlego que o golpe gasta agora: nada, com o Gengibre na boca. */
	int custo(Golpe g) {
		return gengibre ? 0 : preco(g);
	}

	/** O preço do golpe, mesmo quando ele sai de graça (o Estouro de Magma ainda bate com tudo). */
	int preco(Golpe g) {
		int c = g.energia() == null ? 0 : g.energia();
		if (!Rinha.ofensivo(g)) {
			for (Modificador m : mods)
				c += m.custoSuporte;
			return Math.max(0, c);
		}
		final var regras = br.galetocraft.dados.Suportes.get().ataque(g.id());
		// Colisão de Pedreira: mais barata abaixo da metade do Vigor
		if (regras != null && regras.has("barato_ferido") && hp < hpMax * 0.5)
			c = Math.min(c, regras.get("barato_ferido").getAsInt());
		final boolean fisico = "fisico".equals(g.categoria());
		for (Modificador m : mods)
			if (vale(m.danoCategoria, fisico))
				c += m.custo;
		c = Math.max(0, c);
		// Estouro de Magma: gasta tudo o que tiver
		return regras != null && regras.has("gasta_tudo") ? Math.max(c, energia) : c;
	}

	/** Cura do próximo ataque que acertar (Pacto da Retomada): devolve o maior efeito e gasta todos (null = nenhum). */
	Modificador gastarCuraAoAcertar() {
		final Modificador maior = mods.stream().filter(m -> m.curaAoAcertar > 0).max(java.util.Comparator.comparingDouble(m -> m.curaAoAcertar)).orElse(null);
		mods.removeIf(m -> m.curaAoAcertar > 0);
		return maior;
	}

	void ganharEnergia(int quanto) {
		energia = Math.max(0, Math.min(Regras.ENERGIA_MAX, energia + quanto));
	}

	/** Nenhuma cura funciona nele agora: um golpe cortou, ou a asa do Vésperon acordou. */
	boolean nadaCura() {
		return asa || mods.stream().anyMatch(m -> m.semCura);
	}

	int curar(int quanto) {
		if (noRisco() || mods.stream().anyMatch(m -> m.semCura))
			return 0;
		final int antes = hp;
		hp = Math.min(hpMax, hp + Math.max(0, Especiais.curaRecebida(this, quanto)));
		if (hp > antes)
			curadoDesdeAcao = curadoNestaAcao = true;
		return hp - antes;
	}

	String nome() {
		return nomeProprio != null ? nomeProprio : br.galetocraft.captura.Apelidos.chamado(id(), apelido);
	}

	String id() {
		return especie.id();
	}

	/** A passiva dele é esta? */
	boolean tem(String passiva) {
		return passiva.equals(especie.passivaId());
	}

	/** Com o nome de guerra ("Taturico, o Teimoso"), se ele tem um. */
	String nomeCompleto(br.galetocraft.texto.Textos.Lingua lingua) {
		return nomeProprio != null ? nomeProprio : br.galetocraft.captura.Apelidos.nome(lingua, id(), individuo, apelido);
	}

	/** Efeitos ativos para mostrar na tela ("Véu de Maré: recebe −25% de dano mágico · até sair de campo"...). */
	List<String> efeitosAtivos(Lingua lingua) {
		final List<String> l = new ArrayList<>();
		if (preso > 0)
			l.add(Textos.em(lingua, "motor.ativo.preso") + " · " + Modificador.porRodadas(lingua, preso));
		if (resguardado)
			l.add(Textos.em(lingua, "motor.ativo.resguardo"));
		for (Modificador m : mods)
			l.add(m.texto(lingua));
		for (Protecao p : protecoes)
			l.add(p.texto(lingua));
		Especiais.efeitosAtivos(lingua, this, l);
		Passivas.efeitosAtivos(lingua, this, l);
		Novatos.efeitosAtivos(lingua, this, l);
		Agrados.efeitosAtivos(lingua, this, l);
		if (bonusLeitura)
			l.add(Textos.em(lingua, "motor.ativo.leitura"));
		return l;
	}

	static boolean concentracao(Golpe g) {
		return "concentracao".equals(g.id()) || "Concentração".equalsIgnoreCase(g.nome());
	}
}
