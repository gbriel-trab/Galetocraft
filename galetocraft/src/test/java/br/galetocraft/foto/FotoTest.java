package br.galetocraft.foto;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Stream;

import br.galetocraft.MinecraftLigado;
import br.galetocraft.client.foto.PanoRenderer;
import br.galetocraft.client.foto.Revelar;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.Papel;
import br.galetocraft.foto.Album.Moldura;
import br.galetocraft.foto.Foto.Clima;
import br.galetocraft.foto.Foto.Hora;
import br.galetocraft.foto.Olhar.Vista;
import br.galetocraft.mundo.MundoDeVerdade;
import br.galetocraft.texto.Textos.Lingua;
import br.galetocraft.vila.Aprendizes;
import br.galetocraft.vila.DadosDaVila;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.Povos;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** O fotógrafo da praça: o álbum e as molduras, quando vale cada cena, e se há desenho para toda foto que alguém possa tirar. */
@ExtendWith(MinecraftLigado.class)
class FotoTest {
	private static final Path RECURSOS = Path.of("src/main/resources/assets/galetocraft");
	/** Aonde vão os biomas do Minecraft que só entram por família. */
	private static final Map<String, List<String>> POR_FAMILIA = Map.of("beira_mar", List.of("ocean", "deep_ocean", "cold_ocean", "deep_cold_ocean", "lukewarm_ocean", "deep_lukewarm_ocean", "warm_ocean"),
			"brasa", List.of("nether_wastes", "crimson_forest", "warped_forest", "soul_sand_valley", "basalt_deltas"), "fim",
			List.of("the_end", "end_highlands", "end_midlands", "small_end_islands", "end_barrens"), "campo", List.of("the_void"));

	private static Foto foto(String especie, Pose pose, Cena cena, int dia) {
		return new Foto(especie, pose, "campo", Hora.DIA, Clima.LIMPO, false, "", "biome.minecraft.plains", dia, Optional.ofNullable(cena), "");
	}

	private static Foto foto(String especie, int dia) {
		return foto(especie, Pose.CANTANDO, null, dia);
	}

	private static JsonObject json(Path qual) throws Exception {
		try (Reader r = Files.newBufferedReader(qual)) {
			return JsonParser.parseReader(r).getAsJsonObject();
		}
	}

	// ---------------------------------------------------------------- o álbum

	@Test
	void aPrimeiraFotoSeColaSozinhaEAsUltimasFicamNoRolo() {
		Album a = Album.VAZIO.com(foto("vagalo", 1));
		assertEquals(1, a.retratos().get("vagalo").dia());
		a = a.com(foto("vagalo", 2)).com(foto("vagalo", Pose.VOANDO, Cena.NO_AR, 3));
		assertEquals(1, a.retratos().get("vagalo").dia(), "a segunda não toma o lugar da primeira");
		assertEquals(3, a.cenas().get(Cena.NO_AR).dia());
		a = a.com(foto("taturico", Pose.DORMINDO, Cena.SONO, 4));
		assertTrue(a.retratos().get("taturico").cena().isEmpty(), "no retrato só interessa quem é");
		assertEquals(Optional.of(Cena.SONO), a.cenas().get(Cena.SONO).cena());
		assertEquals(List.of(4, 3, 2, 1), a.rolo().stream().map(Foto::dia).toList());
		for (int i = 5; i <= 20; i++)
			a = a.com(foto("vagalo", i));
		assertEquals(Album.ROLO, a.rolo().size());
		assertEquals(20, a.rolo().getFirst().dia());
		assertEquals(1, a.retratos().get("vagalo").dia());
	}

