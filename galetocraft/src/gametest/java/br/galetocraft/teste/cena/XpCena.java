package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.PartilhaXp;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.galo.Individuo;
import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.jogador.Preferencias;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.meta.Caderneta.Meta;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.XpBando;
import br.galetocraft.texto.Textos;
import com.google.gson.JsonElement;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** De grão em grão (ideia 15): quem ganha XP na vitória e na captura, quem não ganha, o aviso, e o resto do Bando no feno. */
public final class XpCena implements CenaNoJogo {
	/** Tudo o que a Rinha narrou e o que chegou ao chat desde a última limpeza. */
	private static final List<String> LIDO = new CopyOnWriteArrayList<>();
	/** O pulo mais alto que alguém do Bando deu no feno desde a última limpeza (blocos). */
	private static volatile double pulo;
	private static final Map<UUID, Double> CHAO = new HashMap<>();
	private static boolean ouvindo;

	private static void ouvir() {
		if (ouvindo)
			return;
		ouvindo = true;
		ClientReceiveMessageEvents.GAME.register((mensagem, naBarra) -> LIDO.add(mensagem.getString()));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.screen instanceof TelaRinha t)
				for (JsonElement l : t.estado().getAsJsonArray("log"))
					if (!LIDO.contains(l.getAsString()))
						LIDO.add(l.getAsString());
		});
		ServerTickEvents.END_SERVER_TICK.register(s -> s.getPlayerList().getPlayers().forEach(p -> plateia(p)
				.forEach(g -> pulo = Math.max(pulo, g.getY() - CHAO.computeIfAbsent(g.getUUID(), id -> g.getY())))));
	}

	@Override
	public void rodar(Palco palco) {
		ouvir();
		palco.comando("clear @p"); // com uma Pena na mochila, o vencido esperaria tonto pela última Pena: isso é da cena Captura
		vitoria(palco);
		palco.limpar();
		preferenciaDesligada(palco);
		palco.limpar();
		capturaNaRinha(palco);
		palco.limpar();
		capturaNoMundo(palco);
		palco.limpar();
		quemNaoPaga(palco);
		palco.limpar();
		trioPagaOsTres(palco);
		palco.limpar();
		cincoGrandes(palco);
		palco.limpar();
		terrenoTorto(palco);
	}

	// ---------------------------------------------------------------- o que olhar

	private static List<GaloEntity> plateia(ServerPlayer p) {
		return Palco.galetos(p).stream().filter(g -> g.papel() == Papel.PLATEIA).toList();
	}

	private static List<String> especies(Palco palco) {
		return palco.noServidor(p -> plateia(p).stream().map(GaloEntity::especie).sorted().toList());
	}

	private static Map<UUID, Long> xps(Palco palco) {
		return palco.noServidor(p -> {
			final Map<UUID, Long> m = new HashMap<>();
			final EquipeTreinador eq = EquipeTreinador.de(p);
			Stream.concat(eq.equipe().stream(), eq.reservas().stream()).forEach(g -> m.put(g.id(), g.individuo().xp()));
			return m;
		});
	}

	/** Quanto cada um destes ganhou desde aquela hora, na ordem pedida. */
	private static List<Long> ganhos(Palco palco, Map<UUID, Long> antes, List<UUID> quem) {
		final Map<UUID, Long> agora = xps(palco);
		return quem.stream().map(id -> agora.get(id) - antes.get(id)).toList();
	}

	private static void leu(Palco palco, String oQue, String chave, Object... args) {
		final String texto = palco.noServidor(p -> Textos.em(p, chave, args));
		palco.conferir(LIDO.contains(texto), oQue + ": \"" + texto + "\"");
	}

	private static void naoLeu(Palco palco, String oQue, String chave, Object... args) {
		final String texto = palco.noServidor(p -> Textos.em(p, chave, args));
		palco.conferir(!LIDO.contains(texto), oQue);
	}

	private static String nome(String especie) {
		return DadosGaletocraft.get().especie(especie).nome();
	}

	private static long vitoriaContra(String especie, int nivel, int maior) {
		return XpBando.vitoria(DadosGaletocraft.get().especie(especie), nivel, maior);
	}

	private static long capturaDe(String especie, int nivel, int maior, boolean nova) {
		return XpBando.captura(DadosGaletocraft.get().especie(especie), nivel, maior, nova);
	}

	/** Ninguém dentro de ninguém, ninguém na frente da luta, e ninguém que se possa desafiar, capturar ou empurrar. */
	private static void bemSentados(Palco palco, String quando) {
		palco.conferirIgual("", palco.noServidor(p -> {
			final StringBuilder ruim = new StringBuilder();
			final List<GaloEntity> deles = plateia(p);
			final List<Entity> galinhas = p.level().getEntities(p, p.getBoundingBox().inflate(40), e -> e.getTags().contains("galetocraft_torcida"));
			final List<GaloEntity> luta = Palco.galetos(p).stream().filter(GaloEntity::emRinha).toList();
			final Vec3 olho = p.getEyePosition();
			for (GaloEntity g : deles) {
				final AABB corpo = g.getBoundingBox();
				for (Entity e : galinhas)
					if (corpo.intersects(e.getBoundingBox()))
						ruim.append(g.especie()).append(" em cima de galinha; ");
				for (GaloEntity o : deles)
					if (o != g && corpo.intersects(o.getBoundingBox()))
						ruim.append(g.especie()).append(" em cima de ").append(o.especie()).append("; ");
				for (GaloEntity l : luta)
					if (corpo.intersects(l.getBoundingBox()) || corpo.clip(olho, l.getBoundingBox().getCenter()).isPresent())
						ruim.append(g.especie()).append(" tapa a luta; ");
				if (g.desafiavel() || g.capturavel() || g.isPushable() || !g.isNoAi() || !g.isInvulnerable())
					ruim.append(g.especie()).append(" solto; ");
			}
			return ruim.toString();
		}), quando + ": todos bem sentados");
	}

	private static void nadaSobrou(Palco palco, String quando) {
		palco.conferir(palco.esperarAte(260, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p))), quando + ": a cena acaba");
		palco.esperar(3);
		palco.conferirIgual(0L, palco.noServidor(p -> (long) p.level().getEntities(p, p.getBoundingBox().inflate(60), e -> e.getTags().contains("galetocraft_torcida")
				|| e.getTags().contains("galetocraft_arena") || e instanceof GaloEntity g && !g.selvagem()).size()), quando + ": a arena leva a plateia embora");
	}

	/** Na Rinha acelerada a vez do jogador chega com a faixa "VS" ainda na tela: a foto espera ela sair. */
	private static void fotoDaLuta(Palco palco, String nome) {
		palco.esperar(50);
		palco.foto(nome);
	}

	private static void novaLeitura() {
		LIDO.clear();
		CHAO.clear();
		pulo = 0;
	}

	private static void feita(Palco palco, Meta meta) {
		palco.noServidor(p -> {
			final AdvancementHolder a = p.level().getServer().getAdvancements().get(GaletocraftMod.id("caderneta/" + meta.id()));
			if (a == null)
				palco.log("sem a caderneta nesta cópia: a meta " + meta.id() + " não foi conferida");
			else
				palco.conferir(p.getAdvancements().getOrStartProgress(a).isDone(), "caderneta: " + meta.id());
			return null;
		});
	}

	// ---------------------------------------------------------------- vitória

	/** Um luta, dois esperam na lista, um grande e um pequeno assistem, e o sexto está no Plantel. */
	private void vitoria(Palco palco) {
		final List<UUID> ids = palco.bando("pirococo:20", "taturico:12", "cocorrego:14", "cocorak:3", "vagalo:2", "espinhoco:10");
		novaLeitura();
		palco.fazerNoServidor(p -> new br.galetocraft.rinha.Torcida(0).salvar(p)); // cheia de outra cena, ela não teria o que comemorar
		final Map<UUID, Long> antes = xps(palco);
		palco.conferir(LutaDeTeste.contraIndomado(palco, "carangoco:12"), "a Rinha abre");
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual(List.of("cocorak", "vagalo"), especies(palco), "quem ficou fora da lista assiste do feno");
		bemSentados(palco, "no mato");
		fotoDaLuta(palco, "1_mato_na_rinha");
		palco.fazerNoServidor(p -> p.setHealth(p.getMaxHealth()));
		LutaDeTeste.ateOFim(palco, true);
		palco.conferir(pulo > 0.4, String.format(Locale.ROOT, "pulam quando a Torcida vibra (%.2f)", pulo));
		final long cheia = vitoriaContra("carangoco", 12, 20), metade = PartilhaXp.parte(cheia, 0.5);
		palco.conferirIgual(List.of(cheia, metade, metade, metade, metade, 0L), ganhos(palco, antes, ids), "vitória: 100% para quem lutou, 50% para o resto do Bando, nada para o Plantel");
		leu(palco, "a linha de quem lutou", "xp.lutou", cheia);
		leu(palco, "a linha do Bando", "xp.assistiu", metade);
		final int nCocorak = Regras.nivelPorXp(DadosGaletocraft.get(), antes.get(ids.get(3)) + metade), nVagalo = Regras.nivelPorXp(DadosGaletocraft.get(), antes.get(ids.get(4)) + metade);
		palco.conferir(nCocorak > 3 && nVagalo > 2, "os dois novatos subiram assistindo");
		final String subiram = palco.noServidor(p -> Textos.em(p, "xp.nome_e_nivel", nome("cocorak"), nCocorak) + " · " + Textos.em(p, "xp.nome_e_nivel", nome("vagalo"), nVagalo));
		leu(palco, "quem subiu aparece pelo nome", "xp.subiram", subiram);
		palco.conferirIgual(4L, LIDO.stream().filter(l -> l.contains("XP") || l.equals(palco.noServidor(p -> Textos.em(p, "xp.subiram", subiram)))).count(),
				"aviso curto: três linhas na Rinha e o resumo no chat");
		LIDO.stream().filter(l -> l.contains("XP") || l.contains("·")).forEach(l -> palco.log("  " + l));
		for (int i = 0; i < 6; i++) {
			palco.foto("2_mato_canto_" + i);
			palco.esperar(6);
		}
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.esperar(40);
		palco.foto("3_mato_despedida");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		nadaSobrou(palco, "vitória");
		feita(palco, Meta.RINHA);
	}

	private void preferenciaDesligada(Palco palco) {
		palco.fazerNoServidor(p -> p.setAttached(Preferencias.TIPO, Map.of(Preferencias.DIVIDIR_XP, false)));
		final List<UUID> ids = palco.bando("pirococo:20", "taturico:12", "cocorrego:14", "libeloco:3", "axococo:4");
		novaLeitura();
		final Map<UUID, Long> antes = xps(palco);
		palco.conferir(LutaDeTeste.contraIndomado(palco, "carangoco:12"), "a Rinha abre");
		LutaDeTeste.suaVez(palco);
		LutaDeTeste.acelerar(palco, true);
		palco.conferirIgual(List.of("axococo", "libeloco"), especies(palco), "com a divisão desligada eles assistem do mesmo jeito");
		LutaDeTeste.ateOFim(palco, true);
		final long cheia = vitoriaContra("carangoco", 12, 20);
		palco.conferirIgual(List.of(cheia, 0L, 0L, 0L, 0L), ganhos(palco, antes, ids), "divisão desligada: só quem lutou");
		naoLeu(palco, "e o Bando não é avisado de nada", "xp.assistiu", PartilhaXp.parte(cheia, 0.5));
		nadaSobrou(palco, "divisão desligada");
		palco.fazerNoServidor(p -> p.removeAttached(Preferencias.TIPO));
	}

	// ---------------------------------------------------------------- captura

	private static void penaNaMao(Palco palco) {
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.getInventory().add(new ItemStack(ModItens.PENA_CAPTURA));
			p.setAttached(Descobertas.TIPO, Descobertas.VAZIA);
		});
	}

	private void capturaNaRinha(Palco palco) {
		penaNaMao(palco);
		for (boolean nova : new boolean[] { true, false }) {
			final List<UUID> ids = palco.bando("renacoco:30", "taturico:12", "cocorrego:14", "axococo:8");
			novaLeitura();
			final Map<UUID, Long> antes = xps(palco);
			palco.conferir(LutaDeTeste.contraIndomado(palco, "carangoco:12"), "a Rinha abre");
			LutaDeTeste.suaVez(palco);
			LutaDeTeste.acelerar(palco, true);
			palco.conferir(PenaNoPalco.pegarNaRinha(palco), "a Pena pega no meio da Rinha");
			palco.esperar(3);
			final String quando = nova ? "captura de espécie nova na Rinha" : "captura repetida na Rinha";
			final long cheia = capturaDe("carangoco", 12, 30, nova), metade = PartilhaXp.parte(cheia, 0.5);
			palco.conferirIgual(List.of(cheia, metade, metade, metade), ganhos(palco, antes, ids), quando);
			leu(palco, quando, nova ? "xp.lutou_especie_nova" : "xp.lutou_captura", cheia);
			leu(palco, quando, "xp.assistiu", metade);
			palco.conferirIgual("5 no Bando, XP " + DadosGaletocraft.get().xpTotal(12), palco.noServidor(p -> {
				final List<EquipeTreinador.Guardado> b = EquipeTreinador.de(p).equipe();
				return b.size() + " no Bando, XP " + b.getLast().individuo().xp();
			}), quando + ": o recém-capturado não ganha");
			nadaSobrou(palco, quando);
			palco.limpar();
		}
	}

	/** Um indomado a cinco blocos e a Pena nele. */
	private static void capturarNoMundo(Palco palco, String especieENivel) {
		final String[] g = especieENivel.split(":");
		palco.comando("kill @e[type=!player]");
		palco.comando("tp @p 0.5 -60 0.5 0 15");
		palco.comando(String.format(Locale.ROOT, "summon galetocraft:%s 0.5 -60 5 {Rotation:[180f,0f],NoAI:1b}", g[0]));
		palco.esperar(5);
		final UUID alvo = palco.noServidor(p -> {
			final GaloEntity a = LutaDeTeste.indomados(p).get(0);
			a.definirIndividuo(Individuo.novo(DadosGaletocraft.get().especie(g[0]), p.getRandom(), Integer.parseInt(g[1])));
			return a.getUUID();
		});
		palco.conferir(PenaNoPalco.usar(palco, alvo, true) && palco.noServidor(p -> RinhaNoPalco.achar(p, alvo) == null), "a Pena pega " + especieENivel);
	}

	private void capturaNoMundo(Palco palco) {
		penaNaMao(palco);
		// o fraco na frente: ganha o cheio, mas a conta usa o mais forte do Bando (sem bônus de azarão)
		List<UUID> ids = palco.bando("vagalo:5", "renacoco:50", "taturico:12");
		novaLeitura();
		Map<UUID, Long> antes = xps(palco);
		capturarNoMundo(palco, "carangoco:47");
		long cheia = vitoriaContra("carangoco", 47, 50), metade = PartilhaXp.parte(cheia, 0.5);
		palco.conferirIgual(List.of(cheia, metade, metade), ganhos(palco, antes, ids), "espécie nova no mundo: o primeiro do Bando leva uma vitória, o resto a metade");
		palco.conferirIgual(DadosGaletocraft.get().xpTotal(47), palco.noServidor(p -> EquipeTreinador.de(p).equipe().getLast().individuo().xp()), "o recém-capturado não ganha");
		leu(palco, "espécie nova", "xp.ganhou_especie_nova", nome("vagalo"), cheia);
		leu(palco, "o Bando", "xp.assistiu", metade);
		palco.foto("4_captura_nova_chat");
		LIDO.forEach(l -> palco.log("  " + l));

		ids = palco.bando("vagalo:50", "taturico:49");
		novaLeitura();
		antes = xps(palco);
		capturarNoMundo(palco, "carangoco:47");
		cheia = capturaDe("carangoco", 47, 50, false);
		palco.conferirIgual(List.of(cheia, PartilhaXp.parte(cheia, 0.5)), ganhos(palco, antes, ids), "repetida no mundo: um quarto, pelo nível dele");
		leu(palco, "repetida", "xp.ganhou_captura", nome("vagalo"), cheia);
		palco.conferirIgual(3, LIDO.size(), "aviso curto: a captura e duas linhas de XP " + LIDO);

		// o primeiro no nível máximo não ganha nem é avisado; o resto continua ganhando
		ids = palco.bando("vagalo:100", "taturico:30");
		novaLeitura();
		antes = xps(palco);
		capturarNoMundo(palco, "carangoco:97");
		metade = PartilhaXp.parte(capturaDe("carangoco", 97, 100, false), 0.5);
		palco.conferirIgual(List.of(0L, metade), ganhos(palco, antes, ids), "nível 100 não ganha");
		palco.conferir(LIDO.stream().noneMatch(l -> l.startsWith(nome("vagalo"))), "nem é avisado");

		// Bando vazio: a primeira captura de todas não tem a quem ensinar
		palco.bando();
		novaLeitura();
		capturarNoMundo(palco, "taturico:5");
		palco.conferirIgual(1, LIDO.size(), "Bando vazio: captura sem XP para ninguém");

		// a porta que as outras partes usam
		ids = palco.bando("taturico:5", "axococo:5");
		novaLeitura();
		antes = xps(palco);
		final UUID quem = ids.get(1);
		palco.fazerNoServidor(p -> {
			XpBando.dar(p, quem, 2000);
			XpBando.dar(p, UUID.randomUUID(), 2000);
			XpBando.dar(p, quem, 0);
		});
		palco.esperar(3);
		palco.conferirIgual(List.of(0L, 2000L), ganhos(palco, antes, ids), "XpBando.dar: só a quem se deu");
		final int nivel = Regras.nivelPorXp(DadosGaletocraft.get(), antes.get(quem) + 2000);
		leu(palco, "XpBando.dar avisa", "xp.ganhou", nome("axococo"), 2000);
		leu(palco, "e diz a que nível chegou", "xp.subiu", nome("axococo"), nivel);
		palco.foto("5_xp_dada_chat");
	}

	// ---------------------------------------------------------------- o trio, e quem não paga

	/** Quem traz três (Mestre, cadeira, espantalho) paga os três, e não só o último a cair. */
	private void trioPagaOsTres(Palco palco) {
		final List<UUID> ids = palco.bando("renacoco:30", "taturico:12", "cocorrego:14", "axococo:8");
		novaLeitura();
		final Map<UUID, Long> antes = xps(palco);
		palco.comando("tp @p 0.5 -60 -4 0 10");
		palco.esperar(3);
		palco.conferir(palco.noServidor(p -> GerenciadorRinhas.iniciar(p, new Desafio(Desafio.Tipo.GALISTA, "Tonho da Feira", "Tonho",
				Stream.of("frankoco:10", "carangoco:12", "taturico:8").map(g -> Palco.galeto(g, p.getRandom())).toList()).em(p.position().add(0, 0, 8)), null)),
				"a Rinha contra três começa");
		palco.esperarAte(60, () -> palco.tela().equals("TelaRinha"));
		LutaDeTeste.suaVez(palco);
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.ateOFim(palco, true);
		final long cheia = vitoriaContra("frankoco", 10, 30) + vitoriaContra("carangoco", 12, 30) + vitoriaContra("taturico", 8, 30), metade = PartilhaXp.parte(cheia, 0.5);
		palco.conferirIgual(List.of(cheia, metade, metade, metade), ganhos(palco, antes, ids), "o trio paga os três: " + cheia);
		leu(palco, "a linha de quem lutou", "xp.lutou", cheia);
		final List<String> golpes = palco.noServidor(p -> Aprendizado.get().porNivel(DadosGaletocraft.get().especie("axococo").numero()).stream()
				.filter(g -> g.nivel() > 8 && g.nivel() <= EquipeTreinador.de(p).achar(ids.get(3)).individuo().nivel())
				.map(g -> Textos.em(p, "xp.aprendeu", nome("axococo"), g.nome(Textos.Lingua.de(p)))).toList());
		palco.conferirIgual(List.of(), LIDO.stream().filter(golpes::contains).toList(), "o golpe novo de quem assistiu espera a cena do fim: " + golpes);
		nadaSobrou(palco, "trio");
		palco.conferir(!golpes.isEmpty() && LIDO.containsAll(golpes), "e chega ao chat depois dela");
	}

	private static Desafio galista(ServerPlayer p) {
		return new Desafio(Desafio.Tipo.GALISTA, "Tonho da Feira", "Tonho", List.of(Palco.galeto("frankoco:10", p.getRandom()))).em(p.position().add(0, 0, 8));
	}

	private void quemNaoPaga(Palco palco) {
		for (boolean nivelFixo : new boolean[] { false, true }) {
			final String quando = nivelFixo ? "Rinha de nível fixo" : "desafio sem XP";
			final List<UUID> ids = palco.bando("renacoco:20", "taturico:12", "cocorrego:14", "axococo:8");
			novaLeitura();
			final Map<UUID, Long> antes = xps(palco);
			palco.comando("tp @p 0.5 -60 -4 0 10");
			palco.esperar(3);
			palco.conferir(palco.noServidor(p -> GerenciadorRinhas.iniciar(p, nivelFixo ? galista(p).noNivel(15) : galista(p).semXp(), null)), quando + " começa");
			palco.esperarAte(60, () -> palco.tela().equals("TelaRinha"));
			LutaDeTeste.suaVez(palco);
			LutaDeTeste.acelerar(palco, true);
			palco.conferirIgual(List.of("axococo"), especies(palco), quando + ": o Bando assiste assim mesmo");
			LutaDeTeste.ateOFim(palco, true);
			palco.conferirIgual(List.of(0L, 0L, 0L, 0L), ganhos(palco, antes, ids), quando + ": ninguém ganha");
			palco.conferir(LIDO.stream().noneMatch(l -> l.contains("XP")), quando + ": ninguém é avisado de XP");
			nadaSobrou(palco, quando);
		}
	}

	// ---------------------------------------------------------------- a arquibancada cheia

	/** Quem luta veio do Plantel: o Bando inteiro assiste, e são os cinco maiores. Contra gente, cada um do seu lado. */
	private void cincoGrandes(Palco palco) {
		final List<UUID> ids = palco.bando("cocorak:10", "cocorvolt:10", "quetzalcoco:10", "pirococo:10", "cocorrego:10", "renacoco:20", "taturico:12", "axococo:12");
		novaLeitura();
		final Map<UUID, Long> antes = xps(palco);
		palco.comando("tp @p 0.5 -60 -4 0 10");
		palco.fazerNoServidor(p -> p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(60)).forEach(Entity::discard));
		palco.comando("execute as @p at @p run galetos mestre braseiro");
		palco.esperar(10);
		palco.conferir(palco.noServidor(p -> GerenciadorRinhas.iniciar(p, galista(p).com(p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(20)).get(0)),
				ids.subList(5, 8))), "Rinha com três do Plantel");
		palco.esperarAte(60, () -> palco.tela().equals("TelaRinha"));
		LutaDeTeste.suaVez(palco);
		final List<String> vieram = especies(palco);
		palco.log("couberam " + vieram);
		palco.conferir(vieram.size() >= 4, "os grandes cabem de pé ao lado do feno (" + vieram.size() + " de 5)");
		bemSentados(palco, "cinco grandes");
		fotoDaLuta(palco, "6_grandes_na_rinha");
		LutaDeTeste.ateOFim(palco, true);
		final long cheia = vitoriaContra("frankoco", 10, 20), metade = PartilhaXp.parte(cheia, 0.5);
		palco.conferirIgual(List.of(metade, metade, metade, metade, metade, cheia, 0L, 0L), ganhos(palco, antes, ids),
				"do Plantel só ganha quem entrou em campo; o Bando inteiro assistiu");
		palco.esperar(12);
		palco.foto("7_grandes_canto");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.esperar(18);
		palco.foto("8_grandes_canto");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		nadaSobrou(palco, "cinco grandes");
		palco.fazerNoServidor(p -> p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(60)).forEach(Entity::discard));

		// os mesmos cinco no mato: três lutam e dois ficam de fora
		palco.limpar();
		palco.bando("taturico:20", "axococo:12", "libeloco:12", "cocorak:10", "cocorvolt:10");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "vagalo:12"), "a Rinha abre");
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual(List.of("cocorak", "cocorvolt"), especies(palco), "os dois maiores assistem no mato");
		bemSentados(palco, "dois grandes no mato");
		fotoDaLuta(palco, "9_grandes_no_mato");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		nadaSobrou(palco, "fuga");
	}

	/** Em cima de um morro estreito não há arquibancada: ninguém assiste, mas a XP é a mesma. */
	private void terrenoTorto(Palco palco) {
		palco.comando("fill -3 -40 -5 5 -40 6 minecraft:stone");
		final List<UUID> ids = palco.bando("pirococo:20", "taturico:12", "cocorrego:14", "cocorak:9", "vagalo:9");
		novaLeitura();
		final Map<UUID, Long> antes = xps(palco);
		palco.comando("tp @p 0.5 -39 -4 0 10");
		palco.comando("summon galetocraft:carangoco 0.5 -39 4 {Rotation:[180f,0f],NoAI:1b}");
		palco.esperar(10);
		palco.fazerNoServidor(p -> LutaDeTeste.indomados(p).forEach(e -> e.definirIndividuo(Individuo.novo(DadosGaletocraft.get().especie("carangoco"), p.getRandom(), 12))));
		palco.conferir(LutaDeTeste.lancar(palco), "a Rinha abre no alto do morro");
		LutaDeTeste.suaVez(palco);
		LutaDeTeste.acelerar(palco, true);
		palco.conferirIgual(List.of(), especies(palco), "sem arquibancada, sem plateia");
		fotoDaLuta(palco, "10_morro");
		LutaDeTeste.ateOFim(palco, true);
		final long cheia = vitoriaContra("carangoco", 12, 20), metade = PartilhaXp.parte(cheia, 0.5);
		palco.conferirIgual(new ArrayList<>(List.of(cheia, metade, metade, metade, metade)), new ArrayList<>(ganhos(palco, antes, ids)), "a XP não depende do feno");
		nadaSobrou(palco, "morro");
		palco.comando("fill -3 -40 -5 5 -40 6 minecraft:air");
	}
}
