package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Campos;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Suportes;
import br.galetocraft.galo.Individuo;
import net.minecraft.util.RandomSource;

/** Golpes de suporte, climas e santuários da Rinha, sem abrir o jogo. */
class SuportesTest {
	private static final Set<String> TIPOS = Set.of("campo", "mod", "cura", "protecao", "enfraquece", "troca", "armadilha",
			"limpar_armadilhas", "confinamento");

	/** Contexto de teste: dois times, sem esquiva (a não ser que o teste peça), notas guardadas. */
	private static final class Teste implements MotorSuporte.Contexto {
		final Campo campo = new Campo();
		final List<Combatente> meus = new ArrayList<>(), deles = new ArrayList<>();
		final List<String> notas = new ArrayList<>();
		boolean esquiva;

		@Override
		public Campo campo() {
			return campo;
		}

		@Override
		public List<Combatente> time(Combatente c) {
			return meus.contains(c) ? meus : deles;
		}

		@Override
		public boolean emCampo(Combatente c) {
			return c == meus.get(0) || c == deles.get(0);
		}

		@Override
		public String nome(Combatente c) {
			return c.nome();
		}

		@Override
		public boolean esquivou(Combatente atk, Combatente def) {
			return esquiva;
		}

		@Override
		public void nota(MotorSuporte.Nota n) {
			notas.add(n.texto());
		}

		@Override
		public boolean armadilhaContra(Combatente c) {
			return false;
		}

		@Override
		public Combatente trocarPorGolpe(Combatente usuario) {
			return null;
		}

		@Override
		public void armar(Combatente usuario, String fonte, String nome, JsonObject efeito) {
			notas.add("armou " + nome);
		}

		@Override
		public void limparArmadilhas(Combatente usuario, JsonObject efeito) {}

		@Override
		public void confinar(Combatente usuario, JsonObject efeito) {}
	}

	private static Combatente galeto(Teste t, boolean meu, String especie) {
		final Combatente c = new Combatente(DadosGaletocraft.get().especie(especie),
				Individuo.novo(DadosGaletocraft.get().especie(especie), RandomSource.create(7), 50), null);
		c.campo = t.campo;
		(meu ? t.meus : t.deles).add(c);
		return c;
	}

	private static void usar(String golpe, Combatente usuario, Combatente alvo, Teste t) {
		final JsonObject sup = Suportes.get().efeito(golpe);
		assertNotNull(sup, golpe);
		assertNull(MotorSuporte.bloqueio(sup, usuario, alvo, t.campo, t.time(usuario)), golpe);
		MotorSuporte.aplicar(sup, golpe, sup.get("nome").getAsString(), usuario, alvo, t);
	}

	private static int esperado(Combatente c, Atributo a, double fator) {
		return (int) Math.max(1, Math.round(c.atr(a) * fator));
	}

	@Test
	void todoSuporteDosGaletosDoJogoTemEfeito() {
		final Set<String> noMotor = Set.of("concentracao", "jardim_da_discordia", "polen_revigorante");
		final br.galetocraft.dados.Aprendizado ap = br.galetocraft.dados.Aprendizado.get();
		int conferidos = 0;
		for (int esp = 1; esp <= 5; esp++) {
			final List<br.galetocraft.dados.Aprendizado.Item> todos = new ArrayList<>(ap.porNivel(esp));
			todos.addAll(ap.porMestre(esp));
			for (br.galetocraft.dados.Aprendizado.Item g : todos) {
				final boolean ataque = "fisico".equals(g.categoria()) || "magico".equals(g.categoria());
				if (ataque || noMotor.contains(g.id()))
					continue;
				final JsonObject sup = Suportes.get().efeito(g.id());
				assertNotNull(sup, "suporte sem efeito: " + g.id() + " " + g.nome() + " (espécie " + esp + ")");
				for (JsonElement e : sup.getAsJsonArray("efeitos"))
					assertTrue(TIPOS.contains(e.getAsJsonObject().get("tipo").getAsString()), g.id());
				conferidos++;
			}
		}
		assertTrue(conferidos > 50, "conferidos: " + conferidos);
	}

	@Test
	void camposDoBanco() {
		final Campos.Def sol = Campos.get().def("ensolarado");
		assertTrue(sol.clima());
		assertEquals(4, sol.rodadas());
		assertEquals(0.25, sol.dano().get(Elemento.FOGO), 1e-9);
		assertEquals(-0.25, sol.dano().get(Elemento.AGUA), 1e-9);
		assertEquals(0.10, Campos.get().def("ventania").defesa().get(Elemento.AR).get(Atributo.DEFESA_MAGICA), 1e-9);
		assertFalse(Campos.get().def("santuario_raizes").clima());
		// os três golpes de assinatura que invocam campo apontam para campos que existem
		for (String id : List.of("prisao_abissal", "jardim_da_discordia", "sepultamento_do_deserto")) {
			final Golpe g = DadosGaletocraft.get().golpes(id.equals("prisao_abissal") ? 2 : id.equals("jardim_da_discordia") ? 3 : 4)
					.stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
			final String campo = g.efeitoNucleo().getAsJsonObject("environment_invocation").get("field_id").getAsString();
			assertNotNull(Campos.get().def(campo), id + " → " + campo);
		}
	}

