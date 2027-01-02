package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

import br.galetocraft.trabalho.Jeito;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galo.Individuo;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** O mundo de teste e os atalhos que toda {@link CenaNoJogo} usa. O chão fica em y = −60, com o jogador em volta de 0 0. */
@SuppressWarnings("UnstableApiUsage")
public final class Palco {
	public final ClientGameTestContext contexto;
	public final TestServerContext servidor;
	private final String cena;
	private final List<String> falhas = new ArrayList<>();
	private int conferidos;

	Palco(ClientGameTestContext contexto, TestServerContext servidor, String cena) {
		this.contexto = contexto;
		this.servidor = servidor;
		this.cena = cena;
	}

	public void log(String texto) {
		System.out.println("[" + cena + "] " + texto);
	}

	/** Anota se a condição vale; a cena segue, e o teste falha no fim com a lista do que não valeu. */
	public void conferir(boolean certo, String oQue) {
		conferidos++;
		log((certo ? "OK  " : "ERRO ") + oQue);
		if (!certo)
			falhas.add(cena + ": " + oQue);
	}

	public void conferirIgual(Object esperado, Object veio, String oQue) {
		conferir(java.util.Objects.equals(esperado, veio), oQue + " (esperado " + esperado + ", veio " + veio + ")");
	}

	List<String> falhas() {
		log(conferidos + " conferidos, " + falhas.size() + " errados");
		return falhas;
	}

	public void comando(String comando) {
		servidor.runCommand(comando);
	}

	/** Deixa passar estes ticks (20 = 1 segundo). */
	public void esperar(int ticks) {
		contexto.waitTicks(ticks);
	}

	/** Espera a condição valer, olhando a cada tick, até o limite. Devolve se ela valeu. */
	public boolean esperarAte(int limite, BooleanSupplier condicao) {
		for (int i = 0; i < limite; i++) {
			if (condicao.getAsBoolean())
				return true;
			contexto.waitTick();
		}
		return condicao.getAsBoolean();
	}

	/**
	 * Espera o terreno, ou a luz dele, com o relógio devagar. O servidor só carrega um lugar e refaz a luz no tempo que sobra de cada
	 * tique: numa cena acelerada e com a máquina cheia ele fica sempre atrasado, não sobra nada, e nem o lugar nem a luz vêm por mais
	 * que se espere. Se nem assim vem, é porque só o desenho de cada tique já leva mais que isso (uma cidade inteira na tela): aí o
	 * relógio anda mais devagar ainda. Depois ele volta ao passo em que estava.
	 */
	public boolean esperarComFolga(BooleanSupplier pronto) {
		if (pronto.getAsBoolean())
			return true;
		final float passo = noServidor(p -> p.level().getServer().tickRateManager().tickrate());
		try {
			for (int[] calma : new int[][] { { 10, 400 }, { 3, 400 }, { 1, 150 } }) { // tiques por segundo, quantos
				fazerNoServidor(p -> p.level().getServer().tickRateManager().setTickRate(Math.min(passo, calma[0])));
				if (esperarAte(calma[1], pronto))
					return true;
			}
			return false;
		} finally {
			fazerNoServidor(p -> p.level().getServer().tickRateManager().setTickRate(passo));
		}
	}

	/**
	 * Espera o terreno deste retângulo carregar. Com a máquina cheia, ele demora depois de um teleporte ou de um forceload, e
	 * montar um cenário antes disso não monta nada ("That position is not loaded").
	 */
	public void carregar(int deX, int deZ, int ateX, int ateZ) {
		final boolean pronto = esperarComFolga(() -> noServidor(p -> {
			for (int x = deX >> 4; x <= ateX >> 4; x++)
				for (int z = deZ >> 4; z <= ateZ >> 4; z++)
					if (((ServerLevel) p.level()).getChunkSource().getChunkNow(x, z) == null)
						return false;
			return true;
		}));
		if (!pronto)
			throw new AssertionError("o terreno de " + deX + " " + deZ + " a " + ateX + " " + ateZ + " não carregou");
	}

	/**
	 * Espera o lugar onde o jogador está voltar à vida: logo depois de um teleporte para longe, o servidor ainda não vê quem está
	 * ali (nem quem acabou de nascer).
	 */
	public void chegar() {
		acordar(16);
	}

	/**
	 * O mesmo, até esta distância do jogador. Para quem vem andando de longe: num pedaço da estrada que o servidor ainda não acordou
	 * ninguém anda, e o galista, por regra do jogo, segue viagem na hora.
	 */
	public void acordar(int raio) {
		if (!esperarComFolga(() -> noServidor(p -> {
			for (int x = -raio; x <= raio; x += 16)
				for (int z = -raio; z <= raio; z += 16)
					if (!((ServerLevel) p.level()).isPositionEntityTicking(p.blockPosition().offset(x, 0, z)))
						return false;
			return true;
		})))
			throw new AssertionError("o terreno até " + raio + " blocos do jogador não carregou");
	}

