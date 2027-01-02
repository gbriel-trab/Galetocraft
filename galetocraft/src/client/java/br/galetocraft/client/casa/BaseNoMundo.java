package br.galetocraft.client.casa;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.Balao;
import br.galetocraft.client.lacos.Pincel;
import br.galetocraft.client.obra.Demarcar;
import br.galetocraft.client.tela.TelaBase;
import br.galetocraft.client.trabalho.Ajuda;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.base.Cocho;
import br.galetocraft.trabalho.base.Parado;
import br.galetocraft.trabalho.base.PostoBlock;
import br.galetocraft.trabalho.base.PostoMemoria;
import br.galetocraft.trabalho.obra.Prancheta;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O que a base mostra no próprio mundo: a plaquinha em cima do posto para onde se olha (o trabalho, quem está nele e a barrinha), o
 * balãozinho dos que pedem alguma coisa ao dono e, com um posto na mão ou logo depois de olhar a aba Base, até onde ela alcança.
 */
public final class BaseNoMundo {
	/** De quão longe a plaquinha aparece para quem olha, e o balão para o dono, em blocos. */
	private static final double OLHA = 9, CHAMA = 16;
	/** Até onde do posto está quem trabalha nele: o balão sai do bloco e vai para cima da cabeça dele. */
	private static final double AO_LADO = 5;
	/** De quantos em quantos ticks se procura em volta, até quantos pedaços de terreno, e quanto o alcance fica desenhado depois da tela. */
	private static final int PROCURA = 10, PEDACOS = 3, FICA = 300;
	/** A cortina do alcance: a altura e a cor. */
	private static final float ALTA = 1.1f;
	private static final int OURO = 0xFFC23D, MADEIRA = 0xFF3A2416, BEIRA = 0xFF6A4A2A, CREME = 0xFFFFF1D6;

	private static List<PostoMemoria> postos = List.of();
	/** Os galetos por perto com um recado, e o posto de que cada um fala (null = é dele mesmo: quer mostrar uma coisa). */
	private static final Map<GaloEntity, PostoMemoria> PEDEM = new LinkedHashMap<>();
	private static @Nullable BlockEntity naMira;
	/** O alcance de cada base que está desenhada: em cada beirada do quadrado, a altura do chão. */
	private static final Map<BlockPos, Beira> BEIRAS = new LinkedHashMap<>();
	private static @Nullable BlockPos mostrada;
	private static int raioMostrado, ate, agora;

	private record Beira(int raio, int[] alturas) {}

	private BaseNoMundo() {}

	public static void registrar() {
		ClientTickEvents.END_CLIENT_TICK.register(BaseNoMundo::tick);
		WorldRenderEvents.BEFORE_ENTITIES.register(BaseNoMundo::desenhar);
		WorldRenderEvents.END_MAIN.register(BaseNoMundo::desenharAlcance);
		AoSair.registrar(() -> {
			postos = List.of();
			PEDEM.clear();
			naMira = null;
			mostrada = null;
			BEIRAS.clear();
		});
	}

	/** O dono está olhando (ou acabou de olhar) a aba Base deste poleiro. */
	public static void mostrar(BlockPos poleiro, int raio) {
		mostrada = poleiro;
		raioMostrado = raio;
		ate = agora + FICA;
	}

	/** Para as cenas de teste: quantas bases têm o alcance desenhado agora, e o posto na mira. */
	public static int testeAlcances() {
		return BEIRAS.size();
	}

	public static @Nullable BlockPos testeNaMira() {
		return naMira == null ? null : naMira.getBlockPos();
	}

	/** Para as cenas de teste: os galetos com um recado em cima agora. */
	public static List<GaloEntity> testePedem() {
		return List.copyOf(PEDEM.keySet());
	}

	/** Para as cenas de teste: os postos que têm o balão agora. */
	public static List<BlockPos> testeBaloes() {
		final Player eu = Minecraft.getInstance().player;
		return postos.stream().filter(p -> chama(p, eu)).map(BlockEntity::getBlockPos).toList();
	}

