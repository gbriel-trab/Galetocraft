package br.galetocraft.rinha;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Suportes;
import br.galetocraft.galo.Individuo;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.util.RandomSource;

/**
 * Ensaios de Rinha com semente fixa que passam por todas as frases do motor (golpes, passivas, clima, proteções, efeitos
 * ativos e motivos), na língua pedida. A mesma semente dá a mesma luta em qualquer língua: a linha 100 de uma é a linha
 * 100 da outra. Servem ao {@link NarracaoEmInglesTest} e, pelo terminal, para ler tudo o que o motor diz:
 * {@code java ... br.galetocraft.rinha.EnsaiosNarrados EN arquivo.txt}.
 */
final class EnsaiosNarrados {
	private static final List<String> CAMPOS = List.of("ensolarado", "chuva", "ventania", "tempestade_areia", "santuario_raizes", "santuario_raios", "nevasca", "santuario_sombras");
	private static final List<String> ESTADOS = List.of("Queimadura", "Envenenamento", "Afogamento", "Tontura", "Paralisia", "Congelamento");
	private static final List<String> REGIOES = List.of("CABECA", "ASAS", "TRONCO", "PERNAS");
	private static final int[] NIVEIS = { 10, 30, 50 };

	private static final List<ItemDeRinha> LEVAR = java.util.Arrays.stream(ItemDeRinha.values()).filter(i -> i.exclusivo() && i.agrado()).toList();

	private final Lingua lingua;
	/** Recebe o nome do ensaio e o texto. */
	private final BiConsumer<String, String> saida;

	EnsaiosNarrados(Lingua lingua, BiConsumer<String, String> saida) {
		SimuladorRinha.ligarRegistros();
		this.lingua = lingua;
		this.saida = saida;
	}

	/** Todos os ensaios, com esta quantidade de lutas inteiras (três por espécie = cada uma na frente nos níveis 10, 30 e 50). */
	void tudo(int lutas) {
		lutas(lutas);
		golpes();
		passivas();
		trocas();
		motor();
		agrados();
		domino();
		fixos();
	}

	private void linha(String ensaio, String texto) {
		if (texto != null)
			saida.accept(ensaio, texto.replace("\n", "\\n"));
	}

	private static Especie especie(int n) {
		return DadosGaletocraft.get().especie(n);
	}

	private static int especies() {
		return DadosGaletocraft.get().totalEspecies();
	}

	// ------------------------------------------------------------------ lutas inteiras

	/** Lutas até o fim, com escolhas ao acaso: todas as espécies na frente, nos níveis 10, 30 e 50. */
	void lutas(int quantas) {
		for (int n = 0; n < quantas; n++) {
			final RandomSource rnd = RandomSource.create(4200 + n);
			final int nivel = NIVEIS[n % NIVEIS.length], frente = 1 + n / NIVEIS.length % especies();
			final boolean treino = n % 2 == 0;
			final List<Combatente> meus = new ArrayList<>(), deles = new ArrayList<>();
			for (int i = 0; i < 3; i++)
				meus.add(sorteado(i == 0 ? frente : 1 + rnd.nextInt(especies()), nivel, rnd));
			for (int i = 0; i < (treino ? 3 : 1); i++)
				deles.add(sorteado(1 + rnd.nextInt(especies()), nivel, rnd));
			if (n % 4 == 3) // cada um com um dos itens que se acham pelo mundo
				for (int i = 0; i < 3; i++)
					meus.get(i).agrado = LEVAR.get((n / 4 * 3 + i) % LEVAR.size());
			final Rinha r = new Rinha(meus, deles, rnd, n % 4 == 1 ? 90 : 0, treino, lingua);
			r.narracao = new ArrayList<>();
			lutar("luta " + n, r, rnd);
		}
	}

	/** Metade com o kit do jogo, metade com 4 golpes sorteados entre os que ele já aprendeu (e os dos Mestres). */
	private static Combatente sorteado(int numero, int nivel, RandomSource rnd) {
		final Especie e = especie(numero);
		final Individuo ind = Individuo.novo(e, rnd, nivel);
		if (rnd.nextBoolean()) {
			final List<String> podem = new ArrayList<>();
			Aprendizado.get().porNivel(numero).stream().filter(i -> i.nivel() <= nivel).forEach(i -> podem.add(i.id()));
			Aprendizado.get().porMestre(numero).forEach(i -> {
				ind.aprenderComMestre(i.id());
				podem.add(i.id());
			});
			final List<String> quatro = new ArrayList<>();
			while (quatro.size() < 4 && !podem.isEmpty())
				quatro.add(podem.remove(rnd.nextInt(podem.size())));
			ind.escolherGolpes(quatro);
		}
		return new Combatente(e, ind, null);
	}