	@Test
	void umaDoRoloTomaOLugarDaQueEstaNoAlbum() {
		final Album a = Album.VAZIO.com(foto("vagalo", Pose.VOANDO, Cena.NO_AR, 1)).com(foto("vagalo", 2)).com(foto("vagalo", Pose.VOANDO, Cena.NO_AR, 3)).com(foto("taturico", 4));
		assertEquals(2, a.colando(2, false).retratos().get("vagalo").dia());
		assertEquals(3, a.colando(1, true).cenas().get(Cena.NO_AR).dia());
		assertTrue(a.colando(1, false).retratos().get("vagalo").cena().isEmpty());
		assertEquals(4, a.colando(2, false).rolo().size(), "ela continua no rolo");
		assertEquals(a, a.colando(2, true), "não era cena nenhuma");
		assertEquals(a, a.colando(4, false));
		assertEquals(a, a.colando(-1, false));
	}

	/** Cinco páginas de retratos e duas de cenas: cada uma, cheia, dá a sua moldura, e em qualquer ordem. */
	@Test
	void cadaPaginaCheiaDaUmaMoldura() {
		assertEquals(7, Album.paginas());
		assertEquals(Moldura.values().length - 1, Album.paginas(), "uma moldura por página, além da de papel");
		assertEquals(List.of(12, 12, 12, 12, DadosGaletocraft.get().totalEspecies() - 48, 6, 6), java.util.stream.IntStream.range(0, 7).mapToObj(Album::cabem).toList());
		assertEquals(List.of(-1, 0, 1, 5, 6, 2, 3, 4), java.util.Arrays.stream(Moldura.values()).map(Moldura::pagina).toList(), "a de laca, a de casca e a da noite são das páginas que vieram depois; as outras continuam das suas");
		Album a = Album.VAZIO;
		assertTrue(a.ganhou(Moldura.PAPEL));
		assertEquals(Moldura.PAPEL, a.comMoldura(Moldura.LATAO).moldura(), "ainda não é dela");
		for (Especie e : DadosGaletocraft.get().especies()) {
			assertEquals(e.lugar() > 12, a.ganhou(Moldura.PALHA), "antes do nº " + e.lugar());
			assertEquals(e.lugar() > 24, a.ganhou(Moldura.BARRO), "antes do nº " + e.lugar());
			assertEquals(e.lugar() > 36, a.ganhou(Moldura.LACA), "antes do nº " + e.lugar());
			assertEquals(e.lugar() > 48, a.ganhou(Moldura.CASCA), "antes do nº " + e.lugar());
			assertFalse(a.ganhou(Moldura.NOITE), "antes do nº " + e.lugar());
			a = a.com(foto(e.id(), e.lugar()));
		}
		assertTrue(a.ganhou(Moldura.BARRO) && a.ganhou(Moldura.LACA) && a.ganhou(Moldura.CASCA) && a.ganhou(Moldura.NOITE) && !a.ganhou(Moldura.MOSAICO));
		assertEquals(Moldura.PALHA, a.comMoldura(Moldura.PALHA).moldura());
		for (int i = Cena.values().length - 1; i >= 0; i--) {
			assertEquals(i < 6, a.ganhou(Moldura.LATAO));
			assertFalse(a.ganhou(Moldura.MOSAICO));
			a = a.com(foto("pirococo", Pose.CANTANDO, Cena.values()[i], i));
		}
		for (Moldura m : Moldura.values())
			assertEquals(m, a.comMoldura(m).moldura());
	}

	/** O álbum salvo na 0.23 não anotava as molduras: as páginas que estavam cheias naquele tempo continuam valendo, e nenhuma outra. */
	@Test
	void quemJaTinhaAMolduraNaoAPerdeComAOrdemNova() {
		final Map<String, Foto> r = new HashMap<>();
		for (Especie e : DadosGaletocraft.get().especies())
			if (e.numero() <= 12 || e.numero() > 36 && e.numero() <= 41) // a primeira página e a última daquele tempo
				r.put(e.id(), foto(e.id(), e.numero()));
		final JsonObject novo = (JsonObject) Album.CODEC.encodeStart(JsonOps.INSTANCE, new Album(r, Map.of(), List.of(), Moldura.PALHA, Set.of())).getOrThrow();
		final JsonObject velho = novo.deepCopy();
		velho.remove("ganhas");
		final Album a = Album.CODEC.parse(JsonOps.INSTANCE, velho).getOrThrow();
		assertEquals(Set.of(Moldura.PAPEL, Moldura.PALHA, Moldura.CASCA), a.ganhas());
		assertEquals(Moldura.PALHA, a.moldura());
		// daí em diante ficam anotadas: salvo de novo, nada muda
		assertEquals(a, Album.CODEC.parse(JsonOps.INSTANCE, Album.CODEC.encodeStart(JsonOps.INSTANCE, a).getOrThrow()).getOrThrow());
		// e quem nunca teve não ganha por isso
		assertEquals(Set.of(Moldura.PAPEL), Album.CODEC.parse(JsonOps.INSTANCE, novo).getOrThrow().ganhas());
	}

