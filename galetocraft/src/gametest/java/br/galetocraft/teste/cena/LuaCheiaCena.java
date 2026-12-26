package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.evento.Vespera;
import br.galetocraft.mundo.LuaCheia;
import br.galetocraft.mundo.PenaDourada;
import br.galetocraft.registro.ModEntidades;
import br.galetocraft.registro.ModRegras;
import br.galetocraft.teste.Ouvido;
import br.galetocraft.teste.mixin.ChatAcesso;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.AcessoVilas;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Povos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/**
 * A lua cheia, no jogo de verdade: o aviso ao entardecer, uma vez só; os galetos da noite em dobro e a pena dourada em 1 de cada 50; quem
 * canta para a lua; a lanterna de cada povo; e a vila acordada até tarde, contra uma noite comum.
 * GALETO_LUA=aviso,contas,canta,lanternas,vila roda só algumas partes; GALETO_ESTILO escolhe a vila.
 */
public final class LuaCheiaCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_LUA", "").split(","));
	private static final String ESTILO = System.getenv().getOrDefault("GALETO_ESTILO", "kassena");
	/** O dia 8 tem lua cheia; o dia 12, lua nova. */
	private static final long CHEIA = 8 * 24_000L, NOVA = 12 * 24_000L;
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule minecraft:advance_time false");
		palco.limpar();
		parte("aviso", this::aviso);
		parte("contas", this::contas);
		parte("canta", this::canta);
		parte("lanternas", this::lanternas);
		parte("vila", this::vila);
		palco.comando("gamerule minecraft:advance_time true");
		palco.limpar();
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.limpar();
		palco.fazerNoServidor(p -> LuaCheia.testeEsquecer(p.level()));
		acao.run();
	}

	private void hora(long dia, long hora) {
		palco.fazerNoServidor(p -> p.level().setDayTime(dia + hora));
		palco.esperar(4);
	}

	private int naConversa(String frase) {
		return palco.noCliente(mc -> (int) ((ChatAcesso) mc.gui.getChat()).galetocraft$linhas().stream().filter(m -> m.content().getString().contains(frase)).count());
	}

	private void aviso() {
		final String frase = Textos.s("lua.cheia");
		palco.fazerNoCliente(mc -> mc.gui.getChat().clearMessages(true));
		hora(NOVA, 11_600);
		palco.esperar(210);
		palco.conferirIgual(0, naConversa(frase), "com lua nova, nada");
		hora(CHEIA, 9_000);
		palco.esperar(210);
		palco.conferirIgual(0, naConversa(frase), "de tarde ainda não");
		palco.conferir(palco.noServidor(p -> LuaCheia.hoje(p.level()) && !LuaCheia.agora(p.level())), "hoje é dia de lua cheia, mas ainda há sol");
		palco.conferir(palco.noServidor(p -> Vespera.agora(p.level()).stream().anyMatch(n -> n.chave().equals("lua.hoje"))), "e a vila comenta");
		hora(CHEIA, 11_600);
		palco.esperar(210);
		palco.conferirIgual(1, naConversa(frase), "ao entardecer, uma linha");
		palco.esperar(210);
		hora(CHEIA, 13_000);
		palco.esperar(210);
		palco.conferirIgual(1, naConversa(frase), "e uma só");
		hora(CHEIA - 24_000, 5_000);
		palco.conferir(palco.noServidor(p -> LuaCheia.amanha(p.level()) && Vespera.agora(p.level()).stream().anyMatch(n -> n.chave().equals("lua.amanha"))), "na véspera a vila já sabe");
		palco.fazerNoServidor(p -> p.level().getGameRules().set(ModRegras.EVENTOS, false, p.level().getServer()));
		hora(CHEIA, 14_000);
		palco.conferir(palco.noServidor(p -> !LuaCheia.agora(p.level()) && Vespera.agora(p.level()).isEmpty()), "com a regra do mundo desligada, é uma noite comum");
		palco.fazerNoServidor(p -> p.level().getGameRules().set(ModRegras.EVENTOS, true, p.level().getServer()));
	}

	private void contas() {
		hora(CHEIA, 14_000);
		palco.conferirIgual(Map.of("vagalo", 2, "cabacoco", 2, "sirenoco", 2, "taturico", 1, "pirococo", 1), palco.noServidor(p -> {
			final Map<String, Integer> m = new TreeMap<>();
			for (String e : List.of("vagalo", "cabacoco", "sirenoco", "taturico", "pirococo"))
				m.put(e, LuaCheia.vezes(p.level(), e));
			return m;
		}), "os três da noite vêm em dobro, e só eles");
		palco.conferirIgual(50, palco.noServidor(p -> LuaCheia.penaDourada(p.level())), "pena dourada: 1 em 50");
		hora(CHEIA, 23_600);
		palco.conferirIgual(List.of(1, PenaDourada.N.umEm()), palco.noServidor(p -> List.of(LuaCheia.vezes(p.level(), "vagalo"), LuaCheia.penaDourada(p.level()))), "o sol nasce, e tudo volta ao que era");
		hora(NOVA, 14_000);
		palco.conferirIgual(1, palco.noServidor(p -> LuaCheia.vezes(p.level(), "vagalo")), "na lua nova, também");
		// e de verdade, no nascimento: 3.000 nascem numa noite destas
		hora(CHEIA, 14_000);
		final int[] douradas = palco.noServidor(p -> {
			final int[] n = new int[2];
			for (int i = 0; i < 3000; i++) {
				final GaloEntity g = ModEntidades.VAGALO.create(p.level(), EntitySpawnReason.NATURAL);
				g.finalizeSpawn(p.level(), p.level().getCurrentDifficultyAt(p.blockPosition()), EntitySpawnReason.NATURAL, null);
				if (g.individuo().penaDourada())
					n[0]++;
				n[1]++;
			}
			return n;
		});
		palco.conferir(douradas[0] >= 35 && douradas[0] <= 90, "de " + douradas[1] + " que nascem, " + douradas[0] + " têm pena dourada (o esperado é 60)");
	}

	private void canta() {
		hora(CHEIA, 14_000);
		for (int i = 0; i < 3; i++)
			RinhaNoPalco.indomado(palco, "vagalo:12", 4 + i * 3, 8);
		Ouvido.SONS.clear();
		Relogio.acelerar(palco, 2400);
		palco.esperar(4);
		final long cheia = Ouvido.SONS.stream().filter(s -> s.nome().equals("voz.canto")).count();
		palco.comando("time set " + (NOVA + 14_000));
		palco.esperar(4);
		Ouvido.SONS.clear();
		Relogio.acelerar(palco, 2400);
		palco.esperar(4);
		final long nova = Ouvido.SONS.stream().filter(s -> s.nome().equals("voz.canto")).count();
		palco.conferir(cheia >= 3 && cheia > nova, "em dois minutos, três Vagalós cantam " + cheia + " vezes na lua cheia e " + nova + " na lua nova");
		palco.semNinguem();
	}

	/** Uma pessoa de cada povo, à noite, com a sua lanterna. */
	private void lanternas() {
		Vitrines.montar(palco, null);
		hora(CHEIA, 15_000);
		final List<PovoDoMundo> povos = Povos.todos();
		palco.fazerNoServidor(p -> {
			final ServerLevel m = p.level();
			for (int i = 0; i <= povos.size(); i++) {
				final Vec3 onde = new Vec3(8.4 - i * 2.4, Vitrines.CHAO, 6);
				final PovoEntity g = Vitrines.gente(m, Oficio.MORADOR, 3, onde, 180);
				if (i < povos.size()) {
					final PovoDoMundo povo = povos.get(i);
					g.definir(AcessoVilas.gente(povo, Oficio.MORADOR).get(i % 3));
				}
				g.deLanterna(true);
				// e uma criança de cada povo, um pouco à frente
				if (i < povos.size()) {
					final PovoDoMundo povo = povos.get(i);
					final var crianca = AcessoVilas.gente(povo, Oficio.MORADOR).stream().filter(x -> crianca(povo, x.cara())).findFirst().orElse(null);
					if (crianca != null) {
						final PovoEntity c = Vitrines.gente(m, Oficio.MORADOR, 3, onde.add(1.1, 0, -1.6), 180);
						c.definir(crianca);
						c.deLanterna(true);
					}
				}
			}
		});
		palco.esperar(30);
		palco.contexto.getInput().resizeWindow(1920, 1080);
		palco.comando("gamemode spectator @p");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		Vitrines.olhar(palco, new Vec3(1.2, Vitrines.CHAO + 1.1, 5.4), 11.5, 0, 0.9);
		palco.foto("lanternas_todos");
		for (int i = 0; i <= povos.size(); i++) {
			Vitrines.olhar(palco, new Vec3(8.6 - i * 2.4, Vitrines.CHAO + 1.0, 5.6), 3.6, 24, 0.5);
			palco.foto("lanterna_" + (i < povos.size() ? povos.get(i).id() : "de_sempre"));
		}
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.comando("gamemode survival @p");
		final long acesas = palco.noServidor(p -> p.level().getEntitiesOfClass(PovoEntity.class, p.getBoundingBox().inflate(40), PovoEntity::deLanterna).size());
		palco.conferir(acesas >= povos.size() + 1, acesas + " pessoas de lanterna");
		palco.semNinguem();
	}

	private static boolean crianca(PovoDoMundo povo, String cara) {
		return povo.gente().stream().anyMatch(c -> c.cara().equals(cara) && c.crianca());
	}

	/** A mesma vila às dez da noite, com lua nova e com lua cheia. */
	private void vila() {
		final VilaCena.Lugar l = VilaCena.erguer(palco, "vila", ESTILO, 1200, 40);
		VilaCena.naPraca(palco, l);
		final int[] nova = noite(l, NOVA, "nova"), cheia = noite(l, CHEIA, "cheia");
		palco.log(String.format(Locale.ROOT, "às 21h30: lua nova, %d na rua e %d de lanterna; lua cheia, %d na rua e %d de lanterna", nova[0], nova[1], cheia[0], cheia[1]));
		palco.conferirIgual(0, nova[1], "numa noite comum ninguém leva lanterna");
		palco.conferir(cheia[0] > nova[0], "na lua cheia há mais gente na rua");
		palco.conferir(cheia[1] >= cheia[0] / 3 && cheia[1] >= 2, "e muita gente de lanterna");
		// de madrugada, até na lua cheia, a vila dorme
		palco.comando("gamerule minecraft:advance_time true");
		Relogio.acelerar(palco, 5200);
		palco.comando("gamerule minecraft:advance_time false");
		palco.log("às " + palco.noServidor(p -> p.level().getDayTime() % 24_000) + " há " + acordados().size() + " na rua");
		palco.conferirIgual(0, acordados().size(), "às três da manhã todos já foram dormir");
	}

	private List<PovoEntity> acordados() {
		return palco.noServidor(p -> AcessoVilas.acordados(p.level()));
	}

	/** Do fim da tarde até as 21h30 desta noite. Devolve {quantos na rua, quantos de lanterna}. */
	private int[] noite(VilaCena.Lugar l, long dia, String nome) {
		palco.fazerNoServidor(p -> p.level().setDayTime(dia + 11_000));
		palco.comando("gamerule minecraft:advance_time true");
		Relogio.acelerar(palco, 4500);
		palco.comando("gamerule minecraft:advance_time false");
		palco.esperar(30);
		final int[] n = palco.noServidor(p -> {
			final List<PovoEntity> a = AcessoVilas.acordados(p.level());
			return new int[] { a.size(), (int) a.stream().filter(PovoEntity::deLanterna).count() };
		});
		palco.contexto.getInput().resizeWindow(1920, 1080);
		final Vec3 meio = Vec3.atBottomCenterOf(l.praca());
		VilaCena.foto(palco, meio.add(-17, 9, -17), meio.add(0, 1, 0), "lua_" + nome + "_vila");
		final Vec3 perto = palco.noServidor(p -> AcessoVilas.acordados(p.level()).stream().filter(PovoEntity::deLanterna).min(java.util.Comparator.comparingDouble(e -> e.position().distanceToSqr(meio))).map(PovoEntity::position).orElse(null));
		if (perto != null) {
			final Vec3 fora = meio.subtract(perto).multiply(1, 0, 1).normalize();
			VilaCena.foto(palco, perto.add(fora.scale(4)).add(0, 2, 0), perto.add(0, 1, 0), "lua_" + nome + "_perto");
		}
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.comando("gamemode survival @p");
		palco.comando("tp @p " + l.praca().getX() + " " + (l.praca().getY() + 1) + " " + l.praca().getZ());
		palco.esperar(10);
		return n;
	}
}
