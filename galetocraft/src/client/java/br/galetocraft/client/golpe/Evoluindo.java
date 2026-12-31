package br.galetocraft.client.golpe;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

import br.galetocraft.client.AoSair;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Efeitos;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.evolucao.Evolucao;
import br.galetocraft.rinha.RedeRinha;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A evolução vista por quem está perto. O pequeno acende até virar uma silhueta clara e pulsa, cada vez mais depressa e cada vez mais alto;
 * as penas 3D dele chegam rodando e fecham um casulo; no estouro elas voam para longe, e o adulto cresce no mesmo lugar, ainda claro, até
 * ganhar as cores dele. Em volta, o elemento faz a parte dele: são as receitas {@code evolui_*} e {@code evoluiu_*}.
 */
public final class Evoluindo {
	/** Quantas penas fecham o casulo, e em quantos ticks o adulto cresce e perde a claridade. */
	private static final int PENAS = 54, CRESCE = 9, ESFRIA = 26;
	private static final Map<GaloEntity, Evoluindo> TODOS = new WeakHashMap<>();

	private final GaloEntity quem;
	private final String elemento;
	/** O adulto é tantas vezes mais alto que o pequeno. */
	private final float cresce;
	private final int desde, estoura;
	private final boolean adulto;
	private final List<Peca> casulo = new ArrayList<>();
	private int pulsos;

	private Evoluindo(GaloEntity quem, String elemento, float cresce, int estoura, boolean adulto) {
		this.quem = quem;
		this.elemento = elemento;
		this.cresce = cresce;
		this.desde = quem.tickCount;
		this.estoura = estoura;
		this.adulto = adulto;
	}

