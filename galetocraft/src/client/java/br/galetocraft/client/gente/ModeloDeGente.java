package br.galetocraft.client.gente;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.jspecify.annotations.Nullable;

/**
 * O corpo de uma pessoa do mod, lido de {@code assets/galetocraft/gente/<pasta>/<id>.geo.json} (feito por
 * ferramentas/gente.py, no formato que o Blockbench abre) e montado no formato do jogo. Lê direto do mod, e não de um pacote
 * de recursos: os corpos são registrados antes de os recursos existirem.
 *
 * @param lugar    onde o corpo fica registrado
 * @param caminhos por onde se chega a cada osso, da raiz até ele
 * @param balancos o que se mexe sozinho: capa, lenço, saia, chama
 * @param alto     até onde a pessoa vai, com chapéu, crista e galhos, em blocos
 * @param livre    a mão que não leva nada (a direita, se são as duas livres); null = as duas estão ocupadas
 */
public record ModeloDeGente(ModelLayerLocation lugar, Map<String, List<String>> caminhos, List<Balanco> balancos, float alto, @Nullable Mao livre) {
	/**
	 * @param quanto graus de vai e volta
	 * @param ritmo  velocidade, em radianos por tique
	 * @param passo  graus a mais com a pessoa andando
	 * @param vento  graus de rajada, que vem e some
	 */
	public record Balanco(String osso, char eixo, float quanto, float ritmo, float fase, float passo, float vento) {}

	/** @param longe do ombro até a ponta dela, em pixels: o braço da criança é curto */
	public record Mao(HumanoidArm lado, float longe) {}

	/** Quanto uma manga larga ou um punho podem passar da mão, em pixels. */
	private static final float PASSA = 1.2f;

	/** Lê o corpo e registra. Chamar na inicialização do cliente. */
	public static ModeloDeGente registrar(String pasta, String id) {
		final JsonObject raiz = abrir("/assets/galetocraft/gente/" + pasta + "/" + id + ".geo.json");
		final JsonObject geo = raiz.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject(), folha = geo.getAsJsonObject("description");
		final MeshDefinition malha = new MeshDefinition();
		final Map<String, List<String>> caminhos = new HashMap<>();
		final Map<String, PartDefinition> partes = new HashMap<>();
		final Map<String, float[]> pivos = new HashMap<>();
		for (JsonElement e : geo.getAsJsonArray("bones")) {
			final JsonObject osso = e.getAsJsonObject();
			final String nome = osso.get("name").getAsString(), pai = GsonHelper.getAsString(osso, "parent", "");
			final float[] pivo = tres(osso, "pivot"), giro = tres(osso, "rotation"), base = pai.isEmpty() ? new float[]{0, 24, 0} : pivos.get(pai);
			final CubeListBuilder retas = CubeListBuilder.create();
			final List<JsonObject> viradas = new ArrayList<>();
			for (JsonElement c : GsonHelper.getAsJsonArray(osso, "cubes", new JsonArray())) {
				if (c.getAsJsonObject().has("rotation"))
					viradas.add(c.getAsJsonObject());
				else
					caixa(retas, c.getAsJsonObject(), pivo);
			}
			final PartDefinition parte = (pai.isEmpty() ? malha.getRoot() : partes.get(pai)).addOrReplaceChild(nome, retas, pose(pivo, base, giro));
			int n = 0;
			for (JsonObject c : viradas) { // no jogo só a parte gira: a caixa virada ganha uma só para ela
				final float[] eixo = tres(c, "pivot");
				final CubeListBuilder so = CubeListBuilder.create();
				caixa(so, c, eixo);
				parte.addOrReplaceChild(nome + "_virada" + n++, so, pose(eixo, pivo, tres(c, "rotation")));
			}
			partes.put(nome, parte);
			pivos.put(nome, pivo);
			final List<String> caminho = new ArrayList<>(pai.isEmpty() ? List.of() : caminhos.get(pai));
			caminho.add(nome);
			caminhos.put(nome, List.copyOf(caminho));
		}
		final LayerDefinition corpo = LayerDefinition.create(malha, folha.get("texture_width").getAsInt(), folha.get("texture_height").getAsInt());
		final ModelLayerLocation lugar = new ModelLayerLocation(GaletocraftMod.id("gente/" + pasta + "/" + id), "main");
		EntityModelLayerRegistry.registerModelLayer(lugar, () -> corpo);
		final Mao direita = livre(geo, "right_arm", HumanoidArm.RIGHT), livre = direita != null ? direita : livre(geo, "left_arm", HumanoidArm.LEFT);
		return new ModeloDeGente(lugar, Map.copyOf(caminhos), balancos(raiz), folha.get("visible_bounds_height").getAsFloat(), livre);
	}

