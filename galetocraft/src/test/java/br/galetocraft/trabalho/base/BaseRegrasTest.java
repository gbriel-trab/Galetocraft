package br.galetocraft.trabalho.base;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.base.BaseRegras.Conta;
import br.galetocraft.trabalho.base.BaseRegras.Meta;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

/** Os números da base: o que a pedreira nunca dá, o que cada nível pede e entrega, e a base salva e lida de volta. */
class BaseRegrasTest {
	private static final List<Set<Item>> PODEM = List.of(Set.of(Items.COAL, Items.RAW_COPPER), Set.of(Items.COAL, Items.RAW_COPPER, Items.RAW_IRON),
			Set.of(Items.COAL, Items.RAW_COPPER, Items.RAW_IRON, Items.RAW_GOLD, Items.LAPIS_LAZULI, Items.REDSTONE),
			Set.of(Items.COAL, Items.RAW_COPPER, Items.RAW_IRON, Items.RAW_GOLD, Items.LAPIS_LAZULI, Items.REDSTONE));

	@Test
	void aPedreiraNuncaDaTesouro() {
		final RandomSource sorte = RandomSource.create(24);
		for (int nivel = 1; nivel <= 4; nivel++) {
			final Set<Item> vieram = new HashSet<>();
			int quantos = 0;
			for (int i = 0; i < 100_000; i++) {
				final Item m = BaseRegras.minerio(nivel, sorte);
				if (m != null) {
					vieram.add(m);
					quantos++;
				}
			}
			assertEquals(PODEM.get(nivel - 1), vieram, "talento de nível " + nivel);
			assertTrue(quantos > 3700 && quantos < 4300, "quatro em cada cem, e vieram " + quantos + " em cem mil");
		}
	}

	@Test
	void cadaMudaDaATora() {
		assertEquals(Items.OAK_LOG, BaseRegras.tora(Items.OAK_SAPLING));
		assertEquals(Items.MANGROVE_LOG, BaseRegras.tora(Items.MANGROVE_PROPAGULE));
		assertEquals(Items.CRIMSON_STEM, BaseRegras.tora(Items.CRIMSON_FUNGUS));
		for (String muda : BaseRegras.N.toras().keySet())
			assertNotNull(BaseRegras.tora(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(muda))), muda);
		for (Item outro : List.of(Items.OAK_LOG, Items.STONE, Items.POPPY, Items.BAMBOO, Items.AIR))
			assertNull(BaseRegras.tora(outro), outro.toString());
	}

	/** Cinco mimos diferentes dão 25%: nem mais que o cocho nem menos que um nível. E cada um tem ícone e vaga que fazem sentido. */
	@Test
	void osMimosSoSomamUmPouco() {
		assertEquals(5, BaseRegras.doMimo());
		assertEquals(5, Mimo.values().length);
		assertTrue(BaseRegras.doMimo() * Mimo.values().length <= BaseRegras.N.pressa().cocho(), "mimo é agrado, não substitui a comida");
		final Set<Item> icones = new HashSet<>();
		for (Mimo m : Mimo.values()) {
			assertTrue(icones.add(m.icone), m + " com ícone repetido");
			assertTrue(m == Mimo.MUSICA ? m.cabem == 0 : m.cabem > 0, m + " sem vaga");
		}
	}

	@Test
	void todoPostoTemOSeuTempo() {
		for (String posto : List.of("pedreira", "toco", "estaca", "bica", "fole", "dinamo", "pesqueiro"))
			assertTrue(BaseRegras.ticks(posto) >= 20, posto);
	}

	@Test
	void cadaNivelPedeTresCoisasEDaMais() {
		assertEquals(5, BaseRegras.nivelMaximo());
		for (int n = 1; n < 5; n++) {
			assertEquals(3, BaseRegras.metas(n).size(), "o nível " + (n + 1) + " pede três coisas");
			assertEquals(3, BaseRegras.metas(n).stream().map(Meta::conta).distinct().count());
			assertTrue(BaseRegras.raio(n + 1) > BaseRegras.raio(n));
			assertEquals(BaseRegras.nivel(n).pressa() + 5, BaseRegras.nivel(n + 1).pressa());
			assertEquals(BaseRegras.vagas(n) + 1, BaseRegras.vagas(n + 1));
		}
		assertEquals(List.of(12, 16, 20, 24, 32), java.util.stream.IntStream.rangeClosed(1, 5).map(BaseRegras::raio).boxed().toList());
		assertEquals(0, BaseRegras.vagas(1));
		assertTrue(BaseRegras.metas(5).isEmpty(), "no último nível não falta nada");
	}

	/** O que o nível 5 pede de Pluma também se paga com obra: quem não luta também chega lá. */
	@Test
	void quemNaoLutaTambemChegaAoFim() {
		assertTrue(BaseRegras.metas(4).stream().anyMatch(m -> m.conta() == Conta.PLUMA && m.ou() != null && m.ou().conta() == Conta.OBRA));
		for (int n = 1; n < 4; n++)
			assertTrue(BaseRegras.metas(n).stream().noneMatch(m -> m.conta() == Conta.PLUMA && m.ou() == null));
	}

	@Test
	void aBaseSalvaELidaEAMesma() {
		final Base b = Base.NOVA.comServicos(Talento.MINA, 12).comServicos(Talento.LENHA, 3).comObra().comMeta(Conta.BAU).comComida(9)
				.comFixo(new UUID(1, 2), new BlockPos(3, -60, 5));
		assertEquals(15, b.servicos());
		assertEquals(Set.of(Talento.MINA, Talento.LENHA), b.trabalhos());
		assertEquals(b, Base.CODEC.parse(JsonOps.INSTANCE, Base.CODEC.encodeStart(JsonOps.INSTANCE, b).getOrThrow()).getOrThrow());
		assertEquals(Base.NOVA, Base.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow(), "poleiro de um mundo antigo: uma base nova");
		assertEquals(Map.of(), b.comFixo(new UUID(1, 2), null).fixos());
	}

	@Test
	void subirDeNivelComecaMetasNovasEGuardaOResto() {
		final Base b = Base.NOVA.comServicos(Talento.PESCA, 100).comMeta(Conta.BAU).comMeta(Conta.POSTO).comMeta(Conta.MORADOR);
		assertEquals(b, b.comMeta(Conta.BAU), "uma meta feita não conta duas vezes");
		final Base sobe = b.subiu();
		assertEquals(2, sobe.nivel());
		assertEquals(16, sobe.raio());
		assertEquals(100, sobe.servicos());
		assertTrue(sobe.feitas().isEmpty());
		assertFalse(sobe.trabalhos().isEmpty());
	}
}
