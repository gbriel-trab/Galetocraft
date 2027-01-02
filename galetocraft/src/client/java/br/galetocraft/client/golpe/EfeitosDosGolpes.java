package br.galetocraft.client.golpe;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.movimento.Maciez;
import br.galetocraft.dados.Efeitos;
import br.galetocraft.dados.Efeitos.Gesto;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.rinha.RedeRinha;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Os golpes da Rinha à vista: cada um com o preparo, o caminho e a batida dele. O servidor diz qual golpe, de quem, em quem e em
 * quantos ticks bate ({@link RedeRinha.Efeito}); aqui a receita ({@link Efeitos}) vira desenho e som. Vale para quem luta e para
 * quem assiste.
 */
public final class EfeitosDosGolpes {
	private static final List<Cena> CENAS = new ArrayList<>();
	/** As coisas 3D que estão no ar agora. Passou disto, as mais velhas saem primeiro. */
	private static final List<Peca> PECAS = new ArrayList<>();
	private static final int MUITAS = 1400, POUCAS = 350;
	/** O jogo engasga abaixo de tantos quadros por segundo; se foi assim por tantos ticks de golpe, daqui em diante eles vêm leves. */
	private static final int POUCOS_QUADROS = 30, ENGASGOU = 40;
	/** Há quantos ticks de golpe o jogo engasga (só conta no automático), e se já se passou para os leves. */
	private static int engasgo;
	private static boolean cansou;
	/** Uma textura toda branca: a cor vem de cada cubinho. */
	static final Identifier BRANCO = GaletocraftMod.id("textures/golpe/branco.png");
	/** O quanto a câmera da luta ainda treme (0 a 1). */
	private static float tremor;
	/** Quantas faces foram desenhadas neste quadro, e no quadro mais cheio desde a última prova. */
	private static int noQuadro, maisFaces;

