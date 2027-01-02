package br.galetocraft.client.golpe;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

import br.galetocraft.dados.Efeitos;
import br.galetocraft.entidade.GaloEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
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
	/** Os desenhos desta cena não podem piscar: a receita pede, ou ela é o aviso que sai por cima de um golpe que pede ({@link EfeitosDosGolpes#receber}). */
	boolean calmo;
	final GaloEntity eu, ele;
	final RandomSource rnd;
	/** O relógio da cena e o tick em que o golpe bate. */
	int t, bate;
	/** 1 = normal; muda com a força do golpe e com o quanto ele machuca. */
	double tamanho;
	/** Quantas vezes já bateu. */
	int batidas;
	/** O golpe chega por cima: pedra que cai, pisão, raio. */
	boolean deCima;
	/** Uma pancada no meio do golpe, longe de quem leva: tudo dela acontece neste ponto do chão, onde a lâmina bateu. */
	@org.jspecify.annotations.Nullable Vec3 fixo;
	/** É um golpe de um no outro, e não um sinal (estado, passiva, clima). A asa do Vésperon bate como golpe, mesmo sem ser um. */
	final boolean golpe;
	private boolean fim;
	private int parada;
	private final List<Tarefa> tarefas = new ArrayList<>();

	Cena(ClientLevel mundo, Efeitos.Receita receita, String qual, GaloEntity eu, GaloEntity ele, int ticks) {
		this.mundo = mundo;
		this.receita = receita;
		this.calmo = receita.calmo();
		this.eu = eu;
		this.ele = ele;
		this.bate = ticks;
		this.tamanho = receita.forca();
		this.golpe = eu != ele && (qual.equals("sinal:asa_caida") || !qual.startsWith("sinal:") && !qual.startsWith("fica"));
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

	/** Uma cena pequena, no chão, embaixo da ponta da arma de quem bate (ou nos pés, se ele não tiver arma). */
	Cena ondeAArmaBateu() {
		final Cena c = new Cena(mundo, receita, "fica", eu, eu, 0);
		final Vec3 ponta = Pontas.onde(eu, "arma");
		c.fixo = ponta == null ? eu.position() : new Vec3(ponta.x, eu.getY(), ponta.z);
		c.fim = true;
		return c;
	}

	// ------------------------------------------------------------------ os lugares

	double altura(GaloEntity g) {
		return g.alturaDoDesenho();
	}

	/** O tamanho dos desenhos em volta deste galeto: os grandes pedem efeitos grandes. */
	double corpo(GaloEntity g) {
		return Mth.clamp(Math.max(g.getBbWidth() * 0.85, altura(g) * 0.62), 0.6, 2.2);
	}

	double porte() {
		return corpo(ele) * tamanho;
	}

	/**
	 * Até onde um efeito em volta deste galeto cresce sem tapar a luta: menos de um terço da distância dos olhos de quem vê, e nunca menos
	 * que o corpo dele. De longe não muda nada; na câmera da Rinha, que chega perto, o punho gigante fica do tamanho do outro, e não da tela.
	 */
	double cabe(double tam, GaloEntity g) {
		final double longe = Minecraft.getInstance().gameRenderer.getMainCamera().position().distanceTo(meio(g));
		return Math.min(tam, Math.max(0.9 * corpo(g), 0.3 * longe));
	}

	Vec3 pes(GaloEntity g) {
		return (fixo != null ? fixo : g.position()).add(0, 0.04, 0);
	}

	Vec3 meio(GaloEntity g) {
		return (fixo != null ? fixo : g.position()).add(0, altura(g) * (fixo != null ? 0.18 : 0.5), 0);
	}

	Vec3 alto(GaloEntity g) {
		return g.position().add(0, altura(g) * 1.12, 0);
	}

	private static Vec3 frenteDe(GaloEntity g) {
		return Vec3.directionFromRotation(0, g.yBodyRot);
	}

	/** Onde fica, mais ou menos, um ponto do corpo pelo nome que a receita usa. */
	private Vec3 parado(GaloEntity g, String qual) {
		final double h = altura(g);
		final Vec3 f = frenteDe(g), p = g.position();
		return switch (qual) {
			case "bico" -> {
				final double[] b = Efeitos.get().bico(g.especie());
				yield p.add(f.x * b[1] * h, b[0] * h, f.z * b[1] * h);
			}
			case "peito" -> p.add(f.x * 0.24 * h, h * 0.45, f.z * 0.24 * h);
			case "asas" -> p.add(f.x * 0.3 * h, h * 0.55, f.z * 0.3 * h);
			case "pes" -> p.add(f.x * 0.12 * h, 0.12, f.z * 0.12 * h);
			case "cauda" -> p.add(-f.x * 0.4 * h, h * 0.55, -f.z * 0.4 * h);
			case "alto" -> p.add(0, h * 1.45, 0);
			default -> meio(g);
		};
	}

	/** Onde está o astro ou a nuvem que este golpe pôs no céu: o raio pode sair dela. */
	java.util.function.Supplier<Vec3> noCeu;

	/** Um ponto do corpo do jeito que ele está agora, com a animação; se não der para saber, o lugar de sempre. */
	Vec3 ponto(GaloEntity g, String qual) {
		final Vec3 v = switch (qual) {
			case "pes" -> pe(g);
			case "ceu" -> noCeu == null ? null : noCeu.get();
			case "asas" -> asa(g);
			default -> Pontas.onde(g, qual);
		};
		return v != null ? v : parado(g, qual);
	}

	/** O pé que está batendo: o mais levantado e mais à frente. */
	private Vec3 pe(GaloEntity g) {
		return adiante(g, Pontas.onde(g, "pe_e"), Pontas.onde(g, "pe_d"));
	}

	private Vec3 asa(GaloEntity g) {
		return adiante(g, Pontas.onde(g, "asa_e"), Pontas.onde(g, "asa_d"));
	}

	private Vec3 adiante(GaloEntity g, Vec3 a, Vec3 b) {
		if (a == null || b == null)
			return a == null ? b : a;
		final Vec3 f = frenteDe(g).add(0, 0.7, 0);
		return a.subtract(g.position()).dot(f) > b.subtract(g.position()).dot(f) ? a : b;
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

	/** Quantos soltar, pela opção de partículas do jogo e pela dos golpes ({@link EfeitosDosGolpes#leves}). Um golpe calmo solta metade. Os desenhos grandes aparecem sempre. */
	int quantos(double n) {
		final ParticleStatus s = Minecraft.getInstance().options.particles().get();
		final double parte = s == ParticleStatus.MINIMAL || EfeitosDosGolpes.leves() ? 0.3 : s == ParticleStatus.DECREASED ? 0.6 : 1;
		return (int) Math.max(1, Math.round(n * parte * (calmo ? 0.5 : 1)));
	}

	/** Uma coisa 3D nesta paleta, pronta para ajustar. Já está no mundo. */
	Peca pinta(String coisa, String paleta, Vec3 onde) {
		return EfeitosDosGolpes.solta(switch (coisa) {
			case "anel" -> new Roda(mundo, Roda.Jeito.ANEL, paleta, onde);
			case "aro" -> new Roda(mundo, Roda.Jeito.ARO, paleta, onde);
			case "circulo" -> new Roda(mundo, Roda.Jeito.CIRCULO, paleta, onde);
			default -> new Peca(mundo, coisa, paleta, onde).calma(calmo);
		});
	}

	/** O filme deste jeito ("batida", "coluna", "bola", "onda", "aura", "corte", "sopro", "feixe") na matéria desta paleta. */
	static String daMateria(String jeito, String paleta) {
		final String f = Efeitos.get().familia(paleta), nome = f + "_" + jeito;
		return Modelo.existe(nome) ? nome : EMPRESTA.getOrDefault(f, "neutro") + "_" + jeito;
	}

	/** Quem não tem um filme próprio usa o do vizinho, com a cor dele. */
	private static final java.util.Map<String, String> EMPRESTA = java.util.Map.of("som", "ar", "neutro", "luz", "ar", "agua", "terra", "fogo", "veneno", "agua");

	/** Um filme de cubinhos, que toca uma vez no tempo certo dele. {@code tam}: metade do tamanho inteiro, em blocos. */
	Peca filme(String nome, String paleta, Vec3 onde, double tam) {
		return EfeitosDosGolpes.solta(new Peca(mundo, nome, paleta, onde)).calma(calmo).tam(tam).vive(Modelo.de(nome).quantos()).beiras(0, 0);
	}

	/** Um filme que veste o corpo deste galeto, dos pés à cabeça, e anda com ele. {@code miolo}: quantos cubinhos vão do meio até a parte de dentro dele. */
	Peca veste(GaloEntity g, String nome, String paleta, double miolo, double folga) {
		final double larga = Math.max(g.getBbWidth() * 0.62, 0.42) * folga, alta = Math.max(0.75, altura(g) * 1.12) * folga, cubo = 2.0 / Modelo.INTEIRO;
		final Modelo m = Modelo.de(nome);
		final double tam = larga / (miolo * cubo);
		return EfeitosDosGolpes.solta(new Peca(mundo, nome, paleta, pes(g))).calma(calmo).tam(tam).forma(1, alta / (m.medida(1) * tam), 1).vive(m.quantos()).beiras(0, 0).guia((t, idade) -> t.vai(pes(g)));
	}

	/** O filme de um golpe que passa em arco em volta de quem levou, do lado de quem bateu. {@code inclina}: 0 = deitado, 90 = de baixo para cima. */
	Peca fio(String nome, String paleta, double tam, double inclina) {
		final double a = Math.toRadians(inclina);
		final Vec3 frente = rumo().scale(-1), corre = lado().scale(Math.cos(a)).add(0, Math.sin(a), 0);
		return filme(nome, paleta, meio(ele).add(frente.scale(0.34 * tam)), tam).eixo(frente).costas(corre.scale(-1), corre.scale(-1));
	}

	/** Daqui para os olhos de quem vê. */
	Vec3 paraCamera(Vec3 daqui) {
		final Vec3 d = Minecraft.getInstance().gameRenderer.getMainCamera().position().subtract(daqui);
		return d.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : d.normalize();
	}

	/** Onde a pancada encosta: na frente do corpo de quem leva, ou em cima dele. */
	Vec3 encosta() {
		return deCima ? ele.position().add(0, altura(ele), 0) : meio(ele).subtract(rumo().scale(fundo(ele)));
	}

	/** Do meio do corpo até a frente dele. */
	double fundo(GaloEntity g) {
		return Math.max(Efeitos.get().bico(g.especie())[1] * altura(g) * 0.85, g.getBbWidth() * 0.5);
	}

	void sons(String quando, Vec3 onde) {
		for (Efeitos.Som s : receita.sons())
			if (s.quando().equals(quando))
				BuiltInRegistries.SOUND_EVENT.get(Identifier.parse(s.qual())).ifPresent(som -> mundo.playLocalSound(onde.x, onde.y, onde.z, som.value(),
						SoundSource.NEUTRAL, s.volume(), s.tom() * (float) sorte(0.96, 1.04), false));
	}
}
