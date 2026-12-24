package br.galetocraft.captura;

import java.util.List;
import java.util.UUID;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galo.Individuo;
import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rival.Rivais;
import br.galetocraft.texto.Textos;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Captura direta no mundo com a Pena (regras v1215–v1259 do banco vigente):
 * <ul>
 * <li>mirar no Cocorídeo selvagem, botão direito, sem arremesso; alcance fixo de 12 blocos; blocos sólidos no
 * caminho impedem a tentativa;</li>
 * <li>resultado calculado na hora: P = 100·força/(força + D), força = R × F, D = 1 + (nível − 1)/60;
 * Lendário só com a Pena nível 5;</li>
 * <li>sucesso: Feixe do Rubi simplificado (só visual) e o galeto é absorvido pelo rubi, indo para a equipe
 * ou para as reservas; a Pena ganha XP = XP-base da raridade + 2 × nível;</li>
 * <li>o rival de topete só atende à Pena do dono da rixa; de crista baixa, depois da revanche, ela pega com certeza
 * (Lenda continua pedindo a Pena 5) e ele leva o apelido com ele ({@link Rivais});</li>
 * <li>falha: o galeto fica no mundo sem reação e pode receber nova tentativa na hora (v1241). A espera da v1259
 * foi retirada por decisão do dono em 21/11/2026.</li>
 * </ul>
 */
public final class CapturaPena {
	private static final int COR_RUBI = 0xE0115F;

	private CapturaPena() {}

	/** O galeto na mira do jogador até o alcance da Pena, se não houver bloco sólido no caminho. */
	public static GaloEntity alvoNaMira(Player jogador) {
		return alvoNaMira(jogador, DadosGaletocraft.get().alcanceCaptura());
	}

	/** O galeto que a Pena pode tentar na mira até o alcance dado, com linha de visão livre. */
	public static GaloEntity alvoNaMira(Player jogador, double alcance) {
		return alvoNaMira(jogador, alcance, GaloEntity::capturavel);
	}

	/** O galeto que serve ({@code GaloEntity::capturavel}, {@code GaloEntity::desafiavel}...) na mira até o alcance dado. */
	public static GaloEntity alvoNaMira(Player jogador, double alcance, java.util.function.Predicate<GaloEntity> serve) {
		final Vec3 olho = jogador.getEyePosition();
		final Vec3 fim = olho.add(jogador.getViewVector(1f).scale(alcance));
		final AABB caixa = jogador.getBoundingBox().expandTowards(fim.subtract(olho)).inflate(1.0);
		final EntityHitResult acerto = ProjectileUtil.getEntityHitResult(jogador, olho, fim, caixa,
				e -> e instanceof GaloEntity g && serve.test(g), alcance * alcance);
		if (acerto == null || !(acerto.getEntity() instanceof GaloEntity galo))
			return null;
		return visivel(jogador, acerto.getLocation()) ? galo : null;
	}

	private static boolean visivel(Player jogador, Vec3 ponto) {
		final Vec3 olho = jogador.getEyePosition();
		return jogador.level().clip(new ClipContext(olho, ponto, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
				jogador)).getType() == HitResult.Type.MISS;
	}

	/** Uma tentativa de captura (lado do servidor). */
	public static void tentar(ServerPlayer jogador, ItemStack pena, GaloEntity alvo) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final Especie esp = alvo.dadosEspecie();
		if (esp == null || !alvo.capturavel())
			return;

		// tentativa válida: alcance e linha de visão
		if (jogador.distanceTo(alvo) > d.alcanceCaptura() + alvo.getBbWidth() / 2
				|| !visivel(jogador, alvo.getBoundingBox().getCenter())) {
			aviso(jogador, "captura.fora_de_alcance", ChatFormatting.GRAY);
			return;
		}
		if (Rivais.barrarPena(jogador, alvo))
			return;
		PenaDoJogador.recolher(jogador, pena);
		final int nivelPena = PenaDoJogador.nivel(jogador);
		if (Regras.lendario(esp.raridade()) && nivelPena < 5) {
			aviso(jogador, "captura.so_nivel_5", ChatFormatting.LIGHT_PURPLE);
			return;
		}
		final Individuo ind = alvo.individuo();
		final double chance = Regras.chanceCaptura(d, esp.raridade(), ind.nivel(), nivelPena, 1.0, 1.0);
		final boolean sucesso = Rivais.entregue(alvo, jogador) || jogador.getRandom().nextDouble() * 100.0 < chance;

		if (!sucesso) {
			aviso(jogador, "captura.falhou", ChatFormatting.RED);
			return;
		}

		feixeDoRubi((ServerLevel) jogador.level(), jogador, alvo);

