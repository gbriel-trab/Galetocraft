package br.galetocraft.teste.cena;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.galetocraft.mestre.CadeiraBlock;
import br.galetocraft.mestre.Cadeiras;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.NoiteDosMestres;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** O mesmo Mestre no acampamento, na cadeira e na Noite dos Mestres: ele só pode estar num lugar de cada vez. */
@SuppressWarnings("UnstableApiUsage")
public final class UmSoCena implements CenaNoJogo {
	private static final BlockPos CADEIRA = new BlockPos(0, -60, -6);
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		NoiteCena.comAsNove(palco);
		palco.bando(NoiteCena.BANDO);
		palco.fazerNoServidor(Cadeiras::testeOutraNoite);
		try {
			conversandoNaoSai();
			doBancoParaACadeira();
			daCadeiraParaARoda();
			daRodaParaACadeira();
			deManha();
		} finally {
			palco.comando("setblock 0 -60 -6 air");
			palco.fazerNoServidor(Cadeiras::testeOutraNoite);
			palco.limpar();
		}
	}

	private static MestreEntity acampado(ServerPlayer p) {
		return NoiteCena.mestres(p).stream().filter(m -> m.campo() != null).findFirst().orElse(null);
	}

	private static MestreEntity naCadeira(ServerPlayer p) {
		return NoiteCena.mestres(p).stream().filter(m -> CADEIRA.equals(m.cadeira())).findFirst().orElse(null);
	}

	/** Quem o jogador vê agora mais de uma vez ("" = ninguém está em dobro). */
	private String emDobro() {
		return palco.noCliente(mc -> {
			final Map<String, Integer> quantos = new HashMap<>();
			mc.level.getEntitiesOfClass(MestreEntity.class, mc.player.getBoundingBox().inflate(150)).stream().filter(m -> !m.isInvisible())
					.forEach(m -> quantos.merge(m.slug(), 1, Integer::sum));
			quantos.values().removeIf(n -> n < 2);
			return quantos.isEmpty() ? "" : quantos.toString();
		});
	}

	private void conversandoNaoSai() {
		PlumasCena.trazer(palco, "braseiro");
		palco.conferir(palco.esperarAte(140, () -> palco.noServidor(p -> !acampado(p).tocando() && acampado(p).sentado())), "o Mestre acampa");
		palco.fazerNoServidor(p -> {
			final CadeiraBlock b = CadeiraBlock.cadeiras().get("braseiro");
			p.level().setBlockAndUpdate(CADEIRA, b.defaultBlockState().setValue(CadeiraBlock.FACING, Direction.SOUTH));
			b.setPlacedBy(p.level(), CADEIRA, p.level().getBlockState(CADEIRA), p, ItemStack.EMPTY);
			acampado(p).interact(p, InteractionHand.MAIN_HAND);
		});
		palco.conferir(palco.esperarAte(40, () -> "TelaMestre".equals(palco.tela())), "a conversa abre no acampamento");
		palco.comando("time set 12050");
		palco.esperar(60);
		palco.conferir(palco.noServidor(p -> naCadeira(p) == null && !acampado(p).fora()), "no meio da conversa ele não vai para a cadeira");
		palco.fazerNoCliente(mc -> mc.screen.onClose());
	}

	private void doBancoParaACadeira() {
		palco.conferir(palco.esperarAte(80, () -> palco.noServidor(p -> naCadeira(p) != null)), "acabou a conversa: ele vai para a cadeira");
		palco.conferir(palco.esperarAte(25, () -> palco.noServidor(p -> acampado(p).fora())), "e o banco do acampamento fica vazio");
		palco.esperar(3);
		palco.conferirIgual("", emDobro(), "o jogador vê um Braseiro só");
		palco.conferir(palco.noServidor(p -> acampado(p).fogoAceso() && !acampado(p).isPickable()), "a fogueira continua acesa, e não há em quem clicar");
		palco.conferir(palco.esperarAte(260, () -> palco.noServidor(p -> naCadeira(p) != null && naCadeira(p).sentado())), "ele senta");
		palco.comando("tp @p 9.5 -59 -4.5 60 8");
		palco.esperar(8);
		palco.foto("acampamento_vazio");
	}

	private void daCadeiraParaARoda() {
		palco.comando("tp @p 0.5 -60 20.5 0 4");
		palco.comando("time set 13600");
		palco.esperar(5);
		palco.conferir(palco.noServidor(NoiteDosMestres::chamar), "o jogador chama os sete");
		palco.conferir(palco.esperarAte(60, () -> "CHEGANDO".equals(NoiteCena.fase(palco))), "eles estão a caminho");
		palco.conferir(palco.esperarAte(30, () -> palco.noServidor(p -> {
			final MestreEntity m = naCadeira(p);
			return m != null && m.indoEmbora() && m.fala() != null && m.fala().getContents() instanceof TranslatableContents t && t.getKey().contains("fala.roda");
		})), "quem estava na cadeira se despede e vai para a roda");
		String dobro = "";
		for (int i = 0; i < 60 && !"RODA".equals(NoiteCena.fase(palco)); i++) {
			palco.esperar(5);
			dobro += emDobro();
		}
		palco.conferirIgual("RODA", NoiteCena.fase(palco), "todos sentam");
		palco.conferirIgual("", dobro, "em nenhum momento há dois do mesmo Mestre");
		palco.conferirIgual(8, palco.noServidor(p -> NoiteCena.mestres(p).size()), "os sete, e o dono da fogueira escondido");
		palco.conferir(palco.noServidor(p -> acampado(p).fora() && naCadeira(p) == null), "a cadeira ficou vazia");
		palco.comando("tp @p 0.5 -58 17.5 0 10");
		palco.esperar(6);
		palco.foto("roda");
	}

	private void daRodaParaACadeira() {
		palco.fazerNoServidor(NoiteDosMestres::testeDesfazer);
		palco.comando("tp @p 0.5 -60 1.5 180 4");
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> naCadeira(p) != null)), "a roda acabou e ainda é noite: ele volta para a cadeira");
		palco.conferir(palco.noServidor(p -> !naCadeira(p).sentado()), "andando, sem aparecer do nada já sentado");
		palco.esperar(25);
		palco.conferirIgual("", emDobro(), "e continua um só");
	}

	private void deManha() {
		palco.esperarAte(260, () -> palco.noServidor(p -> naCadeira(p) != null && naCadeira(p).sentado()));
		palco.comando("time set 23400");
		palco.conferir(palco.esperarAte(320, () -> palco.noServidor(p -> naCadeira(p) == null)), "de manhã ele deixa a cadeira");
		palco.conferir(palco.esperarAte(30, () -> palco.noServidor(p -> !acampado(p).fora() && acampado(p).isPickable())), "e está de volta ao acampamento");
		palco.esperar(3);
		palco.conferirIgual(List.of("braseiro"), palco.noCliente(mc -> mc.level.getEntitiesOfClass(MestreEntity.class, mc.player.getBoundingBox().inflate(150)).stream()
				.filter(m -> !m.isInvisible()).map(MestreEntity::slug).toList()), "à vista de todos");
	}
}
