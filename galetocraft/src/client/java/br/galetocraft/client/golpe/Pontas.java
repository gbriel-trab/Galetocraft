package br.galetocraft.client.golpe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;

import br.galetocraft.client.Ossos;
import br.galetocraft.entidade.GaloEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.model.BakedGeoModel;
import software.bernie.geckolib.cache.model.GeoBone;
import software.bernie.geckolib.cache.model.GeoQuad;
import software.bernie.geckolib.cache.model.GeoVertex;
import software.bernie.geckolib.cache.model.cuboid.CuboidGeoBone;
import software.bernie.geckolib.cache.model.cuboid.GeoCube;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.renderer.base.GeoRenderer;
import software.bernie.geckolib.renderer.base.PerBoneRender;
import software.bernie.geckolib.renderer.base.RenderPassInfo;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * Onde estão, no mundo e neste quadro, a ponta do bico, os pés, as asas, a cauda e a arma do galeto que está lutando: já com a animação, o
 * peso e as molas. É daqui que o fogo sai do bico de verdade e o rastro segue a garra. Só mede quem está num golpe ou tem aura.
 */
public final class Pontas<T extends LivingEntity & GeoAnimatable> extends GeoRenderLayer<T, Void, LivingEntityRenderState> {
	/** Um lugar do modelo que acompanha um osso. */
	private record Ponta(String nome, GeoBone osso, float x, float y, float z) {}

	/** Um canto do modelo e o osso em que ele está preso. */
	private record Canto(GeoBone osso, float[] em) {}

	private record Vista(Vec3 onde, long quando) {}

	private static final DataTicket<GaloEntity> QUEM = DataTicket.create("galetocraft_pontas", GaloEntity.class);
	private static final Map<GaloEntity, Map<String, Vista>> VISTAS = new WeakHashMap<>();
	private static final Map<BakedGeoModel, List<Ponta>> MEDIDOS = new IdentityHashMap<>();
	/** Passado este tempo sem ser desenhado (milésimos), o lugar já não vale. */
	private static final long VELHA = 250;
	private static final String[] ARMAS = { "tenaz", "bastao", "espada_d", "leque_d", "leque", "mao_d", "lamina" };

	public Pontas(GeoRenderer<T, Void, LivingEntityRenderState> desenho) {
		super(desenho);
	}

	/** O lugar no mundo, ou null se o galeto não tem isso ou não está à vista. */
	static @Nullable Vec3 onde(GaloEntity g, String qual) {
		final Map<String, Vista> dele = VISTAS.get(g);
		final Vista v = dele == null ? null : dele.get(qual);
		return v == null || System.currentTimeMillis() - v.quando > VELHA ? null : v.onde;
	}

	@Override
	public void addRenderData(T animavel, @Nullable Void nada, LivingEntityRenderState estado, float parcial) {
		if (animavel instanceof GaloEntity g && EfeitosDosGolpes.interessa(g))
			estado.addGeckolibData(QUEM, g);
	}

	@Override
	public void addPerBoneRender(RenderPassInfo<LivingEntityRenderState> info, BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> desenha) {
		final GaloEntity g = info.willRender() ? info.getOrDefaultGeckolibData(QUEM, (GaloEntity) null) : null;
		if (g == null)
			return;
		final Map<String, Vista> dele = VISTAS.computeIfAbsent(g, x -> new HashMap<>());
		for (Ponta p : MEDIDOS.computeIfAbsent(info.model(), Pontas::medir))
			desenha.accept(p.osso, (passe, osso, fila) -> {
				final PoseStack pose = passe.poseStack();
				pose.pushPose();
				osso.translateAwayFromPivotPoint(pose);
				final Vector3f v = pose.last().pose().transformPosition(new Vector3f(p.x, p.y, p.z));
				pose.popPose();
				dele.put(p.nome, new Vista(Minecraft.getInstance().gameRenderer.getMainCamera().position().add(v.x, v.y, v.z), System.currentTimeMillis()));
			});
	}

	// ------------------------------------------------------------------ uma vez por modelo

	private static List<Ponta> medir(BakedGeoModel modelo) {
		final List<Ponta> p = new ArrayList<>();
		final GeoBone bico = Ossos.de(modelo, "bico");
		frente(modelo, "bico", p, bico != null && !cantos(bico, false).isEmpty() ? bico : Ossos.de(modelo, "cabeca"));
		for (String parte : new String[] { "peito", "corpo", "cabeca", "isca" })
			meio(modelo, parte, p);
		for (String lado : new String[] { "_e", "_d" }) {
			final GeoBone pe = Ossos.de(modelo, "pe" + lado), asa = Ossos.de(modelo, "asa" + lado);
			if (pe != null)
				pe(pe, "pe" + lado, p);
			if (asa != null)
				longe(asa, "asa" + lado, p);
		}
		final GeoBone cauda = Ossos.de(modelo, "cauda");
		if (cauda != null)
			longe(cauda, "cauda", p);
		for (String a : ARMAS)
			if (modelo.getBone(a).isPresent()) {
				longe(modelo.getBone(a).get(), "arma", p);
				noMeio(modelo.getBone(a).get(), "arma_meio", p);
				break;
			}
		return List.copyOf(p);
	}