		final EquipeTreinador.Guardado guardado = guardar(jogador, esp, ind, false);
		alvo.discard();
		final EquipeTreinador depois = EquipeTreinador.de(jogador);
		if (!guardado.memoria().apelido().isEmpty()) { // era o rival: chega chamado pelo nome inteiro
			final String sexo = Apelidos.sexo(ind);
			jogador.displayClientMessage((depois.foiParaEquipe(guardado)
					? Textos.t("rival.capturado.bando." + sexo, Apelidos.nome(guardado), depois.equipe().size(), EquipeTreinador.VAGAS_EQUIPE)
					: Textos.t("rival.capturado.plantel." + sexo, Apelidos.nome(guardado))).withStyle(ChatFormatting.GOLD), true);
			return;
		}
		jogador.displayClientMessage((depois.foiParaEquipe(guardado)
				? Textos.t("captura.bando", esp.nome(), ind.sexo().simbolo, ind.nivel(), depois.equipe().size(), EquipeTreinador.VAGAS_EQUIPE)
				: Textos.t("captura.plantel", esp.nome(), ind.sexo().simbolo, ind.nivel())).withStyle(ChatFormatting.GOLD), true);
	}

	/**
	 * Uma pena no menu ITENS da Rinha.
	 *
	 * @param indice o da ação "captura": 0 = a Pena de Captura; 1 + a ordem da {@link PenaEspecial} = uma especial
	 * @param porque a chave do texto que diz por que não dá agora ("" se dá)
	 */
	public record Opcao(int indice, Item item, int quantos, boolean pode, String porque) {}

	/** As penas que este jogador tem para tentar o galeto do mato com quem está na Rinha. */
	public static List<Opcao> opcoesNaRinha(ServerPlayer jogador, Especie dele) {
		final int quantas = jogador.getInventory().countItem(ModItens.PENA_CAPTURA);
		final boolean pode = !Regras.lendario(dele.raridade()) || PenaDoJogador.nivel(jogador) >= 5;
		return quantas == 0 ? List.of() : List.of(new Opcao(0, ModItens.PENA_CAPTURA, quantas, pode, pode ? "" : "rinha.captura.so_nivel_5"));
	}

	/**
	 * Põe na equipe um galeto que a Pena acabou de pegar (no mundo ou no meio de uma Rinha): anota lugar e dia, revela a
	 * espécie no Galetário, dá XP à Pena, deixa o rival com o apelido que ele já tinha e avisa o resto do jogo
	 * ({@link EventosRinha#CAPTUROU}). Devolve como ficou.
	 */
	public static EquipeTreinador.Guardado guardar(ServerPlayer jogador, Especie esp, Individuo ind, boolean naRinha) {
		final boolean especieNova = Descobertas.de(jogador).conhecimento(esp.id()) != Descobertas.Conhecimento.CAPTURADA;
		final String apelido = Rivais.levarApelido(jogador, ind, naRinha);
		final Memoria memoria = Memoria.deHoje(jogador);
		final EquipeTreinador.Guardado novo = new EquipeTreinador.Guardado(UUID.randomUUID(), esp.id(), ind,
				apelido.isEmpty() ? memoria : memoria.comApelido(apelido));
		EquipeTreinador.gravar(jogador, EquipeTreinador.de(jogador).comCapturado(novo));
		Descobertas.capturar(jogador, esp, ind);
		ganharXpPena(jogador, esp, ind.nivel());
		EventosRinha.CAPTUROU.invoker().capturou(jogador, novo, especieNova, naRinha);
		return novo;
	}

	private static void ganharXpPena(ServerPlayer jogador, Especie esp, int nivelAlvo) {
		final int antes = PenaDoJogador.nivel(jogador);
		if (antes >= 5)
			return; // sem nova XP depois do nível 5
		PenaDoJogador.ganhar(jogador, Regras.xpCaptura(DadosGaletocraft.get(), esp.raridade(), nivelAlvo));
		final int depois = PenaDoJogador.nivel(jogador);
		if (depois > antes) {
			jogador.level().playSound(null, jogador.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.2f);
			jogador.displayClientMessage(Textos.t("captura.pena_subiu", depois).withStyle(ChatFormatting.LIGHT_PURPLE), false);
		}
	}

	/** Feixe do Rubi simplificado: uma linha breve de pó vermelho até o galeto e um brilho no lugar dele. */
	public static void feixeDoRubi(ServerLevel mundo, Player jogador, Entity alvo) {
		final Vec3 inicio = jogador.getEyePosition().add(jogador.getViewVector(1f).scale(0.6)).subtract(0, 0.35, 0);
		final Vec3 fim = alvo.getBoundingBox().getCenter();
		final int passos = Math.max(6, (int) (inicio.distanceTo(fim) * 4));
		final DustParticleOptions rubi = new DustParticleOptions(COR_RUBI, 1.2f);
		for (int i = 0; i <= passos; i++) {
			final Vec3 p = inicio.lerp(fim, i / (double) passos);
			mundo.sendParticles(rubi, p.x, p.y, p.z, 1, 0, 0, 0, 0);
		}
		mundo.sendParticles(ParticleTypes.END_ROD, fim.x, fim.y, fim.z, 12, alvo.getBbWidth() / 3, alvo.getBbHeight() / 3,
				alvo.getBbWidth() / 3, 0.02);
		mundo.playSound(null, alvo.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.4f);
	}

	private static void aviso(ServerPlayer jogador, String chave, ChatFormatting cor) {
		jogador.displayClientMessage(Textos.t(chave).withStyle(cor), true);
	}
}
