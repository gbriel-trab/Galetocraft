package br.galetocraft.balanca;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.MinecraftLigado;
import br.galetocraft.balanca.Recordes.Bateu;
import br.galetocraft.balanca.Recordes.Linha;
import br.galetocraft.balanca.Recordes.Marca;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;
import br.galetocraft.galo.Peso;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** O livro da balança: 48 recordes no mundo, com o nome de quem trouxe. */
@ExtendWith(MinecraftLigado.class)
class RecordesTest {
	private static final long SEMENTE = 20261226;
	private static final UUID ANA = new UUID(1, 1), BIA = new UUID(2, 2);

	private static Especie especie(String id) {
		return DadosGaletocraft.get().especie(id);
	}

	private static Marca marca(int peso, UUID quem, int qual) {
		return new Marca(peso, "Taturico", quem == ANA ? "Ana" : "Bia", Optional.of(quem), Optional.of(new UUID(9, qual)));
	}

	/** Um livro novo não é uma lista em branco: gente das vilas já pesou os seus, e uma pessoa bate logo as primeiras marcas. */
	@Test
	void comecaComGenteDasVilas() {
		final RandomSource sorte = RandomSource.create(3);
		final Set<String> donos = new HashSet<>();
		assertEquals(DadosGaletocraft.get().totalEspecies(), new Recordes().todas(SEMENTE).size(), "toda espécie, duas marcas cada");
		for (long semente = 0; semente < 12; semente++)
			for (Linha l : new Recordes().todas(semente)) {
				final Especie e = especie(l.especie());
				if (Regras.lendario(e.raridade())) {
					assertTrue(l.maior().isEmpty() && l.menor().isEmpty(), "a Lenda ninguém trouxe ainda");
					continue;
				}
				final Marca maior = l.maior().orElseThrow(), menor = l.menor().orElseThrow();
				assertTrue(maior.quem().isEmpty() && menor.quem().isEmpty() && !maior.dono().isEmpty() && !menor.dono().isEmpty());
				assertTrue(maior.peso() < Peso.maior(e) && maior.peso() > e.pesoKg() * 10 && menor.peso() > Peso.menor(e) && menor.peso() < e.pesoKg() * 10, l.toString());
				donos.add(maior.dono());
				donos.add(menor.dono());
				int maiores = 0, menores = 0;
				for (int i = 0; i < 3000; i++) {
					final int peso = Peso.de(e, Individuo.novo(e, sorte, 10));
					maiores += peso > maior.peso() ? 1 : 0;
					menores += peso < menor.peso() ? 1 : 0;
				}
				assertTrue(maiores > 3000 * 0.03 && maiores < 3000 * 0.27, e.id() + ": " + maiores + " de 3000 já batem " + maior);
				assertTrue(menores > 3000 * 0.03 && menores < 3000 * 0.27, e.id() + ": " + menores + " de 3000 já batem " + menor);
			}
		assertTrue(donos.size() > 60, "gente de muitos lugares: " + donos);
		assertEquals(new Recordes().todas(SEMENTE), new Recordes().todas(SEMENTE), "o mesmo mundo tem sempre as mesmas marcas");
		assertNotEquals(new Recordes().todas(SEMENTE), new Recordes().todas(SEMENTE + 1), "e outro mundo, outras");
	}

	@Test
	void soMudaQuandoAlguemBate() {
		final Recordes livro = new Recordes();
		final Especie e = especie("taturico");
		final Linha antes = livro.linha(e, SEMENTE);
		assertFalse(livro.trouxe(e, marca(75, ANA, 1), SEMENTE, 3).algum(), "um de peso comum não bate nada");
		assertFalse(livro.trouxe(e, marca(antes.maior().get().peso(), ANA, 1), SEMENTE, 3).algum(), "empatar não tira o nome de ninguém");
		assertFalse(livro.trouxe(e, marca(antes.menor().get().peso(), ANA, 1), SEMENTE, 3).algum());
		assertEquals(antes, livro.linha(e, SEMENTE));
		assertFalse(livro.isDirty(), "quem não bate não muda o livro");

		final Marca pesado = marca(93, ANA, 1), leve = marca(57, BIA, 2);
		assertEquals(new Bateu(true, false), livro.trouxe(e, pesado, SEMENTE, 3));
		assertEquals(new Linha("taturico", Optional.of(pesado), antes.menor()), livro.linha(e, SEMENTE));
		assertEquals(new Bateu(false, true), livro.trouxe(e, leve, SEMENTE, 4));
		assertEquals(new Linha("taturico", Optional.of(pesado), Optional.of(leve)), livro.linha(e, SEMENTE));
		assertTrue(livro.isDirty());
		assertTrue(pesado.de(ANA) && !pesado.de(BIA) && !antes.menor().get().de(ANA));
		assertEquals(new Recordes().linha(especie("vagalo"), SEMENTE), livro.linha(especie("vagalo"), SEMENTE), "o das outras espécies não muda");
	}

	/** O dono do recorde volta à balança com outro nome: continua sendo dele, e o livro passa a dizer o nome novo. */
	@Test
	void oDonoDoRecordeTrocaDeNome() {
		final Recordes livro = new Recordes();
		final Especie e = especie("taturico");
		livro.trouxe(e, marca(93, ANA, 1), SEMENTE, 3);
		final Marca outroNome = new Marca(93, "Bolão", "Ana", Optional.of(ANA), Optional.of(new UUID(9, 1)));
		assertFalse(livro.trouxe(e, outroNome, SEMENTE, 9).algum(), "não é recorde de novo");
		assertEquals(outroNome, livro.linha(e, SEMENTE).maior().orElseThrow());
		assertEquals("Bolão", livro.linha(e, SEMENTE).maior().get().galeto());
	}

	@Test
	void aPrimeiraLendaFicaComOsDois() {
		final Recordes livro = new Recordes();
		final Especie e = especie("quetzalcoco");
		assertEquals(new Bateu(true, true), livro.trouxe(e, marca(1800, ANA, 1), SEMENTE, 3));
		assertEquals(new Bateu(false, true), livro.trouxe(e, marca(1700, BIA, 2), SEMENTE, 3));
		assertEquals(1800, livro.linha(e, SEMENTE).maior().orElseThrow().peso());
	}

	@Test
	void oLivroSeGrava() {
		final Recordes livro = new Recordes();
		livro.trouxe(especie("taturico"), marca(93, ANA, 1), SEMENTE, 3);
		livro.trouxe(especie("quetzalcoco"), marca(1700, BIA, 2), SEMENTE, 5);
		final Recordes lido = Recordes.CODEC.parse(NbtOps.INSTANCE, Recordes.CODEC.encodeStart(NbtOps.INSTANCE, livro).getOrThrow()).getOrThrow();
		assertEquals(livro.todas(SEMENTE), lido.todas(SEMENTE));
		assertEquals(Recordes.CODEC.encodeStart(NbtOps.INSTANCE, livro).getOrThrow(), Recordes.CODEC.encodeStart(NbtOps.INSTANCE, lido).getOrThrow());
	}

	/** Quem está no largo e quem atende nas lojas têm o que dizer dos dois recordes, nas duas línguas. */
	@Test
	void oPovoTemOQueDizer() {
		for (Lingua l : Lingua.values())
			for (String tipo : List.of("maior", "menor")) {
				for (int i = 1; i <= 3; i++)
					assertTrue(l.textos().containsKey("galetocraft.balanca.povo." + tipo + "." + i), l + " " + tipo + " " + i);
				assertTrue(l.textos().containsKey("galetocraft.comercio.fala.balanca." + tipo + ".2"), l + " " + tipo);
			}
	}
}
