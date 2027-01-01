package br.galetocraft.teste.cena;

import br.galetocraft.client.golpe.EfeitosDosGolpes;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Efeitos;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.rinha.RedeRinha;
import br.galetocraft.rinha.RedeRinha.Momento;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Os efeitos de todos os golpes, sem Rinha: seis (ou doze) pares de galetos por foto, em dois andares, cada par com um golpe, e quatro fotos por
 * leva (preparo, caminho, batida e o que fica). GALETO_GOLPES = "1/4" (a parte), ids separados por vírgula, "sinais", "passivas" (o que fica em volta
 * de cada espécie e, na hora da batida, o estouro da passiva dela) ou "auras" (os estados e as marcas); GALETO_POR_FOTO = 6 ou 12, ou 1 para ver de perto.
 */
public final class GolpesCena implements CenaNoJogo {
	private static final String QUAIS = System.getenv().getOrDefault("GALETO_GOLPES", "1/1");
	private static final int POR_FOTO = Integer.parseInt(System.getenv().getOrDefault("GALETO_POR_FOTO", "6"));
	private static final int LARGO = POR_FOTO == 1 ? 1 : POR_FOTO > 6 ? 4 : 3, ANDARES = Math.max(1, POR_FOTO / LARGO), CASA = 7, ALTO = 5;
	/** Com um só por foto, a câmera chega perto e olha de quina, como na luta. GALETO_HORA: noon, midnight… */
	private static final boolean PERTO = POR_FOTO == 1;
	private static final String HORA = System.getenv().getOrDefault("GALETO_HORA", "noon");
	/** De que bloco é o chão de perto (GALETO_CHAO=snow_block para o gelo e a noite). */
	private static final String CHAO = System.getenv().getOrDefault("GALETO_CHAO", "grass_block");
	private static final double LONGE = Double.parseDouble(System.getenv().getOrDefault("GALETO_LONGE", "3.9"));
	/** Quantos ticks o golpe leva para bater, e em quais (contados da batida) sai uma foto. */
	private static final int ATE_BATER = 22;
	/** Em quantos ticks esta leva bate: no filme, o tempo do gesto dele, como na Rinha. */
	private int ateBater = ATE_BATER;
	/** GALETO_ESPECIE=vesperon: todos os golpes na mão deste, com o gesto e a receita que só ele tem. */
	private static final String QUEM = System.getenv("GALETO_ESPECIE");
	/** GALETO_ERRA=1: todos erram, para ver o golpe que passa do lado. */
	private static final boolean ERRA = System.getenv("GALETO_ERRA") != null;
	/** GALETO_LEVES=1: com os efeitos leves dos Ajustes. */
	private static final boolean LEVES = System.getenv("GALETO_LEVES") != null;
	/** GALETO_FILMA=1: em vez de fotos soltas, um quadro por tick, do primeiro ao último de GALETO_MOMENTOS (cada foto comum gasta um tick a mais). */
	private static final boolean FILMA = System.getenv("GALETO_FILMA") != null;
	/** GALETO_LARGO é a largura do filme, em pontos; GALETO_MIRA, quantos blocos a câmera mira acima do costume; GALETO_ACIMA, quanto ela fica acima de onde mira. */
	private static final int JANELA = Integer.parseInt(System.getenv().getOrDefault("GALETO_LARGO", "720"));
	private static final double MIRA = Double.parseDouble(System.getenv().getOrDefault("GALETO_MIRA", "0")), ACIMA = Double.parseDouble(System.getenv().getOrDefault("GALETO_ACIMA", "1.7"));
	/** Em que ticks fotografar, contando da batida. */
	private static final int[] FOTOS = momentos(System.getenv().getOrDefault("GALETO_MOMENTOS", "-7,-2,2,7"));

	private static int[] momentos(String quais) {
		final int[] m = java.util.Arrays.stream(quais.split(",")).mapToInt(Integer::parseInt).toArray();
		return FILMA ? java.util.stream.IntStream.rangeClosed(m[0], m[m.length - 1]).toArray() : m;
	}

