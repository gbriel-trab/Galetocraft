package br.galetocraft.captura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.galo.Individuo;
import br.galetocraft.itens.ItemDeRinha;
import net.minecraft.util.RandomSource;

/** A equipe salva no jogador: mundo antigo continua abrindo, e cada mudança mexe só no que devia. */
class EquipeTreinadorTest {
	private static final RandomSource RND = RandomSource.create(7);

	private static EquipeTreinador.Guardado galeto(String especie, int nivel) {
		return new EquipeTreinador.Guardado(UUID.randomUUID(), especie, Individuo.novo(DadosGaletocraft.get().especie(especie), RND, nivel));
	}

	private static EquipeTreinador equipe(int quantos) {
		EquipeTreinador eq = new EquipeTreinador(List.of(), List.of(), true, true);
		for (int i = 0; i < quantos; i++)
			eq = eq.comCapturado(galeto("taturico", 5 + i));
		return eq;
	}

	private static JsonElement gravar(EquipeTreinador eq) {
		return EquipeTreinador.CODEC.encodeStart(JsonOps.INSTANCE, eq).getOrThrow();
	}

	@Test
	void galetoSalvoAntesDaMemoriaContinuaAbrindo() {
		final JsonObject salvo = gravar(equipe(1)).getAsJsonObject();
		salvo.getAsJsonArray("equipe").get(0).getAsJsonObject().remove("memoria");
		final EquipeTreinador.Guardado g = EquipeTreinador.CODEC.parse(JsonOps.INSTANCE, salvo).getOrThrow().equipe().get(0);
		assertEquals(Memoria.NOVA, g.memoria());
		assertEquals("", g.individuo().golpeDeCompadre());
		assertEquals(5, g.individuo().nivel());
	}

	/** Mundo de antes dos agrados, mundo com um item que este jogo não conhece, e a ida e volta de sempre. */
	@Test
	void oAgradoVaiEVoltaDoArquivo() {
		final EquipeTreinador antes = equipe(2);
		final UUID id = antes.equipe().get(1).id();
		assertNull(antes.achar(id).leva());
		assertFalse(gravar(antes).toString().contains("agrado"), "quem não leva nada não ocupa lugar no arquivo");
		final EquipeTreinador comGuizo = antes.mudar(id, g -> g.comAgrado(ItemDeRinha.GUIZO));
		final JsonObject salvo = gravar(comGuizo).getAsJsonObject();
		assertEquals(ItemDeRinha.GUIZO, EquipeTreinador.CODEC.parse(JsonOps.INSTANCE, salvo).getOrThrow().achar(id).leva());
		assertNull(EquipeTreinador.CODEC.parse(JsonOps.INSTANCE, salvo).getOrThrow().equipe().get(0).leva());
		salvo.getAsJsonArray("equipe").get(1).getAsJsonObject().addProperty("agrado", "relogio_de_bolso");
		assertNull(EquipeTreinador.CODEC.parse(JsonOps.INSTANCE, salvo).getOrThrow().achar(id).leva());
		// treinar, ganhar nome de guerra ou mudar de lugar não tira o que ele leva
		final EquipeTreinador mexida = comGuizo.mudar(id, g -> g.comMemoria(g.memoria().comApelido("#teimoso")).comIndividuo(g.individuo().copia()));
		assertEquals(ItemDeRinha.GUIZO, mexida.achar(id).leva());
	}

	@Test
	void memoriaEGolpeDeCompadreVaoEVoltamDoArquivo() {
		final EquipeTreinador antes = equipe(2);
		final UUID id = antes.equipe().get(1).id();
		antes.equipe().get(1).individuo().aprenderComCompadre("sopro_teste", "vagalo|m|");
		final EquipeTreinador mudada = antes.mudar(id, g -> g.comMemoria(new Memoria("#teimoso", true, true, false, "minecraft:savanna", 12, 3, 2, "Zeca")));
		final EquipeTreinador lida = EquipeTreinador.CODEC.parse(JsonOps.INSTANCE, gravar(mudada)).getOrThrow();
		assertEquals(new Memoria("#teimoso", true, true, false, "minecraft:savanna", 12, 3, 2, "Zeca"), lida.achar(id).memoria());
		assertEquals("sopro_teste", lida.achar(id).individuo().golpeDeCompadre());
		assertEquals("vagalo|m|", lida.achar(id).individuo().quemEnsinou());
		assertEquals(Memoria.NOVA, lida.equipe().get(0).memoria());
	}

