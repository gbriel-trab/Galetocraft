package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.client.Opcoes;
import br.galetocraft.client.mundo.Cantoria;
import br.galetocraft.client.mundo.PenaDouradaParticle;
import br.galetocraft.client.mundo.PenasDouradas;
import br.galetocraft.client.tela.TelaSons;
import br.galetocraft.entidade.AcessoGaleto;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.mundo.CantoRaro;
import br.galetocraft.mundo.PenaDourada;
import br.galetocraft.registro.ModSons;
import br.galetocraft.spawn.AcessoVisitas;
import br.galetocraft.teste.mixin.ParticleEngineAcesso;
import br.galetocraft.teste.mixin.SoundEngineAcesso;
import br.galetocraft.teste.mixin.SoundManagerAcesso;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Cantou fora de hora (ideia 6) e a voz de cada um (ideia 10): a melodia certa, vinda do lugar certo, uma vez só; as penas
 * douradas voando para lá; e o volume que o jogador escolheu valendo em todo som do mod.
 * <p>
 * A máquina de teste não tem placa de som: a conferência é pelo volume com que cada som sairia. Com GALETO_SOM=1 e o OpenAL
 * gravando em arquivo (ALSOFT_DRIVERS=wave), a cena só toca os quatro cantos, de perto e de longe, no ritmo certo.
 */
public final class CantoCena implements CenaNoJogo {
	@Override
	public void rodar(Palco palco) {
		if (System.getenv("GALETO_SOM") != null) {
			gravar(palco);
			return;
		}
		final int vozes = palco.noCliente(mc -> {
			mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(1.0);
			return Opcoes.vozes();
		});
		// um lago ao sul, para a Sirenocó
		Relogio.comandos(palco, "fill -26 -61 10 26 -61 30 water", "tp @p 0.5 -60 0.5 0 0");
		palco.esperar(10);
		cantos(palco);
		umaVezSo(palco);
		desligado(palco);
		longe(palco);
		volumes(palco);
		amostra(palco);
		penaDeTodos(palco);
		palco.fazerNoCliente(mc -> {
			Opcoes.vozes(vozes);
			Opcoes.cantoRaro(true);
			mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
		});
		palco.comando("fill -26 -61 10 26 -61 30 grass_block");
	}

	/** As penas douradas que estão no ar e onde cada uma está. */
	private static Map<Particle, Vec3> penas(Palco palco) {
		return palco.noCliente(mc -> {
			final Map<Particle, Vec3> m = new IdentityHashMap<>();
			((ParticleEngineAcesso) mc.particleEngine).galetocraft$noAr().values().forEach(g -> g.getAll().forEach(p -> {
				if (p instanceof PenaDouradaParticle)
					m.put(p, p.getBoundingBox().getCenter());
			}));
			return m;
		});
	}

	/** O volume com que este som sairia agora, com as escolhas do jogador. */
	private static float volume(Minecraft mc, SoundInstance som) {
		som.resolve(mc.getSoundManager());
		return ((SoundEngineAcesso) ((SoundManagerAcesso) mc.getSoundManager()).galetocraft$motor()).galetocraft$volume(som);
	}

	/** Chama o encontro até ele achar lugar. */
	private static GaloEntity encontro(Palco palco, String especie) {
		for (int i = 0; i < 20; i++) {
			final GaloEntity g = palco.noServidor(p -> AcessoVisitas.encontro(p, especie));
			if (g != null)
				return g;
			palco.esperar(1);
		}
		throw new AssertionError("sem lugar para " + especie);
	}

