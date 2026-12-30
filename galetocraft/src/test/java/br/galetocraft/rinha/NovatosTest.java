package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.dados.Suportes;

/** As passivas e os golpes exclusivos de #025 a #032 e do #041, o Congelamento na Rinha de ensaio; e, no fim, a fita com o nome da passiva em todas as espécies. */
class NovatosTest {
	private static final String BASICO = "garra_afiada", MAGICO = "G048"; // Garra Afiada e Grão de Pedra: 0 de fôlego
	private static final String PRENDE = "G142";

	/** Golpes físicos de um acerto só: Espora Incandescente, Cauda de Ressaca, Lança de Obsidiana, Espora de Cobre e Ferrão de Trepadeira. */
	private static final String FOGO = "G002", AGUA = "G016", TERRA = "G047", RAIO = "G072", PLANTA = "G030";

	private static double razao(Cena sem, Cena com, String golpe) {
		return com.uso(golpe) / (double) sem.uso(golpe);
	}

	// ---------------------------------------------------------------- Garnaparte

	@Test
	void oImperadorCresceDianteDosMaisPesados() {
		final Cena leve = new Cena("garnaparte", "cocorion"); // 3,8 kg contra os 4 dele
		leve.uso(BASICO);
		assertFalse(leve.narrou("Complexo de Imperador"));
		final Cena maior = new Cena("garnaparte", "pirococo"); // 5,8 kg
		maior.uso(BASICO);
		assertTrue(maior.narrou("Complexo de Imperador +25%"), "" + maior.narracao);
		final Cena dobro = new Cena("garnaparte", "cocorrego"); // 8 kg: o dobro certinho
		dobro.uso(MAGICO);
		assertTrue(dobro.narrou("Complexo de Imperador +50%"), "" + dobro.narracao);
	}

	@Test
	void avanteContaQuemEstaDePe() {
		final Cena so = new Cena("garnaparte", "cocorak"), com = new Cena("garnaparte+taturico+vagalo", "cocorak");
		assertEquals(1.2, razao(so, com, "gc025o005"), 0.05);
		final Cena caidos = new Cena("garnaparte+taturico+vagalo", "cocorak");
		caidos.meus.get(1).hp = caidos.meus.get(2).hp = 0;
		assertEquals(1, razao(new Cena("garnaparte", "cocorak"), caidos, "gc025o005"), 1e-9);
	}

	// ---------------------------------------------------------------- Karakanto

	@Test
	void aLacaEnvenenaQuemBateComOCorpo() {
		final Cena c = new Cena("karakanto", "cocorak");
		c.dado.valor = 0.26;
		c.usa(BASICO);
		assertNull(c.ele().estado, "um em quatro");
		c.dado.valor = 0.24;
		c.usa(MAGICO);
		assertNull(c.ele().estado, "o golpe mágico não encosta nele");
		c.usa(BASICO);
		assertEquals("Envenenamento", c.ele().estado);
		c.eu().passivaAgiu = false;
		c.usa(BASICO);
		assertFalse(c.eu().passivaAgiu, "quem já está com um estado não pega outro");
	}

	@Test
	void envenenadoPerdeAgilidadeSoComOKarakantoEmCampo() {
		final Cena c = new Cena("karakanto+taturico", "cocorak");
		final int inteira = c.ele().atrEfetivo(Atributo.VELOCIDADE);
		c.ele().estado = "Envenenamento";
		assertEquals(inteira * 0.75, c.ele().atrEfetivo(Atributo.VELOCIDADE), 1);
		assertEquals(50, MotorSuporte.danoExtra(Cena.golpe("lasca_de_gelo"), c.eu(), c.ele(), c.rinha.campo), "conta como Agilidade perdida");
		c.uso("G094"); // Troca Ensaiada
		assertEquals("taturico", c.eu().id());
		assertEquals(inteira, c.ele().atrEfetivo(Atributo.VELOCIDADE));
	}

	@Test
	void oFerraoGaranteVenenoEmQuemEMenosAgil() {
		final Cena lento = new Cena("karakanto", "taturico"), agil = new Cena("karakanto", "cocorion");
		lento.uso("gc026o003");
		assertEquals("Envenenamento", lento.ele().estado);
		agil.uso("gc026o003");
		assertNull(agil.ele().estado, "nos mais ágeis é metade das vezes");
		agil.dado.valor = 0.49;
		agil.uso("gc026o003");
		assertEquals("Envenenamento", agil.ele().estado);
	}

	@Test
	void oAtoFinalDisparaTudoOQueEstaArmado() {
		final Cena c = new Cena("karakanto", "cocorrego");
		final int inteira = c.ele().atrEfetivo(Atributo.VELOCIDADE);
		c.uso("gc026o004"); // Teatro de Fios
		c.uso("G040"); // Armadilha de Pólen
		c.descansar();
		c.uso("gc026o005");
		assertEquals("Envenenamento", c.ele().estado);
		assertEquals(inteira * 0.5 * 0.75, c.ele().atrEfetivo(Atributo.VELOCIDADE), 2);
		c.ele().estado = null;
		c.ele().mods.clear();
		c.narracao.clear();
		c.descansar();
		c.uso("gc026o005"); // a segunda carga de cada uma
		assertEquals("Envenenamento", c.ele().estado);
		c.ele().estado = null;
		c.descansar();
		c.uso("gc026o005");
		assertNull(c.ele().estado, "acabaram as cargas");
	}

	// ---------------------------------------------------------------- Alvorante