	// ---------------------------------------------------------------- as cenas

	private static Vista vista(String especie, Pose pose, Papel papel, String... mais) {
		final Set<String> s = Set.of(mais);
		return new Vista(especie, pose, papel, s.contains("par"), s.contains("escuro"), s.contains("gente"), s.contains("molhado"), s.contains("neve"), s.contains("aurora") ? Hora.AMANHECER : Hora.DIA,
				s.contains("lua"));
	}

	/** Cada cena sozinha, e o que chega perto dela sem ser. */
	@Test
	void asDozeCenas() {
		final Map<Cena, Vista> certas = Map.ofEntries(Map.entry(Cena.SONO, vista("castoroco", Pose.DORMINDO, Papel.MORADOR)), Map.entry(Cena.PAR, vista("pirococo", Pose.DANCANDO, Papel.PLATEIA, "par")),
				Map.entry(Cena.LUZ, vista("vagalo", Pose.OLHANDO, Papel.MATO, "escuro")), Map.entry(Cena.TRABALHO, vista("castoroco", Pose.TRABALHANDO, Papel.COMPANHIA)),
				Map.entry(Cena.AURORA, vista("taturico", Pose.CANTANDO, Papel.MORADOR, "aurora")), Map.entry(Cena.REVOADA, vista("libeloco", Pose.ANDANDO, Papel.VIAJANTE)),
				Map.entry(Cena.AMIZADE, vista("mariposoco", Pose.OLHANDO, Papel.MORADOR, "gente")), Map.entry(Cena.BANHO, vista("axococo", Pose.OLHANDO, Papel.MATO, "molhado")),
				Map.entry(Cena.NO_AR, vista("cocorion", Pose.VOANDO, Papel.MATO)), Map.entry(Cena.CARA, vista("quetzalcoco", Pose.OLHANDO, Papel.CHEFE)),
				Map.entry(Cena.SERENATA, vista("sirenoco", Pose.CANTANDO, Papel.MATO, "lua")), Map.entry(Cena.NEVE, vista("renacoco", Pose.ANDANDO, Papel.MATO, "neve")));
		assertEquals(Cena.values().length, certas.size());
		certas.forEach((c, v) -> assertEquals(List.of(c), Olhar.cenas(v)));
		for (Vista v : List.of(vista("castoroco", Pose.DORMINDO, Papel.MATO), vista("pirococo", Pose.DANCANDO, Papel.PLATEIA), vista("vagalo", Pose.OLHANDO, Papel.MATO),
				vista("vagalo", Pose.DORMINDO, Papel.MATO, "escuro"), vista("quartzalo", Pose.OLHANDO, Papel.MATO, "escuro"), vista("taturico", Pose.CANTANDO, Papel.MORADOR),
				vista("taturico", Pose.OLHANDO, Papel.MORADOR, "aurora", "lua"), vista("wukoco", Pose.BRIGANDO, Papel.RIVAL)))
			assertEquals(List.of(), Olhar.cenas(v), "" + v);
	}

