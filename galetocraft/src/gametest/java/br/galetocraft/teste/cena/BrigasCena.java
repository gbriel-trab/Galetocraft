package br.galetocraft.teste.cena;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.client.golpe.EfeitosDosGolpes;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.mato.vida.BrigaGoal;
import br.galetocraft.spawn.Visitas;
import br.galetocraft.texto.Textos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;

/**
 * Briga por território: um canta, o vizinho responde, os dois trocam golpes de verdade; quem perde foge e larga penas, quem ganha recebe um
 * apelido, vira o dono do pedaço e fica cansado. E o mato inteiro faz isso sozinho, uma briga por vez.
 */
public final class BrigasCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		Relogio.comandos(palco, "gamerule spawn_mobs false", "fill -24 -60 -24 24 -50 24 minecraft:air", "time set 3000", "clear @p");
		if ("conversa".equals(System.getenv("GALETO_PARTE"))) {
			conversa();
			return;
		}
		uma("cocorak:18", "esporacus:18", true);
		uma("taturico:15", "axococo:15", false);
		oVencedorCansado();
		sozinhos();
		conversa();
		palco.limpar();
	}

	/** Um canta, e o vizinho responde de onde está. */
	private void conversa() {
		palco.limpar();
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.comando("gamemode creative @p");
		final UUID a = RinhaNoPalco.indomado(palco, "garnaparte:9", -9.5, 14.5), b = RinhaNoPalco.indomado(palco, "castoroco:9", 12.5, 16.5);
		palco.esperar(20);
		palco.fazerNoServidor(p -> br.galetocraft.mato.vida.Conversa.testeSemSilencio());
		palco.log(palco.noServidor(p -> br.galetocraft.mato.vida.Conversa.testePorque(achar(p, a)) + " | " + br.galetocraft.mato.vida.Conversa.testePorque(achar(p, b))));
		// dois vizinhos soltos também conversam e brigam sozinhos: aqui a briga espera, e a conversa é a que a prova puxa
		palco.fazerNoServidor(p -> List.of(a, b).forEach(id -> BrigaGoal.testeSossegar(achar(p, id))));
		final boolean cantou = palco.esperarAte(200, () -> palco.noServidor(p -> {
			br.galetocraft.mato.vida.Conversa.testeSemSilencio();
			return achar(p, b).gesto().isEmpty() && br.galetocraft.mato.vida.Conversa.puxar(achar(p, a));
		}));
		if (!cantou)
			palco.log("por que não: " + palco.noServidor(p -> br.galetocraft.mato.vida.Conversa.testePorque(achar(p, a)) + " | " + BrigaGoal.testeComoVai(achar(p, a))));
		palco.conferir(cantou, "um deles canta");
		palco.conferir(palco.noServidor(p -> !achar(p, a).gesto().isEmpty() && achar(p, b).gesto().isEmpty()), "e o outro escuta");
		palco.conferir(palco.esperarAte(70, () -> palco.noServidor(p -> achar(p, b).gesto().startsWith("canta") || achar(p, b).gesto().startsWith("canto"))), "depois responde");
		palco.conferir(!palco.noServidor(p -> br.galetocraft.mato.vida.Conversa.puxar(achar(p, a))), "e o lugar fica quieto por um tempo");
	}

	private GaloEntity achar(ServerPlayer p, UUID id) {
		return RinhaNoPalco.achar(p, id);
	}

	private UUID famoso;

	private void uma(String um, String dois, boolean fotos) {
		palco.limpar();
		palco.fazerNoServidor(p -> BrigaGoal.testeSemPaz((ServerLevel) p.level()));
		final UUID a = RinhaNoPalco.indomado(palco, um, -7.5, 8.5), b = RinhaNoPalco.indomado(palco, dois, 7.5, 9.5);
		palco.comando("tp @p 0.5 -58.5 -0.5 0 10");
		palco.comando("gamemode spectator @p");
		palco.esperar(30);
		// podem já ter começado sozinhos
		palco.conferir(palco.noServidor(p -> BrigaGoal.comecar(achar(p, a), achar(p, b), false) || !BrigaGoal.testeComoVai(achar(p, a)).isEmpty()), um + " e " + dois + " se estranham");
		String antes = "";
		int foto = 0, efeitos = 0, golpes = 0;
		boolean brigando = false;
		for (int i = 0; i < 260; i++) {
			palco.esperar(4);
			final String agora = palco.noServidor(p -> BrigaGoal.testeComoVai(achar(p, a)));
			efeitos = Math.max(efeitos, palco.noCliente(mc -> EfeitosDosGolpes.testeCenas()));
			brigando |= palco.noServidor(p -> achar(p, a).brigando() && achar(p, b).brigando());
			if (!agora.equals(antes)) {
				palco.log(um + " x " + dois + " aos " + i * 4 + ": " + agora + palco.noServidor(p -> String.format(Locale.ROOT, " a %.1f", achar(p, a).distanceTo(achar(p, b)))));
				if (agora.startsWith("LUTA"))
					golpes = Integer.parseInt(agora.split(" ")[1]);
				if (fotos && foto < 14)
					palco.foto("1_briga_" + foto++);
				antes = agora;
			}
			if (agora.isEmpty())
				break;
		}
		palco.conferir(antes.isEmpty() && golpes >= 3 && golpes <= 9, "a briga acaba sozinha, com " + golpes + " golpes");
		palco.conferir(brigando, "e quem olha sabe que eles brigam");
		palco.conferir(efeitos >= 1, "com os efeitos dos golpes da Rinha: " + efeitos);
		final boolean aGanhou = palco.noServidor(p -> !achar(p, a).apelidoDoMato().isEmpty());
		famoso = aGanhou ? a : b;
		final UUID outro = aGanhou ? b : a;
		final String nome = palco.noServidor(p -> achar(p, famoso).apelidoDoMato());
		palco.log("ganhou " + nome);
		palco.conferir(palco.noServidor(p -> Apelidos.daEspecie(Textos.Lingua.de(p), achar(p, famoso).especie()).contains(Apelidos.proprio(nome))), "quem ganha recebe um apelido da espécie dele: " + nome);
		palco.conferir(palco.noServidor(p -> achar(p, outro).apelidoDoMato().isEmpty() && achar(p, outro).isAssustado()), "quem perde fica sem nome e corre");
		palco.conferir(palco.noServidor(p -> achar(p, outro).isAlive() && achar(p, outro).getHealth() == achar(p, outro).getMaxHealth()), "e ninguém se machuca de verdade");
		palco.conferir(palco.noServidor(p -> !p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(30), e -> e.getItem().is(net.minecraft.world.item.Items.FEATHER)).isEmpty()), "ficam penas no chão");
		palco.esperar(6);
		if (fotos)
			palco.foto("1_acabou");
		palco.esperar(150);
		palco.conferir(palco.noServidor(p -> achar(p, outro).distanceTo(achar(p, famoso))) > 10, "o que perdeu foi procurar outro lugar");
		palco.comando("gamemode survival @p");
	}

	/** Quem acabou de vencer está cansado: entra na Rinha com menos Vigor, e quem o pega fica com o nome. */
	private void oVencedorCansado() {
		final int vigor = palco.noServidor(p -> achar(p, famoso).folego());
		palco.conferir(vigor >= 50 && vigor <= 100, "o vencedor descansa, com " + vigor + "% do Vigor");
		palco.fazerNoServidor(p -> achar(p, famoso).cansar(50, 1200));
		palco.bando("cocorion:30");
		final double[] onde = palco.noServidor(p -> new double[] { achar(p, famoso).getX(), achar(p, famoso).getZ() });
		palco.comando(String.format(Locale.ROOT, "tp @p %.2f -60 %.2f facing entity %s", onde[0], onde[1] - 5, famoso));
		palco.esperar(12);
		palco.foto("2_na_mira");
		palco.conferir(palco.noCliente(mc -> br.galetocraft.client.NivelNaMira.alvo() != null && br.galetocraft.client.NivelNaMira.rotulo(br.galetocraft.client.NivelNaMira.alvo()).getString()
				.startsWith(Apelidos.proprio(br.galetocraft.client.NivelNaMira.alvo().apelidoDoMato()))), "a mira diz o nome dele");
		palco.conferir(RinhaNoPalco.lancar(palco, famoso), "dá para desafiar o famoso");
		palco.esperar(20);
		final String vigores = palco.noCliente(mc -> {
			if (!(mc.screen instanceof TelaRinha t))
				return "sem tela";
			final com.google.gson.JsonObject adv = t.estado().getAsJsonObject("adv");
			return adv == null ? t.estado().keySet().toString() : Math.round(100 * adv.get("hp").getAsDouble() / adv.get("hpMax").getAsDouble()) + "%";
		});
		palco.log("Vigor dele ao começar: " + vigores);
		palco.conferir(vigores.startsWith("50") || vigores.startsWith("51"), "ele entra na Rinha com metade do Vigor: " + vigores);
		palco.foto("2_rinha");
		palco.fazerNoCliente(mc -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new br.galetocraft.rinha.RedeRinha.Acao("fugir", 0, 0, 2, -1)));
		palco.esperarAte(300, () -> palco.noServidor(p -> !br.galetocraft.rinha.GerenciadorRinhas.emRinha(p)));
		palco.esperar(30);
	}

	/** A que distância estão as duas brigas mais próximas uma da outra (enorme: há uma só, ou nenhuma). */
	private static double entreBrigas(ServerPlayer p) {
		final java.util.Map<Object, java.util.List<net.minecraft.world.phys.Vec3>> quais = new java.util.IdentityHashMap<>();
		Visitas.doJogador(p).stream().filter(g -> g.brigando() && g.brincadeira != null).forEach(g -> quais.computeIfAbsent(g.brincadeira, b -> new java.util.ArrayList<>()).add(g.position()));
		final List<net.minecraft.world.phys.Vec3> meios = quais.values().stream().map(l -> l.getFirst().lerp(l.getLast(), 0.5)).toList();
		double perto = 1e6;
		for (int i = 0; i < meios.size(); i++)
			for (int j = i + 1; j < meios.size(); j++)
				perto = Math.min(perto, meios.get(i).distanceTo(meios.get(j)));
		return perto;
	}

	/** O mato cheio: em alguns minutos uma briga acontece sozinha, e nunca duas ao mesmo tempo no mesmo lugar. */
	private void sozinhos() {
		palco.limpar();
		Relogio.bioma(palco, "savanna", 80);
		Relogio.comandos(palco, "tp @p 0.5 -60 0.5 0 8", "gamerule galetocraft:visitas_por_jogador 10", "gamerule spawn_mobs true");
		palco.fazerNoServidor(p -> BrigaGoal.testeSemPaz((ServerLevel) p.level()));
		int maisDeUma = 0, primeira = -1;
		boolean noMapa = false;
		double maisPerto = Double.MAX_VALUE;
		for (int i = 0; i < 200 && (primeira < 0 || i < primeira + 14); i++) {
			palco.esperar(20);
			final int brigam = palco.noServidor(p -> (int) Visitas.doJogador(p).stream().filter(GaloEntity::brigando).count());
			maisDeUma = Math.max(maisDeUma, brigam);
			maisPerto = Math.min(maisPerto, palco.noServidor(BrigasCena::entreBrigas));
			if (brigam > 0 && primeira < 0) {
				primeira = i;
				palco.foto("3_no_mapa");
			}
			noMapa |= brigam > 0;
		}
		palco.log("a primeira briga veio aos " + primeira + " s; no máximo " + maisDeUma + " brigando" + (maisPerto < 1000 ? String.format(Locale.ROOT, ", uma briga a %.0f blocos da outra", maisPerto) : ""));
		palco.conferir(noMapa, "o mato briga sozinho, em pouco tempo: " + primeira + " s");
		// a regra é uma por lugar: 72 blocos entre os meios, e cada um anda uns passos até o outro
		palco.conferir(maisDeUma <= 2 || maisPerto >= 56, "uma briga por vez em cada lugar: " + maisDeUma);
		final List<String> nomes = palco.noServidor(p -> Visitas.doJogador(p).stream().filter(g -> g.papel() == Papel.MATO && !g.apelidoDoMato().isEmpty()).map(GaloEntity::apelidoDoMato).toList());
		palco.log("famosos em volta: " + nomes);
		Relogio.comandos(palco, "gamerule spawn_mobs false");
	}
}
