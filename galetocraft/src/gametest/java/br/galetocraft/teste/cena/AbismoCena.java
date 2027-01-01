package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * O Nidhárok, o Devorador do Abismo: em casa, no Nether, e a luta em três partes, cada uma com um golpe dele. Depois de vencido, a Pena o pega.
 * GALETO_PARTE=casa,luta,pena roda só algumas partes; GALETO_PASSO é de quantos em quantos ticks sai uma foto dos golpes dele.
 */
public final class AbismoCena implements CenaNoJogo {
	private static final String ELE = "nidharok";
	private static final List<String> GOLPES = List.of("gc051o003", "gc051o004", "gc051o005");
	private static final int PASSO = Integer.parseInt(System.getenv().getOrDefault("GALETO_PASSO", "7"));
	private final List<String> partes = List.of(System.getenv().getOrDefault("GALETO_PARTE", "casa,luta,pena").split(","));
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		Relogio.comandos(palco, "time set noon", "gamerule minecraft:advance_time false");
		if (partes.contains("casa"))
			emCasa();
		if (partes.contains("luta"))
			luta();
		if (partes.contains("pena"))
			pena();
		palco.comando("gamerule minecraft:advance_time true");
		palco.limpar();
	}

	/** Parado, andando e cantando no Nether, com uma pessoa do lado para dar o tamanho. */
	private void emCasa() {
		final String la = "execute in minecraft:the_nether run ";
		palco.comando(la + "tp @p 0.5 101 -7 0 0");
		palco.esperar(40);
		palco.comando(la + "fill -16 99 -16 16 99 24 minecraft:netherrack");
		palco.comando(la + "fill -16 100 -16 16 116 24 minecraft:air");
		palco.comando(la + "fill -16 99 12 -6 99 24 minecraft:lava");
		palco.comando(la + "tp @p 0.5 100 -7 0 0");
		palco.comando("gamemode spectator @p");
		palco.comando(la + "summon galetocraft:" + ELE + " 0.5 100 6 {Rotation:[180f,0f]}");
		palco.esperar(40);
		final UUID id = palco.noServidor(p -> Palco.galetos(p).stream().filter(g -> g.especie().equals(ELE)).findFirst().map(GaloEntity::getUUID).orElse(null));
		palco.conferir(id != null, "ele está no Nether");
		if (id != null) {
			de(id, 11, 30, 2.5);
			palco.foto("1_nether_com_o_nome");
			palco.fazerNoCliente(mc -> mc.options.hideGui = true);
			palco.foto("1_nether_parado");
			palco.fazerNoServidor(p -> RinhaNoPalco.achar(p, id).getNavigation().moveTo(6.5, 100, -2, 1));
			palco.esperar(18);
			de(id, 11, 70, 2.5);
			palco.foto("1_nether_anda");
			de(id, 7, 20, 4.5);
			palco.foto("1_nether_cara");
			palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		}
		palco.comando(la + "kill @e[type=galetocraft:" + ELE + "]");
		palco.comando("gamemode survival @p");
		palco.comando("execute in minecraft:overworld run tp @p 0.5 -60 0.5 0 0");
		palco.esperar(30);
	}

	private void de(UUID id, double longe, double graus, double alto) {
		palco.fazerNoServidor(p -> {
			final GaloEntity g = RinhaNoPalco.achar(p, id);
			final Vec3 v = g.position().add(new Vec3(0, 0, longe).yRot((float) Math.toRadians(-g.getYRot() - graus))).add(0, alto, 0);
			p.teleportTo(v.x, v.y - p.getEyeHeight(), v.z);
			p.lookAt(EntityAnchorArgument.Anchor.EYES, g.position().add(0, g.alturaDoDesenho() * 0.5, 0));
			p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
		});
		palco.esperar(3);
	}

	private UUID naFrente() {
		palco.semNinguem();
		palco.fazerNoServidor(br.galetocraft.cura.Saude::curar);
		palco.fazerNoServidor(p -> p.getInventory().setItem(0, new ItemStack(ModItens.PENA_CAPTURA, 4)));
		palco.fazerNoCliente(mc -> mc.player.getInventory().setSelectedSlot(0));
		palco.comando("tp @p 0.5 -60 -4 0 10");
		return RinhaNoPalco.indomado(palco, ELE + ":50", 0.5, 4.5);
	}

	private void luta() {
		palco.comando("fill -24 -60 -24 24 -45 24 minecraft:air");
		palco.bando("cocorak:50", "kintsugema:50", "garnaparte:50");
		final UUID id = naFrente();
		palco.conferir(RinhaNoPalco.lancar(palco, id), "a Rinha com ele abre");
		LutaDeTeste.suaVez(palco);
		palco.esperar(70);
		for (int parte = 0; parte < 3; parte++) {
			palco.foto("2_parte" + (parte + 1) + "_aviso");
			String usou = null;
			for (int i = 0; i < 6 && !GOLPES.get(parte).equals(usou); i++) { // o galeto da pessoa pode se esquivar, e ele, perder a vez
				palco.fazerNoServidor(AcessoRinha::descansarSeus);
				palco.fazerNoServidor(p -> AcessoRinha.soCom(p, "concentracao"));
				final int p0 = parte, vez = i;
				LutaDeTeste.jogar(palco, false);
				for (int f = 0; f < 200 / (PASSO + 1) && palco.noCliente(mc -> mc.screen instanceof br.galetocraft.client.tela.TelaRinha t && t.aguardando()); f++) {
					palco.esperar(PASSO);
					palco.foto(String.format("2_parte%d_vez%d_%02d", p0 + 1, vez, f));
				}
				RinhaNoPalco.vez(palco);
				usou = palco.noServidor(AcessoRinha::ultimoDele);
			}
			palco.conferirIgual(GOLPES.get(parte), usou, "na parte " + (parte + 1) + ", o golpe dele");
			if (parte == 2)
				break;
			palco.fazerNoServidor(AcessoRinha::pertoDoRisco);
			for (int i = 0; i < 10; i++) { // o golpe que chega no risco: se ele se esquivar, o galeto descansa e tenta de novo
				palco.fazerNoServidor(AcessoRinha::descansarSeus);
				palco.fazerNoServidor(p -> AcessoRinha.soCom(p, "G047"));
				LutaDeTeste.jogar(palco, true);
				RinhaNoPalco.vez(palco);
				if (palco.noServidor(p -> AcessoRinha.emCampo(p)[1] != null) && passou(parte + 1))
					break;
			}
			palco.conferir(passou(parte + 1), "a luta muda para a parte " + (parte + 2));
		}
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		palco.conferir(palco.esperarAte(300, () -> palco.tela().equals("nenhuma") && !palco.noServidor(GerenciadorRinhas::emCena)), "a luta acaba");
	}

	private boolean passou(int parte) {
		return palco.noServidor(p -> AcessoRinha.parteDoChefe(p)) >= parte;
	}

	private void pena() {
		palco.bando("cocorak:50", "kintsugema:50", "garnaparte:50");
		final UUID id = naFrente();
		palco.conferir(RinhaNoPalco.vencer(palco, id), "venceu o Devorador");
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> Palco.galetos(p).stream().anyMatch(g -> g.especie().equals(ELE) && g.papel() == Papel.TONTO))), "ele fica tonto, à espera da Pena");
		RinhaNoPalco.mirar(palco, id, 4);
		palco.foto("3_vencido");
		palco.contexto.getInput().pressMouse(1);
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> br.galetocraft.captura.EquipeTreinador.de(p).equipe().stream().anyMatch(g -> g.especie().equals(ELE)))), "a Pena o pega com certeza");
		palco.esperarAte(300, () -> !palco.noServidor(GerenciadorRinhas::emCena));
		palco.esperar(20);
		palco.foto("3_no_bando");
	}
}
