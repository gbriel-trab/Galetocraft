package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.serialization.JsonOps;

import br.galetocraft.captura.BandosProntos;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.jogador.Preferencias;
import br.galetocraft.mestre.Plumas;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** A equipe do servidor chega inteira e igual à tela do dono: 300 galetos, mudança de um só, renascer e trocar de dimensão. */
public final class SincroniaCena implements CenaNoJogo {
	private static final int MUITOS = 300;

	@Override
	public void rodar(Palco palco) {
		palco.bando("taturico:12", "axococo:12", "vagalo:12");
		igual(palco, 3, "três galetos");

		palco.fazerNoServidor(p -> {
			final List<String> especies = new ArrayList<>();
			DadosGaletocraft.get().especies().forEach(e -> especies.add(e.id()));
			final EquipeTreinador eq = EquipeTreinador.de(p);
			final List<EquipeTreinador.Guardado> plantel = new ArrayList<>();
			for (int i = 0; i < MUITOS - 3; i++)
				plantel.add(Palco.galeto(especies.get(i % especies.size()) + ":" + (1 + i % 60), p.getRandom()));
			EquipeTreinador.gravar(p, new EquipeTreinador(eq.equipe(), List.copyOf(plantel), true, true));
		});
		igual(palco, MUITOS, MUITOS + " galetos de uma vez");

		// XP muda no lugar, sem trocar o objeto: antes isto não chegava à tela
		final UUID um = palco.noServidor(p -> EquipeTreinador.de(p).reservas().get(200).id());
		final Object vizinho = palco.noCliente(mc -> cliente(mc.player).reservas().get(201));
		palco.fazerNoServidor(p -> {
			EquipeTreinador.de(p).achar(um).individuo().ganharXp(123);
			EquipeTreinador.gravar(p, EquipeTreinador.de(p).copia());
		});
		igual(palco, MUITOS, "XP de um só");
		palco.conferir(palco.noCliente(mc -> cliente(mc.player).reservas().get(201)) == vizinho, "o vizinho não viajou de novo");

		palco.fazerNoServidor(p -> {
			EquipeTreinador eq = EquipeTreinador.de(p);
			eq = eq.trocar(eq.equipe().get(1).id(), um).porNaFrente(um).favoritar(um);
			eq = eq.sem(eq.reservas().get(5).id()).comCapturado(Palco.galeto("salambrasa:9", p.getRandom()));
			EquipeTreinador.gravar(p, eq);
		});
		igual(palco, MUITOS, "troca, primeiro da fila, estrela, um que saiu e um que chegou");

		// renascer: o jogador é outro objeto nos dois lados
		palco.comando("gamerule keep_inventory true");
		palco.comando("kill @p");
		palco.conferir(palco.esperarAte(100, () -> palco.noCliente(mc -> mc.player != null && mc.player.isDeadOrDying())), "caí");
		palco.fazerNoCliente(mc -> {
			mc.player.respawn();
			mc.setScreen(null);
		});
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(Player::isAlive) && palco.noCliente(mc -> mc.player != null && mc.player.isAlive())), "renasci");
		igual(palco, MUITOS, "depois de renascer");

		palco.comando("execute in minecraft:the_nether run tp @p 0 100 0");
		palco.conferir(palco.esperarAte(600, () -> palco.noServidor(p -> p.level().dimension() == Level.NETHER) && palco.noCliente(mc -> mc.level != null && mc.level.dimension() == Level.NETHER)), "cheguei ao Nether");
		igual(palco, MUITOS, "no Nether");
		palco.comando("execute in minecraft:overworld run tp @p 0.5 -60 0.5");
		palco.conferir(palco.esperarAte(600, () -> palco.noCliente(mc -> mc.level != null && mc.level.dimension() == Level.OVERWORLD)), "voltei");
		igual(palco, MUITOS, "de volta");
		palco.comando("gamerule keep_inventory false");

		// os outros dados do jogador continuam chegando pelo caminho de sempre
		palco.fazerNoServidor(p -> {
			final var esp = DadosGaletocraft.get().especie("cocorak");
			Descobertas.capturar(p, esp, br.galetocraft.galo.Individuo.novo(esp, p.getRandom(), 5));
			p.setAttached(PenaDoJogador.TIPO, PenaDoJogador.xp(p) + 77);
			Plumas.vencer(p, "ventania");
			BandosProntos.atender(p, new BandosProntos.Pedido(true, 1));
			p.setAttached(Preferencias.TIPO, java.util.Map.of(Preferencias.DIVIDIR_XP, false));
		});
		palco.esperar(10);
		palco.conferirIgual(palco.noServidor(PenaDoJogador::xp), palco.noCliente(mc -> PenaDoJogador.xp(mc.player)), "XP da Pena");
		palco.conferir(palco.noCliente(mc -> Descobertas.de(mc.player).conhecimento("cocorak") == Descobertas.Conhecimento.CAPTURADA), "Descobertas");
		palco.conferirIgual(palco.noServidor(p -> p.getAttachedOrElse(Plumas.TIPO, List.of())), palco.noCliente(mc -> mc.player.getAttachedOrElse(Plumas.TIPO, List.of())), "Plumas");
		palco.conferirIgual(palco.noServidor(p -> BandosProntos.de(p, 1)), palco.noCliente(mc -> BandosProntos.de(mc.player, 1)), "Bandos prontos");
		palco.conferir(palco.noCliente(mc -> !Preferencias.de(mc.player, Preferencias.DIVIDIR_XP)), "Preferências");
		palco.fazerNoServidor(p -> p.setAttached(Preferencias.TIPO, java.util.Map.of()));
	}

	private static EquipeTreinador cliente(Player p) {
		return p.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
	}

	private static String forma(EquipeTreinador eq) {
		return EquipeTreinador.CODEC.encodeStart(JsonOps.INSTANCE, eq).getOrThrow().toString();
	}

	private static void igual(Palco palco, int quantos, String oQue) {
		palco.esperar(10);
		final String s = palco.noServidor(p -> forma(EquipeTreinador.de(p))), c = palco.noCliente(mc -> forma(cliente(mc.player)));
		final int n = palco.noCliente(mc -> cliente(mc.player).total());
		palco.conferir(s.equals(c) && n == quantos, "tela igual ao servidor: " + oQue + " (" + n + " galetos)");
	}
}
