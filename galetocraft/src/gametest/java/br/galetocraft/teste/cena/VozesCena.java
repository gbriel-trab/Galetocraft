package br.galetocraft.teste.cena;

import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.StreamSupport;

import br.galetocraft.client.Opcoes;
import br.galetocraft.client.tela.TelaSons;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.galo.Individuo;
import br.galetocraft.teste.Ouvido;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * A voz de cada galeto (entidade/Vozes): o Minecraft abre todos os arquivos (seis por espécie), nada muda enquanto a voz não foi aprovada, e com ela
 * aprovada cada momento toca o som dele. A máquina de teste não tem placa de som: confere-se o que o servidor mandou tocar.
 * <p>
 * {@code GALETO_VOZES=arquivos,antes,cada,toa,rinha,tela} escolhe as partes.
 */
public final class VozesCena implements CenaNoJogo {
	private static final List<String> SO = List.of(System.getenv().getOrDefault("GALETO_VOZES", "").split(","));
	/** As que já têm voz própria e as que ainda cantam com o cacarejo de sempre (vozes.json). */
	private static final List<Especie> TODAS = comVoz(true), SEM_VOZ = comVoz(false);

	private static List<Especie> comVoz(boolean tem) {
		return StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false).filter(e -> Vozes.nova(e.id()) == tem).toList();
	}

	@Override
	public void rodar(Palco palco) {
		try {
			parte("arquivos", () -> arquivos(palco));
			parte("antes", () -> antes(palco));
			palco.fazerNoServidor(p -> Vozes.testeValem(todas()));
			parte("cada", () -> cada(palco));
			parte("toa", () -> aToa(palco));
			parte("rinha", () -> rinha(palco));
			parte("tela", () -> tela(palco));
		} finally {
			palco.fazerNoServidor(p -> Vozes.testeValem(null));
		}
	}

	private static void parte(String nome, Runnable acao) {
		if (SO.contains("") || SO.contains(nome))
			acao.run();
	}

	private static Set<String> todas() {
		final Set<String> s = new LinkedHashSet<>();
		TODAS.forEach(e -> s.add(e.id()));
		return s;
	}

	// ---------------------------------------------------------------- os arquivos

	/** O próprio leitor de som do jogo abre cada um: mono, 44.100 por segundo, sem estalo nas pontas e sem estourar. */
	private static void arquivos(Palco palco) {
		final List<String> erros = palco.noCliente(mc -> {
			final List<String> l = new ArrayList<>();
			int abertos = 0;
			for (Especie e : TODAS)
				for (Vozes.Som som : Vozes.Som.values()) {
					final String nome = "voz." + e.id() + "." + som.id();
					final WeighedSoundEvents evento = mc.getSoundManager().getSoundEvent(Identifier.parse("galetocraft:" + nome));
					if (evento == null || evento.getSubtitle() == null) {
						l.add(nome + " não existe ou não tem legenda");
						continue;
					}
					final Set<Identifier> achados = new LinkedHashSet<>();
					final RandomSource sorte = RandomSource.create(7);
					for (int i = 0; i < 40; i++) {
						final Sound s = evento.getSound(sorte);
						if (s != SoundManager.EMPTY_SOUND)
							achados.add(s.getPath());
					}
					if (achados.size() != (som == Vozes.Som.CHAMADO ? 2 : 1))
						l.add(nome + ": " + achados);
					for (Identifier a : achados)
						try (var ogg = new JOrbisAudioStream(mc.getResourceManager().open(a))) {
							final ShortBuffer b = ogg.readAll().asShortBuffer();
							final int n = b.remaining();
							int pico = 0, pontas = 0;
							for (int i = 0; i < n; i++) {
								final int v = Math.abs(b.get(i));
								pico = Math.max(pico, v);
								if (i < 44 || i >= n - 44) // o primeiro e o último milésimo de segundo
									pontas = Math.max(pontas, v);
							}
							abertos++;
							if (ogg.getFormat().getChannels() != 1 || ogg.getFormat().getSampleRate() != 44100 || pico < 1500 || pico > 29000 || pontas > 900)
								l.add(a + ": " + ogg.getFormat() + ", pico " + pico + ", pontas " + pontas);
						} catch (java.io.IOException x) {
							l.add(a + ": " + x);
						}
				}
			l.add(0, "" + abertos);
			return l;
		});
		palco.conferirIgual("" + TODAS.size() * 6, erros.removeFirst(), "o jogo abre os seis sons de cada espécie");
		palco.conferir(erros.isEmpty(), "todos certos " + erros);
	}

	// ---------------------------------------------------------------- quem ouve o quê

	private static GaloEntity por(Palco palco, String especie, double x, double z) {
		return palco.noServidor(p -> {
			final GaloEntity g = GaloEntity.porCopia(p.level(), especie, Individuo.novo(DadosGaletocraft.get().especie(especie), p.getRandom(), 20), Papel.PLATEIA,
					new Vec3(x, -60, z), 180);
			g.setNoAi(true);
			return g;
		});
	}

	/** O que se ouviu desde a última vez, sem repetir, na ordem. */
	private static List<String> ouviu() {
		final Set<String> s = new LinkedHashSet<>();
		Ouvido.SONS.stream().map(Ouvido.Som::nome).filter(n -> n.startsWith("voz.")).forEach(s::add);
		return List.copyOf(s);
	}

	/** Sem aprovação, tudo soa como sempre soou: o cacarejo no tom da espécie, e quem cai ou comemora fica calado. */
	private static void antes(Palco palco) {
		palco.limpar();
		palco.semNinguem();
		palco.fazerNoServidor(p -> Vozes.testeValem(Set.of()));
		final GaloEntity g = por(palco, "sirenoco", 2, 4);
		Ouvido.SONS.clear();
		palco.fazerNoServidor(p -> {
			g.cantar();
			Vozes.festejar(g);
			Vozes.cair(g);
		});
		palco.esperar(6);
		palco.conferirIgual(List.of("voz.canto"), ouviu(), "sem aprovação, só o cacarejo de sempre");
		palco.conferir(Ouvido.SONS.stream().filter(s -> s.nome().equals("voz.canto")).allMatch(s -> s.tom() == Vozes.tom("sirenoco")), "no tom da Sirenocó");
		palco.fazerNoServidor(p -> g.discard());
	}

	/** Com aprovação, cada uma canta, comemora e cai na voz dela, no tom em que foi feita. */
	private static void cada(Palco palco) {
		palco.limpar();
		palco.semNinguem();
		final List<String> erros = new ArrayList<>();
		for (Especie e : TODAS) {
			final GaloEntity g = por(palco, e.id(), 2, 5);
			Ouvido.SONS.clear();
			palco.fazerNoServidor(p -> {
				g.cantar();
				Vozes.festejar(g);
				Vozes.cair(g);
			});
			palco.esperar(3);
			final String v = "voz." + e.id();
			// solto, ele também chama à toa de vez em quando: esse não conta
			if (!ouviu().stream().filter(s -> !s.equals(v + ".chamado")).toList().equals(List.of(v + ".canto", v + ".alegria", v + ".queda")) || Ouvido.SONS.stream().anyMatch(s -> s.nome().startsWith(v) && s.tom() != 1))
				erros.add(e.id() + " " + ouviu());
			palco.fazerNoServidor(p -> g.discard());
		}
		palco.conferir(erros.isEmpty(), "todas cantam, comemoram e caem na voz delas " + erros);
		for (Especie e : SEM_VOZ) {
			final GaloEntity g = por(palco, e.id(), 2, 5);
			Ouvido.SONS.clear();
			palco.fazerNoServidor(p -> g.cantar());
			palco.esperar(3);
			palco.conferir(ouviu().equals(List.of("voz.canto")) && Ouvido.SONS.stream().filter(s -> s.nome().equals("voz.canto")).allMatch(s -> s.tom() == Vozes.tom(e.id())),
					e.id() + ", ainda sem voz própria: o cacarejo de sempre no tom dele " + ouviu());
			palco.fazerNoServidor(p -> g.discard());
		}
	}

	/** À toa: umas vezes só chama, outras canta de corpo inteiro, e o som é o do que ele faz. */
	private static void aToa(Palco palco) {
		palco.limpar();
		palco.semNinguem();
		final GaloEntity g = por(palco, "castoroco", 2, 4);
		palco.fazerNoServidor(p -> g.setNoAi(false));
		palco.esperar(10);
		int cantou = 0, chamou = 0;
		final List<String> trocado = new ArrayList<>();
		for (int i = 0; i < 24; i++) {
			Ouvido.SONS.clear();
			palco.fazerNoServidor(p -> {
				g.getNavigation().stop();
				g.calar(400); // só fala quando a prova manda
				g.playAmbientSound();
			});
			palco.esperar(4);
			final List<String> o = ouviu();
			if (o.equals(List.of("voz.castoroco.canto")))
				cantou++;
			else if (o.equals(List.of("voz.castoroco.chamado")))
				chamou++;
			else
				trocado.add(o.toString());
		}
		palco.log("à toa: cantou " + cantou + ", chamou " + chamou + ", outra coisa " + trocado);
		palco.conferir(cantou >= 3 && chamou >= 3 && trocado.isEmpty(), "à toa, ora canta, ora só chama");
		palco.conferir(Ouvido.SONS.stream().filter(s -> s.nome().startsWith("voz.castoroco")).allMatch(s -> s.tom() >= 0.95 && s.tom() <= 1.05), "com a variação de sempre, em volta do tom 1");
		palco.fazerNoServidor(p -> g.discard());
	}

	// ---------------------------------------------------------------- na Rinha e na página de sons

	private static void rinha(Palco palco) {
		palco.limpar();
		palco.semNinguem();
		palco.bando("pirococo:60");
		Ouvido.SONS.clear();
		LutaDeTeste.acelerar(palco, true);
		palco.conferir(LutaDeTeste.contraIndomado(palco, "esporoco:9"), "uma Rinha de Pirococó contra Esporocó");
		LutaDeTeste.ateOFim(palco, true);
		palco.esperarAte(400, () -> ouviu().contains("voz.pirococo.alegria"));
		LutaDeTeste.acelerar(palco, false);
		final List<String> o = ouviu();
		palco.log("na Rinha se ouviu " + o);
		for (String nome : List.of("voz.pirococo.chamado", "voz.esporoco.dor", "voz.esporoco.queda", "voz.pirococo.canto", "voz.pirococo.alegria"))
			palco.conferir(o.contains(nome), "na Rinha se ouve " + nome);
		palco.conferir(o.stream().noneMatch(n -> n.equals("voz.dor") || n.equals("voz.queda")), "e nada do cacarejo antigo");
		palco.esperarAte(300, () -> palco.noServidor(p -> !br.galetocraft.rinha.GerenciadorRinhas.emCena(p)));
		palco.limpar();
		palco.semNinguem();
	}

	/** A amostra da página de sons canta na voz do primeiro do Bando, e o volume das vozes vale para ela. */
	private static void tela(Palco palco) {
		palco.limpar();
		palco.bando("frankoco:20");
		palco.esperar(5);
		final int antes = palco.noCliente(mc -> Opcoes.vozes());
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaSons(null)));
		palco.esperar(5);
		final List<String> l = new ArrayList<>();
		for (int nivel : new int[] { 0, 3 }) {
			l.add(palco.noCliente(mc -> {
				final TelaSons t = (TelaSons) mc.screen;
				final double[] onde = t.centro(0, nivel);
				t.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(onde[0], onde[1], new net.minecraft.client.input.MouseButtonInfo(0, 0)), false);
				t.amostra().resolve(mc.getSoundManager());
				return t.amostra().getIdentifier().getPath() + " tom " + t.amostra().getPitch() + " volume " + Opcoes.volume(t.amostra().getIdentifier());
			}));
			palco.esperar(3);
		}
		palco.log("amostras: " + l);
		palco.conferir(l.get(0).equals("voz.frankoco.canto tom 1.0 volume 0.0"), "no mudo, a voz nova também cala");
		palco.conferir(l.get(1).startsWith("voz.frankoco.canto tom 1.0") && !l.get(1).endsWith("volume 0.0"), "no alto, canta na voz do Frankocó");
		palco.fazerNoCliente(mc -> {
			Opcoes.vozes(antes);
			mc.setScreen(null);
		});
	}
}
