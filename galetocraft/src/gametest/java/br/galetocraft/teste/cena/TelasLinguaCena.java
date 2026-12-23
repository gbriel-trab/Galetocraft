package br.galetocraft.teste.cena;

import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EscolhaInicial;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.tela.TelaEspecie;
import br.galetocraft.client.tela.TelaGaletario;
import br.galetocraft.client.tela.TelaGolpes;
import br.galetocraft.client.tela.TelaInicial;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

/**
 * As telas que falam com o jogador, com dados cheios (nome comprido, texto comprido, Lenda, espécie não descoberta), para
 * comparar português e inglês lado a lado: escolha do inicial, Galolpeteca, página da espécie, golpes do galeto e o livro de
 * Detalhes da Rinha. Fotografa nas duas línguas e nos dois tamanhos de janela; GALETO_LINGUA e GALETO_TELA escolhem um só.
 */
public final class TelasLinguaCena implements CenaNoJogo {
	private Palco palco;
	private Lingua lingua;
	private String tamanho;
	/** Os golpes de nome e de texto mais compridos nesta língua, com uma espécie que os aprende. */
	private Aprendizado.Ensino nomeComprido, textoComprido;

	/** As medidas do livro na tela (as mesmas de LivroAntigo.desenhar), em pontos da interface. */
	private record Livro(int y, int pe, int meio, int pd, int py, int ph) {
		/** Começo do texto na página da esquerda e na da direita, primeira linha e fim da página. */
		int esq() {
			return pe + 8;
		}

		int dir() {
			return meio + 8;
		}

		int topo() {
			return py + 7;
		}

