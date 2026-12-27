package br.galetocraft.client.foto;

import java.util.List;
import java.util.Optional;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.NivelNaMira;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.foto.Cena;
import br.galetocraft.foto.MaquinaEmprestada;
import br.galetocraft.foto.MaquinaEmprestada.Mirar;
import br.galetocraft.foto.MaquinaEmprestada.NaLente;
import br.galetocraft.foto.Olhar;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A máquina emprestada no olho: o pano preto em volta, a janela do tamanho da foto e o que sairia nela agora. Um clique a levanta, outro bate;
 * a roda do mouse aproxima, e quem se agacha, troca de item ou abre uma tela a guarda. Quem sabe o que está no quadro é o servidor.
 */
public final class Visor {
	/** O campo de visão de quem olha por ela sem aproximar, em graus: o mesmo para todo mundo, para a janela mostrar o que a foto pega. */
	public static final float CAMPO = 70;
	private static final float PASSO = 1.25f;
	/** Quanto dura o clarão, e quanto se espera entre duas fotos, em ticks. */
	private static final int CLARAO = 7, ENTRE = 16;
	/** Meia altura da janela, em partes da altura da tela. */
	private static final float MEIA = 0.385f;
	private static final int PANO = 0xFF0D090B, DOBRA = 0x14FFFFFF, FIO = 0xFFB98A3E, CREME = 0xFFF3E6C8, OURO = 0xFFFFD35A, CINZA = 0xFF9A9088;

	private static boolean aberto, solto = true;
	private static float zoom = 1;
	/** Ticks desde que a máquina subiu e desde a última foto. */
	private static int idade, foto = ENTRE;
	private static NaLente lente = NaLente.NADA;

	private Visor() {}

	public static void registrar() {
		MaquinaEmprestada.aoUsar = Visor::abrir;
		ClientPlayNetworking.registerGlobalReceiver(NaLente.TIPO, (n, ctx) -> lente = n);
		ClientTickEvents.END_CLIENT_TICK.register(Visor::tique);
		for (Identifier barra : List.of(VanillaHudElements.CROSSHAIR, VanillaHudElements.HOTBAR, VanillaHudElements.ARMOR_BAR, VanillaHudElements.HEALTH_BAR, VanillaHudElements.FOOD_BAR, VanillaHudElements.AIR_BAR,
				VanillaHudElements.MOUNT_HEALTH, VanillaHudElements.INFO_BAR, VanillaHudElements.EXPERIENCE_LEVEL, VanillaHudElements.HELD_ITEM_TOOLTIP, VanillaHudElements.STATUS_EFFECTS, VanillaHudElements.BOSS_BAR,
				VanillaHudElements.SCOREBOARD))
			HudElementRegistry.replaceElement(barra, antes -> (g, tempo) -> {
				if (!aberto) // pela janela só se vê o mundo
					antes.render(g, tempo);
			});
		HudElementRegistry.addLast(GaletocraftMod.id("visor"), Visor::desenhar);
		AoSair.registrar(() -> aberto = false);
	}

	/** A máquina está no olho. */
	public static boolean aberto() {
		return aberto;
	}

	/** Quantas vezes ela aproxima agora. */
	public static float zoom() {
		return zoom;
	}

	private static boolean naMao(LocalPlayer eu) {
		return eu.getMainHandItem().is(ModItens.MAQUINA_EMPRESTADA) || eu.getOffhandItem().is(ModItens.MAQUINA_EMPRESTADA);
	}

	private static void abrir() {
		final Minecraft mc = Minecraft.getInstance();
		if (aberto || mc.player == null || mc.player.isShiftKeyDown() || !mc.options.getCameraType().isFirstPerson())
			return;
		aberto = true;
		solto = false;
		zoom = 1;
		idade = 0;
		foto = ENTRE;
		lente = NaLente.NADA;
		mc.player.playSound(SoundEvents.SPYGLASS_USE, 0.7f, 1.3f);
		ClientPlayNetworking.send(new Mirar(zoom, false));
	}

