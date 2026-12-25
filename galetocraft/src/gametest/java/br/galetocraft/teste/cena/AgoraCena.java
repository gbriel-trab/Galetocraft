package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.tela.TelaCaderneta;
import br.galetocraft.client.tela.TelaCartela;
import br.galetocraft.client.tela.TelaGaletario;
import br.galetocraft.client.tela.TelaInicial;
import br.galetocraft.client.tela.TelaMapa;
import br.galetocraft.client.tela.TelaPlantel;
import br.galetocraft.client.tela.TelaRecados;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.desafio.Escada;
import br.galetocraft.jogador.Recados;
import br.galetocraft.jogador.Recados.Assunto;
import br.galetocraft.jogador.Recados.Recado;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.meta.Caderneta.Meta;
import br.galetocraft.meta.Proximo;
import br.galetocraft.spawn.AcessoVisitas;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.companheiro.Dupla;
import com.mojang.blaze3d.platform.InputConstants;
import br.galetocraft.vila.AcessoVilas;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * As duas primeiras orelhas do Galetário. O bilhete "Agora", do primeiro galeto até a festa: o passo certo, tudo cabendo na
 * página nas duas línguas, e o toque que abre a tela que ajuda. E os recados: guardados, contados na orelha, lidos, e o mapa
 * aberto no lugar de que falam.
 */
