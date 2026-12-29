package br.galetocraft.mato;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.spawn.HabitatGaletos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

/** Despojos, bravos, ninhos e a trilha: as contas e os arquivos deles. */
class VidaNoMatoTest {
	private static final Identifier CIMA = Identifier.parse("overworld"), NETHER = Identifier.parse("the_nether"), FIM = Identifier.parse("the_end");
	private static final Path DADOS = Path.of("build/resources/main/data/galetocraft");

	private static Especie especie(String id) {
		return DadosGaletocraft.get().especie(id);
	}

	private static int conta(List<ItemStack> l, Item qual) {
		return l.stream().filter(i -> i.is(qual)).mapToInt(ItemStack::getCount).sum();
	}

	@Test
	void todoGaletoDeixaCarnePenaEOMaterialDele() {
		final RandomSource sorte = RandomSource.create(7);
		for (Especie e : DadosGaletocraft.get().especies()) {
			final Despojos.DaEspecie d = Despojos.de(e.id());
			for (int k = 0; k < 40; k++) {
				final List<ItemStack> l = Despojos.daRinha(e, 10, false, CIMA, sorte).coisas();
				final int carne = conta(l, Items.CHICKEN) + conta(l, Items.COOKED_CHICKEN), penas = conta(l, Items.FEATHER);
				assertTrue(carne >= 1 && carne <= 3, e.id() + ": " + carne + " carnes");
				assertTrue(penas >= 1 && penas <= 3, e.id() + ": " + penas + " penas");
				assertTrue(conta(l, d.deixa().getItem()) >= 1, e.id() + " não deixou o material dele");
			}
		}
	}

	@Test
	void quemEDeFogoDeixaACarneAssada() {
		final RandomSource sorte = RandomSource.create(1);
		assertTrue(conta(Despojos.carneEPenas(especie("pirococo"), sorte), Items.COOKED_CHICKEN) > 0);
		assertEquals(0, conta(Despojos.carneEPenas(especie("pirococo"), sorte), Items.CHICKEN));
		assertTrue(conta(Despojos.carneEPenas(especie("cocorrego"), sorte), Items.CHICKEN) > 0);
	}

	@Test
	void quantoMaisRaroMaiorAChanceDoRaro() {
		assertEquals(10, Despojos.chanceDoRaro("Comum", false));
		assertEquals(20, Despojos.chanceDoRaro("Comum", true), "bravo vale o dobro");
		assertEquals(25, Despojos.chanceDoRaro("Raro", false));
		assertEquals(50, Despojos.chanceDoRaro("Raro", true));
		assertEquals(50, Despojos.chanceDoRaro("Épico", false));
		assertEquals(50, Despojos.chanceDoRaro("Mítico", false));
		for (Especie e : DadosGaletocraft.get().especies())
			if (Regras.lendario(e.raridade()))
				assertEquals(100, Despojos.chanceDoRaro(e.raridade(), true), e.id());
			else
				assertTrue(Despojos.chanceDoRaro(e.raridade(), false) >= 10, e.id() + " tem raridade sem chance: " + e.raridade());
	}

	@Test
	void oRaroVemNaMedida() {
		final RandomSource sorte = RandomSource.create(3);
		int raros = 0;
		for (int k = 0; k < 10_000; k++)
			if (Despojos.daRinha(especie("taturico"), 10, false, CIMA, sorte).raro())
				raros++;
		assertEquals(1000, raros, 120);
	}

	@Test
	void nivelAltoRendeMaisENetherEFimDaoOQueEDeLa() {
		final RandomSource sorte = RandomSource.create(5);
		int fraco = 0, forte = 0, la = 0, noFim = 0;
		for (int k = 0; k < 2000; k++) {
			fraco += conta(Despojos.daRinha(especie("taturico"), 5, false, CIMA, sorte).coisas(), Items.RAW_IRON);
			forte += conta(Despojos.daRinha(especie("taturico"), 50, false, CIMA, sorte).coisas(), Items.RAW_IRON);
			la += Despojos.daRinha(especie("salambrasa"), 5, false, NETHER, sorte).coisas().size();
			noFim += conta(Despojos.daRinha(especie("vagalo"), 5, true, FIM, sorte).coisas(), Items.SHULKER_SHELL);
		}
		assertEquals(2, (forte - fraco) / 2000.0, 0.1, "nível 50: mais dois do material");
		assertTrue(la >= 2000 * 4, "no Nether vem sempre mais uma coisa");
		assertEquals(400, noFim, 90, "bravo no Fim: concha de shulker em 20 de 100");
	}

