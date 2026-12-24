package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.tela.TelaEspecie;
import br.galetocraft.client.tela.TelaGaleto;
import br.galetocraft.client.tela.TelaRedutos;
import br.galetocraft.client.tela.TelaSoltar;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.lacos.LugaresDoMato;
import br.galetocraft.lacos.LugaresDoMato.Reduto;
import br.galetocraft.lacos.LugaresDoMato.Solto;
import br.galetocraft.lacos.Mato;
import br.galetocraft.lacos.Redutos;
import br.galetocraft.meta.Caderneta.Meta;
import br.galetocraft.mundo.Dia;
import br.galetocraft.registro.ModItens;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.spawn.Visitas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;

/** De volta ao mato: a tela, a despedida inteira, os três que fazem um reduto, um por dia, o sexto e o que não vale. */
public final class MatoCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		Relogio.comandos(palco, "gamerule spawn_mobs true", "gamerule galetocraft:visitas_por_jogador 0");
		cenario();
		todosTemCasa();
		longeDeCasa();
		quemNaoSai();
		despedida();
		redutoNasce();
		umPorDia();
		cresce();
		paginaDaEspecie();
		oSexto();
		donoVaiEmbora();
		palco.fazerNoServidor(p -> Redutos.testeGuardar(p, LugaresDoMato.NENHUM));
		Relogio.comandos(palco, "gamerule spawn_mobs false", "gamerule galetocraft:visitas_por_jogador 0", "time set noon");
		palco.carregar(-60, -12, 60, 60);
		Relogio.bioma(palco, "plains", new BlockPos(-60, -64, -12), new BlockPos(60, 32, 60)); // a cena seguinte conta com a planície
		palco.limpar();
	}

	/** Uma ponta de savana ao sul, com mato; o resto continua planície. */
	private void cenario() {
		Relogio.bioma(palco, "savanna", new BlockPos(-60, -64, -12), new BlockPos(60, 32, 60));
		for (int[] a : new int[][] { { -9, 17 }, { 7, 20 }, { 15, 14 }, { -17, 25 } })
			palco.comando("place feature minecraft:acacia " + a[0] + " -60 " + a[1]);
		palco.fazerNoServidor(p -> {
			for (int x = -20; x <= 20; x++)
				for (int z = 7; z <= 26; z++) {
					final BlockPos pos = new BlockPos(x, -60, z);
					if (((x * 31 + z * 17) & 7) < 3 && p.level().getBlockState(pos).isAir())
						p.level().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.SHORT_GRASS.defaultBlockState());
				}
		});
		palco.esperar(20);
	}

	private void todosTemCasa() {
		palco.fazerNoServidor(p -> {
			final var biomas = p.level().registryAccess().lookupOrThrow(Registries.BIOME).listElements().toList();
			final List<String> sem = new ArrayList<>();
			for (Especie e : DadosGaletocraft.get().especies())
				if (biomas.stream().noneMatch(b -> HabitatGaletos.vive(e.id(), b)))
					sem.add(e.id());
			palco.log("espécies sem bioma: " + sem);
			palco.conferir(sem.stream().allMatch(s -> DadosGaletocraft.get().especie(s).raridade().startsWith("Lend")), "toda espécie que se pode soltar tem onde viver");
		});
	}

	private int noBando() {
		return palco.noServidor(p -> EquipeTreinador.de(p).total());
	}

	private void abrir(UUID id) {
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaleto(null, mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).achar(id))));
		palco.esperar(3);
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaGaleto) mc.screen).testeFita("mato")));
	}

	private double[] botao() {
		return palco.noCliente(mc -> ((TelaSoltar) mc.screen).testeSegurar());
	}

	private void longeDeCasa() {
		final List<UUID> ids = palco.bando("taturico:12", "axococo:9");
		palco.comando("tp @p 0.5 -60 -40.5 0 0");
		palco.esperar(10);
		abrir(ids.get(0));
		palco.conferirIgual("TelaSoltar", palco.tela(), "a fita Soltar abre a tela");
		palco.foto("longe");
		palco.conferir(palco.noServidor(p -> Mato.soltar(p, ids.get(0)) == null) && noBando() == 2, "longe de casa ninguém é solto");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.esperar(10);
	}

	private void quemNaoSai() {
		final List<UUID> ids = palco.bando("taturico:12", "taturico:9", "quetzalcoco:50");
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).favoritar(ids.get(0))));
		palco.esperar(3);
		palco.conferir(palco.noServidor(p -> Mato.soltar(p, ids.get(0)) == null), "favorito não sai");
		palco.conferir(palco.noServidor(p -> Mato.soltar(p, ids.get(2)) == null), "Lenda não sai");
		palco.conferirIgual(Mato.Trava.LENDA, palco.noServidor(p -> Mato.trava(EquipeTreinador.de(p), EquipeTreinador.de(p).achar(ids.get(2)), p.level().getBiome(p.blockPosition()))),
				"e é por ser Lenda, não por estar longe de casa");
		palco.conferir(palco.noServidor(p -> Mato.soltar(p, UUID.randomUUID()) == null), "galeto que não é dele não sai");
		abrir(ids.get(2));
		palco.foto("lenda");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		final UUID so = palco.bando("taturico:12").get(0);
		palco.conferir(palco.noServidor(p -> Mato.soltar(p, so) == null) && noBando() == 1, "o último do Bando não sai");
	}

	private GaloEntity indo(net.minecraft.server.level.ServerPlayer p) {
		return Palco.galetos(p).stream().filter(g -> g.papel() == Papel.DESPEDIDA).findFirst().orElse(null);
	}

	/** Segura o botão e acompanha: canta, anda, para, olha para trás, some. */
	private void despedida() {
		final List<UUID> ids = palco.bando("taturico:12", "taturico:9", "taturico:7", "taturico:5", "axococo:9");
		palco.fazerNoServidor(p -> {
			EquipeTreinador.gravar(p, EquipeTreinador.de(p).mudar(ids.get(0), g -> g.comMemoria(g.memoria().comApelido("#teimoso")).comAgrado(ItemDeRinha.GUIZO)));
			p.getInventory().clearContent();
		});
		palco.esperar(4);
		abrir(ids.get(0));
		palco.foto("soltar");
		Ponteiro.segurar(palco, 20, botao());
		palco.esperar(5);
		palco.conferir(noBando() == 5 && "TelaSoltar".equals(palco.tela()), "soltar o botão antes de encher não solta ninguém");
		palco.contexto.getInput().holdMouse(0);
		palco.esperar(30);
		palco.foto("segurando");
		palco.esperarAte(30, () -> "nenhuma".equals(palco.tela()));
		palco.contexto.getInput().releaseMouse(0);
		palco.conferirIgual("nenhuma", palco.tela(), "solto, a tela fecha para ver a cena");
		palco.esperar(3);
		palco.conferirIgual(4, noBando(), "ele saiu do Bando");
		palco.conferirIgual(1, palco.noServidor(p -> p.getInventory().countItem(ModItens.GUIZO)), "e o Guizo que ele levava ficou com o dono");
		palco.conferir(palco.noServidor(p -> indo(p) != null && indo(p).distanceTo(p) < 7), "aparece na frente do jogador");
		palco.esperar(24);
		palco.foto("canta");
		final List<String> visto = new ArrayList<>();
		double[] antes = null;
		int parado = 0, tick = 0;
		boolean andou = false, olhou = false;
		for (; tick < 700; tick++) {
			final double[] a = palco.noServidor(p -> {
				final GaloEntity g = indo(p);
				if (g == null)
					return null;
				final double rumo = Math.toDegrees(Math.atan2(p.getZ() - g.getZ(), p.getX() - g.getX())) - 90;
				return new double[] { g.getX(), g.getZ(), Math.abs(net.minecraft.util.Mth.wrapDegrees(g.getYHeadRot() - rumo)), g.distanceTo(p) };
			});
			if (a == null)
				break;
			final double passo = antes == null ? 0 : Math.hypot(a[0] - antes[0], a[1] - antes[1]);
			parado = passo < 0.004 ? parado + 1 : 0;
			if (passo > 0.008 && !andou) {
				andou = true;
				visto.add("anda em " + tick);
				palco.esperar(12);
				tick += 12;
				palco.foto("anda");
			}
			if (andou && !olhou && parado > 18 && a[2] < 45) {
				olhou = true;
				visto.add("olha para trás em " + tick + " a " + Math.round(a[3]) + " blocos");
				palco.foto("olha");
			}
			antes = a;
			palco.esperar(1);
		}
		visto.add("some em " + tick);
		palco.log("despedida: " + visto);
		palco.conferir(andou && olhou, "ele anda, para e olha para trás");
		palco.conferir(tick < 650 && palco.noServidor(p -> indo(p) == null), "e some no mato");
		palco.conferir(Ponteiro.feita(palco, Meta.MATO), "meta da caderneta");
		palco.conferir(palco.noServidor(p -> Redutos.de(p).redutos().isEmpty() && Redutos.de(p).soltos().size() == 1), "um solto ainda não é reduto");
	}

	private void redutoNasce() {
		final List<UUID> ids = palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().filter(g -> g.especie().equals("taturico")).map(EquipeTreinador.Guardado::id).toList());
		palco.conferir(palco.noServidor(p -> Mato.soltar(p, ids.get(0)) != null), "o segundo");
		abrir(ids.get(1));
		palco.foto("falta_um");
		Ponteiro.segurar(palco, 45, botao());
		palco.esperar(10);
		palco.conferir(palco.noServidor(p -> Redutos.de(p).redutos().size() == 1 && Redutos.de(p).redutos().get(0).especie().equals("taturico")), "o terceiro igual faz o reduto");
		palco.conferir(MapaCena.noMapa(palco, "reduto"), "que aparece no mapa");
		palco.esperar(20);
		palco.foto("virou_reduto");
		palco.esperarAte(700, () -> palco.noServidor(p -> indo(p) == null));
		palco.conferir(palco.noServidor(p -> indo(p) == null), "os dois se despediram");
	}

	private List<GaloEntity> moradores(net.minecraft.server.level.ServerPlayer p) {
		return Palco.galetos(p).stream().filter(g -> g.papel() == Papel.REDUTO).toList();
	}

	private int moradores() {
		return palco.noServidor(p -> moradores(p).size());
	}

	private boolean espera(int quantos) {
		return palco.esperarAte(220, () -> moradores() == quantos);
	}

	private void umPorDia() {
		Relogio.semGaletos(palco);
		palco.comando("gamerule galetocraft:visitas_por_jogador 10");
		palco.esperar(210);
		palco.conferirIgual(0, moradores(), "no dia em que nasce, o reduto ainda não traz ninguém");
		Relogio.comandos(palco, "time set 30000", "gamerule galetocraft:visitas_por_jogador 0");
		palco.esperar(210);
		palco.conferirIgual(0, moradores(), "com a regra das visitas em zero, ninguém vem");
		palco.comando("gamerule galetocraft:visitas_por_jogador 10");
		palco.conferir(espera(1), "no dia seguinte aparece um Taturico");
		palco.conferir(palco.noServidor(p -> moradores(p).stream().allMatch(g -> g.getType().toShortString().endsWith("taturico"))), "e é da espécie do reduto");
		palco.esperar(210);
		palco.conferirIgual(1, moradores(), "um só no mesmo dia");
		final UUID ontem = palco.noServidor(p -> moradores(p).getFirst().getUUID());
		palco.comando("time set 54000");
		palco.esperar(300);
		palco.conferirIgual(1, moradores(), "outro dia, outro galeto");
		palco.conferir(palco.noServidor(p -> !moradores(p).getFirst().getUUID().equals(ontem)), "e é outro mesmo");
		palco.conferir(palco.noServidor(p -> ((ServerLevel) p.level()).getEntity(ontem) instanceof GaloEntity g && g.papel() == Papel.MATO && g.getTags().contains(Visitas.MARCA)),
				"o de ontem virou uma visita comum");
		// longe do reduto não vem
		Relogio.semGaletos(palco);
		Relogio.comandos(palco, "time set 78000", "tp @p 0.5 -60 -120.5 0 0");
		palco.esperar(210);
		palco.conferirIgual(0, moradores(), "longe dali ninguém aparece");
		Relogio.comandos(palco, "gamerule galetocraft:visitas_por_jogador 0", "tp @p 0.5 -60 0.5 0 0", "time set noon");
		Relogio.semGaletos(palco);
		palco.esperar(10);
	}

	/** Quem solta mais no reduto faz ele crescer: com seis soltos, vêm dois por dia. */
	private void cresce() {
		final UUID id = palco.bando("taturico:12", "axococo:9").get(0);
		palco.fazerNoServidor(p -> {
			final Reduto r = Redutos.de(p).redutos().get(0);
			Redutos.testeGuardar(p, new LugaresDoMato(List.of(), List.of(new Reduto(r.especie(), r.dimensao(), r.onde(), r.bioma(), Dia.hoje((ServerLevel) p.level()), 1, 5))));
		});
		palco.esperar(4);
		abrir(id);
		palco.foto("quase_cresce");
		Ponteiro.segurar(palco, 45, botao());
		palco.esperar(10);
		palco.conferir(palco.noServidor(p -> Redutos.de(p).redutos().size() == 1 && Redutos.de(p).redutos().get(0).tamanho() == 2), "com o sexto solto, o reduto cresce");
		palco.esperar(20);
		palco.foto("cresceu");
		palco.esperarAte(700, () -> palco.noServidor(p -> indo(p) == null));
		Relogio.semGaletos(palco);
		Relogio.comandos(palco, "gamerule galetocraft:visitas_por_jogador 10", "time set 102000");
		palco.conferir(palco.esperarAte(500, () -> moradores() == 2), "no dia seguinte vêm dois");
		palco.esperar(210);
		palco.conferirIgual(2, moradores(), "e não três");
		Relogio.comandos(palco, "gamerule galetocraft:visitas_por_jogador 0", "time set noon");
		Relogio.semGaletos(palco);
		palco.esperar(10);
	}

	private void especie(String id) {
		palco.fazerNoServidor(p -> {
			final Especie e = DadosGaletocraft.get().especie(id);
			Descobertas.capturar(p, e, Palco.galeto(id + ":10", p.getRandom()).individuo());
		});
		palco.esperar(5);
		palco.fazerNoCliente(mc -> {
			final TelaEspecie t = new TelaEspecie(null, DadosGaletocraft.get().especie(id));
			mc.setScreen(t);
			t.abrirLista(2);
		});
		palco.esperar(3);
	}

	private void paginaDaEspecie() {
		palco.fazerNoServidor(p -> {
			final LugaresDoMato l = Redutos.de(p);
			final List<Reduto> r = new ArrayList<>(l.redutos());
			r.add(new Reduto("taturico", "minecraft:overworld", new BlockPos(840, 70, -320), "minecraft:badlands", 0));
			Redutos.testeGuardar(p, new LugaresDoMato(List.of(solto("taturico", 500), solto("taturico", 505), solto("taturico", -900)), r));
		});
		especie("taturico");
		Ponteiro.mover(palco, Ponteiro.tela(palco)[0] / 2.0 + 60, 70);
		palco.foto("pagina");
		Ponteiro.segurar(palco, 32, palco.noCliente(mc -> ((TelaEspecie) mc.screen).testeReduto(1)));
		palco.esperar(5);
		palco.conferirIgual(1, palco.noServidor(p -> Redutos.de(p).redutos().size()), "segurar em Desfazer tira o reduto");
		palco.foto("pagina_desfeita");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		especie("vagalo");
		palco.foto("pagina_vazia");
		palco.fazerNoCliente(mc -> ((TelaEspecie) mc.screen).abrirLista(0));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private static Solto solto(String especie, int x) {
		return new Solto(especie, "minecraft:overworld", new BlockPos(x, 70, 0), "minecraft:savanna");
	}

	private static Reduto reduto(String especie, int x, String bioma) {
		return new Reduto(especie, "minecraft:overworld", new BlockPos(x, 70, 0), "minecraft:" + bioma, 0);
	}

	private void oSexto() {
		palco.fazerNoServidor(p -> Redutos.testeGuardar(p, new LugaresDoMato(List.of(solto("taturico", 0), solto("taturico", 4)),
				List.of(reduto("axococo", 900, "mangrove_swamp"), reduto("vagalo", -700, "dark_forest"), reduto("morcegalo", 2000, "dripstone_caves"),
						reduto("faiscoco", 3000, "forest"), reduto("espinhoco", 4000, "desert")))));
		final UUID id = palco.bando("taturico:12", "axococo:9").get(0);
		palco.esperar(4);
		palco.conferir(palco.noServidor(p -> Mato.soltar(p, id) != null), "solta o terceiro com cinco redutos");
		palco.esperar(60);
		palco.conferirIgual("nenhuma", palco.tela(), "a escolha espera a despedida acabar");
		palco.conferir(palco.esperarAte(260, () -> "TelaRedutos".equals(palco.tela())), "depois ela abre");
		palco.foto("sexto");
		palco.fazerNoCliente(mc -> mc.screen.onClose());
		palco.esperar(3);
		palco.conferir(palco.noServidor(p -> Redutos.de(p).redutos().size() == 5 && Redutos.de(p).pronto() != null), "Esc: os cinco ficam e o novo espera");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaRedutos()));
		palco.esperar(3);
		Ponteiro.segurar(palco, 32, palco.noCliente(mc -> ((TelaRedutos) mc.screen).testeBotao(1)));
		palco.esperar(5);
		palco.conferir(palco.noServidor(p -> {
			final LugaresDoMato l = Redutos.de(p);
			return l.redutos().size() == 5 && l.redutos().stream().noneMatch(r -> r.especie().equals("vagalo")) && l.redutos().get(4).especie().equals("taturico")
					&& l.pronto() == null;
		}), "desfeito um, o novo entra no lugar");
		palco.conferirIgual("nenhuma", palco.tela(), "e a tela fecha");
		Relogio.semGaletos(palco);
	}

	/** O dono some no meio da despedida: o galeto vai embora do mesmo jeito. */
	private void donoVaiEmbora() {
		final UUID id = palco.bando("taturico:12", "axococo:9").get(0);
		palco.esperar(4);
		final UUID quem = palco.noServidor(p -> Mato.soltar(p, id).getUUID()); // o número da entidade muda se o lugar descarrega e volta
		palco.esperar(20);
		palco.comando("execute in minecraft:the_nether run tp @p 0.5 100 0.5");
		palco.esperar(40);
		palco.comando("execute in minecraft:overworld run tp @p 0.5 -60 0.5 0 0");
		palco.chegar(); // com o relógio acelerado antes de o mundo carregar, o galeto só apareceria no fim da conta
		Relogio.acelerar(palco, 700);
		palco.conferir(palco.servidor.computeOnServer(s -> ((ServerLevel) s.overworld()).getEntity(quem) == null), "o dono mudou de mundo no meio: o galeto não fica para sempre");
	}
}