	@Test
	void climaSubstituiESomaComSantuario() {
		final Campo c = new Campo();
		assertNull(c.invocar("ventania"));
		assertEquals(0.25, c.bonusDano(Elemento.AR), 1e-9);
		assertEquals("ventania", c.invocar("tempestade_areia"));
		assertEquals("tempestade_areia", c.clima);
		assertNull(c.invocar("santuario_raizes"));
		// clima e santuário juntos: os bônus somam
		c.invocar("ensolarado");
		assertEquals(0.10 + 0.15, c.bonusDano(Elemento.PLANTA), 1e-9);
		assertEquals(0.04, c.curaFimDaRodada(DadosGaletocraft.get().especie("esporoco")), 1e-9);
		// 4 rodadas contando a da invocação
		assertTrue(c.contarRodada().isEmpty());
		assertTrue(c.contarRodada().isEmpty());
		assertTrue(c.contarRodada().isEmpty());
		assertEquals(List.of("ensolarado", "santuario_raizes"), c.contarRodada());
		assertTrue(c.ativos().isEmpty());
	}

	@Test
	void ventaniaDaDefesaAoGaletoDeAr() {
		final Teste t = new Teste();
		final Combatente cocorion = galeto(t, true, "cocorion");
		final int antes = cocorion.atrEfetivo(Atributo.DEFESA_MAGICA);
		t.campo.invocar("ventania");
		assertEquals(esperado(cocorion, Atributo.DEFESA_MAGICA, 1.10), cocorion.atrEfetivo(Atributo.DEFESA_MAGICA));
		assertTrue(cocorion.atrEfetivo(Atributo.DEFESA_MAGICA) > antes);
	}

	@Test
	void bonusProprioDuraAsDuasAcoesSeguintes() {
		final Teste t = new Teste();
		final Combatente cocorrego = galeto(t, true, "cocorrego");
		final Combatente outro = galeto(t, false, "cocorak");
		usar("G104", cocorrego, outro, t); // Véu de Maré: DfM +20% por 2 ações
		assertEquals(esperado(cocorrego, Atributo.DEFESA_MAGICA, 1.20), cocorrego.atrEfetivo(Atributo.DEFESA_MAGICA));
		cocorrego.contarAcao(); // a própria ação da ativação não conta
		cocorrego.contarAcao(); // 1ª ação seguinte
		assertEquals(1, cocorrego.mods.size());
		cocorrego.contarAcao(); // 2ª ação seguinte: acaba
		assertTrue(cocorrego.mods.isEmpty());
		// reaplicar o mesmo golpe renova, não acumula
		usar("G104", cocorrego, outro, t);
		usar("G104", cocorrego, outro, t);
		assertEquals(1, cocorrego.mods.size());
	}

	@Test
	void redutorMaisForteContraAlvoQueimado() {
		final Teste t = new Teste();
		final Combatente pirococo = galeto(t, true, "pirococo");
		final Combatente alvo = galeto(t, false, "cocorak");
		alvo.estado = "Queimadura";
		usar("G013", pirococo, alvo, t); // Cinzas da Discórdia: −18% AtF contra queimado
		assertEquals(-18, alvo.mods.get(0).pct.get(Atributo.ATAQUE_FISICO));
		// a esquiva do alvo cancela o redutor
		final Combatente outro = galeto(t, false, "esporoco");
		t.esquiva = true;
		usar("G013", pirococo, outro, t);
		assertTrue(outro.mods.isEmpty());
	}

	@Test
	void golpeQueExigeClima() {
		final Teste t = new Teste();
		final Combatente pirococo = galeto(t, true, "pirococo");
		final Combatente alvo = galeto(t, false, "cocorak");
		final JsonObject coracao = Suportes.get().efeito("G119");
		assertEquals("precisa de Ensolarado", MotorSuporte.bloqueio(coracao, pirococo, alvo, t.campo, t.meus));
		usar("G011", pirococo, alvo, t); // Chamado do Meio-Dia invoca Ensolarado
		assertTrue(t.campo.ativo("ensolarado"));
		assertNull(MotorSuporte.bloqueio(coracao, pirococo, alvo, t.campo, t.meus));
		// estado negativo do alvo e último golpe físico também são condições
		assertNotNull(MotorSuporte.bloqueio(Suportes.get().efeito("G124"), pirococo, alvo, t.campo, t.meus));
		alvo.ultimaCategoria = "fisico";
		assertNull(MotorSuporte.bloqueio(Suportes.get().efeito("G123"), pirococo, alvo, t.campo, t.meus));
	}

