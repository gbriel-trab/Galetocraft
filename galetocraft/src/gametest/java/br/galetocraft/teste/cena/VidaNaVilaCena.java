package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.teste.cena.VilaCena.Lugar;
import br.galetocraft.vila.AcessoVilas;
import br.galetocraft.vila.AcessoVilas.DoPoleiro;
import br.galetocraft.vila.AcessoVilas.Par;
import br.galetocraft.vila.PovoEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Os galetos vivendo na vila: quantos moram, quantos se veem trabalhando, se chegam a pé aos lugares, se o que fazem muda alguma coisa,
 * o que levam na cabeça, quem anda na rua com uma pessoa, a brincadeira das crianças, os lampiões do largo acesos um por um e quem fica
 * de pé à noite. GALETO_GALETOS escolhe os tamanhos
 * (sitio,vila,cidade) e GALETO_ESTILO, um povo só para todos (senão, um para cada tamanho).
 */
public final class VidaNaVilaCena implements CenaNoJogo {
	/** De um povo para cada tamanho: assim a mesma cena passa por três jeitos de vila. */
	private static final Map<String, String> POVO = Map.of("sitio", "estepe", "vila", "edo", "cidade", "nilo");
	/** Quantos galetos moram, quantos se veem trabalhando de dia e quantos trabalhos diferentes aparecem numa manhã. */
	private static final Map<String, Integer> MORAM = Map.of("sitio", 5, "vila", 8, "cidade", 14), A_VISTA = Map.of("sitio", 3, "vila", 5, "cidade", 7),
			TRABALHOS = Map.of("sitio", 3, "vila", 5, "cidade", 6);
	/** Quantos galetos diferentes se veem com alguém numa hora de rua. */
	private static final Map<String, Integer> PARES = Map.of("sitio", 2, "vila", 5, "cidade", 9);
	/** Mais do que isto de um tick para o outro ninguém anda: foi um pulo com penas. */
	private static final double PULO = 1.5;

	@Override
	public void rodar(Palco palco) {
		final List<String> quais = List.of(System.getenv().getOrDefault("GALETO_GALETOS", "sitio,vila,cidade").split(","));
		palco.limpar();
		palco.bando("taturico:20");
		Relogio.comandos(palco, "gamemode creative @p", "gamerule advance_time false", "time set 1000", "weather clear");
		VilaCena.desenharLonge(palco, 8);
		int x = 13000; // longe das vilas que a cena Vila ergue no mesmo mundo
		for (String t : quais)
			vila(palco, t, System.getenv().getOrDefault("GALETO_ESTILO", POVO.get(t)), x += 1000);
		palco.comando("forceload remove all");
		palco.limpar();
	}

	private static void vila(Palco palco, String tamanho, String estilo, int x) {
		Relogio.comandos(palco, "gamerule advance_time false", "time set 1000");
		final Lugar l = VilaCena.erguer(palco, tamanho, estilo, x, 0);
		VilaCena.naPraca(palco, l);
		Relogio.acelerar(palco, 500);
		final String nome = tamanho + " " + estilo;
		palco.log(nome + ": lugares de trabalho " + palco.noServidor(p -> AcessoVilas.servicos((ServerLevel) p.level(), l.caixa())));
		moram(palco, l, nome);
		blocoEmCima(palco, l, nome);
		paredeEmVolta(palco, l, nome);
		manha(palco, l, nome);
		pares(palco, l, nome);
		tarde(palco, l, nome);
		noite(palco, l, nome);
		amanhece(palco, l, nome);
	}

	private static List<DoPoleiro> galetos(Palco palco, Lugar l) {
		return palco.noServidor(p -> AcessoVilas.galetos((ServerLevel) p.level(), l.caixa()));
	}

	private static String retrato(DoPoleiro m) {
		return m.corpo().especie() + (m.doLargo() ? "" : "*") + " " + (m.faz().isEmpty() ? m.corpo().isDormindo() ? "dorme" : "-" : m.faz() + (m.chegou() ? "" : "...")) + (m.leva().isEmpty() ? "" : " leva " + m.leva());
	}

	private static void moram(Palco palco, Lugar l, String nome) {
		final List<DoPoleiro> g = galetos(palco, l);
		palco.log(nome + ": moram " + g.stream().map(VidaNaVilaCena::retrato).toList());
		final int certo = MORAM.get(l.tamanho());
		palco.conferir(g.size() == certo || g.size() == certo + 1, nome + ": moram " + g.size() + " galetos (combinado: " + certo + ")");
		palco.conferir(g.stream().allMatch(m -> m.corpo().hasCustomName()), nome + ": todos têm nome");
	}