	private static List<float[]> cantos(GeoBone osso, boolean filhos) {
		final List<Canto> c = new ArrayList<>();
		juntar(osso, filhos, c);
		return c.stream().map(Canto::em).toList();
	}

	private static void juntar(GeoBone osso, boolean filhos, List<Canto> c) {
		if (osso instanceof CuboidGeoBone cubos)
			for (GeoCube cubo : cubos.cubes)
				if (cubo.quads() != null)
					for (GeoQuad face : cubo.quads())
						if (face != null)
							for (GeoVertex v : face.vertices())
								c.add(new Canto(osso, new float[] { v.posX(), v.posY(), v.posZ() }));
		if (filhos)
			for (GeoBone f : osso.children())
				juntar(f, true, c);
	}

	/** A média dos cantos que passam na peneira. */
	private static float[] media(List<float[]> c) {
		final float[] m = new float[3];
		for (float[] q : c)
			for (int i = 0; i < 3; i++)
				m[i] += q[i] / c.size();
		return m;
	}

	private static void frente(BakedGeoModel modelo, String nome, List<Ponta> p, @Nullable GeoBone osso) {
		if (osso == null)
			return;
		List<float[]> c = cantos(osso, false);
		if (c.isEmpty())
			c = cantos(osso, true);
		if (c.isEmpty())
			return;
		final float z = (float) c.stream().mapToDouble(q -> q[2]).min().orElse(0);
		final float[] m = media(c.stream().filter(q -> q[2] < z + 0.04f).toList());
		p.add(new Ponta(nome, osso, m[0], m[1], z));
	}

	private static void meio(BakedGeoModel modelo, String nome, List<Ponta> p) {
		final GeoBone o = Ossos.de(modelo, nome);
		final List<float[]> c = o == null ? List.of() : cantos(o, false);
		if (c.isEmpty())
			return;
		final float[] m = media(c);
		p.add(new Ponta(nome, o, m[0], m[1], m[2]));
	}

	private static void pe(GeoBone osso, String nome, List<Ponta> p) {
		final List<float[]> c = cantos(osso, true);
		if (c.isEmpty())
			return;
		final float[] m = media(c);
		p.add(new Ponta(nome, osso, m[0], (float) c.stream().mapToDouble(q -> q[1]).min().orElse(0), (float) c.stream().mapToDouble(q -> q[2]).min().orElse(0) * 0.6f + m[2] * 0.4f));
	}

	/** O canto mais longe da raiz do osso: a ponta da asa, da cauda, da lâmina. Ela vai com o último osso da fila, o que dobra mais. */
	private static void longe(GeoBone osso, String nome, List<Ponta> p) {
		final List<Canto> c = new ArrayList<>();
		juntar(osso, true, c);
		if (c.isEmpty())
			return;
		final float px = osso.pivotX() / 16, py = osso.pivotY() / 16, pz = osso.pivotZ() / 16;
		Canto fim = c.getFirst();
		for (Canto q : c)
			if (dist(q.em, px, py, pz) > dist(fim.em, px, py, pz))
				fim = q;
		final double corta = dist(fim.em, px, py, pz) * 0.9;
		final GeoBone ultimo = fim.osso;
		final float[] m = media(c.stream().filter(q -> q.osso == ultimo && dist(q.em, px, py, pz) >= corta).map(Canto::em).toList());
		p.add(new Ponta(nome, ultimo, m[0], m[1], m[2]));
	}

	/** A meia altura da lâmina: com a ponta, dá para pintar o fio inteiro, e não só um risco. */
	private static void noMeio(GeoBone osso, String nome, List<Ponta> p) {
		if (p.isEmpty() || !p.getLast().nome.equals("arma"))
			return;
		final Ponta a = p.getLast();
		p.add(new Ponta(nome, osso, a.x * 0.62f + osso.pivotX() / 16 * 0.38f, a.y * 0.62f + osso.pivotY() / 16 * 0.38f, a.z * 0.62f + osso.pivotZ() / 16 * 0.38f));
	}

	private static double dist(float[] q, float x, float y, float z) {
		return Math.sqrt((q[0] - x) * (q[0] - x) + (q[1] - y) * (q[1] - y) + (q[2] - z) * (q[2] - z));
	}
}