	@Test
	void solELuaTrazemOEclipse() {
		final Cena c = new Cena("alvorante", "cocorrego");
		assertTrue(c.eu().lua && !c.eu().sol, "entra com a Lua no céu");
		c.uso(MAGICO);
		assertEquals(0, c.eu().eclipse, "outro mágico não acende o Sol");
		c.eu().energia = 30;
		c.uso(BASICO);
		assertEquals(1, c.eu().eclipse);
		assertTrue(c.narrou("40 de fôlego"), "" + c.narracao);
		assertFalse(c.narrou("Eclipse Total +100%"), "o que traz o Eclipse ainda bate normal");
		final Cena sem = new Cena("alvorante", "cocorrego");
		c.descansar();
		assertEquals(2, c.uso(BASICO) / (double) sem.uso(BASICO), 0.1);
		assertTrue(c.narrou("Eclipse Total +100%"), "" + c.narracao);
		assertEquals(0, c.eu().eclipse);
		assertFalse(c.eu().sol || c.eu().lua, "o golpe do Eclipse não acende o Sol de novo");
		c.uso(BASICO);
		assertTrue(c.eu().sol && c.eu().eclipse == 0, "depois do Eclipse, começa do zero");
	}

	@Test
	void aLuaVoltaQuandoOAlvoranteVoltaACampo() {
		final Cena c = new Cena("alvorante+taturico", "cocorrego");
		c.uso(BASICO);
		assertEquals(1, c.eu().eclipse);
		c.uso("G094"); // Troca Ensaiada
		c.uso("G094");
		assertEquals("alvorante", c.eu().id());
		assertTrue(c.eu().lua && !c.eu().sol && c.eu().eclipse == 0, "o Eclipse não espera na reserva");
	}

	@Test
	void noEclipseNinguemEsquivaEQuemCaiNaoOGasta() {
		final Cena c = new Cena("alvorante", "cocorrego+taturico");
		c.eu().eclipse = 1;
		c.dado.valor = Cena.SEMPRE; // todo golpe seria esquivado
		assertTrue(c.uso(BASICO) > 0, "" + c.narracao);
		c.eu().eclipse = 1;
		c.ele().hp = 1;
		c.uso(BASICO);
		assertFalse(c.ele().vivo());
		assertEquals(1, c.eu().eclipse, "derrubou: o Eclipse continua");
	}

	@Test
	void solParadoFazOEclipseValerPorDois() {
		final Cena antes = new Cena("alvorante", "cocorrego"), durante = new Cena("alvorante", "cocorrego");
		antes.uso("gc027o004");
		antes.descansar();
		antes.uso(BASICO);
		assertEquals(2, antes.eu().eclipse, "guarda para o próximo");
		durante.eu().eclipse = 1;
		durante.uso("gc027o004");
		assertEquals(2, durante.eu().eclipse, "ou estica o de agora");
		for (Cena c : List.of(antes, durante)) {
			c.descansar();
			c.uso(BASICO);
			assertEquals(1, c.eu().eclipse);
			c.uso(BASICO);
			assertEquals(0, c.eu().eclipse);
		}
	}

	@Test
	void osGolpesDoAlvoranteOlhamOCeu() {
		final Cena c = new Cena("alvorante", "cocorion");
		final JsonObject estocada = Suportes.get().ataque("gc027o003");
		assertTrue(MotorSuporte.valeSe(estocada, "prioridade_se", c.eu(), c.ele(), c.rinha.campo));
		c.uso(BASICO);
		assertFalse(MotorSuporte.valeSe(estocada, "prioridade_se", c.eu(), c.ele(), c.rinha.campo), "o Sol já está no céu");
		// Noite ao Meio-Dia só atravessa a guarda no Eclipse
		final Cena guarda = new Cena("alvorante", "cocorrego"), eclipse = new Cena("alvorante", "cocorrego"), livre = new Cena("alvorante", "cocorrego");
		guarda.usa("guarda_do_tatu");
		eclipse.usa("guarda_do_tatu");
		eclipse.eu().eclipse = livre.eu().eclipse = 1;
		final int inteiro = livre.uso("gc027o005");
		assertEquals(inteiro, eclipse.uso("gc027o005"));
		assertTrue(guarda.uso("gc027o005") < inteiro / 3);
	}

	// ---------------------------------------------------------------- Cisnevão e o Congelamento

	@Test
	void todoGolpeMagicoDeixaGeadaPorDuasRodadas() {
		final Cena c = new Cena("cisnevao+cocorak", "cocorrego+taturico"), sem = new Cena("cisnevao+cocorak", "cocorrego+taturico");
		c.uso(BASICO);
		assertTrue(c.ele().marcas.isEmpty(), "só o mágico");
		c.uso(MAGICO);
		assertTrue(c.narrou("ficou com Geada"), "" + c.narracao);
		c.descansar();
		assertEquals(1.25, razao(sem, c, "crina_poderosa"), 0.05);
		sem.ele().marcas.clear();
		assertEquals(0.75, c.usa(BASICO) / (double) sem.usa(BASICO), 0.06);
		for (Cena x : List.of(c, sem)) { // vale para o bando inteiro
			x.uso("G094");
			x.descansar();
		}
		assertEquals("cocorak", c.eu().id());
		assertEquals(1.25, razao(sem, c, MAGICO), 0.05);
		c.fimDaRodada();
		c.fimDaRodada();
		assertFalse(c.ele().marcas.isEmpty());
		c.fimDaRodada();
		assertTrue(c.ele().marcas.isEmpty(), "duas rodadas depois da de agora");
	}

