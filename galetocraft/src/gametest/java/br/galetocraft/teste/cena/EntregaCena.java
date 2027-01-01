package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;

import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galo.Individuo;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import com.google.common.collect.Lists;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * GALETO_MODULO=Entrega GALETO_MUNDO=normal: as fotos da página e da entrega, em 1920 × 1080, num mundo de verdade, com relevo,
 * árvore e flor. GALETO_ENTREGA=captura,rinha,mapa escolhe as partes; com GALETO_MUNDO=inteiro há também "vila", o mapa em volta de
 * uma vila (de GALETO_ESTILO, se vier); "novos" são os três modelos de 28/12 no cascalho, de dia e com a coroa acesa ao
 * anoitecer; "primeiras" são as primeiras formas ao lado do Renacocó, e cada movimento delas em fotos seguidas. Só fotografa
 * (menos os olhos das primeiras formas, que aqui se conferem): quem confere são as outras cenas.
 */
public final class EntregaCena implements CenaNoJogo {
	private static final List<String> PARTES = List.of(System.getenv().getOrDefault("GALETO_ENTREGA", "captura,rinha,mapa").split(","));

	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		if (!List.of("normal", "inteiro").contains(System.getenv().getOrDefault("GALETO_MUNDO", "")))
			throw new AssertionError("esta cena pede GALETO_MUNDO=normal (ou inteiro, para o mapa com uma vila)");
		this.palco = palco;
		palco.contexto.getInput().resizeWindow(1920, 1080);
		palco.fazerNoCliente(mc -> MapaCena.normal());
		MapaCena.longe(palco, 8);
		Relogio.comandos(palco, "time set 2500", "weather clear", "gamerule fall_damage false");
		if (PARTES.contains("captura"))
			captura();
		if (PARTES.contains("rinha"))
			rinha();
		if (PARTES.contains("mapa"))
			mapa();
		if (PARTES.contains("vila"))
			vila();
		if (PARTES.contains("novos"))
			novos();
		if (PARTES.contains("primeiras"))
			primeiras();
		palco.comando("gamerule fall_damage true");
		palco.semNinguem();
		MapaCena.longe(palco, 5);
	}

	// ---------------------------------------------------------------- o lugar

	private int chao(int x, int z) {
		return palco.noServidor(p -> p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z));
	}

	/** Um lugar aberto e plano neste bioma: grama em volta, sem árvore nem água até esta distância. O jogador já fica lá. */
	private BlockPos campo(ResourceKey<Biome> bioma, int raio) {
		final BlockPos perto = palco.noServidor(p -> {
			final Pair<BlockPos, Holder<Biome>> dele = p.level().findClosestBiome3d(b -> b.is(bioma), BlockPos.ZERO.atY(80), 6400, 32, 64);
			return dele == null ? BlockPos.ZERO : dele.getFirst();
		});
		palco.comando("gamemode spectator @p"); // quem espera o mundo nascer não pode estar caindo: pousaria morto
		palco.comando("tp @p " + perto.getX() + " 160 " + perto.getZ());
		relogio(3); // gerar mundo de verdade pede todo o tempo que sobra do tique: com o relógio bem devagar, sobra
		palco.carregar(perto.getX() - 80, perto.getZ() - 80, perto.getX() + 80, perto.getZ() + 80);
		final BlockPos onde = palco.noServidor(p -> {
			BlockPos melhor = perto;
			double menos = Double.MAX_VALUE;
			for (int x = perto.getX() - 64; x <= perto.getX() + 64; x += 4)
				for (int z = perto.getZ() - 64; z <= perto.getZ() + 64; z += 4) {
					final double defeito = defeito(p.level(), bioma, x, z, raio);
					if (defeito < menos) {
						menos = defeito;
						melhor = new BlockPos(x, p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
					}
				}
			return melhor;
		});
		palco.log(bioma.identifier() + ": " + onde.toShortString());
		palco.semNinguem();
		ir(onde);
		palco.chegar();
		relogio(20);
		palco.comando("gamemode survival @p");
		palco.esperarAte(600, () -> palco.noCliente(mc -> mc.levelRenderer.hasRenderedAllSections()));
		return onde;
	}

	private void relogio(float tiques) {
		palco.fazerNoServidor(p -> p.level().getServer().tickRateManager().setTickRate(tiques));
	}

	/** O jogador no meio deste bloco, olhando para o sul. */
	private void ir(BlockPos onde) {
		palco.comando("tp @p " + (onde.getX() + 0.5) + " " + onde.getY() + " " + (onde.getZ() + 0.5) + " 0 0");
	}

	/** Quanto o chão sobe e desce em volta, com multa por árvore, por água e por pedaço de outro bioma. */
	private static double defeito(ServerLevel m, ResourceKey<Biome> bioma, int x, int z, int raio) {
		final int meio = m.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		double soma = 0;
		for (int dx = -raio; dx <= raio; dx += 2)
			for (int dz = -raio; dz <= raio; dz += 2) {
				final int h = m.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz);
				soma += Math.abs(h - meio);
				if (m.getHeight(Heightmap.Types.MOTION_BLOCKING, x + dx, z + dz) - h > 0)
					soma += 20;
				if (!m.getFluidState(new BlockPos(x + dx, h - 1, z + dz)).isEmpty())
					soma += 60;
				if (!m.getBiome(new BlockPos(x + dx, h, z + dz)).is(bioma))
					soma += 40;
			}
		return soma;
	}

	/** Um galeto parado ali, no chão, olhando para o norte. */
	private UUID nasce(String especieENivel, int x, int z) {
		final String[] e = especieENivel.split(":");
		palco.comando("summon galetocraft:" + e[0] + " " + (x + 0.5) + " " + chao(x, z) + " " + (z + 0.5) + " {Rotation:[180f,0f],NoAI:1b}");
		palco.esperar(5);
		return palco.noServidor(p -> {
			final GaloEntity g = Palco.galetos(p).stream().filter(o -> o.distanceToSqr(x + 0.5, o.getY(), z + 0.5) < 1).findFirst().orElseThrow();
			g.definirIndividuo(Individuo.novo(DadosGaletocraft.get().especie(e[0]), p.getRandom(), Integer.parseInt(e[1])));
			return g.getUUID();
		});
	}

	// ---------------------------------------------------------------- a captura

	private void captura() {
		final BlockPos onde = campo(Biomes.FLOWER_FOREST, 6);
		palco.bando("cocorak:12");
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItens.PENA_CAPTURA));
		});
		filme(onde, "dentro", "libeloco:8", true);
		filme(onde, "dentro_escapa", "axococo:8", false);
		Olhar.deFora(palco, -62, -10, 4);
		filme(onde, "fora", "espinhoco:8", true);
		palco.comando("time set midnight");
		filme(onde, "fora_noite", "mariposoco:8", true);
		Olhar.deDentro(palco);
		palco.comando("time set 2500");
	}

	/** Sem conversa, sem aviso de progresso e sem a faixa da captura anterior. */
	private void telaLimpa() {
		palco.fazerNoCliente(mc -> {
			mc.gui.getChat().clearMessages(true);
			mc.gui.setOverlayMessage(Component.empty(), false);
			mc.getToastManager().clear();
		});
	}

	private void filme(BlockPos onde, String nome, String quem, boolean pega) {
		palco.semNinguem();
		ir(onde);
		final UUID g = nasce(quem, onde.getX(), onde.getZ() + 4);
		RinhaNoPalco.mirar(palco, g, 0);
		telaLimpa();
		palco.esperar(10);
		PenaNoPalco.sorte(palco, pega);
		palco.conferir(palco.noServidor(p -> PenaNoPalco.tentar(p, RinhaNoPalco.achar(p, g))), nome + ": o feixe prende");
		for (int i = 0; i < 12; i++) {
			palco.esperar(4);
			palco.foto("captura_" + nome + "_" + (i < 10 ? "0" : "") + i);
		}
		PenaNoPalco.sorte(palco, null);
	}

	// ---------------------------------------------------------------- a Rinha

	private void rinha() {
		final BlockPos onde = campo(Biomes.MEADOW, 9);
		palco.bando("cocorvolt:34", "pirococo:32", "cocorrego:31");
		palco.fazerNoServidor(p -> {
			p.setAttached(Plumas.TIPO, Plumas.MESTRES.subList(0, 4));
			p.getInventory().clearContent();
			for (Item i : List.of(ModItens.PENA_CAPTURA, ModItens.BROA_DE_FUBA, ModItens.CALDO_DE_CANA, ModItens.CHA_DE_BOLDO))
				p.getInventory().add(new ItemStack(i, i == ModItens.PENA_CAPTURA ? 1 : 3));
		});
		final UUID g = nasce("salambrasa:33", onde.getX(), onde.getZ() + 6);
		RinhaNoPalco.mirar(palco, g, 0);
		telaLimpa();
		if (!LutaDeTeste.lancar(palco))
			throw new AssertionError("a Rinha não abriu");
		LutaDeTeste.suaVez(palco);
		palco.esperar(50); // a faixa "VS"
		palco.foto("rinha_lado");
		palco.fazerNoServidor(p -> AcessoRinha.deixar(p, 40, 35, "Queimadura"));
		palco.esperar(5);
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).abrirMenu("itens"));
		palco.esperar(3);
		palco.contexto.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT);
		palco.esperar(3);
		palco.foto("rinha_itens");
		LutaDeTeste.ateOFim(palco, true);
	}

	// ---------------------------------------------------------------- o mapa

	private void mapa() {
		noMapa(campo(Biomes.CHERRY_GROVE, 5), "mapa");
	}

	/** O mapa com uma vila dentro (GALETO_MUNDO=inteiro): a primeira que o jogo achar, ou a de GALETO_ESTILO. */
	private void vila() {
		final String estilo = System.getenv().getOrDefault("GALETO_ESTILO", "");
		final Vila v = palco.noServidor(p -> {
			for (int raio = 0; raio <= 9000; raio += 750)
				for (double giro = 0; giro < Math.TAU; giro += Math.PI / 6) {
					final Vila esta = Vilas.maisPerto(p.level(), BlockPos.containing(raio * Math.cos(giro), 64, raio * Math.sin(giro)), 800);
					if (esta != null && !esta.tamanho().equals("sitio") && (estilo.isEmpty() || esta.estilo().equals(estilo)))
						return esta;
				}
			throw new AssertionError("nenhuma vila " + estilo + " em 9.000 blocos");
		});
		palco.log("a vila do mapa: " + v);
		palco.comando("gamemode spectator @p");
		palco.comando("tp @p " + v.praca().getX() + " 160 " + v.praca().getZ());
		relogio(3);
		palco.carregar(v.praca().getX() - 112, v.praca().getZ() - 112, v.praca().getX() + 112, v.praca().getZ() + 112);
		ir(v.praca());
		palco.chegar();
		relogio(20);
		palco.comando("gamemode survival @p");
		palco.esperarAte(600, () -> palco.noCliente(mc -> mc.levelRenderer.hasRenderedAllSections()));
		noMapa(v.praca(), "vila");
	}

	/** O mapinha e o mapa grande daqui, com um galeto de cada duas espécies em volta. */
	private void noMapa(BlockPos onde, String nome) {
		palco.carregar(onde.getX() - 96, onde.getZ() - 96, onde.getX() + 96, onde.getZ() + 96); // os galetos nascem até lá
		final List<Especie> todas = Lists.newArrayList(DadosGaletocraft.get().especies());
		MapaCena.conhece(palco, todas.stream().map(Especie::id).toArray(String[]::new));
		int i = 0;
		for (Especie e : todas) {
			if (++i % 2 == 0)
				continue;
			final double giro = i * 2.4, raio = nome.equals("vila") ? 44 + 0.9 * i : 14 + 1.5 * i; // são 51 espécies: o último ainda cai no pedaço carregado
			nasce(e.id() + ":12", onde.getX() + (int) (raio * Math.cos(giro)), onde.getZ() + (int) (raio * Math.sin(giro)));
		}
		palco.esperarAte(900, () -> palco.noCliente(mc -> Mapa.chaoEmDia()));
		telaLimpa();
		palco.esperar(60);
		palco.foto(nome + "_mapinha");
		palco.contexto.getInput().pressKey(Mapa.TECLA_MAPA);
		palco.esperar(40);
		palco.foto(nome + "_grande");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private void novos() {
		final BlockPos onde = campo(Biomes.WINDSWEPT_GRAVELLY_HILLS, 7);
		final int x = onde.getX(), z = onde.getZ();
		nasce("cisnevao:30", x + 4, z + 1);
		nasce("corveu:30", x - 4, z + 1);
		final UUID ele = nasce("alectarion:30", x, z);
		final Vec3 meio = new Vec3(x + 0.5, chao(x, z) + 1.5, z + 0.5);
		vista(meio.add(-3.5, 1, -4), meio.add(0, 0.3, 0), "novos_dia");
		palco.fazerNoServidor(p -> {
			int todas = 0;
			for (br.galetocraft.dados.Elemento e : br.galetocraft.dados.Elemento.values())
				todas |= 2 << 2 * e.ordinal();
			RinhaNoPalco.achar(p, ele).acenderCoroa(todas);
		});
		palco.comando("time set 13200");
		vista(meio.add(-2.2, 2.2, -3.2), meio.add(0, 1.1, 0), "novos_noite");
		palco.comando("time set 2500");
	}

	/** As oito primeiras formas, na ordem do Galetário, e o truque de cada uma. */
	private static final List<String> FORMAS = List.of("cinerim", "marulino", "oleana", "dunico", "ventisco", "trovim", "cisneve", "corvino");
	private static final List<String> TRUQUES = List.of("primeira_chama", "onda", "polen", "espiral_de_areia", "corte_de_vento", "arco_eletrico", "cisne_de_gelo", "eclipse");

	/**
	 * As primeiras formas no campo aberto, com o Renacocó ao lado, e cada movimento de cada uma em sete fotos. GALETO_ESPECIE=dunico,trovim escolhe
	 * de quem são os movimentos (sem nada, das oito).
	 */
	private void primeiras() {
		final BlockPos onde = campo(Biomes.MEADOW, 9);
		final int x = onde.getX(), z = onde.getZ();
		final Vec3 meio = new Vec3(x + 0.5, chao(x, z), z + 0.5);
		final List<String> pedidas = List.of(System.getenv().getOrDefault("GALETO_ESPECIE", String.join(",", FORMAS)).split(","));
		final List<String> elas = FORMAS.stream().filter(pedidas::contains).toList();
		nasce("renacoco:30", x + 4, z);
		for (int i = 0; i < 5; i++)
			nasce(FORMAS.get(3 + i) + ":12", x + 2 - i * 2, z);
		vista(meio.add(-0.5, 1.6, -6), meio.add(-0.5, 0.9, 0), "primeiras_com_renacoco");
		vista(meio.add(-2, 1.2, -4.4), meio.add(-2, 0.6, 0), "primeiras_cinco");
		palco.semNinguem();
		for (int i = 0; i < 8; i++)
			nasce(FORMAS.get(i) + ":12", x + 3 - i % 4 * 2, z + (i < 4 ? 1 : -1));
		vista(meio.add(0, 2.6, -6), meio.add(0, 0.5, 0), "primeiras_oito");
		palco.semNinguem();
		for (int i = 0; i < elas.size(); i++) {
			final String quem = elas.get(i);
			final UUID g = nasce(quem + ":12", x, z);
			vista(meio.add(-1.1, 1, -2.1), meio.add(0, 0.65, 0), quem + "_parada");
			for (String clipe : List.of(TRUQUES.get(FORMAS.indexOf(quem)), "golpe_corpo", "golpe_bico", "esquiva", "vitoria", "dor", "dor_forte", "desmaio")) {
				final int dura = Math.min(77, br.galetocraft.dados.Animacoes.de(quem).ticks(clipe));
				palco.conferir(palco.noServidor(p -> {
					final GaloEntity galo = RinhaNoPalco.achar(p, g);
					if (!clipe.equals("desmaio"))
						return galo.tocar(clipe);
					galo.desmaiar(true);
					return galo.isDesmaiado();
				}), quem + " faz " + clipe);
				palco.fazerNoCliente(mc -> mc.options.hideGui = true);
				for (int f = 0; f < 7; f++) {
					palco.esperar(Math.max(2, dura / 7));
					palco.foto("clipe_" + quem + "_" + clipe + "_" + f);
				}
				palco.esperar(12);
			}
			palco.semNinguem();
		}
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
	}

	/** O olho neste ponto, olhando para outro, sem nada da interface. */
	private void vista(Vec3 olho, Vec3 alvo, String nome) {
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		final Vec3 d = alvo.subtract(olho);
		palco.comando("gamemode spectator @p");
		palco.comando(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", olho.x, olho.y - 1.62, olho.z, Math.toDegrees(Math.atan2(-d.x, d.z)),
				-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))));
		palco.chegar();
		palco.esperarAte(600, () -> palco.noCliente(mc -> mc.levelRenderer.hasRenderedAllSections()));
		palco.esperar(20);
		palco.foto(nome);
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
	}
}