	private void lutar(String nome, Rinha r, RandomSource rnd) {
		int lidas = 0;
		for (int voltas = 0; r.venceu == null && voltas < 60; voltas++) {
			final List<Integer> reserva = new ArrayList<>();
			for (int i = 0; i < r.meus.size(); i++)
				if (r.meus.get(i) != r.meu() && r.meus.get(i).vivo())
					reserva.add(i);
			final int quem = reserva.isEmpty() ? -1 : reserva.get(rnd.nextInt(reserva.size()));
			if (r.trocaObrigatoria() || quem >= 0 && rnd.nextInt(8) == 0)
				r.acao(new RedeRinha.Acao("troca", quem, 0, 0, 0));
			else {
				final Combatente m = r.meu();
				final List<Golpe> podem = m.golpes.stream().filter(g -> m.podeUsar(g) && r.motivo(g, m) == null).toList();
				r.acao(new RedeRinha.Acao("golpe", m.golpes.indexOf(podem.get(rnd.nextInt(podem.size()))), 1, quem, -1));
			}
			for (; lidas < r.narracao.size(); lidas++)
				linha(nome, r.narracao.get(lidas));
			tela(nome, r);
		}
	}

	/** O que a tela mostra agora: os efeitos ativos dos dois e por que cada golpe não sai. */
	private void tela(String nome, Rinha r) {
		for (Combatente c : List.of(r.meu(), r.adv)) {
			c.efeitosAtivos(lingua).forEach(e -> linha(nome + " efeito", e));
			Especiais.efeitosDoClima(lingua, c, r.campo).forEach(e -> linha(nome + " clima", e));
			c.golpes.forEach(g -> linha(nome + " motivo", r.motivo(g, c)));
		}
	}

	// ------------------------------------------------------------------ cada golpe do jogo

	/** Uma cena curta com o dado na mão (como {@link Cena}, na língua pedida). */
	private final class Palco {
		final String nome;
		final Cena.Dado dado = new Cena.Dado();
		final Rinha r;
		private int lidas;

		Palco(String nome, String meuBando, String bandoDele) {
			this.nome = nome;
			final List<Combatente> meus = new ArrayList<>(), deles = new ArrayList<>();
			for (String e : meuBando.split("\\+"))
				meus.add(Cena.galeto(e));
			for (String e : bandoDele.split("\\+"))
				deles.add(Cena.galeto(e));
			r = new Rinha(meus, deles, dado, 0, true, lingua);
			r.narracao = new ArrayList<>();
			mostrar();
		}

		void mostrar() {
			for (; lidas < r.narracao.size(); lidas++)
				linha(nome, r.narracao.get(lidas));
			tela(nome, r);
		}

		Palco uso(Golpe g) {
			if (g != null && r.meu().vivo() && r.adv.vivo())
				r.executar(r.meu(), r.adv, g, false, true, 0);
			mostrar();
			return this;
		}

		Palco usa(Golpe g) {
			if (g != null && r.meu().vivo() && r.adv.vivo())
				r.executar(r.adv, r.meu(), g, false, false, 0);
			mostrar();
			return this;
		}

		Palco uso(String... ids) {
			for (String id : ids)
				uso(Cena.golpe(id));
			return this;
		}

		Palco usa(String... ids) {
			for (String id : ids)
				usa(Cena.golpe(id));
			return this;
		}

		/** Fim da rodada; quem caiu dá lugar ao primeiro da reserva. */
		Palco rodada() {
			if (r.venceu == null)
				r.fimDaRodada();
			for (int i = 0; r.trocaObrigatoria() && i < r.meus.size(); i++)
				r.acao(new RedeRinha.Acao("troca", i, 0, 0, 0));
			mostrar();
			return this;
		}

		Palco descansar() {
			for (List<Combatente> l : List.of(r.meus, r.advs))
				for (Combatente c : l) {
					c.hp = c.hpMax;
					c.energia = 100;
				}
			return this;
		}
	}

	/** Cada golpe na espécie que o aprende, dos dois lados e em quatro situações. */
	void golpes() {
		int i = 0;
		for (int n = 1; n <= especies(); n++)
			for (Golpe g : golpesDe(n)) {
				final String dono = especie(n).id(), nome = "golpe " + dono + " " + g.id();
				golpe(nome, dono, g, i++);
			}
	}

	private static List<Golpe> golpesDe(int numero) {
		final Map<String, Golpe> l = new LinkedHashMap<>();
		DadosGaletocraft.get().golpes(numero).stream().filter(Golpe::original).forEach(g -> l.put(g.id(), g));
		Stream.concat(Aprendizado.get().porNivel(numero).stream(), Aprendizado.get().porMestre(numero).stream())
				.forEach(it -> l.putIfAbsent(it.id(), Aprendizado.golpe(numero, it)));
		return List.copyOf(l.values());
	}