	private static void fechar() {
		if (!aberto)
			return;
		aberto = false;
		final Minecraft mc = Minecraft.getInstance();
		if (mc.player != null)
			mc.player.playSound(SoundEvents.SPYGLASS_STOP_USING, 0.7f, 1.3f);
		if (ClientPlayNetworking.canSend(Mirar.TIPO))
			ClientPlayNetworking.send(new Mirar(0, false));
	}

	private static void tique(Minecraft mc) {
		solto |= !mc.options.keyUse.isDown() && !mc.options.keyAttack.isDown();
		if (!aberto)
			return;
		idade++;
		foto++;
		if (mc.player == null || mc.player.isDeadOrDying() || mc.screen != null || !naMao(mc.player) || mc.options.keyShift.isDown() || !mc.options.getCameraType().isFirstPerson())
			fechar();
	}

	/**
	 * Apertaram o botão de usar ou o de bater. Devolve se o clique era da máquina: com ela no olho nada mais se clica, e quem a tem na mão e mira
	 * um galeto quer é a foto dele.
	 */
	public static boolean clicou(boolean usar) {
		final Minecraft mc = Minecraft.getInstance();
		if (!aberto) {
			if (!usar || mc.player == null || !mc.player.getMainHandItem().is(ModItens.MAQUINA_EMPRESTADA) || !(mc.hitResult instanceof EntityHitResult h && h.getEntity() instanceof GaloEntity))
				return false;
			if (solto)
				abrir();
			return true;
		}
		if (solto && foto >= ENTRE) {
			foto = 0;
			ClientPlayNetworking.send(new Mirar(zoom, true));
		}
		solto = false;
		return true;
	}

	/** A roda do mouse aproxima e afasta. Devolve se era dela. */
	public static boolean roda(double alto) {
		if (!aberto || Minecraft.getInstance().screen != null)
			return false;
		final float novo = Mth.clamp(alto > 0 ? zoom * PASSO : zoom / PASSO, 1, Olhar.ZOOM);
		if (novo != zoom) {
			zoom = novo;
			Minecraft.getInstance().player.playSound(SoundEvents.LEVER_CLICK, 0.15f, 1.6f + zoom * 0.1f);
			ClientPlayNetworking.send(new Mirar(zoom, false));
		}
		return true;
	}

	// ---------------------------------------------------------------- na tela

	private static void desenhar(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		if (!aberto || mc.player == null || mc.options.hideGui)
			return;
		final float parcial = tempo.getGameTimeDeltaPartialTick(false);
		final int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
		final int a = Math.min(Math.round(h * MEIA), Math.round(w * 0.46f * 3 / 4)), l = a * 4 / 3, x0 = cx - l, x1 = cx + l, y0 = cy - a, y1 = cy + a;
		alvo(g, mc, x0, y0, x1, y1);
		if (foto + parcial < CLARAO)
			g.fill(x0, y0, x1, y1, Math.round(255 * (1 - (foto + parcial) / CLARAO)) << 24 | 0xFFFDF2);
		// o pano preto cai em volta da janela, com umas dobras
		g.fill(0, 0, w, y0, PANO);
		g.fill(0, y1, w, h, PANO);
		g.fill(0, y0, x0, y1, PANO);
		g.fill(x1, y0, w, y1, PANO);
		for (int i = 0; i * 23 < w; i++) {
			final int d = i * 23 + i * i * 7 % 11;
			for (int[] f : d > x0 && d < x1 ? new int[][] { { 0, y0 }, { y1, h } } : new int[][] { { 0, h } })
				g.fill(d, f[0], d + 2, f[1], DOBRA);
		}
		// o vidro: um fio de latão, com os cantos arredondados
		g.renderOutline(x0 - 1, y0 - 1, 2 * l + 2, 2 * a + 2, FIO);
		for (int i = 0; i < 4; i++) {
			final int n = 4 - i - (i == 0 ? 0 : 1);
			for (int[] c : new int[][] { { x0, y0 + i }, { x0, y1 - 1 - i }, { x1 - n, y0 + i }, { x1 - n, y1 - 1 - i } })
				g.fill(c[0], c[1], c[0] + n, c[1] + 1, PANO);
		}
		letreiro(g, mc, cx, y1 + 7);
		final Component ajuda = Textos.t("foto.visor.ajuda", mc.options.keyUse.getTranslatedKeyMessage(), mc.options.keyShift.getTranslatedKeyMessage());
		g.pose().pushMatrix();
		g.pose().translate(cx, y0 - 9);
		g.pose().scale(0.75f, 0.75f);
		g.drawString(mc.font, ajuda, -mc.font.width(ajuda) / 2, 0, CINZA, false);
		g.pose().popMatrix();
		if (zoom > 1) {
			final String vezes = Textos.s("foto.visor.zoom", Math.round(zoom * 10) / 10, Math.round(zoom * 10) % 10);
			g.drawString(mc.font, vezes, x1 - 6 - mc.font.width(vezes), y0 + 6, CREME, true);
		}
	}

