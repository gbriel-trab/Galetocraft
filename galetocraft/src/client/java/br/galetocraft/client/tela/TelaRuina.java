package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.chefe.Ruinas;
import br.galetocraft.chefe.RuinasRegras;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.itens.Numeros;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * A porta de uma ruína: o lugar pintado, com quem pode atender dos dois lados (ou o dono no meio, na última), as cinco lutas em medalhas com a cara
 * de quem vem em cada uma, o que já se comeu, quem do Bando vai com o Vigor que sobrou, e o que se ganha. Escolhido um morador, a porta mostra os
 * dois da luta seguinte; clicar numa medalha volta à luta dela. Depois do "Ô de casa!" eles vêm um atrás do outro.
 */
public class TelaRuina extends TelaBase {
	private static final int LARGURA = 330, ALTURA = 216, MARGEM = 14, QUADRO_L = 302, QUADRO_A = 92, MORA_L = 96, MEDALHA = 18, VAGA = 34, PREMIO = 36, BOTAO_A = 20, BOTAO_L = 118;
	/** Longe disso a conversa acaba: um pouco mais do que o servidor aceita, para a tela não se fechar na cara de quem bateu do limite. */
	private static final double LONGE = Ruinas.ALCANCE + 2;
	private static final int VIGOR = 0xFF7BC74D, VIGOR_POUCO = 0xFFD9482F;

	private final Ruinas.Abrir a;
	private final RuinasRegras.Ruina ruina;
	/** Quem vai lutar, na ordem em que entra; depois da primeira luta não muda. */
	private final List<UUID> vao;
	/** Quem dos dois atende em cada luta, e a luta que a porta mostra agora. */
	private final int[] quais = new int[RuinasRegras.N.lutas()];
	private int vendo;