	/** O que cada passiva deixa à vista em quem a tem, no jeito mais cheio dela. */
	private static final Map<String, String> AURA = Map.ofEntries(Map.entry("casca_grossa", "casca=1"), Map.entry("espinhos", "espinheiro=1"), Map.entry("sangue_quente", "sangue_quente=1"), Map.entry("pequeno_valente", "valente=1"),
			Map.entry("cura_ligeira", "gotas=1"), Map.entry("osso_duro", "osso=1"), Map.entry("pirococo", "fenix=1"), Map.entry("cocorion", "danca=1"), Map.entry("cocorrego", "mare=3"), Map.entry("cocorvolt", "nuvens=1"),
			Map.entry("wukoco", "bastao=2"), Map.entry("renacoco", "chamas=3"), Map.entry("quetzalcoco", "ventos=3"), Map.entry("alvorante", "ceu=3"), Map.entry("kintsugema", "emendas=5"), Map.entry("alectarion", "coroa=5465"),
			Map.entry("frankoco", "remendo=1"), Map.entry("esporoco", "simbiose=1"), Map.entry("corveu", "ilusao=1"), Map.entry("sirenoco", "notas=27"));
	/** E em quem a passiva pegou. */
	private static final Map<String, String> NELE = Map.of("oportunista", "presa=1", "cisnevao", "geada=1", "cabacoco", "selo=1", "karakanto", "laca=1", "cocorvolt", "paralisia=1", "esporoco", "envenenamento=1", "sirenoco", "encantado=1");
	/** Estas estouram no outro galeto (como em Auras.noOutro). */
	private static final Set<String> NO_OUTRO = Set.of("espinhos", "oportunista", "esporoco", "cocorvolt", "cabacoco", "cisnevao", "karakanto");
	private static final List<String> AURAS = List.of("queimadura=1", "envenenamento=1", "afogamento=1", "tontura=1", "paralisia=1", "congelamento=1", "escudo=1", "preso=1", "marca_de_brasa=1", "eco=1", "ceu=1", "ceu=2", "encantado=1", "presa=1", "mare=1",
			"nuvens=1", "brasas=1", "ilusao=1");

	private record Par(GaloEntity eu, GaloEntity ele) {}

	/** "osso_duro" em "sinal:passiva_osso_duro"; null nos golpes. */
	private static String daPassiva(String qual) {
		return qual.startsWith("sinal:passiva_") ? qual.substring(14) : null;
	}

	/** Uma espécie que tem esta passiva: a dona, ou a primeira das que a dividem. */
	private static String dono(String passiva) {
		for (Especie e : DadosGaletocraft.get().especies())
			if (passiva.equals(e.passivaId()))
				return e.id();
		return passiva;
	}