	/** Põem um bloco bem onde alguém trabalha: ele sai de cima e continua o serviço. */
	private static void blocoEmCima(Palco palco, Lugar l, String nome) {
		DoPoleiro quem = null;
		for (int vez = 0; vez < 60 && quem == null; vez++) {
			quem = galetos(palco, l).stream().filter(m -> m.chegou() && !m.corpo().isDormindo()).findFirst().orElse(null);
			if (quem == null)
				Relogio.acelerar(palco, 20);
		}
		palco.conferir(quem != null, nome + ": alguém já trabalha");
		if (quem == null)
			return;
		final GaloEntity c = quem.corpo();
		final BlockPos onde = palco.noServidor(p -> c.blockPosition());
		palco.fazerNoServidor(p -> {
			for (int dy = 0; dy < 2; dy++)
				p.level().setBlockAndUpdate(onde.above(dy), Blocks.OAK_PLANKS.defaultBlockState());
		});
		final boolean preso = palco.noServidor(p -> !cabe(p, c));
		Relogio.acelerar(palco, 40);
		palco.conferir(preso && palco.noServidor(p -> cabe(p, c)), nome + ": puseram um bloco em cima de " + retrato(quem) + ", e em dois segundos ele saiu");
		palco.fazerNoServidor(p -> {
			for (int dy = 0; dy < 2; dy++)
				p.level().removeBlock(onde.above(dy), false);
		});
	}

	/** Enchem de tábuas tudo em volta de quem trabalha: ele sai lá de dentro e larga o que não dá mais para alcançar. */
	private static void paredeEmVolta(Palco palco, Lugar l, String nome) {
		DoPoleiro quem = null;
		for (int vez = 0; vez < 60 && quem == null; vez++) {
			quem = galetos(palco, l).stream().filter(m -> m.chegou() && !m.corpo().isDormindo() && m.corpo().getBbWidth() < 1).findFirst().orElse(null);
			if (quem == null)
				Relogio.acelerar(palco, 20);
		}
		palco.conferir(quem != null, nome + ": há outro trabalhando");
		if (quem == null)
			return;
		final GaloEntity c = quem.corpo();
		final List<BlockPos> tabuas = palco.noServidor(p -> {
			final List<BlockPos> postas = new ArrayList<>();
			for (BlockPos b : BlockPos.betweenClosed(c.blockPosition().offset(-2, 0, -2), c.blockPosition().offset(2, 2, 2)))
				if (p.level().getBlockState(b).isAir()) {
					postas.add(b.immutable());
					p.level().setBlockAndUpdate(b, Blocks.OAK_PLANKS.defaultBlockState());
				}
			return postas;
		});
		final boolean preso = palco.noServidor(p -> !cabe(p, c));
		Relogio.acelerar(palco, 60);
		palco.conferir(preso && palco.noServidor(p -> cabe(p, c)), nome + ": encheram de tábuas em volta de " + retrato(quem) + " (" + tabuas.size() + "), e ele saiu");
		palco.fazerNoServidor(p -> tabuas.forEach(b -> p.level().removeBlock(b, false)));
		Relogio.acelerar(palco, 60);
	}

	private static boolean cabe(ServerPlayer p, GaloEntity c) {
		return p.level().noBlockCollision(c, c.getBoundingBox().deflate(0.12));
	}

