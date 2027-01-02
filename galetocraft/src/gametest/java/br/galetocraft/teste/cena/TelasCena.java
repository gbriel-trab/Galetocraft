package br.galetocraft.teste.cena;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.mojang.blaze3d.platform.InputConstants;
import br.galetocraft.balanca.AcessoRecordes;
import br.galetocraft.balanca.Balanca;
import br.galetocraft.balanca.BalancaBlock;
import br.galetocraft.balanca.BalancaMemoria;
import br.galetocraft.balanca.Recordes;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.QuadrosDasAlas;
import br.galetocraft.casa.ColoFichas;
import br.galetocraft.casa.Moradores;
import br.galetocraft.chefe.AcessoVelho;
import br.galetocraft.chefe.DeTodos;
import br.galetocraft.chefe.Ruinas;
import br.galetocraft.chefe.VelhoDoFim;
import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.tela.*;
import br.galetocraft.client.tela.TelaAchado;
import br.galetocraft.client.tela.TelaAlbum;
import br.galetocraft.client.tela.TelaConversa;
import br.galetocraft.client.tela.TelaDaCasa;
import br.galetocraft.client.tela.TelaMapa;
import br.galetocraft.client.tela.TelaMesa;
import br.galetocraft.client.tela.TelaPrancheta;
import br.galetocraft.client.tela.TelaQuadro;
import br.galetocraft.client.tela.TelaRetratista;
import br.galetocraft.client.tela.TelaTrio;
import br.galetocraft.client.tela.TelaTurma;
import br.galetocraft.client.tela.TelaBatizar;
import br.galetocraft.client.tela.TelaMarco;
import br.galetocraft.client.tela.TelaViagem;
import br.galetocraft.casa.AcessoPoleiro;
import br.galetocraft.casa.Jornadas;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.regiao.Andancas;
import br.galetocraft.regiao.MarcoBlock;
import br.galetocraft.client.tela.TelaVelho;
import br.galetocraft.comercio.Comercio;
import br.galetocraft.corrida.Corrida;
import br.galetocraft.corrida.Pista;
import br.galetocraft.corrida.Porteira;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.desafio.Bilhete;
import br.galetocraft.desafio.Copa;
import br.galetocraft.desafio.Escada;
import br.galetocraft.desafio.Espantalhos;
import br.galetocraft.desafio.Ficha;
import br.galetocraft.estreia.Estreia;
import br.galetocraft.evento.Canto;
import br.galetocraft.evento.CantoRegras;
import br.galetocraft.evento.Trio;
import br.galetocraft.foto.AcessoAlbum;
import br.galetocraft.foto.Album;
import br.galetocraft.foto.Cena;
import br.galetocraft.foto.Estudio;
import br.galetocraft.foto.Foto;
import br.galetocraft.foto.MaquinaBlock;
import br.galetocraft.foto.PanoBlock;
import br.galetocraft.foto.PanoMemoria;
import br.galetocraft.foto.Pose;
import br.galetocraft.galista.Aparencia;
import br.galetocraft.galista.GalistaEntity;
import br.galetocraft.galista.Galistas;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.guia.Guia;
import br.galetocraft.guia.Passo;
import br.galetocraft.jogador.Recados;
import br.galetocraft.lacos.LugaresDoMato;
import br.galetocraft.lacos.LugaresDoMato.Reduto;
import br.galetocraft.lacos.LugaresDoMato.Solto;
import br.galetocraft.lacos.Redutos;
import br.galetocraft.lacos.Troca;
import br.galetocraft.mapa.Notas;
import br.galetocraft.mestre.Cadeiras;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mestre.Motes;
import br.galetocraft.mestre.NoiteDosMestres;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.rasgado.AcessoRasgado;
import br.galetocraft.rasgado.Mesa;
import br.galetocraft.rasgado.Rascunho;
import br.galetocraft.rasgado.Rasgado;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModEntidades;
import br.galetocraft.registro.ModItens;
import br.galetocraft.client.tela.TelaNinho;
import br.galetocraft.client.tela.TelaLinhagem;
import br.galetocraft.captura.Familia;
import br.galetocraft.captura.Linhagem;
import br.galetocraft.captura.Assinatura;
import br.galetocraft.captura.Memoria;
import br.galetocraft.galo.Individuo;
import br.galetocraft.ninho.Ninhada;
import br.galetocraft.rinha.Facanha;
import br.galetocraft.rinha.Mote;
import br.galetocraft.rinha.Plano;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.base.PostosDaBase;
import br.galetocraft.trabalho.obra.Encaixe;
import br.galetocraft.trabalho.obra.Livro;
import br.galetocraft.trabalho.obra.ObraNaTela;
import br.galetocraft.trabalho.obra.Plantas;
import br.galetocraft.vila.AcessoAprendiz;
import br.galetocraft.vila.AcessoQuadro;
import br.galetocraft.vila.Aprendizes;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.Povos;
import br.galetocraft.vila.Quadro;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Abre todas as telas do mod (menos a da Rinha), nas duas línguas e na menor janela em que elas cabem, e anda por cada uma sem o
 * mouse: o Tab para em tudo o que se toca ou se lê, as quatro setas chegam aos mesmos lugares, e nada sai da janela, nem a dica.
 * Depois, os costumes que valem em todas: a seta na beira de uma lista, a caixa de escrever, o Shift, o Plantel sem mouse.
 * <p>
 * GALETO_TELAS=mestre,troca… abre só estas (e "costumes", a segunda parte); GALETO_LINGUA=pt (ou en) fica só nesta língua.
 */
