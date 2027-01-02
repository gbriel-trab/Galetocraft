package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.spawn.AcessoFila;
import br.galetocraft.spawn.AcessoVisitas;
import br.galetocraft.spawn.FilaDeCantos;
import br.galetocraft.spawn.Visitas;
import br.galetocraft.teste.Ouvido;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** O canto da manhã em fila: quem canta, em que ordem, com que intervalo e quem não ouve nada. */
public final class FilaDeCantosCena implements CenaNoJogo {
	/** Só algumas partes (nomes separados por vírgula). */
	private static final String SO = System.getenv().getOrDefault("GALETO_PARTE", "");
	private static final BlockPos POLEIRO = new BlockPos(0, -60, 8);

	/** Um canto da fila: quem cantou, a que distância do jogador e quando. */
	private record Canto(String especie, double longe, long quando, float volume, Vec3 onde) {
		@Override
		public String toString() {
			return String.format(Locale.ROOT, "%s a %.0f (+%d, vol %.2f)", especie, longe, quando, volume);
		}
	}

	private Palco palco;

	private static boolean parte(String nome) {
		return SO.isEmpty() || List.of(SO.split(",")).contains(nome);
	}

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.bando("taturico:12", "axococo:9", "pirococo:20");
		palco.comando("forceload add -64 -64 64 64");
		palco.carregar(-64, -64, 64, 64);
		palco.esperar(20);
		if (parte("ninguem"))
			ninguem();
		if (parte("ordem"))
			ordem();
		if (parte("muitos"))
			muitos();
		if (parte("amigos"))
			amigos();
		if (parte("calado"))
			calado();
		if (parte("visitas"))
			visitas();
		if (parte("dormir"))
			dormir();
		Relogio.comandos(palco, "gamerule advance_time false", "gamerule spawn_mobs false", "time set noon", "forceload remove all", "setblock 0 -60 8 air");
	}

	// ---------------------------------------------------------------- atalhos

	/** Põe um galeto do mato parado neste lugar. */
	private void por(String especie, double x, double z) {
		palco.comando(String.format(Locale.ROOT, "summon galetocraft:%s %.1f -60 %.1f {NoAI:1b,PersistenceRequired:1b}", especie, x, z));
	}

	/** De madrugada, sem ninguém ouvindo nada ainda. */
	private void madrugada() {
		Relogio.comandos(palco, "gamerule advance_time false", "time set 23440");
		palco.esperar(30);
	}

	/** O sol nasce e a fila corre inteira. Devolve quem cantou nela, na ordem, com o tempo contado do primeiro canto. */
	private List<Canto> amanhece(int ticks) {
		Ouvido.SONS.clear();
		palco.comando("gamerule advance_time true");
		final List<Canto> l = ouvir(ticks);
		palco.comando("gamerule advance_time false");
		return l;
	}

	private List<Canto> ouvir(int ticks) {
		palco.esperar(ticks);
		return cantos();
	}

	/** Os cantos da fila que chegaram ao jogador: no tom certinho da espécie (o canto à toa varia um pouco). */
	private List<Canto> cantos() {
		final Vec3 eu = palco.noServidor(ServerPlayer::position);
		final List<Canto> l = new ArrayList<>();
		long primeiro = -1;
		for (Ouvido.Som s : Ouvido.SONS) {
			final String quem = s.cantor();
			if (quem == null)
				continue;
			primeiro = primeiro < 0 ? s.quando() : primeiro;
			l.add(new Canto(quem, s.onde().distanceTo(eu), s.quando() - primeiro, s.volume(), s.onde()));
		}
		return l;
	}

	/** Todo canto que o jogador ouviu do primeiro da fila em diante, também os à toa (que saem um pouco fora do tom). */
	private static long vozes() {
		final long comeca = Ouvido.SONS.stream().filter(s -> "frankoco".equals(s.cantor())).findFirst().map(Ouvido.Som::quando).orElse(0L);
		return Ouvido.SONS.stream().filter(s -> s.canta() && s.quando() >= comeca - 40).count();
	}

	private static List<String> quem(List<Canto> l) {
		return l.stream().map(Canto::especie).toList();
	}

	private static long menorIntervalo(List<Canto> l) {
		long m = Long.MAX_VALUE;
		for (int i = 1; i < l.size(); i++)
			m = Math.min(m, l.get(i).quando() - l.get(i - 1).quando());
		return m;
	}

	/** Cada um canta mais perto que o anterior, com a folga de quem anda enquanto espera. */
	private static boolean chegando(List<Canto> l, double folga) {
		for (int i = 1; i < l.size(); i++)
			if (l.get(i).longe() > l.get(i - 1).longe() + folga)
				return false;
		return true;
	}

	private void poleiro(int... quais) {
		palco.comando("tp @p 0.5 -60 4.5 0 0");
		palco.esperar(3);
		palco.conferir(palco.noServidor(p -> {
			p.setAttached(Plumas.TIPO, Plumas.MESTRES);
			return PoleiroCena.por(p, POLEIRO);
		}), "poleiro no terreiro");
		palco.fazerNoServidor(p -> {
			for (int i : quais) {
				final UUID id = br.galetocraft.captura.EquipeTreinador.de(p).todos().get(i).id();
				Moradores.atender(p, new Moradores.Morar(POLEIRO, id, true));
			}
		});
	}

	private static PoleiroMemoria casa(ServerPlayer p) {
		return (PoleiroMemoria) p.level().getBlockEntity(POLEIRO);
	}

	private static List<GaloEntity> moradores(ServerPlayer p) {
		return casa(p) == null ? List.of() : Moradores.testeCorpos(casa(p));
	}

	private boolean osTresDormem() {
		return palco.noServidor(p -> moradores(p).size() == 3 && moradores(p).stream().allMatch(GaloEntity::isDormindo));
	}

	private String cena() {
		return palco.noServidor(p -> Moradores.testeCena(casa(p)));
	}

	// ---------------------------------------------------------------- as partes

	private void ninguem() {
		palco.semNinguem();
		madrugada();
		palco.conferirIgual(List.of(), amanhece(200), "sem ninguém por ali, silêncio");
		// um só canta sozinho, e uma vez só
		por("frankoco", 30, 0);
		madrugada();
		palco.conferirIgual(List.of("frankoco"), quem(amanhece(160)), "com um só, ele canta sozinho");
		Ouvido.SONS.clear();
		palco.comando("time set day");
		palco.conferirIgual(List.of(), ouvir(200), "o relógio mudou, mas já era dia: ninguém repete");
		palco.comando("time set 14000");
		palco.esperar(30);
		palco.comando("time set day");
		palco.conferirIgual(List.of("frankoco"), quem(ouvir(260)), "/time set day com o relógio parado: uma fila, e ela não se repete");
	}

	private void ordem() {
		palco.semNinguem();
		poleiro(0, 1, 2);
		palco.comando("time set 14000");
		palco.conferir(palco.esperarAte(500, this::osTresDormem), "os três dormem: " + cena());
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		// de propósito fora de ordem, um de cada lado
		por("vagalo", 0.5, -18);
		por("frankoco", -55, 0.5);
		por("cocorrego", 28, -5);
		por("morcegalo", 10, -42);
		por("quetzalcoco", 0.5, 75); // longe demais: não se ouve
		palco.comando("time set 23270");
		palco.esperar(10);
		Ouvido.SONS.clear();
		palco.comando("gamerule advance_time true");
		palco.conferir(palco.esperarAte(400, () -> !cantos().isEmpty()), "o sol nasce e alguém canta");
		final String topo = palco.noServidor(p -> moradores(p).stream().filter(g -> g.getY() > -58.3).map(GaloEntity::especie).findFirst().orElse("ninguém"));
		palco.conferir(!topo.equals("ninguém") && palco.noServidor(p -> moradores(p).stream().filter(g -> g.getY() < -59.5).count()) >= 1,
				"os de baixo já desceram, o do alto espera a vez: " + cena());
		// a foto: o do alto, na hora em que canta
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.esperarAte(260, () -> cantos().size() >= 7);
		palco.esperar(12);
		palco.comando("tp @p 0.5 -60 4.0 0 -18");
		palco.esperar(3);
		palco.foto("o_do_alto_canta");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.esperar(60);
		final List<Canto> l = cantos();
		palco.log("a fila: " + l);
		palco.conferirIgual(List.of("frankoco", "morcegalo", "cocorrego", "vagalo"), quem(l).subList(0, Math.min(4, l.size())), "do mais longe ao mais perto");
		palco.conferirIgual(7, l.size(), "quatro do mato e os três do poleiro, cada um uma vez");
		palco.conferirIgual(topo, l.getLast().especie(), "quem fecha é o do alto do poleiro");
		palco.conferir(menorIntervalo(l) >= 20, "um de cada vez: " + menorIntervalo(l) + " ticks entre dois cantos");
		palco.conferir(l.getLast().quando() <= 220, "uns dez segundos ao todo: " + l.getLast().quando());
		palco.conferirIgual((long) l.size(), vozes(), "enquanto isso ninguém canta à toa");
		palco.conferir(l.getFirst().volume() > 3 && l.stream().allMatch(c -> Math.abs(ouve(c) - AcessoFila.altura(c.longe())) < 0.03), "longe mais baixo, mas dá para ouvir");
		palco.conferir(palco.esperarAte(120, () -> cena().startsWith("SOLTOS")), "e o do alto desce: " + cena());
	}

	/** A altura com que o jogo toca este canto, antes do volume das vozes. */
	private static double ouve(Canto c) {
		return Math.min(c.volume(), 1) * (1 - c.longe() / (16 * Math.max(c.volume(), 1)));
	}

	private void muitos() {
		palco.semNinguem();
		palco.comando("setblock 0 -60 8 air");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		// um monte de um lado só e três nos outros
		for (int i = 0; i < 15; i++)
			por("taturico", 20 + i % 5 * 2, 20 + i / 5 * 2);
		por("frankoco", -40, 0);
		por("vagalo", 0, -40);
		por("pirococo", -25, 25);
		madrugada();
		final List<Canto> l = amanhece(330);
		palco.log("com dezoito: " + l);
		palco.conferirIgual(AcessoFila.CANTORES, l.size(), "com dezoito galetos, cantam oito");
		palco.conferir(quem(l).containsAll(List.of("frankoco", "vagalo", "pirococo")), "os mais espalhados: todo lado que tem galeto canta");
		palco.conferirIgual(8, new HashSet<>(l.stream().map(Canto::onde).toList()).size(), "ninguém canta duas vezes");
		palco.conferir(chegando(l, 0.1) && menorIntervalo(l) >= 20 && l.getLast().quando() <= 220, "em ordem, um de cada vez, em " + l.getLast().quando() + " ticks");
	}

	private void amigos() {
		palco.semNinguem();
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		por("frankoco", -40, 0);
		por("vagalo", 0, -30);
		por("pirococo", 25, 0);
		palco.fazerNoServidor(p -> Compadre.entrar(p, "Ze", 12.5, 3.5));
		madrugada();
		final List<Canto> l = amanhece(300);
		palco.log("com um amigo do lado: " + l);
		palco.conferirIgual(3, l.size(), "dois amigos juntos ouvem a mesma fila, sem dobrar");
		palco.fazerNoServidor(p -> Compadre.sair(p, "Ze"));
	}

	private void calado() {
		palco.semNinguem();
		por("frankoco", -40, 0);
		por("pirococo", 25, 0);
		// um morro em cima do jogador
		palco.comando("fill -20 -60 -20 20 -44 20 stone");
		palco.comando("fill -3 -60 -3 3 -58 3 air");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.esperar(20);
		palco.conferir(palco.noServidor(AcessoVisitas::noSubsolo), "o jogador está debaixo da terra");
		madrugada();
		palco.conferirIgual(List.of(), amanhece(260), "debaixo da terra não se ouve a fila");
		palco.comando("fill -20 -60 -20 20 -44 20 air");
		palco.esperar(10);
		// numa Rinha
		palco.comando("time set 14000");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "vagalo:3"), "Rinha de madrugada");
		palco.comando("time set 23440");
		palco.esperar(30);
		amanhece(260);
		palco.conferirIgual(0L, cantos().stream().filter(c -> c.onde().x < -35 || c.onde().x > 20).count(), "no meio da Rinha também não");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, br.galetocraft.rinha.EventosRinha.Fim.VITORIA));
		palco.esperarAte(500, () -> palco.noServidor(p -> !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p)));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private void visitas() {
		palco.semNinguem();
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.esperar(10);
		por("frankoco", -50, 0);
		por("cocorrego", 0, 40);
		madrugada();
		Ouvido.SONS.clear();
		palco.comando("gamerule advance_time true");
		// só depois da virada: antes dela, os cantores da noite que acabou de passar ainda viriam
		palco.esperarAte(90, () -> palco.noServidor(p -> FilaDeCantos.temFila(p)));
		palco.comando("gamerule spawn_mobs true");
		palco.esperarAte(200, () -> cantos().size() >= 3);
		palco.fazerNoServidor(p -> Palco.galetos(p).stream().filter(g -> g.getTags().contains(Visitas.MARCA)).findFirst()
				.ifPresent(g -> palco.log("visita: " + g.especie() + " a " + (int) g.distanceTo(p) + " esperando a vez")));
		palco.esperar(260);
		palco.comando("gamerule spawn_mobs false");
		palco.log("com as visitas: " + cantos());
		// acabada a fila, o dia segue e alguém pode cantar por conta própria: o canto da fila se conhece pela altura, que sai da distância
		final List<Canto> l = cantos().stream().filter(c -> Math.abs(ouve(c) - AcessoFila.altura(c.longe())) < 0.03).toList();
		palco.conferirIgual(5, l.size(), "os dois que já estavam e as três visitas, cada um uma vez");
		palco.conferirIgual(List.of("frankoco", "cocorrego"), quem(l).subList(0, 2), "quem está mais longe canta antes das visitas");
		palco.conferir(chegando(l, 6) && menorIntervalo(l) >= 20 && l.getLast().quando() <= 220, "tudo uma cena só, em " + l.getLast().quando() + " ticks");
		// depois das três que cantam, o dia segue e outras podem chegar caladas: vale que as três continuem ali
		final List<String> ficaram = palco.noServidor(p -> Palco.galetos(p).stream().filter(g -> g.getTags().contains(Visitas.MARCA)).map(g -> g.especie()).toList());
		palco.conferir(ficaram.containsAll(quem(l).subList(2, 5)), "nenhuma das que cantaram se perdeu: cantaram " + quem(l).subList(2, 5) + ", estão " + ficaram);
	}

	private void dormir() {
		palco.semNinguem();
		poleiro(0, 1, 2);
		Relogio.comandos(palco, "time set 14000", "setblock 3 -60 1 red_bed[part=foot,facing=south]", "setblock 3 -60 2 red_bed[part=head,facing=south]");
		palco.conferir(palco.esperarAte(500, this::osTresDormem), "os três dormem: " + cena());
		por("frankoco", -40, 0);
		palco.comando("give @p galetocraft:pena_captura"); // sem Pena, um galeto viria trazê-la, cantando, ao pé da cama
		palco.comando("tp @p 2.5 -60 0.5 0 0");
		palco.esperar(5);
		Ouvido.SONS.clear();
		palco.comando("gamerule advance_time true");
		palco.conferirIgual("sim", palco.noServidor(p -> p.startSleepInBed(new BlockPos(3, -60, 2)).left().map(String::valueOf).orElse("sim")), "o jogador deita na cama");
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> !p.isSleeping() && p.level().getDayTime() % 24000 < 1000)), "acorda de manhã");
		palco.esperar(330);
		final List<Canto> l = cantos();
		palco.log("dormiu e acordou: " + l);
		palco.conferirIgual(4, l.size(), "quem dorme acorda com a fila");
		palco.conferirIgual("frankoco", l.getFirst().especie(), "o de longe primeiro");
		palco.conferir(l.getLast().onde().y > -58.3, "e o do alto do poleiro por último");
		palco.comando("gamerule advance_time false");
		palco.comando("fill 3 -60 1 3 -60 2 air");
	}
}
