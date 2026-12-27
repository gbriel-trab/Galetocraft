package br.galetocraft.teste.cena;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.client.tela.TelaLoja;
import br.galetocraft.comercio.Comercio;
import br.galetocraft.comercio.Comercio.Acao;
import br.galetocraft.comercio.DadosComercio;
import br.galetocraft.comercio.DadosComercio.Lote;
import br.galetocraft.comercio.Loja;
import br.galetocraft.comercio.Loja.Fato;
import br.galetocraft.comercio.Loja.Motivo;
import br.galetocraft.comercio.Loja.Vaga;
import br.galetocraft.comercio.Noticias;
import br.galetocraft.comercio.Papo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.AcessoVilas;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Vila;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Grãos e lojas no jogo de verdade: as boas-vindas, comprar (com o mouse, segurando e pelo teclado), vender até o limite, virar
 * o dia e virar freguês, a xepa e a janela, o conserto, as notícias que viram lugar no mapa, as histórias, as trocas de quem
 * vem de longe, a bênção e o que o servidor recusa. GALETO_COMERCIO=compra,venda... roda só algumas partes.
 */
public final class ComercioCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.stream(System.getenv().getOrDefault("GALETO_COMERCIO", "").split(",")).filter(s -> !s.isEmpty()).toList();

	private Palco palco;
	private PovoEntity ela;
	/** Cada parte é numa vila nova: ninguém é freguês de antes. */
	private int vila;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.fazerNoServidor(Comercio::testeEsquecer);
		parte("boasvindas", this::boasVindas);
		parte("compra", this::compra);
		parte("teclado", this::teclado);
		parte("venda", this::venda);
		parte("dias", this::dias);
		parte("janela", this::xepaEJanela);
		parte("conserto", this::conserto);
		parte("primeira", this::primeira);
		parte("noticias", this::noticias);
		parte("historias", this::historias);
		parte("trocas", this::trocas);
		parte("bencao", this::bencao);
		parte("punhado", this::punhado);
		parte("recusas", this::recusas);
		parte("rua", this::rua);
		parte("falas", this::falas);
		parte("morte", this::morte);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoServidor(p -> p.getInventory().clearContent());
		palco.limpar();
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		palco.limpar();
		vila++;
		mochila();
		palco.fazerNoServidor(p -> Comercio.testeBoasVindas(p, !nome.equals("boasvindas"))); // só essa parte é de quem está chegando: nas outras o presente entraria na conta
		acao.run();
	}

	// ---------------------------------------------------------------- as ajudas

	private void mochila(ItemStack... oque) {
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			for (ItemStack i : oque)
				p.getInventory().add(i.copy());
		});
		palco.esperar(3);
	}

	private void papo(int graos) {
		palco.fazerNoServidor(p -> Papo.guardar(p, graos - Papo.de(p)));
		palco.esperar(3);
	}

	private int papo() {
		return palco.noServidor(Papo::de);
	}

	private int tem(Item i) {
		return palco.noServidor(p -> p.getInventory().countItem(i));
	}

	private void chamar(Oficio o, String estilo, boolean daVila) {
		palco.semNinguem();
		ela = palco.noServidor(p -> LojasCena.chamar(p, o, 0, estilo, daVila ? new BlockPos(20000 + vila * 100, 64, 0) : null));
		palco.esperar(3);
	}

	/** Abre a loja como o jogo faz depois do clique. */
	private boolean abrir() {
		palco.fazerNoServidor(p -> Comercio.conversar(p, ela));
		final boolean abriu = palco.esperarAte(60, () -> palco.tela().equals("TelaLoja"));
		if (!abriu)
			palco.conferir(false, "a loja abre");
		palco.esperar(3);
		return abriu;
	}

	private boolean abrir(Oficio o, String estilo) {
		chamar(o, estilo, true);
		return abrir();
	}

	private void fechar() {
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(3);
	}

	private Loja loja() {
		return palco.noCliente(mc -> mc.screen instanceof TelaLoja t ? t.testeLoja() : null);
	}

	private Vaga vaga(String id) {
		return loja().prateleira().stream().filter(v -> v.oque().id().equals(id)).findFirst().orElse(null);
	}

	private double[] onde(String nome) {
		final double[] onde = palco.noCliente(mc -> mc.screen instanceof TelaLoja t ? t.testeToque(nome) : null);
		palco.conferir(onde != null, "está na tela: " + nome);
		return onde == null ? new double[] { 1, 1 } : onde;
	}

	private void clicar(String nome) {
		Ponteiro.clicar(palco, onde(nome));
		palco.esperar(6);
	}

	private Fato fato() {
		return loja().momento().fato();
	}

	private boolean diz(String comeco) {
		return palco.noCliente(mc -> loja(mc).fala().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().startsWith("galetocraft." + comeco));
	}

	private static Loja loja(net.minecraft.client.Minecraft mc) {
		return ((TelaLoja) mc.screen).testeLoja();
	}

	private void parada() {
		palco.fazerNoCliente(mc -> ((TelaLoja) mc.screen).testeParada());
		palco.esperar(1);
	}

	private void foto(String nome) {
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		palco.esperar(1);
		palco.foto(nome);
	}

	private void diaSeguinte() {
		fechar();
		palco.comando("time add 24000");
		palco.esperar(4);
	}

	// ---------------------------------------------------------------- as partes

	private void boasVindas() {
		papo(0);
		chamar(Oficio.BODEGA, "fazenda", true);
		// o clique de verdade, com o botão de usar, em quem está na frente
		palco.comando("tp @p 0.5 -60 0.5 0 8");
		palco.esperar(4);
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaLoja")), "clicar na pessoa abre a loja");
		palco.conferirIgual(50, papo(), "a primeira conversa dá 50 Grãos de boas-vindas");
		palco.conferirIgual(50, loja().momento().graos(), "e a tela fica sabendo quanto caiu no Papo");
		palco.conferir(diz("comercio.boas_vindas."), "ela dá as boas-vindas: " + loja().fala().getString());
		palco.esperar(12);
		foto("boasvindas_graos_voando");
		palco.esperar(40);
		foto("boasvindas");
		fechar();
		palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> !ela.fala().getString().isEmpty())), "ela se despede quando a tela fecha");
		palco.esperar(10);
		foto("tchau_no_balao");
		abrir();
		palco.conferirIgual(50, papo(), "a segunda conversa não dá de novo");
		fechar();
		vila++;
		abrir(Oficio.RAIZES, "rio");
		palco.conferirIgual(50, papo(), "nem a primeira com outra pessoa");
		palco.conferir(diz("comercio.estreia."), "mas ela se apresenta: " + loja().fala().getString());
		fechar();
	}

	private void compra() {
		papo(300);
		if (!abrir(Oficio.BODEGA, "serra"))
			return;
		final Vaga tocha = vaga("minecraft:torch");
		palco.conferirIgual(16, tocha.oque().quantos(), "a bodega vende dezesseis tochas de cada vez");
		palco.conferir(tocha.cheio() == 10 && tocha.preco() <= 8 && tocha.motivo() != Motivo.NENHUM, "na serra a tocha é da terra: " + tocha);
		clicar("vaga:minecraft:torch");
		palco.conferirIgual(16, tem(Items.TORCH), "um clique compra um lote");
		palco.conferirIgual(300 - tocha.preco(), papo(), "e o preço sai do Papo");
		palco.conferirIgual(Fato.COMPROU, fato(), "a tela sabe que comprou");
		palco.conferirIgual(tocha.restam() - 1, vaga("minecraft:torch").restam(), "sobra uma vez a menos por hoje");
		Ponteiro.segurar(palco, 70, onde("vaga:minecraft:torch"));
		palco.esperar(8);
		palco.conferirIgual(16 * tocha.porDia(), tem(Items.TORCH), "segurar compra até acabar a parte de hoje");
		palco.conferirIgual(300 - tocha.preco() * tocha.porDia(), papo(), "e paga por todas");
		palco.conferirIgual(0, vaga("minecraft:torch").restam(), "acabou por hoje");
		clicar("vaga:minecraft:torch");
		palco.conferirIgual(Fato.POR_HOJE_CHEGA, fato(), "clicar no que acabou não compra");
		palco.conferir(diz("comercio.por_hoje_chega."), "e ela explica: " + loja().fala().getString());
		palco.conferirIgual(16 * tocha.porDia(), tem(Items.TORCH), "nem dá mais tocha");
		papo(3);
		clicar("vaga:galetocraft:cafe_coado");
		palco.conferirIgual(Fato.FALTOU_GRAO, fato(), "sem Grãos não leva o café");
		palco.conferir(papo() == 3 && tem(ModItens.GRAOS) == 0, "e o Papo fica como estava");
		papo(300);
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < 36; i++)
				p.getInventory().setItem(i, new ItemStack(Items.STICK, 64));
		});
		palco.esperar(3);
		clicar("vaga:galetocraft:cafe_coado");
		palco.conferirIgual(Fato.FALTOU_LUGAR, fato(), "com a mochila cheia não vende");
		palco.conferirIgual(300, papo(), "nem cobra");
		fechar();
	}

	/** Tudo pelo teclado: o Tab escolhe, o Enter compra, e segurar o Enter compra mais. */
	private void teclado() {
		papo(300);
		if (!abrir(Oficio.RACAO, "colonia"))
			return;
		Ponteiro.mover(palco, 1, 1);
		palco.contexto.getInput().pressKey(InputConstants.KEY_TAB);
		palco.contexto.getInput().pressKey(InputConstants.KEY_TAB);
		palco.esperar(2);
		final Vaga primeira = loja().prateleira().getFirst();
		final Item item = primeira.oque().item();
		foto("teclado_escolhida");
		palco.contexto.getInput().pressKey(InputConstants.KEY_RETURN);
		palco.esperar(6);
		palco.conferirIgual(primeira.oque().quantos(), tem(item), "Tab, Tab e Enter compram a primeira coisa da prateleira");
		palco.contexto.getInput().holdKeyFor(InputConstants.KEY_RETURN, 60);
		palco.esperar(8);
		palco.conferirIgual(primeira.oque().quantos() * primeira.porDia(), tem(item), "segurar o Enter compra o resto da parte de hoje");
		palco.contexto.getInput().pressKey(InputConstants.KEY_RIGHT);
		palco.contexto.getInput().pressKey(InputConstants.KEY_RETURN);
		palco.esperar(6);
		final Vaga segunda = loja().prateleira().get(1);
		palco.conferirIgual(segunda.porDia() - 1, segunda.restam(), "a seta para o lado anda para a coisa seguinte");
		palco.contexto.getInput().pressKey(InputConstants.KEY_ESCAPE);
		palco.esperar(3);
		palco.conferirIgual("nenhuma", palco.tela(), "o Esc fecha");
	}

	private void venda() {
		papo(0);
		final ItemStack comNome = new ItemStack(Items.WHEAT, 64);
		comNome.set(DataComponents.CUSTOM_NAME, Component.literal("Milho de estimação"));
		mochila(new ItemStack(Items.WHEAT, 64), new ItemStack(Items.WHEAT, 64), comNome);
		if (!abrir(Oficio.RACAO, "colonia"))
			return;
		final String trigo = "compra:minecraft:wheat";
		clicar(trigo);
		palco.conferirIgual(10, papo(), "um clique vende um lote: 16 de trigo por 10 Grãos");
		palco.conferirIgual(64 * 3 - 16, tem(Items.WHEAT), "e o trigo sai da mochila");
		palco.conferirIgual(40, loja().aindaCompra(), "hoje ela ainda compra 40");
		Ponteiro.segurar(palco, 80, onde(trigo));
		palco.esperar(8);
		palco.conferirIgual(50, papo(), "segurar vende até o limite de 50 por dia");
		palco.conferirIgual(0, loja().aindaCompra(), "ela não compra mais hoje");
		palco.conferirIgual(64 * 3 - 80, tem(Items.WHEAT), "e só saíram cinco lotes");
		clicar(trigo);
		palco.conferirIgual(Fato.POR_HOJE_CHEGA, fato(), "o sexto ela recusa");
		palco.conferir(diz("comercio.nao_compra_mais."), "com uma boa palavra: " + loja().fala().getString());
		diaSeguinte();
		abrir();
		palco.conferirIgual(50, loja().aindaCompra(), "no dia seguinte ela compra de novo");
		clicar(trigo);
		clicar(trigo);
		clicar(trigo);
		palco.conferirIgual(80, papo(), "e paga");
		palco.conferirIgual(64, tem(Items.WHEAT), "sobrou só o trigo com nome");
		clicar(trigo);
		palco.conferirIgual(Fato.FALTOU_COISA, fato(), "coisa com nome não se vende sem querer");
		palco.conferirIgual(64, tem(Items.WHEAT), "e continua na mochila");
		fechar();
	}

	/** Cinco dias na mesma loja: a prateleira gira, a parte de cada dia volta e o cartão de freguês enche. */
	private void dias() {
		papo(900);
		chamar(Oficio.BODEGA, "colonia", true);
		final Set<String> vistas = new HashSet<>();
		int repetidas = 0;
		for (int dia = 1; dia <= 5; dia++) {
			if (!abrir())
				return;
			for (Vaga v : loja().prateleira())
				if (v.hoje() && !vistas.add(v.oque().id()))
					repetidas++;
			palco.conferirIgual(dia - 1, loja().dias(), "dia " + dia + ": o cartão conta os dias de negócio");
			final Vaga tocha = vaga("minecraft:torch");
			palco.conferirIgual(tocha.porDia(), tocha.restam(), "e a parte do dia voltou inteira");
			clicar("vaga:minecraft:torch");
			palco.conferirIgual(dia, loja().dias(), "comprar carimba");
			if (dia == 3)
				palco.conferir(diz("comercio.virou_fregues"), "no terceiro dia ela avisa do desconto: " + loja().fala().getString());
			clicar("vaga:minecraft:torch");
			palco.conferirIgual(dia, loja().dias(), "uma vez por dia");
			if (dia == 4) {
				palco.conferir(loja().prateleira().stream().filter(v -> v.motivo() == Motivo.FREGUES).allMatch(v -> v.preco() == Math.round(v.cheio() * 0.9f)), "freguês paga dez por cento a menos");
				palco.conferir(loja().prateleira().stream().allMatch(v -> v.preco() < v.cheio()), "em tudo o que não tem desconto maior");
				parada();
				foto("fregues");
			}
			if (dia < 5)
				diaSeguinte();
		}
		palco.conferirIgual(10, vistas.size(), "em cinco dias as dez coisas que giram passaram pela prateleira");
		palco.conferirIgual(0, repetidas, "sem repetir nenhuma");
		fechar();
	}

	private void xepaEJanela() {
		papo(500);
		palco.comando("time set 9500");
		if (!abrir(Oficio.QUITUTES, "serra"))
			return;
		final Vaga caldo = vaga("galetocraft:caldo_de_cana");
		palco.conferir(caldo.motivo() == Motivo.XEPA && caldo.preco() * 2 == caldo.cheio(), "às três e meia a comida está pela metade: " + caldo);
		palco.conferir(vaga("galetocraft:pena_cafune").motivo() != Motivo.XEPA, "a pena não entra na xepa");
		parada();
		foto("xepa");
		palco.comando("time set 11100");
		palco.conferir(palco.esperarAte(60, () -> vaga("galetocraft:caldo_de_cana").motivo() != Motivo.XEPA), "às cinco acaba, com a tela aberta e tudo");
		palco.conferirIgual(Fato.MUDOU, fato(), "e a prateleira avisa que mudou");
		palco.comando("time set 15000");
		palco.conferir(palco.esperarAte(60, () -> !loja().aberta()), "às nove da noite ela fecha a porta e fica na janela");
		palco.esperar(20);
		foto("fechou_com_a_tela_aberta");
		fechar();
		abrir();
		palco.conferir(!loja().aberta() && diz("comercio.fechada."), "fechada, ela atende pela janela: " + loja().fala().getString());
		palco.conferir(loja().fala().getString().contains("5h30"), "e diz a hora em que abre");
		palco.conferir(loja().prateleira().stream().noneMatch(v -> v.motivo() == Motivo.OFERTA || v.motivo() == Motivo.XEPA), "sem oferta nem xepa a essa hora");
		final int antes = papo(), preco = vaga("galetocraft:rapadura").preco();
		clicar("vaga:galetocraft:rapadura");
		palco.conferir(papo() == antes - preco && fato() == Fato.COMPROU, "e vende pelo preço de sempre");
		fechar();
	}

	private void conserto() {
		papo(45);
		final ItemStack picareta = new ItemStack(Items.IRON_PICKAXE), espada = new ItemStack(Items.IRON_SWORD);
		picareta.setDamageValue(200);
		espada.setDamageValue(20);
		mochila(espada, picareta, new ItemStack(Items.IRON_AXE));
		if (!abrir(Oficio.FERRARIA, "praia"))
			return;
		palco.conferir(palco.noCliente(mc -> ((TelaLoja) mc.screen).testeToque("conserto:2") == null), "o machado novo não aparece no conserto");
		clicar("conserto:1");
		palco.conferirIgual(0, palco.noServidor(p -> p.getInventory().getItem(1).getDamageValue()), "a picareta fica nova");
		palco.conferirIgual(5, papo(), "por 10 Grãos o quarto de desgaste: quatro quartos, 40");
		foto("conserto");
		clicar("conserto:0");
		palco.conferirIgual(Fato.FALTOU_GRAO, fato(), "sem Grãos ela não conserta");
		palco.conferirIgual(20, palco.noServidor(p -> p.getInventory().getItem(0).getDamageValue()), "e a espada fica como estava");
		pedir(Acao.CONSERTAR, "", -1, 0);
		pedir(Acao.CONSERTAR, "", 9999, 0);
		palco.conferir(papo() == 5 && palco.tela().equals("TelaLoja"), "conserto do que não existe não faz nada, e a conversa continua");
		fechar();
	}

	/** Os lugares deste tipo que o jogador tem no mapa. */
	private List<Component> lugares(String tipo) {
		return palco.noServidor(p -> Lugares.de(p).stream().filter(l -> l.tipo().equals(tipo)).map(Lugares.Lugar::nome).toList());
	}

	/** Quantos recados sobre vila ele tem guardados (os outros assuntos têm o dia deles). */
	private static int recadosDeVila(Palco palco) {
		return palco.noServidor(p -> (int) Recados.de(p).stream().filter(r -> r.assunto() == Recados.Assunto.VILA).count());
	}

	/** Quem tem um trio e nunca viu uma vila fica sabendo da mais perto, uma vez só. */
	private void primeira() {
		final var antes = Noticias.guia;
		final Vila perto = new Vila(new BlockPos(-700, 64, 700), "fazenda", "vila", Component.literal("Curral da Lua"));
		Noticias.guia = (mundo, daqui, raio) -> perto;
		try {
			palco.fazerNoServidor(p -> {
				Comercio.testeEsquecer(p);
				Recados.testeEsquecer(p);
				AcessoVilas.achou(p, null);
			});
			palco.bando("taturico:12", "axococo:11");
			palco.esperar(230);
			palco.conferirIgual(List.of(), lugares("vila"), "com dois no Bando ninguém fala de vila");
			palco.bando("taturico:12", "axococo:11", "pirococo:10");
			palco.conferir(palco.esperarAte(230, () -> !lugares("vila").isEmpty()), "com o trio formado ele ouve falar da vila mais perto");
			palco.conferirIgual(List.of(perto.nome()), lugares("vila"), "ela está no mapa");
			final List<Recados.Recado> l = palco.noServidor(p -> Recados.de(p).stream().filter(r -> r.assunto() == Recados.Assunto.VILA).toList());
			palco.conferirIgual(1, l.size(), "e nos recados");
			palco.conferir(l.getFirst().assunto() == Recados.Assunto.VILA && l.getFirst().texto().getString().contains("Curral da Lua") && l.getFirst().onde().isPresent(), "com o nome e o lugar: " + l.getFirst().texto().getString());
			palco.esperar(230);
			palco.conferirIgual(1, recadosDeVila(palco), "uma vez só");
			palco.comando("tp @p -700 -60 700"); // passou por perto sem entrar, e foi embora
			palco.chegar();
			palco.conferirIgual(List.of(), lugares("vila"), "quem chega perto não precisa mais da notícia");
			palco.comando("tp @p 0 -60 0");
			palco.chegar();
			palco.esperar(230);
			palco.conferirIgual(1, recadosDeVila(palco), "quem passou por ela não ouve tudo de novo");
			palco.fazerNoServidor(p -> {
				Comercio.testeEsquecer(p);
				AcessoVilas.achou(p, perto.praca());
			});
			palco.esperar(230);
			palco.conferirIgual(1, recadosDeVila(palco), "quem já viu uma vila não ouve nada");
		} finally {
			Noticias.guia = antes;
			palco.fazerNoServidor(p -> {
				Comercio.testeEsquecer(p);
				Recados.testeEsquecer(p);
				AcessoVilas.achou(p, null);
			});
		}
	}

	private void noticias() {
		palco.fazerNoServidor(p -> p.setAttached(Descobertas.TIPO, new Descobertas(Map.of(), Map.of())));
		palco.comando("time add 24000");
		palco.comando("tp @p 60 -60 0");
		palco.chegar();
		palco.fazerNoServidor(p -> { // o Mestre acampa longe: o jogador ouve o berrante, mas não vê quem é
			final Vec3 aqui = p.position();
			p.teleportTo(0.5, -60, 3.5);
			final MinecraftServer s = p.level().getServer();
			s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p).withPosition(p.position()), "galetos mestre braseiro");
			p.teleportTo(aqui.x, aqui.y, aqui.z);
		});
		palco.conferirIgual(List.of(Textos.t("mapa.lugar.mestre.quem")), lugares("mestre"), "ele ouviu o berrante: a fogueira está no mapa, sem nome");
		papo(20);
		final var antes = Noticias.guia;
		final Vila perto = new Vila(new BlockPos(900, 64, 0), "serra", "vila", Component.literal("Alto do Sino"));
		Noticias.guia = (mundo, daqui, raio) -> daqui.closerThan(perto.praca(), raio + 200) ? perto : null;
		try {
			ela = palco.noServidor(p -> LojasCena.chamar(p, Oficio.BARBEARIA, 0, "serra", new BlockPos(20000 + vila * 100, 64, 0)));
			if (!abrir())
				return;
			palco.conferir(loja().servicos().stream().allMatch(s -> s.graos() == 0), "a primeira notícia do dia é de graça");
			clicar("noticia.galeto");
			palco.conferirIgual(Fato.OUVIU_NOTICIA, fato(), "ele conta onde mora um galeto que falta: " + loja().fala().getString());
			palco.conferirIgual(20, papo(), "de graça");
			palco.conferirIgual(1, palco.noServidor(p -> Descobertas.de(p).pistas().size()), "e a pista fica no Galetário");
			palco.conferir(loja().servicos().stream().allMatch(s -> s.graos() == 10), "as outras custam 10");
			clicar("noticia.vila");
			palco.conferirIgual(10, papo(), "a segunda cobra");
			palco.conferir(loja().fala().getString().contains("Alto do Sino"), "e conta da vila: " + loja().fala().getString());
			parada();
			foto("noticia_da_vila");
			clicar("noticia.mestre");
			palco.conferirIgual(0, papo(), "a terceira também");
			palco.conferirIgual(Fato.OUVIU_NOTICIA, fato(), "o Mestre acampado: " + loja().fala().getString());
			palco.conferirIgual(List.of(Textos.t("mapa.lugar.mestre", Mestres.nome("braseiro"))), lugares("mestre"), "e a fogueira ganhou nome no mapa");
			palco.conferirIgual(List.of(perto.nome()), lugares("vila"), "a vila virou lugar no mapa");
			papo(30);
			clicar("noticia.mestre");
			palco.conferirIgual(Fato.POR_HOJE_CHEGA, fato(), "de Mestre que ele já conhece não há notícia: " + loja().fala().getString());
			palco.conferirIgual(30, papo(), "e não cobra");
			clicar("noticia.vila");
			palco.conferirIgual(Fato.POR_HOJE_CHEGA, fato(), "sem vila nova ele diz que não sabe: " + loja().fala().getString());
			palco.conferirIgual(30, papo(), "nem por essa");
			palco.comando("tp @p 900 -60 0");
			palco.chegar();
			palco.conferirIgual(List.of(), lugares("vila"), "quem chega à vila não precisa mais da notícia");
		} finally {
			Noticias.guia = antes;
			fechar();
			palco.semNinguem();
		}
	}

	private void historias() {
		papo(0);
		capturadas(7);
		palco.comando("time set 8000");
		if (!abrir(Oficio.CORDEL, "sertao"))
			return;
		palco.conferirIgual(-125, loja().servicos().getFirst().graos(), "sete espécies novas, e ele ouve cinco de cada vez: paga 125");
		parada();
		foto("historias");
		clicar("historias");
		palco.conferirIgual(125, papo(), "contou cinco");
		palco.conferirIgual(Fato.CONTOU_HISTORIA, fato(), "ele gostou: " + loja().fala().getString());
		clicar("conversar");
		clicar("conversar");
		palco.conferir(palco.noCliente(mc -> ((TelaLoja) mc.screen).testeToque("historias") == null), "a mão dele cansou: por esta conversa, chega");
		fechar();
		abrir();
		clicar("historias");
		palco.conferirIgual(175, papo(), "na outra conversa, as duas que faltavam");
		fechar();
		abrir();
		palco.conferirIgual(0, loja().servicos().getFirst().graos(), "cada espécie vale uma vez só");
		capturadas(8);
		clicar("conversar");
		clicar("conversar");
		palco.conferirIgual(-25, loja().servicos().getFirst().graos(), "uma nova vale 25");
		fechar();
	}

	private void capturadas(int quantas) {
		palco.fazerNoServidor(p -> {
			final Map<String, Descobertas.Registro> m = new HashMap<>();
			for (int i = 1; i <= quantas; i++)
				m.put(DadosGaletocraft.get().especie(i).id(), new Descobertas.Registro(true, List.of(), List.of()));
			p.setAttached(Descobertas.TIPO, new Descobertas(m, Map.of()));
		});
	}

	private void trocas() {
		papo(100);
		for (Oficio o : List.of(Oficio.MASCATE, Oficio.REGATAO)) {
			chamar(o, "", false);
			if (!abrir())
				return;
			palco.conferirIgual(4, loja().prateleira().size(), o.id() + " traz quatro trocas");
			palco.conferir(loja().prateleira().stream().allMatch(Vaga::troca), "e não vende nada por Grão");
			palco.conferir(loja().prateleira().stream().map(v -> v.oque().id()).toList().containsAll(List.of("galetocraft:pena_teimosa", "galetocraft:pena_figurinha", "galetocraft:pena_primeira")),
					"traz a Teimosa, a Figurinha e a de Primeira");
			final Vaga v = vaga("galetocraft:pena_teimosa");
			clicar("vaga:galetocraft:pena_teimosa");
			palco.conferirIgual(Fato.FALTOU_COISA, fato(), "sem o que ele pede não há troca");
			mochila(new ItemStack(v.quer().item(), v.quer().quantos() + 3));
			parada();
			foto("troca_" + o.id());
			clicar("vaga:galetocraft:pena_teimosa");
			palco.conferirIgual(1, tem(v.oque().item()), "com " + v.quer() + ", a pena é dele");
			palco.conferirIgual(3, tem(v.quer().item()), "e só sai o que foi pedido");
			palco.conferirIgual(100, papo(), "o Papo não muda");
			palco.conferirIgual(0, vaga("galetocraft:pena_teimosa").restam(), "uma por dia");
			final Vaga cheia = vaga("galetocraft:pena_figurinha");
			palco.fazerNoServidor(p -> {
				for (int i = 0; i < Inventory.INVENTORY_SIZE; i++)
					p.getInventory().setItem(i, i == 20 ? new ItemStack(cheia.quer().item(), cheia.quer().quantos()) : new ItemStack(Items.DIRT, 64));
			});
			palco.esperar(3);
			clicar("vaga:galetocraft:pena_figurinha");
			palco.conferirIgual(1, tem(cheia.oque().item()), "com a mochila cheia, " + cheia.quer() + " abre lugar para a pena");
			viraODia(o);
			fechar();
			mochila();
		}
	}

	/** O dia vira com a tela aberta e o que ele pede muda: ninguém paga o que não viu. E quem já trocou em quatro dias continua a abrir a loja dele. */
	private void viraODia(Oficio o) {
		final String id = "galetocraft:pena_primeira";
		boolean mudou = false;
		int dias = 1; // o de hoje: já trocou
		for (; dias < 9 && (!mudou || dias < 4); dias++) {
			final Lote pedia = vaga(id).quer();
			mochila(DadosComercio.get().banca(o).trocas().stream().filter(t -> t.da().id().equals(id)).flatMap(t -> t.quer().stream())
					.flatMap(q -> Stream.of(new ItemStack(q.item(), q.quantos()), new ItemStack(q.item(), q.quantos()))).toArray(ItemStack[]::new));
			palco.esperarAte(40, () -> palco.noServidor(p -> p.level().getServer().getTickCount() % 20 == 1)); // a olhada que ele dá a cada segundo acabou de passar
			palco.fazerNoServidor(p -> p.level().setDayTime(p.level().getDayTime() + 24000));
			pedir(Acao.COMPRAR, id, 0, 0);
			final Vaga agora = vaga(id);
			if (!agora.quer().equals(pedia)) {
				mudou = true;
				palco.conferirIgual(0, tem(agora.oque().item()), "o dia virou com a tela aberta (de " + pedia + " para " + agora.quer() + "): ninguém paga o que não viu");
				palco.conferirIgual(2 * agora.quer().quantos(), tem(agora.quer().item()), "o que ele pede agora continua na mochila");
				clicar("vaga:" + id);
			}
			palco.conferirIgual(1, tem(agora.oque().item()), "e a troca que ele viu, dá para fazer");
		}
		palco.conferir(mudou, "em " + dias + " dias ele mudou de ideia");
		fechar();
		palco.conferir(abrir(), "quem já trocou em " + dias + " dias abre a loja como no primeiro");
	}

	private void bencao() {
		papo(10);
		palco.bando("taturico:12", "axococo:11");
		palco.comando("time add 24000");
		palco.fazerNoServidor(p -> {
			p.setHealth(6);
			p.getFoodData().setFoodLevel(4);
			p.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
			p.addEffect(new MobEffectInstance(MobEffects.SPEED, 600));
		});
		if (!abrir(Oficio.BENZEDEIRA, "rio"))
			return;
		clicar("bencao");
		palco.conferirIgual(Fato.BENZEU, fato(), "ela benze: " + loja().fala().getString());
		palco.esperar(10);
		foto("bencao");
		palco.conferir(palco.noServidor(p -> p.getHealth() == p.getMaxHealth() && p.getFoodData().getFoodLevel() == 20 && !p.hasEffect(MobEffects.POISON) && p.hasEffect(MobEffects.SPEED)),
				"cura, mata a fome, tira o que faz mal e deixa o que faz bem");
		palco.conferirIgual(10, papo(), "sem cobrar");
		final String palavra = loja().fala().getString();
		palco.conferir(palavra.contains("Taturico") || palavra.contains("Axococó"), "a palavra boa é para alguém do Bando");
		clicar("bencao");
		palco.conferirIgual(Fato.POR_HOJE_CHEGA, fato(), "uma vez por dia");
		palco.comando("effect clear @p");
		fechar();
	}

	private void punhado() {
		papo(45);
		if (!abrir(Oficio.BODEGA, "rio"))
			return;
		clicar("punhado");
		clicar("punhado");
		palco.conferirIgual(2, tem(ModItens.GRAOS), "tirar um punhado põe Grãos na mochila");
		palco.conferirIgual(25, papo(), "10 de cada vez");
		papo(5);
		clicar("punhado");
		palco.conferirIgual(2, tem(ModItens.GRAOS), "com menos de 10 não sai nada");
		fechar();
		palco.semNinguem();
		palco.fazerNoServidor(p -> p.getInventory().clearContent());
		palco.comando("item replace entity @p weapon.mainhand with galetocraft:graos 7");
		palco.esperar(4);
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.esperar(6);
		palco.conferirIgual(15, papo(), "usar um punhado guarda 10 no Papo");
		palco.contexto.getInput().holdKey(o -> o.keyShift);
		palco.esperar(3);
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.esperar(3);
		palco.contexto.getInput().releaseKey(o -> o.keyShift);
		palco.esperar(3);
		palco.conferirIgual(75, papo(), "agachado, a pilha toda");
		palco.conferirIgual(0, tem(ModItens.GRAOS), "e a mão fica vazia");
	}

	/** Pedidos inventados, como um cliente adulterado mandaria. */
	private void recusas() {
		papo(500);
		if (!abrir(Oficio.BODEGA, "fazenda"))
			return;
		pedir(Acao.COMPRAR, "minecraft:diamond", 0, 1);
		pedir(Acao.COMPRAR, "minecraft:torch", 0, 1);
		pedir(Acao.COMPRAR, "minecraft:torch", 0, -50);
		pedir(Acao.VENDER, "minecraft:diamond", 0, 0);
		pedir(Acao.CONSERTAR, "", -1, 10);
		pedir(Acao.CONSERTAR, "", 9999, 10);
		pedir(Acao.SERVICO, "bencao", 0, 0);
		pedir(Acao.SERVICO, "historias", 0, -9000);
		palco.conferir(papo() == 500 && palco.noServidor(p -> p.getInventory().isEmpty()), "pedido inventado não compra, não vende e não paga");
		final int cafe = vaga("galetocraft:cafe_coado").preco(); // o preço certo: de longe, só a distância pode dizer que não
		palco.conferirIgual("TelaLoja", palco.tela(), "e a conversa continua");
		palco.comando("tp @p 0.5 -60 40.5");
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("nenhuma")), "longe demais, a tela fecha sozinha");
		pedir(Acao.COMPRAR, "galetocraft:cafe_coado", 0, cafe);
		palco.conferirIgual(500, papo(), "e de longe não se compra");
		palco.conferirIgual("nenhuma", palco.tela(), "nem a tela volta");
	}

	private void pedir(Acao acao, String id, int vaga, int preco) {
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Comercio.Pedir(acao, id, vaga, preco)));
		palco.esperar(3);
	}

	/** Quem só mora ali não abre loja: conversa no balão. */
	private void rua() {
		chamar(Oficio.MORADOR, "fazenda", true);
		palco.fazerNoServidor(p -> Comercio.conversar(p, ela));
		palco.esperar(12);
		palco.conferir(palco.noServidor(p -> !ela.fala().getString().isEmpty()) && palco.tela().equals("nenhuma"), "morador fala no balão, sem tela: "
				+ palco.noServidor(p -> ela.fala().getString()));
		foto("morador");
		// a primeira do dia é da vida dela; a segunda já é a prosa de todo mundo
		final Function<ServerPlayer, String> chave = p -> ela.fala().getContents() instanceof TranslatableContents t ? t.getKey() : "";
		final int corpo = palco.noServidor(p -> ela.corpo());
		palco.fazerNoServidor(Comercio::testeEsquecer);
		palco.fazerNoServidor(p -> Comercio.conversar(p, ela));
		palco.conferir(palco.noServidor(chave::apply).startsWith("galetocraft.comercio.fala.gente.morador." + corpo + "."), "a primeira conversa do dia é da vida dela: " + palco.noServidor(chave::apply));
		palco.fazerNoServidor(p -> Comercio.conversar(p, ela));
		palco.conferir(!palco.noServidor(chave::apply).contains(".gente."), "a segunda já é outra prosa: " + palco.noServidor(chave::apply));
	}

	/** Toda fala cabe em três linhas do balão, nas duas línguas. */
	private void falas() {
		if (!abrir(Oficio.BODEGA, "fazenda"))
			return;
		for (String lingua : List.of("pt_br", "en_us")) {
			final JsonObject textos;
			try (InputStreamReader in = new InputStreamReader(ComercioCena.class.getResourceAsStream("/assets/galetocraft/lang/" + lingua + ".json"), StandardCharsets.UTF_8)) {
				textos = JsonParser.parseReader(in).getAsJsonObject();
			} catch (IOException e) {
				throw new AssertionError(e);
			}
			final Predicate<String> fala = k -> k.startsWith("galetocraft.comercio.") && !k.startsWith("galetocraft.comercio.tela.") && !k.startsWith("galetocraft.comercio.hora.")
					&& !k.startsWith("galetocraft.comercio.rumo.") && !k.startsWith("galetocraft.comercio.etiqueta.");
			final List<String> compridas = palco.noCliente(mc -> textos.keySet().stream().filter(fala)
					.filter(k -> ((TelaLoja) mc.screen).testeLinhas(Component.literal(textos.get(k).getAsString().replaceAll("%(\\d\\$)?s", "Quetzalcocó").replace("%%", "%"))) > 3).toList());
			palco.conferir(textos.keySet().stream().filter(fala).count() > 150, "há bastante o que dizer em " + lingua);
			palco.conferirIgual(List.of(), compridas, "toda fala cabe no balão em " + lingua);
		}
		fechar();
	}

	/** O Papo não se perde ao morrer. */
	private void morte() {
		papo(123);
		palco.comando("kill @p");
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> p.isDeadOrDying())), "caiu");
		palco.fazerNoCliente(mc -> mc.player.respawn());
		palco.conferir(palco.esperarComFolga(() -> palco.noServidor(p -> p.isAlive())), "voltou");
		palco.chegar();
		palco.conferirIgual(123, papo(), "quem cai na aventura volta com o Papo como estava");
		palco.conferir(palco.noCliente(mc -> Papo.de(mc.player) == 123), "e a tela dele também sabe");
	}
}