	private static void cantos(Palco palco) {
		// cada um de um lado do jogador: na frente, à esquerda, atrás e à direita
		final Map<String, Integer> lados = Map.of("sirenoco", 0, "renacoco", -65, "frankoco", 180, "wukoco", 65);
		for (String especie : List.of("sirenoco", "renacoco", "frankoco", "wukoco")) {
			palco.comando("time set " + (especie.equals("sirenoco") ? "midnight" : "noon"));
			final GaloEntity g = encontro(palco, especie);
			// o jogador vira para que ele fique no lado combinado (o galeto já cantou: só a vista muda)
			final double para = Math.toDegrees(Math.atan2(g.getZ() - 0.5, g.getX() - 0.5)) - 90;
			palco.comando("tp @p 0.5 -60 0.5 " + (para - lados.get(especie)) + " 2");
			palco.esperar(3);
			final List<SoundInstance> notas = palco.noCliente(mc -> Cantoria.ultima());
			palco.conferirIgual(CantoRaro.melodia(especie).stream().map(n -> CantoRaro.som(especie, n)).toList(), notas.stream().map(SoundInstance::getIdentifier).toList(), especie + " toca a melodia dele");
			final Vec3 onde = palco.noServidor(p -> g.position());
			palco.conferir(notas.stream().allMatch(s -> new Vec3(s.getX(), s.getY(), s.getZ()).distanceTo(onde) < 4 && !s.isRelative()), especie + " canta do lugar onde está");
			palco.conferir(palco.noCliente(mc -> notas.stream().allMatch(s -> volume(mc, s) > 0.02 && volume(mc, s) <= 1)), especie + ": toda nota sai, nenhuma estoura");
			int maisDeUma = 0, erradas = 0, medidas = 0;
			for (int t = 0; t < 10; t++) {
				final Map<Particle, Vec3> antes = penas(palco);
				palco.esperar(4);
				final Map<Particle, Vec3> depois = penas(palco);
				maisDeUma = Math.max(maisDeUma, depois.size());
				for (Map.Entry<Particle, Vec3> e : antes.entrySet())
					if (depois.containsKey(e.getKey())) {
						final Vec3 andou = depois.get(e.getKey()).subtract(e.getValue()), rumo = onde.add(0, 0.8, 0).subtract(e.getValue());
						if (rumo.length() < 3)
							continue; // já chegou: passa ao lado dele e some
						medidas++;
						if (andou.normalize().dot(rumo.normalize()) < 0.85)
							erradas++;
					}
				if (t == 4 || t == 8)
					palco.foto(especie + "_" + t);
			}
			palco.log(especie + " a " + (int) onde.distanceTo(new Vec3(0.5, -60, 0.5)) + " blocos: até " + maisDeUma + " penas no ar, " + erradas + " de " + medidas + " fora do rumo");
			palco.conferir(maisDeUma >= 4 && maisDeUma <= 9, especie + ": poucas penas por vez");
			palco.conferir(medidas > 20 && erradas <= medidas / 20, especie + ": as penas voam para ele");
			palco.esperar(105);
			palco.conferirIgual(0, penas(palco).size(), especie + ": depois de 5 segundos (e do voo das últimas) não há mais pena");
			Relogio.semGaletos(palco);
		}
	}

	private static void umaVezSo(Palco palco) {
		palco.comando("time set noon");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		final GaloEntity g = encontro(palco, "sirenoco"); // os de um só no mundo (Quetzalcocó e Wukocó) seguram os próximos até com etiqueta
		final UUID id = g.getUUID();
		// etiqueta de nome: sem ela ele some com o jogador tão longe
		palco.conferir(palco.noServidor(AcessoVisitas::temEncontro), "enquanto ele está por ali, não vem outro raro");
		palco.fazerNoServidor(p -> g.setPersistenceRequired());
		palco.conferir(!palco.noServidor(AcessoVisitas::temEncontro), "com etiqueta de nome ele já é da casa: não segura os próximos");
		palco.esperar(3);
		final List<SoundInstance> primeira = palco.noCliente(mc -> Cantoria.ultima());
		palco.comando("tp @p 600.5 -60 600.5 0 0");
		palco.esperar(120);
		palco.conferir(palco.noServidor(p -> ((net.minecraft.server.level.ServerLevel) p.level()).getEntity(id) == null), "longe, o pedaço do mundo dele fecha");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.conferir(palco.esperarComFolga(() -> palco.noServidor(p -> ((net.minecraft.server.level.ServerLevel) p.level()).getEntity(id) != null)), "de volta, ele ainda está lá");
		palco.acordar(48); // é até onde os encontros procuram lugar
		palco.esperar(40);
		palco.conferir(palco.noCliente(mc -> Cantoria.ultima()) == primeira && penas(palco).isEmpty(), "e não canta de novo");
		Relogio.semGaletos(palco);
	}

