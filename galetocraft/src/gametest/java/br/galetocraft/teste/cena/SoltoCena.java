package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.registro.ModItens;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * A tecla R no mundo: mirando num indomado (mesmo de raspão) começa a Rinha; mirando em qualquer outro lugar, o primeiro do Bando voa
 * da mão e fica solto, e outro R o chama de volta.
 */
public final class SoltoCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("fill -20 -60 -20 20 -50 20 minecraft:air");
		solta();
		outrosLugares();
		mira();
		soltoELuta();
		semBando();
	}

	private void r() {
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
		palco.esperar(2);
	}

	private GaloEntity corpo(net.minecraft.server.level.ServerPlayer p) {
		return ColoEMontaria.corpo(p);
	}

	private boolean fora() {
		return palco.noServidor(p -> ColoEMontaria.guardadoFora(p) != null);
	}

	private void solta() {
		palco.bando("cinerim:6", "taturico:9");
		palco.comando("tp @p 0.5 -60 0.5 0 22");
		palco.esperar(20);
		palco.foto("1_antes");
		r();
		palco.conferir(fora(), "o R solta o primeiro do Bando, sem Rinha nenhuma");
		palco.conferirIgual("nenhuma", palco.tela(), "e nenhuma tela abre");
		for (int i = 0; i < 4; i++) {
			palco.foto("1_voo_" + i);
			palco.esperar(4);
		}
		palco.esperar(20);
		palco.foto("1_solto");
		final double[] onde = palco.noServidor(p -> new double[] { corpo(p).getX() - p.getX(), corpo(p).getY() - p.getY(), corpo(p).distanceTo(p) });
		palco.conferir(onde[2] > 1 && onde[2] < 10 && Math.abs(onde[1]) < 0.2, "ele pousa no chão, por perto: " + java.util.Arrays.toString(onde));
		palco.conferirIgual("cinerim", palco.noServidor(p -> corpo(p).especie()), "é o primeiro do Bando");
		// anda atrás de quem o soltou
		palco.comando("tp @p 0.5 -60 14.5 0 22");
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> corpo(p) != null && corpo(p).distanceTo(p) < 6)), "e acompanha quem o soltou");
		r();
		palco.conferir(!fora(), "outro R o chama de volta");
		palco.esperar(10);
		palco.conferirIgual(0, palco.noServidor(p -> Palco.galetos(p).size()), "e nenhum sobra no mundo");
		palco.conferirIgual(2, palco.noServidor(p -> EquipeTreinador.de(p).equipe().size()), "o Bando continua inteiro");
	}

	private void outrosLugares() {
		// para o céu
		palco.comando("tp @p 0.5 -60 0.5 0 -70");
		palco.esperar(5);
		r();
		palco.esperar(25);
		palco.conferir(fora() && palco.noServidor(p -> corpo(p) != null && corpo(p).distanceTo(p) < 6), "olhando para o céu, ele cai ao lado");
		r();
		// encostado numa parede
		palco.comando("fill -3 -60 2 3 -56 2 minecraft:stone_bricks");
		palco.comando("tp @p 0.5 -60 0.5 0 10");
		palco.esperar(5);
		r();
		palco.esperar(25);
		palco.conferir(fora() && palco.noServidor(p -> corpo(p) != null && !corpo(p).isInWall()), "de cara para a parede, não entra nela");
		palco.foto("2_parede");
		r();
		palco.comando("fill -3 -60 2 3 -56 2 minecraft:air");
		// vinte vezes seguidas, sem duplicar ninguém
		palco.comando("tp @p 0.5 -60 0.5 0 22");
		for (int i = 0; i < 20; i++)
			palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
		palco.esperar(20);
		palco.conferir(palco.noServidor(p -> Palco.galetos(p).size()) <= 1, "vinte R seguidos não fazem dois do mesmo: " + palco.noServidor(p -> Palco.galetos(p).size()));
		if (fora())
			r();
		palco.esperar(5);
	}

	/** Vira {@code graus} para o lado do indomado, que está a sete blocos. */
	private void virar(double graus) {
		palco.comando("tp @p 0.5 -60 0.5 " + graus + " 6");
		palco.esperar(4);
	}

	private void mira() {
		RinhaNoPalco.indomado(palco, "taturico:9", 0.5, 7.5);
		palco.esperar(8);
		virar(11);
		palco.foto("3_mira_de_raspao");
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItens.PENA_CAPTURA)));
		palco.esperar(4);
		palco.foto("3_mira_com_pena");
		Ponteiro.telaGrande(palco, () -> {
			palco.esperar(4);
			palco.foto("3_mira_com_pena_grande");
		});
		palco.fazerNoServidor(p -> p.getInventory().clearContent());
		r();
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("TelaRinha")), "de raspão, o R já começa a Rinha");
		palco.conferir(!fora(), "e ninguém ficou solto");
		palco.fazerNoServidor(p -> br.galetocraft.rinha.GerenciadorRinhas.testeAcabar(p, br.galetocraft.rinha.EventosRinha.Fim.FUGA));
		palco.esperarAte(300, () -> palco.tela().equals("nenhuma"));
		palco.limpar();
		palco.bando("cinerim:6", "taturico:9");
		RinhaNoPalco.indomado(palco, "taturico:9", 0.5, 7.5);
		palco.esperar(60);
		virar(50);
		r();
		palco.esperar(6);
		palco.conferir(fora() && palco.tela().equals("nenhuma"), "olhando para o lado, ele só solta o galeto");
	}

	/** Com um solto e um indomado na mira: a Rinha vem, com quem estava solto. */
	private void soltoELuta() {
		palco.esperar(30);
		virar(0);
		// enquanto a pessoa olhava para o lado ele pode ter andado: volta para a frente dela
		palco.fazerNoServidor(p -> Palco.galetos(p).stream().filter(GaloEntity::selvagem).forEach(g -> {
			g.getNavigation().stop();
			g.teleportTo(0.5, p.getY(), 7.5);
		}));
		palco.esperar(3);
		palco.foto("4_solto_e_indomado");
		r();
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaRinha")), "com um solto, mirar num indomado e apertar R é Rinha");
		palco.fazerNoServidor(p -> br.galetocraft.rinha.GerenciadorRinhas.testeAcabar(p, br.galetocraft.rinha.EventosRinha.Fim.FUGA));
		palco.esperarAte(300, () -> palco.tela().equals("nenhuma"));
		palco.esperar(20);
		palco.conferir(palco.noServidor(p -> Palco.galetos(p).stream().filter(g -> !g.selvagem()).count()) <= 1, "e nenhum duplicado depois dela");
	}

	private void semBando() {
		palco.limpar();
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, new EquipeTreinador(List.of(), List.of(), true, true)));
		palco.esperar(25); // quem passeava ao lado se recolhe no segundo em que o Bando deixa de ter ele
		virar(0);
		r();
		palco.esperar(5);
		palco.log("quem está aqui: " + palco.noServidor(p -> Palco.galetos(p).stream().map(g -> g.especie() + " " + g.papel() + " há " + g.tickCount + " a " + (int) g.distanceTo(p)).toList()));
		palco.conferirIgual(0, palco.noServidor(p -> Palco.galetos(p).size()), "sem Bando, o R não inventa ninguém");
		palco.foto("5_sem_bando");
		final UUID id = palco.bando("quetzalcoco:80").getFirst();
		palco.comando("tp @p 0.5 -60 0.5 0 22");
		palco.esperar(4);
		r();
		palco.esperar(30);
		palco.conferir(palco.noServidor(p -> corpo(p) != null && ColoEMontaria.guardadoFora(p).id().equals(id)), "os grandes também saem");
		palco.foto("5_grande");
		r();
	}
}