	private static void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null)
			return;
		agora++;
		naMira = mc.player.pick(OLHA, 1, false) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK
				&& mc.level.getBlockEntity(h.getBlockPos()) instanceof BlockEntity b && (b instanceof PostoMemoria || b instanceof Cocho) ? b : null;
		if (agora % PROCURA != 0)
			return;
		final List<PostoMemoria> achados = new ArrayList<>();
		final Map<BlockPos, Integer> bases = new LinkedHashMap<>();
		final boolean comPosto = posto(mc.player.getMainHandItem()) || posto(mc.player.getOffhandItem());
		final int cx = mc.player.chunkPosition().x, cz = mc.player.chunkPosition().z;
		for (int x = cx - PEDACOS; x <= cx + PEDACOS; x++)
			for (int z = cz - PEDACOS; z <= cz + PEDACOS; z++)
				if (mc.level.getChunkSource().getChunkNow(x, z) instanceof LevelChunk pedaco)
					for (BlockEntity b : pedaco.getBlockEntities().values())
						if (b instanceof PostoMemoria p)
							achados.add(p);
						else if (comPosto && b instanceof PoleiroMemoria p && p.ehDe(mc.player))
							bases.put(p.getBlockPos(), p.base().raio());
		postos = achados;
		PEDEM.clear();
		for (GaloEntity g : mc.level.getEntitiesOfClass(GaloEntity.class, mc.player.getBoundingBox().inflate(CHAMA), g -> g.pede() != GaloEntity.PEDE_NADA))
			if (g.pede() == GaloEntity.PEDE_MOSTRAR)
				PEDEM.put(g, null);
			else
				postos.stream().filter(p -> chama(p, mc.player) && !PEDEM.containsValue(p) && p.porQueParou().ordinal() == g.pede() - GaloEntity.PEDE_PARADO
						&& p.getBlockPos().closerToCenterThan(g.position(), AO_LADO)).findFirst().ifPresent(p -> PEDEM.put(g, p));
		if (mostrada != null && agora < ate)
			bases.put(mostrada, raioMostrado);
		BEIRAS.keySet().retainAll(bases.keySet());
		bases.forEach((onde, raio) -> BEIRAS.put(onde, beira(mc.level, onde, raio)));
	}

	private static boolean posto(ItemStack item) {
		return item.getItem() instanceof BlockItem b && b.getBlock() instanceof PostoBlock;
	}

	/** Falta alguma coisa que só o dono resolve? Dormir, esperar a roça e estar de folga não pedem nada a ninguém. */
	private static boolean chama(PostoMemoria p, @Nullable Player quem) {
		final Parado porque = p.porQueParou();
		return porque != null && porque != Parado.DORMINDO && porque != Parado.ESPERANDO && porque != Parado.DESLIGADO && quem != null && p.ehDe(quem) && !p.isRemoved()
				&& p.getBlockPos().closerToCenterThan(quem.position(), CHAMA);
	}

	// ---------------------------------------------------------------- por cima do posto

	private static void desenhar(WorldRenderContext ctx) {
		final Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null || mc.options.hideGui || mc.screen != null || Demarcar.demarcando())
			return;
		final float parcial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
		if (naMira instanceof PostoMemoria p && !p.isRemoved())
			placa(ctx, mc, p, parcial);
		final float tick = mc.player.tickCount + parcial;
		PEDEM.keySet().removeIf(g -> g.isRemoved() || g.pede() == GaloEntity.PEDE_NADA);
		PEDEM.forEach((g, p) -> {
			if (p == null || p != naMira && chama(p, mc.player))
				balao(ctx, g.getPosition(parcial).add(0, g.getBbHeight() + 0.45, 0), p == null ? "do_dia" : "parado/" + p.porQueParou().id(), tick + g.getId() * 7);
		});
		for (PostoMemoria p : postos)
			if (p != naMira && !PEDEM.containsValue(p) && chama(p, mc.player))
				balao(ctx, emCima(p, 0.22), "parado/" + p.porQueParou().id(), tick + p.getBlockPos().hashCode() % 100);
	}

	private static Vec3 emCima(BlockEntity b, double mais) {
		final var forma = b.getBlockState().getShape(b.getLevel(), b.getBlockPos());
		return Vec3.atBottomCenterOf(b.getBlockPos()).add(0, (forma.isEmpty() ? 1 : forma.bounds().maxY) + mais, 0);
	}

	/** Leva o desenho até ali e devolve o tamanho de um ponto, que cresce um pouco de longe. */
	private static float ali(PoseStack pose, CameraRenderState camera, Vec3 onde) {
		final Vec3 la = onde.subtract(camera.pos);
		pose.translate(la.x, la.y, la.z);
		return 0.017f * (float) Mth.clamp(la.length() / 4, 0.75, 2.2);
	}

	private static Identifier textura(String nome) {
		return Identifier.fromNamespaceAndPath("galetocraft", "textures/gui/sprites/trabalho/" + nome + ".png");
	}

	private static void placa(WorldRenderContext ctx, Minecraft mc, PostoMemoria p, float parcial) {
		final PoseStack pose = ctx.matrices();
		final CameraRenderState camera = ctx.worldState().cameraRenderState;
		final Parado porque = p.porQueParou();
		pose.pushPose();
		final float k = ali(pose, camera, emCima(p, 0.25));
		if (porque != null) {
			// uma obra não precisa de base: qualquer construtor do Bando serve
			final Component frase = porque == Parado.SEM_GENTE && p instanceof Prancheta ? Textos.t("obra.sem_gente", Ajuda.TECLA.getTranslatedKeyMessage()) : porque.frase();
			Balao.naPonta(mc.font, p.getBlockState().getBlock().getName(), mc.font.split(frase, Balao.LARGURA), k * 1.1f, false, 0, pose, ctx.commandQueue(), camera);
			pose.popPose();
			return;
		}
		final Prancheta.Vista obra = p instanceof Prancheta o ? o.vista() : null;
		final Guardado fora = p.turma().isEmpty() ? Ajuda.fora(mc.player) : null;
		final String quem = !p.turma().isEmpty() ? p.turma().getFirst().especie() : fora != null ? fora.especie() : "";
		pose.mulPose(camera.orientation);
		pose.scale(k, -k, k);
		final Pincel t = Pincel.noAr(pose, ctx.commandQueue());
		final int w = 56, h = 32, x = -w / 2, y = -h;
		t.quadro(x - 1, y - 1, w + 2, h + 2, BEIRA);
		t.quadro(x, y, w, h, MADEIRA);
		t.figura(textura(p.talento().id()), x + 5, y + 5, 16, 16);
		if (!quem.isEmpty())
			t.figura(TelaBase.figuraId(quem), x + 28, y + 1, 24, 24);
		t.quadro(x + 4, y + h - 7, w - 8, 4, 0xFF1A100A);
		t.quadro(x + 4, y + h - 7, (int) Math.round((w - 8) * (obra != null ? obra.prontas() / (double) obra.total() : p.barra(parcial))), 4, 0xFF000000 | OURO);
		pose.popPose();
	}

	/** O balãozinho com o desenho do que falta, balançando devagar. */
	private static void balao(WorldRenderContext ctx, Vec3 onde, String desenho, float tick) {
		final PoseStack pose = ctx.matrices();
		final CameraRenderState camera = ctx.worldState().cameraRenderState;
		pose.pushPose();
		final float k = ali(pose, camera, onde.add(0, 0.04 * Math.sin(tick * 0.09), 0));
		pose.mulPose(camera.orientation);
		pose.scale(k, -k, k);
		final Pincel t = Pincel.noAr(pose, ctx.commandQueue());
		t.quadro(-13, -28, 26, 22, 0xFF5A3A22);
		t.quadro(-12, -29, 24, 24, 0xFF5A3A22);
		for (int i = 0; i < 4; i++)
			t.quadro(-4 + i, -5 + i, 8 - 2 * i, 1, 0xFF5A3A22);
		t.quadro(-11, -27, 22, 20, CREME);
		t.quadro(-12, -26, 24, 18, CREME);
		t.quadro(-3, -7, 6, 1, CREME);
		t.quadro(-2, -6, 4, 1, CREME);
		t.quadro(-1, -5, 2, 1, CREME);
		t.figura(textura(desenho), -8, -25, 16, 16);
		pose.popPose();
	}

	// ---------------------------------------------------------------- o alcance

	/** A altura do chão em cada bloco da beirada. Debaixo da terra ou num andar alto, a do poleiro. */
	private static Beira beira(ClientLevel mundo, BlockPos poleiro, int raio) {
		final int lado = 2 * raio + 1;
		final int[] l = new int[4 * lado];
		for (int i = 0; i < l.length; i++) {
			final BlockPos b = naBeira(poleiro, raio, i);
			final int y = mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b.getX(), b.getZ());
			l[i] = Math.abs(y - poleiro.getY()) > 8 ? poleiro.getY() : y;
		}
		return new Beira(raio, l);
	}

	/** O bloco de número {@code i} da beirada: um lado inteiro depois do outro (norte, leste, sul, oeste). */
	private static BlockPos naBeira(BlockPos poleiro, int raio, int i) {
		final int lado = 2 * raio + 1, k = i % lado - raio;
		return switch (i / lado) {
			case 0 -> poleiro.offset(k, 0, -raio);
			case 1 -> poleiro.offset(raio, 0, k);
			case 2 -> poleiro.offset(k, 0, raio);
			default -> poleiro.offset(-raio, 0, k);
		};
	}

	private static void desenharAlcance(WorldRenderContext ctx) {
		final Minecraft mc = Minecraft.getInstance();
		if (BEIRAS.isEmpty() || mc.level == null)
			return;
		final Vec3 camera = ctx.worldState().cameraRenderState.pos;
		final PoseStack.Pose pose = ctx.matrices().last();
		final VertexConsumer v = ctx.consumers().getBuffer(RenderTypes.debugQuads());
		final float pulso = 0.42f + 0.10f * Mth.sin((agora + mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)) * 0.08f);
		BEIRAS.forEach((poleiro, b) -> {
			final int lado = 2 * b.raio + 1;
			for (int i = 0; i < b.alturas.length; i++) {
				final BlockPos p = naBeira(poleiro, b.raio, i);
				final int qual = i / lado;
				final float x0 = (float) (p.getX() + (qual == 1 ? 1 : 0) - camera.x), z0 = (float) (p.getZ() + (qual == 2 ? 1 : 0) - camera.z);
				final float x1 = x0 + (qual % 2 == 0 ? 1 : 0), z1 = z0 + (qual % 2 == 0 ? 0 : 1), y = (float) (b.alturas[i] + 0.02 - camera.y);
				final int forte = Math.round(255 * pulso) << 24 | OURO, fraco = OURO;
				v.addVertex(pose, x0, y, z0).setColor(forte);
				v.addVertex(pose, x1, y, z1).setColor(forte);
				v.addVertex(pose, x1, y + ALTA, z1).setColor(fraco);
				v.addVertex(pose, x0, y + ALTA, z0).setColor(fraco);
			}
		});
	}
}
