package br.galetocraft.teste.cena;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.AnimacoesLeves;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.object.EasingType;
import software.bernie.geckolib.animation.state.EasingState;
import software.bernie.geckolib.cache.GeckoLibResources;
import software.bernie.geckolib.cache.animation.Animation;
import software.bernie.geckolib.cache.animation.BoneAnimation;
import software.bernie.geckolib.cache.animation.Keyframe;
import software.bernie.geckolib.cache.animation.KeyframeStack;
import software.bernie.geckolib.cache.model.GeoBone;
import software.bernie.geckolib.cache.model.cuboid.CuboidGeoBone;
import software.bernie.geckolib.cache.model.cuboid.GeoCube;
import software.bernie.geckolib.loading.object.BakedAnimations;

/** As animações guardadas em menos memória se mexem igual às do arquivo: todos os clipes, ossos e eixos, instante por instante. */
public final class LevezaCena implements CenaNoJogo {
	private long pontos, antes, depois, clipes;
	private final double[] pior = new double[3];
	private String onde = "";

	@Override
	public void rodar(Palco palco) {
		if ("quadros".equals(System.getenv("GALETO_PARTE")))
			quadros(palco);
		else if ("brilho".equals(System.getenv("GALETO_PARTE")))
			brilho(palco);
		else {
			ossos(palco);
			clipes(palco);
		}
	}

	/** De noite e com o tempo parado: o mesmo instante com as faces do brilho em ordem e sem ordem, para comparar ponto por ponto. */
	private static void brilho(Palco palco) {
		final String[][] grupos = { { "vagalo", "renacoco", "vesperon", "corveu", "cocorvolt" }, { "quartzalo", "mariposoco", "sirenoco", "quetzalcoco", "salambrasa" },
				{ "alectarion", "kintsugema", "cabacoco", "cisnevao", "morcegalo" }, { "pirococo", "alvorante", "wukoco", "faiscoco", "trovim" },
				{ "abissolume", "medusiria", "martelion", "polvoco", "orcarrasco" }, { "morsgard", "baiaco", "tartugalo", "glacibala", "abissario" } };
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		for (int i = 0; i < grupos.length; i++) {
			palco.limpar();
			palco.comando("time set midnight");
			palco.comando("effect clear @p");
			palco.comando("tp @p 0.5 -60 -6 0 4");
			for (int j = 0; j < grupos[i].length; j++)
				palco.comando(String.format(Locale.ROOT, "summon galetocraft:%s %.1f -60 1 {Rotation:[%df,0f],NoAI:1b}", grupos[i][j], 5.5 - 2.5 * j, 150 + 15 * j));
			palco.esperar(40);
			palco.comando("tick freeze");
			palco.esperar(10);
			palco.foto("brilho_" + i + "_novo");
			palco.fazerNoCliente(mc -> br.galetocraft.client.BrilhoParcialGeoLayer.testeOrdenar(true));
			palco.esperar(4);
			palco.foto("brilho_" + i + "_ordem");
			palco.fazerNoCliente(mc -> br.galetocraft.client.BrilhoParcialGeoLayer.testeOrdenar(false));
			palco.esperar(4);
			palco.foto("brilho_" + i + "_outra");
			palco.comando("tick unfreeze");
		}
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.conferir(true, "fotos tiradas");
	}

	/** O que um osso manda para a placa de vídeo, canto por canto. */
	private static final class Caderno implements VertexConsumer {
		final List<float[]> cantos = new ArrayList<>();

		@Override
		public void addVertex(float x, float y, float z, int cor, float u, float v, int overlay, int luz, float nx, float ny, float nz) {
			cantos.add(new float[] { x, y, z, u, v, nx, ny, nz, cor, overlay, luz });
		}

		@Override
		public VertexConsumer addVertex(float x, float y, float z) {
			throw new IllegalStateException();
		}

		@Override
		public VertexConsumer setColor(int r, int g, int b, int a) {
			return this;
		}

		@Override
		public VertexConsumer setColor(int cor) {
			return this;
		}

