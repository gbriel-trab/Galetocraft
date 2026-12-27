package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.comercio.Vitrine;
import br.galetocraft.client.vila.PovoRenderer;
import br.galetocraft.comercio.Comercio;
import br.galetocraft.comercio.Comercio.Acao;
import br.galetocraft.comercio.DadosComercio;
import br.galetocraft.comercio.DadosComercio.Banca;
import br.galetocraft.comercio.DadosComercio.Lote;
import br.galetocraft.comercio.DadosComercio.Mercadoria;
import br.galetocraft.comercio.Loja;
import br.galetocraft.comercio.Loja.Fato;
import br.galetocraft.comercio.Loja.Momento;
import br.galetocraft.comercio.Loja.Motivo;
import br.galetocraft.comercio.Loja.Servico;
import br.galetocraft.comercio.Loja.Vaga;
import br.galetocraft.comercio.Mochila;
import br.galetocraft.comercio.Papo;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoEntity;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jspecify.annotations.Nullable;

/**
 * A loja. À esquerda, quem vende atrás da banca, o cartão de freguês e o Papo; à direita, o que ela diz, a prateleira e o que
 * ela compra. É a mesma tela para todos os ofícios: mudam o cenário, o pano, os enfeites e o instrumento da voz. Quem não tem
 * prateleira mostra o serviço no lugar dela: o jornal do barbeiro e a mesa da Benzedeira.
 */
public final class TelaLoja extends TelaBase {
	private static final int LARGURA = 416, ALTURA = 234, CENA = 128;
	/** A coluna da direita, contada da beira da tábua, e as partes dela. */
	private static final int LADO = 142, LADO_L = 266, BALAO_Y = 17, BALAO_A = 36, ESTANTE_Y = 56, ESTANTE_A = 122, FAIXA_Y = 181, FAIXA_A = 47;
	private static final int VAGA_A = 54;
	/** Ticks até começar a repetir o que se segura, e entre uma vez e outra: dá para ouvir cada compra e parar a tempo. */
	private static final int SEGURAR = 9, RITMO = 5;
	private static final int TINTA = 0xFF3A2420, TINTA_FRACA = 0xFF7A5A48, TINTA_VERMELHA = 0xFF9E2A22, PODE = 0xFFC4E08A;
	/** Com quantos Grãos a galinha vai ficando de papo cheio. */
	private static final int[] PAPO = { 10, 50, 200, 500 };
	/** O vão da janela de noite, dentro da cena (o mesmo VAO de ferramentas/gerar_lojas.py). */
	private static final int[] VAO = { 30, 34, 68, 72 };
	private static final int[] NOTAS = { 0, 2, 4, 7, 9, 12 };

	private static final Identifier ESTANTE = peca("estante"), TABUA = peca("tabua"), ETIQUETA = peca("etiqueta"), CAIXOTE = peca("caixote"), GRAO = peca("grao"),
			MOCHILA = peca("mochila"), HOJE = peca("hoje"), LUA = peca("lua"), TROCAR = peca("trocar"), BALAO = peca("balao"), RABO = peca("rabo"), LOUSA = peca("lousa"),
			RENDA = peca("rendado"), HISTORIA = peca("historia"), PAPEL = GaletocraftMod.id("cartela/papel");

	private static Identifier peca(String nome) {
		return GaletocraftMod.id("loja/" + nome);
	}

	/** O jeito de cada ofício: a cor do pano e a voz (o instrumento e o tom). */
	private record Jeito(int pano, Holder<SoundEvent> voz, float tom) {
		private static Jeito de(Oficio o) {
			return switch (o) {
				case BODEGA -> new Jeito(0xFF2F7250, SoundEvents.NOTE_BLOCK_XYLOPHONE, 0.7f);
				case QUITUTES -> new Jeito(0xFFB0301E, SoundEvents.NOTE_BLOCK_HARP, 0.9f);
				case RACAO -> new Jeito(0xFF2E5E9A, SoundEvents.NOTE_BLOCK_BANJO, 0.7f);
				case FERRARIA -> new Jeito(0xFF6E4028, SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE, 0.6f);
				case RAIZES -> new Jeito(0xFF4A8238, SoundEvents.NOTE_BLOCK_FLUTE, 0.7f);
				case ARMARINHO -> new Jeito(0xFF2A7C7C, SoundEvents.NOTE_BLOCK_BELL, 0.6f);
				case OLARIA -> new Jeito(0xFFA84E2E, SoundEvents.NOTE_BLOCK_COW_BELL, 0.7f);
				case BARBEARIA -> new Jeito(0xFF2E5E9A, SoundEvents.NOTE_BLOCK_PLING, 0.7f);
				case CORDEL -> new Jeito(0xFFB07A14, SoundEvents.NOTE_BLOCK_GUITAR, 0.9f);
				case GARIMPO -> new Jeito(0xFF34503C, SoundEvents.NOTE_BLOCK_CHIME, 0.6f);
				case BOTEQUIM -> new Jeito(0xFFA82E28, SoundEvents.NOTE_BLOCK_GUITAR, 0.7f);
				case MASCATE -> new Jeito(0xFF7E2644, SoundEvents.NOTE_BLOCK_BANJO, 0.9f);
				case REGATAO -> new Jeito(0xFF2A6E98, SoundEvents.NOTE_BLOCK_FLUTE, 0.6f);
				default -> new Jeito(0xFF5A8AB0, SoundEvents.NOTE_BLOCK_HARP, 0.6f);
			};
		}
	}

	/** Uma coisa no ar: um Grão (sem item) ou o que se comprou. {@code nasce}: em que tick sai. */
	private record Voo(ItemStack item, int x0, int y0, int x1, int y1, int nasce, int dura, int alto, boolean noBico) {}

	private Loja loja;
	private Jeito jeito;
	/** Só existe nesta tela: é o corpo de quem aparece no retrato. */
	private PovoEntity pessoa;
	private Identifier folha;
	/** A parede das casas do povo, na terra dele; null = a da folha, com as coisas do ofício ou a estrada de quem viaja. */
	private @Nullable Identifier parede;
	/** O que ela disse por último; {@code falaDesde} = em que tick começou. */
	private Component fala = Component.empty();
	private int tick, falaDesde, acenaAte, trabalhaAte, bicoAte, puloAte, tremeAte, carimbouEm = -100, benzeuEm = -100;
	/** O número do Papo na tela, que corre atrás do de verdade; {@code segura} = espera os Grãos chegarem voando. */
	private int mostrado, segura;
	/** Antes deste tick não se pede de novo: a resposta ainda vem. */
	private int espera;
	/** O que está apertado agora (se repete enquanto a pessoa segura) e o que está aceso pelo mouse ou pelo teclado. */
	private @Nullable String segurado, apontado;
	private Runnable repetir = () -> {};
	private int repeteEm;
	private final List<Voo> voos = new ArrayList<>();
	/** Onde cada coisa foi desenhada, para saber de onde ela sai voando. */
	private final Map<String, int[]> lugares = new HashMap<>();
	private List<Component> dica = List.of();
	private int[] ponta = { 0, 0 };
	/** O que não coube inteiro: numa tela certa, fica vazio. */
	private final Set<String> cortados = new TreeSet<>();
	private int x0, y0;

