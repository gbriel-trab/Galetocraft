package br.galetocraft.client.tela;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

import com.mojang.blaze3d.platform.InputConstants;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.NivelNaMira;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.banda.Bandinha;
import br.galetocraft.client.foto.Visor;
import br.galetocraft.client.lacos.TrocaNoAr;
import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.mapa.Mapinha;
import br.galetocraft.client.mapa.Radar;
import br.galetocraft.client.mestre.NoiteNoTerreiro;
import br.galetocraft.client.obra.Demarcar;
import br.galetocraft.cura.CuradorBlock;
import br.galetocraft.evolucao.Evolucao;
import br.galetocraft.guia.Guia;
import br.galetocraft.guia.Passo;
import br.galetocraft.registro.CaixaBlock;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.regiao.MarcoBlock;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.base.PostosDaBase;
import br.galetocraft.trabalho.companheiro.Dupla;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O {@link Guia} enquanto se joga: um cartão pequeno, embaixo do mapinha, com a coisa da vez, a tecla desenhada e a seta de para onde ir;
 * e, no mundo, uma seta dourada pulando em cima do que ele aponta. Quem cumpre vê o cartão ficar verde, com o presente. A tecla dele abre
 * {@link PaginaComeco "Como se joga"}. Quem já aprendeu tudo só o vê por uns segundos, quando há uma coisa nova para fazer.
 */
public final class GuiaNaTela {
	public static final KeyMapping TECLA = KeyBindingHelper.registerKeyBinding(
			new KeyMapping("key.galetocraft.guia", InputConstants.Type.KEYSYM, InputConstants.KEY_J, GaletocraftClient.TECLA_EQUIPE.getCategory()));

	/** O cartão, em pontos: largura do texto, a cara de quem fala e a folga. */
	private static final int TEXTO = 122, CARA = 24, FOLGA = 5;
	/** Quantos tiques fica a festa de um passo cumprido, e o recado de quem já aprendeu tudo. */
	private static final int FESTA = 90, RECADO = 500;
	/** A menos blocos que isto, o alvo já está na cara. */
	private static final int CHEGOU = 5;

	/** O que o cartão aponta: o lugar e, se é um galeto, quem. */
	private record Alvo(Vec3 onde, Radar.@Nullable Visto quem) {
		Vec3 agora(float parte) {
			return this.quem == null ? this.onde : this.quem.onde(parte).add(0, this.quem.quem.alturaDoDesenho() + 0.35, 0);
		}
	}

	/** Uma linha de instrução: a tecla (ou o botão do mouse) e o que fazer com ela. */
	record Dica(@Nullable String tecla, boolean rato, Component texto) {
		static Dica so(Component texto) {
			return new Dica(null, false, texto);
		}
	}

	/** O que o cartão diz, medido uma vez por tique: entre um tique e outro nada nele muda. */
	private record Pronto(int quando, Passo passo, Dica dica, int antes, List<FormattedCharSequence> linhas, int @Nullable [] conta) {}

	private static @Nullable Pronto pronto;

	private static final Deque<Passo> FESTAS = new ArrayDeque<>();
	private static @Nullable Passo festa;
	private static int resta, recado, seguido = -1;
	private static @Nullable Alvo alvo;
	/** O próximo passo de quem já aprendeu tudo, e a última frase que ele viu. */
	private static @Nullable Component depois;
	private static String dita = "";
	/** Onde o cartão está, {x, y, largura, altura}; null = fora da tela. */
	private static int @Nullable [] lugar;