	private void golpe(String nome, String dono, Golpe g, int i) {
		// ninguém esquiva: usa, apanha, passam duas rodadas, repete e troca
		final Palco a = new Palco(nome + " A", dono + "+taturico+cocorak", "cocorrego+pirococo");
		a.r.meus.get(1).hp /= 2;
		a.r.meus.get(1).estado = ESTADOS.get(i % 5);
		a.r.meus.get(2).hp = 0;
		a.uso(g).usa("garra_afiada").rodada().rodada();
		a.descansar().uso(g).usa("G048").uso("garra_afiada", "G048").rodada().descansar().uso("G094").rodada();
		// toda chance acontece (e quem pode, esquiva)
		final Palco b = new Palco(nome + " B", dono, "taturico+esporoco");
		b.dado.valor = Cena.SEMPRE;
		b.uso(g).rodada().uso(g).usa("garra_afiada").rodada();
		// quem usa está ferido, com um estado e um clima; o alvo, preso, com outro estado e bônus
		final Palco c = new Palco(nome + " C", dono + "+cocorrego", "axococo");
		c.dado.valor = 0.3;
		final String campo = CAMPOS.get(i % CAMPOS.size());
		c.r.campo.invocar(campo);
		c.r.adv.estado = ESTADOS.get(i % 5);
		c.r.adv.preso = 1;
		c.usa("G105", "G042");
		c.r.meu().hp = Math.max(1, c.r.meu().hpMax / 5);
		c.r.meu().estado = ESTADOS.get((i + 2) % 5);
		c.dado.valor = Cena.NUNCA;
		c.uso(g).usa("G085").rodada().uso(g).rodada().rodada();
		// do outro lado
		final Palco d = new Palco(nome + " D", "cocorion+vagalo", dono + "+taturico");
		d.r.advs.get(1).hp /= 3;
		d.usa(g).uso("garra_afiada", "G048").rodada().usa(g).uso("G094").rodada();
	}

	// ------------------------------------------------------------------ passivas e trocas

