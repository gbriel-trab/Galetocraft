package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.util.RandomSource;

/** Os chefes no motor de verdade: Vigor de vários, riscos na barra, rodada livre, ajudante, porta fechada e o Vigor dividido. */
class ChefesTest {
	private static final String FORTES = "cocorak+pirococo+cocorvolt";

	private static RedeRinha.Acao golpe(Combatente c) {
		return new RedeRinha.Acao("golpe", c.golpes.indexOf(c.golpes.stream().filter(g -> Rinha.ofensivo(g) && c.podeUsar(g)).findFirst().orElseGet(() -> c.golpes.getLast())), 0, 0, -1);
	}

	/** O golpe de mais dano que este galeto tem contra o adversário de agora. */
	private static Golpe forte(Rinha r) {
		return Comandante.melhor(r, r.meu(), r.adv);
	}

	private static void bater(Cena c) {
		c.eu().energia = 100;
		c.rinha.executar(c.eu(), c.ele(), forte(c.rinha), false, true, 0);
	}

	// ------------------------------------------------------------------ o Vigor

	@Test
	void umGaletoComumNaoMudaNada() {
		final Combatente c = Cena.galeto("taturico");
		assertEquals(c.hpMax, c.vigorDeUm());
		assertEquals(c.hp, c.aguenta(c.hp + 50));
		assertEquals(c.hp - 1, c.podePagar(c.hp + 50));
		assertFalse(c.noRisco());
		assertNull(new Cena("taturico", "vagalo").rinha.chefe);
	}

	@Test
	void oVigorCresceEAsContasEmPorcentagemNao() {
		final Combatente comum = Cena.galeto("vagalo");
		final Cena c = new Cena(FORTES, "vagalo+taturico", Chefes.dono("Hotaru", 4));
		assertEquals(4 * comum.hpMax, c.ele().hpMax);
		assertEquals(c.ele().hpMax, c.ele().hp);
		assertEquals(comum.hpMax, c.ele().vigorDeUm());
		assertEquals("Hotaru", c.ele().nome());
		c.ele().estado = "Queimadura";
		c.fimDaRodada();
		assertEquals(4 * comum.hpMax - (int) Math.ceil(comum.hpMax * Regras.QUEIMADURA_POR_RODADA - 1e-9), c.ele().hp, "a Chamusca conta um galeto só");
	}

	@Test
	void nenhumGolpePassaDeUmRisco() {
		final Cena c = new Cena(FORTES, "vagalo+taturico", Chefes.dono("Hotaru", 4));
		final int risco = c.ele().hpMax / 2;
		c.ele().hp = risco + 3;
		bater(c);
		assertEquals(risco, c.ele().hp, "o golpe para no risco");
		bater(c);
		assertEquals(risco, c.ele().hp, "e nem outro golpe na mesma rodada passa");
		c.ele().estado = "Queimadura";
		assertEquals(0, c.ele().aguenta(40), "nem a Chamusca");
	}

	// ------------------------------------------------------------------ os Donos

	@Test
	void naMetadeEleChamaAjudaEVoltaQuandoOAjudanteCai() {
		final Cena c = new Cena(FORTES, "vagalo+taturico", Chefes.dono("Hotaru", 4));
		final Combatente dono = c.ele();
		assertTrue(c.rinha.chefe.aviso(c.rinha).texto().contains("metade"));
		dono.hp = dono.hpMax / 2 + 1;
		bater(c);
		assertSame(dono, c.ele());
		c.fimDaRodada();
		assertEquals("taturico", c.ele().id(), "o ajudante entrou");
		assertTrue(c.narrou("chama ajuda"));
		assertTrue(c.rinha.chefe.aviso(c.rinha).texto().contains("Hotaru volta"));
		final int guardou = dono.hp;
		c.ele().hp = 1;
		bater(c);
		c.fimDaRodada();
		assertSame(dono, c.ele(), "caiu o ajudante, o dono volta");
		assertEquals(guardou, dono.hp);
		assertTrue(c.narrou("Hotaru volta"));
		assertEquals(0, dono.risco, "agora ele cai");
		assertNull(c.rinha.chefe.aviso(c.rinha));
		dono.hp = 1;
		bater(c);
		assertFalse(dono.vivo());
		c.fimDaRodada();
		assertEquals(Boolean.TRUE, c.rinha.venceu);
	}

	@Test
	void seOJogadorFicaSemNinguemNaoHaAjudante() {
		final Cena c = new Cena("cocorak", "vagalo+taturico", Chefes.dono("Hotaru", 4));
		c.ele().hp = c.ele().hpMax / 2 + 1;
		bater(c);
		c.eu().hp = 0;
		c.fimDaRodada();
		assertEquals(Boolean.FALSE, c.rinha.venceu);
		assertFalse(c.narrou("chama ajuda"));
	}