	private GuiaNaTela() {}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Guia.Cumpriu.TIPO, (c, ctx) -> {
			for (Passo p : Passo.values())
				if (p.id().equals(c.passo()) && p != Passo.ESCOLHER && Opcoes.guia())
					FESTAS.add(p);
		});
		ClientTickEvents.END_CLIENT_TICK.register(GuiaNaTela::tique);
		AoSair.registrar(() -> {
			FESTAS.clear();
			festa = null;
			resta = recado = 0;
			seguido = -1;
			alvo = null;
			depois = null;
			dita = "";
		});
		HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, GaletocraftMod.id("guia_seta"), GuiaNaTela::noMundo);
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, GaletocraftMod.id("guia"), GuiaNaTela::cartao);
	}

	/** Ainda ensina a lutar e a capturar, ou festeja um dos dois: nenhum outro aviso do mod aparece por cima do cartão. */
	public static boolean donoDoCanto() {
		final LocalPlayer eu = Minecraft.getInstance().player;
		if (eu == null || !Opcoes.guia())
			return false;
		final Guia.Estado dele = Guia.de(eu);
		return !dele.fez(Passo.LUTAR) || !dele.fez(Passo.CAPTURAR) || festa == Passo.LUTAR || festa == Passo.CAPTURAR || FESTAS.contains(Passo.LUTAR)
				|| FESTAS.contains(Passo.CAPTURAR);
	}

	private static void tique(Minecraft mc) {
		while (TECLA.consumeClick())
			if (mc.player != null && mc.screen == null)
				mc.setScreen(new TelaGaletario(0));
		final LocalPlayer eu = mc.player;
		if (eu == null)
			return;
		if (mc.screen instanceof TelaMapa && !Guia.de(eu).fez(Passo.MAPA) && eu.tickCount % 10 == 0)
			ClientPlayNetworking.send(new Guia.Pedido(Passo.MAPA.id(), false));
		if (!aparece(mc))
			return;
		if (resta > 0 && --resta == 0)
			festa = null;
		if (festa == null && !FESTAS.isEmpty()) {
			festa = FESTAS.poll();
			resta = FESTA;
			mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.4f, 0.5f));
		}
		recado = Math.max(0, recado - 1);
		if (eu.tickCount % 5 == 0)
			alvo = Opcoes.guia() ? procurar(eu, Guia.de(eu).daVez()) : null;
		if (Opcoes.guia() && Guia.de(eu).daVez() == null && eu.tickCount % 40 == 0) {
			depois = Agora.passo(eu).frase();
			if (!depois.getString().equals(dita)) {
				dita = depois.getString();
				recado = RECADO;
			}
		}
	}

	/** O recado "E agora?" está na tela? */
	private static boolean eAgora(LocalPlayer eu) {
		return Opcoes.guia() && recado > 0 && depois != null && festa == null && Guia.de(eu).daVez() == null;
	}

	/** Com F1, com o F3, com uma tela aberta, de espectador, na Rinha, com a máquina de fotos, marcando uma área, na troca ou na roda da fogueira, ele não aparece. */
	private static boolean aparece(Minecraft mc) {
		return !EvolucaoNaTela.mostrando() && !EncantadoNaTela.mostrando() && !Demarcar.demarcando() && mc.player != null && !mc.options.hideGui && mc.screen == null && !mc.player.isSpectator() && !Bandinha.naRinha() && !Visor.aberto()
				&& !mc.debugEntries.isOverlayVisible() && !TrocaNoAr.noAr() && !NoiteNoTerreiro.naRoda();
	}

	// ---------------------------------------------------------------- o que apontar

	private static @Nullable Alvo procurar(LocalPlayer eu, @Nullable Passo passo) {
		return switch (passo) {
			case LUTAR, CAPTURAR, TRES -> galeto();
			case TERRA -> Guia.de(eu).terra().map(t -> lugar(eu, t)).orElse(null);
			case VILA -> {
				final BlockPos v = Agora.ondeHaVila(eu);
				yield v == null ? null : lugar(eu, v);
			}
			case null, default -> null;
		};
	}

	/** De longe, a altura do lugar não diz nada: a seta fica na altura dos olhos. */
	private static Alvo lugar(LocalPlayer eu, BlockPos la) {
		return new Alvo(new Vec3(la.getX() + 0.5, eu.getEyeY() + 2, la.getZ() + 0.5), null);
	}

	/** O galeto do mato mais perto. Só troca de galeto quando outro está bem mais perto que o de antes. */
	private static @Nullable Alvo galeto() {
		final List<Radar.Visto> l = Mapa.radar().vistos().stream().filter(Radar.Visto::solto).toList();
		final Radar.Visto perto = l.stream().min(Comparator.comparingDouble(Radar.Visto::longe)).orElse(null);
		if (perto == null)
			return null;
		final Radar.Visto antes = l.stream().filter(v -> v.quem.getId() == seguido).findFirst().orElse(perto);
		final Radar.Visto qual = perto.longe() < antes.longe() * 0.6 ? perto : antes;
		seguido = qual.quem.getId();
		return new Alvo(qual.onde(1), qual);
	}

	// ---------------------------------------------------------------- o que dizer

	static Component titulo(Passo p) {
		return Textos.t("guia." + p.id());
	}

	/** O nome escrito na tecla; das setas do teclado, a setinha. */
	static String tecla(KeyMapping k) {
		return k.matches(new KeyEvent(InputConstants.KEY_UP, 0, 0)) ? "↑" : k.matches(new KeyEvent(InputConstants.KEY_DOWN, 0, 0)) ? "↓" : k.getTranslatedKeyMessage().getString();
	}

	static Dica dica(LocalPlayer eu, Passo p) {
		final Component texto = Textos.t("guia." + p.id() + ".faz");
		return switch (p) {
			case ESCOLHER -> new Dica(tecla(GaletocraftClient.TECLA_EQUIPE), false, texto);
			case LUTAR -> alvo == null && p == Guia.de(eu).daVez() ? Dica.so(Textos.t("guia.ande")) : new Dica(tecla(GaletocraftClient.TECLA_LANCAR), false, texto);
			case SOLTAR -> new Dica(tecla(GaletocraftClient.TECLA_LANCAR), false, texto);
			case CAPTURAR -> tem(eu, ModItens.PENA_CAPTURA) ? new Dica(null, true, texto) : Dica.so(Textos.t("guia.capturar.sem"));
			case TROCAR -> bandoDeUm(eu) ? Dica.so(Textos.t("guia.trocar.sem")) : new Dica(tecla(Escolhendo.ANTES) + " " + tecla(Escolhendo.DEPOIS), false, texto);
			case AJUDAR -> {
				final Dupla.Convite c = Dupla.Convite.de(eu);
				yield Dica.so(c == null ? Textos.t("guia.ajudar.faz", Component.keybind("key.galetocraft.ajuda")) : c.frase());
			}
			case CURAR -> tem(eu, CuradorBlock.CURADOR.asItem()) ? new Dica(null, true, Textos.t("guia.curar.tem")) : Dica.so(texto);
			case GUARDAR -> tem(eu, CaixaBlock.CAIXA.asItem()) ? new Dica(null, true, Textos.t("guia.guardar.tem")) : Dica.so(texto);
			case AREA -> tem(eu, PostosDaBase.ESTACA.asItem()) ? new Dica(null, true, texto) : Dica.so(Textos.t("guia.area.sem"));
			case MAPA -> new Dica(tecla(Mapa.TECLA_MAPA), false, texto);
			case TRES -> Dica.so(texto);
			case POLEIRO -> tem(eu, PoleiroBlock.POLEIRO.asItem()) ? new Dica(null, true, texto)
					: Mapa.lugares().stream().anyMatch(l -> l.tipo().equals("poleiro")) ? new Dica(null, true, Textos.t("guia.poleiro.vazio")) : Dica.so(Textos.t("guia.poleiro.sem"));
			case RECANTO -> tem(eu, MarcoBlock.MARCO.asItem()) ? new Dica(null, true, Textos.t("guia.recanto.tem")) : Dica.so(texto);
			case TERRA -> Guia.de(eu).dono().isEmpty() ? Dica.so(Textos.t("guia.terra.longe")) : Dica.so(Textos.t("guia.terra.faz", Component.translatable("entity.galetocraft." + Guia.de(eu).dono())));
			case VILA -> Dica.so(alvo == null ? Textos.t("guia.vila.longe") : texto);
			case CRESCER -> Dica.so(texto);
		};
	}

	private static boolean bandoDeUm(LocalPlayer eu) {
		return EquipeTreinador.de(eu).equipe().size() < 2;
	}

	private static boolean tem(LocalPlayer eu, Item que) {
		return eu.getInventory().contains((ItemStack i) -> i.is(que));
	}

	/** Quanto já foi de um passo comprido, {feito, total}; null = é uma coisa só. */
	static int @Nullable [] conta(LocalPlayer eu, Passo p) {
		final List<Guardado> bando = EquipeTreinador.de(eu).equipe();
		return switch (p) {
			case TRES -> new int[] { Math.min(bando.size(), GerenciadorRinhas.TAMANHO_EQUIPE_RINHA), GerenciadorRinhas.TAMANHO_EQUIPE_RINHA };
			case CRESCER -> new int[] { Math.min(bando.stream().filter(g -> Evolucao.adulta(g) != null).mapToInt(g -> g.individuo().nivel()).max()
					.orElse(bando.stream().mapToInt(g -> g.individuo().nivel()).max().orElse(0)), Evolucao.NIVEL), Evolucao.NIVEL };
			default -> null;
		};
	}

	/** Quem fala no cartão: o escolhido. */
	static String parceiro(LocalPlayer eu) {
		final Guardado ele = Escolhendo.de(eu);
		return ele == null ? "cinerim" : ele.especie();
	}

	// ---------------------------------------------------------------- o cartão

	private static void cartao(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		lugar = null;
		if (!aparece(mc))
			return;
		final LocalPlayer eu = mc.player;
		final int[] onde = Mapinha.direita(eu);
		if (festa != null && Opcoes.guia())
			festejar(g, mc.font, festa, onde[0], onde[1]);
		else if (Opcoes.guia() && eu.hasAttached(Guia.TIPO)) {
			final Passo passo = Guia.de(eu).daVez();
			if (passo != null)
				daVez(g, mc.font, eu, passo, onde[0], onde[1], tempo.getGameTimeDeltaPartialTick(true));
			else if (recado > 0 && depois != null)
				recado(g, mc.font, eu, depois, onde[0], onde[1]);
		}
	}

	private static void moldura(GuiGraphics g, int x, int y, int w, int h, int cor) {
		AjudaNaTela.placa(g, x, y, w, h);
		g.fill(x, y, x + 2, y + h, cor);
		lugar = new int[] { x, y, w, h };
	}

	private static void daVez(GuiGraphics g, Font font, LocalPlayer eu, Passo passo, int beirada, int y, float parte) {
		if (pronto == null || pronto.quando != eu.tickCount || pronto.passo != passo) {
			final Dica nova = dica(eu, passo);
			final int recuo = nova.tecla != null ? font.width(nova.tecla) + 9 : nova.rato ? 13 : 0;
			pronto = new Pronto(eu.tickCount, passo, nova, recuo, font.split(nova.texto, TEXTO - recuo), conta(eu, passo));
		}
		final Dica d = pronto.dica;
		final int antes = pronto.antes;
		final List<FormattedCharSequence> linhas = pronto.linhas;
		final int[] conta = pronto.conta;
		final double longe = alvo == null ? 0 : alvo.onde.multiply(1, 0, 1).distanceTo(eu.position().multiply(1, 0, 1));
		final boolean seta = alvo != null && longe > CHEGOU;
		final int larga = Math.max(font.width(titulo(passo)), Math.max(antes + linhas.stream().mapToInt(font::width).max().orElse(0), seta ? 70 : 0));
		final int w = FOLGA * 2 + CARA + 5 + larga + 2, h = FOLGA + 11 + Math.max(linhas.size() * 10, d.tecla != null ? 15 : 12) + (conta != null ? 7 : 0) + (seta ? 13 : 0) + 8, x = beirada - w;
		moldura(g, x, y, w, h, Terreiro.DOURADO);
		TelaBase.figura(g, parceiro(eu), x + FOLGA, y + FOLGA + 1, CARA, -1);
		final int tx = x + FOLGA + CARA + 5;
		int ty = y + FOLGA;
		g.drawString(font, titulo(passo), tx, ty, Terreiro.DOURADO, true);
		ty += 11;
		if (d.tecla != null)
			AjudaNaTela.tecla(g, font, d.tecla, tx, ty, font.width(d.tecla) + 5);
		else if (d.rato)
			AjudaNaTela.rato(g, tx, ty, true);
		int ly = ty + (d.tecla != null || d.rato ? 2 : 0);
		for (FormattedCharSequence l : linhas) {
			g.drawString(font, l, tx + antes, ly, Terreiro.TEXTO, true);
			ly += 10;
		}
		ty = Math.max(ly, ty + (d.tecla != null ? 15 : 12));
		if (conta != null) {
			TelaBase.barra(g, tx, ty, larga - 30, 4, conta[0] / (double) conta[1], Terreiro.DOURADO);
			final String n = conta[0] + "/" + conta[1];
			g.drawString(font, n, tx + larga - font.width(n), ty - 2, Terreiro.TEXTO, true);
			ty += 7;
		}
		if (seta) {
			seta(g, tx + 6, ty + 5, giro(eu, alvo.onde, parte));
			g.drawString(font, Textos.t("guia.blocos", (int) Math.round(longe)), tx + 17, ty + 1, Terreiro.SUAVE, true);
		}
		pontos(g, eu, passo, x + FOLGA, y + h - 6);
		cantoDaTecla(g, font, x + w, y + h);
	}

	/** Pendurada na beirada de baixo, a tecla que abre a explicação: ali ela não cobre palavra nenhuma. */
	private static void cantoDaTecla(GuiGraphics g, Font font, int direita, int embaixo) {
		if (TECLA.isUnbound())
			return;
		final String j = tecla(TECLA);
		final int w = font.width(j) + 5;
		AjudaNaTela.tecla(g, font, j, direita - w - 3, embaixo - 6, w);
	}

	/** Uma bolinha para cada passo: cheia a que já foi, piscando a da vez. */
	static void pontos(GuiGraphics g, LocalPlayer eu, @Nullable Passo daVez, int x, int y) {
		for (Passo p : Passo.values()) {
			final int cor = Guia.de(eu).fez(p) ? 0xFF6FC24A : p == daVez && eu.tickCount / 10 % 2 == 0 ? Terreiro.DOURADO : 0xFF6A4A2A;
			g.fill(x, y, x + 3, y + 3, cor);
			x += 5;
		}
	}

	/** Para que lado virar a seta, em radianos: 0 = em frente, para cima. */
	private static float giro(LocalPlayer eu, Vec3 la, float parte) {
		final Vec3 daqui = eu.getPosition(parte);
		final double alvo = Math.toDegrees(Math.atan2(la.z - daqui.z, la.x - daqui.x)) - 90;
		return (float) Math.toRadians(Mth.wrapDegrees(alvo - eu.getViewYRot(parte)));
	}

	/** Uma seta de 11 por 11, virada para lá. */
	private static void seta(GuiGraphics g, int cx, int cy, float giro) {
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate(giro);
		for (int borda = 1; borda >= 0; borda--) {
			final int cor = borda == 1 ? 0xFF24140A : Terreiro.DOURADO;
			for (int i = 0; i < 5; i++)
				g.fill(-i - borda, -5 + i - borda, i + 1 + borda, -4 + i + borda, cor);
			g.fill(-1 - borda, 0 - borda, 2 + borda, 5 + borda, cor);
		}
		g.pose().popMatrix();
	}

	private static void festejar(GuiGraphics g, Font font, Passo passo, int beirada, int y) {
		final Component viva = Textos.t("guia.viva"), nome = titulo(passo);
		final List<ItemStack> premio = passo.premio();
		final int larga = Math.max(font.width(viva), font.width(nome)), w = FOLGA * 2 + 20 + larga + 6 + premio.size() * 20, h = 32, x = beirada - w;
		final int sobe = Math.max(0, resta - FESTA + 6); // chega com um pulinho
		moldura(g, x, y - sobe, w, h, 0xFF8BE05A);
		g.fill(x + 2, y - sobe + 1, x + w - 1, y - sobe + h - 1, 0x70357A2A);
		certo(g, x + FOLGA + 2, y - sobe + 9, 2, 0xFF8BE05A);
		g.drawString(font, viva, x + FOLGA + 22, y - sobe + 6, 0xFFB8F58A, true);
		g.drawString(font, nome, x + FOLGA + 22, y - sobe + 17, Terreiro.TEXTO, true);
		int ix = x + w - premio.size() * 20 - 1;
		for (ItemStack pilha : premio) {
			g.renderItem(pilha, ix, y - sobe + 8);
			g.renderItemDecorations(font, pilha, ix, y - sobe + 8);
			ix += 20;
		}
	}

	/** Um certo de 7 por 6, desenhado a ponto. */
	static void certo(GuiGraphics g, int x, int y, int escala, int cor) {
		final int[][] p = { { 0, 3 }, { 1, 4 }, { 2, 5 }, { 3, 4 }, { 4, 3 }, { 5, 2 }, { 6, 1 } };
		for (int[] q : p)
			g.fill(x + q[0] * escala + 1, y + (q[1] - 1) * escala + 1, x + (q[0] + 1) * escala + 1, y + (q[1] + 1) * escala + 1, 0xFF24140A);
		for (int[] q : p)
			g.fill(x + q[0] * escala, y + (q[1] - 1) * escala, x + (q[0] + 1) * escala, y + (q[1] + 1) * escala, cor);
	}

	/** Quem já aprendeu tudo: uma ideia do que fazer, por uns segundos. */
	private static void recado(GuiGraphics g, Font font, LocalPlayer eu, Component frase, int beirada, int y) {
		final List<FormattedCharSequence> linhas = font.split(frase, TEXTO);
		final int larga = Math.max(font.width(Textos.t("guia.agora")), linhas.stream().mapToInt(font::width).max().orElse(0));
		final int w = FOLGA * 2 + CARA + 5 + larga + 2, h = Math.max(CARA + FOLGA * 2, FOLGA * 2 + 11 + linhas.size() * 10), x = beirada - w;
		moldura(g, x, y, w, h, Terreiro.DOURADO);
		TelaBase.figura(g, parceiro(eu), x + FOLGA, y + FOLGA, CARA, -1);
		int ly = y + FOLGA + 1;
		g.drawString(font, Textos.t("guia.agora"), x + FOLGA + CARA + 5, ly, Terreiro.DOURADO, true);
		for (FormattedCharSequence l : linhas)
			g.drawString(font, l, x + FOLGA + CARA + 5, ly += 10, Terreiro.TEXTO, true);
		cantoDaTecla(g, font, x + w, y + h);
	}

	// ---------------------------------------------------------------- no mundo

	/** A seta dourada que pula em cima do alvo. Quem já o tem na mira vê a tecla ali, e a seta dá licença. */
	private static void noMundo(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		if (alvo == null || festa != null || !aparece(mc) || !Opcoes.guia())
			return;
		final float parte = tempo.getGameTimeDeltaPartialTick(true);
		if (alvo.quem != null && (alvo.quem.quem.isRemoved() || NivelNaMira.alvo() == alvo.quem.quem))
			return;
		final Vec3 onde = alvo.agora(parte);
		final Camera c = mc.gameRenderer.getMainCamera();
		if (!c.isInitialized() || onde.subtract(c.position()).toVector3f().dot(c.forwardVector()) < 0.1f)
			return;
		final Vec3 q = mc.gameRenderer.projectPointToScreen(onde);
		final double x = (q.x + 1) / 2 * g.guiWidth(), y = (1 - q.y) / 2 * g.guiHeight();
		if (x < 8 || y < 14 || x > g.guiWidth() - 8 || y > g.guiHeight() - 45 || lugar != null && x > lugar[0] - 8 && y > lugar[1] - 14 && y < lugar[1] + lugar[3] + 14)
			return;
		final double pulo = Math.abs(Math.sin((mc.player.tickCount + parte) * 0.18)) * 5;
		g.pose().pushMatrix();
		g.pose().translate((float) x, (float) (y - 7 - pulo));
		seta(g, 0, 0, Mth.PI);
		g.pose().popMatrix();
	}

	// ---------------------------------------------------------------- para as cenas

	/** Onde o cartão está agora, {x, y, largura, altura}; null = não está na tela. */
	public static int @Nullable [] testeLugar() {
		return lugar == null ? null : lugar.clone();
	}

	/** Para as cenas: o recado "E agora?" está na tela? */
	public static boolean testeEAgora(LocalPlayer eu) {
		return eAgora(eu) && lugar != null;
	}

	/** O que o cartão festeja agora, ou null. */
	public static @Nullable Passo testeFesta() {
		return festa;
	}

	/** O alvo da seta, ou null. */
	public static @Nullable Vec3 testeAlvo() {
		return alvo == null ? null : alvo.onde;
	}

	/** O que o cartão manda fazer agora. */
	public static String testeDica() {
		final LocalPlayer eu = Objects.requireNonNull(Minecraft.getInstance().player);
		final Passo p = Guia.de(eu).daVez();
		return p == null ? "" : dica(eu, p).texto().getString();
	}

}