	private TelaLoja(Loja loja) {
		super(loja.quem().nome());
		atender(loja);
		mostrado = Papo.de(Minecraft.getInstance().player) - loja.momento().graos();
	}

	/** Chegou a loja: abre a tela, ou muda a que já está aberta. Uma resposta atrasada não reabre a tela que se fechou. */
	public static void receber(Loja loja) {
		final Minecraft mc = Minecraft.getInstance();
		if (mc.screen instanceof TelaLoja aberta)
			aberta.chegou(loja);
		else if (loja.momento().fato() == Fato.ABRIU && mc.player != null) {
			final TelaLoja nova = new TelaLoja(loja);
			mc.setScreen(nova);
			nova.chegou(loja);
		}
	}

	private void atender(Loja nova) {
		loja = nova;
		jeito = Jeito.de(oficio());
		folha = GaletocraftMod.id("textures/gui/loja/" + oficio().id() + ".png");
		final Identifier doPovo = GaletocraftMod.id("textures/gui/loja/povos/" + nova.quem().terra() + ".png");
		parede = Oficio.DE_BANCA.contains(oficio()) && Minecraft.getInstance().getResourceManager().getResource(doPovo).isPresent() ? doPovo : null;
		pessoa = new PovoEntity(PovoEntity.TIPO, Minecraft.getInstance().level);
		pessoa.definir(nova.quem().pessoa());
	}

	private void chegou(Loja nova) {
		if (!nova.quem().equals(loja.quem()))
			atender(nova);
		if (nova.dias() > loja.dias() && loja.dias() >= 0)
			carimbouEm = tick;
		loja = nova;
		espera = tick + 2;
		if (!nova.fala().getString().isEmpty()) {
			fala = nova.fala();
			falaDesde = tick;
		}
		if (!nova.momento().fato().negocio())
			segurado = null;
		aconteceu(nova.momento());
	}

	private Oficio oficio() {
		return loja.quem().oficio();
	}

	private Banca banca() {
		return loja.quem().banca();
	}

	// ---------------------------------------------------------------- o que acontece

	private void aconteceu(Momento m) {
		final int[] papo = { x0 + 40, y0 + 200 }, bico = { x0 + 52, y0 + 186 }, barra = { width / 2, height + 10 }, dela = { x0 + 8 + CENA / 2, y0 + 104 };
		final int[] coisa = lugares.getOrDefault(m.id(), dela);
		switch (m.fato()) {
			case ABRIU -> {
				acenaAte = tick + 34;
				tocar(SoundEvents.NOTE_BLOCK_BELL.value(), 1.5f, 0.35f);
			}
			case COMPROU, TROCOU -> {
				voar(naLoja(m.id()), coisa, barra, 40);
				tocar(SoundEvents.ITEM_PICKUP, 0.85f + (float) Math.random() * 0.3f, 0.5f);
			}
			case VENDEU -> voar(naLoja(m.id()), barra, coisa, 30);
			case CONSERTOU -> {
				trabalhaAte = tick + 40;
				tocar(SoundEvents.ANVIL_USE, 1.25f, 0.35f);
			}
			case OUVIU_NOTICIA, CONTOU_HISTORIA -> tocar(SoundEvents.BOOK_PAGE_TURN, 1, 1);
			case BENZEU -> {
				benzeuEm = tick;
				tocar(SoundEvents.AMETHYST_BLOCK_CHIME, 1.1f, 1);
				tocar(SoundEvents.AZALEA_LEAVES_PLACE, 0.9f, 0.8f);
			}
			case TIROU_PUNHADO -> voar(new ItemStack(ModItens.GRAOS), papo, barra, 40);
			case FALTOU_GRAO, FALTOU_LUGAR, FALTOU_COISA, POR_HOJE_CHEGA -> {
				if (m.fato() == Fato.FALTOU_GRAO)
					tremeAte = tick + 10;
				tocar(SoundEvents.NOTE_BLOCK_BASS.value(), 0.9f, 0.5f);
			}
			default -> {
			}
		}
		if (m.graos() == 0)
			return;
		tocar(Comercio.NO_PAPO, 1, 0.8f);
		if (m.graos() > 0)
			espalhar(m.graos(), m.fato() == Fato.VENDEU ? coisa : dela, bico, true);
		else if (m.fato() != Fato.TIROU_PUNHADO)
			espalhar(-m.graos(), papo, m.fato() == Fato.COMPROU ? coisa : dela, false);
	}

	/** O que a loja vende ou compra com este nome, uma unidade só. */
	private ItemStack naLoja(String id) {
		return Stream.concat(loja.prateleira().stream().map(Vaga::oque), loja.compra().stream().map(Mercadoria::oque)).filter(l -> l.id().equals(id)).findFirst()
				.map(l -> pilha(l).copyWithCount(1)).orElse(ItemStack.EMPTY);
	}

	private void voar(ItemStack oque, int[] de, int[] ate, int alto) {
		voos.add(new Voo(oque, de[0], de[1], ate[0], ate[1], tick, 13, alto, false));
	}

	/** Um punhado de Grãos pelo ar. O número do Papo espera os que chegam. */
	private void espalhar(int quantos, int[] de, int[] ate, boolean noBico) {
		final int n = Mth.clamp(quantos / 10 + 2, 3, 12), folga = noBico ? 0 : 5;
		for (int i = 0; i < n; i++)
			voos.add(new Voo(ItemStack.EMPTY, de[0] + pouco(9), de[1] + pouco(6), ate[0] + pouco(folga), ate[1] + pouco(folga), tick + 2 * i + (noBico ? 6 : 0), 12,
					18 + pouco(8), noBico));
		segura = noBico ? tick + 16 : tick;
	}

	private static int pouco(int ate) {
		return (int) Math.round((Math.random() * 2 - 1) * ate);
	}