	@Test
	void trocarTiraAGeada() {
		final Cena c = new Cena("cisnevao", "cocorrego+taturico");
		c.uso(MAGICO);
		c.usa("G094");
		assertEquals("taturico", c.ele().id());
		assertTrue(c.ele().marcas.isEmpty() && c.deles.get(0).marcas.isEmpty());
	}

	@Test
	void aAuroraSoCongelaQuemJaTinhaGeada() {
		final Cena c = new Cena("cisnevao", "cocorrego");
		c.uso("gc030o005");
		assertNull(c.ele().estado, "a Geada dela mesma não conta");
		c.descansar();
		c.uso("gc030o005");
		assertEquals("Congelamento", c.ele().estado);
	}

	@Test
	void aGuardaDaAuroraFicaNoTerreiro() {
		final Cena c = new Cena("cisnevao+taturico", "cocorak"), sem = new Cena("cisnevao+taturico", "cocorak");
		c.uso("gc030o004");
		assertEquals(0.75, c.usa(BASICO) / (double) sem.usa(BASICO), 0.05);
		c.uso("G094");
		sem.uso("G094");
		c.descansar();
		sem.descansar();
		assertEquals("taturico", c.eu().id());
		assertEquals(0.75, c.usa("crina_poderosa") / (double) sem.usa("crina_poderosa"), 0.05, "quem entra também fica coberto");
		for (int i = 0; i < 4; i++) {
			c.narracao.clear();
			c.descansar();
			c.usa(MAGICO);
			assertTrue(c.narrou("Guarda da Aurora −25%"), "rodada " + i);
			c.fimDaRodada();
		}
		c.narracao.clear();
		c.usa(MAGICO);
		assertFalse(c.narrou("Guarda da Aurora"), "três rodadas depois da de agora");
	}

	@Test
	void congeladoPerdeAVezUmaVezSo() {
		final Cena c = new Cena("cisnevao", "cocorak");
		c.uso("inverno_nos_ossos");
		assertEquals("Congelamento", c.ele().estado);
		final int folego = c.ele().energia;
		assertEquals(0, c.usa("G044"));
		assertTrue(c.narrou("estava congelado e perdeu a vez"));
		assertEquals(folego, c.ele().energia, "o golpe que não saiu não gasta fôlego");
		assertNull(c.ele().estado);
		assertTrue(c.usa(BASICO) > 0, "na outra vez ele já age");
		for (int i = 0; i < 4; i++) {
			c.descansar();
			c.uso("inverno_nos_ossos");
			assertNull(c.ele().estado, "rodada " + i + ": ainda não congela de novo");
			c.fimDaRodada();
		}
		c.descansar();
		c.uso("inverno_nos_ossos");
		assertEquals("Congelamento", c.ele().estado);
	}

	@Test
	void fogoDerrete() {
		final Cena c = new Cena("cisnevao", "cocorrego");
		c.ele().estado = "Congelamento";
		c.uso(BASICO);
		assertEquals("Congelamento", c.ele().estado);
		c.uso("G006");
		assertNull(c.ele().estado);
		assertTrue(c.narrou("derreteu o gelo"));
		assertTrue(c.ele().semCongelar > 0);
	}

	@Test
	void aAvalancheEsperaOOutro() {
		final Cena antes = new Cena("cisnevao", "cocorrego"), depois = new Cena("cisnevao", "cocorrego");
		depois.usa("concentracao");
		assertEquals(1.5, razao(antes, depois, "avalanche"), 0.06);
		depois.fimDaRodada();
		assertFalse(depois.ele().jaAgiu, "a rodada virou");
	}

	// ---------------------------------------------------------------- Corvéu

	@Test
	void oPrimeiroGolpeAcertaAIlusao() {
		final Cena c = new Cena("corveu+taturico", "cocorak");
		assertTrue(c.eu().ilusao);
		assertEquals(0, c.usa(BASICO));
		assertTrue(c.narrou("Era só uma ilusão"), "" + c.narracao);
		assertFalse(c.eu().ilusao);
		final Cena sem = new Cena("corveu", "cocorak");
		assertEquals(1.5, razao(sem, c, BASICO), 0.06);
		assertTrue(c.narrou("bônus +50%"), "" + c.narracao);
		assertTrue(c.usa(BASICO) > 0, "a ilusão vale por um golpe só");
		c.uso("G094");
		c.uso("G094");
		assertEquals("corveu", c.eu().id());
		assertFalse(c.eu().ilusao, "a da passiva é só da primeira entrada");
	}

	@Test
	void golpeDeVariosAcertosFuraAIlusao() {
		final Cena c = new Cena("corveu", "cocorak"), sem = new Cena("corveu", "cocorak");
		sem.eu().ilusao = false;
		assertEquals(2 / 3.0, c.usa("penas_de_brasa") / (double) sem.usa("penas_de_brasa"), 0.05);
	}

	@Test
	void aIlusaoTambemBarraOEstado() {
		final Cena c = new Cena("corveu", "karakanto");
		c.usa("gc026o003");
		assertNull(c.eu().estado);
	}

