package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.mapa.Rumo;
import br.galetocraft.client.tela.AcessoTelas;
import br.galetocraft.client.tela.TelaBase;
import br.galetocraft.client.tela.TelaGaletario;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.desafio.Escada;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galo.Individuo.Sexo;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.meta.Caderneta.Meta;
import br.galetocraft.meta.Caminhos.Que;
import br.galetocraft.meta.Proximo;
import br.galetocraft.teste.mixin.GuiAcesso;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.companheiro.Dupla;
import br.galetocraft.vila.AcessoVilas;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** "E agora, compadre?": o que o primeiro galeto do Bando aponta na primeira página do Galetário, os três carimbos e o caminho. */
public final class CompadreCena implements CenaNoJogo {
	private static final List<String> SO = List.of(System.getenv().getOrDefault("GALETO_COMPADRE", "").split(","));
	/** Com GALETO_MUNDO=normal: em vez das partes, estas terras. */
	private static final List<String> BIOMAS = List.of(System.getenv().getOrDefault("GALETO_BIOMAS", "").split(","));
	private static final List<Lugar> DE_FORA = new CopyOnWriteArrayList<>();
	private static boolean ligada;

	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		if (!ligada) {
			ligada = true;
			Lugares.fonte((p, saida) -> DE_FORA.forEach(saida));
		}
		palco.limpar();
		if (!BIOMAS.get(0).isEmpty()) {
			BIOMAS.forEach(this::noMundo);
		} else {
			parte("passos", this::passos);
			parte("carimbos", this::carimbos);
			parte("caminho", this::caminho);
			parte("esconder", this::esconder);
			parte("teclado", this::teclado);
			parte("tamanhos", this::tamanhos);
			parte("galetos", this::galetos);
		}
		limpo();
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		limpo();
		acao.run();
	}

	/** Como no primeiro dia: sem galeto, sem metas, sem plumas. */
	private void limpo() {
		DE_FORA.clear();
		palco.fazerNoCliente(mc -> {
			mc.setScreen(null);
			Opcoes.compadre(true);
		});
		palco.fazerNoServidor(p -> {
			Palco.galetos(p).forEach(GaloEntity::discard);
			EquipeTreinador.gravar(p, EquipeTreinador.VAZIA);
			p.removeAttached(Plumas.TIPO);
			p.removeAttached(Descobertas.TIPO);
			p.removeAttached(Dupla.PEDIDOS);
			Escada.testePor(p, 0, 0);
			AcessoVilas.achou(p, null);
		});
		palco.comando("advancement revoke @p everything");
		palco.esperar(5);
		palco.fazerNoCliente(mc -> AcessoTelas.compadreEsquece());
	}

	private void marcar(Meta m) {
		palco.fazerNoServidor(p -> Caderneta.marcar(p, m));
	}

	private void plumas(int n) {
		palco.fazerNoServidor(p -> p.setAttached(Plumas.TIPO, Plumas.MESTRES.subList(0, n)));
	}

	private void lugar(String tipo, int dx, int dz, String nome) {
		palco.fazerNoServidor(p -> DE_FORA.add(new Lugar(tipo, p.level().dimension(), p.blockPosition().offset(dx, 0, dz), Component.literal(nome))));
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> Mapa.lugares().stream().anyMatch(l -> l.nome().getString().equals(nome)))), "o mapa fica sabendo: " + tipo);
	}

	private void sabe(Que que, String especie, String terra, String quem, String nome, int dx, int dz) {
		palco.fazerNoCliente(mc -> AcessoTelas.compadreSabe(que, especie, terra, quem, nome, dx, dz));
	}

	/** Todos capturados, menos estes, que ela só encontrou, e a Lenda. */
	private void conhece(String... soEncontrou) {
		final Map<String, Descobertas.Registro> m = new HashMap<>();
		for (Especie e : DadosGaletocraft.get().especies())
			if (!Regras.lendario(e.raridade()))
				m.put(e.id(), new Descobertas.Registro(!List.of(soEncontrou).contains(e.id()), List.of(), List.of()));
		palco.fazerNoServidor(p -> p.setAttached(Descobertas.TIPO, new Descobertas(m, Map.of())));
	}

	private Proximo aponta() {
		return palco.noCliente(mc -> mc.screen instanceof TelaGaletario t ? t.testeCompadre() : null);
	}

	private void abrir() {
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario(0)));
		Ponteiro.mover(palco, 2, 2);
		palco.esperar(3);
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		palco.esperar(1);
	}

	private void tocar(String botao) {
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaGaletario) mc.screen).testeToque(botao)));
		palco.esperar(3);
	}

	private boolean tem(String botao) {
		return palco.noCliente(mc -> mc.screen instanceof TelaBase t && t.testeToque(botao) != null);
	}

	private String aviso() {
		return palco.noCliente(mc -> ((GuiAcesso) mc.gui).galetocraft$aviso() instanceof Component c ? c.getString() : "");
	}

	private void fotoGrande(String nome) {
		Ponteiro.telaGrande(palco, () -> {
			palco.contexto.getInput().setCursorPos(2, 2);
			palco.esperar(4);
			palco.foto(nome);
		});
	}

	/** Quem já fez quase tudo: cada carimbo tem mais de uma ideia. */
	private void veterano() {
		palco.fazerNoServidor(p -> {
			for (Meta m : List.of(Meta.INICIAL, Meta.RINHA, Meta.POLEIRO, Meta.NOITE))
				Caderneta.marcar(p, m);
			p.setAttached(Dupla.PEDIDOS, Map.of("mina", 1));
			AcessoVilas.achou(p, p.blockPosition().offset(900, 0, 40));
		});
		plumas(7);
		palco.bando("castoroco:22", "axococo:12", "pirococo:12", "cocorrego:12", "esporoco:12");
		// com um casal certo no Plantel, chocar um ovo é sempre uma das ideias
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).comCapturado(NinhoCena.galeto(p, "taturico:12", Sexo.FEMEA)).comCapturado(NinhoCena.galeto(p, "taturico:12", Sexo.MACHO))));
		conhece("sirenoco", "cabacoco");
		sabe(Que.POVO, "", "andes", "", "Alto do Tear", 800, -300);
		sabe(Que.ESPECIE, "sirenoco", "beira_mar", "sirenoco", "", 700, 200);
		sabe(Que.ESPECIE, "cabacoco", "mata", "cabacoco", "", 700, 200);
	}

	private void ve(String nome, Proximo qual) {
		abrir();
		palco.conferir(palco.esperarAte(60, () -> aponta() == qual), nome + ": ele aponta " + qual + ", e apontava " + aponta());
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		palco.esperar(8);
		palco.foto(nome);
	}

	private void passos() {
		ve("00_inicial", Proximo.INICIAL);
		marcar(Meta.INICIAL);
		palco.bando("taturico:12");
		ve("01_rinha", Proximo.RINHA);
		RinhaNoPalco.indomado(palco, "axococo:14", 6, 9);
		palco.esperar(30);
		ve("02_rinha_do_mato", Proximo.RINHA);
		palco.fazerNoServidor(p -> Palco.galetos(p).forEach(GaloEntity::discard));
		marcar(Meta.RINHA);
		ve("03_ajuda", Proximo.AJUDA);
		palco.fazerNoServidor(p -> p.setAttached(Dupla.PEDIDOS, Map.of("mina", 1)));
		ve("04_bando_sem_ninguem", Proximo.BANDO);
		palco.fazerNoServidor(p -> {
			final EquipeTreinador eq = EquipeTreinador.de(p);
			EquipeTreinador.gravar(p, new EquipeTreinador(eq.equipe(), List.of(Palco.galeto("axococo:12", p.getRandom())), true, true));
		});
		palco.esperar(5);
		ve("05_bando_do_plantel", Proximo.BANDO);
		palco.bando("castoroco:12", "axococo:12", "pirococo:12");
		ve("06_poleiro", Proximo.POLEIRO);
		marcar(Meta.POLEIRO);
		sabe(Que.VILA, "", "nilo", "", "Porto dos Juncos", 300, -120);
		ve("07_vila", Proximo.VILA);
		palco.fazerNoServidor(p -> AcessoVilas.achou(p, p.blockPosition().offset(900, 0, 40)));
		palco.bando("libeloco:12", "axococo:12", "pirococo:12", "cocorrego:12", "esporoco:12");
		ve("08_mestre_procura", Proximo.MESTRE);
		sabe(Que.MESTRE, "", "beira_mar", "mare", "", -500, 200);
		ve("09_mestre", Proximo.MESTRE);
		lugar("mestre", 85, -85, "Fogueira");
		ve("10_fogueira", Proximo.MESTRE);
		DE_FORA.clear();
		plumas(6);
		sabe(Que.MESTRE, "", "campo", "terreiro", "", -500, 200);
		palco.bando("frankoco:42", "axococo:12", "pirococo:12", "cocorrego:12", "esporoco:12");
		ve("11_plumas", Proximo.PLUMAS);
		plumas(7);
		ve("12_noite", Proximo.NOITE);
		marcar(Meta.NOITE);
		palco.bando("cocorak:52", "axococo:12", "pirococo:12", "cocorrego:12", "esporoco:12");
		sabe(Que.DONO, "", "mata", "vagalo", "", 700, 200);
		ve("13_dono", Proximo.DONO);
		palco.bando("wukoco:12", "axococo:12", "pirococo:12", "cocorrego:12", "esporoco:12"); // fraco demais para um Dono
		ve("14_galetario_ninguem", Proximo.GALETARIO);
		conhece("renacoco", "cabacoco", "sirenoco");
		sabe(Que.ESPECIE, "renacoco", "brasa", "renacoco", "", 700, 200);
		sabe(Que.ESPECIE, "cabacoco", "mata", "cabacoco", "", 700, 200);
		sabe(Que.ESPECIE, "sirenoco", "beira_mar", "sirenoco", "", 700, 200);
		ve("15_galetario", Proximo.GALETARIO);
		conhece();
		ve("16_escada", Proximo.ESCADA);
		palco.fazerNoServidor(p -> Escada.testePor(p, 30, 30));
		ve("17_lenda", Proximo.LENDA);
	}

	/** Um toque dá uma ideia de outro jeito, outro toque a próxima; fechar o livro não esquece, e o que já foi feito não se aponta mais. */
	private void carimbos() {
		veterano();
		abrir();
		palco.conferir(palco.esperarAte(60, () -> aponta() == Proximo.GALETARIO), "sem escolher, é o próximo passo do jogo: " + aponta());
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		final List<Proximo> vistas = new ArrayList<>();
		for (String v : List.of("passear", "passear", "passear", "passear", "cuidar", "cuidar", "cuidar", "cuidar", "cuidar", "lutar", "lutar", "lutar")) {
			tocar("carimbo_" + v);
			Ponteiro.mover(palco, 2, 2);
			palco.esperar(6);
			final Proximo p = aponta();
			palco.conferirIgual(v, p.vontade().id(), "o carimbo " + v + " dá uma ideia deste jeito: " + p);
			vistas.add(p);
			palco.foto("20_" + vistas.size() + "_" + v + "_" + p);
		}
		palco.conferirIgual(List.of(Proximo.POVO, Proximo.FOTO, Proximo.NINHO, Proximo.GALETARIO), vistas.subList(0, 4), "quem já estava no passeio vai para o próximo, e dá a volta");
		palco.conferirIgual(Set.of(Proximo.BASE, Proximo.NINHADA, Proximo.PEDIDO, Proximo.OBRA), Set.copyOf(vistas.subList(4, 8)), "quatro coisas para cuidar: " + vistas.subList(4, 8));
		palco.conferirIgual(vistas.get(4), vistas.get(8), "e volta à primeira");
		palco.conferirIgual(List.of(Proximo.ESCADA, Proximo.LENDA, Proximo.ESCADA), vistas.subList(9, 12), "para lutar");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(10);
		abrir();
		palco.conferirIgual(Proximo.ESCADA, aponta(), "o livro fechado não esquece a escolha");
		palco.fazerNoServidor(p -> Escada.testePor(p, 30, 30));
		palco.conferir(palco.esperarAte(60, () -> aponta() == Proximo.GALETARIO), "a escada chegou ao fim: ele volta ao próximo passo, " + aponta());
		// quem ele aponta quando se passa o ponteiro
		Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaBase) mc.screen).testeToque("quadrinho")));
		palco.esperar(3);
		palco.foto("21_dica");
		Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaBase) mc.screen).testeToque("carimbo_passear")));
		palco.esperar(3);
		palco.foto("22_dica_do_carimbo");
		tocar("compadre");
		palco.foto("23_pulo");
		palco.conferirIgual("TelaGaletario", palco.tela(), "tocar nele não fecha o livro");
	}

	/** O botão fecha o livro, marca o lugar no mapa, solta as penas douradas e diz para onde. */
	private void caminho() {
		marcar(Meta.INICIAL);
		palco.bando("taturico:12");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		RinhaNoPalco.indomado(palco, "axococo:14", 0.5, 40);
		palco.esperar(40);
		abrir();
		palco.conferir(palco.esperarAte(100, () -> tem("caminho")), "um galeto do mato por perto: há caminho");
		tocar("caminho");
		palco.conferirIgual("nenhuma", palco.tela(), "o livro se fecha");
		final String lado = palco.noCliente(mc -> Textos.s("comercio.rumo.4"));
		palco.conferir(aviso().matches("\\?{3}: .*\\b[34]0 .*") && aviso().contains(lado), "o aviso diz quem e para onde, sem contar o segredo: " + aviso());
		palco.conferir(palco.noCliente(mc -> Mapa.radar().vistos().stream().anyMatch(Rumo::ehEste)), "e o mapa segue o galeto");
		palco.esperar(35);
		palco.foto("30_penas");
		palco.conferir(palco.noCliente(mc -> mc.particleEngine.countParticles().matches("\\d+") && Integer.parseInt(mc.particleEngine.countParticles()) > 0), "há penas no ar");
		palco.fazerNoServidor(p -> Palco.galetos(p).forEach(GaloEntity::discard));
		palco.esperar(40);

		marcar(Meta.RINHA);
		palco.fazerNoServidor(p -> p.setAttached(Dupla.PEDIDOS, Map.of("mina", 1)));
		palco.bando("taturico:12", "axococo:12", "pirococo:12", "cocorrego:12", "esporoco:12");
		marcar(Meta.POLEIRO);
		palco.fazerNoServidor(p -> AcessoVilas.achou(p, p.blockPosition().offset(900, 0, 40)));
		sabe(Que.MESTRE, "", "beira_mar", "mare", "", 300, 0);
		abrir();
		palco.conferir(palco.esperarAte(100, () -> aponta() == Proximo.MESTRE && tem("quadrinho")), "a terra do Mestre: " + aponta());
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		Ponteiro.clicar(palco, palco.noCliente(mc -> { // o desenho apontado, longe do galeto
			final double[] q = ((TelaBase) mc.screen).testeToque("quadrinho");
			return new double[] { q[0] + 40, q[1] + 20 };
		}));
		palco.esperar(3);
		palco.conferirIgual("nenhuma", palco.tela(), "tocar no quadrinho é o mesmo que tocar no botão");
		final String terra = palco.noCliente(mc -> Textos.s("agora.lugar.mestre"));
		palco.conferir(aviso().startsWith(terra + ": "), "para onde: " + aviso());
		palco.conferirIgual(1L, palco.noCliente(mc -> Mapa.marcos().stream().filter(m -> m.tipo().equals("caminho")).count()), "um marco novo no mapa");
		palco.conferir(palco.noCliente(mc -> Mapa.marcos().stream().anyMatch(m -> m.tipo().equals("caminho") && Rumo.ehEste(m))), "e é ele que se segue");
		palco.esperar(30);
		palco.foto("31_caminho");
		palco.fazerNoCliente(mc -> mc.setScreen(AcessoTelas.mapa(mc.player.blockPosition().offset(150, 0, 0))));
		palco.esperar(10);
		palco.foto("32_no_mapa");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("tp @p 296.5 -60 0.5 0 0");
		palco.conferir(palco.esperarAte(200, () -> aviso().equals(palco.noCliente(mc -> Textos.s("mapa.rumo.chegou", terra)))), "chegando lá, ele avisa: " + aviso());
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> Mapa.marcos().stream().noneMatch(m -> m.tipo().equals("caminho")))), "e o marco some");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.chegar();

		// o que se faz numa tela abre a tela
		plumas(7);
		abrir();
		palco.conferir(palco.esperarAte(60, () -> aponta() == Proximo.NOITE), "as sete plumas: " + aponta());
		tocar("caminho");
		palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaGaletario t && t.testeAba() == 3), "\"Vamos lá!\" abre a página das plumas: " + palco.tela());
	}

	/** Um toque o esconde, e a página de antes volta com um jeito de chamá-lo. */
	private void esconder() {
		veterano();
		abrir();
		palco.esperar(3);
		tocar("compadre.esconder");
		palco.conferir(!tem("quadrinho") && !tem("caminho") && tem("compadre.mostrar"), "escondido");
		palco.foto("40_escondido");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		abrir();
		palco.conferir(!tem("quadrinho"), "e continua escondido na próxima vez");
		tocar("compadre.mostrar");
		palco.conferir(tem("quadrinho") && !tem("compadre.mostrar"), "um toque no alto o traz de volta");
	}

	/** Sem o mouse: o Tab passa por tudo, e o Enter aciona. */
	private void teclado() {
		veterano();
		abrir();
		palco.conferir(palco.esperarAte(60, () -> aponta() == Proximo.GALETARIO && tem("caminho")), "o próximo passo: " + aponta());
		final List<String> passou = new ArrayList<>();
		for (int i = 0; i < 60 && !passou.contains("troque"); i++) {
			palco.contexto.getInput().pressKey(InputConstants.KEY_TAB);
			palco.esperar(1);
			passou.add(palco.noCliente(mc -> ((TelaBase) mc.screen).testeTeclado()));
		}
		palco.conferir(passou.containsAll(List.of("compadre.esconder", "quadrinho", "compadre", "carimbo_lutar", "carimbo_passear", "carimbo_cuidar", "caminho", "legenda0", "legenda1", "legenda2", "troque")),
				"o Tab passa por tudo: " + passou);
		for (String b : List.of("carimbo_cuidar", "caminho")) {
			for (int i = 0; i < 60 && !palco.noCliente(mc -> ((TelaBase) mc.screen).testeTeclado()).equals(b); i++) {
				palco.contexto.getInput().pressKey(InputConstants.KEY_TAB);
				palco.esperar(1);
			}
			palco.foto("50_teclado_" + b);
			final Proximo antes = aponta();
			palco.contexto.getInput().pressKey(InputConstants.KEY_RETURN);
			palco.esperar(3);
			if (b.equals("carimbo_cuidar"))
				palco.conferir(aponta().vontade().id().equals("cuidar") && aponta() != antes, "o Enter carimba: " + aponta());
			if (b.equals("carimbo_cuidar") && !tem("caminho")) // a ideia de hoje não tem lugar certo: a terceira é a Obra, que abre o livro de plantas
				for (int i = 0; i < 3 && !tem("caminho"); i++) {
					palco.contexto.getInput().pressKey(InputConstants.KEY_RETURN);
					palco.esperar(3);
				}
		}
		palco.conferir(!palco.tela().equals("TelaGaletario"), "e o botão também: " + palco.tela());
	}

	/** Da menor janela à maior, e o nome comprido que não cabe no título. */
	private void tamanhos() {
		veterano();
		palco.fazerNoServidor(p -> {
			final EquipeTreinador eq = EquipeTreinador.de(p);
			EquipeTreinador.gravar(p, eq.mudar(eq.equipe().getFirst().id(), g -> new EquipeTreinador.Guardado(g.id(), g.especie(), g.individuo(), g.memoria().comApelido("WWWWWWWWWWWWWWWWWWWW"), g.agrado())));
		});
		abrir();
		palco.esperar(10);
		palco.foto("60_nome_comprido");
		for (int[] t : new int[][] { { 640, 480 }, { 1280, 720 }, { 1920, 1080 }, { 2560, 1080 } }) {
			palco.contexto.getInput().resizeWindow(t[0], t[1]);
			palco.contexto.getInput().setCursorPos(2, 2);
			palco.esperar(5);
			palco.conferir(tem("quadrinho") && tem("caminho"), t[0] + "×" + t[1] + ": tudo na página");
			palco.foto("61_janela_" + t[0]);
		}
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.esperar(3);
	}

	/** Os vinte e quatro no lugar do compadre: nenhum cortado, nenhum com a crista no balão. */
	private void galetos() {
		palco.fazerNoServidor(p -> {
			Caderneta.marcar(p, Meta.INICIAL);
			Caderneta.marcar(p, Meta.RINHA);
			p.setAttached(Dupla.PEDIDOS, Map.of("mina", 1));
		});
		for (Especie e : DadosGaletocraft.get().especies()) {
			palco.bando(e.id() + ":12");
			abrir();
			palco.fazerNoCliente(mc -> mc.getToastManager().clear());
			palco.esperar(6);
			palco.foto("70_" + String.format("%02d_", e.numero()) + e.id());
		}
	}

	/** Num mundo de verdade: o servidor acha a vila, a terra do Mestre e a de uma espécie, sem ninguém sentir. */
	private void noMundo(String bioma) {
		palco.log("---- no mundo: " + bioma);
		limpo();
		final BlockPos la = palco.noServidor(p -> {
			final var achou = p.level().findClosestBiome3d(b -> b.is(Identifier.withDefaultNamespace(bioma)), new BlockPos(0, 80, 0), 6400, 32, 64);
			return achou == null ? null : achou.getFirst();
		});
		if (la == null) {
			palco.log("não há " + bioma + " por perto");
			return;
		}
		palco.comando("gamemode creative @p");
		palco.comando("tp @p " + la.getX() + " 140 " + la.getZ() + " 0 20");
		palco.acordar(48);
		for (Que q : new Que[] { Que.VILA, Que.POVO, Que.MESTRE, Que.ESPECIE, Que.DONO }) {
			final String especie = q == Que.ESPECIE ? "castoroco" : "";
			if (q == Que.ESPECIE || q == Que.DONO)
				palco.fazerNoServidor(p -> {
					p.setAttached(Descobertas.TIPO, new Descobertas(Map.of("castoroco", new Descobertas.Registro(false, List.of(), List.of())), Map.of()));
				});
			if (q == Que.DONO)
				palco.bando("cocorak:60");
			palco.esperar(3);
			final long antes = palco.noServidor(p -> p.level().getServer().getAverageTickTimeNanos()), t = System.currentTimeMillis();
			final boolean veio = palco.esperarAte(1500, () -> !palco.noCliente(mc -> AcessoTelas.compadreAchou(q, especie)).isEmpty());
			final String r = palco.noCliente(mc -> AcessoTelas.compadreAchou(q, especie));
			palco.conferir(veio, q + ": o servidor responde (" + r + ") em " + (System.currentTimeMillis() - t) + " ms; tick de " + antes / 1000 + " µs antes e "
					+ palco.noServidor(p -> p.level().getServer().getAverageTickTimeNanos()) / 1000 + " µs depois");
		}
		palco.fazerNoCliente(mc -> AcessoTelas.compadreEsquece());
		palco.bando("taturico:12", "axococo:12", "pirococo:12");
		marcar(Meta.INICIAL);
		marcar(Meta.RINHA);
		marcar(Meta.POLEIRO);
		palco.fazerNoServidor(p -> p.setAttached(Dupla.PEDIDOS, Map.of("mina", 1)));
		palco.esperar(5);
		abrir();
		palco.esperarAte(400, () -> tem("caminho"));
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		palco.esperar(8);
		palco.log(bioma + ": aponta " + aponta());
		palco.foto("80_" + bioma);
		fotoGrande("81_" + bioma);
		if (!tem("caminho"))
			return;
		tocar("caminho");
		palco.log(bioma + ": " + aviso());
		palco.esperar(30);
		palco.foto("82_" + bioma + "_penas");
	}
}
