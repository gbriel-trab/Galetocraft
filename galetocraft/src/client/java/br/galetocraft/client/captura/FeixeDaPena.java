package br.galetocraft.client.captura;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.PenaEspecial;
import br.galetocraft.captura.Tentativas;
import br.galetocraft.captura.Tentativas.Momento;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.GaloRenderer;
import br.galetocraft.dados.Elemento;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mundo.PenaDourada;
import br.galetocraft.registro.ModItens;
import br.galetocraft.registro.ModSons;
import br.galetocraft.rinha.ParticulasRinha;
import br.galetocraft.texto.Textos;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.constant.DataTickets;

/**
 * O momento da captura, no mato e na Rinha. Um feixe sai da pedra da Pena e segura o galeto, penas giram em volta dele cada vez
 * mais depressa e a pedra pulsa três vezes, uma nota acima da outra. Aí sai o resultado: ou ele é puxado para dentro da pedra
 * numa explosão de plumas da cor do elemento dele, ou o feixe se parte e ele escapa.
 * <p>
 * O servidor só avisa quando começa e quando acaba ({@link Tentativas.Feixe}). O resto é desenhado aqui, em cada computador, a
 * partir do tempo que passou: nada depende de sorte.
 */
public final class FeixeDaPena {
	/** Em que altura do suspense a pedra bate (de 0 a 1), com que força, e a nota de cada batida: a primeira, a terça e a quinta. */
	private static final float[] BATIDAS = { 0.2f, 0.5f, 0.8f }, FORCA = { 0.62f, 0.8f, 1 }, SUBINDO = { 1, 1.26f, 1.498f };
	/** O que toca quando ele vem: em que tick e que nota. A espécie que faltava ganha um floreio a mais. */
	private static final float[][] ALEGRIA = { { 0, 0.749f }, { 3, 1 }, { 5, 1.26f }, { 7, 1.498f }, { 10, 2 } }, FLOREIO = { { 13, 1.682f }, { 15, 1.498f }, { 17, 2 } };
	private static final float[][] ESCAPOU = { { 0, 1.189f }, { 3, 0.944f }, { 6, 0.749f } };
	/** Ticks: ele chega à pedra, a festa acaba; o feixe partido some; o que se desfez some; quanto se espera um resultado atrasado. */
	private static final int SUGA = 9, FESTA = 24, PARTIDO = 14, DESFEITO = 6, ATRASO = 60;
	/** Quantas penas giram em volta dele. */
	private static final int PENAS = 8;
	/** A cor do feixe, pelo índice da pena: a de Captura (rubi) e as especiais, na ordem delas. */
	private static final int[] CORES = { 0xFF2C5C, 0x8FA6FF, 0xFFA02E, 0x35BEFF, 0xBCC6D8, 0x9DE8FF, 0xFF4A6E, 0xC78BFF, 0xFF5530, 0xFFCF36, 0xFF7DA6, 0x5CEB92 };
	private static final int BRANCO = 0xFFF4F6, OURO = 0xFFD56A;
	private static final Identifier PENA_SOLTA = GaletocraftMod.id("textures/particle/pena_solta.png");

	private static final List<Cena> CENAS = new ArrayList<>();
	/** Quem eu venci e está tonto no chão, à espera da última Pena. */
	private static @Nullable Tonto tonto;

	private FeixeDaPena() {}

	public static void registrar() {
		PedraDaPena.registrar();
		ClientPlayNetworking.registerGlobalReceiver(Tentativas.Feixe.TIPO, (f, ctx) -> receber(ctx.client(), f));
		ClientTickEvents.END_CLIENT_TICK.register(FeixeDaPena::tick);
		WorldRenderEvents.BEFORE_ENTITIES.register(FeixeDaPena::desenharCoisas);
		WorldRenderEvents.AFTER_ENTITIES.register(ctx -> PedraDaPena.noMundo = false);
		WorldRenderEvents.END_MAIN.register(FeixeDaPena::desenharLuz);
		AoSair.registrar(() -> {
			CENAS.clear();
			tonto = null;
		});
	}

	// ------------------------------------------------------------------ o que acontece

	private static void receber(Minecraft mc, Tentativas.Feixe f) {
		if (mc.level == null || !(mc.level.getEntity(f.galeto()) instanceof GaloEntity g))
			return;
		if (f.momento() == Momento.TONTO) {
			tonto = f.ticks() > 0 ? new Tonto(g, f.ticks()) : tonto != null && tonto.galeto == g ? null : tonto;
			return;
		}
		if (tonto != null && tonto.galeto == g)
			tonto = null;
		if (f.momento() == Momento.PRENDEU) {
			tirar(c -> c.galeto == g || c.jogador == f.jogador());
			CENAS.add(new Cena(g, f));
			g.prender(true);
			return;
		}
		solto(g);
		for (Cena c : CENAS)
			if (c.galeto == g)
				c.mudar(f.momento());
	}