	@Test
	void osGolpesDaIlusao() {
		final Cena c = new Cena("corveu+taturico", "cocorrego");
		c.uso("gc031o005");
		assertEquals(2, c.narracao.stream().filter(n -> n.contains(" perdeu ") && n.contains(" de Vigor")).count(), "" + c.narracao);
		c.descansar();
		c.uso("fogo_fatuo");
		assertEquals("Queimadura", c.ele().estado);
		c.eu().ilusao = false;
		c.descansar();
		c.uso("gc031o003");
		assertTrue(c.eu().ilusao);
		assertNotNull(c.rinha.motivo(Cena.golpe("gc031o003"), c.eu()), "não duas vezes seguidas");
		c.uso(BASICO);
		assertNull(c.rinha.motivo(Cena.golpe("gc031o003"), c.eu()));
		c.descansar();
		c.uso("truque_trocado");
		assertEquals("taturico", c.eu().id());
		assertTrue(c.eu().ilusao);
		assertEquals(0, c.usa(BASICO));
	}

	@Test
	void aFumacaFazErrarEACartaNaMangaCobra() {
		final Cena c = new Cena("corveu", "cocorrego"), sem = new Cena("corveu", "cocorrego");
		c.eu().ilusao = sem.eu().ilusao = false;
		c.uso("fumaca_e_espelhos");
		assertEquals(50, extra(c, "carta_na_manga") + 50, "ninguém atacou ainda");
		c.dado.valor = 0.8;
		assertEquals(0, c.usa(BASICO));
		assertTrue(c.narrou("errou o golpe"), "" + c.narracao);
		assertEquals(50, extra(c, "carta_na_manga"));
		c.dado.valor = 0.7;
		assertTrue(c.usa(BASICO) > 0);
		assertEquals(0, extra(c, "carta_na_manga"));
		for (int i = 0; i < 3; i++)
			c.fimDaRodada();
		c.dado.valor = 0.8;
		assertEquals(0, c.usa(BASICO), "três rodadas depois da de agora");
		c.fimDaRodada();
		assertTrue(c.usa(BASICO) > 0);
	}

	private static int extra(Cena c, String golpe) {
		return MotorSuporte.danoExtra(Cena.golpe(golpe), c.eu(), c.ele(), c.rinha.campo);
	}

	// ---------------------------------------------------------------- Esporacus

	@Test
	void partidosOsTresElosNadaOPrende() {
		final Cena c = new Cena("esporacus", "taturico");
		c.uso(BASICO);
		c.usa(BASICO);
		assertEquals(2, c.eu().elos);
		assertFalse(Novatos.livre(c.eu()));
		c.eu().preso = 3;
		c.narracao.clear();
		c.uso(BASICO);
		assertTrue(Novatos.livre(c.eu()));
		assertEquals(0, c.eu().preso, "se soltou");
		assertFalse(c.narrou("Quebra-Correntes +25%"), "o bônus é do golpe seguinte");
		c.uso(BASICO);
		assertTrue(c.narrou("Quebra-Correntes +25%"), "" + c.narracao);
		assertEquals(Novatos.ELOS, c.eu().elos);
		final Cena preso = new Cena("esporacus", "taturico"), livre = new Cena("esporacus", "taturico");
		livre.eu().elos = Novatos.ELOS;
		for (Cena x : new Cena[] { preso, livre })
			x.usa(PRENDE);
		assertTrue(preso.eu().preso > 0);
		assertEquals(0, livre.eu().preso, "livre, nada o prende");
	}

	@Test
	void oEspetoDaFugaVingaQuemCaiu() {
		final Cena so = new Cena("esporacus+taturico+vagalo", "cocorrego"), um = new Cena("esporacus+taturico+vagalo", "cocorrego");
		um.meus.get(2).hp = 0;
		assertEquals(1.25, razao(so, um, "gc028o005"), 0.07);
	}

	// ---------------------------------------------------------------- Kintsugema

	@Test
	void cadaGolpeQueAguentaViraOuro() {
		final Cena c = new Cena("kintsugema", "taturico");
		for (int i = 1; i <= 7; i++) {
			c.descansar();
			c.usa(BASICO);
			assertEquals(Math.min(Novatos.EMENDAS_MAX, i), c.eu().emendas);
		}
		c.narracao.clear();
		c.descansar();
		c.usa(MAGICO);
		assertTrue(c.narrou("Emendas de Ouro −50%"), "" + c.narracao);
		final Cena sem = new Cena("kintsugema", "cocorak"), com = new Cena("kintsugema", "cocorak");
		com.eu().emendas = 4;
		assertEquals(2, razao(sem, com, "gc029o005"), 0.1); // +25% por emenda, até +100%
		assertEquals(0, com.eu().emendas, "a maré leva as emendas");
	}

	@Test
	void aGuardaValePorDuasEmendas() {
		final Cena c = new Cena("kintsugema", "taturico");
		final int inteiro = new Cena("kintsugema", "taturico").usa(BASICO);
		c.uso("gc029o004");
		assertEquals(inteiro * 0.5, c.usa(BASICO), 1);
		assertEquals(2, c.eu().emendas);
		c.usa(BASICO);
		assertEquals(3, c.eu().emendas);
	}

	// ---------------------------------------------------------------- Alectarion