	// ------------------------------------------------------------------ a Lenda

	@Test
	void aLendaCantaTresVezesEEntreUmCantoEOutroHaUmaRodadaLivre() {
		final Cena c = new Cena("salambrasa+faiscoco", "quetzalcoco", new Chefes.Lenda()); // sem Cocórak: a Fúria dele gasta o próprio Vigor
		final Combatente lenda = c.ele();
		assertEquals("ventania", c.rinha.campo.clima);
		assertEquals((int) Math.ceil(lenda.hpMax * 2 / 3.0 - 1e-9), lenda.risco);
		c.rinha.escolhaAdv = r -> r.adv.golpes.stream().filter(Combatente::concentracao).findFirst().orElseThrow();

		// primeiro risco: o canto da raiz
		lenda.hp = lenda.risco + 1;
		int turno = c.rinha.turno();
		c.rinha.acao(golpe(c.eu()));
		assertEquals(turno + 1, c.rinha.turno());
		assertEquals("santuario_raizes", c.rinha.campo.santuario);
		assertTrue(c.narrou("canta para a terra"));
		assertFalse(c.rinha.chefe.age(), "ela canta: a próxima rodada é livre");
		assertEquals((int) Math.ceil(lenda.hpMax / 3.0 - 1e-9), lenda.risco);
		c.narracao.clear();
		final int meu = c.eu().hp;
		c.rinha.acao(golpe(c.eu()));
		assertTrue(c.narrou("canta e não ataca"));
		assertEquals(meu, c.eu().hp, "na rodada livre ela não bate");
		assertTrue(c.rinha.chefe.age(), "e depois volta a agir");
		c.narracao.clear();
		c.rinha.acao(golpe(c.eu()));
		assertFalse(c.narrou("canta e não ataca"), "a rodada livre é uma só");

		// segundo risco: o canto do céu
		assertEquals(0, lenda.ascensao);
		lenda.hp = lenda.risco + 1;
		c.rinha.acao(golpe(c.eu()));
		assertTrue(c.narrou("canta para o céu"));
		assertTrue(lenda.ascensao > 0);
		assertEquals(0, lenda.risco, "sem mais riscos: agora ela cai");
	}

	@Test
	void oCampoDaLendaFicaAteOutroEntrarNoLugar() {
		final Cena c = new Cena(FORTES, "quetzalcoco", new Chefes.Lenda());
		for (int i = 0; i < 12; i++)
			c.fimDaRodada();
		assertEquals("ventania", c.rinha.campo.clima, "a Ventania dela não passa");
		c.rinha.chamarCampo("santuario_raizes");
		for (int i = 0; i < 12; i++)
			c.fimDaRodada();
		assertEquals("santuario_raizes", c.rinha.campo.santuario, "nem o Santuário");
		c.rinha.campo.invocar("chuva");
		assertEquals("chuva", c.rinha.campo.clima, "mas dá para trocar: é assim que ela enfraquece");
	}

	// ------------------------------------------------------------------ o Wukocó

	@Test
	void oReiLutaEmTresPartes() {
		final Cena c = new Cena("salambrasa+faiscoco", "wukoco", new Chefes.Rei());
		final Combatente rei = c.ele();
		c.rinha.escolhaAdv = r -> r.adv.golpes.stream().filter(Combatente::concentracao).findFirst().orElseThrow();
		assertEquals(25, rei.esquivaExtra(), "na nuvem");
		rei.bastao = 2;
		rei.hp = rei.risco + 1;
		c.rinha.acao(golpe(c.eu()));
		assertTrue(c.narrou("a areia sobe"), "" + c.narracao);
		assertEquals("tempestade_areia", c.rinha.campo.clima);
		assertEquals(0, rei.esquivaExtra(), "desceu da nuvem");
		assertEquals(0, rei.bastao, "o bastão encolheu");
		assertFalse(c.rinha.chefe.age());
		assertTrue(c.rinha.chefe.aviso(c.rinha).texto().contains("rodada livre"));
		c.narracao.clear();
		final int meu = c.eu().hp;
		c.rinha.acao(golpe(c.eu()));
		assertTrue(c.narrou("se gabando"));
		assertEquals(meu, c.eu().hp);
		rei.hp = rei.risco + 1;
		c.rinha.acao(golpe(c.eu()));
		assertTrue(c.narrou("cansou de brincar"));
		assertEquals(Especiais.BASTAO_MAX, rei.bastao);
		c.rinha.acao(golpe(c.eu()));
		c.rinha.escolhaAdv = null;
		assertTrue(c.rinha.chefe.age());
		assertFalse(c.rinha.vaiSeGabar(), "o Rei não para mais");
		assertEquals(0, rei.risco);
	}

	// ------------------------------------------------------------------ a casa