	/** Uma vista pode ser várias cenas: sai a que ainda falta; se nenhuma falta, a primeira. */
	@Test
	void saiACenaQueFalta() {
		final List<Cena> valem = Olhar.cenas(vista("vagalo", Pose.CANTANDO, Papel.MATO, "escuro", "aurora", "neve"));
		assertEquals(List.of(Cena.LUZ, Cena.AURORA, Cena.NEVE), valem);
		Album a = Album.VAZIO;
		for (Cena c : valem) {
			assertEquals(Optional.of(c), Olhar.qual(valem, a));
			a = a.com(foto("vagalo", Pose.CANTANDO, c, 1));
		}
		assertEquals(Optional.of(Cena.LUZ), Olhar.qual(valem, a));
		assertEquals(Optional.empty(), Olhar.qual(List.of(), a));
	}

	@Test
	void aLuzSegueORelogio() {
		assertEquals(List.of(Hora.AMANHECER, Hora.AMANHECER, Hora.DIA, Hora.DIA, Hora.TARDE, Hora.TARDE, Hora.NOITE, Hora.NOITE, Hora.AMANHECER),
				Stream.of(23000, 0, 1000, 24000 * 7 + 6000, 11400, 13000, 13200, 22700, 22800).map(Hora::de).toList());
	}

	/** Todo bioma do Minecraft tem o seu fundo, e nenhum nome da lista está errado. */
	@Test
	void todoBiomaTemUmaTerraPintada() throws Exception {
		final Set<String> doJogo = new TreeSet<>(), daLista = new TreeSet<>();
		MundoDeVerdade.REGISTROS.lookupOrThrow(Registries.BIOME).listElementIds().forEach(k -> doJogo.add(k.identifier().getPath()));
		json(Path.of("src/main/resources/galetocraft_dados/foto.json")).getAsJsonObject("fundos").entrySet().forEach(e -> {
			for (JsonElement b : e.getValue().getAsJsonArray()) {
				final String nome = b.getAsString();
				assertEquals(e.getKey(), Fundos.de(l -> l.contains(nome)), nome);
				if (!nome.startsWith("#"))
					assertTrue(daLista.add(nome), nome + " aparece duas vezes");
			}
		});
		assertTrue(doJogo.containsAll(daLista), "não existe: " + daLista.stream().filter(b -> !doJogo.contains(b)).toList());
		POR_FAMILIA.values().forEach(daLista::addAll);
		assertEquals(doJogo, daLista, "todo bioma tem de estar em foto.json, pelo nome ou pela família");
		assertEquals("campo", Fundos.de(l -> false));
	}

	// ---------------------------------------------------------------- os desenhos

	private static final AcervoDosArquivos ACERVO = new AcervoDosArquivos();

	private static void folha(String nome, int larg, int alt) {
		final Revelar.Imagem i = ACERVO.imagem(nome);
		assertEquals(larg + "x" + alt, i.larg() + "x" + i.alt(), nome);
	}

	private static void figura(String grupo, String nome, String folha) {
		final Revelar.Corte c = ACERVO.corte(grupo, nome);
		assertNotNull(c, grupo + " " + nome);
		final Revelar.Imagem i = ACERVO.imagem(folha);
		assertTrue(c.x() >= 0 && c.y() >= 0 && c.x() + c.larg() <= i.larg() && c.y() + c.alt() <= i.alt(), grupo + " " + nome + " sai da folha");
		int cheios = 0;
		for (int y = 0; y < c.alt(); y++)
			for (int x = 0; x < c.larg(); x++)
				cheios += i.cor()[(c.y() + y) * i.larg() + c.x() + x] >>> 24 > 127 ? 1 : 0;
		assertTrue(cheios > c.larg() * c.alt() / 8, grupo + " " + nome + " está vazia");
	}