	@Test
	void aCoroaAprendeOElementoDaPancada() {
		final Cena c = new Cena("alectarion", "salambrasa");
		final int inteiro = c.usa(FOGO);
		assertTrue(c.narrou("aprendeu o elemento Fogo: recebe −25%"), "" + c.narracao);
		c.descansar();
		assertEquals(inteiro * 0.75, c.usa(FOGO), 1, "a segunda já chega menor");
		assertTrue(c.narrou("aprendeu o elemento Fogo: recebe −50%"), "" + c.narracao);
		for (int i = 0; i < 2; i++) {
			c.descansar();
			c.narracao.clear();
			assertEquals(inteiro * 0.5, c.usa(FOGO), 1, "da terceira em diante, metade");
			assertTrue(c.narrou("Adaptação −50%"), "" + c.narracao);
			assertFalse(c.narrou("aprendeu"), "duas voltas por elemento, não mais");
		}
		c.descansar();
		assertEquals(new Cena("alectarion", "salambrasa").usa(AGUA), c.usa(AGUA), "cada elemento se aprende sozinho");
		assertEquals(Map.of(Elemento.FOGO, 2, Elemento.AGUA, 1), c.eu().adaptado);
	}

	@Test
	void golpeNeutroFuraACoroa() {
		final Cena c = new Cena("alectarion", "cocorak");
		final int inteiro = c.usa(BASICO);
		c.descansar();
		c.usa(BASICO);
		c.descansar();
		assertEquals(inteiro, c.usa(BASICO));
		assertEquals(Map.of(), c.eu().adaptado);
	}

	@Test
	void aAdaptacaoSoDefendeENaoSaiDeCampoComEle() {
		final Cena c = new Cena("alectarion+taturico", "salambrasa"), novo = new Cena("alectarion", "salambrasa");
		c.usa(TERRA);
		c.usa(TERRA);
		c.descansar();
		assertEquals(novo.uso(TERRA), c.uso(TERRA), "bater, ele bate igual");
		c.descansar();
		c.uso("G094"); // Troca Ensaiada
		assertEquals("taturico", c.eu().id());
		assertEquals(Map.of(), c.meus.getFirst().adaptado);
	}

	@Test
	void oVeuDePenasEstudaOAdversario() {
		final Cena c = new Cena("alectarion", "morcegalo"); // Ar e Escuridão
		c.eu().hp /= 2;
		final int vigor = c.eu().hp;
		c.uso("gc032o004");
		assertEquals(Map.of(Elemento.AR, 1, Elemento.ESCURIDAO, 1), c.eu().adaptado);
		c.eu().energia = 100;
		c.uso("gc032o004");
		assertEquals(Map.of(Elemento.AR, 2, Elemento.ESCURIDAO, 2), c.eu().adaptado);
		assertEquals(vigor, c.eu().hp, "não cura");
		c.eu().energia = 100;
		c.narracao.clear();
		c.uso("gc032o004");
		assertTrue(c.narrou("não tem mais o que aprender"), "" + c.narracao);
	}

	@Test
	void aPenaLaminaCortaMelhorQuemElaJaConhece() {
		final Cena antes = new Cena("alectarion", "salambrasa"), depois = new Cena("alectarion", "salambrasa"), outro = new Cena("alectarion", "salambrasa");
		depois.eu().adaptado.put(Elemento.FOGO, 1);
		outro.eu().adaptado.put(Elemento.AGUA, 2);
		assertEquals(1.5, razao(antes, depois, "gc032o003"), 0.03);
		assertEquals(1, razao(new Cena("alectarion", "salambrasa"), outro, "gc032o003"), 1e-9, "conta o elemento do adversário, não o que ele levou");
	}

	@Test
	void aOitavaVoltaSaiComOElementoQueMaisMachuca() {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final Golpe volta = Cena.golpe("gc032o005");
		int trocas = 0;
		for (int n = 1; n <= d.totalEspecies(); n++) {
			final Cena c = new Cena("alectarion", d.especie(n).id());
			assertEquals(Elemento.TERRA, Novatos.comoSai(volta, c.eu(), c.ele()).elemento(), "sem adaptação, Terra");
			Elemento.OITO.forEach(e -> c.eu().adaptado.put(e, 1));
			final double terra = Regras.multiplicadorElemental(d, Elemento.TERRA, c.ele().especie),
					maior = Elemento.OITO.stream().mapToDouble(e -> Regras.multiplicadorElemental(d, e, c.ele().especie)).max().orElseThrow();
			final Elemento saiu = Novatos.comoSai(volta, c.eu(), c.ele()).elemento();
			assertEquals(maior, Regras.multiplicadorElemental(d, saiu, c.ele().especie), 1e-9, c.ele().id());
			assertEquals(terra == maior, saiu == Elemento.TERRA, c.ele().id() + ": no empate, fica Terra");
			c.uso("gc032o005");
			assertEquals(saiu != Elemento.TERRA, c.narrou("saiu com o elemento " + saiu.nome + "!"), "" + c.narracao);
			if (saiu != Elemento.TERRA) {
				trocas++;
				final Cena sem = new Cena("alectarion", c.ele().id()), com = refeita(c);
				sem.ele().hp = com.ele().hp = 9999; // para o golpe caber inteiro
				sem.ele().ilusao = com.ele().ilusao = false;
				final double mais = maior / terra * Especiais.desvio(c.ele(), maior, c.rinha.campo); // o vento do Quetzalcocó desvia metade
				assertEquals(mais, razao(sem, com, "gc032o005"), 0.07 * mais, c.ele().id() + " (a conta tem uma parte fixa)");
			}
		}
		assertTrue(trocas > 5, "" + trocas);
		final Cena outra = new Cena("alectarion", "cocorion");
		outra.eu().adaptado.put(Elemento.GELO, 2);
		assertEquals(Elemento.TERRA, Novatos.comoSai(Cena.golpe(TERRA), outra.eu(), outra.ele()).elemento(), "só a Oitava Volta muda");
	}