	private static void desligado(Palco palco) {
		final List<SoundInstance> antes = palco.noCliente(mc -> {
			Opcoes.cantoRaro(false);
			return Cantoria.ultima();
		});
		encontro(palco, "renacoco");
		palco.esperar(20);
		palco.conferir(palco.noCliente(mc -> Cantoria.ultima()) == antes && penas(palco).isEmpty(), "com o canto raro desligado, nem som nem penas");
		palco.fazerNoCliente(mc -> Opcoes.cantoRaro(true));
		Relogio.semGaletos(palco);
	}

	private static void longe(Palco palco) {
		// o jogador voltou de longe há pouco: num pedaço que ainda dorme, quem nasce não é visto por ninguém
		palco.conferir(palco.esperarComFolga(() -> palco.noServidor(p -> ((net.minecraft.server.level.ServerLevel) p.level()).isPositionEntityTicking(new net.minecraft.core.BlockPos(70, -60, 0)))),
				"o lugar a 70 blocos acorda");
		palco.comando("summon galetocraft:frankoco 70 -60 0 {NoAI:1b}");
		palco.esperar(5);
		final List<SoundInstance> antes = palco.noCliente(mc -> Cantoria.ultima());
		palco.conferir(antes.isEmpty() || !antes.get(0).getIdentifier().getPath().contains("frankoco"), "ovo gerador e comando não fazem ninguém cantar");
		palco.fazerNoServidor(p -> CantoRaro.avisar(Palco.galetos(p).get(0)));
		palco.esperar(3);
		final List<SoundInstance> a70 = palco.noCliente(mc -> Cantoria.ultima());
		palco.conferir(a70 != antes, "a 70 blocos ainda se ouve");
		palco.log("volumes a 70 blocos: " + palco.noCliente(mc -> a70.stream().map(s -> String.format(java.util.Locale.ROOT, "%.2f", volume(mc, s))).toList()));
		palco.fazerNoServidor(p -> {
			Palco.galetos(p).get(0).snapTo(82, -60, 0);
			CantoRaro.avisar(Palco.galetos(p).get(0));
		});
		palco.esperar(3);
		palco.conferir(palco.noCliente(mc -> Cantoria.ultima()) == a70, "a mais de 80 blocos, não");
		palco.fazerNoServidor(p -> {
			for (GaloEntity g : Palco.galetos(p))
				g.discard();
			final var taturico = br.galetocraft.registro.ModEntidades.GALOS.stream().filter(t -> t.getDescriptionId().endsWith("taturico")).findFirst().orElseThrow()
					.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			taturico.snapTo(5, -60, 5);
			palco.conferir(!CantoRaro.avisar(taturico), "quem não é raro não tem melodia");
		});
		palco.esperar(150);
	}