	private static void tocar(SoundEvent som, float tom, float volume) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(som, tom, volume));
	}

	@Override
	public void tick() {
		if (minecraft.player == null || !minecraft.player.blockPosition().closerThan(loja.quem().onde(), Comercio.ALCANCE + 1)) {
			onClose();
			return;
		}
		tick++;
		pessoa.tickCount++;
		if (segurado != null && tick >= repeteEm && tick >= espera) {
			repeteEm = tick + RITMO;
			repetir.run();
		}
		final int falta = Papo.de(minecraft.player) - mostrado;
		if (tick >= segura && falta != 0)
			mostrado += Integer.signum(falta) * Math.ceilDiv(Math.abs(falta), 5);
		for (Voo v : voos)
			if (v.noBico && tick == v.nasce + v.dura)
				bicoAte = puloAte = tick + 4;
		voos.removeIf(v -> tick > v.nasce + v.dura);
		if (tick == carimbouEm + 6)
			tocar(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 0.8f, 0.8f);
		// a voz: umas notas no começo da fala, e mais nada
		final int f = tick - falaDesde, letras = fala.getString().length();
		if (falando() && f % 3 == 1 && f < Math.min(20, 6 + letras / 6)) {
			final int nota = NOTAS[fala.getString().charAt(Math.min(letras - 1, f)) % NOTAS.length];
			tocar(jeito.voz.value(), jeito.tom * (float) Math.pow(2, nota / 12.0), 0.22f);
		}
	}

	/** Quantas letras da fala já saíram. */
	private int letras(float parcial) {
		return (int) ((tick - falaDesde + parcial) * 3);
	}

	private boolean falando() {
		return letras(0) < fala.getString().length();
	}

	// ---------------------------------------------------------------- os pedidos

	private void pedir(Acao acao, String id, int vaga, int preco) {
		if (tick < espera)
			return;
		espera = tick + 10;
		ClientPlayNetworking.send(new Comercio.Pedir(acao, id, vaga, preco));
	}

	/** Pede agora e, se continuar apertado, pede de novo. */
	private void segurar(String nome, Runnable oque) {
		if (nome.equals(segurado))
			return;
		segurado = nome;
		repetir = oque;
		repeteEm = tick + SEGURAR;
		oque.run();
	}

	private void comprar(String id) {
		loja.prateleira().stream().filter(v -> v.oque().id().equals(id)).findFirst().ifPresent(v -> pedir(Acao.COMPRAR, id, 0, v.preco()));
	}

	/** Clicar nela: termina a frase ou puxa outra conversa. */
	private void conversar() {
		if (falando())
			falaDesde = tick - fala.getString().length();
		else
			pedir(Acao.CONVERSAR, "", 0, 0);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent evento) {
		segurado = null;
		return super.mouseReleased(evento);
	}

	@Override
	public boolean keyReleased(KeyEvent evento) {
		if (evento.isConfirmation() || evento.isSelection())
			segurado = null;
		return super.keyReleased(evento);
	}

	@Override
	public void removed() {
		super.removed();
		if (ClientPlayNetworking.canSend(Comercio.Pedir.TIPO))
			ClientPlayNetworking.send(new Comercio.Pedir(Acao.FECHAR, "", 0, 0));
	}

	// ---------------------------------------------------------------- o desenho

	@Override
	protected void init() {
		x0 = (width - LARGURA) / 2;
		y0 = (height - ALTURA) / 2;
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float parcial) {
		super.render(g, mx, my, parcial);
		dica = List.of();
		apontado = null;
		ponta = new int[] { mx, my };
		toque.comecar();
		Terreiro.tabua(g, x0, y0, LARGURA, ALTURA, false);
		for (int canto : new int[] { x0 + 7, x0 + LARGURA - 7 - CENA }) // o varal de coisas do ofício, dos dois lados do nome
			pedaco(g, canto, y0 + 3, 0, CENA + 32, CENA, 16);
		cena(g, x0 + 8, y0 + BALAO_Y, mx, my, parcial);
		cartao(g, x0 + 8, y0 + 149, mx, my, parcial);
		final int x = x0 + LADO;
		dizer(g, x, y0 + BALAO_Y, parcial);
		if (!loja.prateleira().isEmpty()) {
			prateleira(g, x, y0 + ESTANTE_Y, mx, my);
			faixa(g, x, y0 + FAIXA_Y, mx, my);
		} else if (loja.servicos().stream().anyMatch(s -> s.id().equals("bencao")))
			bencao(g, x, y0 + ESTANTE_Y, mx, my, parcial);
		else
			jornal(g, x, y0 + ESTANTE_Y, mx, my);
		papo(g, x0 + 8, y0 + 167, mx, my);
		Terreiro.faixaTitulo(g, font, x0 + LARGURA / 2, y0 - 3, fatos(loja.quem().nome().getString(), nomeDoOficio()), jeito.pano);
		if (segurado != null && !segurado.equals(apontado))
			segurado = null; // saiu de cima
		g.nextStratum();
		noAr(g, parcial);
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica.stream().flatMap(c -> c.getString().isEmpty() ? Stream.of(FormattedCharSequence.EMPTY) : font.split(c, 190).stream()).toList(), ponta[0], ponta[1]);
	}

	private String nomeDoOficio() {
		final String terra = loja.quem().terra();
		return oficio() == Oficio.BENZEDEIRA && loja.quem().corpo() == 1 && !Textos.tem("oficio.benzedeira." + terra) ? Textos.s("oficio.benzedor") : oficio().nome(terra).getString();
	}

	/** Mais uma coisa de tocar. Devolve se ela está acesa (mouse ou teclado). */
	private boolean por(String nome, int x, int y, int w, int h, int mx, int my, Runnable acao) {
		final boolean acesa = toque.por(nome, x, y, w, h, mx, my, acao);
		if (acesa) {
			apontado = nome;
			if (mx < x || mx >= x + w || my < y || my >= y + h) // escolhida pelo teclado: a dica vai para junto dela
				ponta = new int[] { x + w / 2, y + h / 2 };
		}
		return acesa;
	}

	private static void sprite(GuiGraphics g, Identifier qual, int x, int y, int w, int h) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, qual, x, y, w, h);
	}

	/** Um pedaço da folha de desenhos do ofício. */
	private void pedaco(GuiGraphics g, int x, int y, int u, int v, int w, int h) {
		g.blit(RenderPipelines.GUI_TEXTURED, folha, x, y, u, v, w, h, 256, 256);
	}

	private static void fundo(GuiGraphics g, int x, int y, int w, int h) {
		g.fill(x, y, x + w, y + h, 0x70140A04);
		g.renderOutline(x, y, w, h, COR_BORDA_FRACA);
	}

	private void meio(GuiGraphics g, FormattedCharSequence s, int cx, int y, int cor, boolean sombra) {
		g.drawString(font, s, cx - font.width(s) / 2, y, cor, sombra);
	}

	/** Um texto quebrado em linhas e centrado; o que passar de {@code maximo} linhas fica de fora. Devolve onde a próxima linha começaria. */
	private int linhas(GuiGraphics g, FormattedText s, int cx, int y, int largura, int maximo, int cor, boolean sombra) {
		final List<FormattedCharSequence> todas = quebrar(s, largura);
		if (todas.size() > maximo)
			cortados.add(s.getString());
		for (FormattedCharSequence l : todas.stream().limit(maximo).toList()) {
			meio(g, l, cx, y, cor, sombra);
			y += 9;
		}
		return y;
	}

	/** Palavra composta larga demais quebra depois do hífen, nunca no meio de uma sílaba. */
	private List<FormattedCharSequence> quebrar(FormattedText s, int largura) {
		final String texto = s.getString();
		return font.split(texto.indexOf('-') < 0 ? s : FormattedText.of(Stream.of(texto.split(" ")).map(p -> {
			int corte = p.lastIndexOf('-');
			while (corte > 0 && font.width(p.substring(0, corte + 1)) > largura)
				corte = p.lastIndexOf('-', corte - 1);
			return corte > 0 && font.width(p) > largura ? p.substring(0, corte + 1) + '\n' + p.substring(corte + 1) : p;
		}).collect(Collectors.joining(" "))), largura);
	}

	private static Component cor(MutableComponent c, int cor) {
		return c.withColor(cor);
	}

	/** O item de um lote. O de uma etiqueta vai trocando: serve qualquer um deles. */
	private ItemStack pilha(Lote lote) {
		if (!lote.id().startsWith("#"))
			return lote.pilha(minecraft.level.registryAccess());
		final List<ItemStack> quais = new ArrayList<>();
		BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, etiqueta(lote))).forEach(i -> quais.add(new ItemStack(i, lote.quantos())));
		return quais.isEmpty() ? ItemStack.EMPTY : quais.get(tick / 20 % quais.size());
	}

	private static Identifier etiqueta(Lote lote) {
		return Identifier.parse(lote.id().substring(1));
	}

	/** O nome que vai na prateleira: o do item, ou um mais curto quando o dele não cabe. */
	private Component nome(Lote lote) {
		final String apelido = "comercio.etiqueta." + lote.id().substring(lote.id().indexOf(':') + 1);
		return I18n.exists("galetocraft." + apelido) ? Textos.t(apelido) : pilha(lote).getHoverName();
	}

	private void item(GuiGraphics g, ItemStack oque, int x, int y, float escala) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(escala);
		g.renderItem(oque, 0, 0);
		g.pose().popMatrix();
		if (oque.getCount() > 1) {
			final String n = String.valueOf(oque.getCount());
			g.drawString(font, n, x + (int) (16 * escala) + 1 - font.width(n), y + (int) (16 * escala) - 7, BRANCO, true);
		}
	}

	/** O quadro já pintado, de pé na tábua: a gente escolhe pelo retrato. */
	private void quadro(GuiGraphics g, PaintingVariant v, int x, int base) {
		final int h = 24 * v.height() / v.width();
		g.fill(x - 1, base - h - 2, x + 25, base, 0xFFD8A048);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, minecraft.getAtlasManager().getAtlasOrThrow(AtlasIds.PAINTINGS).getSprite(v.assetId()), x, base - h - 1, 24, h);
	}

	/** O grão e o número, a partir da esquerda. */
	private void graos(GuiGraphics g, int x, int y, String quantos, int cor, boolean sombra) {
		sprite(g, GRAO, x, y, 7, 8);
		g.drawString(font, quantos, x + 9, y, cor, sombra);
	}

	private void precoNaEtiqueta(GuiGraphics g, int x, int y, String quantos) {
		sprite(g, ETIQUETA, x, y, font.width(quantos) + 15, 13);
		graos(g, x + 3, y + 3, quantos, TINTA, false);
	}

	// ---------------------------------------------------------------- à esquerda: ela, o cartão e o Papo

	private void cena(GuiGraphics g, int x, int y, int mx, int my, float parcial) {
		final boolean janela = !loja.aberta(), noite = janela || banca().semHora() && minecraft.level.isDarkOutside();
		g.fill(x - 2, y - 2, x + CENA + 2, y + CENA + 2, 0xFF22120A);
		g.renderOutline(x - 2, y - 2, CENA + 4, CENA + 4, COR_BORDA_FRACA);
		if (parede == null)
			pedaco(g, x, y, noite ? CENA : 0, 0, CENA, CENA);
		else
			g.blit(RenderPipelines.GUI_TEXTURED, parede, x, y, noite ? CENA : 0, 0, CENA, CENA, 2 * CENA, CENA);
		if (minecraft.getEntityRenderDispatcher().getRenderer(pessoa).createRenderState(pessoa, parcial) instanceof PovoRenderer.Estado e) {
			final float lado = (float) Math.atan((x + CENA / 2f - mx) / 90f), altura = (float) Math.atan((y + 44 - my) / 90f);
			e.paraRetrato();
			e.lightCoords = 15728880;
			e.shadowPieces.clear();
			e.outlineColor = 0;
			e.nameTag = null;
			e.bodyRot = 180 + lado * 6;
			e.yRot = lado * 14;
			e.xRot = -altura * 10 - Vitrine.DE_CIMA;
			e.acenando = tick < acenaAte;
			e.trabalhando = tick < trabalhaAte;
			e.conversando = falando();
			e.touca = janela;
			if (janela)
				g.guiRenderState.submitPicturesInPictureState(new Vitrine(e, null, 1.02f, x + VAO[0], y + VAO[1], x + VAO[0] + VAO[2], y + VAO[1] + VAO[3], 52));
			else {
				// o topo do chapéu fica logo abaixo do toldo; o tabuleiro e a mala de quem carrega coisa na cabeça passam por trás dele
				final float base = 0.34f;
				g.guiRenderState.submitPicturesInPictureState(new Vitrine(e, oficio(), base, x, y, x + CENA, y + CENA, Math.min(70, 102 / (Math.min(e.alto, 2.35f) - base))));
			}
		}
		if (!janela)
			pedaco(g, x, y, 0, CENA, CENA, 32);
		if (por("conversar", x, y, CENA, CENA, mx, my, this::conversar))
			dica = List.of(loja.quem().nome().copy().append(" · " + nomeDoOficio()), cor(horario(), CINZA), cor(Textos.t("comercio.tela.conversar"), CINZA));
	}

	private MutableComponent horario() {
		final Banca b = banca();
		return b.semHora() ? Textos.t("comercio.tela.de_passagem")
				: loja.aberta() ? Textos.t("comercio.tela.aberta_ate", Textos.t("comercio.hora." + b.fecha())) : Textos.t("comercio.tela.abre_as", Textos.t("comercio.hora." + b.abre()));
	}

	/** O cartão de freguês: um carimbo por dia de negócio. Onde não há desconto, a hora em que fecha. */
	private void cartao(GuiGraphics g, int x, int y, int mx, int my, float parcial) {
		sprite(g, ETIQUETA, x - 1, y, CENA + 2, 16);
		if (loja.dias() < 0) {
			meio(g, horario().getVisualOrderText(), x + CENA / 2, y + 4, TINTA_FRACA, false);
			return;
		}
		final DadosComercio d = DadosComercio.get();
		for (int i = 0; i < 10; i++) {
			final boolean ouro = d.doFregues(i + 1) > d.doFregues(i);
			final int cx = x + 2 + i * 12 + (i + 1) / 2;
			sprite(g, peca(ouro ? "carimbo_ouro_falta" : "carimbo_falta"), cx, y + 1, 12, 13);
			if (i >= loja.dias())
				continue;
			// o carimbo novo desce no papel
			final float desce = i == loja.dias() - 1 ? Math.max(0, 1 - (tick - carimbouEm + parcial) / 6f) : 0, escala = 1 + desce * 2;
			g.pose().pushMatrix();
			g.pose().translate(cx + 6, y + 7.5f);
			g.pose().scale(escala);
			g.pose().translate(-6, -6.5f);
			sprite(g, peca(ouro ? "carimbo_ouro" : "carimbo"), 0, 0, 12, 13);
			g.pose().popMatrix();
		}
		if (mx >= x && mx < x + CENA && my >= y && my < y + 16) {
			final var niveis = List.copyOf(d.fregues().entrySet());
			dica = List.of(Textos.t("comercio.tela.cartao"), cor(Textos.t("comercio.tela.cartao.dica", niveis.getFirst().getKey(), niveis.getFirst().getValue(),
					niveis.getLast().getKey(), niveis.getLast().getValue()), CINZA));
		}
	}

	private void papo(GuiGraphics g, int x, int y, int mx, int my) {
		fundo(g, x, y, CENA, 61);
		final int tem = Papo.de(minecraft.player), cheio = (int) IntStream.of(PAPO).filter(n -> mostrado >= n).count();
		final int treme = tick < tremeAte ? tick % 2 * 2 - 1 : 0, pulo = tick < puloAte ? 2 : 0;
		g.fill(x + 12, y + 55, x + 40, y + 57, 0x60000000);
		sprite(g, peca((tick < bicoAte || tick < tremeAte ? "papo_abre_" : "papo_") + cheio), x + 3 + treme, y + 10 - pulo, 48, 48);
		g.drawString(font, Textos.t("comercio.tela.papo"), x + 54, y + 5, OURO, true);
		sprite(g, GRAO, x + 58 + font.width(Textos.t("comercio.tela.papo")), y + 5, 7, 8);
		final String n = String.valueOf(mostrado);
		final int escala = font.width(n) * 2 <= 72 ? 2 : 1;
		g.pose().pushMatrix();
		g.pose().translate(x + 54, y + 16);
		g.pose().scale(escala);
		g.drawString(font, n, 0, 0, BRANCO, true);
		g.pose().popMatrix();
		final int bx = x + 52, by = y + 35, bw = 72, bh = 23, vale = DadosComercio.get().punhado();
		final boolean acesa = por("punhado", bx, by, bw, bh, mx, my, () -> pedir(Acao.PUNHADO, "", 0, 0));
		Terreiro.placa(g, bx, by, bw, bh, acesa, tem >= vale);
		linhas(g, Textos.t("comercio.tela.punhado"), bx + bw / 2, by + 3, bw - 6, 2, tem < vale ? Terreiro.APAGADO : acesa ? Terreiro.TEXTO_SOBRE : Terreiro.TEXTO, true);
		if (acesa)
			dica = List.of(Textos.t("comercio.tela.punhado"), cor(Textos.t("comercio.tela.punhado.dica", vale), CINZA));
		else if (mx >= x && mx < x + CENA && my >= y && my < y + 61)
			dica = List.of(Textos.conta("comercio.tela.graos", tem), cor(Textos.t("comercio.tela.papo.dica"), CINZA));
	}

	// ---------------------------------------------------------------- à direita: o balão, a prateleira e a faixa de baixo

	private void dizer(GuiGraphics g, int x, int y, float parcial) {
		sprite(g, BALAO, x, y, LADO_L, BALAO_A);
		sprite(g, RABO, x - 8, y + 10, 9, 11);
		final List<FormattedCharSequence> linhas = font.split(fala, LADO_L - 14);
		final int passo = linhas.size() > 3 ? 8 : 10;
		final int[] saem = { letras(parcial) };
		int ly = y + (BALAO_A - linhas.size() * passo) / 2 + 1;
		for (FormattedCharSequence l : linhas) {
			g.drawString(font, s -> l.accept((i, estilo, letra) -> saem[0]-- > 0 && s.accept(i, estilo, letra)), x + 7, ly, TINTA, false);
			ly += passo;
		}
	}

	private void prateleira(GuiGraphics g, int x, int y, int mx, int my) {
		final List<Vaga> vagas = loja.prateleira();
		final int colunas = vagas.getFirst().troca() ? 2 : vagas.size() <= 6 ? 3 : 4, w = (LADO_L - 8) / colunas;
		sprite(g, ESTANTE, x, y, LADO_L, ESTANTE_A);
		for (int i = 0; i < LADO_L - 8; i += CENA) // o pano do ofício na beira de cima
			pedaco(g, x + 4 + i, y + 4, 0, CENA + 13, Math.min(CENA, LADO_L - 8 - i), 10);
		for (int fila = 0; fila < 2; fila++)
			sprite(g, TABUA, x + 4, y + 10 + fila * VAGA_A + 25, LADO_L - 8, 8);
		for (int i = 0; i < vagas.size(); i++)
			vaga(g, vagas.get(i), x + 4 + i % colunas * w, y + 10 + i / colunas * VAGA_A, w, mx, my);
		if (vagas.size() < 2 * colunas && vagas.stream().anyMatch(Vaga::hoje))
			lousa(g, x + 4 + (2 * colunas - 1) * w % (colunas * w) + 4, y + 10 + VAGA_A + 1, w - 8);
	}

	/** No lugar que sobra, a lousa conta o que quer dizer o solzinho. Cabem três linhas: na estreita, às vezes só a primeira frase. */
	private void lousa(GuiGraphics g, int x, int y, int w) {
		sprite(g, LOUSA, x, y, w, 48);
		sprite(g, HOJE, x + w / 2 - 4, y + 5, 9, 9);
		final int abaixo = linhas(g, Textos.t("comercio.tela.lousa"), x + w / 2, y + 16, w - 8, 2, 0xFFF2F6EA, false);
		final Component amanha = Textos.t("comercio.tela.lousa.amanha");
		if (abaixo + quebrar(amanha, w - 8).size() * 9 <= y + 43)
			linhas(g, amanha, x + w / 2, abaixo, w - 8, 2, 0xFFA8BCB0, false);
	}

	private void vaga(GuiGraphics g, Vaga v, int x, int y, int w, int mx, int my) {
		final String id = v.oque().id(), nome = "vaga:" + id;
		final boolean acesa = por(nome, x + 1, y, w - 2, VAGA_A - 1, mx, my, () -> {
			if (v.troca())
				comprar(id);
			else
				segurar(nome, () -> comprar(id));
		});
		final ItemStack oque = pilha(v.oque());
		final boolean tem = v.restam() > 0;
		final int cx = x + w / 2, ix = v.troca() ? cx + w / 4 - 12 : cx - 31, iy = y + 1 - (acesa && tem ? 2 : 0);
		lugares.put(id, new int[] { ix + 12, y + 13 });
		if (acesa)
			g.fillGradient(x + 2, y, x + w - 2, y + 25, 0x00FFE2A0, 0x50FFE2A0);
		final Holder<PaintingVariant> quadro = oque.get(DataComponents.PAINTING_VARIANT);
		if (quadro == null)
			item(g, oque, ix, iy, 1.5f);
		else
			quadro(g, quadro.value(), ix, iy + 24);
		if (v.troca()) {
			item(g, pilha(v.quer()), cx - w / 4 - 12, y + 1, 1.5f);
			sprite(g, TROCAR, cx - 7, y + 9, 13, 10);
		} else if (tem)
			precoNaEtiqueta(g, ix + 26, y + 21, String.valueOf(v.preco()));
		if (v.hoje())
			sprite(g, HOJE, ix - 2, y, 9, 9);
		if (!tem) {
			g.fill(ix - 1, y, ix + 25, y + 25, 0xA0301A0E);
			sprite(g, LUA, ix + 30, y + 14, 7, 7);
		} else if (v.motivo() != Motivo.NENHUM) {
			sprite(g, peca(v.motivo().name().toLowerCase(Locale.ROOT)), ix + 25, y + 3, 34, 15);
			final String menos = "-" + (100 - v.preco() * 100 / v.cheio()) + "%";
			g.drawString(font, menos, ix + 42 - font.width(menos) / 2, y + 7, BRANCO, true);
		}
		if (v.porDia() > 1)
			for (int i = 0; i < v.porDia(); i++) // quantos ainda dá para levar hoje
				g.fill(ix + 13 - v.porDia() * 2 + i * 4, y + 30, ix + 15 - v.porDia() * 2 + i * 4, y + 32, i < v.restam() ? 0xFFFFE9B0 : 0xFF6E4424);
		final int cor = !tem ? Terreiro.APAGADO : acesa ? Terreiro.TEXTO_SOBRE : Terreiro.TEXTO;
		if (v.troca()) { // o que ele quer à esquerda, o que ele dá à direita, cada um com o seu nome
			linhas(g, nome(v.quer()), cx - w / 4, y + 35, w / 2, 2, !tem ? Terreiro.APAGADO : Mochila.quantos(minecraft.player, v.quer()) >= v.quer().quantos() ? PODE : Terreiro.SUAVE, true);
			linhas(g, nome(v.oque()), cx + w / 4, y + 35, w / 2, 2, cor, true);
		} else
			linhas(g, nome(v.oque()), cx, y + 35, w - 2, 2, cor, true); // a última letra traz o espaço dela: entre dois nomes ainda ficam três pontos
		if (acesa)
			dica = dicaDaVaga(v, oque);
	}

	private MutableComponent por(Lote quer) {
		return Textos.t("comercio.tela.por", quer.quantos(), nome(quer));
	}

	private List<Component> dicaDaVaga(Vaga v, ItemStack oque) {
		final List<Component> l = new ArrayList<>(oque.getTooltipLines(Item.TooltipContext.of(minecraft.level), minecraft.player, TooltipFlag.NORMAL));
		l.add(Component.empty());
		if (v.restam() <= 0) {
			l.add(cor(Textos.t("comercio.tela.acabou"), OURO));
			return l;
		}
		if (v.troca()) {
			l.add(cor(por(v.quer()), OURO));
			l.add(cor(Textos.t("comercio.tela.tem", Mochila.quantos(minecraft.player, v.quer())), CINZA));
		} else {
			l.add(cor(Textos.conta("comercio.tela.graos", v.preco()), OURO));
			if (v.motivo() != Motivo.NENHUM) {
				l.add(cor(Textos.t("comercio.tela.motivo." + v.motivo().name().toLowerCase(Locale.ROOT), 100 - v.preco() * 100 / v.cheio()), PODE));
				l.add(cor(Textos.t("comercio.tela.cheio", v.cheio()), CINZA));
			}
			final int falta = v.preco() - Papo.de(minecraft.player);
			if (falta > 0)
				l.add(cor(Textos.conta("comercio.tela.faltam", falta), 0xFFF0A878));
		}
		if (v.hoje())
			l.add(cor(Textos.t("comercio.tela.hoje"), CINZA));
		if (v.porDia() > 1)
			l.add(cor(Textos.t("comercio.tela.restam", v.restam()), CINZA));
		l.add(cor(Textos.t(v.troca() ? "comercio.tela.troca_um" : "comercio.tela.compra_um"), CINZA_ESCURO));
		return l;
	}

	/** Embaixo da prateleira: o que ela compra, e o conserto ou as histórias de quem faz isso. */
	private void faixa(GuiGraphics g, int x, int y, int mx, int my) {
		fundo(g, x, y, LADO_L, FAIXA_A);
		final List<Mercadoria> compra = loja.compra();
		if (compra.isEmpty()) {
			final Servico historias = loja.servicos().stream().filter(s -> s.id().equals("historias")).findFirst().orElse(null);
			if (historias != null)
				historias(g, historias, x, y, mx, my);
			else {
				sprite(g, TROCAR, x + 12, y + 18, 13, 10);
				linhas(g, Textos.t("comercio.tela.trocas"), x + LADO_L / 2 + 12, y + 14, LADO_L - 50, 2, Terreiro.SUAVE, true);
			}
			return;
		}
		final boolean conserta = banca().conserta();
		final int w = conserta ? 30 : 37;
		g.drawString(font, Textos.t("comercio.tela.eu_compro"), x + 6, y + 4, OURO, true);
		if (!conserta) {
			final Component ainda = loja.aindaCompra() > 0 ? Textos.t("comercio.tela.ainda", loja.aindaCompra()) : Textos.t("comercio.tela.amanha_compro");
			final int ax = x + LADO_L - 6 - font.width(ainda) - (loja.aindaCompra() > 0 ? 10 : 0);
			g.drawString(font, ainda, ax, y + 4, Terreiro.SUAVE, true);
			if (loja.aindaCompra() > 0)
				sprite(g, GRAO, x + LADO_L - 13, y + 4, 7, 8);
		}
		for (int i = 0; i < compra.size(); i++)
			compra(g, compra.get(i), x + 3 + i * w, y + 13, w, mx, my);
		if (conserta)
			conserto(g, x + 3 + compra.size() * w + 5, y, mx, my);
	}

	private void compra(GuiGraphics g, Mercadoria m, int x, int y, int w, int mx, int my) {
		final String id = m.oque().id(), nome = "compra:" + id;
		final int tem = Mochila.quantos(minecraft.player, m.oque()), cx = x + w / 2;
		final boolean da = tem >= m.oque().quantos() && m.preco() <= loja.aindaCompra();
		final boolean acesa = por(nome, x, y, w, 33, mx, my, () -> segurar(nome, () -> pedir(Acao.VENDER, id, 0, 0)));
		lugares.put(id, new int[] { cx, y + 8 });
		if (acesa)
			g.fill(x + 1, y - 1, x + w - 1, y + 33, 0x30FFE2A0);
		// quantos ela quer de cada vez fica ao lado, por cima do caixote
		final String lote = m.oque().quantos() > 1 ? String.valueOf(m.oque().quantos()) : "";
		final int ix = cx - 8 - (lote.isEmpty() ? 0 : 1 + font.width(lote) / 2);
		item(g, pilha(m.oque()).copyWithCount(1), ix, y - (acesa ? 1 : 0), 1);
		g.drawString(font, lote, ix + 17, y + 2, BRANCO, true);
		sprite(g, CAIXOTE, cx - 14, y + 11, 28, 14);
		final String preco = String.valueOf(m.preco()), bolsa = String.valueOf(tem);
		graos(g, cx - (9 + font.width(preco)) / 2, y + 14, preco, BRANCO, true);
		if (!da)
			g.fill(cx - 14, y - 1, cx + 14, y + 25, 0x90301A0E);
		final int bx = cx - (9 + font.width(bolsa)) / 2;
		sprite(g, MOCHILA, bx, y + 25, 7, 8);
		g.drawString(font, bolsa, bx + 9, y + 25, da ? PODE : Terreiro.APAGADO, true);
		if (acesa) {
			dica = new ArrayList<>(List.of(Component.literal(m.oque().quantos() + " × ").append(nome(m.oque())), cor(Textos.conta("comercio.tela.graos", m.preco()), OURO),
					cor(Textos.t("comercio.tela.tem", tem), da ? PODE : CINZA)));
			dica.add(cor(m.preco() > loja.aindaCompra() ? Textos.t("comercio.tela.amanha_compro") : Textos.t("comercio.tela.ainda", loja.aindaCompra()), CINZA));
			dica.add(cor(Textos.t("comercio.tela.vende_um"), CINZA_ESCURO));
		}
	}

	/** As coisas gastas que ele leva, da mais cara de consertar para a mais barata. */
	private void conserto(GuiGraphics g, int x, int y, int mx, int my) {
		final int w = 28, cabem = 3;
		final DadosComercio d = DadosComercio.get();
		final Inventory mochila = minecraft.player.getInventory();
		final List<Integer> gastas = IntStream.range(0, mochila.getContainerSize()).boxed().filter(i -> d.conserto(mochila.getItem(i)) > 0)
				.sorted(Comparator.comparing(i -> -d.conserto(mochila.getItem(i)))).toList();
		g.fill(x - 3, y + 4, x - 2, y + FAIXA_A - 4, COR_BORDA_FRACA);
		g.drawString(font, Textos.t("comercio.tela.consertar"), x + 3, y + 4, OURO, true);
		if (gastas.size() > cabem) {
			final String mais = "+" + (gastas.size() - cabem);
			g.drawString(font, mais, x + cabem * w + 18 - font.width(mais), y + 4, Terreiro.SUAVE, true);
		}
		if (gastas.isEmpty())
			linhas(g, Textos.t("comercio.tela.nada_gasto"), x + 50, y + 16, 98, 3, Terreiro.SUAVE, true);
		for (int i = 0; i < Math.min(cabem, gastas.size()); i++) {
			final int onde = gastas.get(i), cx = x + 14 + i * (w + 6);
			final ItemStack oque = mochila.getItem(onde);
			final int preco = d.conserto(oque);
			final boolean acesa = por("conserto:" + onde, cx - 14, y + 13, w, 32, mx, my, () -> pedir(Acao.CONSERTAR, "", onde, preco));
			if (acesa)
				g.fill(cx - 14, y + 12, cx + 14, y + 46, 0x30FFE2A0);
			g.renderItem(oque, cx - 8, y + 14 - (acesa ? 1 : 0));
			g.renderItemDecorations(font, oque, cx - 8, y + 14 - (acesa ? 1 : 0));
			precoNaEtiqueta(g, cx - (font.width(String.valueOf(preco)) + 15) / 2, y + 32, String.valueOf(preco));
			if (acesa)
				dica = List.of(oque.getHoverName(), cor(Textos.t("comercio.tela.conserto.dica", preco), OURO));
		}
	}

	private void historias(GuiGraphics g, Servico s, int x, int y, int mx, int my) {
		final int novas = -s.graos() / DadosComercio.get().historia();
		sprite(g, HISTORIA, x + 7, y + 6, 48, 34);
		g.drawString(font, Textos.t("comercio.tela.historias"), x + 63, y + 6, OURO, true);
		int ly = y + 18;
		for (FormattedCharSequence l : font.split(novas == 0 ? Textos.t("comercio.tela.historias.nenhuma") : novas == 1 ? Textos.t("comercio.tela.historias.uma")
				: Textos.t("comercio.tela.historias.novas", novas), s.pode() ? 106 : 190)) {
			g.drawString(font, l, x + 63, ly, Terreiro.SUAVE, true);
			ly += 9;
		}
		if (s.pode())
			servir(g, s, Textos.t("comercio.tela.contar"), x + LADO_L - 92, y + 24, 84, mx, my);
	}

	/** O botão de um serviço, com o preço (ou o que ela paga) ao lado do nome. */
	private void servir(GuiGraphics g, Servico s, Component texto, int x, int y, int w, int mx, int my) {
		final boolean acesa = por(s.id(), x, y, w, 17, mx, my, () -> pedir(Acao.SERVICO, s.id(), 0, s.graos()));
		if (s.graos() == 0) {
			Terreiro.botao(g, font, x, y, w, 17, texto.getString(), acesa, s.pode());
			return;
		}
		final String n = (s.graos() < 0 ? "+" : "") + Math.abs(s.graos());
		final int cor = !s.pode() ? Terreiro.APAGADO : acesa ? Terreiro.TEXTO_SOBRE : Terreiro.TEXTO, tx = x + (w - font.width(texto) - 15 - font.width(n)) / 2;
		Terreiro.placa(g, x, y, w, 17, acesa, s.pode());
		g.drawString(font, texto, tx, y + 5, cor, true);
		graos(g, tx + font.width(texto) + 6, y + 4, n, cor, true);
	}

	// ---------------------------------------------------------------- quem não tem prateleira

	/** O barbeiro lê o jornal: uma coluna para cada notícia. */
	private void jornal(GuiGraphics g, int x, int y, int mx, int my) {
		final int h = FAIXA_Y + FAIXA_A - ESTANTE_Y, w = (LADO_L - 14) / Math.max(1, loja.servicos().size());
		sprite(g, PAPEL, x, y, LADO_L, h);
		final Component titulo = Textos.t("comercio.tela.jornal");
		g.pose().pushMatrix();
		g.pose().translate(x + LADO_L / 2f - font.width(titulo), y + 8);
		g.pose().scale(2);
		g.drawString(font, titulo, 0, 0, TINTA, false);
		g.pose().popMatrix();
		meio(g, Textos.t("comercio.tela.jornal.lema").getVisualOrderText(), x + LADO_L / 2, y + 29, TINTA_FRACA, false);
		for (int ly : new int[] { 26, 39 })
			g.fill(x + 10, y + ly, x + LADO_L - 10, y + ly + 1, TINTA);
		for (int i = 0; i < loja.servicos().size(); i++) {
			final Servico s = loja.servicos().get(i);
			final int cx = x + 7 + i * w + w / 2;
			if (i > 0)
				g.fill(x + 7 + i * w, y + 44, x + 8 + i * w, y + h - 10, 0xFFC8B088);
			sprite(g, peca(s.id().replace('.', '_')), cx - 34, y + 43, 68, 50);
			final int abaixo = linhas(g, Textos.t("comercio.tela." + s.id()), cx, y + 97, w - 6, 2, TINTA_VERMELHA, false);
			linhas(g, Textos.t("comercio.tela." + s.id() + ".sobre"), cx, abaixo + 1, w - 6, 4, TINTA_FRACA, false);
			servir(g, s, Textos.t(s.graos() == 0 ? "comercio.tela.de_graca" : "comercio.tela.ouvir"), cx - w / 2 + 6, y + h - 25, w - 12, mx, my);
		}
	}

	/** A mesa da Benzedeira, com o Bando em cima da toalha. */
	private void bencao(GuiGraphics g, int x, int y, int mx, int my, float parcial) {
		final int h = FAIXA_Y + FAIXA_A - ESTANTE_Y, mesa = y + 88;
		sprite(g, ESTANTE, x, y, LADO_L, h);
		g.fillGradient(x + 4, y + 4, x + LADO_L - 4, mesa, 0xFFDCEBF0, 0xFF9AC0D8);
		for (int i = 0; i < LADO_L - 8; i += CENA)
			pedaco(g, x + 4 + i, y + 4, 0, CENA + 13, Math.min(CENA, LADO_L - 8 - i), 10);
		final List<EquipeTreinador.Guardado> bando = minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).equipe();
		final int passo = 51, bx = x + LADO_L / 2 - bando.size() * passo / 2;
		sprite(g, TABUA, x + 4, mesa - 4, LADO_L - 8, 8);
		for (int i = 0; i < LADO_L - 8; i += 32)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, RENDA, 32, 14, 0, 0, x + 4 + i, mesa - 5, Math.min(32, LADO_L - 8 - i), 14);
		final Servico s = loja.servicos().getFirst();
		for (int i = 0; i < bando.size(); i++) {
			final int pulo = tick - benzeuEm < 40 ? (int) Math.abs(Mth.sin((tick + parcial) * 0.5f + i) * 4) : 0;
			g.fill(bx + i * passo + 12, mesa - 4, bx + i * passo + 39, mesa - 2, 0x40304050);
			if (!icone(g, bando.get(i).especie(), bx + i * passo, mesa - 54 - pulo, 51))
				modelo(g, bando.get(i).especie(), bx + i * passo, mesa - 54, bx + i * passo + 51, mesa - 2, mx, my);
		}
		linhas(g, Textos.t("comercio.tela.bencao.sobre"), x + LADO_L / 2, y + 107, LADO_L - 40, 2, Terreiro.TEXTO, true);
		final Component texto = Textos.t(s.pode() ? "comercio.tela.bencao" : "comercio.tela.bencao.amanha");
		final int bw = Math.max(120, font.width(texto) + 20);
		servir(g, s, texto, x + (LADO_L - bw) / 2, y + h - 30, bw, mx, my);
		folhas(g, x + 6, y + 6, LADO_L - 12, h - 12, parcial);
	}

	/** Depois da bênção, as folhinhas de arruda caem devagar. */
	private void folhas(GuiGraphics g, int x, int y, int w, int h, float parcial) {
		final float f = tick - benzeuEm + parcial;
		if (f > 90)
			return;
		for (int i = 0; i < 26; i++) {
			final float cai = f * (0.9f + i % 5 * 0.25f) - i * 3 % 40;
			final int fx = x + (i * 53 + (int) (Mth.sin(f * 0.12f + i) * 7) + w) % w, fy = y + (int) cai;
			if (cai >= 0 && cai < h - 3)
				g.fill(fx, fy, fx + 2 + i % 2, fy + 2, i % 4 == 0 ? 0xFFFFE27A : i % 2 == 0 ? 0xFF6AA05A : 0xFF8AC06A);
		}
	}

	private void noAr(GuiGraphics g, float parcial) {
		for (Voo v : voos) {
			final float t = (tick + parcial - v.nasce) / v.dura;
			if (t < 0 || t > 1)
				continue;
			final int x = (int) Mth.lerp(t, v.x0, v.x1), y = (int) (Mth.lerp(t, v.y0, v.y1) - v.alto * 4 * t * (1 - t));
			if (v.item.isEmpty())
				sprite(g, GRAO, x - 3, y - 4, 7, 8);
			else
				g.renderItem(v.item, x - 8, y - 8);
		}
	}

	// ---------------------------------------------------------------- para o teste automático

	public Loja testeLoja() {
		return loja;
	}

	/** A fala inteira, já escrita, e sem nada no ar: para a foto. */
	public void testeParada() {
		falaDesde = -1000;
		acenaAte = trabalhaAte = 0;
		voos.clear();
		mostrado = Papo.de(minecraft.player);
	}

	public List<String> testeCortados() {
		return List.copyOf(cortados);
	}

	/** Em quantas linhas esta fala sai no balão. */
	public int testeLinhas(Component oque) {
		return font.split(oque, LADO_L - 14).size();
	}

	/** Este nome cabe em duas linhas da prateleira, sem partir palavra? */
	public boolean testeCabe(Lote lote, int largura) {
		final Component nome = nome(lote);
		return quebrar(nome, largura).size() <= 2 && Stream.of(nome.getString().split(" |(?<=-)")).allMatch(p -> font.width(p) <= largura);
	}
}
