package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.EscolhaInicial;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.tela.GuiaNaTela;
import br.galetocraft.client.tela.TelaGaletario;
import br.galetocraft.client.tela.TelaInicial;
import br.galetocraft.client.tela.TelaMapa;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.galo.Individuo;
import br.galetocraft.guia.Guia;
import br.galetocraft.guia.Passo;
import br.galetocraft.registro.ModItens;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.item.ItemStack;

/**
 * O guia de quem chega: o cartão mostra uma coisa por vez, com a tecla e a seta; cumprir dá o presente uma vez só, em qualquer ordem;
 * pular não dá; o que já se sabia antes do guia não volta; esconder esconde; e a tela "Como se joga" explica os quinze passos.
 */
public final class GuiaCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.fazerNoCliente(mc -> Opcoes.guia(true));
		comeco();
		passos();
		folhas();
		esconder();
		depois();
		veterano();
	}

	private void grande(String nome) {
		Ponteiro.telaGrande(palco, () -> {
			palco.esperar(4);
			palco.foto(nome + "_grande");
		});
	}

	private Guia.Estado estado() {
		return palco.noServidor(Guia::de);
	}

	private Passo daVez() {
		return estado().daVez();
	}

	private void limpar() {
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			EquipeTreinador.gravar(p, new EquipeTreinador(List.of(), List.of(), false, false));
			Guia.testePassos(p, List.of());
		});
		palco.esperar(4);
	}

	private int[] cartao() {
		return palco.noCliente(mc -> GuiaNaTela.testeLugar());
	}

	private int quantos(net.minecraft.world.item.Item que) {
		return palco.noServidor(p -> p.getInventory().countItem(que));
	}

	/** O cartão inteiro na tela, sem encostar na barra de itens. */
	private void inteiro(String qual) {
		final int[] c = cartao();
		palco.conferir(c != null, "o cartão está na tela (" + qual + ")");
		if (c == null)
			return;
		final int[] t = palco.noCliente(mc -> new int[] { mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight() });
		// à direita, sem encostar na mira nem na barra dos chefes, que fica no meio
		palco.conferir(c[0] >= t[0] / 2 + 20 && c[1] >= 32 && c[0] + c[2] <= t[0] && c[1] + c[3] <= t[1] - 42, "o cartão cabe (" + qual + "): " + Arrays.toString(c) + " em " + Arrays.toString(t));
	}

	private void comeco() {
		limpar();
		palco.conferirIgual(Passo.ESCOLHER, daVez(), "quem chega começa escolhendo");
		inteiro("escolher");
		palco.foto("1_escolher");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaInicial()));
		palco.esperar(4);
		palco.conferir(cartao() == null, "com uma tela aberta o cartão some");
		palco.fazerNoCliente(mc -> {
			((TelaInicial) mc.screen).escolher("cinerim");
			((TelaInicial) mc.screen).confirmar();
		});
		palco.conferir(palco.esperarAte(60, () -> daVez() == Passo.LUTAR), "escolheu: a vez é da primeira Rinha");
		palco.conferirIgual("nenhuma", palco.tela(), "e a escolha volta direto para o mundo");
		palco.conferir(palco.esperarAte(400, () -> palco.noCliente(mc -> GuiaNaTela.testeAlvo() != null)), "a seta aponta um galeto");
		palco.esperar(10);
		inteiro("lutar");
		palco.foto("2_lutar");
		grande("2_lutar");
		palco.fazerNoServidor(br.galetocraft.estreia.Estreia::dispensar);
	}

	/** Cada passo cumprido dá o presente e passa a vez. */
	private void passos() {
		palco.fazerNoServidor(p -> Guia.testeCumprir(p, Passo.LUTAR));
		palco.conferir(palco.esperarAte(40, () -> palco.noCliente(mc -> GuiaNaTela.testeFesta() == Passo.LUTAR)), "a festa da primeira Rinha");
		palco.esperar(12);
		inteiro("festa");
		palco.foto("3_festa");
		grande("3_festa");
		palco.conferirIgual(5, quantos(ModItens.PAO_DE_QUEIJO), "o presente está na mochila");
		palco.fazerNoServidor(p -> Guia.testeCumprir(p, Passo.LUTAR));
		palco.esperar(4);
		palco.conferirIgual(5, quantos(ModItens.PAO_DE_QUEIJO), "e vem uma vez só");
		palco.conferir(palco.esperarAte(140, () -> palco.noCliente(mc -> GuiaNaTela.testeFesta() == null)), "a festa acaba");

		palco.conferirIgual(Passo.SOLTAR, daVez(), "depois da Rinha, o passeio");
		palco.esperar(4);
		inteiro("soltar");
		palco.foto("4_soltar");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new br.galetocraft.rinha.RedeRinha.Lancar()));
		palco.conferir(palco.esperarAte(100, () -> estado().fez(Passo.SOLTAR)), "soltar o galeto cumpre o passeio");
		palco.conferirIgual(10, quantos(ModItens.GRAOS), "o presente do passeio");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new br.galetocraft.rinha.RedeRinha.Lancar()));

		palco.conferirIgual(Passo.CAPTURAR, daVez(), "agora, capturar");
		palco.fazerNoServidor(p -> p.getInventory().add(new ItemStack(ModItens.PENA_CAPTURA)));
		palco.esperarAte(140, () -> palco.noCliente(mc -> GuiaNaTela.testeFesta() == null));
		palco.esperar(6);
		inteiro("capturar");
		palco.foto("5_capturar");

		palco.fazerNoCliente(mc -> mc.setScreen(new TelaMapa()));
		palco.conferir(palco.esperarAte(60, () -> estado().fez(Passo.MAPA)), "abrir o mapa conta, mesmo antes da vez dele");
		palco.conferirIgual(Passo.CAPTURAR, daVez(), "e a vez continua a mesma");
		palco.fazerNoCliente(mc -> mc.setScreen(null));

		final int antes = palco.noServidor(p -> p.getInventory().getNonEquipmentItems().stream().mapToInt(ItemStack::getCount).sum());
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Guia.Pedido("tres", true)));
		palco.esperar(4);
		palco.conferir(!estado().fez(Passo.TRES), "não se pula o que ainda não é a vez");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Guia.Pedido("capturar", true)));
		palco.conferir(palco.esperarAte(20, () -> daVez() == Passo.TROCAR), "pular passa a vez");
		palco.conferirIgual(antes, palco.noServidor(p -> p.getInventory().getNonEquipmentItems().stream().mapToInt(ItemStack::getCount).sum()), "e não dá presente");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Guia.Pedido("vila", false)));
		palco.esperar(4);
		palco.conferir(!estado().fez(Passo.VILA), "dizer que foi à vila não basta");

		// os cartões que faltam ver
		for (Passo passo : List.of(Passo.TROCAR, Passo.CURAR, Passo.AJUDAR, Passo.MAPA, Passo.TRES, Passo.GUARDAR, Passo.POLEIRO, Passo.RECANTO, Passo.TERRA, Passo.VILA, Passo.CRESCER)) {
			ate(passo);
			palco.esperarAte(140, () -> palco.noCliente(mc -> GuiaNaTela.testeFesta() == null));
			palco.esperar(12);
			if (daVez() != passo)
				palco.conferir(false, "a vez devia ser de " + passo + ", é de " + daVez());
			inteiro(passo.id());
			palco.conferir(!palco.noCliente(mc -> GuiaNaTela.testeDica()).contains("guia."), "o cartão diz o que fazer (" + passo.id() + "): " + palco.noCliente(mc -> GuiaNaTela.testeDica()));
			palco.foto("6_" + passo.id());
		}
		// três no Bando de verdade
		palco.fazerNoServidor(p -> Guia.testePassos(p, antesDe(Passo.TRES)));
		palco.fazerNoServidor(p -> {
			final List<Guardado> tres = new ArrayList<>(EquipeTreinador.de(p).equipe());
			for (String e : List.of("taturico", "marulino"))
				tres.add(new Guardado(UUID.randomUUID(), e, Individuo.novo(DadosGaletocraft.get().especie(e), p.getRandom(), 5)));
			EquipeTreinador.gravar(p, new EquipeTreinador(tres, List.of(), true, false));
		});
		palco.conferir(palco.esperarAte(60, () -> estado().fez(Passo.TRES)), "três no Bando cumprem o passo");
		palco.conferirIgual(1, quantos(br.galetocraft.casa.PoleiroBlock.POLEIRO.asItem()), "e o presente é um Poleiro");
	}

	private static List<Passo> antesDe(Passo passo) {
		return Arrays.stream(Passo.values()).filter(q -> q.ordinal() < passo.ordinal()).toList();
	}

	private void ate(Passo passo) {
		palco.fazerNoServidor(p -> Guia.testePassos(p, antesDe(passo)));
		palco.esperar(3);
	}

	/** "Como se joga": as catorze folhas, e a mesma tecla fecha. */
	private void folhas() {
		ate(Passo.TRES);
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario(0)));
		palco.esperar(6);
		for (Passo passo : Passo.values()) {
			palco.fazerNoCliente(mc -> ((TelaGaletario) mc.screen).testeVer(passo));
			palco.esperar(3);
			palco.foto("7_folha_" + passo.ordinal() + "_" + passo.id());
			palco.conferir(palco.noCliente(mc -> ((TelaGaletario) mc.screen).testeFolga()) >= 0, "a explicação cabe na folha (" + passo.id() + "): " + palco.noCliente(mc -> ((TelaGaletario) mc.screen).testeFolga()));
		}
		palco.fazerNoCliente(mc -> ((TelaGaletario) mc.screen).testeVer(Passo.LUTAR));
		palco.esperar(3);
		grande("7_folha_lutar");
	}

	private void esconder() {
		palco.fazerNoCliente(mc -> Opcoes.guia(false)); // a escolha mora nos ajustes
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(6);
		palco.conferir(cartao() == null, "escondido, o cartão não aparece");
		palco.fazerNoCliente(mc -> Opcoes.guia(true));
		palco.esperar(6);
		palco.conferir(cartao() != null, "e volta quando a pessoa quer");
	}

	/** Aprendeu tudo: o cartão diz uma coisa para fazer agora, e a mesma tecla leva ao galeto que a aponta. A última linha da página é a roda dos elementos. */
	private void depois() {
		palco.fazerNoServidor(p -> Guia.testePassos(p, List.of(Passo.values())));
		palco.conferir(palco.esperarAte(400, () -> daVez() == null && palco.noCliente(mc -> GuiaNaTela.testeEAgora(mc.player))), "aprendeu tudo: o cartão diz o que fazer agora");
		palco.esperar(4);
		grande("8_e_agora");
		palco.contexto.getInput().pressKey(GuiaNaTela.TECLA);
		palco.esperar(8);
		palco.conferirIgual("TelaGaletario", palco.tela(), "e a tecla dele abre a página do E agora");
		palco.conferir(palco.noCliente(mc -> ((TelaGaletario) mc.screen).testeToque("caminho") != null || ((TelaGaletario) mc.screen).testeToque("quadrinho") != null), "com o galeto dela apontando");
		palco.foto("8_como_se_joga_no_fim");
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaGaletario) mc.screen).testeToque("elementos")));
		palco.esperar(4);
		palco.conferir(palco.noCliente(mc -> ((TelaGaletario) mc.screen).testeToque("legenda0") != null), "a última linha abre a roda dos elementos");
		palco.foto("8_elementos");
		palco.contexto.getInput().pressKey(GuiaNaTela.TECLA);
		palco.esperar(4);
		palco.conferirIgual("nenhuma", palco.tela().isEmpty() ? "nenhuma" : palco.tela(), "e a mesma tecla fecha o livro");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	/** Quem já jogava: o que ele já fez não volta, e não vem uma chuva de presentes. */
	private void veterano() {
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.removeAttached(Guia.TIPO);
		});
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> p.hasAttached(Guia.TIPO))), "o guia encontra quem já jogava");
		palco.conferir(estado().fez(Passo.ESCOLHER) && estado().fez(Passo.TRES), "o que ele já fez conta: " + estado().feitos());
		palco.esperar(30);
		palco.conferir(palco.noServidor(p -> p.getInventory().isEmpty()), "sem presente pelo que já sabia");
	}
}