	/** Uma manhã inteira: quem trabalha, no quê, se chega a pé e o que leva. */
	private static void manha(Palco palco, Lugar l, String nome) {
		final Set<String> trabalhos = new TreeSet<>(), cargas = new TreeSet<>(), fotos = new HashSet<>();
		final List<Integer> trabalhando = new ArrayList<>();
		final Map<UUID, Vec3> antes = new HashMap<>();
		final Map<UUID, String> estava = new HashMap<>();
		final List<String> pulos = new ArrayList<>(), presos = new ArrayList<>(), juntos = new ArrayList<>(), apagados = new ArrayList<>();
		final int[] ticks = { 0 };
		final Map<UUID, Integer> noEscuro = new HashMap<>();
		for (int vez = 0; vez < 24; vez++) {
			antes.clear(); // entre uma olhada e outra o tempo também anda
			Relogio.acelerar(palco, 120, s -> {
				final ServerLevel m = s.overworld();
				ticks[0]++;
				for (DoPoleiro g : AcessoVilas.galetos(m, l.caixa())) {
					final Vec3 era = antes.put(g.corpo().getUUID(), g.corpo().position());
					if (era != null && era.distanceTo(g.corpo().position()) > PULO)
						pulos.add(retrato(g) + estava.get(g.corpo().getUUID()) + " de " + BlockPos.containing(era).toShortString() + " para " + g.corpo().blockPosition().toShortString());
					estava.put(g.corpo().getUUID(), (g.corpo().isInWater() ? " na água" : "") + (g.corpo().isInWall() ? " na parede" : ""));
					if (!g.leva().isEmpty())
						cargas.add(g.leva());
					// o forno acende no primeiro golpe, e quem sai o apaga: escuro por três segundos com alguém nele é que não pode
					final boolean escuro = g.chegou() && g.faz().equals("fogo") && !aceso(m.getBlockState(BlockPos.containing(g.coisa())));
					if (noEscuro.merge(g.corpo().getUUID(), 1, (a, b) -> escuro ? a + 1 : 0) == 60)
						apagados.add(BlockPos.containing(g.coisa()).toShortString());
				}
			});
			final List<DoPoleiro> g = galetos(palco, l);
			final List<DoPoleiro> noLugar = g.stream().filter(DoPoleiro::chegou).toList();
			trabalhando.add((int) g.stream().filter(m -> !m.faz().isEmpty()).count());
			noLugar.forEach(m -> trabalhos.add(m.faz()));
			palco.fazerNoServidor(p -> g.stream().filter(m -> !cabe(p, m.corpo())).forEach(m -> presos.add(retrato(m) + " em " + m.corpo().blockPosition().toShortString())));
			for (int i = 0; i < noLugar.size(); i++)
				for (int j = 0; j < i; j++)
					if (noLugar.get(i).corpo().position().closerThan(noLugar.get(j).corpo().position(), 0.6))
						juntos.add(retrato(noLugar.get(i)) + " e " + retrato(noLugar.get(j)));
			if (vez % 6 == 5)
				palco.log(nome + ", " + ticks[0] + " ticks: " + g.stream().map(VidaNaVilaCena::retrato).toList());
			noLugar.stream().filter(m -> !fotos.contains(m.faz()) && m.corpo().position().closerThan(l.ponto(0, 0, 0), 40)).findFirst().ifPresent(m -> {
				if (perto(palco, m.corpo(), m.coisa(), nome.replace(' ', '_') + "_" + m.faz()))
					fotos.add(m.faz());
			});
		}
		final double media = trabalhando.stream().mapToInt(i -> i).average().orElse(0);
		palco.log(String.format(Locale.ROOT, "%s: trabalhando em cada olhada %s (média %.1f); trabalhos %s; na cabeça %s", nome, trabalhando, media, trabalhos, cargas));
		palco.log(nome + ": pulos com penas " + pulos.size() + " em " + ticks[0] + " ticks " + pulos.stream().limit(6).toList());
		palco.conferir(media >= A_VISTA.get(l.tamanho()), String.format(Locale.ROOT, "%s: em média %.1f galetos trabalhando (combinado: %d)", nome, media, A_VISTA.get(l.tamanho())));
		palco.conferir(trabalhos.size() >= TRABALHOS.get(l.tamanho()), nome + ": trabalhos diferentes numa manhã " + trabalhos);
		palco.conferir(!cargas.isEmpty(), nome + ": leva-se coisa na cabeça de um lugar a outro " + cargas);
		palco.conferir(presos.isEmpty(), nome + ": ninguém dentro de um bloco " + presos.stream().distinct().limit(5).toList());
		palco.conferir(juntos.isEmpty(), nome + ": dois nunca no mesmo lugar " + juntos.stream().limit(5).toList());
		palco.conferir(apagados.isEmpty(), nome + ": o forno em que se trabalha está aceso " + apagados.stream().distinct().toList());
		palco.conferir(pulos.size() <= ticks[0] / 400, nome + ": quase sempre se chega a pé (" + pulos.size() + " pulos)");
		VilaCena.foto(palco, l.ponto(-13, 9, 14), l.ponto(2, 0, -2), nome.replace(' ', '_') + "_largo_dia");
	}

	private static double plano(Vec3 a, Vec3 b) {
		return a.subtract(b).horizontalDistance();
	}