		@Override
		public VertexConsumer setUv(float u, float v) {
			return this;
		}

		@Override
		public VertexConsumer setUv1(int u, int v) {
			return this;
		}

		@Override
		public VertexConsumer setUv2(int u, int v) {
			return this;
		}

		@Override
		public VertexConsumer setNormal(float x, float y, float z) {
			return this;
		}

		@Override
		public VertexConsumer setLineWidth(float largura) {
			return this;
		}

		/** Sem as faces de tamanho zero, que não pintam nada. */
		void limpar() {
			final List<float[]> ficam = new ArrayList<>();
			for (int i = 0; i < cantos.size(); i += 4) {
				final Vector3f a = canto(i), b = canto(i + 1).sub(a), c = canto(i + 2).sub(a), d = canto(i + 3).sub(a);
				if (b.cross(c, new Vector3f()).length() + c.cross(d, new Vector3f()).length() > 1e-6)
					ficam.addAll(cantos.subList(i, i + 4));
			}
			cantos.clear();
			cantos.addAll(ficam);
		}

		private Vector3f canto(int i) {
			return new Vector3f(cantos.get(i)[0], cantos.get(i)[1], cantos.get(i)[2]);
		}
	}

	/** Cada osso de cada modelo, desenhado do jeito do GeckoLib e do nosso, numa pose qualquer: os mesmos pontos, na mesma ordem. */
	private void ossos(Palco palco) {
		final double[] pior = new double[3]; // lugar, para onde olha, textura
		final int[] conta = new int[4]; // modelos, ossos, faces antes, faces depois
		palco.fazerNoCliente(mc -> GeckoLibResources.getBakedModels().cache().forEach((id, modelo) -> {
			if (!id.getNamespace().equals(GaletocraftMod.MOD_ID))
				return;
			conta[0]++;
			final List<GeoBone> todos = new ArrayList<>(List.of(modelo.topLevelBones()));
			for (int i = 0; i < todos.size(); i++) {
				final GeoBone osso = todos.get(i);
				todos.addAll(List.of(osso.children()));
				if (!(osso instanceof CuboidGeoBone cubos) || cubos.cubes.length == 0)
					continue;
				conta[1]++;
				final PoseStack pilha = new PoseStack();
				pilha.translate(3 + i % 7, -2, 5);
				pilha.mulPose(new Quaternionf().rotationXYZ(0.3f + i, 1.1f * i, -0.7f));
				pilha.scale(1.3f, 1.3f, 1.3f);
				final Caderno deles = new Caderno(), nosso = new Caderno();
				for (GeoCube cubo : cubos.cubes) {
					pilha.pushPose();
					cubo.render(pilha, deles, 0xF000F0, 7, 0xFF80C0FF);
					pilha.popPose();
				}
				conta[2] += deles.cantos.size() / 4;
				osso.render(null, pilha, nosso, 0xF000F0, 7, 0xFF80C0FF);
				conta[3] += nosso.cantos.size() / 4;
				deles.limpar();
				nosso.limpar();
				if (deles.cantos.size() != nosso.cantos.size())
					throw new AssertionError(id + " " + osso.name() + ": " + deles.cantos.size() / 4 + " faces viraram " + nosso.cantos.size() / 4);
				for (int c = 0; c < deles.cantos.size(); c++)
					for (int k = 0; k < 11; k++) {
						final int qual = k < 3 ? 0 : k < 5 || k > 7 ? 2 : 1;
						pior[qual] = Math.max(pior[qual], Math.abs(deles.cantos.get(c)[k] - nosso.cantos.get(c)[k]));
					}
			}
		}));
		palco.log(String.format(Locale.ROOT, "%d modelos, %d ossos; %d faces viraram %d; pior: lugar %.7f bloco, direção %.7f, textura e cor %.7f", conta[0], conta[1], conta[2], conta[3], pior[0], pior[1], pior[2]));
		palco.conferir(conta[0] >= 41 && conta[3] > 10_000, "todos os modelos foram conferidos: " + conta[0]);
		palco.conferir(pior[0] < 1e-5 && pior[1] < 1e-5 && pior[2] == 0, "cada ponto de cada osso é pintado onde era");
	}

