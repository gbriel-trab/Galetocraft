package br.galetocraft.teste.cena;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.golpe.EncantadoNoMundo;
import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.tela.TelaMapa;
import br.galetocraft.client.tela.TelaRecados;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.evento.encantado.AcessoEncantados;
import br.galetocraft.evento.encantado.EncantadosRegras;
import br.galetocraft.evento.encantado.EncantadosRegras.Evento;
import br.galetocraft.evento.encantado.Quadro;
import br.galetocraft.evento.encantado.Quadro.Coisa;
import br.galetocraft.evento.encantado.Quadro.Fase;
import br.galetocraft.evento.encantado.Quadro.Que;
import br.galetocraft.spawn.HabitatGaletos;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * Os eventos dos Encantados, de ponta a ponta: o aviso, a luz, a tarefa de cada um feita por uma pessoa de mentira que só encosta, pula,
 * agacha e anda; a chegada dele; o que acontece quando ele vai embora; e o jogo escolhendo sozinho quem vem e onde.
 * GALETO_PARTE: "1", "2" ou "3" (um terço das tarefas cada), "vida" (aviso, mapa, erro, fim) ou "lugares" (com GALETO_MUNDO=normal).
 */
public final class EncantadosCena implements CenaNoJogo {
	private static final String PARTE = System.getenv().getOrDefault("GALETO_PARTE", "1");
	private static final BlockPos LA = new BlockPos(0, -60, 40);
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		palco.bando("esporacus:30", "taturico:28");
		palco.fazerNoServidor(br.galetocraft.estreia.Estreia::dispensar);
		switch (PARTE) {
			case "vida" -> {
				aviso();
				erros();
				fim();
			}
			case "lugares" -> lugares();
			default -> {
				final List<Evento> todos = EncantadosRegras.N.eventos();
				for (int i = 0; i < todos.size(); i++)
					if (i % 3 == Integer.parseInt(PARTE) - 1)
						tarefa(todos.get(i));
			}
		}
		palco.fazerNoServidor(p -> br.galetocraft.evento.encantado.Encantados.testeFechar(p.level().getServer()));
	}

	// ---------------------------------------------------------------- o que se vê

	private Quadro quadro() {
		return palco.noServidor(p -> AcessoEncantados.quadro());
	}

	private Fase fase() {
		final Quadro q = quadro();
		return q == null ? null : q.fase();
	}

	private List<Coisa> coisas(Que que, Predicate<Coisa> qual) {
		final Quadro q = quadro();
		return q == null ? List.of() : q.coisas().stream().filter(c -> c.que() == que && qual.test(c)).toList();
	}

	private void vai(Vec3 onde) {
		palco.fazerNoServidor(p -> {
			p.connection.teleport(onde.x, onde.y, onde.z, p.getYRot(), p.getXRot());
			p.setDeltaMovement(Vec3.ZERO);
		});
	}

	/** Vai para perto deste ponto, olhando para ele. */
	private void olhando(Vec3 daqui, Vec3 para) {
		final Vec3 d = para.subtract(daqui.add(0, 1.62, 0));
		final float giro = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90, cabeca = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
		palco.fazerNoServidor(p -> {
			p.connection.teleport(daqui.x, daqui.y, daqui.z, giro, cabeca);
			p.setDeltaMovement(Vec3.ZERO);
		});
	}

	private Vec3 aqui() {
		return palco.noServidor(p -> p.position());
	}

	private void abre(String especie) {
		palco.fazerNoServidor(p -> AcessoEncantados.abrir(p, especie, LA));
		palco.conferir(palco.esperarAte(80, () -> fase() != null), "o cenário se monta");
	}

	// ---------------------------------------------------------------- as tarefas

	private void tarefa(Evento e) {
		palco.comando("time set " + (e.hora().equals("noite") ? "midnight" : e.especie().equals("cocorvolt") || e.especie().equals("cisnevao") ? "13200" : "noon"));
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.esperar(8);
		abre(e.especie());
		final Vec3 meio = quadro().meio();
		olhando(meio.add(3, 3.5, -16), meio.add(0, 1.5, 0));
		palco.fazerNoServidor(p -> p.setNoGravity(true));
		palco.esperar(14);
		palco.conferirIgual(quadro().coisas().size(), palco.noCliente(mc -> EncantadoNoMundo.testeFiguras()), e.especie() + ": tudo o que há no cenário está desenhado");
		palco.foto(e.especie() + "_1_de_longe");
		palco.fazerNoServidor(p -> p.setNoGravity(false));
		olhando(meio.add(0, 0, -11.5), meio.add(0, 1.5, 0));
		palco.conferir(palco.esperarAte(20, () -> fase() == Fase.TAREFA), "a tarefa começa quando alguém chega");
		palco.esperar(10);
		final int comecou = palco.noServidor(p -> p.level().getServer().getTickCount());
		fotografou = 0;
		final boolean feita = fazer(e, meio);
		palco.conferir(feita, e.especie() + ": a tarefa se faz só encostando, pulando, agachando e andando");
		palco.log(e.especie() + ": feita em " + (palco.noServidor(p -> p.level().getServer().getTickCount()) - comecou) / 20 + " segundos pela pessoa de mentira");
		olhando(meio.add(2, 0, -8), meio.add(0, 1.8, 0));
		palco.esperar(26);
		palco.foto(e.especie() + "_3_vem");
		palco.conferir(palco.esperarAte(80, () -> fase() == Fase.VEIO), "ele vem");
		palco.esperar(7);
		palco.foto(e.especie() + "_4_veio");
		final List<GaloEntity> corpos = palco.noServidor(p -> AcessoEncantados.corpos(p.level().getServer()));
		palco.conferirIgual(1, corpos.size(), "um só, para uma pessoa só");
		if (corpos.size() == 1)
			palco.conferir(palco.noServidor(p -> corpos.getFirst().especie().equals(e.especie()) && corpos.getFirst().papel() == Papel.MATO && corpos.getFirst().distanceTo(p) < 14), "é ele, solto e perto");
		palco.conferir(palco.noServidor(p -> AcessoEncantados.copias().stream().allMatch(GaloEntity::isRemoved)), "e nenhum de mentira ficou");
		palco.esperar(34);
		palco.foto(e.especie() + "_5_passiva");
		palco.fazerNoServidor(p -> br.galetocraft.evento.encantado.Encantados.testeFechar(p.level().getServer()));
		palco.esperar(12);
		palco.conferirIgual(0, palco.noCliente(mc -> EncantadoNoMundo.testeFiguras()), "depois, nada fica no chão");
		palco.semNinguem();
	}

	private int fotografou;

	/** Uma foto no meio da tarefa, de trás da pessoa. */
	private void noMeio(Evento e, Vec3 meio) {
		if (fotografou++ != 2)
			return;
		final Vec3 volta = aqui();
		olhando(meio.add(-7, 2.2, -8), meio.add(0, 1, 0));
		palco.esperar(3);
		palco.foto(e.especie() + "_2_tarefa");
		vai(volta);
	}

	private boolean fazer(Evento e, Vec3 meio) {
		final List<Integer> ordem = new ArrayList<>();
		int parado = 0, acesa = -1;
		final int limite = 2400, comecou = palco.noServidor(p -> p.level().getServer().getTickCount());
		int antes = 0;
		while (fase() == Fase.TAREFA) {
			if (palco.noServidor(p -> p.level().getServer().getTickCount()) - comecou > limite)
				return false;
			final int f = quadro().feitos();
			if (f > antes)
				noMeio(e, meio);
			antes = Math.max(antes, f);
			switch (e.prova()) {
				case "ninho" -> {
					for (Coisa c : coisas(Que.GRAVETO, c -> c.quem() < 0)) {
						vai(c.onde());
						palco.esperar(3);
					}
					olhando(meio.add(0, 0, -6), meio.add(0, 1, 0));
					palco.esperar(12);
					palco.foto("pirococo_2_carregando");
					vai(meio.add(0, 0, -2.4));
					palco.esperar(4);
				}
				case "conchas" -> perto(Que.CONCHA, c -> true);
				case "cogumelos" -> {
					perto(Que.COGUMELO, c -> c.estado() == 0);
					palco.esperar(6);
				}
				case "monte" -> {
					perto(Que.MONTE, c -> c.estado() < 2);
					palco.esperar(14);
				}
				case "argolas" -> voar();
				case "hastes" -> perto(Que.HASTE, c -> c.estado() == 0);
				case "musica" -> perto(Que.NOTA, c -> true);
				case "velas" -> perto(Que.VELA, c -> c.estado() == 1);
				case "naufragio" -> naufragio(f);
				case "luz" -> {
					vai(coisas(Que.LUZ, c -> true).getFirst().onde());
					palco.esperar(8);
				}
				case "chamas" -> {
					// olha: cada chama que acende entra na lista; quando param, repete
					final List<Coisa> tres = coisas(Que.BRASEIRO, c -> true);
					int agora = -1;
					for (int i = 0; i < tres.size(); i++)
						if (tres.get(i).estado() == 1)
							agora = i;
					if (agora >= 0 && agora != acesa)
						ordem.add(agora);
					acesa = agora;
					parado = agora < 0 ? parado + 1 : 0;
					if (parado > 12 && ordem.size() >= 3) {
						for (int q : ordem) {
							vai(meio);
							palco.esperar(2);
							vai(tres.get(q).onde());
							palco.esperar(4);
						}
						vai(meio);
						ordem.clear();
						parado = 0;
						acesa = coisas(Que.BRASEIRO, c -> true).indexOf(coisas(Que.BRASEIRO, c -> c.estado() == 1).stream().findFirst().orElse(null));
					}
					palco.esperar(1);
				}
				case "eclipse" -> {
					final Coisa sol = coisas(Que.SOL, c -> true).getFirst(), lua = coisas(Que.LUA, c -> true).getFirst();
					if (aqui().distanceTo(meio) > 3) {
						vai(meio.add(0, 0, -2));
						palco.esperar(4);
					}
					if (sol.onde().distanceTo(lua.onde()) < 2.5) {
						palco.contexto.getInput().holdKeyFor(o -> o.keyJump, 2);
						palco.esperar(26);
					}
					palco.esperar(1);
				}
				case "corvos" -> {
					final GaloEntity g = palco.noServidor(p -> AcessoEncantados.certo());
					if (g != null) {
						palco.esperar(20);
						if (f == 0)
							palco.foto("corveu_2_roda");
						vai(palco.noServidor(p -> g.position().add(1, 0, 0)));
					}
					palco.esperar(3);
				}
				case "passos" -> agachado(f);
				default -> throw new IllegalStateException(e.prova());
			}
		}
		return true;
	}

	/** Encosta na mais próxima destas coisas. */
	private void perto(Que que, Predicate<Coisa> qual) {
		final Vec3 p = aqui();
		coisas(que, qual).stream().min(Comparator.comparingDouble(c -> c.onde().distanceTo(p))).ifPresent(c -> vai(c.onde()));
		palco.esperar(3);
	}

	/** Anda até a lanterna perdida, com a bússola na mão; de longe ela nem aparece, de perto sai do chão, e acesa voa para o navio. */
	private void naufragio(int feitos) {
		final Vec3 p = aqui();
		final Coisa l = coisas(Que.LANTERNA, c -> c.estado() == 0).stream().min(Comparator.comparingDouble(c -> c.onde().distanceTo(p))).orElse(null);
		if (l == null) {
			palco.esperar(3);
			return;
		}
		final Vec3 meio = quadro().meio(), fora = l.onde().subtract(meio).multiply(1, 0, 1).normalize();
		if (feitos == 0) {
			olhando(l.onde().add(fora.scale(8)), meio.add(0, 1.5, 0));
			palco.esperar(30);
			palco.foto("abissario_2a_bussola_longe");
			olhando(l.onde().add(fora.scale(4)), l.onde().add(0, 0.6, 0));
			palco.esperar(20);
			palco.foto("abissario_2b_bussola_perto");
		}
		vai(l.onde());
		palco.conferir(palco.esperarAte(10, () -> fase() != Fase.TAREFA || quadro().feitos() > feitos), "a lanterna acende");
		if (feitos == 1) {
			olhando(meio.add(fora.scale(10)).add(0, 1, 0), meio.add(0, 2.4, 0));
			palco.esperar(9);
			palco.foto("abissario_2c_lanterna_voando");
			palco.esperar(26);
			palco.foto("abissario_2d_no_navio");
		}
	}

	/** Entra na argola da vez e deixa o vento levar: ele tem de cair perto da seguinte. */
	private void voar() {
		final Coisa da = coisas(Que.ARGOLA, c -> c.estado() == 1).getFirst();
		final int f = quadro().feitos();
		vai(da.onde());
		palco.esperarAte(10, () -> quadro().feitos() > f || fase() != Fase.TAREFA);
		if (fase() != Fase.TAREFA)
			return;
		final Vec3 la = coisas(Que.ARGOLA, c -> c.estado() == 1).getFirst().onde();
		double melhor = 99;
		for (int t = 0; t < 45 && fase() == Fase.TAREFA && quadro().feitos() == f + 1; t++) {
			melhor = Math.min(melhor, aqui().subtract(la).horizontalDistance());
			palco.esperar(1);
		}
		palco.conferir(melhor < 5 || quadro() == null || quadro().feitos() > f + 1, String.format(java.util.Locale.ROOT, "o vento leva até perto da argola seguinte: faltaram %.1f blocos", melhor));
	}

	private void agachado(int feitos) {
		final List<GaloEntity> general = palco.noServidor(p -> AcessoEncantados.copias());
		if (general.isEmpty()) {
			palco.esperar(3);
			return;
		}
		final Vec3 g = palco.noServidor(p -> general.getFirst().position()), daqui = g.add(0, 0, -7);
		olhando(daqui, g.add(0, 1.6, 0));
		palco.esperar(4);
		if (feitos == 0) { // de pé, ele ouve
			palco.contexto.getInput().holdKeyFor(o -> o.keyUp, 6);
			palco.esperar(3);
			palco.foto("alectarion_2_ouviu");
			palco.esperar(12);
			palco.conferir(aqui().distanceTo(g) > 7, "quem anda de pé leva um empurrão");
			olhando(daqui, g.add(0, 1.6, 0));
			palco.esperar(14);
		}
		palco.contexto.getInput().holdKey(o -> o.keyShift);
		palco.contexto.getInput().holdKey(o -> o.keyUp);
		palco.esperarAte(140, () -> fase() != Fase.TAREFA || quadro().feitos() > feitos);
		palco.contexto.getInput().releaseKey(o -> o.keyUp);
		palco.contexto.getInput().releaseKey(o -> o.keyShift);
		palco.conferir(fase() != Fase.TAREFA || quadro().feitos() > feitos, "agachado, dá para chegar até ele");
		palco.esperar(3);
	}

	// ---------------------------------------------------------------- a vida do evento

	private void aviso() {
		palco.comando("time set noon");
		palco.comando("tp @p 0.5 -60 -160 0 0");
		palco.chegar();
		palco.fazerNoServidor(p -> AcessoEncantados.abrir(p, "pirococo", LA));
		palco.esperar(12);
		palco.foto("vida_1_aviso");
		palco.conferirIgual("nenhuma", palco.tela(), "o aviso não abre tela nenhuma");
		palco.conferir(palco.noCliente(mc -> EncantadoNoMundo.agora() != null && EncantadoNoMundo.agora().coisas().isEmpty()), "a 200 blocos se vê a luz, e só ela");
		palco.conferir(palco.noServidor(p -> AcessoEncantados.quadro() == null), "sem ninguém perto, o cenário nem existe");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaMapa()));
		palco.esperar(20);
		palco.foto("vida_2_mapa");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaRecados()));
		palco.esperar(6);
		palco.foto("vida_2_recados");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("time set midnight");
		palco.esperar(30);
		palco.foto("vida_3_luz_de_noite");
		palco.comando("time set noon");
		// indo embora para bem longe, a luz some
		palco.comando("tp @p 0.5 -60 -400 0 0");
		palco.conferir(palco.esperarAte(60, () -> palco.noCliente(mc -> EncantadoNoMundo.agora() == null)), "longe demais, nem a luz");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.chegar();
		palco.conferir(palco.esperarAte(80, () -> fase() == Fase.ESPERA), "de perto, o cenário espera por alguém");
		palco.esperar(200);
		palco.conferirIgual(Fase.ESPERA, fase(), "e continua esperando enquanto ninguém chega ao meio");
	}

	/** Errar não estraga nada: a ordem das chamas errada, o Corvéu errado, e sair no meio. */
	private void erros() {
		palco.fazerNoServidor(p -> AcessoEncantados.abrir(p, "corveu", LA));
		palco.esperarAte(80, () -> fase() != null);
		final Vec3 meio = quadro().meio();
		olhando(meio, meio.add(0, 1, 6));
		palco.esperarAte(40, () -> palco.noServidor(p -> AcessoEncantados.certo() != null) && fase() == Fase.TAREFA);
		palco.esperar(10);
		final GaloEntity falso = palco.noServidor(p -> AcessoEncantados.copias().stream().filter(g -> g != AcessoEncantados.certo()).findFirst().orElseThrow());
		vai(palco.noServidor(p -> falso.position()));
		palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> falso.isRemoved())), "o de mentira se desfaz em penas");
		palco.conferirIgual(0, quadro().feitos(), "e não conta");
		palco.conferirIgual(Fase.TAREFA, fase(), "nem acaba com nada");

		// sai para longe no meio: o cenário se desmonta; volta: ele está lá, do começo
		palco.comando("tp @p 0.5 -60 -160 0 0");
		palco.conferir(palco.esperarAte(120, () -> palco.noServidor(p -> AcessoEncantados.quadro() == null)), "sem ninguém, o cenário se desmonta");
		palco.conferir(palco.noServidor(p -> Palco.galetos(p).stream().noneMatch(g -> g.especie().equals("corveu"))), "e os corvos de mentira também");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.chegar();
		palco.conferir(palco.esperarAte(120, () -> fase() == Fase.ESPERA), "quem volta encontra tudo de novo");
	}

	private void fim() {
		palco.fazerNoServidor(p -> AcessoEncantados.abrir(p, "cocorrego", LA));
		palco.esperarAte(80, () -> fase() != null);
		final Vec3 meio = quadro().meio();
		vai(meio);
		palco.esperarAte(40, () -> fase() == Fase.TAREFA);
		palco.conferir(fazer(EncantadosRegras.N.de("cocorrego"), meio), "conchas todas");
		palco.conferir(palco.esperarAte(100, () -> fase() == Fase.VEIO), "ele vem");
		// a hora passa com a pessoa ali: ele fica
		palco.fazerNoServidor(p -> AcessoEncantados.passouAHora(p.level().getServer()));
		palco.esperar(60);
		palco.conferirIgual(1, palco.noServidor(p -> AcessoEncantados.corpos(p.level().getServer()).size()), "com gente por perto ele não vai embora");
		// e capturado (some do mundo), o evento se fecha sozinho
		palco.fazerNoServidor(p -> AcessoEncantados.corpos(p.level().getServer()).forEach(GaloEntity::discard));
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> AcessoEncantados.aberto(p.level().getServer()).isEmpty())), "capturado, o evento acaba");
		final long falta = palco.noServidor(p -> AcessoEncantados.falta(p.level().getServer()));
		palco.conferir(falta > EncantadosRegras.N.entre() - 400 && falta <= EncantadosRegras.N.entre(), "o próximo só daqui a " + falta / 1200 + " minutos");
		palco.conferir(palco.esperarAte(30, () -> palco.noCliente(mc -> EncantadoNoMundo.agora() == null)), "e a luz se apaga");

		// ninguém foi: a hora passa e o lugar se apaga
		palco.comando("tp @p 0.5 -60 -160 0 0");
		palco.fazerNoServidor(p -> AcessoEncantados.abrir(p, "vesperon", LA));
		palco.esperar(30);
		palco.fazerNoServidor(p -> AcessoEncantados.passouAHora(p.level().getServer()));
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> AcessoEncantados.aberto(p.level().getServer()).isEmpty())), "sem ninguém, a luz se apaga na hora certa");
		palco.foto("vida_4_apagou");
	}

	// ---------------------------------------------------------------- o jogo escolhe

	/** Num mundo com biomas: quem vem mora onde o evento cai, a uma distância de passeio, e o cenário acha chão. */
	private void lugares() {
		palco.comando("gamemode spectator @p");
		final Set<String> quem = new TreeSet<>();
		int achou = 0;
		long pior = 0, soma = 0;
		int vezes = 0;
		for (int[] daqui : new int[][] { { 0, 0 }, { 1800, 400 }, { -2200, 900 }, { 600, -2600 }, { -900, 3100 }, { 4200, -3800 } }) {
			palco.comando("tp @p " + daqui[0] + " 150 " + daqui[1]);
			palco.chegar();
			for (String hora : List.of("noon", "midnight")) {
				palco.comando("time set " + hora);
				palco.esperar(2);
				for (int i = 0; i < 5; i++) {
					final long sorte = i * 31L + daqui[0];
					final Object[] r = palco.noServidor(p -> {
						final long t = System.nanoTime();
						final String a = AcessoEncantados.achar(p, List.of(), sorte);
						final long levou = (System.nanoTime() - t) / 1000;
						if (a.isEmpty())
							return new Object[] { a, levou, true, 0.0 };
						final String[] v = a.split(" ");
						final BlockPos b = new BlockPos(Integer.parseInt(v[1]), Integer.parseInt(v[2]), Integer.parseInt(v[3]));
						final var bioma = p.level().getUncachedNoiseBiome(b.getX() >> 2, p.level().getMaxY() >> 2, b.getZ() >> 2);
						return new Object[] { a, levou, HabitatGaletos.vive(v[0], bioma), Math.hypot(b.getX() - p.getX(), b.getZ() - p.getZ()) };
					});
					vezes++;
					pior = Math.max(pior, (long) r[1]);
					soma += (long) r[1];
					if (((String) r[0]).isEmpty())
						continue;
					achou++;
					quem.add(((String) r[0]).split(" ")[0]);
					if (!(boolean) r[2] || (double) r[3] > EncantadosRegras.N.ate() + 2 || (double) r[3] < EncantadosRegras.N.de() - 2)
						palco.conferir(false, "lugar errado: " + r[0] + " a " + r[3]);
				}
			}
		}
		palco.log("achou " + achou + " de " + vezes + "; vieram " + quem + "; procurar custa " + soma / vezes + " microssegundos, o pior " + pior);
		palco.conferir(achou > vezes / 2, "quase sempre há um Encantado para chamar: " + achou + " de " + vezes);
		palco.conferir(quem.size() >= 4, "e são vários: " + quem);

		// três de verdade: o relógio abre, a pessoa vai até lá e o cenário se monta em chão bom
		palco.comando("gamemode creative @p");
		palco.comando("time set noon");
		palco.comando("gamerule spawn_mobs true"); // o mundo das provas nasce sem bichos, e sem bichos não há evento
		int montou = 0;
		for (int i = 0; i < 3; i++) {
			final int x = new int[] { 0, 1800, -2200 }[i], z = new int[] { 0, 400, 900 }[i];
			palco.fazerNoServidor(p -> p.setGameMode(GameType.CREATIVE));
			palco.comando("tp @p " + x + " 160 " + z);
			palco.fazerNoServidor(p -> {
				p.getAbilities().flying = true;
				p.onUpdateAbilities();
				br.galetocraft.evento.encantado.Encantados.testeFechar(p.level().getServer());
				AcessoEncantados.passouAHora(p.level().getServer());
			});
			if (!palco.esperarAte(700, () -> palco.noServidor(p -> !AcessoEncantados.aberto(p.level().getServer()).isEmpty()))) {
				palco.log("por aqui não abriu nenhum");
				continue;
			}
			final String[] v = palco.noServidor(p -> AcessoEncantados.aberto(p.level().getServer())).split(" ");
			palco.log("abriu sozinho: " + String.join(" ", v));
			palco.esperar(20);
			palco.foto("lugares_" + i + "_aviso");
			palco.comando("tp @p " + (Integer.parseInt(v[1]) - 40) + " " + (Integer.parseInt(v[2]) + 30) + " " + v[3] + " -90 35");
			palco.esperarComFolga(() -> quadro() != null || palco.noServidor(p -> AcessoEncantados.aberto(p.level().getServer()).isEmpty()));
			if (quadro() == null) {
				palco.log("o terreno enganou: vai procurar outro");
				continue;
			}
			montou++;
			final Vec3 meio = quadro().meio();
			olhando(meio.add(4, 7, -17), meio.add(0, 1, 0));
			palco.esperar(30);
			palco.foto("lugares_" + i + "_" + v[0]);
			final double folga = quadro().coisas().stream().mapToDouble(c -> Math.abs(c.onde().y - meio.y)).filter(d -> d < 5).max().orElse(0);
			palco.conferir(folga <= 4.01, "tudo em chão que se alcança a pé (" + folga + ")");
		}
		palco.conferir(montou >= 1, "o relógio abre, e o cenário se monta: " + montou + " de 3");
		palco.comando("gamerule spawn_mobs false");
		palco.comando("gamemode survival @p");
	}
}
