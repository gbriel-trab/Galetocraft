package br.galetocraft.captura;

import java.util.List;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.registro.ModItens;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Pena de Captura na primeira entrada e o comando /galetos (lista da equipe até existir o Galetário). */
public final class EventosTreinador {
	private EventosTreinador() {}

	public static void registrar() {
		EquipeTreinador.registrar();
		Descobertas.registrar();
		br.galetocraft.rinha.Torcida.registrar();

		// PROVISÓRIO: o banco diz que a Pena é o instrumento único do treinador, mas não diz como ele a obtém.
		// Por enquanto ela é entregue uma vez, na primeira entrada no mundo.
		ServerPlayConnectionEvents.JOIN.register((conexao, envio, servidor) -> {
			final ServerPlayer jogador = conexao.getPlayer();
			// Galetário: tudo o que o jogador já tem conta como descoberto (mundos de antes do sistema também)
			Descobertas.sincronizarBando(jogador);
			EscolhaInicial.oferecer(jogador);
			final EquipeTreinador equipe = EquipeTreinador.de(jogador);
			if (equipe.recebeuPena())
				return;
			final ItemStack pena = new ItemStack(ModItens.PENA_CAPTURA);
			if (!jogador.getInventory().add(pena))
				jogador.drop(pena, false);
			jogador.setAttached(EquipeTreinador.TIPO, equipe.comPenaRecebida());
			jogador.displayClientMessage(Component.literal("Você recebeu a Pena de Captura! Mire num galeto indomado e clique com o botão direito.")
					.withStyle(ChatFormatting.GOLD), false);
		});

		CommandRegistrationCallback.EVENT.register((comandos, registros, ambiente) -> comandos.register(
				Commands.literal("galetos").executes(ctx -> listar(ctx.getSource()))
						.then(Commands.literal("inicial").executes(ctx -> {
							final ServerPlayer p = ctx.getSource().getPlayerOrException();
							if (EquipeTreinador.de(p).escolheuInicial())
								ctx.getSource().sendFailure(Component.literal("Você já escolheu o seu inicial."));
							else
								EscolhaInicial.oferecer(p);
							return 1;
						}))));
		EscolhaInicial.registrar();
		EquiparGolpes.registrar();
		OrganizarBando.registrar();
	}

	private static int listar(CommandSourceStack fonte) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		final ServerPlayer jogador = fonte.getPlayerOrException();
		final EquipeTreinador equipe = EquipeTreinador.de(jogador);
		fonte.sendSuccess(() -> Component.literal("Bando (" + equipe.equipe().size() + "/" + EquipeTreinador.VAGAS_EQUIPE + ")")
				.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
		linhas(fonte, equipe.equipe());
		if (!equipe.reservas().isEmpty()) {
			fonte.sendSuccess(() -> Component.literal("Plantel (" + equipe.reservas().size() + ")")
					.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
			linhas(fonte, equipe.reservas());
		}
		if (equipe.total() == 0)
			fonte.sendSuccess(() -> Component.literal("Nenhum galeto ainda. Use a Pena de Captura!").withStyle(ChatFormatting.GRAY), false);
		return equipe.total();
	}

	private static void linhas(CommandSourceStack fonte, List<EquipeTreinador.Guardado> lista) {
		int n = 1;
		for (EquipeTreinador.Guardado g : lista) {
			final Especie esp = DadosGaletocraft.get().especie(g.especie());
			final Individuo ind = g.individuo();
			final MutableComponent linha = Component.literal(" " + n++ + ". ").withStyle(ChatFormatting.DARK_GRAY)
					.append(Component.literal(esp == null ? g.especie() : esp.codigo() + " " + esp.nome()).withStyle(ChatFormatting.WHITE))
					.append(Component.literal(" " + ind.sexo().simbolo + " Nv. " + ind.nivel()).withStyle(ChatFormatting.GRAY));
			fonte.sendSuccess(() -> linha, false);
		}
	}
}