	/** Quem anda na rua com uma pessoa: sempre por perto, sem ficar dentro de nada, na banca ao lado do balcão, e pela porta com ela. */
	private static void pares(Palco palco, Lugar l, String nome) {
		final int[] perto = { 0, 0 }, dentro = { 0 }, ticks = { 0 }, banca = { 0, 0 };
		final Map<UUID, Vec3> antes = new HashMap<>();
		final List<String> pulos = new ArrayList<>(), longe = new ArrayList<>();
		final Set<String> quem = new TreeSet<>(), fotos = new HashSet<>();
		for (int vez = 0; vez < 10; vez++) {
			antes.clear();
			Relogio.acelerar(palco, 120, s -> {
				ticks[0]++;
				for (Par x : AcessoVilas.pares(s.overworld())) {
					final Vec3 aqui = x.galeto().position(), era = antes.put(x.galeto().getUUID(), aqui);
					if (era != null && era.distanceTo(aqui) > PULO)
						pulos.add(retrato(x));
					if (ticks[0] % 20 != 0)
						continue;
					quem.add(retrato(x));
					perto[x.naPorta() || plano(aqui, x.pessoa().position()) < 6 ? 0 : 1]++;
					if (!x.naPorta() && plano(aqui, x.pessoa().position()) >= 6)
						longe.add(retrato(x) + " a " + Math.round(plano(aqui, x.pessoa().position())));
					if (!x.naPorta() && !s.overworld().noBlockCollision(x.galeto(), x.galeto().getBoundingBox().deflate(0.12)))
						dentro[0]++;
					if (x.noBalcao())
						banca[plano(aqui, x.pessoa().position()) < 5 ? 0 : 1]++;
				}
			});
			final List<Par> agora = palco.noServidor(p -> AcessoVilas.pares((ServerLevel) p.level()));
			for (Par x : agora) {
				final String que = x.noBalcao() ? "banca" : x.brincando() ? "brinca" : x.pessoa().sentado() ? "banco" : x.crianca() ? "crianca" : AcessoVilas.parada(x.pessoa()) ? "parada" : "anda";
				if (!x.naPorta() && !fotos.contains(que) && plano(x.galeto().position(), l.ponto(0, 0, 0)) < 40 && plano(x.galeto().position(), x.pessoa().position()) < 4
						&& dupla(palco, x, nome.replace(' ', '_') + "_par_" + que))
					fotos.add(que);
			}
		}
		final long tem = palco.noServidor(p -> AcessoVilas.comGaleto((ServerLevel) p.level()));
		palco.log(nome + ": andam com alguém " + quem + "; pessoas acordadas com galeto agora " + tem + "; fotos " + fotos);
		palco.log(nome + ": pares em " + ticks[0] + " ticks: perto " + perto[0] + ", longe " + perto[1] + " " + longe.stream().distinct().limit(6).toList() + "; pulos " + pulos.size() + " " + pulos.stream().distinct().limit(6).toList()
				+ "; na banca " + banca[0] + ", longe dela " + banca[1]);
		palco.conferir(quem.size() >= PARES.get(l.tamanho()), nome + ": galetos que andam com alguém " + quem.size() + " (combinado: " + PARES.get(l.tamanho()) + ")");
		palco.conferir(perto[1] <= perto[0] / 12, nome + ": quase sempre a menos de seis blocos da pessoa (" + perto[0] + " de " + (perto[0] + perto[1]) + ")");
		palco.conferirIgual(0, dentro[0], nome + ": nenhum deles dentro de um bloco");
		palco.conferir(pulos.size() <= ticks[0] / 100, nome + ": quase nunca chegam de um pulo (" + pulos.size() + ")");
		palco.conferir(banca[0] > 0 && banca[1] <= banca[0] / 10, nome + ": quem ajuda na banca fica ao lado dela (" + banca[0] + " de " + (banca[0] + banca[1]) + ")");
		pegaPega(palco, l, nome);
		pelaPorta(palco, l, nome);
		festa(palco, l, nome);
	}

	private static String retrato(Par x) {
		return x.pessoa().getName().getString() + "+" + x.galeto().especie() + (x.deBanca() ? " (banca)" : x.crianca() ? " (criança)" : "");
	}

	private static List<Par> agora(Palco palco) {
		return palco.noServidor(p -> AcessoVilas.pares((ServerLevel) p.level()));
	}