	@Test
	void acharMudarESem() {
		final EquipeTreinador eq = equipe(EquipeTreinador.VAGAS_EQUIPE + 2);
		assertEquals(2, eq.reservas().size());
		final UUID reserva = eq.reservas().get(1).id();
		assertEquals(reserva, eq.achar(reserva).id());
		assertNull(eq.achar(UUID.randomUUID()));
		assertEquals(5 + EquipeTreinador.VAGAS_EQUIPE - 1, eq.maiorNivel(), "os dois do plantel são mais fortes, mas o Mestre só olha o bando");
		assertEquals(1, EquipeTreinador.VAZIA.maiorNivel());
		final EquipeTreinador menos = eq.sem(reserva);
		assertNotNull(menos);
		assertEquals(eq.total() - 1, menos.total());
		assertNull(menos.achar(reserva));
		assertNull(eq.sem(UUID.randomUUID()));
		final EquipeTreinador um = equipe(1);
		assertNull(um.sem(um.equipe().get(0).id()), "o último do bando não sai");
	}

	@Test
	void oInicialFicaMarcadoENaoSeRepete() {
		final EquipeTreinador eq = new EquipeTreinador(List.of(), List.of(), true, false).comInicial(galeto("pirococo", 1));
		assertTrue(eq.equipe().get(0).memoria().inicial());
		assertFalse(eq.comCapturado(galeto("taturico", 3)).equipe().get(1).memoria().inicial());
	}

	@Test
	void quemCapturouAntesDeEscolherOInicialAindaEscolhe() {
		EquipeTreinador eq = new EquipeTreinador(List.of(), List.of(), true, false).comCapturado(galeto("taturico", 9));
		final EquipeTreinador depois = eq.comInicial(galeto("pirococo", 1));
		assertEquals(List.of("pirococo", "taturico"), depois.equipe().stream().map(EquipeTreinador.Guardado::especie).toList(), "o inicial entra na frente");
		assertTrue(depois.escolheuInicial());
		while (eq.equipe().size() < EquipeTreinador.VAGAS_EQUIPE)
			eq = eq.comCapturado(galeto("vagalo", 4));
		final EquipeTreinador cheio = eq.comInicial(galeto("pirococo", 1));
		assertEquals(eq.equipe(), cheio.equipe(), "com o bando cheio ninguém sai do lugar");
		assertTrue(cheio.reservas().get(0).memoria().inicial());
	}

	@Test
	void copiaDoIndividuoEIndependente() {
		final Individuo a = Individuo.novo(DadosGaletocraft.get().especie("pirococo"), RND, 20);
		a.escolherGolpes(List.of("x", "y"));
		a.aprenderComCompadre("z", "");
		final Individuo b = a.copia();
		assertNotSame(a, b);
		assertEquals(a.golpesEscolhidos(), b.golpesEscolhidos());
		assertEquals("z", b.golpeDeCompadre());
		for (Atributo t : Atributo.values())
			assertEquals(a.sangue(t), b.sangue(t));
		b.definirNivel(50);
		b.ganharTempera(Atributo.HP, 30);
		b.escolherGolpes(List.of("w"));
		assertEquals(20, a.nivel());
		assertEquals(0, a.tempera(Atributo.HP));
		assertEquals(List.of("x", "y"), a.golpesEscolhidos());
	}

