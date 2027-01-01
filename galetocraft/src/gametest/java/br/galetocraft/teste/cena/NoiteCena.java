package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.mapa.Mapinha;
import br.galetocraft.client.mestre.NoiteNoTerreiro;
import br.galetocraft.client.tela.TelaGaletario;
import br.galetocraft.client.tela.TelaNoite;
import br.galetocraft.client.tela.TelaNome;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.mestre.Historia;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.NoiteDosMestres;
import br.galetocraft.mestre.NoiteLugar;
import br.galetocraft.mestre.NoiteRoda;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Noite dos nove Mestres (cartão 23), o caminho inteiro: chamada, chegada, escolha, três lutas, festa e cordel. */
@SuppressWarnings("UnstableApiUsage")
public final class NoiteCena implements CenaNoJogo {
	static final String[] BANDO = { "taturico:50", "axococo:50", "cocorvolt:50", "espinhoco:50", "libeloco:50" };

	@Override
	public void rodar(Palco palco) {
		cordelCabe(palco);
		chamada(palco);
		chegada(palco);
		final List<UUID> ids = palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().map(EquipeTreinador.Guardado::id).toList());
		for (int luta = 0; luta < 3; luta++) {
			escolher(palco, luta, ids);
			lutar(palco, luta, true);
		}
		festa(palco);
		depois(palco);
	}

	// ---------------------------------------------------------------- comum às duas cenas

	static String fase(Palco palco) {
		return palco.noServidor(NoiteDosMestres::testeFase);
	}

	static boolean ateAFase(Palco palco, String fase, int limite) {
		return palco.esperarAte(limite, () -> fase.equals(fase(palco)));
	}

	static List<MestreEntity> mestres(ServerPlayer p) {
		return p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(150));
	}

	/** Não sobrou nada: nem Mestre, nem cenário, nem luz no jogo de quem vê. */
	static void limpo(Palco palco, String quando) {
		palco.esperar(8);
		palco.conferirIgual(0, palco.noServidor(p -> mestres(p).size()), quando + ": nenhum Mestre ficou");
		palco.conferirIgual(0, palco.noServidor(p -> p.level().getEntitiesOfClass(NoiteRoda.class, p.getBoundingBox().inflate(150)).size()), quando + ": o cenário sumiu");
		palco.conferirIgual(0, palco.noCliente(mc -> NoiteNoTerreiro.testeLuzes().size()), quando + ": as luzes sumiram");
		palco.conferir(palco.noCliente(mc -> net.minecraft.core.BlockPos.betweenClosedStream(-20, -60, -20, 20, -50, 20).noneMatch(b -> mc.level.getBlockState(b).is(Blocks.LIGHT))),
				quando + ": nenhum bloco de luz esquecido");
		palco.conferirIgual("", fase(palco), quando + ": a noite acabou");
	}

	static void comAsNove(Palco palco) {
		palco.limpar();
		palco.fazerNoServidor(p -> {
			p.removeAttached(NoiteDosMestres.TIPO);
			p.setAttached(Plumas.TIPO, List.copyOf(Plumas.MESTRES));
			Historia.testePor(p, Historia.FOLHAS); // o fim dela tem a prova própria (HistoriaCena)
			p.getInventory().clearContent();
		});
	}

	static void clicar(Palco palco, int[] onde) {
		mouse(palco, onde[0], onde[1]);
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(2);
	}

	static void mouse(Palco palco, double x, double y) {
		final double e = palco.noCliente(mc -> (double) mc.getWindow().getGuiScale());
		palco.contexto.getInput().setCursorPos(x * e, y * e);
		palco.esperar(2);
	}

	/** Um lugar de onde se vê a roda inteira. */
	static void olharDe(Palco palco, double x, double y, double z, double giro, double inclina) {
		palco.comando(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, giro, inclina));
		palco.esperar(3);
	}

	// ---------------------------------------------------------------- a chamada

	private static void chamada(Palco palco) {
		comAsNove(palco);
		PlumasCena.ouvir();
		final List<UUID> ids = palco.bando(BANDO);
		palco.fazerNoServidor(p -> {
			// um Plantel de gente, para a tela da escolha ter o que rolar
			EquipeTreinador eq = EquipeTreinador.de(p);
			for (String g : List.of("pirococo:12", "esporoco:30", "cocorak:44", "cocorion:21", "frankoco:50", "cabacoco:8", "vagalo:33", "sirenoco:50", "morcegalo:50", "salambrasa:50",
					"renacoco:50", "carangoco:27", "castoroco:50", "faiscoco:50", "cocorrego:50", "mariposoco:16", "taturico:5", "axococo:9", "espinhoco:18", "quartzalo:22"))
				eq = eq.comCapturado(Palco.galeto(g, p.getRandom()));
			EquipeTreinador.gravar(p, eq.mudar(ids.get(0), g -> g.comMemoria(g.memoria().comApelido("Pipoca"))));
		});
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario(3)));
		palco.esperar(6);
		palco.foto("pagina_1_convite");
		final int[] b = palco.noCliente(mc -> ((TelaGaletario) mc.screen).testeBotaoDaNoite());
		palco.conferirIgual(NoiteDosMestres.Situacao.LIVRE, palco.noCliente(mc -> NoiteDosMestres.situacao(mc.player)), "com as nove plumas dá para chamar");
		mouse(palco, b[0], b[1]);
		palco.foto("pagina_2_dica");
		clicar(palco, b);
		palco.esperar(5);
		palco.conferirIgual("nenhuma", palco.tela(), "o livro fecha");
		palco.conferirIgual(NoiteDosMestres.Situacao.MARCADA, palco.noCliente(mc -> NoiteDosMestres.situacao(mc.player)), "de dia fica marcado");
		palco.conferirIgual(1L, PlumasCena.leu(palco, "noite.combinado"), "e o jogador é avisado");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario(3)));
		palco.esperar(4);
		palco.foto("pagina_3_marcada");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(40);
		palco.conferirIgual("", fase(palco), "de dia ninguém chega");
	}

	// ---------------------------------------------------------------- a chegada

	private static void chegada(Palco palco) {
		palco.comando("time set 13600");
		palco.conferir(palco.esperarAte(60, () -> "CHEGANDO".equals(fase(palco))), "ao anoitecer eles vêm");
		olharDe(palco, 0.5, -60, -2.5, 0, 2);
		palco.conferir(palco.esperarAte(80, () -> palco.noServidor(p -> mestres(p).size()) == 9), "os nove saem do escuro juntos");
		palco.esperar(12);
		palco.foto("chegada_1_no_escuro");
		palco.esperar(35);
		palco.foto("chegada_2_andando");
		olharDe(palco, -3.5, -60, 3.5, -35, 0);
		palco.foto("chegada_3_perto");
		olharDe(palco, 0.5, -60, -1, 0, 4);
		palco.conferir(ateAFase(palco, "RODA", 320), "todos chegam à cadeira");
		palco.conferir(palco.noServidor(p -> mestres(p).stream().allMatch(m -> m.getMainHandItem().isEmpty())), "e guardam o lampião");
		palco.foto("roda_1_sentados");
		palco.esperar(30);
		palco.foto("roda_2_fogo");
		palco.conferir(palco.noCliente(mc -> !Mapinha.aparece()), "em volta do fogo o mapinha sai da frente das falas");
		palco.esperar(24);
		palco.foto("roda_3_berrante");
		palco.esperar(42);
		palco.foto("roda_4_coro");
		olharDe(palco, 0.5, -60, 0.5, 0, 4);
		palco.esperar(75);
		palco.foto("roda_5_fala");
		olharDe(palco, 7.5, -57, -1.5, 45, 18);
		palco.comando("gamemode spectator @p");
		palco.esperar(4);
		palco.foto("roda_6_de_lado");
		palco.comando("gamemode survival @p");
		olharDe(palco, 0.5, -60, 0.5, 0, 4);
		palco.conferirIgual("", palco.noServidor(p -> net.minecraft.core.BlockPos.betweenClosedStream(-20, -60, -20, 20, -50, 20)
				.filter(b -> !p.level().getBlockState(b).isAir()).limit(3).map(b -> b.toShortString() + " " + p.level().getBlockState(b)).collect(java.util.stream.Collectors.joining("; "))), "nenhum bloco de verdade foi posto no mundo");
		palco.conferir(palco.noCliente(mc -> !NoiteNoTerreiro.testeLuzes().isEmpty()), "mas o jogador vê a luz do fogo");
		palco.conferir(ateAFase(palco, "SORTEIO", 400), "o Mestre Terreiro explica e vem o sorteio");
		palco.esperar(30);
		palco.foto("sorteio_pena");
	}

	// ---------------------------------------------------------------- a escolha e as lutas

	static MestreEntity sorteado(ServerPlayer p, int luta) {
		final String slug = NoiteDosMestres.testeSorteados(p).get(luta);
		return mestres(p).stream().filter(m -> m.slug().equals(slug)).findFirst().orElseThrow();
	}

	private static void escolher(Palco palco, int luta, List<UUID> ids) {
		palco.conferir(ateAFase(palco, "SORTEIO", 200) || "ESPERA".equals(fase(palco)), "sorteio " + (luta + 1));
		palco.esperarAte(130, () -> palco.noServidor(p -> !sorteado(p, luta).sentado()));
		palco.esperar(50);
		palco.foto("desafio_" + (luta + 1));
		palco.conferir(palco.esperarAte(200, () -> "TelaNoite".equals(palco.tela())), "a tela da escolha abre " + (luta + 1));
		palco.esperar(4);
		palco.foto("escolha_" + (luta + 1));
		if (luta == 0) {
			final int[] g = palco.noCliente(mc -> ((TelaNoite) mc.screen).testeOnde("galeto", 10));
			mouse(palco, g[0], g[1]);
			palco.foto("escolha_dica");
			for (int i = 0; i < 3; i++)
				clicar(palco, palco.noCliente(mc -> ((TelaNoite) mc.screen).testeOnde("vaga", 0)));
			palco.conferirIgual(List.of(), palco.noCliente(mc -> ((TelaNoite) mc.screen).testeTime()), "clicar na vaga tira do time");
			palco.foto("escolha_vazia");
			for (int i : new int[] { 4, 0, 1 })
				clicar(palco, palco.noCliente(mc -> ((TelaNoite) mc.screen).testeOnde("galeto", i)));
			palco.conferirIgual(List.of(ids.get(4), ids.get(0), ids.get(1)), palco.noCliente(mc -> ((TelaNoite) mc.screen).testeTime()), "entram na ordem do clique");
			Ponteiro.telaGrande(palco, () -> palco.foto("escolha_1080"));
			palco.esperar(5);
			// fechar e clicar no Mestre mostra de novo
			palco.fazerNoCliente(mc -> mc.screen.onClose());
			palco.esperar(3);
			palco.foto("espera");
			palco.fazerNoServidor(p -> sorteado(p, luta).interact(p, net.minecraft.world.InteractionHand.MAIN_HAND));
			palco.conferir(palco.esperarAte(20, () -> "TelaNoite".equals(palco.tela())), "clicar no Mestre mostra o trio de novo");
		} else
			palco.fazerNoCliente(mc -> ((TelaNoite) mc.screen).onClose());
		if (luta == 0) {
			// no lugar do terceiro, um do Plantel bem mais fraco: na Noite ele também luta no nível 50
			clicar(palco, palco.noCliente(mc -> ((TelaNoite) mc.screen).testeOnde("vaga", 2)));
			clicar(palco, palco.noCliente(mc -> ((TelaNoite) mc.screen).testeOnde("galeto", BANDO.length)));
			final List<UUID> time = palco.noCliente(mc -> ((TelaNoite) mc.screen).testeTime());
			palco.conferirIgual(List.of(50, 50, 12), palco.noServidor(p -> time.stream().map(id -> EquipeTreinador.de(p).achar(id).individuo().nivel()).toList()),
					"o time tem um do Plantel no nível 12");
			clicar(palco, palco.noCliente(mc -> ((TelaNoite) mc.screen).testeOnde("lutar", 0)));
		} else
			palco.fazerNoServidor(p -> NoiteDosMestres.testeLutar(p, ids.subList(luta - 1, luta + 2)));
	}

	static void lutar(Palco palco, int luta, boolean vencer) {
		lutar(palco, luta, vencer, 3);
	}

	/** @param meus quantos galetos o jogador escolheu para esta luta */
	static void lutar(Palco palco, int luta, boolean vencer, int meus) {
		palco.conferir(palco.esperarAte(200, () -> "TelaRinha".equals(palco.tela())), "a luta " + (luta + 1) + " começa");
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaRinha t)
				t.fecharBoasVindas();
		});
		palco.conferir(palco.noServidor(p -> mestres(p).stream().filter(MestreEntity::sentado).count()) == 8, "oito assistem sentados");
		palco.esperar(50);
		palco.foto("luta_" + (luta + 1) + "_a");
		LutaDeTeste.acelerar(palco, true);
		if (luta == 0) {
			palco.conferirIgual(java.util.Collections.nCopies(1 + meus, 50), palco.noCliente(mc -> {
				final var e = ((TelaRinha) mc.screen).estado();
				final List<Integer> n = new java.util.ArrayList<>(List.of(e.getAsJsonObject("adv").get("nivel").getAsInt()));
				e.getAsJsonArray("equipe").forEach(x -> n.add(x.getAsJsonObject().get("nivel").getAsInt()));
				return n;
			}), "todos no nível 50");
			LutaDeTeste.suaVez(palco);
			palco.fazerNoServidor(br.galetocraft.rinha.GerenciadorRinhas::testeEnfraquecerAdversario);
			LutaDeTeste.jogar(palco, true);
			for (int i = 0; i < 4; i++) {
				palco.esperar(25);
				palco.foto("luta_1_comentario_" + i);
			}
		}
		LutaDeTeste.ateOFim(palco, vencer);
		palco.conferir(palco.esperarAte(400, () -> !"LUTA".equals(fase(palco))), "a luta " + (luta + 1) + " acaba");
		palco.esperar(30);
		palco.foto("luta_" + (luta + 1) + "_fim");
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> !br.galetocraft.rinha.GerenciadorRinhas.emCena(p))), "a arena sai");
		palco.esperar(25);
		palco.foto("volta_" + (luta + 1));
		if (palco.esperarAte(60, () -> "TelaNome".equals(palco.tela())))
			clicar(palco, palco.noCliente(mc -> ((TelaNome) mc.screen).meioDoBotao(0)));
	}

	// ---------------------------------------------------------------- a festa

	private static ItemStack cordel(ServerPlayer p) {
		for (int i = 0; i < p.getInventory().getContainerSize(); i++)
			if (p.getInventory().getItem(i).is(Items.WRITTEN_BOOK))
				return p.getInventory().getItem(i);
		return ItemStack.EMPTY;
	}

	private static void festa(Palco palco) {
		palco.conferir(ateAFase(palco, "FESTA", 260), "vencidas as três, a festa");
		palco.comando("tp @p ~ ~ ~ 0 -8");
		palco.esperar(35);
		palco.foto("festa_1");
		palco.conferir(palco.noServidor(p -> !p.level().getEntitiesOfClass(FireworkRocketEntity.class, p.getBoundingBox().inflate(60)).isEmpty()), "tem foguete no céu");
		palco.conferir(palco.noServidor(p -> mestres(p).stream().noneMatch(MestreEntity::sentado)), "os nove de pé");
		for (int i = 2; i < 6; i++) {
			palco.esperar(14);
			palco.foto("festa_" + i);
		}
		palco.conferir(palco.esperarAte(120, () -> !palco.noServidor(p -> cordel(p).isEmpty())), "o cordel chega à mão do jogador");
		palco.esperar(15);
		palco.foto("festa_cordel");
		palco.conferir(palco.noServidor(p -> PlumasCena.meta(p, "noite")), "a caderneta marca a Noite dos Mestres");
		palco.conferir(palco.noServidor(p -> cordel(p).get(DataComponents.WRITTEN_BOOK_CONTENT).title().raw().contains(p.getName().getString())), "com o nome do jogador no título");
		palco.conferir(palco.noServidor(p -> cordel(p).get(DataComponents.WRITTEN_BOOK_CONTENT).pages().stream().anyMatch(x -> x.raw().getString().contains("Pipoca"))), "e o apelido do galeto");
		presentes(palco);
		palco.conferir(ateAFase(palco, "ADEUS", 300), "depois eles se despedem");
		palco.comando("tp @p ~ ~ ~ 0 3");
		palco.esperar(104);
		palco.comando("time set midnight");
		olharDe(palco, 0.5, -60, 9, 0, 0);
		palco.comando("effect give @p minecraft:night_vision 20 0 true");
		palco.esperar(20);
		palco.foto("adeus_1");
		palco.esperar(25);
		palco.foto("adeus_2");
		palco.comando("effect clear @p");
		palco.conferir(palco.esperarAte(400, () -> "".equals(fase(palco))), "a noite acaba");
		palco.esperar(10);
		palco.conferir(palco.noCliente(mc -> Mapinha.aparece()), "e o mapinha volta");
		limpo(palco, "depois da festa");
	}

	/** Os três vencidos trazem um presente cada: o primeiro clique mostra, o segundo leva, e só um é dele. */
	private static void presentes(Palco palco) {
		palco.conferir(ateAFase(palco, "PRESENTES", 320), "depois do cordel, os presentes");
		// de mãos vazias: fica só o cordel, e o que chegar daqui em diante é presente
		palco.fazerNoServidor(p -> p.getInventory().clearOrCountMatchingItems(i -> !i.is(Items.WRITTEN_BOOK), -1, p.inventoryMenu.getCraftSlots()));
		palco.comando("tp @p ~ ~ ~ 0 2");
		palco.esperar(45);
		palco.foto("presentes_1");
		final Map<String, UUID> trazem = palco.noServidor(NoiteDosMestres::testePresentes);
		palco.conferirIgual(3, trazem.size(), "cada vencido traz um: " + trazem.keySet());
		palco.conferirIgual(new java.util.HashSet<>(palco.noServidor(NoiteDosMestres::testeSorteados)),
				palco.noServidor(p -> mestres(p).stream().filter(m -> !m.getMainHandItem().isEmpty()).map(MestreEntity::slug).collect(java.util.stream.Collectors.toSet())),
				"e o mostra na mão");
		palco.conferir(trazem.containsKey("pena_mestra"), "na primeira vitória, um deles é a Pena Mestra");
		final String boneco = trazem.keySet().stream().filter(i -> i.startsWith("boneco_")).findFirst().orElseThrow();
		for (String item : trazem.keySet()) {
			clicarNele(palco, trazem.get(item));
			palco.esperar(12);
			palco.foto("presentes_2_" + item);
			final Component nome = palco.noServidor(p -> ((MestreEntity) p.level().getEntity(trazem.get(item))).getMainHandItem().getHoverName());
			palco.conferirIgual(1L, PlumasCena.leu(palco, "noite.presente.olhando", nome), "o nome do presente aparece embaixo: " + nome.getString());
		}
		palco.conferirIgual("PRESENTES", fase(palco), "olhar os três não leva nenhum");
		palco.conferir(palco.noServidor(p -> p.getInventory().countItem(br.galetocraft.registro.ModItens.PENAS_ESPECIAIS.get(br.galetocraft.captura.PenaEspecial.MESTRA)) == 0), "nada foi para a mochila ainda");
		clicarNele(palco, trazem.get(boneco));
		palco.esperar(12);
		clicarNele(palco, trazem.get(boneco));
		palco.esperar(12);
		palco.foto("presentes_3_levou");
		palco.conferirIgual(List.of(1, 0), palco.noServidor(p -> List.of(quantos(p, boneco), quantos(p, "pena_mestra"))), "leva só o que escolheu");
		palco.conferir(palco.noServidor(p -> mestres(p).stream().allMatch(m -> m.getMainHandItem().isEmpty())), "e os outros guardam os seus");
		palco.conferirIgual(1, palco.noServidor(NoiteDosMestres::testeNoites), "a primeira Noite vencida");
	}

	static int quantos(ServerPlayer p, String item) {
		return p.getInventory().countItem(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(br.galetocraft.GaletocraftMod.id(item)));
	}

	/** Chega perto, olha para ele e clica com o botão direito de verdade. */
	static void clicarNele(Palco palco, UUID quem) {
		palco.fazerNoServidor(p -> {
			final var m = p.level().getEntity(quem);
			final var de = m.position().subtract(m.getLookAngle().multiply(1, 0, 1).normalize().scale(-2.4));
			p.teleportTo(de.x, p.getY(), de.z);
			p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, m.getEyePosition().add(0, -0.4, 0));
			p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
		});
		palco.esperar(3);
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.esperar(1);
	}

	private static void depois(Palco palco) {
		estante(palco);
		palco.conferirIgual(NoiteDosMestres.Situacao.JA_FOI, palco.noCliente(mc -> NoiteDosMestres.situacao(mc.player)), "uma vez por noite");
		palco.conferir(!palco.noServidor(NoiteDosMestres::chamar), "chamar de novo na mesma noite não vale");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario(3)));
		palco.esperar(4);
		palco.foto("pagina_4_ja_foi");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		final ItemStack livro = palco.noServidor(p -> cordel(p).copy());
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, livro.copy());
		});
		palco.comando("time set noon");
		palco.esperar(15);
		palco.foto("cordel_na_mao");
		palco.fazerNoCliente(mc -> mc.setScreen(new BookViewScreen(BookViewScreen.BookAccess.fromItem(livro))));
		for (int i = 0; i < 8; i++) {
			final int pagina = i;
			palco.fazerNoCliente(mc -> ((BookViewScreen) mc.screen).setPage(pagina));
			palco.esperar(3);
			palco.foto("cordel_" + (i + 1));
		}
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("time set 1000");
		palco.comando("time add 24000");
		palco.esperar(5);
		palco.conferirIgual(NoiteDosMestres.Situacao.LIVRE, palco.noCliente(mc -> NoiteDosMestres.situacao(mc.player)), "no outro dia dá para chamar outra vez");
	}

	/** Quantos bonecos do Mestre Terreiro há com a pessoa e no chão em volta dela. */
	private static int doTerreiro(ServerPlayer p) {
		return p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(8),
				i -> i.getItem().getHoverName().getString().contains("Terreiro")).size() + quantos(p, "boneco_terreiro");
	}

	/** Os nove bonecos de barro em cima de uma prateleira, de dia e de perto. */
	private static void estante(Palco palco) {
		palco.comando("time set noon");
		int x = -4;
		for (String m : NoiteLugar.ORDEM) {
			palco.comando("setblock " + x + " -60 14 minecraft:spruce_planks");
			palco.comando("setblock " + x + " -59 14 galetocraft:boneco_" + m + "[facing=north]");
			palco.comando("setblock " + x + " -60 15 minecraft:spruce_planks");
			palco.comando("setblock " + x + " -59 15 minecraft:spruce_planks");
			palco.comando("setblock " + x++ + " -58 15 minecraft:spruce_planks");
		}
		olharDe(palco, 0.5, -60, 10.6, 0, 4);
		palco.esperar(10);
		palco.foto("bonecos_1");
		olharDe(palco, -1.5, -60, 11.8, 0, 14);
		palco.foto("bonecos_2_perto");
		olharDe(palco, 2.5, -60, 11.8, 0, 14);
		palco.foto("bonecos_3_perto");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		olharDe(palco, 0.5, -60, 11.1, 0, 12);
		palco.foto("bonecos_4_todos");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		final int tinha = palco.noServidor(NoiteCena::doTerreiro); // o presente da Noite pode ter sido este mesmo boneco
		palco.fazerNoServidor(p -> p.gameMode.destroyBlock(new net.minecraft.core.BlockPos(NoiteLugar.ORDEM.indexOf("terreiro") - 4, -59, 14)));
		palco.esperar(5);
		palco.conferirIgual(tinha + 1, palco.noServidor(NoiteCena::doTerreiro), "quebrado, o boneco volta para o dono");
		palco.comando("fill -4 -60 13 4 -57 16 minecraft:air");
		palco.comando("kill @e[type=item]");
	}

	// ---------------------------------------------------------------- os versos cabem no livro

	/** Com a letra de verdade: cada estrofe, nas duas línguas e com o nome mais comprido, cabe nas 14 linhas da página. */
	private static void cordelCabe(Palco palco) {
		final List<String> chaves = new ArrayList<>(List.of("abertura.1", "abertura.2", "meio.1", "meio.2", "fim.1", "fim.2"));
		NoiteLugar.ORDEM.forEach(m -> chaves.add("luta." + m));
		final Map<String, Integer> fora = new java.util.TreeMap<>(), linhas = new java.util.TreeMap<>();
		palco.fazerNoCliente(mc -> {
			for (Lingua l : Lingua.values())
				for (String c : chaves) {
					final int n = 4 + mc.font.split(net.minecraft.network.chat.Component.literal(Textos.em(l, "noite.cordel." + c, "Mariposocó WWWWW")), 114).size();
					linhas.put(c + " " + l, n);
					if (n > 14)
						fora.put(c + " " + l, n);
				}
		});
		palco.log("linhas por página: " + linhas);
		palco.conferirIgual(Map.of(), fora, "toda estrofe cabe na página");
	}
}
