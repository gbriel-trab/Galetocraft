package br.galetocraft.client.tela;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import br.galetocraft.entidade.GaloEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A câmera da Rinha: quem luta pode ver de onde quiser. No começo ela está nos olhos do treinador; quando os golpes acontecem, ela
 * avança até os dois encherem a cena, virada um pouco para quem age, e depois volta;
 * arrastar o mouse (ou A e D) gira em volta da roda, a roda do mouse (ou W e S) aproxima, e a tecla C passa pelos ângulos prontos.
 * O treinador continua parado no lugar dele, e aparece na cena quando a câmera sai dos seus olhos.
 * <p>
 * O golpe que só uma espécie sabe tem câmera própria: um corte para perto de quem o faz, outro para onde ele bate, e volta. Acontece na
 * primeira vez de cada golpe em cada Rinha; quem está mexendo na câmera, ou pediu golpes leves, não é interrompido.
 */
final class CamaraDaRinha {
	enum Angulo { CINEMA, DE_TRAS, DO_ALTO, DA_FRENTE, LIVRE }

	/** Ela gira em volta de um ponto: giro e descida em graus, distância em blocos. */
	private record Orbita(Vec3 foco, float giro, float desce, double longe) {
		Vec3 onde() {
			return foco.subtract(Vec3.directionFromRotation(desce, giro).scale(longe));
		}
	}

	/** O ângulo que a pessoa escolheu por último vale para a próxima Rinha. */
	private static Angulo preferido = Angulo.CINEMA;
	private static final double PERTO = 2.2, LONGE = 16;
	private static final float RASO = -12, FUNDO = 86;
	/** No cinema: o mínimo que ela anda para a frente, quanto se vira para quem age (0 a 1) e quanto da largura da tela os dois ocupam. */
	private static final double CHEGA = 0.08, VIRA = 0.35, ENCHE = 0.82;
	/** Mais alto que isto, ele não cabe na cena dos outros: a câmera se afasta e mira mais em cima. */
	private static final double GIGANTE = 3.6;
	/** Até onde chega o treinador de braço esticado, com a Pena na mão, em blocos (da cintura dele). */
	private static final double BRACO = 3.4;
	/** Por segundo: as teclas que giram, que inclinam e que aproximam. */
	private static final float GIRA = 100, INCLINA = 60;
	private static final double ANDA = 7;

	/** Os cortes de um golpe só dele. {@code bate}: o tique do mundo em que ele acerta. {@code lado}: de que lado da luta a câmera fica (1 ou −1). */
	private record Especial(GaloEntity de, GaloEntity em, double comecou, double bate, int lado) {}

	/** Tiques: quanto antes da batida vem o segundo corte, quanto ele fica depois dela, e o preparo mais curto que ganha o primeiro. */
	private static final double ANTES = 6, FICA = 17, PREPARO = 14;

	private @Nullable Especial especial;
	/** Tique em que os cortes acabam: um pouco depois da última pancada. */
	private double acaba;
	/** Em que corte ela está: 0 = nenhum, 1 = quem faz, 2 = o impacto. */
	private int corte;
	private final java.util.Set<String> jaMostrou = new java.util.HashSet<>();

	private Angulo angulo = preferido;
	private @Nullable Orbita orbita;
	/** De onde ela está mostrando agora, a caminho de onde deve estar. */
	private @Nullable Vec3 onde;
	private float giro, desce;
	private double acao;
	private long antes;
	private @Nullable Vec3 ator;
	/** Onde os dois ficam quando ninguém está no meio de um golpe. */
	private @Nullable Vec3 lugarMeu, lugarDele;
	private double alturaMeu = 1, alturaDele = 1;
	/** A altura do maior dos dois como ele é desenhado, com a asa erguida: é ela que tem de caber na tela. */
	private double maior = 1;
	/** As teclas que estão embaixo: girar (−1 a 1), inclinar e aproximar. */
	private int girando, inclinando, chegando;
	private long mudouEm;

	Angulo angulo() {
		return angulo;
	}

	/** Há quanto tempo o ângulo mudou, em milésimos. */
	long mudouFaz() {
		return mudouEm == 0 ? Long.MAX_VALUE : System.currentTimeMillis() - mudouEm;
	}

	/** O próximo ângulo pronto. De um ângulo livre, volta para os olhos. */
	void proximo() {
		final Angulo[] prontos = { Angulo.CINEMA, Angulo.DE_TRAS, Angulo.DO_ALTO, Angulo.DA_FRENTE };
		ir(angulo == Angulo.LIVRE ? Angulo.CINEMA : prontos[(angulo.ordinal() + 1) % prontos.length]);
	}