	private static void volumes(Palco palco) {
		final String conta = palco.noCliente(mc -> {
			final StringBuilder sb = new StringBuilder();
			final Vec3 eu = mc.player.position();
			for (int nivel = 0; nivel <= 3; nivel++) {
				Opcoes.vozes(nivel);
				final var voz = new SimpleSoundInstance(ModSons.VOZ, SoundSource.NEUTRAL, 1, 1, SoundInstance.createUnseededRandom(), 0, 0, 0);
				final var canto = new SimpleSoundInstance(ModSons.VOZ, SoundSource.NEUTRAL, AcessoGaleto.AO_LONGE, 1, SoundInstance.createUnseededRandom(), 0, 0, 0);
				Cantoria.tocar(mc, "sirenoco", eu.add(10, 0, 0));
				final float perto = volume(mc, Cantoria.ultima().get(1));
				Cantoria.tocar(mc, "sirenoco", eu.add(80, 0, 0));
				final float longe = volume(mc, Cantoria.ultima().get(1));
				sb.append(String.format(java.util.Locale.ROOT, "%s%.2f %.2f %.2f %.2f", nivel == 0 ? "" : " | ", volume(mc, voz), volume(mc, canto), perto, longe));
			}
			return sb.toString();
		});
		palco.log("volume da voz, do canto de visita, do raro a 10 e a 80 blocos (mudo | baixo | médio | alto): " + conta);
		final String[] niveis = conta.split(" \\| ");
		palco.conferirIgual("0.00 0.00 0.00 0.00", niveis[0], "mudo cala tudo, também em som que aponta para outro som");
		final double[][] v = new double[4][];
		for (int i = 0; i < 4; i++)
			v[i] = java.util.Arrays.stream(niveis[i].split(" ")).mapToDouble(Double::parseDouble).toArray();
		boolean sobe = true;
		for (int i = 1; i < 4; i++)
			for (int j = 0; j < 4; j++)
				sobe &= v[i][j] > v[i - 1][j];
		palco.conferir(sobe, "cada nível é mais alto que o anterior, na voz, no canto e no raro");
		palco.conferir(v[1][2] > v[1][0], "no baixo, o canto raro ainda sobressai");
		palco.conferir(v[3][3] >= 0.2 && v[3][3] < v[3][2], "a 80 blocos o raro ainda se ouve, mais baixo");
		palco.fazerNoCliente(mc -> Opcoes.vozes(1));
	}