public final class TelasCena implements CenaNoJogo {
	/** GALETO_JANELA=1920,3 abre as telas de gente, do livro e da base numa janela desta largura, com a interface neste tamanho. */
	private static final String JANELA = System.getenv().getOrDefault("GALETO_JANELA", "");
	private static final List<String> SO = List.of(System.getenv().getOrDefault("GALETO_TELAS", "").split(","));
	/** GALETO_ESPECIE=alectarion,corveu…: a página no Galetário e a ficha de cada um destes também. */
	private static final List<String> ELES = List.of(System.getenv().getOrDefault("GALETO_ESPECIE", "").split(",")).stream().filter(e -> !e.isEmpty()).toList();
	private static final int[] SETAS = { InputConstants.KEY_DOWN, InputConstants.KEY_UP, InputConstants.KEY_LEFT, InputConstants.KEY_RIGHT };
	private static final BlockPos POLEIRO = new BlockPos(-3, -60, 2), PERTO = new BlockPos(1, -60, 1), PRANCHETA = new BlockPos(2, -60, 2), NINHO = new BlockPos(-1, -60, 3), MARCO = new BlockPos(-8, -60, 4);
	private static final Map<String, BlockPos> POSTOS = new TreeMap<>(Map.of("pedreira", new BlockPos(6, -60, 2), "toco", new BlockPos(3, -60, 1), "fole", new BlockPos(-6, -60, 5),
			"dinamo", new BlockPos(-3, -60, 6), "estaca", new BlockPos(0, -60, 6), "cocho", new BlockPos(-6, -60, 1)));
	private Palco palco;
	private String lingua;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		palco.chegar();
		palco.acordar(16);
		encher();
		if (!JANELA.isEmpty())
			janela(Integer.parseInt(JANELA.split(",")[0]), Integer.parseInt(JANELA.split(",")[1]));
		for (String l : List.of(System.getenv().getOrDefault("GALETO_LINGUA", "pt,en").split(","))) {
			lingua = l;
			final String antes = palco.lingua(l.equals("pt") ? "pt_br" : "en_us");
			gente();
			doJogador();
			doLivro();
			daPrancheta();
			daBase();
			deConversa();
			palco.lingua(antes);
		}
		if (!JANELA.isEmpty())
			janela(854, 0);
		if (querem("costumes"))
			costumes();
		if (querem("orelhas"))
			orelhas();
		if (querem("janelinha"))
			janelinha();
		palco.conferirIgual(java.util.Set.of(), palco.noCliente(mc -> java.util.Set.copyOf(TelaBase.TESTE_APERTADOS)), "todo texto cabe no botão dele");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("setblock -3 -60 2 air");
		palco.comando("clear @p");
		palco.fazerNoServidor(p -> {
			p.removeAttached(Descobertas.TIPO);
			p.removeAttached(QuadrosDasAlas.TIPO);
			p.removeAttached(Plumas.TIPO);
			p.setAttached(Moradores.TIPO, Map.of());
			Redutos.testeGuardar(p, LugaresDoMato.NENHUM);
			Recados.testeEsquecer(p);
			p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		});
		palco.limpar();
	}

	/** A janela desta largura (16 por 9), com a interface deste tamanho (0 = automático). */
	private void janela(int larga, int escala) {
		palco.contexto.getInput().resizeWindow(larga, larga == 854 ? 480 : larga * 9 / 16);
		palco.fazerNoCliente(mc -> {
			mc.options.guiScale().set(escala);
			mc.resizeDisplay();
		});
	}

	private static boolean querem(String nome) {
		return SO.get(0).isEmpty() || SO.contains(nome);
	}

	// ---------------------------------------------------------------- o jogador que tem de tudo

	private void encher() {
		palco.conferir(palco.noServidor(p -> PoleiroCena.por(p, POLEIRO)), "o poleiro é dele");
		palco.fazerNoServidor(p -> {
			EquipeTreinador eq = new EquipeTreinador(List.of(), List.of(), true, true);
			for (int volta = 0; volta < 2; volta++)
				for (Especie e : DadosGaletocraft.get().especies())
					eq = eq.comCapturado(Palco.galeto(e.id() + ":" + (8 + (e.numero() * 7 + volta * 13) % 60), p.getRandom()));
			final Guardado um = eq.equipe().get(0);
			eq = eq.mudar(um.id(), g -> g.comMemoria(g.memoria().comApelido("#teimoso")).comAgrado(ItemDeRinha.CHAPEU_DE_PALHA));
			EquipeTreinador.gravar(p, eq);
			p.setAttached(Descobertas.TIPO, Descobertas.VAZIA);
			for (Especie e : DadosGaletocraft.get().especies())
				if (e.lugar() <= 14 || ELES.contains(e.id()))
					Descobertas.capturar(p, e, um.individuo());
				else if (e.lugar() <= 19)
					Descobertas.encontrar(p, e);
			p.setAttached(Plumas.TIPO, Plumas.MESTRES.subList(0, 3));
			for (Guardado g : eq.equipe().subList(0, 2))
				Moradores.atender(p, new Moradores.Morar(POLEIRO, g.id(), true));
			Redutos.testeGuardar(p, new LugaresDoMato(List.of(solto("taturico", 0), solto("taturico", 4), solto("taturico", 8), solto("taturico", 900)),
					List.of(reduto("taturico", 900, "mangrove_swamp"), reduto("taturico", -700, "dark_forest"), reduto("morcegalo", 2000, "dripstone_caves"),
							reduto("faiscoco", 3000, "forest"), reduto("espinhoco", 4000, "desert"))));
			for (Recados.Assunto a : Recados.Assunto.values())
				Recados.guardar(p, a, Component.literal("Um recado de teste sobre " + a.id()), a.ordinal() % 3 == 0 ? new BlockPos(60, -60, a.ordinal()) : null);
		});
		palco.esperar(10);
	}

	private static Solto solto(String especie, int x) {
		return new Solto(especie, "minecraft:overworld", new BlockPos(x, 70, 0), "minecraft:savanna");
	}

	private static Reduto reduto(String especie, int x, String bioma) {
		return new Reduto(especie, "minecraft:overworld", new BlockPos(x, 70, 0), "minecraft:" + bioma, 0);
	}

	/** Dois Mestres e um galista, parados perto do jogador. */
	private void gente() {
		palco.semNinguem();
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.fazerNoServidor(p -> {
			for (String slug : List.of("mare", "terreiro")) {
				final MestreEntity m = ModEntidades.MESTRE.create(p.level(), EntitySpawnReason.COMMAND);
				m.definir(slug, 2);
				m.setNoAi(true);
				m.snapTo(slug.equals("mare") ? 0.5 : -3.5, -60, 5, 180, 0);
				p.level().addFreshEntity(m);
			}
			GalistaCena.boneco(p, Aparencia.VAQUEIRO, new Vec3(3.5, -60, 5), 180);
		});
		palco.esperar(5);
	}

	private <T extends Entity> int perto(Class<T> quem, Predicate<T> qual) {
		return palco.noCliente(mc -> mc.level.getEntitiesOfClass(quem, mc.player.getBoundingBox().inflate(9), qual).get(0).getId());
	}

	private static Guardado meu(Minecraft mc, int i) {
		return EquipeTreinador.de(mc.player).todos().get(i);
	}

	private static List<Ficha> trio(Minecraft mc) {
		return IntStream.of(6, 9, 13).mapToObj(i -> Ficha.de(meu(mc, i))).toList();
	}

	// ---------------------------------------------------------------- as telas

	private void doJogador() {
		tela("inicial", TelaInicial::new, t -> ((TelaInicial) t).escolher("cocorrego"));
		tela("bando", () -> new TelaEquipe());
		tela("bando_item", () -> new TelaEquipe(true));
		tela("roda", () -> new br.galetocraft.client.tela.TelaRoda(false));
		tela("plantel", () -> new TelaCaixa(null));
		tela("caixa_capa", () -> new br.galetocraft.client.tela.TelaCapa(null, 0));
		palco.fazerNoServidor(p -> br.galetocraft.captura.Capas.testeGuardar(p, List.of(new br.galetocraft.captura.Capas.Capa(0, "Meus Campeões", "mar_quente"))));
		palco.esperar(3);
		tela("plantel_paisagem", () -> new TelaCaixa(null));
		palco.fazerNoServidor(p -> br.galetocraft.captura.Capas.testeGuardar(p, List.of()));
		tela("ficha", mc -> new TelaGaleto(null, meu(mc, 0)));
		tela("golpes", mc -> new TelaGolpes(null, meu(mc, 0)));
		tela("compadres", mc -> new TelaCompadres(null, meu(mc, 0).id()));
		tela("soltar", mc -> new TelaSoltar(null, meu(mc, 7)));
		tela("redutos", TelaRedutos::new);
		tela("sons", () -> new TelaSons(null));
		tela("sons_mapa", () -> new TelaSons(null, TelaSons.Parte.MAPA));
		tela("sons_ajuda", () -> new TelaSons(null, TelaSons.Parte.AJUDA));
		tela("sons_mundo", () -> new TelaSons(null, TelaSons.Parte.MUNDO));
		tela("guia", () -> new TelaGaletario(0));
		tela("area", () -> new TelaArea(POSTOS.get("estaca")));
		tela("guia_area", () -> TelaGaletario.noPasso(Passo.AREA));
		tela("guia_caixa", () -> TelaGaletario.noPasso(Passo.GUARDAR));
		tela("renomear", mc -> new br.galetocraft.client.tela.TelaRenomear(null, meu(mc, 0)));
		tela("nome", mc -> new TelaNome(meu(mc, 3), Facanha.VOLTA_POR_CIMA, true));
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemDeRinha.GUIZO.item())));
		palco.esperar(3);
		tela("adereco", mc -> new TelaAgrado(InteractionHand.MAIN_HAND, mc.player.getMainHandItem()));
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItens.RACAO_DE_TREINO, 3)));
		palco.esperar(3);
		tela("racao", mc -> new TelaAgrado(InteractionHand.MAIN_HAND, mc.player.getMainHandItem()));
		for (var item : List.of(ModItens.ESPIGA_GRANDE, ModItens.BANHO_DE_FOLHAS, ModItens.PURPURINA)) {
			palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2)));
			palco.esperar(3);
			tela(br.galetocraft.itens.Itens.id(new ItemStack(item)), mc -> new TelaAgrado(InteractionHand.MAIN_HAND, mc.player.getMainHandItem()));
		}
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, br.galetocraft.chefe.BauDoChefe.com(2, "cocorvolt", net.minecraft.util.RandomSource.create(1))));
		palco.esperar(3);
		tela("bau", mc -> new br.galetocraft.client.tela.TelaBau(InteractionHand.MAIN_HAND, mc.player.getMainHandItem()),
				t -> palco.esperarAte(60, () -> palco.noCliente(mc -> ((br.galetocraft.client.tela.TelaBau) t).testePronta())));
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
		tela("mapa", TelaMapa::new);
		tela("nota", () -> new TelaNota(null, new Notas.Nota(Level.OVERWORLD, new BlockPos(10, -60, 10), "Pântano", 2), true));
	}

	/** As folhas do álbum, na ordem. */
	private static final List<String> FOLHAS = List.of("retratos", "retratos2", "cenas", "rolo");

	private void doLivro() {
		tela("livro_comeco", () -> new TelaGaletario(0), t -> ((TelaGaletario) t).testeVerAgora());
		tela("livro_elementos", () -> new TelaGaletario(0), t -> ((TelaGaletario) t).testeVerElementos());
		for (int i = 0; i < palco.noCliente(mc -> TelaGaletario.testeFolha()[1]); i++) {
			final int folha = i;
			tela("livro_especies" + (i == 0 ? "" : i + 1), () -> new TelaGaletario(1), t -> TelaGaletario.testeFolha(folha));
		}
		palco.fazerNoCliente(mc -> TelaGaletario.testeFolha(0));
		tela("livro_golpes", () -> new TelaGaletario(2), t -> ((TelaGaletario) t).selecionarGolpe("G067"));
		tela("livro_plumas", () -> new TelaGaletario(3));
		plumas(Plumas.MESTRES.size());
		tela("livro_mestres", () -> new TelaGaletario(3));
		plumas(3);
		for (int i = 0; i < 4; i++) {
			final int lista = i;
			tela("especie" + i, () -> new TelaEspecie(null, DadosGaletocraft.get().especie("taturico")), t -> ((TelaEspecie) t).abrirLista(lista));
		}
		for (String e : ELES) {
			for (int i = 0; i < 4; i++) {
				final int lista = i;
				tela(e + "_especie" + i, () -> new TelaEspecie(null, DadosGaletocraft.get().especie(e)), t -> ((TelaEspecie) t).abrirLista(lista));
			}
			tela(e + "_ficha", mc -> new TelaGaleto(null, EquipeTreinador.de(mc.player).todos().stream().filter(g -> g.especie().equals(e)).findFirst().orElseThrow()));
			tela(e + "_golpes", mc -> new TelaGolpes(null, EquipeTreinador.de(mc.player).todos().stream().filter(g -> g.especie().equals(e)).findFirst().orElseThrow()));
		}
		if (querem("parado")) { // depois da entrada dele, o galeto tem de caber inteiro no quadro, na janela pequena e na grande
			final int vezes = ELES.size() > 6 ? 1 : 3;
			for (int larga : new int[] { 854, 1920 }) {
				palco.contexto.getInput().resizeWindow(larga, larga * 9 / 16);
				for (String e : ELES) {
					palco.fazerNoCliente(mc -> mc.setScreen(new TelaEspecie(null, DadosGaletocraft.get().especie(e))));
					if (larga == 854)
						palco.esperar(e.equals("nidharok") ? 130 : 20); // ele sai do chão devagar
					for (int i = 0; i < vezes; i++) {
						palco.esperar(20);
						palco.foto(lingua + "_" + e + "_parado_" + larga + "_" + i);
					}
				}
			}
			palco.contexto.getInput().resizeWindow(854, 480);
		}
		if (SO.contains("rostos")) { // o rosto de cada um não pode sair do retrato, faça ele o que fizer
			palco.contexto.getInput().resizeWindow(1920, 1080);
			palco.fazerNoCliente(mc -> mc.setScreen(new Rostos()));
			for (int i = 0; i < 10; i++) {
				palco.foto("rostos_" + i);
				palco.esperar(70);
			}
			palco.contexto.getInput().resizeWindow(854, 480);
		}
		tela("caderneta", TelaCaderneta::new);
		tela("recados", TelaRecados::new);
		palco.fazerNoServidor(p -> br.galetocraft.regiao.Andancas.testeGuardar(p, java.util.Set.of("minecraft:plains", "minecraft:cherry_grove", "minecraft:flower_forest", "minecraft:swamp", "minecraft:savanna", "minecraft:lush_caves")));
		palco.esperar(3);
		tela("atlas", () -> new br.galetocraft.client.tela.TelaAtlas());
		tela("atlas_bosque", () -> new br.galetocraft.client.tela.TelaAtlas(br.galetocraft.regiao.Regioes.de("bosque")));
		palco.fazerNoServidor(p -> br.galetocraft.regiao.Andancas.testeGuardar(p, java.util.Set.of()));
		tela("cartela", TelaCartela::new);
		tela("alas", TelaAlas::new);
		final int maior = palco.noCliente(mc -> {
			final var alas = br.galetocraft.captura.QuadrosDasAlas.alas();
			return alas.indexOf(alas.stream().max(java.util.Comparator.comparingInt(a -> a.turma().size())).orElseThrow());
		});
		palco.fazerNoCliente(mc -> TelaAlas.testeEscolher(maior));
		tela("alas_cheia", TelaAlas::new);
		palco.fazerNoCliente(mc -> TelaAlas.testeEscolher(0));
		tela("estandarte", TelaEstandarte::new);
	}

	/** O Livro de Plantas, a prancheta sem obra e a prancheta com uma casa pela metade. */
	private void daPrancheta() {
		tela("plantas", () -> TelaPrancheta.livro());
		palco.fazerNoServidor(p -> List.of("cocorak", "cabacoco", "quetzalcoco").forEach(e -> Livro.ganharEstatua(p, e)));
		palco.esperar(3);
		tela("estatuas", mc -> {
			TelaPrancheta.testeEscolher(Plantas.estatua("cocorak"), "");
			return TelaPrancheta.livro();
		});
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.fazerNoServidor(p -> {
			final ItemStack item = new ItemStack(PostosDaBase.PRANCHETA);
			p.setItemInHand(InteractionHand.MAIN_HAND, item);
			p.gameMode.useItemOn(p, p.level(), item, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atBottomCenterOf(PRANCHETA), Direction.UP, PRANCHETA.below(), false));
			p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			Livro.aprender(p, new Plantas.Qual("praia/rede", "0d"));
		});
		tela("prancheta", TelaPrancheta.class, this::abrirPrancheta);
		palco.fazerNoServidor(p -> ObraNaTela.atender(p, new ObraNaTela.Pedido(PRANCHETA, ObraNaTela.Acao.COMECAR,
				Optional.of(ObraNaTela.Lugar.de(new Encaixe(Plantas.ler("base/abrigo", ""), new BlockPos(8, -61, 8), Rotation.NONE))))));
		palco.esperar(12);
		tela("prancheta_obra", TelaPrancheta.class, this::abrirPrancheta);
		palco.comando("setblock " + PRANCHETA.getX() + " -60 " + PRANCHETA.getZ() + " air");
		palco.fazerNoServidor(Livro::testeEsquecer);
	}

	/** A aba da base no poleiro, e a tela de cada posto: com gente, sem ninguém, e com o que ele junta. */
	private void daBase() {
		if (Stream.concat(Stream.of("base", "viagem", "viagem_fora", "batizar", "marco"), POSTOS.keySet().stream().map(n -> "posto_" + n)).noneMatch(TelasCena::querem))
			return;
		// quem mora no poleiro passeia por ali: com alguém em cima do lugar, o Minecraft não deixa pôr o bloco
		palco.fazerNoServidor(p -> Palco.galetos(p).stream().filter(g -> POSTOS.values().stream().anyMatch(o -> o.distToCenterSqr(g.position()) < 6))
				.forEach(g -> g.snapTo(0.5, -60, -6.5)));
		POSTOS.forEach((nome, onde) -> palco.conferir(palco.noServidor(p -> PostosCena.por(p, PostosCena.bloco(nome), onde, 0)), lingua + ": " + nome + " no lugar"));
		palco.esperar(60); // a turma se arruma sozinha
		palco.fazerNoServidor(p -> p.setPos(0.5, -60, 3.5));
		tela("base", mc -> new TelaTurma(new Moradores.Abrir(POLEIRO, true, "", List.of())), x -> palco.esperar(20));
		// o recanto, a viagem e o nome do terreiro
		palco.fazerNoServidor(p -> Andancas.testeGuardar(p, Set.of("minecraft:plains", "minecraft:cherry_grove", "minecraft:swamp", "minecraft:savanna", "minecraft:lush_caves")));
		palco.conferir(palco.noServidor(p -> PostosCena.por(p, MarcoBlock.MARCO, MARCO, 0)), lingua + ": o marco no lugar");
		for (int i = 0; i < 6; i++)
			palco.comando("setblock " + (MARCO.getX() - 2) + " " + (-60 + i % 3) + " " + (MARCO.getZ() + i / 3) + " oak_log");
		palco.esperar(60);
		palco.fazerNoServidor(p -> p.teleportTo(-5.5, -60, 6.5)); // de longe, a tela do marco se fecha
		palco.esperar(10);
		tela("marco", mc -> new TelaMarco(MARCO), x -> palco.esperar(5));
		palco.fazerNoServidor(p -> p.teleportTo(0.5, -60, 3.5));
		palco.esperar(10);
		tela("batizar", mc -> new TelaBatizar(null, POLEIRO));
		final Moradores.Abrir dele = new Moradores.Abrir(POLEIRO, true, "", List.of());
		tela("viagem", mc -> new TelaViagem(dele));
		palco.fazerNoServidor(p -> Jornadas.partir(p, new Jornadas.Partir(POLEIRO, "bosque", Jornadas.livres(p).stream().limit(3).map(Guardado::id).toList())));
		palco.esperar(5);
		tela("viagem_fora", mc -> new TelaViagem(dele));
		palco.comando("fill " + (MARCO.getX() - 2) + " -60 " + MARCO.getZ() + " " + MARCO.getX() + " -58 " + (MARCO.getZ() + 1) + " air");
		palco.fazerNoServidor(p -> {
			Andancas.testeGuardar(p, Set.of());
			if (p.level().getBlockEntity(POLEIRO) instanceof PoleiroMemoria casa)
				AcessoPoleiro.semJornada(casa);
		});
		POSTOS.forEach((nome, onde) -> tela("posto_" + nome, TelaDaCasa.class, () -> palco.fazerNoServidor(p -> p.gameMode.useItemOn(p, p.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(onde), Direction.SOUTH, onde, false)))));
		palco.fazerNoServidor(p -> p.closeContainer());
		palco.esperar(5); // o aviso de fechar ainda está a caminho: sem isto, ele fecha a tela seguinte
		POSTOS.values().forEach(onde -> palco.comando("setblock " + onde.getX() + " " + onde.getY() + " " + onde.getZ() + " air"));
		palco.comando("kill @e[type=item]");
	}

	private void abrirPrancheta() {
		palco.fazerNoServidor(p -> p.gameMode.useItemOn(p, p.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(PRANCHETA), Direction.NORTH, PRANCHETA, false)));
	}

	private void plumas(int n) {
		palco.fazerNoServidor(p -> p.setAttached(Plumas.TIPO, List.copyOf(Plumas.MESTRES.subList(0, n))));
		palco.esperar(3);
	}

	/** O ninho vazio, para escolher o casal; com o ovo; e a árvore de quem saiu de um. */
	private void ninho() {
		palco.comando("setblock " + NINHO.getX() + " " + NINHO.getY() + " " + NINHO.getZ() + " galetocraft:ninho_de_choco");
		palco.esperar(3);
		final EquipeTreinador.Guardado[] casal = palco.noServidor(p -> {
			Ninhada.testeEsvaziar(p);
			return new EquipeTreinador.Guardado[] { NinhoCena.galeto(p, "axococo:24", Individuo.Sexo.FEMEA).comMemoria(Memoria.NOVA.comApelido("Zé Trovão do Alto da Serra")),
					NinhoCena.galeto(p, "taturico:31", Individuo.Sexo.MACHO) };
		});
		tela("ninho", () -> new TelaNinho(NINHO));
		palco.fazerNoServidor(p -> Ninhada.testePor(p, NINHO, casal[0], casal[1]));
		palco.esperar(3);
		tela("ninho_ovo", () -> new TelaNinho(NINHO));
		tela("linhagem", mc -> {
			final Linhagem dosPais = filho(casal[0], casal[1], List.of(), "");
			// com outro número, para a tela não procurar no Bando o que está sendo mostrado
			return new TelaLinhagem(null, new EquipeTreinador.Guardado(java.util.UUID.randomUUID(), meu(mc, 0).especie(), meu(mc, 0).individuo()).comLinhagem(filho(casal[0].comLinhagem(dosPais), casal[1].comLinhagem(dosPais), List.of(new Linhagem.Puxou(2, true), new Linhagem.Puxou(4, false)),
					Assinatura.de(meu(mc, 1))).comGemeo(meu(mc, 2).id(), Assinatura.de(meu(mc, 2)))));
		});
		tela("familia", mc -> new TelaFamilia(null, meu(mc, 0).comLinhagem(filho(casal[0], casal[1], List.of(), "")), true));
		tela("familia_prontos", mc -> new TelaFamilia(null, meu(mc, 0).comLinhagem(filho(casal[0], casal[1], List.of(), "")), false));
		palco.fazerNoServidor(Ninhada::testeEsvaziar);
		palco.comando("setblock " + NINHO.getX() + " " + NINHO.getY() + " " + NINHO.getZ() + " air");
	}

	/** A Linhagem de um filho deste casal, com tudo o que ela pode ter. */
	private static Linhagem filho(EquipeTreinador.Guardado mae, EquipeTreinador.Guardado pai, List<Linhagem.Puxou> puxou, String padrinho) {
		return new Linhagem(Linhagem.arvore(mae, pai), List.of(mae.id(), pai.id()), padrinho, puxou, java.util.Optional.empty(), "mestre|faisca", "Zeca", new Familia("#trovoada", 3));
	}

	private void deConversa() {
		final int mestre = perto(MestreEntity.class, m -> m.slug().equals("mare")), doTerreiro = perto(MestreEntity.class, m -> m.slug().equals("terreiro"));
		final int galista = perto(GalistaEntity.class, g -> true);
		tela("mestre", () -> new TelaMestre(new Mestres.Abrir(mestre, "mare", 2, 2)));
		tela("mestre_golpe", () -> new TelaMestre(new Mestres.Abrir(doTerreiro, "terreiro", 2, 0)),
				t -> tocar("golpe." + palco.noCliente(mc -> ((TelaMestre) t).primeiroGolpe(meu(mc, 0).id()))));
		tela("cadeira", mc -> new TelaCadeira(new Cadeiras.Abrir(mestre, "mare", 3, Motes.daNoite(5, "mare", 3).stream().map(Mote::id).toList(), "ELETRICO", false, true)));
		tela("noite", () -> new TelaNoite(new NoiteDosMestres.Escolher(mestre, 1, List.of("sirenoco", "axococo", "cocorrego"))));
		tela("galista", () -> TelaConversa.galista(galista, List.of(new Galistas.Galeto("salambrasa", 11), new Galistas.Galeto("espinhoco", 12))));
		tela("poleiro", () -> new TelaPoleiro(new Moradores.Abrir(POLEIRO, true, "", List.of())));
		ninho();
		tela("poleiro_visita", () -> new TelaPoleiro(new Moradores.Abrir(POLEIRO, false, "Bia_do_Terreiro9", List.of(
				new Moradores.Visto("taturico", 12, false, Component.literal("Taturico")), new Moradores.Visto("vagalo", 31, true, Component.literal("Vagalo"))))));
		tela("escada", mc -> new TelaEscada(new Escada.Abrir(PERTO, 11, 14, trio(mc), List.of(new Escada.Recorde("Bia_do_Terreiro9", 17), new Escada.Recorde("Tonho", 13),
				new Escada.Recorde("MariaBonita", 11), new Escada.Recorde("Zeca", 10)))));
		tela("espantalho", mc -> new TelaEspantalho(espantalho(mc, true)), t -> tocar("aba0"));
		tela("espantalho_papeis", mc -> new TelaEspantalho(espantalho(mc, true)));
		tela("espantalho_visita", mc -> new TelaEspantalho(espantalho(mc, false)));
		tela("convite", TelaConvite.class, () -> mandar(new Estreia.Convite(true, "taturico")));
		mandar(new Estreia.Convite(false, ""));
		tela("troca", TelaTroca.class, () -> palco.fazerNoServidor(p -> {
			final List<Guardado> todos = EquipeTreinador.de(p).todos();
			ServerPlayNetworking.send(p, new Troca.Estado(Troca.Fase.ESCOLHENDO, p.getId(), "Bia_do_Terreiro9", Optional.of(todos.get(8)), Optional.of(todos.get(22)), true));
		}));
		mandar(new Troca.Estado(Troca.Fase.ACABOU, 0, "", Optional.empty(), Optional.empty(), false));
		tela("loja", TelaLoja.class, () -> palco.fazerNoServidor(p -> Comercio.conversar(p, LojasCena.chamar(p, Oficio.values()[0], 0, "fazenda", null))));
		tela("quadro", TelaQuadro.class, () -> palco.fazerNoServidor(p -> ServerPlayNetworking.send(p, AcessoQuadro.deMentira(p, PERTO, "forno", "balanca", "encomenda"))));
		tela("quadro_trabalho", TelaQuadro.class, () -> palco.fazerNoServidor(p -> ServerPlayNetworking.send(p, AcessoQuadro.deMentira(p, PERTO, "sino", "toras", "berco"))));
		tela("quadro_revoada", TelaQuadro.class, () -> palco.fazerNoServidor(p -> ServerPlayNetworking.send(p,
				AcessoQuadro.deMentira(p, PERTO, Textos.t("quadro.aviso.revoada.amanha", DadosGaletocraft.get().especie("mariposoco").nome()), "sino", "forno", "encomenda"))));
		tela("quadro_canto", TelaQuadro.class, () -> palco.fazerNoServidor(p -> ServerPlayNetworking.send(p, AcessoQuadro.deMentira(p, PERTO, Textos.t("quadro.aviso.canto.hoje"), "sino", "forno", "encomenda"))));
		final Quadro.Mostra mostra = palco.noServidor(p -> AcessoQuadro.deMentira(p, PERTO, "sino", "forno", "encomenda"));
		tela("filhote", mc -> new TelaFilhote(null, mostra, mostra.filhote().orElseThrow()));
		palco.fazerNoServidor(AcessoQuadro::zerar);
		final PovoDoMundo povo = Povos.todos().getFirst();
		final int aprendiz = palco.noServidor(p -> LojasCena.chamar(p, AcessoAprendiz.pessoa(povo), povo.id(), p.blockPosition()).getId());
		palco.esperar(5);
		tela("aprendiz", () -> TelaConversa.aprendiz(new Aprendizes.Abrir(aprendiz, Textos.t("aprendiz.fala.1"), deles("vagalo"), 0, 0, 0, new ItemStack(ItemDeRinha.PONCHO.item()))));
		tela("aprendiz_4", () -> TelaConversa.aprendiz(new Aprendizes.Abrir(aprendiz, Textos.t("aprendiz.fala.2", "Quetzalcocó"), deles("quetzalcoco", "morcegalo", "salambrasa"), 3, 2, 0, ItemStack.EMPTY)));
		tela("aprendiz_treinando", () -> TelaConversa.aprendiz(new Aprendizes.Abrir(aprendiz, Textos.t("aprendiz.volte.dias", 2), List.of(), 2, 0, 2, new ItemStack(ItemDeRinha.OCULOS_DE_AVIADOR.item()))));
		for (String estilo : List.of("amanha", "fazenda")) // o que tem o nome mais comprido, e o de sempre
			tela("celeiro_" + estilo, () -> TelaConversa.celeiro(new Trio.Pedido(aprendiz, BlockPos.ZERO, estilo)));
		palco.fazerNoServidor(p -> p.level().getEntity(aprendiz).discard());
		for (Plano plano : Plano.values())
			tela("trio_" + plano.id(), () -> new TelaTrio(new Trio.Contar(BlockPos.ZERO, plano.id())));
		donos();
		casa();
		ruinas();
		deTodos("mutirao:castoroco", 1.5f, 1);
		deTodos("insone:frankoco", 1, 0.64f);
		copa();
		canto();
		balanca();
		corrida();
		rasgado();
		fotografo();
		historia();
		velho();
	}

	/** A história: uma folha contada pelo Mestre, com os versos chegando, e as oito como se leem de novo; e, no Galetário, a miniatura delas. */
	private void historia() {
		br.galetocraft.mestre.Historia.testeVale(true);
		palco.fazerNoServidor(p -> {
			p.setAttached(br.galetocraft.mestre.Plumas.TIPO, List.copyOf(br.galetocraft.mestre.Plumas.MESTRES));
			br.galetocraft.mestre.Historia.testePor(p, br.galetocraft.mestre.Historia.FOLHAS);
		});
		palco.esperar(4);
		tela("historia_contada", () -> br.galetocraft.client.tela.TelaFolha.testeContada("ventania"));
		for (String f : br.galetocraft.mestre.Historia.FOLHAS)
			tela("historia_" + f, () -> br.galetocraft.client.tela.TelaFolha.testeReler(f));
		tela("historia_no_livro", () -> AcessoTelas.pluma(3));
		tela("historia_no_convite", () -> AcessoTelas.pluma(-1));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		br.galetocraft.mestre.Historia.testeVale(null);
	}

	/** O estúdio: o convite, as poses, a foto que já entra no álbum e a que pergunta; e o álbum: as três folhas, vazias e cheias, e uma foto aberta. */
	private void fotografo() {
		final BlockPos tapete = palco.noServidor(p -> p.blockPosition().north(4));
		final BlockPos pano = palco.noServidor(p -> {
			p.level().setBlockAndUpdate(PanoBlock.maquina(tapete, Direction.SOUTH), MaquinaBlock.MAQUINA.defaultBlockState().setValue(BlocoDoTerreiro.FACING, Direction.NORTH));
			return PanoBlock.por(p.level(), tapete, Direction.SOUTH, "edo");
		});
		palco.esperarAte(20, () -> palco.noCliente(mc -> mc.level.getBlockEntity(pano) instanceof PanoMemoria));
		final Estudio.Abrir abrir = new Estudio.Abrir(pano, true);
		final Guardado g = palco.noServidor(p -> EquipeTreinador.de(p).equipe().getFirst());
		final Foto nova = deEstudio(g.especie(), 1), velha = deEstudio(g.especie(), 4);
		tela("fotografo", () -> TelaRetratista.teste(abrir, null, Pose.OLHANDO, null, null));
		tela("fotografo_poses", () -> TelaRetratista.teste(abrir, g, Pose.CANTANDO, null, null));
		tela("fotografo_saiu", () -> TelaRetratista.teste(abrir, g, nova.pose(), new Estudio.Revelou(nova, true, false, Optional.of(Album.Moldura.MOSAICO)), null));
		tela("fotografo_troca", () -> TelaRetratista.teste(abrir, g, nova.pose(), new Estudio.Revelou(nova, false, false, Optional.empty()), velha));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoServidor(p -> {
			PanoBlock.nove(pano, Direction.SOUTH).forEach(b -> p.level().removeBlock(b, false));
			p.level().removeBlock(PanoBlock.maquina(tapete, Direction.SOUTH), false);
			AcessoAlbum.por(p, List.of(velha));
		});
		palco.esperar(4);
		for (String folha : FOLHAS)
			tela("album_novo_" + folha, () -> TelaAlbum.teste(folha, null, false));
		palco.fazerNoServidor(p -> {
			final List<Foto> cheio = new ArrayList<>();
			for (Especie e : DadosGaletocraft.get().especies())
				cheio.add(deEstudio(e.id(), e.numero()));
			for (Cena c : Cena.values())
				cheio.add(new Foto("quetzalcoco", Pose.CANTANDO, "amanha", Foto.Hora.AMANHECER, Foto.Clima.LIMPO, false, "", "biome.minecraft.windswept_gravelly_hills", 1234, Optional.of(c), c == Cena.PAR ? "morcegalo" : c == Cena.AMIZADE ? "amanha_3" : ""));
			AcessoAlbum.por(p, cheio);
		});
		palco.esperar(4);
		for (String folha : FOLHAS)
			tela("album_cheio_" + folha, () -> TelaAlbum.teste(folha, null, false));
		tela("album_foto", mc -> TelaAlbum.teste("rolo", Album.de(mc.player).rolo().getFirst(), true));
		palco.fazerNoServidor(Estudio::testeEsquecer);
		palco.esperar(3);
	}

	private static Foto deEstudio(String especie, int i) {
		final List<String> terras = List.of("edo", "nilo", "kassena", "andes", "estepe", "amanha");
		return new Foto(especie, Pose.DO_ESTUDIO.get(i % Pose.DO_ESTUDIO.size()), terras.get(i % terras.size()), Foto.Hora.values()[i % 4], Foto.Clima.LIMPO, i % 5 == 0, i % 3 == 0 ? "Trovão do Terreiro" : "",
				"biome.minecraft.windswept_gravelly_hills", 100 + i, Optional.empty(), "");
	}

	/** O mapa rasgado: a mesa com um pedaço, com os quatro, com o papel fechado e já no mapa; o papel por cima do mapa; e o que sai do baú. */
	private void rasgado() {
		final Rascunho r = palco.noServidor(p -> AcessoRasgado.em(AcessoRasgado.deVerdade(p.level(), 2026, new BlockPos(500, 70, -900), List.of(), 9), p.blockPosition().offset(-64, 0, -200).atY(0), p.blockPosition(), 3));
		palco.fazerNoServidor(p -> Rasgado.testeAchou(p, 0b10110));
		rasgado("rasgado_um", r, AcessoRasgado.soltos(r, 1), () -> new TelaMesa(r.ordem() & 3));
		rasgado("rasgado_quatro", r, AcessoRasgado.soltos(r, 4), () -> new TelaMesa(-1));
		rasgado("rasgado_pronto", r, AcessoRasgado.fechada(), () -> new TelaMesa(-1));
		rasgado("rasgado_encaixado", r, AcessoRasgado.encaixada(r.canto()), () -> new TelaMesa(-1));
		rasgado("rasgado_mapa", r, AcessoRasgado.fechada(), TelaMapa::comPapel);
		palco.fazerNoServidor(Rasgado::testeEsquecer);
		palco.esperar(3);
		tela("rasgado_bau", () -> new TelaAchado(3, true));
		tela("rasgado_bau_velho", () -> new TelaAchado(4, false));
	}

	private void rasgado(String nome, Rascunho r, Mesa m, Supplier<Screen> qual) {
		tela(nome, TelaBase.class, () -> {
			palco.fazerNoServidor(p -> Rasgado.testePor(p, r, m));
			palco.esperar(4);
			palco.fazerNoCliente(mc -> mc.setScreen(qual.get()));
		});
	}

	/** A balança: o convite, o ponteiro ainda andando, as respostas do livro com os números mais compridos, e o livro. */
	private void balanca() {
		final BlockPos onde = palco.noServidor(p -> p.blockPosition().north(3));
		palco.fazerNoServidor(p -> BalancaBlock.por(p.level(), onde, Direction.SOUTH));
		palco.esperarAte(20, () -> palco.noCliente(mc -> mc.level.getBlockEntity(onde) instanceof BalancaMemoria));
		final Balanca.Abrir abrir = new Balanca.Abrir(onde, palco.noServidor(p -> AcessoRecordes.todas(p.level())));
		final Guardado g = palco.noServidor(p -> EquipeTreinador.de(p).equipe().getFirst());
		final Recordes.Marca meu = new Recordes.Marca(2249, "MariaBonitaDaRua", "MariaBonitaDaRua", Optional.of(palco.noServidor(p -> p.getUUID())), Optional.of(g.id())),
				outro = new Recordes.Marca(1351, "Quetzalcocó", "Sarangerel", Optional.empty(), Optional.empty());
		final Recordes.Linha antes = abrir.livro().stream().filter(l -> l.especie().equals(g.especie())).findFirst().orElseThrow(), minha = new Recordes.Linha(g.especie(), Optional.of(meu), Optional.of(outro));
		final int comum = antes.maior().orElseThrow().peso() - 6;
		tela("balanca", () -> TelaBalanca.teste(abrir, null, null, false));
		tela("balanca_anda", () -> TelaBalanca.teste(abrir, g, null, false));
		tela("balanca_falta", () -> TelaBalanca.teste(abrir, g, new Balanca.Pesou(g.id(), comum, false, false, antes), false));
		tela("balanca_bateu", () -> TelaBalanca.teste(abrir, g, new Balanca.Pesou(g.id(), 2249, true, false, minha), false));
		tela("balanca_ainda", () -> TelaBalanca.teste(abrir, g, new Balanca.Pesou(g.id(), 2249, false, false, minha), false));
		tela("balanca_livro", () -> TelaBalanca.teste(abrir, g, new Balanca.Pesou(g.id(), 2249, false, false, minha), true));
		tela("balanca_livro2", () -> TelaBalanca.teste(abrir, g, new Balanca.Pesou(g.id(), 2249, false, false, minha), true).testeFolha(1));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoServidor(p -> p.level().removeBlock(onde, false));
	}

	/** O quadro da pista com doze porteiras e cinco marcas de nome comprido: pronto, longe da largada, com cada coisa que pode faltar, e depois de uma volta. */
	private void corrida() {
		final String nome = "MariaBonitaDaRua";
		final List<Porteira> doze = palco.noServidor(p -> {
			final List<Porteira> l = new ArrayList<>();
			for (int i = 0; i < 12; i++)
				l.add(new Porteira(i + 1, p.blockPosition().offset((int) Math.round(-90 + 90 * Math.cos(i * Math.PI / 6)), 0, (int) Math.round((i % 2 == 0 ? 90 : 55) * Math.sin(i * Math.PI / 6))), i, DyeColor.byId(i)));
			return l;
		}), sem = doze.stream().filter(q -> q.numero() != 7).toList(), longe = doze.stream().map(q -> new Porteira(q.numero(), q.onde().offset(120, 0, 0), q.giro(), q.cor())).toList();
		final Guardado g = palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().filter(x -> ColoFichas.sela(x.especie()) != null).findFirst().orElseThrow());
		final UUID eu = palco.noServidor(p -> p.getUUID());
		final List<Corrida.Placar> placares = List.of(new Corrida.Placar(g.especie(), List.of(new Corrida.Marca(new UUID(1, 1), nome, nome, 59999), new Corrida.Marca(eu, nome, nome, 60123), new Corrida.Marca(new UUID(1, 2), "Sarangerel", "Faísca", 61000),
				new Corrida.Marca(new UUID(1, 3), nome, nome, 62000), new Corrida.Marca(new UUID(1, 4), "Tupaq", nome, 63000))));
		final Component titulo = Textos.t("corrida.pista_de", nome);
		tela("corrida", () -> new TelaPista(new Corrida.Abrir(eu, titulo, true, 1, doze, Pista.Estado.PRONTA, 0, 0, 0, placares, Optional.empty())));
		tela("corrida_nova", () -> new TelaPista(new Corrida.Abrir(eu, titulo, true, 1, doze, Pista.Estado.PRONTA, 0, 0, 0, List.of(), Optional.empty())));
		tela("corrida_longe", () -> new TelaPista(new Corrida.Abrir(eu, titulo, false, 5, longe, Pista.Estado.PRONTA, 0, 0, 0, placares, Optional.empty())));
		tela("corrida_faltam", () -> new TelaPista(new Corrida.Abrir(eu, titulo, true, 2, doze.subList(0, 2), Pista.Estado.POUCAS, 2, 0, 0, List.of(), Optional.empty())));
		tela("corrida_buraco", () -> new TelaPista(new Corrida.Abrir(eu, titulo, true, 8, sem, Pista.Estado.BURACO, 7, 0, 0, placares, Optional.empty())));
		tela("corrida_trecho", () -> new TelaPista(new Corrida.Abrir(eu, titulo, true, 12, doze, Pista.Estado.LONGE, 12, 1, 128, placares, Optional.empty())));
		tela("corrida_deu", () -> new TelaPista(new Corrida.Abrir(eu, titulo, true, 1, doze, Pista.Estado.PRONTA, 0, 0, 0, placares, Optional.of(new Corrida.Acabou(g.id(), 60456, 60123, 60123, 0)))));
	}

	/** O concurso de canto: a inscrição e a faixa em cada fase, com os nomes mais compridos que cabem num galeto e numa pessoa. */
	private void canto() {
		final String nome = "MariaBonitaDaRua";
		final Function<List<List<Integer>>, List<Canto.Cantor>> quatro = p -> List.of(new Canto.Cantor("quetzalcoco", nome, nome, p.get(0)), new Canto.Cantor("frankoco", "Frankocó", "Sarangerel", p.get(1)),
				new Canto.Cantor("taturico", "Taturico", "Abiba", p.get(2)), new Canto.Cantor("sirenoco", "Sirenocó", "Natsu", p.get(3)));
		final List<List<Integer>> nada = List.of(List.of(), List.of(), List.of(), List.of()), meio = List.of(List.of(80), List.of(80, 40), List.of(0, 40), List.of(40, 0)),
				fim = List.of(List.of(80, 40, 30), List.of(80, 40, 0), List.of(0, 40, 50), List.of(40, 0, 70)), empate = List.of(List.of(80, 40, 30), List.of(80, 40, 30), List.of(0, 40, 50), List.of(40, 0, 70));
		final CantoRegras.Pedido comprido = CantoRegras.Pedido.COMPRIDO, forte = CantoRegras.Pedido.FORTE, engracado = CantoRegras.Pedido.ENGRACADO;
		tela("canto", mc -> TelaCanto.teste(new Canto.Abrir(mc.player.blockPosition(), quatro.apply(nada).subList(1, 4)), null));
		canto("canto_chegam", new Canto.Estado(Canto.Fase.CHEGAM, 0, comprido, -1, 0, quatro.apply(nada), List.of()), "");
		canto("canto_pedido", new Canto.Estado(Canto.Fase.PEDIDO, 0, comprido, -1, 0, quatro.apply(nada), List.of()), "");
		canto("canto_rival", new Canto.Estado(Canto.Fase.SOBE, 1, forte, 1, 0, quatro.apply(meio), List.of()), "");
		canto("canto_vez", new Canto.Estado(Canto.Fase.ESPERA, 1, comprido, 0, 3, quatro.apply(meio), List.of()), "");
		canto("canto_caiu", new Canto.Estado(Canto.Fase.DESAFINA, 1, engracado, 2, 3, quatro.apply(meio), List.of()), "");
		canto("canto_palmas", new Canto.Estado(Canto.Fase.PALMAS, 1, comprido, 1, 5, quatro.apply(meio), List.of()), "");
		canto("canto_fim", new Canto.Estado(Canto.Fase.FIM, 2, forte, 0, 0, quatro.apply(fim), List.of(0)), "");
		canto("canto_empate", new Canto.Estado(Canto.Fase.FIM, 2, forte, 0, 0, quatro.apply(empate), List.of(0, 1)), "");
		canto("canto_sair", new Canto.Estado(Canto.Fase.ESPERA, 1, engracado, 0, 2, quatro.apply(meio), List.of()), "esc");
	}

	private void canto(String nome, Canto.Estado e, String tecla) {
		tela(nome, () -> TelaCanto.teste(null, e), t -> {
			if (!tecla.isEmpty())
				tecla(InputConstants.KEY_ESCAPE);
		});
	}

	/** A conversa com o velho do Fim: a primeira, a do meio, a de quem já fez tudo, as três folhas de quem vai num pedido e a dos presentes. */
	private void velho() {
		final int corpo = palco.noServidor(p -> AcessoVelho.sentado((net.minecraft.server.level.ServerLevel) p.level(), p.blockPosition().north(3), 180).getId());
		palco.esperar(5);
		final List<String> bando = List.of("cocorak", "frankoco", "castoroco", "salambrasa", "libeloco"), povos = Povos.todos().stream().map(PovoDoMundo::id).toList(), tres = List.of("taturico", "vagalo", "espinhoco");
		final List<java.util.UUID> meus = palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().limit(3).map(Guardado::id).toList());
		velho("velho_primeira", new VelhoDoFim.Livro(0, List.of(), false, 0, -1, -1, 0, true), new VelhoDoFim.Abrir(corpo, "", bando, false, "caipiras", false, tres, List.of(), List.of(), "", List.of(), "", VelhoDoFim.Vez.CLICOU), "");
		velho("velho", new VelhoDoFim.Livro(4, povos.subList(0, 3), false, 1, 3, 3, 3, true), new VelhoDoFim.Abrir(corpo, "sem_troca", bando, true, "sorteio", true, tres, List.of(), meus, povos.get(4), List.of(), "", VelhoDoFim.Vez.CLICOU), "");
		velho("velho_tudo", new VelhoDoFim.Livro(23, povos, true, 7, 3, 3, 3, true), new VelhoDoFim.Abrir(corpo, "sem_repetir", List.of("quetzalcoco", "wukoco", "sirenoco", "cabacoco", "renacoco"), true, "mesmo_elemento", true, List.of("carangoco", "cocorvolt", "morcegalo"), List.of(), List.of(), "",
				List.of(), "", VelhoDoFim.Vez.CLICOU), "");
		velho("velho_quem", new VelhoDoFim.Livro(4, List.of(), false, 1, 3, -1, 3, true), new VelhoDoFim.Abrir(corpo, "chuva", bando, false, "mesmo_elemento", false, tres, List.of(), List.of(), "", List.of(), "", VelhoDoFim.Vez.CLICOU), "aceitar");
		velho("velho_emprestados", new VelhoDoFim.Livro(4, List.of(), false, 1, 3, -1, 3, true), new VelhoDoFim.Abrir(corpo, "chuva", bando, false, "emprestados", false, tres, List.of("quartzalo", "mariposoco", "carangoco"), List.of(), "", List.of(), "",
				VelhoDoFim.Vez.CLICOU), "aceitar");
		velho("velho_sorteio", new VelhoDoFim.Livro(4, List.of(), false, 1, 3, -1, 3, true), new VelhoDoFim.Abrir(corpo, "chuva", bando, false, "sorteio", false, tres, List.of(), meus, "", List.of(), "", VelhoDoFim.Vez.CLICOU), "aceitar");
		final List<net.minecraft.world.item.ItemStack> presentes = java.util.stream.Stream.of("pena_primeira:2", "batata_de_tres_cores:4", "angu_reforcado:3").map(x -> new net.minecraft.world.item.ItemStack(
				net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(br.galetocraft.GaletocraftMod.id(x.split(":")[0])), Integer.parseInt(x.split(":")[1]))).toList();
		velho("velho_presente", new VelhoDoFim.Livro(6, povos.subList(0, 5), false, 1, 3, -1, 3, true), new VelhoDoFim.Abrir(corpo, "devagar", bando, true, "doze", false, tres.subList(0, 2), List.of(), List.of(), povos.get(5), presentes.subList(0, 2), "cocorak",
				VelhoDoFim.Vez.VOLTOU), "");
		velho("velho_presente_depois", new VelhoDoFim.Livro(6, povos.subList(0, 5), false, 1, 3, -1, 3, true), new VelhoDoFim.Abrir(corpo, "devagar", bando, true, "em_pe", false, tres.subList(0, 2), List.of(), List.of(), povos.get(5), presentes, "",
				VelhoDoFim.Vez.VOLTOU), "depois");
		palco.fazerNoServidor(p -> {
			VelhoDoFim.testeLivro(p, VelhoDoFim.Livro.NOVO);
			p.level().getEntity(corpo).discard();
		});
	}

	/** Esta conversa, com este livro; {@code botao}: o que se clica antes de olhar. */
	private void velho(String nome, VelhoDoFim.Livro livro, VelhoDoFim.Abrir a, String botao) {
		palco.fazerNoServidor(p -> VelhoDoFim.testeLivro(p, livro));
		palco.esperar(3);
		tela(nome, () -> new TelaVelho(a), t -> {
			if (!botao.isEmpty())
				tocar(botao);
		});
	}

	/** A chave da Copa: nova, no meio (com o Bando de dois amigos), a folha do time, a de quem caiu e a de quem ganhou, com o prêmio a escolher. */
	private void copa() {
		palco.fazerNoServidor(p -> {
			for (String nome : List.of("MariaBonitaDaRua", "Zé"))
				Copa.testeLembrar(p, java.util.UUID.nameUUIDFromBytes(nome.getBytes(java.nio.charset.StandardCharsets.UTF_8)), nome, EquipeTreinador.de(p).equipe().subList(0, 3));
		});
		final int f = br.galetocraft.desafio.Chave.FALTA;
		copa("copa", List.of(f, f, f, f, f, f, f), 0, 0, "", "");
		copa("copa_meio", List.of(0, 2, 5, 7, f, f, f), Copa.SEMIFINAL, 0, "", "");
		copa("copa_time", List.of(0, 2, 5, 7, 0, 5, f), Copa.SEMIFINAL, 12, "", "time");
		copa("copa_caiu", List.of(0, 2, 5, 7, 2, 5, 2), Copa.SEMIFINAL, 1, "", "");
		copa("copa_ganha", List.of(0, 2, 5, 7, 0, 5, 0), Copa.SEMIFINAL | Copa.VICE | Copa.CAMPEAO, 13, "", "");
		copa("copa_premio", List.of(0, 2, 5, 7, 0, 5, 0), Copa.SEMIFINAL | Copa.CAMPEAO, 2, "escolha_do_campeao", "");
		copa("copa_vice", List.of(0, 2, 5, 7, 0, 5, 5), Copa.SEMIFINAL | Copa.VICE, 2, "escolha_do_vice", "");
		palco.fazerNoServidor(Copa::testeEsquecer);
	}

	/** Esta chave; {@code botao}: o que se clica antes de olhar. */
	private void copa(String nome, List<Integer> venceu, int levou, int titulos, String premio, String botao) {
		final Copa.Abrir a = palco.noServidor(p -> Copa.testeMostra(p, p.blockPosition(), venceu, levou, titulos, premio));
		tela(nome, () -> new TelaCopa(a), t -> {
			if (!botao.isEmpty())
				tocar(botao);
		});
	}

	/** A placa de um Dono: a de quem nunca o venceu e a da revanche do mesmo dia, com o prêmio já ganho. */
	private void donos() {
		for (String especie : List.of("vagalo", "axococo")) {
			final boolean hoje = especie.equals("axococo");
			if (hoje)
				palco.fazerNoServidor(p -> br.galetocraft.rinha.Trofeus.testePor(p, List.of("dono_axococo")));
			final int corpo = palco.noServidor(p -> br.galetocraft.chefe.ChefesNoMundo.nascer((net.minecraft.server.level.ServerLevel) p.level(), "dono:" + especie, especie,
					Palco.galeto(especie + ":50", p.getRandom()).individuo(), p.position().add(0, 0, 3), 180, 1.5f, 0).getId());
			palco.esperar(5);
			tela("dono" + (hoje ? "_de_novo" : ""), () -> new br.galetocraft.client.tela.TelaDono(new br.galetocraft.chefe.Donos.Abrir(corpo, "dono:" + especie, hoje)));
			palco.fazerNoServidor(p -> p.level().getEntity(corpo).discard());
		}
		palco.fazerNoServidor(p -> br.galetocraft.rinha.Trofeus.testePor(p, List.of()));
	}

	private static final List<String> MORAM = List.of("quartzalo", "carangoco", "taturico", "vagalo", "libeloco", "castoroco", "morcegalo", "faiscoco");

	/** A porta das quatro ruínas: a primeira luta, uma no meio da visita, a do dono e a de quem já ganhou o enfeite. */
	private void ruinas() {
		final BlockPos onde = palco.noServidor(p -> p.blockPosition());
		final List<java.util.UUID> vao = palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().limit(3).map(Guardado::id).toList());
		tela("ruina", () -> new TelaRuina(new Ruinas.Abrir(1, "templo", onde, 0, MORAM, List.of(), List.of(), List.of(), false, 0)));
		tela("ruina_meio", () -> new TelaRuina(new Ruinas.Abrir(1, "navio", onde, 2, MORAM, vao, List.of(9999, 12, 0), List.of("broa_de_fuba"), false, 3)));
		tela("ruina_dono", () -> new TelaRuina(new Ruinas.Abrir(1, "mansao", onde, 4, MORAM, vao, List.of(40, 0, 25), List.of("broa_de_fuba", "cha_de_boldo"), false, 4)));
		tela("ruina_de_novo", () -> new TelaRuina(new Ruinas.Abrir(1, "torre", onde, 0, MORAM.reversed(), List.of(), List.of(), List.of(), true, 5)));
	}

	/** A placa de um galeto que é de todos: sem ninguém na roda, com gente, cheia e a de quem já não pode entrar. */
	private void deTodos(String quem, float tamanho, float resta) {
		final String tipo = quem.substring(0, quem.indexOf(':')), especie = quem.substring(quem.indexOf(':') + 1);
		final int corpo = palco.noServidor(p -> br.galetocraft.chefe.ChefesNoMundo.nascer((net.minecraft.server.level.ServerLevel) p.level(), quem, especie,
				Palco.galeto(especie + ":50", p.getRandom()).individuo(), p.position().add(0, 0, 4), 180, tamanho, 0).getId());
		palco.esperar(5);
		final List<DeTodos.Rosto> gente = java.util.stream.IntStream.range(0, 4).mapToObj(i -> new DeTodos.Rosto(new java.util.UUID(3, i), List.of("Wanjiru", "Maximiliana_1234", "Zé", "TemujinDaEstepe9").get(i))).toList();
		final net.minecraft.network.chat.Component vila = net.minecraft.network.chat.Component.literal("Vila Pedra Encaixada");
		deTodos(tipo, corpo, quem, vila, DeTodos.Impede.NADA, 3, new DeTodos.Agora(resta, 1, List.of()));
		deTodos(tipo + "_junto", corpo, quem, vila, DeTodos.Impede.NADA, 1, new DeTodos.Agora(resta * 0.6f, 1, gente.subList(0, 2)));
		deTodos(tipo + "_cheio", corpo, quem, vila, DeTodos.Impede.CHEIO, 2, new DeTodos.Agora(resta * 0.3f, 1, gente));
		deTodos(tipo + "_sem_lugar", corpo, quem, vila, DeTodos.Impede.SEM_LUGAR, 2, new DeTodos.Agora(resta, 1, List.of()));
		if (tipo.equals("mutirao"))
			deTodos(tipo + "_ja_foi", corpo, quem, vila, DeTodos.Impede.JA_FOI, 2, new DeTodos.Agora(resta, 1, List.of()));
		palco.fazerNoServidor(p -> p.level().getEntity(corpo).discard());
	}

	private void deTodos(String nome, int corpo, String quem, net.minecraft.network.chat.Component vila, DeTodos.Impede impede, int falta, DeTodos.Agora agora) {
		tela(nome, mc -> new br.galetocraft.client.tela.TelaDeTodos(new DeTodos.Abrir(corpo, vila, impede, falta, 4, agora),
				(DeTodos) br.galetocraft.chefe.ChefesNoMundo.de((br.galetocraft.entidade.GaloEntity) mc.level.getEntity(corpo)), quem));
	}

	/** Para onde vai a casa vencida: com uma vila à espera dela e sem nenhuma. */
	private void casa() {
		final int corpo = palco.noServidor(p -> br.galetocraft.chefe.ChefesNoMundo.nascer((net.minecraft.server.level.ServerLevel) p.level(), "casa", "cabacoco",
				Palco.galeto("cabacoco:50", p.getRandom()).individuo(), p.position().add(0, 0, 4), 180, 1, 0).getId());
		palco.esperar(5);
		for (boolean vila : new boolean[] { true, false })
			tela("casa" + (vila ? "" : "_sem_vila"), () -> new br.galetocraft.client.tela.TelaCasa(new br.galetocraft.chefe.CasaDaMata.Abrir(corpo, 50,
					vila ? java.util.Optional.of(net.minecraft.network.chat.Component.literal("Encosta Voo do Libelocó")) : java.util.Optional.empty())));
		palco.fazerNoServidor(p -> p.level().getEntity(corpo).discard());
	}

	private static List<Galistas.Galeto> deles(String... especies) {
		return Arrays.stream(especies).map(e -> new Galistas.Galeto(e, 50)).toList();
	}

	private void mandar(CustomPacketPayload pacote) {
		palco.fazerNoServidor(p -> ServerPlayNetworking.send(p, pacote));
		palco.esperar(3);
	}

	private static Espantalhos.Abrir espantalho(Minecraft mc, boolean dele) {
		return new Espantalhos.Abrir(PERTO, false, dele ? mc.player.getGameProfile().name() : "Bia_do_Terreiro9", dele, true, dele, 40, trio(mc), !dele ? List.of()
				: IntStream.range(0, Bilhete.CABEM).mapToObj(i -> new Bilhete(new UUID(1, i), i % 2 == 0 ? "MariaBonita" : "Zeca", 20 + i, i % 4, i % 4 == 0 ? 1 + i % 3 : i % 3, i % 5)).toList());
	}

	// ---------------------------------------------------------------- abrir e passear

	private void tela(String nome, Supplier<Screen> qual) {
		tela(nome, mc -> qual.get());
	}

	private void tela(String nome, Supplier<Screen> qual, Consumer<TelaBase> mexe) {
		tela(nome, mc -> qual.get(), mexe);
	}

	private void tela(String nome, Function<Minecraft, Screen> qual) {
		tela(nome, qual, t -> {});
	}

	private void tela(String nome, Function<Minecraft, Screen> qual, Consumer<TelaBase> mexe) {
		if (!querem(nome))
			return;
		palco.fazerNoCliente(mc -> mc.setScreen(qual.apply(mc)));
		palco.esperar(1);
		if (palco.noCliente(mc -> mc.screen instanceof TelaBase))
			mexe.accept(palco.noCliente(mc -> (TelaBase) mc.screen));
		passear(nome);
	}

	private void tela(String nome, Class<? extends TelaDaCasa> tipo, Runnable abre) {
		if (!querem(nome))
			return;
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		abre.run();
		palco.esperarAte(300, () -> palco.noCliente(mc -> tipo.isInstance(mc.screen)));
		passear(nome);
	}

	private TelaDaCasa aberta(Minecraft mc) {
		return (TelaDaCasa) mc.screen;
	}

	/** O Tab dá a volta inteira, as setas chegam a todo lugar, e tudo fica dentro da janela. */
	private void passear(String nome) {
		final String onde = lingua + "_" + nome;
		Ponteiro.mover(palco, 1, 1);
		palco.esperar(8);
		palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaDaCasa), onde + ": a tela abriu e ficou aberta");
		if (!palco.noCliente(mc -> mc.screen instanceof TelaDaCasa))
			return;
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		palco.esperar(1);
		palco.foto(onde);
		final int[] janela = Ponteiro.tela(palco);
		final Set<String> todas = Set.copyOf(palco.noCliente(mc -> aberta(mc).testeToques().keySet()));
		palco.conferir(!todas.isEmpty(), onde + ": há o que tocar");
		final Set<String> foi = new LinkedHashSet<>(), fora = new LinkedHashSet<>(), perdidas = new LinkedHashSet<>(), tapadas = new LinkedHashSet<>(), alturas = new LinkedHashSet<>();
		String maior = "";
		int area = 0;
		for (int i = 0; i < 150; i++) {
			palco.contexto.getInput().pressKey(InputConstants.KEY_TAB);
			palco.esperar(1);
			final String aqui = palco.noCliente(mc -> aberta(mc).testeTeclado());
			palco.noCliente(mc -> aberta(mc).testeToques()).forEach((n, r) -> {
				if (sai(r, janela))
					fora.add(n + Arrays.toString(r));
			});
			final int[] dica = palco.noCliente(mc -> aberta(mc).testeDica());
			if (dica != null && sai(dica, janela))
				fora.add("a dica de " + aqui + Arrays.toString(dica));
			final int[] dela = palco.noCliente(mc -> aberta(mc).testeToques().get(aqui));
			if (dica != null && dela != null && (longe(dica[0], dica[2], dela[0], dela[2]) || longe(dica[1], dica[3], dela[1], dela[3])))
				perdidas.add(aqui + Arrays.toString(dela) + Arrays.toString(dica));
			if (dica != null && dela != null && dela[2] > 2 * dela[3] && cruza(dica, dela))
				tapadas.add(aqui + Arrays.toString(dela) + Arrays.toString(dica));
			if (dica != null && !aqui.equals("sair_da_pagina")) // o canto de fechar tem a dica dele ao lado
				alturas.add(dica[1] + "+" + dica[3]);
			if (dica != null && dica[2] * dica[3] > area) {
				area = dica[2] * dica[3];
				maior = aqui;
			}
			if (!foi.add(aqui))
				break;
		}
		palco.conferir(fora.isEmpty(), onde + ": nada sai da janela de " + janela[0] + "x" + janela[1] + " " + fora);
		if (nome.equals("roda")) // na roda, a dica tem lugar certo, entre os botões e as caras: longe do botão, mas nunca em cima de outro
			palco.conferirIgual(1, alturas.size(), onde + ": a dica aparece sempre na mesma altura " + alturas);
		else
			palco.conferirIgual(Set.of(), perdidas, onde + ": a dica fica junto do que o teclado escolheu");
		palco.conferirIgual(Set.of(), tapadas, onde + ": a dica de uma linha ou de um botão não tapa o que está escrito nele");
		palco.conferirIgual(Set.of(), menos(todas, foi), onde + ": o Tab passa por tudo");
		final Set<String> dasSetas = palco.noCliente(mc -> pelasSetas(aberta(mc)));
		palco.conferirIgual(Set.of(), menos(todas, dasSetas), onde + ": as setas chegam a tudo");
		if (!maior.isEmpty()) {
			final String esta = maior;
			palco.fazerNoCliente(mc -> aberta(mc).testeIr(esta));
			palco.esperar(2);
			palco.foto(onde + "_dica");
		}
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(1);
	}

	private static Set<String> menos(Set<String> de, Set<String> tira) {
		final Set<String> l = new LinkedHashSet<>(de);
		l.removeAll(tira);
		return l;
	}

	private static boolean sai(int[] r, int[] janela) {
		return r[0] < 0 || r[1] < 0 || r[0] + r[2] > janela[0] || r[1] + r[3] > janela[1];
	}

	private static boolean cruza(int[] a, int[] b) {
		return a[0] < b[0] + b[2] && b[0] < a[0] + a[2] && a[1] < b[1] + b[3] && b[1] < a[1] + a[3];
	}

	/** Dois trechos da mesma régua, com um vão grande entre eles? (A dica dos Bandos prontos fica 41 pontos abaixo do primeiro, para não tapar nenhum dos três.) */
	private static boolean longe(int a, int la, int b, int lb) {
		return Math.max(a - (b + lb), b - (a + la)) > 41;
	}

	/** Por onde as quatro setas passam, saindo da primeira coisa da tela. */
	private static Set<String> pelasSetas(TelaDaCasa t) {
		final Set<String> foi = new LinkedHashSet<>(List.of(t.testeToques().keySet().iterator().next()));
		final Deque<String> falta = new ArrayDeque<>(foi);
		while (!falta.isEmpty()) {
			final String de = falta.poll();
			for (int seta : SETAS) {
				String para = "";
				for (int i = 0; i < 99 && para.isEmpty(); i++) { // na beira de uma lista a seta rola; só no fim dela é que sai
					t.testeIr(de);
					t.keyPressed(new KeyEvent(seta, 0, 0));
					para = t.testeTeclado();
				}
				if (foi.add(para))
					falta.add(para);
			}
		}
		return foi;
	}

	// ---------------------------------------------------------------- os costumes

	/** O teclado vai até ali e aperta Enter. */
	private void tocar(String nome) {
		palco.fazerNoCliente(mc -> aberta(mc).testeIr(nome));
		palco.esperar(1);
		tecla(InputConstants.KEY_RETURN);
	}

	private void tecla(int qual) {
		palco.contexto.getInput().pressKey(qual);
		palco.esperar(2);
	}

	private String escolhida() {
		return palco.noCliente(mc -> aberta(mc).testeTeclado());
	}

	private void costumes() {
		lingua = "pt";
		TelaCaixa.testeCaixa(0);
		CaixaNoPalco.abrir(palco);
		palco.esperar(3);
		// as setas do teclado andam pelos ninhos; a seta da caixa, tocada com o Enter, passa para a seguinte
		palco.fazerNoCliente(mc -> aberta(mc).testeIr("ninho0"));
		palco.esperar(1);
		tecla(InputConstants.KEY_RIGHT);
		palco.conferirIgual("ninho1", escolhida(), "a seta anda para o ninho do lado");
		tocar("depois");
		palco.conferirIgual(1, TelaCaixa.caixa(), "Enter na seta da caixa passa para a seguinte");
		tocar("antes");
		palco.conferirIgual(0, TelaCaixa.caixa(), "e volta");

		// a Caixa sem mouse: Enter pega, Enter solta, Esc devolve, Shift+Enter abre a ficha
		final List<Guardado> aVista = palco.noCliente(mc -> List.copyOf(((TelaCaixa) mc.screen).visiveis()));
		tocar("ninho0");
		palco.foto("costume_na_mao");
		tecla(InputConstants.KEY_ESCAPE);
		palco.conferirIgual("TelaCaixa", palco.tela(), "Esc com alguém na mão só devolve ele");
		tocar("ninho0");
		tocar("vaga1");
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> EquipeTreinador.de(p).equipe().get(1).id().equals(aVista.get(0).id()))), "Enter no ninho e Enter na vaga: ele entra no Bando");
		palco.fazerNoCliente(mc -> {
			aberta(mc).testeIr("vaga1");
			mc.screen.keyPressed(new KeyEvent(InputConstants.KEY_RETURN, 0, InputConstants.MOD_SHIFT));
		});
		palco.esperar(3);
		palco.conferirIgual("TelaGaleto", palco.tela(), "Shift+Enter faz o mesmo que o botão direito");
		tecla(InputConstants.KEY_ESCAPE);
		palco.conferirIgual("TelaCaixa", palco.tela(), "e o Esc volta para o Plantel");

		// a caixa de escrever: o Enter entra nela, as letras são dela, o Tab sai para a coisa seguinte
		tocar("busca");
		palco.contexto.getInput().typeChars("tat");
		palco.esperar(2);
		palco.conferirIgual("tat", palco.noCliente(mc -> mc.screen.getFocused() instanceof EditBox c ? c.getValue() : null), "o Enter põe o cursor na busca");
		tecla(InputConstants.KEY_TAB);
		palco.conferir(palco.noCliente(mc -> mc.screen.getFocused() == null), "o Tab sai da caixa");
		palco.conferirIgual("limpar", escolhida(), "para a coisa que vem depois dela");
		tecla(InputConstants.KEY_RETURN);
		palco.conferirIgual(aVista.size(), palco.noCliente(mc -> ((TelaCaixa) mc.screen).visiveis().size()), "e o Enter no × mostra todos outra vez");

		// o livro: Page Down vira a página dos golpes, e quem aprende abre a espécie
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario(2)));
		palco.fazerNoCliente(mc -> ((TelaGaletario) mc.screen).selecionarGolpe("G067"));
		palco.esperar(3);
		final Set<String> pagina = palco.noCliente(mc -> aberta(mc).testeToques().keySet());
		tecla(InputConstants.KEY_PAGEDOWN);
		palco.conferir(!pagina.equals(palco.noCliente(mc -> aberta(mc).testeToques().keySet())), "Page Down vira a página da Galolpeteca");
		final String quem = palco.noCliente(mc -> aberta(mc).testeToques().keySet().stream().filter(n -> n.startsWith("quem.")).findFirst().orElse(""));
		Ponteiro.clicar(palco, palco.noCliente(mc -> aberta(mc).testeToque(quem)));
		palco.conferirIgual("TelaEspecie", palco.tela(), "clicar em quem aprende abre a espécie (" + quem + ")");
		tecla(InputConstants.KEY_ESCAPE);
		palco.conferirIgual("TelaGaletario", palco.tela(), "e o Esc volta para a Galolpeteca");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	/** Na janela em que sobra lugar ao lado do livro, o nome vai escrito na orelha. */
	private void orelhas() {
		plumas(0);
		palco.fazerNoServidor(Recados::testeEsquecer);
		palco.esperar(4);
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaCaderneta()));
		palco.esperar(4);
		palco.foto("orelhas_de_quem_comeca");
		palco.conferir(palco.noCliente(mc -> aberta(mc).testeToques().get("orelha.recados") == null && aberta(mc).testeToques().get("orelha.mapa") != null), "quem começa só vê as orelhas que já servem");
		palco.fazerNoServidor(p -> {
			Escada.testePor(p, 0, 3);
			Guia.testePassos(p, List.of(Passo.values()));
			Recados.guardar(p, Recados.Assunto.values()[0], Component.literal("Um recado de teste"), null);
		});
		MapaCena.conhece(palco, "vagalo", "taturico", "castoroco", "frankoco", "axococo");
		for (String l : List.of("pt_br", "en_us")) {
			final String antes = palco.lingua(l);
			palco.contexto.getInput().resizeWindow(1920, 1080);
			palco.fazerNoCliente(mc -> {
				mc.options.guiScale().set(3);
				mc.resizeDisplay();
				mc.setScreen(new TelaRecados());
			});
			palco.esperar(6);
			final int[] janela = Ponteiro.tela(palco), orelha = palco.noCliente(mc -> aberta(mc).testeToques().get("orelha.mapa"));
			palco.conferir(orelha[2] > 40 && !sai(orelha, janela), "o nome cabe escrito na orelha em " + janela[0] + "x" + janela[1] + " " + Arrays.toString(orelha));
			Ponteiro.mover(palco, orelha[0] + 9, orelha[1] + 9);
			palco.esperar(2);
			palco.foto("orelhas_escritas_" + l);
			palco.contexto.getInput().resizeWindow(854, 480);
			palco.fazerNoCliente(mc -> {
				mc.options.guiScale().set(0);
				mc.resizeDisplay();
				mc.setScreen(null);
			});
			palco.esperar(3);
			palco.lingua(antes);
		}
	}

	/** Numa janela em que não cabem o retrato nem a faixa do mapa, a tela fica feia, mas o jogo continua aberto. */
	private void janelinha() {
		gente();
		final int mestre = perto(MestreEntity.class, m -> m.slug().equals("mare"));
		MapaCena.parado(palco, "taturico:12", 6.5, -6.5);
		palco.conferir(palco.esperarAte(100, () -> palco.noCliente(mc -> !Mapa.radar().vistos().isEmpty())), "há um galeto para o mapa mostrar por perto");
		palco.contexto.getInput().resizeWindow(120, 110);
		for (Function<Minecraft, Screen> qual : List.<Function<Minecraft, Screen>>of(mc -> new TelaGaleto(null, meu(mc, 0)),
				mc -> new TelaEspecie(null, DadosGaletocraft.get().especie("taturico")), mc -> new TelaMestre(new Mestres.Abrir(mestre, "mare", 2, 2)), mc -> new TelaMapa())) {
			palco.fazerNoCliente(mc -> mc.setScreen(qual.apply(mc)));
			palco.esperar(4);
			final int[] janela = Ponteiro.tela(palco);
			palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaBase), palco.tela() + " continua aberta numa janela de " + janela[0] + "x" + janela[1]);
		}
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(3);
		palco.semNinguem();
	}

	/** Os retratos de todos, lado a lado, na ordem do Galetário. */
	private static final class Rostos extends Screen {
		private static final int COLUNAS = 11;

		Rostos() {
			super(Component.empty());
		}

		@Override
		public void render(net.minecraft.client.gui.GuiGraphics g, int mx, int my, float tick) {
			super.render(g, mx, my, tick);
			final int lado = this.width / COLUNAS;
			for (Especie e : DadosGaletocraft.get().especies()) {
				final int i = e.lugar() - 1, x = i % COLUNAS * lado, y = i / COLUNAS * lado;
				g.fill(x + 1, y + 1, x + lado - 1, y + lado - 1, 0xFF3A2A1C);
				TelaBase.testeRetrato(g, e.id(), x + 2, y + 2, lado - 4);
			}
		}
	}
}
