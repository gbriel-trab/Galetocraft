package br.galetocraft.client.golpe;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.Efeitos;
import br.galetocraft.entidade.GaloEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Um golpe acontecendo: quem bate, quem leva, a receita e o relógio. Os gestos ({@link Gestos}) marcam aqui o que fazer em cada tick.
 * Tudo é desenhado no computador de quem vê; o servidor só avisa quando começou, em quantos ticks bate e quando bateu.
 */
final class Cena {
	private record Tarefa(int de, int ate, boolean viagem, IntConsumer faz) {}

	final ClientLevel mundo;
	final Efeitos.Receita receita;
	final GaloEntity eu, ele;
	final RandomSource rnd;
	/** O relógio da cena e o tick em que o golpe bate. */
	int t, bate;
	/** 1 = normal; muda com a força do golpe e com o quanto ele machuca. */
	double tamanho;
	/** Quantas vezes já bateu. */
	int batidas;
	private boolean fim;
	private int parada;
	private final List<Tarefa> tarefas = new ArrayList<>();

	Cena(ClientLevel mundo, Efeitos.Receita receita, String qual, GaloEntity eu, GaloEntity ele, int ticks) {
		this.mundo = mundo;
		this.receita = receita;
		this.eu = eu;
		this.ele = ele;
		this.bate = ticks;
		this.tamanho = receita.forca();
		this.rnd = RandomSource.create(qual.hashCode() * 31L + eu.getId());
	}

	// ------------------------------------------------------------------ o relógio

	/** Faz isto em cada tick de {@code de} até antes de {@code ate} (no relógio da cena); quem faz recebe há quantos ticks começou. */
	void durante(int de, int ate, IntConsumer faz) {
		marcar(de, ate, false, faz);
	}

	/** O mesmo, para o que vem antes da batida: se o golpe errar ou bater mais cedo, para. */
	void caminho(int de, int ate, IntConsumer faz) {
		marcar(de, ate, true, faz);
	}

	private void marcar(int de, int ate, boolean viagem, IntConsumer faz) {
		final Tarefa nova = new Tarefa(Math.max(t, de), Math.max(t + 1, ate), viagem, faz);
		tarefas.add(nova);
		if (nova.de == t)
			faz.accept(0);
	}

	void daqui(int ticks, Runnable faz) {
		durante(t + ticks, t + ticks + 1, i -> faz.run());
	}

	void tick() {
		t++;
		for (Tarefa a : new ArrayList<>(tarefas))
			if (t >= a.de && t < a.ate && t > 0)
				a.faz.accept(t - a.de);
		tarefas.removeIf(a -> t >= a.ate - 1);
		parada = tarefas.isEmpty() ? parada + 1 : 0;
	}

	/** Outra batida da mesma ação vem aí. */
	void deNovo(int ticks) {
		bate = t + ticks;
		fim = false;
	}

	void bateu() {
		bate = t;
		batidas++;
		tarefas.removeIf(Tarefa::viagem);
		fim = true;
	}

	void errou() {
		tarefas.removeIf(Tarefa::viagem);
		fim = true;
	}

	boolean acabou() {
		return !eu.isAlive() && !ele.isAlive() || fim && tarefas.isEmpty() && parada > 40 || t > bate + 200;
	}

	// ------------------------------------------------------------------ os lugares

	double altura(GaloEntity g) {
		return g.getBbHeight();
	}

	/** O tamanho dos desenhos em volta deste galeto: os grandes pedem efeitos grandes. */
	double corpo(GaloEntity g) {
		return Mth.clamp(Math.max(g.getBbWidth() * 0.85, g.getBbHeight() * 0.62), 0.6, 2.2);
	}

	double porte() {
		return corpo(ele) * tamanho;
	}

	/** O quanto uma pancada vem para a frente para aparecer por cima do corpo deste galeto ({@link Tinta#frente}). */
	double capa(GaloEntity g) {
		return 0.35 + 0.85 * corpo(g);
	}

	Vec3 pes(GaloEntity g) {
		return g.position().add(0, 0.04, 0);
	}