	@Override
	public void rodar(Palco palco) {
		final Map<String, Integer> quem = new LinkedHashMap<>(); // golpe → número da espécie que o usa na foto
		final Set<Integer> jaFoi = new HashSet<>();
		for (Especie e : DadosGaletocraft.get().adultas())
			for (Golpe g : DadosGaletocraft.get().golpes(e.numero()))
				if (!quem.containsKey(g.id()) || jaFoi.add(e.numero()))
					quem.put(g.id(), e.numero());
		palco.conferirIgual(Efeitos.get().golpes().size(), quem.size(), "todo golpe das fichas tem receita de efeito");
		final List<String> lista = new ArrayList<>();
		if (QUAIS.equals("sinais"))
			Efeitos.get().sinais().keySet().forEach(s -> lista.add("sinal:" + s));
		else if (QUAIS.equals("passivas"))
			Efeitos.get().sinais().keySet().stream().filter(s -> s.startsWith("passiva_")).forEach(s -> lista.add("sinal:" + s));
		else if (QUAIS.equals("auras"))
			AURAS.forEach(a -> lista.add("fica:" + a));
		else if (QUAIS.contains("/")) {
			final int parte = Integer.parseInt(QUAIS.split("/")[0]), de = Integer.parseInt(QUAIS.split("/")[1]);
			final List<String> todos = new ArrayList<>(Efeitos.get().golpes().keySet());
			lista.addAll(todos.subList(todos.size() * (parte - 1) / de, todos.size() * parte / de));
		} else
			lista.addAll(List.of(QUAIS.split(",")));
		palco.limpar();
		palco.contexto.getInput().resizeWindow(FILMA ? JANELA : 1920, FILMA ? 720 : 1080);
		palco.fazerNoCliente(mc -> {
			mc.options.hideGui = true;
			br.galetocraft.client.Opcoes.golpes(LEVES ? br.galetocraft.client.Opcoes.Golpes.LEVES : br.galetocraft.client.Opcoes.Golpes.CHEIOS);
		});
		final double largura = LARGO * CASA / 2.0;
		final int borda = (int) largura + 2;
		Vitrines.montar(palco, new Vitrines.Cenario(HORA, p -> {
			if (PERTO) {
				p.caixa(-14, -3, -12, 14, -2, 22, "dirt");
				p.caixa(-14, -1, -12, 14, -1, 22, CHAO);
				return;
			}
			for (int a = 0; a < ANDARES; a++) {
				p.caixa(-borda, a * ALTO - 1, -2, borda, a * ALTO - 1, 3, "grass_block");
				p.caixa(-borda, a * ALTO, 4, borda, a * ALTO + ALTO - 1, 4, "spruce_planks", "stripped_spruce_wood", "spruce_planks");
			}
		}));
		palco.comando("gamemode spectator @p");
		final double alto = ANDARES * ALTO, longe = Math.max(alto / 2 / Math.tan(Math.toRadians(35)), largura / Math.tan(Math.toRadians(35)) / 16 * 9) + 1.2;
		if (PERTO)
			Vitrines.olhar(palco, new Vec3(0, Vitrines.CHAO + 1, 0), LONGE, 24, 1.7);
		else
			Vitrines.olhar(palco, new Vec3(0, Vitrines.CHAO + alto / 2 - 0.5, 0), longe, 0, 0.4);
		int mostrados = 0, maisFaces = 0;
		for (int i = 0; i < lista.size(); i += POR_FOTO) {
			final List<String> leva = lista.subList(i, Math.min(lista.size(), i + POR_FOTO));
			final List<Par> pares = palco.noServidor(j -> {
				final List<Par> l = new ArrayList<>();
				for (int k = 0; k < leva.size(); k++) {
					final double x = largura - CASA / 2.0 - k % LARGO * CASA, y = Vitrines.CHAO + (ANDARES - 1 - k / LARGO) * ALTO;
					final String passiva = daPassiva(leva.get(k)), eu = passiva != null ? dono(passiva) : leva.get(k).startsWith("fica:") ? "taturico" : QUEM != null ? QUEM : DadosGaletocraft.get().especie(quem.getOrDefault(leva.get(k), 1)).id();
					final double meio = 1.6 + (PERTO ? br.galetocraft.rinha.AcessoRinha.pescoco(eu) / 2 : 0); // como na Rinha: o pescoçudo fica mais longe
					final GaloEntity a = Vitrines.galeto((ServerLevel) j.level(), eu, new Vec3(x + meio, y, 0), 90, 1);
					l.add(new Par(a, passiva == null && (leva.get(k).startsWith("sinal:") || leva.get(k).startsWith("fica:")) ? a : Vitrines.galeto((ServerLevel) j.level(), "taturico", new Vec3(x - meio, y, 0), -90, 1)));
				}
				l.forEach(p -> {
					j.level().addFreshEntity(p.eu());
					if (p.ele() != p.eu())
						j.level().addFreshEntity(p.ele());
				});
				return l;
			});
			if (FILMA) { // o miúdo de perto e o grandão de longe, e chegando para o lado dele: a cauda também entra no quadro
				final double porte = palco.noServidor(j -> (double) pares.getFirst().eu().alturaDoDesenho());
				final boolean soNele = nele(daPassiva(leva.getFirst())); // passiva que acontece no próprio galeto: ele no meio, e mais de perto
				Vitrines.olhar(palco, new Vec3(soNele ? 1.35 : Math.max(0, porte - 3) * 0.9, Vitrines.CHAO + 0.6 + porte * 0.25 + MIRA, 0), LONGE * (0.6 + 0.25 * porte) * (soNele ? 0.8 : 1), 24, ACIMA);
			}
			palco.esperar(6);
			ateBater = ATE_BATER;
			for (int k = 0; FILMA && k < leva.size(); k++)
				if (golpe(leva.get(k)) != null)
					ateBater = Math.max(ateBater, br.galetocraft.rinha.AcessoRinha.gesto(pares.get(k).eu().especie(), golpe(leva.get(k))).bate());
			mandar(palco, leva, pares, Momento.COMECOU, ateBater);
			int[] outras = {}; // no filme, as outras pancadas do mesmo golpe, contadas da primeira
			// o corpo faz o gesto junto; o apoio, que é mais curto, começa um pouco depois
			for (int k = 0; k < leva.size(); k++) {
				final var g = golpe(leva.get(k));
				if (g == null)
					continue;
				final GaloEntity eu = pares.get(k).eu();
				final var gesto = br.galetocraft.rinha.AcessoRinha.gesto(eu.especie(), g);
				if (gesto.bate() > ateBater)
					palco.log("DEVAGAR " + eu.especie() + " " + gesto);
				comeca.put(eu, new Object[] { gesto.nome(), Math.max(0, ateBater - gesto.bate()) });
				if (FILMA && !ERRA)
					outras = java.util.Arrays.stream(gesto.outras()).map(o -> o - gesto.bate()).toArray();
			}
			gestos(palco, 0);
			int t = 0, cenas = 0;
			final boolean soAuras = QUAIS.equals("auras");
			final int antes = FILMA ? ateBater - ATE_BATER : 0; // o preparo comprido entra inteiro no filme
			for (int f = -antes; f < FOTOS.length; f++) {
				final int ate = ateBater + FOTOS[0] + (f < 0 ? f : FOTOS[f] - FOTOS[0]);
				if (t < ateBater && ate >= ateBater) {
					andar(palco, t, ateBater);
					t = ateBater;
					bater(palco, leva, pares);
					if (outras.length > 0)
						mandar(palco, leva, pares, Momento.COMECOU, outras[0]);
				}
				andar(palco, t, ate);
				t = ate;
				for (int o = 0; o < outras.length; o++)
					if (t - ateBater == outras[o]) { // como na Rinha: a pancada chega, e a próxima já sai
						bater(palco, leva, pares);
						if (o + 1 < outras.length)
							mandar(palco, leva, pares, Momento.COMECOU, outras[o + 1] - outras[o]);
					}
				if (f == FOTOS.length - 1 || FILMA && t >= ateBater && cenas == 0) // no filme, a cena acaba antes do último quadro
					cenas = Math.max(cenas, palco.noCliente(mc -> soAuras ? EfeitosDosGolpes.testeAuras() : EfeitosDosGolpes.testeCenas()));
				if (FILMA)
					quadro(palco, String.format("golpes_%03d_%d", i / POR_FOTO, f + antes));
				else
					palco.foto(String.format("%03d_%d", i / POR_FOTO, f));
			}
			mostrados += cenas >= leva.size() ? leva.size() : 0;
			palco.log("LEVA " + i / POR_FOTO + " " + String.join(",", leva));
			final int faces = palco.noCliente(mc -> EfeitosDosGolpes.testeFaces()) / leva.size();
			palco.log("FACES " + faces + " por golpe");
			maisFaces = Math.max(maisFaces, faces);
			palco.fazerNoServidor(j -> pares.forEach(p -> {
				p.eu().discard();
				p.ele().discard();
			}));
			palco.esperar(FILMA ? 45 : 14); // no filme, o chão fica limpo antes do golpe seguinte
		}
		palco.conferirIgual(lista.size(), mostrados, "todos os efeitos pedidos apareceram");
		palco.conferir(maisFaces < (LEVES ? 15_000 : 40_000), "nenhum golpe pesa demais: a leva mais cheia teve " + maisFaces + " faces por golpe no mesmo quadro");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.contexto.getInput().resizeWindow(854, 480);
		Vitrines.montar(palco, null);
	}