	@Test
	void climaQueSubstituiOutroDaOBonus() {
		final Teste t = new Teste();
		final Combatente pirococo = galeto(t, true, "pirococo");
		final Combatente alvo = galeto(t, false, "cocorrego");
		t.campo.invocar("chuva");
		usar("G011", pirococo, alvo, t); // substituiu a Chuva: +10% DfM até a próxima ação
		assertEquals("ensolarado", t.campo.clima);
		assertEquals(10, pirococo.mods.get(0).pct.get(Atributo.DEFESA_MAGICA));
	}

	@Test
	void curaVaiNoAliadoMaisFerido() {
		final Teste t = new Teste();
		final Combatente ativo = galeto(t, true, "cocorrego");
		final Combatente reserva = galeto(t, true, "esporoco");
		galeto(t, false, "cocorak");
		reserva.hp = (int) (reserva.hpMax * 0.2);
		final int antes = reserva.hp;
		usar("G028", ativo, t.deles.get(0), t); // Banho Reparador: 20% + 5% abaixo de 30%
		assertEquals(Math.min(reserva.hpMax, antes + (int) Math.ceil(reserva.hpMax * 0.25)), reserva.hp);
		assertEquals(ativo.hpMax, ativo.hp);
	}

	@Test
	void esquivaDisparaEfeitoUmaVez() {
		final Teste t = new Teste();
		final Combatente cocorion = galeto(t, true, "cocorion");
		galeto(t, false, "cocorak");
		usar("G105", cocorion, t.deles.get(0), t); // Passo de Vendaval: Agi +22%; ao esquivar vira DfF +12%
		assertEquals(22, cocorion.mods.get(0).pct.get(Atributo.VELOCIDADE));
		MotorSuporte.aoEsquivar(cocorion, t);
		assertEquals(1, cocorion.mods.size());
		assertEquals(12, cocorion.mods.get(0).pct.get(Atributo.DEFESA_FISICA));
		assertNull(cocorion.mods.get(0).pct.get(Atributo.VELOCIDADE));
		// Corrente de Evasão: esquiva +8 pontos
		usar("G068", cocorion, t.deles.get(0), t);
		assertEquals(8, cocorion.esquivaExtra());
	}

	@Test
	void seivaDeFerroIgnoraReducaoNoSantuario() {
		final Teste t = new Teste();
		final Combatente esporoco = galeto(t, true, "esporoco");
		final Combatente pirococo = galeto(t, false, "pirococo");
		t.campo.invocar("santuario_raizes");
		usar("G109", esporoco, pirococo, t);
		usar("G013", pirococo, esporoco, t); // a primeira redução é ignorada
		assertEquals(1, esporoco.mods.size());
		usar("G013", pirococo, esporoco, t); // a segunda pega
		assertEquals(2, esporoco.mods.size());
	}

	@Test
	void protecoes() {
		final Teste t = new Teste();
		final Combatente cocorrego = galeto(t, true, "cocorrego");
		galeto(t, false, "cocorak");
		usar("revide_das_mares", cocorrego, t.deles.get(0), t);
		final Protecao p = cocorrego.protecaoPara(true);
		assertNotNull(p);
		assertNull(cocorrego.protecaoPara(false)); // só golpe físico
		assertEquals(45, p.reducao(true, 0));
		assertEquals(1.0, p.devolve, 1e-9);
		assertTrue(p.semEsquiva);
		assertEquals(1, p.hpMinimo);
		// dura até a próxima ação do Cocórrego
		cocorrego.contarAcao();
		assertNotNull(cocorrego.protecaoPara(true));
		cocorrego.contarAcao();
		assertNull(cocorrego.protecaoPara(true));
		// Casca Compartilhada: 20% no primeiro acerto mágico, 35% no segundo
		usar("G042", cocorrego, t.deles.get(0), t);
		assertEquals(20, cocorrego.protecaoPara(false).reducao(false, 0));
		assertEquals(35, cocorrego.protecaoPara(false).reducao(false, 1));
	}

	@Test
	void sairDeCampoLimpaTudo() {
		final Teste t = new Teste();
		final Combatente c = galeto(t, true, "cocorak");
		galeto(t, false, "pirococo");
		usar("G143", c, t.deles.get(0), t); // Armadura de Brasa: até sair de campo
		usar("G054", c, t.deles.get(0), t);
		for (int i = 0; i < 10; i++)
			c.contarAcao();
		assertEquals(1, c.mods.size());
		c.sairDeCampo();
		assertTrue(c.mods.isEmpty());
		assertTrue(c.protecoes.isEmpty());
	}
}
