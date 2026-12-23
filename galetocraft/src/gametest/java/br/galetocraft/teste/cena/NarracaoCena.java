package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Nomes;
import br.galetocraft.galo.Individuo;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.server.level.ServerPlayer;

/**
 * As frases do motor da Rinha na língua do jogador (rodar com GALETO_LINGUA=en_us e com pt_br): a narração, os efeitos
 * ativos na dica do "✦", o clima e o motivo de um golpe não sair. Uma Rinha é contra um indomado e a outra, contra um Mestre.
 */
@SuppressWarnings("UnstableApiUsage")
public final class NarracaoCena implements CenaNoJogo {
	/** A Concentração vem sempre antes dos 4 golpes escolhidos (1 a 4, na ordem da escolha). */
	private static final int CONCENTRACAO = 0;

	private Palco palco;
	private Lingua lingua;
	/** Tudo o que o jogador leu até agora. */
	private final List<String> lido = new ArrayList<>();

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		lingua = palco.noCliente(mc -> Lingua.de(mc.options.languageCode));
		contraIndomado();
		contraMestre();
		palco.conferir(lido.stream().noneMatch(l -> l.toLowerCase().contains("galetocraft.") || l.contains("%s") || l.contains("$s")), lido.size() + " textos lidos, nenhum com chave ou lacuna à mostra");
	}

	private String frase(String pt, String en) {
		return lingua == Lingua.PT ? pt : en;
	}

	// ------------------------------------------------------------------ as duas Rinhas

	private void contraIndomado() {
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, new EquipeTreinador(List.of(galeto(p, "cocorrego", "G104", "revide_das_mares", "G023", "G025")), List.of(), true, true)));
		palco.comando("tp @p 0 -60 -4 0 10");
		palco.comando("summon galetocraft:taturico 0 -60 4 {Rotation:[180f,0f],NoAI:1b}");
		palco.esperar(10);
		palco.fazerNoServidor(p -> Palco.galetos(p).get(0).definirIndividuo(Palco.galeto("taturico:50", p.getRandom()).individuo()));
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
		if (!abriu("contra o indomado"))
			return;

		usar(1, frase("Cocórrego: recebe −25% de dano mágico (até sair de campo).", "Cocórrego: takes −25% magic damage (until it leaves the field)."), "1_veu_de_mare");
		usar(2, frase("Cocórrego se prepara para o próximo golpe físico: −50% de dano, devolve 100%!",
				"Cocórrego braces for the next physical move: −50% damage, sends back 100%!"), "2_revide");
		efeito("meu", frase(": recebe −25% de dano mágico · até sair de campo", ": takes −25% magic damage · until it leaves the field"));
		apontarEfeitos(true);
		palco.foto("3_meus_efeitos");
		usar(3, frase("Taturico indomado ficou Preso: não troca nem esquiva por 2 rodadas!", "The wild Taturico is Pinned: it can't switch or dodge for 2 rounds!"), "4_preso");
		efeito("adv", frase("Preso: não troca nem esquiva · ", "Pinned: can't switch or dodge · "));
		apontarEfeitos(false);
		palco.foto("5_efeitos_dele");
		usar(4, frase("Começou a chover! (5 rodadas)", "It started to rain! (5 rounds)"), "6_chuva");
		final String chuva = estado().getAsJsonArray("campo").get(0).getAsJsonObject().get("descricao").getAsString();
		lido.add(chuva);
		palco.log("a Chuva: " + chuva);
		palco.conferir(chuva.contains("+25%") && chuva.contains(frase("golpes de ", " moves ")), "a dica da Chuva diz o que ela faz");
		apontarCampo();
		palco.foto("7_o_que_a_chuva_faz");
		sair();
	}

	private void contraMestre() {
		palco.limpar();
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, new EquipeTreinador(List.of(galeto(p, "sirenoco", "ORIG_ARPEJO", "ORIG_CONTRAPONTO", "ORIG_ARIA", "G135")), List.of(), true, true)));
		palco.comando("tp @p 0 -60 -4 0 10");
		palco.esperar(5);
		palco.fazerNoServidor(p -> GerenciadorRinhas.iniciar(p, new Desafio(Desafio.Tipo.GALISTA, "Mestre Braseiro", "Braseiro",
				List.of(Palco.galeto("cocorrego:50", p.getRandom()))).em(p.position().add(0, 0, 8)), null));
		if (!abriu("contra o Mestre"))
			return;

		final JsonObject vacuo = estado().getAsJsonArray("golpes").get(4).getAsJsonObject();
		final String motivo = vacuo.has("motivo") ? vacuo.get("motivo").getAsString() : "";
		lido.add(motivo);
		palco.conferir(motivo.contains(frase("precisa da Ventania", "it needs a Gale")), "o golpe diz o que falta: " + motivo);
		palco.fazerNoCliente(mc -> {
			((TelaRinha) mc.screen).abrirMenu("golpes");
			((TelaRinha) mc.screen).destacarGolpe(4);
		});
		palco.esperar(3);
		palco.foto("8_o_que_falta");
		palco.fazerNoCliente(mc -> {
			((TelaRinha) mc.screen).destacarGolpe(-1);
			((TelaRinha) mc.screen).abrirMenu("principal");
		});
		usar(1, frase("Cocórrego de Braseiro ficou com o Eco Submerso!", "Braseiro's Cocórrego was marked with the Sunken Echo!"), "9_eco_submerso");
		palco.conferir(lido.contains(frase("♪ Dó! Partitura: Dó", "♪ Do! Score: Do")), "a nota da Sirenocó");
		efeito("meu", frase("Partitura: Dó", "Score: Do"));
		efeito("adv", frase("Eco Submerso · ", "Sunken Echo · "));
		apontarEfeitos(false);
		palco.foto("10_efeitos_do_mestre");
		sair();
	}

	// ------------------------------------------------------------------ passos

	/** Nível 50, com estes 4 golpes (os de Mestre também). */
	private static EquipeTreinador.Guardado galeto(ServerPlayer p, String especie, String... golpes) {
		final Individuo ind = Individuo.novo(DadosGaletocraft.get().especie(especie), p.getRandom(), 50);
		List.of(golpes).forEach(ind::aprenderComMestre);
		ind.escolherGolpes(List.of(golpes));
		return new EquipeTreinador.Guardado(UUID.randomUUID(), especie, ind);
	}

	private boolean abriu(String qual) {
		final boolean abriu = palco.esperarAte(80, () -> "TelaRinha".equals(palco.tela()));
		palco.conferir(abriu, "a Rinha " + qual + " abre");
		if (abriu) {
			palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
			ler(null, null);
		}
		return abriu;
	}

	private void sair() {
		palco.contexto.getInput().setCursorPos(2, 2);
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("fugir", 0));
		palco.conferir(palco.esperarAte(200, () -> !"TelaRinha".equals(palco.tela())), "a Rinha acaba");
	}

	private JsonObject estado() {
		return palco.noCliente(mc -> mc.screen instanceof TelaRinha t ? t.estado().deepCopy() : new JsonObject());
	}

	/** Usa o golpe até a frase aparecer: o adversário pode esquivar, e o fôlego pode faltar (aí vai a Concentração). */
	private void usar(int golpe, String esperada, String foto) {
		palco.contexto.getInput().setCursorPos(2, 2);
		boolean veio = false;
		for (int vez = 0; vez < 5 && !veio && "TelaRinha".equals(palco.tela()); vez++) {
			final boolean pode = estado().getAsJsonArray("golpes").get(golpe).getAsJsonObject().get("pode").getAsBoolean();
			palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("golpe", pode ? golpe : CONCENTRACAO));
			veio = ler(esperada, foto);
		}
		palco.conferir(veio, esperada);
	}

	/** Lê a narração até a vez do jogador. A foto sai quando a frase esperada já apareceu inteira no pergaminho. */
	private boolean ler(String esperada, String foto) {
		String ultima = "";
		long desde = 0;
		boolean veio = false, falta = false;
		for (int i = 0; i < 1200; i++) {
			palco.esperar(1);
			final JsonObject e = estado();
			if (!e.has("log"))
				return veio;
			final JsonArray log = e.getAsJsonArray("log");
			final String agora = log.isEmpty() ? "" : log.get(log.size() - 1).getAsString();
			final boolean mudou = !agora.equals(ultima);
			if (falta && (mudou || System.currentTimeMillis() - desde > 18L * ultima.length() + 200)) {
				palco.foto(foto);
				falta = false;
			}
			if (mudou) {
				ultima = agora;
				desde = System.currentTimeMillis();
				lido.add(agora);
				palco.log("   " + agora);
				if (agora.equals(esperada) && !veio)
					veio = falta = true;
			}
			if (!falta && palco.noCliente(mc -> !(mc.screen instanceof TelaRinha t) || !t.aguardando()))
				return veio;
		}
		return veio;
	}

	private void efeito(String lado, String esperado) {
		final List<String> efeitos = new ArrayList<>();
		for (JsonElement x : estado().getAsJsonObject(lado).getAsJsonArray("efeitos"))
			efeitos.add(x.getAsString());
		lido.addAll(efeitos);
		palco.conferir(efeitos.stream().anyMatch(x -> x.contains(esperado)), "efeito ativo \"" + esperado + "\" em " + efeitos);
	}

	/** Põe o mouse em cima do "✦" de um dos cartões, contando como TelaRinha.cartaoGaleto. */
	private void apontarEfeitos(boolean meu) {
		apontar(palco.noCliente(mc -> {
			final TelaRinha t = (TelaRinha) mc.screen;
			final JsonObject lado = t.estado().getAsJsonObject(meu ? "meu" : "adv");
			final int comTorcida = (t.width - 136) / 2, cartao = Math.min(Math.min(158, (t.width - 52) / 2), comTorcida >= 140 ? comTorcida : 158);
			final String sexo = lado.get("sexo").getAsString(), estado = Nomes.estado(lingua, lado.get("estado").getAsString());
			int x = (meu ? 6 + 51 : t.width - cartao - 6 + 7) + 14 * lado.getAsJsonArray("elementos").size() + 13;
			final int nome = mc.font.width(lado.get("nome").getAsString()) + 3, nivel = mc.font.width(Textos.s("tela.nivel", lado.get("nivel").getAsInt())) + 6;
			final int linha = cartao < 158 || nome > cartao - 58 - nivel ? cartao - 58 : cartao - 58 - nivel; // o nível pode ir para o pé do retrato
			if (nome + mc.font.width(sexo) + 1 > linha) // nome comprido: o sexo desce para esta linha
				x += mc.font.width(sexo) + 4;
			return new int[] { x + (estado.isEmpty() ? 0 : mc.font.width(estado) + 8) + 6, 35 };
		}));
	}

	/** Põe o mouse em cima do clima, embaixo do selo do turno (como TelaRinha.painelInferior). */
	private void apontarCampo() {
		apontar(palco.noCliente(mc -> {
			final int largura = Math.min(420, mc.screen.width - 12);
			return new int[] { (mc.screen.width - largura) / 2 + 7 + (int) ((largura - 14) * 0.42) - 10, mc.screen.height - 96 + 33 };
		}));
	}

	private void apontar(int[] onde) {
		final double escala = palco.noCliente(mc -> (double) mc.getWindow().getGuiScale());
		palco.contexto.getInput().setCursorPos(onde[0] * escala, onde[1] * escala);
		palco.esperar(4);
	}
}