	/** Povo novo precisa de {@code python3 ferramentas/gerar_fundos.py <povo>} e {@code python3 ferramentas/gerar_fotos.py gente}. */
	@Test
	void todaTerraETodaGenteTemDesenho() {
		for (String terra : Stream.concat(DadosDaVila.estilos().stream(), Fundos.doMato().stream()).toList())
			for (String hora : Set.of(Fundos.GRUTA, "brasa", "fim").contains(terra) ? List.of("dia") : List.of("dia", "tarde", "noite"))
				folha("fundo/" + terra + "_" + hora, Revelar.LARG, Revelar.ALT);
		for (String f : List.of("chuva", "neve", "lua", "poleiro"))
			folha("frente/" + f, Revelar.LARG, Revelar.ALT);
		final Set<String> corpos = new TreeSet<>();
		Povos.todos().forEach(p -> {
			p.gente().forEach(c -> corpos.add(c.cara().substring(c.cara().indexOf('/') + 1)));
			Aprendizes.caras(p).forEach(c -> corpos.add(c.substring(c.indexOf('/') + 1)));
		});
		for (Oficio o : Oficio.values())
			for (int i = 0; i < o.corpos; i++)
				corpos.add(o.id() + "_" + i);
		assertTrue(corpos.size() >= 148, "" + corpos.size());
		corpos.forEach(c -> figura("gente", c, "gente"));
		for (String e : List.of("nota", "notas", "z", "Z", "lascas", "lasca", "faisca", "brilho"))
			figura("enfeites", e, "enfeites");
	}

	/** Todos em todas as poses, mais a cara de perto; e em toda foto o galeto aparece por cima da terra. */
	@Test
	void todaFotoSeRevela() {
		final List<String> terras = Stream.concat(DadosDaVila.estilos().stream().sorted(), Fundos.doMato().stream()).toList();
		int i = 0;
		for (Especie e : DadosGaletocraft.get().especies()) {
			final Revelar.Imagem folha = ACERVO.imagem("galeto/" + e.id()), luz = ACERVO.imagem("galeto/" + e.id() + "_luz");
			assertEquals(folha.larg() + "x" + folha.alt(), luz.larg() + "x" + luz.alt(), e.id());
			figura(e.id(), "cara", "galeto/" + e.id());
			for (Pose p : Pose.values()) {
				figura(e.id(), p.id(), "galeto/" + e.id());
				final Hora hora = Hora.values()[i % 4];
				final Foto f = new Foto(e.id(), p, terras.get(i % terras.size()), hora, Clima.values()[i % 3], i % 5 == 0, "", "", 1, Optional.empty(), "");
				final int[] com = Revelar.foto(f, ACERVO), sem = Revelar.foto(new Foto("ninguem", p, f.fundo(), hora, f.clima(), false, "", "", 1, Optional.empty(), ""), ACERVO);
				int dele = 0;
				for (int k = 0; k < com.length; k++)
					dele += com[k] != sem[k] ? 1 : 0;
				assertTrue(dele > com.length / 25, "quase não aparece: " + f + ": " + dele);
				i++;
			}
			assertArrayEquals(Revelar.foto(foto(e.id(), 3), ACERVO), Revelar.foto(foto(e.id(), 3), ACERVO), "a mesma foto sai sempre igual");
		}
	}

	/** Ninguém sai com a crista ou o rabo cortados: a figura não chega às beiras da foto, nem sozinha nem nas cenas (menos na cara de perto, que enche a foto). */
	@Test
	void ninguemSaiCortado() {
		final Set<String> cortados = new TreeSet<>();
		for (Especie e : DadosGaletocraft.get().especies()) {
			for (Pose p : Pose.values())
				naBeira(new Foto(e.id(), p, "campo", Hora.DIA, Clima.LIMPO, false, "", "", 1, Optional.empty(), ""), cortados);
			for (Cena c : List.of(Cena.PAR, Cena.AMIZADE, Cena.SERENATA, Cena.SONO, Cena.REVOADA))
				for (Pose p : switch (c) {
					case PAR -> List.of(Pose.DANCANDO);
					case SERENATA -> List.of(Pose.CANTANDO);
					case SONO -> List.of(Pose.DORMINDO);
					case REVOADA -> List.of(Pose.ANDANDO, Pose.VOANDO, Pose.OLHANDO);
					default -> List.of(Pose.values());
				})
					naBeira(new Foto(e.id(), p, "campo", Hora.DIA, Clima.LIMPO, false, "", "", 1, Optional.of(c), c == Cena.PAR ? "ninguem" : c == Cena.AMIZADE ? "edo_2" : ""), cortados);
		}
		assertEquals(Set.of(), cortados);
	}