	void passivas() {
		final Map<Character, String> notas = Map.of('D', "ORIG_ARPEJO", 'R', "ORIG_CONTRAPONTO", 'M', "ORIG_ARIA");
		for (String musica : List.of("DRMRDMDD", "RDMMDRRD", "MDRDRMRR", "DDDRRRMMM", "DRDMRMRMD")) {
			final Palco p = new Palco("melodia " + musica, "sirenoco", "taturico");
			for (char n : musica.toCharArray())
				p.descansar().uso(notas.get(n)).rodada();
			p.descansar().uso("G020");
		}
		// cada espécie leva e dá golpes de todo tipo, com a passiva perto de disparar
		for (int n = 1; n <= especies(); n++) {
			final String e = especie(n).id();
			for (double dado : new double[] { Cena.NUNCA, 0.24, 0.29 }) {
				final Palco p = new Palco("passiva " + e + " " + dado, e + "+taturico", "cocorrego+cocorak");
				p.dado.valor = dado;
				for (String id : List.of("garra_afiada", "G048", "G006", "G076", "crina_poderosa", "G020", "G034"))
					p.descansar().uso(id).usa("G085").rodada();
				p.descansar();
				p.r.meu().hp = p.r.meu().hpMax / 4 + 2;
				p.usa("garra_afiada").usa("G048").uso("concentracao").rodada();
				p.r.meu().hp = 1;
				p.usa("garra_afiada", "garra_afiada").rodada();
				final Palco q = new Palco("passiva dele " + e + " " + dado, "taturico+cocorak", e + "+pirococo");
				q.dado.valor = dado;
				q.r.adv.hp /= 3;
				for (String estado : ESTADOS) {
					q.r.meu().estado = estado;
					q.descansar().usa("crina_poderosa", "G076", "garra_afiada").uso("G085").rodada();
				}
				q.r.adv.hp /= 3;
				q.usa("garra_afiada").rodada().rodada().rodada().rodada();
			}
		}
		final Palco bastao = new Palco("bastao", "wukoco", "taturico");
		for (int i = 0; i < 3; i++)
			bastao.descansar().uso("garra_afiada");
		bastao.descansar().usa("inverno_nos_ossos"); // nenhum estado pega nele
		final Palco ceu = new Palco("ceu", "alvorante", "taturico+cocorrego");
		ceu.uso("garra_afiada").uso("G048").uso("gc027o004").descansar().uso("gc027o005").rodada().descansar().uso("gc027o003").uso("gc027o004", "gc027o004", "G048");
		ceu.r.meu().eclipse = 1;
		ceu.r.adv.hp = 1;
		ceu.uso("garra_afiada").rodada();
		final Palco gelo = new Palco("gelo", "cisnevao", "cocorrego+taturico");
		gelo.uso("G048").rodada().descansar().uso("gc030o005").usa("garra_afiada").uso("inverno_nos_ossos").rodada().descansar().usa("gc030o004").uso("G048").rodada();
		gelo.r.adv.estado = "Congelamento";
		gelo.descansar().uso("G006");
		final Palco ilusao = new Palco("ilusao", "corveu+cocorak", "taturico");
		ilusao.uso("gc031o003").usa("garra_afiada").uso("gc031o003", "garra_afiada").uso("gc031o003").descansar().uso("gc031o005").uso("fumaca_e_espelhos");
		ilusao.dado.valor = 0.8;
		ilusao.usa("garra_afiada", "garra_afiada").uso("truque_trocado").rodada();
		final Palco coroa = new Palco("coroa", "alectarion", "salambrasa+morcegalo");
		coroa.usa("G002").descansar().usa("G002").descansar().usa("G002", "garra_afiada").descansar().uso("gc032o004").uso("gc032o003").descansar();
		coroa.r.meu().adaptado.put(br.galetocraft.dados.Elemento.AGUA, 1);
		coroa.uso("gc032o005").descansar().usa("inverno_nos_ossos").rodada().usa("inverno_nos_ossos").rodada();
		coroa.r.meu().estado = "Congelamento";
		coroa.r.meu().limparEstado();
		coroa.descansar().usa("inverno_nos_ossos"); // o que ele já venceu não pega mais
		final Palco vespera = new Palco("vespera", "vesperon+cocorak", "taturico");
		vespera.uso("gc041o005").descansar().uso("gc041o004").uso("gc041o004").uso("gc041o005").descansar().uso("gc041o003").uso("concentracao").usa("gc041o004"); // e quem não tem asa caída uiva à toa
		final Palco joelhos = new Palco("joelhos", "vesperon", "cocorak");
		joelhos.r.meu().hp = 5;
		joelhos.usa("garra_afiada").uso("garra_afiada").usa("garra_afiada");
		joelhos.r.meu().asa = false; // saiu, curou-se na reserva e voltou: o que ficou é a lembrança de que já aguentou
		joelhos.descansar().rodada();
		final Palco fios = new Palco("fios", "karakanto", "cocorrego");
		fios.uso("gc026o004").uso("G040").descansar().uso("gc026o005").rodada();
		final Palco correntes = new Palco("correntes", "esporacus", "taturico");
		for (int i = 0; i < 4; i++)
			correntes.descansar().uso("garra_afiada");
		correntes.descansar().usa("G142"); // livre, nada o prende
		final Palco brasa = new Palco("brasa", "renacoco", "taturico");
		brasa.uso("gc019o004");
		brasa.r.meu().hp /= 2;
		brasa.uso("garra_afiada").rodada().rodada().rodada().rodada();
		final Palco selo = new Palco("selo", "cabacoco", "cocorrego");
		selo.uso("vulto_na_janela").rodada().rodada().uso("vulto_na_janela").descansar().uso("gc021o005").rodada();
		final Palco subida = new Palco("subida", "quetzalcoco", "taturico");
		for (int i = 0; i < 3; i++)
			subida.descansar().uso("gc023o005").rodada();
		new Palco("desvio", "pirococo", "quetzalcoco").uso("G006").rodada();
		new Palco("trava a concentração", "taturico", "pirococo").usa("concentracao").uso("G136").rodada(); // essa ninguém trava
	}

	/** Toda espécie entra pela reserva: por vontade própria, no lugar de um caído e do outro lado. */
	void trocas() {
		for (int n = 1; n <= especies(); n++) {
			final String e = especie(n).id();
			final Palco p = new Palco("entra " + e, "vagalo+" + e, "espinhoco+" + e);
			p.usa("G055").uso("G085", "G094").rodada().descansar().usa("G094").rodada();
			final Palco c = new Palco("entra no lugar " + e, "taturico+" + e, "taturico+" + e);
			c.uso("G039").usa("G040");
			c.r.meu().hp = c.r.adv.hp = 0;
			c.rodada().uso("garra_afiada").usa("garra_afiada").rodada();
		}
		for (String id : List.of("G056", "G027", "G069", "N018", "cortina_cintilante", "G094", "rele_luminoso")) {
			for (String antes : List.of("", "G042", "G042,G105")) {
				final Palco p = new Palco("troca " + id + " " + antes, "cocorak+cocorrego", "pirococo+taturico");
				p.r.meus.get(1).hp /= 2;
				if (!antes.isEmpty())
					p.uso(antes.split(","));
				p.descansar();
				p.r.meus.get(1).hp /= 2;
				p.uso(id).rodada();
			}
			new Palco("troca sem reserva " + id, "cocorak", "pirococo").uso(id).rodada();
		}
	}