	void ir(Angulo qual) {
		angulo = qual;
		orbita = null;
		mudouEm = System.currentTimeMillis();
		if (qual != Angulo.LIVRE)
			preferido = qual;
	}

	static void testeVoltar() {
		preferido = Angulo.CINEMA;
	}

	/** Começou um golpe que só esta espécie sabe: bate daqui a tantos tiques. */
	void golpe(String qual, GaloEntity de, GaloEntity em, int ticks) {
		final Minecraft mc = Minecraft.getInstance();
		if (angulo == Angulo.LIVRE || de == em || mc.player == null || !jaMostrou.add(qual + de.getId()))
			return;
		final Vec3 eixo = em.position().subtract(de.position()), ate = mc.player.position().subtract(de.position());
		final double agora = de.level().getGameTime();
		especial = new Especial(de, em, agora, agora + ticks, eixo.x * ate.z - eixo.z * ate.x >= 0 ? 1 : -1);
		acaba = agora + ticks + FICA;
	}

	/** O golpe dele ainda não acabou: outra pancada daqui a tantos tiques. */
	void segue(GaloEntity de, int ticks) {
		if (especial != null && especial.de == de)
			acaba = de.level().getGameTime() + ticks + FICA;
	}

	/** Em que corte de um golpe especial ela está: 0 = nenhum, 1 = quem faz, 2 = o impacto. */
	int corte() {
		return corte;
	}