	@Test
	void apelidoLimpo() {
		assertEquals("Zé do Ovo", Apelidos.limpar("  Zé   do Ovo "));
		assertEquals("cVermelho", Apelidos.limpar("#\u00a7cVermelho"));
		assertEquals(Apelidos.TAMANHO, Apelidos.limpar("a".repeat(60)).length());
		assertEquals("", Apelidos.limpar(null));
	}

	@Test
	void trocadoGuardaSoOPrimeiroDono() {
		final Memoria m = Memoria.NOVA.comFavorito(true).trocadoPor("Zeca");
		assertEquals("Zeca", m.primeiroDono());
		assertFalse(m.favorito());
		assertEquals("Zeca", m.trocadoPor("Bia").primeiroDono());
	}

	@Test
	void aEstrelaTrancaOGaleto() {
		final EquipeTreinador eq = equipe(3);
		final UUID id = eq.equipe().get(1).id();
		final EquipeTreinador comEstrela = eq.favoritar(id);
		assertTrue(comEstrela.achar(id).memoria().favorito());
		assertFalse(comEstrela.achar(id).podeSair());
		assertNull(comEstrela.sem(id), "favorito não é solto nem trocado");
		assertNotNull(comEstrela.favoritar(id).sem(id), "sem a estrela ele pode sair");
		assertNull(eq.favoritar(UUID.randomUUID()));
		assertFalse(eq.achar(id).memoria().favorito(), "a equipe de antes não muda");
	}

	@Test
	void trocarOBandoInteiroGuardaAOrdemENaoPerdeNinguem() {
		final EquipeTreinador eq = equipe(EquipeTreinador.VAGAS_EQUIPE + 4);
		final UUID fica = eq.equipe().get(3).id(), a = eq.reservas().get(2).id(), b = eq.reservas().get(0).id();
		final EquipeTreinador novo = eq.comBando(List.of(a, fica, UUID.randomUUID(), b, a));
		assertEquals(List.of(a, fica, b), novo.equipe().stream().map(EquipeTreinador.Guardado::id).toList());
		assertEquals(eq.total(), novo.total());
		for (EquipeTreinador.Guardado g : eq.todos())
			assertNotNull(novo.achar(g.id()));
		assertEquals(eq.total(), novo.todos().stream().map(EquipeTreinador.Guardado::id).distinct().count(), "ninguém repetido");
		assertNull(eq.comBando(List.of(UUID.randomUUID())), "time sem ninguém não troca");
		assertNull(eq.comBando(List.of()));
	}

	@Test
	void trocarDeLugarNoBandoEComOPlantel() {
		final EquipeTreinador eq = equipe(EquipeTreinador.VAGAS_EQUIPE + 2);
		final UUID a = eq.equipe().get(0).id(), c = eq.equipe().get(2).id(), r = eq.reservas().get(1).id();
		final EquipeTreinador ordem = eq.trocar(a, c);
		assertEquals(c, ordem.equipe().get(0).id(), "dois do bando trocam a ordem");
		assertEquals(a, ordem.equipe().get(2).id());
		assertEquals(eq.reservas(), ordem.reservas());
		for (EquipeTreinador entra : List.of(eq.trocar(a, r), eq.trocar(r, a))) {
			assertEquals(r, entra.equipe().get(0).id(), "um do plantel entra na vaga do outro, em qualquer ordem do pedido");
			assertEquals(a, entra.reservas().get(1).id());
			assertEquals(eq.total(), entra.total());
		}
		assertNull(eq.trocar(a, a));
		assertNull(eq.trocar(eq.reservas().get(0).id(), r), "dois do plantel não trocam");
		assertNull(eq.trocar(a, UUID.randomUUID()));
	}

	/** Lê a equipe como o jogo lê do arquivo do jogador (Fabric): o que não abre é avisado no registro, e o que abriu fica. */
	private static EquipeTreinador lerDoArquivo(JsonElement equipe) {
		final JsonObject dados = new JsonObject();
		dados.add("equipe", equipe);
		return Codec.<String, EquipeTreinador>dispatchedMap(Codec.STRING, k -> EquipeTreinador.CODEC).promotePartial(erro -> {})
				.parse(JsonOps.INSTANCE, dados).getOrThrow().get("equipe");
	}