	// ------------------------------------------------------------------ o motor direto, com o que é raro nos dados

	private static JsonObject json(String s) {
		return JsonParser.parseString(s.replace('\'', '"')).getAsJsonObject();
	}

	private static Combatente novo(SuportesTest.Teste t, boolean meu, String especie) {
		final Combatente c = Cena.galeto(especie);
		c.campo = t.campo;
		(meu ? t.meus : t.deles).add(c);
		return c;
	}

	private SuportesTest.Teste contexto() {
		final SuportesTest.Teste t = new SuportesTest.Teste();
		t.lingua = lingua;
		novo(t, true, "pirococo");
		novo(t, true, "taturico");
		novo(t, false, "cocorak");
		novo(t, false, "axococo");
		return t;
	}

	/** Aplica estes efeitos ("Golpe" é o nome do golpe) e mostra as notas. */
	private void aplicar(String nome, SuportesTest.Teste t, String... efeitos) {
		final JsonObject sup = new JsonObject();
		final JsonArray l = new JsonArray();
		for (String e : efeitos)
			l.add(json(e));
		sup.add("efeitos", l);
		linha("motor " + nome + " motivo", MotorSuporte.bloqueio(lingua, sup, t.meus.get(0), t.deles.get(0), t.campo, t.meus));
		MotorSuporte.aplicar(sup, "GX", "Golpe", t.meus.get(0), t.deles.get(0), t);
		notas("motor " + nome, t);
	}

	private void notas(String nome, SuportesTest.Teste t) {
		t.notas.forEach(n -> linha(nome, n));
		t.notas.clear();
		for (List<Combatente> time : List.of(t.meus, t.deles))
			for (Combatente c : time)
				c.efeitosAtivos(lingua).forEach(e -> linha(nome + " efeito", e));
	}

	void motor() {
		motivos();
		for (String estado : ESTADOS) {
			final SuportesTest.Teste t = contexto();
			t.meus.get(0).estado = t.meus.get(1).estado = estado;
			aplicar("bando com " + estado, t, "{'tipo':'cura_estado_bando'}", "{'tipo':'cura_estado_bando'}");
			t.meus.get(0).estado = estado;
			aplicar("passa " + estado, t, "{'tipo':'passa_estado','senao_cura':0.25}", "{'tipo':'passa_estado','senao_cura':0.25}");
		}
		for (String campo : CAMPOS) {
			final SuportesTest.Teste t = contexto();
			aplicar("campo " + campo, t, "{'tipo':'campo','campo':'" + campo + "'}", "{'tipo':'campo','campo':'" + campo + "'}");
			aplicar("dissipa " + campo, t, "{'tipo':'dissipa_campo','limpa_armadilhas':true,'energia':10}", "{'tipo':'dissipa_campo','limpa_armadilhas':true}");
		}
		final SuportesTest.Teste vento = contexto();
		vento.campo.invocar("ventania", Campo.SEM_FIM);
		aplicar("ventania sem fim", vento, "{'tipo':'campo','campo':'ventania'}");

		SuportesTest.Teste t = contexto();
		t.esquiva = true;
		aplicar("esquiva", t, "{'tipo':'estado','estado':'Queimadura'}");
		t = contexto();
		t.meus.get(1).hp = 0;
		aplicar("sacrificio e fenix", t, "{'tipo':'sacrificio','fracao':0.25}", "{'tipo':'ressuscita','custo':0.5,'fracao':0.5}");
		aplicar("ascensao", t, "{'tipo':'ascensao'}", "{'tipo':'ascensao'}", "{'tipo':'ascensao'}");
		t.meus.get(0).energia = 50;
		aplicar("folego", t, "{'tipo':'energia','quanto':20}", "{'tipo':'energia','quanto':-15}", "{'tipo':'energia','alvo':'alvo','quanto':-30}");
		aplicar("redutores", t, "{'tipo':'limpa_redutores'}", "{'tipo':'mod','alvo':'usuario','dano':-25,'ataques':2}", "{'tipo':'limpa_redutores'}");
		aplicar("preso", t, "{'tipo':'prender','rodadas':1}", "{'tipo':'prender','alvo':'usuario','rodadas':3}");
		t.deles.get(0).estado = "Envenenamento";
		aplicar("veneno", t, "{'tipo':'veneno_avanca','estagios':1}");
		aplicar("rouba", t, "{'tipo':'mod','alvo':'alvo','dano':50,'ataques':2}", "{'tipo':'rouba_bonus'}", "{'tipo':'arranca_defesas'}",
				"{'tipo':'mod','alvo':'alvo','recebido':-25,'recebidos':2}", "{'tipo':'arranca_defesas'}");
		aplicar("quem não tem céu", t, "{'tipo':'eclipse_duplo'}");
		aplicar("trava", t, "{'tipo':'mod','alvo':'alvo','trava_golpe':true,'rodadas':2}");
		t.deles.get(0).ultimoGolpe = "G085";
		aplicar("trava de novo", t, "{'tipo':'mod','alvo':'alvo','trava_golpe':true,'rodadas':2}");
		t.deles.get(0).ultimoGolpe = t.deles.get(0).golpes.stream().filter(Combatente::concentracao).findFirst().orElseThrow().id();
		aplicar("trava a Concentração", t, "{'tipo':'mod','alvo':'alvo','trava_golpe':true,'rodadas':2}");
		aplicar("imune a redutores", t, "{'tipo':'mod','alvo':'alvo','imune_reducao':true,'rodadas':3}", "{'tipo':'mod','alvo':'alvo','dano':-25,'ataques':1}");

		t = contexto();
		t.meus.get(1).hp /= 2;
		aplicar("cura do bando", t, "{'tipo':'cura','alvo':'bando','fracao':0.1}", "{'tipo':'cura','alvo':'aliado','fracao':0.25}",
				"{'tipo':'cura','fracao':0.25}");
		t.meus.get(0).hp /= 2;
		aplicar("sem cura", t, "{'tipo':'cura','fracao':0.25}", "{'tipo':'mod','alvo':'usuario','sem_cura':true,'rodadas':3}", "{'tipo':'cura','fracao':0.25}");
		t = contexto();
		aplicar("troca sem bonus", t, "{'tipo':'troca','passa_bonus':true,'cura_entrante':0.25,'mod_entrante':{'dano':25,'ataques':1}}");
		aplicar("troca com um", t, "{'tipo':'mod','alvo':'usuario','dano':50,'ataques':2}", "{'tipo':'troca','passa_bonus':true}");
		aplicar("troca com dois", t, "{'tipo':'mod','alvo':'usuario','dano':50,'ataques':2,'parte':1}",
				"{'tipo':'mod','alvo':'usuario','esquiva':25,'rodadas':1,'parte':2}", "{'tipo':'troca','passa_bonus':true}");
		t.meus.remove(1);
		aplicar("troca sem ninguem", t, "{'tipo':'troca'}");

		armadilhas();
		mira();
	}

