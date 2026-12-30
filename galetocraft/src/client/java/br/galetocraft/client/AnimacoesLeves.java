package br.galetocraft.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import software.bernie.geckolib.animation.object.EasingType;
import software.bernie.geckolib.cache.animation.Animation;
import software.bernie.geckolib.cache.animation.BoneAnimation;
import software.bernie.geckolib.cache.animation.Keyframe;
import software.bernie.geckolib.cache.animation.KeyframeStack;
import software.bernie.geckolib.loading.math.MathValue;
import software.bernie.geckolib.loading.object.BakedAnimations;

/**
 * As mesmas animações, em menos memória. O GeckoLib guarda os três eixos de cada osso com todos os quadros-chave, mesmo os do eixo que
 * nunca se mexe, e uma lista vazia nova para cada quadro. Aqui, o eixo parado fica com um quadro só, o quadro que cai em cima da reta
 * entre os vizinhos some, e a lista vazia é a mesma para todos. O movimento não muda: a diferença máxima é menor que um centésimo de
 * grau, abaixo da precisão com que os clipes foram escritos.
 */
public final class AnimacoesLeves {
	/** Quanto um quadro pode sair da reta e ainda ser tirado: em radianos (0,005 grau), em pixels do modelo e em escala. */
	private static final double GIRO = Math.toRadians(0.005), LUGAR = 0.005, TAMANHO = 0.0005;
	private static final MathValue[] NADA = new MathValue[0];
	private static final AtomicLong ANTES = new AtomicLong(), DEPOIS = new AtomicLong();

	private AnimacoesLeves() {}

	public static BakedAnimations enxugar(BakedAnimations lidas) {
		if (lidas == null)
			return null;
		final Map<MathValue, Keyframe[]> parados = new HashMap<>();
		final Map<String, Animation> novas = new HashMap<>();
		lidas.animations().forEach((nome, a) -> {
			final BoneAnimation[] ossos = new BoneAnimation[a.boneAnimations().length];
			for (int i = 0; i < ossos.length; i++) {
				final BoneAnimation o = a.boneAnimations()[i];
				ossos[i] = new BoneAnimation(o.boneName().intern(), pilha(o.rotationKeyFrames(), GIRO, parados), pilha(o.positionKeyFrames(), LUGAR, parados), pilha(o.scaleKeyFrames(), TAMANHO, parados));
			}
			novas.put(nome, new Animation(a.name(), a.length(), a.loopType(), ossos, a.usedVariables(), a.keyframeMarkers()));
		});
		return new BakedAnimations(novas);
	}

	private static KeyframeStack pilha(KeyframeStack p, double folga, Map<MathValue, Keyframe[]> parados) {
		if (p.xKeyframes().length == 0 && p.yKeyframes().length == 0 && p.zKeyframes().length == 0)
			return KeyframeStack.EMPTY;
		return new KeyframeStack(eixo(p.xKeyframes(), folga, parados), eixo(p.yKeyframes(), folga, parados), eixo(p.zKeyframes(), folga, parados));
	}

	/** Os quadros deste eixo que fazem falta. Cada um guarda de onde vem ({@code startValue}) e quanto dura desde o anterior. */
	static Keyframe[] eixo(Keyframe[] q, double folga, Map<MathValue, Keyframe[]> parados) {
		ANTES.addAndGet(q.length);
		final Keyframe[] novo = contas(q, folga, parados);
		DEPOIS.addAndGet(novo.length);
		return novo;
	}

	private static Keyframe[] contas(Keyframe[] q, double folga, Map<MathValue, Keyframe[]> parados) {
		if (q.length == 0)
			return q;
		for (Keyframe k : q)
			if (k.startValue().isMutable() || k.endValue().isMutable() || k.easingArgs().length > 0) // conta de verdade no meio: não se mexe
				return q;
		final double[] v = new double[q.length];
		boolean parado = q[0].startTime() == 0;
		for (int i = 0; i < q.length; i++) {
			v[i] = q[i].endValue().get(null);
			parado &= v[i] == v[0];
		}
		if (parado && q[0].easingType() == EasingType.LINEAR)
			return parados.computeIfAbsent(q[0].endValue(), x -> new Keyframe[] { new Keyframe(0, 0, x, x, EasingType.LINEAR, NADA) });
		final List<Keyframe> fica = new ArrayList<>(q.length);
		fica.add(new Keyframe(q[0].startTime(), q[0].length(), q[0].startValue(), q[0].endValue(), q[0].easingType(), NADA)); // é ele que diz como se entra no clipe
		for (int a = 0; a < q.length - 1;) {
			int melhor = a + 1;
			if (reto(q, v, melhor))
				for (int c = a + 2; c < q.length && reto(q, v, c) && naReta(q, v, a, c, folga); c++)
					melhor = c;
			fica.add(new Keyframe(q[melhor].startTime(), q[melhor].startTime() - q[a].startTime(), q[a].endValue(), q[melhor].endValue(), melhor > a + 1 || v[a] == v[melhor] ? EasingType.LINEAR : q[melhor].easingType(), NADA));
			a = melhor;
		}
		return fica.toArray(Keyframe[]::new);
	}

	/** Do anterior até este vai-se em linha reta? Quem não sai do lugar também. */
	private static boolean reto(Keyframe[] q, double[] v, int i) {
		return q[i].easingType() == EasingType.LINEAR || v[i] == v[i - 1];
	}

	private static boolean naReta(Keyframe[] q, double[] v, int a, int c, double folga) {
		final double de = q[a].startTime(), dura = q[c].startTime() - de;
		if (dura <= 0)
			return false;
		for (int m = a + 1; m < c; m++)
			if (q[m].startTime() <= q[m - 1].startTime() || Math.abs(v[a] + (v[c] - v[a]) * (q[m].startTime() - de) / dura - v[m]) > folga)
				return false;
		return true;
	}

	/** Só para as provas: quantos quadros por eixo havia e quantos ficaram. */
	public static long[] testeContas() {
		return new long[] { ANTES.get(), DEPOIS.get() };
	}
}