	@Test
	void comAPortaFechadaNinguemEntraEElaNaoAtaca() {
		final Cena c = new Cena(FORTES, "cabacoco", Chefes.casa());
		assertFalse(c.rinha.chefe.aviso(c.rinha).cuidado());
		bater(c);
		assertTrue(c.ele().hp < c.ele().hpMax, "porta aberta: o golpe entra");
		c.fimDaRodada();
		assertTrue(c.rinha.chefe.aviso(c.rinha).cuidado());
		final int dela = c.ele().hp, meu = c.eu().hp;
		bater(c);
		assertEquals(dela, c.ele().hp, "porta fechada: o golpe não entra");
		assertEquals(meu - (int) Math.ceil(c.eu().hpMax * 0.1 - 1e-9), c.eu().hp, "e quem bateu leva a portada");
		assertFalse(c.rinha.chefe.age());
		c.eu().hp = 1;
		bater(c);
		assertEquals(1, c.eu().hp, "a portada não derruba ninguém");
		c.fimDaRodada();
		assertTrue(c.rinha.chefe.age());
	}

	// ------------------------------------------------------------------ o Vigor de todos

	/** O poço mais simples: um número. */
	static final class Pote implements Chefe.Poco {
		double resta, inteiro;

		Pote(double galetos) {
			resta = inteiro = galetos;
		}

		@Override
		public double resta() {
			return resta;
		}

		@Override
		public double inteiro() {
			return inteiro;
		}

		@Override
		public void tirar(double galetos) {
			resta = Math.clamp(resta - galetos, 0, inteiro);
		}
	}

	@Test
	void duasRinhasTiramDoMesmoVigor() {
		final Pote pote = new Pote(4);
		final Cena a = new Cena(FORTES, "frankoco", Chefes.deTodos("Teimoso", 1.5f, 0, pote, p -> {}, () -> 1));
		final Cena b = new Cena("cocorrego+sirenoco", "frankoco", Chefes.deTodos("Teimoso", 1.5f, 0, pote, p -> {}, () -> 1));
		assertEquals(4 * Cena.galeto("frankoco").hpMax, a.ele().hpMax);
		assertFalse(b.rinha.chefe.mudouLaFora());
		a.rinha.acao(golpe(a.eu()));
		final double falta = 4 - pote.resta;
		assertTrue(falta > 0);
		assertEquals(falta, (a.ele().hpMax - a.ele().hp) / a.ele().vigorDeUm(), 1e-6);
		assertTrue(b.rinha.chefe.mudouLaFora());
		assertTrue(b.rinha.chefe.abrir());
		assertEquals(a.ele().hp, b.ele().hp, "a barra desceu aqui também");
		// quem derruba, derruba para todos
		pote.resta = 0.001;
		a.rinha.acao(golpe(a.eu()));
		assertEquals(Boolean.TRUE, a.rinha.venceu);
		assertEquals(0, pote.resta, 1e-9);
		b.rinha.acao(golpe(b.eu()));
		assertEquals(Boolean.TRUE, b.rinha.venceu, "a outra Rinha também venceu");
	}

	@Test
	void chegaMaisGenteEOVigorCresce() {
		final Pote pote = new Pote(2);
		final Cena a = new Cena(FORTES, "frankoco", Chefes.deTodos("Teimoso", 1.5f, 0, pote, p -> {}, () -> 1));
		a.rinha.acao(golpe(a.eu()));
		final double falta = 2 - pote.resta;
		pote.inteiro += 2;
		pote.resta += 2;
		assertTrue(a.rinha.chefe.abrir());
		assertEquals(4 * a.ele().vigorDeUm(), a.ele().hpMax, 0.5);
		assertEquals(4 - falta, a.ele().hp / a.ele().vigorDeUm(), 0.02);
	}

	// ------------------------------------------------------------------ o Nidhárok

