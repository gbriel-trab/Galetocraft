package br.galetocraft.teste.cena;

import br.galetocraft.client.Opcoes;
import br.galetocraft.client.tela.TelaGaletario;
import br.galetocraft.client.tela.TelaSons;
import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.jogador.Preferencias;
import br.galetocraft.registro.ModItens;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** O que as outras partes usam: Pena do jogador, preferências, sons, regras de mundo e a cama de palha. */
public final class BaseCena implements CenaNoJogo {
	@Override
	public void rodar(Palco palco) {
		// a Pena de mundo antigo passa o nível para o jogador uma vez só
		palco.bando("taturico:12", "axococo:12");
		final long antiga = palco.noServidor(p -> {
			final ItemStack pena = new ItemStack(ModItens.PENA_CAPTURA);
			pena.set(ModItens.PENA_XP, 5000L);
			PenaDoJogador.recolher(p, pena);
			final long no = PenaDoJogador.xp(p);
			PenaDoJogador.recolher(p, pena);
			return no == PenaDoJogador.xp(p) && pena.getOrDefault(ModItens.PENA_XP, 0L) == 0L ? no : -1;
		});
		palco.conferirIgual(5000L, antiga, "XP da Pena antiga no jogador, item zerado");
		palco.esperar(5);
		palco.conferirIgual(5000L, palco.noCliente(mc -> PenaDoJogador.xp(mc.player)), "XP da Pena chega ao computador do jogador");

		palco.conferir(palco.noServidor(p -> Preferencias.de(p, Preferencias.DIVIDIR_XP)), "dividir XP começa ligado");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Preferencias.Mudar(Preferencias.DIVIDIR_XP, false)));
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Preferencias.Mudar("inventada", true)));
		palco.esperar(10);
		palco.conferir(palco.noServidor(p -> !Preferencias.de(p, Preferencias.DIVIDIR_XP) && !Preferencias.de(p, "inventada")), "a escolha chega ao servidor; chave inventada não");
		palco.conferir(palco.noCliente(mc -> !Preferencias.de(mc.player, Preferencias.DIVIDIR_XP)), "a escolha volta sincronizada");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Preferencias.Mudar(Preferencias.DIVIDIR_XP, true)));

		// sons: volume por nome do som
		palco.conferir(palco.noCliente(mc -> {
			final int v = Opcoes.vozes(), m = Opcoes.musica();
			Opcoes.vozes(0);
			Opcoes.musica(3);
			final boolean certo = Opcoes.volume(Identifier.parse("galetocraft:voz.canto")) == 0 && Opcoes.volume(Identifier.parse("galetocraft:banda.zabumba")) == 1
					&& Opcoes.volume(Identifier.parse("minecraft:entity.generic.eat")) == 1;
			Opcoes.vozes(v);
			Opcoes.musica(m);
			return certo;
		}), "mudo cala as vozes, não a banda nem o resto do jogo");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario(0)));
		palco.esperar(5);
		palco.foto("galetario");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaSons(mc.screen)));
		palco.esperar(5);
		palco.foto("sons");
		palco.fazerNoCliente(mc -> mc.screen.onClose());
		palco.conferirIgual("TelaGaletario", palco.tela(), "fechar os sons volta ao Galetário");

		// despedida: corre para longe e some, sem poder ser desafiado nem capturado
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("summon galetocraft:taturico 0 -60 5");
		palco.esperar(5);
		final double[] antes = palco.noServidor(p -> {
			final var g = Palco.galetos(p).get(0);
			g.irEmbora();
			return new double[] { g.getX(), g.getZ(), g.distanceTo(p) };
		});
		palco.conferir(palco.noServidor(p -> !Palco.galetos(p).get(0).desafiavel() && !Palco.galetos(p).get(0).capturavel()), "indo embora, ninguém mexe com ele");
		palco.esperar(30);
		final double[] depois = palco.noServidor(p -> Palco.galetos(p).stream().findFirst()
				.map(g -> new double[] { Math.hypot(g.getX() - antes[0], g.getZ() - antes[1]), g.distanceTo(p) }).orElse(new double[2]));
		// ele escolhe o rumo na metade de lá do mapa: pode sair de lado, então conta o quanto correu e se ficou mais longe
		palco.conferir(depois[0] > 3 && depois[1] > antes[2] + 0.5,
				"corre para longe (andou " + depois[0] + " blocos; do jogador, de " + antes[2] + " a " + depois[1] + ")");
		palco.foto("despedida");
		palco.conferir(palco.esperarAte(220, () -> palco.noServidor(p -> Palco.galetos(p).isEmpty())), "some no mato");

		palco.conferirIgual(10, palco.noServidor(p -> p.level().getGameRules().get(br.galetocraft.registro.ModRegras.VISITAS_POR_JOGADOR)), "regra de visitas");
		// a cama de palha existe como receita
		palco.conferir(palco.noServidor(p -> p.level().getServer().getRecipeManager().getRecipes().stream()
				.anyMatch(r -> r.id().identifier().toString().equals("galetocraft:cama_de_palha"))), "receita da cama de palha");
	}
}