public final class AgoraCena implements CenaNoJogo {
	/** Lugares de mentira para o mapa; vazia fora desta cena. */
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
		passos("pt", true);
		Ponteiro.emIngles(palco, p -> passos("en", false));
		Ponteiro.telaGrande(palco, () -> {
			abrir(new Object[0]);
			palco.foto("grande");
		});
		noComeco();
		recados();
		limpo();
	}

	/** Como no primeiro dia: sem galeto, sem metas, sem plumas. */
	private void limpo() {
		DE_FORA.clear();
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoServidor(p -> {
			EquipeTreinador.gravar(p, EquipeTreinador.VAZIA);
			p.removeAttached(Plumas.TIPO);
			p.removeAttached(Descobertas.TIPO);
			p.removeAttached(Dupla.PEDIDOS);
			Escada.testePor(p, 0, 0);
			AcessoVilas.achou(p, null);
			AcessoVisitas.lendaLivre(p);
		});
		palco.comando("advancement revoke @p everything");
		palco.esperar(3);
	}

	// ---------------------------------------------------------------- o bilhete

	/** De passo em passo, como quem joga; {@code tocar} = o clique no bilhete abre a tela certa. */
	private void passos(String lingua, boolean tocar) {
		limpo();
		passo(lingua, "0_inicial", Proximo.INICIAL, tocar ? TelaInicial.class : null, -9);
		marcar(Meta.INICIAL);
		passo(lingua, "1_rinha", Proximo.RINHA, null, -9);
		marcar(Meta.RINHA);
		palco.bando("taturico:12");
		passo(lingua, "1_ajuda", Proximo.AJUDA, null, -9);
		palco.fazerNoServidor(p -> p.setAttached(Dupla.PEDIDOS, Map.of("mina", 1))); // apertou a tecla uma vez: já sabe
		palco.esperarAte(60, () -> palco.noCliente(mc -> Dupla.jaPediu(mc.player)));
		passo(lingua, "2_bando", Proximo.BANDO, tocar ? TelaGaletario.class : null, 1);
		palco.fazerNoServidor(p -> { // tem outro, mas no Plantel: em vez de capturar, é só trazer
			final EquipeTreinador eq = EquipeTreinador.de(p);
			EquipeTreinador.gravar(p, new EquipeTreinador(eq.equipe(), List.of(Palco.galeto("axococo:12", p.getRandom())), true, true));
		});
		palco.esperarAte(60, () -> palco.noCliente(mc -> !EquipeTreinador.de(mc.player).reservas().isEmpty()));
		passo(lingua, "2_bando_no_plantel", Proximo.BANDO, tocar ? TelaPlantel.class : null, -9);
		palco.bando("taturico:12", "axococo:12", "pirococo:12");
		passo(lingua, "3_sem_vila", Proximo.POLEIRO, null, -9); // ninguém falou de vila: ela pode nem existir neste mundo
		lugar("vila", 300, 40);
		passo(lingua, "3_vila", Proximo.VILA, tocar ? TelaMapa.class : null, -9);
		palco.fazerNoServidor(p -> AcessoVilas.achou(p, p.blockPosition().offset(300, 0, 40)));
		passo(lingua, "4_poleiro", Proximo.POLEIRO, null, -9);
		lugar("poleiro", 24, -9); // montou e não escolheu ninguém: não é para montar outro
		passo(lingua, "4_poleiro_vazio", Proximo.POLEIRO, tocar ? TelaMapa.class : null, -9);
		marcar(Meta.POLEIRO);
		passo(lingua, "5_bando_cheio", Proximo.BANDO, tocar ? TelaGaletario.class : null, 1);
		palco.bando("taturico:12", "axococo:12", "pirococo:12", "cocorrego:12", "esporoco:12");
		passo(lingua, "6_mestre", Proximo.MESTRE, tocar ? TelaGaletario.class : null, 3);
		if (tocar)
			palco.conferirIgual(0, TelaGaletario.testePlumaTocada(), "a página abre no lugar de um Mestre que falta");
		lugar("mestre", 85, -85);
		passo(lingua, "7_fogueira", Proximo.MESTRE, tocar ? TelaMapa.class : null, -9);
		plumas(6);
		passo(lingua, "8_plumas", Proximo.PLUMAS, tocar ? TelaMapa.class : null, -9);
		DE_FORA.removeIf(l -> l.tipo().equals("mestre")); // só sobrou a fogueira de quem ele acabou de vencer
		lugar("mestre", 12, -30, Textos.t("mapa.lugar.mestre", Mestres.nome(Plumas.MESTRES.getFirst())));
		passo(lingua, "8_fogueira_de_quem_perdeu", Proximo.PLUMAS, tocar ? TelaGaletario.class : null, 3);
		if (tocar)
			palco.conferirIgual(6, TelaGaletario.testePlumaTocada(), "e a página abre no lugar do Mestre que falta");
		plumas(7);
		passo(lingua, "9_noite", Proximo.NOITE, tocar ? TelaGaletario.class : null, 3);
		if (tocar)
			palco.conferirIgual(-1, TelaGaletario.testePlumaTocada(), "a página das plumas abre no botão de chamar os sete");
		marcar(Meta.NOITE);
		passo(lingua, "10_galetario", Proximo.GALETARIO, tocar ? TelaGaletario.class : null, 1);
		sabe(false);
		passo(lingua, "11_escada_primeira", Proximo.ESCADA, null, -9);
		palco.fazerNoServidor(p -> Escada.testePor(p, 17, 22));
		passo(lingua, "12_escada", Proximo.ESCADA, null, -9);
		palco.fazerNoServidor(p -> Escada.testePor(p, 30, 30));
		passo(lingua, "13_lenda", Proximo.LENDA, null, -9);
		palco.fazerNoServidor(AcessoVisitas::lendaDeOutro);
		passo(lingua, "13_lenda_de_outro", Proximo.FESTA, null, -9);
		palco.fazerNoServidor(AcessoVisitas::lendaLivre);
		passo(lingua, "13_lenda_livre", Proximo.LENDA, null, -9);
		sabe(true);
		palco.fazerNoServidor(p -> List.of(Meta.values()).stream().filter(m -> m != Meta.REVANCHE).forEach(m -> Caderneta.marcar(p, m)));
		palco.esperar(5);
		passo(lingua, "14_falta_uma_meta", Proximo.FESTA, null, -9);
		palco.conferir(palco.noCliente(mc -> ((TelaCaderneta) mc.screen).testeToque("agora")) == null, "ainda não é festa: o que falta está na própria página");
		marcar(Meta.REVANCHE);
		palco.esperar(5);
		if (tocar)
			passo(lingua, "14_festa", Proximo.FESTA, TelaCartela.class, -9);
		passo(lingua, "15_tudo", Proximo.FESTA, null, -9);
		for (Meta m : Meta.values()) {
			Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaCaderneta) mc.screen).testeToque(m.id())));
			palco.esperar(1);
			final int sobra = palco.noCliente(mc -> ((TelaCaderneta) mc.screen).testeSobra()[1]);
			palco.conferir(sobra >= 0, lingua + ": o texto de " + m.id() + " cabe na página (sobram " + sobra + " pontos)");
		}
	}

	/**
	 * @param abre a tela do outro lado do bilhete (null = não toca)
	 * @param aba  e, se é o Galetário, em que aba
	 */
	private void passo(String lingua, String nome, Proximo qual, @Nullable Class<? extends Screen> abre, int aba) {
		abrir(qual);
		palco.conferirIgual(qual, palco.noCliente(mc -> ((TelaCaderneta) mc.screen).testeAgora()), lingua + " " + nome + ": o bilhete diz o próximo passo");
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		palco.esperar(1);
		final int[] sobra = palco.noCliente(mc -> ((TelaCaderneta) mc.screen).testeSobra());
		palco.conferir(sobra[0] >= 0 && sobra[1] >= 0, lingua + " " + nome + ": as duas páginas cabem (sobram " + sobra[0] + " e " + sobra[1] + " pontos)");
		palco.foto(lingua + "_" + nome);
		if (abre == null)
			return;
		final double[] onde = palco.noCliente(mc -> ((TelaCaderneta) mc.screen).testeToque("agora"));
		palco.conferir(onde != null, nome + ": dá para tocar no bilhete");
		Ponteiro.clicar(palco, onde);
		palco.conferir(palco.noCliente(mc -> abre.isInstance(mc.screen) && (!(mc.screen instanceof TelaGaletario t) || t.testeAba() == aba)),
				nome + ": o toque abre " + abre.getSimpleName() + ", e abriu " + palco.tela());
		if (abre == TelaMapa.class)
			palco.conferirIgual(noChao(DE_FORA.getLast().onde()), noMeio(), nome + ": e o mapa abre no lugar de que o bilhete fala");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	/** Abre a página da Caderneta e espera o cliente saber do que acabou de mudar. */
	private void abrir(Object... qual) {
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaCaderneta()));
		Ponteiro.mover(palco, 2, 2);
		if (qual.length > 0)
			palco.esperarAte(60, () -> palco.noCliente(mc -> mc.screen instanceof TelaCaderneta t && t.testeAgora() == qual[0]));
		palco.esperar(3);
	}

	/** O bloco do meio do mapa aberto, e onde fica um lugar, sem a altura. */
	private List<Integer> noMeio() {
		return palco.noCliente(mc -> mc.screen instanceof TelaMapa m ? m.meio() : List.of());
	}

	private static List<Integer> noChao(BlockPos p) {
		return List.of(p.getX(), p.getZ());
	}

	private void marcar(Meta m) {
		palco.fazerNoServidor(p -> Caderneta.marcar(p, m));
	}

	private void plumas(int n) {
		palco.fazerNoServidor(p -> p.setAttached(Plumas.TIPO, Plumas.MESTRES.subList(0, n)));
	}

	private void lugar(String tipo, int dx, int dz) {
		lugar(tipo, dx, dz, Component.literal("Lugar de teste"));
	}

	private void lugar(String tipo, int dx, int dz, Component nome) {
		palco.fazerNoServidor(p -> DE_FORA.add(new Lugar(tipo, p.level().dimension(), p.blockPosition().offset(dx, 0, dz), nome)));
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> br.galetocraft.client.mapa.Mapa.lugares().stream().filter(l -> l.tipo().equals(tipo)).map(l -> l.nome().getString()).toList()
				.equals(List.of(nome.getString())))), "o mapa fica sabendo: " + tipo);
	}

	/** Todos capturados, com ou sem a Lenda. */
	private void sabe(boolean lenda) {
		final Map<String, Descobertas.Registro> m = new HashMap<>();
		for (Especie e : DadosGaletocraft.get().especies())
			if (lenda || !Regras.lendario(e.raridade()))
				m.put(e.id(), new Descobertas.Registro(true, List.of(), List.of()));
		palco.fazerNoServidor(p -> p.setAttached(Descobertas.TIPO, new Descobertas(m, Map.of())));
	}

	/** Na primeira página do Galetário, o bilhete curto; e o teclado chega nele. */
	private void noComeco() {
		limpo();
		marcar(Meta.INICIAL);
		palco.bando("taturico:12");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario(0)));
		palco.esperar(5);
		Ponteiro.mover(palco, 2, 2);
		palco.foto("comeco_pt");
		Ponteiro.emIngles(palco, p -> {
			palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario(0)));
			palco.esperar(5);
			palco.foto("comeco_en");
		});
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario(0)));
		palco.esperar(3);
		for (int vez = 0; vez < 10 && !palco.noCliente(mc -> ((TelaGaletario) mc.screen).testeTeclado()).equals("agora"); vez++) { // antes dele vem a roda dos elementos, na página da esquerda
			palco.contexto.getInput().pressKey(InputConstants.KEY_TAB);
			palco.esperar(2);
		}
		palco.conferirIgual("agora", palco.noCliente(mc -> ((TelaGaletario) mc.screen).testeTeclado()), "o Tab chega no bilhete");
		palco.foto("comeco_teclado");
		palco.contexto.getInput().pressKey(InputConstants.KEY_RETURN);
		palco.esperar(3);
		palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaCaderneta), "e o Enter abre a Caderneta");
		Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaCaderneta) mc.screen).testeToque(Meta.CADEIRA.id())));
		palco.esperar(3);
		palco.foto("meta_apontada");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	// ---------------------------------------------------------------- os recados

	private static List<Recado> dele(ServerPlayer p) {
		return Recados.de(p);
	}

	private void recados() {
		PlumasCena.ouvir();
		palco.fazerNoServidor(Recados::testeEsquecer);
		palco.esperar(3);
		tela();
		palco.foto("recados_vazio");
		palco.fazerNoCliente(mc -> mc.setScreen(null));

		palco.fazerNoServidor(p -> Recados.avisar(p, Assunto.RIVAL, Textos.t("rival.nasceu_no_teto", "Taturico", 3), net.minecraft.ChatFormatting.GOLD, false, p.blockPosition().offset(-200, 0, 90)));
		palco.esperar(5);
		palco.conferirIgual(1L, PlumasCena.leu(palco, "recados.primeiro", Component.keybind("key.galetocraft.galetario")), "o primeiro recado conta onde eles ficam guardados");
		palco.fazerNoServidor(p -> {
			final List<Component> textos = new ArrayList<>(List.of(Textos.t("mestres.chegou", Textos.t("comercio.rumo.1")), Textos.t("mato.reduto_cresceu.3", "Taturico"),
					Textos.t("plumas.pintou", Textos.t("mestres.do.braseiro"), 3), Textos.t("plumas.todas", Component.keybind("key.galetocraft.galetario")),
					Textos.t("pena_volta.deixou", "Taturico"), Textos.t("alas.ganhou", "Arcanos"), Textos.t("mato.voltou", "Pirocoó"), Textos.t("captura.pena_subiu", 3),
					Textos.t("nome.pegou", "Taturico"), Textos.t("cadeira.chegou", Mestres.nome("mare"))));
			final List<Assunto> assuntos = List.of(Assunto.MESTRE, Assunto.REDUTO, Assunto.PLUMA, Assunto.NOITE, Assunto.PENA, Assunto.ALA, Assunto.MATO, Assunto.PENA, Assunto.NOME, Assunto.CADEIRA);
			for (int i = 0; i < textos.size(); i++)
				Recados.guardar(p, assuntos.get(i), textos.get(i), i % 3 == 0 ? p.blockPosition().offset(60 + i, 0, -40) : null);
			for (Assunto a : Assunto.values())
				if (!assuntos.contains(a))
					Recados.guardar(p, a, Component.literal(a.id()), null);
		});
		palco.esperar(5);
		palco.conferirIgual(1L, PlumasCena.leu(palco, "recados.primeiro", Component.keybind("key.galetocraft.galetario")), "e só o primeiro");
		final int todos = palco.noServidor(p -> dele(p).size());
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario(1)));
		palco.esperar(3);
		palco.foto("recados_orelha_com_ponto");
		tela();
		palco.conferirIgual(todos, palco.noCliente(mc -> ((TelaRecados) mc.screen).testeNovos()), "todos aparecem como novos");
		palco.conferirIgual(0, palco.noServidor(Recados::novos), "abrir a página é ler");
		palco.foto("recados_pt");
		for (int i = 0; i < 12; i++) // até o mais velho
			palco.contexto.getInput().scroll(-1);
		palco.esperar(3);
		palco.foto("recados_pt_mais_velhos");

		// o que tem lugar abre o mapa nele, e fechar o mapa volta para os recados
		final int qual = palco.noServidor(p -> {
			final List<Recado> l = dele(p);
			int i = l.size() - 1;
			while (l.get(i).onde().isEmpty())
				i--;
			return i;
		});
		final double[] onde = palco.noCliente(mc -> ((TelaRecados) mc.screen).testeToque("recado_" + qual));
		palco.conferir(onde != null, "o recado do rival tem lugar e se toca");
		Ponteiro.mover(palco, onde);
		palco.esperar(3);
		palco.foto("recados_apontado");
		Ponteiro.clicar(palco, onde);
		palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaMapa), "o toque abre o mapa, e abriu " + palco.tela());
		palco.conferirIgual(noChao(palco.noServidor(p -> dele(p).get(qual).onde().orElseThrow().pos())), noMeio(), "e abre no lugar de que o recado fala");
		palco.esperar(5);
		palco.foto("recados_no_mapa");
		palco.contexto.getInput().pressKey(InputConstants.KEY_ESCAPE);
		palco.esperar(3);
		palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaRecados), "fechar o mapa volta para os recados, e voltou para " + palco.tela());
		palco.conferirIgual(0, palco.noCliente(mc -> ((TelaRecados) mc.screen).testeNovos() - todos), "o que era novo continua marcado enquanto a página está aberta");
		tela();
		palco.conferirIgual(0, palco.noCliente(mc -> ((TelaRecados) mc.screen).testeNovos()), "na próxima vez, nada mais é novo");
		Ponteiro.emIngles(palco, p -> {
			tela();
			palco.foto("recados_en");
		});
		deOutraDimensao();
		for (int i = 0; i < 30; i++)
			palco.fazerNoServidor(p -> Recados.guardar(p, Assunto.AVISO, Component.literal("a"), null));
		palco.conferirIgual(20, palco.noServidor(p -> dele(p).size()), "ficam os vinte mais novos");
		palco.fazerNoServidor(Recados::testeEsquecer);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	/** O recado de um lugar do Nether: daqui o mapa não chega lá, então ele não se toca, e a dica conta por quê. */
	private void deOutraDimensao() {
		palco.fazerNoServidor(p -> Recados.guardarEm(p, Assunto.REDUTO, Component.literal("Lá embaixo"), GlobalPos.of(Level.NETHER, new BlockPos(8, 70, 8))));
		palco.esperar(5);
		tela();
		final double[] onde = palco.noCliente(mc -> ((TelaRecados) mc.screen).testeToque("recado_0"));
		palco.conferirIgual(null, palco.noCliente(mc -> ((TelaRecados) mc.screen).testeDica()), "sem apontar para nada, nenhuma dica");
		Ponteiro.clicar(palco, onde);
		palco.esperar(3);
		palco.foto("recados_outra_dimensao");
		palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaRecados t && t.testeDica() != null), "o recado de outra dimensão não abre o mapa, e a dica conta que foi lá: " + palco.tela());
	}

	private void tela() {
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaRecados()));
		Ponteiro.mover(palco, 2, 2);
		palco.esperar(8);
	}
}
