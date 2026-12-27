package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.tela.TelaLoja;
import br.galetocraft.client.vila.PovoRenderer;
import br.galetocraft.comercio.Comercio;
import br.galetocraft.comercio.DadosComercio;
import br.galetocraft.comercio.Loja;
import br.galetocraft.comercio.NomesDeGente;
import br.galetocraft.comercio.Papo;
import br.galetocraft.teste.cena.VilaCena.Lugar;
import br.galetocraft.vila.AcessoVilas;
import br.galetocraft.vila.DadosDaVila;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.Pessoa;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Povos;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import br.galetocraft.vila.passagem.Passagem;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.phys.Vec3;

/**
 * Um povo do mundo no jogo: a gente dele numa vila de sempre e na vila dele, a loja com a pessoa e a parede certas, o prato comprado e comido, e
 * quem vende na estrada. GALETO_POVO=estepe escolhe o povo (sem isso, o primeiro da lista); GALETO_POVOS=sempre,vila,loja,prato,estrada, só essas
 * partes. Os retratos são de {@link RetratosPovoCena}, as doze lojas de {@link LojasCena}, e o galista de {@link GalistaCena} (parte mundo).
 */
public final class PovosCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.stream(System.getenv().getOrDefault("GALETO_POVOS", "").split(",")).filter(s -> !s.isEmpty()).toList();
	/** Uma vila que não existe: basta à loja saber de que povo ela é e onde fica. */
	private static final BlockPos LONGE = new BlockPos(9000, 64, 0);

	private Palco palco;
	private PovoDoMundo povo;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		final String qual = System.getenv("GALETO_POVO");
		povo = qual == null ? Povos.todos().stream().findFirst().orElse(null) : Povos.de(qual);
		palco.conferir(povo != null, "o jogo tem este povo do mundo: " + qual);
		if (povo == null)
			return;
		parte("sempre", () -> vila("fazenda", 13000));
		parte("vila", () -> vila(povo.id(), 14000));
		parte("loja", this::loja);
		parte("prato", this::prato);
		parte("estrada", this::estrada);
		palco.comando("forceload remove all");
		palco.fazerNoServidor(p -> p.getInventory().clearContent());
		palco.limpar();
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		palco.limpar();
		palco.bando("taturico:20");
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			Comercio.testeEsquecer(p);
			Comercio.testeBoasVindas(p, true);
			Papo.guardar(p, 200 - Papo.de(p));
		});
		acao.run();
	}

	private static String chave(Component texto) {
		return texto.getContents() instanceof TranslatableContents t ? t.getKey().replace("galetocraft.", "") : "";
	}

	// ---------------------------------------------------------------- quem mora

	/** Uma vila média de pé: de onde veio cada um, ninguém repetido, e cada pessoa na rua com o corpo, o nome e o cumprimento da terra dela. */
	private void vila(String estilo, int x) {
		final boolean dele = estilo.equals(povo.id());
		Relogio.comandos(palco, "gamerule advance_time false", "time set 3000");
		final Lugar l = VilaCena.erguer(palco, "vila", estilo, x, 0);
		VilaCena.naPraca(palco, l);
		final List<Pessoa> todos = palco.noServidor(p -> AcessoVilas.todos((ServerLevel) p.level(), l.caixa()));
		final List<String> retratos = todos.stream().map(AcessoVilas::retrato).toList(), nomes = todos.stream().map(p -> NomesDeGente.semTratamento(p.nome())).toList();
		palco.log(estilo + ": " + retratos);
		palco.conferirIgual(nomes.size(), Set.copyOf(nomes).size(), estilo + ": ninguém tem o nome do outro");
		final long deFora = todos.stream().filter(p -> !p.povo().equals(dele ? estilo : "")).count();
		final double deviam = todos.size() * DadosDaVila.deFora(dele ? "vila_de_um_povo" : "vila_de_sempre") / 10.0;
		// quando acabam os corpos dali, vem mais gente de fora: aí o que se cobra é que todos os dali apareceram
		final long corposDali = retratos.stream().map(r -> r.substring(r.lastIndexOf('/') + 1)).filter(c -> c.matches(estilo + "_\\d+")).distinct().count();
		final boolean acabaram = dele && corposDali == povo.gente().size();
		palco.conferir(deFora > 0 && deFora >= deviam - 3 && (deFora <= deviam + 3 || acabaram), estilo + ": de " + todos.size() + " pessoas, " + deFora + " vieram de fora (deviam ser umas " + deviam + "; corpos dali à vista: " + corposDali + ")");
		if (dele)
			palco.conferir(todos.stream().filter(p -> p.oficio() == Oficio.QUITUTES).allMatch(p -> p.povo().equals(estilo)), estilo + ": quem cozinha é dali");

		// quem está na rua é gente dali, e o cliente vê a mesma pessoa
		final Map<Integer, String> naRua = palco.noServidor(p -> daRua(AcessoVilas.acordados((ServerLevel) p.level()).stream()));
		palco.conferirIgual(List.of(), naRua.values().stream().filter(r -> !retratos.contains(r)).toList(), estilo + ": quem está na rua é quem mora ou vende ali");
		palco.conferir(palco.esperarAte(100, () -> palco.noServidor(p -> daRua(AcessoVilas.acordados((ServerLevel) p.level()).stream())).equals(palco.noCliente(mc -> daRua(
				StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false).filter(PovoEntity.class::isInstance).map(PovoEntity.class::cast))))), estilo + ": o cliente vê cada um com a cara e o nome dele");
		palco.conferirIgual(List.of(), palco.noCliente(mc -> todos.stream().map(Pessoa::cara).filter(c -> !c.isEmpty())
				.flatMap(c -> c.contains("_aprendiz") ? IntStream.range(0, 3).mapToObj(roupa -> c + "_" + roupa) : Stream.of(c)).filter(c -> PovoRenderer.modelo(PovoRenderer.doMundo(c)) == null).toList()), estilo + ": todo corpo tem desenho");

		final Vila v = palco.noServidor(p -> Vilas.maisPerto((ServerLevel) p.level(), l.praca(), 200));
		final String nomeDaVila = palco.noServidor(p -> DadosDaVila.nome(estilo, "vila", l.praca(), p.level().getServer().overworld().getSeed()).getString());
		palco.log(estilo + ": a vila se chama " + nomeDaVila + " " + v);
		if (dele)
			palco.conferir(palco.noServidor(p -> chave(DadosDaVila.nome(estilo, "vila", l.praca(), p.level().getServer().overworld().getSeed()))).startsWith("vila.nome." + estilo + ".vila."), estilo + ": o nome da vila é no jeito do povo");
		VilaCena.entrada(palco, l, estilo + "_chegada");
		VilaCena.daPraca(palco, l, estilo + "_praca");
		dePerto(l, estilo);
		cumprimento(l, estilo);
		palco.comando("time set noon");
	}

	private static Map<Integer, String> daRua(Stream<PovoEntity> gente) {
		final Map<Integer, String> r = new TreeMap<>();
		gente.forEach(e -> r.put(e.getId(), AcessoVilas.retrato(e)));
		return r;
	}

	/** De frente, a três passos, até quatro pessoas do mundo que estejam paradas na rua. */
	private void dePerto(Lugar l, String estilo) {
		int n = 0;
		for (int vez = 0; vez < 12 && n < 4; vez++) {
			final Vec3[] vista = palco.noServidor(p -> AcessoVilas.acordados((ServerLevel) p.level()).stream().filter(e -> !e.cara().isEmpty() && AcessoVilas.parada(e) && !jaVistos.contains(e.cara())).map(e -> {
				for (int giro : new int[] { 20, -20, 45, -45, 0 }) {
					final Vec3 olho = e.getEyePosition().add(Vec3.directionFromRotation(0, e.yBodyRot + giro).scale(3.2)).add(0, 0.25, 0);
					if (p.level().noBlockCollision(null, net.minecraft.world.phys.AABB.ofSize(olho, 0.8, 0.8, 0.8)) && VilaCena.vistoInteiro(p, olho, e)) {
						jaVistos.add(e.cara());
						return new Vec3[] { olho, e.getEyePosition().add(0, -0.55, 0) };
					}
				}
				return null;
			}).filter(java.util.Objects::nonNull).findFirst().orElse(null));
			if (vista == null)
				Relogio.acelerar(palco, 100);
			else
				VilaCena.foto(palco, vista[0], vista[1], estilo + "_pessoa_" + n++);
		}
		palco.conferir(n > 0, estilo + ": há gente do mundo parada na rua, para a foto (" + n + ")");
		jaVistos.clear();
	}

	private final Set<String> jaVistos = new java.util.HashSet<>();

	/** Quem passa perto de alguém ouve um bom-dia na língua dessa pessoa; quem pôs um papel no quadro fala é do pedido. */
	private void cumprimento(Lugar l, String estilo) {
		palco.comando("gamemode survival @p");
		String ouviu = "";
		final Set<Integer> pediram = new java.util.HashSet<>();
		for (int vez = 0; vez < 20 && ouviu.isEmpty(); vez++) {
			final Integer quem = palco.noServidor(p -> AcessoVilas.acordados((ServerLevel) p.level()).stream()
					.filter(e -> !e.cara().isEmpty() && !pediram.contains(e.getId()) && e.oficio() == Oficio.MORADOR && AcessoVilas.parada(e) && AcessoVilas.companhia(e) == null && l.caixa().isInside(e.blockPosition())).map(e -> {
						final Vec3 aqui = e.position().add(Vec3.directionFromRotation(0, e.yBodyRot).scale(3));
						p.teleportTo(aqui.x, e.getY(), aqui.z);
						return e.getId();
					}).findFirst().orElse(null));
			for (int i = 0; quem != null && i < 12 && ouviu.isEmpty(); i++) {
				palco.esperar(5);
				// num largo cheio quem dá o bom-dia pode ser o vizinho de quem eu escolhi: vale o primeiro do mundo que cumprimentar, e o pedido de quem escolhi também conta
				ouviu = palco.noServidor(p -> AcessoVilas.acordados((ServerLevel) p.level()).stream().filter(e -> !e.cara().isEmpty() && !e.fala().getString().isEmpty() && e.closerThan(p, 12)
						&& (chave(e.fala()).contains(".oi.") || e.getId() == quem)).map(e -> e.povo() + "|" + chave(e.fala()) + "|" + e.fala().getString()).findFirst().orElse(""));
			}
			if (ouviu.contains("|pedido.") || ouviu.contains("|aprendiz.")) {
				pediram.add(quem);
				ouviu = "";
			} else if (ouviu.isEmpty())
				Relogio.acelerar(palco, 160);
		}
		final String[] o = ouviu.split("\\|");
		palco.conferir(o.length == 3 && (o[1].startsWith("povo." + o[0] + ".oi.")), estilo + ": quem é do mundo cumprimenta na língua dele: " + ouviu);
		palco.foto(estilo + "_oi");
		palco.comando("gamemode creative @p");
	}

	// ---------------------------------------------------------------- a loja

	/** Abre a loja desta pessoa e devolve o que a tela mostra (null = não abriu). */
	private Loja abrir(Pessoa quem, String estilo, BlockPos vila) {
		palco.semNinguem();
		palco.fazerNoServidor(p -> Comercio.conversar(p, LojasCena.chamar(p, quem, estilo, vila)));
		if (!palco.esperarAte(100, () -> palco.tela().equals("TelaLoja"))) {
			palco.conferir(false, "a loja abre: " + quem);
			return null;
		}
		palco.esperar(6);
		palco.fazerNoCliente(mc -> {
			((TelaLoja) mc.screen).testeParada();
			mc.getToastManager().clear();
		});
		palco.conferirIgual(AcessoVilas.retrato(quem), palco.noCliente(mc -> AcessoVilas.retrato(((TelaLoja) mc.screen).testeLoja().quem().pessoa())), "na tela está quem atende");
		palco.conferirIgual(List.of(), palco.noCliente(mc -> ((TelaLoja) mc.screen).testeCortados()), "nenhum texto cortado: " + quem.oficio().id());
		return palco.noCliente(mc -> ((TelaLoja) mc.screen).testeLoja());
	}

	private void fechar() {
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.semNinguem();
	}

	private String doPrato() {
		return GaletocraftMod.id(povo.prato().id()).toString();
	}

	/** Na terra do povo, cada banca que ele tem mostra as coisas dele; longe dali, quem cozinha leva o prato junto. */
	private void loja() {
		povo.bancas().forEach((oficio, coisas) -> {
			final Loja loja = abrir(LojasCena.dali(povo, oficio, 0), povo.id(), LONGE);
			if (loja == null)
				return;
			final List<String> ids = loja.prateleira().stream().map(v -> v.oque().id()).toList();
			palco.log(povo.id() + ", " + oficio.id() + ": " + loja.prateleira().stream().map(v -> v.oque() + " por " + v.preco()).toList());
			final List<String> sempre = DadosComercio.get().banca(oficio, povo.id(), povo.id()).sempre().stream().map(m -> m.oque().id()).toList();
			palco.conferir(!sempre.isEmpty() && ids.containsAll(sempre) && ids.size() <= 8, oficio.id() + ": a prateleira tem as coisas do povo " + sempre + ", e no máximo oito: " + ids);
			fechar();
		});
		final Pessoa cozinha = LojasCena.dali(povo, Oficio.QUITUTES, 0);
		final int preco = DadosComercio.get().banca(Oficio.QUITUTES, povo.id(), povo.id()).sempre().stream().filter(m -> m.oque().id().equals(doPrato())).findFirst().orElseThrow().preco();
		for (String estilo : List.of(povo.id(), "fazenda")) {
			final Loja loja = abrir(cozinha, estilo, LONGE);
			if (loja == null)
				continue;
			palco.conferirIgual(List.of(preco), loja.prateleira().stream().filter(v -> v.oque().id().equals(doPrato())).map(Loja.Vaga::cheio).toList(), estilo + ": quem é do povo vende o prato dele, no preço de comida");
			palco.foto("loja_" + estilo);
			fechar();
		}
		final Loja outra = abrir(new Pessoa(Oficio.QUITUTES, 0, "", NomesDeGente.de(Oficio.QUITUTES, 0, 3)), "fazenda", LONGE);
		palco.conferir(outra != null && outra.prateleira().stream().noneMatch(v -> v.oque().id().equals(doPrato())), "numa vila de sempre, a quituteira de sempre não tem o prato");
		fechar();
	}

	// ---------------------------------------------------------------- o prato

	/** Compra com o mouse, come com o botão de usar: a fome enche e o efeito vem, pelo tempo que a dica diz. */
	private void prato() {
		final PovoDoMundo.Prato prato = povo.prato();
		final Item item = BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(prato.id()));
		final Loja loja = abrir(LojasCena.dali(povo, Oficio.QUITUTES, 0), povo.id(), LONGE);
		if (loja == null)
			return;
		final int preco = loja.prateleira().stream().filter(v -> v.oque().id().equals(doPrato())).mapToInt(Loja.Vaga::preco).findFirst().orElse(-1);
		final double[] onde = palco.noCliente(mc -> ((TelaLoja) mc.screen).testeToque("vaga:" + doPrato()));
		palco.conferir(onde != null, "o prato está na prateleira");
		if (onde == null)
			return;
		Ponteiro.mover(palco, onde);
		palco.esperar(3);
		palco.foto("prato_na_loja");
		Ponteiro.clicar(palco, onde);
		palco.esperar(8);
		palco.conferirIgual(List.of(1, 200 - preco), palco.noServidor(p -> List.of(p.getInventory().countItem(item), Papo.de(p))), "um clique compra um prato por " + preco + " Grãos");
		fechar();
		dica(item, "");
		Ponteiro.emIngles(palco, x -> dica(item, "_en"));

		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.getInventory().setItem(p.getInventory().getSelectedSlot(), new ItemStack(item, 2));
			p.removeAllEffects();
			p.getFoodData().setFoodLevel(8);
			p.getFoodData().setSaturation(0);
		});
		palco.esperar(5);
		palco.contexto.getInput().holdKey((net.minecraft.client.Options o) -> o.keyUse);
		palco.esperar(18);
		palco.foto("prato_comendo");
		final boolean comeu = palco.esperarAte(60, () -> palco.noServidor(p -> p.getInventory().countItem(item)) == 1);
		palco.contexto.getInput().releaseKey((net.minecraft.client.Options o) -> o.keyUse);
		palco.conferir(comeu, "ele come o prato segurando o botão de usar");
		palco.conferirIgual(8 + prato.fome(), palco.noServidor(p -> p.getFoodData().getFoodLevel()), "a fome enche o que a dica diz");
		final int resta = palco.noServidor(p -> {
			final MobEffectInstance e = p.getEffect(BuiltInRegistries.MOB_EFFECT.get(prato.efeito()).orElseThrow());
			return e == null ? -1 : e.getAmplifier() == 0 ? e.getDuration() : -2;
		});
		palco.conferir(resta > prato.segundos() * 20 - 60 && resta <= prato.segundos() * 20 && prato.segundos() <= 60, "vem o efeito " + prato.efeito() + ", fraco e curto (faltam " + resta + " ticks)");
		palco.esperar(4);
		palco.foto("prato_comido");
		palco.fazerNoServidor(p -> p.removeAllEffects());
	}

	private void dica(Item item, String lingua) {
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.getInventory().setItem(9, new ItemStack(item, 3));
		});
		palco.esperar(3);
		palco.fazerNoCliente(mc -> mc.setScreen(new InventoryScreen(mc.player)));
		palco.esperar(2);
		final int[] tela = Ponteiro.tela(palco);
		final List<String> dica = palco.noCliente(mc -> new ItemStack(item).getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.NORMAL).stream().map(Component::getString).toList());
		palco.conferir(dica.size() >= 2 && dica.stream().noneMatch(d -> d.contains("galetocraft.")), "a dica do prato: " + dica);
		Ponteiro.mover(palco, (tela[0] - 176) / 2 + 16, (tela[1] - 166) / 2 + 92);
		palco.foto("prato_dica" + lingua);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	// ---------------------------------------------------------------- a estrada

	/** Quem vai para a feira com a barraca enrolada nas costas, e ela armada; e o que um mascate do povo traz para trocar. */
	private void estrada() {
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.comando("time set 3000");
		palco.fazerNoServidor(p -> p.setNoGravity(true));
		for (boolean armada : new boolean[] { false, true }) {
			palco.fazerNoServidor(p -> {
				final List<Oficio> quais = armada ? List.of(Oficio.QUITUTES, Oficio.CORDEL, Oficio.FERRARIA) : List.of(Oficio.BODEGA, Oficio.ARMARINHO, Oficio.QUITUTES, Oficio.FERRARIA);
				for (int i = 0; i < quais.size(); i++)
					Passagem.testeVitrine((ServerLevel) p.level(), LojasCena.dali(povo, quais.get(i), i), new Vec3((quais.size() - 1) * 1.7 - i * 3.4, -60, 7.5), 180, armada);
			});
			palco.comando("tp @p 0.0 -59.6 1.5 0 6");
			palco.esperar(12);
			palco.foto(armada ? "feira" : "carga_frente");
			palco.comando("tp @p 4.5 -59.4 " + (armada ? "2.0 32 8" : "12.5 148 8"));
			palco.esperar(8);
			palco.foto(armada ? "feira_lado" : "carga_costas");
			palco.semNinguem();
		}
		palco.fazerNoServidor(p -> p.setNoGravity(false));
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		for (Oficio o : List.of(Oficio.MASCATE, Oficio.REGATAO)) {
			final Loja loja = abrir(LojasCena.dali(povo, o, 0), "", null);
			palco.conferir(loja != null && loja.prateleira().stream().filter(v -> v.oque().id().equals(doPrato()) && v.troca()).count() == 1, o.id() + " do povo traz o prato dele para trocar");
			palco.foto("loja_" + o.id());
			fechar();
		}
	}
}