	private static void tick(Minecraft mc) {
		if (mc.level == null || mc.isPaused())
			return;
		tirar(c -> c.galeto.level() != mc.level || c.acabou());
		CENAS.forEach(Cena::tick);
		if (tonto != null && (tonto.galeto.isRemoved() || tonto.galeto.level() != mc.level || ++tonto.idade > tonto.dura))
			tonto = null;
	}

	/** Acabaram estas cenas: quem elas ainda seguravam fica solto. */
	private static void tirar(Predicate<Cena> quais) {
		CENAS.removeIf(c -> {
			final boolean sai = quais.test(c);
			if (sai)
				solto(c.galeto);
			return sai;
		});
	}

	private static void solto(GaloEntity g) {
		if (g.preso())
			g.prender(false);
	}

	private static @Nullable Cena de(GaloEntity g) {
		for (Cena c : CENAS)
			if (c.galeto == g)
				return c;
		return null;
	}

	/** O que está acontecendo com este galeto agora (null = nada), e há quantos ticks. Para as cenas de teste. */
	public static @Nullable Momento momento(GaloEntity g) {
		final Cena c = de(g);
		return c != null ? c.momento : tonto != null && tonto.galeto == g ? Momento.TONTO : null;
	}

	private static final class Tonto {
		final GaloEntity galeto;
		final int dura;
		int idade;

		Tonto(GaloEntity galeto, int dura) {
			this.galeto = galeto;
			this.dura = dura;
		}
	}

	private static final class Cena {
		final GaloEntity galeto;
		final int jogador, cor, dura;
		final ItemStack pena;
		/** A altura do chão embaixo dele, onde as luzes se apagam; se ele está no ar, nenhuma. */
		final double chao;
		Momento momento = Momento.PRENDEU;
		int idade;

		Cena(GaloEntity galeto, Tentativas.Feixe f) {
			this.galeto = galeto;
			this.jogador = f.jogador();
			final int indice = Math.clamp(f.pena(), 0, CORES.length - 1);
			this.pena = new ItemStack(indice == 0 ? ModItens.PENA_CAPTURA : PenaEspecial.values()[indice - 1].item());
			this.cor = CORES[indice];
			this.dura = Math.max(6, f.ticks());
			this.chao = galeto.level().noCollision(galeto, galeto.getBoundingBox().move(0, -0.1, 0)) ? Double.NEGATIVE_INFINITY : galeto.getY() + 0.02;
			tocar(ModSons.PENA_PRENDE, 0.7f, 1);
		}

		boolean pegou() {
			return this.momento == Momento.PEGOU || this.momento == Momento.PEGOU_NOVA;
		}

		boolean acabou() {
			return this.idade > switch (this.momento) {
				case PEGOU, PEGOU_NOVA -> FESTA;
				case ESCAPOU -> PARTIDO;
				case DESFEZ -> DESFEITO;
				default -> this.dura + ATRASO;
			};
		}

		void mudar(Momento novo) {
			this.momento = novo;
			this.idade = 0;
			if (pegou())
				plumas();
			else if (novo == Momento.ESCAPOU)
				penasDele();
			melodia();
		}

		void tick() {
			this.idade++;
			melodia();
			if (this.momento == Momento.PRENDEU)
				for (int i = 0; i < BATIDAS.length; i++)
					if (this.idade == Math.round(BATIDAS[i] * this.dura)) {
						tocar(ModSons.PENA_PULSA, 0.7f + 0.15f * i, SUBINDO[i]);
						tocar(ModSons.PENA_BATE, 0.5f, 0.8f + 0.1f * i);
					}
		}

		private void melodia() {
			if (pegou())
				notas(ALEGRIA, 0.8f);
			if (this.momento == Momento.PEGOU_NOVA)
				notas(FLOREIO, 0.8f);
			if (this.momento == Momento.ESCAPOU)
				notas(ESCAPOU, 0.6f);
			if (pegou() && this.idade == 0) {
				tocar(ModSons.PENA_ESTOURA, 0.9f, 1);
				tocar(ModSons.PENA_BATE, 0.8f, 0.7f);
			}
			// a batida do triângulo fecha a frase
			if (pegou() && this.idade == (int) ALEGRIA[ALEGRIA.length - 1][0] || this.momento == Momento.PEGOU_NOVA && this.idade == (int) FLOREIO[FLOREIO.length - 1][0])
				tocar(ModSons.PENA_BRINDE, 0.6f, 1);
		}

		private void notas(float[][] notas, float volume) {
			for (float[] n : notas)
				if ((int) n[0] == this.idade)
					tocar(this.momento == Momento.ESCAPOU ? ModSons.PENA_ESCAPOU : ModSons.PENA_ALEGRIA, volume, n[1]);
		}

		/** No lugar dele: quem está perto ouve, seja de quem for a Pena. */
		private void tocar(SoundEvent som, float volume, float tom) {
			this.galeto.level().playLocalSound(this.galeto.getX(), this.galeto.getY(0.5), this.galeto.getZ(), som, SoundSource.PLAYERS, volume, tom, false);
		}

