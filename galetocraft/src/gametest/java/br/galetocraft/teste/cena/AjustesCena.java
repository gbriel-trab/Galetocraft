package br.galetocraft.teste.cena;

import java.util.List;

import br.galetocraft.client.tela.TelaGaletario;
import br.galetocraft.client.tela.TelaSons;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.jogador.AjustesDoMundo;
import br.galetocraft.jogador.AjustesDoMundo.Ajuste;
import br.galetocraft.registro.ModRegras;
import br.galetocraft.rinha.XpBando;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.level.gamerules.GameRule;

/** Os ajustes: a engrenagem do livro abre as quatro partes, e a do mundo muda as regras de verdade, com o botão e sem comando. */
public final class AjustesCena implements CenaNoJogo {
	@Override
	public void rodar(Palco palco) {
		palco.limpar();
		palco.bando("taturico:12");
		for (String lingua : List.of("pt_br", "en_us")) {
			final String antes = palco.lingua(lingua);
			palco.contexto.getInput().resizeWindow(854, 480);
			palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario(1)));
			palco.esperar(6);
			palco.foto("livro_" + lingua);
			Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaGaletario) mc.screen).testeToque("ajustes")));
			palco.esperar(8);
			palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaSons), "a engrenagem do livro abre os ajustes (" + lingua + ")");
			for (TelaSons.Parte parte : TelaSons.Parte.values()) {
				Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaSons) mc.screen).testeToque("opcoes." + parte.name().toLowerCase(java.util.Locale.ROOT))));
				palco.esperar(3);
				palco.foto(parte.name().toLowerCase(java.util.Locale.ROOT) + "_" + lingua);
			}
			palco.lingua(antes);
		}
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaSons(null, TelaSons.Parte.MUNDO)));
		palco.esperar(8);
		palco.conferir(palco.noCliente(mc -> AjustesDoMundo.visto().pode()), "o dono do mundo pode mexer");
		for (Ajuste a : Ajuste.values())
			palco.conferir(palco.noCliente(mc -> AjustesDoMundo.visto().qual(a) >= 0), "o ajuste " + a.nome() + " começa com um botão aceso");
		final long uma = XpBando.vitoria(DadosGaletocraft.get().especie("taturico"), 10, 10);
		aperta(palco, Ajuste.MATO, 0, ModRegras.VISITAS_POR_JOGADOR, 3);
		aperta(palco, Ajuste.BRAVOS, 0, ModRegras.BRAVOS, false);
		aperta(palco, Ajuste.RINHAS, 0, ModRegras.RINHAS_FACEIS, true);
		aperta(palco, Ajuste.XP, 1, ModRegras.EXPERIENCIA, 2);
		aperta(palco, Ajuste.EVENTOS, 0, ModRegras.EVENTOS, false);
		aperta(palco, Ajuste.MAPA, 0, ModRegras.MAPA_MOSTRA_GALETOS, false);
		palco.foto("mundo_mudado");
		palco.conferirIgual(2 * uma, XpBando.vitoria(DadosGaletocraft.get().especie("taturico"), 10, 10), "com o dobro, a vitória vale o dobro de XP");
		palco.conferirIgual(AjustesDoMundo.MAO_LEVE, palco.noServidor(p -> AjustesDoMundo.maoDoAdversario(p.level().getServer())), "nas Rinhas fáceis, o adversário bate com três quartos");
		// um pedido torto não quebra nada nem muda regra
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new AjustesDoMundo.Mudar((byte) 3, (byte) 9)));
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new AjustesDoMundo.Mudar((byte) 77, (byte) 0)));
		palco.esperar(5);
		palco.conferirIgual(2, palco.noServidor(p -> p.level().getGameRules().get(ModRegras.EXPERIENCIA)), "um pedido fora da lista não muda nada");
		aperta(palco, Ajuste.MATO, 2, ModRegras.VISITAS_POR_JOGADOR, 10);
		aperta(palco, Ajuste.BRAVOS, 1, ModRegras.BRAVOS, true);
		aperta(palco, Ajuste.RINHAS, 1, ModRegras.RINHAS_FACEIS, false);
		aperta(palco, Ajuste.XP, 0, ModRegras.EXPERIENCIA, 1);
		aperta(palco, Ajuste.EVENTOS, 1, ModRegras.EVENTOS, true);
		aperta(palco, Ajuste.MAPA, 1, ModRegras.MAPA_MOSTRA_GALETOS, true);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.conferirIgual(java.util.Set.of(), palco.noCliente(mc -> java.util.Set.copyOf(br.galetocraft.client.tela.TelaBase.TESTE_APERTADOS)), "todo texto cabe no botão dele");
	}

	private static <T> void aperta(Palco palco, Ajuste a, int botao, GameRule<T> regra, T vale) {
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaSons) mc.screen).centro(a.ordinal(), botao)));
		palco.esperar(6);
		palco.conferirIgual(vale, palco.noServidor(p -> p.level().getGameRules().get(regra)), a.nome() + ": o botão " + botao + " muda a regra do mundo");
		palco.conferirIgual(botao, palco.noCliente(mc -> AjustesDoMundo.visto().qual(a)), a.nome() + ": e ele fica aceso");
	}
}