	private static void naBeira(Foto f, Set<String> cortados) {
		final int[] com = Revelar.foto(f, ACERVO), sem = Revelar.foto(new Foto("ninguem", f.pose(), f.fundo(), f.hora(), f.clima(), false, "", "", 1, f.cena(), f.outro()), ACERVO);
		String onde = "";
		for (int i = 0; i < Revelar.LARG; i++)
			if (com[i] != sem[i]) {
				onde += " em cima";
				break;
			}
		for (int y = 0; y < Revelar.ALT && !onde.contains("lado"); y++)
			if (com[y * Revelar.LARG] != sem[y * Revelar.LARG] || com[(y + 1) * Revelar.LARG - 1] != sem[(y + 1) * Revelar.LARG - 1])
				onde += " de lado";
		if (!onde.isEmpty())
			cortados.add(f.especie() + " " + f.pose() + f.cena().map(c -> " " + c).orElse("") + onde);
	}

	/** As doze cenas saem com tudo: quem dança tem o par, e a pessoa ao lado aparece mesmo que o corpo dela não esteja na folha. */
	@Test
	void todaCenaSeRevela() {
		for (Cena c : Cena.values())
			for (String outro : c == Cena.PAR ? List.of("cocorrego") : c == Cena.AMIZADE ? List.of("edo_2", "bodega_1", "alguem_de_outro_mod") : List.of("")) {
				final Foto f = new Foto("vagalo", Pose.CANTANDO, "praia", Hora.NOITE, Clima.LIMPO, false, "", "", 1, Optional.of(c), outro);
				final int[] com = Revelar.foto(f, ACERVO);
				assertFalse(java.util.Arrays.equals(com, Revelar.foto(f.semCena(), ACERVO)) && c != Cena.TRABALHO && c != Cena.AURORA && c != Cena.NEVE && c != Cena.NO_AR, "a cena não muda nada: " + c);
				if (!outro.isEmpty())
					assertFalse(java.util.Arrays.equals(com, Revelar.foto(new Foto("vagalo", Pose.CANTANDO, "praia", Hora.NOITE, Clima.LIMPO, false, "", "", 1, Optional.of(c), "ninguem"), ACERVO)) && c == Cena.PAR,
							"falta o par");
			}
	}

	/** A pintura é desenhada à parte: tem de cair em cima da lona e parar embaixo do rolo (ferramentas/gerar_fotografo.py). */
	@Test
	void aPinturaCabeNaArmacao() throws Exception {
		final List<double[]> largas = new ArrayList<>();
		for (JsonElement x : json(RECURSOS.resolve("models/block/fotografo/armacao.json")).getAsJsonArray("elements")) {
			final JsonArray de = x.getAsJsonObject().getAsJsonArray("from"), ate = x.getAsJsonObject().getAsJsonArray("to");
			if (ate.get(0).getAsDouble() - de.get(0).getAsDouble() == PanoRenderer.LARGO)
				largas.add(new double[] { de.get(1).getAsDouble(), ate.get(1).getAsDouble(), de.get(2).getAsDouble(), ate.get(2).getAsDouble() });
		}
		assertEquals(2, largas.size(), "a lona e o rolo");
		final double[] lona = largas.get(largas.get(0)[0] == -16 ? 0 : 1), rolo = largas.get(largas.get(0)[0] == -16 ? 1 : 0);
		assertEquals(-16, lona[0]);
		assertEquals(PanoRenderer.LONA, lona[2] - 8, "a face da lona");
		assertEquals(PanoRenderer.ALTO, rolo[0] + 16, "o rolo tapa o alto da pintura");
		assertTrue(lona[1] >= rolo[0] && rolo[2] < lona[2] && rolo[3] > lona[3]);
	}