	Vec3 meio(GaloEntity g) {
		return g.position().add(0, g.getBbHeight() * 0.5, 0);
	}

	Vec3 alto(GaloEntity g) {
		return g.position().add(0, g.getBbHeight() * 1.12, 0);
	}

	private static Vec3 frenteDe(GaloEntity g) {
		return Vec3.directionFromRotation(0, g.yBodyRot);
	}

	/** Um ponto do corpo pelo nome que a receita usa. */
	Vec3 ponto(GaloEntity g, String qual) {
		final double h = g.getBbHeight();
		final Vec3 f = frenteDe(g), p = g.position();
		return switch (qual) {
			case "bico" -> {
				final double[] b = Efeitos.get().bico(g.especie());
				yield p.add(f.x * b[1] * h, b[0] * h, f.z * b[1] * h);
			}
			case "peito" -> p.add(f.x * 0.24 * h, h * 0.45, f.z * 0.24 * h);
			case "pes" -> p.add(f.x * 0.12 * h, 0.12, f.z * 0.12 * h);
			case "cauda" -> p.add(-f.x * 0.4 * h, h * 0.55, -f.z * 0.4 * h);
			case "alto" -> p.add(0, h * 1.45, 0);
			default -> meio(g);
		};
	}

	/** Do que bate para o que leva, no chão. Quando os dois são o mesmo, para onde ele olha. */
	Vec3 rumo() {
		final Vec3 d = ele.position().subtract(eu.position());
		return eu == ele || d.horizontalDistanceSqr() < 1e-4 ? frenteDe(eu) : new Vec3(d.x, 0, d.z).normalize();
	}

	Vec3 lado() {
		final Vec3 d = rumo();
		return new Vec3(-d.z, 0, d.x);
	}

	double sorte(double de, double ate) {
		return de + rnd.nextDouble() * (ate - de);
	}

	/** Uma direção qualquer. */
	Vec3 qualquer() {
		final double a = sorte(0, Math.PI * 2), y = sorte(-1, 1), r = Math.sqrt(1 - y * y);
		return new Vec3(Math.cos(a) * r, y, Math.sin(a) * r);
	}

	Vec3 roda(double angulo, double raio, double y) {
		return new Vec3(Math.cos(angulo) * raio, y, Math.sin(angulo) * raio);
	}

	// ------------------------------------------------------------------ o pincel

	/** Quantos soltar, pela opção de partículas do jogo. Os desenhos grandes aparecem sempre. */
	int quantos(double n) {
		final ParticleStatus s = Minecraft.getInstance().options.particles().get();
		return (int) Math.max(1, Math.round(n * (s == ParticleStatus.ALL ? 1 : s == ParticleStatus.DECREASED ? 0.6 : 0.3)));
	}

	/** Um desenho nesta paleta, pronto para ajustar. Já está no mundo. */
	Tinta pinta(String desenho, String paleta, Vec3 onde) {
		final Tinta nova = new Tinta(mundo, imagens(desenho, paleta), onde);
		Minecraft.getInstance().particleEngine.add(nova);
		return nova;
	}

	Tinta pinta(String desenho, Vec3 onde) {
		return pinta(desenho, receita.paleta(), onde);
	}

	static TextureAtlasSprite[] imagens(String desenho, String paleta) {
		final TextureAtlas folha = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES);
		final int n = Math.max(1, Efeitos.get().quadros(desenho + "_" + paleta));
		final TextureAtlasSprite[] q = new TextureAtlasSprite[n];
		for (int i = 0; i < n; i++)
			q[i] = folha.getSprite(GaletocraftMod.id("golpe/" + desenho + "_" + paleta + "_" + i));
		return q;
	}

	void sons(String quando, Vec3 onde) {
		for (Efeitos.Som s : receita.sons())
			if (s.quando().equals(quando))
				BuiltInRegistries.SOUND_EVENT.get(Identifier.parse(s.qual())).ifPresent(som -> mundo.playLocalSound(onde.x, onde.y, onde.z, som.value(),
						SoundSource.NEUTRAL, s.volume(), s.tom() * (float) sorte(0.96, 1.04), false));
	}
}