	/** A mão deste braço, se ele não leva nada: nenhum osso preso nele e nenhuma caixa que passe da mão, para baixo ou para a frente. */
	private static @Nullable Mao livre(JsonObject geo, String braco, HumanoidArm lado) {
		Mao livre = null;
		for (JsonElement e : geo.getAsJsonArray("bones")) {
			final JsonObject osso = e.getAsJsonObject();
			if (GsonHelper.getAsString(osso, "parent", "").equals(braco))
				return null;
			if (!osso.get("name").getAsString().equals(braco))
				continue;
			final JsonArray caixas = osso.getAsJsonArray("cubes");
			final float[] mao = tres(caixas.get(0).getAsJsonObject(), "origin");
			for (JsonElement c : caixas) {
				final float[] o = tres(c.getAsJsonObject(), "origin");
				if (o[1] < mao[1] - PASSA || o[2] < mao[2] - PASSA)
					return null;
			}
			livre = new Mao(lado, tres(osso, "pivot")[1] - mao[1]);
		}
		return livre;
	}

	/** O osso com esse nome neste corpo já montado, ou null se ele não tem. */
	public @Nullable ModelPart osso(ModelPart raiz, String nome) {
		final List<String> caminho = caminhos.get(nome);
		if (caminho == null)
			return null;
		ModelPart p = raiz;
		for (String passo : caminho)
			p = p.getChild(passo);
		return p;
	}

	private static List<Balanco> balancos(JsonObject raiz) {
		final List<Balanco> todos = new ArrayList<>();
		for (Map.Entry<String, JsonElement> osso : GsonHelper.getAsJsonObject(raiz, "balanca", new JsonObject()).entrySet())
			for (JsonElement e : osso.getValue().getAsJsonArray()) {
				final JsonObject b = e.getAsJsonObject();
				todos.add(new Balanco(osso.getKey(), b.get("eixo").getAsString().charAt(0), b.get("quanto").getAsFloat(), b.get("ritmo").getAsFloat(),
						GsonHelper.getAsFloat(b, "fase", 0), GsonHelper.getAsFloat(b, "passo", 0), GsonHelper.getAsFloat(b, "vento", 0)));
			}
		return List.copyOf(todos);
	}

	/** No arquivo o y sobe e o chão é 0; no jogo o y desce a partir de 24. Os giros são os mesmos. */
	private static PartPose pose(float[] pivo, float[] base, float[] giro) {
		return PartPose.offsetAndRotation(pivo[0] - base[0], base[1] - pivo[1], pivo[2] - base[2], giro[0] * Mth.DEG_TO_RAD, giro[1] * Mth.DEG_TO_RAD, giro[2] * Mth.DEG_TO_RAD);
	}

	private static void caixa(CubeListBuilder lista, JsonObject c, float[] pivo) {
		final float[] o = tres(c, "origin"), t = tres(c, "size");
		final JsonArray uv = c.getAsJsonArray("uv");
		lista.texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt()).mirror(GsonHelper.getAsBoolean(c, "mirror", false))
				.addBox(o[0] - pivo[0], pivo[1] - o[1] - t[1], o[2] - pivo[2], t[0], t[1], t[2], new CubeDeformation(GsonHelper.getAsFloat(c, "inflate", 0)));
	}

	private static float[] tres(JsonObject o, String chave) {
		final float[] v = new float[3];
		if (o.has(chave))
			for (int i = 0; i < 3; i++)
				v[i] = o.getAsJsonArray(chave).get(i).getAsFloat();
		return v;
	}

	private static JsonObject abrir(String caminho) {
		try (InputStream arquivo = ModeloDeGente.class.getResourceAsStream(caminho)) {
			if (arquivo == null)
				throw new IllegalStateException("Falta no mod: " + caminho);
			return JsonParser.parseReader(new InputStreamReader(arquivo, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException("Não deu para ler " + caminho, e);
		}
	}
}
