package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import com.mojang.blaze3d.platform.InputConstants;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.BandosProntos;
import br.galetocraft.captura.Caixas;
import br.galetocraft.captura.Capas;
import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.FiltroPlantel;
import br.galetocraft.captura.OrganizarBando;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.tela.TelaCaixa;
import br.galetocraft.client.tela.TelaCapa;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.galo.Individuo;
import br.galetocraft.jogador.Preferencias;
import br.galetocraft.meta.Caderneta.Meta;
import br.galetocraft.regiao.Andancas;
import br.galetocraft.regiao.Regioes;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** O Bando e a Caixa usados com o mouse e o teclado de verdade: mover, favoritar, buscar, filtrar, Bandos prontos, rolar e fechar. */
@SuppressWarnings("UnstableApiUsage")
public final class PlantelCena implements CenaNoJogo {
	private static final List<String> CINCO = List.of("taturico:12", "axococo:9", "vagalo:30", "pirococo:41", "cocorak:7");
	private static final List<Elemento> FILTROS = List.copyOf(DadosGaletocraft.get().elementosDosGaletos());

	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		metas();
		teclas();
		mover();
		estrela();
		buscaEFiltro();
		prontos();
		capaEOrdem();
		pedidosFalsos();
		dividir();
		trezentos();
		telaGrande();
		palco.fazerNoServidor(p -> p.setAttached(Preferencias.TIPO, java.util.Map.of()));
		palco.esperar(10);
	}

	// ---------------------------------------------------------------- metas da caderneta

	private void metas() {
		palco.comando("advancement revoke @p everything"); // as cenas de antes já cumpriram algumas
		equipe(List.of("taturico:12"), List.of());
		palco.conferir(feita(Meta.INICIAL), "escolheu o primeiro galeto: meta do inicial");
		palco.conferir(!feita(Meta.BANDO) && !feita(Meta.PENA) && !feita(Meta.NOTURNO), "as outras ainda não");
		capturar("cocorrego");
		palco.conferir(feita(Meta.PENA) && !feita(Meta.NOTURNO), "captura de dia: meta da Pena, e só ela");
		palco.comando("time set midnight");
		palco.esperar(5);
		capturar("vagalo");
		palco.conferir(feita(Meta.NOTURNO), "captura de noite: meta da noite");
		palco.conferir(!feita(Meta.BANDO), "três no Bando: ainda não");
		capturar("axococo");
		capturar("cocorak");
		palco.conferir(feita(Meta.BANDO), "cinco no Bando: meta do Bando");
		palco.comando("time set noon");
		palco.esperar(5);
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
	}

	private boolean feita(Meta m) {
		return palco.noServidor(p -> p.getAdvancements().getOrStartProgress(
				p.level().getServer().getAdvancements().get(GaletocraftMod.id("caderneta/" + m.id()))).isDone());
	}

	private void capturar(String especie) {
		palco.fazerNoServidor(p -> {
			final var esp = DadosGaletocraft.get().especie(especie);
			CapturaPena.guardar(p, esp, Individuo.novo(esp, p.getRandom(), 5), false);
		});
	}

	// ---------------------------------------------------------------- teclas

	private void teclas() {
		final var teclado = palco.contexto.getInput();
		equipe(CINCO, List.of("salambrasa:14", "wukoco:60", "espinhoco:3"));
		teclado.pressKey(GaletocraftClient.TECLA_EQUIPE);
		palco.conferirIgual("TelaEquipe", palco.tela(), "G abre o Bando");
		fecha(GaletocraftClient.TECLA_EQUIPE, "G fecha o Bando");
		teclado.pressKey(GaletocraftClient.TECLA_GALETARIO);
		palco.conferirIgual("TelaGaletario", palco.tela(), "H abre o Galetário");
		fecha(GaletocraftClient.TECLA_GALETARIO, "H fecha o Galetário");

		abrirPlantel();
		fecha(GaletocraftClient.TECLA_EQUIPE, "G fecha a Caixa");
		abrirPlantel();
		mover("ninho", 1);
		teclado.pressMouse(1);
		palco.conferirIgual("TelaGaleto", palco.tela(), "o botão direito abre a ficha");
		fecha(GaletocraftClient.TECLA_EQUIPE, "G fecha a ficha aberta a partir do Plantel");

		abrirPlantel();
		mover("ninho", 1);
		teclado.pressMouse(1);
		teclado.pressKey(InputConstants.KEY_ESCAPE);
		palco.conferirIgual("TelaCaixa", palco.tela(), "Esc na ficha volta à Caixa");
		teclado.pressKey(InputConstants.KEY_ESCAPE);
		palco.conferirIgual("nenhuma", palco.tela(), "Esc na Caixa fecha");
		abrirPlantel();
		clicar("voltar", 0);
		palco.conferirIgual("nenhuma", palco.tela(), "a seta fecha a Caixa");
		teclado.pressKey(GaletocraftClient.TECLA_EQUIPE);
		teclado.pressKey(GaletocraftClient.TECLA_GALETARIO);
		palco.conferirIgual("TelaGaletario", palco.tela(), "H no Bando vai para o Galetário");
		fecha(GaletocraftClient.TECLA_GALETARIO, "e H de novo fecha");

		// a tecla que o jogador escolheu, no teclado ou no mouse
		for (InputConstants.Key nova : List.of(InputConstants.Type.KEYSYM.getOrCreate(InputConstants.KEY_K), InputConstants.Type.MOUSE.getOrCreate(4))) {
			trocarTecla(nova);
			teclado.pressKey(InputConstants.KEY_G);
			palco.conferirIgual("nenhuma", palco.tela(), "com a tecla trocada, G não abre mais");
			abrirPlantel();
			teclado.pressKey(InputConstants.KEY_G);
			palco.conferirIgual("TelaCaixa", palco.tela(), "nem fecha");
			fecha(GaletocraftClient.TECLA_EQUIPE, "a tecla nova (" + nova.getName() + ") fecha");
		}
		trocarTecla(InputConstants.Type.KEYSYM.getOrCreate(InputConstants.KEY_G));
	}

	private void trocarTecla(InputConstants.Key nova) {
		palco.fazerNoCliente(mc -> {
			GaletocraftClient.TECLA_EQUIPE.setKey(nova);
			KeyMapping.resetMapping();
		});
	}

	/** A tecla fecha a tela e ela não abre de novo sozinha. */
	private void fecha(KeyMapping tecla, String oQue) {
		palco.contexto.getInput().pressKey(tecla);
		final String agora = palco.tela();
		palco.esperar(5);
		palco.conferir("nenhuma".equals(agora) && "nenhuma".equals(palco.tela()), oQue + " (" + agora + ", depois " + palco.tela() + ")");
	}

	// ---------------------------------------------------------------- mover

	private void mover() {
		List<UUID> t = equipe(List.of("taturico:12", "axococo:9", "vagalo:30"), List.of("cocorak:7", "pirococo:41", "salambrasa:14"));
		final UUID a = t.get(0), b = t.get(1), c = t.get(2), d = t.get(3), e = t.get(4), f = t.get(5);
		abrirPlantel();
		mover("ninho", ninho(d));
		palco.esperar(3);
		palco.foto("tres");
		arrastar("ninho", ninho(d), "vaga", 3, null);
		igual(List.of(a, b, c, d), "arrastar de um ninho para a vaga livre põe no Bando");
		clicar("vaga", 1);
		clicar("ninho", ninho(e));
		igual(List.of(a, e, c, d), "clicar num do Bando e depois num ninho troca os dois");
		clicar("ninho", ninho(b));
		clicar("vaga", 0);
		igual(List.of(b, e, c, d), "e no sentido contrário também");
		arrastar("vaga", 0, "vaga", 2, () -> palco.foto("ordem"));
		igual(List.of(c, e, b, d), "arrastar dentro do Bando troca a ordem");
		arrastar("vaga", 3, "placa", 0, () -> palco.foto("guardar"));
		igual(List.of(c, e, b), "arrastar para a placa guarda na Caixa");
		arrastar("vaga", 2, "ninho", 20, null);
		igual(List.of(c, e), "arrastar para um ninho vazio também");
		palco.conferirIgual(20, vaga(b), "e ele fica no ninho em que foi solto");
		clicarComShift("ninho", ninho(f));
		igual(List.of(c, e, f), "Shift + clique leva do Plantel");
		clicarComShift("vaga", 1);
		igual(List.of(c, f), "Shift + clique guarda do Bando");

		clicar("vaga", 1);
		clicarDuasVezes("placa", 0);
		igual(List.of(c), "dois cliques na placa antes do desenho seguinte guardam uma vez só");
		clicarComShift("ninho", ninho(f));
		palco.esperar(8);
		clicar("vaga", 1);
		clicarDuasVezes("ninho", 21); // no 20 mora o segundo, desde o arrastar lá de cima
		igual(List.of(c), "e num ninho vazio também");
		clicarComShift("ninho", ninho(f));
		igual(List.of(c, f), "e o Plantel segue funcionando");

		clicar("vaga", 0);
		palco.contexto.getInput().pressMouse(1);
		clicar("ninho", ninho(e));
		palco.contexto.getInput().pressMouse(1);
		igual(List.of(c, f), "o botão direito desiste de mover");
		clicar("vaga", 0);
		mouse(new int[] { 2, 2 });
		palco.contexto.getInput().pressMouse(0);
		igual(List.of(c, f), "solto fora de tudo, volta para onde estava");
		final int antesE = vaga(e), antesB = vaga(b);
		arrastar("ninho", ninho(e), "ninho", ninho(b), null);
		igual(List.of(c, f), "de um ninho para outro, o Bando não muda");
		palco.conferirIgual(List.of(antesE, antesB), List.of(vaga(b), vaga(e)), "e os dois trocam de ninho");

		clicarComShift("vaga", 1);
		clicarComShift("vaga", 0);
		palco.esperar(2);
		palco.foto("ultimo");
		igual(List.of(c), "o último do Bando não pode ser guardado");
		equipe(CINCO, List.of("cocorak:7", "pirococo:41"));
		final List<UUID> cheio = bando();
		clicarComShift("ninho", 0);
		palco.esperar(2);
		palco.foto("cheio");
		igual(cheio, "com o Bando cheio, Shift + clique não leva ninguém");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	// ---------------------------------------------------------------- estrela

	private void estrela() {
		equipe(CINCO, muitos(60));
		abrirPlantel();
		palco.foto("sessenta");
		final UUID um = visiveis().get(14).id();
		clicar("estrela", EquipeTreinador.VAGAS_EQUIPE + 14);
		palco.esperar(15);
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).achar(um).memoria().favorito()), "clicar na estrela marca o favorito");
		palco.conferirIgual(um, visiveis().get(14).id(), "e ele continua no ninho dele");
		palco.conferir(palco.noServidor(p -> !EquipeTreinador.de(p).achar(um).podeSair() && EquipeTreinador.de(p).sem(um) == null),
				"o servidor não deixa o favorito sair da equipe (soltar ou trocar)");
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).sem(EquipeTreinador.de(p).reservas().get(30).id()) != null), "os outros podem sair");
		clicar("estrela", 3);
		palco.esperar(5);
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).equipe().get(3).memoria().favorito()), "no Bando a estrela também vale");
		for (int i : new int[] { 9, 20, 27 }) {
			clicar("estrela", EquipeTreinador.VAGAS_EQUIPE + i);
			palco.esperar(15);
		}
		mover("vaga", 3);
		palco.esperar(3);
		palco.foto("favoritos");
		mover("estrela", EquipeTreinador.VAGAS_EQUIPE + 14);
		palco.esperar(3);
		palco.foto("estrela_mouse");
		clicar("estrela", EquipeTreinador.VAGAS_EQUIPE + 14);
		palco.esperar(15);
		palco.conferir(palco.noServidor(p -> !EquipeTreinador.de(p).achar(um).memoria().favorito()), "clicar de novo tira a estrela");
	}

	// ---------------------------------------------------------------- a cara da caixa e a ordem

	private void capaEOrdem() {
		equipe(CINCO, muitos(24));
		palco.fazerNoServidor(p -> Andancas.testeGuardar(p, java.util.Set.of(Regioes.de("bosque").biomas().getFirst())));
		palco.fazerNoCliente(mc -> TelaCaixa.testeCaixa(0));
		abrirPlantel();
		// quem tem de continuar lá é quem o servidor guarda; a tela só sabe deles depois de se desenhar uma vez
		final List<UUID> antes = palco.noServidor(p -> EquipeTreinador.de(p).reservas().stream().map(Guardado::id).toList());
		palco.conferirIgual(24, antes.size(), "os vinte e quatro estão guardados");
		palco.conferir(palco.esperarAte(40, () -> visiveis().size() == antes.size()), "a caixa mostra todos");
		final java.util.Set<String> ordens = new java.util.HashSet<>();
		for (Capas.Ordem o : Capas.Ordem.values()) {
			clicar("ordenar", 0);
			palco.esperar(o == Capas.Ordem.NIVEL ? 4 : 14);
			if (o == Capas.Ordem.NIVEL) { // no meio do voo
				palco.foto("arrumando");
				palco.esperar(12);
			}
			final List<Guardado> agora = visiveis();
			palco.conferirIgual(java.util.Set.copyOf(antes), java.util.Set.copyOf(agora.stream().map(Guardado::id).toList()), o + ": ninguém some nem aparece");
			palco.conferirIgual(IntStream.range(0, agora.size()).boxed().toList(), agora.stream().map(g -> vaga(g.id())).toList(), o + ": todos nos primeiros lugares");
			ordens.add(agora.stream().map(Guardado::id).toList().toString());
			if (o == Capas.Ordem.NUMERO)
				palco.conferir(emOrdem(agora, g -> DadosGaletocraft.get().especie(g.especie()).lugar()), "na ordem do Galetário");
			if (o == Capas.Ordem.NIVEL)
				palco.conferir(emOrdem(agora, g -> -g.individuo().nivel()), "do nível mais alto ao mais baixo");
			palco.foto("ordem_" + o.name().toLowerCase(java.util.Locale.ROOT));
		}
		palco.conferirIgual(Capas.Ordem.values().length, ordens.size(), "cada clique dá uma ordem diferente");

		clicar("capa", 0);
		palco.esperar(4);
		palco.conferirIgual("TelaCapa", palco.tela(), "o nome na faixa abre a cara da caixa");
		naCapa("fundo.bosque");
		naCapa("nome");
		palco.contexto.getInput().typeChars("Os Iniciais");
		naCapa("fundo.neve"); // nunca foi lá: o clique não escolhe
		palco.esperar(4);
		palco.foto("capa");
		naCapa("pronto");
		palco.esperar(12);
		palco.conferirIgual("TelaCaixa", palco.tela(), "Pronto volta para a Caixa");
		palco.conferirIgual(new Capas.Capa(0, "Os Iniciais", "bosque"), palco.noServidor(p -> Capas.de(p, 0)), "o servidor guarda o nome e a paisagem");
		palco.conferirIgual(new Capas.Capa(0, "Os Iniciais", "bosque"), palco.noCliente(mc -> Capas.de(mc.player, 0)), "e a tela fica sabendo");
		palco.foto("com_capa");
		clicar("quadro", 0);
		palco.esperar(4);
		palco.foto("quadro_com_capa");
		clicar("quadro", 0);
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Capas.Mudar(new Capas.Capa(1, "§cMuito comprido demais para caber", "neve"))));
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Capas.Mudar(new Capas.Capa(-3, "x", ""))));
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Capas.Mudar(new Capas.Capa(99_999, "x", ""))));
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Capas.Arrumar(0, 77)));
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Capas.Arrumar(-1, 0)));
		palco.esperar(8);
		palco.conferirIgual(new Capas.Capa(1, Capas.limpar("cMuito comprido demais para caber"), ""), palco.noServidor(p -> Capas.de(p, 1)), "sem cor no nome, sem passar do tamanho e sem a paisagem que não conhece");
		palco.conferir(palco.noServidor(p -> Capas.de(p, -3).nome().isEmpty() && Capas.de(p, 99_999).nome().isEmpty()), "caixa que não existe não ganha capa");
		palco.conferirIgual(24, palco.noServidor(p -> EquipeTreinador.de(p).reservas().size()), "pedido torto não mexe em ninguém");
		palco.fazerNoServidor(p -> Capas.testeGuardar(p, List.of()));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private static boolean emOrdem(List<Guardado> l, java.util.function.ToIntFunction<Guardado> chave) {
		return IntStream.range(1, l.size()).allMatch(i -> chave.applyAsInt(l.get(i - 1)) <= chave.applyAsInt(l.get(i)));
	}

	/** Clica numa parte da tela da capa, com o mouse de verdade. */
	private void naCapa(String parte) {
		final double[] onde = palco.noCliente(mc -> ((TelaCapa) mc.screen).testeToque(parte));
		if (onde == null)
			return;
		mouse(new int[] { (int) onde[0], (int) onde[1] });
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(2);
	}

	// ---------------------------------------------------------------- busca e filtro

	private void buscaEFiltro() {
		final var teclado = palco.contexto.getInput();
		palco.fazerNoServidor(p -> {
			EquipeTreinador.gravar(p, new EquipeTreinador(EquipeTreinador.de(p).equipe(), EquipeTreinador.de(p).reservas().stream().map(g ->
					"cocorrego".equals(g.especie()) ? g.comMemoria(g.memoria().comApelido("Zé da Chuva")) : "vagalo".equals(g.especie()) ? g.comMemoria(g.memoria().comApelido("#teimoso")) : g)
					.toList(), true, true));
		});
		palco.esperar(10);
		final List<Guardado> todos = palco.noServidor(p -> EquipeTreinador.de(p).reservas());
		clicar("busca", 0);
		teclado.typeChars("PIROCOCÓ");
		palco.esperar(3);
		palco.conferir(!visiveis().isEmpty() && visiveis().stream().allMatch(g -> g.especie().equals("pirococo"))
				&& visiveis().size() == todos.stream().filter(g -> g.especie().equals("pirococo")).count(), "busca por espécie sem ligar para acento nem maiúscula");
		clicar("limpar", 0);
		palco.conferirIgual(Caixas.LUGARES, visiveis().size(), "o × limpa a busca");
		clicar("busca", 0);
		teclado.pressKey(GaletocraftClient.TECLA_EQUIPE);
		teclado.typeChars("g");
		palco.esperar(3);
		palco.conferirIgual("TelaCaixa", palco.tela(), "escrever a letra da tecla na busca não fecha a tela");
		palco.conferir(!visiveis().isEmpty() && visiveis().size() < todos.size() && visiveis().stream().allMatch(g -> nome(g).contains("g")), "e a letra entra na busca");
		clicar("limpar", 0);
		clicar("busca", 0);
		teclado.typeChars("chuva ze");
		palco.esperar(3);
		palco.foto("busca_apelido");
		palco.conferir(!visiveis().isEmpty() && visiveis().stream().allMatch(g -> g.especie().equals("cocorrego")), "busca pelo apelido escrito");
		clicar("limpar", 0);
		clicar("busca", 0);
		teclado.typeChars(palco.noCliente(mc -> Apelidos.apelido(Textos.Lingua.daTela(), todos.stream().filter(g -> g.especie().equals("vagalo")).findFirst().orElseThrow())));
		palco.esperar(3);
		palco.conferir(!visiveis().isEmpty() && visiveis().stream().allMatch(g -> g.especie().equals("vagalo")), "busca pelo apelido pronto, na língua da tela");
		mover("ninho", 0);
		palco.esperar(3);
		palco.foto("apelido_mouse");
		clicar("limpar", 0);
		clicar("busca", 0);
		teclado.typeChars("xyz");
		palco.esperar(3);
		palco.foto("ninguem");
		palco.conferir(visiveis().isEmpty(), "busca sem ninguém");
		clicar("limpar", 0);

		for (int i = 0; i < FILTROS.size(); i++) {
			clicar("filtro", i + 1);
			palco.esperar(2);
			final Elemento e = FILTROS.get(i);
			final long tem = todos.stream().filter(g -> DadosGaletocraft.get().especie(g.especie()).elementos().contains(e)).count();
			palco.conferir(visiveis().stream().allMatch(g -> DadosGaletocraft.get().especie(g.especie()).elementos().contains(e)) && visiveis().size() == Math.min(tem, Caixas.LUGARES) && tem > 0,
					"filtro de " + e + ": " + visiveis().size() + " galetos");
			if (e == Elemento.TERRA) {
				clicar("busca", 0);
				teclado.typeChars("cóc");
				mover("filtro", i + 1);
				palco.esperar(3);
				palco.foto("busca_e_filtro");
				clicar("limpar", 0);
			}
		}
		palco.conferir(todos.stream().allMatch(g -> FILTROS.stream().anyMatch(DadosGaletocraft.get().especie(g.especie()).elementos()::contains)), "todo galeto aparece em algum filtro");
		clicar("filtro", 0);
		palco.conferirIgual(Caixas.LUGARES, visiveis().size(), "o ícone de todos tira o filtro");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private static String nome(Guardado g) {
		return FiltroPlantel.simples(Apelidos.nome(g).getString());
	}

	// ---------------------------------------------------------------- Bandos prontos

	private void prontos() {
		final List<UUID> t = equipe(CINCO, List.of("cocorak:7", "salambrasa:14", "wukoco:60"));
		final UUID d = t.get(5), e = t.get(6);
		abrirPlantel();
		final List<UUID> primeiro = bando();
		mover("pronto", 0);
		palco.esperar(3);
		palco.foto("pronto_vazio");
		clicar("pronto", 0);
		palco.esperar(5);
		palco.conferirIgual(primeiro, palco.noServidor(p -> BandosProntos.de(p, 0)), "clicar num Bando pronto vazio guarda o de agora");
		clicarComShift("vaga", 4);
		palco.esperar(8);
		arrastar("vaga", 0, "ninho", ninho(d), null);
		palco.esperar(8);
		arrastar("vaga", 1, "ninho", ninho(e), null);
		palco.esperar(8);
		final List<UUID> segundo = bando();
		palco.conferir(!segundo.equals(primeiro) && segundo.size() == 4, "outro time, com quatro");
		clicar("guardar", 1);
		palco.esperar(8);
		palco.conferirIgual(segundo, palco.noServidor(p -> BandosProntos.de(p, 1)), "o botão guarda o segundo");
		clicar("pronto", 0);
		igual(primeiro, "um clique volta ao primeiro time, na mesma ordem");
		palco.conferirIgual(8, palco.noServidor(p -> EquipeTreinador.de(p).total()), "ninguém se perde na troca");
		clicar("pronto", 1);
		igual(segundo, "e outro clique traz o segundo");
		mover("pronto", 0);
		palco.esperar(3);
		palco.foto("pronto_mouse");

		clicar("guardar", 0);
		palco.esperar(3);
		palco.foto("pronto_certeza");
		palco.conferirIgual(primeiro, palco.noServidor(p -> BandosProntos.de(p, 0)), "gravar por cima pede um segundo clique");
		mover("vaga", 0);
		palco.esperar(3);
		clicar("guardar", 0);
		palco.esperar(3);
		palco.conferirIgual(primeiro, palco.noServidor(p -> BandosProntos.de(p, 0)), "tirar o mouse desiste");
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(5);
		palco.conferirIgual(segundo, palco.noServidor(p -> BandosProntos.de(p, 0)), "o segundo clique grava");
		clicar("pronto", 0);
		palco.esperar(3);

		// quem saiu da equipe deixa a vaga vazia
		palco.fazerNoServidor(p -> {
			p.setAttached(BandosProntos.TIPO, List.of(primeiro, segundo, List.of(UUID.randomUUID(), UUID.randomUUID())));
			EquipeTreinador.gravar(p, EquipeTreinador.de(p).sem(primeiro.get(1)));
		});
		palco.esperar(8);
		mouse(new int[] { 2, 2 });
		palco.esperar(3);
		palco.foto("pronto_falta_um");
		clicar("pronto", 2);
		igual(segundo.stream().filter(id -> !id.equals(primeiro.get(1))).toList(), "se não sobrou ninguém do Bando pronto, não troca");
		clicar("pronto", 0);
		igual(primeiro.stream().filter(id -> !id.equals(primeiro.get(1))).toList(), "sem um deles, entram os outros quatro na ordem");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	/** O que uma tela honesta nunca manda: o servidor ignora. */
	private void pedidosFalsos() {
		equipe(CINCO, List.of("cocorak:7", "salambrasa:14"));
		final String antes = estado();
		final List<UUID> b = bando();
		final UUID r = palco.noServidor(p -> EquipeTreinador.de(p).reservas().get(0).id()), r2 = palco.noServidor(p -> EquipeTreinador.de(p).reservas().get(1).id());
		for (CustomPacketPayload falso : new CustomPacketPayload[] { new BandosProntos.Pedido(true, -1), new BandosProntos.Pedido(true, 3), new BandosProntos.Pedido(false, -1),
				new BandosProntos.Pedido(false, Integer.MAX_VALUE), new BandosProntos.Pedido(false, 2), new OrganizarBando.Pedido("trocar", r, r2),
				new OrganizarBando.Pedido("trocar", b.get(0), UUID.randomUUID()), new OrganizarBando.Pedido("trocar", b.get(0), b.get(0)), new OrganizarBando.Pedido("levar", r, r),
				new OrganizarBando.Pedido("favorito", UUID.randomUUID(), r), new OrganizarBando.Pedido("soltar", r, r), new OrganizarBando.Pedido("", r, r),
				new Caixas.Pedido(b.get(0), -1), new Caixas.Pedido(b.get(0), Integer.MAX_VALUE), new Caixas.Pedido(b.get(0), Caixas.MINIMO * Caixas.LUGARES), new Caixas.Pedido(UUID.randomUUID(), 3), new Caixas.Pedido(r, 0) })
			palco.fazerNoCliente(mc -> ClientPlayNetworking.send(falso));
		palco.esperar(10);
		palco.conferirIgual(antes, estado(), "pedidos falsos não mudam nada");

		// no meio de uma Rinha nada muda
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.conferir(LutaDeTeste.contraIndomado(palco, "cocorrego:12") && palco.noServidor(GerenciadorRinhas::emRinha), "Rinha aberta");
		for (CustomPacketPayload pedido : new CustomPacketPayload[] { new BandosProntos.Pedido(true, 0), new OrganizarBando.Pedido("trocar", b.get(0), r),
				new OrganizarBando.Pedido("guardar", b.get(4), r), new OrganizarBando.Pedido("frente", b.get(4), r), new OrganizarBando.Pedido("favorito", r, r), new Caixas.Pedido(b.get(4), 9) })
			palco.fazerNoCliente(mc -> ClientPlayNetworking.send(pedido));
		palco.esperar(10);
		palco.conferirIgual(antes, estado(), "durante a Rinha o Bando não muda");
		palco.comando("kill @e[type=!player]");
		palco.esperarAte(200, () -> !palco.noServidor(GerenciadorRinhas::emRinha));
		palco.limpar();
	}

	private String estado() {
		return palco.noServidor(p -> EquipeTreinador.de(p).todos().stream().map(g -> g.id() + (g.memoria().favorito() ? "*" : "")).toList() + " "
				+ EquipeTreinador.de(p).equipe().size() + " " + IntStream.range(0, 3).mapToObj(i -> BandosProntos.de(p, i)).toList());
	}

	// ---------------------------------------------------------------- Bando: dividir XP, apelido, sem Pena

	private void dividir() {
		equipe(CINCO, muitos(12));
		palco.fazerNoServidor(p -> {
			EquipeTreinador eq = EquipeTreinador.de(p);
			final List<Guardado> b = new ArrayList<>(eq.equipe());
			for (int i = 0; i < b.size(); i++) {
				final Individuo ind = b.get(i).individuo();
				final long falta = DadosGaletocraft.get().xpTotal(ind.nivel() + 1) - DadosGaletocraft.get().xpTotal(ind.nivel());
				ind.ganharXp((int) (falta * (i + 1) / 6));
			}
			b.set(0, b.get(0).comMemoria(b.get(0).memoria().comApelido("#teimoso")));
			b.set(3, b.get(3).comMemoria(b.get(3).memoria().comApelido("Comedor de Milho")));
			EquipeTreinador.gravar(p, new EquipeTreinador(List.copyOf(b), eq.reservas(), true, true));
			if (!p.getInventory().contains(i -> i.is(ModItens.PENA_CAPTURA)))
				p.getInventory().add(new ItemStack(ModItens.PENA_CAPTURA));
		});
		palco.esperar(5);
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_EQUIPE);
		mouse(new int[] { 2, 2 });
		palco.esperar(3);
		palco.foto("bando");
		// no jeito simples a placa nem aparece
		palco.conferir(palco.noCliente(mc -> ((br.galetocraft.client.tela.TelaBase) mc.screen).testeToque("dividir")) == null, "no jeito simples a placa de dividir XP fica guardada");
		palco.fazerNoCliente(mc -> br.galetocraft.client.Opcoes.detalhes(true));
		palco.esperar(3);
		final double[] placa = palco.noCliente(mc -> ((br.galetocraft.client.tela.TelaBase) mc.screen).testeToque("dividir"));
		mouse(new int[] { (int) placa[0], (int) placa[1] });
		palco.esperar(3);
		palco.foto("dividir_ligado");
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(8);
		palco.foto("dividir_desligado");
		palco.conferir(palco.noServidor(p -> !Preferencias.de(p, Preferencias.DIVIDIR_XP)), "a placa Dividir XP desliga no servidor");
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(8);
		palco.conferir(palco.noServidor(p -> Preferencias.de(p, Preferencias.DIVIDIR_XP)), "e liga de novo");
		palco.fazerNoCliente(mc -> br.galetocraft.client.Opcoes.detalhes(false));
		// sem a Pena, o Bando diz como ela volta
		palco.comando("clear @p galetocraft:pena_captura");
		mouse(palco.noCliente(mc -> new int[] { (mc.screen.width + 378) / 2 - 18, (mc.screen.height - 166) / 2 + 6 }));
		palco.esperar(8);
		palco.foto("sem_pena");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	// ---------------------------------------------------------------- 300 galetos

	private void trezentos() {
		equipe(CINCO, muitos(295));
		TelaCaixa.testeCaixa(0);
		abrirPlantel();
		final var mao = palco.contexto.getInput();
		final List<UUID> r = palco.noServidor(p -> EquipeTreinador.de(p).reservas().stream().map(Guardado::id).toList());
		palco.esperarAte(60, () -> ids().size() == 30); // trezentos chegam em pedaços
		palco.conferirIgual(r.subList(0, 30), ids(), "a primeira caixa tem os trinta primeiros");
		mover("ninho", 16);
		mao.scroll(-1);
		mao.scroll(-1);
		palco.esperar(2);
		palco.conferirIgual(r.subList(60, 90), ids(), "a roda passa uma caixa por vez");
		palco.foto("trezentos");
		clicar("depois", 0);
		palco.esperar(1);
		palco.conferirIgual(r.subList(90, 120), ids(), "a seta da direita passa para a seguinte");
		clicar("antes", 0);
		clicar("antes", 0);
		palco.esperar(1);
		palco.conferirIgual(1, TelaCaixa.caixa(), "e a da esquerda volta");
		clicar("quadro", 0);
		mover("caixa", 9);
		palco.esperar(3);
		palco.foto("quadro");
		clicar("caixa", 9);
		palco.esperar(2);
		palco.conferirIgual(r.subList(270, 295), ids(), "o quadro leva direto à décima caixa, com os vinte e cinco que sobraram");
		palco.foto("trezentos_fim");
		TelaCaixa.testeCaixa(0);
		palco.esperar(1);
		clicar("antes", 0);
		palco.esperar(2);
		palco.conferirIgual(49, TelaCaixa.caixa(), "antes da primeira vem a última: são cinquenta caixas");
		palco.conferir(ids().isEmpty(), "e ela está vazia");

		// levar para outra caixa sem largar: parado na seta com o botão apertado, e solto numa caixa do quadro
		TelaCaixa.testeCaixa(8);
		palco.esperar(1);
		final UUID anda = r.get(240), outro = r.get(241);
		mover("ninho", 0);
		mao.holdMouse(0);
		palco.esperar(1);
		mover("depois", 0);
		palco.conferir(palco.esperarAte(40, () -> TelaCaixa.caixa() == 9), "segurando um galeto em cima da seta, a caixa vira sozinha");
		mover("ninho", 29);
		palco.foto("levando");
		mao.releaseMouse(0);
		palco.esperar(8);
		palco.conferirIgual(9 * 30 + 29, vaga(anda), "e ele fica no ninho em que foi solto, na outra caixa");
		TelaCaixa.testeCaixa(8);
		palco.esperar(1);
		clicar("ninho", 1);
		clicar("quadro", 0);
		palco.esperar(1);
		clicar("caixa", 30);
		palco.esperar(8);
		palco.conferirIgual(30 * 30, vaga(outro), "solto numa caixa do quadro, vai para o primeiro ninho dela");
		palco.fazerNoCliente(mc -> mc.setScreen(null));

		TelaCaixa.testeCaixa(0);
		abrirPlantel();
		final double cheio = quadro();
		palco.fazerNoCliente(mc -> mc.setScreen(new br.galetocraft.client.tela.TelaEquipe()));
		final double doBando = quadro();
		equipe(CINCO, List.of());
		abrirPlantel();
		final double vazio = quadro();
		palco.conferir(cheio < vazio + 1.5, String.format(java.util.Locale.ROOT, "trabalho da tela por quadro: %.2f ms com 300 galetos, %.2f ms sem nenhum, %.2f ms no Bando", cheio, vazio, doBando));
		palco.foto("vazia");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private List<UUID> ids() {
		return visiveis().stream().map(Guardado::id).toList();
	}

	private int vaga(UUID id) {
		return palco.noServidor(p -> EquipeTreinador.de(p).achar(id).memoria().vaga());
	}

	/** As mesmas telas em 1920 × 1080: cabem inteiras, com mais ninhos à vista. */
	private void telaGrande() {
		final int[] antes = palco.noCliente(mc -> new int[] { mc.getWindow().getScreenWidth(), mc.getWindow().getScreenHeight() });
		equipe(CINCO, muitos(60));
		palco.fazerNoServidor(p -> {
			BandosProntos.atender(p, new BandosProntos.Pedido(true, 0));
			EquipeTreinador eq = EquipeTreinador.de(p);
			for (int i : new int[] { 4, 19, 33 })
				eq = eq.favoritar(eq.reservas().get(i).id());
			EquipeTreinador.gravar(p, eq);
		});
		abrirPlantel();
		palco.contexto.getInput().resizeWindow(1920, 1080);
		palco.esperar(3);
		mover("ninho", 1);
		palco.esperar(2);
		palco.foto("grande");
		palco.fazerNoCliente(mc -> mc.setScreen(new br.galetocraft.client.tela.TelaEquipe()));
		palco.esperar(2);
		palco.foto("grande_bando");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.contexto.getInput().resizeWindow(antes[0], antes[1]);
		palco.esperar(3);
	}

	/** Quanto a tela trabalha em cada quadro (milésimos), sem contar a placa de vídeo nem a vez que a máquina cheia dá a outro programa. */
	private double quadro() {
		final java.lang.management.ThreadMXBean trabalho = java.lang.management.ManagementFactory.getThreadMXBean();
		return palco.noCliente(mc -> {
			double melhor = Double.MAX_VALUE;
			final GuiRenderState estado = new GuiRenderState();
			for (int volta = 0; volta < 10; volta++) {
				final long antes = trabalho.getCurrentThreadCpuTime();
				for (int i = 0; i < 40; i++) {
					estado.reset(); // cada desenho é um quadro, também para as Pinceladas
					mc.screen.render(new GuiGraphics(mc, estado, 200, 180), 200, 180, 0);
				}
				melhor = Math.min(melhor, (trabalho.getCurrentThreadCpuTime() - antes) / 40 / 1e6);
			}
			estado.reset();
			return melhor;
		});
	}

	// ---------------------------------------------------------------- mãos

	/** Este bando e este plantel, no lugar do que o jogador tinha. Devolve todos, na ordem. */
	private List<UUID> equipe(List<String> bando, List<String> plantel) {
		final List<UUID> ids = palco.noServidor(p -> {
			final List<Guardado> b = new ArrayList<>(), r = new ArrayList<>();
			bando.forEach(g -> b.add(Palco.galeto(g, p.getRandom())));
			plantel.forEach(g -> r.add(Palco.galeto(g, p.getRandom())));
			p.removeAttached(BandosProntos.TIPO);
			EquipeTreinador.gravar(p, new EquipeTreinador(List.copyOf(b), List.copyOf(r), true, true));
			return EquipeTreinador.de(p).todos().stream().map(Guardado::id).toList();
		});
		palco.esperar(10);
		return ids;
	}

	private static List<String> muitos(int quantos) {
		final List<String> l = new ArrayList<>(), especies = new ArrayList<>();
		DadosGaletocraft.get().especies().forEach(e -> especies.add(e.id()));
		for (int i = 0; i < quantos; i++)
			l.add(especies.get(i * 7 % especies.size()) + ":" + (1 + i * 13 % 100));
		return l;
	}

	private List<UUID> bando() {
		return palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().map(Guardado::id).toList());
	}

	private void igual(List<UUID> esperado, String oQue) {
		palco.esperar(8);
		palco.conferir(esperado.equals(bando()), oQue);
	}

	private List<Guardado> visiveis() {
		return palco.noCliente(mc -> ((TelaCaixa) mc.screen).visiveis());
	}

	/** Em que ninho da caixa à vista está este galeto. */
	private int ninho(UUID id) {
		return visiveis().stream().filter(g -> g.id().equals(id)).findFirst().map(g -> g.memoria().vaga() % Caixas.LUGARES).orElse(-1);
	}

	private void abrirPlantel() {
		CaixaNoPalco.abrir(palco);
	}

	private void mouse(int[] onde) {
		final double e = palco.noCliente(mc -> (double) mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth());
		palco.contexto.getInput().setCursorPos(onde[0] * e + 0.5, onde[1] * e + 0.5);
	}

	private void mover(String parte, int i) {
		mouse(palco.noCliente(mc -> ((TelaCaixa) mc.screen).onde(parte, i)));
		palco.esperar(1);
	}

	private void clicar(String parte, int i) {
		mover(parte, i);
		palco.contexto.getInput().pressMouse(0);
	}

	/** O mouse do teste não leva o Shift: o clique vai direto para a tela. */
	private void clicarComShift(String parte, int i) {
		mover(parte, i);
		palco.fazerNoCliente(mc -> {
			final int[] o = ((TelaCaixa) mc.screen).onde(parte, i);
			final MouseButtonEvent clique = new MouseButtonEvent(o[0], o[1], new MouseButtonInfo(0, InputConstants.MOD_SHIFT));
			mc.screen.mouseClicked(clique, false);
			mc.screen.mouseReleased(clique);
		});
		palco.esperar(1);
	}

	/** Os dois chegam antes do desenho seguinte: o jogo engasgou, ou o botão do mouse está gasto. */
	private void clicarDuasVezes(String parte, int i) {
		mover(parte, i);
		palco.fazerNoCliente(mc -> {
			final int[] o = ((TelaCaixa) mc.screen).onde(parte, i);
			final MouseButtonEvent clique = new MouseButtonEvent(o[0], o[1], new MouseButtonInfo(0, 0));
			for (int k = 0; k < 2; k++) {
				mc.screen.mouseClicked(clique, k == 1);
				mc.screen.mouseReleased(clique);
			}
		});
		palco.esperar(1);
	}

	private void arrastar(String de, int i, String para, int j, Runnable noCaminho) {
		mover(de, i);
		palco.contexto.getInput().holdMouse(0);
		palco.esperar(1);
		mover(para, j);
		palco.esperar(1);
		if (noCaminho != null)
			noCaminho.run();
		palco.contexto.getInput().releaseMouse(0);
		palco.esperar(1);
	}
}