	/** Quem ainda vai começar o gesto: o clipe e o tick. */
	private final Map<GaloEntity, Object[]> comeca = new java.util.HashMap<>();

	private static Golpe golpe(String id) {
		return DadosGaletocraft.get().adultas().stream().flatMap(e -> DadosGaletocraft.get().golpes(e.numero()).stream()).filter(g -> g.id().equals(id)).findFirst().orElse(null);
	}

	/** O que está na tela agora, sem gastar tick nenhum. */
	private static void quadro(Palco palco, String nome) {
		final java.nio.file.Path arquivo = java.nio.file.Path.of("screenshots", nome + ".png");
		palco.fazerNoCliente(mc -> net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget(), im -> {
			try (im) {
				java.nio.file.Files.createDirectories(arquivo.getParent());
				im.writeToFile(arquivo);
			} catch (java.io.IOException e) {
				throw new IllegalStateException(e);
			}
		}));
	}

	private void andar(Palco palco, int de, int ate) {
		for (int t = de + 1; t <= ate; t++) {
			palco.esperar(1);
			gestos(palco, t);
		}
	}

	private void gestos(Palco palco, int agora) {
		palco.fazerNoServidor(j -> comeca.entrySet().removeIf(e -> {
			if ((int) e.getValue()[1] > agora)
				return false;
			e.getKey().tocar((String) e.getValue()[0]);
			return true;
		}));
	}

	/** A passiva aparece no dono dela, e não no adversário? */
	private static boolean nele(String passiva) {
		return passiva != null && !NO_OUTRO.contains(passiva);
	}

	/** O golpe chega (ou passa do lado), e o outro sente. */
	private void bater(Palco palco, List<String> golpes, List<Par> pares) {
		mandar(palco, golpes, pares, ERRA ? Momento.PASSOU : Momento.BATEU, 0);
		palco.fazerNoServidor(j -> pares.forEach(p -> {
			if (p.ele() != p.eu())
				p.ele().tocar(ERRA ? "esquiva" : "dor");
		}));
	}

	private void mandar(Palco palco, List<String> golpes, List<Par> pares, Momento quando, int falta) {
		palco.fazerNoServidor(j -> {
			for (int k = 0; k < golpes.size(); k++) {
				final String passiva = daPassiva(golpes.get(k));
				final int eu = pares.get(k).eu().getId(), ele = pares.get(k).ele().getId();
				if (golpes.get(k).startsWith("fica:") || passiva != null && quando == Momento.COMECOU) { // o que fica em volta dos dois
					if (quando == Momento.COMECOU) {
						ServerPlayNetworking.send(j, new RedeRinha.Efeito(passiva == null ? golpes.get(k) : "fica:" + AURA.getOrDefault(passiva, ""), eu, ele, Momento.PASSOU, 0, 0));
						if (passiva != null)
							ServerPlayNetworking.send(j, new RedeRinha.Efeito("fica:" + NELE.getOrDefault(passiva, ""), ele, eu, Momento.PASSOU, 0, 0));
					}
				} else {
					ServerPlayNetworking.send(j, new RedeRinha.Efeito(golpes.get(k), eu, nele(passiva) ? eu : ele, quando, falta, 1));
					if ("osso_duro".equals(passiva)) // o coração de sobra se quebra na hora do estouro
						ServerPlayNetworking.send(j, new RedeRinha.Efeito("fica:", eu, ele, Momento.PASSOU, 0, 0));
				}
			}
		});
	}
}
