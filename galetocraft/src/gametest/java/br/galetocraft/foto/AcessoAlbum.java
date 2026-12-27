package br.galetocraft.foto;

import java.util.List;

import net.minecraft.server.level.ServerPlayer;

/** Enche o álbum de alguém para as provas, sem passar pelo estúdio nem avisar ninguém. */
public final class AcessoAlbum {
	private AcessoAlbum() {}

	/** O álbum passa a ter só estas fotos, tiradas nesta ordem. */
	public static void por(ServerPlayer p, List<Foto> fotos) {
		Album a = Album.VAZIO;
		for (Foto f : fotos)
			a = a.com(f);
		p.setAttached(Album.TIPO, a);
	}
}