	private static void amostra(Palco palco) {
		palco.bando("frankoco:20");
		palco.esperar(5);
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaSons(null)));
		palco.esperar(5);
		palco.foto("tela_sons");
		// clica nos quatro níveis das vozes, de verdade
		final List<String> ouviu = new ArrayList<>();
		for (int nivel = 0; nivel < 4; nivel++) {
			final int n = nivel;
			ouviu.add(palco.noCliente(mc -> {
				final TelaSons t = (TelaSons) mc.screen;
				final double[] onde = t.centro(0, n);
				t.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(onde[0], onde[1], new net.minecraft.client.input.MouseButtonInfo(0, 0)), false);
				return Opcoes.vozes() + ":" + (t.amostra() == null ? "nada" : t.amostra().getIdentifier().getPath() + " " + String.format(java.util.Locale.ROOT, "%.2f", volume(mc, t.amostra())) + " tom " + t.amostra().getPitch());
			}));
			palco.esperar(3);
		}
		palco.log("amostras das vozes: " + ouviu);
		palco.conferir(ouviu.get(0).startsWith("0:" + Vozes.nome("frankoco", Vozes.Som.CANTO) + " 0.00") && ouviu.get(3).startsWith("3:" + Vozes.nome("frankoco", Vozes.Som.CANTO) + " 1.00") && ouviu.get(1).startsWith("1:"), "mexer no volume das vozes toca uma amostra no volume novo");
		palco.conferir(ouviu.get(3).endsWith("tom " + Vozes.tom("frankoco", Vozes.Som.CANTO)), "na voz do primeiro do Bando");
		palco.fazerNoCliente(mc -> {
			Opcoes.musica(0); // para o clique ter o que mudar
			final TelaSons t = (TelaSons) mc.screen;
			final double[] onde = t.centro(1, 2);
			t.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(onde[0], onde[1], new net.minecraft.client.input.MouseButtonInfo(0, 0)), false);
		});
		palco.conferirIgual(2, palco.noCliente(mc -> Opcoes.musica()), "a bandinha também muda de volume (e não quebra sem som de bandinha)");
		palco.fazerNoCliente(mc -> {
			Opcoes.vozes(1);
			mc.setScreen(null);
		});
	}

	/** O que as outras partes usam: soltar e mandar a pena pelo servidor, e apontar um lugar pelo cliente. */
	private static void penaDeTodos(Palco palco) {
		palco.comando("tp @p 0.5 -60 0.5 180 10");
		palco.esperar(5);
		palco.fazerNoServidor(p -> PenaDourada.soltar((net.minecraft.server.level.ServerLevel) p.level(), new Vec3(0.5, -57.8, -3), 12));
		palco.esperar(14);
		palco.foto("pena_solta");
		palco.conferirIgual(12, penas(palco).size(), "soltar põe as penas no ar");
		palco.esperar(75);
		palco.conferirIgual(0, penas(palco).size(), "e elas somem");
		palco.fazerNoServidor(p -> PenaDourada.voar((net.minecraft.server.level.ServerLevel) p.level(), new Vec3(-2, -58.5, -4), new Vec3(0.3, 0, 0)));
		palco.esperar(2);
		final Map<Particle, Vec3> antes = penas(palco);
		palco.esperar(5);
		final Map<Particle, Vec3> depois = penas(palco);
		palco.conferir(antes.size() == 1 && antes.keySet().stream().allMatch(p -> depois.containsKey(p) && depois.get(p).x - antes.get(p).x > 1.2), "voar manda uma pena no rumo pedido");
		palco.esperar(40);
		palco.fazerNoCliente(mc -> PenasDouradas.apontar(new Vec3(30, -58, -30)));
		palco.esperar(30);
		palco.conferir(penas(palco).size() >= 4, "apontar um lugar pelo cliente");
		palco.foto("apontar");
		palco.esperar(120);
	}

	/** Toca os quatro cantos no ritmo de verdade, para o OpenAL gravar: à esquerda de perto, à direita de longe. */
	private static void gravar(Palco palco) {
		palco.contexto.getInput().resizeWindow(320, 240);
		palco.fazerNoCliente(mc -> {
			mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(1.0);
			mc.options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(0.0);
			mc.options.getSoundSourceOptionInstance(SoundSource.AMBIENT).set(0.0);
			Opcoes.vozes(1);
			palco.log("placa de som: " + ((SoundEngineAcesso) ((SoundManagerAcesso) mc.getSoundManager()).galetocraft$motor()).galetocraft$ligado());
		});
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		noRitmo(palco, 60);
		final long inicio = System.nanoTime();
		// olhando para o sul: a esquerda é o leste (x maior)
		for (String especie : List.of("renacoco", "frankoco", "sirenoco", "wukoco"))
			for (int x : new int[] { 12, -75 }) {
				palco.log(String.format(java.util.Locale.ROOT, "SOM %.2f %s %d", (System.nanoTime() - inicio) / 1e9, especie, x));
				palco.fazerNoCliente(mc -> Cantoria.tocar(mc, especie, new Vec3(0.5 + x, -59, 0.5)));
				noRitmo(palco, especie.equals("frankoco") ? 190 : 120);
			}
		// a voz de três galetos bem diferentes, no baixo e no alto, para comparar com o canto raro
		for (int nivel : new int[] { 1, 3 }) {
			palco.fazerNoCliente(mc -> Opcoes.vozes(nivel));
			for (String especie : List.of("cocorak", "salambrasa", "morcegalo")) {
				palco.log(String.format(java.util.Locale.ROOT, "SOM %.2f voz_%s_%d 0", (System.nanoTime() - inicio) / 1e9, especie, nivel));
				palco.fazerNoCliente(mc -> mc.getSoundManager().play(new SimpleSoundInstance(Vozes.som(especie, Vozes.Som.CANTO), SoundSource.NEUTRAL, AcessoGaleto.AO_LONGE,
						Vozes.tom(especie, Vozes.Som.CANTO), SoundInstance.createUnseededRandom(), 0.5, -59, 4.5)));
				noRitmo(palco, 40);
			}
		}
		palco.log(String.format(java.util.Locale.ROOT, "SOM %.2f fim 0", (System.nanoTime() - inicio) / 1e9));
		palco.fazerNoCliente(mc -> Opcoes.vozes(1));
	}

	/** Deixa passar os ticks a 20 por segundo, como no jogo. */
	private static void noRitmo(Palco palco, int ticks) {
		long proximo = System.nanoTime();
		for (int i = 0; i < ticks; i++) {
			proximo += 50_000_000L;
			palco.esperar(1);
			final long falta = (proximo - System.nanoTime()) / 1_000_000;
			if (falta > 0)
				try {
					Thread.sleep(falta);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
				}
		}
	}
}
