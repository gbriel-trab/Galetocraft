package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.AcessoSaudade;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.spawn.FilaDeCantos;
import br.galetocraft.teste.Ouvido;
import br.galetocraft.teste.Rede;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/** A saudade do dono: quem vem receber depois de um dia, três e uma semana, e o que acontece quando algo interrompe a festa. */
public final class SaudadeCena implements CenaNoJogo {
	private static final String SO = System.getenv().getOrDefault("GALETO_PARTE", "");
	private static final BlockPos POLEIRO = new BlockPos(0, -60, 8);
	private Palco palco;

	private static boolean parte(String nome) {
		return SO.isEmpty() || List.of(SO.split(",")).contains(nome);
	}

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.bando("taturico:12", "pirococo:20", "axococo:9", "vagalo:10", "faiscoco:8", "quartzalo:7", "cocorvolt:15", "frankoco:30", "quetzalcoco:40", "morcegalo:9");
		palco.comando("time set noon");
		palco.comando("tp @p 0.5 -60 4.5 0 0");
		palco.esperar(5);
		// a cena de antes pode ter acabado ao amanhecer: a festa espera a fila de cantos, e aqui ela já tem de ter passado
		palco.conferir(palco.esperarAte(800, () -> palco.noServidor(p -> !FilaDeCantos.temFila(p))), "ninguém mais canta em fila");
		palco.conferir(palco.noServidor(p -> {
			p.setAttached(Plumas.TIPO, Plumas.MESTRES);
			AcessoSaudade.nunca(p);
			return PoleiroCena.por(p, POLEIRO);
		}), "poleiro no terreiro");
		palco.fazerNoServidor(p -> EquipeTreinador.de(p).todos().forEach(g -> Moradores.atender(p, new Moradores.Morar(POLEIRO, g.id(), true))));
		palco.conferir(palco.esperarAte(60, () -> corpos().size() == 10), "os dez no terreiro");
		if (Rede.dedicado()) {
			reentrar();
			return;
		}
		palco.esperar(80);
		palco.conferirIgual(0, palco.noServidor(AcessoSaudade::devidos), "primeira vez (ou mundo antigo): só anota");
		palco.conferirIgual(0, festa().size(), "e ninguém faz festa por isso");
		if (parte("um"))
			umDia();
		if (parte("tres"))
			tresDias();
		if (parte("vara"))
			vara();
		if (parte("semana"))
			semana();
		if (parte("casos"))
			casos();
		if (parte("salvar"))
			salvar();
		palco.fazerNoCliente(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		palco.comando("setblock 0 -60 8 air");
		palco.comando("time set noon");
	}

	// ---------------------------------------------------------------- atalhos

	private static PoleiroMemoria casa(ServerPlayer p) {
		return (PoleiroMemoria) p.level().getBlockEntity(POLEIRO);
	}

	private static List<GaloEntity> corpos(ServerPlayer p) {
		return casa(p) == null ? List.of() : Moradores.testeCorpos(casa(p));
	}

	private List<GaloEntity> corpos() {
		return palco.noServidor(SaudadeCena::corpos);
	}

	private List<GaloEntity> festa() {
		return palco.noServidor(p -> corpos(p).stream().filter(g -> AcessoSaudade.naFesta(casa(p), g)).toList());
	}

	private String cena() {
		return palco.noServidor(p -> Moradores.testeCena(casa(p)));
	}

	/** O dono volta de longe, tantos dias depois, andando de frente para o poleiro. Espera a festa começar. */
	private boolean volta(int deVerdade, int doJogo, String onde) {
		palco.comando("tp @p 0.5 -60 -20 0 10");
		palco.esperar(12);
		palco.fazerNoServidor(p -> AcessoSaudade.longe(p, deVerdade, doJogo));
		palco.esperar(25);
		Ouvido.SONS.clear();
		palco.comando("tp @p " + onde);
		return palco.esperarAte(60, () -> !festa().isEmpty());
	}

	private boolean cantou(int quantos, int limite) {
		return palco.esperarAte(limite, () -> cantos() >= quantos);
	}

	/** Os cantos da festa: o som de alegria, no tom certo da espécie (o canto à toa varia um pouco). */
	private static long cantos() {
		return Ouvido.SONS.stream().filter(s -> s.quem(Vozes.Som.ALEGRIA) != null).count();
	}