	/** A mesma cena do começo, com o que ele já aprendeu. */
	private static Cena refeita(Cena c) {
		final Cena nova = new Cena(c.eu().id(), c.ele().id());
		nova.eu().adaptado.putAll(c.eu().adaptado);
		return nova;
	}

	@Test
	void umEstadoNegativoSoPegaUmaVez() {
		final Cena c = new Cena("alectarion+taturico", "karakanto");
		c.usa("gc026o003");
		assertEquals("Envenenamento", c.eu().estado, "o primeiro pega");
		c.descansar();
		c.fimDaRodada();
		assertTrue(c.eu().hp < c.eu().hpMax, "e machuca uma rodada");
		assertNull(c.eu().estado);
		assertTrue(c.narrou("se adaptou! Envenenamento passou"), "" + c.narracao);
		c.narracao.clear();
		c.usa("gc026o003");
		assertNull(c.eu().estado, "depois disso, não pega mais");
		assertTrue(c.narrou("Envenenamento não pega mais em"), "" + c.narracao);
		c.dado.valor = 0.24; // a chance do golpe acontece, e ele não esquiva
		c.usa(FOGO);
		assertEquals("Queimadura", c.eu().estado, "mas outro estado ainda pega uma vez");
		c.dado.valor = Cena.NUNCA;
		c.fimDaRodada();
		assertNull(c.eu().estado);
		c.descansar();
		c.uso("G094");
		c.uso("G094");
		assertEquals("alectarion", c.eu().id());
		c.usa("gc026o003");
		assertEquals("Envenenamento", c.eu().estado, "saiu de campo: a coroa esqueceu");
	}

	@Test
	void todoEstadoPassaDepoisDeUmaRodada() {
		for (String estado : List.of("Queimadura", "Envenenamento", "Paralisia", "Tontura", "Congelamento", "Afogamento")) {
			final Cena c = new Cena("alectarion", "taturico"), outro = new Cena("cocorak", "taturico");
			c.eu().estado = outro.eu().estado = estado;
			int rodadas = 0;
			while (c.eu().estado != null && rodadas < 6) {
				c.descansar();
				c.uso(BASICO);
				c.fimDaRodada();
				rodadas++;
			}
			assertEquals(1, rodadas, estado);
			assertTrue(c.eu().estadosVencidos.contains(estado), estado);
		}
	}

	/** O que vai para a tela: dois bits por elemento, cada um com a pedra dele. */
	@Test
	void aCoroaAcendeUmaPedraPorElemento() {
		final Cena c = new Cena("alectarion", "salambrasa");
		assertEquals(0, Novatos.coroa(c.eu()));
		c.usa(FOGO);
		final int uma = Novatos.coroa(c.eu());
		assertEquals(1, uma >> 2 * Elemento.FOGO.ordinal() & 3);
		c.descansar();
		c.usa(FOGO);
		c.descansar();
		c.usa(PLANTA);
		assertEquals(2, Novatos.coroa(c.eu()) >> 2 * Elemento.FOGO.ordinal() & 3);
		assertEquals(1, Novatos.coroa(c.eu()) >> 2 * Elemento.PLANTA.ordinal() & 3);
		assertEquals(2, Integer.bitCount(Novatos.coroa(c.eu())), "e mais nenhuma");
		c.eu().adaptado.clear();
		for (Elemento e : Elemento.values())
			if (e != Elemento.NEUTRO)
				c.eu().adaptado.put(e, 2);
		for (Elemento e : Elemento.values())
			assertEquals(e == Elemento.NEUTRO ? 0 : 2, Novatos.coroa(c.eu()) >> 2 * e.ordinal() & 3, e.nome);
	}

	// ---------------------------------------------------------------- Vésperon

	/** Um Vésperon no lugar em que o teste quer: com a asa acordada e o Vigor cheio dos dois lados. */
	private static Cena comAsa(String meus, String deles) {
		final Cena c = new Cena(meus, deles);
		c.eu().asa = true;
		return c;
	}

	@Test
	void aAsaAcordaAbaixoDaMetade() {
		final Cena c = new Cena("vesperon", "taturico");
		assertFalse(c.eu().asa, "inteiro, ela dorme");
		c.eu().hp = c.eu().hpMax - c.eu().hpMax / 2; // metade certinha (ou o meio ponto a mais)
		c.uso("concentracao");
		assertFalse(c.eu().asa, "na metade, ainda dorme");
		c.usa(BASICO);
		assertTrue(c.eu().asa);
		assertTrue(c.narrou("A asa caída de"), "" + c.narracao);
		c.descansar();
		c.uso("concentracao");
		assertTrue(c.eu().asa, "acordada, não volta a dormir em campo");
	}

	@Test
	void aAsaBateUmaVezComMetadeDoDano() {
		final Cena sem = new Cena("vesperon", "cocorak"), com = comAsa("vesperon", "cocorak");
		sem.ele().hp = com.ele().hp = 900; // para nenhuma conta parar no fim do Vigor dele
		final int espada = sem.uso(BASICO), juntos = com.uso(BASICO);
		assertEquals(espada + (int) Math.ceil(espada * 0.5), juntos);
		assertTrue(com.narrou("A asa caída bateu junto!"), "" + com.narracao);
		assertFalse(sem.narrou("A asa caída bateu junto!"));
		// golpe de três acertos: uma asa só, com metade da soma dos três
		com.narracao.clear();
		final int tres = sem.uso("gc041o005"), tresComAsa = com.uso("gc041o005");
		assertEquals(tres + (int) Math.ceil(tres * 0.5), tresComAsa);
		assertEquals(1, com.narracao.stream().filter(n -> n.contains("A asa caída bateu junto!")).count());
		// o golpe mágico é só dele: a asa não vai junto
		assertEquals(sem.uso(MAGICO), com.uso(MAGICO));
	}