	@Test
	void xpDeGenteCresceComONivel() {
		assertEquals(5, Despojos.xpDaRinha(1));
		assertEquals(15, Despojos.xpDaRinha(50));
	}

	@Test
	void bravoBicaPoucoEAguentaPouco() {
		assertEquals(2, Bravos.bicada(1));
		assertEquals(7, Bravos.bicada(50), "três corações e meio sem armadura, no pior caso do mato");
		assertTrue(Bravos.canseira(1) <= 16 && Bravos.canseira(50) <= 41);
		for (Especie e : DadosGaletocraft.get().especies())
			assertEquals(!e.primeiraForma() && (e.raridade().equals("Comum") || e.raridade().equals("Raro")), Bravos.deBriga(e), e.id() + " (" + e.raridade() + ")");
	}

	@Test
	void cadaLugarTemNinhoSoDele() {
		assertEquals(List.of("fim", "nether", "fundo", "caverna", "frio", "morro", "seco", "agua", "mata", "campo"), Achados.lugares());
		final RandomSource sorte = RandomSource.create(11);
		final Set<List<Leitura.Monte>> bons = new HashSet<>();
		for (Achados.Lugar l : Achados.LUGARES) {
			assertTrue(l.comum().size() >= 4 && bons.add(l.bom()), l.id());
			int total = 0;
			for (int k = 0; k < 2000; k++) {
				final List<ItemStack> tem = Achados.noNinho(l, sorte);
				assertTrue(tem.size() >= 2 && tem.size() <= 4 && !tem.get(0).is(tem.get(1).getItem()), l.id() + ": " + tem);
				total += tem.size();
			}
			assertEquals(2.3, total / 2000.0, 0.06, l.id() + ": 25 em 100 têm uma boa, 5 em 100 uma ótima");
		}
	}

	@Test
	void netherFimEFundoTemQuemAnde() {
		final Set<String> lugares = new TreeSet<>();
		int comuns = 0;
		for (Especie e : DadosGaletocraft.get().especies()) {
			lugares.addAll(HabitatGaletos.andaPor(e.id()));
			if (!HabitatGaletos.andaPor(e.id()).isEmpty() && Bravos.deBriga(e))
				comuns++;
		}
		assertEquals(new TreeSet<>(List.of("fundo", "minecraft:the_end", "minecraft:the_nether")), lugares);
		assertTrue(comuns >= 9, "só " + comuns + " comuns andam por lá");
	}

	@Test
	void aTrilhaPedeTodosOsLugaresETodasAsEspecies() throws IOException {
		assertEquals(new TreeSet<>(Achados.lugares()), new TreeSet<>(meta("ninhos").getAsJsonObject("criteria").keySet()));
		final Set<String> especies = new TreeSet<>();
		DadosGaletocraft.get().especies().forEach(e -> especies.add(e.id()));
		assertEquals(especies, new TreeSet<>(meta("despojos").getAsJsonObject("criteria").keySet()));
		final JsonObject textos = ler(Path.of("build/resources/main/assets/galetocraft/lang/en_us.json"));
		final List<String> ids = new ArrayList<>();
		try (Stream<Path> l = Files.list(DADOS.resolve("advancement/trilha"))) {
			l.forEach(f -> ids.add(f.getFileName().toString().replace(".json", "")));
		}
		for (String id : ids) {
			assertTrue(textos.has("galetocraft.trilha." + id + ".titulo") && textos.has("galetocraft.trilha." + id + ".como"), id + " sem texto");
			final JsonObject m = meta(id);
			assertEquals(id.equals("raiz"), !m.has("parent"), id);
			if (m.has("parent"))
				assertTrue(ids.contains(m.get("parent").getAsString().replace("galetocraft:trilha/", "")), id + " vem de uma meta que não existe");
		}
		assertFalse(ids.isEmpty());
	}

	private static JsonObject meta(String id) throws IOException {
		return ler(DADOS.resolve("advancement/trilha/" + id + ".json"));
	}

	private static JsonObject ler(Path a) throws IOException {
		return JsonParser.parseString(Files.readString(a)).getAsJsonObject();
	}
}
