package br.galetocraft.teste.cena;

import java.util.Objects;
import java.util.function.Predicate;

import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.client.trabalho.Ajuda;
import br.galetocraft.entidade.GaloEntity;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** O companheiro e a tecla da ajuda numa cena: olhar, pedir, saber quem está fora e contar blocos e itens. */
final class AjudaNoPalco {
	private AjudaNoPalco() {}

	/** Deixa o palco vazio (chão de grama, só ar em cima, mochila vazia) e o Bando inteiro na pena. */
	static void limpo(Palco palco) {
		palco.fazerNoServidor(ColoEMontaria::recolher);
		palco.comando("gamerule max_block_modifications 100000000");
		palco.comando("fill -24 -60 -24 24 -30 32 air");
		palco.comando("fill -24 -61 -24 24 -61 32 grass_block");
		palco.comando("fill -24 -63 -24 24 -62 32 dirt");
		palco.semNinguem();
		palco.comando("clear @p");
		palco.comando("effect clear @p");
		palco.fazerNoCliente(mc -> {
			mc.getToastManager().clear();
			mc.gui.getChat().clearMessages(true);
		});
		em(palco, 0.5, 0.5, new Vec3(0.5, -58.4, 20));
	}

	/** Põe a pessoa ali, no chão, olhando para este ponto. */
	static void em(Palco palco, double x, double z, Vec3 olhar) {
		em(palco, new Vec3(x, -60, z), olhar);
	}

	static void em(Palco palco, Vec3 onde, Vec3 olhar) {
		palco.fazerNoServidor(p -> {
			p.teleportTo(onde.x, onde.y, onde.z);
			p.lookAt(EntityAnchorArgument.Anchor.EYES, olhar);
			p.connection.teleport(onde.x, onde.y, onde.z, p.getYRot(), p.getXRot());
		});
		palco.esperar(8);
	}

	/** Um toque na tecla. */
	static void pedir(Palco palco) {
		palco.contexto.getInput().pressKey(Ajuda.TECLA);
	}

	/** A tecla apertada por meio segundo. */
	static void segurar(Palco palco) {
		palco.contexto.getInput().holdKeyFor(Ajuda.TECLA, 14);
		palco.esperar(4);
	}

	/** A espécie de quem está fora ("" = ninguém), para o servidor. */
	static String fora(Palco palco) {
		return palco.noServidor(p -> ColoEMontaria.guardadoFora(p) == null ? "" : ColoEMontaria.guardadoFora(p).especie());
	}

	/** O trabalho que aparece no quadradinho ("" = à toa). */
	static String faz(Palco palco) {
		return palco.noCliente(mc -> Ajuda.agora().talento().map(t -> t.id()).orElse(""));
	}

	/** O que a dica da mira mostra: "trabalho espécie" ("" = nada). */
	static String dica(Palco palco) {
		return palco.noCliente(mc -> {
			final Ajuda.Servico s = Ajuda.dica(mc.player);
			return s == null ? "" : s.talento().id() + " " + s.escolha().quem().especie();
		});
	}

	/** Pede, confere que ele saiu e começou em meio segundo, e quem foi. */
	static void pedirE(Palco palco, String especie, String trabalho) {
		pedir(palco);
		palco.conferir(palco.esperarAte(10, () -> fora(palco).equals(especie) && corpo(palco)), "em meio segundo " + especie + " está ao lado (" + fora(palco) + ")");
		palco.conferir(palco.esperarAte(8, () -> faz(palco).equals(trabalho)) || trabalho.isEmpty(), "e o quadradinho mostra " + trabalho + " (" + faz(palco) + ")");
	}

	static boolean corpo(Palco palco) {
		return palco.noServidor(p -> ColoEMontaria.corpo(p) != null);
	}

	/** Espera ele acabar o que faz. */
	static void acabar(Palco palco, int limite) {
		palco.esperar(5);
		palco.conferir(palco.esperarAte(limite, () -> faz(palco).isEmpty()), "ele acaba o serviço (" + faz(palco) + ")");
		palco.esperar(3);
	}

	static GaloEntity ele(ServerPlayer p) {
		return Objects.requireNonNull(ColoEMontaria.corpo(p), "ninguém fora");
	}

	/** Quantos blocos assim há neste pedaço. */
	static int blocos(Palco palco, int x0, int y0, int z0, int x1, int y1, int z1, Predicate<BlockState> qual) {
		return palco.noServidor(p -> {
			int n = 0;
			for (BlockPos b : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1))
				if (qual.test(p.level().getBlockState(b)))
					n++;
			return n;
		});
	}

	static BlockState bloco(Palco palco, int x, int y, int z) {
		return palco.noServidor(p -> p.level().getBlockState(new BlockPos(x, y, z)));
	}

	/** Quantos destes a pessoa tem na mochila. */
	static int tem(Palco palco, Item i) {
		return palco.noServidor(p -> p.getInventory().countItem(i));
	}
}