	private void fora(String nome) {
		palco.fazerNoCliente(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		palco.esperar(2);
		palco.foto(nome);
		palco.fazerNoCliente(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
	}

	/** Os pares da festa que estão um dentro do outro ou do dono, e quem saiu do terreiro. */
	private static List<String> apertados(ServerPlayer p) {
		final List<GaloEntity> l = corpos(p).stream().filter(g -> AcessoSaudade.naFesta(casa(p), g)).toList();
		final List<String> r = new ArrayList<>();
		for (int i = 0; i < l.size(); i++) {
			final GaloEntity a = l.get(i);
			final double doDono = a.position().subtract(p.position()).horizontalDistance();
			if (doDono < a.getBbWidth() / 2 + 0.6)
				r.add(String.format(Locale.ROOT, "%s em cima do dono (%.2f)", a.especie(), doDono));
			if (Math.hypot(a.getX() - 0.5, a.getZ() - 8.5) > 10.5)
				r.add(a.especie() + " fora do terreiro");
			for (int j = i + 1; j < l.size(); j++) {
				final double d = a.position().subtract(l.get(j).position()).horizontalDistance();
				if (d < (a.getBbWidth() + l.get(j).getBbWidth()) * 0.6)
					r.add(String.format(Locale.ROOT, "%s e %s a %.2f", a.especie(), l.get(j).especie(), d));
			}
		}
		return r;
	}

	/** A festa acaba, todos voltam a passear, e não há outra por esta mesma volta. */
	private void acaba(String qual) {
		palco.conferir(palco.esperarAte(260, () -> festa().isEmpty()), qual + ": a festa acaba sozinha: " + cena());
		palco.conferir(palco.noServidor(p -> corpos(p).stream().noneMatch(g -> g.guiado() || g.isNoGravity())), qual + ": todos voltam a andar por conta própria");
		palco.esperar(60);
		palco.conferirIgual(0, festa().size() + palco.noServidor(AcessoSaudade::devidos), qual + ": uma festa por volta");
	}

	// ---------------------------------------------------------------- as festas

	private void umDia() {
		palco.conferir(volta(1, 0, "0.5 -60 1.5 0 20"), "um dia sem abrir o jogo: a festa começa");
		palco.conferirIgual(1, festa().size(), "vem um");
		final GaloEntity g = festa().getFirst();
		palco.conferir(cantou(1, 200), "corre até o dono e canta");
		final double longe = palco.noServidor(p -> g.position().subtract(p.position()).horizontalDistance() - g.getBbWidth() / 2);
		final double alto = Math.clamp((g.getBbHeight() - 1.4) * 0.7, 0, 1.3); // o alto para um pouco antes, para se ver o rosto
		palco.conferir(longe > 0.7 + alto && longe < 1.7 + alto, "a um passo do dono: " + g.especie() + " a " + longe);
		palco.esperar(14);
		palco.foto("um_dia");
		fora("um_dia_de_fora");
		palco.conferirIgual(1L, cantos(), "um canto só");
		acaba("um dia");
	}

	private void tresDias() {
		palco.conferir(volta(0, 3, "0.5 -60 2.5 0 25"), "três dias do jogo fora: a festa começa");
		palco.conferirIgual(3, festa().size(), "vêm três");
		final List<GaloEntity> tres = festa();
		palco.conferir(cantou(1, 200), "os três chegam: " + cena());
		final double[] andou = new double[3], antes = new double[3];
		double alto = 0;
		List<String> ruins = List.of();
		for (int t = 0; t < 84; t++) {
			final double[] g = palco.noServidor(p -> tres.stream().mapToDouble(c -> Math.atan2(c.getZ() - p.getZ(), c.getX() - p.getX())).toArray());
			for (int i = 0; i < 3; i++) {
				if (t > 0)
					andou[i] += Math.abs(Math.toDegrees(Math.IEEEremainder(g[i] - antes[i], Math.PI * 2)));
				antes[i] = g[i];
			}
			alto = Math.max(alto, palco.noServidor(p -> tres.stream().mapToDouble(c -> c.getY() + 60).max().orElse(0)));
			if (ruins.isEmpty())
				ruins = palco.noServidor(SaudadeCena::apertados);
			if (t == 30)
				palco.foto("tres_dias");
			if (t == 46)
				fora("tres_dias_de_fora");
			palco.esperar(1);
		}
		palco.log("deram na roda, em graus: " + java.util.Arrays.toString(andou));
		palco.conferir(java.util.Arrays.stream(andou).allMatch(a -> a > 110) && alto > 0.3, "pulam em volta do dono");
		palco.conferirIgual(List.of(), ruins, "sem entrar um no outro nem no dono");
		palco.conferirIgual(3L, cantos(), "cada um canta uma vez");
		acaba("três dias");
	}

	/** Os dez encostados no poleiro, debaixo e em cima das varas: o caminho do Minecraft não as vê no bloco do lado, e todos têm de sair dali. */
	private void vara() {
		final java.util.Random sorte = new java.util.Random(31);
		for (int vez = 1; vez <= 4; vez++) {
			palco.conferir(volta(8, 0, "0.5 -60 2 0 15"), "encostados no poleiro: a festa começa");
			palco.fazerNoServidor(p -> {
				for (GaloEntity g : corpos(p))
					for (int i = 0; i < 400; i++) {
						final double x = 0.5 + (sorte.nextDouble() - 0.5) * 2.4, y = -60 + (i < 200 ? sorte.nextInt(34) / 16.0 : 0), z = 8.5 + (sorte.nextDouble() - 0.5) * 2.4;
						if (p.level().noCollision(g, g.getDimensions(g.getPose()).makeBoundingBox(x, y, z))) {
							g.getNavigation().stop();
							g.snapTo(x, y, z);
							break;
						}
					}
				palco.log("saem de: " + corpos(p).stream().map(g -> String.format(Locale.ROOT, "%s %.2f %.2f %.2f", g.especie(), g.getX(), g.getY(), g.getZ())).toList());
			});
			for (int t = 0; t < 170 && !palco.noServidor(p -> AcessoSaudade.devidos(p) == 0); t += 5)
				palco.esperar(5);
			palco.esperar(26);
			palco.conferirIgual(List.of(), palco.noServidor(p -> AcessoSaudade.atrasados(casa(p))), "vez " + vez + ": cada um no lugar dele");
			acaba("encostados no poleiro");
		}
	}

	private void semana() {
		palco.conferir(volta(8, 0, "0.5 -60 2 0 15"), "uma semana sem abrir o jogo: a festa começa");
		palco.conferirIgual(10, festa().size(), "vem o poleiro inteiro");
		for (int t = 0; t < 170 && !palco.noServidor(p -> AcessoSaudade.devidos(p) == 0); t += 10) {
			palco.esperar(10);
			palco.log("aos " + t + ": " + palco.noServidor(p -> AcessoSaudade.atrasados(casa(p))));
		}
		palco.conferir(palco.noServidor(p -> AcessoSaudade.devidos(p) == 0), "chegam");
		palco.esperar(26);
		palco.log("atrasados: " + palco.noServidor(p -> AcessoSaudade.atrasados(casa(p))));
		palco.foto("semana_asas");
		fora("semana_asas_de_fora");
		palco.fazerNoServidor(p -> palco.log("na festa: " + corpos(p).stream().map(g -> String.format(Locale.ROOT, "%s %.1f %.1f %.1f", g.especie(), g.getX(), g.getY(), g.getZ())).toList()));
		palco.conferir(palco.noServidor(p -> AcessoSaudade.foraDoLugar(casa(p))) < 0.1, "cada um bem no lugar dele");
		palco.conferirIgual(List.of(), palco.noServidor(SaudadeCena::apertados), "sem empurrar: ninguém dentro do outro, do dono nem fora do terreiro");
		palco.conferir(cantou(10, 90), "todos cantam juntos (" + cantos() + ")");
		palco.foto("semana_canto");
		fora("semana_canto_de_fora");
		palco.conferir(palco.noServidor(p -> {
			final List<Ouvido.Som> s = Ouvido.SONS.stream().filter(Ouvido.Som::canta).toList();
			return s.getLast().quando() - s.getFirst().quando() <= 40 && s.stream().allMatch(x -> x.volume() <= 0.5);
		}), "quase ao mesmo tempo, e mais baixo: dez vozes não estouram");
		acaba("uma semana");
		// de lado, em inglês, e dentro do que cabe na tela
		final String era = palco.lingua("en_us");
		palco.conferir(volta(9, 0, "3.5 -60 3.5 20 12"), "de novo, na outra língua");
		palco.esperarAte(160, () -> palco.noServidor(p -> AcessoSaudade.devidos(p) == 0));
		palco.esperar(20);
		palco.foto("semana_ingles");
		palco.lingua(era);
		palco.esperarAte(260, () -> festa().isEmpty());
	}

	private void casos() {
		// longe do poleiro ninguém vem, e a festa fica guardada
		palco.comando("tp @p 0.5 -60 -20 0 10");
		palco.fazerNoServidor(p -> AcessoSaudade.longe(p, 4, 0));
		palco.esperar(60);
		palco.conferir(festa().isEmpty() && palco.noServidor(AcessoSaudade::devidos) == 4, "passou a 28 blocos: ninguém corre até lá, a festa continua devida");
		palco.comando("tp @p 0.5 -60 1.5 0 20");
		palco.conferir(palco.esperarAte(60, () -> festa().size() == 3), "chegou perto: aí sim");
		// sai correndo no meio
		palco.comando("tp @p 0.5 -60 -30 0 0");
		palco.conferir(palco.esperarAte(10, () -> festa().isEmpty()) && palco.noServidor(p -> corpos(p).stream().noneMatch(GaloEntity::guiado)), "saiu correndo: a festa acaba e ninguém fica preso");

		// anoitece no meio da festa
		palco.conferir(volta(2, 0, "0.5 -60 1.5 0 20"), "outra volta");
		palco.comando("time set 11350");
		palco.conferir(palco.esperarAte(12, () -> festa().isEmpty() && cena().startsWith("CHAMANDO")), "entardeceu: todos vão para o poleiro: " + cena());
		palco.comando("time set 14000");
		palco.conferir(palco.esperarAte(900, () -> palco.noServidor(p -> corpos(p).stream().allMatch(GaloEntity::isDormindo))), "e dormem");
		// chega de noite: espera amanhecer
		palco.comando("tp @p 0.5 -60 -20 0 10");
		palco.esperar(12);
		palco.fazerNoServidor(p -> AcessoSaudade.longe(p, 8, 0));
		palco.comando("tp @p 0.5 -60 1.5 0 20");
		palco.esperar(100);
		palco.conferir(festa().isEmpty() && palco.noServidor(p -> corpos(p).stream().allMatch(GaloEntity::isDormindo)), "chegou de noite: ninguém acorda");
		palco.comando("time set day");
		palco.conferir(palco.esperarAte(700, () -> festa().size() == 10), "de manhã, já acordados, vêm todos: " + cena());
		palco.esperarAte(300, () -> festa().isEmpty());

		// uma Rinha começa no meio
		palco.conferir(volta(3, 0, "0.5 -60 1.5 180 0"), "mais uma volta");
		palco.conferir(LutaDeTeste.lancarNoIndomado(palco, "vagalo:3"), "Rinha no terreiro no meio da festa");
		palco.esperar(15);
		palco.conferir(festa().isEmpty() && !cena().contains("EMPRESTADO"), "a Rinha acaba com a festa: " + cena());
		final boolean cortada = palco.noServidor(AcessoSaudade::devidos) > 0; // cortada na corrida, ela continua devida; no meio dos pulos, já valeu
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.VITORIA));
		palco.esperarAte(500, () -> palco.noServidor(p -> !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p)));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.semNinguem();
		palco.conferirIgual(cortada, palco.esperarAte(80, () -> !festa().isEmpty()), "acabou a Rinha: a festa que ela cortou na corrida recomeça");
		palco.conferir(palco.esperarAte(300, () -> festa().isEmpty()) && palco.noServidor(AcessoSaudade::devidos) == 0, "e agora vai até o fim");