		// ---- as penas que voam ----

		/** Pegou: uma explosão de plumas da cor do elemento dele, com um pouco do branco e do ouro da festa. */
		private void plumas() {
			final List<Elemento> elementos = this.galeto.dadosEspecie() == null ? List.of(Elemento.NEUTRO) : this.galeto.dadosEspecie().elementos();
			final int quantas = 26;
			for (int i = 0; i < quantas; i++)
				soltar(ParticulasRinha.pena(i % 6 == 5 ? 0xFFFFFF : elementos.get(i % elementos.size()).cor), i, quantas, 0.34);
			if (this.momento == Momento.PEGOU_NOVA)
				for (int i = 0; i < 12; i++)
					soltar(PenaDourada.TIPO, i, 12, 0.2);
		}

		/** Escapou: penas dele mesmo, do sacolejo. */
		private void penasDele() {
			final var cores = this.galeto.clipes().penas();
			for (int i = 0; i < 12; i++)
				soltar(ParticulasRinha.pena(cores.get(i % cores.size())), i, 12, 0.2);
		}

		/** Uma pena para cada lado, numa bola em volta dele. */
		private void soltar(ParticleOptions pena, int i, int de, double forca) {
			final RandomSource rnd = this.galeto.getRandom();
			final double volta = i * 2.39996, y = 1 - 1.5 * (i + 0.5) / de, r = Math.sqrt(Math.max(0, 1 - y * y));
			final Vec3 rumo = new Vec3(Math.cos(volta) * r, y * 0.75 + 0.25, Math.sin(volta) * r).scale(forca * (0.75 + 0.5 * rnd.nextDouble()));
			final Vec3 c = centro(1).add(rumo.scale(this.galeto.getBbWidth() * 0.9));
			((ClientLevel) this.galeto.level()).addParticle(pena, c.x, c.y, c.z, rumo.x, rumo.y, rumo.z);
		}

		// ---- as contas do desenho ----

		/** O meio do corpo dele, já com o quanto o feixe o levantou. */
		Vec3 centro(float parcial) {
			return this.galeto.getPosition(parcial).add(0, this.galeto.getBbHeight() * 0.5 + sobe(parcial), 0);
		}

		double raio() {
			return 0.35 + 0.55 * Math.max(this.galeto.getBbWidth(), this.galeto.getBbHeight() * 0.8);
		}

		/** Quanto o feixe o tira do chão, em blocos. */
		double sobe(float parcial) {
			final float t = this.idade + parcial;
			final double alto = 0.18 + 0.05 * this.galeto.getBbHeight();
			return switch (this.momento) {
				case PRENDEU -> alto * Mth.smoothstep(Math.min(1, t / 8)) + 0.03 * Math.sin(t * 0.35);
				case PEGOU, PEGOU_NOVA -> alto;
				default -> alto * Math.pow(Math.max(0, 1 - t / 5), 2);
			};
		}

		/** A batida da pedra agora, de 0 a 1. */
		double pulso(float t) {
			double p = 0;
			if (this.momento == Momento.PRENDEU)
				for (int i = 0; i < BATIDAS.length; i++) {
					final float desde = t - BATIDAS[i] * this.dura;
					if (desde >= 0)
						p = Math.max(p, FORCA[i] * Math.exp(-desde / 3.4));
				}
			else if (this.momento != Momento.DESFEZ)
				p = Math.exp(-t / 4);
			return p;
		}
	}

	// ------------------------------------------------------------------ o galeto preso

	/** O que muda no desenho de um galeto preso: sai do chão, treme, estica a cada batida, clareia e bate as asas. */
	public record Preso(double sobe, double treme, float estica, float clareia, float asas, boolean some) {
		/**
		 * A luz do feixe em cima dele, de 0 a 15: de noite, é ela que o mostra. Não sobe com a batida (para isso ele clareia): de
		 * perto ele enche a tela, e a tela inteira piscava.
		 */
		public int luz() {
			return (int) (9 * this.asas);
		}
	}

	/** Null = ninguém o prende. */
	public static @Nullable Preso preso(GaloEntity g, float parcial) {
		final Cena c = de(g);
		if (c == null)
			return null;
		if (c.pegou()) // quem aparece agora é o que a pedra está puxando
			return new Preso(0, 0, 1, 0, 0, true);
		final float t = c.idade + parcial;
		if (c.momento != Momento.PRENDEU)
			return new Preso(c.sobe(parcial), 0, 1, (float) Math.max(0, 0.5 - t * 0.12), Math.max(0, 1 - t / 8), false);
		final double p = c.pulso(t), quanto = Math.min(1, t / c.dura);
		return new Preso(c.sobe(parcial), (0.008 + 0.016 * quanto) * Math.sin(t * 2.9), (float) (1 + 0.07 * p), (float) (0.42 * p), Math.min(1, t / 5), false);
	}