	@Test
	void umGaletoEstragadoNaoLevaOBandoJunto() {
		final EquipeTreinador antes = equipe(8);
		final Map<String, Consumer<JsonObject>> estragos = new LinkedHashMap<>();
		estragos.put("sem identidade", g -> g.remove("id"));
		estragos.put("sem indivíduo", g -> g.remove("individuo"));
		estragos.put("sem nível", g -> g.getAsJsonObject("individuo").remove("nivel"));
		estragos.put("nível que não é número", g -> g.getAsJsonObject("individuo").addProperty("nivel", "doze"));
		estragos.put("golpes que não são lista", g -> g.getAsJsonObject("individuo").addProperty("golpes", 3));
		estragos.put("memória trocada", g -> g.addProperty("memoria", "nada"));
		for (Map.Entry<String, Consumer<JsonObject>> e : estragos.entrySet())
			for (String fila : List.of("equipe", "reservas")) {
				final JsonObject salvo = gravar(antes).getAsJsonObject();
				e.getValue().accept(salvo.getAsJsonArray(fila).get(1).getAsJsonObject());
				final EquipeTreinador lida = lerDoArquivo(salvo);
				assertNotNull(lida, e.getKey());
				assertTrue(lida.escolheuInicial() && lida.recebeuPena(), e.getKey() + ": as marcas do treinador ficam");
				final UUID ruim = (fila.equals("equipe") ? antes.equipe() : antes.reservas()).get(1).id();
				for (EquipeTreinador.Guardado g : antes.todos())
					if (!g.id().equals(ruim))
						assertNotNull(lida.achar(g.id()), e.getKey() + ", em " + fila + ": os outros continuam");
			}
	}

	@Test
	void galetoDeMundoAntigoOuDeOutraVersaoAbre() {
		final EquipeTreinador antes = equipe(2);
		final EquipeTreinador.Guardado velho = antes.equipe().get(0);
		velho.individuo().ganharTempera(Atributo.HP, 30);
		final JsonObject salvo = gravar(antes).getAsJsonObject(), g = salvo.getAsJsonArray("equipe").get(0).getAsJsonObject(), ind = g.getAsJsonObject("individuo");
		// antes de 21/11: chaves "ivs"/"evs", nada de golpes nem de memória; e um campo que esta versão não conhece
		ind.add("ivs", ind.remove("sangue"));
		ind.add("evs", ind.remove("tempera"));
		ind.addProperty("campo_do_futuro", 7);
		g.remove("memoria");
		final JsonObject outro = salvo.getAsJsonArray("equipe").get(1).getAsJsonObject();
		outro.addProperty("especie", "galeto_que_nao_existe");
		outro.getAsJsonObject("individuo").addProperty("compadre", "golpe_que_nao_existe");
		final EquipeTreinador lida = lerDoArquivo(salvo);
		for (Atributo a : Atributo.values()) {
			assertEquals(velho.individuo().sangue(a), lida.equipe().get(0).individuo().sangue(a));
			assertEquals(velho.individuo().tempera(a), lida.equipe().get(0).individuo().tempera(a));
		}
		// a espécie que saiu do jogo continua guardada (volta a aparecer se voltar), e as contas não caem por causa dela
		assertEquals("galeto_que_nao_existe", lida.equipe().get(1).especie());
		assertEquals(List.of(), br.galetocraft.lacos.Compadres.ensina(lida.equipe().get(1), lida.equipe().get(0)));
		assertEquals(List.of(), br.galetocraft.lacos.Compadres.ensina(lida.equipe().get(0), lida.equipe().get(1)));
		assertEquals("galeto_que_nao_existe", Apelidos.nome(br.galetocraft.texto.Textos.Lingua.PT, lida.equipe().get(1)));
	}
}