	@Test
	void oDevoradorLutaEmTresPartes() {
		final Cena c = new Cena("salambrasa+faiscoco", "nidharok", new Chefes.Abismo());
		final Combatente ele = c.ele();
		assertEquals("gc051o003", c.rinha.escolherGolpeIA().id(), "a primeira parte é do Devorador de Trevas");
		assertTrue(ele.mods.stream().anyMatch(m -> m.dano == 50 && m.recebido == -50), "o couro fechado segura metade do dano");
		c.rinha.escolhaAdv = r -> r.adv.golpes.stream().filter(Combatente::concentracao).findFirst().orElseThrow();
		assertFalse("santuario_sombras".equals(c.rinha.campo.santuario), "a luz só some na segunda parte");
		ele.hp = ele.risco + 1;
		c.rinha.acao(golpe(c.eu()));
		assertTrue(c.narrou("engole a luz"), "" + c.narracao);
		assertEquals("santuario_sombras", c.rinha.campo.santuario);
		assertFalse(c.rinha.chefe.age());
		assertTrue(c.rinha.chefe.aviso(c.rinha).texto().contains("rodada livre"));
		c.narracao.clear();
		final int meu = c.eu().hp;
		c.rinha.acao(golpe(c.eu()));
		assertTrue(c.narrou("toma fôlego e não ataca"));
		assertEquals(meu, c.eu().hp);
		assertTrue(c.rinha.chefe.aviso(c.rinha).cuidado(), "nas sombras é hora de se segurar");
		assertEquals("gc051o004", c.rinha.escolherGolpeIA().id(), "a segunda é da Queda do Abismo");
		ele.hp = ele.risco + 1;
		c.rinha.acao(golpe(c.eu()));
		assertTrue(c.narrou("O peito de"), "" + c.narracao);
		assertEquals(0, ele.risco);
		assertTrue(ele.mods.stream().anyMatch(m -> m.dano == 50 && m.recebido == 50), "de peito aberto ele sofre mais");
		assertFalse(ele.mods.stream().anyMatch(m -> m.recebido < 0), "e o couro não segura mais nada");
		assertEquals("gc051o005", c.rinha.escolherGolpeIA().id(), "e a última é da Ruína Abissal");
		c.rinha.acao(golpe(c.eu()));
		assertTrue(c.rinha.chefe.age());
		assertFalse(c.rinha.chefe.aviso(c.rinha).cuidado(), "de peito aberto é hora de bater");
	}

	/** Encostado no risco, ele não escapa da troca de parte se curando na mesma rodada. */
	@Test
	void noRiscoNemAMordidaDoDevoradorOCura() {
		final Cena c = new Cena("faiscoco+salambrasa", "nidharok", new Chefes.Abismo());
		final Combatente ele = c.ele();
		ele.hp = ele.risco;
		assertEquals(0, ele.curar(50));
		ele.hp = ele.risco + 1;
		assertEquals(20, ele.curar(20), "fora dele, a cura vale");
		ele.hp = ele.risco + 1;
		c.rinha.acao(golpe(c.eu())); // mais rápido, bate primeiro; e ele responde com o Devorador de Trevas
		assertTrue(c.narrou("engole a luz"), "" + c.narracao);
	}

	// ------------------------------------------------------------------ em massa

	/** Centenas de Rinhas contra cada chefe, com três e com cinco de cada lado: todas acabam, e nada sai do lugar. */
	@Test
	void todasAsLutasAcabam() {
		SimuladorRinha.ligarRegistros();
		final var especies = SimuladorRinha.especies();
		IntStream.range(0, 240).parallel().forEach(k -> {
			final RandomSource rnd = RandomSource.create(9000 + k);
			final List<Combatente> meus = new ArrayList<>(), deles = new ArrayList<>();
			final int quantos = k % 2 == 0 ? 3 : 5;
			for (int i = 0; i < quantos; i++)
				meus.add(SimuladorRinha.galeto(especies.get(rnd.nextInt(especies.size())), 80, rnd, null));
			final Chefe chefe = switch (k % 7) {
				case 0 -> new Chefes.Lenda();
				case 1 -> new Chefes.Rei();
				case 2 -> Chefes.casa();
				case 3 -> Chefes.daRuina(3);
				case 4 -> new Chefes.Abismo();
				default -> Chefes.dono("Dono", 3);
			};
			final String lenda = chefe instanceof Chefes.Lenda ? "quetzalcoco" : chefe instanceof Chefes.Rei ? "wukoco" : chefe instanceof Chefes.Abismo ? "nidharok" : null;
			deles.add(SimuladorRinha.galeto(lenda != null ? br.galetocraft.dados.DadosGaletocraft.get().especie(lenda) : especies.get(rnd.nextInt(especies.size())), 80, rnd, null));
			for (int i = 1; i < quantos && lenda == null; i++)
				deles.add(SimuladorRinha.galeto(especies.get(rnd.nextInt(especies.size())), 80, rnd, null));
			final Rinha r = new Rinha(meus, deles, rnd, 0, true, Lingua.PT, null, chefe);
			r.comandante = Comandante.MESTRE;
			r.narracao = new ArrayList<>();
			SimuladorRinha.lutar(r, null, new int[1], true, 400);
			assertNotEquals(null, r.venceu, "a luta " + k + " não acabou: " + r.narracao.subList(Math.max(0, r.narracao.size() - 12), r.narracao.size()));
			for (List<Combatente> l : List.of(meus, deles))
				for (Combatente c : l)
					assertTrue(c.hp >= 0 && c.hp <= c.hpMax, c.id() + " com " + c.hp + " de " + c.hpMax);
			assertTrue(r.narracao.stream().noneMatch(n -> n.contains("chefe.") || n.matches(".*%(\\d\\$)?s.*")), "sobrou texto sem traduzir");
		});
	}
}
