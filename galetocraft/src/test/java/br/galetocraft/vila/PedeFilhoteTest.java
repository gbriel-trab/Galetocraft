package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Familia;
import br.galetocraft.captura.Linhagem;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.galo.Individuo;
import br.galetocraft.galo.Individuo.Sexo;
import br.galetocraft.lacos.Mato;
import br.galetocraft.ninho.NinhoRegras;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** O papel do quadro que pede um filhote de ninho. */
class PedeFilhoteTest {
	private static final int DIAS = Pedido.FILHOTE.dias();
	private static final Pessoa QUEM = new Pessoa(Oficio.MORADOR, 0, "", net.minecraft.network.chat.Component.empty());

	private static Guardado filhote(String especie, int sangue, boolean doNinho, boolean comAvos) {
		final int[] s = new int[Atributo.values().length];
		java.util.Arrays.fill(s, sangue);
		final Guardado pai = new Guardado(UUID.randomUUID(), especie, Individuo.doOvo(s, Sexo.MACHO)), mae = new Guardado(UUID.randomUUID(), especie, Individuo.doOvo(s, Sexo.FEMEA));
		final Guardado g = new Guardado(UUID.randomUUID(), especie, Individuo.doOvo(s, Sexo.MACHO));
		if (!doNinho)
			return g;
		final Linhagem simples = linhagem(mae, pai);
		return g.comLinhagem(comAvos ? linhagem(mae.comLinhagem(simples), pai) : simples);
	}

	private static Linhagem linhagem(Guardado mae, Guardado pai) {
		return new Linhagem(Linhagem.arvore(mae, pai), List.of(mae.id(), pai.id()), "", List.of(), Optional.empty(), "", "", Familia.NENHUMA);
	}

	/** O papel fica os dias prometidos, troca de uma vez só e nunca promete dia nenhum. */
	@Test
	void oPapelFicaOsDiasQueDiz() {
		for (long lugar : new long[] { 0, 7, -13, Long.MIN_VALUE, Long.MAX_VALUE })
			for (long dia = 0; dia < 40; dia++) {
				final int faltam = PedeFilhote.faltam(dia, lugar);
				assertTrue(faltam >= 1 && faltam <= DIAS, lugar + " " + dia);
				assertEquals(PedeFilhote.vez(dia, lugar), PedeFilhote.vez(dia + faltam - 1, lugar), "no último dia ainda é o mesmo");
				assertEquals(PedeFilhote.vez(dia, lugar) + 1, PedeFilhote.vez(dia + faltam, lugar), "no seguinte, outro");
			}
	}

	/** Toda vila tem um galeto da terra que faz ninho, e o que ela pede é sempre um deles, na forma em que sai do ovo. */
	@Test
	void todaVilaPedeUmFilhoteDaTerra() {
		final RandomSource rnd = RandomSource.create(3);
		final Set<Integer> atributos = new HashSet<>();
		for (String estilo : DadosDaVila.estilos()) {
			final List<String> daTerra = DadosDaVila.galetos(estilo);
			for (int i = 0; i < 80; i++) {
				final PedeFilhote p = PedeFilhote.sortear(daTerra, QUEM, 2, false, rnd);
				assertNotNull(p, estilo);
				final var d = DadosGaletocraft.get();
				assertTrue(daTerra.stream().anyMatch(t -> d.primeiraFormaDe(d.especie(t)).id().equals(p.especie())) && NinhoRegras.fazNinho(d.especie(p.especie())), estilo + " " + p.especie());
				atributos.add(p.atributo());
			}
		}
		assertEquals(Atributo.values().length + 1, atributos.size(), "os seis atributos e o tanto faz");
		assertNull(PedeFilhote.sortear(List.of("wukoco"), QUEM, 2, false, rnd), "só Lenda: nenhum papel");
	}

	@Test
	void soServeQuemSaiuDeUmOvo() {
		final PedeFilhote simples = new PedeFilhote("axococo", PedeFilhote.TANTO_FAZ, QUEM, 2, false), forte = new PedeFilhote("axococo", Atributo.HP.ordinal(), QUEM, 2, false);
		assertTrue(simples.serve(filhote("axococo", 1, true, false)));
		assertFalse(simples.serve(filhote("axococo", 40, false, false)), "pego no mato, não");
		assertFalse(simples.serve(filhote("taturico", 40, true, false)), "outra espécie, não");
		assertTrue(forte.serve(filhote("axococo", PedeFilhote.sangue(), true, false)));
		assertFalse(forte.serve(filhote("axococo", PedeFilhote.sangue() - 1, true, false)));
		assertNull(new PedeFilhote("axococo", 99, QUEM, 2, false).precisa(), "número sem sentido vindo de fora");
	}

	@Test
	void maisGeracoesValemMais() {
		final PedeFilhote simples = new PedeFilhote("axococo", PedeFilhote.TANTO_FAZ, QUEM, 2, false), forte = new PedeFilhote("axococo", 0, QUEM, 2, false);
		assertEquals(60, simples.paga(filhote("axococo", 30, true, false)));
		assertEquals(80, simples.paga(filhote("axococo", 30, true, true)));
		assertEquals(80, forte.paga(filhote("axococo", 30, true, false)));
		assertEquals(100, forte.paga(filhote("axococo", 30, true, true)));
		assertEquals(100, forte.pagaMais());
	}

	@Test
	void oDeEstrelaEOUltimoFicam() {
		final Guardado a = filhote("axococo", 30, true, false), b = filhote("axococo", 30, true, false);
		final EquipeTreinador um = new EquipeTreinador(List.of(a), List.of(), true, true), dois = new EquipeTreinador(List.of(a, b), List.of(), true, true);
		assertEquals(Mato.Trava.ULTIMO, PedeFilhote.trava(um, a));
		assertEquals(Mato.Trava.NENHUMA, PedeFilhote.trava(dois, a));
	}
}