	@Test
	void aAsaNaoBateNoGolpeEsquivado() {
		final Cena c = comAsa("vesperon", "cocorak");
		c.dado.valor = Cena.SEMPRE; // todo mundo esquiva
		assertEquals(0, c.uso(BASICO));
		assertFalse(c.narrou("A asa caída bateu junto!"), "" + c.narracao);
	}

	@Test
	void aAsaNaoBateEmQuemJaCaiu() {
		final Cena c = comAsa("vesperon", "cocorak+taturico");
		c.ele().hp = 1;
		c.uso(BASICO);
		assertFalse(c.narrou("A asa caída bateu junto!"), "" + c.narracao);
	}

	@Test
	void comAAsaAcordadaNenhumaCuraFunciona() {
		final Cena c = new Cena("vesperon", "taturico");
		c.eu().hp = c.eu().hpMax * 6 / 10;
		final int antes = c.eu().hp;
		assertEquals(20, Especiais.curaRecebida(c.eu(), 20), "com a asa dormindo, cura como todo mundo");
		c.eu().asa = true;
		assertEquals(0, Especiais.curaRecebida(c.eu(), 20));
		c.uso("gc019o003"); // Alvorada Purificadora
		assertEquals(antes, c.eu().hp);
	}

	@Test
	void eleAguentaDeJoelhosUmaVez() {
		final Cena c = new Cena("vesperon", "cocorak");
		c.eu().hp = 5;
		c.usa("G047");
		assertEquals(1, c.eu().hp, "o golpe que o derrubaria o deixa com 1");
		assertTrue(c.eu().ajoelhou && c.eu().asa, "e a asa acorda na hora");
		assertTrue(c.narrou("aguentou de joelhos"), "" + c.narracao);
		c.usa(BASICO);
		assertEquals(0, c.eu().hp, "com a asa acordada, cai como qualquer um");
	}

	@Test
	void osJoelhosSaoUmaVezPorRinha() {
		final Cena c = new Cena("vesperon+taturico", "cocorak");
		c.eu().ajoelhou = true;
		c.eu().hp = 1;
		c.usa(BASICO);
		assertFalse(c.meus.getFirst().vivo());
	}

	/** Golpe de vários acertos: o primeiro o põe de joelhos, o segundo derruba. */
	@Test
	void oSegundoAcertoDerruba() {
		final Cena c = new Cena("vesperon", "cocorak");
		c.eu().hp = 1;
		c.usa("espora_de_granizo");
		assertTrue(c.narrou("aguentou de joelhos"), "" + c.narracao);
		assertEquals(0, c.eu().hp);
	}

	/** Veneno, queimadura e companhia não são golpe: derrubam. */
	@Test
	void oVenenoNaoODeixaDeJoelhos() {
		final Cena c = new Cena("vesperon", "taturico");
		c.eu().estado = "Envenenamento";
		c.eu().hp = 1;
		c.fimDaRodada();
		assertFalse(c.eu().vivo());
		assertFalse(c.eu().ajoelhou);
		final Cena d = new Cena("vesperon", "taturico");
		d.eu().estado = "Envenenamento";
		d.eu().hp = d.eu().hpMax / 2 + 1;
		d.fimDaRodada();
		assertTrue(d.eu().asa, "mas acorda a asa se o levar abaixo da metade");
	}

	@Test
	void oUivoAcordaAAsa() {
		final Cena c = new Cena("vesperon", "taturico");
		c.uso("gc041o004");
		assertTrue(c.eu().asa);
		assertEquals(c.eu().hpMax, c.eu().hp);
		assertNotNull(c.rinha.campo.santuario, "e chama a noite");
	}

	/** 20, 40 e 70: cada queda mais forte que a de antes, e as três juntas valem o cartão. */
	@Test
	void asTresQuedasCrescem() {
		final Cena c = new Cena("vesperon", "cocorak");
		final int total = c.uso("gc041o005");
		final List<Integer> tirou = c.narracao.stream().map(n -> java.util.regex.Pattern.compile("(\\d+) de Vigor").matcher(n)).filter(java.util.regex.Matcher::find)
				.map(m -> Integer.parseInt(m.group(1))).toList();
		assertEquals(3, tirou.size(), "" + c.narracao);
		assertTrue(tirou.get(0) < tirou.get(1) && tirou.get(1) < tirou.get(2), "" + tirou);
		assertEquals(total, tirou.stream().mapToInt(i -> i).sum());
	}

	@Test
	void sairDeCampoPoeAAsaParaDormir() {
		final Cena c = comAsa("vesperon+taturico", "cocorak");
		final Combatente v = c.eu();
		v.ajoelhou = true;
		c.rinha.acao(new RedeRinha.Acao("troca", 1, 0, -1, -1));
		assertEquals("taturico", c.eu().id());
		assertFalse(v.asa);
		assertTrue(v.ajoelhou, "os joelhos são uma vez por Rinha, com ou sem troca");
	}

