package br.galetocraft.client.rasgado;

import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.mapa.Vista;
import br.galetocraft.rasgado.Mesa;
import br.galetocraft.rasgado.Rascunho;
import br.galetocraft.rasgado.Rasgado;
import br.galetocraft.rasgado.RasgadoRegras;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * O papel por cima do mapa do jogo: do tamanho certo para o zoom, meio transparente enquanto a mão o escorrega. Quando o desenho casa com o
 * chão ele gruda, e o X do papel passa a ser um lugar do mapa. Dois círculos dizem de onde a onde vale procurar.
 */
public final class PapelNoMapa {
	/** Quanto o papel pode estar torto na tela, em pontos. */
	private static final int TREME = 5;
	/** Menos do que isto do chão embaixo do papel já visto = não há com o que comparar. */
	private static final double POUCO = 0.35;
	private static final int CIRCULO = 0xD0C8402C;

	private final Rascunho papel;
	/** O bloco do canto do noroeste, enquanto está solto. */
	private double x, z;
	private boolean segurando;
	/** Quadros desde que foi solto num lugar errado, ou -1; e desde que grudou. */
	private long soltou = -1, grudou;

	private PapelNoMapa(Rascunho papel, double meioX, double meioZ) {
		this.papel = papel;
		noMeio(meioX, meioZ);
	}

	/** O papel desta pessoa, se ele está inteiro e o mapa aberto é o do mundo dele. Null = não há o que pôr por cima. */
	public static @Nullable PapelNoMapa de(@Nullable LocalPlayer eu, double meioX, double meioZ) {
		final Rascunho r = eu == null || eu.level().dimension() != Level.OVERWORLD ? null : Rasgado.rascunho(eu);
		if (r == null || !Rasgado.mesa(eu).fechada())
			return null;
		Papel.aprontar(r);
		return new PapelNoMapa(r, meioX, meioZ);
	}

	/** Este mapa ainda é o da pessoa? Depois de cavar, não é mais. */
	public boolean vale() {
		final LocalPlayer eu = Minecraft.getInstance().player;
		return eu != null && Rasgado.rascunho(eu) instanceof Rascunho r && r.semente() == papel.semente() && r.xis().equals(papel.xis());
	}

	private static Mesa mesa() {
		return Rasgado.mesa(Minecraft.getInstance().player);
	}

	public boolean encaixou() {
		return mesa().encaixe().isPresent();
	}

	private double cantoX() {
		return mesa().encaixe().map(b -> (double) b.getX()).orElse(x);
	}

	private double cantoZ() {
		return mesa().encaixe().map(b -> (double) b.getZ()).orElse(z);
	}

	public void noMeio(double meioX, double meioZ) {
		x = meioX - Rascunho.LADO / 2.0;
		z = meioZ - Rascunho.LADO / 2.0;
	}

	/** Este bloco está embaixo do papel solto? */
	public boolean embaixo(double blocoX, double blocoZ) {
		final int b = Cartografo.BEIRA;
		return !encaixou() && blocoX >= x - b && blocoX < x + Rascunho.LADO + b && blocoZ >= z - b && blocoZ < z + Rascunho.LADO + b;
	}

	public void pegar() {
		segurando = true;
		soltou = -1;
	}

	public boolean segurando() {
		return segurando;
	}

	public void arrastar(double blocosX, double blocosZ) {
		x += blocosX;
		z += blocosZ;
	}

	/** Larga o papel aqui: o servidor diz se casou. */
	public void soltar(double vezes, int escala) {
		segurando = false;
		if (encaixou())
			return;
		soltou = System.currentTimeMillis();
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 0.9f, 0.7f));
		ClientPlayNetworking.send(new Rasgado.Soltar((int) Math.round(x), (int) Math.round(z), Math.clamp((long) Math.ceil(TREME * escala / vezes), RasgadoRegras.N.folga(), Rasgado.FOLGA_MAIOR)));
	}

	/** O que dizer no alto do mapa. @param teclado as setas é que escorregam o papel */
	public Component fala(boolean teclado) {
		if (encaixou())
			return Textos.t("rasgado.mapa.encaixou");
		if (soltou > 0 && System.currentTimeMillis() - soltou > 350)
			return Textos.t(Mapa.visto(Mth.floor(x), Mth.floor(z), Rascunho.LADO) < POUCO ? "rasgado.mapa.em_branco" : "rasgado.mapa.nao_casou");
		return Textos.t(teclado ? "rasgado.mapa.teclado" : "rasgado.mapa.escorregue");
	}

	/** Com o zero no meio do mapa e 1 = um pixel da tela. */
	public void desenhar(GuiGraphics g, Vista vista, int escala) {
		final double vezes = vista.zoom().vezes();
		final boolean preso = encaixou();
		if (preso && grudou == 0)
			grudou = System.currentTimeMillis();
		if (!preso) {
			final BlockPos de = papel.origem();
			circulo(g, vista, de, RasgadoRegras.N.de(), escala);
			circulo(g, vista, de, RasgadoRegras.N.ate(), escala);
		}
		final int alfa = preso ? 236 : segurando ? 168 : 206;
		final float px = (float) ((cantoX() - Cartografo.BEIRA) * vezes - vista.x()), pz = (float) ((cantoZ() - Cartografo.BEIRA) * vezes - vista.z());
		final int lado = (int) Math.round(Cartografo.FOLHA * vezes);
		if (!preso)
			g.fill((int) px + 2 * escala, (int) pz + 3 * escala, (int) px + lado + 2 * escala, (int) pz + lado + 3 * escala, 0x50000000);
		Papel.folha(g, px, pz, (float) vezes, alfa << 24 | 0xFFFFFF);
		final float luz = preso ? 1 - (System.currentTimeMillis() - grudou) / 900f : 0;
		if (luz > 0)
			g.fill((int) px, (int) pz, (int) px + lado, (int) pz + lado, Mth.floor(luz * 190) << 24 | 0xFFF6D8);
	}

	/** Um círculo pontilhado em volta de onde o primeiro pedaço foi aberto. */
	private static void circulo(GuiGraphics g, Vista vista, BlockPos meio, int raio, int escala) {
		final double vezes = vista.zoom().vezes();
		final int pontos = Math.clamp((long) (raio * vezes / escala / 1.6), 40, 360), l = escala;
		for (int i = 0; i < pontos; i++) {
			final float volta = Mth.TWO_PI * i / pontos;
			final var p = vista.ponto(meio.getX() + 0.5 + raio * Mth.sin(volta), meio.getZ() + 0.5 + raio * Mth.cos(volta));
			g.fill(p.x() - l, p.y() - l, p.x() + l, p.y() + l, CIRCULO);
		}
	}

	/** Só para o teste automático: o canto do papel. */
	public double[] testeCanto() {
		return new double[] { cantoX(), cantoZ() };
	}
}
