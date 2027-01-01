package br.galetocraft.teste.cena;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import br.galetocraft.chefe.Chefoes;
import br.galetocraft.chefe.ChefoesRegras;
import br.galetocraft.client.NivelNaMira;
import br.galetocraft.client.golpe.EfeitosDosGolpes;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;

/**
 * Um chefão de cada grau: nasce quando alguém chega perto, é enorme, leva a coroa, entra no mapa, luta sozinho contra o Bando e, vencido,
 * faz saltar o tesouro do chão. Dias depois, chega outro no lugar.
 */
public final class ChefoesCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.fazerNoServidor(Chefoes::testeEsquecer);
		Relogio.comandos(palco, "gamerule spawn_mobs true", "gamerule galetocraft:visitas_por_jogador 1", "time set 3000", "fill -24 -60 -24 24 -50 24 minecraft:air", "clear @p");
		palco.limpar();
		// cada um num quadrado do mundo
		umGrau(0, 192, 192);
		umGrau(1, 1200, 192);
		umGrau(2, 3300, 192);
		voltaOutro();
		palco.fazerNoServidor(Chefoes::testeEsquecer);
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.limpar();
	}

	private String chave;

	private void umGrau(int esperado, int x, int z) {
		palco.comando("tp @p " + (x + 0.5) + " -60 " + (z - 13.5) + " 0 0");
		palco.carregar(x - 48, z - 48, x + 48, z + 48);
		// no mundo plano não há terreno sorteado: o lugar é este, e quem mora sai do sorteio de verdade; anda-se de quadrado em quadrado até sair o grau que se quer ver
		chave = palco.noServidor(p -> Chefoes.testeMorar((ServerLevel) p.level(), new BlockPos(x, -60, z)));
		String quem = palco.noServidor(p -> Chefoes.testeQuem((ServerLevel) p.level(), chave));
		int pulos = 0;
		while ((quem == null || ChefoesRegras.de(quem).grau() != esperado) && pulos < 60) {
			palco.fazerNoServidor(p -> Chefoes.testeCair((ServerLevel) p.level(), chave));
			quem = palco.noServidor(p -> Chefoes.testeQuem((ServerLevel) p.level(), chave));
			pulos++;
		}
		final ChefoesRegras.Chefao c = ChefoesRegras.de(quem);
		final ChefoesRegras.Grau grau = ChefoesRegras.N.graus().get(esperado);
		palco.log(grau.id() + ": " + quem + ", depois de " + pulos + " sorteios");
		palco.conferirIgual(esperado, c.grau(), "a tantos blocos do começo mora um de " + grau.id());
		palco.conferir(palco.esperarAte(80, () -> palco.noServidor(p -> Chefoes.testeCorpo(chave) != null)), "ele aparece quando alguém chega perto");
		palco.esperar(50);
		final double alto = palco.noServidor(p -> (double) Chefoes.testeCorpo(chave).getBbHeight()), normal = palco.noServidor(p -> (double) Chefoes.testeCorpo(chave).getType().getHeight());
		palco.conferir(alto >= normal * (grau.tamanho() - 0.3), String.format(Locale.ROOT, "é enorme: %.1f blocos, e os outros dele têm %.1f", alto, normal));
		palco.conferir(palco.noServidor(p -> br.galetocraft.jogador.Recados.novos(p)) > 0, "a pessoa recebe o recado de que ele mora ali");
		palco.conferirIgual(esperado + 1, palco.noCliente(mc -> aura(mc)), "com a coroa do grau dele");
		olhar(9 + 3 * esperado);
		palco.foto("1_" + grau.id());
		palco.esperar(14);
		olhar(6 + 2 * esperado);
		palco.foto("2_" + grau.id() + "_perto");
		final String nome = palco.noCliente(mc -> NivelNaMira.alvo() == null ? "" : NivelNaMira.rotulo(NivelNaMira.alvo()).getString());
		palco.conferir(nome.startsWith("Chefão ") && nome.endsWith(String.valueOf(grau.nivel())), "a mira diz quem é e o nível: " + nome);
		lutar(grau, c);
	}

	private static int aura(net.minecraft.client.Minecraft mc) {
		for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering())
			if (e instanceof GaloEntity g && g.chefe().startsWith(Chefoes.TIPO))
				return EfeitosDosGolpes.testeAura(g).getOrDefault("chefao", 0);
		return -1;
	}

	/** Vai para a frente dele. A luta de antes pode ter rendido um nome, e a tábua que o oferece sai da frente. */
	private void olhar(double longe) {
		palco.fazerNoCliente(mc -> {
			br.galetocraft.client.tela.TelaNome.ouvir(null);
			if (mc.screen instanceof br.galetocraft.client.tela.TelaNome)
				mc.setScreen(null);
		});
		palco.fazerNoServidor(p -> {
			final GaloEntity g = Chefoes.testeCorpo(chave);
			p.teleportTo(g.getX(), g.getY(), g.getZ() - longe);
			p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, g.getBoundingBox().getCenter());
			p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
		});
		palco.esperar(3);
	}

	private void lutar(ChefoesRegras.Grau grau, ChefoesRegras.Chefao c) {
		palco.bando("cocorion:" + grau.nivel(), "axococo:" + grau.nivel(), "taturico:" + grau.nivel());
		palco.esperar(5);
		final java.util.UUID id = palco.noServidor(p -> Chefoes.testeCorpo(chave).getUUID());
		palco.conferir(RinhaNoPalco.lancar(palco, id), "joga-se o galeto contra ele, e a Rinha começa sem tela nenhuma no meio");
		palco.conferir(palco.noServidor(p -> Chefoes.testeCorpo(chave) == null), "quem luta é ele: não fica outro em pé ali");
		RinhaNoPalco.vez(palco);
		palco.foto("3_" + grau.id() + "_rinha");
		palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaRinha t && t.estado().getAsJsonObject("adv").has("chefe")), "a barra dele é de chefe");
		// na metade do Vigor ele se zanga
		palco.fazerNoServidor(p -> AcessoRinha.vigorDele(p, (int) Math.round(AcessoRinha.vigorInteiroDele(p) * 0.51)));
		RinhaNoPalco.agir(palco);
		final boolean continua = RinhaNoPalco.vez(palco);
		if (continua)
			palco.foto("4_" + grau.id() + "_zangado");
		palco.fazerNoServidor(p -> AcessoRinha.vigorDele(p, 1));
		RinhaNoPalco.ateOFim(palco, 12);
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> !GerenciadorRinhas.emRinha(p))), "a Rinha acaba");
		palco.esperar(10);
		palco.foto("5_" + grau.id() + "_tesouro");
		final Map<String, Integer> chao = palco.noServidor(ChefoesCena::ganhou);
		palco.log(grau.id() + " deixou " + chao);
		palco.conferir(chao.getOrDefault("galetocraft:graos", 0) >= 30 && chao.getOrDefault("galetocraft:pena_primeira", 0) >= 3, "o tesouro salta do chão: " + chao);
		palco.conferir(chao.size() >= grau.itens().stream().map(i -> i.split(" ")[1]).distinct().count() + 1, "com o raro da espécie junto");
		palco.conferir(palco.noServidor(p -> Chefoes.testeQuem((ServerLevel) p.level(), chave)) == null, "ele não volta no mesmo dia");
		palco.esperar(40);
		palco.comando("kill @e[type=item]");
		palco.comando("clear @p");
	}

	/** O que está no chão ou já foi para o bolso. */
	private static Map<String, Integer> ganhou(ServerPlayer p) {
		final Map<String, Integer> m = new java.util.TreeMap<>();
		final List<net.minecraft.world.item.ItemStack> l = new java.util.ArrayList<>();
		p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40)).forEach(e -> l.add(e.getItem()));
		for (int i = 0; i < p.getInventory().getContainerSize(); i++)
			l.add(p.getInventory().getItem(i));
		for (net.minecraft.world.item.ItemStack s : l)
			if (!s.isEmpty() && !s.is(Items.AIR))
				m.merge(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString(), s.getCount(), Integer::sum);
		return m;
	}

	private void voltaOutro() {
		palco.fazerNoServidor(p -> Chefoes.testePassarDias((ServerLevel) p.level()));
		final String novo = palco.noServidor(p -> Chefoes.testeQuem((ServerLevel) p.level(), chave));
		palco.log("dias depois: " + novo);
		palco.conferir(novo != null, "dias depois, chega outro no lugar");
		// enquanto a cena do fim corre, o que lutou ainda está na arena: o de agora espera ela acabar
		palco.conferir(palco.esperarAte(400, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p))), "a cena do fim acaba");
		palco.conferir(palco.esperarAte(80, () -> palco.noServidor(p -> Chefoes.testeCorpo(chave) != null)), "e ele aparece");
		palco.fazerNoServidor(p -> p.teleportTo(p.getX() + 260, p.getY(), p.getZ()));
		palco.conferir(palco.esperarAte(120, () -> palco.noServidor(p -> Chefoes.testeCorpo(chave) == null)), "quem vai embora o deixa para trás, sem corpo esquecido no mundo");
	}
}