	public static void registrar() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null || mc.isPaused() || TODOS.isEmpty())
				return;
			TODOS.values().removeIf(e -> {
				if (!e.quem.isRemoved() && e.quem.level() == mc.level && e.idade(0) <= (e.adulto ? ESFRIA : e.estoura + 60))
					return false;
				e.casulo.forEach(p -> p.some(12)); // o corpo sumiu sem estourar: a pessoa saiu de perto
				return true;
			});
			new ArrayList<>(TODOS.values()).forEach(Evoluindo::tick);
		});
		AoSair.registrar(TODOS::clear);
	}

	private static String elemento(String especie) {
		final Especie e = DadosGaletocraft.get().especie(especie);
		return e == null || e.elementos().isEmpty() ? "neutro" : e.elementos().getFirst().name().toLowerCase(Locale.ROOT);
	}

	public static void comecou(Minecraft mc, Evolucao.Comecou c) {
		if (mc.level == null || !(mc.level.getEntity(c.corpo()) instanceof GaloEntity g))
			return;
		final Evoluindo e = new Evoluindo(g, elemento(c.para()), c.cresce(), c.estoura(), false);
		TODOS.put(g, e);
		e.som(SoundEvents.BEACON_POWER_SELECT, 0.7f, 1.2f);
		EfeitosDosGolpes.receber(mc, new RedeRinha.Efeito("sinal:evolui_" + e.elemento, g.getId(), g.getId(), RedeRinha.Momento.COMECOU, c.estoura(), 1));
	}

	public static void virou(Minecraft mc, Evolucao.Virou v) {
		if (mc.level == null || !(mc.level.getEntity(v.corpo()) instanceof GaloEntity g))
			return;
		final Evoluindo e = new Evoluindo(g, elemento(v.para()), v.cresce(), 0, true);
		new ArrayList<>(TODOS.values()).stream().filter(x -> !x.adulto && x.quem.getId() == v.antigo()).forEach(x -> {
			x.abrir(e);
			TODOS.remove(x.quem);
		});
		TODOS.put(g, e);
		EfeitosDosGolpes.receber(mc, new RedeRinha.Efeito("sinal:evoluiu_" + e.elemento, g.getId(), g.getId(), RedeRinha.Momento.BATEU, 0, 2));
		e.som(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.1f);
		e.som(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.8f, 0.9f);
	}

	private void som(SoundEvent qual, float volume, float tom) {
		quem.level().playLocalSound(quem.getX(), quem.getY() + 1, quem.getZ(), qual, SoundSource.PLAYERS, volume, tom, false);
	}

	private float idade(float parcial) {
		return quem.tickCount + parcial - desde;
	}

	// ---------------------------------------------------------------- o corpo

	/** O quanto ele já virou luz, de 0 a 1. */
	public static float claro(GaloEntity g, float parcial) {
		final Evoluindo e = TODOS.isEmpty() ? null : TODOS.get(g);
		if (e == null)
			return 0;
		final float i = e.idade(parcial), f = e.adulto ? 1 - Mth.clamp((i - 5) / (ESFRIA - 5), 0, 1) : Mth.clamp(i / (e.estoura * 0.45f), 0, 1);
		return f * f * (3 - 2 * f);
	}

	/** De quantas vezes é o tamanho dele agora. */
	public static float tamanho(GaloEntity g, float parcial) {
		final Evoluindo e = TODOS.isEmpty() ? null : TODOS.get(g);
		if (e == null)
			return 1;
		final float i = e.idade(parcial);
		if (e.adulto) { // chega do tamanho do pequeno, passa um pouco do dele e assenta
			final float f = Mth.clamp(i / CRESCE, 0, 1), passa = 0.14f * Mth.sin(Mth.clamp((i - CRESCE * 0.6f) / 12, 0, 1) * Mth.PI);
			return Mth.lerp(1 - (1 - f) * (1 - f), cheio(e.cresce) / Math.max(1, e.cresce), 1) + passa;
		}
		return 1 + (cheio(e.cresce) - 1) * e.pulso(i);
	}

	/** Até onde o pequeno incha no último pulso: é daí que o adulto continua. */
	private static float cheio(float cresce) {
		return 1 + (Math.max(1, cresce) - 1) * 0.75f;
	}

	/** Os pulsos: vai e volta entre o tamanho dele e o que ele vai ter, cada vez mais depressa e cada vez mais longe. */
	private float pulso(float i) {
		final float f = Mth.clamp((i - estoura * 0.3f) / (estoura * 0.7f), 0, 1);
		return f <= 0 ? 0 : (0.25f + 0.75f * f) * (0.5f - 0.5f * Mth.cos(fase(f)));
	}

	private static float fase(float f) {
		return Mth.TWO_PI * (2 * f + 4.5f * f * f);
	}

	// ---------------------------------------------------------------- as penas

	private void tick() {
		if (adulto || quem.isRemoved())
			return;
		final int i = (int) idade(0);
		final float f = Mth.clamp(i / (float) estoura, 0, 1);
		final int quantas = EfeitosDosGolpes.leves() ? PENAS / 3 : PENAS, ja = Math.round(quantas * Math.min(1, f / 0.8f));
		while (casulo.size() < ja)
			casulo.add(pena(casulo.size(), quantas));
		final int agora = (int) (fase(Mth.clamp((i - estoura * 0.3f) / (estoura * 0.7f), 0, 1)) / Mth.TWO_PI);
		if (agora > pulsos) {
			pulsos = agora;
			som(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 0.7f + 0.16f * agora);
			som(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.5f, Math.min(2, 0.6f + 0.18f * agora));
		}
		if (i == estoura - 12)
			som(SoundEvents.BEACON_ACTIVATE, 0.7f, 1.7f);
	}

	/** Uma pena chega de longe, dando voltas, e toma o lugar dela na casca do casulo. */
	private Peca pena(int qual, int quantas) {
		final var mundo = (net.minecraft.client.multiplayer.ClientLevel) quem.level();
		final int[] tons = Efeitos.get().paleta(elemento);
		final int vaga = qual * 23 % quantas; // salteado: a casca fecha por igual, e não de cima para baixo
		final double alto = 1 - 2 * (vaga + 0.5) / quantas, comeca = vaga * 2.39996, jeito = 0.92 + 0.16 * mundo.random.nextDouble();
		final int nasceu = (int) idade(0);
		final double tam = 0.2 + 0.11 * quem.getBbHeight() * cresce * 0.5;
		final Peca p = new Peca(mundo, "pluma", elemento, onde(comeca, alto, jeito, 0, 0));
		if (qual % 3 == 0) // de três em três, uma clara: o casulo parece aceso por dentro
			p.cores(new int[] { tons[2], tons[3], Soltas.mistura(tons[3], 0xFFFFFF, 0.35f), Soltas.mistura(tons[4], 0xFFFFFF, 0.5f), 0xFFFFFF });
		return EfeitosDosGolpes.solta(p.tam(tam * 0.7, tam).vive(estoura - nasceu + 30).beiras(4, 6).fica().guia((x, idade) -> {
			final float f = Mth.clamp((nasceu + idade) / (float) estoura, 0, 1), veio = Mth.clamp(idade / 16f, 0, 1);
			final double giro = 0.055 * (nasceu + idade) + 5.5 * f * f * f;
			final Vec3 la = onde(comeca + giro, alto, jeito, veio * veio * (3 - 2 * veio), f), depois = onde(comeca + giro + 0.12, alto, jeito, veio * veio * (3 - 2 * veio), f);
			x.vai(la);
			x.eixo(depois.subtract(la).add(0, 0.03, 0));
		}));
	}

	/** Um ponto da casca: {@code veio} de 0 (longe) a 1 (no lugar); com o tempo a casca aperta e, com o corpo, incha. */
	private Vec3 onde(double angulo, double alto, double jeito, double veio, float f) {
		final double h = quem.getBbHeight() * tamanho(quem, 0), l = Math.max(quem.getBbWidth(), 0.6) * tamanho(quem, 0), casca = Math.sqrt(Math.max(0.05, 1 - alto * alto));
		final double raio = Mth.lerp(veio, l * 0.9 + 3.2, (l * 0.62 + 0.42 - 0.2 * f) * casca * jeito), y = h * 0.5 + alto * (h * 0.58 + 0.12) + (1 - veio) * 0.8;
		return quem.position().add(Math.cos(angulo) * raio, Math.max(0.08, y), Math.sin(angulo) * raio);
	}

	/** O estouro: cada pena sai para fora de onde estava, gira e cai devagar. */
	private void abrir(Evoluindo dele) {
		final Vec3 meio = quem.position().add(0, dele.quem.getBbHeight() * 0.45, 0);
		for (Peca p : casulo) {
			if (p.morta())
				continue;
			final Vec3 v = p.onde(1).subtract(meio), para = v.lengthSqr() < 1e-4 ? new Vec3(0, 1, 0) : v.normalize();
			final double forca = 0.26 + 0.22 * quem.getRandom().nextDouble();
			p.larga().anda(para.scale(forca).add(0, 0.12, 0)).peso(0.22, 0.9).tomba(new Vec3(para.z, 0.4, -para.x), 0, 0.35);
			p.some(26 + quem.getRandom().nextInt(16));
		}
	}

	/** Para as provas: quantas penas há em volta deste (0 = nada acontece). */
	public static int testePenas(GaloEntity g) {
		final Evoluindo e = TODOS.get(g);
		return e == null ? 0 : (int) e.casulo.stream().filter(p -> !p.morta()).count();
	}
}