	/** O braço de quem usa a Pena aponta para o galeto: a direção no mundo e o quanto (de 0 a 1). Null = braço solto. */
	public static @Nullable Mira mira(int jogador, float parcial) {
		for (Cena c : CENAS)
			if (c.jogador == jogador) {
				final float t = c.idade + parcial;
				final float peso = c.momento == Momento.PRENDEU ? Math.min(1, t / 4) : Math.clamp(1 - (t - 6) / 6, 0, 1);
				return new Mira(c.centro(parcial), Mth.sin(peso * Mth.HALF_PI), (float) c.pulso(t));
			}
		return null;
	}

	public record Mira(Vec3 alvo, float peso, float pulso) {}

	// ------------------------------------------------------------------ o desenho

	private static float parcial(Minecraft mc) {
		return mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
	}

	private static @Nullable Vec3 pedra(Cena c, CameraRenderState camera, float parcial) {
		return c.galeto.level().getEntity(c.jogador) instanceof Player p ? PedraDaPena.onde(p, camera, parcial) : null;
	}

	/** As penas em volta dele, o galeto que a pedra puxa, a Pena no ar de quem está de mão vazia e a marca da última Pena. */
	private static void desenharCoisas(WorldRenderContext ctx) {
		PedraDaPena.noMundo = true;
		final Minecraft mc = Minecraft.getInstance();
		if (CENAS.isEmpty() && tonto == null || mc.level == null)
			return;
		final CameraRenderState camera = ctx.worldState().cameraRenderState;
		final float parcial = parcial(mc);
		for (Cena c : CENAS) {
			final float t = c.idade + parcial;
			if (c.momento != Momento.DESFEZ)
				penas(ctx, camera, c, t, parcial);
			final Vec3 pedra = pedra(c, camera, parcial);
			if (pedra == null)
				continue;
			if (c.pegou() && t < SUGA)
				puxado(ctx, mc, camera, c, pedra, t, parcial);
			penaNoAr(ctx, mc, camera, c, pedra, t);
		}
		if (tonto != null)
			marca(ctx, mc, camera, tonto, parcial);
	}

	/** O quanto do feixe ainda se vê, de 0 a 1. */
	private static double some(Cena c, float t) {
		return switch (c.momento) {
			case PRENDEU -> Math.min(1, t / 3);
			case PEGOU, PEGOU_NOVA -> Math.clamp((FESTA - t) / 6, 0, 1);
			case ESCAPOU -> Math.clamp(1 - t / 9, 0, 1);
			default -> Math.clamp(1 - t / DESFEITO, 0, 1);
		};
	}

	/** As penas que giram em volta dele: cada batida as aperta e as apressa; no fim, voam ou são puxadas junto. */
	private static void penas(WorldRenderContext ctx, CameraRenderState camera, Cena c, float t, float parcial) {
		final Vec3 centro = c.centro(parcial);
		final boolean prendendo = c.momento == Momento.PRENDEU;
		if (!prendendo && t > 7)
			return;
		final double quanto = prendendo ? Math.min(1, t / c.dura) : 1;
		final double fora = prendendo ? 0 : t / 7;
		// depois do resultado, ou fecham em cima dele ou se espalham
		final double raio = c.raio() * (1.5 - 0.5 * quanto - 0.12 * c.pulso(prendendo ? t : 99)) * (c.pegou() ? 1 - fora : 1 + 1.2 * fora);
		final double volta = prendendo ? t * 0.16 + 1.9 * quanto * quanto * quanto + quanto * quanto * 3 : c.dura * 0.16 + 4.9 + t * 0.5;
		final double alto = c.galeto.getBbHeight() * 0.42 + 0.1, tamanho = (0.17 + 0.04 * c.raio()) * Math.min(1, t / 4 + (prendendo ? 0 : 1)) * (1 - 0.7 * fora);
		ctx.commandQueue().order(1).submitCustomGeometry(ctx.matrices(), RenderTypes.text(PENA_SOLTA), (pose, v) -> {
			for (int i = 0; i < PENAS; i++) {
				final double a = volta + i * Math.PI * 2 / PENAS, y = alto * Math.sin(a * 0.5 + i * 1.7) * 0.8;
				final Vec3 onde = centro.add(Math.cos(a) * raio, y, Math.sin(a) * raio);
				pena(pose, v, camera, onde, new Vec3(Math.sin(a), -0.35, -Math.cos(a)), tamanho, clara(i % 3 == 0 ? BRANCO : i % 3 == 1 ? c.cor : OURO));
			}
		});
	}

	/** A cor mais para o branco: a pena é uma pena, não uma mancha. */
	private static int clara(int rgb) {
		return 0xFF000000 | Mth.lerpInt(0.28f, rgb >> 16 & 255, 255) << 16 | Mth.lerpInt(0.28f, rgb >> 8 & 255, 255) << 8 | Mth.lerpInt(0.28f, rgb & 255, 255);
	}