	/** O pano, o tapete, os dois passos, a máquina e quem fotografa: nada fica em cima de nada, para qualquer lado. */
	@Test
	void oEstudioSeMontaParaOsQuatroLados() {
		final BlockPos tapete = new BlockPos(10, 64, -7);
		for (Direction frente : Direction.Plane.HORIZONTAL) {
			final BlockPos meio = tapete.relative(frente, -1).above(), maquina = PanoBlock.maquina(tapete, frente);
			assertEquals(tapete, PanoBlock.tapete(meio, frente));
			assertEquals(meio, PanoBlock.daMaquina(maquina, frente.getOpposite()));
			final List<BlockPos> nove = PanoBlock.nove(meio, frente), chao = PanoBlock.chao(tapete, frente).toList(), postos = PanoBlock.postos(maquina, frente).toList();
			assertEquals(9, Set.copyOf(nove).size());
			assertEquals(meio, nove.get(4));
			assertEquals(14, Set.copyOf(chao).size());
			assertTrue(chao.containsAll(nove.subList(0, 3)) && chao.contains(tapete) && chao.contains(maquina), "" + chao);
			assertTrue(chao.stream().allMatch(p -> p.getY() == 64) && postos.stream().noneMatch(chao::contains));
		}
	}

	// ---------------------------------------------------------------- os textos

	@Test
	void tudoTemNome() {
		final Set<String> faltam = new HashSet<>();
		for (Lingua l : Lingua.values()) {
			final java.util.function.Consumer<String> tem = k -> {
				if (!l.textos().containsKey("galetocraft." + k))
					faltam.add(l + " " + k);
			};
			for (Pose p : Pose.values())
				tem.accept("foto.pose." + p.id());
			for (Hora h : Hora.values())
				tem.accept("foto.quando." + h.getSerializedName());
			for (Moldura m : Moldura.values())
				tem.accept("album.moldura." + m.id());
			for (Cena c : Cena.values()) {
				tem.accept("foto.cena." + c.id());
				tem.accept("foto.cena." + c.id() + ".dica");
			}
			for (int i = 1; i <= 4; i++)
				tem.accept("foto.fala." + i);
		}
		assertEquals(Set.of(), faltam);
		for (Moldura m : Moldura.values())
			for (String resto : List.of("", "_mini"))
				assertTrue(Files.exists(RECURSOS.resolve("textures/gui/sprites/foto/moldura_" + m.id() + resto + ".png")), m.id() + resto);
	}

	/** O nome da vila vai na foto em poucas letras e volta inteiro, para se ler na língua de quem abre o álbum. */
	@Test
	void oLugarVoltaInteiro() {
		for (String estilo : DadosDaVila.estilos())
			for (String tamanho : List.of("vila", "cidade")) {
				final Component nome = DadosDaVila.nome(estilo, tamanho, new BlockPos(300, 70, -90), 77);
				final String guardado = Foto.lugar(nome);
				assertTrue(guardado.length() < 120 && guardado.contains("|"), guardado);
				assertEquals(nome.getContents(), new Foto("vagalo", Pose.PARADO, estilo, Hora.DIA, Clima.LIMPO, false, "", guardado, 1, Optional.empty(), "").onde().getContents());
			}
		assertEquals("", Foto.lugar(Component.literal("Um lugar")));
	}

	// ---------------------------------------------------------------- o disco e a rede