	/** A criança corre atrás do galeto dela numa roda do largo. */
	private static void pegaPega(Palco palco, Lugar l, String nome) {
		// a roda precisa de um canto vazio do largo, e a criança pode estar no meio de uma conversa: espera a primeira que puder
		Par quem = null;
		for (int i = 0; i < 80 && quem == null; i++) {
			quem = agora(palco).stream().filter(p -> p.crianca() && !p.naPorta() && (p.brincando() || palco.noServidor(q -> AcessoVilas.brincar(p.pessoa())))).findFirst().orElse(null);
			if (quem == null)
				Relogio.acelerar(palco, 40);
		}
		if (quem == null && agora(palco).stream().noneMatch(Par::crianca)) {
			palco.log(nome + ": nenhuma criança na rua com galeto agora");
			return;
		}
		final Par x = quem;
		if (x == null) {
			palco.log(nome + ": crianças " + agora(palco).stream().filter(Par::crianca).map(p -> retrato(p) + " " + palco.noServidor(q -> AcessoVilas.faz(p.pessoa()))).toList());
			palco.conferir(false, nome + ": em 3200 ticks nenhuma criança pôde brincar");
			return;
		}
		palco.log(nome + ": " + retrato(x) + " vai brincar, a " + (int) palco.noServidor(p -> plano(x.pessoa().position(), l.ponto(0, 0, 0))).doubleValue() + " blocos do meio do largo");
		final int[] n = { 0, 0 };
		final double[] volta = { 0, Double.NaN };
		final Vec3 meio = l.ponto(0, 0, 0);
		boolean foto = false;
		for (int vez = 0; vez < 40; vez++) {
			Relogio.acelerar(palco, 20, s -> AcessoVilas.pares(s.overworld()).stream().filter(p -> p.pessoa() == x.pessoa() && p.brincando()).forEach(p -> {
				n[0]++;
				final double rumo = Math.atan2(p.pessoa().getZ() - meio.z, p.pessoa().getX() - meio.x), dele = Math.atan2(p.galeto().getZ() - meio.z, p.galeto().getX() - meio.x);
				if (!Double.isNaN(volta[1]))
					volta[0] += Math.IEEEremainder(rumo - volta[1], 2 * Math.PI);
				volta[1] = rumo;
				if (Math.IEEEremainder(dele - rumo, 2 * Math.PI) > 0)
					n[1]++;
			}));
			if (n[0] == 0 && vez % 5 == 4)
				palco.log(nome + ": ainda a caminho: " + palco.noServidor(p -> x.pessoa().position() + ", " + AcessoVilas.faz(x.pessoa()) + "; " + AcessoVilas.porQueNaoAnda(x.pessoa())));
			if (!foto && n[0] >= 150 && volta[0] > 2 * Math.PI) // a conta para enquanto a câmera se ajeita: primeiro a volta, depois a foto
				foto = dupla(palco, x, nome.replace(' ', '_') + "_par_pega_pega");
		}
		palco.log(String.format(Locale.ROOT, "%s: pega-pega de %s por %d ticks, %.1f voltas, o galeto na frente em %d", nome, retrato(x), n[0], volta[0] / 2 / Math.PI, n[1]));
		palco.conferir(n[0] >= 150 && volta[0] > 2 * Math.PI, nome + ": a criança corre pelo menos uma volta atrás do galeto dela");
		palco.conferir(n[1] > n[0] * 3 / 4, nome + ": e ele vai na frente");
	}