	/** Quarenta galetos diferentes na frente da pessoa, vivendo: em que a máquina gasta o tempo (gravação do Java, lida depois com "jfr view"). */
	private void quadros(Palco palco) {
		palco.limpar();
		Relogio.comandos(palco, "gamemode creative @p", "tp @p 0.5 -58 0.5 0 14");
		gravar(palco, "vazio");
		final java.util.List<String> ids = java.util.stream.StreamSupport.stream(br.galetocraft.dados.DadosGaletocraft.get().especies().spliterator(), false).map(e -> e.id()).toList();
		for (int i = 0; i < 40; i++)
			palco.comando("summon galetocraft:" + ids.get(i % ids.size()) + " " + ((i % 8 - 3.5) * 3.2) + " -60 " + (6 + i / 8 * 4));
		palco.esperar(40);
		palco.foto("quarenta");
		gravar(palco, "quarenta");
		palco.limpar();
	}

	private void gravar(Palco palco, String nome) {
		try (jdk.jfr.Recording r = new jdk.jfr.Recording(jdk.jfr.Configuration.getConfiguration("profile"))) {
			r.enable("jdk.ExecutionSample").withPeriod(java.time.Duration.ofMillis(5));
			r.enable("jdk.NativeMethodSample").withPeriod(java.time.Duration.ofMillis(10));
			final int[] quadros = { 0 };
			final long antes = System.nanoTime();
			r.start();
			for (int i = 0; i < 400; i++) {
				palco.esperar(1);
				quadros[0]++;
			}
			r.stop();
			palco.log(String.format(Locale.ROOT, "%s: %d tiques em %.1f s, %d quadros por segundo", nome, quadros[0], (System.nanoTime() - antes) / 1e9, palco.noCliente(mc -> mc.getFps())));
			r.dump(java.nio.file.Path.of(System.getenv().getOrDefault("GALETO_SAIDA", "."), "leveza_" + nome + ".jfr").toAbsolutePath());
		} catch (java.io.IOException | java.text.ParseException e) {
			throw new IllegalStateException(e);
		}
	}

	private void clipes(Palco palco) {
		final long[] c = palco.noCliente(mc -> AnimacoesLeves.testeContas());
		palco.log("ao abrir o jogo: " + c[0] + " quadros por eixo viraram " + c[1]);
		palco.conferir(c[0] > 3_000_000 && c[1] < c[0] * 0.95, "o jogo já abre com as animações enxutas");
		final Map<Identifier, Resource> arquivos = palco.noCliente(mc -> mc.getResourceManager().listResources("geckolib/animations", id -> id.getNamespace().equals(GaletocraftMod.MOD_ID) && id.getPath().endsWith(".json")));
		arquivos.forEach((id, r) -> {
			try (Reader in = r.openAsReader()) {
				final JsonObject o = JsonParser.parseReader(in).getAsJsonObject().getAsJsonObject("animations");
				final BakedAnimations cru = GeckoLibResources.GSON.fromJson(o, BakedAnimations.class);
				comparar(id.getPath(), cru, AnimacoesLeves.enxugar(cru));
				final Identifier curto = GeckoLibResources.stripPrefixAndSuffix(id);
				comparar(id.getPath() + " (no jogo)", cru, palco.noCliente(mc -> GeckoLibResources.getBakedAnimations().cache().get(curto)));
			} catch (java.io.IOException e) {
				throw new java.io.UncheckedIOException(e);
			}
		});
		palco.log(String.format(Locale.ROOT, "%d arquivos, %d clipes, %d instantes; %d quadros viraram %d; pior: giro %.5f grau, lugar %.5f pixel, tamanho %.6f; %s", arquivos.size(), clipes / 2, pontos, antes / 2, depois / 2,
				Math.toDegrees(pior[0]), pior[1], pior[2], onde));
		palco.conferir(arquivos.size() >= 41, "todos os galetos foram conferidos: " + arquivos.size());
		palco.conferir(Math.toDegrees(pior[0]) <= 0.0051 && pior[1] <= 0.0051 && pior[2] <= 0.00051, "nenhum osso sai do lugar em que estava");
	}