	/** Dois Vésperons: a pancada da asa do outro também pode pôr de joelhos, ou derrubar quem já está. */
	@Test
	void aAsaDeUmBateNoOutro() {
		final Cena c = new Cena("vesperon", "vesperon");
		c.ele().asa = true;
		final int espada = new Cena("vesperon", "vesperon").usa(BASICO);
		c.eu().hp = espada + 1; // a espada deixa 1 e acorda a asa dele: a pancada da outra asa derruba
		c.usa(BASICO);
		assertFalse(c.eu().vivo(), "" + c.narracao);
		c.eu().asa = c.eu().ajoelhou = false;
		c.eu().hp = 1; // a espada o põe de joelhos: a outra asa é a segunda pancada
		c.usa(BASICO);
		assertTrue(c.eu().ajoelhou && !c.eu().vivo(), "" + c.narracao);
	}

	// ---------------------------------------------------------------- a fita com o nome da passiva

	/** Como fazer cada passiva agir. Espécie nova sem linha aqui faz a prova falhar: a fita dela tem de aparecer. */
	private static final Map<String, Consumer<Cena>> AGE = Map.ofEntries(
			Map.entry("pirococo", c -> {
				c.eu().hp = 1;
				c.usa(BASICO);
			}),
			Map.entry("cocorrego", c -> {
				c.eu().energia = 40;
				c.usa(BASICO);
			}),
			Map.entry("esporoco", c -> {
				c.eu().hp /= 2;
				c.ele().estado = "Envenenamento";
				c.fimDaRodada();
			}),
			Map.entry("cocorak", c -> c.uso(BASICO)),
			Map.entry("cocorion", c -> {
				c.dado.valor = 0.29;
				c.usa(BASICO);
			}),
			Map.entry("cocorvolt", c -> c.uso("estalo_voltaico")),
			Map.entry("taturico", c -> c.usa(BASICO)),
			Map.entry("axococo", c -> {
				c.usa(BASICO);
				c.uso("concentracao");
			}),
			Map.entry("vagalo", c -> c.uso(BASICO)),
			Map.entry("morcegalo", c -> c.uso(BASICO)),
			Map.entry("espinhoco", c -> c.usa(BASICO)),
			Map.entry("salambrasa", c -> {
				c.dado.valor = 0.24;
				c.usa(MAGICO);
			}),
			Map.entry("quartzalo", c -> c.uso(MAGICO)),
			Map.entry("carangoco", c -> c.uso(BASICO)),
			Map.entry("faiscoco", c -> c.uso("G006")),
			Map.entry("libeloco", c -> c.uso("G105")),
			Map.entry("castoroco", c -> {
				c.usa(BASICO);
				c.usa(BASICO);
			}),
			Map.entry("mariposoco", c -> {
				c.ele().estado = "Queimadura";
				c.uso("crina_poderosa");
			}),
			Map.entry("renacoco", c -> {
				c.eu().hp /= 2;
				c.fimDaRodada();
			}),
			Map.entry("frankoco", c -> {
				c.eu().hp = c.eu().hpMax / 4;
				c.usa(BASICO);
			}),
			Map.entry("cabacoco", c -> c.uso("gc021o003")),
			Map.entry("sirenoco", c -> c.uso("ORIG_ARPEJO")),
			Map.entry("quetzalcoco", c -> c.eu().passivaAgiu = new Cena("quetzalcoco", "taturico").eu().passivaAgiu), // ao entrar
			Map.entry("wukoco", c -> c.uso(BASICO)),
			Map.entry("garnaparte", c -> c.uso(BASICO)),
			Map.entry("karakanto", c -> {
				c.dado.valor = 0.24;
				c.usa(BASICO);
			}),
			Map.entry("alvorante", c -> c.uso(BASICO)),
			Map.entry("cisnevao", c -> c.uso(MAGICO)),
			Map.entry("corveu", c -> c.usa(BASICO)),
			Map.entry("esporacus", c -> c.uso(BASICO)),
			Map.entry("alectarion", c -> c.usa(FOGO)),
			Map.entry("kintsugema", c -> c.usa(BASICO)),
			Map.entry("vesperon", c -> {
				c.eu().hp = c.eu().hpMax / 2;
				c.usa(BASICO);
			}));

	@Test
	void todaPassivaAvisaQuandoAge() {
		final Set<String> mudas = new HashSet<>();
		for (int n = 1; n <= DadosGaletocraft.get().totalEspecies(); n++) {
			final String id = DadosGaletocraft.get().especie(n).id();
			if (DadosGaletocraft.get().especie(n).primeiraForma())
				continue;
			assertTrue(AGE.containsKey(id), "falta dizer como a passiva de " + id + " age");
			final Cena c = new Cena(id, "taturico".equals(id) ? "cocorak" : "taturico");
			c.eu().passivaAgiu = false; // o que ela fez ao entrar já teve a fita dela
			AGE.get(id).accept(c);
			if (!c.eu().passivaAgiu)
				mudas.add(id);
		}
		assertEquals(Set.of(), mudas, "passivas que agem sem avisar");
	}

	/** Quem não fez nada não ganha fita: a guarda de um golpe que não machuca ninguém. */
	@Test
	void semMotivoAFitaNaoDesce() {
		for (String id : List.of("pirococo", "esporoco", "quartzalo", "faiscoco", "garnaparte", "kintsugema", "esporacus", "karakanto", "cisnevao", "alvorante", "alectarion", "vesperon")) {
			final Cena c = new Cena(id, "vagalo");
			c.eu().passivaAgiu = false;
			c.uso("concentracao");
			assertFalse(c.eu().passivaAgiu, id);
		}
	}
}
