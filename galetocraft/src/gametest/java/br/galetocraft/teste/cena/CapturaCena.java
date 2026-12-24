package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.Tentativas.Momento;
import br.galetocraft.client.captura.FeixeDaPena;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.registro.ModItens;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * A captura com a Pena, do feixe ao resultado. GALETO_CAPTURA=momento,erros... roda só algumas partes.
 */
public final class CapturaCena implements CenaNoJogo {
	private static final String SO = System.getenv().getOrDefault("GALETO_CAPTURA", "");
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		if (parte("momento"))
			momento();
		PenaNoPalco.sorte(palco, null);
		palco.limpar();
	}

	private static boolean parte(String nome) {
		return SO.isEmpty() || List.of(SO.split(",")).contains(nome);
	}

	private void naMao(Item item, int quantos) {
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, quantos)));
		palco.esperar(2);
	}

	/** O que o cliente está mostrando deste galeto agora. */
	private Momento mostra(UUID id) {
		return palco.noCliente(mc -> mc.level.getEntity(id) instanceof GaloEntity g ? FeixeDaPena.momento(g) : null);
	}

	// ---------------------------------------------------------------- o momento, para olhar

	private void momento() {
		naMao(ModItens.PENA_CAPTURA, 1);
		Olhar.deDentro(palco);
		filme("1_dentro", "cocorak:5", true);
		filme("2_dentro_escapa", "salambrasa:5", false);
		Olhar.deFora(palco, 60, -12, 5);
		filme("3_fora", "cocorion:5", true);
		filme("4_fora_escapa", "carangoco:5", false);
		palco.comando("time set midnight");
		filme("5_noite", "cocorvolt:5", true);
		Olhar.deDentro(palco);
		palco.comando("time set noon");
	}

	/** Uma tentativa inteira, com fotos do feixe chegando, de cada batida da pedra e do resultado. */
	private void filme(String nome, String quem, boolean pega) {
		palco.semNinguem();
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		final UUID g = RinhaNoPalco.indomado(palco, quem, 0.5, 5.5);
		RinhaNoPalco.mirar(palco, g, 4);
		PenaNoPalco.sorte(palco, pega);
		palco.conferir(palco.noServidor(p -> PenaNoPalco.tentar(p, RinhaNoPalco.achar(p, g))), nome + ": o feixe prende");
		palco.conferir(palco.esperarAte(20, () -> mostra(g) == Momento.PRENDEU), nome + ": o cliente mostra o feixe");
		quadros(nome + "_prende", 2, 6, 15, 24);
		palco.conferir(palco.esperarAte(40, () -> mostra(g) != Momento.PRENDEU), nome + ": sai o resultado");
		quadros(nome + (pega ? "_pegou" : "_escapou"), 1, 4, 7, 9, 12, 16);
	}

	/** Fotos nestes ticks, contados de agora. */
	private void quadros(String nome, int... quando) {
		int agora = 0;
		for (int t : quando) {
			palco.esperar(t - agora);
			agora = t;
			palco.foto(nome + "_" + (t < 10 ? "0" : "") + t);
		}
	}
}
