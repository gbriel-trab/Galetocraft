package br.galetocraft.teste.cena;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import br.galetocraft.client.movimento.Maciez;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * O movimento dentro do jogo, filmado: um quadro por tick, em PNGs (depois o ffmpeg junta).
 * GALETO_FILME = "passeio" (anda, vira, corre, cai de um degrau e para), "luta" (uma Rinha de verdade, rodada por rodada) ou os dois;
 * "desfile" (parado, andando, correndo, cantando e se exibindo, no chão da casa de cada um);
 * GALETO_QUEM = "pirococo,cocorrego" (passeio e desfile) e GALETO_PARES = "pirococo:frankoco" (luta).
 */
public final class MovimentoCena implements CenaNoJogo {
	private static final List<String> FILMES = lista("GALETO_FILME", "passeio,luta"), QUEM = lista("GALETO_QUEM", "pirococo,cocorrego,sirenoco"), PARES = lista("GALETO_PARES", "pirococo:frankoco");
	private static final int RODADAS = Integer.parseInt(System.getenv().getOrDefault("GALETO_RODADAS", "3"));
	private static final boolean SEM_TELA = System.getenv("GALETO_SEM_TELA") != null;
	/** GALETO_PERTO=0.6: a câmera do passeio fica mais perto que o normal (1). */
	private static final double PERTO = Double.parseDouble(System.getenv().getOrDefault("GALETO_PERTO", "1"));

	private Palco palco;
	private Path pasta;
	private int quadro;