	/** O que cada marmita e cada adereço diz quando age. */
	private void agrados() {
		for (ItemDeRinha i : ItemDeRinha.values())
			if (i.agrado()) {
				final SuportesTest.Teste t = contexto();
				final Combatente eu = t.meus.get(0), ele = t.deles.get(0);
				eu.agrado = i;
				Agrados.comer(eu, t);
				if (Agrados.guizo(eu))
					Agrados.tocou(eu, t);
				eu.arremesso = true;
				Agrados.atacou(eu, ele, true, true, false, t);
				Agrados.atacou(ele, eu, true, true, i == ItemDeRinha.MASCARA_DE_BAILE, t);
				Agrados.lenco(eu, "rinha.protegeu.queimadura", t);
				Agrados.pulaArmadilha(eu, "Armadilha", t);
				Agrados.naoPrende(eu, t);
				Agrados.matraca(eu, t.meus, 0, t);
				eu.hp = 1;
				Agrados.cantil(eu, t);
				Agrados.derrubou(eu, t);
				Agrados.cuia(eu, t);
				Agrados.espelho(eu, ele, t);
				Agrados.rodadasDoClima(eu, "chuva", t);
				Agrados.gongo(eu, ele, t);
				Agrados.usou(eu, Cena.golpe("G085"), t);
				if (Agrados.naoDeixa(lingua, eu, Cena.golpe("G011")) != null)
					linha("agrado motivo", Agrados.naoDeixa(lingua, eu, Cena.golpe("G011")));
				if (Agrados.trocaLivre(eu))
					Agrados.girou(eu, t);
				eu.agradoUsos = 0;
				for (ItemDeRinha queda : List.of(ItemDeRinha.BOMBINHAS, ItemDeRinha.CAIXINHA_DE_MUSICA))
					Agrados.aoCair(eu, queda, t);
				Agrados.domino(eu, t);
				eu.musica = eu.gengibre = eu.disco = true;
				eu.efeitosAtivos(lingua).forEach(e -> linha("agrado ativo", e));
				notas("agrado " + i.id, t);
			}
	}