	/** Uma pena no ar, com a ponta para {@code ponta} e a chapa virada para a câmera. O desenho vai de canto a canto. */
	private static void pena(PoseStack.Pose pose, VertexConsumer v, CameraRenderState camera, Vec3 onde, Vec3 ponta, double meia, int cor) {
		final Vec3 c = onde.subtract(camera.pos), u = ponta.normalize().scale(meia), w = u.cross(c).normalize().scale(meia);
		final Vec3[] cantos = { c.subtract(u), c.add(w), c.add(u), c.subtract(w) };
		final float[][] uv = { { 0, 1 }, { 1, 1 }, { 1, 0 }, { 0, 0 } };
		for (int lado = 0; lado < 2; lado++)
			for (int i = 0; i < 4; i++) {
				final int k = lado == 0 ? i : 3 - i;
				v.addVertex(pose, (float) cantos[k].x, (float) cantos[k].y, (float) cantos[k].z).setColor(cor).setUv(uv[k][0], uv[k][1]).setLight(LightTexture.FULL_BRIGHT);
			}
	}

	/** Pego: ele clareia, encolhe e corre pelo feixe até a pedra. */
	private static void puxado(WorldRenderContext ctx, Minecraft mc, CameraRenderState camera, Cena c, Vec3 pedra, float t, float parcial) {
		if (!(mc.getEntityRenderDispatcher().extractEntity(c.galeto, 1) instanceof LivingEntityRenderState estado))
			return;
		final double u = t / SUGA, anda = u * u * u;
		final float tamanho = (float) Math.max(0.03, 1 - Math.pow(u, 1.6));
		estado.scale *= tamanho;
		estado.nameTag = null;
		estado.shadowPieces.clear();
		estado.lightCoords = LightTexture.FULL_BRIGHT;
		estado.addGeckolibData(DataTickets.PACKED_LIGHT, LightTexture.FULL_BRIGHT);
		estado.addGeckolibData(DataTickets.PACKED_OVERLAY, OverlayTexture.pack((float) Math.min(0.85, 0.3 + u), false));
		final Vec3 onde = c.centro(parcial).lerp(pedra, anda).subtract(0, c.galeto.getBbHeight() * 0.5 * tamanho, 0).subtract(camera.pos);
		mc.getEntityRenderDispatcher().submit(estado, camera, onde.x, onde.y, onde.z, ctx.matrices(), ctx.commandQueue());
	}

	/** O tamanho da Pena que flutua ao lado de quem está de mão vazia (na Rinha). 0 = a Pena está na mão. */
	private static double noAr(Cena c, float t) {
		return c.galeto.level().getEntity(c.jogador) instanceof Player p && PedraDaPena.flutua(p) ? some(c, t) * (PedraDaPena.primeiraPessoa(p) ? 0.5 : 0.7) : 0;
	}

	/** Ela sobe e desce no ar, devagar. */
	private static double sobe(float t) {
		return 0.02 * Math.sin(t * 0.2);
	}

	/** A frente da pedra da Pena que flutua, mais um pouco para perto de quem olha: o brilho fica todo na frente da Pena. */
	private static Vec3 naFrente(CameraRenderState camera, Vec3 pedra, double tamanho, float t) {
		final Vec3 onde = pedra.add(0, sobe(t), 0).add(new Vec3(camera.orientation.transform(new Vector3f(0, 0, 0.047f * (float) tamanho))));
		return onde.lerp(camera.pos, Math.min(0.5, 0.15 * tamanho / onde.distanceTo(camera.pos)));
	}

	/** Quem está de mão vazia usa a Pena assim mesmo: ela flutua ao lado dele e balança em volta da pedra, que é o começo do feixe. */
	private static void penaNoAr(WorldRenderContext ctx, Minecraft mc, CameraRenderState camera, Cena c, Vec3 pedra, float t) {
		final double tamanho = noAr(c, t);
		if (tamanho <= 0.02)
			return;
		final Entity dono = mc.level.getEntity(c.jogador);
		final Vector3f doMeio = PedraDaPena.doMeio(c.pena, dono).mul((float) tamanho);
		final PoseStack pose = ctx.matrices();
		pose.pushPose();
		pose.translate(pedra.x - camera.pos.x, pedra.y - camera.pos.y + sobe(t), pedra.z - camera.pos.z);
		pose.mulPose(camera.orientation);
		pose.mulPose(Axis.ZP.rotationDegrees(-12 + 4 * Mth.sin(t * 0.16f)));
		pose.translate(doMeio.x, -doMeio.y, 0); // ali o modelo aparece de costas: a esquerda dele é a direita
		item(ctx, mc, pose, c.pena, dono, (float) tamanho);
		pose.popPose();
	}