	public TelaRuina(Ruinas.Abrir a) {
		super(RuinasRegras.N.ruinas().get(a.ruina()).nome());
		this.a = a;
		this.ruina = RuinasRegras.N.ruinas().get(a.ruina());
		this.vao = new ArrayList<>(a.vao());
		this.vendo = a.passo();
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Ruinas.Abrir.TIPO, (pacote, ctx) -> {
			if (ctx.client().screen == null)
				ctx.client().setScreen(new TelaRuina(pacote));
		});
	}

	private static boolean perto(Ruinas.Abrir a, Vec3 quem) {
		return quem.distanceTo(Vec3.atBottomCenterOf(a.terreiro())) <= LONGE;
	}

	@Override
	protected void init() {
		super.init();
		if (vao.isEmpty())
			bando().stream().limit(GerenciadorRinhas.TAMANHO_EQUIPE_RINHA).forEach(g -> vao.add(g.id()));
	}

	@Override
	public void tick() {
		if (minecraft == null || minecraft.player == null || !perto(a, minecraft.player.position()))
			onClose();
	}

	private EquipeTreinador equipe() {
		return minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA : minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
	}

	private List<EquipeTreinador.Guardado> bando() {
		return equipe().equipe();
	}

	/** A visita já começou: quem vai é quem foi. */
	private boolean comecou() {
		return !a.vao().isEmpty();
	}

	private boolean doDono() {
		return RuinasRegras.N.doDono(vendo);
	}

	/** Quem pode atender na luta que a porta mostra, e quem vem em cada uma. */
	private List<String> atendem() {
		return RuinasRegras.N.atendem(ruina, vendo, a.moram());
	}

	private String quemVem(int passo) {
		final List<String> l = RuinasRegras.N.atendem(ruina, passo, a.moram());
		return l.get(Math.min(quais[passo], l.size() - 1));
	}

	/** É este que atende: a porta passa para a luta seguinte. */
	private void atende(int i) {
		quais[vendo] = i;
		vendo++;
	}

	private void alternar(EquipeTreinador.Guardado g) {
		if (!vao.remove(g.id()) && vao.size() < GerenciadorRinhas.TAMANHO_EQUIPE_RINHA)
			vao.add(g.id());
	}

	private void lutar() {
		ClientPlayNetworking.send(new Ruinas.Lutar(a.lugar(), Arrays.stream(quais).boxed().toList(), List.copyOf(vao)));
		onClose();
	}

	private void parar() {
		ClientPlayNetworking.send(new Ruinas.Parar(a.lugar()));
		onClose();
	}

	/** Para o teste automático: quem vai, quem vem em cada luta que falta, e a que a porta mostra. */
	public List<UUID> testeVao() {
		return List.copyOf(vao);
	}

	public List<String> testeVem() {
		return java.util.stream.IntStream.range(a.passo(), quais.length).mapToObj(this::quemVem).toList();
	}

	public int testeVendo() {
		return vendo;
	}

	public int testePasso() {
		return a.passo();
	}

	// ---------------------------------------------------------------- desenho

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = (width - LARGURA) / 2, y = (height - ALTURA) / 2 + 4, x0 = x + MARGEM;
		final List<String> dica = new ArrayList<>();
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		porta(g, x0, y + 14, mx, my, dica);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_VERMELHO);
		passos(g, x0, y + 111, mx, my, dica);
		comidas(g, x0 + QUADRO_L, y + 111, mx, my, dica);

		final int vagas = y + 146;
		final String quem = Textos.s(comecou() ? "ruina.tela.sobrou" : "cadeira.tela.quem");
		g.drawString(font, quem, x0, vagas - 11, Terreiro.TEXTO, true);
		if (!comecou())
			g.drawString(font, Textos.s("cadeira.tela.quantos", vao.size(), GerenciadorRinhas.TAMANHO_EQUIPE_RINHA), x0 + 6 + font.width(quem), vagas - 11, Terreiro.DOURADO, true);
		final List<EquipeTreinador.Guardado> l = comecou() ? vao.stream().map(equipe()::achar).filter(java.util.Objects::nonNull).toList() : bando();
		for (int i = 0; i < l.size(); i++)
			vaga(g, l.get(i), i, x0 + i * (VAGA + 4), vagas, mx, my, dica);
		premio(g, x0 + QUADRO_L, vagas - 1, mx, my, dica);

		final int baixo = y + ALTURA - 10 - BOTAO_A;
		final boolean sobreLutar = botao(g, "lutar", x0, baixo, BOTAO_L, BOTAO_A, Textos.s("ruina.tela.lutar"), !vao.isEmpty(), mx, my, this::lutar);
		if (vao.isEmpty() && toque.ler("lutar", x0, baixo, BOTAO_L, BOTAO_A, mx, my))
			dica.add(Textos.s("cadeira.tela.escolha"));
		else if (sobreLutar && a.pagos() >= quais.length)
			dica.add(Textos.s("ruina.tela.sem_xp"));
		final int meio = comecou() ? 92 : 0;
		if (comecou() && botao(g, "parar", x0 + BOTAO_L + 4, baixo, meio, BOTAO_A, Textos.s("ruina.tela.parar"), true, mx, my, this::parar))
			dica.add(Textos.s("ruina.tela.parar.dica"));
		final int resto = x0 + BOTAO_L + 4 + (comecou() ? meio + 4 : 0);
		if (botao(g, "agora_nao", resto, baixo, x0 + QUADRO_L - resto, BOTAO_A, Textos.s("galista.tela.agora_nao"), true, mx, my, this::onClose) && comecou())
			dica.add(Textos.s("ruina.tela.agora_nao.dica"));
		toque.contorno(g);
		if (!dica.isEmpty()) {
			final List<FormattedCharSequence> linhas = new ArrayList<>();
			dica.forEach(d -> linhas.addAll(font.split(Component.literal(d), 190)));
			Terreiro.dica(g, font, linhas, mx, my);
		}
	}

	/** O lugar pintado, com quem mora ali na frente. */
	private void porta(GuiGraphics g, int x, int y, int mx, int my, List<String> dica) {
		g.fill(x - 2, y - 2, x + QUADRO_L + 2, y + QUADRO_A + 2, 0xFF1D0F08);
		g.blit(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("textures/gui/ruina/" + ruina.id() + ".png"), x, y, 0, 0, QUADRO_L, QUADRO_A, QUADRO_L, QUADRO_A, -1);
		if (doDono())
			mora(g, atendem().getFirst(), 0, x + (QUADRO_L - MORA_L) / 2, y, mx, my, dica);
		else
			for (int i = 0; i < atendem().size(); i++)
				mora(g, atendem().get(i), i, i == 0 ? x + 4 : x + QUADRO_L - MORA_L - 4, y, mx, my, dica);
		g.renderOutline(x - 1, y - 1, QUADRO_L + 2, QUADRO_A + 2, COR_BORDA_FRACA);
	}

	private void mora(GuiGraphics g, String id, int i, int x, int y, int mx, int my, List<String> dica) {
		final Especie e = DadosGaletocraft.get().especie(id);
		final boolean sobre = doDono() ? toque.ler("mora" + i, x, y, MORA_L, QUADRO_A, mx, my) : toque.por("mora" + i, x, y, MORA_L, QUADRO_A, mx, my, () -> atende(i)), escolhido = doDono() || quais[vendo] == i;
		if (!doDono() && (escolhido || sobre)) {
			g.fill(x, y, x + MORA_L, y + QUADRO_A, escolhido ? 0x38FFE08A : 0x20FFE08A);
			g.renderOutline(x, y, MORA_L, QUADRO_A, escolhido ? Terreiro.DOURADO : 0x80FFE08A);
		}
		modelo(g, id, x, y + 2, x + MORA_L, y + QUADRO_A - 14, mx, my, doDono() ? 0.96f : 0.86f);
		// a plaquinha com o nome, o elemento e o nível, que muda com quem vai
		final String nome = e.nome() + " " + RuinasRegras.N.nivel(ruina, vendo, RuinasRegras.media(niveis()));
		final int largo = font.width(nome) + 11 * e.elementos().size() + 6, px = x + (MORA_L - largo) / 2, py = y + QUADRO_A - 14;
		g.fill(px, py, px + largo, py + 12, 0xC8140A04);
		int ex = px + 3;
		for (Elemento el : e.elementos()) {
			icone(g, el, ex, py + 1);
			ex += 11;
		}
		g.drawString(font, nome, ex + 1, py + 2, escolhido ? 0xFFFFF0D8 : 0xFFC9B9A6, true);
		if (sobre) {
			dica.add(e.nome());
			dica.add(String.join(" · ", e.elementos().stream().map(el -> el.nome(Textos.Lingua.daTela())).toList()));
			dica.add(doDono() ? Textos.s("ruina.tela.dono", (int) Math.round(ruina.vigor())) : Textos.s("ruina.tela.atende"));
		}
	}

	private static void icone(GuiGraphics g, Elemento e, int x, int y) {
		final String s = LivroAntigo.spriteElemento(e);
		if (s != null)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(s), x, y, 10, 10);
	}

	private List<Integer> niveis() {
		return vao.stream().map(equipe()::achar).filter(java.util.Objects::nonNull).map(gd -> gd.individuo().nivel()).toList();
	}

	/** As cinco lutas, na ordem em que vêm: as vencidas com um visto, as outras com a cara de quem atende, e a que a porta mostra acesa. */
	private void passos(GuiGraphics g, int x, int y, int mx, int my, List<String> dica) {
		final int n = quais.length;
		for (int i = 0; i < n; i++) {
			final int px = x + i * (MEDALHA + 4), passo = i;
			final boolean feita = i < a.passo();
			if (i > 0)
				g.fill(px - 4, y + MEDALHA / 2 - 1, px, y + MEDALHA / 2 + 1, i <= a.passo() ? Terreiro.DOURADO : 0xFF3A2416);
			Terreiro.placa(g, px, y, MEDALHA, MEDALHA, i == vendo, true);
			final boolean sobre = feita ? toque.ler("passo" + i, px, y, MEDALHA, MEDALHA, mx, my) : toque.por("passo" + i, px, y, MEDALHA, MEDALHA, mx, my, () -> vendo = passo);
			if (feita)
				g.drawCenteredString(font, "✔", px + MEDALHA / 2, y + 5, 0xFF9CE07A);
			else
				figura(g, quemVem(i), px + 1, y + 1, MEDALHA - 2, i == vendo || sobre ? 0xFFFFFFFF : 0xFFB8A898);
			if (!sobre)
				continue;
			dica.add(feita ? Textos.s("ruina.tela.passo.venceu") : Textos.s("ruina.tela.passo", i + 1, n, DadosGaletocraft.get().especie(quemVem(i)).nome()));
			if (!feita && i < a.pagos())
				dica.add(Textos.s("ruina.tela.passo.sem_xp"));
			dica.add(Textos.s("ruina.tela.passos"));
		}
		g.drawString(font, doDono() ? Textos.s("ruina.tela.vez_do_dono") : Textos.s("ruina.tela.quem_atende", vendo + 1), x + n * (MEDALHA + 4) + 6, y + 5, Terreiro.DOURADO, true);
	}

	/** O que já se comeu nesta visita: a conta vale para as cinco lutas juntas. */
	private void comidas(GuiGraphics g, int ate, int y, int mx, int my, List<String> dica) {
		final int n = Numeros.COMIDAS, x = ate - n * (MEDALHA + 4) + 4;
		for (int i = 0; i < n; i++) {
			final int px = x + i * (MEDALHA + 4);
			g.fill(px, y, px + MEDALHA, y + MEDALHA, 0x66140A04);
			g.renderOutline(px, y, MEDALHA, MEDALHA, COR_BORDA_FRACA);
			final ItemDeRinha c = i < a.comeu().size() ? ItemDeRinha.de(a.comeu().get(i)) : null;
			if (c != null)
				g.renderItem(new ItemStack(c.item()), px + 1, y + 1);
			else
				g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("ruina/tigela"), px + 1, y + 1, 16, 16);
		}
		if (toque.ler("comidas", x, y, ate - x, MEDALHA, mx, my))
			dica.add(Textos.s("ruina.tela.comidas", n, n - Math.min(n, a.comeu().size())));
	}

	/** O enfeite e o desenho da primeira vitória; depois dela, o prato do dia. */
	private void premio(GuiGraphics g, int ate, int y, int mx, int my, List<String> dica) {
		final int x = ate - 2 * PREMIO - 4;
		for (int i = 0; i < 2; i++) {
			final int px = x + i * (PREMIO + 4);
			g.fill(px, y, px + PREMIO, y + PREMIO, 0xFF8A6A48);
			g.renderOutline(px, y, PREMIO, PREMIO, a.venceu() ? COR_BORDA_FRACA : Terreiro.DOURADO);
			if (i == 1)
				g.blit(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("textures/item/estandarte/" + ruina.trofeu() + ".png"), px + 2, y + 2, 0, 0, 32, 32, 32, 32, 32, 32, -1);
			else {
				g.pose().pushMatrix();
				g.pose().translate(px + 2, y + 2);
				g.pose().scale(2, 2);
				g.renderItem(enfeite(), 0, 0);
				g.pose().popMatrix();
			}
			if (a.venceu())
				g.drawString(font, "✔", px + PREMIO - 8, y + 1, 0xFF9CE07A, true);
		}
		if (toque.ler("premio", x, y, 2 * PREMIO + 4, PREMIO, mx, my))
			dica.add(a.venceu() ? Textos.s("ruina.tela.premio.de_novo") : Textos.s("ruina.tela.premio", enfeite().getHoverName().getString()));
	}

	private ItemStack enfeite() {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(ruina.premio())));
	}

	private void vaga(GuiGraphics g, EquipeTreinador.Guardado gd, int i, int x, int y, int mx, int my, List<String> dica) {
		final int ordem = vao.indexOf(gd.id()), inteiro = gd.individuo().atributo(DadosGaletocraft.get().especie(gd.especie()), Atributo.HP);
		final int lugar = a.vao().indexOf(gd.id()), vigor = lugar < 0 ? inteiro : Math.min(inteiro, a.vigor().get(lugar));
		final boolean cheio = ordem < 0 && vao.size() >= GerenciadorRinhas.TAMANHO_EQUIPE_RINHA, fixo = cheio || comecou();
		final boolean sobre = fixo ? toque.ler("galeto" + i, x, y, VAGA, VAGA, mx, my) : toque.por("galeto" + i, x, y, VAGA, VAGA, mx, my, () -> alternar(gd));
		g.fill(x, y, x + VAGA, y + VAGA, vigor <= 0 ? 0x66140A04 : ordem >= 0 ? 0x90704A1C : sobre ? 0x80563721 : 0x66140A04);
		figura(g, gd.especie(), x + 4, y + 2, VAGA - 8, vigor <= 0 ? 0xFF5E5048 : ordem >= 0 || sobre ? 0xFFFFFFFF : 0xFFB8A898);
		g.renderOutline(x, y, VAGA, VAGA, ordem >= 0 && vigor > 0 ? Terreiro.DOURADO : COR_BORDA_FRACA);
		barra(g, x + 3, y + VAGA - 6, VAGA - 6, 3, (double) vigor / inteiro, vigor * 4 <= inteiro ? VIGOR_POUCO : VIGOR);
		if (!sobre)
			return;
		dica.add(Textos.s("cadeira.tela.galeto", Apelidos.nome(Textos.Lingua.daTela(), gd), gd.individuo().sexo().simbolo, gd.individuo().nivel()));
		dica.add(Textos.s("ruina.tela.vigor", Math.max(0, vigor), inteiro));
		if (cheio && !comecou())
			dica.add(Textos.s("cadeira.barra.cheio", vao.size()));
	}
}