	/** O golpe que passa do Vigor do primeiro e cai no segundo. */
	private void domino() {
		final Combatente eu = Cena.galeto("taturico"), primeiro = Cena.galeto("axococo");
		eu.agrado = ItemDeRinha.DOMINO;
		primeiro.hp = 1;
		final Rinha r = new Rinha(new ArrayList<>(List.of(eu)), new ArrayList<>(List.of(primeiro, Cena.galeto("axococo"))), RandomSource.create(5), 0, true, lingua);
		r.narracao = new ArrayList<>();
		r.executar(eu, primeiro, Cena.golpe("G085"), false, true, 0);
		r.fimDaRodada();
		r.narracao.forEach(n -> linha("domino", n));
	}

	/** Todos os motivos para um golpe não poder ser usado. */
	private void motivos() {
		final SuportesTest.Teste t = contexto();
		final Combatente eu = t.meus.get(0), ele = t.deles.get(0);
		for (String campo : CAMPOS)
			for (String k : List.of("clima", "santuario"))
				motivo(t, "{'exige':{'" + k + "':'" + campo + "'},'efeitos':[]}");
		motivo(t, "{'exige':{'estado_alvo':true},'efeitos':[]}");
		motivo(t, "{'exige':{'bonus_alvo':true},'efeitos':[]}");
		final String fenix = "{'efeitos':[{'tipo':'ressuscita','custo':0.5}]}", brasa = "{'efeitos':[{'tipo':'sacrificio','fracao':0.25}]}";
		motivo(t, fenix);
		motivo(t, brasa);
		t.meus.get(1).hp = 0;
		eu.hp /= 2;
		motivo(t, fenix);
		eu.juramentoUsado = true;
		motivo(t, fenix);
		eu.hp = 1;
		motivo(t, brasa);
		motivo(t, "{'efeitos':[{'tipo':'troca'}]}");
		motivo(t, "{'efeitos':[{'tipo':'em','quem':'reserva','efeitos':[]}]}");
		ele.hp = 0;
	}

	private void motivo(SuportesTest.Teste t, String sup) {
		linha("motor motivo", MotorSuporte.bloqueio(lingua, json(sup), t.meus.get(0), t.deles.get(0), t.campo, t.meus));
	}

	private void armadilhas() {
		for (String lado : List.of("adversario", "proprio"))
			for (String e : List.of("'cura':0.1", "'estado':'Envenenamento'", "'energia':20", "'energia':-20", "'prende':1", "'prende':2", "'dano':0.1",
					"'mod':{'atributos':{'VELOCIDADE':-25},'rodadas':1}")) {
				final SuportesTest.Teste t = contexto();
				final Combatente quem = t.deles.get(0);
				quem.hp /= 2;
				quem.energia = 50;
				MotorSuporte.dispararArmadilha(json("{'tipo':'armadilha','lado':'" + lado + "'," + e + "}"), "Armadilha", "GY", quem, t);
				notas("motor armadilha " + lado + " " + e, t);
			}
	}

	/** As frases da Mira Anatômica (desligada, mas o motor ainda as sabe). */
	private void mira() {
		for (String r : REGIOES) {
			final SuportesTest.Teste t = contexto();
			final Combatente ele = t.deles.get(0), eu = t.meus.get(0);
			aplicar("mira " + r, t, "{'tipo':'expor','regiao':'" + r + "','pressao':30}", "{'tipo':'expor','regiao':'" + r + "','pressao':25}",
					"{'tipo':'romper','minimo':70}", "{'tipo':'romper','minimo':50}", "{'tipo':'romper','minimo':50}", "{'tipo':'expor','regiao':'todas','pressao':60}");
			linha("mira " + r + " rompida", String.valueOf(ele.rompida));
			eu.pressao[Regiao.valueOf(r).ordinal()] = 40;
			aplicar("alivio " + r, t, "{'tipo':'alivio','pressao':20}");
			eu.pressao[Regiao.valueOf(r).ordinal()] = 100;
			eu.rompida = Regiao.valueOf(r).ordinal();
			eu.bonusLeitura = true;
			aplicar("alivio com ruptura " + r, t, "{'tipo':'alivio','pressao':20,'encerra_ruptura':true}");
		}
	}

	// ------------------------------------------------------------------ textos fixos e as partes de cada efeito