	private static <T> T viaja(StreamCodec<? super RegistryFriendlyByteBuf, T> codec, T v) {
		final RegistryFriendlyByteBuf ida = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY), volta = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		codec.encode(ida, v);
		final byte[] antes = ByteBufUtil.getBytes(ida);
		final T veio = codec.decode(ida);
		assertEquals(0, ida.readableBytes(), "leu tudo");
		codec.encode(volta, veio);
		assertEquals(antes.length, volta.readableBytes());
		assertEquals(v, veio);
		return veio;
	}

	@Test
	void osRecadosChegamIguais() {
		final BlockPos onde = new BlockPos(-3000, 70, 512);
		final Foto f = new Foto("frankoco", Pose.EXIBINDO, "edo", Hora.TARDE, Clima.NEVE, true, "Trovão", "galetocraft.a|galetocraft.b", 41, Optional.of(Cena.AMIZADE), "edo_3");
		viaja(Estudio.Abrir.CODEC, new Estudio.Abrir(onde, true));
		for (Pose p : Pose.values())
			viaja(Estudio.Posar.CODEC, new Estudio.Posar(onde, new UUID(4, 9), p));
		for (Estudio.Pedido p : Estudio.Pedido.values())
			viaja(Estudio.Pedir.CODEC, new Estudio.Pedir(onde, p));
		viaja(Estudio.Revelou.CODEC, new Estudio.Revelou(f, true, false, Optional.of(Moldura.BARRO)));
		viaja(Estudio.Revelou.CODEC, new Estudio.Revelou(foto("vagalo", 0), false, true, Optional.empty()));
		viaja(Estudio.Colar.CODEC, new Estudio.Colar(7, true, f));
		for (Moldura m : Moldura.values())
			viaja(Estudio.Emoldurar.CODEC, new Estudio.Emoldurar(m));
		viaja(MaquinaEmprestada.Mirar.CODEC, new MaquinaEmprestada.Mirar(2.5f, true));
		viaja(MaquinaEmprestada.NaLente.CODEC, MaquinaEmprestada.NaLente.NADA);
		for (Cena c : Cena.values())
			viaja(MaquinaEmprestada.NaLente.CODEC, new MaquinaEmprestada.NaLente(812, false, Optional.of(c), true));
	}

	/** O álbum mais cheio que pode haver ainda cabe no que o Minecraft deixa mandar de uma vez, e volta igual do disco. */
	@Test
	void oAlbumCheioCabeEVolta() {
		Album a = Album.VAZIO;
		final String nome = "Ç".repeat(20), lugar = Foto.lugar(DadosDaVila.nome("fazenda", "cidade", BlockPos.ZERO, 5));
		for (Especie e : DadosGaletocraft.get().especies())
			a = a.com(new Foto(e.id(), Pose.TRABALHANDO, "beira_mar", Hora.AMANHECER, Clima.CHUVA, true, nome, lugar, 99999, Optional.empty(), ""));
		for (Cena c : Cena.values())
			a = a.com(new Foto("quetzalcoco", Pose.TRABALHANDO, "beira_mar", Hora.AMANHECER, Clima.CHUVA, true, nome, lugar, 99999, Optional.of(c), "kassena_aprendiz0_2"));
		a = a.comMoldura(Moldura.LATAO);
		viaja(Album.REDE, a);
		final var b = Unpooled.buffer();
		Album.REDE.encode(b, a);
		assertTrue(b.readableBytes() < 14_000, b.readableBytes() + " bytes");
		final Codec<Album> disco = Album.CODEC;
		assertEquals(a, disco.parse(NbtOps.INSTANCE, disco.encodeStart(NbtOps.INSTANCE, a).getOrThrow()).getOrThrow());
		assertEquals(Album.VAZIO, disco.parse(NbtOps.INSTANCE, new CompoundTag()).getOrThrow());
	}

	/** Só se oferece no estúdio o que cada um sabe fazer; quem não cisca é só quem não tem pernas. */
	@Test
	void osVinteEQuatroSabemPosar() {
		final Set<String> naoSabem = new TreeSet<>();
		for (Especie e : DadosGaletocraft.get().especies())
			for (Pose p : Pose.DO_ESTUDIO)
				if (!Sessao.sabe(e.id(), p))
					naoSabem.add(e.id() + " " + p.id());
		assertEquals(Set.of("libeloco ciscando", "wukoco ciscando"), naoSabem);
	}
}
