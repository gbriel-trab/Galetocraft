package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.QuadrosDasAlas;
import br.galetocraft.captura.QuadrosDasAlas.Ala;
import br.galetocraft.client.tela.TelaAlas;
import br.galetocraft.client.tela.TelaEspecie;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.PaintingVariantTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Os quadros das alas no jogo: ganhar um, dois de uma vez, com o inventário cheio e no meio da Rinha; pendurar, tirar da parede de
 * todo jeito e ele continuar o mesmo; as oito pinturas na parede e a página do Galetário nas duas línguas e nos dois tamanhos.
 */
public final class QuadrosCena implements CenaNoJogo {
	/** A parede das provas: face norte em z = 6. */
	private static final int Z = 6;
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		palco.bando("taturico:12");
		ganhar();
		naRinha();
		pendurarETirar();
		asOito();
		pagina();
		palco.comando("fill -14 -60 6 14 -48 7 air");
		palco.comando("clear @p");
		palco.comando("time set noon");
		palco.semNinguem();
	}

	// ---- atalhos ----

	/** Volta o jogador a quem só capturou estes, sem quadro nenhum e de mãos vazias. */
	private void soCapturou(String... especies) {
		palco.comando("clear @p");
		palco.fazerNoServidor(p -> {
			final Map<String, Descobertas.Registro> m = new java.util.HashMap<>();
			for (String e : especies)
				m.put(e, new Descobertas.Registro(true, List.of(), List.of()));
			p.setAttached(Descobertas.TIPO, new Descobertas(Map.copyOf(m), Map.of()));
			p.setAttached(QuadrosDasAlas.TIPO, List.of());
			p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40)).forEach(ItemEntity::discard);
		});
		palco.esperar(3);
	}

	/** A turma inteira desta ala, menos estes. */
	private static String[] turma(String ala, String... menos) {
		return QuadrosDasAlas.alas().stream().filter(a -> a.slug().equals(ala)).flatMap(a -> a.turma().stream()).map(br.galetocraft.dados.Especie::id)
				.filter(id -> !List.of(menos).contains(id)).toArray(String[]::new);
	}

	private void capturar(String especie) {
		palco.fazerNoServidor(p -> Descobertas.capturar(p, DadosGaletocraft.get().especie(especie), Palco.galeto(especie + ":9", p.getRandom()).individuo()));
		palco.esperar(14);
	}

	private static String pintura(ItemStack s) {
		final Holder<PaintingVariant> v = s.get(DataComponents.PAINTING_VARIANT);
		return !s.is(Items.PAINTING) ? "" : v == null ? "comum" : v.unwrapKey().orElseThrow().identifier().toString();
	}

	/** As pinturas dos quadros que o jogador carrega, em ordem. */
	private List<String> quadros() {
		return palco.noServidor(p -> p.getInventory().getNonEquipmentItems().stream().filter(s -> s.is(Items.PAINTING))
				.flatMap(s -> java.util.stream.Stream.generate(() -> pintura(s)).limit(s.getCount())).sorted().toList());
	}

	private static List<ItemEntity> noChao(ServerPlayer p) {
		return p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(16)).stream().filter(i -> i.getItem().is(Items.PAINTING)).toList();
	}

	private static List<Painting> naParede(ServerPlayer p) {
		return p.level().getEntitiesOfClass(Painting.class, p.getBoundingBox().inflate(40));
	}

	// ---- ganhar ----

	private void ganhar() {
		soCapturou(turma("hidromorfos", "axococo", "sirenoco"));
		capturar("axococo");
		palco.conferirIgual(List.of(), quadros(), "faltando um da turma, nada ainda");
		capturar("sirenoco");
		palco.conferirIgual(List.of("galetocraft:ala_hidromorfos"), quadros(), "o último Hidromorfo traz o quadro");
		palco.conferirIgual(List.of("hidromorfos"), palco.noCliente(mc -> QuadrosDasAlas.recebidos(mc.player)), "e o cliente sabe que é dele");
		palco.esperar(12);
		palco.foto("1_ganhou");
		palco.fazerNoCliente(mc -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
		palco.esperar(3);
		final double[] meio = palco.noCliente(mc -> new double[] { mc.screen.width / 2.0, mc.screen.height / 2.0 });
		ponteiro(meio[0] - 88 + 16, meio[1] - 83 + 150);
		palco.foto("1_na_mochila");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		capturar("sirenoco");
		palco.conferirIgual(1, quadros().size(), "outra Sirenocó não traz outro quadro");

		soCapturou(java.util.stream.Stream.of(turma("hidromorfos", "cocorrego"), turma("colossais", "cocorrego")).flatMap(java.util.Arrays::stream).toArray(String[]::new));
		palco.esperar(12);
		palco.conferirIgual(List.of(), quadros(), "sem o Cocórrego, nenhuma das duas");
		capturar("cocorrego");
		palco.conferirIgual(List.of("galetocraft:ala_colossais", "galetocraft:ala_hidromorfos"), quadros(), "um galeto completa duas alas: dois quadros");
		palco.esperar(12);
		palco.foto("2_dois");

		soCapturou(turma("galiformes", "faiscoco"));
		palco.comando("clear @p");
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < 36; i++)
				p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
		});
		palco.comando("execute as @p at @s run tp @s ~ ~ ~ 0 30"); // o quadro cai para onde ele olha: olhando reto ele para a 3,3 blocos, e a conta de baixo dependia do tick
		capturar("faiscoco");
		palco.conferirIgual(List.of("galetocraft:ala_galiformes"), palco.noServidor(p -> noChao(p).stream().map(i -> pintura(i.getItem())).toList()), "inventário cheio: o quadro cai aos pés");
		palco.conferir(palco.noServidor(p -> noChao(p).stream().allMatch(i -> i.distanceTo(p) < 3)), "perto dele");

		// no criativo, o Minecraft faz sumir o que não cabe na mochila
		soCapturou(turma("galiformes", "faiscoco"));
		palco.comando("gamemode creative @p");
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < 36; i++)
				p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
		});
		capturar("faiscoco");
		palco.conferirIgual(List.of("galetocraft:ala_galiformes"), palco.noServidor(p -> noChao(p).stream().map(i -> pintura(i.getItem())).toList()), "no criativo de inventário cheio também cai aos pés");
		palco.comando("gamemode survival @p");
	}

	private void naRinha() {
		soCapturou(turma("hidromorfos", "sirenoco"));
		palco.bando("taturico:40");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "vagalo:5"), "a Rinha começa");
		capturar("sirenoco");
		palco.conferir(palco.noServidor(GerenciadorRinhas::emRinha) && quadros().isEmpty(), "no meio da Rinha o quadro espera");
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.ateOFim(palco, true);
		palco.conferir(palco.esperarAte(400, () -> !quadros().isEmpty()), "e chega depois da cena final");
		palco.conferir(palco.noServidor(p -> !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p)), "com a arena já desfeita");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.limpar();
	}

	// ---- pendurar e tirar ----

	private void parede(int deX, int ateX, int altura, String bloco) {
		palco.comando("fill " + deX + " -60 " + Z + " " + ateX + " " + (-61 + altura) + " " + Z + " " + bloco);
	}

	/** Usa o item da mão no meio da parede, como o clique direito. */
	private void pendurar() {
		palco.fazerNoServidor(p -> {
			final BlockPos b = new BlockPos(0, -59, Z);
			p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(b).relative(Direction.NORTH, 0.5), Direction.NORTH, b, false));
		});
		palco.esperar(3);
	}

	private void pendurarETirar() {
		parede(-4, 4, 5, "oak_planks");
		palco.comando("tp @p 0.5 -60 1.5 0 0");
		palco.comando("clear @p");
		palco.fazerNoServidor(p -> p.getInventory().setSelectedSlot(0));
		final ItemStack original = palco.noServidor(p -> QuadrosDasAlas.item(p.registryAccess(), "hidromorfos").orElseThrow());
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, original.copy()));
		pendurar();
		palco.conferirIgual(List.of("galetocraft:ala_hidromorfos"), variantes(), "pendurado, é a pintura da ala");
		palco.conferir(palco.noServidor(p -> p.getMainHandItem().isEmpty()), "e saiu da mão");
		palco.foto("3_na_parede");

		// o jogo salva e abre de novo
		palco.conferirIgual("galetocraft:ala_hidromorfos", palco.noServidor(p -> {
			final var saida = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, p.registryAccess());
			naParede(p).getFirst().saveWithoutId(saida);
			final Painting outro = new Painting(net.minecraft.world.entity.EntityType.PAINTING, p.level());
			outro.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, p.registryAccess(), saida.buildResult()));
			return outro.getVariant().unwrapKey().orElseThrow().identifier().toString();
		}), "gravado e lido, ainda é a mesma");

		palco.conferir(palco.noServidor(p -> ItemStack.isSameItemSameComponents(original, naParede(p).getFirst().getPickResult())), "botão do meio: o mesmo quadro");
		palco.fazerNoServidor(p -> p.attack(naParede(p).getFirst()));
		palco.esperar(2);
		voltou(original, "com um soco");

		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, original.copy()));
		pendurar();
		palco.conferirIgual(1, variantes().size(), "pendura de novo o mesmo");
		parede(-4, 4, 5, "air");
		palco.conferir(palco.esperarAte(140, () -> palco.noServidor(p -> naParede(p).isEmpty())), "sem parede ele cai");
		voltou(original, "com a parede quebrada");

		parede(-4, 4, 5, "oak_planks");
		palco.comando("gamemode creative @p");
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, original.copy()));
		pendurar();
		palco.fazerNoServidor(p -> p.attack(naParede(p).getFirst()));
		palco.esperar(2);
		palco.conferir(palco.noServidor(p -> naParede(p).isEmpty() && noChao(p).isEmpty()), "no criativo o soco tira e não solta nada");
		palco.comando("gamemode survival @p");
		palco.comando("clear @p");

		// o quadro comum continua comum
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PAINTING)));
		pendurar();
		palco.conferir(variantes().size() == 1 && variantes().getFirst().startsWith("minecraft:"), "o quadro comum sorteia só as do Minecraft: " + variantes());
		palco.fazerNoServidor(p -> p.attack(naParede(p).getFirst()));
		palco.esperar(2);
		voltou(new ItemStack(Items.PAINTING), "quadro comum");
		palco.conferirIgual(Set.of(), palco.noServidor(p -> p.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT).getOrThrow(PaintingVariantTags.PLACEABLE).stream()
				.map(h -> h.unwrapKey().orElseThrow().identifier()).filter(i -> i.getNamespace().equals("galetocraft")).collect(Collectors.toSet())), "nenhuma das nossas no sorteio");
	}

	private List<String> variantes() {
		return palco.noServidor(p -> naParede(p).stream().map(q -> q.getVariant().unwrapKey().orElseThrow().identifier().toString()).toList());
	}

	/** O que caiu é uma unidade igualzinha a esta (empilha com ela). Recolhe do chão. */
	private void voltou(ItemStack como, String jeito) {
		palco.conferir(palco.noServidor(p -> {
			final List<ItemEntity> l = new ArrayList<>(noChao(p));
			l.forEach(ItemEntity::discard);
			final List<ItemStack> tudo = new ArrayList<>(l.stream().map(ItemEntity::getItem).toList());
			p.getInventory().getNonEquipmentItems().stream().filter(s -> s.is(Items.PAINTING)).forEach(tudo::add);
			final boolean certo = tudo.size() == 1 && tudo.getFirst().getCount() == 1 && ItemStack.isSameItemSameComponents(como, tudo.getFirst());
			p.getInventory().clearContent();
			return certo;
		}), jeito + ": volta igual");
	}

	// ---- as oito na parede ----

	private void asOito() {
		palco.semNinguem();
		palco.comando("fill -13 -60 " + Z + " 13 -51 " + Z + " birch_planks");
		final String[] cima = { "colossais", "arcanos", "zoomorfos", "aligeros" }, baixo = { "hidromorfos", "couracados", "galiformes", "fitomorfos" };
		palco.fazerNoServidor(p -> {
			linha(p, cima, 10, -55);
			linha(p, baixo, 8, -59);
		});
		palco.esperar(5);
		palco.conferirIgual(8, variantes().size(), "as oito cabem na parede");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.contexto.getInput().resizeWindow(1920, 1080);
		foto("oito", 0.5, 7.5, 4.4, -2);
		int i = 0;
		for (String a : cima)
			foto("perto_" + a, 9.0 - 5 * i++, 3.4, 6.5, 0);
		i = 0;
		final double[] xs = { 7.5, 3.0, -1.5, -5.5 };
		for (String a : baixo)
			foto("perto_" + a, xs[i++], 2.6, 2.1, 0);
		foto("a_oito_blocos", 5.5, 8.2, 4.4, 0);
		palco.comando("time set midnight");
		palco.comando("setblock 0 -60 3 torch");
		palco.esperar(20);
		foto("de_noite", 0.5, 7.5, 4.4, -2);
		palco.comando("setblock 0 -60 3 air");
		palco.comando("time set noon");
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.comando("gamemode survival @p");
	}

	/** Pendura uma fileira da direita do mapa para a esquerda (quem olha para o sul vê da esquerda para a direita). */
	private static void linha(ServerPlayer p, String[] alas, int x, int yBaixo) {
		for (String a : alas) {
			final Holder<PaintingVariant> v = QuadrosDasAlas.item(p.registryAccess(), a).orElseThrow().get(DataComponents.PAINTING_VARIANT);
			final int w = v.value().width(), h = v.value().height();
			// o bloco de apoio fica no meio; com largura par, um para o lado
			for (int dx = 0; dx < w; dx++) {
				final Painting q = new Painting(p.level(), new BlockPos(x - dx, yBaixo + (h - 1) / 2, Z - 1), Direction.NORTH, v);
				if (Math.abs(q.getBoundingBox().maxX - (x + 1)) < 0.01 && q.survives()) {
					p.level().addFreshEntity(q);
					break;
				}
			}
			x -= w + 1;
		}
	}

	private void foto(String nome, double x, double longe, double altura, float olhar) {
		palco.fazerNoCliente(mc -> {
			mc.setScreen(null); // o nome de guerra da Rinha de antes pode chegar agora, e ao fechar devolve a barra e o chat
			mc.options.hideGui = true;
		});
		palco.comando("gamemode spectator @p");
		palco.comando(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f 0 %.1f", x, -60 + altura - 1.62, Z - longe, olhar));
		palco.esperar(12);
		palco.foto("4_" + nome);
	}

	// ---- a página do Galetário ----

	private void pagina() {
		palco.limpar();
		soCapturou("cocorrego", "axococo", "sirenoco", "taturico", "vagalo", "salambrasa", "carangoco", "castoroco", "morcegalo");
		palco.fazerNoServidor(p -> {
			Descobertas.encontrar(p, DadosGaletocraft.get().especie("mariposoco"));
			p.setAttached(QuadrosDasAlas.TIPO, List.of("hidromorfos"));
			EquipeTreinador.gravar(p, EquipeTreinador.de(p));
		});
		palco.esperar(5);
		final List<String> slugs = QuadrosDasAlas.alas().stream().map(Ala::slug).toList();
		final String antes = palco.noCliente(mc -> mc.options.languageCode);
		for (String lingua : new String[] { "pt_br", "en_us" }) {
			palco.lingua(lingua);
			for (int[] janela : new int[][] { { 854, 480 }, { 1920, 1080 } }) {
				palco.contexto.getInput().resizeWindow(janela[0], janela[1]);
				palco.esperar(4);
				for (String ala : new String[] { "hidromorfos", "zoomorfos", "couracados" }) {
					palco.fazerNoCliente(mc -> {
						TelaAlas.testeEscolher(slugs.indexOf(ala));
						mc.setScreen(new TelaAlas());
					});
					palco.esperar(4);
					palco.foto("5_" + lingua.substring(0, 2) + "_" + janela[0] + "_" + ala);
				}
			}
		}
		palco.lingua(antes);
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.esperar(4);
		cliques(slugs);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	/** Escolher uma ala com o mouse, passar por cima de quem falta e abrir a ficha de quem já se conhece. */
	private void cliques(List<String> slugs) {
		palco.fazerNoCliente(mc -> {
			TelaAlas.testeEscolher(0);
			mc.setScreen(new TelaAlas());
		});
		palco.esperar(3);
		final double[] l = palco.noCliente(mc -> new double[] { (mc.screen.width - 380) / 2, (mc.screen.height - Math.min(mc.screen.height - 12, 240)) / 2 });
		final int ph = palco.noCliente(mc -> Math.min(mc.screen.height - 12, 240)) - 31, alto = (ph - 14 - 18) / 8;
		ponteiro(l[0] + 7 + 40, l[1] + 24 + 7 + 18 + alto * slugs.indexOf("hidromorfos") + 6);
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(3);
		palco.conferirIgual(slugs.indexOf("hidromorfos"), palco.noCliente(mc -> TelaAlas.testeEscolhida()), "o clique escolhe a ala");
		final double[] primeiro = palco.noCliente(mc -> ((TelaAlas) mc.screen).testeToque("galeto0"));
		ponteiro(primeiro[0], primeiro[1]);
		palco.foto("6_dica");
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(4);
		palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaEspecie), "o clique em quem já se conhece abre a ficha da espécie: " + palco.tela());
	}

	private void ponteiro(double x, double y) {
		final double e = palco.noCliente(mc -> (double) mc.getWindow().getGuiScale());
		palco.contexto.getInput().setCursorPos(x * e, y * e);
		palco.esperar(3);
	}
}