		// montado
		palco.fazerNoServidor(p -> ColoEMontaria.pedir(p, EquipeTreinador.de(p).equipe().get(1).id()));
		palco.conferir(palco.esperarAte(60, () -> palco.noCliente(mc -> mc.player.getVehicle() instanceof GaloEntity)), "montado no Pirococó");
		palco.fazerNoServidor(p -> AcessoSaudade.longe(p, 3, 0));
		palco.conferir(palco.esperarAte(80, () -> festa().size() == 3), "montado, também: " + cena());
		palco.esperarAte(140, () -> palco.noServidor(p -> AcessoSaudade.devidos(p) == 0));
		palco.esperar(30);
		fora("montado");
		palco.conferir(palco.noServidor(p -> corpos(p).stream().filter(g -> AcessoSaudade.naFesta(casa(p), g))
				.allMatch(g -> g.position().subtract(p.position()).horizontalDistance() > (g.getBbWidth() + p.getVehicle().getBbWidth()) / 2)), "ninguém entra na montaria");
		palco.fazerNoServidor(ServerPlayer::stopRiding);
		palco.esperarAte(300, () -> festa().isEmpty());

		// atrás do muro
		palco.comando("fill -12 -60 4 12 -56 4 stone");
		palco.esperar(10);
		palco.conferir(!volta(3, 0, "0.5 -60 0.5 0 0") && palco.noServidor(AcessoSaudade::devidos) == 3, "do outro lado de um muro: a festa espera ele entrar");
		palco.comando("fill -12 -60 4 12 -56 4 air");
		palco.conferir(palco.esperarAte(60, () -> !festa().isEmpty()), "sem o muro, eles vêm");
		palco.esperarAte(300, () -> festa().isEmpty());