	/** Os dois entram em casa, ela segura a porta para ele, e a porta fecha; depois saem, ele primeiro. */
	private static void pelaPorta(Palco palco, Lugar l, String nome) {
		final Par x = agora(palco).stream().filter(p -> !p.deBanca() && !p.crianca() && !p.naPorta() && !p.brincando()).findFirst().orElse(null);
		if (x == null) {
			palco.log(nome + ": ninguém para levar para casa agora");
			return;
		}
		final Set<BlockPos> portas = new HashSet<>();
		final int[] n = { 0, 0, 0 };
		final Set<UUID> antes = palco.noServidor(p -> AcessoVilas.pares((ServerLevel) p.level()).stream().map(q -> q.galeto().getUUID()).collect(Collectors.toSet()));
		final String[] saiu = { "" }; // quem entrou pode sair outra vez logo depois: olha-se desde já
		final Consumer<MinecraftServer> olhando = s -> AcessoVilas.pares(s.overworld()).stream().filter(p -> !antes.contains(p.galeto().getUUID()) && p.naPorta()).findFirst()
				.ifPresent(p -> saiu[0] = retrato(p));
		palco.fazerNoServidor(p -> AcessoVilas.paraCasa(x.pessoa()));
		for (int vez = 0; vez < 90 && palco.noServidor(p -> !x.pessoa().isRemoved()); vez++)
			Relogio.acelerar(palco, 20, s -> {
				olhando.accept(s);
				if (AcessoVilas.naPorta(x.pessoa()) && !x.pessoa().isRemoved())
					n[0]++;
				AcessoVilas.pares(s.overworld()).stream().filter(p -> p.pessoa() == x.pessoa() && p.naPorta()).forEach(p -> {
					n[1]++;
					BlockPos.betweenClosedStream(p.galeto().getBoundingBox().inflate(1)).filter(b -> s.overworld().getBlockState(b).getBlock() instanceof DoorBlock).forEach(b -> portas.add(b.immutable()));
				});
			});
		// outra pessoa da mesma casa pode vir saindo bem nessa hora: a porta fecha depois dela
		boolean fechou = false;
		for (int vez = 0; vez < 20 && !fechou; vez++) {
			Relogio.acelerar(palco, 10, olhando);
			fechou = palco.noServidor(p -> portas.stream().noneMatch(b -> p.level().getBlockState(b).getBlock() instanceof DoorBlock && p.level().getBlockState(b).getValue(DoorBlock.OPEN)));
		}
		final boolean fechada = fechou;
		palco.log(nome + ": " + retrato(x) + " foi para casa; ela na porta " + n[0] + " ticks, ele " + n[1]);
		palco.conferir(palco.noServidor(p -> x.pessoa().isRemoved() && x.galeto().isRemoved()), nome + ": a pessoa e o galeto dela entraram em casa");
		palco.conferir(n[1] >= 10, nome + ": ele passou pela porta a pé");
		palco.conferir(!portas.isEmpty() && fechada, nome + ": e a porta fechou");
		for (int vez = 0; vez < 100 && saiu[0].isEmpty(); vez++)
			Relogio.acelerar(palco, 20, olhando);
		palco.log(nome + ": saiu de casa com o galeto na frente: " + saiu[0]);
		palco.conferir(!saiu[0].isEmpty(), nome + ": quem sai de casa sai com o galeto");
	}

	/** Uma vitória no largo: os galetos cantam e a gente acena. */
	private static void festa(Palco palco, Lugar l, String nome) {
		palco.fazerNoServidor(p -> AcessoVilas.festejar((ServerLevel) p.level(), l.ponto(0, 0, 0)));
		palco.esperar(30);
		final long acenam = palco.noServidor(p -> AcessoVilas.acordados((ServerLevel) p.level()).stream().filter(PovoEntity::acenando).count());
		palco.conferir(acenam >= 3, nome + ": quem estava no largo acena para quem venceu (" + acenam + ")");
		VilaCena.foto(palco, l.ponto(-9, 5, 10), l.ponto(1, 0, -2), nome.replace(' ', '_') + "_festa");
	}

	/** Uma pessoa e o galeto dela na mesma foto, vistos do lado. */
	private static boolean dupla(Palco palco, Par x, String nome) {
		final Vec3[] meio = { Vec3.ZERO };
		final Vec3 olho = palco.noServidor(p -> {
			final Vec3 a = x.pessoa().position(), b = x.galeto().position();
			meio[0] = a.add(b).scale(0.5).add(0, 0.8, 0);
			final Vec3 linha = plano(a, b) < 0.3 ? x.pessoa().getLookAngle().multiply(1, 0, 1).normalize() : b.subtract(a).multiply(1, 0, 1).normalize();
			for (double longe : new double[] { 4.6, 3.8, 3.2 })
				for (int graus : new int[] { 90, -90, 60, -60, 120, -120, 30, -30, 150, -150 }) {
					final Vec3 de = meio[0].add(linha.yRot((float) Math.toRadians(graus)).scale(longe)).add(0, 0.9, 0);
					if (p.level().noBlockCollision(null, AABB.ofSize(de, 0.8, 0.8, 0.8)) && livre(p, de, a.add(0, 1.4, 0)) && livre(p, de, b.add(0, x.galeto().getBbHeight() * 0.6, 0))
							&& p.level().getEntitiesOfClass(PovoEntity.class, AABB.ofSize(de, 2, 3, 2)).isEmpty())
						return de;
				}
			return null;
		});
		if (olho == null)
			return false;
		VilaCena.olhar(palco, olho, meio[0]);
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.esperar(8);
		final int[] pronto = { 0 };
		palco.esperarAte(120, () -> (pronto[0] = palco.noCliente(mc -> mc.levelRenderer.hasRenderedAllSections()) ? pronto[0] + 1 : 0) >= 5);
		VilaCena.olhar(palco, olho, palco.noServidor(p -> x.pessoa().position().add(x.galeto().position()).scale(0.5).add(0, 0.7, 0)));
		palco.esperar(3);
		palco.foto("vida_" + nome);
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		return true;
	}