	/** Troca a língua do jogo, como na tela de idiomas (o servidor também fica sabendo). Devolve a que era, para a cena pôr de volta. */
	public String lingua(String nova) {
		final String antes = noCliente(mc -> mc.options.languageCode);
		final var recarga = noCliente(mc -> {
			if (nova.equals(antes) && nova.equals(mc.getLanguageManager().getSelected()))
				return null;
			mc.options.languageCode = nova;
			mc.getLanguageManager().setSelected(nova);
			mc.options.broadcastOptions();
			return mc.reloadResourcePacks();
		});
		if (recarga != null)
			contexto.waitFor(mc -> recarga.isDone() && mc.getOverlay() == null, 2400);
		return antes;
	}

	/** Foto da tela em build/run/clientGameTest/screenshots. */
	public void foto(String nome) {
		final var opcoes = net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions.of(cena.toLowerCase(java.util.Locale.ROOT) + "_" + nome);
		contexto.takeScreenshot(System.getenv("GALETO_FOTO_GRANDE") == null ? opcoes : opcoes.withSize(1920, 1080)); // grande: para a página do mod
	}

	/** Roda no servidor, com o jogador do teste. */
	public <T> T noServidor(Function<ServerPlayer, T> acao) {
		return servidor.computeOnServer(s -> acao.apply(s.getPlayerList().getPlayers().get(0)));
	}

	public void fazerNoServidor(java.util.function.Consumer<ServerPlayer> acao) {
		servidor.runOnServer(s -> acao.accept(s.getPlayerList().getPlayers().get(0)));
	}

	public <T> T noCliente(Function<Minecraft, T> acao) {
		return contexto.computeOnClient(acao::apply);
	}

	public void fazerNoCliente(java.util.function.Consumer<Minecraft> acao) {
		contexto.runOnClient(acao::accept);
	}

	/** Nome da tela aberta ("nenhuma" se não há). */
	public String tela() {
		return noCliente(mc -> mc.screen == null ? "nenhuma" : mc.screen.getClass().getSimpleName());
	}

	/** Dá ao jogador este bando ("taturico:12" = espécie e nível), no lugar do que ele tinha, já com o inicial escolhido. */
	public List<UUID> bando(String... galetos) {
		return noServidor(p -> {
			EquipeTreinador eq = new EquipeTreinador(List.of(), List.of(), true, true);
			final List<UUID> ids = new ArrayList<>();
			for (String g : galetos) {
				final EquipeTreinador.Guardado novo = galeto(g, p.getRandom());
				ids.add(novo.id());
				eq = eq.comCapturado(novo);
			}
			EquipeTreinador.gravar(p, eq);
			return ids;
		});
	}

	/** Um galeto guardado ("taturico:12" = espécie e nível). Nas cenas todos têm o mesmo jeito de trabalhar, para elas darem sempre o mesmo resultado. */
	public static EquipeTreinador.Guardado galeto(String especieENivel, RandomSource rnd) {
		return galeto(especieENivel, rnd, Jeito.DORMINHOCO);
	}

	public static EquipeTreinador.Guardado galeto(String especieENivel, RandomSource rnd, Jeito jeito) {
		final String[] g = especieENivel.split(":");
		UUID id = UUID.randomUUID();
		while (Jeito.de(id) != jeito)
			id = UUID.randomUUID();
		return new EquipeTreinador.Guardado(id, g[0], Individuo.novo(DadosGaletocraft.get().especie(g[0]), rnd, Integer.parseInt(g[1])));
	}

	/** Os galetos que estão no mundo agora. */
	public static List<GaloEntity> galetos(ServerPlayer p) {
		return p.level().getEntitiesOfClass(GaloEntity.class, p.getBoundingBox().inflate(160));
	}

	/** Volta o jogador e o mundo ao começo: dia limpo, sem galetos, sem tela, a Torcida vazia, no meio do mapa olhando para o sul. */
	public void limpar() {
		fazerNoCliente(mc -> mc.setScreen(null));
		fazerNoServidor(p -> p.setAttached(br.galetocraft.rinha.Torcida.TIPO, 0));
		semNinguem();
		comando("time set noon");
		comando("weather clear");
		comando("gamemode survival @p");
		comando("tp @p 0.5 -60 0.5 0 0");
		chegar();
		esperar(10);
	}

	/** Tira do mundo, na hora, tudo o que não é jogador. O /kill deixa os galetos caindo e soltando fumaça por uns dois segundos. */
	public void semNinguem() {
		fazerNoServidor(p -> {
			final List<Entity> fora = new ArrayList<>();
			((ServerLevel) p.level()).getAllEntities().forEach(e -> {
				if (!(e instanceof Player))
					fora.add(e);
			});
			fora.forEach(Entity::discard);
		});
		esperar(2);
	}
}