	/** O corte deste instante, ou null se não há golpe especial acontecendo. */
	private MostraOMundo.@Nullable Camara cortar(LocalPlayer eu, float tick) {
		final Especial e = especial;
		final double t = e == null ? 0 : e.de.level().getGameTime() + tick;
		if (e == null || t > acaba || e.de.isRemoved() || e.em.isRemoved() || angulo == Angulo.LIVRE) {
			if (corte != 0) { // volta de uma vez, como veio
				onde = null;
				corte = 0;
			}
			especial = null;
			return null;
		}
		final Vec3 de = br.galetocraft.client.golpe.EfeitosDosGolpes.corpo(e.de), em = e.em.position().add(0, 0.5 * e.em.alturaDoDesenho(), 0);
		final Vec3 eixo = em.subtract(e.de.position()).multiply(1, 0, 1), rumo = eixo.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : eixo.normalize();
		final Vec3 lado = new Vec3(-rumo.z, 0, rumo.x).scale(e.lado);
		final Minecraft mc = Minecraft.getInstance();
		final double emPe = Math.tan(Math.toRadians(mc.options.fov().get() / 2.0));
		final Vec3 foco, quer;
		if (t < e.bate - ANTES && e.bate - e.comecou >= PREPARO) {
			// de frente e de baixo, chegando devagar: ele enche a tela, e a câmera fica sempre entre ele e o outro, que assim não o tapa
			final double h = Math.max(1, e.de.alturaDoDesenho()), anda = (t - e.comecou) / (e.bate - e.comecou), longe = Mth.lerp(anda, 0.95, 0.68) * h / emPe + 0.35 * e.de.getBbWidth();
			final double frente = Math.min(0.72 * longe, Math.max(0.1, em.subtract(de).dot(rumo) - 0.5 * e.em.getBbWidth() - 0.7));
			foco = de.add(0, 0.1 * h, 0);
			quer = foco.add(rumo.scale(frente)).add(lado.scale(Math.sqrt(longe * longe - frente * frente))).add(0, -0.3 * h, 0);
			corte = 1;
		} else {
			// de lado, com os dois na cena de ponta a ponta, um pouco virada para quem leva
			final double h = Math.max(e.de.alturaDoDesenho(), e.em.alturaDoDesenho()), larga = 0.5 * (eixo.length() + 0.5 * e.de.getBbWidth() + 0.5 * e.em.getBbWidth());
			final double deitada = emPe * mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight()), longe = Math.max(1.25 * larga / deitada, 0.85 * h / emPe) + 0.5 * e.em.getBbWidth();
			foco = e.de.position().add(0, 0.5 * h, 0).lerp(em, 0.55);
			// quem é largo como a Glacibala ou o Nidhárok é visto do lado de quem leva: de trás, as asas dele tapariam o golpe
			quer = foco.add(lado.scale(0.95 * longe)).add(rumo.scale((e.de.getBbWidth() > 1.9 ? 0.22 : -0.3) * longe)).add(0, 0.12 * h, 0);
			corte = 2;
		}
		final HitResult bateu = eu.level().clip(new ClipContext(foco, quer, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, eu));
		Vec3 p = bateu.getType() == HitResult.Type.MISS ? quer : foco.lerp(bateu.getLocation(), 0.92);
		final double chao = Math.min(e.de.getY(), e.em.getY()) + 0.35;
		if (p.y < chao)
			p = new Vec3(p.x, chao, p.z);
		if (p.distanceTo(foco) < 1.2) // uma parede colada: não há de onde ver
			return null;
		final Vec3 para = foco.subtract(p);
		onde = p;
		giro = giroDe(para);
		desce = desceDe(para);
		return new MostraOMundo.Camara(p, giro, desce, !naFrente(eu, p, foco));
	}

	/**
	 * O treinador está entre a câmera e o que ela mostra? Ele então não aparece: assim de perto, taparia a luta. Colado na câmera, ele também some
	 * quando está de lado: o braço que manda o golpe e a Pena que está na mão atravessariam a cena.
	 */
	private static boolean naFrente(LocalPlayer eu, Vec3 daqui, Vec3 foco) {
		final Vec3 ate = foco.subtract(daqui), dele = eu.position().add(0, 1, 0).subtract(daqui);
		final double reto = dele.normalize().dot(ate.normalize());
		return dele.length() < ate.length() && reto > 0.55 || dele.length() < BRACO && reto > -0.3;
	}

	void teclas(int girar, int inclinar, int chegar) {
		girando = girar;
		inclinando = inclinar;
		chegando = chegar;
	}

	/** A pessoa arrastou o mouse este tanto, em pontos da tela. */
	void arrastou(double dx, double dy) {
		soltar();
		if (orbita != null)
			orbita = new Orbita(orbita.foco, orbita.giro + (float) dx * 0.7f, Mth.clamp(orbita.desce + (float) dy * 0.5f, RASO, FUNDO), orbita.longe);
	}

	/** A roda do mouse: um passo para perto (positivo) ou para longe. */
	void rodou(double passos) {
		soltar();
		if (orbita != null)
			orbita = new Orbita(orbita.foco, orbita.giro, orbita.desce, Mth.clamp(orbita.longe * Math.pow(0.88, passos), PERTO, LONGE));
	}

	/** Daqui em diante quem manda é a pessoa, a partir de onde a câmera está. */
	private void soltar() {
		if (angulo == Angulo.LIVRE || onde == null)
			return;
		if (orbita == null) {
			final Vec3 meio = lugarMeu != null && lugarDele != null ? lugarMeu.lerp(lugarDele, 0.5).add(0, 1, 0) : onde.add(Vec3.directionFromRotation(desce, giro).scale(5));
			final double longe = Mth.clamp(meio.distanceTo(onde), PERTO, LONGE);
			orbita = new Orbita(onde.add(Vec3.directionFromRotation(desce, giro).scale(longe)), giro, desce, longe);
		}
		angulo = Angulo.LIVRE;
	}

	/** Uma vez por quadro. */
	MostraOMundo.@Nullable Camara quadro(JsonObject estado, float tick) {
		final Minecraft mc = Minecraft.getInstance();
		final LocalPlayer eu = mc.player;
		if (eu == null || mc.level == null || !estado.has("arena"))
			return null;
		final long agora = System.nanoTime();
		final double dt = antes == 0 ? 0 : Math.min(0.1, (agora - antes) / 1e9);
		antes = agora;
		final JsonArray a = estado.getAsJsonArray("arena");
		final Vec3 meio = new Vec3(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble());
		final boolean agindo = estado.get("reproduzindo").getAsBoolean();
		final Entity meu = mc.level.getEntity(estado.get("corpoMeu").getAsInt()), dele = mc.level.getEntity(estado.get("corpoDele").getAsInt());
		if (!agindo || lugarMeu == null || lugarDele == null) {
			lugarMeu = meu == null ? lugarMeu : meu.position();
			lugarDele = dele == null ? lugarDele : dele.position();
		}
		alturaMeu = meu == null ? alturaMeu : meu.getBbHeight();
		alturaDele = dele == null ? alturaDele : dele.getBbHeight();
		maior = Math.max(desenho(meu, alturaMeu), desenho(dele, alturaDele));

		if (girando != 0 || inclinando != 0 || chegando != 0) {
			soltar();
			if (orbita != null)
				orbita = new Orbita(orbita.foco, orbita.giro + girando * GIRA * (float) dt, Mth.clamp(orbita.desce + inclinando * INCLINA * (float) dt, RASO, FUNDO),
						Mth.clamp(orbita.longe - chegando * ANDA * dt, PERTO, LONGE));
		}

		final MostraOMundo.Camara doGolpe = cortar(eu, tick);
		if (doGolpe != null)
			return doGolpe;
		final Vec3 olho = eu.getEyePosition(tick), quer;
		final float giroQuer, desceQuer;
		if (angulo == Angulo.CINEMA) {
			acao += ((agindo ? 1 : 0) - acao) * (1 - Math.exp(-3 * dt));
			final Entity quem = agindo ? quemAge(estado, meu, dele) : null;
			final Vec3 entre = entreOsDois(meio), alvo = quem == null ? entre : quem.getBoundingBox().getCenter();
			ator = ator == null ? alvo : ator.lerp(alvo, 1 - Math.exp(-4 * dt));
			final Vec3 rumo = entre.lerp(ator, VIRA);
			final double ate = Math.max(0.1, olho.distanceTo(entre)), cabe = queCabe(mc, olho, entre);
			// um gigante não cabe na vista do treinador: ela recua, por cima da cabeça dele, e fica lá com golpe ou sem
			final double recua = maior > GIGANTE ? Math.max(0, cabe - ate) : 0;
			final double f = recua > 0 ? 1 : acao < 0.01 ? 0 : acao;
			quer = recua > 0 ? recuando(eu, olho, entre, recua) : olho.lerp(rumo, f * Math.max(CHEGA, 1 - cabe / ate));
			final Vec3 para = (recua > 0 ? entre.lerp(ator, 0.4 * VIRA) : rumo).subtract(quer);
			giroQuer = Mth.rotLerp((float) f, eu.getViewYRot(tick), giroDe(para));
			desceQuer = Mth.lerp((float) f, eu.getViewXRot(tick), desceDe(para));
		} else {
			if (orbita == null)
				orbita = pronta(meio, olho, meu, dele);
			final Vec3 livre = semParede(eu, orbita, meio, a.get(3).getAsDouble()), para = orbita.foco.subtract(livre);
			quer = livre;
			giroQuer = para.lengthSqr() < 1e-4 ? orbita.giro : giroDe(para);
			desceQuer = para.lengthSqr() < 1e-4 ? orbita.desce : desceDe(para);
		}
		if (onde == null || onde.distanceToSqr(quer) > 40 * 40) {
			onde = quer;
			giro = giroQuer;
			desce = desceQuer;
		} else {
			final double k = 1 - Math.exp(-(angulo == Angulo.LIVRE ? 18 : 7) * dt);
			onde = onde.distanceToSqr(quer) < 1e-5 ? quer : onde.lerp(quer, k);
			giro = Math.abs(Mth.wrapDegrees(giroQuer - giro)) < 0.05f ? giroQuer : Mth.rotLerp((float) k, giro, giroQuer);
			desce = Math.abs(desceQuer - desce) < 0.05f ? desceQuer : Mth.lerp((float) k, desce, desceQuer);
		}
		return new MostraOMundo.Camara(onde, giro, desce, angulo != Angulo.CINEMA && onde.distanceToSqr(olho) > 2.2 * 2.2);
	}

	/** Dos olhos do treinador para trás e um pouco para cima, até uma parede. */
	private static Vec3 recuando(LocalPlayer eu, Vec3 olho, Vec3 entre, double quanto) {
		final Vec3 quer = olho.add(olho.subtract(entre).multiply(1, 0, 1).normalize().scale(quanto)).add(0, 0.35 * quanto, 0);
		final HitResult bateu = eu.level().clip(new ClipContext(olho, quer, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, eu));
		return bateu.getType() == HitResult.Type.MISS ? quer : olho.lerp(bateu.getLocation(), 0.85);
	}

	private static double desenho(@Nullable Entity e, double senao) {
		return e instanceof GaloEntity g ? g.alturaDoDesenho() : senao;
	}

	/** O meio dos dois, na altura do peito do maior. */
	private Vec3 entreOsDois(Vec3 meio) {
		return lugarMeu == null || lugarDele == null ? meio.add(0, 1, 0) : lugarMeu.lerp(lugarDele, 0.5).add(0, 0.5 * maior, 0);
	}

	/** De que distância os dois cabem na cena sem sobrar mundo em volta, visto daqui, com a tela e o campo de visão de quem joga. */
	private double queCabe(Minecraft mc, Vec3 olho, Vec3 entre) {
		final double alto = maior, emPe = Math.tan(Math.toRadians(mc.options.fov().get() / 2.0));
		final double deitado = emPe * mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
		double lado = 0, fundo = 0;
		if (lugarMeu != null && lugarDele != null) {
			final Vec3 v = lugarDele.subtract(lugarMeu).scale(0.5), r = entre.subtract(olho).multiply(1, 0, 1).normalize();
			lado = Math.abs(v.x * r.z - v.z * r.x);
			fundo = Math.abs(v.x * r.x + v.z * r.z);
		}
		// a cauda e as asas passam da caixa do corpo: uma altura inteira de folga de cada lado
		return Math.max((lado + alto) / (ENCHE * deitado), alto / (0.98 * emPe)) + 0.85 * fundo;
	}

	/** Um palmo acima da cabeça de um dos dois, onde ele luta (e não onde o golpe o levou agora). */
	@Nullable Vec3 cabeca(boolean adversario) {
		final Vec3 pe = adversario ? lugarDele : lugarMeu;
		return pe == null ? null : pe.add(0, (adversario ? alturaDele : alturaMeu) + 0.3, 0);
	}

	/** De quem a câmera chega perto: quem apanhou ou se curou agora; sem nada disso, ninguém. */
	private static @Nullable Entity quemAge(JsonObject estado, @Nullable Entity meu, @Nullable Entity dele) {
		if (!estado.has("evento"))
			return null;
		return "meu".equals(estado.getAsJsonObject("evento").get("lado").getAsString()) ? meu : dele;
	}

	private Orbita pronta(Vec3 meio, Vec3 olho, @Nullable Entity meu, @Nullable Entity dele) {
		final float daqui = giroDe(meio.subtract(olho));
		final double sobra = Math.max(0, maior - GIGANTE);
		return switch (angulo) {
			case DE_TRAS -> {
				if (lugarMeu == null || lugarDele == null || meu == null || dele == null)
					yield new Orbita(meio.add(0, 1, 0), daqui, 18, 7);
				final Vec3 v = lugarDele.subtract(lugarMeu);
				final double altura = Math.max(desenho(meu, 1), desenho(dele, 1));
				yield new Orbita(lugarMeu.lerp(lugarDele, 0.55).add(0, 0.45 * altura, 0), giroDe(v) + 24, 17, 0.55 * v.horizontalDistance() + 2.4 + 0.8 * altura);
			}
			case DO_ALTO -> new Orbita(meio.add(0, 0.5 + 0.3 * sobra, 0), daqui, 55, 9 + 1.3 * sobra);
			case DA_FRENTE -> new Orbita(meio.add(0, 0.6 + 0.3 * sobra, 0), daqui + 148, 33, 8 + 1.3 * sobra);
			default -> new Orbita(meio.add(0, 1, 0), daqui, 15, 7);
		};
	}

	/** Uma parede no caminho segura a câmera antes dela; e por cima da cerca e do feno ela sobe, para não olhar de dentro deles. */
	private static Vec3 semParede(LocalPlayer eu, Orbita o, Vec3 meio, double raio) {
		Vec3 p = o.onde();
		final double doMeio = p.subtract(meio).horizontalDistance();
		if (doMeio > raio - 0.9 && doMeio < raio + 2.4 && p.y < meio.y + 3.4)
			p = new Vec3(p.x, meio.y + 3.4, p.z);
		final HitResult bateu = eu.level().clip(new ClipContext(o.foco, p, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, eu));
		if (bateu.getType() == HitResult.Type.MISS)
			return p;
		final Vec3 ate = bateu.getLocation().subtract(o.foco);
		return o.foco.add(ate.scale(Math.max(0, 1 - 0.3 / Math.max(0.3, ate.length()))));
	}

	/** Este está colado na câmera, tapando a luta? */
	boolean tapa(Entity quem, JsonObject estado) {
		if (angulo == Angulo.CINEMA && corte == 0 || onde == null || !(quem instanceof GaloEntity) || quem.getId() == estado.get("corpoMeu").getAsInt() || quem.getId() == estado.get("corpoDele").getAsInt())
			return false;
		return quem.getBoundingBox().getCenter().distanceTo(onde) < 0.8 + quem.getBbWidth();
	}

	private static float giroDe(Vec3 v) {
		return (float) Math.toDegrees(Math.atan2(-v.x, v.z));
	}

	private static float desceDe(Vec3 v) {
		return (float) -Math.toDegrees(Math.atan2(v.y, v.horizontalDistance()));
	}
}