	private static void item(WorldRenderContext ctx, Minecraft mc, PoseStack pose, ItemStack pena, @Nullable Entity dono, float tamanho) {
		final ItemStackRenderState estado = new ItemStackRenderState();
		mc.getItemModelResolver().updateForTopItem(estado, pena, ItemDisplayContext.FIXED, mc.level, dono instanceof Player p ? p : mc.player, 0);
		pose.scale(tamanho, tamanho, tamanho);
		estado.submit(pose, ctx.commandQueue(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
	}

	// ---- a última Pena ----

	private static Vec3 acima(GaloEntity g, float parcial) {
		return g.getPosition(parcial).add(0, Math.max(g.getBbHeight() * 0.75, 0.7) + 0.65 * marcaDe(g), 0);
	}

	/** A marca cresce com ele: em cima de um bem grande, a de sempre sumiria. */
	private static double marcaDe(GaloEntity g) {
		return Math.clamp(g.getBbHeight() * 0.65, 1, 2);
	}

	/** Em cima de quem está tonto no chão: a Pena, dentro de um anel que se fecha com o tempo, e o que ela é. No rodapé, a conversa cobre a frase. */
	private static void marca(WorldRenderContext ctx, Minecraft mc, CameraRenderState camera, Tonto x, float parcial) {
		final float t = x.idade + parcial;
		final Vec3 onde = acima(x.galeto, parcial).subtract(camera.pos);
		final PoseStack pose = ctx.matrices();
		pose.pushPose();
		pose.translate(onde.x, onde.y + 0.05 * Math.sin(t * 0.15), onde.z);
		pose.mulPose(camera.orientation);
		pose.mulPose(Axis.ZP.rotationDegrees(5 * Mth.sin(t * 0.12f)));
		item(ctx, mc, pose, new ItemStack(ModItens.PENA_CAPTURA), mc.player, (float) (0.56 * marcaDe(x.galeto) * Math.min(1, t / 5) * Math.clamp((x.dura - t) / 4, 0.01, 1)));
		pose.popPose();
		if (t > 5 && t < x.dura - 4)
			GaloRenderer.letreiro(pose, ctx.commandQueue(), camera, onde.add(0, 0.55 * marcaDe(x.galeto), 0), Textos.t("captura.marca_ultima"), 0xFFAA00, false);
	}

	// ---- só luz ----

	private static void desenharLuz(WorldRenderContext ctx) {
		final Minecraft mc = Minecraft.getInstance();
		if (CENAS.isEmpty() && tonto == null || mc.level == null)
			return;
		final CameraRenderState camera = ctx.worldState().cameraRenderState;
		final float parcial = parcial(mc);
		for (boolean brilho : new boolean[] { false, true }) {
			final Luz luz = new Luz(ctx.matrices().last(), ctx.consumers().getBuffer(brilho ? RenderTypes.dragonRays() : RenderTypes.debugQuads()), camera.pos, camera.orientation, brilho);
			for (Cena c : CENAS) {
				final Vec3 pedra = pedra(c, camera, parcial);
				final float t = c.idade + parcial;
				if (!brilho) {
					pintar(luz, c, pedra, c.centro(parcial), t);
					continue;
				}
				acender(luz, c, pedra, c.centro(parcial), t);
				final double noAr = pedra == null ? 0 : noAr(c, t);
				if (noAr > 0)
					pedraAcesa(luz, c, naFrente(camera, pedra, noAr, t), noAr, t);
			}
			if (tonto != null)
				anelDoTempo(luz, tonto, acima(tonto.galeto, parcial), tonto.idade + parcial, brilho);
		}
	}

	/** O caminho do feixe, da pedra até ele, com um balanço de quem está fazendo força. {@code ate}: até onde ele já chegou. */
	private static Vec3[] caminho(Vec3 pedra, Vec3 centro, double de, double ate, float t, double forca) {
		final int n = 22;
		final Vec3 eixo = centro.subtract(pedra), lado = eixo.cross(new Vec3(0, 1, 0)).normalize();
		final Vec3[] l = new Vec3[n + 1];
		for (int i = 0; i <= n; i++) {
			final double s = Mth.lerp((double) i / n, de, ate), barriga = Math.sin(Math.PI * s);
			l[i] = pedra.add(eixo.scale(s)).add(0, barriga * (0.05 * eixo.length() * 0.35 + 0.02 * forca * Math.sin(t * 0.7 + s * 9)), 0)
					.add(lado.scale(barriga * 0.03 * forca * Math.sin(t * 0.9 + s * 7)));
		}
		return l;
	}

	private static double[] tudo(int n, java.util.function.DoubleUnaryOperator f) {
		final double[] d = new double[n];
		for (int i = 0; i < n; i++)
			d[i] = f.applyAsDouble((double) i / (n - 1));
		return d;
	}

	/** O pedaço do feixe que existe agora: ele nasce na pedra, chega nele e, se escapou, se parte no meio. Pares de começo e fim. */
	private static double[][] pedacos(Cena c, float t) {
		return switch (c.momento) {
			case PRENDEU -> new double[][] { { 0, Math.min(1, Math.pow(t / 4, 0.7)) } };
			case PEGOU, PEGOU_NOVA -> t < SUGA ? new double[][] { { 0, 1 - Math.pow(t / SUGA, 3) } } : new double[0][];
			case ESCAPOU -> t < 7 ? new double[][] { { 0, 0.55 * (1 - t / 7) }, { 0.55 + 0.45 * t / 7, 1 } } : new double[0][];
			default -> t < DESFEITO ? new double[][] { { 0, 1 - t / DESFEITO } } : new double[0][];
		};
	}

	/** A tinta: a cor do feixe, que se vê até contra o céu. */
	private static void pintar(Luz luz, Cena c, @Nullable Vec3 pedra, Vec3 centro, float t) {
		final double p = c.pulso(t), vai = some(c, t);
		if (pedra != null)
			for (double[] s : pedacos(c, t)) {
				final Vec3[] l = caminho(pedra, centro, s[0], s[1], t, 1 + p + (c.momento == Momento.ESCAPOU ? 6 : 0));
				luz.fita(l, tudo(l.length, x -> (0.03 + 0.10 * x) * (1 + 0.6 * p)), c.cor, tudo(l.length, x -> 0.72 * vai));
			}
		final Luz nele = luz.sobre(c.chao);
		if (c.momento == Momento.PRENDEU) {
			nele.bola(centro, c.raio() * 1.25, c.cor, (0.16 + 0.16 * p) * vai);
			aneis(nele, c, centro, t, 0.6);
		}
		if (c.pegou() && t < 9)
			nele.anelEmPe(centro, c.raio() * (0.5 + 1.8 * ease(t / 9)), 0.12 + 0.1 * t / 9, cor(c), 0.6 * (1 - t / 9), 1);
	}

	/** O brilho: o miolo claro, os fios que se enroscam, as gotas de luz que a pedra puxa e os clarões. */
	private static void acender(Luz luz, Cena c, @Nullable Vec3 pedra, Vec3 centro, float t) {
		final double p = c.pulso(t), vai = some(c, t);
		if (pedra != null) {
			final double comprido = centro.distanceTo(pedra);
			for (double[] s : pedacos(c, t)) {
				final Vec3[] l = caminho(pedra, centro, s[0], s[1], t, 1 + p + (c.momento == Momento.ESCAPOU ? 6 : 0));
				luz.fita(l, tudo(l.length, x -> (0.08 + 0.22 * x) * (1 + 0.7 * p)), c.cor, tudo(l.length, x -> (0.28 + 0.3 * p) * vai));
				luz.fita(l, tudo(l.length, x -> (0.012 + 0.03 * x) * (1 + 0.8 * p)), BRANCO, tudo(l.length, x -> 0.95 * vai));
				if (c.momento == Momento.PRENDEU)
					for (int fio = 0; fio < 3; fio++)
						luz.fita(enroscado(l, comprido, fio, t, p), tudo(l.length, x -> 0.011 + 0.008 * x), fio == 1 ? OURO : c.cor, tudo(l.length, x -> 0.85 * Math.sin(Math.PI * Math.min(1, 0.06 + x)) * vai));
			}
			if (c.momento == Momento.PRENDEU)
				gotas(luz, c, pedra, centro, t);
			pedraAcesa(luz, c, pedra, 0.55 + 0.45 * Math.min(1, comprido / 3), t);
		}
		final Luz nele = luz.sobre(c.chao);
		if (c.momento == Momento.PRENDEU) {
			nele.bola(centro, c.raio() * (1.1 + 0.25 * p), c.cor, (0.14 + 0.34 * p) * vai);
			aneis(nele, c, centro, t, 0.8);
		} else if (c.pegou() && t < 8) {
			// a explosão: um clarão, raios e um anel que abre
			final double k = 1 - t / 8;
			nele.bola(centro, c.raio() * (0.9 + 1.3 * ease(t / 8)), cor(c), 0.75 * k);
			nele.bola(centro, c.raio() * 0.7, BRANCO, 0.9 * k * k);
			nele.estrela(centro, c.raio() * (1.2 + 1.9 * ease(t / 8)), 14, 0.2, c.momento == Momento.PEGOU_NOVA ? OURO : BRANCO, 0.85 * k);
			nele.anelEmPe(centro, c.raio() * (0.5 + 1.8 * ease(t / 9)), 0.07, BRANCO, 0.8 * k, 1);
		} else if (c.momento == Momento.ESCAPOU && t < 6 && pedra != null) {
			luz.estrela(pedra.lerp(centro, 0.55), 0.5 + 0.12 * t, 8, 0.3, c.cor, 1 - t / 6);
			luz.bola(pedra.lerp(centro, 0.55), 0.35, BRANCO, 0.8 * (1 - t / 6));
		}
	}

	/** A pedra: acesa o tempo todo, com um clarão a cada batida e um maior quando ele chega. */
	private static void pedraAcesa(Luz luz, Cena c, Vec3 pedra, double tamanho, float t) {
		final double vai = some(c, t), chega = c.pegou() && t >= SUGA - 1 ? Math.exp(-(t - SUGA + 1) / 4) : 0, b = Math.max(c.pulso(t), chega * 1.5);
		luz.bola(pedra, (0.10 + 0.13 * b) * tamanho, c.cor, (0.5 + 0.5 * Math.min(1, b)) * vai);
		luz.bola(pedra, (0.035 + 0.06 * b) * tamanho, BRANCO, 0.9 * vai);
		if (b > 0.05)
			luz.estrela(pedra, (0.12 + 0.3 * b) * tamanho, 8, t * 0.05, BRANCO, Math.min(1, b) * vai);
	}

	/** Em primeira pessoa a mão é desenhada por cima do mundo: a pedra acende de novo, agora na frente da Pena. */
	public static void pedraNaMinhaMao(Player eu) {
		final Vec3 pedra = PedraDaPena.minha();
		if (pedra == null)
			return;
		final Minecraft mc = Minecraft.getInstance();
		final var tintas = mc.renderBuffers().bufferSource();
		for (Cena c : CENAS)
			if (c.jogador == eu.getId())
				pedraAcesa(new Luz(new PoseStack().last(), tintas.getBuffer(RenderTypes.dragonRays()), Vec3.ZERO, mc.gameRenderer.getMainCamera().rotation(), true),
						c, pedra.scale(0.85), 0.6, c.idade + parcial(mc));
		tintas.endBatch(RenderTypes.dragonRays());
	}

	private static double ease(double t) {
		return 1 - Math.pow(1 - Math.clamp(t, 0, 1), 3);
	}

	/** A cor da explosão: a do primeiro elemento dele. */
	private static int cor(Cena c) {
		return c.galeto.dadosEspecie() == null ? c.cor : c.galeto.dadosEspecie().elementos().get(0).cor;
	}

	/** A cada batida, um anel deitado desce nele e se fecha. */
	private static void aneis(Luz luz, Cena c, Vec3 centro, float t, double forca) {
		for (int i = 0; i < BATIDAS.length; i++) {
			final double u = (t - BATIDAS[i] * c.dura) / 9;
			if (u >= 0 && u < 1)
				luz.anelDeitado(centro.add(0, c.galeto.getBbHeight() * (0.55 - 0.9 * u), 0), c.raio() * (1.7 - 1.0 * ease(u)), 0.05 + 0.03 * FORCA[i], c.cor, forca * FORCA[i] * Math.sin(Math.PI * Math.min(1, 0.15 + u)));
		}
	}

	private static Vec3[] enroscado(Vec3[] l, double comprido, int fio, float t, double p) {
		final Vec3 eixo = l[l.length - 1].subtract(l[0]), lado = eixo.cross(new Vec3(0, 1, 0)).normalize(), alto = lado.cross(eixo).normalize();
		final Vec3[] r = new Vec3[l.length];
		for (int i = 0; i < l.length; i++) {
			final double s = (double) i / (l.length - 1), a = s * comprido * 2.4 - t * 0.55 + fio * Math.PI * 2 / 3, raio = (0.02 + 0.13 * s) * (1 + 0.5 * p);
			r[i] = l[i].add(lado.scale(Math.cos(a) * raio)).add(alto.scale(Math.sin(a) * raio));
		}
		return r;
	}

	/** Gotas de luz correm dele para a pedra e chegam nela bem na hora da batida. */
	private static void gotas(Luz luz, Cena c, Vec3 pedra, Vec3 centro, float t) {
		for (int i = 0; i < BATIDAS.length; i++)
			for (int g = 0; g < 3; g++) {
				final double u = 1 - (BATIDAS[i] * c.dura - t + g * 1.3) / 6;
				if (u > 0 && u < 1)
					luz.bola(centro.lerp(pedra, u * u), 0.11 * (1.2 - 0.7 * u) * (1 - 0.2 * g), g == 0 ? BRANCO : c.cor, 0.9);
			}
	}

	private static void anelDoTempo(Luz luz, Tonto x, Vec3 onde, float t, boolean brilho) {
		final double quanto = Math.clamp(1 - t / x.dura, 0, 1), vai = Math.min(1, t / 5) * marcaDe(x.galeto);
		// nos três últimos segundos ele pisca
		final double pisca = x.dura - t < 60 ? 0.55 + 0.45 * Math.cos(t * 0.6) : 1;
		if (!brilho) {
			luz.anelEmPe(onde, 0.46 * vai, 0.05 * vai, 0x1A0610, 0.55, 1);
			luz.anelEmPe(onde, 0.46 * vai, 0.05 * vai, CORES[0], 0.95 * pisca, quanto);
			return;
		}
		luz.bola(onde, 0.6 * vai, CORES[0], 0.16 + 0.06 * Math.sin(t * 0.3));
		luz.anelEmPe(onde, 0.46 * vai, 0.03 * vai, BRANCO, 0.75 * pisca, quanto);
	}
}
