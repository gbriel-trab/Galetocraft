package br.galetocraft.captura;

import java.util.List;

import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.jogador.PenaQueVolta;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** O que acontece com o treinador na entrada (Pena, equipe, metas) e o comando /galetos. */
public final class EventosTreinador {
	private EventosTreinador() {}

	public static void registrar() {
		EquipeTreinador.registrar();
		BandosProntos.registrar();
		Descobertas.registrar();
		QuadrosDasAlas.registrar();
		CapturaPena.registrar();
		br.galetocraft.rinha.Torcida.registrar();
		PenaQueVolta.registrar();

		ServerPlayConnectionEvents.JOIN.register((conexao, envio, servidor) -> {
			final ServerPlayer jogador = conexao.getPlayer();
			// Galetário: tudo o que o jogador já tem conta como descoberto (mundos de antes do sistema também)
			Descobertas.sincronizarBando(jogador);
			// Pena de mundo antigo: a XP que ainda mora no item passa para o jogador, e o álbum que ele já tem conta
			PenaDoJogador.recolherTudo(jogador);
			PenaDoJogador.acompanhar(jogador);
			EscolhaInicial.oferecerNaEntrada(jogador);
			final EquipeTreinador equipe = EquipeTreinador.de(jogador);
			equipe.marcarMetas(jogador);
			if (equipe.recebeuPena())
				return;
			// a primeira Pena vem na primeira entrada; as outras, dormindo (PenaQueVolta)
			final ItemStack pena = new ItemStack(ModItens.PENA_CAPTURA);
			if (!jogador.getInventory().add(pena))
				jogador.drop(pena, false);
			EquipeTreinador.gravar(jogador, equipe.comPenaRecebida());
			jogador.displayClientMessage(Textos.t("pena_item.recebeu").withStyle(ChatFormatting.GOLD), false);
		});

		EventosRinha.CAPTUROU.register((jogador, novo, especieNova, naRinha) -> {
			Caderneta.marcar(jogador, Caderneta.Meta.PENA);
			// a mesma noite em que surgem os galetos da noite (HabitatGaletos)
			if (jogador.level().isDarkOutside())
				Caderneta.marcar(jogador, Caderneta.Meta.NOTURNO);
		});

		CommandRegistrationCallback.EVENT.register((comandos, registros, ambiente) -> comandos.register(
				Commands.literal("galetos").executes(ctx -> listar(ctx.getSource()))
						.then(Commands.literal("inicial").executes(ctx -> {
							final ServerPlayer p = ctx.getSource().getPlayerOrException();
							if (EquipeTreinador.de(p).escolheuInicial())
								ctx.getSource().sendFailure(Textos.t("bando.comando.ja_escolheu"));
							else
								EscolhaInicial.oferecer(p);
							return 1;
						}))));
		EscolhaInicial.registrar();
		br.galetocraft.evolucao.Evolucao.registrar();
		EquiparGolpes.registrar();
		OrganizarBando.registrar();
		Escolhido.registrar();
		Caixas.registrar();
	}

	private static int listar(CommandSourceStack fonte) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		final ServerPlayer jogador = fonte.getPlayerOrException();
		final EquipeTreinador equipe = EquipeTreinador.de(jogador);
		fonte.sendSuccess(() -> Textos.t("bando.comando.bando", equipe.equipe().size(), EquipeTreinador.VAGAS_EQUIPE)
				.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
		linhas(fonte, equipe.equipe());
		if (!equipe.reservas().isEmpty()) {
			fonte.sendSuccess(() -> Textos.t("bando.comando.plantel", equipe.reservas().size())
					.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
			linhas(fonte, equipe.reservas());
		}
		if (equipe.total() == 0)
			fonte.sendSuccess(() -> Textos.t("bando.comando.vazio").withStyle(ChatFormatting.GRAY), false);
		return equipe.total();
	}

	private static void linhas(CommandSourceStack fonte, List<EquipeTreinador.Guardado> lista) {
		int n = 1;
		for (EquipeTreinador.Guardado g : lista) {
			final MutableComponent linha = Component.literal(" " + n++ + ". ").withStyle(ChatFormatting.DARK_GRAY)
					.append(Component.empty().append(Apelidos.nome(g)).withStyle(ChatFormatting.WHITE))
					.append(Component.literal(" " + g.individuo().sexo().simbolo + " ").withStyle(ChatFormatting.GRAY))
					.append(Textos.t("bando.nivel", g.individuo().nivel()).withStyle(ChatFormatting.GRAY));
			fonte.sendSuccess(() -> linha, false);
		}
	}
}