	private void comparar(String arquivo, BakedAnimations a, BakedAnimations b) {
		for (Map.Entry<String, Animation> e : a.animations().entrySet()) {
			final Animation x = e.getValue(), y = b.animations().get(e.getKey());
			clipes++;
			if (y == null || y.length() != x.length() || y.boneAnimations().length != x.boneAnimations().length || y.loopType() != x.loopType() || !y.keyframeMarkers().equals(x.keyframeMarkers()) && arquivo.indexOf('(') < 0)
				throw new AssertionError(arquivo + " " + e.getKey() + ": não é o mesmo clipe");
			for (int i = 0; i < x.boneAnimations().length; i++) {
				final BoneAnimation p = x.boneAnimations()[i], q = y.boneAnimations()[i];
				if (!p.boneName().equals(q.boneName()))
					throw new AssertionError(arquivo + " " + e.getKey() + ": outro osso");
				pilha(0, p.rotationKeyFrames(), q.rotationKeyFrames(), x.length(), arquivo + " " + e.getKey() + " " + p.boneName());
				pilha(1, p.positionKeyFrames(), q.positionKeyFrames(), x.length(), arquivo + " " + e.getKey() + " " + p.boneName());
				pilha(2, p.scaleKeyFrames(), q.scaleKeyFrames(), x.length(), arquivo + " " + e.getKey() + " " + p.boneName());
			}
		}
	}

	private void pilha(int qual, KeyframeStack a, KeyframeStack b, double dura, String nome) {
		eixo(qual, a.xKeyframes(), b.xKeyframes(), dura, nome);
		eixo(qual, a.yKeyframes(), b.yKeyframes(), dura, nome);
		eixo(qual, a.zKeyframes(), b.zKeyframes(), dura, nome);
	}

	private void eixo(int qual, Keyframe[] a, Keyframe[] b, double dura, String nome) {
		if ((a.length == 0) != (b.length == 0) || a.length > 0 && (a[0].startValue().get(null) != b[0].startValue().get(null) || a[0].easingType() != b[0].easingType()))
			throw new AssertionError(nome + ": entra no clipe de outro jeito");
		antes += a.length;
		depois += b.length;
		for (int i = 0; i < a.length; i++)
			for (int k = 0; k < 3; k++) {
				final double t = a[i].startTime() - (i == 0 ? 0 : k / 3.0 * (a[i].startTime() - a[i - 1].startTime()));
				if (t > dura || i == 0 && k > 0)
					continue;
				final double d = Math.abs(valor(a, t) - valor(b, t));
				pontos++;
				if (d > pior[qual]) {
					pior[qual] = d;
					onde = nome + " aos " + t;
				}
			}
	}

	/** A mesma conta do GeckoLib (AnimationProcessor.findAnimationPointValue), para um clipe já em andamento. */
	private static double valor(Keyframe[] q, double t) {
		if (q.length == 0)
			return 0;
		int de = -1;
		if (q[0].startTime() <= t) {
			int baixo = 0, alto = q.length - 1;
			while (baixo < alto) { // o último antes do primeiro que começa em t ou depois
				final int m = (baixo + alto) >>> 1;
				if (q[m + 1].startTime() >= t)
					alto = m;
				else
					baixo = m + 1;
			}
			de = baixo;
		}
		final Keyframe a = q[Math.clamp(de, 0, q.length - 1)], b = q[Math.clamp(de + 1, 0, q.length - 1)];
		final double anda = b.length() == 0 ? 0 : (t - a.startTime()) / b.length();
		return (float) EasingType.lerpWithOverride(new EasingState(b.easingType(), b.easingArgs(), anda, a.endValue().get(null), b.endValue().get(null)), null);
	}
}