	private static List<String> lista(String nome, String padrao) {
		return Arrays.stream(System.getenv().getOrDefault(nome, padrao).split(",")).toList();
	}

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.contexto.getInput().resizeWindow(960, 540);
		if (FILMES.contains("passeio"))
			QUEM.forEach(this::passeio);
		if (FILMES.contains("luta"))
			PARES.forEach(p -> luta(p.split(":")[0], p.split(":")[1]));
		if (FILMES.contains("desfile"))
			QUEM.forEach(this::desfile);
		palco.contexto.getInput().resizeWindow(854, 480);
	}

	private void filme(String nome) {
		this.pasta = Path.of("screenshots", "filme_" + nome);
		this.quadro = 0;
		try {
			Files.createDirectories(this.pasta);
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Um tick e uma foto dele. */
	private void roda(int ticks) {
		for (int i = 0; i < ticks; i++) {
			this.palco.contexto.waitTick();
			this.palco.fazerNoCliente(mc -> acompanhar(mc));
			final Path arquivo = this.pasta.resolve(String.format(Locale.ROOT, "%04d.png", this.quadro++));
			this.palco.fazerNoCliente(mc -> Screenshot.takeScreenshot(mc.getMainRenderTarget(), im -> {
				try (im) {
					im.writeToFile(arquivo);
				} catch (IOException e) {
					throw new IllegalStateException(e);
				}
			}));
		}
	}

	/** A câmera anda de lado com ele: ele fica no meio do quadro e o chão é que passa. */
	private void acompanhar(net.minecraft.client.Minecraft mc) {
		if (this.ele == null || !(mc.level.getEntity(this.ele.getId()) instanceof GaloEntity g) || mc.player == null)
			return;
		final double longe = (2.4 + g.alturaDoDesenho() * 2.6) * PERTO;
		mc.player.setDeltaMovement(Vec3.ZERO);
		mc.player.setPos(g.getX(), g.getY() + g.alturaDoDesenho() * 0.75 - mc.player.getEyeHeight(), g.getZ() - longe);
		mc.player.setOldPosAndRot();
		mc.player.setYRot(0);
		mc.player.setXRot(6);
		mc.player.yRotO = 0;
		mc.player.xRotO = 6;
	}

	// ------------------------------------------------------------------ no mundo
	private GaloEntity ele;

	private void passeio(String especie) {
		this.palco.limpar();
		final int visao = this.palco.noCliente(mc -> mc.options.fov().get());
		this.palco.fazerNoCliente(mc -> {
			mc.options.hideGui = true;
			mc.options.fov().set(40);
		});
		Vitrines.montar(this.palco, new Vitrines.Cenario("4000", p -> {
			p.caixa(-9, 0, 2, -4, 1, 6, "grass_block");
			p.caixa(-9, 0, 9, 9, 0, 9, "oak_fence");
		}));
		this.palco.comando("gamemode spectator @p");
		Vitrines.olhar(this.palco, new Vec3(0, Vitrines.CHAO + 1.4, 3), 9.5, 0, 1.6);
		this.ele = this.palco.noServidor(j -> {
			final ServerLevel mundo = (ServerLevel) j.level();
			final GaloEntity g = GaloEntity.porCopia(mundo, especie, Palco.galeto(especie + ":20", mundo.getRandom()).individuo(), Papel.COMPANHIA, new Vec3(-5.4, Vitrines.CHAO + 2, 4), -90);
			g.setCustomNameVisible(false);
			g.removeAllGoals(x -> true);
			mundo.addFreshEntity(g);
			return g;
		});
		this.palco.esperar(20);
		filme("passeio_" + especie);
		final double[] maior = new double[5];
		roda(6);
		final double passeio = this.palco.noServidor(j -> this.ele.modPasseio());
		ate(new Vec3(-3, Vitrines.CHAO, 4), passeio, 80, maior);     // anda e cai do degrau
		ate(new Vec3(0, Vitrines.CHAO, 4), passeio, 50, maior);
		ate(new Vec3(4, Vitrines.CHAO, 5), 0.8, 60, maior);         // trota
		ate(new Vec3(4.5, Vitrines.CHAO, 1.5), 0.8, 60, maior);    // a curva
		ate(new Vec3(-3, Vitrines.CHAO, 1), 1.35, 70, maior);      // corre
		ate(new Vec3(0, Vitrines.CHAO, 4), 1.35, 60, maior);
		roda(30);                                                  // freia e fica
		olha(new Vec3(0, Vitrines.CHAO + 1, -6), 30);              // vira no lugar para olhar a câmera
		olha(new Vec3(-8, Vitrines.CHAO + 1, 4), 30);
		this.palco.fazerNoServidor(j -> this.ele.tocar("exibir"));
		roda(24);
		this.palco.fazerNoServidor(j -> this.ele.getNavigation().moveTo(4, Vitrines.CHAO, 4, 0.8)); // sai andando no meio do gesto: o gesto acaba
		roda(40);
		this.palco.log(String.format(Locale.ROOT, "BALANÇO %s: curva %.1f°, arranque %.1f°, amassa %.0f%%, peças %.1f°", especie, Math.toDegrees(maior[0]), Math.toDegrees(maior[1]), maior[2] * 100, Math.toDegrees(maior[3])));
		this.palco.conferir(maior[3] > Math.toRadians(2), especie + ": rabo e crista sentem o caminho dele");
		this.palco.conferir(Math.toDegrees(maior[0]) < 15 && maior[2] < 0.25, especie + ": e o corpo não exagera");
		this.palco.fazerNoServidor(j -> this.ele.discard());
		this.ele = null;
		this.palco.fazerNoCliente(mc -> {
			mc.options.hideGui = false;
			mc.options.fov().set(visao);
		});
	}

	/** O chão e a hora em que cada um desfila; quem não está aqui desfila na grama, de dia. */
	private static final Map<String, String[]> CASA = Map.ofEntries(Map.entry("tartugalo", new String[] { "sand", "4000" }), Map.entry("polvoco", new String[] { "sand", "4000" }),
			Map.entry("baiaco", new String[] { "sand", "4000" }), Map.entry("martelion", new String[] { "smooth_sandstone", "4000" }), Map.entry("morsgard", new String[] { "snow_block", "4000" }),
			Map.entry("medusiria", new String[] { "prismarine", "4000" }), Map.entry("abissolume", new String[] { "deepslate", "12900" }), Map.entry("glacibala", new String[] { "snow_block", "4000" }),
			Map.entry("orcarrasco", new String[] { "smooth_basalt", "4000" }), Map.entry("nidharok", new String[] { "crimson_nylium", "4000" }),
			Map.entry("abissario", new String[] { "gravel", "12900" }));

	private void desfile(String especie) {
		this.palco.limpar();
		final int visao = this.palco.noCliente(mc -> mc.options.fov().get());
		this.palco.fazerNoCliente(mc -> {
			mc.options.hideGui = true;
			mc.options.fov().set(40);
		});
		final String[] casa = CASA.getOrDefault(especie, new String[] { "grass_block", "4000" });
		Vitrines.montar(this.palco, new Vitrines.Cenario(casa[1], p -> {}));
		this.palco.comando("fill -40 -61 -20 40 -61 70 " + casa[0]);
		this.palco.comando("gamemode spectator @p");
		Vitrines.olhar(this.palco, new Vec3(-6, Vitrines.CHAO + 1.4, 3), 9.5, 0, 1.6);
		this.ele = this.palco.noServidor(j -> {
			final ServerLevel mundo = (ServerLevel) j.level();
			final GaloEntity g = GaloEntity.porCopia(mundo, especie, Palco.galeto(especie + ":20", mundo.getRandom()).individuo(), Papel.COMPANHIA, new Vec3(-7.5, Vitrines.CHAO, 3), -90);
			g.setCustomNameVisible(false);
			g.removeAllGoals(x -> true);
			mundo.addFreshEntity(g);
			return g;
		});
		for (int i = 0; i < 20; i++) { // a câmera já começa no lugar
			this.palco.esperar(1);
			this.palco.fazerNoCliente(this::acompanhar);
		}
		filme("desfile_" + especie);
		final double[] maior = new double[5];
		final double passeio = this.palco.noServidor(j -> this.ele.modPasseio());
		roda(16);
		ate(new Vec3(-2, Vitrines.CHAO, 3), passeio, 48, maior);
		ate(new Vec3(9, Vitrines.CHAO, 3), 1.35, 44, maior);
		this.palco.fazerNoServidor(j -> this.ele.getNavigation().stop());
		final Vec3 camera = this.palco.noServidor(j -> this.ele.position().add(0, this.ele.getBbHeight() * 0.7, -9));
		olha(camera, 22);
		this.palco.fazerNoServidor(j -> this.ele.tocar("cantar"));
		olha(camera, 42);
		this.palco.fazerNoServidor(j -> this.ele.tocar("exibir"));
		olha(camera, 38);
		this.palco.conferir(this.quadro > 120, especie + ": desfilou em " + this.quadro + " quadros");
		this.palco.fazerNoServidor(j -> this.ele.discard());
		this.ele = null;
		this.palco.comando("fill -40 -61 -20 40 -61 70 grass_block");
		this.palco.fazerNoCliente(mc -> {
			mc.options.hideGui = false;
			mc.options.fov().set(visao);
		});
	}

	private void olha(Vec3 onde, int ticks) {
		for (int i = 0; i < ticks; i++) {
			this.palco.fazerNoServidor(j -> this.ele.getLookControl().setLookAt(onde.x, onde.y, onde.z, 30, 30));
			roda(1);
		}
	}

	/** Vai até lá e filma o caminho. */
	private void ate(Vec3 onde, double pressa, int ticks, double[] maior) {
		this.palco.fazerNoServidor(j -> this.ele.getNavigation().moveTo(onde.x, onde.y, onde.z, pressa));
		final int id = this.ele.getId();
		for (int i = 0; i < ticks; i++) {
			roda(1);
			final double[] agora = this.palco.noCliente(mc -> mc.level.getEntity(id) instanceof GaloEntity g ? Maciez.de(g).testeCaminho() : new double[5]);
			for (int k = 0; k < maior.length; k++)
				maior[k] = Math.max(maior[k], Math.abs(agora[k]));
			if (this.palco.noServidor(j -> {
				if (this.ele.position().distanceTo(onde) > 1 && this.ele.onGround() && this.ele.getNavigation().isDone())
					this.ele.getNavigation().moveTo(onde.x, onde.y, onde.z, pressa); // na queda ele perde o caminho
				return this.ele.onGround() && this.ele.getNavigation().isDone();
			}))
				return;
		}
	}

	// ------------------------------------------------------------------ na Rinha
	private void luta(String meu, String outro) {
		this.palco.limpar();
		this.palco.bando(meu + ":30", "cocorrego:30");
		this.palco.conferir(LutaDeTeste.contraIndomado(this.palco, outro + ":30") && LutaDeTeste.suaVez(this.palco), meu + " contra " + outro + ": a Rinha abriu");
		if (SEM_TELA)
			TelaRinha.filmando = true;
		filme("luta_" + meu + "_" + outro);
		roda(12);
		for (int r = 0; r < RODADAS; r++) {
			LutaDeTeste.jogar(this.palco, true);
			for (int t = 0; t < 420; t++) {
				roda(1);
				if (t > 20 && this.palco.noCliente(mc -> !(mc.screen instanceof TelaRinha t2) || !t2.aguardando()))
					break;
			}
			if (!this.palco.tela().equals("TelaRinha"))
				break;
		}
		roda(20);
		TelaRinha.filmando = false;
	}
}