		// sem ninguém morando ali, ninguém sente falta: quem chega depois não faz festa por isso
		final List<UUID> ids = palco.noServidor(p -> {
			final List<UUID> l = EquipeTreinador.de(p).todos().stream().map(EquipeTreinador.Guardado::id).toList();
			p.teleportTo(0.5, -60, 5.5);
			l.forEach(id -> Moradores.atender(p, new Moradores.Morar(POLEIRO, id, false)));
			AcessoSaudade.longe(p, 9, 0);
			return l;
		});
		palco.esperar(30);
		palco.fazerNoServidor(p -> ids.forEach(id -> Moradores.atender(p, new Moradores.Morar(POLEIRO, id, true))));
		palco.esperar(80);
		palco.conferir(corpos().size() == 10 && festa().isEmpty(), "poleiro vazio há dias: os moradores novos não fazem festa");
	}

	private void salvar() {
		palco.fazerNoServidor(p -> {
			AcessoSaudade.longe(p, 5, 2);
			final String era = AcessoSaudade.texto(p);
			final TagValueOutput saida = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, p.registryAccess());
			p.saveWithoutId(saida);
			final CompoundTag salvo = saida.buildResult();
			final ServerPlayer novo = new ServerPlayer(p.level().getServer(), p.level(), p.getGameProfile(), net.minecraft.server.level.ClientInformation.createDefault());
			novo.load(TagValueInput.create(ProblemReporter.DISCARDING, p.registryAccess(), salvo));
			// quem nasce com o nome dele fica com os progressos dele: devolve, senão a próxima receita liberada derruba o servidor
			p.level().getServer().getPlayerList().getPlayerAdvancements(p);
			palco.conferirIgual(era, AcessoSaudade.texto(novo), "a última vez que ele esteve em casa é salva com ele");
			AcessoSaudade.longe(p, 0, 0);
		});
	}

	/** No servidor dedicado (GALETO_DEDICADO=Saudade): sai uma semana, entra de novo e é recebido. */
	private void reentrar() {
		palco.comando("tp @p 0.5 -60 1.5 0 15");
		palco.esperar(30);
		palco.fazerNoServidor(p -> AcessoSaudade.longe(p, 0, 0));
		Rede.sair();
		palco.esperar(40);
		Rede.entrar();
		palco.esperar(120);
		palco.conferirIgual(0, festa().size(), "saiu e voltou em seguida: nada");
		// uma semana, sem poder esperar uma: o que ele leva salvo diz que faz oito dias
		palco.comando("tp @p 0.5 -60 -80 0 15");
		palco.esperar(20);
		palco.fazerNoServidor(p -> AcessoSaudade.longe(p, 8, 0));
		Rede.sair();
		palco.esperar(20);
		Rede.entrar();
		palco.esperar(20);
		palco.comando("tp @p 0.5 -60 1.5 0 15");
		palco.conferir(palco.esperarAte(200, () -> festa().size() == 10), "salvo, saiu, entrou: uma semana depois o poleiro inteiro o recebe: " + cena());
		palco.conferir(palco.esperarAte(400, () -> festa().isEmpty()), "e depois a vida segue");
		palco.comando("setblock 0 -60 8 air");
	}
}
