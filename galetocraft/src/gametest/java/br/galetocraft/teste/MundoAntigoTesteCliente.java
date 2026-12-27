package br.galetocraft.teste;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.estreia.Estreia;
import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.Torcida;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/**
 * GALETO_ANTIGO=1: abre um mundo salvo pela versão de antes das ideias aprovadas ({@code mundo_antigo.zip}, de 22/12/2026) e
 * confere que nada do jogador se perde. O mundo tem 8 galetos (5 no Bando), Pena de nível 3 na mochila e outra num baú, 3
 * galetos soltos, um Mestre, uma vaca e um zumbi com nome, um burro com baú, uma galinha, um aldeão, um suporte e um barco.
 * <p>GALETO_ANTIGO=/pasta/de/um/mundo GALETO_SAIDA=/outra: abre uma cópia dele, passeia por terreno velho e novo, fecha, abre de
 * novo e deixa o resultado na outra pasta, para comparar o antes e o depois arquivo por arquivo.
 * GALETO_LUGARES="640,816 -900,0": onde passear (x,z); sem isto, quatro voltas em torno da casa.
 */
@SuppressWarnings("UnstableApiUsage")
public class MundoAntigoTesteCliente implements FabricClientGameTest {
	private final List<String> falhas = new ArrayList<>();
	private ClientGameTestContext contexto;
	private TestSingleplayerContext mundo;

