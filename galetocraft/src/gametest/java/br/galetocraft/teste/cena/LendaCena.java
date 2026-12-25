package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mundo.Rumo;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.spawn.AcessoVisitas;
import br.galetocraft.texto.Textos;
import net.minecraft.world.item.ItemStack;

/**
 * A Lenda no mundo (leva 5): o aviso para todos com o lado do mundo, os cinco minutos de espera depois da tempestade, a Pena que ela só aceita
 * vencida, a derrota que não vira rixa e a segunda Lenda do mesmo mundo.
 */
public final class LendaCena implements CenaNoJogo {
	private static final String LENDA = "quetzalcoco";
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		palco.comando("time set noon");
		palco.comando("gamerule minecraft:advance_time false");
		try {
			espera();
			semPena();
			perder();
			vencer(1);
			vencer(2);
		} finally {
			palco.comando("weather clear");
			palco.comando("gamerule minecraft:advance_time true");
			palco.limpar();
		}
	}

	private List<GaloEntity> lendas(net.minecraft.server.level.ServerPlayer p) {
		return Palco.galetos(p).stream().filter(g -> g.especie().equals(LENDA)).toList();
	}

	private String ultimoRecado() {
		return palco.noCliente(mc -> Recados.de(mc.player).isEmpty() ? "" : Recados.de(mc.player).getFirst().texto().getString());
	}

	private void espera() {
		palco.bando("cocorak:80", "cocorrego:80", "esporoco:80");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.comando("weather thunder");
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> p.level().isThundering())), "trovoada");
		final UUID id = palco.noServidor(p -> {
			final GaloEntity g = AcessoVisitas.encontro(p, LENDA);
			return g == null ? null : g.getUUID();
		});
		palco.conferir(id != null, "a Lenda desce perto de quem está no lugar certo");
		if (id == null)
			return;
		palco.esperar(10);
		final String rumo = palco.noServidor(p -> Rumo.nome(p.position(), p.level().getEntity(id).blockPosition())).getString();
		palco.conferirIgual(Textos.s("encontro.desceu.rumo", "Quetzalcocó", rumo), ultimoRecado(), "o aviso na conversa diz para que lado ela está");
		palco.foto("1_desceu");
		palco.comando("weather clear");
		palco.conferir(palco.esperarAte(400, () -> !palco.noServidor(p -> p.level().isThundering())), "a tempestade acabou");
		palco.esperar(210);
		palco.conferirIgual(1, palco.noServidor(p -> lendas(p).size()), "e ela ainda espera");
		palco.fazerNoServidor(AcessoVisitas::lendaEsperou);
		palco.esperar(110);
		palco.conferirIgual(0, palco.noServidor(p -> lendas(p).size()), "passados os cinco minutos, ela vai embora");
		palco.conferirIgual(Textos.s("encontro.partiu", "Quetzalcocó"), ultimoRecado(), "e a conversa conta");
	}

	/** Uma Lenda na mira, sem NoAi: ela se mexe como no mundo. */
	private UUID naFrente() {
		palco.semNinguem();
		palco.comando("tp @p 0.5 -60 -4 0 10");
		return RinhaNoPalco.indomado(palco, LENDA + ":80", 0.5, 3.5);
	}

	private void semPena() {
		palco.comando("clear @p");
		palco.esperar(3);
		final UUID g = naFrente();
		RinhaNoPalco.mirar(palco, g, 5);
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
		palco.esperar(20);
		palco.conferirIgual("nenhuma", palco.tela(), "sem Pena, o primeiro lançamento só avisa");
		palco.foto("2_sem_pena");
		palco.conferir(RinhaNoPalco.lancar(palco, g), "o segundo vale");
		RinhaNoPalco.vez(palco);
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, br.galetocraft.rinha.EventosRinha.Fim.FUGA));
		palco.esperarAte(200, () -> palco.tela().equals("nenhuma") && !palco.noServidor(GerenciadorRinhas::emCena));
	}

	private void comPena() {
		palco.fazerNoServidor(p -> p.getInventory().setItem(0, new ItemStack(ModItens.PENA_CAPTURA)));
		palco.esperar(3);
	}

	private void perder() {
		comPena();
		final UUID g = naFrente();
		palco.conferir(RinhaNoPalco.lancar(palco, g), "com Pena, a Rinha abre na hora");
		RinhaNoPalco.vez(palco);
		palco.conferirIgual("rinha.captura.lenda", palco.noServidor(p -> AcessoRinha.penas(p).getFirst().porque()), "no meio da luta, a Pena não serve, e o menu diz por quê");
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).abrirMenu("itens"));
		palco.esperar(6);
		palco.foto("3_a_pena_espera");
		LutaDeTeste.ateOFim(palco, false);
		palco.esperarAte(400, () -> palco.tela().equals("nenhuma") && !palco.noServidor(GerenciadorRinhas::emCena));
		palco.conferirIgual(List.of(Papel.MATO), palco.noServidor(p -> lendas(p).stream().map(GaloEntity::papel).toList()), "perdeu: ela continua ali, e sem rixa");
		palco.conferir(RinhaNoPalco.lancar(palco, g), "e dá para tentar de novo na mesma aparição");
		RinhaNoPalco.vez(palco);
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, br.galetocraft.rinha.EventosRinha.Fim.FUGA));
		palco.esperarAte(200, () -> palco.tela().equals("nenhuma") && !palco.noServidor(GerenciadorRinhas::emCena));
	}

	private void vencer(int quantas) {
		comPena();
		final UUID g = naFrente();
		palco.conferir(RinhaNoPalco.vencer(palco, g), "venceu a Lenda");
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> lendas(p).stream().anyMatch(l -> l.papel() == Papel.TONTO))), "ela fica tonta, à espera da Pena");
		RinhaNoPalco.mirar(palco, g, 3);
		if (quantas == 1)
			palco.foto("4_vencida");
		palco.contexto.getInput().pressMouse(1);
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> minhas(p)) == quantas), "a Pena a pega com certeza: " + quantas + " neste mundo");
		palco.esperarAte(300, () -> !palco.noServidor(GerenciadorRinhas::emCena));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(5);
	}

	private static long minhas(net.minecraft.server.level.ServerPlayer p) {
		final EquipeTreinador eq = EquipeTreinador.de(p);
		return java.util.stream.Stream.concat(eq.equipe().stream(), eq.reservas().stream()).filter(q -> q.especie().equals(LENDA)).count();
	}
}