	private static boolean livre(ServerPlayer p, Vec3 de, Vec3 ate) {
		return p.level().clip(new ClipContext(de, ate, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
	}

	private static boolean aceso(BlockState s) {
		return !s.hasProperty(BlockStateProperties.LIT) || s.getValue(BlockStateProperties.LIT);
	}

	/** O largo ao anoitecer: as luzes acendem uma por uma, por mão (ou asa) de galeto, e às seis e meia estão todas acesas. */
	private static void tarde(Palco palco, Lugar l, String nome) {
		palco.comando("time set 10950");
		VilaCena.naPraca(palco, l);
		palco.comando("gamerule advance_time true");
		final List<Integer> acesos = new ArrayList<>();
		final Set<String> acendem = new TreeSet<>();
		boolean foto = false;
		int naFoto = -1; // enquanto a foto espera, eles continuam: o que acendeu nesse tempo não é um salto
		while (hora(palco) < 12650) {
			Relogio.acelerar(palco, 20);
			acesos.add(palco.noServidor(p -> AcessoVilas.lampioes((ServerLevel) p.level(), l.praca())[0]));
			final List<DoPoleiro> g = galetos(palco, l).stream().filter(m -> m.faz().equals("lampiao")).toList();
			g.forEach(m -> acendem.add(m.corpo().especie()));
			if (!foto && acesos.getLast() >= 4 && acesos.getLast() <= 9 && g.stream().anyMatch(DoPoleiro::chegou)) {
				palco.comando("gamerule advance_time false");
				final DoPoleiro m = g.stream().filter(DoPoleiro::chegou).findFirst().orElseThrow();
				foto = perto(palco, m.corpo(), m.coisa(), nome.replace(' ', '_') + "_lampiao");
				if (foto)
					VilaCena.foto(palco, l.ponto(-12, 8, 13), l.ponto(1, 0, -1), nome.replace(' ', '_') + "_lampioes_pela_metade");
				palco.comando("gamerule advance_time true");
				naFoto = acesos.size();
			}
		}
		palco.comando("gamerule advance_time false");
		final int todos = palco.noServidor(p -> AcessoVilas.lampioes((ServerLevel) p.level(), l.praca())[1]);
		palco.log(nome + ": lampiões acesos a cada segundo " + acesos.stream().map(String::valueOf).collect(Collectors.joining(" ")) + "; acendem " + acendem);
		int maior = 0;
		for (int i = 1; i < acesos.size(); i++)
			maior = Math.max(maior, i == naFoto ? 0 : acesos.get(i) - acesos.get(i - 1));
		palco.conferirIgual(12, todos, nome + ": o largo tem doze lampiões");
		palco.conferirIgual(todos, acesos.getLast(), nome + ": às seis e meia estão todos acesos");
		palco.conferir(!acendem.isEmpty(), nome + ": há galeto acendendo " + acendem);
		palco.conferir(maior <= 3, nome + ": acendem um por um (o maior salto foi de " + maior + ")");
	}

	private static int hora(Palco palco) {
		return palco.noServidor(p -> (int) (p.level().getDayTime() % 24000));
	}

	/** De noite só fica de pé quem gosta da noite e tem o que fazer. */
	private static void noite(Palco palco, Lugar l, String nome) {
		palco.comando("time set 15000");
		// o relógio pulou: quem estava longe ainda tem o caminho de volta pela frente, na mesma pressa de toda noite
		int levou = 0;
		do {
			Relogio.acelerar(palco, 200);
			levou += 200;
		} while (levou < 1600 && galetos(palco, l).stream().anyMatch(m -> m.faz().isEmpty() && !m.corpo().isDormindo()));
		final List<DoPoleiro> g = galetos(palco, l);
		palco.log(nome + ", 21h, " + levou + " ticks depois: " + g.stream().map(VidaNaVilaCena::retrato).toList());
		palco.conferir(g.stream().filter(m -> !m.faz().isEmpty()).allMatch(m -> br.galetocraft.trabalho.Talentos.varaANoite(m.corpo().especie())), nome + ": de noite só trabalha quem gosta da noite");
		palco.conferir(g.stream().filter(m -> m.faz().isEmpty()).allMatch(m -> m.corpo().isDormindo()), nome + ": e os outros dormem");
		VilaCena.foto(palco, l.ponto(-12, 8, 13), l.ponto(1, 0, -1), nome.replace(' ', '_') + "_largo_noite");
		g.stream().filter(DoPoleiro::chegou).findFirst().ifPresent(m -> perto(palco, m.corpo(), m.coisa(), nome.replace(' ', '_') + "_noite_" + m.faz()));
	}

	/** De manhã apagam os lampiões do mesmo jeito e todo mundo volta ao serviço. */
	private static void amanhece(Palco palco, Lugar l, String nome) {
		palco.comando("time set 23200");
		palco.comando("gamerule advance_time true");
		final List<Integer> acesos = new ArrayList<>();
		for (int i = 0; i < 90; i++) {
			Relogio.acelerar(palco, 20);
			acesos.add(palco.noServidor(p -> AcessoVilas.lampioes((ServerLevel) p.level(), l.praca())[0]));
		}
		palco.log(nome + ": lampiões acesos a cada segundo da manhã " + acesos.stream().map(String::valueOf).collect(Collectors.joining(" ")));
		palco.conferirIgual(0, acesos.getLast(), nome + ": às sete e pouco estão todos apagados");
		Relogio.acelerar(palco, 700);
		palco.comando("gamerule advance_time false");
		final List<DoPoleiro> g = galetos(palco, l);
		palco.log(nome + ", 8h: " + g.stream().map(VidaNaVilaCena::retrato).toList());
		palco.conferir(g.stream().filter(m -> !m.faz().isEmpty()).count() >= A_VISTA.get(l.tamanho()) - 1, nome + ": de manhã voltam todos ao trabalho");
	}

	// ---------------------------------------------------------------- fotos

	/** Um galeto de perto, trabalhando: do lado em que não há parede nem gente na frente. Falso = não há de onde olhar. */
	static boolean perto(Palco palco, GaloEntity quem, @Nullable Vec3 coisa, String nome) {
		final Vec3 olho = palco.noServidor(p -> {
			final Vec3 alvo = quem.position().add(0, quem.getBbHeight() * 0.6, 0);
			final Vec3 frente = coisa == null ? quem.getLookAngle() : coisa.subtract(quem.position()).multiply(1, 0, 1).normalize();
			final List<Vec3> boas = new ArrayList<>();
			for (int graus : new int[] { 70, -70, 100, -100, 45, -45, 130, -130 })
				for (double longe : new double[] { 1.5 + quem.getBbHeight() * 1.5, 1.2 + quem.getBbHeight() }) {
					final Vec3 de = alvo.add(frente.yRot((float) Math.toRadians(graus)).scale(longe + quem.getBbWidth() / 2)).add(0, 0.7, 0);
					final HitResult v = p.level().clip(new ClipContext(de, alvo, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
					if (p.level().noBlockCollision(null, AABB.ofSize(de, 0.8, 0.8, 0.8)) && v.getType() == HitResult.Type.MISS
							&& p.level().getEntitiesOfClass(PovoEntity.class, AABB.ofSize(de, 2, 3, 2)).isEmpty())
						boas.add(de);
				}
			return boas.stream().min(Comparator.comparingInt(boas::indexOf)).orElse(null);
		});
		if (olho == null)
			return false;
		VilaCena.olhar(palco, olho, quem.position().add(0, quem.getBbHeight() * 0.55, 0));
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.esperar(12);
		final int[] pronto = { 0 };
		palco.esperarAte(200, () -> (pronto[0] = palco.noCliente(mc -> mc.levelRenderer.hasRenderedAllSections()) ? pronto[0] + 1 : 0) >= 5);
		palco.esperarAte(90, () -> palco.noServidor(p -> AcessoVilas.bateu((ServerLevel) p.level(), quem)));
		palco.esperar(4);
		palco.foto("vida_" + nome);
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		return true;
	}
}