	/** Quem sairia, e a cena que seria; em dourado, o que ainda falta no álbum. */
	private static void letreiro(GuiGraphics g, Minecraft mc, int cx, int y) {
		final Entity quem = lente.quem() < 0 ? null : mc.level.getEntity(lente.quem());
		final Optional<Cena> cena = lente.cena();
		final boolean novo = quem != null && !lente.longe() && lente.falta();
		Component texto = !(quem instanceof GaloEntity galeto) ? Textos.t("foto.visor.ninguem")
				: lente.longe() ? Textos.t("foto.visor.longe")
				: cena.isPresent() ? Textos.t("foto.visor.cena", NivelNaMira.nome(galeto), Textos.t("foto.cena." + cena.get().id())) : NivelNaMira.nome(galeto).copy();
		if (novo)
			texto = Textos.t("foto.visor.falta", texto);
		g.drawString(mc.font, texto, cx - mc.font.width(texto) / 2, y, novo ? OURO : quem == null || lente.longe() ? CINZA : CREME, true);
	}

	/** Quatro cantinhos em volta de quem sairia. */
	private static void alvo(GuiGraphics g, Minecraft mc, int x0, int y0, int x1, int y1) {
		final Entity quem = lente.quem() < 0 ? null : mc.level.getEntity(lente.quem());
		if (quem == null || foto < CLARAO)
			return;
		final Vec3 meio = quem.getBoundingBox().getCenter(), la = mc.gameRenderer.projectPointToScreen(meio), alto = mc.gameRenderer.projectPointToScreen(meio.add(0, quem.getBbHeight() / 2, 0));
		if (la.z > 1)
			return; // atrás de quem olha
		final int w = g.guiWidth(), h = g.guiHeight(), cx = (int) Math.round((la.x + 1) * w / 2), cy = (int) Math.round((1 - la.y) * h / 2), r = Math.clamp((int) Math.round((alto.y - la.y) * h / 2 * 1.15), 7, (y1 - y0) / 2 - 8);
		if (cx < x0 || cx > x1 || cy < y0 || cy > y1)
			return;
		final int cor = lente.longe() ? CINZA : lente.falta() ? OURO : CREME, n = Math.max(3, r / 4);
		for (int sx = -1; sx <= 1; sx += 2)
			for (int sy = -1; sy <= 1; sy += 2) {
				final int px = cx + sx * r, py = cy + sy * r;
				g.fill(Math.min(px, px - sx * n), py, Math.max(px, px - sx * n) + 1, py + 1, cor);
				g.fill(px, Math.min(py, py - sy * n), px + 1, Math.max(py, py - sy * n) + 1, cor);
			}
	}

	// ---------------------------------------------------------------- para as provas

	public static NaLente testeLente() {
		return lente;
	}
}
