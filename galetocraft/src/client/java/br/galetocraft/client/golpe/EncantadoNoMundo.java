package br.galetocraft.client.golpe;

import br.galetocraft.client.AoSair;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Efeitos;
import br.galetocraft.dados.Especie;
import br.galetocraft.efeito.Miudos;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.evento.encantado.Quadro;
import br.galetocraft.evento.encantado.Quadro.Coisa;
import br.galetocraft.evento.encantado.Quadro.Fase;
import br.galetocraft.evento.encantado.Quadro.Que;
import br.galetocraft.rinha.RedeRinha;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O evento de um Encantado, visto: de longe, uma coluna de luz da cor dele que sobe até as nuvens; de perto, as coisas da tarefa, todas de
 * cubinhos como os efeitos dos golpes; e, com a tarefa feita, as penas que rodam e se fecham até ele chegar. O servidor diz o que há e onde
 * ({@link Quadro}); aqui é só o desenho.
 */
public final class EncantadoNoMundo {
	private static final double TAU = Math.PI * 2;
	private static final int PENAS = 44, FECHA = 50;
	/** O raio da beira do cenário. */
	private static final double BEIRA = 13;

	private static @Nullable Quadro agora;
	private static @Nullable ClientLevel onde;
	private static final Map<Integer, Figura> FIGURAS = new HashMap<>();
	private static final List<Peca> LUZES = new ArrayList<>(), CASULO = new ArrayList<>();
	/** Desde quando ele vem vindo; e em que tick procurar o corpo dele para o clarão da chegada. */
	private static int vem, chegou;
	private static long veioEm;