	@Override
	public void runTest(ClientGameTestContext contexto) {
		if (System.getenv("GALETO_ANTIGO") == null)
			return;
		this.contexto = contexto;
		TesteLeve.preparar(contexto, 854, 480);
		final TestWorldSave salvo;
		try (TestSingleplayerContext novo = contexto.worldBuilder().create()) {
			salvo = novo.getWorldSave();
		}
		if (!System.getenv("GALETO_ANTIGO").equals("1")) {
			passear(salvo, Path.of(System.getenv("GALETO_ANTIGO")));
			return;
		}
		final String equipe = porNoLugar(salvo.getSaveDirectory());

		List<String> chao = List.of();
		for (int vez = 1; vez <= 2; vez++) {
			mundo = salvo.open();
			try {
				TesteLeve.esperarMundo(contexto, mundo);
				contexto.waitTicks(60);
				final String q = vez == 1 ? "" : " (abrindo de novo)";
				conferirIgual("nenhuma", contexto.computeOnClient(mc -> mc.screen == null ? "nenhuma" : mc.screen.getClass().getSimpleName()), "nenhuma tela de quem está começando" + q);
				conferirIgual(equipe, noServidor(p -> retrato(EquipeTreinador.de(p))), "os mesmos 8 galetos, nos mesmos lugares" + q);
				conferir(noServidor(p -> EquipeTreinador.de(p).escolheuInicial() && !Estreia.pendente(p) && Estreia.doJogador(p).isEmpty()), "quem já jogava não ganha a estreia" + q);
				conferir(noServidor(p -> PenaDoJogador.nivel(p) == 3 && PenaDoJogador.xp(p) == DadosGaletocraft.get().xpTotalPena(3) + 11), "a Pena continua no nível 3, com a mesma XP" + q);
				conferir(noServidor(p -> p.getInventory().getItem(4).is(ModItens.PENA_CAPTURA)), "e no mesmo lugar da mochila" + q);
				conferirIgual(65, noServidor(p -> p.getAttachedOrElse(Torcida.TIPO, -1)), "a Torcida guardada" + q);
				conferirIgual(8L, noServidor(p -> StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false)
						.filter(e -> Descobertas.de(p).conhecimento(e.id()) == Descobertas.Conhecimento.CAPTURADA).count()), "espécies capturadas no Galetário" + q);
				conferir(noServidor(p -> p.level().getBlockEntity(new BlockPos(2, -60, 2)) instanceof ChestBlockEntity b && b.getItem(0).is(ModItens.PENA_CAPTURA)
						&& Stream.iterate(1, i -> i < 25, i -> i + 1).allMatch(i -> !b.getItem(i).isEmpty())), "o baú com a outra Pena e os 24 ovos" + q);
				conferirIgual(List.of(), tipos(e -> e instanceof Mob && BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals("minecraft")), "bichos do Minecraft" + q);
				conferirIgual(List.of("armor_stand", "oak_boat"), tipos(e -> e.getType() == EntityType.ARMOR_STAND || e.getType() == EntityType.OAK_BOAT), "o suporte e o barco ficam" + q);
				conferirIgual(List.of("mestre"), tipos(MestreEntity.class::isInstance), "o Mestre continua" + q);
				conferir(noServidor(p -> StreamSupport.stream(p.level().getAllEntities().spliterator(), false).filter(MestreEntity.class::isInstance)
						.map(MestreEntity.class::cast).allMatch(m -> m.fogoAceso() && m.falta() > 70000)), "acendeu a fogueira e tem três dias pela frente" + q);
				System.out.println("[Antigo] galetos soltos" + q + ": " + tipos(GaloEntity.class::isInstance));
				chao = noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40)).stream()
						.map(i -> i.getItem().getCount() + " " + BuiltInRegistries.ITEM.getKey(i.getItem().getItem()).getPath()).sorted().toList());
				conferirIgual(List.of("1 chest", "1 saddle", "7 diamond"), chao, "o que o burro carregava está no chão, uma vez só" + q);
				final String copia = ler(salvo.getSaveDirectory().resolve("galetocraft_bichos_guardados.txt"));
				conferir(copia.contains("Mimosa") && copia.contains("Zé") && copia.lines().count() == 2, "a vaca e o zumbi com nome estão copiados no arquivo, uma vez cada" + q);
				if (vez == 1)
					contexto.takeScreenshot("antigo_na_versao_nova");
			} finally {
				mundo.close();
			}
		}
		System.out.println("[ANTIGO] " + (falhas.isEmpty() ? "tudo certo" : falhas.size() + " erros"));
		if (!falhas.isEmpty())
			throw new AssertionError(String.join("\n", falhas));
	}

	private void passear(TestWorldSave salvo, Path antigo) {
		esvaziar(salvo.getSaveDirectory());
		copiar(antigo, salvo.getSaveDirectory());
		for (int vez = 1; vez <= 2; vez++) {
			mundo = salvo.open();
			try {
				TesteLeve.esperarMundo(contexto, mundo);
				contexto.waitTicks(100);
				contexto.takeScreenshot("antigo_casa_" + vez);
				final BlockPos casa = noServidor(p -> p.blockPosition());
				final String[] voltas = System.getenv().getOrDefault("GALETO_LUGARES", "220,0 0,220 -900,0 0,-900").split(" ");
				for (int i = 0; vez == 1 && i < voltas.length; i++) {
					mundo.getServer().runCommand("tp @p " + voltas[i].replace(",", " 150 ") + " 0 60");
					contexto.waitTicks(40);
					mundo.getClientWorld().waitForChunksRender();
					contexto.takeScreenshot("antigo_volta_" + i);
				}
				mundo.getServer().runCommand("tp @p " + casa.getX() + " " + casa.getY() + " " + casa.getZ());
				contexto.waitTicks(40);
			} finally {
				mundo.close();
			}
		}
		copiar(salvo.getSaveDirectory(), Path.of(System.getenv("GALETO_SAIDA")));
		System.out.println("[ANTIGO] passeio terminado");
	}

	private static void esvaziar(Path pasta) {
		try (Stream<Path> l = Files.walk(pasta)) {
			for (Path p : l.sorted(Comparator.reverseOrder()).toList())
				if (!p.equals(pasta))
					Files.delete(p);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void copiar(Path de, Path para) {
		try (Stream<Path> l = Files.walk(de)) {
			for (Path p : l.toList()) {
				final Path a = para.resolve(de.relativize(p).toString());
				if (Files.isDirectory(p))
					Files.createDirectories(a);
				else if (!p.endsWith("session.lock"))
					Files.copy(p, a, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Troca o mundo recém-criado pelo antigo. Devolve o Bando e o Plantel que o jogador tinha nele. */
	private static String porNoLugar(Path pasta) {
		try (InputStream e = MundoAntigoTesteCliente.class.getResourceAsStream("/mundo_antigo.zip"); ZipInputStream zip = new ZipInputStream(e)) {
			esvaziar(pasta);
			String equipe = null;
			for (ZipEntry z; (z = zip.getNextEntry()) != null;) {
				if (z.isDirectory())
					continue;
				if (z.getName().equals("equipe.txt")) {
					equipe = new String(zip.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).strip();
					continue;
				}
				final Path a = pasta.resolve(z.getName()).normalize();
				if (!a.startsWith(pasta))
					throw new IOException("caminho estranho: " + z.getName());
				Files.createDirectories(a.getParent());
				Files.copy(zip, a, StandardCopyOption.REPLACE_EXISTING);
			}
			return equipe;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static String ler(Path arquivo) {
		try {
			return Files.exists(arquivo) ? Files.readString(arquivo) : "";
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Uma linha por galeto, só com o que já existia na versão antiga. */
	private static String retrato(EquipeTreinador eq) {
		final StringBuilder s = new StringBuilder();
		for (List<Guardado> l : List.of(eq.equipe(), eq.reservas())) {
			for (Guardado g : l)
				s.append(g.id()).append(' ').append(g.especie()).append(' ').append(g.individuo().nivel()).append(' ').append(g.individuo().xp()).append(' ')
						.append(g.individuo().sexo()).append(' ').append(Stream.of(Atributo.values())
								.map(a -> g.individuo().sangue(a) + "/" + g.individuo().tempera(a)).collect(Collectors.joining(","))).append(';');
			s.append('|');
		}
		return s.toString();
	}

	private List<String> tipos(java.util.function.Predicate<Entity> quais) {
		return noServidor(p -> {
			final List<String> l = new ArrayList<>();
			p.level().getAllEntities().forEach(e -> {
				if (quais.test(e))
					l.add(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath());
			});
			l.sort(null);
			return l;
		});
	}

	private void conferirIgual(Object esperado, Object veio, String oQue) {
		conferir(esperado.equals(veio), oQue + " (esperado " + esperado + ", veio " + veio + ")");
	}

	private void conferir(boolean certo, String oQue) {
		System.out.println("[Antigo] " + (certo ? "OK  " : "ERRO ") + oQue);
		if (!certo)
			falhas.add("Mundo antigo: " + oQue);
	}

	private <T> T noServidor(Function<ServerPlayer, T> acao) {
		return mundo.getServer().computeOnServer(s -> acao.apply(s.getPlayerList().getPlayers().get(0)));
	}
}
