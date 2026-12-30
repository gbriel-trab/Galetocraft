package br.galetocraft.client.trabalho;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.banda.Bandinha;
import br.galetocraft.client.tela.AjudaNaTela;
import br.galetocraft.client.tela.Escolhendo;
import br.galetocraft.client.tela.TelaAlforje;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.jogador.Preferencias;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.companheiro.Alforje;
import br.galetocraft.trabalho.companheiro.Companheiro;
import br.galetocraft.trabalho.companheiro.Companheiro.Andamento;
import br.galetocraft.trabalho.companheiro.Dupla;
import br.galetocraft.trabalho.companheiro.Medidas;
import br.galetocraft.trabalho.companheiro.Ordens;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A tecla da ajuda e o que o jogo desta pessoa sabe do companheiro: quem está fora, o que ele faz e o serviço que ela tem na mira. */
public final class Ajuda {
	/** Tecla Z: pede o serviço que está na mira; segurando, o companheiro volta para o Bando. */
	public static final KeyMapping TECLA = KeyBindingHelper.registerKeyBinding(
			new KeyMapping("key.galetocraft.ajuda", InputConstants.Type.KEYSYM, InputConstants.KEY_Z, GaletocraftClient.TECLA_EQUIPE.getCategory()));
	/** Quantos tiques é "segurar"; de quanto em quanto a mira parada é conferida; e quanto a pessoa olha antes de a dica aparecer. */
	private static final int SEGURAR = 10, CONFERE = 10, OLHOU = 4;

	/** Um serviço na mira e quem iria fazê-lo. */
	public record Servico(BlockPos alvo, Direction face, Ordens.Escolha escolha) {
		public Talento talento() {
			return escolha.ordem().talento();
		}
	}

	/** O que decide o serviço: se nada disto mudou, ele é o mesmo. */
	private record Mira(List<BlockHitResult> alvos, int naMao, @Nullable Guardado fora, List<Guardado> time) {
		boolean igual(@Nullable Mira m) {
			if (m == null || naMao != m.naMao || fora != m.fora || !time.equals(m.time) || alvos.size() != m.alvos.size())
				return false;
			for (int i = 0; i < alvos.size(); i++)
				if (!alvos.get(i).getBlockPos().equals(m.alvos.get(i).getBlockPos()) || alvos.get(i).getDirection() != m.alvos.get(i).getDirection())
					return false;
			return true;
		}
	}

	private static Andamento agora = Andamento.NINGUEM;
	private static @Nullable Mira mira;
	private static @Nullable Servico naMira;
	private static int segurando, tiques, olhando;

	private Ajuda() {}

	public static void registrar() {
		GaloEntity.maoLivre = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().player.getMainHandItem().isEmpty();
		ClientPlayNetworking.registerGlobalReceiver(Andamento.TIPO, (a, ctx) -> agora = a);
		ClientTickEvents.END_CLIENT_TICK.register(Ajuda::tique);
		QuedaDaArvore.registrar();
		AoSair.registrar(() -> {
			agora = Andamento.NINGUEM;
			mira = null;
			naMira = null;
		});
		MenuScreens.register(Alforje.MENU, TelaAlforje::new);
		AjudaNaTela.registrar();
		LuzDoGaleto.registrar();
	}

	private static void tique(Minecraft mc) {
		final LocalPlayer eu = mc.player;
		boolean toque = false;
		while (TECLA.consumeClick())
			toque = true;
		if (eu == null || mc.level == null || mc.screen != null) {
			segurando = 0;
			mira = null;
			naMira = null;
			return;
		}
		final Talento antes = naMira == null ? null : naMira.talento();
		final Mira m = olhar(eu);
		if (!m.igual(mira) || ++tiques % CONFERE == 0)
			naMira = servico(eu, m);
		mira = m;
		olhando = naMira != null && naMira.talento() == antes ? olhando + 1 : 0;
		ContornoDaObra.tique(eu, naMira);
		if (TECLA.isDown()) {
			if (++segurando == SEGURAR)
				ClientPlayNetworking.send(new Companheiro.Pedido(Optional.empty(), Direction.UP, true));
			return;
		}
		if (toque && segurando == 0 || segurando > 0 && segurando < SEGURAR) {
			naMira = servico(eu, m);
			ClientPlayNetworking.send(new Companheiro.Pedido(Optional.ofNullable(naMira).map(Servico::alvo), naMira == null ? Direction.UP : naMira.face(), false));
		}
		segurando = 0;
	}