	void fixos() {
		for (String id : CAMPOS)
			for (String x : List.of(Campo.nome(lingua, id), Campo.anuncio(lingua, id), Campo.fim(lingua, id), Campo.descricao(lingua, id)))
				linha("campo " + id, x);
		for (Regiao r : Regiao.values())
			for (String x : List.of(r.nome(lingua), r.curto(lingua), r.textoRuptura(lingua), r.textoRupturaCurto(lingua), r.comPreposicao(lingua), r.exposta(lingua),
					r.rompida(lingua)))
				linha("regiao " + r, x);
		// todo bônus, redutor e proteção dos dados
		for (Map.Entry<String, JsonObject> g : Suportes.get().todos().entrySet())
			partes("dados " + g.getKey(), g.getValue());
		for (int n = 1; n <= especies(); n++)
			for (Golpe g : golpesDe(n))
				if (Suportes.get().ataque(g.id()) != null)
					partes("dados " + g.id(), Suportes.get().ataque(g.id()));
		// e cada parte sozinha, com um e com vários de cada contagem
		for (Atributo a : Atributo.values())
			for (int v : new int[] { 25, -25 })
				mod("{'atributos':{'" + a + "':" + v + "}}");
		for (String m : List.of("'esquiva':25", "'esquiva':-10", "'dano':50", "'dano':-25", "'dano':50,'dano_categoria':'fisico'", "'dano':50,'dano_categoria':'magico'",
				"'recebido':25", "'recebido':-25", "'recebido':-25,'recebido_categoria':'fisico'", "'recebido':-25,'recebido_categoria':'magico'",
				"'duplica':true", "'recuo_hp':0.05", "'cura_ao_acertar':0.25", "'espinhos':0.1", "'cura_ao_apanhar':0.1", "'teto_dano':0.25",
				"'age_primeiro':true", "'age_depois':true", "'custo':10", "'custo':-10", "'custo_suporte':-20", "'custo_suporte':20", "'folego_rodada':20",
				"'sem_folego':true", "'imune_estado':'*'", "'bloqueia_estado':'*'", "'bloqueia_estado':'*','devolve_estado':true", "'imune_reducao':true",
				"'cura_rodada':0.1", "'dreno_rodada':0.1", "'sem_cura':true", "'so_ataca':true"))
			mod("{" + m + "}");
		for (String estado : ESTADOS)
			mod("{'imune_estado':'" + estado + "'}");
		for (String campo : CAMPOS)
			mod("{'cura_rodada':0.1,'so_sob':'" + campo + "'}");
		for (String conta : List.of("ataques", "recebidos", "suportes", "rodadas"))
			for (int n = 1; n <= 3; n++)
				mod("{'dano':25,'" + conta + "':" + n + "}");
		final Modificador mira = new Modificador("MIRA", "Mira");
		mira.precisao = 10;
		mira.semGuarda = mira.focoPrecisao = true;
		mira.focoPressao = 15;
		mira.danoAtrasado = 40;
		mira.travaGolpe = "G085";
		linha("mod mira", mira.texto(lingua));
		for (String p : List.of("'fisico':50", "'magico':50", "'fisico':50,'gatilho':'fisico'", "'magico':50,'gatilho':'magico'", "'fisico':50,'magico':50,'devolve':1",
				"'hp_minimo':1,'so_se_derrubar':true", "'fisico':50,'magico':50,'hp_minimo':1,'so_se_derrubar':true", "'fisico':50,'energia':20", "'energia':20,'mod_atacante':{},'mod_proprio':{}"))
			protecao("protecao " + p, new Protecao("GP", "Golpe", json("{" + p + "}")));
		for (String estado : ESTADOS)
			protecao("protecao " + estado, new Protecao("GP", "Golpe", json("{'estado_atacante':'" + estado + "'}")));
	}

	/** Acha cada efeito com texto dentro do golpe (também os que estão dentro de outros). */
	private void partes(String nome, JsonElement e) {
		if (e.isJsonArray())
			e.getAsJsonArray().forEach(x -> partes(nome, x));
		if (!e.isJsonObject())
			return;
		final JsonObject o = e.getAsJsonObject();
		final String tipo = o.has("tipo") ? o.get("tipo").getAsString() : "";
		if ("mod".equals(tipo))
			linha(nome, MotorSuporte.criarMod(o, nome, "Golpe").texto(lingua));
		if ("protecao".equals(tipo))
			protecao(nome, new Protecao(nome, "Golpe", o));
		for (Map.Entry<String, JsonElement> x : o.entrySet()) {
			if (x.getKey().startsWith("mod"))
				linha(nome, MotorSuporte.criarMod(x.getValue().getAsJsonObject(), nome, "Golpe").texto(lingua));
			partes(nome, x.getValue());
		}
	}

	private void mod(String m) {
		linha("mod " + m, MotorSuporte.criarMod(json(m), "GM", "Golpe").texto(lingua));
	}

	private void protecao(String nome, Protecao p) {
		linha(nome, p.texto(lingua));
		linha(nome, p.anuncio(lingua, "Taturico"));
	}

	public static void main(String[] a) throws IOException {
		try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(Path.of(a[1])))) {
			new EnsaiosNarrados(Lingua.valueOf(a[0]), (ensaio, texto) -> w.println(ensaio + "|" + texto)).tudo(360);
		}
	}
}