		int fim() {
			return py + ph - 15;
		}
	}

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		final String pedida = System.getenv("GALETO_LINGUA");
		final List<int[]> tamanhos = System.getenv("GALETO_TELA") != null ? List.of(new int[0]) : List.of(new int[] { 854, 480 }, new int[] { 1920, 1080 });
		final JsonObject rinha = rinhaDeVerdade();
		for (String codigo : pedida != null ? List.of(pedida) : List.of("pt_br", "en_us")) {
			falar(codigo);
			descobrir();
			for (int[] t : tamanhos) {
				if (t.length > 0)
					palco.contexto.getInput().resizeWindow(t[0], t[1]);
				palco.esperar(3);
				tamanho = codigo.substring(0, 2) + "_" + palco.<Integer>noCliente(mc -> mc.getWindow().getWidth());
				medir();
				inicial();
				galolpeteca();
				especie();
				golpes();
				if (rinha != null)
					detalhes(rinha);
			}
			chegada();
		}
	}

	/** Troca a língua do jogo, como na tela de idiomas. */
	private void falar(String codigo) {
		final var recarga = palco.noCliente(mc -> {
			if (codigo.equals(mc.options.languageCode))
				return null;
			mc.options.languageCode = codigo;
			mc.getLanguageManager().setSelected(codigo);
			mc.options.broadcastOptions();
			return mc.reloadResourcePacks();
		});
		if (recarga != null)
			palco.contexto.waitFor(mc -> recarga.isDone() && mc.getOverlay() == null, 2400);
		lingua = palco.noCliente(mc -> Lingua.daTela());
		nomeComprido = maisComprido(i -> i.nome(lingua));
		textoComprido = maisComprido(i -> i.descricao(lingua));
	}

	// ---------------------------------------------------------------- dados

	/** O que o jogador já sabe: seis capturados no nível 50, um só visto numa Rinha; o resto, nada. */
	private void descobrir() {
		palco.fazerNoServidor(p -> {
			p.setAttached(Descobertas.TIPO, Descobertas.VAZIA);
			for (String id : List.of("quetzalcoco", "frankoco", "cabacoco", "sirenoco", "cocorrego", "cocorion"))
				Descobertas.capturar(p, especie(id), Palco.galeto(id + ":50", RandomSource.create(7)).individuo());
			for (Aprendizado.Item i : Aprendizado.get().porMestre(especie("quetzalcoco").numero()))
				Descobertas.aprenderComMestre(p, especie("quetzalcoco"), i.id());
			Descobertas.aprenderComMestre(p, especie("cocorak"), "G111");
			Descobertas.verGolpe(p, especie("esporoco"), "jardim_da_discordia");
			Descobertas.verGolpe(p, especie("faiscoco"), "G006");
			for (Aprendizado.Ensino e : List.of(nomeComprido, textoComprido))
				Descobertas.verGolpe(p, DadosGaletocraft.get().especie(e.especie()), e.item().id());
		});
		palco.esperar(5);
	}

	/** O golpe com mais largura neste texto, na letra do jogo. */
	private Aprendizado.Ensino maisComprido(Function<Aprendizado.Item, String> texto) {
		final Aprendizado ap = Aprendizado.get();
		return palco.noCliente(mc -> ap.quemAprende(ap.todos(lingua).stream().max(Comparator.comparingInt(i -> mc.font.width(texto.apply(i)))).orElseThrow().id()).get(0));
	}

	/** O texto de todo golpe tem de caber inteiro na ficha da Galolpeteca; nome que não cabe na lista só é anotado (a dica mostra). */
	private void medir() {
		final Livro v = livro();
		final int w = v.meio() - v.pe() - 16;
		final List<String> cortados = palco.noCliente(mc -> Aprendizado.get().todos(lingua).stream().filter(i -> linhas(mc.font, i, w) > (v.fim() - 34 - v.topo()
				- 55 - (mc.font.width(i.nome(lingua)) * 2 <= w ? 18 : 9) + 2) / 10).map(i -> i.nome(lingua)).toList());
		palco.conferir(cortados.isEmpty(), "o texto de todo golpe cabe na ficha " + cortados);
		naoCabem("na lista da Galolpeteca", w - 34);
		naoCabem("na lista e nas vagas de Golpes", w - 56);
	}

	private void naoCabem(String onde, int largura) {
		palco.log("nomes que não cabem " + onde + ": " + palco.<List<String>>noCliente(mc -> Aprendizado.get().todos(lingua).stream().map(i -> i.nome(lingua))
				.filter(n -> mc.font.width(n) > largura).toList()));
	}

	private int linhas(Font letra, Aprendizado.Item i, int w) {
		return letra.split(Component.literal(i.descricao(lingua)), w).size();
	}

	private static Especie especie(String id) {
		return DadosGaletocraft.get().especie(id);
	}

	// ---------------------------------------------------------------- mouse e fotos

	private Livro livro() {
		return palco.noCliente(mc -> {
			final int largura = mc.getWindow().getGuiScaledWidth(), altura = mc.getWindow().getGuiScaledHeight();
			final int w = Math.min(largura - 16, 380), h = Math.min(altura - 12, 240), x = (largura - w) / 2, y = (altura - h) / 2;
			return new Livro(y, x + 7, x + w / 2, x + w - 7, y + 24, h - 31);
		});
	}

	/** Põe o mouse neste ponto (em pontos da interface) e fotografa. */
	private void foto(String nome, double x, double y) {
		final double escala = palco.noCliente(mc -> (double) mc.getWindow().getGuiScale());
		palco.contexto.getInput().setCursorPos(x * escala, y * escala);
		palco.esperar(2);
		palco.foto(nome + "_" + tamanho);
	}

	/** Sem nada debaixo do mouse. */
	private void foto(String nome) {
		foto(nome, 1, 1);
	}

	private void abrir(Supplier<Screen> tela) {
		palco.fazerNoCliente(mc -> mc.setScreen(tela.get()));
		palco.esperar(3);
	}

	/** Mexe na tela aberta. */
	private <T> void mexer(Class<T> tipo, Consumer<T> acao) {
		palco.fazerNoCliente(mc -> acao.accept(tipo.cast(mc.screen)));
	}

	// ---------------------------------------------------------------- as telas

	private void inicial() {
		abrir(TelaInicial::new);
		foto("1a_inicial");
		mexer(TelaInicial.class, t -> t.escolher("cocorrego"));
		final int[] meio = palco.noCliente(mc -> new int[] { mc.getWindow().getGuiScaledWidth() / 2, mc.getWindow().getGuiScaledHeight() / 2 });
		foto("1b_inicial_escolhido", meio[0], meio[1] - 50);
	}

	/** Onde fica o primeiro ícone de "Quem aprende" (o rótulo muda de tamanho com a língua). */
	private int quem() {
		return palco.noCliente(mc -> mc.font.width(Textos.s("galolpeteca.quem_aprende"))) + 15;
	}

	private void galolpeteca() {
		abrir(() -> new TelaGaletario(2));
		final Livro v = livro();
		mexer(TelaGaletario.class, t -> t.selecionarGolpe(null));
		foto("2a_golpes_nenhum");
		mexer(TelaGaletario.class, t -> t.selecionarGolpe("gc020o005"));
		foto("2b_golpes_nome_comprido");
		mexer(TelaGaletario.class, t -> t.selecionarGolpe("G067"));
		foto("2c_golpes_quem_aprende", v.dir() + quem(), v.fim() - 21);
		foto("2c_golpes_quem_falta", v.dir() + quem() + 42, v.fim() - 21);
		mexer(TelaGaletario.class, t -> t.selecionarGolpe("gc021o003"));
		foto("2d_golpes_estado");
		mexer(TelaGaletario.class, t -> t.selecionarGolpe("jardim_da_discordia"));
		foto("2e_golpes_texto_comprido");
		mexer(TelaGaletario.class, t -> t.selecionarGolpe("G111"));
		foto("2f_golpes_texto_mais_comprido");
		mexer(TelaGaletario.class, t -> t.selecionarGolpe("G113"));
		foto("2g_golpes_nao_visto");
		mexer(TelaGaletario.class, t -> t.selecionarGolpe("G119"));
		foto("2h_golpes_uma_especie");
		mexer(TelaGaletario.class, t -> t.selecionarGolpe(nomeComprido.item().id()));
		foto("2i_golpes_maior_nome");
		mexer(TelaGaletario.class, t -> t.selecionarGolpe(textoComprido.item().id()));
		foto("2j_golpes_maior_texto");
	}

	private void especie() {
		final Livro v = livro();
		final int rodape = v.fim() - 6, passiva = rodape - 12, habito = passiva - 11, ficha = habito - 30;
		final int passo = Math.max(10, Math.min(11, (v.fim() - v.topo() - 12) / 15)), linha = v.topo() + 16;
		especie("quetzalcoco", 0);
		foto("3a_lenda");
		foto("3b_lenda_peso", v.esq() + 20, rodape);
		foto("3c_lenda_golpe_exclusivo", v.dir() + 40, linha + passo * 14);
		foto("3d_lenda_golpe_de_nivel", v.dir() + 40, linha + passo * 7);
		foto("3e_lenda_titulo_nivel", v.dir() + 20, v.topo() + 4);
		especie("quetzalcoco", 1);
		foto("3f_lenda_mestre", v.dir() + 20, v.topo() + 4);
		foto("3g_lenda_mestre_golpe", v.dir() + 40, linha);
		especie("frankoco", 1);
		foto("3h_mestre_oculto", v.dir() + 40, linha + passo * 2);
		especie("cabacoco", 0);
		foto("3i_cabacoco_habito", v.esq() + 40, habito);
		foto("3j_cabacoco_passiva", v.esq() + 40, passiva);
		especie("sirenoco", 0);
		foto("3k_sirenoco_passiva", v.esq() + 40, passiva);
		foto("3l_sirenoco_peso", v.esq() + 40, rodape);
		especie("cocorion", 0);
		foto("3m_cocorion_ficha", v.esq() + 40, ficha);
		foto("3n_cocorion_girar", v.esq() + 80, v.topo() + 70);
		foto("3o_cocorion_de_frente", v.meio() - 8 - 9, ficha - 22);
		especie("faiscoco", 0);
		foto("3p_visto_passiva", v.esq() + 40, passiva);
		foto("3q_visto_golpe", v.dir() + 40, linha + passo * 3);
		foto("3r_visto_golpe_oculto", v.dir() + 40, linha + passo * 8);
		especie("mariposoco", 0);
		foto("3s_desconhecida_habito", v.esq() + 40, habito);
		foto("3t_desconhecida_peso", v.esq() + 40, rodape);
		foto("3u_desconhecida_ficha", v.esq() + 40, ficha);
		especie("wukoco", 0);
		foto("3v_sem_jeito_de_brigar", v.dir() + 40, linha);
	}

	private void especie(String id, int lista) {
		abrir(() -> new TelaEspecie(null, especie(id)));
		mexer(TelaEspecie.class, t -> t.abrirLista(lista));
	}

	private void golpes() {
		final Livro v = livro();
		final EquipeTreinador.Guardado cheio = guardado("frankoco:50", List.of(), List.of("gc020o005", "gc020a012", "gc020o003", "gc020o004"));
		abrir(() -> new TelaGolpes(null, cheio));
		foto("4a_vagas_cheias");
		foto("4b_vaga_sob_o_mouse", v.esq() + 60, v.topo() + 12 + 24 + 8);
		foto("4c_golpe_aprendido", v.dir() + 60, v.topo() + 12 + 12 * 5 + 6);
		mexer(TelaGolpes.class, t -> {
			final List<String> leva = t.escolha();
			Aprendizado.get().aprendidosAte(especie("frankoco").numero(), 50).stream().map(Aprendizado.Item::id)
					.filter(id -> !"concentracao".equals(id) && !leva.contains(id)).findFirst().ifPresent(t::alternar);
		});
		foto("4d_aviso_de_vagas_cheias");
		final EquipeTreinador.Guardado livre = guardado("cabacoco:40", List.of("G038", "G133", "G098"), List.of("gc021o003"));
		abrir(() -> new TelaGolpes(null, livre));
		mexer(TelaGolpes.class, t -> t.alternar("G133"));
		foto("4e_vagas_livres");
		final String sabe = nomeComprido.item().id();
		final EquipeTreinador.Guardado nome = guardado(DadosGaletocraft.get().especie(nomeComprido.especie()).id() + ":60",
				nomeComprido.item().porMestre() ? List.of(sabe) : List.of(), List.of(sabe));
		abrir(() -> new TelaGolpes(null, nome));
		foto("4f_maior_nome_na_vaga", v.esq() + 60, v.topo() + 12 + 24 + 8);
	}

	private static EquipeTreinador.Guardado guardado(String especieENivel, List<String> deMestre, List<String> leva) {
		final EquipeTreinador.Guardado g = Palco.galeto(especieENivel, RandomSource.create(11));
		deMestre.forEach(g.individuo()::aprenderComMestre);
		g.individuo().escolherGolpes(leva);
		return g;
	}

	/** Uma Rinha de verdade contra uma Lenda: o estado que ela manda para a tela (null se ela não abriu). */
	private JsonObject rinhaDeVerdade() {
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, new EquipeTreinador(List.of(guardado("cabacoco:50", List.of(), List.of()),
				guardado("frankoco:50", List.of(), List.of())), List.of(), true, true)));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("tp @p 0 -60 -4 0 10");
		palco.comando("summon galetocraft:quetzalcoco 0 -60 4 {Rotation:[180f,0f],NoAI:1b}");
		palco.esperar(10);
		palco.fazerNoServidor(p -> Palco.galetos(p).forEach(g -> g.definirIndividuo(Individuo.novo(g.dadosEspecie(), RandomSource.create(5), 50))));
		palco.esperar(10);
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
		palco.esperar(25);
		palco.conferirIgual("TelaRinha", palco.tela(), "a Rinha abriu");
		if (!"TelaRinha".equals(palco.tela()))
			return null;
		mexer(TelaRinha.class, TelaRinha::fecharBoasVindas);
		palco.esperarAte(400, () -> palco.noCliente(mc -> !(mc.screen instanceof TelaRinha t) || !t.aguardando()));
		palco.esperar(20);
		final JsonObject real = palco.noCliente(mc -> ((TelaRinha) mc.screen).estado().deepCopy());
		mexer(TelaRinha.class, t -> t.enviar("fugir", 0));
		palco.conferir(palco.esperarAte(300, () -> "nenhuma".equals(palco.tela())), "a Rinha fechou");
		palco.limpar();
		return real;
	}

	/** O livro de Detalhes: como a Rinha mandou e com o que a luta demora a mostrar (estado negativo, golpes vistos, Mira). */
	private void detalhes(JsonObject real) {
		final Livro v = livro();
		final int passiva = v.fim() - 6, linha = v.topo() + 15; // a primeira linha da lista de golpes vistos
		// como a Rinha mandou
		livroDeDetalhes(real, "meu");
		foto("5a_meu");
		foto("5b_meu_passiva", v.esq() + 40, passiva);
		foto("5c_meu_golpe", v.dir() + VAO, linha + 75 + 12 * 3);
		livroDeDetalhes(real, "adv");
		foto("5d_adversario");
		foto("5e_adversario_golpe_oculto", v.dir() + 40, linha + 12 * 2);
		// com veneno, pressão no corpo e golpes já vistos
		final JsonObject cheio = real.deepCopy();
		cheio.addProperty("mira", true);
		cheio.addProperty("penaRitmo", 0);
		for (String lado : List.of("meu", "adv")) {
			final JsonObject o = cheio.getAsJsonObject(lado);
			o.addProperty("estado", "Envenenamento");
			o.addProperty("estadoDescricao", DadosGaletocraft.get().descricaoEstado("Envenenamento"));
			final JsonArray pressao = new JsonArray();
			for (int n : new int[] { 0, 55, 100, 20 })
				pressao.add(n);
			o.add("pressao", pressao);
			o.addProperty("rompida", 2);
		}
		cheio.getAsJsonObject("adv").add("golpesVistos", real.getAsJsonArray("golpes").deepCopy());
		livroDeDetalhes(cheio, "meu");
		final int corpo = v.meio() - 8 - 60 + 4;
		foto("5f_meu_estado", v.esq() + 40, passiva - 11);
		for (int k = 0; k < 4; k++) // as quatro partes do corpo: cabeça, asas, tronco e pés
			foto("5g_meu_corpo_" + k, corpo + new int[] { 36, 24, 10, 17 }[k], v.topo() + 58 + new int[] { 10, 30, 24, 47 }[k]);
		livroDeDetalhes(cheio, "adv");
		foto("5h_adversario_cheio", v.dir() + 40, linha + 12);
		// indomado novo demais para o jeito da espécie
		cheio.getAsJsonObject("adv").addProperty("habito", false);
		livroDeDetalhes(cheio, "adv");
		foto("5h_adversario_novo");
		// como jogar: as dez dicas
		livroDeDetalhes(real, "ajuda");
		foto("5i_ajuda");
		for (int k = 0; k < 10; k++)
			foto("5j_ajuda_" + k, k == 0 ? v.meio() - 20 : k < 5 ? v.esq() + 60 : v.dir() + (k == 5 ? 10 : VAO), v.topo() + 34 * (k % 5) + 8);
	}

	/** Entre dois botões da Rinha: eles ficam atrás do livro e ainda mostram a dica deles por cima. */
	private static final int VAO = 90;

	private void livroDeDetalhes(JsonObject estado, String aba) {
		palco.fazerNoCliente(mc -> {
			final TelaRinha t = new TelaRinha(estado.deepCopy());
			t.fecharBoasVindas();
			mc.setScreen(t);
			t.abrirDetalhes(aba);
		});
		// a faixa "VS" da abertura cobre o livro por quase 2 segundos de relógio
		final long fim = System.currentTimeMillis() + 2000;
		while (System.currentTimeMillis() < fim)
			palco.esperar(2);
	}

	/** A mensagem de quem acabou de escolher o primeiro galeto. */
	private void chegada() {
		palco.limpar();
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, new EquipeTreinador(List.of(), List.of(), true, false)));
		palco.esperar(5);
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new EscolhaInicial.Escolher("cocorrego")));
		palco.esperar(10);
		palco.conferirIgual(1, palco.noServidor(p -> EquipeTreinador.de(p).total()), "o inicial entrou no bando");
		foto("6a_chegada");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new br.galetocraft.estreia.Estreia.Resposta(false))); // sem estreia nas próximas cenas
		palco.esperar(3);
	}
}