	private EncantadoNoMundo() {}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Quadro.TIPO, (q, ctx) -> receber(ctx.client(), q));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null || onde != null && onde != mc.level) {
				esquecer();
				return;
			}
			if (agora != null && !mc.isPaused())
				tick(mc);
		});
		AoSair.registrar(EncantadoNoMundo::esquecer);
	}

	/** O que o servidor disse por último; null = não há evento por perto. */
	public static @Nullable Quadro agora() {
		return agora;
	}

	/** A que horas ele acabou de chegar, em milésimos (0 = faz tempo). */
	public static long veioEm() {
		return veioEm;
	}

	/** Quantas coisas do cenário estão desenhadas (para as provas). */
	public static int testeFiguras() {
		return FIGURAS.size();
	}

	private static void esquecer() {
		BUSSOLA.clear();
		agora = null;
		onde = null;
		FIGURAS.clear();
		LUZES.clear();
		CASULO.clear();
		vem = chegou = 0;
		veioEm = 0;
	}

	private static void apagar() {
		BUSSOLA.forEach(p -> p.some(8));
		FIGURAS.values().forEach(f -> f.some(10));
		LUZES.forEach(p -> p.some(20));
		CASULO.forEach(p -> p.some(12));
		esquecer();
	}

	private static String elemento(String especie) {
		final Especie e = DadosGaletocraft.get().especie(especie);
		return e == null || e.elementos().isEmpty() ? "neutro" : e.elementos().getFirst().name().toLowerCase(Locale.ROOT);
	}

	private static void receber(Minecraft mc, Quadro q) {
		if (mc.level == null)
			return;
		if (q.especie().isEmpty()) {
			apagar();
			return;
		}
		if (agora != null && (!agora.especie().equals(q.especie()) || agora.meio().distanceTo(q.meio()) > 0.5))
			apagar();
		final Quadro antes = agora;
		agora = q;
		onde = mc.level;
		if (LUZES.isEmpty() && q.fase() != Fase.VEIO)
			LUZES.add(EfeitosDosGolpes.solta(new Farol(mc.level, elemento(q.especie()), q.meio()).fica()));
		if (LUZES.size() == 1 && q.fase() != Fase.VEIO && !q.coisas().isEmpty()) // de perto, a beira de pedrinhas mostra até onde vai a brincadeira
			LUZES.add(EfeitosDosGolpes.solta(new Aro(mc.level, elemento(q.especie()), q.meio(), BEIRA, q::meio, true).fica()));
		else if (LUZES.size() > 1 && q.coisas().isEmpty() && q.fase() == Fase.ESPERA)
			LUZES.removeLast().some(20);
		final Set<Integer> estao = new HashSet<>();
		for (Coisa c : q.coisas()) {
			estao.add(c.id());
			final Figura f = FIGURAS.get(c.id());
			if (f == null)
				FIGURAS.put(c.id(), new Figura(mc.level, c));
			else
				f.mudar(c);
		}
		FIGURAS.entrySet().removeIf(e -> {
			if (estao.contains(e.getKey()))
				return false;
			e.getValue().sair(q.fase() == Fase.TAREFA);
			return true;
		});
		if (antes == null || antes.fase() == q.fase())
			return;
		if (q.fase() == Fase.VEM)
			vem = 1;
		if (q.fase() == Fase.VEIO) {
			chegou = 1;
			veioEm = System.currentTimeMillis();
			CASULO.forEach(p -> abrir(p, q.meio()));
			CASULO.clear();
			LUZES.forEach(p -> p.some(30));
			LUZES.clear();
		}
	}

	private static void tick(Minecraft mc) {
		FIGURAS.values().forEach(Figura::tick);
		bussola(mc);
		if (agora.fase() != Fase.VEIO && LUZES.size() > 1 && mc.level.getGameTime() % (EfeitosDosGolpes.leves() ? 6 : 2) == 0)
			noAr(mc.level);
		if (vem > 0 && agora.fase() == Fase.VEM)
			chegando(mc, vem++);
		if (chegou > 0 && ++chegou < 60)
			clarao(mc);
	}

	// ---------------------------------------------------------------- ele vem vindo

	/** As penas do elemento dele chegam de longe, rodando cada vez mais depressa e mais perto, e o céu responde do jeito dele. */
	private static void chegando(Minecraft mc, int t) {
		final ClientLevel mundo = mc.level;
		final Quadro q = agora;
		final RandomSource s = mundo.random;
		final String cor = elemento(q.especie());
		final int quantas = EfeitosDosGolpes.leves() ? PENAS / 3 : PENAS;
		while (CASULO.size() < quantas * Math.min(1, t / (FECHA * 0.6)))
			CASULO.add(pena(mundo, q.meio(), cor, CASULO.size(), t));
		if (t % 10 == 1)
			som(mundo, q.meio(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.7f + t * 0.02f);
		final Vec3 m = q.meio();
		switch (q.especie()) {
			case "cocorvolt" -> {
				if (t == 14 || t == 30 || t == 46) {
					final double a = s.nextDouble() * TAU, r = t == 46 ? 0 : 5;
					raio(mundo, m.add(Math.cos(a) * r, 0, Math.sin(a) * r), 26, t == 46 ? 0.3 : 0.16);
					som(mundo, m, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6f, 1.1f);
				}
			}
			case "pirococo", "renacoco" -> {
				if (t % 3 == 0) {
					final double a = t * 0.5, r = 2.6 * (1 - t / 70.0);
					EfeitosDosGolpes.solta(new Peca(mundo, "labareda", q.especie().equals("renacoco") ? List.of("fogo", "agua", "planta").get(t / 3 % 3) : "magma", m.add(Math.cos(a) * r, 0.7, Math.sin(a) * r))
							.tam(0.5 + t * 0.012, 0.1).vive(20).beiras(3, 8).eixo(new Vec3(0, 1, 0)).laco(2).anda(new Vec3(0, 0.07, 0)));
				}
			}
			case "cocorrego", "sirenoco" -> {
				if (t % 2 == 0)
					miudos(mundo, "gota", "agua", m, 2, 3.2, 0.34);
			}
			case "abissario" -> { // o sino do navio chama a tripulação, e a água sobe em volta do casco
				if (t % 18 == 2)
					som(mundo, m, SoundEvents.BELL_BLOCK, 1.3f, 0.5f);
				miudos(mundo, "gota", "agua", m, 2, 4.4, 0.36);
				if (t % 4 == 0)
					poeira(mundo, "sangue_frio", m.add((s.nextDouble() - 0.5) * 9, 0.3, (s.nextDouble() - 0.5) * 9), 1.1);
			}
			case "cocorak" -> {
				if (t % 2 == 0)
					poeira(mundo, "areia", m.add((s.nextDouble() - 0.5) * 5, 0.2, (s.nextDouble() - 0.5) * 5), 0.5);
			}
			case "esporoco" -> {
				if (t % 2 == 0)
					miudos(mundo, "polen", "veneno", m, 2, 4, 0.12);
			}
			case "cisnevao" -> miudos(mundo, "floco", "gelo", m.add(0, 3.5, 0), 1, 4, -0.02);
			case "vesperon" -> miudos(mundo, "estrelinha", "escuridao", m.add(0, 2, 0), 1, 4, 0.03);
			default -> {}
		}
	}

	private static Peca pena(ClientLevel mundo, Vec3 meio, String cor, int qual, int nasceu) {
		final double comeca = qual * 2.39996, jeito = 0.8 + mundo.random.nextDouble() * 0.4, alto = (qual % 11) / 11.0;
		final Peca p = new Peca(mundo, "pluma", cor, meio.add(Math.cos(comeca) * 9, 1 + alto * 5, Math.sin(comeca) * 9));
		if (qual % 3 == 0) {
			final int[] tons = Efeitos.get().paleta(cor);
			p.cores(new int[] { tons[2], tons[3], Soltas.mistura(tons[3], 0xFFFFFF, 0.35f), Soltas.mistura(tons[4], 0xFFFFFF, 0.5f), 0xFFFFFF });
		}
		return EfeitosDosGolpes.solta(p.tam(0.34).fica().guia((x, idade) -> {
			final float f = Mth.clamp((nasceu + idade) / (float) FECHA, 0, 1), veio = Mth.clamp(idade / 26f, 0, 1);
			final double giro = comeca + 0.05 * idade + 8 * f * f * f, raio = Mth.lerp(veio * veio * (3 - 2 * veio), 9, 1.35 * jeito * (1.2 - 0.5 * f)), y = Mth.lerp(veio, 1 + alto * 5, 0.25 + alto * 2.7);
			final Vec3 la = meio.add(Math.cos(giro) * raio, y, Math.sin(giro) * raio), depois = meio.add(Math.cos(giro + 0.1) * raio, y + 0.03, Math.sin(giro + 0.1) * raio);
			x.vai(la);
			x.eixo(depois.subtract(la));
		}));
	}

	private static void abrir(Peca p, Vec3 meio) {
		if (p.morta())
			return;
		final Vec3 v = p.onde(1).subtract(meio.add(0, 1, 0)), para = v.lengthSqr() < 1e-4 ? new Vec3(0, 1, 0) : v.normalize();
		p.larga().anda(para.scale(0.34).add(0, 0.14, 0)).peso(0.22, 0.9).tomba(new Vec3(para.z, 0.4, -para.x), 0, 0.35);
		p.some(34);
	}

	/** O corpo dele acabou de aparecer: o clarão do elemento e, um pouco depois, o que é só dele. */
	private static void clarao(Minecraft mc) {
		if (chegou != 3 && chegou != 34)
			return;
		final Quadro q = agora;
		for (Entity e : mc.level.entitiesForRendering())
			if (e instanceof GaloEntity g && g.especie().equals(q.especie()) && g.position().distanceTo(q.meio()) < 6) {
				EfeitosDosGolpes.receber(mc, new RedeRinha.Efeito(chegou == 3 ? "sinal:evoluiu_" + elemento(q.especie()) : "sinal:passiva_" + q.especie(), g.getId(), g.getId(), RedeRinha.Momento.BATEU, 0, 2));
				if (chegou == 3)
					som(mc.level, q.meio(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.1f);
			}
	}

	/** O ar do lugar é dele: brasas que sobem, folhas que caem, flocos, faíscas... */
	private static void noAr(ClientLevel mundo) {
		final String cor = elemento(agora.especie());
		final RandomSource s = mundo.random;
		final double a = s.nextDouble() * TAU, r = Math.sqrt(s.nextDouble()) * BEIRA;
		final Vec3 p = agora.meio().add(Math.cos(a) * r, 0, Math.sin(a) * r);
		final boolean desce = cor.equals("gelo") || cor.equals("planta") || cor.equals("ar");
		final String modelo = switch (cor) {
			case "fogo" -> "brasa";
			case "agua" -> "bolha";
			case "planta" -> s.nextInt(3) == 0 ? "petala" : "folha";
			case "terra" -> "areia";
			case "ar" -> "pena";
			case "eletrico" -> "faisca";
			case "gelo" -> "floco";
			default -> "estrelinha";
		};
		EfeitosDosGolpes.solta(new Peca(mundo, modelo, cor, p.add(0, desce ? 3.5 + s.nextDouble() * 2 : 0.2, 0)).tam(0.02, 0.07 + s.nextDouble() * 0.07).vive(50 + s.nextInt(40)).beiras(10, 16)
				.anda(new Vec3((s.nextDouble() - 0.5) * 0.04, desce ? -0.05 : 0.04 + s.nextDouble() * 0.03, (s.nextDouble() - 0.5) * 0.04)).peso(0, 0.995).tomba(new Vec3(s.nextDouble() - 0.5, 1, s.nextDouble() - 0.5), s.nextDouble() * 6, 0.06));
	}

	// ---------------------------------------------------------------- a bússola do capitão

	/** A bússola e a agulha: cada pessoa vê a sua, na frente dela, apontando para a lanterna perdida mais perto. */
	private static final List<Peca> BUSSOLA = new ArrayList<>();
	private static Vec3 rumoDaAgulha = new Vec3(0, 0, 1);

	private static void bussola(Minecraft mc) {
		final Entity eu = mc.player;
		final Vec3 perdida = eu == null || agora.fase() != Fase.TAREFA || eu.position().distanceTo(agora.meio()) > BEIRA + 8 ? null
				: FIGURAS.values().stream().filter(f -> f.c.que() == Que.LANTERNA && f.c.estado() == 0).map(f -> f.aqui).min(Comparator.comparingDouble(eu.position()::distanceToSqr)).orElse(null);
		if (perdida == null) {
			BUSSOLA.forEach(p -> p.some(8));
			BUSSOLA.clear();
			return;
		}
		final Vec3 falta = new Vec3(perdida.x - eu.getX(), 0, perdida.z - eu.getZ());
		if (falta.lengthSqr() > 0.01) // a agulha vira macio, e treme quando está quase lá
			rumoDaAgulha = rumoDaAgulha.lerp(falta.normalize(), 0.3).add(mc.level.random.nextGaussian() * 0.012 * Math.max(0, 6 - falta.length()), 0, 0).normalize();
		if (!BUSSOLA.isEmpty())
			return;
		BUSSOLA.add(EfeitosDosGolpes.solta(new Peca(mc.level, "bussola", "ouro", eu.getEyePosition()).tam(0.235).fica().guia((p, i) -> naMao(eu, p, false))));
		BUSSOLA.add(EfeitosDosGolpes.solta(new Peca(mc.level, "ponteiro", "fogo", eu.getEyePosition()).tam(0.175).fica().guia((p, i) -> naMao(eu, p, true))));
		som(mc.level, eu.position(), SoundEvents.LODESTONE_COMPASS_LOCK, 1, 1);
	}

	private static void naMao(Entity eu, Peca p, boolean agulha) {
		final Vec3 frente = eu.getViewVector(1), lado = new Vec3(-Math.cos(Math.toRadians(eu.getYRot())), 0, -Math.sin(Math.toRadians(eu.getYRot()))), cima = lado.cross(frente);
		final Vec3 cara = cima.scale(0.78).subtract(frente.scale(0.626)), longe = frente.scale(0.78).add(cima.scale(0.626)); // um pouco virada para quem olha
		p.vai(eu.getEyePosition().add(frente.scale(1.4)).subtract(cima.scale(0.41)).add(cara.scale(agulha ? 0.045 : 0)));
		if (!agulha) {
			p.eixo(cara);
			p.costas(longe.cross(cara), longe);
			return;
		}
		final Vec3 reto = new Vec3(-Math.sin(Math.toRadians(eu.getYRot())), 0, Math.cos(Math.toRadians(eu.getYRot()))), v = longe.scale(rumoDaAgulha.dot(reto)).add(lado.scale(rumoDaAgulha.dot(lado)));
		p.eixo(v);
		p.costas(cara.cross(v.normalize()), cara);
	}

	// ---------------------------------------------------------------- pedacinhos

	private static void som(ClientLevel mundo, Vec3 p, net.minecraft.sounds.SoundEvent qual, float volume, float tom) {
		mundo.playLocalSound(p.x, p.y + 1, p.z, qual, SoundSource.NEUTRAL, volume, Math.min(2, tom), false);
	}

	private static void miudos(ClientLevel mundo, String modelo, String cor, Vec3 p, int quantos, double raio, double sobe) {
		final RandomSource s = mundo.random;
		for (int i = 0; i < quantos; i++) {
			final double a = s.nextDouble() * TAU, r = Math.sqrt(s.nextDouble()) * raio;
			EfeitosDosGolpes.solta(new Peca(mundo, modelo, cor, p.add(Math.cos(a) * r, 0.15, Math.sin(a) * r)).tam(0.09 + s.nextDouble() * 0.06, 0.04).vive(22 + s.nextInt(14)).beiras(2, 8)
					.anda(new Vec3((s.nextDouble() - 0.5) * 0.05, sobe * (0.6 + 0.8 * s.nextDouble()), (s.nextDouble() - 0.5) * 0.05)).peso(sobe > 0.2 ? 0.7 : 0, 0.97)
					.tomba(new Vec3(s.nextDouble() - 0.5, 1, s.nextDouble() - 0.5), s.nextDouble() * 6, 0.15));
		}
	}

	private static void poeira(ClientLevel mundo, String cor, Vec3 p, double tam) {
		final RandomSource s = mundo.random;
		EfeitosDosGolpes.solta(new Peca(mundo, "fumaca", cor, p).tam(tam * 0.4, tam).vive(16 + s.nextInt(10)).beiras(1, 8).anda(new Vec3((s.nextDouble() - 0.5) * 0.06, 0.04, (s.nextDouble() - 0.5) * 0.06))
				.peso(-0.02, 0.92).tomba(new Vec3(s.nextDouble() - 0.5, 1, s.nextDouble() - 0.5), s.nextDouble() * 6, 0.06).quadro(s.nextInt(3)).apagada());
	}

	/** Um estouro miúdo para todos os lados. */
	private static void estoura(ClientLevel mundo, String modelo, String cor, Vec3 p, int quantos, double forca) {
		final RandomSource s = mundo.random;
		for (int i = EfeitosDosGolpes.leves() ? quantos / 2 : quantos; i > 0; i--) {
			final double a = s.nextDouble() * TAU, sobe = s.nextDouble();
			EfeitosDosGolpes.solta(new Peca(mundo, modelo, cor, p).tam(0.1 + s.nextDouble() * 0.08, 0.04).vive(18 + s.nextInt(14)).beiras(1, 8).anda(new Vec3(Math.cos(a) * (1 - sobe * 0.6), 0.5 + sobe, Math.sin(a) * (1 - sobe * 0.6)).scale(forca))
					.peso(0.7, 0.95).tomba(new Vec3(s.nextDouble() - 0.5, 0.3, s.nextDouble() - 0.5), s.nextDouble() * 6, 0.25));
		}
	}

	private static void raio(ClientLevel mundo, Vec3 pe, double alto, double grosso) {
		EfeitosDosGolpes.solta(new Arco(mundo, "eletrico", () -> pe.add(0, alto, 0), () -> pe, grosso)).vive(9);
		Luz.acende(mundo, "eletrico", 4, pe.add(0, 0.5, 0), 6, 1.4, 10);
		estoura(mundo, "faisca", "eletrico", pe.add(0, 0.2, 0), 14, 0.3);
	}

	// ---------------------------------------------------------------- uma coisa do cenário

	private static final class Figura {
		private final ClientLevel mundo;
		private final List<Peca> pecas = new ArrayList<>();
		/** As peças que só existem num estado (a chama de um braseiro, o brilho da argola da vez). */
		private final List<Peca> doEstado = new ArrayList<>();
		private Coisa c;
		private Vec3 aqui;
		private int idade, mudouEm;
		/** Só no navio: o quanto ele está deitado de lado e o quanto já boiou. */
		private double aderna = 0.34, boia;
		/** Onde cada lanterna se pendura no navio: para a proa, para cima e para o lado. */
		private static final double[][] GANCHOS = { { 4, 4.4, 0 }, { -3.7, 3, 0 }, { -0.4, 5.6, 1.9 }, { -0.4, 5.1, -1.9 } };

		private Figura(ClientLevel mundo, Coisa c) {
			this.mundo = mundo;
			this.c = c;
			this.aqui = c.onde();
			nascer();
			estado();
		}

		private Peca por(Peca p) {
			pecas.add(p.fica());
			return EfeitosDosGolpes.solta(p);
		}

		private Peca noEstado(Peca p) {
			doEstado.add(p.fica());
			return EfeitosDosGolpes.solta(p);
		}

		private Vec3 alto(double y) {
			return aqui.add(0, y, 0);
		}

		private void mudar(Coisa nova) {
			final Coisa antes = c;
			c = nova;
			if (antes.estado() != nova.estado()) {
				doEstado.forEach(p -> p.some(5));
				doEstado.clear();
				estado();
				virou(antes.estado());
			}
		}

		private void some(int ticks) {
			pecas.forEach(p -> p.some(ticks));
			doEstado.forEach(p -> p.some(ticks));
		}

		/** Os desenhos que ficam desde que ela existe. O zero de cada modelo é o meio dele: daí a altura de cada um. */
		private void nascer() {
			final double giro = Math.toRadians(c.giro());
			switch (c.que()) {
				case NINHO -> {
					por(new Peca(mundo, "ninho", "madeira", aqui).tam(1.35).rolo(0.4, 0).apagada().guia((p, i) -> p.vai(alto(0.42))));
					pecas.add(Luz.acende(mundo, "magma", 3, alto(0.7), 4, 0.8, 100_000).firme());
				}
				case GRAVETO -> por(new Peca(mundo, "graveto", "madeira", aqui).tam(0.55).apagada().guia((p, i) -> {
					if (c.quem() < 0) {
						p.vai(alto(0.2 + 0.05 * Math.sin(i * 0.12)));
						p.eixo(new Vec3(Math.cos(giro), 0.05, Math.sin(giro)));
					} else {
						p.vai(aqui);
						p.eixo(new Vec3(Math.cos(giro + i * 0.12), 0.5, Math.sin(giro + i * 0.12)));
					}
				}));
				case CONCHA -> por(new Peca(mundo, "concha", c.id() % 2 == 0 ? "rosa" : "porcelana", aqui).tam(0.68).rolo(giro, 0.03).guia((p, i) -> p.vai(alto(0.7 + 0.06 * Math.sin(i * 0.14)))));
				case COGUMELO -> por(new Peca(mundo, "cogumelo", c.id() % 3 == 1 ? "rosa" : c.id() % 3 == 2 ? "fogo" : "veneno", aqui).tam(1.1).rolo(giro, 0).apagada().quadro(0).guia((p, i) -> {
					final double q = 0.03 * Math.sin(i * 0.1 + c.id());
					p.vai(alto(1.0));
					p.forma(1 - q, 1 + q, 1 - q);
				}));
				case MONTE -> por(new Peca(mundo, "monte", "areia", aqui).tam(1.25).apagada().guia((p, i) -> {
					p.vai(alto(0.6 + (c.estado() == 1 ? 0.07 * Math.sin(i * 0.9) : 0)));
					final double q = c.estado() == 2 ? 0.2 : 1;
					p.forma(q, q, q);
				}).rolo(0, 0.02));
				case ARGOLA -> por(new Peca(mundo, "argola", "ar", aqui).tam(1.55).encara(new Vec3(Math.sin(giro), 0, Math.cos(giro))).opaco(0.8).guia((p, i) -> p.vai(alto(1.75 + 0.08 * Math.sin(i * 0.1)))));
				case HASTE -> por(new Peca(mundo, "haste", "cobre", aqui).tam(1.15).apagada().guia((p, i) -> {
					p.vai(alto(1.15));
					p.quadro(c.estado() == 1 ? 1 : 0);
				}));
				case BRASEIRO -> por(new Peca(mundo, "braseiro", "cinza", aqui).tam(0.85).apagada().guia((p, i) -> {
					p.vai(alto(0.7));
					p.quadro(c.estado() == 1 ? 1 : 0);
				}));
				case NOTA -> {
					por(new Peca(mundo, "nota", List.of("ouro", "rosa", "cristal", "agua", "planta").get(c.estado() % 5), aqui).tam(0.8).rolo(0, 0.07).guia((p, i) -> p.vai(alto(1.5 + 0.14 * Math.sin(i * 0.12)))));
					pecas.add(Luz.acende(mundo, "ouro", 3, alto(1), 2.6, 0.7, 100_000).firme());
				}
				case SOL, LUA -> {
					final boolean sol = c.que() == Que.SOL;
					por(new Peca(mundo, sol ? "sol" : "lua", sol ? "ouro" : "som", aqui).tam(1.05).rolo(0, sol ? 0.05 : -0.05).guia((p, i) -> p.vai(aqui)));
					pecas.add(Luz.acende(mundo, sol ? "ouro" : "som", 3, aqui, 4, 0.8, 100_000).segue(() -> aqui).firme());
				}
				case LUZ -> {
					por(new Aurora(mundo, aqui, c.giro(), () -> aqui, () -> c.estado() == 1));
					pecas.add(Luz.acende(mundo, "gelo", 3, alto(1), 4.4, 0.9, 100_000).segue(() -> alto(1)).firme());
				}
				case VELA -> por(new Peca(mundo, "vela", "escuridao", aqui).tam(0.62).apagada().guia((p, i) -> {
					p.vai(alto(0.76));
					p.quadro(c.estado() == 0 ? 0 : 1);
				}));
				case NAVIO -> {
					por(new Peca(mundo, "casco", "madeira", aqui).tam(4.2).apagada().guia((p, i) -> {
						p.vai(noNavio(0, 2.2, 0));
						p.eixo(prumo());
						p.costas(proa().scale(-1), proa());
					}));
					por(new Peca(mundo, "mastro", "madeira", aqui).tam(3.6).apagada().guia((p, i) -> {
						p.vai(noNavio(-0.5, 4.5, 0));
						p.eixo(prumo().add(proa().scale(-0.12)));
						p.costas(lado().scale(-1), proa());
					}));
				}
				case LANTERNA -> por(new Peca(mundo, "lanterna", "ouro", aqui).tam(0.5).apagada().rolo(giro, 0).guia((p, i) -> {
					final int e = c.estado();
					p.quadro(e > 0 ? 1 : 0);
					if (e > 0 && navio() instanceof Figura n) { // voa em arco até o gancho dela e fica balançando lá
						final double f = Math.min(1, (idade - mudouEm) / 26.0), s = f * f * (3 - 2 * f);
						final double[] g = GANCHOS[(e - 1) % GANCHOS.length];
						p.vai(aqui.add(0, 0.5, 0).lerp(n.noNavio(g[0], g[1], g[2]), s).add(0, 3.2 * Math.sin(Math.PI * s), 0));
						p.eixo(new Vec3(0.16 * Math.sin(i * 0.09 + e), 1, 0.16 * Math.cos(i * 0.07 + e)));
						return;
					}
					// enterrada até a metade: só aparece para quem está chegando perto
					final Entity eu = Minecraft.getInstance().player;
					final double q = eu == null ? 0 : Mth.clamp((6.5 - eu.position().subtract(aqui).horizontalDistance()) / 2.5, 0.02, 1);
					p.vai(alto(0.5 * q - 0.16));
					p.eixo(new Vec3(0.34 * Math.sin(giro), 1, 0.34 * Math.cos(giro)));
					p.forma(q, q, q);
				}));
				case RODA -> por(new Aro(mundo, agora == null ? "neutro" : elemento(agora.especie()), aqui, c.giro(), () -> aqui, false));
			}
		}

		/** Os que só existem no estado de agora. */
		private void estado() {
			final int e = c.estado();
			switch (c.que()) {
				case NINHO -> {
					for (int k = 0; k <= Math.min(6, e); k++) {
						final double a = k * 2.4, r = k == 0 ? 0 : 0.42, t = 0.34 + 0.09 * e;
						noEstado(new Peca(mundo, "labareda", k % 2 == 0 ? "magma" : "fogo", alto(1)).tam(t).laco(3).rolo(a, 0.02).guia((p, i) -> p.vai(alto(0.45 + t).add(Math.cos(a) * r, 0.05 * Math.sin(i * 0.3 + a), Math.sin(a) * r))));
					}
				}
				case ARGOLA -> {
					if (e == 1) {
						final double giro = Math.toRadians(c.giro());
						noEstado(new Peca(mundo, "argola", "ouro", aqui).tam(1.8).encara(new Vec3(Math.sin(giro), 0, Math.cos(giro))).guia((p, i) -> {
							p.vai(alto(1.75 + 0.08 * Math.sin(i * 0.1)));
							final double q = 1 + 0.06 * Math.sin(i * 0.25);
							p.forma(q, q, 1);
						}));
						doEstado.add(Luz.acende(mundo, "ouro", 3, alto(1.6), 3, 0.8, 100_000).firme());
					}
				}
				case HASTE -> {
					if (e == 1)
						doEstado.add(Luz.acende(mundo, "eletrico", 3, alto(2.1), 4, 1, 100_000).firme());
				}
				case BRASEIRO -> {
					final String cor = List.of("fogo", "agua", "planta").get(Math.floorMod((int) c.giro(), 3));
					final double t = e == 1 ? 0.85 : 0.22;
					noEstado(new Peca(mundo, "labareda", cor, alto(1.4)).tam(t).laco(e == 1 ? 2 : 4).rolo(c.giro(), 0.03).guia((p, i) -> p.vai(alto(1.0 + t * 0.95))));
					if (e == 1)
						doEstado.add(Luz.acende(mundo, cor, 3, alto(1.6), 5, 1.2, 100_000).firme());
				}
				case LANTERNA -> {
					if (e > 0)
						doEstado.add(Luz.acende(mundo, "ouro", 3, aqui, 3.4, 1, 100_000).segue(() -> pecas.getFirst().onde(1)).firme());
				}
				case VELA -> {
					if (e == 0) {
						noEstado(new Peca(mundo, "labareda", "som", alto(1.5)).tam(0.2).laco(3).guia((p, i) -> p.vai(alto(1.52))));
						doEstado.add(Luz.acende(mundo, "som", 3, alto(1.5), 3.2, 1, 100_000).firme());
					}
				}
				default -> {}
			}
		}

		/** O que se vê na hora em que ela muda. */
		private void virou(int antes) {
			switch (c.que()) {
				case NINHO -> estoura(mundo, "brasa", "magma", alto(1), 22, 0.32);
				case COGUMELO -> {
					estoura(mundo, "polen", "veneno", alto(1.2), 26, 0.3);
					pecas.forEach(p -> p.quadro(1));
				}
				case MONTE -> {
					if (c.estado() == 2) {
						estoura(mundo, "areia", "areia", alto(0.4), 26, 0.34);
						for (int i = 0; i < 6; i++)
							poeira(mundo, "areia", alto(0.4), 0.7);
					}
				}
				case HASTE -> {
					if (c.estado() == 1)
						raio(mundo, alto(2.1), 12, 0.12);
				}
				case SOL -> {
					estoura(mundo, "estrelinha", "ouro", aqui, 30, 0.3);
					Luz.acende(mundo, "ouro", 4, aqui, 9, 1.4, 16);
				}
				case LANTERNA -> {
					mudouEm = idade;
					estoura(mundo, "faisca", "ouro", alto(0.6), 16, 0.24);
					estoura(mundo, "areia", "areia", alto(0.1), 12, 0.2);
				}
				case NAVIO -> {
					mudouEm = idade;
					estoura(mundo, "gota", "agua", alto(0.3), 24, 0.36);
				}
				case RODA -> EfeitosDosGolpes.solta(new Roda(mundo, Roda.Jeito.ARO, "neutro", alto(0.15)).tam(0.4, c.giro()).vive(12).beiras(0, 5));
				case VELA -> {
					if (c.estado() == 1)
						poeira(mundo, "escuridao", alto(1.5), 0.3);
					else
						estoura(mundo, "faisca", "som", alto(1.5), 8, 0.16);
				}
				default -> {}
			}
		}

		/** Foi embora: pega por alguém, ou acabou. */
		private void sair(boolean valendo) {
			if (c.que() == Que.NAVIO && agora.fase() == Fase.VEIO) { // ele arrebenta o casco ao subir: tábua e água para todo lado
				for (double k = -3; k <= 3; k += 1.5) {
					estoura(mundo, "confete", "madeira", noNavio(k, 1.6, 0), 18, 0.5);
					estoura(mundo, "gota", "agua", noNavio(k, 0.6, 0), 14, 0.55);
					poeira(mundo, "sangue_frio", noNavio(k, 0.8, 0), 1.6);
				}
				som(mundo, aqui, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 0.9f, 0.6f);
				som(mundo, aqui, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1, 0.6f);
			}
			if (valendo)
				switch (c.que()) {
					case CONCHA -> estoura(mundo, "bolha", "agua", alto(0.5), 14, 0.2);
					case ARGOLA -> estoura(mundo, "pena", "ar", alto(1.7), 18, 0.26);
					case NOTA -> estoura(mundo, "nota", "ouro", alto(1.3), 8, 0.2);
					case GRAVETO -> estoura(mundo, "brasa", "magma", alto(0.2), 6, 0.2);
					default -> {}
				}
			some(c.que() == Que.ARGOLA || c.que() == Que.COGUMELO ? 6 : 10);
		}

		private void tick() {
			idade++;
			Vec3 la = c.onde();
			if (c.quem() >= 0 && mundo.getEntity(c.quem()) instanceof Entity e) { // vão em fila atrás de quem as leva, sem tapar a vista
				final int vez = (int) FIGURAS.values().stream().filter(f -> f.c.quem() == c.quem() && f.c.id() < c.id()).count();
				final double a = Math.toRadians(e.getYRot()), longe = 1.3 + 0.75 * vez;
				la = e.position().add(Math.sin(a) * longe, 0.75 + 0.12 * Math.sin(idade * 0.2 - vez), -Math.cos(a) * longe);
			}
			aqui = aqui.distanceTo(la) > 6 ? la : aqui.lerp(la, c.quem() >= 0 ? 0.3 : 0.45);
			final RandomSource s = mundo.random;
			switch (c.que()) {
				case NINHO -> {
					if (idade % 4 == 0)
						mundo.addParticle(Miudos.BRASA, aqui.x + (s.nextDouble() - 0.5), aqui.y + 0.8, aqui.z + (s.nextDouble() - 0.5), 0, 0.05, 0);
				}
				case MONTE -> {
					if (c.estado() == 1 && idade % 2 == 0)
						poeira(mundo, "areia", alto(0.2).add((s.nextDouble() - 0.5), 0, (s.nextDouble() - 0.5)), 0.45);
				}
				case COGUMELO -> {
					if ((idade + c.id() * 7) % 16 == 0)
						miudos(mundo, "polen", "veneno", alto(1.4), 1, 0.7, 0.03);
				}
				case CONCHA -> {
					if ((idade + c.id() * 5) % 14 == 0)
						mundo.addParticle(Miudos.GOTA, aqui.x, aqui.y + 0.2, aqui.z, 0, 0, 0);
				}
				case NOTA -> {
					if (idade % 16 == 1)
						EfeitosDosGolpes.solta(new Roda(mundo, Roda.Jeito.ARO, "ouro", alto(0.12)).tam(0.2, 1.7).vive(16).beiras(0, 8));
				}
				case HASTE -> {
					if (c.estado() == 1 && idade % 5 == 0)
						arcos();
				}
				case NAVIO -> { // endireita um pouco a cada lanterna; quando ele vem vindo, boia de vez
					final boolean vem = agora != null && agora.fase() == Fase.VEM;
					aderna += ((vem ? 0.05 : 0.34 - 0.06 * c.estado()) - aderna) * 0.08;
					boia += ((vem ? 1.5 : 0.1 * c.estado()) - boia) * 0.05;
					if (idade % 7 == 0)
						poeira(mundo, "sangue_frio", noNavio(s.nextDouble() * 10 - 5, 0.1, s.nextDouble() * 6 - 3), 0.9);
				}
				case LANTERNA -> { // as bolhas contam onde ela está
					if (c.estado() == 0 && (idade + c.id() * 11) % 12 == 0)
						miudos(mundo, "bolha", "agua", alto(0.1), 1, 0.3, 0.06);
				}
				case GRAVETO -> {
					if (c.quem() < 0 && (idade + c.id() * 9) % 30 == 0)
						mundo.addParticle(Miudos.ESTRELINHA, aqui.x, aqui.y + 0.4, aqui.z, 0, 0.02, 0);
				}
				default -> {}
			}
		}

		/** O navio na conta dele: para a proa, para cima e para o lado, em blocos, já com a inclinação e o balanço. */
		private Vec3 noNavio(double proa, double alto, double lado) {
			return aqui.add(0, boia - 0.8, 0).add(proa().scale(proa)).add(prumo().scale(alto)).add(lado().scale(lado));
		}

		private Vec3 proa() {
			final double a = Math.toRadians(c.giro());
			return new Vec3(Math.sin(a), 0, Math.cos(a));
		}

		private Vec3 lado() {
			final Vec3 p = proa();
			return new Vec3(p.z, 0, -p.x);
		}

		/** Para onde aponta o alto do navio: adernado, e mexendo com a maré. */
		private Vec3 prumo() {
			final double a = aderna + 0.03 * Math.sin(idade * 0.05) * (1 + boia), b = 0.06 - 0.02 * boia + 0.02 * boia * Math.sin(idade * 0.07);
			return new Vec3(0, 1, 0).add(lado().scale(a)).add(proa().scale(-b)).normalize();
		}

		private static @Nullable Figura navio() {
			return FIGURAS.values().stream().filter(f -> f.c.que() == Que.NAVIO).findFirst().orElse(null);
		}

		/** Entre esta haste e a próxima acesa, a eletricidade pula. */
		private void arcos() {
			for (Figura f : FIGURAS.values())
				if (f != this && f.c.que() == Que.HASTE && f.c.estado() == 1 && f.c.id() > c.id() && mundo.random.nextInt(2) == 0) {
					final Vec3 a = alto(2.1), b = f.alto(2.1);
					EfeitosDosGolpes.solta(new Arco(mundo, "eletrico", () -> a, () -> b, 0.05)).vive(5);
				}
		}
	}

	// ---------------------------------------------------------------- as peças que se desenham sozinhas

	/** A coluna de luz: um feixe torcido que sobe sem parar. De longe é ela que mostra o caminho; de perto começa por cima das cabeças. */
	private static final class Farol extends Peca {
		private static final double ALTO = 110, PASSO = 3;

		Farol(ClientLevel mundo, String paleta, Vec3 p) {
			super(mundo, null, paleta, p);
		}

		@Override
		boolean tapa() {
			return false;
		}

		@Override
		void pinta(Pincel3D b, Vec3 p) {
			// além de onde o jogo desenha, a neblina a comeria: ela vem para mais perto e encolhe na mesma medida, e de quem olha é igual
			final double verdade = Math.hypot(p.x - b.olho.x, p.z - b.olho.z), vista = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16 * 0.7, perto = Math.min(1, vista / Math.max(1, verdade));
			final double longe = verdade, grosso = Mth.clamp(longe / 90, 0.22, 2.4), t = (mundo.getGameTime() % 24000 + b.parcial) * 0.05, comeca = Mth.clamp(20 - longe, 0, 14);
			final double passo = PASSO * Math.max(1, grosso);
			final int cor = Soltas.mistura(paleta[3], paleta[4], 0.4f), miolo = Soltas.mistura(paleta[4], 0xFFFFFF, 0.55f);
			for (double y = comeca; y < ALTO; y += passo) {
				final double a = y * 0.13 - t, onda = 0.75 + 0.35 * Math.sin(y * 0.5 - t * 4), fim = 1 - y / ALTO, l = grosso * onda * (0.4 + 0.6 * fim);
				final Vec3 meio = b.olho.add(p.add(0, y + passo / 2, 0).subtract(b.olho).scale(perto)), u = new Vec3(Math.cos(a) * l, 0, Math.sin(a) * l).scale(perto), w = new Vec3(-Math.sin(a) * l, 0, Math.cos(a) * l).scale(perto), h = new Vec3(0, passo / 2 * perto, 0);
				b.caixa(meio, u, h, w, cor, true, 0xF000F0, (float) (0.42 * fim + 0.12));
				b.caixa(meio, u.scale(0.42), h, w.scale(0.42), miolo, true, 0xF000F0, 1);
			}
		}
	}

	/** Um caminho torto de eletricidade, outro a cada dois ticks. */
	private static final class Arco extends Peca {
		private final java.util.function.Supplier<Vec3> de, ate;
		private final double grosso;

		Arco(ClientLevel mundo, String paleta, java.util.function.Supplier<Vec3> de, java.util.function.Supplier<Vec3> ate, double grosso) {
			super(mundo, null, paleta, de.get());
			this.de = de;
			this.ate = ate;
			this.grosso = grosso;
		}

		@Override
		boolean tapa() {
			return false;
		}

		@Override
		void pinta(Pincel3D b, Vec3 nada) {
			final Vec3 a = de.get(), z = ate.get(), d = z.subtract(a);
			final int n = Math.max(4, (int) (d.length() / 0.9));
			final RandomSource s = RandomSource.create(System.identityHashCode(this) * 31L + (int) (vida(0) * vive() / 2));
			final Vec3 e = d.normalize(), lado = Math.abs(e.y) > 0.9 ? new Vec3(1, 0, 0) : e.cross(new Vec3(0, 1, 0)).normalize(), outro = e.cross(lado);
			final float fim = 1 - vida(b.parcial) * 0.6f;
			Vec3 antes = a;
			for (int i = 1; i <= n; i++) {
				final double torto = i == n ? 0 : 0.42;
				final Vec3 p = a.add(d.scale(i / (double) n)).add(lado.scale((s.nextDouble() - 0.5) * 2 * torto)).add(outro.scale((s.nextDouble() - 0.5) * 2 * torto)), v = p.subtract(antes), x = v.normalize();
				final Vec3 u = (Math.abs(x.y) > 0.9 ? new Vec3(1, 0, 0) : x.cross(new Vec3(0, 1, 0)).normalize()).scale(grosso * fim), w = x.cross(u.normalize()).scale(grosso * fim);
				b.caixa(antes.add(p).scale(0.5), v.scale(0.52), u, w, paleta[i % 3 == 0 ? 3 : 4], true, 0xF000F0, 1);
				antes = p;
			}
		}
	}

	/** Uma roda de pedrinhas no chão, cada uma na altura do chão dela. */
	private static class Aro extends Peca {
		final double raio;
		final java.util.function.Supplier<Vec3> meio;
		/** A beira do cenário: pedrinhas maiores e mais separadas, com uma ponta mais alta de vez em quando. */
		private final boolean beira;
		private double[] alturas = {};
		private Vec3 medido = new Vec3(0, -9999, 0);

		Aro(ClientLevel mundo, String paleta, Vec3 p, double raio, java.util.function.Supplier<Vec3> meio, boolean beira) {
			super(mundo, null, paleta, p);
			this.raio = raio;
			this.meio = meio;
			this.beira = beira;
			guia((x, i) -> x.vai(meio.get()));
		}

		@Override
		boolean tapa() {
			return false;
		}

		/** A altura do chão na pedra {@code i} de {@code n}. */
		double chao(int i, int n, Vec3 p) {
			if (alturas.length != n || medido.distanceToSqr(p) > 0.04) {
				alturas = new double[n];
				medido = p;
				for (int k = 0; k < n; k++) {
					final Chao.Piso q = Chao.piso(mundo, p.x + Math.cos(k * TAU / n) * raio, p.y, p.z + Math.sin(k * TAU / n) * raio);
					alturas[k] = q == null ? p.y : q.alto();
				}
			}
			return alturas[i];
		}

		@Override
		void pinta(Pincel3D b, Vec3 p) {
			final int n = beira ? 72 : Math.max(16, (int) (raio * 5));
			final double t = (mundo.getGameTime() % 24000 + b.parcial) * 0.1;
			for (int i = 0; i < n; i++) {
				final double a = i * TAU / n, sobe = 0.05 + 0.05 * Math.sin(a * 3 + t);
				final Vec3 fora = new Vec3(Math.cos(a), 0, Math.sin(a)), tan = new Vec3(-Math.sin(a), 0, Math.cos(a));
				if (beira) {
					final double alta = i % 9 == 0 ? 0.42 + 0.14 * Math.sin(t * 0.8 + i) : i % 3 == 0 ? 0.16 : 0.07, larga = i % 9 == 0 ? 0.2 : i % 3 == 0 ? 0.24 : 0.14;
					b.caixa(new Vec3(p.x + fora.x * raio, chao(i, n, p) + alta, p.z + fora.z * raio), tan.scale(larga), new Vec3(0, alta, 0), fora.scale(larga), paleta[i % 9 == 0 ? 4 : i % 3 == 0 ? 3 : 2], true, 0xF000F0, 1);
					continue;
				}
				b.caixa(new Vec3(p.x + fora.x * raio, chao(i, n, p) + sobe, p.z + fora.z * raio), tan.scale(i % 2 == 0 ? 0.34 : 0.16), new Vec3(0, sobe, 0), fora.scale(0.09), paleta[i % 2 == 0 ? 3 : 4], true, 0xF000F0, 1);
			}
		}
	}

	/** A cortina da aurora em volta da luz que passeia: faixas verdes e lilases que ondulam, mais altas quando há alguém dentro. */
	private static final class Aurora extends Aro {
		private final java.util.function.BooleanSupplier dentro;
		private double alta = 0.4, altaAntes = 0.4;

		Aurora(ClientLevel mundo, Vec3 p, double raio, java.util.function.Supplier<Vec3> meio, java.util.function.BooleanSupplier dentro) {
			super(mundo, "gelo", p, raio, meio, false);
			this.dentro = dentro;
		}

		@Override
		void tick() {
			super.tick();
			altaAntes = alta;
			alta += ((dentro.getAsBoolean() ? 1 : 0.4) - alta) * 0.12;
		}

		@Override
		void pinta(Pincel3D b, Vec3 p) {
			super.pinta(b, p);
			final int n = 40;
			final double t = (mundo.getGameTime() % 24000 + b.parcial) * 0.08, forca = Mth.lerp(b.parcial, altaAntes, alta);
			for (int i = 0; i < n; i++) {
				final double a = i * TAU / n, onda = 0.5 + 0.5 * Math.sin(a * 3 + t) * Math.cos(a * 2 - t * 0.7), h = forca * (0.7 + 1.9 * onda), r = raio + 0.18 * Math.sin(a * 5 + t * 1.3);
				final Vec3 fora = new Vec3(Math.cos(a), 0, Math.sin(a)), tan = new Vec3(-Math.sin(a), 0, Math.cos(a));
				final double pe = chao(i, n, p);
				for (int k = 0; k < 3; k++) {
					final int cor = Soltas.mistura(k == 0 ? 0x5CF0A8 : k == 1 ? 0x5CDCEC : 0xB282F0, 0xFFFFFF, (float) (0.25 * onda));
					b.caixa(new Vec3(p.x + fora.x * r, pe + 0.1 + h * (k + 0.5) / 3, p.z + fora.z * r), tan.scale(raio * Math.PI / n * 0.92), new Vec3(0, h / 6, 0), fora.scale(0.05), cor, true, 0xF000F0, (float) (0.62 - 0.17 * k));
				}
			}
		}
	}
}