	private EfeitosDosGolpes() {}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(RedeRinha.Efeito.TIPO, (e, ctx) -> receber(ctx.client(), e));
		ClientPlayNetworking.registerGlobalReceiver(br.galetocraft.efeito.EfeitoNoLugar.TIPO, (e, ctx) -> noLugar(ctx.client(), e));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null || mc.isPaused())
				return;
			tremor *= 0.72f;
			medir(mc);
			PECAS.removeIf(p -> p.mundo != mc.level);
			new ArrayList<>(PECAS).forEach(Peca::tick);
			PECAS.removeIf(Peca::morta);
			new ArrayList<>(CENAS).forEach(Cena::tick); // uma cena pode chamar outra (a arte de várias pancadas, o chamado do campo)
			CENAS.removeIf(c -> c.mundo != mc.level || c.acabou());
			final int cabem = leves() ? POUCAS : MUITAS;
			if (PECAS.size() > cabem)
				soltarSobra(PECAS.size() - cabem);
			if (mc.level.getGameTime() % 10 == 0)
				coroar(mc);
			Permanentes.tick(mc.level);
		});
		WorldRenderEvents.AFTER_ENTITIES.register(ctx -> {
			Chao.novoQuadro();
			desenhar(ctx, Pincel3D.Passada.SOLIDO, RenderTypes.entityCutoutNoCull(BRANCO));
			desenhar(ctx, Pincel3D.Passada.BLOCO, RenderTypes.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));
		});
		WorldRenderEvents.END_MAIN.register(ctx -> {
			desenhar(ctx, Pincel3D.Passada.VIDRO, RenderTypes.entityTranslucent(BRANCO));
			desenhar(ctx, Pincel3D.Passada.LUZ, RenderTypes.dragonRays());
		});
		ClientLifecycleEvents.CLIENT_STARTED.register(mc -> Modelo.preparar());
		AoSair.registrar(() -> {
			CENAS.clear();
			PECAS.clear();
			Permanentes.limpar();
			cansou = false;
			engasgo = 0;
		});
	}

	/** Um chefão do mundo leva a coroa dele o tempo todo, e não só na Rinha. */
	private static void coroar(Minecraft mc) {
		for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering())
			if (e instanceof GaloEntity g && g.papel() == br.galetocraft.entidade.Papel.CHEFE && !Permanentes.tem(g)
					&& br.galetocraft.chefe.ChefoesRegras.de(g.chefe()) instanceof br.galetocraft.chefe.ChefoesRegras.Chefao c)
				Permanentes.receber(mc.level, g, g, "chefao=" + (c.grau() + 1));
	}

	/** Peças demais: as mais velhas dão lugar, menos as que ficam em volta dos galetos. */
	private static void soltarSobra(int quantas) {
		final java.util.Iterator<Peca> i = PECAS.iterator();
		while (quantas > 0 && i.hasNext())
			if (!i.next().fixa()) {
				i.remove();
				quantas--;
			}
	}

	/** Os golpes vêm com poucas peças: a pessoa quis assim, ou o jogo dela engasgou no meio de um. */
	public static boolean leves() {
		return Opcoes.golpes() == Opcoes.Golpes.LEVES || Opcoes.golpes() == Opcoes.Golpes.AUTO && cansou;
	}

	/**
	 * Na Rinha acelerada os golpes vêm um em cima do outro, e um desenho claro e grande que gira perto da câmera piscaria mais
	 * de três vezes por segundo, o que faz mal a quem é sensível à luz. Ali os desenhos trocam de quadro mais devagar e têm menos contraste.
	 */
	static boolean calmos() {
		return Minecraft.getInstance().screen instanceof br.galetocraft.client.tela.TelaRinha t && t.acelerada();
	}

	/** No automático, repara se o jogo engasga enquanto há golpe no ar. Quem limitou os quadros a menos que isso não está engasgando. */
	private static void medir(Minecraft mc) {
		if (cansou || CENAS.isEmpty() || Opcoes.golpes() != Opcoes.Golpes.AUTO || !mc.isWindowActive())
			return;
		engasgo = mc.getFps() < Math.min(POUCOS_QUADROS, mc.options.framerateLimit().get() * 4 / 5) ? engasgo + 1 : Math.max(0, engasgo - 1);
		cansou = engasgo >= ENGASGOU;
	}

	/** Se é preciso saber onde estão o bico, as garras e as asas deste galeto agora. */
	static boolean interessa(GaloEntity g) {
		for (Cena c : CENAS)
			if (c.eu == g || c.ele == g)
				return true;
		return Permanentes.tem(g);
	}

	/** Ainda cabe mais uma luz acesa? */
	static boolean quantaLuz(int cabem) {
		int n = 0;
		for (Peca p : PECAS)
			if (p instanceof Luz l && l.acesa())
				n++;
		return n < cabem;
	}

	static List<Peca> pecas() {
		return PECAS;
	}

	static Peca solta(Peca p) {
		PECAS.add(p);
		return p;
	}

	private static void desenhar(WorldRenderContext ctx, Pincel3D.Passada passada, RenderType tinta) {
		final Minecraft mc = Minecraft.getInstance();
		if (PECAS.isEmpty() || mc.level == null)
			return;
		final Pincel3D b = new Pincel3D(ctx.matrices().last(), ctx.consumers().getBuffer(tinta), ctx.worldState().cameraRenderState.pos, passada, mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
		for (int i = 0; i < PECAS.size(); i++) {
			b.calmo = b.todosCalmos || PECAS.get(i).calma;
			PECAS.get(i).desenha(b);
		}
		noQuadro = passada == Pincel3D.Passada.SOLIDO ? b.faces : noQuadro + b.faces;
		if (passada == Pincel3D.Passada.LUZ)
			maisFaces = Math.max(maisFaces, noQuadro);
	}

	public static void receber(Minecraft mc, RedeRinha.Efeito e) {
		if (mc.level == null || !(mc.level.getEntity(e.de()) instanceof GaloEntity de) || !(mc.level.getEntity(e.em()) instanceof GaloEntity em))
			return;
		if (e.qual().startsWith("fica:")) {
			Permanentes.receber(mc.level, de, em, e.qual().substring(5));
			return;
		}
		if (e.qual().startsWith("sinal:item_")) {
			item(mc.level, e.qual().substring(11), de, em);
			return;
		}
		// o mesmo golpe, nas asas de quem tem um jeito só dele de fazer, tem o efeito deste jeito
		final Efeitos.Receita dele = Efeitos.get().de("sinal:arte_" + de.especie() + "_" + e.qual()), r = dele != null ? dele : Efeitos.get().de(e.qual());
		if (r == null)
			return;
		Cena c = null;
		for (Cena x : CENAS)
			if (x.receita == r && x.eu == de && x.fixo == null && x.t - x.bate < 45) // a mesma ação ainda; na rodada que vem é outra cena
				c = x;
		switch (e.momento()) {
			case COMECOU -> {
				if (c == null || c.batidas == 0) {
					c = new Cena(mc.level, r, e.qual(), de, em, e.ticks());
					CENAS.add(c);
					c.sons("inicio", c.meio(de));
					if (!leves() && (dele != null || soDele(e.qual())))
						br.galetocraft.client.tela.TelaRinha.especial(e.qual(), de, em, e.ticks());
				} else {
					c.deNovo(e.ticks());
					br.galetocraft.client.tela.TelaRinha.especialSegue(de, e.ticks());
				}
				comecar(c, c.batidas > 0);
			}
			case BATEU -> {
				if (c == null || c.batidas > 12) {
					c = new Cena(mc.level, r, e.qual(), de, em, 0);
					c.calmo |= haCalmo();
					CENAS.add(c);
					if (!c.golpe) // um sinal não tem preparo: o que ele põe no céu ou no chão vem junto
						comecar(c, false);
				}
				if (e.ticks() > 0) { // é um sinal que espera o golpe abrir
					final Cena espera = c;
					c.daqui(e.ticks(), () -> bater(espera, e.forca()));
				} else
					bater(c, e.forca());
			}
			case PASSOU -> {
				if (c == null)
					return;
				c.errou();
				Gestos.passar(c);
			}
		}
	}

	/** Ainda há um golpe calmo no ar? A passiva e o aviso que saem por cima dele somariam os seus clarões aos dele. */
	private static boolean haCalmo() {
		return CENAS.stream().anyMatch(c -> c.receita.calmo());
	}

	/** Um item agindo: "leve_" na frente é só o lembrete no meio de um golpe, sem os cubinhos em volta. */
	private static void item(ClientLevel mundo, String qual, GaloEntity de, GaloEntity em) {
		final boolean leve = qual.startsWith("leve_");
		final ItemDeRinha item = ItemDeRinha.de(leve ? qual.substring(5) : qual);
		if (item == null)
			return;
		ItemNoAr.mostrar(item, item.noAdversario() && leve ? em : de, em, leve);
		final Efeitos.Receita r = leve ? null : Efeitos.get().de("sinal:item_" + item.id);
		if (r == null)
			return;
		final int chega = ItemNoAr.chega(item, false);
		final Cena c = new Cena(mundo, r, "sinal:item_" + item.id, de, chega > 0 ? em : de, 0);
		CENAS.add(c);
		comecar(c, false);
		if (chega > 0)
			c.daqui(chega, () -> bater(c, 1));
		else
			bater(c, 1);
	}

	/** Este golpe é a assinatura de uma espécie? */
	private static boolean soDele(String golpe) {
		final var i = br.galetocraft.dados.Aprendizado.get().item(golpe);
		return i != null && i.exclusivo();
	}

	/** O meio do corpo dele neste instante, já com o salto ou o voo da animação. */
	public static Vec3 corpo(GaloEntity g) {
		final Vec3 v = Pontas.onde(g, "corpo"), p = v != null ? v : Pontas.onde(g, "peito");
		return p != null ? p : g.position().add(0, 0.5 * g.alturaDoDesenho(), 0);
	}

	/** No golpe de várias pancadas, isto só acontece no começo da primeira ("uma:1" faz o mesmo com qualquer outro gesto). */
	private static final java.util.Set<String> UMA_VEZ = java.util.Set.of("circulo", "ceu", "aura", "varredura");

	/** A câmera da luta sente isto, se não estiver sentindo coisa mais forte. */
	static void tremer(float quanto) {
		tremor = Math.max(tremor, quanto);
	}

	private static void comecar(Cena c, boolean outraVez) {
		for (Gesto g : c.receita.gestos())
			if (Gestos.ANTES.contains(g.nome()) && !(outraVez && (UMA_VEZ.contains(g.nome()) || g.opcoes().containsKey("uma"))))
				Gestos.comecar(c, g);
		if (!outraVez)
			antesDaHora(c);
		if (c.golpe && !outraVez && c.bate - c.t > 5)
			Corpo.junta(c.eu, Efeitos.get().paleta(c.receita.paleta())[3], Math.min(0.5, 0.3 * c.receita.forca()), c.bate - c.t);
		final int voa = Math.max(c.t, c.bate - 7);
		c.caminho(voa, voa + 1, i -> c.sons("voa", c.meio(c.eu)));
	}

	/** "antes:20" = vinte ticks antes da batida: as pancadas que um golpe comprido dá pelo caminho, cada uma na hora do corpo. */
	private static void antesDaHora(Cena c) {
		final java.util.Map<Integer, List<Gesto>> horas = new java.util.TreeMap<>();
		for (Gesto g : c.receita.gestos())
			if (Gestos.DEPOIS.contains(g.nome()) && g.opcoes().containsKey("antes"))
				horas.computeIfAbsent(c.bate - (int) g.numero("antes", 0), q -> new java.util.ArrayList<>()).add(g);
		horas.forEach((quando, juntos) -> {
			if (quando > c.t)
				c.caminho(quando, quando + 1, i -> pancada(c, juntos));
		});
	}

	/** Uma pancada fora da batida principal; "em:arma" acontece no chão, onde a lâmina encostou. */
	private static void pancada(Cena c, List<Gesto> juntos) {
		final Cena la = juntos.stream().anyMatch(g -> "arma".equals(g.opcoes().get("em"))) ? c.ondeAArmaBateu() : null;
		if (la != null)
			CENAS.add(la);
		for (Gesto g : juntos)
			Gestos.bater(la != null && "arma".equals(g.opcoes().get("em")) ? la : c, g);
		if (juntos.stream().anyMatch(g -> List.of("racha", "corte", "picos").contains(g.nome()))) {
			c.sons("bate", la != null ? la.meio(c.eu) : c.meio(c.ele));
			tremor = Math.max(tremor, 0.45f);
		}
	}

	/** A Pancada de Mestre num bloco: o efeito nasce ali, do tamanho de um bloco, e o galeto para um instante no ponto da batida. */
	private static void noLugar(Minecraft mc, br.galetocraft.efeito.EfeitoNoLugar e) {
		final Efeitos.Receita r = Efeitos.get().de("sinal:" + e.qual());
		if (r == null || mc.level == null || !(mc.level.getEntity(e.de()) instanceof GaloEntity de))
			return;
		final Cena c = new Cena(mc.level, r, "sinal:" + e.qual(), de, de, 0);
		c.fixo = e.onde().subtract(0, c.altura(de) * 0.18, 0);
		c.tamanho = Math.min(1, 1.1 / c.corpo(de)); // o mesmo em todos: quem é enorme não cobre o bloco
		CENAS.add(c);
		bater(c, 1);
		final float parcial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Maciez.de(de).segurar(de.tickCount + parcial, 2.6f);
	}

	private static void bater(Cena c, int forca) {
		c.bateu();
		if (c.fixo == null || c.golpe)
			c.tamanho = c.receita.forca() * (forca == 0 ? 0.82 : forca == 2 ? 1.18 : 1) * (c.batidas > 1 ? 0.88 : 1);
		for (Gesto g : c.receita.gestos())
			// "vez:2" = só na segunda pancada: o golpe em que cada uma é mais forte que a de antes
			if (Gestos.DEPOIS.contains(g.nome()) && !g.opcoes().containsKey("antes") && (int) g.numero("vez", c.batidas) == c.batidas)
				if (g.opcoes().containsKey("depois"))
					c.daqui((int) g.numero("depois", 1), () -> pancada(c, List.of(g)));
				else
					Gestos.bater(c, g);
		c.sons("bate", c.meio(c.ele));
		sentir(c, forca);
		if (c.golpe)
			Corpo.tinge(c.ele, Efeitos.get().paleta(c.receita.paleta())[3], 0.6, forca == 2 ? 0.5 : 0.32, 10);
		c.daqui(8, () -> c.sons("depois", c.meio(c.eu)));
		if (forca == 2 && c.golpe)
			Gestos.emCheio(c);
		if (c.golpe && c.receita.forca() * (forca == 2 ? 1.25 : 1) > 1.08)
			tremor = Math.max(tremor, forca == 2 ? 1 : 0.6f);
	}

	/** O instante da batida: quem acerta para no ponto do golpe, quem leva para também e treme. Quanto mais forte, mais tempo. */
	private static void sentir(Cena c, int forca) {
		if (!c.golpe)
			return;
		final float parcial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false), pesa = forca == 0 ? 1.4f : forca == 2 ? 3.6f : 2.2f;
		Maciez.de(c.eu).segurar(c.eu.tickCount + parcial, pesa);
		Maciez.de(c.ele).segurar(c.ele.tickCount + parcial, pesa * 0.6f);
		Maciez.de(c.ele).tremer(c.ele.tickCount + parcial, pesa * 1.6f, forca == 2 ? 0.05f : 0.03f);
	}

	/** O quanto a câmera da luta sai do lugar neste quadro. Some com o "Efeito de dano na tela" do Minecraft em zero. */
	public static Vec3 tremor(float parcial) {
		final double quanto = tremor * Minecraft.getInstance().options.damageTiltStrength().get();
		if (quanto < 0.02)
			return Vec3.ZERO;
		final float t = Minecraft.getInstance().gui.getGuiTicks() + parcial;
		return new Vec3(Mth.sin(t * 2.7f), Mth.sin(t * 3.9f + 1), Mth.sin(t * 3.1f + 2)).scale(0.07 * quanto);
	}

	/** Para as provas: quantas coisas 3D estão no ar. */
	public static int testePecas() {
		return PECAS.size();
	}

	/** Para as provas: quantas faces teve o quadro mais cheio desde a última vez que perguntaram. */
	public static int testeFaces() {
		final int n = maisFaces;
		maisFaces = 0;
		return n;
	}

	/** Para as provas: em volta de quantos galetos há alguma coisa que fica. */
	public static int testeAuras() {
		return Permanentes.quantos();
	}

	/** Para as provas: o que está à vista em volta deste galeto. */
	public static java.util.Map<String, Integer> testeAura(GaloEntity g) {
		return Permanentes.teste(g);
	}

	/** Para as provas: quantas cenas estão no ar. */
	public static int testeCenas() {
		return CENAS.size();
	}
}