	/** O galeto que está fora com quem joga aqui (null = nenhum). */
	public static @Nullable Guardado fora(Player eu) {
		return agora.galeto().map(EquipeTreinador.de(eu)::achar).orElse(null);
	}

	/** O que ele está fazendo. */
	public static Andamento agora() {
		return agora;
	}

	/** O serviço que está na mira agora, mesmo com uma tela aberta, e quem do Bando iria fazê-lo (null = nenhum, ou ninguém sabe). */
	public static @Nullable Servico daqui(LocalPlayer eu) {
		final Servico s = servico(eu, olhar(eu));
		return s == null || s.escolha.quem() == null ? null : s;
	}

	/** Manda fazer este serviço. */
	public static void pedir(Servico s) {
		ClientPlayNetworking.send(new Companheiro.Pedido(Optional.of(s.alvo), s.face, false));
	}

	/** O serviço na mira, se é hora de mostrar a dica: alguém do Bando dá conta, e ele já não está fazendo isto. */
	public static @Nullable Servico dica(LocalPlayer eu) {
		final Servico s = naMira;
		if (s == null || s.escolha.quem() == null || olhando < OLHOU || !Opcoes.dicaDaMira() || !Preferencias.de(eu, Companheiro.AJUDA) || Bandinha.naRinha() || eu.isSpectator()
				|| agora.talento().orElse(null) == s.talento())
			return null;
		return agora.galeto().isPresent() || Dupla.pedidos(eu, s.talento()) < Medidas.DICA_ATE ? s : null;
	}

	/** O que está na mira, do que está na frente para o que está atrás: uma pessoa ferida, a água ou a lava, o bloco. */
	private static Mira olhar(LocalPlayer eu) {
		final List<BlockHitResult> l = new ArrayList<>();
		final Vec3 olhos = eu.getEyePosition(), ate = eu.getLookAngle().scale(Medidas.ALCANCE);
		final HitResult bloco = eu.pick(Medidas.ALCANCE, 1, false);
		final EntityHitResult gente = ProjectileUtil.getEntityHitResult(eu, olhos, olhos.add(ate), eu.getBoundingBox().expandTowards(ate).inflate(1),
				e -> e instanceof Player p && !p.isSpectator() && p.getHealth() < p.getMaxHealth(), bloco.getLocation().distanceToSqr(olhos));
		if (gente != null)
			l.add(new BlockHitResult(gente.getLocation(), Direction.UP, gente.getEntity().blockPosition(), false));
		if (!eu.isEyeInFluid(FluidTags.WATER) && eu.pick(Medidas.ALCANCE, 1, true) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK
				&& !eu.level().getFluidState(h.getBlockPos()).isEmpty())
			l.add(h);
		if (bloco instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK && l.stream().noneMatch(o -> o.getBlockPos().equals(h.getBlockPos())))
			l.add(h);
		return new Mira(l, ItemStack.hashItemAndComponents(eu.getMainHandItem()), fora(eu), Escolhendo.time(eu));
	}

	/** O primeiro que alguém do Bando sabe fazer; se ninguém sabe nenhum, o primeiro que é serviço para alguém. */
	private static @Nullable Servico servico(LocalPlayer eu, Mira m) {
		Servico semNinguem = null;
		for (BlockHitResult h : m.alvos) {
			final Ordens.Escolha e = Ordens.escolher(eu, h.getBlockPos(), h.getDirection(), eu.getMainHandItem(), m.fora, m.time);
			if (e == null)
				continue;
			final Servico s = new Servico(h.getBlockPos(), h.getDirection(), e);
			if (e.quem() != null)
				return s;
			if (semNinguem == null)
				semNinguem = s;
		}
		return semNinguem;
	}
}
